package com.veyra.vpn.data.repository

import com.veyra.vpn.data.fake.FakeCatalog
import com.veyra.vpn.domain.model.AccountSession
import com.veyra.vpn.domain.model.ActivationCodeValidator
import com.veyra.vpn.domain.model.ActivationError
import com.veyra.vpn.domain.model.ActivationResult
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.model.PlanType
import com.veyra.vpn.domain.model.TemporaryDeviceIdentity
import com.veyra.vpn.domain.repository.AuthRepository
import com.veyra.vpn.domain.repository.LogRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthRepositoryImpl(
    private val logs: LogRepository,
) : AuthRepository {

    private val _session = MutableStateFlow<AccountSession?>(null)
    override val session: StateFlow<AccountSession?> = _session.asStateFlow()

    override suspend fun activate(code: String): ActivationResult {
        if (code.isBlank()) return ActivationResult.Failure(ActivationError.EMPTY_CODE)
        if (!ActivationCodeValidator.isAcceptedPreviewCode(code)) {
            return ActivationResult.Failure(ActivationError.INVALID_CODE)
        }

        delay(PREVIEW_DELAY_MS)
        val now = System.currentTimeMillis()
        _session.value = AccountSession(
            codeMasked = maskCode(ActivationCodeValidator.normalize(code)),
            deviceId = TemporaryDeviceIdentity.id,
            activatedAtMillis = now,
            plan = PlanType.COMMUNITY,
            traffic = FakeCatalog.initialTraffic(now),
        )
        logs.record(LogEvent.ACTIVATED)
        return ActivationResult.Success
    }

    override fun deactivate() {
        _session.value = null
        logs.record(LogEvent.DEACTIVATED)
    }

    private fun maskCode(normalizedCode: String): String {
        val visiblePrefix = normalizedCode.take(4)
        val visibleSuffix = normalizedCode.takeLast(4)
        return "$visiblePrefix •••• $visibleSuffix"
    }

    private companion object {
        const val PREVIEW_DELAY_MS = 900L
    }
}
