package com.veyra.vpn.ui.activation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.veyra.vpn.domain.model.ActivationError
import com.veyra.vpn.domain.model.ActivationResult
import com.veyra.vpn.domain.repository.AuthRepository
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivationUiState(
    val code: String = "",
    val isSubmitting: Boolean = false,
    val error: ActivationError? = null,
)

class ActivationViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ActivationUiState())
    val state: StateFlow<ActivationUiState> = _state.asStateFlow()

    fun onCodeChanged(raw: String) {
        val cleaned = raw
            .uppercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() || it == '-' || it == ' ' }
            .take(24)
        _state.update { it.copy(code = cleaned, error = null) }
    }

    fun usePreviewCode(code: String) {
        onCodeChanged(code)
    }

    fun submit() {
        val snapshot = _state.value
        if (snapshot.isSubmitting) return
        if (snapshot.code.isBlank()) {
            _state.update { it.copy(error = ActivationError.EMPTY_CODE) }
            return
        }
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.activate(snapshot.code)
            _state.update {
                it.copy(
                    isSubmitting = false,
                    error = (result as? ActivationResult.Failure)?.reason,
                )
            }
        }
    }
}
