package ir.co.azadi.clinet.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

sealed interface ApkVerificationResult {
    data class Verified(
        val file: File,
        val sha256: String,
        val packageName: String,
        val versionCode: Long,
        val versionName: String
    ) : ApkVerificationResult

    data class Invalid(
        val reason: String,
        val computedSha256: String? = null
    ) : ApkVerificationResult
}

object UpdateSecurityVerifier {
    const val EXPECTED_PACKAGE_NAME = "ir.co.azadi.clinet"

    private val sha256Regex = Regex("""\b([a-fA-F0-9]{64})\b""")
    private val versionCodeRegex = Regex("""(?i)(?:versioncode|build_number|build)\s*[:=]\s*(\d+)""")
    private val mandatoryRegex = Regex(
        """(?i)(?:\[(?:mandatory|force_update|اجباری)]|(?:mandatory|force_update)\s*[:=]\s*true)"""
    )

    fun compareSemanticVersions(remoteRaw: String, localRaw: String): Int {
        val remoteParts = parseSemver(remoteRaw)
        val localParts = parseSemver(localRaw)
        val maxLen = maxOf(remoteParts.numbers.size, localParts.numbers.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.numbers.getOrElse(i) { 0 }
            val l = localParts.numbers.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return when {
            remoteParts.isPreRelease == localParts.isPreRelease -> 0
            !remoteParts.isPreRelease && localParts.isPreRelease -> 1
            else -> -1
        }
    }

    private data class SemverParts(val numbers: List<Int>, val isPreRelease: Boolean)

    private fun parseSemver(raw: String): SemverParts {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val dashIdx = cleaned.indexOf('-')
        val core = if (dashIdx >= 0) cleaned.substring(0, dashIdx) else cleaned
        val isPre = dashIdx >= 0
        val nums = core.split('.').mapNotNull { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull()
        }
        return SemverParts(nums, isPre)
    }

    fun parseVersionCodeFromMetadata(body: String): Long? {
        val match = versionCodeRegex.find(body) ?: return null
        return match.groupValues.getOrNull(1)?.toLongOrNull()
    }

    fun isMandatoryRelease(body: String, title: String): Boolean {
        return mandatoryRegex.containsMatchIn(body) || mandatoryRegex.containsMatchIn(title)
    }

    fun extractSha256FromText(text: String, preferredFileName: String? = null): String? {
        if (text.isBlank()) return null
        if (!preferredFileName.isNullOrBlank()) {
            for (line in text.lineSequence()) {
                if (line.contains(preferredFileName, ignoreCase = true)) {
                    val match = sha256Regex.find(line)
                    if (match != null) return match.groupValues[1].lowercase(Locale.ROOT)
                }
            }
        }
        for (line in text.lineSequence()) {
            if (line.contains("sha256", ignoreCase = true) || text.lines().size <= 3) {
                val match = sha256Regex.find(line)
                if (match != null) return match.groupValues[1].lowercase(Locale.ROOT)
            }
        }
        return null
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        expectedSha256: String?,
        expectedSizeBytes: Long,
        installedVersionCode: Long
    ): ApkVerificationResult {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return ApkVerificationResult.Invalid("فایل APK دانلودشده پیدا نشد یا خالی است.")
        }
        if (expectedSizeBytes > 0L && apkFile.length() != expectedSizeBytes) {
            return ApkVerificationResult.Invalid(
                "حجم فایل دانلودشده (${apkFile.length()} بایت) با نسخه منتشرشده ($expectedSizeBytes بایت) مطابقت ندارد."
            )
        }

        val actualSha256 = try {
            computeFileSha256(apkFile)
        } catch (e: Exception) {
            return ApkVerificationResult.Invalid("محاسبه هش SHA-256 ناموفق بود: ${e.message}")
        }

        if (!expectedSha256.isNullOrBlank() && !actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
            return ApkVerificationResult.Invalid(
                "هش SHA-256 فایل دانلودشده با مقدار معتبر Release مطابقت ندارد.",
                computedSha256 = actualSha256
            )
        }

        val archiveInfo = getArchivePackageInfo(context.packageManager, apkFile.absolutePath)
            ?: return ApkVerificationResult.Invalid(
                "فایل دانلودشده یک بسته معتبر Android نیست.",
                computedSha256 = actualSha256
            )

        if (archiveInfo.packageName != EXPECTED_PACKAGE_NAME) {
            return ApkVerificationResult.Invalid(
                "شناسه بسته فایل (${archiveInfo.packageName}) با $EXPECTED_PACKAGE_NAME مطابقت ندارد.",
                computedSha256 = actualSha256
            )
        }

        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo)
        if (archiveVersionCode <= installedVersionCode) {
            return ApkVerificationResult.Invalid(
                "شماره ساخت فایل ($archiveVersionCode) از نسخه نصب‌شده ($installedVersionCode) بیشتر نیست.",
                computedSha256 = actualSha256
            )
        }

        val installedCerts = getInstalledSigningDigests(context)
        val archiveCerts = extractSigningDigests(archiveInfo)
        if (installedCerts.isEmpty() || archiveCerts.isEmpty() || archiveCerts.none { it in installedCerts }) {
            return ApkVerificationResult.Invalid(
                "گواهی امضای APK دانلودشده با امضای برنامه نصب‌شده مطابقت ندارد.",
                computedSha256 = actualSha256
            )
        }

        return ApkVerificationResult.Verified(
            file = apkFile,
            sha256 = actualSha256,
            packageName = archiveInfo.packageName,
            versionCode = archiveVersionCode,
            versionName = archiveInfo.versionName ?: ""
        )
    }

    @Suppress("DEPRECATION")
    private fun getArchivePackageInfo(pm: PackageManager, path: String): PackageInfo? {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        return pm.getPackageArchiveInfo(path, flags)
    }

    @Suppress("DEPRECATION")
    fun getInstalledSigningDigests(context: Context): Set<String> {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(context.packageName, flags)
        }
        return extractSigningDigests(info)
    }

    @Suppress("DEPRECATION")
    private fun extractSigningDigests(info: PackageInfo): Set<String> {
        val signatures: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return emptySet()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            } ?: emptyArray()
        } else {
            info.signatures ?: emptyArray()
        }
        return signatures.map { sig ->
            val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
            digest.joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
