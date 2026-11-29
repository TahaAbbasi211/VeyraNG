package com.veyra.vpn.ui.home

import android.app.Activity
import android.net.VpnService
import android.os.Build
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
import android.widget.Toast
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.CountryDetect
import com.veyra.vpn.domain.model.VpnErrorCategory
import com.veyra.vpn.domain.model.VpnPhase
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.common.speedText
import com.veyra.vpn.ui.components.CountryBadge
import com.veyra.vpn.ui.components.IconCircleButton
import com.veyra.vpn.ui.components.SectionHeader
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraLogo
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
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val context = LocalContext.current
    val connected = state.phase == VpnPhase.CONNECTED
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
        if (state.phase == VpnPhase.DISCONNECTED || state.phase == VpnPhase.ERROR) {
            val request = VpnService.prepare(context)
            if (request != null) vpnPermissionLauncher.launch(request) else viewModel.toggleConnection()
        } else {
            viewModel.toggleConnection()
        }
    }

    // Session clock ticks once a second while connected.
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.phase) {
        while (state.phase == VpnPhase.CONNECTED) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val sessionText = state.connectedAtMillis
        ?.let { formatSession(((nowMillis - it) / 1_000L).coerceAtLeast(0L), persianDigits) }
        ?.let { stringResource(R.string.home_protected_for, it) }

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
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- Status card (tap = connect / disconnect) ----
        VeyraCard(onClick = onToggle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            if (connected) colors.successSoft else colors.stateAccentSoft,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (connected) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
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
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (state.phase == VpnPhase.ERROR) colors.danger else colors.textPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sessionText
                            ?: stringResource(
                                if (connected) {
                                    R.string.home_subtitle_connected
                                } else {
                                    R.string.home_subtitle_disconnected
                                },
                            ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---- Globe card ----
        VeyraCard {
            Text(
                text = stringResource(R.string.home_route_line, state.server?.name ?: "—"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlobeCanvas(
                    countryCode = state.server?.countryCode,
                    connected = connected,
                    size = 280.dp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.server?.let {
                        val countryName = CountryDetect.byCode(it.countryCode)?.name
                        if (countryName != null) {
                            stringResource(R.string.home_ip_now, countryName)
                        } else {
                            stringResource(R.string.home_ip_now_unknown)
                        }
                    } ?: stringResource(R.string.home_ip_now_unknown),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (connected) colors.success else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = localizeDigits(
                        pluralStringResource(R.plurals.servers_count, state.serversReady, state.serversReady),
                        persianDigits,
                    ) + " " + stringResource(R.string.home_servers_ready),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        // ---- Metric chips: ping / data used / time ----
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricChip(
                label = stringResource(R.string.home_ping),
                value = state.latencyMs?.let {
                    localizeDigits(stringResource(R.string.home_latency, it), persianDigits)
                } ?: stringResource(R.string.value_none),
                modifier = Modifier.weight(1f),
            )
            MetricChip(
                label = stringResource(R.string.home_data_used),
                value = if (connected) speedText(state.downloadBytesPerSecond + state.uploadBytesPerSecond) else stringResource(R.string.value_none),
                modifier = Modifier.weight(1f),
            )
            MetricChip(
                label = stringResource(R.string.home_session),
                value = sessionText?.substringAfter(" ")?.let {
                    localizeDigits(it, persianDigits)
                } ?: stringResource(R.string.value_none),
                modifier = Modifier.weight(1f),
            )
        }

        // ---- Error details ----
        if (state.phase == VpnPhase.ERROR && !state.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            val friendly = stringResource(errorCategoryRes(state.errorCategory))
            VeyraCard(onClick = onToggle) {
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

        // ---- Slim subscription usage ----
        val traffic = state.traffic
        if (traffic != null) {
            Spacer(Modifier.height(14.dp))
            VeyraCard(onClick = onOpenServers) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(colors.stateAccentSoft, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = traffic.title?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.home_traffic_left),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (traffic.hasQuota) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    R.string.home_traffic_of,
                                    dataSizeText(traffic.remainingBytes),
                                    dataSizeText(traffic.totalBytes),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    VeyraCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VeyraTheme.colors.textMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = VeyraTheme.colors.textPrimary,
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
