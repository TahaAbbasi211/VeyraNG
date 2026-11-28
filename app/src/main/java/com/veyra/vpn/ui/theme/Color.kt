package com.veyra.vpn.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.veyra.vpn.BuildConfig

val BrandPrimary: Color = brandColor(BuildConfig.BRAND_PRIMARY, Color(0xFF7C6CFF))
val BrandSecondary: Color = brandColor(BuildConfig.BRAND_SECONDARY, Color(0xFF38D9C0))

private fun brandColor(value: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(value))
}.getOrDefault(fallback)

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color(0xFF0B0E18),
    primaryContainer = Color(0xFF2B2458),
    onPrimaryContainer = Color(0xFFEAE5FF),
    inversePrimary = Color(0xFFB5AAFF),
    secondary = BrandSecondary,
    onSecondary = Color(0xFF002E29),
    secondaryContainer = Color(0xFF0E3A35),
    onSecondaryContainer = Color(0xFFB9F5EA),
    tertiary = Color(0xFFFFB86B),
    onTertiary = Color(0xFF3C2200),
    tertiaryContainer = Color(0xFF3B2B16),
    onTertiaryContainer = Color(0xFFFFDCB5),
    background = Color(0xFF060810),
    onBackground = Color(0xFFF3F4FA),
    surface = Color(0xFF0A0E18),
    onSurface = Color(0xFFF3F4FA),
    surfaceVariant = Color(0xFF151A26),
    onSurfaceVariant = Color(0xFF9AA3B5),
    surfaceTint = BrandPrimary,
    inverseSurface = Color(0xFFE9EBF3),
    inverseOnSurface = Color(0xFF171B24),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3B0008),
    errorContainer = Color(0xFF4A1018),
    onErrorContainer = Color(0xFFFFD9DD),
    outline = Color(0xFF2B3242),
    outlineVariant = Color(0xFF1B2130),
    scrim = Color(0xFF000000),
)

val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color(0xFF0B0E18),
    primaryContainer = Color(0xFFE8E3FF),
    onPrimaryContainer = Color(0xFF211A52),
    inversePrimary = Color(0xFF4B3BBE),
    secondary = Color(0xFF0C7F72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC7F5EC),
    onSecondaryContainer = Color(0xFF00312C),
    tertiary = Color(0xFF8A5300),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB8),
    onTertiaryContainer = Color(0xFF2C1700),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF111524),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111524),
    surfaceVariant = Color(0xFFEDEFF7),
    onSurfaceVariant = Color(0xFF5A6174),
    surfaceTint = BrandPrimary,
    inverseSurface = Color(0xFF252A36),
    inverseOnSurface = Color(0xFFF3F4FA),
    error = Color(0xFFB42335),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDADD),
    onErrorContainer = Color(0xFF41000A),
    outline = Color(0xFFD5D9E5),
    outlineVariant = Color(0xFFE6E9F1),
    scrim = Color(0xFF000000),
)

@Immutable
data class VeyraColors(
    val canvas: Color,
    val canvasElevated: Color,
    val card: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val chartLine: Color,
    val chartFillTop: Color,
    val chartFillBottom: Color,
    val heroGradient: List<Color>,
    val activationGradientTop: Color,
    val activationGradientBottom: Color,
)

val DarkVeyraColors = VeyraColors(
    canvas = Color(0xFF060810),
    canvasElevated = Color(0xFF090C15),
    card = Color(0xFF0C111C),
    cardElevated = Color(0xFF111725),
    cardBorder = Color(0xFF1D2433),
    textPrimary = Color(0xFFF4F5FA),
    textSecondary = Color(0xFFA2AABC),
    textMuted = Color(0xFF6F788A),
    success = Color(0xFF3DE0B0),
    successSoft = Color(0xFF0D2C28),
    warning = Color(0xFFFFC266),
    warningSoft = Color(0xFF2F2413),
    danger = Color(0xFFFF7285),
    dangerSoft = Color(0xFF32151B),
    glowPrimary = BrandPrimary.copy(alpha = 0.34f),
    glowSecondary = BrandSecondary.copy(alpha = 0.18f),
    chartLine = BrandSecondary,
    chartFillTop = BrandSecondary.copy(alpha = 0.24f),
    chartFillBottom = BrandSecondary.copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFF17132E),
        Color(0xFF101522),
        Color(0xFF0A0E18),
    ),
    activationGradientTop = Color(0xFF11102A),
    activationGradientBottom = Color(0xFF060810),
)

val LightVeyraColors = VeyraColors(
    canvas = Color(0xFFF6F7FB),
    canvasElevated = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF9FAFD),
    cardBorder = Color(0xFFE1E5EF),
    textPrimary = Color(0xFF111524),
    textSecondary = Color(0xFF5A6174),
    textMuted = Color(0xFF8A91A3),
    success = Color(0xFF0B8F69),
    successSoft = Color(0xFFDDF7EF),
    warning = Color(0xFF9A6200),
    warningSoft = Color(0xFFFFF0D2),
    danger = Color(0xFFB42335),
    dangerSoft = Color(0xFFFFE2E5),
    glowPrimary = BrandPrimary.copy(alpha = 0.18f),
    glowSecondary = BrandSecondary.copy(alpha = 0.14f),
    chartLine = Color(0xFF0C7F72),
    chartFillTop = Color(0xFF0C7F72).copy(alpha = 0.18f),
    chartFillBottom = Color(0xFF0C7F72).copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFFEDE9FF),
        Color(0xFFF8F9FE),
        Color(0xFFFFFFFF),
    ),
    activationGradientTop = Color(0xFFEDE9FF),
    activationGradientBottom = Color(0xFFF6F7FB),
)

fun VeyraColors.withAlpha(alpha: Float): VeyraColors = copy(
    canvas = canvas.copy(alpha = alpha),
    card = card.copy(alpha = alpha),
    cardBorder = cardBorder.copy(alpha = alpha),
)

fun gradientMid(top: Color, bottom: Color, fraction: Float = 0.5f): Color =
    lerp(top, bottom, fraction)

val LocalVeyraColors = staticCompositionLocalOf { DarkVeyraColors }
val LocalVeyraDarkTheme = staticCompositionLocalOf { true }
val LocalPersianDigits = staticCompositionLocalOf { false }
