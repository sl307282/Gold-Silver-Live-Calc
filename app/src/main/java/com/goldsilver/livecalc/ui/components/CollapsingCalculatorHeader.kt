@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.goldsilver.livecalc.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.SilverPrimary

/**
 * Total height delta collapsed:
 * - TopAppBar delta: 64dp - 48dp = 16dp
 * - Purity card + spacing: 72dp + 12dp = 84dp
 * - Live rate card + spacing: 86dp + 12dp = 98dp
 * Total = 198dp
 */
val COLLAPSING_HEADER_MAX_COLLAPSE_DP: Dp = 216.dp

/**
 * Reusable collapsing header for Gold and Silver Calculator screens.
 *
 * Implements:
 * 1. Smoothly shrinking TopAppBar:
 *    - Expanded: 64dp height, 22sp title
 *    - Collapsed: 48dp height, 16sp title (pinned with back arrow always visible)
 * 2. Staged collapse of cards:
 *    - Phase 1 (0f..0.5f): Purity card shrinks height and fades out (alpha 1 -> 0)
 *    - Phase 2 (0.5f..1.0f): Live Rate card shrinks height and fades out (alpha 1 -> 0)
 * 3. Compact one-line summary badge:
 *    - Fades in over (0.7f..1.0f) inside the top bar next to the title (e.g. "24K • ₹13,690.80/g")
 *    - Clicking the badge expands the header back to top
 */
@Composable
fun CollapsingCalculatorHeader(
    title: String,
    accentColor: Color,
    onBack: () -> Unit,
    collapseFraction: Float,
    summaryText: String,
    onSummaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    purityContent: @Composable () -> Unit,
    liveRateContent: @Composable () -> Unit
) {
    val clampedFraction = collapseFraction.coerceIn(0f, 1f)
    val density = LocalDensity.current
    var measuredPurityHeightPx by remember { mutableIntStateOf(0) }
    var measuredLiveRateHeightPx by remember { mutableIntStateOf(0) }
    val expandedPurityHeightDp = if (measuredPurityHeightPx > 0) with(density) { measuredPurityHeightPx.toDp() } else 88.dp
    val expandedLiveRateHeightDp = if (measuredLiveRateHeightPx > 0) with(density) { measuredLiveRateHeightPx.toDp() } else 86.dp

    // Top app bar lerps: 64dp -> 48dp, 22sp -> 16sp
    val topBarHeight = lerp(64.dp, 48.dp, clampedFraction)
    val titleFontSize = lerp(22.sp, 16.sp, clampedFraction)

    // Summary badge fades in during the last 30% of collapse (0.7f..1.0f)
    val summaryAlpha = ((clampedFraction - 0.70f) / 0.30f).coerceIn(0f, 1f)

    // Phase 1 (0f..0.50f): Purity card collapses and fades out
    val purityFraction = (clampedFraction / 0.50f).coerceIn(0f, 1f)
    val purityAlpha = 1f - purityFraction
    val purityHeight = lerp(expandedPurityHeightDp, 0.dp, purityFraction)
    val puritySpacing = lerp(12.dp, 0.dp, purityFraction)

    // Phase 2 (0.50f..1.0f): Live Rate card collapses and fades out
    val liveRateFraction = ((clampedFraction - 0.50f) / 0.50f).coerceIn(0f, 1f)
    val liveRateAlpha = 1f - liveRateFraction
    val liveRateHeight = lerp(expandedLiveRateHeightDp, 0.dp, liveRateFraction)
    val liveRateSpacing = lerp(12.dp, 0.dp, liveRateFraction)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(DarkBackground)
    ) {
        // ── 1. Top App Bar ───────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(topBarHeight),
            color = DarkBackground
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Text(
                        text = title,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleFontSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (summaryAlpha > 0.01f) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = DarkSurface,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .graphicsLayer { alpha = summaryAlpha }
                                .then(
                                    if (onSummaryClick != null) {
                                        Modifier.clickable { onSummaryClick() }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Text(
                                text = summaryText,
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── 2. Purity Card (Collapses in Phase 1) ─────────────────────────
        if (purityFraction < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .then(if (purityFraction == 0f) Modifier.wrapContentHeight() else Modifier.height(purityHeight))
                    .graphicsLayer {
                        alpha = purityAlpha
                        clip = purityFraction > 0f
                    }
                    .onSizeChanged { size ->
                        if (purityFraction == 0f && size.height > 0) {
                            measuredPurityHeightPx = size.height
                        }
                    }
            ) {
                purityContent()
            }
            if (puritySpacing > 0.dp) {
                Spacer(modifier = Modifier.height(puritySpacing))
            }
        }

        // ── 3. Live Rate Card (Collapses in Phase 2) ──────────────────────
        if (liveRateFraction < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .then(if (liveRateFraction == 0f) Modifier.wrapContentHeight() else Modifier.height(liveRateHeight))
                    .graphicsLayer {
                        alpha = liveRateAlpha
                        clip = liveRateFraction > 0f
                    }
                    .onSizeChanged { size ->
                        if (liveRateFraction == 0f && size.height > 0) {
                            measuredLiveRateHeightPx = size.height
                        }
                    }
            ) {
                liveRateContent()
            }
            if (liveRateSpacing > 0.dp) {
                Spacer(modifier = Modifier.height(liveRateSpacing))
            }
        }
    }
}

// ── Previews ─────────────────────────────────────────────────────────────────

@Preview(name = "Expanded Header (0%)", widthDp = 360)
@Composable
fun CollapsingHeaderExpandedPreview() {
    CollapsingCalculatorHeader(
        title = "Gold Calculator",
        accentColor = GoldPrimary,
        onBack = {},
        collapseFraction = 0f,
        summaryText = "24K • ₹13,690.80/g",
        purityContent = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                color = DarkSurface
            ) {
                Text(
                    text = "Purity (24K, 22K, 18K, 14K)",
                    color = GoldPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        },
        liveRateContent = {
            LiveRateCard(
                label = "Live Rate (24K)",
                price = "13,690.80",
                unit = "INR / gram",
                accentColor = GoldPrimary
            )
        }
    )
}

@Preview(name = "Partially Collapsed (50%)", widthDp = 360)
@Composable
fun CollapsingHeaderHalfCollapsedPreview() {
    CollapsingCalculatorHeader(
        title = "Gold Calculator",
        accentColor = GoldPrimary,
        onBack = {},
        collapseFraction = 0.5f,
        summaryText = "24K • ₹13,690.80/g",
        purityContent = {},
        liveRateContent = {
            LiveRateCard(
                label = "Live Rate (24K)",
                price = "13,690.80",
                unit = "INR / gram",
                accentColor = GoldPrimary
            )
        }
    )
}

@Preview(name = "Fully Collapsed (100%)", widthDp = 360)
@Composable
fun CollapsingHeaderFullyCollapsedPreview() {
    CollapsingCalculatorHeader(
        title = "Gold Calculator",
        accentColor = GoldPrimary,
        onBack = {},
        collapseFraction = 1f,
        summaryText = "24K • ₹13,690.80/g",
        purityContent = {},
        liveRateContent = {}
    )
}
