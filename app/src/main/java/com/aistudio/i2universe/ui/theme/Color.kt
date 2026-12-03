package com.aistudio.i2universe.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.aistudio.i2universe.domain.ThemePreset

val BurgundyPrimary = Color(0xFF7A1C3D)
val BurgundyLight = Color(0xFF9E2B54)
val DustyRose = Color(0xFFE06C93)
val WarmGold = Color(0xFFA67C52)
val SoftCream = Color(0xFFFCF8F7)
val WarmCard = Color(0xFFFFFFFF)
val SoftBlush = Color(0xFFFDF5F7)
val MutedInk = Color(0xFF6E5D68)
val DeepInk = Color(0xFF231820)
val PlumNight = Color(0xFF120D14)
val PlumSurface = Color(0xFF1C1420)
val PlumOutline = Color(0xFF38293E)
val CreamOutline = Color(0xFFEAE0E5)

fun colorSchemeFor(preset: ThemePreset, darkTheme: Boolean): ColorScheme {
    val isDark = darkTheme || preset == ThemePreset.MIDNIGHT
    if (isDark) {
        return when (preset) {
            ThemePreset.OCEAN_BLUE -> darkColorScheme(
                primary = Color(0xFF7EC8E3),
                onPrimary = Color(0xFF0A222E),
                primaryContainer = Color(0xFF15384A),
                onPrimaryContainer = Color(0xFFD6F2FF),
                secondary = Color(0xFF9EE0C8),
                background = Color(0xFF0C151C),
                surface = Color(0xFF13202A),
                surfaceVariant = Color(0xFF1B2D3B),
                onBackground = Color(0xFFF0F6FA),
                onSurface = Color(0xFFF0F6FA),
                onSurfaceVariant = Color(0xFF9DB5C4),
                outline = Color(0xFF2B4152),
            )
            ThemePreset.FOREST_GREEN -> darkColorScheme(
                primary = Color(0xFF8BD4A8),
                onPrimary = Color(0xFF0C2617),
                primaryContainer = Color(0xFF17402A),
                onPrimaryContainer = Color(0xFFD8F7E3),
                secondary = Color(0xFFE0BA8B),
                background = Color(0xFF0E1712),
                surface = Color(0xFF15221B),
                surfaceVariant = Color(0xFF1E3026),
                onBackground = Color(0xFFF1F6F3),
                onSurface = Color(0xFFF1F6F3),
                onSurfaceVariant = Color(0xFFA3BFB0),
                outline = Color(0xFF2B4536),
            )
            else -> darkColorScheme(
                primary = DustyRose,
                onPrimary = Color(0xFF1A0D13),
                primaryContainer = Color(0xFF3B1A2D),
                onPrimaryContainer = Color(0xFFFFD9E4),
                secondary = Color(0xFFE6B89C),
                onSecondary = Color(0xFF2A180E),
                secondaryContainer = Color(0xFF2B1726),
                onSecondaryContainer = Color(0xFFFADDD0),
                background = PlumNight,
                surface = PlumSurface,
                surfaceVariant = Color(0xFF261C2B),
                onBackground = Color(0xFFFAF5F7),
                onSurface = Color(0xFFFAF5F7),
                onSurfaceVariant = Color(0xFFB9A9B8),
                outline = PlumOutline,
            )
        }
    }

    return when (preset) {
        ThemePreset.ROMANTIC_CREAM -> lightColorScheme(
            primary = BurgundyPrimary,
            onPrimary = Color.White,
            primaryContainer = SoftBlush,
            onPrimaryContainer = BurgundyPrimary,
            secondary = WarmGold,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFAF4F6),
            onSecondaryContainer = DeepInk,
            background = SoftCream,
            surface = WarmCard,
            surfaceVariant = Color(0xFFFAF4F6),
            onBackground = DeepInk,
            onSurface = DeepInk,
            onSurfaceVariant = MutedInk,
            outline = CreamOutline,
        )
        ThemePreset.BURGUNDY -> lightColorScheme(
            primary = Color(0xFF6B1433),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFBE9EF),
            onPrimaryContainer = Color(0xFF5D0F2B),
            secondary = Color(0xFFB83B66),
            background = Color(0xFFFBF3F5),
            surface = Color.White,
            surfaceVariant = Color(0xFFF6E8ED),
            onBackground = DeepInk,
            onSurface = DeepInk,
            onSurfaceVariant = MutedInk,
            outline = Color(0xFFE4CFD6),
        )
        ThemePreset.SOFT_LAVENDER -> lightColorScheme(
            primary = Color(0xFF6B3E8C),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF1E8FA),
            onPrimaryContainer = Color(0xFF4C256B),
            secondary = Color(0xFFB4699C),
            background = Color(0xFFF6F2FB),
            surface = Color.White,
            surfaceVariant = Color(0xFFEEE7F7),
            onBackground = Color(0xFF21172B),
            onSurface = Color(0xFF21172B),
            onSurfaceVariant = Color(0xFF685B75),
            outline = Color(0xFFE0D6EC),
        )
        ThemePreset.OCEAN_BLUE -> lightColorScheme(
            primary = Color(0xFF1B5B7E),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE3F2FA),
            onPrimaryContainer = Color(0xFF103F59),
            secondary = Color(0xFF2F8886),
            background = Color(0xFFF0F6FA),
            surface = Color.White,
            surfaceVariant = Color(0xFFE6EFF5),
            onBackground = Color(0xFF13222B),
            onSurface = Color(0xFF13222B),
            onSurfaceVariant = Color(0xFF536978),
            outline = Color(0xFFD2E1EB),
        )
        ThemePreset.FOREST_GREEN -> lightColorScheme(
            primary = Color(0xFF1E563F),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE1F2EA),
            onPrimaryContainer = Color(0xFF123B2A),
            secondary = Color(0xFF9B7042),
            background = Color(0xFFF1F6F3),
            surface = Color.White,
            surfaceVariant = Color(0xFFE7EFEA),
            onBackground = Color(0xFF14241C),
            onSurface = Color(0xFF14241C),
            onSurfaceVariant = Color(0xFF53695D),
            outline = Color(0xFFD2E0D7),
        )
        ThemePreset.RAMADAN -> lightColorScheme(
            primary = Color(0xFF8A4B18),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFBF0DE),
            onPrimaryContainer = Color(0xFF5E310C),
            secondary = Color(0xFF7A1C3D),
            background = Color(0xFFFBF5EB),
            surface = Color.White,
            surfaceVariant = Color(0xFFF5EBDC),
            onBackground = Color(0xFF291C12),
            onSurface = Color(0xFF291C12),
            onSurfaceVariant = Color(0xFF705C4C),
            outline = Color(0xFFE8DAC4),
        )
        ThemePreset.MIDNIGHT -> darkColorScheme() // handled above
    }
}
