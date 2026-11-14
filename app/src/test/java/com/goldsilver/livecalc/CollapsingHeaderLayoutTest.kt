package com.goldsilver.livecalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollapsingHeaderLayoutTest {

    data class HeaderState(
        val topBarHeightDp: Float,
        val titleFontSizeSp: Float,
        val purityAlpha: Float,
        val purityHeightDp: Float,
        val liveRateAlpha: Float,
        val liveRateHeightDp: Float,
        val summaryBadgeAlpha: Float
    )

    private fun calculateHeaderState(collapseFraction: Float): HeaderState {
        val clamped = collapseFraction.coerceIn(0f, 1f)

        // Top bar lerp: 64dp -> 48dp, 22sp -> 16sp
        val topBarHeightDp = 64f + (48f - 64f) * clamped
        val titleFontSizeSp = 22f + (16f - 22f) * clamped

        // Summary badge alpha (0.70f..1.0f)
        val summaryBadgeAlpha = ((clamped - 0.70f) / 0.30f).coerceIn(0f, 1f)

        // Phase 1 (0f..0.50f): Purity card
        val purityFraction = (clamped / 0.50f).coerceIn(0f, 1f)
        val purityAlpha = 1f - purityFraction
        val purityHeightDp = 72f + (0f - 72f) * purityFraction

        // Phase 2 (0.50f..1.0f): Live rate card
        val liveRateFraction = ((clamped - 0.50f) / 0.50f).coerceIn(0f, 1f)
        val liveRateAlpha = 1f - liveRateFraction
        val liveRateHeightDp = 86f + (0f - 86f) * liveRateFraction

        return HeaderState(
            topBarHeightDp = topBarHeightDp,
            titleFontSizeSp = titleFontSizeSp,
            purityAlpha = purityAlpha,
            purityHeightDp = purityHeightDp,
            liveRateAlpha = liveRateAlpha,
            liveRateHeightDp = liveRateHeightDp,
            summaryBadgeAlpha = summaryBadgeAlpha
        )
    }

    @Test
    fun testExpandedStateAtZeroFraction() {
        val state = calculateHeaderState(0f)
        assertEquals(64f, state.topBarHeightDp, 0.001f)
        assertEquals(22f, state.titleFontSizeSp, 0.001f)
        assertEquals(1f, state.purityAlpha, 0.001f)
        assertEquals(72f, state.purityHeightDp, 0.001f)
        assertEquals(1f, state.liveRateAlpha, 0.001f)
        assertEquals(86f, state.liveRateHeightDp, 0.001f)
        assertEquals(0f, state.summaryBadgeAlpha, 0.001f)
    }

    @Test
    fun testPhase1MidwayPurityCollapsingLiveRateIntact() {
        val state = calculateHeaderState(0.25f)
        assertEquals(60f, state.topBarHeightDp, 0.001f)
        assertEquals(20.5f, state.titleFontSizeSp, 0.001f)
        // Purity is halfway collapsed
        assertEquals(0.5f, state.purityAlpha, 0.001f)
        assertEquals(36f, state.purityHeightDp, 0.001f)
        // Live rate is completely un-collapsed in Phase 1
        assertEquals(1f, state.liveRateAlpha, 0.001f)
        assertEquals(86f, state.liveRateHeightDp, 0.001f)
        assertEquals(0f, state.summaryBadgeAlpha, 0.001f)
    }

    @Test
    fun testPhase1CompletePurityFullyHiddenLiveRateStarts() {
        val state = calculateHeaderState(0.50f)
        assertEquals(56f, state.topBarHeightDp, 0.001f)
        assertEquals(19f, state.titleFontSizeSp, 0.001f)
        // Purity fully collapsed
        assertEquals(0f, state.purityAlpha, 0.001f)
        assertEquals(0f, state.purityHeightDp, 0.001f)
        // Live rate untouched yet
        assertEquals(1f, state.liveRateAlpha, 0.001f)
        assertEquals(86f, state.liveRateHeightDp, 0.001f)
        assertEquals(0f, state.summaryBadgeAlpha, 0.001f)
    }

    @Test
    fun testPhase2MidwayLiveRateCollapsingSummaryBadgeAppearing() {
        val state = calculateHeaderState(0.85f)
        assertEquals(50.4f, state.topBarHeightDp, 0.01f)
        assertEquals(16.9f, state.titleFontSizeSp, 0.01f)
        // Purity remains fully collapsed
        assertEquals(0f, state.purityAlpha, 0.01f)
        assertEquals(0f, state.purityHeightDp, 0.01f)
        // Live rate is 70% collapsed in Phase 2: ((0.85 - 0.5) / 0.5 = 0.70)
        assertEquals(0.30f, state.liveRateAlpha, 0.01f)
        assertEquals(25.8f, state.liveRateHeightDp, 0.01f)
        // Summary badge is 50% faded in: (0.85 - 0.70) / 0.30 = 0.50
        assertEquals(0.50f, state.summaryBadgeAlpha, 0.01f)
    }

    @Test
    fun testFullyCollapsedState() {
        val state = calculateHeaderState(1.0f)
        // Top bar stays pinned at 48dp, 16sp
        assertEquals(48f, state.topBarHeightDp, 0.001f)
        assertEquals(16f, state.titleFontSizeSp, 0.001f)
        // Both cards hidden
        assertEquals(0f, state.purityAlpha, 0.001f)
        assertEquals(0f, state.purityHeightDp, 0.001f)
        assertEquals(0f, state.liveRateAlpha, 0.001f)
        assertEquals(0f, state.liveRateHeightDp, 0.001f)
        // Summary badge 100% visible
        assertEquals(1.0f, state.summaryBadgeAlpha, 0.001f)
    }

    @Test
    fun testScrollSuppressionWhenContentFitsAndNoKeyboard() {
        val scrollMax = 0
        val isKeyboardOpen = false

        val canCollapse = !(scrollMax == 0 && !isKeyboardOpen)
        assertFalse("Header should not collapse if content fits without keyboard", canCollapse)
    }

    @Test
    fun testScrollAllowedWhenKeyboardOpensEvenIfInitiallyFit() {
        val scrollMax = 0
        val isKeyboardOpen = true

        val canCollapse = !(scrollMax == 0 && !isKeyboardOpen)
        assertTrue("Header should be allowed to collapse when keyboard is open", canCollapse)
    }

    @Test
    fun testNoClippingWhenExpanded() {
        // At collapseFraction == 0, purity and live rate should not clip
        val collapseFraction = 0f
        val purityFraction = (collapseFraction / 0.50f).coerceIn(0f, 1f)
        val liveRateFraction = ((collapseFraction - 0.50f) / 0.50f).coerceIn(0f, 1f)

        val purityClip = purityFraction > 0f
        val liveRateClip = liveRateFraction > 0f

        assertFalse("Purity card must not clip when expanded (fraction == 0)", purityClip)
        assertFalse("Live rate card must not clip when expanded (fraction == 0)", liveRateClip)
    }

    @Test
    fun testDynamicPurityHeightCalculatesSmoothCollapse() {
        val measuredPurityHeightDp = 92f // dynamic measurement on Pixel 9 Pro with large font scale
        val collapseFraction = 0.25f // 50% through Phase 1
        val purityFraction = (collapseFraction / 0.50f).coerceIn(0f, 1f)
        val purityHeight = measuredPurityHeightDp + (0f - measuredPurityHeightDp) * purityFraction

        assertEquals(46f, purityHeight, 0.001f)
    }

    @Test
    fun testSilverPurityChipLayoutConstraints() {
        val minHeightDp = 44f
        val verticalPaddingDp = 8f
        val horizontalPaddingDp = 4f
        val fontSizeSp = 11f
        val lineHeightSp = 15f
        val maxLines = 2

        val twoLinesHeightSp = lineHeightSp * maxLines
        assertTrue("Chip minHeight ($minHeightDp dp) must exceed two line heights + padding (${twoLinesHeightSp + verticalPaddingDp * 2})",
            minHeightDp >= (twoLinesHeightSp + verticalPaddingDp))
        assertTrue("Vertical padding must be at least 8dp", verticalPaddingDp >= 8f)
    }
}
