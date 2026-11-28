package com.veyra.vpn.tile

import com.veyra.vpn.domain.model.VpnPhase

/** Pure mapping of VPN state to Quick Settings tile values (unit-testable). */
enum class TileUiState { ACTIVE, INACTIVE, UNAVAILABLE }

data class TilePresentation(
    val state: TileUiState,
    val subtitle: Subtitle,
)

enum class Subtitle {
    SERVER_NAME,
    NO_SERVER,
    CONNECTING,
    DISCONNECTING,
    ERROR,
}

object TileStateMapper {

    /**
     * @param hasServer whether any server exists in storage (subscription or manual).
     * @param serverName name of the currently connected server (null when disconnected).
     */
    fun map(phase: VpnPhase, hasServer: Boolean, serverName: String?): TilePresentation = when {
        !hasServer -> TilePresentation(TileUiState.UNAVAILABLE, Subtitle.NO_SERVER)
        phase == VpnPhase.CONNECTED -> TilePresentation(TileUiState.ACTIVE, Subtitle.SERVER_NAME)
        phase == VpnPhase.CONNECTING -> TilePresentation(TileUiState.INACTIVE, Subtitle.CONNECTING)
        phase == VpnPhase.DISCONNECTING -> TilePresentation(TileUiState.INACTIVE, Subtitle.DISCONNECTING)
        phase == VpnPhase.ERROR -> TilePresentation(TileUiState.INACTIVE, Subtitle.ERROR)
        else -> TilePresentation(TileUiState.INACTIVE, Subtitle.SERVER_NAME)
    }.let { presentation ->
        // Connected tile shows the server name only when one exists; the mapper above
        // already guarantees hasServer for the ACTIVE branch.
        if (presentation.subtitle == Subtitle.SERVER_NAME && serverName.isNullOrBlank() &&
            presentation.state == TileUiState.INACTIVE
        ) {
            presentation.copy(subtitle = Subtitle.NO_SERVER)
        } else {
            presentation
        }
    }
}
