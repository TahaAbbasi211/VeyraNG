package com.veyra.vpn.ui.servers

import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerSearchFilterTest {

    private val subSweden = Server(
        id = "sub-se",
        name = "SWEDEN-Fast",
        countryCode = "SE",
        city = "se.example.com",
        protocol = ProxyProtocol.VLESS,
        latencyMs = 50,
        isHealthy = true,
        host = "se.example.com",
        origin = ServerOrigin.SUBSCRIPTION,
    )

    private val manualGermany = Server(
        id = "man-de",
        name = "🇩🇪 Berlin Direct",
        countryCode = "ZZ",
        city = "198.51.100.20",
        protocol = ProxyProtocol.WIREGUARD,
        latencyMs = null,
        isHealthy = true,
        host = "198.51.100.20",
        origin = ServerOrigin.MANUAL,
    )

    private val manualJapan = Server(
        id = "man-jp",
        name = "Tokyo Node",
        countryCode = "JP",
        city = "jp.example.com",
        protocol = ProxyProtocol.SOCKS,
        latencyMs = null,
        isHealthy = true,
        host = "jp.example.com",
        origin = ServerOrigin.MANUAL,
    )

    private val all = listOf(subSweden, manualGermany, manualJapan)

    @Test
    fun `blank query returns all manual servers and subscription groups`() {
        val result = ServerSearchFilter.filter(all, "")
        assertEquals(2, result.manualServers.size)
        assertEquals(1, result.groups.size)
        assertEquals(3, result.totalCount)
        assertEquals("DE", result.manualServers.first { it.id == "man-de" }.countryCode)
    }

    @Test
    fun `search filters manual servers by name, protocol, host, and country`() {
        val byName = ServerSearchFilter.filter(all, "tokyo")
        assertEquals(listOf("man-jp"), byName.manualServers.map { it.id })
        assertTrue(byName.groups.isEmpty())

        val byProtocol = ServerSearchFilter.filter(all, "wireguard")
        assertEquals(listOf("man-de"), byProtocol.manualServers.map { it.id })
        assertTrue(byProtocol.groups.isEmpty())

        val byPersianCountry = ServerSearchFilter.filter(all, "آلمان")
        assertEquals(listOf("man-de"), byPersianCountry.manualServers.map { it.id })
        assertTrue(byPersianCountry.groups.isEmpty())

        val bySubOnly = ServerSearchFilter.filter(all, "سوئد")
        assertTrue(bySubOnly.manualServers.isEmpty())
        assertEquals(listOf("SE"), bySubOnly.groups.map { it.countryCode })
    }

    @Test
    fun `non-matching query empties both manual servers and groups`() {
        val result = ServerSearchFilter.filter(all, "nonexistent-node")
        assertTrue(result.manualServers.isEmpty())
        assertTrue(result.groups.isEmpty())
        assertEquals(0, result.totalCount)
    }
}
