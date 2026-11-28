package com.veyra.vpn.ui.manual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.ProxyProtocol
import com.veyra.vpn.domain.model.Server
import com.veyra.vpn.ui.components.PrimaryButton
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

private val FORM_PROTOCOLS = listOf(
    ProxyProtocol.VLESS,
    ProxyProtocol.VMESS,
    ProxyProtocol.TROJAN,
    ProxyProtocol.SHADOWSOCKS,
    ProxyProtocol.SOCKS,
    ProxyProtocol.HTTP,
    ProxyProtocol.HYSTERIA2,
    ProxyProtocol.WIREGUARD,
)

private val NETWORK_OPTIONS = listOf("tcp", "ws", "grpc", "h2", "httpupgrade", "xhttp", "kcp")
private val SECURITY_OPTIONS = listOf("none", "tls", "reality")
private val SS_METHODS = listOf(
    "aes-256-gcm", "aes-128-gcm", "chacha20-poly1305", "2022-blake3-aes-256-gcm", "none",
)

@Composable
fun ManualServerScreen(
    editServerId: String?,
    onBack: () -> Unit,
    viewModel: ManualServerViewModel = koinViewModel(),
) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    var state by rememberSaveable { mutableStateOf(ManualFormState()) }
    var initialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(editServerId, servers) {
        if (!initialized) {
            val editServer: Server? = servers.firstOrNull { it.id == editServerId }
            val prefill = editServer?.let { ManualFormState.fromServer(it.rawLink, it.name) }
            if (prefill != null) {
                state = prefill
                initialized = true
            } else if (editServerId == null) {
                initialized = true
            }
        }
    }

    val errors = state.invalidFields()
    val clipboard = LocalClipboardManager.current
    val isEdit = editServerId != null

    Column(modifier = Modifier.fillMaxSize()) {
        VeyraTopBar(
            title = stringResource(if (isEdit) R.string.mf_title_edit else R.string.mf_title_add),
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SettingsSectionLabel(text = stringResource(R.string.mf_protocol))
                FORM_PROTOCOLS.chunked(4).forEach { rowProtocols ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowProtocols.forEach { protocol ->
                            FilterChip(
                                selected = state.protocol == protocol,
                                onClick = { state = state.copy(protocol = protocol) },
                                label = { Text(protocol.name) },
                            )
                        }
                    }
                }
            }
            item {
                VeyraCard {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        FormText(
                            labelRes = R.string.mf_name,
                            value = state.name,
                            field = null,
                            errors = errors,
                        ) { state = state.copy(name = it) }
                        FormText(
                            labelRes = R.string.mf_address,
                            value = state.address,
                            field = ManualField.ADDRESS,
                            errors = errors,
                        ) { state = state.copy(address = it) }
                        FormText(
                            labelRes = R.string.mf_port,
                            value = state.port,
                            field = ManualField.PORT,
                            errors = errors,
                            digits = true,
                        ) { state = state.copy(port = it.filter { c -> c.isDigit() }.take(5)) }
                    }
                }
            }

            when (state.protocol) {
                ProxyProtocol.VLESS -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_uuid,
                                value = state.uuid,
                                field = ManualField.UUID,
                                errors = errors,
                            ) { state = state.copy(uuid = it) }
                            FormText(
                                labelRes = R.string.mf_flow,
                                value = state.flow,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(flow = it) }
                            TransportSection(state) { state = it }
                            TlsSection(state) { state = it }
                        }
                    }
                }
                ProxyProtocol.VMESS -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_uuid,
                                value = state.uuid,
                                field = ManualField.UUID,
                                errors = errors,
                            ) { state = state.copy(uuid = it) }
                            FormText(
                                labelRes = R.string.mf_alter_id,
                                value = state.alterId,
                                field = null,
                                errors = errors,
                                digits = true,
                            ) { state = state.copy(alterId = it.filter { c -> c.isDigit() }.take(4)) }
                            ChipRow(
                                label = stringResource(R.string.mf_vmess_security),
                                options = listOf("auto", "aes-128-gcm", "chacha20-poly1305", "none"),
                                selected = state.vmessSecurity,
                            ) { state = state.copy(vmessSecurity = it) }
                            TransportSection(state) { state = it }
                            TlsSection(state) { state = it }
                        }
                    }
                }
                ProxyProtocol.TROJAN -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_password,
                                value = state.password,
                                field = ManualField.PASSWORD,
                                errors = errors,
                            ) { state = state.copy(password = it) }
                            TransportSection(state) { state = it }
                            TlsSection(state) { state = it }
                        }
                    }
                }
                ProxyProtocol.SHADOWSOCKS -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            ChipRow(
                                label = stringResource(R.string.mf_ss_method),
                                options = SS_METHODS,
                                selected = state.ssMethod,
                            ) { state = state.copy(ssMethod = it) }
                            FormText(
                                labelRes = R.string.mf_password,
                                value = state.password,
                                field = ManualField.PASSWORD,
                                errors = errors,
                            ) { state = state.copy(password = it) }
                        }
                    }
                }
                ProxyProtocol.SOCKS, ProxyProtocol.HTTP -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_username,
                                value = state.username,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(username = it) }
                            FormText(
                                labelRes = R.string.mf_user_password,
                                value = state.userPassword,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(userPassword = it) }
                            if (state.protocol == ProxyProtocol.HTTP) {
                                ToggleRow(stringResource(R.string.servers_http_tls), state.tls) {
                                    state = state.copy(tls = it)
                                }
                            }
                        }
                    }
                }
                ProxyProtocol.HYSTERIA2 -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_password,
                                value = state.password,
                                field = ManualField.PASSWORD,
                                errors = errors,
                            ) { state = state.copy(password = it) }
                            FormText(
                                labelRes = R.string.mf_sni,
                                value = state.sni,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(sni = it) }
                            ToggleRow(stringResource(R.string.mf_insecure), state.insecure) {
                                state = state.copy(insecure = it)
                            }
                            FormText(
                                labelRes = R.string.mf_obfs,
                                value = state.obfs,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(obfs = it) }
                            FormText(
                                labelRes = R.string.mf_obfs_password,
                                value = state.obfsPassword,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(obfsPassword = it) }
                        }
                    }
                }
                ProxyProtocol.WIREGUARD -> item {
                    VeyraCard {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            FormText(
                                labelRes = R.string.mf_private_key,
                                value = state.privateKey,
                                field = ManualField.WG_PRIVATE_KEY,
                                errors = errors,
                            ) { state = state.copy(privateKey = it) }
                            FormText(
                                labelRes = R.string.mf_peer_public_key,
                                value = state.peerPublicKey,
                                field = ManualField.WG_PEER_PUBLIC_KEY,
                                errors = errors,
                            ) { state = state.copy(peerPublicKey = it) }
                            FormText(
                                labelRes = R.string.mf_local_address,
                                value = state.localAddress,
                                field = ManualField.WG_LOCAL_ADDRESS,
                                errors = errors,
                            ) { state = state.copy(localAddress = it) }
                            FormText(
                                labelRes = R.string.mf_preshared_key,
                                value = state.presharedKey,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(presharedKey = it) }
                            FormText(
                                labelRes = R.string.mf_reserved,
                                value = state.reserved,
                                field = null,
                                errors = errors,
                            ) { state = state.copy(reserved = it) }
                            FormText(
                                labelRes = R.string.mf_mtu,
                                value = state.mtu,
                                field = null,
                                errors = errors,
                                digits = true,
                            ) { state = state.copy(mtu = it.filter { c -> c.isDigit() }.take(4)) }
                        }
                    }
                }
                else -> Unit
            }

            item {
                TextButton(onClick = {
                    val text = clipboard.getText()?.toString()
                    if (!text.isNullOrBlank()) {
                        val prefill = ManualFormState.fromServer(text, "")
                        if (prefill != null) state = prefill
                    }
                }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.height(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.mf_fill_clipboard),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            item {
                PrimaryButton(
                    text = stringResource(if (isEdit) R.string.mf_save_edit else R.string.mf_save_add),
                    onClick = {
                        viewModel.save(state, editServerId) { result ->
                            if (result != null) onBack()
                        }
                    },
                    enabled = state.isValid(),
                )
            }
        }
    }
}

@Composable
private fun TransportSection(state: ManualFormState, onChange: (ManualFormState) -> Unit) {
    Column {
        ChipRow(
            label = stringResource(R.string.mf_network),
            options = NETWORK_OPTIONS,
            selected = state.network,
        ) { onChange(state.copy(network = it)) }
        val needsPath = state.network in listOf("ws", "h2", "httpupgrade", "xhttp")
        if (needsPath) {
            FormText(
                labelRes = R.string.mf_path,
                value = state.path,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(path = it)) }
            FormText(
                labelRes = R.string.mf_host_header,
                value = state.hostHeader,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(hostHeader = it)) }
        }
        if (state.network == "grpc") {
            FormText(
                labelRes = R.string.mf_service_name,
                value = state.serviceName,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(serviceName = it)) }
        }
    }
}

@Composable
private fun TlsSection(state: ManualFormState, onChange: (ManualFormState) -> Unit) {
    Column {
        ChipRow(
            label = stringResource(R.string.mf_security),
            options = SECURITY_OPTIONS,
            selected = state.security,
        ) { onChange(state.copy(security = it)) }
        if (state.security != "none") {
            FormText(
                labelRes = R.string.mf_sni,
                value = state.sni,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(sni = it)) }
            FormText(
                labelRes = R.string.mf_alpn,
                value = state.alpn,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(alpn = it)) }
            FormText(
                labelRes = R.string.mf_fingerprint,
                value = state.fingerprint,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(fingerprint = it)) }
        }
        if (state.security == "reality") {
            FormText(
                labelRes = R.string.mf_public_key,
                value = state.publicKey,
                field = ManualField.REALITY_PUBLIC_KEY,
                errors = state.invalidFields(),
            ) { onChange(state.copy(publicKey = it)) }
            FormText(
                labelRes = R.string.mf_short_id,
                value = state.shortId,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(shortId = it)) }
            FormText(
                labelRes = R.string.mf_spider_x,
                value = state.spiderX,
                field = null,
                errors = emptySet(),
            ) { onChange(state.copy(spiderX = it)) }
        }
    }
}

@Composable
private fun ChipRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = VeyraTheme.colors.textMuted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        options.chunked(4).forEach { rowOptions ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { option ->
                    FilterChip(
                        selected = option.equals(selected, true),
                        onClick = { onSelect(option) },
                        label = { Text(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FormText(
    labelRes: Int,
    value: String,
    field: ManualField?,
    errors: Set<ManualField>,
    digits: Boolean = false,
    onValueChange: (String) -> Unit,
) {
    val invalid = field != null && field in errors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        isError = invalid,
        supportingText = if (invalid) {
            { Text(stringResource(field.errorMessageRes())) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (digits) KeyboardType.Number else KeyboardType.Text,
        ),
        shape = MaterialTheme.shapes.medium,
    )
}

private fun ManualField.errorMessageRes(): Int = when (this) {
    ManualField.ADDRESS -> R.string.mf_err_address
    ManualField.PORT -> R.string.mf_err_port
    ManualField.UUID -> R.string.mf_err_uuid
    ManualField.PASSWORD -> R.string.mf_err_password
    ManualField.REALITY_PUBLIC_KEY -> R.string.mf_err_reality_pk
    ManualField.WG_PRIVATE_KEY -> R.string.mf_err_wg_private
    ManualField.WG_PEER_PUBLIC_KEY -> R.string.mf_err_wg_peer
    ManualField.WG_LOCAL_ADDRESS -> R.string.mf_err_wg_address
}
