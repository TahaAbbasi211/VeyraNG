package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/** A parsed share link. Credentials stay in memory and are never logged or displayed. */
data class ParsedProxy(
    val protocol: ProxyProtocol,
    val name: String,
    val host: String,
    val port: Int,
    val rawLink: String,
    val credential: String = "",
    val method: String? = null,
    val transport: String = "tcp",
    val security: String = "none",
    val sni: String? = null,
    val hostHeader: String? = null,
    val path: String? = null,
    val serviceName: String? = null,
    val mode: String? = null,
    val extra: String? = null,
    val flow: String? = null,
    val fingerprint: String? = null,
    val publicKey: String? = null,
    val shortId: String? = null,
    val spiderX: String? = null,
    val alpn: String? = null,
    val allowInsecure: Boolean = false,
    val headerType: String? = null,
    val alterId: Int = 0,
    val vmessSecurity: String? = null,
    val obfs: String? = null,
    val obfsPassword: String? = null,
    val mport: String? = null,
    val pinSha256: String? = null,
    val unsupportedReason: String? = null,
)

object ProxyLinkParser {

    private val supportedSchemes = listOf("vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://")

    fun parse(rawLink: String): ParsedProxy? {
        val link = rawLink.trim()
        if (link.isEmpty() || supportedSchemes.none { link.startsWith(it, ignoreCase = true) }) return null
        return runCatching {
            when {
                link.startsWith("vless://", true) -> parseVless(link)
                link.startsWith("vmess://", true) -> parseVmess(link)
                link.startsWith("trojan://", true) -> parseTrojan(link)
                link.startsWith("ss://", true) -> parseShadowsocks(link)
                link.startsWith("hysteria2://", true) || link.startsWith("hy2://", true) -> parseHysteria2(link)
                else -> null
            }
        }.getOrNull()
    }

    fun toServer(proxy: ParsedProxy): Server {
        val unsupported = proxy.unsupportedReason ?: if (!proxy.pinSha256.isNullOrBlank()) {
            "Certificate pinning (pinSHA256) is not supported by this client."
        } else {
            null
        }
        return Server(
            id = stableId(proxy.rawLink),
            name = proxy.name,
            countryCode = "ZZ",
            city = proxy.host,
            protocol = proxy.protocol,
            latencyMs = null,
            isHealthy = unsupported == null,
            rawLink = proxy.rawLink,
            host = proxy.host,
            port = proxy.port,
            unsupportedReason = unsupported,
        )
    }

    private fun parseVless(link: String): ParsedProxy? {
        val uri = uriOf(link) ?: return null
        val host = hostOf(uri, link) ?: return null
        val port = portOf(uri, link, 443)
        val query = queryOf(uri)
        val security = query["security"]?.lowercase().orEmpty().ifBlank { "none" }
        return ParsedProxy(
            protocol = ProxyProtocol.VLESS,
            name = nameOf(uri, host, port),
            host = host,
            port = port,
            rawLink = link,
            credential = decode(uri.rawUserInfo.orEmpty()),
            method = query["encryption"] ?: "none",
            transport = query["type"]?.lowercase().orEmpty().ifBlank { "tcp" },
            security = security,
            sni = query["sni"] ?: query["host"],
            hostHeader = query["host"],
            path = query["path"],
            serviceName = query["serviceName"],
            mode = query["mode"],
            extra = query["extra"],
            flow = query["flow"],
            fingerprint = query["fp"],
            publicKey = query["pbk"],
            shortId = query["sid"],
            spiderX = query["spx"],
            alpn = query["alpn"],
            allowInsecure = insecure(query),
            headerType = query["headerType"],
        )
    }

    private fun parseTrojan(link: String): ParsedProxy? {
        val uri = uriOf(link) ?: return null
        val host = hostOf(uri, link) ?: return null
        val port = portOf(uri, link, 443)
        val query = queryOf(uri)
        return ParsedProxy(
            protocol = ProxyProtocol.TROJAN,
            name = nameOf(uri, host, port),
            host = host,
            port = port,
            rawLink = link,
            credential = decode(uri.rawUserInfo.orEmpty()),
            transport = query["type"]?.lowercase().orEmpty().ifBlank { "tcp" },
            security = query["security"]?.lowercase().orEmpty().ifBlank { "tls" },
            sni = query["sni"] ?: query["peer"] ?: query["host"],
            hostHeader = query["host"],
            path = query["path"],
            serviceName = query["serviceName"],
            mode = query["mode"],
            flow = query["flow"],
            fingerprint = query["fp"],
            alpn = query["alpn"],
            allowInsecure = insecure(query),
            headerType = query["headerType"],
        )
    }

    private fun parseShadowsocks(link: String): ParsedProxy? {
        val withoutScheme = link.substringAfter("://")
        val fragment = withoutScheme.substringAfterLast('#', "")
        val withoutFragment = withoutScheme.substringBefore('#')
        val queryIndex = withoutFragment.indexOf('?')
        val query = if (queryIndex >= 0) queryOf(withoutFragment.substring(queryIndex + 1)) else emptyMap()
        val body = if (queryIndex >= 0) withoutFragment.substring(0, queryIndex) else withoutFragment
        val at = body.lastIndexOf('@')
        if (at < 0) {
            val decoded = decodeBase64(body)
            val legacyAt = decoded.lastIndexOf('@')
            if (legacyAt < 0) return null
            return buildSs(link, decoded.substring(0, legacyAt), decoded.substring(legacyAt + 1), fragment, query)
        }
        return buildSs(link, body.substring(0, at), body.substring(at + 1), fragment, query)
    }

    private fun buildSs(
        link: String,
        rawUserInfo: String,
        authority: String,
        fragment: String,
        query: Map<String, String>,
    ): ParsedProxy? {
        val userInfo = if (rawUserInfo.contains(':')) decode(rawUserInfo) else decodeBase64(rawUserInfo)
        val separator = userInfo.indexOf(':')
        if (separator <= 0) return null
        val method = userInfo.substring(0, separator).lowercase()
        val password = userInfo.substring(separator + 1)
        val endpoint = splitHostPort(authority) ?: return null
        val plugin = query["plugin"].orEmpty()
        val unsupported = if (plugin.isNotBlank()) {
            "Shadowsocks plugin '$plugin' is not supported by this client."
        } else {
            null
        }
        val name = decode(fragment).ifBlank { endpoint.first + ":" + endpoint.second }
        return ParsedProxy(
            protocol = ProxyProtocol.SHADOWSOCKS,
            name = name,
            host = endpoint.first,
            port = endpoint.second,
            rawLink = link,
            credential = password,
            method = method,
            unsupportedReason = unsupported,
        )
    }

    private fun parseHysteria2(link: String): ParsedProxy? {
        val uri = uriOf(link) ?: return null
        val host = hostOf(uri, link) ?: return null
        val port = portOf(uri, link, 443)
        val query = queryOf(uri)
        val obfs = query["obfs"]?.takeIf { !it.equals("none", true) && it.isNotBlank() }
        return ParsedProxy(
            protocol = ProxyProtocol.HYSTERIA2,
            name = nameOf(uri, host, port),
            host = host,
            port = port,
            rawLink = link,
            credential = decode(uri.rawUserInfo.orEmpty()),
            transport = "hysteria",
            security = query["security"]?.lowercase().orEmpty().ifBlank { "tls" },
            sni = query["sni"] ?: query["peer"],
            path = query["path"],
            alpn = query["alpn"] ?: "h3",
            allowInsecure = insecure(query),
            obfs = obfs,
            obfsPassword = query["obfs-password"],
            mport = query["mport"],
            pinSha256 = query["pinSHA256"],
        )
    }

    private fun parseVmess(link: String): ParsedProxy? {
        val payload = link.substringAfter("vmess://").substringBefore('#')
        val jsonText = decodeBase64(payload)
        if (jsonText.isBlank()) return null
        val json = JSONObject(jsonText)
        val host = json.optString("add").trim()
        val port = json.optString("port").toIntOrNull() ?: json.optInt("port", -1)
        val id = json.optString("id").trim()
        if (host.isBlank() || port !in 1..65535 || id.isBlank()) return null
        val network = json.optString("net").lowercase().ifBlank { "tcp" }
        val headerType = json.optString("type").ifBlank { null }
        val tls = json.optString("tls").lowercase()
        val path = json.optString("path").ifBlank { null }
        val hostHeader = json.optString("host").ifBlank { null }
        val name = json.optString("ps").ifBlank { host + ":" + port }
        return ParsedProxy(
            protocol = ProxyProtocol.VMESS,
            name = name,
            host = host,
            port = port,
            rawLink = link,
            credential = id,
            method = json.optString("scy").ifBlank { "auto" },
            transport = network,
            security = when (tls) { "tls" -> "tls"; "reality" -> "reality"; else -> "none" },
            sni = json.optString("sni").ifBlank { hostHeader },
            hostHeader = hostHeader,
            path = path,
            serviceName = if (network == "grpc") path else null,
            mode = if (network == "grpc") headerType else null,
            fingerprint = json.optString("fp").ifBlank { null },
            alpn = json.optString("alpn").ifBlank { null },
            allowInsecure = json.optString("allowInsecure") == "1" || json.optBoolean("allowInsecure", false),
            headerType = headerType,
            alterId = json.optString("aid").toIntOrNull() ?: 0,
            vmessSecurity = json.optString("scy").ifBlank { "auto" },
        )
    }

    private fun uriOf(link: String): URI? = runCatching { URI(fixIllegalUrl(link)) }.getOrNull()

    private fun fixIllegalUrl(link: String): String = link
        .replace(" ", "%20")
        .replace("|", "%7C")
        .replace("{", "%7B")
        .replace("}", "%7D")

    private fun hostOf(uri: URI, link: String): String? {
        uri.host?.takeIf { it.isNotBlank() }?.let { return it.removeSurrounding("[", "]") }
        return splitHostPort(authorityOf(link))?.first
    }

    private fun portOf(uri: URI, link: String, default: Int): Int {
        if (uri.port in 1..65535) return uri.port
        return splitHostPort(authorityOf(link))?.second ?: default
    }

    private fun authorityOf(link: String): String = link.substringAfter("://")
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('@')

    private fun splitHostPort(authority: String): Pair<String, Int>? {
        val value = authority.trim()
        if (value.isBlank()) return null
        if (value.startsWith("[")) {
            val close = value.indexOf(']')
            if (close < 0) return null
            val host = value.substring(1, close)
            val port = value.substring(close + 1).removePrefix(":").toIntOrNull() ?: return null
            return host to port
        }
        val colon = value.lastIndexOf(':')
        if (colon <= 0) return null
        val host = value.substring(0, colon).trim()
        val port = value.substring(colon + 1).trim().toIntOrNull() ?: return null
        if (host.isBlank() || port !in 1..65535) return null
        return host to port
    }

    private fun queryOf(uri: URI): Map<String, String> {
        val raw = uri.rawQuery ?: return emptyMap()
        return raw.split('&').mapNotNull { part ->
            if (!part.contains('=')) return@mapNotNull null
            val index = part.indexOf('=')
            decode(part.substring(0, index)) to decode(part.substring(index + 1))
        }.toMap()
    }

    private fun queryOf(rawQuery: String): Map<String, String> = rawQuery.split('&').mapNotNull { part ->
        if (!part.contains('=')) return@mapNotNull null
        val index = part.indexOf('=')
        decode(part.substring(0, index)) to decode(part.substring(index + 1))
    }.toMap()

    private fun nameOf(uri: URI, host: String, port: Int): String =
        decode(uri.rawFragment.orEmpty()).ifBlank { host + ":" + port }

    private fun insecure(query: Map<String, String>): Boolean =
        query["insecure"] == "1" || query["allowInsecure"] == "1" || query["allow_insecure"] == "1"

    private fun decode(value: String): String = runCatching {
        URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8.name())
    }.getOrDefault(value)

    /** Pure Kotlin base64 decoder so the parser also works on API 24-25 (java.util.Base64 is API 26+). */
    fun decodeBase64(value: String): String {
        val cleaned = value.filterNot { it.isWhitespace() }
            .replace('-', '+')
            .replace('_', '/')
        if (cleaned.isEmpty()) return ""
        val padding = (4 - cleaned.length % 4) % 4
        if (padding == 3) return ""
        val output = ByteArrayOutputStream(cleaned.length * 3 / 4)
        var buffer = 0
        var bits = 0
        for (character in cleaned) {
            if (character == '=') break
            val index = BASE64_ALPHABET.indexOf(character)
            if (index < 0) return ""
            buffer = (buffer shl 6) or index
            bits += 6
            if (bits >= 8) {
                bits -= 8
                output.write((buffer shr bits) and 0xff)
            }
        }
        return String(output.toByteArray(), StandardCharsets.UTF_8)
    }

    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private fun stableId(rawLink: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(rawLink.toByteArray(StandardCharsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}

/** Decodes a subscription body (base64 or plain text) into individual share links. */
object SubscriptionDecoder {
    fun links(body: String): List<String> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()
        val direct = trimmed.lineSequence().map { it.trim() }.filter { isShareLink(it) }.toList()
        if (direct.isNotEmpty()) return direct
        val decoded = ProxyLinkParser.decodeBase64(trimmed)
        return decoded.lineSequence().map { it.trim() }.filter { isShareLink(it) }.toList()
    }

    private fun isShareLink(value: String): Boolean = listOf(
        "vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://",
    ).any { value.startsWith(it, ignoreCase = true) }
}
