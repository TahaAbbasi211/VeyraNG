package com.veyra.vpn.domain.model

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

data class GlobeCountryInput(
    val code: String,
    val lat: Double,
    val lon: Double,
    val x: Float,
    val y: Float,
    val z: Float,
) {
    companion object {
        fun fromCode(code: String): GlobeCountryInput? {
            val country = CountryResolver.byCode(code) ?: return null
            val phi = Math.toRadians(country.lat)
            val lam = Math.toRadians(country.lon)
            val cosPhi = cos(phi)
            return GlobeCountryInput(
                code = country.code,
                lat = country.lat,
                lon = country.lon,
                x = (cosPhi * sin(lam)).toFloat(),
                y = sin(phi).toFloat(),
                z = (cosPhi * cos(lam)).toFloat(),
            )
        }
    }
}

data class ProjectedGlobeFlag(
    val code: String,
    val baseX: Float,
    val baseY: Float,
    val tipX: Float,
    val tipY: Float,
    val flagWidth: Float,
    val flagHeight: Float,
    val rotationDeg: Float,
    val depthZ: Float,
    val alpha: Float,
    val isSelected: Boolean,
)

/**
 * Pure, allocation-light layout for plotting every available server country onto the 3D globe as
 * crisp flags on radial flagpoles with deterministic anti-overlap fanning, depth sorting, and
 * tap hit-testing.
 */
object GlobeMarkerLayout {

    private data class MutableMarker(
        val code: String,
        val baseX: Float,
        val baseY: Float,
        var tipX: Float,
        var tipY: Float,
        val flagWidth: Float,
        val flagHeight: Float,
        val depthZ: Float,
        val alpha: Float,
        val isSelected: Boolean,
    )

    fun layout(
        countries: List<GlobeCountryInput>,
        selectedCode: String?,
        centerX: Float,
        centerY: Float,
        sphereRadius: Float,
        outerRadius: Float,
        camLonDeg: Float,
        camLatDeg: Float,
        connected: Boolean,
    ): List<ProjectedGlobeFlag> {
        if (sphereRadius <= 0f || countries.isEmpty()) return emptyList()
        val normalizedSelected = CountryResolver.byCode(selectedCode)?.code
        val lonRad = Math.toRadians(camLonDeg.toDouble())
        val latRad = Math.toRadians(camLatDeg.toDouble())
        val cosLon = cos(lonRad).toFloat()
        val sinLon = sin(lonRad).toFloat()
        val cosLat = cos(latRad).toFloat()
        val sinLat = sin(latRad).toFloat()
        val drawScale = sphereRadius * 0.965f

        val visible = ArrayList<MutableMarker>(countries.size)
        val sortedInputs = countries.distinctBy { it.code }.sortedBy { it.code }
        for (c in sortedInputs) {
            val rx = c.x * cosLon - c.z * sinLon
            val rz1 = c.x * sinLon + c.z * cosLon
            val ry = c.y * cosLat - rz1 * sinLat
            val rz = c.y * sinLat + rz1 * cosLat
            if (rz <= 0.06f) continue

            val baseX = centerX + rx * drawScale
            val baseY = centerY - ry * drawScale
            val depthFactor = rz.coerceIn(0f, 1f).pow(0.6f)
            val visibilityFade = ((rz - 0.06f) / 0.20f).coerceIn(0f, 1f)
            val isSelected = normalizedSelected != null && c.code == normalizedSelected
            val alpha = if (connected && !isSelected) visibilityFade * 0.82f else visibilityFade

            val rawDx = rx * 0.92f
            val rawDy = -ry * 0.92f - 0.56f
            val dirLen = hypot(rawDx, rawDy).coerceAtLeast(0.001f)
            val dirX = rawDx / dirLen
            val dirY = rawDy / dirLen

            val scaleBoost = if (isSelected) 1.08f else 1f
            val flagWidth = sphereRadius * (0.165f + 0.032f * depthFactor) * scaleBoost
            val flagHeight = flagWidth * 0.67f
            val poleLen = sphereRadius * (0.145f + 0.055f * depthFactor) * scaleBoost

            visible += MutableMarker(
                code = c.code,
                baseX = baseX,
                baseY = baseY,
                tipX = baseX + dirX * poleLen,
                tipY = baseY + dirY * poleLen,
                flagWidth = flagWidth,
                flagHeight = flagHeight,
                depthZ = rz,
                alpha = alpha,
                isSelected = isSelected,
            )
        }

        if (visible.isEmpty()) return emptyList()

        val minPoleLen = sphereRadius * 0.11f
        val maxPoleLen = sphereRadius * 0.30f

        fun clampMarker(m: MutableMarker) {
            var dx = m.tipX - m.baseX
            var dy = m.tipY - m.baseY
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)
            val clampedDist = dist.coerceIn(minPoleLen, maxPoleLen)
            if (dist != clampedDist) {
                dx = dx / dist * clampedDist
                dy = dy / dist * clampedDist
            }
            var nx = m.baseX + dx
            var ny = m.baseY + dy

            val margin = hypot(m.flagWidth * 0.5f, m.flagHeight * 0.5f) + 2f
            val allowedOuter = (outerRadius - margin).coerceAtLeast(sphereRadius * 0.45f)
            val ox = nx - centerX
            val oy = ny - centerY
            val od = hypot(ox, oy)
            if (od > allowedOuter && od > 0.001f) {
                nx = centerX + ox / od * allowedOuter
                ny = centerY + oy / od * allowedOuter
            }
            m.tipX = nx
            m.tipY = ny
        }

        visible.forEach(::clampMarker)

        repeat(4) {
            for (i in 0 until visible.size) {
                for (j in i + 1 until visible.size) {
                    val a = visible[i]
                    val b = visible[j]
                    val minW = ((a.flagWidth + b.flagWidth) * 0.5f) * 0.90f
                    val minH = ((a.flagHeight + b.flagHeight) * 0.5f) * 0.90f
                    val dx = b.tipX - a.tipX
                    val dy = b.tipY - a.tipY
                    if (abs(dx) < minW && abs(dy) < minH) {
                        val overlapX = minW - abs(dx)
                        val overlapY = minH - abs(dy)
                        val (px, py) = if (abs(dx) < 0.5f && abs(dy) < 0.5f) {
                            (if (i % 2 == 0) 1f else -1f) * overlapX * 0.35f to
                                (if (j % 2 == 0) -1f else 1f) * overlapY * 0.35f
                        } else if (overlapX < overlapY) {
                            (if (dx >= 0f) 1f else -1f) * overlapX * 0.36f to
                                (if (dy >= 0f) 0.12f else -0.12f) * overlapY
                        } else {
                            (if (dx >= 0f) 0.12f else -0.12f) * overlapX to
                                (if (dy >= 0f) 1f else -1f) * overlapY * 0.36f
                        }
                        if (a.isSelected && !b.isSelected) {
                            b.tipX += px * 1.4f
                            b.tipY += py * 1.4f
                        } else if (b.isSelected && !a.isSelected) {
                            a.tipX -= px * 1.4f
                            a.tipY -= py * 1.4f
                        } else {
                            a.tipX -= px * 0.7f
                            a.tipY -= py * 0.7f
                            b.tipX += px * 0.7f
                            b.tipY += py * 0.7f
                        }
                        clampMarker(a)
                        clampMarker(b)
                    }
                }
            }
        }

        return visible
            .map { m ->
                val dx = m.tipX - m.baseX
                val dy = m.tipY - m.baseY
                val upward = (-dy).coerceAtLeast(1f)
                val angleDeg = Math.toDegrees(atan2(dx.toDouble(), upward.toDouble())).toFloat()
                    .coerceIn(-18f, 18f)
                ProjectedGlobeFlag(
                    code = m.code,
                    baseX = m.baseX,
                    baseY = m.baseY,
                    tipX = m.tipX,
                    tipY = m.tipY,
                    flagWidth = m.flagWidth,
                    flagHeight = m.flagHeight,
                    rotationDeg = angleDeg,
                    depthZ = m.depthZ,
                    alpha = m.alpha,
                    isSelected = m.isSelected,
                )
            }
            .sortedWith(
                compareBy<ProjectedGlobeFlag> { it.isSelected }
                    .thenBy { it.depthZ }
                    .thenBy { it.code },
            )
    }

    fun hitTest(
        markers: List<ProjectedGlobeFlag>,
        tapX: Float,
        tapY: Float,
        extraPaddingPx: Float = 10f,
    ): String? {
        for (idx in markers.indices.reversed()) {
            val m = markers[idx]
            val halfW = m.flagWidth * 0.5f + extraPaddingPx
            val halfH = m.flagHeight * 0.5f + extraPaddingPx
            if (abs(tapX - m.tipX) <= halfW && abs(tapY - m.tipY) <= halfH) {
                return m.code
            }
            if (hypot(tapX - m.baseX, tapY - m.baseY) <= extraPaddingPx * 1.4f) {
                return m.code
            }
        }
        return null
    }
}
