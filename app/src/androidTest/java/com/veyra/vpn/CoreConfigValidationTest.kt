package com.veyra.vpn

import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.data.subscription.ImportAnalyzer
import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.data.subscription.XrayConfigBuilder
import com.veyra.vpn.data.vpn.XrayEngine
import com.veyra.vpn.domain.model.ServerOrigin
import kotlinx.coroutines.runBlocking
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Asks the REAL bundled core to accept every protocol's generated config: startLoop parses
 * and starts the instance (fd 0 = no TUN attached, nothing dials a server), then stops it.
 * A protocol the core cannot run fails here - the app then marks it unsupported.
 * Every link in this file uses FAKE hosts/keys; nothing real is committed.
 */
class CoreConfigValidationTest {

    private val fakeLinks = listOf(
        "vless://11112222-3333-4444-5555-666677778888@203.0.113.1:443?security=tls&type=ws&path=%2Fws&sni=fake.example.com#T",
        "vless://11112222-3333-4444-5555-666677778888@203.0.113.2:443?security=reality&pbk=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA&sid=ab12&sni=fake.example.com#T",
        vmessLink(),
        "trojan://fakepassword@203.0.113.3:443?sni=fake.example.com#T",
        "ss://" + android.util.Base64.encodeToString("aes-256-gcm:fakepass".toByteArray(), android.util.Base64.NO_WRAP) + "@203.0.113.4:8388#T",
        "hysteria2://fakepassword@203.0.113.5:443?sni=fake.example.com#T",
        "socks5://fakeuser:fakepass@203.0.113.6:1080#T",
        "http://fakeuser:fakepass@203.0.113.7:8080#T",
        wgLink(),
    )

    private fun vmessLink(): String {
        val json = """{"v":"2","ps":"FakeVMess","add":"203.0.113.9","port":"443","id":"11112222-3333-4444-5555-666677778888","aid":"0","scy":"auto","net":"ws","type":"none","host":"fake.example.com","path":"/ws","tls":"tls"}"""
        return "vmess://" + android.util.Base64.encodeToString(json.toByteArray(), android.util.Base64.NO_WRAP)
    }

    private fun wgLink(): String {
        val private = "eCbcXy4yVJNmF9OT8KQD1yeGQYFkC3jt8F9T3bOkG1w=" // 32 bytes when decoded
        val public = "ZMt5PfyFnnHiDOLTKXPAChAaFSLWpVANTOSLclTEn3s="
        fun enc(v: String) = java.net.URLEncoder.encode(v, "UTF-8")
        return "wireguard://203.0.113.8:51820?privateKey=${enc(private)}&publicKey=${enc(public)}" +
            "&address=${enc("10.66.66.2/32")}#T"
    }

    private val handler = object : CoreCallbackHandler {
        override fun startup(): Long = 0L
        override fun shutdown(): Long = 0L
        override fun onEmitStatus(code: Long, message: String): Long = 0L
    }

    @Test
    fun coreAcceptsEveryProtocolConfig() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        XrayEngine.initialize(context) // basekey migration makes this succeed now
        val failures = mutableListOf<String>()
        fakeLinks.forEach { link ->
            val parsed = ProxyLinkParser.parse(link)
            if (parsed == null) {
                failures.add("$link -> parse failed")
                return@forEach
            }
            val server = ProxyLinkParser.toServer(parsed)
            if (server.unsupportedReason != null) {
                failures.add("$link -> marked unsupported: ${server.unsupportedReason}")
                return@forEach
            }
            val config = XrayConfigBuilder.build(server, includeTun = false)
            var controller: CoreController? = null
            try {
                controller = XrayEngine.newController(handler)
                controller.startLoop(config, 0)
                if (!controller.isRunning) {
                    failures.add("$link -> core did not report running")
                } else {
                    Log.e("VeyraVPN", "core accepted ${server.protocol} (${server.id.take(8)}…)")
                }
            } catch (error: Throwable) {
                failures.add("$link -> ${error.message ?: error.javaClass.simpleName}")
            } finally {
                runCatching { controller?.takeIf { it.isRunning }?.stopLoop() }
            }
        }
        assertTrue(
            "protocols rejected by the real core:\n" + failures.joinToString("\n"),
            failures.isEmpty(),
        )
    }

    @Test
    fun manualServersSurviveSubscriptionRefresh() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = org.koin.core.context.GlobalContext.get()
            .get<ServerRepository>()
        val fakeLink = "vless://11112222-3333-4444-5555-666677778888@203.0.113.77:443?security=tls#ManualFake"
        val added = repo.addManualLinks(listOf(fakeLink))
        assertTrue("manual add failed: $added", added is com.veyra.vpn.domain.repository.ManualImportResult.Success && added.added == 1)
        val manualId = ProxyLinkParser.toServer(
            ProxyLinkParser.parse(fakeLink)!!,
            ServerOrigin.MANUAL,
        ).id
        // A subscription import (no network needed if it fails - what matters is manual data)
        repo.importSubscription("https://fake.invalid/sub-that-fails")
        val stillThere = repo.servers.value.any { it.id == manualId && it.origin == ServerOrigin.MANUAL }
        assertTrue("manual server was wiped by a subscription refresh", stillThere)
        repo.deleteManual(manualId)
        assertTrue(repo.servers.value.none { it.id == manualId })
    }
}
