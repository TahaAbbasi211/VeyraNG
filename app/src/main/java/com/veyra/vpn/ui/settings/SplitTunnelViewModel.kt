package com.veyra.vpn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.data.settings.InstalledAppsLoader
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SplitTunnelUiState(
    val query: String = "",
    val apps: List<InstalledAppsLoader.AppEntry> = emptyList(),
    val isLoading: Boolean = true,
    val selectedAppIds: Set<String> = emptySet(),
    val scope: ProxyScope = ProxyScope.ALL,
) {
    val selectedCount: Int get() = selectedAppIds.size
}

class SplitTunnelViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val loader: InstalledAppsLoader,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val apps = MutableStateFlow<List<InstalledAppsLoader.AppEntry>>(emptyList())
    private val isLoading = MutableStateFlow(true)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            apps.value = runCatching { loader.load() }.getOrDefault(emptyList())
            isLoading.value = false
        }
    }

    val state: StateFlow<SplitTunnelUiState> = combine(
        preferencesRepository.preferences,
        query,
        apps,
        isLoading,
    ) { preferences, currentQuery, installedApps, loading ->
        val trimmed = currentQuery.trim()
        val filtered = if (trimmed.isEmpty()) {
            installedApps
        } else {
            installedApps.filter { it.label.contains(trimmed, ignoreCase = true) }
        }
        SplitTunnelUiState(
            query = currentQuery,
            apps = filtered,
            isLoading = loading,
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
