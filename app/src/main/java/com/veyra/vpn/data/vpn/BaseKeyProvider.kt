package com.veyra.vpn.data.vpn

/**
 * Pure helper for the Xray `xray.xudp.basekey` environment value.
 *
 * Xray-core (v1.260327.x vendored here) requires the value to base64url-decode to exactly
 * 32 bytes: `common/xudp: xray.xudp.basekey: invalid value (BaseKey must be 32 bytes)`.
 * This mirrors the proven v2rayNG formula: base64url(no padding) of a 32-byte value derived
 * from the device ANDROID_ID. A previously stored dashed UUID decodes to only 27 bytes and
 * is rejected, which is exactly the failure seen on the device.
 */
object BaseKeyProvider {

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private const val REQUIRED_BYTES = 32

    fun fromAndroidId(androidId: String): String {
        val raw = androidId.toByteArray(Charsets.UTF_8)
        val bytes = ByteArray(REQUIRED_BYTES) // zero-padded, truncated if longer
        raw.copyInto(bytes)
        return encode(bytes)
    }

    /** True only when the value decodes (base64url) to exactly [REQUIRED_BYTES] bytes. */
    fun isValid(value: String): Boolean = decode(value)?.size == REQUIRED_BYTES

    fun encode(bytes: ByteArray): String {
        val builder = StringBuilder((bytes.size + 2) / 3 * 4)
        var i = 0
        while (i + 3 <= bytes.size) {
            val n = ((bytes[i].toInt() and 0xff) shl 16) or
                ((bytes[i + 1].toInt() and 0xff) shl 8) or
                (bytes[i + 2].toInt() and 0xff)
            builder.append(ALPHABET[(n shr 18) and 63])
                .append(ALPHABET[(n shr 12) and 63])
                .append(ALPHABET[(n shr 6) and 63])
                .append(ALPHABET[n and 63])
            i += 3
        }
        val remaining = bytes.size - i
        if (remaining == 1) {
            val n = (bytes[i].toInt() and 0xff) shl 16
            builder.append(ALPHABET[(n shr 18) and 63]).append(ALPHABET[(n shr 12) and 63])
        } else if (remaining == 2) {
            val n = ((bytes[i].toInt() and 0xff) shl 16) or ((bytes[i + 1].toInt() and 0xff) shl 8)
            builder.append(ALPHABET[(n shr 18) and 63])
                .append(ALPHABET[(n shr 12) and 63])
                .append(ALPHABET[(n shr 6) and 63])
        }
        return builder.toString() // no padding, like v2rayNG's Base64.NO_PADDING
    }

    /** Returns null when the value contains characters outside base64url. */
    fun decode(value: String): ByteArray? {
        val cleaned = value.trimEnd('=')
        if (cleaned.isEmpty()) return null
        val out = ByteArray(cleaned.length * 3 / 4 + 1)
        var outIndex = 0
        var buffer = 0
        var bits = 0
        for (character in cleaned) {
            val index = ALPHABET.indexOf(character)
            if (index < 0) return null
            buffer = (buffer shl 6) or index
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out[outIndex++] = ((buffer shr bits) and 0xff).toByte()
            }
        }
        return out.copyOf(outIndex)
    }
}
