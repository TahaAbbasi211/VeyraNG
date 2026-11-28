package com.veyra.vpn.domain.repository

import com.veyra.vpn.domain.model.AccountSession
import com.veyra.vpn.domain.model.ActivationResult
import com.veyra.vpn.domain.model.AppPreferences
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.LogEntry
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ThemeMode
import com.veyra.vpn.domain.model.VpnConnection
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val session: StateFlow<AccountSession?>
    suspend fun activate(code: String): ActivationResult
    fun deactivate()
}

interface ServerRepository {
    val servers: StateFlow<List<Server>>
    val selectedServer: StateFlow<Server?>
    val isAuto: StateFlow<Boolean>
    val isTesting: StateFlow<Boolean>
    val subscriptionUrl: StateFlow<String?>
    val isImporting: StateFlow<Boolean>
    val importError: StateFlow<String?>
    val isLoaded: StateFlow<Boolean>

    fun selectServer(serverId: String)
    fun selectAuto()
    suspend fun testAll(): Boolean
    suspend fun importSubscription(url: String): SubscriptionImportResult
    suspend fun refreshSubscription(): SubscriptionImportResult
    suspend fun clearSubscription()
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
    suspend fun setStartOnBoot(enabled: Boolean)
    suspend fun setAlwaysOn(enabled: Boolean)
    suspend fun setBypassLan(enabled: Boolean)
    suspend fun setIpv6(enabled: Boolean)
    suspend fun setDns(mode: DnsMode)
    suspend fun setManualLinks(enabled: Boolean)
    suspend fun setProxyScope(scope: ProxyScope)
    suspend fun setSelectedApps(ids: Set<String>)
}
