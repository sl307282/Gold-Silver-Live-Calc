package com.goldsilver.livecalc.util

import java.math.BigDecimal
import java.math.RoundingMode

enum class AmountScale(val size: BigDecimal) {
    ONES(BigDecimal.ONE),
    THOUSAND(BigDecimal("1000")),
    LAKH(BigDecimal("100000")),
    MILLION(BigDecimal("1000000")),
    CRORE(BigDecimal("10000000"))
}

data class ScaledAmount(val value: BigDecimal, val scale: AmountScale, val isExact: Boolean)

/** Picks the word a person would use for an amount: lakh and crore for rupees, except in Arabic; million otherwise. */
object AmountWords {
    private val RUPEE_SCALES = listOf(AmountScale.CRORE, AmountScale.LAKH, AmountScale.THOUSAND)
    private val OTHER_SCALES = listOf(AmountScale.MILLION, AmountScale.THOUSAND)

    /** Rounds down to 2 decimals, so ₹99,999 reads "₹99.99 thousand" and never "₹100 thousand". */
    fun scale(amount: BigDecimal, currencyCode: String, language: String = "en"): ScaledAmount {
        val scales = if (currencyCode == "INR" && language != "ar") RUPEE_SCALES else OTHER_SCALES
        val scale = scales.firstOrNull { amount >= it.size } ?: AmountScale.ONES
        val exact = amount.divide(scale.size)
        val rounded = exact.setScale(2, RoundingMode.DOWN).stripTrailingZeros()
        return ScaledAmount(
            value = if (rounded.scale() < 0) rounded.setScale(0) else rounded,
            scale = scale,
            isExact = rounded.compareTo(exact) == 0
        )
    }
}
