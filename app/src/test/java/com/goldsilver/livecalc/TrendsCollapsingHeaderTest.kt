package com.goldsilver.livecalc

import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.ui.screens.TRENDS_COLLAPSE_RANGE_DP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendsCollapsingHeaderTest {

    data class TrendsHeaderState(
        val topBarHeightDp: Float,
        val titleFontSizeSp: Float,
        val row1HeightDp: Float,
        val toggleWeight: Float,
        val compactChipsWeight: Float,
        val compactChipsAlpha: Float,
        val row2ExpandedChipsHeightDp: Float,
        val row2ExpandedChipsAlpha: Float,
        val row3LowHighHeightDp: Float,
        val row3LowHighAlpha: Float
    )

    private fun calculateTrendsHeaderState(collapseFraction: Float): TrendsHeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)

        // Top bar lerp: 56dp -> 48dp, 20sp -> 16sp
        val topBarHeightDp = 56f + (48f - 56f) * clamped
        val titleFontSizeSp = 20f + (16f - 20f) * clamped

        // Row 1: Toggle + Compact Chips lerp
        val row1HeightDp = 44f + (32f - 44f) * clamped
        val toggleWeight = 1.0f + (0.44f - 1.0f) * clamped
        val compactChipsWeight = 0.001f + (0.56f - 0.001f) * clamped
        val compactChipsAlpha = ((clamped - 0.25f) / 0.75f).coerceIn(0f, 1f)

        // Row 2: Expanded Chips lerp (fades out and shrinks)
        val row2Alpha = (1f - clamped * 1.6f).coerceIn(0f, 1f)
        val row2Height = 38f + (0f - 38f) * (clamped * 1.4f).coerceIn(0f, 1f)

        // Row 3: Low / Current / High Price Row lerp (fades out and shrinks to 0)
        val row3Alpha = (1f - clamped * 2.0f).coerceIn(0f, 1f)
        val row3Height = 48f + (0f - 48f) * (clamped * 2.0f).coerceIn(0f, 1f)

        return TrendsHeaderState(
            topBarHeightDp = topBarHeightDp,
            titleFontSizeSp = titleFontSizeSp,
            row1HeightDp = row1HeightDp,
            toggleWeight = toggleWeight,
            compactChipsWeight = compactChipsWeight,
            compactChipsAlpha = compactChipsAlpha,
            row2ExpandedChipsHeightDp = row2Height,
            row2ExpandedChipsAlpha = row2Alpha,
            row3LowHighHeightDp = row3Height,
            row3LowHighAlpha = row3Alpha
        )
    }

    private fun calculateFlingTarget(
        currentOffset: Float,
        maxCollapsePx: Float,
        velocityY: Float
    ): Float {
        return when {
            velocityY < -300f -> maxCollapsePx
            velocityY > 300f -> 0f
            currentOffset > maxCollapsePx / 2f -> maxCollapsePx
            else -> 0f
        }
    }

    @Test
    fun testTrendsCollapseRangeDpConstant() {
        assertEquals(128.dp, TRENDS_COLLAPSE_RANGE_DP)
    }

    @Test
    fun testExpandedStateAtZeroFraction() {
        val state = calculateTrendsHeaderState(0f)

        // Top bar full size
        assertEquals(56f, state.topBarHeightDp, 0.001f)
        assertEquals(20f, state.titleFontSizeSp, 0.001f)

        // Row 1: Toggle takes full width (weight = 1.0f), compact chips invisible
        assertEquals(44f, state.row1HeightDp, 0.001f)
        assertEquals(1.0f, state.toggleWeight, 0.001f)
        assertEquals(0f, state.compactChipsAlpha, 0.001f)

        // Row 2: Expanded period chips full size and visible
        assertEquals(38f, state.row2ExpandedChipsHeightDp, 0.001f)
        assertEquals(1.0f, state.row2ExpandedChipsAlpha, 0.001f)

        // Row 3: Low/Current/High price row full size and visible
        assertEquals(48f, state.row3LowHighHeightDp, 0.001f)
        assertEquals(1.0f, state.row3LowHighAlpha, 0.001f)
    }

    @Test
    fun testMidwayScrollState() {
        val state = calculateTrendsHeaderState(0.5f)

        // Top bar interpolates smoothly
        assertEquals(52f, state.topBarHeightDp, 0.001f)
        assertEquals(18f, state.titleFontSizeSp, 0.001f)

        // Row 3 (Low/Current/High) fully collapsed by 0.5 fraction (alpha 1 - 0.5 * 2 = 0)
        assertEquals(0f, state.row3LowHighAlpha, 0.001f)
        assertEquals(0f, state.row3LowHighHeightDp, 0.001f)

        // Toggle width narrowing, compact chips fading in
        assertEquals(0.72f, state.toggleWeight, 0.01f)
        assertTrue(state.compactChipsAlpha > 0.3f)

        // Row 2 expanded chips fading out
        assertTrue(state.row2ExpandedChipsAlpha < 0.3f)
    }

    @Test
    fun testFullyCollapsedState() {
        val state = calculateTrendsHeaderState(1.0f)

        // Top bar compact
        assertEquals(48f, state.topBarHeightDp, 0.001f)
        assertEquals(16f, state.titleFontSizeSp, 0.001f)

        // Row 1: Single combined row pinned under title bar
        assertEquals(32f, state.row1HeightDp, 0.001f)
        assertEquals(0.44f, state.toggleWeight, 0.001f)
        assertEquals(0.56f, state.compactChipsWeight, 0.001f)
        assertEquals(1.0f, state.compactChipsAlpha, 0.001f)

        // Row 2 & Row 3 completely collapsed (0dp height, 0 alpha)
        assertEquals(0f, state.row2ExpandedChipsHeightDp, 0.001f)
        assertEquals(0f, state.row2ExpandedChipsAlpha, 0.001f)
        assertEquals(0f, state.row3LowHighHeightDp, 0.001f)
        assertEquals(0f, state.row3LowHighAlpha, 0.001f)
    }

    @Test
    fun testFlingSnappingLogic() {
        val maxCollapsePx = 384f // e.g. 128.dp * 3.0 density

        // High upward fling velocity (< -300) snaps to collapsed
        assertEquals(maxCollapsePx, calculateFlingTarget(50f, maxCollapsePx, -500f), 0.001f)

        // High downward fling velocity (> 300) snaps to expanded
        assertEquals(0f, calculateFlingTarget(300f, maxCollapsePx, 500f), 0.001f)

        // Low velocity: below halfway point snaps to expanded (0f)
        assertEquals(0f, calculateFlingTarget(100f, maxCollapsePx, 0f), 0.001f)

        // Low velocity: above halfway point snaps to collapsed (maxCollapsePx)
        assertEquals(maxCollapsePx, calculateFlingTarget(250f, maxCollapsePx, 0f), 0.001f)
    }
}
