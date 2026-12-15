package com.goldsilver.livecalc.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

object CurrencyFormatter {

    /**
     * Supported UI display currencies ordered for the India & UAE/GCC market.
     */
    val DISPLAY_CURRENCIES: List<String> = listOf("INR", "AED", "USD")

    /**
     * Normalizes a persisted or caller-supplied display currency code,
     * falling back safely to INR if a removed/unknown code (e.g. EUR, GBP) is encountered.
     */
    fun normalizeDisplayCurrency(currency: String?): String {
        val clean = currency?.trim()?.uppercase(Locale.US) ?: "INR"
        return if (clean in DISPLAY_CURRENCIES) clean else "INR"
    }

    /**
     * Returns the appropriate currency symbol for display.
     */
    fun getCurrencySymbol(currency: String): String {
        return when (currency.trim().uppercase(Locale.US)) {
            "INR" -> "₹"
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "AED" -> "AED "
            else -> "$currency "
        }
    }

    /**
     * Formats an amount with the correct digit grouping:
     * - INR uses Indian numbering grouping (3-2-2) e.g. "1,37,776.50"
     * - Other currencies use standard international grouping (3-3) e.g. "137,776.50"
     */
    fun formatAmount(amount: Double, currency: String = "INR", decimalPlaces: Int = 2): String {
        if (amount.isNaN() || amount.isInfinite()) {
            return if (decimalPlaces > 0) "0." + "0".repeat(decimalPlaces) else "0"
        }
        return formatAmount(BigDecimal.valueOf(amount), currency, decimalPlaces)
    }

    /**
     * Formats an amount with currency symbol and localized digit grouping.
     * e.g., formatCurrency(13777.65, "INR") -> "₹13,777.65"
     * e.g., formatCurrency(124.61, "USD") -> "$124.61"
     * e.g., formatCurrency(111.59, "EUR") -> "€111.59"
     * e.g., formatCurrency(457.61, "AED") -> "AED 457.61"
     * e.g., formatCurrency(93.09, "GBP") -> "£93.09"
     */
    fun formatCurrency(amount: Double, currency: String, decimalPlaces: Int = 2): String {
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        val symbol = getCurrencySymbol(cleanCurrency)
        val isNegative = amount < 0
        val absAmount = kotlin.math.abs(amount)
        val formattedNumber = formatAmount(absAmount, cleanCurrency, decimalPlaces)
        val prefix = if (isNegative) "-" else ""
        return if (cleanCurrency == "AED") {
            "${prefix}AED $formattedNumber"
        } else {
            "$prefix$symbol$formattedNumber"
        }
    }

    /**
     * Pure BigDecimal currency formatter using [RoundingMode.HALF_UP] and exact Indian 3-2-2 grouping
     * for INR or 3-digit grouping for other currencies without converting monetary sums to Double.
     */
    fun formatAmount(amount: BigDecimal, currency: String = "INR", decimalPlaces: Int = 2): String {
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        val isNegative = amount < BigDecimal.ZERO
        val scaled = amount.abs().setScale(decimalPlaces, RoundingMode.HALF_UP)
        val plain = scaled.toPlainString()
        val parts = plain.split(".", limit = 2)
        val intPart = parts[0]
        val groupedInt = if (cleanCurrency == "INR") {
            IndianCurrencyFormatter.formatIndianIntegerString(intPart)
        } else {
            groupInternationalDigits(intPart)
        }
        val prefix = if (isNegative) "-" else ""
        return if (parts.size > 1 && decimalPlaces > 0) {
            "$prefix$groupedInt.${parts[1]}"
        } else {
            "$prefix$groupedInt"
        }
    }

    fun formatCurrency(amount: BigDecimal, currency: String = "INR", decimalPlaces: Int = 2): String {
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        val symbol = getCurrencySymbol(cleanCurrency)
        val isNegative = amount < BigDecimal.ZERO
        val formattedNumber = formatAmount(amount.abs(), cleanCurrency, decimalPlaces)
        val prefix = if (isNegative) "-" else ""
        return if (cleanCurrency == "AED") {
            "${prefix}AED $formattedNumber"
        } else {
            "$prefix$symbol$formattedNumber"
        }
    }

    private fun groupInternationalDigits(intDigits: String): String {
        val cleanDigits = intDigits.trimStart('0').ifEmpty { return "0" }
        val sb = StringBuilder(cleanDigits.length + cleanDigits.length / 3)
        var count = 0
        for (i in cleanDigits.length - 1 downTo 0) {
            sb.append(cleanDigits[i])
            count++
            if (count % 3 == 0 && i > 0) sb.append(',')
        }
        return sb.reverse().toString()
    }

    /**
     * Formats user input dynamically in real-time as they type into a TextField.
     * Preserves single decimal points and trailing dots during typing.
     */
    fun formatInput(input: String, currency: String = "INR"): String {
        val clean = cleanInput(input)
        if (clean.isEmpty()) return ""
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        if (cleanCurrency == "INR") {
            return IndianCurrencyFormatter.formatInput(input)
        }

        val isNegative = clean.startsWith("-")
        val numberPart = if (isNegative) clean.substring(1) else clean

        val parts = numberPart.split(".", limit = 2)
        val intPartString = parts[0]
        val hasDecimal = parts.size > 1 || numberPart.endsWith(".")
        val decimalPartString = if (parts.size > 1) parts[1] else ""

        val formattedInt = if (intPartString.isNotEmpty()) {
            val cleanDigits = intPartString.trimStart('0')
            if (cleanDigits.isEmpty()) "0" else {
                val sb = StringBuilder()
                var count = 0
                for (i in cleanDigits.length - 1 downTo 0) {
                    sb.append(cleanDigits[i])
                    count++
                    if (count % 3 == 0 && i > 0) {
                        sb.append(',')
                    }
                }
                sb.reverse().toString()
            }
        } else {
            "0"
        }

        val result = StringBuilder()
        if (isNegative) result.append("-")
        result.append(formattedInt)
        if (hasDecimal) {
            result.append(".")
            result.append(decimalPartString)
        }
        return result.toString()
    }

    /**
     * Strips commas and spaces from user input.
     */
    fun cleanInput(input: String): String {
        return IndianCurrencyFormatter.cleanInput(input)
    }

    /**
     * Parses a string input into a Double safely.
     */
    fun parseAmount(input: String): Double {
        return IndianCurrencyFormatter.parseAmount(input)
    }
}
