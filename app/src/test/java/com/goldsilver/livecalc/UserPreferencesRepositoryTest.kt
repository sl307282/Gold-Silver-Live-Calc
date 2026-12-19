package com.goldsilver.livecalc

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.goldsilver.livecalc.data.preferences.UserPreferencesRepository
import com.goldsilver.livecalc.schemes.ComparisonSettings
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun repository_loadsDefaultsAndPersistsNormalizedUpdates() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
                File(tempFolder.newFolder(), "test_user_prefs.preferences_pb")
            }
            val repo = UserPreferencesRepository(
                dataStore = dataStore,
                appScope = scope,
                systemLocaleProvider = { "gu" }
            )

            assertTrue(repo.prefsLoaded.first { it })
            val initial = repo.userPrefs.value
            assertEquals("gu", initial.languageTag)
            assertEquals("INR", initial.currencyCode)
            assertEquals(ShareHearGoldUnit.TEN_GRAMS, initial.goldUnit)
            assertEquals(ShareHearSilverUnit.ONE_KG, initial.silverUnit)
            assertTrue(initial.alertsEnabled)
            assertEquals("Night", initial.backgroundTheme)
            assertTrue(initial.isDarkMode)

            repo.setLanguageTag("Marathi")
            repo.setCurrencyCode("AED", promptAlertConversionFrom = "INR")
            repo.setGoldUnit(ShareHearGoldUnit.ONE_TOLA)
            repo.setSilverUnit(ShareHearSilverUnit.HUNDRED_GRAMS)
            repo.setAlertsEnabled(false)
            repo.setBackgroundTheme("Ivory")
            repo.markRateClicked()

            val updated = repo.userPrefs.first {
                it.languageTag == "mr" &&
                    it.currencyCode == "AED" &&
                    it.goldUnit == ShareHearGoldUnit.ONE_TOLA &&
                    it.backgroundTheme == "Ivory" &&
                    it.hasClickedRate
            }
            assertEquals(ShareHearSilverUnit.HUNDRED_GRAMS, updated.silverUnit)
            assertFalse(updated.alertsEnabled)
            assertFalse(updated.isDarkMode)
            assertTrue(updated.hasClickedRate)
            assertEquals("INR", updated.pendingAlertConvertFromCurrency)
            assertEquals("AED", updated.pendingAlertConvertToCurrency)

            // Removed language/currency fall back safely
            repo.setLanguageTag("es")
            repo.setCurrencyCode("EUR")
            val fallback = repo.userPrefs.first { it.languageTag == "en" && it.currencyCode == "INR" }
            assertEquals("en", fallback.languageTag)
            assertEquals("INR", fallback.currencyCode)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun schemeComparison_isSavedAndDefaultsToSixAndAHalfPercent() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(scope = scope) {
                File(tempFolder.newFolder(), "test_scheme_prefs.preferences_pb")
            }
            val repo = UserPreferencesRepository(dataStore, scope, systemLocaleProvider = { "en" })
            assertEquals(6.5, repo.userPrefs.value.schemeComparison.bankRatePercent, 0.0)
            val edited = ComparisonSettings(bankRatePercent = 7.25, exchangeGstPercent = 0.0)
            repo.setSchemeComparison { edited }
            assertEquals(edited, repo.userPrefs.first { it.schemeComparison == edited }.schemeComparison)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun repository_migratedLegacyInvalidCurrencyFallsBackToInr() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val file = File(tempFolder.newFolder(), "legacy_prefs.preferences_pb")
            val preSeedStore = PreferenceDataStoreFactory.create(scope = scope) { file }
            preSeedStore.edit { prefs ->
                prefs[booleanPreferencesKey("currency_default_inr_v1")] = true
                prefs[stringPreferencesKey("currency")] = "EUR"
                prefs[stringPreferencesKey("language_tag")] = "fr"
            }
            val repo = UserPreferencesRepository(
                dataStore = preSeedStore,
                appScope = scope,
                systemLocaleProvider = { "en" }
            )
            assertTrue(repo.prefsLoaded.first { it })
            val prefs = repo.userPrefs.value
            assertEquals("INR", prefs.currencyCode)
            assertEquals("en", prefs.languageTag)
        } finally {
            scope.cancel()
        }
    }
}
