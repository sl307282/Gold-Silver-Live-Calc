package com.goldsilver.livecalc

import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.data.repository.PriceRepository
import com.goldsilver.livecalc.data.repository.RawMarketRates
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.PriceScenario
import com.goldsilver.livecalc.schemes.ComparisonSettings
import com.goldsilver.livecalc.schemes.JewellerScheme
import com.goldsilver.livecalc.schemes.SchemeDraft
import com.goldsilver.livecalc.schemes.SchemeEngine
import com.goldsilver.livecalc.schemes.SchemePayment
import com.goldsilver.livecalc.schemes.SchemeStatus
import com.goldsilver.livecalc.schemes.SchemeTerms
import com.goldsilver.livecalc.schemes.SchemeType
import com.goldsilver.livecalc.schemes.rateFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.math.pow

class SchemeEngineTest {

    private val start = LocalDate.of(2026, 1, 31)

    private fun terms(
        type: SchemeType = SchemeType.CASH_BONUS,
        bonus: Double = 100.0,
        making: Double = 12.0,
        makingDiscount: Double = 0.0,
        monthly: Double = 5_000.0,
        instalments: Int = 11,
        joined: Boolean = true
    ) = SchemeTerms(
        "Test", type, monthly, instalments, bonus, making, makingDiscount, GoalPurity.GOLD_22K, start, joined
    )

    private fun scheme(terms: SchemeTerms, vararg paid: Int, rate: Double = 10_000.0) = JewellerScheme(
        id = "s",
        terms = terms,
        payments = paid.map {
            SchemePayment("p$it", it, terms.dueDate(it), terms.monthlyInr, rate, terms.monthlyInr / rate)
        },
        createdAtMillis = 0L
    )

    @Test
    fun dueDates_clampToMonthEndWithoutDrifting() {
        val t = terms()
        assertEquals(LocalDate.of(2026, 2, 28), t.dueDate(2))
        assertEquals(LocalDate.of(2026, 3, 31), t.dueDate(3))
        assertEquals(LocalDate.of(2026, 12, 31), t.maturityDate)
    }

    @Test
    fun status_isOverdueOnlyAfterTheDueDate() {
        val s = scheme(terms(), 1)
        assertEquals(SchemeStatus.ON_TRACK, SchemeEngine.progress(s, 10_000.0, LocalDate.of(2026, 2, 28)).status)
        val late = SchemeEngine.progress(s, 10_000.0, LocalDate.of(2026, 4, 1))
        assertEquals(SchemeStatus.BEHIND, late.status)
        assertEquals(2, late.overdueCount)
        assertEquals(2, late.nextInstalment)
    }

    @Test
    fun status_coversConsideringAndCompleted() {
        val considering = SchemeEngine.progress(scheme(terms(joined = false)), 10_000.0, start.plusYears(1))
        assertEquals(SchemeStatus.CONSIDERING, considering.status)
        val done = SchemeEngine.progress(scheme(terms(), *(1..11).toList().toIntArray()), 10_000.0, start.plusYears(1))
        assertEquals(SchemeStatus.COMPLETED, done.status)
        assertNull(done.nextInstalment)
    }

    @Test
    fun deletedMiddlePayment_becomesTheNextInstalment() {
        val progress = SchemeEngine.progress(scheme(terms(), 1, 3), 10_000.0, start)
        assertEquals(2, progress.nextInstalment)
        assertEquals(2, progress.paidCount)
    }

    @Test
    fun cashScheme_expectedValueIsAllInstalmentsPlusBonus() {
        val progress = SchemeEngine.progress(scheme(terms(), 1, 2), 10_000.0, start)
        assertEquals(10_000.0, progress.paidInr, 0.001)
        assertEquals(60_000.0, progress.expectedValueInr, 0.001)
        assertEquals(0.0, progress.expectedGrams, 0.0)
    }

    @Test
    fun goldScheme_completedKeepsTheGramsActuallyBought() {
        val t = terms(type = SchemeType.GOLD_WEIGHT, bonus = 0.0, instalments = 2)
        val progress = SchemeEngine.progress(scheme(t, 1, 2, rate = 8_000.0), 10_000.0, start.plusYears(1))
        assertEquals(1.25, progress.savedGrams, 1e-9)
        assertEquals(1.25, progress.expectedGrams, 1e-9)
        assertEquals(12_500.0, progress.expectedValueInr, 1e-6)
    }

    @Test
    fun compare_cashSchemeMatchesHandCalculation() {
        val result = SchemeEngine.compare(terms(instalments = 2), 10_000.0, PriceScenario.BASE)
        val rate1 = 10_000.0 * 1.1.pow(1 / 12.0)
        val rate2 = 10_000.0 * 1.1.pow(2 / 12.0)
        assertEquals(15_000.0 / (rate2 * 1.12 * 1.03), result.schemeJewelleryGrams, 1e-9)
        val cash = 5_000.0 * 1.065.pow(2 / 12.0) + 5_000.0 * 1.065.pow(1 / 12.0)
        assertEquals(cash - 10_000.0, result.cashInterestInr, 1e-9)
        assertEquals(cash / (rate2 * 1.12 * 1.03), result.cashJewelleryGrams, 1e-9)
        val bought = (5_000.0 / 10_000.0 + 5_000.0 / rate1) / 1.03
        assertEquals(bought / (1.12 * 1.03), result.monthlyJewelleryGrams, 1e-9)
    }

    @Test
    fun verdict_isMeasuredAgainstSavingCash() {
        PriceScenario.entries.forEach { scenario ->
            val noInterest = ComparisonSettings(bankRatePercent = 0.0)
            val plain = SchemeEngine.compare(terms(bonus = 0.0), 10_000.0, scenario, noInterest)
            assertEquals(0.0, plain.benefitPercent, 1e-9)
            val oneMonthFree = SchemeEngine.compare(terms(), 10_000.0, scenario, noInterest)
            assertEquals(100.0 / 11, oneMonthFree.benefitPercent, 1e-9)
        }
    }

    @Test
    fun bankRate_onlyChangesTheCashOption() {
        val low = SchemeEngine.compare(terms(), 10_000.0, PriceScenario.BASE, ComparisonSettings(bankRatePercent = 3.0))
        val high = SchemeEngine.compare(terms(), 10_000.0, PriceScenario.BASE, ComparisonSettings(bankRatePercent = 9.0))
        assertTrue(high.cashJewelleryGrams > low.cashJewelleryGrams)
        assertTrue(high.benefitPercent < low.benefitPercent)
        assertEquals(low.schemeJewelleryGrams, high.schemeJewelleryGrams, 0.0)
        assertEquals(low.monthlyJewelleryGrams, high.monthlyJewelleryGrams, 0.0)
    }

    @Test
    fun exchangeGst_onlyChangesTheMonthlyOption() {
        val full = SchemeEngine.compare(terms(), 10_000.0, PriceScenario.BASE)
        val none = SchemeEngine.compare(terms(), 10_000.0, PriceScenario.BASE, ComparisonSettings(exchangeGstPercent = 0.0))
        assertEquals(full.monthlyJewelleryGrams * 1.03, none.monthlyJewelleryGrams, 1e-9)
        assertEquals(full.cashJewelleryGrams, none.cashJewelleryGrams, 0.0)
        assertEquals(full.benefitPercent, none.benefitPercent, 0.0)
    }

    @Test
    fun defaults_areTheAgreedRates() {
        assertEquals(6.5, ComparisonSettings().bankRatePercent, 0.0)
        assertEquals(3.0, ComparisonSettings().exchangeGstPercent, 0.0)
    }

    @Test
    fun goldPrice_affectsGoldSchemesButNotTheCashSchemeVerdict() {
        fun benefit(type: SchemeType, scenario: PriceScenario) =
            SchemeEngine.compare(terms(type = type), 10_000.0, scenario).benefitPercent
        // Both the cash scheme and bank savings hold rupees, so the price change cancels out.
        assertEquals(
            benefit(SchemeType.CASH_BONUS, PriceScenario.SLOW), benefit(SchemeType.CASH_BONUS, PriceScenario.FAST), 1e-9
        )
        assertTrue(benefit(SchemeType.GOLD_WEIGHT, PriceScenario.FAST) > benefit(SchemeType.GOLD_WEIGHT, PriceScenario.SLOW))
    }

    @Test
    fun compare_rankingIgnoresSchemeSizeAndRewardsMakingDiscount() {
        val small = SchemeEngine.compare(terms(monthly = 1_000.0), 10_000.0, PriceScenario.BASE)
        val large = SchemeEngine.compare(terms(monthly = 50_000.0), 10_000.0, PriceScenario.BASE)
        assertEquals(small.benefitPercent, large.benefitPercent, 1e-9)
        val discounted = SchemeEngine.compare(terms(makingDiscount = 100.0), 10_000.0, PriceScenario.BASE)
        assertEquals(0.0, discounted.schemeMakingPercent, 0.0)
        assertTrue(discounted.benefitPercent > small.benefitPercent)
    }

    @Test
    fun missingRate_neverProducesNaN() {
        val result = SchemeEngine.compare(terms(), 0.0, PriceScenario.BASE)
        assertEquals(0.0, result.benefitPercent, 0.0)
        val t = terms(type = SchemeType.GOLD_WEIGHT)
        assertTrue(SchemeEngine.progress(scheme(t), 0.0, start).expectedValueInr.isFinite())
    }

    @Test
    fun draft_validatesRangesAndProtectsRecordedInstalments() {
        val draft = SchemeDraft(name = " Shop ", monthly = "5000", startDate = start)
        assertEquals("Shop", draft.toTerms(2)?.name)
        assertNull(draft.copy(name = " ").toTerms(2))
        assertNull(draft.copy(monthly = "0").toTerms(2))
        assertNull(draft.copy(instalments = "37").toTerms(2))
        assertNull(draft.copy(instalments = "4").toTerms(5))
        assertNull(draft.copy(makingDiscount = "101").toTerms(2))
        assertEquals(0.0, draft.copy(bonus = "").toTerms(2)!!.bonusPercent, 0.0)
        val terms = draft.toTerms(2)
        assertNotNull(terms)
        assertEquals(terms, SchemeDraft.from(terms!!).toTerms(2))
    }

    @Test
    fun monthlyInstalment_isLimitedTo100RupeesThrough10Lakh() {
        val draft = SchemeDraft(name = "Shop", startDate = start)
        fun canSave(monthly: String) = draft.copy(monthly = monthly).toTerms(2) != null
        assertEquals(
            listOf(false, false, true, true, false, false),
            listOf("", "99", "100", "1000000", "1000001", "999999999").map(::canSave)
        )
    }

    @Test
    fun rateFor_matchesTheSchemePurity() {
        val raw = RawMarketRates(
            inrRate = RateEntity(
                currency = "INR", timestamp = 1L, goldPrice24k = 12_000.0, goldPrice22k = 11_000.0,
                goldPrice18k = 9_000.0, goldPrice14k = 7_000.0, silverPrice = 150.0
            )
        )
        val prices = PriceRepository.deriveDisplayPrices(raw, "INR")
        assertEquals(12_000.0, prices.rateFor(GoalPurity.GOLD_24K), 0.0)
        assertEquals(11_000.0, prices.rateFor(GoalPurity.GOLD_22K), 0.0)
        assertEquals(9_000.0, prices.rateFor(GoalPurity.GOLD_18K), 0.0)
    }
}
