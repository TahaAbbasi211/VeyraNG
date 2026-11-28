package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TunnelPlannerTest {

    private val ownPackage = "com.veyra.vpn"

    private fun preferences(
        scope: ProxyScope = ProxyScope.ALL,
        selected: Set<String> = emptySet(),
        dns: DnsMode = DnsMode.AUTOMATIC,
        ipv6: Boolean = false,
    ) = AppPreferences(
        proxyScope = scope,
        selectedAppIds = selected,
        dnsMode = dns,
        ipv6Enabled = ipv6,
    )

    @Test
    fun automaticDns_matchesThePreviousHardcodedServers() {
        assertEquals(listOf("1.1.1.1", "8.8.8.8"), TunnelPlanner.dnsServers(DnsMode.AUTOMATIC))
        assertEquals(listOf("2606:4700:4700::1111"), TunnelPlanner.ipv6DnsServers(DnsMode.AUTOMATIC))
    }

    @Test
    fun everyDnsModeHasItsKnownResolvers() {
        assertEquals(listOf("1.1.1.1", "1.0.0.1"), TunnelPlanner.dnsServers(DnsMode.CLOUDFLARE))
        assertEquals(listOf("8.8.8.8", "8.8.4.4"), TunnelPlanner.dnsServers(DnsMode.GOOGLE))
        assertEquals(listOf("94.140.14.14", "94.140.15.15"), TunnelPlanner.dnsServers(DnsMode.ADGUARD))
        assertEquals(listOf("2001:4860:4860::8888"), TunnelPlanner.ipv6DnsServers(DnsMode.GOOGLE))
        assertEquals(listOf("2a10:50c0::ad1:ff"), TunnelPlanner.ipv6DnsServers(DnsMode.ADGUARD))
    }

    @Test
    fun allAppsMode_excludesOnlySelf() {
        val plan = TunnelPlanner.plan(preferences(), ownPackage)
        assertNull(plan.allowedApps)
        assertEquals(setOf(ownPackage), plan.disallowedApps)
    }

    @Test
    fun onlySelectedMode_whitelistsSelection_withoutSelf() {
        val plan = TunnelPlanner.plan(
            preferences(
                scope = ProxyScope.ONLY_SELECTED,
                selected = setOf("com.example.chat", ownPackage),
            ),
            ownPackage,
        )
        assertEquals(setOf("com.example.chat"), plan.allowedApps)
        assertTrue(plan.disallowedApps.isEmpty())
    }

    @Test
    fun onlySelectedMode_withEmptySelectionFallsBackToTunnelAll() {
        val plan = TunnelPlanner.plan(
            preferences(scope = ProxyScope.ONLY_SELECTED, selected = setOf(ownPackage)),
            ownPackage,
        )
        assertNull(plan.allowedApps)
        assertEquals(setOf(ownPackage), plan.disallowedApps)
    }

    @Test
    fun bypassSelectedMode_disallowsSelectionPlusSelf() {
        val plan = TunnelPlanner.plan(
            preferences(scope = ProxyScope.BYPASS_SELECTED, selected = setOf("com.example.bank")),
            ownPackage,
        )
        assertNull(plan.allowedApps)
        assertEquals(setOf("com.example.bank", ownPackage), plan.disallowedApps)
    }

    @Test
    fun ipv6Flag_passesThrough() {
        val off = TunnelPlanner.plan(preferences(ipv6 = false), ownPackage)
        assertFalse(off.ipv6Enabled)
        val on = TunnelPlanner.plan(preferences(ipv6 = true, dns = DnsMode.GOOGLE), ownPackage)
        assertTrue(on.ipv6Enabled)
        assertNotNull(on.ipv6DnsServers)
    }
}
