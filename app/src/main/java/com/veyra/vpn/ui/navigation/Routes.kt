package com.veyra.vpn.ui.navigation

object Routes {
    const val HOME = "home"
    const val SERVERS = "servers"
    const val SETTINGS = "settings"
    const val LOGS = "logs"
    const val ACCOUNT = "account"
    const val ABOUT = "about"
    const val SPLIT_TUNNEL = "split_tunnel"

    val topLevel = setOf(HOME, SERVERS, SETTINGS)
}
