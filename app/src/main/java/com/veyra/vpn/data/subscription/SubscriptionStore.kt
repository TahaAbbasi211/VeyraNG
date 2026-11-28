package com.veyra.vpn.data.subscription

import android.content.Context
import android.content.SharedPreferences
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.SubscriptionInfo
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Persists subscription servers and the selected id in private app storage. */
class SubscriptionStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("veyra_subscription", Context.MODE_PRIVATE)

    @Synchronized
    fun loadServers(): List<Server> {
        val file = serversFile()
        val raw = if (file.exists()) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        } else {
            prefs.getString(KEY_SERVERS, "") ?: ""
        }
        if (raw.isBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val servers = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val link = obj.optString("rawLink")
                val host = obj.optString("host")
                val port = obj.optInt("port", 0)
                val protocol = runCatching {
                    ProxyProtocol.valueOf(obj.optString("protocol", ProxyProtocol.VLESS.name))
                }.getOrDefault(ProxyProtocol.VLESS)
                val parsed = runCatching { ProxyLinkParser.parse(link) }.getOrNull()
                if (link.isBlank() || host.isBlank() || port !in 1..65535 || parsed == null) continue
                val unsupported = ProxyLinkParser.toServer(parsed).unsupportedReason
                add(
                    Server(
                        id = obj.optString("id").ifBlank { link.hashCode().toString() },
                        name = obj.optString("name").ifBlank { "$host:$port" },
                        countryCode = obj.optString("countryCode", "ZZ"),
                        city = obj.optString("city", host),
                        protocol = protocol,
                        latencyMs = null,
                        isHealthy = unsupported == null,
                        rawLink = link,
                        host = host,
                        port = port,
                        unsupportedReason = obj.optString("unsupportedReason").takeIf { it.isNotBlank() }
                            ?: unsupported,
                    ),
                )
            }
        }
        if (!file.exists() && servers.isNotEmpty()) saveServers(servers)
        return servers
    }

    @Synchronized
    fun saveServers(servers: List<Server>) {
        val array = JSONArray()
        servers.forEach { server ->
            array.put(
                JSONObject()
                    .put("id", server.id)
                    .put("name", server.name)
                    .put("countryCode", server.countryCode)
                    .put("city", server.city)
                    .put("protocol", server.protocol.name)
                    .put("rawLink", server.rawLink)
                    .put("host", server.host)
                    .put("port", server.port)
                    .put("unsupportedReason", server.unsupportedReason),
            )
        }
        atomicWrite(serversFile(), array.toString())
        prefs.edit().remove(KEY_SERVERS).apply()
    }


    fun loadManual(): List<Server> = loadServerFile(manualFile())

    fun saveManual(servers: List<Server>) {
        saveServerFile(manualFile(), servers)
    }

    private fun manualFile(): File = File(appContext.filesDir, "manual.json")

    private fun loadServerFile(file: File): List<Server> {
        val raw = if (file.exists()) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        } else {
            ""
        }
        if (raw.isBlank()) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val servers = buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val link = obj.optString("rawLink")
                val host = obj.optString("host")
                val port = obj.optInt("port", 0)
                val protocol = runCatching {
                    ProxyProtocol.valueOf(obj.optString("protocol", ProxyProtocol.VLESS.name))
                }.getOrDefault(ProxyProtocol.VLESS)
                val parsed = runCatching { ProxyLinkParser.parse(link) }.getOrNull()
                if (link.isBlank() || host.isBlank() || port !in 1..65535 || parsed == null) continue
                val unsupported = ProxyLinkParser.toServer(parsed).unsupportedReason
                add(
                    Server(
                        id = obj.optString("id").ifBlank { link.hashCode().toString() },
                        name = obj.optString("name").ifBlank { "$host:$port" },
                        countryCode = obj.optString("countryCode", "ZZ"),
                        city = obj.optString("city", host),
                        protocol = protocol,
                        latencyMs = null,
                        isHealthy = unsupported == null,
                        rawLink = link,
                        host = host,
                        port = port,
                        unsupportedReason = obj.optString("unsupportedReason").takeIf { it.isNotBlank() }
                            ?: unsupported,
                    ),
                )
            }
        }
        return servers
    }

    private fun saveServerFile(file: File, servers: List<Server>) {
        val array = JSONArray()
        servers.forEach { server ->
            array.put(
                JSONObject()
                    .put("id", server.id)
                    .put("name", server.name)
                    .put("countryCode", server.countryCode)
                    .put("city", server.city)
                    .put("protocol", server.protocol.name)
                    .put("rawLink", server.rawLink)
                    .put("host", server.host)
                    .put("port", server.port)
                    .put("unsupportedReason", server.unsupportedReason),
            )
        }
        atomicWrite(file, array.toString())
    }

    fun loadSubscriptionInfo(): SubscriptionInfo? = prefs.getString(KEY_USERINFO, null)?.let { raw ->
        runCatching {
            val obj = JSONObject(raw)
            SubscriptionInfo(
                title = obj.optString("title").takeIf { it.isNotBlank() },
                uploadBytes = obj.optLong("upload", 0L),
                downloadBytes = obj.optLong("download", 0L),
                totalBytes = obj.optLong("total", 0L),
                expiresAtMillis = obj.optLong("expire", 0L).takeIf { it > 0L },
                updateIntervalHours = obj.optInt("interval", 0).takeIf { it > 0 },
            )
        }.getOrNull()
    }

    fun saveSubscriptionInfo(info: SubscriptionInfo?) {
        prefs.edit().apply {
            if (info == null) {
                remove(KEY_USERINFO)
            } else {
                putString(
                    KEY_USERINFO,
                    JSONObject()
                        .putOpt("title", info.title)
                        .putOpt("upload", info.uploadBytes)
                        .putOpt("download", info.downloadBytes)
                        .putOpt("total", info.totalBytes)
                        .putOpt("expire", info.expiresAtMillis ?: 0L)
                        .putOpt("interval", info.updateIntervalHours ?: 0)
                        .toString(),
                )
            }
        }.apply()
    }

    fun loadUrl(): String? = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() }

    fun saveUrl(url: String?) {
        prefs.edit().apply {
            if (url.isNullOrBlank()) remove(KEY_URL) else putString(KEY_URL, url.trim())
        }.apply()
    }

    fun loadSelectedId(): String? = prefs.getString(KEY_SELECTED, null)?.takeIf { it.isNotBlank() }

    fun saveSelectedId(id: String?) {
        prefs.edit().apply {
            if (id.isNullOrBlank()) remove(KEY_SELECTED) else putString(KEY_SELECTED, id)
        }.apply()
    }

    fun loadAuto(): Boolean = prefs.getBoolean(KEY_AUTO, true)

    fun saveAuto(auto: Boolean) { prefs.edit().putBoolean(KEY_AUTO, auto).apply() }

    @Synchronized
    fun clear() {
        runCatching { serversFile().delete() }
        prefs.edit().clear().apply()
    }

    private fun serversFile(): File = File(appContext.filesDir, "servers.json")

    private fun atomicWrite(file: File, content: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private companion object {
        const val KEY_SERVERS = "servers"
        const val KEY_URL = "subscription_url"
        const val KEY_SELECTED = "selected_server_id"
        const val KEY_AUTO = "selection_auto"
        const val KEY_USERINFO = "subscription_userinfo"
    }
}
