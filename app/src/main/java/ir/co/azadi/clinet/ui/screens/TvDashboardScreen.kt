package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ConfigCatalog
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.GlassCanvasBackground
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.components.formatDuration
import ir.co.azadi.clinet.ui.components.formatSpeed
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun TvDashboardScreen(
    uiState: AzadiUiState,
    onToggleConnection: () -> Unit,
    onSmartConnect: () -> Unit,
    onConnectAether: () -> Unit,
    onSelectAndConnect: (String) -> Unit,
    onOpenDiagnostics: () -> Unit,
    onExitTvMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    GlassCanvasBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // TV Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = strings.tvModeTitle,
                        tint = AzadiColors.PrimaryBlue,
                        modifier = Modifier.size(34.dp)
                    )
                    Column {
                        Text(
                            text = "AzadiVPN · آزادی وی‌پی‌ان (TV)",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = AzadiColors.TextPrimary
                        )
                        Text(
                            text = uiState.selectedServerName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AzadiColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassPill(
                        text = if (uiState.isConnected) strings.connectedBadge else strings.readyBadge,
                        background = if (uiState.isConnected) AzadiColors.PastelEmerald else AzadiColors.PastelBlue,
                        foreground = if (uiState.isConnected) AzadiColors.ConnectedEmerald else AzadiColors.PrimaryBlue
                    )
                    OutlinedButton(
                        onClick = onExitTvMode,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Smartphone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نمای موبایل")
                    }
                }
            }

            // Primary TV Hero Control Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TvFocusableActionCard(
                    title = if (uiState.isConnected) strings.disconnectBtn else strings.connectBtn,
                    subtitle = if (uiState.isConnected) formatDuration(uiState.elapsedSeconds) else strings.tapToConnect,
                    accent = if (uiState.isConnected) AzadiColors.ConnectedEmerald else AzadiColors.PrimaryBlue,
                    icon = Icons.Rounded.PowerSettingsNew,
                    onClick = onToggleConnection,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("tv_connect_button")
                )
                TvFocusableActionCard(
                    title = "RobinHood 5x",
                    subtitle = strings.smartConnectBtn,
                    accent = AzadiColors.SoftPurple,
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onSmartConnect,
                    modifier = Modifier.weight(1f)
                )
                TvFocusableActionCard(
                    title = "Aether MASQUE H3",
                    subtitle = "SNI: ${uiState.vpnSettings.aether.sni}",
                    accent = AzadiColors.SkyBlue,
                    icon = Icons.Rounded.Bolt,
                    onClick = onConnectAether,
                    modifier = Modifier.weight(1f)
                )
                TvFocusableActionCard(
                    title = strings.diagnosticsTitle,
                    subtitle = uiState.diagnosticsResult.publicIp.ifBlank { "IP / DNS" },
                    accent = AzadiColors.WarningAmber,
                    icon = Icons.Rounded.NetworkCheck,
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.weight(1f)
                )
            }

            // Live Telemetry Strip for TV
            GlassCard(modifier = Modifier.fillMaxWidth(), padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TvMetricItem(strings.downloadSpeed, formatSpeed(uiState.downloadSpeedBps))
                    TvMetricItem(strings.uploadSpeed, formatSpeed(uiState.uploadSpeedBps))
                    TvMetricItem(strings.trafficUsed, formatBytes(uiState.sessionRxBytes + uiState.sessionTxBytes))
                    TvMetricItem("IP", uiState.diagnosticsResult.publicIp.ifBlank { uiState.diagnosticsResult.localIp })
                }
            }

            // Horizontal D-pad Server Carousel
            Text(
                text = strings.routeServers,
                style = MaterialTheme.typography.titleLarge,
                color = AzadiColors.TextPrimary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.entries.take(24), key = { it.config }) { entry ->
                    TvServerCard(
                        entry = entry,
                        ping = uiState.pingResults[entry.config],
                        selected = uiState.currentConfig == entry.config,
                        onClick = { onSelectAndConnect(entry.config) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvFocusableActionCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (focused) accent.copy(alpha = 0.22f) else AzadiColors.GlassSurfaceStrong,
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) accent else AzadiColors.GlassBorderBlue),
        modifier = modifier
            .height(132.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(30.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AzadiColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvServerCard(
    entry: ConfigCatalog.Entry,
    ping: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) AzadiColors.PastelBlue else AzadiColors.GlassSurfaceStrong,
        border = BorderStroke(
            width = if (focused) 3.dp else 1.dp,
            color = if (focused) AzadiColors.PrimaryBlue else AzadiColors.GlassBorderBlue
        ),
        modifier = Modifier
            .width(240.dp)
            .height(126.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Dns, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(20.dp))
                GlassPill(
                    text = ping ?: ConfigCatalog.detectCountryCode(entry.name, entry.config),
                    background = AzadiColors.PastelEmerald,
                    foreground = AzadiColors.ConnectedEmerald
                )
            }
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AzadiColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvMetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = AzadiColors.TextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AzadiColors.TextSecondary
        )
    }
}
