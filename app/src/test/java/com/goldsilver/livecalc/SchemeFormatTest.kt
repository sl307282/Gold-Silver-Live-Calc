package com.goldsilver.livecalc

import com.goldsilver.livecalc.schemes.SchemeFormat
import com.goldsilver.livecalc.util.LocaleFormatters
import org.junit.Assert.assertEquals
import org.junit.Test

class SchemeFormatTest {

    private fun format(tag: String, unit: String) =
        SchemeFormat(LocaleFormatters.forTagAndCurrency(tag, "INR"), unit)

    private fun String.visible() = filterNot { it in '\u2066'..'\u2069' }

    @Test
    fun amounts_keepLatinDigitsAndIndianGroupingInEveryLanguage() {
        listOf("en", "hi", "gu", "mr", "bn", "pa", "ar").forEach { tag ->
            val format = format(tag, "u")
            assertEquals("₹3,60,00,000", format.money(36_000_000.0).visible())
            assertEquals("₹11,593 / u", format.rate(11_593.0).visible())
            assertEquals("1,234.50 u", format.grams(1234.5).visible())
            assertEquals("2", format.number(2).visible())
        }
    }

    @Test
    fun arabicUnit_staysOutsideTheLeftToRightNumber() {
        assertEquals("\u206615.97\u2069 جم", format("ar", "جم").grams(15.97))
        assertEquals("\u2066₹11,593\u2069 / جم", format("ar", "جم").rate(11_593.0))
    }
}
