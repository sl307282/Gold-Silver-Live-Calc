package com.goldsilver.livecalc.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.PurityChipOption
import com.goldsilver.livecalc.ui.theme.SilverPrimary
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.LocalAppStrings
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType

@Composable
fun SilverCalculatorScreen(
    viewModel: GoldSilverViewModel,
    initialPurity: String = MetalCalculator.DEFAULT_SILVER_PURITY,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val fineLabel = stringResource(R.string.purity_fine)
    val sterlingLabel = stringResource(R.string.purity_sterling)
    val coinLabel = stringResource(R.string.purity_coin)
    val purityOptions = remember(fineLabel, sterlingLabel, coinLabel) {
        listOf(
            PurityChipOption("999", fineLabel, "999"),
            PurityChipOption("925", sterlingLabel, "925"),
            PurityChipOption("900", coinLabel, "900")
        )
    }
    val borderColors = remember { listOf(SilverPrimary, Color(0xFFE2E8F0), SilverPrimary) }
    val bgColors = remember { listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)) }

    MetalCalculatorScreenContent(
        viewModel = viewModel,
        metal = MetalType.SILVER,
        title = strings.silverCalculator,
        accentColor = SilverPrimary,
        puritySectionTitle = stringResource(R.string.purity_silver),
        purityOptions = purityOptions,
        purityChipMinHeight = 44.dp,
        purityFontSize = 11.sp,
        purityLineHeight = 15.sp,
        purityMaxLines = 2,
        gstInfoMessage = stringResource(R.string.gst_info_message_silver),
        totalBorderGradientColors = borderColors,
        totalBackgroundGradientColors = bgColors,
        totalBadgeTextColor = Color(0xFF334155),
        totalValueColor = Color(0xFF0F172A),
        totalSubtitleColor = Color(0xFF64748B),
        onBack = onBack,
        modifier = modifier
    )
}
