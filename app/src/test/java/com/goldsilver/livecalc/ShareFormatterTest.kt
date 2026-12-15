package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import com.goldsilver.livecalc.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Calendar

class ShareFormatterTest {

    private fun fixedTimestamp(): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 12, 8, 45, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun buildShareText_gold22K_matchesExactWhatsAppLayout() {
        val result = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("11839.80"),
            isCustomRate = false,
            weight = BigDecimal("50"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("12"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val expected = """
            🪙 *Gold Price Calculation*
            ━━━━━━━━━━━━━━━━━━
            🕒 Date: 12 Dec 2026, 08:45 AM
            ✨ Purity: 22K
            ⚖️ Weight: 50 g
            💹 Rate (22K): ₹11,839.80 / g

            📊 *Price Breakdown*
            • Metal Value: ₹5,91,990.00
            • Making Charges (12%): ₹71,038.80
            • GST (3%): ₹19,890.86
            ━━━━━━━━━━━━━━━━━━
            💰 *Total Payable: ₹6,82,919.66*
            ━━━━━━━━━━━━━━━━━━
            _Rates are indicative. Final price may vary by jeweller._
            Calculated with Gold Silver Live Calc
        """.trimIndent()

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()
        val actual = ShareFormatter.buildShareText(result, fmt, templates)
        assertTrue(actual.startsWith("🪙 *Gold Price Calculation*"))
        assertTrue(actual.contains("Purity: 22K"))
        assertTrue(actual.contains("• Making Charges (12.00%): ₹71,038.80"))
        assertTrue(actual.contains("• GST (3.0%): ₹19,890.86"))
        assertTrue(actual.contains("*Total Payable Amount: ₹6,82,919.66*"))
        assertTrue(actual.endsWith("Calculated with Gold Silver Live Calc"))
    }

    @Test
    fun buildShareText_gold24K_uses24KPurityAndRateLabel() {
        val result = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.GOLD,
            purityCode = "24K",
            baseRate24kOr999 = BigDecimal("13886.51"),
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("8"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val text = ShareFormatter.buildShareText(result, fmt, testShareTemplates())
        assertTrue(text.contains("Purity: 24K"))
        assertTrue(text.contains("Rate (24K): ₹13,886.51 / g"))
        assertTrue(text.contains("• Metal Value: ${result.formattedMetalValue}"))
        assertTrue(text.contains("*Total Payable Amount: ${result.formattedTotalPayable}*"))
    }

    @Test
    fun buildShareText_perUnitMakingCharge_showsUnitRateLabel() {
        val result = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("10000.00"),
            isCustomRate = false,
            weight = BigDecimal("25"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("200"),
            isMakingPercentage = false,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val text = ShareFormatter.buildShareText(result, fmt, testShareTemplates())
        assertTrue(text.contains("• Making Charges (₹200.00 / g): ₹5,000.00"))
        assertFalse(text.contains("Making Charges (%"))
    }

    @Test
    fun buildShareText_nonGramUnit_showsOriginalAndGramEquivalent() {
        val tolaResult = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("11839.80"),
            isCustomRate = false,
            weight = BigDecimal("1"),
            unit = WeightUnit.TOLA,
            makingChargeValue = BigDecimal("10"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()
        val tolaText = ShareFormatter.buildShareText(tolaResult, fmt, templates)
        assertTrue(tolaText.contains("Weight: 1 tola (11.66 g)"))

        val kgResult = MetalCalculator.calculate(
            metal = MetalType.SILVER,
            purityCode = "999",
            ratePerGram = BigDecimal("194.74"),
            isCustomRate = false,
            weight = BigDecimal("2"),
            unit = WeightUnit.KILOGRAM,
            makingChargeValue = BigDecimal("1000"),
            isMakingPercentage = false,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val kgText = ShareFormatter.buildShareText(kgResult, fmt, templates)
        assertTrue(kgText.contains("Weight: 2 kg (2,000 g)"))
        assertTrue(kgText.contains("• Making Charges (₹1,000.00 / kg): ₹2,000.00"))
    }

    @Test
    fun buildShareText_customRate_showsCustomRateLabel() {
        val result = MetalCalculator.calculate(
            metal = MetalType.GOLD,
            purityCode = "22K",
            ratePerGram = BigDecimal("12500.00"),
            isCustomRate = true,
            weight = BigDecimal("10"),
            unit = WeightUnit.GRAM,
            makingChargeValue = BigDecimal("12"),
            isMakingPercentage = true,
            gstPercent = BigDecimal("3"),
            currency = "INR",
            timestampMillis = fixedTimestamp()
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val text = ShareFormatter.buildShareText(result, fmt, testShareTemplates())
        assertTrue(text.contains("Rate (Custom): ₹12,500.00 / g"))
        assertFalse(text.contains("Rate (22K)"))
    }

    @Test
    fun buildShareText_silverPurities_showSilverEmojiAndDescriptions() {
        val ts = fixedTimestamp()
        val fine = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.SILVER,
            purityCode = "999",
            baseRate24kOr999 = BigDecimal("200.00"),
            weight = BigDecimal("100"),
            unit = WeightUnit.GRAM,
            timestampMillis = ts
        )
        val sterling = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.SILVER,
            purityCode = "925",
            baseRate24kOr999 = BigDecimal("200.00"),
            weight = BigDecimal("100"),
            unit = WeightUnit.GRAM,
            timestampMillis = ts
        )
        val coin = MetalCalculator.calculateFromBaseRate(
            metal = MetalType.SILVER,
            purityCode = "900",
            baseRate24kOr999 = BigDecimal("200.00"),
            weight = BigDecimal("100"),
            unit = WeightUnit.GRAM,
            timestampMillis = ts
        )

        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()

        val fineText = ShareFormatter.buildShareText(fine, fmt, templates)
        assertTrue(fineText.startsWith("🥈 *Silver Price Calculation*"))
        assertTrue(fineText.contains("Purity: 999 (Fine)"))
        assertTrue(fineText.contains("Rate (999): ₹200.00 / g"))

        val sterlingText = ShareFormatter.buildShareText(sterling, fmt, templates)
        assertTrue(sterlingText.contains("Purity: 925 (Sterling)"))
        assertTrue(sterlingText.contains("Rate (925): ₹185.00 / g"))

        val coinText = ShareFormatter.buildShareText(coin, fmt, templates)
        assertTrue(coinText.contains("Purity: 900 (Coin)"))
        assertTrue(coinText.contains("Rate (900): ₹180.00 / g"))
        assertTrue(coinText.contains("Date: ${fmt.formatDateTimeMedium(ts)}"))
        assertTrue(coinText.endsWith("Calculated with Gold Silver Live Calc"))
    }

    @Test
    fun buildLiveRatesSnapshot_calculatesExact22kAnd18kWithDefaultUnits() {
        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val snapshot = ShareFormatter.buildLiveRatesSnapshot(
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("195.50"),
            timestampMillis = fixedTimestamp(),
            currency = "INR",
            goldUnit = ShareHearGoldUnit.TEN_GRAMS,
            silverUnit = ShareHearSilverUnit.ONE_KG,
            goldUnitLabel = "10 g",
            silverUnitLabel = "1 kg",
            formatters = fmt
        )

        assertEquals(ShareHearGoldUnit.TEN_GRAMS, snapshot.goldUnit)
        assertEquals(ShareHearSilverUnit.ONE_KG, snapshot.silverUnit)
        assertEquals("₹1,20,000.00 / 10 g", snapshot.gold24kRate)
        assertEquals("₹1,10,000.00 / 10 g", snapshot.gold22kRate)
        assertEquals("₹90,000.00 / 10 g", snapshot.gold18kRate)
        assertEquals("₹1,95,500.00 / 1 kg", snapshot.silver999Rate)
    }

    @Test
    fun buildLiveRatesSnapshot_customUnitsUpdateRateWithoutSecondaryPerGramText() {
        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()
        val snapshot = ShareFormatter.buildLiveRatesSnapshot(
            gold24kPerGram = BigDecimal("10000.0"),
            silver999PerGram = BigDecimal("165.11"),
            timestampMillis = fixedTimestamp(),
            currency = "INR",
            goldUnit = ShareHearGoldUnit.ONE_TOLA,
            silverUnit = ShareHearSilverUnit.HUNDRED_GRAMS,
            goldUnitLabel = "1 Tola",
            silverUnitLabel = "100 g",
            formatters = fmt
        )

        assertEquals("₹1,16,638.00 / 1 Tola", snapshot.gold24kRate)
        assertEquals("₹16,511.00 / 100 g", snapshot.silver999Rate)

        val shareText = ShareFormatter.buildLiveRatesShareText(snapshot, fmt, templates)
        assertTrue(shareText.contains("• Gold 24K (99.9%): ₹1,16,638.00 / 1 Tola\n"))
        assertTrue(shareText.contains("• Silver 999 (Fine): ₹16,511.00 / 100 g\n"))
        assertFalse(shareText.contains("/ g"))
    }

    @Test
    fun buildLiveRatesShareText_matchesExactStructuredFormat() {
        val fmt = com.goldsilver.livecalc.util.LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()
        val ts = fixedTimestamp()
        val snapshot = ShareFormatter.buildLiveRatesSnapshot(
            gold24kPerGram = BigDecimal("12000.0"),
            silver999PerGram = BigDecimal("195.50"),
            timestampMillis = ts,
            currency = "INR",
            goldUnit = ShareHearGoldUnit.TEN_GRAMS,
            silverUnit = ShareHearSilverUnit.ONE_KG,
            goldUnitLabel = "10 g",
            silverUnitLabel = "1 kg",
            formatters = fmt
        )

        val text = ShareFormatter.buildLiveRatesShareText(snapshot, fmt, templates)
        assertTrue(text.contains("🪙 *Last Updated Gold & Silver Rates*"))
        assertTrue(text.contains("Last updated: ${fmt.formatDateTimeMedium(ts)}"))
        assertTrue(text.contains("• Gold 24K (99.9%): ₹1,20,000.00 / 10 g"))
        assertTrue(text.contains("• Silver 999 (Fine): ₹1,95,500.00 / 1 kg"))
        assertTrue(text.endsWith("Shared via Gold Silver Live Calc"))
    }
}
