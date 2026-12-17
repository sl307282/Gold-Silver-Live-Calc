package com.goldsilver.livecalc.data.repository

import androidx.compose.runtime.Immutable
import com.goldsilver.livecalc.data.local.daos.RateDao
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.util.CurrencyConverter
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Unformatted cached multi-currency market snapshot read directly from local Room storage.
 */
@Immutable
data class RawMarketRates(
    val inrRate: RateEntity? = null,
    val aedRate: RateEntity? = null,
    val usdRate: RateEntity? = null,
    val fallbackAnyRate: RateEntity? = null
)

/**
 * Pure BigDecimal display-currency rates derived synchronously from [RawMarketRates]
 * with zero network traffic when the user changes currency or language.
 */
@Immutable
data class DisplayPrices(
    val currencyCode: String,
    val gold24kPerGram: BigDecimal,
    val gold22kPerGram: BigDecimal,
    val gold18kPerGram: BigDecimal,
    val gold14kPerGram: BigDecimal,
    val silver999PerGram: BigDecimal,
    val prevGold24kPerGram: BigDecimal?,
    val prevSilver999PerGram: BigDecimal?,
    val timestampMillis: Long,
    val isFromFallback: Boolean,
    val date: String? = null
) {
    fun toRateEntity(): RateEntity = RateEntity(
        timestamp = timestampMillis,
        currency = currencyCode,
        goldPrice24k = gold24kPerGram.toDouble(),
        goldPrice22k = gold22kPerGram.toDouble(),
        goldPrice18k = gold18kPerGram.toDouble(),
        goldPrice14k = gold14kPerGram.toDouble(),
        silverPrice = silver999PerGram.toDouble(),
        prevTradingDayGoldPrice = prevGold24kPerGram?.toDouble(),
        prevTradingDaySilverPrice = prevSilver999PerGram?.toDouble(),
        date = date,
        unit = "gram"
    )
}

/**
 * Derives per-currency display prices synchronously from local cached rates.
 * Spot formulas match `firestore-sync/syncRatesRealtime.js`:
 * - USD / AED: international spot × FX
 * - INR: direct INR feed rate when cached; otherwise USD/AED ratio or INR duty multipliers (`1.163` gold, `1.267` silver).
 */
class PriceRepository(
    private val rateDao: RateDao
) {
    val rawMarketRatesFlow: Flow<RawMarketRates> = combine(
        rateDao.getLatestRateForCurrencyFlow("INR"),
        rateDao.getLatestRateForCurrencyFlow("AED"),
        rateDao.getLatestRateForCurrencyFlow("USD"),
        rateDao.getLatestRateFlow()
    ) { inr, aed, usd, any ->
        inr?.let(CurrencyConverter::registerRate)
        aed?.let(CurrencyConverter::registerRate)
        usd?.let(CurrencyConverter::registerRate)
        any?.let(CurrencyConverter::registerRate)
        RawMarketRates(
            inrRate = inr,
            aedRate = aed,
            usdRate = usd,
            fallbackAnyRate = any
        )
    }

    fun displayPricesFlow(currencyFlow: Flow<String>): Flow<DisplayPrices> =
        combine(rawMarketRatesFlow, currencyFlow) { raw, curr ->
            deriveDisplayPrices(raw, curr)
        }

    companion object {
        private val MC = MathContext.DECIMAL128
        val INR_GOLD_DUTY_FACTOR = BigDecimal("1.163")
        val INR_SILVER_DUTY_FACTOR = BigDecimal("1.267")
        val AED_PER_USD_PEG = BigDecimal("3.6725")
        val DEFAULT_INR_PER_USD = BigDecimal("85.50")

        fun deriveDisplayPrices(raw: RawMarketRates, currencyCode: String): DisplayPrices {
            val targetCurrency = CurrencyFormatter.normalizeDisplayCurrency(currencyCode)
            val directEntity = when (targetCurrency) {
                "INR" -> raw.inrRate
                "AED" -> raw.aedRate
                "USD" -> raw.usdRate
                else -> raw.inrRate
            }

            if (directEntity != null && directEntity.goldPrice24k > 0.0 && directEntity.silverPrice > 0.0) {
                val g24 = bd2(directEntity.goldPrice24k)
                val g22 = if (directEntity.goldPrice22k > 0.0) bd2(directEntity.goldPrice22k)
                else MetalCalculator.computePurityRate(MetalType.GOLD, "22K", g24)
                val g18 = if (directEntity.goldPrice18k > 0.0) bd2(directEntity.goldPrice18k)
                else MetalCalculator.computePurityRate(MetalType.GOLD, "18K", g24)
                val g14 = if (directEntity.goldPrice14k > 0.0) bd2(directEntity.goldPrice14k)
                else MetalCalculator.computePurityRate(MetalType.GOLD, "14K", g24)
                val s999 = bd2(directEntity.silverPrice)
                return DisplayPrices(
                    currencyCode = targetCurrency,
                    gold24kPerGram = g24,
                    gold22kPerGram = g22,
                    gold18kPerGram = g18,
                    gold14kPerGram = g14,
                    silver999PerGram = s999,
                    prevGold24kPerGram = directEntity.prevTradingDayGoldPrice?.takeIf { it > 0.0 }?.let(::bd2),
                    prevSilver999PerGram = directEntity.prevTradingDaySilverPrice?.takeIf { it > 0.0 }?.let(::bd2),
                    timestampMillis = directEntity.timestamp,
                    isFromFallback = false,
                    date = directEntity.date
                )
            }

            // Convert deterministically from any cached entity via CurrencyConverter BigDecimal ratios,
            // or from USD using INR/AED sync factors when INR direct feed hasn't arrived yet.
            val source = raw.usdRate ?: raw.inrRate ?: raw.aedRate ?: raw.fallbackAnyRate
            if (source != null && source.goldPrice24k > 0.0 && source.silverPrice > 0.0) {
                val converted = CurrencyConverter.convertRateEntity(source, targetCurrency)
                val g24 = bd2(converted.goldPrice24k)
                return DisplayPrices(
                    currencyCode = targetCurrency,
                    gold24kPerGram = g24,
                    gold22kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "22K", g24),
                    gold18kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "18K", g24),
                    gold14kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "14K", g24),
                    silver999PerGram = bd2(converted.silverPrice),
                    prevGold24kPerGram = converted.prevTradingDayGoldPrice?.takeIf { it > 0.0 }?.let(::bd2),
                    prevSilver999PerGram = converted.prevTradingDaySilverPrice?.takeIf { it > 0.0 }?.let(::bd2),
                    timestampMillis = converted.timestamp,
                    isFromFallback = false,
                    date = converted.date
                )
            }

            val defaultEntity = CurrencyConverter.getDefaultRateEntity(targetCurrency)
            val g24 = bd2(defaultEntity.goldPrice24k)
            return DisplayPrices(
                currencyCode = targetCurrency,
                gold24kPerGram = g24,
                gold22kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "22K", g24),
                gold18kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "18K", g24),
                gold14kPerGram = MetalCalculator.computePurityRate(MetalType.GOLD, "14K", g24),
                silver999PerGram = bd2(defaultEntity.silverPrice),
                prevGold24kPerGram = defaultEntity.prevTradingDayGoldPrice?.let(::bd2),
                prevSilver999PerGram = defaultEntity.prevTradingDaySilverPrice?.let(::bd2),
                timestampMillis = defaultEntity.timestamp,
                isFromFallback = true,
                date = defaultEntity.date
            )
        }

        /**
         * Derives INR retail price from USD spot using the exact backend duty multipliers
         * (`spotUsd × fxRate × 1.163` gold, `1.267` silver), useful for offline/test cross-checks.
         */
        fun deriveInrFromUsdSpot(
            usdPerGram: BigDecimal,
            usdToInrFx: BigDecimal,
            isGold: Boolean
        ): BigDecimal {
            val duty = if (isGold) INR_GOLD_DUTY_FACTOR else INR_SILVER_DUTY_FACTOR
            return usdPerGram.multiply(usdToInrFx, MC).multiply(duty, MC).setScale(2, RoundingMode.HALF_UP)
        }

        private fun bd2(value: Double): BigDecimal {
            if (!value.isFinite() || value <= 0.0) return BigDecimal("0.00")
            return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
        }
    }
}
