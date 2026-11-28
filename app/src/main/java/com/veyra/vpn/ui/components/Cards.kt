package com.veyra.vpn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.veyra.vpn.R
import com.veyra.vpn.ui.common.formatNumber
import com.veyra.vpn.ui.theme.LocalPersianDigits
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun CountryBadge(
    countryCode: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                    ),
                ),
                shape = RoundedCornerShape(14.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = countryCode.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            ),
            color = VeyraTheme.colors.textPrimary,
        )
    }
}

@Composable
fun LatencyChip(
    latencyMs: Int?,
    modifier: Modifier = Modifier,
) {
    val persianDigits = LocalPersianDigits.current
    val color = latencyColor(latencyMs)
    val text = if (latencyMs == null) {
        stringResource(R.string.servers_latency_timeout)
    } else {
        stringResource(R.string.servers_latency_value, formatNumber(latencyMs.toLong(), persianDigits))
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.11f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(color, CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun latencyColor(latencyMs: Int?): Color = when {
    latencyMs == null -> VeyraTheme.colors.danger
    latencyMs <= 90 -> VeyraTheme.colors.success
    latencyMs <= 170 -> VeyraTheme.colors.warning
    else -> VeyraTheme.colors.danger
}
