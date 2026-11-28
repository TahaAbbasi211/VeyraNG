package com.veyra.vpn.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.veyra.vpn.domain.model.AppPreferences
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.ThemeMode
import com.veyra.vpn.domain.repository.PreferencesRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "veyra_settings")

private object SettingsKeys {
    val theme = stringPreferencesKey("theme")
    val persianDigits = booleanPreferencesKey("persian_digits")
    val autoConnect = booleanPreferencesKey("auto_connect")
    val startOnBoot = booleanPreferencesKey("start_on_boot")
    val alwaysOn = booleanPreferencesKey("always_on")
    val bypassLan = booleanPreferencesKey("bypass_lan")
    val ipv6 = booleanPreferencesKey("ipv6")
    val dns = stringPreferencesKey("dns")
    val manualLinks = booleanPreferencesKey("manual_links")
    val proxyScope = stringPreferencesKey("proxy_scope")
    val selectedApps = stringSetPreferencesKey("selected_apps")
}

class PreferencesRepositoryImpl(
    context: Context,
    scope: CoroutineScope,
) : PreferencesRepository {

    private val dataStore = context.applicationContext.settingsDataStore

    override val preferences: StateFlow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { stored ->
            AppPreferences(
                theme = stored[SettingsKeys.theme].toThemeMode(),
                persianDigits = stored[SettingsKeys.persianDigits] ?: false,
                autoConnect = stored[SettingsKeys.autoConnect] ?: true,
                startOnBoot = stored[SettingsKeys.startOnBoot] ?: false,
                alwaysOn = stored[SettingsKeys.alwaysOn] ?: false,
                bypassLan = stored[SettingsKeys.bypassLan] ?: true,
                ipv6Enabled = stored[SettingsKeys.ipv6] ?: false,
                dnsMode = stored[SettingsKeys.dns].toDnsMode(),
                manualLinksEnabled = stored[SettingsKeys.manualLinks] ?: true,
                proxyScope = stored[SettingsKeys.proxyScope].toProxyScope(),
                selectedAppIds = stored[SettingsKeys.selectedApps].orEmpty(),
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, AppPreferences())

    override suspend fun setTheme(theme: ThemeMode) {
        dataStore.edit { it[SettingsKeys.theme] = theme.name }
    }

    override suspend fun setPersianDigits(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.persianDigits] = enabled }
    }

    override suspend fun setAutoConnect(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.autoConnect] = enabled }
    }

    override suspend fun setStartOnBoot(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.startOnBoot] = enabled }
    }

    override suspend fun setAlwaysOn(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.alwaysOn] = enabled }
    }

    override suspend fun setBypassLan(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.bypassLan] = enabled }
    }

    override suspend fun setIpv6(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.ipv6] = enabled }
    }

    override suspend fun setDns(mode: DnsMode) {
        dataStore.edit { it[SettingsKeys.dns] = mode.name }
    }

    override suspend fun setManualLinks(enabled: Boolean) {
        dataStore.edit { it[SettingsKeys.manualLinks] = enabled }
    }

    override suspend fun setProxyScope(scope: ProxyScope) {
        dataStore.edit { it[SettingsKeys.proxyScope] = scope.name }
    }

    override suspend fun setSelectedApps(ids: Set<String>) {
        dataStore.edit { it[SettingsKeys.selectedApps] = ids }
    }
}

private fun String?.toThemeMode(): ThemeMode = when (this) {
    ThemeMode.LIGHT.name -> ThemeMode.LIGHT
    ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
    else -> ThemeMode.DARK
}

private fun String?.toDnsMode(): DnsMode = when (this) {
    DnsMode.CLOUDFLARE.name -> DnsMode.CLOUDFLARE
    DnsMode.GOOGLE.name -> DnsMode.GOOGLE
    DnsMode.ADGUARD.name -> DnsMode.ADGUARD
    else -> DnsMode.AUTOMATIC
}

private fun String?.toProxyScope(): ProxyScope = when (this) {
    ProxyScope.ONLY_SELECTED.name -> ProxyScope.ONLY_SELECTED
    ProxyScope.BYPASS_SELECTED.name -> ProxyScope.BYPASS_SELECTED
    else -> ProxyScope.ALL
}
