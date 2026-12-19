package com.goldsilver.livecalc.schemes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.goals.PriceScenario
import com.goldsilver.livecalc.ui.theme.AccentAmber
import com.goldsilver.livecalc.ui.theme.AccentGreen
import com.goldsilver.livecalc.ui.theme.AccentRed
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId

internal val SchemeCardShape = RoundedCornerShape(16.dp)
internal val SchemeChipShape = RoundedCornerShape(12.dp)
internal val SchemeNumberStyle = TextStyle(fontFeatureSettings = "tnum")
internal val OnGold = Color(0xFF111114)

/** Same values as the Gold Goals screen, so the two tabs look identical. */
@Immutable
internal data class SchemeColors(
    val screen: Color,
    val card: Color,
    val recessed: Color,
    val gold: Color,
    val positive: Color,
    val warning: Color,
    val delete: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color
)

internal fun schemeColors(): SchemeColors {
    val dark = isSystemDarkThemeGlobal
    return SchemeColors(
        screen = if (dark) Color(0xFF111114) else DarkBackground,
        card = if (dark) Color(0xFF1F2125) else DarkSurface,
        recessed = if (dark) Color(0xFF15161A) else DarkSurfaceElevated,
        gold = if (dark) Color(0xFFF5C542) else GoldPrimary,
        positive = AccentGreen,
        warning = AccentAmber,
        delete = AccentRed,
        text = if (dark) Color(0xFFF5F5F7) else TextPrimary,
        textSecondary = if (dark) Color(0xFFD0CFD6) else TextSecondary,
        textMuted = if (dark) Color(0xFF9E9DA6) else TextMuted,
        border = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    )
}

/** Scheme amounts are always rupees, whatever display currency the user has selected. */
@Immutable
internal class SchemeFormat(val inr: LocaleFormatters, private val gramUnit: String) {
    fun money(amount: Double): String = inr.formatCurrency(amount, decimals = 0)

    // Only the number is isolated, not the unit: an Arabic unit must follow the number when read right to left.
    fun rate(perGram: Double): String = "${money(perGram)} / $gramUnit"
    fun grams(grams: Double): String =
        "${inr.formatNumber(grams, minDecimals = 2, maxDecimals = 2, isolateRtl = true)} $gramUnit"
    fun number(value: Number): String = inr.formatNumber(value.toDouble())
    fun percent(value: Double, signed: Boolean = false): String =
        inr.formatPercent(
            value,
            decimals = value.toBigDecimal().setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().scale().coerceAtLeast(0),
            signed = signed
        )
    fun date(date: LocalDate): String =
        inr.formatDateMedium(date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
}

@Composable
internal fun rememberSchemeFormat(): SchemeFormat {
    val locale = LocalLocaleFormatters.current.baseLocale
    val gramUnit = stringResource(R.string.unit_short_g)
    return remember(locale, gramUnit) {
        SchemeFormat(LocaleFormatters.forLocaleAndCurrency(locale, "INR"), gramUnit)
    }
}

@Composable
internal fun SchemeCard(
    colors: SchemeColors,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SchemeCardShape)
            .background(colors.card)
            .border(BorderStroke(1.dp, colors.border), SchemeCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
internal fun SchemeSectionTitle(text: String, colors: SchemeColors) {
    Text(text = text, color = colors.textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun SchemeValueRow(
    label: String,
    value: String,
    colors: SchemeColors,
    valueColor: Color = colors.text
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            style = SchemeNumberStyle,
            textAlign = TextAlign.End
        )
    }
}

@Composable
internal fun SchemeBadge(label: String, accent: Color) {
    Text(
        text = label,
        color = accent,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
internal fun <T> SchemeChoiceRow(
    options: List<Pair<T, String>>,
    selected: T?,
    colors: SchemeColors,
    onSelect: (T) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(SchemeChipShape)
                    .background(if (isSelected) colors.gold.copy(alpha = 0.2f) else colors.recessed)
                    .border(BorderStroke(1.dp, if (isSelected) colors.gold else colors.border), SchemeChipShape)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(value) }
                    )
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) colors.gold else colors.textSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun SchemeScenarioPicker(
    selected: PriceScenario,
    colors: SchemeColors,
    onSelect: (PriceScenario) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.schemes_scenario_label),
            color = colors.textMuted,
            fontSize = 12.sp
        )
        SchemeChoiceRow(
            options = listOf(
                PriceScenario.SLOW to stringResource(R.string.goals_scenario_slow_short),
                PriceScenario.BASE to stringResource(R.string.goals_scenario_base_short),
                PriceScenario.FAST to stringResource(R.string.goals_scenario_fast_short)
            ),
            selected = selected,
            colors = colors,
            onSelect = onSelect
        )
    }
}

@Composable
internal fun SchemeDisclaimer(colors: SchemeColors) {
    Text(
        text = stringResource(R.string.schemes_disclaimer),
        color = colors.textMuted,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun SchemePrimaryButton(
    label: String,
    colors: SchemeColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = SchemeChipShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.gold,
            contentColor = OnGold,
            disabledContainerColor = colors.recessed,
            disabledContentColor = colors.textMuted
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Text(text = label, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun schemeFieldColors(colors: SchemeColors): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = colors.gold,
    focusedLabelColor = colors.gold,
    focusedTextColor = colors.text,
    unfocusedTextColor = colors.text,
    errorTextColor = colors.text,
    errorBorderColor = colors.warning,
    errorLabelColor = colors.warning,
    errorCursorColor = colors.warning
)

/** Scheme against saving cash and buying once: green when it gives more jewellery, amber when less. */
@Composable
internal fun SchemeVerdict(comparison: SchemeComparison, colors: SchemeColors, format: SchemeFormat) {
    val extra = comparison.extraGrams
    val isEven = kotlin.math.abs(extra) < 0.005
    val textRes = when {
        isEven -> R.string.schemes_result_same
        extra > 0 -> R.string.schemes_result_better_fmt
        else -> R.string.schemes_result_worse_fmt
    }
    Text(
        text = if (isEven) {
            stringResource(textRes)
        } else {
            stringResource(
                textRes,
                format.grams(kotlin.math.abs(extra)),
                format.percent(Math.round(comparison.benefitPercent * 10) / 10.0, signed = true)
            )
        },
        color = when {
            isEven -> colors.textSecondary
            extra > 0 -> colors.positive
            else -> colors.warning
        },
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold
    )
}
