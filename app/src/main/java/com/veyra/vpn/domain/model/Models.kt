package com.veyra.vpn.domain.model

import java.util.Locale
import java.util.UUID

enum class ProxyProtocol { VLESS, VMESS, TROJAN, SHADOWSOCKS, HYSTERIA2, TUIC }

data class Server(
    val id: String,
    val name: String,
    val countryCode: String,
    val city: String,
    val protocol: ProxyProtocol,
    val latencyMs: Int?,
    val isHealthy: Boolean,
    /** Original share link. Never shown in the UI. */
    val rawLink: String = "",
    val host: String = "",
    val port: Int = 0,
    /** Non-null when the link parsed but Xray cannot run this variant. */
    val unsupportedReason: String? = null,
)

enum class VpnPhase { DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, ERROR }

data class VpnConnection(
    val phase: VpnPhase = VpnPhase.DISCONNECTED,
    val server: Server? = null,
    val connectedAtMillis: Long? = null,
    val downloadBytesPerSecond: Long = 0L,
    val uploadBytesPerSecond: Long = 0L,
    /** Human-readable, never a generic "something went wrong" placeholder. */
    val errorMessage: String? = null,
)

enum class PlanType { COMMUNITY }

data class TrafficInfo(
    val totalBytes: Long,
    val usedBytes: Long,
    val expiresAtMillis: Long,
) {
    val remainingBytes: Long get() = (totalBytes - usedBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes <= 0L) 0f else (usedBytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f)
    val remainingFraction: Float get() = 1f - usedFraction

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean = expiresAtMillis <= nowMillis
}

data class AccountSession(
    val codeMasked: String,
    val deviceId: String,
    val activatedAtMillis: Long,
    val plan: PlanType,
    val traffic: TrafficInfo,
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean = traffic.isExpired(nowMillis)
}

enum class ActivationError { EMPTY_CODE, INVALID_CODE }

sealed interface ActivationResult {
    data object Success : ActivationResult
    data class Failure(val reason: ActivationError) : ActivationResult
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class DnsMode { AUTOMATIC, CLOUDFLARE, GOOGLE, ADGUARD }

enum class ProxyScope { ALL, ONLY_SELECTED, BYPASS_SELECTED }

data class AppPreferences(
    val theme: ThemeMode = ThemeMode.DARK,
    val persianDigits: Boolean = false,
    val autoConnect: Boolean = true,
    val startOnBoot: Boolean = false,
    val alwaysOn: Boolean = false,
    val bypassLan: Boolean = true,
    val ipv6Enabled: Boolean = false,
    val dnsMode: DnsMode = DnsMode.AUTOMATIC,
    val manualLinksEnabled: Boolean = true,
    val proxyScope: ProxyScope = ProxyScope.ALL,
    val selectedAppIds: Set<String> = emptySet(),
)

enum class LogEvent {
    ACTIVATED,
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    SERVER_SELECTED,
    AUTO_SELECTED,
    LATENCY_TESTED,
    DEACTIVATED,
}

data class LogEntry(
    val id: Long,
    val timestampMillis: Long,
    val event: LogEvent,
    val serverName: String? = null,
)

data class SampleApp(
    val id: String,
    val name: String,
    val colorHex: String,
)

object ActivationCodeValidator {
    const val PREVIEW_CODE = "VEYRA-2026"

    fun normalize(raw: String): String = raw
        .trim()
        .uppercase(Locale.ROOT)
        .filter { it.isLetterOrDigit() }

    fun hasUsableFormat(raw: String): Boolean = normalize(raw).length in 8..20

    fun isAcceptedPreviewCode(raw: String): Boolean = normalize(raw) == normalize(PREVIEW_CODE)
}

object ServerSelector {
    fun bestServer(servers: List<Server>): Server? {
        val usable = servers.filter { it.unsupportedReason == null }
        return usable
            .asSequence()
            .filter { it.isHealthy && it.latencyMs != null }
            .minByOrNull { it.latencyMs ?: Int.MAX_VALUE }
            ?: usable.firstOrNull { it.isHealthy }
            ?: usable.firstOrNull()
    }
}

object TemporaryDeviceIdentity {
    val id: String = UUID.randomUUID().toString()
}
