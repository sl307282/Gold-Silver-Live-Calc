package com.goldsilver.livecalc.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goldsilver.livecalc.ui.components.AmountInput
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.rememberAmountTransformation
import com.goldsilver.livecalc.ui.components.forAmountInput
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.data.repository.PriceRepository
import com.goldsilver.livecalc.domain.loan.LoanCalculationResult
import com.goldsilver.livecalc.domain.loan.LoanCalculator
import com.goldsilver.livecalc.domain.loan.LoanCollateralForm
import com.goldsilver.livecalc.domain.loan.LoanInputValidationError
import com.goldsilver.livecalc.domain.loan.LoanRepaymentMode
import com.goldsilver.livecalc.ui.components.IndiaSpecificBadge
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.SilverPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.ui.viewmodel.LoanEstimatorViewModel
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.yield
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

private val LoanCardShape = RoundedCornerShape(16.dp)
private val LoanBreakdownBoxShape = RoundedCornerShape(12.dp)
private val LoanButtonShape = RoundedCornerShape(12.dp)
private val LoanFieldShape = RoundedCornerShape(11.dp)
private val LoanPillShape = RoundedCornerShape(10.dp)
private val LoanBadgeShape = RoundedCornerShape(8.dp)
private val LoanResetChipShape = RoundedCornerShape(6.dp)

/**
 * 100% offline RBI Gold & Silver Loan Estimator implementing RBI Collateral Directions (effective Apr 1, 2026)
 * with aggregate borrower weight caps, piecewise tiered LTV ceilings, EMI amortization, and Bullet repayment sizing.
 */
@Composable
fun GoldSilverLoanScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    loanViewModel: LoanEstimatorViewModel = viewModel()
) {
    val rawMarketRates by viewModel.rawMarketRates.collectAsStateWithLifecycle()
    val appCurrency by viewModel.currency.collectAsStateWithLifecycle()
    val languageTag by viewModel.language.collectAsStateWithLifecycle()
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val inrPrices = remember(rawMarketRates) { PriceRepository.deriveDisplayPrices(rawMarketRates, "INR") }
    val inrFormatters = remember(languageTag) { LocaleFormatters.forTagAndCurrency(languageTag, "INR") }
    val showIndiaBadge = TaxConfig.forCurrency(appCurrency).showIndiaSpecificBadges

    LaunchedEffect(inrPrices.gold24kPerGram, inrPrices.silver999PerGram, languageTag) {
        loanViewModel.syncMarketData(
            gold24kPrice = inrPrices.gold24kPerGram.toDouble(),
            silver999Price = inrPrices.silver999PerGram.toDouble(),
            currencyCode = "INR",
            languageTag = languageTag
        )
    }

    val uiState by loanViewModel.uiState.collectAsStateWithLifecycle()
    val estimate = uiState.result

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var rateFocusTrigger by remember { mutableIntStateOf(0) }
    var isRepaymentTermsExpanded by rememberSaveable { mutableStateOf(false) }
    var isBreakdownExpanded by rememberSaveable { mutableStateOf(false) }

    // Dual Dark / Light Theme Tokens matching GoldCalculator & VerifyMyBill card rhythm
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF131316) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1E2125) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF14161A) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val silverAccent = if (isSystemDarkThemeGlobal) Color(0xFFCBD5E1) else SilverPrimary
    val activeAccent = if (uiState.selectedMetal == MetalType.GOLD) goldAccent else silverAccent
    val emeraldAccent = Color(0xFF10B981)
    val amberAccent = Color(0xFFF59E0B)
    val errorAccent = Color(0xFFEF4444)
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val baseTextStyle = LocalTextStyle.current
    val tnumTextStyle = remember(baseTextStyle) { baseTextStyle.copy(fontFeatureSettings = "tnum") }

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
                            contentDescription = stringResource(R.string.navigate_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.loan_screen_title),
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
                    if (showIndiaBadge) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IndiaSpecificBadge()
                    }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Section 1 (Top): COLLATERAL DETAILS Card (Compact Layout)
            item(key = "loan_collateral_details") {
                LoanCollateralInputCard(
                    selectedMetal = uiState.selectedMetal,
                    selectedForm = uiState.selectedForm,
                    selectedPurity = uiState.selectedPurity,
                    weightInput = uiState.weightInput,
                    displayedRateText = uiState.displayedRateText,
                    isUsingLiveRate = uiState.isUsingLiveRate,
                    isRateEditable = uiState.isRateEditable,
                    rateFocusTrigger = rateFocusTrigger,
                    isWeightCapped = estimate.isWeightCapped,
                    formattedWeightLimit = uiState.formattedWeightLimit,
                    weightError = uiState.weightError,
                    rateError = uiState.rateError,
                    currencySymbol = uiState.currencySymbol,
                    inrFormatters = inrFormatters,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    silverAccent = silverAccent,
                    activeAccent = activeAccent,
                    emeraldAccent = emeraldAccent,
                    amberAccent = amberAccent,
                    errorAccent = errorAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    tnumTextStyle = tnumTextStyle,
                    onSelectMetalAndPurity = { metal, purity ->
                        loanViewModel.selectMetalAndPurity(metal, purity)
                        onDoneKeyboard()
                    },
                    onSelectForm = { form ->
                        loanViewModel.selectCollateralForm(form)
                        onDoneKeyboard()
                    },
                    onWeightChanged = loanViewModel::onWeightInputChanged,
                    onActivateRateEdit = {
                        loanViewModel.activateRateEdit()
                        rateFocusTrigger++
                    },
                    onRateChanged = loanViewModel::onRateInputChanged,
                    onResetLiveRate = {
                        loanViewModel.resetToLiveRate()
                        onDoneKeyboard()
                    },
                    onDoneKeyboard = onDoneKeyboard
                )
            }

            // 2. Section 2: HERO RESULT & ELIGIBILITY Card (Visible above the fold)
            item(key = "loan_hero_result") {
                LoanHeroResultCard(
                    estimate = estimate,
                    inrFormatters = inrFormatters,
                    maxEligibleFormatted = uiState.heroEligibleFormatted,
                    assessedValueFormatted = uiState.heroAssessedFormatted,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    activeAccent = activeAccent,
                    emeraldAccent = emeraldAccent,
                    amberAccent = amberAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    tnumTextStyle = tnumTextStyle
                )
            }

            // 3. Section 3: Collapsible REPAYMENT & TERMS Card (Collapsed by default)
            item(key = "loan_repayment_terms") {
                LoanRepaymentTermsCard(
                    isExpanded = isRepaymentTermsExpanded,
                    onToggleExpanded = {
                        isRepaymentTermsExpanded = !isRepaymentTermsExpanded
                        onDoneKeyboard()
                    },
                    repaymentMode = uiState.repaymentMode,
                    tenureMonths = uiState.tenureMonths,
                    interestRatePa = uiState.interestRatePa.toDouble(),
                    formattedInterestRatePa = uiState.formattedInterestRatePa,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    activeAccent = activeAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    tnumTextStyle = tnumTextStyle,
                    onSelectMode = { mode ->
                        loanViewModel.selectRepaymentMode(mode)
                        onDoneKeyboard()
                    },
                    onTenureChange = loanViewModel::onTenureChanged,
                    onInterestChange = loanViewModel::onInterestRateChanged
                )
            }

            // 4. Section 4: Collapsible REPAYMENT BREAKDOWN Card (Collapsed by default)
            item(key = "loan_repayment_breakdown") {
                LoanBreakdownCard(
                    isExpanded = isBreakdownExpanded,
                    onToggleExpanded = {
                        isBreakdownExpanded = !isBreakdownExpanded
                        onDoneKeyboard()
                    },
                    repaymentMode = estimate.repaymentMode,
                    heroEligibleFormatted = uiState.heroEligibleFormatted,
                    primaryBreakdownFormatted = uiState.primaryBreakdownFormatted,
                    bulletMaturitySummaryFormatted = uiState.bulletMaturitySummaryFormatted,
                    maxPrincipalOrMaturityFormatted = uiState.maxPrincipalOrMaturityFormatted,
                    totalInterestFormatted = uiState.totalInterestFormatted,
                    eligibleWeightText = uiState.eligibleWeightText,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    activeAccent = activeAccent,
                    emeraldAccent = emeraldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    tnumTextStyle = tnumTextStyle
                )
            }

            // 5. Always-visible Share Estimate Button directly below REPAYMENT BREAKDOWN
            item(key = "loan_share_action") {
                Button(
                    onClick = { shareLoanEstimate(context, estimate, inrFormatters) },
                    enabled = estimate.maxEligiblePrincipal > BigDecimal.ZERO,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = LoanButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF131316),
                        disabledContainerColor = goldAccent.copy(alpha = 0.35f),
                        disabledContentColor = Color(0xFF131316).copy(alpha = 0.55f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.loan_share_estimate),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 5. Shared In-App Rating Card
            item(key = "loan_rate_prompt") {
                RateAppPromptCard(
                    visible = !hasClickedRate,
                    onRateClick = {
                        RateAppHelper.openPlayStoreRating(context)
                        viewModel.markRateClicked()
                    },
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

@Composable
private fun LoanHeroResultCard(
    estimate: LoanCalculationResult,
    inrFormatters: LocaleFormatters,
    maxEligibleFormatted: String,
    assessedValueFormatted: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    activeAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier
) {
    val heroBrush = remember(isSystemDarkThemeGlobal, estimate.metal, cardSurface) {
        if (isSystemDarkThemeGlobal) {
            if (estimate.metal == MetalType.GOLD) {
                Brush.verticalGradient(listOf(Color(0xFF282317), cardSurface))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF23272E), cardSurface))
            }
        } else {
            Brush.verticalGradient(listOf(cardSurface, cardSurface))
        }
    }

    val resultContentAlpha by animateFloatAsState(
        targetValue = if (estimate.maxEligiblePrincipal > BigDecimal.ZERO) 1f else 0.45f,
        animationSpec = tween(durationMillis = 200),
        label = "loanResultAlpha"
    )
    var displayedEligibleText by remember { mutableStateOf(maxEligibleFormatted) }
    var previousPrincipal by remember { mutableStateOf(estimate.maxEligiblePrincipal) }
    val numberAnim = remember { Animatable(1f) }

    LaunchedEffect(estimate.maxEligiblePrincipal, maxEligibleFormatted) {
        val start = previousPrincipal
        val end = estimate.maxEligiblePrincipal
        if (start.subtract(end).abs() < BigDecimal("0.01")) {
            previousPrincipal = end
            displayedEligibleText = maxEligibleFormatted
            return@LaunchedEffect
        }
        val diff = end.subtract(start)
        numberAnim.snapTo(0f)
        numberAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
        ) {
            if (value >= 0.999f) {
                displayedEligibleText = maxEligibleFormatted
            } else {
                val interpolated = start
                    .add(diff.multiply(BigDecimal.valueOf(value.toDouble())))
                    .setScale(2, RoundingMode.HALF_UP)
                displayedEligibleText = inrFormatters.formatCurrency(interpolated, decimals = 2)
            }
        }
        previousPrincipal = end
        displayedEligibleText = maxEligibleFormatted
    }

    val tierText = stringResource(
        R.string.loan_ltv_tier_badge,
        estimate.ltvTier.ltvPercent,
        estimate.ltvTier.tierNumber
    ) + if (estimate.isCeilingCapped) " • ${stringResource(R.string.loan_ltv_ceiling_capped)}" else ""

    val complianceAccent = if (estimate.requiresCreditAssessment) amberAccent else emeraldAccent
    val complianceText = stringResource(
        if (estimate.requiresCreditAssessment) {
            R.string.loan_compliance_credit_check
        } else {
            R.string.loan_compliance_fast_track
        },
        inrFormatters.formatCurrency(LoanCalculator.TIER_1_CEILING, decimals = 0)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(LoanCardShape)
            .background(heroBrush)
            .border(BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.34f)), LoanCardShape)
            .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.loan_rbi_subtitle),
                    color = secondaryText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.graphicsLayer { alpha = resultContentAlpha }
        ) {
            Text(
                text = stringResource(R.string.loan_max_eligible_title),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = displayedEligibleText,
                color = activeAccent,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                style = tnumTextStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Applied LTV Tier Badge + Assessed Metal Value Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(LoanBadgeShape)
                    .background(goldAccent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.42f)), LoanBadgeShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = tierText,
                    color = goldAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.loan_assessed_value_label),
                    color = mutedText,
                    fontSize = 11.sp
                )
                Text(
                    text = assessedValueFormatted,
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = tnumTextStyle
                )
            }
        }

        // Dynamic RBI Compliance Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(LoanPillShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, complianceAccent.copy(alpha = 0.35f)), LoanPillShape)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (estimate.requiresCreditAssessment) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = complianceAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = complianceText,
                color = secondaryText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LoanCollateralInputCard(
    selectedMetal: MetalType,
    selectedForm: LoanCollateralForm,
    selectedPurity: String,
    weightInput: String,
    displayedRateText: String,
    isUsingLiveRate: Boolean,
    isRateEditable: Boolean,
    rateFocusTrigger: Int,
    isWeightCapped: Boolean,
    formattedWeightLimit: String,
    weightError: LoanInputValidationError?,
    rateError: LoanInputValidationError?,
    currencySymbol: String,
    inrFormatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    activeAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    errorAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    onSelectMetalAndPurity: (MetalType, String) -> Unit,
    onSelectForm: (LoanCollateralForm) -> Unit,
    onWeightChanged: (String) -> Unit,
    onActivateRateEdit: () -> Unit,
    onRateChanged: (String) -> Unit,
    onResetLiveRate: () -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val inputBg = if (isSystemDarkThemeGlobal) Color(0xFF141418) else recessedSurface
    val valueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText

    val pillUnselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF16181C) else recessedSurface
    val pillSelectedBg = if (isSystemDarkThemeGlobal) Color(0xFF332A14) else goldAccent.copy(alpha = 0.16f)
    val pillSelectedAccent = if (isSystemDarkThemeGlobal) Color(0xFFF5C84C) else goldAccent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LoanCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), LoanCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.loan_section_collateral),
            color = mutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )

        // Compact 2-Row Metal & Purity Pill Grid (Gold 24K first)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.loan_metal_purity_label),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            // Row 1: Gold 24K (999) | Gold 22K (916) | Gold 18K (750)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoanMetalPurityPill(
                    label = stringResource(R.string.loan_pill_gold_24k),
                    isSelected = selectedMetal == MetalType.GOLD && selectedPurity == "24K",
                    selectedBg = pillSelectedBg,
                    unselectedBg = pillUnselectedBg,
                    selectedAccent = pillSelectedAccent,
                    unselectedBorder = subtleBorder,
                    unselectedText = secondaryText,
                    pillShape = LoanPillShape,
                    onClick = { onSelectMetalAndPurity(MetalType.GOLD, "24K") },
                    modifier = Modifier.weight(1f)
                )
                LoanMetalPurityPill(
                    label = stringResource(R.string.loan_pill_gold_22k),
                    isSelected = selectedMetal == MetalType.GOLD && selectedPurity == "22K",
                    selectedBg = pillSelectedBg,
                    unselectedBg = pillUnselectedBg,
                    selectedAccent = pillSelectedAccent,
                    unselectedBorder = subtleBorder,
                    unselectedText = secondaryText,
                    pillShape = LoanPillShape,
                    onClick = { onSelectMetalAndPurity(MetalType.GOLD, "22K") },
                    modifier = Modifier.weight(1f)
                )
                LoanMetalPurityPill(
                    label = stringResource(R.string.loan_pill_gold_18k),
                    isSelected = selectedMetal == MetalType.GOLD && selectedPurity == "18K",
                    selectedBg = pillSelectedBg,
                    unselectedBg = pillUnselectedBg,
                    selectedAccent = pillSelectedAccent,
                    unselectedBorder = subtleBorder,
                    unselectedText = secondaryText,
                    pillShape = LoanPillShape,
                    onClick = { onSelectMetalAndPurity(MetalType.GOLD, "18K") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 2: Silver 999 (Fine) | Silver 925 (Sterling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoanMetalPurityPill(
                    label = stringResource(R.string.loan_pill_silver_999),
                    isSelected = selectedMetal == MetalType.SILVER && selectedPurity == "999",
                    selectedBg = pillSelectedBg,
                    unselectedBg = pillUnselectedBg,
                    selectedAccent = pillSelectedAccent,
                    unselectedBorder = subtleBorder,
                    unselectedText = secondaryText,
                    pillShape = LoanPillShape,
                    onClick = { onSelectMetalAndPurity(MetalType.SILVER, "999") },
                    modifier = Modifier.weight(1f)
                )
                LoanMetalPurityPill(
                    label = stringResource(R.string.loan_pill_silver_925),
                    isSelected = selectedMetal == MetalType.SILVER && selectedPurity == "925",
                    selectedBg = pillSelectedBg,
                    unselectedBg = pillUnselectedBg,
                    selectedAccent = pillSelectedAccent,
                    unselectedBorder = subtleBorder,
                    unselectedText = secondaryText,
                    pillShape = LoanPillShape,
                    onClick = { onSelectMetalAndPurity(MetalType.SILVER, "925") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Side-by-Side Applicable Rate (₹ / gram) & Net Metal Weight (g)
        var isRateFocused by remember { mutableStateOf(false) }
        var isWeightFocused by remember { mutableStateOf(false) }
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
        LaunchedEffect(isRateEditable, rateFocusTrigger) {
            if (isRateEditable && rateFocusTrigger > 0) {
                val len = rateFieldValue.text.length
                rateFieldValue = rateFieldValue.copy(selection = TextRange(len))
                yield()
                rateFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Left Column: Net Metal Weight (g)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = stringResource(R.string.loan_net_weight_compact_label),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LoanNumericField(
                        value = weightInput,
                        onValueChange = onWeightChanged,
                        placeholder = inrFormatters.formatNumber(25.0, 0, 0),
                        trailingUnit = stringResource(R.string.unit_short_g),
                        isFocused = isWeightFocused,
                        onFocusChange = { isWeightFocused = it },
                        fieldShape = LoanFieldShape,
                        containerBg = inputBg,
                        borderAccent = if (weightError != null) errorAccent else activeAccent,
                        forceErrorBorder = weightError != null,
                        textColor = valueColor,
                        mutedText = mutedText,
                        tnumTextStyle = tnumTextStyle,
                        onDoneKeyboard = onDoneKeyboard,
                        height = 44.dp
                    )
                }

                // Right Column: Applicable Rate (₹ / gram)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isUsingLiveRate) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(emeraldAccent)
                            )
                        }
                        Text(
                            text = stringResource(R.string.loan_rate_per_gram_label, currencySymbol),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val rateBorderColor = when {
                        rateError != null -> errorAccent
                        isRateFocused -> activeAccent
                        isRateEditable -> activeAccent.copy(alpha = 0.65f)
                        else -> subtleBorder
                    }
                    val rateTextStyle = remember(tnumTextStyle, valueColor) {
                        tnumTextStyle.copy(
                            color = valueColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(LoanFieldShape)
                            .background(inputBg)
                            .border(BorderStroke(1.2.dp, rateBorderColor), LoanFieldShape)
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = currencySymbol,
                                color = activeAccent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            BasicTextField(
                                value = rateFieldValue,
                                onValueChange = { updated ->
                                    rateFieldValue = AmountInput.edit(updated, rateFieldValue)
                                    onRateChanged(rateFieldValue.text)
                                },
                                readOnly = !isRateEditable,
                                singleLine = true,
                                visualTransformation = rememberAmountTransformation(inrFormatters),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                                cursorBrush = SolidColor(activeAccent),
                                textStyle = rateTextStyle.forAmountInput(),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(rateFocusRequester)
                                    .onFocusChanged { isRateFocused = it.isFocused }
                            )
                            IconButton(
                                onClick = onActivateRateEdit,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = goldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (!isRateEditable) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onActivateRateEdit
                                    )
                            )
                        }
                    }
                    AmountInWords(rateFieldValue.text, formatters = inrFormatters)
                }
            }

            if (weightError != null || rateError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        weightError?.let { err ->
                            val msgRes = if (err == LoanInputValidationError.WEIGHT_NOT_POSITIVE) {
                                R.string.loan_error_weight_positive
                            } else {
                                R.string.loan_error_weight_empty
                            }
                            Text(
                                text = stringResource(msgRes),
                                color = errorAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        rateError?.let { err ->
                            val msgRes = if (err == LoanInputValidationError.RATE_NOT_POSITIVE) {
                                R.string.loan_error_rate_positive
                            } else {
                                R.string.loan_error_rate_empty
                            }
                            Text(
                                text = stringResource(msgRes),
                                color = errorAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.loan_rate_helper_note),
                    color = mutedText,
                    fontSize = 10.5.sp,
                    lineHeight = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (!isUsingLiveRate) {
                    Text(
                        text = stringResource(R.string.loan_rate_reset_live),
                        color = activeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(LoanResetChipShape)
                            .background(activeAccent.copy(alpha = 0.14f))
                            .clickable(onClick = onResetLiveRate)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isWeightCapped,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .clip(LoanPillShape)
                        .background(amberAccent.copy(alpha = 0.14f))
                        .border(BorderStroke(1.dp, amberAccent.copy(alpha = 0.40f)), LoanPillShape)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = amberAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.loan_weight_cap_warning, formattedWeightLimit),
                        color = amberAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Compact Collateral Form Toggle: Ornaments / Jewellery | Coins
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.loan_label_form),
                color = mutedText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            val formSelectedAccent = if (selectedMetal == MetalType.GOLD) goldAccent else silverAccent
            LoanSegmentedToggle(
                leftLabel = stringResource(R.string.loan_form_ornaments),
                rightLabel = stringResource(R.string.loan_form_coins),
                isLeftSelected = selectedForm == LoanCollateralForm.ORNAMENTS,
                leftSelectedColor = formSelectedAccent,
                rightSelectedColor = formSelectedAccent,
                trackBg = if (isSystemDarkThemeGlobal) Color(0xFF16181C) else recessedSurface,
                borderColor = subtleBorder,
                unselectedText = secondaryText,
                onSelectLeft = { onSelectForm(LoanCollateralForm.ORNAMENTS) },
                onSelectRight = { onSelectForm(LoanCollateralForm.COINS) },
                height = 36.dp
            )
        }
    }
}

@Composable
private fun LoanMetalPurityPill(
    label: String,
    isSelected: Boolean,
    selectedBg: Color,
    unselectedBg: Color,
    selectedAccent: Color,
    unselectedBorder: Color,
    unselectedText: Color,
    pillShape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(pillShape)
            .background(if (isSelected) selectedBg else unselectedBg)
            .border(
                BorderStroke(
                    width = if (isSelected) 1.2.dp else 1.dp,
                    color = if (isSelected) selectedAccent else unselectedBorder
                ),
                pillShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) selectedAccent else unselectedText,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LoanAccordionHeader(
    title: String,
    collapsedSummary: String,
    isExpanded: Boolean,
    mutedText: Color,
    activeAccent: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    onClick: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "loanAccordionChevron"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            AnimatedVisibility(
                visible = !isExpanded,
                enter = fadeIn(tween(150)) + expandVertically(tween(170)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
            ) {
                Text(
                    text = collapsedSummary,
                    color = activeAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = tnumTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = activeAccent,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = chevronRotation }
        )
    }
}

@Composable
private fun LoanRepaymentTermsCard(
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    repaymentMode: LoanRepaymentMode,
    tenureMonths: Int,
    interestRatePa: Double,
    formattedInterestRatePa: String,
    cardSurface: Color,
    recessedSurface: Color,
    activeAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    onSelectMode: (LoanRepaymentMode) -> Unit,
    onTenureChange: (Int) -> Unit,
    onInterestChange: (Double) -> Unit
) {
    val maxTenure = if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
        LoanCalculator.MAX_EMI_TENURE_MONTHS
    } else {
        LoanCalculator.MAX_BULLET_TENURE_MONTHS
    }
    val modeSummaryLabel = if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
        stringResource(R.string.loan_mode_emi)
    } else {
        stringResource(R.string.loan_mode_bullet_short)
    }
    val collapsedSummary = stringResource(
        R.string.loan_terms_summary,
        modeSummaryLabel,
        tenureMonths,
        formattedInterestRatePa
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LoanCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), LoanCardShape)
    ) {
        LoanAccordionHeader(
            title = stringResource(R.string.loan_section_repayment),
            collapsedSummary = collapsedSummary,
            isExpanded = isExpanded,
            mutedText = mutedText,
            activeAccent = activeAccent,
            tnumTextStyle = tnumTextStyle,
            onClick = onToggleExpanded
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HorizontalDivider(color = subtleBorder)

                LoanSegmentedToggle(
                    leftLabel = stringResource(R.string.loan_mode_emi),
                    rightLabel = stringResource(R.string.loan_mode_bullet),
                    isLeftSelected = repaymentMode == LoanRepaymentMode.MONTHLY_EMI,
                    leftSelectedColor = activeAccent,
                    rightSelectedColor = activeAccent,
                    trackBg = recessedSurface,
                    borderColor = subtleBorder,
                    unselectedText = secondaryText,
                    onSelectLeft = { onSelectMode(LoanRepaymentMode.MONTHLY_EMI) },
                    onSelectRight = { onSelectMode(LoanRepaymentMode.BULLET_REPAYMENT) }
                )

                // Tenure Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.loan_tenure_label),
                            color = secondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.loan_tenure_value, tenureMonths),
                            color = activeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = tnumTextStyle
                        )
                    }
                    Slider(
                        value = tenureMonths.toFloat(),
                        onValueChange = { onTenureChange(it.roundToInt().coerceIn(1, maxTenure)) },
                        valueRange = 1f..maxTenure.toFloat(),
                        steps = (maxTenure - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = activeAccent,
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = recessedSurface
                        )
                    )
                }

                // Interest Rate Slider (8% to 24%, 0.5% snaps, default 10.5%)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.loan_interest_label),
                            color = secondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.loan_interest_value, formattedInterestRatePa),
                            color = activeAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            style = tnumTextStyle
                        )
                    }
                    Slider(
                        value = interestRatePa.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw * 2f).roundToInt() / 2.0)
                                .coerceIn(LoanCalculator.MIN_INTEREST_RATE_PA, LoanCalculator.MAX_INTEREST_RATE_PA)
                            onInterestChange(snapped)
                        },
                        valueRange = LoanCalculator.MIN_INTEREST_RATE_PA.toFloat()..LoanCalculator.MAX_INTEREST_RATE_PA.toFloat(),
                        steps = 31,
                        colors = SliderDefaults.colors(
                            thumbColor = activeAccent,
                            activeTrackColor = activeAccent,
                            inactiveTrackColor = recessedSurface
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun LoanBreakdownCard(
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    repaymentMode: LoanRepaymentMode,
    heroEligibleFormatted: String,
    primaryBreakdownFormatted: String,
    bulletMaturitySummaryFormatted: String,
    maxPrincipalOrMaturityFormatted: String,
    totalInterestFormatted: String,
    eligibleWeightText: String,
    cardSurface: Color,
    recessedSurface: Color,
    activeAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle
) {
    val collapsedSummary = if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
        stringResource(R.string.loan_breakdown_summary_emi, primaryBreakdownFormatted)
    } else {
        stringResource(R.string.loan_breakdown_summary_maturity, bulletMaturitySummaryFormatted)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LoanCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), LoanCardShape)
    ) {
        LoanAccordionHeader(
            title = stringResource(R.string.loan_section_breakdown),
            collapsedSummary = collapsedSummary,
            isExpanded = isExpanded,
            mutedText = mutedText,
            activeAccent = activeAccent,
            tnumTextStyle = tnumTextStyle,
            onClick = onToggleExpanded
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(color = subtleBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LoanBreakdownBoxShape)
                        .background(recessedSurface)
                        .border(BorderStroke(1.dp, subtleBorder), LoanBreakdownBoxShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_emi),
                            value = primaryBreakdownFormatted,
                            labelColor = primaryText,
                            valueColor = activeAccent,
                            tnumTextStyle = tnumTextStyle,
                            bold = true
                        )
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_interest),
                            value = totalInterestFormatted,
                            labelColor = secondaryText,
                            valueColor = primaryText,
                            tnumTextStyle = tnumTextStyle
                        )
                        HorizontalDivider(color = subtleBorder)
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_eligible_weight),
                            value = eligibleWeightText,
                            labelColor = mutedText,
                            valueColor = primaryText,
                            tnumTextStyle = tnumTextStyle
                        )
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_max_principal_emi),
                            value = maxPrincipalOrMaturityFormatted,
                            labelColor = mutedText,
                            valueColor = emeraldAccent,
                            tnumTextStyle = tnumTextStyle
                        )
                    } else {
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_maturity),
                            value = maxPrincipalOrMaturityFormatted,
                            labelColor = primaryText,
                            valueColor = activeAccent,
                            tnumTextStyle = tnumTextStyle,
                            bold = true
                        )
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_principal),
                            value = heroEligibleFormatted,
                            labelColor = secondaryText,
                            valueColor = emeraldAccent,
                            tnumTextStyle = tnumTextStyle
                        )
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_interest_maturity),
                            value = totalInterestFormatted,
                            labelColor = secondaryText,
                            valueColor = primaryText,
                            tnumTextStyle = tnumTextStyle
                        )
                        HorizontalDivider(color = subtleBorder)
                        LoanBreakdownRow(
                            label = stringResource(R.string.loan_breakdown_eligible_weight),
                            value = eligibleWeightText,
                            labelColor = mutedText,
                            valueColor = primaryText,
                            tnumTextStyle = tnumTextStyle
                        )
                    }
                }

                if (repaymentMode == LoanRepaymentMode.BULLET_REPAYMENT) {
                    Text(
                        text = stringResource(R.string.loan_bullet_principal_note),
                        color = mutedText,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LoanBreakdownRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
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
            fontSize = if (bold) 15.5.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            style = tnumTextStyle,
            maxLines = 1
        )
    }
}

@Composable
private fun LoanSegmentedToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    leftSelectedColor: Color,
    rightSelectedColor: Color,
    trackBg: Color,
    borderColor: Color,
    unselectedText: Color,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    height: Dp = 40.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(LoanPillShape)
            .background(trackBg)
            .border(BorderStroke(1.dp, borderColor), LoanPillShape)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(LoanBadgeShape)
                .background(if (isLeftSelected) leftSelectedColor else Color.Transparent)
                .clickable(onClick = onSelectLeft)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = leftLabel,
                color = if (isLeftSelected) Color(0xFF131316) else unselectedText,
                fontSize = 12.sp,
                fontWeight = if (isLeftSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(LoanBadgeShape)
                .background(if (!isLeftSelected) rightSelectedColor else Color.Transparent)
                .clickable(onClick = onSelectRight)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rightLabel,
                color = if (!isLeftSelected) Color(0xFF131316) else unselectedText,
                fontSize = 12.sp,
                fontWeight = if (!isLeftSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoanNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    trailingUnit: String,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    fieldShape: RoundedCornerShape,
    containerBg: Color,
    borderAccent: Color,
    textColor: Color,
    mutedText: Color,
    tnumTextStyle: androidx.compose.ui.text.TextStyle,
    onDoneKeyboard: () -> Unit,
    height: Dp = 48.dp,
    forceErrorBorder: Boolean = false
) {
    val borderColor = if (forceErrorBorder || isFocused) borderAccent else borderAccent.copy(alpha = 0.30f)
    val fieldTextStyle = remember(tnumTextStyle, textColor) {
        tnumTextStyle.copy(
            color = textColor,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clip(fieldShape)
            .background(containerBg)
            .border(BorderStroke(1.2.dp, borderColor), fieldShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                cursorBrush = SolidColor(borderAccent),
                textStyle = fieldTextStyle,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onFocusChange(it.isFocused) },
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = mutedText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    innerTextField()
                }
            )
            Text(
                text = trailingUnit,
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun shareLoanEstimate(
    context: Context,
    estimate: LoanCalculationResult,
    formatters: com.goldsilver.livecalc.util.LocaleFormatters
) {
    val shareText = ShareFormatter.buildLoanEstimateShareText(context, estimate, formatters)
    ShareUtils.shareText(
        context = context,
        text = shareText,
        title = context.getString(R.string.share_calculation_via)
    )
}
