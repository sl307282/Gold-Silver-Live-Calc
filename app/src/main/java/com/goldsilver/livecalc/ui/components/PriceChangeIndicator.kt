package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.ui.theme.AccentGreen
import com.goldsilver.livecalc.ui.theme.AccentRed
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PriceChangeIndicator(
    changePercent: Double?,
    modifier: Modifier = Modifier
) {
    val formatters = LocalLocaleFormatters.current
    if (changePercent == null || !changePercent.isFinite()) {
        Text(
            text = "—",
            color = TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier
        )
        return
    }

    val absScaled = BigDecimal.valueOf(kotlin.math.abs(changePercent))
        .setScale(2, RoundingMode.HALF_UP)
    val isZero = absScaled.compareTo(BigDecimal.ZERO) == 0

    if (isZero) {
        Text(
            text = formatters.formatPercent(BigDecimal.ZERO, decimals = 2, signed = false, isolateRtl = true),
            color = TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = modifier
        )
    } else if (changePercent > 0.0) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "▲",
                color = AccentGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formatters.formatPercent(absScaled, decimals = 2, signed = true, isolateRtl = true),
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "▼",
                color = AccentRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formatters.formatPercent(absScaled, decimals = 2, signed = false, isolateRtl = true),
                color = AccentRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
