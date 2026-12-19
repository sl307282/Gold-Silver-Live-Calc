package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class PhysicalGoldOption(
    val purityCode: String,
    val defaultMakingPercent: Double,
    val defaultResaleDeductionPercent: Double
) {
    COIN_BAR_24K(
        purityCode = "24K",
        defaultMakingPercent = 2.0,
        defaultResaleDeductionPercent = 2.0
    ),
    JEWELLERY_22K(
        purityCode = "22K",
        defaultMakingPercent = 12.0,
        defaultResaleDeductionPercent = 3.0
    )
}

enum class ComparisonWinner {
    PHYSICAL,
    DIGITAL,
    TIE,
    NONE
}

enum class PhysicalDigitalInsightKind {
    NONE,
    TIE_WITHIN_100,
    PHYSICAL_MORE_GRAMS_LOWER_VALUE,
    DIGITAL_MORE_GRAMS_AND_VALUE,
    PHYSICAL_MORE_GRAMS_AND_VALUE,
    DIGITAL_MORE_GRAMS_LOWER_VALUE
}

@Immutable
data class PhysicalDigitalInsight(
    val kind: PhysicalDigitalInsightKind,
    val gramDiff: BigDecimal,
    val moneyAmount: BigDecimal
)

@Immutable
data class PhysicalDigitalComparisonInput(
    val investmentAmount: BigDecimal,
    val live24kRatePerGram: BigDecimal,
    val physicalOption: PhysicalGoldOption = PhysicalGoldOption.COIN_BAR_24K,
    val physicalMakingChargePercent: BigDecimal = BigDecimal("2"),
    val physicalAnnualLockerFee: BigDecimal = BigDecimal.ZERO,
    val physicalResaleDeductionPercent: BigDecimal = BigDecimal("2"),
    val digitalBuySellSpreadPercent: BigDecimal = BigDecimal("3"),
    val digitalAnnualVaultFeePercent: BigDecimal = BigDecimal.ZERO,
    val holdingPeriodYears: Int = 5,
    val expectedAnnualReturnPercent: BigDecimal = BigDecimal("9"),
    val gstPercent: BigDecimal = BigDecimal("3")
)

@Immutable
data class PhysicalGoldBreakdown(
    val option: PhysicalGoldOption,
    val effectiveRatePerGram: BigDecimal,
    val grossWeightGrams: BigDecimal,
    val pureGoldGrams: BigDecimal,
    val metalValue: BigDecimal,
    val upfrontMakingCharge: BigDecimal,
    val gstAmount: BigDecimal,
    val cumulativeLockerFee: BigDecimal,
    val totalCashPaid: BigDecimal,
    val projectedExitValue: BigDecimal,
    val resaleDeductionAmount: BigDecimal,
    val netResaleValue: BigDecimal,
    val netWealthAfterAllCosts: BigDecimal,
    val netGain: BigDecimal
)

@Immutable
data class DigitalGoldBreakdown(
    val effectiveRatePerGram: BigDecimal,
    val netGoldGrams: BigDecimal,
    val metalValue: BigDecimal,
    val upfrontSpreadCost: BigDecimal,
    val gstAmount: BigDecimal,
    val cumulativeVaultFee: BigDecimal,
    val totalCashPaid: BigDecimal,
    val projectedExitValue: BigDecimal,
    val netSellValue: BigDecimal,
    val netGain: BigDecimal
)

@Immutable
data class PhysicalDigitalComparisonResult(
    val isValid: Boolean,
    val holdingPeriodYears: Int,
    val gstPercent: BigDecimal,
    val physical: PhysicalGoldBreakdown,
    val digital: DigitalGoldBreakdown,
    val upfrontWinner: ComparisonWinner,
    val upfrontSavingsAmount: BigDecimal,
    val exitWinner: ComparisonWinner,
    val exitAdvantageAmount: BigDecimal,
    val exitAdvantagePercent: BigDecimal
)

/**
 * Offline BigDecimal comparison engine evaluating Physical Gold (24K Coin/Bar or 22K Jewellery)
 * against Digital Gold (24K 999) for the same upfront cash allocation.
 */
object PhysicalDigitalGoldEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val TWENTY_TWO = BigDecimal("22")
    private val TWENTY_FOUR = BigDecimal("24")
    private val MONEY_ZERO = BigDecimal("0.00")
    private val GRAMS_ZERO = BigDecimal("0.000")
    private val PCT_ZERO = BigDecimal("0.00")
    private val TIE_TOLERANCE = BigDecimal("0.50")

    val DEFAULT_INVESTMENT = BigDecimal("100000")
    val HOLDING_YEAR_OPTIONS = listOf(1, 3, 5, 10)
    const val DEFAULT_EXPECTED_RETURN_PERCENT = 9.0
    const val DEFAULT_DIGITAL_SPREAD_PERCENT = 3.0
    const val DEFAULT_DIGITAL_VAULT_FEE_PERCENT = 0.0
    const val MAX_INVESTMENT = 100_000_000.0

    fun compare(input: PhysicalDigitalComparisonInput): PhysicalDigitalComparisonResult {
        val safeInvestment = input.investmentAmount.coerceAtLeastZero()
        val safeRate24k = input.live24kRatePerGram.coerceAtLeastZero()
        val safeYears = input.holdingPeriodYears.coerceIn(0, 50)
        val safeMakingPct = input.physicalMakingChargePercent.coerceInRange(BigDecimal.ZERO, BigDecimal("200"))
        val safeLockerFee = input.physicalAnnualLockerFee.coerceAtLeastZero()
        val safeResalePct = input.physicalResaleDeductionPercent.coerceInRange(BigDecimal.ZERO, BigDecimal("99"))
        val safeSpreadPct = input.digitalBuySellSpreadPercent.coerceInRange(BigDecimal.ZERO, BigDecimal("100"))
        val safeVaultPct = input.digitalAnnualVaultFeePercent.coerceInRange(BigDecimal.ZERO, BigDecimal("50"))
        val safeReturnPct = input.expectedAnnualReturnPercent.coerceInRange(BigDecimal("-90"), BigDecimal("200"))
        val safeGstPct = input.gstPercent.coerceInRange(BigDecimal.ZERO, BigDecimal("100"))

        if (safeInvestment <= BigDecimal.ZERO || safeRate24k <= BigDecimal.ZERO) {
            return emptyResult(
                option = input.physicalOption,
                years = safeYears,
                gstPercent = safeGstPct
            )
        }

        val gstMultiplier = BigDecimal.ONE.add(safeGstPct.divide(HUNDRED, MC), MC)
        val annualGrowthBase = BigDecimal.ONE.add(safeReturnPct.divide(HUNDRED, MC), MC)
            .coerceAtLeast(BigDecimal.ZERO)
        val compoundGrowthFactor = if (safeYears == 0) {
            BigDecimal.ONE
        } else {
            annualGrowthBase.pow(safeYears, MC)
        }

        // 1. Physical Gold calculation
        val physicalRatePerGram = when (input.physicalOption) {
            PhysicalGoldOption.COIN_BAR_24K -> safeRate24k
            PhysicalGoldOption.JEWELLERY_22K -> safeRate24k.multiply(TWENTY_TWO, MC).divide(TWENTY_FOUR, MC)
        }
        val purityFraction = when (input.physicalOption) {
            PhysicalGoldOption.COIN_BAR_24K -> BigDecimal.ONE
            PhysicalGoldOption.JEWELLERY_22K -> TWENTY_TWO.divide(TWENTY_FOUR, MC)
        }
        val makingMultiplier = BigDecimal.ONE.add(safeMakingPct.divide(HUNDRED, MC), MC)
        val physicalEffectiveRate = physicalRatePerGram.multiply(makingMultiplier, MC).multiply(gstMultiplier, MC)

        val physicalGrossGrams = safeDivide(safeInvestment, physicalEffectiveRate, 3)
        val physicalPureGrams = physicalGrossGrams.multiply(purityFraction, MC).setScale(3, RoundingMode.HALF_UP)

        val physicalPreTax = safeDivide(safeInvestment, gstMultiplier, 2)
        val physicalGst = safeInvestment.subtract(physicalPreTax).setScale(2, RoundingMode.HALF_UP)
        val physicalMetalValue = safeDivide(physicalPreTax, makingMultiplier, 2)
        val physicalMakingCost = physicalPreTax.subtract(physicalMetalValue).setScale(2, RoundingMode.HALF_UP)

        val physicalCumulativeLocker = safeLockerFee.multiply(BigDecimal(safeYears), MC).setScale(2, RoundingMode.HALF_UP)
        val physicalTotalCashPaid = safeInvestment.add(physicalCumulativeLocker).setScale(2, RoundingMode.HALF_UP)

        val physicalProjectedExit = physicalMetalValue.multiply(compoundGrowthFactor, MC).setScale(2, RoundingMode.HALF_UP)
        val physicalResaleDeduction = physicalProjectedExit
            .multiply(safeResalePct.divide(HUNDRED, MC), MC)
            .setScale(2, RoundingMode.HALF_UP)
        val physicalNetResale = physicalProjectedExit.subtract(physicalResaleDeduction)
            .coerceAtLeast(MONEY_ZERO)
            .setScale(2, RoundingMode.HALF_UP)
        val physicalNetWealth = physicalNetResale.subtract(physicalCumulativeLocker)
            .setScale(2, RoundingMode.HALF_UP)
        val physicalNetGain = physicalNetResale.subtract(physicalTotalCashPaid)
            .setScale(2, RoundingMode.HALF_UP)

        val physicalBreakdown = PhysicalGoldBreakdown(
            option = input.physicalOption,
            effectiveRatePerGram = physicalRatePerGram.setScale(2, RoundingMode.HALF_UP),
            grossWeightGrams = physicalGrossGrams,
            pureGoldGrams = physicalPureGrams,
            metalValue = physicalMetalValue,
            upfrontMakingCharge = physicalMakingCost,
            gstAmount = physicalGst,
            cumulativeLockerFee = physicalCumulativeLocker,
            totalCashPaid = physicalTotalCashPaid,
            projectedExitValue = physicalProjectedExit,
            resaleDeductionAmount = physicalResaleDeduction,
            netResaleValue = physicalNetResale,
            netWealthAfterAllCosts = physicalNetWealth,
            netGain = physicalNetGain
        )

        // 2. Digital Gold calculation (always 24K 999)
        val spreadMultiplier = BigDecimal.ONE.add(safeSpreadPct.divide(HUNDRED, MC), MC)
        val digitalEffectiveRate = safeRate24k.multiply(spreadMultiplier, MC).multiply(gstMultiplier, MC)
        val digitalGrams = safeDivide(safeInvestment, digitalEffectiveRate, 3)

        val digitalPreTax = safeDivide(safeInvestment, gstMultiplier, 2)
        val digitalGst = safeInvestment.subtract(digitalPreTax).setScale(2, RoundingMode.HALF_UP)
        val digitalMetalValue = safeDivide(digitalPreTax, spreadMultiplier, 2)
        val digitalSpreadCost = digitalPreTax.subtract(digitalMetalValue).setScale(2, RoundingMode.HALF_UP)

        val vaultAnnualRetention = BigDecimal.ONE.subtract(safeVaultPct.divide(HUNDRED, MC), MC)
            .coerceInRange(BigDecimal.ZERO, BigDecimal.ONE)
        val vaultRetentionFactor = if (safeYears == 0) {
            BigDecimal.ONE
        } else {
            vaultAnnualRetention.pow(safeYears, MC)
        }

        val digitalGrossExit = digitalMetalValue.multiply(compoundGrowthFactor, MC).setScale(2, RoundingMode.HALF_UP)
        val digitalNetSellValue = digitalGrossExit.multiply(vaultRetentionFactor, MC).setScale(2, RoundingMode.HALF_UP)
        val digitalCumulativeVaultFee = digitalGrossExit.subtract(digitalNetSellValue)
            .coerceAtLeast(MONEY_ZERO)
            .setScale(2, RoundingMode.HALF_UP)
        val digitalTotalCashPaid = safeInvestment.setScale(2, RoundingMode.HALF_UP)
        val digitalNetGain = digitalNetSellValue.subtract(digitalTotalCashPaid).setScale(2, RoundingMode.HALF_UP)

        val digitalBreakdown = DigitalGoldBreakdown(
            effectiveRatePerGram = safeRate24k.setScale(2, RoundingMode.HALF_UP),
            netGoldGrams = digitalGrams,
            metalValue = digitalMetalValue,
            upfrontSpreadCost = digitalSpreadCost,
            gstAmount = digitalGst,
            cumulativeVaultFee = digitalCumulativeVaultFee,
            totalCashPaid = digitalTotalCashPaid,
            projectedExitValue = digitalGrossExit,
            netSellValue = digitalNetSellValue,
            netGain = digitalNetGain
        )

        // 3. Upfront friction winner (who puts more underlying metal value to work on Day 1)
        val upfrontDiff = digitalMetalValue.subtract(physicalMetalValue)
        val upfrontSavings = upfrontDiff.abs().setScale(2, RoundingMode.HALF_UP)
        val upfrontWinner = when {
            upfrontSavings <= TIE_TOLERANCE -> ComparisonWinner.TIE
            upfrontDiff > BigDecimal.ZERO -> ComparisonWinner.DIGITAL
            else -> ComparisonWinner.PHYSICAL
        }

        // 4. Net Exit Wealth winner (apples-to-apples after all upfront + holding + exit fees)
        val exitDiff = digitalNetSellValue.subtract(physicalNetWealth)
        val exitAdvantage = exitDiff.abs().setScale(2, RoundingMode.HALF_UP)
        val exitWinner = when {
            exitAdvantage <= TIE_TOLERANCE -> ComparisonWinner.TIE
            exitDiff > BigDecimal.ZERO -> ComparisonWinner.DIGITAL
            else -> ComparisonWinner.PHYSICAL
        }
        val loserWealth = physicalNetWealth.min(digitalNetSellValue)
        val exitAdvantagePercent = if (loserWealth > BigDecimal.ZERO && exitAdvantage > BigDecimal.ZERO) {
            exitAdvantage.multiply(HUNDRED, MC)
                .divide(loserWealth, 2, RoundingMode.HALF_UP)
        } else if (exitAdvantage > BigDecimal.ZERO && safeInvestment > BigDecimal.ZERO) {
            exitAdvantage.multiply(HUNDRED, MC)
                .divide(safeInvestment, 2, RoundingMode.HALF_UP)
        } else {
            PCT_ZERO
        }

        return PhysicalDigitalComparisonResult(
            isValid = true,
            holdingPeriodYears = safeYears,
            gstPercent = safeGstPct.setScale(2, RoundingMode.HALF_UP),
            physical = physicalBreakdown,
            digital = digitalBreakdown,
            upfrontWinner = upfrontWinner,
            upfrontSavingsAmount = upfrontSavings,
            exitWinner = exitWinner,
            exitAdvantageAmount = exitAdvantage,
            exitAdvantagePercent = exitAdvantagePercent
        )
    }

    private fun emptyResult(
        option: PhysicalGoldOption,
        years: Int,
        gstPercent: BigDecimal
    ): PhysicalDigitalComparisonResult {
        val emptyPhysical = PhysicalGoldBreakdown(
            option = option,
            effectiveRatePerGram = MONEY_ZERO,
            grossWeightGrams = GRAMS_ZERO,
            pureGoldGrams = GRAMS_ZERO,
            metalValue = MONEY_ZERO,
            upfrontMakingCharge = MONEY_ZERO,
            gstAmount = MONEY_ZERO,
            cumulativeLockerFee = MONEY_ZERO,
            totalCashPaid = MONEY_ZERO,
            projectedExitValue = MONEY_ZERO,
            resaleDeductionAmount = MONEY_ZERO,
            netResaleValue = MONEY_ZERO,
            netWealthAfterAllCosts = MONEY_ZERO,
            netGain = MONEY_ZERO
        )
        val emptyDigital = DigitalGoldBreakdown(
            effectiveRatePerGram = MONEY_ZERO,
            netGoldGrams = GRAMS_ZERO,
            metalValue = MONEY_ZERO,
            upfrontSpreadCost = MONEY_ZERO,
            gstAmount = MONEY_ZERO,
            cumulativeVaultFee = MONEY_ZERO,
            totalCashPaid = MONEY_ZERO,
            projectedExitValue = MONEY_ZERO,
            netSellValue = MONEY_ZERO,
            netGain = MONEY_ZERO
        )
        return PhysicalDigitalComparisonResult(
            isValid = false,
            holdingPeriodYears = years,
            gstPercent = gstPercent.setScale(2, RoundingMode.HALF_UP),
            physical = emptyPhysical,
            digital = emptyDigital,
            upfrontWinner = ComparisonWinner.NONE,
            upfrontSavingsAmount = MONEY_ZERO,
            exitWinner = ComparisonWinner.NONE,
            exitAdvantageAmount = MONEY_ZERO,
            exitAdvantagePercent = PCT_ZERO
        )
    }

    private val INSIGHT_TIE_THRESHOLD = BigDecimal("100.00")

    fun evaluateInsight(result: PhysicalDigitalComparisonResult): PhysicalDigitalInsight {
        if (!result.isValid) {
            return PhysicalDigitalInsight(
                kind = PhysicalDigitalInsightKind.NONE,
                gramDiff = GRAMS_ZERO,
                moneyAmount = MONEY_ZERO
            )
        }
        val physicalWealth = result.physical.netWealthAfterAllCosts
        val digitalWealth = result.digital.netSellValue
        val wealthDiff = digitalWealth.subtract(physicalWealth).abs().setScale(2, RoundingMode.HALF_UP)

        val physicalGrams = result.physical.pureGoldGrams
        val digitalGrams = result.digital.netGoldGrams
        val gramDiff = physicalGrams.subtract(digitalGrams).abs().setScale(3, RoundingMode.HALF_UP)

        if (wealthDiff <= INSIGHT_TIE_THRESHOLD) {
            return PhysicalDigitalInsight(
                kind = PhysicalDigitalInsightKind.TIE_WITHIN_100,
                gramDiff = gramDiff,
                moneyAmount = wealthDiff
            )
        }

        val kind = when {
            physicalGrams > digitalGrams && digitalWealth > physicalWealth ->
                PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_LOWER_VALUE
            digitalGrams >= physicalGrams && digitalWealth > physicalWealth ->
                PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_AND_VALUE
            physicalGrams >= digitalGrams && physicalWealth > digitalWealth ->
                PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_AND_VALUE
            else ->
                PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_LOWER_VALUE
        }
        val moneyAmount = if (kind == PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_LOWER_VALUE) {
            result.physical.resaleDeductionAmount.setScale(2, RoundingMode.HALF_UP)
        } else {
            wealthDiff
        }
        return PhysicalDigitalInsight(
            kind = kind,
            gramDiff = gramDiff,
            moneyAmount = moneyAmount
        )
    }

    private fun safeDivide(numerator: BigDecimal, denominator: BigDecimal, scale: Int): BigDecimal {
        if (denominator <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(scale, RoundingMode.HALF_UP)
        }
        return numerator.divide(denominator, scale, RoundingMode.HALF_UP)
    }

    private fun BigDecimal.coerceAtLeastZero(): BigDecimal =
        if (this < BigDecimal.ZERO) BigDecimal.ZERO else this

    private fun BigDecimal.coerceInRange(min: BigDecimal, max: BigDecimal): BigDecimal =
        when {
            this < min -> min
            this > max -> max
            else -> this
        }
}

/**
 * Pure Kotlin helper generating the dynamic "Surprising insight" summary from comparison results,
 * formatting grams to 3 decimals and rupees using Indian numbering (`en-IN`).
 */
fun buildInsight(result: PhysicalDigitalComparisonResult): String {
    val insight = PhysicalDigitalGoldEngine.evaluateInsight(result)
    if (insight.kind == PhysicalDigitalInsightKind.NONE) return ""

    val inFormatters = LocaleFormatters.forTagAndCurrency("en", "INR")
    val gramsFormatted = inFormatters.formatNumber(
        insight.gramDiff,
        minDecimals = 3,
        maxDecimals = 3
    )
    val absMoney = insight.moneyAmount.abs()
    val decimals = if (absMoney > BigDecimal.ZERO && absMoney < BigDecimal("100")) 2 else 0
    val rupeesFormatted = inFormatters.formatCurrency(absMoney, decimals = decimals)

    return when (insight.kind) {
        PhysicalDigitalInsightKind.NONE -> ""
        PhysicalDigitalInsightKind.TIE_WITHIN_100 ->
            "It's practically a tie — choose based on convenience and safety."
        PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_LOWER_VALUE ->
            "You get $gramsFormatted g more gold physically, but lose $rupeesFormatted at resale."
        PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_AND_VALUE ->
            "Digital gives $gramsFormatted g more gold and $rupeesFormatted more at exit."
        PhysicalDigitalInsightKind.PHYSICAL_MORE_GRAMS_AND_VALUE ->
            "Physical gives $gramsFormatted g more gold and $rupeesFormatted more at exit."
        PhysicalDigitalInsightKind.DIGITAL_MORE_GRAMS_LOWER_VALUE ->
            "Digital gives $gramsFormatted g more gold upfront, while Physical nets $rupeesFormatted more at exit."
    }
}
