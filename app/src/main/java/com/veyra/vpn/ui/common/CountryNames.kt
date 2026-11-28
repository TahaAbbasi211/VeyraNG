package com.veyra.vpn.ui.common

import androidx.annotation.StringRes
import com.veyra.vpn.R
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
