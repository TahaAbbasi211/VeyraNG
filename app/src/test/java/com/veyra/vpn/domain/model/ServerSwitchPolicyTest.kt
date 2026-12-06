package com.veyra.vpn.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerSwitchPolicyTest {

    private fun server(
        id: String,
        name: String,
        countryCode: String,
        latencyMs: Int? = 50,
        rawLink: String = "vless://uuid@$countryCode.example.com:443#$name",
        unsupportedReason: String? = null,
    ) = Server(
        id = id,
        name = name,
        countryCode = countryCode,
        city = "$countryCode.example.com",
        protocol = ProxyProtocol.VLESS,
        latencyMs = latencyMs,
        isHealthy = unsupportedReason == null,
        rawLink = rawLink,
        host = "$countryCode.example.com",
        port = 443,
        unsupportedReason = unsupportedReason,
    )

    @Test
    fun `switching from Netherlands to Belgium while connected triggers live switch`() {
        val netherlands = server(id = "nl-1", name = "🇳🇱 Netherlands", countryCode = "NL", latencyMs = 80)
        val belgium = server(id = "be-1", name = "🇧🇪 Belgium", countryCode = "BE", latencyMs = 60)
        val connected = VpnConnection(phase = VpnPhase.CONNECTED, server = netherlands, connectedAtMillis = 1_000L)

        assertTrue(ServerSwitchPolicy.shouldSwitch(connected, belgium))
        assertTrue(ServerSwitchPolicy.canAcceptConnect(connected, belgium))
    }

    @Test
    fun `switching server while still connecting overrides target immediately`() {
        val netherlands = server(id = "nl-1", name = "Netherlands", countryCode = "NL")
        val belgium = server(id = "be-1", name = "Belgium", countryCode = "BE")
        val connecting = VpnConnection(phase = VpnPhase.CONNECTING, server = netherlands)

        assertTrue(ServerSwitchPolicy.shouldSwitch(connecting, belgium))
        assertTrue(ServerSwitchPolicy.canAcceptConnect(connecting, belgium))
    }

    @Test
    fun `tapping the currently active server while connected or connecting is a no-op`() {
        val netherlands = server(id = "nl-1", name = "Netherlands", countryCode = "NL")
        val connected = VpnConnection(phase = VpnPhase.CONNECTED, server = netherlands)
        val connecting = VpnConnection(phase = VpnPhase.CONNECTING, server = netherlands)

        assertFalse(ServerSwitchPolicy.shouldSwitch(connected, netherlands))
        assertFalse(ServerSwitchPolicy.canAcceptConnect(connected, netherlands))
        assertFalse(ServerSwitchPolicy.shouldSwitch(connecting, netherlands))
        assertFalse(ServerSwitchPolicy.canAcceptConnect(connecting, netherlands))
    }

    @Test
    fun `disconnected and error states do not auto-switch on server selection but allow explicit connect`() {
        val belgium = server(id = "be-1", name = "Belgium", countryCode = "BE")
        val disconnected = VpnConnection(phase = VpnPhase.DISCONNECTED)
        val error = VpnConnection(phase = VpnPhase.ERROR, errorMessage = "Timeout")

        assertFalse(ServerSwitchPolicy.shouldSwitch(disconnected, belgium))
        assertTrue(ServerSwitchPolicy.canAcceptConnect(disconnected, belgium))
        assertFalse(ServerSwitchPolicy.shouldSwitch(error, belgium))
        assertTrue(ServerSwitchPolicy.canAcceptConnect(error, belgium))
    }

    @Test
    fun `disconnecting blocks both auto-switch and connect until teardown finishes`() {
        val netherlands = server(id = "nl-1", name = "Netherlands", countryCode = "NL")
        val belgium = server(id = "be-1", name = "Belgium", countryCode = "BE")
        val disconnecting = VpnConnection(phase = VpnPhase.DISCONNECTING, server = netherlands)

        assertFalse(ServerSwitchPolicy.shouldSwitch(disconnecting, belgium))
        assertFalse(ServerSwitchPolicy.canAcceptConnect(disconnecting, belgium))
    }

    @Test
    fun `null or unsupported target never triggers switch`() {
        val netherlands = server(id = "nl-1", name = "Netherlands", countryCode = "NL")
        val tuic = server(
            id = "tuic-1",
            name = "Unsupported",
            countryCode = "DE",
            unsupportedReason = "TUIC is not supported",
        )
        val connected = VpnConnection(phase = VpnPhase.CONNECTED, server = netherlands)

        assertFalse(ServerSwitchPolicy.shouldSwitch(connected, null))
        assertFalse(ServerSwitchPolicy.shouldSwitch(connected, tuic))
    }

    @Test
    fun `isSameServer checks null, id, and rawLink`() {
        val a1 = server(id = "nl-1", name = "NL", countryCode = "NL", rawLink = "vless://1@a:443#NL")
        val a1SameIdDiffLink = server(id = "nl-1", name = "NL", countryCode = "NL", rawLink = "vless://2@a:443#NL")
        val a1BlankLink = server(id = "nl-1", name = "NL", countryCode = "NL", rawLink = "")
        val b = server(id = "be-1", name = "BE", countryCode = "BE", rawLink = "vless://1@b:443#BE")

        assertFalse(ServerSwitchPolicy.isSameServer(null, a1))
        assertFalse(ServerSwitchPolicy.isSameServer(a1, null))
        assertFalse(ServerSwitchPolicy.isSameServer(a1, b))
        assertFalse(ServerSwitchPolicy.isSameServer(a1, a1SameIdDiffLink))
        assertTrue(ServerSwitchPolicy.isSameServer(a1, a1.copy()))
        assertTrue(ServerSwitchPolicy.isSameServer(a1, a1BlankLink))
    }

    @Test
    fun `auto-select switches only when best server differs from active server`() {
        val netherlands = server(id = "nl-1", name = "Netherlands", countryCode = "NL", latencyMs = 120)
        val belgiumBest = server(id = "be-1", name = "Belgium", countryCode = "BE", latencyMs = 35)
        val servers = listOf(netherlands, belgiumBest)
        val best = ServerSelector.bestServer(servers)

        val connectedOnNl = VpnConnection(phase = VpnPhase.CONNECTED, server = netherlands)
        assertTrue(ServerSwitchPolicy.shouldSwitch(connectedOnNl, best))

        val connectedOnBest = VpnConnection(phase = VpnPhase.CONNECTED, server = belgiumBest)
        assertFalse(ServerSwitchPolicy.shouldSwitch(connectedOnBest, best))
    }
}
