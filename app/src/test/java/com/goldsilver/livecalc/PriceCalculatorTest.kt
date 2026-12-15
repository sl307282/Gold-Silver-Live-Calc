package com.goldsilver.livecalc

import com.goldsilver.livecalc.calculator.PriceCalculator
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PriceCalculatorTest {

    private val gold22kRate = BigDecimal("11839.80")
    private val defaultGst = BigDecimal("3")

    @Test
    fun caseA_10g_percentageMode12_matchesExpectedAndSumsToTotal() {
        val result = PriceCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = gold22kRate,
            isCustomRate = false,
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeInput = BigDecimal("12"),
            isMakingPercentage = true,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("118398.00"), result.metalValue)
        assertEquals(BigDecimal("14207.76"), result.makingCharges)
        assertEquals(BigDecimal("3978.17"), result.gstAmount)
        assertEquals(BigDecimal("136583.93"), result.totalPayable)
        assertEquals("₹1,36,583.93", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )
    }

    @Test
    fun caseB_10g_rupeesPerGram500_matchesExpected() {
        val result = PriceCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = gold22kRate,
            isCustomRate = false,
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeInput = BigDecimal("500"),
            isMakingPercentage = false,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("118398.00"), result.metalValue)
        assertEquals(BigDecimal("5000.00"), result.makingCharges)
        assertEquals(BigDecimal("3701.94"), result.gstAmount)
        assertEquals(BigDecimal("127099.94"), result.totalPayable)
        assertEquals("₹1,27,099.94", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )
    }

    @Test
    fun caseC_1Tola_rupeesPerTola500_usesSelectedUnitWeight() {
        val result = PriceCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = gold22kRate,
            isCustomRate = false,
            weight = BigDecimal("1"),
            unit = WeightUnit.TOLA,
            makingChargeInput = BigDecimal("500"),
            isMakingPercentage = false,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("138097.06"), result.metalValue)
        assertEquals(BigDecimal("500.00"), result.makingCharges)
        assertEquals(BigDecimal("4157.91"), result.gstAmount)
        assertEquals(BigDecimal("142754.97"), result.totalPayable)
        assertEquals("₹1,42,754.97", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val shareText = ShareFormatter.buildShareText(result, fmt, testShareTemplates())
        assertTrue(shareText.contains("• Making Charges (₹500.00 / tola): ₹500.00"))
    }

    @Test
    fun caseD_001Kg_rupeesPerKg50000_multipliesByKgWeight() {
        val result = PriceCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = gold22kRate,
            isCustomRate = false,
            weight = BigDecimal("0.01"),
            unit = WeightUnit.KILOGRAM,
            makingChargeInput = BigDecimal("50000"),
            isMakingPercentage = false,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("118398.00"), result.metalValue)
        assertEquals(BigDecimal("500.00"), result.makingCharges)
        assertEquals(BigDecimal("3566.94"), result.gstAmount)
        assertEquals(BigDecimal("122464.94"), result.totalPayable)
        assertEquals("₹1,22,464.94", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val shareText = ShareFormatter.buildShareText(result, fmt, testShareTemplates())
        assertTrue(shareText.contains("• Making Charges (₹50,000.00 / kg): ₹500.00"))
    }

    @Test
    fun caseE_10g_rupeesModeEmptyMaking_treatsMakingAsZero() {
        val result = PriceCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = gold22kRate,
            isCustomRate = false,
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeInput = BigDecimal.ZERO,
            isMakingPercentage = false,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("118398.00"), result.metalValue)
        assertEquals(BigDecimal("0.00"), result.makingCharges)
        assertEquals(BigDecimal("3551.94"), result.gstAmount)
        assertEquals(BigDecimal("121949.94"), result.totalPayable)
        assertEquals("₹1,21,949.94", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )
    }

    @Test
    fun caseF_silverRateConvertedFromPerKgToPerGram_calculatesExactBreakdown() {
        // Silver sourced at ₹1,90,290/kg -> ₹190.29/g (999)
        val silverPerGram = PriceCalculator.toPerGramRate(
            rate = BigDecimal("190290"),
            sourceUnit = WeightUnit.KILOGRAM
        )
        assertEquals(BigDecimal("190.29"), silverPerGram)

        val result = PriceCalculator.calculate(
            metal = MetalType.SILVER,
            purityCode = "999",
            ratePerGram = silverPerGram,
            isCustomRate = false,
            weight = BigDecimal("500"),
            unit = WeightUnit.GRAM,
            makingChargeInput = BigDecimal("20"),
            isMakingPercentage = false,
            gstPercent = defaultGst,
            currency = "INR"
        )

        assertEquals(BigDecimal("95145.00"), result.metalValue)
        assertEquals(BigDecimal("10000.00"), result.makingCharges)
        assertEquals(BigDecimal("3154.35"), result.gstAmount)
        assertEquals(BigDecimal("108299.35"), result.totalPayable)
        assertEquals("₹1,08,299.35", result.formattedTotalPayable)
        assertEquals(
            result.totalPayable,
            result.metalValue.add(result.makingCharges).add(result.gstAmount)
        )
    }

    @Test
    fun validationAndHelperMath_enforceBoundsAndDecimalPrecision() {
        assertEquals("50,000", PriceCalculator.filterMakingChargeInput("50000", isPercentage = false))
        assertEquals("500.25", PriceCalculator.filterMakingChargeInput("500.25", isPercentage = false))
        assertNull(PriceCalculator.filterMakingChargeInput("500.256", isPercentage = false))
        assertNull(PriceCalculator.filterMakingChargeInput("-10", isPercentage = false))
        assertNull(PriceCalculator.filterMakingChargeInput("10.1.2", isPercentage = false))
        assertNull(PriceCalculator.filterMakingChargeInput("101", isPercentage = true))
        assertEquals("100", PriceCalculator.filterMakingChargeInput("100", isPercentage = true))

        assertEquals(
            BigDecimal("5000.00"),
            PriceCalculator.calculatePerUnitMaking(BigDecimal("500"), BigDecimal("10"))
        )
        assertEquals(
            "₹5,000",
            MetalCalculator.formatMoneyTrimZeros(BigDecimal("5000.00"), "INR")
        )
    }
}
