package com.veyra.vpn.ui.common

import com.veyra.vpn.R
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun formatNumber_groupsThousands() {
        assertEquals("1,234,567", formatNumber(1_234_567L, persianDigits = false))
        assertEquals("0", formatNumber(0L, persianDigits = false))
    }

    @Test
    fun formatNumber_localizesDigitsWithoutChangingGrouping() {
        assertEquals("۱,۲۳۴", formatNumber(1_234L, persianDigits = true))
    }

    @Test
    fun formatData_usesReadableUnits() {
        assertEquals("0", formatData(0L, false).value)
        assertEquals(R.string.unit_bytes, formatData(1023L, false).unitRes)
        assertEquals("1", formatData(1024L, false).value)
        assertEquals(R.string.unit_kb, formatData(1024L, false).unitRes)
        assertEquals("1.5", formatData(1536L, false).value)
        assertEquals(R.string.unit_kb, formatData(1536L, false).unitRes)
        assertEquals("1", formatData(1024L * 1024L, false).value)
        assertEquals(R.string.unit_mb, formatData(1024L * 1024L, false).unitRes)
        assertEquals(R.string.unit_gb, formatData(1024L * 1024L * 1024L, false).unitRes)
    }

    @Test
    fun formatData_neverReturnsNegativeValues() {
        assertEquals("0", formatData(-5L, false).value)
    }

    @Test
    fun formatPercent_roundsAndClamps() {
        assertEquals("50", formatPercent(0.5f, false))
        assertEquals("33", formatPercent(0.333f, false))
        assertEquals("100", formatPercent(4f, false))
        assertEquals("۰", formatPercent(0f, true))
    }

    @Test
    fun localizeDigits_mapsDecimalSeparator() {
        assertEquals("۱۲٫۵", localizeDigits("12.5", true))
        assertEquals("12.5", localizeDigits("12.5", false))
    }
}
