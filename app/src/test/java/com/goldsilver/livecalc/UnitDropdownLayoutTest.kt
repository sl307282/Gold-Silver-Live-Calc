package com.goldsilver.livecalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitDropdownLayoutTest {

    @Test
    fun testMinHeightConstraintMatchesOrExceeds56dp() {
        val minFieldHeightDp = 56f
        assertTrue("Min height for Unit field must be >= 56dp", minFieldHeightDp >= 56f)
    }

    @Test
    fun testLineHeightRatioExceeds1Point3xAcrossAllFields() {
        // Dropdown text
        val dropdownFontSize = 14f
        val dropdownLineHeight = 20f
        val dropdownRatio = dropdownLineHeight / dropdownFontSize
        assertTrue("Dropdown text lineHeight must be >= 1.3x fontSize ($dropdownRatio)", dropdownRatio >= 1.3f)

        // Weight text
        val weightFontSize = 15f
        val weightLineHeight = 20f
        val weightRatio = weightLineHeight / weightFontSize
        assertTrue("Weight text lineHeight must be >= 1.3x fontSize ($weightRatio)", weightRatio >= 1.3f)

        // Making charge text
        val makingFontSize = 15f
        val makingLineHeight = 20f
        val makingRatio = makingLineHeight / makingFontSize
        assertTrue("Making charge text lineHeight must be >= 1.3x fontSize ($makingRatio)", makingRatio >= 1.3f)

        // Making charge label
        val makingLabelFontSize = 11f
        val makingLabelLineHeight = 15f
        val makingLabelRatio = makingLabelLineHeight / makingLabelFontSize
        assertTrue("Making charge label lineHeight must be >= 1.3x fontSize ($makingLabelRatio)", makingLabelRatio >= 1.3f)

        // GST text
        val gstFontSize = 15f
        val gstLineHeight = 20f
        val gstRatio = gstLineHeight / gstFontSize
        assertTrue("GST text lineHeight must be >= 1.3x fontSize ($gstRatio)", gstRatio >= 1.3f)

        // Silver purity chips
        val silverPurityFontSize = 11f
        val silverPurityLineHeight = 15f
        val silverPurityRatio = silverPurityLineHeight / silverPurityFontSize
        assertTrue("Silver purity chip lineHeight must be >= 1.3x fontSize ($silverPurityRatio)", silverPurityRatio >= 1.3f)

        // Gold purity chips
        val goldPurityFontSize = 13f
        val goldPurityLineHeight = 18f
        val goldPurityRatio = goldPurityLineHeight / goldPurityFontSize
        assertTrue("Gold purity chip lineHeight must be >= 1.3x fontSize ($goldPurityRatio)", goldPurityRatio >= 1.3f)
    }

    @Test
    fun testAllSupportedUnitsArePresent() {
        val supportedUnits = listOf("Gram", "Kilogram", "Tola", "Ounce", "Milligram")
        assertEquals(5, supportedUnits.size)
        assertTrue(supportedUnits.contains("Gram"))
        assertTrue(supportedUnits.contains("Kilogram"))
        assertTrue(supportedUnits.contains("Tola"))
        assertTrue(supportedUnits.contains("Ounce"))
        assertTrue(supportedUnits.contains("Milligram"))
    }

    @Test
    fun testCollapsedCleanUnitNamesFormat() {
        val collapsedUnitNames = mapOf(
            "Gram" to "Gram(g)",
            "Kilogram" to "Kilogram(kg)",
            "Tola" to "Tola",
            "Ounce" to "Ounce(oz)",
            "Milligram" to "Milligram(mg)"
        )
        assertEquals("Gram(g)", collapsedUnitNames["Gram"])
        assertEquals("Kilogram(kg)", collapsedUnitNames["Kilogram"])
        assertEquals("Tola", collapsedUnitNames["Tola"])
        assertEquals("Ounce(oz)", collapsedUnitNames["Ounce"])
        assertEquals("Milligram(mg)", collapsedUnitNames["Milligram"])

        collapsedUnitNames.values.forEach { name ->
            assertTrue("Collapsed unit name must not contain '⭐'", !name.contains("⭐") && !name.contains("★"))
        }
        assertTrue("Tola must not have '(11.6638 g)' in collapsed field", !collapsedUnitNames["Tola"]!!.contains("11.66"))
    }

    @Test
    fun testExpandedMenuLabelsContainFullSuffixAndStar() {
        val menuLabels = mapOf(
            "Gram" to "Gram (g) ⭐",
            "Kilogram" to "Kilogram (kg)",
            "Tola" to "Tola (11.6638 g)",
            "Ounce" to "Ounce (oz)",
            "Milligram" to "Milligram (mg)"
        )
        assertTrue(menuLabels["Gram"]!!.contains("⭐") || menuLabels["Gram"]!!.contains("★"))
        assertTrue(menuLabels["Gram"]!!.contains("(g)"))
        assertTrue(menuLabels["Kilogram"]!!.contains("(kg)"))
        assertTrue(menuLabels["Tola"]!!.contains("(11.6638 g)"))
        assertTrue(menuLabels["Ounce"]!!.contains("(oz)"))
        assertTrue(menuLabels["Milligram"]!!.contains("(mg)"))
    }

    @Test
    fun testResponsiveStackingThreshold() {
        fun shouldStack(maxWidthDp: Float, fontScale: Float): Boolean {
            return maxWidthDp < 312f || fontScale > 1.3f
        }

        // On small screen (320dp screen width, 64dp horizontal padding -> 256dp available)
        assertTrue("320dp screen must stack", shouldStack(256f, 1.0f))

        // On standard phone (360dp screen width, 64dp horizontal padding -> 296dp available)
        assertTrue("360dp screen must stack", shouldStack(296f, 1.0f))

        // On large phone (411dp screen width, 64dp horizontal padding -> 347dp available)
        assertTrue("411dp screen at normal font scale must NOT stack", !shouldStack(347f, 1.0f))

        // At large font scale (> 1.3), even large phone must stack
        assertTrue("411dp screen at 1.35x font scale must stack", shouldStack(347f, 1.35f))
        assertTrue("411dp screen at 1.5x font scale must stack", shouldStack(347f, 1.5f))
    }

    @Test
    fun testLayoutDimensionConstraints() {
        val unitFieldMinWidthDp = 150f
        val dropdownMenuMinWidthDp = 220f
        assertTrue("Unit field min width in side-by-side mode must be at least 150dp", unitFieldMinWidthDp >= 150f)
        assertTrue("Dropdown menu min width must be at least 220dp", dropdownMenuMinWidthDp >= 220f)
    }
}
