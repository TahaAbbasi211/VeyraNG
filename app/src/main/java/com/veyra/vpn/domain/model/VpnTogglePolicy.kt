package com.veyra.vpn.domain.model

enum class VpnToggleAction {
    REQUEST_CONSENT,
    TOGGLE_CONNECTION,
}

/**
 * Pure policy deciding whether tapping connect/disconnect must prompt for Android VPN consent
 * (`VpnService.prepare`) before toggling the VPN service.
 */
object VpnTogglePolicy {

    fun shouldPrepareConsent(phase: VpnPhase): Boolean =
        phase == VpnPhase.DISCONNECTED || phase == VpnPhase.ERROR

    fun decide(phase: VpnPhase, consentRequired: Boolean): VpnToggleAction =
        if (shouldPrepareConsent(phase) && consentRequired) {
            VpnToggleAction.REQUEST_CONSENT
        } else {
            VpnToggleAction.TOGGLE_CONNECTION
        }
}
