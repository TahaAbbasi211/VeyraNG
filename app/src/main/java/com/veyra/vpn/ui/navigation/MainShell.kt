package com.veyra.vpn.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.veyra.vpn.ui.components.VeyraBottomBar
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun MainShell(homeViewModel: com.veyra.vpn.ui.home.HomeViewModel = org.koin.compose.viewmodel.koinViewModel()) {
    val navController = rememberNavController()
    val powerConnection by homeViewModel.vpnController.connection.collectAsStateWithLifecycle()
    val powerToggle = { homeViewModel.toggleConnection() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null || currentRoute in Routes.topLevel
    val colors = VeyraTheme.colors

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            ) {
                VeyraBottomBar(
                    selectedRoute = currentRoute ?: Routes.HOME,
                    onNavigate = ::navigateTopLevel,
                    powerPhase = powerConnection.phase,
                    onPowerToggle = powerToggle,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            VeyraNavHost(
                navController = navController,
                onNavigateTopLevel = ::navigateTopLevel,
            )
        }
    }
}
