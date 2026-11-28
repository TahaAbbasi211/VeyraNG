package com.veyra.vpn.data.vpn

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Watches internet-capable networks and reports topology changes.
 *
 * Cellular -> Wi-Fi is a make-before-break handover: the new network is announced while the old
 * one is still connected, so the sockets inside the core are never reset and the tunnel keeps
 * using a dead upstream. A change in the set of usable networks (a network appeared, or was
 * lost) triggers a debounced handover callback so the caller can rebuild the connection.
 *
 * registerNetworkCallback (unlike requestNetwork) needs no extra permission and is available
 * since API 21, which covers this app's minSdk.
 */
class NetworkMonitor(
    private val connectivity: ConnectivityManager,
    private val onNetworksChanged: (Array<Network>) -> Unit,
    private val onHandover: () -> Unit,
) {
    private companion object {
        const val HANDOVER_DEBOUNCE_MS = 1_500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val available = LinkedHashSet<Network>()
    private var handoverJob: Job? = null
    private var registered = false

    private val request: NetworkRequest = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED)
        .build()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            available.add(network)
            onNetworksChanged(available.toTypedArray())
            scheduleHandover()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            onNetworksChanged(available.toTypedArray())
        }

        override fun onLost(network: Network) {
            available.remove(network)
            onNetworksChanged(available.toTypedArray())
            scheduleHandover()
        }
    }

    /** Starts watching. Safe to call more than once; only the first call registers. */
    fun register() {
        if (registered) return
        registered = try {
            connectivity.registerNetworkCallback(request, callback)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Stops watching and drops tracked state. Safe to call more than once. */
    fun unregister() {
        handoverJob?.cancel()
        handoverJob = null
        available.clear()
        if (registered) {
            registered = false
            runCatching { connectivity.unregisterNetworkCallback(callback) }
        }
        scope.cancel()
    }

    private fun scheduleHandover() {
        handoverJob?.cancel()
        handoverJob = scope.launch {
            delay(HANDOVER_DEBOUNCE_MS)
            onHandover()
        }
    }
}
