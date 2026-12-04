package com.veyra.vpn.domain.model

/**
 * Pure server-selection policy for Home display and connect attempts.
 *
 * While a tunnel is active or transitioning (`CONNECTED`, `CONNECTING`, `DISCONNECTING`), the
 * tunnel's current server takes precedence. While `DISCONNECTED` or in `ERROR`, the repository's
 * current `selectedServer` takes precedence so switching servers after a failure updates Home
 * and reconnects to the newly chosen server.
 */
object HomeConnectionPolicy {

    fun displayServer(connection: VpnConnection, selectedServer: Server?): Server? =
        when (connection.phase) {
            VpnPhase.CONNECTED, VpnPhase.CONNECTING, VpnPhase.DISCONNECTING ->
                connection.server ?: selectedServer
            VpnPhase.DISCONNECTED, VpnPhase.ERROR ->
                selectedServer ?: connection.server
        }

    fun connectTarget(phase: VpnPhase, selectedServer: Server?): Server? =
        when (phase) {
            VpnPhase.DISCONNECTED, VpnPhase.ERROR -> selectedServer
            VpnPhase.CONNECTED, VpnPhase.CONNECTING, VpnPhase.DISCONNECTING -> null
        }
}
