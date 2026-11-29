package com.veyra.vpn.ui.components

import android.net.VpnService
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.ui.navigation.Routes
import com.veyra.vpn.ui.theme.VeyraTheme

private data class BottomItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

/**
 * Five-slot dock: Home / Servers / [power] / Services / Settings. The power button sits
 * in the middle and toggles the VPN (same flows as the Home status card).
 */
@Composable
fun VeyraBottomBar(
    selectedRoute: String,
    onNavigate: (String) -> Unit,
    powerPhase: VpnPhase,
    onPowerToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val items = listOf(
        BottomItem(Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
        BottomItem(Routes.SERVERS, R.string.nav_servers, Icons.Rounded.TravelExplore),
        BottomItem(Routes.ACCOUNT, R.string.nav_services, Icons.Rounded.Check),
        BottomItem(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings),
    )
    val connected = powerPhase == VpnPhase.CONNECTED
    val accent = if (connected) VeyraTheme.colors.success else VeyraTheme.colors.stateAccent
    val busy = powerPhase == VpnPhase.CONNECTING || powerPhase == VpnPhase.DISCONNECTING

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(VeyraTheme.colors.canvasElevated)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockItem(items[0], selectedRoute, onNavigate, weight = true)
            DockItem(items[1], selectedRoute, onNavigate, weight = true)
            Spacer(Modifier.size(64.dp))
            DockItem(items[2], selectedRoute, onNavigate, weight = true)
            DockItem(items[3], selectedRoute, onNavigate, weight = true)
        }
        // Center power knob, overlapping the dock.
        Surface(
            onClick = {
                if (busy) return@Surface
                if (powerPhase == VpnPhase.DISCONNECTED || powerPhase == VpnPhase.ERROR) {
                    val request = VpnService.prepare(context)
                    if (request != null) {
                        runCatching {
                            context.startActivity(request.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        return@Surface
                    }
                }
                onPowerToggle()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(64.dp),
            shape = CircleShape,
            color = VeyraTheme.colors.card,
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(3.dp, accent),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (connected) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = stringResource(
                        if (connected) R.string.cd_disconnect else R.string.cd_connect,
                    ),
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    item: BottomItem,
    selectedRoute: String,
    onNavigate: (String) -> Unit,
    weight: Boolean = false,
) {
    val selected = item.route == selectedRoute
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else VeyraTheme.colors.textMuted,
        animationSpec = tween(200),
        label = "dockTint",
    )
    Column(
        modifier = Modifier
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = { if (!selected) onNavigate(item.route) },
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = stringResource(item.labelRes),
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = stringResource(item.labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}
