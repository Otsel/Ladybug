package com.ellellsee.ladybug.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalLadybugDarkTheme = staticCompositionLocalOf { false }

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

private val LadybugDarkColors = darkColorScheme(
    primary = LadybugCrimsonDark,
    onPrimary = LadybugOnCrimsonDark,
    primaryContainer = LadybugBlushDarkContainer,
    onPrimaryContainer = LadybugOnBlushDarkContainer,
    secondary = LeafSageDark,
    onSecondary = LeafOnSageDark,
    secondaryContainer = LeafSageDarkContainer,
    onSecondaryContainer = LeafOnSageDarkContainer,
    tertiary = HoneyAmberDark,
    onTertiary = HoneyOnAmberDark,
    tertiaryContainer = HoneyAmberDarkContainer,
    onTertiaryContainer = HoneyOnAmberDarkContainer,
    background = DarkEspressoBackground,
    onBackground = SoftIvoryOnDark,
    surface = DarkCharcoalSurface,
    onSurface = SoftIvoryOnDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = WarmStoneOnDark,
    error = SoftErrorDark,
    onError = OnErrorDark
)

@Composable
fun LadybugTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LadybugDarkColors else LadybugLightColors
    CompositionLocalProvider(LocalLadybugDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
