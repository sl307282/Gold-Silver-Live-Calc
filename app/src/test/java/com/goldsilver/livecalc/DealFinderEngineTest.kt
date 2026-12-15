package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.DealFinderEngine
import com.goldsilver.livecalc.util.MakingChargeType
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShopQuoteInput
import com.goldsilver.livecalc.util.WastageChargeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DealFinderEngineTest {

    @Test
    fun presetsAndDefaults_matchGoldAndSilverSpecs() {
        assertEquals(listOf("24K", "22K", "18K", "14K"), DealFinderEngine.presetsFor(MetalType.GOLD).map { it.code })
        assertEquals(listOf(999, 916, 750, 585), DealFinderEngine.presetsFor(MetalType.GOLD).map { it.fineness })
        assertEquals("22K", DealFinderEngine.defaultPreset(MetalType.GOLD).code)

        assertEquals(listOf("999", "925", "900", "835"), DealFinderEngine.presetsFor(MetalType.SILVER).map { it.code })
        assertEquals(listOf(999, 925, 900, 835), DealFinderEngine.presetsFor(MetalType.SILVER).map { it.fineness })
        assertEquals("999", DealFinderEngine.defaultPreset(MetalType.SILVER).code)
    }

    @Test
    fun evaluateShop_percentPerGramFixedMaking_wastageDiscountGst_computesExactPurityAdjustedMetrics() {
        // Percent making + % wastage + other + discount + 3% GST on 22K (916) 10g
        val pctShop = DealFinderEngine.evaluateShop(
            input = ShopQuoteInput(
                id = 1,
                customName = "Malabar",
                purityCode = "22K",
                finenessInput = "916",
                weightInput = "10",
                rateOverrideInput = "11000",
                makingChargeInput = "12",
                makingChargeType = MakingChargeType.PERCENT,
                wastageInput = "1",
                wastageType = WastageChargeType.PERCENT,
                otherChargesInput = "500",
                discountInput = "300",
                gstPercentInput = "3"
            ),
            displayIndex = 1,
            metal = MetalType.GOLD,
            base999RatePerGram = 12000.0
        )

        // metal = 110,000; making = 13,200; wastage = 1,100; taxable = 110000+13200+1100+500-300 = 124500; gst = 3735; final = 128235
        assertEquals(110000.0, pctShop.metalValue, 0.01)
        assertEquals(13200.0, pctShop.makingAmount, 0.01)
        assertEquals(1100.0, pctShop.wastageAmount, 0.01)
        assertEquals(1300.0, pctShop.additionalChargesNet, 0.01)
        assertEquals(124500.0, pctShop.taxableSubtotal, 0.01)
        assertEquals(3735.0, pctShop.gstAmount, 0.01)
        assertEquals(128235.0, pctShop.finalBill, 0.01)
        val expectedPure = 10.0 * (916.0 / 999.0)
        assertEquals(expectedPure, pctShop.pureEquivalentWeight, 1e-6)
        assertEquals(128235.0 / expectedPure, pctShop.effectivePurePricePerGram, 0.01)
        assertTrue(pctShop.isValidQuote)

        // Per-gram making + gram wastage
        val gramShop = DealFinderEngine.evaluateShop(
            input = ShopQuoteInput(
                id = 2,
                purityCode = "22K",
                finenessInput = "916",
                weightInput = "10",
                rateOverrideInput = "11000",
                makingChargeInput = "450",
                makingChargeType = MakingChargeType.PER_GRAM,
                wastageInput = "0.2",
                wastageType = WastageChargeType.GRAMS,
                gstPercentInput = "3"
            ),
            displayIndex = 2,
            metal = MetalType.GOLD,
            base999RatePerGram = 12000.0
        )
        assertEquals(4500.0, gramShop.makingAmount, 0.01)
        assertEquals(2200.0, gramShop.wastageAmount, 0.01)
        assertEquals((110000.0 + 4500.0 + 2200.0) * 1.03, gramShop.finalBill, 0.01)

        // Fixed making + fixed wastage
        val fixedShop = DealFinderEngine.evaluateShop(
            input = ShopQuoteInput(
                id = 3,
                purityCode = "22K",
                finenessInput = "916",
                weightInput = "10",
                rateOverrideInput = "11000",
                makingChargeInput = "5000",
                makingChargeType = MakingChargeType.FIXED,
                wastageInput = "500",
                wastageType = WastageChargeType.FIXED,
                gstPercentInput = "3"
            ),
            displayIndex = 3,
            metal = MetalType.GOLD,
            base999RatePerGram = 12000.0
        )
        assertEquals(5000.0, fixedShop.makingAmount, 0.01)
        assertEquals(500.0, fixedShop.wastageAmount, 0.01)
        assertEquals((110000.0 + 5000.0 + 500.0) * 1.03, fixedShop.finalBill, 0.01)
    }

    @Test
    fun compareShops_24kVs22k_crownsLowestEffectivePurePriceEvenWhenRawBillIsHigher() {
        // Shop A sells 22K (916) at lower raw bill (₹1,30,000), Shop B sells 24K (999) at ₹1,35,000
        // Pure equiv: Shop A = 9.169g -> ~₹14,178/g pure; Shop B = 10.0g -> ₹13,500/g pure -> Shop B wins Overall Best Deal!
        val shop22k = ShopQuoteInput(
            id = 1,
            customName = "22K Jeweller",
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11500",
            makingChargeInput = "10",
            isManualBillOverride = true,
            manualFinalBillInput = "130000"
        )
        val shop24k = ShopQuoteInput(
            id = 2,
            customName = "24K Mint",
            purityCode = "24K",
            finenessInput = "999",
            weightInput = "10",
            rateOverrideInput = "13000",
            makingChargeInput = "2",
            isManualBillOverride = true,
            manualFinalBillInput = "135000"
        )

        val comparison = DealFinderEngine.compareShops(
            shops = listOf(shop22k, shop24k),
            metal = MetalType.GOLD,
            base999RatePerGram = 12500.0
        )

        assertTrue(comparison.isComparisonReady)
        assertEquals(1, comparison.lowestBillShopId)
        assertEquals(2, comparison.bestDealShopId)
        assertEquals("22K Jeweller", comparison.lowestBillShop?.effectiveName)
        assertEquals("24K Mint", comparison.overallBestDealShop?.effectiveName)
        assertEquals("24K Mint", comparison.maxPureMetalShop?.effectiveName)
    }

    @Test
    fun compareShops_22kVs18k_and_differentWeights_ranksByPureEquivalentValue() {
        // Shop 1: 18K (750), 10g @ ₹9,200/g, 10% making, 3% GST -> bill 104,236, pure 7.5075g -> ₹13,884.25/g pure
        // Shop 2: 22K (916), 9.4g @ ₹11,000/g, 10% making, 3% GST -> bill 117,152.20, pure 8.6190g -> ₹13,592.28/g pure
        val shop18k = ShopQuoteInput(
            id = 1,
            customName = "18K Boutique",
            purityCode = "18K",
            finenessInput = "750",
            weightInput = "10",
            rateOverrideInput = "9200",
            makingChargeInput = "10",
            gstPercentInput = "3"
        )
        val shop22k = ShopQuoteInput(
            id = 2,
            customName = "22K Hallmark",
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "9.4",
            rateOverrideInput = "11000",
            makingChargeInput = "10",
            gstPercentInput = "3"
        )

        val comparison = DealFinderEngine.compareShops(
            shops = listOf(shop18k, shop22k),
            metal = MetalType.GOLD,
            base999RatePerGram = 12000.0
        )

        assertTrue(comparison.isComparisonReady)
        assertEquals(1, comparison.lowestBillShopId)
        assertEquals(2, comparison.bestDealShopId)

        val budgetResult = DealFinderEngine.compareAtSameBudget(comparison, targetBudget = 120000.0)
        assertNotNull(budgetResult.bestBudgetShop)
        assertEquals(2, budgetResult.bestBudgetShop?.quote?.shopId)
        assertTrue(budgetResult.extraPureGramsOverRunnerUp > 0.15)
        assertTrue(budgetResult.effectivePriceDiffPercent > 1.5)
    }

    @Test
    fun compareShops_silver999Vs925_computesAll7MetricsAndBudget() {
        val silver999 = ShopQuoteInput(
            id = 1,
            customName = "Fine Silver Bar",
            purityCode = "999",
            finenessInput = "999",
            weightInput = "100",
            rateOverrideInput = "160",
            makingChargeInput = "2",
            makingChargeType = MakingChargeType.PERCENT,
            gstPercentInput = "3"
        )
        val silver925 = ShopQuoteInput(
            id = 2,
            customName = "Sterling Payal",
            purityCode = "925",
            finenessInput = "925",
            weightInput = "100",
            rateOverrideInput = "148",
            makingChargeInput = "20",
            makingChargeType = MakingChargeType.PERCENT,
            discountInput = "200",
            gstPercentInput = "3"
        )

        val comparison = DealFinderEngine.compareShops(
            shops = listOf(silver999, silver925),
            metal = MetalType.SILVER,
            base999RatePerGram = 160.0
        )

        assertTrue(comparison.isComparisonReady)
        assertEquals(1, comparison.bestDealShopId)
        assertEquals(1, comparison.lowestMakingShop?.shopId)
        assertEquals(2, comparison.lowestAdditionalChargesShop?.shopId) // -200 discount beats 0
        assertEquals(1, comparison.maxPureMetalShop?.shopId)
    }

    @Test
    fun validationGuard_requiresAtLeastTwoShopsWithValidWeightFinenessAndFinalBill() {
        val valid = ShopQuoteInput(
            id = 1,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11500",
            makingChargeInput = "0"
        )
        val invalidFineness = ShopQuoteInput(
            id = 2,
            isCustomFineness = true,
            finenessInput = "1000", // > 999 invalid
            weightInput = "10",
            rateOverrideInput = "11500"
        )
        val zeroWeight = ShopQuoteInput(
            id = 3,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "0",
            rateOverrideInput = "11500"
        )

        val comparison = DealFinderEngine.compareShops(
            shops = listOf(valid, invalidFineness, zeroWeight),
            metal = MetalType.GOLD,
            base999RatePerGram = 12500.0
        )

        assertFalse(comparison.isComparisonReady)
        assertEquals(1, comparison.validQuotes.size)
        assertEquals(null, comparison.bestDealShopId)
        assertFalse(comparison.quotes[1].isValidQuote)
        assertFalse(comparison.quotes[2].isValidQuote)
    }

    @Test
    fun makingChargeValidation_emptyIsInvalid_whileExplicitZeroIsValid() {
        val shopEmptyMaking = ShopQuoteInput(
            id = 1,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11500",
            makingChargeInput = ""
        )
        val shopExplicitZero = ShopQuoteInput(
            id = 2,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11500",
            makingChargeInput = "0"
        )
        val shopExplicitZeroDecimal = ShopQuoteInput(
            id = 3,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11500",
            makingChargeInput = "0.0"
        )

        val incompleteComparison = DealFinderEngine.compareShops(
            shops = listOf(shopEmptyMaking, shopExplicitZero),
            metal = MetalType.GOLD,
            base999RatePerGram = 12500.0
        )
        assertFalse(incompleteComparison.quotes[0].isMakingChargeEntered)
        assertFalse(incompleteComparison.quotes[0].isValidQuote)
        assertTrue(incompleteComparison.quotes[1].isMakingChargeEntered)
        assertTrue(incompleteComparison.quotes[1].isValidQuote)
        assertFalse(incompleteComparison.isComparisonReady)
        assertEquals(null, incompleteComparison.bestDealShopId)

        val bothZeroComparison = DealFinderEngine.compareShops(
            shops = listOf(shopExplicitZero, shopExplicitZeroDecimal),
            metal = MetalType.GOLD,
            base999RatePerGram = 12500.0
        )
        assertTrue(bothZeroComparison.isComparisonReady)
        assertTrue(bothZeroComparison.isOverallBestDealTie)
        assertTrue(bothZeroComparison.areAllValidShopsIdentical)
        assertEquals(setOf(2, 3), bothZeroComparison.bestDealShopIds)
        assertEquals(null, bothZeroComparison.bestDealShopId)
    }

    @Test
    fun tieDetection_singleShopGuard_neverMarksTieOrWinner() {
        val singleShop = ShopQuoteInput(
            id = 1,
            purityCode = "22K",
            finenessInput = "916",
            weightInput = "10",
            rateOverrideInput = "11000",
            makingChargeInput = "10"
        )
        val comparison = DealFinderEngine.compareShops(
            shops = listOf(singleShop),
            metal = MetalType.GOLD,
            base999RatePerGram = 12000.0
        )
        assertFalse(comparison.isComparisonReady)
        assertFalse(comparison.isOverallBestDealTie)
        assertFalse(comparison.isLowestBillTie)
        assertFalse(comparison.areAllValidShopsIdentical)
        assertTrue(comparison.overallBestDealShops.isEmpty())
        assertTrue(comparison.lowestBillShops.isEmpty())
        assertTrue(comparison.bestDealShopIds.isEmpty())
    }

    @Test
    fun tieDetection_twoAndThreeIdenticalShops_jointWinnersAllCategories() {
        val shop1 = ShopQuoteInput(id = 1, weightInput = "10", rateOverrideInput = "11615.23", makingChargeInput = "12")
        val shop2 = ShopQuoteInput(id = 2, weightInput = "10", rateOverrideInput = "11615.23", makingChargeInput = "12")
        val twoIdentical = DealFinderEngine.compareShops(listOf(shop1, shop2), MetalType.GOLD, 12667.62)

        assertTrue(twoIdentical.isComparisonReady)
        assertTrue(twoIdentical.isOverallBestDealTie)
        assertTrue(twoIdentical.isLowestBillTie)
        assertTrue(twoIdentical.areAllValidShopsIdentical)
        assertEquals(listOf(1, 2), twoIdentical.overallBestDealShops.map { it.shopId })
        assertEquals(listOf(1, 2), twoIdentical.lowestBillShops.map { it.shopId })
        assertEquals(listOf(1, 2), twoIdentical.lowestMakingShops.map { it.shopId })
        assertEquals(listOf(1, 2), twoIdentical.lowestAdditionalChargesShops.map { it.shopId })
        assertEquals(listOf(1, 2), twoIdentical.maxPureMetalShops.map { it.shopId })
        assertEquals(null, twoIdentical.secondBestDealShop)

        val budgetTwo = DealFinderEngine.compareAtSameBudget(twoIdentical, 130000.0)
        assertTrue(budgetTwo.isBestBudgetTie)
        assertEquals(setOf(1, 2), budgetTwo.bestBudgetShopIds)
        assertEquals(null, budgetTwo.runnerUpShop)

        val shop3 = ShopQuoteInput(id = 3, weightInput = "10", rateOverrideInput = "11615.23", makingChargeInput = "12")
        val threeIdentical = DealFinderEngine.compareShops(listOf(shop1, shop2, shop3), MetalType.GOLD, 12667.62)

        assertTrue(threeIdentical.isOverallBestDealTie)
        assertTrue(threeIdentical.isLowestBillTie)
        assertTrue(threeIdentical.areAllValidShopsIdentical)
        assertEquals(listOf(1, 2, 3), threeIdentical.overallBestDealShops.map { it.shopId })
    }

    @Test
    fun tieDetection_sameLowestBillDifferentPurity_lowestBillTiedButSingleOverallWinner() {
        // Same bill (₹1,30,000) for 22K vs 24K -> Lowest Bill TIE, but 24K wins Overall Best Deal alone!
        val shop1 = ShopQuoteInput(
            id = 1, purityCode = "22K", finenessInput = "916", weightInput = "10",
            makingChargeInput = "10", isManualBillOverride = true, manualFinalBillInput = "130000"
        )
        val shop2 = ShopQuoteInput(
            id = 2, purityCode = "24K", finenessInput = "999", weightInput = "10",
            makingChargeInput = "2", isManualBillOverride = true, manualFinalBillInput = "130000"
        )
        val result = DealFinderEngine.compareShops(listOf(shop1, shop2), MetalType.GOLD, 12500.0)

        assertTrue(result.isComparisonReady)
        assertTrue(result.isLowestBillTie)
        assertEquals(setOf(1, 2), result.lowestBillShopIds)
        assertFalse(result.isOverallBestDealTie)
        assertFalse(result.areAllValidShopsIdentical)
        assertEquals(2, result.bestDealShopId)
        assertEquals(setOf(2), result.bestDealShopIds)
    }

    @Test
    fun tieDetection_sameEffectiveRateDifferentWeights_jointBestDealWithSingleLowestBill() {
        // Shop 1: 10g @ 11,000, 10% making, 3% GST -> bill 1,24,630
        // Shop 2: 5g @ 11,000, 10% making, 3% GST -> bill 62,315 (identical effective rate/g!)
        val shop1 = ShopQuoteInput(id = 1, weightInput = "10", rateOverrideInput = "11000", makingChargeInput = "10")
        val shop2 = ShopQuoteInput(id = 2, weightInput = "5", rateOverrideInput = "11000", makingChargeInput = "10")
        val result = DealFinderEngine.compareShops(listOf(shop1, shop2), MetalType.GOLD, 12000.0)

        assertTrue(result.isComparisonReady)
        assertTrue(result.isOverallBestDealTie)
        assertEquals(setOf(1, 2), result.bestDealShopIds)
        assertFalse(result.isLowestBillTie)
        assertEquals(2, result.lowestBillShopId)
        assertFalse(result.areAllValidShopsIdentical)
    }

    @Test
    fun tieDetection_epsilonBoundary_doesNotFalsePositiveAbove1e4() {
        // Two shops differing by ₹0.01/g pure effective rate -> > 1e-4, NOT a tie!
        val shop1 = ShopQuoteInput(
            id = 1, purityCode = "24K", finenessInput = "999", weightInput = "10",
            makingChargeInput = "0", isManualBillOverride = true, manualFinalBillInput = "120000.00"
        )
        val shop2 = ShopQuoteInput(
            id = 2, purityCode = "24K", finenessInput = "999", weightInput = "10",
            makingChargeInput = "0", isManualBillOverride = true, manualFinalBillInput = "120000.10"
        )
        val result = DealFinderEngine.compareShops(listOf(shop1, shop2), MetalType.GOLD, 12000.0)

        assertFalse(result.isOverallBestDealTie)
        assertFalse(result.isLowestBillTie)
        assertEquals(1, result.bestDealShopId)
        assertEquals(1, result.lowestBillShopId)
    }
}
