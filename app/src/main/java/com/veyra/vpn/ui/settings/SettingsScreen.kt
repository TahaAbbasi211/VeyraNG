package com.veyra.vpn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.veyra.vpn.BuildConfig
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.AppPreferences
import com.veyra.vpn.domain.model.DnsMode
import com.veyra.vpn.domain.model.ProxyScope
import com.veyra.vpn.domain.model.ThemeMode
import com.veyra.vpn.ui.common.AppLanguage
import com.veyra.vpn.ui.common.LanguageManager
import com.veyra.vpn.ui.common.formatNumber
import com.veyra.vpn.ui.common.localizeDigits
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.ScreenHeader
import com.veyra.vpn.ui.components.SettingsChoiceRow
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.SettingsSwitchRow
import com.veyra.vpn.ui.components.SettingsValue
import com.veyra.vpn.ui.components.StatusPill
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme
import org.koin.compose.viewmodel.koinViewModel

private enum class SettingsSheet { THEME, LANGUAGE, DNS }

private data class SheetOption(
    val title: String,
    val subtitle: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenAccount: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSplitTunnel: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val serverCount by viewModel.serverCount.collectAsStateWithLifecycle()
    val hasSubscription by viewModel.hasSubscription.collectAsStateWithLifecycle()
    val colors = VeyraTheme.colors
    val persianDigits = LocalPersianDigits.current
    val language = remember { LanguageManager.current() }
    var activeSheet by remember { mutableStateOf<SettingsSheet?>(null) }

    val themeLabel = stringResource(
        when (preferences.theme) {
            ThemeMode.SYSTEM -> R.string.settings_theme_system
            ThemeMode.LIGHT -> R.string.settings_theme_light
            ThemeMode.DARK -> R.string.settings_theme_dark
        },
    )
    val languageLabel = stringResource(
        when (language) {
            AppLanguage.SYSTEM -> R.string.settings_language_system
            AppLanguage.ENGLISH -> R.string.settings_language_english
            AppLanguage.PERSIAN -> R.string.settings_language_persian
        },
    )
    val dnsLabel = stringResource(
        when (preferences.dnsMode) {
            DnsMode.AUTOMATIC -> R.string.settings_dns_auto
            DnsMode.CLOUDFLARE -> R.string.settings_dns_cloudflare
            DnsMode.GOOGLE -> R.string.settings_dns_google
            DnsMode.ADGUARD -> R.string.settings_dns_adguard
        },
    )
    val splitSubtitle = if (preferences.proxyScope == ProxyScope.ALL) {
        stringResource(R.string.settings_split_tunnel_all)
    } else {
        localizeDigits(
            stringResource(R.string.settings_split_tunnel_sub, preferences.selectedAppIds.size),
            persianDigits,
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val contentWidth = maxWidth.coerceAtMost(600.dp)
        LazyColumn(
            modifier = Modifier
                .width(contentWidth)
                .fillMaxHeight(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = 8.dp,
                bottom = 30.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenHeader(title = stringResource(R.string.settings_title))
            }

            item {
                Spacer(Modifier.height(6.dp))
                SettingsSectionLabel(text = stringResource(R.string.settings_account_section))
            }
            item {
                VeyraCard(onClick = onOpenAccount) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                        ),
                                    ),
                                    RoundedCornerShape(15.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(23.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_account_plan),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_account_manage),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        StatusPill(
                            text = stringResource(R.string.settings_account_active),
                            color = colors.success,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionLabel(text = stringResource(R.string.settings_subscription_section))
            }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.settings_subscription_status),
                        subtitle = if (hasSubscription) {
                            stringResource(R.string.settings_subscription_active, serverCount)
                        } else {
                            stringResource(R.string.settings_subscription_none)
                        },
                        icon = if (hasSubscription) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        iconTint = if (hasSubscription) colors.success else colors.textMuted,
                        trailing = {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_subscription_refresh),
                        icon = Icons.Rounded.Refresh,
                        onClick = viewModel::refreshSubscription,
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
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_manual_links),
                        subtitle = stringResource(R.string.settings_manual_links_sub),
                        checked = preferences.manualLinksEnabled,
                        onCheckedChange = viewModel::setManualLinks,
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionLabel(text = stringResource(R.string.settings_network_section))
            }
            item {
                SettingsGroup {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_auto_connect),
                        subtitle = stringResource(R.string.settings_auto_connect_sub),
                        icon = Icons.Rounded.FlashOn,
                        checked = preferences.autoConnect,
                        onCheckedChange = viewModel::setAutoConnect,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_start_boot),
                        subtitle = stringResource(R.string.settings_start_boot_sub),
                        icon = Icons.Rounded.PowerSettingsNew,
                        checked = preferences.startOnBoot,
                        onCheckedChange = viewModel::setStartOnBoot,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_always_on),
                        subtitle = stringResource(R.string.settings_always_on_sub),
                        icon = Icons.Rounded.AllInclusive,
                        checked = preferences.alwaysOn,
                        onCheckedChange = viewModel::setAlwaysOn,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_bypass_lan),
                        subtitle = stringResource(R.string.settings_bypass_lan_sub),
                        icon = Icons.Rounded.Lan,
                        checked = preferences.bypassLan,
                        onCheckedChange = viewModel::setBypassLan,
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_ipv6),
                        subtitle = stringResource(R.string.settings_ipv6_sub),
                        icon = Icons.Rounded.Public,
                        checked = preferences.ipv6Enabled,
                        onCheckedChange = viewModel::setIpv6,
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_dns),
                        icon = Icons.Rounded.Dns,
                        onClick = { activeSheet = SettingsSheet.DNS },
                        trailing = { ValueTrailing(dnsLabel) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_split_tunnel),
                        subtitle = splitSubtitle,
                        icon = Icons.Rounded.Apps,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenSplitTunnel,
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionLabel(text = stringResource(R.string.settings_appearance_section))
            }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.settings_theme),
                        icon = Icons.Rounded.DarkMode,
                        onClick = { activeSheet = SettingsSheet.THEME },
                        trailing = { ValueTrailing(themeLabel) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        icon = Icons.Rounded.Translate,
                        onClick = { activeSheet = SettingsSheet.LANGUAGE },
                        trailing = { ValueTrailing(languageLabel) },
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_persian_digits),
                        subtitle = stringResource(R.string.settings_persian_digits_sub),
                        icon = Icons.Rounded.Tag,
                        checked = preferences.persianDigits,
                        onCheckedChange = viewModel::setPersianDigits,
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                SettingsSectionLabel(text = stringResource(R.string.settings_privacy_section))
            }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = stringResource(R.string.settings_logs),
                        subtitle = stringResource(R.string.settings_logs_sub),
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        onClick = onOpenLogs,
                    )
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings_about),
                        subtitle = stringResource(R.string.settings_about_sub),
                        icon = Icons.Rounded.Info,
                        onClick = onOpenAbout,
                    )
                }
            }

            item {
                InfoBanner(
                    text = stringResource(R.string.settings_device_bound),
                    icon = Icons.Rounded.Shield,
                    tone = colors.success,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = colors.textMuted.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }

    when (activeSheet) {
        SettingsSheet.THEME -> OptionSheet(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                SheetOption(
                    title = stringResource(R.string.settings_theme_system),
                    subtitle = stringResource(R.string.settings_theme_system_sub),
                    selected = preferences.theme == ThemeMode.SYSTEM,
                    onSelect = { viewModel.setTheme(ThemeMode.SYSTEM) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_theme_light),
                    subtitle = stringResource(R.string.settings_theme_light_sub),
                    selected = preferences.theme == ThemeMode.LIGHT,
                    onSelect = { viewModel.setTheme(ThemeMode.LIGHT) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_theme_dark),
                    subtitle = stringResource(R.string.settings_theme_dark_sub),
                    selected = preferences.theme == ThemeMode.DARK,
                    onSelect = { viewModel.setTheme(ThemeMode.DARK) },
                ),
            ),
            onDismiss = { activeSheet = null },
        )
        SettingsSheet.LANGUAGE -> OptionSheet(
            title = stringResource(R.string.settings_language),
            options = listOf(
                SheetOption(
                    title = stringResource(R.string.settings_language_system),
                    subtitle = stringResource(R.string.settings_language_system_sub),
                    selected = language == AppLanguage.SYSTEM,
                    onSelect = { LanguageManager.apply(AppLanguage.SYSTEM) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_language_english),
                    subtitle = stringResource(R.string.settings_language_english_sub),
                    selected = language == AppLanguage.ENGLISH,
                    onSelect = { LanguageManager.apply(AppLanguage.ENGLISH) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_language_persian),
                    subtitle = stringResource(R.string.settings_language_persian_sub),
                    selected = language == AppLanguage.PERSIAN,
                    onSelect = { LanguageManager.apply(AppLanguage.PERSIAN) },
                ),
            ),
            onDismiss = { activeSheet = null },
        )
        SettingsSheet.DNS -> OptionSheet(
            title = stringResource(R.string.settings_dns),
            options = listOf(
                SheetOption(
                    title = stringResource(R.string.settings_dns_auto),
                    subtitle = stringResource(R.string.settings_dns_auto_sub),
                    selected = preferences.dnsMode == DnsMode.AUTOMATIC,
                    onSelect = { viewModel.setDns(DnsMode.AUTOMATIC) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_dns_cloudflare),
                    subtitle = stringResource(R.string.settings_dns_cloudflare_sub),
                    selected = preferences.dnsMode == DnsMode.CLOUDFLARE,
                    onSelect = { viewModel.setDns(DnsMode.CLOUDFLARE) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_dns_google),
                    subtitle = stringResource(R.string.settings_dns_google_sub),
                    selected = preferences.dnsMode == DnsMode.GOOGLE,
                    onSelect = { viewModel.setDns(DnsMode.GOOGLE) },
                ),
                SheetOption(
                    title = stringResource(R.string.settings_dns_adguard),
                    subtitle = stringResource(R.string.settings_dns_adguard_sub),
                    selected = preferences.dnsMode == DnsMode.ADGUARD,
                    onSelect = { viewModel.setDns(DnsMode.ADGUARD) },
                ),
            ),
            onDismiss = { activeSheet = null },
        )
        null -> Unit
    }
}

@Composable
private fun ValueTrailing(value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SettingsValue(text = value)
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = VeyraTheme.colors.textMuted,
            modifier = Modifier.size(19.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionSheet(
    title: String,
    options: List<SheetOption>,
    onDismiss: () -> Unit,
) {
    val colors = VeyraTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 2.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(colors.cardBorder, CircleShape),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = 6.dp, bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.settings_close_sheet),
                        tint = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SettingsGroup {
                options.forEachIndexed { index, option ->
                    SettingsChoiceRow(
                        title = option.title,
                        subtitle = option.subtitle,
                        selected = option.selected,
                        onClick = {
                            option.onSelect()
                            onDismiss()
                        },
                    )
                    if (index != options.lastIndex) {
                        SettingsDivider()
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
