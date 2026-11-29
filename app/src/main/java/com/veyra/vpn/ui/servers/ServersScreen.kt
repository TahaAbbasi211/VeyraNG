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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.IconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.CountryDetect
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
import androidx.compose.material3.ExperimentalMaterial3Api
import com.veyra.vpn.ui.components.SectionHeader
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SoftButton
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraSearchField
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ServersScreen(
    onOpenManualServer: (String?) -> Unit = {},
    viewModel: ServersViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var subscriptionInput by rememberSaveable { mutableStateOf("") }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showHttpProxyDialog by rememberSaveable { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<Server?>(null) }
    var renamingServer by remember { mutableStateOf<Server?>(null) }
    val clipboardManager = LocalClipboardManager.current
    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)
                ?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) viewModel.addFromText(text)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LaunchedEffect(state.subscriptionUrl) {
            state.subscriptionUrl?.takeIf { it.isNotBlank() }?.let { subscriptionInput = it }
        }
        LaunchedEffect(Unit) {
            viewModel.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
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
                    SectionHeader(text = stringResource(R.string.servers_recommended))
                    Spacer(Modifier.height(8.dp))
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
            if (state.manualServers.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        SectionHeader(text = stringResource(R.string.servers_manual_group))
                        Text(
                            text = stringResource(R.string.servers_manual_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
                item {
                    VeyraCard(contentPadding = PaddingValues(0.dp)) {
                        state.manualServers.forEachIndexed { index, server ->
                            ManualServerRow(
                                server = server,
                                selected = server.id == state.selectedServerId,
                                onSelect = { viewModel.selectServer(server.id) },
                                onEdit = {
                                    editingServer = server
                                    onOpenManualServer(server.id)
                                },
                                onRename = { renamingServer = server },
                                onDelete = { viewModel.deleteManual(server.id) },
                                onCopyLink = {
                                    clipboardManager.setText(AnnotatedString(server.rawLink))
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.servers_copy_link)) }
                                },
                            )
                            if (index != state.manualServers.lastIndex) {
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
                state.groups.forEach { group ->
                    item(key = "header-" + group.countryCode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VeyraTheme.colors.canvas)
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(countryNameRes(group.countryCode)),
                                style = MaterialTheme.typography.labelMedium,
                                color = VeyraTheme.colors.textMuted,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = group.countryCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = VeyraTheme.colors.textMuted.copy(alpha = 0.7f),
                            )
                        }
                    }
                    item(key = "group-" + group.countryCode) {
                        CountryGroupCard(
                            group = group,
                            selectedServerId = state.selectedServerId,
                            onSelect = viewModel::selectServer,
                        )
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAddSheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 96.dp, end = 16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.servers_add_cd),
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
    if (showAddSheet) {
        AddConfigSheet(
            onDismiss = { showAddSheet = false },
            onPaste = {
                showAddSheet = false
                val clipboard = clipboardManager.getText()?.toString()
                if (clipboard.isNullOrBlank()) {
                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.servers_clipboard_empty)) }
                } else {
                    viewModel.addFromText(clipboard)
                }
            },
            onFile = {
                showAddSheet = false
                filePickerLauncher.launch(arrayOf("text/*", "application/json", "application/octet-stream"))
            },
            onHttpProxy = {
                showAddSheet = false
                showHttpProxyDialog = true
            },
            onManualServer = {
                showAddSheet = false
                onOpenManualServer(null)
            },
        )
    }
    if (showHttpProxyDialog) {
        HttpProxyDialog(
            onDismiss = { showHttpProxyDialog = false },
            onSave = { host, port, user, pass, tls, name ->
                showHttpProxyDialog = false
                viewModel.addHttpProxy(host, port, user, pass, tls, name)
            },
        )
    }
    renamingServer?.let { target ->
        RenameDialog(
            currentName = target.name,
            onDismiss = { renamingServer = null },
            onSave = { newName ->
                viewModel.renameManual(target.id, newName)
                renamingServer = null
            },
        )
    }
}

@Composable
private fun ManualServerRow(
    server: Server,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onCopyLink: () -> Unit,
) {
    val colors = VeyraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.055f) else Color.Transparent)
            .selectable(
                selected = selected,
                enabled = server.unsupportedReason == null,
                role = Role.RadioButton,
                onClick = onSelect,
            )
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
            Text(
                text = when {
                    server.unsupportedReason != null -> stringResource(R.string.servers_unsupported)
                    else -> "${server.city} · ${server.protocol.name}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (server.isHealthy) colors.textMuted else colors.danger,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.mf_title_edit),
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onCopyLink) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.servers_copy_link),
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onRename) {
            Icon(
                imageVector = Icons.Rounded.DriveFileRenameOutline,
                contentDescription = stringResource(R.string.servers_rename),
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.servers_delete),
                tint = colors.danger,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddConfigSheet(
    onDismiss: () -> Unit,
    onPaste: () -> Unit,
    onFile: () -> Unit,
    onHttpProxy: () -> Unit,
    onManualServer: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VeyraTheme.colors.canvas,
        contentColor = VeyraTheme.colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.servers_add_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = VeyraTheme.colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.servers_add_paste),
                    icon = Icons.Rounded.ContentPaste,
                    onClick = onPaste,
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.servers_add_file),
                    icon = Icons.Rounded.Description,
                    onClick = onFile,
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.servers_add_http),
                    icon = Icons.Rounded.Language,
                    onClick = onHttpProxy,
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.servers_add_manual),
                    icon = Icons.Rounded.Tune,
                    onClick = onManualServer,
                )
            }
        }
    }
}

@Composable
private fun HttpProxyDialog(
    onDismiss: () -> Unit,
    onSave: (host: String, port: String, user: String, pass: String, tls: Boolean, name: String) -> Unit,
) {
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("") }
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var tls by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.servers_add_http)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text(stringResource(R.string.servers_http_host)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text(stringResource(R.string.servers_http_port)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text(stringResource(R.string.servers_http_user)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text(stringResource(R.string.servers_http_pass)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.servers_http_name)) },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = tls, onCheckedChange = { tls = it })
                    Text(stringResource(R.string.servers_http_tls), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(host, port, user, pass, tls, name) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun RenameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by rememberSaveable { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.servers_rename_title)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(stringResource(R.string.servers_rename_hint)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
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
            Text(
                text = com.veyra.vpn.domain.model.CountryDetect.flagEmoji(server.countryCode)
                    .ifBlank { "\uD83C\uDFAF" },
                style = MaterialTheme.typography.titleMedium,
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
                    else -> CountryDetect.countryName(server.countryCode) + " · " + server.protocol.name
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
