package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnTogglePolicyTest {

    @Test
    fun `requests consent when disconnected or error and consent is required`() {
        assertTrue(VpnTogglePolicy.shouldPrepareConsent(VpnPhase.DISCONNECTED))
        assertTrue(VpnTogglePolicy.shouldPrepareConsent(VpnPhase.ERROR))
        assertEquals(
            VpnToggleAction.REQUEST_CONSENT,
            VpnTogglePolicy.decide(VpnPhase.DISCONNECTED, consentRequired = true),
        )
        assertEquals(
            VpnToggleAction.REQUEST_CONSENT,
            VpnTogglePolicy.decide(VpnPhase.ERROR, consentRequired = true),
        )
    }

    @Test
    fun `toggles directly when consent is already granted`() {
        assertEquals(
            VpnToggleAction.TOGGLE_CONNECTION,
            VpnTogglePolicy.decide(VpnPhase.DISCONNECTED, consentRequired = false),
        )
        assertEquals(
            VpnToggleAction.TOGGLE_CONNECTION,
            VpnTogglePolicy.decide(VpnPhase.ERROR, consentRequired = false),
        )
    }

    @Test
    fun `never requests consent when connected or transitioning`() {
        listOf(VpnPhase.CONNECTED, VpnPhase.CONNECTING, VpnPhase.DISCONNECTING).forEach { phase ->
            assertFalse(VpnTogglePolicy.shouldPrepareConsent(phase))
            assertEquals(
                VpnToggleAction.TOGGLE_CONNECTION,
                VpnTogglePolicy.decide(phase, consentRequired = true),
            )
            assertEquals(
                VpnToggleAction.TOGGLE_CONNECTION,
                VpnTogglePolicy.decide(phase, consentRequired = false),
            )
        }
    }
}
