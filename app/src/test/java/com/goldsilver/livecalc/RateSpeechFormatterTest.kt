package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.RateSpeechFormatter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class RateSpeechFormatterTest {

    private fun fixedSaturdayTimestamp(): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 12, 16, 15, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun formatSpokenAmount_inrUsesIndianUnitsInEnglishAndHindi() {
        assertEquals(
            "1 lakh 35 thousand 166 rupees",
            RateSpeechFormatter.formatSpokenAmount(135166.40, "INR", "en")
        )
        assertEquals(
            "1 लाख 35 हज़ार 166 रुपये",
            RateSpeechFormatter.formatSpokenAmount(135166.40, "INR", "hi")
        )
        assertEquals(
            "1 crore 25 lakh rupees",
            RateSpeechFormatter.formatSpokenAmount(12500000.0, "INR", "en")
        )
        assertEquals(
            "12 thousand 500 rupees",
            RateSpeechFormatter.formatSpokenAmount(12500.0, "INR", "en")
        )
        assertEquals(
            "1 rupee",
            RateSpeechFormatter.formatSpokenAmount(1.0, "INR", "en")
        )
    }

    @Test
    fun resolvePreferredTtsLocale_mapsAppAndRegionalIndianLanguages() {
        assertEquals(Locale("en", "IN"), RateSpeechFormatter.resolvePreferredTtsLocale("English"))
        assertEquals(Locale("hi", "IN"), RateSpeechFormatter.resolvePreferredTtsLocale("Hindi"))
        assertEquals(Locale("gu", "IN"), RateSpeechFormatter.resolvePreferredTtsLocale("gu-IN"))
        assertEquals(Locale("ta", "IN"), RateSpeechFormatter.resolvePreferredTtsLocale("ta"))
        assertEquals(Locale("te", "IN"), RateSpeechFormatter.resolvePreferredTtsLocale("te"))
        assertEquals(Locale("es", "ES"), RateSpeechFormatter.resolvePreferredTtsLocale("Spanish"))
        assertEquals(Locale("fr", "FR"), RateSpeechFormatter.resolvePreferredTtsLocale("French"))
    }

    @Test
    fun buildSpokenRateScript_englishContainsAll5DateOnlyLinesInOrder() {
        val script = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 13516.6,
            silver999Price = 195.0,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "INR",
            language = "English",
            gstIncluded = false
        )

        assertEquals(5, script.lines.size)
        assertEquals(
            "Namaste. Gold and silver rates as of 12 December 2026.",
            script.lines[0].text
        )
        assertEquals("24 karat gold, 10 grams: 1 lakh 35 thousand 166 rupees.", script.lines[1].text)
        // 22K: 13516.6 * 22 / 24 * 10 = 123902.166 -> rounds to 123902
        assertEquals("22 karat gold, 10 grams: 1 lakh 23 thousand 902 rupees.", script.lines[2].text)
        // 18K: 13516.6 * 18 / 24 * 10 = 101374.5 -> rounds to 101375
        assertEquals("18 karat gold, 10 grams: 1 lakh 1 thousand 375 rupees.", script.lines[3].text)
        assertEquals(
            "Silver 999, 1 kilogram: 1 lakh 95 thousand rupees. Rates exclude GST and making charges.",
            script.lines[4].text
        )
    }

    @Test
    fun buildSpokenRateScript_hindiGeneratesHindiLinesAndEnglishFallbackLines() {
        val script = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 13516.6,
            silver999Price = 195.0,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "INR",
            language = "Hindi"
        )

        assertEquals("hi", script.languageTag)
        assertEquals(Locale("hi", "IN"), script.targetTtsLocale)
        assertEquals(5, script.lines.size)
        assertTrue(script.lines[0].text.startsWith("नमस्ते।"))
        assertTrue(!script.lines[0].text.contains("4:15"))
        assertTrue(script.lines[1].text.contains("1 लाख 35 हज़ार 166 रुपये"))
        assertEquals(5, script.englishFallbackLines.size)
        assertTrue(script.englishFallbackLines[0].text.startsWith("Namaste."))
        assertTrue(!script.englishFallbackLines[0].text.contains("PM"))
    }

    @Test
    fun buildSpokenRateScript_customGoldAndSilverUnitsUpdatePhrasingAndAmounts() {
        val customScript = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 10000.0,
            silver999Price = 165.11,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "INR",
            language = "English",
            goldUnit = ShareHearGoldUnit.ONE_TOLA,
            silverUnit = ShareHearSilverUnit.HUNDRED_GRAMS
        )

        // 10000 * 11.6638 = 116638
        assertEquals("24 karat gold, 1 tola: 1 lakh 16 thousand 638 rupees.", customScript.lines[1].text)
        // 165.11 * 100 = 16511
        assertEquals(
            "Silver 999, 100 grams: 16 thousand 511 rupees. Rates exclude GST and making charges.",
            customScript.lines[4].text
        )

        val oneGramScript = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 12916.15,
            silver999Price = 165.11,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "INR",
            language = "English",
            goldUnit = ShareHearGoldUnit.ONE_GRAM,
            silverUnit = ShareHearSilverUnit.ONE_GRAM,
            gstIncluded = true
        )
        assertEquals("24 karat gold, 1 gram: 12 thousand 916 rupees.", oneGramScript.lines[1].text)
        assertEquals(
            "Silver 999, 1 gram: 165 rupees. Rates include GST and exclude making charges.",
            oneGramScript.lines[4].text
        )
    }

    @Test
    fun shareRateUnits_fromPrefDefaultsCleanly() {
        assertEquals(ShareHearGoldUnit.TEN_GRAMS, ShareHearGoldUnit.fromPref(null))
        assertEquals(ShareHearGoldUnit.ONE_OUNCE, ShareHearGoldUnit.fromPref("1 oz"))
        assertEquals(ShareHearSilverUnit.ONE_KG, ShareHearSilverUnit.fromPref("invalid"))
        assertEquals(ShareHearSilverUnit.TEN_GRAMS, ShareHearSilverUnit.fromPref("10 g"))
    }
}
