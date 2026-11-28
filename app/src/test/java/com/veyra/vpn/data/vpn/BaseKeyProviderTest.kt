package com.veyra.vpn.data.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseKeyProviderTest {

    @Test
    fun `androidId key decodes to exactly 32 bytes like the core requires`() {
        val key = BaseKeyProvider.fromAndroidId("1234567890abcdef")
        // 32 bytes -> base64url without padding -> 43 chars
        assertEquals(43, key.length)
        assertTrue(BaseKeyProvider.isValid(key))
        val decoded = BaseKeyProvider.decode(key)!!
        assertEquals(32, decoded.size)
        // first 16 bytes are the ANDROID_ID chars, rest are zeros
        assertEquals("1234567890abcdef", String(decoded, Charsets.UTF_8).trimEnd('\u0000'))
    }

    @Test
    fun `regression - old dashed-UUID key is rejected by the core and by isValid`() {
        // The exact failure seen on the device: a stored dashed UUID decodes to 27 bytes
        // and the core aborts every start with 'BaseKey must be 32 bytes'.
        val oldKey = "aabbccdd-1122-3344-5566-77889900aabb" // shape of the stored value
        assertEquals(27, BaseKeyProvider.decode(oldKey)!!.size) // why the core said len 27
        assertFalse(BaseKeyProvider.isValid(oldKey))
    }

    @Test
    fun `empty androidId still produces a valid key`() {
        val key = BaseKeyProvider.fromAndroidId("")
        assertTrue(BaseKeyProvider.isValid(key))
    }

    @Test
    fun `invalid values fail validation`() {
        assertFalse(BaseKeyProvider.isValid(""))
        assertFalse(BaseKeyProvider.isValid("short"))
        assertFalse(BaseKeyProvider.isValid("!!!!invalid-characters!!!!"))
        assertFalse(BaseKeyProvider.isValid("abc+def/ghi")) // standard alphabet, not url-safe
    }

    @Test
    fun `encode and decode roundtrip`() {
        val bytes = ByteArray(32) { (it * 7 + 3).toByte() }
        val encoded = BaseKeyProvider.encode(bytes)
        assertTrue(BaseKeyProvider.isValid(encoded))
        org.junit.Assert.assertArrayEquals(bytes, BaseKeyProvider.decode(encoded))
    }

    @Test
    fun `keys are url-safe base64 characters only`() {
        val key = BaseKeyProvider.fromAndroidId("aabbccddeeff0011")
        assertTrue(key.none { it !in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_" })
        assertNotNull(BaseKeyProvider.decode(key))
    }
}
