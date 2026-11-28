package com.veyra.vpn.ui.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.ui.common.countryNameRes
import com.veyra.vpn.ui.common.formatNumber
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.components.CountryBadge
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.LatencyChip
import com.veyra.vpn.ui.components.PrimaryButton
import com.veyra.vpn.ui.components.ScreenHeader
import com.veyra.vpn.ui.components.SectionHeader
import com.veyra.vpn.ui.components.SoftButton
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraSearchField
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ServersScreen(
    viewModel: ServersViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val snackbarHostState = remember { SnackbarHostState() }
    var subscriptionInput by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(state.subscriptionUrl) {
        state.subscriptionUrl?.takeIf { it.isNotBlank() }?.let { subscriptionInput = it }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                ScreenHeader(
                    title = stringResource(R.string.servers_title),
                    subtitle = stringResource(R.string.servers_subtitle),
                    trailing = {
                        SoftButton(
                            text = if (state.isTesting) {
                                stringResource(R.string.servers_testing)
                            } else {
                                stringResource(R.string.servers_test_all)
                            },
                            onClick = viewModel::testAll,
                            enabled = !state.isTesting && state.totalServerCount > 0,
                            leading = {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                    },
                )
            }
            item {
                SubscriptionCard(
                    value = subscriptionInput,
                    onValueChange = { subscriptionInput = it },
                    isImporting = state.isImporting,
                    hasServers = state.totalServerCount > 0,
                    error = state.importError,
                    onImport = { viewModel.importSubscription(subscriptionInput) },
                    onClear = {
                        subscriptionInput = ""
                        viewModel.clearSubscription()
                    },
                )
            }
            item {
                VeyraSearchField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChanged,
                    placeholder = stringResource(R.string.servers_search_hint),
                    searchContentDescription = stringResource(R.string.cd_search),
                    clearContentDescription = stringResource(R.string.cd_clear_search),
                )
            }
            if (state.isTesting) {
                item {
                    InfoBanner(
                        text = stringResource(R.string.servers_testing_wait),
                        icon = Icons.Rounded.NetworkCheck,
                        tone = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (state.totalServerCount > 0) {
                item {
                    AutoServerCard(
                        selected = state.isAuto,
                        onClick = viewModel::selectAuto,
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader(
                        text = stringResource(R.string.nav_servers),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = localizeDigits(
                            pluralStringResource(
                                R.plurals.servers_count,
                                state.totalCount,
                                state.totalCount,
                            ),
                            persianDigits,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            if (state.groups.isEmpty()) {
                item {
                    if (state.totalServerCount == 0 && state.query.isBlank()) {
                        EmptyState(
                            icon = Icons.Rounded.Link,
                            title = stringResource(R.string.servers_no_subscription_title),
                            subtitle = stringResource(R.string.servers_no_subscription_subtitle),
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.servers_empty_title),
                            subtitle = stringResource(R.string.servers_empty_subtitle),
                        )
                    }
                }
            } else {
                items(
                    items = state.groups,
                    key = { group -> group.countryCode },
                ) { group ->
                    CountryGroupCard(
                        group = group,
                        selectedServerId = state.selectedServerId,
                        onSelect = viewModel::selectServer,
                    )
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
private fun SubscriptionCard(
    value: String,
    onValueChange: (String) -> Unit,
    isImporting: Boolean,
    hasServers: Boolean,
    error: String?,
    onImport: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = VeyraTheme.colors
    VeyraCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.servers_subscription_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.servers_subscription_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.servers_subscription_hint)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            shape = RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.height(10.dp))
        PrimaryButton(
            text = stringResource(
                if (hasServers) R.string.servers_subscription_update else R.string.servers_subscription_import,
            ),
            onClick = onImport,
            enabled = value.isNotBlank(),
            loading = isImporting,
        )
        if (hasServers || value.isNotBlank()) {
            TextButton(
                onClick = onClear,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(
                    text = stringResource(R.string.servers_subscription_clear),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }
        }
        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger,
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = stringResource(R.string.servers_subscription_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun AutoServerCard(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) primary.copy(alpha = 0.08f) else colors.card,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) primary.copy(alpha = 0.48f) else colors.cardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(primary.copy(alpha = 0.28f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                        ),
                        RoundedCornerShape(14.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = stringResource(R.string.servers_auto_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    StatusPill(
                        text = stringResource(R.string.servers_auto_badge),
                        color = primary,
                        dot = false,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.servers_auto_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            SelectionIndicator(selected = selected)
        }
    }
}

@Composable
private fun CountryGroupCard(
    group: ServerGroup,
    selectedServerId: String?,
    onSelect: (String) -> Unit,
) {
    VeyraCard(contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(
                text = stringResource(countryNameRes(group.countryCode)),
                style = MaterialTheme.typography.titleSmall,
                color = VeyraTheme.colors.textPrimary,
            )
            Text(
                text = group.countryCode,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = VeyraTheme.colors.textMuted,
                modifier = Modifier
                    .background(VeyraTheme.colors.cardElevated, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatNumber(group.servers.size.toLong(), LocalPersianDigits.current),
                style = MaterialTheme.typography.labelSmall,
                color = VeyraTheme.colors.textMuted,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(VeyraTheme.colors.cardBorder),
        )
        group.servers.forEachIndexed { index, server ->
            ServerRow(
                server = server,
                selected = server.id == selectedServerId,
                onClick = { if (server.unsupportedReason == null) onSelect(server.id) },
            )
            if (index != group.servers.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 62.dp)
                        .height(1.dp)
                        .background(VeyraTheme.colors.cardBorder),
                )
            }
        }
    }
}

@Composable
private fun ServerRow(
    server: Server,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val rowDescription = stringResource(
        if (selected) R.string.cd_server_selected else R.string.cd_server_row,
        server.name,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.055f) else Color.Transparent)
            .selectable(
                selected = selected,
                enabled = server.unsupportedReason == null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = rowDescription }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(colors.cardElevated, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Dns,
                contentDescription = null,
                tint = if (server.isHealthy) colors.textSecondary else colors.danger,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = server.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    server.unsupportedReason != null -> stringResource(R.string.servers_unsupported)
                    server.isHealthy -> "${server.city} · ${server.protocol.name}"
                    else -> stringResource(R.string.servers_unhealthy)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (server.isHealthy) colors.textMuted else colors.danger,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            LatencyChip(latencyMs = server.latencyMs)
            if (selected) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = stringResource(R.string.servers_selected),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionIndicator(selected: Boolean) {
    if (selected) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(VeyraTheme.colors.cardElevated),
        )
    }
}
