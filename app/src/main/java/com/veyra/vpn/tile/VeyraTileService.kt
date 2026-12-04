package com.veyra.vpn.tile

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.veyra.vpn.MainActivity
import com.veyra.vpn.R
import com.veyra.vpn.data.vpn.VpnRuntime
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.domain.repository.ServerRepository
import com.veyra.vpn.service.VeyraVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * Quick Settings tile: ACTIVE while connected (subtitle = server name), INACTIVE otherwise,
 * UNAVAILABLE when no server exists. Tap toggles; without VPN consent it opens the app
 * (the consent dialog lives there). Never throws on blocked service starts - the reason
 * goes into the tile subtitle state instead.
 */
class VeyraTileService : TileService() {

    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watching = false

    override fun onStartListening() {
        super.onStartListening()
        update()
        if (!watching) {
            watching = true
            scope.launch {
                VpnRuntime.connection.collect { update() }
            }
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        scope.cancel()
        watching = false
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    }

    private fun update() {
        val tile = qsTile ?: return
        val servers = runCatching { serverRepository().servers.value }.getOrDefault(emptyList())
        val connection = VpnRuntime.connection.value
        val presentation = TileStateMapper.map(
            phase = connection.phase,
            hasServer = servers.isNotEmpty(),
            serverName = connection.server?.name,
        )
        tile.state = when (presentation.state) {
            TileUiState.ACTIVE -> Tile.STATE_ACTIVE
            TileUiState.INACTIVE -> Tile.STATE_INACTIVE
            TileUiState.UNAVAILABLE -> Tile.STATE_UNAVAILABLE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (presentation.subtitle) {
                Subtitle.SERVER_NAME -> connection.server?.name?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.home_state_connected)
                Subtitle.DISCONNECTED -> getString(R.string.home_state_disconnected)
                Subtitle.NO_SERVER -> getString(R.string.tile_subtitle_no_server)
                Subtitle.CONNECTING -> getString(R.string.tile_subtitle_connecting)
                Subtitle.DISCONNECTING -> getString(R.string.tile_subtitle_disconnecting)
                Subtitle.ERROR -> getString(R.string.tile_subtitle_error)
            }
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val servers = runCatching { serverRepository().servers.value }.getOrDefault(emptyList())
        val connection = VpnRuntime.connection.value
        when {
            connection.phase == VpnPhase.CONNECTING || connection.phase == VpnPhase.DISCONNECTING -> Unit
            connection.phase == VpnPhase.CONNECTED -> {
                runCatching { VeyraVpnService.disconnect(applicationContext) }
            }
            servers.isEmpty() -> openApp()
            VpnService.prepare(applicationContext) != null -> openApp()
            else -> {
                val server = runCatching { serverRepository().selectedServer.value }.getOrNull()
                if (server == null) {
                    openApp()
                } else {
                    runCatching {
                        VeyraVpnService.connect(applicationContext, server)
                    }
                }
            }
        }
    }

    /** Opens the app (permission flow lives there); API 34+ uses the PendingIntent overload. */
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                startActivityAndCollapse(pending)
            } else {
                // API < 34: only the Intent overload exists (deprecated in 34+).
                startActivityAndCollapse(intent)
            }
        } catch (_: Throwable) {
            // A blocked start must never crash the shade; the tile simply stays as-is.
        }
    }

    private fun serverRepository(): ServerRepository =
        GlobalContext.get().get()
}
