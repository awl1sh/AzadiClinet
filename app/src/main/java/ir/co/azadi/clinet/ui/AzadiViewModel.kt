package ir.co.azadi.clinet.ui

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.co.azadi.clinet.AzadiVpn
import ir.co.azadi.clinet.Config
import ir.co.azadi.clinet.ConfigCatalog
import ir.co.azadi.clinet.MainActivity
import ir.co.azadi.clinet.diagnostics.DeviceAndNetworkScanResult
import ir.co.azadi.clinet.diagnostics.LiveSpeedTestResult
import ir.co.azadi.clinet.diagnostics.NetworkAndDeviceInspector
import ir.co.azadi.clinet.diagnostics.TorStatusSnapshot
import ir.co.azadi.clinet.firefox.FirefoxVpnClient
import ir.co.azadi.clinet.firefox.LocalSocksProxyEngine
import ir.co.azadi.clinet.firefox.MozillaVpnServer
import ir.co.azadi.clinet.firefox.UpstreamTransportMode
import ir.co.azadi.clinet.geo.IranGeoManager
import ir.co.azadi.clinet.geo.IranGeoStatus
import ir.co.azadi.clinet.online.OnlineApiException
import ir.co.azadi.clinet.online.AdminPanelBridge
import ir.co.azadi.clinet.online.OnlineCategoryFacet
import ir.co.azadi.clinet.online.OnlineConfigItem
import ir.co.azadi.clinet.online.OnlineConfigsClient
import ir.co.azadi.clinet.online.OnlineSourceItem
import ir.co.azadi.clinet.online.OnlineSyncStatus
import ir.co.azadi.clinet.ui.screens.FirefoxVpnUiState
import ir.co.azadi.clinet.ui.theme.AzadiThemePreset
import ir.co.azadi.clinet.update.AppUpdateCoordinator
import ir.co.azadi.clinet.update.UpdateUiState
import ir.co.azadi.clinet.vpn.AetherConfig
import ir.co.azadi.clinet.vpn.InstalledAppEntry
import ir.co.azadi.clinet.vpn.VpnNetworkSettings
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AdminPopupData(
    val id: String,
    val title: String,
    val message: String,
    val link: String,
    val intervalMinutes: Int
)

data class TrafficSample(
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long
)

data class OnlineConfigsUiState(
    val serverUrl: String = "",
    val apiKey: String = "",
    val items: List<OnlineConfigItem> = emptyList(),
    val sources: List<OnlineSourceItem> = emptyList(),
    val protocols: List<OnlineCategoryFacet> = emptyList(),
    val countries: List<OnlineCategoryFacet> = emptyList(),
    val syncStatus: OnlineSyncStatus? = null,
    val selectedProtocol: String = "",
    val selectedCountry: String = "",
    val selectedSource: String = "",
    val query: String = "",
    val isLoading: Boolean = false,
    val isSyncTriggering: Boolean = false,
    val isFromCache: Boolean = false,
    val lastFetchedAtMillis: Long = 0L,
    val removedCount: Int = 0,
    val lastSinceId: Long = 0L,
    val lastHttpStatus: Int = 200,
    val lastErrorMessage: String? = null,
    val incrementalAdded: Int = 0,
    val statusMessage: String = ""
)

data class AzadiUiState(
    val isConnected: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val downloadSpeedBps: Long = 0L,
    val uploadSpeedBps: Long = 0L,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val totalUidRxBytes: Long = 0L,
    val totalUidTxBytes: Long = 0L,
    val speedHistory: List<TrafficSample> = emptyList(),
    val currentConfig: String = "",
    val selectedServerName: String = "کانفیگی انتخاب نشده است",
    val selectedServerEndpoint: String = "",
    val entries: List<ConfigCatalog.Entry> = emptyList(),
    val userSources: List<String> = emptyList(),
    val pingResults: Map<String, String> = emptyMap(),
    val isRefreshingConfigs: Boolean = false,
    val isFindingBestServer: Boolean = false,
    val isPurgingBrokenConfigs: Boolean = false,
    val catalogStatus: String = "در انتظار دریافت کانفیگ‌ها…",
    val unavailableSources: Int = 0,
    val vpnSettings: VpnNetworkSettings = VpnNetworkSettings(),
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val isLoadingApps: Boolean = false,
    val sniPingResults: Map<String, String> = emptyMap(),
    val isTestingMasqueSnis: Boolean = false,
    val isRunningRobinHoodPing: Boolean = false,
    val onlineState: OnlineConfigsUiState = OnlineConfigsUiState(),
    val iranGeoStatus: IranGeoStatus = IranGeoStatus(),
    val isUpdatingIranGeo: Boolean = false,
    val diagnosticsResult: DeviceAndNetworkScanResult = DeviceAndNetworkScanResult(),
    val isScanningNetwork: Boolean = false,
    val speedTestResult: LiveSpeedTestResult = LiveSpeedTestResult(),
    val torStatus: TorStatusSnapshot = TorStatusSnapshot(),
    val firefoxState: FirefoxVpnUiState = FirefoxVpnUiState(),
    val themePreset: AzadiThemePreset = AzadiThemePreset.OCEAN_GLASS,
    val termsAccepted: Boolean = false,
    val showCinematicIntro: Boolean = true,
    val languageCode: String = "system",
    val donationMinutes: Int = 120,
    val showDonationDialog: Boolean = false,
    val showChannelReminderDialog: Boolean = false,
    val activeAdminPopup: AdminPopupData? = null,
    val snackbarMessage: String? = null
)

class AzadiViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        const val ADMIN_PANEL = "https://hajirobot.ir/azadiclinet-admin/"
        const val ADMIN_CONTENT_API = ADMIN_PANEL + "api/mobile-content.php"
        const val DONATE_URL = "https://hanista.r1s.ir/donate"
        const val PRIVACY_URL = "https://hajirobot.ir/terms"
        const val SUPPORT_URL = "https://hajirobot.ir/ahmadiapps/ticket/"
        const val SUB_GENERATOR_URL = "https://r1s.ir/myconfigs"
        const val SHARE_APP_URL = "https://hajirobot.ir/azadiclinet"
    }

    private val app = application
    private val settings = app.getSharedPreferences("azadi_settings", Context.MODE_PRIVATE)
    private val onboardingPrefs = app.getSharedPreferences("azadi_onboarding", Context.MODE_PRIVATE)
    private val firefoxPrefs = app.getSharedPreferences("azadi_firefox_vpn", Context.MODE_PRIVATE)
    private val mainPrefs = app.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
    private val vpnPrefsRepo = VpnPreferencesRepository(app)
    private val onlineClient = OnlineConfigsClient(app)
    private val iranGeoManager = IranGeoManager(app)
    private val networkInspector = NetworkAndDeviceInspector(app)
    private val firefoxClient = FirefoxVpnClient(app)

    val updateCoordinator = AppUpdateCoordinator(app, viewModelScope)
    val updateState: StateFlow<UpdateUiState> = updateCoordinator.state

    private val _uiState = MutableStateFlow(loadInitialUiState())
    val uiState: StateFlow<AzadiUiState> = _uiState.asStateFlow()

    private val uid = Process.myUid()
    private var sessionBaseRx = 0L
    private var sessionBaseTx = 0L
    private var lastSampleRx = 0L
    private var lastSampleTx = 0L
    private var lastSampleTimeMs = 0L
    private var wasRunning = false
    private var isFetchingAdmin = false
    private var autoConnectAttempted = false

    init {
        recordUsageAndCheckTimers()
        startTelemetryLoop()
        startTorStatusLoop()
        refreshConfigs()
        refreshAdminContent()
        loadInitialOnlineCache()
        autoRefreshIranDatIfNeeded()
        scheduleAutoSyncIfDue()
        updateCoordinator.checkForUpdates(manual = false)
    }

    private fun loadInitialUiState(): AzadiUiState {
        val savedConfig = mainPrefs.getString("config", "").orEmpty()
        val lang = settings.getString("language", "system") ?: "system"
        val themePreset = AzadiThemePreset.fromId(settings.getString("theme_id", AzadiThemePreset.OCEAN_GLASS.id))
        val termsAccepted = onboardingPrefs.getBoolean("terms_accepted_v1", false)
        val donationMin = settings.getInt("donation_minutes", 120)
        val sources = ConfigCatalog.userSources(app).sorted()
        val vpnSettings = vpnPrefsRepo.load()
        val onlineUrl = onlineClient.getServerUrl()
        val onlineKey = onlineClient.getApiKey()
        val cached = onlineClient.loadCached()
        val iranStatus = iranGeoManager.status()
        val localDiag = networkInspector.collectLocalDeviceSnapshot()
        val fxAccount = firefoxClient.loadSavedAccount()
        val fxMode = UpstreamTransportMode.fromId(
            firefoxPrefs.getString("transport_mode", UpstreamTransportMode.DIRECT_TLS_FRAGMENT.id)
        )
        val fxPort = firefoxPrefs.getInt("local_port", 10808)
        val fxFragment = firefoxPrefs.getInt("fragment_size", 40)
        val fxDoh = firefoxPrefs.getString("doh_url", vpnSettings.dohUrl).orEmpty().ifBlank { vpnSettings.dohUrl }

        return AzadiUiState(
            isConnected = AzadiVpn.running,
            currentConfig = savedConfig,
            selectedServerName = resolveDisplayName(savedConfig),
            selectedServerEndpoint = resolveEndpoint(savedConfig),
            userSources = sources,
            vpnSettings = vpnSettings,
            onlineState = OnlineConfigsUiState(
                serverUrl = onlineUrl,
                apiKey = onlineKey,
                items = cached?.items ?: emptyList(),
                sources = cached?.sources ?: emptyList(),
                protocols = cached?.protocols ?: emptyList(),
                countries = cached?.countries ?: emptyList(),
                syncStatus = cached?.syncStatus,
                isFromCache = cached != null,
                lastFetchedAtMillis = cached?.fetchedAtMillis ?: 0L,
                removedCount = onlineClient.getRemovedIds().size,
                lastSinceId = cached?.lastSinceId ?: onlineClient.getLastSinceId(),
                lastHttpStatus = cached?.lastHttpStatus ?: 0,
                statusMessage = if (cached != null) "نمایش ${cached.items.size} کانفیگ از حافظه آفلاین" else ""
            ),
            iranGeoStatus = iranStatus,
            diagnosticsResult = localDiag,
            speedTestResult = LiveSpeedTestResult(
                delayTargetUrl = vpnSettings.delayTestUrl,
                downloadTargetUrl = vpnSettings.speedTestDownloadUrl
            ),
            firefoxState = FirefoxVpnUiState(
                account = fxAccount,
                transportMode = fxMode,
                localPort = fxPort,
                dohUrl = fxDoh,
                fragmentSize = fxFragment,
                upstreamSocksHost = firefoxPrefs.getString("upstream_host", "").orEmpty(),
                upstreamSocksPort = firefoxPrefs.getInt("upstream_port", 1080),
                upstreamSocksUser = firefoxPrefs.getString("upstream_user", "").orEmpty(),
                upstreamSocksPass = firefoxPrefs.getString("upstream_pass", "").orEmpty(),
                proxyStats = LocalSocksProxyEngine.snapshot()
            ),
            themePreset = themePreset,
            termsAccepted = termsAccepted,
            showCinematicIntro = true,
            languageCode = lang,
            donationMinutes = donationMin
        )
    }

    private fun loadInitialOnlineCache() {
        val url = onlineClient.getServerUrl()
        if (url.isNotBlank()) {
            refreshOnlineConfigs(silent = true, incremental = true)
        }
    }

    private fun scheduleAutoSyncIfDue() {
        val vpn = _uiState.value.vpnSettings
        val intervalMs = vpn.autoSyncIntervalHours.coerceIn(1, 168) * 3_600_000L
        if (vpn.lastAutoSyncMillis == 0L || System.currentTimeMillis() - vpn.lastAutoSyncMillis >= intervalMs) {
            vpnPrefsRepo.markAutoSyncCompleted()
            if (vpn.autoRemoveBrokenConfigs) {
                viewModelScope.launch {
                    delay(4500L)
                    purgeBrokenConfigs(silent = true)
                }
            }
        }
    }

    private fun startTorStatusLoop() {
        viewModelScope.launch {
            while (true) {
                val active = _uiState.value.currentConfig
                val snap = withContext(Dispatchers.IO) { networkInspector.probeTorStatus(active) }
                _uiState.update { it.copy(torStatus = snap) }
                delay(3500L)
            }
        }
    }

    private fun autoRefreshIranDatIfNeeded() {
        val vpn = _uiState.value.vpnSettings
        val status = iranGeoManager.status()
        val staleMs = System.currentTimeMillis() - status.lastUpdatedMillis
        if ((vpn.iranRoutingEnabled && !status.installed) ||
            (status.installed && status.autoUpdateEnabled && staleMs > 24 * 60 * 60 * 1000L)
        ) {
            updateIranDat(force = false, silent = true)
        }
    }

    private fun resolveDisplayName(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "کانفیگی انتخاب نشده است"
            trimmed.equals("tor", ignoreCase = true) -> "AzadiVPN • شبکه Tor (داخلی)"
            trimmed.equals("aether", ignoreCase = true) -> "AzadiVPN • Aether v2.5.2 (MASQUE HTTP/3)"
            trimmed.equals("psiphon", ignoreCase = true) -> "AzadiVPN • زنجیر Psiphon / Aether"
            Config.isChainConfig(trimmed) -> runCatching {
                val hops = Config.parseChainHops(trimmed)
                val label = ConfigCatalog.displayName(trimmed)
                "$label (${hops.size} گره)"
            }.getOrDefault("AzadiVPN • اتصال زنجیره‌ای")
            else -> runCatching { ConfigCatalog.displayName(trimmed) }.getOrDefault("AzadiVPN • سرور انتخاب‌شده")
        }
    }

    private fun resolveEndpoint(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ""
            trimmed.equals("tor", ignoreCase = true) -> "127.0.0.1:9050"
            trimmed.equals("aether", ignoreCase = true) || trimmed.equals("psiphon", ignoreCase = true) -> "127.0.0.1:1819"
            else -> Config.endpointLabel(trimmed)
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                val running = AzadiVpn.running
                val now = System.currentTimeMillis()
                val rawRx = TrafficStats.getUidRxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }
                val rawTx = TrafficStats.getUidTxBytes(uid).let { if (it == TrafficStats.UNSUPPORTED.toLong()) 0L else it }

                if (running && !wasRunning) {
                    sessionBaseRx = rawRx
                    sessionBaseTx = rawTx
                    lastSampleRx = rawRx
                    lastSampleTx = rawTx
                    lastSampleTimeMs = now
                } else if (!running && wasRunning) {
                    lastSampleRx = rawRx
                    lastSampleTx = rawTx
                    lastSampleTimeMs = now
                }
                wasRunning = running

                val elapsedSec = if (running && AzadiVpn.startedAtMillis > 0L) {
                    ((now - AzadiVpn.startedAtMillis) / 1000L).coerceAtLeast(0L)
                } else 0L

                val dtMs = (now - lastSampleTimeMs).coerceAtLeast(1L)
                val rxRate = if (running && lastSampleTimeMs > 0L) {
                    (((rawRx - lastSampleRx).coerceAtLeast(0L) * 1000L) / dtMs)
                } else 0L
                val txRate = if (running && lastSampleTimeMs > 0L) {
                    (((rawTx - lastSampleTx).coerceAtLeast(0L) * 1000L) / dtMs)
                } else 0L

                lastSampleRx = rawRx
                lastSampleTx = rawTx
                lastSampleTimeMs = now

                val sessionRx = if (running) (rawRx - sessionBaseRx).coerceAtLeast(0L) else 0L
                val sessionTx = if (running) (rawTx - sessionBaseTx).coerceAtLeast(0L) else 0L
                val proxySnap = LocalSocksProxyEngine.snapshot()
                val liveSnapshot = networkInspector.collectLocalDeviceSnapshot()

                _uiState.update { state ->
                    val updatedHistory = if (running) {
                        (state.speedHistory + TrafficSample(rxRate, txRate)).takeLast(30)
                    } else {
                        emptyList()
                    }
                    state.copy(
                        isConnected = running,
                        elapsedSeconds = elapsedSec,
                        downloadSpeedBps = rxRate,
                        uploadSpeedBps = txRate,
                        sessionRxBytes = sessionRx,
                        sessionTxBytes = sessionTx,
                        totalUidRxBytes = rawRx,
                        totalUidTxBytes = rawTx,
                        speedHistory = updatedHistory,
                        diagnosticsResult = state.diagnosticsResult.copy(
                            vpnActive = liveSnapshot.vpnActive,
                            connectionType = liveSnapshot.connectionType,
                            systemDnsServers = liveSnapshot.systemDnsServers,
                            localIp = liveSnapshot.localIp,
                            linkDownstreamKbps = liveSnapshot.linkDownstreamKbps,
                            linkUpstreamKbps = liveSnapshot.linkUpstreamKbps
                        ),
                        firefoxState = state.firefoxState.copy(proxyStats = proxySnap)
                    )
                }

                val vpnErr = AzadiVpn.lastError
                if (!vpnErr.isNullOrBlank()) {
                    AzadiVpn.lastError = null
                    showSnackbar("خطای VPN: $vpnErr")
                }

                delay(1000L)
            }
        }
    }

    // --- Intro, Terms & Theme ---

    fun dismissCinematicIntro() {
        _uiState.update { it.copy(showCinematicIntro = false) }
    }

    fun acceptTermsFirstLaunch() {
        onboardingPrefs.edit().putBoolean("terms_accepted_v1", true).apply()
        _uiState.update { it.copy(termsAccepted = true) }
    }

    fun setThemePreset(preset: AzadiThemePreset) {
        settings.edit().putString("theme_id", preset.id).apply()
        _uiState.update { it.copy(themePreset = preset) }
        showSnackbar("پوسته برنامه تغییر یافت")
    }

    fun consumeAutoConnectOnLaunch(): Boolean {
        if (autoConnectAttempted || AzadiVpn.running) return false
        autoConnectAttempted = true
        return _uiState.value.vpnSettings.autoConnectOnLaunch
    }

    fun selectConfig(rawConfig: String) {
        val trimmed = rawConfig.trim()
        mainPrefs.edit().putString("config", trimmed).apply()
        _uiState.update {
            it.copy(
                currentConfig = trimmed,
                selectedServerName = resolveDisplayName(trimmed),
                selectedServerEndpoint = resolveEndpoint(trimmed)
            )
        }
    }

    private fun buildConfigOptions(): Config.BuildOptions {
        val vpn = _uiState.value.vpnSettings
        return Config.BuildOptions().apply {
            primaryDns = vpn.primaryDns
            secondaryDns = vpn.secondaryDns
            bypassDomains = vpn.bypassDomains
            proxyDomains = vpn.proxyDomains
            blockIpv6 = vpn.blockIpv6Leaks
            iranRoutingEnabled = vpn.iranRoutingEnabled
            iranDatAvailable = iranGeoManager.status().installed
            defaultFingerprint = vpn.defaultTlsFingerprint
            cipherSuites = vpn.cipherSuites
            allowUnencryptedPublic = vpn.allowUnencryptedPublicLinks
            echEnabled = vpn.aether.echEnabled
            aetherCarrierOutput = vpn.aether.carrierOutput
            carrierExitHost = vpn.aether.carrierExitHost
            carrierExitPort = vpn.aether.carrierExitPort
            carrierExitUser = vpn.aether.carrierExitUsername
            carrierExitPass = vpn.aether.carrierExitPassword
            universalTorChain = vpn.universalTorPsiphonChain || vpn.aether.psiphonChaining
        }
    }

    fun validateAndPrepareConfig(rawConfig: String): Result<String> {
        val selected = rawConfig.trim()
        if (selected.isEmpty()) {
            return Result.failure(IllegalArgumentException("ابتدا یک کانفیگ وارد یا انتخاب کنید"))
        }
        val opts = buildConfigOptions()
        return runCatching {
            Config.buildWithAdvancedOptions(selected, opts)
            selectConfig(selected)
            selected
        }
    }

    fun connectFastestServer(onReadyToConnect: (String) -> Unit) {
        if (_uiState.value.isFindingBestServer) return
        _uiState.update { it.copy(isFindingBestServer = true) }
        viewModelScope.launch {
            try {
                val candidateEntries = withContext(Dispatchers.IO) {
                    val current = _uiState.value.entries
                    val loaded = if (current.isNotEmpty()) current else runCatching { syncManagedConfigs(); ConfigCatalog.fetch(app) }.getOrDefault(emptyList())
                    val onlineCandidates = _uiState.value.onlineState.items
                        .filter { it.isCompatible }
                        .map { ConfigCatalog.Entry(it.name, it.rawConfig, it.sourceName.ifBlank { "آنلاین" }) }
                    (loaded + onlineCandidates).distinctBy { it.config }
                }

                if (candidateEntries.isEmpty()) {
                    showSnackbar("سروری برای بررسی سرعت یافت نشد؛ لطفاً ابتدا اشتراک‌ها را به‌روزرسانی کنید.")
                    return@launch
                }

                val testBatch = candidateEntries.take(25)
                val semaphore = Semaphore(5) // RobinHood 5-at-a-time concurrency
                val pingUpdates = mutableMapOf<String, String>()
                val measured: List<Pair<ConfigCatalog.Entry, Long>> = withContext(Dispatchers.IO) {
                    coroutineScope {
                        testBatch.map { entry ->
                            async {
                                semaphore.withPermit {
                                    val ms = runCatching { ConfigCatalog.pingMillis(entry.config) }.getOrNull()
                                    if (ms != null) {
                                        synchronized(pingUpdates) { pingUpdates[entry.config] = "$ms ms" }
                                        entry to ms
                                    } else {
                                        synchronized(pingUpdates) { pingUpdates[entry.config] = "قطع" }
                                        null
                                    }
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        entries = if (state.entries.isEmpty()) candidateEntries else state.entries,
                        pingResults = state.pingResults + pingUpdates
                    )
                }

                val opts = buildConfigOptions()
                val best = measured
                    .sortedBy { it.second }
                    .firstOrNull { (entry, _) ->
                        runCatching {
                            Config.buildWithAdvancedOptions(entry.config, opts)
                            true
                        }.getOrDefault(false)
                    }

                if (best != null) {
                    val (entry, ms) = best
                    selectConfig(entry.config)
                    showSnackbar("سریع‌ترین سرور انتخاب شد: ${entry.name} ($ms ms)")
                    onReadyToConnect(entry.config)
                } else {
                    showSnackbar("هیچ‌یک از سرورها در آزمایش پینگ پاسخ ندادند")
                }
            } finally {
                _uiState.update { it.copy(isFindingBestServer = false) }
            }
        }
    }

    fun startVpnService(context: Context, validatedConfig: String) {
        val service = Intent(context, AzadiVpn::class.java).putExtra("config", validatedConfig)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(service)
        } else {
            context.startService(service)
        }
        showSnackbar("درخواست اتصال ارسال شد")
    }

    fun stopVpnService(context: Context) {
        context.startService(Intent(context, AzadiVpn::class.java).setAction("stop"))
        showSnackbar("درخواست قطع اتصال ارسال شد")
    }

    fun saveUserConfig(rawValue: String, customName: String = "") {
        val value = rawValue.trim()
        if (value.isEmpty()) {
            showSnackbar("لینک یا کانفیگ را وارد کنید")
            return
        }
        if (value.startsWith("https://")) {
            addSubscriptionSource(value)
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { ConfigCatalog.addConfig(app, customName, value) }
            }
            res.onSuccess {
                selectConfig(value)
                showSnackbar("کانفیگ با موفقیت ذخیره شد")
                refreshConfigs()
            }.onFailure { err ->
                showSnackbar("ذخیره کانفیگ ناموفق بود: ${err.message}")
            }
        }
    }

    fun removeUserConfig(config: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { ConfigCatalog.removeConfig(app, config) }
            }
            refreshConfigs()
            showSnackbar("کانفیگ حذف شد")
        }
    }

    fun addSubscriptionSource(url: String) {
        val trimmed = url.trim()
        runCatching {
            ConfigCatalog.addSource(app, trimmed)
        }.onSuccess {
            _uiState.update { it.copy(userSources = ConfigCatalog.userSources(app).sorted()) }
            showSnackbar("اشتراک HTTPS اضافه شد")
            refreshConfigs()
        }.onFailure { err ->
            showSnackbar(err.message ?: "نشانی اشتراک معتبر نیست")
        }
    }

    fun removeSubscriptionSource(url: String) {
        ConfigCatalog.removeSource(app, url)
        _uiState.update { it.copy(userSources = ConfigCatalog.userSources(app).sorted()) }
        showSnackbar("اشتراک حذف شد")
        refreshConfigs()
    }

    private fun mergeWithOnlineCatalog(baseEntries: List<ConfigCatalog.Entry>): List<ConfigCatalog.Entry> {
        val onlineEntries = _uiState.value.onlineState.items
            .filter { it.isCompatible }
            .map {
                val tag = it.sourceName.ifBlank { it.sourceIdentifier }.ifBlank { "آنلاین" }
                ConfigCatalog.Entry(it.name, it.rawConfig, tag)
            }
        return (baseEntries + onlineEntries).distinctBy { it.config }
    }

    /**
     * Imports approved configs from the shared admin database into the local catalogue.
     * Each item is de-duplicated by ConfigCatalog and tagged with its managed category.
     */
    private fun syncManagedConfigs() {
        val key = onlineClient.getApiKey()
        if (key.length < 32) return
        val managed = AdminPanelBridge(
            "https://hajirobot.ir/admin-panel-php74/mobile-api.php",
            key
        ).configs(200)
        managed.forEach { item ->
            if (item.uri.isNotBlank()) {
                val label = listOf(item.category, item.name).filter { it.isNotBlank() }.joinToString(" · ")
                runCatching { ConfigCatalog.addConfig(app, label, item.uri) }
            }
        }
    }

    fun refreshConfigs() {
        if (_uiState.value.isRefreshingConfigs) return
        _uiState.update {
            it.copy(
                isRefreshingConfigs = true,
                catalogStatus = "در حال دریافت کانفیگ‌ها…"
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ConfigCatalog.fetch(app) }
            }
            result.onSuccess { loaded ->
                val merged = mergeWithOnlineCatalog(loaded)
                val unavailable = ConfigCatalog.unavailableSources
                val failNote = if (unavailable == 0) "" else " · $unavailable منبع در دسترس نبود"
                val timeStr = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis())
                val updatedSettings = vpnPrefsRepo.markAutoSyncCompleted()
                _uiState.update {
                    it.copy(
                        isRefreshingConfigs = false,
                        entries = merged,
                        vpnSettings = updatedSettings,
                        unavailableSources = unavailable,
                        catalogStatus = "به‌روزرسانی شد · ${merged.size} کانفیگ$failNote · $timeStr"
                    )
                }
                if (updatedSettings.autoRemoveBrokenConfigs) {
                    purgeBrokenConfigs(silent = true)
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isRefreshingConfigs = false,
                        catalogStatus = "دریافت ناموفق بود؛ اتصال اینترنت یا نشانی اشتراک‌ها را بررسی کنید."
                    )
                }
            }
        }
    }

    fun purgeBrokenConfigs(silent: Boolean = false) {
        if (_uiState.value.isPurgingBrokenConfigs) return
        val currentEntries = _uiState.value.entries
        if (currentEntries.isEmpty()) return
        _uiState.update { it.copy(isPurgingBrokenConfigs = true) }
        viewModelScope.launch {
            try {
                val semaphore = Semaphore(6)
                val pingUpdates = mutableMapOf<String, String>()
                val brokenSet = mutableSetOf<String>()
                withContext(Dispatchers.IO) {
                    coroutineScope {
                        currentEntries.take(60).map { entry ->
                            async {
                                semaphore.withPermit {
                                    val valid = runCatching {
                                        Config.buildWithAdvancedOptions(entry.config, buildConfigOptions())
                                        true
                                    }.getOrDefault(false)
                                    val ms = if (valid) {
                                        runCatching { ConfigCatalog.pingMillis(entry.config) }.getOrNull()
                                    } else {
                                        null
                                    }
                                    if (!valid || ms == null) {
                                        synchronized(brokenSet) { brokenSet.add(entry.config) }
                                        synchronized(pingUpdates) { pingUpdates[entry.config] = "قطع" }
                                        if (entry.source == "کاربر") {
                                            runCatching { ConfigCatalog.removeConfig(app, entry.config) }
                                        }
                                    } else {
                                        synchronized(pingUpdates) { pingUpdates[entry.config] = "$ms ms" }
                                    }
                                }
                            }
                        }.awaitAll()
                    }
                }
                val remaining = currentEntries.filterNot { brokenSet.contains(it.config) }
                _uiState.update { state ->
                    state.copy(
                        entries = remaining,
                        pingResults = state.pingResults + pingUpdates,
                        catalogStatus = "پاکسازی انجام شد · ${remaining.size} کانفیگ سالم (${brokenSet.size} مورد خراب حذف شد)"
                    )
                }
                if (!silent) {
                    showSnackbar("${brokenSet.size} کانفیگ خراب/نامعتبر حذف شد")
                }
            } finally {
                _uiState.update { it.copy(isPurgingBrokenConfigs = false) }
            }
        }
    }

    fun measurePing(entry: ConfigCatalog.Entry) {
        _uiState.update { state ->
            state.copy(pingResults = state.pingResults + (entry.config to "…"))
        }
        viewModelScope.launch {
            val label = withContext(Dispatchers.IO) {
                runCatching { "${ConfigCatalog.pingMillis(entry.config)} ms" }.getOrDefault("قطع")
            }
            _uiState.update { state ->
                state.copy(pingResults = state.pingResults + (entry.config to label))
            }
        }
    }

    // --- Iran Geo-Routing (iran.dat) & Advanced VPN Rules ---

    fun setIranRoutingEnabled(enabled: Boolean) {
        val next = vpnPrefsRepo.setIranRoutingEnabled(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        if (enabled && !iranGeoManager.status().installed) {
            showSnackbar("مسیریابی ایران فعال شد؛ در حال دریافت iran.dat از CDN…")
            updateIranDat(force = false, silent = false)
        } else {
            showSnackbar(if (enabled) "مسیریابی هوشمند ایران فعال شد" else "مسیریابی ایران غیرفعال شد")
        }
    }

    fun setIranGeoAutoUpdate(enabled: Boolean) {
        val updated = iranGeoManager.setAutoUpdateEnabled(enabled)
        _uiState.update { it.copy(iranGeoStatus = updated) }
    }

    fun updateIranDat(force: Boolean = true, silent: Boolean = false) {
        if (_uiState.value.isUpdatingIranGeo) return
        _uiState.update { it.copy(isUpdatingIranGeo = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { iranGeoManager.updateIranDat(force) }
            result.onSuccess { (status, updatedNow) ->
                _uiState.update { it.copy(isUpdatingIranGeo = false, iranGeoStatus = status) }
                if (!silent) {
                    showSnackbar(
                        if (updatedNow) "دیتابیس iran.dat با تأیید SHA-256 به‌روزرسانی شد"
                        else "فایل iran.dat شما هم‌اکنون کاملاً به‌روز است"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isUpdatingIranGeo = false, iranGeoStatus = iranGeoManager.status()) }
                if (!silent) {
                    showSnackbar("خطا در دریافت iran.dat: ${err.message}")
                }
            }
        }
    }

    fun setAutoConnectOnLaunch(enabled: Boolean) {
        val next = vpnPrefsRepo.setAutoConnectOnLaunch(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar(if (enabled) "اتصال خودکار هنگام اجرا فعال شد" else "اتصال خودکار غیرفعال شد")
    }

    fun setSmartBestServer(enabled: Boolean) {
        val next = vpnPrefsRepo.setSmartBestServer(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
    }

    fun setBlockIpv6Leaks(enabled: Boolean) {
        val next = vpnPrefsRepo.setBlockIpv6Leaks(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("محافظت نشت IPv6 در اتصال بعدی اعمال می‌شود")
    }

    fun setKillSwitchBlocking(enabled: Boolean) {
        val next = vpnPrefsRepo.setKillSwitchBlocking(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("حالت جلوگیری از نشت ترافیک در اتصال بعدی اعمال می‌شود")
    }

    fun saveDnsSettings(primary: String, secondary: String) {
        vpnPrefsRepo.setDns(primary, secondary)
            .onSuccess { updated ->
                _uiState.update { it.copy(vpnSettings = updated) }
                showSnackbar("تنظیمات DNS ذخیره شد")
            }
            .onFailure { err ->
                showSnackbar(err.message ?: "نشانی DNS نامعتبر است")
            }
    }

    fun saveDohUrl(url: String) {
        vpnPrefsRepo.setDohUrl(url)
            .onSuccess { updated ->
                firefoxPrefs.edit().putString("doh_url", updated.dohUrl).apply()
                _uiState.update {
                    it.copy(
                        vpnSettings = updated,
                        firefoxState = it.firefoxState.copy(dohUrl = updated.dohUrl)
                    )
                }
                showSnackbar("نشانی DNS رمزگذاری‌شده (DoH) ذخیره شد")
            }
            .onFailure { err ->
                showSnackbar(err.message ?: "نشانی DoH معتبر نیست")
            }
    }

    fun saveDomainRules(bypassRaw: String, proxyRaw: String) {
        val next = vpnPrefsRepo.setDomainRules(bypassRaw, proxyRaw)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("قوانین مسیریابی دامنه‌ها ذخیره شد")
    }

    fun saveSplitTunnel(mode: String, packages: Set<String>) {
        val next = vpnPrefsRepo.setSplitTunnel(mode, packages)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("تنظیمات Split Tunneling ذخیره شد")
    }

    fun loadInstalledApps() {
        if (_uiState.value.isLoadingApps) return
        _uiState.update { it.copy(isLoadingApps = true) }
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                runCatching { vpnPrefsRepo.loadInstalledLaunchableApps() }.getOrDefault(emptyList())
            }
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    // --- Aether v2.5.2 (MASQUE HTTP/3), CipherSuites, Chain & RobinHood 5x Ping ---

    fun saveTlsSecurityOptions(fingerprint: String, cipherSuites: String, allowUnencryptedPublic: Boolean) {
        val next = vpnPrefsRepo.setTlsSecurityOptions(fingerprint, cipherSuites, allowUnencryptedPublic)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("تنظیمات فینگرپرینت و cipherSuites ذخیره شد")
    }

    fun setUniversalTorPsiphonChain(enabled: Boolean) {
        val next = vpnPrefsRepo.setUniversalTorPsiphonChain(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar(if (enabled) "زنجیر سراسری Tor / Psiphon فعال شد" else "زنجیر سراسری غیرفعال شد")
    }

    fun setTvModeEnabled(enabled: Boolean) {
        val next = vpnPrefsRepo.setTvModeEnabled(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar(if (enabled) "حالت نمایش تلویزیون (Android TV) فعال شد" else "حالت عادی موبایل فعال شد")
    }

    fun setAutoSyncIntervalHours(hours: Int) {
        val next = vpnPrefsRepo.setAutoSyncIntervalHours(hours)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("بازه به‌روزرسانی خودکار روی هر ${next.autoSyncIntervalHours} ساعت تنظیم شد")
    }

    fun setAutoRemoveBrokenConfigs(enabled: Boolean) {
        val next = vpnPrefsRepo.setAutoRemoveBrokenConfigs(enabled)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar(if (enabled) "حذف خودکار کانفیگ‌های خراب فعال شد" else "حذف خودکار غیرفعال شد")
    }

    fun setDiagnosticProbeUrls(delayUrl: String, speedUrl: String, infoUrl: String) {
        val next = vpnPrefsRepo.setDiagnosticProbeUrls(delayUrl, speedUrl, infoUrl)
        _uiState.update {
            it.copy(
                vpnSettings = next,
                speedTestResult = it.speedTestResult.copy(
                    delayTargetUrl = next.delayTestUrl,
                    downloadTargetUrl = next.speedTestDownloadUrl
                )
            )
        }
        showSnackbar("نشانی‌های تست تاخیر، سرعت و اطلاعات اتصال ذخیره شد")
    }

    fun setFontPreset(preset: String) {
        val next = vpnPrefsRepo.setFontPreset(preset)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("فونت برنامه تغییر یافت")
    }

    fun saveAetherConfig(config: AetherConfig) {
        val next = vpnPrefsRepo.saveAetherConfig(config)
        _uiState.update { it.copy(vpnSettings = next) }
        showSnackbar("تنظیمات Aether v2.5.2 و پروفایل‌های WARP ذخیره شد (SNI: ${next.aether.sni})")
    }

    fun testMasqueSnisForMci() {
        if (_uiState.value.isTestingMasqueSnis) return
        val currentSni = _uiState.value.vpnSettings.aether.sni
        val targets = (listOf(currentSni) + AetherConfig.MCI_MASQUE_SNIS)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        _uiState.update {
            it.copy(
                isTestingMasqueSnis = true,
                sniPingResults = targets.associateWith { "در حال تست…" }
            )
        }
        viewModelScope.launch {
            for (sni in targets) {
                val label = withContext(Dispatchers.IO) {
                    runCatching {
                        val started = System.nanoTime()
                        Socket().use { sock ->
                            sock.connect(InetSocketAddress(sni, 443), 3000)
                        }
                        val ms = (System.nanoTime() - started) / 1_000_000
                        "$ms ms ✓"
                    }.getOrDefault("ناموفق")
                }
                _uiState.update { state ->
                    state.copy(sniPingResults = state.sniPingResults + (sni to label))
                }
            }
            _uiState.update { it.copy(isTestingMasqueSnis = false) }
            showSnackbar("تست SNIهای MASQUE برای همراه اول کامل شد")
        }
    }

    fun saveAndConnectChain(
        hops: List<String>,
        chainName: String,
        connectNow: Boolean,
        onReadyToConnect: (String) -> Unit
    ) {
        if (hops.size < 2) {
            showSnackbar("برای ساخت زنجیر (Chain) حداقل ۲ مسیر انتخاب کنید")
            return
        }
        val cleanName = chainName.trim().ifBlank { "AzadiVPN • Chain (${hops.size})" }
        val encoded = Config.encodeChainUri(hops, cleanName)
        val validation = validateAndPrepareConfig(encoded)
        validation.onFailure { err ->
            showSnackbar("خطا در زنجیر: ${err.message}")
        }.onSuccess { link ->
            val updated = vpnPrefsRepo.saveActiveChainHops(hops)
            _uiState.update { it.copy(vpnSettings = updated) }
            saveUserConfig(link, cleanName)
            if (connectNow) {
                onReadyToConnect(link)
            }
        }
    }

    fun runRobinHoodAutoPing(autoConnectFastest: Boolean = false, onReadyToConnect: (String) -> Unit = {}) {
        if (_uiState.value.isRunningRobinHoodPing) return
        val list = _uiState.value.entries.take(35)
        if (list.isEmpty()) {
            showSnackbar("ابتدا لیست سرورها را دریافت کنید")
            return
        }
        _uiState.update { it.copy(isRunningRobinHoodPing = true) }
        viewModelScope.launch {
            val allMeasured = mutableListOf<Pair<ConfigCatalog.Entry, Long>>()
            try {
                // RobinHood: Auto 5-at-a-time real ping batches
                for (batch in list.chunked(5)) {
                    val batchMap = mutableMapOf<String, String>()
                    val measured = withContext(Dispatchers.IO) {
                        coroutineScope {
                            batch.map { entry ->
                                async {
                                    val ms = runCatching { ConfigCatalog.pingMillis(entry.config) }.getOrNull()
                                    if (ms != null) {
                                        synchronized(batchMap) { batchMap[entry.config] = "$ms ms" }
                                        entry to ms
                                    } else {
                                        synchronized(batchMap) { batchMap[entry.config] = "قطع" }
                                        null
                                    }
                                }
                            }.awaitAll().filterNotNull()
                        }
                    }
                    allMeasured.addAll(measured)
                    _uiState.update { state ->
                        state.copy(pingResults = state.pingResults + batchMap)
                    }
                }
                val fastest = allMeasured.minByOrNull { it.second }
                if (fastest != null) {
                    val (entry, ms) = fastest
                    selectConfig(entry.config)
                    showSnackbar("RobinHood 5x: سریع‌ترین سرور ${entry.name} ($ms ms)")
                    if (autoConnectFastest) {
                        onReadyToConnect(entry.config)
                    }
                } else {
                    showSnackbar("در تست ۵تایی سروری پاسخ نداد")
                }
            } finally {
                _uiState.update { it.copy(isRunningRobinHoodPing = false) }
            }
        }
    }

    // --- Live IP, DNS & Device Diagnostics ---

    fun runLiveDiagnosticsScan() {
        if (_uiState.value.isScanningNetwork) return
        _uiState.update { it.copy(isScanningNetwork = true) }
        viewModelScope.launch {
            val vpn = _uiState.value.vpnSettings
            val scanned = withContext(Dispatchers.IO) {
                networkInspector.performFullLiveScan(vpn.dohUrl, vpn.connectionInfoUrl)
            }
            _uiState.update {
                it.copy(
                    isScanningNetwork = false,
                    diagnosticsResult = scanned
                )
            }
        }
    }

    fun runLiveSpeedAndDelayTest() {
        if (_uiState.value.speedTestResult.isRunning) return
        val vpn = _uiState.value.vpnSettings
        _uiState.update {
            it.copy(
                speedTestResult = it.speedTestResult.copy(
                    isRunning = true,
                    errorMessage = null,
                    delayTargetUrl = vpn.delayTestUrl,
                    downloadTargetUrl = vpn.speedTestDownloadUrl
                )
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                networkInspector.measureLiveSpeedAndDelay(vpn.delayTestUrl, vpn.speedTestDownloadUrl)
            }
            _uiState.update { it.copy(speedTestResult = result) }
        }
    }

    fun refreshTorStatus() {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                networkInspector.probeTorStatus(_uiState.value.currentConfig)
            }
            _uiState.update { it.copy(torStatus = snap) }
        }
    }

    // --- Mozilla Firefox VPN (Arman Core) & Local Proxy ---

    fun createFirefoxOAuthUrl(): String = firefoxClient.createPkceAuthorizeUrl()

    fun submitFirefoxTokenOrRedirect(input: String) {
        if (_uiState.value.firefoxState.isAuthenticating) return
        _uiState.update {
            it.copy(firefoxState = it.firefoxState.copy(isAuthenticating = true, statusMessage = "در حال دریافت توکن از Guardian موزیلا…"))
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { firefoxClient.activateWithTokenOrRedirect(input) }
            res.onSuccess { account ->
                _uiState.update {
                    it.copy(
                        firefoxState = it.firefoxState.copy(
                            account = account,
                            isAuthenticating = false,
                            statusMessage = "حساب فایرفاکس و توکن ProxyPass فعال شد"
                        )
                    )
                }
                showSnackbar("احراز هویت Firefox ProxyPass با موفقیت انجام شد")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        firefoxState = it.firefoxState.copy(
                            isAuthenticating = false,
                            statusMessage = "خطا: ${err.message}"
                        )
                    )
                }
                showSnackbar("احراز هویت ناموفق بود: ${err.message}")
            }
        }
    }

    fun clearFirefoxAccount() {
        firefoxClient.clearAccount()
        _uiState.update {
            it.copy(
                firefoxState = it.firefoxState.copy(
                    account = firefoxClient.loadSavedAccount(),
                    statusMessage = "اطلاعات حساب فایرفاکس پاک شد"
                )
            )
        }
        showSnackbar("حساب فایرفاکس خارج شد")
    }

    fun fetchMozillaServers() {
        if (_uiState.value.firefoxState.isFetchingServers) return
        _uiState.update {
            it.copy(firefoxState = it.firefoxState.copy(isFetchingServers = true, statusMessage = "در حال دریافت سرورهای رسمی موزیلا…"))
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { firefoxClient.fetchMozillaServerList() }
            res.onSuccess { list ->
                _uiState.update { state ->
                    val currentSel = state.firefoxState.selectedServer ?: list.firstOrNull()
                    state.copy(
                        firefoxState = state.firefoxState.copy(
                            servers = list,
                            selectedServer = currentSel,
                            isFetchingServers = false,
                            statusMessage = "${list.size} سرور رسمی موزیلا دریافت شد"
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        firefoxState = it.firefoxState.copy(
                            isFetchingServers = false,
                            statusMessage = "خطا در دریافت سرورهای موزیلا: ${err.message}"
                        )
                    )
                }
                showSnackbar("دریافت سرورهای موزیلا ناموفق بود: ${err.message}")
            }
        }
    }

    fun selectMozillaCountry(code: String) {
        _uiState.update {
            it.copy(firefoxState = it.firefoxState.copy(selectedCountryCode = code))
        }
    }

    fun selectMozillaServer(server: MozillaVpnServer) {
        _uiState.update {
            it.copy(firefoxState = it.firefoxState.copy(selectedServer = server))
        }
        showSnackbar("سرور موزیلا انتخاب شد: ${server.countryName} (${server.cityName})")
    }

    fun pingAndPickBestMozillaServer() {
        val currentFx = _uiState.value.firefoxState
        if (currentFx.isPingingServers || currentFx.servers.isEmpty()) return
        val candidates = if (currentFx.selectedCountryCode.isBlank()) {
            currentFx.servers
        } else {
            currentFx.servers.filter { it.countryCode.equals(currentFx.selectedCountryCode, ignoreCase = true) }
        }.take(24)

        _uiState.update {
            it.copy(firefoxState = it.firefoxState.copy(isPingingServers = true, statusMessage = "در حال پینگ سرورهای موزیلا…"))
        }
        viewModelScope.launch {
            val semaphore = Semaphore(6)
            val measured = withContext(Dispatchers.IO) {
                coroutineScope {
                    candidates.map { srv ->
                        async {
                            semaphore.withPermit {
                                srv.copy(pingMs = firefoxClient.pingServerMillis(srv))
                            }
                        }
                    }.awaitAll()
                }
            }
            val mapByHostPort = measured.associateBy { "${it.hostname}:${it.port}" }
            val updatedAll = _uiState.value.firefoxState.servers.map { srv ->
                mapByHostPort["${srv.hostname}:${srv.port}"] ?: srv
            }
            val best = measured.filter { it.pingMs != null }.minByOrNull { it.pingMs ?: Long.MAX_VALUE }
            _uiState.update { state ->
                state.copy(
                    firefoxState = state.firefoxState.copy(
                        servers = updatedAll,
                        selectedServer = best ?: state.firefoxState.selectedServer,
                        isPingingServers = false,
                        statusMessage = if (best != null) {
                            "سریع‌ترین سرور موزیلا: ${best.countryName} · ${best.cityName} (${best.pingMs} ms)"
                        } else {
                            "هیچ سروری در تست پینگ پاسخ نداد"
                        }
                    )
                )
            }
        }
    }

    fun updateFirefoxProxyConfig(
        mode: UpstreamTransportMode,
        port: Int,
        dohUrl: String,
        fragmentSize: Int,
        upstreamHost: String,
        upstreamPort: Int,
        upstreamUser: String,
        upstreamPass: String
    ) {
        val safePort = port.coerceIn(1024, 65535)
        val safeFrag = fragmentSize.coerceIn(8, 256)
        val safeDoh = dohUrl.trim().takeIf { it.startsWith("https://") } ?: _uiState.value.vpnSettings.dohUrl
        val safeUpPort = upstreamPort.coerceIn(1, 65535)

        firefoxPrefs.edit()
            .putString("transport_mode", mode.id)
            .putInt("local_port", safePort)
            .putString("doh_url", safeDoh)
            .putInt("fragment_size", safeFrag)
            .putString("upstream_host", upstreamHost.trim())
            .putInt("upstream_port", safeUpPort)
            .putString("upstream_user", upstreamUser.trim())
            .putString("upstream_pass", upstreamPass)
            .apply()

        _uiState.update {
            it.copy(
                firefoxState = it.firefoxState.copy(
                    transportMode = mode,
                    localPort = safePort,
                    dohUrl = safeDoh,
                    fragmentSize = safeFrag,
                    upstreamSocksHost = upstreamHost.trim(),
                    upstreamSocksPort = safeUpPort,
                    upstreamSocksUser = upstreamUser.trim(),
                    upstreamSocksPass = upstreamPass
                )
            )
        }
    }

    fun startLocalProxy(onStarted: (() -> Unit)? = null) {
        val fx = _uiState.value.firefoxState
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    LocalSocksProxyEngine.start(
                        port = fx.localPort,
                        mode = fx.transportMode,
                        mozillaServer = fx.selectedServer,
                        proxyPassJwt = fx.account.proxyPassToken,
                        upstreamHost = fx.upstreamSocksHost,
                        upstreamPort = fx.upstreamSocksPort,
                        upstreamUser = fx.upstreamSocksUser,
                        upstreamPass = fx.upstreamSocksPass,
                        dohEndpoint = fx.dohUrl,
                        fragmentChunkSize = fx.fragmentSize
                    )
                }
            }
            res.onSuccess {
                _uiState.update {
                    it.copy(
                        firefoxState = it.firefoxState.copy(
                            proxyStats = LocalSocksProxyEngine.snapshot(),
                            statusMessage = "پروکسی محلی روی 127.0.0.1:${fx.localPort} فعال شد"
                        )
                    )
                }
                showSnackbar("پروکسی محلی روی پورت ${fx.localPort} فعال شد")
                onStarted?.invoke()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        firefoxState = it.firefoxState.copy(
                            proxyStats = LocalSocksProxyEngine.snapshot(),
                            statusMessage = "خطا در راه‌اندازی پروکسی: ${err.message}"
                        )
                    )
                }
                showSnackbar(err.message ?: "راه‌اندازی پروکسی محلی ناموفق بود")
            }
        }
    }

    fun stopLocalProxy() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LocalSocksProxyEngine.stop() }
            _uiState.update {
                it.copy(
                    firefoxState = it.firefoxState.copy(
                        proxyStats = LocalSocksProxyEngine.snapshot(),
                        statusMessage = "پروکسی محلی متوقف شد"
                    )
                )
            }
            showSnackbar("پروکسی محلی متوقف شد")
        }
    }

    fun connectVpnThroughLocalProxy(onReadyToConnect: (String) -> Unit) {
        val port = _uiState.value.firefoxState.localPort
        val localLink = "socks5://127.0.0.1:$port#AzadiVPN • Firefox Local Proxy"
        if (LocalSocksProxyEngine.snapshot().running) {
            onReadyToConnect(localLink)
        } else {
            startLocalProxy(onStarted = {
                onReadyToConnect(localLink)
            })
        }
    }

    // --- Online Configs API Section ---

    fun saveOnlineEndpoint(url: String, apiKey: String) {
        onlineClient.saveConnectionSettings(url, apiKey)
            .onSuccess { normalized ->
                _uiState.update {
                    it.copy(
                        onlineState = it.onlineState.copy(
                            serverUrl = normalized,
                            apiKey = apiKey.trim()
                        )
                    )
                }
                showSnackbar("نشانی سرور آنلاین ذخیره شد")
                refreshOnlineConfigs()
            }
            .onFailure { err ->
                showSnackbar(err.message ?: "نشانی سرور معتبر نیست")
            }
    }

    fun setOnlineFilters(protocol: String, country: String, source: String, query: String) {
        _uiState.update {
            it.copy(
                onlineState = it.onlineState.copy(
                    selectedProtocol = protocol,
                    selectedCountry = country,
                    selectedSource = source,
                    query = query
                )
            )
        }
        refreshOnlineConfigs(silent = true)
    }

    fun refreshOnlineConfigs(silent: Boolean = false, incremental: Boolean = false) {
        val current = _uiState.value.onlineState
        if (current.serverUrl.isBlank()) return
        _uiState.update {
            it.copy(
                onlineState = it.onlineState.copy(
                    isLoading = true,
                    lastErrorMessage = null,
                    statusMessage = if (incremental && current.lastSinceId > 0L) {
                        "در حال دریافت افزایشی (since_id=${current.lastSinceId})…"
                    } else {
                        "در حال دریافت کامل از پنل PHP…"
                    }
                )
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    onlineClient.fetchOnline(
                        protocol = current.selectedProtocol,
                        country = current.selectedCountry,
                        source = current.selectedSource,
                        query = current.query,
                        limit = 85,
                        incremental = incremental
                    )
                }
            }
            result.onSuccess { payload ->
                val updatedVpn = vpnPrefsRepo.markAutoSyncCompleted()
                _uiState.update { state ->
                    val nextOnline = state.onlineState.copy(
                        items = payload.items,
                        sources = payload.sources,
                        protocols = payload.protocols,
                        countries = payload.countries,
                        syncStatus = payload.syncStatus,
                        isLoading = false,
                        isFromCache = false,
                        lastFetchedAtMillis = payload.fetchedAtMillis,
                        removedCount = onlineClient.getRemovedIds().size,
                        lastSinceId = payload.lastSinceId,
                        lastHttpStatus = payload.lastHttpStatus,
                        lastErrorMessage = null,
                        incrementalAdded = payload.incrementalAdded,
                        statusMessage = if (incremental && payload.lastSinceId > 0L) {
                            "همگام‌سازی افزایشی · ${payload.items.size} کانفیگ فعال (since_id=${payload.lastSinceId})"
                        } else {
                            "متصل به پنل · ${payload.items.size} کانفیگ تاییدشده"
                        }
                    )
                    val onlineEntries = payload.items
                        .filter { it.isCompatible }
                        .map {
                            ConfigCatalog.Entry(
                                it.name,
                                it.rawConfig,
                                it.sourceName.ifBlank { it.sourceIdentifier }.ifBlank { "آنلاین" }
                            )
                        }
                    val mergedEntries = (state.entries + onlineEntries).distinctBy { it.config }
                    state.copy(
                        vpnSettings = updatedVpn,
                        onlineState = nextOnline,
                        entries = mergedEntries
                    )
                }
            }.onFailure { err ->
                val httpCode = (err as? OnlineApiException)?.httpCode ?: 0
                val cached = onlineClient.loadCached(
                    protocol = current.selectedProtocol,
                    country = current.selectedCountry,
                    source = current.selectedSource,
                    query = current.query
                )
                val friendlyErr = err.message ?: "خطا در ارتباط با سرور"
                _uiState.update {
                    it.copy(
                        onlineState = it.onlineState.copy(
                            items = cached?.items ?: it.onlineState.items,
                            sources = cached?.sources ?: it.onlineState.sources,
                            protocols = cached?.protocols ?: it.onlineState.protocols,
                            countries = cached?.countries ?: it.onlineState.countries,
                            syncStatus = cached?.syncStatus ?: it.onlineState.syncStatus,
                            isLoading = false,
                            isFromCache = cached != null || it.onlineState.items.isNotEmpty(),
                            lastFetchedAtMillis = cached?.fetchedAtMillis ?: it.onlineState.lastFetchedAtMillis,
                            lastHttpStatus = if (httpCode > 0) httpCode else it.onlineState.lastHttpStatus,
                            lastErrorMessage = friendlyErr,
                            statusMessage = "$friendlyErr (کش آفلاین فعال است)"
                        )
                    )
                }
                if (!silent) {
                    showSnackbar(friendlyErr)
                }
            }
        }
    }

    fun resetAndFullSyncOnline() {
        onlineClient.resetIncrementalCursor()
        refreshOnlineConfigs(silent = false, incremental = false)
    }

    fun triggerOnlineWorkerSync() {
        val current = _uiState.value.onlineState
        if (current.serverUrl.isBlank() || current.isSyncTriggering) return
        _uiState.update { it.copy(onlineState = it.onlineState.copy(isSyncTriggering = true)) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { onlineClient.triggerServerSyncRefresh() }
            _uiState.update { it.copy(onlineState = it.onlineState.copy(isSyncTriggering = false)) }
            res.onSuccess { msg ->
                showSnackbar(msg)
                delay(800L)
                refreshOnlineConfigs(silent = true, incremental = true)
            }.onFailure { err ->
                val httpCode = (err as? OnlineApiException)?.httpCode ?: 0
                if (httpCode > 0) {
                    _uiState.update {
                        it.copy(
                            onlineState = it.onlineState.copy(
                                lastHttpStatus = httpCode,
                                lastErrorMessage = err.message
                            )
                        )
                    }
                }
                showSnackbar(err.message ?: "بررسی وضعیت سرور ناموفق بود")
            }
        }
    }

    fun saveOnlineConfigToLocal(item: OnlineConfigItem) {
        saveUserConfig(item.rawConfig, item.name)
    }

    fun removeOnlineConfigLocally(item: OnlineConfigItem) {
        onlineClient.hideConfigLocally(item.id)
        _uiState.update { state ->
            val filtered = state.onlineState.items.filterNot { it.id == item.id }
            state.copy(
                onlineState = state.onlineState.copy(
                    items = filtered,
                    removedCount = onlineClient.getRemovedIds().size
                )
            )
        }
        showSnackbar("از لیست محلی حذف شد")
    }

    fun restoreRemovedOnlineConfigs() {
        onlineClient.clearLocalHiddenConfigs()
        _uiState.update {
            it.copy(onlineState = it.onlineState.copy(removedCount = 0))
        }
        refreshOnlineConfigs(silent = true)
        showSnackbar("کانفیگ‌های مخفی‌شده بازگردانی شدند")
    }

    // --- Admin Panel Content & Notifications (Internal background push/popup only; no menu item) ---

    fun refreshAdminContent() {
        if (isFetchingAdmin) return
        isFetchingAdmin = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                fun requestJson(endpoint: String): JSONObject? {
                    var conn: HttpURLConnection? = null
                    return try {
                        conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 5000
                            readTimeout = 7000
                            requestMethod = "GET"
                            setRequestProperty("Accept", "application/json")
                        }
                        if (conn.responseCode !in 200..299) return null
                        val output = ByteArrayOutputStream()
                        conn.inputStream.use { input ->
                            val buf = ByteArray(4096)
                            while (true) {
                                val count = input.read(buf)
                                if (count == -1) break
                                if (output.size() + count > 64 * 1024) return null
                                output.write(buf, 0, count)
                            }
                        }
                        JSONObject(output.toString("UTF-8"))
                    } catch (_: Exception) {
                        null
                    } finally {
                        conn?.disconnect()
                    }
                }

                val appKey = onlineClient.getApiKey()
                // New PHP 7.4 management API: messages created by the shared admin panel/bot.
                val newPanelPopup = if (appKey.length >= 32) runCatching {
                    AdminPanelBridge(
                        "https://hajirobot.ir/admin-panel-php74/mobile-api.php",
                        appKey
                    ).messages().firstOrNull()?.let { item ->
                        JSONObject()
                            .put("enabled", true)
                            .put("id", "php74-${item.id}")
                            .put("title", item.title)
                            .put("message", item.body)
                            .put("link", item.actionUrl)
                            .put("intervalMinutes", 120)
                    }
                }.getOrNull() else null

                // Legacy AzadiClinet admin panel remains the source of its
                // notification/popup settings; never skip it when the new panel has data.
                val legacyContent = requestJson(ADMIN_CONTENT_API)
                val result = JSONObject()
                legacyContent?.optJSONObject("notification")?.let { result.put("notification", it) }
                val legacyPopup = legacyContent?.optJSONObject("popup")
                val selectedPopup = newPanelPopup ?: legacyPopup
                if (selectedPopup != null) result.put("popup", selectedPopup)

                // Existing AzadiVPN backend remains independently reachable for
                // server/config catalog; this lightweight health read is best-effort.
                if (legacyContent == null) {
                    val configuredBase = onlineClient.getServerUrl().trimEnd('/')
                    val messagesEndpoint = if (configuredBase.endsWith("/api/v1")) {
                        "$configuredBase/mobile/messages"
                    } else {
                        "$configuredBase/api/v1/mobile/messages"
                    }
                    val fallback = requestJson(messagesEndpoint)
                    val items = fallback?.optJSONArray("items")
                    val first = items?.optJSONObject(0)
                    if (first != null && selectedPopup == null) {
                        result.put("popup", JSONObject()
                            .put("enabled", true)
                            .put("id", first.optString("id", "legacy-api"))
                            .put("title", first.optString("title", ""))
                            .put("message", first.optString("body", ""))
                            .put("link", first.optString("action_url", ""))
                            .put("intervalMinutes", 120))
                    }
                }
                if (result.length() > 0) result else null
            }
            isFetchingAdmin = false
            if (result != null) {
                result.optJSONObject("notification")?.let { postAdminNotification(it) }
                result.optJSONObject("popup")?.let { parseAdminPopup(it) }
            }
        }
    }

    private fun postAdminNotification(item: JSONObject) {
        val manager = app.getSystemService(NotificationManager::class.java) ?: return
        if (!item.optBoolean("enabled", false)) {
            manager.cancel(2101)
            return
        }
        val id = item.optString("id", "")
        val title = item.optString("title", "").trim()
        val message = item.optString("message", "").trim()
        if (id.isEmpty() || title.isEmpty() || message.isEmpty() ||
            id == settings.getString("admin_notification_id", "")
        ) return

        if (Build.VERSION.SDK_INT >= 33 &&
            app.checkSelfPermission("android.permission.POST_NOTIFICATIONS") !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        val channelId = "admin_messages"
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "اعلان‌های برنامه", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            android.app.Notification.Builder(app, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(app)
        }
        val link = item.optString("link", "")
        val openIntent = if (link.startsWith("https://")) {
            Intent(Intent.ACTION_VIEW, Uri.parse(link))
        } else {
            Intent(app, MainActivity::class.java)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pending = PendingIntent.getActivity(app, 2101, openIntent, flags)
        builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(android.app.Notification.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(pending)

        manager.notify(2101, builder.build())
        settings.edit().putString("admin_notification_id", id).apply()
    }

    private fun parseAdminPopup(item: JSONObject) {
        if (!item.optBoolean("enabled", false)) return
        val id = item.optString("id", "")
        val title = item.optString("title", "").trim()
        val message = item.optString("message", "").trim()
        if (id.isEmpty() || title.isEmpty() || message.isEmpty()) return

        val now = System.currentTimeMillis()
        val prevId = settings.getString("admin_popup_id", "")
        val prevTime = settings.getLong("admin_popup_time", 0L)
        val interval = item.optInt("intervalMinutes", 120).coerceIn(1, 500)
        if (id == prevId && now - prevTime < interval * 60_000L) return

        _uiState.update {
            it.copy(
                activeAdminPopup = AdminPopupData(
                    id = id,
                    title = title,
                    message = message,
                    link = item.optString("link", ""),
                    intervalMinutes = interval
                )
            )
        }
    }

    fun dismissAdminPopup() {
        val popup = _uiState.value.activeAdminPopup ?: return
        settings.edit()
            .putString("admin_popup_id", popup.id)
            .putLong("admin_popup_time", System.currentTimeMillis())
            .apply()
        _uiState.update { it.copy(activeAdminPopup = null) }
    }

    private fun recordUsageAndCheckTimers() {
        val uses = settings.getInt("usage_count", 0) + 1
        settings.edit().putInt("usage_count", uses).apply()
        if (uses >= 3 && uses % 3 == 0) {
            _uiState.update { it.copy(showChannelReminderDialog = true) }
        }
        val lastDonation = settings.getLong("donation_last", 0L)
        if (lastDonation == 0L) {
            settings.edit().putLong("donation_last", System.currentTimeMillis()).apply()
        } else {
            val minutes = settings.getInt("donation_minutes", 120)
            if (System.currentTimeMillis() - lastDonation >= minutes * 60_000L) {
                _uiState.update { it.copy(showDonationDialog = true) }
            }
        }
    }

    fun dismissChannelReminder() {
        _uiState.update { it.copy(showChannelReminderDialog = false) }
    }

    fun openDonationDialog() {
        settings.edit().putLong("donation_last", System.currentTimeMillis()).apply()
        _uiState.update { it.copy(showDonationDialog = true) }
    }

    fun dismissDonationDialog() {
        settings.edit().putLong("donation_last", System.currentTimeMillis()).apply()
        _uiState.update { it.copy(showDonationDialog = false) }
    }

    fun setDonationIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 500)
        settings.edit().putInt("donation_minutes", clamped).apply()
        _uiState.update { it.copy(donationMinutes = clamped) }
        showSnackbar("بازه یادآوری به $clamped دقیقه تغییر یافت")
    }

    fun setLanguage(code: String) {
        settings.edit().putString("language", code).apply()
        _uiState.update { it.copy(languageCode = code) }
    }

    fun attachPlayLauncher(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        updateCoordinator.attachLauncher(launcher)
    }

    fun onResume(activity: Activity) {
        updateCoordinator.onResume(activity)
        updateCoordinator.checkForUpdates(manual = false)
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        updateCoordinator.dispose()
        super.onCleared()
    }
}
