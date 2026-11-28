package com.veyra.vpn.ui.manual

import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.domain.model.ProxyProtocol
import org.json.JSONObject
import java.net.URLEncoder

/** Form fields that can carry a validation error. */
enum class ManualField { ADDRESS, PORT, UUID, PASSWORD, REALITY_PUBLIC_KEY, WG_PRIVATE_KEY, WG_PEER_PUBLIC_KEY, WG_LOCAL_ADDRESS }

/**
 * Pure state of the manual-server form. `toLink()` synthesizes a standard share link so the
 * saved server flows through the exact same pipeline as imported links
 * (ProxyLinkParser -> XrayConfigBuilder), which also makes "Copy as link" and editing free.
 * All sample data in tests uses fake hosts/UUIDs.
 */
data class ManualFormState(
    val protocol: ProxyProtocol = ProxyProtocol.VLESS,
    val name: String = "",
    val address: String = "",
    val port: String = "",
    // VLESS / VMess / Trojan identity
    val uuid: String = "",           // vless/vmess id
    val password: String = "",       // trojan / ss / hysteria2
    val flow: String = "",           // vless only
    val alterId: String = "0",       // vmess only
    val vmessSecurity: String = "auto",
    // transport (vless/vmess/trojan)
    val network: String = "tcp",
    val path: String = "",
    val hostHeader: String = "",
    val serviceName: String = "",
    // TLS / Reality
    val security: String = "none",
    val sni: String = "",
    val alpn: String = "",
    val fingerprint: String = "",
    val publicKey: String = "",      // reality
    val shortId: String = "",        // reality
    val spiderX: String = "",        // reality
    // Shadowsocks
    val ssMethod: String = "aes-256-gcm",
    // SOCKS / HTTP
    val username: String = "",
    val userPassword: String = "",
    val tls: Boolean = false,
    // Hysteria2
    val insecure: Boolean = false,
    val obfs: String = "",
    val obfsPassword: String = "",
    // WireGuard
    val privateKey: String = "",
    val peerPublicKey: String = "",
    val presharedKey: String = "",
    val localAddress: String = "",
    val mtu: String = "1420",
    val reserved: String = "",
) {

    val portNumber: Int? get() = port.trim().toIntOrNull()?.takeIf { it in 1..65535 }

    private fun uuidOk(): Boolean = UUID_REGEX.matches(uuid.trim())

    private fun wgKeyOk(value: String): Boolean {
        val decoded = ProxyLinkParser.decodeBase64ToBytes(value.trim()) ?: return false
        return decoded.size == 32
    }

    /** Fields that currently carry an error; the UI maps them to localized messages. */
    fun invalidFields(): Set<ManualField> {
        val errors = mutableSetOf<ManualField>()
        if (address.trim().isBlank()) errors.add(ManualField.ADDRESS)
        if (portNumber == null) errors.add(ManualField.PORT)
        when (protocol) {
            ProxyProtocol.VLESS -> {
                if (!uuidOk()) errors.add(ManualField.UUID)
                if (security.equals("reality", true) && publicKey.isBlank()) {
                    errors.add(ManualField.REALITY_PUBLIC_KEY)
                }
            }
            ProxyProtocol.VMESS -> if (!uuidOk()) errors.add(ManualField.UUID)
            ProxyProtocol.TROJAN, ProxyProtocol.HYSTERIA2 -> if (password.isBlank()) errors.add(ManualField.PASSWORD)
            ProxyProtocol.SHADOWSOCKS -> if (password.isBlank()) errors.add(ManualField.PASSWORD)
            ProxyProtocol.WIREGUARD -> {
                if (!wgKeyOk(privateKey)) errors.add(ManualField.WG_PRIVATE_KEY)
                if (!wgKeyOk(peerPublicKey)) errors.add(ManualField.WG_PEER_PUBLIC_KEY)
                if (localAddress.isBlank()) errors.add(ManualField.WG_LOCAL_ADDRESS)
            }
            else -> Unit
        }
        return errors
    }

    fun isValid(): Boolean = invalidFields().isEmpty()

    /** Synthesizes the share link; null when the form is invalid. */
    fun toLink(): String? {
        if (!isValid()) return null
        val host = address.trim()
        val p = portNumber ?: return null
        val label = URLEncoder.encode(name.trim().ifBlank { "$host:$p" }, "UTF-8")
        fun enc(value: String): String = URLEncoder.encode(value.trim(), "UTF-8")
        return when (protocol) {
            ProxyProtocol.VLESS -> buildString {
                append("vless://").append(uuid.trim()).append('@').append(host).append(':').append(p)
                val q = mutableListOf<String>()
                q.add("type=" + enc(network))
                if (network.equals("ws", true) && path.isNotBlank()) q.add("path=" + enc(path))
                if (network.equals("ws", true) && hostHeader.isNotBlank()) q.add("host=" + enc(hostHeader))
                if (network.equals("grpc", true) && serviceName.isNotBlank()) q.add("serviceName=" + enc(serviceName))
                if (flow.isNotBlank()) q.add("flow=" + enc(flow))
                when (security.lowercase()) {
                    "tls" -> {
                        q.add("security=tls")
                        if (sni.isNotBlank()) q.add("sni=" + enc(sni))
                        if (alpn.isNotBlank()) q.add("alpn=" + enc(alpn))
                        if (fingerprint.isNotBlank()) q.add("fp=" + enc(fingerprint))
                    }
                    "reality" -> {
                        q.add("security=reality")
                        if (sni.isNotBlank()) q.add("sni=" + enc(sni))
                        q.add("pbk=" + enc(publicKey))
                        q.add("sid=" + enc(shortId))
                        if (spiderX.isNotBlank()) q.add("spx=" + enc(spiderX))
                        if (fingerprint.isNotBlank()) q.add("fp=" + enc(fingerprint))
                    }
                    else -> q.add("security=none")
                }
                append('?').append(q.joinToString("&"))
                append('#').append(label)
            }
            ProxyProtocol.VMESS -> {
                val json = JSONObject()
                    .put("v", "2")
                    .putOpt("ps", name.trim().ifBlank { "$host:$p" })
                    .put("add", host)
                    .put("port", p.toString())
                    .put("id", uuid.trim())
                    .put("aid", (alterId.trim().toIntOrNull() ?: 0).toString())
                    .put("scy", vmessSecurity)
                    .put("net", network)
                    .put("type", "none")
                    .putOpt("host", hostHeader.trim().takeIf { it.isNotBlank() })
                    .putOpt("path", path.trim().takeIf { it.isNotBlank() })
                    .put("tls", if (security.equals("tls", true)) "tls" else "")
                    .putOpt("sni", sni.trim().takeIf { it.isNotBlank() })
                    .putOpt("alpn", alpn.trim().takeIf { it.isNotBlank() })
                    .putOpt("fp", fingerprint.trim().takeIf { it.isNotBlank() })
                "vmess://" + ProxyLinkParser.encodeBase64(json.toString().toByteArray(Charsets.UTF_8))
            }
            ProxyProtocol.TROJAN -> buildString {
                append("trojan://").append(URLEncoder.encode(password, "UTF-8"))
                append('@').append(host).append(':').append(p)
                val q = mutableListOf<String>()
                q.add("type=" + enc(network))
                if (security.equals("none", true)) {
                    q.add("security=none")
                } else {
                    q.add("security=tls")
                    if (sni.isNotBlank()) q.add("sni=" + enc(sni))
                    if (alpn.isNotBlank()) q.add("alpn=" + enc(alpn))
                    if (fingerprint.isNotBlank()) q.add("fp=" + enc(fingerprint))
                }
                if (network.equals("ws", true) && path.isNotBlank()) q.add("path=" + enc(path))
                if (network.equals("grpc", true) && serviceName.isNotBlank()) q.add("serviceName=" + enc(serviceName))
                append('?').append(q.joinToString("&"))
                append('#').append(label)
            }
            ProxyProtocol.SHADOWSOCKS -> {
                val userInfo = ProxyLinkParser.encodeBase64("$ssMethod:$password".toByteArray(Charsets.UTF_8))
                "ss://$userInfo@$host:$p#$label"
            }
            ProxyProtocol.SOCKS -> buildString {
                append("socks://")
                if (username.isNotBlank()) {
                    append(enc(username)).append(':').append(enc(userPassword)).append('@')
                }
                append(host).append(':').append(p)
                append('#').append(label)
            }
            ProxyProtocol.HTTP -> buildString {
                append("http://")
                if (username.isNotBlank()) {
                    append(enc(username)).append(':').append(enc(userPassword)).append('@')
                }
                append(host).append(':').append(p)
                if (tls) append("?tls=1")
                append('#').append(label)
            }
            ProxyProtocol.HYSTERIA2 -> buildString {
                append("hysteria2://").append(URLEncoder.encode(password, "UTF-8"))
                append('@').append(host).append(':').append(p)
                val q = mutableListOf<String>()
                if (sni.isNotBlank()) q.add("sni=" + enc(sni))
                if (insecure) q.add("insecure=1")
                if (obfs.isNotBlank()) {
                    q.add("obfs=" + enc(obfs))
                    q.add("obfs-password=" + enc(obfsPassword))
                }
                if (q.isNotEmpty()) append('?').append(q.joinToString("&"))
                append('#').append(label)
            }
            ProxyProtocol.WIREGUARD -> buildString {
                append("wireguard://").append(host).append(':').append(p)
                val q = mutableListOf<String>()
                q.add("privateKey=" + enc(privateKey))
                q.add("publicKey=" + enc(peerPublicKey))
                q.add("address=" + enc(localAddress))
                if (presharedKey.isNotBlank()) q.add("preSharedKey=" + enc(presharedKey))
                if (reserved.isNotBlank()) q.add("reserved=" + enc(reserved))
                append('?').append(q.joinToString("&"))
                append('#').append(label)
            }
            else -> null
        }
    }

    companion object {
        val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        /** Prefills the form from a parsed manual link so Edit re-opens the same values. */
        fun fromParsed(
            protocol: ProxyProtocol,
            name: String,
            address: String,
            port: Int,
            uuid: String = "",
            password: String = "",
            flow: String = "",
            alterId: String = "0",
            vmessSecurity: String = "auto",
            network: String = "tcp",
            path: String = "",
            hostHeader: String = "",
            serviceName: String = "",
            security: String = "none",
            sni: String = "",
            alpn: String = "",
            fingerprint: String = "",
            publicKey: String = "",
            shortId: String = "",
            spiderX: String = "",
            ssMethod: String = "aes-256-gcm",
            username: String = "",
            userPassword: String = "",
            tls: Boolean = false,
            insecure: Boolean = false,
            obfs: String = "",
            obfsPassword: String = "",
            privateKey: String = "",
            peerPublicKey: String = "",
            presharedKey: String = "",
            localAddress: String = "",
            mtu: String = "1420",
            reserved: String = "",
        ) = ManualFormState(
            protocol = protocol, name = name, address = address, port = port.toString(),
            uuid = uuid, password = password, flow = flow, alterId = alterId,
            vmessSecurity = vmessSecurity, network = network, path = path,
            hostHeader = hostHeader, serviceName = serviceName, security = security,
            sni = sni, alpn = alpn, fingerprint = fingerprint, publicKey = publicKey,
            shortId = shortId, spiderX = spiderX, ssMethod = ssMethod,
            username = username, userPassword = userPassword, tls = tls,
            insecure = insecure, obfs = obfs, obfsPassword = obfsPassword,
            privateKey = privateKey, peerPublicKey = peerPublicKey,
            presharedKey = presharedKey, localAddress = localAddress,
            mtu = mtu, reserved = reserved,
        )

        /** Rebuilds form state from an existing manual server (rawLink is re-parsed). */
        fun fromServer(rawLink: String, displayName: String): ManualFormState? {
            val parsed = ProxyLinkParser.parse(rawLink) ?: return null
            val commonName = displayName.ifBlank { parsed.name }
            return when (parsed.protocol) {
                ProxyProtocol.VLESS -> fromParsed(
                    protocol = ProxyProtocol.VLESS, name = commonName,
                    address = parsed.host, port = parsed.port,
                    uuid = parsed.credential, flow = parsed.flow ?: "",
                    network = parsed.transport, path = parsed.path ?: "",
                    hostHeader = parsed.hostHeader ?: "", serviceName = parsed.serviceName ?: "",
                    security = parsed.security, sni = parsed.sni ?: "", alpn = parsed.alpn ?: "",
                    fingerprint = parsed.fingerprint ?: "", publicKey = parsed.publicKey ?: "",
                    shortId = parsed.shortId ?: "", spiderX = parsed.spiderX ?: "",
                )
                ProxyProtocol.VMESS -> fromParsed(
                    protocol = ProxyProtocol.VMESS, name = commonName,
                    address = parsed.host, port = parsed.port,
                    uuid = parsed.credential, alterId = parsed.alterId.toString(),
                    vmessSecurity = parsed.vmessSecurity ?: "auto",
                    network = parsed.transport, path = parsed.path ?: "",
                    hostHeader = parsed.hostHeader ?: "", serviceName = parsed.serviceName ?: "",
                    security = parsed.security, sni = parsed.sni ?: "", alpn = parsed.alpn ?: "",
                    fingerprint = parsed.fingerprint ?: "",
                )
                ProxyProtocol.TROJAN -> fromParsed(
                    protocol = ProxyProtocol.TROJAN, name = commonName,
                    address = parsed.host, port = parsed.port,
                    password = parsed.credential, network = parsed.transport,
                    path = parsed.path ?: "", serviceName = parsed.serviceName ?: "",
                    security = parsed.security, sni = parsed.sni ?: "", alpn = parsed.alpn ?: "",
                    fingerprint = parsed.fingerprint ?: "",
                )
                ProxyProtocol.SHADOWSOCKS -> fromParsed(
                    protocol = ProxyProtocol.SHADOWSOCKS, name = commonName,
                    address = parsed.host, port = parsed.port,
                    password = parsed.credential, ssMethod = parsed.method ?: "aes-256-gcm",
                )
                ProxyProtocol.SOCKS -> {
                    val userInfo = parsed.credential
                    fromParsed(
                        protocol = ProxyProtocol.SOCKS, name = commonName,
                        address = parsed.host, port = parsed.port,
                        username = userInfo.substringBefore(':', missingDelimiterValue = ""),
                        userPassword = if (userInfo.contains(':')) userInfo.substringAfter(':') else "",
                    )
                }
                ProxyProtocol.HTTP -> fromParsed(
                    protocol = ProxyProtocol.HTTP, name = commonName,
                    address = parsed.host, port = parsed.port,
                    username = parsed.credential.substringBefore(':', missingDelimiterValue = ""),
                    userPassword = if (parsed.credential.contains(':')) parsed.credential.substringAfter(':') else "",
                    tls = parsed.security.equals("tls", true),
                )
                ProxyProtocol.HYSTERIA2 -> fromParsed(
                    protocol = ProxyProtocol.HYSTERIA2, name = commonName,
                    address = parsed.host, port = parsed.port,
                    password = parsed.credential, sni = parsed.sni ?: "",
                    insecure = parsed.allowInsecure, obfs = parsed.obfs ?: "",
                    obfsPassword = parsed.obfsPassword ?: "",
                )
                ProxyProtocol.WIREGUARD -> fromParsed(
                    protocol = ProxyProtocol.WIREGUARD, name = commonName,
                    address = parsed.host, port = parsed.port,
                    privateKey = parsed.credential, peerPublicKey = parsed.publicKey ?: "",
                    presharedKey = parsed.obfs ?: "", localAddress = parsed.path ?: "",
                    mtu = "1420", reserved = parsed.extra ?: "",
                )
                else -> null
            }
        }
    }
}
