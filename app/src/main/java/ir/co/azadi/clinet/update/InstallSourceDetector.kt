package ir.co.azadi.clinet.update

import android.content.Context
import android.content.pm.PackageInstaller
import android.os.Build

data class DetectedInstallSource(
    val source: InstallSource,
    val installerPackageName: String?
)

object InstallSourceDetector {
    private const val PLAY_STORE_PACKAGE = "com.android.vending"

    private val directInstallerPackages = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.miui.global.packageinstaller",
        "com.oplus.appdetail",
        "com.coloros.appdetail",
        "com.android.shell",
        "com.android.providers.downloads",
        "com.android.chrome"
    )

    fun detect(context: Context): DetectedInstallSource {
        val pm = context.packageManager
        val pkg = context.packageName
        var installerPkg: String? = null
        var packageSourceCode: Int? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(pkg)
                installerPkg = info.installingPackageName ?: info.initiatingPackageName
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageSourceCode = info.packageSource
                }
            } else {
                @Suppress("DEPRECATION")
                installerPkg = pm.getInstallerPackageName(pkg)
            }
        } catch (_: Exception) {
            installerPkg = null
        }

        val normalized = installerPkg?.trim()?.lowercase()
        val detected = when {
            normalized == PLAY_STORE_PACKAGE -> InstallSource.GOOGLE_PLAY
            normalized in directInstallerPackages -> InstallSource.DIRECT_APK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (packageSourceCode == PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE ||
                    packageSourceCode == PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE) ->
                InstallSource.DIRECT_APK
            else -> InstallSource.UNKNOWN
        }

        return DetectedInstallSource(
            source = detected,
            installerPackageName = installerPkg
        )
    }

    fun persianLabel(source: InstallSource): String = when (source) {
        InstallSource.GOOGLE_PLAY -> "Google Play"
        InstallSource.DIRECT_APK -> "نصب مستقیم APK"
        InstallSource.UNKNOWN -> "منبع نامشخص"
    }
}
