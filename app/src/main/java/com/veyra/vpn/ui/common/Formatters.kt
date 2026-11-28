package com.veyra.vpn.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.veyra.vpn.R
import com.veyra.vpn.ui.theme.LocalPersianDigits
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class DataSize(val value: String, @param:StringRes val unitRes: Int)

fun formatNumber(value: Long, persianDigits: Boolean): String {
    val grouped = String.format(Locale.US, "%,d", value)
    return localizeDigits(grouped, persianDigits)
}

fun formatData(bytes: Long, persianDigits: Boolean): DataSize {
    val safeBytes = bytes.coerceAtLeast(0L)
    val kib = 1024.0
    val mib = kib * 1024.0
    val gib = mib * 1024.0
    val tib = gib * 1024.0
    return when {
        safeBytes < 1024L -> DataSize(
            value = formatNumber(safeBytes, persianDigits),
            unitRes = R.string.unit_bytes,
        )
        safeBytes < mib -> DataSize(
            value = oneDecimal(safeBytes / kib, persianDigits),
            unitRes = R.string.unit_kb,
        )
        safeBytes < gib -> DataSize(
            value = oneDecimal(safeBytes / mib, persianDigits),
            unitRes = R.string.unit_mb,
        )
        safeBytes < tib -> DataSize(
            value = oneDecimal(safeBytes / gib, persianDigits),
            unitRes = R.string.unit_gb,
        )
        else -> DataSize(
            value = oneDecimal(safeBytes / tib, persianDigits),
            unitRes = R.string.unit_tb,
        )
    }
}

fun formatSpeed(bytesPerSecond: Long, persianDigits: Boolean): DataSize {
    val size = formatData(bytesPerSecond, persianDigits)
    return size.copy(value = size.value)
}

fun formatPercent(fraction: Float, persianDigits: Boolean): String {
    val percent = (fraction.coerceIn(0f, 1f) * 100).roundToInt()
    return localizeDigits(percent.toString(), persianDigits)
}

fun localizeDigits(input: String, persianDigits: Boolean): String {
    if (!persianDigits) return input
    val builder = StringBuilder(input.length)
    input.forEach { character ->
        builder.append(
            when (character) {
                '0' -> '۰'
                '1' -> '۱'
                '2' -> '۲'
                '3' -> '۳'
                '4' -> '۴'
                '5' -> '۵'
                '6' -> '۶'
                '7' -> '۷'
                '8' -> '۸'
                '9' -> '۹'
                '.' -> '٫'
                else -> character
            },
        )
    }
    return builder.toString()
}

@Composable
fun formatDate(millis: Long): String {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val persianDigits = LocalPersianDigits.current
    val formatter = remember(locale) { DateFormat.getDateInstance(DateFormat.MEDIUM, locale) }
    return localizeDigits(formatter.format(Date(millis)), persianDigits)
}

@Composable
fun formatTime(millis: Long): String {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val persianDigits = LocalPersianDigits.current
    val formatter = remember(locale) { DateFormat.getTimeInstance(DateFormat.SHORT, locale) }
    return localizeDigits(formatter.format(Date(millis)), persianDigits)
}

@Composable
fun dataSizeText(bytes: Long): String {
    val persianDigits = LocalPersianDigits.current
    val context = LocalContext.current
    val size = formatData(bytes, persianDigits)
    return "${size.value} ${context.getString(size.unitRes)}"
}

@Composable
fun speedText(bytesPerSecond: Long): String {
    val persianDigits = LocalPersianDigits.current
    val context = LocalContext.current
    val size = formatData(bytesPerSecond, persianDigits)
    val perSecond = context.getString(R.string.unit_per_second, context.getString(size.unitRes))
    return "${size.value} $perSecond"
}

private fun oneDecimal(value: Double, persianDigits: Boolean): String {
    val rounded = (value * 10).roundToInt() / 10.0
    val text = if (rounded >= 100.0 || rounded % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", rounded)
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
    return localizeDigits(text, persianDigits)
}
