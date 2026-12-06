package com.veyra.vpn.data.repository

import android.content.Context
import com.veyra.vpn.data.vpn.VpnRuntime
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerSwitchPolicy
import com.veyra.vpn.domain.model.VpnConnection
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.domain.repository.LogRepository
import com.veyra.vpn.domain.repository.VpnController
import com.veyra.vpn.service.VeyraVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VpnControllerImpl(
    context: Context,
    private val logs: LogRepository,
    scope: CoroutineScope,
) : VpnController {

    private val appContext = context.applicationContext

    override val connection: StateFlow<VpnConnection> = VpnRuntime.connection

    init {
        scope.launch {
            var previous = VpnPhase.DISCONNECTED
            var previousServerId: String? = null
            VpnRuntime.connection.collect { state ->
                when {
                    state.phase == VpnPhase.CONNECTED &&
                        (previous != VpnPhase.CONNECTED || previousServerId != state.server?.id) ->
                        logs.record(LogEvent.CONNECTED, state.server?.name)
                    state.phase == VpnPhase.DISCONNECTED &&
                        (previous == VpnPhase.CONNECTED || previous == VpnPhase.DISCONNECTING) ->
                        logs.record(LogEvent.DISCONNECTED)
                    state.phase == VpnPhase.ERROR && previous == VpnPhase.CONNECTED ->
                        logs.record(LogEvent.DISCONNECTED, state.server?.name)
                }
                previous = state.phase
                previousServerId = state.server?.id
            }
        }
    }

    override fun connect(server: Server) {
        val current = VpnRuntime.connection.value
        if (!ServerSwitchPolicy.canAcceptConnect(current, server)) {
            return
        }
        VpnRuntime.connecting(server)
        logs.record(LogEvent.CONNECTING, server.name)
        try {
            VeyraVpnService.connect(appContext, server)
        } catch (error: Throwable) {
            val message = error.message?.takeIf { it.isNotBlank() }
                ?: "Android could not start the VPN service (${error.javaClass.simpleName})."
            VpnRuntime.error(message, server)
        }
    }

    override fun disconnect() {
        val phase = VpnRuntime.connection.value.phase
        if (phase == VpnPhase.DISCONNECTED || phase == VpnPhase.DISCONNECTING) return
        VpnRuntime.disconnecting()
        try {
            VeyraVpnService.disconnect(appContext)
        } catch (error: Throwable) {
            VpnRuntime.error(
                error.message?.takeIf { it.isNotBlank() } ?: "The VPN service could not be stopped.",
                VpnRuntime.connection.value.server,
            )
        }
    }

    override fun reportError(message: String) {
        VpnRuntime.error(message, VpnRuntime.connection.value.server)
    }

    override fun clearError() {
        VpnRuntime.clearError()
    }
}
