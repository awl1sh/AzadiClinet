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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.online.OnlineConfigItem
import ir.co.azadi.clinet.ui.OnlineConfigsUiState
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatIsoDate
import ir.co.azadi.clinet.ui.components.formatTimestamp
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun OnlineConfigsScreen(
    state: OnlineConfigsUiState,
    onSaveEndpoint: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onIncrementalSync: () -> Unit,
    onTriggerServerSync: () -> Unit,
    onFilterChange: (protocol: String, country: String, source: String, query: String) -> Unit,
    onConnectItem: (OnlineConfigItem) -> Unit,
    onSaveItemToLocal: (OnlineConfigItem) -> Unit,
    onRemoveItemLocally: (OnlineConfigItem) -> Unit,
    onRestoreRemovedItems: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showServerEditor by remember(state.serverUrl, state.apiKey) {
        mutableStateOf(state.serverUrl.isBlank() || state.apiKey.isBlank())
    }
    var urlInput by remember(state.serverUrl) { mutableStateOf(state.serverUrl) }
    var apiKeyInput by remember(state.apiKey) { mutableStateOf(state.apiKey) }
    var revealApiKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Endpoint & Worker Status Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isFromCache || state.serverUrl.isBlank()) {
                                Icons.Rounded.CloudOff
                            } else {
                                Icons.Rounded.CloudDone
                            },
                            contentDescription = "وضعیت اتصال سرور",
                            tint = if (state.serverUrl.isBlank()) AzadiColors.WarningAmber else AzadiColors.PrimaryBlue
                        )
                        Column {
                            Text(
                                text = "کانفیگ‌های آنلاین تلگرام",
                                style = MaterialTheme.typography.titleMedium,
                                color = AzadiColors.TextPrimary
                            )
                            Text(
                                text = if (state.serverUrl.isBlank()) {
                                    "نشانی بک‌اند API تنظیم نشده است"
                                } else {
                                    state.serverUrl
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AzadiColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(onClick = { showServerEditor = !showServerEditor }) {
                        Text(if (showServerEditor) "بستن" else "تنظیم سرور")
                    }
                }

                if (showServerEditor) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("نشانی HTTPS سرور مرکزی (ConfigHub API v1)") },
                        placeholder = { Text("https://hajirobot.ir/azadivpn/public/api/v1") },
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_api_url_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("کلید X-API-Key (ذخیره‌سازی امن با Android Keystore)") },
                        leadingIcon = { Icon(Icons.Rounded.SettingsEthernet, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { revealApiKey = !revealApiKey }) {
                                Icon(
                                    imageVector = if (revealApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (revealApiKey) "مخفی کردن کلید" else "نمایش کلید"
                                )
                            }
                        },
                        visualTransformation = if (revealApiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_api_key_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveEndpoint(urlInput, apiKeyInput)
                                showServerEditor = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_online_api_button")
                        ) {
                            Text("ذخیره و دریافت")
                        }
                        if (state.removedCount > 0) {
                            OutlinedButton(
                                onClick = onRestoreRemovedItems,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("بازگردانی حذف‌شده‌ها (${state.removedCount})")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasError = state.lastErrorMessage != null
                    GlassPill(
                        text = when {
                            hasError && state.lastHttpStatus > 0 -> "خطا HTTP ${state.lastHttpStatus}"
                            state.isFromCache -> "کش آفلاین فعال"
                            else -> "متصل به API (200)"
                        },
                        background = when {
                            hasError -> AzadiColors.PastelRose
                            state.isFromCache -> AzadiColors.PastelAmber
                            else -> AzadiColors.PastelEmerald
                        },
                        foreground = when {
                            hasError -> AzadiColors.DangerRose
                            state.isFromCache -> AzadiColors.WarningAmber
                            else -> AzadiColors.ConnectedEmerald
                        }
                    )
                    state.syncStatus?.let { st ->
                        val workerLabel = if (st.workerEnabled) {
                            "کارگر: ${st.workerStatus.ifBlank { "فعال" }}"
                        } else {
                            "کارگر غیرفعال"
                        }
                        GlassPill(
                            text = "$workerLabel · ${st.approvedConfigs} تاییدشده",
                            background = AzadiColors.PastelBlue,
                            foreground = AzadiColors.PrimaryBlue
                        )
                    }
                    if (state.lastSinceId > 0L) {
                        GlassPill(
                            text = "since_id: ${state.lastSinceId}",
                            background = AzadiColors.PastelPurple,
                            foreground = AzadiColors.SoftPurple
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.statusMessage.ifBlank {
                        "آخرین دریافت: ${formatTimestamp(state.lastFetchedAtMillis)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.lastErrorMessage != null) AzadiColors.DangerRose else AzadiColors.TextSecondary
                )
                state.syncStatus?.lastSyncedAt?.takeIf { it.isNotBlank() }?.let { synced ->
                    Text(
                        text = "آخرین اجرای کارگر سرور: ${formatIsoDate(synced)} · آخرین همگام‌سازی کلاینت: ${formatTimestamp(state.lastFetchedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AzadiColors.TextMuted
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onIncrementalSync,
                        enabled = !state.isLoading && state.serverUrl.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_refresh_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("همگام‌سازی جدید", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !state.isLoading && state.serverUrl.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                        modifier = Modifier.testTag("online_full_sync_button")
                    ) {
                        Text("کل صفحه", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onTriggerServerSync,
                        enabled = !state.isSyncTriggering && state.serverUrl.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                        modifier = Modifier.testTag("online_sync_worker_button")
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = "وضعیت سرور", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Search & Filters Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { q ->
                        onFilterChange(state.selectedProtocol, state.selectedCountry, state.selectedSource, q)
                    },
                    label = { Text("جستجو بر اساس نام، هاست یا پروتکل") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_search_input")
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "پروتکل",
                    style = MaterialTheme.typography.labelMedium,
                    color = AzadiColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedProtocol.isBlank(),
                        onClick = { onFilterChange("", state.selectedCountry, state.selectedSource, state.query) },
                        label = { Text("همه") }
                    )
                    val protocols = if (state.protocols.isNotEmpty()) {
                        state.protocols.map { it.key to "${it.key} (${it.count})" }
                    } else {
                        listOf("VLESS" to "VLESS", "VMESS" to "VMess", "TROJAN" to "Trojan", "SHADOWSOCKS" to "SS", "SOCKS" to "SOCKS")
                    }
                    protocols.forEach { (key, label) ->
                        FilterChip(
                            selected = state.selectedProtocol.equals(key, ignoreCase = true),
                            onClick = {
                                val next = if (state.selectedProtocol.equals(key, ignoreCase = true)) "" else key
                                onFilterChange(next, state.selectedCountry, state.selectedSource, state.query)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                if (state.countries.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "کشور",
                        style = MaterialTheme.typography.labelMedium,
                        color = AzadiColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedCountry.isBlank(),
                            onClick = { onFilterChange(state.selectedProtocol, "", state.selectedSource, state.query) },
                            label = { Text("همه کشورها") }
                        )
                        state.countries.forEach { facet ->
                            FilterChip(
                                selected = state.selectedCountry.equals(facet.key, ignoreCase = true),
                                onClick = {
                                    val next = if (state.selectedCountry.equals(facet.key, ignoreCase = true)) "" else facet.key
                                    onFilterChange(state.selectedProtocol, next, state.selectedSource, state.query)
                                },
                                label = { Text("${facet.key} (${facet.count})") }
                            )
                        }
                    }
                }

                if (state.sources.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "منبع تلگرام",
                        style = MaterialTheme.typography.labelMedium,
                        color = AzadiColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedSource.isBlank(),
                            onClick = { onFilterChange(state.selectedProtocol, state.selectedCountry, "", state.query) },
                            label = { Text("همه منابع") }
                        )
                        state.sources.forEach { src ->
                            FilterChip(
                                selected = state.selectedSource.equals(src.identifier, ignoreCase = true),
                                onClick = {
                                    val next = if (state.selectedSource.equals(src.identifier, ignoreCase = true)) "" else src.identifier
                                    onFilterChange(state.selectedProtocol, state.selectedCountry, next, state.query)
                                },
                                label = { Text("${src.name.ifBlank { src.identifier }} (${src.approvedCount})") }
                            )
                        }
                    }
                }
            }
        }

        if (state.items.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (state.serverUrl.isBlank()) {
                            "برای دریافت کانفیگ‌های آنلاین، ابتدا نشانی HTTPS سرور پنل مرکزی خود را در بخش «تنظیم سرور» بالا وارد و ذخیره کنید."
                        } else {
                            "کانفیگ آنلاینی مطابق فیلتر فعلی یافت نشد."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AzadiColors.TextSecondary
                    )
                }
            }
        } else {
            items(state.items, key = { it.id }) { item ->
                OnlineConfigCard(
                    item = item,
                    onConnect = { onConnectItem(item) },
                    onSaveLocal = { onSaveItemToLocal(item) },
                    onRemoveLocal = { onRemoveItemLocally(item) }
                )
            }
        }
    }
}

@Composable
private fun OnlineConfigCard(
    item: OnlineConfigItem,
    onConnect: () -> Unit,
    onSaveLocal: () -> Unit,
    onRemoveLocal: () -> Unit
) {
    val compatible = remember(item.rawConfig) { item.isCompatible }

    GlassCard(modifier = Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AzadiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${item.host}:${item.port}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemoveLocal) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف از لیست محلی",
                    tint = AzadiColors.DangerRose
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassPill(
                text = item.protocol.ifBlank { "CONFIG" },
                background = AzadiColors.PastelBlue,
                foreground = AzadiColors.PrimaryBlue
            )
            GlassPill(
                text = item.country.ifBlank { "UNKNOWN" },
                background = AzadiColors.PastelPurple,
                foreground = AzadiColors.SoftPurple
            )
            if (item.categoryName.isNotBlank()) {
                GlassPill(
                    text = item.categoryName,
                    background = AzadiColors.PastelCyan,
                    foreground = AzadiColors.SkyBlue
                )
            }
            if (item.sourceName.isNotBlank() || item.sourceIdentifier.isNotBlank()) {
                GlassPill(
                    text = item.sourceName.ifBlank { item.sourceIdentifier },
                    background = AzadiColors.PastelCyan,
                    foreground = AzadiColors.SkyBlue
                )
            }
            GlassPill(
                text = if (compatible) "سازگار با Xray" else "ناسازگار",
                background = if (compatible) AzadiColors.PastelEmerald else AzadiColors.PastelRose,
                foreground = if (compatible) AzadiColors.ConnectedEmerald else AzadiColors.DangerRose
            )
        }

        if (item.updatedAt.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "به‌روزرسانی: ${formatIsoDate(item.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = AzadiColors.TextSecondary
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onConnect,
                enabled = compatible,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzadiColors.PrimaryBlue),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("اتصال")
            }
            OutlinedButton(
                onClick = onSaveLocal,
                enabled = compatible,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("افزودن به ذخیره")
            }
        }
    }
}
