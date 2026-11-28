package com.veyra.vpn.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.veyra.vpn.R
import com.veyra.vpn.ui.theme.VeyraTheme

@Composable
fun VeyraLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showWordmark: Boolean = false,
) {
    val background = MaterialTheme.colorScheme.onPrimary
    val accent = MaterialTheme.colorScheme.secondary
    val mark = Modifier
        .size(size)
        .clip(RoundedCornerShape(size * 0.3f))
        .background(background)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Canvas(modifier = mark) {
            val width = this.size.width
            val height = this.size.height
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF161B2A), Color(0xFF090C14)),
                    start = Offset.Zero,
                    end = Offset(width, height),
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(width * 0.3f),
            )
            val path = Path().apply {
                moveTo(width * 0.27f, height * 0.30f)
                lineTo(width * 0.41f, height * 0.30f)
                lineTo(width * 0.50f, height * 0.59f)
                lineTo(width * 0.59f, height * 0.30f)
                lineTo(width * 0.73f, height * 0.30f)
                lineTo(width * 0.57f, height * 0.72f)
                lineTo(width * 0.43f, height * 0.72f)
                close()
            }
            drawPath(path = path, color = Color(0xFFF6F7FC))
            drawCircle(
                color = accent,
                radius = width * 0.055f,
                center = Offset(width * 0.73f, height * 0.25f),
            )
        }
        if (showWordmark) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = VeyraTheme.colors.textPrimary,
                )
                Spacer(Modifier.size(1.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = VeyraTheme.colors.textMuted,
                )
            }
        }
    }
}
