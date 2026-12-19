package com.goldsilver.livecalc.sizer

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure Kotlin geometry and Indian/US/ISO conversions for the physical-scale Ring & Bangle Size Finder.
 */
object SizeMath {

    const val MM_PER_INCH = 25.4f

    // Calibration scale bounds and ID-1 card standard dimensions (mm)
    const val MIN_CALIBRATION_SCALE = 0.80f
    const val MAX_CALIBRATION_SCALE = 1.20f
    const val DEFAULT_CALIBRATION_SCALE = 1.00f
    const val ID1_CARD_WIDTH_MM = 53.98f
    const val ID1_CARD_HEIGHT_MM = 85.60f
    const val ID1_CORNER_RADIUS_MM = 3.18f

    // Ring range: 12.0..25.0 mm (step 0.1 mm), Indian sizes 1..30
    const val RING_MIN_DIAMETER_MM = 12.0f
    const val RING_MAX_DIAMETER_MM = 25.0f
    const val RING_DEFAULT_DIAMETER_MM = 17.3f
    const val RING_STEP_MM = 0.1f
    const val INDIAN_RING_MIN = 1
    const val INDIAN_RING_MAX = 30

    // Bangle range: 45.0..80.0 mm (step 0.5 mm), Indian sizes 2-0..2-14 (2 + n/16 inches)
    const val BANGLE_MIN_DIAMETER_MM = 45.0f
    const val BANGLE_MAX_DIAMETER_MM = 80.0f
    const val BANGLE_DEFAULT_DIAMETER_MM = 57.15f
    const val BANGLE_STEP_MM = 0.5f
    const val BANGLE_MIN_SUBSIZE = 0
    const val BANGLE_MAX_SUBSIZE = 14

    fun pxPerMm(xdpi: Float, calibrationScale: Float): Float {
        val safeXdpi = if (xdpi.isFinite() && xdpi > 0f) xdpi else 420f
        val safeScale = if (calibrationScale.isFinite()) {
            calibrationScale.coerceIn(MIN_CALIBRATION_SCALE, MAX_CALIBRATION_SCALE)
        } else {
            DEFAULT_CALIBRATION_SCALE
        }
        return (safeXdpi / MM_PER_INCH) * safeScale
    }

    fun circumferenceMm(diameterMm: Double): Double = Math.PI * diameterMm.coerceAtLeast(0.0)

    fun diameterFromCircumferenceMm(circumferenceMm: Double): Double =
        (circumferenceMm.coerceAtLeast(0.0)) / Math.PI

    /**
     * Indian ring size = round(pi * d - 39.8), clamped to standard sizes 1..30.
     * Example: 17.3 mm -> round(54.34955 - 39.8) = 15 -> IN 15.
     */
    fun indianRingSize(diameterMm: Double): Int {
        val raw = (Math.PI * diameterMm - 39.8).roundToInt()
        return raw.coerceIn(INDIAN_RING_MIN, INDIAN_RING_MAX)
    }

    fun diameterForIndianRingSize(sizeNumber: Int): Float {
        val clamped = sizeNumber.coerceIn(INDIAN_RING_MIN, INDIAN_RING_MAX)
        val rawMm = (clamped + 39.8) / Math.PI
        val stepped = (rawMm * 10.0).roundToInt() / 10.0f
        return stepped.coerceIn(RING_MIN_DIAMETER_MM, RING_MAX_DIAMETER_MM)
    }

    /**
     * US ring size = (d - 11.63) / 0.8128 rounded to nearest 0.5.
     * Example: 17.3 mm -> (17.3 - 11.63) / 0.8128 = 6.976 -> 7.0.
     */
    fun usRingSize(diameterMm: Double): Double {
        val raw = (diameterMm - 11.63) / 0.8128
        return ((raw * 2.0).roundToInt() / 2.0).coerceAtLeast(0.5)
    }

    /**
     * ISO / European ring size = round(pi * d).
     */
    fun isoRingSize(diameterMm: Double): Int = (Math.PI * diameterMm).roundToInt().coerceAtLeast(1)

    fun formatUsSize(usSize: Double): String {
        val halved = (usSize * 2.0).roundToInt()
        return if (halved % 2 == 0) {
            (halved / 2).toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", halved / 2.0)
        }
    }

    /**
     * Indian bangle size "2-n" equals (2 + n/16) inches for n in 0..14.
     * Example: 57.15 mm = 2.25 in = 2 + 4/16 in -> "2-4".
     */
    fun bangleDiameterMmForSubSize(subSize: Int): Double {
        val n = subSize.coerceIn(BANGLE_MIN_SUBSIZE, BANGLE_MAX_SUBSIZE)
        return (2.0 + n / 16.0) * MM_PER_INCH
    }

    fun nearestBangleSubSize(diameterMm: Double): Int {
        var bestN = BANGLE_MIN_SUBSIZE
        var bestDiff = Double.MAX_VALUE
        for (n in BANGLE_MIN_SUBSIZE..BANGLE_MAX_SUBSIZE) {
            val targetMm = bangleDiameterMmForSubSize(n)
            val diff = abs(targetMm - diameterMm)
            if (diff < bestDiff) {
                bestDiff = diff
                bestN = n
            }
        }
        return bestN
    }

    fun formatBangleSize(subSize: Int): String =
        "2-${subSize.coerceIn(BANGLE_MIN_SUBSIZE, BANGLE_MAX_SUBSIZE)}"

    fun snapRingDiameter(diameterMm: Float): Float {
        val stepped = (diameterMm * 10.0f).roundToInt() / 10.0f
        return stepped.coerceIn(RING_MIN_DIAMETER_MM, RING_MAX_DIAMETER_MM)
    }

    fun snapBangleDiameter(diameterMm: Float): Float {
        val stepped = (diameterMm * 2.0f).roundToInt() / 2.0f
        return stepped.coerceIn(BANGLE_MIN_DIAMETER_MM, BANGLE_MAX_DIAMETER_MM)
    }
}
