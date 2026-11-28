package com.veyra.vpn.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.ThemeMode
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.PreferencesRepository
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.SubscriptionImportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@SuppressLint("StaticFieldLeak") // Koin supplies the application context.
class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
    private val serverRepository: ServerRepository,
    private val context: Context,
) : ViewModel() {

    val preferences = preferencesRepository.preferences
    val session = authRepository.session

    val serverCount: StateFlow<Int> = serverRepository.servers
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val hasSubscription: StateFlow<Boolean> = serverRepository.subscriptionUrl
        .map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    fun setTheme(theme: ThemeMode) = viewModelScope.launch {
        preferencesRepository.setTheme(theme)
    }

    fun setPersianDigits(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setPersianDigits(enabled)
    }

    fun setAutoConnect(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setAutoConnect(enabled)
    }

    fun setStartOnBoot(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setStartOnBoot(enabled)
    }

    fun setAlwaysOn(enabled: Boolean) = viewModelScope.launch {
        // Kept for storage compatibility; the switch below opens the system screen that
        // actually controls Always-on VPN.
        preferencesRepository.setAlwaysOn(enabled)
    }

    /** Opens the Android screen where Always-on VPN is really enabled for this app. */
    fun openAlwaysOnSystemSettings() {
        val intent = Intent(android.provider.Settings.ACTION_VPN_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun setBypassLan(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setBypassLan(enabled)
    }

    fun setIpv6(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setIpv6(enabled)
    }

    fun setDns(mode: DnsMode) = viewModelScope.launch {
        preferencesRepository.setDns(mode)
    }

    fun setManualLinks(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setManualLinks(enabled)
    }

    fun refreshSubscription() {
        if (_isRefreshing.value) return
        if (serverRepository.subscriptionUrl.value.isNullOrBlank()) {
            Toast.makeText(context, R.string.servers_subscription_empty, Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = serverRepository.refreshSubscription()
            _isRefreshing.value = false
            val message = when (result) {
                is SubscriptionImportResult.Success ->
                    context.getString(R.string.servers_import_success, result.imported)
                is SubscriptionImportResult.Failure -> result.message
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}
