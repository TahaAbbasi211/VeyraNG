package com.veyra.vpn.ui.account

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.SubscriptionInfo
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.formatDate
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.PrimaryButton
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.SettingsValue
import com.veyra.vpn.ui.components.SoftButton
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.neuInset
import com.veyra.vpn.ui.components.neuRaised
import com.veyra.vpn.ui.components.neuRaisedCircle
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlin.math.roundToInt
import org.koin.compose.viewmodel.koinViewModel

/**
 * Top-level Services screen displaying real subscription quota, expiry, and actions.
 */
@Composable
fun AccountScreen(
    @Suppress("UNUSED_PARAMETER") onBack: () -> Unit = {},
    onOpenServers: () -> Unit = {},
    viewModel: AccountViewModel = koinViewModel(),
) {
    val subscriptionUrl by viewModel.subscriptionUrl.collectAsStateWithLifecycle()
    val info by viewModel.subscriptionInfo.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.services_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .neuRaisedCircle(elevation = 6.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isRefreshing && !subscriptionUrl.isNullOrBlank(),
                            role = Role.Button,
                            onClick = viewModel::refresh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AccentIdle,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.account_refresh),
                            tint = AccentIdle,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            if (subscriptionUrl.isNullOrBlank()) {
                EmptyState(
                    icon = Icons.Rounded.Link,
                    title = stringResource(R.string.servers_no_subscription_title),
                    subtitle = stringResource(R.string.servers_no_subscription_subtitle),
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    text = stringResource(R.string.home_traffic_empty_cta),
                    onClick = onOpenServers,
                )
            } else {
                val current = info
                if (current != null) {
                    val expired = current.isExpired()
                    val remainingFraction = if (current.hasQuota) current.remainingFraction else 1f
                    val remainingPct = (remainingFraction * 100f).roundToInt().coerceIn(0, 100)
                    val pctText = localizeDigits("$remainingPct%", persianDigits)

                    VeyraCard(
                        cornerRadius = 26.dp,
                        elevation = 9.dp,
                        borderColor = AccentIdle.copy(alpha = 0.80f),
                        borderWidth = 1.6.dp,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Remaining-quota circular gauge
                            Box(
                                modifier = Modifier.size(68.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.size(68.dp)) {
                                    val strokeW = 7.dp.toPx()
                                    val r = size.minDimension / 2f - strokeW / 2f
                                    drawCircle(
                                        color = colors.surfaceInset,
                                        radius = r,
                                        style = Stroke(width = strokeW),
                                    )
                                    drawArc(
                                        color = if (expired) colors.danger else AccentIdle,
                                        startAngle = -90f,
                                        sweepAngle = 360f * remainingFraction.coerceIn(0f, 1f),
                                        useCenter = false,
                                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                                        size = Size(size.width - strokeW, size.height - strokeW),
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                                    )
                                    drawContext.canvas.nativeCanvas.drawText(
                                        pctText,
                                        center.x,
                                        center.y + 5.dp.toPx(),
                                        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                            textAlign = android.graphics.Paint.Align.CENTER
                                            textSize = 15.sp.toPx()
                                            isFakeBoldText = true
                                            color = colors.textPrimary.toArgb()
                                        },
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = current.title?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.services_default_title),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = localizeDigits(
                                        pluralStringResource(
                                            R.plurals.services_server_count,
                                            servers.size,
                                            servers.size,
                                        ),
                                        persianDigits,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                                Spacer(Modifier.height(6.dp))
                                StatusPill(
                                    text = stringResource(
                                        if (expired) R.string.services_expired else R.string.account_active,
                                    ),
                                    color = if (expired) colors.danger else colors.success,
                                    background = if (expired) colors.dangerSoft else colors.successSoft,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallNeuIconButton(
                                    icon = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.account_refresh),
                                    tint = colors.textPrimary,
                                    onClick = viewModel::refresh,
                                )
                                SmallNeuIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.account_clear),
                                    tint = colors.danger,
                                    onClick = { showClearDialog = true },
                                )
                            }
                        }

                        if (current.hasQuota) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(
                                    R.string.services_used_of,
                                    dataSizeText(current.usedBytes),
                                    dataSizeText(current.totalBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            Spacer(Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .neuInset(cornerRadius = 4.dp, depth = 2.5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            ) {
                                val fraction = current.usedFraction.coerceIn(0f, 1f)
                                if (fraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                                            .background(AccentIdle, RoundedCornerShape(4.dp)),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ServiceInsetWell(
                                label = stringResource(R.string.services_data_left),
                                value = if (current.hasQuota) {
                                    dataSizeText(current.remainingBytes)
                                } else {
                                    stringResource(R.string.services_unlimited)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            ServiceInsetWell(
                                label = stringResource(R.string.services_time_left),
                                value = current.expiresInDays()?.let {
                                    localizeDigits(
                                        stringResource(R.string.services_days_left, it),
                                        persianDigits,
                                    )
                                } ?: stringResource(R.string.services_unlimited),
                                modifier = Modifier.weight(1f),
                            )
                            ServiceInsetWell(
                                label = stringResource(R.string.services_ends),
                                value = current.expiresAtMillis?.let { formatDate(it) }
                                    ?: stringResource(R.string.value_none),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SoftButton(
                                text = stringResource(R.string.services_servers_btn),
                                onClick = onOpenServers,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            )
                            PrimaryButton(
                                text = stringResource(R.string.services_refresh_btn),
                                onClick = viewModel::refresh,
                                loading = isRefreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    SettingsSectionLabel(text = stringResource(R.string.account_details_section))
                } else {
                    VeyraCard {
                        Text(
                            text = stringResource(R.string.account_no_info_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.account_no_info_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                SettingsGroup(modifier = Modifier.fillMaxWidth()) {
                    if (current != null) {
                        SubscriptionRows(info = current)
                        SettingsDivider()
                    }
                    SettingsRow(
                        title = stringResource(R.string.servers_title),
                        subtitle = localizeDigits(servers.size.toString(), persianDigits),
                        onClick = onOpenServers,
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
                        .padding(vertical = 12.dp),
                )
            }

            Spacer(Modifier.height(124.dp))
            Spacer(Modifier.navigationBarsPadding())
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
private fun SmallNeuIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .neuRaised(cornerRadius = 12.dp, elevation = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ServiceInsetWell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = VeyraTheme.colors
    Column(
        modifier = modifier
            .neuInset(cornerRadius = 14.dp, depth = 3.5.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
