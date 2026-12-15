package com.goldsilver.livecalc.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LoanEstimatorEngineTest {

    @Test
    fun aggregateWeightCaps_enforcedAcrossAllMetalAndFormCombinations() {
        val goldOrn = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.GOLD,
            form = CollateralForm.ORNAMENTS,
            purityCode = "22K",
            enteredWeightGrams = 1_250.0,
            ratePerGram = 8_000.0,
            repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
            tenureMonths = 12,
            annualInterestPercent = 10.5
        )
        assertTrue(goldOrn.isWeightCapped)
        assertEquals(1_000.0, goldOrn.eligibleWeightGrams, 1e-6)
        assertEquals(1_000.0, goldOrn.maxAllowedWeightGrams, 1e-6)

        val goldCoins = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.GOLD,
            form = CollateralForm.COINS,
            purityCode = "24K",
            enteredWeightGrams = 75.0,
            ratePerGram = 9_000.0,
            repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
            tenureMonths = 12,
            annualInterestPercent = 10.5
        )
        assertTrue(goldCoins.isWeightCapped)
        assertEquals(50.0, goldCoins.eligibleWeightGrams, 1e-6)

        val silverOrn = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.SILVER,
            form = CollateralForm.ORNAMENTS,
            purityCode = "999",
            enteredWeightGrams = 12_000.0,
            ratePerGram = 100.0,
            repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
            tenureMonths = 12,
            annualInterestPercent = 10.5
        )
        assertTrue(silverOrn.isWeightCapped)
        assertEquals(10_000.0, silverOrn.eligibleWeightGrams, 1e-6)

        val silverCoins = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.SILVER,
            form = CollateralForm.COINS,
            purityCode = "999",
            enteredWeightGrams = 600.0,
            ratePerGram = 100.0,
            repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
            tenureMonths = 12,
            annualInterestPercent = 10.5
        )
        assertTrue(silverCoins.isWeightCapped)
        assertEquals(500.0, silverCoins.eligibleWeightGrams, 1e-6)
    }

    @Test
    fun piecewiseTieredLtv_handlesAllFiveBandsCorrectly() {
        // Band 1: V <= 2,94,117 -> 85%
        val band1 = LoanEstimatorEngine.calculateTieredLtv(200_000.0)
        assertEquals(RbiLtvTier.TIER_1_85, band1.tier)
        assertEquals(170_000.0, band1.maxMaturityLoan, 1e-6)
        assertFalse(band1.isBoundaryClamped)

        // Band 2: 2,94,117 < V <= 3,12,500 -> clamped at 2,50,000
        val band2 = LoanEstimatorEngine.calculateTieredLtv(300_000.0)
        assertEquals(RbiLtvTier.TIER_1_85, band2.tier)
        assertEquals(250_000.0, band2.maxMaturityLoan, 1e-6)
        assertTrue(band2.isBoundaryClamped)

        // Band 3: 3,12,500 < V <= 6,25,000 -> 80%
        val band3 = LoanEstimatorEngine.calculateTieredLtv(500_000.0)
        assertEquals(RbiLtvTier.TIER_2_80, band3.tier)
        assertEquals(400_000.0, band3.maxMaturityLoan, 1e-6)
        assertFalse(band3.isBoundaryClamped)

        // Band 4: 6,25,000 < V <= 6,66,666 -> clamped at 5,00,000
        val band4 = LoanEstimatorEngine.calculateTieredLtv(650_000.0)
        assertEquals(RbiLtvTier.TIER_2_80, band4.tier)
        assertEquals(500_000.0, band4.maxMaturityLoan, 1e-6)
        assertTrue(band4.isBoundaryClamped)

        // Band 5: V > 6,66,666 -> 75%
        val band5 = LoanEstimatorEngine.calculateTieredLtv(800_000.0)
        assertEquals(RbiLtvTier.TIER_3_75, band5.tier)
        assertEquals(600_000.0, band5.maxMaturityLoan, 1e-6)
        assertFalse(band5.isBoundaryClamped)
    }

    @Test
    fun bulletRepayment_capsTenureAt12MonthsAndKeepsMaturityWithinLtv() {
        val result = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.GOLD,
            form = CollateralForm.ORNAMENTS,
            purityCode = "22K",
            enteredWeightGrams = 20.0,
            ratePerGram = 10_000.0, // V = 2,00,000 -> 85% LTV = 1,70,000
            repaymentMode = LoanRepaymentMode.BULLET_REPAYMENT,
            tenureMonths = 24, // exceeds bullet cap, must clamp to 12
            annualInterestPercent = 10.5
        )
        assertEquals(12, result.tenureMonths)
        assertEquals(170_000.0, result.maxMaturityLoan, 0.01)
        assertEquals(170_000.0 / 1.105, result.maxEligiblePrincipal, 0.01)
        assertEquals(170_000.0, result.maxEligiblePrincipal + result.totalInterest, 0.01)
        assertEquals(170_000.0, result.totalPayable, 0.01)
        assertFalse(result.requiresCreditAssessment)
    }

    @Test
    fun monthlyEmi_computesStandardAmortizationAndComplianceThreshold() {
        val highLoan = LoanEstimatorEngine.calculateLoanEstimate(
            metal = MetalType.GOLD,
            form = CollateralForm.ORNAMENTS,
            purityCode = "22K",
            enteredWeightGrams = 50.0,
            ratePerGram = 10_000.0, // V = 5,00,000 -> 80% = 4,00,000 (> 2.5L)
            repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
            tenureMonths = 24,
            annualInterestPercent = 12.0
        )
        assertEquals(400_000.0, highLoan.maxEligiblePrincipal, 1e-4)
        assertTrue(highLoan.requiresCreditAssessment)
        // Standard 1% monthly EMI over 24 months on 4,00,000 = ~18,829.39
        assertTrue(abs(highLoan.monthlyEmi - 18_829.39) < 0.05)

        val twentyKaratRate = MetalCalculator.computePurityRate(MetalType.GOLD, "20K", 12_000.0).toDouble()
        assertEquals(10_000.0, twentyKaratRate, 1e-4)
    }
}
