package com.goldsilver.livecalc.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.calculator.PriceCalculator
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.util.CalculationResult
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.ShareReceiptRenderer
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

@Immutable
data class PurityChipOption(
    val code: String,
    val fullLabel: String,
    val compactLabel: String = code
)

/**
 * Shared Purity selector card driven by [collapseTransition] so its label collapse and
 * compact chip shrink move on the exact same 300ms clock as the rest of the screen.
 */
@Composable
fun CalculatorPurityCard(
    title: String,
    options: List<PurityChipOption>,
    selectedPurity: String,
    accentColor: Color,
    collapseTransition: Transition<Boolean>,
    onPuritySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    fullChipMinHeight: Dp = 40.dp,
    fullFontSize: TextUnit = 13.sp,
    fullLineHeight: TextUnit = 18.sp,
    maxFullLines: Int = 1
) {
    val transitionSpecDp = tween<Dp>(durationMillis = 300, easing = FastOutSlowInEasing)
    val transitionSpecFloat = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)

    val cardHorizontalPadding by collapseTransition.animateDp(
        transitionSpec = { transitionSpecDp },
        label = "purityCardHPad"
    ) { if (it) 8.dp else 12.dp }

    val chipMinHeight by collapseTransition.animateDp(
        transitionSpec = { transitionSpecDp },
        label = "purityChipMinHeight"
    ) { if (it) 32.dp else fullChipMinHeight }

    val chipVerticalPadding by collapseTransition.animateDp(
        transitionSpec = { transitionSpecDp },
        label = "purityChipVPad"
    ) { if (it) 4.dp else 8.dp }

    val compactFraction by collapseTransition.animateFloat(
        transitionSpec = { transitionSpecFloat },
        label = "purityCompactFraction"
    ) { if (it) 1f else 0f }

    val chipFontSize = lerp(fullFontSize, 12.sp, compactFraction)
    val chipLineHeight = lerp(fullLineHeight, 15.sp, compactFraction)
    val isCompactText = compactFraction > 0.5f

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = cardHorizontalPadding, vertical = 8.dp)
        ) {
            SubcomposeLayout(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
            ) { constraints ->
                val labelPlaceable = subcompose("purity_title") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = title,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }.firstOrNull()?.measure(constraints.copy(minHeight = 0))

                val fullH = labelPlaceable?.height ?: 0
                val curH = (fullH * (1f - compactFraction)).roundToInt().coerceAtLeast(0)
                val labelAlpha = (1f - compactFraction * 1.5f).coerceIn(0f, 1f)

                layout(constraints.maxWidth, curH) {
                    if (labelAlpha > 0f && labelPlaceable != null) {
                        labelPlaceable.placeRelativeWithLayer(0, 0) { alpha = labelAlpha }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { option ->
                    val isSelected = selectedPurity == option.code
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            accentColor
                        } else {
                            if (isSystemDarkThemeGlobal) Color(0xFF1C1E2A) else Color(0xFFE5E7EB)
                        },
                        animationSpec = tween(200),
                        label = "purityBg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            Color(0xFF0D0E15)
                        } else {
                            if (isSystemDarkThemeGlobal) Color(0xFF7E8299) else Color(0xFF6B7280)
                        },
                        animationSpec = tween(200),
                        label = "purityText"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            accentColor
                        } else {
                            if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                        },
                        animationSpec = tween(200),
                        label = "purityBorder"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = chipMinHeight)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgColor)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onPuritySelected(option.code) }
                            .padding(horizontal = 4.dp, vertical = chipVerticalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompactText) option.compactLabel else option.fullLabel,
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontSize = chipFontSize,
                            textAlign = TextAlign.Center,
                            lineHeight = chipLineHeight,
                            maxLines = if (isCompactText) 1 else maxFullLines,
                            softWrap = !isCompactText && maxFullLines > 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared Making Charge input row + %/₹ charge-type toggle + live ₹-per-unit helper text.
 * Consumes ViewModel pre-formatted preview strings with zero BigDecimal/NumberFormat work in UI.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorMakingChargeSection(
    makingChargeInput: String,
    isPercentageCharge: Boolean,
    selectedUnitKey: String,
    makingPreviewRate: String,
    makingPreviewWeight: String,
    makingPreviewTotal: String,
    currency: String,
    currencySymbol: String,
    accentColor: Color,
    makingRequester: BringIntoViewRequester,
    onMakingChargeChange: (String) -> Unit,
    onChargeTypeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val localeFormatters = LocalLocaleFormatters.current
    val selectedUnit = remember(selectedUnitKey) { WeightUnit.fromKey(selectedUnitKey) }
    val localizedUnitShort = weightUnitShortLabel(selectedUnit)
    val zeroNumberText = remember(localeFormatters) {
        localeFormatters.formatNumber(BigDecimal.ZERO, minDecimals = 0, maxDecimals = 0)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val makingInput = rememberAmountInput(
                value = makingChargeInput,
                onValueChange = { newValue ->
                    PriceCalculator.filterMakingChargeInput(
                        newValue = newValue,
                        isPercentage = isPercentageCharge
                    )?.let(onMakingChargeChange)
                }
            )
            val grouping = rememberAmountTransformation(localeFormatters)
            OutlinedTextField(
                value = makingInput.value,
                onValueChange = makingInput.onValueChange,
                visualTransformation = if (isPercentageCharge) VisualTransformation.None else grouping,
                label = {
                    Text(
                        text = if (isPercentageCharge) {
                            stringResource(R.string.making_charge_percent)
                        } else {
                            stringResource(
                                R.string.making_charge_per_unit,
                                currencySymbol,
                                localizedUnitShort
                            )
                        },
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                },
                placeholder = {
                    Text(
                        text = if (isPercentageCharge) zeroNumberText else stringResource(R.string.making_charge_placeholder_rupees),
                        color = TextSecondary.copy(alpha = 0.4f),
                        lineHeight = 20.sp
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ).forAmountInput(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    focusedLabelColor = accentColor,
                    unfocusedBorderColor = Color.Gray,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
                    .heightIn(min = 56.dp)
                    .testTag("input_making_charge")
                    .bringIntoViewRequester(makingRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            coroutineScope.launch {
                                makingRequester.bringIntoView()
                            }
                        }
                    },
                singleLine = true
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.charge_type),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                            .background(if (isPercentageCharge) accentColor else Color.Transparent)
                            .clickable { onChargeTypeChange(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "%",
                            color = if (isPercentageCharge) DarkBackground else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            .background(if (!isPercentageCharge) accentColor else Color.Transparent)
                            .clickable { onChargeTypeChange(false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = currencySymbol,
                            color = if (!isPercentageCharge) DarkBackground else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !isPercentageCharge,
            enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
        ) {
            Column {
                AmountInWords(
                    makingChargeInput,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    formatters = localeFormatters
                )
                Text(
                    text = stringResource(
                        R.string.making_charge_helper_formula,
                        makingPreviewRate,
                        makingPreviewWeight,
                        localizedUnitShort,
                        makingPreviewTotal
                    ),
                    color = accentColor.copy(alpha = 0.90f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
        }
    }
}

/**
 * Displays the pre-total breakdown card (Metal Value, Making Charges, GST)
 * backed by pre-formatted strings inside [CalculationResult].
 */
@Composable
fun CalculatorBreakdownCard(
    result: CalculationResult,
    breakdownTitle: String,
    accentColor: Color,
    isInputInvalid: Boolean = false,
    modifier: Modifier = Modifier
) {
    val contentAlpha by animateFloatAsState(
        targetValue = if (isInputInvalid) 0.4f else 1f,
        animationSpec = tween(200),
        label = "breakdownAlpha"
    )
    val metalIcon = if (result.metal == MetalType.GOLD) "🪙" else "🥈"
    val cleanMakingPercent = result.cleanMakingInputText
    val cleanPerUnitRate = result.formattedMakingPerUnitRate
    val cleanGst = result.cleanGstPercentText
    val localizedUnitShort = weightUnitShortLabel(result.unit)
    val taxConfig = remember(result.currency) { TaxConfig.forCurrency(result.currency) }

    val makingLabel = if (result.isMakingPercentage) {
        stringResource(R.string.making_charges_percent_label, cleanMakingPercent)
    } else {
        stringResource(R.string.making_charges_per_unit_label, cleanPerUnitRate, localizedUnitShort)
    }
    val gstLabel = taxBreakdownLabel(taxConfig, cleanGst)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = contentAlpha }
            .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = breakdownTitle.uppercase(),
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
            HorizontalDivider(color = accentColor.copy(alpha = 0.15f))

            CalculatorBreakdownRow(
                icon = metalIcon,
                label = stringResource(R.string.metal_value),
                value = result.formattedMetalValue
            )
            CalculatorBreakdownRow(
                icon = "🛠",
                label = makingLabel,
                value = result.formattedMakingCharges
            )
            CalculatorBreakdownRow(
                icon = "🧾",
                label = gstLabel,
                value = result.formattedGstAmount
            )
        }
    }
}

@Composable
private fun CalculatorBreakdownRow(icon: String, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(icon, fontSize = 16.sp)
            Text(label, color = TextSecondary, fontSize = 14.sp, lineHeight = 18.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

/**
 * Notice shown above the dimmed result cards whenever live-mode inputs become invalid.
 */
@Composable
fun CalculatorInvalidInputBanner(
    visible: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
        exit = fadeOut(tween(150)) + shrinkVertically(tween(150)),
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            color = accentColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.enter_valid_values_to_update),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Highlighted Total Payable card.
 * Skips numeric count-up on the initial Calculate reveal (so reveal stays clean on one clock)
 * and rolls smoothly using a cached formatter only when [isAutoUpdate] updates the total.
 */
@Composable
fun CalculatorTotalCard(
    totalPayable: BigDecimal,
    formattedTotal: String,
    currency: String,
    totalPayableLabel: String,
    accentColor: Color,
    borderGradientColors: List<Color>,
    backgroundGradientColors: List<Color>,
    badgeTextColor: Color,
    totalValueColor: Color,
    subtitleColor: Color,
    isInputInvalid: Boolean = false,
    showAutoUpdatedBadge: Boolean = false,
    isAutoUpdate: Boolean = false,
    modifier: Modifier = Modifier
) {
    val contentAlpha by animateFloatAsState(
        targetValue = if (isInputInvalid) 0.4f else 1f,
        animationSpec = tween(200),
        label = "totalCardAlpha"
    )
    val localeFormatters = LocalLocaleFormatters.current
    val moneyFormatter = remember(currency, localeFormatters) {
        { value: BigDecimal -> localeFormatters.formatCurrency(value, decimals = 2, isolateRtl = true) }
    }

    var displayedTotal by remember { mutableStateOf(formattedTotal) }
    var previousNumericTotal by remember { mutableStateOf(totalPayable) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(totalPayable, formattedTotal, isAutoUpdate) {
        if (!isAutoUpdate || previousNumericTotal.compareTo(totalPayable) == 0) {
            previousNumericTotal = totalPayable
            displayedTotal = formattedTotal
            return@LaunchedEffect
        }
        val start = previousNumericTotal
        val end = totalPayable
        val diff = end.subtract(start)
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        ) {
            val currentVal = if (value >= 0.999f) {
                end
            } else {
                start.add(diff.multiply(BigDecimal.valueOf(value.toDouble())))
                    .setScale(2, RoundingMode.HALF_UP)
            }
            previousNumericTotal = currentVal
            displayedTotal = if (value >= 0.999f) formattedTotal else moneyFormatter(currentVal)
        }
        previousNumericTotal = end
        displayedTotal = formattedTotal
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = contentAlpha }
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(borderGradientColors),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = Brush.verticalGradient(backgroundGradientColors))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = accentColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "💰", fontSize = 13.sp)
                        Text(
                            text = totalPayableLabel.uppercase(),
                            color = badgeTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                AnimatedContent(
                    targetState = displayedTotal,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                    },
                    label = "totalPayableTransition"
                ) { animatedTotalText ->
                    Text(
                        text = animatedTotalText,
                        color = totalValueColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 32.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = totalPayableLabel,
                    color = subtitleColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AutoUpdatedPillBadge(
                visible = showAutoUpdatedBadge && !isInputInvalid,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
            )
        }
    }
}

@Composable
private fun AutoUpdatedPillBadge(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200)),
        exit = fadeOut(tween(250)) + scaleOut(targetScale = 0.85f, animationSpec = tween(250)),
        modifier = modifier
    ) {
        Surface(
            color = Color(0xFF1B5E20).copy(alpha = 0.92f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = stringResource(R.string.auto_updated_badge),
                color = Color(0xFFE8F5E9),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

/**
 * Fixed-height primary calculator action row synchronized via [actionTransition].
 */
@Composable
fun CalculatorActionRow(
    actionTransition: Transition<Boolean>,
    isShareEnabled: Boolean,
    accentColor: Color,
    resetLabel: String,
    calculateLabel: String,
    onResetClick: () -> Unit,
    onCalculateClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isResultVisible = actionTransition.targetState

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onResetClick,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("btn_reset"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accentColor)
        ) {
            Text(
                text = resetLabel,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Button(
            onClick = {
                if (isResultVisible) {
                    onShareClick()
                } else {
                    onCalculateClick()
                }
            },
            enabled = !isResultVisible || isShareEnabled,
            modifier = Modifier
                .weight(1.6f)
                .height(52.dp)
                .testTag("btn_primary_calc_action"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = DarkBackground,
                disabledContainerColor = accentColor.copy(alpha = 0.35f),
                disabledContentColor = DarkBackground.copy(alpha = 0.55f)
            )
        ) {
            actionTransition.AnimatedContent(
                transitionSpec = {
                    fadeIn(tween(300, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(150, easing = FastOutSlowInEasing))
                }
            ) { showShare ->
                if (showShare) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.btn_share_result),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                } else {
                    Text(
                        text = calculateLabel,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * Subtle Play Store rating prompt faded in AFTER the reveal & scroll transition finishes.
 */
@Composable
fun CalculatorRateUsSection(
    visible: Boolean,
    hasClickedRate: Boolean,
    onRateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RateAppPromptCard(
        visible = visible && !hasClickedRate,
        onRateClick = onRateClick,
        topSpacing = 16.dp,
        modifier = modifier
    )
}

/**
 * Shared in-app rating prompt card backed by a single persistent preference state across screens.
 */
@Composable
fun RateAppPromptCard(
    visible: Boolean,
    onRateClick: () -> Unit,
    modifier: Modifier = Modifier,
    topSpacing: Dp = 0.dp,
    bottomSpacing: Dp = 0.dp,
    containerColor: Color = DarkSurface,
    accentColor: Color = GoldPrimary,
    borderColor: Color = accentColor.copy(alpha = 0.30f),
    titleColor: Color = TextPrimary,
    subtitleColor: Color = TextSecondary
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250, easing = FastOutSlowInEasing)) +
            expandVertically(tween(250, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            shrinkVertically(tween(180, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (topSpacing > 0.dp) {
                Spacer(modifier = Modifier.height(topSpacing))
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onRateClick),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.rate_us_card_title),
                            color = titleColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(5) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.rate_us_card_subtitle),
                            color = subtitleColor,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        text = stringResource(R.string.rate_us_action),
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (bottomSpacing > 0.dp) {
                Spacer(modifier = Modifier.height(bottomSpacing))
            }
        }
    }
}

/**
 * Fixed-height sticky single-row Purity & Live Rate bar shown directly beneath the compact top
 * header once the inline Purity and Live Rate cards have finished collapsing. Alpha and placement
 * are driven in the layout/graphicsLayer pass of the parent header so scrolling stays zero-jank.
 */
@Composable
fun StickyCalculatorRateBar(
    purity: String,
    rateWithSymbol: String,
    unitSuffix: String,
    accentColor: Color,
    isGold: Boolean,
    isCustom: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mutedTextColor = if (isSystemDarkThemeGlobal) Color(0xFF9CA3AF) else TextSecondary
    val rateTextColor = if (isGold && isSystemDarkThemeGlobal) Color(0xFFE5C158) else accentColor
    val barBorderColor = if (isSystemDarkThemeGlobal) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    val rateAnnotated = remember(rateWithSymbol, unitSuffix, mutedTextColor, rateTextColor) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = rateTextColor, fontWeight = FontWeight.Bold)) {
                append(rateWithSymbol)
            }
            withStyle(SpanStyle(color = mutedTextColor, fontWeight = FontWeight.Normal)) {
                append(unitSuffix)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurface)
            .border(width = 1.dp, color = barBorderColor, shape = RoundedCornerShape(8.dp))
            .then(
                if (enabled && onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isCustom) accentColor else Color(0xFF4CAF50))
                )
                Text(
                    text = purity,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            FittedBox(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = rateAnnotated,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Builds the formatted share message and branded receipt PNG from [result], then opens the
 * Android share sheet with both the image stream (via FileProvider) and formatted copyable text.
 */
suspend fun launchShareCalculation(
    context: Context,
    result: CalculationResult,
    formatters: com.goldsilver.livecalc.util.LocaleFormatters
) {
    val shareText = ShareFormatter.buildShareText(context, result, formatters)
    val receiptUri = ShareReceiptRenderer.createShareReceiptUri(context, result, formatters)
    ShareUtils.shareImage(
        context = context,
        imageUri = receiptUri,
        text = shareText,
        title = context.getString(R.string.share_calculation_via)
    )
}
