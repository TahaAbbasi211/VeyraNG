package com.veyra.vpn.ui.settings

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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.data.settings.InstalledAppsLoader
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.SettingsChoiceRow
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraSearchField
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SplitTunnelScreen(
    onBack: () -> Unit,
    viewModel: SplitTunnelViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val selectedCount = localizeDigits(
        stringResource(R.string.split_selected_count, state.selectedCount),
        persianDigits,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        VeyraTopBar(
            title = stringResource(R.string.split_title),
            subtitle = stringResource(R.string.split_subtitle),
            onBack = onBack,
            backContentDescription = stringResource(R.string.cd_back),
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = 8.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SettingsGroup {
                    SettingsChoiceRow(
                        title = stringResource(R.string.split_mode_all),
                        subtitle = stringResource(R.string.split_mode_all_desc),
                        selected = state.scope == ProxyScope.ALL,
                        onClick = { viewModel.setScope(ProxyScope.ALL) },
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = stringResource(R.string.split_mode_only),
                        subtitle = stringResource(R.string.split_mode_only_desc),
                        selected = state.scope == ProxyScope.ONLY_SELECTED,
                        onClick = { viewModel.setScope(ProxyScope.ONLY_SELECTED) },
                    )
                    SettingsDivider()
                    SettingsChoiceRow(
                        title = stringResource(R.string.split_mode_bypass),
                        subtitle = stringResource(R.string.split_mode_bypass_desc),
                        selected = state.scope == ProxyScope.BYPASS_SELECTED,
                        onClick = { viewModel.setScope(ProxyScope.BYPASS_SELECTED) },
                    )
                }
            }
            item {
                InfoBanner(
                    text = stringResource(R.string.settings_split_apply_note),
                    icon = Icons.Rounded.Info,
                    tone = colors.textMuted,
                )
            }
            if (state.scope == ProxyScope.ALL) {
                item {
                    InfoBanner(
                        text = stringResource(R.string.split_auto_switch_hint),
                        icon = Icons.Rounded.Info,
                        tone = colors.textMuted,
                    )
                }
            }
            item {
                VeyraSearchField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChanged,
                    placeholder = stringResource(R.string.split_search_hint),
                    searchContentDescription = stringResource(R.string.cd_search),
                    clearContentDescription = stringResource(R.string.cd_clear_search),
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsSectionLabel(
                        text = stringResource(R.string.split_title),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = selectedCount,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            when {
                state.isLoading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.4.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                state.apps.isEmpty() -> item {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.split_none_title),
                        subtitle = stringResource(R.string.split_none_subtitle),
                    )
                }
                else -> item {
                    VeyraCard(contentPadding = PaddingValues(0.dp)) {
                        state.apps.forEachIndexed { index, app ->
                            AppRow(
                                app = app,
                                checked = app.packageName in state.selectedAppIds,
                                onToggle = { viewModel.toggleApp(app.packageName) },
                            )
                            if (index != state.apps.lastIndex) {
                                SettingsDivider(indent = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: InstalledAppsLoader.AppEntry,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = VeyraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = app.label.take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (checked) R.string.servers_selected else R.string.split_app_not_selected,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) MaterialTheme.colorScheme.primary else colors.textMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = colors.textMuted,
                uncheckedTrackColor = colors.cardElevated,
                uncheckedBorderColor = colors.cardBorder,
            ),
        )
    }
}
