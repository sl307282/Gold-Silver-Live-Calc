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
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.LocalAppStrings
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType

@Composable
fun GoldCalculatorScreen(
    viewModel: GoldSilverViewModel,
    initialPurity: String = MetalCalculator.DEFAULT_GOLD_PURITY,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val purityOptions = remember {
        listOf(
            PurityChipOption("24K", "24K"),
            PurityChipOption("22K", "22K"),
            PurityChipOption("18K", "18K"),
            PurityChipOption("14K", "14K")
        )
    }
    val borderColors = remember { listOf(GoldPrimary, Color(0xFFFFDF80), GoldPrimary) }
    val bgColors = remember { listOf(Color(0xFFFFFDF5), Color(0xFFFBF1D5)) }

    MetalCalculatorScreenContent(
        viewModel = viewModel,
        metal = MetalType.GOLD,
        title = strings.goldCalculator,
        accentColor = GoldPrimary,
        puritySectionTitle = stringResource(R.string.purity_karat),
        purityOptions = purityOptions,
        purityChipMinHeight = 40.dp,
        purityFontSize = 13.sp,
        purityLineHeight = 18.sp,
        purityMaxLines = 1,
        gstInfoMessage = stringResource(R.string.gst_info_message),
        totalBorderGradientColors = borderColors,
        totalBackgroundGradientColors = bgColors,
        totalBadgeTextColor = Color(0xFF7C5200),
        totalValueColor = Color(0xFF1E1A11),
        totalSubtitleColor = Color(0xFF7A6B53),
        onBack = onBack,
        modifier = modifier
    )
}
