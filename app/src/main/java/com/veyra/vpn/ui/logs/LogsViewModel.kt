package com.veyra.vpn.ui.logs

import androidx.lifecycle.ViewModel
import com.veyra.vpn.domain.repository.LogRepository

class LogsViewModel(
    private val logRepository: LogRepository,
) : ViewModel() {
    val entries = logRepository.entries

    fun clear() {
        logRepository.clear()
    }
}
