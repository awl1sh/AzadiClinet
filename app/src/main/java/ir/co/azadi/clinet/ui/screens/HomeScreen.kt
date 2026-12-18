package ir.co.azadi.clinet.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import ir.co.azadi.clinet.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.FrostedAzConnectSwitch
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.detectProtocolLabel
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.components.formatDuration
import ir.co.azadi.clinet.ui.components.formatSpeed
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.update.UpdateUiState

@Composable
fun HomeScreen(
    uiState: AzadiUiState,
    updateState: UpdateUiState,
    onToggleConnection: () -> Unit,
    onSmartConnect: () -> Unit,
    onOpenDiagnosticsScan: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenOnlineConfigs: () -> Unit,
    onOpenFirefoxVpn: () -> Unit,
    onOpenManualConfig: () -> Unit,
    onOpenAetherChain: () -> Unit,
    onOpenAddConfig: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenSupport: () -> Unit,
    onShareApp: () -> Unit,
    onDismissOptionalUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()
    val showBanner = updateState.hasUpdate &&
        (updateState.isMandatoryUpdate || updateState.releaseInfo?.tagName != updateState.dismissedVersionTag)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "AzadiClient logo",
                modifier = Modifier.size(48.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("AzadiVPN", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = AzadiColors.TextPrimary)
                Text("AzadiClient · Secure Connection", style = MaterialTheme.typography.bodySmall, color = AzadiColors.TextSecondary)
            }
        }

        AnimatedVisibility(
            visible = showBanner,
            enter = fadeIn() + slideInVertically { -it / 3 }
        ) {
            UpdateNotificationBanner(
                updateState = updateState,
                onOpenUpdate = onOpenUpdate,
                onDismiss = onDismissOptionalUpdate
            )
        }

        // Main Connection Orb Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = AzadiColors.GlassSurfaceStrong,
            padding = 20.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassPill(
                        text = if (uiState.isConnected) strings.connectedBadge else strings.readyBadge,
                        background = if (uiState.isConnected) AzadiColors.PastelEmerald else AzadiColors.PastelBlue,
                        foreground = if (uiState.isConnected) AzadiColors.ConnectedEmerald else AzadiColors.PrimaryBlue,
                        icon = Icons.Rounded.Shield
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "مدت اتصال",
                            tint = AzadiColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formatDuration(uiState.elapsedSeconds),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AzadiColors.TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                ConnectOrbButton(
                    isConnected = uiState.isConnected,
                    connectLabel = strings.connectBtn,
                    disconnectLabel = strings.disconnectBtn,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleConnection()
                    }
                )

                Spacer(Modifier.height(14.dp))

                FrostedAzConnectSwitch(
                    isConnected = uiState.isConnected,
                    onToggle = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleConnection()
                    },
                    modifier = Modifier.testTag("frosted_az_switch")
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (uiState.isConnected) strings.tapToDisconnect else strings.tapToConnect,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AzadiColors.TextSecondary
                )

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onSmartConnect,
                    enabled = !uiState.isFindingBestServer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_connect_button")
                ) {
                    if (uiState.isFindingBestServer) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(strings.smartConnecting)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = AzadiColors.PrimaryBlue
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.smartConnectBtn)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Separate Live IP, DNS & Device Specs Scan Button on Connection Screen
                Button(
                    onClick = onOpenDiagnosticsScan,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AzadiColors.PastelCyan,
                        contentColor = AzadiColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, AzadiColors.SkyBlue.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_scan_diagnostics_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = AzadiColors.SkyBlue
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.scanIpDnsBtn,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Real Speed & Volume Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryMiniTile(
                        title = strings.downloadSpeed,
                        value = formatSpeed(uiState.downloadSpeedBps),
                        icon = Icons.Rounded.ArrowDownward,
                        accent = AzadiColors.PrimaryBlue,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniTile(
                        title = strings.uploadSpeed,
                        value = formatSpeed(uiState.uploadSpeedBps),
                        icon = Icons.Rounded.ArrowUpward,
                        accent = AzadiColors.SoftPurple,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryMiniTile(
                        title = strings.trafficUsed,
                        value = formatBytes(uiState.sessionRxBytes + uiState.sessionTxBytes),
                        icon = Icons.Rounded.DataUsage,
                        accent = AzadiColors.ConnectedEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Selected Server Glass Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenServers
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AzadiColors.PastelBlue,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = strings.selectedServer,
                            tint = AzadiColors.PrimaryBlue
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.selectedServer,
                            style = MaterialTheme.typography.labelMedium,
                            color = AzadiColors.TextSecondary
                        )
                        GlassPill(
                            text = detectProtocolLabel(uiState.currentConfig),
                            background = AzadiColors.PastelPurple,
                            foreground = AzadiColors.SoftPurple
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = uiState.selectedServerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.selectedServerEndpoint.isNotBlank()) {
                        Text(
                            text = uiState.selectedServerEndpoint,
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onOpenServers,
                    modifier = Modifier.testTag("select_server_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = strings.selectServerBtn,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Quick Access Grid
        Text(
            text = strings.quickAccess,
            style = MaterialTheme.typography.titleMedium,
            color = AzadiColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                title = strings.routeOnlineConfigs,
                subtitle = if (uiState.onlineState.items.isNotEmpty()) {
                    "${uiState.onlineState.items.size} کانفیگ تاییدشده"
                } else {
                    "مخزن مرکزی تلگرام"
                },
                icon = Icons.Rounded.CloudDownload,
                iconBg = AzadiColors.PastelBlue,
                iconTint = AzadiColors.PrimaryBlue,
                onClick = onOpenOnlineConfigs,
                modifier = Modifier.weight(1f)
            )
            QuickAccessCard(
                title = strings.routeFirefoxVpn,
                subtitle = if (uiState.firefoxState.proxyStats.running) {
                    "پروکسی فعال :${uiState.firefoxState.proxyStats.listenPort}"
                } else {
                    "موزیلا · TLS فرگمنت · DoH"
                },
                icon = Icons.Rounded.VpnLock,
                iconBg = AzadiColors.PastelAmber,
                iconTint = AzadiColors.WarningAmber,
                onClick = onOpenFirefoxVpn,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                title = strings.routeAddConfig,
                subtitle = "VLESS · VMess · ساخت دستی",
                icon = Icons.Rounded.AddCircleOutline,
                iconBg = AzadiColors.PastelCyan,
                iconTint = AzadiColors.SkyBlue,
                onClick = onOpenAddConfig,
                modifier = Modifier.weight(1f)
            )
            QuickAccessCard(
                title = strings.routeStats,
                subtitle = "سرعت لحظه‌ای و ترافیک",
                icon = Icons.Rounded.Tune,
                iconBg = AzadiColors.PastelPurple,
                iconTint = AzadiColors.SoftPurple,
                onClick = onOpenStats,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                title = strings.routeUpdate,
                subtitle = if (updateState.hasUpdate) "نسخه جدید موجود است" else "نسخه ${updateState.installedVersionName}",
                icon = Icons.Rounded.SystemUpdate,
                iconBg = if (updateState.hasUpdate) AzadiColors.PastelAmber else AzadiColors.PastelCyan,
                iconTint = if (updateState.hasUpdate) AzadiColors.WarningAmber else AzadiColors.SkyBlue,
                onClick = onOpenUpdate,
                modifier = Modifier.weight(1f)
            )
            QuickAccessCard(
                title = strings.drawerShareApp,
                subtitle = "hajirobot.ir/azadiclinet",
                icon = Icons.Rounded.Share,
                iconBg = AzadiColors.PastelEmerald,
                iconTint = AzadiColors.ConnectedEmerald,
                onClick = onShareApp,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                title = strings.routeManualConfig,
                subtitle = "VLESS · VMess · Trojan · SS",
                icon = Icons.Rounded.Tune,
                iconBg = AzadiColors.PastelPurple,
                iconTint = AzadiColors.SoftPurple,
                onClick = onOpenManualConfig,
                modifier = Modifier.weight(1f)
            )
            QuickAccessCard(
                title = strings.routeAetherChain,
                subtitle = "MASQUE H3 · Windscribe/Proton",
                icon = Icons.Rounded.AutoAwesome,
                iconBg = AzadiColors.PastelBlue,
                iconTint = AzadiColors.PrimaryBlue,
                onClick = onOpenAetherChain,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickAccessCard(
                title = "اسکن کد QR",
                subtitle = "دوربین · لینک اشتراک / سرور",
                icon = Icons.Rounded.QrCodeScanner,
                iconBg = AzadiColors.PastelCyan,
                iconTint = AzadiColors.SkyBlue,
                onClick = onOpenQrScanner,
                modifier = Modifier.weight(1f)
            )
            QuickAccessCard(
                title = strings.drawerSupport,
                subtitle = "ارسال تیکت و راهنمایی آنلاین",
                icon = Icons.Rounded.SupportAgent,
                iconBg = AzadiColors.PastelBlue,
                iconTint = AzadiColors.PrimaryBlue,
                onClick = onOpenSupport,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ConnectOrbButton(
    isConnected: Boolean,
    connectLabel: String,
    disconnectLabel: String,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "vpn_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isConnected) 1.15f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (isConnected) 1.03f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 350f),
        label = "btn_scale"
    )
    val primaryColor by animateColorAsState(
        targetValue = if (isConnected) AzadiColors.ConnectedEmerald else AzadiColors.PrimaryBlue,
        animationSpec = tween(350),
        label = "orb_primary"
    )
    val secondaryColor by animateColorAsState(
        targetValue = if (isConnected) AzadiColors.SkyBlue else AzadiColors.SoftPurple,
        animationSpec = tween(350),
        label = "orb_secondary"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(192.dp)
    ) {
        Box(
            modifier = Modifier
                .size(182.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f),
                            secondaryColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        Surface(
            modifier = Modifier
                .size(144.dp)
                .scale(buttonScale)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = primaryColor.copy(alpha = 0.35f),
                    spotColor = primaryColor.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag("connect_toggle_button"),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primaryColor, secondaryColor)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (isConnected) disconnectLabel else connectLabel,
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isConnected) disconnectLabel else connectLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = AzadiColors.GlassSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, AzadiColors.GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = AzadiColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = AzadiColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        padding = 14.dp
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = title, tint = iconTint)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AzadiColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = AzadiColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpdateNotificationBanner(
    updateState: UpdateUiState,
    onOpenUpdate: () -> Unit,
    onDismiss: () -> Unit
) {
    val isMandatory = updateState.isMandatoryUpdate
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isMandatory) AzadiColors.PastelRose.copy(alpha = 0.85f) else AzadiColors.PastelBlue.copy(alpha = 0.85f),
        borderColor = if (isMandatory) AzadiColors.DangerRose.copy(alpha = 0.35f) else AzadiColors.PrimaryBlue.copy(alpha = 0.30f),
        padding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NewReleases,
                contentDescription = "به‌روزرسانی جدید",
                tint = if (isMandatory) AzadiColors.DangerRose else AzadiColors.PrimaryBlue,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isMandatory) "به‌روزرسانی اجباری موجود است" else "نسخه جدید AzadiClinet منتشر شد",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                Text(
                    text = updateState.releaseInfo?.let { "نسخه ${it.versionName} آماده دریافت است" }
                        ?: updateState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            if (!isMandatory) {
                TextButton(onClick = onDismiss) {
                    Text("یادآوری بعدی")
                }
            }
            Button(
                onClick = onOpenUpdate,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isMandatory) AzadiColors.DangerRose else AzadiColors.PrimaryBlue
                )
            ) {
                Text("مشاهده و به‌روزرسانی")
            }
        }
    }
}
