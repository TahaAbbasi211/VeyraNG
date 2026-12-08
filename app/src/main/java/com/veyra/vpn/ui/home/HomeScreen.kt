package com.veyra.vpn.ui.home

import android.app.Activity
import android.net.VpnService
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.domain.model.VpnToggleAction
import com.veyra.vpn.domain.model.VpnTogglePolicy
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.common.localizedCountryName
import com.veyra.vpn.ui.components.IconCircleButton
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraLogo
import com.veyra.vpn.ui.components.neuInsetCircle
import com.veyra.vpn.ui.components.neuRaisedCircle
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.AccentIdleDeep
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenServers: () -> Unit,
    onOpenAccount: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val isDark = VeyraTheme.isDark
    val persianDigits = LocalPersianDigits.current
    val context = LocalContext.current
    val connected = state.phase == VpnPhase.CONNECTED
    val busy = state.phase == VpnPhase.CONNECTING || state.phase == VpnPhase.DISCONNECTING
    val accent = if (connected) colors.success else colors.stateAccent

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.toggleConnection()
        } else {
            viewModel.reportError(context.getString(R.string.home_vpn_permission_denied))
        }
    }
    val onToggle = {
        val request = if (VpnTogglePolicy.shouldPrepareConsent(state.phase)) {
            VpnService.prepare(context)
        } else {
            null
        }
        when (VpnTogglePolicy.decide(state.phase, request != null)) {
            VpnToggleAction.REQUEST_CONSENT -> vpnPermissionLauncher.launch(request!!)
            VpnToggleAction.TOGGLE_CONNECTION -> viewModel.toggleConnection()
        }
    }

    // Session clock ticks once a second while connected.
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.phase, state.connectedAtMillis) {
        while (state.phase == VpnPhase.CONNECTED) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val durationText = state.connectedAtMillis?.let {
        formatSession(((nowMillis - it) / 1_000L).coerceAtLeast(0L), persianDigits)
    }
    val sessionText = durationText?.let { stringResource(R.string.home_protected_for, it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPadding),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VeyraLogo(showWordmark = true)
            IconCircleButton(
                icon = Icons.Rounded.Person,
                contentDescription = stringResource(R.string.cd_open_account),
                onClick = onOpenAccount,
                size = 44.dp,
                contentColor = if (connected) colors.success else AccentIdle,
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- Status card (tap = connect / disconnect) ----
        VeyraCard(onClick = onToggle, cornerRadius = 24.dp, elevation = 9.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    connected -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .neuRaisedCircle(elevation = 4.dp, surfaceColor = colors.successSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                    busy -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .neuInsetCircle(depth = 4.5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.6.dp,
                                color = AccentIdle,
                            )
                        }
                    }
                    state.phase == VpnPhase.ERROR -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .neuInsetCircle(depth = 4.5.dp, surfaceColor = colors.dangerSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .neuInsetCircle(depth = 4.5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            DisconnectedPlugIcon(
                                color = colors.disconnectedRed,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            when (state.phase) {
                                VpnPhase.CONNECTED -> R.string.home_state_connected
                                VpnPhase.CONNECTING -> R.string.home_state_connecting
                                VpnPhase.DISCONNECTING -> R.string.home_state_disconnecting
                                VpnPhase.ERROR -> R.string.home_state_error
                                VpnPhase.DISCONNECTED -> R.string.home_state_disconnected
                            },
                        ),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = when {
                            connected -> colors.success
                            state.phase == VpnPhase.ERROR -> colors.danger
                            else -> colors.textPrimary
                        },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when (state.phase) {
                            VpnPhase.CONNECTED -> sessionText ?: stringResource(R.string.home_subtitle_connected)
                            VpnPhase.CONNECTING -> stringResource(R.string.home_subtitle_connecting)
                            VpnPhase.DISCONNECTING -> stringResource(R.string.home_subtitle_disconnecting)
                            VpnPhase.ERROR -> stringResource(R.string.home_subtitle_error)
                            VpnPhase.DISCONNECTED -> stringResource(R.string.home_subtitle_disconnected)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            AnimatedVisibility(
                visible = state.phase == VpnPhase.DISCONNECTED,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    modifier = Modifier.padding(top = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (isDark) AccentIdle else AccentIdleDeep,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.home_connect_card_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = if (isDark) AccentIdle else AccentIdleDeep,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---- Globe card ----
        val effectiveCountryCode = state.server?.let {
            CountryResolver.effectiveCode(it.countryCode, it.name)
        }
        val resolvedCountry = effectiveCountryCode?.let { CountryResolver.byCode(it) }
        val countryFlag = CountryResolver.flagEmoji(effectiveCountryCode)
        val countryDisplay = resolvedCountry?.let { localizedCountryName(it.code) }

        VeyraCard(cornerRadius = 24.dp, elevation = 9.dp) {
            val routeText = state.server?.let {
                val originLabel = when {
                    countryDisplay != null && countryFlag.isNotBlank() -> "$countryFlag $countryDisplay"
                    countryDisplay != null -> countryDisplay
                    else -> stringResource(R.string.country_unknown)
                }
                val dest = if (state.isAuto && !connected) {
                    stringResource(R.string.home_route_auto_label)
                } else {
                    countryDisplay ?: stringResource(R.string.country_unknown)
                }
                stringResource(R.string.home_route_pair, originLabel, dest)
            } ?: stringResource(R.string.home_route_pair, "—", "—")

            Text(
                text = routeText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlobeCanvas(
                    countryCode = effectiveCountryCode,
                    connected = connected,
                    connecting = state.phase == VpnPhase.CONNECTING,
                    size = 264.dp,
                    availableCountryCodes = state.availableCountryCodes,
                    onSelectCountry = viewModel::selectCountry,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (resolvedCountry != null) Icons.Outlined.LocationOn else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = when {
                            connected && resolvedCountry != null -> colors.success
                            resolvedCountry != null -> AccentIdle
                            else -> colors.textMuted
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    val countryBadgeText = if (countryDisplay != null && countryFlag.isNotBlank()) {
                        "$countryFlag $countryDisplay"
                    } else {
                        countryDisplay
                    }
                    val ipAnnotated = buildAnnotatedString {
                        if (connected && countryBadgeText != null) {
                            withStyle(SpanStyle(color = colors.textSecondary)) {
                                append(stringResource(R.string.home_ip_now).trimEnd() + " ")
                            }
                            withStyle(SpanStyle(color = colors.success, fontWeight = FontWeight.SemiBold)) {
                                append(countryBadgeText)
                            }
                        } else if (countryBadgeText != null) {
                            withStyle(SpanStyle(color = colors.textSecondary)) {
                                append(stringResource(R.string.home_current_ip, countryBadgeText))
                            }
                        } else {
                            withStyle(SpanStyle(color = colors.textSecondary)) {
                                append(stringResource(R.string.home_ip_now_unknown))
                            }
                        }
                    }
                    Text(
                        text = ipAnnotated,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = localizeDigits(
                        pluralStringResource(
                            R.plurals.home_servers_ready_plural,
                            state.serversReady,
                            state.serversReady,
                        ),
                        persianDigits,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                )
            }
        }

        // ---- Metric chips: Ping / Data used / Time ----
        Spacer(Modifier.height(12.dp))
        val pingFull = state.latencyMs?.let {
            localizeDigits(stringResource(R.string.home_latency, it), persianDigits)
        }
        val dataFull = if (connected) dataSizeText(state.sessionBytes) else null
        val timeText = durationText ?: localizeDigits("00:00", persianDigits)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricChip(
                icon = Icons.Rounded.ShowChart,
                iconTint = accent,
                label = stringResource(R.string.home_ping),
                value = pingFull ?: stringResource(R.string.value_none),
                splitUnit = pingFull != null,
                modifier = Modifier.weight(1f),
            )
            MetricChip(
                icon = Icons.Rounded.Speed,
                iconTint = accent,
                label = stringResource(R.string.home_data_used),
                value = dataFull ?: stringResource(R.string.value_none),
                splitUnit = dataFull != null,
                modifier = Modifier.weight(1f),
            )
            MetricChip(
                icon = Icons.Rounded.Schedule,
                iconTint = accent,
                label = stringResource(R.string.home_session),
                value = timeText,
                splitUnit = false,
                modifier = Modifier.weight(1f),
            )
        }

        // ---- Error details ----
        if (state.phase == VpnPhase.ERROR && !state.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            val friendly = stringResource(errorCategoryRes(state.errorCategory))
            VeyraCard(onClick = onToggle, cornerRadius = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = friendly,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.danger,
                        modifier = Modifier.weight(1f),
                    )
                    IconCircleButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.home_error_copy),
                        onClick = {
                            copyErrorToClipboard(context, friendly, state.errorMessage ?: "")
                            Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
                        },
                        size = 36.dp,
                    )
                }
                Text(
                    text = state.errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        // ---- Subscription / Active link card ----
        Spacer(Modifier.height(12.dp))
        val traffic = state.traffic
        if (traffic != null) {
            val remainingFraction = if (traffic.hasQuota) traffic.remainingFraction else 1f
            VeyraCard(
                onClick = onOpenAccount,
                cornerRadius = 22.dp,
                elevation = 8.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(44.dp)) {
                            val strokeW = 4.5.dp.toPx()
                            val r = size.minDimension / 2f - strokeW / 2f
                            drawCircle(
                                color = colors.surfaceInset,
                                radius = r,
                                style = Stroke(width = strokeW),
                            )
                            drawArc(
                                color = AccentIdle,
                                startAngle = -90f,
                                sweepAngle = 360f * remainingFraction.coerceIn(0f, 1f),
                                useCenter = false,
                                topLeft = Offset(strokeW / 2f, strokeW / 2f),
                                size = Size(size.width - strokeW, size.height - strokeW),
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = traffic.title?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.home_traffic_left),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (traffic.hasQuota) {
                                stringResource(
                                    R.string.home_left_short,
                                    dataSizeText(traffic.remainingBytes),
                                )
                            } else {
                                stringResource(R.string.home_expires_unknown)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else if (state.serversReady == 0) {
            VeyraCard(
                onClick = onOpenServers,
                cornerRadius = 22.dp,
                elevation = 8.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.home_no_subscription_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_no_subscription_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(124.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun MetricChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    splitUnit: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = VeyraTheme.colors
    VeyraCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        elevation = 6.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        val parts = if (splitUnit) value.split(" ", limit = 2) else listOf(value)
        val formatted = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                ),
            ) {
                append(parts[0])
            }
            if (parts.size > 1) {
                withStyle(
                    SpanStyle(
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    ),
                ) {
                    append(" ")
                    append(parts[1])
                }
            }
        }
        Text(
            text = formatted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DisconnectedPlugIcon(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val strokeW = (w * 0.085f).coerceAtLeast(2f)

        // Left cord + plug body + prong
        drawLine(
            color = color,
            start = Offset(w * 0.06f, cy),
            end = Offset(w * 0.24f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, cy - h * 0.16f),
            size = Size(w * 0.14f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = strokeW),
        )
        drawLine(
            color = color,
            start = Offset(w * 0.39f, cy - h * 0.07f),
            end = Offset(w * 0.44f, cy - h * 0.07f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.39f, cy + h * 0.07f),
            end = Offset(w * 0.44f, cy + h * 0.07f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )

        // Right socket + cord
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.62f, cy - h * 0.16f),
            size = Size(w * 0.14f, h * 0.32f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
            style = Stroke(width = strokeW),
        )
        drawLine(
            color = color,
            start = Offset(w * 0.76f, cy),
            end = Offset(w * 0.94f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

private fun formatSession(totalSeconds: Long, persianDigits: Boolean): String {
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    val text = if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
    return localizeDigits(text, persianDigits)
}

@Composable
private fun errorCategoryRes(category: VpnErrorCategory): Int = when (category) {
    VpnErrorCategory.PERMISSION_DENIED -> R.string.error_cat_permission
    VpnErrorCategory.CONFIG_INVALID -> R.string.error_cat_config
    VpnErrorCategory.TUN_INTERFACE -> R.string.error_cat_tun
    VpnErrorCategory.TIMEOUT -> R.string.error_cat_timeout
    VpnErrorCategory.CORE_STOPPED -> R.string.error_cat_core
    VpnErrorCategory.OTHER -> R.string.error_cat_other
}

private fun copyErrorToClipboard(context: android.content.Context, friendly: String, raw: String) {
    runCatching {
        val manager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as android.content.ClipboardManager
        manager.setPrimaryClip(
            android.content.ClipData.newPlainText("Veyra error", "$friendly\n\nDetails:\n$raw"),
        )
    }
}
