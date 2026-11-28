package com.veyra.vpn.data.subscription

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

/**
 * The fetcher's validation runs before any network access, so these tests exercise the real
 * privacy guarantees: HTTPS-only URLs and error messages that never embed the URL.
 */
class SubscriptionFetcherTest {

    private val fetcher = SubscriptionFetcher()

    private fun assertFailsWithMessage(url: String, expectedSubstring: String): String {
        try {
            kotlinx.coroutines.runBlocking { fetcher.fetch(url) }
        } catch (error: Throwable) {
            assertTrue(
                "expected IOException but got ${error.javaClass.simpleName}",
                error is IOException,
            )
            val message = error.message ?: ""
            assertTrue(
                "message '$message' did not contain '$expectedSubstring'",
                message.contains(expectedSubstring, ignoreCase = true),
            )
            return message
        }
        fail("fetch('$url') should have failed")
        throw IllegalStateException("unreachable")
    }

    @Test
    fun `rejects plain http subscriptions`() {
        val message = assertFailsWithMessage("http://provider.example.com/sub", "https")
        assertFalse("error must not echo the URL", message.contains("provider.example.com"))
    }

    @Test
    fun `rejects empty and malformed urls without network access`() {
        assertFailsWithMessage("", "url")
        assertFailsWithMessage("not a url at all", "url")
        assertFailsWithMessage("ftp://files.example.com/sub", "https")
        assertFailsWithMessage("javascript:alert(1)", "https")
    }

    @Test
    fun `https urls without a host are rejected`() {
        // URI parsing fails first, which is fine: nothing with a blank host can be fetched.
        assertFailsWithMessage("https://", "url")
    }

    @Test
    fun `error messages never contain the requested url`() {
        val urls = listOf(
            "http://user:pass@provider.example.com/secret-path?token=abc",
            "https://user:pass@provider.example.com/secret-path?token=abc",
        )
        urls.forEach { url ->
            try {
                kotlinx.coroutines.runBlocking { fetcher.fetch(url) }
            } catch (error: IOException) {
                val message = error.message ?: ""
                assertFalse(message.contains("token=abc"))
                assertFalse(message.contains("user:pass"))
                assertFalse(message.contains("secret-path"))
            }
        }
    }

    @Test
    fun `a blank url produces the input guidance message`() {
        val message = assertFailsWithMessage("   ", "url")
        assertEquals("Enter a subscription URL first.", message)
    }
}
