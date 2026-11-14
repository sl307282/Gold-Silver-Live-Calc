package com.goldsilver.livecalc

import androidx.compose.ui.unit.dp
import com.goldsilver.livecalc.ui.components.HALLMARK_HEADER_COLLAPSED_HEIGHT
import com.goldsilver.livecalc.ui.components.HALLMARK_HEADER_MAX_COLLAPSE_DP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HallmarkCollapsingHeaderTest {

    data class HallmarkHeaderState(
        val topBarHeightDp: Float,
        val topBarTitleFontSizeSp: Float,
        val cardHeightDp: Float,
        val cardPaddingVerticalDp: Float,
        val iconBoxSizeDp: Float,
        val iconSizeDp: Float,
        val iconCornerRadiusDp: Float,
        val titleFontSizeSp: Float,
        val subtitleAlpha: Float,
        val subtitleHeightDp: Float,
        val disclaimerAlpha: Float,
        val disclaimerHeightDp: Float
    )

    private fun calculateHallmarkHeaderState(collapseFraction: Float): HallmarkHeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)

        // Upper Top App Bar: 64dp -> 48dp, 22sp -> 16sp
        val topBarHeightDp = 64f + (48f - 64f) * clamped
        val topBarTitleFontSizeSp = 22f + (16f - 22f) * clamped

        val cardHeightDp = 156f + (56f - 156f) * clamped
        val cardPaddingVerticalDp = 16f + (10f - 16f) * clamped

        val iconBoxSizeDp = 44f + (28f - 44f) * clamped
        val iconSizeDp = 26f + (18f - 26f) * clamped
        val iconCornerRadiusDp = 10f + (7f - 10f) * clamped

        val titleFontSizeSp = 16f + (15f - 16f) * clamped

        // Subtitle collapses & fades out over 0f..0.5f
        val subtitleFraction = (clamped / 0.5f).coerceIn(0f, 1f)
        val subtitleAlpha = 1f - subtitleFraction
        val subtitleHeightDp = 18f + (0f - 18f) * subtitleFraction

        // Divider & Disclaimer info box collapse & fade out over 0f..0.7f
        val disclaimerFraction = (clamped / 0.7f).coerceIn(0f, 1f)
        val disclaimerAlpha = 1f - disclaimerFraction
        val disclaimerHeightDp = 68f + (0f - 68f) * disclaimerFraction

        return HallmarkHeaderState(
            topBarHeightDp = topBarHeightDp,
            topBarTitleFontSizeSp = topBarTitleFontSizeSp,
            cardHeightDp = cardHeightDp,
            cardPaddingVerticalDp = cardPaddingVerticalDp,
            iconBoxSizeDp = iconBoxSizeDp,
            iconSizeDp = iconSizeDp,
            iconCornerRadiusDp = iconCornerRadiusDp,
            titleFontSizeSp = titleFontSizeSp,
            subtitleAlpha = subtitleAlpha,
            subtitleHeightDp = subtitleHeightDp,
            disclaimerAlpha = disclaimerAlpha,
            disclaimerHeightDp = disclaimerHeightDp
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
        assertEquals(120.dp, HALLMARK_HEADER_MAX_COLLAPSE_DP)
        assertEquals(56.dp, HALLMARK_HEADER_COLLAPSED_HEIGHT)
    }

    @Test
    fun testExpandedStateAtZeroFraction() {
        val state = calculateHallmarkHeaderState(0f)

        // Upper header at full size
        assertEquals(64f, state.topBarHeightDp, 0.001f)
        assertEquals(22f, state.topBarTitleFontSizeSp, 0.001f)

        // Card at full height
        assertEquals(156f, state.cardHeightDp, 0.001f)
        assertEquals(16f, state.cardPaddingVerticalDp, 0.001f)

        // Shield icon box & icon at full size
        assertEquals(44f, state.iconBoxSizeDp, 0.001f)
        assertEquals(26f, state.iconSizeDp, 0.001f)
        assertEquals(10f, state.iconCornerRadiusDp, 0.001f)

        // Title font size
        assertEquals(16f, state.titleFontSizeSp, 0.001f)

        // Subtitle visible
        assertEquals(1.0f, state.subtitleAlpha, 0.001f)
        assertEquals(18f, state.subtitleHeightDp, 0.001f)

        // Disclaimer info box visible
        assertEquals(1.0f, state.disclaimerAlpha, 0.001f)
        assertEquals(68f, state.disclaimerHeightDp, 0.001f)
    }

    @Test
    fun testMidwayScrollState() {
        val state = calculateHallmarkHeaderState(0.5f)

        // Upper header smoothly shrinking
        assertEquals(56f, state.topBarHeightDp, 0.001f)
        assertEquals(19f, state.topBarTitleFontSizeSp, 0.001f)

        // Card height interpolated
        assertEquals(106f, state.cardHeightDp, 0.001f)
        assertEquals(13f, state.cardPaddingVerticalDp, 0.001f)

        // Shield icon smoothly shrinking
        assertEquals(36f, state.iconBoxSizeDp, 0.001f)
        assertEquals(22f, state.iconSizeDp, 0.001f)
        assertEquals(8.5f, state.iconCornerRadiusDp, 0.001f)

        // Subtitle completely collapsed & faded out by 0.5f
        assertEquals(0f, state.subtitleAlpha, 0.001f)
        assertEquals(0f, state.subtitleHeightDp, 0.001f)

        // Disclaimer info box still partially visible & collapsing
        assertTrue(state.disclaimerAlpha > 0.2f && state.disclaimerAlpha < 0.4f)
        assertTrue(state.disclaimerHeightDp > 10f && state.disclaimerHeightDp < 30f)
    }

    @Test
    fun testFullyCollapsedState() {
        val state = calculateHallmarkHeaderState(1.0f)

        // Upper header reaches compact pinned size
        assertEquals(48f, state.topBarHeightDp, 0.001f)
        assertEquals(16f, state.topBarTitleFontSizeSp, 0.001f)

        // Card reaches exact 56dp collapsed single-row height
        assertEquals(56f, state.cardHeightDp, 0.001f)
        assertEquals(10f, state.cardPaddingVerticalDp, 0.001f)

        // Shield icon box reaches 28dp, icon 18dp, corner radius 7dp
        assertEquals(28f, state.iconBoxSizeDp, 0.001f)
        assertEquals(18f, state.iconSizeDp, 0.001f)
        assertEquals(7f, state.iconCornerRadiusDp, 0.001f)

        // Title font size
        assertEquals(15f, state.titleFontSizeSp, 0.001f)

        // Subtitle and Disclaimer both fully collapsed to zero
        assertEquals(0f, state.subtitleAlpha, 0.001f)
        assertEquals(0f, state.subtitleHeightDp, 0.001f)
        assertEquals(0f, state.disclaimerAlpha, 0.001f)
        assertEquals(0f, state.disclaimerHeightDp, 0.001f)
    }

    @Test
    fun testFlingSnappingLogic() {
        val maxCollapsePx = 360f // 120.dp * 3.0 density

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
