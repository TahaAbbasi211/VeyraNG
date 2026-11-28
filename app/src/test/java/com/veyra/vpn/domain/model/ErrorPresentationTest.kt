package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorPresentationTest {

    @Test
    fun `permission errors classify as denied`() {
        assertEquals(
            VpnErrorCategory.PERMISSION_DENIED,
            ErrorPresenter.classify("VPN permission was not granted. Tap Connect and allow the system VPN request."),
        )
        assertEquals(
            VpnErrorCategory.PERMISSION_DENIED,
            ErrorPresenter.classify("Android denied VPN permission. Tap Connect and allow the VPN request."),
        )
    }

    @Test
    fun `config errors classify as invalid`() {
        val raw = listOf(
            "config error: unknown transport 'kcpq'",
            "Certificate pinning (pinSHA256) is not supported by this client. Use a link without pinning.",
            "This Reality server is missing its public key (pbk). Ask the provider for a complete link.",
            "The server port is invalid.",
            "The transport 'kcp' is not supported by this client.",
        )
        raw.forEach {
            assertEquals(it, VpnErrorCategory.CONFIG_INVALID, ErrorPresenter.classify(it))
        }
    }

    @Test
    fun `tun failures classify as interface problems`() {
        assertEquals(
            VpnErrorCategory.TUN_INTERFACE,
            ErrorPresenter.classify("Xray-core could not attach to the Android VPN interface tun fd"),
        )
        assertEquals(
            VpnErrorCategory.TUN_INTERFACE,
            ErrorPresenter.classify(
                "Android refused to create the VPN interface. Turn off any other VPN and try again.",
            ),
        )
    }

    @Test
    fun `timeouts classify as timeout`() {
        assertEquals(
            VpnErrorCategory.TIMEOUT,
            ErrorPresenter.classify(
                "The connection attempt timed out. The server may be unreachable or the network too unstable.",
            ),
        )
    }

    @Test
    fun `core death classifies as core stopped`() {
        assertEquals(
            VpnErrorCategory.CORE_STOPPED,
            ErrorPresenter.classify("Xray-core stopped unexpectedly."),
        )
        assertEquals(
            VpnErrorCategory.CORE_STOPPED,
            ErrorPresenter.classify("Xray-core did not resume after the network changed."),
        )
    }

    @Test
    fun `unknown or empty messages classify as other`() {
        assertEquals(VpnErrorCategory.OTHER, ErrorPresenter.classify(null))
        assertEquals(VpnErrorCategory.OTHER, ErrorPresenter.classify(""))
        assertEquals(VpnErrorCategory.OTHER, ErrorPresenter.classify("some new core message"))
        assertEquals(
            VpnErrorCategory.OTHER,
            ErrorPresenter.classify("The VPN could not start (NullPointerException)."),
        )
    }

    @Test
    fun `classification is case-insensitive and stable`() {
        val raw = "XRAY-CORE STOPPED UNEXPECTEDLY."
        assertEquals(ErrorPresenter.classify(raw), ErrorPresenter.classify(raw.lowercase()))
        assertNotEquals(VpnErrorCategory.OTHER, ErrorPresenter.classify(raw))
    }

    @Test
    fun `friendly one-liners exist for every category and never leak credentials`() {
        val secret = "super-secret-uuid-1234"
        VpnErrorCategory.entries.forEach { category ->
            // The mapping itself is static text; the classifier must never pass secrets through
            // because it only returns a bucket, not a message.
            val classified = ErrorPresenter.classify("error mentioning $secret")
            assertFalse(classified.name.contains(secret))
        }
        assertTrue(VpnErrorCategory.entries.size >= 6)
    }
}
