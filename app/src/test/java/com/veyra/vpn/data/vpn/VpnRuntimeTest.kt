package com.veyra.vpn.data.vpn

import com.veyra.vpn.domain.model.ErrorPresenter
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VpnRuntimeTest {

    private fun server(name: String = "Node") = Server(
        id = "id-$name",
        name = name,
        countryCode = "NL",
        city = "Amsterdam",
        protocol = ProxyProtocol.VLESS,
        latencyMs = 42,
        isHealthy = true,
    )

    @Before
    fun resetState() {
        VpnRuntime.disconnected()
    }

    @Test
    fun connecting_then_connected_carriesServerAndTimestamp() {
        val node = server()
        VpnRuntime.connecting(node)
        assertEquals(VpnPhase.CONNECTING, VpnRuntime.connection.value.phase)
        assertEquals(node, VpnRuntime.connection.value.server)

        VpnRuntime.connected(node)
        val connected = VpnRuntime.connection.value
        assertEquals(VpnPhase.CONNECTED, connected.phase)
        assertEquals(node, connected.server)
        assertNotNull(connected.connectedAtMillis)
    }

    @Test
    fun disconnecting_clearsErrorAndTraffic_then_disconnectedResetsEverything() {
        val node = server()
        VpnRuntime.connecting(node)
        VpnRuntime.connected(node)
        VpnRuntime.traffic(1_000L, 2_000L)
        VpnRuntime.error("Xray-core stopped unexpectedly.", node)

        VpnRuntime.disconnecting()
        val disconnecting = VpnRuntime.connection.value
        assertEquals(VpnPhase.DISCONNECTING, disconnecting.phase)
        assertEquals(0L, disconnecting.downloadBytesPerSecond)
        assertEquals(0L, disconnecting.uploadBytesPerSecond)
        assertNull(disconnecting.errorMessage)

        VpnRuntime.disconnected()
        val reset = VpnRuntime.connection.value
        assertEquals(VpnPhase.DISCONNECTED, reset.phase)
        assertNull(reset.server)
        assertNull(reset.errorMessage)
        assertNull(reset.connectedAtMillis)
        assertEquals(0L, reset.downloadBytesPerSecond)
    }

    @Test
    fun disconnecting_isNoOpFromDisconnected() {
        VpnRuntime.disconnecting()
        assertEquals(VpnPhase.DISCONNECTED, VpnRuntime.connection.value.phase)
    }

    @Test
    fun error_keepsServerAndRawMessage() {
        val node = server()
        VpnRuntime.connecting(node)
        VpnRuntime.error("config error: unknown transport 'kcpq'", node)
        val state = VpnRuntime.connection.value
        assertEquals(VpnPhase.ERROR, state.phase)
        assertEquals(node, state.server)
        assertEquals("config error: unknown transport 'kcpq'", state.errorMessage)
    }

    @Test
    fun error_setsCategoryFromRawMessage() {
        VpnRuntime.error("Xray-core stopped unexpectedly.")
        assertEquals(
            ErrorPresenter.classify("Xray-core stopped unexpectedly."),
            VpnRuntime.connection.value.errorCategory,
        )
        assertEquals(VpnErrorCategory.CORE_STOPPED, VpnRuntime.connection.value.errorCategory)

        VpnRuntime.error("VPN permission was not granted. Tap Connect and allow the system VPN request.")
        assertEquals(VpnErrorCategory.PERMISSION_DENIED, VpnRuntime.connection.value.errorCategory)
    }

    @Test
    fun regression_serviceDestroy_keepsErrorVisible() {
        // The "flashing error" bug: fail() -> stopSelf() -> onDestroy used to reset the
        // state to Disconnected ~1s after the error appeared, so the user could never read it.
        val node = server()
        VpnRuntime.connecting(node)
        VpnRuntime.error("Android refused to create the VPN interface.", node)

        VpnRuntime.onServiceDestroyed()

        val state = VpnRuntime.connection.value
        assertEquals(VpnPhase.ERROR, state.phase)
        assertEquals("Android refused to create the VPN interface.", state.errorMessage)
        assertEquals(node, state.server)
    }

    @Test
    fun serviceDestroy_resetsNonErrorPhases() {
        val node = server()
        VpnRuntime.connecting(node)
        VpnRuntime.onServiceDestroyed()
        assertEquals(VpnPhase.DISCONNECTED, VpnRuntime.connection.value.phase)

        VpnRuntime.connecting(node)
        VpnRuntime.connected(node)
        VpnRuntime.onServiceDestroyed()
        assertEquals(VpnPhase.DISCONNECTED, VpnRuntime.connection.value.phase)

        VpnRuntime.connecting(node)
        VpnRuntime.disconnecting()
        VpnRuntime.onServiceDestroyed()
        assertEquals(VpnPhase.DISCONNECTED, VpnRuntime.connection.value.phase)
    }

    @Test
    fun clearError_returnsToDisconnectedKeepingServer_onlyFromError() {
        val node = server()
        VpnRuntime.connecting(node)
        VpnRuntime.error("The connection attempt timed out.", node)

        VpnRuntime.clearError()
        val state = VpnRuntime.connection.value
        assertEquals(VpnPhase.DISCONNECTED, state.phase)
        assertNull(state.errorMessage)
        assertEquals(node, state.server)

        // Dismissing outside an Error state must not disturb the current state.
        VpnRuntime.connecting(node)
        VpnRuntime.clearError()
        assertEquals(VpnPhase.CONNECTING, VpnRuntime.connection.value.phase)
    }

    @Test
    fun error_withBlankMessageUsesFallback() {
        VpnRuntime.error("", null)
        assertEquals("The VPN could not start.", VpnRuntime.connection.value.errorMessage)
    }

    @Test
    fun traffic_isIgnoredWhenNotConnected_andNeverNegative() {
        VpnRuntime.connecting(server())
        VpnRuntime.traffic(-5L, -1L)
        assertEquals(0L, VpnRuntime.connection.value.downloadBytesPerSecond)

        VpnRuntime.connected(server())
        VpnRuntime.traffic(-5L, 700L)
        val state = VpnRuntime.connection.value
        assertEquals(0L, state.downloadBytesPerSecond)
        assertEquals(700L, state.uploadBytesPerSecond)
    }

    @Test
    fun phases_followTheDocumentedLifecycle() {
        val node = server()
        val order = mutableListOf<VpnPhase>()
        VpnRuntime.connecting(node); order += VpnRuntime.connection.value.phase
        VpnRuntime.connected(node); order += VpnRuntime.connection.value.phase
        VpnRuntime.disconnecting(); order += VpnRuntime.connection.value.phase
        VpnRuntime.disconnected(); order += VpnRuntime.connection.value.phase
        assertEquals(
            listOf(VpnPhase.CONNECTING, VpnPhase.CONNECTED, VpnPhase.DISCONNECTING, VpnPhase.DISCONNECTED),
            order,
        )
        assertTrue(VpnPhase.entries.contains(VpnPhase.ERROR))
    }
}
