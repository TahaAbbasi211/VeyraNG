package com.veyra.vpn.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.AccountSession
import com.veyra.vpn.domain.model.PlanType
import com.veyra.vpn.ui.common.dataSizeText
import com.veyra.vpn.ui.common.formatDate
import com.veyra.vpn.ui.common.formatPercent
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.SettingsValue
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AccountScreen(
    onBack: () -> Unit,
    viewModel: AccountViewModel = koinViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val currentSession = session
    if (currentSession == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }
    val colors = VeyraTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.account_copied)
    var showDeactivateDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState()),
        ) {
            VeyraTopBar(
                title = stringResource(R.string.account_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
            )
            Column(
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
            ) {
                Spacer(Modifier.height(4.dp))
                AccountHero(session = currentSession)
                Spacer(Modifier.height(20.dp))
                TrafficCard(session = currentSession)
                Spacer(Modifier.height(22.dp))
                SettingsSectionLabel(text = stringResource(R.string.account_details_section))
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.account_plan_label),
                        trailing = {
                            SettingsValue(
                                text = when (currentSession.plan) {
                                    PlanType.COMMUNITY -> stringResource(R.string.account_plan)
                                },
                            )
                        },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.account_expiry),
                        trailing = { SettingsValue(formatDate(currentSession.traffic.expiresAtMillis)) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.account_activated),
                        trailing = { SettingsValue(formatDate(currentSession.activatedAtMillis)) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.account_code),
                        trailing = {
                            SettingsValue(
                                text = currentSession.codeMasked,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        },
                    )
                }
                Spacer(Modifier.height(22.dp))
                SettingsSectionLabel(text = stringResource(R.string.account_device))
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.account_device_id),
                        subtitle = currentSession.deviceId,
                        trailing = {
                            IconButton(
                                onClick = {
                                    copyDeviceId(context, currentSession.deviceId)
                                    scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.account_copy_device),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        },
                    )
                }
                Spacer(Modifier.height(18.dp))
                InfoBanner(
                    text = stringResource(R.string.account_secure_note),
                    icon = Icons.Rounded.Lock,
                    tone = colors.success,
                )
                Spacer(Modifier.height(10.dp))
                InfoBanner(
                    text = stringResource(R.string.account_reactivate_note),
                    tone = colors.textMuted,
                )
                Spacer(Modifier.height(22.dp))
                Surface(
                    onClick = { showDeactivateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.danger.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.danger.copy(alpha = 0.35f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.account_deactivate),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.danger,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(stringResource(R.string.account_deactivate_title)) },
            text = { Text(stringResource(R.string.account_deactivate_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeactivateDialog = false
                        viewModel.deactivate()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.account_deactivate_confirm),
                        color = colors.danger,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) {
                    Text(
                        text = stringResource(R.string.account_deactivate_cancel),
                        color = colors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun AccountHero(session: AccountSession) {
    val colors = VeyraTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.13f),
                        colors.card,
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), shape)
            .padding(20.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.WorkspacePremium,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(116.dp),
        )
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.account_plan_label),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = colors.textSecondary,
                        )
                        Text(
                            text = stringResource(R.string.account_plan),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                    }
                }
                StatusPill(
                    text = stringResource(R.string.account_active),
                    color = colors.success,
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = stringResource(R.string.account_expiry),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatDate(session.traffic.expiresAtMillis),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .background(colors.canvas.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = session.codeMasked,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun TrafficCard(session: AccountSession) {
    val colors = VeyraTheme.colors
    val traffic = session.traffic
    val persianDigits = LocalPersianDigits.current
    VeyraCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.account_traffic),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
            Text(
                text = stringResource(
                    R.string.percent_value,
                    formatPercent(traffic.usedFraction, persianDigits),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.account_traffic_value,
                dataSizeText(traffic.usedBytes),
                dataSizeText(traffic.totalBytes),
            ),
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(13.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(colors.cardElevated, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(traffic.usedFraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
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
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(
                R.string.home_expires_on,
                formatDate(traffic.expiresAtMillis),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
        )
    }
}

private fun copyDeviceId(context: Context, deviceId: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Veyra device ID", deviceId))
}