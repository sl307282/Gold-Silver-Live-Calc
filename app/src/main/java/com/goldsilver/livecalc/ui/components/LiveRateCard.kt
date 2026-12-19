@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.goldsilver.livecalc.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.SilverPrimary
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.util.CurrencyFormatter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A container that scales down its child content if it exceeds the available maximum width,
 * equivalent to Flutter's FittedBox(fit = BoxFit.scaleDown).
 * It preserves baseline alignment when placed inside a Row with Modifier.alignByBaseline().
 */
@Composable
fun FittedBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    SubcomposeLayout(modifier = modifier) { constraints ->
        val measurable = subcompose("fitted_child", content).firstOrNull()
            ?: return@SubcomposeLayout layout(0, 0) {}

        val placeable = measurable.measure(
            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity, minHeight = 0)
        )

        val scale = if (constraints.hasBoundedWidth && constraints.maxWidth > 0 && placeable.width > constraints.maxWidth) {
            constraints.maxWidth.toFloat() / placeable.width.toFloat()
        } else {
            1f
        }

        val targetWidth = if (constraints.hasBoundedWidth) {
            (placeable.width * scale).toInt().coerceIn(constraints.minWidth, constraints.maxWidth)
        } else {
            (placeable.width * scale).toInt()
        }

        val targetHeight = if (constraints.hasBoundedHeight) {
            (placeable.height * scale).toInt().coerceIn(constraints.minHeight, constraints.maxHeight)
        } else {
            (placeable.height * scale).toInt()
        }

        val rawBaseline = placeable[FirstBaseline]
        val scaledBaseline = if (rawBaseline != AlignmentLine.Unspecified) {
            (rawBaseline * scale).toInt()
        } else {
            AlignmentLine.Unspecified
        }

        val isRtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val originX = if (isRtl) 1f else 0f
        layout(
            width = targetWidth,
            height = targetHeight,
            alignmentLines = if (scaledBaseline != AlignmentLine.Unspecified) {
                mapOf(FirstBaseline to scaledBaseline)
            } else {
                emptyMap()
            }
        ) {
            placeable.placeRelativeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(originX, 0f)
            }
        }
    }
}

/**
 * Shared responsive Live Rate Card synchronized via [compactTransition] so compact/expanded transitions
 * run on the exact same clock as the rest of the calculator screen without nested animateContentSize.
 */
@Composable
fun LiveRateCard(
    label: String,
    price: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    isCustom: Boolean = false,
    onResetToLive: (() -> Unit)? = null,
    isEditingRate: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    customRateInput: String = "",
    onCustomRateChange: ((String) -> Unit)? = null,
    onConfirmEdit: (() -> Unit)? = null,
    rateRequester: BringIntoViewRequester? = null,
    currency: String = "",
    currencySymbol: String = "",
    isCompact: Boolean = false,
    compactUnit: String = "",
    compactTransition: Transition<Boolean>? = null
) {
    val coroutineScope = rememberCoroutineScope()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        if (isEditingRate) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rateInput = rememberAmountInput(customRateInput, { onCustomRateChange?.invoke(it) })
                OutlinedTextField(
                    value = rateInput.value,
                    onValueChange = rateInput.onValueChange,
                    visualTransformation = rememberAmountTransformation(),
                    supportingText = { AmountInWords(customRateInput) },
                    label = { Text(stringResource(R.string.rate_per_unit, currency), lineHeight = 18.sp) },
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
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .then(
                            if (rateRequester != null) Modifier.bringIntoViewRequester(rateRequester) else Modifier
                        )
                        .onFocusChanged {
                            if (it.isFocused && rateRequester != null) {
                                coroutineScope.launch {
                                    rateRequester.bringIntoView()
                                }
                            }
                        },
                    singleLine = true
                )
                IconButton(onClick = { onConfirmEdit?.invoke() }) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.cd_confirm_rate),
                        tint = accentColor
                    )
                }
            }
        } else {
            val compactFraction = if (compactTransition != null) {
                compactTransition.animateFloat(
                    transitionSpec = { tween(300, easing = FastOutSlowInEasing) },
                    label = "liveRateCompact"
                ) { if (it) 1f else 0f }.value
            } else {
                if (isCompact) 1f else 0f
            }

            val localeFormatters = LocalLocaleFormatters.current
            val resolvedSymbol = remember(currencySymbol, currency, localeFormatters) {
                when {
                    currencySymbol.isNotBlank() -> currencySymbol
                    currency.isNotBlank() -> CurrencyFormatter.getCurrencySymbol(currency).trim()
                    else -> localeFormatters.currencySymbol.trim()
                }
            }
            val compactDisplayPrice = remember(resolvedSymbol, price, currency, localeFormatters) {
                val joined = if (currency.equals("AED", ignoreCase = true)) {
                    "$resolvedSymbol $price"
                } else {
                    "$resolvedSymbol$price"
                }
                localeFormatters.isolateLtrIfRtl(joined)
            }

            SubcomposeLayout(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
            ) { constraints ->
                val childConstraints = constraints.copy(minHeight = 0)
                val fullPlaceable = subcompose("full_rate") {
                    FullLiveRateContent(
                        label = label,
                        price = price,
                        unit = unit,
                        accentColor = accentColor,
                        isCustom = isCustom,
                        onResetToLive = onResetToLive,
                        onEditClick = onEditClick
                    )
                }.firstOrNull()?.measure(childConstraints)

                val compactPlaceable = subcompose("compact_rate") {
                    CompactLiveRateContent(
                        label = label,
                        compactPriceText = compactDisplayPrice,
                        compactUnitText = compactUnit.ifBlank { unit },
                        accentColor = accentColor,
                        onEditClick = onEditClick
                    )
                }.firstOrNull()?.measure(childConstraints)

                val fullH = fullPlaceable?.height ?: 0
                val compactH = compactPlaceable?.height ?: fullH
                val currentH = (fullH + (compactH - fullH) * compactFraction).roundToInt().coerceAtLeast(0)

                val fullAlpha = (1f - compactFraction * 1.5f).coerceIn(0f, 1f)
                val compactAlpha = ((compactFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)

                layout(constraints.maxWidth, currentH) {
                    if (fullAlpha > 0f && fullPlaceable != null) {
                        fullPlaceable.placeRelativeWithLayer(0, 0) { alpha = fullAlpha }
                    }
                    if (compactAlpha > 0f && compactPlaceable != null) {
                        compactPlaceable.placeRelativeWithLayer(0, 0) { alpha = compactAlpha }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLiveRateContent(
    label: String,
    compactPriceText: String,
    compactUnitText: String,
    accentColor: Color,
    onEditClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.widthIn(max = 140.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50))
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            FittedBox(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = compactPriceText,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = compactUnitText,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                softWrap = false
            )
        }

        if (onEditClick != null) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onEditClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.cd_edit_rate),
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FullLiveRateContent(
    label: String,
    price: String,
    unit: String,
    accentColor: Color,
    isCustom: Boolean,
    onResetToLive: (() -> Unit)?,
    onEditClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                )
                Text(
                    text = label,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCustom && onResetToLive != null) {
                    Text(
                        text = stringResource(R.string.reset_to_live),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onResetToLive() }
                            .padding(start = 2.dp)
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val totalWidthPx = constraints.maxWidth
                val density = LocalDensity.current
                val textMeasurer = rememberTextMeasurer()

                val unitStyle = remember { TextStyle(fontSize = 12.sp, color = TextSecondary) }
                val unitMeasure = remember(unit, unitStyle) {
                    textMeasurer.measure(AnnotatedString(unit), style = unitStyle)
                }
                val unitWidthPx = unitMeasure.size.width
                val spacingPx = with(density) { 6.dp.roundToPx() }
                val spaceForPricePx = totalWidthPx - unitWidthPx - spacingPx

                val basePriceStyle = remember(accentColor) {
                    TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = accentColor)
                }
                val priceMeasure = remember(price, basePriceStyle) {
                    textMeasurer.measure(AnnotatedString(price), style = basePriceStyle)
                }
                val priceWidthPx = priceMeasure.size.width

                val minPriceSpacePx = with(density) { 72.dp.roundToPx() }
                val shouldWrap = spaceForPricePx < minPriceSpacePx ||
                    (priceWidthPx > 0 && spaceForPricePx.toFloat() / priceWidthPx.toFloat() < 0.40f)

                if (!shouldWrap) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        FittedBox(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .alignByBaseline()
                        ) {
                            AnimatedContent(
                                targetState = price,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                                },
                                label = "liveRatePriceSwap"
                            ) { animatedPrice ->
                                Text(
                                    text = animatedPrice,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = unit,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FittedBox(modifier = Modifier.fillMaxWidth()) {
                            AnimatedContent(
                                targetState = price,
                                transitionSpec = {
                                    fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                                },
                                label = "liveRatePriceWrapSwap"
                            ) { animatedPrice ->
                                Text(
                                    text = animatedPrice,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Text(
                            text = unit,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (onEditClick != null) {
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.cd_edit_rate),
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Preview(name = "Gold 320dp Phone (1.3x Font Scale)", widthDp = 320, fontScale = 1.3f)
@Composable
fun LiveRateCardGold320Preview() {
    LiveRateCard(
        label = "Live Rate (22K)",
        price = "13,106.84",
        unit = "INR / gram",
        accentColor = GoldPrimary,
        onEditClick = {}
    )
}

@Preview(name = "Silver 320dp Phone Large Price (1.3x Font Scale)", widthDp = 320, fontScale = 1.3f)
@Composable
fun LiveRateCardSilver320Preview() {
    LiveRateCard(
        label = "Live Rate (999)",
        price = "1,00,000.00",
        unit = "INR / kg",
        accentColor = SilverPrimary,
        onEditClick = {}
    )
}

@Preview(name = "Gold 360dp Phone Standard", widthDp = 360)
@Composable
fun LiveRateCardGold360Preview() {
    LiveRateCard(
        label = "Live Rate (24K)",
        price = "7,620.50",
        unit = "INR / gram",
        accentColor = GoldPrimary,
        onEditClick = {}
    )
}

@Preview(name = "Gold 411dp Phone Custom Rate", widthDp = 411, fontScale = 1.3f)
@Composable
fun LiveRateCardGold411CustomPreview() {
    LiveRateCard(
        label = "Custom Rate (18K)",
        price = "1,25,500.00",
        unit = "INR / gram",
        accentColor = GoldPrimary,
        isCustom = true,
        onResetToLive = {},
        onEditClick = {}
    )
}
