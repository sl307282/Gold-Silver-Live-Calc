package com.goldsilver.livecalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRateCardLayoutTest {

    /**
     * Simulates the responsive constraint calculations implemented in LiveRateCard
     * with the vertically centered 48dp Edit button on the right side.
     */
    private fun calculateLine2Layout(
        screenWidthDp: Float,
        priceCharLength: Int,
        unitText: String,
        fontScale: Float = 1.0f,
        hasEditButton: Boolean = true
    ): LayoutSimulationResult {
        // Horizontal padding: 16dp outer on each side, 16dp inner card padding on each side
        val totalCardHorizontalPaddingDp = 16f * 2 + 16f * 2 // 64dp total
        val availableRowWidthDp = screenWidthDp - totalCardHorizontalPaddingDp

        val editButtonWidthDp = if (hasEditButton) 48.0f else 0.0f
        val editButtonSpacerDp = if (hasEditButton) 6.0f else 0.0f
        val availableColumnWidthDp = availableRowWidthDp - editButtonWidthDp - editButtonSpacerDp

        // Estimated character width at 12sp TextSecondary (approx 7.0dp per char at 1.0 font scale)
        val unitCharWidthDp = 7.0f * fontScale
        val unitWidthDp = unitText.length * unitCharWidthDp
        val spacingDp = 6.0f

        val spaceForPriceDp = availableColumnWidthDp - unitWidthDp - spacingDp

        // Estimated price width at 26sp bold (approx 15.5dp per char for digits/commas at 1.0 font scale)
        val priceCharWidthDp = 15.5f * fontScale
        val priceWidthDp = priceCharLength * priceCharWidthDp

        val minPriceSpaceDp = 72.0f
        val shouldWrap = spaceForPriceDp < minPriceSpaceDp ||
                (priceWidthDp > 0 && spaceForPriceDp / priceWidthDp < 0.40f)

        val fittedScale = if (!shouldWrap) {
            if (priceWidthDp > spaceForPriceDp && priceWidthDp > 0) {
                spaceForPriceDp / priceWidthDp
            } else {
                1.0f
            }
        } else {
            // Price has full column width if wrapped
            if (priceWidthDp > availableColumnWidthDp && priceWidthDp > 0) {
                availableColumnWidthDp / priceWidthDp
            } else {
                1.0f
            }
        }

        return LayoutSimulationResult(
            availableRowWidthDp = availableRowWidthDp,
            availableColumnWidthDp = availableColumnWidthDp,
            spaceForPriceDp = spaceForPriceDp,
            unitWidthDp = unitWidthDp,
            shouldWrap = shouldWrap,
            fittedScale = fittedScale
        )
    }

    data class LayoutSimulationResult(
        val availableRowWidthDp: Float,
        val availableColumnWidthDp: Float,
        val spaceForPriceDp: Float,
        val unitWidthDp: Float,
        val shouldWrap: Boolean,
        val fittedScale: Float
    )

    @Test
    fun test320dpSmallPhoneStandardPrice() {
        // Price: "12,549.90" (9 chars), Unit: "INR / gram" (10 chars), with 48dp Edit button
        val result = calculateLine2Layout(
            screenWidthDp = 320f,
            priceCharLength = 9,
            unitText = "INR / gram",
            fontScale = 1.0f,
            hasEditButton = true
        )

        assertEquals(256f, result.availableRowWidthDp, 0.1f)
        assertEquals(202f, result.availableColumnWidthDp, 0.1f)
        assertFalse("Should not wrap on standard price at 320dp", result.shouldWrap)
        assertTrue("Available space for price should be >= 120dp", result.spaceForPriceDp >= 120f)
        assertTrue("Fitted scale should be near 1.0 (>= 0.85) for standard price", result.fittedScale >= 0.85f)
    }

    @Test
    fun test320dpSmallPhoneLargePriceWithFontScale1_3() {
        // Large price: "1,00,000.00" (11 chars), Unit: "INR / kg" (8 chars), font scale 1.3x, with 48dp Edit button
        val result = calculateLine2Layout(
            screenWidthDp = 320f,
            priceCharLength = 11,
            unitText = "INR / kg",
            fontScale = 1.3f,
            hasEditButton = true
        )

        assertEquals(256f, result.availableRowWidthDp, 0.1f)
        assertFalse("Should not wrap because fitted scaling fits it within column", result.shouldWrap)
        assertTrue("Price scaling should scale down to fit without clipping", result.fittedScale in 0.55f..0.85f)
    }

    @Test
    fun test360dpMediumPhone() {
        // Screen 360dp, standard Android phone width, with 48dp Edit button
        val result = calculateLine2Layout(
            screenWidthDp = 360f,
            priceCharLength = 11,
            unitText = "INR / gram",
            fontScale = 1.0f,
            hasEditButton = true
        )

        assertEquals(296f, result.availableRowWidthDp, 0.1f)
        assertEquals(242f, result.availableColumnWidthDp, 0.1f)
        assertFalse(result.shouldWrap)
        assertTrue("Fitted scale should be >= 0.95 on 360dp", result.fittedScale >= 0.95f)
    }

    @Test
    fun test411dpLargePhoneWithLargeFont() {
        // Screen 411dp (Pixel), 1.3x font scale, long price "1,25,500.00", with 48dp Edit button
        val result = calculateLine2Layout(
            screenWidthDp = 411f,
            priceCharLength = 11,
            unitText = "INR / gram",
            fontScale = 1.3f,
            hasEditButton = true
        )

        assertEquals(347f, result.availableRowWidthDp, 0.1f)
        assertFalse(result.shouldWrap)
        assertTrue("Fitted scale should fit easily on 411dp", result.fittedScale >= 0.70f)
    }

    @Test
    fun testExtremeLengthTriggersSafeWrapRatherThanClip() {
        // 25-digit abnormal custom input on a 320dp screen with 1.3x font scale and 48dp Edit button
        val result = calculateLine2Layout(
            screenWidthDp = 320f,
            priceCharLength = 25,
            unitText = "INR / gram",
            fontScale = 1.3f,
            hasEditButton = true
        )

        assertTrue("Extreme length should safely wrap unit below price to prevent clipping", result.shouldWrap)
    }
}
