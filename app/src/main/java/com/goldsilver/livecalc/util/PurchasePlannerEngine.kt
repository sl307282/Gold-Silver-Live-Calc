package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class PlannerPurchaseType {
    COIN,
    JEWELLERY
}

enum class JewelleryTierKind {
    LOW_PLAIN,
    STANDARD,
    DESIGNER,
    ANTIQUE_TEMPLE,
    YOUR_RATE
}

@Immutable
data class CoinDenomination(
    val grams: BigDecimal,
    val isKilogramLabel: Boolean = grams >= BigDecimal("1000")
)

@Immutable
data class CoinCombinationItem(
    val denomination: CoinDenomination,
    val count: Int,
    val totalGrams: BigDecimal,
    val totalCost: BigDecimal
)

@Immutable
data class CoinUniformAlternative(
    val denomination: CoinDenomination,
    val count: Int,
    val totalGrams: BigDecimal,
    val totalCost: BigDecimal
)

@Immutable
data class CoinUpgradeSuggestion(
    val denomination: CoinDenomination,
    val totalCost: BigDecimal,
    val extraNeeded: BigDecimal
)

@Immutable
data class CoinPlanResult(
    val combinationItems: List<CoinCombinationItem>,
    val totalCoinGrams: BigDecimal,
    val totalCoinCost: BigDecimal,
    val remainingCash: BigDecimal,
    val alternativeUniformSplit: CoinUniformAlternative?,
    val upgradeSuggestions: List<CoinUpgradeSuggestion>,
    val smallestDenomination: CoinDenomination
)

@Immutable
data class JewelleryTierComparison(
    val tierKind: JewelleryTierKind,
    val makingChargePercent: BigDecimal,
    val purchasableGrams: BigDecimal,
    val metalValue: BigDecimal,
    val makingChargeAmount: BigDecimal,
    val gstAmount: BigDecimal,
    val totalCost: BigDecimal,
    val isUserTier: Boolean,
    val isBestValue: Boolean,
    val extraGramsDelta: BigDecimal
)

@Immutable
data class JewelleryBreakdown(
    val purchasableGrams: BigDecimal,
    val metalValue: BigDecimal,
    val makingChargePercent: BigDecimal,
    val makingChargeAmount: BigDecimal,
    val subtotal: BigDecimal,
    val gstAmount: BigDecimal,
    val totalPayable: BigDecimal
)

@Immutable
data class PurchasePlanResult(
    val metal: MetalType,
    val purchaseType: PlannerPurchaseType,
    val purityCode: String,
    val budget: BigDecimal,
    val ratePerGram: BigDecimal,
    val makingChargePercent: BigDecimal,
    val includeGst: Boolean,
    val taxPercent: BigDecimal,
    val effectiveRatePerGram: BigDecimal,
    val maxPurchasableGrams: BigDecimal,
    val gramsWithGst: BigDecimal,
    val gramsWithoutGst: BigDecimal,
    val coinPlan: CoinPlanResult?,
    val jewelleryBreakdown: JewelleryBreakdown?,
    val jewelleryComparisons: List<JewelleryTierComparison>,
    val bestValueExtraGrams: BigDecimal
)

/**
 * Pure BigDecimal reverse-budget engine for planning Gold & Silver coin combinations
 * and comparing jewellery making-charge tiers.
 */
object PurchasePlannerEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MONEY_ZERO = BigDecimal("0.00")
    private val GRAMS_ZERO = BigDecimal("0.000")
    private val EPSILON_GRAMS = BigDecimal("0.000001")
    private val EPSILON_CASH = BigDecimal("0.01")

    val DEFAULT_TAX_PERCENT = BigDecimal("3")
    const val DEFAULT_BUDGET = 100_000.0
    const val DEFAULT_COIN_MAKING_PERCENT = 0.0
    const val DEFAULT_JEWELLERY_MAKING_PERCENT = 12.0

    val GOLD_COIN_DENOMINATIONS: List<CoinDenomination> = listOf(
        CoinDenomination(BigDecimal("0.5")),
        CoinDenomination(BigDecimal("1")),
        CoinDenomination(BigDecimal("2")),
        CoinDenomination(BigDecimal("4")),
        CoinDenomination(BigDecimal("5")),
        CoinDenomination(BigDecimal("8")),
        CoinDenomination(BigDecimal("10")),
        CoinDenomination(BigDecimal("20")),
        CoinDenomination(BigDecimal("50")),
        CoinDenomination(BigDecimal("100"))
    )

    val SILVER_COIN_DENOMINATIONS: List<CoinDenomination> = listOf(
        CoinDenomination(BigDecimal("5")),
        CoinDenomination(BigDecimal("10")),
        CoinDenomination(BigDecimal("20")),
        CoinDenomination(BigDecimal("50")),
        CoinDenomination(BigDecimal("100")),
        CoinDenomination(BigDecimal("250")),
        CoinDenomination(BigDecimal("500")),
        CoinDenomination(BigDecimal("1000"), isKilogramLabel = true)
    )

    fun lockedCoinPurity(metal: MetalType): String = when (metal) {
        MetalType.GOLD -> "24K"
        MetalType.SILVER -> "999"
    }

    fun defaultJewelleryPurity(metal: MetalType): String = when (metal) {
        MetalType.GOLD -> "22K"
        MetalType.SILVER -> "925"
    }

    fun jewelleryPurityOptions(metal: MetalType): List<String> = when (metal) {
        MetalType.GOLD -> listOf("24K", "22K", "18K", "14K")
        MetalType.SILVER -> listOf("999", "925")
    }

    fun computeEffectiveRatePerGram(
        ratePerGram: BigDecimal,
        makingChargePercent: BigDecimal,
        includeTax: Boolean,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT
    ): BigDecimal {
        if (ratePerGram <= BigDecimal.ZERO) return BigDecimal.ZERO
        val safeMc = if (makingChargePercent < BigDecimal.ZERO) BigDecimal.ZERO else makingChargePercent
        val safeTax = if (taxPercent < BigDecimal.ZERO) BigDecimal.ZERO else taxPercent
        val mcMultiplier = BigDecimal.ONE.add(safeMc.divide(HUNDRED, MC), MC)
        val taxMultiplier = if (includeTax) BigDecimal.ONE.add(safeTax.divide(HUNDRED, MC), MC) else BigDecimal.ONE
        return ratePerGram.multiply(mcMultiplier, MC).multiply(taxMultiplier, MC)
    }

    fun computePlan(
        metal: MetalType,
        purchaseType: PlannerPurchaseType,
        purityCode: String,
        budget: BigDecimal,
        ratePerGram: BigDecimal,
        makingChargePercent: BigDecimal,
        includeGst: Boolean,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT
    ): PurchasePlanResult {
        val safeBudget = if (budget > BigDecimal.ZERO) budget.setScale(2, RoundingMode.HALF_UP) else MONEY_ZERO
        val safeRate = if (ratePerGram > BigDecimal.ZERO) ratePerGram else BigDecimal.ZERO
        val safeMc = if (makingChargePercent >= BigDecimal.ZERO) makingChargePercent else BigDecimal.ZERO
        val safeTax = if (taxPercent >= BigDecimal.ZERO) taxPercent else BigDecimal.ZERO

        val effectiveWithTax = computeEffectiveRatePerGram(safeRate, safeMc, includeTax = true, taxPercent = safeTax)
        val effectiveWithoutTax = computeEffectiveRatePerGram(safeRate, safeMc, includeTax = false, taxPercent = safeTax)
        val effectiveActive = if (includeGst) effectiveWithTax else effectiveWithoutTax

        val gramsWithTax = if (safeBudget > BigDecimal.ZERO && effectiveWithTax > BigDecimal.ZERO) {
            safeBudget.divide(effectiveWithTax, 4, RoundingMode.HALF_UP)
        } else GRAMS_ZERO
        val gramsWithoutTax = if (safeBudget > BigDecimal.ZERO && effectiveWithoutTax > BigDecimal.ZERO) {
            safeBudget.divide(effectiveWithoutTax, 4, RoundingMode.HALF_UP)
        } else GRAMS_ZERO
        val maxPurchasableGrams = if (includeGst) gramsWithTax else gramsWithoutTax

        val coinPlan = if (purchaseType == PlannerPurchaseType.COIN) {
            buildCoinPlan(
                metal = metal,
                budget = safeBudget,
                effectiveRatePerGram = effectiveActive,
                maxPurchasableGrams = maxPurchasableGrams
            )
        } else null

        val (jewelleryBreakdown, comparisons, bestExtra) = if (purchaseType == PlannerPurchaseType.JEWELLERY) {
            val selectedBreakdown = buildJewelleryBreakdown(
                budget = safeBudget,
                ratePerGram = safeRate,
                makingChargePercent = safeMc,
                includeTax = includeGst,
                taxPercent = safeTax,
                purchasableGrams = maxPurchasableGrams
            )
            val (tiers, extra) = buildJewelleryTierComparisons(
                budget = safeBudget,
                ratePerGram = safeRate,
                userMakingChargePercent = safeMc,
                includeTax = includeGst,
                taxPercent = safeTax,
                userPurchasableGrams = maxPurchasableGrams
            )
            Triple(selectedBreakdown, tiers, extra)
        } else Triple(null, emptyList(), GRAMS_ZERO)

        return PurchasePlanResult(
            metal = metal,
            purchaseType = purchaseType,
            purityCode = purityCode,
            budget = safeBudget,
            ratePerGram = safeRate.setScale(2, RoundingMode.HALF_UP),
            makingChargePercent = safeMc,
            includeGst = includeGst,
            taxPercent = safeTax,
            effectiveRatePerGram = effectiveActive.setScale(2, RoundingMode.HALF_UP),
            maxPurchasableGrams = maxPurchasableGrams,
            gramsWithGst = gramsWithTax,
            gramsWithoutGst = gramsWithoutTax,
            coinPlan = coinPlan,
            jewelleryBreakdown = jewelleryBreakdown,
            jewelleryComparisons = comparisons,
            bestValueExtraGrams = bestExtra
        )
    }

    fun computePlan(
        metal: MetalType,
        purchaseType: PlannerPurchaseType,
        purityCode: String,
        budget: Double,
        ratePerGram: Double,
        makingChargePercent: Double,
        includeGst: Boolean,
        taxPercent: Double = 3.0
    ): PurchasePlanResult {
        val bdBudget = if (budget.isFinite()) BigDecimal.valueOf(budget) else BigDecimal.ZERO
        val bdRate = if (ratePerGram.isFinite()) BigDecimal.valueOf(ratePerGram) else BigDecimal.ZERO
        val bdMc = if (makingChargePercent.isFinite()) BigDecimal.valueOf(makingChargePercent) else BigDecimal.ZERO
        val bdTax = if (taxPercent.isFinite()) BigDecimal.valueOf(taxPercent) else DEFAULT_TAX_PERCENT
        return computePlan(metal, purchaseType, purityCode, bdBudget, bdRate, bdMc, includeGst, bdTax)
    }

    private fun buildCoinPlan(
        metal: MetalType,
        budget: BigDecimal,
        effectiveRatePerGram: BigDecimal,
        maxPurchasableGrams: BigDecimal
    ): CoinPlanResult {
        val denominations = when (metal) {
            MetalType.GOLD -> GOLD_COIN_DENOMINATIONS
            MetalType.SILVER -> SILVER_COIN_DENOMINATIONS
        }
        val smallest = denominations.first()

        if (budget <= BigDecimal.ZERO || effectiveRatePerGram <= BigDecimal.ZERO || maxPurchasableGrams <= BigDecimal.ZERO) {
            return CoinPlanResult(
                combinationItems = emptyList(),
                totalCoinGrams = GRAMS_ZERO,
                totalCoinCost = MONEY_ZERO,
                remainingCash = budget,
                alternativeUniformSplit = null,
                upgradeSuggestions = emptyList(),
                smallestDenomination = smallest
            )
        }

        var remainingGrams = maxPurchasableGrams
        var remainingCash = budget
        val items = mutableListOf<CoinCombinationItem>()

        for (denom in denominations.sortedByDescending { it.grams }) {
            val maxByWeight = remainingGrams.add(EPSILON_GRAMS).divide(denom.grams, 0, RoundingMode.FLOOR).toInt()
            val unitCost = denom.grams.multiply(effectiveRatePerGram, MC)
            val maxByCash = if (unitCost > BigDecimal.ZERO) {
                remainingCash.add(EPSILON_CASH).divide(unitCost, 0, RoundingMode.FLOOR).toInt()
            } else 0
            val count = minOf(maxByWeight, maxByCash)
            if (count > 0) {
                val grams = denom.grams.multiply(BigDecimal.valueOf(count.toLong()))
                val cost = grams.multiply(effectiveRatePerGram, MC).setScale(2, RoundingMode.HALF_UP)
                items += CoinCombinationItem(
                    denomination = denom,
                    count = count,
                    totalGrams = grams,
                    totalCost = cost
                )
                remainingGrams = remainingGrams.subtract(grams)
                remainingCash = remainingCash.subtract(cost).max(MONEY_ZERO)
            }
        }

        val totalCoinGrams = items.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.totalGrams) }
        val totalCoinCost = items.fold(MONEY_ZERO) { acc, it -> acc.add(it.totalCost) }.setScale(2, RoundingMode.HALF_UP)
        val cashLeft = budget.subtract(totalCoinCost).max(MONEY_ZERO).setScale(2, RoundingMode.HALF_UP)

        val uniformUnit = when (metal) {
            MetalType.GOLD -> denominations.firstOrNull { it.grams.compareTo(BigDecimal.ONE) == 0 }
            MetalType.SILVER -> denominations.firstOrNull { it.grams.compareTo(BigDecimal.TEN) == 0 }
                ?: denominations.firstOrNull { it.grams.compareTo(BigDecimal("5")) == 0 }
        }
        val alternativeUniform = uniformUnit?.let { unit ->
            val maxUniformCount = maxPurchasableGrams.add(EPSILON_GRAMS).divide(unit.grams, 0, RoundingMode.FLOOR).toInt()
            val isAlreadyUniformSameDenom = items.size == 1 && items.first().denomination.grams.compareTo(unit.grams) == 0
            if (maxUniformCount >= 2 && !isAlreadyUniformSameDenom) {
                val uGrams = unit.grams.multiply(BigDecimal.valueOf(maxUniformCount.toLong()))
                val uCost = uGrams.multiply(effectiveRatePerGram, MC).setScale(2, RoundingMode.HALF_UP)
                if (uCost <= budget.add(EPSILON_CASH)) {
                    CoinUniformAlternative(
                        denomination = unit,
                        count = maxUniformCount,
                        totalGrams = uGrams,
                        totalCost = uCost
                    )
                } else null
            } else null
        }

        val upgrades = denominations
            .filter { it.grams > maxPurchasableGrams.add(EPSILON_GRAMS) }
            .take(2)
            .map { denom ->
                val coinCost = denom.grams.multiply(effectiveRatePerGram, MC).setScale(2, RoundingMode.HALF_UP)
                CoinUpgradeSuggestion(
                    denomination = denom,
                    totalCost = coinCost,
                    extraNeeded = coinCost.subtract(budget).max(MONEY_ZERO).setScale(2, RoundingMode.HALF_UP)
                )
            }

        return CoinPlanResult(
            combinationItems = items,
            totalCoinGrams = totalCoinGrams,
            totalCoinCost = totalCoinCost,
            remainingCash = cashLeft,
            alternativeUniformSplit = alternativeUniform,
            upgradeSuggestions = upgrades,
            smallestDenomination = smallest
        )
    }

    private fun buildJewelleryBreakdown(
        budget: BigDecimal,
        ratePerGram: BigDecimal,
        makingChargePercent: BigDecimal,
        includeTax: Boolean,
        taxPercent: BigDecimal,
        purchasableGrams: BigDecimal
    ): JewelleryBreakdown {
        if (budget <= BigDecimal.ZERO || ratePerGram <= BigDecimal.ZERO || purchasableGrams <= BigDecimal.ZERO) {
            return JewelleryBreakdown(
                purchasableGrams = GRAMS_ZERO,
                metalValue = MONEY_ZERO,
                makingChargePercent = makingChargePercent,
                makingChargeAmount = MONEY_ZERO,
                subtotal = MONEY_ZERO,
                gstAmount = MONEY_ZERO,
                totalPayable = MONEY_ZERO
            )
        }
        val metalValue = purchasableGrams.multiply(ratePerGram, MC).setScale(2, RoundingMode.HALF_UP)
        val mcAmount = metalValue.multiply(makingChargePercent.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val subtotal = metalValue.add(mcAmount).setScale(2, RoundingMode.HALF_UP)
        val taxAmount = if (includeTax) {
            subtotal.multiply(taxPercent.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        } else MONEY_ZERO
        val total = subtotal.add(taxAmount).setScale(2, RoundingMode.HALF_UP)
        return JewelleryBreakdown(
            purchasableGrams = purchasableGrams,
            metalValue = metalValue,
            makingChargePercent = makingChargePercent,
            makingChargeAmount = mcAmount,
            subtotal = subtotal,
            gstAmount = taxAmount,
            totalPayable = total
        )
    }

    private fun buildJewelleryTierComparisons(
        budget: BigDecimal,
        ratePerGram: BigDecimal,
        userMakingChargePercent: BigDecimal,
        includeTax: Boolean,
        taxPercent: BigDecimal,
        userPurchasableGrams: BigDecimal
    ): Pair<List<JewelleryTierComparison>, BigDecimal> {
        val baseTiers = mutableListOf(
            BigDecimal("8") to JewelleryTierKind.LOW_PLAIN,
            BigDecimal("12") to JewelleryTierKind.STANDARD,
            BigDecimal("16") to JewelleryTierKind.DESIGNER,
            BigDecimal("20") to JewelleryTierKind.ANTIQUE_TEMPLE
        )
        val hasMatchingBaseTier = baseTiers.any {
            it.first.subtract(userMakingChargePercent).abs() < BigDecimal("0.01")
        }
        if (!hasMatchingBaseTier) {
            baseTiers += userMakingChargePercent to JewelleryTierKind.YOUR_RATE
        }
        val sortedTiers = baseTiers.sortedBy { it.first }

        val minMc = sortedTiers.first().first
        val bestTierEffective = computeEffectiveRatePerGram(ratePerGram, minMc, includeTax, taxPercent)
        val bestTierGrams = if (budget > BigDecimal.ZERO && bestTierEffective > BigDecimal.ZERO) {
            budget.divide(bestTierEffective, 4, RoundingMode.HALF_UP)
        } else GRAMS_ZERO

        val highestMc = sortedTiers.last().first
        val highestTierEffective = computeEffectiveRatePerGram(ratePerGram, highestMc, includeTax, taxPercent)
        val highestTierGrams = if (budget > BigDecimal.ZERO && highestTierEffective > BigDecimal.ZERO) {
            budget.divide(highestTierEffective, 4, RoundingMode.HALF_UP)
        } else GRAMS_ZERO

        val bestExtraGrams = if (userMakingChargePercent > minMc.add(BigDecimal("0.01"))) {
            bestTierGrams.subtract(userPurchasableGrams).max(GRAMS_ZERO)
        } else {
            bestTierGrams.subtract(highestTierGrams).max(GRAMS_ZERO)
        }

        val rows = sortedTiers.mapIndexed { index, (mcPercent, kind) ->
            val effectiveRate = computeEffectiveRatePerGram(ratePerGram, mcPercent, includeTax, taxPercent)
            val grams = if (budget > BigDecimal.ZERO && effectiveRate > BigDecimal.ZERO) {
                budget.divide(effectiveRate, 4, RoundingMode.HALF_UP)
            } else GRAMS_ZERO
            val breakdown = buildJewelleryBreakdown(
                budget = budget,
                ratePerGram = ratePerGram,
                makingChargePercent = mcPercent,
                includeTax = includeTax,
                taxPercent = taxPercent,
                purchasableGrams = grams
            )
            val isUser = mcPercent.subtract(userMakingChargePercent).abs() < BigDecimal("0.01")
            val isBest = index == 0
            val deltaVsUser = grams.subtract(userPurchasableGrams)
            JewelleryTierComparison(
                tierKind = kind,
                makingChargePercent = mcPercent,
                purchasableGrams = grams,
                metalValue = breakdown.metalValue,
                makingChargeAmount = breakdown.makingChargeAmount,
                gstAmount = breakdown.gstAmount,
                totalCost = breakdown.totalPayable,
                isUserTier = isUser,
                isBestValue = isBest,
                extraGramsDelta = if (isBest && !isUser) deltaVsUser else if (isBest) bestExtraGrams else deltaVsUser
            )
        }

        return rows to bestExtraGrams
    }
}
