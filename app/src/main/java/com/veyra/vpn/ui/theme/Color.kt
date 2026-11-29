package com.veyra.vpn.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.veyra.vpn.BuildConfig

// Two accents only: blue while idle, teal once connected (AliHapp-style state colors).
val AccentIdle: Color = Color(0xFF2F7BFF)
val AccentConnected: Color = Color(0xFF14B8A6)

val BrandPrimary: Color = AccentIdle
val BrandSecondary: Color = AccentConnected

private fun brandColor(value: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(value))
}.getOrDefault(fallback)

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = AccentIdle,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1D3557),
    onPrimaryContainer = Color(0xFFD6E6FF),
    inversePrimary = Color(0xFF7FA9FF),
    secondary = AccentConnected,
    onSecondary = Color(0xFF00312B),
    secondaryContainer = Color(0xFF0F3D37),
    onSecondaryContainer = Color(0xFFB6F1E6),
    tertiary = AccentConnected,
    onTertiary = Color(0xFF00312B),
    tertiaryContainer = Color(0xFF0F3D37),
    onTertiaryContainer = Color(0xFFB6F1E6),
    background = Color(0xFF0F1420),
    onBackground = Color(0xFFE9EEF9),
    surface = Color(0xFF16202F),
    onSurface = Color(0xFFE9EEF9),
    surfaceVariant = Color(0xFF1D2A3D),
    onSurfaceVariant = Color(0xFF93A2BC),
    surfaceTint = AccentIdle,
    inverseSurface = Color(0xFFE9EEF9),
    inverseOnSurface = Color(0xFF16202F),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3B0008),
    errorContainer = Color(0xFF4A1018),
    onErrorContainer = Color(0xFFFFD9DD),
    outline = Color(0xFF2C3850),
    outlineVariant = Color(0xFF1C2739),
    scrim = Color(0xFF000000),
)

val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = AccentIdle,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0B3266),
    inversePrimary = Color(0xFF2F7BFF),
    secondary = AccentConnected,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFF2EA),
    onSecondaryContainer = Color(0xFF00453C),
    tertiary = AccentConnected,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFF2EA),
    onTertiaryContainer = Color(0xFF00453C),
    background = Color(0xFFE9EDF5),
    onBackground = Color(0xFF17233C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17233C),
    surfaceVariant = Color(0xFFF0F3FA),
    onSurfaceVariant = Color(0xFF5B6B8C),
    surfaceTint = AccentIdle,
    inverseSurface = Color(0xFF17233C),
    inverseOnSurface = Color(0xFFE9EDF5),
    error = Color(0xFFE5484D),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE1E1),
    onErrorContainer = Color(0xFF4A0A0A),
    outline = Color(0xFFD9DFEC),
    outlineVariant = Color(0xFFE6EAF3),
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
    /** Accent for the current VPN state (idle blue / connected teal). */
    val stateAccent: Color,
    /** Soft ring around the connected power button. */
    val stateAccentSoft: Color,
    /** Land dots + pin colors for the globe. */
    val globeDot: Color,
    val globeHighlight: Color,
)

val DarkVeyraColors = VeyraColors(
    canvas = Color(0xFF0F1420),
    canvasElevated = Color(0xFF141C2B),
    card = Color(0xFF16202F),
    cardElevated = Color(0xFF1D2A3D),
    cardBorder = Color(0x0FFFFFFF),
    textPrimary = Color(0xFFE9EEF9),
    textSecondary = Color(0xFF93A2BC),
    textMuted = Color(0xFF5F6E88),
    success = AccentConnected,
    successSoft = AccentConnected.copy(alpha = 0.14f),
    warning = Color(0xFFF5B860),
    warningSoft = Color(0xFF2A2113),
    danger = Color(0xFFFF6B7A),
    dangerSoft = Color(0xFF32151B),
    glowPrimary = AccentIdle.copy(alpha = 0.30f),
    glowSecondary = AccentConnected.copy(alpha = 0.18f),
    chartLine = AccentIdle,
    chartFillTop = AccentIdle.copy(alpha = 0.22f),
    chartFillBottom = AccentIdle.copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFF16202F),
        Color(0xFF121826),
        Color(0xFF0F1420),
    ),
    activationGradientTop = Color(0xFF16202F),
    activationGradientBottom = Color(0xFF0F1420),
    stateAccent = AccentIdle,
    stateAccentSoft = AccentIdle.copy(alpha = 0.14f),
    globeDot = Color(0xFF8FA3C4),
    globeHighlight = AccentConnected,
)

val LightVeyraColors = VeyraColors(
    canvas = Color(0xFFE9EDF5),
    canvasElevated = Color(0xFFF0F3FA),
    card = Color(0xFFFFFFFF),
    cardElevated = Color(0xFFF3F6FB),
    cardBorder = Color(0x0F17233C),
    textPrimary = Color(0xFF17233C),
    textSecondary = Color(0xFF5B6B8C),
    textMuted = Color(0xFF93A0B8),
    success = AccentConnected,
    successSoft = AccentConnected.copy(alpha = 0.12f),
    warning = Color(0xFFB7791F),
    warningSoft = Color(0xFFFBF0DA),
    danger = Color(0xFFE5484D),
    dangerSoft = Color(0xFFFEE2E2),
    glowPrimary = AccentIdle.copy(alpha = 0.16f),
    glowSecondary = AccentConnected.copy(alpha = 0.12f),
    chartLine = AccentIdle,
    chartFillTop = AccentIdle.copy(alpha = 0.16f),
    chartFillBottom = AccentIdle.copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFFE3E9F4),
        Color(0xFFE9EDF5),
        Color(0xFFEDEFF5),
    ),
    activationGradientTop = Color(0xFFE3E9F4),
    activationGradientBottom = Color(0xFFE9EDF5),
    stateAccent = AccentIdle,
    stateAccentSoft = AccentIdle.copy(alpha = 0.12f),
    globeDot = Color(0xFF6F87B5),
    globeHighlight = AccentConnected,
)

fun VeyraColors.withAlpha(alpha: Float): VeyraColors = copy(
    canvas = canvas.copy(alpha = alpha),
    card = card.copy(alpha = alpha),
    cardBorder = cardBorder.copy(alpha = alpha),
)

fun gradientMid(top: Color, bottom: Color, fraction: Float = 0.5f): Color =
    lerp(top, bottom, fraction)

val LocalVeyraColors = staticCompositionLocalOf { LightVeyraColors }
val LocalVeyraDarkTheme = staticCompositionLocalOf { false }
val LocalPersianDigits = staticCompositionLocalOf { false }
