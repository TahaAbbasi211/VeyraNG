package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.ProxyProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class ProxyLinkParserTest {

    private fun b64(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray(Charsets.UTF_8))

    @Test
    fun `parses vless websocket tls link`() {
        val link = "vless://11111111-2222-3333-4444-555555555555@edge.example.com:8443" +
            "?type=ws&security=tls&sni=sni.example.com&host=cdn.example.com&path=%2Fws&fp=chrome#Amsterdam%20Edge"
        val parsed = ProxyLinkParser.parse(link)
        assertNotNull(parsed)
        assertEquals(ProxyProtocol.VLESS, parsed!!.protocol)
        assertEquals("edge.example.com", parsed.host)
        assertEquals(8443, parsed.port)
        assertEquals("11111111-2222-3333-4444-555555555555", parsed.credential)
        assertEquals("ws", parsed.transport)
        assertEquals("tls", parsed.security)
        assertEquals("sni.example.com", parsed.sni)
        assertEquals("cdn.example.com", parsed.hostHeader)
        assertEquals("/ws", parsed.path)
        assertEquals("Amsterdam Edge", parsed.name)
    }

    @Test
    fun `parses vless reality fields`() {
        val link = "vless://abc@1.2.3.4:443?security=reality&pbk=public-key&sid=ab12&spx=%2F&fp=chrome&sni=front.example.com#Reality"
        val parsed = ProxyLinkParser.parse(link)!!
        assertEquals("reality", parsed.security)
        assertEquals("public-key", parsed.publicKey)
        assertEquals("ab12", parsed.shortId)
        assertEquals("/", parsed.spiderX)
    }

    @Test
    fun `parses vmess base64 json link`() {
        val json = """{"v":"2","ps":"VMess Node","add":"vmess.example.com","port":"443","id":"aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee","aid":"0","scy":"auto","net":"ws","type":"none","host":"cdn.example.com","path":"/ws","tls":"tls","sni":"sni.example.com"}"""
        val parsed = ProxyLinkParser.parse("vmess://" + b64(json))
        assertNotNull(parsed)
        assertEquals(ProxyProtocol.VMESS, parsed!!.protocol)
        assertEquals("vmess.example.com", parsed.host)
        assertEquals(443, parsed.port)
        assertEquals("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee", parsed.credential)
        assertEquals("ws", parsed.transport)
        assertEquals("tls", parsed.security)
        assertEquals("VMess Node", parsed.name)
    }

    @Test
    fun `parses sip002 shadowsocks and rejects plugins`() {
        val basic = ProxyLinkParser.parse("ss://" + b64("aes-256-gcm:secret") + "@1.2.3.4:8388#Node")
        assertNotNull(basic)
        assertEquals(ProxyProtocol.SHADOWSOCKS, basic!!.protocol)
        assertEquals("aes-256-gcm", basic.method)
        assertEquals("secret", basic.credential)
        assertEquals(8388, basic.port)

        val plugin = ProxyLinkParser.parse(
            "ss://" + b64("aes-256-gcm:secret") + "@1.2.3.4:8388?plugin=obfs-local%3Bobfs%3Dhttp#Node",
        )
        assertNotNull(plugin)
        assertNotNull(plugin!!.unsupportedReason)
        assertFalse(ProxyLinkParser.toServer(plugin).isHealthy)
    }

    @Test
    fun `parses legacy shadowsocks link`() {
        val parsed = ProxyLinkParser.parse("ss://" + b64("aes-256-gcm:secret@1.2.3.4:8388") + "#Legacy")
        assertNotNull(parsed)
        assertEquals("1.2.3.4", parsed!!.host)
        assertEquals(8388, parsed.port)
        assertEquals("Legacy", parsed.name)
    }

    @Test
    fun `parses trojan and hysteria2 links`() {
        val trojan = ProxyLinkParser.parse("trojan://p%40ss@trojan.example.com:443?sni=t.example.com#Trojan")!!
        assertEquals(ProxyProtocol.TROJAN, trojan.protocol)
        assertEquals("p@ss", trojan.credential)
        assertEquals("tls", trojan.security)

        val hy2 = ProxyLinkParser.parse(
            "hysteria2://secret@hy.example.com:443?sni=hy.example.com&obfs=salamander&obfs-password=xyz#HY2",
        )!!
        assertEquals(ProxyProtocol.HYSTERIA2, hy2.protocol)
        assertEquals("secret", hy2.credential)
        assertEquals("salamander", hy2.obfs)
        assertEquals("hysteria", hy2.transport)
    }

    @Test
    fun `decodes base64 subscription and plain text subscription`() {
        val links = listOf(
            "vless://abc@one.example.com:443#One",
            "trojan://pass@two.example.com:443#Two",
        )
        val encoded = SubscriptionDecoder.links(b64(links.joinToString("\n")))
        assertEquals(links, encoded)
        val plain = SubscriptionDecoder.links(links.joinToString("\n"))
        assertEquals(links, plain)
    }

    @Test
    fun `rejects malformed and unsupported links`() {
        assertNull(ProxyLinkParser.parse("http://example.com"))
        assertNull(ProxyLinkParser.parse("vless://"))
        assertNull(ProxyLinkParser.parse("vmess://not-base64"))
        assertTrue(SubscriptionDecoder.links("not a subscription").isEmpty())
    }

    @Test
    fun `stable id does not expose credentials`() {
        val link = "vless://secret-id@example.com:443#Node"
        val server = ProxyLinkParser.toServer(ProxyLinkParser.parse(link)!!)
        assertEquals(24, server.id.length)
        assertFalse(server.id.contains("secret"))
        assertEquals(server.id, ProxyLinkParser.toServer(ProxyLinkParser.parse(link)!!).id)
    }
}
