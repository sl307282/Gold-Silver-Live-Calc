package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class BillFairnessVerdict {
    CHECK_WEIGHT_PURITY,
    GREAT_DEAL,
    STANDARD_MARKET,
    HIGH_DESIGNER,
    OVERCHARGED
}

@Immutable
data class BillPurityOption(
    val metal: MetalType,
    val purityCode: String
)

@Immutable
data class BillAuditResult(
    val metal: MetalType,
    val purityCode: String,
    val weightGrams: BigDecimal,
    val boardRatePerGram: BigDecimal,
    val quotedFinalBill: BigDecimal,
    val gstIncluded: Boolean,
    val taxPercent: BigDecimal,
    val stoneValue: BigDecimal,
    val huidFee: BigDecimal,
    val vPretax: BigDecimal,
    val vMetal: BigDecimal,
    val mcAmount: BigDecimal,
    val mcPerGram: BigDecimal,
    val mcPercent: BigDecimal,
    val estimatedGst: BigDecimal,
    val verdict: BillFairnessVerdict
)

@Immutable
data class CounterOfferResult(
    val targetMcPercent: BigDecimal,
    val fairBill: BigDecimal,
    val potentialSavings: BigDecimal
)

/**
 * Pure BigDecimal reverse-engineering bill verification and counter-offer engine.
 */
object BillVerifyEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")
    private val MONEY_ZERO = BigDecimal("0.00")
    private val MAX_COUNTER_MC = BigDecimal("25")
    private val TWO = BigDecimal("2")

    val DEFAULT_TAX_PERCENT = BigDecimal("3")
    const val DEFAULT_WEIGHT_INPUT = "10"
    const val DEFAULT_GOLD_HUID_INPUT = "53.10"
    const val DEFAULT_SILVER_HUID_INPUT = "0"
    const val DEFAULT_STONE_INPUT = "0"
    const val DEFAULT_TARGET_MC_PERCENT = 8.0

    val GOLD_OPTIONS: List<BillPurityOption> = listOf(
        BillPurityOption(MetalType.GOLD, "24K"),
        BillPurityOption(MetalType.GOLD, "22K"),
        BillPurityOption(MetalType.GOLD, "18K"),
        BillPurityOption(MetalType.GOLD, "14K")
    )

    val SILVER_OPTIONS: List<BillPurityOption> = listOf(
        BillPurityOption(MetalType.SILVER, "999"),
        BillPurityOption(MetalType.SILVER, "925")
    )

    val PURITY_OPTIONS: List<BillPurityOption> = GOLD_OPTIONS + SILVER_OPTIONS

    val DEFAULT_OPTION: BillPurityOption = BillPurityOption(MetalType.GOLD, "22K")

    val COUNTER_OFFER_PRESETS: List<BigDecimal> = listOf(
        BigDecimal("6"),
        BigDecimal("8"),
        BigDecimal("10"),
        BigDecimal("12")
    )

    fun defaultHuidInput(metal: MetalType, currency: String = "INR"): String {
        val taxConfig = TaxConfig.forCurrency(currency)
        if (!taxConfig.defaultHuidEnabled) return "0"
        return when (metal) {
            MetalType.GOLD -> DEFAULT_GOLD_HUID_INPUT
            MetalType.SILVER -> DEFAULT_SILVER_HUID_INPUT
        }
    }

    /**
     * Reverse-engineers the implied making charge amount, per-gram rate, percentage, and fairness verdict
     * using exact BigDecimal arithmetic and [RoundingMode.HALF_UP] money rounding.
     */
    fun verifyBill(
        metal: MetalType,
        purityCode: String,
        weightGrams: BigDecimal,
        boardRatePerGram: BigDecimal,
        quotedFinalBill: BigDecimal,
        gstIncluded: Boolean,
        stoneValue: BigDecimal = BigDecimal.ZERO,
        huidFee: BigDecimal = BigDecimal.ZERO,
        taxPercent: BigDecimal = DEFAULT_TAX_PERCENT
    ): BillAuditResult? {
        if (weightGrams <= BigDecimal.ZERO) return null
        if (boardRatePerGram <= BigDecimal.ZERO) return null
        if (quotedFinalBill <= BigDecimal.ZERO) return null

        val safeStone = if (stoneValue < BigDecimal.ZERO) MONEY_ZERO else stoneValue.setScale(2, RoundingMode.HALF_UP)
        val safeHuid = if (huidFee < BigDecimal.ZERO) MONEY_ZERO else huidFee.setScale(2, RoundingMode.HALF_UP)
        val cleanTaxPct = if (taxPercent < BigDecimal.ZERO) BigDecimal.ZERO else taxPercent
        val taxDivisor = BigDecimal.ONE.add(cleanTaxPct.divide(HUNDRED, MC), MC)

        val preTaxDivided = if (gstIncluded && taxDivisor > BigDecimal.ZERO) {
            quotedFinalBill.divide(taxDivisor, MC)
        } else {
            quotedFinalBill
        }
        val vPretaxExact = preTaxDivided.subtract(safeStone, MC).subtract(safeHuid, MC)
        val vMetalExact = weightGrams.multiply(boardRatePerGram, MC)
        if (vMetalExact <= BigDecimal.ZERO) return null

        val mcAmountExact = vPretaxExact.subtract(vMetalExact, MC)
        val mcPerGramExact = mcAmountExact.divide(weightGrams, MC)
        val mcPercentExact = mcAmountExact.multiply(HUNDRED, MC).divide(vMetalExact, MC)

        val vPretax = vPretaxExact.setScale(2, RoundingMode.HALF_UP)
        val vMetal = vMetalExact.setScale(2, RoundingMode.HALF_UP)
        val mcAmount = mcAmountExact.setScale(2, RoundingMode.HALF_UP)
        val mcPerGram = mcPerGramExact.setScale(2, RoundingMode.HALF_UP)
        val mcPercent = mcPercentExact.setScale(2, RoundingMode.HALF_UP)
        val estimatedGst = if (gstIncluded) {
            quotedFinalBill.subtract(preTaxDivided, MC).setScale(2, RoundingMode.HALF_UP)
        } else {
            MONEY_ZERO
        }

        return BillAuditResult(
            metal = metal,
            purityCode = purityCode,
            weightGrams = weightGrams,
            boardRatePerGram = boardRatePerGram.setScale(2, RoundingMode.HALF_UP),
            quotedFinalBill = quotedFinalBill.setScale(2, RoundingMode.HALF_UP),
            gstIncluded = gstIncluded,
            taxPercent = cleanTaxPct,
            stoneValue = safeStone,
            huidFee = safeHuid,
            vPretax = vPretax,
            vMetal = vMetal,
            mcAmount = mcAmount,
            mcPerGram = mcPerGram,
            mcPercent = mcPercent,
            estimatedGst = estimatedGst,
            verdict = classifyVerdict(metal = metal, mcPercent = mcPercent)
        )
    }

    fun verifyBill(
        metal: MetalType,
        purityCode: String,
        weightGrams: Double,
        boardRatePerGram: Double,
        quotedFinalBill: Double,
        gstIncluded: Boolean,
        stoneValue: Double,
        huidFee: Double,
        taxPercent: Double = 3.0
    ): BillAuditResult? {
        if (!weightGrams.isFinite() || !boardRatePerGram.isFinite() || !quotedFinalBill.isFinite()) return null
        val safeStone = if (stoneValue.isFinite()) BigDecimal.valueOf(stoneValue) else BigDecimal.ZERO
        val safeHuid = if (huidFee.isFinite()) BigDecimal.valueOf(huidFee) else BigDecimal.ZERO
        val safeTax = if (taxPercent.isFinite()) BigDecimal.valueOf(taxPercent) else DEFAULT_TAX_PERCENT
        return verifyBill(
            metal = metal,
            purityCode = purityCode,
            weightGrams = BigDecimal.valueOf(weightGrams),
            boardRatePerGram = BigDecimal.valueOf(boardRatePerGram),
            quotedFinalBill = BigDecimal.valueOf(quotedFinalBill),
            gstIncluded = gstIncluded,
            stoneValue = safeStone,
            huidFee = safeHuid,
            taxPercent = safeTax
        )
    }

    fun classifyVerdict(metal: MetalType, mcPercent: BigDecimal): BillFairnessVerdict {
        if (mcPercent < BigDecimal.ZERO) return BillFairnessVerdict.CHECK_WEIGHT_PURITY
        val pct = mcPercent.toDouble()
        return when (metal) {
            MetalType.GOLD -> when {
                pct <= 8.0 -> BillFairnessVerdict.GREAT_DEAL
                pct <= 14.0 -> BillFairnessVerdict.STANDARD_MARKET
                pct <= 20.0 -> BillFairnessVerdict.HIGH_DESIGNER
                else -> BillFairnessVerdict.OVERCHARGED
            }
            MetalType.SILVER -> when {
                pct <= 15.0 -> BillFairnessVerdict.GREAT_DEAL
                pct <= 25.0 -> BillFairnessVerdict.STANDARD_MARKET
                pct <= 35.0 -> BillFairnessVerdict.HIGH_DESIGNER
                else -> BillFairnessVerdict.OVERCHARGED
            }
        }
    }

    fun classifyVerdict(metal: MetalType, mcPercent: Double): BillFairnessVerdict {
        if (!mcPercent.isFinite()) return BillFairnessVerdict.CHECK_WEIGHT_PURITY
        return classifyVerdict(metal, BigDecimal.valueOf(mcPercent))
    }

    fun computeCounterOffer(
        audit: BillAuditResult,
        targetMcPercent: BigDecimal
    ): CounterOfferResult {
        val clamped = targetMcPercent.max(BigDecimal.ZERO).min(MAX_COUNTER_MC)
        // Snap to nearest 0.5% step
        val snappedTarget = clamped.multiply(TWO).setScale(0, RoundingMode.HALF_UP).divide(TWO, 1, RoundingMode.HALF_UP)
        val taxMultiplier = if (audit.gstIncluded) {
            BigDecimal.ONE.add(audit.taxPercent.divide(HUNDRED, MC), MC)
        } else {
            BigDecimal.ONE
        }
        val metalWithMc = audit.vMetal.multiply(BigDecimal.ONE.add(snappedTarget.divide(HUNDRED, MC), MC), MC)
        val fairPreTax = metalWithMc.add(audit.stoneValue, MC).add(audit.huidFee, MC)
        val fairBill = fairPreTax.multiply(taxMultiplier, MC).setScale(2, RoundingMode.HALF_UP)
        val potentialSavings = audit.quotedFinalBill.subtract(fairBill).setScale(2, RoundingMode.HALF_UP)
        return CounterOfferResult(
            targetMcPercent = snappedTarget,
            fairBill = fairBill,
            potentialSavings = potentialSavings
        )
    }

    fun computeCounterOffer(
        audit: BillAuditResult,
        targetMcPercent: Double
    ): CounterOfferResult {
        val safe = if (targetMcPercent.isFinite()) BigDecimal.valueOf(targetMcPercent) else BigDecimal("8")
        return computeCounterOffer(audit, safe)
    }
}
