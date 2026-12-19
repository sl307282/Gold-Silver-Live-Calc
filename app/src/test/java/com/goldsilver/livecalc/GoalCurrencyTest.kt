package com.goldsilver.livecalc

import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.goals.GoalContribution
import com.goldsilver.livecalc.goals.GoalEvaluation
import com.goldsilver.livecalc.goals.GoalFormatters
import com.goldsilver.livecalc.goals.GoalProjectionEngine
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.GoldGoal
import com.goldsilver.livecalc.util.CurrencyConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import java.time.YearMonth

class GoalCurrencyTest {

    private val rates24k = mapOf("INR" to 12_000.0, "AED" to 400.0, "USD" to 120.0)
    private val now = YearMonth.of(2026, 1)

    private val goal = GoldGoal(
        id = "g",
        name = "Wedding",
        targetGrams = 24.0,
        purity = GoalPurity.GOLD_24K,
        targetYear = 2028,
        targetMonth = 1,
        plannedMonthlyRupees = 12_000.0,
        contributions = listOf(GoalContribution("c", 1L, 24_000.0, 2.0, 12_000.0, GoalPurity.GOLD_24K)),
        createdAtMillis = 1L
    )

    @Before
    fun setRates() {
        rates24k.forEach { (currency, rate) ->
            CurrencyConverter.registerRate(
                RateEntity(
                    timestamp = 1L, goldPrice24k = rate, goldPrice22k = rate, goldPrice18k = rate,
                    goldPrice14k = rate, silverPrice = rate / 100, currency = currency
                )
            )
        }
    }

    private fun evaluateIn(currency: String): GoalEvaluation =
        GoalProjectionEngine.evaluateGoal(goal.inCurrency(currency), rates24k.getValue(currency), now)

    @Test
    fun switchingCurrency_convertsMoneyButNotGoldOrStatus() {
        val inr = evaluateIn("INR")
        val aed = evaluateIn("AED")
        val usd = evaluateIn("USD")

        assertEquals(400.0, aed.goal.plannedMonthlyRupees, 0.001)
        assertEquals(120.0, usd.goal.plannedMonthlyRupees, 0.001)
        assertEquals(24_000.0, inr.currentValueRupees, 0.001)
        assertEquals(800.0, aed.currentValueRupees, 0.001)
        listOf(aed, usd).forEach {
            assertEquals(inr.statusKind, it.statusKind)
            assertEquals(inr.baseScenario.gramsByTarget, it.baseScenario.gramsByTarget, 1e-6)
            assertEquals(inr.baseScenario.reachedYearMonth, it.baseScenario.reachedYearMonth)
        }
        assertEquals(
            inr.baseScenario.requiredMonthlyRupees / 30.0, aed.baseScenario.requiredMonthlyRupees, 1e-6
        )
    }

    @Test
    fun planTypedInAed_staysExactlyAsTypedInAed() {
        val aedGoal = goal.copy(plannedMonthlyRupees = 500.0, currencyCode = "AED")
        assertSame(aedGoal, aedGoal.inCurrency("AED"))
        assertEquals(15_000.0, aedGoal.inCurrency("INR").plannedMonthlyRupees, 0.001)
    }

    @Test
    fun history_keepsTheCurrencyItWasPaidIn() {
        val paid = goal.inCurrency("AED").contributions.single()
        assertEquals("INR", paid.currencyCode)
        assertEquals(24_000.0, paid.amountInr, 0.0)
    }

    @Test
    fun amounts_areLabelledWithTheirOwnCurrency() {
        assertEquals("₹1,31,600", GoalFormatters.formatMoney(131_600.0, "INR"))
        assertEquals("AED 131,600", GoalFormatters.formatMoney(131_600.0, "AED"))
        assertEquals("AED 419.48/g", GoalFormatters.formatRate(419.476, "AED"))
        assertEquals("AED 419/g", GoalFormatters.formatWholeRate(419.476, "AED"))
        assertEquals("$124.61/g", GoalFormatters.formatRate(124.61, "USD"))
        assertEquals("AED", GoalFormatters.currencyLabel("AED"))
    }

    @Test
    fun suggestedMonthly_usesAStepThatFitsTheCurrency() {
        assertEquals(13_200L, GoalFormatters.suggestedMonthly(13_101.0, "INR"))
        assertEquals(100L, GoalFormatters.suggestedMonthly(0.0, "INR"))
        assertEquals(440L, GoalFormatters.suggestedMonthly(431.0, "AED"))
        assertEquals(10L, GoalFormatters.suggestedMonthly(0.0, "USD"))
    }
}
