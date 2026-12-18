package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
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
import ir.co.azadi.clinet.ui.theme.AzadiColors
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
    "pt" to "Português",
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

@Composable
fun SettingsScreen(
    uiState: AzadiUiState,
    updateState: UpdateUiState,
    onSelectLanguage: (String) -> Unit,
    onToggleAutoUpdateNotify: (Boolean) -> Unit,
    onSetDonationMinutes: (Int) -> Unit,
    onToggleAutoConnectOnLaunch: (Boolean) -> Unit,
    onToggleSmartBestServer: (Boolean) -> Unit,
    onToggleIpv6LeakGuard: (Boolean) -> Unit,
    onToggleKillSwitch: (Boolean) -> Unit,
    onSaveDns: (String, String) -> Unit,
    onSaveDomainRules: (String, String) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onSaveSplitTunnel: (String, Set<String>) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenEngineManager: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showDonationIntervalDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var showRoutingDialog by remember { mutableStateOf(false) }
    var showSplitTunnelDialog by remember { mutableStateOf(false) }

    val vpn = uiState.vpnSettings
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
                    text = "Xray TUN",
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
                icon = Icons.Rounded.Route,
                title = "قوانین مسیریابی دامنه‌ها",
                subtitle = "مستقیم: ${vpn.bypassDomains.size} دامنه · تونل: ${vpn.proxyDomains.size} دامنه",
                onClick = { showRoutingDialog = true }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ظاهر و زبان برنامه",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = "پوسته روشن شیشه‌ای",
                    background = AzadiColors.PastelBlue,
                    foreground = AzadiColors.PrimaryBlue
                )
            }
            Spacer(Modifier.height(10.dp))

            SettingsRowItem(
                icon = Icons.Rounded.Language,
                title = "زبان برنامه (۲۵ زبان زنده دنیا)",
                subtitle = currentLanguageName,
                onClick = { showLanguageDialog = true }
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
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ابزارها و خدمات آنلاین",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(6.dp))

            SettingsRowItem(
                icon = Icons.Rounded.Build,
                title = "مدیریت هسته‌ها و موتورها",
                subtitle = "Xray Core · Tor · Aether MASQUE",
                onClick = onOpenEngineManager
            )
            SettingsRowItem(
                icon = Icons.Rounded.SupportAgent,
                title = "پشتیبانی آنلاین",
                subtitle = "ارسال تیکت و پیگیری",
                onClick = onOpenSupport
            )
            SettingsRowItem(
                icon = Icons.Rounded.AdminPanelSettings,
                title = "پنل مدیریت پیام‌ها و تبلیغات",
                subtitle = AzadiViewModel.ADMIN_PANEL,
                onClick = { onOpenUrl(AzadiViewModel.ADMIN_PANEL) }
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
                TextButton(onClick = { showDnsDialog = false }) { Text("لغو") }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDns(primaryText, secondaryText)
                    showDnsDialog = false
                }) { Text("ذخیره") }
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
                TextButton(onClick = { showRoutingDialog = false }) { Text("لغو") }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveDomainRules(bypassText, proxyText)
                    showRoutingDialog = false
                }) { Text("ذخیره") }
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
                TextButton(onClick = { showSplitTunnelDialog = false }) { Text("لغو") }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSplitTunnel(selectedMode, selectedPkgs)
                    showSplitTunnelDialog = false
                }) { Text("ذخیره") }
            }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("انتخاب زبان برنامه") },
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
                TextButton(onClick = { showDonationIntervalDialog = false }) { Text("لغو") }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = minutesText.toIntOrNull()
                    if (value != null && value in 1..500) {
                        onSetDonationMinutes(value)
                        showDonationIntervalDialog = false
                    }
                }) { Text("ذخیره") }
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
                        text = "اطلاعات فنی پایه (مدل دستگاه، نسخه سیستم‌عامل و وضعیت شبکه) صرفاً برای پایداری اتصال، بررسی نسخه و گزارش خطای ارسالی کاربر استفاده می‌شود و هیچ اطلاعات شخصی بدون اجازه کاربر جمع‌آوری یا منتشر نمی‌شود.\n\nقوانین کامل استفاده در نشانی:\n${AzadiViewModel.PRIVACY_URL}\n\nتماس پشتیبانی: ahmadiapps@outlook.com",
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
        color = Color.White.copy(alpha = 0.56f),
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
