package com.goldsilver.livecalc.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.goldsilver.livecalc.GoldSilverApplication
import com.goldsilver.livecalc.data.local.entities.AlertEntity
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.data.local.entities.VerificationEntity
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ota.OtaResult
import com.goldsilver.livecalc.ota.OtaState
import com.goldsilver.livecalc.ota.OtaUpdateManager
import com.goldsilver.livecalc.calculator.PriceCalculator
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.util.CalculationResult
import com.goldsilver.livecalc.util.CurrencyConverter
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.PriceConverter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.theme.selectedThemeGlobal
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

enum class Period {
    D7, D30, Y1
}

@Immutable
data class CalculatorUiState(
    val metal: MetalType,
    val selectedPurity: String,
    val currency: String = "INR",
    val currencySymbol: String = "₹",
    val liveRatePerGram: BigDecimal = BigDecimal.ZERO,
    val formattedLiveRateNumber: String = "",
    val displayedRateNumber: String = "",
    val weightInput: String = "",
    val selectedUnit: String = MetalCalculator.DEFAULT_UNIT,
    val isPercentageCharge: Boolean = true,
    val makingChargeInput: String = "",
    val makingPreviewRate: String = "₹0",
    val makingPreviewWeight: String = "0",
    val makingPreviewTotal: String = "₹0",
    val gstInput: String = MetalCalculator.DEFAULT_GST_PERCENT,
    val customRateInput: String = "",
    val isEditingRate: Boolean = false,
    val isCustomRate: Boolean = false,
    val calculationResult: CalculationResult? = null,
    val isLiveMode: Boolean = false,
    val isInputInvalid: Boolean = false,
    val showAutoUpdatedBadge: Boolean = false,
    val isAutoUpdateResult: Boolean = false
)

@Immutable
data class ComputedCalculation(
    val result: CalculationResult,
    val isCustomRate: Boolean,
    val effectiveRate: BigDecimal
)

data class UiState(
    val selectedPeriod: Period = Period.D7,
    val periodLabelRes: Int = R.string.trend_change_7d,
    val resolvedLabel: String = "7 Days Change",
    val takeawaySpan: String = "this week"
)

class GoldSilverViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GoldSilverApplication
    private val repository = app.repository

    val selectedPeriod = MutableStateFlow(Period.D7)

    fun setPeriod(period: Period) {
        selectedPeriod.value = period
    }

    val uiState: StateFlow<UiState> = selectedPeriod.map { period ->
        val resId = when (period) {
            Period.D7 -> R.string.trend_change_7d
            Period.D30 -> R.string.trend_change_30d
            Period.Y1 -> R.string.trend_change_1y
        }
        val label = when (period) {
            Period.D7 -> app.getString(R.string.trend_change_7d)
            Period.D30 -> app.getString(R.string.trend_change_30d)
            Period.Y1 -> app.getString(R.string.trend_change_1y)
        }
        val takeaway = when (period) {
            Period.D7 -> app.getString(R.string.this_week)
            Period.D30 -> app.getString(R.string.this_month)
            Period.Y1 -> app.getString(R.string.this_year)
        }
        UiState(
            selectedPeriod = period,
            periodLabelRes = resId,
            resolvedLabel = label,
            takeawaySpan = takeaway
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UiState(
            selectedPeriod = Period.D7,
            periodLabelRes = R.string.trend_change_7d,
            resolvedLabel = "7 Days Change",
            takeawaySpan = "this week"
        )
    )

    val trendsUiState: StateFlow<UiState> = uiState

    private val sharedPrefs = application.getSharedPreferences("gold_silver_prefs", Context.MODE_PRIVATE)

    // UI States
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // App Update states
    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _latestVersionName = MutableStateFlow("")
    val latestVersionName: StateFlow<String> = _latestVersionName.asStateFlow()

    private val _latestVersionCode = MutableStateFlow(0)

    private val _updateMessage = MutableStateFlow("")
    val updateMessage: StateFlow<String> = _updateMessage.asStateFlow()

    // OTA download URL from Remote Config
    private val _apkDownloadUrl = MutableStateFlow("")
    val apkDownloadUrl: StateFlow<String> = _apkDownloadUrl.asStateFlow()

    // OTA lifecycle state (IDLE → DOWNLOADING → READY / ERROR)
    private val _otaState = MutableStateFlow(OtaState.IDLE)
    val otaState: StateFlow<OtaState> = _otaState.asStateFlow()

    // OTA download progress 0f..1f
    private val _otaProgress = MutableStateFlow(0f)
    val otaProgress: StateFlow<Float> = _otaProgress.asStateFlow()

    // OTA error message (non-null when otaState == ERROR)
    private val _otaError = MutableStateFlow<String?>(null)
    val otaError: StateFlow<String?> = _otaError.asStateFlow()

    private val otaManager = OtaUpdateManager(application)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isInitialLoadComplete = MutableStateFlow(false)
    val isInitialLoadComplete: StateFlow<Boolean> = _isInitialLoadComplete.asStateFlow()

    // Calculator States (default purities held in ViewModel initial state)
    private val _goldCalculatorState = MutableStateFlow(
        CalculatorUiState(
            metal = MetalType.GOLD,
            selectedPurity = MetalCalculator.DEFAULT_GOLD_PURITY
        )
    )
    val goldCalculatorState: StateFlow<CalculatorUiState> = _goldCalculatorState.asStateFlow()

    private val _silverCalculatorState = MutableStateFlow(
        CalculatorUiState(
            metal = MetalType.SILVER,
            selectedPurity = MetalCalculator.DEFAULT_SILVER_PURITY
        )
    )
    val silverCalculatorState: StateFlow<CalculatorUiState> = _silverCalculatorState.asStateFlow()

    private var activeGoldNavEntryId: String? = null
    private var activeSilverNavEntryId: String? = null

    private var goldAutoRecalcJob: Job? = null
    private var silverAutoRecalcJob: Job? = null
    private var goldBadgeHideJob: Job? = null
    private var silverBadgeHideJob: Job? = null

    private val _hasClickedRate = MutableStateFlow(sharedPrefs.getBoolean("has_clicked_rate", false))
    val hasClickedRate: StateFlow<Boolean> = _hasClickedRate.asStateFlow()

    fun markRateClicked() {
        sharedPrefs.edit().putBoolean("has_clicked_rate", true).apply()
        _hasClickedRate.value = true
    }

    // Settings States
    val currency = MutableStateFlow(sharedPrefs.getString("currency", "INR") ?: "INR")
    val selectedCurrency: StateFlow<String> = currency.asStateFlow()

    val isConvertedAtTodayRate: StateFlow<Boolean> = currency.map { curr ->
        val clean = curr.trim().uppercase(Locale.US)
        clean !in listOf("INR", "USD")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val language = MutableStateFlow(
        run {
            val appLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
            val tag = if (!appLocales.isEmpty) {
                appLocales.get(0)?.language ?: "en"
            } else {
                java.util.Locale.getDefault().language ?: "en"
            }
            com.goldsilver.livecalc.util.getLanguageFromTag(tag)
        }
    )
    val isNotificationsEnabled = MutableStateFlow(sharedPrefs.getBoolean("notifications_enabled", true))
    val isPremium = MutableStateFlow(true)
    val isDarkMode = MutableStateFlow(sharedPrefs.getBoolean("dark_mode", true))
    val backgroundTheme = MutableStateFlow(sharedPrefs.getString("background_theme", "Night") ?: "Night")
    val shareHearGoldUnit = MutableStateFlow(
        ShareHearGoldUnit.fromPref(sharedPrefs.getString("share_hear_gold_unit", ShareHearGoldUnit.TEN_GRAMS.prefValue))
    )
    val shareHearSilverUnit = MutableStateFlow(
        ShareHearSilverUnit.fromPref(sharedPrefs.getString("share_hear_silver_unit", ShareHearSilverUnit.ONE_KG.prefValue))
    )
    val firebaseDatabaseUrl = MutableStateFlow(sharedPrefs.getString("firebase_db_url", "https://gold-silver-live-calc-default-rtdb.firebaseio.com/") ?: "https://gold-silver-live-calc-default-rtdb.firebaseio.com/")

    // Rates Data per selected currency
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val latestRate: StateFlow<RateEntity?> = currency.flatMapLatest { curr ->
        repository.getLatestRateForCurrencyWithFallbackFlow(curr)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val historicalRates: StateFlow<List<RateEntity>> = currency.flatMapLatest { curr ->
        repository.getHistoricalRatesForCurrencyWithFallbackFlow(curr)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trendsHistoricalRates: StateFlow<List<RateEntity>> = combine(
        currency,
        repository.getHistoricalRatesForCurrencyFlow("INR"),
        repository.getHistoricalRatesForCurrencyFlow("USD"),
        repository.getHistoricalRatesFlow()
    ) { curr, inrHistory, usdHistory, anyHistory ->
        val cleanCurr = curr.trim().uppercase(Locale.US)
        when (cleanCurr) {
            "INR" -> {
                if (inrHistory.isNotEmpty()) {
                    inrHistory
                } else if (anyHistory.isNotEmpty()) {
                    anyHistory.map { com.goldsilver.livecalc.util.CurrencyConverter.convertRateEntity(it, "INR") }
                } else {
                    emptyList()
                }
            }
            "USD" -> {
                if (usdHistory.isNotEmpty()) {
                    usdHistory
                } else if (anyHistory.isNotEmpty()) {
                    anyHistory.map { com.goldsilver.livecalc.util.CurrencyConverter.convertRateEntity(it, "USD") }
                } else {
                    emptyList()
                }
            }
            else -> {
                val baseUsdSeries = if (usdHistory.isNotEmpty()) {
                    usdHistory
                } else if (inrHistory.isNotEmpty()) {
                    inrHistory.map { com.goldsilver.livecalc.util.CurrencyConverter.convertRateEntity(it, "USD") }
                } else {
                    anyHistory.map { com.goldsilver.livecalc.util.CurrencyConverter.convertRateEntity(it, "USD") }
                }
                baseUsdSeries.map { PriceConverter.convertRateEntityAtTodayFx(it, fromCurrency = "USD", toCurrency = cleanCurr) }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // USD Benchmark Rates for Market Snapshot
    val usdRate: StateFlow<RateEntity?> = repository.getLatestRateForCurrencyFlow("USD")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Previous Trading Day Reference Rate (strictly prior to current displayed rate's date)
    val previousTradingDayRate: StateFlow<RateEntity?> = combine(latestRate, historicalRates) { latest, history ->
        findPreviousTradingDayRate(latest, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Percentage change vs Previous Trading Day Close (Gold)
    val goldChangePercent: StateFlow<Double?> = combine(latestRate, previousTradingDayRate) { latest, prev ->
        if (latest != null && latest.goldPrice24k > 0) {
            val prevPrice = latest.prevTradingDayGoldPrice ?: prev?.goldPrice24k
            if (prevPrice != null && prevPrice > 0) {
                ((latest.goldPrice24k - prevPrice) / prevPrice) * 100.0
            } else null
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Percentage change vs Previous Trading Day Close (Silver)
    val silverChangePercent: StateFlow<Double?> = combine(latestRate, previousTradingDayRate) { latest, prev ->
        if (latest != null && latest.silverPrice > 0) {
            val prevPrice = latest.prevTradingDaySilverPrice ?: prev?.silverPrice
            if (prevPrice != null && prevPrice > 0) {
                ((latest.silverPrice - prevPrice) / prevPrice) * 100.0
            } else null
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val apiError: StateFlow<String?> = repository.apiError
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Alerts Data
    val alerts: StateFlow<List<AlertEntity>> = repository.getAllAlertsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Finds the immediately preceding valid stored rate record strictly before the given current rate's date.
     * If a calendar day has no stored market rate (weekends/holidays), it finds the latest previous available market day.
     * Returns null if no previous day's rate is stored in the database.
     */
    private fun findPreviousTradingDayRate(currentRate: RateEntity?, historyList: List<RateEntity>): RateEntity? {
        if (currentRate == null || historyList.isEmpty()) return null

        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val currentDateStr = currentRate.date ?: dateFormat.format(java.util.Date(currentRate.timestamp))
        val targetCurrency = currentRate.currency

        // Filter for matching currency and strictly prior date
        val priorRates = historyList
            .filter { it.currency.equals(targetCurrency, ignoreCase = true) }
            .filter { 
                val rateDateStr = it.date ?: dateFormat.format(java.util.Date(it.timestamp))
                rateDateStr < currentDateStr
            }
            .filter { it.goldPrice24k > 0 && it.silverPrice > 0 }
            .sortedByDescending { it.timestamp }

        if (priorRates.isEmpty()) return null

        // Pick the closing/latest rate of that immediately preceding market day
        return priorRates.first()
    }

    // Hallmark Verification Data
    val verifications: StateFlow<List<VerificationEntity>> = repository.getAllVerificationsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (!sharedPrefs.getBoolean("currency_default_inr_v1", false)) {
            sharedPrefs.edit()
                .putString("currency", "INR")
                .putBoolean("currency_default_inr_v1", true)
                .apply()
            currency.value = "INR"
        }

        if (!sharedPrefs.getBoolean("theme_default_night_v3", false)) {
            sharedPrefs.edit()
                .putString("background_theme", "Night")
                .putBoolean("dark_mode", true)
                .putBoolean("theme_default_night_v3", true)
                .apply()
        }

        // Sync dark theme global state
        val savedTheme = sharedPrefs.getString("background_theme", "Night") ?: "Night"
        selectedThemeGlobal = savedTheme
        isSystemDarkThemeGlobal = (savedTheme == "Night")
        isDarkMode.value = (savedTheme == "Night")

        // Sync Firebase DB url to repository
        repository.firebaseDatabaseUrl = firebaseDatabaseUrl.value

        // Pre-populate calculator formatted rate & currency fields immediately
        _goldCalculatorState.update { withPrecomputedDisplayFields(it, currency.value, null) }
        _silverCalculatorState.update { withPrecomputedDisplayFields(it, currency.value, null) }

        viewModelScope.launch {
            combine(latestRate, currency) { rate, curr -> rate to curr }
                .collect { (rate, curr) ->
                    val goldUpdated = withContext(Dispatchers.Default) {
                        withPrecomputedDisplayFields(_goldCalculatorState.value, curr, rate)
                    }
                    val silverUpdated = withContext(Dispatchers.Default) {
                        withPrecomputedDisplayFields(_silverCalculatorState.value, curr, rate)
                    }
                    _goldCalculatorState.value = goldUpdated
                    _silverCalculatorState.value = silverUpdated
                }
        }

        viewModelScope.launch {
            // One-time migration: wipe any legacy fake/randomly seeded data so history is 100% real
            if (!sharedPrefs.getBoolean("pure_real_data_v1", false)) {
                repository.clearAllRates()
                sharedPrefs.edit()
                    .putBoolean("pure_real_data_v1", true)
                    .apply()
            }
            // Fetch live rate & real Firebase history
            refreshRates(force = false)
            // Check for app updates
            kotlinx.coroutines.delay(500L)
            checkForAppUpdate(silent = true)
        }
    }

    private var refreshJob: kotlinx.coroutines.Job? = null

    // Refresh rates
    fun refreshRates(force: Boolean = true) {
        val hasInternet = isInternetAvailable()
        val dbUrl = firebaseDatabaseUrl.value.trim()

        if (dbUrl.isNotBlank() && !hasInternet) {
            if (force) {
                android.widget.Toast.makeText(
                    app,
                    app.getString(R.string.no_internet_try_again),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
            _isInitialLoadComplete.value = true
            return
        }

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (force) _isRefreshing.value = true else _isLoading.value = true
            val result = repository.fetchRates(currency.value)
            if (force) {
                _isRefreshing.value = false
                if (result.isFailure) {
                    val errorMsg = result.exceptionOrNull()?.localizedMessage ?: app.getString(R.string.failed_refresh_rates)
                    android.widget.Toast.makeText(
                        app,
                        errorMsg,
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                _isLoading.value = false
            }
            _isInitialLoadComplete.value = true
        }
    }

    // Settings modifiers
    fun setCurrency(newCurrency: String) {
        currency.value = newCurrency
        sharedPrefs.edit().putString("currency", newCurrency).apply()
        // Re-fetch rates in new currency
        refreshRates(force = false)
    }

    fun setLanguage(newLanguage: String) {
        val tag = com.goldsilver.livecalc.util.getLanguageTag(newLanguage)
        val currentLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        val currentTag = if (!currentLocales.isEmpty) currentLocales.get(0)?.language else null

        // Prevent redundant calls if locale is already active
        if (currentTag == tag) return

        language.value = newLanguage
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
            androidx.core.os.LocaleListCompat.forLanguageTags(tag)
        )
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        isNotificationsEnabled.value = enabled
        sharedPrefs.edit().putBoolean("notifications_enabled", enabled).apply()
        if (enabled) {
            com.goldsilver.livecalc.background.BootReceiver.scheduleBackgroundWork(app)
        } else {
            com.goldsilver.livecalc.background.BootReceiver.cancelBackgroundWork(app)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        isDarkMode.value = enabled
        isSystemDarkThemeGlobal = enabled
        sharedPrefs.edit().putBoolean("dark_mode", enabled).apply()
        val newTheme = if (enabled) "Night" else "Ivory"
        backgroundTheme.value = newTheme
        selectedThemeGlobal = newTheme
        sharedPrefs.edit().putString("background_theme", newTheme).apply()
    }

    fun setBackgroundTheme(newTheme: String, activity: android.app.Activity? = null) {
        backgroundTheme.value = newTheme
        selectedThemeGlobal = newTheme
        isSystemDarkThemeGlobal = (newTheme == "Night")
        isDarkMode.value = (newTheme == "Night")
        sharedPrefs.edit().putString("background_theme", newTheme).apply()
        sharedPrefs.edit().putBoolean("dark_mode", newTheme == "Night").apply()

        if (activity != null) {
            com.goldsilver.livecalc.util.ThemeTransition.applyThemeToWindow(activity, newTheme)
        }
    }

    fun setShareHearGoldUnit(unit: ShareHearGoldUnit) {
        shareHearGoldUnit.value = unit
        sharedPrefs.edit().putString("share_hear_gold_unit", unit.prefValue).apply()
    }

    fun setShareHearSilverUnit(unit: ShareHearSilverUnit) {
        shareHearSilverUnit.value = unit
        sharedPrefs.edit().putString("share_hear_silver_unit", unit.prefValue).apply()
    }

    fun setPremium(premium: Boolean) {
        isPremium.value = true
        sharedPrefs.edit().putBoolean("premium_unlocked", true).apply()
    }

    fun setFirebaseDatabaseUrl(url: String) {
        firebaseDatabaseUrl.value = url
        repository.firebaseDatabaseUrl = url
        sharedPrefs.edit().putString("firebase_db_url", url).apply()
        // Refresh rates with new database endpoint
        refreshRates(force = false)
    }

    // Alerts operations
    fun addAlert(metal: String, targetPrice: Double, condition: String) {
        viewModelScope.launch {
            val alert = AlertEntity(
                metal = metal,
                targetPrice = targetPrice,
                condition = condition
            )
            repository.insertAlert(alert)
        }
    }

    fun removeAlert(alert: AlertEntity) {
        viewModelScope.launch {
            repository.deleteAlert(alert)
        }
    }

    fun removeAlertById(id: Int) {
        viewModelScope.launch {
            repository.deleteAlertById(id)
        }
    }

    // ── Gold & Silver Calculator State Management ─────────────────────────────

    private fun defaultPurityFor(metal: MetalType): String = when (metal) {
        MetalType.GOLD -> MetalCalculator.DEFAULT_GOLD_PURITY
        MetalType.SILVER -> MetalCalculator.DEFAULT_SILVER_PURITY
    }

    private fun calculatorFlowFor(metal: MetalType): MutableStateFlow<CalculatorUiState> = when (metal) {
        MetalType.GOLD -> _goldCalculatorState
        MetalType.SILVER -> _silverCalculatorState
    }

    fun getCalculatorStateFlow(metal: MetalType): StateFlow<CalculatorUiState> =
        calculatorFlowFor(metal).asStateFlow()

    private fun cancelCalculatorJobs(metal: MetalType) {
        when (metal) {
            MetalType.GOLD -> {
                goldAutoRecalcJob?.cancel()
                goldAutoRecalcJob = null
                goldBadgeHideJob?.cancel()
                goldBadgeHideJob = null
            }
            MetalType.SILVER -> {
                silverAutoRecalcJob?.cancel()
                silverAutoRecalcJob = null
                silverBadgeHideJob?.cancel()
                silverBadgeHideJob = null
            }
        }
    }

    private fun resolveLiveRatePerGram(
        metal: MetalType,
        purity: String,
        curr: String = currency.value,
        rateEntity: RateEntity? = latestRate.value
    ): BigDecimal {
        val basePrice = when (metal) {
            MetalType.GOLD -> rateEntity?.goldPrice24k ?: CurrencyConverter.getGoldRate(curr)
            MetalType.SILVER -> rateEntity?.silverPrice ?: CurrencyConverter.getSilverRate(curr)
        }
        return MetalCalculator.computePurityRate(metal, purity, basePrice)
    }

    private fun withPrecomputedDisplayFields(
        state: CalculatorUiState,
        curr: String = currency.value,
        rateEntity: RateEntity? = latestRate.value
    ): CalculatorUiState {
        val symbol = CurrencyFormatter.getCurrencySymbol(curr).trim()
        val liveRate = resolveLiveRatePerGram(state.metal, state.selectedPurity, curr, rateEntity)
        val formattedLive = MetalCalculator.formatMoneyNumber(liveRate, curr)
        val displayedRate = if (state.isCustomRate && state.customRateInput.isNotBlank()) {
            state.customRateInput
        } else {
            formattedLive
        }

        val previewRateStr: String
        val previewWeightStr: String
        val previewTotalStr: String
        if (!state.isPercentageCharge) {
            val makingRate = MetalCalculator.parseDecimalInput(state.makingChargeInput) ?: BigDecimal.ZERO
            val weightValue = MetalCalculator.parseDecimalInput(state.weightInput) ?: BigDecimal.ZERO
            val previewTotal = PriceCalculator.calculatePerUnitMaking(makingRate, weightValue)
            previewRateStr = MetalCalculator.formatMoneyTrimZeros(makingRate, curr)
            previewWeightStr = PriceCalculator.formatCleanNumber(weightValue)
            previewTotalStr = MetalCalculator.formatMoneyTrimZeros(previewTotal, curr)
        } else {
            previewRateStr = "${symbol}0"
            previewWeightStr = "0"
            previewTotalStr = "${symbol}0"
        }

        return state.copy(
            currency = curr,
            currencySymbol = symbol,
            liveRatePerGram = liveRate,
            formattedLiveRateNumber = formattedLive,
            displayedRateNumber = displayedRate,
            makingPreviewRate = previewRateStr,
            makingPreviewWeight = previewWeightStr,
            makingPreviewTotal = previewTotalStr
        )
    }

    private fun showAutoUpdatedBadgeBriefly(metal: MetalType) {
        val newJob = viewModelScope.launch {
            calculatorFlowFor(metal).update { current ->
                if (current.isLiveMode) current.copy(showAutoUpdatedBadge = true) else current
            }
            delay(2000L)
            calculatorFlowFor(metal).update { current ->
                current.copy(showAutoUpdatedBadge = false)
            }
        }
        when (metal) {
            MetalType.GOLD -> {
                goldBadgeHideJob?.cancel()
                goldBadgeHideJob = newJob
            }
            MetalType.SILVER -> {
                silverBadgeHideJob?.cancel()
                silverBadgeHideJob = newJob
            }
        }
    }

    private fun scheduleAutoRecalculationIfLive(metal: MetalType) {
        if (!calculatorFlowFor(metal).value.isLiveMode) return

        val job = viewModelScope.launch {
            delay(400L)
            val state = calculatorFlowFor(metal).value
            if (!state.isLiveMode) return@launch

            val curr = currency.value
            val rateEntity = latestRate.value
            val computed = withContext(Dispatchers.Default) {
                val liveRate = resolveLiveRatePerGram(metal, state.selectedPurity, curr, rateEntity)
                computeResultFromState(
                    state = state,
                    liveRatePerGram = liveRate,
                    currencyCode = curr,
                    requireValidCustomWhileEditing = true
                )
            }

            if (computed == null) {
                calculatorFlowFor(metal).update { current ->
                    current.copy(
                        isInputInvalid = true,
                        showAutoUpdatedBadge = false
                    )
                }
            } else {
                val newResult = computed.result
                val changed = newResult.copy(timestampMillis = 0L) !=
                    state.calculationResult?.copy(timestampMillis = 0L)
                calculatorFlowFor(metal).update { current ->
                    current.copy(
                        calculationResult = newResult,
                        isInputInvalid = false,
                        isAutoUpdateResult = changed
                    )
                }
                if (changed) {
                    showAutoUpdatedBadgeBriefly(metal)
                }
            }
        }

        when (metal) {
            MetalType.GOLD -> {
                goldAutoRecalcJob?.cancel()
                goldAutoRecalcJob = job
            }
            MetalType.SILVER -> {
                silverAutoRecalcJob?.cancel()
                silverAutoRecalcJob = job
            }
        }
    }

    /**
     * Initializes fresh calculator state once per navigation destination entry so each visit
     * starts on the default purity (22K Gold / 999 Silver) while surviving recomposition & rotation.
     */
    fun ensureCalculatorEntry(metal: MetalType, entryId: String, initialPurity: String) {
        val activeId = if (metal == MetalType.GOLD) activeGoldNavEntryId else activeSilverNavEntryId
        if (activeId == entryId) return

        cancelCalculatorJobs(metal)
        if (metal == MetalType.GOLD) {
            activeGoldNavEntryId = entryId
        } else {
            activeSilverNavEntryId = entryId
        }

        val resolvedPurity = initialPurity.ifBlank { defaultPurityFor(metal) }
        calculatorFlowFor(metal).value = withPrecomputedDisplayFields(
            CalculatorUiState(
                metal = metal,
                selectedPurity = resolvedPurity
            )
        )
    }

    fun updateCalculatorPurity(metal: MetalType, purity: String) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.selectedPurity == purity && !state.isCustomRate && !state.isEditingRate) {
                state
            } else {
                didChange = true
                withPrecomputedDisplayFields(
                    state.copy(
                        selectedPurity = purity,
                        isEditingRate = false,
                        isCustomRate = false,
                        customRateInput = "",
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun updateCalculatorWeight(metal: MetalType, weightInput: String) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.weightInput == weightInput) {
                state
            } else {
                didChange = true
                withPrecomputedDisplayFields(
                    state.copy(
                        weightInput = weightInput,
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun updateCalculatorUnit(metal: MetalType, unitKey: String) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.selectedUnit == unitKey) {
                state
            } else {
                didChange = true
                withPrecomputedDisplayFields(
                    state.copy(
                        selectedUnit = unitKey,
                        makingChargeInput = if (!state.isPercentageCharge) "" else state.makingChargeInput,
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun updateCalculatorMakingCharge(metal: MetalType, makingChargeInput: String) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.makingChargeInput == makingChargeInput) {
                state
            } else {
                didChange = true
                withPrecomputedDisplayFields(
                    state.copy(
                        makingChargeInput = makingChargeInput,
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun updateCalculatorChargeType(metal: MetalType, isPercentageCharge: Boolean) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.isPercentageCharge == isPercentageCharge) {
                state
            } else {
                didChange = true
                withPrecomputedDisplayFields(
                    state.copy(
                        isPercentageCharge = isPercentageCharge,
                        makingChargeInput = "",
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun updateCalculatorGst(metal: MetalType, gstInput: String) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.gstInput == gstInput) {
                state
            } else {
                didChange = true
                state.copy(
                    gstInput = gstInput,
                    calculationResult = if (state.isLiveMode) state.calculationResult else null
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun startEditingCalculatorRate(metal: MetalType) {
        calculatorFlowFor(metal).update { state ->
            val prefill = if (state.isCustomRate && state.customRateInput.isNotBlank()) {
                state.customRateInput
            } else {
                state.formattedLiveRateNumber
            }
            state.copy(isEditingRate = true, customRateInput = prefill)
        }
    }

    fun updateCalculatorCustomRateInput(
        metal: MetalType,
        formattedInput: String
    ) {
        var didChange = false
        calculatorFlowFor(metal).update { state ->
            if (state.customRateInput == formattedInput) {
                state
            } else {
                didChange = true
                val parsed = MetalCalculator.parseDecimalInput(formattedInput)
                val liveRate = state.liveRatePerGram
                val isCustom = parsed != null &&
                    parsed > BigDecimal.ZERO &&
                    parsed.setScale(2, RoundingMode.HALF_UP).compareTo(liveRate.setScale(2, RoundingMode.HALF_UP)) != 0

                withPrecomputedDisplayFields(
                    state.copy(
                        customRateInput = formattedInput,
                        isCustomRate = isCustom,
                        calculationResult = if (state.isLiveMode) state.calculationResult else null
                    )
                )
            }
        }
        if (didChange) {
            scheduleAutoRecalculationIfLive(metal)
        }
    }

    fun confirmCalculatorRateEdit(metal: MetalType) {
        calculatorFlowFor(metal).update { state ->
            val curr = state.currency
            val liveScaled = state.liveRatePerGram.setScale(2, RoundingMode.HALF_UP)
            val parsed = MetalCalculator.parseDecimalInput(state.customRateInput)
            val next = if (parsed != null && parsed > BigDecimal.ZERO) {
                val parsedScaled = parsed.setScale(2, RoundingMode.HALF_UP)
                if (parsedScaled.compareTo(liveScaled) == 0) {
                    state.copy(
                        isEditingRate = false,
                        isCustomRate = false,
                        customRateInput = ""
                    )
                } else {
                    state.copy(
                        isEditingRate = false,
                        isCustomRate = true,
                        customRateInput = MetalCalculator.formatMoneyNumber(parsedScaled, curr)
                    )
                }
            } else {
                state.copy(
                    isEditingRate = false,
                    isCustomRate = false,
                    customRateInput = "",
                    calculationResult = if (state.isLiveMode) state.calculationResult else null
                )
            }
            withPrecomputedDisplayFields(next)
        }
        scheduleAutoRecalculationIfLive(metal)
    }

    fun resetCalculatorToLiveRate(metal: MetalType) {
        calculatorFlowFor(metal).update { state ->
            withPrecomputedDisplayFields(
                state.copy(
                    isEditingRate = false,
                    isCustomRate = false,
                    customRateInput = "",
                    calculationResult = if (state.isLiveMode) state.calculationResult else null
                )
            )
        }
        scheduleAutoRecalculationIfLive(metal)
    }

    private fun computeResultFromState(
        state: CalculatorUiState,
        liveRatePerGram: BigDecimal,
        currencyCode: String,
        requireValidCustomWhileEditing: Boolean
    ): ComputedCalculation? {
        val weight = MetalCalculator.parseDecimalInput(state.weightInput)
        if (weight == null || weight <= BigDecimal.ZERO) {
            return null
        }

        val liveScaled = liveRatePerGram.setScale(2, RoundingMode.HALF_UP)
        val parsedCustom = if (state.isCustomRate || state.isEditingRate) {
            MetalCalculator.parseDecimalInput(state.customRateInput)
        } else null

        if (requireValidCustomWhileEditing && state.isEditingRate &&
            (parsedCustom == null || parsedCustom <= BigDecimal.ZERO)
        ) {
            return null
        }

        val useCustom = parsedCustom != null &&
            parsedCustom > BigDecimal.ZERO &&
            parsedCustom.setScale(2, RoundingMode.HALF_UP).compareTo(liveScaled) != 0

        val effectiveRate = if (useCustom) {
            parsedCustom!!.setScale(2, RoundingMode.HALF_UP)
        } else {
            liveScaled
        }
        if (effectiveRate <= BigDecimal.ZERO) {
            return null
        }

        val parsedMaking = if (state.makingChargeInput.isBlank()) {
            BigDecimal.ZERO
        } else {
            MetalCalculator.parseDecimalInput(state.makingChargeInput) ?: return null
        }
        if (parsedMaking < BigDecimal.ZERO) return null
        if (state.isPercentageCharge && parsedMaking > BigDecimal("100")) return null

        val parsedGst = if (state.gstInput.isBlank()) {
            BigDecimal.ZERO
        } else {
            MetalCalculator.parseDecimalInput(state.gstInput) ?: return null
        }
        if (parsedGst < BigDecimal.ZERO) return null

        val result = PriceCalculator.calculate(
            metal = state.metal,
            purityCode = state.selectedPurity,
            ratePerGram = effectiveRate,
            isCustomRate = useCustom,
            weight = weight,
            unit = WeightUnit.fromKey(state.selectedUnit),
            makingChargeInput = parsedMaking,
            isMakingPercentage = state.isPercentageCharge,
            gstPercent = parsedGst,
            currency = currencyCode
        )
        return ComputedCalculation(result, useCustom, effectiveRate)
    }

    /**
     * Fast synchronous input check prior to choreographed keyboard hide & off-main calculation.
     */
    fun validateCalculatorInputs(metal: MetalType): Boolean {
        val state = calculatorFlowFor(metal).value
        val weight = MetalCalculator.parseDecimalInput(state.weightInput) ?: return false
        if (weight <= BigDecimal.ZERO) return false
        val curr = currency.value
        val liveRate = resolveLiveRatePerGram(metal, state.selectedPurity, curr)
        return liveRate > BigDecimal.ZERO
    }

    /**
     * Computes [ComputedCalculation] off the main thread without mutating or triggering live debounce.
     */
    suspend fun computeCalculationOffMain(metal: MetalType): ComputedCalculation? {
        val state = calculatorFlowFor(metal).value
        val curr = currency.value
        val rateEntity = latestRate.value
        return withContext(Dispatchers.Default) {
            val liveRate = resolveLiveRatePerGram(metal, state.selectedPurity, curr, rateEntity)
            computeResultFromState(
                state = state,
                liveRatePerGram = liveRate,
                currencyCode = curr,
                requireValidCustomWhileEditing = false
            )
        }
    }

    /**
     * Publishes a completed Calculate result as ONE immutable UI state without triggering auto-update debounce.
     */
    fun publishCalculatedResult(metal: MetalType, computed: ComputedCalculation) {
        cancelCalculatorJobs(metal)
        calculatorFlowFor(metal).update { current ->
            withPrecomputedDisplayFields(
                current.copy(
                    isEditingRate = false,
                    isCustomRate = computed.isCustomRate,
                    customRateInput = if (computed.isCustomRate) {
                        MetalCalculator.formatMoneyNumber(computed.effectiveRate, computed.result.currency)
                    } else {
                        ""
                    },
                    calculationResult = computed.result,
                    isLiveMode = true,
                    isInputInvalid = false,
                    showAutoUpdatedBadge = false,
                    isAutoUpdateResult = false
                )
            )
        }
    }

    /**
     * Flushes any pending debounced calculation synchronously before sharing so stale values are never shared.
     */
    fun resolveShareCalculation(metal: MetalType): CalculationResult? {
        when (metal) {
            MetalType.GOLD -> {
                goldAutoRecalcJob?.cancel()
                goldAutoRecalcJob = null
            }
            MetalType.SILVER -> {
                silverAutoRecalcJob?.cancel()
                silverAutoRecalcJob = null
            }
        }
        val state = calculatorFlowFor(metal).value
        if (!state.isLiveMode) return state.calculationResult

        val curr = currency.value
        val liveRate = resolveLiveRatePerGram(metal, state.selectedPurity, curr)
        val computed = computeResultFromState(
            state = state,
            liveRatePerGram = liveRate,
            currencyCode = curr,
            requireValidCustomWhileEditing = true
        )
        return if (computed == null) {
            calculatorFlowFor(metal).update { current ->
                current.copy(isInputInvalid = true, showAutoUpdatedBadge = false)
            }
            null
        } else {
            calculatorFlowFor(metal).update { current ->
                current.copy(
                    calculationResult = computed.result,
                    isInputInvalid = false,
                    isAutoUpdateResult = false
                )
            }
            computed.result
        }
    }

    fun resetCalculator(metal: MetalType) {
        cancelCalculatorJobs(metal)
        calculatorFlowFor(metal).value = withPrecomputedDisplayFields(
            CalculatorUiState(
                metal = metal,
                selectedPurity = defaultPurityFor(metal)
            )
        )
    }

    // Hallmark operations
    fun verifyHallmark(huid: String) {
        viewModelScope.launch {
            val verification = VerificationEntity(
                huid = huid,
                status = "Verified" // Simulated BIS result status
            )
            repository.insertVerification(verification)
        }
    }

    fun clearHallmarkHistory() {
        viewModelScope.launch {
            repository.clearVerificationHistory()
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    /**
     * Checks for app updates via Firebase Remote Config.
     * @param silent If true, suppresses Toast notifications when app is up to date or network fails.
     * @param context Context for displaying Toast messages during manual checks from Settings.
     */
    fun checkForAppUpdate(silent: Boolean = true, context: Context? = null) {
        viewModelScope.launch {
            try {
                val config = repository.fetchRemoteConfig()
                val latestCode = config["latest_version_code"] as? Int ?: 1
                val latestName = config["latest_version"] as? String ?: "1.0.0"
                val message = config["update_message"] as? String ?: ""
                val apkUrl = config["apk_download_url"] as? String ?: ""

                val currentCode = com.goldsilver.livecalc.BuildConfig.VERSION_CODE
                val currentName = com.goldsilver.livecalc.BuildConfig.VERSION_NAME

                val isNewerCode = latestCode > currentCode
                val isNewerName = isVersionOutdated(currentName, latestName)

                if (isNewerCode || isNewerName) {
                    _latestVersionCode.value = latestCode
                    
                    // Accurately determine the display version name
                    val displayVersion = when {
                        isNewerName -> latestName.trim().removePrefix("v").removePrefix("V")
                        isNewerCode && (latestName.isBlank() || latestName.trim().equals(currentName, ignoreCase = true)) -> ""
                        else -> latestName.trim().removePrefix("v").removePrefix("V")
                    }

                    _latestVersionName.value = displayVersion
                    _updateMessage.value = message
                    _apkDownloadUrl.value = apkUrl
                    _showUpdateDialog.value = true
                } else {
                    _showUpdateDialog.value = false
                    if (!silent && context != null) {
                        android.widget.Toast.makeText(
                            context,
                            context.getString(R.string.latest_version_toast, currentName, currentCode, latestCode),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                if (!silent && context != null) {
                    android.widget.Toast.makeText(
                        context,
                        context.getString(R.string.update_check_error_toast, e.localizedMessage ?: context.getString(R.string.update_check_unknown_error)),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    /** Starts the OTA APK download. Call when user taps "Download & Install". */
    fun startOtaDownload() {
        val url = _apkDownloadUrl.value
        if (url.isBlank()) {
            _otaError.value = "No download URL configured. Please try updating via the Play Store."
            _otaState.value = OtaState.ERROR
            return
        }
        if (_otaState.value == OtaState.DOWNLOADING) return // already in flight

        viewModelScope.launch {
            _otaState.value = OtaState.DOWNLOADING
            _otaProgress.value = 0f
            _otaError.value = null

            val result = otaManager.downloadApk(url) { progress ->
                _otaProgress.value = progress
            }

            when (result) {
                is OtaResult.Success -> _otaState.value = OtaState.READY
                is OtaResult.Error -> {
                    _otaError.value = result.message
                    _otaState.value = OtaState.ERROR
                }
            }
        }
    }

    /** Triggers the system package installer for the downloaded APK. */
    fun installOta(context: android.content.Context) {
        otaManager.installApk(context)
    }

    /** Cancels OTA and cleans up downloaded APK. */
    fun cancelOta() {
        otaManager.cleanup()
        _otaState.value = OtaState.IDLE
        _otaProgress.value = 0f
        _otaError.value = null
        _showUpdateDialog.value = false
    }

    private fun isInternetAvailable(): Boolean {
        return try {
            val connectivityManager = app.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    private fun isVersionOutdated(current: String, latest: String): Boolean {
        try {
            val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
            val latestParts = latest.split(".").mapNotNull { it.toIntOrNull() }
            val maxLength = maxOf(currentParts.size, latestParts.size)
            for (i in 0 until maxLength) {
                val curr = currentParts.getOrElse(i) { 0 }
                val lat = latestParts.getOrElse(i) { 0 }
                if (lat > curr) return true
                if (curr > lat) return false
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }
}
