package com.veyra.vpn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun ConnectButton(
    phase: VpnPhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.ConnectButtonSize,
) {
    val colors = VeyraTheme.colors
    val isConnected = phase == VpnPhase.CONNECTED
    val isBusy = phase == VpnPhase.CONNECTING || phase == VpnPhase.DISCONNECTING
    val enabled = !isBusy
    val activeColor = when {
        isConnected -> colors.success
        phase == VpnPhase.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val animatedActive by animateColorAsState(activeColor, tween(500), label = "connectColor")
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(120),
        label = "connectScale",
    )
    val transition = rememberInfiniteTransition(label = "connectOrbit")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitRotation",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbitPulse",
    )

    val stateLabel = stringResource(
        when (phase) {
            VpnPhase.DISCONNECTED -> R.string.home_state_disconnected
            VpnPhase.CONNECTING -> R.string.home_state_connecting
            VpnPhase.CONNECTED -> R.string.home_state_connected
            VpnPhase.DISCONNECTING -> R.string.home_state_disconnecting
            VpnPhase.ERROR -> R.string.home_state_error
        },
    )
    val actionLabel = stringResource(
        when (phase) {
            VpnPhase.CONNECTED -> R.string.home_disconnect
            VpnPhase.CONNECTING -> R.string.home_state_connecting
            VpnPhase.DISCONNECTING -> R.string.home_state_disconnecting
            else -> R.string.home_connect
        },
    )
    val hint = stringResource(
        if (isConnected) R.string.home_disconnect_hint else R.string.home_connect_hint,
    )
    val contentDescription = stringResource(
        if (isConnected) R.string.cd_disconnect else R.string.cd_connect,
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
                if (!enabled) disabled()
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f
            val orbitRadius = outerRadius * 0.925f
            val coreRadius = outerRadius * 0.685f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedActive.copy(alpha = 0.22f + pulse * 0.08f),
                        animatedActive.copy(alpha = 0.06f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = outerRadius,
                ),
                radius = outerRadius,
                center = center,
            )

            drawCircle(
                color = colors.cardBorder.copy(alpha = 0.7f),
                radius = orbitRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            drawCircle(
                color = animatedActive.copy(alpha = 0.06f + pulse * 0.05f),
                radius = orbitRadius * (0.86f + pulse * 0.08f),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            rotate(rotation) {
                drawArc(
                    color = animatedActive.copy(alpha = 0.9f),
                    startAngle = -90f,
                    sweepAngle = if (isBusy) 78f else 52f,
                    useCenter = false,
                    topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                    size = Size(orbitRadius * 2f, orbitRadius * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            rotate(-rotation * 1.7f) {
                drawArc(
                    color = animatedActive.copy(alpha = 0.4f),
                    startAngle = 40f,
                    sweepAngle = 26f,
                    useCenter = false,
                    topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                    size = Size(orbitRadius * 2f, orbitRadius * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            val coreBrush = Brush.verticalGradient(
                colors = if (isConnected) {
                    listOf(
                        Color(0xFF1C5E51),
                        Color(0xFF0E3D36),
                        Color(0xFF08241F),
                    )
                } else {
                    listOf(
                        Color(0xFF2A2450),
                        Color(0xFF17142F),
                        Color(0xFF0D0B1C),
                    )
                },
                startY = center.y - coreRadius,
                endY = center.y + coreRadius,
            )
            drawCircle(
                brush = coreBrush,
                radius = coreRadius,
                center = center,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(center.x, center.y - coreRadius * 0.45f),
                    radius = coreRadius * 0.9f,
                ),
                radius = coreRadius,
                center = center,
            )
            drawCircle(
                color = animatedActive.copy(alpha = 0.55f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )

            val markerRadius = coreRadius * 1.34f
            listOf(-90f, 0f, 90f, 180f).forEach { angle ->
                val radians = Math.toRadians(angle.toDouble())
                val marker = Offset(
                    center.x + (markerRadius * kotlin.math.cos(radians)).toFloat(),
                    center.y + (markerRadius * kotlin.math.sin(radians)).toFloat(),
                )
                drawCircle(
                    color = animatedActive.copy(alpha = 0.32f),
                    radius = 1.6.dp.toPx(),
                    center = marker,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(animatedActive, CircleShape),
                )
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = animatedActive,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(10.dp))
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 1.8.dp,
                    color = animatedActive,
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
