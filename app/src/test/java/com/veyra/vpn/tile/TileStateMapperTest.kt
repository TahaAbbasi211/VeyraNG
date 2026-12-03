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
    fun disconnected_is_inactive_and_blank_name_falls_back() {
        val tile = TileStateMapper.map(VpnPhase.DISCONNECTED, true, null)
        assertEquals(TileUiState.INACTIVE, tile.state)
        assertEquals(Subtitle.NO_SERVER, tile.subtitle)
        val named = TileStateMapper.map(VpnPhase.DISCONNECTED, true, "FakeNode")
        assertEquals(Subtitle.SERVER_NAME, named.subtitle)
    }

    @Test
    fun qs_tile_preferences_action_routes_to_home() {
        assertTrue(MainActivity.isQsTilePreferencesAction("android.service.quicksettings.action.QS_TILE_PREFERENCES"))
        assertFalse(MainActivity.isQsTilePreferencesAction("android.intent.action.MAIN"))
        assertFalse(MainActivity.isQsTilePreferencesAction(null))
    }
}
