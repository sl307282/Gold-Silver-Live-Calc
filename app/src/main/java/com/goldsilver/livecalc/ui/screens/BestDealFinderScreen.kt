package com.goldsilver.livecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.ui.components.AmountInput
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.rememberAmountTransformation
import com.goldsilver.livecalc.ui.components.AmountTextField
import com.goldsilver.livecalc.ui.components.forAmountInput
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
import com.goldsilver.livecalc.ui.components.taxPercentLabel
import com.goldsilver.livecalc.ui.theme.AccentRed
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.DealFinderEngine
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MakingChargeType
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShopQuoteInput
import com.goldsilver.livecalc.util.ShopQuoteResult
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

private val DealCardShape = RoundedCornerShape(16.dp)
private val DealFieldShape = RoundedCornerShape(12.dp)
private val DealChipShape = RoundedCornerShape(10.dp)
private val DealTrackShape = RoundedCornerShape(10.dp)
private val DealSegmentShape = RoundedCornerShape(8.dp)
private val DealPillShape = RoundedCornerShape(50)

@Composable
fun BestDealFinderScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var selectedMetal by rememberSaveable { mutableStateOf(MetalType.GOLD) }
    var selectedPurityCode by rememberSaveable { mutableStateOf(DealFinderEngine.DEFAULT_GOLD_PURITY_CODE) }
    var lastDefaultTax by remember { mutableStateOf(taxConfig.defaultPercentText) }
    var shops by remember {
        val defPreset = DealFinderEngine.defaultPreset(MetalType.GOLD)
        mutableStateOf(
            listOf(
                ShopQuoteInput(
                    id = 1,
                    purityCode = defPreset.code,
                    finenessInput = defPreset.fineness.toString(),
                    makingChargeInput = "",
                    gstPercentInput = taxConfig.defaultPercentText
                )
            )
        )
    }
    var nextShopId by remember { mutableIntStateOf(2) }
    var customBudgetInput by remember { mutableStateOf<String?>(null) }
    var incompleteAttemptShopId by remember { mutableStateOf<Int?>(null) }
    val makingFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(taxConfig.defaultPercentText) {
        val nextTax = taxConfig.defaultPercentText
        if (nextTax != lastDefaultTax) {
            val prevTax = lastDefaultTax
            shops = shops.map { shop ->
                if (shop.gstPercentInput == prevTax) shop.copy(gstPercentInput = nextTax) else shop
            }
            lastDefaultTax = nextTax
        }
    }

    val baseSpotPerGram by remember {
        derivedStateOf {
            when (selectedMetal) {
                MetalType.GOLD -> displayPrices.gold24kPerGram.toDouble()
                MetalType.SILVER -> displayPrices.silver999PerGram.toDouble()
            }
        }
    }

    val livePurityRateFormatted by remember {
        derivedStateOf {
            val fineness = DealFinderEngine.presetsFor(selectedMetal)
                .firstOrNull { it.code == selectedPurityCode }?.fineness
                ?: DealFinderEngine.defaultPreset(selectedMetal).fineness
            val rate = DealFinderEngine.computeLiveRateForFineness(
                metal = selectedMetal,
                purityCode = selectedPurityCode,
                isCustomFineness = false,
                actualFineness = fineness,
                base999RatePerGram = baseSpotPerGram
            )
            if (rate > 0.0) BigDecimal.valueOf(rate).setScale(2, RoundingMode.HALF_UP).toPlainString() else ""
        }
    }

    val comparisonResult by remember {
        derivedStateOf {
            DealFinderEngine.compareShops(
                shops = shops,
                metal = selectedMetal,
                base999RatePerGram = baseSpotPerGram
            )
        }
    }

    val defaultBudgetFormatted by remember {
        derivedStateOf {
            val b = comparisonResult.defaultComparisonBudget
            if (b > 0.0) String.format(Locale.US, "%.2f", DealFinderEngine.round2(b)) else ""
        }
    }
    val effectiveBudgetText = customBudgetInput ?: defaultBudgetFormatted
    val sameBudgetComparison = remember(customBudgetInput, defaultBudgetFormatted, comparisonResult) {
        val targetBudget = effectiveBudgetText.trim().replace(",", "").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        DealFinderEngine.compareAtSameBudget(comparisonResult, targetBudget)
    }

    // Theme tokens matching our #131316 / #1C1B20 / #E5C158 / #10B981 dark-emerald palette
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF131316) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF141418) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val emeraldAccent = Color(0xFF10B981)
    val errorAccent = AccentRed
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val currencySymbol = formatters.currencySymbol.trim()

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 110f).coerceIn(0f, 1f)
            }
        }
    }

    val updateShop: (Int, (ShopQuoteInput) -> ShopQuoteInput) -> Unit = remember {
        { shopId, transform ->
            shops = shops.map { if (it.id == shopId) transform(it) else it }
        }
    }
    val removeShop: (Int) -> Unit = remember {
        { shopId ->
            makingFocusRequesters.remove(shopId)
            if (incompleteAttemptShopId == shopId) {
                incompleteAttemptShopId = null
            }
            shops = shops.filterNot { it.id == shopId }
        }
    }
    val onDoneKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val selectMetalPurity: (MetalType, String) -> Unit = remember(focusManager, keyboardController) {
        { metal, purity ->
            if (selectedMetal != metal || selectedPurityCode != purity) {
                selectedMetal = metal
                selectedPurityCode = purity
                val fineness = DealFinderEngine.presetsFor(metal)
                    .firstOrNull { it.code == purity }?.fineness
                    ?: DealFinderEngine.defaultPreset(metal).fineness
                shops = shops.map {
                    it.copy(
                        purityCode = purity,
                        isCustomFineness = false,
                        finenessInput = fineness.toString(),
                        rateOverrideInput = null,
                        isRateEditable = false
                    )
                }
                customBudgetInput = null
                incompleteAttemptShopId = null
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            val hairlineColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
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
                            contentDescription = stringResource(R.string.btn_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.title_best_deal_finder),
                        color = primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.18f * f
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
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Original Shared Metal & Purity Card at Top
            item(key = "metal_purity") {
                DealMetalAndPurityCard(
                    selectedMetal = selectedMetal,
                    selectedPurityCode = selectedPurityCode,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onSelectMetalPurity = selectMetalPurity
                )
            }

            // 2. Clean 4-Part Shop Quote Cards
            itemsIndexed(
                items = shops,
                key = { _, shop -> shop.id }
            ) { index, shopInput ->
                val quoteResult = comparisonResult.quotes[index]
                val isBestDeal = shopInput.id in comparisonResult.bestDealShopIds
                val isJointBestDeal = isBestDeal && comparisonResult.isOverallBestDealTie
                val isLowestBill = shopInput.id in comparisonResult.lowestBillShopIds
                val makingFocusRequester = remember(shopInput.id) {
                    makingFocusRequesters.getOrPut(shopInput.id) { FocusRequester() }
                }

                ShopQuoteCard(
                    shopIndex = index,
                    shopInput = shopInput,
                    quoteResult = quoteResult,
                    isBestDeal = isBestDeal,
                    isJointBestDeal = isJointBestDeal,
                    isLowestBill = isLowestBill,
                    highlightMissingMaking = incompleteAttemptShopId == shopInput.id && !quoteResult.isMakingChargeEntered,
                    makingFocusRequester = makingFocusRequester,
                    canRemove = index > 0 && shops.size > 1,
                    liveRateFormattedText = livePurityRateFormatted,
                    formatters = formatters,
                    taxConfig = taxConfig,
                    currencySymbol = currencySymbol,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    emeraldAccent = emeraldAccent,
                    errorAccent = errorAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onRemoveShop = removeShop,
                    onUpdateShop = updateShop,
                    onClearMakingError = {
                        if (incompleteAttemptShopId == shopInput.id) {
                            incompleteAttemptShopId = null
                        }
                    },
                    onDoneKeyboard = onDoneKeyboard
                )
            }

            // 3. Always-Bright + Add Another Shop Action Card (Validated on Tap)
            item(key = "add_shop") {
                val firstIncompleteQuote = comparisonResult.quotes.firstOrNull { !it.isValidQuote }
                val canAddAnotherShop = firstIncompleteQuote == null
                LaunchedEffect(canAddAnotherShop) {
                    if (canAddAnotherShop) {
                        incompleteAttemptShopId = null
                    }
                }

                if (shops.size < DealFinderEngine.MAX_SHOPS) {
                    val templateShop = shops.firstOrNull()
                    val defaultWeightForNewShop = templateShop?.weightInput?.takeIf {
                        (it.trim().replace(",", "").toDoubleOrNull() ?: 0.0) > 0.0
                    } ?: DealFinderEngine.DEFAULT_WEIGHT_INPUT
                    val activeFineness = DealFinderEngine.presetsFor(selectedMetal)
                        .firstOrNull { it.code == selectedPurityCode }?.fineness
                        ?: DealFinderEngine.defaultPreset(selectedMetal).fineness
                    val addCardBg = if (isSystemDarkThemeGlobal) Color(0xFF211E17) else cardSurface
                    val addCardBorder = remember { BorderStroke(1.dp, Color(0x55D4AF37)) }
                    val inlineWarningShop = incompleteAttemptShopId?.let { targetId ->
                        comparisonResult.quotes.firstOrNull { it.shopId == targetId && !it.isValidQuote }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(DealCardShape)
                                .background(addCardBg)
                                .border(addCardBorder, DealCardShape)
                                .clickable {
                                    if (canAddAnotherShop) {
                                        incompleteAttemptShopId = null
                                        val id = nextShopId
                                        nextShopId += 1
                                        val newShopIndex = shops.size + 1
                                        shops = shops + ShopQuoteInput(
                                            id = id,
                                            purityCode = selectedPurityCode,
                                            isCustomFineness = false,
                                            finenessInput = activeFineness.toString(),
                                            weightInput = defaultWeightForNewShop,
                                            makingChargeInput = "",
                                            gstPercentInput = taxConfig.defaultPercentText
                                        )
                                        coroutineScope.launch {
                                            yield()
                                            listState.animateScrollToItem(newShopIndex)
                                        }
                                    } else {
                                        incompleteAttemptShopId = firstIncompleteQuote!!.shopId
                                        val targetItemIdx = firstIncompleteQuote.displayIndex.coerceAtLeast(1)
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(targetItemIdx)
                                            if (!firstIncompleteQuote.isMakingChargeEntered) {
                                                makingFocusRequesters[firstIncompleteQuote.shopId]?.let { req ->
                                                    yield()
                                                    runCatching { req.requestFocus() }
                                                    keyboardController?.show()
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(goldAccent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = goldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.deal_add_another_shop),
                                    color = goldAccent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = stringResource(R.string.deal_add_another_shop_sub),
                                color = mutedText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (inlineWarningShop != null) {
                            val shopLabel = localizedDealShopName(inlineWarningShop)
                            val warningRes = if (!inlineWarningShop.isMakingChargeEntered) {
                                R.string.deal_fill_making_in_shop_fmt
                            } else {
                                R.string.deal_add_shop_complete_fields_fmt
                            }
                            Text(
                                text = stringResource(warningRes, shopLabel),
                                color = errorAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.deal_max_shops_reached),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 4. Upgraded Pure-Metal Comparison Results Section
            item(key = "results_section") {
                DealResultsSection(
                    comparison = comparisonResult,
                    budgetInput = effectiveBudgetText,
                    isBudgetCustom = customBudgetInput != null,
                    sameBudgetComparison = sameBudgetComparison,
                    onBudgetInputChange = { raw ->
                        customBudgetInput = sanitizeDecimal(raw)
                    },
                    onResetBudget = { customBudgetInput = null },
                    onDoneKeyboard = onDoneKeyboard,
                    formatters = formatters,
                    currencySymbol = currencySymbol,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    emeraldAccent = emeraldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun DealMetalAndPurityCard(
    selectedMetal: MetalType,
    selectedPurityCode: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onSelectMetalPurity: (MetalType, String) -> Unit
) {
    val goldChipOrder = remember { listOf("24K", "22K", "18K", "14K") }
    val silverChipOrder = remember { listOf("999", "925") }
    val goldPrefix = stringResource(R.string.metal_gold)

    val selectedBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)
    val unselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
    val unselectedBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
    val unselectedTextColor = if (isSystemDarkThemeGlobal) Color(0xFFC8C7D0) else secondaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DealCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), DealCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.verify_bill_purity_title),
            color = mutedText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )

        // Row 1: 4 Equal-Width Gold Purity Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            goldChipOrder.forEach { purity ->
                val isSelected = selectedMetal == MetalType.GOLD && selectedPurityCode == purity
                DealPurityChip(
                    label = "$goldPrefix $purity",
                    isSelected = isSelected,
                    selectedBg = selectedBg,
                    unselectedBg = unselectedBg,
                    goldAccent = goldAccent,
                    unselectedBorderColor = unselectedBorderColor,
                    unselectedTextColor = unselectedTextColor,
                    chipShape = DealChipShape,
                    onClick = { onSelectMetalPurity(MetalType.GOLD, purity) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 2: Silver Purity Chips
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
                DealPurityChip(
                    label = chipLabel,
                    isSelected = isSelected,
                    selectedBg = selectedBg,
                    unselectedBg = unselectedBg,
                    goldAccent = goldAccent,
                    unselectedBorderColor = unselectedBorderColor,
                    unselectedTextColor = unselectedTextColor,
                    chipShape = DealChipShape,
                    onClick = { onSelectMetalPurity(MetalType.SILVER, purity) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DealPurityChip(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    unselectedBg: Color,
    goldAccent: Color,
    unselectedBorderColor: Color,
    unselectedTextColor: Color,
    chipShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(chipShape)
            .background(if (isSelected) selectedBg else unselectedBg)
            .border(
                border = BorderStroke(
                    width = if (isSelected) 1.2.dp else 1.dp,
                    color = if (isSelected) goldAccent else unselectedBorderColor
                ),
                shape = chipShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) goldAccent else unselectedTextColor,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ShopQuoteCard(
    shopIndex: Int,
    shopInput: ShopQuoteInput,
    quoteResult: ShopQuoteResult,
    isBestDeal: Boolean,
    isJointBestDeal: Boolean,
    isLowestBill: Boolean,
    highlightMissingMaking: Boolean,
    makingFocusRequester: FocusRequester,
    canRemove: Boolean,
    liveRateFormattedText: String,
    formatters: LocaleFormatters,
    taxConfig: TaxConfig,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    errorAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onRemoveShop: (Int) -> Unit,
    onUpdateShop: (Int, (ShopQuoteInput) -> ShopQuoteInput) -> Unit,
    onClearMakingError: () -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val shopId = shopInput.id
    val cardBorder = if (isBestDeal) {
        BorderStroke(1.5.dp, emeraldAccent)
    } else {
        BorderStroke(1.dp, subtleBorder)
    }
    val inputBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
    val inputLabelColor = if (isSystemDarkThemeGlobal) Color(0xFFE5E4EA) else secondaryText
    val inputValueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DealCardShape)
            .background(cardSurface)
            .border(cardBorder, DealCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Card Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isBestDeal) emeraldAccent.copy(alpha = 0.16f)
                            else goldAccent.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = if (isBestDeal) emeraldAccent else goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.deal_shop_label_fmt, shopIndex + 1),
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isBestDeal) {
                    Box(
                        modifier = Modifier
                            .clip(DealPillShape)
                            .background(emeraldAccent.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f)), DealPillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isJointBestDeal) R.string.deal_joint_winner_singular
                                    else R.string.deal_best_deal_badge
                                ),
                                color = emeraldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else if (isLowestBill) {
                    Box(
                        modifier = Modifier
                            .clip(DealPillShape)
                            .background(goldAccent.copy(alpha = 0.14f))
                            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)), DealPillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.deal_lowest_bill_badge),
                            color = goldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                if (canRemove) {
                    IconButton(
                        onClick = { onRemoveShop(shopId) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.deal_remove_shop_cd),
                            tint = mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Optional Shop Name Field
        var isNameFocused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(DealFieldShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, if (isNameFocused) goldAccent else subtleBorder), DealFieldShape)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = shopInput.customName,
                onValueChange = { incoming ->
                    if (incoming.length <= 40) {
                        onUpdateShop(shopId) { it.copy(customName = incoming) }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                cursorBrush = SolidColor(goldAccent),
                textStyle = LocalTextStyle.current.copy(
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isNameFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    if (shopInput.customName.isEmpty()) {
                        Text(
                            text = stringResource(R.string.deal_shop_name_placeholder),
                            color = mutedText,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            )
        }

        // Row 1: Weight (g) & Rate (₹ / gram)
        val displayedRateText = shopInput.rateOverrideInput ?: liveRateFormattedText
        val isUsingLiveRate = shopInput.rateOverrideInput == null && liveRateFormattedText.isNotEmpty()
        var isWeightFocused by remember { mutableStateOf(false) }
        var isRateFocused by remember { mutableStateOf(false) }
        val rateFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        var rateFieldValue by remember(shopInput.id) {
            mutableStateOf(TextFieldValue(displayedRateText, TextRange(displayedRateText.length)))
        }
        LaunchedEffect(displayedRateText) {
            if (rateFieldValue.text != displayedRateText) {
                rateFieldValue = TextFieldValue(displayedRateText, TextRange(displayedRateText.length))
            }
        }
        LaunchedEffect(shopInput.isRateEditable, shopInput.rateEditFocusTrigger) {
            if (shopInput.isRateEditable && shopInput.rateEditFocusTrigger > 0) {
                rateFieldValue = rateFieldValue.copy(selection = TextRange(rateFieldValue.text.length))
                yield()
                rateFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(0.82f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.deal_weight_label),
                    color = inputLabelColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                NumericDealBox(
                    value = shopInput.weightInput,
                    onValueChange = { raw ->
                        onUpdateShop(shopId) { it.copy(weightInput = sanitizeDecimal(raw)) }
                    },
                    placeholder = formatters.formatNumber(10.0, 0, 0),
                    isFocused = isWeightFocused,
                    onFocusChange = { isWeightFocused = it },
                    fieldShape = DealFieldShape,
                    containerBg = inputBg,
                    goldAccent = goldAccent,
                    textColor = inputValueColor,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard
                )
            }

            Column(
                modifier = Modifier.weight(1.28f),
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
                                    .background(emeraldAccent)
                            )
                        }
                        Text(
                            text = stringResource(R.string.deal_rate_label, currencySymbol),
                            color = inputLabelColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (shopInput.rateOverrideInput != null) {
                        Text(
                            text = stringResource(R.string.planner_reset_short),
                            color = goldAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onUpdateShop(shopId) {
                                        it.copy(rateOverrideInput = null, isRateEditable = false)
                                    }
                                    onDoneKeyboard()
                                }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                val rateBorderColor = if (isRateFocused) goldAccent else goldAccent.copy(alpha = 0.38f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(DealFieldShape)
                        .background(inputBg)
                        .border(BorderStroke(1.2.dp, rateBorderColor), DealFieldShape),
                    contentAlignment = Alignment.CenterStart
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
                                rateFieldValue = AmountInput.edit(incoming, rateFieldValue)
                                onUpdateShop(shopId) { it.copy(rateOverrideInput = rateFieldValue.text) }
                            },
                            visualTransformation = rememberAmountTransformation(),
                            readOnly = !shopInput.isRateEditable,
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
                                fontSize = 15.5.sp,
                                fontFeatureSettings = "tnum"
                            ).forAmountInput(),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(rateFocusRequester)
                                .onFocusChanged { isRateFocused = it.isFocused },
                            decorationBox = { innerTextField ->
                                if (rateFieldValue.text.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        color = mutedText,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                innerTextField()
                            }
                        )
                        IconButton(
                            onClick = {
                                onUpdateShop(shopId) {
                                    it.copy(
                                        isRateEditable = true,
                                        rateEditFocusTrigger = it.rateEditFocusTrigger + 1
                                    )
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.deal_rate_label, currencySymbol),
                                tint = goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (!shopInput.isRateEditable) {
                        val interactionSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    onUpdateShop(shopId) {
                                        it.copy(
                                            isRateEditable = true,
                                            rateEditFocusTrigger = it.rateEditFocusTrigger + 1
                                        )
                                    }
                                }
                        )
                    }
                }
                AmountInWords(rateFieldValue.text)
            }
        }

        // Row 2: Making Charge + Inline (% | ₹ / g) Toggle + Quick Preset Chips
        var isMakingFocused by remember { mutableStateOf(false) }
        val isMakingPercent = shopInput.makingChargeType != MakingChargeType.PER_GRAM
        val trackBg = if (isSystemDarkThemeGlobal) Color(0xFF121216) else recessedSurface
        val trackBorder = BorderStroke(
            1.dp,
            if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.14f) else subtleBorder
        )
        val inactiveSegColor = if (isSystemDarkThemeGlobal) Color(0xFFD1D0D8) else secondaryText

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.deal_making_charge_label),
                color = inputLabelColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumericDealBox(
                    value = shopInput.makingChargeInput,
                    onValueChange = { raw ->
                        val sanitized = sanitizeDecimal(raw)
                        onUpdateShop(shopId) { it.copy(makingChargeInput = sanitized) }
                        val parsed = sanitized.trim().toDoubleOrNull()
                        if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
                            onClearMakingError()
                        }
                    },
                    placeholder = if (isMakingPercent) {
                        stringResource(R.string.deal_making_percent_placeholder)
                    } else {
                        stringResource(R.string.deal_making_per_gram_placeholder)
                    },
                    isFocused = isMakingFocused,
                    onFocusChange = { isMakingFocused = it },
                    fieldShape = DealFieldShape,
                    containerBg = inputBg,
                    goldAccent = goldAccent,
                    textColor = inputValueColor,
                    mutedText = mutedText,
                    errorBorderColor = if (highlightMissingMaking) errorAccent else null,
                    trailingUnit = if (isMakingPercent) {
                        stringResource(R.string.common_percent_sign)
                    } else {
                        stringResource(R.string.deal_making_per_gram_unit, currencySymbol)
                    },
                    onDoneKeyboard = onDoneKeyboard,
                    modifier = Modifier.weight(1f),
                    isAmount = !isMakingPercent,
                    inputModifier = Modifier.focusRequester(makingFocusRequester)
                )

                Row(
                    modifier = Modifier
                        .width(124.dp)
                        .height(48.dp)
                        .clip(DealTrackShape)
                        .background(trackBg)
                        .border(trackBorder, DealTrackShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DealSegmentPill(
                        label = stringResource(R.string.common_percent_sign),
                        selected = isMakingPercent,
                        activeBg = goldAccent,
                        activeText = Color(0xFF131316),
                        inactiveText = inactiveSegColor,
                        shape = DealSegmentShape,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = {
                            onUpdateShop(shopId) { current ->
                                if (current.makingChargeType == MakingChargeType.PERCENT) current
                                else current.copy(makingChargeType = MakingChargeType.PERCENT, makingChargeInput = "")
                            }
                        }
                    )
                    DealSegmentPill(
                        label = stringResource(R.string.deal_making_per_gram_unit, currencySymbol),
                        selected = !isMakingPercent,
                        activeBg = goldAccent,
                        activeText = Color(0xFF131316),
                        inactiveText = inactiveSegColor,
                        shape = DealSegmentShape,
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                        onClick = {
                            onUpdateShop(shopId) { current ->
                                if (current.makingChargeType == MakingChargeType.PER_GRAM) current
                                else current.copy(makingChargeType = MakingChargeType.PER_GRAM, makingChargeInput = "")
                            }
                        }
                    )
                }
            }
            if (!isMakingPercent) AmountInWords(shopInput.makingChargeInput)

            if (highlightMissingMaking) {
                Text(
                    text = stringResource(R.string.deal_fill_making_in_shop_fmt, localizedDealShopName(quoteResult)),
                    color = errorAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Dynamic Unit-Aware Quick-Select Chips
            val quickValues = remember(isMakingPercent) {
                if (isMakingPercent) listOf("0", "10", "12", "15") else listOf("0", "35", "40", "60")
            }
            val parsedMaking = remember(shopInput.makingChargeInput) {
                MetalCalculator.parseDecimalInput(shopInput.makingChargeInput)
            }
            val quickChipShape = remember { RoundedCornerShape(8.dp) }
            val quickSelectedBg = if (isSystemDarkThemeGlobal) Color(0xFF332A14) else goldAccent.copy(alpha = 0.16f)
            val quickSelectedBorder = if (isSystemDarkThemeGlobal) Color(0xFFF5C84C) else goldAccent
            val quickUnselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
            val quickUnselectedBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickValues.forEach { rawValue ->
                    val isChipActive = parsedMaking != null && parsedMaking.compareTo(BigDecimal(rawValue)) == 0
                    val chipLabel = if (isMakingPercent) "$rawValue%" else "$currencySymbol$rawValue"
                    Box(
                        modifier = Modifier
                            .clip(quickChipShape)
                            .background(if (isChipActive) quickSelectedBg else quickUnselectedBg)
                            .border(
                                BorderStroke(
                                    width = if (isChipActive) 1.2.dp else 1.dp,
                                    color = if (isChipActive) quickSelectedBorder else quickUnselectedBorder
                                ),
                                quickChipShape
                            )
                            .clickable {
                                onClearMakingError()
                                onUpdateShop(shopId) { it.copy(makingChargeInput = rawValue) }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipLabel,
                            color = if (isChipActive) quickSelectedBorder else secondaryText,
                            fontSize = 12.sp,
                            fontWeight = if (isChipActive) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Row 3: Other Charges (₹) & GST (%) Side-by-Side
        var isOtherFocused by remember { mutableStateOf(false) }
        var isGstFocused by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.deal_other_charges_label, currencySymbol),
                    color = inputLabelColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                NumericDealBox(
                    value = shopInput.otherChargesInput,
                    onValueChange = { raw ->
                        onUpdateShop(shopId) { it.copy(otherChargesInput = sanitizeDecimal(raw)) }
                    },
                    placeholder = "0",
                    isFocused = isOtherFocused,
                    onFocusChange = { isOtherFocused = it },
                    fieldShape = DealFieldShape,
                    containerBg = inputBg,
                    goldAccent = goldAccent,
                    textColor = inputValueColor,
                    mutedText = mutedText,
                    prefixText = currencySymbol,
                    isAmount = true,
                    onDoneKeyboard = onDoneKeyboard
                )
                AmountInWords(shopInput.otherChargesInput)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = taxPercentLabel(taxConfig),
                    color = inputLabelColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                NumericDealBox(
                    value = shopInput.gstPercentInput,
                    onValueChange = { raw ->
                        val sanitized = sanitizeDecimal(raw)
                        val numeric = sanitized.toDoubleOrNull() ?: 0.0
                        if (numeric <= 100.0) {
                            onUpdateShop(shopId) { it.copy(gstPercentInput = sanitized) }
                        }
                    },
                    placeholder = taxConfig.defaultPercentText,
                    isFocused = isGstFocused,
                    onFocusChange = { isGstFocused = it },
                    fieldShape = DealFieldShape,
                    containerBg = inputBg,
                    goldAccent = goldAccent,
                    textColor = inputValueColor,
                    mutedText = mutedText,
                    trailingUnit = stringResource(R.string.common_percent_sign),
                    onDoneKeyboard = onDoneKeyboard
                )
            }
        }

        // Card Footer: Hairline + Live Shop Final Bill
        HorizontalDivider(color = subtleBorder)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val taxPctFormatted = formatNumberDouble(formatters, quoteResult.gstPercent, minDecimals = 0, maxDecimals = 2)
            Text(
                text = "${stringResource(R.string.total_payable)} (${taxBreakdownLabel(taxConfig, taxPctFormatted)})",
                color = secondaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            if (quoteResult.isMakingChargeEntered) {
                Text(
                    text = formatCurrencyDouble(formatters, quoteResult.finalBill, decimals = 2),
                    color = when {
                        isBestDeal -> emeraldAccent
                        isLowestBill -> goldAccent
                        else -> primaryText
                    },
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            } else {
                Text(
                    text = stringResource(R.string.deal_enter_making_charge),
                    color = mutedText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NumericDealBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    fieldShape: RoundedCornerShape,
    containerBg: Color,
    goldAccent: Color,
    textColor: Color,
    mutedText: Color,
    onDoneKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    errorBorderColor: Color? = null,
    prefixText: String? = null,
    trailingUnit: String? = null,
    isAmount: Boolean = false
) {
    val borderColor = errorBorderColor ?: if (isFocused) goldAccent else goldAccent.copy(alpha = 0.34f)
    val borderWidth = if (errorBorderColor != null) 1.4.dp else 1.2.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(fieldShape)
            .background(containerBg)
            .border(BorderStroke(borderWidth, borderColor), fieldShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!prefixText.isNullOrEmpty()) {
                Text(
                    text = prefixText,
                    color = goldAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            AmountTextField(
                value = value,
                onValueChange = onValueChange,
                isAmount = isAmount,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                cursorBrush = SolidColor(goldAccent),
                textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFeatureSettings = "tnum"
                ),
                modifier = inputModifier
                    .weight(1f)
                    .onFocusChanged { onFocusChange(it.isFocused) },
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = mutedText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    innerTextField()
                }
            )
            if (!trailingUnit.isNullOrEmpty()) {
                Text(
                    text = trailingUnit,
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun DealSegmentPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeText: Color,
    inactiveText: Color,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) activeText else inactiveText,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun sanitizeDecimal(raw: String, maxDecimals: Int = 2): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (decimals < maxDecimals) {
                        sb.append(ch)
                        decimals++
                    }
                } else {
                    sb.append(ch)
                }
            }
            ch == '.' && !seenDot -> {
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                seenDot = true
            }
        }
    }
    return sb.toString()
}
