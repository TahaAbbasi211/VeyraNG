package com.veyra.vpn.ui

import androidx.lifecycle.ViewModel
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.PreferencesRepository

class AppViewModel(
    preferencesRepository: PreferencesRepository,
    authRepository: AuthRepository,
) : ViewModel() {
    val preferences = preferencesRepository.preferences
    val session = authRepository.session
}
