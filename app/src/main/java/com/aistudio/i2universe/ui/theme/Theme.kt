package com.aistudio.i2universe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.ThemePreset

/** iOS-like continuous radii: small controls 10, cards 16, sheets 22. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Spacing scale (4-pt grid). */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Flowly coral: deep enough that white text on it passes 4.5:1. */
val FlowlyCoral = Color(0xFFC93353)
val FlowlyCoralDark = Color(0xFFFF7A93)
val FlowlyBlush = Color(0xFFFFEFF2)

/**
 * Flowly look (from the Flowly period-tracker Figma): one coral accent across the app,
 * white rounded cards on a soft blush background, near-black text, soft pink fills.
 */
private fun ColorScheme.withFlowly(dark: Boolean): ColorScheme {
    return if (dark) {
        val card = Color(0xFF1E1719)
        val accent = FlowlyCoralDark
        copy(
            primary = accent, onPrimary = Color(0xFF2A0A12),
            background = Color(0xFF120D0F), onBackground = Color(0xFFFFFFFF),
            surface = card, onSurface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFF2E2427), onSurfaceVariant = Color(0xFFB9A9AD),
            surfaceContainerLowest = Color(0xFF120D0F), surfaceContainerLow = card,
            surfaceContainer = Color(0xFF1A1315), surfaceContainerHigh = Color(0xFF2E2427),
            surfaceContainerHighest = Color(0xFF3A2E31),
            outline = Color(0xFF5E4E52), outlineVariant = Color(0xFF3A2E31),
            primaryContainer = accent.copy(alpha = 0.20f).compositeOver(card), onPrimaryContainer = accent,
            secondaryContainer = accent.copy(alpha = 0.20f).compositeOver(card), onSecondaryContainer = accent,
            tertiaryContainer = tertiary.copy(alpha = 0.22f).compositeOver(card),
        )
    } else {
        val card = Color(0xFFFFFFFF)
        val accent = FlowlyCoral
        copy(
            primary = accent, onPrimary = Color.White,
            background = Color(0xFFFFF7F8), onBackground = Color(0xFF111111),
            surface = card, onSurface = Color(0xFF111111),
            surfaceVariant = Color(0xFFFDE4E9), onSurfaceVariant = Color(0xFF6E6468),
            surfaceContainerLowest = card, surfaceContainerLow = card,
            surfaceContainer = Color(0xFFFFF7F8), surfaceContainerHigh = card,
            surfaceContainerHighest = Color(0xFFF6E6EA),
            outline = Color(0xFFE2CDD2), outlineVariant = Color(0xFFF1E2E6),
            primaryContainer = Color(0xFFFDE4E9), onPrimaryContainer = Color(0xFFB4233F),
            secondaryContainer = Color(0xFFFDE4E9), onSecondaryContainer = Color(0xFFB4233F),
            tertiaryContainer = tertiary.copy(alpha = 0.16f).compositeOver(card),
        )
    }
}

@Composable
fun I2UniverseTheme(
    themePreset: ThemePreset = ThemePreset.ROMANTIC_CREAM,
    fontPreset: com.aistudio.i2universe.domain.FontPreset = com.aistudio.i2universe.domain.FontPreset.CLASSIC_FRAUNCES,
    darkTheme: Boolean = false,
    isRtl: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme || themePreset == ThemePreset.MIDNIGHT
    val scheme = colorSchemeFor(themePreset, darkTheme).withFlowly(isDark)
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = (baseDensity.fontScale * fontScale.coerceIn(0.85f, 1.35f))
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDensity provides scaledDensity
    ) {
        // Dark status/nav bar icons on the light blush page, light icons in dark mode.
        val view = androidx.compose.ui.platform.LocalView.current
        if (!view.isInEditMode) androidx.compose.runtime.SideEffect {
            (view.context as? android.app.Activity)?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
        MaterialTheme(
            colorScheme = scheme,
            typography = typographyFor(fontPreset),
            shapes = AppShapes,
            content = content
        )
    }
}
