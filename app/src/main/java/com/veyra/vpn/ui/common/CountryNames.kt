package com.veyra.vpn.ui.common

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.os.ConfigurationCompat
import com.veyra.vpn.R
import com.veyra.vpn.domain.model.CountryResolver
import java.util.Locale

@StringRes
fun countryNameRes(countryCode: String): Int = when (countryCode.uppercase(Locale.US)) {
    "NL" -> R.string.country_nl
    "DE" -> R.string.country_de
    "GB" -> R.string.country_gb
    "FR" -> R.string.country_fr
    "SE" -> R.string.country_se
    "US" -> R.string.country_us
    "AE" -> R.string.country_ae
    "TR" -> R.string.country_tr
    "SG" -> R.string.country_sg
    "JP" -> R.string.country_jp
    "AU" -> R.string.country_au
    "CA" -> R.string.country_ca
    else -> R.string.country_unknown
}

fun isPersianConfiguration(configuration: Configuration): Boolean =
    ConfigurationCompat.getLocales(configuration)[0]?.language == "fa"

@Composable
fun isPersianLocale(): Boolean = isPersianConfiguration(LocalConfiguration.current)

fun countryDisplayName(context: Context, countryCode: String?): String =
    CountryResolver.displayName(countryCode, isPersianConfiguration(context.resources.configuration))
        ?: context.getString(R.string.country_unknown)

@Composable
fun localizedCountryName(countryCode: String?): String =
    CountryResolver.displayName(countryCode, isPersianLocale())
        ?: stringResource(R.string.country_unknown)
