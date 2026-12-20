package com.funkick.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.funkick.app.R
import com.funkick.app.core.model.Category

/** Brand tokens beyond Material's slots. */
@Immutable
data class FKColors(
    val ink: Color,
    val onInk: Color,
    val kick: Color,
    val onKick: Color,
    val lagoon: Color,
    val gold: Color,
    val success: Color,
    val danger: Color,
    val sand: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val stone: Color,
    val line: Color,
    val isDark: Boolean,
)

private val Light = FKColors(
    ink = Color(0xFF0E0F12), onInk = Color(0xFFF7F4EE),
    // Darkened from #FF5A1F so white labels stay readable on it.
    kick = Color(0xFFD9430B), onKick = Color.White,
    lagoon = Color(0xFF0B6E77), gold = Color(0xFF9A6410), success = Color(0xFF1F7A45), danger = Color(0xFFC0261F),
    sand = Color(0xFFF7F4EE), surface = Color.White, surfaceAlt = Color(0xFFEFEBE3),
    stone = Color(0xFF66625B), line = Color(0xFFE5E0D7), isDark = false,
)

private val Dark = FKColors(
    ink = Color(0xFFF5F3EF), onInk = Color(0xFF0E0F12),
    kick = Color(0xFFFF7A45), onKick = Color(0xFF1A0A03),
    lagoon = Color(0xFF3FC1C9), gold = Color(0xFFE0A84A), success = Color(0xFF5FD08A), danger = Color(0xFFFF7A70),
    sand = Color(0xFF0B0C0F), surface = Color(0xFF16181D), surfaceAlt = Color(0xFF22252C),
    stone = Color(0xFFA19D95), line = Color(0xFF2B2E36), isDark = true,
)

private val LocalFKColors = staticCompositionLocalOf { Light }

object FK {
    val colors: FKColors @Composable get() = LocalFKColors.current
}

/** Deep, muted tones used for cover art and soft tints. */
val Category.tone: Color
    get() = when (this) {
        Category.TRIPS -> Color(0xFF0B6E77)
        Category.CAFE -> Color(0xFF8A5A3B)
        Category.SPORTS -> Color(0xFF2F6B4F)
        Category.EVENTS -> Color(0xFF7A3E6D)
        Category.MOVIES -> Color(0xFF3B4A8C)
        Category.EXPLORE -> Color(0xFFA8502F)
    }

/**
 * Display face. Defined per build in `src/font-satoshi` (when the Satoshi files are present)
 * or `src/font-fallback` (Inter), so a fresh clone builds without the non-redistributable font.
 */
val Satoshi: FontFamily get() = DisplayFontFamily

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: FontWeight) =
    Font(R.font.inter, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

val Inter = FontFamily(inter(FontWeight.Normal), inter(FontWeight.Medium), inter(FontWeight.SemiBold), inter(FontWeight.Bold))

private fun display(size: Int, line: Int, weight: FontWeight = FontWeight.Black) = TextStyle(
    fontFamily = Satoshi, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = (-0.02).em,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, fontFeatureSettings = "tnum")

private val Type = Typography(
    displayLarge = display(44, 48),
    displayMedium = display(36, 40),
    displaySmall = display(30, 35),
    headlineMedium = display(26, 31),
    headlineSmall = display(22, 27, FontWeight.Bold),
    titleLarge = display(20, 25, FontWeight.Bold),
    titleMedium = display(17, 23, FontWeight.Bold),
    titleSmall = body(14, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 25),
    bodyMedium = body(14, 21),
    bodySmall = body(12, 17),
    labelLarge = body(15, 20, FontWeight.SemiBold),
    labelMedium = body(12, 16, FontWeight.SemiBold),
    labelSmall = body(11, 14, FontWeight.Medium),
)

@Composable
fun FunKickTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) Dark else Light
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.kick, onPrimary = c.onKick, primaryContainer = c.surfaceAlt, onPrimaryContainer = c.ink,
        secondary = c.lagoon, onSecondary = c.onInk, secondaryContainer = c.surfaceAlt, onSecondaryContainer = c.ink,
        background = c.sand, onBackground = c.ink, surface = c.sand, onSurface = c.ink,
        surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.stone,
        surfaceContainerLowest = c.surface, surfaceContainerLow = c.surface, surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surfaceAlt,
        outline = c.stone, outlineVariant = c.line, error = c.danger,
        inverseSurface = c.ink, inverseOnSurface = c.onInk, inversePrimary = c.kick,
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(28.dp),
    )
    // Text outside a Surface would otherwise default to black, unreadable in dark mode.
    CompositionLocalProvider(LocalFKColors provides c, LocalContentColor provides c.ink) {
        MaterialTheme(colorScheme = scheme, typography = Type, shapes = shapes, content = content)
    }
}
