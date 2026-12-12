package com.goldsilver.livecalc

import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.ui.screens.HALLMARK_HEADER_MAX_COLLAPSE_DP
import org.junit.Assert.assertEquals
import org.junit.Test

class HallmarkCollapsingHeaderTest {

    data class HallmarkHeaderState(
        val topBarHeightDp: Float,
        val topBarTitleFontSizeSp: Float
    )

    private fun calculateHallmarkHeaderState(collapseFraction: Float): HallmarkHeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)
        val topBarHeightDp = 64f + (48f - 64f) * clamped
        val topBarTitleFontSizeSp = 22f + (16f - 22f) * clamped
        return HallmarkHeaderState(
            topBarHeightDp = topBarHeightDp,
            topBarTitleFontSizeSp = topBarTitleFontSizeSp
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
    fun testHallmarkCollapseConstants() {
        assertEquals(56.dp, HALLMARK_HEADER_MAX_COLLAPSE_DP)
    }

    @Test
    fun testExpandedStateAtZeroFraction() {
        val state = calculateHallmarkHeaderState(0f)
        assertEquals(64f, state.topBarHeightDp, 0.001f)
        assertEquals(22f, state.topBarTitleFontSizeSp, 0.001f)
    }

    @Test
    fun testMidwayScrollState() {
        val state = calculateHallmarkHeaderState(0.5f)
        assertEquals(56f, state.topBarHeightDp, 0.001f)
        assertEquals(19f, state.topBarTitleFontSizeSp, 0.001f)
    }

    @Test
    fun testFullyCollapsedState() {
        val state = calculateHallmarkHeaderState(1.0f)
        assertEquals(48f, state.topBarHeightDp, 0.001f)
        assertEquals(16f, state.topBarTitleFontSizeSp, 0.001f)
    }

    @Test
    fun testFlingSnappingLogic() {
        val maxCollapsePx = 168f // 56.dp * 3.0 density

        // High upward fling velocity (< -300) snaps to collapsed
        assertEquals(maxCollapsePx, calculateFlingTarget(30f, maxCollapsePx, -500f), 0.001f)

        // High downward fling velocity (> 300) snaps to expanded
        assertEquals(0f, calculateFlingTarget(140f, maxCollapsePx, 500f), 0.001f)

        // Low velocity: below halfway point snaps to expanded (0f)
        assertEquals(0f, calculateFlingTarget(50f, maxCollapsePx, 0f), 0.001f)

        // Low velocity: above halfway point snaps to collapsed (maxCollapsePx)
        assertEquals(maxCollapsePx, calculateFlingTarget(120f, maxCollapsePx, 0f), 0.001f)
    }
}
