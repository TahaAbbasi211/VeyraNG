package com.veyra.vpn.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.ThemeMode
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
    private val serverRepository: ServerRepository,
    private val context: Context,
) : ViewModel() {

    val preferences = preferencesRepository.preferences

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

    /**
     * Asks the system to show the "add tile" prompt (Android 13+). On older versions or
     * when the OEM (MIUI) refuses the request, the user gets manual instructions.
     */
    fun addQuickTile() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.settings_add_tile_manual, Toast.LENGTH_LONG).show()
            return
        }
        val statusBarManager = context.getSystemService(android.app.StatusBarManager::class.java)
        val component = ComponentName(context, com.veyra.vpn.tile.VeyraTileService::class.java)
        val icon = android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_tile_veyra)
        val executor = java.util.concurrent.Executors.newSingleThreadExecutor()
        runCatching {
            statusBarManager.requestAddTileService(
                component,
                context.getString(R.string.app_name),
                icon,
                executor,
            ) { result ->
                if (result != android.app.StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                    android.os.Handler(context.mainLooper).post {
                        Toast.makeText(context, R.string.settings_add_tile_manual, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }.onFailure {
            Toast.makeText(context, R.string.settings_add_tile_manual, Toast.LENGTH_LONG).show()
        }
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
