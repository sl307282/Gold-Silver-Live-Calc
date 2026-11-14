package com.goldsilver.livecalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MakingChargeCalculationTest {

    private fun calculate(
        weight: Double,
        unit: String,
        ratePerGram: Double,
        makingCharge: Double,
        isPercentage: Boolean,
        gstPercent: Double
    ): CalculationResult {
        val unitMultiplier = when (unit) {
            "Kilogram" -> 1000.0
            "Tola" -> 11.6638
            "Ounce" -> 31.1035
            "Milligram" -> 0.001
            else -> 1.0
        }
        val weightGrams = weight * unitMultiplier
        val metalValue = weightGrams * ratePerGram
        val safeMakingCharge = makingCharge.coerceAtLeast(0.0)
        val makingChargeAmount = if (isPercentage) {
            metalValue * (safeMakingCharge / 100.0)
        } else {
            safeMakingCharge * weightGrams
        }
        val subTotal = metalValue + makingChargeAmount
        val gstAmount = subTotal * (gstPercent / 100.0)
        val finalAmount = subTotal + gstAmount

        return CalculationResult(
            weightGrams = weightGrams,
            metalValue = metalValue,
            makingChargeAmount = makingChargeAmount,
            subTotal = subTotal,
            gstAmount = gstAmount,
            finalAmount = finalAmount
        )
    }

    data class CalculationResult(
        val weightGrams: Double,
        val metalValue: Double,
        val makingChargeAmount: Double,
        val subTotal: Double,
        val gstAmount: Double,
        val finalAmount: Double
    )

    @Test
    fun testUserPromptRupeeModeExample() {
        // Example from prompt: 10 g at ₹13,106.84/g with making charge ₹500/g and GST 3%
        //   metalValue   = 1,31,068.40
        //   makingCharge = 500 × 10 = 5,000.00
        //   subTotal     = 1,36,068.40
        //   gstAmount    = 4,082.05
        //   finalAmount  = 1,40,150.45
        val result = calculate(
            weight = 10.0,
            unit = "Gram",
            ratePerGram = 13106.84,
            makingCharge = 500.0,
            isPercentage = false,
            gstPercent = 3.0
        )

        assertEquals(10.0, result.weightGrams, 0.001)
        assertEquals(131068.40, result.metalValue, 0.01)
        assertEquals(5000.00, result.makingChargeAmount, 0.01)
        assertEquals(136068.40, result.subTotal, 0.01)
        assertEquals(4082.05, result.gstAmount, 0.01)
        assertEquals(140150.45, result.finalAmount, 0.01)
    }

    @Test
    fun testWeightUnitConversionsBeforePerGramMultiplication() {
        // 0.5 Kilogram = 500 grams. Making charge @ ₹500/g should be ₹250,000.00
        val kgResult = calculate(
            weight = 0.5,
            unit = "Kilogram",
            ratePerGram = 10000.0,
            makingCharge = 500.0,
            isPercentage = false,
            gstPercent = 3.0
        )
        assertEquals(500.0, kgResult.weightGrams, 0.001)
        assertEquals(250000.0, kgResult.makingChargeAmount, 0.01)

        // 1 Tola = 11.6638 grams. Making charge @ ₹500/g should be 500 * 11.6638 = 5831.90
        val tolaResult = calculate(
            weight = 1.0,
            unit = "Tola",
            ratePerGram = 10000.0,
            makingCharge = 500.0,
            isPercentage = false,
            gstPercent = 3.0
        )
        assertEquals(11.6638, tolaResult.weightGrams, 0.0001)
        assertEquals(5831.90, tolaResult.makingChargeAmount, 0.01)

        // 500 Milligram = 0.5 gram. Making charge @ ₹500/g should be 250.00
        val mgResult = calculate(
            weight = 500.0,
            unit = "Milligram",
            ratePerGram = 10000.0,
            makingCharge = 500.0,
            isPercentage = false,
            gstPercent = 3.0
        )
        assertEquals(0.5, mgResult.weightGrams, 0.001)
        assertEquals(250.00, mgResult.makingChargeAmount, 0.01)
    }

    @Test
    fun testPercentageModeUnchanged() {
        val result = calculate(
            weight = 10.0,
            unit = "Gram",
            ratePerGram = 13106.84,
            makingCharge = 10.0, // 10%
            isPercentage = true,
            gstPercent = 3.0
        )
        assertEquals(131068.40, result.metalValue, 0.01)
        // 10% of 131068.40 = 13106.84
        assertEquals(13106.84, result.makingChargeAmount, 0.01)
        assertEquals(144175.24, result.subTotal, 0.01)
    }

    @Test
    fun testEmptyAndZeroMakingCharge() {
        val result = calculate(
            weight = 10.0,
            unit = "Gram",
            ratePerGram = 13106.84,
            makingCharge = 0.0,
            isPercentage = false,
            gstPercent = 3.0
        )
        assertEquals(0.0, result.makingChargeAmount, 0.001)
        assertEquals(result.metalValue, result.subTotal, 0.001)
    }

    @Test
    fun testNegativeValueCoercion() {
        val result = calculate(
            weight = 10.0,
            unit = "Gram",
            ratePerGram = 13106.84,
            makingCharge = -200.0,
            isPercentage = false,
            gstPercent = 3.0
        )
        assertEquals(0.0, result.makingChargeAmount, 0.001)
    }

    @Test
    fun testBreakdownLabelFormat() {
        fun formatBreakdownLabel(
            currencySymbol: String,
            makingChargeRate: Double,
            weightGrams: Double
        ): String {
            val rateFormatted = if (makingChargeRate == makingChargeRate.toLong().toDouble()) {
                "${makingChargeRate.toLong()}"
            } else {
                String.format(Locale.US, "%.2f", makingChargeRate)
            }
            val gramsFormatted = if (weightGrams == weightGrams.toLong().toDouble()) {
                "${weightGrams.toLong()} g"
            } else {
                String.format(Locale.US, "%.3f", weightGrams).trimEnd('0').trimEnd('.') + " g"
            }
            return "Making Charge ($currencySymbol$rateFormatted/g × $gramsFormatted)"
        }

        val label = formatBreakdownLabel("₹", 500.0, 10.0)
        assertEquals("Making Charge (₹500/g × 10 g)", label)

        val tolaLabel = formatBreakdownLabel("₹", 500.0, 11.6638)
        assertEquals("Making Charge (₹500/g × 11.664 g)", tolaLabel)
    }
}
