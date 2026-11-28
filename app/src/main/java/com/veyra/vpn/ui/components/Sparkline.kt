package com.veyra.vpn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun Sparkline(
    values: List<Float>,
    modifier: Modifier = Modifier,
    lineColor: Color = VeyraTheme.colors.chartLine,
) {
    val muted = VeyraTheme.colors.cardBorder
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp),
    ) {
        drawLine(
            color = muted.copy(alpha = 0.55f),
            start = Offset(0f, size.height * 0.35f),
            end = Offset(size.width, size.height * 0.35f),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = muted.copy(alpha = 0.3f),
            start = Offset(0f, size.height * 0.7f),
            end = Offset(size.width, size.height * 0.7f),
            strokeWidth = 1.dp.toPx(),
        )
        if (values.size < 2) return@Canvas

        val maxValue = values.maxOrNull()?.coerceAtLeast(0.25f) ?: 1f
        val bottom = size.height - 3.dp.toPx()
        val usableHeight = size.height - 12.dp.toPx()
        val step = size.width / (values.size - 1).toFloat()
        val points = values.mapIndexed { index, value ->
            Offset(
                x = index * step,
                y = bottom - (value / maxValue).coerceIn(0f, 1f) * usableHeight,
            )
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEachIndexed { index, point ->
                val previous = points[index]
                val midX = (previous.x + point.x) / 2f
                cubicTo(midX, previous.y, midX, point.y, point.x, point.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0f)),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
        )
        drawCircle(
            color = lineColor.copy(alpha = 0.18f),
            radius = 6.dp.toPx(),
            center = points.last(),
        )
        drawCircle(
            color = lineColor,
            radius = 2.6.dp.toPx(),
            center = points.last(),
        )
    }
}
