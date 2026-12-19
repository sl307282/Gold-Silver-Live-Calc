package com.goldsilver.livecalc

import com.goldsilver.livecalc.goals.GoalContribution
import com.goldsilver.livecalc.goals.GoalFormatters
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.GoalStatusKind
import com.goldsilver.livecalc.goals.GoalProjectionEngine
import com.goldsilver.livecalc.goals.GoldGoal
import com.goldsilver.livecalc.goals.PriceScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth
import kotlin.math.abs

class GoalProjectionEngineTest {

    @Test
    fun benchmark_50g24kAt12612Over48MonthsBase10PercentRequiresAbout15700PerMonth() {
        val now = YearMonth.of(2026, 12)
        val target = now.plusMonths(48)

        val base = GoalProjectionEngine.projectScenario(
            targetGrams = 50.0,
            savedGrams = 0.0,
            livePurityRatePerGram = 12612.0,
            plannedMonthlyRupees = 15738.0,
            nowMonth = now,
            targetMonth = target,
            scenario = PriceScenario.BASE
        )

        // ~₹15,738/mo -> within ₹15,600..₹15,850 (~₹15,700/mo)
        assertTrue(
            "Expected required ~₹15,700/mo, got ${base.requiredMonthlyRupees}",
            abs(base.requiredMonthlyRupees - 15738.0) < 50.0
        )
        // Cumulative series starts at 0g (before month 0) and has 48 monthly steps -> 49 entries
        assertEquals(49, base.cumulativeGramsSeries.size)
        assertEquals(0.0, base.cumulativeGramsSeries.first(), 1e-6)
        assertEquals(base.gramsByTarget, base.cumulativeGramsSeries.last(), 1e-6)
        // Buying requiredMonthly reaches ~50g right at target month (48 months)
        assertEquals(target, base.reachedYearMonth)
        // Slow < Base required monthly < Fast
        val slow = GoalProjectionEngine.projectScenario(
            targetGrams = 50.0,
            savedGrams = 0.0,
            livePurityRatePerGram = 12612.0,
            plannedMonthlyRupees = 15738.0,
            nowMonth = now,
            targetMonth = target,
            scenario = PriceScenario.SLOW
        )
        val fast = GoalProjectionEngine.projectScenario(
            targetGrams = 50.0,
            savedGrams = 0.0,
            livePurityRatePerGram = 12612.0,
            plannedMonthlyRupees = 15738.0,
            nowMonth = now,
            targetMonth = target,
            scenario = PriceScenario.FAST
        )
        assertTrue(slow.requiredMonthlyRupees < base.requiredMonthlyRupees)
        assertTrue(base.requiredMonthlyRupees < fast.requiredMonthlyRupees)
        assertTrue(slow.gramsByTarget > base.gramsByTarget)
        assertTrue(base.gramsByTarget > fast.gramsByTarget)
    }

    @Test
    fun purityScaling_andIndianRupeeFormatting_workAccurately() {
        assertEquals(12000.0, GoalPurity.GOLD_24K.liveRatePerGram(12000.0), 1e-6)
        assertEquals(11000.0, GoalPurity.GOLD_22K.liveRatePerGram(12000.0), 1e-6)
        assertEquals(9000.0, GoalPurity.GOLD_18K.liveRatePerGram(12000.0), 1e-6)
        assertEquals(0.0, GoalPurity.GOLD_22K.liveRatePerGram(0.0), 1e-6)

        assertEquals("₹1,15,612", GoalProjectionEngine.formatRupeesIn(115612.4))
        assertEquals("₹5,000", GoalProjectionEngine.formatRupeesIn(5000.0))
    }

    @Test
    fun evaluation_statusTransitions_reachedOnTrackAndShort() {
        val now = YearMonth.of(2026, 12)
        val target = now.plusMonths(24)

        val shortGoal = GoldGoal(
            id = "g1",
            name = "Wedding",
            targetGrams = 50.0,
            purity = GoalPurity.GOLD_22K,
            targetYear = target.year,
            targetMonth = target.monthValue,
            plannedMonthlyRupees = 5000.0
        )
        val shortEval = GoalProjectionEngine.evaluateGoal(shortGoal, live24kPerGram = 12000.0, nowMonth = now)
        assertEquals(GoalStatusKind.SHORT, shortEval.statusKind)
        assertTrue(shortEval.shortfallGrams > 0.0)
        assertNotNull(shortEval.baseScenario.reachedYearMonth)

        val reachedGoal = shortGoal.copy(
            contributions = listOf(
                GoalContribution("c1", 1000L, 550000.0, 50.0, 11000.0)
            )
        )
        val reachedEval = GoalProjectionEngine.evaluateGoal(reachedGoal, live24kPerGram = 12000.0, nowMonth = now)
        assertEquals(GoalStatusKind.REACHED, reachedEval.statusKind)
        assertEquals(1f, reachedEval.progressFraction, 1e-4f)
        assertEquals(550000.0, reachedEval.currentValueRupees, 1.0)

        // Tiny ₹10/mo against 500g target won't finish within 50-year horizon -> reachedYearMonth == null
        val unreachable = GoalProjectionEngine.projectScenario(
            targetGrams = 500.0,
            savedGrams = 0.0,
            livePurityRatePerGram = 12000.0,
            plannedMonthlyRupees = 10.0,
            nowMonth = now,
            targetMonth = target,
            scenario = PriceScenario.FAST
        )
        assertNull(unreachable.reachedYearMonth)
    }

    @Test
    fun benchmark_10g24kAt12647Over5MonthsAt13200PerMonth_matchesExpectedRatesAndGrams() {
        val now = YearMonth.of(2026, 12)
        val target = now.plusMonths(5)
        val goal = GoldGoal(
            id = "part_e",
            name = "Gold Coin",
            targetGrams = 10.0,
            purity = GoalPurity.GOLD_24K,
            targetYear = target.year,
            targetMonth = target.monthValue,
            plannedMonthlyRupees = 13200.0
        )

        val eval = GoalProjectionEngine.evaluateGoal(goal, live24kPerGram = 12647.0, nowMonth = now)
        val slow = eval.scenarios.getValue(PriceScenario.SLOW)
        val base = eval.scenarios.getValue(PriceScenario.BASE)
        val fast = eval.scenarios.getValue(PriceScenario.FAST)

        assertEquals(12907.0, slow.estRateAtTarget, 2.0)
        assertEquals(13160.0, base.estRateAtTarget, 2.0)
        assertEquals(13405.0, fast.estRateAtTarget, 2.0)

        assertTrue("Slow projected=${slow.gramsByTarget}", slow.gramsByTarget in 5.10..5.20)
        assertTrue("Base projected=${base.gramsByTarget}", base.gramsByTarget in 5.10..5.20)
        assertTrue("Fast projected=${fast.gramsByTarget}", fast.gramsByTarget in 5.05..5.20)

        // Required monthly makes projected grams reach target (10 g) at target month
        val reachCheck = GoalProjectionEngine.projectScenario(
            targetGrams = 10.0,
            savedGrams = 0.0,
            livePurityRatePerGram = 12647.0,
            plannedMonthlyRupees = base.requiredMonthlyRupees,
            nowMonth = now,
            targetMonth = target,
            scenario = PriceScenario.BASE
        )
        assertEquals(10.0, reachCheck.gramsByTarget, 1e-4)
        assertEquals(target, reachCheck.reachedYearMonth)
    }

    @Test
    fun goalFormatters_andPerPurityRates_areConsistent() {
        assertEquals("0.00 g", GoalFormatters.formatGrams(0.0))
        assertEquals("5.14 g", GoalFormatters.formatGrams(5.1367))
        assertEquals("10 g", GoalFormatters.formatTargetGrams(10.0))
        assertEquals("₹1,31,600", GoalFormatters.formatMoney(131599.6, "INR"))
        assertEquals("₹13,160/g", GoalFormatters.formatRate(13159.6, "INR"))
        assertEquals(13200L, GoalFormatters.roundUpToNearestHundred(13101.0))

        val goal22k = GoldGoal(
            id = "p22",
            name = "Bangles",
            targetGrams = 10.0,
            purity = GoalPurity.GOLD_22K,
            targetYear = 2027,
            targetMonth = 12,
            plannedMonthlyRupees = 10000.0
        )
        val rates = mapOf(
            GoalPurity.GOLD_24K to 12647.0,
            GoalPurity.GOLD_22K to 11593.0,
            GoalPurity.GOLD_18K to 9485.0
        )
        val eval = GoalProjectionEngine.evaluateGoal(goal22k, live24kPerGram = 12647.0, nowMonth = YearMonth.of(2026, 12), purityRates = rates)
        assertEquals(11593.0, eval.livePurityRatePerGram, 1e-6)
        assertEquals(11593.0, eval.baseScenario.estRateAtTarget / 1.10, 1.0)
    }
}
