package com.veyra.vpn.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.veyra.vpn.ui.about.AboutScreen
import com.veyra.vpn.ui.account.AccountScreen
import com.veyra.vpn.ui.home.HomeScreen
import com.veyra.vpn.ui.logs.LogsScreen
import com.veyra.vpn.ui.manual.ManualServerScreen
import com.veyra.vpn.ui.servers.ServersScreen
import com.veyra.vpn.ui.settings.SettingsScreen
import com.veyra.vpn.ui.settings.SplitTunnelScreen

@Composable
fun VeyraNavHost(
    navController: NavHostController,
    onNavigateTopLevel: (String) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(140)) },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenServers = { onNavigateTopLevel(Routes.SERVERS) },
                onOpenAccount = { onNavigateTopLevel(Routes.ACCOUNT) },
            )
        }
        composable(Routes.SERVERS) {
            ServersScreen(
                onOpenManualServer = { serverId ->
                    val route = if (serverId != null) {
                        Routes.MANUAL_SERVER.replace("{serverId}", serverId)
                    } else {
                        Routes.MANUAL_SERVER
                    }
                    navController.navigate(route)
                },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onOpenAccount = { onNavigateTopLevel(Routes.ACCOUNT) },
                onOpenLogs = { navController.navigate(Routes.LOGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
                onOpenSplitTunnel = { navController.navigate(Routes.SPLIT_TUNNEL) },
            )
        }
        composable(Routes.LOGS) {
            LogsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.ACCOUNT) {
            AccountScreen(
                onBack = { navController.popBackStack() },
                onOpenServers = { onNavigateTopLevel(Routes.SERVERS) },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SPLIT_TUNNEL) {
            SplitTunnelScreen(onBack = { navController.popBackStack() })
        }
        composable(
            Routes.MANUAL_SERVER,
            arguments = listOf(
                androidx.navigation.navArgument("serverId") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            ManualServerScreen(
                editServerId = entry.arguments?.getString("serverId"),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
