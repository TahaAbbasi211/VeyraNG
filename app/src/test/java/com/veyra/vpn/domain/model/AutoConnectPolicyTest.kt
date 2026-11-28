package com.veyra.vpn.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoConnectPolicyTest {

    @Test
    fun `connects only when everything aligns`() {
        assertTrue(
            AutoConnectPolicy.shouldAutoConnect(
                prefEnabled = true,
                phase = VpnPhase.DISCONNECTED,
                hasServer = true,
                permissionGranted = true,
            ),
        )
    }

    @Test
    fun `does not connect when pref off, no server, no permission or already busy`() {
        assertFalse(
            AutoConnectPolicy.shouldAutoConnect(false, VpnPhase.DISCONNECTED, true, true),
        )
        assertFalse(
            AutoConnectPolicy.shouldAutoConnect(true, VpnPhase.DISCONNECTED, false, true),
        )
        assertFalse(
            AutoConnectPolicy.shouldAutoConnect(true, VpnPhase.DISCONNECTED, true, false),
        )
        VpnPhase.entries.filter { it != VpnPhase.DISCONNECTED }.forEach { phase ->
            assertFalse(
                "phase $phase must not auto-connect",
                AutoConnectPolicy.shouldAutoConnect(true, phase, true, true),
            )
        }
    }
}
