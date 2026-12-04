package com.veyra.vpn.tile

import com.veyra.vpn.MainActivity
import com.veyra.vpn.domain.model.VpnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileStateMapperTest {

    @Test
    fun no_server_means_unavailable_regardless_of_phase() {
        VpnPhase.entries.forEach { phase ->
            val tile = TileStateMapper.map(phase, hasServer = false, serverName = null)
            assertEquals(TileUiState.UNAVAILABLE, tile.state)
            assertEquals(Subtitle.NO_SERVER, tile.subtitle)
        }
    }

    @Test
    fun connected_shows_active_with_server_name() {
        val tile = TileStateMapper.map(VpnPhase.CONNECTED, true, "FakeNode")
        assertEquals(TileUiState.ACTIVE, tile.state)
        assertEquals(Subtitle.SERVER_NAME, tile.subtitle)
    }

    @Test
    fun connecting_and_error_stay_inactive_with_subtitles() {
        assertEquals(Subtitle.CONNECTING, TileStateMapper.map(VpnPhase.CONNECTING, true, null).subtitle)
        assertEquals(TileUiState.INACTIVE, TileStateMapper.map(VpnPhase.CONNECTING, true, null).state)
        assertEquals(Subtitle.DISCONNECTING, TileStateMapper.map(VpnPhase.DISCONNECTING, true, null).subtitle)
        assertEquals(Subtitle.ERROR, TileStateMapper.map(VpnPhase.ERROR, true, null).subtitle)
    }

    @Test
    fun disconnected_with_servers_is_inactive_and_shows_disconnected_subtitle() {
        val withoutName = TileStateMapper.map(VpnPhase.DISCONNECTED, hasServer = true, serverName = null)
        assertEquals(TileUiState.INACTIVE, withoutName.state)
        assertEquals(Subtitle.DISCONNECTED, withoutName.subtitle)

        val withName = TileStateMapper.map(VpnPhase.DISCONNECTED, hasServer = true, serverName = "FakeNode")
        assertEquals(TileUiState.INACTIVE, withName.state)
        assertEquals(Subtitle.DISCONNECTED, withName.subtitle)
    }

    @Test
    fun qs_tile_preferences_action_routes_to_home() {
        assertTrue(MainActivity.isQsTilePreferencesAction("android.service.quicksettings.action.QS_TILE_PREFERENCES"))
        assertFalse(MainActivity.isQsTilePreferencesAction("android.intent.action.MAIN"))
        assertFalse(MainActivity.isQsTilePreferencesAction(null))
    }
}
