package com.aistudio.i2universe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.ThemePreset

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun I2UniverseTheme(
    themePreset: ThemePreset = ThemePreset.ROMANTIC_CREAM,
    fontPreset: com.aistudio.i2universe.domain.FontPreset = com.aistudio.i2universe.domain.FontPreset.CLASSIC_FRAUNCES,
    darkTheme: Boolean = false,
    isRtl: Boolean = false,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val scheme = colorSchemeFor(themePreset, darkTheme)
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
        MaterialTheme(
            colorScheme = scheme,
            typography = typographyFor(fontPreset),
            shapes = AppShapes,
            content = content
        )
    }
}
