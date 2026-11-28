package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import org.json.JSONArray
import org.json.JSONObject

/** Builds the Xray-core JSON configuration used by [VeyraVpnService]. */
object XrayConfigBuilder {

    private const val USER_LEVEL = 8

    /**
     * @param includeTun whether the tun inbound is included (false for delay probes).
     * @param bypassLan when true, private/LAN IP ranges are routed to the direct outbound
     *   ("bypass local network" setting); when false they go through the proxy.
     */
    fun build(server: Server, includeTun: Boolean = true, bypassLan: Boolean = true): String {
        val proxy = ProxyLinkParser.parse(server.rawLink)
            ?: throw IllegalArgumentException("This server has no valid share link. Remove it and import the subscription again.")
        proxy.unsupportedReason?.let { throw IllegalArgumentException(it) }
        if (proxy.host.isBlank()) throw IllegalArgumentException("The server address is empty.")
        if (proxy.port !in 1..65535) throw IllegalArgumentException("The server port is invalid.")
        if (proxy.credential.isBlank()) throw IllegalArgumentException("The server credential is missing from its share link.")
        if (!proxy.pinSha256.isNullOrBlank()) {
            throw IllegalArgumentException("Certificate pinning (pinSHA256) is not supported by this client. Use a link without pinning.")
        }

        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "warning"))
        root.put("stats", JSONObject())
        root.put("policy", JSONObject().put("system", JSONObject()
            .put("statsInboundUplink", true)
            .put("statsInboundDownlink", true)
            .put("statsOutboundUplink", true)
            .put("statsOutboundDownlink", true)))

        val inbounds = JSONArray()
        if (includeTun) inbounds.put(tunInbound())
        root.put("inbounds", inbounds)

        val outbounds = JSONArray()
        outbounds.put(proxyOutbound(proxy))
        outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom").put("settings", JSONObject()))
        outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole").put("settings", JSONObject()))
        root.put("outbounds", outbounds)

        val routing = JSONObject().put("domainStrategy", "AsIs")
        if (bypassLan) {
            routing.put(
                "rules",
                JSONArray().put(
                    JSONObject()
                        .put("type", "field")
                        .put("outboundTag", "direct")
                        .put(
                            "ip",
                            JSONArray()
                                .put("10.0.0.0/8")
                                .put("172.16.0.0/12")
                                .put("192.168.0.0/16")
                                .put("127.0.0.0/8")
                                .put("169.254.0.0/16")
                                .put("::1/128")
                                .put("fc00::/7")
                                .put("fe80::/10"),
                        ),
                ),
            )
        }
        root.put("routing", routing)

        return root.toString()
    }

    private fun tunInbound(): JSONObject = JSONObject()
        .put("tag", "tun")
        .put("protocol", "tun")
        .put("settings", JSONObject()
            .put("name", "xray0")
            .put("MTU", 1500)
            .put("userLevel", USER_LEVEL))
        .put("sniffing", JSONObject()
            .put("enabled", true)
            .put("destOverride", JSONArray().put("http").put("tls").put("quic"))
            .put("routeOnly", false))

    private fun proxyOutbound(proxy: ParsedProxy): JSONObject {
        val outbound = JSONObject()
        outbound.put("tag", "proxy")
        when (proxy.protocol) {
            ProxyProtocol.VLESS -> {
                outbound.put("protocol", "vless")
                outbound.put("settings", JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                    .put("id", proxy.credential)
                    .put("encryption", proxy.method ?: "none")
                    .put("level", USER_LEVEL)
                    .apply { if (!proxy.flow.isNullOrBlank()) put("flow", proxy.flow) })
            }
            ProxyProtocol.VMESS -> {
                outbound.put("protocol", "vmess")
                outbound.put("settings", JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                    .put("id", proxy.credential)
                    .put("alterId", proxy.alterId)
                    .put("security", proxy.vmessSecurity ?: "auto")
                    .put("level", USER_LEVEL))
            }
            ProxyProtocol.TROJAN -> {
                outbound.put("protocol", "trojan")
                outbound.put("settings", JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                    .put("password", proxy.credential)
                    .put("level", USER_LEVEL))
            }
            ProxyProtocol.SHADOWSOCKS -> {
                outbound.put("protocol", "shadowsocks")
                outbound.put("settings", JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                    .put("password", proxy.credential)
                    .put("method", proxy.method ?: "aes-256-gcm")
                    .put("level", USER_LEVEL))
            }
            ProxyProtocol.HYSTERIA2 -> {
                outbound.put("protocol", "hysteria")
                outbound.put("settings", JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                    .put("version", 2))
            }
            ProxyProtocol.SOCKS -> {
                outbound.put("protocol", "socks")
                val servers = JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                val credential = proxy.credential
                if (credential.contains(':')) {
                    servers.put(
                        "users",
                        JSONArray().put(
                            JSONObject()
                                .put("user", credential.substringBefore(':'))
                                .put("pass", credential.substringAfter(':')),
                        ),
                    )
                }
                outbound.put("settings", JSONObject().put("servers", JSONArray().put(servers)))
            }
            ProxyProtocol.HTTP -> {
                outbound.put("protocol", "http")
                val servers = JSONObject()
                    .put("address", proxy.host)
                    .put("port", proxy.port)
                val credential = proxy.credential
                if (credential.contains(':')) {
                    servers.put(
                        "users",
                        JSONArray().put(
                            JSONObject()
                                .put("user", credential.substringBefore(':'))
                                .put("pass", credential.substringAfter(':')),
                        ),
                    )
                }
                outbound.put("settings", JSONObject().put("servers", JSONArray().put(servers)))
            }
            ProxyProtocol.WIREGUARD -> {
                outbound.put("protocol", "wireguard")
                val settings = JSONObject()
                    .put("secretKey", proxy.credential)
                    .put("peers", JSONArray().put(
                        JSONObject()
                            .put("publicKey", proxy.publicKey)
                            .put("allowedIps", JSONArray().put("0.0.0.0/0").put("::/0"))
                            .put("endpoint", "${proxy.host}:${proxy.port}"),
                    ))
                proxy.path?.takeIf { it.isNotBlank() }?.let { address ->
                    settings.put("address", JSONArray(address.split(',').map { it.trim() }.filter { it.isNotEmpty() }))
                }
                proxy.obfs?.takeIf { it.isNotBlank() }?.let { settings.putOpt("peerPreSharedKey", it) }
                proxy.extra?.takeIf { it.isNotBlank() }?.let { reserved ->
                    val parts = reserved.split(',').mapNotNull { it.trim().toIntOrNull() }
                    if (parts.isNotEmpty()) settings.put("reserved", JSONArray(parts))
                }
                outbound.put("settings", settings)
            }
            ProxyProtocol.TUIC -> throw IllegalArgumentException("TUIC is not supported by Xray-core.")
        }
        if (proxy.protocol != ProxyProtocol.WIREGUARD) {
            outbound.put("streamSettings", streamSettings(proxy))
        }
        return outbound
    }

    private fun streamSettings(proxy: ParsedProxy): JSONObject {
        val stream = JSONObject()
        val network = if (proxy.protocol == ProxyProtocol.HYSTERIA2) {
            "hysteria"
        } else {
            when (proxy.transport.lowercase()) {
                "http", "h2" -> "h2"
                "httpupgrade" -> "httpupgrade"
                "xhttp", "splithttp" -> "xhttp"
                "grpc", "gun" -> "grpc"
                "ws", "websocket" -> "ws"
                "kcp", "mkcp" -> "kcp"
                "tcp", "raw", "" -> "tcp"
                else -> throw IllegalArgumentException(
                    "The transport '${proxy.transport}' is not supported by this client.",
                )
            }
        }
        stream.put("network", network)

        when (network) {
            "tcp" -> if (proxy.headerType.equals("http", true)) {
                val request = JSONObject()
                    .put("path", JSONArray().put(proxy.path ?: "/"))
                    .put("headers", JSONObject().put("Host", JSONArray().put(proxy.hostHeader ?: proxy.host)))
                stream.put("tcpSettings", JSONObject().put("header", JSONObject()
                    .put("type", "http")
                    .put("request", request)))
            }
            "ws" -> stream.put("wsSettings", JSONObject()
                .put("path", proxy.path ?: "/")
                .put("headers", JSONObject().put("Host", proxy.hostHeader ?: proxy.sni ?: proxy.host)))
            "grpc" -> stream.put("grpcSettings", JSONObject()
                .put("serviceName", proxy.serviceName ?: proxy.path ?: "")
                .put("authority", proxy.hostHeader ?: proxy.sni ?: proxy.host)
                .put("multiMode", proxy.mode.equals("multi", true)))
            "h2" -> stream.put("httpSettings", JSONObject()
                .put("path", proxy.path ?: "/")
                .put("host", JSONArray().put(proxy.hostHeader ?: proxy.sni ?: proxy.host)))
            "httpupgrade" -> stream.put("httpupgradeSettings", JSONObject()
                .put("path", proxy.path ?: "/")
                .put("host", proxy.hostHeader ?: proxy.sni ?: proxy.host))
            "xhttp" -> {
                val xhttp = JSONObject()
                    .put("path", proxy.path ?: "/")
                    .put("host", proxy.hostHeader ?: proxy.sni ?: proxy.host)
                if (!proxy.mode.isNullOrBlank()) xhttp.put("mode", proxy.mode)
                if (!proxy.extra.isNullOrBlank()) {
                    runCatching { JSONObject(proxy.extra) }.getOrNull()?.let { xhttp.put("extra", it) }
                }
                stream.put("xhttpSettings", xhttp)
            }
            "kcp" -> stream.put("kcpSettings", JSONObject()
                .put("mtu", 1350)
                .put("tti", 50)
                .put("uplinkCapacity", 5)
                .put("downlinkCapacity", 20)
                .put("congestion", true)
                .put("readBufferSize", 1)
                .put("writeBufferSize", 1)
                .put("header", JSONObject().put("type", proxy.headerType ?: "none"))
                .apply { if (!proxy.path.isNullOrBlank()) put("seed", proxy.path) })
            "hysteria" -> {
                stream.put("security", "tls")
                stream.put("tlsSettings", tlsSettings(proxy, defaultAlpn = "h3"))
                stream.put("hysteriaSettings", JSONObject()
                    .put("version", 2)
                    .put("auth", proxy.credential))
                if (!proxy.obfs.isNullOrBlank() && !proxy.obfsPassword.isNullOrBlank()) {
                    stream.put("finalmask", JSONObject().put("udp", JSONArray().put(JSONObject()
                        .put("type", proxy.obfs)
                        .put("settings", JSONObject().put("password", proxy.obfsPassword)))))
                }
            }
        }

        if (network != "hysteria") {
            when (proxy.security.lowercase()) {
                "tls" -> {
                    stream.put("security", "tls")
                    stream.put("tlsSettings", tlsSettings(proxy))
                }
                "reality" -> {
                    if (proxy.publicKey.isNullOrBlank()) {
                        throw IllegalArgumentException("This Reality server is missing its public key (pbk). Ask the provider for a complete link.")
                    }
                    stream.put("security", "reality")
                    stream.put("realitySettings", JSONObject()
                        .put("serverName", proxy.sni ?: proxy.host)
                        .put("fingerprint", proxy.fingerprint ?: "chrome")
                        .put("publicKey", proxy.publicKey)
                        .put("shortId", proxy.shortId ?: "")
                        .put("spiderX", proxy.spiderX ?: "/"))
                }
            }
        }
        return stream
    }

    private fun tlsSettings(proxy: ParsedProxy, defaultAlpn: String? = null): JSONObject {
        val tls = JSONObject()
            .put("serverName", proxy.sni ?: proxy.host)
            .put("allowInsecure", proxy.allowInsecure)
        if (!proxy.fingerprint.isNullOrBlank()) tls.put("fingerprint", proxy.fingerprint)
        val alpn = (proxy.alpn ?: defaultAlpn)?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }
        if (!alpn.isNullOrEmpty()) tls.put("alpn", JSONArray(alpn))
        return tls
    }
}
