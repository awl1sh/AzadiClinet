package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun ServersScreen(
    uiState: AzadiUiState,
    onRefresh: () -> Unit,
    onPing: (ConfigCatalog.Entry) -> Unit,
    onSelectAndConnect: (String) -> Unit,
    onSelectOnly: (String) -> Unit,
    onDeleteUserConfig: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(uiState.entries, query) {
        val q = query.trim()
        if (q.isEmpty()) uiState.entries
        else uiState.entries.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.config.contains(q, ignoreCase = true)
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
                        text = "فهرست سرورهای فعال",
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
                        Icon(Icons.Rounded.Refresh, contentDescription = "تازه‌سازی", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("تازه‌سازی")
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جستجو بر اساس نام یا پروتکل...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.7f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.55f),
                    focusedBorderColor = AzadiColors.PrimaryBlue,
                    unfocusedBorderColor = AzadiColors.GlassBorderBlue
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "builtin_engines") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BuiltInModeCard(
                        title = "موتور Tor",
                        subtitle = "Socks 9050 · ناشناس‌سازی",
                        selected = uiState.currentConfig.equals("tor", ignoreCase = true),
                        onClick = { onSelectAndConnect("tor") },
                        modifier = Modifier.weight(1f)
                    )
                    BuiltInModeCard(
                        title = "موتور Aether",
                        subtitle = "MASQUE · اندروید ۱۰+",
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
                                "سروری یافت نشد. از صفحه «افزودن کانفیگ» لینک اشتراک یا کانفیگ اضافه کنید یا دکمه تازه‌سازی را بزنید."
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
                    ServerItemCard(
                        entry = entry,
                        isSelected = isSelected,
                        pingText = pingText,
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
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AzadiColors.TextPrimary
        )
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
    isSelected: Boolean,
    pingText: String,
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
                    if (entry.source == "کاربر") {
                        GlassPill(
                            text = "ذخیره‌شده",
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
                Text("اتصال")
            }
        }
    }
}
