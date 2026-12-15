package com.goldsilver.livecalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageAndCurrencyUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchingLanguageAndCurrencyInSettings_preservesActivityAndUpdatesUiInstantly() {
        val initialActivity = composeRule.activity
        val app = initialActivity.application as GoldSilverApplication

        // Reset to clean English + INR baseline first
        runBlocking {
            app.userPrefsRepository.setLanguageTag("en")
            app.userPrefsRepository.setCurrencyCode("INR")
        }
        composeRule.waitForIdle()

        // Navigate to Settings tab
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()

        // Open App Language picker and select Hindi
        composeRule.onNodeWithText("App Language").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("हिन्दी").performClick()
        composeRule.waitForIdle()

        // Verify same Activity instance (zero recreation / white flash) and Hindi Settings header
        assertSame(initialActivity, composeRule.activity)
        composeRule.onAllNodesWithText("सेटिंग्स").onFirst().assertIsDisplayed()

        // Open Display Currency picker and select AED
        composeRule.onNodeWithText("मुद्रा").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("AED", substring = true).onFirst().performClick()
        composeRule.waitForIdle()
        assertSame(initialActivity, composeRule.activity)

        // Switch to Rates tab and verify Hindi + AED appears immediately
        composeRule.onNodeWithText("भाव").performClick()
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("AED", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Restore English + INR so subsequent runs start clean
        runBlocking {
            app.userPrefsRepository.setLanguageTag("en")
            app.userPrefsRepository.setCurrencyCode("INR")
        }
        composeRule.waitForIdle()
    }
}
