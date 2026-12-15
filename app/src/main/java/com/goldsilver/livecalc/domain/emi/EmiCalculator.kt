package com.goldsilver.livecalc.domain.emi

import com.goldsilver.livecalc.calculator.PriceCalculator
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class JewelleryEmiTab {
    EMI_FOR_ITEM,
    BUDGET_FIT
}

enum class EmiMakingChargeMode {
    PERCENTAGE,
    PER_GRAM
}

enum class EmiDownPaymentMode {
    AMOUNT,
    PERCENTAGE
}

/**
 * Configurable jewellery category weight band for Budget Fit recommendations.
 */
data class JewelleryWeightBand(
    val id: String,
    val label: String,
    val weightRangeLabel: String,
    val minGrams: Double,
    val maxGrams: Double?
) {
    fun matches(grams: Double): Boolean {
        if (grams <= 0.0 || grams < minGrams) return false
        return maxGrams == null || grams <= maxGrams
    }
}

data class JewelleryWeightBandMatch(
    val band: JewelleryWeightBand,
    val isMatch: Boolean
)

data class EmiTenureComparison(
    val months: Int,
    val monthlyEmi: BigDecimal,
    val totalCost: BigDecimal
)

data class ItemEmiInput(
    val metal: MetalType,
    val purityCode: String,
    val weightGrams: BigDecimal,
    val ratePerGram: BigDecimal,
    val makingInput: BigDecimal,
    val makingMode: EmiMakingChargeMode,
    val downPaymentInput: BigDecimal,
    val downPaymentMode: EmiDownPaymentMode,
    val tenureMonths: Int,
    val annualInterestPercent: BigDecimal,
    val processingFee: BigDecimal = BigDecimal.ZERO,
    val currency: String = "INR",
    val taxPercent: BigDecimal = BigDecimal("3")
)

data class ItemEmiResult(
    val metal: MetalType,
    val purityCode: String,
    val enteredWeightGrams: BigDecimal,
    val effectiveWeightGrams: BigDecimal,
    val isWeightCapped: Boolean,
    val ratePerGram: BigDecimal,
    val metalValue: BigDecimal,
    val makingCharges: BigDecimal,
    val gstAmount: BigDecimal,
    val itemPrice: BigDecimal,
    val downPaymentAmount: BigDecimal,
    val isFullyCoveredByDownPayment: Boolean,
    val principalAmount: BigDecimal,
    val tenureMonths: Int,
    val annualInterestPercent: BigDecimal,
    val monthlyEmi: BigDecimal,
    val totalInterest: BigDecimal,
    val processingFee: BigDecimal,
    val totalCost: BigDecimal,
    val extraOverCashPrice: BigDecimal,
    val extraOverCashPercent: BigDecimal,
    val comparisonStrips: List<EmiTenureComparison>
)

data class BudgetFitInput(
    val metal: MetalType,
    val purityCode: String,
    val monthlyBudget: BigDecimal,
    val months: Int,
    val startingAmount: BigDecimal,
    val purityRatePerGram: BigDecimal,
    val gold24kRatePerGram: BigDecimal,
    val makingPercent: BigDecimal,
    val weightBands: List<JewelleryWeightBand> = EmiCalculator.DEFAULT_WEIGHT_BANDS,
    val taxPercent: BigDecimal = BigDecimal("3")
)

data class BudgetFitResult(
    val metal: MetalType,
    val purityCode: String,
    val monthlyBudget: BigDecimal,
    val months: Int,
    val startingAmount: BigDecimal,
    val totalBudget: BigDecimal,
    val purityRatePerGram: BigDecimal,
    val gold24kRatePerGram: BigDecimal,
    val makingPercent: BigDecimal,
    val effectivePricePerGram: BigDecimal,
    val estimatedGrams: BigDecimal,
    val coin24kGrams: BigDecimal,
    val bandMatches: List<JewelleryWeightBandMatch>
)

/**
 * Pure Kotlin BigDecimal calculation engine for "Jewellery EMI / Budget Fit".
 * Zero Android framework dependencies. Reuses [PriceCalculator] for metal + making + 3% GST parity
 * with the Gold and Silver calculators.
 */
object EmiCalculator {

    private val MONEY_ZERO = BigDecimal("0.00")
    private val GRAMS_ZERO = BigDecimal("0.00")
    private val HUNDRED = BigDecimal("100")
    private val TWELVE = BigDecimal("12")
    private val THREE_PERCENT_GST = BigDecimal("3")
    private val GST_MULTIPLIER = BigDecimal("1.03")
    private val MATH_CTX = MathContext.DECIMAL128

    val MAX_WEIGHT_GRAMS: BigDecimal = BigDecimal("1000")
    val MAX_MAKING_PERCENT: BigDecimal = BigDecimal("100")
    val MAX_INTEREST_PA: BigDecimal = BigDecimal("36")
    const val MIN_BUDGET_MONTHS = 3
    const val MAX_BUDGET_MONTHS = 36

    const val MAX_WEIGHT_DECIMALS = 3
    const val MAX_AMOUNT_DECIMALS = 2

    val GOLD_PURITIES: List<String> = listOf("24K", "22K", "18K", "14K")
    val SILVER_PURITIES: List<String> = listOf("999", "925")

    val QUICK_WEIGHT_CHIPS_GRAMS: List<Int> = listOf(5, 10, 20, 50)
    val TENURE_OPTIONS_MONTHS: List<Int> = listOf(3, 6, 9, 12, 18, 24)
    val COMPARISON_TENURES_MONTHS: List<Int> = listOf(6, 12, 24)
    val QUICK_BUDGET_CHIPS: List<Int> = listOf(2_000, 5_000, 10_000, 25_000)

    val DEFAULT_WEIGHT_BANDS: List<JewelleryWeightBand> = listOf(
        JewelleryWeightBand("nose_pin_studs", "Nose pin / Studs", "1–4g", 1.0, 4.0),
        JewelleryWeightBand("ring", "Ring", "2–6g", 2.0, 6.0),
        JewelleryWeightBand("pendant_earrings", "Pendant / Earrings", "4–10g", 4.0, 10.0),
        JewelleryWeightBand("chain", "Chain", "8–20g", 8.0, 20.0),
        JewelleryWeightBand("bangle", "Bangle", "10–25g", 10.0, 25.0),
        JewelleryWeightBand("necklace_set", "Necklace / Set", "20g+", 20.0, null)
    )

    fun sanitizeDecimalInput(
        raw: String,
        maxDecimals: Int = MAX_AMOUNT_DECIMALS,
        maxIntegerDigits: Int = 9
    ): String {
        val cleaned = raw.replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty()) return ""
        val sb = StringBuilder()
        var hasDot = false
        var intCount = 0
        var decCount = 0
        for (ch in cleaned) {
            when {
                ch.isDigit() -> {
                    if (!hasDot) {
                        if (intCount < maxIntegerDigits) {
                            sb.append(ch)
                            intCount++
                        }
                    } else if (decCount < maxDecimals) {
                        sb.append(ch)
                        decCount++
                    }
                }
                ch == '.' && !hasDot && maxDecimals > 0 -> {
                    if (sb.isEmpty()) {
                        sb.append("0.")
                        intCount = 1
                    } else {
                        sb.append('.')
                    }
                    hasDot = true
                }
            }
        }
        val result = sb.toString()
        // Strip redundant leading integer zero (e.g. "020" -> "20"), keeping "0" and "0.5"
        if (!hasDot && result.length > 1 && result.startsWith("0")) {
            val trimmed = result.trimStart('0')
            return trimmed.ifEmpty { "0" }
        }
        return result
    }

    fun parseNonNegativeDecimal(raw: String): BigDecimal {
        val parsed = MetalCalculator.parseDecimalInput(raw) ?: return BigDecimal.ZERO
        return if (parsed < BigDecimal.ZERO) BigDecimal.ZERO else parsed
    }

    fun computePurityRate(
        metal: MetalType,
        purityCode: String,
        baseSpot24kOr999: BigDecimal
    ): BigDecimal = MetalCalculator.computePurityRate(metal, purityCode, baseSpot24kOr999)

    fun calculateItemEmi(input: ItemEmiInput): ItemEmiResult {
        val nonNegativeWeight = clampNonNegative(input.weightGrams)
        val isWeightCapped = nonNegativeWeight > MAX_WEIGHT_GRAMS
        val effectiveWeight = if (isWeightCapped) MAX_WEIGHT_GRAMS else nonNegativeWeight

        val cleanRate = clampNonNegative(input.ratePerGram).setScale(2, RoundingMode.HALF_UP)
        val cleanMaking = clampNonNegative(input.makingInput).let { making ->
            if (input.makingMode == EmiMakingChargeMode.PERCENTAGE && making > MAX_MAKING_PERCENT) {
                MAX_MAKING_PERCENT
            } else {
                making
            }
        }

        val cleanTaxPercent = clampNonNegative(input.taxPercent)

        // Reuse Gold/Silver Calculator pricing engine so Metal Value + Making + tax match identically
        val priceCalc = PriceCalculator.calculate(
            metal = input.metal,
            purityCode = input.purityCode,
            ratePerGram = cleanRate,
            isCustomRate = false,
            weight = effectiveWeight,
            unit = WeightUnit.GRAM,
            makingChargeInput = cleanMaking,
            isMakingPercentage = (input.makingMode == EmiMakingChargeMode.PERCENTAGE),
            gstPercent = cleanTaxPercent,
            currency = input.currency
        )

        val metalValue = priceCalc.metalValue
        val makingCharges = priceCalc.makingCharges
        val gstAmount = priceCalc.gstAmount
        val itemPrice = priceCalc.totalPayable

        val rawDownPaymentInput = clampNonNegative(input.downPaymentInput)
        val computedDownPayment = when (input.downPaymentMode) {
            EmiDownPaymentMode.AMOUNT -> rawDownPaymentInput.setScale(2, RoundingMode.HALF_UP)
            EmiDownPaymentMode.PERCENTAGE -> {
                val pct = if (rawDownPaymentInput > HUNDRED) HUNDRED else rawDownPaymentInput
                itemPrice.multiply(pct).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            }
        }

        val isFullyCovered = itemPrice > MONEY_ZERO && computedDownPayment >= itemPrice
        val appliedDownPayment = if (computedDownPayment > itemPrice) itemPrice else computedDownPayment
        val principal = itemPrice.subtract(appliedDownPayment).let {
            if (it <= BigDecimal.ZERO) MONEY_ZERO else it.setScale(2, RoundingMode.HALF_UP)
        }

        val safeTenure = input.tenureMonths.coerceIn(1, 60)
        val cleanAnnualRate = clampNonNegative(input.annualInterestPercent).let {
            if (it > MAX_INTEREST_PA) MAX_INTEREST_PA else it
        }
        val cleanFee = clampNonNegative(input.processingFee).setScale(2, RoundingMode.HALF_UP)

        val (monthlyEmi, totalInterest, totalCost) = computeEmiMetrics(
            principal = principal,
            appliedDownPayment = appliedDownPayment,
            annualInterestPercent = cleanAnnualRate,
            months = safeTenure,
            processingFee = cleanFee
        )

        val extraOverCash = totalCost.subtract(itemPrice).let {
            if (it <= BigDecimal.ZERO) MONEY_ZERO else it.setScale(2, RoundingMode.HALF_UP)
        }
        val extraOverCashPercent = if (itemPrice > BigDecimal.ZERO && extraOverCash > BigDecimal.ZERO) {
            extraOverCash.multiply(HUNDRED).divide(itemPrice, 1, RoundingMode.HALF_UP)
        } else {
            BigDecimal("0.0")
        }

        val comparisons = COMPARISON_TENURES_MONTHS.map { monthsOption ->
            val (compEmi, _, compTotalCost) = computeEmiMetrics(
                principal = principal,
                appliedDownPayment = appliedDownPayment,
                annualInterestPercent = cleanAnnualRate,
                months = monthsOption,
                processingFee = cleanFee
            )
            EmiTenureComparison(
                months = monthsOption,
                monthlyEmi = compEmi,
                totalCost = compTotalCost
            )
        }

        return ItemEmiResult(
            metal = input.metal,
            purityCode = input.purityCode,
            enteredWeightGrams = nonNegativeWeight.setScale(2, RoundingMode.HALF_UP),
            effectiveWeightGrams = effectiveWeight.setScale(2, RoundingMode.HALF_UP),
            isWeightCapped = isWeightCapped,
            ratePerGram = cleanRate,
            metalValue = metalValue,
            makingCharges = makingCharges,
            gstAmount = gstAmount,
            itemPrice = itemPrice,
            downPaymentAmount = appliedDownPayment,
            isFullyCoveredByDownPayment = isFullyCovered,
            principalAmount = principal,
            tenureMonths = safeTenure,
            annualInterestPercent = cleanAnnualRate,
            monthlyEmi = monthlyEmi,
            totalInterest = totalInterest,
            processingFee = cleanFee,
            totalCost = totalCost,
            extraOverCashPrice = extraOverCash,
            extraOverCashPercent = extraOverCashPercent,
            comparisonStrips = comparisons
        )
    }

    fun calculateBudgetFit(input: BudgetFitInput): BudgetFitResult {
        val cleanMonthly = clampNonNegative(input.monthlyBudget).setScale(2, RoundingMode.HALF_UP)
        val safeMonths = input.months.coerceIn(MIN_BUDGET_MONTHS, MAX_BUDGET_MONTHS)
        val cleanStarting = clampNonNegative(input.startingAmount).setScale(2, RoundingMode.HALF_UP)
        val totalBudget = cleanMonthly.multiply(BigDecimal.valueOf(safeMonths.toLong()))
            .add(cleanStarting)
            .setScale(2, RoundingMode.HALF_UP)

        val cleanPurityRate = clampNonNegative(input.purityRatePerGram).setScale(2, RoundingMode.HALF_UP)
        val clean24kRate = clampNonNegative(input.gold24kRatePerGram).setScale(2, RoundingMode.HALF_UP)
        val cleanMakingPct = clampNonNegative(input.makingPercent).let {
            if (it > MAX_MAKING_PERCENT) MAX_MAKING_PERCENT else it
        }

        val cleanTaxPercent = clampNonNegative(input.taxPercent)
        val taxMultiplier = BigDecimal.ONE.add(cleanTaxPercent.divide(HUNDRED, MATH_CTX), MATH_CTX)

        // effectivePricePerGram = liveRatePerGram(purity) * (1 + makingPercent / 100) * (1 + taxPercent / 100)
        val makingMultiplier = BigDecimal.ONE.add(cleanMakingPct.divide(HUNDRED, MATH_CTX), MATH_CTX)
        val effectivePricePerGram = if (cleanPurityRate > BigDecimal.ZERO) {
            cleanPurityRate.multiply(makingMultiplier, MATH_CTX).multiply(taxMultiplier, MATH_CTX)
        } else {
            BigDecimal.ZERO
        }

        val estimatedGrams = if (effectivePricePerGram > BigDecimal.ZERO && totalBudget > BigDecimal.ZERO) {
            totalBudget.divide(effectivePricePerGram, 2, RoundingMode.HALF_UP)
        } else {
            GRAMS_ZERO
        }

        // coin24kGrams = totalBudget / (liveRate24K * (1 + taxPercent / 100))
        val effective24kCoinPrice = if (clean24kRate > BigDecimal.ZERO) {
            clean24kRate.multiply(taxMultiplier, MATH_CTX)
        } else {
            BigDecimal.ZERO
        }
        val coin24kGrams = if (effective24kCoinPrice > BigDecimal.ZERO && totalBudget > BigDecimal.ZERO) {
            totalBudget.divide(effective24kCoinPrice, 2, RoundingMode.HALF_UP)
        } else {
            GRAMS_ZERO
        }

        val gramsDouble = estimatedGrams.toDouble()
        val matches = input.weightBands.map { band ->
            JewelleryWeightBandMatch(
                band = band,
                isMatch = band.matches(gramsDouble)
            )
        }

        return BudgetFitResult(
            metal = input.metal,
            purityCode = input.purityCode,
            monthlyBudget = cleanMonthly,
            months = safeMonths,
            startingAmount = cleanStarting,
            totalBudget = totalBudget,
            purityRatePerGram = cleanPurityRate,
            gold24kRatePerGram = clean24kRate,
            makingPercent = cleanMakingPct,
            effectivePricePerGram = effectivePricePerGram.setScale(2, RoundingMode.HALF_UP),
            estimatedGrams = estimatedGrams,
            coin24kGrams = coin24kGrams,
            bandMatches = matches
        )
    }

    private fun computeEmiMetrics(
        principal: BigDecimal,
        appliedDownPayment: BigDecimal,
        annualInterestPercent: BigDecimal,
        months: Int,
        processingFee: BigDecimal
    ): Triple<BigDecimal, BigDecimal, BigDecimal> {
        if (principal <= MONEY_ZERO || months <= 0) {
            val total = appliedDownPayment.add(processingFee).setScale(2, RoundingMode.HALF_UP)
            return Triple(MONEY_ZERO, MONEY_ZERO, total)
        }

        val monthsBd = BigDecimal.valueOf(months.toLong())
        val monthlyRate = if (annualInterestPercent > BigDecimal.ZERO) {
            annualInterestPercent.divide(TWELVE, MATH_CTX).divide(HUNDRED, MATH_CTX)
        } else {
            BigDecimal.ZERO
        }

        val exactEmi = if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            principal.divide(monthsBd, MATH_CTX)
        } else {
            val factor = BigDecimal.ONE.add(monthlyRate, MATH_CTX).pow(months, MATH_CTX)
            val denominator = factor.subtract(BigDecimal.ONE, MATH_CTX)
            if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
                principal.divide(monthsBd, MATH_CTX)
            } else {
                principal.multiply(monthlyRate, MATH_CTX)
                    .multiply(factor, MATH_CTX)
                    .divide(denominator, MATH_CTX)
            }
        }

        val monthlyEmi = exactEmi.setScale(2, RoundingMode.HALF_UP)
        val totalInstallments = monthlyEmi.multiply(monthsBd).setScale(2, RoundingMode.HALF_UP)
        val totalInterest = totalInstallments.subtract(principal).let {
            if (it <= BigDecimal.ZERO) MONEY_ZERO else it.setScale(2, RoundingMode.HALF_UP)
        }
        val totalCost = appliedDownPayment.add(totalInstallments).add(processingFee)
            .setScale(2, RoundingMode.HALF_UP)

        return Triple(monthlyEmi, totalInterest, totalCost)
    }

    private fun clampNonNegative(value: BigDecimal): BigDecimal =
        if (value < BigDecimal.ZERO) BigDecimal.ZERO else value
}
