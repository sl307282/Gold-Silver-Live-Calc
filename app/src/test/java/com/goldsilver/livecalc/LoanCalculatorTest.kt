package com.goldsilver.livecalc

import com.goldsilver.livecalc.domain.loan.LoanCalculationInput
import com.goldsilver.livecalc.domain.loan.LoanCalculator
import com.goldsilver.livecalc.domain.loan.LoanCollateralForm
import com.goldsilver.livecalc.domain.loan.LoanInputValidationError
import com.goldsilver.livecalc.domain.loan.LoanRepaymentMode
import com.goldsilver.livecalc.domain.loan.RbiLtvTier
import com.goldsilver.livecalc.ui.viewmodel.LoanEstimatorViewModel
import com.goldsilver.livecalc.util.MetalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class LoanCalculatorTest {

    private fun bd(value: String): BigDecimal = BigDecimal(value)

    @Test
    fun phase1Acceptance_emiModeAllTiersAndCapping() {
        val rate = bd("11834.96")
        val annualRate = bd("10.5")

        // 1. 25 g -> V = 2,95,874.00; max loan = 2,50,000.00 (Tier 1, capped); EMI = 22,037.15; interest ≈ 14,445.80
        val res25 = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("25"),
                ratePerGram = rate,
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = annualRate
            )
        )
        assertEquals(bd("295874.00"), res25.collateralValue)
        assertEquals(RbiLtvTier.TIER_1_85, res25.ltvTier)
        assertTrue(res25.isCeilingCapped)
        assertEquals(bd("250000.00"), res25.maxEligiblePrincipal)
        assertEquals(bd("22037.15"), res25.monthlyEmi)
        assertTrue(res25.totalInterest.subtract(bd("14445.80")).abs() <= bd("0.01"))
        assertFalse(res25.requiresCreditAssessment)

        // 2. 27 g -> V = 3,19,543.92; max loan = 2,55,635.14 (Tier 2, 80%, not capped)
        val res27 = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("27"),
                ratePerGram = rate,
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = annualRate
            )
        )
        assertEquals(bd("319543.92"), res27.collateralValue)
        assertEquals(RbiLtvTier.TIER_2_80, res27.ltvTier)
        assertFalse(res27.isCeilingCapped)
        assertEquals(bd("255635.14"), res27.maxEligiblePrincipal)
        assertTrue(res27.requiresCreditAssessment)

        // 3. 55 g -> V = 6,50,922.80; max loan = 5,00,000.00 (Tier 2, capped)
        val res55 = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("55"),
                ratePerGram = rate,
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = annualRate
            )
        )
        assertEquals(bd("650922.80"), res55.collateralValue)
        assertEquals(RbiLtvTier.TIER_2_80, res55.ltvTier)
        assertTrue(res55.isCeilingCapped)
        assertEquals(bd("500000.00"), res55.maxEligiblePrincipal)

        // 4. 60 g -> V = 7,10,097.60; max loan = 5,32,573.20 (Tier 3, 75%, not capped)
        val res60 = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("60"),
                ratePerGram = rate,
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = annualRate
            )
        )
        assertEquals(bd("710097.60"), res60.collateralValue)
        assertEquals(RbiLtvTier.TIER_3_75, res60.ltvTier)
        assertFalse(res60.isCeilingCapped)
        assertEquals(bd("532573.20"), res60.maxEligiblePrincipal)
    }

    @Test
    fun phase1Acceptance_bulletModeClampsTenureAndEnforcesMaturityTierLimit() {
        // 25 g Gold 22K @ 11,834.96, Bullet, 12 mo, 10.5% simple
        // V = 2,95,874.00 -> Tier 1 ceiling = 2,50,000.00 -> P = 2,50,000 / 1.105 = 2,26,244.34
        // Verify total repayable <= 85% of V (2,51,492.90) AND <= tier limit (2,50,000.00)
        val bullet = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("25"),
                ratePerGram = bd("11834.96"),
                repaymentMode = LoanRepaymentMode.BULLET_REPAYMENT,
                tenureMonths = 24, // must clamp to 12 months
                annualInterestPercent = bd("10.5")
            )
        )
        assertEquals(12, bullet.tenureMonths)
        assertEquals(bd("0.00"), bullet.monthlyEmi)
        assertEquals(RbiLtvTier.TIER_1_85, bullet.ltvTier)
        assertTrue(bullet.isCeilingCapped)
        assertEquals(bd("226244.34"), bullet.maxEligiblePrincipal)
        assertEquals(bd("23755.66"), bullet.totalInterest)
        assertEquals(bd("250000.00"), bullet.totalPayable)
        assertTrue(bullet.totalPayable <= bullet.tierLimitAmount)
        assertTrue(bullet.totalPayable <= bullet.collateralValue.multiply(bd("0.85")))
    }

    @Test
    fun phase1_emiTenureSupportsUpTo36MonthsAndQuantityLimitsEnforced() {
        val longEmi = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = bd("25"),
                ratePerGram = bd("11834.96"),
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 36,
                annualInterestPercent = bd("10.5")
            )
        )
        assertEquals(36, longEmi.tenureMonths)

        val goldCoinsCapped = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.COINS,
                purityCode = "24K",
                enteredWeightGrams = bd("60"),
                ratePerGram = bd("12000.00"),
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = bd("10.5")
            )
        )
        assertTrue(goldCoinsCapped.isWeightCapped)
        assertEquals(bd("50"), goldCoinsCapped.eligibleWeightGrams)

        val silverCoinsCapped = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.SILVER,
                form = LoanCollateralForm.COINS,
                purityCode = "999",
                enteredWeightGrams = bd("501"),
                ratePerGram = bd("150.00"),
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = bd("10.5")
            )
        )
        assertTrue(silverCoinsCapped.isWeightCapped)
        assertEquals(bd("500"), silverCoinsCapped.eligibleWeightGrams)
    }

    @Test
    fun phase1_inputValidationAndSafeZeroFallback() {
        assertEquals("12.345", LoanCalculator.sanitizeDecimalInput("12.3456", LoanCalculator.MAX_WEIGHT_DECIMALS))
        assertEquals("11834.96", LoanCalculator.sanitizeDecimalInput("11834.969", LoanCalculator.MAX_RATE_DECIMALS))

        val (emptyW, emptyWErr) = LoanCalculator.validateWeightInput("")
        assertNull(emptyW)
        assertEquals(LoanInputValidationError.WEIGHT_INVALID_OR_EMPTY, emptyWErr)

        val (zeroW, zeroWErr) = LoanCalculator.validateWeightInput("0.000")
        assertNull(zeroW)
        assertEquals(LoanInputValidationError.WEIGHT_NOT_POSITIVE, zeroWErr)

        val (okW, okWErr) = LoanCalculator.validateWeightInput("12.345")
        assertNotNull(okW)
        assertNull(okWErr)

        val (zeroR, zeroRErr) = LoanCalculator.validateRateInput("0")
        assertNull(zeroR)
        assertEquals(LoanInputValidationError.RATE_NOT_POSITIVE, zeroRErr)

        // Never crashes on zero/negative inputs
        val zeroResult = LoanCalculator.calculate(
            LoanCalculationInput(
                metal = MetalType.GOLD,
                form = LoanCollateralForm.ORNAMENTS,
                purityCode = "22K",
                enteredWeightGrams = BigDecimal.ZERO,
                ratePerGram = BigDecimal.ZERO,
                repaymentMode = LoanRepaymentMode.MONTHLY_EMI,
                tenureMonths = 12,
                annualInterestPercent = bd("10.5")
            )
        )
        assertEquals(bd("0.00"), zeroResult.maxEligiblePrincipal)
        assertEquals(bd("0.00"), zeroResult.monthlyEmi)
    }

    @Test
    fun phase1_viewModelExposesStateFlowAndHandlesInvalidInputsSafely() {
        val vm = LoanEstimatorViewModel()
        // 24K spot so 22K = 12,910.87 * 22 / 24 = 11,834.96
        vm.syncMarketData(gold24kPrice = 12_910.87, silver999Price = 165.0, currencyCode = "INR")

        val initial = vm.uiState.value
        assertEquals("25", initial.weightInput)
        assertEquals(bd("11834.96"), initial.result.ratePerGram)
        assertEquals("₹2,50,000.00", initial.heroEligibleFormatted)
        assertEquals("₹22,037.15", initial.primaryBreakdownFormatted)

        vm.onWeightInputChanged("")
        assertEquals(LoanInputValidationError.WEIGHT_INVALID_OR_EMPTY, vm.uiState.value.weightError)
        assertEquals(bd("0.00"), vm.uiState.value.result.maxEligiblePrincipal)

        vm.onWeightInputChanged("27.1234")
        assertEquals("27.123", vm.uiState.value.weightInput)
        assertNull(vm.uiState.value.weightError)

        vm.selectRepaymentMode(LoanRepaymentMode.BULLET_REPAYMENT)
        vm.onTenureChanged(24)
        assertEquals(12, vm.uiState.value.tenureMonths)
    }
}
