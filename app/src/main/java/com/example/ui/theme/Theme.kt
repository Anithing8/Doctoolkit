package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SprucePrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = SpruceContainerLight,
    onPrimaryContainer = SpruceOnContainerLight,
    secondary = BrassLight,
    onSecondary = Color.White,
    secondaryContainer = BrassSoftLight,
    onSecondaryContainer = BrassTextLight,
    tertiary = BrassLight,
    onTertiary = Color.White,
    background = PaperLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceTintLight,
    onSurfaceVariant = InkMutedLight,
    outline = HairlineStrongLight,
    outlineVariant = HairlineLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = MintOnContainerDark,
    secondary = BrassDark,
    onSecondary = Color(0xFF201607),
    secondaryContainer = BrassSoftDark,
    onSecondaryContainer = BrassTextDark,
    tertiary = BrassDark,
    onTertiary = Color(0xFF201607),
    background = PaperDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceTintDark,
    onSurfaceVariant = InkMutedDark,
    outline = HairlineStrongDark,
    outlineVariant = HairlineDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

val DocToolkitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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
