package com.veyra.vpn.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.veyra.vpn.MainActivity
import com.veyra.vpn.R
import com.veyra.vpn.data.subscription.ProxyLinkParser
import com.veyra.vpn.data.subscription.XrayConfigBuilder
import com.veyra.vpn.data.vpn.ErrorFileLog
import com.veyra.vpn.data.vpn.NetworkMonitor
import com.veyra.vpn.data.vpn.VpnRuntime
import com.veyra.vpn.data.vpn.XrayEngine
import com.veyra.vpn.domain.model.AppPreferences
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerSwitchPolicy
import com.veyra.vpn.domain.model.TunnelPlan
import com.veyra.vpn.domain.model.TunnelPlanner
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController

class VeyraVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var core: CoreController? = null
    private var tunInterface: ParcelFileDescriptor? = null
    private var trafficJob: Job? = null
    private var connectJob: Job? = null
    private var reloadJob: Job? = null
    private var watchdogJob: Job? = null
    private var networkMonitor: NetworkMonitor? = null
    private var activeServer: Server? = null
    private val stateLock = Any()
    @Volatile private var generation = 0
    @Volatile private var running = false
    @Volatile private var connectInProgress = false
    @Volatile private var isReloading = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                val server = serverFrom(intent)
                if (server == null) {
                    fail("The selected server is invalid. Import the subscription again.")
                    return START_NOT_STICKY
                }
                if (VpnRuntime.connection.value.phase == VpnPhase.DISCONNECTING) {
                    return START_NOT_STICKY
                }
                val alreadySame = synchronized(stateLock) {
                    (running || connectInProgress) && ServerSwitchPolicy.isSameServer(activeServer, server)
                }
                if (alreadySame) return START_NOT_STICKY
                val previousJob = connectJob
                val token = synchronized(stateLock) {
                    generation++
                    connectInProgress = true
                    running = false
                    activeServer = server
                    generation
                }
                VpnRuntime.connecting(server)
                startForegroundCompat(notification(server, null))
                startWatchdog(token)
                connectJob = scope.launch {
                    try {
                        previousJob?.cancelAndJoin()
                        if (!isCurrent(token)) return@launch
                        teardownCore()
                        if (!isCurrent(token)) return@launch
                        connect(server, token)
                    } finally {
                        synchronized(stateLock) {
                            if (token == generation) connectInProgress = false
                        }
                    }
                }
            }
            ACTION_DISCONNECT -> stopVpn()
            else -> {
                // The system Always-on VPN restart (and VpnService.SERVICE_INTERFACE) delivers
                // a null-intent start: reconnect the persisted selection without any UI.
                val systemStart = intent == null || intent.action == VpnService.SERVICE_INTERFACE
                if (!systemStart || running || connectInProgress) {
                    if (!running) { stopSelf(); return START_NOT_STICKY }
                    return START_NOT_STICKY
                }
                val server = lastSelectedServer()
                if (server == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                if (prepare(this) != null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val token = synchronized(stateLock) {
                    generation++
                    connectInProgress = true
                    generation
                }
                activeServer = server
                VpnRuntime.connecting(server)
                startForegroundCompat(notification(server, null))
                startWatchdog(token)
                connectJob = scope.launch {
                    try {
                        connect(server, token)
                    } finally {
                        if (token == generation) connectInProgress = false
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    /** Server persisted by the Servers screen, used for system-initiated starts (Always-on). */
    private fun lastSelectedServer(): Server? = try {
        org.koin.core.context.GlobalContext.get()
            .get<com.veyra.vpn.domain.repository.ServerRepository>()
            .selectedServer
            .value
    } catch (_: Exception) {
        null
    }

    override fun onRevoke() {
        // The system took the VPN away (user, another VPN, or always-on takeover).
        // Bring the UI back to Disconnected through the normal teardown path.
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        synchronized(stateLock) { generation++; connectInProgress = false }
        watchdogJob?.cancel()
        watchdogJob = null
        reloadJob?.cancel()
        reloadJob = null
        connectJob?.cancel()
        connectJob = null
        trafficJob?.cancel()
        trafficJob = null
        stopNetworkMonitor()
        val controller = core
        core = null
        // StopLoop blocks on the core mutex; if a StartLoop is still in flight on an IO
        // thread, stopping here on the main thread would freeze the UI. Stop off-main.
        if (controller != null) {
            Thread {
                runCatching { if (controller.isRunning) controller.stopLoop() }
            }.apply { isDaemon = true }.start()
        }
        closeTun()
        running = false
        // Keep an Error on screen (the service that produced it dies right after); reset
        // everything else to Disconnected.
        VpnRuntime.onServiceDestroyed()
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun connect(server: Server, token: Int) {
        var fd: ParcelFileDescriptor? = null
        var controller: CoreController? = null
        try {
            if (prepare(this) != null) {
                fail("VPN permission was not granted. Tap Connect and allow the system VPN request.", token)
                return
            }
            XrayEngine.initialize(this)
            val preferences = appPreferences()
            val config = XrayConfigBuilder.build(server, bypassLan = preferences.bypassLan)
            if (!isCurrent(token)) return
            fd = establishTun(TunnelPlanner.plan(preferences, packageName))
            if (!isCurrent(token)) {
                runCatching { fd?.close() }
                return
            }
            val handler = object : CoreCallbackHandler {
                override fun startup(): Long = 0L
                override fun shutdown(): Long = 0L
                override fun onEmitStatus(code: Long, message: String): Long = 0L
            }
            controller = XrayEngine.newController(handler)
            controller.startLoop(config, fd.fd)
            if (!controller.isRunning) {
                throw IllegalStateException("Xray-core started but did not enter its running state.")
            }
            val published = synchronized(stateLock) {
                if (token != generation) return@synchronized false
                tunInterface = fd
                core = controller
                running = true
                VpnRuntime.connected(server)
                true
            }
            if (!published) {
                runCatching { controller?.takeIf { it.isRunning }?.stopLoop() }
                runCatching { fd?.close() }
                return
            }
            cancelWatchdog()
            updateNotification(server, connected = true)
            startNetworkMonitor()
            startTrafficLoop(controller, token)
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) {
                runCatching { controller?.takeIf { it.isRunning }?.stopLoop() }
                runCatching { fd?.close() }
                throw error
            }
            ErrorFileLog.logcat("connect failed: ${friendly(error)}", error)
            ErrorFileLog.append(this, "connect failed: ${friendly(error)}\n${android.util.Log.getStackTraceString(error)}")
            runCatching { controller?.takeIf { it.isRunning }?.stopLoop() }
            runCatching { fd?.takeIf { it !== tunInterface }?.close() }
            if (isCurrent(token)) fail(friendly(error), token)
        }
    }

    /**
     * Rebuilds and restarts the core on the same TUN descriptor after the upstream network
     * changed. Server domains are re-resolved while rebuilding the config, because an address
     * resolved on a network that is gone can be unusable on the new one. The VPN interface,
     * the service and the notification all stay up, so the reload is invisible in the UI
     * apart from traffic pausing briefly.
     */
    private suspend fun reloadCore() {
        if (isReloading || !running) return
        val expectedToken = generation
        val controller = core ?: return
        val server = activeServer ?: return
        val tun = tunInterface ?: return
        isReloading = true
        try {
            runCatching { if (controller.isRunning) controller.stopLoop() }
            if (!running || !isCurrent(expectedToken)) return
            // Rebuild with fresh settings so a preference change made while connected is
            // picked up on the next reload as well.
            val preferences = appPreferences()
            val config = XrayConfigBuilder.build(server, bypassLan = preferences.bypassLan)
            if (!running || !isCurrent(expectedToken)) return
            controller.startLoop(config, tun.fd)
            if (!controller.isRunning) {
                throw IllegalStateException("Xray-core did not resume after the network changed.")
            }
        } catch (error: Throwable) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            if (running && isCurrent(expectedToken)) fail(friendly(error), expectedToken)
        } finally {
            isReloading = false
        }
    }

    private fun isCurrent(token: Int): Boolean = token == generation

    /**
     * Reads the current user preferences. The service runs in the same process as Koin's
     * singletons, so the eagerly collected StateFlow is always populated; on the off chance
     * Koin is unavailable, fall back to defaults (tunnel everything, automatic DNS).
     */
    private fun appPreferences(): AppPreferences = try {
        org.koin.core.context.GlobalContext.get().get<PreferencesRepository>().preferences.value
    } catch (_: Exception) {
        AppPreferences()
    }

    private fun establishTun(plan: TunnelPlan): ParcelFileDescriptor {
        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(1500)
            .addAddress("10.10.10.2", 32)
            .addRoute("0.0.0.0", 0)
        plan.dnsServers.forEach { server -> runCatching { builder.addDnsServer(server) } }
        if (plan.ipv6Enabled) {
            runCatching {
                builder.addAddress("fd00:1:fd00:1:fd00:1:fd00:1", 128)
                builder.addRoute("::", 0)
                plan.ipv6DnsServers.forEach { server -> runCatching { builder.addDnsServer(server) } }
            }
        }
        plan.disallowedApps.forEach { app -> runCatching { builder.addDisallowedApplication(app) } }
        plan.allowedApps?.forEach { app -> runCatching { builder.addAllowedApplication(app) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) runCatching { builder.setMetered(false) }
        return builder.establish()
            ?: throw IllegalStateException("Android refused to create the VPN interface. Turn off any other VPN and try again.")
    }

    private fun startWatchdog(token: Int) {
        watchdogJob?.cancel()
        watchdogJob = scope.launch {
            delay(CONNECT_WATCHDOG_MS)
            // startLoop only loads the config; it does not dial the server. If the core is
            // still not running after the watchdog window, something is wedged (device or
            // core) and the UI must not stay in Connecting forever.
            fail(
                "The connection attempt timed out. The server may be unreachable or the network too unstable.",
                token,
            )
        }
    }

    private fun cancelWatchdog() {
        watchdogJob?.cancel()
        watchdogJob = null
    }

    private fun startNetworkMonitor() {
        if (networkMonitor != null) return
        val connectivity = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkMonitor = NetworkMonitor(
            connectivity = connectivity,
            onNetworksChanged = { networks -> updateUnderlyingNetworks(networks) },
            onHandover = {
                if (running && !isReloading) {
                    reloadJob = scope.launch { reloadCore() }
                }
            },
        ).also { it.register() }
    }

    private fun stopNetworkMonitor() {
        networkMonitor?.unregister()
        networkMonitor = null
    }

    private fun updateUnderlyingNetworks(networks: Array<Network>) {
        if (!running) return
        runCatching { setUnderlyingNetworks(networks) }
    }

    private fun startTrafficLoop(controller: CoreController, token: Int) {
        trafficJob?.cancel()
        trafficJob = scope.launch {
            var ticks = 0
            while (isActive) {
                delay(1000L)
                if (!running || !isCurrent(token)) return@launch
                if (isReloading) continue
                if (!controller.isRunning) {
                    if (running && isCurrent(token)) fail("Xray-core stopped unexpectedly.", token)
                    return@launch
                }
                val stats = runCatching { controller.queryAllOutboundTrafficStats() }.getOrNull() ?: continue
                var up = 0L
                var down = 0L
                stats.split(';').forEach { entry ->
                    val parts = entry.split(',', limit = 3)
                    if (parts.size != 3 || parts[0] != "proxy") return@forEach
                    val value = parts[2].toLongOrNull() ?: return@forEach
                    when {
                        parts[1].contains("up", true) -> up += value
                        parts[1].contains("down", true) -> down += value
                    }
                }
                // The native call returns bytes since the previous call and resets its counters.
                VpnRuntime.traffic(down, up)
                ticks++
                if (ticks % 5 == 0) activeServer?.let { updateNotification(it, connected = true) }
            }
        }
    }

    private fun stopVpn() {
        if (VpnRuntime.connection.value.phase == VpnPhase.DISCONNECTED) {
            stopSelf()
            return
        }
        val previousJob = connectJob
        connectJob = null
        val token = synchronized(stateLock) {
            generation++
            connectInProgress = true
            running = false
            generation
        }
        VpnRuntime.disconnecting()
        watchdogJob?.cancel()
        watchdogJob = null
        scope.launch {
            previousJob?.cancelAndJoin()
            teardownCore()
            synchronized(stateLock) {
                if (token != generation) return@synchronized
                running = false
                connectInProgress = false
                VpnRuntime.disconnected()
            }
            if (token == generation) {
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private suspend fun teardownCore() {
        running = false
        stopNetworkMonitor()
        reloadJob?.cancelAndJoin()
        reloadJob = null
        trafficJob?.cancelAndJoin()
        trafficJob = null
        val controller = core
        core = null
        if (controller != null) {
            runCatching { if (controller.isRunning) controller.stopLoop() }
        }
        closeTun()
    }

    private fun fail(message: String, token: Int = generation) {
        ErrorFileLog.logcat("vpn fail: $message")
        ErrorFileLog.append(this, "vpn fail: $message")
        synchronized(stateLock) {
            if (token != generation) return
            running = false
            VpnRuntime.error(message, activeServer)
        }
        watchdogJob?.cancel()
        watchdogJob = null
        reloadJob?.cancel()
        reloadJob = null
        trafficJob?.cancel()
        trafficJob = null
        stopNetworkMonitor()
        // core is only non-null while connected; StopLoop then runs on this (IO) caller.
        runCatching { core?.stopLoop() }
        core = null
        closeTun()
        stopForegroundCompat()
        stopSelf()
    }

    private fun closeTun() {
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    private fun friendly(error: Throwable): String {
        var current: Throwable? = error
        while (current != null) {
            val text = current.message?.trim()
            if (!text.isNullOrBlank()) {
                return when {
                    text.contains("permission", true) -> "Android denied VPN permission. Tap Connect and allow the VPN request."
                    text.contains("tun", true) && text.contains("fd", true) -> "Xray-core could not attach to the Android VPN interface."
                    else -> text
                }
            }
            current = current.cause
        }
        return "The VPN could not start (${error.javaClass.simpleName})."
    }

    private fun serverFrom(intent: Intent): Server? {
        val link = intent.getStringExtra(EXTRA_LINK) ?: return null
        val parsed = ProxyLinkParser.parse(link) ?: return null
        val name = intent.getStringExtra(EXTRA_NAME)
        return ProxyLinkParser.toServer(parsed).let { server ->
            if (name.isNullOrBlank()) {
                server
            } else {
                val resolvedCode = CountryResolver.resolveCode(name)
                    .takeIf { it != CountryResolver.UNKNOWN_CODE } ?: server.countryCode
                server.copy(name = name, countryCode = resolvedCode)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.vpn_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(channel)
    }

    private fun notification(server: Server, message: String?): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val disconnect = PendingIntent.getService(
            this,
            2,
            Intent(this, VeyraVpnService::class.java).setAction(ACTION_DISCONNECT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = message ?: when (VpnRuntime.connection.value.phase) {
            VpnPhase.CONNECTED -> getString(R.string.vpn_notification_connected, server.name)
            VpnPhase.CONNECTING -> getString(R.string.vpn_notification_connecting, server.name)
            else -> getString(R.string.vpn_notification_disconnecting)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_veyra)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(text)
            .setContentIntent(openApp)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(0, getString(R.string.vpn_notification_disconnect), disconnect)
            .build()
    }

    private fun updateNotification(server: Server, connected: Boolean) {
        if (!running && !connected) return
        val message = if (connected) getString(R.string.vpn_notification_connected, server.name) else null
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification(server, message))
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    companion object {
        private const val CHANNEL_ID = "veyra_vpn"
        private const val NOTIFICATION_ID = 4102
        private const val CONNECT_WATCHDOG_MS = 20_000L

        const val ACTION_CONNECT = "com.veyra.vpn.action.CONNECT"
        const val ACTION_DISCONNECT = "com.veyra.vpn.action.DISCONNECT"
        const val EXTRA_LINK = "com.veyra.vpn.extra.LINK"
        const val EXTRA_NAME = "com.veyra.vpn.extra.NAME"

        fun connect(context: Context, server: Server) {
            val intent = Intent(context, VeyraVpnService::class.java)
                .setAction(ACTION_CONNECT)
                .putExtra(EXTRA_LINK, server.rawLink)
                .putExtra(EXTRA_NAME, server.name)
            ContextCompat.startForegroundService(context, intent)
        }

        fun disconnect(context: Context) {
            val intent = Intent(context, VeyraVpnService::class.java).setAction(ACTION_DISCONNECT)
            context.startService(intent)
        }
    }
}
