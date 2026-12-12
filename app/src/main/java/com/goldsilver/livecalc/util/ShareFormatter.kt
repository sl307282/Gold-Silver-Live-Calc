package com.goldsilver.livecalc.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds plain-text WhatsApp/share-friendly summaries from a pre-computed [CalculationResult].
 */
object ShareFormatter {

    private const val DIVIDER = "━━━━━━━━━━━━━━━━━━"

    fun buildShareText(
        result: CalculationResult,
        metal: MetalType = result.metal
    ): String {
        val header = when (metal) {
            MetalType.GOLD -> "🪙 *Gold Price Calculation*"
            MetalType.SILVER -> "🥈 *Silver Price Calculation*"
        }

        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(result.timestampMillis))

        val purityText = when (metal) {
            MetalType.GOLD -> result.purityCode
            MetalType.SILVER -> MetalCalculator.silverPurityDisplayLabel(result.purityCode)
        }

        val weightText = formatWeight(result.weight, result.unit, result.weightInGrams)

        val rateLabel = if (result.isCustomRate) {
            "Rate (Custom)"
        } else {
            "Rate (${result.purityCode})"
        }

        val makingLabel = if (result.isMakingPercentage) {
            "Making Charges (${formatCleanNumber(result.makingChargeInput)}%)"
        } else {
            val formattedRate = MetalCalculator.formatMoneyTrimZeros(result.makingChargeInput, result.currency)
            "Making Charges ($formattedRate/${result.unit.shortLabel})"
        }

        val gstLabel = "GST (${formatCleanNumber(result.gstPercent)}%)"

        return buildString {
            appendLine(header)
            appendLine(DIVIDER)
            appendLine("📅 Date: $dateText")
            appendLine("✨ Purity: $purityText")
            appendLine("⚖️ Weight: $weightText")
            appendLine("💹 $rateLabel: ${result.formattedRatePerGram} / g")
            appendLine()
            appendLine("📊 *Price Breakdown*")
            appendLine("• Metal Value: ${result.formattedMetalValue}")
            appendLine("• $makingLabel: ${result.formattedMakingCharges}")
            appendLine("• $gstLabel: ${result.formattedGstAmount}")
            appendLine(DIVIDER)
            appendLine("💰 *Total Payable: ${result.formattedTotalPayable}*")
            appendLine(DIVIDER)
            appendLine("_Rates are indicative. Final price may vary by jeweller._")
            append("Calculated with Gold Silver Live Calc")
        }
    }

    internal fun formatWeight(weight: BigDecimal, unit: WeightUnit, weightInGrams: BigDecimal): String {
        val cleanWeight = formatCleanNumber(weight)
        return if (unit == WeightUnit.GRAM) {
            "$cleanWeight g"
        } else {
            val gramsFormatted = formatGrams(weightInGrams)
            "$cleanWeight ${unit.shortLabel} ($gramsFormatted g)"
        }
    }

    internal fun formatCleanNumber(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val stripped = value.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0).toPlainString() else stripped.toPlainString()
    }

    internal fun formatGrams(grams: BigDecimal): String {
        val rounded = if (grams.scale() > 3) grams.setScale(3, RoundingMode.HALF_UP) else grams
        return formatCleanNumber(rounded)
    }
}
