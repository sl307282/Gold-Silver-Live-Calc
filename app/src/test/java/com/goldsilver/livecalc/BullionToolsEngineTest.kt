package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.BullionToolsEngine
import com.goldsilver.livecalc.util.BullionWeightUnit
import com.goldsilver.livecalc.util.GoldKaratOption
import com.goldsilver.livecalc.util.RateScaleMetal
import com.goldsilver.livecalc.util.RateScaleUnitKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class BullionToolsEngineTest {

    @Test
    fun convertWeight_10GramsToTolaBhariAndTroyOz() {
        val result = BullionToolsEngine.convertWeight(BigDecimal("10"), BullionWeightUnit.GRAM)
        assertEquals(0, result.grams.compareTo(BigDecimal("10")))
        assertEquals(0.85735, result.tolas.toDouble(), 0.0001)
        assertEquals(0.85735, result.bharis.toDouble(), 0.0001)
        assertEquals(0.321507, result.troyOunces.toDouble(), 0.0001)
    }

    @Test
    fun convertWeight_1TroyOunceRoundTripsToGrams() {
        val result = BullionToolsEngine.convertWeight(BigDecimal("1"), BullionWeightUnit.TROY_OUNCE)
        assertEquals(BigDecimal("31.1035"), result.grams)
        assertEquals(1.0, result.troyOunces.toDouble(), 0.0001)
    }

    @Test
    fun convertPurityValue_22kComputesPure24kAnd916Equivalent() {
        val result = BullionToolsEngine.convertPurityValue(
            netWeightGrams = BigDecimal("10"),
            sourcePurity = GoldKaratOption.K22,
            gold24kPerGram = BigDecimal("12000")
        )
        assertEquals(10.0 * 916.0 / 999.0, result.pure24kGrams.toDouble(), 0.0001)
        assertEquals(10.0, result.equivalent916Grams.toDouble(), 0.0001)
        assertEquals(BigDecimal("11000.00"), result.liveRatePerGram)
        assertEquals(BigDecimal("110000.00"), result.spotMeltValue)
    }

    @Test
    fun estimateOldGoldExchange_appliesDeductionPercentCleanly() {
        val result = BullionToolsEngine.estimateOldGoldExchange(
            weightGrams = BigDecimal("10"),
            purity = GoldKaratOption.K22,
            deductionPercent = BigDecimal("3"),
            gold24kPerGram = BigDecimal("12000")
        )
        assertEquals(9.7, result.netPayableGrams.toDouble(), 0.0001)
        assertEquals(BigDecimal("11000.00"), result.liveRatePerGram)
        assertEquals(BigDecimal("106700.00"), result.estimatedExchangeValue)
    }

    @Test
    fun buildRateScale_goldAndSilverUseCorrectMultipliers() {
        val goldScale = BullionToolsEngine.buildRateScale(
            metal = RateScaleMetal.GOLD_22K,
            gold24kPerGram = BigDecimal("12000"),
            silver999PerGram = BigDecimal("165")
        )
        assertEquals(5, goldScale.size)
        assertEquals(RateScaleUnitKind.HUNDRED_GRAMS, goldScale.last().kind)
        assertEquals(BigDecimal("11000.00"), goldScale[0].price)
        assertEquals(BigDecimal("88000.00"), goldScale[1].price)
        assertEquals(BigDecimal("110000.00"), goldScale[2].price)
        assertEquals(BigDecimal("128304.00"), goldScale[3].price)
        assertEquals(BigDecimal("1100000.00"), goldScale[4].price)

        val silverScale = BullionToolsEngine.buildRateScale(
            metal = RateScaleMetal.SILVER_999,
            gold24kPerGram = BigDecimal("12000"),
            silver999PerGram = BigDecimal("165")
        )
        assertEquals(RateScaleUnitKind.ONE_KG, silverScale.last().kind)
        assertEquals(BigDecimal("165000.00"), silverScale.last().price)
    }
}
