package com.goldsilver.livecalc.ui.screens

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.AmountTextField
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.AnimatedGramsText
import com.goldsilver.livecalc.ui.components.AnimatedRupeeText
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.rememberAnimatedDouble
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
import com.goldsilver.livecalc.ui.components.taxShortLabel
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.ComparisonWinner
import com.goldsilver.livecalc.util.CurrencyPresets
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.PhysicalDigitalComparisonInput
import com.goldsilver.livecalc.util.PhysicalDigitalComparisonResult
import com.goldsilver.livecalc.util.PhysicalDigitalGoldEngine
import com.goldsilver.livecalc.util.PhysicalDigitalInsightKind
import com.goldsilver.livecalc.util.PhysicalGoldOption
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.TaxConfig
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

private val PvdCardShape = RoundedCornerShape(16.dp)
private val PvdInnerCardShape = RoundedCornerShape(14.dp)
private val PvdFieldShape = RoundedCornerShape(12.dp)
private val PvdChipShape = RoundedCornerShape(10.dp)
private val PvdPillShape = RoundedCornerShape(50)

@Composable
fun PhysicalVsDigitalGoldScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current
    val context = LocalContext.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val currencyPresets = remember(currency) { CurrencyPresets.forCurrency(currency) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var lastDefaultInvestment by remember {
        mutableStateOf(currencyPresets.plannerDefaultBudget.stripTrailingZeros().toPlainString())
    }
    var investmentInput by rememberSaveable {
        mutableStateOf(currencyPresets.plannerDefaultBudget.stripTrailingZeros().toPlainString())
    }
    LaunchedEffect(currency) {
        val nextDefault = currencyPresets.plannerDefaultBudget.stripTrailingZeros().toPlainString()
        if (nextDefault != lastDefaultInvestment) {
            if (investmentInput == lastDefaultInvestment) {
                investmentInput = nextDefault
            }
            lastDefaultInvestment = nextDefault
        }
    }

    var customRateInput by rememberSaveable { mutableStateOf<String?>(null) }
    var isRateEditable by rememberSaveable { mutableStateOf(false) }

    var physicalOption by rememberSaveable { mutableStateOf(PhysicalGoldOption.COIN_BAR_24K) }
    var physicalMakingInput by rememberSaveable { mutableStateOf("2") }
    var physicalLockerInput by rememberSaveable { mutableStateOf("0") }
    var physicalResaleInput by rememberSaveable { mutableStateOf("2") }

    var digitalSpreadInput by rememberSaveable { mutableStateOf("3") }
    var digitalVaultInput by rememberSaveable { mutableStateOf("0") }

    var holdingYears by rememberSaveable { mutableIntStateOf(5) }
    var expectedReturnInput by rememberSaveable { mutableStateOf("9") }

    val live24kPerGram = displayPrices.gold24kPerGram
    val live24kRateFormatted = remember(live24kPerGram) {
        if (live24kPerGram > BigDecimal.ZERO) {
            live24kPerGram.setScale(2, RoundingMode.HALF_UP).toPlainString()
        } else {
            ""
        }
    }
    val effectiveRateText = customRateInput ?: live24kRateFormatted

    val comparisonResult by remember(
        investmentInput,
        effectiveRateText,
        physicalOption,
        physicalMakingInput,
        physicalLockerInput,
        physicalResaleInput,
        digitalSpreadInput,
        digitalVaultInput,
        holdingYears,
        expectedReturnInput,
        taxConfig.defaultPercent
    ) {
        derivedStateOf {
            val invBd = parseCleanDecimal(investmentInput)
            val rateBd = parseCleanDecimal(effectiveRateText)
            val makingBd = parseCleanDecimal(physicalMakingInput)
            val lockerBd = parseCleanDecimal(physicalLockerInput)
            val resaleBd = parseCleanDecimal(physicalResaleInput)
            val spreadBd = parseCleanDecimal(digitalSpreadInput)
            val vaultBd = parseCleanDecimal(digitalVaultInput)
            val returnBd = parseCleanDecimal(expectedReturnInput)

            PhysicalDigitalGoldEngine.compare(
                PhysicalDigitalComparisonInput(
                    investmentAmount = invBd,
                    live24kRatePerGram = rateBd,
                    physicalOption = physicalOption,
                    physicalMakingChargePercent = makingBd,
                    physicalAnnualLockerFee = lockerBd,
                    physicalResaleDeductionPercent = resaleBd,
                    digitalBuySellSpreadPercent = spreadBd,
                    digitalAnnualVaultFeePercent = vaultBd,
                    holdingPeriodYears = holdingYears,
                    expectedAnnualReturnPercent = returnBd,
                    gstPercent = taxConfig.defaultPercent
                )
            )
        }
    }

    // Exact app theme tokens (#111114 / #131316 surface, #1F2125 cards, #F5C542 gold, #10B981 emerald)
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF111114) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1F2125) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF15161A) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFF5C542) else GoldPrimary
    val emeraldAccent = Color(0xFF10B981)
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD6) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val currencySymbol = formatters.currencySymbol.trim()

    val view = LocalView.current
    val shareGraphicsLayer = rememberGraphicsLayer()
    var isPreparingShare by remember { mutableStateOf(false) }

    // Haptic tick only when verdict winner flips between Physical and Digital (never on initial composition)
    var lastDirectionalWinner by remember { mutableStateOf<ComparisonWinner?>(null) }
    LaunchedEffect(comparisonResult.exitWinner) {
        val current = comparisonResult.exitWinner
        if (current == ComparisonWinner.PHYSICAL || current == ComparisonWinner.DIGITAL) {
            val prev = lastDirectionalWinner
            if (prev != null && prev != current) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            lastDirectionalWinner = current
        }
    }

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

    val onDoneKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val onSelectPhysicalOption: (PhysicalGoldOption) -> Unit = remember(focusManager, keyboardController, view) {
        { option ->
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            if (physicalOption != option) {
                physicalOption = option
                physicalMakingInput = if (option == PhysicalGoldOption.COIN_BAR_24K) "2" else "12"
                physicalResaleInput = if (option == PhysicalGoldOption.COIN_BAR_24K) "2" else "3"
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
    }

    val onQuickAddInvestment: (Long) -> Unit = remember(focusManager, keyboardController, view) {
        { delta ->
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val current = parseCleanDecimal(investmentInput).toLong().coerceAtLeast(0L)
            val updated = (current + delta).coerceAtMost(PhysicalDigitalGoldEngine.MAX_INVESTMENT.toLong())
            investmentInput = updated.toString()
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (isPreparingShare && comparisonResult.isValid) {
            CompositionLocalProvider(
                LocalDensity provides Density(density = 3f, fontScale = 1f)
            ) {
                Box(
                    modifier = Modifier
                        .layout { measurable, _ ->
                            val placeable = measurable.measure(Constraints.fixed(1080, 1350))
                            layout(1, 1) {
                                placeable.place(0, 0)
                            }
                        }
                        .drawWithContent {
                            shareGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                        }
                ) {
                    PhysicalDigitalShareCard(
                        result = comparisonResult,
                        investmentAmount = parseCleanDecimal(investmentInput),
                        live24kRatePerGram = parseCleanDecimal(effectiveRateText),
                        expectedReturnPercentText = expectedReturnInput,
                        formatters = formatters
                    )
                }
            }

            val shareChooserTitle = stringResource(R.string.pvd_share_chooser_title)
            val shareCaption = buildShareCaption(context, comparisonResult, formatters)
            LaunchedEffect(isPreparingShare) {
                if (isPreparingShare) {
                    try {
                        withFrameNanos { }
                        withFrameNanos { }
                        val bitmap = shareGraphicsLayer.toImageBitmap().asAndroidBitmap()
                        saveComparisonCardAndShare(
                            context = context,
                            bitmap = bitmap,
                            captionText = shareCaption,
                            chooserTitle = shareChooserTitle
                        )
                    } catch (e: Throwable) {
                        e.printStackTrace()
                    } finally {
                        isPreparingShare = false
                    }
                }
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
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
                                val iconScale = 1f - 0.08f * f
                                scaleX = iconScale
                                scaleY = iconScale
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
                        text = stringResource(R.string.title_physical_vs_digital),
                        color = primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.14f * f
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
            // 1. Top Inputs Card (#1F2125, RoundedCornerShape(16.dp))
            item(key = "inputs_card") {
                ComparisonInputsCard(
                    currencyCode = currency,
                    currencySymbol = currencySymbol,
                    formatters = formatters,
                    taxConfig = taxConfig,
                    investmentInput = investmentInput,
                    onInvestmentChange = { raw -> investmentInput = sanitizeUnsignedInt(raw, maxDigits = 8) },
                    onQuickAddInvestment = onQuickAddInvestment,
                    effectiveRateText = effectiveRateText,
                    isUsingLiveRate = customRateInput == null,
                    isRateEditable = isRateEditable,
                    onActivateRateEdit = {
                        if (customRateInput == null) {
                            customRateInput = live24kRateFormatted
                        }
                        isRateEditable = true
                    },
                    onRateChange = { raw -> customRateInput = sanitizeDecimalInput(raw, maxDecimals = 2) },
                    onResetLiveRate = {
                        customRateInput = null
                        isRateEditable = false
                        onDoneKeyboard()
                    },
                    physicalOption = physicalOption,
                    onSelectPhysicalOption = onSelectPhysicalOption,
                    physicalMakingInput = physicalMakingInput,
                    onPhysicalMakingChange = { physicalMakingInput = sanitizeDecimalInput(it, maxDecimals = 2) },
                    physicalLockerInput = physicalLockerInput,
                    onPhysicalLockerChange = { physicalLockerInput = sanitizeDecimalInput(it, maxDecimals = 0) },
                    physicalResaleInput = physicalResaleInput,
                    onPhysicalResaleChange = { physicalResaleInput = sanitizeDecimalInput(it, maxDecimals = 2) },
                    digitalSpreadInput = digitalSpreadInput,
                    onDigitalSpreadChange = { digitalSpreadInput = sanitizeDecimalInput(it, maxDecimals = 2) },
                    digitalVaultInput = digitalVaultInput,
                    onDigitalVaultChange = { digitalVaultInput = sanitizeDecimalInput(it, maxDecimals = 2) },
                    holdingYears = holdingYears,
                    onSelectHoldingYears = { yrs ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        holdingYears = yrs
                        onDoneKeyboard()
                    },
                    expectedReturnInput = expectedReturnInput,
                    onExpectedReturnChange = { expectedReturnInput = sanitizeDecimalInput(it, maxDecimals = 1) },
                    onDoneKeyboard = onDoneKeyboard,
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

            // 2. Smart Verdict Banner (Emerald #10B981 highlight)
            item(key = "verdict_banner") {
                SmartVerdictBanner(
                    result = comparisonResult,
                    formatters = formatters,
                    emeraldAccent = emeraldAccent,
                    goldAccent = goldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText
                )
            }

            // 3. Side-by-Side 2-Column Breakdown Cards
            item(key = "breakdown_columns") {
                SideBySideBreakdownSection(
                    result = comparisonResult,
                    formatters = formatters,
                    taxConfig = taxConfig,
                    makingPctText = physicalMakingInput.ifBlank { "0" },
                    resalePctText = physicalResaleInput.ifBlank { "0" },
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

            // 4. Share Result Button directly below the comparison cards
            item(key = "share_result_button") {
                ShareResultButton(
                    enabled = comparisonResult.isValid && !isPreparingShare,
                    isLoading = isPreparingShare,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    mutedText = mutedText,
                    onClick = {
                        val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.CONFIRM
                        } else {
                            HapticFeedbackConstants.VIRTUAL_KEY
                        }
                        view.performHapticFeedback(confirmCode)
                        if (comparisonResult.isValid && !isPreparingShare) {
                            isPreparingShare = true
                        }
                    }
                )
            }

            // 5. Offline Disclaimer Note
            item(key = "disclaimer_note") {
                Text(
                    text = stringResource(R.string.pvd_disclaimer_note),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // 6. Shared In-App Rating Prompt Card
            item(key = "rate_app_prompt") {
                RateAppPromptCard(
                    visible = !hasClickedRate,
                    onRateClick = {
                        RateAppHelper.openPlayStoreRating(context)
                        viewModel.markRateClicked()
                    },
                    topSpacing = 2.dp,
                    bottomSpacing = 6.dp,
                    containerColor = cardSurface,
                    accentColor = goldAccent,
                    borderColor = goldAccent.copy(alpha = 0.25f),
                    titleColor = primaryText,
                    subtitleColor = mutedText
                )
            }
        }
    }
    }
}

@Composable
private fun ComparisonInputsCard(
    currencyCode: String,
    currencySymbol: String,
    formatters: LocaleFormatters,
    taxConfig: TaxConfig,
    investmentInput: String,
    onInvestmentChange: (String) -> Unit,
    onQuickAddInvestment: (Long) -> Unit,
    effectiveRateText: String,
    isUsingLiveRate: Boolean,
    isRateEditable: Boolean,
    onActivateRateEdit: () -> Unit,
    onRateChange: (String) -> Unit,
    onResetLiveRate: () -> Unit,
    physicalOption: PhysicalGoldOption,
    onSelectPhysicalOption: (PhysicalGoldOption) -> Unit,
    physicalMakingInput: String,
    onPhysicalMakingChange: (String) -> Unit,
    physicalLockerInput: String,
    onPhysicalLockerChange: (String) -> Unit,
    physicalResaleInput: String,
    onPhysicalResaleChange: (String) -> Unit,
    digitalSpreadInput: String,
    onDigitalSpreadChange: (String) -> Unit,
    digitalVaultInput: String,
    onDigitalVaultChange: (String) -> Unit,
    holdingYears: Int,
    onSelectHoldingYears: (Int) -> Unit,
    expectedReturnInput: String,
    onExpectedReturnChange: (String) -> Unit,
    onDoneKeyboard: () -> Unit,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val selectedBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)
    val unselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF15161A) else recessedSurface
    val unselectedBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
    val unselectedText = if (isSystemDarkThemeGlobal) Color(0xFFC8C7D0) else secondaryText

    var isInvestmentFocused by remember { mutableStateOf(false) }
    var isRateFocused by remember { mutableStateOf(false) }
    val rateFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isRateEditable) {
        if (isRateEditable) {
            rateFocusRequester.requestFocus()
        }
    }

    val quickChips: List<Pair<String, Long>> = when (currencyCode.uppercase(Locale.US)) {
        "AED" -> listOf(
            "+$currencySymbol 500" to 500L,
            "+$currencySymbol 2.5k" to 2_500L,
            "+$currencySymbol 5k" to 5_000L
        )
        "USD" -> listOf(
            "+${currencySymbol}250" to 250L,
            "+${currencySymbol}1k" to 1_000L,
            "+${currencySymbol}2.5k" to 2_500L
        )
        else -> listOf(
            stringResource(R.string.pvd_chip_plus_10k_inr) to 10_000L,
            stringResource(R.string.pvd_chip_plus_50k_inr) to 50_000L,
            stringResource(R.string.pvd_chip_plus_1l_inr) to 100_000L
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PvdCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), PvdCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.pvd_inputs_section),
            color = mutedText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )

        // Row 1: Investment Amount + Quick-Add Chips (+₹10k, +₹50k, +₹1L)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.pvd_investment_label, currencySymbol),
                color = goldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(PvdFieldShape)
                    .background(if (isSystemDarkThemeGlobal) Color(0xFF232018) else recessedSurface)
                    .border(
                        BorderStroke(
                            if (isInvestmentFocused) 1.5.dp else 1.2.dp,
                            if (isInvestmentFocused) goldAccent else goldAccent.copy(alpha = 0.45f)
                        ),
                        PvdFieldShape
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currencySymbol,
                    color = goldAccent,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                AmountTextField(
                    value = investmentInput,
                    onValueChange = onInvestmentChange,
                    maxDecimals = 0,
                    maxIntegerDigits = 8,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                    cursorBrush = SolidColor(goldAccent),
                    textStyle = LocalTextStyle.current.copy(
                        color = primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isInvestmentFocused = it.isFocused },
                    decorationBox = { inner ->
                        if (investmentInput.isEmpty()) {
                            Text(
                                text = "0",
                                color = mutedText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        inner()
                    }
                )
            }
            AmountInWords(investmentInput)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.forEach { (chipLabel, delta) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(PvdChipShape)
                            .background(unselectedBg)
                            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.30f)), PvdChipShape)
                            .clickable { onQuickAddInvestment(delta) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipLabel,
                            color = goldAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Row 2: Live 24K Gold Rate (editable)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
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
                        text = stringResource(R.string.pvd_live_24k_rate_label, currencySymbol),
                        color = mutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (!isUsingLiveRate) {
                    Text(
                        text = stringResource(R.string.pvd_live_rate_badge),
                        color = emeraldAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(PvdPillShape)
                            .background(emeraldAccent.copy(alpha = 0.14f))
                            .clickable(onClick = onResetLiveRate)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (isRateEditable) {
                PvdNumericInputBox(
                    value = effectiveRateText,
                    onValueChange = onRateChange,
                    placeholder = "0",
                    isFocused = isRateFocused,
                    onFocusChange = { isRateFocused = it },
                    prefixText = currencySymbol,
                    trailingUnit = "/g",
                    recessedSurface = unselectedBg,
                    goldAccent = goldAccent,
                    textColor = primaryText,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard,
                    isAmount = true,
                    inputModifier = Modifier.focusRequester(rateFocusRequester)
                )
                AmountInWords(effectiveRateText)
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(PvdFieldShape)
                        .background(unselectedBg)
                        .border(BorderStroke(1.dp, unselectedBorder), PvdFieldShape)
                        .clickable(onClick = onActivateRateEdit)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val parsedRate = effectiveRateText.toDoubleOrNull() ?: 0.0
                    Text(
                        text = if (parsedRate > 0.0) formatters.formatCurrency(parsedRate, decimals = 2) else "$currencySymbol 0",
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Row 3: Physical Purity Selection (24K Coin / Bar vs 22K Jewellery)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.pvd_physical_purity_label),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PvdOptionChip(
                    label = stringResource(R.string.pvd_option_24k_coin),
                    selected = physicalOption == PhysicalGoldOption.COIN_BAR_24K,
                    selectedBg = selectedBg,
                    goldAccent = goldAccent,
                    unselectedBg = unselectedBg,
                    unselectedBorder = unselectedBorder,
                    unselectedText = unselectedText,
                    onClick = { onSelectPhysicalOption(PhysicalGoldOption.COIN_BAR_24K) },
                    modifier = Modifier.weight(1f)
                )
                PvdOptionChip(
                    label = stringResource(R.string.pvd_option_22k_jewellery),
                    selected = physicalOption == PhysicalGoldOption.JEWELLERY_22K,
                    selectedBg = selectedBg,
                    goldAccent = goldAccent,
                    unselectedBg = unselectedBg,
                    unselectedBorder = unselectedBorder,
                    unselectedText = unselectedText,
                    onClick = { onSelectPhysicalOption(PhysicalGoldOption.JEWELLERY_22K) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Row 4: Side-by-Side Editable Cost Parameters (Physical Gold vs Digital Gold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Physical Gold Parameters
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(PvdInnerCardShape)
                    .background(unselectedBg)
                    .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.22f)), PvdInnerCardShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.pvd_physical_params_header),
                    color = goldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                PvdCompactFieldColumn(
                    label = stringResource(R.string.pvd_making_charge_pct_label),
                    value = physicalMakingInput,
                    onValueChange = onPhysicalMakingChange,
                    trailingUnit = "%",
                    recessedSurface = cardSurface,
                    goldAccent = goldAccent,
                    textColor = primaryText,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard
                )

                PvdCompactFieldColumn(
                    label = stringResource(R.string.pvd_resale_deduction_pct_label),
                    value = physicalResaleInput,
                    onValueChange = onPhysicalResaleChange,
                    trailingUnit = "%",
                    recessedSurface = cardSurface,
                    goldAccent = goldAccent,
                    textColor = primaryText,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard
                )

                PvdCompactFieldColumn(
                    label = stringResource(R.string.pvd_locker_fee_yr_label, currencySymbol),
                    value = physicalLockerInput,
                    onValueChange = onPhysicalLockerChange,
                    prefixText = currencySymbol,
                    isAmount = true,
                    recessedSurface = cardSurface,
                    goldAccent = goldAccent,
                    textColor = primaryText,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard
                )
            }

            // Right: Digital Gold Parameters
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(PvdInnerCardShape)
                    .background(unselectedBg)
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.28f)), PvdInnerCardShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.pvd_digital_params_header),
                    color = emeraldAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                PvdCompactFieldColumn(
                    label = stringResource(R.string.pvd_spread_pct_label),
                    value = digitalSpreadInput,
                    onValueChange = onDigitalSpreadChange,
                    trailingUnit = "%",
                    recessedSurface = cardSurface,
                    goldAccent = emeraldAccent,
                    textColor = primaryText,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PvdCompactFieldColumn(
                        label = stringResource(R.string.pvd_vault_fee_pct_label),
                        value = digitalVaultInput,
                        onValueChange = onDigitalVaultChange,
                        trailingUnit = "%",
                        recessedSurface = cardSurface,
                        goldAccent = emeraldAccent,
                        textColor = primaryText,
                        mutedText = mutedText,
                        onDoneKeyboard = onDoneKeyboard
                    )
                    Text(
                        text = stringResource(R.string.pvd_vault_fee_hint),
                        color = mutedText,
                        fontSize = 10.sp,
                        maxLines = 2,
                        lineHeight = 13.sp
                    )
                }
            }
        }

        // Row 5: Holding Period Chips (1 Yr, 3 Yr, 5 Yr, 10 Yr)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.pvd_holding_period_label),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PhysicalDigitalGoldEngine.HOLDING_YEAR_OPTIONS.forEach { yrs ->
                    val label = if (yrs == 1) {
                        stringResource(R.string.pvd_year_single_fmt, yrs)
                    } else {
                        stringResource(R.string.pvd_year_plural_fmt, yrs)
                    }
                    PvdOptionChip(
                        label = label,
                        selected = holdingYears == yrs,
                        selectedBg = selectedBg,
                        goldAccent = goldAccent,
                        unselectedBg = unselectedBg,
                        unselectedBorder = unselectedBorder,
                        unselectedText = unselectedText,
                        onClick = { onSelectHoldingYears(yrs) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Row 6: Expected Annual Gold Return (%) — Editable Input + Smooth Slider
        val parsedReturn = (expectedReturnInput.toFloatOrNull() ?: 0f).coerceIn(0f, 25f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pvd_expected_return_label),
                    color = mutedText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                PvdCompactRateBadgeInput(
                    value = expectedReturnInput,
                    onValueChange = onExpectedReturnChange,
                    recessedSurface = unselectedBg,
                    goldAccent = goldAccent,
                    textColor = primaryText,
                    onDoneKeyboard = onDoneKeyboard
                )
            }
            Slider(
                value = parsedReturn,
                onValueChange = { rawVal ->
                    val snappedHalf = ((rawVal * 2f).roundToInt() / 2f)
                    onExpectedReturnChange(
                        if (snappedHalf % 1f == 0f) {
                            snappedHalf.toInt().toString()
                        } else {
                            String.format(Locale.US, "%.1f", snappedHalf)
                        }
                    )
                },
                valueRange = 0f..25f,
                colors = SliderDefaults.colors(
                    thumbColor = goldAccent,
                    activeTrackColor = goldAccent,
                    inactiveTrackColor = subtleBorder
                )
            )
            Text(
                text = stringResource(
                    R.string.pvd_gst_label_fmt,
                    taxShortLabel(taxConfig),
                    taxConfig.defaultPercentText
                ),
                color = mutedText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ShareResultButton(
    enabled: Boolean,
    isLoading: Boolean,
    recessedSurface: Color,
    goldAccent: Color,
    mutedText: Color,
    onClick: () -> Unit
) {
    val activeAlpha = if (enabled || isLoading) 1f else 0.45f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .alpha(activeAlpha)
            .clip(PvdChipShape)
            .background(recessedSurface)
            .border(BorderStroke(1.1.dp, goldAccent.copy(alpha = 0.45f)), PvdChipShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = goldAccent
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.pvd_share_preparing),
                color = goldAccent,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = if (enabled) goldAccent else mutedText,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.pvd_share_result_btn),
                color = if (enabled) goldAccent else mutedText,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartVerdictBanner(
    result: PhysicalDigitalComparisonResult,
    formatters: LocaleFormatters,
    emeraldAccent: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color
) {
    val winnerBg = if (isSystemDarkThemeGlobal) Color(0xFF14281E) else Color(0xFFECFDF5)
    val winnerBorder = if (isSystemDarkThemeGlobal) Color(0xFF2E7D5B) else emeraldAccent
    val heroTextColor = if (isSystemDarkThemeGlobal) Color.White else primaryText
    val subTextColor = if (isSystemDarkThemeGlobal) Color(0xFFCDEEE0) else secondaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(PvdCardShape)
            .background(winnerBg)
            .border(BorderStroke(1.5.dp, winnerBorder), PvdCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!result.isValid) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = emeraldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.pvd_verdict_badge),
                    color = emeraldAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }
            Text(
                text = stringResource(R.string.pvd_verdict_placeholder),
                color = heroTextColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(PvdPillShape)
                    .background(emeraldAccent.copy(alpha = 0.18f))
                    .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.45f)), PvdPillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = emeraldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.pvd_verdict_badge),
                        color = emeraldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            if (result.exitWinner != ComparisonWinner.TIE && result.exitAdvantagePercent > BigDecimal.ZERO) {
                AnimatedVerdictPercentBadge(
                    percentValue = result.exitAdvantagePercent.toDouble(),
                    formatters = formatters,
                    emeraldAccent = emeraldAccent
                )
            }
        }

        val durationText = if (result.holdingPeriodYears == 1) {
            stringResource(R.string.pvd_year_single_fmt, result.holdingPeriodYears)
        } else {
            stringResource(R.string.pvd_year_plural_fmt, result.holdingPeriodYears)
        }
        val winnerLabel = when (result.exitWinner) {
            ComparisonWinner.DIGITAL -> stringResource(R.string.pvd_verdict_digital_label)
            ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_physical_label)
            else -> ""
        }

        AnimatedVerdictHeadline(
            isTie = result.exitWinner == ComparisonWinner.TIE,
            winnerLabel = winnerLabel,
            durationText = durationText,
            exitAdvantageTarget = result.exitAdvantageAmount.toDouble(),
            formatters = formatters,
            color = heroTextColor
        )

        AnimatedUpfrontSavingsBadge(
            upfrontWinner = result.upfrontWinner,
            upfrontSavingsTarget = result.upfrontSavingsAmount.toDouble(),
            formatters = formatters,
            goldAccent = goldAccent
        )

        val whyText = when (result.exitWinner) {
            ComparisonWinner.DIGITAL -> when {
                result.physical.cumulativeLockerFee > BigDecimal.ZERO &&
                    result.upfrontWinner == ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_why_digital_locker)
                result.upfrontWinner == ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_why_digital_resale)
                result.physical.cumulativeLockerFee > BigDecimal.ZERO -> stringResource(R.string.pvd_verdict_why_digital_locker)
                else -> stringResource(R.string.pvd_verdict_why_digital_upfront)
            }
            ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_why_physical)
            else -> stringResource(R.string.pvd_verdict_why_tie)
        }
        Text(
            text = whyText,
            color = subTextColor,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        // Surprising insight line inside Smart Verdict card (Task 2)
        val insight = remember(result) { PhysicalDigitalGoldEngine.evaluateInsight(result) }
        if (insight.kind != PhysicalDigitalInsightKind.NONE) {
            AnimatedVerdictInsightRow(
                insightKind = insight.kind,
                gramDiffTarget = insight.gramDiff.toDouble(),
                moneyAmountTarget = insight.moneyAmount.toDouble(),
                formatters = formatters,
                goldAccent = goldAccent
            )
        }
    }
}

@Composable
private fun AnimatedVerdictPercentBadge(
    percentValue: Double,
    formatters: LocaleFormatters,
    emeraldAccent: Color
) {
    val animatedPct = rememberAnimatedDouble(percentValue)
    val pctFormatted = formatters.formatNumber(animatedPct, minDecimals = 1, maxDecimals = 2)
    Box(
        modifier = Modifier
            .clip(PvdPillShape)
            .background(emeraldAccent)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.pvd_verdict_pct_saved_fmt, pctFormatted),
            color = Color(0xFF0A1912),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

@Composable
private fun AnimatedVerdictHeadline(
    isTie: Boolean,
    winnerLabel: String,
    durationText: String,
    exitAdvantageTarget: Double,
    formatters: LocaleFormatters,
    color: Color
) {
    val animatedAmount = rememberAnimatedDouble(exitAdvantageTarget)
    val text = if (isTie) {
        stringResource(R.string.pvd_verdict_tie_headline_fmt, durationText)
    } else {
        val decimals = if (exitAdvantageTarget > 0.0 && exitAdvantageTarget < 100.0) 2 else 0
        val formattedDiff = formatters.formatCurrency(animatedAmount, decimals = decimals)
        stringResource(R.string.pvd_verdict_wins_over_fmt, winnerLabel, durationText, formattedDiff)
    }
    Text(
        text = text,
        color = color,
        fontSize = 18.sp,
        fontWeight = FontWeight.ExtraBold,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        lineHeight = 23.sp
    )
}

@Composable
private fun AnimatedUpfrontSavingsBadge(
    upfrontWinner: ComparisonWinner,
    upfrontSavingsTarget: Double,
    formatters: LocaleFormatters,
    goldAccent: Color
) {
    val animatedAmount = rememberAnimatedDouble(upfrontSavingsTarget)
    val decimals = if (upfrontSavingsTarget > 0.0 && upfrontSavingsTarget < 100.0) 2 else 0
    val formatted = formatters.formatCurrency(animatedAmount, decimals = decimals)
    val upfrontLine = when (upfrontWinner) {
        ComparisonWinner.DIGITAL -> stringResource(R.string.pvd_verdict_upfront_digital_fmt, formatted)
        ComparisonWinner.PHYSICAL -> stringResource(R.string.pvd_verdict_upfront_physical_fmt, formatted)
        else -> stringResource(R.string.pvd_verdict_upfront_tie)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = if (isSystemDarkThemeGlobal) 0.25f else 0.06f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = upfrontLine,
            color = goldAccent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun AnimatedVerdictInsightRow(
    insightKind: PhysicalDigitalInsightKind,
    gramDiffTarget: Double,
    moneyAmountTarget: Double,
    formatters: LocaleFormatters,
    goldAccent: Color
) {
    val animatedGrams = rememberAnimatedDouble(gramDiffTarget)
    val animatedMoney = rememberAnimatedDouble(moneyAmountTarget)
    val gramsFormatted = formatters.formatNumber(animatedGrams, minDecimals = 3, maxDecimals = 3)
    val decimals = if (moneyAmountTarget > 0.0 && moneyAmountTarget < 100.0) 2 else 0
    val moneyFormatted = formatters.formatCurrency(animatedMoney, decimals = decimals)

    val insightText = when (insightKind) {
        PhysicalDigitalInsightKind.NONE -> ""
        PhysicalDigitalInsightKind.TIE_WITHIN_100 -> stringResource(R.string.pvd_insight_tie)
        PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_LOWER_VALUE ->
            stringResource(R.string.pvd_insight_physical_more_lose_resale_fmt, gramsFormatted, moneyFormatted)
        PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_AND_VALUE ->
            stringResource(R.string.pvd_insight_digital_more_both_fmt, gramsFormatted, moneyFormatted)
        PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_AND_VALUE ->
            stringResource(R.string.pvd_insight_physical_more_both_fmt, gramsFormatted, moneyFormatted)
        PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_LOWER_VALUE ->
            stringResource(R.string.pvd_insight_digital_upfront_physical_exit_fmt, gramsFormatted, moneyFormatted)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Lightbulb,
            contentDescription = null,
            tint = goldAccent,
            modifier = Modifier
                .size(16.dp)
                .padding(top = 1.dp)
        )
        Text(
            text = insightText,
            color = goldAccent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            lineHeight = 17.5.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

private sealed interface ResultCellValue {
    data object Dash : ResultCellValue
    data class Rupee(val amount: Double, val negate: Boolean = false) : ResultCellValue
    data class Grams(val grams: Double) : ResultCellValue
}

private data class ResultRowSpec(
    val label: String,
    val value: ResultCellValue,
    val valueColor: Color,
    val subLabel: String? = null,
    val minRowHeight: Dp = 54.dp
)

@Composable
private fun SideBySideBreakdownSection(
    result: PhysicalDigitalComparisonResult,
    formatters: LocaleFormatters,
    taxConfig: TaxConfig,
    makingPctText: String,
    resalePctText: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val isPhysicalWinner = result.isValid && result.exitWinner == ComparisonWinner.PHYSICAL
    val isDigitalWinner = result.isValid && result.exitWinner == ComparisonWinner.DIGITAL
    val taxLabel = taxBreakdownLabel(taxConfig, result.gstPercent.stripTrailingZeros().toPlainString())
    val hasLockerRow = result.isValid && result.physical.cumulativeLockerFee > BigDecimal.ZERO
    val row1MinHeight = if (result.isValid && result.physical.option == PhysicalGoldOption.JEWELLERY_22K) {
        68.dp
    } else {
        54.dp
    }
    val redAccent = Color(0xFFF87171)
    val amberAccent = Color(0xFFF59E0B)

    val physical = result.physical
    val digital = result.digital

    val physicalPureSub = if (result.isValid && physical.option == PhysicalGoldOption.JEWELLERY_22K) {
        stringResource(
            R.string.pvd_weight_22k_pure_sub_fmt,
            formatters.formatNumber(physical.pureGoldGrams, minDecimals = 3, maxDecimals = 3)
        )
    } else {
        null
    }

    val physicalRows = buildList {
        // 1. Net Gold Weight
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_net_gold_weight),
                value = if (result.isValid) ResultCellValue.Grams(physical.grossWeightGrams.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText,
                subLabel = physicalPureSub,
                minRowHeight = row1MinHeight
            )
        )
        // 2. Upfront Making Charge (x%)
        add(
            ResultRowSpec(
                label = "${stringResource(R.string.pvd_row_upfront_making)} ($makingPctText%)",
                value = if (result.isValid) ResultCellValue.Rupee(physical.upfrontMakingCharge.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 3. GST (3%)
        add(
            ResultRowSpec(
                label = taxLabel,
                value = if (result.isValid) ResultCellValue.Rupee(physical.gstAmount.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 4. Total Cash Paid
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_total_cash_paid),
                value = if (result.isValid) ResultCellValue.Rupee(physical.totalCashPaid.toDouble()) else ResultCellValue.Dash,
                valueColor = secondaryText
            )
        )
        // 5. Projected Exit Value
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_projected_exit),
                value = if (result.isValid) ResultCellValue.Rupee(physical.projectedExitValue.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 6. Resale Deduction (x%)
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_resale_deduction, resalePctText),
                value = if (result.isValid) ResultCellValue.Rupee(physical.resaleDeductionAmount.toDouble(), negate = true) else ResultCellValue.Dash,
                valueColor = redAccent
            )
        )
        // 7. Matching optional Locker Fee row when > 0
        if (hasLockerRow) {
            add(
                ResultRowSpec(
                    label = stringResource(R.string.pvd_row_locker_fee_total, result.holdingPeriodYears),
                    value = ResultCellValue.Rupee(physical.cumulativeLockerFee.toDouble()),
                    valueColor = amberAccent
                )
            )
        }
    }

    val digitalVaultZero = digital.cumulativeVaultFee <= BigDecimal.ZERO
    val digitalRows = buildList {
        // 1. Net Gold Weight
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_net_gold_weight),
                value = if (result.isValid) ResultCellValue.Grams(digital.netGoldGrams.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText,
                minRowHeight = row1MinHeight
            )
        )
        // 2. Upfront Spread Cost
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_upfront_spread),
                value = if (result.isValid) ResultCellValue.Rupee(digital.upfrontSpreadCost.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 3. GST (3%)
        add(
            ResultRowSpec(
                label = taxLabel,
                value = if (result.isValid) ResultCellValue.Rupee(digital.gstAmount.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 4. Total Cash Paid
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_total_cash_paid),
                value = if (result.isValid) ResultCellValue.Rupee(digital.totalCashPaid.toDouble()) else ResultCellValue.Dash,
                valueColor = secondaryText
            )
        )
        // 5. Projected Exit Value
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_projected_exit),
                value = if (result.isValid) ResultCellValue.Rupee(digital.projectedExitValue.toDouble()) else ResultCellValue.Dash,
                valueColor = primaryText
            )
        )
        // 6. Vault Fees ({n} Yrs) — ₹0 in muted grey when zero, red when > 0
        add(
            ResultRowSpec(
                label = stringResource(R.string.pvd_row_vault_fees_fmt, result.holdingPeriodYears),
                value = if (result.isValid) {
                    ResultCellValue.Rupee(digital.cumulativeVaultFee.toDouble(), negate = !digitalVaultZero)
                } else {
                    ResultCellValue.Dash
                },
                valueColor = if (!result.isValid || digitalVaultZero) mutedText else redAccent
            )
        )
        // 7. Matching optional Locker Fee row ("—" when physical locker fee applies)
        if (hasLockerRow) {
            add(
                ResultRowSpec(
                    label = stringResource(R.string.pvd_row_locker_fees_label),
                    value = ResultCellValue.Dash,
                    valueColor = mutedText
                )
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Column: Physical Gold Card
        BreakdownColumnCard(
            title = stringResource(R.string.pvd_card_physical_title),
            accentColor = goldAccent,
            isWinner = isPhysicalWinner,
            emeraldAccent = emeraldAccent,
            cardSurface = cardSurface,
            subtleBorder = subtleBorder,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            physicalRows.forEach { rowSpec ->
                ResultRow(
                    label = rowSpec.label,
                    value = rowSpec.value,
                    valueColor = rowSpec.valueColor,
                    mutedText = mutedText,
                    formatters = formatters,
                    subLabel = rowSpec.subLabel,
                    minHeight = rowSpec.minRowHeight
                )
                BreakdownDivider(subtleBorder)
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            BreakdownHighlightFooter(
                label = stringResource(R.string.pvd_row_net_resale_value),
                isValid = result.isValid,
                rupeeValue = physical.netResaleValue.toDouble(),
                secondaryLabel = if (result.isValid && physical.cumulativeLockerFee > BigDecimal.ZERO) {
                    stringResource(R.string.pvd_row_net_wealth_after_locker)
                } else {
                    stringResource(R.string.pvd_row_net_gain)
                },
                secondaryRupeeValue = if (physical.cumulativeLockerFee > BigDecimal.ZERO) {
                    physical.netWealthAfterAllCosts.toDouble()
                } else {
                    physical.netGain.toDouble()
                },
                secondarySigned = physical.cumulativeLockerFee <= BigDecimal.ZERO,
                accentColor = if (isPhysicalWinner) emeraldAccent else goldAccent,
                mutedText = mutedText,
                formatters = formatters
            )
        }

        // Right Column: Digital Gold Card
        BreakdownColumnCard(
            title = stringResource(R.string.pvd_card_digital_title),
            accentColor = emeraldAccent,
            isWinner = isDigitalWinner,
            emeraldAccent = emeraldAccent,
            cardSurface = cardSurface,
            subtleBorder = subtleBorder,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            digitalRows.forEach { rowSpec ->
                ResultRow(
                    label = rowSpec.label,
                    value = rowSpec.value,
                    valueColor = rowSpec.valueColor,
                    mutedText = mutedText,
                    formatters = formatters,
                    subLabel = rowSpec.subLabel,
                    minHeight = rowSpec.minRowHeight
                )
                BreakdownDivider(subtleBorder)
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            BreakdownHighlightFooter(
                label = stringResource(R.string.pvd_row_net_sell_value),
                isValid = result.isValid,
                rupeeValue = digital.netSellValue.toDouble(),
                secondaryLabel = stringResource(R.string.pvd_row_net_gain),
                secondaryRupeeValue = digital.netGain.toDouble(),
                secondarySigned = true,
                accentColor = if (isDigitalWinner) emeraldAccent else goldAccent,
                mutedText = mutedText,
                formatters = formatters
            )
        }
    }
}

@Composable
private fun BreakdownColumnCard(
    title: String,
    accentColor: Color,
    isWinner: Boolean,
    emeraldAccent: Color,
    cardSurface: Color,
    subtleBorder: Color,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val borderColor = if (isWinner) emeraldAccent.copy(alpha = 0.72f) else subtleBorder
    val borderWidth = if (isWinner) 1.5.dp else 1.dp

    Column(
        modifier = modifier
            .clip(PvdCardShape)
            .background(cardSurface)
            .border(BorderStroke(borderWidth, borderColor), PvdCardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isWinner) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(PvdPillShape)
                        .background(emeraldAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.pvd_winner_tag),
                        color = emeraldAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = subtleBorder)
        content()
    }
}

@Composable
private fun ResultRow(
    label: String,
    value: ResultCellValue,
    valueColor: Color,
    mutedText: Color,
    formatters: LocaleFormatters,
    subLabel: String? = null,
    minHeight: Dp = 54.dp
) {
    val valueTextStyle = TextStyle(
        fontSize = 14.5.sp,
        fontWeight = FontWeight.Bold
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = label,
            color = mutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        when (value) {
            is ResultCellValue.Dash -> {
                Text(
                    text = "—",
                    style = valueTextStyle,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            is ResultCellValue.Rupee -> {
                AnimatedRupeeText(
                    value = value.amount,
                    style = valueTextStyle,
                    color = valueColor,
                    formatters = formatters,
                    negate = value.negate
                )
            }
            is ResultCellValue.Grams -> {
                AnimatedGramsText(
                    value = value.grams,
                    style = valueTextStyle,
                    color = valueColor,
                    formatters = formatters
                )
            }
        }
        if (!subLabel.isNullOrBlank()) {
            Text(
                text = subLabel,
                color = mutedText,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownDivider(subtleBorder: Color) {
    HorizontalDivider(thickness = 0.75.dp, color = subtleBorder.copy(alpha = 0.55f))
}

@Composable
private fun BreakdownHighlightFooter(
    label: String,
    isValid: Boolean,
    rupeeValue: Double,
    secondaryLabel: String?,
    secondaryRupeeValue: Double,
    secondarySigned: Boolean,
    accentColor: Color,
    mutedText: Color,
    formatters: LocaleFormatters
) {
    val heroStyle = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold
    )
    val subStyle = TextStyle(
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = if (isSystemDarkThemeGlobal) 0.12f else 0.10f))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            lineHeight = 14.sp
        )
        if (isValid) {
            AnimatedRupeeText(
                value = rupeeValue,
                style = heroStyle,
                color = accentColor,
                formatters = formatters
            )
        } else {
            Text(
                text = "—",
                style = heroStyle,
                color = accentColor,
                maxLines = 1
            )
        }
        if (isValid && !secondaryLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = secondaryLabel,
                color = mutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedRupeeText(
                value = secondaryRupeeValue,
                style = subStyle,
                color = mutedText,
                formatters = formatters,
                signed = secondarySigned
            )
        }
    }
}

private fun buildShareCaption(
    context: Context,
    result: PhysicalDigitalComparisonResult,
    formatters: LocaleFormatters
): String {
    if (!result.isValid) return PLAY_STORE_URL
    val durationText = if (result.holdingPeriodYears == 1) {
        context.getString(R.string.pvd_year_single_fmt, result.holdingPeriodYears.toString())
    } else {
        context.getString(R.string.pvd_year_plural_fmt, result.holdingPeriodYears.toString())
    }
    val winnerLabel = when (result.exitWinner) {
        ComparisonWinner.DIGITAL -> context.getString(R.string.pvd_verdict_digital_label)
        ComparisonWinner.PHYSICAL -> context.getString(R.string.pvd_verdict_physical_label)
        else -> ""
    }
    val headline = if (result.exitWinner == ComparisonWinner.TIE) {
        context.getString(R.string.pvd_verdict_tie_headline_fmt, durationText)
    } else {
        context.getString(
            R.string.pvd_verdict_wins_over_fmt,
            winnerLabel,
            durationText,
            formatCompactCurrency(formatters, result.exitAdvantageAmount)
        )
    }
    return context.getString(R.string.pvd_share_caption_fmt, headline, PLAY_STORE_URL)
}

@Composable
private fun PvdOptionChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    goldAccent: Color,
    unselectedBg: Color,
    unselectedBorder: Color,
    unselectedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(PvdChipShape)
            .background(if (selected) selectedBg else unselectedBg)
            .border(
                BorderStroke(if (selected) 1.3.dp else 1.dp, if (selected) goldAccent else unselectedBorder),
                PvdChipShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) goldAccent else unselectedText,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PvdCompactFieldColumn(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    recessedSurface: Color,
    goldAccent: Color,
    textColor: Color,
    mutedText: Color,
    onDoneKeyboard: () -> Unit,
    prefixText: String? = null,
    trailingUnit: String? = null,
    isAmount: Boolean = false
) {
    var isFocused by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = mutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        PvdNumericInputBox(
            value = value,
            onValueChange = onValueChange,
            placeholder = "0",
            isFocused = isFocused,
            onFocusChange = { isFocused = it },
            prefixText = prefixText,
            trailingUnit = trailingUnit,
            recessedSurface = recessedSurface,
            goldAccent = goldAccent,
            textColor = textColor,
            mutedText = mutedText,
            onDoneKeyboard = onDoneKeyboard,
            isAmount = isAmount,
            minHeightDp = 40
        )
        if (isAmount) AmountInWords(value)
    }
}

@Composable
private fun PvdCompactRateBadgeInput(
    value: String,
    onValueChange: (String) -> Unit,
    recessedSurface: Color,
    goldAccent: Color,
    textColor: Color,
    onDoneKeyboard: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .width(74.dp)
            .height(34.dp)
            .clip(PvdChipShape)
            .background(recessedSurface)
            .border(
                BorderStroke(
                    if (isFocused) 1.4.dp else 1.dp,
                    if (isFocused) goldAccent else goldAccent.copy(alpha = 0.40f)
                ),
                PvdChipShape
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
            cursorBrush = SolidColor(goldAccent),
            textStyle = LocalTextStyle.current.copy(
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = "0",
                        color = textColor.copy(alpha = 0.4f),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                inner()
            }
        )
        Text(
            text = "%",
            color = goldAccent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PvdNumericInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    recessedSurface: Color,
    goldAccent: Color,
    textColor: Color,
    mutedText: Color,
    onDoneKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    inputModifier: Modifier = Modifier,
    prefixText: String? = null,
    trailingUnit: String? = null,
    minHeightDp: Int = 46,
    isAmount: Boolean = false
) {
    val borderColor = if (isFocused) goldAccent else goldAccent.copy(alpha = 0.34f)
    val borderWidth = if (isFocused) 1.4.dp else 1.1.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeightDp.dp)
            .clip(PvdFieldShape)
            .background(recessedSurface)
            .border(BorderStroke(borderWidth, borderColor), PvdFieldShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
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
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            AmountTextField(
                value = value,
                onValueChange = onValueChange,
                isAmount = isAmount,
                maxIntegerDigits = 8,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                cursorBrush = SolidColor(goldAccent),
                textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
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
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    innerTextField()
                }
            )
            if (!trailingUnit.isNullOrEmpty()) {
                Text(
                    text = trailingUnit,
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

private fun formatCompactCurrency(formatters: LocaleFormatters, amount: BigDecimal): String {
    val absVal = amount.abs()
    val decimals = if (absVal > BigDecimal.ZERO && absVal < BigDecimal("100")) 2 else 0
    return formatters.formatCurrency(amount, decimals = decimals)
}

private fun parseCleanDecimal(raw: String): BigDecimal {
    val clean = raw.trim().replace(",", "")
    if (clean.isEmpty() || clean == ".") return BigDecimal.ZERO
    return clean.toBigDecimalOrNull() ?: BigDecimal.ZERO
}

private fun sanitizeUnsignedInt(raw: String, maxDigits: Int = 8): String {
    val sb = StringBuilder()
    for (ch in raw) {
        if (ch.isDigit() && sb.length < maxDigits) {
            sb.append(ch)
        }
    }
    return sb.toString()
}

private fun sanitizeDecimalInput(raw: String, maxDecimals: Int = 2): String {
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
                    if (sb.length < 8) {
                        sb.append(ch)
                    }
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

@Preview(name = "Aligned Result Cards - Digital Wins (360dp)", widthDp = 360, backgroundColor = 0xFF111114, showBackground = true)
@Composable
private fun PreviewAlignedResultCardsDigitalWins() {
    val result = PhysicalDigitalGoldEngine.compare(
        PhysicalDigitalComparisonInput(
            investmentAmount = BigDecimal("100000"),
            live24kRatePerGram = BigDecimal("12528.99"),
            physicalOption = PhysicalGoldOption.COIN_BAR_24K,
            physicalMakingChargePercent = BigDecimal("2"),
            physicalResaleDeductionPercent = BigDecimal("2"),
            digitalBuySellSpreadPercent = BigDecimal("3"),
            holdingPeriodYears = 5
        )
    )
    Box(
        modifier = Modifier
            .background(Color(0xFF111114))
            .padding(12.dp)
    ) {
        SideBySideBreakdownSection(
            result = result,
            formatters = LocaleFormatters.forTagAndCurrency("en", "INR"),
            taxConfig = TaxConfig.forCurrency("INR"),
            makingPctText = "2",
            resalePctText = "2",
            cardSurface = Color(0xFF1F2125),
            recessedSurface = Color(0xFF15161A),
            goldAccent = Color(0xFFF5C542),
            emeraldAccent = Color(0xFF10B981),
            primaryText = Color(0xFFF5F5F7),
            secondaryText = Color(0xFFD0CFD6),
            mutedText = Color(0xFF9E9DA6),
            subtleBorder = Color.White.copy(alpha = 0.08f)
        )
    }
}

@Preview(name = "Aligned Result Cards - Physical Wins (360dp)", widthDp = 360, backgroundColor = 0xFF111114, showBackground = true)
@Composable
private fun PreviewAlignedResultCardsPhysicalWins() {
    val result = PhysicalDigitalGoldEngine.compare(
        PhysicalDigitalComparisonInput(
            investmentAmount = BigDecimal("200000"),
            live24kRatePerGram = BigDecimal("12528.99"),
            physicalOption = PhysicalGoldOption.COIN_BAR_24K,
            physicalMakingChargePercent = BigDecimal("1"),
            physicalResaleDeductionPercent = BigDecimal("1"),
            digitalBuySellSpreadPercent = BigDecimal("3"),
            digitalAnnualVaultFeePercent = BigDecimal("0.5"),
            holdingPeriodYears = 5
        )
    )
    Box(
        modifier = Modifier
            .background(Color(0xFF111114))
            .padding(12.dp)
    ) {
        SideBySideBreakdownSection(
            result = result,
            formatters = LocaleFormatters.forTagAndCurrency("en", "INR"),
            taxConfig = TaxConfig.forCurrency("INR"),
            makingPctText = "1",
            resalePctText = "1",
            cardSurface = Color(0xFF1F2125),
            recessedSurface = Color(0xFF15161A),
            goldAccent = Color(0xFFF5C542),
            emeraldAccent = Color(0xFF10B981),
            primaryText = Color(0xFFF5F5F7),
            secondaryText = Color(0xFFD0CFD6),
            mutedText = Color(0xFF9E9DA6),
            subtleBorder = Color.White.copy(alpha = 0.08f)
        )
    }
}
