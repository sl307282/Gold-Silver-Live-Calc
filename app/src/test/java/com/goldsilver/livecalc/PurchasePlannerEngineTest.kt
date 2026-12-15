package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.IndianCurrencyFormatter
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.PlannerPurchaseType
import com.goldsilver.livecalc.util.PurchasePlannerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PurchasePlannerEngineTest {

    @Test
    fun computePlan_coinGoldReverseBudgetMatchesGstAndWithoutGst() {
        val ratePerGram = 100_000.0 / (7.92 * 1.03)
        val plan = PurchasePlannerEngine.computePlan(
            metal = MetalType.GOLD,
            purchaseType = PlannerPurchaseType.COIN,
            purityCode = "24K",
            budget = 100_000.0,
            ratePerGram = ratePerGram,
            makingChargePercent = 0.0,
            includeGst = true
        )

        assertEquals(7.92, plan.maxPurchasableGrams.toDouble(), 0.001)
        assertEquals(7.92, plan.gramsWithGst.toDouble(), 0.001)
        assertEquals(7.92 * 1.03, plan.gramsWithoutGst.toDouble(), 0.01)

        val coinPlan = plan.coinPlan
        assertNotNull(coinPlan)
        coinPlan!!
        assertEquals(0, coinPlan.totalCoinGrams.compareTo(BigDecimal("7.5")))
        assertTrue(coinPlan.totalCoinCost <= BigDecimal("100000.01"))
        assertEquals(100_000.0 - coinPlan.totalCoinCost.toDouble(), coinPlan.remainingCash.toDouble(), 0.01)
        assertNotNull(coinPlan.alternativeUniformSplit)
        assertEquals(7, coinPlan.alternativeUniformSplit!!.count)
        assertEquals(0, coinPlan.alternativeUniformSplit!!.denomination.grams.compareTo(BigDecimal("1")))
        assertEquals(listOf(8.0, 10.0), coinPlan.upgradeSuggestions.map { it.denomination.grams.toDouble() })
        assertTrue(coinPlan.upgradeSuggestions[0].extraNeeded > BigDecimal.ZERO)
    }

    @Test
    fun computePlan_coinGreedyHandlesExactBoundaryCleanly() {
        val ratePerGram = BigDecimal("10000")
        val budget = BigDecimal("103000.00")
        val plan = PurchasePlannerEngine.computePlan(
            metal = MetalType.GOLD,
            purchaseType = PlannerPurchaseType.COIN,
            purityCode = "24K",
            budget = budget,
            ratePerGram = ratePerGram,
            makingChargePercent = BigDecimal.ZERO,
            includeGst = true
        )

        val coinPlan = plan.coinPlan!!
        assertEquals(0, coinPlan.totalCoinGrams.compareTo(BigDecimal("10")))
        assertEquals(1, coinPlan.combinationItems.size)
        assertEquals(0, coinPlan.combinationItems.first().denomination.grams.compareTo(BigDecimal("10")))
        assertEquals(BigDecimal("0.00"), coinPlan.remainingCash)
        assertEquals(listOf(20.0, 50.0), coinPlan.upgradeSuggestions.map { it.denomination.grams.toDouble() })
    }

    @Test
    fun computePlan_coinSilverUsesSilverDenominations() {
        val plan = PurchasePlannerEngine.computePlan(
            metal = MetalType.SILVER,
            purchaseType = PlannerPurchaseType.COIN,
            purityCode = "999",
            budget = BigDecimal("25000"),
            ratePerGram = BigDecimal("165"),
            makingChargePercent = BigDecimal.ZERO,
            includeGst = true
        )
        val coinPlan = plan.coinPlan!!
        assertEquals(0, coinPlan.totalCoinGrams.compareTo(BigDecimal("145")))
        assertEquals(listOf(250.0, 500.0), coinPlan.upgradeSuggestions.map { it.denomination.grams.toDouble() })
    }

    @Test
    fun computePlan_jewelleryComparesMakingChargeTiersAndHighlightsBestValue() {
        val plan = PurchasePlannerEngine.computePlan(
            metal = MetalType.GOLD,
            purchaseType = PlannerPurchaseType.JEWELLERY,
            purityCode = "22K",
            budget = BigDecimal("100000"),
            ratePerGram = BigDecimal("11000"),
            makingChargePercent = BigDecimal("12"),
            includeGst = true
        )

        val breakdown = plan.jewelleryBreakdown!!
        assertEquals(100_000.0, breakdown.totalPayable.toDouble(), 5.0)
        assertEquals(
            breakdown.metalValue.add(breakdown.makingChargeAmount).add(breakdown.gstAmount),
            breakdown.totalPayable
        )

        val tiers = plan.jewelleryComparisons
        assertEquals(listOf(8.0, 12.0, 16.0, 20.0), tiers.map { it.makingChargePercent.toDouble() })
        assertTrue(tiers[0].isBestValue)
        assertTrue(tiers[1].isUserTier)
        assertTrue(tiers[0].purchasableGrams > tiers[1].purchasableGrams)
        assertTrue(plan.bestValueExtraGrams > BigDecimal.ZERO)
    }

    @Test
    fun formatIndianDigitsWithMapping_formatsAndMapsOffsetsMonotonically() {
        val shortMap = IndianCurrencyFormatter.formatIndianDigitsWithMapping("500")
        assertEquals("500", shortMap.formattedText)

        val map10k = IndianCurrencyFormatter.formatIndianDigitsWithMapping("10000")
        assertEquals("10,000", map10k.formattedText)
        assertEquals(0, map10k.originalToTransformed[0])
        assertEquals(6, map10k.originalToTransformed[5])
        assertEquals(5, map10k.transformedToOriginal[6])

        val map1Lakh = IndianCurrencyFormatter.formatIndianDigitsWithMapping("100000")
        assertEquals("1,00,000", map1Lakh.formattedText)
        assertEquals(listOf(0, 2, 3, 5, 6, 7, 8), map1Lakh.originalToTransformed.toList())
        for (i in 1 until map1Lakh.transformedToOriginal.size) {
            assertTrue(map1Lakh.transformedToOriginal[i] >= map1Lakh.transformedToOriginal[i - 1])
        }
        assertEquals(0, map1Lakh.transformedToOriginal.first())
        assertEquals(6, map1Lakh.transformedToOriginal.last())
    }

    @Test
    fun purityOptions_includesGold14kAndSilver999And925() {
        assertEquals(
            listOf("24K", "22K", "18K", "14K"),
            PurchasePlannerEngine.jewelleryPurityOptions(MetalType.GOLD)
        )
        assertEquals(
            listOf("999", "925"),
            PurchasePlannerEngine.jewelleryPurityOptions(MetalType.SILVER)
        )
    }
}
