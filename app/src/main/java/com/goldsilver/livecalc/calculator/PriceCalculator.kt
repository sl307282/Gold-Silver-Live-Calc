package com.goldsilver.livecalc.calculator

import com.goldsilver.livecalc.util.CalculationResult
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Supported weight units with exact conversion factors to grams and display short labels.
 */
enum class WeightUnit(
    val key: String,
    val shortLabel: String,
    val gramsFactor: BigDecimal
) {
    GRAM("Gram", "g", BigDecimal("1")),
    MILLIGRAM("Milligram", "mg", BigDecimal("0.001")),
    KILOGRAM("Kilogram", "kg", BigDecimal("1000")),
    TOLA("Tola", "tola", BigDecimal("11.6638")),
    OUNCE("Ounce", "oz", BigDecimal("31.1035"));

    companion object {
        fun fromKey(key: String): WeightUnit =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GRAM
    }
}

/**
 * Single pure BigDecimal pricing engine shared by Gold Calculator, Silver Calculator,
 * live auto-recalculation, and ShareFormatter.
 */
object PriceCalculator {

    private val HUNDRED = BigDecimal("100")
    private const val MAX_INTEGER_DIGITS = 9
    private const val MAX_DECIMAL_PLACES = 2

    /**
     * Converts a metal rate expressed per [sourceGrams] grams (e.g. 10g or 1000g/kg) into
     * rate per gram, rounded HALF_UP to 2 decimal places.
     */
    fun toPerGramRate(rate: BigDecimal, sourceGrams: BigDecimal): BigDecimal {
        if (rate <= BigDecimal.ZERO || sourceGrams <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        return rate.divide(sourceGrams, 2, RoundingMode.HALF_UP)
    }

    /**
     * Converts a metal rate expressed per [sourceUnit] into rate per gram.
     */
    fun toPerGramRate(rate: BigDecimal, sourceUnit: WeightUnit): BigDecimal =
        toPerGramRate(rate, sourceUnit.gramsFactor)

    /**
     * Computes making charges for ₹-per-unit mode: makingRatePerUnit × weight (in the selected unit).
     */
    fun calculatePerUnitMaking(makingRatePerUnit: BigDecimal, weight: BigDecimal): BigDecimal {
        val cleanRate = if (makingRatePerUnit < BigDecimal.ZERO) BigDecimal.ZERO else makingRatePerUnit
        val cleanWeight = if (weight < BigDecimal.ZERO) BigDecimal.ZERO else weight
        return cleanRate.multiply(cleanWeight).setScale(2, RoundingMode.HALF_UP)
    }

    fun formatCleanNumber(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val stripped = value.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0).toPlainString() else stripped.toPlainString()
    }

    /**
     * Pure single-source calculation for both Gold and Silver.
     *
     * Rules:
     * - weightInGrams = weight × unit.gramsFactor
     * - metalValue = (weightInGrams × ratePerGram) rounded HALF_UP to 2 decimals
     * - makingCharges:
     *     % mode -> (metalValue × makingChargeInput / 100) rounded HALF_UP to 2 decimals
     *     ₹ mode -> (makingChargeInput × weight) rounded HALF_UP to 2 decimals (per selected unit)
     * - gstAmount = ((metalValue + makingCharges) × gstPercent / 100) rounded HALF_UP to 2 decimals
     * - totalPayable = metalValue + makingCharges + gstAmount (sum of rounded lines)
     */
    fun calculate(
        metal: MetalType,
        purityCode: String,
        ratePerGram: BigDecimal,
        isCustomRate: Boolean,
        weight: BigDecimal,
        unit: WeightUnit,
        makingChargeInput: BigDecimal,
        isMakingPercentage: Boolean,
        gstPercent: BigDecimal,
        currency: String = "INR",
        timestampMillis: Long = System.currentTimeMillis(),
        localeFormatters: LocaleFormatters? = null
    ): CalculationResult {
        val cleanRate = ratePerGram.setScale(2, RoundingMode.HALF_UP)
        val nonNegativeWeight = if (weight < BigDecimal.ZERO) BigDecimal.ZERO else weight
        val weightInGrams = nonNegativeWeight.multiply(unit.gramsFactor)

        val metalValue = cleanRate.multiply(weightInGrams).setScale(2, RoundingMode.HALF_UP)

        val cleanMakingInput = if (makingChargeInput < BigDecimal.ZERO) BigDecimal.ZERO else makingChargeInput
        val makingCharges = if (isMakingPercentage) {
            metalValue.multiply(cleanMakingInput).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        } else {
            calculatePerUnitMaking(cleanMakingInput, nonNegativeWeight)
        }

        val subtotal = metalValue.add(makingCharges)
        val cleanGstPercent = if (gstPercent < BigDecimal.ZERO) BigDecimal.ZERO else gstPercent
        val gstAmount = subtotal.multiply(cleanGstPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val totalPayable = metalValue.add(makingCharges).add(gstAmount)

        val purityLabel = if (metal == MetalType.SILVER) {
            MetalCalculator.silverPurityDisplayLabel(purityCode)
        } else {
            purityCode
        }

        return CalculationResult(
            metal = metal,
            purityCode = purityCode,
            purityLabel = purityLabel,
            weight = nonNegativeWeight,
            unit = unit,
            weightInGrams = weightInGrams,
            ratePerGram = cleanRate,
            isCustomRate = isCustomRate,
            makingChargeInput = cleanMakingInput,
            isMakingPercentage = isMakingPercentage,
            gstPercent = cleanGstPercent,
            currency = currency,
            metalValue = metalValue,
            makingCharges = makingCharges,
            subtotal = subtotal,
            gstAmount = gstAmount,
            totalPayable = totalPayable,
            formattedRatePerGram = MetalCalculator.formatMoney(cleanRate, currency, localeFormatters),
            formattedMetalValue = MetalCalculator.formatMoney(metalValue, currency, localeFormatters),
            formattedMakingCharges = MetalCalculator.formatMoney(makingCharges, currency, localeFormatters),
            formattedSubtotal = MetalCalculator.formatMoney(subtotal, currency, localeFormatters),
            formattedGstAmount = MetalCalculator.formatMoney(gstAmount, currency, localeFormatters),
            formattedTotalPayable = MetalCalculator.formatMoney(totalPayable, currency, localeFormatters),
            formattedMakingPerUnitRate = MetalCalculator.formatMoneyTrimZeros(cleanMakingInput, currency, localeFormatters),
            cleanMakingInputText = formatCleanNumber(cleanMakingInput),
            cleanGstPercentText = formatCleanNumber(cleanGstPercent),
            timestampMillis = timestampMillis
        )
    }

    /**
     * Validates and formats Making Charge text input:
     * - Allows digits and at most one decimal point with up to 2 decimal places (>= 0)
     * - In % mode, caps values at 100
     * - In ₹ mode, applies currency comma grouping
     * Returns null if the edit should be rejected.
     */
    fun filterMakingChargeInput(
        newValue: String,
        isPercentage: Boolean,
        currency: String = "INR"
    ): String? {
        val stripped = newValue.replace(",", "").replace(" ", "")
        if (stripped.isEmpty()) return ""
        if (stripped.any { !it.isDigit() && it != '.' }) return null
        if (stripped.count { it == '.' } > 1) return null

        val parts = stripped.split('.', limit = 2)
        val intPart = parts[0]
        val decPart = if (parts.size > 1) parts[1] else ""
        if (intPart.length > MAX_INTEGER_DIGITS || decPart.length > MAX_DECIMAL_PLACES) {
            return null
        }

        val normalized = if (stripped.startsWith(".")) "0$stripped" else stripped
        val numericCheck = normalized.toBigDecimalOrNull() ?: return null
        if (numericCheck < BigDecimal.ZERO) return null

        return if (isPercentage) {
            if (numericCheck > HUNDRED) return null
            normalized
        } else {
            CurrencyFormatter.formatInput(normalized, currency)
        }
    }
}
