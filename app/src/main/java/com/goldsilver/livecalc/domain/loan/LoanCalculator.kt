package com.goldsilver.livecalc.domain.loan

import com.goldsilver.livecalc.util.MetalType
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class LoanCollateralForm {
    ORNAMENTS,
    COINS
}

enum class LoanRepaymentMode {
    MONTHLY_EMI,
    BULLET_REPAYMENT
}

enum class RbiLtvTier(val ltvPercent: Int, val tierNumber: Int) {
    TIER_1_85(ltvPercent = 85, tierNumber = 1),
    TIER_2_80(ltvPercent = 80, tierNumber = 2),
    TIER_3_75(ltvPercent = 75, tierNumber = 3)
}

enum class LoanInputValidationError {
    WEIGHT_INVALID_OR_EMPTY,
    WEIGHT_NOT_POSITIVE,
    RATE_INVALID_OR_EMPTY,
    RATE_NOT_POSITIVE
}

data class LoanTierResult(
    val tier: RbiLtvTier,
    val tierLimit: BigDecimal,
    val effectiveLtvPercent: BigDecimal,
    val isCeilingCapped: Boolean
)

data class LoanCalculationInput(
    val metal: MetalType,
    val form: LoanCollateralForm,
    val purityCode: String,
    val enteredWeightGrams: BigDecimal,
    val ratePerGram: BigDecimal,
    val repaymentMode: LoanRepaymentMode,
    val tenureMonths: Int,
    val annualInterestPercent: BigDecimal
)

data class LoanCalculationResult(
    val metal: MetalType,
    val form: LoanCollateralForm,
    val purityCode: String,
    val enteredWeightGrams: BigDecimal,
    val eligibleWeightGrams: BigDecimal,
    val maxAllowedWeightGrams: BigDecimal,
    val isWeightCapped: Boolean,
    val ratePerGram: BigDecimal,
    val collateralValue: BigDecimal,
    val ltvTier: RbiLtvTier,
    val effectiveLtvPercent: BigDecimal,
    val isCeilingCapped: Boolean,
    val tierLimitAmount: BigDecimal,
    val maxEligiblePrincipal: BigDecimal,
    val repaymentMode: LoanRepaymentMode,
    val tenureMonths: Int,
    val annualInterestPercent: BigDecimal,
    val monthlyEmi: BigDecimal,
    val totalInterest: BigDecimal,
    val totalPayable: BigDecimal,
    val requiresCreditAssessment: Boolean
)

/**
 * Pure Kotlin BigDecimal engine implementing the RBI (Lending Against Gold and Silver Collateral)
 * Directions, 2025 (effective April 1, 2026). Uses scale 2 with [RoundingMode.HALF_UP] for all
 * monetary outputs and zero Android dependencies.
 */
object LoanCalculator {

    private val MONEY_ZERO = BigDecimal("0.00")
    private val HUNDRED = BigDecimal("100")
    private val TWELVE = BigDecimal("12")
    private val TWENTY_FOUR = BigDecimal("24")
    private val MATH_CTX = MathContext.DECIMAL128

    val TIER_1_LTV_RATIO = BigDecimal("0.85")
    val TIER_2_LTV_RATIO = BigDecimal("0.80")
    val TIER_3_LTV_RATIO = BigDecimal("0.75")

    val TIER_1_CEILING = BigDecimal("250000.00")
    val TIER_2_CEILING = BigDecimal("500000.00")

    val GOLD_ORNAMENT_MAX_GRAMS = BigDecimal("1000")
    val GOLD_COIN_MAX_GRAMS = BigDecimal("50")
    val SILVER_ORNAMENT_MAX_GRAMS = BigDecimal("10000")
    val SILVER_COIN_MAX_GRAMS = BigDecimal("500")

    const val MIN_TENURE_MONTHS = 1
    const val MAX_EMI_TENURE_MONTHS = 36
    const val MAX_BULLET_TENURE_MONTHS = 12
    const val DEFAULT_EMI_TENURE_MONTHS = 12
    const val DEFAULT_BULLET_TENURE_MONTHS = 12

    const val MAX_WEIGHT_DECIMALS = 3
    const val MAX_RATE_DECIMALS = 2

    const val MIN_INTEREST_RATE_PA = 8.0
    const val MAX_INTEREST_RATE_PA = 24.0
    val DEFAULT_INTEREST_RATE_PA = BigDecimal("10.5")

    const val DEFAULT_GOLD_WEIGHT_INPUT = "25"
    const val DEFAULT_SILVER_WEIGHT_INPUT = "500"

    val GOLD_PURITIES: List<String> = listOf("22K", "20K", "18K", "24K")
    val SILVER_PURITIES: List<String> = listOf("999", "925", "900")

    fun maxWeightLimitGrams(metal: MetalType, form: LoanCollateralForm): BigDecimal = when (metal) {
        MetalType.GOLD -> when (form) {
            LoanCollateralForm.ORNAMENTS -> GOLD_ORNAMENT_MAX_GRAMS
            LoanCollateralForm.COINS -> GOLD_COIN_MAX_GRAMS
        }
        MetalType.SILVER -> when (form) {
            LoanCollateralForm.ORNAMENTS -> SILVER_ORNAMENT_MAX_GRAMS
            LoanCollateralForm.COINS -> SILVER_COIN_MAX_GRAMS
        }
    }

    /**
     * Derives pure BigDecimal purity-adjusted rate per gram from 24K Gold or 999 Silver spot.
     */
    fun computePurityRate(
        metal: MetalType,
        purityCode: String,
        baseSpotPerGram: BigDecimal
    ): BigDecimal {
        if (baseSpotPerGram <= BigDecimal.ZERO) return MONEY_ZERO
        return when (metal) {
            MetalType.GOLD -> when (purityCode) {
                "24K" -> baseSpotPerGram.setScale(2, RoundingMode.HALF_UP)
                "22K" -> baseSpotPerGram.multiply(BigDecimal("22")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "20K" -> baseSpotPerGram.multiply(BigDecimal("20")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "18K" -> baseSpotPerGram.multiply(BigDecimal("18")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "14K" -> baseSpotPerGram.multiply(BigDecimal("14")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                else -> baseSpotPerGram.multiply(BigDecimal("22")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
            }
            MetalType.SILVER -> when (purityCode) {
                "999" -> baseSpotPerGram.setScale(2, RoundingMode.HALF_UP)
                "925" -> baseSpotPerGram.multiply(BigDecimal("0.925")).setScale(2, RoundingMode.HALF_UP)
                "900" -> baseSpotPerGram.multiply(BigDecimal("0.90")).setScale(2, RoundingMode.HALF_UP)
                else -> baseSpotPerGram.setScale(2, RoundingMode.HALF_UP)
            }
        }
    }

    /**
     * Sanitizes numeric input allowing digits and a single decimal point up to [maxDecimals].
     */
    fun sanitizeDecimalInput(raw: String, maxDecimals: Int): String {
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
        return sb.toString().take(12)
    }

    fun validateWeightInput(raw: String): Pair<BigDecimal?, LoanInputValidationError?> {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty() || cleaned == ".") {
            return null to LoanInputValidationError.WEIGHT_INVALID_OR_EMPTY
        }
        val parsed = cleaned.toBigDecimalOrNull()
            ?: return null to LoanInputValidationError.WEIGHT_INVALID_OR_EMPTY
        if (parsed <= BigDecimal.ZERO) {
            return null to LoanInputValidationError.WEIGHT_NOT_POSITIVE
        }
        return parsed.setScale(MAX_WEIGHT_DECIMALS, RoundingMode.DOWN).stripTrailingZeros() to null
    }

    fun validateRateInput(raw: String): Pair<BigDecimal?, LoanInputValidationError?> {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty() || cleaned == ".") {
            return null to LoanInputValidationError.RATE_INVALID_OR_EMPTY
        }
        val parsed = cleaned.toBigDecimalOrNull()
            ?: return null to LoanInputValidationError.RATE_INVALID_OR_EMPTY
        if (parsed <= BigDecimal.ZERO) {
            return null to LoanInputValidationError.RATE_NOT_POSITIVE
        }
        return parsed.setScale(MAX_RATE_DECIMALS, RoundingMode.HALF_UP) to null
    }

    /**
     * Computes RBI piecewise tiered LTV ceiling from collateral value V = netWeight * applicableRate:
     *   tierLimit = max(min(0.85 * V, 2,50,000), min(0.80 * V, 5,00,000), 0.75 * V)
     *
     * Picks the winning tier and flags "Ceiling Capped" when Tier 1 (85%) or Tier 2 (80%) hits its
     * respective ₹2.5L or ₹5.0L upper cap.
     */
    fun calculateTieredLtv(collateralValue: BigDecimal): LoanTierResult {
        val safeValue = collateralValue.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        if (safeValue <= BigDecimal.ZERO) {
            return LoanTierResult(
                tier = RbiLtvTier.TIER_1_85,
                tierLimit = MONEY_ZERO,
                effectiveLtvPercent = BigDecimal("85.00"),
                isCeilingCapped = false
            )
        }

        val raw85 = safeValue.multiply(TIER_1_LTV_RATIO).setScale(2, RoundingMode.HALF_UP)
        val tier1Candidate = raw85.min(TIER_1_CEILING)
        val tier1Capped = raw85 > TIER_1_CEILING

        val raw80 = safeValue.multiply(TIER_2_LTV_RATIO).setScale(2, RoundingMode.HALF_UP)
        val tier2Candidate = raw80.min(TIER_2_CEILING)
        val tier2Capped = raw80 > TIER_2_CEILING

        val tier3Candidate = safeValue.multiply(TIER_3_LTV_RATIO).setScale(2, RoundingMode.HALF_UP)

        val (appliedTier, appliedLimit, isCapped) = when {
            tier1Candidate >= tier2Candidate && tier1Candidate >= tier3Candidate ->
                Triple(RbiLtvTier.TIER_1_85, tier1Candidate, tier1Capped)
            tier2Candidate >= tier3Candidate ->
                Triple(RbiLtvTier.TIER_2_80, tier2Candidate, tier2Capped)
            else ->
                Triple(RbiLtvTier.TIER_3_75, tier3Candidate, false)
        }

        val effectiveLtv = appliedLimit
            .multiply(HUNDRED)
            .divide(safeValue, 2, RoundingMode.HALF_UP)

        return LoanTierResult(
            tier = appliedTier,
            tierLimit = appliedLimit.setScale(2, RoundingMode.HALF_UP),
            effectiveLtvPercent = effectiveLtv,
            isCeilingCapped = isCapped
        )
    }

    fun calculate(input: LoanCalculationInput): LoanCalculationResult {
        val safeEnteredWeight = if (input.enteredWeightGrams > BigDecimal.ZERO) {
            input.enteredWeightGrams
        } else {
            BigDecimal.ZERO
        }
        val safeRatePerGram = if (input.ratePerGram > BigDecimal.ZERO) {
            input.ratePerGram.setScale(MAX_RATE_DECIMALS, RoundingMode.HALF_UP)
        } else {
            MONEY_ZERO
        }
        val safeAnnualRate = if (input.annualInterestPercent >= BigDecimal.ZERO) {
            input.annualInterestPercent
        } else {
            DEFAULT_INTEREST_RATE_PA
        }

        val maxLimit = maxWeightLimitGrams(input.metal, input.form)
        val isCapped = safeEnteredWeight > maxLimit
        val eligibleWeight = safeEnteredWeight.min(maxLimit)

        val maxTenure = when (input.repaymentMode) {
            LoanRepaymentMode.MONTHLY_EMI -> MAX_EMI_TENURE_MONTHS
            LoanRepaymentMode.BULLET_REPAYMENT -> MAX_BULLET_TENURE_MONTHS
        }
        val clampedMonths = input.tenureMonths.coerceIn(MIN_TENURE_MONTHS, maxTenure)

        if (eligibleWeight <= BigDecimal.ZERO || safeRatePerGram <= BigDecimal.ZERO) {
            return LoanCalculationResult(
                metal = input.metal,
                form = input.form,
                purityCode = input.purityCode,
                enteredWeightGrams = safeEnteredWeight,
                eligibleWeightGrams = eligibleWeight,
                maxAllowedWeightGrams = maxLimit,
                isWeightCapped = isCapped,
                ratePerGram = safeRatePerGram,
                collateralValue = MONEY_ZERO,
                ltvTier = RbiLtvTier.TIER_1_85,
                effectiveLtvPercent = BigDecimal("85.00"),
                isCeilingCapped = false,
                tierLimitAmount = MONEY_ZERO,
                maxEligiblePrincipal = MONEY_ZERO,
                repaymentMode = input.repaymentMode,
                tenureMonths = clampedMonths,
                annualInterestPercent = safeAnnualRate,
                monthlyEmi = MONEY_ZERO,
                totalInterest = MONEY_ZERO,
                totalPayable = MONEY_ZERO,
                requiresCreditAssessment = false
            )
        }

        val collateralValue = eligibleWeight
            .multiply(safeRatePerGram)
            .setScale(2, RoundingMode.HALF_UP)

        val ltvResult = calculateTieredLtv(collateralValue)
        val tierLimit = ltvResult.tierLimit

        val maxPrincipal: BigDecimal
        val monthlyEmi: BigDecimal
        val totalInterest: BigDecimal
        val totalPayable: BigDecimal

        when (input.repaymentMode) {
            LoanRepaymentMode.MONTHLY_EMI -> {
                maxPrincipal = tierLimit
                val monthlyRate = safeAnnualRate
                    .divide(HUNDRED, MATH_CTX)
                    .divide(TWELVE, MATH_CTX)

                if (maxPrincipal <= BigDecimal.ZERO) {
                    monthlyEmi = MONEY_ZERO
                    totalPayable = MONEY_ZERO
                    totalInterest = MONEY_ZERO
                } else if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
                    monthlyEmi = maxPrincipal.divide(BigDecimal(clampedMonths), 2, RoundingMode.HALF_UP)
                    totalPayable = maxPrincipal
                    totalInterest = MONEY_ZERO
                } else {
                    val onePlusR = BigDecimal.ONE.add(monthlyRate, MATH_CTX)
                    val factor = onePlusR.pow(clampedMonths, MATH_CTX)
                    val numerator = maxPrincipal.multiply(monthlyRate, MATH_CTX).multiply(factor, MATH_CTX)
                    val denominator = factor.subtract(BigDecimal.ONE, MATH_CTX)
                    val rawEmi = numerator.divide(denominator, MATH_CTX)
                    monthlyEmi = rawEmi.setScale(2, RoundingMode.HALF_UP)
                    totalPayable = monthlyEmi.multiply(BigDecimal(clampedMonths)).setScale(2, RoundingMode.HALF_UP)
                    totalInterest = totalPayable.subtract(maxPrincipal).max(MONEY_ZERO).setScale(2, RoundingMode.HALF_UP)
                }
            }

            LoanRepaymentMode.BULLET_REPAYMENT -> {
                // LTV applies to TOTAL repayable at maturity: P * (1 + r_annual * months / 12) <= tierLimit
                val interestFactor = BigDecimal.ONE.add(
                    safeAnnualRate
                        .divide(HUNDRED, MATH_CTX)
                        .multiply(BigDecimal(clampedMonths), MATH_CTX)
                        .divide(TWELVE, MATH_CTX),
                    MATH_CTX
                )
                if (tierLimit <= BigDecimal.ZERO) {
                    maxPrincipal = MONEY_ZERO
                    totalInterest = MONEY_ZERO
                    totalPayable = MONEY_ZERO
                } else {
                    // Use FLOOR so P * (1 + r * m / 12) never exceeds the RBI tier limit after rounding
                    val candidatePrincipal = tierLimit.divide(interestFactor, 2, RoundingMode.FLOOR)
                    val exactInterest = candidatePrincipal
                        .multiply(interestFactor.subtract(BigDecimal.ONE, MATH_CTX), MATH_CTX)
                        .setScale(2, RoundingMode.HALF_UP)
                    val candidateTotal = candidatePrincipal.add(exactInterest).setScale(2, RoundingMode.HALF_UP)
                    if (candidateTotal > tierLimit) {
                        maxPrincipal = candidatePrincipal
                        totalPayable = tierLimit
                        totalInterest = tierLimit.subtract(candidatePrincipal).max(MONEY_ZERO).setScale(2, RoundingMode.HALF_UP)
                    } else {
                        maxPrincipal = candidatePrincipal
                        totalInterest = exactInterest
                        totalPayable = candidateTotal
                    }
                }
                monthlyEmi = MONEY_ZERO
            }
        }

        return LoanCalculationResult(
            metal = input.metal,
            form = input.form,
            purityCode = input.purityCode,
            enteredWeightGrams = safeEnteredWeight,
            eligibleWeightGrams = eligibleWeight,
            maxAllowedWeightGrams = maxLimit,
            isWeightCapped = isCapped,
            ratePerGram = safeRatePerGram,
            collateralValue = collateralValue,
            ltvTier = ltvResult.tier,
            effectiveLtvPercent = ltvResult.effectiveLtvPercent,
            isCeilingCapped = ltvResult.isCeilingCapped,
            tierLimitAmount = tierLimit,
            maxEligiblePrincipal = maxPrincipal,
            repaymentMode = input.repaymentMode,
            tenureMonths = clampedMonths,
            annualInterestPercent = safeAnnualRate,
            monthlyEmi = monthlyEmi,
            totalInterest = totalInterest,
            totalPayable = totalPayable,
            requiresCreditAssessment = maxPrincipal > TIER_1_CEILING
        )
    }
}
