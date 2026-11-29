package com.veyra.vpn.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.SubscriptionInfo
import com.veyra.vpn.domain.model.VpnConnection
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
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
    val traffic: SubscriptionInfo? = null,
    val downloadBytesPerSecond: Long = 0L,
    val uploadBytesPerSecond: Long = 0L,
    val speedHistory: List<Float> = List(28) { 0f },
    val errorMessage: String? = null,
    val errorCategory: VpnErrorCategory = VpnErrorCategory.OTHER,
    val connectedAtMillis: Long? = null,
    val serversReady: Int = 0,
)

class HomeViewModel(
    private val serverRepository: ServerRepository,
    val vpnController: VpnController,
) : ViewModel() {

    private val speedHistory = MutableStateFlow(List(28) { 0f })

    private data class BaseState(
        val connection: VpnConnection,
        val server: Server?,
        val isAuto: Boolean,
        val info: SubscriptionInfo?,
        val serversReady: Int,
        val history: List<Float>,
    )

    private val baseState = combine(
        serverRepository.selectedServer,
        serverRepository.isAuto,
        vpnController.connection,
        serverRepository.subscriptionInfo,
        serverRepository.servers,
        speedHistory,
    ) { values ->
        val selectedServer = values[0] as com.veyra.vpn.domain.model.Server?
        val isAuto = values[1] as Boolean
        val connection = values[2] as com.veyra.vpn.domain.model.VpnConnection
        val info = values[3] as com.veyra.vpn.domain.model.SubscriptionInfo?
        val servers = values[4] as List<com.veyra.vpn.domain.model.Server>
        val history = values[5] as List<Float>
        BaseState(
            connection = connection,
            server = connection.server ?: selectedServer,
            isAuto = isAuto,
            info = info,
            serversReady = servers.count { it.unsupportedReason == null },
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
                traffic = base.info,
                downloadBytesPerSecond = base.connection.downloadBytesPerSecond,
                uploadBytesPerSecond = base.connection.uploadBytesPerSecond,
                speedHistory = history,
                errorMessage = base.connection.errorMessage,
                errorCategory = base.connection.errorCategory,
                connectedAtMillis = base.connection.connectedAtMillis,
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

    val isRefreshing: StateFlow<Boolean> = serverRepository.isImporting

    fun refreshSubscription() {
        viewModelScope.launch { serverRepository.refreshSubscription() }
    }

    fun clearError() { vpnController.clearError() }
}
