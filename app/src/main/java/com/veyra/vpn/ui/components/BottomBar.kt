package com.veyra.vpn.ui.components

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.ui.navigation.Routes
import com.veyra.vpn.ui.theme.AccentConnected
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlin.math.cos
import kotlin.math.sin

private data class BottomItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

/**
 * Floating neumorphic five-slot dock: Home / Servers / [protruding power dial] / Services / Settings.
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
    val items = remember {
        listOf(
            BottomItem(Routes.HOME, R.string.nav_home, Icons.Outlined.Home),
            BottomItem(Routes.SERVERS, R.string.nav_servers, Icons.Outlined.Language),
            BottomItem(Routes.ACCOUNT, R.string.nav_services, Icons.Outlined.Layers),
            BottomItem(Routes.SETTINGS, R.string.nav_settings, Icons.Outlined.Tune),
        )
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onPowerToggle()
        }
    }

    val connected = powerPhase == VpnPhase.CONNECTED
    val busy = powerPhase == VpnPhase.CONNECTING || powerPhase == VpnPhase.DISCONNECTING
    val colors = VeyraTheme.colors
    val accent = if (connected) AccentConnected else AccentIdle

    val orbitTransition = rememberInfiniteTransition(label = "dockPowerSpin")
    val spinAngle by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dockSpinAngle",
    )

    val powerCd = stringResource(
        if (connected) R.string.cd_disconnect else R.string.cd_connect,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
            .padding(bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Floating raised dock bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .neuRaised(
                    cornerRadius = 28.dp,
                    elevation = 10.dp,
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DockItem(
                item = items[0],
                selected = items[0].route == selectedRoute,
                onNavigate = onNavigate,
                modifier = Modifier.weight(1f),
            )
            DockItem(
                item = items[1],
                selected = items[1].route == selectedRoute,
                onNavigate = onNavigate,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(84.dp))
            DockItem(
                item = items[2],
                selected = items[2].route == selectedRoute,
                onNavigate = onNavigate,
                modifier = Modifier.weight(1f),
            )
            DockItem(
                item = items[3],
                selected = items[3].route == selectedRoute,
                onNavigate = onNavigate,
                modifier = Modifier.weight(1f),
            )
        }

        // Protruding center power knob
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-4).dp)
                .size(80.dp)
                .neuRaisedCircle(elevation = 10.dp)
                .clip(CircleShape)
                .semantics {
                    contentDescription = powerCd
                }
                .clickable(
                    enabled = !busy,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (powerPhase == VpnPhase.DISCONNECTED || powerPhase == VpnPhase.ERROR) {
                            val request = VpnService.prepare(context)
                            if (request != null) {
                                vpnPermissionLauncher.launch(request)
                                return@clickable
                            }
                        }
                        onPowerToggle()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(80.dp)) {
                val outerR = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                when {
                    connected -> {
                        drawCircle(
                            color = AccentConnected.copy(alpha = 0.16f),
                            radius = outerR * 0.90f,
                            center = center,
                        )
                        drawCircle(
                            color = AccentConnected,
                            radius = outerR * 0.78f,
                            center = center,
                            style = Stroke(width = 4.2.dp.toPx()),
                        )
                    }
                    busy -> {
                        drawCircle(
                            color = colors.surfaceInset,
                            radius = outerR * 0.78f,
                            center = center,
                            style = Stroke(width = 4.dp.toPx()),
                        )
                        rotate(spinAngle, pivot = center) {
                            val arcR = outerR * 0.78f
                            drawArc(
                                color = AccentIdle,
                                startAngle = -90f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(center.x - arcR, center.y - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    else -> {
                        // Recessed dial groove + subtle radial ticks around the power knob
                        drawCircle(
                            color = colors.surfaceInset,
                            radius = outerR * 0.76f,
                            center = center,
                            style = Stroke(width = 7.dp.toPx()),
                        )
                        val notchInner = outerR * 0.67f
                        val notchOuter = outerR * 0.85f
                        val tickColor = colors.shadowDark.copy(alpha = 0.45f)
                        val tickStroke = 1.2.dp.toPx()
                        for (i in 0 until 16) {
                            val angle = Math.toRadians(i * 22.5)
                            val cosA = cos(angle).toFloat()
                            val sinA = sin(angle).toFloat()
                            drawLine(
                                color = tickColor,
                                start = Offset(center.x + cosA * notchInner, center.y + sinA * notchInner),
                                end = Offset(center.x + cosA * notchOuter, center.y + sinA * notchOuter),
                                strokeWidth = tickStroke,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }

            // Inner raised button medallion
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .neuRaisedCircle(elevation = 4.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (connected) Icons.Rounded.Check else Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(25.dp),
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    item: BottomItem,
    selected: Boolean,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VeyraTheme.colors
    val tint by animateColorAsState(
        targetValue = if (selected) AccentIdle else colors.textSecondary,
        animationSpec = tween(200),
        label = "dockTint",
    )
    val pillModifier = if (selected) {
        Modifier
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .fillMaxHeight()
            .neuRaised(cornerRadius = 18.dp, elevation = 4.5.dp)
            .clip(RoundedCornerShape(18.dp))
    } else {
        Modifier
            .padding(horizontal = 3.dp, vertical = 5.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
    }
    Column(
        modifier = modifier
            .then(pillModifier)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = { if (!selected) onNavigate(item.route) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = stringResource(item.labelRes),
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(item.labelRes),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.sp,
            ),
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}
