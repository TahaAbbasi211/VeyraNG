package com.veyra.vpn.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.veyra.vpn.ui.components.VeyraBottomBar
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun MainShell(
    homeNavTick: Int = 0,
    homeViewModel: com.veyra.vpn.ui.home.HomeViewModel = org.koin.compose.viewmodel.koinViewModel(),
) {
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

    LaunchedEffect(homeNavTick) {
        if (homeNavTick > 0) {
            navController.popBackStack(Routes.HOME, inclusive = false)
            if (navController.currentDestination?.route != Routes.HOME) {
                navigateTopLevel(Routes.HOME)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .then(if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier),
        ) {
            VeyraNavHost(
                navController = navController,
                onNavigateTopLevel = ::navigateTopLevel,
            )
        }

        if (showBottomBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(108.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.canvas.copy(alpha = 0.86f),
                                colors.canvas,
                            ),
                        ),
                    ),
            )
        }

        AnimatedVisibility(
            visible = showBottomBar,
            modifier = Modifier.align(Alignment.BottomCenter),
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
    }
}
