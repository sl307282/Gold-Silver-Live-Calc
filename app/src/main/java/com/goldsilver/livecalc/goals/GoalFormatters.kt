package com.goldsilver.livecalc.goals

import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.IndianCurrencyFormatter
import com.goldsilver.livecalc.util.LocaleFormatters
import java.text.NumberFormat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

/**
 * Shared formatter for all Gold Goals numeric, currency, rate, and date strings.
 * - Grams: fixed 2 decimals (e.g. "5.14 g", "0.00 g")
 * - Money: Indian grouping, 0 decimal digits (e.g. "₹1,31,600")
 * - Rate: Indian grouped money + "/g" (e.g. "₹13,160/g")
 */
object GoalFormatters {

    private val enInLocale = Locale.forLanguageTag("en-IN")
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val shortTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    fun formatGrams(grams: Double): String {
        val safe = if (grams.isFinite() && grams >= 0.0) grams else 0.0
        val rounded = (safe * 100.0).roundToLong() / 100.0
        return String.format(Locale.US, "%.2f g", rounded)
    }

    fun formatTargetGrams(grams: Double): String {
        val safe = if (grams.isFinite() && grams >= 0.0) grams else 0.0
        val hundredths = (safe * 100.0).roundToLong()
        return if (hundredths % 100L == 0L) {
            "${hundredths / 100L} g"
        } else {
            String.format(Locale.US, "%.2f g", hundredths / 100.0)
        }
    }

    /** Whole units of [currencyCode]: "₹1,31,600" for INR, "AED 5,000" or "$1,200" otherwise. */
    fun formatMoney(amount: Double, currencyCode: String): String =
        if (currencyCode == "INR") {
            formatRupees(amount)
        } else {
            LocaleFormatters.forTagAndCurrency("en", currencyCode).formatCurrency(amount, decimals = 0)
        }

    private fun formatRupees(amount: Double): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val rounded = abs(safe).roundToLong()
        val sign = if (safe < -0.5) "-" else ""
        // NumberFormat.getCurrencyInstance(Locale("en", "IN")) with 0 fraction digits
        // yields "₹1,31,600" on Android; guard against hosts/JVMs without en_IN ICU grouping rules.
        val nf = NumberFormat.getCurrencyInstance(enInLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        val candidate = nf.format(rounded)
        val hasIndianGrouping = rounded < 1000L || candidate == "₹${IndianCurrencyFormatter.formatIndianIntegerString(rounded.toString())}"
        return if (hasIndianGrouping) {
            "$sign$candidate"
        } else {
            "${sign}₹${IndianCurrencyFormatter.formatIndianIntegerString(rounded.toString())}"
        }
    }

    /** Gold costs far fewer dirhams or dollars per gram than rupees, so those rates keep 2 decimals. */
    fun formatRate(ratePerGram: Double, currencyCode: String): String =
        if (currencyCode == "INR") {
            "${formatRupees(ratePerGram)}/g"
        } else {
            "${LocaleFormatters.forTagAndCurrency("en", currencyCode).formatCurrency(ratePerGram, decimals = 2)}/g"
        }

    /** [formatRate] without decimals, for narrow table columns. */
    fun formatWholeRate(ratePerGram: Double, currencyCode: String): String =
        "${formatMoney(ratePerGram, currencyCode)}/g"

    /** Symbol for field labels, such as "₹" or "AED". */
    fun currencyLabel(currencyCode: String): String = CurrencyFormatter.getCurrencySymbol(currencyCode).trim()

    fun formatYearMonth(ym: YearMonth): String = ym.format(monthYearFormatter)

    fun formatContributionDate(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(shortDateFormatter)

    fun formatUpdatedTime(
        timestampMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).format(shortTimeFormatter)

    /** Suggested monthly saving: rounded up to ₹100, or to 10 in currencies with larger units. */
    fun suggestedMonthly(requiredMonthly: Double, currencyCode: String): Long {
        if (currencyCode == "INR") return roundUpToNearestHundred(requiredMonthly).coerceAtLeast(100L)
        if (!requiredMonthly.isFinite()) return 10L
        return (ceil(requiredMonthly / 10.0).toLong() * 10L).coerceAtLeast(10L)
    }

    fun roundUpToNearestHundred(amount: Double): Long {
        if (!amount.isFinite() || amount <= 0.0) return 0L
        return ceil(amount / 100.0).toLong() * 100L
    }
}
