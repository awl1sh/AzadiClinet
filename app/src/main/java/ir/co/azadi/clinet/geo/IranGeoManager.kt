package ir.co.azadi.clinet.geo

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class IranGeoStatus(
    val installed: Boolean = false,
    val fileSizeBytes: Long = 0L,
    val sha256Prefix: String = "",
    val lastUpdatedMillis: Long = 0L,
    val autoUpdateEnabled: Boolean = true
)

class IranGeoManager(private val context: Context) {
    companion object {
        const val CDN_BASE = "https://cdn.jsdelivr.net/gh/bootmortis/iran-hosted-domains@release"
        const val IRAN_DAT_URL = "$CDN_BASE/iran.dat"
        const val IRAN_DAT_SHA256_URL = "$CDN_BASE/iran.dat.sha256"
        const val DOMAINS_TXT_URL = "$CDN_BASE/domains.txt"
        const val IRAN_DAT_FILENAME = "iran.dat"
    }

    private val prefs = context.getSharedPreferences("azadi_iran_geo", Context.MODE_PRIVATE)

    fun iranDatFile(): File = File(context.filesDir, IRAN_DAT_FILENAME)

    fun status(): IranGeoStatus {
        val file = iranDatFile()
        val exists = file.exists() && file.length() > 1024L
        return IranGeoStatus(
            installed = exists,
            fileSizeBytes = if (exists) file.length() else 0L,
            sha256Prefix = prefs.getString("iran_dat_sha256", "").orEmpty().take(12),
            lastUpdatedMillis = prefs.getLong("iran_dat_updated_ms", 0L),
            autoUpdateEnabled = prefs.getBoolean("iran_dat_auto_update", true)
        )
    }

    fun setAutoUpdateEnabled(enabled: Boolean): IranGeoStatus {
        prefs.edit().putBoolean("iran_dat_auto_update", enabled).apply()
        return status()
    }

    /**
     * Checks remote SHA-256 and downloads/verifies iran.dat from jsDelivr CDN
     * (bootmortis/iran-hosted-domains@release) when missing, outdated, or forced.
     */
    fun updateIranDat(force: Boolean = false): Result<Pair<IranGeoStatus, Boolean>> {
        return runCatching {
            val expectedHash = downloadText(IRAN_DAT_SHA256_URL)
                .trim()
                .split(Regex("\\s+"))
                .firstOrNull()
                ?.lowercase()
                .orEmpty()
            if (!expectedHash.matches(Regex("^[0-9a-f]{64}$"))) {
                throw IOException("فایل کنترل SHA-256 معتبر از CDN دریافت نشد")
            }

            val currentFile = iranDatFile()
            val currentHash = prefs.getString("iran_dat_sha256", "").orEmpty()
            if (!force && currentFile.exists() && currentFile.length() > 1024L && currentHash == expectedHash) {
                return@runCatching status() to false
            }

            val tmpFile = File(context.cacheDir, "iran.dat.downloading")
            val digest = MessageDigest.getInstance("SHA-256")
            downloadStreamToFile(IRAN_DAT_URL, tmpFile, digest)

            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (actualHash != expectedHash) {
                tmpFile.delete()
                throw IOException("عدم تطابق امضای SHA-256 فایل iran.dat")
            }

            if (currentFile.exists()) currentFile.delete()
            if (!tmpFile.renameTo(currentFile)) {
                tmpFile.copyTo(currentFile, overwrite = true)
                tmpFile.delete()
            }

            prefs.edit()
                .putString("iran_dat_sha256", actualHash)
                .putLong("iran_dat_updated_ms", System.currentTimeMillis())
                .apply()

            status() to true
        }
    }

    private fun downloadText(address: String): String {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AzadiClient/0.1.6 Android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            if (!"https".equals(conn.url.protocol, ignoreCase = true)) {
                throw IOException("ارتباط امن HTTPS برقرار نشد")
            }
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n == -1) break
                    total += n
                    if (total > 64 * 1024) throw IOException("فایل هش بیش از حد بزرگ است")
                    out.write(buf, 0, n)
                }
                return out.toString(StandardCharsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadStreamToFile(address: String, destination: File, digest: MessageDigest) {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AzadiClient/0.1.6 Android")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            if (!"https".equals(conn.url.protocol, ignoreCase = true)) {
                throw IOException("ارتباط امن HTTPS برقرار نشد")
            }
            conn.inputStream.use { input ->
                FileOutputStream(destination).use { out ->
                    val buf = ByteArray(16_384)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n == -1) break
                        total += n
                        if (total > 32L * 1024L * 1024L) {
                            throw IOException("حجم فایل دریافتی بیش از سقف مجاز است")
                        }
                        digest.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}
