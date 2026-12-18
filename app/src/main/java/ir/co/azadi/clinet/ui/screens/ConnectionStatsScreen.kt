package ir.co.azadi.clinet.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.AzadiUiState
import ir.co.azadi.clinet.ui.TrafficSample
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.components.GlassPill
import ir.co.azadi.clinet.ui.components.detectProtocolLabel
import ir.co.azadi.clinet.ui.components.formatBytes
import ir.co.azadi.clinet.ui.components.formatDuration
import ir.co.azadi.clinet.ui.components.formatSpeed
import ir.co.azadi.clinet.ui.theme.AzadiColors

@Composable
fun ConnectionStatsScreen(
    uiState: AzadiUiState,
    onToggleConnection: () -> Unit,
    onOpenEngineManager: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "وضعیت لحظه‌ای تونل VPN",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                GlassPill(
                    text = if (uiState.isConnected) "متصل" else "قطع",
                    background = if (uiState.isConnected) AzadiColors.PastelEmerald else AzadiColors.PastelRose,
                    foreground = if (uiState.isConnected) AzadiColors.ConnectedEmerald else AzadiColors.DangerRose,
                    icon = Icons.Rounded.Shield
                )
            }
            Spacer(Modifier.height(10.dp))
            StatInfoRow("سرور فعال", uiState.selectedServerName)
            StatInfoRow("نشانی سرور", uiState.selectedServerEndpoint.ifBlank { "—" })
            StatInfoRow("پروتکل", detectProtocolLabel(uiState.currentConfig))
            StatInfoRow("مدت اتصال فعلی", formatDuration(uiState.elapsedSeconds))

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onToggleConnection,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (uiState.isConnected) "قطع اتصال VPN" else "برقراری اتصال VPN")
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "نمودار زنده سرعت شبکه",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "داده‌های واقعی ترافیک هسته VPN (TrafficStats)",
                style = MaterialTheme.typography.bodySmall,
                color = AzadiColors.TextSecondary
            )
            Spacer(Modifier.height(12.dp))

            SpeedWaveformChart(
                samples = uiState.speedHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "دانلود",
                            tint = AzadiColors.PrimaryBlue
                        )
                        Text(
                            text = " دانلود لحظه‌ای",
                            style = MaterialTheme.typography.labelMedium,
                            color = AzadiColors.TextSecondary
                        )
                    }
                    Text(
                        text = formatSpeed(uiState.downloadSpeedBps),
                        style = MaterialTheme.typography.titleLarge,
                        color = AzadiColors.PrimaryBlue
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "آپلود",
                            tint = AzadiColors.SoftPurple
                        )
                        Text(
                            text = " آپلود لحظه‌ای",
                            style = MaterialTheme.typography.labelMedium,
                            color = AzadiColors.TextSecondary
                        )
                    }
                    Text(
                        text = formatSpeed(uiState.uploadSpeedBps),
                        style = MaterialTheme.typography.titleLarge,
                        color = AzadiColors.SoftPurple
                    )
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "گزارش مصرف داده",
                style = MaterialTheme.typography.titleMedium,
                color = AzadiColors.TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            StatInfoRow("دریافت نشست فعلی", formatBytes(uiState.sessionRxBytes))
            StatInfoRow("ارسال نشست فعلی", formatBytes(uiState.sessionTxBytes))
            StatInfoRow("مجموع نشست فعلی", formatBytes(uiState.sessionRxBytes + uiState.sessionTxBytes))
            StatInfoRow("کل ترافیک ثبت‌شده برنامه", formatBytes(uiState.totalUidRxBytes + uiState.totalUidTxBytes))

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenEngineManager,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Build, contentDescription = null)
                Text("  مدیریت هسته‌های Xray، Tor و Aether")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = AzadiColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AzadiColors.TextPrimary
        )
    }
}

@Composable
private fun SpeedWaveformChart(
    samples: List<TrafficSample>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gridLines = 3
        for (i in 0..gridLines) {
            val y = size.height * i / gridLines
            drawLine(
                color = Color(0x222563EB),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (samples.size < 2) return@Canvas

        val maxRate = samples.maxOf { maxOf(it.downloadBytesPerSec, it.uploadBytesPerSec) }
            .coerceAtLeast(1024L).toFloat()

        fun drawSeries(values: List<Long>, strokeColor: Color, fillColor: Color) {
            val linePath = Path()
            val fillPath = Path()
            val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
            values.forEachIndexed { idx, v ->
                val x = idx * stepX
                val y = size.height - ((v.toFloat() / maxRate).coerceIn(0f, 1f) * (size.height - 12f)) - 6f
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillColor, Color.Transparent))
            )
            drawPath(
                path = linePath,
                color = strokeColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        drawSeries(
            samples.map { it.uploadBytesPerSec },
            AzadiColors.SoftPurple,
            AzadiColors.SoftPurple.copy(alpha = 0.14f)
        )
        drawSeries(
            samples.map { it.downloadBytesPerSec },
            AzadiColors.PrimaryBlue,
            AzadiColors.PrimaryBlue.copy(alpha = 0.18f)
        )
    }
}
