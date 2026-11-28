package com.veyra.vpn.domain.model

/**
 * Pure redaction for anything written to logs (logcat or the app-private error file).
 * Share links, credentials and subscription URLs must never reach a log line, even though
 * the file itself never leaves the device.
 */
object SecretRedactor {

    private val shareLink = Regex(
        pattern = "(?i)\\b(?:vless|vmess|trojan|ss|hysteria2|hy2|tuic|socks5?|https?)://\\S+",
    )
    private val jsonCredentialField = Regex(
        pattern = "(\"(?:id|password|pass|token|secret|pbk|privateKey|private_key|keyword|uuid|suid|obfs-password)\"\\s*:\\s*\")(?:[^\"]*)(\")",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val queryCredential = Regex(
        pattern = "([?&](?:id|password|pass|token|secret|key|pbk|obfs-password)\\s*=)[^\\s&]+",
        options = setOf(RegexOption.IGNORE_CASE),
    )
    private val uuid = Regex(
        pattern = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
    )

    fun redact(text: String): String {
        var output = shareLink.replace(text) { match ->
            val scheme = match.value.substringBefore("://")
            "$scheme://[REDACTED-LINK]"
        }
        output = jsonCredentialField.replace(output) { "${it.groupValues[1]}[REDACTED]\"" }
        output = queryCredential.replace(output) { match -> "${match.groupValues[1]}[REDACTED]" }
        output = uuid.replace(output, "[REDACTED-UUID]")
        return output
    }
}
