package ir.co.azadi.clinet.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color

@Composable
fun ApplyAimobixPalette() {
    val base = paletteForPreset(AzadiThemePreset.OCEAN_GLASS)
    SideEffect {
    AzadiColors.applyPalette(
        base.copy(
            isDark = true,
            canvasTop = Color(0xFF090B13),
            canvasMiddle = Color(0xFF0B1C24),
            canvasBottom = Color(0xFF090A11),
            glowPrimary = Color(0x5531A98C),
            glowSecondary = Color(0x443D8B76),
            glowTertiary = Color(0x33C18A2B),
            glassSurface = Color(0xB91C2230),
            glassSurfaceStrong = Color(0xD9232938),
            drawerContainer = Color(0xF5101520),
            glassBorder = Color(0x665F6A7C),
            glassBorderBlue = Color(0x887B704C),
            glassShadow = Color(0x66000000),
            primaryBlue = Color(0xFFFFC34D),
            skyBlue = Color(0xFF55D8B1),
            softIndigo = Color(0xFFB68A42),
            softPurple = Color(0xFF397E70),
            pastelBlue = Color(0xFF34303A),
            pastelPurple = Color(0xFF2C2935),
            pastelCyan = Color(0xFF183B39),
            connectedEmerald = Color(0xFF55D8B1),
            connectedMint = Color(0xFF3FC49D),
            pastelEmerald = Color(0xFF183B39),
            warningAmber = Color(0xFFFFC34D),
            pastelAmber = Color(0xFF40321A),
            dangerRose = Color(0xFFE45D70),
            pastelRose = Color(0xFF43252C),
            textPrimary = Color(0xFFF4F0E7),
            textSecondary = Color(0xFFB8B8C2),
            textMuted = Color(0xFF858A98)
        )
    )
    }
}
