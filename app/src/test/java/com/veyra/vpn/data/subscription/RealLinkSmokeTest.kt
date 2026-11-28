package com.veyra.vpn.data.subscription

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import com.veyra.vpn.domain.model.ProxyProtocol
import org.json.JSONObject

/** Reads the real subscription link from an env var so no secret ever enters git. */
class RealLinkSmokeTest {

    @Test
    fun realLink_parses_andBuildsValidXrayConfig() {
        val link = System.getenv("VEYRA_TEST_LINK") ?: return  // not provided: skip silently
        assumeTrue(link.isNotBlank())
        val parsed = ProxyLinkParser.parse(link)
        assertNotNull("real link failed to parse", parsed)
        val server = ProxyLinkParser.toServer(parsed!!)
        assertNull("real link marked unsupported: ${server.unsupportedReason}", server.unsupportedReason)
        assertEquals(ProxyProtocol.VLESS, server.protocol)
        assertTrue(server.host.isNotBlank())
        assertTrue(server.port in 1..65535)
        val config = JSONObject(XrayConfigBuilder.build(server))
        val outbound = config.getJSONArray("outbounds").getJSONObject(0)
        assertEquals("vless", outbound.getString("protocol"))
        val stream = outbound.getJSONObject("streamSettings")
        assertEquals("reality", stream.getString("security"))
        assertTrue(stream.getJSONObject("realitySettings").getString("publicKey").isNotBlank())
        assertEquals("tcp", stream.getString("network"))
    }
}
