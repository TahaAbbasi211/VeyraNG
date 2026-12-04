package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeConnectionPolicyTest {

    private fun server(id: String, name: String) = Server(
        id = id,
        name = name,
        countryCode = "DE",
        city = "edge.example.com",
        protocol = ProxyProtocol.VLESS,
        latencyMs = 45,
        isHealthy = true,
    )

    @Test
    fun `after error, switching selection targets and displays new server`() {
        val failedA = server("a", "Germany-A")
        val selectedB = server("b", "Netherlands-B")
        val errorState = VpnConnection(phase = VpnPhase.ERROR, server = failedA, errorMessage = "Timeout")

        assertEquals(selectedB, HomeConnectionPolicy.displayServer(errorState, selectedB))
        assertEquals(selectedB, HomeConnectionPolicy.connectTarget(errorState.phase, selectedB))
    }

    @Test
    fun `after error without switching, reconnects to current selected server`() {
        val failedA = server("a", "Germany-A")
        val errorState = VpnConnection(phase = VpnPhase.ERROR, server = failedA, errorMessage = "Timeout")

        assertEquals(failedA, HomeConnectionPolicy.displayServer(errorState, failedA))
        assertEquals(failedA, HomeConnectionPolicy.connectTarget(errorState.phase, failedA))
    }

    @Test
    fun `after error when servers are cleared, connectTarget is null`() {
        val failedA = server("a", "Germany-A")
        val errorState = VpnConnection(phase = VpnPhase.ERROR, server = failedA, errorMessage = "Timeout")

        assertNull(HomeConnectionPolicy.connectTarget(errorState.phase, selectedServer = null))
        assertEquals(failedA, HomeConnectionPolicy.displayServer(errorState, selectedServer = null))
    }

    @Test
    fun `while connected or busy, keeps displaying active server and returns null connectTarget`() {
        val activeA = server("a", "Germany-A")
        val selectedB = server("b", "Netherlands-B")

        listOf(VpnPhase.CONNECTED, VpnPhase.CONNECTING, VpnPhase.DISCONNECTING).forEach { phase ->
            val state = VpnConnection(phase = phase, server = activeA)
            assertEquals(activeA, HomeConnectionPolicy.displayServer(state, selectedB))
            assertNull(HomeConnectionPolicy.connectTarget(phase, selectedB))
        }
    }
}
