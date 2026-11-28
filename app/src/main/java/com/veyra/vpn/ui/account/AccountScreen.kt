package com.veyra.vpn.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.R
import com.veyra.vpn.ui.components.EmptyState
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Subscription details. Traffic/expiry come from the provider's Subscription-Userinfo
 * header; until one is synced this screen shows an honest empty state.
 */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onOpenServers: () -> Unit = {},
    viewModel: AccountViewModel = koinViewModel(),
) {
    val subscriptionUrl by viewModel.subscriptionUrl.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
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
                SettingsGroup(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = com.veyra.vpn.ui.theme.Dimens.ScreenPadding),
                ) {
                    SettingsRow(
                        title = stringResource(R.string.account_plan),
                        subtitle = stringResource(R.string.account_secure_note),
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.servers_title),
                        subtitle = servers.size.toString(),
                        onClick = onOpenServers,
                    )
                }
            }
        }
    }
}
