package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Brand Palette
val MidnightNavy = Color(0xFF090E1B)
val DeepForest = Color(0xFF101E24)
val ForestGreen = Color(0xFF243F38)
val MutedLavender = Color(0xFFA995C9)
val SoftLilac = Color(0xFFD3C2E8)
val MoonlightWhite = Color(0xFFF4F0EA)
val WarmPaper = Color(0xFFEDE2D0)
val FireflyGold = Color(0xFFE8D69C)

// Ink & Surface Support Colors
val DarkInk = Color(0xFF221E28)
val SoftMist = Color(0xFF9EA8B8)
val PondTeal = Color(0xFF162C34)
val MoonlitSilver = Color(0xFFDCE6E3)
val SageGlow = Color(0xFF8FB8A8)
val DuskPlum = Color(0xFF1B141E)
val WarmAmber = Color(0xFFD9A66C)
val RoseError = Color(0xFFE08C96)

data class GardenColors(
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val hillFar: Color,
    val hillNear: Color,
    val pondDeep: Color,
    val pondGlow: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val glowGold: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val paperBackground: Color,
    val paperInk: Color
)

val MidnightLavenderColors = GardenColors(
    skyTop = Color(0xFF060A15),
    skyMid = MidnightNavy,
    skyHorizon = DeepForest,
    hillFar = Color(0xFF121C29),
    hillNear = Color(0xFF162728),
    pondDeep = Color(0xFF09141C),
    pondGlow = Color(0xFF2E3854),
    accentPrimary = MutedLavender,
    accentSecondary = SoftLilac,
    glowGold = FireflyGold,
    cardSurface = Color(0xCC11192A),
    cardBorder = Color(0x4DA995C9),
    textPrimary = MoonlightWhite,
    textSecondary = Color(0xFFC2BDD0),
    paperBackground = WarmPaper,
    paperInk = DarkInk
)

val MoonlitForestColors = GardenColors(
    skyTop = Color(0xFF071112),
    skyMid = Color(0xFF0D1D1E),
    skyHorizon = ForestGreen,
    hillFar = Color(0xFF132824),
    hillNear = Color(0xFF1B352E),
    pondDeep = Color(0xFF091918),
    pondGlow = Color(0xFF2A4A43),
    accentPrimary = SageGlow,
    accentSecondary = MoonlitSilver,
    glowGold = Color(0xFFE4E2C0),
    cardSurface = Color(0xCC0E201D),
    cardBorder = Color(0x4D8FB8A8),
    textPrimary = MoonlightWhite,
    textSecondary = Color(0xFFB8CCC5),
    paperBackground = Color(0xFFECE8DD),
    paperInk = Color(0xFF1A2521)
)

val GoldenDuskColors = GardenColors(
    skyTop = Color(0xFF110D18),
    skyMid = DuskPlum,
    skyHorizon = Color(0xFF2E2228),
    hillFar = Color(0xFF231B24),
    hillNear = Color(0xFF2D2523),
    pondDeep = Color(0xFF14111B),
    pondGlow = Color(0xFF47373B),
    accentPrimary = WarmAmber,
    accentSecondary = FireflyGold,
    glowGold = Color(0xFFF3DFA2),
    cardSurface = Color(0xCC1C1620),
    cardBorder = Color(0x4DE8D69C),
    textPrimary = MoonlightWhite,
    textSecondary = Color(0xFFD6C8BE),
    paperBackground = WarmPaper,
    paperInk = Color(0xFF2B201C)
)
