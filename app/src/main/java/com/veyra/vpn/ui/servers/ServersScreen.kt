package com.veyra.vpn.ui.servers

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.CountryResolver
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.domain.model.ServerAutoPingPolicy
import com.veyra.vpn.ui.components.CountryFlag
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.LatencyChip
import com.veyra.vpn.ui.components.PrimaryButton
import com.veyra.vpn.ui.components.SectionHeader
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraSearchField
import com.veyra.vpn.ui.components.neuInset
import com.veyra.vpn.ui.components.neuRaised
import com.veyra.vpn.ui.theme.AccentIdle
import com.veyra.vpn.ui.theme.AccentIdleDeep
import com.veyra.vpn.ui.theme.Dimens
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var subscriptionInput by rememberSaveable { mutableStateOf("") }
    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var showSubscriptionDialog by rememberSaveable { mutableStateOf(false) }
    var showHttpProxyDialog by rememberSaveable { mutableStateOf(false) }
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
        LaunchedEffect(Unit) {
            viewModel.onServersScreenEntered()
        }
        LaunchedEffect(state.totalServerCount) {
            if (state.totalServerCount > 0) viewModel.onServersScreenEntered()
        }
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
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.servers_choose_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeuHeaderSquareButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.servers_add_cd),
                            onClick = { showAddSheet = true },
                        )
                        NeuHeaderSquareButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.servers_test_all),
                            loading = state.isTesting,
                            enabled = !state.isTesting && state.totalServerCount > 0,
                            onClick = viewModel::testAll,
                        )
                    }
                }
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

            if (state.totalServerCount == 0 && state.subscriptionUrl.isNullOrBlank()) {
                item {
                    SubscriptionCard(
                        value = subscriptionInput,
                        onValueChange = { subscriptionInput = it },
                        isImporting = state.isImporting,
                        hasServers = false,
                        error = state.importError,
                        onImport = { viewModel.importSubscription(subscriptionInput) },
                        onClear = {
                            subscriptionInput = ""
                            viewModel.clearSubscription()
                        },
                    )
                }
            }

            if (state.totalServerCount > 0) {
                item {
                    SectionHeader(text = stringResource(R.string.servers_recommended))
                    Spacer(Modifier.height(6.dp))
                    AutoServerCard(
                        selected = state.isAuto,
                        onClick = viewModel::selectAuto,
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
                items(state.manualServers, key = { "manual-${it.id}" }) { server ->
                    ManualServerCard(
                        server = server,
                        selected = server.id == state.selectedServerId,
                        onSelect = { viewModel.selectServer(server.id) },
                        onEdit = { onOpenManualServer(server.id) },
                        onRename = { renamingServer = server },
                        onDelete = { viewModel.deleteManual(server.id) },
                        onCopyLink = {
                            clipboardManager.setText(AnnotatedString(server.rawLink))
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.servers_copy_link))
                            }
                        },
                    )
                }
            }

            if (state.servers.isEmpty() && state.manualServers.isEmpty()) {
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
            } else if (state.servers.isNotEmpty()) {
                item {
                    SectionHeader(
                        text = stringResource(R.string.servers_your_servers),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(state.servers, key = { it.id }) { server ->
                    ServerCard(
                        server = server,
                        selected = server.id == state.selectedServerId,
                        isTesting = state.isTesting,
                        onClick = {
                            if (server.unsupportedReason == null) {
                                viewModel.selectServer(server.id)
                            }
                        },
                    )
                }
            }

            if (state.totalServerCount > 0) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.servers_failover_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.navigationBarsPadding())
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 100.dp),
        )
    }

    if (showAddSheet) {
        AddConfigSheet(
            onDismiss = { showAddSheet = false },
            onSubscription = {
                showAddSheet = false
                showSubscriptionDialog = true
            },
            onPaste = {
                showAddSheet = false
                val clipboard = clipboardManager.getText()?.toString()
                if (clipboard.isNullOrBlank()) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.servers_clipboard_empty))
                    }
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

    if (showSubscriptionDialog) {
        SubscriptionDialog(
            value = subscriptionInput,
            onValueChange = { subscriptionInput = it },
            isImporting = state.isImporting,
            hasServers = state.totalServerCount > 0,
            error = state.importError,
            onImport = {
                viewModel.importSubscription(subscriptionInput)
                showSubscriptionDialog = false
            },
            onClear = {
                subscriptionInput = ""
                viewModel.clearSubscription()
                showSubscriptionDialog = false
            },
            onDismiss = { showSubscriptionDialog = false },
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
private fun NeuHeaderSquareButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = VeyraTheme.colors
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .neuRaised(
                cornerRadius = 15.dp,
                elevation = 5.5.dp,
                lightShadowAlpha = if (enabled) 1f else 0.5f,
                darkShadowAlpha = if (enabled) 1f else 0.45f,
            )
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled || loading) 1f else 0.55f),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = AccentIdle,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ManualServerCard(
    server: Server,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onCopyLink: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val effectiveCode = CountryResolver.effectiveCode(server.countryCode, server.name)
    val surfaceMod = if (selected) {
        Modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 18.dp, depth = 3.5.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 18.dp, elevation = 5.dp)
    }
    Row(
        modifier = surfaceMod
            .clip(RoundedCornerShape(18.dp))
            .selectable(
                selected = selected,
                enabled = server.unsupportedReason == null,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CountryFlag(
            countryCode = effectiveCode,
            width = 34.dp,
            height = 23.dp,
            cornerRadius = 5.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = CountryResolver.stripLeadingFlagEmoji(server.name),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) {
                    if (VeyraTheme.isDark) AccentIdle else AccentIdleDeep
                } else {
                    colors.textPrimary
                },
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
        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.mf_title_edit),
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
        IconButton(onClick = onCopyLink, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.servers_copy_link),
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
        IconButton(onClick = onRename, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.DriveFileRenameOutline,
                contentDescription = stringResource(R.string.servers_rename),
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.servers_delete),
                tint = colors.danger,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddConfigSheet(
    onDismiss: () -> Unit,
    onSubscription: () -> Unit,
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
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.servers_add_sheet_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = VeyraTheme.colors.textPrimary,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            SettingsGroup {
                SettingsRow(
                    title = stringResource(R.string.servers_manage_subscription),
                    icon = Icons.Rounded.Link,
                    onClick = onSubscription,
                )
                SettingsDivider()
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
private fun SubscriptionDialog(
    value: String,
    onValueChange: (String) -> Unit,
    isImporting: Boolean,
    hasServers: Boolean,
    error: String?,
    onImport: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VeyraTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceRaised,
        title = { Text(stringResource(R.string.servers_subscription_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.servers_subscription_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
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
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.danger,
                    )
                }
                Text(
                    text = stringResource(R.string.servers_subscription_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onImport,
                enabled = value.isNotBlank() && !isImporting,
            ) {
                Text(
                    stringResource(
                        if (hasServers) R.string.servers_subscription_update else R.string.servers_subscription_import,
                    ),
                )
            }
        },
        dismissButton = {
            Row {
                if (hasServers || value.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text(stringResource(R.string.servers_subscription_clear), color = colors.danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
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
                    Checkbox(checked = tls, onCheckedChange = { tls = it })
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
                    .neuRaised(cornerRadius = 12.dp, elevation = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = AccentIdle,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.servers_subscription_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
    val selectedTint = if (VeyraTheme.isDark) AccentIdle else AccentIdleDeep
    val shape = RoundedCornerShape(18.dp)
    val surfaceMod = if (selected) {
        Modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 18.dp, depth = 3.5.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 18.dp, elevation = 5.dp)
    }
    Row(
        modifier = surfaceMod
            .clip(shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        listOf(AccentIdle, AccentIdleDeep),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.servers_auto_title),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) selectedTint else colors.textPrimary,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = stringResource(R.string.servers_auto_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.CheckCircleOutline,
                contentDescription = stringResource(R.string.servers_selected),
                tint = selectedTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ServerCard(
    server: Server,
    selected: Boolean,
    isTesting: Boolean,
    onClick: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val selectedTint = if (VeyraTheme.isDark) AccentIdle else AccentIdleDeep
    val effectiveCode = CountryResolver.effectiveCode(server.countryCode, server.name)
    val displayName = CountryResolver.stripLeadingFlagEmoji(server.name)
    val rowDescription = stringResource(
        if (selected) R.string.cd_server_selected else R.string.cd_server_row,
        displayName,
    )
    val shape = RoundedCornerShape(18.dp)
    val surfaceMod = if (selected) {
        Modifier
            .fillMaxWidth()
            .neuInset(cornerRadius = 18.dp, depth = 3.5.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 18.dp, elevation = 5.dp)
    }
    Row(
        modifier = surfaceMod
            .clip(shape)
            .selectable(
                selected = selected,
                enabled = server.unsupportedReason == null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = rowDescription }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CountryFlag(
            countryCode = effectiveCode,
            width = 34.dp,
            height = 23.dp,
            cornerRadius = 5.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = when {
                    server.unsupportedReason != null -> colors.danger
                    selected -> selectedTint
                    else -> colors.textPrimary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (server.unsupportedReason != null) {
                Text(
                    text = stringResource(R.string.servers_unsupported),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.danger,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isTesting && ServerAutoPingPolicy.isTestable(server)) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 1.8.dp,
                    color = AccentIdle,
                )
            } else if (server.latencyMs != null || !server.isHealthy) {
                LatencyChip(latencyMs = server.latencyMs)
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircleOutline,
                    contentDescription = stringResource(R.string.servers_selected),
                    tint = selectedTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
