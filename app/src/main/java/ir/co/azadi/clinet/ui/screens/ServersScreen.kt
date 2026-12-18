package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.Config
import ir.co.azadi.clinet.ConfigCatalog
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.detectProtocolLabel
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors

private fun countryDisplayLabel(code: String): String = when (code.uppercase()) {
    "DE" -> "🇩🇪 آلمان (DE)"
    "US" -> "🇺🇸 آمریکا (US)"
    "NL" -> "🇳🇱 هلند (NL)"
    "FI" -> "🇫🇮 فنلاند (FI)"
    "GB" -> "🇬🇧 انگلیس (GB)"
    "TR" -> "🇹🇷 ترکیه (TR)"
    "FR" -> "🇫🇷 فرانسه (FR)"
    "CA" -> "🇨🇦 کانادا (CA)"
    "SG" -> "🇸🇬 سنگاپور (SG)"
    "JP" -> "🇯🇵 ژاپن (JP)"
    "IR" -> "🇮🇷 ایران (IR)"
    "MASQUE", "WARP" -> "🛡️ MASQUE / WARP"
    else -> "🌐 عمومی ($code)"
}

@Composable
fun ServersScreen(
    uiState: AzadiUiState,
    onRefresh: () -> Unit,
    onRunRobinHoodPing: () -> Unit,
    onPurgeBrokenConfigs: () -> Unit,
    onPing: (ConfigCatalog.Entry) -> Unit,
    onSelectAndConnect: (String) -> Unit,
    onSelectOnly: (String) -> Unit,
    onDeleteUserConfig: (String) -> Unit,
    onToggleIranRouting: (Boolean) -> Unit,
    onUpdateIranDat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("") }

    val countryCounts = remember(uiState.entries) {
        uiState.entries
            .groupingBy { ConfigCatalog.detectCountryCode(it.name, it.config) }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val filtered = remember(uiState.entries, query, selectedCountry) {
        val q = query.trim()
        uiState.entries.filter { entry ->
            val countryOk = selectedCountry.isBlank() ||
                ConfigCatalog.detectCountryCode(entry.name, entry.config)
                    .equals(selectedCountry, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                entry.name.contains(q, ignoreCase = true) ||
                entry.config.contains(q, ignoreCase = true)
            countryOk && queryOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.routeServers,
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                    Text(
                        text = uiState.catalogStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onRefresh,
                    enabled = !uiState.isRefreshingConfigs,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("refresh_servers_button")
                ) {
                    if (uiState.isRefreshingConfigs) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refreshBtn, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(strings.refreshBtn)
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جستجو بر اساس نام، کشور یا پروتکل...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AzadiColors.GlassSurfaceStrong,
                    unfocusedContainerColor = AzadiColors.GlassSurface,
                    focusedBorderColor = AzadiColors.PrimaryBlue,
                    unfocusedBorderColor = AzadiColors.GlassBorderBlue
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRunRobinHoodPing,
                    enabled = !uiState.isRunningRobinHoodPing && uiState.entries.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("robinhood_auto_ping_button")
                ) {
                    if (uiState.isRunningRobinHoodPing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text("پینگ ۵تایی…", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.robinHoodPingBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onPurgeBrokenConfigs,
                    enabled = !uiState.isPurgingBrokenConfigs && uiState.entries.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzadiColors.DangerRose.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("purge_broken_configs_button")
                ) {
                    if (uiState.isPurgingBrokenConfigs) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AzadiColors.DangerRose, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("حذف خراب‌ها", color = AzadiColors.DangerRose, maxLines = 1)
                }
            }

            if (countryCounts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCountry.isBlank(),
                        onClick = { selectedCountry = "" },
                        label = { Text("${strings.allCountries} (${uiState.entries.size})") }
                    )
                    countryCounts.forEach { (code, count) ->
                        FilterChip(
                            selected = selectedCountry.equals(code, ignoreCase = true),
                            onClick = {
                                selectedCountry = if (selectedCountry.equals(code, ignoreCase = true)) "" else code
                            },
                            label = { Text("${countryDisplayLabel(code)} · $count") }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Dedicated Iran Internet Optimization & iran.dat CDN Routing Card
            item(key = "iran_internet_repo_card") {
                val geo = uiState.iranGeoStatus
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = AzadiColors.PastelEmerald.copy(alpha = 0.45f),
                    borderColor = AzadiColors.ConnectedEmerald.copy(alpha = 0.35f),
                    padding = 14.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = AzadiColors.ConnectedEmerald
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.iranOptimized + " (iran.dat)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AzadiColors.TextPrimary
                            )
                            Text(
                                text = if (geo.installed) {
                                    "دیتابیس iran.dat نصب شد (${formatBytes(geo.fileSizeBytes)}) · عبور مستقیم سایت‌های داخلی و مسدودسازی تبلیغات"
                                } else {
                                    "مسیریابی دامنه‌های .ir و بانک/خدمات ایران بدون فیلترشکن از مخزن jsDelivr CDN"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AzadiColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = uiState.vpnSettings.iranRoutingEnabled,
                            onCheckedChange = onToggleIranRouting
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassPill(
                            text = if (geo.installed) "SHA-256 تأییدشده" else "در انتظار دانلود از CDN",
                            background = if (geo.installed) AzadiColors.PastelEmerald else AzadiColors.PastelAmber,
                            foreground = if (geo.installed) AzadiColors.ConnectedEmerald else AzadiColors.WarningAmber
                        )
                        OutlinedButton(
                            onClick = onUpdateIranDat,
                            enabled = !uiState.isUpdatingIranGeo,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
                        ) {
                            if (uiState.isUpdatingIranGeo) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Update, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (geo.installed) "به‌روزرسانی iran.dat" else "دانلود iran.dat")
                        }
                    }
                }
            }

            item(key = "builtin_engines") {
                val torPingBadge = when {
                    uiState.torStatus.latencyMs >= 0L -> "${uiState.torStatus.latencyMs} ms"
                    uiState.torStatus.torPortOpen -> "آماده"
                    else -> "غیرفعال"
                }
                val aetherPing = uiState.sniPingResults[uiState.vpnSettings.aether.sni] ?: "HTTP/3"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BuiltInModeCard(
                        title = "موتور Tor",
                        subtitle = "Socks 9050 · ناشناس‌سازی",
                        badge = torPingBadge,
                        selected = uiState.currentConfig.equals("tor", ignoreCase = true),
                        onClick = { onSelectAndConnect("tor") },
                        modifier = Modifier.weight(1f)
                    )
                    BuiltInModeCard(
                        title = "موتور Aether",
                        subtitle = "MASQUE · اندروید ۱۰+",
                        badge = aetherPing,
                        selected = uiState.currentConfig.equals("aether", ignoreCase = true),
                        onClick = { onSelectAndConnect("aether") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_servers") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (uiState.isRefreshingConfigs) {
                                "در حال دریافت سرورها از منابع اشتراک..."
                            } else {
                                "سروری با فیلتر فعلی یافت نشد. فیلتر کشور را تغییر دهید یا دکمه تازه‌سازی را بزنید."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = AzadiColors.TextSecondary
                        )
                    }
                }
            } else {
                items(filtered.take(150), key = { it.config }) { entry ->
                    val isSelected = uiState.currentConfig == entry.config
                    val pingText = uiState.pingResults[entry.config] ?: "تست TCP"
                    val countryTag = ConfigCatalog.detectCountryCode(entry.name, entry.config)
                    ServerItemCard(
                        entry = entry,
                        countryTag = countryTag,
                        isSelected = isSelected,
                        pingText = pingText,
                        connectLabel = strings.connectBtn,
                        onPing = { onPing(entry) },
                        onSelect = { onSelectOnly(entry.config) },
                        onConnect = { onSelectAndConnect(entry.config) },
                        onDelete = if (entry.source == "کاربر") {
                            { onDeleteUserConfig(entry.config) }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun BuiltInModeCard(
    title: String,
    subtitle: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        containerColor = if (selected) AzadiColors.PastelBlue.copy(alpha = 0.85f) else AzadiColors.GlassSurface,
        borderColor = if (selected) AzadiColors.PrimaryBlue else AzadiColors.GlassBorder,
        padding = 12.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            GlassPill(
                text = badge,
                background = AzadiColors.PastelCyan,
                foreground = AzadiColors.SkyBlue
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AzadiColors.TextSecondary
        )
    }
}

@Composable
private fun ServerItemCard(
    entry: ConfigCatalog.Entry,
    countryTag: String,
    isSelected: Boolean,
    pingText: String,
    connectLabel: String,
    onPing: () -> Unit,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isSelected) AzadiColors.PastelBlue.copy(alpha = 0.78f) else AzadiColors.GlassSurface,
        borderColor = if (isSelected) AzadiColors.PrimaryBlue.copy(alpha = 0.55f) else AzadiColors.GlassBorder,
        padding = 14.dp,
        onClick = onSelect
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassPill(
                        text = detectProtocolLabel(entry.config),
                        background = AzadiColors.PastelPurple,
                        foreground = AzadiColors.SoftPurple
                    )
                    GlassPill(
                        text = countryDisplayLabel(countryTag),
                        background = AzadiColors.PastelCyan,
                        foreground = AzadiColors.SkyBlue
                    )
                    if (pingText != "تست TCP") {
                        val isOffline = pingText == "قطع"
                        GlassPill(
                            text = pingText,
                            background = if (isOffline) AzadiColors.PastelRose else AzadiColors.PastelEmerald,
                            foreground = if (isOffline) AzadiColors.DangerRose else AzadiColors.ConnectedEmerald
                        )
                    }
                    if (entry.source == "کاربر") {
                        GlassPill(
                            text = "ساخته/ذخیره‌شده",
                            background = AzadiColors.PastelEmerald,
                            foreground = AzadiColors.ConnectedEmerald
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "انتخاب‌شده",
                            tint = AzadiColors.PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Config.endpointLabel(entry.config),
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف کانفیگ ذخیره‌شده",
                        tint = AzadiColors.DangerRose
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPing,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(pingText, maxLines = 1)
            }

            Button(
                onClick = onConnect,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                modifier = Modifier.weight(1f)
            ) {
                Text(connectLabel)
            }
        }
    }
}
