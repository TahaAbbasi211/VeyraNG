package com.veyra.vpn.data.subscription

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XrayConfigBuilderTest {

    private fun server(link: String) = ProxyLinkParser.toServer(ProxyLinkParser.parse(link)!!)

    @Test
    fun `vless websocket tls config has tun and proxy outbound`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("vless://uuid@edge.example.com:8443?type=ws&security=tls&sni=sni.example.com&host=cdn.example.com&path=%2Fws#Node"),
            ),
        )
        val inbound = config.getJSONArray("inbounds").getJSONObject(0)
        assertEquals("tun", inbound.getString("protocol"))
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("proxy", outbound.getString("tag"))
        assertEquals("vless", outbound.getString("protocol"))
        val settings = outbound.getJSONObject("settings")
        assertEquals("edge.example.com", settings.getString("address"))
        assertEquals(8443, settings.getInt("port"))
        assertEquals("uuid", settings.getString("id"))
        assertEquals("none", settings.getString("encryption"))
        val stream = outbound.getJSONObject("streamSettings")
        assertEquals("ws", stream.getString("network"))
        assertEquals("tls", stream.getString("security"))
        assertEquals("sni.example.com", stream.getJSONObject("tlsSettings").getString("serverName"))
        assertEquals("/ws", stream.getJSONObject("wsSettings").getString("path"))
    }

    @Test
    fun `reality config carries public key and short id`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("vless://uuid@1.2.3.4:443?security=reality&pbk=public-key&sid=ab12&fp=chrome&sni=front.example.com#Reality"),
            ),
        )
        val stream = config.getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings")
        assertEquals("reality", stream.getString("security"))
        val reality = stream.getJSONObject("realitySettings")
        assertEquals("public-key", reality.getString("publicKey"))
        assertEquals("ab12", reality.getString("shortId"))
        assertEquals("front.example.com", reality.getString("serverName"))
    }

    @Test
    fun `hysteria2 config uses hysteria network and auth`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("hysteria2://secret@hy.example.com:443?sni=hy.example.com&obfs=salamander&obfs-password=xyz#HY2"),
            ),
        )
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("hysteria", outbound.getString("protocol"))
        assertEquals(2, outbound.getJSONObject("settings").getInt("version"))
        val stream = outbound.getJSONObject("streamSettings")
        assertEquals("hysteria", stream.getString("network"))
        assertEquals("tls", stream.getString("security"))
        assertEquals("secret", stream.getJSONObject("hysteriaSettings").getString("auth"))
        assertTrue(stream.getJSONObject("finalmask").getJSONArray("udp").length() > 0)
    }

    @Test
    fun `config without tun has no inbound`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("trojan://pass@example.com:443#Node"),
                includeTun = false,
            ),
        )
        assertEquals(0, config.getJSONArray("inbounds").length())
        assertFalse(config.getJSONArray("outbounds").getJSONObject(0).getString("protocol").isBlank())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `reality without public key is rejected`() {
        XrayConfigBuilder.build(server("vless://uuid@1.2.3.4:443?security=reality#Bad"))
    }

    @Test
    fun `bypassLan routes private ranges to direct outbound`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("trojan://pass@example.com:443#Node"),
                bypassLan = true,
            ),
        )
        val rule = config.getJSONObject("routing").getJSONArray("rules").getJSONObject(0)
        assertEquals("direct", rule.getString("outboundTag"))
        val ips = rule.getJSONArray("ip")
        assertEquals("192.168.0.0/16", ips.getString(2))
        assertTrue(ips.length() >= 8)
    }

    @Test
    fun `without bypassLan no routing rules are generated`() {
        val config = JSONObject(
            XrayConfigBuilder.build(
                server("trojan://pass@example.com:443#Node"),
                bypassLan = false,
            ),
        )
        val rules = config.getJSONObject("routing").optJSONArray("rules")
        assertTrue(rules == null || rules.length() == 0)
    }
}
