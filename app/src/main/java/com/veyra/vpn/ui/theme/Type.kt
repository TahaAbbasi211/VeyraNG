package com.veyra.vpn.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.veyra.vpn.R

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val VazirmatnFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

@Composable
fun veyraTypography(): Typography {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val family = if (isRtl) VazirmatnFamily else InterFamily
    val tracking = if (isRtl) 0.sp else 0.2.sp
    val labelTracking = if (isRtl) 0.sp else 0.7.sp

    fun style(
        size: Int,
        line: Int,
        weight: FontWeight,
        letterSpacing: androidx.compose.ui.unit.TextUnit = tracking,
    ) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = letterSpacing,
        // Tabular numerals keep traffic/latency counters from jittering.
        fontFeatureSettings = "tnum",
    )

    return Typography(
        displayLarge = style(52, 58, FontWeight.Light, (-0.8).sp),
        displayMedium = style(44, 50, FontWeight.Light, (-0.6).sp),
        displaySmall = style(36, 42, FontWeight.Light, (-0.4).sp),
        headlineLarge = style(30, 38, FontWeight.Normal, (-0.2).sp),
        headlineMedium = style(26, 34, FontWeight.Normal),
        headlineSmall = style(22, 30, FontWeight.SemiBold),
        titleLarge = style(20, 28, FontWeight.SemiBold),
        titleMedium = style(16, 24, FontWeight.SemiBold),
        titleSmall = style(14, 20, FontWeight.SemiBold),
        bodyLarge = style(16, 25, FontWeight.Normal),
        bodyMedium = style(14, 22, FontWeight.Normal),
        bodySmall = style(12, 18, FontWeight.Normal),
        labelLarge = style(14, 20, FontWeight.SemiBold),
        labelMedium = style(12, 16, FontWeight.SemiBold, labelTracking),
        labelSmall = style(11, 16, FontWeight.Medium, labelTracking),
    )
}
