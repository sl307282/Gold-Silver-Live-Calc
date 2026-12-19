package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.ComparisonWinner
import com.goldsilver.livecalc.util.PhysicalDigitalComparisonInput
import com.goldsilver.livecalc.util.PhysicalDigitalGoldEngine
import com.goldsilver.livecalc.util.PhysicalGoldOption
import com.goldsilver.livecalc.util.buildInsight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PhysicalDigitalGoldEngineTest {

    @Test
    fun jewellery22k_digitalGoldWinsBothUpfrontAndExit() {
        val result = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.JEWELLERY_22K,
                physicalMakingChargePercent = BigDecimal("12"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("3"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal.ZERO,
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )

        assertTrue(result.isValid)
        assertEquals(ComparisonWinner.DIGITAL, result.upfrontWinner)
        assertEquals(ComparisonWinner.DIGITAL, result.exitWinner)
        assertTrue(result.upfrontSavingsAmount > BigDecimal("7000"))
        assertTrue(result.exitAdvantageAmount > BigDecimal("15000"))
        assertTrue(result.exitAdvantagePercent > BigDecimal.ZERO)

        // Exact cash budget reconciliation on both cards (zero locker fee)
        val physicalSum = result.physical.metalValue +
            result.physical.upfrontMakingCharge +
            result.physical.gstAmount
        assertEquals(0, BigDecimal("100000.00").compareTo(physicalSum))
        assertEquals(0, BigDecimal("100000.00").compareTo(result.physical.totalCashPaid))

        val digitalSum = result.digital.metalValue +
            result.digital.upfrontSpreadCost +
            result.digital.gstAmount
        assertEquals(0, BigDecimal("100000.00").compareTo(digitalSum))
        assertEquals(0, BigDecimal("100000.00").compareTo(result.digital.totalCashPaid))

        // 22K pure gold content is lower than gross physical weight (22/24 ratio)
        assertTrue(result.physical.pureGoldGrams < result.physical.grossWeightGrams)
        assertTrue(result.digital.netGoldGrams > result.physical.pureGoldGrams)
    }

    @Test
    fun coin24kLowMaking_beatsDigitalOverMultiYearWhenVaultFeeApplies() {
        val shortTerm = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("9500"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("2"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("2"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal("0.6"),
                holdingPeriodYears = 1,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        assertEquals(ComparisonWinner.PHYSICAL, shortTerm.upfrontWinner)
        assertEquals(ComparisonWinner.DIGITAL, shortTerm.exitWinner)

        val longTerm = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("9500"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("2"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("2"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal("0.6"),
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        assertEquals(ComparisonWinner.PHYSICAL, longTerm.exitWinner)
        assertTrue(longTerm.digital.cumulativeVaultFee > BigDecimal.ZERO)
        assertTrue(longTerm.digital.netSellValue < longTerm.digital.projectedExitValue)
    }

    @Test
    fun physicalLockerFee_addsToTotalCashPaidAndReducesNetWealth() {
        val withoutLocker = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("0"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("2"),
                holdingPeriodYears = 10,
                expectedAnnualReturnPercent = BigDecimal("9")
            )
        )
        val withLocker = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("0"),
                physicalAnnualLockerFee = BigDecimal("2500"),
                physicalResaleDeductionPercent = BigDecimal("2"),
                holdingPeriodYears = 10,
                expectedAnnualReturnPercent = BigDecimal("9")
            )
        )

        assertEquals(0, BigDecimal("25000.00").compareTo(withLocker.physical.cumulativeLockerFee))
        assertEquals(0, BigDecimal("125000.00").compareTo(withLocker.physical.totalCashPaid))
        assertEquals(
            0,
            withoutLocker.physical.netWealthAfterAllCosts.subtract(BigDecimal("25000.00"))
                .compareTo(withLocker.physical.netWealthAfterAllCosts)
        )
        assertEquals(ComparisonWinner.DIGITAL, withLocker.exitWinner)
    }

    @Test
    fun zeroAndEmptyGuards_neverThrowOrProduceNonZeroGarbage() {
        val zeroRate = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal.ZERO
            )
        )
        assertFalse(zeroRate.isValid)
        assertEquals(ComparisonWinner.NONE, zeroRate.exitWinner)
        assertEquals(0, BigDecimal.ZERO.compareTo(zeroRate.physical.grossWeightGrams))
        assertEquals(0, BigDecimal.ZERO.compareTo(zeroRate.digital.netGoldGrams))

        val zeroAmount = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal.ZERO,
                live24kRatePerGram = BigDecimal("9500")
            )
        )
        assertFalse(zeroAmount.isValid)
        assertEquals(ComparisonWinner.NONE, zeroAmount.upfrontWinner)
        assertEquals(0, BigDecimal.ZERO.compareTo(zeroAmount.physical.netResaleValue))
        assertEquals(0, BigDecimal.ZERO.compareTo(zeroAmount.digital.netSellValue))

        val negativeAmount = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("-5000"),
                live24kRatePerGram = BigDecimal("9500")
            )
        )
        assertFalse(negativeAmount.isValid)

        val zeroYears = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("50000"),
                live24kRatePerGram = BigDecimal("9500"),
                holdingPeriodYears = 0,
                digitalAnnualVaultFeePercent = BigDecimal("1")
            )
        )
        assertTrue(zeroYears.isValid)
        assertEquals(0, zeroYears.physical.metalValue.compareTo(zeroYears.physical.projectedExitValue))
        assertEquals(0, zeroYears.digital.metalValue.compareTo(zeroYears.digital.netSellValue))
        assertEquals("", buildInsight(zeroRate))
    }

    @Test
    fun buildInsight_caseA_physicalMoreGramsButLowerNetValue() {
        val result = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("2"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("2"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal.ZERO,
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        // Physical has more net grams (9.517 vs 9.425 -> +0.092 g) but lower exit wealth due to 2% resale deduction
        assertTrue(result.physical.pureGoldGrams > result.digital.netGoldGrams)
        assertTrue(result.digital.netSellValue > result.physical.netWealthAfterAllCosts)

        val insight = buildInsight(result)
        assertEquals(
            "You get 0.092 g more gold physically, but lose ₹2,929 at resale.",
            insight
        )
    }

    @Test
    fun buildInsight_caseB_digitalMoreGramsAndHigherValue() {
        val result = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.JEWELLERY_22K,
                physicalMakingChargePercent = BigDecimal("12"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("3"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal.ZERO,
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        assertTrue(result.digital.netGoldGrams > result.physical.pureGoldGrams)
        assertTrue(result.digital.netSellValue > result.physical.netWealthAfterAllCosts)

        val insight = buildInsight(result)
        assertTrue(insight.startsWith("Digital gives "))
        assertTrue(insight.contains(" g more gold and ₹"))
        assertTrue(insight.endsWith(" more at exit."))
    }

    @Test
    fun buildInsight_caseC_physicalMoreGramsAndHigherValue() {
        val result = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("200000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("1"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("1"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal("0.5"),
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        assertTrue(result.physical.pureGoldGrams > result.digital.netGoldGrams)
        assertTrue(result.physical.netWealthAfterAllCosts > result.digital.netSellValue)

        val insight = buildInsight(result)
        assertTrue(insight.startsWith("Physical gives "))
        assertTrue(insight.contains(" g more gold and ₹"))
        assertTrue(insight.endsWith(" more at exit."))
    }

    @Test
    fun buildInsight_caseD_resultsWithinHundredRupeesIsPracticalTie() {
        // 3% making == 3% spread, 0% resale, 0 locker/vault -> exact tie (0 diff, well within ₹100)
        val exactTie = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("100000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("3"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal.ZERO,
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal.ZERO,
                holdingPeriodYears = 5,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        assertEquals(
            "It's practically a tie — choose based on convenience and safety.",
            buildInsight(exactTie)
        )

        // Small non-zero difference within ₹100 threshold (2% making + 1% resale vs 3% spread over 1 yr on 10,000 -> ~₹10 diff)
        val closeResults = PhysicalDigitalGoldEngine.compare(
            PhysicalDigitalComparisonInput(
                investmentAmount = BigDecimal("10000"),
                live24kRatePerGram = BigDecimal("10000"),
                physicalOption = PhysicalGoldOption.COIN_BAR_24K,
                physicalMakingChargePercent = BigDecimal("2"),
                physicalAnnualLockerFee = BigDecimal.ZERO,
                physicalResaleDeductionPercent = BigDecimal("1"),
                digitalBuySellSpreadPercent = BigDecimal("3"),
                digitalAnnualVaultFeePercent = BigDecimal.ZERO,
                holdingPeriodYears = 1,
                expectedAnnualReturnPercent = BigDecimal("9"),
                gstPercent = BigDecimal("3")
            )
        )
        val wealthDiff = closeResults.digital.netSellValue
            .subtract(closeResults.physical.netWealthAfterAllCosts)
            .abs()
        assertTrue(wealthDiff > BigDecimal.ZERO && wealthDiff <= BigDecimal("100.00"))
        assertEquals(
            "It's practically a tie — choose based on convenience and safety.",
            buildInsight(closeResults)
        )
    }
}
