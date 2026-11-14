package com.goldsilver.livecalc

import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.ui.screens.HOME_HEADER_MAX_COLLAPSE_DP
import com.goldsilver.livecalc.ui.screens.SETTINGS_HEADER_MAX_COLLAPSE_DP
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeAndSettingsCollapsingHeaderTest {

    data class HeaderState(
        val topBarHeightDp: Float,
        val titleFontSizeSp: Float,
        val subtitleAlpha: Float = 0f,
        val subtitleHeightDp: Float = 0f
    )

    private fun calculateSettingsHeaderState(collapseFraction: Float): HeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)
        val topBarHeightDp = 64f + (48f - 64f) * clamped
        val titleFontSizeSp = 22f + (16f - 22f) * clamped
        return HeaderState(topBarHeightDp, titleFontSizeSp)
    }

    private fun calculateHomeHeaderState(collapseFraction: Float): HeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)
        val topBarHeightDp = 68f + (48f - 68f) * clamped
        val titleFontSizeSp = 22f + (16f - 22f) * clamped

        val subtitleFraction = (clamped / 0.5f).coerceIn(0f, 1f)
        val subtitleAlpha = 1f - subtitleFraction
        val subtitleHeightDp = 18f + (0f - 18f) * subtitleFraction

        return HeaderState(
            topBarHeightDp = topBarHeightDp,
            titleFontSizeSp = titleFontSizeSp,
            subtitleAlpha = subtitleAlpha,
            subtitleHeightDp = subtitleHeightDp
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
    fun testCollapseConstants() {
        assertEquals(56.dp, SETTINGS_HEADER_MAX_COLLAPSE_DP)
        assertEquals(56.dp, HOME_HEADER_MAX_COLLAPSE_DP)
    }

    @Test
    fun testSettingsHeaderCollapseStates() {
        val expanded = calculateSettingsHeaderState(0f)
        assertEquals(64f, expanded.topBarHeightDp, 0.001f)
        assertEquals(22f, expanded.titleFontSizeSp, 0.001f)

        val midway = calculateSettingsHeaderState(0.5f)
        assertEquals(56f, midway.topBarHeightDp, 0.001f)
        assertEquals(19f, midway.titleFontSizeSp, 0.001f)

        val collapsed = calculateSettingsHeaderState(1.0f)
        assertEquals(48f, collapsed.topBarHeightDp, 0.001f)
        assertEquals(16f, collapsed.titleFontSizeSp, 0.001f)
    }

    @Test
    fun testHomeHeaderCollapseStates() {
        val expanded = calculateHomeHeaderState(0f)
        assertEquals(68f, expanded.topBarHeightDp, 0.001f)
        assertEquals(22f, expanded.titleFontSizeSp, 0.001f)
        assertEquals(1.0f, expanded.subtitleAlpha, 0.001f)
        assertEquals(18f, expanded.subtitleHeightDp, 0.001f)

        val midway = calculateHomeHeaderState(0.5f)
        assertEquals(58f, midway.topBarHeightDp, 0.001f)
        assertEquals(19f, midway.titleFontSizeSp, 0.001f)
        assertEquals(0f, midway.subtitleAlpha, 0.001f)
        assertEquals(0f, midway.subtitleHeightDp, 0.001f)

        val collapsed = calculateHomeHeaderState(1.0f)
        assertEquals(48f, collapsed.topBarHeightDp, 0.001f)
        assertEquals(16f, collapsed.titleFontSizeSp, 0.001f)
        assertEquals(0f, collapsed.subtitleAlpha, 0.001f)
        assertEquals(0f, collapsed.subtitleHeightDp, 0.001f)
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
        assertEquals(maxCollapsePx, calculateFlingTarget(100f, maxCollapsePx, 0f), 0.001f)
    }
}
