package com.veyra.vpn.data.repository

import android.content.Context
import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.data.subscription.ServerLatencyTester
import com.veyra.vpn.data.subscription.SubscriptionDecoder
import com.veyra.vpn.data.subscription.SubscriptionFetcher
import com.veyra.vpn.data.subscription.FetchResult
import com.veyra.vpn.data.subscription.ImportAnalyzer
import com.veyra.vpn.data.subscription.SubscriptionStore
import com.veyra.vpn.data.subscription.SubscriptionUserInfo
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerOrigin
import com.veyra.vpn.domain.model.SubscriptionInfo
import com.veyra.vpn.domain.model.ServerSelector
import com.veyra.vpn.domain.repository.LogRepository
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.ManualImportResult
import com.veyra.vpn.domain.repository.SubscriptionImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class ServerRepositoryImpl(
    context: Context,
    scope: CoroutineScope,
    private val logs: LogRepository,
) : ServerRepository {

    private val store = SubscriptionStore(context)
    private val fetcher = SubscriptionFetcher()
    private val latencyTester = ServerLatencyTester(context)

    private val _servers = MutableStateFlow(loadCombinedServers())
    override val servers: StateFlow<List<Server>> = _servers.asStateFlow()

    private fun loadCombinedServers(): List<Server> =
        store.loadServers() + store.loadManual().map { it.copy(origin = ServerOrigin.MANUAL) }

    private val _selectedId = MutableStateFlow(store.loadSelectedId())
    private val _isAuto = MutableStateFlow(store.loadAuto())
    override val isAuto: StateFlow<Boolean> = _isAuto.asStateFlow()

    private val _isTesting = MutableStateFlow(false)
    override val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private val _subscriptionUrl = MutableStateFlow(store.loadUrl())
    override val subscriptionUrl: StateFlow<String?> = _subscriptionUrl.asStateFlow()

    private val _subscriptionInfo = MutableStateFlow(store.loadSubscriptionInfo())
    override val subscriptionInfo: StateFlow<SubscriptionInfo?> = _subscriptionInfo.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    override val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    override val importError: StateFlow<String?> = _importError.asStateFlow()

    override val isLoaded: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    override val selectedServer: StateFlow<Server?> = combine(
        _servers,
        _selectedId,
        _isAuto,
    ) { servers, selectedId, auto ->
        if (auto) ServerSelector.bestServer(servers)
        else servers.firstOrNull { it.id == selectedId } ?: ServerSelector.bestServer(servers)
    }.stateIn(
        scope,
        SharingStarted.Eagerly,
        if (_isAuto.value) ServerSelector.bestServer(_servers.value)
        else _servers.value.firstOrNull { it.id == _selectedId.value } ?: ServerSelector.bestServer(_servers.value),
    )

    override fun selectServer(serverId: String) {
        val server = _servers.value.firstOrNull { it.id == serverId } ?: return
        if (_selectedId.value == serverId && !_isAuto.value) return
        _selectedId.value = serverId
        _isAuto.value = false
        store.saveSelectedId(serverId)
        store.saveAuto(false)
        logs.record(LogEvent.SERVER_SELECTED, server.name)
    }

    override fun selectAuto() {
        _selectedId.value = null
        _isAuto.value = true
        store.saveSelectedId(null)
        store.saveAuto(true)
        val best = ServerSelector.bestServer(_servers.value)
        if (best != null) logs.record(LogEvent.AUTO_SELECTED, best.name)
    }

    override suspend fun testAll(): Boolean {
        if (_isTesting.value) return false
        val snapshot = _servers.value
        if (snapshot.isEmpty()) return false
        _isTesting.value = true
        return try {
            val semaphore = Semaphore(MAX_PARALLEL_TESTS)
            val results = coroutineScope {
                snapshot.map { server ->
                    async {
                        semaphore.withPermit {
                            server.id to latencyTester.test(server)
                        }
                    }
                }.awaitAll()
            }.toMap()
            _servers.update { current ->
                current.map { server ->
                    val latency = results[server.id]
                    if (latency == null) server.copy(latencyMs = null, isHealthy = false)
                    else server.copy(latencyMs = latency, isHealthy = true)
                }
            }
            logs.record(LogEvent.LATENCY_TESTED)
            if (_isAuto.value) {
                ServerSelector.bestServer(_servers.value)?.let { logs.record(LogEvent.AUTO_SELECTED, it.name) }
            }
            results.values.any { it != null }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } finally {
            _isTesting.value = false
        }
    }

    override suspend fun importSubscription(url: String, preserveSelection: Boolean): SubscriptionImportResult {
        if (_isImporting.value) return SubscriptionImportResult.Failure("A subscription import is already running.")
        _isImporting.value = true
        _importError.value = null
        return try {
            val fetched: FetchResult = fetcher.fetch(url)
            val info = SubscriptionUserInfo.parse(fetched.userinfoHeader, fetched.profileTitle, fetched.updateIntervalHeader)
            store.saveSubscriptionInfo(info)
            _subscriptionInfo.value = info
            val links = SubscriptionDecoder.links(fetched.body).distinct()
            if (links.isEmpty()) {
                throw IllegalArgumentException(
                    "No supported share links were found. Use a V2Ray/Xray subscription with VLESS, VMess, Trojan, Shadowsocks or Hysteria2 links.",
                )
            }
            val parsed = links.mapNotNull { ProxyLinkParser.parse(it) }
            if (parsed.isEmpty()) {
                throw IllegalArgumentException("The subscription contains links, but none of them could be parsed.")
            }
            val manual = store.loadManual().map { it.copy(origin = ServerOrigin.MANUAL) }
            val plan = ImportAnalyzer.merge(existing = manual, parsed = parsed.map { ProxyLinkParser.toServer(it) })
            val servers = plan.servers
            store.saveUrl(url.trim())
            store.saveServers(servers.filter { it.origin == ServerOrigin.SUBSCRIPTION })
            _subscriptionUrl.value = url.trim()
            _servers.value = servers
            _selectedId.value = null
            _isAuto.value = true
            store.saveSelectedId(null)
            store.saveAuto(true)
            SubscriptionImportResult.Success(
                imported = plan.added,
                skipped = plan.duplicates + (links.size - parsed.size),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            val message = error.message?.takeIf { it.isNotBlank() }
                ?: "The subscription could not be imported."
            _importError.value = message
            SubscriptionImportResult.Failure(message)
        } finally {
            _isImporting.value = false
        }
    }

    override suspend fun refreshSubscription(): SubscriptionImportResult {
        val url = _subscriptionUrl.value
            ?: return SubscriptionImportResult.Failure("Add a subscription URL first.")
        return importSubscription(url)
    }

    override suspend fun addManualLinks(links: List<String>, originName: String): ManualImportResult {
        val parsed = links.mapNotNull { ProxyLinkParser.parse(it) }
        val invalid = links.size - parsed.size
        val manual = store.loadManual().map { it.copy(origin = ServerOrigin.MANUAL) }
        val plan = ImportAnalyzer.merge(existing = _servers.value, parsed = parsed.map {
            ProxyLinkParser.toServer(it, ServerOrigin.MANUAL)
        })
        if (plan.added == 0 && invalid == 0) {
            return ManualImportResult.Success(added = 0, duplicates = plan.duplicates, invalid = 0)
        }
        val manualIds = manual.map { it.id }.toSet()
        val newManual = plan.servers.filter { it.origin == ServerOrigin.MANUAL && it.id !in manualIds }
        store.saveManual(manual + newManual)
        _servers.value = plan.servers
        return ManualImportResult.Success(added = plan.added, duplicates = plan.duplicates, invalid = invalid)
    }

    override suspend fun addManualConf(confText: String, suggestedName: String): ManualImportResult {
        val parsed = ProxyLinkParser.parseWireguardConf(confText, suggestedName)
            ?: return ManualImportResult.Failure("This is not a readable WireGuard conf file.")
        val server = ProxyLinkParser.toServer(parsed, ServerOrigin.MANUAL)
        val manual = store.loadManual().map { it.copy(origin = ServerOrigin.MANUAL) }
        if (_servers.value.any { it.id == server.id }) {
            return ManualImportResult.Success(added = 0, duplicates = 1, invalid = 0)
        }
        store.saveManual(manual + server)
        _servers.value = _servers.value + server
        return ManualImportResult.Success(added = 1, duplicates = 0, invalid = 0)
    }

    override suspend fun updateManual(oldId: String, newLink: String, newName: String): ManualImportResult {
        val parsed = ProxyLinkParser.parse(newLink)
            ?: return ManualImportResult.Failure("The edited configuration is not a valid link.")
        val newServer = ProxyLinkParser.toServer(parsed, ServerOrigin.MANUAL)
            .let { if (newName.isNotBlank()) it.copy(name = newName.trim()) else it }
        val manual = store.loadManual().map { it.copy(origin = ServerOrigin.MANUAL) }
        val others = manual.filter { it.id != oldId }
        if (others.any { it.id == newServer.id } && newServer.id != oldId) {
            return ManualImportResult.Success(added = 0, duplicates = 1, invalid = 0)
        }
        store.saveManual(others + newServer)
        _servers.value = _servers.value
            .mapNotNull { entry ->
                when {
                    entry.id == oldId && entry.origin == ServerOrigin.MANUAL -> null
                    entry.id == newServer.id && entry.id != oldId -> null
                    else -> entry
                }
            } + newServer
        if (_selectedId.value == oldId) {
            _selectedId.value = newServer.id
            store.saveSelectedId(newServer.id)
        }
        return ManualImportResult.Success(added = 1, duplicates = 0, invalid = 0)
    }

    override suspend fun renameManual(serverId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val manual = store.loadManual().map {
            if (it.id == serverId) it.copy(name = trimmed) else it
        }
        store.saveManual(manual)
        _servers.value = _servers.value.map {
            if (it.id == serverId && it.origin == ServerOrigin.MANUAL) it.copy(name = trimmed) else it
        }
    }

    override suspend fun deleteManual(serverId: String) {
        store.saveManual(store.loadManual().filter { it.id != serverId })
        _servers.value = _servers.value.filter { !(it.id == serverId && it.origin == ServerOrigin.MANUAL) }
        if (_selectedId.value == serverId) {
            _selectedId.value = null
            _isAuto.value = true
            store.saveSelectedId(null)
            store.saveAuto(true)
        }
    }

    override suspend fun clearSubscription() {
        store.clear()
        _servers.value = emptyList()
        _subscriptionUrl.value = null
        _subscriptionInfo.value = null
        _selectedId.value = null
        _isAuto.value = true
        _importError.value = null
    }

    private companion object {
        const val MAX_PARALLEL_TESTS = 6
    }
}
