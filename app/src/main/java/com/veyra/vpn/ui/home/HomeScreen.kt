package com.veyra.vpn.ui.home

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.VpnService
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.ui.common.countryNameRes
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.formatData
import com.veyra.vpn.ui.common.formatDate
import com.veyra.vpn.ui.common.formatPercent
import com.veyra.vpn.ui.components.ConnectButton
import com.veyra.vpn.ui.components.CountryBadge
import com.veyra.vpn.ui.components.IconCircleButton
import com.veyra.vpn.ui.components.LatencyChip
import com.veyra.vpn.ui.components.SectionHeader
import com.veyra.vpn.ui.components.Sparkline
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraLogo
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onOpenServers: () -> Unit,
    onOpenAccount: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val context = LocalContext.current
    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.toggleConnection()
        } else {
            viewModel.reportError(context.getString(R.string.home_vpn_permission_denied))
        }
    }
    val connectionError = state.errorMessage
    val onConnectClick = {
        if (state.phase == VpnPhase.DISCONNECTED || state.phase == VpnPhase.ERROR) {
            if (state.server == null) {
                viewModel.toggleConnection()
            } else {
                val request = VpnService.prepare(context)
                if (request != null) vpnPermissionLauncher.launch(request) else viewModel.toggleConnection()
            }
        } else {
            viewModel.toggleConnection()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(8.dp))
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
                    size = 46.dp,
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(34.dp))
            Text(
                text = stringResource(R.string.home_eyebrow),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.7.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(22.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(300.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    if (state.phase == VpnPhase.CONNECTED) {
                                        colors.glowSecondary.copy(alpha = 0.5f)
                                    } else {
                                        colors.glowPrimary.copy(alpha = 0.55f)
                                    },
                                    androidx.compose.ui.graphics.Color.Transparent,
                                ),
                            ),
                            CircleShape,
                        ),
                )
                ConnectButton(
                    phase = state.phase,
                    onClick = onConnectClick,
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(
                    when (state.phase) {
                        VpnPhase.CONNECTED -> R.string.home_subtitle_connected
                        VpnPhase.CONNECTING -> R.string.home_subtitle_connecting
                        VpnPhase.DISCONNECTING -> R.string.home_subtitle_disconnecting
                        VpnPhase.ERROR -> R.string.home_subtitle_error
                        VpnPhase.DISCONNECTED -> R.string.home_subtitle_disconnected
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
            if (state.phase == VpnPhase.ERROR && !connectionError.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                val friendly = stringResource(errorCategoryRes(state.errorCategory))
                ConnectionErrorCard(
                    friendly = friendly,
                    raw = connectionError,
                    onCopy = {
                        copyErrorToClipboard(context, friendly = friendly, raw = connectionError)
                        Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = viewModel::clearError,
                )
            }

            Spacer(Modifier.height(34.dp))
            SectionHeader(
                text = stringResource(R.string.home_current_server),
                trailing = {
                    if (state.isAuto) {
                        StatusPill(
                            text = stringResource(R.string.home_auto_badge),
                            color = MaterialTheme.colorScheme.primary,
                            dot = false,
                        )
                    }
                },
            )
            Spacer(Modifier.height(9.dp))
            VeyraCard(onClick = onOpenServers) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    CountryBadge(countryCode = state.server?.countryCode ?: "--")
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.server?.name ?: stringResource(R.string.home_state_disconnected),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (state.server != null) {
                                "${stringResource(countryNameRes(state.server!!.countryCode))} · ${state.server!!.protocol.name}"
                            } else {
                                stringResource(R.string.value_none)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        LatencyChip(latencyMs = state.latencyMs)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.home_change),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            SectionHeader(text = stringResource(R.string.home_live_speed))
            Spacer(Modifier.height(9.dp))
            VeyraCard {
                val downSize = formatData(state.downloadBytesPerSecond, persianDigits)
                val upSize = formatData(state.uploadBytesPerSecond, persianDigits)
                val downUnit = stringResource(downSize.unitRes)
                val upUnit = stringResource(upSize.unitRes)
                val isConnected = state.phase == VpnPhase.CONNECTED
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_download),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (isConnected) downSize.value else stringResource(R.string.value_none),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                            )
                            if (isConnected) {
                                Text(
                                    text = stringResource(R.string.unit_per_second, downUnit),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(bottom = 5.dp, start = 5.dp),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .width(1.dp)
                            .height(52.dp)
                            .background(colors.cardBorder),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_upload),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = if (isConnected) upSize.value else stringResource(R.string.value_none),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                            )
                            if (isConnected) {
                                Text(
                                    text = stringResource(R.string.unit_per_second, upUnit),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.padding(bottom = 5.dp, start = 5.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val chartDescription = stringResource(R.string.home_speed_chart_description)
                Sparkline(
                    values = state.speedHistory,
                    modifier = Modifier.semantics { contentDescription = chartDescription },
                    lineColor = if (isConnected) colors.chartLine else colors.cardBorder,
                )
            }

            Spacer(Modifier.height(28.dp))
            val traffic = state.traffic
            VeyraCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.home_traffic_left),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                    if (traffic != null && traffic.hasQuota) {
                        Text(
                            text = stringResource(
                                R.string.percent_value,
                                formatPercent(traffic.remainingFraction, persianDigits),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.success,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                if (traffic == null) {
                    Text(
                        text = stringResource(R.string.home_traffic_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onOpenServers) {
                        Text(
                            text = stringResource(R.string.home_traffic_empty_cta),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    if (!traffic.title.isNullOrBlank()) {
                        Text(
                            text = traffic.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    if (traffic.hasQuota) {
                        Text(
                            text = dataSizeText(traffic.remainingBytes),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(13.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .background(colors.cardElevated, CircleShape),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(traffic.usedFraction.coerceIn(0.02f, 1f))
                                    .height(7.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.secondary,
                                            ),
                                        ),
                                        CircleShape,
                                    ),
                            )
                        }
                        Spacer(Modifier.height(11.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.home_traffic_of,
                                    dataSizeText(traffic.usedBytes),
                                    dataSizeText(traffic.totalBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = traffic.expiresAtMillis?.let {
                                    stringResource(R.string.home_expires_on, formatDate(it))
                                } ?: stringResource(R.string.home_expires_unknown),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.home_traffic_no_quota),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        traffic.expiresAtMillis?.let {
                            Text(
                                text = stringResource(R.string.home_expires_on, formatDate(it)),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
        }
    }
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

private fun copyErrorToClipboard(context: Context, friendly: String, raw: String) {
    val payload = "$friendly\n\nDetails:\n$raw"
    runCatching {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("Veyra error", payload))
    }
}

/** One plain sentence above the preserved raw error, with copy and dismiss actions. */
@Composable
private fun ConnectionErrorCard(
    friendly: String,
    raw: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val copyDescription = stringResource(R.string.home_error_copy)
    val dismissDescription = stringResource(R.string.home_error_dismiss)
    VeyraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_error_details),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = raw,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Column {
                IconCircleButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = copyDescription,
                    onClick = onCopy,
                    size = 40.dp,
                    containerColor = colors.cardElevated,
                    contentColor = colors.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                IconCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = dismissDescription,
                    onClick = onDismiss,
                    size = 40.dp,
                    containerColor = colors.cardElevated,
                    contentColor = colors.textSecondary,
                )
            }
        }
    }
}
