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
