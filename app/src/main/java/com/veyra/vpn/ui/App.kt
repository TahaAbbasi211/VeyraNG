package com.veyra.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.ui.navigation.MainShell
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VeyraApp(
    homeNavTick: Int = 0,
    viewModel: AppViewModel = koinViewModel(),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    VeyraTheme(themeMode = preferences.theme) {
        CompositionLocalProvider(LocalPersianDigits provides preferences.persianDigits) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VeyraTheme.colors.canvas),
            ) {
                MainShell(homeNavTick = homeNavTick)
            }
        }
    }
}
