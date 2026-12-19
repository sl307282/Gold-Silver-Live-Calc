package com.goldsilver.livecalc.data.preferences

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.goldsilver.livecalc.schemes.ComparisonSettings
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

private const val DATA_STORE_NAME = "user_prefs"
private const val LEGACY_SHARED_PREFS_NAME = "gold_silver_prefs"
private const val DEFAULT_FIREBASE_DB_URL = "https://gold-silver-live-calc-default-rtdb.firebaseio.com/"

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = DATA_STORE_NAME,
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_SHARED_PREFS_NAME,
                keysToMigrate = UserPreferencesRepository.MIGRATED_SHARED_PREF_KEYS
            )
        )
    }
)

@Immutable
data class UserPrefs(
    val languageTag: String = UserPreferencesRepository.DEFAULT_LANGUAGE_TAG,
    val currencyCode: String = UserPreferencesRepository.DEFAULT_CURRENCY_CODE,
    val goldUnit: ShareHearGoldUnit = ShareHearGoldUnit.TEN_GRAMS,
    val silverUnit: ShareHearSilverUnit = ShareHearSilverUnit.ONE_KG,
    val alertsEnabled: Boolean = true,
    val backgroundTheme: String = UserPreferencesRepository.DEFAULT_THEME,
    val isDarkMode: Boolean = true,
    val hasClickedRate: Boolean = false,
    val firebaseDatabaseUrl: String = DEFAULT_FIREBASE_DB_URL,
    val pureRealDataMigrated: Boolean = false,
    val pendingAlertConvertFromCurrency: String? = null,
    val pendingAlertConvertToCurrency: String? = null,
    val schemeComparison: ComparisonSettings = ComparisonSettings()
)

/**
 * Single source of truth for persisted user settings backed by Preferences DataStore.
 * Exposes an eager [StateFlow] of [UserPrefs] and tracks [prefsLoaded] so the Android
 * SplashScreen can hold until stored language, theme, and currency are ready.
 */
class UserPreferencesRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val appScope: CoroutineScope,
    private val systemLocaleProvider: () -> String = { resolveInitialSystemOrAppLocaleTag() }
) {
    constructor(
        context: Context,
        appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    ) : this(
        dataStore = context.applicationContext.userPrefsDataStore,
        appScope = appScope
    )

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val userPrefs: StateFlow<UserPrefs> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> mapPreferences(prefs) }
        .distinctUntilChanged()
        .onEach { _prefsLoaded.value = true }
        .stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPrefs()
        )

    init {
        appScope.launch {
            runOneTimeMigrationsAndSync()
        }
    }

    private suspend fun runOneTimeMigrationsAndSync() {
        dataStore.edit { prefs ->
            // 1. One-time default INR migration
            if (prefs[KEY_CURRENCY_DEFAULT_INR_V1] != true) {
                prefs[KEY_CURRENCY_CODE] = DEFAULT_CURRENCY_CODE
                prefs[KEY_CURRENCY_DEFAULT_INR_V1] = true
            } else {
                val cleanCurr = CurrencyFormatter.normalizeDisplayCurrency(prefs[KEY_CURRENCY_CODE])
                if (prefs[KEY_CURRENCY_CODE] != cleanCurr) {
                    prefs[KEY_CURRENCY_CODE] = cleanCurr
                }
            }

            // 2. One-time dark theme migration
            if (prefs[KEY_THEME_DEFAULT_NIGHT_V3] != true) {
                prefs[KEY_BACKGROUND_THEME] = DEFAULT_THEME
                prefs[KEY_DARK_MODE] = true
                prefs[KEY_THEME_DEFAULT_NIGHT_V3] = true
            }

            // 3. Synchronize stored languageTag with AppCompat per-app locale on startup
            val storedTag = prefs[KEY_LANGUAGE_TAG]
            val systemOrAppTag = normalizeLanguageTag(systemLocaleProvider())
            if (storedTag.isNullOrBlank()) {
                prefs[KEY_LANGUAGE_TAG] = systemOrAppTag
            } else {
                val cleanStored = normalizeLanguageTag(storedTag)
                if (cleanStored != storedTag) {
                    prefs[KEY_LANGUAGE_TAG] = cleanStored
                }
            }
        }
        // Guarantee loaded flag flips even if value matched initial state cleanly
        userPrefs.first()
        _prefsLoaded.value = true
    }

    private fun mapPreferences(prefs: Preferences): UserPrefs {
        val rawLang = prefs[KEY_LANGUAGE_TAG] ?: systemLocaleProvider()
        val languageTag = normalizeLanguageTag(rawLang)
        val rawCurr = if (prefs[KEY_CURRENCY_DEFAULT_INR_V1] != true) {
            DEFAULT_CURRENCY_CODE
        } else {
            prefs[KEY_CURRENCY_CODE]
        }
        val currencyCode = CurrencyFormatter.normalizeDisplayCurrency(rawCurr)
        val goldUnit = ShareHearGoldUnit.fromPref(prefs[KEY_GOLD_UNIT])
        val silverUnit = ShareHearSilverUnit.fromPref(prefs[KEY_SILVER_UNIT])
        val alertsEnabled = prefs[KEY_ALERTS_ENABLED] ?: true
        val backgroundTheme = if (prefs[KEY_THEME_DEFAULT_NIGHT_V3] != true) {
            DEFAULT_THEME
        } else {
            prefs[KEY_BACKGROUND_THEME] ?: DEFAULT_THEME
        }
        val isDarkMode = if (prefs[KEY_THEME_DEFAULT_NIGHT_V3] != true) {
            true
        } else {
            prefs[KEY_DARK_MODE] ?: (backgroundTheme == DEFAULT_THEME)
        }
        val hasClickedRate = prefs[KEY_HAS_CLICKED_RATE] ?: false
        val firebaseUrl = prefs[KEY_FIREBASE_DB_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_FIREBASE_DB_URL
        val pureRealMigrated = prefs[KEY_PURE_REAL_DATA_V1] ?: false
        val pendingFrom = prefs[KEY_PENDING_ALERT_CONVERT_FROM]?.takeIf { it.isNotBlank() }
        val pendingTo = prefs[KEY_PENDING_ALERT_CONVERT_TO]?.takeIf { it.isNotBlank() }

        return UserPrefs(
            languageTag = languageTag,
            currencyCode = currencyCode,
            goldUnit = goldUnit,
            silverUnit = silverUnit,
            alertsEnabled = alertsEnabled,
            backgroundTheme = backgroundTheme,
            isDarkMode = isDarkMode,
            hasClickedRate = hasClickedRate,
            firebaseDatabaseUrl = firebaseUrl,
            pureRealDataMigrated = pureRealMigrated,
            pendingAlertConvertFromCurrency = pendingFrom,
            pendingAlertConvertToCurrency = pendingTo,
            schemeComparison = ComparisonSettings(
                bankRatePercent = prefs[KEY_SCHEME_BANK_RATE] ?: ComparisonSettings.DEFAULT_BANK_RATE_PERCENT,
                exchangeGstPercent = prefs[KEY_SCHEME_EXCHANGE_GST]
                    ?: ComparisonSettings.DEFAULT_EXCHANGE_GST_PERCENT
            )
        )
    }

    suspend fun setLanguageTag(tagOrName: String) {
        val clean = normalizeLanguageTag(tagOrName)
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE_TAG] = clean
        }
    }

    suspend fun setCurrencyCode(
        newCurrency: String,
        promptAlertConversionFrom: String? = null
    ) {
        val clean = CurrencyFormatter.normalizeDisplayCurrency(newCurrency)
        dataStore.edit { prefs ->
            prefs[KEY_CURRENCY_CODE] = clean
            prefs[KEY_CURRENCY_DEFAULT_INR_V1] = true
            if (!promptAlertConversionFrom.isNullOrBlank() && promptAlertConversionFrom != clean) {
                prefs[KEY_PENDING_ALERT_CONVERT_FROM] = promptAlertConversionFrom
                prefs[KEY_PENDING_ALERT_CONVERT_TO] = clean
            } else {
                prefs.remove(KEY_PENDING_ALERT_CONVERT_FROM)
                prefs.remove(KEY_PENDING_ALERT_CONVERT_TO)
            }
        }
    }

    suspend fun clearPendingAlertConversionPrompt() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_PENDING_ALERT_CONVERT_FROM)
            prefs.remove(KEY_PENDING_ALERT_CONVERT_TO)
        }
    }

    suspend fun setGoldUnit(unit: ShareHearGoldUnit) {
        dataStore.edit { prefs ->
            prefs[KEY_GOLD_UNIT] = unit.prefValue
        }
    }

    suspend fun setSilverUnit(unit: ShareHearSilverUnit) {
        dataStore.edit { prefs ->
            prefs[KEY_SILVER_UNIT] = unit.prefValue
        }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        val theme = if (enabled) DEFAULT_THEME else "Ivory"
        dataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
            prefs[KEY_BACKGROUND_THEME] = theme
            prefs[KEY_THEME_DEFAULT_NIGHT_V3] = true
        }
    }

    suspend fun setBackgroundTheme(theme: String) {
        val dark = theme == DEFAULT_THEME
        dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_THEME] = theme
            prefs[KEY_DARK_MODE] = dark
            prefs[KEY_THEME_DEFAULT_NIGHT_V3] = true
        }
    }

    suspend fun markRateClicked() {
        dataStore.edit { prefs ->
            prefs[KEY_HAS_CLICKED_RATE] = true
        }
    }

    /** [latest] is read inside the write, so quick successive edits always end on the newest value. */
    suspend fun setSchemeComparison(latest: () -> ComparisonSettings) {
        dataStore.edit { prefs ->
            val settings = latest()
            prefs[KEY_SCHEME_BANK_RATE] = settings.bankRatePercent
            prefs[KEY_SCHEME_EXCHANGE_GST] = settings.exchangeGstPercent
        }
    }

    suspend fun setFirebaseDatabaseUrl(url: String) {
        dataStore.edit { prefs ->
            prefs[KEY_FIREBASE_DB_URL] = url
        }
    }

    suspend fun markPureRealDataMigrated() {
        dataStore.edit { prefs ->
            prefs[KEY_PURE_REAL_DATA_V1] = true
        }
    }

    companion object {
        const val DEFAULT_LANGUAGE_TAG = "en"
        const val DEFAULT_CURRENCY_CODE = "INR"
        const val DEFAULT_THEME = "Night"

        val SUPPORTED_LANGUAGE_TAGS: Set<String> = setOf("en", "hi", "gu", "mr", "bn", "pa", "ar")

        val KEY_LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val KEY_CURRENCY_CODE = stringPreferencesKey("currency")
        val KEY_GOLD_UNIT = stringPreferencesKey("share_hear_gold_unit")
        val KEY_SILVER_UNIT = stringPreferencesKey("share_hear_silver_unit")
        val KEY_ALERTS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
        val KEY_BACKGROUND_THEME = stringPreferencesKey("background_theme")
        val KEY_HAS_CLICKED_RATE = booleanPreferencesKey("has_clicked_rate")
        val KEY_FIREBASE_DB_URL = stringPreferencesKey("firebase_db_url")
        val KEY_CURRENCY_DEFAULT_INR_V1 = booleanPreferencesKey("currency_default_inr_v1")
        val KEY_THEME_DEFAULT_NIGHT_V3 = booleanPreferencesKey("theme_default_night_v3")
        val KEY_PURE_REAL_DATA_V1 = booleanPreferencesKey("pure_real_data_v1")
        val KEY_PENDING_ALERT_CONVERT_FROM = stringPreferencesKey("pending_alert_convert_from")
        val KEY_PENDING_ALERT_CONVERT_TO = stringPreferencesKey("pending_alert_convert_to")
        val KEY_SCHEME_BANK_RATE = doublePreferencesKey("scheme_bank_rate_percent")
        val KEY_SCHEME_EXCHANGE_GST = doublePreferencesKey("scheme_exchange_gst_percent")

        val MIGRATED_SHARED_PREF_KEYS: Set<String> = setOf(
            "currency",
            "share_hear_gold_unit",
            "share_hear_silver_unit",
            "notifications_enabled",
            "dark_mode",
            "background_theme",
            "has_clicked_rate",
            "firebase_db_url",
            "currency_default_inr_v1",
            "theme_default_night_v3",
            "pure_real_data_v1"
        )

        fun normalizeLanguageTag(input: String?): String {
            if (input.isNullOrBlank()) return DEFAULT_LANGUAGE_TAG
            val base = input.trim().substringBefore('-').substringBefore('_').lowercase(Locale.US)
            return when (base) {
                "hindi", "hi" -> "hi"
                "gujarati", "gu" -> "gu"
                "marathi", "mr" -> "mr"
                "bengali", "bn" -> "bn"
                "punjabi", "pa" -> "pa"
                "arabic", "ar" -> "ar"
                else -> DEFAULT_LANGUAGE_TAG
            }
        }

        private fun resolveInitialSystemOrAppLocaleTag(): String {
            val appLocales = AppCompatDelegate.getApplicationLocales()
            val rawTag = if (!appLocales.isEmpty) {
                appLocales.get(0)?.language
            } else {
                Locale.getDefault().language
            }
            return normalizeLanguageTag(rawTag)
        }
    }
}
