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
    fun subscriptionInfo_usedIsUploadPlusDownload() {
        val info = SubscriptionInfo(uploadBytes = 10L, downloadBytes = 140L, totalBytes = 100L)
        assertEquals(150L, info.usedBytes)
        assertEquals(0L, info.remainingBytes)
        assertEquals(1f, info.usedFraction)
        assertEquals(0f, info.remainingFraction)
    }

    @Test
    fun subscriptionInfo_expiryUsesInclusiveBoundary() {
        val info = SubscriptionInfo(expiresAtMillis = 1_000L)
        assertFalse(info.isExpired(999L))
        assertTrue(info.isExpired(1_000L))
        assertTrue(info.isExpired(1_001L))
    }

    @Test
    fun subscriptionInfo_withoutQuotaStaysZero() {
        val info = SubscriptionInfo(uploadBytes = 5L, downloadBytes = 5L)
        assertFalse(info.hasQuota)
        assertEquals(0L, info.remainingBytes)
        assertEquals(0f, info.usedFraction)
        assertFalse(info.isExpired())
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
