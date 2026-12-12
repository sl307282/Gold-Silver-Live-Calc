package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MetalCalculatorTest {

    @Test
    fun defaultPurities_matchRequirements() {
        assertEquals("22K", MetalCalculator.DEFAULT_GOLD_PURITY)
        assertEquals("999", MetalCalculator.DEFAULT_SILVER_PURITY)
    }

    @Test
    fun gold22K_rateCalculation_uses22Over24Factor() {
        val exactMultiple = MetalCalculator.computePurityRate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            baseRate24kOr999 = BigDecimal("12000.00")
        )
        assertEquals(BigDecimal("11000.00"), exactMultiple)

        // 12916.15 * 22 / 24 = 11839.804166... -> HALF_UP = 11839.80 (unlike 0.9167 -> 11840.23)
        val rounded22k = MetalCalculator.computePurityRate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            baseRate24kOr999 = BigDecimal("12916.15")
        )
        assertEquals(BigDecimal("11839.80"), rounded22k)
    }

    @Test
    fun gold24K_percentageMaking_calculatesExactBreakdownAndHalfUpRounding() {
        val result = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.GOLD,
            purityCode = "24K",
            baseRate24kOr999 = BigDecimal("13886.51"),
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("10"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(BigDecimal("13886.51"), result.ratePerGram)
        assertEquals(BigDecimal("138865.10"), result.metalValue)
        assertEquals(BigDecimal("13886.51"), result.makingCharges)
        assertEquals(BigDecimal("152751.61"), result.subtotal)
        // 152751.61 * 0.03 = 4582.5483 -> 4582.55
        assertEquals(BigDecimal("4582.55"), result.gstAmount)
        assertEquals(BigDecimal("157334.16"), result.totalPayable)
        assertEquals("₹1,57,334.16", result.formattedTotalPayable)
        assertFalse(result.isCustomRate)
    }

    @Test
    fun gold22K_50g_12PercentMaking_3PercentGst_matchesExpectedTotals() {
        val result = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            baseRate24kOr999 = BigDecimal("12916.15"),
            weight = BigDecimal("50"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("12"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(BigDecimal("11839.80"), result.ratePerGram)
        assertEquals(BigDecimal("591990.00"), result.metalValue)
        assertEquals(BigDecimal("71038.80"), result.makingCharges)
        assertEquals(BigDecimal("663028.80"), result.subtotal)
        // 663028.80 * 0.03 = 19890.864 -> 19890.86
        assertEquals(BigDecimal("19890.86"), result.gstAmount)
        assertEquals(BigDecimal("682919.66"), result.totalPayable)

        assertEquals("₹11,839.80", result.formattedRatePerGram)
        assertEquals("₹5,91,990.00", result.formattedMetalValue)
        assertEquals("₹71,038.80", result.formattedMakingCharges)
        assertEquals("₹6,63,028.80", result.formattedSubtotal)
        assertEquals("₹19,890.86", result.formattedGstAmount)
        assertEquals("₹6,82,919.66", result.formattedTotalPayable)
    }

    @Test
    fun perUnitMakingCharge_multipliesBySelectedWeightAndAppliesGstToSubtotal() {
        val result = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("10000.00"),
            isCustomRate = false,
            weight = BigDecimal("25"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("200"),
            isMakingPercentage = false,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(BigDecimal("250000.00"), result.metalValue)
        assertEquals(BigDecimal("5000.00"), result.makingCharges)
        assertEquals(BigDecimal("255000.00"), result.subtotal)
        assertEquals(BigDecimal("7650.00"), result.gstAmount)
        assertEquals(BigDecimal("262650.00"), result.totalPayable)
        assertEquals("₹2,62,650.00", result.formattedTotalPayable)
        assertFalse(result.isMakingPercentage)
    }

    @Test
    fun nonGramUnit_tolaAndKilogram_convertWeightToGramsBeforeCalculating() {
        val tolaResult = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("10000.00"),
            isCustomRate = false,
            weight = BigDecimal("1"),
            unit = WeightUnit.TOLA,
            makingChargeValue = BigDecimal("10"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(0, BigDecimal("11.6638").compareTo(tolaResult.weightInGrams))
        assertEquals(BigDecimal("116638.00"), tolaResult.metalValue)
        assertEquals(BigDecimal("11663.80"), tolaResult.makingCharges)
        assertEquals(BigDecimal("128301.80"), tolaResult.subtotal)
        // 128301.80 * 0.03 = 3849.054 -> 3849.05
        assertEquals(BigDecimal("3849.05"), tolaResult.gstAmount)
        assertEquals(BigDecimal("132150.85"), tolaResult.totalPayable)

        val kgSilverResult = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.SILVER,
            purityCode = "999",
            baseRate24kOr999 = BigDecimal("200.00"),
            weight = BigDecimal("1"),
            unit = WeightUnit.KILOGRAM,
            makingChargeValue = BigDecimal("1500"),
            isMakingPercentage = false,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(0, BigDecimal("1000").compareTo(kgSilverResult.weightInGrams))
        assertEquals(BigDecimal("200000.00"), kgSilverResult.metalValue)
        assertEquals(BigDecimal("1500.00"), kgSilverResult.makingCharges)
        assertEquals(BigDecimal("201500.00"), kgSilverResult.subtotal)
        assertEquals(BigDecimal("6045.00"), kgSilverResult.gstAmount)
        assertEquals(BigDecimal("207545.00"), kgSilverResult.totalPayable)
        assertEquals("₹2,07,545.00", kgSilverResult.formattedTotalPayable)
    }

    @Test
    fun silverPurityAndCustomRate_applyCorrectFactorsAndIndianFormat() {
        val silver925 = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.SILVER,
            purityCode = "925",
            baseRate24kOr999 = BigDecimal("200.00"),
            weight = BigDecimal("100"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("0"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )
        assertEquals(BigDecimal("185.00"), silver925.ratePerGram)
        assertEquals("925 (Sterling)", silver925.purityLabel)
        assertEquals(BigDecimal("18500.00"), silver925.metalValue)

        val customGold = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            baseRate24kOr999 = BigDecimal("12916.15"),
            customRatePerGram = BigDecimal("12500.00"),
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("0"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )
        assertTrue(customGold.isCustomRate)
        assertEquals(BigDecimal("12500.00"), customGold.ratePerGram)
        assertEquals(BigDecimal("125000.00"), customGold.metalValue)

        assertEquals("₹7,45,003.53", MetalCalculator.formatMoney(BigDecimal("745003.53"), "INR"))
    }

    @Test
    fun gold22K_10g_12PercentMaking_3PercentGst_matchesChecklistTotal() {
        val result = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("11839.80"),
            isCustomRate = false,
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("12"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR"
        )

        assertEquals(BigDecimal("118398.00"), result.metalValue)
        assertEquals(BigDecimal("14207.76"), result.makingCharges)
        assertEquals(BigDecimal("132605.76"), result.subtotal)
        assertEquals(BigDecimal("3978.17"), result.gstAmount)
        assertEquals(BigDecimal("136583.93"), result.totalPayable)
        assertEquals("₹1,36,583.93", result.formattedTotalPayable)
    }
}
