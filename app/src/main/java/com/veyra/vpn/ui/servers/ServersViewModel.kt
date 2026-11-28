package com.veyra.vpn.ui.servers

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.SubscriptionImportResult
import com.veyra.vpn.ui.common.countryNameRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ServerGroup(
    val countryCode: String,
    val servers: List<Server>,
)

data class ServersUiState(
    val groups: List<ServerGroup> = emptyList(),
    val totalCount: Int = 0,
    val totalServerCount: Int = 0,
    val isAuto: Boolean = true,
    val selectedServerId: String? = null,
    val query: String = "",
    val isTesting: Boolean = false,
    val subscriptionUrl: String? = null,
    val isImporting: Boolean = false,
    val importError: String? = null,
)

@SuppressLint("StaticFieldLeak") // Koin supplies the application context.
class ServersViewModel(
    private val serverRepository: ServerRepository,
    private val context: Context,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val messagesChannel = Channel<String>(Channel.BUFFERED)
    val messages = messagesChannel.receiveAsFlow()

    private data class BaseState(
        val groups: List<ServerGroup>,
        val totalCount: Int,
        val totalServerCount: Int,
        val isAuto: Boolean,
        val selectedServerId: String?,
        val query: String,
        val isTesting: Boolean,
    )

    private data class SubscriptionState(
        val url: String?,
        val importing: Boolean,
        val error: String?,
    )

    private val baseState = combine(
        serverRepository.servers,
        query,
        serverRepository.selectedServer,
        serverRepository.isAuto,
        serverRepository.isTesting,
    ) { servers, currentQuery, selectedServer, isAuto, isTesting ->
        val trimmed = currentQuery.trim()
        val filtered = if (trimmed.isEmpty()) {
            servers
        } else {
            servers.filter { server ->
                val countryName = context.getString(countryNameRes(server.countryCode))
                server.name.contains(trimmed, ignoreCase = true) ||
                    server.city.contains(trimmed, ignoreCase = true) ||
                    server.host.contains(trimmed, ignoreCase = true) ||
                    server.countryCode.contains(trimmed, ignoreCase = true) ||
                    server.protocol.name.contains(trimmed, ignoreCase = true) ||
                    countryName.contains(trimmed, ignoreCase = true)
            }
        }
        val groups = filtered
            .groupBy { it.countryCode }
            .map { (countryCode, countryServers) ->
                ServerGroup(
                    countryCode = countryCode,
                    servers = countryServers.sortedWith(
                        compareBy<Server> { it.latencyMs ?: Int.MAX_VALUE }.thenBy { it.name },
                    ),
                )
            }
            .sortedWith(
                compareBy<ServerGroup> { group ->
                    group.servers.minOfOrNull { it.latencyMs ?: Int.MAX_VALUE } ?: Int.MAX_VALUE
                }.thenBy { it.countryCode },
            )
        BaseState(
            groups = groups,
            totalCount = filtered.size,
            totalServerCount = servers.size,
            isAuto = isAuto,
            selectedServerId = if (isAuto) null else selectedServer?.id,
            query = currentQuery,
            isTesting = isTesting,
        )
    }

    private val subscriptionState = combine(
        serverRepository.subscriptionUrl,
        serverRepository.isImporting,
        serverRepository.importError,
    ) { url, importing, error ->
        SubscriptionState(url, importing, error)
    }

    val state: StateFlow<ServersUiState> = combine(baseState, subscriptionState) { base, subscription ->
        ServersUiState(
            groups = base.groups,
            totalCount = base.totalCount,
            totalServerCount = base.totalServerCount,
            isAuto = base.isAuto,
            selectedServerId = base.selectedServerId,
            query = base.query,
            isTesting = base.isTesting,
            subscriptionUrl = subscription.url,
            isImporting = subscription.importing,
            importError = subscription.error,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ServersUiState(),
    )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun selectServer(serverId: String) {
        serverRepository.selectServer(serverId)
    }

    fun selectAuto() {
        serverRepository.selectAuto()
    }

    fun testAll() {
        viewModelScope.launch {
            val success = serverRepository.testAll()
            messagesChannel.send(
                context.getString(if (success) R.string.servers_refreshed else R.string.servers_refresh_failed),
            )
        }
    }

    fun importSubscription(url: String) {
        if (url.isBlank()) {
            viewModelScope.launch {
                messagesChannel.send(context.getString(R.string.servers_subscription_empty))
            }
            return
        }
        viewModelScope.launch {
            when (val result = serverRepository.importSubscription(url)) {
                is SubscriptionImportResult.Success -> messagesChannel.send(
                    context.getString(R.string.servers_import_success, result.imported),
                )
                is SubscriptionImportResult.Failure -> messagesChannel.send(result.message)
            }
        }
    }

    fun clearSubscription() {
        viewModelScope.launch {
            serverRepository.clearSubscription()
            messagesChannel.send(context.getString(R.string.servers_cleared))
        }
    }

    fun refreshSubscription() {
        viewModelScope.launch {
            when (val result = serverRepository.refreshSubscription()) {
                is SubscriptionImportResult.Success -> messagesChannel.send(
                    context.getString(R.string.servers_import_success, result.imported),
                )
                is SubscriptionImportResult.Failure -> messagesChannel.send(result.message)
            }
        }
    }
}
