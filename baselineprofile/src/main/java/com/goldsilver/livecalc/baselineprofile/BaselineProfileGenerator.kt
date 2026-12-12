package com.goldsilver.livecalc.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates Baseline Profile rules covering app launch through Gold Calculator calculation & scroll.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        rule.collect(
            packageName = TARGET_PACKAGE,
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()
            exerciseGoldCalculatorCalculateAndScroll()
        }
    }
}

internal const val TARGET_PACKAGE = "com.goldsilver.livecalc"

internal fun MacrobenchmarkScope.exerciseGoldCalculatorCalculateAndScroll() {
    device.wait(Until.hasObject(By.res("tile_gold_calculator")), 5_000)
    val goldTile = device.findObject(By.res("tile_gold_calculator"))
        ?: device.wait(Until.findObject(By.textContains("Gold Calculator")), 5_000)
    goldTile?.click()
    device.waitForIdle()

    val weightInput = device.wait(Until.findObject(By.res("input_weight")), 5_000)
    if (weightInput != null) {
        weightInput.click()
        weightInput.text = "10"
        device.waitForIdle()
    }

    val calculateButton = device.wait(Until.findObject(By.res("btn_primary_calc_action")), 5_000)
        ?: device.wait(Until.findObject(By.text("Calculate")), 5_000)
    calculateButton?.click()

    device.wait(Until.hasObject(By.res("card_total_payable")), 5_000)
    device.waitForIdle()

    val scrollContainer = device.findObject(By.res("calc_scroll_container"))
    if (scrollContainer != null) {
        scrollContainer.setGestureMargin(device.displayWidth / 5)
        scrollContainer.fling(Direction.DOWN)
        device.waitForIdle()
    }
}
