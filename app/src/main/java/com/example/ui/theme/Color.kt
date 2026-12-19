package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Signature Midnight Arena Palette
val ArenaBgDark = Color(0xFF0D1120)
val ArenaSurfaceDark = Color(0xFF151B30)
val ArenaSurfaceElevated = Color(0xFF1D2542)
val ArenaSurfaceHigh = Color(0xFF263055)
val ArenaOutlineDark = Color(0xFF2E3A63)
val ArenaOutlineSubtle = Color(0xFF222B4B)

val ArenaCyan = Color(0xFF38BDF8)
val ArenaCyanDeep = Color(0xFF0284C7)
val ArenaCyanSoft = Color(0xFF0C2D48)

val ArenaAmber = Color(0xFFFFB703)
val ArenaAmberDeep = Color(0xFFD97706)
val ArenaAmberSoft = Color(0xFF3D2A05)

val ArenaCoral = Color(0xFFFF4D6D)
val ArenaCoralDeep = Color(0xFFE11D48)
val ArenaCoralSoft = Color(0xFF3F1220)

val ArenaMint = Color(0xFF06D6A0)
val ArenaMintDeep = Color(0xFF059669)
val ArenaMintSoft = Color(0xFF063428)

val ArenaViolet = Color(0xFFA78BFA)
val ArenaVioletSoft = Color(0xFF251B47)

val TextPrimaryDark = Color(0xFFF3F6FF)
val TextSecondaryDark = Color(0xFF9AA8C7)
val TextMutedDark = Color(0xFF6B7B9E)

// Daylight Studio Light Palette (fallback if needed)
val ArenaBgLight = Color(0xFFF4F6FC)
val ArenaSurfaceLight = Color(0xFFFFFFFF)
val ArenaSurfaceVariantLight = Color(0xFFE8EDF8)
val ArenaOutlineLight = Color(0xFFCDD6EC)
val TextPrimaryLight = Color(0xFF11182E)
val TextSecondaryLight = Color(0xFF4A5878)

// Student avatar & wheel slice palette
val WheelPalette = listOf(
    Color(0xFF38BDF8), // cyan
    Color(0xFFFF4D6D), // coral
    Color(0xFFFFB703), // amber
    Color(0xFF06D6A0), // mint
    Color(0xFFA78BFA), // violet
    Color(0xFFFB7185), // rose
    Color(0xFF2DD4BF), // teal
    Color(0xFFF97316), // orange
)

fun studentColorByKey(key: String): Color = when (key.lowercase()) {
    "cyan" -> ArenaCyan
    "coral" -> ArenaCoral
    "amber" -> ArenaAmber
    "mint", "emerald" -> ArenaMint
    "violet" -> ArenaViolet
    "rose" -> Color(0xFFFB7185)
    "teal" -> Color(0xFF2DD4BF)
    "orange" -> Color(0xFFF97316)
    else -> ArenaCyan
}
