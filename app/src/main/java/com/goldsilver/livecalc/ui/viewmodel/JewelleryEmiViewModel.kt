package com.goldsilver.livecalc.ui.viewmodel

import java.util.Locale

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.goldsilver.livecalc.GoldSilverApplication
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.domain.emi.BudgetFitInput
import com.goldsilver.livecalc.domain.emi.BudgetFitResult
import com.goldsilver.livecalc.domain.emi.EmiCalculator
import com.goldsilver.livecalc.domain.emi.EmiDownPaymentMode
import com.goldsilver.livecalc.domain.emi.EmiMakingChargeMode
import com.goldsilver.livecalc.domain.emi.ItemEmiInput
import com.goldsilver.livecalc.domain.emi.ItemEmiResult
import com.goldsilver.livecalc.domain.emi.JewelleryEmiTab
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import kotlin.math.roundToInt

@Serializable
private data class JewelleryEmiPersistedPrefs(
    val activeTab: String = JewelleryEmiTab.EMI_FOR_ITEM.name,
    val selectedMetal: String = MetalType.GOLD.name,
    val selectedPurity: String = "22K",
    val weightInput: String = "10",
    val makingMode: String = EmiMakingChargeMode.PERCENTAGE.name,
    val makingPercentInput: String = "12",
    val makingPerGramInput: String = "",
    val downPaymentMode: String = EmiDownPaymentMode.AMOUNT.name,
    val downPaymentAmountInput: String = "",
    val downPaymentPercentInput: String = "",
    val tenureMonths: Int = 12,
    val annualInterestInput: String = "0",
    val processingFeeInput: String = "",
    val monthlyBudgetInput: String = "10000",
    val budgetMonths: Int = 12,
    val startingAmountInput: String = "",
    val budgetMakingPercentInput: String = "12"
)

@Immutable
data class EmiComparisonDisplay(
    val months: Int,
    val monthlyEmiFormatted: String,
    val totalCostFormatted: String
)

@Immutable
data class JewelleryWeightBandDisplay(
    val id: String,
    val label: String,
    val rangeLabel: String,
    val isMatch: Boolean
)

@Immutable
data class JewelleryEmiUiState(
    val activeTab: JewelleryEmiTab = JewelleryEmiTab.EMI_FOR_ITEM,
    val selectedMetal: MetalType = MetalType.GOLD,
    val selectedPurity: String = "22K",
    val currency: String = "INR",
    val currencySymbol: String = "₹",
    val isRateLoading: Boolean = true,
    val isRateFromLiveOrCache: Boolean = false,
    val lastUpdatedFormatted: String = "",
    val gold24kSpot: BigDecimal = BigDecimal.ZERO,
    val activePurityRatePerGram: BigDecimal = BigDecimal.ZERO,
    val activePurityRateFormatted: String = "",
    // Tab A inputs
    val weightInput: String = "10",
    val makingMode: EmiMakingChargeMode = EmiMakingChargeMode.PERCENTAGE,
    val makingPercentInput: String = "12",
    val makingPerGramInput: String = "",
    val activeMakingInput: String = "12",
    val downPaymentMode: EmiDownPaymentMode = EmiDownPaymentMode.AMOUNT,
    val downPaymentAmountInput: String = "",
    val downPaymentPercentInput: String = "",
    val activeDownPaymentInput: String = "",
    val tenureMonths: Int = 12,
    val annualInterestInput: String = "0",
    val annualInterestSliderValue: Float = 0f,
    val isNoCostEmi: Boolean = true,
    val processingFeeInput: String = "",
    // Tab B inputs
    val monthlyBudgetInput: String = "10000",
    val budgetMonths: Int = 12,
    val startingAmountInput: String = "",
    val budgetMakingPercentInput: String = "12",
    // Tab A calculated & formatted fields
    val itemEmiResult: ItemEmiResult? = null,
    val isWeightCapped: Boolean = false,
    val monthlyEmiFormatted: String = "",
    val metalValueFormatted: String = "",
    val makingChargesFormatted: String = "",
    val gstAmountFormatted: String = "",
    val itemPriceFormatted: String = "",
    val downPaymentFormatted: String = "",
    val totalInterestFormatted: String = "",
    val processingFeeFormatted: String = "",
    val totalCostFormatted: String = "",
    val extraOverCashFormatted: String = "",
    val extraOverCashPercentText: String = "",
    val comparisonDisplays: List<EmiComparisonDisplay> = emptyList(),
    // Tab B calculated & formatted fields
    val budgetFitResult: BudgetFitResult? = null,
    val estimatedGramsFormatted: String = "0.00",
    val coin24kGramsFormatted: String = "0.00",
    val totalBudgetFormatted: String = "",
    val bandMatches: List<JewelleryWeightBandDisplay> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class JewelleryEmiViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GoldSilverApplication
    private val repository = app.repository
    private val sharedPrefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val userPrefsRepo = app.userPrefsRepository
    private val _currency = MutableStateFlow(userPrefsRepo.userPrefs.value.currencyCode)
    private var _languageTag: String = userPrefsRepo.userPrefs.value.languageTag
    private var latestRateEntity: RateEntity? = null
    private var hasReceivedRate = false

    @Volatile
    private var userMutated = false
    private var recalcJob: Job? = null
    private var persistJob: Job? = null

    private var currentPrefs = JewelleryEmiPersistedPrefs()

    private val _uiState = MutableStateFlow(buildUiState())
    val uiState: StateFlow<JewelleryEmiUiState> = _uiState.asStateFlow()

    init {
        // Observe single-source-of-truth currency + language updates from DataStore
        viewModelScope.launch {
            userPrefsRepo.userPrefs
                .map { it.currencyCode to it.languageTag }
                .distinctUntilChanged()
                .collect { (nextCurr, nextLang) ->
                    val changed = nextCurr != _currency.value || nextLang != _languageTag
                    _currency.value = nextCurr
                    _languageTag = nextLang
                    if (changed) {
                        _uiState.value = buildUiState()
                    }
                }
        }

        // Load saved tool inputs asynchronously off the main thread
        viewModelScope.launch(Dispatchers.IO) {
            val raw = sharedPrefs.getString(KEY_EMI_PREFS, null)
            if (!raw.isNullOrBlank()) {
                val restored = runCatching {
                    json.decodeFromString<JewelleryEmiPersistedPrefs>(raw)
                }.getOrNull()
                if (restored != null && !userMutated) {
                    currentPrefs = normalizePrefs(restored)
                    _uiState.value = buildUiState()
                }
            }
        }

        // Collect synchronous DisplayPrices from PriceRepository
        viewModelScope.launch {
            repository.displayPricesFlow(_currency)
                .collect { display ->
                    latestRateEntity = display.toRateEntity()
                    hasReceivedRate = true
                    _uiState.value = buildUiState()
                }
        }
    }

    fun selectTab(tab: JewelleryEmiTab) {
        if (currentPrefs.activeTab == tab.name) return
        mutateState(debounced = false) {
            it.copy(activeTab = tab.name)
        }
    }

    fun selectMetalAndPurity(metal: MetalType, purityCode: String) {
        val validPurity = when (metal) {
            MetalType.GOLD -> if (purityCode in EmiCalculator.GOLD_PURITIES) purityCode else "22K"
            MetalType.SILVER -> if (purityCode in EmiCalculator.SILVER_PURITIES) purityCode else "999"
        }
        mutateState(debounced = false) {
            it.copy(
                selectedMetal = metal.name,
                selectedPurity = validPurity
            )
        }
    }

    fun onWeightInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = EmiCalculator.MAX_WEIGHT_DECIMALS,
            maxIntegerDigits = 5
        )
        mutateInputTextImmediately(debounced = true) {
            it.copy(weightInput = sanitized)
        }
    }

    fun selectQuickWeight(grams: Int) {
        val clean = grams.coerceIn(1, 1000).toString()
        mutateState(debounced = false) {
            it.copy(weightInput = clean)
        }
    }

    fun selectMakingMode(mode: EmiMakingChargeMode) {
        if (currentPrefs.makingMode == mode.name) return
        mutateState(debounced = false) {
            it.copy(makingMode = mode.name)
        }
    }

    fun onMakingInputChanged(raw: String) {
        val mode = parseMakingMode(currentPrefs.makingMode)
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = EmiCalculator.MAX_AMOUNT_DECIMALS,
            maxIntegerDigits = if (mode == EmiMakingChargeMode.PERCENTAGE) 3 else 7
        )
        mutateInputTextImmediately(debounced = true) { prefs ->
            when (mode) {
                EmiMakingChargeMode.PERCENTAGE -> {
                    val parsed = EmiCalculator.parseNonNegativeDecimal(sanitized)
                    val clamped = if (parsed > EmiCalculator.MAX_MAKING_PERCENT) "100" else sanitized
                    prefs.copy(makingPercentInput = clamped)
                }
                EmiMakingChargeMode.PER_GRAM -> prefs.copy(makingPerGramInput = sanitized)
            }
        }
    }

    fun selectDownPaymentMode(mode: EmiDownPaymentMode) {
        if (currentPrefs.downPaymentMode == mode.name) return
        mutateState(debounced = false) {
            it.copy(downPaymentMode = mode.name)
        }
    }

    fun onDownPaymentInputChanged(raw: String) {
        val mode = parseDownPaymentMode(currentPrefs.downPaymentMode)
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = if (mode == EmiDownPaymentMode.AMOUNT) 0 else 2,
            maxIntegerDigits = if (mode == EmiDownPaymentMode.PERCENTAGE) 3 else 9
        )
        mutateInputTextImmediately(debounced = true) { prefs ->
            when (mode) {
                EmiDownPaymentMode.AMOUNT -> prefs.copy(downPaymentAmountInput = sanitized)
                EmiDownPaymentMode.PERCENTAGE -> {
                    val parsed = EmiCalculator.parseNonNegativeDecimal(sanitized)
                    val clamped = if (parsed > BigDecimal("100")) "100" else sanitized
                    prefs.copy(downPaymentPercentInput = clamped)
                }
            }
        }
    }

    fun selectTenureMonths(months: Int) {
        val safeMonths = months.coerceIn(1, 60)
        mutateState(debounced = false) {
            it.copy(tenureMonths = safeMonths)
        }
    }

    fun onInterestRateInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = 2,
            maxIntegerDigits = 2
        )
        val parsed = EmiCalculator.parseNonNegativeDecimal(sanitized)
        val clamped = if (parsed > EmiCalculator.MAX_INTEREST_PA) "36" else sanitized
        mutateInputTextImmediately(debounced = true) {
            it.copy(annualInterestInput = clamped)
        }
    }

    fun onInterestRateSliderChanged(value: Float) {
        val snappedHalf = (value.coerceIn(0f, 24f) * 2f).roundToInt() / 2f
        val formatted = if (snappedHalf % 1f == 0f) {
            snappedHalf.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", snappedHalf)
        }
        mutateState(debounced = false) {
            it.copy(annualInterestInput = formatted)
        }
    }

    fun onProcessingFeeInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = 0,
            maxIntegerDigits = 7
        )
        mutateInputTextImmediately(debounced = true) {
            it.copy(processingFeeInput = sanitized)
        }
    }

    fun onMonthlyBudgetInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = 0,
            maxIntegerDigits = 9
        )
        mutateInputTextImmediately(debounced = true) {
            it.copy(monthlyBudgetInput = sanitized)
        }
    }

    fun selectQuickBudget(amount: Int) {
        mutateState(debounced = false) {
            it.copy(monthlyBudgetInput = amount.coerceAtLeast(0).toString())
        }
    }

    fun onBudgetMonthsChanged(months: Int) {
        val safe = months.coerceIn(EmiCalculator.MIN_BUDGET_MONTHS, EmiCalculator.MAX_BUDGET_MONTHS)
        mutateState(debounced = false) {
            it.copy(budgetMonths = safe)
        }
    }

    fun onStartingAmountInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = 0,
            maxIntegerDigits = 9
        )
        mutateInputTextImmediately(debounced = true) {
            it.copy(startingAmountInput = sanitized)
        }
    }

    fun onBudgetMakingInputChanged(raw: String) {
        val sanitized = EmiCalculator.sanitizeDecimalInput(
            raw = raw,
            maxDecimals = 2,
            maxIntegerDigits = 3
        )
        val parsed = EmiCalculator.parseNonNegativeDecimal(sanitized)
        val clamped = if (parsed > EmiCalculator.MAX_MAKING_PERCENT) "100" else sanitized
        mutateInputTextImmediately(debounced = true) {
            it.copy(budgetMakingPercentInput = clamped)
        }
    }

    private fun mutateState(
        debounced: Boolean,
        transform: (JewelleryEmiPersistedPrefs) -> JewelleryEmiPersistedPrefs
    ) {
        userMutated = true
        currentPrefs = transform(currentPrefs)
        if (!debounced) {
            recalcJob?.cancel()
            _uiState.value = buildUiState()
            schedulePersist()
        } else {
            recalcJob?.cancel()
            recalcJob = viewModelScope.launch {
                delay(TEXT_DEBOUNCE_MS)
                _uiState.value = buildUiState()
                schedulePersist()
            }
        }
    }

    /**
     * Reflects text edits in the Compose TextField immediately (preventing cursor jumps),
     * while debouncing the calculation & preference persistence by [TEXT_DEBOUNCE_MS].
     */
    private fun mutateInputTextImmediately(
        debounced: Boolean,
        transform: (JewelleryEmiPersistedPrefs) -> JewelleryEmiPersistedPrefs
    ) {
        userMutated = true
        currentPrefs = transform(currentPrefs)
        val currentState = _uiState.value
        val makingMode = parseMakingMode(currentPrefs.makingMode)
        val downPaymentMode = parseDownPaymentMode(currentPrefs.downPaymentMode)
        val interestVal = EmiCalculator.parseNonNegativeDecimal(currentPrefs.annualInterestInput)
        _uiState.value = currentState.copy(
            weightInput = currentPrefs.weightInput,
            makingPercentInput = currentPrefs.makingPercentInput,
            makingPerGramInput = currentPrefs.makingPerGramInput,
            activeMakingInput = if (makingMode == EmiMakingChargeMode.PERCENTAGE) {
                currentPrefs.makingPercentInput
            } else {
                currentPrefs.makingPerGramInput
            },
            downPaymentAmountInput = currentPrefs.downPaymentAmountInput,
            downPaymentPercentInput = currentPrefs.downPaymentPercentInput,
            activeDownPaymentInput = if (downPaymentMode == EmiDownPaymentMode.AMOUNT) {
                currentPrefs.downPaymentAmountInput
            } else {
                currentPrefs.downPaymentPercentInput
            },
            annualInterestInput = currentPrefs.annualInterestInput,
            annualInterestSliderValue = interestVal.toFloat().coerceIn(0f, 24f),
            isNoCostEmi = interestVal.compareTo(BigDecimal.ZERO) == 0,
            processingFeeInput = currentPrefs.processingFeeInput,
            monthlyBudgetInput = currentPrefs.monthlyBudgetInput,
            startingAmountInput = currentPrefs.startingAmountInput,
            budgetMakingPercentInput = currentPrefs.budgetMakingPercentInput
        )

        recalcJob?.cancel()
        if (!debounced) {
            _uiState.value = buildUiState()
            schedulePersist()
        } else {
            recalcJob = viewModelScope.launch {
                delay(TEXT_DEBOUNCE_MS)
                _uiState.value = buildUiState()
                schedulePersist()
            }
        }
    }

    private fun schedulePersist() {
        val snapshot = currentPrefs
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            delay(180L)
            val encoded = runCatching { json.encodeToString(snapshot) }.getOrNull() ?: return@launch
            sharedPrefs.edit().putString(KEY_EMI_PREFS, encoded).apply()
        }
    }

    private fun buildUiState(): JewelleryEmiUiState {
        val curr = _currency.value
        val lang = _languageTag
        val formatters = LocaleFormatters.forTagAndCurrency(lang, curr)
        val taxConfig = TaxConfig.forCurrency(curr)
        val symbol = formatters.currencySymbol.trim()
        val prefs = currentPrefs
        val activeTab = parseTab(prefs.activeTab)
        val metal = parseMetal(prefs.selectedMetal)
        val purity = when (metal) {
            MetalType.GOLD -> if (prefs.selectedPurity in EmiCalculator.GOLD_PURITIES) prefs.selectedPurity else "22K"
            MetalType.SILVER -> if (prefs.selectedPurity in EmiCalculator.SILVER_PURITIES) prefs.selectedPurity else "999"
        }
        val makingMode = parseMakingMode(prefs.makingMode)
        val downPaymentMode = parseDownPaymentMode(prefs.downPaymentMode)

        val rateEntity = latestRateEntity
        val gold24kSpot = if (rateEntity != null && rateEntity.goldPrice24k > 0.0) {
            BigDecimal.valueOf(rateEntity.goldPrice24k)
        } else {
            BigDecimal.ZERO
        }
        val silver999Spot = if (rateEntity != null && rateEntity.silverPrice > 0.0) {
            BigDecimal.valueOf(rateEntity.silverPrice)
        } else {
            BigDecimal.ZERO
        }
        val baseSpot = if (metal == MetalType.GOLD) gold24kSpot else silver999Spot
        val activePurityRate = EmiCalculator.computePurityRate(metal, purity, baseSpot)

        val activeMakingText = if (makingMode == EmiMakingChargeMode.PERCENTAGE) {
            prefs.makingPercentInput
        } else {
            prefs.makingPerGramInput
        }
        val activeDownText = if (downPaymentMode == EmiDownPaymentMode.AMOUNT) {
            prefs.downPaymentAmountInput
        } else {
            prefs.downPaymentPercentInput
        }

        val interestPercent = EmiCalculator.parseNonNegativeDecimal(prefs.annualInterestInput)
        val fee = EmiCalculator.parseNonNegativeDecimal(prefs.processingFeeInput)

        val itemResult = if (hasReceivedRate) {
            EmiCalculator.calculateItemEmi(
                ItemEmiInput(
                    metal = metal,
                    purityCode = purity,
                    weightGrams = EmiCalculator.parseNonNegativeDecimal(prefs.weightInput),
                    ratePerGram = activePurityRate,
                    makingInput = EmiCalculator.parseNonNegativeDecimal(activeMakingText),
                    makingMode = makingMode,
                    downPaymentInput = EmiCalculator.parseNonNegativeDecimal(activeDownText),
                    downPaymentMode = downPaymentMode,
                    tenureMonths = prefs.tenureMonths,
                    annualInterestPercent = interestPercent,
                    processingFee = fee,
                    currency = curr,
                    taxPercent = taxConfig.defaultPercent
                )
            )
        } else {
            null
        }

        val budgetResult = if (hasReceivedRate) {
            EmiCalculator.calculateBudgetFit(
                BudgetFitInput(
                    metal = metal,
                    purityCode = purity,
                    monthlyBudget = EmiCalculator.parseNonNegativeDecimal(prefs.monthlyBudgetInput),
                    months = prefs.budgetMonths,
                    startingAmount = EmiCalculator.parseNonNegativeDecimal(prefs.startingAmountInput),
                    purityRatePerGram = activePurityRate,
                    gold24kRatePerGram = gold24kSpot,
                    makingPercent = EmiCalculator.parseNonNegativeDecimal(prefs.budgetMakingPercentInput),
                    taxPercent = taxConfig.defaultPercent
                )
            )
        } else {
            null
        }

        val timestampText = rateEntity?.timestamp?.takeIf { it > 0L }?.let { ts ->
            formatters.formatDateTimeMedium(ts)
        }.orEmpty()

        val fmt0: (BigDecimal) -> String = { amount ->
            formatters.formatCurrency(amount, decimals = 0, isolateRtl = true)
        }

        val extraPctStr = itemResult?.extraOverCashPercent?.let { pct ->
            formatters.formatPercent(pct, decimals = 1, signed = false, isolateRtl = true)
        } ?: formatters.formatPercent(BigDecimal.ZERO, decimals = 0, signed = false, isolateRtl = true)

        return JewelleryEmiUiState(
            activeTab = activeTab,
            selectedMetal = metal,
            selectedPurity = purity,
            currency = curr,
            currencySymbol = symbol,
            isRateLoading = !hasReceivedRate,
            isRateFromLiveOrCache = rateEntity != null && rateEntity.id > 0,
            lastUpdatedFormatted = timestampText,
            gold24kSpot = gold24kSpot,
            activePurityRatePerGram = activePurityRate,
            activePurityRateFormatted = fmt0(activePurityRate),
            weightInput = prefs.weightInput,
            makingMode = makingMode,
            makingPercentInput = prefs.makingPercentInput,
            makingPerGramInput = prefs.makingPerGramInput,
            activeMakingInput = activeMakingText,
            downPaymentMode = downPaymentMode,
            downPaymentAmountInput = prefs.downPaymentAmountInput,
            downPaymentPercentInput = prefs.downPaymentPercentInput,
            activeDownPaymentInput = activeDownText,
            tenureMonths = prefs.tenureMonths,
            annualInterestInput = prefs.annualInterestInput,
            annualInterestSliderValue = interestPercent.toFloat().coerceIn(0f, 24f),
            isNoCostEmi = interestPercent.compareTo(BigDecimal.ZERO) == 0,
            processingFeeInput = prefs.processingFeeInput,
            monthlyBudgetInput = prefs.monthlyBudgetInput,
            budgetMonths = prefs.budgetMonths,
            startingAmountInput = prefs.startingAmountInput,
            budgetMakingPercentInput = prefs.budgetMakingPercentInput,
            itemEmiResult = itemResult,
            isWeightCapped = itemResult?.isWeightCapped == true,
            monthlyEmiFormatted = itemResult?.let { fmt0(it.monthlyEmi) } ?: fmt0(BigDecimal.ZERO),
            metalValueFormatted = itemResult?.let { fmt0(it.metalValue) } ?: fmt0(BigDecimal.ZERO),
            makingChargesFormatted = itemResult?.let { fmt0(it.makingCharges) } ?: fmt0(BigDecimal.ZERO),
            gstAmountFormatted = itemResult?.let { fmt0(it.gstAmount) } ?: fmt0(BigDecimal.ZERO),
            itemPriceFormatted = itemResult?.let { fmt0(it.itemPrice) } ?: fmt0(BigDecimal.ZERO),
            downPaymentFormatted = itemResult?.let { fmt0(it.downPaymentAmount) } ?: fmt0(BigDecimal.ZERO),
            totalInterestFormatted = itemResult?.let { fmt0(it.totalInterest) } ?: fmt0(BigDecimal.ZERO),
            processingFeeFormatted = itemResult?.let { fmt0(it.processingFee) } ?: fmt0(BigDecimal.ZERO),
            totalCostFormatted = itemResult?.let { fmt0(it.totalCost) } ?: fmt0(BigDecimal.ZERO),
            extraOverCashFormatted = itemResult?.let { fmt0(it.extraOverCashPrice) } ?: fmt0(BigDecimal.ZERO),
            extraOverCashPercentText = extraPctStr,
            comparisonDisplays = itemResult?.comparisonStrips?.map { strip ->
                EmiComparisonDisplay(
                    months = strip.months,
                    monthlyEmiFormatted = fmt0(strip.monthlyEmi),
                    totalCostFormatted = fmt0(strip.totalCost)
                )
            } ?: emptyList(),
            budgetFitResult = budgetResult,
            estimatedGramsFormatted = budgetResult?.let {
                formatters.formatNumber(it.estimatedGrams, minDecimals = 2, maxDecimals = 2, isolateRtl = false)
            } ?: formatters.formatNumber(BigDecimal.ZERO, minDecimals = 2, maxDecimals = 2, isolateRtl = false),
            coin24kGramsFormatted = budgetResult?.let {
                formatters.formatNumber(it.coin24kGrams, minDecimals = 2, maxDecimals = 2, isolateRtl = false)
            } ?: formatters.formatNumber(BigDecimal.ZERO, minDecimals = 2, maxDecimals = 2, isolateRtl = false),
            totalBudgetFormatted = budgetResult?.let { fmt0(it.totalBudget) } ?: fmt0(BigDecimal.ZERO),
            bandMatches = budgetResult?.bandMatches?.map {
                JewelleryWeightBandDisplay(
                    id = it.band.id,
                    label = it.band.label,
                    rangeLabel = it.band.weightRangeLabel,
                    isMatch = it.isMatch
                )
            } ?: emptyList()
        )
    }

    private fun readCurrencyPref(): String =
        CurrencyFormatter.normalizeDisplayCurrency(userPrefsRepo.userPrefs.value.currencyCode)

    private fun normalizePrefs(raw: JewelleryEmiPersistedPrefs): JewelleryEmiPersistedPrefs {
        val metal = parseMetal(raw.selectedMetal)
        val validPurity = when (metal) {
            MetalType.GOLD -> if (raw.selectedPurity in EmiCalculator.GOLD_PURITIES) raw.selectedPurity else "22K"
            MetalType.SILVER -> if (raw.selectedPurity in EmiCalculator.SILVER_PURITIES) raw.selectedPurity else "999"
        }
        return raw.copy(
            selectedMetal = metal.name,
            selectedPurity = validPurity,
            tenureMonths = if (raw.tenureMonths in EmiCalculator.TENURE_OPTIONS_MONTHS) raw.tenureMonths else 12,
            budgetMonths = raw.budgetMonths.coerceIn(
                EmiCalculator.MIN_BUDGET_MONTHS,
                EmiCalculator.MAX_BUDGET_MONTHS
            )
        )
    }

    private fun parseTab(raw: String): JewelleryEmiTab =
        JewelleryEmiTab.entries.firstOrNull { it.name == raw } ?: JewelleryEmiTab.EMI_FOR_ITEM

    private fun parseMetal(raw: String): MetalType =
        MetalType.entries.firstOrNull { it.name == raw } ?: MetalType.GOLD

    private fun parseMakingMode(raw: String): EmiMakingChargeMode =
        EmiMakingChargeMode.entries.firstOrNull { it.name == raw } ?: EmiMakingChargeMode.PERCENTAGE

    private fun parseDownPaymentMode(raw: String): EmiDownPaymentMode =
        EmiDownPaymentMode.entries.firstOrNull { it.name == raw } ?: EmiDownPaymentMode.AMOUNT

    companion object {
        private const val PREFS_NAME = "gold_silver_prefs"
        private const val KEY_EMI_PREFS = "jewellery_emi_state_v1"
        private const val TEXT_DEBOUNCE_MS = 120L
    }
}
