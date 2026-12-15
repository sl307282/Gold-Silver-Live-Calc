package com.goldsilver.livecalc.util

import androidx.compose.runtime.Immutable
import com.goldsilver.livecalc.calculator.PriceCalculator
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

typealias WeightUnit = com.goldsilver.livecalc.calculator.WeightUnit

enum class MetalType {
    GOLD,
    SILVER
}

/**
 * Immutable calculation snapshot shared identically by the on-screen breakdown UI and ShareFormatter.
 */
@Immutable
data class CalculationResult(
    val metal: MetalType,
    val purityCode: String,
    val purityLabel: String,
    val weight: BigDecimal,
    val unit: WeightUnit,
    val weightInGrams: BigDecimal,
    val ratePerGram: BigDecimal,
    val isCustomRate: Boolean,
    val makingChargeInput: BigDecimal,
    val isMakingPercentage: Boolean,
    val gstPercent: BigDecimal,
    val currency: String,
    val metalValue: BigDecimal,
    val makingCharges: BigDecimal,
    val subtotal: BigDecimal,
    val gstAmount: BigDecimal,
    val totalPayable: BigDecimal,
    val formattedRatePerGram: String,
    val formattedMetalValue: String,
    val formattedMakingCharges: String,
    val formattedSubtotal: String,
    val formattedGstAmount: String,
    val formattedTotalPayable: String,
    val formattedMakingPerUnitRate: String = "",
    val cleanMakingInputText: String = "",
    val cleanGstPercentText: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Precision BigDecimal calculator engine and Indian currency formatter for Gold and Silver.
 */
object MetalCalculator {

    const val DEFAULT_GOLD_PURITY = "22K"
    const val DEFAULT_SILVER_PURITY = "999"
    const val DEFAULT_GST_PERCENT = "3"
    const val DEFAULT_UNIT = "Gram"

    private val TWENTY_FOUR = BigDecimal("24")

    fun parseDecimalInput(input: String): BigDecimal? {
        val clean = input.replace(",", "").replace(" ", "").trim()
        if (clean.isEmpty() || clean == ".") return null
        return clean.toBigDecimalOrNull()
    }

    /**
     * Derives the purity-adjusted rate per gram from the 24K (Gold) or 999 (Silver) base rate,
     * using exact fractional karat ratios (e.g. 22K = 24K * 22 / 24) rounded HALF_UP to 2 decimals.
     */
    fun computePurityRate(
        metal: MetalType,
        purityCode: String,
        baseRate24kOr999: BigDecimal
    ): BigDecimal {
        if (baseRate24kOr999 <= BigDecimal.ZERO) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        return when (metal) {
            MetalType.GOLD -> when (purityCode) {
                "24K" -> baseRate24kOr999.setScale(2, RoundingMode.HALF_UP)
                "22K" -> baseRate24kOr999.multiply(BigDecimal("22")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "20K" -> baseRate24kOr999.multiply(BigDecimal("20")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "18K" -> baseRate24kOr999.multiply(BigDecimal("18")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                "14K" -> baseRate24kOr999.multiply(BigDecimal("14")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
                else -> baseRate24kOr999.multiply(BigDecimal("22")).divide(TWENTY_FOUR, 2, RoundingMode.HALF_UP)
            }
            MetalType.SILVER -> when (purityCode) {
                "999" -> baseRate24kOr999.setScale(2, RoundingMode.HALF_UP)
                "925" -> baseRate24kOr999.multiply(BigDecimal("0.925")).setScale(2, RoundingMode.HALF_UP)
                "900" -> baseRate24kOr999.multiply(BigDecimal("0.90")).setScale(2, RoundingMode.HALF_UP)
                else -> baseRate24kOr999.setScale(2, RoundingMode.HALF_UP)
            }
        }
    }

    fun computePurityRate(
        metal: MetalType,
        purityCode: String,
        baseRate24kOr999: Double
    ): BigDecimal {
        if (baseRate24kOr999.isNaN() || baseRate24kOr999.isInfinite() || baseRate24kOr999 <= 0.0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        return computePurityRate(metal, purityCode, BigDecimal.valueOf(baseRate24kOr999))
    }

    fun silverPurityDisplayLabel(purityCode: String): String = when (purityCode) {
        "999" -> "999 (Fine)"
        "925" -> "925 (Sterling)"
        "900" -> "900 (Coin)"
        else -> purityCode
    }

    /**
     * Formats monetary values with symbol and currency-appropriate grouping (BigDecimal end-to-end).
     */
    fun formatMoney(
        amount: BigDecimal,
        currency: String = "INR",
        localeFormatters: LocaleFormatters? = null
    ): String {
        val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val fmt = localeFormatters ?: LocaleFormatters.forTagAndCurrency("en", cleanCurrency)
        return fmt.formatCurrency(amount, decimals = 2, isolateRtl = true)
    }

    /**
     * Formats monetary values with symbol, omitting ".00" when fractional digits are zero
     * (e.g. 5000.00 -> "₹5,000", 500.50 -> "₹500.50").
     */
    fun formatMoneyTrimZeros(
        amount: BigDecimal,
        currency: String = "INR",
        localeFormatters: LocaleFormatters? = null
    ): String {
        val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val fmt = localeFormatters ?: LocaleFormatters.forTagAndCurrency("en", cleanCurrency)
        return fmt.formatCurrencyTrimZeros(amount, isolateRtl = true)
    }

    /**
     * Formats a monetary number without currency symbol (used in LiveRateCard display and edit input).
     */
    fun formatMoneyNumber(
        amount: BigDecimal,
        currency: String = "INR",
        localeFormatters: LocaleFormatters? = null
    ): String {
        val cleanCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
        val fmt = localeFormatters ?: LocaleFormatters.forTagAndCurrency("en", cleanCurrency)
        return fmt.formatNumber(amount, minDecimals = 2, maxDecimals = 2, isolateRtl = false)
    }

    /**
     * Returns a reusable currency formatter lambda backed by cached formatters.
     */
    fun createMoneyFormatter(currency: String = "INR"): (BigDecimal) -> String {
        val cleanCurrency = currency.trim().uppercase(Locale.US)
        return { amount -> formatMoney(amount, cleanCurrency) }
    }

    /**
     * Delegates price breakdown math to the single [PriceCalculator.calculate] pure function.
     */
    fun calculate(
        metal: MetalType,
        purityCode: String,
        ratePerGram: BigDecimal,
        isCustomRate: Boolean,
        weight: BigDecimal,
        unit: WeightUnit,
        makingChargeValue: BigDecimal,
        isMakingPercentage: Boolean,
        gstPercent: BigDecimal,
        currency: String = "INR",
        timestampMillis: Long = System.currentTimeMillis(),
        localeFormatters: LocaleFormatters? = null
    ): CalculationResult = PriceCalculator.calculate(
        metal = metal,
        purityCode = purityCode,
        ratePerGram = ratePerGram,
        isCustomRate = isCustomRate,
        weight = weight,
        unit = unit,
        makingChargeInput = makingChargeValue,
        isMakingPercentage = isMakingPercentage,
        gstPercent = gstPercent,
        currency = currency,
        timestampMillis = timestampMillis,
        localeFormatters = localeFormatters
    )

    /**
     * Convenience entry point that derives the purity rate from a 24K (Gold) or 999 (Silver) base rate
     * unless a custom rate override is provided.
     */
    fun calculateFromBaseRate(
        metal: MetalType,
        purityCode: String,
        baseRate24kOr999: BigDecimal,
        customRatePerGram: BigDecimal? = null,
        weight: BigDecimal,
        unit: WeightUnit = WeightUnit.GRAM,
        makingChargeValue: BigDecimal = BigDecimal.ZERO,
        isMakingPercentage: Boolean = true,
        gstPercent: BigDecimal = BigDecimal(DEFAULT_GST_PERCENT),
        currency: String = "INR",
        timestampMillis: Long = System.currentTimeMillis(),
        localeFormatters: LocaleFormatters? = null
    ): CalculationResult {
        val customPositiveRate = customRatePerGram?.takeIf { it > BigDecimal.ZERO }
        val isCustom = customPositiveRate != null
        val effectiveRate = if (customPositiveRate != null) {
            customPositiveRate.setScale(2, RoundingMode.HALF_UP)
        } else {
            computePurityRate(metal, purityCode, baseRate24kOr999)
        }

        return calculate(
            metal = metal,
            purityCode = purityCode,
            ratePerGram = effectiveRate,
            isCustomRate = isCustom,
            weight = weight,
            unit = unit,
            makingChargeValue = makingChargeValue,
            isMakingPercentage = isMakingPercentage,
            gstPercent = gstPercent,
            currency = currency,
            timestampMillis = timestampMillis,
            localeFormatters = localeFormatters
        )
    }
}
