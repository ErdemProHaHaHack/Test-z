package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ArenaAccents(
    val heart: Color = ArenaCoral,
    val heartSoft: Color = ArenaCoralSoft,
    val correct: Color = ArenaMint,
    val correctSoft: Color = ArenaMintSoft,
    val gold: Color = ArenaAmber,
    val goldSoft: Color = ArenaAmberSoft,
    val cyan: Color = ArenaCyan,
    val cyanSoft: Color = ArenaCyanSoft,
    val violet: Color = ArenaViolet,
    val violetSoft: Color = ArenaVioletSoft,
    val cardBorder: Color = ArenaOutlineSubtle,
)

val LocalArenaAccents = staticCompositionLocalOf { ArenaAccents() }

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaCyan,
    onPrimary = Color(0xFF042032),
    primaryContainer = ArenaCyanSoft,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = ArenaAmber,
    onSecondary = Color(0xFF281800),
    secondaryContainer = ArenaAmberSoft,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = ArenaMint,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = ArenaMintSoft,
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = ArenaCoral,
    onError = Color(0xFF330612),
    errorContainer = ArenaCoralSoft,
    onErrorContainer = Color(0xFFFECDD3),
    background = ArenaBgDark,
    onBackground = TextPrimaryDark,
    surface = ArenaSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = ArenaSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF0A0D1A),
    surfaceContainerLow = ArenaSurfaceDark,
    surfaceContainer = ArenaSurfaceElevated,
    surfaceContainerHigh = ArenaSurfaceHigh,
    surfaceContainerHighest = Color(0xFF303B66),
    outline = ArenaOutlineDark,
    outlineVariant = ArenaOutlineSubtle,
)

private val ArenaLightColorScheme = lightColorScheme(
    primary = ArenaCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = ArenaAmberDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = ArenaMintDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = ArenaCoralDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = ArenaBgLight,
    onBackground = TextPrimaryLight,
    surface = ArenaSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = ArenaSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = ArenaOutlineLight,
    outlineVariant = Color(0xFFDCE3F2),
)

val ArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BilgiArenasiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ArenaDarkColorScheme else ArenaLightColorScheme
    val accents = if (darkTheme) {
        ArenaAccents()
    } else {
        ArenaAccents(
            heart = ArenaCoralDeep,
            heartSoft = Color(0xFFFFE4E6),
            correct = ArenaMintDeep,
            correctSoft = Color(0xFFD1FAE5),
            gold = ArenaAmberDeep,
            goldSoft = Color(0xFFFEF3C7),
            cyan = ArenaCyanDeep,
            cyanSoft = Color(0xFFE0F2FE),
            violet = Color(0xFF6D28D9),
            violetSoft = Color(0xFFEDE9FE),
            cardBorder = Color(0xFFDCE3F2),
        )
    }

    CompositionLocalProvider(LocalArenaAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ArenaTypography,
            shapes = ArenaShapes,
            content = content,
        )
    }
}
