package ir.co.azadi.clinet.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import ir.co.azadi.clinet.R
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.co.azadi.clinet.ui.theme.AzadiColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun GlassCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        AzadiColors.CanvasTop,
                        AzadiColors.CanvasMiddle,
                        AzadiColors.CanvasBottom
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AzadiColors.GlowPrimary,
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.16f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AzadiColors.GlowSecondary,
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.34f),
                        radius = size.width * 0.60f
                    ),
                    radius = size.width * 0.60f,
                    center = Offset(size.width * 0.88f, size.height * 0.34f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AzadiColors.GlowTertiary,
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.35f, size.height * 0.88f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.35f, size.height * 0.88f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    containerColor: Color = AzadiColors.GlassSurface,
    borderColor: Color = AzadiColors.GlassBorder,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseMod = modifier
        .shadow(
            elevation = 14.dp,
            shape = shape,
            ambientColor = AzadiColors.GlassShadow,
            spotColor = AzadiColors.GlassShadow
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    containerColor.copy(alpha = 0.96f),
                    containerColor.copy(alpha = 0.82f)
                )
            )
        )
    Surface(
        modifier = if (onClick != null) {
            baseMod.clip(shape).clickable(role = Role.Button, onClick = onClick)
        } else {
            baseMod
        },
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
        )
    }
}

@Composable
fun GlassTopBar(
    title: String,
    subtitle: String? = null,
    onMenuClick: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(AzadiColors.GlassSurfaceStrong, AzadiColors.GlassSurface.copy(alpha = 0.86f))
                )
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = AzadiColors.GlassSurfaceStrong,
            border = BorderStroke(1.dp, AzadiColors.GlassBorder)
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "باز کردن منوی ناوبری",
                    tint = AzadiColors.TextPrimary
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "AzadiClient",
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = AzadiColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = trailing
        )
    }
}

@Composable
fun GlassPill(
    text: String,
    background: Color,
    foreground: Color,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = background,
        border = BorderStroke(0.75.dp, foreground.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FrostedAzConnectSwitch(
    isConnected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = if (isConnected) {
        AzadiColors.ConnectedEmerald.copy(alpha = 0.24f)
    } else {
        AzadiColors.GlassSurfaceStrong.copy(alpha = 0.72f)
    }
    val borderColor = if (isConnected) {
        AzadiColors.ConnectedEmerald.copy(alpha = 0.65f)
    } else {
        AzadiColors.GlassBorderBlue
    }
    val thumbColor = if (isConnected) AzadiColors.ConnectedEmerald else AzadiColors.PrimaryBlue

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Switch, onClick = onToggle),
        shape = RoundedCornerShape(50),
        color = trackColor,
        border = BorderStroke(1.25.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isConnected) {
                Surface(
                    shape = CircleShape,
                    color = thumbColor,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "AZ",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            }
            Text(
                text = if (isConnected) "AZ فعال • برای قطع ضربه بزنید" else "کلید کشویی مات AZ • اتصال",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = AzadiColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isConnected) {
                Surface(
                    shape = CircleShape,
                    color = thumbColor,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "AZ",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun formatSpeed(bytesPerSec: Long): String = "${formatBytes(bytesPerSec)}/s"

fun formatDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "هنوز بررسی نشده"
    return DateFormat.format("yyyy/MM/dd  HH:mm", Date(millis)).toString()
}

fun formatIsoDate(iso: String): String {
    if (iso.isBlank()) return "نامشخص"
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso) ?: return iso.take(10)
        DateFormat.format("yyyy/MM/dd  HH:mm", date).toString()
    } catch (_: Exception) {
        iso.take(10)
    }
}

fun detectProtocolLabel(configText: String): String {
    val trimmed = configText.trim().lowercase(Locale.ROOT)
    return when {
        trimmed.startsWith("chain://") -> "Chain (زنجیر)"
        trimmed.startsWith("vless://") -> "VLESS"
        trimmed.startsWith("vmess://") -> "VMess"
        trimmed.startsWith("trojan://") -> "Trojan"
        trimmed.startsWith("ss://") -> "Shadowsocks"
        trimmed.startsWith("socks://") || trimmed.startsWith("socks5://") -> "SOCKS"
        trimmed == "tor" -> "Tor"
        trimmed == "aether" || trimmed.startsWith("aether://") || trimmed.startsWith("masque://") -> "Aether MASQUE"
        trimmed == "psiphon" -> "Psiphon"
        trimmed.startsWith("{") -> "Xray JSON"
        trimmed.isEmpty() -> "انتخاب‌نشده"
        else -> "پیکربندی"
    }
}
