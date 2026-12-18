package ir.co.azadi.clinet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.co.azadi.clinet.R

enum class AzadiThemePreset(val id: String) {
    OCEAN_GLASS("ocean_glass"),
    PURPLE_AURORA("purple_aurora"),
    EMERALD_MINT("emerald_mint"),
    WARM_SUNSET("warm_sunset"),
    MIDNIGHT_DARK("midnight_dark");

    companion object {
        fun fromId(id: String?): AzadiThemePreset =
            entries.firstOrNull { it.id == id } ?: OCEAN_GLASS
    }
}

@Immutable
data class AzadiPalette(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasMiddle: Color,
    val canvasBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowTertiary: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val drawerContainer: Color,
    val glassBorder: Color,
    val glassBorderBlue: Color,
    val glassShadow: Color,
    val primaryBlue: Color,
    val skyBlue: Color,
    val softIndigo: Color,
    val softPurple: Color,
    val pastelBlue: Color,
    val pastelPurple: Color,
    val pastelCyan: Color,
    val connectedEmerald: Color,
    val connectedMint: Color,
    val pastelEmerald: Color,
    val warningAmber: Color,
    val pastelAmber: Color,
    val dangerRose: Color,
    val pastelRose: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

private val OceanPalette = AzadiPalette(
    isDark = false,
    canvasTop = Color(0xFFF0F7FF),
    canvasMiddle = Color(0xFFE7F2FF),
    canvasBottom = Color(0xFFF7FBFF),
    glowPrimary = Color(0x5038BDF8),
    glowSecondary = Color(0x368B5CF6),
    glowTertiary = Color(0x302563EB),
    glassSurface = Color(0xDFFFFFFF),
    glassSurfaceStrong = Color(0xF2FFFFFF),
    drawerContainer = Color(0xF5F5FAFF),
    glassBorder = Color(0xE6FFFFFF),
    glassBorderBlue = Color(0x663B82F6),
    glassShadow = Color(0x1C2563EB),
    primaryBlue = Color(0xFF1769D2),
    skyBlue = Color(0xFF089ACB),
    softIndigo = Color(0xFF4F63D9),
    softPurple = Color(0xFF7555C9),
    pastelBlue = Color(0xFFDCEBFF),
    pastelPurple = Color(0xFFEAE4FF),
    pastelCyan = Color(0xFFDDF6FF),
    connectedEmerald = Color(0xFF059669),
    connectedMint = Color(0xFF10B981),
    pastelEmerald = Color(0xFFD1FAE5),
    warningAmber = Color(0xFFD97706),
    pastelAmber = Color(0xFFFEF3C7),
    dangerRose = Color(0xFFE11D48),
    pastelRose = Color(0xFFFFE4E6),
    textPrimary = Color(0xFF10264A),
    textSecondary = Color(0xFF456184),
    textMuted = Color(0xFF6D86A5)
)

private val PurpleAuroraPalette = OceanPalette.copy(
    canvasTop = Color(0xFFF8F4FF),
    canvasMiddle = Color(0xFFF1EBFF),
    canvasBottom = Color(0xFFFAF5FF),
    glowPrimary = Color(0x42A855F7),
    glowSecondary = Color(0x38EC4899),
    glowTertiary = Color(0x2B6366F1),
    glassBorderBlue = Color(0x3D8B5CF6),
    glassShadow = Color(0x167C3AED),
    primaryBlue = Color(0xFF7C3AED),
    skyBlue = Color(0xFFEC4899),
    softIndigo = Color(0xFF6366F1),
    softPurple = Color(0xFF9333EA),
    pastelBlue = Color(0xFFF3E8FF),
    pastelPurple = Color(0xFFFCE7F3),
    pastelCyan = Color(0xFFE0E7FF)
)

private val EmeraldMintPalette = OceanPalette.copy(
    canvasTop = Color(0xFFF0FDF9),
    canvasMiddle = Color(0xFFECFDF5),
    canvasBottom = Color(0xFFF0F9FF),
    glowPrimary = Color(0x4210B981),
    glowSecondary = Color(0x3406B6D4),
    glowTertiary = Color(0x280D9488),
    glassBorderBlue = Color(0x3D10B981),
    glassShadow = Color(0x16059669),
    primaryBlue = Color(0xFF0D9488),
    skyBlue = Color(0xFF06B6D4),
    softIndigo = Color(0xFF059669),
    softPurple = Color(0xFF0284C7),
    pastelBlue = Color(0xFFCCFBF1),
    pastelPurple = Color(0xFFD1FAE5),
    pastelCyan = Color(0xFFCFFAFE)
)

private val WarmSunsetPalette = OceanPalette.copy(
    canvasTop = Color(0xFFFFF8F3),
    canvasMiddle = Color(0xFFFFF1E6),
    canvasBottom = Color(0xFFFFF5F7),
    glowPrimary = Color(0x42F97316),
    glowSecondary = Color(0x36F43F5E),
    glowTertiary = Color(0x28EAB308),
    glassBorderBlue = Color(0x3DF97316),
    glassShadow = Color(0x16EA580C),
    primaryBlue = Color(0xFFEA580C),
    skyBlue = Color(0xFFF59E0B),
    softIndigo = Color(0xFFE11D48),
    softPurple = Color(0xFFDB2777),
    pastelBlue = Color(0xFFFFEDD5),
    pastelPurple = Color(0xFFFFE4E6),
    pastelCyan = Color(0xFFFEF3C7)
)

private val MidnightDarkPalette = OceanPalette.copy(
    isDark = true,
    canvasTop = Color(0xFF090E1A),
    canvasMiddle = Color(0xFF0F172A),
    canvasBottom = Color(0xFF131129),
    glowPrimary = Color(0x4438BDF8),
    glowSecondary = Color(0x3A8B5CF6),
    glowTertiary = Color(0x3210B981),
    glassSurface = Color(0xB8182238),
    glassSurfaceStrong = Color(0xE01E293B),
    drawerContainer = Color(0xF50F172A),
    glassBorder = Color(0x3894A3B8),
    glassBorderBlue = Color(0x5238BDF8),
    glassShadow = Color(0x45000000),
    primaryBlue = Color(0xFF38BDF8),
    skyBlue = Color(0xFF22D3EE),
    softIndigo = Color(0xFF818CF8),
    softPurple = Color(0xFFA78BFA),
    pastelBlue = Color(0xFF1E3A5F),
    pastelPurple = Color(0xFF312E81),
    pastelCyan = Color(0xFF164E63),
    connectedEmerald = Color(0xFF34D399),
    connectedMint = Color(0xFF10B981),
    pastelEmerald = Color(0xFF064E3B),
    warningAmber = Color(0xFFFBBF24),
    pastelAmber = Color(0xFF78350F),
    dangerRose = Color(0xFFFB7185),
    pastelRose = Color(0xFF881337),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8)
)

fun paletteForPreset(preset: AzadiThemePreset): AzadiPalette = when (preset) {
    AzadiThemePreset.OCEAN_GLASS -> OceanPalette
    AzadiThemePreset.PURPLE_AURORA -> PurpleAuroraPalette
    AzadiThemePreset.EMERALD_MINT -> EmeraldMintPalette
    AzadiThemePreset.WARM_SUNSET -> WarmSunsetPalette
    AzadiThemePreset.MIDNIGHT_DARK -> MidnightDarkPalette
}

val LocalAzadiPalette = staticCompositionLocalOf { OceanPalette }

object AzadiColors {
    var CanvasTop by mutableStateOf(OceanPalette.canvasTop)
    var CanvasMiddle by mutableStateOf(OceanPalette.canvasMiddle)
    var CanvasBottom by mutableStateOf(OceanPalette.canvasBottom)
    var GlowPrimary by mutableStateOf(OceanPalette.glowPrimary)
    var GlowSecondary by mutableStateOf(OceanPalette.glowSecondary)
    var GlowTertiary by mutableStateOf(OceanPalette.glowTertiary)

    var GlassSurface by mutableStateOf(OceanPalette.glassSurface)
    var GlassSurfaceStrong by mutableStateOf(OceanPalette.glassSurfaceStrong)
    var DrawerContainer by mutableStateOf(OceanPalette.drawerContainer)
    var GlassBorder by mutableStateOf(OceanPalette.glassBorder)
    var GlassBorderBlue by mutableStateOf(OceanPalette.glassBorderBlue)
    var GlassShadow by mutableStateOf(OceanPalette.glassShadow)

    var PrimaryBlue by mutableStateOf(OceanPalette.primaryBlue)
    var SkyBlue by mutableStateOf(OceanPalette.skyBlue)
    var SoftIndigo by mutableStateOf(OceanPalette.softIndigo)
    var SoftPurple by mutableStateOf(OceanPalette.softPurple)
    var PastelBlue by mutableStateOf(OceanPalette.pastelBlue)
    var PastelPurple by mutableStateOf(OceanPalette.pastelPurple)
    var PastelCyan by mutableStateOf(OceanPalette.pastelCyan)

    var ConnectedEmerald by mutableStateOf(OceanPalette.connectedEmerald)
    var ConnectedMint by mutableStateOf(OceanPalette.connectedMint)
    var PastelEmerald by mutableStateOf(OceanPalette.pastelEmerald)

    var WarningAmber by mutableStateOf(OceanPalette.warningAmber)
    var PastelAmber by mutableStateOf(OceanPalette.pastelAmber)
    var DangerRose by mutableStateOf(OceanPalette.dangerRose)
    var PastelRose by mutableStateOf(OceanPalette.pastelRose)

    var TextPrimary by mutableStateOf(OceanPalette.textPrimary)
    var TextSecondary by mutableStateOf(OceanPalette.textSecondary)
    var TextMuted by mutableStateOf(OceanPalette.textMuted)

    fun applyPalette(p: AzadiPalette) {
        CanvasTop = p.canvasTop
        CanvasMiddle = p.canvasMiddle
        CanvasBottom = p.canvasBottom
        GlowPrimary = p.glowPrimary
        GlowSecondary = p.glowSecondary
        GlowTertiary = p.glowTertiary
        GlassSurface = p.glassSurface
        GlassSurfaceStrong = p.glassSurfaceStrong
        DrawerContainer = p.drawerContainer
        GlassBorder = p.glassBorder
        GlassBorderBlue = p.glassBorderBlue
        GlassShadow = p.glassShadow
        PrimaryBlue = p.primaryBlue
        SkyBlue = p.skyBlue
        SoftIndigo = p.softIndigo
        SoftPurple = p.softPurple
        PastelBlue = p.pastelBlue
        PastelPurple = p.pastelPurple
        PastelCyan = p.pastelCyan
        ConnectedEmerald = p.connectedEmerald
        ConnectedMint = p.connectedMint
        PastelEmerald = p.pastelEmerald
        WarningAmber = p.warningAmber
        PastelAmber = p.pastelAmber
        DangerRose = p.dangerRose
        PastelRose = p.pastelRose
        TextPrimary = p.textPrimary
        TextSecondary = p.textSecondary
        TextMuted = p.textMuted
    }
}

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold)
)

fun typographyForPreset(fontPreset: String): Typography {
    val family = when (fontPreset.trim().lowercase()) {
        "google_sans", "inter" -> FontFamily.SansSerif
        else -> VazirmatnFontFamily
    }
    return Typography(
        displaySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
        headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
        titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 26.sp),
        titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
        labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp)
    )
}

val AzadiTypography = typographyForPreset("vazirmatn")

val AzadiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AzadiTheme(
    preset: AzadiThemePreset = AzadiThemePreset.OCEAN_GLASS,
    fontPreset: String = "vazirmatn",
    content: @Composable () -> Unit
) {
    val palette = paletteForPreset(preset)
    AzadiColors.applyPalette(palette)

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primaryBlue,
            onPrimary = Color(0xFF082F49),
            primaryContainer = palette.pastelBlue,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.softPurple,
            onSecondary = Color(0xFF1E1B4B),
            secondaryContainer = palette.pastelPurple,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.skyBlue,
            background = palette.canvasTop,
            onBackground = palette.textPrimary,
            surface = Color(0xFF131C31),
            onSurface = palette.textPrimary,
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorderBlue,
            error = palette.dangerRose
        )
    } else {
        lightColorScheme(
            primary = palette.primaryBlue,
            onPrimary = Color.White,
            primaryContainer = palette.pastelBlue,
            onPrimaryContainer = Color(0xFF1E3A8A),
            secondary = palette.softPurple,
            onSecondary = Color.White,
            secondaryContainer = palette.pastelPurple,
            onSecondaryContainer = Color(0xFF4C1D95),
            tertiary = palette.skyBlue,
            onTertiary = Color.White,
            tertiaryContainer = palette.pastelCyan,
            onTertiaryContainer = Color(0xFF0C4A6E),
            background = palette.canvasTop,
            onBackground = palette.textPrimary,
            surface = Color.White,
            onSurface = palette.textPrimary,
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = palette.textSecondary,
            outline = Color(0xFFDCE4F4),
            outlineVariant = Color(0xFFE8EEFA),
            error = palette.dangerRose,
            onError = Color.White,
            errorContainer = palette.pastelRose,
            onErrorContainer = Color(0xFF881337)
        )
    }

    CompositionLocalProvider(LocalAzadiPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyForPreset(fontPreset),
            shapes = AzadiShapes,
            content = content
        )
    }
}
