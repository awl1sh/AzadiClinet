package ir.co.azadi.clinet.update

enum class InstallSource {
    GOOGLE_PLAY,
    DIRECT_APK,
    UNKNOWN
}

enum class UpdatePhase {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    DOWNLOADED_VERIFYING,
    READY_TO_INSTALL,
    INVALID_PACKAGE,
    INSTALL_PERMISSION_REQUIRED,
    INSTALLING,
    OFFLINE,
    ERROR
}

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val versionCode: Long?,
    val releaseName: String,
    val body: String,
    val publishedAt: String,
    val htmlUrl: String,
    val apkAssetName: String?,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
    val isMandatory: Boolean,
    val fetchedAtMillis: Long,
    val fromCache: Boolean = false
)

data class UpdateUiState(
    val installedVersionName: String,
    val installedVersionCode: Long,
    val installSource: InstallSource = InstallSource.UNKNOWN,
    val installerPackageName: String? = null,
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val statusMessage: String = "آماده بررسی به‌روزرسانی",
    val releaseInfo: GitHubReleaseInfo? = null,
    val playUpdateAvailable: Boolean = false,
    val playAvailableVersionCode: Int? = null,
    val playUpdatePriority: Int = 0,
    val playIsImmediate: Boolean = false,
    val playDownloadedReadyToInstall: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadStatusText: String = "",
    val verifiedApkPath: String? = null,
    val verifiedSha256: String? = null,
    val verifiedVersionCode: Long? = null,
    val lastCheckedMillis: Long = 0L,
    val autoCheckNotificationsEnabled: Boolean = true,
    val dismissedVersionTag: String? = null,
    val errorDetail: String? = null
) {
    val hasUpdate: Boolean
        get() = phase == UpdatePhase.UPDATE_AVAILABLE ||
            phase == UpdatePhase.DOWNLOADING ||
            phase == UpdatePhase.DOWNLOADED_VERIFYING ||
            phase == UpdatePhase.READY_TO_INSTALL ||
            phase == UpdatePhase.INSTALL_PERMISSION_REQUIRED ||
            phase == UpdatePhase.INVALID_PACKAGE ||
            playUpdateAvailable

    val isMandatoryUpdate: Boolean
        get() = (installSource == InstallSource.GOOGLE_PLAY && playIsImmediate) ||
            (releaseInfo?.isMandatory == true && hasUpdate)
}
