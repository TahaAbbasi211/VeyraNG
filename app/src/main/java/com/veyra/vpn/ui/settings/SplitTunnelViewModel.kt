package com.veyra.vpn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.data.fake.FakeCatalog
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.SampleApp
import com.veyra.vpn.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SplitTunnelUiState(
    val query: String = "",
    val apps: List<SampleApp> = FakeCatalog.sampleApps,
    val selectedAppIds: Set<String> = emptySet(),
    val scope: ProxyScope = ProxyScope.ALL,
) {
    val selectedCount: Int get() = selectedAppIds.size
}

class SplitTunnelViewModel(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val state: StateFlow<SplitTunnelUiState> = combine(
        preferencesRepository.preferences,
        query,
    ) { preferences, currentQuery ->
        val filtered = FakeCatalog.sampleApps.filter { app ->
            currentQuery.isBlank() || app.name.contains(currentQuery.trim(), ignoreCase = true)
        }
        SplitTunnelUiState(
            query = currentQuery,
            apps = filtered,
            selectedAppIds = preferences.selectedAppIds,
            scope = preferences.proxyScope,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SplitTunnelUiState(),
    )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun setScope(scope: ProxyScope) {
        viewModelScope.launch {
            preferencesRepository.setProxyScope(scope)
        }
    }

    fun toggleApp(appId: String) {
        val preferences = preferencesRepository.preferences.value
        val selected = preferences.selectedAppIds
        val updatedSelection = if (appId in selected) {
            selected - appId
        } else {
            selected + appId
        }
        viewModelScope.launch {
            preferencesRepository.setSelectedApps(updatedSelection)
            if (preferences.proxyScope == ProxyScope.ALL) {
                preferencesRepository.setProxyScope(ProxyScope.ONLY_SELECTED)
            }
        }
    }
}
