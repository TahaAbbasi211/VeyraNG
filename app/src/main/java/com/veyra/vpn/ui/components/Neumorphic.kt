package com.veyra.vpn.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.AccentIdleDeep
import com.veyra.vpn.ui.theme.VeyraTheme

/**
 * Raised neumorphic rounded-rectangle surface with soft dual top-left light and
 * bottom-right dark shadows plus a subtle directional rim highlight.
 */
@Composable
fun Modifier.neuRaised(
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 8.dp,
    lightShadowAlpha: Float = 1f,
    darkShadowAlpha: Float = 1f,
    surfaceColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp,
): Modifier {
    val colors = VeyraTheme.colors
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.toPx() }
    val elevPx = with(density) { elevation.toPx() }
    val blurPx = (elevPx * 1.45f).coerceAtLeast(1f)
    val dx = elevPx * 0.62f
    val dy = elevPx * 0.72f
    val rimWidthPx = with(density) { 0.9.dp.toPx() }
    val borderWidthPx = with(density) { borderWidth.toPx() }

    val lightPaint = remember(blurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val darkPaint = remember(blurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val topSurface = surfaceColor ?: colors.surfaceRaisedTop
    val bottomSurface = surfaceColor ?: colors.surfaceRaisedBottom
    val lightCol = colors.shadowLight.copy(alpha = (colors.shadowLight.alpha * lightShadowAlpha).coerceIn(0f, 1f))
    val darkCol = colors.shadowDark.copy(alpha = (colors.shadowDark.alpha * darkShadowAlpha).coerceIn(0f, 1f))
    val rimCol = colors.rimHighlight

    return this.drawBehind {
        val w = size.width
        val h = size.height
        lightPaint.color = lightCol.toArgb()
        darkPaint.color = darkCol.toArgb()

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.drawRoundRect(-dx, -dy, w - dx, h - dy, radiusPx, radiusPx, lightPaint)
            native.drawRoundRect(dx, dy, w + dx, h + dy, radiusPx, radiusPx, darkPaint)
        }

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(topSurface, bottomSurface),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )

        if (borderColor != null) {
            drawRoundRect(
                color = borderColor,
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = borderWidthPx),
            )
        } else {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(rimCol, Color.Transparent, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(w * 0.75f, h * 0.75f),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = rimWidthPx),
            )
        }
    }
}

/**
 * Circular variant of [neuRaised] for floating medallions, circular buttons, and the center power housing.
 */
@Composable
fun Modifier.neuRaisedCircle(
    elevation: Dp = 8.dp,
    lightShadowAlpha: Float = 1f,
    darkShadowAlpha: Float = 1f,
    surfaceColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp,
): Modifier {
    val colors = VeyraTheme.colors
    val density = LocalDensity.current
    val elevPx = with(density) { elevation.toPx() }
    val blurPx = (elevPx * 1.45f).coerceAtLeast(1f)
    val dx = elevPx * 0.62f
    val dy = elevPx * 0.72f
    val rimWidthPx = with(density) { 0.9.dp.toPx() }
    val borderWidthPx = with(density) { borderWidth.toPx() }

    val lightPaint = remember(blurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val darkPaint = remember(blurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val topSurface = surfaceColor ?: colors.surfaceRaisedTop
    val bottomSurface = surfaceColor ?: colors.surfaceRaisedBottom
    val lightCol = colors.shadowLight.copy(alpha = (colors.shadowLight.alpha * lightShadowAlpha).coerceIn(0f, 1f))
    val darkCol = colors.shadowDark.copy(alpha = (colors.shadowDark.alpha * darkShadowAlpha).coerceIn(0f, 1f))
    val rimCol = colors.rimHighlight

    return this.drawBehind {
        val r = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        lightPaint.color = lightCol.toArgb()
        darkPaint.color = darkCol.toArgb()

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.drawCircle(cx - dx, cy - dy, r, lightPaint)
            native.drawCircle(cx + dx, cy + dy, r, darkPaint)
        }

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(topSurface, bottomSurface),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r),
            ),
            radius = r,
            center = Offset(cx, cy),
        )

        if (borderColor != null) {
            drawCircle(
                color = borderColor,
                radius = r - borderWidthPx / 2f,
                center = Offset(cx, cy),
                style = Stroke(width = borderWidthPx),
            )
        } else {
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(rimCol, Color.Transparent, Color.Transparent),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r * 0.5f, cy + r * 0.5f),
                ),
                radius = r - rimWidthPx / 2f,
                center = Offset(cx, cy),
                style = Stroke(width = rimWidthPx),
            )
        }
    }
}

/**
 * Recessed / concave neumorphic rounded-rectangle well (search field, metric wells, progress tracks).
 */
@Composable
fun Modifier.neuInset(
    cornerRadius: Dp = 18.dp,
    depth: Dp = 5.dp,
    surfaceColor: Color? = null,
): Modifier {
    val colors = VeyraTheme.colors
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.toPx() }
    val depthPx = with(density) { depth.toPx() }
    val spread = depthPx * 1.4f
    val strokeW = spread * 2f
    val offset = depthPx * 0.7f
    val blurPx = (depthPx * 1.2f).coerceAtLeast(1f)

    val darkStrokePaint = remember(blurPx, strokeW) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val lightStrokePaint = remember(blurPx, strokeW) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val clipPath = remember { android.graphics.Path() }

    val fillCol = surfaceColor ?: colors.surfaceInset
    val darkCol = colors.shadowDark.copy(alpha = (colors.shadowDark.alpha * 0.92f).coerceIn(0f, 1f))
    val lightCol = colors.shadowLight.copy(alpha = (colors.shadowLight.alpha * 0.92f).coerceIn(0f, 1f))

    return this.drawBehind {
        val w = size.width
        val h = size.height
        darkStrokePaint.color = darkCol.toArgb()
        lightStrokePaint.color = lightCol.toArgb()

        drawRoundRect(
            color = fillCol,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val save = native.save()
            clipPath.reset()
            clipPath.addRoundRect(0f, 0f, w, h, radiusPx, radiusPx, android.graphics.Path.Direction.CW)
            native.clipPath(clipPath)
            val expandedR = radiusPx + spread
            native.drawRoundRect(
                -spread + offset,
                -spread + offset,
                w + spread + offset,
                h + spread + offset,
                expandedR,
                expandedR,
                darkStrokePaint,
            )
            native.drawRoundRect(
                -spread - offset,
                -spread - offset,
                w + spread - offset,
                h + spread - offset,
                expandedR,
                expandedR,
                lightStrokePaint,
            )
            native.restoreToCount(save)
        }
    }
}

/**
 * Circular recessed / concave neumorphic dish (globe cavity, disconnected medallion, power dial groove).
 */
@Composable
fun Modifier.neuInsetCircle(
    depth: Dp = 6.dp,
    surfaceColor: Color? = null,
): Modifier {
    val colors = VeyraTheme.colors
    val density = LocalDensity.current
    val depthPx = with(density) { depth.toPx() }
    val spread = depthPx * 1.4f
    val strokeW = spread * 2f
    val offset = depthPx * 0.72f
    val blurPx = (depthPx * 1.25f).coerceAtLeast(1f)

    val darkStrokePaint = remember(blurPx, strokeW) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val lightStrokePaint = remember(blurPx, strokeW) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val clipPath = remember { android.graphics.Path() }

    val fillCol = surfaceColor ?: colors.surfaceInset
    val darkCol = colors.shadowDark.copy(alpha = (colors.shadowDark.alpha * 0.95f).coerceIn(0f, 1f))
    val lightCol = colors.shadowLight.copy(alpha = (colors.shadowLight.alpha * 0.95f).coerceIn(0f, 1f))

    return this.drawBehind {
        val r = size.minDimension / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        darkStrokePaint.color = darkCol.toArgb()
        lightStrokePaint.color = lightCol.toArgb()

        drawCircle(color = fillCol, radius = r, center = Offset(cx, cy))

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val save = native.save()
            clipPath.reset()
            clipPath.addCircle(cx, cy, r, android.graphics.Path.Direction.CW)
            native.clipPath(clipPath)
            val expandedR = r + spread
            native.drawCircle(cx + offset, cy + offset, expandedR, darkStrokePaint)
            native.drawCircle(cx - offset, cy - offset, expandedR, lightStrokePaint)
            native.restoreToCount(save)
        }
    }
}

/**
 * Neumorphic toggle switch: blue pill track with white thumb when ON,
 * recessed inset track with soft raised thumb when OFF.
 */
@Composable
fun NeumorphicSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = VeyraTheme.colors
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val thumbSize = 24.dp
    val thumbPad = 3.dp
    val maxOffset = trackWidth - thumbSize - thumbPad * 2

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) maxOffset else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "neuSwitchThumb",
    )
    val trackStart by animateColorAsState(
        targetValue = if (checked) AccentIdle else colors.surfaceInset,
        animationSpec = tween(200),
        label = "neuSwitchStart",
    )
    val trackEnd by animateColorAsState(
        targetValue = if (checked) AccentIdleDeep else colors.surfaceInset,
        animationSpec = tween(200),
        label = "neuSwitchEnd",
    )

    val trackModifier = if (checked) {
        Modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(trackStart, trackEnd),
                ),
            )
    } else {
        Modifier
            .width(trackWidth)
            .height(trackHeight)
            .neuInset(cornerRadius = 15.dp, depth = 3.5.dp, surfaceColor = colors.surfaceInset)
    }

    val interactive = if (onCheckedChange != null) {
        modifier.clickable(
            enabled = enabled,
            role = Role.Switch,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { onCheckedChange(!checked) },
        )
    } else {
        modifier
    }

    Box(
        modifier = interactive.then(trackModifier).padding(thumbPad),
        contentAlignment = Alignment.CenterStart,
    ) {
        val directionalOffset = if (isRtl) -thumbOffset else thumbOffset
        Box(
            modifier = Modifier
                .offset(x = directionalOffset)
                .size(thumbSize)
                .neuRaisedCircle(
                    elevation = 2.5.dp,
                    lightShadowAlpha = if (checked) 0.25f else 0.9f,
                    darkShadowAlpha = if (checked) 0.35f else 0.75f,
                    surfaceColor = if (checked) Color.White else colors.surfaceRaisedTop,
                ),
        )
    }
}
