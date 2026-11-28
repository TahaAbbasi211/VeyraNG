package com.veyra.vpn.ui.manual

import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.ui.manual.ManualField
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.ServerOrigin
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Form state -> share link -> parser -> XrayConfigBuilder, for every protocol.
 * All hosts/UUIDs/keys are FAKE; nothing real appears here.
 */
class ManualFormStateTest {

    private fun base(
        protocol: ProxyProtocol,
        modify: (ManualFormState) -> ManualFormState = { it },
    ): ManualFormState = modify(
        ManualFormState(
            protocol = protocol,
            name = "FakeNode",
            address = "203.0.113.10",
            port = "443",
        ),
    )

    private fun config(state: ManualFormState): JSONObject {
        val link = state.toLink() ?: throw AssertionError("state should be valid")
        val parsed = ProxyLinkParser.parse(link) ?: throw AssertionError("link should parse: $link")
        val server = ProxyLinkParser.toServer(parsed, ServerOrigin.MANUAL)
        assertNull(server.unsupportedReason)
        return JSONObject(com.veyra.vpn.data.subscription.XrayConfigBuilder.build(server, includeTun = false))
    }

    // ---------- validation ----------

    @Test
    fun `invalid port and address are flagged`() {
        val bad = base(ProxyProtocol.VLESS) { it.copy(port = "0", address = "") }
        val errors = bad.invalidFields()
        assertTrue(ManualField.PORT in errors)
        assertTrue(ManualField.ADDRESS in errors)
        assertFalse(bad.isValid())
    }

    @Test
    fun `bad uuid is flagged for vless`() {
        val bad = base(ProxyProtocol.VLESS) { it.copy(uuid = "not-a-uuid") }
        assertTrue(ManualField.UUID in bad.invalidFields())
        assertTrue(base(ProxyProtocol.VLESS) { it.copy(uuid = "11112222-3333-4444-5555-666677778888") }.isValid())
    }

    @Test
    fun `reality without public key is flagged`() {
        val bad = base(ProxyProtocol.VLESS) {
            it.copy(uuid = "11112222-3333-4444-5555-666677778888", security = "reality")
        }
        assertTrue(ManualField.REALITY_PUBLIC_KEY in bad.invalidFields())
    }

    @Test
    fun `wireguard key length is enforced - 27-byte dashed uuid fails like the core would`() {
        val dashed = base(ProxyProtocol.WIREGUARD) {
            it.copy(privateKey = "11112222-3333-4444-5555-666677778888") // decodes to 27 bytes
        }
        assertTrue(ManualField.WG_PRIVATE_KEY in dashed.invalidFields())
        val good = base(ProxyProtocol.WIREGUARD) {
            it.copy(
                privateKey = "eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=", // 32 bytes
                peerPublicKey = "ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s=",
                localAddress = "10.66.66.2/32",
            )
        }
        assertTrue(good.isValid())
    }

    @Test
    fun `trojan without password is flagged`() {
        val bad = base(ProxyProtocol.TROJAN) { it.copy(password = "") }
        assertTrue(ManualField.PASSWORD in bad.invalidFields())
    }

    // ---------- VLESS ----------

    @Test
    fun `vless ws tls form produces the same config as a hand-written link`() {
        val state = base(ProxyProtocol.VLESS) {
            it.copy(
                uuid = "11112222-3333-4444-5555-666677778888",
                network = "ws",
                path = "/fakepath",
                hostHeader = "fake.example.com",
                security = "tls",
                sni = "fake.example.com",
                fingerprint = "chrome",
            )
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("vless", outbound.getString("protocol"))
        assertEquals("203.0.113.10", outbound.getJSONObject("settings").getString("address"))
        assertEquals("ws", outbound.getJSONObject("streamSettings").getString("network"))
        assertEquals("tls", outbound.getJSONObject("streamSettings").getString("security"))
        assertEquals("fake.example.com", outbound.getJSONObject("streamSettings").getJSONObject("tlsSettings").getString("serverName"))
    }

    @Test
    fun `vless reality form carries reality settings`() {
        val state = base(ProxyProtocol.VLESS) {
            it.copy(
                uuid = "11112222-3333-4444-5555-666677778888",
                security = "reality",
                sni = "fake.example.com",
                publicKey = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                shortId = "abcd",
                fingerprint = "chrome",
            )
        }
        val stream = config(state).getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings")
        assertEquals("reality", stream.getString("security"))
        assertEquals("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA", stream.getJSONObject("realitySettings").getString("publicKey"))
        assertEquals("abcd", stream.getJSONObject("realitySettings").getString("shortId"))
    }

    // ---------- VMess ----------

    @Test
    fun `vmess form builds base64 json that parses to vmess config`() {
        val state = base(ProxyProtocol.VMESS) {
            it.copy(
                uuid = "11112222-3333-4444-5555-666677778888",
                alterId = "0",
                vmessSecurity = "auto",
                network = "ws",
                path = "/fakepath",
                security = "tls",
                sni = "fake.example.com",
            )
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("vmess", outbound.getString("protocol"))
        assertEquals("auto", outbound.getJSONObject("settings").getString("security"))
        assertEquals("ws", outbound.getJSONObject("streamSettings").getString("network"))
    }

    // ---------- Trojan ----------

    @Test
    fun `trojan form carries password and tls`() {
        val state = base(ProxyProtocol.TROJAN) {
            it.copy(password = "fakepass", sni = "fake.example.com", security = "tls")
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("trojan", outbound.getString("protocol"))
        assertEquals("fakepass", outbound.getJSONObject("settings").getString("password"))
    }

    // ---------- Shadowsocks ----------

    @Test
    fun `shadowsocks form builds legacy link with method and password`() {
        val state = base(ProxyProtocol.SHADOWSOCKS) {
            it.copy(ssMethod = "chacha20-poly1305", password = "fakepass", port = "8388")
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("shadowsocks", outbound.getString("protocol"))
        assertEquals("chacha20-poly1305", outbound.getJSONObject("settings").getString("method"))
        assertEquals("fakepass", outbound.getJSONObject("settings").getString("password"))
    }

    // ---------- SOCKS / HTTP ----------

    @Test
    fun `socks form keeps credentials`() {
        val state = base(ProxyProtocol.SOCKS) {
            it.copy(port = "1080", username = "fakeuser", userPassword = "fakepass")
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("socks", outbound.getString("protocol"))
        val users = outbound.getJSONObject("settings").getJSONArray("servers").getJSONObject(0).getJSONArray("users")
        assertEquals("fakeuser", users.getJSONObject(0).getString("user"))
        assertEquals("fakepass", users.getJSONObject(0).getString("pass"))
    }

    @Test
    fun `http form with tls toggle gets tls stream`() {
        val state = base(ProxyProtocol.HTTP) {
            it.copy(port = "8888", username = "fakeuser", userPassword = "fakepass", tls = true)
        }
        val stream = config(state).getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings")
        assertEquals("tls", stream.getString("security"))
    }

    // ---------- Hysteria2 ----------

    @Test
    fun `hysteria2 form carries obfs and password`() {
        val state = base(ProxyProtocol.HYSTERIA2) {
            it.copy(password = "fakepass", obfs = "salamander", obfsPassword = "fakeobfs")
        }
        val stream = config(state).getJSONArray("outbounds").getJSONObject(0).getJSONObject("streamSettings")
        assertEquals("hysteria", stream.getString("network"))
        assertEquals("fakepass", stream.getJSONObject("hysteriaSettings").getString("auth"))
        assertTrue(stream.getJSONObject("finalmask").getJSONArray("udp").length() > 0)
    }

    // ---------- WireGuard ----------

    @Test
    fun `wireguard form builds wireguard outbound without streamSettings`() {
        val state = base(ProxyProtocol.WIREGUARD) {
            it.copy(
                port = "51820",
                privateKey = "eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=",
                peerPublicKey = "ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s=",
                localAddress = "10.66.66.2/32",
                reserved = "7,8,9",
            )
        }
        val outbound = config(state).getJSONArray("outbounds").getJSONObject(0)
        assertEquals("wireguard", outbound.getString("protocol"))
        val settings = outbound.getJSONObject("settings")
        assertEquals("203.0.113.10:51820", settings.getJSONArray("peers").getJSONObject(0).getString("endpoint"))
        assertEquals(3, settings.getJSONArray("reserved").length())
        assertFalse(outbound.has("streamSettings"))
    }

    // ---------- Edit round trip ----------

    @Test
    fun `fromServer round trip keeps values editable`() {
        val link = "vless://11112222-3333-4444-5555-666677778888@203.0.113.10:443?type=ws&path=%2Ffake&security=tls&sni=fake.example.com#Fake"
        val edited = ManualFormState.fromServer(link, "Fake")!!
            .copy(sni = "other.fake.example.com")
        val regenerated = edited.toLink()!!
        val reparsed = ProxyLinkParser.parse(regenerated)!!
        assertEquals("other.fake.example.com", reparsed.sni)
        assertEquals("11112222-3333-4444-5555-666677778888", reparsed.credential)
        assertEquals("/fake", reparsed.path)
    }

    @Test
    fun `fromServer handles socks and wireguard`() {
        val socks = ManualFormState.fromServer("socks5://fakeu:fakep@203.0.113.20:1080#S", "S")!!
        assertEquals(ProxyProtocol.SOCKS, socks.protocol)
        assertEquals("fakeu", socks.username)
        assertEquals("fakep", socks.userPassword)

        val wg = ManualFormState.fromServer(
            "wireguard://203.0.113.30:51820?privateKey=eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w%3D&publicKey=ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s%3D&address=10.66.66.2%2F32#WG",
            "WG",
        )!!
        assertEquals(ProxyProtocol.WIREGUARD, wg.protocol)
        assertTrue(wg.isValid())
        assertNotNull(wg.toLink())
    }

    @Test
    fun `encoder round trips`() {
        val text = "Fake payload with unicode: Veyra-123"
        val encoded = ProxyLinkParser.encodeBase64(text.toByteArray(Charsets.UTF_8))
        assertEquals(text, ProxyLinkParser.decodeBase64(encoded))
        val bytes = ByteArray(32) { (it * 7 + 1).toByte() }
        org.junit.Assert.assertArrayEquals(bytes, ProxyLinkParser.decodeBase64ToBytes(ProxyLinkParser.encodeBase64(bytes)))
    }

    @Test
    fun `name defaults to address port when blank`() {
        val state = base(ProxyProtocol.VLESS) {
            it.copy(
                name = "",
                uuid = "11112222-3333-4444-5555-666677778888",
                port = "443",
            )
        }
        val link = state.toLink()!!
        val parsed = ProxyLinkParser.parse(link)!!
        assertEquals("203.0.113.10:443", parsed.name)
    }
}
