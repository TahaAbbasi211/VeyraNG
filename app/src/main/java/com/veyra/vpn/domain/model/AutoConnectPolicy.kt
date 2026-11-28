package com.veyra.vpn.domain.model

/** Pure decision for connecting automatically when the app opens. */
object AutoConnectPolicy {

    fun shouldAutoConnect(
        prefEnabled: Boolean,
        phase: VpnPhase,
        hasServer: Boolean,
        permissionGranted: Boolean,
    ): Boolean = prefEnabled &&
        phase == VpnPhase.DISCONNECTED &&
        hasServer &&
        permissionGranted
}
