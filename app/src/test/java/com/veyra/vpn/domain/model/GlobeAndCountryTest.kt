package com.veyra.vpn.domain.model

import com.veyra.vpn.ui.home.GlobeMask
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobeAndCountryTest {

    // ---------- CountryDetect ----------

    @Test
    fun `server names with country keywords are detected`() {
        assertEquals("SE", CountryDetect.fromServerName("SWEDEN-Taha 4.88TB")?.code)
        assertEquals("NL", CountryDetect.fromServerName("Netherlands Edge")?.code)
        assertEquals("US", CountryDetect.fromServerName("USA - Dallas")?.code)
        assertEquals("DE", CountryDetect.fromServerName("Frankfurt 1")?.code)
        assertEquals("TR", CountryDetect.fromServerName("Istanbul-2")?.code)
    }

    @Test
    fun `unknown names return null and stay Other`() {
        assertNull(CountryDetect.fromServerName("node-17"))
        assertNull(CountryDetect.fromServerName(""))
    }

    @Test
    fun `flag emoji from iso code`() {
        assertEquals("\uD83C\uDDF8\uD83C\uDDEA", CountryDetect.flagEmoji("SE"))
        assertEquals("", CountryDetect.flagEmoji("ZZ"))
        assertEquals("", CountryDetect.flagEmoji("s1"))
        assertEquals("", CountryDetect.flagEmoji("S"))
    }

    @Test
    fun `byCode gives coordinates`() {
        val se = CountryDetect.byCode("SE")
        assertNotNull(se)
        assertTrue(se!!.lat > 55 && se.lat < 65)
        assertTrue(se.lon > 10 && se.lon < 20)
    }

    // ---------- GlobeGeometry ----------

    @Test
    fun `grid covers the full sphere`() {
        assertEquals(36, GlobeGeometry.ROWS)
        assertEquals(72, GlobeGeometry.COLS)
        assertEquals(-87.5, GlobeGeometry.latOf(35), 0.01)
        assertEquals(177.5, GlobeGeometry.lonOf(71), 0.01)
    }

    @Test
    fun `land exists in known places and water in known oceans`() {
        // Sweden ~ (60N, 15E) -> row (90-60)/5 = 6, col (15+180)/5 = 39
        assertTrue(GlobeGeometry.isLand(6, 39))
        // Mid-Atlantic ~ (30N, -40W) -> row 12, col 28: ocean
        assertFalse(GlobeGeometry.isLand(12, 28))
        // Antarctica present near -75
        assertTrue(GlobeGeometry.isLand(33, 36))
    }

    @Test
    fun `projection centers the requested country`() {
        // Centered on Sweden, Sweden's own point must project near (0, 0)
        val se = CountryDetect.byCode("SE")!!
        val (x, y) = GlobeGeometry.project(se.lat, se.lon, se.lat, se.lon)
        assertTrue("x=$x y=$y", Math.abs(x) < 0.01 && Math.abs(y) < 0.01)
        // The antipode of the center is never visible
        assertFalse(GlobeGeometry.isVisible(-60.0, -165.0, 60.0, 15.0))
    }

    @Test
    fun `visible dots exist and stay inside the unit circle`() {
        val dots = GlobeGeometry.visibleDots(20.0, 10.0)
        assertTrue(dots.isNotEmpty())
        dots.forEach { (lat, lon) ->
            val (x, y) = GlobeGeometry.project(lat, lon, 20.0, 10.0)
            assertTrue("x=$x y=$y outside sphere", x * x + y * y <= 1.0 + 1e-9)
        }
    }

    // ---------- 3D GlobeMask projection & highlight ----------

    @Test
    fun `3d rotation matches orthographic projection and visibility`() {
        val centerLat = 35.0
        val centerLon = 22.0
        val cosLon = cos(Math.toRadians(centerLon)).toFloat()
        val sinLon = sin(Math.toRadians(centerLon)).toFloat()
        val cosLat = cos(Math.toRadians(centerLat)).toFloat()
        val sinLat = sin(Math.toRadians(centerLat)).toFloat()

        val testPoints = listOf(
            60.1 to 15.0,
            51.1 to 10.4,
            39.8 to -98.6,
            -25.3 to 133.8,
            -35.0 to -158.0,
        )
        testPoints.forEach { (lat, lon) ->
            val v = GlobeMask.countryUnitVector(lat, lon)
            val lenSq = v[0] * v[0] + v[1] * v[1] + v[2] * v[2]
            assertEquals(1.0f, lenSq, 1e-4f)

            val rotated = GlobeMask.rotatePoint(v[0], v[1], v[2], cosLon, sinLon, cosLat, sinLat)
            val (gx, gy) = GlobeGeometry.project(lat, lon, centerLat, centerLon)
            val gVis = GlobeGeometry.isVisible(lat, lon, centerLat, centerLon)

            assertEquals(gx.toFloat(), rotated[0], 1e-4f)
            assertEquals(gy.toFloat(), rotated[1], 1e-4f)
            assertEquals(gVis, rotated[2] > 0f)
        }
    }

    @Test
    fun `3d dot cloud contains unit vectors and highlights Sweden`() {
        val cloud = GlobeMask.dotCloud()
        assertTrue(cloud.count > 200)
        val seVec = GlobeMask.countryUnitVector(60.1, 15.0)
        val highlightCos = cos(Math.toRadians(5.2)).toFloat()
        var swedenHits = 0
        for (i in 0 until cloud.count) {
            val lenSq = cloud.x[i] * cloud.x[i] + cloud.y[i] * cloud.y[i] + cloud.z[i] * cloud.z[i]
            assertTrue("Non-unit dot lenSq=$lenSq", abs(lenSq - 1f) < 1e-3f)
            val dot = cloud.x[i] * seVec[0] + cloud.y[i] * seVec[1] + cloud.z[i] * seVec[2]
            if (dot >= highlightCos) swedenHits++
        }
        assertTrue("Expected highlighted dots around Sweden, found $swedenHits", swedenHits > 0)
    }
}
