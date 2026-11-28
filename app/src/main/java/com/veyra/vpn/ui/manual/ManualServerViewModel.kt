package com.veyra.vpn.ui.manual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.repository.ManualImportResult
import com.veyra.vpn.domain.repository.ServerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManualServerViewModel(
    private val serverRepository: ServerRepository,
) : ViewModel() {

    val servers: StateFlow<List<Server>> = serverRepository.servers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Saves the form (add or edit). Returns the result so the screen can show a snackbar
     * and navigate back on success.
     */
    fun save(state: ManualFormState, editId: String?, onDone: (ManualImportResult?) -> Unit) {
        val link = state.toLink() ?: run {
            onDone(null)
            return
        }
        viewModelScope.launch {
            val result = if (editId != null) {
                serverRepository.updateManual(editId, link, state.name)
            } else {
                serverRepository.addManualLinks(listOf(link))
            }
            onDone(result)
        }
    }

    fun serverById(id: String?): Server? = servers.value.firstOrNull { it.id == id }
}
