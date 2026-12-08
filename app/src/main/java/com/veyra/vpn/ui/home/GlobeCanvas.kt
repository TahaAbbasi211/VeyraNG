package com.veyra.vpn.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.GlobeCountryInput
import com.veyra.vpn.domain.model.GlobeMarkerLayout
import com.veyra.vpn.domain.model.ProjectedGlobeFlag
import com.veyra.vpn.ui.common.isPersianLocale
import com.veyra.vpn.ui.components.FlagRenderer
import com.veyra.vpn.ui.components.neuInsetCircle
import com.veyra.vpn.ui.theme.AccentConnected
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.AccentIdleDeep
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * 60 FPS interactive, continuously spinning 3D dotted globe inside a recessed neumorphic dish.
 * Disconnected: gently rotates continuously around a tilted northern hemisphere view showing
 * continents, country pin and label. Connected: smoothly centers onto the active country
 * with a soft emerald glow, teardrop pin and country flag.
 */
@Composable
fun GlobeCanvas(
    countryCode: String?,
    connected: Boolean,
    modifier: Modifier = Modifier,
    connecting: Boolean = false,
    size: Dp = 264.dp,
    availableCountryCodes: List<String> = emptyList(),
    onSelectCountry: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = VeyraTheme.colors
    val isDark = VeyraTheme.isDark
    val country = remember(countryCode) { CountryResolver.byCode(countryCode) }
    val isPersian = isPersianLocale()
    val countryLabel = remember(country?.code, isPersian) {
        country?.let { CountryResolver.displayName(it.code, isPersian) } ?: ""
    }
    val currentOnSelectCountry by rememberUpdatedState(onSelectCountry)

    var cloud by remember { mutableStateOf(GlobeMask.dotCloud()) }
    LaunchedEffect(Unit) {
        if (!GlobeMask.isLoaded) {
            withContext(Dispatchers.Default) { GlobeMask.load(context) }
            cloud = GlobeMask.dotCloud()
        }
    }

    val highlightCos = remember { cos(Math.toRadians(5.2)).toFloat() }
    val availableHighlightCos = remember { cos(Math.toRadians(3.8)).toFloat() }
    val countryVec = remember(country?.code) {
        country?.let { GlobeMask.countryUnitVector(it.lat, it.lon) }
    }
    val markerInputs = remember(availableCountryCodes, country?.code) {
        val seen = LinkedHashSet<String>()
        val list = ArrayList<GlobeCountryInput>(availableCountryCodes.size + 1)
        availableCountryCodes.forEach { raw ->
            GlobeCountryInput.fromCode(raw)?.let { input ->
                if (seen.add(input.code)) list += input
            }
        }
        country?.let { selected ->
            if (seen.add(selected.code)) {
                GlobeCountryInput.fromCode(selected.code)?.let { list += it }
            }
        }
        list
    }
    val highlighted = remember(cloud, country?.code) {
        val vec = countryVec
        BooleanArray(cloud.count) { i ->
            if (vec == null) {
                false
            } else {
                val dot = cloud.x[i] * vec[0] + cloud.y[i] * vec[1] + cloud.z[i] * vec[2]
                dot >= highlightCos
            }
        }
    }
    val availableHighlighted = remember(cloud, markerInputs, country?.code) {
        val selectedCode = country?.code
        val others = markerInputs.filter { it.code != selectedCode }
        BooleanArray(cloud.count) { i ->
            if (others.isEmpty() || highlighted[i]) {
                false
            } else {
                others.any { m ->
                    val dot = cloud.x[i] * m.x + cloud.y[i] * m.y + cloud.z[i] * m.z
                    dot >= availableHighlightCos
                }
            }
        }
    }

    var camLon by remember {
        mutableFloatStateOf(country?.lon?.toFloat()?.minus(14f) ?: 14f)
    }
    var camLat by remember {
        mutableFloatStateOf(country?.lat?.toFloat()?.coerceIn(-55f, 55f) ?: 28f)
    }
    LaunchedEffect(country?.code) {
        if (!connected && country != null) {
            camLon = normalizeLon(country.lon.toFloat() - 14f)
            camLat = country.lat.toFloat().coerceIn(-55f, 55f)
        }
    }
    var isDragging by remember { mutableStateOf(false) }
    var velLon by remember { mutableFloatStateOf(0f) }

    val sphereFraction by animateFloatAsState(
        targetValue = if (connected) 0.90f else 0.86f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "globeZoom",
    )

    val pulseTransition = rememberInfiniteTransition(label = "globeAura")
    val auraPulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auraPulse",
    )

    LaunchedEffect(connected, connecting, country?.code) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs == 0L) {
                    lastNs = frameNs
                    return@withFrameNanos
                }
                val dt = ((frameNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = frameNs
                if (!isDragging) {
                    if (abs(velLon) > 0.5f) {
                        camLon = normalizeLon(camLon + velLon * dt)
                        velLon *= exp(-4.0f * dt)
                    } else {
                        velLon = 0f
                    }
                    when {
                        connected && country != null -> {
                            val dLon = shortestAngleDeg(country.lon.toFloat(), camLon)
                            val dLat = country.lat.toFloat() - camLat
                            val k = 1f - exp(-4.8f * dt)
                            camLon = normalizeLon(camLon + dLon * k)
                            camLat += dLat * k
                        }
                        connecting && country != null -> {
                            val dLon = shortestAngleDeg(country.lon.toFloat(), camLon)
                            val dLat = country.lat.toFloat().coerceIn(-55f, 55f) - camLat
                            val k = 1f - exp(-2.6f * dt)
                            camLon = normalizeLon(camLon + dLon * k)
                            camLat += dLat * k
                        }
                        else -> {
                            // Continuous smooth rotation so continents & pins glide across the sphere.
                            camLon = normalizeLon(camLon - 11.5f * dt)
                            val idleLat = country?.lat?.toFloat()?.coerceIn(-55f, 55f) ?: 28f
                            camLat += (idleLat - camLat) * (1f - exp(-1.5f * dt))
                        }
                    }
                }
            }
        }
    }

    val sphereColors = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF283751),
                Color(0xFF1E2A40),
                Color(0xFF151E30),
                Color(0xFF0E1524),
            )
        } else {
            listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF6F9FE),
                Color(0xFFE6EEF8),
                Color(0xFFD0DCEC),
            )
        }
    }
    val limbColor = if (isDark) Color(0x45060A12) else Color(0x2A6C86B0)
    val landColor = colors.globeDot
    val highlightColor = if (connected) AccentConnected else AccentIdle
    val labelColor = if (isDark) Color(0xFFAEC4E8) else AccentIdleDeep

    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val labelHaloPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            style = android.graphics.Paint.Style.STROKE
            strokeJoin = android.graphics.Paint.Join.ROUND
        }
    }
    val bitmapPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
        }
    }
    val flagDestRect = remember { android.graphics.RectF() }
    val flagShadowRect = remember { android.graphics.RectF() }
    val flagShadowColor = if (isDark) Color(0x55040812) else Color(0x280F172A)
    val poleColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF7B8FA8)
    val latestFlags = remember { ArrayList<ProjectedGlobeFlag>() }
    val clipCirclePath = remember { Path() }
    val pinPath = remember { Path() }

    Canvas(
        modifier = modifier
            .size(size)
            .neuInsetCircle(depth = 8.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val hit = GlobeMarkerLayout.hitTest(latestFlags, offset.x, offset.y)
                    if (hit != null) {
                        currentOnSelectCountry?.invoke(hit)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        velLon = 0f
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val dLon = -dragAmount.x * 0.32f
                        val dLat = dragAmount.y * 0.28f
                        camLon = normalizeLon(camLon + dLon)
                        camLat = (camLat + dLat).coerceIn(-68f, 68f)
                        velLon = (dLon * 24f).coerceIn(-90f, 90f)
                    },
                )
            },
    ) {
        val outerR = this.size.minDimension / 2f
        val sphereR = outerR * sphereFraction
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Subtle drop shadow under the floating sphere inside the concave dish
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.shadowDark.copy(alpha = 0.42f),
                    Color.Transparent,
                ),
                center = Offset(center.x + sphereR * 0.05f, center.y + sphereR * 0.07f),
                radius = sphereR * 1.07f,
            ),
            radius = sphereR * 1.07f,
            center = Offset(center.x + sphereR * 0.05f, center.y + sphereR * 0.07f),
        )

        // 3D sphere shading
        drawCircle(
            brush = Brush.radialGradient(
                colors = sphereColors,
                center = Offset(center.x - sphereR * 0.22f, center.y - sphereR * 0.24f),
                radius = sphereR * 1.42f,
            ),
            radius = sphereR,
            center = center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    limbColor,
                ),
                center = center,
                radius = sphereR,
            ),
            radius = sphereR,
            center = center,
        )

        val lonRad = Math.toRadians(camLon.toDouble())
        val latRad = Math.toRadians(camLat.toDouble())
        val cosLon = cos(lonRad).toFloat()
        val sinLon = sin(lonRad).toFloat()
        val cosLat = cos(latRad).toFloat()
        val sinLat = sin(latRad).toFloat()

        // Emerald breathing aura around connected country, clipped to sphere
        val cVec = countryVec
        var pinX = 0f
        var pinY = 0f
        var pinZ = -1f
        if (cVec != null) {
            val cx0 = cVec[0]
            val cy0 = cVec[1]
            val cz0 = cVec[2]
            val cx1 = cx0 * cosLon - cz0 * sinLon
            val cz1 = cx0 * sinLon + cz0 * cosLon
            val cy2 = cy0 * cosLat - cz1 * sinLat
            val cz2 = cy0 * sinLat + cz1 * cosLat
            pinX = center.x + cx1 * sphereR * 0.965f
            pinY = center.y - cy2 * sphereR * 0.965f
            pinZ = cz2
        }

        if (connected && pinZ > 0.05f) {
            clipCirclePath.reset()
            clipCirclePath.addOval(
                Rect(
                    center.x - sphereR,
                    center.y - sphereR,
                    center.x + sphereR,
                    center.y + sphereR,
                ),
            )
            clipPath(clipCirclePath) {
                val glowRadius = sphereR * (0.28f + 0.05f * auraPulse)
                val fade = ((pinZ - 0.05f) / 0.25f).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentConnected.copy(alpha = (0.34f + 0.10f * auraPulse) * fade),
                            AccentConnected.copy(alpha = 0.14f * fade),
                            Color.Transparent,
                        ),
                        center = Offset(pinX, pinY),
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = Offset(pinX, pinY),
                )
            }
        }

        // Land dots: single flat array pass, zero allocations
        val xs = cloud.x
        val ys = cloud.y
        val zs = cloud.z
        val n = cloud.count
        val baseDotR = sphereR / 106f
        val drawScale = sphereR * 0.965f
        for (i in 0 until n) {
            val x0 = xs[i]
            val y0 = ys[i]
            val z0 = zs[i]
            val x1 = x0 * cosLon - z0 * sinLon
            val z1 = x0 * sinLon + z0 * cosLon
            val z2 = y0 * sinLat + z1 * cosLat
            if (z2 <= 0.03f) continue
            val y2 = y0 * cosLat - z1 * sinLat

            val px = center.x + x1 * drawScale
            val py = center.y - y2 * drawScale
            val depthFactor = z2.pow(0.6f).coerceIn(0f, 1f)
            val isHot = highlighted[i]
            val isAvail = !isHot && availableHighlighted[i]
            val dotR = baseDotR * (0.58f + 0.56f * depthFactor) * when {
                isHot -> 1.28f
                isAvail -> 1.12f
                else -> 1f
            }
            val dotBaseColor = when {
                isHot -> highlightColor
                isAvail -> AccentIdle
                else -> landColor
            }
            val alpha = when {
                isHot -> (0.45f + 0.52f * depthFactor).coerceIn(0f, 1f)
                isAvail -> (0.30f + 0.36f * depthFactor).coerceIn(0f, 1f)
                else -> (0.18f + 0.72f * depthFactor).coerceIn(0.15f, 0.90f)
            }
            drawCircle(
                color = dotBaseColor.copy(alpha = alpha),
                radius = dotR,
                center = Offset(px, py),
            )
        }

        // All available server countries as crisp flags on radial flagpoles
        val projectedFlags = GlobeMarkerLayout.layout(
            countries = markerInputs,
            selectedCode = country?.code,
            centerX = center.x,
            centerY = center.y,
            sphereRadius = sphereR,
            outerRadius = outerR,
            camLonDeg = camLon,
            camLatDeg = camLat,
            connected = connected,
        )
        latestFlags.clear()
        latestFlags.addAll(projectedFlags)

        val poleStroke = (sphereR * 0.011f).coerceIn(1.5f, 2.8f)
        val anchorRadius = (sphereR * 0.016f).coerceIn(2f, 3.8f)
        for (marker in projectedFlags) {
            val markerAlpha = marker.alpha
            val markerPoleColor = (if (marker.isSelected) highlightColor else poleColor)
                .copy(alpha = (0.88f * markerAlpha).coerceIn(0f, 1f))
            drawCircle(
                color = markerPoleColor,
                radius = anchorRadius,
                center = Offset(marker.baseX, marker.baseY),
            )
            drawLine(
                color = markerPoleColor,
                start = Offset(marker.baseX, marker.baseY),
                end = Offset(marker.tipX, marker.tipY),
                strokeWidth = poleStroke,
            )

            val halfW = marker.flagWidth * 0.5f
            val halfH = marker.flagHeight * 0.5f
            val flagCorner = marker.flagHeight * 0.16f
            val bmp = FlagRenderer.getFlagBitmap(marker.code, isDark = isDark)
            val native = drawContext.canvas.nativeCanvas
            native.save()
            native.translate(marker.tipX, marker.tipY)
            native.rotate(marker.rotationDeg)
            flagShadowRect.set(-halfW, -halfH + 2.5f, halfW, halfH + 2.5f)
            bitmapPaint.color = flagShadowColor.copy(alpha = flagShadowColor.alpha * markerAlpha).toArgb()
            bitmapPaint.alpha = (flagShadowColor.alpha * markerAlpha * 255).toInt()
            native.drawRoundRect(flagShadowRect, flagCorner, flagCorner, bitmapPaint)

            bitmapPaint.alpha = (markerAlpha * 255).toInt()
            flagDestRect.set(-halfW, -halfH, halfW, halfH)
            native.drawBitmap(bmp, null, flagDestRect, bitmapPaint)
            native.restore()
        }

        // Selected country teardrop pin + label on top
        if (country != null && pinZ > 0.08f) {
            val pinAlpha = ((pinZ - 0.08f) / 0.22f).coerceIn(0f, 1f)
            val pinSize = sphereR * 0.088f
            drawTeardropPin(
                tipX = pinX,
                tipY = pinY,
                size = pinSize,
                fillColor = highlightColor.copy(alpha = pinAlpha),
                alpha = pinAlpha,
                path = pinPath,
            )

            if (countryLabel.isNotEmpty()) {
                val labelTextSize = sphereR * 0.098f
                val labelY = pinY + sphereR * 0.115f
                labelHaloPaint.textSize = labelTextSize
                labelHaloPaint.strokeWidth = 3.2.dp.toPx()
                labelHaloPaint.color = sphereColors[1].copy(alpha = 0.88f * pinAlpha).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    countryLabel,
                    pinX,
                    labelY,
                    labelHaloPaint,
                )
                labelPaint.textSize = labelTextSize
                labelPaint.color = labelColor.copy(alpha = pinAlpha * 0.96f).toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    countryLabel,
                    pinX,
                    labelY,
                    labelPaint,
                )
            }
        }
    }
}

private fun DrawScope.drawTeardropPin(
    tipX: Float,
    tipY: Float,
    size: Float,
    fillColor: Color,
    alpha: Float,
    path: Path,
) {
    val headCenterY = tipY - size * 1.15f
    val headR = size * 0.62f
    path.reset()
    path.moveTo(tipX, tipY)
    path.cubicTo(
        tipX - headR * 0.95f,
        tipY - size * 0.55f,
        tipX - headR * 1.05f,
        headCenterY - headR * 0.15f,
        tipX,
        headCenterY - headR,
    )
    path.cubicTo(
        tipX + headR * 1.05f,
        headCenterY - headR * 0.15f,
        tipX + headR * 0.95f,
        tipY - size * 0.55f,
        tipX,
        tipY,
    )
    path.close()

    drawPath(
        path = path,
        color = fillColor,
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.92f * alpha),
        style = Stroke(width = (size * 0.14f).coerceAtLeast(1.2f)),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.96f * alpha),
        radius = headR * 0.36f,
        center = Offset(tipX, headCenterY + headR * 0.05f),
    )
}

private fun normalizeLon(lon: Float): Float {
    var v = (lon + 180f) % 360f
    if (v < 0f) v += 360f
    return v - 180f
}

private fun shortestAngleDeg(target: Float, current: Float): Float {
    var diff = (target - current) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}
