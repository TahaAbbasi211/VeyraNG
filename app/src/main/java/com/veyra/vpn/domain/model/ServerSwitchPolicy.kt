package com.veyra.vpn.domain.model

/**
 * Pure policy governing when selecting another server (or Auto-select) should immediately
 * re-target the active VPN connection without requiring a manual disconnect/reconnect cycle.
 */
object ServerSwitchPolicy {

    fun isSameServer(current: Server?, target: Server?): Boolean {
        if (current == null || target == null) return false
        if (current.id != target.id) return false
        return current.rawLink.isEmpty() || target.rawLink.isEmpty() || current.rawLink == target.rawLink
    }

    fun shouldSwitch(connection: VpnConnection, target: Server?): Boolean {
        if (target == null || target.unsupportedReason != null) return false
        return when (connection.phase) {
            VpnPhase.CONNECTED, VpnPhase.CONNECTING -> !isSameServer(connection.server, target)
            VpnPhase.DISCONNECTED, VpnPhase.DISCONNECTING, VpnPhase.ERROR -> false
        }
    }

    fun canAcceptConnect(connection: VpnConnection, target: Server): Boolean =
        when (connection.phase) {
            VpnPhase.DISCONNECTED, VpnPhase.ERROR -> true
            VpnPhase.CONNECTED, VpnPhase.CONNECTING -> !isSameServer(connection.server, target)
            VpnPhase.DISCONNECTING -> false
        }
}
