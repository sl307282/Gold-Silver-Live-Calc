package com.goldsilver.livecalc.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.CurrencyNumberVisualTransformation
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
import com.goldsilver.livecalc.ui.components.taxShortLabel
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.CoinDenomination
import com.goldsilver.livecalc.util.CurrencyPresets
import com.goldsilver.livecalc.util.JewelleryTierKind
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.PlannerPurchaseType
import com.goldsilver.livecalc.util.PurchasePlanResult
import com.goldsilver.livecalc.util.PurchasePlannerEngine
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.TaxConfig
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun SmartPurchasePlannerScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val currencyPresets = remember(currency) { CurrencyPresets.forCurrency(currency) }
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedMetal by rememberSaveable { mutableStateOf(MetalType.GOLD) }
    var purchaseType by rememberSaveable { mutableStateOf(PlannerPurchaseType.COIN) }
    var selectedPurityCode by rememberSaveable {
        mutableStateOf(PurchasePlannerEngine.defaultJewelleryPurity(MetalType.GOLD))
    }
    var lastDefaultBudget by rememberSaveable { mutableStateOf(currencyPresets.plannerDefaultBudget.toPlainString()) }
    var budgetInput by rememberSaveable { mutableStateOf(lastDefaultBudget) }
    var customRateOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var isRateEditable by rememberSaveable { mutableStateOf(false) }
    var rateEditFocusTrigger by remember { mutableIntStateOf(0) }
    var makingChargeInput by rememberSaveable { mutableStateOf("0") }
    var includeGst by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(currencyPresets.plannerDefaultBudget) {
        val nextDefault = currencyPresets.plannerDefaultBudget.toPlainString()
        if (nextDefault != lastDefaultBudget) {
            if (budgetInput == lastDefaultBudget) {
                budgetInput = nextDefault
            }
            lastDefaultBudget = nextDefault
        }
    }

    val baseSpotPerGram = when (selectedMetal) {
        MetalType.GOLD -> displayPrices.gold24kPerGram
        MetalType.SILVER -> displayPrices.silver999PerGram
    }
    val livePurityRate = remember(selectedMetal, selectedPurityCode, baseSpotPerGram) {
        MetalCalculator.computePurityRate(selectedMetal, selectedPurityCode, baseSpotPerGram)
    }
    val displayedRateText = remember(customRateOverride, livePurityRate) {
        customRateOverride ?: if (livePurityRate > BigDecimal.ZERO) {
            livePurityRate.setScale(2, RoundingMode.HALF_UP).toPlainString()
        } else {
            ""
        }
    }

    val numericBudget = remember(budgetInput) {
        (MetalCalculator.parseDecimalInput(budgetInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }
    val numericRate = remember(customRateOverride, livePurityRate) {
        customRateOverride?.let {
            (MetalCalculator.parseDecimalInput(it) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
        } ?: livePurityRate
    }
    val numericMakingPercent = remember(makingChargeInput) {
        (MetalCalculator.parseDecimalInput(makingChargeInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }

    val planResult = remember(
        selectedMetal,
        purchaseType,
        selectedPurityCode,
        numericBudget,
        numericRate,
        numericMakingPercent,
        includeGst,
        taxConfig.defaultPercent
    ) {
        PurchasePlannerEngine.computePlan(
            metal = selectedMetal,
            purchaseType = purchaseType,
            purityCode = selectedPurityCode,
            budget = numericBudget,
            ratePerGram = numericRate,
            makingChargePercent = numericMakingPercent,
            includeGst = includeGst,
            taxPercent = taxConfig.defaultPercent
        )
    }

    // Theme tokens anchored to app dark/emerald-gold palette (#131316 / #1C1B20 / #E5C158 / #10B981)
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF131316) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF141418) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val silverAccent = if (isSystemDarkThemeGlobal) Color(0xFFCBD5E1) else SilverPrimary
    val emeraldAccent = Color(0xFF10B981)
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val currencySymbol = formatters.currencySymbol.trim()

    val scrollState = rememberScrollState()
    var scrollContentCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var metalAndPurityCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var purchaseTypeCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val metalAndPurityBottomPx by remember {
        derivedStateOf {
            val parent = scrollContentCoords
            val child = metalAndPurityCoords
            if (parent != null && child != null && parent.isAttached && child.isAttached) {
                (parent.localPositionOf(child, Offset.Zero).y + child.size.height).roundToInt()
            } else {
                0
            }
        }
    }
    val purchaseTypeBottomPx by remember {
        derivedStateOf {
            val parent = scrollContentCoords
            val child = purchaseTypeCoords
            if (parent != null && child != null && parent.isAttached && child.isAttached) {
                (parent.localPositionOf(child, Offset.Zero).y + child.size.height).roundToInt()
            } else {
                0
            }
        }
    }

    val collapseFraction by remember {
        derivedStateOf {
            (scrollState.value / 120f).coerceIn(0f, 1f)
        }
    }
    val showMetalAndTypeSticky by remember {
        derivedStateOf {
            metalAndPurityBottomPx > 0 && scrollState.value >= metalAndPurityBottomPx
        }
    }
    val showPuritySticky by remember {
        derivedStateOf {
            purchaseTypeBottomPx > 0 && scrollState.value >= purchaseTypeBottomPx
        }
    }

    fun selectMetalPurity(newMetal: MetalType, newPurity: String) {
        if (selectedMetal != newMetal || selectedPurityCode != newPurity) {
            selectedMetal = newMetal
            selectedPurityCode = newPurity
            customRateOverride = null
            isRateEditable = false
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    fun selectPurchaseType(newType: PlannerPurchaseType) {
        if (purchaseType != newType) {
            purchaseType = newType
            makingChargeInput = when (newType) {
                PlannerPurchaseType.COIN -> "0"
                PlannerPurchaseType.JEWELLERY -> "12"
            }
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            val hairlineBaseColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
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
                                val iconScale = 1f - 0.08f * f
                                scaleX = iconScale
                                scaleY = iconScale
                                translationY = (4.dp - 6.dp * f).toPx()
                                transformOrigin = backOrigin
                            }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.title_smart_planner),
                        color = primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val f = collapseFraction
                                val titleScale = 1f - 0.18f * f // 1.0f -> 0.82f (~20sp -> ~16sp)
                                scaleX = titleScale
                                scaleY = titleScale
                                translationY = (4.dp - 6.dp * f).toPx() // 4.dp -> -2.dp
                                transformOrigin = titleOrigin
                            }
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer { alpha = collapseFraction }
                        .background(hairlineBaseColor)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .imePadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { scrollContentCoords = it }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                // 1. Input Controls Card
                PlannerInputsCard(
                    selectedMetal = selectedMetal,
                    purchaseType = purchaseType,
                    selectedPurityCode = selectedPurityCode,
                    budgetInput = budgetInput,
                    displayedRateText = displayedRateText,
                    isUsingLiveRate = customRateOverride == null && livePurityRate > BigDecimal.ZERO,
                    isRateEditable = isRateEditable,
                    rateEditFocusTrigger = rateEditFocusTrigger,
                    makingChargeInput = makingChargeInput,
                    includeGst = includeGst,
                    currencySymbol = currencySymbol,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    silverAccent = silverAccent,
                    emeraldAccent = emeraldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onMetalAndPurityPositioned = { metalAndPurityCoords = it },
                    onPurchaseTypePositioned = { purchaseTypeCoords = it },
                    onSelectMetalPurity = ::selectMetalPurity,
                    onSelectPurchaseType = ::selectPurchaseType,
                    onBudgetChanged = { raw ->
                        val digitsOnly = sanitizePositiveNumericInput(raw, allowDecimals = false)
                        budgetInput = digitsOnly.trimStart('0').ifEmpty {
                            if (digitsOnly.isNotEmpty()) "0" else ""
                        }
                    },
                    onQuickAddBudget = { addAmount ->
                        val current = budgetInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
                        val updated = (current + addAmount).coerceIn(0L, 999_999_999L)
                        budgetInput = updated.toString()
                    },
                    onActivateRateEdit = {
                        isRateEditable = true
                        rateEditFocusTrigger += 1
                    },
                    onRateChanged = { raw ->
                        val cleaned = sanitizePositiveNumericInput(raw, allowDecimals = true)
                        customRateOverride = cleaned
                    },
                    onResetToLiveRate = {
                        customRateOverride = null
                        isRateEditable = false
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                    onMakingChargeChanged = { raw ->
                        makingChargeInput = sanitizePositiveNumericInput(raw, allowDecimals = true)
                    },
                    onIncludeGstChanged = { includeGst = it },
                    onDoneKeyboard = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                )

                // 2. Hero Result Summary Card
                PlannerHeroResultCard(
                    result = planResult,
                    currency = currency,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    silverAccent = silverAccent,
                    emeraldAccent = emeraldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )

                // 3. Mode A (Coins) or Mode B (Jewellery) Action Cards
                if (purchaseType == PlannerPurchaseType.COIN) {
                    val coinPlan = planResult.coinPlan
                    if (coinPlan != null) {
                        CoinCombinationCard(
                            metal = selectedMetal,
                            coinPlan = coinPlan,
                            maxPurchasableGrams = planResult.maxPurchasableGrams,
                            formatters = formatters,
                            cardSurface = cardSurface,
                            recessedSurface = recessedSurface,
                            goldAccent = goldAccent,
                            emeraldAccent = emeraldAccent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            mutedText = mutedText,
                            subtleBorder = subtleBorder
                        )

                        CoinUpgradeSuggestionsCard(
                            coinPlan = coinPlan,
                            includeGst = includeGst,
                            taxConfig = taxConfig,
                            formatters = formatters,
                            cardSurface = cardSurface,
                            recessedSurface = recessedSurface,
                            goldAccent = goldAccent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            mutedText = mutedText,
                            subtleBorder = subtleBorder
                        )
                    }
                } else {
                    JewelleryComparisonCard(
                        result = planResult,
                        formatters = formatters,
                        cardSurface = cardSurface,
                        recessedSurface = recessedSurface,
                        goldAccent = goldAccent,
                        emeraldAccent = emeraldAccent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        mutedText = mutedText,
                        subtleBorder = subtleBorder
                    )
                }
            }

            RateAppPromptCard(
                visible = !hasClickedRate,
                onRateClick = {
                    RateAppHelper.openPlayStoreRating(context)
                    viewModel.markRateClicked()
                },
                bottomSpacing = 14.dp,
                containerColor = cardSurface,
                accentColor = goldAccent,
                borderColor = goldAccent.copy(alpha = 0.25f),
                titleColor = primaryText,
                subtitleColor = mutedText,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            }

            // Stage 1 & 2 Progressive Sticky Pill Overlay at Alignment.TopCenter (zero viewport shift)
            AnimatedVisibility(
                visible = showMetalAndTypeSticky,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1f)
            ) {
                PlannerStickyContextBar(
                    selectedMetal = selectedMetal,
                    purchaseType = purchaseType,
                    selectedPurityCode = selectedPurityCode,
                    showPurityPill = showPuritySticky,
                    goldAccent = goldAccent,
                    silverAccent = silverAccent,
                    secondaryText = secondaryText,
                    subtleBorder = subtleBorder,
                    stickyBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else cardSurface,
                    onToggleMetal = {
                        val nextMetal = if (selectedMetal == MetalType.GOLD) MetalType.SILVER else MetalType.GOLD
                        val nextPurity = if (nextMetal == MetalType.GOLD) {
                            PurchasePlannerEngine.defaultJewelleryPurity(MetalType.GOLD)
                        } else {
                            PurchasePlannerEngine.lockedCoinPurity(MetalType.SILVER)
                        }
                        selectMetalPurity(nextMetal, nextPurity)
                    },
                    onToggleType = {
                        selectPurchaseType(
                            if (purchaseType == PlannerPurchaseType.COIN) PlannerPurchaseType.JEWELLERY
                            else PlannerPurchaseType.COIN
                        )
                    },
                    onCyclePurity = {
                        val options = PurchasePlannerEngine.jewelleryPurityOptions(selectedMetal)
                        val idx = options.indexOf(selectedPurityCode)
                        val nextPurity = if (idx >= 0) options[(idx + 1) % options.size] else options.first()
                        selectMetalPurity(selectedMetal, nextPurity)
                    }
                )
            }
        }
    }
}

@Composable
private fun PlannerInputsCard(
    selectedMetal: MetalType,
    purchaseType: PlannerPurchaseType,
    selectedPurityCode: String,
    budgetInput: String,
    displayedRateText: String,
    isUsingLiveRate: Boolean,
    isRateEditable: Boolean,
    rateEditFocusTrigger: Int,
    makingChargeInput: String,
    includeGst: Boolean,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onMetalAndPurityPositioned: (LayoutCoordinates) -> Unit,
    onPurchaseTypePositioned: (LayoutCoordinates) -> Unit,
    onSelectMetalPurity: (MetalType, String) -> Unit,
    onSelectPurchaseType: (PlannerPurchaseType) -> Unit,
    onBudgetChanged: (String) -> Unit,
    onQuickAddBudget: (Long) -> Unit,
    onActivateRateEdit: () -> Unit,
    onRateChanged: (String) -> Unit,
    onResetToLiveRate: () -> Unit,
    onMakingChargeChanged: (String) -> Unit,
    onIncludeGstChanged: (Boolean) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val chipShape = remember { RoundedCornerShape(10.dp) }
    val fieldShape = remember { RoundedCornerShape(12.dp) }

    val goldChipOrder = remember { listOf("24K", "22K", "18K", "14K") }
    val silverChipOrder = remember { listOf("999", "925") }
    val goldPrefix = stringResource(R.string.metal_gold)

    val selectedGoldBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)
    val selectedSilverBg = if (isSystemDarkThemeGlobal) Color(0xFF1F242D) else silverAccent.copy(alpha = 0.18f)
    val unselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
    val unselectedBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
    val unselectedText = if (isSystemDarkThemeGlobal) Color(0xFFC8C7D0) else secondaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(BorderStroke(1.dp, subtleBorder), cardShape)
            .background(cardSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Metal & Purity Chip Grid (Matching Best Deal Finder & Verify My Bill)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned(onMetalAndPurityPositioned),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.verify_bill_purity_title),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            // Row 1: Gold 24K, Gold 22K (default), Gold 18K, Gold 14K
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                goldChipOrder.forEach { purity ->
                    val isSelected = selectedMetal == MetalType.GOLD && selectedPurityCode == purity
                    PlannerSelectorChip(
                        label = "$goldPrefix $purity",
                        isSelected = isSelected,
                        selectedBg = selectedGoldBg,
                        selectedAccent = goldAccent,
                        unselectedBg = unselectedBg,
                        unselectedBorderColor = unselectedBorder,
                        unselectedTextColor = unselectedText,
                        chipShape = chipShape,
                        onClick = { onSelectMetalPurity(MetalType.GOLD, purity) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 2: Silver 999 (Fine) and Silver 925 (Sterling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                silverChipOrder.forEach { purity ->
                    val isSelected = selectedMetal == MetalType.SILVER && selectedPurityCode == purity
                    val chipLabel = if (purity == "999") {
                        stringResource(R.string.verify_bill_chip_silver_999)
                    } else {
                        stringResource(R.string.verify_bill_chip_silver_925)
                    }
                    PlannerSelectorChip(
                        label = chipLabel,
                        isSelected = isSelected,
                        selectedBg = selectedSilverBg,
                        selectedAccent = silverAccent,
                        unselectedBg = unselectedBg,
                        unselectedBorderColor = unselectedBorder,
                        unselectedTextColor = unselectedText,
                        chipShape = chipShape,
                        onClick = { onSelectMetalPurity(MetalType.SILVER, purity) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Compact "Purchase Type" Row (Coin vs Jewellery)
        val activeSelectedBg = if (selectedMetal == MetalType.GOLD) selectedGoldBg else selectedSilverBg
        val activeSelectedAccent = if (selectedMetal == MetalType.GOLD) goldAccent else silverAccent
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned(onPurchaseTypePositioned),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.planner_step_type),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 10.dp)
            )
            Row(
                modifier = Modifier.width(196.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlannerSelectorChip(
                    label = stringResource(R.string.planner_type_coin),
                    isSelected = purchaseType == PlannerPurchaseType.COIN,
                    selectedBg = activeSelectedBg,
                    selectedAccent = activeSelectedAccent,
                    unselectedBg = unselectedBg,
                    unselectedBorderColor = unselectedBorder,
                    unselectedTextColor = unselectedText,
                    chipShape = chipShape,
                    onClick = { onSelectPurchaseType(PlannerPurchaseType.COIN) },
                    modifier = Modifier.weight(1f)
                )
                PlannerSelectorChip(
                    label = stringResource(R.string.planner_type_jewellery),
                    isSelected = purchaseType == PlannerPurchaseType.JEWELLERY,
                    selectedBg = activeSelectedBg,
                    selectedAccent = activeSelectedAccent,
                    unselectedBg = unselectedBg,
                    unselectedBorderColor = unselectedBorder,
                    unselectedTextColor = unselectedText,
                    chipShape = chipShape,
                    onClick = { onSelectPurchaseType(PlannerPurchaseType.JEWELLERY) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Step 4: Highlighted Budget Input + Two Quick-Add Chips in Single Row
        val formatters = LocalLocaleFormatters.current
        val taxConfig = remember(formatters.currencyCode) { TaxConfig.forCurrency(formatters.currencyCode) }
        val budgetQuickChips = remember(formatters.currencyCode) { CurrencyPresets.forCurrency(formatters.currencyCode).plannerQuickAddChips }
        val budgetVisualTransformation = remember(formatters) { CurrencyNumberVisualTransformation(formatters) }
        var isBudgetFocused by remember { mutableStateOf(false) }
        val budgetContainerBg = if (isSystemDarkThemeGlobal) {
            if (selectedMetal == MetalType.GOLD) Color(0xFF232018) else Color(0xFF1D2026)
        } else {
            recessedSurface
        }
        val budgetBorderColor = if (isBudgetFocused) goldAccent else goldAccent.copy(alpha = 0.55f)
        val budgetTextColor = if (isSystemDarkThemeGlobal) Color.White else primaryText
        val budgetFieldShape = remember { RoundedCornerShape(11.dp) }
        val budgetChipShape = remember { RoundedCornerShape(10.dp) }
        val quickChipBg = if (isSystemDarkThemeGlobal) Color(0xFF18171C) else recessedSurface
        val quickChipBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.28f)) }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.planner_budget_label, currencySymbol),
                color = goldAccent,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(budgetFieldShape)
                        .background(budgetContainerBg)
                        .border(BorderStroke(1.5.dp, budgetBorderColor), budgetFieldShape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$currencySymbol ",
                        color = goldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    BasicTextField(
                        value = budgetInput,
                        onValueChange = onBudgetChanged,
                        singleLine = true,
                        visualTransformation = budgetVisualTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = budgetTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isBudgetFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            if (budgetInput.isEmpty()) {
                                Text(
                                    text = "0",
                                    color = mutedText,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                budgetQuickChips.forEach { amountBd ->
                    val amount = amountBd.toLong()
                    val formattedAmount = if (amount >= 1_000L && amount % 1_000L == 0L) {
                        "${formatters.currencySymbol}${formatters.formatInteger(amount / 1_000L)}k"
                    } else {
                        formatters.formatCurrency(amountBd, decimals = 0, isolateRtl = false)
                    }
                    val chipLabel = stringResource(R.string.deal_extra_fmt, formattedAmount)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .clip(budgetChipShape)
                            .background(quickChipBg)
                            .border(quickChipBorder, budgetChipShape)
                            .clickable { onQuickAddBudget(amount) }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatters.isolateLtrIfRtl(chipLabel),
                            color = goldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        // Highlighted Metal Rate (₹ / gram) & Making Charges (%) Row
        var isRateFocused by remember { mutableStateOf(false) }
        var isMakingFocused by remember { mutableStateOf(false) }
        val rateFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        var rateFieldValue by remember {
            mutableStateOf(
                TextFieldValue(
                    text = displayedRateText,
                    selection = TextRange(displayedRateText.length)
                )
            )
        }
        LaunchedEffect(displayedRateText) {
            if (rateFieldValue.text != displayedRateText) {
                rateFieldValue = TextFieldValue(
                    text = displayedRateText,
                    selection = TextRange(displayedRateText.length)
                )
            }
        }
        LaunchedEffect(isRateEditable, rateEditFocusTrigger) {
            if (isRateEditable && rateEditFocusTrigger > 0) {
                val endOffset = rateFieldValue.text.length
                rateFieldValue = rateFieldValue.copy(selection = TextRange(endOffset))
                kotlinx.coroutines.yield()
                rateFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        val inputLabelColor = if (isSystemDarkThemeGlobal) Color(0xFFE5E4EA) else primaryText
        val inputContainerBg = if (isSystemDarkThemeGlobal) Color(0xFF1E1D24) else recessedSurface
        val inputValueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText
        val rateBorderColor = if (isRateFocused) goldAccent else goldAccent.copy(alpha = 0.38f)
        val makingBorderColor = if (isMakingFocused) goldAccent else goldAccent.copy(alpha = 0.38f)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1.22f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isUsingLiveRate) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                        }
                        Text(
                            text = stringResource(R.string.planner_rate_label, currencySymbol),
                            color = inputLabelColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (!isUsingLiveRate) {
                        Text(
                            text = stringResource(R.string.planner_reset_short),
                            color = goldAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onResetToLiveRate() }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(fieldShape)
                        .background(inputContainerBg)
                        .border(BorderStroke(1.2.dp, rateBorderColor), fieldShape)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = rateFieldValue,
                            onValueChange = { incoming ->
                                val sanitized = sanitizePositiveNumericInput(incoming.text, allowDecimals = true)
                                val safeStart = incoming.selection.start.coerceIn(0, sanitized.length)
                                val safeEnd = incoming.selection.end.coerceIn(0, sanitized.length)
                                rateFieldValue = incoming.copy(
                                    text = sanitized,
                                    selection = TextRange(safeStart, safeEnd)
                                )
                                onRateChanged(sanitized)
                            },
                            readOnly = !isRateEditable,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                            cursorBrush = SolidColor(goldAccent),
                            textStyle = LocalTextStyle.current.copy(
                                color = inputValueColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(rateFocusRequester)
                                .onFocusChanged { isRateFocused = it.isFocused },
                            decorationBox = { innerTextField ->
                                if (rateFieldValue.text.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        color = mutedText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                innerTextField()
                            }
                        )
                        IconButton(
                            onClick = { onActivateRateEdit() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.planner_rate_label, currencySymbol),
                                tint = goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Before edit mode is enabled, tapping anywhere on the Metal Rate box enters edit mode cleanly
                    if (!isRateEditable) {
                        val boxClickSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(
                                    interactionSource = boxClickSource,
                                    indication = null
                                ) {
                                    onActivateRateEdit()
                                }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.planner_making_charge_label),
                    color = inputLabelColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(fieldShape)
                        .background(inputContainerBg)
                        .border(BorderStroke(1.2.dp, makingBorderColor), fieldShape)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = makingChargeInput,
                        onValueChange = onMakingChargeChanged,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = inputValueColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isMakingFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            if (makingChargeInput.isEmpty()) {
                                Text(
                                    text = "0",
                                    color = mutedText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                            }
                            innerTextField()
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "%",
                        color = goldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // +3% GST Switch Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(chipShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), chipShape)
                .clickable { onIncludeGstChanged(!includeGst) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val taxShort = taxShortLabel(taxConfig)
                val taxPctText = formatters.formatNumber(taxConfig.defaultPercent, minDecimals = 0, maxDecimals = 1)
                Text(
                    text = stringResource(R.string.tax_include_fmt, taxPctText, taxShort),
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (includeGst) {
                        stringResource(R.string.tax_include_on_fmt, taxPctText, taxShort)
                    } else {
                        stringResource(R.string.tax_include_off_fmt, taxShort)
                    },
                    color = mutedText,
                    fontSize = 11.5.sp
                )
            }
            Switch(
                checked = includeGst,
                onCheckedChange = onIncludeGstChanged,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF131316),
                    checkedTrackColor = emeraldAccent,
                    uncheckedThumbColor = mutedText,
                    uncheckedTrackColor = cardSurface,
                    uncheckedBorderColor = subtleBorder
                )
            )
        }
    }
}

@Composable
private fun PlannerHeroResultCard(
    result: PurchasePlanResult,
    currency: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val pillShape = remember { RoundedCornerShape(10.dp) }
    val headerGlowBrush = remember(cardSurface) {
        Brush.verticalGradient(
            listOf(Color(0xFF252116), cardSurface)
        )
    }
    val metalAccent = if (result.metal == MetalType.GOLD) goldAccent else silverAccent
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val taxShort = taxShortLabel(taxConfig)
    val taxPctText = formatters.formatNumber(result.taxPercent, minDecimals = 0, maxDecimals = 1)
    val unitG = stringResource(R.string.unit_short_g)
    val formattedWeight = formatters.formatWeight(result.maxPurchasableGrams, unitG, 2, 2)
    val withGstStr = formatters.formatWeight(result.gramsWithGst, unitG, 2, 2)
    val withoutGstStr = formatters.formatWeight(result.gramsWithoutGst, unitG, 2, 2)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.28f)), cardShape)
            .background(headerGlowBrush)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(goldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.planner_exact_weight_title),
                    color = secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(metalAccent.copy(alpha = 0.14f))
                    .border(BorderStroke(0.5.dp, metalAccent.copy(alpha = 0.35f)), RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.planner_chip_summary_fmt,
                        result.purityCode,
                        stringResource(
                            if (result.purchaseType == PlannerPurchaseType.COIN) R.string.planner_type_coin
                            else R.string.planner_type_jewellery
                        )
                    ),
                    color = metalAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = formattedWeight,
            color = goldAccent,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )

        if (result.effectiveRatePerGram > BigDecimal.ZERO) {
            Text(
                text = stringResource(
                    R.string.planner_effective_rate_fmt,
                    formatters.formatCurrency(result.effectiveRatePerGram, decimals = 2)
                ),
                color = mutedText,
                fontSize = 12.sp,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }

        // Side-by-Side Tax Comparison Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GstComparisonChip(
                text = stringResource(R.string.tax_with_cmp_fmt, taxPctText, taxShort, withGstStr),
                active = result.includeGst,
                activeAccent = emeraldAccent,
                recessedSurface = recessedSurface,
                primaryText = primaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                shape = pillShape,
                modifier = Modifier.weight(1f)
            )
            GstComparisonChip(
                text = stringResource(R.string.tax_without_cmp_fmt, taxShort, withoutGstStr),
                active = !result.includeGst,
                activeAccent = goldAccent,
                recessedSurface = recessedSurface,
                primaryText = primaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                shape = pillShape,
                modifier = Modifier.weight(1f)
            )
        }

        // Merged compact cost breakdown for selected Jewellery rate (eliminates duplicate standalone card)
        val jewelleryBreakdown = result.jewelleryBreakdown
        if (jewelleryBreakdown != null) {
            HorizontalDivider(
                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder,
                thickness = 1.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                BreakdownLine(
                    label = "${stringResource(R.string.planner_metal_value)} (${result.purityCode})",
                    value = formatters.formatCurrency(jewelleryBreakdown.metalValue, decimals = 2),
                    labelColor = secondaryText,
                    valueColor = primaryText
                )
                if (result.makingChargePercent > BigDecimal.ZERO) {
                    BreakdownLine(
                        label = stringResource(
                            R.string.planner_making_charges_fmt,
                            formatters.formatPercent(result.makingChargePercent, decimals = 1)
                        ),
                        value = formatters.formatCurrency(jewelleryBreakdown.makingChargeAmount, decimals = 2),
                        labelColor = secondaryText,
                        valueColor = primaryText
                    )
                }
                if (result.includeGst) {
                    BreakdownLine(
                        label = taxBreakdownLabel(taxConfig, taxPctText),
                        value = formatters.formatCurrency(jewelleryBreakdown.gstAmount, decimals = 2),
                        labelColor = secondaryText,
                        valueColor = primaryText
                    )
                }
                HorizontalDivider(color = subtleBorder, thickness = 1.dp)
                BreakdownLine(
                    label = stringResource(R.string.planner_total_budget_used),
                    value = formatters.formatCurrency(jewelleryBreakdown.totalPayable, decimals = 2),
                    labelColor = primaryText,
                    valueColor = goldAccent,
                    bold = true
                )
            }
        }
    }
}

@Composable
private fun coinDenomLabel(denom: CoinDenomination, formatters: LocaleFormatters): String {
    return if (denom.isKilogramLabel) {
        stringResource(R.string.unit_share_1kg)
    } else {
        val unitG = stringResource(R.string.unit_short_g)
        formatters.formatWeight(denom.grams, unitG, minDecimals = 0, maxDecimals = 1)
    }
}

@Composable
private fun localizedTierLabel(kind: JewelleryTierKind, metal: MetalType): String = when (kind) {
    JewelleryTierKind.LOW_PLAIN -> stringResource(
        if (metal == MetalType.GOLD) R.string.planner_tier_low_gold else R.string.planner_tier_low_silver
    )
    JewelleryTierKind.STANDARD -> stringResource(R.string.planner_tier_standard)
    JewelleryTierKind.DESIGNER -> stringResource(R.string.planner_tier_designer)
    JewelleryTierKind.ANTIQUE_TEMPLE -> stringResource(R.string.planner_tier_antique)
    JewelleryTierKind.YOUR_RATE -> stringResource(R.string.planner_tier_your_rate)
}

@Composable
private fun CoinCombinationCard(
    metal: MetalType,
    coinPlan: com.goldsilver.livecalc.util.CoinPlanResult,
    maxPurchasableGrams: BigDecimal,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val itemShape = remember { RoundedCornerShape(10.dp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.35f)), cardShape)
            .background(cardSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = emeraldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.planner_coin_combo_title),
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        val unitG = stringResource(R.string.unit_short_g)
        if (coinPlan.combinationItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(itemShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, subtleBorder), itemShape)
                    .padding(12.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.planner_below_smallest_coin_fmt,
                        formatters.formatWeight(maxPurchasableGrams, unitG, 2, 2),
                        coinDenomLabel(coinPlan.smallestDenomination, formatters)
                    ),
                    color = secondaryText,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        } else {
            val metalWord = stringResource(
                if (metal == MetalType.GOLD) R.string.planner_coin_label_gold
                else R.string.planner_coin_label_silver
            )
            val comboLabels = coinPlan.combinationItems.map { item ->
                val denomText = coinDenomLabel(item.denomination, formatters)
                if (item.count > 1) "${item.count} × $denomText" else denomText
            }
            val summaryFormula = stringResource(
                R.string.planner_combo_summary_fmt,
                comboLabels.joinToString(" + "),
                formatters.formatWeight(coinPlan.totalCoinGrams, unitG, 2, 2)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(itemShape)
                    .background(emeraldAccent.copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.30f)), itemShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = summaryFormula,
                    color = emeraldAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                coinPlan.combinationItems.forEach { item ->
                    val denomText = coinDenomLabel(item.denomination, formatters)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .background(recessedSurface)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(emeraldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.planner_coin_times_fmt, item.count),
                                    color = emeraldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = stringResource(R.string.planner_coin_count_item_fmt, denomText, metalWord),
                                color = primaryText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = formatters.formatCurrency(item.totalCost, decimals = 2),
                            color = secondaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            HorizontalDivider(color = subtleBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.planner_total_coin_cost),
                    color = secondaryText,
                    fontSize = 13.sp
                )
                Text(
                    text = formatters.formatCurrency(coinPlan.totalCoinCost, decimals = 2),
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.planner_remaining_cash),
                    color = secondaryText,
                    fontSize = 13.sp
                )
                Text(
                    text = formatters.formatCurrency(coinPlan.remainingCash, decimals = 2),
                    color = emeraldAccent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            coinPlan.alternativeUniformSplit?.let { alt ->
                Text(
                    text = stringResource(
                        R.string.planner_alt_split_fmt,
                        alt.count,
                        coinDenomLabel(alt.denomination, formatters),
                        formatters.formatWeight(alt.totalGrams, unitG, 2, 2),
                        formatters.formatCurrency(alt.totalCost, decimals = 2)
                    ),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(recessedSurface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun CoinUpgradeSuggestionsCard(
    coinPlan: com.goldsilver.livecalc.util.CoinPlanResult,
    includeGst: Boolean,
    taxConfig: TaxConfig,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val taxShort = taxShortLabel(taxConfig)
    val taxPctText = formatters.formatNumber(taxConfig.defaultPercent, minDecimals = 0, maxDecimals = 1)
    val taxTag = if (includeGst) {
        stringResource(R.string.planner_incl_tax_fmt, taxPctText, taxShort)
    } else {
        stringResource(R.string.planner_excl_tax_fmt, taxShort)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.28f)), cardShape)
            .background(cardSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.planner_upgrade_title),
                color = primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (coinPlan.upgradeSuggestions.isEmpty()) {
            Text(
                text = stringResource(R.string.planner_upgrade_max_reached),
                color = secondaryText,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        } else {
            coinPlan.upgradeSuggestions.forEach { suggestion ->
                val denomText = coinDenomLabel(suggestion.denomination, formatters)
                val extraFormatted = formatters.formatCurrency(suggestion.extraNeeded, decimals = 0)
                val fullPriceFormatted = formatters.formatCurrency(suggestion.totalCost, decimals = 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(recessedSurface)
                        .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.18f)), rowShape)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(goldAccent.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = denomText,
                            color = goldAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.planner_upgrade_add_fmt, extraFormatted, denomText),
                            color = secondaryText,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = stringResource(
                                R.string.planner_upgrade_coin_meta_fmt,
                                stringResource(R.string.planner_upgrade_coin_price_fmt, fullPriceFormatted),
                                taxTag
                            ),
                            color = mutedText,
                            fontSize = 11.5.sp,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JewelleryComparisonCard(
    result: PurchasePlanResult,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val rowShape = remember { RoundedCornerShape(12.dp) }
    val unitG = stringResource(R.string.unit_short_g)
    val metalWord = stringResource(if (result.metal == MetalType.GOLD) R.string.metal_gold else R.string.metal_silver)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.25f)), cardShape)
            .background(cardSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.planner_compare_mc_title),
            color = primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        result.jewelleryComparisons.forEach { tier ->
            val pctText = formatters.formatPercent(tier.makingChargePercent, decimals = 1)
            val tierName = localizedTierLabel(tier.tierKind, result.metal)
            val borderColor = when {
                tier.isBestValue -> emeraldAccent.copy(alpha = 0.45f)
                tier.isUserTier -> goldAccent.copy(alpha = 0.45f)
                else -> subtleBorder
            }
            val bgColor = when {
                tier.isBestValue -> emeraldAccent.copy(alpha = 0.08f)
                tier.isUserTier -> goldAccent.copy(alpha = 0.08f)
                else -> recessedSurface
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(bgColor)
                    .border(BorderStroke(1.dp, borderColor), rowShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.planner_tier_row_fmt, pctText, tierName),
                            color = primaryText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.planner_mc_amount_fmt,
                                formatters.formatCurrency(tier.makingChargeAmount, decimals = 2)
                            ),
                            color = mutedText,
                            fontSize = 11.5.sp,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }

                    Text(
                        text = formatters.formatWeight(tier.purchasableGrams, unitG, 2, 2),
                        color = if (tier.isBestValue) emeraldAccent else if (tier.isUserTier) goldAccent else primaryText,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                if (tier.isBestValue || tier.isUserTier) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (tier.isBestValue) {
                            val badgeText = if (result.bestValueExtraGrams > BigDecimal("0.005")) {
                                stringResource(
                                    R.string.planner_best_value_badge,
                                    formatters.formatNumber(result.bestValueExtraGrams, minDecimals = 2, maxDecimals = 2),
                                    metalWord
                                )
                            } else {
                                stringResource(R.string.planner_best_value_short)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(emeraldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    color = emeraldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        if (tier.isUserTier) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(goldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.planner_your_selection),
                                    color = goldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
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
private fun PlannerStickyContextBar(
    selectedMetal: MetalType,
    purchaseType: PlannerPurchaseType,
    selectedPurityCode: String,
    showPurityPill: Boolean,
    goldAccent: Color,
    silverAccent: Color,
    secondaryText: Color,
    subtleBorder: Color,
    stickyBg: Color,
    onToggleMetal: () -> Unit,
    onToggleType: () -> Unit,
    onCyclePurity: () -> Unit
) {
    val pillShape = remember { RoundedCornerShape(8.dp) }
    val activeAccent = if (selectedMetal == MetalType.GOLD) goldAccent else silverAccent
    val pillSurface = if (isSystemDarkThemeGlobal) Color(0xFF1E1D24) else stickyBg
    val metalPillBg = activeAccent.copy(alpha = 0.16f)
    val metalPillBorder = remember(activeAccent) { BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)) }
    val secondaryPillBorder = remember(subtleBorder) { BorderStroke(1.dp, subtleBorder) }
    val metalLabel = if (selectedMetal == MetalType.GOLD) {
        stringResource(R.string.metal_gold)
    } else {
        stringResource(R.string.metal_silver)
    }
    val typeLabel = if (purchaseType == PlannerPurchaseType.COIN) {
        stringResource(R.string.planner_type_coin)
    } else {
        stringResource(R.string.planner_type_jewellery)
    }
    val barInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(stickyBg)
            .clickable(
                interactionSource = barInteractionSource,
                indication = null
            ) {}
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pill 1: Metal Pill (tap toggles Gold <-> Silver)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(pillShape)
                    .background(metalPillBg)
                    .border(metalPillBorder, pillShape)
                    .clickable { onToggleMetal() }
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(activeAccent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = metalLabel,
                    color = activeAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Pill 2: Type Pill (tap toggles Coin <-> Jewellery)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(pillShape)
                    .background(pillSurface)
                    .border(secondaryPillBorder, pillShape)
                    .clickable { onToggleType() }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = typeLabel,
                    color = secondaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Reserved 3rd slot: fade-only Purity Pill so horizontal layout never reflows during scroll
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showPurityPill,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(120))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(pillShape)
                            .background(pillSurface)
                            .border(secondaryPillBorder, pillShape)
                            .clickable { onCyclePurity() }
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Autorenew,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = selectedPurityCode,
                            color = secondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = subtleBorder, thickness = 1.dp)
    }
}

@Composable
private fun PlannerSelectorChip(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    selectedAccent: Color,
    unselectedBg: Color,
    unselectedBorderColor: Color,
    unselectedTextColor: Color,
    chipShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(chipShape)
            .background(if (isSelected) selectedBg else unselectedBg)
            .border(
                border = BorderStroke(
                    width = if (isSelected) 1.2.dp else 1.dp,
                    color = if (isSelected) selectedAccent else unselectedBorderColor
                ),
                shape = chipShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) selectedAccent else unselectedTextColor,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GstComparisonChip(
    text: String,
    active: Boolean,
    activeAccent: Color,
    recessedSurface: Color,
    primaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) activeAccent.copy(alpha = 0.14f) else recessedSurface)
            .border(
                border = BorderStroke(1.dp, if (active) activeAccent.copy(alpha = 0.40f) else subtleBorder),
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) primaryText else mutedText,
            fontSize = 11.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun BreakdownLine(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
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
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 14.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

private fun sanitizePositiveNumericInput(raw: String, allowDecimals: Boolean): String {
    val filtered = buildString {
        var dotSeen = false
        for (ch in raw) {
            if (ch.isDigit()) {
                append(ch)
            } else if (allowDecimals && ch == '.' && !dotSeen) {
                append('.')
                dotSeen = true
            }
        }
    }
    if (allowDecimals) {
        val dotIndex = filtered.indexOf('.')
        if (dotIndex >= 0 && filtered.length - dotIndex - 1 > 2) {
            return filtered.substring(0, dotIndex + 3)
        }
    }
    return filtered.take(12)
}
