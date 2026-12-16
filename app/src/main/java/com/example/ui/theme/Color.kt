package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Warm Porcelain Stone, Deep Claret Burgundy & Champagne Gold
val PorcelainCanvasLight = Color(0xFFFBF9F6)
val GallerySurfaceLight = Color(0xFFFFFFFF)
val CashmereTintLight = Color(0xFFF3EFEA)
val HairlineLight = Color(0xFFE8E2DA)
val HairlineStrongLight = Color(0xFFD6CEC3)
val VelvetInkLight = Color(0xFF1C1819)
val TaupeMutedLight = Color(0xFF635B5E)

val ClaretPrimaryLight = Color(0xFF7A1F3D)
val ClaretDeepLight = Color(0xFF4E1125)
val BlushWashLight = Color(0xFFF8ECEF)
val OnPrimaryLight = Color(0xFFFFFFFF)

val ChampagneAccentLight = Color(0xFFA8792E)
val OnChampagneLight = Color(0xFFFFFFFF)
val ChampagneSoftBgLight = Color(0xFFFBF5E8)
val ChampagneBadgeBgLight = Color(0xFFF6E9CE)
val ChampagneBadgeTextLight = Color(0xFF755117)
val ChampagneBadgeBorderLight = Color(0xFFE7CE9C)

val SuccessLight = Color(0xFF216E50)
val SuccessContainerLight = Color(0xFFEAF6F0)
val ErrorLight = Color(0xFFB42318)
val ErrorContainerLight = Color(0xFFFEF3F2)

// Dark Palette — Deep Velvet Charcoal, Smoked Plum-Slate, Rose-Claret & Champagne Gold
val VelvetCanvasDark = Color(0xFF110F13)
val SmokedSurfaceDark = Color(0xFF1A171E)
val AubergineTintDark = Color(0xFF24202A)
val HairlineDark = Color(0xFF2D2834)
val HairlineStrongDark = Color(0xFF40394A)
val PearlInkDark = Color(0xFFF5F2F4)
val LavenderMutedDark = Color(0xFFA69EA8)

val RoseClaretPrimaryDark = Color(0xFFE58AA8)
val RoseWashDark = Color(0xFF311924)
val OnPrimaryDark = Color(0xFF260713)

val ChampagneAccentDark = Color(0xFFE2B96F)
val OnChampagneDark = Color(0xFF201607)
val ChampagneSoftBgDark = Color(0xFF2B2316)
val ChampagneBadgeBgDark = Color(0xFF352A18)
val ChampagneBadgeTextDark = Color(0xFFF2D297)
val ChampagneBadgeBorderDark = Color(0xFF614C29)

val SuccessDark = Color(0xFF4FD19A)
val SuccessContainerDark = Color(0xFF132E23)
val ErrorDark = Color(0xFFF97066)
val ErrorContainerDark = Color(0xFF3B1618)

@Immutable
data class DocToolkitExtendedColors(
    val accent: Color,
    val onAccent: Color,
    val accentSoftBg: Color,
    val success: Color,
    val successContainer: Color,
    val tabActiveBg: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val badgeBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val spotlightSurface: Color,
    val spotlightOnSurface: Color,
    val spotlightMuted: Color
)

val LightExtendedColors = DocToolkitExtendedColors(
    accent = ChampagneAccentLight,
    onAccent = OnChampagneLight,
    accentSoftBg = ChampagneSoftBgLight,
    success = SuccessLight,
    successContainer = SuccessContainerLight,
    tabActiveBg = BlushWashLight,
    borderSubtle = HairlineLight,
    borderStrong = HairlineStrongLight,
    badgeBg = ChampagneBadgeBgLight,
    badgeText = ChampagneBadgeTextLight,
    badgeBorder = ChampagneBadgeBorderLight,
    heroGradientStart = Color(0xFFF7EEF0),
    heroGradientEnd = PorcelainCanvasLight,
    spotlightSurface = Color(0xFF2B121D),
    spotlightOnSurface = Color(0xFFFBF9F6),
    spotlightMuted = Color(0xFFD4BEC7)
)

val DarkExtendedColors = DocToolkitExtendedColors(
    accent = ChampagneAccentDark,
    onAccent = OnChampagneDark,
    accentSoftBg = ChampagneSoftBgDark,
    success = SuccessDark,
    successContainer = SuccessContainerDark,
    tabActiveBg = RoseWashDark,
    borderSubtle = HairlineDark,
    borderStrong = HairlineStrongDark,
    badgeBg = ChampagneBadgeBgDark,
    badgeText = ChampagneBadgeTextDark,
    badgeBorder = ChampagneBadgeBorderDark,
    heroGradientStart = Color(0xFF1E141C),
    heroGradientEnd = VelvetCanvasDark,
    spotlightSurface = Color(0xFF24141D),
    spotlightOnSurface = Color(0xFFF5F2F4),
    spotlightMuted = Color(0xFFC7B2BC)
)

val LocalDocToolkitColors = staticCompositionLocalOf { LightExtendedColors }
