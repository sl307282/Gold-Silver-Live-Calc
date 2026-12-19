package com.goldsilver.livecalc.goals

import androidx.compose.runtime.Immutable
import com.goldsilver.livecalc.util.CurrencyConverter
import com.goldsilver.livecalc.util.CurrencyFormatter
import kotlinx.serialization.Serializable
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.pow

enum class GoalPurity(val karat: Int, val code: String) {
    GOLD_24K(24, "24K"),
    GOLD_22K(22, "22K"),
    GOLD_18K(18, "18K");

    fun liveRatePerGram(live24kPerGram: Double): Double {
        if (!live24kPerGram.isFinite() || live24kPerGram <= 0.0) return 0.0
        return live24kPerGram * (karat / 24.0)
    }

    companion object {
        fun fromCode(code: String): GoalPurity =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name == code } ?: GOLD_22K
    }
}

/**
 * Configurable annual gold price appreciation scenarios.
 * Keep annualGrowthRate values centralized here so they remain trivial to tune.
 */
enum class PriceScenario(val annualGrowthRate: Double, val percentLabel: String) {
    SLOW(0.05, "5%"),
    BASE(0.10, "10%"),
    FAST(0.15, "15%")
}

enum class GoalStatusKind {
    REACHED,
    ON_TRACK,
    SHORT
}

@Serializable
@Immutable
data class GoalContribution(
    val id: String,
    val timestampMillis: Long,
    /** In [currencyCode], like [ratePerGram]. */
    val amountInr: Double,
    val grams: Double,
    val ratePerGram: Double,
    val purity: GoalPurity = GoalPurity.GOLD_22K,
    val currencyCode: String = "INR"
)

@Serializable
@Immutable
data class GoldGoal(
    val id: String,
    val name: String,
    val targetGrams: Double,
    val purity: GoalPurity,
    val targetYear: Int,
    val targetMonth: Int,
    /** In [currencyCode]. */
    val plannedMonthlyRupees: Double,
    val contributions: List<GoalContribution> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val currencyCode: String = "INR"
) {
    val targetYearMonth: YearMonth
        get() = YearMonth.of(targetYear.coerceIn(2024, 2100), targetMonth.coerceIn(1, 12))

    val savedGrams: Double
        get() = contributions.sumOf { if (it.grams.isFinite() && it.grams > 0.0) it.grams else 0.0 }

    /**
     * The goal with its monthly plan expressed in [targetCurrency], ready to be evaluated against
     * rates in that currency. Contributions keep the currency they were paid in.
     */
    fun inCurrency(targetCurrency: String): GoldGoal {
        val target = CurrencyFormatter.normalizeDisplayCurrency(targetCurrency)
        if (target == currencyCode) return this
        return copy(
            plannedMonthlyRupees = CurrencyConverter.convertGoldAmount(plannedMonthlyRupees, currencyCode, target),
            currencyCode = target
        )
    }
}

@Immutable
data class ScenarioProjection(
    val scenario: PriceScenario,
    val monthsRemaining: Int,
    val gramsByTarget: Double,
    val requiredMonthlyRupees: Double,
    val reachedYearMonth: YearMonth?,
    val estRateAtTarget: Double,
    val cumulativeGramsSeries: List<Double>
) {
    fun monthsAfterTarget(targetMonth: YearMonth): Int? {
        val reached = reachedYearMonth ?: return null
        val diff = ChronoUnit.MONTHS.between(targetMonth, reached).toInt()
        return diff.takeIf { it > 0 }
    }
}

@Immutable
data class GoalEvaluation(
    val goal: GoldGoal,
    val livePurityRatePerGram: Double,
    val savedGrams: Double,
    val currentValueRupees: Double,
    val progressFraction: Float,
    val statusKind: GoalStatusKind,
    val shortfallGrams: Double,
    val scenarios: Map<PriceScenario, ScenarioProjection>
) {
    val baseScenario: ScenarioProjection
        get() = scenarios.getValue(PriceScenario.BASE)

    fun statusForScenario(scenario: PriceScenario): GoalStatusKind {
        if (goal.targetGrams > 0.0 && savedGrams >= goal.targetGrams - GoalProjectionEngine.EPSILON) {
            return GoalStatusKind.REACHED
        }
        val proj = scenarios.getValue(scenario)
        return if (proj.gramsByTarget >= goal.targetGrams - GoalProjectionEngine.EPSILON) {
            GoalStatusKind.ON_TRACK
        } else {
            GoalStatusKind.SHORT
        }
    }
}

object GoalProjectionEngine {

    const val MAX_SEARCH_YEARS = 50
    const val EPSILON = 1e-4

    fun rateAtMonth(
        rateToday: Double,
        monthIndex: Int,
        scenario: PriceScenario
    ): Double {
        if (!rateToday.isFinite() || rateToday <= 0.0) return 0.0
        val m = monthIndex.coerceAtLeast(0)
        return rateToday * (1.0 + scenario.annualGrowthRate).pow(m / 12.0)
    }

    fun projectScenario(
        targetGrams: Double,
        savedGrams: Double,
        livePurityRatePerGram: Double,
        plannedMonthlyRupees: Double,
        nowMonth: YearMonth,
        targetMonth: YearMonth,
        scenario: PriceScenario
    ): ScenarioProjection {
        val safeTarget = targetGrams.coerceAtLeast(0.0)
        val safeSaved = savedGrams.coerceAtLeast(0.0)
        val safeRate = if (livePurityRatePerGram.isFinite() && livePurityRatePerGram > 0.0) livePurityRatePerGram else 0.0
        val safeMonthly = if (plannedMonthlyRupees.isFinite() && plannedMonthlyRupees > 0.0) plannedMonthlyRupees else 0.0
        val months = ChronoUnit.MONTHS.between(nowMonth, targetMonth).toInt().coerceAtLeast(0)

        if (safeRate <= 0.0) {
            return ScenarioProjection(
                scenario = scenario,
                monthsRemaining = months,
                gramsByTarget = safeSaved,
                requiredMonthlyRupees = 0.0,
                reachedYearMonth = if (safeSaved >= safeTarget - EPSILON) nowMonth else null,
                estRateAtTarget = 0.0,
                cumulativeGramsSeries = List(months + 1) { safeSaved }
            )
        }

        val series = ArrayList<Double>(months + 1)
        var cumulative = safeSaved
        series.add(cumulative)

        var gramsPerRupeeSum = 0.0
        for (k in 0 until months) {
            val rateAtK = rateAtMonth(safeRate, k, scenario)
            if (rateAtK > 0.0) {
                gramsPerRupeeSum += 1.0 / rateAtK
                cumulative += safeMonthly / rateAtK
            }
            series.add(cumulative)
        }

        val remainingGrams = (safeTarget - safeSaved).coerceAtLeast(0.0)
        val requiredMonthly = when {
            remainingGrams <= EPSILON -> 0.0
            months <= 0 -> remainingGrams * safeRate
            gramsPerRupeeSum > 0.0 -> remainingGrams / gramsPerRupeeSum
            else -> 0.0
        }

        val reachedMonth: YearMonth? = when {
            safeTarget <= 0.0 || safeSaved >= safeTarget - EPSILON -> nowMonth
            safeMonthly <= 0.0 -> null
            else -> {
                val maxMonths = MAX_SEARCH_YEARS * 12
                var acc = safeSaved
                var found: YearMonth? = null
                for (k in 0 until maxMonths) {
                    val rateAtK = rateAtMonth(safeRate, k, scenario)
                    if (rateAtK > 0.0) {
                        acc += safeMonthly / rateAtK
                    }
                    if (acc >= safeTarget - EPSILON) {
                        found = nowMonth.plusMonths((k + 1).toLong())
                        break
                    }
                }
                found
            }
        }

        val estRateAtTarget = rateAtMonth(safeRate, months, scenario)

        return ScenarioProjection(
            scenario = scenario,
            monthsRemaining = months,
            gramsByTarget = cumulative,
            requiredMonthlyRupees = requiredMonthly,
            reachedYearMonth = reachedMonth,
            estRateAtTarget = estRateAtTarget,
            cumulativeGramsSeries = series
        )
    }

    fun evaluateGoal(
        goal: GoldGoal,
        live24kPerGram: Double,
        nowMonth: YearMonth = YearMonth.now(),
        purityRates: Map<GoalPurity, Double>? = null
    ): GoalEvaluation {
        val purityRate = purityRates?.get(goal.purity)?.takeIf { it.isFinite() && it > 0.0 }
            ?: goal.purity.liveRatePerGram(live24kPerGram)
        val saved = goal.savedGrams
        val currentValue = if (purityRate > 0.0) saved * purityRate else 0.0
        val targetMonth = goal.targetYearMonth

        val scenariosMap = PriceScenario.entries.associateWith { scenario ->
            projectScenario(
                targetGrams = goal.targetGrams,
                savedGrams = saved,
                livePurityRatePerGram = purityRate,
                plannedMonthlyRupees = goal.plannedMonthlyRupees,
                nowMonth = nowMonth,
                targetMonth = targetMonth,
                scenario = scenario
            )
        }

        val base = scenariosMap.getValue(PriceScenario.BASE)
        val progress = if (goal.targetGrams > 0.0) {
            (saved / goal.targetGrams).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val status = when {
            goal.targetGrams > 0.0 && saved >= goal.targetGrams - EPSILON -> GoalStatusKind.REACHED
            base.gramsByTarget >= goal.targetGrams - EPSILON -> GoalStatusKind.ON_TRACK
            else -> GoalStatusKind.SHORT
        }
        val shortfall = if (status == GoalStatusKind.SHORT) {
            (goal.targetGrams - base.gramsByTarget).coerceAtLeast(0.0)
        } else {
            0.0
        }

        return GoalEvaluation(
            goal = goal,
            livePurityRatePerGram = purityRate,
            savedGrams = saved,
            currentValueRupees = currentValue,
            progressFraction = progress,
            statusKind = status,
            shortfallGrams = shortfall,
            scenarios = scenariosMap
        )
    }

    fun requiredMonthlyForBase(
        targetGrams: Double,
        savedGrams: Double,
        purity: GoalPurity,
        live24kPerGram: Double,
        targetMonth: YearMonth,
        nowMonth: YearMonth = YearMonth.now(),
        explicitPurityRate: Double? = null
    ): Double {
        val rate = explicitPurityRate?.takeIf { it.isFinite() && it > 0.0 }
            ?: purity.liveRatePerGram(live24kPerGram)
        return projectScenario(
            targetGrams = targetGrams,
            savedGrams = savedGrams,
            livePurityRatePerGram = rate,
            plannedMonthlyRupees = 0.0,
            nowMonth = nowMonth,
            targetMonth = targetMonth,
            scenario = PriceScenario.BASE
        ).requiredMonthlyRupees
    }

    fun formatRupeesIn(amount: Double): String = GoalFormatters.formatMoney(amount, "INR")
}
