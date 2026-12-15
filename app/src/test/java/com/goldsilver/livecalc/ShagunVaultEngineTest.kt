package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.OldGoldExchangeConfig
import com.goldsilver.livecalc.util.ShagunItem
import com.goldsilver.livecalc.util.ShagunPlan
import com.goldsilver.livecalc.util.ShagunPresetCategory
import com.goldsilver.livecalc.util.ShagunPurity
import com.goldsilver.livecalc.util.ShagunVaultEngine
import com.goldsilver.livecalc.util.ShagunVaultStoreState
import com.goldsilver.livecalc.util.ShareFormatter
import java.math.BigDecimal
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShagunVaultEngineTest {

    @Test
    fun seedDefaultState_containsThreeStarterTemplatesAndActiveBridePlan() {
        val seed = ShagunVaultEngine.seedDefaultState()
        assertEquals(3, seed.plans.size)
        assertEquals("plan_bride", seed.activePlanId)
        assertEquals("Bride Jewellery", seed.plans[0].name)
        assertEquals("Groom & Family Gifts", seed.plans[1].name)
        assertEquals("Dhanteras 2026", seed.plans[2].name)
    }

    @Test
    fun evaluateItem_percentAndPerGramAndHuid_computesExactTotalWith3PercentGst() {
        // Gold 22K rate for base 24K=12000 -> 11000
        // Item: qty=2, W=10g => totalWeight=20g
        // metalValue = 20 * 11000 = 220,000
        // 12% making = 26,400; stone = 1000; HUID = 53.10 * 2 = 106.20
        // preTax = 220,000 + 26,400 + 1000 + 106.20 = 247,506.20
        // gst = 7,425.186; final = 254,931.386
        val percentItem = ShagunItem(
            id = "1",
            name = "Bangles",
            quantity = 2,
            purity = ShagunPurity.GOLD_22K,
            weightPerPieceInput = "10",
            makingChargeInput = "12",
            isMakingPercent = true,
            stoneCostInput = "1000",
            includeHuid = true
        )
        val res = ShagunVaultEngine.evaluateItem(percentItem, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        assertEquals(20.0, res.totalWeightGrams.toDouble(), 0.001)
        assertEquals(220000.0, res.metalValue.toDouble(), 0.01)
        assertEquals(26400.0, res.makingValue.toDouble(), 0.01)
        assertEquals(106.20, res.huidValue.toDouble(), 0.01)
        assertEquals(247506.20, res.preTaxTotal.toDouble(), 0.01)
        assertEquals(7425.19, res.gstAmount.toDouble(), 0.01)
        assertEquals(254931.39, res.finalItemCost.toDouble(), 0.01)

        val silverItem = ShagunItem(
            id = "2",
            name = "Payal",
            quantity = 1,
            purity = ShagunPurity.SILVER_925,
            weightPerPieceInput = "50",
            makingChargeInput = "25",
            isMakingPercent = false,
            stoneCostInput = "0",
            includeHuid = false
        )
        val silverRes = ShagunVaultEngine.evaluateItem(silverItem, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        assertEquals(6937.5, silverRes.metalValue.toDouble(), 0.01)
        assertEquals(1250.0, silverRes.makingValue.toDouble(), 0.01)
        assertEquals(0.0, silverRes.huidValue.toDouble(), 0.001)
        assertEquals(8433.13, silverRes.finalItemCost.toDouble(), 0.01)
    }

    @Test
    fun evaluatePlan_oldGoldExchangeAndBudgetStatus_updatesNetPayableAndRemainingOrOverBudget() {
        val plan = ShagunPlan(
            id = "p1",
            name = "Wedding",
            targetBudgetInput = "150000",
            oldGold = OldGoldExchangeConfig(
                enabled = true,
                weightInput = "10",
                purity = ShagunPurity.GOLD_22K,
                deductionPercentInput = "3"
            ),
            items = listOf(
                ShagunVaultEngine.createPresetItem(ShagunPresetCategory.NECKLACE, "i1", "Necklace")
            )
        )
        val summary = ShagunVaultEngine.evaluatePlan(plan, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        assertTrue(summary.isOldGoldOffsetApplied)
        assertEquals(106700.0, summary.oldGoldExchangeValue.toDouble(), 0.01)
        assertEquals(87097.69, summary.netEstimatedPayable.toDouble(), 0.02)
        assertFalse(summary.isOverBudget)
        assertEquals(62902.31, summary.remainingBudget.toDouble(), 0.02)
        assertEquals(0.0, summary.overBudgetBy.toDouble(), 0.01)

        val noExchangeSummary = ShagunVaultEngine.evaluatePlan(
            plan.copy(oldGold = plan.oldGold.copy(enabled = false)),
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("150.0")
        )
        assertFalse(noExchangeSummary.isOldGoldOffsetApplied)
        assertTrue(noExchangeSummary.isOverBudget)
        assertEquals(43797.69, noExchangeSummary.overBudgetBy.toDouble(), 0.02)
    }

    @Test
    fun solveAutoFitWeightPerPiece_fillsRemainingBudgetWithoutExceedingTarget_forBothMakingModes() {
        val baseItem = ShagunItem(
            id = "bangles",
            name = "Bangles",
            quantity = 2,
            purity = ShagunPurity.GOLD_22K,
            weightPerPieceInput = "10",
            makingChargeInput = "12",
            isMakingPercent = true,
            includeHuid = true
        )
        val plan = ShagunPlan(
            id = "p",
            name = "Test",
            targetBudgetInput = "350000",
            items = listOf(baseItem)
        )
        val initialSummary = ShagunVaultEngine.evaluatePlan(plan, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        assertTrue(initialSummary.remainingBudget > BigDecimal.ZERO)

        val solvedWeight = ShagunVaultEngine.solveAutoFitWeightPerPiece(
            item = baseItem,
            remainingBudget = initialSummary.remainingBudget,
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("150.0")
        )
        assertNotNull(solvedWeight)
        val updatedPlan = plan.copy(items = listOf(baseItem.copy(weightPerPieceInput = solvedWeight.toString())))
        val afterSummary = ShagunVaultEngine.evaluatePlan(updatedPlan, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        assertFalse(afterSummary.isOverBudget)
        assertTrue(afterSummary.netEstimatedPayable <= afterSummary.targetBudget)
        assertTrue(afterSummary.remainingBudget < BigDecimal("600.0"))

        val perGramItem = baseItem.copy(isMakingPercent = false, makingChargeInput = "500")
        val plan2 = plan.copy(items = listOf(perGramItem))
        val initial2 = ShagunVaultEngine.evaluatePlan(plan2, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        val solved2 = ShagunVaultEngine.solveAutoFitWeightPerPiece(
            item = perGramItem,
            remainingBudget = initial2.remainingBudget,
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("150.0")
        )!!
        val after2 = ShagunVaultEngine.evaluatePlan(
            plan2.copy(items = listOf(perGramItem.copy(weightPerPieceInput = solved2.toString()))),
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("150.0")
        )
        assertFalse(after2.isOverBudget)
        assertTrue(after2.netEstimatedPayable <= after2.targetBudget)
        assertTrue(after2.remainingBudget < BigDecimal("600.0"))
    }

    @Test
    fun shagunVaultStoreState_jsonRoundTripPreservesPlansAndItems() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original: ShagunVaultStoreState = ShagunVaultEngine.seedDefaultState()
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<ShagunVaultStoreState>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun buildShagunPlanShareText_formatsItemsAndOldGoldExchangeCorrectly() {
        val plan = ShagunVaultEngine.seedDefaultState().plans.first().copy(
            oldGold = OldGoldExchangeConfig(
                enabled = true,
                weightInput = "5",
                purity = ShagunPurity.GOLD_22K,
                deductionPercentInput = "3"
            )
        )
        val summary = ShagunVaultEngine.evaluatePlan(plan, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("150.0"))
        val fmt = LocaleFormatters.forTagAndCurrency("en", "INR")
        val text = ShareFormatter.buildShagunPlanShareText(summary, fmt, testShareTemplates())

        assertTrue(text.contains("*Shagun Vault — Bride Jewellery*"))
        assertTrue(text.contains("• Target Budget: ₹5,00,000.00"))
        assertTrue(text.contains("1. Necklace / Haar (Gold (22K) • 15 g • Making Charges 14.0%)"))
        assertTrue(text.contains("2. Bangles / Kangan ×2 (Gold (22K) • 40 g • Making Charges 12.0%)"))
        assertTrue(text.contains("Old Gold Exchange Offset: -₹53,350.00"))
        assertTrue(text.contains("Balance to Pay:"))
        assertTrue(text.endsWith("Planned with Shagun Vault • Gold & Silver Live Calc"))

        val silver999Coin = ShagunVaultEngine.createPresetItem(
            ShagunPresetCategory.SILVER_COIN,
            "sc999",
            "Silver Coin / Bar"
        )
        val scRes = ShagunVaultEngine.evaluateItem(silver999Coin, gold24kPerGram = BigDecimal("12000.0"), silver999PerGram = BigDecimal("160.0"))
        assertEquals(160.0, scRes.ratePerGram.toDouble(), 0.01)
        assertEquals(0.0, scRes.huidValue.toDouble(), 0.001)
        assertEquals(1697.44, scRes.finalItemCost.toDouble(), 0.01)
    }
}
