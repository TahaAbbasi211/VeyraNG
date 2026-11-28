package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.ServerOrigin
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** All links in this file use FAKE hosts, ports and keys — never real credentials. */
class NewProtocolsTest {

    // ---------- SOCKS ----------

    @Test
    fun `parses socks5 link with auth`() {
        val parsed = ProxyLinkParser.parse("socks5://fakeuser:fakepass@203.0.113.10:1080#Fake%20SOCKS")
        assertNotNull(parsed)
        assertEquals(ProxyProtocol.SOCKS, parsed!!.protocol)
        assertEquals("203.0.113.10", parsed.host)
        assertEquals(1080, parsed.port)
        assertEquals("fakeuser:fakepass", parsed.credential)
        val server = ProxyLinkParser.toServer(parsed, ServerOrigin.MANUAL)
        assertEquals(ServerOrigin.MANUAL, server.origin)
        assertNull(server.unsupportedReason)
    }

    @Test
    fun `parses socks link without auth`() {
        val parsed = ProxyLinkParser.parse("socks://203.0.113.11:1080#NoAuth")
        assertEquals(ProxyProtocol.SOCKS, parsed!!.protocol)
        assertEquals("", parsed.credential)
    }

    @Test
    fun `socks config has servers and users`() {
        val server = ProxyLinkParser.toServer(
            ProxyLinkParser.parse("socks5://fakeuser:fakepass@198.51.100.5:1080#S")!!,
        )
        val config = JSONObject(XrayConfigBuilder.build(server, includeTun = false))
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("socks", outbound.getString("protocol"))
        val entry = outbound.getJSONObject("settings").getJSONArray("servers").getJSONObject(0)
        assertEquals("198.51.100.5", entry.getString("address"))
        assertEquals(1080, entry.getInt("port"))
        assertEquals("fakeuser", entry.getJSONArray("users").getJSONObject(0).getString("user"))
    }

    // ---------- HTTP proxy ----------

    @Test
    fun `parses http proxy link with explicit port and no path`() {
        val parsed = ProxyLinkParser.parse("http://fakeuser:fakepass@198.51.100.9:8080?tls=1#FakeHTTP")
        assertNotNull(parsed)
        assertEquals(ProxyProtocol.HTTP, parsed!!.protocol)
        assertEquals(8080, parsed.port)
        assertEquals("tls", parsed.security)
        assertEquals("fakeuser:fakepass", parsed.credential)
    }

    @Test
    fun `http link with a path is rejected as proxy - belongs to subscriptions`() {
        assertNull(ProxyLinkParser.parse("http://example.com/sub"))
        assertNull(ProxyLinkParser.parse("http://example.com"))
    }

    @Test
    fun `http config carries address port and tls`() {
        val server = ProxyLinkParser.toServer(
            ProxyLinkParser.parse("http://u:p@198.51.100.20:8888?tls=1#H")!!,
        )
        val config = JSONObject(XrayConfigBuilder.build(server, includeTun = false))
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("http", outbound.getString("protocol"))
        assertEquals("198.51.100.20", outbound.getJSONObject("settings").getJSONArray("servers").getJSONObject(0).getString("address"))
        assertEquals("tls", outbound.getJSONObject("streamSettings").getString("security"))
    }

    // ---------- WireGuard ----------

    @Test
    fun `parses wireguard uri`() {
        val key = "eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=" // fake base64, 44 chars
        val peer = "ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s=" // fake
        val link = "wireguard://203.0.113.30:51820" +
            "?privateKey=${java.net.URLEncoder.encode(key, "UTF-8")}" +
            "&publicKey=${java.net.URLEncoder.encode(peer, "UTF-8")}" +
            "&address=${java.net.URLEncoder.encode("10.66.66.2/32,fd42:42:42::2/128", "UTF-8")}" +
            "&reserved=${java.net.URLEncoder.encode("7,8,9", "UTF-8")}" +
            "#FakeWG"
        val parsed = ProxyLinkParser.parse(link)!!
        assertEquals(ProxyProtocol.WIREGUARD, parsed.protocol)
        assertEquals(51820, parsed.port)
        assertEquals(key, parsed.credential)
        assertEquals(peer, parsed.publicKey)
        assertEquals("10.66.66.2/32,fd42:42:42::2/128", parsed.path)
        assertEquals("7,8,9", parsed.extra)
    }

    @Test
    fun `parses wireguard conf file`() {
        val conf = """
            [Interface]
            PrivateKey = eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=
            Address = 10.66.66.2/32
            DNS = 1.1.1.1

            [Peer]
            PublicKey = ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s=
            PresharedKey = aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa=
            Endpoint = 203.0.113.30:51820
            AllowedIPs = 0.0.0.0/0
        """.trimIndent()
        val parsed = ProxyLinkParser.parseWireguardConf(conf, "Fake WG conf")
        assertNotNull("conf should parse", parsed)
        assertEquals(ProxyProtocol.WIREGUARD, parsed!!.protocol)
        assertEquals("203.0.113.30", parsed.host)
        assertEquals(51820, parsed.port)
        assertEquals("1.1.1.1", parsed.serviceName)
        val server = ProxyLinkParser.toServer(parsed, ServerOrigin.MANUAL)
        assertNull(server.unsupportedReason)
    }

    @Test
    fun `incomplete wireguard conf is rejected`() {
        val conf = """
            [Interface]
            PrivateKey = eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=
        """.trimIndent()
        assertNull(ProxyLinkParser.parseWireguardConf(conf, "broken"))
    }

    @Test
    fun `wireguard config has secretKey peers and endpoint - no streamSettings`() {
        val key = "eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w="
        val peer = "ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s="
        val link = "wireguard://203.0.113.30:51820" +
            "?privateKey=${java.net.URLEncoder.encode(key, "UTF-8")}" +
            "&publicKey=${java.net.URLEncoder.encode(peer, "UTF-8")}" +
            "&address=${java.net.URLEncoder.encode("10.66.66.2/32", "UTF-8")}" +
            "&reserved=${java.net.URLEncoder.encode("7,8,9", "UTF-8")}#FakeWG"
        val server = ProxyLinkParser.toServer(ProxyLinkParser.parse(link)!!)
        val config = JSONObject(XrayConfigBuilder.build(server, includeTun = false))
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("wireguard", outbound.getString("protocol"))
        val settings = outbound.getJSONObject("settings")
        assertEquals(key, settings.getString("secretKey"))
        assertEquals("203.0.113.30:51820", settings.getJSONArray("peers").getJSONObject(0).getString("endpoint"))
        assertEquals(3, settings.getJSONArray("reserved").length())
        assertTrue(!outbound.has("streamSettings"))
    }

    // ---------- ImportAnalyzer ----------

    @Test
    fun `analyzer routes a plain https url to subscription`() {
        val result = ImportAnalyzer.analyze("https://example.invalid/sub")
        assertTrue(result is ImportInput.Subscription)
    }

    @Test
    fun `analyzer routes mixed links and skips junk`() {
        val text = """
            vless://fake@203.0.113.1:443?security=tls#A
            garbage line
            ss://YWVzLTI1Ni1nY206ZmFrZXBhc3M=@203.0.113.2:8388#B
        """.trimIndent()
        val result = ImportAnalyzer.analyze(text)
        assertTrue(result is ImportInput.Links)
        assertEquals(2, (result as ImportInput.Links).values.size)
        assertEquals(1, result.skipped)
    }

    @Test
    fun `analyzer keeps http proxy link as a link`() {
        val result = ImportAnalyzer.analyze("http://u:p@198.51.100.9:8080#P")
        assertTrue(result is ImportInput.Links)
        assertEquals(1, (result as ImportInput.Links).values.size)
    }

    @Test
    fun `analyzer rejects input without links or url`() {
        assertTrue(ImportAnalyzer.analyze("hello world") is ImportInput.Rejected)
        assertTrue(ImportAnalyzer.analyze("") is ImportInput.Rejected)
    }

    // ---------- merge ----------

    @Test
    fun `merge counts duplicates and keeps existing first`() {
        val existing = listOf(ProxyLinkParser.toServer(ProxyLinkParser.parse("vless://a@203.0.113.1:1#A")!!, ServerOrigin.MANUAL))
        val same = ProxyLinkParser.toServer(ProxyLinkParser.parse("vless://a@203.0.113.1:1#A")!!)
        val fresh = ProxyLinkParser.toServer(ProxyLinkParser.parse("vless://b@203.0.113.2:1#B")!!)
        val plan = ImportAnalyzer.merge(existing, listOf(same, fresh))
        assertEquals(1, plan.added)
        assertEquals(1, plan.duplicates)
        assertEquals(2, plan.servers.size)
    }

    @Test
    fun `merge with empty existing counts all as added`() {
        val fresh = ProxyLinkParser.toServer(ProxyLinkParser.parse("vless://b@203.0.113.2:1#B")!!)
        assertEquals(1, ImportAnalyzer.merge(emptyList(), listOf(fresh)).added)
    }
}
