package com.goldsilver.livecalc.util

import com.goldsilver.livecalc.data.local.entities.RateEntity
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object CurrencyConverter {

    private val MC = MathContext.DECIMAL128

    // Base market calibration per gram (fallback when live cache is cold)
    private val BASE_GOLD_PER_GRAM = mapOf(
        "USD" to BigDecimal("124.61"),
        "INR" to BigDecimal("13777.65"),
        "AED" to BigDecimal("457.61")
    )

    private val BASE_SILVER_PER_GRAM = mapOf(
        "USD" to BigDecimal("1.58"),
        "INR" to BigDecimal("190.29"),
        "AED" to BigDecimal("5.80")
    )

    // Dynamic cache updated whenever live rates are fetched from Firebase
    private val liveGoldPerGram = ConcurrentHashMap<String, BigDecimal>(BASE_GOLD_PER_GRAM)
    private val liveSilverPerGram = ConcurrentHashMap<String, BigDecimal>(BASE_SILVER_PER_GRAM)

    /**
     * Registers a live rate into the conversion memory.
     */
    fun registerRate(rate: RateEntity) {
        val curr = rate.currency.trim().uppercase(Locale.US)
        if (curr.isNotBlank()) {
            if (rate.goldPrice24k > 0.0 && rate.goldPrice24k.isFinite()) {
                liveGoldPerGram[curr] = BigDecimal.valueOf(rate.goldPrice24k).setScale(2, RoundingMode.HALF_UP)
            }
            if (rate.silverPrice > 0.0 && rate.silverPrice.isFinite()) {
                liveSilverPerGram[curr] = BigDecimal.valueOf(rate.silverPrice).setScale(2, RoundingMode.HALF_UP)
            }
        }
    }

    fun getGoldRateDecimal(currency: String): BigDecimal {
        val curr = CurrencyFormatter.normalizeDisplayCurrency(currency)
        return liveGoldPerGram[curr] ?: BASE_GOLD_PER_GRAM[curr] ?: BigDecimal("124.61")
    }

    fun getSilverRateDecimal(currency: String): BigDecimal {
        val curr = CurrencyFormatter.normalizeDisplayCurrency(currency)
        return liveSilverPerGram[curr] ?: BASE_SILVER_PER_GRAM[curr] ?: BigDecimal("1.58")
    }

    fun getGoldRate(currency: String): Double = getGoldRateDecimal(currency).toDouble()

    fun getSilverRate(currency: String): Double = getSilverRateDecimal(currency).toDouble()

    /**
     * Converts a monetary gold amount between currencies using exact BigDecimal ratio arithmetic.
     */
    fun convertGoldAmount(amount: BigDecimal, fromCurrency: String, toCurrency: String): BigDecimal {
        val from = CurrencyFormatter.normalizeDisplayCurrency(fromCurrency)
        val to = CurrencyFormatter.normalizeDisplayCurrency(toCurrency)
        if (from == to || amount <= BigDecimal.ZERO) return amount.setScale(2, RoundingMode.HALF_UP)
        val fromRate = getGoldRateDecimal(from)
        val toRate = getGoldRateDecimal(to)
        if (fromRate <= BigDecimal.ZERO) return amount.setScale(2, RoundingMode.HALF_UP)
        return amount.multiply(toRate, MC).divide(fromRate, 2, RoundingMode.HALF_UP)
    }

    fun convertGoldAmount(amount: Double, fromCurrency: String, toCurrency: String): Double {
        if (!amount.isFinite() || amount <= 0.0) return amount
        return convertGoldAmount(BigDecimal.valueOf(amount), fromCurrency, toCurrency).toDouble()
    }

    /**
     * Converts a monetary silver amount between currencies using exact BigDecimal ratio arithmetic.
     */
    fun convertSilverAmount(amount: BigDecimal, fromCurrency: String, toCurrency: String): BigDecimal {
        val from = CurrencyFormatter.normalizeDisplayCurrency(fromCurrency)
        val to = CurrencyFormatter.normalizeDisplayCurrency(toCurrency)
        if (from == to || amount <= BigDecimal.ZERO) return amount.setScale(2, RoundingMode.HALF_UP)
        val fromRate = getSilverRateDecimal(from)
        val toRate = getSilverRateDecimal(to)
        if (fromRate <= BigDecimal.ZERO) return amount.setScale(2, RoundingMode.HALF_UP)
        return amount.multiply(toRate, MC).divide(fromRate, 2, RoundingMode.HALF_UP)
    }

    fun convertSilverAmount(amount: Double, fromCurrency: String, toCurrency: String): Double {
        if (!amount.isFinite() || amount <= 0.0) return amount
        return convertSilverAmount(BigDecimal.valueOf(amount), fromCurrency, toCurrency).toDouble()
    }

    /**
     * Converts an entire RateEntity from its stored currency to targetCurrency using BigDecimal ratios.
     */
    fun convertRateEntity(rate: RateEntity, targetCurrency: String): RateEntity {
        val from = CurrencyFormatter.normalizeDisplayCurrency(rate.currency)
        val to = CurrencyFormatter.normalizeDisplayCurrency(targetCurrency)
        if (from == to) return rate

        registerRate(rate)

        val goldRatio = getGoldRateDecimal(to).divide(getGoldRateDecimal(from), MC)
        val silverRatio = getSilverRateDecimal(to).divide(getSilverRateDecimal(from), MC)

        fun scaleGold(v: Double): Double =
            BigDecimal.valueOf(v).multiply(goldRatio, MC).setScale(2, RoundingMode.HALF_UP).toDouble()

        fun scaleSilver(v: Double): Double =
            BigDecimal.valueOf(v).multiply(silverRatio, MC).setScale(2, RoundingMode.HALF_UP).toDouble()

        return rate.copy(
            id = rate.id,
            timestamp = rate.timestamp,
            date = rate.date,
            unit = rate.unit,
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
     * Returns a valid baseline RateEntity for the given currency when no rates are in DB.
     */
    fun getDefaultRateEntity(currency: String): RateEntity {
        val to = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val gold24k = getGoldRateDecimal(to)
        val silver = getSilverRateDecimal(to)
        val factor22k = BigDecimal("22").divide(BigDecimal("24"), MC)
        val factor18k = BigDecimal("0.75")
        val factor14k = BigDecimal("14").divide(BigDecimal("24"), MC)
        val prevFactor = BigDecimal("0.995")
        return RateEntity(
            timestamp = System.currentTimeMillis(),
            currency = to,
            goldPrice24k = gold24k.setScale(2, RoundingMode.HALF_UP).toDouble(),
            goldPrice22k = gold24k.multiply(factor22k, MC).setScale(2, RoundingMode.HALF_UP).toDouble(),
            goldPrice18k = gold24k.multiply(factor18k, MC).setScale(2, RoundingMode.HALF_UP).toDouble(),
            goldPrice14k = gold24k.multiply(factor14k, MC).setScale(2, RoundingMode.HALF_UP).toDouble(),
            silverPrice = silver.setScale(2, RoundingMode.HALF_UP).toDouble(),
            prevTradingDayGoldPrice = gold24k.multiply(prevFactor, MC).setScale(2, RoundingMode.HALF_UP).toDouble(),
            prevTradingDaySilverPrice = silver.multiply(prevFactor, MC).setScale(2, RoundingMode.HALF_UP).toDouble(),
            unit = "gram"
        )
    }
}
