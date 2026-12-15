package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.roundToLong

enum class MakingChargeType {
    PERCENT,
    PER_GRAM,
    FIXED
}

enum class WastageChargeType {
    PERCENT,
    GRAMS,
    FIXED
}

@Immutable
data class DealPurityPreset(
    val code: String,
    val fineness: Int,
    val metal: MetalType
)

@Immutable
data class ShopQuoteInput(
    val id: Int,
    val customName: String = "",
    val purityCode: String = DealFinderEngine.DEFAULT_GOLD_PURITY_CODE,
    val isCustomFineness: Boolean = false,
    val finenessInput: String = DealFinderEngine.DEFAULT_GOLD_FINENESS.toString(),
    val weightInput: String = DealFinderEngine.DEFAULT_WEIGHT_INPUT,
    val isNetWeightConfirmed: Boolean = true,
    val rateOverrideInput: String? = null,
    val makingChargeInput: String = "",
    val makingChargeType: MakingChargeType = MakingChargeType.PERCENT,
    val isMoreChargesExpanded: Boolean = false,
    val wastageInput: String = DealFinderEngine.DEFAULT_ZERO_INPUT,
    val wastageType: WastageChargeType = WastageChargeType.PERCENT,
    val otherChargesInput: String = DealFinderEngine.DEFAULT_ZERO_INPUT,
    val discountInput: String = DealFinderEngine.DEFAULT_ZERO_INPUT,
    val gstPercentInput: String = DealFinderEngine.DEFAULT_GST_PERCENT_INPUT,
    val manualFinalBillInput: String? = null,
    val isManualBillOverride: Boolean = false,
    val isRateEditable: Boolean = false,
    val rateEditFocusTrigger: Int = 0
)

@Immutable
data class ShopQuoteResult(
    val shopId: Int,
    val displayIndex: Int,
    val metal: MetalType,
    val customName: String,
    val hasCustomName: Boolean,
    val effectiveName: String,
    val purityCode: String,
    val isCustomFineness: Boolean,
    val actualFineness: Int,
    val weightGrams: Double,
    val pureEquivalentWeight: Double,
    val ratePerGram: Double,
    val isUsingLiveRate: Boolean,
    val makingChargeType: MakingChargeType,
    val makingInput: Double,
    val isMakingChargeEntered: Boolean,
    val wastageType: WastageChargeType,
    val wastageInput: Double,
    val otherCharges: Double,
    val discount: Double,
    val gstPercent: Double,
    val metalValue: Double,
    val makingAmount: Double,
    val wastageAmount: Double,
    val additionalChargesNet: Double,
    val taxableSubtotal: Double,
    val gstAmount: Double,
    val calculatedFinalBill: Double,
    val finalBill: Double,
    val isManualBillOverride: Boolean,
    val effectivePurePricePerGram: Double,
    val isValidQuote: Boolean
)

@Immutable
data class BudgetShopEstimate(
    val quote: ShopQuoteResult,
    val estimatedNetWeight: Double,
    val estimatedPureWeight: Double,
    val estimatedMakingAmount: Double,
    val estimatedWastageAmount: Double,
    val estimatedGstAmount: Double,
    val estimatedFinalBill: Double
)

@Immutable
data class SameBudgetComparison(
    val targetBudget: Double,
    val shopEstimates: List<BudgetShopEstimate>,
    val bestBudgetShops: List<BudgetShopEstimate>,
    val bestBudgetShop: BudgetShopEstimate?,
    val runnerUpShop: BudgetShopEstimate?,
    val extraPureGramsOverRunnerUp: Double,
    val effectivePriceDiffPerGram: Double,
    val effectivePriceDiffPercent: Double
) {
    val bestBudgetShopIds: Set<Int> get() = bestBudgetShops.map { it.quote.shopId }.toSet()
    val isBestBudgetTie: Boolean get() = bestBudgetShops.size > 1
}

@Immutable
data class DealComparisonResult(
    val metal: MetalType,
    val quotes: List<ShopQuoteResult>,
    val validQuotes: List<ShopQuoteResult>,
    val rankedByBestDeal: List<ShopQuoteResult>,
    val overallBestDealShops: List<ShopQuoteResult>,
    val overallBestDealShop: ShopQuoteResult?,
    val secondBestDealShop: ShopQuoteResult?,
    val lowestBillShops: List<ShopQuoteResult>,
    val lowestBillShop: ShopQuoteResult?,
    val lowestMakingShops: List<ShopQuoteResult>,
    val lowestMakingShop: ShopQuoteResult?,
    val lowestAdditionalChargesShops: List<ShopQuoteResult>,
    val lowestAdditionalChargesShop: ShopQuoteResult?,
    val maxPureMetalShops: List<ShopQuoteResult>,
    val maxPureMetalShop: ShopQuoteResult?,
    val areAllValidShopsIdentical: Boolean
) {
    val isComparisonReady: Boolean
        get() = quotes.size >= DealFinderEngine.MIN_SHOPS && quotes.all { it.isValidQuote }
    val isOverallBestDealTie: Boolean
        get() = isComparisonReady && overallBestDealShops.size > 1
    val isLowestBillTie: Boolean
        get() = isComparisonReady && lowestBillShops.size > 1
    val bestDealShopIds: Set<Int>
        get() = if (isComparisonReady) overallBestDealShops.map { it.shopId }.toSet() else emptySet()
    val lowestBillShopIds: Set<Int>
        get() = if (isComparisonReady) lowestBillShops.map { it.shopId }.toSet() else emptySet()
    val bestDealShopId: Int?
        get() = if (isComparisonReady && overallBestDealShops.size == 1) overallBestDealShop?.shopId else null
    val lowestBillShopId: Int?
        get() = if (isComparisonReady && lowestBillShops.size == 1) lowestBillShop?.shopId else null
    val defaultComparisonBudget: Double
        get() = overallBestDealShop?.finalBill ?: 0.0
}

/**
 * Pure Kotlin Double comparison engine with strict 1e-4 floating-point tie detection
 * for purity-adjusted gold & silver deal ranking normalized to 999 fine pure metal equivalent.
 */
object DealFinderEngine {

    const val EPSILON = 1e-4
    const val MIN_SHOPS = 2
    const val MAX_SHOPS = 5
    const val FINENESS_MAX = 999.0
    const val DEFAULT_WEIGHT_INPUT = "10"
    const val DEFAULT_ZERO_INPUT = "0"
    const val DEFAULT_GST_PERCENT_INPUT = "3"
    const val DEFAULT_GOLD_PURITY_CODE = "22K"
    const val DEFAULT_GOLD_FINENESS = 916
    const val DEFAULT_SILVER_PURITY_CODE = "999"
    const val DEFAULT_SILVER_FINENESS = 999

    val GOLD_PRESETS = listOf(
        DealPurityPreset("24K", 999, MetalType.GOLD),
        DealPurityPreset("22K", 916, MetalType.GOLD),
        DealPurityPreset("18K", 750, MetalType.GOLD),
        DealPurityPreset("14K", 585, MetalType.GOLD)
    )

    val SILVER_PRESETS = listOf(
        DealPurityPreset("999", 999, MetalType.SILVER),
        DealPurityPreset("925", 925, MetalType.SILVER),
        DealPurityPreset("900", 900, MetalType.SILVER),
        DealPurityPreset("835", 835, MetalType.SILVER)
    )

    fun presetsFor(metal: MetalType): List<DealPurityPreset> = when (metal) {
        MetalType.GOLD -> GOLD_PRESETS
        MetalType.SILVER -> SILVER_PRESETS
    }

    fun defaultPreset(metal: MetalType): DealPurityPreset = when (metal) {
        MetalType.GOLD -> GOLD_PRESETS[1] // 22K (916)
        MetalType.SILVER -> SILVER_PRESETS[0] // 999 Fine
    }

    fun computeLiveRateForFineness(
        metal: MetalType,
        purityCode: String,
        isCustomFineness: Boolean,
        actualFineness: Int,
        base999RatePerGram: Double
    ): Double {
        if (!base999RatePerGram.isFinite() || base999RatePerGram <= 0.0) return 0.0
        val clampedFineness = actualFineness.coerceIn(0, 999)
        if (clampedFineness <= 0) return 0.0
        return if (!isCustomFineness && metal == MetalType.GOLD && purityCode in setOf("24K", "22K", "18K", "14K")) {
            MetalCalculator.computePurityRate(metal, purityCode, base999RatePerGram).toDouble()
        } else {
            round2(base999RatePerGram * (clampedFineness / FINENESS_MAX))
        }
    }

    fun evaluateShop(
        input: ShopQuoteInput,
        displayIndex: Int,
        metal: MetalType,
        base999RatePerGram: Double
    ): ShopQuoteResult {
        val actualFineness = input.finenessInput.trim().toIntOrNull() ?: 0
        val weightGrams = parseNonNegativeDouble(input.weightInput)

        val liveRateForShop = computeLiveRateForFineness(
            metal = metal,
            purityCode = input.purityCode,
            isCustomFineness = input.isCustomFineness,
            actualFineness = actualFineness,
            base999RatePerGram = base999RatePerGram
        )
        val isUsingLiveRate = input.rateOverrideInput == null
        val ratePerGram = if (input.rateOverrideInput == null) {
            liveRateForShop
        } else {
            parseNonNegativeDouble(input.rateOverrideInput)
        }

        val trimmedMaking = input.makingChargeInput.trim().replace(",", "")
        val parsedMaking = trimmedMaking.toDoubleOrNull()
        val isMakingChargeEntered = trimmedMaking.isNotEmpty() &&
            parsedMaking != null &&
            parsedMaking.isFinite() &&
            parsedMaking >= 0.0
        val makingInput = if (isMakingChargeEntered) parsedMaking!! else 0.0
        val wastageInput = parseNonNegativeDouble(input.wastageInput)
        val otherCharges = parseNonNegativeDouble(input.otherChargesInput)
        val discount = parseNonNegativeDouble(input.discountInput)
        val gstPercent = parseNonNegativeDouble(input.gstPercentInput)

        val metalValue = weightGrams * ratePerGram
        val makingAmount = when (input.makingChargeType) {
            MakingChargeType.PERCENT -> metalValue * (makingInput / 100.0)
            MakingChargeType.PER_GRAM -> makingInput * weightGrams
            MakingChargeType.FIXED -> makingInput
        }
        val wastageAmount = when (input.wastageType) {
            WastageChargeType.PERCENT -> metalValue * (wastageInput / 100.0)
            WastageChargeType.GRAMS -> wastageInput * ratePerGram
            WastageChargeType.FIXED -> wastageInput
        }
        val additionalChargesNet = wastageAmount + otherCharges - discount
        val taxableSubtotal = (metalValue + makingAmount + wastageAmount + otherCharges - discount)
            .coerceAtLeast(0.0)
        val gstAmount = taxableSubtotal * (gstPercent / 100.0)
        val calculatedFinalBill = taxableSubtotal + gstAmount

        val manualBill = if (input.isManualBillOverride) {
            parseNonNegativeDouble(input.manualFinalBillInput)
        } else {
            0.0
        }
        val finalBill = if (input.isManualBillOverride) manualBill else calculatedFinalBill

        val pureEquivalentWeight = if (actualFineness in 1..999 && weightGrams > 0.0) {
            weightGrams * (actualFineness / FINENESS_MAX)
        } else {
            0.0
        }
        val effectivePurePricePerGram = if (pureEquivalentWeight > 0.0 && finalBill > 0.0) {
            finalBill / pureEquivalentWeight
        } else {
            0.0
        }

        val isValidQuote = weightGrams > 0.0 &&
            actualFineness in 1..999 &&
            finalBill > 0.0 &&
            (input.isManualBillOverride || (ratePerGram > 0.0 && isMakingChargeEntered))

        val trimmedCustom = input.customName.trim()
        val hasCustom = trimmedCustom.isNotEmpty()
        val effectiveName = if (hasCustom) trimmedCustom else "Shop $displayIndex"

        return ShopQuoteResult(
            shopId = input.id,
            displayIndex = displayIndex,
            metal = metal,
            customName = trimmedCustom,
            hasCustomName = hasCustom,
            effectiveName = effectiveName,
            purityCode = if (input.isCustomFineness) "Custom" else input.purityCode,
            isCustomFineness = input.isCustomFineness,
            actualFineness = actualFineness,
            weightGrams = weightGrams,
            pureEquivalentWeight = pureEquivalentWeight,
            ratePerGram = ratePerGram,
            isUsingLiveRate = isUsingLiveRate,
            makingChargeType = input.makingChargeType,
            makingInput = makingInput,
            isMakingChargeEntered = isMakingChargeEntered,
            wastageType = input.wastageType,
            wastageInput = wastageInput,
            otherCharges = otherCharges,
            discount = discount,
            gstPercent = gstPercent,
            metalValue = metalValue,
            makingAmount = makingAmount,
            wastageAmount = wastageAmount,
            additionalChargesNet = additionalChargesNet,
            taxableSubtotal = taxableSubtotal,
            gstAmount = gstAmount,
            calculatedFinalBill = calculatedFinalBill,
            finalBill = finalBill,
            isManualBillOverride = input.isManualBillOverride,
            effectivePurePricePerGram = effectivePurePricePerGram,
            isValidQuote = isValidQuote
        )
    }

    fun compareShops(
        shops: List<ShopQuoteInput>,
        metal: MetalType,
        base999RatePerGram: Double
    ): DealComparisonResult {
        val evaluated = shops.mapIndexed { index, input ->
            evaluateShop(
                input = input,
                displayIndex = index + 1,
                metal = metal,
                base999RatePerGram = base999RatePerGram
            )
        }

        val validQuotes = evaluated.filter { it.isValidQuote }
        val isReady = evaluated.size >= MIN_SHOPS && evaluated.all { it.isValidQuote }

        if (!isReady) {
            return DealComparisonResult(
                metal = metal,
                quotes = evaluated,
                validQuotes = validQuotes,
                rankedByBestDeal = emptyList(),
                overallBestDealShops = emptyList(),
                overallBestDealShop = null,
                secondBestDealShop = null,
                lowestBillShops = emptyList(),
                lowestBillShop = null,
                lowestMakingShops = emptyList(),
                lowestMakingShop = null,
                lowestAdditionalChargesShops = emptyList(),
                lowestAdditionalChargesShop = null,
                maxPureMetalShops = emptyList(),
                maxPureMetalShop = null,
                areAllValidShopsIdentical = false
            )
        }

        val rankedByBestDeal = validQuotes.sortedWith(
            compareBy<ShopQuoteResult> { it.effectivePurePricePerGram }
                .thenBy { it.finalBill }
                .thenBy { it.displayIndex }
        )

        val minEffectiveRate = validQuotes.minOf { it.effectivePurePricePerGram }
        val overallBestDealShops = rankedByBestDeal
            .filter { nearlyEqual(it.effectivePurePricePerGram, minEffectiveRate) }
            .sortedBy { it.displayIndex }
        val overallBestDeal = overallBestDealShops.firstOrNull()
        val nonTiedRunnerUp = rankedByBestDeal
            .firstOrNull { !nearlyEqual(it.effectivePurePricePerGram, minEffectiveRate) }

        val minFinalBill = validQuotes.minOf { it.finalBill }
        val lowestBillShops = validQuotes
            .filter { nearlyEqual(it.finalBill, minFinalBill) }
            .sortedBy { it.displayIndex }
        val lowestBillShop = lowestBillShops.firstOrNull()

        val minMaking = validQuotes.minOf { it.makingAmount }
        val lowestMakingShops = validQuotes
            .filter { nearlyEqual(it.makingAmount, minMaking) }
            .sortedBy { it.displayIndex }
        val lowestMakingShop = lowestMakingShops.firstOrNull()

        val minAdditional = validQuotes.minOf { it.additionalChargesNet }
        val lowestAdditionalShops = validQuotes
            .filter { nearlyEqual(it.additionalChargesNet, minAdditional) }
            .sortedBy { it.displayIndex }
        val lowestAdditionalShop = lowestAdditionalShops.firstOrNull()

        val maxPure = validQuotes.maxOf { it.pureEquivalentWeight }
        val maxPureMetalShops = validQuotes
            .filter { nearlyEqual(it.pureEquivalentWeight, maxPure) }
            .sortedBy { it.displayIndex }
        val maxPureMetalShop = maxPureMetalShops.firstOrNull()

        val firstValid = validQuotes.first()
        val areAllIdentical = overallBestDealShops.size == validQuotes.size &&
            validQuotes.all { q ->
                nearlyEqual(q.effectivePurePricePerGram, firstValid.effectivePurePricePerGram) &&
                    nearlyEqual(q.finalBill, firstValid.finalBill) &&
                    nearlyEqual(q.weightGrams, firstValid.weightGrams) &&
                    q.actualFineness == firstValid.actualFineness &&
                    nearlyEqual(q.ratePerGram, firstValid.ratePerGram) &&
                    nearlyEqual(q.makingAmount, firstValid.makingAmount) &&
                    nearlyEqual(q.wastageAmount, firstValid.wastageAmount) &&
                    nearlyEqual(q.otherCharges, firstValid.otherCharges) &&
                    nearlyEqual(q.discount, firstValid.discount) &&
                    nearlyEqual(q.gstPercent, firstValid.gstPercent) &&
                    nearlyEqual(q.pureEquivalentWeight, firstValid.pureEquivalentWeight)
            }

        return DealComparisonResult(
            metal = metal,
            quotes = evaluated,
            validQuotes = validQuotes,
            rankedByBestDeal = rankedByBestDeal,
            overallBestDealShops = overallBestDealShops,
            overallBestDealShop = overallBestDeal,
            secondBestDealShop = nonTiedRunnerUp,
            lowestBillShops = lowestBillShops,
            lowestBillShop = lowestBillShop,
            lowestMakingShops = lowestMakingShops,
            lowestMakingShop = lowestMakingShop,
            lowestAdditionalChargesShops = lowestAdditionalShops,
            lowestAdditionalChargesShop = lowestAdditionalShop,
            maxPureMetalShops = maxPureMetalShops,
            maxPureMetalShop = maxPureMetalShop,
            areAllValidShopsIdentical = areAllIdentical
        )
    }

    /**
     * Computes same-budget pure metal equivalent, net weight, and estimated charges for every valid shop.
     */
    fun compareAtSameBudget(
        comparison: DealComparisonResult,
        targetBudget: Double
    ): SameBudgetComparison {
        val budget = if (targetBudget.isFinite() && targetBudget > 0.0) targetBudget else 0.0
        if (!comparison.isComparisonReady || budget <= 0.0) {
            return SameBudgetComparison(
                targetBudget = budget,
                shopEstimates = emptyList(),
                bestBudgetShops = emptyList(),
                bestBudgetShop = null,
                runnerUpShop = null,
                extraPureGramsOverRunnerUp = 0.0,
                effectivePriceDiffPerGram = 0.0,
                effectivePriceDiffPercent = 0.0
            )
        }

        val estimates = comparison.rankedByBestDeal.map { quote ->
            estimateForBudget(quote, budget)
        }.sortedWith(
            compareByDescending<BudgetShopEstimate> { it.estimatedPureWeight }
                .thenBy { it.quote.displayIndex }
        )

        val maxPure = estimates.maxOf { it.estimatedPureWeight }
        val bestBudgetShops = estimates
            .filter { nearlyEqual(it.estimatedPureWeight, maxPure) }
            .sortedBy { it.quote.displayIndex }
        val bestBudget = bestBudgetShops.firstOrNull()
        val nonTiedRunnerUp = estimates
            .firstOrNull { !nearlyEqual(it.estimatedPureWeight, maxPure) }

        val extraPureGrams = if (bestBudget != null && nonTiedRunnerUp != null) {
            (bestBudget.estimatedPureWeight - nonTiedRunnerUp.estimatedPureWeight).coerceAtLeast(0.0)
        } else {
            0.0
        }

        val bestPrice = bestBudget?.quote?.effectivePurePricePerGram ?: 0.0
        val runnerUpPrice = nonTiedRunnerUp?.quote?.effectivePurePricePerGram ?: 0.0
        val priceDiff = if (nonTiedRunnerUp != null) (runnerUpPrice - bestPrice).coerceAtLeast(0.0) else 0.0
        val priceDiffPct = if (nonTiedRunnerUp != null && runnerUpPrice > 0.0) (priceDiff / runnerUpPrice) * 100.0 else 0.0

        return SameBudgetComparison(
            targetBudget = budget,
            shopEstimates = estimates,
            bestBudgetShops = bestBudgetShops,
            bestBudgetShop = bestBudget,
            runnerUpShop = nonTiedRunnerUp,
            extraPureGramsOverRunnerUp = extraPureGrams,
            effectivePriceDiffPerGram = priceDiff,
            effectivePriceDiffPercent = priceDiffPct
        )
    }

    private fun estimateForBudget(
        quote: ShopQuoteResult,
        budget: Double
    ): BudgetShopEstimate {
        if (quote.isManualBillOverride || quote.ratePerGram <= 0.0) {
            val estPure = if (quote.effectivePurePricePerGram > 0.0) budget / quote.effectivePurePricePerGram else 0.0
            val estNet = if (quote.actualFineness > 0) estPure / (quote.actualFineness / FINENESS_MAX) else 0.0
            val ratio = if (quote.finalBill > 0.0) budget / quote.finalBill else 0.0
            return BudgetShopEstimate(
                quote = quote,
                estimatedNetWeight = estNet,
                estimatedPureWeight = estPure,
                estimatedMakingAmount = quote.makingAmount * ratio,
                estimatedWastageAmount = quote.wastageAmount * ratio,
                estimatedGstAmount = quote.gstAmount * ratio,
                estimatedFinalBill = budget
            )
        }

        val makingPerGram = when (quote.makingChargeType) {
            MakingChargeType.PERCENT -> quote.ratePerGram * (quote.makingInput / 100.0)
            MakingChargeType.PER_GRAM -> quote.makingInput
            MakingChargeType.FIXED -> 0.0
        }
        val wastagePerGram = when (quote.wastageType) {
            WastageChargeType.PERCENT -> quote.ratePerGram * (quote.wastageInput / 100.0)
            WastageChargeType.GRAMS, WastageChargeType.FIXED -> 0.0
        }
        val variablePerGram = quote.ratePerGram + makingPerGram + wastagePerGram
        val fixedWastageValue = when (quote.wastageType) {
            WastageChargeType.PERCENT -> 0.0
            WastageChargeType.GRAMS -> quote.wastageInput * quote.ratePerGram
            WastageChargeType.FIXED -> quote.wastageInput
        }
        val fixedNetExtra = (if (quote.makingChargeType == MakingChargeType.FIXED) quote.makingInput else 0.0) +
            fixedWastageValue +
            quote.otherCharges - quote.discount
        val gstMultiplier = 1.0 + (quote.gstPercent / 100.0)
        val targetTaxable = if (gstMultiplier > 0.0) budget / gstMultiplier else budget

        val estNetWeight = if (variablePerGram > 0.0) {
            ((targetTaxable - fixedNetExtra) / variablePerGram).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val estPureWeight = estNetWeight * (quote.actualFineness / FINENESS_MAX)
        val estMetalValue = estNetWeight * quote.ratePerGram
        val estMaking = when (quote.makingChargeType) {
            MakingChargeType.PERCENT -> estMetalValue * (quote.makingInput / 100.0)
            MakingChargeType.PER_GRAM -> quote.makingInput * estNetWeight
            MakingChargeType.FIXED -> quote.makingInput
        }
        val estWastage = when (quote.wastageType) {
            WastageChargeType.PERCENT -> estMetalValue * (quote.wastageInput / 100.0)
            WastageChargeType.GRAMS -> quote.wastageInput * quote.ratePerGram
            WastageChargeType.FIXED -> quote.wastageInput
        }
        val estTaxable = (estMetalValue + estMaking + estWastage + quote.otherCharges - quote.discount).coerceAtLeast(0.0)
        val estGst = estTaxable * (quote.gstPercent / 100.0)
        val estFinalBill = estTaxable + estGst

        return BudgetShopEstimate(
            quote = quote,
            estimatedNetWeight = estNetWeight,
            estimatedPureWeight = estPureWeight,
            estimatedMakingAmount = estMaking,
            estimatedWastageAmount = estWastage,
            estimatedGstAmount = estGst,
            estimatedFinalBill = estFinalBill
        )
    }

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 100.0).roundToLong() / 100.0
    }

    private fun nearlyEqual(a: Double, b: Double): Boolean =
        a.isFinite() && b.isFinite() && abs(a - b) <= EPSILON

    private fun parseNonNegativeDouble(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val normalized = raw.trim().replace(",", "")
        val parsed = normalized.toDoubleOrNull() ?: return 0.0
        return if (!parsed.isFinite() || parsed < 0.0) 0.0 else parsed
    }
}
