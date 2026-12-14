package com.ladybug.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LadybugLightColors = lightColorScheme(
    primary = LadybugCrimson,
    onPrimary = Color.White,
    primaryContainer = LadybugBlushContainer,
    onPrimaryContainer = EspressoCharcoal,
    secondary = LeafSage,
    onSecondary = Color.White,
    secondaryContainer = LeafSageContainer,
    onSecondaryContainer = EspressoCharcoal,
    tertiary = HoneyAmber,
    onTertiary = Color.White,
    tertiaryContainer = HoneyAmberContainer,
    onTertiaryContainer = EspressoCharcoal,
    background = WarmLinenBackground,
    onBackground = EspressoCharcoal,
    surface = SoftIvorySurface,
    onSurface = EspressoCharcoal,
    onSurfaceVariant = WarmTaupe
)

@Composable
fun LadybugTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LadybugLightColors,
        content = content
    )
}
