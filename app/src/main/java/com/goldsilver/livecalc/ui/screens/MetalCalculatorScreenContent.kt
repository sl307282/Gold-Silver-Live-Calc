package com.goldsilver.livecalc.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.CalculatorActionRow
import com.goldsilver.livecalc.ui.components.CalculatorBreakdownCard
import com.goldsilver.livecalc.ui.components.CalculatorInvalidInputBanner
import com.goldsilver.livecalc.ui.components.CalculatorMakingChargeSection
import com.goldsilver.livecalc.ui.components.CalculatorPurityCard
import com.goldsilver.livecalc.ui.components.CalculatorRateUsSection
import com.goldsilver.livecalc.ui.components.CalculatorTotalCard
import com.goldsilver.livecalc.ui.components.CurrencyNumberVisualTransformation
import com.goldsilver.livecalc.ui.components.LiveRateCard
import com.goldsilver.livecalc.ui.components.PurityChipOption
import com.goldsilver.livecalc.ui.components.StickyCalculatorRateBar
import com.goldsilver.livecalc.ui.components.UnitDropdown
import com.goldsilver.livecalc.ui.components.launchShareCalculation
import com.goldsilver.livecalc.ui.components.taxInfoMessage
import com.goldsilver.livecalc.ui.components.taxPercentLabel
import com.goldsilver.livecalc.ui.components.taxShortLabel
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.TaxConfig
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shared calculator screen implementation for both Gold and Silver.
 *
 * Uses one vertical scroll container with Purity and Live Rate as normal items inside the flow
 * (never overlapping input fields), pre-formatted immutable ViewModel state, and a single
 * choreographed Calculate/Reset Transition sequence after IME closure.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetalCalculatorScreenContent(
    viewModel: GoldSilverViewModel,
    metal: MetalType,
    title: String,
    accentColor: Color,
    puritySectionTitle: String,
    purityOptions: List<PurityChipOption>,
    purityChipMinHeight: Dp,
    purityFontSize: TextUnit,
    purityLineHeight: TextUnit,
    purityMaxLines: Int,
    totalBorderGradientColors: List<Color>,
    totalBackgroundGradientColors: List<Color>,
    totalBadgeTextColor: Color,
    totalValueColor: Color,
    totalSubtitleColor: Color,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val formatters = LocalLocaleFormatters.current
    val calcState by viewModel.getCalculatorStateFlow(metal).collectAsStateWithLifecycle()
    val taxConfig = remember(calcState.currency) { TaxConfig.forCurrency(calcState.currency) }
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    val rateRequester = remember { BringIntoViewRequester() }
    val weightRequester = remember { BringIntoViewRequester() }
    val makingRequester = remember { BringIntoViewRequester() }
    val gstRequester = remember { BringIntoViewRequester() }

    var showGstInfo by rememberSaveable { mutableStateOf(false) }

    // Choreographed reveal state (independent of ViewModel calculation so IME hides BEFORE animation starts)
    var showResultUi by remember { mutableStateOf(calcState.calculationResult != null) }
    var showRateUsAfterReveal by remember { mutableStateOf(calcState.calculationResult != null) }
    var lastStableResult by remember { mutableStateOf(calcState.calculationResult) }
    var isChoreographyRunning by remember { mutableStateOf(false) }

    // Monotonic, zero-recomposition 3-stage scroll-collapse state
    val headerPhasePx = with(density) { 8.dp.toPx() }
    val stickySlotDp = 36.dp
    val stickySlotPx = with(density) { stickySlotDp.toPx() }
    val defaultFullCardsPx = with(density) { 208.dp.toPx() }
    var savedCardsHeightPx by rememberSaveable { mutableIntStateOf(0) }
    val cardsHeightPx = if (savedCardsHeightPx > 0) savedCardsHeightPx.toFloat() else defaultFullCardsPx
    val travelPx = (cardsHeightPx - stickySlotPx).coerceAtLeast(1f)
    val totalRangePx = headerPhasePx + travelPx

    var collapseOffset by rememberSaveable {
        mutableFloatStateOf(if (calcState.calculationResult != null) totalRangePx else 0f)
    }
    var activeSnapJob by remember { mutableStateOf<Job?>(null) }

    val currentHeaderPhasePx by rememberUpdatedState(headerPhasePx)
    val currentTravelPx by rememberUpdatedState(travelPx)
    val currentTotalRangePx by rememberUpdatedState(totalRangePx)
    // Never lock collapse when results are visible; user can always scroll down to re-expand Purity & Live Rate
    val blockScrollCollapse by rememberUpdatedState(isChoreographyRunning || calcState.isEditingRate)

    LaunchedEffect(calcState.calculationResult) {
        val current = calcState.calculationResult
        if (current != null) {
            lastStableResult = current
        } else if (!isChoreographyRunning && showResultUi) {
            showRateUsAfterReveal = false
            showResultUi = false
            lastStableResult = null
            collapseOffset = 0f
        }
    }

    LaunchedEffect(Unit) {
        if (!showResultUi) {
            collapseOffset = 0f
            scrollState.scrollTo(0)
        }
    }

    val resultTransition = updateTransition(targetState = showResultUi, label = "calculatorReveal")
    val inlineCardsFullTransition = updateTransition(targetState = false, label = "inlineCardsFull")

    val rawPerGramUnit = stringResource(R.string.per_gram_unit).trim().trimStart('/').trim()
    val unitStr = if (rawPerGramUnit.isNotEmpty()) "/ $rawPerGramUnit" else "/ gram"
    val rateWithSymbolText = remember(calcState.currency, calcState.currencySymbol, calcState.displayedRateNumber, formatters) {
        val rawRate = if (calcState.currency == "AED") {
            "${calcState.currencySymbol} ${calcState.displayedRateNumber}"
        } else {
            "${calcState.currencySymbol}${calcState.displayedRateNumber}"
        }
        formatters.isolateLtrIfRtl(rawRate)
    }

    // Threshold booleans only -> compose only at the exact threshold crossing (0 recompositions per scroll pixel)
    val isHeaderCompact by remember(headerPhasePx) {
        derivedStateOf { collapseOffset >= headerPhasePx }
    }
    val isRateCollapsed by remember(headerPhasePx, stickySlotPx, defaultFullCardsPx) {
        derivedStateOf {
            val activeCardsPx = if (savedCardsHeightPx > 0) savedCardsHeightPx.toFloat() else defaultFullCardsPx
            val activeTravel = (activeCardsPx - stickySlotPx).coerceAtLeast(1f)
            val progress = ((collapseOffset - headerPhasePx) / activeTravel).coerceIn(0f, 1f)
            progress >= 0.80f
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (blockScrollCollapse) return Offset.Zero
                val delta = available.y
                if (kotlin.math.abs(delta) > 0.5f) {
                    activeSnapJob?.cancel()
                    activeSnapJob = null
                }
                val maxPx = currentTotalRangePx
                if (delta < 0f && collapseOffset < maxPx) {
                    val prev = collapseOffset
                    val next = (prev - delta).coerceIn(0f, maxPx)
                    val consumed = prev - next
                    collapseOffset = next
                    return Offset(0f, consumed)
                }
                if (delta > 0f && scrollState.value == 0 && collapseOffset > 0f) {
                    val prev = collapseOffset
                    val next = (prev - delta).coerceIn(0f, maxPx)
                    val consumed = prev - next
                    collapseOffset = next
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (blockScrollCollapse) return Offset.Zero
                val delta = available.y
                if (delta > 0f && scrollState.value == 0 && collapseOffset > 0f) {
                    val maxPx = currentTotalRangePx
                    val prev = collapseOffset
                    val next = (prev - delta).coerceIn(0f, maxPx)
                    val consumedY = prev - next
                    collapseOffset = next
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (blockScrollCollapse) return Velocity.Zero
                val hPx = currentHeaderPhasePx
                val maxPx = currentTotalRangePx
                val current = collapseOffset
                if (current > 0f && current < maxPx) {
                    val midpoint = hPx + (maxPx - hPx) * 0.5f
                    val target = when {
                        available.y < -250f -> maxPx
                        available.y > 250f -> 0f
                        current >= midpoint -> maxPx
                        else -> 0f
                    }
                    val anim = Animatable(current)
                    anim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) {
                        collapseOffset = value
                    }
                }
                return super.onPostFling(consumed, available)
            }
        }
    }

    val onPuritySelected = remember(viewModel, metal) {
        { purity: String ->
            focusManager.clearFocus()
            viewModel.updateCalculatorPurity(metal, purity)
        }
    }
    val onResetRateToLive = remember(viewModel, metal) {
        {
            focusManager.clearFocus()
            viewModel.resetCalculatorToLiveRate(metal)
        }
    }
    val onEditRateClick = remember(viewModel, metal) {
        {
            viewModel.startEditingCalculatorRate(metal)
        }
    }
    val onCustomRateChange = remember(viewModel, metal) {
        { input: String ->
            val curr = viewModel.getCalculatorStateFlow(metal).value.currency
            viewModel.updateCalculatorCustomRateInput(
                metal,
                CurrencyFormatter.formatInput(input, curr)
            )
        }
    }
    val onConfirmRateEdit = remember(viewModel, metal) {
        {
            focusManager.clearFocus()
            viewModel.confirmCalculatorRateEdit(metal)
        }
    }
    val onWeightChange = remember(viewModel, metal) {
        { newValue: String ->
            if (newValue.length <= 10 && newValue.count { it == '.' } <= 1 && !newValue.contains('-')) {
                viewModel.updateCalculatorWeight(metal, newValue)
            }
        }
    }
    val onUnitSelected = remember(viewModel, metal) {
        { unitKey: String ->
            viewModel.updateCalculatorUnit(metal, unitKey)
        }
    }
    val onMakingChargeChange = remember(viewModel, metal) {
        { input: String ->
            viewModel.updateCalculatorMakingCharge(metal, input)
        }
    }
    val onChargeTypeChange = remember(viewModel, metal) {
        { isPct: Boolean ->
            viewModel.updateCalculatorChargeType(metal, isPct)
        }
    }
    val onGstChange = remember(viewModel, metal) {
        { newValue: String ->
            if (newValue.length <= 6 && newValue.count { it == '.' } <= 1 && !newValue.contains('-')) {
                val num = newValue.toDoubleOrNull()
                if (newValue.isEmpty() || (num != null && num <= 50.0)) {
                    viewModel.updateCalculatorGst(metal, newValue)
                }
            }
        }
    }

    val onCalculateClick = remember(viewModel, metal, context) {
        {
            if (!isChoreographyRunning) {
                activeSnapJob?.cancel()
                activeSnapJob = null
                coroutineScope.launch {
                    isChoreographyRunning = true
                    try {
                        // Step 1 (0 ms): validate inputs, clear focus & hide keyboard
                        if (!viewModel.validateCalculatorInputs(metal)) {
                            Toast.makeText(context, context.getString(R.string.error_enter_weight), Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()

                        // Step 2 (off main thread) & Step 3 (await IME close <= 250ms BEFORE starting animations)
                        val calculationJob = async(Dispatchers.Default) {
                            viewModel.computeCalculationOffMain(metal)
                        }
                        withTimeoutOrNull(250L) {
                            snapshotFlow { imeInsets.getBottom(density) }
                                .first { it == 0 }
                        }

                        val computed = calculationJob.await()
                        if (computed == null) {
                            Toast.makeText(context, context.getString(R.string.error_enter_weight), Toast.LENGTH_SHORT).show()
                            return@launch
                        }

                        // Step 2 (publish ONE immutable UI state object without firing live debounce)
                        viewModel.publishCalculatedResult(metal, computed)

                        // Step 4: Smoothly complete sequential collapse (header -> inline cards -> header rate)
                        // alongside Breakdown/Total reveal so inline cards & header rate never overlap.
                        showRateUsAfterReveal = false
                        showResultUi = true

                        val collapseRevealJob = coroutineScope.launch {
                            val target = currentTotalRangePx
                            if (collapseOffset < target) {
                                val anim = Animatable(collapseOffset)
                                anim.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                ) {
                                    collapseOffset = value
                                }
                            } else {
                                collapseOffset = target
                            }
                        }
                        activeSnapJob = collapseRevealJob

                        snapshotFlow {
                            resultTransition.currentState && !resultTransition.isRunning
                        }.first { it }
                        collapseRevealJob.join()
                        activeSnapJob = null
                        withFrameNanos { }

                        // Step 5: smooth scroll after transition & layout settle so Total & buttons are visible
                        val targetScroll = scrollState.maxValue
                        if (targetScroll > scrollState.value) {
                            scrollState.animateScrollTo(
                                value = targetScroll,
                                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                            )
                        }

                        // Step 6: fade in Rate Us / Thanks prompt after scroll completes
                        showRateUsAfterReveal = true
                    } finally {
                        activeSnapJob = null
                        isChoreographyRunning = false
                    }
                }
            }
        }
    }

    val onResetClick = remember(viewModel, metal) {
        {
            if (!isChoreographyRunning) {
                activeSnapJob?.cancel()
                activeSnapJob = null
                coroutineScope.launch {
                    isChoreographyRunning = true
                    try {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()

                        withTimeoutOrNull(250L) {
                            snapshotFlow { imeInsets.getBottom(density) }
                                .first { it == 0 }
                        }

                        showRateUsAfterReveal = false
                        val maxPx = currentTotalRangePx
                        collapseOffset = collapseOffset.coerceIn(0f, maxPx)

                        // Step A: Hide sticky rate bar FIRST before expanding inline cards, while returning to top
                        val hideThreshold = currentHeaderPhasePx + currentTravelPx * 0.79f
                        val hideHeaderRateJob = coroutineScope.launch {
                            if (collapseOffset > hideThreshold) {
                                val anim = Animatable(collapseOffset)
                                anim.animateTo(
                                    targetValue = hideThreshold,
                                    animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
                                ) {
                                    collapseOffset = value
                                }
                            }
                        }
                        activeSnapJob = hideHeaderRateJob

                        if (showResultUi) {
                            showResultUi = false
                        }
                        if (scrollState.value > 0) {
                            scrollState.animateScrollTo(
                                value = 0,
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                            )
                        }
                        hideHeaderRateJob.join()
                        if (resultTransition.currentState || resultTransition.isRunning) {
                            snapshotFlow {
                                !resultTransition.currentState && !resultTransition.isRunning
                            }.first { it }
                        }
                        withFrameNanos { }

                        // Step B: Reset inputs & default purity (22K / 999) while neither rate view is visible
                        viewModel.resetCalculator(metal)
                        lastStableResult = null

                        // Step C: Expand fresh inline Live Rate + Purity cards, then restore header height
                        if (collapseOffset > 0f) {
                            val expandJob = coroutineScope.launch {
                                val anim = Animatable(collapseOffset)
                                anim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                                ) {
                                    collapseOffset = value
                                }
                            }
                            activeSnapJob = expandJob
                            expandJob.join()
                        }
                    } finally {
                        activeSnapJob = null
                        isChoreographyRunning = false
                    }
                }
            }
        }
    }

    var isSharing by remember { mutableStateOf(false) }
    val onShareClick = remember(viewModel, metal) {
        {
            if (!isSharing) {
                focusManager.clearFocus(force = true)
                val shareResult = viewModel.resolveShareCalculation(metal)
                if (shareResult == null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.enter_valid_values_to_update),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    coroutineScope.launch {
                        isSharing = true
                        try {
                            launchShareCalculation(context, shareResult, formatters)
                        } finally {
                            isSharing = false
                        }
                    }
                }
            }
        }
    }

    val onRateClick = remember(viewModel) {
        {
            RateAppHelper.openPlayStoreRating(context)
            viewModel.markRateClicked()
        }
    }

    if (showGstInfo) {
        val taxShort = taxShortLabel(taxConfig)
        val taxInfoBody = taxInfoMessage(taxConfig, metal)
        AlertDialog(
            onDismissRequest = { showGstInfo = false },
            title = { Text(stringResource(R.string.tax_info_title, taxShort), color = accentColor, fontWeight = FontWeight.Bold) },
            text = { Text(taxInfoBody, color = TextPrimary) },
            confirmButton = {
                TextButton(onClick = { showGstInfo = false }) {
                    Text(stringResource(R.string.btn_done), color = accentColor, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkSurface
        )
    }

    val onHeaderRateClick = remember(coroutineScope, scrollState) {
        {
            if (!isChoreographyRunning) {
                activeSnapJob?.cancel()
                activeSnapJob = coroutineScope.launch {
                    try {
                        if (scrollState.value > 0) {
                            scrollState.animateScrollTo(
                                0,
                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                            )
                        }
                        if (collapseOffset > 0f) {
                            val anim = Animatable(collapseOffset)
                            anim.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                            ) {
                                collapseOffset = value
                            }
                        }
                    } finally {
                        activeSnapJob = null
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
            .imePadding()
            .nestedScroll(nestedScrollConnection)
    ) {
        // Stage 1: Upper header shrinks once at threshold using GPU scale (zero text re-shaping)
        CalculatorHeaderTitleBar(
            title = title,
            accentColor = accentColor,
            isHeaderCompact = isHeaderCompact,
            onBack = onBack
        )

        // Stage 2 & 3: Monotonic GPU/layout header collapse (cards fade & unplace; sticky bar fades in strictly after)
        CollapsibleRateHeaderSection(
            collapseOffsetProvider = { collapseOffset },
            headerPhasePx = headerPhasePx,
            stickySlotPx = stickySlotPx,
            isRateCollapsed = isRateCollapsed,
            onMeasuredCardsHeight = { measuredHeight ->
                if (savedCardsHeightPx != measuredHeight) {
                    savedCardsHeightPx = measuredHeight
                }
            },
            purityCard = {
                CalculatorPurityCard(
                    title = puritySectionTitle,
                    options = purityOptions,
                    selectedPurity = calcState.selectedPurity,
                    accentColor = accentColor,
                    collapseTransition = inlineCardsFullTransition,
                    onPuritySelected = onPuritySelected,
                    fullChipMinHeight = purityChipMinHeight,
                    fullFontSize = purityFontSize,
                    fullLineHeight = purityLineHeight,
                    maxFullLines = purityMaxLines
                )
            },
            liveRateCard = {
                LiveRateCard(
                    label = if (calcState.isCustomRate) {
                        stringResource(R.string.custom_rate_label, calcState.selectedPurity)
                    } else {
                        stringResource(R.string.live_rate_label, calcState.selectedPurity)
                    },
                    price = calcState.displayedRateNumber,
                    unit = "${calcState.currency} $unitStr",
                    accentColor = accentColor,
                    isCustom = calcState.isCustomRate,
                    onResetToLive = onResetRateToLive,
                    isEditingRate = calcState.isEditingRate,
                    onEditClick = onEditRateClick,
                    customRateInput = calcState.customRateInput,
                    onCustomRateChange = onCustomRateChange,
                    onConfirmEdit = onConfirmRateEdit,
                    rateRequester = rateRequester,
                    currency = calcState.currency,
                    currencySymbol = calcState.currencySymbol,
                    compactUnit = unitStr,
                    compactTransition = inlineCardsFullTransition
                )
            },
            stickyBar = { stickyEnabled ->
                StickyCalculatorRateBar(
                    purity = calcState.selectedPurity,
                    rateWithSymbol = rateWithSymbolText,
                    unitSuffix = " $unitStr",
                    accentColor = accentColor,
                    isGold = metal == MetalType.GOLD,
                    isCustom = calcState.isCustomRate,
                    enabled = stickyEnabled,
                    onClick = onHeaderRateClick
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        val dividerColor = if (isSystemDarkThemeGlobal) {
            Color.White.copy(alpha = 0.08f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }
        val showDivider by remember {
            derivedStateOf {
                isHeaderCompact || scrollState.value > 0
            }
        }
        val animatedDividerColor by animateColorAsState(
            targetValue = if (showDivider) dividerColor else Color.Transparent,
            animationSpec = tween(durationMillis = 200),
            label = "calcHeaderDividerColor"
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = animatedDividerColor
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("calc_scroll_container")
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3. Input Fields Card (Weight, Unit, Making Charge, GST)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val fontScale = LocalDensity.current.fontScale
                        val isStacked = maxWidth < 312.dp || fontScale > 1.3f

                        if (isStacked) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WeightInputField(
                                    weightInput = calcState.weightInput,
                                    accentColor = accentColor,
                                    weightRequester = weightRequester,
                                    onWeightChange = onWeightChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                )
                                UnitDropdown(
                                    selectedUnit = calcState.selectedUnit,
                                    onUnitSelected = onUnitSelected,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                WeightInputField(
                                    weightInput = calcState.weightInput,
                                    accentColor = accentColor,
                                    weightRequester = weightRequester,
                                    onWeightChange = onWeightChange,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                )
                                UnitDropdown(
                                    selectedUnit = calcState.selectedUnit,
                                    onUnitSelected = onUnitSelected,
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 150.dp)
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                )
                            }
                        }
                    }

                    CalculatorMakingChargeSection(
                        makingChargeInput = calcState.makingChargeInput,
                        isPercentageCharge = calcState.isPercentageCharge,
                        selectedUnitKey = calcState.selectedUnit,
                        makingPreviewRate = calcState.makingPreviewRate,
                        makingPreviewWeight = calcState.makingPreviewWeight,
                        makingPreviewTotal = calcState.makingPreviewTotal,
                        currency = calcState.currency,
                        currencySymbol = calcState.currencySymbol,
                        accentColor = accentColor,
                        makingRequester = makingRequester,
                        onMakingChargeChange = onMakingChargeChange,
                        onChargeTypeChange = onChargeTypeChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = calcState.gstInput,
                            onValueChange = onGstChange,
                            label = { Text(taxPercentLabel(taxConfig), lineHeight = 18.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                focusedLabelColor = accentColor,
                                unfocusedBorderColor = Color.Gray,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .bringIntoViewRequester(gstRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        coroutineScope.launch {
                                            gstRequester.bringIntoView()
                                        }
                                    }
                                },
                            singleLine = true
                        )
                        IconButton(onClick = { showGstInfo = true }) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(R.string.cd_gst_info),
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 4. Breakdown & Total Cards (ONE synchronized 300ms transition)
            val displayedResult = calcState.calculationResult ?: lastStableResult
            resultTransition.AnimatedVisibility(
                visible = { it && displayedResult != null },
                enter = fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(300, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(300, easing = FastOutSlowInEasing)) +
                    shrinkVertically(tween(300, easing = FastOutSlowInEasing))
            ) {
                if (displayedResult != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_total_payable"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CalculatorInvalidInputBanner(
                            visible = calcState.isInputInvalid,
                            accentColor = accentColor
                        )

                        CalculatorBreakdownCard(
                            result = displayedResult,
                            breakdownTitle = stringResource(R.string.price_breakdown),
                            accentColor = accentColor,
                            isInputInvalid = calcState.isInputInvalid
                        )

                        CalculatorTotalCard(
                            totalPayable = displayedResult.totalPayable,
                            formattedTotal = displayedResult.formattedTotalPayable,
                            currency = displayedResult.currency,
                            totalPayableLabel = stringResource(R.string.total_payable),
                            accentColor = accentColor,
                            borderGradientColors = totalBorderGradientColors,
                            backgroundGradientColors = totalBackgroundGradientColors,
                            badgeTextColor = totalBadgeTextColor,
                            totalValueColor = totalValueColor,
                            subtitleColor = totalSubtitleColor,
                            isInputInvalid = calcState.isInputInvalid,
                            showAutoUpdatedBadge = calcState.showAutoUpdatedBadge,
                            isAutoUpdate = calcState.isAutoUpdateResult
                        )
                    }
                }
            }

            // 5 & 6. Fixed-height Action Row + Rate Us prompt (faded in in Step 6)
            Column(modifier = Modifier.fillMaxWidth()) {
                CalculatorActionRow(
                    actionTransition = resultTransition,
                    isShareEnabled = !calcState.isInputInvalid,
                    accentColor = accentColor,
                    resetLabel = stringResource(R.string.btn_reset),
                    calculateLabel = stringResource(R.string.btn_calculate),
                    onResetClick = onResetClick,
                    onCalculateClick = onCalculateClick,
                    onShareClick = onShareClick
                )

                CalculatorRateUsSection(
                    visible = showRateUsAfterReveal,
                    hasClickedRate = hasClickedRate,
                    onRateClick = onRateClick
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeightInputField(
    weightInput: String,
    accentColor: Color,
    weightRequester: BringIntoViewRequester,
    onWeightChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val formatters = LocalLocaleFormatters.current
    val weightVisualTransformation = remember(formatters) { CurrencyNumberVisualTransformation(formatters) }
    OutlinedTextField(
        value = weightInput,
        onValueChange = onWeightChange,
        visualTransformation = weightVisualTransformation,
        label = { Text(stringResource(R.string.weight_label), lineHeight = 18.sp) },
        placeholder = {
            Text(
                text = stringResource(R.string.enter_weight),
                color = TextSecondary.copy(alpha = 0.5f),
                lineHeight = 20.sp
            )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = LocalTextStyle.current.copy(
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            focusedLabelColor = accentColor,
            unfocusedBorderColor = Color.Gray,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .testTag("input_weight")
            .bringIntoViewRequester(weightRequester)
            .onFocusChanged {
                if (it.isFocused) {
                    coroutineScope.launch {
                        weightRequester.bringIntoView()
                    }
                }
            },
        singleLine = true
    )
}

@Composable
private fun CalculatorHeaderTitleBar(
    title: String,
    accentColor: Color,
    isHeaderCompact: Boolean,
    onBack: () -> Unit
) {
    val topBarHeight by animateDpAsState(
        targetValue = if (isHeaderCompact) 48.dp else 56.dp,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "calcTopBarHeight"
    )
    val titleScale by animateFloatAsState(
        targetValue = if (isHeaderCompact) 0.82f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "calcTitleScale"
    )
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pivotX = if (isRtl) 1f else 0f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground)
            .statusBarsPadding()
            .height(topBarHeight),
        color = DarkBackground
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = title,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = titleScale
                        scaleY = titleScale
                        transformOrigin = TransformOrigin(pivotX, 0.5f)
                    }
            )
        }
    }
}

/**
 * Scroll-driven header container above the scrollable form.
 * Defers [collapseOffsetProvider] reads strictly to the layout/graphicsLayer pass so the child
 * PurityCard, LiveRateCard, and StickyCalculatorRateBar never recompose on scroll ticks,
 * and shrinks height monotonically down to [stickySlotPx] with zero reverse bounce.
 */
@Composable
private fun CollapsibleRateHeaderSection(
    collapseOffsetProvider: () -> Float,
    headerPhasePx: Float,
    stickySlotPx: Float,
    isRateCollapsed: Boolean,
    onMeasuredCardsHeight: (Int) -> Unit,
    purityCard: @Composable () -> Unit,
    liveRateCard: @Composable () -> Unit,
    stickyBar: @Composable (enabled: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (size.height > 0) {
                            onMeasuredCardsHeight(size.height)
                        }
                    }
            ) {
                purityCard()
                Spacer(modifier = Modifier.height(12.dp))
                liveRateCard()
            }
            stickyBar(isRateCollapsed)
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val cardsPlaceable = measurables[0].measure(childConstraints)
        val stickyPlaceable = measurables[1].measure(childConstraints)

        val fullCardsH = cardsPlaceable.height
        val stickyH = if (stickyPlaceable.height > 0) stickyPlaceable.height else stickySlotPx.roundToInt()
        val travel = (fullCardsH - stickyH).coerceAtLeast(1)
        val raw = (collapseOffsetProvider() - headerPhasePx).coerceIn(0f, travel.toFloat())
        val currentHeight = (fullCardsH - raw).roundToInt().coerceIn(stickyH.coerceAtMost(fullCardsH), fullCardsH)

        layout(cardsPlaceable.width, currentHeight) {
            val p = (raw / travel.toFloat()).coerceIn(0f, 1f)
            if (p < 0.78f) {
                val cardsAlpha = (1f - p / 0.78f).coerceIn(0f, 1f)
                val cardsScaleY = 1f - 0.05f * p
                cardsPlaceable.placeRelativeWithLayer(0, currentHeight - fullCardsH) {
                    alpha = cardsAlpha
                    scaleY = cardsScaleY
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
            }
            if (p >= 0.80f) {
                val stickyAlpha = ((p - 0.80f) / 0.20f).coerceIn(0f, 1f)
                stickyPlaceable.placeRelativeWithLayer(0, 0) {
                    alpha = stickyAlpha
                }
            }
        }
    }
}
