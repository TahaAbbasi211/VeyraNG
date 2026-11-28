package com.veyra.vpn.domain.model

/**
 * Concrete per-connect tunnel settings derived from [AppPreferences].
 * Built by [TunnelPlanner] each time the service connects or reloads.
 */
data class TunnelPlan(
    val dnsServers: List<String>,
    val ipv6DnsServers: List<String>,
    val ipv6Enabled: Boolean,
    /**
     * Non-null whitelist of packages allowed into the tunnel (Only-selected mode).
     * Null means the tunnel is not whitelisted.
     */
    val allowedApps: Set<String>?,
    /** Packages excluded from the tunnel. Always contains this app itself to avoid a loop. */
    val disallowedApps: Set<String>,
)

/** Pure mapping from user preferences to VpnService builder inputs. */
object TunnelPlanner {

    fun dnsServers(mode: DnsMode): List<String> = when (mode) {
        DnsMode.AUTOMATIC -> listOf("1.1.1.1", "8.8.8.8")
        DnsMode.CLOUDFLARE -> listOf("1.1.1.1", "1.0.0.1")
        DnsMode.GOOGLE -> listOf("8.8.8.8", "8.8.4.4")
        DnsMode.ADGUARD -> listOf("94.140.14.14", "94.140.15.15")
    }

    fun ipv6DnsServers(mode: DnsMode): List<String> = when (mode) {
        DnsMode.AUTOMATIC -> listOf("2606:4700:4700::1111")
        DnsMode.CLOUDFLARE -> listOf("2606:4700:4700::1111")
        DnsMode.GOOGLE -> listOf("2001:4860:4860::8888")
        DnsMode.ADGUARD -> listOf("2a10:50c0::ad1:ff")
    }

    fun plan(preferences: AppPreferences, ownPackage: String): TunnelPlan {
        val (allowed, disallowed) = when (preferences.proxyScope) {
            ProxyScope.ALL -> null to setOf(ownPackage)
            ProxyScope.ONLY_SELECTED -> {
                val selected = preferences.selectedAppIds - ownPackage
                if (selected.isEmpty()) {
                    null to setOf(ownPackage)
                } else {
                    selected to emptySet()
                }
            }
            ProxyScope.BYPASS_SELECTED -> null to (preferences.selectedAppIds + ownPackage)
        }
        return TunnelPlan(
            dnsServers = dnsServers(preferences.dnsMode),
            ipv6DnsServers = ipv6DnsServers(preferences.dnsMode),
            ipv6Enabled = preferences.ipv6Enabled,
            allowedApps = allowed,
            disallowedApps = disallowed,
        )
    }
}
