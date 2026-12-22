package ir.co.azadi.clinet.ui

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import ir.co.azadi.clinet.R
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.co.azadi.clinet.ui.components.GlassCanvasBackground
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.GlassTopBar
import ir.co.azadi.clinet.ui.i18n.AppStrings
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.i18n.layoutDirectionForLanguage
import ir.co.azadi.clinet.ui.i18n.stringsForLanguage
import ir.co.azadi.clinet.ui.screens.AboutScreen
import ir.co.azadi.clinet.ui.screens.AddConfigScreen
import ir.co.azadi.clinet.ui.screens.AetherChainScreen
import ir.co.azadi.clinet.ui.screens.CinematicEntranceOverlay
import ir.co.azadi.clinet.ui.screens.ConnectionStatsScreen
import ir.co.azadi.clinet.ui.screens.FirefoxVpnScreen
import ir.co.azadi.clinet.ui.screens.FirstLaunchConsentScreen
import ir.co.azadi.clinet.ui.screens.AimoHomeScreen
import ir.co.azadi.clinet.ui.screens.ManualConfigScreen
import ir.co.azadi.clinet.ui.screens.NetworkDiagnosticsScreen
import ir.co.azadi.clinet.ui.screens.OnlineConfigsScreen
import ir.co.azadi.clinet.ui.screens.ServersScreen
import ir.co.azadi.clinet.ui.screens.SettingsScreen
import ir.co.azadi.clinet.ui.screens.TvDashboardScreen
import ir.co.azadi.clinet.ui.screens.UpdateScreen
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.ui.theme.AzadiTheme
import ir.co.azadi.clinet.ui.theme.ApplyAimobixPalette
import ir.co.azadi.clinet.update.InstallSourceDetector
import kotlinx.coroutines.launch

enum class AzadiRoute(val icon: ImageVector) {
    HOME(Icons.Rounded.Home),
    SERVERS(Icons.Rounded.Dns),
    ONLINE_CONFIGS(Icons.Rounded.CloudDownload),
    AETHER_CHAIN(Icons.Rounded.Link),
    MANUAL_CONFIG(Icons.Rounded.Tune),
    FIREFOX_VPN(Icons.Rounded.VpnLock),
    ADD_CONFIG(Icons.Rounded.AddCircleOutline),
    STATS(Icons.Rounded.DataUsage),
    DIAGNOSTICS(Icons.Rounded.NetworkCheck),
    UPDATE(Icons.Rounded.SystemUpdate),
    SETTINGS(Icons.Rounded.Settings),
    ABOUT(Icons.Rounded.Info);

    fun title(strings: AppStrings): String = when (this) {
        HOME -> strings.routeHome
        SERVERS -> strings.routeServers
        ONLINE_CONFIGS -> strings.routeOnlineConfigs
        AETHER_CHAIN -> strings.routeAetherChain
        MANUAL_CONFIG -> strings.routeManualConfig
        FIREFOX_VPN -> strings.routeFirefoxVpn
        ADD_CONFIG -> strings.routeAddConfig
        STATS -> strings.routeStats
        DIAGNOSTICS -> strings.routeDiagnostics
        UPDATE -> strings.routeUpdate
        SETTINGS -> strings.routeSettings
        ABOUT -> strings.routeAbout
    }
}

@Composable
fun AzadiApp(
    activity: Activity,
    viewModel: AzadiViewModel,
    onRequestConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onOpenEngineManager: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onShareApp: (String) -> Unit,
    onComposeReportEmail: () -> Unit,
    onRecreateForLanguage: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val localizedStrings = remember(uiState.languageCode) { stringsForLanguage(uiState.languageCode) }
    val localizedDirection = remember(uiState.languageCode) { layoutDirectionForLanguage(uiState.languageCode) }

    var currentRoute by rememberSaveable { mutableStateOf(AzadiRoute.HOME) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (currentRoute != AzadiRoute.HOME) {
        BackHandler {
            currentRoute = AzadiRoute.HOME
        }
    }

    AzadiTheme(
        preset = uiState.themePreset,
        fontPreset = uiState.vpnSettings.fontPreset
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides localizedDirection,
            LocalAppStrings provides localizedStrings
        ) {
            ApplyAimobixPalette()
            val strings = LocalAppStrings.current

            val isTelevision = remember(activity) {
                (activity.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
                    Configuration.UI_MODE_TYPE_TELEVISION
            }
            val isTvMode = isTelevision || uiState.vpnSettings.tvModeEnabled

            Box(modifier = Modifier.fillMaxSize()) {
                if (!uiState.termsAccepted) {
                    FirstLaunchConsentScreen(
                        onAccept = { viewModel.acceptTermsFirstLaunch() },
                        onOpenPrivacyUrl = onOpenExternalUrl
                    )
                } else if (isTvMode && currentRoute == AzadiRoute.HOME) {
                    TvDashboardScreen(
                        uiState = uiState,
                        onToggleConnection = {
                            if (uiState.isConnected) {
                                onDisconnect()
                            } else if (uiState.currentConfig.isBlank()) {
                                viewModel.runRobinHoodAutoPing(autoConnectFastest = true) { best ->
                                    onRequestConnect(best)
                                }
                            } else {
                                onRequestConnect(uiState.currentConfig)
                            }
                        },
                        onSmartConnect = {
                            if (uiState.isConnected) {
                                onDisconnect()
                            } else {
                                viewModel.runRobinHoodAutoPing(autoConnectFastest = true) { best ->
                                    onRequestConnect(best)
                                }
                            }
                        },
                        onConnectAether = {
                            onRequestConnect("aether")
                        },
                        onSelectAndConnect = { cfg ->
                            onRequestConnect(cfg)
                        },
                        onOpenDiagnostics = {
                            currentRoute = AzadiRoute.DIAGNOSTICS
                            viewModel.runLiveDiagnosticsScan()
                        },
                        onExitTvMode = {
                            if (uiState.vpnSettings.tvModeEnabled) {
                                viewModel.setTvModeEnabled(false)
                            } else {
                                currentRoute = AzadiRoute.SERVERS
                            }
                        }
                    )
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                modifier = Modifier.width(312.dp),
                                drawerContainerColor = AzadiColors.DrawerContainer,
                                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState())
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    // Brand & Real User/Device Identity Header Card in Drawer
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = AzadiColors.GlassSurfaceStrong,
                                        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch { drawerState.close() }
                                                currentRoute = AzadiRoute.DIAGNOSTICS
                                                viewModel.runLiveDiagnosticsScan()
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(50.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(AzadiColors.PrimaryBlue, AzadiColors.SoftPurple)
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                                        contentDescription = "AzadiClinet logo",
                                                        modifier = Modifier.size(46.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "AzadiClient · آزادی وی‌پی‌ان",
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = AzadiColors.TextPrimary
                                                    )
                                                    Text(
                                                        text = "AzadiClient · v${updateState.installedVersionName} (${updateState.installedVersionCode})",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = AzadiColors.TextSecondary
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    GlassPill(
                                                        text = InstallSourceDetector.persianLabel(updateState.installSource),
                                                        background = AzadiColors.PastelBlue,
                                                        foreground = AzadiColors.PrimaryBlue
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.height(10.dp))
                                            HorizontalDivider(color = AzadiColors.GlassBorderBlue)
                                            Spacer(Modifier.height(8.dp))

                                            Text(
                                                text = uiState.diagnosticsResult.deviceModel.ifBlank { "Android Device" },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AzadiColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${strings.deviceIdLabel}: ${uiState.diagnosticsResult.appDeviceId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AzadiColors.PrimaryBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (uiState.diagnosticsResult.connectionType.isNotBlank()) {
                                                Text(
                                                    text = "شبکه: ${uiState.diagnosticsResult.connectionType}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AzadiColors.TextMuted
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))

                                    AzadiRoute.entries.forEach { route ->
                                        val selected = currentRoute == route
                                        val routeLabel = route.title(strings)
                                        NavigationDrawerItem(
                                            label = { Text(routeLabel, style = MaterialTheme.typography.bodyLarge) },
                                            selected = selected,
                                            onClick = {
                                                currentRoute = route
                                                if (route == AzadiRoute.DIAGNOSTICS && uiState.diagnosticsResult.scannedAtMillis == 0L) {
                                                    viewModel.runLiveDiagnosticsScan()
                                                }
                                                scope.launch { drawerState.close() }
                                            },
                                            icon = { Icon(route.icon, contentDescription = routeLabel) },
                                            badge = when {
                                                route == AzadiRoute.UPDATE && updateState.hasUpdate -> {
                                                    {
                                                        Badge(
                                                            containerColor = if (updateState.isMandatoryUpdate) {
                                                                AzadiColors.DangerRose
                                                            } else {
                                                                AzadiColors.PrimaryBlue
                                                            }
                                                        ) {
                                                            Text("جدید")
                                                        }
                                                    }
                                                }
                                                route == AzadiRoute.FIREFOX_VPN && uiState.firefoxState.proxyStats.running -> {
                                                    {
                                                        Badge(containerColor = AzadiColors.ConnectedEmerald) {
                                                            Text("فعال")
                                                        }
                                                    }
                                                }
                                                else -> null
                                            },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                selectedContainerColor = AzadiColors.PastelBlue.copy(alpha = 0.78f),
                                                selectedIconColor = AzadiColors.PrimaryBlue,
                                                selectedTextColor = AzadiColors.PrimaryBlue,
                                                unselectedContainerColor = Color.Transparent,
                                                unselectedIconColor = AzadiColors.TextSecondary,
                                                unselectedTextColor = AzadiColors.TextPrimary
                                            ),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .padding(vertical = 2.dp)
                                                .testTag("drawer_item_${route.name.lowercase()}")
                                        )
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        color = AzadiColors.GlassBorderBlue
                                    )

                                    NavigationDrawerItem(
                                        label = { Text(strings.drawerEngines) },
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            onOpenEngineManager()
                                        },
                                        icon = { Icon(Icons.Rounded.Build, contentDescription = null) },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    NavigationDrawerItem(
                                        label = { Text(strings.drawerSupport) },
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            onOpenSupport()
                                        },
                                        icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    NavigationDrawerItem(
                                        label = { Text(strings.drawerShareApp) },
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            onShareApp(strings.shareInviteMessage)
                                        },
                                        icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.testTag("drawer_share_app_item")
                                    )
                                }
                            }
                        }
                    ) {
                        GlassCanvasBackground {
                            Scaffold(
                                containerColor = Color.Transparent,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 7.dp).navigationBarsPadding(),
                                        shape = RoundedCornerShape(34.dp),
                                        color = AzadiColors.GlassSurfaceStrong,
                                        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                                        shadowElevation = 12.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AzadiBottomItem("تنظیمات", Icons.Rounded.Settings, currentRoute == AzadiRoute.SETTINGS) { currentRoute = AzadiRoute.SETTINGS }
                                            AzadiBottomItem("آمار", Icons.Rounded.DataUsage, currentRoute == AzadiRoute.STATS) { currentRoute = AzadiRoute.STATS }
                                            AzadiBottomItem("سرورها", Icons.Rounded.Dns, currentRoute == AzadiRoute.SERVERS) { currentRoute = AzadiRoute.SERVERS }
                                            AzadiBottomItem("خانه", Icons.Rounded.Home, currentRoute == AzadiRoute.HOME) { currentRoute = AzadiRoute.HOME }
                                        }
                                    }
                                },
                                topBar = {
                                    GlassTopBar(
                                        title = currentRoute.title(strings),
                                        subtitle = if (currentRoute == AzadiRoute.HOME) {
                                            if (uiState.isConnected) strings.connectedBadge else strings.readyBadge
                                        } else null,
                                        onMenuClick = { scope.launch { drawerState.open() } }
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    when (currentRoute) {
                                        AzadiRoute.HOME -> AimoHomeScreen(
                                            uiState = uiState,
                                            updateState = updateState,
                                            onToggleConnection = {
                                                if (uiState.isConnected) {
                                                    onDisconnect()
                                                } else if (uiState.currentConfig.isBlank()) {
                                                    if (uiState.vpnSettings.smartBestServer) {
                                                        viewModel.connectFastestServer { best ->
                                                            onRequestConnect(best)
                                                        }
                                                    } else {
                                                        currentRoute = AzadiRoute.SERVERS
                                                        viewModel.showSnackbar("ابتدا یک سرور یا کانفیگ انتخاب کنید")
                                                    }
                                                } else {
                                                    onRequestConnect(uiState.currentConfig)
                                                }
                                            },
                                            onSmartConnect = {
                                                if (uiState.isConnected) {
                                                    onDisconnect()
                                                } else {
                                                    viewModel.connectFastestServer { best ->
                                                        onRequestConnect(best)
                                                    }
                                                }
                                            },
                                            onOpenDiagnosticsScan = {
                                                currentRoute = AzadiRoute.DIAGNOSTICS
                                                viewModel.runLiveDiagnosticsScan()
                                            },
                                            onOpenQrScanner = onOpenQrScanner,
                                            onOpenServers = { currentRoute = AzadiRoute.SERVERS },
                                            onOpenOnlineConfigs = { currentRoute = AzadiRoute.ONLINE_CONFIGS },
                                            onOpenFirefoxVpn = { currentRoute = AzadiRoute.FIREFOX_VPN },
                                            onOpenManualConfig = { currentRoute = AzadiRoute.MANUAL_CONFIG },
                                            onOpenAetherChain = { currentRoute = AzadiRoute.AETHER_CHAIN },
                                            onOpenAddConfig = { currentRoute = AzadiRoute.ADD_CONFIG },
                                            onOpenStats = { currentRoute = AzadiRoute.STATS },
                                            onOpenUpdate = { currentRoute = AzadiRoute.UPDATE },
                                            onOpenSupport = onOpenSupport,
                                            onShareApp = { onShareApp(strings.shareInviteMessage) },
                                            onDismissOptionalUpdate = { viewModel.updateCoordinator.dismissOptionalUpdate() }
                                        )

                                        AzadiRoute.SERVERS -> ServersScreen(
                                            uiState = uiState,
                                            onRefresh = { viewModel.refreshConfigs() },
                                            onRunRobinHoodPing = { viewModel.runRobinHoodAutoPing() },
                                            onPurgeBrokenConfigs = { viewModel.purgeBrokenConfigs() },
                                            onPing = { viewModel.measurePing(it) },
                                            onSelectOnly = {
                                                viewModel.selectConfig(it)
                                                viewModel.showSnackbar("سرور انتخاب شد")
                                            },
                                            onSelectAndConnect = { cfg ->
                                                onRequestConnect(cfg)
                                                currentRoute = AzadiRoute.HOME
                                            },
                                            onDeleteUserConfig = { viewModel.removeUserConfig(it) },
                                            onToggleIranRouting = { viewModel.setIranRoutingEnabled(it) },
                                            onUpdateIranDat = { viewModel.updateIranDat(force = true, silent = false) }
                                        )

                                        AzadiRoute.ONLINE_CONFIGS -> OnlineConfigsScreen(
                                            state = uiState.onlineState,
                                            onSaveEndpoint = { url, key -> viewModel.saveOnlineEndpoint(url, key) },
                                            onRefresh = { viewModel.resetAndFullSyncOnline() },
                                            onIncrementalSync = { viewModel.refreshOnlineConfigs(silent = false, incremental = true) },
                                            onTriggerServerSync = { viewModel.triggerOnlineWorkerSync() },
                                            onFilterChange = { p, c, s, q -> viewModel.setOnlineFilters(p, c, s, q) },
                                            onConnectItem = { item ->
                                                onRequestConnect(item.rawConfig)
                                                currentRoute = AzadiRoute.HOME
                                            },
                                            onSaveItemToLocal = { item -> viewModel.saveOnlineConfigToLocal(item) },
                                            onRemoveItemLocally = { item -> viewModel.removeOnlineConfigLocally(item) },
                                            onRestoreRemovedItems = { viewModel.restoreRemovedOnlineConfigs() }
                                        )

                                        AzadiRoute.AETHER_CHAIN -> AetherChainScreen(
                                            uiState = uiState,
                                            onSaveAether = { cfg -> viewModel.saveAetherConfig(cfg) },
                                            onConnectAether = {
                                                onRequestConnect("aether")
                                                currentRoute = AzadiRoute.HOME
                                            },
                                            onTestMasqueSnis = { viewModel.testMasqueSnisForMci() },
                                            onToggleUniversalTorChain = { enabled ->
                                                viewModel.setUniversalTorPsiphonChain(enabled)
                                            },
                                            onSaveAndConnectChain = { hops, name, connectNow ->
                                                viewModel.saveAndConnectChain(hops, name, connectNow) { chainUri ->
                                                    onRequestConnect(chainUri)
                                                    currentRoute = AzadiRoute.HOME
                                                }
                                            }
                                        )

                                        AzadiRoute.MANUAL_CONFIG -> ManualConfigScreen(
                                            uiState = uiState,
                                            onSaveConfig = { raw, name -> viewModel.saveUserConfig(raw, name) },
                                            onConnectConfig = { raw ->
                                                onRequestConnect(raw)
                                                currentRoute = AzadiRoute.HOME
                                            },
                                            onCopyMessage = { msg -> viewModel.showSnackbar(msg) }
                                        )

                                        AzadiRoute.FIREFOX_VPN -> FirefoxVpnScreen(
                                            state = uiState.firefoxState,
                                            onOpenFxASignIn = {
                                                onOpenExternalUrl(viewModel.createFirefoxOAuthUrl())
                                            },
                                            onSubmitTokenOrRedirect = { input ->
                                                viewModel.submitFirefoxTokenOrRedirect(input)
                                            },
                                            onClearAccount = { viewModel.clearFirefoxAccount() },
                                            onFetchServers = { viewModel.fetchMozillaServers() },
                                            onSelectCountry = { code -> viewModel.selectMozillaCountry(code) },
                                            onPingAndPickBest = { viewModel.pingAndPickBestMozillaServer() },
                                            onSelectServer = { srv -> viewModel.selectMozillaServer(srv) },
                                            onUpdateProxyConfig = { mode, port, doh, frag, host, uPort, user, pass ->
                                                viewModel.updateFirefoxProxyConfig(mode, port, doh, frag, host, uPort, user, pass)
                                            },
                                            onStartLocalProxy = { viewModel.startLocalProxy() },
                                            onStopLocalProxy = { viewModel.stopLocalProxy() },
                                            onConnectVpnThroughProxy = {
                                                viewModel.connectVpnThroughLocalProxy { link ->
                                                    onRequestConnect(link)
                                                }
                                            },
                                            onOpenRepoUrl = onOpenExternalUrl
                                        )

                                        AzadiRoute.ADD_CONFIG -> AddConfigScreen(
                                            uiState = uiState,
                                            onSaveConfig = { raw, name -> viewModel.saveUserConfig(raw, name) },
                                            onConnectConfig = { raw ->
                                                onRequestConnect(raw)
                                            },
                                            onAddSubscription = { url -> viewModel.addSubscriptionSource(url) },
                                            onRemoveSubscription = { url -> viewModel.removeSubscriptionSource(url) },
                                            onOpenManualScreen = { currentRoute = AzadiRoute.MANUAL_CONFIG },
                                            onOpenQrScanner = onOpenQrScanner,
                                            onOpenUrl = onOpenExternalUrl
                                        )

                                        AzadiRoute.STATS -> ConnectionStatsScreen(
                                            uiState = uiState,
                                            onToggleConnection = {
                                                if (uiState.isConnected) onDisconnect()
                                                else onRequestConnect(uiState.currentConfig)
                                            },
                                            onRunSpeedTest = { viewModel.runLiveSpeedAndDelayTest() },
                                            onRefreshTorStatus = { viewModel.refreshTorStatus() },
                                            onOpenEngineManager = onOpenEngineManager
                                        )

                                        AzadiRoute.DIAGNOSTICS -> NetworkDiagnosticsScreen(
                                            scanResult = uiState.diagnosticsResult,
                                            isScanning = uiState.isScanningNetwork,
                                            onRunLiveScan = { viewModel.runLiveDiagnosticsScan() },
                                            onCopyDeviceId = {
                                                viewModel.showSnackbar("شناسه دستگاه کپی شد")
                                            }
                                        )

                                        AzadiRoute.UPDATE -> UpdateScreen(
                                            updateState = updateState,
                                            onCheckAgain = { viewModel.updateCoordinator.checkForUpdates(manual = true) },
                                            onStartUpdate = { viewModel.updateCoordinator.startUpdate(activity) },
                                            onInstallUpdate = { viewModel.updateCoordinator.installVerifiedApk(activity) },
                                            onCancelDownload = { viewModel.updateCoordinator.cancelDownload() },
                                            onRequestInstallPermission = {
                                                viewModel.updateCoordinator.requestUnknownSourcesPermission(activity)
                                            },
                                            onOpenReleasePage = { viewModel.updateCoordinator.openReleasePage(activity) }
                                        )

                                        AzadiRoute.SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            updateState = updateState,
                                            onSelectTheme = { preset -> viewModel.setThemePreset(preset) },
                                            onSelectFontPreset = { preset -> viewModel.setFontPreset(preset) },
                                            onSelectLanguage = { code ->
                                                viewModel.setLanguage(code)
                                                onRecreateForLanguage()
                                            },
                                            onToggleAutoUpdateNotify = { enabled ->
                                                viewModel.updateCoordinator.setAutoCheckNotifications(enabled)
                                            },
                                            onSetDonationMinutes = { viewModel.setDonationIntervalMinutes(it) },
                                            onSetAutoSyncIntervalHours = { hrs -> viewModel.setAutoSyncIntervalHours(hrs) },
                                            onToggleAutoRemoveBroken = { enabled -> viewModel.setAutoRemoveBrokenConfigs(enabled) },
                                            onSaveDiagnosticProbeUrls = { d, s, i -> viewModel.setDiagnosticProbeUrls(d, s, i) },
                                            onToggleAutoConnectOnLaunch = { viewModel.setAutoConnectOnLaunch(it) },
                                            onToggleSmartBestServer = { viewModel.setSmartBestServer(it) },
                                            onToggleIpv6LeakGuard = { viewModel.setBlockIpv6Leaks(it) },
                                            onToggleKillSwitch = { viewModel.setKillSwitchBlocking(it) },
                                            onToggleIranRouting = { viewModel.setIranRoutingEnabled(it) },
                                            onToggleIranAutoUpdate = { viewModel.setIranGeoAutoUpdate(it) },
                                            onUpdateIranDatNow = { viewModel.updateIranDat(force = true, silent = false) },
                                            onSaveDns = { p, s -> viewModel.saveDnsSettings(p, s) },
                                            onSaveDohUrl = { url -> viewModel.saveDohUrl(url) },
                                            onSaveDomainRules = { b, p -> viewModel.saveDomainRules(b, p) },
                                            onSaveTlsSecurityOptions = { fp, cipher, unencrypted ->
                                                viewModel.saveTlsSecurityOptions(fp, cipher, unencrypted)
                                            },
                                            onToggleUniversalTorChain = { enabled ->
                                                viewModel.setUniversalTorPsiphonChain(enabled)
                                            },
                                            onToggleTvMode = { enabled ->
                                                viewModel.setTvModeEnabled(enabled)
                                            },
                                            onOpenAetherEditor = {
                                                currentRoute = AzadiRoute.AETHER_CHAIN
                                            },
                                            onLoadInstalledApps = { viewModel.loadInstalledApps() },
                                            onSaveSplitTunnel = { mode, pkgs -> viewModel.saveSplitTunnel(mode, pkgs) },
                                            onOpenNotificationSettings = onOpenNotificationSettings,
                                            onOpenEngineManager = onOpenEngineManager,
                                            onOpenSupport = onOpenSupport,
                                            onShareApp = { onShareApp(strings.shareInviteMessage) },
                                            onOpenDonate = { viewModel.openDonationDialog() },
                                            onOpenUrl = onOpenExternalUrl
                                        )

                                        AzadiRoute.ABOUT -> AboutScreen(
                                            uiState = uiState,
                                            updateState = updateState,
                                            onCheckUpdate = { viewModel.updateCoordinator.checkForUpdates(manual = true) },
                                            onOpenUpdateScreen = { currentRoute = AzadiRoute.UPDATE },
                                            onOpenDiagnostics = {
                                                currentRoute = AzadiRoute.DIAGNOSTICS
                                                viewModel.runLiveDiagnosticsScan()
                                            },
                                            onShareApp = { onShareApp(strings.shareInviteMessage) },
                                            onComposeReportEmail = onComposeReportEmail,
                                            onOpenSupport = onOpenSupport,
                                            onOpenUrl = onOpenExternalUrl
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (updateState.isMandatoryUpdate && currentRoute != AzadiRoute.UPDATE) {
                        AlertDialog(
                            onDismissRequest = { },
                            title = { Text("به‌روزرسانی اجباری AzadiClinet") },
                            text = {
                                Text(
                                    text = updateState.releaseInfo?.let {
                                        "نسخه ${it.versionName} شامل اصلاحات حیاتی است و برای ادامه استفاده باید نصب شود."
                                    } ?: "نسخه جدید حیاتی در Google Play موجود است و باید نصب شود."
                                )
                            },
                            confirmButton = {
                                Button(onClick = {
                                    currentRoute = AzadiRoute.UPDATE
                                    viewModel.updateCoordinator.startUpdate(activity)
                                }) {
                                    Text("رفتن به به‌روزرسانی")
                                }
                            }
                        )
                    }

                    uiState.activeAdminPopup?.let { popup ->
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissAdminPopup() },
                            title = { Text(popup.title) },
                            text = { Text(popup.message) },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissAdminPopup() }) {
                                    Text("بستن")
                                }
                            },
                            confirmButton = {
                                if (popup.link.startsWith("https://")) {
                                    Button(onClick = {
                                        viewModel.dismissAdminPopup()
                                        onOpenExternalUrl(popup.link)
                                    }) {
                                        Text("بیشتر بدانید")
                                    }
                                } else {
                                    Button(onClick = { viewModel.dismissAdminPopup() }) {
                                        Text("متوجه شدم")
                                    }
                                }
                            }
                        )
                    }

                    if (uiState.showDonationDialog) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissDonationDialog() },
                            title = { Text("دونیت شو") },
                            text = {
                                Text("اگر این برنامه برایتان مفید است، با حمایت اختیاری به ادامهٔ توسعه و نگهداری آن کمک کنید.")
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissDonationDialog() }) {
                                    Text("بعداً")
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    viewModel.dismissDonationDialog()
                                    onOpenExternalUrl(AzadiViewModel.DONATE_URL)
                                }) {
                                    Text("رفتن به صفحهٔ دونیت")
                                }
                            }
                        )
                    }

                    if (uiState.showChannelReminderDialog) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissChannelReminder() },
                            title = { Text("پشتیبانی و عضویت کانال تلگرام") },
                            text = {
                                Text("برای دریافت آخرین اخبار، آپدیت‌ها و پشتیبانی، کانال رسمی تلگرام علی احمدی را دنبال کنید.")
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissChannelReminder() }) {
                                    Text("بعداً")
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    viewModel.dismissChannelReminder()
                                    onOpenExternalUrl("https://t.me/al1ahmadi")
                                }) {
                                    Text("باز کردن تلگرام")
                                }
                            }
                        )
                    }
                }

                // Cinematic splash entrance overlay on initial app launch
                AnimatedVisibility(
                    visible = uiState.showCinematicIntro,
                    exit = fadeOut(animationSpec = tween(420))
                ) {
                    CinematicEntranceOverlay(
                        onFinished = { viewModel.dismissCinematicIntro() }
                    )
                }
            }
        }
    }
}


@Composable
private fun AzadiBottomItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(28.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = if (selected) Color(0xFF3A3325) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, Color(0xFFB88A42)) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) Color(0xFFFFC64D) else AzadiColors.TextMuted, modifier = Modifier.size(20.dp))
            Text(label, color = if (selected) Color(0xFFFFD36A) else AzadiColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}
