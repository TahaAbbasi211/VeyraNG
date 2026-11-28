package com.veyra.vpn.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.AccountSession
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.VpnConnection
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.VpnController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val phase: VpnPhase = VpnPhase.DISCONNECTED,
    val server: Server? = null,
    val isAuto: Boolean = true,
    val latencyMs: Int? = null,
    val traffic: com.veyra.vpn.domain.model.TrafficInfo? = null,
    val downloadBytesPerSecond: Long = 0L,
    val uploadBytesPerSecond: Long = 0L,
    val speedHistory: List<Float> = List(28) { 0f },
    val errorMessage: String? = null,
    val errorCategory: VpnErrorCategory = VpnErrorCategory.OTHER,
)

class HomeViewModel(
    authRepository: AuthRepository,
    private val serverRepository: ServerRepository,
    private val vpnController: VpnController,
) : ViewModel() {

    private val speedHistory = MutableStateFlow(List(28) { 0f })

    private data class BaseState(
        val connection: VpnConnection,
        val server: Server?,
        val isAuto: Boolean,
        val session: AccountSession?,
        val history: List<Float>,
    )

    private val baseState = combine(
        authRepository.session,
        serverRepository.selectedServer,
        serverRepository.isAuto,
        vpnController.connection,
        speedHistory,
    ) { session, selectedServer, isAuto, connection, history ->
        BaseState(
            connection = connection,
            server = connection.server ?: selectedServer,
            isAuto = isAuto,
            session = session,
            history = history,
        )
    }

    val state: StateFlow<HomeUiState> = baseState
        .combine(speedHistory) { base, history ->
            HomeUiState(
                phase = base.connection.phase,
                server = base.server,
                isAuto = base.isAuto,
                latencyMs = base.server?.latencyMs,
                traffic = base.session?.traffic,
                downloadBytesPerSecond = base.connection.downloadBytesPerSecond,
                uploadBytesPerSecond = base.connection.uploadBytesPerSecond,
                speedHistory = history,
                errorMessage = base.connection.errorMessage,
                errorCategory = base.connection.errorCategory,
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            HomeUiState(),
        )

    init {
        viewModelScope.launch {
            vpnController.connection.collect { connection ->
                when (connection.phase) {
                    VpnPhase.CONNECTING -> {
                        speedHistory.value = List(28) { 0f }
                    }
                    VpnPhase.CONNECTED -> {
                        val normalized = (connection.downloadBytesPerSecond / 9_500_000f)
                            .coerceIn(0.05f, 1f)
                        speedHistory.update { current -> (current + normalized).takeLast(28) }
                    }
                    VpnPhase.DISCONNECTED, VpnPhase.ERROR -> {
                        speedHistory.value = List(28) { 0f }
                    }
                    VpnPhase.DISCONNECTING -> Unit
                }
            }
        }
    }

    fun toggleConnection() {
        when (vpnController.connection.value.phase) {
            VpnPhase.CONNECTED -> vpnController.disconnect()
            VpnPhase.DISCONNECTED, VpnPhase.ERROR -> {
                val server = vpnController.connection.value.server
                    ?: serverRepository.selectedServer.value
                if (server == null) {
                    vpnController.reportError("No server is selected. Add a subscription in Servers.")
                } else {
                    vpnController.connect(server)
                }
            }
            VpnPhase.CONNECTING, VpnPhase.DISCONNECTING -> Unit
        }
    }

    fun reportError(message: String) { vpnController.reportError(message) }

    fun clearError() { vpnController.clearError() }
}
