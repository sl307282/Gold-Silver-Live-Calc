package com.goldsilver.livecalc.util

import com.goldsilver.livecalc.data.local.entities.RateEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object PriceConverter {

    private val MC = MathContext.DECIMAL128

    /**
     * Formats an amount with currency symbol/code and optional "/ g" suffix using [LocaleFormatters].
     */
    fun format(
        amount: BigDecimal,
        formatters: LocaleFormatters,
        perGram: Boolean = true,
        perGramSuffix: String = "/g"
    ): String {
        val formattedCurrency = formatters.formatCurrency(amount, decimals = 2, isolateRtl = false)
        return if (perGram) formatters.isolateLtrIfRtl("$formattedCurrency $perGramSuffix") else formatters.isolateLtrIfRtl(formattedCurrency)
    }

    fun format(amount: Double, currency: String, perGram: Boolean = true): String {
        val fmt = LocaleFormatters.forTagAndCurrency("en", currency)
        return format(BigDecimal.valueOf(amount), fmt, perGram, "/ g")
    }

    fun formatAmount(amount: Double, currency: String): String {
        return LocaleFormatters.forTagAndCurrency("en", currency).formatCurrency(amount, 2)
    }

    fun formatAbsolute(amount: Double, currency: String): String {
        return LocaleFormatters.forTagAndCurrency("en", currency).formatCurrency(kotlin.math.abs(amount), 2)
    }

    /**
     * Converts a historical rate entity (typically USD) to targetCurrency at today's FX ratio
     * using pure BigDecimal ratio math rounded HALF_UP to 2 decimals.
     */
    fun convertRateEntityAtTodayFx(
        rate: RateEntity,
        fromCurrency: String = "USD",
        toCurrency: String
    ): RateEntity {
        val from = CurrencyFormatter.normalizeDisplayCurrency(fromCurrency)
        val to = CurrencyFormatter.normalizeDisplayCurrency(toCurrency)
        if (from == to) return rate

        val goldRatio = CurrencyConverter.getGoldRateDecimal(to)
            .divide(CurrencyConverter.getGoldRateDecimal(from), MC)
        val silverRatio = CurrencyConverter.getSilverRateDecimal(to)
            .divide(CurrencyConverter.getSilverRateDecimal(from), MC)

        fun scaleGold(v: Double): Double =
            BigDecimal.valueOf(v).multiply(goldRatio, MC).setScale(2, RoundingMode.HALF_UP).toDouble()

        fun scaleSilver(v: Double): Double =
            BigDecimal.valueOf(v).multiply(silverRatio, MC).setScale(2, RoundingMode.HALF_UP).toDouble()

        return rate.copy(
            currency = to,
            goldPrice24k = scaleGold(rate.goldPrice24k),
            goldPrice22k = scaleGold(rate.goldPrice22k),
            goldPrice18k = scaleGold(rate.goldPrice18k),
            goldPrice14k = scaleGold(rate.goldPrice14k),
            silverPrice = scaleSilver(rate.silverPrice),
            prevTradingDayGoldPrice = rate.prevTradingDayGoldPrice?.let(::scaleGold),
            prevTradingDaySilverPrice = rate.prevTradingDaySilverPrice?.let(::scaleSilver)
        )
    }

    /**
     * Converts a single price amount between currencies at today's FX rate in BigDecimal.
     */
    fun convertAmountAtTodayFx(
        amount: BigDecimal,
        fromCurrency: String = "USD",
        toCurrency: String,
        isGold: Boolean = true
    ): BigDecimal {
        val from = CurrencyFormatter.normalizeDisplayCurrency(fromCurrency)
        val to = CurrencyFormatter.normalizeDisplayCurrency(toCurrency)
        if (from == to || amount <= BigDecimal.ZERO) return amount.setScale(2, RoundingMode.HALF_UP)
        val ratio = if (isGold) {
            CurrencyConverter.getGoldRateDecimal(to).divide(CurrencyConverter.getGoldRateDecimal(from), MC)
        } else {
            CurrencyConverter.getSilverRateDecimal(to).divide(CurrencyConverter.getSilverRateDecimal(from), MC)
        }
        return amount.multiply(ratio, MC).setScale(2, RoundingMode.HALF_UP)
    }

    fun convertAmountAtTodayFx(
        amount: Double,
        fromCurrency: String = "USD",
        toCurrency: String,
        isGold: Boolean = true
    ): Double {
        if (!amount.isFinite() || amount <= 0.0) return amount
        return convertAmountAtTodayFx(BigDecimal.valueOf(amount), fromCurrency, toCurrency, isGold).toDouble()
    }
}
