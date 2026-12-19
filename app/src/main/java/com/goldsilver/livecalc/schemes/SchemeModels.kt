package com.goldsilver.livecalc.schemes

import androidx.compose.runtime.Immutable
import com.goldsilver.livecalc.goals.GoalProjectionEngine
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.PriceScenario
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class SchemeType {
    /** Instalments accumulate in rupees and the jeweller adds a bonus at maturity. */
    CASH_BONUS,

    /** Each instalment is converted to grams at that day's rate. */
    GOLD_WEIGHT;

    companion object {
        fun fromCode(code: String): SchemeType = entries.firstOrNull { it.name == code } ?: CASH_BONUS
    }
}

@Immutable
data class SchemePayment(
    val id: String,
    val instalmentNumber: Int,
    val paidOn: LocalDate,
    val amountInr: Double,
    val ratePerGram: Double,
    val grams: Double
)

/** Everything the user enters about a scheme, independent of identity and payments. */
@Immutable
data class SchemeTerms(
    val name: String,
    val type: SchemeType,
    val monthlyInr: Double,
    val instalments: Int,
    val bonusPercent: Double,
    val makingPercent: Double,
    val makingDiscountPercent: Double,
    val purity: GoalPurity,
    val startDate: LocalDate,
    val isJoined: Boolean
) {
    /** The bonus is quoted the way jewellers do: as a percentage of one instalment. */
    val bonusInr: Double get() = monthlyInr * bonusPercent / 100.0

    val maturityDate: LocalDate get() = startDate.plusMonths(instalments.toLong())

    fun dueDate(instalmentNumber: Int): LocalDate = startDate.plusMonths((instalmentNumber - 1).toLong())
}

@Immutable
data class JewellerScheme(
    val id: String,
    val terms: SchemeTerms,
    val payments: List<SchemePayment>,
    val createdAtMillis: Long
)

enum class SchemeStatus { CONSIDERING, ON_TRACK, BEHIND, COMPLETED }

@Immutable
data class SchemeProgress(
    val status: SchemeStatus,
    val paidCount: Int,
    val overdueCount: Int,
    val nextInstalment: Int?,
    val nextDueDate: LocalDate?,
    val paidInr: Double,
    val savedGrams: Double,
    /** Gold held at maturity; zero for cash schemes, which hold rupees until redemption. */
    val expectedGrams: Double,
    val expectedValueInr: Double
)

@Immutable
data class SchemeComparison(
    val scenario: PriceScenario,
    val totalPaidInr: Double,
    val rateAtMaturity: Double,
    val schemeMakingPercent: Double,
    val schemeJewelleryGrams: Double,
    val diyJewelleryGrams: Double
) {
    val extraGrams: Double get() = schemeJewelleryGrams - diyJewelleryGrams

    /** Extra jewellery per rupee paid, so schemes of different sizes can be ranked together. */
    val benefitPercent: Double
        get() = if (diyJewelleryGrams > 0.0) extraGrams / diyJewelleryGrams * 100.0 else 0.0
}

object SchemeEngine {

    const val GST_RATE = 0.03
    const val MIN_INSTALMENTS = 2
    const val MAX_INSTALMENTS = 36
    const val MAX_BONUS_PERCENT = 300.0
    const val MAX_MAKING_PERCENT = 50.0

    fun progress(
        scheme: JewellerScheme,
        purityRateInr: Double,
        today: LocalDate,
        scenario: PriceScenario = PriceScenario.BASE
    ): SchemeProgress {
        val terms = scheme.terms
        val paidNumbers = scheme.payments.mapTo(HashSet()) { it.instalmentNumber }
        val unpaid = (1..terms.instalments).filter { it !in paidNumbers }
        val overdue = unpaid.count { terms.dueDate(it).isBefore(today) }
        val next = unpaid.firstOrNull()
        val paidInr = scheme.payments.sumOf { it.amountInr }
        val savedGrams = scheme.payments.sumOf { it.grams }

        val monthsLeft = ChronoUnit.MONTHS.between(today, terms.maturityDate).toInt().coerceAtLeast(0)
        val rateAtMaturity = GoalProjectionEngine.rateAtMonth(purityRateInr, monthsLeft, scenario)

        val expectedGrams: Double
        val expectedValue: Double
        if (terms.type == SchemeType.GOLD_WEIGHT && purityRateInr > 0.0) {
            val futureGrams = unpaid.sumOf { number ->
                val monthsAhead = ChronoUnit.MONTHS.between(today, terms.dueDate(number)).toInt().coerceAtLeast(0)
                terms.monthlyInr / GoalProjectionEngine.rateAtMonth(purityRateInr, monthsAhead, scenario)
            }
            expectedGrams = savedGrams + futureGrams + terms.bonusInr / rateAtMaturity
            expectedValue = expectedGrams * rateAtMaturity
        } else {
            expectedGrams = 0.0
            expectedValue = paidInr + unpaid.size * terms.monthlyInr + terms.bonusInr
        }

        return SchemeProgress(
            status = when {
                !terms.isJoined -> SchemeStatus.CONSIDERING
                unpaid.isEmpty() -> SchemeStatus.COMPLETED
                overdue > 0 -> SchemeStatus.BEHIND
                else -> SchemeStatus.ON_TRACK
            },
            paidCount = scheme.payments.size,
            overdueCount = overdue,
            nextInstalment = next,
            nextDueDate = next?.let(terms::dueDate),
            paidInr = paidInr,
            savedGrams = savedGrams,
            expectedGrams = expectedGrams,
            expectedValueInr = expectedValue
        )
    }

    /**
     * Compares the scheme with buying gold on your own using the same monthly money, as if both
     * started today. Both sides end with the same thing, jewellery weight, after making charge and
     * GST on the jewellery. Buying yourself also pays GST on each monthly purchase and gets no
     * making charge discount.
     */
    fun compare(terms: SchemeTerms, purityRateInr: Double, scenario: PriceScenario): SchemeComparison {
        val months = terms.instalments
        val rateAtMaturity = GoalProjectionEngine.rateAtMonth(purityRateInr, months, scenario)
        val totalPaid = terms.monthlyInr * months
        val schemeMaking = terms.makingPercent * (1.0 - terms.makingDiscountPercent / 100.0)
        if (rateAtMaturity <= 0.0) {
            return SchemeComparison(scenario, totalPaid, 0.0, schemeMaking, 0.0, 0.0)
        }

        val gramsBoughtMonthly = (0 until months).sumOf { month ->
            terms.monthlyInr / GoalProjectionEngine.rateAtMonth(purityRateInr, month, scenario)
        }
        val schemeValue = terms.bonusInr + when (terms.type) {
            SchemeType.CASH_BONUS -> totalPaid
            SchemeType.GOLD_WEIGHT -> gramsBoughtMonthly * rateAtMaturity
        }
        val diyValue = gramsBoughtMonthly / (1.0 + GST_RATE) * rateAtMaturity

        fun jewelleryGrams(value: Double, makingPercent: Double): Double =
            value / (rateAtMaturity * (1.0 + makingPercent / 100.0) * (1.0 + GST_RATE))

        return SchemeComparison(
            scenario = scenario,
            totalPaidInr = totalPaid,
            rateAtMaturity = rateAtMaturity,
            schemeMakingPercent = schemeMaking,
            schemeJewelleryGrams = jewelleryGrams(schemeValue, schemeMaking),
            diyJewelleryGrams = jewelleryGrams(diyValue, terms.makingPercent)
        )
    }
}
