package com.goldsilver.livecalc

import com.goldsilver.livecalc.util.LocaleFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.math.BigDecimal
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale

class LocaleFormattersTest {

    private fun sampleTimestamp(): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 12, 16, 15, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun formatCurrency_enforcesLatinDigitsAndCorrectGroupingForAllCurrenciesAndLocales() {
        val tags = listOf("en", "hi", "gu", "mr", "bn", "pa", "ar")
        for (tag in tags) {
            val inrFmt = LocaleFormatters.forTagAndCurrency(tag, "INR")
            val inrVal = inrFmt.formatCurrency(BigDecimal("129108.70"), decimals = 2, isolateRtl = false)
            assertEquals("Expected Indian grouping for $tag", "₹1,29,108.70", inrVal)

            val aedFmt = LocaleFormatters.forTagAndCurrency(tag, "AED")
            val aedVal = aedFmt.formatCurrency(BigDecimal("4576.10"), decimals = 2, isolateRtl = false)
            assertTrue("Expected AED prefix and 3-digit grouping in $aedVal", aedVal.startsWith("AED ") && aedVal.contains("4,576.10"))

            val usdFmt = LocaleFormatters.forTagAndCurrency(tag, "USD")
            val usdVal = usdFmt.formatCurrency(BigDecimal("1246.10"), decimals = 2, isolateRtl = false)
            assertTrue("Expected Latin digits in USD output $usdVal for $tag", usdVal.contains("1,246.10") && usdVal.contains("$"))
        }
    }

    @Test
    fun formatCurrency_isolatesRtlWithLriPdiForArabicOnly() {
        val arFmt = LocaleFormatters.forTagAndCurrency("ar", "AED")
        val isolated = arFmt.formatCurrency(BigDecimal("457.61"))
        assertTrue(arFmt.isRtl)
        assertTrue(isolated.startsWith("\u2066"))
        assertTrue(isolated.endsWith("\u2069"))

        val enFmt = LocaleFormatters.forTagAndCurrency("en", "INR")
        val nonIsolated = enFmt.formatCurrency(BigDecimal("12910.87"))
        assertFalse(enFmt.isRtl)
        assertEquals("₹12,910.87", nonIsolated)
    }

    @Test
    fun formatDatesAndPercent_produceNonEmptyLocalizedStringsAndReuseCache() {
        val ts = sampleTimestamp()
        val f1 = LocaleFormatters.forTagAndCurrency("hi", "INR")
        val f2 = LocaleFormatters.forTagAndCurrency("hi", "INR")
        assertTrue(f1 === f2)

        val dateTime = f1.formatDateTimeMedium(ts, ZoneId.of("Asia/Kolkata"))
        val shortDate = f1.formatShortMonthDay(ts, ZoneId.of("Asia/Kolkata"))
        val pct = f1.formatPercent(BigDecimal("2.35"), decimals = 2, signed = true, isolateRtl = false)

        assertTrue(dateTime.contains("2026"))
        assertTrue(shortDate.contains("12"))
        assertTrue(pct.startsWith("+") && pct.contains("2.35") && pct.contains("%"))
    }

    @Test
    fun arabicMediumDate_hasNoRightToLeftMarksThatReorderIt() {
        val millis = java.time.LocalDate.of(2026, 12, 15).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        val date = LocaleFormatters.forTagAndCurrency("ar", "INR").formatDateMedium(millis, java.time.ZoneOffset.UTC)
        assertEquals("\u206615/12/2026\u2069", date)
        val dateTime = LocaleFormatters.forTagAndCurrency("ar", "INR").formatDateTimeMedium(millis, java.time.ZoneOffset.UTC)
        assertTrue(dateTime, dateTime.startsWith("\u206615/12/2026"))
    }

    @Test
    fun arabicUnit_followsTheNumberInReadingOrder() {
        val arabic = LocaleFormatters.forTagAndCurrency("ar", "INR")
        assertEquals("\u2067\u206615.97\u2069 جم\u2069", arabic.formatWeight(15.97, "جم"))
        assertEquals("\u2067\u2066₹11,593\u2069 / جم\u2069", arabic.formatRatePerUnit(BigDecimal("11593"), "جم", 0))
        assertEquals("\u206615.97 oz\u2069", arabic.formatWeight(15.97, "oz"))
        assertEquals("15.97 g", LocaleFormatters.forTagAndCurrency("en", "INR").formatWeight(15.97, "g"))
    }

    /** "%d" prints the language's own digits (२, ২), so counts must use "%s". */
    @Test
    fun strings_neverFormatNumbersWithLocaleDigits() {
        val localeDigits = Regex("%(\\d+\\$)?[-,.0-9]*[df]|[०-९০-৯੦-੯૦-૯٠-٩]")
        val files = File("src/main/res").listFiles { dir -> dir.name.startsWith("values") }.orEmpty()
            .map { File(it, "strings.xml") }
            .filter { it.exists() }
        assertEquals(7, files.size)
        files.forEach { file ->
            val bad = file.readLines().filter { "formatted=\"false\"" !in it && localeDigits.containsMatchIn(it.replace("%%", "")) }
            assertEquals("Locale digits in ${file.path}", emptyList<String>(), bad)
        }
    }

    /** Look-alike letters from another script break a word on screen. */
    @Test
    fun strings_useOnlyTheirOwnScript() {
        val scripts = mapOf(
            "values" to null,
            "values-hi" to Character.UnicodeScript.DEVANAGARI,
            "values-mr" to Character.UnicodeScript.DEVANAGARI,
            "values-gu" to Character.UnicodeScript.GUJARATI,
            "values-bn" to Character.UnicodeScript.BENGALI,
            "values-pa" to Character.UnicodeScript.GURMUKHI,
            "values-ar" to Character.UnicodeScript.ARABIC
        )
        val shared = setOf(
            Character.UnicodeScript.LATIN, Character.UnicodeScript.COMMON, Character.UnicodeScript.INHERITED
        )
        scripts.forEach { (folder, own) ->
            val bad = File("src/main/res/$folder/strings.xml").readLines().filter { line ->
                line.codePoints().toArray().any { cp ->
                    Character.UnicodeScript.of(cp).let { it != own && it !in shared }
                }
            }
            assertEquals("Wrong script in $folder", emptyList<String>(), bad)
        }
    }
}
