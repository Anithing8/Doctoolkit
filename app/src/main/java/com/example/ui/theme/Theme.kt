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
    primary = ClaretPrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = BlushWashLight,
    onPrimaryContainer = ClaretDeepLight,
    secondary = ChampagneAccentLight,
    onSecondary = OnChampagneLight,
    secondaryContainer = ChampagneSoftBgLight,
    onSecondaryContainer = ChampagneBadgeTextLight,
    tertiary = ChampagneAccentLight,
    onTertiary = OnChampagneLight,
    background = PorcelainCanvasLight,
    onBackground = VelvetInkLight,
    surface = GallerySurfaceLight,
    onSurface = VelvetInkLight,
    surfaceVariant = CashmereTintLight,
    onSurfaceVariant = TaupeMutedLight,
    outline = HairlineStrongLight,
    outlineVariant = HairlineLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = RoseClaretPrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = RoseWashDark,
    onPrimaryContainer = RoseClaretPrimaryDark,
    secondary = ChampagneAccentDark,
    onSecondary = OnChampagneDark,
    secondaryContainer = ChampagneSoftBgDark,
    onSecondaryContainer = ChampagneBadgeTextDark,
    tertiary = ChampagneAccentDark,
    onTertiary = OnChampagneDark,
    background = VelvetCanvasDark,
    onBackground = PearlInkDark,
    surface = SmokedSurfaceDark,
    onSurface = PearlInkDark,
    surfaceVariant = AubergineTintDark,
    onSurfaceVariant = LavenderMutedDark,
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
