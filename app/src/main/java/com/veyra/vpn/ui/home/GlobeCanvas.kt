package com.veyra.vpn.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.vpn.domain.model.CountryDetect
import com.veyra.vpn.domain.model.GlobeGeometry
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stylized dotted globe: a soft sphere with land rendered as small dots, the selected
 * country's dots highlighted, and a pin + flag emoji at the country position.
 */
@Composable
fun GlobeCanvas(
    countryCode: String?,
    connected: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 280.dp,
) {
    val country = countryCode?.let { CountryDetect.byCode(it) }
    val centerLat = country?.lat ?: 22.0
    val centerLon = country?.lon ?: 12.0
    val highlight = countryCode != null && country != null

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Sphere base: soft radial white -> edge tint.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFBFCFE),
                    Color(0xFFEFF3FA),
                    Color(0xFFDFE6F2),
                ),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = Color(0x1A2F7BFF),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
        )

        val dotRadius = radius / 46f
        val dots = GlobeGeometry.visibleDots(centerLat, centerLon)
        dots.forEach { (lat, lon) ->
            val (nx, ny) = GlobeGeometry.project(lat, lon, centerLat, centerLon)
            val px = center.x + (nx * radius * 0.92f).toFloat()
            val py = center.y - (ny * radius * 0.92f).toFloat()
            val depth = globeDepth(lat, lon, centerLat, centerLon).toFloat()
            val isCountry = country != null &&
                Math.abs(lat - country.lat) < 3.6 && lonDelta(lat, lon, country.lon) < 4.2
            val baseColor = if (isCountry && highlight) {
                lerpColor(Color(0xFF14B8A6), Color(0xFF2F7BFF), depth * 0.2f)
            } else {
                Color(0xFF6F87B5).copy(alpha = 0.55f + 0.35f * (1f - depth))
            }
            drawCircle(color = baseColor, radius = dotRadius * (1.15f - 0.35f * depth), center = Offset(px, py))
        }

        if (country != null) {
            val (nx, ny) = GlobeGeometry.project(country.lat, country.lon, centerLat, centerLon)
            val px = center.x + (nx * radius * 0.92f).toFloat()
            val py = center.y - (ny * radius * 0.92f).toFloat()
            // Pin: small dot with a ring; flag emoji floats above.
            drawCircle(
                color = Color(0xFF14B8A6),
                radius = dotRadius * 2.4f,
                center = Offset(px, py),
            )
            drawCircle(
                color = Color.White,
                radius = dotRadius * 1.2f,
                center = Offset(px, py),
            )
            drawFlagEmoji(country.code, px, py - radius * 0.18f, radius / 14f)
        }
    }
}

/** Angle-weighted depth in [0, 1]: 0 = at the center of the visible disc, 1 = at the rim. */
private fun globeDepth(lat: Double, lon: Double, centerLat: Double, centerLon: Double): Double {
    val lambda = Math.toRadians(lon - centerLon)
    val phi = Math.toRadians(lat)
    val phi0 = Math.toRadians(centerLat)
    val cosC = Math.sin(phi0) * Math.sin(phi) + Math.cos(phi0) * Math.cos(phi) * Math.cos(lambda)
    return (1.0 - cosC).coerceIn(0.0, 1.0)
}

private fun lonDelta(lat: Double, lon: Double, centerLon: Double): Double {
    var d = (lon - centerLon) % 360.0
    if (d > 180.0) d -= 360.0
    if (d < -180.0) d += 360.0
    // Weight by latitude so high-latitude countries grab a slightly wider box.
    return Math.abs(d) * cos(Math.toRadians(lat))
}

private fun lerpColor(a: Color, b: Color, fraction: Float): Color = Color(
    red = a.red + (b.red - a.red) * fraction,
    green = a.green + (b.green - a.green) * fraction,
    blue = a.blue + (b.blue - a.blue) * fraction,
    alpha = a.alpha + (b.alpha - a.alpha) * fraction,
)

private fun DrawScope.drawFlagEmoji(code: String, cx: Float, cy: Float, textSizePx: Float) {
    val flag = CountryDetect.flagEmoji(code)
    if (flag.isEmpty()) return
    val paint = android.graphics.Paint().apply {
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = textSizePx * 3f
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(flag, cx, cy, paint)
}
