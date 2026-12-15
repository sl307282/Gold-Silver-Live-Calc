package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import com.goldsilver.livecalc.domain.loan.LoanCalculationInput
import com.goldsilver.livecalc.domain.loan.LoanCalculator
import com.goldsilver.livecalc.domain.loan.LoanCollateralForm
import com.goldsilver.livecalc.domain.loan.LoanRepaymentMode as DomainRepaymentMode
import com.goldsilver.livecalc.domain.loan.RbiLtvTier as DomainRbiLtvTier
import java.math.BigDecimal

enum class CollateralForm {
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

@Immutable
data class RbiLtvBreakdown(
    val tier: RbiLtvTier,
    val maxMaturityLoan: Double,
    val effectiveLtvPercent: Double,
    val isBoundaryClamped: Boolean
)

@Immutable
data class LoanEstimateResult(
    val metal: MetalType,
    val form: CollateralForm,
    val purityCode: String,
    val enteredWeightGrams: Double,
    val eligibleWeightGrams: Double,
    val maxAllowedWeightGrams: Double,
    val isWeightCapped: Boolean,
    val ratePerGram: Double,
    val intrinsicValue: Double,
    val ltvTier: RbiLtvTier,
    val effectiveLtvPercent: Double,
    val isBoundaryClamped: Boolean,
    val maxMaturityLoan: Double,
    val maxEligiblePrincipal: Double,
    val repaymentMode: LoanRepaymentMode,
    val tenureMonths: Int,
    val annualInterestPercent: Double,
    val monthlyEmi: Double,
    val totalInterest: Double,
    val totalPayable: Double,
    val requiresCreditAssessment: Boolean
)

/**
 * Compatibility facade delegating RBI loan estimation math to the pure Kotlin
 * [LoanCalculator] domain engine.
 */
object LoanEstimatorEngine {

    const val GOLD_ORNAMENT_MAX_GRAMS = 1_000.0
    const val GOLD_COIN_MAX_GRAMS = 50.0
    const val SILVER_ORNAMENT_MAX_GRAMS = 10_000.0
    const val SILVER_COIN_MAX_GRAMS = 500.0

    const val TIER_1_MAX_LOAN = 250_000.0
    const val TIER_2_MAX_LOAN = 500_000.0

    const val MIN_TENURE_MONTHS = LoanCalculator.MIN_TENURE_MONTHS
    const val MAX_EMI_TENURE_MONTHS = LoanCalculator.MAX_EMI_TENURE_MONTHS
    const val MAX_BULLET_TENURE_MONTHS = LoanCalculator.MAX_BULLET_TENURE_MONTHS
    const val DEFAULT_EMI_TENURE_MONTHS = LoanCalculator.DEFAULT_EMI_TENURE_MONTHS
    const val DEFAULT_BULLET_TENURE_MONTHS = LoanCalculator.DEFAULT_BULLET_TENURE_MONTHS

    const val MIN_INTEREST_RATE_PA = LoanCalculator.MIN_INTEREST_RATE_PA
    const val MAX_INTEREST_RATE_PA = LoanCalculator.MAX_INTEREST_RATE_PA
    const val DEFAULT_INTEREST_RATE_PA = 10.5

    const val DEFAULT_GOLD_WEIGHT_INPUT = LoanCalculator.DEFAULT_GOLD_WEIGHT_INPUT
    const val DEFAULT_SILVER_WEIGHT_INPUT = LoanCalculator.DEFAULT_SILVER_WEIGHT_INPUT

    val GOLD_PURITIES: List<String> = LoanCalculator.GOLD_PURITIES
    val SILVER_PURITIES: List<String> = LoanCalculator.SILVER_PURITIES

    fun maxWeightLimitGrams(metal: MetalType, form: CollateralForm): Double =
        LoanCalculator.maxWeightLimitGrams(
            metal = metal,
            form = if (form == CollateralForm.ORNAMENTS) LoanCollateralForm.ORNAMENTS else LoanCollateralForm.COINS
        ).toDouble()

    fun calculateTieredLtv(intrinsicValue: Double): RbiLtvBreakdown {
        val safeValue = intrinsicValue.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val res = LoanCalculator.calculateTieredLtv(BigDecimal.valueOf(safeValue))
        return RbiLtvBreakdown(
            tier = res.tier.toLegacy(),
            maxMaturityLoan = res.tierLimit.toDouble(),
            effectiveLtvPercent = res.effectiveLtvPercent.toDouble(),
            isBoundaryClamped = res.isCeilingCapped
        )
    }

    fun calculateLoanEstimate(
        metal: MetalType,
        form: CollateralForm,
        purityCode: String,
        enteredWeightGrams: Double,
        ratePerGram: Double,
        repaymentMode: LoanRepaymentMode,
        tenureMonths: Int,
        annualInterestPercent: Double
    ): LoanEstimateResult {
        val safeWeight = enteredWeightGrams.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val safeRate = ratePerGram.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
        val safeInterest = annualInterestPercent.takeIf { it.isFinite() && it >= 0.0 } ?: DEFAULT_INTEREST_RATE_PA

        val res = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = metal,
                form = if (form == CollateralForm.ORNAMENTS) LoanCollateralForm.ORNAMENTS else LoanCollateralForm.COINS,
                purityCode = purityCode,
                enteredWeightGrams = BigDecimal.valueOf(safeWeight),
                ratePerGram = BigDecimal.valueOf(safeRate),
                repaymentMode = if (repaymentMode == LoanRepaymentMode.MONTHLY_EMI) {
                    DomainRepaymentMode.MONTHLY_EMI
                } else {
                    DomainRepaymentMode.BULLET_REPAYMENT
                },
                tenureMonths = tenureMonths,
                annualInterestPercent = BigDecimal.valueOf(safeInterest)
            )
        )

        return LoanEstimateResult(
            metal = res.metal,
            form = form,
            purityCode = res.purityCode,
            enteredWeightGrams = res.enteredWeightGrams.toDouble(),
            eligibleWeightGrams = res.eligibleWeightGrams.toDouble(),
            maxAllowedWeightGrams = res.maxAllowedWeightGrams.toDouble(),
            isWeightCapped = res.isWeightCapped,
            ratePerGram = res.ratePerGram.toDouble(),
            intrinsicValue = res.collateralValue.toDouble(),
            ltvTier = res.ltvTier.toLegacy(),
            effectiveLtvPercent = res.effectiveLtvPercent.toDouble(),
            isBoundaryClamped = res.isCeilingCapped,
            maxMaturityLoan = res.tierLimitAmount.toDouble(),
            maxEligiblePrincipal = res.maxEligiblePrincipal.toDouble(),
            repaymentMode = repaymentMode,
            tenureMonths = res.tenureMonths,
            annualInterestPercent = res.annualInterestPercent.toDouble(),
            monthlyEmi = res.monthlyEmi.toDouble(),
            totalInterest = res.totalInterest.toDouble(),
            totalPayable = res.totalPayable.toDouble(),
            requiresCreditAssessment = res.requiresCreditAssessment
        )
    }

    private fun DomainRbiLtvTier.toLegacy(): RbiLtvTier = when (this) {
        DomainRbiLtvTier.TIER_1_85 -> RbiLtvTier.TIER_1_85
        DomainRbiLtvTier.TIER_2_80 -> RbiLtvTier.TIER_2_80
        DomainRbiLtvTier.TIER_3_75 -> RbiLtvTier.TIER_3_75
    }
}
