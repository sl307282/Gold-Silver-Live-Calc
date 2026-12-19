package com.goldsilver.livecalc

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.goldsilver.livecalc.ui.components.AmountInput
import com.goldsilver.livecalc.ui.components.AmountVisualTransformation
import com.goldsilver.livecalc.util.AmountScale
import com.goldsilver.livecalc.util.AmountWords
import com.goldsilver.livecalc.util.LocaleFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AmountInputTest {

    private val languages = listOf("en", "hi", "gu", "mr", "bn", "pa", "ar")

    private fun transform(raw: String, currency: String, language: String = "en") =
        AmountVisualTransformation(LocaleFormatters.forTagAndCurrency(language, currency))
            .filter(AnnotatedString(raw))

    private fun shown(raw: String, currency: String, language: String = "en") =
        transform(raw, currency, language).text.text

    /** Cursor is written as "|" in both the input and the result. */
    private fun edit(incoming: String, previous: String = "", maxDecimals: Int = 2, maxDigits: Int = 10): String {
        fun field(marked: String): TextFieldValue {
            val at = marked.indexOf('|').takeIf { it >= 0 } ?: marked.length
            return TextFieldValue(marked.replace("|", ""), TextRange(at))
        }
        val result = AmountInput.edit(field(incoming), field(previous), maxDecimals, maxDigits)
        return StringBuilder(result.text).insert(result.selection.start, "|").toString()
    }

    @Test
    fun rupees_useIndianGroupingInEveryLanguage() {
        languages.forEach { language ->
            assertEquals("1,00,00,000", shown("10000000", "INR", language))
            assertEquals("1,00,000", shown("100000", "INR", language))
            assertEquals("5,000", shown("5000", "INR", language))
        }
        assertEquals("", shown("", "INR"))
        assertEquals("999", shown("999", "INR"))
        assertEquals("12,34,567.50", shown("1234567.50", "INR"))
        assertEquals("1,000.", shown("1000.", "INR"))
    }

    @Test
    fun dirhamsAndDollars_useThreeDigitGroupingInEveryLanguage() {
        languages.forEach { language ->
            listOf("AED", "USD").forEach { currency ->
                assertEquals("10,000,000", shown("10000000", currency, language))
                assertEquals("100,000.25", shown("100000.25", currency, language))
            }
        }
    }

    @Test
    fun cursor_staysBesideTheSameDigit() {
        listOf("INR", "AED").forEach { currency ->
            listOf("", "5", "1000", "100000", "123456789", "1234567.89").forEach { raw ->
                val result = transform(raw, currency)
                val display = result.text.text
                val mapping = result.offsetMapping
                for (offset in 0..raw.length) {
                    val displayed = mapping.originalToTransformed(offset)
                    assertEquals(raw.take(offset), display.take(displayed).replace(",", ""))
                    assertEquals(offset, mapping.transformedToOriginal(displayed))
                }
                // Tapping anywhere, including either side of a comma, lands between the right digits.
                for (tap in 0..display.length) {
                    assertEquals(
                        display.take(tap).replace(",", ""), raw.take(mapping.transformedToOriginal(tap))
                    )
                }
            }
        }
    }

    @Test
    fun typingAndDeleting_keepTheCursorInPlace() {
        assertEquals("1500|00", edit("1500|00", "150|00"))
        assertEquals("15|00", edit("15|00", "150|00"))
        assertEquals("|", edit("|", "5|"))
        assertEquals("0.|", edit(".|"))
        assertEquals("12.34|", edit("12.345|", "12.34|"))
    }

    @Test
    fun pastedSeparatorsSpacesAndSymbols_areIgnored() {
        assertEquals("100000|", edit("₹1,00,000|"))
        assertEquals("1000000|", edit("1 000 000|"))
        assertEquals("512345|00", edit("512,3 45|00", "5|00"))
        assertEquals("5000|", edit("५,०००|"))
        assertEquals("5000|", edit("٥٬٠٠٠|"))
        assertEquals("1234.5|", edit("AED 1,234.5|"))
        assertEquals("|", edit("abc|"))
    }

    @Test
    fun wholeNumberFields_neverTurnAFractionIntoABiggerAmount() {
        assertEquals("5000|", edit("5000.75|", maxDecimals = 0))
        assertEquals("12|34", edit("12.|34", "12|34", maxDecimals = 0))
    }

    @Test
    fun tooManyDigits_areRefusedInsteadOfChangingTheAmount() {
        assertEquals("123|456789", edit("1239|456789", "123|456789", maxDigits = 9))
        assertEquals("12345678|", edit("12345678|", "123456789|", maxDigits = 5))
    }

    @Test
    fun words_useLakhAndCroreForRupeesAndMillionOtherwise() {
        fun words(amount: String, currency: String) = AmountWords.scale(BigDecimal(amount), currency)
            .let { "${it.value.toPlainString()} ${it.scale}${if (it.isExact) "" else " ~"}" }

        assertEquals("500 ONES", words("500", "INR"))
        assertEquals("50 THOUSAND", words("50000", "INR"))
        assertEquals("99.99 THOUSAND ~", words("99999", "INR"))
        assertEquals("5 LAKH", words("500000", "INR"))
        assertEquals("1.23 LAKH ~", words("123456", "INR"))
        assertEquals("1 CRORE", words("10000000", "INR"))
        assertEquals("100 CRORE", words("1000000000", "INR"))
        assertEquals("500 THOUSAND", words("500000", "AED"))
        assertEquals("1.5 MILLION", words("1500000", "USD"))
        assertTrue(AmountScale.LAKH !in listOf(AmountWords.scale(BigDecimal("500000"), "AED").scale))
    }

    @Test
    fun words_neverUseLakhOrCroreInArabic() {
        fun words(amount: String) = AmountWords.scale(BigDecimal(amount), "INR", "ar")
            .let { "${it.value.toPlainString()} ${it.scale}" }

        assertEquals("50 THOUSAND", words("50000"))
        assertEquals("100 THOUSAND", words("100000"))
        assertEquals("1.5 MILLION", words("1500000"))
        assertEquals("10 MILLION", words("10000000"))
    }
}
