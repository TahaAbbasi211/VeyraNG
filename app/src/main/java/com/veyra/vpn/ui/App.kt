package com.veyra.vpn.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.ui.activation.ActivationScreen
import com.veyra.vpn.ui.navigation.MainShell
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VeyraApp(viewModel: AppViewModel = koinViewModel()) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()

    VeyraTheme(themeMode = preferences.theme) {
        CompositionLocalProvider(LocalPersianDigits provides preferences.persianDigits) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VeyraTheme.colors.canvas),
            ) {
                AnimatedContent(
                    targetState = session != null,
                    transitionSpec = {
                        (fadeIn(tween(360)) + scaleIn(tween(360), initialScale = 0.985f))
                            .togetherWith(fadeOut(tween(180)))
                    },
                    label = "activation",
                ) { activated ->
                    if (activated) {
                        MainShell()
                    } else {
                        ActivationScreen()
                    }
                }
            }
        }
    }
}
