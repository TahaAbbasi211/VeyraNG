package com.veyra.vpn.data.repository

import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The in-app log is the only "log" the app keeps, so the privacy rule is checked here: it may
 * contain event types and server display names only — never share links, credentials,
 * subscription URLs or host/UUID strings that could identify a user's provider account.
 */
class LogRepositoryPrivacyTest {

    private lateinit var logs: LogRepositoryImpl

    @Before
    fun setUp() {
        logs = LogRepositoryImpl()
    }

    private fun server(name: String = "Amsterdam Edge") = Server(
        id = "e3b0c44298fc1c149afbf4c8996fb924",
        name = name,
        countryCode = "NL",
        city = "Amsterdam",
        protocol = ProxyProtocol.VLESS,
        latencyMs = null,
        isHealthy = true,
    )

    @Test
    fun `entries keep only event and display name`() {
        logs.record(LogEvent.CONNECTING, server().name)
        val entry = logs.entries.value.single()
        assertEquals(LogEvent.CONNECTING, entry.event)
        assertEquals("Amsterdam Edge", entry.serverName)
    }

    @Test
    fun `names produced by the parser never leak credentials into the log`() {
        val link = "vless://11111111-2222-3333-4444-555555555555@edge.example.com:8443?type=ws&security=tls#Amsterdam%20Edge"
        val parsed = com.veyra.vpn.data.subscription.ProxyLinkParser.parse(link)!!
        val stored = com.veyra.vpn.data.subscription.ProxyLinkParser.toServer(parsed)

        logs.record(LogEvent.CONNECTING, stored.name)
        val dumped = logs.entries.value.joinToString { it.toString() }
        assertFalse(dumped.contains("11111111-2222-3333-4444-555555555555"))
        assertFalse(dumped.contains("edge.example.com:8443?type"))
        assertEquals("Amsterdam Edge", logs.entries.value.single().serverName)
    }

    @Test
    fun `clear empties the log`() {
        logs.record(LogEvent.CONNECTED, server().name)
        logs.clear()
        assertTrue(logs.entries.value.isEmpty())
    }

    @Test
    fun `bounded memory log never grows past the cap`() {
        repeat(300) { logs.record(LogEvent.LATENCY_TESTED) }
        assertEquals(200, logs.entries.value.size)
    }
}
