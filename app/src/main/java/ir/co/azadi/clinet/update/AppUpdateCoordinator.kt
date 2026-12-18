package ir.co.azadi.clinet.update

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import ir.co.azadi.clinet.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppUpdateCoordinator(
    private val appContext: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val PREFS = "azadi_settings"
        private const val KEY_LAST_CHECK = "update_last_checked_ms"
        private const val KEY_AUTO_NOTIFY = "update_auto_notify"
        private const val KEY_DISMISSED_TAG = "update_dismissed_tag"
        private const val AUTO_CHECK_INTERVAL_MS = 30 * 60 * 1000L
        private const val IMMEDIATE_PRIORITY_THRESHOLD = 4
    }

    private val settings = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val githubClient = GitHubReleaseClient(appContext)
    private val playManager: AppUpdateManager = AppUpdateManagerFactory.create(appContext)
    private val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    private var playInfo: AppUpdateInfo? = null
    private var activeDownloadId: Long = -1L
    private var activeDownloadFile: File? = null
    private var activeExpectedSha256: String? = null
    private var activeExpectedSize: Long = 0L
    private var downloadPollJob: Job? = null
    private var playFlowLauncher: ActivityResultLauncher<IntentSenderRequest>? = null
    private var isRequestInFlight = false

    private val installedPackageInfo by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageInfo(
                appContext.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0)
        }
    }

    private val installedVersionName: String =
        installedPackageInfo.versionName ?: BuildConfig.VERSION_NAME

    private val installedVersionCode: Long =
        PackageInfoCompat.getLongVersionCode(installedPackageInfo)

    private val _state = MutableStateFlow(createInitialState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val playInstallListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = installState.totalBytesToDownload().coerceAtLeast(1L)
                val downloaded = installState.bytesDownloaded().coerceAtLeast(0L)
                val progress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                _state.update {
                    it.copy(
                        phase = UpdatePhase.DOWNLOADING,
                        downloadProgress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = installState.totalBytesToDownload(),
                        downloadStatusText = "در حال دانلود از Google Play (${(progress * 100).toInt()}٪)",
                        statusMessage = "در حال دریافت نسخه جدید از Google Play..."
                    )
                }
            }
            InstallStatus.DOWNLOADED -> {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.READY_TO_INSTALL,
                        playDownloadedReadyToInstall = true,
                        downloadProgress = 1f,
                        downloadStatusText = "دانلود کامل شد؛ آماده نصب از طریق Google Play",
                        statusMessage = "نسخه جدید دریافت شد. برای تکمیل نصب دکمه نصب را بزنید."
                    )
                }
            }
            InstallStatus.INSTALLING -> {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.INSTALLING,
                        statusMessage = "در حال نصب به‌روزرسانی Google Play..."
                    )
                }
            }
            InstallStatus.CANCELED -> {
                isRequestInFlight = false
                _state.update {
                    it.copy(
                        phase = UpdatePhase.UPDATE_AVAILABLE,
                        downloadProgress = 0f,
                        downloadStatusText = "دانلود توسط کاربر لغو شد",
                        statusMessage = "به‌روزرسانی لغو شد"
                    )
                }
            }
            InstallStatus.FAILED -> {
                isRequestInFlight = false
                _state.update {
                    it.copy(
                        phase = UpdatePhase.ERROR,
                        statusMessage = "خطا در دریافت به‌روزرسانی از Google Play",
                        errorDetail = "کد خطا: ${installState.installErrorCode()}"
                    )
                }
            }
            InstallStatus.INSTALLED -> {
                isRequestInFlight = false
                _state.update {
                    it.copy(
                        phase = UpdatePhase.UP_TO_DATE,
                        playUpdateAvailable = false,
                        playDownloadedReadyToInstall = false,
                        statusMessage = "به‌روزرسانی با موفقیت نصب شد"
                    )
                }
            }
            else -> Unit
        }
    }

    init {
        playManager.registerListener(playInstallListener)
    }

    private fun createInitialState(): UpdateUiState {
        val detected = InstallSourceDetector.detect(appContext)
        val cachedRelease = githubClient.loadCachedRelease()
        return UpdateUiState(
            installedVersionName = installedVersionName,
            installedVersionCode = installedVersionCode,
            installSource = detected.source,
            installerPackageName = detected.installerPackageName,
            releaseInfo = cachedRelease,
            lastCheckedMillis = settings.getLong(KEY_LAST_CHECK, 0L),
            autoCheckNotificationsEnabled = settings.getBoolean(KEY_AUTO_NOTIFY, true),
            dismissedVersionTag = settings.getString(KEY_DISMISSED_TAG, null)
        )
    }

    fun attachLauncher(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        playFlowLauncher = launcher
    }

    fun checkForUpdates(manual: Boolean) {
        if (isRequestInFlight && !manual) return
        if (_state.value.phase == UpdatePhase.CHECKING || _state.value.phase == UpdatePhase.DOWNLOADING) {
            return
        }
        val now = System.currentTimeMillis()
        val lastCheck = settings.getLong(KEY_LAST_CHECK, 0L)
        if (!manual && lastCheck > 0L && now - lastCheck < AUTO_CHECK_INTERVAL_MS) {
            return
        }

        val detected = InstallSourceDetector.detect(appContext)
        val online = isNetworkAvailable()

        _state.update {
            it.copy(
                installSource = detected.source,
                installerPackageName = detected.installerPackageName,
                phase = UpdatePhase.CHECKING,
                statusMessage = "در حال بررسی نسخه جدید...",
                errorDetail = null
            )
        }

        if (!online) {
            val cached = githubClient.loadCachedRelease()
            _state.update {
                it.copy(
                    phase = UpdatePhase.OFFLINE,
                    releaseInfo = cached ?: it.releaseInfo,
                    statusMessage = "اتصال اینترنت برقرار نیست",
                    errorDetail = if (cached != null) "نمایش آخرین اطلاعات ذخیره‌شده" else null
                )
            }
            return
        }

        if (detected.source == InstallSource.GOOGLE_PLAY) {
            checkPlayAndMetadata(now)
        } else {
            checkGitHubRelease(now, detected.source)
        }
    }

    private fun checkPlayAndMetadata(checkedAt: Long) {
        isRequestInFlight = true
        playManager.appUpdateInfo.addOnSuccessListener { info ->
            playInfo = info
            isRequestInFlight = false
            saveLastCheck(checkedAt)

            val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
            val priority = info.updatePriority()
            val immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            val flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            val useImmediate = (priority >= IMMEDIATE_PRIORITY_THRESHOLD && immediateAllowed) ||
                (!flexibleAllowed && immediateAllowed)

            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.READY_TO_INSTALL,
                        playUpdateAvailable = true,
                        playAvailableVersionCode = info.availableVersionCode(),
                        playUpdatePriority = priority,
                        playIsImmediate = useImmediate,
                        playDownloadedReadyToInstall = true,
                        lastCheckedMillis = checkedAt,
                        statusMessage = "نسخه جدید از Google Play دانلود شده و آماده نصب است"
                    )
                }
            } else if (available) {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.UPDATE_AVAILABLE,
                        playUpdateAvailable = true,
                        playAvailableVersionCode = info.availableVersionCode(),
                        playUpdatePriority = priority,
                        playIsImmediate = useImmediate,
                        lastCheckedMillis = checkedAt,
                        statusMessage = if (useImmediate) {
                            "نسخه حیاتی جدید در Google Play موجود است"
                        } else {
                            "نسخه جدید در Google Play موجود است"
                        }
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.UP_TO_DATE,
                        playUpdateAvailable = false,
                        playAvailableVersionCode = null,
                        lastCheckedMillis = checkedAt,
                        statusMessage = "برنامه شما به‌روز است"
                    )
                }
            }
            // Also refresh changelog metadata from GitHub (never used to install APK over Play).
            scope.launch(Dispatchers.IO) {
                val meta = githubClient.fetchLatestRelease(isNetworkAvailable())
                if (meta is ReleaseFetchResult.Success) {
                    _state.update { it.copy(releaseInfo = meta.release) }
                }
            }
        }.addOnFailureListener { error ->
            isRequestInFlight = false
            saveLastCheck(checkedAt)
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    lastCheckedMillis = checkedAt,
                    statusMessage = "بررسی به‌روزرسانی از Google Play ناموفق بود",
                    errorDetail = error.localizedMessage ?: "سرویس Google Play در دسترس نیست"
                )
            }
        }
    }

    private fun checkGitHubRelease(checkedAt: Long, source: InstallSource) {
        isRequestInFlight = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                githubClient.fetchLatestRelease(isNetworkAvailable())
            }
            isRequestInFlight = false
            when (result) {
                is ReleaseFetchResult.Offline -> {
                    _state.update {
                        it.copy(
                            phase = UpdatePhase.OFFLINE,
                            releaseInfo = result.cached ?: it.releaseInfo,
                            statusMessage = "اتصال اینترنت برقرار نیست",
                            errorDetail = null
                        )
                    }
                }
                is ReleaseFetchResult.Error -> {
                    saveLastCheck(checkedAt)
                    _state.update {
                        it.copy(
                            phase = UpdatePhase.ERROR,
                            releaseInfo = result.cached ?: it.releaseInfo,
                            lastCheckedMillis = checkedAt,
                            statusMessage = "خطا در دریافت اطلاعات نسخه",
                            errorDetail = result.message
                        )
                    }
                }
                is ReleaseFetchResult.Success -> {
                    saveLastCheck(checkedAt)
                    val release = result.release
                    val isNewerByCode = release.versionCode != null && release.versionCode > installedVersionCode
                    val isNewerBySemver = UpdateSecurityVerifier.compareSemanticVersions(
                        release.versionName,
                        installedVersionName
                    ) > 0
                    val isNewer = isNewerByCode || (release.versionCode == null && isNewerBySemver)

                    val statusMsg = when {
                        !isNewer -> "برنامه شما به‌روز است"
                        source == InstallSource.UNKNOWN && release.isMandatory ->
                            "نسخه جدید اجباری منتشر شده است (منبع نصب نامشخص؛ از روش معتبر به‌روزرسانی کنید)"
                        source == InstallSource.UNKNOWN ->
                            "نسخه ${release.versionName} منتشر شده است؛ منبع نصب فعلی نامشخص است"
                        release.apkDownloadUrl.isNullOrBlank() ->
                            "نسخه ${release.versionName} منتشر شد، اما فایل APK در Release یافت نشد"
                        release.isMandatory ->
                            "به‌روزرسانی اجباری به نسخه ${release.versionName} لازم است"
                        else ->
                            "نسخه جدید ${release.versionName} آماده دریافت است"
                    }

                    _state.update {
                        it.copy(
                            phase = if (isNewer) UpdatePhase.UPDATE_AVAILABLE else UpdatePhase.UP_TO_DATE,
                            releaseInfo = release,
                            lastCheckedMillis = checkedAt,
                            statusMessage = statusMsg,
                            errorDetail = null
                        )
                    }
                }
            }
        }
    }

    fun onResume(activity: Activity) {
        if (_state.value.installSource != InstallSource.GOOGLE_PLAY) {
            if (_state.value.phase == UpdatePhase.INSTALL_PERMISSION_REQUIRED && canRequestPackageInstalls()) {
                installVerifiedApk(activity)
            }
            return
        }

        playManager.appUpdateInfo.addOnSuccessListener { info ->
            playInfo = info
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.READY_TO_INSTALL,
                        playUpdateAvailable = true,
                        playDownloadedReadyToInstall = true,
                        statusMessage = "به‌روزرسانی دانلود شده و آماده نصب است"
                    )
                }
            } else if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                launchPlayFlow(info, AppUpdateType.IMMEDIATE)
            }
        }
    }

    fun onPlayFlowResult(resultCode: Int) {
        isRequestInFlight = false
        if (resultCode != Activity.RESULT_OK) {
            _state.update {
                it.copy(
                    phase = if (it.playUpdateAvailable) UpdatePhase.UPDATE_AVAILABLE else UpdatePhase.IDLE,
                    statusMessage = if (it.playIsImmediate) {
                        "به‌روزرسانی اجباری تکمیل نشد"
                    } else {
                        "فرآیند به‌روزرسانی متوقف شد"
                    }
                )
            }
        }
    }

    fun startUpdate(activity: Activity) {
        val current = _state.value
        if (current.installSource == InstallSource.GOOGLE_PLAY) {
            val info = playInfo
            if (info == null) {
                checkForUpdates(manual = true)
                return
            }
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                completePlayUpdate()
                return
            }
            val type = if (current.playIsImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                AppUpdateType.IMMEDIATE
            } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                AppUpdateType.FLEXIBLE
            } else if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                AppUpdateType.IMMEDIATE
            } else {
                _state.update {
                    it.copy(
                        phase = UpdatePhase.ERROR,
                        statusMessage = "نوع به‌روزرسانی Google Play پشتیبانی نشد"
                    )
                }
                return
            }
            launchPlayFlow(info, type)
            return
        }

        val release = current.releaseInfo
        if (release == null) {
            checkForUpdates(manual = true)
            return
        }
        if (current.installSource == InstallSource.UNKNOWN) {
            openUrl(activity, release.htmlUrl)
            return
        }

        val apkUrl = release.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    statusMessage = "فایل APK معتبر در Release یافت نشد؛ صفحه Release را باز کنید."
                )
            }
            openUrl(activity, release.htmlUrl)
            return
        }

        startGitHubApkDownload(release)
    }

    private fun launchPlayFlow(info: AppUpdateInfo, updateType: Int) {
        val launcher = playFlowLauncher ?: return
        if (isRequestInFlight) return
        isRequestInFlight = true
        runCatching {
            playManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
        }.onFailure { err ->
            isRequestInFlight = false
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    statusMessage = "اجرای به‌روزرسانی Google Play ناموفق بود",
                    errorDetail = err.localizedMessage
                )
            }
        }
    }

    fun completePlayUpdate() {
        if (_state.value.installSource != InstallSource.GOOGLE_PLAY) return
        playManager.completeUpdate()
    }

    private fun startGitHubApkDownload(release: GitHubReleaseInfo) {
        if (_state.value.phase == UpdatePhase.DOWNLOADING) return
        val downloadUrl = release.apkDownloadUrl ?: return
        val safeName = (release.apkAssetName ?: "AzadiClinet-${release.versionName}.apk")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")

        val downloadsDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (downloadsDir == null) {
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    statusMessage = "فضای ذخیره‌سازی دانلود در دسترس نیست"
                )
            }
            return
        }
        val destination = File(downloadsDir, safeName)
        if (destination.exists()) destination.delete()

        activeDownloadFile = destination
        activeExpectedSha256 = release.expectedSha256
        activeExpectedSize = release.apkSizeBytes

        val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
            setTitle("به‌روزرسانی AzadiClinet ${release.versionName}")
            setDescription("در حال دریافت نسخه جدید")
            setMimeType("application/vnd.android.package-archive")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
            setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, safeName)
        }

        val downloadId = runCatching { downloadManager.enqueue(request) }.getOrElse { err ->
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    statusMessage = "شروع دانلود ناموفق بود",
                    errorDetail = err.localizedMessage
                )
            }
            return
        }

        activeDownloadId = downloadId
        _state.update {
            it.copy(
                phase = UpdatePhase.DOWNLOADING,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes,
                downloadStatusText = "در حال شروع دانلود...",
                statusMessage = "در حال دانلود فایل به‌روزرسانی",
                verifiedApkPath = null,
                verifiedSha256 = null,
                errorDetail = null
            )
        }
        pollDownloadProgress(downloadId, destination, release)
    }

    private fun pollDownloadProgress(
        downloadId: Long,
        destination: File,
        release: GitHubReleaseInfo
    ) {
        downloadPollJob?.cancel()
        downloadPollJob = scope.launch {
            while (activeDownloadId == downloadId) {
                val snapshot = withContext(Dispatchers.IO) { queryDownload(downloadId) }
                if (snapshot == null) {
                    _state.update {
                        it.copy(
                            phase = UpdatePhase.ERROR,
                            statusMessage = "دانلود متوقف شد",
                            downloadStatusText = ""
                        )
                    }
                    activeDownloadId = -1L
                    break
                }

                when (snapshot.status) {
                    DownloadManager.STATUS_PENDING,
                    DownloadManager.STATUS_PAUSED,
                    DownloadManager.STATUS_RUNNING -> {
                        val total = if (snapshot.totalBytes > 0) snapshot.totalBytes else release.apkSizeBytes
                        val progress = if (total > 0) {
                            (snapshot.downloadedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val percent = (progress * 100).toInt()
                        val statusLabel = if (snapshot.status == DownloadManager.STATUS_PAUSED) {
                            "دانلود موقتاً متوقف شده ($percent٪)"
                        } else {
                            "در حال دانلود ($percent٪)"
                        }
                        _state.update {
                            it.copy(
                                phase = UpdatePhase.DOWNLOADING,
                                downloadProgress = progress,
                                downloadedBytes = snapshot.downloadedBytes,
                                totalBytes = total,
                                downloadStatusText = statusLabel
                            )
                        }
                    }
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        activeDownloadId = -1L
                        verifyDownloadedFile(destination, release)
                        break
                    }
                    DownloadManager.STATUS_FAILED -> {
                        activeDownloadId = -1L
                        if (destination.exists()) destination.delete()
                        _state.update {
                            it.copy(
                                phase = UpdatePhase.ERROR,
                                downloadProgress = 0f,
                                statusMessage = "دانلود فایل ناموفق بود",
                                downloadStatusText = "خطای دانلود (کد ${snapshot.reason})",
                                errorDetail = "کد خطای DownloadManager: ${snapshot.reason}"
                            )
                        }
                        break
                    }
                }
                delay(400L)
            }
        }
    }

    private fun verifyDownloadedFile(file: File, release: GitHubReleaseInfo) {
        _state.update {
            it.copy(
                phase = UpdatePhase.DOWNLOADED_VERIFYING,
                downloadProgress = 1f,
                downloadStatusText = "در حال بررسی هش SHA-256 و گواهی امضا...",
                statusMessage = "در حال اعتبارسنجی امنیتی فایل دانلودشده"
            )
        }

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                UpdateSecurityVerifier.verifyDownloadedApk(
                    context = appContext,
                    apkFile = file,
                    expectedSha256 = release.expectedSha256,
                    expectedSizeBytes = release.apkSizeBytes,
                    installedVersionCode = installedVersionCode
                )
            }

            when (result) {
                is ApkVerificationResult.Invalid -> {
                    if (file.exists()) file.delete()
                    _state.update {
                        it.copy(
                            phase = UpdatePhase.INVALID_PACKAGE,
                            verifiedApkPath = null,
                            verifiedSha256 = result.computedSha256,
                            downloadProgress = 0f,
                            downloadStatusText = "اعتبارسنجی ناموفق",
                            statusMessage = "فایل دانلودشده نامعتبر است و نصب مسدود شد",
                            errorDetail = result.reason
                        )
                    }
                }
                is ApkVerificationResult.Verified -> {
                    val needsPermission = !canRequestPackageInstalls()
                    _state.update {
                        it.copy(
                            phase = if (needsPermission) {
                                UpdatePhase.INSTALL_PERMISSION_REQUIRED
                            } else {
                                UpdatePhase.READY_TO_INSTALL
                            },
                            verifiedApkPath = result.file.absolutePath,
                            verifiedSha256 = result.sha256,
                            verifiedVersionCode = result.versionCode,
                            downloadProgress = 1f,
                            downloadStatusText = if (needsPermission) {
                                "فایل تأیید شد؛ نیاز به مجوز نصب از منابع ناشناس"
                            } else {
                                "دانلود و اعتبارسنجی امضا تکمیل شد"
                            },
                            statusMessage = if (needsPermission) {
                                "نصب نیازمند تأیید مجوز نصب در تنظیمات اندروید است"
                            } else {
                                "فایل آماده نصب با تأیید کاربر است"
                            },
                            errorDetail = null
                        )
                    }
                }
            }
        }
    }

    fun installVerifiedApk(activity: Activity) {
        val current = _state.value
        if (current.installSource == InstallSource.GOOGLE_PLAY) {
            if (current.playDownloadedReadyToInstall) completePlayUpdate()
            return
        }

        val path = current.verifiedApkPath ?: return
        val file = File(path)
        if (!file.exists()) {
            _state.update {
                it.copy(
                    phase = UpdatePhase.INVALID_PACKAGE,
                    statusMessage = "فایل تأییدشده دیگر موجود نیست؛ دوباره دانلود کنید."
                )
            }
            return
        }

        if (!canRequestPackageInstalls()) {
            _state.update {
                it.copy(
                    phase = UpdatePhase.INSTALL_PERMISSION_REQUIRED,
                    statusMessage = "نصب نیازمند تأیید مجوز نصب از منابع ناشناس است"
                )
            }
            return
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            activity.startActivity(installIntent)
            _state.update {
                it.copy(
                    phase = UpdatePhase.INSTALLING,
                    statusMessage = "نصب‌کننده اندروید باز شد؛ نصب را تأیید کنید."
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    phase = UpdatePhase.ERROR,
                    statusMessage = "بازکردن نصب‌کننده اندروید ناموفق بود",
                    errorDetail = err.localizedMessage
                )
            }
        }
    }

    fun requestUnknownSourcesPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            )
            runCatching { activity.startActivity(intent) }
        }
    }

    fun cancelDownload() {
        val id = activeDownloadId
        activeDownloadId = -1L
        downloadPollJob?.cancel()
        if (id != -1L) {
            runCatching { downloadManager.remove(id) }
        }
        activeDownloadFile?.let { if (it.exists()) it.delete() }
        _state.update {
            it.copy(
                phase = if (it.releaseInfo != null) UpdatePhase.UPDATE_AVAILABLE else UpdatePhase.IDLE,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                downloadStatusText = "دانلود لغو شد",
                statusMessage = "دانلود توسط کاربر لغو شد"
            )
        }
    }

    fun dismissOptionalUpdate() {
        val tag = _state.value.releaseInfo?.tagName ?: return
        if (_state.value.isMandatoryUpdate) return
        settings.edit().putString(KEY_DISMISSED_TAG, tag).apply()
        _state.update { it.copy(dismissedVersionTag = tag) }
    }

    fun setAutoCheckNotifications(enabled: Boolean) {
        settings.edit().putBoolean(KEY_AUTO_NOTIFY, enabled).apply()
        _state.update { it.copy(autoCheckNotificationsEnabled = enabled) }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openReleasePage(activity: Activity) {
        val url = _state.value.releaseInfo?.htmlUrl
            ?: "${GitHubReleaseClient.REPO_HTML_URL}/releases/latest"
        openUrl(activity, url)
    }

    private fun openUrl(activity: Activity, url: String) {
        runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private data class DownloadSnapshot(
        val status: Int,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val reason: Int
    )

    private fun queryDownload(downloadId: Long): DownloadSnapshot? {
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor: Cursor = downloadManager.query(query) ?: return null
        cursor.use { c ->
            if (!c.moveToFirst()) return null
            val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
            return DownloadSnapshot(status, downloaded, total, reason)
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun saveLastCheck(timestamp: Long) {
        settings.edit().putLong(KEY_LAST_CHECK, timestamp).apply()
    }

    fun dispose() {
        downloadPollJob?.cancel()
        runCatching { playManager.unregisterListener(playInstallListener) }
    }
}
