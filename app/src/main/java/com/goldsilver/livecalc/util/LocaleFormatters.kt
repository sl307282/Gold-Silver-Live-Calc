package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure, synchronous, cached locale + currency formatter provided to Compose via [LocalLocaleFormatters]
 * and directly usable in ViewModels, WorkManager workers, notifications, share formatters, and renderers.
 *
 * Keyed and cached by `(localeTag, currencyCode)` to prevent allocation churn during recomposition.
 */
@Immutable
class LocaleFormatters private constructor(
    val baseLocale: Locale,
    val numericLocale: Locale,
    val currencyCode: String,
    val isRtl: Boolean
) {
    private val plainNumberFormatters = ConcurrentHashMap<Int, NumberFormat>()
    private val percentFormatters = ConcurrentHashMap<Int, NumberFormat>()

    private val mediumDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(numericLocale)

    private val mediumDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(numericLocale)

    private val shortMonthDayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", numericLocale)

    private val shortTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(numericLocale)

    val currencySymbol: String = resolveCurrencySymbol(currencyCode)

    val groupingSeparatorChar: Char =
        (getPlainNumberFormatter(0) as? DecimalFormat)?.decimalFormatSymbols?.groupingSeparator ?: ','

    val decimalSeparatorChar: Char =
        (getPlainNumberFormatter(0) as? DecimalFormat)?.decimalFormatSymbols?.decimalSeparator ?: '.'

    fun formatCurrency(
        amount: BigDecimal,
        decimals: Int = 2,
        isolateRtl: Boolean = true
    ): String {
        val scaled = amount.setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP)
        val formatted = formatScaledCurrencyInternal(scaled, decimals.coerceAtLeast(0))
        return if (isolateRtl) isolateLtrIfRtl(formatted) else formatted
    }

    fun formatCurrency(
        amount: Double,
        decimals: Int = 2,
        isolateRtl: Boolean = true
    ): String {
        if (!amount.isFinite()) {
            return formatCurrency(BigDecimal.ZERO, decimals, isolateRtl)
        }
        return formatCurrency(
            BigDecimal.valueOf(amount).setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP),
            decimals,
            isolateRtl
        )
    }

    fun formatSignedCurrency(
        amount: BigDecimal,
        decimals: Int = 2,
        forcePlus: Boolean = true,
        isolateRtl: Boolean = true
    ): String {
        val scaled = amount.setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP)
        val raw = when {
            scaled < BigDecimal.ZERO -> "-${formatScaledCurrencyInternal(scaled.abs(), decimals.coerceAtLeast(0))}"
            scaled > BigDecimal.ZERO && forcePlus -> "+${formatScaledCurrencyInternal(scaled, decimals.coerceAtLeast(0))}"
            else -> formatScaledCurrencyInternal(scaled, decimals.coerceAtLeast(0))
        }
        return if (isolateRtl) isolateLtrIfRtl(raw) else raw
    }

    fun formatSignedCurrency(
        amount: Double,
        decimals: Int = 2,
        forcePlus: Boolean = true,
        isolateRtl: Boolean = true
    ): String {
        if (!amount.isFinite()) return formatCurrency(BigDecimal.ZERO, decimals, isolateRtl)
        return formatSignedCurrency(
            BigDecimal.valueOf(amount).setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP),
            decimals,
            forcePlus,
            isolateRtl
        )
    }

    fun formatCurrencyTrimZeros(amount: BigDecimal, isolateRtl: Boolean = true): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        val hasFraction = scaled.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0
        val decimals = if (hasFraction) 2 else 0
        return formatCurrency(scaled, decimals, isolateRtl)
    }

    fun formatNumber(
        value: BigDecimal,
        minDecimals: Int = 0,
        maxDecimals: Int = 2,
        isolateRtl: Boolean = false
    ): String {
        val safeMin = minDecimals.coerceAtLeast(0)
        val safeMax = maxDecimals.coerceAtLeast(safeMin)
        val raw = if (currencyCode == "INR") {
            val rounded = value.setScale(safeMax, RoundingMode.HALF_UP)
            val isNeg = rounded < BigDecimal.ZERO
            val absVal = rounded.abs()
            val plain = absVal.toPlainString()
            val parts = plain.split(".", limit = 2)
            val groupedInt = IndianCurrencyFormatter.formatIndianIntegerString(parts[0])
            val decRaw = if (parts.size > 1) parts[1].trimEnd('0') else ""
            val paddedDec = if (decRaw.length < safeMin) decRaw.padEnd(safeMin, '0') else decRaw
            val prefix = if (isNeg) "-" else ""
            if (paddedDec.isNotEmpty()) "$prefix$groupedInt.$paddedDec" else "$prefix$groupedInt"
        } else {
            val nf = (getPlainNumberFormatter(safeMax).clone() as NumberFormat).apply {
                minimumFractionDigits = safeMin
                maximumFractionDigits = safeMax
            }
            nf.format(value)
        }
        return if (isolateRtl) isolateLtrIfRtl(raw) else raw
    }

    fun formatNumber(
        value: Double,
        minDecimals: Int = 0,
        maxDecimals: Int = 2,
        isolateRtl: Boolean = false
    ): String {
        if (!value.isFinite()) return formatNumber(BigDecimal.ZERO, minDecimals, maxDecimals, isolateRtl)
        return formatNumber(BigDecimal.valueOf(value), minDecimals, maxDecimals, isolateRtl)
    }

    fun formatInteger(value: Long, isolateRtl: Boolean = false): String {
        return formatNumber(BigDecimal.valueOf(value), minDecimals = 0, maxDecimals = 0, isolateRtl = isolateRtl)
    }

    fun formatPercent(
        percentValue: BigDecimal,
        decimals: Int = 2,
        signed: Boolean = false,
        isolateRtl: Boolean = true
    ): String {
        val safeDecimals = decimals.coerceAtLeast(0)
        val scaled = percentValue.setScale(safeDecimals, RoundingMode.HALF_UP)
        val nf = getPercentFormatter(safeDecimals)
        // NumberFormat.getPercentInstance divides/multiplies by 100, so pass fraction
        val fraction = scaled.movePointLeft(2)
        val formattedAbs = nf.format(fraction.abs())
        val raw = when {
            scaled < BigDecimal.ZERO -> "-$formattedAbs"
            scaled > BigDecimal.ZERO && signed -> "+$formattedAbs"
            else -> formattedAbs
        }
        return if (isolateRtl) isolateLtrIfRtl(raw) else raw
    }

    fun formatPercent(
        percentValue: Double,
        decimals: Int = 2,
        signed: Boolean = false,
        isolateRtl: Boolean = true
    ): String {
        if (!percentValue.isFinite()) return formatPercent(BigDecimal.ZERO, decimals, signed, isolateRtl)
        return formatPercent(BigDecimal.valueOf(percentValue), decimals, signed, isolateRtl)
    }

    fun formatRatePerUnit(
        amount: BigDecimal,
        unitLabel: String,
        decimals: Int = 2
    ): String {
        val price = formatCurrency(amount, decimals, isolateRtl = false)
        return withUnit(price, " / $unitLabel")
    }

    fun formatWeight(
        value: BigDecimal,
        unitLabel: String,
        minDecimals: Int = 0,
        maxDecimals: Int = 2
    ): String {
        val num = formatNumber(value, minDecimals, maxDecimals, isolateRtl = false)
        return withUnit(num, " $unitLabel")
    }

    fun formatWeight(
        value: Double,
        unitLabel: String,
        minDecimals: Int = 0,
        maxDecimals: Int = 2
    ): String {
        if (!value.isFinite()) return formatWeight(BigDecimal.ZERO, unitLabel, minDecimals, maxDecimals)
        return formatWeight(BigDecimal.valueOf(value), unitLabel, minDecimals, maxDecimals)
    }

    fun formatKarat(karat: Int, suffix: String = "K"): String {
        return isolateLtrIfRtl("${formatInteger(karat.toLong(), isolateRtl = false)}$suffix")
    }

    fun formatDateTimeMedium(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        // Arabic dates embed right-to-left marks that scramble day/month/year inside the LTR isolate.
        return isolateLtrIfRtl(mediumDateTimeFormatter.format(zoned).replace(RLM, ""))
    }

    fun formatDateMedium(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return isolateLtrIfRtl(mediumDateFormatter.format(zoned).replace(RLM, ""))
    }

    fun formatShortMonthDay(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return shortMonthDayFormatter.format(zoned)
    }

    fun formatTimeShort(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
        return isolateLtrIfRtl(shortTimeFormatter.format(zoned))
    }

    /**
     * Adds a unit such as " جم" or " / g" after a number. An Arabic unit has to follow the number in
     * reading order, so the pair is right to left and only the number inside it is left to right.
     */
    fun withUnit(number: String, unitSuffix: String): String {
        val isArabicUnit = unitSuffix.any { Character.getDirectionality(it) == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC }
        return if (isRtl && isArabicUnit) "$RLI$LRI$number$PDI$unitSuffix$PDI" else isolateLtrIfRtl("$number$unitSuffix")
    }

    fun isolateLtrIfRtl(text: String): String {
        if (!isRtl || text.isEmpty()) return text
        if (text.startsWith(LRI) && text.endsWith(PDI)) return text
        return "$LRI$text$PDI"
    }

    private fun formatScaledCurrencyInternal(scaled: BigDecimal, decimals: Int): String {
        val isNegative = scaled < BigDecimal.ZERO
        val absVal = scaled.abs()
        return when (currencyCode) {
            "INR" -> {
                // Ensure consistent Indian 3-2-2 grouping even on ICU locales that fall back to 3-digit grouping
                val plain = absVal.setScale(decimals, RoundingMode.HALF_UP).toPlainString()
                val parts = plain.split(".", limit = 2)
                val groupedInt = IndianCurrencyFormatter.formatIndianIntegerString(parts[0])
                val numStr = if (decimals > 0 && parts.size > 1) "$groupedInt.${parts[1]}" else groupedInt
                val prefix = if (isNegative) "-" else ""
                "${prefix}₹$numStr"
            }
            "AED" -> {
                val plain = getPlainNumberFormatter(decimals).format(absVal)
                val prefix = if (isNegative) "-" else ""
                "${prefix}AED $plain"
            }
            else -> {
                val plain = getPlainNumberFormatter(decimals).format(absVal)
                val prefix = if (isNegative) "-" else ""
                val sym = if (currencyCode == "USD") "$" else "$currencyCode "
                "$prefix$sym$plain"
            }
        }
    }

    private fun getPlainNumberFormatter(decimals: Int): NumberFormat {
        return plainNumberFormatters.getOrPut(decimals) {
            val targetLocale = if (currencyCode == "INR") {
                buildNumericLocale(baseLocale.language, "IN")
            } else {
                numericLocale
            }
            NumberFormat.getNumberInstance(targetLocale).apply {
                minimumFractionDigits = decimals
                maximumFractionDigits = decimals
                isGroupingUsed = true
            }
        }
    }

    private fun getPercentFormatter(decimals: Int): NumberFormat {
        return percentFormatters.getOrPut(decimals) {
            NumberFormat.getPercentInstance(numericLocale).apply {
                minimumFractionDigits = decimals
                maximumFractionDigits = decimals
            }
        }
    }

    companion object {
        /**
         * Single constant controlling Latin numeral enforcement (`-u-nu-latn`) so Arabic & Bengali
         * keep Western/Latin price digits cleanly aligned and scannable across rates & charts.
         */
        const val FORCE_LATIN_DIGITS: Boolean = true

        private const val LRI = "\u2066"
        private const val RLI = "\u2067"
        private const val PDI = "\u2069"
        private const val RLM = "\u200F"

        private val cache = ConcurrentHashMap<Pair<String, String>, LocaleFormatters>()

        fun forLocaleAndCurrency(
            locale: Locale,
            currencyCode: String
        ): LocaleFormatters {
            val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currencyCode)
            val key = locale.toLanguageTag() to cleanCurrency
            return cache.getOrPut(key) {
                val numeric = buildNumericLocale(
                    language = locale.language.ifBlank { "en" },
                    region = locale.country.ifBlank {
                        when (locale.language) {
                            "ar" -> "AE"
                            else -> "IN"
                        }
                    }
                )
                val rtl = locale.language.equals("ar", ignoreCase = true)
                LocaleFormatters(
                    baseLocale = locale,
                    numericLocale = numeric,
                    currencyCode = cleanCurrency,
                    isRtl = rtl
                )
            }
        }

        fun forTagAndCurrency(
            languageTag: String,
            currencyCode: String
        ): LocaleFormatters {
            return forLocaleAndCurrency(
                locale = LocalizedContextProvider.localeForTag(languageTag),
                currencyCode = currencyCode
            )
        }

        private fun buildNumericLocale(language: String, region: String): Locale {
            val builder = Locale.Builder()
                .setLanguage(language.ifBlank { "en" })
                .setRegion(region.ifBlank { "IN" })
            if (FORCE_LATIN_DIGITS) {
                builder.setUnicodeLocaleKeyword("nu", "latn")
            }
            return builder.build()
        }

        private fun resolveCurrencySymbol(currencyCode: String): String {
            return when (currencyCode) {
                "INR" -> "₹"
                "USD" -> "$"
                "AED" -> "AED "
                else -> "$currencyCode "
            }
        }
    }
}

val LocalLocaleFormatters = staticCompositionLocalOf {
    LocaleFormatters.forTagAndCurrency("en", "INR")
}
