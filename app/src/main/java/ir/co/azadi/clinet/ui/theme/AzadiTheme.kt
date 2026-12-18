package ir.co.azadi.clinet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.co.azadi.clinet.R

object AzadiColors {
    val CanvasTop = Color(0xFFF3F7FF)
    val CanvasMiddle = Color(0xFFEDF1FF)
    val CanvasBottom = Color(0xFFF7F5FF)

    val GlassSurface = Color(0xBFFFFFFF)
    val GlassSurfaceStrong = Color(0xE0FFFFFF)
    val GlassBorder = Color(0xE6FFFFFF)
    val GlassBorderBlue = Color(0x383B82F6)
    val GlassShadow = Color(0x142563EB)

    val PrimaryBlue = Color(0xFF2563EB)
    val SkyBlue = Color(0xFF0EA5E9)
    val SoftIndigo = Color(0xFF4F46E5)
    val SoftPurple = Color(0xFF7C3AED)
    val PastelBlue = Color(0xFFDBEAFE)
    val PastelPurple = Color(0xFFEDE9FE)
    val PastelCyan = Color(0xFFE0F2FE)

    val ConnectedEmerald = Color(0xFF059669)
    val ConnectedMint = Color(0xFF10B981)
    val PastelEmerald = Color(0xFFD1FAE5)

    val WarningAmber = Color(0xFFD97706)
    val PastelAmber = Color(0xFFFEF3C7)
    val DangerRose = Color(0xFFE11D48)
    val PastelRose = Color(0xFFFFE4E6)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val TextMuted = Color(0xFF64748B)
}

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold)
)

private val AzadiLightColorScheme = lightColorScheme(
    primary = AzadiColors.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = AzadiColors.PastelBlue,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = AzadiColors.SoftPurple,
    onSecondary = Color.White,
    secondaryContainer = AzadiColors.PastelPurple,
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = AzadiColors.SkyBlue,
    onTertiary = Color.White,
    tertiaryContainer = AzadiColors.PastelCyan,
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = AzadiColors.CanvasTop,
    onBackground = AzadiColors.TextPrimary,
    surface = Color.White,
    onSurface = AzadiColors.TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = AzadiColors.TextSecondary,
    outline = Color(0xFFDCE4F4),
    outlineVariant = Color(0xFFE8EEFA),
    error = AzadiColors.DangerRose,
    onError = Color.White,
    errorContainer = AzadiColors.PastelRose,
    onErrorContainer = Color(0xFF881337)
)

val AzadiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

val AzadiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AzadiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AzadiLightColorScheme,
        typography = AzadiTypography,
        shapes = AzadiShapes,
        content = content
    )
}
