package com.veyra.vpn.ui.servers

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.R
import com.veyra.vpn.data.subscription.ImportAnalyzer
import com.veyra.vpn.data.subscription.ImportInput
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerAutoPingPolicy
import com.veyra.vpn.domain.model.ServerOrigin
import com.veyra.vpn.domain.model.ServerSelector
import com.veyra.vpn.domain.model.ServerSwitchPolicy
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.SubscriptionImportResult
import com.veyra.vpn.domain.repository.VpnController
import com.veyra.vpn.ui.common.countryDisplayName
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
    val servers: List<Server> = emptyList(),
    val manualServers: List<Server> = emptyList(),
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
    private val vpnController: VpnController,
    private val context: Context,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val messagesChannel = Channel<String>(Channel.BUFFERED)
    val messages = messagesChannel.receiveAsFlow()
    @Volatile private var lastTestCompletedAtMillis: Long? = null

    private data class BaseState(
        val groups: List<ServerGroup>,
        val servers: List<Server>,
        val manualServers: List<Server>,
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
        val result = ServerSearchFilter.filter(
            servers = servers,
            query = currentQuery,
            countryDisplayName = { code -> countryDisplayName(context, code) },
        )
        BaseState(
            groups = result.groups,
            servers = result.groups.flatMap { it.servers },
            manualServers = result.manualServers,
            totalCount = result.totalCount,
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
            servers = base.servers,
            manualServers = base.manualServers,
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
        val target = serverRepository.servers.value.firstOrNull { it.id == serverId }
        serverRepository.selectServer(serverId)
        if (target != null && ServerSwitchPolicy.shouldSwitch(vpnController.connection.value, target)) {
            vpnController.connect(target)
        }
    }

    fun selectAuto() {
        serverRepository.selectAuto()
        val target = ServerSelector.bestServer(serverRepository.servers.value)
        if (target != null && ServerSwitchPolicy.shouldSwitch(vpnController.connection.value, target)) {
            vpnController.connect(target)
        }
    }

    fun onServersScreenEntered(nowMillis: Long = System.currentTimeMillis()) {
        if (
            !ServerAutoPingPolicy.shouldAutoTest(
                servers = serverRepository.servers.value,
                isTesting = serverRepository.isTesting.value,
                isImporting = serverRepository.isImporting.value,
                lastCompletedAtMillis = lastTestCompletedAtMillis,
                nowMillis = nowMillis,
            )
        ) {
            return
        }
        viewModelScope.launch {
            if (serverRepository.isTesting.value) return@launch
            try {
                serverRepository.testAll()
            } finally {
                lastTestCompletedAtMillis = System.currentTimeMillis()
            }
        }
    }

    fun testAll() {
        viewModelScope.launch {
            val success = try {
                serverRepository.testAll()
            } finally {
                lastTestCompletedAtMillis = System.currentTimeMillis()
            }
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
                is SubscriptionImportResult.Success -> {
                    lastTestCompletedAtMillis = null
                    messagesChannel.send(
                        context.getString(R.string.servers_import_success, result.imported),
                    )
                    onServersScreenEntered()
                }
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

    fun addFromText(text: String) {
        when (val input = ImportAnalyzer.analyze(text)) {
            is ImportInput.Subscription -> importSubscription(input.url)
            is ImportInput.Links -> viewModelScope.launch {
                val result = serverRepository.addManualLinks(input.values)
                when (result) {
                    is com.veyra.vpn.domain.repository.ManualImportResult.Success ->
                        messagesChannel.send(context.getString(R.string.servers_add_counts, result.added, result.duplicates, result.invalid))
                    is com.veyra.vpn.domain.repository.ManualImportResult.Failure -> messagesChannel.send(result.message)
                }
            }
            is ImportInput.Rejected -> viewModelScope.launch { messagesChannel.send(input.reason) }
        }
    }

    fun addHttpProxy(host: String, port: String, user: String, pass: String, tls: Boolean, name: String) {
        val trimmedHost = host.trim()
        val portNumber = port.trim().toIntOrNull()
        if (trimmedHost.isBlank() || portNumber !in 1..65535) {
            viewModelScope.launch { messagesChannel.send(context.getString(R.string.servers_http_invalid)) }
            return
        }
        val authority = buildString {
            if (user.isNotBlank()) {
                append(java.net.URLEncoder.encode(user.trim(), "UTF-8"))
                append(':')
                append(java.net.URLEncoder.encode(pass.trim(), "UTF-8"))
                append('@')
            }
            append(trimmedHost)
            append(':')
            append(portNumber)
        }
        val label = java.net.URLEncoder.encode(name.trim().ifBlank { "$trimmedHost:$portNumber" }, "UTF-8")
        val link = "http://$authority${if (tls) "?tls=1" else ""}#$label"
        viewModelScope.launch {
            val result = serverRepository.addManualLinks(listOf(link))
            when (result) {
                is com.veyra.vpn.domain.repository.ManualImportResult.Success ->
                    messagesChannel.send(context.getString(R.string.servers_add_counts, result.added, result.duplicates, result.invalid))
                is com.veyra.vpn.domain.repository.ManualImportResult.Failure -> messagesChannel.send(result.message)
            }
        }
    }

    fun renameManual(serverId: String, name: String) {
        viewModelScope.launch { serverRepository.renameManual(serverId, name) }
    }

    fun deleteManual(serverId: String) {
        viewModelScope.launch { serverRepository.deleteManual(serverId) }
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

internal data class FilteredServersResult(
    val groups: List<ServerGroup>,
    val manualServers: List<Server>,
    val totalCount: Int,
)

internal object ServerSearchFilter {

    fun filter(
        servers: List<Server>,
        query: String,
        countryDisplayName: (String) -> String = { code ->
            CountryResolver.displayName(code, persian = false) ?: code
        },
    ): FilteredServersResult {
        val trimmed = query.trim()
        val resolvedServers = servers.map { server ->
            val effectiveCode = CountryResolver.effectiveCode(server.countryCode, server.name)
            if (effectiveCode == server.countryCode) server else server.copy(countryCode = effectiveCode)
        }
        val filtered = if (trimmed.isEmpty()) {
            resolvedServers
        } else {
            resolvedServers.filter { server ->
                val countryName = countryDisplayName(server.countryCode)
                server.name.contains(trimmed, ignoreCase = true) ||
                    server.city.contains(trimmed, ignoreCase = true) ||
                    server.host.contains(trimmed, ignoreCase = true) ||
                    server.countryCode.contains(trimmed, ignoreCase = true) ||
                    server.protocol.name.contains(trimmed, ignoreCase = true) ||
                    countryName.contains(trimmed, ignoreCase = true) ||
                    CountryResolver.matchesQuery(server.countryCode, trimmed)
            }
        }
        val manualServers = filtered.filter { it.origin == ServerOrigin.MANUAL }
        val groups = filtered
            .filter { it.origin == ServerOrigin.SUBSCRIPTION }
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
                }.thenBy { it.countryCode == CountryResolver.UNKNOWN_CODE }.thenBy { it.countryCode },
            )
        return FilteredServersResult(
            groups = groups,
            manualServers = manualServers,
            totalCount = filtered.size,
        )
    }
}
