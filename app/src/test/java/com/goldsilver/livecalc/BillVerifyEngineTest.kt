package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.BillFairnessVerdict
import com.goldsilver.livecalc.util.BillVerifyEngine
import com.goldsilver.livecalc.util.IndianCurrencyFormatter
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillVerifyEngineTest {

    @Test
    fun defaultHuidAndOptions_matchSpec() {
        assertEquals("53.10", BillVerifyEngine.defaultHuidInput(MetalType.GOLD))
        assertEquals("0", BillVerifyEngine.defaultHuidInput(MetalType.SILVER))
        assertEquals(6, BillVerifyEngine.PURITY_OPTIONS.size)
        assertEquals(listOf("24K", "22K", "18K", "14K"), BillVerifyEngine.GOLD_OPTIONS.map { it.purityCode })
        assertEquals(MetalType.GOLD, BillVerifyEngine.DEFAULT_OPTION.metal)
        assertEquals("22K", BillVerifyEngine.DEFAULT_OPTION.purityCode)
    }

    @Test
    fun verifyBill_guardsAgainstZeroOrInvalidInputs() {
        assertNull(BillVerifyEngine.verifyBill(MetalType.GOLD, "22K", 0.0, 12000.0, 140000.0, true, 0.0, 53.1))
        assertNull(BillVerifyEngine.verifyBill(MetalType.GOLD, "22K", 10.0, 0.0, 140000.0, true, 0.0, 53.1))
        assertNull(BillVerifyEngine.verifyBill(MetalType.GOLD, "22K", 10.0, 12000.0, 0.0, true, 0.0, 53.1))
    }

    @Test
    fun verifyBill_withGstAndExtras_reverseEngineersExactMakingChargeAndCounterOffer() {
        // Known bill construction:
        // W=10g, R=12000 => vMetal=120000
        // Suppose actual MC=12% => 14400; Stone=2500; HUID=53.10
        // Pretax = 120000 + 14400 + 2500 + 53.10 = 136953.10
        // Quoted B = 136953.10 * 1.03 = 141061.693
        val quoted = BigDecimal("141061.693")
        val audit = BillVerifyEngine.verifyBill(
            metal = MetalType.GOLD,
            purityCode = "22K",
            weightGrams = BigDecimal("10.0"),
            boardRatePerGram = BigDecimal("12000.0"),
            quotedFinalBill = quoted,
            gstIncluded = true,
            stoneValue = BigDecimal("2500.0"),
            huidFee = BigDecimal("53.10")
        )

        assertNotNull(audit)
        audit!!
        assertEquals(120000.0, audit.vMetal.toDouble(), 0.01)
        assertEquals(134400.0, audit.vPretax.toDouble(), 0.01)
        assertEquals(14400.0, audit.mcAmount.toDouble(), 0.01)
        assertEquals(1440.0, audit.mcPerGram.toDouble(), 0.01)
        assertEquals(12.0, audit.mcPercent.toDouble(), 0.01)
        assertEquals(BillFairnessVerdict.STANDARD_MARKET, audit.verdict)

        val counter = BillVerifyEngine.computeCounterOffer(audit, targetMcPercent = BigDecimal("8.0"))
        assertEquals(136117.69, counter.fairBill.toDouble(), 0.02)
        assertEquals(quoted.toDouble() - 136117.693, counter.potentialSavings.toDouble(), 0.02)
    }

    @Test
    fun verifyBill_withoutGst_skipsGstDivisor() {
        val audit = BillVerifyEngine.verifyBill(
            metal = MetalType.SILVER,
            purityCode = "999",
            weightGrams = BigDecimal("100.0"),
            boardRatePerGram = BigDecimal("165.0"),
            quotedFinalBill = BigDecimal("19800.0"),
            gstIncluded = false,
            stoneValue = BigDecimal.ZERO,
            huidFee = BigDecimal.ZERO
        )!!
        assertEquals(0.0, audit.estimatedGst.toDouble(), 0.001)
        assertEquals(3300.0, audit.mcAmount.toDouble(), 0.01)
        assertEquals(33.0, audit.mcPerGram.toDouble(), 0.01)
        assertEquals(20.0, audit.mcPercent.toDouble(), 0.01)
        assertEquals(BillFairnessVerdict.STANDARD_MARKET, audit.verdict)
    }

    @Test
    fun classifyVerdict_matchesGoldAndSilverThresholds() {
        assertEquals(BillFairnessVerdict.CHECK_WEIGHT_PURITY, BillVerifyEngine.classifyVerdict(MetalType.GOLD, BigDecimal("-0.5")))
        assertEquals(BillFairnessVerdict.GREAT_DEAL, BillVerifyEngine.classifyVerdict(MetalType.GOLD, BigDecimal("8.0")))
        assertEquals(BillFairnessVerdict.STANDARD_MARKET, BillVerifyEngine.classifyVerdict(MetalType.GOLD, BigDecimal("12.0")))
        assertEquals(BillFairnessVerdict.HIGH_DESIGNER, BillVerifyEngine.classifyVerdict(MetalType.GOLD, BigDecimal("18.0")))
        assertEquals(BillFairnessVerdict.OVERCHARGED, BillVerifyEngine.classifyVerdict(MetalType.GOLD, BigDecimal("24.0")))

        assertEquals(BillFairnessVerdict.CHECK_WEIGHT_PURITY, BillVerifyEngine.classifyVerdict(MetalType.SILVER, BigDecimal("-1.0")))
        assertEquals(BillFairnessVerdict.GREAT_DEAL, BillVerifyEngine.classifyVerdict(MetalType.SILVER, BigDecimal("15.0")))
        assertEquals(BillFairnessVerdict.STANDARD_MARKET, BillVerifyEngine.classifyVerdict(MetalType.SILVER, BigDecimal("22.0")))
        assertEquals(BillFairnessVerdict.HIGH_DESIGNER, BillVerifyEngine.classifyVerdict(MetalType.SILVER, BigDecimal("32.0")))
        assertEquals(BillFairnessVerdict.OVERCHARGED, BillVerifyEngine.classifyVerdict(MetalType.SILVER, BigDecimal("40.0")))
    }

    @Test
    fun formatIndianDecimalInputWithMapping_handlesIntegersAndDecimalsAccurately() {
        val mapping = IndianCurrencyFormatter.formatIndianDecimalInputWithMapping("142500.75")
        assertEquals("1,42,500.75", mapping.formattedText)
        assertEquals(mapping.formattedText.length, mapping.originalToTransformed["142500.75".length])
        assertEquals("142500.75".length, mapping.transformedToOriginal[mapping.formattedText.length])
    }

    @Test
    fun buildBillAuditShareText_matchesFormattedTemplateAndConditionalLines() {
        val audit = BillVerifyEngine.verifyBill(
            metal = MetalType.GOLD,
            purityCode = "22K",
            weightGrams = BigDecimal("10.0"),
            boardRatePerGram = BigDecimal("12000.0"),
            quotedFinalBill = BigDecimal("141061.693"),
            gstIncluded = true,
            stoneValue = BigDecimal("2500.0"),
            huidFee = BigDecimal("53.10")
        )!!
        val counter = BillVerifyEngine.computeCounterOffer(audit, targetMcPercent = BigDecimal("8.0"))
        val fmt = LocaleFormatters.forTagAndCurrency("en", "INR")
        val templates = testShareTemplates()

        val shareText = ShareFormatter.buildBillAuditShareText(
            audit = audit,
            counterOffer = counter,
            verdictTitle = "Standard Market Rate",
            purityLabel = "Gold 22K (916)",
            formatters = fmt,
            templates = templates
        )

        assertTrue(shareText.contains("🧾 *Jewellery Bill Audit — Gold & Silver Live Calc*"))
        assertTrue(shareText.contains("Metal & Purity: Gold 22K (916)"))
        assertTrue(shareText.contains("Net Metal Weight (g): 10 g"))
        assertTrue(shareText.contains("Board Rate: ₹12,000.00 / g"))
        assertTrue(shareText.contains("Standard Market Rate (Implied MC: 12.0% | ₹1,440.00/g)"))
        assertTrue(shareText.contains("• Stone / Diamond Value: ₹2,500.00"))
        assertTrue(shareText.contains("• HUID / Hallmarking Fee: ₹53.10"))
        assertTrue(shareText.contains("• GST (3%):"))
        assertTrue(shareText.contains("*Negotiation Target (8.0% MC)*"))
        assertTrue(shareText.contains("• Potential Savings:"))
        assertTrue(shareText.endsWith("Verified via Gold & Silver Live Calc"))

        val cleanAudit = BillVerifyEngine.verifyBill(
            metal = MetalType.SILVER,
            purityCode = "999",
            weightGrams = BigDecimal("50.0"),
            boardRatePerGram = BigDecimal("160.0"),
            quotedFinalBill = BigDecimal("8400.0"),
            gstIncluded = false,
            stoneValue = BigDecimal.ZERO,
            huidFee = BigDecimal.ZERO
        )!!
        val cleanCounter = BillVerifyEngine.computeCounterOffer(cleanAudit, targetMcPercent = BigDecimal("8.0"))
        val cleanShare = ShareFormatter.buildBillAuditShareText(
            audit = cleanAudit,
            counterOffer = cleanCounter,
            verdictTitle = "Great Deal / Low Making",
            purityLabel = "Silver 999 (Fine)",
            formatters = fmt,
            templates = templates
        )
        assertFalse(cleanShare.contains("Stone / Diamond Value"))
        assertFalse(cleanShare.contains("HUID / Hallmarking Fee"))
        assertFalse(cleanShare.contains("GST (3%)"))
        assertFalse(cleanShare.contains("Potential Savings"))
    }
}
