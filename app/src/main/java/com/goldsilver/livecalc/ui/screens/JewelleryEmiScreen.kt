package com.goldsilver.livecalc.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.AmountTextField
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.domain.emi.EmiCalculator
import com.goldsilver.livecalc.domain.emi.EmiDownPaymentMode
import com.goldsilver.livecalc.domain.emi.EmiMakingChargeMode
import com.goldsilver.livecalc.domain.emi.JewelleryEmiTab
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.SilverPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.JewelleryEmiUiState
import com.goldsilver.livecalc.ui.viewmodel.JewelleryEmiViewModel
import com.goldsilver.livecalc.util.CurrencyPresets
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.TaxConfig
import java.math.BigDecimal
import kotlin.math.roundToInt

private val EmiCardShape = RoundedCornerShape(16.dp)
private val EmiInnerShape = RoundedCornerShape(12.dp)
private val EmiFieldShape = RoundedCornerShape(11.dp)
private val EmiChipShape = RoundedCornerShape(10.dp)
private val EmiBadgeShape = RoundedCornerShape(8.dp)

@Composable
fun JewelleryEmiScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    emiViewModel: JewelleryEmiViewModel = viewModel()
) {
    val uiState by emiViewModel.uiState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isProcessingFeeExpanded by rememberSaveable { mutableStateOf(false) }

    val isDark = isSystemDarkThemeGlobal
    val screenBg = if (isDark) Color(0xFF131316) else DarkBackground
    val cardSurface = if (isDark) Color(0xFF1E2125) else DarkSurface
    val recessedSurface = if (isDark) Color(0xFF14161A) else DarkSurfaceElevated
    val goldAccent = if (isDark) Color(0xFFF5C84C) else GoldPrimary
    val silverAccent = if (isDark) Color(0xFFCBD5E1) else SilverPrimary
    val activeAccent = if (uiState.selectedMetal == MetalType.GOLD) goldAccent else silverAccent
    val selectedGoldBg = if (isDark) Color(0xFF332A14) else Color(0xFFFEF3C7)
    val selectedSilverBg = if (isDark) Color(0xFF232830) else Color(0xFFE2E8F0)
    val activeSelectedBg = if (uiState.selectedMetal == MetalType.GOLD) selectedGoldBg else selectedSilverBg
    val emeraldAccent = Color(0xFF10B981)
    val amberAccent = Color(0xFFF59E0B)
    val primaryText = if (isDark) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isDark) Color(0xFFD0CFD4) else TextSecondary
    val mutedText = if (isDark) Color(0xFF9E9DA4) else TextMuted
    val subtleBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val baseTextStyle = LocalTextStyle.current
    val tnumTextStyle = remember(baseTextStyle) { baseTextStyle.copy(fontFeatureSettings = "tnum") }
    val formatters = LocalLocaleFormatters.current

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / 110f).coerceIn(0f, 1f)
        }
    }

    val dismissKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            val hairlineColor = if (isDark) Color.White.copy(alpha = 0.08f) else subtleBorder
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val titleOrigin = remember(isRtl) { TransformOrigin(if (isRtl) 1f else 0f, 0.5f) }
            val backOrigin = remember { TransformOrigin(0.5f, 0.5f) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(start = 6.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.08f * f
                                scaleX = scale
                                scaleY = scale
                                translationY = (3.dp - 5.dp * f).toPx()
                                transformOrigin = backOrigin
                            }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.title_jewellery_emi),
                        color = primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.16f * f
                                scaleX = scale
                                scaleY = scale
                                translationY = (3.dp - 5.dp * f).toPx()
                                transformOrigin = titleOrigin
                            }
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer { alpha = collapseFraction }
                        .background(hairlineColor)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Segmented Control ("EMI for an item" | "Budget Fit")
            item(key = "emi_tab_switcher") {
                val leftLabel = stringResource(R.string.emi_tab_item)
                val rightLabel = stringResource(R.string.emi_tab_budget_fit)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .clip(EmiInnerShape)
                        .background(recessedSurface)
                        .border(BorderStroke(1.dp, subtleBorder), EmiInnerShape)
                        .padding(3.dp)
                ) {
                    val itemSelected = uiState.activeTab == JewelleryEmiTab.EMI_FOR_ITEM
                    EmiTabSegment(
                        label = leftLabel,
                        isSelected = itemSelected,
                        selectedBg = goldAccent,
                        unselectedText = secondaryText,
                        onClick = {
                            emiViewModel.selectTab(JewelleryEmiTab.EMI_FOR_ITEM)
                            dismissKeyboard()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("emi_tab_item")
                    )
                    EmiTabSegment(
                        label = rightLabel,
                        isSelected = !itemSelected,
                        selectedBg = goldAccent,
                        unselectedText = secondaryText,
                        onClick = {
                            emiViewModel.selectTab(JewelleryEmiTab.BUDGET_FIT)
                            dismissKeyboard()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("emi_tab_budget_fit")
                    )
                }
            }

            // 3. Active Tab Inputs & Result Cards
            item(key = "emi_tab_content") {
                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "jewelleryEmiTabContent"
                ) { tab ->
                    when (tab) {
                        JewelleryEmiTab.EMI_FOR_ITEM -> {
                            EmiForItemSection(
                                uiState = uiState,
                                isDark = isDark,
                                isProcessingFeeExpanded = isProcessingFeeExpanded,
                                onToggleProcessingFee = { isProcessingFeeExpanded = !isProcessingFeeExpanded },
                                cardSurface = cardSurface,
                                recessedSurface = recessedSurface,
                                goldAccent = goldAccent,
                                silverAccent = silverAccent,
                                activeAccent = activeAccent,
                                selectedGoldBg = selectedGoldBg,
                                selectedSilverBg = selectedSilverBg,
                                activeSelectedBg = activeSelectedBg,
                                emeraldAccent = emeraldAccent,
                                amberAccent = amberAccent,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                mutedText = mutedText,
                                subtleBorder = subtleBorder,
                                tnumTextStyle = tnumTextStyle,
                                onSelectMetalPurity = { m, p ->
                                    emiViewModel.selectMetalAndPurity(m, p)
                                    dismissKeyboard()
                                },
                                onWeightChanged = emiViewModel::onWeightInputChanged,
                                onSelectQuickWeight = { w ->
                                    emiViewModel.selectQuickWeight(w)
                                    dismissKeyboard()
                                },
                                onSelectMakingMode = { mode ->
                                    emiViewModel.selectMakingMode(mode)
                                    dismissKeyboard()
                                },
                                onMakingChanged = emiViewModel::onMakingInputChanged,
                                onSelectDownPaymentMode = { mode ->
                                    emiViewModel.selectDownPaymentMode(mode)
                                    dismissKeyboard()
                                },
                                onDownPaymentChanged = emiViewModel::onDownPaymentInputChanged,
                                onSelectTenure = { m ->
                                    emiViewModel.selectTenureMonths(m)
                                    dismissKeyboard()
                                },
                                onInterestInputChanged = emiViewModel::onInterestRateInputChanged,
                                onInterestSliderChanged = emiViewModel::onInterestRateSliderChanged,
                                onProcessingFeeChanged = emiViewModel::onProcessingFeeInputChanged,
                                onDoneKeyboard = dismissKeyboard
                            )
                        }
                        JewelleryEmiTab.BUDGET_FIT -> {
                            BudgetFitSection(
                                uiState = uiState,
                                isDark = isDark,
                                cardSurface = cardSurface,
                                recessedSurface = recessedSurface,
                                goldAccent = goldAccent,
                                silverAccent = silverAccent,
                                activeAccent = activeAccent,
                                selectedGoldBg = selectedGoldBg,
                                selectedSilverBg = selectedSilverBg,
                                activeSelectedBg = activeSelectedBg,
                                emeraldAccent = emeraldAccent,
                                primaryText = primaryText,
                                secondaryText = secondaryText,
                                mutedText = mutedText,
                                subtleBorder = subtleBorder,
                                tnumTextStyle = tnumTextStyle,
                                onMonthlyBudgetChanged = emiViewModel::onMonthlyBudgetInputChanged,
                                onSelectQuickBudget = { amt ->
                                    emiViewModel.selectQuickBudget(amt)
                                    dismissKeyboard()
                                },
                                onBudgetMonthsChanged = emiViewModel::onBudgetMonthsChanged,
                                onStartingAmountChanged = emiViewModel::onStartingAmountInputChanged,
                                onSelectMetalPurity = { m, p ->
                                    emiViewModel.selectMetalAndPurity(m, p)
                                    dismissKeyboard()
                                },
                                onBudgetMakingChanged = emiViewModel::onBudgetMakingInputChanged,
                                onDoneKeyboard = dismissKeyboard
                            )
                        }
                    }
                }
            }

            // 4. Share Button
            item(key = "emi_share_action") {
                val shareContentDesc = stringResource(R.string.emi_share_plan)
                Button(
                    onClick = {
                        shareEmiOrBudgetSummary(context, uiState, formatters)
                    },
                    enabled = !uiState.isRateLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF131316)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = shareContentDesc }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.emi_share_plan),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 4. Last Updated Live Rate Footer Note & Bank EMI Disclaimer
            item(key = "emi_footer_disclaimer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isRateLoading) amberAccent else emeraldAccent)
                        )
                        Text(
                            text = if (uiState.isRateLoading) {
                                stringResource(R.string.emi_loading_rates)
                            } else {
                                stringResource(
                                    R.string.emi_footer_rate_note,
                                    uiState.lastUpdatedFormatted.ifBlank { stringResource(R.string.emi_offline_label) }
                                )
                            },
                            color = mutedText,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = mutedText,
                            modifier = Modifier
                                .size(15.dp)
                                .padding(top = 1.dp)
                        )
                        Text(
                            text = stringResource(R.string.emi_footer_disclaimer),
                            color = mutedText,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmiTabSegment(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    unselectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) selectedBg else Color.Transparent,
        animationSpec = tween(180),
        label = "emiTabBg"
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .semantics {
                selected = isSelected
                contentDescription = label
            }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color(0xFF131316) else unselectedText,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmiForItemSection(
    uiState: JewelleryEmiUiState,
    isDark: Boolean,
    isProcessingFeeExpanded: Boolean,
    onToggleProcessingFee: () -> Unit,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    activeAccent: Color,
    selectedGoldBg: Color,
    selectedSilverBg: Color,
    activeSelectedBg: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    tnumTextStyle: TextStyle,
    onSelectMetalPurity: (MetalType, String) -> Unit,
    onWeightChanged: (String) -> Unit,
    onSelectQuickWeight: (Int) -> Unit,
    onSelectMakingMode: (EmiMakingChargeMode) -> Unit,
    onMakingChanged: (String) -> Unit,
    onSelectDownPaymentMode: (EmiDownPaymentMode) -> Unit,
    onDownPaymentChanged: (String) -> Unit,
    onSelectTenure: (Int) -> Unit,
    onInterestInputChanged: (String) -> Unit,
    onInterestSliderChanged: (Float) -> Unit,
    onProcessingFeeChanged: (String) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 1: Jewellery & Payment Inputs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(EmiCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, subtleBorder), EmiCardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.emi_section_jewellery_details),
                color = mutedText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            EmiMetalPuritySelector(
                selectedMetal = uiState.selectedMetal,
                selectedPurity = uiState.selectedPurity,
                goldAccent = goldAccent,
                silverAccent = silverAccent,
                selectedGoldBg = selectedGoldBg,
                selectedSilverBg = selectedSilverBg,
                unselectedBg = recessedSurface,
                subtleBorder = subtleBorder,
                unselectedText = secondaryText,
                onSelectMetalPurity = onSelectMetalPurity
            )

            // Weight in grams + quick chips (5g, 10g, 20g, 50g)
            val unitG = stringResource(R.string.unit_short_g)
            val percentSign = stringResource(R.string.common_percent_sign)
            val perGramLabel = stringResource(R.string.emi_making_mode_per_gram, uiState.currencySymbol, unitG)
            val formatters = LocalLocaleFormatters.current
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.emi_weight_label),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                EmiNumericBox(
                    value = uiState.weightInput,
                    onValueChange = onWeightChanged,
                    placeholder = formatters.formatNumber(10.0, 0, 0),
                    suffix = unitG,
                    surfaceBg = recessedSurface,
                    borderColor = if (uiState.isWeightCapped) amberAccent else activeAccent.copy(alpha = 0.35f),
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Decimal,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_weight_label),
                    onDone = onDoneKeyboard
                )
                if (uiState.isWeightCapped) {
                    Text(
                        text = stringResource(R.string.emi_weight_capped_note),
                        color = amberAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmiCalculator.QUICK_WEIGHT_CHIPS_GRAMS.forEach { grams ->
                        val isChipSelected = uiState.weightInput == grams.toString()
                        EmiSelectableChip(
                            label = formatters.formatWeight(grams.toDouble(), unitG, 0, 0),
                            isSelected = isChipSelected,
                            selectedBg = activeSelectedBg,
                            selectedAccent = activeAccent,
                            unselectedBg = recessedSurface,
                            subtleBorder = subtleBorder,
                            unselectedText = secondaryText,
                            onClick = { onSelectQuickWeight(grams) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Making Charges (% vs ₹/g toggle + input)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.emi_making_charges_label),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    EmiMiniModeToggle(
                        leftLabel = stringResource(R.string.emi_making_mode_percent),
                        rightLabel = perGramLabel,
                        isLeftSelected = uiState.makingMode == EmiMakingChargeMode.PERCENTAGE,
                        activeAccent = activeAccent,
                        trackBg = recessedSurface,
                        borderColor = subtleBorder,
                        unselectedText = secondaryText,
                        onSelectLeft = { onSelectMakingMode(EmiMakingChargeMode.PERCENTAGE) },
                        onSelectRight = { onSelectMakingMode(EmiMakingChargeMode.PER_GRAM) }
                    )
                }
                EmiNumericBox(
                    value = uiState.activeMakingInput,
                    onValueChange = onMakingChanged,
                    placeholder = if (uiState.makingMode == EmiMakingChargeMode.PERCENTAGE) {
                        formatters.formatNumber(12.0, 0, 0)
                    } else {
                        formatters.formatNumber(500.0, 0, 0)
                    },
                    suffix = if (uiState.makingMode == EmiMakingChargeMode.PERCENTAGE) percentSign else perGramLabel,
                    surfaceBg = recessedSurface,
                    borderColor = subtleBorder,
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Decimal,
                    isAmount = uiState.makingMode == EmiMakingChargeMode.PER_GRAM,
                    maxIntegerDigits = 7,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_making_charges_label),
                    onDone = onDoneKeyboard
                )
            }

            // Down Payment (₹ vs % toggle + input)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.emi_down_payment_label),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    EmiMiniModeToggle(
                        leftLabel = uiState.currencySymbol,
                        rightLabel = stringResource(R.string.emi_down_payment_mode_percent),
                        isLeftSelected = uiState.downPaymentMode == EmiDownPaymentMode.AMOUNT,
                        activeAccent = activeAccent,
                        trackBg = recessedSurface,
                        borderColor = subtleBorder,
                        unselectedText = secondaryText,
                        onSelectLeft = { onSelectDownPaymentMode(EmiDownPaymentMode.AMOUNT) },
                        onSelectRight = { onSelectDownPaymentMode(EmiDownPaymentMode.PERCENTAGE) }
                    )
                }
                val isAmtMode = uiState.downPaymentMode == EmiDownPaymentMode.AMOUNT
                EmiNumericBox(
                    value = uiState.activeDownPaymentInput,
                    onValueChange = onDownPaymentChanged,
                    placeholder = formatters.formatNumber(0.0, 0, 0),
                    prefix = if (isAmtMode) uiState.currencySymbol else null,
                    suffix = if (!isAmtMode) percentSign else null,
                    surfaceBg = recessedSurface,
                    borderColor = subtleBorder,
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = if (isAmtMode) KeyboardType.Number else KeyboardType.Decimal,
                    isAmount = isAmtMode,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_down_payment_label),
                    onDone = onDoneKeyboard
                )
            }
        }

        // Card 2: Tenure, Interest Rate & Optional Processing Fee
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(EmiCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, subtleBorder), EmiCardShape)
                .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.emi_section_terms),
                color = mutedText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            // Tenure chips: 3 / 6 / 9 / 12 / 18 / 24 months
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.emi_tenure_label),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EmiCalculator.TENURE_OPTIONS_MONTHS.forEach { months ->
                        val isSelected = uiState.tenureMonths == months
                        val a11yDesc = pluralStringResource(R.plurals.emi_tenure_months_plurals, months, months)
                        EmiSelectableChip(
                            label = stringResource(R.string.emi_tenure_months_short, months),
                            isSelected = isSelected,
                            selectedBg = activeSelectedBg,
                            selectedAccent = activeAccent,
                            unselectedBg = recessedSurface,
                            subtleBorder = subtleBorder,
                            unselectedText = secondaryText,
                            onClick = { onSelectTenure(months) },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = a11yDesc }
                        )
                    }
                }
            }

            // Interest rate % p.a. (input + slider, 0% = "No-cost EMI")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.emi_interest_label),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    val badgeBg = if (uiState.isNoCostEmi) emeraldAccent.copy(alpha = 0.16f) else activeSelectedBg
                    val badgeTextColor = if (uiState.isNoCostEmi) emeraldAccent else activeAccent
                    val badgeLabel = if (uiState.isNoCostEmi) {
                        stringResource(R.string.emi_no_cost_badge)
                    } else {
                        stringResource(R.string.emi_interest_rate_summary, uiState.annualInterestInput.ifBlank { "0" })
                    }
                    Box(
                        modifier = Modifier
                            .clip(EmiBadgeShape)
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            color = badgeTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = tnumTextStyle
                        )
                    }
                }
                EmiNumericBox(
                    value = uiState.annualInterestInput,
                    onValueChange = onInterestInputChanged,
                    placeholder = "0",
                    suffix = "% p.a.",
                    surfaceBg = recessedSurface,
                    borderColor = subtleBorder,
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Decimal,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_interest_label),
                    onDone = onDoneKeyboard
                )
                Slider(
                    value = uiState.annualInterestSliderValue,
                    onValueChange = onInterestSliderChanged,
                    valueRange = 0f..24f,
                    colors = SliderDefaults.colors(
                        thumbColor = activeAccent,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = subtleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Collapsible Optional Processing Fee
            Column {
                val chevronAngle by animateFloatAsState(
                    targetValue = if (isProcessingFeeExpanded) 180f else 0f,
                    animationSpec = tween(180),
                    label = "feeChevron"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(EmiBadgeShape)
                        .clickable { onToggleProcessingFee() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.emi_optional_fee_toggle),
                        color = secondaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.emi_optional_fee_toggle),
                        tint = mutedText,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronAngle)
                    )
                }
                AnimatedVisibility(
                    visible = isProcessingFeeExpanded,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                ) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.emi_processing_fee_label, uiState.currencySymbol),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        EmiNumericBox(
                            value = uiState.processingFeeInput,
                            onValueChange = onProcessingFeeChanged,
                            placeholder = "0",
                            prefix = uiState.currencySymbol,
                            surfaceBg = recessedSurface,
                            borderColor = subtleBorder,
                            textColor = primaryText,
                            accentColor = activeAccent,
                            mutedText = mutedText,
                            keyboardType = KeyboardType.Number,
                            isAmount = true,
                            maxIntegerDigits = 7,
                            textStyle = tnumTextStyle,
                            contentDesc = stringResource(R.string.emi_processing_fee_label, uiState.currencySymbol),
                            onDone = onDoneKeyboard
                        )
                    }
                }
            }
        }

        // Card 3: Gold-Highlighted EMI Output Card
        val heroBrush = remember(isDark, uiState.selectedMetal, cardSurface) {
            if (isDark) {
                if (uiState.selectedMetal == MetalType.GOLD) {
                    Brush.verticalGradient(listOf(Color(0xFF2B2415), cardSurface))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF232831), cardSurface))
                }
            } else {
                if (uiState.selectedMetal == MetalType.GOLD) {
                    Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFEDF2F7)))
                }
            }
        }

        val itemResult = uiState.itemEmiResult
        val isCovered = itemResult?.isFullyCoveredByDownPayment == true

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(EmiCardShape)
                .background(heroBrush)
                .border(BorderStroke(1.3.dp, goldAccent.copy(alpha = 0.42f)), EmiCardShape)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isRateLoading || itemResult == null) {
                Text(
                    text = stringResource(R.string.emi_loading_rates),
                    color = mutedText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                // Headline
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isCovered) {
                            stringResource(R.string.emi_hero_no_emi_needed)
                        } else {
                            stringResource(
                                R.string.emi_hero_monthly_headline,
                                uiState.monthlyEmiFormatted,
                                uiState.tenureMonths
                            )
                        },
                        color = if (isCovered) emeraldAccent else primaryText,
                        fontSize = if (isCovered) 17.sp else 21.sp,
                        fontWeight = FontWeight.Bold,
                        style = tnumTextStyle
                    )
                    Text(
                        text = stringResource(R.string.emi_hero_sub_cash_price, uiState.itemPriceFormatted),
                        color = mutedText,
                        fontSize = 12.5.sp,
                        style = tnumTextStyle
                    )
                }

                HorizontalDivider(color = subtleBorder, thickness = 1.dp)

                Text(
                    text = stringResource(R.string.emi_breakdown_title),
                    color = mutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                val formatters = LocalLocaleFormatters.current
                val taxConfig = remember(uiState.currency) { TaxConfig.forCurrency(uiState.currency) }
                val taxRowLabel = taxBreakdownLabel(
                    taxConfig = taxConfig,
                    percentText = formatters.formatNumber(taxConfig.defaultPercent, minDecimals = 0, maxDecimals = 1)
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    EmiBreakdownRow(stringResource(R.string.emi_row_metal_value), uiState.metalValueFormatted, secondaryText, primaryText, tnumTextStyle)
                    EmiBreakdownRow(stringResource(R.string.emi_row_making), uiState.makingChargesFormatted, secondaryText, primaryText, tnumTextStyle)
                    EmiBreakdownRow(taxRowLabel, uiState.gstAmountFormatted, secondaryText, primaryText, tnumTextStyle)
                    EmiBreakdownRow(stringResource(R.string.emi_row_item_price), uiState.itemPriceFormatted, primaryText, primaryText, tnumTextStyle, bold = true)
                    EmiBreakdownRow(stringResource(R.string.emi_row_down_payment), uiState.downPaymentFormatted, secondaryText, emeraldAccent, tnumTextStyle)
                    EmiBreakdownRow(stringResource(R.string.emi_row_total_interest), uiState.totalInterestFormatted, secondaryText, primaryText, tnumTextStyle)
                    EmiBreakdownRow(stringResource(R.string.emi_row_processing_fee), uiState.processingFeeFormatted, secondaryText, primaryText, tnumTextStyle)
                    HorizontalDivider(color = subtleBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 2.dp))
                    EmiBreakdownRow(
                        label = stringResource(R.string.emi_row_total_pay),
                        value = uiState.totalCostFormatted,
                        labelColor = primaryText,
                        valueColor = if (isDark) goldAccent else Color(0xFF7C5200),
                        tnumTextStyle = tnumTextStyle,
                        bold = true
                    )
                }

                // Comparison line: "Extra over cash price: ₹Y (Z%)"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(EmiBadgeShape)
                        .background(recessedSurface.copy(alpha = if (isDark) 0.85f else 0.75f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.emi_extra_over_cash,
                            uiState.extraOverCashFormatted,
                            uiState.extraOverCashPercentText
                        ),
                        color = if (itemResult.extraOverCashPrice > BigDecimal.ZERO) goldAccent else emeraldAccent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = tnumTextStyle
                    )
                }

                // Comparison strip: 6 / 12 / 24 months side by side
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.emi_compare_tenures_title),
                        color = mutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.comparisonDisplays.forEach { comp ->
                            val isActiveTenure = uiState.tenureMonths == comp.months
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(EmiChipShape)
                                    .background(if (isActiveTenure) activeSelectedBg else recessedSurface)
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            if (isActiveTenure) goldAccent else subtleBorder
                                        ),
                                        EmiChipShape
                                    )
                                    .clickable { onSelectTenure(comp.months) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = pluralStringResource(R.plurals.emi_tenure_months_plurals, comp.months, comp.months),
                                    color = if (isActiveTenure) goldAccent else mutedText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.emi_monthly_comparison_fmt, comp.monthlyEmiFormatted),
                                    color = primaryText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = tnumTextStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = comp.totalCostFormatted,
                                    color = secondaryText,
                                    fontSize = 11.sp,
                                    style = tnumTextStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetFitSection(
    uiState: JewelleryEmiUiState,
    isDark: Boolean,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    activeAccent: Color,
    selectedGoldBg: Color,
    selectedSilverBg: Color,
    activeSelectedBg: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    tnumTextStyle: TextStyle,
    onMonthlyBudgetChanged: (String) -> Unit,
    onSelectQuickBudget: (Int) -> Unit,
    onBudgetMonthsChanged: (Int) -> Unit,
    onStartingAmountChanged: (String) -> Unit,
    onSelectMetalPurity: (MetalType, String) -> Unit,
    onBudgetMakingChanged: (String) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 1: Monthly Budget, Duration & Metal Selectors
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(EmiCardShape)
                .background(cardSurface)
                .border(BorderStroke(1.dp, subtleBorder), EmiCardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Monthly Budget Input + Quick Chips (₹2,000, ₹5,000, ₹10,000, ₹25,000)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.emi_budget_monthly_label, uiState.currencySymbol),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                EmiNumericBox(
                    value = uiState.monthlyBudgetInput,
                    onValueChange = onMonthlyBudgetChanged,
                    placeholder = "10000",
                    prefix = uiState.currencySymbol,
                    surfaceBg = recessedSurface,
                    borderColor = activeAccent.copy(alpha = 0.38f),
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Number,
                    isAmount = true,
                    perMonth = true,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_budget_monthly_label, uiState.currencySymbol),
                    onDone = onDoneKeyboard
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val formatters = LocalLocaleFormatters.current
                    CurrencyPresets.forCurrency(uiState.currency).emiQuickBudgetChips.forEach { amount ->
                        val chipLabel = formatters.formatCurrency(amount, decimals = 0)
                        val amountInt = amount.toInt()
                        val isChipSelected = uiState.monthlyBudgetInput == amountInt.toString()
                        EmiSelectableChip(
                            label = chipLabel,
                            isSelected = isChipSelected,
                            selectedBg = activeSelectedBg,
                            selectedAccent = activeAccent,
                            unselectedBg = recessedSurface,
                            subtleBorder = subtleBorder,
                            unselectedText = secondaryText,
                            onClick = { onSelectQuickBudget(amountInt) },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = chipLabel }
                        )
                    }
                }
            }

            // Months Slider (3 to 36)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.emi_budget_months_label),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.emi_budget_months_value, uiState.budgetMonths),
                        color = activeAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = tnumTextStyle
                    )
                }
                Slider(
                    value = uiState.budgetMonths.toFloat(),
                    onValueChange = { onBudgetMonthsChanged(it.roundToInt()) },
                    valueRange = EmiCalculator.MIN_BUDGET_MONTHS.toFloat()..EmiCalculator.MAX_BUDGET_MONTHS.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = activeAccent,
                        activeTrackColor = activeAccent,
                        inactiveTrackColor = subtleBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.emi_tenure_months_short, 3), color = mutedText, fontSize = 11.sp)
                    Text(stringResource(R.string.emi_tenure_months_short, 36), color = mutedText, fontSize = 11.sp)
                }
            }

            // Starting / lump-sum amount (optional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.emi_budget_starting_label, uiState.currencySymbol),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                EmiNumericBox(
                    value = uiState.startingAmountInput,
                    onValueChange = onStartingAmountChanged,
                    placeholder = "0",
                    prefix = uiState.currencySymbol,
                    surfaceBg = recessedSurface,
                    borderColor = subtleBorder,
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Number,
                    isAmount = true,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_budget_starting_label, uiState.currencySymbol),
                    onDone = onDoneKeyboard
                )
            }

            // Metal & Purity (same as Tab A)
            EmiMetalPuritySelector(
                selectedMetal = uiState.selectedMetal,
                selectedPurity = uiState.selectedPurity,
                goldAccent = goldAccent,
                silverAccent = silverAccent,
                selectedGoldBg = selectedGoldBg,
                selectedSilverBg = selectedSilverBg,
                unselectedBg = recessedSurface,
                subtleBorder = subtleBorder,
                unselectedText = secondaryText,
                onSelectMetalPurity = onSelectMetalPurity
            )

            // Making %
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.emi_budget_making_label),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                EmiNumericBox(
                    value = uiState.budgetMakingPercentInput,
                    onValueChange = onBudgetMakingChanged,
                    placeholder = LocalLocaleFormatters.current.formatNumber(12.0, 0, 0),
                    suffix = stringResource(R.string.common_percent_sign),
                    surfaceBg = recessedSurface,
                    borderColor = subtleBorder,
                    textColor = primaryText,
                    accentColor = activeAccent,
                    mutedText = mutedText,
                    keyboardType = KeyboardType.Decimal,
                    textStyle = tnumTextStyle,
                    contentDesc = stringResource(R.string.emi_budget_making_label),
                    onDone = onDoneKeyboard
                )
            }
        }

        // Card 2: Gold-Highlighted Budget Fit Output Card
        val heroBrush = remember(isDark, uiState.selectedMetal, cardSurface) {
            if (isDark) {
                if (uiState.selectedMetal == MetalType.GOLD) {
                    Brush.verticalGradient(listOf(Color(0xFF2B2415), cardSurface))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF232831), cardSurface))
                }
            } else {
                if (uiState.selectedMetal == MetalType.GOLD) {
                    Brush.verticalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFEDF2F7)))
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(EmiCardShape)
                .background(heroBrush)
                .border(BorderStroke(1.3.dp, goldAccent.copy(alpha = 0.42f)), EmiCardShape)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isRateLoading || uiState.budgetFitResult == null) {
                Text(
                    text = stringResource(R.string.emi_loading_rates),
                    color = mutedText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                val metalWord = if (uiState.selectedMetal == MetalType.GOLD) {
                    stringResource(R.string.metal_gold)
                } else {
                    stringResource(R.string.metal_silver)
                }
                val metalDescriptor = "${uiState.selectedPurity} $metalWord"

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(
                            R.string.emi_budget_headline,
                            uiState.estimatedGramsFormatted,
                            metalDescriptor
                        ),
                        color = if (isDark) goldAccent else Color(0xFF7C5200),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        style = tnumTextStyle
                    )
                    Text(
                        text = stringResource(R.string.emi_budget_total_saved, uiState.totalBudgetFormatted),
                        color = secondaryText,
                        fontSize = 12.5.sp,
                        style = tnumTextStyle
                    )
                }

                HorizontalDivider(color = subtleBorder, thickness = 1.dp)

                Text(
                    text = stringResource(R.string.emi_budget_what_it_buys_title),
                    color = mutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )

                // Configurable weight bands rendered in a crisp 2-column grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.bandMatches.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { match ->
                                val bgColor = if (match.isMatch) activeSelectedBg else recessedSurface
                                val borderColor = if (match.isMatch) goldAccent.copy(alpha = 0.65f) else subtleBorder
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(EmiChipShape)
                                        .background(bgColor)
                                        .border(BorderStroke(1.dp, borderColor), EmiChipShape)
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (match.isMatch) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = stringResource(R.string.emi_matches_budget_cd),
                                            tint = emeraldAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    val bandLabel = when (match.id) {
                                        "nose_pin_studs" -> stringResource(R.string.emi_band_nose_pin)
                                        "ring" -> stringResource(R.string.emi_band_ring)
                                        "pendant_earrings" -> stringResource(R.string.emi_band_pendant)
                                        "chain" -> stringResource(R.string.emi_band_chain)
                                        "bangle" -> stringResource(R.string.emi_band_bangle)
                                        "necklace_set" -> stringResource(R.string.emi_band_necklace)
                                        else -> match.label
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bandLabel,
                                            color = if (match.isMatch) primaryText else mutedText,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (match.isMatch) FontWeight.SemiBold else FontWeight.Normal,
                                            lineHeight = 15.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = match.rangeLabel,
                                            color = if (match.isMatch) goldAccent else mutedText.copy(alpha = 0.8f),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = tnumTextStyle
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 24K Coin comparison strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(EmiBadgeShape)
                        .background(recessedSurface.copy(alpha = if (isDark) 0.90f else 0.80f))
                        .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.25f)), EmiBadgeShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.emi_budget_coin_comparison, uiState.coin24kGramsFormatted),
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = tnumTextStyle
                    )
                }

                Text(
                    text = stringResource(R.string.emi_budget_rate_note),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun EmiMetalPuritySelector(
    selectedMetal: MetalType,
    selectedPurity: String,
    goldAccent: Color,
    silverAccent: Color,
    selectedGoldBg: Color,
    selectedSilverBg: Color,
    unselectedBg: Color,
    subtleBorder: Color,
    unselectedText: Color,
    onSelectMetalPurity: (MetalType, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.loan_metal_purity_label),
            color = unselectedText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        val goldWord = stringResource(R.string.metal_gold)
        val silverWord = stringResource(R.string.metal_silver)
        // Row 1: Gold 24K, Gold 22K, Gold 18K, Gold 14K
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EmiCalculator.GOLD_PURITIES.forEach { purity ->
                val isSelected = selectedMetal == MetalType.GOLD && selectedPurity == purity
                EmiSelectableChip(
                    label = "$goldWord $purity",
                    isSelected = isSelected,
                    selectedBg = selectedGoldBg,
                    selectedAccent = goldAccent,
                    unselectedBg = unselectedBg,
                    subtleBorder = subtleBorder,
                    unselectedText = unselectedText,
                    onClick = { onSelectMetalPurity(MetalType.GOLD, purity) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // Row 2: Silver 999, Silver 925
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmiCalculator.SILVER_PURITIES.forEach { purity ->
                val isSelected = selectedMetal == MetalType.SILVER && selectedPurity == purity
                EmiSelectableChip(
                    label = "$silverWord $purity",
                    isSelected = isSelected,
                    selectedBg = selectedSilverBg,
                    selectedAccent = silverAccent,
                    unselectedBg = unselectedBg,
                    subtleBorder = subtleBorder,
                    unselectedText = unselectedText,
                    onClick = { onSelectMetalPurity(MetalType.SILVER, purity) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmiSelectableChip(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedAccent: Color,
    unselectedBg: Color,
    subtleBorder: Color,
    unselectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(EmiChipShape)
            .background(if (isSelected) selectedBg else unselectedBg)
            .border(
                BorderStroke(1.dp, if (isSelected) selectedAccent else subtleBorder),
                EmiChipShape
            )
            .semantics { selected = isSelected }
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        // Shrinks rather than cutting off the unit: six month chips share one row.
        BasicText(
            text = label,
            style = LocalTextStyle.current.copy(
                color = if (isSelected) selectedAccent else unselectedText,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.5.sp, stepSize = 0.5.sp)
        )
    }
}

@Composable
private fun EmiMiniModeToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    activeAccent: Color,
    trackBg: Color,
    borderColor: Color,
    unselectedText: Color,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(EmiBadgeShape)
            .background(trackBg)
            .border(BorderStroke(1.dp, borderColor), EmiBadgeShape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(true to leftLabel, false to rightLabel).forEach { (isLeft, label) ->
            val selectedItem = isLeft == isLeftSelected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selectedItem) activeAccent else Color.Transparent)
                    .clickable { if (isLeft) onSelectLeft() else onSelectRight() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selectedItem) Color(0xFF131316) else unselectedText,
                    fontSize = 11.5.sp,
                    fontWeight = if (selectedItem) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmiNumericBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    surfaceBg: Color,
    borderColor: Color,
    textColor: Color,
    accentColor: Color,
    mutedText: Color,
    keyboardType: KeyboardType,
    textStyle: TextStyle,
    contentDesc: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    suffix: String? = null,
    isAmount: Boolean = false,
    perMonth: Boolean = false,
    maxIntegerDigits: Int = 9
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(EmiFieldShape)
                .background(surfaceBg)
                .border(BorderStroke(1.dp, borderColor), EmiFieldShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!prefix.isNullOrBlank()) {
                Text(
                    text = prefix,
                    color = mutedText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = textStyle
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = mutedText.copy(alpha = 0.55f),
                        fontSize = 14.5.sp,
                        style = textStyle
                    )
                }
                AmountTextField(
                    value = value,
                    onValueChange = onValueChange,
                    isAmount = isAmount,
                    maxDecimals = if (keyboardType == KeyboardType.Number) 0 else 3,
                    maxIntegerDigits = maxIntegerDigits,
                    textStyle = textStyle.copy(
                        color = textColor,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = contentDesc }
                )
            }
            if (!suffix.isNullOrBlank()) {
                Text(
                    text = suffix,
                    color = mutedText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (isAmount) AmountInWords(value, perMonth = perMonth)
    }
}

@Composable
private fun EmiBreakdownRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    tnumTextStyle: TextStyle,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = if (bold) 13.5.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 14.5.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            style = tnumTextStyle,
            maxLines = 1
        )
    }
}

private fun shareEmiOrBudgetSummary(
    context: Context,
    uiState: JewelleryEmiUiState,
    formatters: com.goldsilver.livecalc.util.LocaleFormatters
) {
    val shareText = when (uiState.activeTab) {
        JewelleryEmiTab.EMI_FOR_ITEM -> {
            val result = uiState.itemEmiResult ?: return
            ShareFormatter.buildJewelleryEmiShareText(context, result, uiState.currency, formatters)
        }
        JewelleryEmiTab.BUDGET_FIT -> {
            val result = uiState.budgetFitResult ?: return
            ShareFormatter.buildBudgetFitShareText(context, result, uiState.currency, formatters)
        }
    }
    ShareUtils.shareText(
        context = context,
        text = shareText,
        title = context.getString(R.string.share_calculation_via)
    )
}
