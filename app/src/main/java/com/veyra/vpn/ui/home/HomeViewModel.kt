package com.veyra.vpn.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.HomeConnectionPolicy
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerSelector
import com.veyra.vpn.domain.model.ServerSwitchPolicy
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
    val availableCountryCodes: List<String> = emptyList(),
    val sessionBytes: Long = 0,
)

class HomeViewModel(
    private val serverRepository: ServerRepository,
    val vpnController: VpnController,
) : ViewModel() {

    private val speedHistory = MutableStateFlow(List(28) { 0f })
    private val sessionBytes = MutableStateFlow(0L)

    private data class BaseState(
        val connection: VpnConnection,
        val server: Server?,
        val isAuto: Boolean,
        val info: SubscriptionInfo?,
        val serversReady: Int,
        val availableCountryCodes: List<String>,
    )

    private val baseState = combine(
        serverRepository.selectedServer,
        serverRepository.isAuto,
        vpnController.connection,
        serverRepository.subscriptionInfo,
        serverRepository.servers,
    ) { selectedServer, isAuto, connection, info, servers ->
        val usableServers = servers.filter { it.unsupportedReason == null }
        val countryCodes = usableServers.asSequence()
            .map { CountryResolver.effectiveCode(it.countryCode, it.name) }
            .filter { CountryResolver.byCode(it) != null }
            .distinct()
            .toList()
        BaseState(
            connection = connection,
            server = HomeConnectionPolicy.displayServer(connection, selectedServer),
            isAuto = isAuto,
            info = info,
            serversReady = usableServers.size,
            availableCountryCodes = countryCodes,
        )
    }

    val state: StateFlow<HomeUiState> = combine(
        baseState,
        speedHistory,
        sessionBytes,
    ) { base, history, bytes ->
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
            serversReady = base.serversReady,
            availableCountryCodes = base.availableCountryCodes,
            sessionBytes = bytes,
        )
    }.stateIn(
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
                        sessionBytes.value = 0L
                    }
                    VpnPhase.CONNECTED -> {
                        val tick = connection.downloadBytesPerSecond + connection.uploadBytesPerSecond
                        if (tick > 0) sessionBytes.value += tick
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
                val server = HomeConnectionPolicy.connectTarget(
                    vpnController.connection.value.phase,
                    serverRepository.selectedServer.value,
                )
                if (server == null) {
                    vpnController.reportError("No server is selected. Add a subscription in Servers.")
                } else {
                    vpnController.connect(server)
                }
            }
            VpnPhase.CONNECTING, VpnPhase.DISCONNECTING -> Unit
        }
    }

    fun selectCountry(countryCode: String) {
        val normalized = CountryResolver.byCode(countryCode)?.code ?: return
        val usableInCountry = serverRepository.servers.value.filter { server ->
            server.unsupportedReason == null &&
                CountryResolver.effectiveCode(server.countryCode, server.name) == normalized
        }
        val target = ServerSelector.bestServer(usableInCountry) ?: return
        serverRepository.selectServer(target.id)
        if (ServerSwitchPolicy.shouldSwitch(vpnController.connection.value, target)) {
            vpnController.connect(target)
        }
    }

    fun reportError(message: String) { vpnController.reportError(message) }

    val isRefreshing: StateFlow<Boolean> = serverRepository.isImporting

    fun refreshSubscription() {
        viewModelScope.launch { serverRepository.refreshSubscription() }
    }

    fun clearError() { vpnController.clearError() }
}
