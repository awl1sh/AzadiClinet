package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.AzadiViewModel
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.ui.theme.AzadiThemePreset
import ir.co.azadi.clinet.update.UpdateUiState

private val supportedLanguages = listOf(
    "system" to "زبان دستگاه (پیش‌فرض سیستم)",
    "fa" to "فارسی",
    "en" to "English",
    "ar" to "العربية",
    "zh" to "中文",
    "ru" to "Русский",
    "es" to "Español",
    "fr" to "Français",
    "de" to "Deutsch",
    "tr" to "Türkçe",
    "pt" to "Português (Brasil)",
    "pt-pt" to "Português (Portugal)",
    "ps" to "پښتو (Pashto)",
    "it" to "Italiano",
    "hi" to "हिन्दी",
    "bn" to "বাংলা",
    "ur" to "اردو",
    "ja" to "日本語",
    "ko" to "한국어",
    "id" to "Indonesia",
    "th" to "ไทย",
    "vi" to "Tiếng Việt",
    "sw" to "Kiswahili",
    "uk" to "Українська",
    "pl" to "Polski",
    "nl" to "Nederlands",
    "sv" to "Svenska",
    "el" to "Ελληνικά"
)

private data class ThemeOptionMeta(
    val preset: AzadiThemePreset,
    val label: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color
)

private val themeOptions = listOf(
    ThemeOptionMeta(AzadiThemePreset.OCEAN_GLASS, "آبی اقیانوسی", Color(0xFF2563EB), Color(0xFF7C3AED)),
    ThemeOptionMeta(AzadiThemePreset.PURPLE_AURORA, "شفق بنفش", Color(0xFF7C3AED), Color(0xFFEC4899)),
    ThemeOptionMeta(AzadiThemePreset.EMERALD_MINT, "زمردی شفاف", Color(0xFF0D9488), Color(0xFF06B6D4)),
    ThemeOptionMeta(AzadiThemePreset.WARM_SUNSET, "غروب طلایی", Color(0xFFEA580C), Color(0xFFF59E0B)),
    ThemeOptionMeta(AzadiThemePreset.MIDNIGHT_DARK, "تیره نیمه‌شب", Color(0xFF0F172A), Color(0xFF38BDF8))
)

@Composable
fun SettingsScreen(
    uiState: AzadiUiState,
    updateState: UpdateUiState,
    onSelectTheme: (AzadiThemePreset) -> Unit,
    onSelectFontPreset: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleAutoUpdateNotify: (Boolean) -> Unit,
    onSetDonationMinutes: (Int) -> Unit,
    onSetAutoSyncIntervalHours: (Int) -> Unit,
    onToggleAutoRemoveBroken: (Boolean) -> Unit,
    onSaveDiagnosticProbeUrls: (String, String, String) -> Unit,
    onToggleAutoConnectOnLaunch: (Boolean) -> Unit,
    onToggleSmartBestServer: (Boolean) -> Unit,
    onToggleIpv6LeakGuard: (Boolean) -> Unit,
    onToggleKillSwitch: (Boolean) -> Unit,
    onToggleIranRouting: (Boolean) -> Unit,
    onToggleIranAutoUpdate: (Boolean) -> Unit,
    onUpdateIranDatNow: () -> Unit,
    onSaveDns: (String, String) -> Unit,
    onSaveDohUrl: (String) -> Unit,
    onSaveDomainRules: (String, String) -> Unit,
    onSaveTlsSecurityOptions: (String, String, Boolean) -> Unit,
    onToggleUniversalTorChain: (Boolean) -> Unit,
    onToggleTvMode: (Boolean) -> Unit,
    onOpenAetherEditor: () -> Unit,
    onLoadInstalledApps: () -> Unit,
    onSaveSplitTunnel: (String, Set<String>) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenEngineManager: () -> Unit,
    onOpenSupport: () -> Unit,
    onShareApp: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDonationIntervalDialog by remember { mutableStateOf(false) }
    var showAutoSyncDialog by remember { mutableStateOf(false) }
    var showProbeUrlsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var showDohDialog by remember { mutableStateOf(false) }
    var showRoutingDialog by remember { mutableStateOf(false) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }
    var showTlsSecurityDialog by remember { mutableStateOf(false) }

    val vpn = uiState.vpnSettings
    val geo = uiState.iranGeoStatus
    val currentLanguageName = supportedLanguages.firstOrNull { it.first == uiState.languageCode }?.second
        ?: "زبان دستگاه"

    val splitSummary = when (vpn.splitTunnelMode) {
        "exclude" -> "دور زدن تونل برای ${vpn.splitTunnelPackages.size} برنامه"
        "include" -> "فقط ${vpn.splitTunnelPackages.size} برنامه از تونل عبور کنند"
        else -> "همه برنامه‌ها از تونل عبور کنند"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Theme & Language Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.themeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = themeOptions.firstOrNull { it.preset == uiState.themePreset }?.label ?: "پوسته",
                    background = AzadiColors.PastelBlue,
                    foreground = AzadiColors.PrimaryBlue,
                    icon = Icons.Rounded.Palette
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themeOptions.forEach { opt ->
                    val selected = uiState.themePreset == opt.preset
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) AzadiColors.PastelBlue else AzadiColors.GlassSurfaceStrong,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) AzadiColors.PrimaryBlue else AzadiColors.GlassBorderBlue
                        ),
                        modifier = Modifier
                            .clickable { onSelectTheme(opt.preset) }
                            .testTag("theme_option_${opt.preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(opt.swatchPrimary)
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(opt.swatchSecondary)
                            )
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = AzadiColors.TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "فونت برنامه",
                style = MaterialTheme.typography.labelLarge,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "vazirmatn" to "Vazirmatn (استعداد/فارسی)",
                    "google_sans" to "Google Sans",
                    "inter" to "Inter"
                ).forEach { (presetKey, label) ->
                    FilterChip(
                        selected = vpn.fontPreset.equals(presetKey, ignoreCase = true),
                        onClick = { onSelectFontPreset(presetKey) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            SettingsRowItem(
                icon = Icons.Rounded.Language,
                title = strings.languageTitle,
                subtitle = currentLanguageName,
                onClick = { showLanguageDialog = true }
            )
        }

        // VPN Core & Iran Geo Routing Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "اتصال هوشمند و قوانین شبکه (VPN)",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = "Xray 26.12 · Aether 2.5.2",
                    background = AzadiColors.PastelEmerald,
                    foreground = AzadiColors.ConnectedEmerald
                )
            }
            Spacer(Modifier.height(8.dp))

            SettingsSwitchItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "اتصال خودکار هنگام باز شدن برنامه",
                subtitle = "در صورت آماده بودن مجوز VPN، بلافاصله پس از اجرا متصل شود",
                checked = vpn.autoConnectOnLaunch,
                onCheckedChange = onToggleAutoConnectOnLaunch,
                testTag = "switch_auto_connect_launch"
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "انتخاب خودکار سریع‌ترین سرور",
                subtitle = "در اتصال خودکار، سرورها بر اساس کمترین پینگ TCP انتخاب شوند",
                checked = vpn.smartBestServer,
                onCheckedChange = onToggleSmartBestServer,
                testTag = "switch_smart_best_server"
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Public,
                title = "مسیر مستقیم سایت‌های ایران (iran.dat)",
                subtitle = "عبور مستقیم دامنه‌های ایرانی (.ir) و مسدودسازی تبلیغات از مخزن jsDelivr",
                checked = vpn.iranRoutingEnabled,
                onCheckedChange = onToggleIranRouting,
                testTag = "switch_iran_routing"
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Update,
                title = "به‌روزرسانی خودکار iran.dat",
                subtitle = if (geo.installed) "نصب‌شده (${formatBytes(geo.fileSizeBytes)}) · SHA-256: ${geo.sha256Prefix}" else "هنوز دانلود نشده است",
                checked = geo.autoUpdateEnabled,
                onCheckedChange = onToggleIranAutoUpdate
            )

            SettingsRowItem(
                icon = Icons.Rounded.Update,
                title = if (uiState.isUpdatingIranGeo) "در حال دانلود و راستی‌آزمایی iran.dat…" else "دریافت / بررسی دستی iran.dat",
                subtitle = "بررسی هش SHA-256 از bootmortis/iran-hosted-domains",
                onClick = onUpdateIranDatNow
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Public,
                title = "محافظت از نشت IPv6",
                subtitle = "مسدودسازی مسیرهای خروجی IPv6 در هسته Xray برای جلوگیری از نشت هویت",
                checked = vpn.blockIpv6Leaks,
                onCheckedChange = onToggleIpv6LeakGuard,
                testTag = "switch_ipv6_guard"
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Security,
                title = "مسدودسازی نشت ترافیک (Blocking TUN)",
                subtitle = "فعال‌سازی حالت Blocking در رابط VPN اندروید برای پایداری تونل",
                checked = vpn.killSwitchBlocking,
                onCheckedChange = onToggleKillSwitch,
                testTag = "switch_kill_switch"
            )

            SettingsRowItem(
                icon = Icons.Rounded.Dns,
                title = "تنظیم DNS اختصاصی",
                subtitle = if (vpn.secondaryDns.isBlank()) vpn.primaryDns else "${vpn.primaryDns} · ${vpn.secondaryDns}",
                onClick = { showDnsDialog = true }
            )

            SettingsRowItem(
                icon = Icons.Rounded.Http,
                title = "DNS رمزگذاری‌شده (DoH)",
                subtitle = vpn.dohUrl,
                onClick = { showDohDialog = true }
            )

            SettingsRowItem(
                icon = Icons.Rounded.Route,
                title = "قوانین مسیریابی دامنه‌ها",
                subtitle = "مستقیم: ${vpn.bypassDomains.size} دامنه · تونل: ${vpn.proxyDomains.size} دامنه",
                onClick = { showRoutingDialog = true }
            )

            SettingsRowItem(
                icon = Icons.Rounded.Security,
                title = "فینگرپرینت TLS، cipherSuites و اتصال بدون رمز",
                subtitle = "فینگرپرینت: ${vpn.defaultTlsFingerprint} · ${if (vpn.cipherSuites.isBlank()) "Cipher خودکار" else "Cipher سفارشی"}",
                onClick = { showTlsSecurityDialog = true }
            )

            SettingsRowItem(
                icon = Icons.Rounded.AutoAwesome,
                title = strings.aetherEditorTitle,
                subtitle = "MASQUE HTTP/3 · STUN · SNI: ${vpn.aether.sni} · خروجی: ${vpn.aether.carrierOutput}",
                onClick = onOpenAetherEditor
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Route,
                title = "زنجیره سراسری Tor / Psiphon",
                subtitle = "عبور زنجیره‌ای ترافیک خروجی از پل Tor / Aether",
                checked = vpn.universalTorPsiphonChain,
                onCheckedChange = onToggleUniversalTorChain,
                testTag = "switch_universal_tor_chain"
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.Apps,
                title = strings.tvModeTitle,
                subtitle = "نمایش رابط بزرگ و بهینه برای کنترل از راه دور Android TV",
                checked = vpn.tvModeEnabled,
                onCheckedChange = onToggleTvMode,
                testTag = "switch_tv_mode"
            )

            SettingsRowItem(
                icon = Icons.Rounded.Apps,
                title = "تونل تقسیم‌شده برنامه‌ها (Split Tunneling)",
                subtitle = splitSummary,
                onClick = {
                    onLoadInstalledApps()
                    showSplitTunnelDialog = true
                }
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "اعلان‌ها و به‌روزرسانی",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))

            SettingsSwitchItem(
                icon = Icons.Rounded.Notifications,
                title = "نمایش اعلان نسخه جدید",
                subtitle = "در صورت انتشار نسخه اختیاری جدید، اعلان داخل برنامه نمایش داده شود",
                checked = updateState.autoCheckNotificationsEnabled,
                onCheckedChange = onToggleAutoUpdateNotify
            )

            SettingsRowItem(
                icon = Icons.Rounded.Notifications,
                title = "تنظیمات اعلان‌های سیستم اندروید",
                subtitle = "مدیریت کانال اعلان سرویس VPN و پیام‌ها",
                onClick = onOpenNotificationSettings
            )

            SettingsRowItem(
                icon = Icons.Rounded.Timer,
                title = "بازه یادآوری حمایت مالی",
                subtitle = "هر ${uiState.donationMinutes} دقیقه (۱ تا ۵۰۰ دقیقه)",
                onClick = { showDonationIntervalDialog = true }
            )

            SettingsRowItem(
                icon = Icons.Rounded.Update,
                title = "بازه به‌روزرسانی خودکار کانفیگ‌ها",
                subtitle = "هر ${vpn.autoSyncIntervalHours} ساعت (از ۱ ساعت تا ۱ هفته)",
                onClick = { showAutoSyncDialog = true }
            )

            SettingsSwitchItem(
                icon = Icons.Rounded.AutoAwesome,
                title = "حذف خودکار کانفیگ‌های خراب و نامعتبر",
                subtitle = "بررسی سلامت و حذف خودکار سرورهای غیرپاسخگو پس از همگام‌سازی",
                checked = vpn.autoRemoveBrokenConfigs,
                onCheckedChange = onToggleAutoRemoveBroken,
                testTag = "switch_auto_remove_broken"
            )

            SettingsRowItem(
                icon = Icons.Rounded.Http,
                title = "نشانی تست تاخیر، سرعت و اطلاعات اتصال",
                subtitle = "تاخیر: ${vpn.delayTestUrl}",
                onClick = { showProbeUrlsDialog = true }
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ابزارها، اشتراک‌گذاری و پشتیبانی",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(6.dp))

            SettingsRowItem(
                icon = Icons.Rounded.Share,
                title = strings.drawerShareApp,
                subtitle = AzadiViewModel.SHARE_APP_URL,
                onClick = onShareApp
            )
            SettingsRowItem(
                icon = Icons.Rounded.Build,
                title = "مدیریت هسته‌ها و موتورها",
                subtitle = "Xray Core · Tor · Aether MASQUE · Firefox Core",
                onClick = onOpenEngineManager
            )
            SettingsRowItem(
                icon = Icons.Rounded.SupportAgent,
                title = "پشتیبانی آنلاین",
                subtitle = "ارسال تیکت و پیگیری",
                onClick = onOpenSupport
            )
            SettingsRowItem(
                icon = Icons.Rounded.Favorite,
                title = "حمایت اختیاری از توسعه (دونیت)",
                subtitle = AzadiViewModel.DONATE_URL,
                onClick = onOpenDonate
            )
            SettingsRowItem(
                icon = Icons.Rounded.Policy,
                title = "حریم خصوصی و قوانین استفاده",
                subtitle = AzadiViewModel.PRIVACY_URL,
                onClick = { showPrivacyDialog = true }
            )
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showDnsDialog) {
        var primaryText by remember { mutableStateOf(vpn.primaryDns) }
        var secondaryText by remember { mutableStateOf(vpn.secondaryDns) }
        AlertDialog(
            onDismissRequest = { showDnsDialog = false },
            title = { Text("تنظیم سرورهای DNS") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = primaryText,
                        onValueChange = { primaryText = it },
                        singleLine = true,
                        label = { Text("DNS اول (مثال: 1.1.1.1 یا 8.8.8.8)") }
                    )
                    OutlinedTextField(
                        value = secondaryText,
                        onValueChange = { secondaryText = it },
                        singleLine = true,
                        label = { Text("DNS دوم (اختیاری)") }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDnsDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDns(primaryText, secondaryText)
                    showDnsDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showDohDialog) {
        var dohText by remember { mutableStateOf(vpn.dohUrl) }
        AlertDialog(
            onDismissRequest = { showDohDialog = false },
            title = { Text("DNS رمزگذاری‌شده (DoH)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dohText,
                        onValueChange = { dohText = it },
                        singleLine = true,
                        label = { Text("نشانی HTTPS سرویس DoH") }
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Cloudflare" to "https://1.1.1.1/dns-query",
                            "Google" to "https://dns.google/dns-query",
                            "Quad9" to "https://dns.quad9.net/dns-query",
                            "Shecan" to "https://free.shecan.ir/dns-query"
                        ).forEach { (label, url) ->
                            FilterChip(
                                selected = dohText == url,
                                onClick = { dohText = url },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDohDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDohUrl(dohText)
                    showDohDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showRoutingDialog) {
        var bypassText by remember { mutableStateOf(vpn.bypassDomains.joinToString("\n")) }
        var proxyText by remember { mutableStateOf(vpn.proxyDomains.joinToString("\n")) }
        AlertDialog(
            onDismissRequest = { showRoutingDialog = false },
            title = { Text("قوانین مسیریابی دامنه‌ها") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "در هر خط یک دامنه یا الگوی Xray وارد کنید (مثال: domain:ir یا geosite:ir).",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = bypassText,
                        onValueChange = { bypassText = it },
                        minLines = 3,
                        maxLines = 5,
                        label = { Text("دامنه‌های مستقیم (بدون فیلترشکن)") }
                    )
                    OutlinedTextField(
                        value = proxyText,
                        onValueChange = { proxyText = it },
                        minLines = 3,
                        maxLines = 5,
                        label = { Text("دامنه‌های اجباری از تونل (Proxy)") }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRoutingDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDomainRules(bypassText, proxyText)
                    showRoutingDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showSplitTunnelDialog) {
        var selectedMode by remember { mutableStateOf(vpn.splitTunnelMode) }
        var selectedPkgs by remember { mutableStateOf(vpn.splitTunnelPackages) }
        var appQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSplitTunnelDialog = false },
            title = { Text("تونل تقسیم‌شده برنامه‌ها") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selectedMode == "all",
                            onClick = { selectedMode = "all" },
                            label = { Text("همه") }
                        )
                        FilterChip(
                            selected = selectedMode == "exclude",
                            onClick = { selectedMode = "exclude" },
                            label = { Text("استثنا") }
                        )
                        FilterChip(
                            selected = selectedMode == "include",
                            onClick = { selectedMode = "include" },
                            label = { Text("فقط انتخابی") }
                        )
                    }
                    if (selectedMode != "all") {
                        OutlinedTextField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            singleLine = true,
                            label = { Text("جستجوی برنامه…") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (uiState.isLoadingApps) {
                            CircularProgressIndicator()
                        } else {
                            val filteredApps = uiState.installedApps.filter {
                                appQuery.isBlank() ||
                                    it.label.contains(appQuery, ignoreCase = true) ||
                                    it.packageName.contains(appQuery, ignoreCase = true)
                            }
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 280.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                filteredApps.forEach { app ->
                                    val checked = selectedPkgs.contains(app.packageName)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedPkgs = if (checked) {
                                                    selectedPkgs - app.packageName
                                                } else {
                                                    selectedPkgs + app.packageName
                                                }
                                            }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                selectedPkgs = if (isChecked) {
                                                    selectedPkgs + app.packageName
                                                } else {
                                                    selectedPkgs - app.packageName
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.packageName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AzadiColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSplitTunnelDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSplitTunnel(selectedMode, selectedPkgs)
                    showSplitTunnelDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(strings.languageTitle) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    supportedLanguages.forEach { (code, name) ->
                        val selected = uiState.languageCode == code
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) AzadiColors.PastelBlue else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showLanguageDialog = false
                                    onSelectLanguage(code)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = name, style = MaterialTheme.typography.bodyMedium)
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "انتخاب‌شده",
                                        tint = AzadiColors.PrimaryBlue
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("بستن") }
            }
        )
    }

    if (showDonationIntervalDialog) {
        var minutesText by remember { mutableStateOf(uiState.donationMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showDonationIntervalDialog = false },
            title = { Text("بازه یادآوری حمایت (۱ تا ۵۰۰ دقیقه)") },
            text = {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    label = { Text("دقیقه") }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDonationIntervalDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = minutesText.toIntOrNull()
                    if (value != null && value in 1..500) {
                        onSetDonationMinutes(value)
                        showDonationIntervalDialog = false
                    }
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("حریم خصوصی و قوانین استفاده") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "اطلاعات فنی پایه (مدل دستگاه، نوع شبکه، DNS فعال و نسخه سیستم‌عامل) صرفاً برای پایداری اتصال، تشخیص نشت IP/DNS و گزارش خطای ارسالی کاربر روی خود دستگاه نمایش داده می‌شود و هیچ اطلاعات شخصی بدون اجازه کاربر جمع‌آوری یا منتشر نمی‌شود.\n\nقوانین کامل استفاده در نشانی:\n${AzadiViewModel.PRIVACY_URL}\n\nتماس پشتیبانی: ahmadiapps@outlook.com",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPrivacyDialog = false
                    onOpenUrl(AzadiViewModel.PRIVACY_URL)
                }) { Text("مشاهده در مرورگر") }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("تأیید") }
            }
        )
    }

    if (showTlsSecurityDialog) {
        var fpText by remember { mutableStateOf(vpn.defaultTlsFingerprint) }
        var cipherText by remember { mutableStateOf(vpn.cipherSuites) }
        var allowUnencrypted by remember { mutableStateOf(vpn.allowUnencryptedPublicLinks) }
        AlertDialog(
            onDismissRequest = { showTlsSecurityDialog = false },
            title = { Text("تنظیمات TLS، cipherSuites و unsafe") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("فینگرپرینت TLS پیش‌فرض", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ir.co.azadi.clinet.vpn.VpnPreferencesRepository.AVAILABLE_FINGERPRINTS.forEach { fp ->
                            FilterChip(
                                selected = fpText.equals(fp, ignoreCase = true),
                                onClick = { fpText = fp },
                                label = { Text(if (fp == "unsafe") "unsafe" else fp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = cipherText,
                        onValueChange = { cipherText = it },
                        singleLine = true,
                        label = { Text("cipherSuites") },
                        placeholder = { Text("TLS_AES_128_GCM_SHA256:...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ir.co.azadi.clinet.vpn.VpnPreferencesRepository.AVAILABLE_CIPHER_SUITES.forEach { (suite, title) ->
                            FilterChip(
                                selected = cipherText == suite,
                                onClick = { cipherText = suite },
                                label = { Text(title) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "اجازه اتصال غیررمزنگاری‌شده برای آدرس عمومی (VLESS / Trojan)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = allowUnencrypted, onCheckedChange = { allowUnencrypted = it })
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showTlsSecurityDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveTlsSecurityOptions(fpText, cipherText, allowUnencrypted)
                    showTlsSecurityDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showAutoSyncDialog) {
        var hoursText by remember { mutableStateOf(vpn.autoSyncIntervalHours.toString()) }
        AlertDialog(
            onDismissRequest = { showAutoSyncDialog = false },
            title = { Text("بازه به‌روزرسانی خودکار کانفیگ‌ها") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to "۱ ساعت",
                            6 to "۶ ساعت",
                            12 to "۱۲ ساعت",
                            24 to "۱ روز",
                            72 to "۳ روز",
                            168 to "۱ هفته"
                        ).forEach { (hrs, label) ->
                            FilterChip(
                                selected = hoursText == hrs.toString(),
                                onClick = { hoursText = hrs.toString() },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it.filter { ch -> ch.isDigit() } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        label = { Text("ساعت (۱ تا ۱۶۸)") }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAutoSyncDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = hoursText.toIntOrNull()?.coerceIn(1, 168) ?: vpn.autoSyncIntervalHours
                    onSetAutoSyncIntervalHours(value)
                    showAutoSyncDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }

    if (showProbeUrlsDialog) {
        var delayUrlInput by remember { mutableStateOf(vpn.delayTestUrl) }
        var speedUrlInput by remember { mutableStateOf(vpn.speedTestDownloadUrl) }
        var infoUrlInput by remember { mutableStateOf(vpn.connectionInfoUrl) }
        AlertDialog(
            onDismissRequest = { showProbeUrlsDialog = false },
            title = { Text("آدرس‌های تست تاخیر، سرعت و IP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = delayUrlInput,
                        onValueChange = { delayUrlInput = it },
                        singleLine = true,
                        label = { Text("آدرس تست تاخیر واقعی (HTTPS)") }
                    )
                    OutlinedTextField(
                        value = speedUrlInput,
                        onValueChange = { speedUrlInput = it },
                        singleLine = true,
                        label = { Text("آدرس تست دانلود سرعت (HTTPS)") }
                    )
                    OutlinedTextField(
                        value = infoUrlInput,
                        onValueChange = { infoUrlInput = it },
                        singleLine = true,
                        label = { Text("آدرس اطلاعات اتصال و IP واقعی (HTTPS)") }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showProbeUrlsDialog = false }) { Text(strings.cancelBtn) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDiagnosticProbeUrls(delayUrlInput, speedUrlInput, infoUrlInput)
                    showProbeUrlsDialog = false
                }) { Text(strings.saveBtn) }
            }
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AzadiColors.PrimaryBlue
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = AzadiColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AzadiColors.GlassSurfaceStrong.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = AzadiColors.PrimaryBlue)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AzadiColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary
                )
            }
        }
    }
}
