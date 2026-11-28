package com.veyra.vpn.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.veyra.vpn.domain.model.ThemeMode

@Composable
fun VeyraTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val isSystemDark = (LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemDark
    }
    val colors = if (isDark) DarkVeyraColors else LightVeyraColors
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val typography = veyraTypography()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    ApplySystemBars(isDark = isDark)

    CompositionLocalProvider(
        LocalVeyraColors provides colors,
        LocalVeyraDarkTheme provides isDark,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = VeyraShapes,
            content = content,
        )
    }
}

@Composable
private fun ApplySystemBars(isDark: Boolean) {
    val view = LocalView.current
    val activity = remember(view) { view.context.findActivity() }
    SideEffect {
        val window = activity?.window ?: return@SideEffect
        window.statusBarColor = Color.Transparent.toArgb()
        window.navigationBarColor = if (!isDark && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            android.graphics.Color.BLACK
        } else {
            Color.Transparent.toArgb()
        }
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

object VeyraTheme {
    val colors: VeyraColors
        @Composable get() = LocalVeyraColors.current
    val isDark: Boolean
        @Composable get() = LocalVeyraDarkTheme.current
}
