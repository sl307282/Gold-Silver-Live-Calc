package com.goldsilver.livecalc.schemes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.rememberAmountInput
import com.goldsilver.livecalc.ui.components.rememberAmountTransformation
import com.goldsilver.livecalc.ui.components.forAmountInput
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.goals.GoalPurity
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

private const val MILLIS_PER_DAY = 86_400_000L

/** Raw editor text, kept as typed so it survives rotation. */
internal data class SchemeDraft(
    val name: String = "",
    val type: SchemeType = SchemeType.CASH_BONUS,
    val monthly: String = "",
    val instalments: String = "11",
    val bonus: String = "100",
    val making: String = "12",
    val makingDiscount: String = "0",
    val purity: GoalPurity = GoalPurity.GOLD_22K,
    val startDate: LocalDate = LocalDate.now(),
    val isJoined: Boolean = true
) {
    val monthlyValue: Double?
        get() = monthly.toDoubleOrNull()?.takeIf { it in SchemeEngine.MIN_MONTHLY_INR..SchemeEngine.MAX_MONTHLY_INR }

    fun instalmentsValue(min: Int): Int? =
        instalments.toIntOrNull()?.takeIf { it in min..SchemeEngine.MAX_INSTALMENTS }

    val bonusValue: Double? get() = bonus.percentUpTo(SchemeEngine.MAX_BONUS_PERCENT)
    val makingValue: Double? get() = making.percentUpTo(SchemeEngine.MAX_MAKING_PERCENT)
    val makingDiscountValue: Double? get() = makingDiscount.percentUpTo(100.0)

    /** Null while any field is missing or out of range. */
    fun toTerms(minInstalments: Int): SchemeTerms? {
        return SchemeTerms(
            name = name.trim().ifEmpty { return null },
            type = type,
            monthlyInr = monthlyValue ?: return null,
            instalments = instalmentsValue(minInstalments) ?: return null,
            bonusPercent = bonusValue ?: return null,
            makingPercent = makingValue ?: return null,
            makingDiscountPercent = makingDiscountValue ?: return null,
            purity = purity,
            startDate = startDate,
            isJoined = isJoined
        )
    }

    private fun String.percentUpTo(max: Double): Double? =
        if (isBlank()) 0.0 else toDoubleOrNull()?.takeIf { it in 0.0..max }

    companion object {
        fun from(terms: SchemeTerms) = SchemeDraft(
            name = terms.name,
            type = terms.type,
            monthly = terms.monthlyInr.toInputText(),
            instalments = terms.instalments.toString(),
            bonus = terms.bonusPercent.toInputText(),
            making = terms.makingPercent.toInputText(),
            makingDiscount = terms.makingDiscountPercent.toInputText(),
            purity = terms.purity,
            startDate = terms.startDate,
            isJoined = terms.isJoined
        )

        val StateSaver: Saver<SchemeDraft, Any> = listSaver(
            save = {
                listOf(
                    it.name, it.type.name, it.monthly, it.instalments, it.bonus, it.making,
                    it.makingDiscount, it.purity.code, it.startDate.toString(), it.isJoined.toString()
                )
            },
            restore = {
                SchemeDraft(
                    name = it[0],
                    type = SchemeType.fromCode(it[1]),
                    monthly = it[2],
                    instalments = it[3],
                    bonus = it[4],
                    making = it[5],
                    makingDiscount = it[6],
                    purity = GoalPurity.fromCode(it[7]),
                    startDate = LocalDate.parse(it[8]),
                    isJoined = it[9].toBoolean()
                )
            }
        )
    }
}

internal fun Double.toInputText(): String =
    BigDecimal.valueOf(this).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SchemeEditorSheet(
    editing: JewellerScheme?,
    draft: SchemeDraft,
    onDraftChange: (SchemeDraft) -> Unit,
    colors: SchemeColors,
    format: SchemeFormat,
    onDismiss: () -> Unit,
    onSave: (SchemeTerms) -> Unit
) {
    val hasPayments = editing != null && editing.payments.isNotEmpty()
    val minInstalments = maxOf(
        SchemeEngine.MIN_INSTALMENTS,
        editing?.payments?.maxOfOrNull { it.instalmentNumber } ?: 0
    )
    val terms = draft.toTerms(minInstalments)
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    if (editing != null) R.string.schemes_editor_edit_title else R.string.schemes_editor_new_title
                ),
                color = colors.text,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it.take(60))) },
                label = { Text(stringResource(R.string.schemes_name_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                colors = schemeFieldColors(colors),
                modifier = Modifier.fillMaxWidth()
            )

            SchemeFieldLabel(stringResource(R.string.schemes_type_label), colors)
            SchemeChoiceRow(
                options = listOf(
                    SchemeType.CASH_BONUS to stringResource(R.string.schemes_type_bonus),
                    SchemeType.GOLD_WEIGHT to stringResource(R.string.schemes_type_gold)
                ),
                selected = draft.type,
                colors = colors,
                enabled = !hasPayments,
                onSelect = { type ->
                    // Gold weight schemes usually reward with a making charge discount, not a free month.
                    if (type != draft.type) {
                        onDraftChange(
                            draft.copy(type = type, bonus = if (type == SchemeType.CASH_BONUS) "100" else "0")
                        )
                    }
                }
            )
            SchemeHint(
                stringResource(
                    if (draft.type == SchemeType.CASH_BONUS) {
                        R.string.schemes_type_bonus_desc
                    } else {
                        R.string.schemes_type_gold_desc
                    }
                ),
                colors
            )

            SchemeNumberField(
                value = draft.monthly,
                onValueChange = { onDraftChange(draft.copy(monthly = it)) },
                label = stringResource(R.string.schemes_monthly_label),
                maxDecimals = 0,
                colors = colors,
                amountFormat = format,
                perMonth = true,
                error = instalmentAmountError(draft.monthly, format)
            )

            SchemeNumberField(
                value = draft.instalments,
                onValueChange = { onDraftChange(draft.copy(instalments = it)) },
                label = stringResource(R.string.schemes_months_label),
                maxDecimals = 0,
                colors = colors,
                error = rangeError(
                    draft.instalmentsValue(minInstalments) == null, minInstalments, SchemeEngine.MAX_INSTALMENTS, format
                )
            )

            SchemeNumberField(
                value = draft.bonus,
                onValueChange = { onDraftChange(draft.copy(bonus = it)) },
                label = stringResource(R.string.schemes_bonus_label),
                colors = colors,
                hint = stringResource(R.string.schemes_bonus_hint),
                error = rangeError(draft.bonusValue == null, 0, SchemeEngine.MAX_BONUS_PERCENT, format)
            )

            SchemeNumberField(
                value = draft.making,
                onValueChange = { onDraftChange(draft.copy(making = it)) },
                label = stringResource(R.string.schemes_making_label),
                colors = colors,
                error = rangeError(draft.makingValue == null, 0, SchemeEngine.MAX_MAKING_PERCENT, format)
            )

            SchemeNumberField(
                value = draft.makingDiscount,
                onValueChange = { onDraftChange(draft.copy(makingDiscount = it)) },
                label = stringResource(R.string.schemes_making_discount_label),
                colors = colors,
                hint = stringResource(R.string.schemes_making_discount_hint),
                error = rangeError(draft.makingDiscountValue == null, 0, 100, format)
            )

            SchemeFieldLabel(stringResource(R.string.goals_editor_purity_label), colors)
            SchemeChoiceRow(
                options = GoalPurity.entries.map { it to it.code },
                selected = draft.purity,
                colors = colors,
                enabled = !hasPayments,
                onSelect = { onDraftChange(draft.copy(purity = it)) }
            )
            if (hasPayments) SchemeHint(stringResource(R.string.schemes_locked_note), colors)

            SchemeFieldLabel(stringResource(R.string.schemes_start_label), colors)
            SchemeDateButton(draft.startDate, colors, format) { showDatePicker = true }

            // A scheme with payments is joined by definition.
            if (!hasPayments) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = draft.isJoined,
                            role = Role.Switch,
                            onValueChange = { onDraftChange(draft.copy(isJoined = it)) }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.schemes_joined_label),
                            color = colors.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        SchemeHint(stringResource(R.string.schemes_joined_desc), colors)
                    }
                    Switch(
                        checked = draft.isJoined,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnGold,
                            checkedTrackColor = colors.gold
                        )
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = SchemeChipShape,
                    border = BorderStroke(1.dp, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.goals_cancel_btn))
                }
                SchemePrimaryButton(
                    label = stringResource(R.string.goals_save_btn),
                    colors = colors,
                    enabled = terms != null,
                    onClick = { terms?.let(onSave) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showDatePicker) {
        SchemeDatePicker(
            initial = draft.startDate,
            latest = null,
            onDismiss = { showDatePicker = false },
            onPick = {
                showDatePicker = false
                onDraftChange(draft.copy(startDate = it))
            }
        )
    }
}

@Composable
internal fun RecordPaymentDialog(
    scheme: JewellerScheme,
    instalmentNumber: Int,
    /** Null when only the app's built-in sample rate is available; the user then types the rate. */
    liveRate: Double?,
    today: LocalDate,
    colors: SchemeColors,
    format: SchemeFormat,
    onDismiss: () -> Unit,
    onSave: (paidOn: LocalDate, amountInr: Double, ratePerGram: Double?) -> Unit
) {
    val terms = scheme.terms
    val isGold = terms.type == SchemeType.GOLD_WEIGHT
    var amount by rememberSaveable { mutableStateOf(terms.monthlyInr.toInputText()) }
    var rate by rememberSaveable { mutableStateOf(liveRate?.toInputText().orEmpty()) }
    var rateEdited by rememberSaveable { mutableStateOf(false) }
    var paidEpochDay by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val amountValue = amount.toDoubleOrNull()
        ?.takeIf { it in SchemeEngine.MIN_MONTHLY_INR..SchemeEngine.MAX_MONTHLY_INR }
    val rateValue = rate.toDoubleOrNull()?.takeIf { it > 0.0 }
    val canSave = amountValue != null && (!isGold || rateValue != null)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        shape = SchemeCardShape,
        title = {
            Text(
                text = stringResource(R.string.schemes_instalment_fmt, format.number(instalmentNumber)),
                color = colors.text,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SchemeNumberField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = stringResource(R.string.schemes_amount_label),
                    colors = colors,
                    amountFormat = format,
                    error = instalmentAmountError(amount, format)
                )
                SchemeFieldLabel(stringResource(R.string.schemes_date_label), colors)
                SchemeDateButton(LocalDate.ofEpochDay(paidEpochDay), colors, format) { showDatePicker = true }
                if (isGold) {
                    SchemeNumberField(
                        value = rate,
                        onValueChange = {
                            rate = it
                            rateEdited = true
                        },
                        label = stringResource(R.string.schemes_rate_label_fmt, terms.purity.code),
                        colors = colors,
                        amountFormat = format,
                        hint = stringResource(R.string.schemes_rate_hint)
                    )
                    if (amountValue != null && rateValue != null) {
                        Text(
                            text = stringResource(
                                R.string.schemes_grams_preview_fmt,
                                format.grams(amountValue / rateValue),
                                terms.purity.code
                            ),
                            color = colors.positive,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = SchemeNumberStyle
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (amountValue != null) {
                        onSave(LocalDate.ofEpochDay(paidEpochDay), amountValue, rateValue.takeIf { isGold })
                    }
                },
                enabled = canSave
            ) {
                Text(
                    text = stringResource(R.string.goals_save_btn),
                    color = if (canSave) colors.gold else colors.textMuted,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.goals_cancel_btn), color = colors.textMuted)
            }
        }
    )

    if (showDatePicker) {
        SchemeDatePicker(
            initial = LocalDate.ofEpochDay(paidEpochDay),
            latest = today,
            onDismiss = { showDatePicker = false },
            onPick = {
                showDatePicker = false
                paidEpochDay = it.toEpochDay()
                // Today's rate would be wrong for a past payment, so ask for the one on the receipt.
                if (!rateEdited) rate = if (it == today) liveRate?.toInputText().orEmpty() else ""
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SchemeDatePicker(
    initial: LocalDate,
    latest: LocalDate?,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.toEpochDay() * MILLIS_PER_DAY,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                latest == null || Math.floorDiv(utcTimeMillis, MILLIS_PER_DAY) <= latest.toEpochDay()
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, MILLIS_PER_DAY))) }
                },
                enabled = state.selectedDateMillis != null
            ) {
                Text(stringResource(R.string.btn_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) }
        }
    ) {
        DatePicker(state = state)
    }
}

@Composable
private fun SchemeDateButton(date: LocalDate, colors: SchemeColors, format: SchemeFormat, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = SchemeChipShape,
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.text),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Text(
            text = format.date(date),
            style = SchemeNumberStyle,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
        Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.gold)
    }
}

@Composable
private fun SchemeNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    colors: SchemeColors,
    maxDecimals: Int = 2,
    hint: String? = null,
    error: String? = null,
    /** Set for rupee amounts: groups the digits and spells the amount out under the field. */
    amountFormat: SchemeFormat? = null,
    perMonth: Boolean = false
) {
    val supporting = error ?: hint
    val input = rememberAmountInput(value, onValueChange, maxDecimals, maxIntegerDigits = 9)
    OutlinedTextField(
        value = input.value,
        onValueChange = input.onValueChange,
        visualTransformation = amountFormat?.let { rememberAmountTransformation(it.inr) } ?: VisualTransformation.None,
        label = { Text(label) },
        isError = error != null,
        supportingText = if (supporting == null && amountFormat == null) {
            null
        } else {
            {
                Column {
                    if (amountFormat != null) {
                        AmountInWords(
                            value, perMonth = perMonth, formatters = amountFormat.inr, color = colors.textMuted
                        )
                    }
                    if (supporting != null) {
                        Text(text = supporting, color = if (error != null) colors.warning else colors.textMuted)
                    }
                }
            }
        },
        singleLine = true,
        textStyle = SchemeNumberStyle.forAmountInput(),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (maxDecimals == 0) KeyboardType.Number else KeyboardType.Decimal
        ),
        colors = schemeFieldColors(colors),
        modifier = Modifier.fillMaxWidth()
    )
}

/** The two "do it yourself" assumptions. Out-of-range text shows an error and is not saved. */
@Composable
internal fun ComparisonSettingsFields(
    settings: ComparisonSettings,
    onChange: (ComparisonSettings) -> Unit,
    colors: SchemeColors,
    format: SchemeFormat
) {
    var bankRate by rememberSaveable { mutableStateOf(settings.bankRatePercent.toInputText()) }
    var exchangeGst by rememberSaveable { mutableStateOf(settings.exchangeGstPercent.toInputText()) }
    val maxBankRate = ComparisonSettings.MAX_BANK_RATE_PERCENT
    val maxExchangeGst = ComparisonSettings.MAX_EXCHANGE_GST_PERCENT
    fun valid(text: String, max: Double): Double? = text.toDoubleOrNull()?.takeIf { it in 0.0..max }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SchemeNumberField(
            value = bankRate,
            onValueChange = { text ->
                bankRate = text
                valid(text, maxBankRate)?.let { onChange(settings.copy(bankRatePercent = it)) }
            },
            label = stringResource(R.string.schemes_bank_rate_label),
            colors = colors,
            error = rangeError(valid(bankRate, maxBankRate) == null, 0, maxBankRate, format)
        )
        SchemeNumberField(
            value = exchangeGst,
            onValueChange = { text ->
                exchangeGst = text
                valid(text, maxExchangeGst)?.let { onChange(settings.copy(exchangeGstPercent = it)) }
            },
            label = stringResource(R.string.schemes_exchange_gst_label),
            colors = colors,
            hint = stringResource(R.string.schemes_exchange_gst_hint),
            error = rangeError(valid(exchangeGst, maxExchangeGst) == null, 0, maxExchangeGst, format)
        )
    }
}

/** Null while the field is empty, so a new form does not open with an error. */
@Composable
private fun instalmentAmountError(text: String, format: SchemeFormat): String? {
    val amount = text.toDoubleOrNull() ?: return null
    return when {
        amount > SchemeEngine.MAX_MONTHLY_INR -> stringResource(R.string.schemes_monthly_too_high)
        amount < SchemeEngine.MIN_MONTHLY_INR ->
            stringResource(R.string.schemes_monthly_too_low_fmt, format.money(SchemeEngine.MIN_MONTHLY_INR))
        else -> null
    }
}

@Composable
private fun rangeError(isInvalid: Boolean, min: Number, max: Number, format: SchemeFormat): String? =
    if (isInvalid) stringResource(R.string.schemes_range_fmt, format.number(min), format.number(max)) else null

@Composable
private fun SchemeFieldLabel(text: String, colors: SchemeColors) {
    Text(text = text, color = colors.textMuted, fontSize = 12.sp)
}

@Composable
private fun SchemeHint(text: String, colors: SchemeColors) {
    Text(text = text, color = colors.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
}
