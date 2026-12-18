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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.diagnostics.DeviceAndNetworkScanResult
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.formatTimestamp
import ir.co.azadi.clinet.ui.i18n.LocalAppStrings
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun NetworkDiagnosticsScreen(
    scanResult: DeviceAndNetworkScanResult,
    isScanning: Boolean,
    onRunLiveScan: () -> Unit,
    onCopyDeviceId: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.diagnosticsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = AzadiColors.TextPrimary
                        )
                        Text(
                            text = if (scanResult.scannedAtMillis > 0L) {
                                "آخرین اسکن: ${formatTimestamp(scanResult.scannedAtMillis)}"
                            } else {
                                "برای دریافت IP واقعی عمومی و تست DNS اسکن را بزنید"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AzadiColors.TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onRunLiveScan,
                        enabled = !isScanning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("run_diagnostics_scan_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("اسکن الان")
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPill(
                        text = if (scanResult.vpnActive) "تونل VPN فعال" else "اتصال مستقیم (بدون VPN)",
                        background = if (scanResult.vpnActive) AzadiColors.PastelEmerald else AzadiColors.PastelAmber,
                        foreground = if (scanResult.vpnActive) AzadiColors.ConnectedEmerald else AzadiColors.WarningAmber,
                        icon = Icons.Rounded.Security
                    )
                    GlassPill(
                        text = scanResult.connectionType.ifBlank { "در حال بررسی" },
                        background = AzadiColors.PastelBlue,
                        foreground = AzadiColors.PrimaryBlue,
                        icon = Icons.Rounded.NetworkCheck
                    )
                }
            }
        }

        // Real Public IP & ISP Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Rounded.Public, "IP واقعی عمومی و شبکه خروجی")
                Spacer(Modifier.height(8.dp))
                DiagRow("IP عمومی (خروجی)", scanResult.publicIp.ifBlank { "هنوز اسکن نشده" })
                DiagRow(
                    "موقعیت IP",
                    listOf(scanResult.countryCode, scanResult.countryName, scanResult.cityName)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { "نامشخص" }
                )
                DiagRow("اپراتور / ISP", scanResult.ispName.ifBlank { "نامشخص" })
                DiagRow("IP محلی رابط شبکه", scanResult.localIp.ifBlank { "نامشخص" })
                if (!scanResult.scanError.isNullOrBlank() && scanResult.publicIp.isBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "خطای اسکن: ${scanResult.scanError}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AzadiColors.DangerRose
                    )
                }
            }
        }

        // Real Active DNS & Encrypted DoH Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Rounded.Dns, "DNS واقعی سیستم و تست DoH")
                Spacer(Modifier.height(8.dp))
                DiagRow(
                    "DNSهای فعال سیستم",
                    if (scanResult.systemDnsServers.isEmpty()) "یافت نشد"
                    else scanResult.systemDnsServers.joinToString(" , ")
                )
                DiagRow(
                    "وضعیت DoH",
                    when {
                        scanResult.scannedAtMillis == 0L -> "اسکن نشده"
                        scanResult.dohReachable -> "پاسخگو · ${scanResult.dohLatencyMs} ms"
                        else -> "غیرقابل دسترس"
                    }
                )
                if (scanResult.dohProviderUsed.isNotBlank()) {
                    DiagRow("سرور DoH آزمایش‌شده", scanResult.dohProviderUsed)
                }
            }
        }

        // Real Device Hardware & App-Scoped Device ID Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Rounded.PhoneAndroid, "مشخصات واقعی دستگاه و شناسه")
                Spacer(Modifier.height(8.dp))
                DiagRow("مدل دستگاه", scanResult.deviceModel.ifBlank { "نامشخص" })
                DiagRow("نسخه اندروید", "Android ${scanResult.androidVersion} (API ${scanResult.sdkInt})")
                DiagRow("معماری پردازنده (ABI)", scanResult.supportedAbis.ifBlank { "نامشخص" })
                if (scanResult.linkDownstreamKbps > 0) {
                    DiagRow(
                        "ظرفیت لینک شبکه",
                        "↓ ${scanResult.linkDownstreamKbps / 1000} Mbps · ↑ ${scanResult.linkUpstreamKbps / 1000} Mbps"
                    )
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AzadiColors.PastelBlue.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, AzadiColors.GlassBorderBlue)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = AzadiColors.PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.deviceIdLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = AzadiColors.TextSecondary
                            )
                            Text(
                                text = scanResult.appDeviceId,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = AzadiColors.TextPrimary
                            )
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(scanResult.appDeviceId))
                            onCopyDeviceId(scanResult.appDeviceId)
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "کپی شناسه دستگاه",
                                tint = AzadiColors.PrimaryBlue
                            )
                        }
                    }
                }
            }
        }

        // Transparency Explanation Card ("چرا این مشخصات نمایش داده می‌شوند؟")
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = AzadiColors.PastelCyan.copy(alpha = 0.62f),
                borderColor = AzadiColors.SkyBlue.copy(alpha = 0.35f)
            ) {
                SectionHeader(Icons.AutoMirrored.Rounded.HelpOutline, strings.whyShownTitle)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.whyShownBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AzadiColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = AzadiColors.PrimaryBlue, modifier = Modifier.size(20.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = AzadiColors.TextPrimary)
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = AzadiColors.TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AzadiColors.TextPrimary
        )
    }
}
