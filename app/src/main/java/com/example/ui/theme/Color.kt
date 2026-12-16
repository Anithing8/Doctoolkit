package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Light — cool paper, graphite ink, deep spruce primary
// ---------------------------------------------------------------------------
val PaperLight = Color(0xFFF6F7F8)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceTintLight = Color(0xFFEFF1F3)
val HairlineLight = Color(0xFFE2E5E9)
val HairlineStrongLight = Color(0xFFC9CED5)
val InkLight = Color(0xFF14181F)
val InkMutedLight = Color(0xFF5A6470)

val SprucePrimaryLight = Color(0xFF0F5C55)
val SpruceContainerLight = Color(0xFFE2F0EE)
val SpruceOnContainerLight = Color(0xFF073A35)
val OnPrimaryLight = Color(0xFFFFFFFF)

val BrassLight = Color(0xFF946B1E)
val BrassSoftLight = Color(0xFFF8F1E2)
val BrassBorderLight = Color(0xFFE6D3A8)
val BrassTextLight = Color(0xFF6B4C12)

val SuccessLight = Color(0xFF1E7A55)
val SuccessContainerLight = Color(0xFFE6F4EE)
val ErrorLight = Color(0xFFB3261E)
val ErrorContainerLight = Color(0xFFFCECEA)

// ---------------------------------------------------------------------------
// Dark — graphite, soft mint primary
// ---------------------------------------------------------------------------
val PaperDark = Color(0xFF0E1113)
val SurfaceDark = Color(0xFF161A1D)
val SurfaceTintDark = Color(0xFF1F2428)
val HairlineDark = Color(0xFF262C31)
val HairlineStrongDark = Color(0xFF38414A)
val InkDark = Color(0xFFECEFF1)
val InkMutedDark = Color(0xFF9BA5AE)

val MintPrimaryDark = Color(0xFF63C6B7)
val MintContainerDark = Color(0xFF12332F)
val MintOnContainerDark = Color(0xFFBDEBE4)
val OnPrimaryDark = Color(0xFF04201C)

val BrassDark = Color(0xFFE0B565)
val BrassSoftDark = Color(0xFF2A2314)
val BrassBorderDark = Color(0xFF5E4A25)
val BrassTextDark = Color(0xFFF0D49A)

val SuccessDark = Color(0xFF5FD3A1)
val SuccessContainerDark = Color(0xFF12301F)
val ErrorDark = Color(0xFFF2877F)
val ErrorContainerDark = Color(0xFF3A1815)

/** Tokens that Material3's ColorScheme does not model. */
@Immutable
data class DocToolkitExtendedColors(
    val accent: Color,
    val onAccent: Color,
    val accentSoftBg: Color,
    val success: Color,
    val successContainer: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val badgeBorder: Color,
    val scrim: Color,
    val onScrim: Color
)

val LightExtendedColors = DocToolkitExtendedColors(
    accent = BrassLight,
    onAccent = Color.White,
    accentSoftBg = BrassSoftLight,
    success = SuccessLight,
    successContainer = SuccessContainerLight,
    borderSubtle = HairlineLight,
    borderStrong = HairlineStrongLight,
    badgeBg = BrassSoftLight,
    badgeText = BrassTextLight,
    badgeBorder = BrassBorderLight,
    scrim = Color(0xFF14181F),
    onScrim = Color.White
)

val DarkExtendedColors = DocToolkitExtendedColors(
    accent = BrassDark,
    onAccent = Color(0xFF201607),
    accentSoftBg = BrassSoftDark,
    success = SuccessDark,
    successContainer = SuccessContainerDark,
    borderSubtle = HairlineDark,
    borderStrong = HairlineStrongDark,
    badgeBg = BrassSoftDark,
    badgeText = BrassTextDark,
    badgeBorder = BrassBorderDark,
    scrim = Color(0xFF05070A),
    onScrim = Color(0xFFECEFF1)
)

val LocalDocToolkitColors = staticCompositionLocalOf { LightExtendedColors }
