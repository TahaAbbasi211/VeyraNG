package com.veyra.vpn.ui.account

import androidx.lifecycle.ViewModel
import com.veyra.vpn.domain.repository.ServerRepository
import kotlinx.coroutines.flow.StateFlow

/** Backing state for the subscription details screen. */
class AccountViewModel(
    serverRepository: ServerRepository,
) : ViewModel() {
    val subscriptionUrl: StateFlow<String?> = serverRepository.subscriptionUrl
    val servers: StateFlow<List<com.veyra.vpn.domain.model.Server>> = serverRepository.servers
}
