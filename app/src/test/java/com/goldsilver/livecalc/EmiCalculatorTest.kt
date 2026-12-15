package com.goldsilver.livecalc

import com.goldsilver.livecalc.domain.emi.BudgetFitInput
import com.goldsilver.livecalc.domain.emi.EmiCalculator
import com.goldsilver.livecalc.domain.emi.EmiDownPaymentMode
import com.goldsilver.livecalc.domain.emi.EmiMakingChargeMode
import com.goldsilver.livecalc.domain.emi.ItemEmiInput
import com.goldsilver.livecalc.domain.emi.JewelleryWeightBand
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class EmiCalculatorTest {

    private fun bd(value: String): BigDecimal = BigDecimal(value)

    @Test
    fun noCostEmi_computesExactMetalMakingGstAndEqualMonthlyInstallments() {
        // 10 g Gold 22K @ 10,000/g = 1,00,000 metal; 12% making = 12,000;
        // 3% GST on 1,12,000 = 3,360 -> itemPrice = 1,15,360.00
        // Down payment 15,360 -> principal = 1,00,000.00, 12 mo @ 0% -> EMI = 8,333.33
        val result = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = bd("12"),
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = bd("15360"),
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 12,
                annualInterestPercent = bd("0"),
                processingFee = BigDecimal.ZERO
            )
        )

        assertEquals(bd("100000.00"), result.metalValue)
        assertEquals(bd("12000.00"), result.makingCharges)
        assertEquals(bd("3360.00"), result.gstAmount)
        assertEquals(bd("115360.00"), result.itemPrice)
        assertEquals(bd("15360.00"), result.downPaymentAmount)
        assertEquals(bd("100000.00"), result.principalAmount)
        assertFalse(result.isFullyCoveredByDownPayment)
        assertEquals(bd("8333.33"), result.monthlyEmi)
        assertEquals(bd("0.00"), result.totalInterest)
        assertEquals(listOf(6, 12, 24), result.comparisonStrips.map { it.months })
    }

    @Test
    fun interestEmi_appliesReducingBalanceFormulaAndIncludesProcessingFeeInExtraCost() {
        // 10 g Gold 22K @ 10,000/g, 0% making, 3% GST -> itemPrice = 1,03,000
        // Down payment = 3,000 -> principal = 1,00,000; 12 mo @ 12% p.a. (r = 1%/mo)
        // Standard EMI = 100,000 * 0.01 * 1.01^12 / (1.01^12 - 1) = 8,884.88
        // Total installments = 1,06,618.56 -> interest = 6,618.56
        // With ₹500 processing fee -> totalCost = 3,000 + 1,06,618.56 + 500 = 1,10,118.56
        // Extra over cash price = 7,118.56 (6.9%)
        val result = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = BigDecimal.ZERO,
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = bd("3000"),
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 12,
                annualInterestPercent = bd("12"),
                processingFee = bd("500")
            )
        )

        assertEquals(bd("103000.00"), result.itemPrice)
        assertEquals(bd("100000.00"), result.principalAmount)
        assertEquals(bd("8884.88"), result.monthlyEmi)
        assertEquals(bd("6618.56"), result.totalInterest)
        assertEquals(bd("110118.56"), result.totalCost)
        assertEquals(bd("7118.56"), result.extraOverCashPrice)
        assertEquals(bd("6.9"), result.extraOverCashPercent)

        // 6m vs 12m vs 24m strip checks monotonic totalCost growth with tenure
        val cost6 = result.comparisonStrips[0].totalCost
        val cost12 = result.comparisonStrips[1].totalCost
        val cost24 = result.comparisonStrips[2].totalCost
        assertTrue(cost6 < cost12 && cost12 < cost24)
    }

    @Test
    fun downPaymentExceedingOrMatchingItemPrice_producesZeroEmiAndNoNegativePrincipal() {
        val result = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = bd("10"),
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = bd("200000"),
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 12,
                annualInterestPercent = bd("14"),
                processingFee = BigDecimal.ZERO
            )
        )

        assertTrue(result.isFullyCoveredByDownPayment)
        assertEquals(bd("113300.00"), result.itemPrice)
        assertEquals(bd("113300.00"), result.downPaymentAmount)
        assertEquals(bd("0.00"), result.principalAmount)
        assertEquals(bd("0.00"), result.monthlyEmi)
        assertEquals(bd("0.00"), result.totalInterest)
        assertEquals(bd("113300.00"), result.totalCost)
        assertEquals(bd("0.00"), result.extraOverCashPrice)

        // Percentage down payment of 100% also covers full item
        val pctResult = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.SILVER,
                purityCode = "999",
                weightGrams = bd("50"),
                ratePerGram = bd("160"),
                makingInput = bd("50"),
                makingMode = EmiMakingChargeMode.PER_GRAM,
                downPaymentInput = bd("100"),
                downPaymentMode = EmiDownPaymentMode.PERCENTAGE,
                tenureMonths = 6,
                annualInterestPercent = bd("10")
            )
        )
        assertTrue(pctResult.isFullyCoveredByDownPayment)
        assertEquals(bd("0.00"), pctResult.monthlyEmi)
    }

    @Test
    fun makingChargeMode_percentageVsPerGramCalculatesDifferentlyAndMatchesGst() {
        // 10 g @ 10,000/g -> metal = 1,00,000
        // % mode: 12% making = 12,000; GST 3% = 3,360; total = 1,15,360
        // ₹/g mode: 850/g * 10 = 8,500; GST 3% on 1,08,500 = 3,255; total = 1,11,755
        val pctMode = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = bd("12"),
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = BigDecimal.ZERO,
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 6,
                annualInterestPercent = BigDecimal.ZERO
            )
        )
        val perGramMode = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = bd("850"),
                makingMode = EmiMakingChargeMode.PER_GRAM,
                downPaymentInput = BigDecimal.ZERO,
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 6,
                annualInterestPercent = BigDecimal.ZERO
            )
        )

        assertEquals(bd("12000.00"), pctMode.makingCharges)
        assertEquals(bd("3360.00"), pctMode.gstAmount)
        assertEquals(bd("115360.00"), pctMode.itemPrice)

        assertEquals(bd("8500.00"), perGramMode.makingCharges)
        assertEquals(bd("3255.00"), perGramMode.gstAmount)
        assertEquals(bd("111755.00"), perGramMode.itemPrice)
    }

    @Test
    fun budgetFit_computesJewelleryGrams24kCoinEquivalentAndMatchesWeightBands() {
        // Monthly ₹10,000 * 12 mo + ₹20,000 starting = ₹1,40,000 totalBudget
        // 22K rate = 10,000/g, making 12%, GST 3% -> effective = 10,000 * 1.12 * 1.03 = 11,536/g
        // Jewellery grams = 140,000 / 11,536 = 12.14 g
        // 24K rate = 11,000/g, 3% GST -> effective = 11,330/g -> coin grams = 140,000 / 11,330 = 12.36 g
        val result = EmiCalculator.calculateBudgetFit(
            BudgetFitInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                monthlyBudget = bd("10000"),
                months = 12,
                startingAmount = bd("20000"),
                purityRatePerGram = bd("10000"),
                gold24kRatePerGram = bd("11000"),
                makingPercent = bd("12")
            )
        )

        assertEquals(bd("140000.00"), result.totalBudget)
        assertEquals(bd("11536.00"), result.effectivePricePerGram)
        assertEquals(bd("12.14"), result.estimatedGrams)
        assertEquals(bd("12.36"), result.coin24kGrams)

        val matchedIds = result.bandMatches.filter { it.isMatch }.map { it.band.id }
        assertTrue("Chain (8-20g) must match 12.14g", "chain" in matchedIds)
        assertTrue("Bangle (10-25g) must match 12.14g", "bangle" in matchedIds)
        assertFalse("Nose pin (1-4g) should not match 12.14g", "nose_pin_studs" in matchedIds)

        // Configurable bands respected
        val customResult = EmiCalculator.calculateBudgetFit(
            BudgetFitInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                monthlyBudget = bd("10000"),
                months = 12,
                startingAmount = bd("20000"),
                purityRatePerGram = bd("10000"),
                gold24kRatePerGram = bd("11000"),
                makingPercent = bd("12"),
                weightBands = listOf(JewelleryWeightBand("custom", "Custom", "10–15g", 10.0, 15.0))
            )
        )
        assertTrue(customResult.bandMatches.single().isMatch)
    }

    @Test
    fun edgeCases_capWeightAt1000gAndRejectNegativeInputs() {
        assertEquals("50.25", EmiCalculator.sanitizeDecimalInput("-50.25", maxDecimals = 2))
        assertEquals("20", EmiCalculator.sanitizeDecimalInput("020", maxDecimals = 0))
        assertEquals("0.5", EmiCalculator.sanitizeDecimalInput("0.5", maxDecimals = 2))

        val cappedResult = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("1500"),
                ratePerGram = bd("10000"),
                makingInput = bd("-10"),
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = bd("-500"),
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 12,
                annualInterestPercent = bd("-5"),
                processingFee = bd("-100")
            )
        )

        assertTrue(cappedResult.isWeightCapped)
        assertEquals(bd("1000.00"), cappedResult.effectiveWeightGrams)
        assertEquals(bd("0.00"), cappedResult.makingCharges)
        assertEquals(bd("0.00"), cappedResult.downPaymentAmount)
        assertEquals(bd("0.00"), cappedResult.totalInterest)
        assertEquals(bd("0.00"), cappedResult.processingFee)
    }

    @Test
    fun shareFormatter_formatsEmiAndBudgetFitSummariesWithoutCurrencyDecimals() {
        val emiResult = EmiCalculator.calculateItemEmi(
            ItemEmiInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                weightGrams = bd("10"),
                ratePerGram = bd("10000"),
                makingInput = bd("12"),
                makingMode = EmiMakingChargeMode.PERCENTAGE,
                downPaymentInput = bd("15360"),
                downPaymentMode = EmiDownPaymentMode.AMOUNT,
                tenureMonths = 12,
                annualInterestPercent = bd("0"),
                processingFee = BigDecimal.ZERO
            )
        )
        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val emiShare = ShareFormatter.buildJewelleryEmiShareText(emiResult, fmt, testShareTemplates())
        assertTrue(emiShare.contains("₹8,333.33"))
        assertTrue(emiShare.contains("₹1,15,360.00"))

        val budgetResult = EmiCalculator.calculateBudgetFit(
            BudgetFitInput(
                metal = MetalType.GOLD,
                purityCode = "22K",
                monthlyBudget = bd("10000"),
                months = 12,
                startingAmount = bd("20000"),
                purityRatePerGram = bd("10000"),
                gold24kRatePerGram = bd("11000"),
                makingPercent = bd("12")
            )
        )
        val budgetShare = ShareFormatter.buildBudgetFitShareText(budgetResult, fmt, testShareTemplates())
        assertTrue(budgetShare.contains("12.14 g"))
        assertTrue(budgetShare.contains("12.36 g"))
        assertTrue(budgetShare.contains("₹1,40,000.00"))
    }
}
