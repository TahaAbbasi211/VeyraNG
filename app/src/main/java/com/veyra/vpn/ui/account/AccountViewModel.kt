package com.veyra.vpn.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.repository.ServerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Subscription details backed by the provider's real Subscription-Userinfo data. */
class AccountViewModel(
    private val serverRepository: ServerRepository,
) : ViewModel() {
    val subscriptionUrl: StateFlow<String?> = serverRepository.subscriptionUrl
    val subscriptionInfo: StateFlow<com.veyra.vpn.domain.model.SubscriptionInfo?> =
        serverRepository.subscriptionInfo
    val isRefreshing: StateFlow<Boolean> = serverRepository.isImporting
    val servers: StateFlow<List<com.veyra.vpn.domain.model.Server>> = serverRepository.servers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun refresh() {
        viewModelScope.launch { serverRepository.refreshSubscription() }
    }

    fun clearAll() {
        viewModelScope.launch { serverRepository.clearSubscription() }
    }
}
