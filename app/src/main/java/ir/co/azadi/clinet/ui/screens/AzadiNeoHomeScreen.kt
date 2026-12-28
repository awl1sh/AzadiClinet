package ir.co.azadi.clinet.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import ir.co.azadi.clinet.R
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.components.formatDuration
import ir.co.azadi.clinet.ui.components.formatSpeed
import ir.co.azadi.clinet.update.UpdateUiState

private val NeoBlack = Color(0xFF050507)
private val NeoPanel = Color(0xFFA9BBDD)
private val NeoPanelDeep = Color(0xFF91A9D0)
private val NeoInk = Color(0xFF11141D)
private val NeoMuted = Color(0xFF5C6680)
private val NeoDock = Color(0xFF1B1C22)
private val NeoGreen = Color(0xFF19B58B)
private val NeoAmber = Color(0xFFFFA52B)

@Composable
fun AzadiNeoHomeScreen(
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
    onOpenSettings: () -> Unit,
    onDismissOptionalUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = uiState.isConnected
    val connecting = uiState.isFindingBestServer
    val buttonColor by animateColorAsState(
        targetValue = if (connected) Color(0xFFE7F0FF) else NeoPanel,
        label = "azadi-power-pad"
    )
    val powerScale by animateFloatAsState(
        targetValue = if (connected) 1.04f else 1f,
        label = "azadi-power-scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NeoBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp).clickable(onClick = onOpenSettings),
                color = Color(0xFF17181D),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Settings, contentDescription = "تنظیمات", tint = Color.White, modifier = Modifier.size(25.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                modifier = Modifier.size(48.dp).clickable(onClick = onShareApp),
                color = Color.Transparent,
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Share, contentDescription = "اشتراک‌گذاری", tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("AzadiClinet", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("آزادی وی‌پی‌ان", color = NeoPanel, fontSize = 12.sp)
            }
            Spacer(Modifier.width(10.dp))
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = "لوگوی AzadiClinet",
                modifier = Modifier.size(42.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomStart = 38.dp, bottomEnd = 38.dp))
                .background(NeoPanel)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
            )
            Spacer(Modifier.height(24.dp))
            Text("وضعیت اتصال", color = NeoInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(5.dp))
            Text(
                text = when {
                    connected -> "متصل"
                    connecting -> "در حال اتصال…"
                    else -> "قطع"
                },
                color = NeoInk,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .width(226.dp)
                    .height(366.dp)
                    .clip(RoundedCornerShape(54.dp))
                    .background(NeoBlack)
                    .padding(12.dp),
                contentAlignment = if (connected) Alignment.TopCenter else Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (connected) Arrangement.Top else Arrangement.Bottom
                ) {
                    if (connected) {
                        PowerPad(buttonColor, powerScale, onToggleConnection)
                        Spacer(Modifier.weight(1f))
                        TripleChevron(up = false)
                    } else {
                        TripleChevron(up = true)
                        Spacer(Modifier.weight(1f))
                        PowerPad(buttonColor, powerScale, onToggleConnection)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = when {
                    connected -> "اتصال امن Azadi فعال است"
                    connecting -> "در حال بررسی و اتصال به سرور…"
                    else -> "برای شروع اتصال، کلید را بزنید"
                },
                color = NeoInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = if (connected) "زمان اتصال  •  ${formatDuration(uiState.elapsedSeconds)}" else "اتصال هوشمند، سریع و پایدار",
                color = NeoMuted,
                fontSize = 13.sp
            )

            if (connected) {
                Spacer(Modifier.height(22.dp))
                Text(formatDuration(uiState.elapsedSeconds), color = NeoInk, fontSize = 34.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrafficTile("آپلود", formatSpeed(uiState.uploadSpeedBps), formatBytes(uiState.sessionTxBytes), Icons.Rounded.ArrowUpward, Modifier.weight(1f))
                    TrafficTile("دانلود", formatSpeed(uiState.downloadSpeedBps), formatBytes(uiState.sessionRxBytes), Icons.Rounded.ArrowDownward, Modifier.weight(1f))
                }
            } else {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onSmartConnect,
                    enabled = !connecting,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeoBlack, contentColor = Color.White)
                ) {
                    Icon(Icons.Rounded.Speed, contentDescription = null)
                    Spacer(Modifier.width(9.dp))
                    Text(if (connecting) "در حال یافتن سرور…" else "اتصال هوشمند به سریع‌ترین سرور", fontWeight = FontWeight.SemiBold)
                }
            }

            if (updateState.hasUpdate) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نسخه جدید آماده است", color = NeoInk, modifier = Modifier.weight(1f))
                        Text(
                            "مشاهده",
                            color = Color(0xFF0759B8),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onOpenUpdate).padding(6.dp)
                        )
                    }
                }
                if (!updateState.isMandatoryUpdate) {
                    Text(
                        "بعداً",
                        color = NeoMuted,
                        modifier = Modifier.clickable(onClick = onDismissOptionalUpdate).padding(8.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAction("سرورها", Icons.Rounded.Dns, onOpenServers, Modifier.weight(1f))
                QuickAction("مخزن‌ها", Icons.Rounded.Tune, onOpenOnlineConfigs, Modifier.weight(1f))
                QuickAction("تست شبکه", Icons.Rounded.Speed, onOpenDiagnosticsScan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAction("آمار اتصال", Icons.Rounded.ArrowDownward, onOpenStats, Modifier.weight(1f))
                QuickAction("افزودن کانفیگ", Icons.Rounded.Tune, onOpenAddConfig, Modifier.weight(1f))
                QuickAction("پشتیبانی", Icons.Rounded.Settings, onOpenSupport, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenServers)
                .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 8.dp),
            color = NeoDock,
            shape = RoundedCornerShape(topStart = 42.dp, topEnd = 42.dp, bottomStart = 30.dp, bottomEnd = 30.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = NeoPanel, shape = CircleShape, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "انتخاب سرور", tint = NeoInk, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("سرور انتخاب‌شده", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                    Text(
                        uiState.selectedServerName.ifBlank { "انتخاب سرور" },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (uiState.selectedServerEndpoint.isBlank()) "برای مشاهده فهرست سرورها لمس کنید" else uiState.selectedServerEndpoint,
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(color = Color(0xFF292B33), shape = CircleShape, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Dns, contentDescription = null, tint = NeoPanel, modifier = Modifier.size(25.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerPad(color: Color, scale: Float, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .scale(scale)
            .clickable(onClick = onClick),
        color = color,
        shape = RoundedCornerShape(42.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "اتصال یا قطع VPN", tint = NeoInk, modifier = Modifier.size(54.dp))
            Spacer(Modifier.height(12.dp))
            Box(Modifier.width(34.dp).height(5.dp).clip(CircleShape).background(NeoGreen))
        }
    }
}

@Composable
private fun TripleChevron(up: Boolean) {
    Column(
        modifier = Modifier.height(76.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        repeat(3) { index ->
            Icon(
                imageVector = if (up) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 1f - (index * 0.28f)),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun TrafficTile(title: String, speed: String, total: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = Color.White.copy(alpha = 0.44f), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = NeoInk, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(title, color = NeoMuted, fontSize = 12.sp)
            Text(speed, color = NeoInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(total, color = NeoMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun QuickAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(76.dp).clickable(onClick = onClick),
        color = Color.White.copy(alpha = 0.48f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = title, tint = NeoInk, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(5.dp))
            Text(title, color = NeoInk, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}
