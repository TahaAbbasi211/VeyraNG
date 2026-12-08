package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class GlobeMarkerLayoutTest {

    private fun inputs(vararg codes: String): List<GlobeCountryInput> =
        codes.mapNotNull { GlobeCountryInput.fromCode(it) }

    @Test
    fun `back hemisphere countries are culled and front hemisphere countries appear`() {
        val visible = GlobeMarkerLayout.layout(
            countries = inputs("DE", "JP", "NL", "AU"),
            selectedCode = "DE",
            centerX = 400f,
            centerY = 400f,
            sphereRadius = 320f,
            outerRadius = 380f,
            camLonDeg = 10f,
            camLatDeg = 48f,
            connected = false,
        )
        val codes = visible.map { it.code }.toSet()
        assertTrue("Expected DE visible", "DE" in codes)
        assertTrue("Expected NL visible", "NL" in codes)
        assertFalse("Expected AU culled on back hemisphere", "AU" in codes)
    }

    @Test
    fun `selected country is always sorted last for foreground drawing`() {
        val visible = GlobeMarkerLayout.layout(
            countries = inputs("DE", "NL", "TR", "GB", "US"),
            selectedCode = "GB",
            centerX = 400f,
            centerY = 400f,
            sphereRadius = 320f,
            outerRadius = 380f,
            camLonDeg = 10f,
            camLatDeg = 48f,
            connected = false,
        )
        assertTrue(visible.isNotEmpty())
        assertEquals("GB", visible.last().code)
        assertTrue(visible.last().isSelected)
    }

    @Test
    fun `dense European cluster fans out cleanly and stays inside outer radius`() {
        val centerX = 400f
        val centerY = 400f
        val outerR = 370f
        val visible = GlobeMarkerLayout.layout(
            countries = inputs("DE", "NL", "BE", "FR", "GB", "IT", "AL", "TR", "BG", "FI"),
            selectedCode = "DE",
            centerX = centerX,
            centerY = centerY,
            sphereRadius = 320f,
            outerRadius = outerR,
            camLonDeg = 12f,
            camLatDeg = 48f,
            connected = false,
        )
        assertTrue(visible.size >= 8)
        visible.forEach { marker ->
            val halfDiag = hypot(marker.flagWidth * 0.5f, marker.flagHeight * 0.5f)
            val distFromCenter = hypot(marker.tipX - centerX, marker.tipY - centerY)
            assertTrue("Marker ${marker.code} exceeded outer radius", distFromCenter + halfDiag <= outerR + 2f)
            assertTrue("Rotation out of bounds: ${marker.rotationDeg}", marker.rotationDeg in -18f..18f)
        }
        val be = visible.first { it.code == "BE" }
        val nl = visible.first { it.code == "NL" }
        val tipSeparation = hypot(be.tipX - nl.tipX, be.tipY - nl.tipY)
        assertTrue("Expected BE and NL flags fanned apart, separation=$tipSeparation", tipSeparation > 12f)
    }

    @Test
    fun `hitTest selects matching flag and prefers foreground selected marker`() {
        val visible = GlobeMarkerLayout.layout(
            countries = inputs("DE", "NL", "BE", "TR"),
            selectedCode = "DE",
            centerX = 400f,
            centerY = 400f,
            sphereRadius = 320f,
            outerRadius = 380f,
            camLonDeg = 12f,
            camLatDeg = 48f,
            connected = false,
        )
        val tr = visible.first { it.code == "TR" }
        val de = visible.first { it.code == "DE" }
        assertEquals("TR", GlobeMarkerLayout.hitTest(visible, tr.tipX, tr.tipY))
        assertEquals("DE", GlobeMarkerLayout.hitTest(visible, de.tipX, de.tipY))
        assertNotNull(GlobeMarkerLayout.hitTest(visible, tr.baseX, tr.baseY))
        assertNull(GlobeMarkerLayout.hitTest(visible, 10f, 10f))
    }
}
