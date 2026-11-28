package com.veyra.vpn.data.subscription

import com.veyra.vpn.domain.model.SubscriptionInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Response body plus the provider-provided quota headers, when present. */
data class FetchResult(
    val body: String,
    val userinfoHeader: String?,
    val profileTitle: String?,
    val updateIntervalHeader: String?,
)

/** Pure parser for the provider quota headers; returns null when nothing usable is present. */
object SubscriptionUserInfo {
    fun parse(userinfoHeader: String?, profileTitle: String?, updateIntervalHeader: String?): SubscriptionInfo? {
        val info = SubscriptionInfo(
            title = profileTitle?.takeIf { it.isNotBlank() },
            updateIntervalHours = updateIntervalHeader?.trim()?.toDoubleOrNull()?.toInt()?.takeIf { it > 0 },
        )
        if (userinfoHeader.isNullOrBlank()) {
            return if (info.title != null || info.updateIntervalHours != null) info else null
        }
        var upload = 0L
        var download = 0L
        var total = 0L
        var expires: Long? = null
        userinfoHeader.split(';').forEach { part ->
            val pieces = part.trim().split('=', limit = 2)
            if (pieces.size != 2) return@forEach
            val value = pieces[1].trim().toLongOrNull() ?: return@forEach
            when (pieces[0].trim().lowercase()) {
                "upload" -> upload = value
                "download" -> download = value
                "total" -> total = value
                "expire" -> expires = value.takeIf { it > 0 }?.times(1_000L)
            }
        }
        val parsed = info.copy(
            uploadBytes = upload,
            downloadBytes = download,
            totalBytes = total,
            expiresAtMillis = expires,
        )
        return if (parsed.hasQuota || parsed.expiresAtMillis != null ||
            parsed.title != null || parsed.updateIntervalHours != null
        ) {
            parsed
        } else {
            null
        }
    }
}

class SubscriptionFetcher {

    suspend fun fetch(rawUrl: String): FetchResult = withContext(Dispatchers.IO) {
        val url = validate(rawUrl)
        var current = url
        repeat(5) {
            val connection = (current.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 25_000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Veyra/0.1 (Android)")
                setRequestProperty("Accept", "text/plain, */*")
                setRequestProperty("Accept-Encoding", "identity")
            }
            try {
                val code = connection.responseCode
                if (code in 300..399) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("The subscription server sent an incomplete redirect.")
                    current = validate(URL(current, location).toString())
                    return@repeat
                }
                if (code !in 200..299) {
                    throw IOException("The subscription server returned HTTP $code.")
                }
                val bytes = connection.inputStream.use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val output = java.io.ByteArrayOutputStream()
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) throw IOException("The subscription is larger than 8 MB.")
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                }
                if (bytes.isEmpty()) throw IOException("The subscription response was empty.")
                return@withContext FetchResult(
                    body = String(bytes, Charsets.UTF_8),
                    userinfoHeader = connection.getHeaderField("Subscription-Userinfo"),
                    profileTitle = connection.getHeaderField("Profile-Title")?.trim()?.removeSurrounding("\""),
                    updateIntervalHeader = connection.getHeaderField("profile-update-interval"),
                )
            } catch (error: Exception) {
                throw friendly(error)
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("The subscription redirected too many times.")
    }

    private fun validate(raw: String): URL {
        val value = raw.trim()
        if (value.isEmpty()) throw IOException("Enter a subscription URL first.")
        val uri = runCatching { URI(value) }.getOrElse {
            throw IOException("That is not a valid URL.")
        }
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank()) {
            throw IOException("The subscription URL must start with https://.")
        }
        return URL(value)
    }

    private fun friendly(error: Exception): IOException = when (error) {
        is UnknownHostException -> IOException("Could not find the subscription host. Check the URL and your connection.")
        is SocketTimeoutException -> IOException("The subscription server timed out. Try again.")
        is SSLException -> IOException("The subscription host's TLS certificate could not be verified.")
        is IOException -> error
        else -> IOException(error.message ?: "The subscription could not be downloaded.")
    }

    private companion object {
        const val MAX_BYTES = 8 * 1024 * 1024
    }
}
