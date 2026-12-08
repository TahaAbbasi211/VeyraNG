package com.veyra.vpn.domain.model

/**
 * Pure policy deciding when entering or viewing the Servers screen should automatically trigger
 * latency measurements across all testable servers without manual intervention.
 */
object ServerAutoPingPolicy {

    const val DEFAULT_COOLDOWN_MS = 30_000L

    fun isTestable(server: Server): Boolean =
        server.unsupportedReason == null && server.protocol != ProxyProtocol.WIREGUARD

    fun shouldAutoTest(
        servers: List<Server>,
        isTesting: Boolean,
        isImporting: Boolean,
        lastCompletedAtMillis: Long?,
        nowMillis: Long,
        cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    ): Boolean {
        if (isTesting || isImporting) return false
        val testable = servers.filter(::isTestable)
        if (testable.isEmpty()) return false
        if (lastCompletedAtMillis == null) return true
        if (testable.any { it.latencyMs == null && it.isHealthy }) return true
        return (nowMillis - lastCompletedAtMillis) >= cooldownMs
    }
}
