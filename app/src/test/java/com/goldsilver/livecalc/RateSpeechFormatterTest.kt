package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.LocalizedContextProvider
import com.goldsilver.livecalc.util.RateSpeechFormatter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(Locale.Builder().setLanguage("en").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("English"))
        assertEquals(Locale.Builder().setLanguage("hi").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("Hindi"))
        assertEquals(Locale.Builder().setLanguage("gu").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("gu-IN"))
        assertEquals(Locale.Builder().setLanguage("mr").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("mr"))
        assertEquals(Locale.Builder().setLanguage("bn").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("bn"))
        assertEquals(Locale.Builder().setLanguage("pa").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("pa"))
        assertEquals(Locale.Builder().setLanguage("ar").setRegion("SA").build(), RateSpeechFormatter.resolvePreferredTtsLocale("Arabic"))
        assertEquals(Locale.Builder().setLanguage("en").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("ta"))
        assertEquals(Locale.Builder().setLanguage("en").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale("Spanish"))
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

    @Test
    fun buildSpokenRateScript_indianRegionalLanguagesGenerateLocalizedScripts() {
        val cases = listOf(
            Triple("Gujarati", "gu", '\u0A80'..'\u0AFF'),
            Triple("Marathi", "mr", '\u0900'..'\u097F'),
            Triple("Bengali", "bn", '\u0980'..'\u09FF'),
            Triple("Punjabi", "pa", '\u0A00'..'\u0A7F')
        )
        for ((languageName, expectedTag, scriptRange) in cases) {
            val script = RateSpeechFormatter.buildSpokenRateScript(
                gold24kPrice = 13516.6,
                silver999Price = 195.0,
                timestampMillis = fixedSaturdayTimestamp(),
                currency = "INR",
                language = languageName
            )
            assertEquals(expectedTag, script.languageTag)
            assertEquals(Locale(expectedTag, "IN"), script.targetTtsLocale)
            assertEquals(5, script.lines.size)
            assertEquals(5, script.englishFallbackLines.size)
            assertTrue("Expected no clock time in ${script.lines[0].text}", !script.lines[0].text.contains("4:15"))
            assertTrue(
                "Expected script $scriptRange in '${script.lines[0].text}'",
                script.lines[0].text.any { it in scriptRange }
            )
            val spokenAmount = RateSpeechFormatter.formatSpokenAmount(135166.40, "INR", expectedTag)
            assertTrue("Expected script $scriptRange in '$spokenAmount'", spokenAmount.any { it in scriptRange })
            assertTrue("Expected Indian digits in '$spokenAmount'", spokenAmount.contains("1") && spokenAmount.contains("35") && spokenAmount.contains("166"))
        }
    }

    @Test
    fun localization_indianLanguagesOrderedFirstAndResolveTags() {
        val indianTags = LocalizedContextProvider.INDIAN_AND_DEFAULT_LANGUAGES.map { it.tag to it.endonym }
        assertEquals(
            listOf(
                "en" to "English",
                "hi" to "हिन्दी",
                "gu" to "ગુજરાતી",
                "mr" to "मराठी",
                "bn" to "বাংলা",
                "pa" to "ਪੰਜਾਬੀ"
            ),
            indianTags
        )
        val globalTags = LocalizedContextProvider.GLOBAL_LANGUAGES.map { it.tag to it.endonym }
        assertEquals(listOf("ar" to "العربية"), globalTags)
        assertEquals(7, LocalizedContextProvider.SUPPORTED_LANGUAGES.size)
        assertTrue(LocalizedContextProvider.isRtl("ar"))
        assertFalse(LocalizedContextProvider.isRtl("hi"))
    }

    @Test
    fun localization_removedLanguagesFallBackCleanlyToEnglish() {
        val removedInputs = listOf(
            "Spanish", "es", "es-ES",
            "French", "fr", "fr-FR",
            "Portuguese", "pt", "pt_BR",
            "Indonesian", "id", "in", "id-ID",
            "Tamil", "ta", "te", "kn", "ml"
        )
        for (removed in removedInputs) {
            assertEquals("en", LocalizedContextProvider.normalizeTag(removed))
            assertEquals("en", RateSpeechFormatter.normalizeLanguageCode(removed))
            assertEquals(Locale.Builder().setLanguage("en").setRegion("IN").build(), RateSpeechFormatter.resolvePreferredTtsLocale(removed))
            val script = RateSpeechFormatter.buildSpokenRateScript(
                gold24kPrice = 13516.6,
                silver999Price = 195.0,
                timestampMillis = fixedSaturdayTimestamp(),
                currency = "INR",
                language = removed
            )
            assertEquals("en", script.languageTag)
            assertTrue(script.lines[0].text.startsWith("Namaste."))
        }
    }

    @Test
    fun buildSpokenRateScript_attachesTtsMoneyAndMeasureSpans_andRespectsCurrencyTax() {
        val aedScript = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 457.61,
            silver999Price = 5.80,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "AED",
            language = "ar",
            goldUnit = ShareHearGoldUnit.TEN_GRAMS,
            silverUnit = ShareHearSilverUnit.ONE_KG
        )
        assertEquals("ar", aedScript.languageTag)
        assertTrue(aedScript.lines[1].moneySpans.any { it.currencyCode == "AED" && it.integerPart == 4576L })
        assertTrue(aedScript.lines[1].measureSpans.any { it.number == 10L && it.unit == "gram" })
        assertTrue(aedScript.lines[4].text.contains("ضريبة القيمة المضافة"))

        val usdScript = RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = 124.61,
            silver999Price = 1.58,
            timestampMillis = fixedSaturdayTimestamp(),
            currency = "USD",
            language = "en",
            goldUnit = ShareHearGoldUnit.ONE_OUNCE,
            silverUnit = ShareHearSilverUnit.ONE_GRAM
        )
        assertTrue(usdScript.lines[1].moneySpans.any { it.currencyCode == "USD" })
        assertTrue(usdScript.lines[1].measureSpans.any { it.number == 1L && it.unit == "ounce" })
        assertTrue(usdScript.lines[4].text.contains("tax"))
    }
}
