package com.veyra.vpn.data.vpn

import com.veyra.vpn.domain.model.ErrorPresenter
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.VpnConnection
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Process-wide state shared by the VpnService and the UI controller. */
object VpnRuntime {

    private val _connection = MutableStateFlow(VpnConnection())
    val connection: StateFlow<VpnConnection> = _connection.asStateFlow()

    fun connecting(server: Server) {
        _connection.value = VpnConnection(phase = VpnPhase.CONNECTING, server = server)
    }

    fun connected(server: Server) {
        _connection.value = VpnConnection(
            phase = VpnPhase.CONNECTED,
            server = server,
            connectedAtMillis = System.currentTimeMillis(),
        )
    }

    fun disconnecting() {
        _connection.update {
            if (it.phase == VpnPhase.DISCONNECTED) it else it.copy(
                phase = VpnPhase.DISCONNECTING,
                downloadBytesPerSecond = 0L,
                uploadBytesPerSecond = 0L,
                errorMessage = null,
            )
        }
    }

    fun disconnected() { _connection.value = VpnConnection() }

    /**
     * Called from VeyraVpnService.onDestroy. Everything resets to Disconnected EXCEPT an
     * Error: fail() stops the service right after reporting the failure, so resetting here
     * would wipe the message ~1 s after it appeared (the "flashing error" bug). A failure
     * must survive service death until the user dismisses it.
     */
    fun onServiceDestroyed() {
        if (_connection.value.phase != VpnPhase.ERROR) {
            _connection.value = VpnConnection()
        }
    }

    /** User dismissed the error card: back to a clean Disconnected state. */
    fun clearError() {
        _connection.update { current ->
            if (current.phase == VpnPhase.ERROR) {
                VpnConnection(server = current.server)
            } else {
                current
            }
        }
    }

    fun error(message: String, server: Server? = _connection.value.server) {
        _connection.value = VpnConnection(
            phase = VpnPhase.ERROR,
            server = server,
            errorMessage = message.ifBlank { "The VPN could not start." },
            errorCategory = ErrorPresenter.classify(message),
        )
    }

    fun traffic(downloadBytesPerSecond: Long, uploadBytesPerSecond: Long) {
        _connection.update {
            if (it.phase != VpnPhase.CONNECTED) it else it.copy(
                downloadBytesPerSecond = downloadBytesPerSecond.coerceAtLeast(0L),
                uploadBytesPerSecond = uploadBytesPerSecond.coerceAtLeast(0L),
            )
        }
    }
}
