package com.veyra.vpn.ui.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.LogEntry
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.ui.common.formatDate
import com.veyra.vpn.ui.common.formatTime
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LogsScreen(
    onBack: () -> Unit,
    viewModel: LogsViewModel = koinViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clearedMessage = stringResource(R.string.logs_clear_done)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            VeyraTopBar(
                title = stringResource(R.string.logs_title),
                subtitle = stringResource(R.string.logs_subtitle),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
                trailing = {
                    IconButton(
                        onClick = {
                            viewModel.clear()
                            scope.launch { snackbarHostState.showSnackbar(clearedMessage) }
                        },
                        enabled = entries.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.logs_clear),
                            tint = if (entries.isNotEmpty()) colors.textSecondary else colors.textMuted.copy(alpha = 0.4f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                },
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    top = 8.dp,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                item {
                    InfoBanner(
                        text = stringResource(R.string.logs_privacy),
                        icon = Icons.Rounded.Shield,
                        tone = colors.success,
                    )
                }
                if (entries.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = stringResource(R.string.logs_empty_title),
                            subtitle = stringResource(R.string.logs_empty_subtitle),
                        )
                    }
                } else {
                    items(
                        items = entries,
                        key = { entry -> entry.id },
                    ) { entry ->
                        LogEntryCard(entry = entry)
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}

@Composable
private fun LogEntryCard(entry: LogEntry) {
    val colors = VeyraTheme.colors
    val tone = eventColor(entry.event)
    VeyraCard(contentPadding = PaddingValues(horizontal = 15.dp, vertical = 13.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(tone.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = eventIcon(entry.event),
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eventTitle(entry),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${formatDate(entry.timestampMillis)} · ${formatTime(entry.timestampMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun eventTitle(entry: LogEntry): String {
    val server = entry.serverName ?: stringResource(R.string.value_none)
    return when (entry.event) {
        LogEvent.ACTIVATED -> stringResource(R.string.log_activated)
        LogEvent.CONNECTING -> stringResource(R.string.log_connecting, server)
        LogEvent.CONNECTED -> stringResource(R.string.log_connected, server)
        LogEvent.DISCONNECTED -> stringResource(R.string.log_disconnected)
        LogEvent.SERVER_SELECTED -> stringResource(R.string.log_server_selected, server)
        LogEvent.AUTO_SELECTED -> stringResource(R.string.log_auto_selected, server)
        LogEvent.LATENCY_TESTED -> stringResource(R.string.log_latency_tested)
        LogEvent.DEACTIVATED -> stringResource(R.string.log_deactivated)
    }
}

private fun eventIcon(event: LogEvent) = when (event) {
    LogEvent.ACTIVATED -> Icons.Rounded.CheckCircle
    LogEvent.CONNECTING -> Icons.Rounded.Bolt
    LogEvent.CONNECTED -> Icons.Rounded.Shield
    LogEvent.DISCONNECTED -> Icons.Rounded.PowerSettingsNew
    LogEvent.SERVER_SELECTED -> Icons.Rounded.SwapHoriz
    LogEvent.AUTO_SELECTED -> Icons.Rounded.AutoAwesome
    LogEvent.LATENCY_TESTED -> Icons.Rounded.Speed
    LogEvent.DEACTIVATED -> Icons.AutoMirrored.Rounded.Logout
}

@Composable
private fun eventColor(event: LogEvent): Color = when (event) {
    LogEvent.ACTIVATED, LogEvent.CONNECTED -> VeyraTheme.colors.success
    LogEvent.CONNECTING -> VeyraTheme.colors.warning
    LogEvent.DISCONNECTED -> VeyraTheme.colors.textMuted
    LogEvent.SERVER_SELECTED, LogEvent.AUTO_SELECTED -> MaterialTheme.colorScheme.primary
    LogEvent.LATENCY_TESTED -> MaterialTheme.colorScheme.secondary
    LogEvent.DEACTIVATED -> VeyraTheme.colors.danger
}
