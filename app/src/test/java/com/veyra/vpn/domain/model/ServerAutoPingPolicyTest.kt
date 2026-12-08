package com.veyra.vpn.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerAutoPingPolicyTest {

    private fun server(
        id: String,
        protocol: ProxyProtocol = ProxyProtocol.VLESS,
        latencyMs: Int? = null,
        isHealthy: Boolean = true,
        unsupportedReason: String? = null,
    ) = Server(
        id = id,
        name = "Node-$id",
        countryCode = "DE",
        city = "de.example.com",
        protocol = protocol,
        latencyMs = latencyMs,
        isHealthy = isHealthy,
        host = "de.example.com",
        port = 443,
        unsupportedReason = unsupportedReason,
    )

    @Test
    fun `first visit triggers auto-test when at least one testable server exists`() {
        val servers = listOf(server("1"))
        assertTrue(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = servers,
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = null,
                nowMillis = 10_000L,
            ),
        )
    }

    @Test
    fun `respects cooldown when all testable servers were already measured`() {
        val tested = listOf(server("1", latencyMs = 45), server("2", latencyMs = null, isHealthy = false))
        assertFalse(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = tested,
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = 10_000L,
                nowMillis = 25_000L,
            ),
        )
        assertTrue(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = tested,
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = 10_000L,
                nowMillis = 40_000L,
            ),
        )
    }

    @Test
    fun `untested healthy server bypasses cooldown`() {
        val mixed = listOf(server("1", latencyMs = 50), server("2", latencyMs = null, isHealthy = true))
        assertTrue(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = mixed,
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = 10_000L,
                nowMillis = 11_000L,
            ),
        )
    }

    @Test
    fun `skips when testing, importing, empty, wireguard-only, or unsupported-only`() {
        val vless = listOf(server("1"))
        assertFalse(ServerAutoPingPolicy.shouldAutoTest(vless, isTesting = true, isImporting = false, lastCompletedAtMillis = null, nowMillis = 1L))
        assertFalse(ServerAutoPingPolicy.shouldAutoTest(vless, isTesting = false, isImporting = true, lastCompletedAtMillis = null, nowMillis = 1L))
        assertFalse(ServerAutoPingPolicy.shouldAutoTest(emptyList(), isTesting = false, isImporting = false, lastCompletedAtMillis = null, nowMillis = 1L))
        assertFalse(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = listOf(server("wg", protocol = ProxyProtocol.WIREGUARD)),
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = null,
                nowMillis = 1L,
            ),
        )
        assertFalse(
            ServerAutoPingPolicy.shouldAutoTest(
                servers = listOf(server("tuic", protocol = ProxyProtocol.TUIC, unsupportedReason = "No TUIC")),
                isTesting = false,
                isImporting = false,
                lastCompletedAtMillis = null,
                nowMillis = 1L,
            ),
        )
    }
}
