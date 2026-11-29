package com.veyra.vpn.domain.model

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
}
