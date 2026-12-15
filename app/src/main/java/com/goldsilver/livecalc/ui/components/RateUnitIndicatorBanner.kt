package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit

@Composable
fun RateUnitIndicatorBanner(
    goldUnit: ShareHearGoldUnit,
    silverUnit: ShareHearSilverUnit,
    modifier: Modifier = Modifier
) {
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val bgColor = if (isSystemDarkThemeGlobal) Color(0xFF141418) else DarkSurfaceElevated
    val textColor = if (isSystemDarkThemeGlobal) Color(0xFFB8B7BF) else TextSecondary
    val bannerShape = remember { RoundedCornerShape(10.dp) }
    val bannerBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.16f)) }

    val goldUnitText = shareHearGoldShortLabel(goldUnit)
    val silverUnitText = shareHearSilverLabel(silverUnit)
    val prefixText = stringResource(
        R.string.rate_units_info_prefix_fmt,
        goldUnitText,
        silverUnitText
    )
    val settingsLabel = stringResource(R.string.rate_units_info_settings)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .border(
                border = bannerBorder,
                shape = bannerShape
            )
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = goldAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = textColor)) {
                    append(prefixText)
                }
                withStyle(SpanStyle(color = goldAccent, fontWeight = FontWeight.Medium)) {
                    append(settingsLabel)
                }
            },
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
    }
}
