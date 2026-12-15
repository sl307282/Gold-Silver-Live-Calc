package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

@Serializable
enum class ShagunPurity(
    val metal: MetalType,
    val purityCode: String
) {
    GOLD_24K(MetalType.GOLD, "24K"),
    GOLD_22K(MetalType.GOLD, "22K"),
    GOLD_18K(MetalType.GOLD, "18K"),
    SILVER_999(MetalType.SILVER, "999"),
    SILVER_925(MetalType.SILVER, "925")
}

enum class ShagunPresetCategory(
    val defaultPurity: ShagunPurity,
    val defaultWeightPerPiece: String,
    val defaultMakingInput: String,
    val defaultIsPercent: Boolean,
    val defaultQuantity: Int,
    val defaultIncludeHuid: Boolean
) {
    NECKLACE(ShagunPurity.GOLD_22K, "15", "14", true, 1, true),
    BANGLES(ShagunPurity.GOLD_22K, "20", "12", true, 2, true),
    RING_EARRING(ShagunPurity.GOLD_22K, "5", "10", true, 1, true),
    MANGALSUTRA(ShagunPurity.GOLD_22K, "12", "11", true, 1, true),
    GOLD_COIN(ShagunPurity.GOLD_24K, "5", "3", true, 1, false),
    SILVER_COIN(ShagunPurity.SILVER_999, "10", "3", true, 1, false),
    SILVER_ARTICLE(ShagunPurity.SILVER_925, "50", "20", true, 1, false),
    CUSTOM(ShagunPurity.GOLD_22K, "1", "10", true, 1, true)
}

@Serializable
@Immutable
data class ShagunItem(
    val id: String,
    val name: String,
    val quantity: Int = 1,
    val purity: ShagunPurity = ShagunPurity.GOLD_22K,
    val weightPerPieceInput: String = "10",
    val rateOverrideInput: String? = null,
    val makingChargeInput: String = "12",
    val isMakingPercent: Boolean = true,
    val stoneCostInput: String = "0",
    val includeHuid: Boolean = true
)

@Serializable
@Immutable
data class OldGoldExchangeConfig(
    val enabled: Boolean = false,
    val weightInput: String = "0",
    val purity: ShagunPurity = ShagunPurity.GOLD_22K,
    val deductionPercentInput: String = "3"
)

@Serializable
@Immutable
data class ShagunPlan(
    val id: String,
    val name: String,
    val targetBudgetInput: String = ShagunVaultEngine.DEFAULT_TARGET_BUDGET_INPUT,
    val oldGold: OldGoldExchangeConfig = OldGoldExchangeConfig(),
    val items: List<ShagunItem> = emptyList()
)

@Serializable
@Immutable
data class ShagunVaultStoreState(
    val activePlanId: String,
    val plans: List<ShagunPlan>
)

@Immutable
data class ShagunItemResult(
    val itemId: String,
    val name: String,
    val quantity: Int,
    val purity: ShagunPurity,
    val weightPerPiece: BigDecimal,
    val totalWeightGrams: BigDecimal,
    val ratePerGram: BigDecimal,
    val isUsingLiveRate: Boolean,
    val makingInput: BigDecimal,
    val isMakingPercent: Boolean,
    val metalValue: BigDecimal,
    val makingValue: BigDecimal,
    val stoneCost: BigDecimal,
    val huidValue: BigDecimal,
    val preTaxTotal: BigDecimal,
    val gstAmount: BigDecimal,
    val finalItemCost: BigDecimal
)

@Immutable
data class ShagunPlanSummary(
    val planId: String,
    val planName: String,
    val targetBudget: BigDecimal,
    val itemResults: List<ShagunItemResult>,
    val totalGoldWeightGrams: BigDecimal,
    val totalSilverWeightGrams: BigDecimal,
    val totalPureMetalValue: BigDecimal,
    val totalMakingAndHuid: BigDecimal,
    val totalStoneCost: BigDecimal,
    val totalGstAmount: BigDecimal,
    val grandEstimatedTotal: BigDecimal,
    val oldGoldRatePerGram: BigDecimal,
    val oldGoldExchangeValue: BigDecimal,
    val isOldGoldOffsetApplied: Boolean,
    val netEstimatedPayable: BigDecimal,
    val remainingBudget: BigDecimal,
    val overBudgetBy: BigDecimal,
    val isOverBudget: Boolean,
    val progressFraction: Float
)

/**
 * Pure BigDecimal multi-item wedding & festive jewellery budget engine for Shagun Vault.
 */
object ShagunVaultEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MONEY_ZERO = BigDecimal("0.00")
    private val GRAMS_ZERO = BigDecimal("0.00")

    val DEFAULT_HUID_PER_PIECE_FEE = BigDecimal("53.10")
    val DEFAULT_TAX_PERCENT = BigDecimal("3")
    const val DEFAULT_TARGET_BUDGET_INPUT = "500000"
    const val DEFAULT_OLD_GOLD_DEDUCTION_INPUT = "3"

    fun liveRateForPurity(
        purity: ShagunPurity,
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal
    ): BigDecimal {
        val spot = when (purity.metal) {
            MetalType.GOLD -> gold24kPerGram
            MetalType.SILVER -> silver999PerGram
        }
        return MetalCalculator.computePurityRate(purity.metal, purity.purityCode, spot)
    }

    fun evaluateItem(
        item: ShagunItem,
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT,
        huidPerPieceFee: BigDecimal = DEFAULT_HUID_PER_PIECE_FEE
    ): ShagunItemResult {
        val qty = item.quantity.coerceAtLeast(1)
        val qtyBd = BigDecimal.valueOf(qty.toLong())
        val weightPerPiece = parseNonNegative(item.weightPerPieceInput)
        val totalItemWeight = weightPerPiece.multiply(qtyBd)
        val rateOverride = item.rateOverrideInput
        val isUsingLiveRate = rateOverride == null
        val ratePerGram = if (rateOverride == null) {
            liveRateForPurity(item.purity, gold24kPerGram, silver999PerGram)
        } else {
            parseNonNegative(rateOverride).setScale(2, RoundingMode.HALF_UP)
        }
        val makingInput = parseNonNegative(item.makingChargeInput)
        val stoneCost = parseNonNegative(item.stoneCostInput).setScale(2, RoundingMode.HALF_UP)

        val metalValue = totalItemWeight.multiply(ratePerGram, MC).setScale(2, RoundingMode.HALF_UP)
        val makingValue = if (item.isMakingPercent) {
            metalValue.multiply(makingInput.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        } else {
            totalItemWeight.multiply(makingInput, MC).setScale(2, RoundingMode.HALF_UP)
        }
        val cleanHuidPerPiece = if (huidPerPieceFee < BigDecimal.ZERO) MONEY_ZERO else huidPerPieceFee
        val huidValue = if (item.includeHuid) cleanHuidPerPiece.multiply(qtyBd).setScale(2, RoundingMode.HALF_UP) else MONEY_ZERO
        val preTaxTotal = metalValue.add(makingValue).add(stoneCost).add(huidValue).setScale(2, RoundingMode.HALF_UP)
        val cleanTaxPct = if (taxPercent < BigDecimal.ZERO) BigDecimal.ZERO else taxPercent
        val gstAmount = preTaxTotal.multiply(cleanTaxPct.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val finalItemCost = preTaxTotal.add(gstAmount).setScale(2, RoundingMode.HALF_UP)

        return ShagunItemResult(
            itemId = item.id,
            name = item.name.trim(),
            quantity = qty,
            purity = item.purity,
            weightPerPiece = weightPerPiece,
            totalWeightGrams = totalItemWeight,
            ratePerGram = ratePerGram,
            isUsingLiveRate = isUsingLiveRate,
            makingInput = makingInput,
            isMakingPercent = item.isMakingPercent,
            metalValue = metalValue,
            makingValue = makingValue,
            stoneCost = stoneCost,
            huidValue = huidValue,
            preTaxTotal = preTaxTotal,
            gstAmount = gstAmount,
            finalItemCost = finalItemCost
        )
    }

    fun evaluateItem(
        item: ShagunItem,
        gold24kPerGram: Double,
        silver999PerGram: Double,
        taxPercent: Double = 3.0,
        huidPerPieceFee: Double = 53.10
    ): ShagunItemResult = evaluateItem(
        item = item,
        gold24kPerGram = BigDecimal.valueOf(gold24kPerGram),
        silver999PerGram = BigDecimal.valueOf(silver999PerGram),
        taxPercent = BigDecimal.valueOf(taxPercent),
        huidPerPieceFee = BigDecimal.valueOf(huidPerPieceFee)
    )

    fun evaluatePlan(
        plan: ShagunPlan,
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT,
        huidPerPieceFee: BigDecimal = DEFAULT_HUID_PER_PIECE_FEE
    ): ShagunPlanSummary {
        val itemResults = plan.items.map { item ->
            evaluateItem(
                item = item,
                gold24kPerGram = gold24kPerGram,
                silver999PerGram = silver999PerGram,
                taxPercent = taxPercent,
                huidPerPieceFee = huidPerPieceFee
            )
        }

        var goldGrams = GRAMS_ZERO
        var silverGrams = GRAMS_ZERO
        var pureMetalValue = MONEY_ZERO
        var makingAndHuid = MONEY_ZERO
        var stoneCost = MONEY_ZERO
        var gstAmount = MONEY_ZERO
        var grandTotal = MONEY_ZERO

        for (res in itemResults) {
            when (res.purity.metal) {
                MetalType.GOLD -> goldGrams = goldGrams.add(res.totalWeightGrams)
                MetalType.SILVER -> silverGrams = silverGrams.add(res.totalWeightGrams)
            }
            pureMetalValue = pureMetalValue.add(res.metalValue)
            makingAndHuid = makingAndHuid.add(res.makingValue).add(res.huidValue)
            stoneCost = stoneCost.add(res.stoneCost)
            gstAmount = gstAmount.add(res.gstAmount)
            grandTotal = grandTotal.add(res.finalItemCost)
        }

        val safeOldPurity = if (plan.oldGold.purity == ShagunPurity.GOLD_18K) {
            ShagunPurity.GOLD_18K
        } else {
            ShagunPurity.GOLD_22K
        }
        val oldRate = liveRateForPurity(safeOldPurity, gold24kPerGram, silver999PerGram)
        val oldWeight = parseNonNegative(plan.oldGold.weightInput)
        val deductionPercent = parseNonNegative(plan.oldGold.deductionPercentInput).min(HUNDRED)
        val retentionFactor = BigDecimal.ONE.subtract(deductionPercent.divide(HUNDRED, MC), MC).max(BigDecimal.ZERO)
        val oldGoldValue = if (plan.oldGold.enabled && oldWeight > BigDecimal.ZERO && oldRate > BigDecimal.ZERO) {
            oldWeight.multiply(oldRate, MC).multiply(retentionFactor, MC).setScale(2, RoundingMode.HALF_UP)
        } else {
            MONEY_ZERO
        }

        val isOffsetApplied = oldGoldValue > BigDecimal.ZERO
        val netEstimatedPayable = grandTotal.subtract(oldGoldValue).max(MONEY_ZERO).setScale(2, RoundingMode.HALF_UP)
        val targetBudget = parseNonNegative(plan.targetBudgetInput).setScale(2, RoundingMode.HALF_UP)
        val delta = targetBudget.subtract(netEstimatedPayable)
        val isOverBudget = delta < BigDecimal.ZERO
        val remainingBudget = if (delta > BigDecimal.ZERO) delta.setScale(2, RoundingMode.HALF_UP) else MONEY_ZERO
        val overBudgetBy = if (isOverBudget) delta.negate().setScale(2, RoundingMode.HALF_UP) else MONEY_ZERO
        val progressFraction = when {
            targetBudget > BigDecimal.ZERO -> netEstimatedPayable.divide(targetBudget, MC).toFloat().coerceIn(0f, 1f)
            netEstimatedPayable > BigDecimal.ZERO -> 1f
            else -> 0f
        }

        return ShagunPlanSummary(
            planId = plan.id,
            planName = plan.name,
            targetBudget = targetBudget,
            itemResults = itemResults,
            totalGoldWeightGrams = goldGrams,
            totalSilverWeightGrams = silverGrams,
            totalPureMetalValue = pureMetalValue.setScale(2, RoundingMode.HALF_UP),
            totalMakingAndHuid = makingAndHuid.setScale(2, RoundingMode.HALF_UP),
            totalStoneCost = stoneCost.setScale(2, RoundingMode.HALF_UP),
            totalGstAmount = gstAmount.setScale(2, RoundingMode.HALF_UP),
            grandEstimatedTotal = grandTotal.setScale(2, RoundingMode.HALF_UP),
            oldGoldRatePerGram = oldRate,
            oldGoldExchangeValue = oldGoldValue,
            isOldGoldOffsetApplied = isOffsetApplied,
            netEstimatedPayable = netEstimatedPayable,
            remainingBudget = remainingBudget,
            overBudgetBy = overBudgetBy,
            isOverBudget = isOverBudget,
            progressFraction = progressFraction
        )
    }

    fun evaluatePlan(
        plan: ShagunPlan,
        gold24kPerGram: Double,
        silver999PerGram: Double,
        taxPercent: Double = 3.0,
        huidPerPieceFee: Double = 53.10
    ): ShagunPlanSummary = evaluatePlan(
        plan = plan,
        gold24kPerGram = BigDecimal.valueOf(gold24kPerGram),
        silver999PerGram = BigDecimal.valueOf(silver999PerGram),
        taxPercent = BigDecimal.valueOf(taxPercent),
        huidPerPieceFee = BigDecimal.valueOf(huidPerPieceFee)
    )

    /**
     * Solves the exact updated per-piece weight for [item] so adding the remaining budget's worth of metal
     * (accounting for quantity, making charge mode % or per-gram, and tax %) lands at or just below [remainingBudget].
     */
    fun solveAutoFitWeightPerPiece(
        item: ShagunItem,
        remainingBudget: BigDecimal,
        gold24kPerGram: BigDecimal,
        silver999PerGram: BigDecimal,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT
    ): BigDecimal? {
        if (remainingBudget <= BigDecimal("0.01")) return null
        val qtyBd = BigDecimal.valueOf(item.quantity.coerceAtLeast(1).toLong())
        val currentWeight = parseNonNegative(item.weightPerPieceInput)
        val rateOverride = item.rateOverrideInput
        val ratePerGram = if (rateOverride == null) {
            liveRateForPurity(item.purity, gold24kPerGram, silver999PerGram)
        } else {
            parseNonNegative(rateOverride)
        }
        if (ratePerGram <= BigDecimal.ZERO) return null

        val makingInput = parseNonNegative(item.makingChargeInput)
        val cleanTaxPct = if (taxPercent < BigDecimal.ZERO) BigDecimal.ZERO else taxPercent
        val taxMultiplier = BigDecimal.ONE.add(cleanTaxPct.divide(HUNDRED, MC), MC)

        val costPerGramPerPieceInclTax = if (item.isMakingPercent) {
            qtyBd.multiply(ratePerGram, MC)
                .multiply(BigDecimal.ONE.add(makingInput.divide(HUNDRED, MC), MC), MC)
                .multiply(taxMultiplier, MC)
        } else {
            qtyBd.multiply(ratePerGram.add(makingInput, MC), MC).multiply(taxMultiplier, MC)
        }
        if (costPerGramPerPieceInclTax <= BigDecimal.ZERO) return null

        val deltaW = remainingBudget.divide(costPerGramPerPieceInclTax, MC)
        // Floor to 0.01 g so rounding never pushes net payable over target budget
        val updatedWeight = currentWeight.add(deltaW).setScale(2, RoundingMode.FLOOR)
        return updatedWeight.max(currentWeight)
    }

    fun createPresetItem(
        category: ShagunPresetCategory,
        id: String,
        displayName: String,
        includeHuidOverride: Boolean? = null
    ): ShagunItem = ShagunItem(
        id = id,
        name = displayName,
        quantity = category.defaultQuantity,
        purity = category.defaultPurity,
        weightPerPieceInput = category.defaultWeightPerPiece,
        makingChargeInput = category.defaultMakingInput,
        isMakingPercent = category.defaultIsPercent,
        includeHuid = includeHuidOverride ?: category.defaultIncludeHuid
    )

    fun seedDefaultState(
        presets: CurrencyPresets = CurrencyPresets.forCurrency("INR"),
        defaultIncludeHuid: Boolean = true
    ): ShagunVaultStoreState {
        val bridePlan = ShagunPlan(
            id = "plan_bride",
            name = "Bride Jewellery",
            targetBudgetInput = presets.shagunBrideBudget.toPlainString(),
            items = listOf(
                createPresetItem(ShagunPresetCategory.NECKLACE, "seed_bride_1", "Necklace / Haar", defaultIncludeHuid),
                createPresetItem(ShagunPresetCategory.BANGLES, "seed_bride_2", "Bangles / Kangan", defaultIncludeHuid),
                createPresetItem(ShagunPresetCategory.MANGALSUTRA, "seed_bride_3", "Mangalsutra / Chain", defaultIncludeHuid)
            )
        )
        val groomPlan = ShagunPlan(
            id = "plan_groom",
            name = "Groom & Family Gifts",
            targetBudgetInput = presets.shagunGroomBudget.toPlainString(),
            items = listOf(
                createPresetItem(ShagunPresetCategory.MANGALSUTRA, "seed_groom_1", "Gold Chain", defaultIncludeHuid),
                createPresetItem(ShagunPresetCategory.RING_EARRING, "seed_groom_2", "Ring / Earring", defaultIncludeHuid).copy(quantity = 2),
                createPresetItem(ShagunPresetCategory.GOLD_COIN, "seed_groom_3", "Gold Coin / Bar", false)
            )
        )
        val dhanterasPlan = ShagunPlan(
            id = "plan_dhanteras",
            name = "Dhanteras 2026",
            targetBudgetInput = presets.shagunFestiveBudget.toPlainString(),
            items = listOf(
                createPresetItem(ShagunPresetCategory.GOLD_COIN, "seed_dhan_1", "Gold Coin / Bar", false).copy(quantity = 2),
                createPresetItem(ShagunPresetCategory.SILVER_ARTICLE, "seed_dhan_2", "Silver Payal / Utensil", false).copy(quantity = 2)
            )
        )
        return ShagunVaultStoreState(
            activePlanId = bridePlan.id,
            plans = listOf(bridePlan, groomPlan, dhanterasPlan)
        )
    }

    private fun parseNonNegative(raw: String): BigDecimal {
        val parsed = MetalCalculator.parseDecimalInput(raw) ?: return BigDecimal.ZERO
        return if (parsed < BigDecimal.ZERO) BigDecimal.ZERO else parsed
    }
}
