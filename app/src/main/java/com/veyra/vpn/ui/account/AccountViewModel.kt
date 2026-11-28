package com.veyra.vpn.ui.account

import androidx.lifecycle.ViewModel
import com.veyra.vpn.domain.repository.AuthRepository

class AccountViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    val session = authRepository.session

    fun deactivate() {
        authRepository.deactivate()
    }
}
