package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private fun server(id: String, latency: Int?, healthy: Boolean = true) = Server(
        id = id,
        name = id,
        countryCode = "NL",
        city = "Amsterdam",
        protocol = ProxyProtocol.VLESS,
        latencyMs = latency,
        isHealthy = healthy,
    )

    @Test
    fun traffic_remainingNeverGoesNegative() {
        val traffic = TrafficInfo(totalBytes = 100L, usedBytes = 150L, expiresAtMillis = 10L)
        assertEquals(0L, traffic.remainingBytes)
        assertEquals(1f, traffic.usedFraction)
        assertEquals(0f, traffic.remainingFraction)
    }

    @Test
    fun traffic_expiryUsesInclusiveBoundary() {
        val traffic = TrafficInfo(totalBytes = 100L, usedBytes = 20L, expiresAtMillis = 1_000L)
        assertFalse(traffic.isExpired(999L))
        assertTrue(traffic.isExpired(1_000L))
        assertTrue(traffic.isExpired(1_001L))
    }

    @Test
    fun accountSession_usesTrafficExpiry() {
        val session = AccountSession(
            codeMasked = "VEYR••••2026",
            deviceId = "device",
            activatedAtMillis = 0L,
            plan = PlanType.COMMUNITY,
            traffic = TrafficInfo(100L, 10L, 5_000L),
        )
        assertFalse(session.isExpired(4_999L))
        assertTrue(session.isExpired(5_000L))
    }

    @Test
    fun bestServer_prefersHealthyLowestLatency() {
        val servers = listOf(
            server("slow", 180),
            server("fast", 42),
            server("unhealthy-fast", 5, healthy = false),
            server("unknown", null),
        )
        assertEquals("fast", ServerSelector.bestServer(servers)?.id)
    }

    @Test
    fun bestServer_fallsBackWhenNothingIsHealthy() {
        val servers = listOf(
            server("first", 300, healthy = false),
            server("second", 20, healthy = false),
        )
        assertEquals("first", ServerSelector.bestServer(servers)?.id)
    }

    @Test
    fun bestServer_skipsUnsupportedServers() {
        val unsupported = server("bad", 10).copy(unsupportedReason = "Unsupported plugin")
        assertNull(ServerSelector.bestServer(listOf(unsupported)))
    }

    @Test
    fun bestServer_isNullForEmptyList() {
        assertNull(ServerSelector.bestServer(emptyList()))
    }
}
