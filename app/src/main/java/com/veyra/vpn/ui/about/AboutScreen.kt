package com.veyra.vpn.ui.about

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.vpn.BuildConfig
import com.veyra.vpn.R
import com.veyra.vpn.data.vpn.XrayEngine
import com.veyra.vpn.ui.components.InfoBanner
import com.veyra.vpn.ui.components.SettingsDivider
import com.veyra.vpn.ui.components.SettingsGroup
import com.veyra.vpn.ui.components.SettingsRow
import com.veyra.vpn.ui.components.SettingsSectionLabel
import com.veyra.vpn.ui.components.VeyraCard
import com.veyra.vpn.ui.components.VeyraLogo
import com.veyra.vpn.ui.components.VeyraTopBar
import com.veyra.vpn.ui.theme.Dimens
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = VeyraTheme.colors
    // Live version string from the bundled core ("Lib v40, Xray-core vX.Y.Z"); no hard-coding.
    val engineVersion = remember { XrayEngine.version() }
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
                title = stringResource(R.string.about_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.cd_back),
            )
            Column(
                modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(10.dp))
                VeyraLogo(size = 74.dp)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.about_eyebrow),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.about_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(26.dp))
                VeyraCard {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(colors.success.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.about_privacy_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.about_privacy_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                SettingsSectionLabel(
                    text = stringResource(R.string.about_licenses_title),
                    modifier = Modifier.fillMaxWidth(),
                )
                SettingsGroup {
                    LicenseRow(
                        title = stringResource(R.string.about_license_xray),
                        body = stringResource(R.string.about_license_xray_body),
                    )
                    SettingsDivider()
                    LicenseRow(
                        title = stringResource(R.string.about_license_compose),
                        body = stringResource(R.string.about_license_compose_body),
                    )
                    SettingsDivider()
                    LicenseRow(
                        title = stringResource(R.string.about_license_kotlin),
                        body = stringResource(R.string.about_license_kotlin_body),
                    )
                    SettingsDivider()
                    LicenseRow(
                        title = stringResource(R.string.about_license_koin),
                        body = stringResource(R.string.about_license_koin_body),
                    )
                    SettingsDivider()
                    LicenseRow(
                        title = stringResource(R.string.about_license_inter),
                        body = stringResource(R.string.about_license_inter_body),
                    )
                    SettingsDivider()
                    LicenseRow(
                        title = stringResource(R.string.about_license_vazirmatn),
                        body = stringResource(R.string.about_license_vazirmatn_body),
                    )
                }
                Spacer(Modifier.height(18.dp))
                SettingsSectionLabel(
                    text = stringResource(R.string.about_singbox_title),
                    modifier = Modifier.fillMaxWidth(),
                )
                InfoBanner(
                    text = stringResource(R.string.about_singbox_body),
                    tone = colors.warning,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        R.string.about_engine_version,
                        engineVersion ?: stringResource(R.string.value_none),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(30.dp))
                Text(
                    text = stringResource(R.string.about_copyright),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun LicenseRow(title: String, body: String) {
    SettingsRow(
        title = title,
        subtitle = body,
    )
}
