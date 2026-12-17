package com.goldsilver.livecalc.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import java.math.BigDecimal
import kotlin.math.roundToInt

data class HistoryChartPoint(
    val timestamp: Long,
    val price: Double,
    val dateKey: String = "",
    val isToday: Boolean = false
)

@OptIn(ExperimentalTextApi::class)
@Composable
fun HistoryLineChart(
    points: List<HistoryChartPoint>,
    isGold: Boolean,
    currency: String,
    modifier: Modifier = Modifier,
    livePrice: Double? = null,
    isConvertedAtTodayRate: Boolean = false,
    selectedRange: String = "7D",
    showPriceHeader: Boolean = true
) {
    val formatters = LocalLocaleFormatters.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val unitPerGram = stringResource(R.string.unit_per_gram_short)
    val todayLabel = stringResource(R.string.today)
    val lowLabel = stringResource(R.string.low)
    val highLabel = stringResource(R.string.high)
    val currentRateLabel = stringResource(R.string.current_rate)
    val initialRecordLabel = stringResource(R.string.initial_record)

    val safePoints = remember(points) { points.filter { it.price.isFinite() && it.price > 0.0 } }
    if (safePoints.isEmpty()) {
        Box(
            modifier = modifier.background(DarkSurface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.no_historical_data),
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        return
    }

    val prices = safePoints.map { it.price }
    val displayPrice = livePrice?.takeIf { it.isFinite() && it > 0.0 } ?: prices.lastOrNull() ?: 0.0
    val maxPrice = prices.maxOrNull() ?: 0.0
    val minPrice = prices.minOrNull() ?: 0.0
    val maxIndex = prices.indexOf(maxPrice)
    val minIndex = prices.indexOf(minPrice)

    val priceRange = maxPrice - minPrice
    val padding = if (priceRange == 0.0) maxPrice * 0.05 else priceRange * 0.15
    val graphMin = (minPrice - padding).coerceAtLeast(0.0)
    val graphMax = maxPrice + padding

    val animationProgress = remember { Animatable(0f) }
    LaunchedEffect(safePoints, selectedRange) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650)
        )
    }

    val lineColor = if (isGold) GoldPrimary else SilverPrimary
    val gradientColor = if (isGold) GoldLight else SilverLight
    val textMeasurer = rememberTextMeasurer()

    // Precompute formatted X-axis & full dates outside Canvas draw
    val precomputedAxisDates = remember(safePoints, formatters, todayLabel) {
        safePoints.map { pt ->
            if (pt.isToday) todayLabel else formatters.formatShortMonthDay(pt.timestamp)
        }
    }
    val precomputedFullDates = remember(safePoints, formatters, todayLabel) {
        safePoints.map { pt ->
            val medium = formatters.formatDateMedium(pt.timestamp)
            if (pt.isToday) "$todayLabel • $medium" else medium
        }
    }

    Column(
        modifier = modifier
            .background(DarkSurface, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        if (showPriceHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(lowLabel.uppercase(formatters.baseLocale), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatters.formatRatePerUnit(
                            if (minPrice.isFinite()) BigDecimal.valueOf(minPrice) else BigDecimal.ZERO,
                            stringResource(R.string.unit_short_g)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AccentRed
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(currentRateLabel.uppercase(formatters.baseLocale), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatters.formatRatePerUnit(
                            if (displayPrice.isFinite()) BigDecimal.valueOf(displayPrice) else BigDecimal.ZERO,
                            stringResource(R.string.unit_short_g)
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = lineColor
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(highLabel.uppercase(formatters.baseLocale), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = formatters.formatRatePerUnit(
                            if (maxPrice.isFinite()) BigDecimal.valueOf(maxPrice) else BigDecimal.ZERO,
                            stringResource(R.string.unit_short_g)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AccentGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }

        var selectedIndex by remember(safePoints, selectedRange) { mutableStateOf<Int?>(null) }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(safePoints, selectedRange, isRtl) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.pressed) {
                                val position = change.position
                                val width = size.width.toFloat()
                                val numPoints = safePoints.size
                                val edgePad = 10.dp.toPx()
                                val axisPad = 76.dp.toPx()
                                val plotLeftBound = if (isRtl) axisPad else edgePad
                                val plotRightBound = if (isRtl) (width - edgePad) else (width - axisPad)
                                val plotWidth = (plotRightBound - plotLeftBound).coerceAtLeast(40f)
                                if (numPoints > 1 && plotWidth > 0f) {
                                    val normalizedX = if (isRtl) {
                                        (plotRightBound - position.x).coerceIn(0f, plotWidth)
                                    } else {
                                        (position.x - plotLeftBound).coerceIn(0f, plotWidth)
                                    }
                                    val spacing = plotWidth / (numPoints - 1)
                                    selectedIndex = (normalizedX / spacing).roundToInt().coerceIn(0, numPoints - 1)
                                } else if (numPoints == 1) {
                                    selectedIndex = 0
                                }
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            val width = size.width
            val height = size.height
            if (width <= 1f || height <= 1f) return@Canvas
            val numPoints = safePoints.size

            val labelHeight = 24.dp.toPx()
            val chartHeight = (height - labelHeight).coerceAtLeast(10f)
            val topInset = 8.dp.toPx()
            val bottomInset = 8.dp.toPx()
            val plotHeight = (chartHeight - topInset - bottomInset).coerceAtLeast(10f)

            val midPrice = (maxPrice + minPrice) / 2.0
            val yAxisStyle = TextStyle(color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Medium)

            val maxTextResult = textMeasurer.measure(
                text = AnnotatedString(formatters.formatCurrency(maxPrice, decimals = 2)),
                style = yAxisStyle
            )
            val midTextResult = textMeasurer.measure(
                text = AnnotatedString(formatters.formatCurrency(midPrice, decimals = 2)),
                style = yAxisStyle
            )
            val minTextResult = textMeasurer.measure(
                text = AnnotatedString(formatters.formatCurrency(minPrice, decimals = 2)),
                style = yAxisStyle
            )

            val maxLabelWidth = maxOf(maxTextResult.size.width, midTextResult.size.width, minTextResult.size.width)
            val yAxisWidth = maxLabelWidth + 6.dp.toPx()
            val plotGap = 16.dp.toPx()

            val plotLeft: Float
            val plotRight: Float
            val yAxisLabelX: Float
            val gridEndExtensionLeft: Float
            val gridEndExtensionRight: Float
            if (!isRtl) {
                plotLeft = 10.dp.toPx()
                plotRight = (width - yAxisWidth - plotGap).coerceAtLeast(plotLeft + 40f)
                yAxisLabelX = (plotRight + plotGap).coerceAtMost(width - maxLabelWidth)
                gridEndExtensionLeft = plotLeft
                gridEndExtensionRight = plotRight + 8.dp.toPx()
            } else {
                yAxisLabelX = 4.dp.toPx()
                plotLeft = (4.dp.toPx() + yAxisWidth + plotGap).coerceAtMost(width - 50f)
                plotRight = (width - 10.dp.toPx()).coerceAtLeast(plotLeft + 40f)
                gridEndExtensionLeft = plotLeft - 8.dp.toPx()
                gridEndExtensionRight = plotRight
            }
            val plotWidth = plotRight - plotLeft

            val gridColor = if (isSystemDarkThemeGlobal) Color(0xFF2C2C2C) else Color(0xFFE5E5EA)
            val gridStroke = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f))

            val yGridMax = if (graphMax > graphMin) {
                (topInset + plotHeight - ((maxPrice - graphMin) / (graphMax - graphMin) * plotHeight)).toFloat()
            } else topInset
            val yGridMin = if (graphMax > graphMin) {
                (topInset + plotHeight - ((minPrice - graphMin) / (graphMax - graphMin) * plotHeight)).toFloat()
            } else topInset + plotHeight
            val yGridMid = (yGridMax + yGridMin) / 2f

            listOf(
                yGridMax to maxTextResult,
                yGridMid to midTextResult,
                yGridMin to minTextResult
            ).forEach { (yVal, textResult) ->
                drawLine(
                    color = gridColor,
                    start = Offset(gridEndExtensionLeft, yVal),
                    end = Offset(gridEndExtensionRight, yVal),
                    strokeWidth = 1f,
                    pathEffect = gridStroke.pathEffect
                )
                drawText(
                    textLayoutResult = textResult,
                    topLeft = Offset(
                        yAxisLabelX,
                        (yVal - textResult.size.height / 2f).coerceIn(0f, (chartHeight - textResult.size.height).coerceAtLeast(0f))
                    )
                )
            }

            if (numPoints == 1) {
                val centerX = plotLeft + plotWidth / 2f
                val centerY = chartHeight / 2f

                drawCircle(color = lineColor, radius = 12f * animationProgress.value, center = Offset(centerX, centerY))
                drawCircle(color = TextPrimary, radius = 6f * animationProgress.value, center = Offset(centerX, centerY))

                val dateText = precomputedAxisDates.firstOrNull() ?: todayLabel
                val dateTextResult = textMeasurer.measure(
                    text = AnnotatedString(dateText),
                    style = TextStyle(color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                )
                drawText(
                    textLayoutResult = dateTextResult,
                    topLeft = Offset(centerX - dateTextResult.size.width / 2f, chartHeight + 4.dp.toPx())
                )
                return@Canvas
            }

            // Oldest (0) -> Newest (numPoints - 1): flows L->R in LTR and R->L in RTL
            val screenPoints = safePoints.mapIndexed { index, point ->
                val step = plotWidth / (numPoints - 1)
                val x = if (isRtl) plotRight - index * step else plotLeft + index * step
                val rawY = if (graphMax > graphMin) {
                    (topInset + plotHeight - ((point.price - graphMin) / (graphMax - graphMin) * plotHeight)).toFloat()
                } else {
                    topInset + plotHeight / 2f
                }
                val animatedY = chartHeight - ((chartHeight - rawY) * animationProgress.value)
                Offset(x, animatedY)
            }

            val fillPath = Path().apply {
                moveTo(screenPoints.first().x, chartHeight)
                lineTo(screenPoints.first().x, screenPoints.first().y)
                for (i in 1 until numPoints) {
                    val pPrev = screenPoints[i - 1]
                    val pCurr = screenPoints[i]
                    val controlX = (pPrev.x + pCurr.x) / 2f
                    cubicTo(controlX, pPrev.y, controlX, pCurr.y, pCurr.x, pCurr.y)
                }
                lineTo(screenPoints.last().x, chartHeight)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(gradientColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = chartHeight
                )
            )

            val linePath = Path().apply {
                moveTo(screenPoints.first().x, screenPoints.first().y)
                for (i in 1 until numPoints) {
                    val pPrev = screenPoints[i - 1]
                    val pCurr = screenPoints[i]
                    val controlX = (pPrev.x + pCurr.x) / 2f
                    cubicTo(controlX, pPrev.y, controlX, pCurr.y, pCurr.x, pCurr.y)
                }
            }

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val labelIndices = if (numPoints <= 7) {
                safePoints.indices.toList()
            } else {
                val count = if (selectedRange == "30D") 5 else 4
                (0 until count).map { i -> (i * (numPoints - 1) / (count - 1)) }.distinct()
            }

            labelIndices.forEach { index ->
                if (index in 0 until numPoints) {
                    val x = screenPoints[index].x
                    val point = safePoints[index]
                    val dateText = precomputedAxisDates[index]
                    val dateTextLayoutResult = textMeasurer.measure(
                        text = AnnotatedString(dateText),
                        style = TextStyle(
                            color = if (point.isToday) lineColor else TextMuted,
                            fontSize = if (numPoints <= 7) 9.sp else 10.sp,
                            fontWeight = if (point.isToday) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                    val labelW = dateTextLayoutResult.size.width
                    val labelX = (x - labelW / 2f).coerceIn(plotLeft, (plotRight - labelW).coerceAtLeast(plotLeft))
                    val labelY = chartHeight + (labelHeight - dateTextLayoutResult.size.height) / 2f
                    drawText(
                        textLayoutResult = dateTextLayoutResult,
                        topLeft = Offset(labelX, labelY)
                    )
                }
            }

            if (animationProgress.value == 1f && maxIndex != minIndex) {
                val padH = 6.dp.toPx()
                val padV = 2.dp.toPx()

                // High Point
                val highOffset = screenPoints[maxIndex]
                drawCircle(color = AccentGreen, radius = 9f, center = highOffset)
                drawCircle(color = TextPrimary, radius = 4.5f, center = highOffset)

                val highTextResult = textMeasurer.measure(
                    text = AnnotatedString(highLabel),
                    style = TextStyle(color = AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                val highBadgeW = highTextResult.size.width + padH * 2f
                val highBadgeH = highTextResult.size.height + padV * 2f
                val highBadgeX = (highOffset.x - highBadgeW / 2f).coerceIn(plotLeft, (plotRight - highBadgeW).coerceAtLeast(plotLeft))
                val highBadgeY = (highOffset.y - highBadgeH - 6.dp.toPx()).let {
                    if (it < 2.dp.toPx()) highOffset.y + 8.dp.toPx() else it
                }.coerceIn(0f, (chartHeight - highBadgeH).coerceAtLeast(0f))

                drawRoundRect(
                    color = DarkSurface,
                    topLeft = Offset(highBadgeX, highBadgeY),
                    size = Size(highBadgeW, highBadgeH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = AccentGreen,
                    topLeft = Offset(highBadgeX, highBadgeY),
                    size = Size(highBadgeW, highBadgeH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1f)
                )
                drawText(
                    textLayoutResult = highTextResult,
                    topLeft = Offset(highBadgeX + padH, highBadgeY + padV)
                )

                // Low Point
                val lowOffset = screenPoints[minIndex]
                drawCircle(color = AccentRed, radius = 9f, center = lowOffset)
                drawCircle(color = TextPrimary, radius = 4.5f, center = lowOffset)

                val lowTextResult = textMeasurer.measure(
                    text = AnnotatedString(lowLabel),
                    style = TextStyle(color = AccentRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
                val lowBadgeW = lowTextResult.size.width + padH * 2f
                val lowBadgeH = lowTextResult.size.height + padV * 2f
                val lowBadgeX = (lowOffset.x - lowBadgeW / 2f).coerceIn(plotLeft, (plotRight - lowBadgeW).coerceAtLeast(plotLeft))
                val lowBadgeY = (lowOffset.y + 8.dp.toPx()).let {
                    if (it + lowBadgeH > chartHeight - 2.dp.toPx()) lowOffset.y - lowBadgeH - 6.dp.toPx() else it
                }.coerceIn(0f, (chartHeight - lowBadgeH).coerceAtLeast(0f))

                drawRoundRect(
                    color = DarkSurface,
                    topLeft = Offset(lowBadgeX, lowBadgeY),
                    size = Size(lowBadgeW, lowBadgeH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = AccentRed,
                    topLeft = Offset(lowBadgeX, lowBadgeY),
                    size = Size(lowBadgeW, lowBadgeH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1f)
                )
                drawText(
                    textLayoutResult = lowTextResult,
                    topLeft = Offset(lowBadgeX + padH, lowBadgeY + padV)
                )
            }

            selectedIndex?.let { index ->
                if (index in screenPoints.indices && index in safePoints.indices) {
                    val selectedOffset = screenPoints[index]
                    val selectedPoint = safePoints[index]

                    drawLine(
                        color = TextMuted.copy(alpha = 0.6f),
                        start = Offset(selectedOffset.x, 0f),
                        end = Offset(selectedOffset.x, chartHeight),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                    drawLine(
                        color = TextMuted.copy(alpha = 0.35f),
                        start = Offset(plotLeft, selectedOffset.y),
                        end = Offset(plotRight, selectedOffset.y),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )

                    drawCircle(color = lineColor, radius = 12f, center = selectedOffset)
                    drawCircle(color = DarkBackground, radius = 6f, center = selectedOffset)

                    val prevPoint = if (index > 0) safePoints[index - 1] else null
                    val diff = prevPoint?.let { selectedPoint.price - it.price }
                    val diffPercent = if (prevPoint != null && prevPoint.price > 0) {
                        ((selectedPoint.price - prevPoint.price) / prevPoint.price) * 100.0
                    } else null

                    val tooltipDate = precomputedFullDates[index]
                    val pricePart = formatters.formatCurrency(selectedPoint.price, decimals = 2, isolateRtl = false)
                    val tooltipRate = formatters.isolateLtrIfRtl("$pricePart $unitPerGram")

                    val dateResult = textMeasurer.measure(
                        text = AnnotatedString(tooltipDate),
                        style = TextStyle(color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    )
                    val rateResult = textMeasurer.measure(
                        text = AnnotatedString(tooltipRate),
                        style = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )

                    val changeString: String
                    val changeColor: Color
                    if (diff != null && diffPercent != null) {
                        val absDiffStr = formatters.formatCurrency(kotlin.math.abs(diff), decimals = 2, isolateRtl = false)
                        val absPctStr = formatters.formatPercent(kotlin.math.abs(diffPercent), decimals = 2, signed = false, isolateRtl = false)
                        if (diff > 0.001) {
                            changeString = formatters.isolateLtrIfRtl("▲ $absDiffStr ($absPctStr)")
                            changeColor = AccentGreen
                        } else if (diff < -0.001) {
                            changeString = formatters.isolateLtrIfRtl("▼ $absDiffStr ($absPctStr)")
                            changeColor = AccentRed
                        } else {
                            changeString = formatters.isolateLtrIfRtl("$absDiffStr ($absPctStr)")
                            changeColor = TextMuted
                        }
                    } else {
                        changeString = initialRecordLabel
                        changeColor = TextMuted
                    }

                    val changeResult = textMeasurer.measure(
                        text = AnnotatedString(changeString),
                        style = TextStyle(color = changeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )

                    val tooltipPadding = 16f
                    val boxWidth = maxOf(dateResult.size.width, rateResult.size.width, changeResult.size.width) + tooltipPadding * 2f
                    val boxHeight = dateResult.size.height + rateResult.size.height + changeResult.size.height + tooltipPadding * 2f

                    var boxX = selectedOffset.x - boxWidth / 2f
                    boxX = boxX.coerceIn(plotLeft, (plotRight - boxWidth).coerceAtLeast(plotLeft))

                    var boxY = selectedOffset.y - boxHeight - 20f
                    if (boxY < 0f) boxY = selectedOffset.y + 20f

                    drawRoundRect(
                        color = DarkSurface,
                        topLeft = Offset(boxX, boxY),
                        size = Size(boxWidth, boxHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = lineColor.copy(alpha = 0.5f),
                        topLeft = Offset(boxX, boxY),
                        size = Size(boxWidth, boxHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                        style = Stroke(width = 1.5f)
                    )

                    val textX = boxX + tooltipPadding
                    val dateY = boxY + tooltipPadding * 0.5f
                    val rateY = dateY + dateResult.size.height + 2f
                    val changeY = rateY + rateResult.size.height + 2f

                    drawText(textLayoutResult = dateResult, topLeft = Offset(textX, dateY))
                    drawText(textLayoutResult = rateResult, topLeft = Offset(textX, rateY))
                    drawText(textLayoutResult = changeResult, topLeft = Offset(textX, changeY))
                }
            }
        }

        if (isConvertedAtTodayRate) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.converted_at_today_rate),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
