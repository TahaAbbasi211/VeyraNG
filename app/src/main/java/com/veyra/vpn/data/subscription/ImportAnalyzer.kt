package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server

/**
 * Pure classification of user-supplied text (clipboard, file, paste field):
 * a subscription URL, one or more share links, or a rejected input.
 */
sealed interface ImportInput {
    data class Subscription(val url: String) : ImportInput
    data class Links(val values: List<String>, val skipped: Int) : ImportInput
    data class Rejected(val reason: String) : ImportInput
}

object ImportAnalyzer {

    private val linkSchemes = listOf(
        "vless://", "vmess://", "trojan://", "ss://", "hysteria2://", "hy2://",
        "socks5://", "socks://", "wireguard://",
    )

    fun analyze(raw: String): ImportInput {
        val lines = raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ImportInput.Rejected("The input is empty.")
        val links = lines.filter { line -> linkSchemes.any { line.startsWith(it, ignoreCase = true) } }
        val plainUrls = lines.filter { line ->
            (line.startsWith("http://", true) || line.startsWith("https://", true)) &&
                !linkSchemes.contains(line)
        }
        val proxyLinks = plainUrls.filter { ProxyLinkParser.parse(it) != null }
        return when {
            links.isNotEmpty() -> {
                // Mixed input: keep every standard link plus http(s) lines that parse as
                // proxy links; everything else is reported as skipped.
                val values = lines.filter { line ->
                    linkSchemes.any { line.startsWith(it, ignoreCase = true) } ||
                        (line.startsWith("http://", true) && ProxyLinkParser.parse(line) != null)
                }
                ImportInput.Links(values = values, skipped = lines.size - values.size)
            }
            proxyLinks.isNotEmpty() -> ImportInput.Links(
                values = proxyLinks,
                skipped = lines.size - proxyLinks.size,
            )
            plainUrls.size == 1 && lines.size == 1 -> ImportInput.Subscription(plainUrls[0])
            else -> ImportInput.Rejected("No supported link or subscription URL found in the input.")
        }
    }

    /**
     * Merges newly parsed servers into an existing list by stable id.
     * Existing entries win (manual edits are never overwritten by a re-import).
     */
    data class MergePlan(val servers: List<Server>, val added: Int, val duplicates: Int)

    fun merge(existing: List<Server>, parsed: List<Server>): MergePlan {
        val ids = existing.map { it.id }.toMutableSet()
        var duplicates = 0
        val fresh = parsed.filter { candidate ->
            if (ids.contains(candidate.id)) {
                duplicates++
                false
            } else {
                ids.add(candidate.id)
                true
            }
        }
        return MergePlan(servers = existing + fresh, added = fresh.size, duplicates = duplicates)
    }

    /** True when the embedded core genuinely runs this protocol (see XrayConfigBuilder). */
    fun isCoreRunnable(protocol: ProxyProtocol): Boolean = when (protocol) {
        ProxyProtocol.TUIC -> false
        else -> true
    }
}
