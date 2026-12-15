package com.goldsilver.livecalc.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.goldsilver.livecalc.domain.loan.LoanCalculationInput
import com.goldsilver.livecalc.domain.loan.LoanCalculationResult
import com.goldsilver.livecalc.domain.loan.LoanCalculator
import com.goldsilver.livecalc.domain.loan.LoanCollateralForm
import com.goldsilver.livecalc.domain.loan.LoanInputValidationError
import com.goldsilver.livecalc.domain.loan.LoanRepaymentMode
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.math.RoundingMode

@Immutable
data class LoanEstimatorUiState(
    val selectedMetal: MetalType = MetalType.GOLD,
    val selectedForm: LoanCollateralForm = LoanCollateralForm.ORNAMENTS,
    val selectedPurity: String = "22K",
    val weightInput: String = LoanCalculator.DEFAULT_GOLD_WEIGHT_INPUT,
    val customRateOverride: String? = null,
    val isRateEditable: Boolean = false,
    val repaymentMode: LoanRepaymentMode = LoanRepaymentMode.MONTHLY_EMI,
    val tenureMonths: Int = LoanCalculator.DEFAULT_EMI_TENURE_MONTHS,
    val interestRatePa: BigDecimal = LoanCalculator.DEFAULT_INTEREST_RATE_PA,
    val currency: String = "INR",
    val currencySymbol: String = "₹",
    val displayedRateText: String = "",
    val isUsingLiveRate: Boolean = true,
    val weightError: LoanInputValidationError? = null,
    val rateError: LoanInputValidationError? = null,
    val result: LoanCalculationResult,
    val heroEligibleFormatted: String = "",
    val heroAssessedFormatted: String = "",
    val formattedWeightLimit: String = "",
    val primaryBreakdownFormatted: String = "",
    val bulletMaturitySummaryFormatted: String = "",
    val maxPrincipalOrMaturityFormatted: String = "",
    val totalInterestFormatted: String = "",
    val eligibleWeightText: String = "",
    val formattedInterestRatePa: String = "10.5"
)

/**
 * ViewModel owning state and pure-BigDecimal RBI calculation orchestration for [GoldSilverLoanScreen].
 */
class LoanEstimatorViewModel : ViewModel() {

    private var gold24kSpot: BigDecimal = BigDecimal.ZERO
    private var silver999Spot: BigDecimal = BigDecimal.ZERO

    private var metal: MetalType = MetalType.GOLD
    private var form: LoanCollateralForm = LoanCollateralForm.ORNAMENTS
    private var purityCode: String = "22K"
    private var weightInput: String = LoanCalculator.DEFAULT_GOLD_WEIGHT_INPUT
    private var customRateOverride: String? = null
    private var isRateEditable: Boolean = false
    private var repaymentMode: LoanRepaymentMode = LoanRepaymentMode.MONTHLY_EMI
    private var tenureMonths: Int = LoanCalculator.DEFAULT_EMI_TENURE_MONTHS
    private var interestRatePa: BigDecimal = LoanCalculator.DEFAULT_INTEREST_RATE_PA
    private var currency: String = "INR"
    private var languageTag: String = "en"

    private val _uiState = MutableStateFlow(buildUiState())
    val uiState: StateFlow<LoanEstimatorUiState> = _uiState.asStateFlow()

    fun syncMarketData(
        gold24kPrice: Double,
        silver999Price: Double,
        currencyCode: String = "INR",
        languageTag: String = this.languageTag
    ) {
        val nextGold = if (gold24kPrice.isFinite() && gold24kPrice > 0.0) {
            BigDecimal.valueOf(gold24kPrice).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
        val nextSilver = if (silver999Price.isFinite() && silver999Price > 0.0) {
            BigDecimal.valueOf(silver999Price).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
        // RBI Gold & Silver Collateral Directions (2025) apply explicitly in INR regardless of app display currency
        val cleanCurrency = "INR"
        val cleanLang = languageTag.ifBlank { "en" }
        if (nextGold.compareTo(gold24kSpot) == 0 &&
            nextSilver.compareTo(silver999Spot) == 0 &&
            cleanCurrency == currency &&
            cleanLang == this.languageTag
        ) {
            return
        }
        gold24kSpot = nextGold
        silver999Spot = nextSilver
        currency = cleanCurrency
        this.languageTag = cleanLang
        publish()
    }

    fun selectMetalAndPurity(nextMetal: MetalType, nextPurity: String) {
        val metalChanged = metal != nextMetal
        metal = nextMetal
        purityCode = nextPurity
        if (metalChanged) {
            if (nextMetal == MetalType.GOLD && weightInput == LoanCalculator.DEFAULT_SILVER_WEIGHT_INPUT) {
                weightInput = LoanCalculator.DEFAULT_GOLD_WEIGHT_INPUT
            } else if (nextMetal == MetalType.SILVER && weightInput == LoanCalculator.DEFAULT_GOLD_WEIGHT_INPUT) {
                weightInput = LoanCalculator.DEFAULT_SILVER_WEIGHT_INPUT
            }
        }
        customRateOverride = null
        isRateEditable = false
        publish()
    }

    fun selectCollateralForm(nextForm: LoanCollateralForm) {
        form = nextForm
        if (nextForm == LoanCollateralForm.COINS) {
            val coinPurity = if (metal == MetalType.GOLD) "24K" else "999"
            if (purityCode != coinPurity) {
                purityCode = coinPurity
                customRateOverride = null
                isRateEditable = false
            }
        }
        publish()
    }

    fun onWeightInputChanged(raw: String) {
        val sanitized = LoanCalculator.sanitizeDecimalInput(raw, LoanCalculator.MAX_WEIGHT_DECIMALS)
        if (sanitized == weightInput) return
        weightInput = sanitized
        publish()
    }

    fun activateRateEdit() {
        if (customRateOverride == null) {
            customRateOverride = _uiState.value.displayedRateText
        }
        isRateEditable = true
        publish()
    }

    fun onRateInputChanged(raw: String) {
        val sanitized = LoanCalculator.sanitizeDecimalInput(raw, LoanCalculator.MAX_RATE_DECIMALS)
        if (sanitized == customRateOverride) return
        customRateOverride = sanitized
        publish()
    }

    fun resetToLiveRate() {
        customRateOverride = null
        isRateEditable = false
        publish()
    }

    fun selectRepaymentMode(nextMode: LoanRepaymentMode) {
        repaymentMode = nextMode
        if (nextMode == LoanRepaymentMode.BULLET_REPAYMENT && tenureMonths > LoanCalculator.MAX_BULLET_TENURE_MONTHS) {
            tenureMonths = LoanCalculator.MAX_BULLET_TENURE_MONTHS
        }
        publish()
    }

    fun onTenureChanged(months: Int) {
        val maxTenure = if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
            LoanCalculator.MAX_EMI_TENURE_MONTHS
        } else {
            LoanCalculator.MAX_BULLET_TENURE_MONTHS
        }
        val clamped = months.coerceIn(LoanCalculator.MIN_TENURE_MONTHS, maxTenure)
        if (clamped == tenureMonths) return
        tenureMonths = clamped
        publish()
    }

    fun onInterestRateChanged(ratePercent: Double) {
        val snapped = ((ratePercent * 2.0).let { kotlin.math.round(it) } / 2.0)
            .coerceIn(LoanCalculator.MIN_INTEREST_RATE_PA, LoanCalculator.MAX_INTEREST_RATE_PA)
        val nextRate = BigDecimal.valueOf(snapped).setScale(1, RoundingMode.HALF_UP)
        if (nextRate.compareTo(interestRatePa) == 0) return
        interestRatePa = nextRate
        publish()
    }

    private fun publish() {
        _uiState.value = buildUiState()
    }

    private fun buildUiState(): LoanEstimatorUiState {
        val spot = if (metal == MetalType.GOLD) gold24kSpot else silver999Spot
        val livePurityRate = LoanCalculator.computePurityRate(metal, purityCode, spot)
        val usingLive = customRateOverride == null
        val displayedRateText = customRateOverride ?: if (livePurityRate > BigDecimal.ZERO) {
            livePurityRate.setScale(2, RoundingMode.HALF_UP).toPlainString()
        } else {
            ""
        }

        val (validWeight, weightErr) = LoanCalculator.validateWeightInput(weightInput)
        val (validRate, rateErr) = if (usingLive) {
            if (livePurityRate > BigDecimal.ZERO) livePurityRate to null
            else null to LoanInputValidationError.RATE_INVALID_OR_EMPTY
        } else {
            LoanCalculator.validateRateInput(customRateOverride.orEmpty())
        }

        val effectiveWeight = if (weightErr == null && validWeight != null) validWeight else BigDecimal.ZERO
        val effectiveRate = if (rateErr == null && validRate != null) validRate else BigDecimal.ZERO

        val calcResult = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = metal,
                form = form,
                purityCode = purityCode,
                enteredWeightGrams = effectiveWeight,
                ratePerGram = effectiveRate,
                repaymentMode = repaymentMode,
                tenureMonths = tenureMonths,
                annualInterestPercent = interestRatePa
            )
        )

        val primaryAmount = if (calcResult.repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
            calcResult.monthlyEmi
        } else {
            calcResult.totalPayable
        }
        val maxPrincipalOrMaturity = if (calcResult.repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
            calcResult.maxEligiblePrincipal
        } else {
            calcResult.totalPayable
        }
        val formatters = LocaleFormatters.forTagAndCurrency(languageTag, currency)
        val cleanEligibleWeight = calcResult.eligibleWeightGrams.stripTrailingZeros().toPlainString()
        val weightLimitFormatted = if (calcResult.isWeightCapped) {
            formatters.formatInteger(calcResult.maxAllowedWeightGrams.toLong())
        } else {
            ""
        }
        val currencySymbol = formatters.currencySymbol.trim()

        return LoanEstimatorUiState(
            selectedMetal = metal,
            selectedForm = form,
            selectedPurity = purityCode,
            weightInput = weightInput,
            customRateOverride = customRateOverride,
            isRateEditable = isRateEditable,
            repaymentMode = repaymentMode,
            tenureMonths = calcResult.tenureMonths,
            interestRatePa = interestRatePa,
            currency = currency,
            currencySymbol = currencySymbol,
            displayedRateText = displayedRateText,
            isUsingLiveRate = usingLive,
            weightError = weightErr,
            rateError = if (!usingLive) rateErr else null,
            result = calcResult,
            heroEligibleFormatted = formatters.formatCurrency(calcResult.maxEligiblePrincipal, decimals = 2),
            heroAssessedFormatted = formatters.formatCurrency(calcResult.collateralValue, decimals = 2),
            formattedWeightLimit = weightLimitFormatted,
            primaryBreakdownFormatted = formatters.formatCurrency(primaryAmount, decimals = 2),
            bulletMaturitySummaryFormatted = formatters.formatCurrency(calcResult.totalPayable, decimals = 0),
            maxPrincipalOrMaturityFormatted = formatters.formatCurrency(maxPrincipalOrMaturity, decimals = 2),
            totalInterestFormatted = formatters.formatCurrency(calcResult.totalInterest, decimals = 2),
            eligibleWeightText = cleanEligibleWeight,
            formattedInterestRatePa = formatters.formatNumber(interestRatePa, minDecimals = 1, maxDecimals = 1)
        )
    }
}
