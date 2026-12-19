package com.goldsilver.livecalc.ui.components

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.util.AmountScale
import com.goldsilver.livecalc.util.AmountWords
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import java.math.BigDecimal

/** Cleans typed or pasted numbers to plain Latin digits while keeping the cursor next to the same digit. */
object AmountInput {
    const val MAX_INTEGER_DIGITS = 10

    fun sanitize(raw: String, maxDecimals: Int = 2, maxIntegerDigits: Int = MAX_INTEGER_DIGITS): String =
        edit(TextFieldValue(raw), TextFieldValue(""), maxDecimals, maxIntegerDigits).text

    /**
     * Applies an edit: separators, spaces and symbols are ignored, and digits of any script become
     * Latin. An insertion that makes the number too long is refused, not cut to a different amount.
     */
    fun edit(
        incoming: TextFieldValue,
        previous: TextFieldValue,
        maxDecimals: Int = 2,
        maxIntegerDigits: Int = MAX_INTEGER_DIGITS
    ): TextFieldValue {
        val raw = incoming.text
        // In a whole-number field a "." key press is ignored, but a pasted fraction is dropped.
        val isStrayDot = maxDecimals == 0 && raw.replaceFirst(".", "") == previous.text
        val out = StringBuilder()
        val outputOffsets = IntArray(raw.length + 1)
        var dotIndex = -1
        var integerDigits = 0
        var fractionDropped = false

        raw.forEachIndexed { index, ch ->
            outputOffsets[index] = out.length
            when {
                fractionDropped -> Unit
                ch.isDigit() && dotIndex < 0 -> {
                    out.append(ch.digitToInt())
                    integerDigits++
                }
                ch.isDigit() && out.length - dotIndex <= maxDecimals -> out.append(ch.digitToInt())
                (ch == '.' || ch == ARABIC_DECIMAL_SEPARATOR) && dotIndex < 0 && !isStrayDot -> {
                    if (maxDecimals == 0) {
                        fractionDropped = true
                    } else {
                        if (out.isEmpty()) {
                            out.append('0')
                            integerDigits++
                        }
                        dotIndex = out.length
                        out.append('.')
                    }
                }
            }
        }
        outputOffsets[raw.length] = out.length

        if (integerDigits > maxIntegerDigits && out.length > previous.text.length) return previous
        val clean = out.toString()
        if (clean == raw) return incoming
        return TextFieldValue(
            text = clean,
            selection = TextRange(outputOffsets[incoming.selection.start], outputOffsets[incoming.selection.end])
        )
    }

    private const val ARABIC_DECIMAL_SEPARATOR = '\u066B'
}

class AmountInputState internal constructor(
    val value: TextFieldValue,
    val onValueChange: (TextFieldValue) -> Unit
)

/** Lets a field backed by a plain-digit [value] keep its cursor when [AmountInput] cleans an edit. */
@Composable
fun rememberAmountInput(
    value: String,
    onValueChange: (String) -> Unit,
    maxDecimals: Int = 2,
    maxIntegerDigits: Int = AmountInput.MAX_INTEGER_DIGITS
): AmountInputState {
    var edited by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    // Not snapshot state: only tells repeated edits within one frame what was last reported.
    val lastReported = remember { arrayOf(value) }
    SideEffect { lastReported[0] = value }

    val shown = when {
        edited.text == value -> edited
        // The value changed from outside, for example through a quick-add chip.
        edited.selection.end == edited.text.length -> TextFieldValue(value, TextRange(value.length))
        else -> TextFieldValue(value, edited.selection)
    }
    return AmountInputState(shown) { incoming ->
        val next = AmountInput.edit(incoming, shown, maxDecimals, maxIntegerDigits)
        edited = next
        if (next.text != lastReported[0]) {
            lastReported[0] = next.text
            onValueChange(next.text)
        }
    }
}

@Composable
fun rememberAmountTransformation(
    formatters: LocaleFormatters = LocalLocaleFormatters.current
): VisualTransformation = remember(formatters) { AmountVisualTransformation(formatters) }

/**
 * Numbers read left to right in Arabic too. Without this the cursor is drawn at the left of the
 * amount while new digits appear at its right.
 */
@Composable
fun TextStyle.forAmountInput(): TextStyle =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Right)
    } else {
        this
    }

/**
 * [BasicTextField] for money. Pass [isAmount] = false where the same box also takes weights or
 * percentages, which are not grouped.
 */
@Composable
fun AmountTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isAmount: Boolean = true,
    maxDecimals: Int = if (isAmount) 2 else 3,
    maxIntegerDigits: Int = AmountInput.MAX_INTEGER_DIGITS,
    formatters: LocaleFormatters = LocalLocaleFormatters.current,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    cursorBrush: Brush,
    textStyle: TextStyle,
    decorationBox: @Composable (innerTextField: @Composable () -> Unit) -> Unit = { it() }
) {
    val input = rememberAmountInput(value, onValueChange, maxDecimals, maxIntegerDigits)
    val grouping = rememberAmountTransformation(formatters)
    BasicTextField(
        value = input.value,
        onValueChange = input.onValueChange,
        singleLine = true,
        visualTransformation = if (isAmount) grouping else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        cursorBrush = cursorBrush,
        textStyle = textStyle.forAmountInput(),
        modifier = modifier,
        decorationBox = decorationBox
    )
}

/** Small grey "₹5 lakh" line under an amount field; shows nothing while the field is empty or zero. */
@Composable
fun AmountInWords(
    value: String,
    modifier: Modifier = Modifier,
    perMonth: Boolean = false,
    formatters: LocaleFormatters = LocalLocaleFormatters.current,
    color: Color = TextMuted
) {
    val amount = value.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO } ?: return
    val scaled = AmountWords.scale(amount, formatters.currencyCode, formatters.baseLocale.language)
    val number = formatters.formatCurrency(scaled.value, decimals = scaled.value.scale())
    val words = when (scaled.scale) {
        AmountScale.ONES -> number
        AmountScale.THOUSAND -> stringResource(R.string.amount_words_thousand_fmt, number)
        AmountScale.LAKH -> stringResource(R.string.amount_words_lakh_fmt, number)
        AmountScale.CRORE -> stringResource(R.string.amount_words_crore_fmt, number)
        AmountScale.MILLION -> stringResource(R.string.amount_words_million_fmt, number)
    }
    val full = if (perMonth) stringResource(R.string.amount_words_per_month_fmt, words) else words
    Text(
        text = if (scaled.isExact) full else "≈ $full",
        color = color,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        modifier = modifier
    )
}
