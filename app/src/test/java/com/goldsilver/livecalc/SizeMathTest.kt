package com.goldsilver.livecalc

import com.goldsilver.livecalc.sizer.SizeMath
import org.junit.Assert.assertEquals
import org.junit.Test

class SizeMathTest {

    @Test
    fun ringConversions_17Point3MmMatchesIn15AndUs7() {
        val indian = SizeMath.indianRingSize(17.3)
        val us = SizeMath.usRingSize(17.3)
        val iso = SizeMath.isoRingSize(17.3)

        assertEquals(15, indian)
        assertEquals(7.0, us, 1e-6)
        assertEquals("7", SizeMath.formatUsSize(us))
        assertEquals(54, iso)
        assertEquals(54.34955, SizeMath.circumferenceMm(17.3), 0.01)
        assertEquals(17.3, SizeMath.diameterFromCircumferenceMm(SizeMath.circumferenceMm(17.3)), 1e-4)
    }

    @Test
    fun ringIndianSizeChips_roundTripAccuratelyAcrossRange1To30() {
        for (n in SizeMath.INDIAN_RING_MIN..SizeMath.INDIAN_RING_MAX) {
            val d = SizeMath.diameterForIndianRingSize(n).toDouble()
            assertEquals("Size $n round-trip failed for diameter $d", n, SizeMath.indianRingSize(d))
        }
    }

    @Test
    fun bangleMapping_57Point15MmMapsTo2Dash4AndAllSubSizesRoundTrip() {
        assertEquals("2-4", SizeMath.formatBangleSize(SizeMath.nearestBangleSubSize(57.15)))
        assertEquals("2-4", SizeMath.formatBangleSize(SizeMath.nearestBangleSubSize(57.0)))
        assertEquals("2-0", SizeMath.formatBangleSize(SizeMath.nearestBangleSubSize(50.8)))

        for (n in SizeMath.BANGLE_MIN_SUBSIZE..SizeMath.BANGLE_MAX_SUBSIZE) {
            val exactMm = SizeMath.bangleDiameterMmForSubSize(n)
            assertEquals("Bangle 2-$n round-trip failed", n, SizeMath.nearestBangleSubSize(exactMm))
        }
    }

    @Test
    fun pxPerMm_respectsXdpiAndClampedCalibrationScale() {
        val base = SizeMath.pxPerMm(xdpi = 254f, calibrationScale = 1.0f)
        assertEquals(10.0f, base, 1e-4f)

        val scaled = SizeMath.pxPerMm(xdpi = 254f, calibrationScale = 1.15f)
        assertEquals(11.5f, scaled, 1e-4f)

        // Clamped within [0.80, 1.20]
        assertEquals(8.0f, SizeMath.pxPerMm(xdpi = 254f, calibrationScale = 0.50f), 1e-4f)
        assertEquals(12.0f, SizeMath.pxPerMm(xdpi = 254f, calibrationScale = 1.80f), 1e-4f)
    }
}
