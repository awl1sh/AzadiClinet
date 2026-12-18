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
import ir.co.azadi.clinet.online.OnlineCategoryFacet
import ir.co.azadi.clinet.online.OnlineConfigItem
import ir.co.azadi.clinet.online.OnlineConfigsClient
import ir.co.azadi.clinet.online.OnlineSourceItem
import ir.co.azadi.clinet.online.OnlineSyncStatus
import ir.co.azadi.clinet.update.AppUpdateCoordinator
import ir.co.azadi.clinet.update.UpdateUiState
import ir.co.azadi.clinet.vpn.InstalledAppEntry
import ir.co.azadi.clinet.vpn.VpnNetworkSettings
import ir.co.azadi.clinet.vpn.VpnPreferencesRepository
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
    val catalogStatus: String = "در انتظار دریافت کانفیگ‌ها…",
    val unavailableSources: Int = 0,
    val vpnSettings: VpnNetworkSettings = VpnNetworkSettings(),
    val installedApps: List<InstalledAppEntry> = emptyList(),
    val isLoadingApps: Boolean = false,
    val onlineState: OnlineConfigsUiState = OnlineConfigsUiState(),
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
    }

    private val app = application
    private val settings = app.getSharedPreferences("azadi_settings", Context.MODE_PRIVATE)
    private val mainPrefs = app.getSharedPreferences("MainActivity", Context.MODE_PRIVATE)
    private val vpnPrefsRepo = VpnPreferencesRepository(app)
    private val onlineClient = OnlineConfigsClient(app)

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
        refreshConfigs()
        refreshAdminContent()
        loadInitialOnlineCache()
        updateCoordinator.checkForUpdates(manual = false)
    }

    private fun loadInitialUiState(): AzadiUiState {
        val savedConfig = mainPrefs.getString("config", "").orEmpty()
        val lang = settings.getString("language", "system") ?: "system"
        val donationMin = settings.getInt("donation_minutes", 120)
        val sources = ConfigCatalog.userSources(app).sorted()
        val vpnSettings = vpnPrefsRepo.load()
        val onlineUrl = onlineClient.getServerUrl()
        val onlineKey = onlineClient.getApiKey()
        val cached = onlineClient.loadCached()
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
                statusMessage = if (cached != null) "نمایش ${cached.items.size} کانفیگ از حافظه آفلاین" else ""
            ),
            languageCode = lang,
            donationMinutes = donationMin
        )
    }

    private fun loadInitialOnlineCache() {
        val url = onlineClient.getServerUrl()
        if (url.isNotBlank()) {
            refreshOnlineConfigs(silent = true)
        }
    }

    private fun resolveDisplayName(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> "کانفیگی انتخاب نشده است"
            trimmed.equals("tor", ignoreCase = true) -> "شبکه Tor (داخلی)"
            trimmed.equals("aether", ignoreCase = true) -> "موتور Aether MASQUE"
            else -> runCatching { ConfigCatalog.displayName(trimmed) }.getOrDefault("سرور انتخاب‌شده")
        }
    }

    private fun resolveEndpoint(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ""
            trimmed.equals("tor", ignoreCase = true) -> "127.0.0.1:9050"
            trimmed.equals("aether", ignoreCase = true) -> "127.0.0.1:1819"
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
                        speedHistory = updatedHistory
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

    fun validateAndPrepareConfig(rawConfig: String): Result<String> {
        val selected = rawConfig.trim()
        if (selected.isEmpty()) {
            return Result.failure(IllegalArgumentException("ابتدا یک کانفیگ وارد یا انتخاب کنید"))
        }
        val vpn = _uiState.value.vpnSettings
        return runCatching {
            Config.buildWithOptions(
                selected,
                vpn.primaryDns,
                vpn.secondaryDns,
                vpn.bypassDomains,
                vpn.proxyDomains,
                vpn.blockIpv6Leaks
            )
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
                    val loaded = if (current.isNotEmpty()) current else runCatching { ConfigCatalog.fetch(app) }.getOrDefault(emptyList())
                    val onlineCandidates = _uiState.value.onlineState.items
                        .filter { it.isCompatible }
                        .map { ConfigCatalog.Entry(it.name, it.rawConfig, it.sourceName.ifBlank { "آنلاین" }) }
                    (loaded + onlineCandidates).distinctBy { it.config }
                }

                if (candidateEntries.isEmpty()) {
                    showSnackbar("سروری برای بررسی سرعت یافت نشد؛ لطفاً ابتدا اشتراک‌ها را به‌روزرسانی کنید.")
                    return@launch
                }

                val testBatch = candidateEntries.take(24)
                val semaphore = Semaphore(6)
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

                val vpn = _uiState.value.vpnSettings
                val best = measured
                    .sortedBy { it.second }
                    .firstOrNull { (entry, _) ->
                        runCatching {
                            Config.buildWithOptions(
                                entry.config,
                                vpn.primaryDns,
                                vpn.secondaryDns,
                                vpn.bypassDomains,
                                vpn.proxyDomains,
                                vpn.blockIpv6Leaks
                            )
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
                val unavailable = ConfigCatalog.unavailableSources
                val failNote = if (unavailable == 0) "" else " · $unavailable منبع در دسترس نبود"
                val timeStr = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis())
                _uiState.update {
                    it.copy(
                        isRefreshingConfigs = false,
                        entries = loaded,
                        unavailableSources = unavailable,
                        catalogStatus = "به‌روزرسانی شد · ${loaded.size} کانفیگ$failNote · $timeStr"
                    )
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

    // --- VPN Advanced Network Rules ---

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

    fun refreshOnlineConfigs(silent: Boolean = false) {
        val current = _uiState.value.onlineState
        if (current.serverUrl.isBlank()) return
        _uiState.update {
            it.copy(
                onlineState = it.onlineState.copy(
                    isLoading = true,
                    statusMessage = "در حال دریافت کانفیگ‌های آنلاین…"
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
                        query = current.query
                    )
                }
            }
            result.onSuccess { payload ->
                _uiState.update {
                    it.copy(
                        onlineState = it.onlineState.copy(
                            items = payload.items,
                            sources = payload.sources,
                            protocols = payload.protocols,
                            countries = payload.countries,
                            syncStatus = payload.syncStatus,
                            isLoading = false,
                            isFromCache = false,
                            lastFetchedAtMillis = payload.fetchedAtMillis,
                            removedCount = onlineClient.getRemovedIds().size,
                            statusMessage = "به‌روزرسانی آنلاین · ${payload.items.size} کانفیگ آماده اتصال"
                        )
                    )
                }
            }.onFailure { err ->
                val cached = onlineClient.loadCached(
                    protocol = current.selectedProtocol,
                    country = current.selectedCountry,
                    source = current.selectedSource,
                    query = current.query
                )
                _uiState.update {
                    it.copy(
                        onlineState = it.onlineState.copy(
                            items = cached?.items ?: it.onlineState.items,
                            sources = cached?.sources ?: it.onlineState.sources,
                            protocols = cached?.protocols ?: it.onlineState.protocols,
                            countries = cached?.countries ?: it.onlineState.countries,
                            syncStatus = cached?.syncStatus ?: it.onlineState.syncStatus,
                            isLoading = false,
                            isFromCache = cached != null,
                            lastFetchedAtMillis = cached?.fetchedAtMillis ?: it.onlineState.lastFetchedAtMillis,
                            statusMessage = "خطا در ارتباط آنلاین (${err.message}); نمایش کش آفلاین"
                        )
                    )
                }
                if (!silent) {
                    showSnackbar("دریافت آنلاین ناموفق بود؛ از کش آفلاین استفاده شد")
                }
            }
        }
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
                delay(1500L)
                refreshOnlineConfigs(silent = true)
            }.onFailure { err ->
                showSnackbar(err.message ?: "ارسال دستور اسکن ناموفق بود")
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

    // --- Admin Panel Content & Notifications ---

    fun refreshAdminContent() {
        if (isFetchingAdmin) return
        isFetchingAdmin = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                var conn: HttpURLConnection? = null
                try {
                    conn = (URL(ADMIN_CONTENT_API).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 7000
                        requestMethod = "GET"
                        setRequestProperty("Accept", "application/json")
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) throw IllegalStateException("HTTP $code")
                    val output = ByteArrayOutputStream()
                    conn.inputStream.use { input ->
                        val buf = ByteArray(4096)
                        while (true) {
                            val count = input.read(buf)
                            if (count == -1) break
                            if (output.size() + count > 64 * 1024) throw IllegalStateException("پاسخ بیش از حد بزرگ است")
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
