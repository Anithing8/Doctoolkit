package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PrussianPrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = SapphireWashLight,
    onPrimaryContainer = PrussianDeepLight,
    secondary = CopperAccentLight,
    onSecondary = OnCopperLight,
    secondaryContainer = CopperSoftBgLight,
    onSecondaryContainer = CopperBadgeTextLight,
    tertiary = CopperAccentLight,
    onTertiary = OnCopperLight,
    background = AlabasterCanvasLight,
    onBackground = ObsidianInkLight,
    surface = PureSurfaceLight,
    onSurface = ObsidianInkLight,
    surfaceVariant = LimestoneTintLight,
    onSurfaceVariant = GraphiteMutedLight,
    outline = HairlineStrongLight,
    outlineVariant = HairlineLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SapphirePrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = SapphireWashDark,
    onPrimaryContainer = SapphirePrimaryDark,
    secondary = CopperAccentDark,
    onSecondary = OnCopperDark,
    secondaryContainer = CopperSoftBgDark,
    onSecondaryContainer = CopperBadgeTextDark,
    tertiary = CopperAccentDark,
    onTertiary = OnCopperDark,
    background = ObsidianCanvasDark,
    onBackground = AlabasterInkDark,
    surface = CarbonSurfaceDark,
    onSurface = AlabasterInkDark,
    surfaceVariant = SlateTintDark,
    onSurfaceVariant = SilverMutedDark,
    outline = HairlineStrongDark,
    outlineVariant = HairlineDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

val DocToolkitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DocToolkitTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalDocToolkitColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DocToolkitTypography,
            shapes = DocToolkitShapes,
            content = content
        )
    }
}
