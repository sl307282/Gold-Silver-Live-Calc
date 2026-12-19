package com.goldsilver.livecalc.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import kotlin.math.abs

private const val NUMBER_ROLL_DURATION_MS = 450

/**
 * Smoothly interpolates a [Double] value across frames using [Animatable] without losing
 * precision on large crore amounts, snapping on initial composition with zero initial flicker.
 */
@Composable
fun rememberAnimatedDouble(targetValue: Double): Double {
    val safeTarget = if (targetValue.isFinite()) targetValue else 0.0
    var startValue by remember { mutableDoubleStateOf(safeTarget) }
    var endValue by remember { mutableDoubleStateOf(safeTarget) }
    var initialized by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(safeTarget) {
        if (!initialized) {
            initialized = true
            startValue = safeTarget
            endValue = safeTarget
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val currentlyDisplayed = startValue + (endValue - startValue) * progress.value.toDouble()
        if (abs(currentlyDisplayed - safeTarget) < 1e-6) {
            startValue = safeTarget
            endValue = safeTarget
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        startValue = currentlyDisplayed
        endValue = safeTarget
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = NUMBER_ROLL_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )
        startValue = safeTarget
        endValue = safeTarget
    }

    return startValue + (endValue - startValue) * progress.value.toDouble()
}

/**
 * Reusable currency rolling text formatting every frame with Indian number grouping via
 * [LocaleFormatters]. Animation state stays local to this composable to prevent screen-wide recomposition.
 */
@Composable
fun AnimatedRupeeText(
    value: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    formatters: LocaleFormatters = LocalLocaleFormatters.current,
    signed: Boolean = false,
    negate: Boolean = false,
    decimals: Int? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val safeTarget = if (value.isFinite()) value else 0.0
    val animated = rememberAnimatedDouble(safeTarget)
    val absTarget = abs(safeTarget)
    val resolvedDecimals = decimals ?: if (absTarget > 0.0 && absTarget < 100.0) 2 else 0

    val displayText = when {
        negate -> {
            if (absTarget < 0.005 && abs(animated) < 0.005) {
                formatters.formatCurrency(0.0, decimals = 0)
            } else {
                formatters.formatCurrency(-abs(animated), decimals = resolvedDecimals)
            }
        }
        signed -> formatters.formatSignedCurrency(animated, decimals = resolvedDecimals)
        else -> formatters.formatCurrency(animated, decimals = resolvedDecimals)
    }

    Text(
        text = displayText,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}

/**
 * Reusable gram weight rolling text formatted to 3 decimals every frame.
 */
@Composable
fun AnimatedGramsText(
    value: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    formatters: LocaleFormatters = LocalLocaleFormatters.current,
    unitSuffix: String = " g",
    decimals: Int = 3,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val safeTarget = if (value.isFinite()) value else 0.0
    val animated = rememberAnimatedDouble(safeTarget)
    val formattedNumber = formatters.formatNumber(
        animated,
        minDecimals = decimals,
        maxDecimals = decimals
    )

    Text(
        text = "$formattedNumber$unitSuffix",
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier
    )
}
