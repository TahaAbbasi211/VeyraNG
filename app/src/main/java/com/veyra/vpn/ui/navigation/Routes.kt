package com.veyra.vpn.ui.navigation

object Routes {
    const val HOME = "home"
    const val SERVERS = "servers"
    const val SETTINGS = "settings"
    const val LOGS = "logs"
    const val ACCOUNT = "account"
    const val ABOUT = "about"
    const val SPLIT_TUNNEL = "split_tunnel"
    const val MANUAL_SERVER = "manual_server?serverId={serverId}"

    val topLevel = setOf(HOME, SERVERS, ACCOUNT, SETTINGS)
}
