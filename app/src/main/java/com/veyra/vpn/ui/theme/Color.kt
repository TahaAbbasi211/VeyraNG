package com.veyra.vpn.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Two primary accents: crisp blue when idle, rich emerald-teal when connected.
val AccentIdle: Color = Color(0xFF2474FF)
val AccentIdleDeep: Color = Color(0xFF1A5FE0)
val AccentConnected: Color = Color(0xFF158E72)

val BrandPrimary: Color = AccentIdle
val BrandSecondary: Color = AccentConnected

val DarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = AccentIdle,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1B3358),
    onPrimaryContainer = Color(0xFFD6E6FF),
    inversePrimary = Color(0xFF7FA9FF),
    secondary = AccentConnected,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF0E3D33),
    onSecondaryContainer = Color(0xFFB6F1E3),
    tertiary = AccentConnected,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF0E3D33),
    onTertiaryContainer = Color(0xFFB6F1E3),
    background = Color(0xFF141B29),
    onBackground = Color(0xFFECF1FA),
    surface = Color(0xFF1A2234),
    onSurface = Color(0xFFECF1FA),
    surfaceVariant = Color(0xFF212B40),
    onSurfaceVariant = Color(0xFF95A5C2),
    surfaceTint = AccentIdle,
    inverseSurface = Color(0xFFECF1FA),
    inverseOnSurface = Color(0xFF1A2234),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF3B0008),
    errorContainer = Color(0xFF4A1018),
    onErrorContainer = Color(0xFFFFD9DD),
    outline = Color(0xFF2E3B54),
    outlineVariant = Color(0xFF1F2A3E),
    scrim = Color(0xFF000000),
)

val LightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = AccentIdle,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0B3266),
    inversePrimary = AccentIdle,
    secondary = AccentConnected,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6F0E8),
    onSecondaryContainer = Color(0xFF064738),
    tertiary = AccentConnected,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6F0E8),
    onTertiaryContainer = Color(0xFF064738),
    background = Color(0xFFEAF0F8),
    onBackground = Color(0xFF0F1A30),
    surface = Color(0xFFEEF3FA),
    onSurface = Color(0xFF0F1A30),
    surfaceVariant = Color(0xFFE2E9F5),
    onSurfaceVariant = Color(0xFF56657F),
    surfaceTint = AccentIdle,
    inverseSurface = Color(0xFF0F1A30),
    inverseOnSurface = Color(0xFFEAF0F8),
    error = Color(0xFFD13B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE4E4),
    onErrorContainer = Color(0xFF5A1111),
    outline = Color(0xFFD0DBEC),
    outlineVariant = Color(0xFFE0E8F4),
    scrim = Color(0xFF000000),
)

@Immutable
data class VeyraColors(
    val canvas: Color,
    val canvasElevated: Color,
    val card: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val surfaceRaised: Color,
    val surfaceRaisedTop: Color,
    val surfaceRaisedBottom: Color,
    val surfaceInset: Color,
    val shadowLight: Color,
    val shadowDark: Color,
    val rimHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val disconnectedRed: Color,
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
    /** Soft ring around the connected power button or status medallion. */
    val stateAccentSoft: Color,
    /** Globe surface & dot tokens. */
    val globeSphereCenter: Color,
    val globeSphereEdge: Color,
    val globeDot: Color,
    val globeHighlight: Color,
)

val DarkVeyraColors = VeyraColors(
    canvas = Color(0xFF141B29),
    canvasElevated = Color(0xFF1A2234),
    card = Color(0xFF1A2234),
    cardElevated = Color(0xFF212B40),
    cardBorder = Color(0x14FFFFFF),
    surfaceRaised = Color(0xFF1A2234),
    surfaceRaisedTop = Color(0xFF1E273B),
    surfaceRaisedBottom = Color(0xFF171E2E),
    surfaceInset = Color(0xFF111724),
    shadowLight = Color(0xA628344E),
    shadowDark = Color(0xD9090D14),
    rimHighlight = Color(0x16FFFFFF),
    textPrimary = Color(0xFFECF1FA),
    textSecondary = Color(0xFF95A5C2),
    textMuted = Color(0xFF637390),
    success = AccentConnected,
    successSoft = AccentConnected.copy(alpha = 0.16f),
    warning = Color(0xFFF5B860),
    warningSoft = Color(0xFF2A2113),
    danger = Color(0xFFFF6B7A),
    dangerSoft = Color(0xFF32151B),
    disconnectedRed = Color(0xFFFF6B7A),
    glowPrimary = AccentIdle.copy(alpha = 0.30f),
    glowSecondary = AccentConnected.copy(alpha = 0.22f),
    chartLine = AccentIdle,
    chartFillTop = AccentIdle.copy(alpha = 0.22f),
    chartFillBottom = AccentIdle.copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFF1A2234),
        Color(0xFF161D2D),
        Color(0xFF141B29),
    ),
    activationGradientTop = Color(0xFF1A2234),
    activationGradientBottom = Color(0xFF141B29),
    stateAccent = AccentIdle,
    stateAccentSoft = AccentIdle.copy(alpha = 0.16f),
    globeSphereCenter = Color(0xFF26334B),
    globeSphereEdge = Color(0xFF101724),
    globeDot = Color(0xFF8AA1C4),
    globeHighlight = AccentConnected,
)

val LightVeyraColors = VeyraColors(
    canvas = Color(0xFFEAF0F8),
    canvasElevated = Color(0xFFEEF3FA),
    card = Color(0xFFEEF3FA),
    cardElevated = Color(0xFFE2E9F5),
    cardBorder = Color(0x1A9CB0CE),
    surfaceRaised = Color(0xFFEEF3FA),
    surfaceRaisedTop = Color(0xFFF4F8FE),
    surfaceRaisedBottom = Color(0xFFEAF0F9),
    surfaceInset = Color(0xFFE2E9F5),
    shadowLight = Color(0xEBFFFFFF),
    shadowDark = Color(0x9EB5C4DC),
    rimHighlight = Color(0xCCFFFFFF),
    textPrimary = Color(0xFF0F1A30),
    textSecondary = Color(0xFF56657F),
    textMuted = Color(0xFF8494AF),
    success = AccentConnected,
    successSoft = Color(0xFFD6F0E8),
    warning = Color(0xFFB7791F),
    warningSoft = Color(0xFFFBF0DA),
    danger = Color(0xFFD13B3B),
    dangerSoft = Color(0xFFFDE4E4),
    disconnectedRed = Color(0xFFC93B3B),
    glowPrimary = AccentIdle.copy(alpha = 0.22f),
    glowSecondary = AccentConnected.copy(alpha = 0.16f),
    chartLine = AccentIdle,
    chartFillTop = AccentIdle.copy(alpha = 0.16f),
    chartFillBottom = AccentIdle.copy(alpha = 0.0f),
    heroGradient = listOf(
        Color(0xFFE7EEF8),
        Color(0xFFEAF0F8),
        Color(0xFFEDF2FA),
    ),
    activationGradientTop = Color(0xFFE7EEF8),
    activationGradientBottom = Color(0xFFEAF0F8),
    stateAccent = AccentIdle,
    stateAccentSoft = AccentIdle.copy(alpha = 0.12f),
    globeSphereCenter = Color(0xFFFCFDFF),
    globeSphereEdge = Color(0xFFCFDBED),
    globeDot = Color(0xFF7286A6),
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
