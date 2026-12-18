package ir.co.azadi.clinet.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.co.azadi.clinet.ui.components.GlassCanvasBackground
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.GlassTopBar
import ir.co.azadi.clinet.ui.screens.AboutScreen
import ir.co.azadi.clinet.ui.screens.AddConfigScreen
import ir.co.azadi.clinet.ui.screens.ConnectionStatsScreen
import ir.co.azadi.clinet.ui.screens.HomeScreen
import ir.co.azadi.clinet.ui.screens.OnlineConfigsScreen
import ir.co.azadi.clinet.ui.screens.ServersScreen
import ir.co.azadi.clinet.ui.screens.SettingsScreen
import ir.co.azadi.clinet.ui.screens.UpdateScreen
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.ui.theme.AzadiTheme
import ir.co.azadi.clinet.update.InstallSourceDetector
import kotlinx.coroutines.launch

enum class AzadiRoute(val title: String, val icon: ImageVector) {
    HOME("خانه · داشبورد VPN", Icons.Rounded.Home),
    SERVERS("انتخاب سرور", Icons.Rounded.Dns),
    ONLINE_CONFIGS("کانفیگ‌های آنلاین", Icons.Rounded.CloudDownload),
    ADD_CONFIG("افزودن کانفیگ و اشتراک", Icons.Rounded.AddCircleOutline),
    STATS("وضعیت اتصال و مصرف", Icons.Rounded.DataUsage),
    UPDATE("به‌روزرسانی AzadiClinet", Icons.Rounded.SystemUpdate),
    SETTINGS("تنظیمات برنامه", Icons.Rounded.Settings),
    ABOUT("درباره برنامه", Icons.Rounded.Info)
}

@Composable
fun AzadiApp(
    activity: Activity,
    viewModel: AzadiViewModel,
    onRequestConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onOpenEngineManager: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onComposeReportEmail: () -> Unit,
    onRecreateForLanguage: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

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

    AzadiTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(308.dp),
                        drawerContainerColor = Color(0xF0F8FAFF),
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
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = "AzadiClinet",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "AzadiClinet",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = AzadiColors.TextPrimary
                                        )
                                        Text(
                                            text = "نسخه ${updateState.installedVersionName} (ساخت ${updateState.installedVersionCode})",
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
                            }

                            Spacer(Modifier.height(14.dp))

                            AzadiRoute.entries.forEach { route ->
                                val selected = currentRoute == route
                                NavigationDrawerItem(
                                    label = { Text(route.title, style = MaterialTheme.typography.bodyLarge) },
                                    selected = selected,
                                    onClick = {
                                        currentRoute = route
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(route.icon, contentDescription = route.title) },
                                    badge = if (route == AzadiRoute.UPDATE && updateState.hasUpdate) {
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
                                    } else null,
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
                                label = { Text("مدیریت هسته‌ها (Xray/Tor/Aether)") },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenEngineManager()
                                },
                                icon = { Icon(Icons.Rounded.Build, contentDescription = null) },
                                shape = RoundedCornerShape(16.dp)
                            )
                            NavigationDrawerItem(
                                label = { Text("پشتیبانی آنلاین") },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenSupport()
                                },
                                icon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null) },
                                shape = RoundedCornerShape(16.dp)
                            )
                            NavigationDrawerItem(
                                label = { Text("پنل مدیریت پیام‌ها") },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenExternalUrl(AzadiViewModel.ADMIN_PANEL)
                                },
                                icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                shape = RoundedCornerShape(16.dp)
                            )
                        }
                    }
                }
            ) {
                GlassCanvasBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            GlassTopBar(
                                title = currentRoute.title,
                                subtitle = if (currentRoute == AzadiRoute.HOME) {
                                    if (uiState.isConnected) "اتصال امن فعال" else "آماده اتصال"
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
                                AzadiRoute.HOME -> HomeScreen(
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
                                    onOpenServers = { currentRoute = AzadiRoute.SERVERS },
                                    onOpenOnlineConfigs = { currentRoute = AzadiRoute.ONLINE_CONFIGS },
                                    onOpenAddConfig = { currentRoute = AzadiRoute.ADD_CONFIG },
                                    onOpenStats = { currentRoute = AzadiRoute.STATS },
                                    onOpenUpdate = { currentRoute = AzadiRoute.UPDATE },
                                    onOpenSupport = onOpenSupport,
                                    onDismissOptionalUpdate = { viewModel.updateCoordinator.dismissOptionalUpdate() }
                                )

                                AzadiRoute.SERVERS -> ServersScreen(
                                    uiState = uiState,
                                    onRefresh = { viewModel.refreshConfigs() },
                                    onPing = { viewModel.measurePing(it) },
                                    onSelectOnly = {
                                        viewModel.selectConfig(it)
                                        viewModel.showSnackbar("سرور انتخاب شد")
                                    },
                                    onSelectAndConnect = { cfg ->
                                        onRequestConnect(cfg)
                                        currentRoute = AzadiRoute.HOME
                                    },
                                    onDeleteUserConfig = { viewModel.removeUserConfig(it) }
                                )

                                AzadiRoute.ONLINE_CONFIGS -> OnlineConfigsScreen(
                                    state = uiState.onlineState,
                                    onSaveEndpoint = { url, key -> viewModel.saveOnlineEndpoint(url, key) },
                                    onRefresh = { viewModel.refreshOnlineConfigs() },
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

                                AzadiRoute.ADD_CONFIG -> AddConfigScreen(
                                    uiState = uiState,
                                    onSaveConfig = { raw, name -> viewModel.saveUserConfig(raw, name) },
                                    onConnectConfig = { raw ->
                                        onRequestConnect(raw)
                                    },
                                    onAddSubscription = { url -> viewModel.addSubscriptionSource(url) },
                                    onRemoveSubscription = { url -> viewModel.removeSubscriptionSource(url) },
                                    onOpenUrl = onOpenExternalUrl
                                )

                                AzadiRoute.STATS -> ConnectionStatsScreen(
                                    uiState = uiState,
                                    onToggleConnection = {
                                        if (uiState.isConnected) onDisconnect()
                                        else onRequestConnect(uiState.currentConfig)
                                    },
                                    onOpenEngineManager = onOpenEngineManager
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
                                    onSelectLanguage = { code ->
                                        viewModel.setLanguage(code)
                                        onRecreateForLanguage()
                                    },
                                    onToggleAutoUpdateNotify = { enabled ->
                                        viewModel.updateCoordinator.setAutoCheckNotifications(enabled)
                                    },
                                    onSetDonationMinutes = { viewModel.setDonationIntervalMinutes(it) },
                                    onToggleAutoConnectOnLaunch = { viewModel.setAutoConnectOnLaunch(it) },
                                    onToggleSmartBestServer = { viewModel.setSmartBestServer(it) },
                                    onToggleIpv6LeakGuard = { viewModel.setBlockIpv6Leaks(it) },
                                    onToggleKillSwitch = { viewModel.setKillSwitchBlocking(it) },
                                    onSaveDns = { p, s -> viewModel.saveDnsSettings(p, s) },
                                    onSaveDomainRules = { b, p -> viewModel.saveDomainRules(b, p) },
                                    onLoadInstalledApps = { viewModel.loadInstalledApps() },
                                    onSaveSplitTunnel = { mode, pkgs -> viewModel.saveSplitTunnel(mode, pkgs) },
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                    onOpenEngineManager = onOpenEngineManager,
                                    onOpenSupport = onOpenSupport,
                                    onOpenDonate = { viewModel.openDonationDialog() },
                                    onOpenUrl = onOpenExternalUrl
                                )

                                AzadiRoute.ABOUT -> AboutScreen(
                                    updateState = updateState,
                                    onCheckUpdate = { viewModel.updateCoordinator.checkForUpdates(manual = true) },
                                    onOpenUpdateScreen = { currentRoute = AzadiRoute.UPDATE },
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

            // Channel Reminder Dialog (VelaBox removed as requested)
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
    }
}
