package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import ir.co.azadi.clinet.R
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.components.formatDuration
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.update.UpdateUiState

@Composable
fun AimoHomeScreen(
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
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                SocialOrb(Icons.Rounded.Code, Color(0xFF8C91A6)) { onOpenSupport() }
                SocialOrb(Icons.Rounded.Send, Color(0xFF36A9E8)) { onOpenSupport() }
                SocialOrb(Icons.Rounded.PlayArrow, Color(0xFFE94B64)) { onOpenUpdate() }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("AzadiClinet", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color(0xFFFFD36A))
                Text("SECURE • PRIVATE • FAST", style = MaterialTheme.typography.labelSmall, color = AzadiColors.TextMuted)
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(218.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF1E806B), Color(0xFF102A30), Color(0xFF10131F)))),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(190.dp).clip(CircleShape).background(Color(0x223EC8A0)), contentAlignment = Alignment.Center) {
                    Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = "نشان AzadiClinet", modifier = Modifier.size(158.dp))
                }
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (uiState.isConnected) "اتصال امن برقرار است" else "آماده اتصال امن",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (uiState.isConnected) Color(0xFF55D8B1) else AzadiColors.TextPrimary
            )
            Text(
                uiState.currentConfig.ifBlank { "هیچ سروری انتخاب نشده است" }.take(72),
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (uiState.isConnected) {
                Text("مدت اتصال  \${formatDuration(uiState.elapsedSeconds)}", color = AzadiColors.TextMuted, style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onOpenOnlineConfigs,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzadiColors.TextPrimary)
            ) { Text("تنظیمات متود") }
            OutlinedButton(
                onClick = onOpenServers,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AzadiColors.TextPrimary)
            ) {
                Icon(Icons.Rounded.Dns, null, Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text("کانفیگ‌ها")
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().clickable { onOpenStats() },
            shape = RoundedCornerShape(25.dp),
            color = Color(0xB9232938),
            border = BorderStroke(1.dp, Color(0x665D6A7D))
        ) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF43D6A4)))
                        Spacer(Modifier.width(7.dp)); Text("وضعیت تونل", color = AzadiColors.TextPrimary)
                    }
                    Text(if (uiState.isConnected) "فعال" else "غیرفعال", color = if (uiState.isConnected) Color(0xFF55D8B1) else AzadiColors.TextMuted)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Metric(Icons.Rounded.ArrowDownward, "دریافت", "جزئیات")
                    Metric(Icons.Rounded.ArrowUpward, "ارسال", "جزئیات")
                    Metric(Icons.Rounded.Speed, "تأخیر", "تست سرعت")
                }
                Button(
                    onClick = onOpenStats,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF172E36), contentColor = Color(0xFF65DAB5))
                ) { Icon(Icons.Rounded.NetworkCheck, null); Spacer(Modifier.width(8.dp)); Text("نمایش جزئیات اتصال") }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onToggleConnection,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (uiState.isConnected) Color(0xFF9E3F4C) else Color(0xFFDA9D24), contentColor = Color(0xFF171821))
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, null); Spacer(Modifier.width(8.dp))
                Text(if (uiState.isConnected) strings.disconnectBtn else strings.connectBtn, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onSmartConnect,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(1.dp, Color(0xFFB88A36)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD36A))
            ) { Icon(Icons.Rounded.Speed, null); Spacer(Modifier.width(6.dp)); Text("اتصال هوشمند") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            QuickAction("سرورها", Icons.Rounded.Dns, onOpenServers)
            QuickAction("اسکن شبکه", Icons.Rounded.NetworkCheck, onOpenDiagnosticsScan)
            QuickAction("QR", Icons.Rounded.QrCodeScanner, onOpenQrScanner)
            QuickAction("افزودن", Icons.Rounded.Dns, onOpenAddConfig)
        }
        if (updateState.hasUpdate) {
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onOpenUpdate() },
                shape = RoundedCornerShape(16.dp), color = Color(0x332DAD86),
                border = BorderStroke(1.dp, Color(0x7755D8B1))
            ) { Text("نسخه جدید آماده دریافت است · مشاهده", Modifier.padding(14.dp), color = Color(0xFF78E4C1)) }
        }
    }
}

@Composable
private fun SocialOrb(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Surface(modifier = Modifier.clickable(onClick = onClick), shape = CircleShape, color = Color(0x99353A49), border = BorderStroke(1.dp, Color(0x667F8999))) {
        Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(23.dp)) }
    }
}

@Composable
private fun Metric(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFF65DAB5), modifier = Modifier.size(18.dp))
        Text(title, color = AzadiColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
        Text(value, color = AzadiColors.TextMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun QuickAction(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = Color(0xFFFFC64D), modifier = Modifier.size(22.dp))
        Text(title, color = AzadiColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
    }
}
