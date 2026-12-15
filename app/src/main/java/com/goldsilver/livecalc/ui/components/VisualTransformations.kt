package com.goldsilver.livecalc.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.goldsilver.livecalc.util.IndianCurrencyFormatter
import com.goldsilver.livecalc.util.IndianFormattedMapping
import com.goldsilver.livecalc.util.LocaleFormatters

/**
 * Grouping style for live numeric input visual transformation:
 * - [INDIAN]: 3-2-2 grouping (`1,00,000.00`) for INR
 * - [INTERNATIONAL]: 3-3 grouping (`100,000.00`) for AED / USD
 */
enum class NumberGroupingStyle {
    INDIAN,
    INTERNATIONAL
}

/**
 * Currency- and locale-aware [VisualTransformation] that applies digit grouping (3-2-2 for INR,
 * 3-3 for AED/USD) and exact bidirectional cursor offset mapping without mutating underlying state.
 */
class CurrencyNumberVisualTransformation(
    private val groupingStyle: NumberGroupingStyle = NumberGroupingStyle.INDIAN,
    private val groupingSeparator: Char = ',',
    private val decimalSeparator: Char = '.'
) : VisualTransformation {

    constructor(localeFormatters: LocaleFormatters) : this(
        groupingStyle = if (localeFormatters.currencyCode == "INR") {
            NumberGroupingStyle.INDIAN
        } else {
            NumberGroupingStyle.INTERNATIONAL
        },
        groupingSeparator = localeFormatters.groupingSeparatorChar,
        decimalSeparator = localeFormatters.decimalSeparatorChar
    )

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val mapping = formatInputWithMapping(raw)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safeOffset = offset.coerceIn(0, raw.length)
                return mapping.originalToTransformed[safeOffset]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safeOffset = offset.coerceIn(0, mapping.formattedText.length)
                return mapping.transformedToOriginal[safeOffset]
            }
        }
        return TransformedText(AnnotatedString(mapping.formattedText), offsetMapping)
    }

    private fun formatInputWithMapping(rawInput: String): IndianFormattedMapping {
        val dotIndex = rawInput.indexOf('.')
        if (dotIndex < 0) {
            return formatIntegerDigitsWithMapping(rawInput)
        }
        val intPart = rawInput.substring(0, dotIndex)
        val tailPartRaw = rawInput.substring(dotIndex)
        val tailPart = if (decimalSeparator == '.') {
            tailPartRaw
        } else {
            decimalSeparator + tailPartRaw.substring(1)
        }
        val intMapping = formatIntegerDigitsWithMapping(intPart)

        val formattedText = intMapping.formattedText + tailPart
        val origToTrans = IntArray(rawInput.length + 1)
        for (i in 0..intPart.length) {
            origToTrans[i] = intMapping.originalToTransformed[i]
        }
        val intFmtLen = intMapping.formattedText.length
        for (i in 1..tailPart.length) {
            origToTrans[intPart.length + i] = intFmtLen + i
        }

        val transToOrig = IntArray(formattedText.length + 1)
        for (i in 0..intFmtLen) {
            transToOrig[i] = intMapping.transformedToOriginal[i]
        }
        for (i in 1..tailPart.length) {
            transToOrig[intFmtLen + i] = intPart.length + i
        }

        return IndianFormattedMapping(
            formattedText = formattedText,
            originalToTransformed = origToTrans,
            transformedToOriginal = transToOrig
        )
    }

    private fun formatIntegerDigitsWithMapping(rawDigits: String): IndianFormattedMapping {
        if (rawDigits.length <= 3) {
            val identity = IntArray(rawDigits.length + 1) { it }
            return IndianFormattedMapping(rawDigits, identity, identity)
        }
        if (groupingStyle == NumberGroupingStyle.INDIAN && groupingSeparator == ',') {
            return IndianCurrencyFormatter.formatIndianDigitsWithMapping(rawDigits)
        }

        val sb = StringBuilder(rawDigits.length + rawDigits.length / 2)
        val origToTrans = IntArray(rawDigits.length + 1)
        val transToOrig = mutableListOf<Int>()

        for (i in rawDigits.indices) {
            origToTrans[i] = sb.length
            transToOrig.add(i)
            sb.append(rawDigits[i])

            val remRight = rawDigits.length - 1 - i
            val insertSeparator = when (groupingStyle) {
                NumberGroupingStyle.INDIAN -> remRight >= 3 && (remRight == 3 || (remRight - 3) % 2 == 0)
                NumberGroupingStyle.INTERNATIONAL -> remRight >= 3 && remRight % 3 == 0
            }
            if (insertSeparator) {
                transToOrig.add(i + 1)
                sb.append(groupingSeparator)
            }
        }
        origToTrans[rawDigits.length] = sb.length
        transToOrig.add(rawDigits.length)

        return IndianFormattedMapping(
            formattedText = sb.toString(),
            originalToTransformed = origToTrans,
            transformedToOriginal = transToOrig.toIntArray()
        )
    }
}

/**
 * Backwards-compatible INR Indian 3-2-2 transformation; prefer [CurrencyNumberVisualTransformation]
 * bound to [com.goldsilver.livecalc.util.LocalLocaleFormatters].
 */
class IndianNumberVisualTransformation : VisualTransformation {
    private val delegate = CurrencyNumberVisualTransformation(groupingStyle = NumberGroupingStyle.INDIAN)
    override fun filter(text: AnnotatedString): TransformedText = delegate.filter(text)
}
