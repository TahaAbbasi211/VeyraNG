package com.veyra.vpn.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretRedactorTest {

    @Test
    fun `share links are removed entirely`() {
        val input = "config for vless://11111111-2222-3333-4444-555555555555@edge.example.com:8443?type=ws&security=tls#Node failed"
        val output = SecretRedactor.redact(input)
        assertFalse(output.contains("11111111"))
        assertFalse(output.contains("edge.example.com"))
        assertTrue(output.contains("vless://[REDACTED-LINK]"))
    }

    @Test
    fun `json credential fields are masked`() {
        val input = """config error near {"id":"11111111-2222-3333-4444-555555555555","password":"p@ss","address":"host"}"""
        val output = SecretRedactor.redact(input)
        assertFalse(output.contains("11111111"))
        assertFalse(output.contains("p@ss"))
        assertTrue(output.contains("\"id\":\"[REDACTED]\""))
        assertTrue(output.contains("\"password\":\"[REDACTED]\""))
    }

    @Test
    fun `url query credentials are masked`() {
        val input = "fetch failed for https://sub.example.com/abc?token=secret123&foo=bar"
        val output = SecretRedactor.redact(input)
        assertFalse(output.contains("secret123"))
        // The https URL matches the share-link rule first and is redacted as a whole —
        // that is the stronger guarantee; either outcome must hide the token.
        assertTrue(
            output.contains("token=[REDACTED]") || output.contains("https://[REDACTED-LINK]"),
        )
    }

    @Test
    fun `bare uuids are masked`() {
        val output = SecretRedactor.redact("lookup failed for 09876543-210f-4abc-9def-1234567890ab")
        assertFalse(output.contains("09876543"))
        assertTrue(output.contains("[REDACTED-UUID]"))
    }

    @Test
    fun `plain error messages survive untouched`() {
        val messages = listOf(
            "The connection attempt timed out. The server may be unreachable or the network too unstable.",
            "Android refused to create the VPN interface. Turn off any other VPN and try again.",
            "Xray-core could not attach to the Android VPN interface.",
            "config error: unknown transport 'kcpq'",
        )
        messages.forEach { assertEquals(it, SecretRedactor.redact(it)) }
    }
}
