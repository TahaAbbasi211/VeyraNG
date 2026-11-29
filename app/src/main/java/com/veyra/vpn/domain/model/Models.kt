package com.veyra.vpn.domain.model

import java.util.Locale

enum class ProxyProtocol { VLESS, VMESS, TROJAN, SHADOWSOCKS, HYSTERIA2, TUIC, SOCKS, HTTP, WIREGUARD }

/** Where a server entry came from: the subscription, or a manual add by the user. */
enum class ServerOrigin { SUBSCRIPTION, MANUAL }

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
    val origin: ServerOrigin = ServerOrigin.SUBSCRIPTION,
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

enum class DnsMode { AUTOMATIC, CLOUDFLARE, GOOGLE, ADGUARD }

enum class ProxyScope { ALL, ONLY_SELECTED, BYPASS_SELECTED }

/**
 * Real quota/expiry data parsed from the provider's `Subscription-Userinfo` response header
 * (upload/download/total in bytes, expire as epoch seconds), plus the optional
 * `Profile-Title` and `profile-update-interval` headers. No values are ever invented:
 * when a field or the whole header is missing, it simply stays null/0.
 */
data class SubscriptionInfo(
    val title: String? = null,
    val uploadBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val expiresAtMillis: Long? = null,
    val updateIntervalHours: Int? = null,
) {
    val usedBytes: Long get() = (uploadBytes + downloadBytes).coerceAtLeast(0L)
    val hasQuota: Boolean get() = totalBytes > 0L
    val remainingBytes: Long get() = if (hasQuota) (totalBytes - usedBytes).coerceAtLeast(0L) else 0L
    val usedFraction: Float
        get() = if (totalBytes <= 0L) 0f else (usedBytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f)
    val remainingFraction: Float get() = 1f - usedFraction

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis?.let { it <= nowMillis } ?: false

    /** Whole days until expiry (0 when due today/past); null when no expiry was provided. */
    fun expiresInDays(nowMillis: Long = System.currentTimeMillis()): Int? =
        expiresAtMillis?.let { expires ->
            val diff = expires - nowMillis
            if (diff <= 0L) 0 else ((diff + DAY_MS - 1) / DAY_MS).toInt()
        }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}

data class AppPreferences(
    val theme: ThemeMode = ThemeMode.LIGHT,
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
