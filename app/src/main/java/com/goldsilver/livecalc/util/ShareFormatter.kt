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
            appendLine("🕒 Date: $dateText")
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

    /**
     * Builds a formatted plain-text WhatsApp/share message for the last updated Gold & Silver rates.
     */
    fun buildLiveRatesShareText(snapshot: LiveRatesShareSnapshot): String {
        val dateText = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
            .format(Date(snapshot.timestampMillis))

        return buildString {
            appendLine("🪙 *Last Updated Gold & Silver Rates*")
            appendLine("🕒 Last Updated: $dateText")
            appendLine(DIVIDER)
            appendLine("✨ *Gold (XAU)*")
            appendLine("• 24K (99.9%): ${snapshot.gold24kRate}")
            appendLine("• 22K (91.6%): ${snapshot.gold22kRate}")
            appendLine("• 18K (75.0%): ${snapshot.gold18kRate}")
            appendLine()
            appendLine("🥈 *Silver (XAG)*")
            appendLine("• Silver 999: ${snapshot.silver999Rate}")
            appendLine(DIVIDER)
            appendLine("_Indicative live rates. GST & making charges extra._")
            append("Shared via Gold Silver Live Calc")
        }
    }

    /**
     * Computes 24K, 22K (24K × 22 / 24), 18K (24K × 18 / 24) gold rates and Silver 999 rates
     * using the user's selected [goldUnit] and [silverUnit] multipliers.
     */
    fun buildLiveRatesSnapshot(
        gold24kPrice: Double,
        silver999Price: Double,
        timestampMillis: Long,
        currency: String = "INR",
        goldUnit: ShareHearGoldUnit = ShareHearGoldUnit.TEN_GRAMS,
        silverUnit: ShareHearSilverUnit = ShareHearSilverUnit.ONE_KG
    ): LiveRatesShareSnapshot {
        val safeGold24k = if (gold24kPrice.isFinite() && gold24kPrice > 0.0) gold24kPrice else 0.0
        val safeSilver999 = if (silver999Price.isFinite() && silver999Price > 0.0) silver999Price else 0.0

        val gold22k = safeGold24k * 22.0 / 24.0
        val gold18k = safeGold24k * 18.0 / 24.0

        fun goldValue(perGram: Double): String =
            "${CurrencyFormatter.formatCurrency(perGram * goldUnit.multiplier, currency)} / ${goldUnit.unitSuffix}"

        fun silverValue(perGram: Double): String =
            "${CurrencyFormatter.formatCurrency(perGram * silverUnit.multiplier, currency)} / ${silverUnit.unitSuffix}"

        return LiveRatesShareSnapshot(
            timestampMillis = timestampMillis,
            currency = currency,
            goldUnit = goldUnit,
            silverUnit = silverUnit,
            gold24kRate = goldValue(safeGold24k),
            gold22kRate = goldValue(gold22k),
            gold18kRate = goldValue(gold18k),
            silver999Rate = silverValue(safeSilver999)
        )
    }
}

data class LiveRatesShareSnapshot(
    val timestampMillis: Long,
    val currency: String,
    val goldUnit: ShareHearGoldUnit,
    val silverUnit: ShareHearSilverUnit,
    val gold24kRate: String,
    val gold22kRate: String,
    val gold18kRate: String,
    val silver999Rate: String
)
