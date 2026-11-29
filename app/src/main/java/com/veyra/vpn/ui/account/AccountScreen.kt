package com.veyra.vpn.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.theme.LocalPersianDigits
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.SubscriptionInfo
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.formatDate
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SettingsValue
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Subscription details. Every value comes from the provider's Subscription-Userinfo /
 * Profile-Title headers; nothing here is invented. When no subscription is imported the
 * screen shows an empty state instead.
 */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onOpenServers: () -> Unit = {},
    viewModel: AccountViewModel = koinViewModel(),
) {
    val subscriptionUrl by viewModel.subscriptionUrl.collectAsStateWithLifecycle()
    val info by viewModel.subscriptionInfo.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            VeyraTopBar(
                title = stringResource(R.string.account_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
            )
            if (subscriptionUrl.isNullOrBlank()) {
                EmptyState(
                    icon = Icons.Rounded.Link,
                    title = stringResource(R.string.servers_no_subscription_title),
                    subtitle = stringResource(R.string.servers_no_subscription_subtitle),
                )
            } else {
                val current = info
                if (current != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.ScreenPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ringAccent = VeyraTheme.colors.success
                        Canvas(modifier = Modifier.size(84.dp)) {
                            val accent = ringAccent
                            drawCircle(
                                color = accent.copy(alpha = 0.15f),
                                radius = size.minDimension / 2f - 4.dp.toPx(),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx()),
                            )
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = 360f * current.usedFraction,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 8.dp.toPx(),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                ),
                            )
                            drawContext.canvas.nativeCanvas.drawText(
                                "" + (current.usedFraction * 100).toInt() + "%",
                                center.x,
                                center.y + 10f,
                                android.graphics.Paint().apply {
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    textSize = 34f
                                    isAntiAlias = true
                                    setColor(android.graphics.Color.parseColor("#17233C"))
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ServiceChip(
                            label = stringResource(R.string.services_data_left),
                            value = if (current.hasQuota) dataSizeText(current.remainingBytes) else stringResource(R.string.value_none),
                            modifier = Modifier.weight(1f),
                        )
                        ServiceChip(
                            label = stringResource(R.string.services_time_left),
                            value = current.expiresInDays()?.let {
                                val d = LocalPersianDigits.current
                                localizeDigits(stringResource(R.string.home_expires_days, it), d)
                            } ?: stringResource(R.string.value_none),
                            modifier = Modifier.weight(1f),
                        )
                        ServiceChip(
                            label = stringResource(R.string.services_ends),
                            value = current.expiresAtMillis?.let { formatDate(it) } ?: stringResource(R.string.value_none),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                SettingsGroup(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.ScreenPadding),
                ) {
                    if (current != null) {
                        SubscriptionRows(info = current)
                    } else {
                        SettingsRow(
                            title = stringResource(R.string.account_no_info_title),
                            subtitle = stringResource(R.string.account_no_info_body),
                        )
                    }
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.servers_title),
                        subtitle = servers.size.toString(),
                        onClick = onOpenServers,
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.account_refresh),
                        trailing = if (isRefreshing) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = viewModel::refresh,
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.account_clear),
                        subtitle = stringResource(R.string.account_clear_sub),
                        destructive = true,
                        onClick = { showClearDialog = true },
                    )
                }
                Text(
                    text = stringResource(R.string.servers_subscription_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.ScreenPadding, vertical = 10.dp),
                )
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.account_clear_title)) },
            text = { Text(stringResource(R.string.account_clear_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    viewModel.clearAll()
                }) {
                    Text(stringResource(R.string.account_clear_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.account_clear_cancel))
                }
            },
        )
    }
}

@Composable
private fun ServiceChip(label: String, value: String, modifier: Modifier = Modifier) {
    VeyraCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VeyraTheme.colors.textMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = VeyraTheme.colors.textPrimary,
        )
    }
}

@Composable
private fun SubscriptionRows(info: SubscriptionInfo) {
    SettingsRow(
        title = stringResource(R.string.account_title_label),
        trailing = { SettingsValue(info.title ?: stringResource(R.string.value_none)) },
    )
    SettingsDivider()
    if (info.hasQuota) {
        SettingsRow(
            title = stringResource(R.string.account_uploaded),
            trailing = { SettingsValue(dataSizeText(info.uploadBytes)) },
        )
        SettingsDivider()
        SettingsRow(
            title = stringResource(R.string.account_downloaded),
            trailing = { SettingsValue(dataSizeText(info.downloadBytes)) },
        )
        SettingsDivider()
        SettingsRow(
            title = stringResource(R.string.account_total),
            trailing = { SettingsValue(dataSizeText(info.totalBytes)) },
        )
        SettingsDivider()
        SettingsRow(
            title = stringResource(R.string.account_used),
            trailing = { SettingsValue(dataSizeText(info.usedBytes)) },
        )
        SettingsDivider()
    }
    SettingsRow(
        title = stringResource(R.string.account_expiry),
        trailing = {
            SettingsValue(
                info.expiresAtMillis?.let { formatDate(it) }
                    ?: stringResource(R.string.home_expires_unknown),
            )
        },
    )
    info.updateIntervalHours?.let {
        SettingsDivider()
        SettingsRow(
            title = stringResource(R.string.account_interval),
            trailing = { SettingsValue(it.toString()) },
        )
    }
}
