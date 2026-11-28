package com.veyra.vpn.data.subscription

import android.content.Context
import com.veyra.vpn.data.vpn.XrayEngine
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class ServerLatencyTester(private val context: Context) {

    private val coreMutex = Mutex()

    suspend fun test(server: Server): Int? {
        if (server.unsupportedReason != null) return null
        // WireGuard is UDP; a TCP connect says nothing meaningful about its latency.
        if (server.protocol == ProxyProtocol.WIREGUARD) return null
        if (server.protocol == ProxyProtocol.HYSTERIA2) {
            return coreMutex.withLock {
                withContext(Dispatchers.IO) {
                    runCatching { XrayEngine.measureDelay(context, server) }.getOrNull()
                }
            }
        }
        return tcpTest(server.host, server.port)
    }

    private suspend fun tcpTest(host: String, port: Int): Int? = withContext(Dispatchers.IO) {
        if (host.isBlank() || port !in 1..65535) return@withContext null
        val started = System.nanoTime()
        runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = CONNECT_TIMEOUT_MS
            }
        }.fold(
            onSuccess = { ((System.nanoTime() - started) / 1_000_000L).toInt().coerceAtLeast(1) },
            onFailure = { null },
        )
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 4_000
    }
}
