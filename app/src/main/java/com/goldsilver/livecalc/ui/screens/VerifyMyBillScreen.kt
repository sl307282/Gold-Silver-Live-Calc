package com.goldsilver.livecalc.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.toArgb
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.CurrencyNumberVisualTransformation
import com.goldsilver.livecalc.ui.components.IndiaSpecificBadge
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
import com.goldsilver.livecalc.ui.components.taxShortLabel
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
import com.goldsilver.livecalc.util.BillAuditResult
import com.goldsilver.livecalc.util.BillFairnessVerdict
import com.goldsilver.livecalc.util.BillPurityOption
import com.goldsilver.livecalc.util.BillVerifyEngine
import com.goldsilver.livecalc.util.CounterOfferResult
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareReceiptRenderer
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Composable
fun VerifyMyBillScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    var isSharing by remember { mutableStateOf(false) }

    var selectedMetal by rememberSaveable { mutableStateOf(BillVerifyEngine.DEFAULT_OPTION.metal) }
    var selectedPurityCode by rememberSaveable { mutableStateOf(BillVerifyEngine.DEFAULT_OPTION.purityCode) }
    var customRateOverride by rememberSaveable { mutableStateOf<String?>(null) }
    var isRateEditable by rememberSaveable { mutableStateOf(false) }
    var rateEditFocusTrigger by remember { mutableIntStateOf(0) }
    var weightInput by rememberSaveable { mutableStateOf(BillVerifyEngine.DEFAULT_WEIGHT_INPUT) }
    var quotedBillInput by rememberSaveable { mutableStateOf("") }
    var gstIncluded by rememberSaveable { mutableStateOf(true) }
    var stoneValueInput by rememberSaveable { mutableStateOf(BillVerifyEngine.DEFAULT_STONE_INPUT) }
    var lastDefaultHuid by rememberSaveable { mutableStateOf(BillVerifyEngine.defaultHuidInput(BillVerifyEngine.DEFAULT_OPTION.metal, currency)) }
    var huidFeeInput by rememberSaveable { mutableStateOf(lastDefaultHuid) }
    var extrasExpanded by rememberSaveable {
        mutableStateOf(
            (MetalCalculator.parseDecimalInput(BillVerifyEngine.DEFAULT_STONE_INPUT) ?: BigDecimal.ZERO) > BigDecimal.ZERO
        )
    }
    var targetMcPercent by rememberSaveable { mutableDoubleStateOf(BillVerifyEngine.DEFAULT_TARGET_MC_PERCENT) }

    LaunchedEffect(currency, selectedMetal) {
        val nextDefaultHuid = BillVerifyEngine.defaultHuidInput(selectedMetal, currency)
        if (nextDefaultHuid != lastDefaultHuid) {
            if (huidFeeInput == lastDefaultHuid) {
                huidFeeInput = nextDefaultHuid
            }
            lastDefaultHuid = nextDefaultHuid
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

    val numericBoardRate = remember(customRateOverride, livePurityRate) {
        customRateOverride?.let {
            (MetalCalculator.parseDecimalInput(it) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
        } ?: livePurityRate
    }
    val numericWeight = remember(weightInput) {
        (MetalCalculator.parseDecimalInput(weightInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }
    val numericQuotedBill = remember(quotedBillInput) {
        (MetalCalculator.parseDecimalInput(quotedBillInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }
    val numericStoneValue = remember(stoneValueInput) {
        (MetalCalculator.parseDecimalInput(stoneValueInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }
    val numericHuidFee = remember(huidFeeInput) {
        (MetalCalculator.parseDecimalInput(huidFeeInput) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }

    val auditResult = remember(
        selectedMetal,
        selectedPurityCode,
        numericWeight,
        numericBoardRate,
        numericQuotedBill,
        gstIncluded,
        numericStoneValue,
        numericHuidFee,
        taxConfig.defaultPercent
    ) {
        BillVerifyEngine.verifyBill(
            metal = selectedMetal,
            purityCode = selectedPurityCode,
            weightGrams = numericWeight,
            boardRatePerGram = numericBoardRate,
            quotedFinalBill = numericQuotedBill,
            gstIncluded = gstIncluded,
            stoneValue = numericStoneValue,
            huidFee = numericHuidFee,
            taxPercent = taxConfig.defaultPercent
        )
    }

    val counterOffer = remember(auditResult, targetMcPercent) {
        auditResult?.let { BillVerifyEngine.computeCounterOffer(it, BigDecimal.valueOf(targetMcPercent)) }
    }

    // Theme tokens honoring both Night dark (#131316 / #1C1B20 / #E5C158 / #10B981) and light themes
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
    val collapseFraction by remember {
        derivedStateOf { (scrollState.value / 110f).coerceIn(0f, 1f) }
    }

    fun selectPurityOption(option: BillPurityOption) {
        val metalChanged = selectedMetal != option.metal
        selectedMetal = option.metal
        selectedPurityCode = option.purityCode
        customRateOverride = null
        isRateEditable = false
        if (metalChanged) {
            val nextDefault = BillVerifyEngine.defaultHuidInput(option.metal, currency)
            huidFeeInput = nextDefault
            lastDefaultHuid = nextDefault
        }
        focusManager.clearFocus()
        keyboardController?.hide()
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
                        text = stringResource(R.string.title_verify_bill),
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Input Controls Card
            VerifyBillInputsCard(
                selectedMetal = selectedMetal,
                selectedPurityCode = selectedPurityCode,
                displayedRateText = displayedRateText,
                isUsingLiveRate = customRateOverride == null && livePurityRate > BigDecimal.ZERO,
                isRateEditable = isRateEditable,
                rateEditFocusTrigger = rateEditFocusTrigger,
                weightInput = weightInput,
                quotedBillInput = quotedBillInput,
                gstIncluded = gstIncluded,
                extrasExpanded = extrasExpanded,
                stoneValueInput = stoneValueInput,
                huidFeeInput = huidFeeInput,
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
                onSelectPurity = ::selectPurityOption,
                onActivateRateEdit = {
                    isRateEditable = true
                    rateEditFocusTrigger += 1
                },
                onRateChanged = { raw -> customRateOverride = raw },
                onResetLiveRate = {
                    customRateOverride = null
                    isRateEditable = false
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
                onWeightChanged = { weightInput = it },
                onQuotedBillChanged = { quotedBillInput = it },
                onGstToggle = { gstIncluded = it },
                onToggleExtras = { extrasExpanded = !extrasExpanded },
                onStoneChanged = { stoneValueInput = it },
                onHuidChanged = { huidFeeInput = it },
                onDoneKeyboard = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            )

            // 2. Result & Fairness Verdict Card (or Helpful Empty Prompt)
            if (auditResult == null) {
                VerifyBillEmptyPromptCard(
                    cardSurface = cardSurface,
                    goldAccent = goldAccent,
                    secondaryText = secondaryText,
                    subtleBorder = subtleBorder
                )
            } else {
                VerifyBillResultCard(
                    audit = auditResult,
                    formatters = formatters,
                    taxConfig = taxConfig,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder
                )

                // 3. Interactive Counter-Offer / Target Price Card
                if (counterOffer != null) {
                    VerifyBillCounterOfferCard(
                        targetMcPercent = targetMcPercent,
                        counterOffer = counterOffer,
                        formatters = formatters,
                        cardSurface = cardSurface,
                        recessedSurface = recessedSurface,
                        goldAccent = goldAccent,
                        emeraldAccent = emeraldAccent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        mutedText = mutedText,
                        subtleBorder = subtleBorder,
                        onTargetMcChanged = { targetMcPercent = it }
                    )
                }
            }

            // 4. Bottom Share Result Gold Action Button (unified with Gold & Silver Calculator share flow)
            val shareBtnShape = remember { RoundedCornerShape(12.dp) }
            val activeAudit = auditResult
            val purityLabelForShare = purityOptionLabel(
                BillPurityOption(metal = selectedMetal, purityCode = selectedPurityCode)
            )
            val verdictTupleForShare = activeAudit?.let {
                resolveVerdictUi(verdict = it.verdict, metal = it.metal)
            }
            Button(
                onClick = {
                    val auditToShare = activeAudit ?: return@Button
                    val verdictTuple = verdictTupleForShare ?: return@Button
                    if (isSharing) return@Button

                    focusManager.clearFocus(force = true)
                    val verdictColorInt = verdictTuple.first.toArgb()
                    val verdictTitle = verdictTuple.second
                    coroutineScope.launch {
                        isSharing = true
                        try {
                            launchShareBillAudit(
                                context = context,
                                audit = auditToShare,
                                counterOffer = counterOffer,
                                purityLabel = purityLabelForShare,
                                verdictTitle = verdictTitle,
                                verdictColorInt = verdictColorInt,
                                currency = currency,
                                formatters = formatters
                            )
                        } finally {
                            isSharing = false
                        }
                    }
                },
                enabled = activeAudit != null && !isSharing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = shareBtnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = goldAccent,
                    contentColor = Color(0xFF131316),
                    disabledContainerColor = goldAccent.copy(alpha = 0.35f),
                    disabledContentColor = Color(0xFF131316).copy(alpha = 0.55f)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.verify_bill_share_copy_btn),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 5. Shared In-App Rating Prompt Card (synced via GoldSilverViewModel.hasClickedRate)
            RateAppPromptCard(
                visible = !hasClickedRate,
                onRateClick = {
                    RateAppHelper.openPlayStoreRating(context)
                    viewModel.markRateClicked()
                },
                containerColor = cardSurface,
                accentColor = goldAccent,
                borderColor = goldAccent.copy(alpha = 0.25f),
                titleColor = primaryText,
                subtitleColor = mutedText
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifyBillInputsCard(
    selectedMetal: MetalType,
    selectedPurityCode: String,
    displayedRateText: String,
    isUsingLiveRate: Boolean,
    isRateEditable: Boolean,
    rateEditFocusTrigger: Int,
    weightInput: String,
    quotedBillInput: String,
    gstIncluded: Boolean,
    extrasExpanded: Boolean,
    stoneValueInput: String,
    huidFeeInput: String,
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
    onSelectPurity: (BillPurityOption) -> Unit,
    onActivateRateEdit: () -> Unit,
    onRateChanged: (String) -> Unit,
    onResetLiveRate: () -> Unit,
    onWeightChanged: (String) -> Unit,
    onQuotedBillChanged: (String) -> Unit,
    onGstToggle: (Boolean) -> Unit,
    onToggleExtras: () -> Unit,
    onStoneChanged: (String) -> Unit,
    onHuidChanged: (String) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val chipShape = remember { RoundedCornerShape(10.dp) }
    val fieldShape = remember { RoundedCornerShape(12.dp) }
    val inputBg = if (isSystemDarkThemeGlobal) Color(0xFF1E1D24) else recessedSurface
    val labelColor = if (isSystemDarkThemeGlobal) Color(0xFFE5E4EA) else secondaryText
    val valueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(formatters.currencyCode) { TaxConfig.forCurrency(formatters.currencyCode) }
    val commaTransformation = remember(formatters) { CurrencyNumberVisualTransformation(formatters) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Metal & Purity Selector Chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.verify_bill_purity_title),
                color = mutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BillVerifyEngine.GOLD_OPTIONS.forEach { option ->
                        val isSelected = selectedMetal == option.metal && selectedPurityCode == option.purityCode
                        val chipText = purityOptionLabel(option)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(chipShape)
                                .background(if (isSelected) goldAccent.copy(alpha = 0.16f) else recessedSurface)
                                .border(
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) goldAccent.copy(alpha = 0.55f) else subtleBorder
                                    ),
                                    shape = chipShape
                                )
                                .clickable { onSelectPurity(option) }
                                .padding(horizontal = 4.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chipText,
                                color = if (isSelected) goldAccent else secondaryText,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillVerifyEngine.SILVER_OPTIONS.forEach { option ->
                        val isSelected = selectedMetal == option.metal && selectedPurityCode == option.purityCode
                        val chipText = purityOptionLabel(option)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(chipShape)
                                .background(if (isSelected) silverAccent.copy(alpha = 0.16f) else recessedSurface)
                                .border(
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) silverAccent.copy(alpha = 0.55f) else subtleBorder
                                    ),
                                    shape = chipShape
                                )
                                .clickable { onSelectPurity(option) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chipText,
                                color = if (isSelected) silverAccent else secondaryText,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Board Rate (₹ / gram) & Net Metal Weight (g) Row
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
        LaunchedEffect(isRateEditable, rateEditFocusTrigger) {
            if (isRateEditable && rateEditFocusTrigger > 0) {
                val endOffset = rateFieldValue.text.length
                rateFieldValue = rateFieldValue.copy(selection = TextRange(endOffset))
                yield()
                rateFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Board Rate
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
                                    .background(emeraldAccent)
                            )
                        }
                        Text(
                            text = stringResource(R.string.verify_bill_board_rate_label, currencySymbol),
                            color = labelColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                                .padding(start = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onResetLiveRate() }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                val rateBorderColor = if (isRateFocused) goldAccent else goldAccent.copy(alpha = 0.36f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(fieldShape)
                        .background(inputBg)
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
                                val sanitized = sanitizeBillDecimal(incoming.text)
                                val s = incoming.selection.start.coerceIn(0, sanitized.length)
                                val e = incoming.selection.end.coerceIn(0, sanitized.length)
                                rateFieldValue = incoming.copy(text = sanitized, selection = TextRange(s, e))
                                onRateChanged(sanitized)
                            },
                            readOnly = !isRateEditable,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                            cursorBrush = SolidColor(goldAccent),
                            textStyle = LocalTextStyle.current.copy(
                                color = valueColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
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
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                innerTextField()
                            }
                        )
                        IconButton(
                            onClick = onActivateRateEdit,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.verify_bill_board_rate_label, currencySymbol),
                                tint = goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (!isRateEditable) {
                        val clickSource = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable(
                                    interactionSource = clickSource,
                                    indication = null,
                                    onClick = onActivateRateEdit
                                )
                        )
                    }
                }
            }

            // Net Metal Weight (g)
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.verify_bill_net_weight_label),
                    color = labelColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BillNumericField(
                    value = weightInput,
                    onValueChange = { onWeightChanged(sanitizeBillDecimal(it, maxDecimals = 3)) },
                    placeholder = "10.00",
                    isFocused = isWeightFocused,
                    onFocusChange = { isWeightFocused = it },
                    fieldShape = fieldShape,
                    containerBg = inputBg,
                    borderAccent = goldAccent,
                    textColor = valueColor,
                    mutedText = mutedText,
                    onDoneKeyboard = onDoneKeyboard,
                    trailingUnit = "g"
                )
            }
        }

        // Quoted Final Bill (₹) Hero Input Box
        var isBillFocused by remember { mutableStateOf(false) }
        val heroFill = if (isSystemDarkThemeGlobal) Color(0xFF232018) else recessedSurface
        val heroBorderColor = if (isBillFocused) goldAccent else goldAccent.copy(alpha = 0.55f)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.verify_bill_quoted_bill_label, currencySymbol),
                color = goldAccent,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .clip(fieldShape)
                    .background(heroFill)
                    .border(BorderStroke(1.5.dp, heroBorderColor), fieldShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currencySymbol,
                        color = goldAccent,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    BasicTextField(
                        value = quotedBillInput,
                        onValueChange = { raw ->
                            onQuotedBillChanged(sanitizeBillDecimal(raw, maxDecimals = 2))
                        },
                        singleLine = true,
                        visualTransformation = commaTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = valueColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isBillFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            if (quotedBillInput.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.verify_bill_quoted_bill_placeholder),
                                    color = mutedText.copy(alpha = 0.72f),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }
        }

        // GST Included Switch (3% GST)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), fieldShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val taxShort = taxShortLabel(taxConfig)
                val taxPctText = formatters.formatNumber(taxConfig.defaultPercent, minDecimals = 0, maxDecimals = 1)
                Text(
                    text = stringResource(R.string.tax_include_fmt, taxPctText, taxShort),
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (gstIncluded) {
                        stringResource(R.string.tax_include_on_fmt, taxPctText, taxShort)
                    } else {
                        stringResource(R.string.tax_include_off_fmt, taxShort)
                    },
                    color = mutedText,
                    fontSize = 11.5.sp
                )
            }
            Switch(
                checked = gstIncluded,
                onCheckedChange = onGstToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF131316),
                    checkedTrackColor = emeraldAccent,
                    uncheckedThumbColor = mutedText,
                    uncheckedTrackColor = cardSurface,
                    uncheckedBorderColor = subtleBorder
                )
            )
        }

        // Collapsible Optional Extras / Deductions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), fieldShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExtras)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.verify_bill_extras_title),
                    color = secondaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (extrasExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = extrasExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                var isStoneFocused by remember { mutableStateOf(false) }
                var isHuidFocused by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = subtleBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.verify_bill_stone_label, currencySymbol),
                                color = labelColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BillNumericField(
                                value = stoneValueInput,
                                onValueChange = { onStoneChanged(sanitizeBillDecimal(it)) },
                                placeholder = "0",
                                isFocused = isStoneFocused,
                                onFocusChange = { isStoneFocused = it },
                                fieldShape = fieldShape,
                                containerBg = inputBg,
                                borderAccent = goldAccent,
                                textColor = valueColor,
                                mutedText = mutedText,
                                onDoneKeyboard = onDoneKeyboard,
                                prefixText = currencySymbol,
                                visualTransformation = commaTransformation
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.verify_bill_huid_label, currencySymbol),
                                    color = labelColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (taxConfig.showIndiaSpecificBadges) {
                                    IndiaSpecificBadge()
                                }
                            }
                            BillNumericField(
                                value = huidFeeInput,
                                onValueChange = { onHuidChanged(sanitizeBillDecimal(it)) },
                                placeholder = "0",
                                isFocused = isHuidFocused,
                                onFocusChange = { isHuidFocused = it },
                                fieldShape = fieldShape,
                                containerBg = inputBg,
                                borderAccent = goldAccent,
                                textColor = valueColor,
                                mutedText = mutedText,
                                onDoneKeyboard = onDoneKeyboard,
                                prefixText = currencySymbol
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifyBillEmptyPromptCard(
    cardSurface: Color,
    goldAccent: Color,
    secondaryText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), cardShape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(goldAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = goldAccent,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = stringResource(R.string.verify_bill_prompt_empty),
            color = secondaryText,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun VerifyBillResultCard(
    audit: BillAuditResult,
    formatters: LocaleFormatters,
    taxConfig: TaxConfig,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val pillShape = remember { RoundedCornerShape(50) }
    val metricBoxShape = remember { RoundedCornerShape(12.dp) }
    val (verdictColor, verdictTitle, verdictDesc) = resolveVerdictUi(audit.verdict, audit.metal)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardSurface)
            .border(BorderStroke(1.2.dp, verdictColor.copy(alpha = 0.50f)), cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Color-Coded Verdict Pill & Explanation
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(verdictColor.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, verdictColor.copy(alpha = 0.45f)), pillShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = verdictTitle,
                    color = verdictColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = verdictDesc,
                color = secondaryText,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        }

        // Headline Metric Row: Implied Making Charge % + ₹XXX.XX / gram pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(metricBoxShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), metricBoxShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.verify_bill_implied_mc_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatters.formatPercent(audit.mcPercent, decimals = 1),
                    color = verdictColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(verdictColor.copy(alpha = 0.14f))
                    .border(BorderStroke(1.dp, verdictColor.copy(alpha = 0.36f)), pillShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.verify_bill_per_gram_pill_fmt,
                        formatters.formatCurrency(audit.mcPerGram, decimals = 2)
                    ),
                    color = verdictColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        // Itemized Reverse-Engineered Breakdown
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BreakdownRow(
                label = stringResource(
                    R.string.verify_bill_pure_metal_fmt,
                    formatters.formatNumber(audit.weightGrams, minDecimals = 0, maxDecimals = 3),
                    formatters.formatCurrency(audit.boardRatePerGram, decimals = 2)
                ),
                value = formatters.formatCurrency(audit.vMetal, decimals = 2),
                labelColor = secondaryText,
                valueColor = primaryText
            )

            BreakdownRow(
                label = stringResource(
                    R.string.verify_bill_implied_mc_row_fmt,
                    formatters.formatNumber(audit.mcPercent, minDecimals = 1, maxDecimals = 1)
                ),
                value = formatters.formatCurrency(audit.mcAmount, decimals = 2),
                labelColor = secondaryText,
                valueColor = verdictColor
            )

            if (audit.stoneValue > BigDecimal.ZERO) {
                BreakdownRow(
                    label = stringResource(R.string.verify_bill_stone_row),
                    value = formatters.formatCurrency(audit.stoneValue, decimals = 2),
                    labelColor = secondaryText,
                    valueColor = primaryText
                )
            }

            if (audit.huidFee > BigDecimal.ZERO) {
                BreakdownRow(
                    label = stringResource(R.string.verify_bill_huid_row),
                    value = formatters.formatCurrency(audit.huidFee, decimals = 2),
                    labelColor = secondaryText,
                    valueColor = primaryText
                )
            }

            if (audit.gstIncluded) {
                BreakdownRow(
                    label = taxBreakdownLabel(
                        taxConfig = taxConfig,
                        percentText = formatters.formatNumber(audit.taxPercent, minDecimals = 0, maxDecimals = 1)
                    ),
                    value = formatters.formatCurrency(audit.estimatedGst, decimals = 2),
                    labelColor = secondaryText,
                    valueColor = primaryText
                )
            }

            HorizontalDivider(color = subtleBorder)

            BreakdownRow(
                label = stringResource(R.string.verify_bill_quoted_total_row),
                value = formatters.formatCurrency(audit.quotedFinalBill, decimals = 2),
                labelColor = primaryText,
                valueColor = goldAccent,
                bold = true
            )
        }
    }
}

@Composable
private fun VerifyBillCounterOfferCard(
    targetMcPercent: Double,
    counterOffer: CounterOfferResult,
    formatters: LocaleFormatters,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onTargetMcChanged: (Double) -> Unit
) {
    val cardShape = remember { RoundedCornerShape(16.dp) }
    val chipShape = remember { RoundedCornerShape(10.dp) }
    val tileShape = remember { RoundedCornerShape(12.dp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, goldAccent), cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.verify_bill_counter_title),
            color = primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        val formatters = LocalLocaleFormatters.current
        // Quick target making charge chips (6%, 8%, 10%, 12%)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BillVerifyEngine.COUNTER_OFFER_PRESETS.forEach { preset ->
                val isSelected = kotlin.math.abs(targetMcPercent - preset.toDouble()) < 0.01
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(chipShape)
                        .background(if (isSelected) goldAccent else recessedSurface)
                        .border(
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) goldAccent else subtleBorder
                            ),
                            shape = chipShape
                        )
                        .clickable { onTargetMcChanged(preset.toDouble()) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formatters.formatPercent(preset, 0),
                        color = if (isSelected) Color(0xFF131316) else secondaryText,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        // Synchronized 0%..25% Slider in 0.5% steps (49 steps between ticks)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(
                    R.string.verify_bill_target_mc_fmt,
                    formatters.formatNumber(counterOffer.targetMcPercent, 0, 1)
                ),
                color = goldAccent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            Slider(
                value = targetMcPercent.toFloat(),
                    onValueChange = { raw ->
                    val snapped = ((raw.toDouble() * 2.0).roundToInt() / 2.0).coerceIn(0.0, 25.0)
                    onTargetMcChanged(snapped)
                },
                valueRange = 0f..25f,
                steps = 49,
                colors = SliderDefaults.colors(
                    thumbColor = goldAccent,
                    activeTrackColor = goldAccent,
                    inactiveTrackColor = recessedSurface,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                )
            )
        }

        // Side-by-side summary tiles: Fair Target Price & Potential Savings
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(tileShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, subtleBorder), tileShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.verify_bill_fair_target_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatters.formatCurrency(counterOffer.fairBill, 2),
                    color = goldAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }

            val hasSavings = counterOffer.potentialSavings > BigDecimal("0.01")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(tileShape)
                    .background(
                        if (hasSavings) emeraldAccent.copy(alpha = 0.12f) else recessedSurface
                    )
                    .border(
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (hasSavings) emeraldAccent.copy(alpha = 0.40f) else subtleBorder
                        ),
                        shape = tileShape
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.verify_bill_potential_savings_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (hasSavings) {
                        formatters.formatCurrency(counterOffer.potentialSavings, 2)
                    } else {
                        stringResource(R.string.verify_bill_already_fair)
                    },
                    color = emeraldAccent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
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
            fontSize = if (bold) 14.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 15.5.sp else 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun BillNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    fieldShape: RoundedCornerShape,
    containerBg: Color,
    borderAccent: Color,
    textColor: Color,
    mutedText: Color,
    onDoneKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    prefixText: String? = null,
    trailingUnit: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val borderColor = if (isFocused) borderAccent else borderAccent.copy(alpha = 0.34f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(fieldShape)
            .background(containerBg)
            .border(BorderStroke(1.2.dp, borderColor), fieldShape)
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
                    color = borderAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                cursorBrush = SolidColor(borderAccent),
                textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier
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
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun purityOptionLabel(option: BillPurityOption): String = when {
    option.metal == MetalType.GOLD && option.purityCode == "24K" ->
        stringResource(R.string.verify_bill_chip_gold_24k)
    option.metal == MetalType.GOLD && option.purityCode == "22K" ->
        stringResource(R.string.verify_bill_chip_gold_22k)
    option.metal == MetalType.GOLD && option.purityCode == "18K" ->
        stringResource(R.string.verify_bill_chip_gold_18k)
    option.metal == MetalType.GOLD && option.purityCode == "14K" ->
        stringResource(R.string.verify_bill_chip_gold_14k)
    option.metal == MetalType.SILVER && option.purityCode == "999" ->
        stringResource(R.string.verify_bill_chip_silver_999)
    else -> stringResource(R.string.verify_bill_chip_silver_925)
}

@Composable
private fun resolveVerdictUi(
    verdict: BillFairnessVerdict,
    metal: MetalType
): Triple<Color, String, String> = when (verdict) {
    BillFairnessVerdict.CHECK_WEIGHT_PURITY -> Triple(
        Color(0xFF38BDF8),
        stringResource(R.string.verify_bill_verdict_check_title),
        stringResource(R.string.verify_bill_verdict_check_desc)
    )
    BillFairnessVerdict.GREAT_DEAL -> Triple(
        Color(0xFF10B981),
        stringResource(R.string.verify_bill_verdict_great_title),
        if (metal == MetalType.GOLD) {
            stringResource(R.string.verify_bill_verdict_great_desc_gold)
        } else {
            stringResource(R.string.verify_bill_verdict_great_desc_silver)
        }
    )
    BillFairnessVerdict.STANDARD_MARKET -> Triple(
        Color(0xFFE5C158),
        stringResource(R.string.verify_bill_verdict_standard_title),
        stringResource(R.string.verify_bill_verdict_standard_desc)
    )
    BillFairnessVerdict.HIGH_DESIGNER -> Triple(
        Color(0xFFFB923C),
        stringResource(R.string.verify_bill_verdict_high_title),
        stringResource(R.string.verify_bill_verdict_high_desc)
    )
    BillFairnessVerdict.OVERCHARGED -> Triple(
        Color(0xFFEF4444),
        stringResource(R.string.verify_bill_verdict_overcharged_title),
        stringResource(R.string.verify_bill_verdict_overcharged_desc)
    )
}

private suspend fun launchShareBillAudit(
    context: Context,
    audit: BillAuditResult,
    counterOffer: CounterOfferResult?,
    purityLabel: String,
    verdictTitle: String,
    verdictColorInt: Int,
    currency: String,
    formatters: com.goldsilver.livecalc.util.LocaleFormatters
) {
    val shareText = ShareFormatter.buildBillAuditShareText(
        context = context,
        audit = audit,
        counterOffer = counterOffer,
        verdictTitle = verdictTitle,
        purityLabel = purityLabel,
        currency = currency,
        formatters = formatters
    )
    val receiptUri = ShareReceiptRenderer.createBillAuditReceiptUri(
        context = context,
        audit = audit,
        counterOffer = counterOffer,
        purityLabel = purityLabel,
        verdictTitle = verdictTitle,
        verdictColorInt = verdictColorInt,
        currency = currency,
        formatters = formatters
    )
    ShareUtils.shareImage(
        context = context,
        imageUri = receiptUri,
        text = shareText,
        title = context.getString(R.string.share_calculation_via)
    )
}

private fun sanitizeBillDecimal(raw: String, maxDecimals: Int = 2): String {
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
