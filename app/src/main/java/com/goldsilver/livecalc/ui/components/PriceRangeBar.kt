package com.goldsilver.livecalc.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.*
import kotlin.math.roundToInt

/**
 * Price range fraction calculator.
 * fraction = (current - low) / (high - low), clamped to 0..1; if high <= low or non-finite, fraction = 0.5.
 */
fun calculatePriceRangeFraction(current: Double, low: Double, high: Double): Float {
    if (!current.isFinite() || !low.isFinite() || !high.isFinite() || high <= low) return 0.5f
    val f = (current - low) / (high - low)
    return if (f.isFinite()) f.coerceIn(0.0, 1.0).toFloat() else 0.5f
}

enum class PriceRangeStatus {
    AT_LOW,
    NEAR_LOW,
    MID_RANGE,
    NEAR_HIGH,
    AT_HIGH
}

fun getPriceRangeStatus(fraction: Float): PriceRangeStatus {
    return when {
        fraction < 0.05f -> PriceRangeStatus.AT_LOW
        fraction > 0.95f -> PriceRangeStatus.AT_HIGH
        fraction < 0.33f -> PriceRangeStatus.NEAR_LOW
        fraction <= 0.66f -> PriceRangeStatus.MID_RANGE
        else -> PriceRangeStatus.NEAR_HIGH
    }
}

fun getPriceRangeCaption(
    status: PriceRangeStatus,
    periodLabel: String,
    atLowTemplate: String,
    atHighTemplate: String,
    nearLowText: String,
    midText: String,
    nearHighText: String
): String {
    return when (status) {
        PriceRangeStatus.AT_LOW -> String.format(atLowTemplate, periodLabel)
        PriceRangeStatus.NEAR_LOW -> nearLowText
        PriceRangeStatus.MID_RANGE -> midText
        PriceRangeStatus.NEAR_HIGH -> nearHighText
        PriceRangeStatus.AT_HIGH -> String.format(atHighTemplate, periodLabel)
    }
}

/**
 * RTL-aware, fontScale-safe Price Range indicator bar for Historical Trends.
 */
@Composable
fun PriceRangeBar(
    low: Double,
    high: Double,
    current: Double,
    periodLabel: String,
    formatter: (Double) -> String,
    modifier: Modifier = Modifier
) {
    val safeLow = if (low.isFinite()) low else 0.0
    val safeHigh = if (high.isFinite()) high else safeLow
    val safeCurrent = if (current.isFinite()) current else safeLow

    val targetFraction = calculatePriceRangeFraction(safeCurrent, safeLow, safeHigh)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "priceRangeFraction"
    )

    val safeAnimatedFraction = if (animatedFraction.isFinite()) animatedFraction.coerceIn(0f, 1f) else 0.5f
    val percentInt = (targetFraction * 100f).roundToInt()
    val formattedLow = formatter(safeLow)
    val formattedHigh = formatter(safeHigh)
    val formattedCurrent = formatter(safeCurrent)

    val contentDesc = stringResource(
        R.string.range_content_desc,
        percentInt,
        periodLabel,
        formattedLow,
        formattedHigh
    )

    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val textMeasurer = rememberTextMeasurer()
    val todayText = stringResource(R.string.range_today_label, formattedCurrent)
    val todayStyle = MaterialTheme.typography.labelSmall
    val measuredText = remember(todayText, todayStyle) {
        textMeasurer.measure(
            text = AnnotatedString(todayText),
            style = todayStyle
        )
    }
    val textWidth = measuredText.size.width.toFloat()

    val status = getPriceRangeStatus(targetFraction)
    val (captionText, captionColor) = when (status) {
        PriceRangeStatus.AT_LOW -> stringResource(R.string.range_at_low, periodLabel) to AccentRed
        PriceRangeStatus.AT_HIGH -> stringResource(R.string.range_at_high, periodLabel) to AccentGreen
        PriceRangeStatus.NEAR_LOW -> stringResource(R.string.range_near_low) to TextMuted
        PriceRangeStatus.MID_RANGE -> stringResource(R.string.range_mid) to TextMuted
        PriceRangeStatus.NEAR_HIGH -> stringResource(R.string.range_near_high) to TextMuted
    }

    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDesc
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.range_low_label, formattedLow),
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceColor.copy(alpha = 0.7f)
            )
            Text(
                text = stringResource(R.string.range_high_label, formattedHigh),
                style = MaterialTheme.typography.labelSmall,
                color = onSurfaceColor.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val maxWidthPx = with(density) { maxWidth.toPx() }
            val dotRadiusPx = with(density) { 7.dp.toPx() }
            val trackHeightPx = with(density) { 6.dp.toPx() }
            val trackCenterY = with(density) { 10.dp.toPx() }
            val trackTop = trackCenterY - trackHeightPx / 2f

            val usableWidth = (maxWidthPx - 2 * dotRadiusPx).coerceAtLeast(0f)
            // In RTL, Low sits on the right (maxWidthPx - dotRadiusPx) and High sits on the left
            val rawDotXPx = if (isRtl) {
                maxWidthPx - dotRadiusPx - safeAnimatedFraction * usableWidth
            } else {
                dotRadiusPx + safeAnimatedFraction * usableWidth
            }
            val dotXPx = if (rawDotXPx.isFinite()) {
                rawDotXPx.coerceIn(0f, maxWidthPx.coerceAtLeast(0f))
            } else {
                0f
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                ) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val safeDotX = dotXPx.coerceIn(0f, size.width)
                    drawRoundRect(
                        color = onSurfaceColor.copy(alpha = 0.12f),
                        topLeft = Offset(0f, trackTop),
                        size = Size(size.width, trackHeightPx),
                        cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                    )

                    if (!isRtl) {
                        val fillWidth = safeDotX.coerceIn(0f, size.width)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFFF5252), Color(0xFFFFB300), Color(0xFF4ADE80)),
                                    startX = 0f,
                                    endX = size.width
                                ),
                                topLeft = Offset(0f, trackTop),
                                size = Size(fillWidth, trackHeightPx),
                                cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                            )
                        }
                    } else {
                        val startFillX = safeDotX.coerceIn(0f, size.width)
                        val fillWidth = (size.width - startFillX).coerceAtLeast(0f)
                        if (fillWidth > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF4ADE80), Color(0xFFFFB300), Color(0xFFFF5252)),
                                    startX = 0f,
                                    endX = size.width
                                ),
                                topLeft = Offset(startFillX, trackTop),
                                size = Size(fillWidth, trackHeightPx),
                                cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)
                            )
                        }
                    }

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = dotRadiusPx + with(density) { 1.5.dp.toPx() },
                        center = Offset(safeDotX, trackCenterY + with(density) { 1.dp.toPx() })
                    )
                    drawCircle(
                        color = GoldPrimary,
                        radius = dotRadiusPx,
                        center = Offset(safeDotX, trackCenterY)
                    )
                    drawCircle(
                        color = DarkBackground,
                        radius = dotRadiusPx,
                        center = Offset(safeDotX, trackCenterY),
                        style = Stroke(width = with(density) { 2.dp.toPx() })
                    )
                }

                // Render clamped physical horizontal position cleanly regardless of active RTL container
                var textWidthPx by remember(todayText) { mutableFloatStateOf(textWidth) }
                val rawTextX = dotXPx - (textWidthPx / 2f)
                val clampedTextX = rawTextX.coerceIn(0f, (maxWidthPx - textWidthPx).coerceAtLeast(0f))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = todayText,
                            style = todayStyle,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            onTextLayout = { textLayoutResult ->
                                val actualW = textLayoutResult.size.width.toFloat()
                                if (actualW > 0f && actualW != textWidthPx) {
                                    textWidthPx = actualW
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                translationX = clampedTextX
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = captionText,
            style = MaterialTheme.typography.labelSmall,
            color = captionColor,
            fontWeight = FontWeight.Medium
        )
    }
}
