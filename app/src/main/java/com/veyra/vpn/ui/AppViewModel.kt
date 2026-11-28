package com.veyra.vpn.ui

import android.annotation.SuppressLint
import android.content.Context
import android.net.VpnService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.AutoConnectPolicy
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.PreferencesRepository
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.domain.repository.VpnController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppViewModel(
    private val preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
    private val serverRepository: ServerRepository,
    private val vpnController: VpnController,
    @SuppressLint("StaticFieldLeak") appContext: Context, // Koin supplies the application context.
) : ViewModel() {

    val preferences = preferencesRepository.preferences
    val session = authRepository.session

    private var autoConnectAttempted = false

    init {
        viewModelScope.launch {
            session.collect { current ->
                // Activation is the app's front door; once it succeeds this launch, try
                // auto-connect once. Never prompts for permission: without a granted VPN
                // consent the user connects manually.
                if (current != null && !autoConnectAttempted) {
                    autoConnectAttempted = true
                    delay(AUTO_CONNECT_DELAY_MS)
                    val prefs = preferencesRepository.preferences.value
                    val server = serverRepository.selectedServer.value
                    val phase = vpnController.connection.value.phase
                    val permissionGranted = runCatching { VpnService.prepare(appContext) == null }
                        .getOrDefault(false)
                    if (
                        AutoConnectPolicy.shouldAutoConnect(
                            prefEnabled = prefs.autoConnect,
                            phase = phase,
                            hasServer = server != null,
                            permissionGranted = permissionGranted,
                        )
                    ) {
                        vpnController.connect(server!!)
                    }
                }
            }
        }
    }

    private companion object {
        const val AUTO_CONNECT_DELAY_MS = 700L
    }
}
