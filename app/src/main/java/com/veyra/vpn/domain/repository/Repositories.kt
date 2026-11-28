package com.veyra.vpn.domain.repository

import com.veyra.vpn.domain.model.AppPreferences
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.LogEntry
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.SubscriptionInfo
import com.veyra.vpn.domain.model.ThemeMode
import com.veyra.vpn.domain.model.VpnConnection
import kotlinx.coroutines.flow.StateFlow

interface ServerRepository {
    val servers: StateFlow<List<Server>>
    val selectedServer: StateFlow<Server?>
    val isAuto: StateFlow<Boolean>
    val isTesting: StateFlow<Boolean>
    val subscriptionUrl: StateFlow<String?>
    val subscriptionInfo: StateFlow<SubscriptionInfo?>
    val isImporting: StateFlow<Boolean>
    val importError: StateFlow<String?>
    val isLoaded: StateFlow<Boolean>

    fun selectServer(serverId: String)
    fun selectAuto()
    suspend fun addManualLinks(links: List<String>, originName: String = "Manual"): ManualImportResult
    suspend fun addManualConf(confText: String, suggestedName: String): ManualImportResult
    suspend fun updateManual(oldId: String, newLink: String, newName: String): ManualImportResult
    suspend fun renameManual(serverId: String, name: String)
    suspend fun deleteManual(serverId: String)
    suspend fun testAll(): Boolean
    suspend fun importSubscription(url: String, preserveSelection: Boolean = false): SubscriptionImportResult
    suspend fun refreshSubscription(): SubscriptionImportResult
    suspend fun clearSubscription()
}

sealed interface ManualImportResult {
    data class Success(val added: Int, val duplicates: Int, val invalid: Int) : ManualImportResult
    data class Failure(val message: String) : ManualImportResult
}

sealed interface SubscriptionImportResult {
    data class Success(
        val imported: Int,
        val skipped: Int,
    ) : SubscriptionImportResult

    data class Failure(val message: String) : SubscriptionImportResult
}

interface VpnController {
    val connection: StateFlow<VpnConnection>
    fun connect(server: Server)
    fun disconnect()
    fun reportError(message: String)
    /** User dismissed the error card; only affects the Error state. */
    fun clearError()
}

interface LogRepository {
    val entries: StateFlow<List<LogEntry>>
    fun record(event: LogEvent, serverName: String? = null)
    fun clear()
}

interface PreferencesRepository {
    val preferences: StateFlow<AppPreferences>

    suspend fun setTheme(theme: ThemeMode)
    suspend fun setPersianDigits(enabled: Boolean)
    suspend fun setAutoConnect(enabled: Boolean)
    suspend fun setBypassLan(enabled: Boolean)
    suspend fun setIpv6(enabled: Boolean)
    suspend fun setDns(mode: DnsMode)
    suspend fun setProxyScope(scope: ProxyScope)
    suspend fun setSelectedApps(ids: Set<String>)
}
