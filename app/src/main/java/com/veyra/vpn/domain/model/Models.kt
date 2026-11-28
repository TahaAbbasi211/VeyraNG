package com.veyra.vpn.domain.model

import java.util.Locale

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
    /** Bucket for the localized one-liner shown above [errorMessage] in the UI. */
    val errorCategory: VpnErrorCategory = VpnErrorCategory.OTHER,
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Quota/expiry snapshot shown on Home and the details screen. */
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

enum class DnsMode { AUTOMATIC, CLOUDFLARE, GOOGLE, ADGUARD }

enum class ProxyScope { ALL, ONLY_SELECTED, BYPASS_SELECTED }

data class AppPreferences(
    val theme: ThemeMode = ThemeMode.DARK,
    val persianDigits: Boolean = false,
    val autoConnect: Boolean = true,
    val bypassLan: Boolean = true,
    val ipv6Enabled: Boolean = false,
    val dnsMode: DnsMode = DnsMode.AUTOMATIC,
    val proxyScope: ProxyScope = ProxyScope.ALL,
    val selectedAppIds: Set<String> = emptySet(),
)

enum class LogEvent {
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    SERVER_SELECTED,
    AUTO_SELECTED,
    LATENCY_TESTED,
}

data class LogEntry(
    val id: Long,
    val timestampMillis: Long,
    val event: LogEvent,
    val serverName: String? = null,
)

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
