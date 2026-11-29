package com.veyra.vpn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.vpn.R
import com.veyra.vpn.ui.theme.AccentConnected
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.AccentIdleDeep
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun VeyraLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    showWordmark: Boolean = false,
) {
    val isDark = VeyraTheme.isDark
    val colors = VeyraTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(
                width = w * 0.145f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val mainBrush = Brush.linearGradient(
                colors = if (isDark) {
                    listOf(Color(0xFF569EFF), AccentIdle)
                } else {
                    listOf(AccentIdle, AccentIdleDeep)
                },
                start = Offset(0f, 0f),
                end = Offset(w, h),
            )
            val vPath = Path().apply {
                moveTo(w * 0.18f, h * 0.22f)
                lineTo(w * 0.48f, h * 0.78f)
                lineTo(w * 0.78f, h * 0.22f)
            }
            drawPath(path = vPath, brush = mainBrush, style = stroke)

            drawLine(
                color = AccentConnected,
                start = Offset(w * 0.34f, h * 0.50f),
                end = Offset(w * 0.64f, h * 0.36f),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = AccentConnected,
                radius = w * 0.065f,
                center = Offset(w * 0.80f, h * 0.20f),
            )
        }
        if (showWordmark) {
            Column(verticalArrangement = Arrangement.Center) {
                val appName = stringResource(R.string.app_name)
                val splitAt = (appName.length - 2).coerceAtLeast(1)
                val wordmark = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.Bold)) {
                        append(appName.substring(0, splitAt))
                    }
                    withStyle(SpanStyle(color = AccentIdle, fontWeight = FontWeight.Bold)) {
                        append(appName.substring(splitAt))
                    }
                }
                Text(
                    text = wordmark,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Spacer(Modifier.size(1.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}
