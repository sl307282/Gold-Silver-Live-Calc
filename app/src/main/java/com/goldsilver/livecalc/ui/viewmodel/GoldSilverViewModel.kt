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
import com.goldsilver.livecalc.ota.OtaErrorCode
import com.goldsilver.livecalc.ota.OtaResult
import com.goldsilver.livecalc.ota.OtaState
import com.goldsilver.livecalc.ota.OtaUpdateManager
import com.goldsilver.livecalc.calculator.PriceCalculator
import com.goldsilver.livecalc.calculator.WeightUnit
import com.goldsilver.livecalc.data.repository.DisplayPrices
import com.goldsilver.livecalc.data.repository.PriceRepository
import com.goldsilver.livecalc.data.repository.RawMarketRates
import com.goldsilver.livecalc.util.CalculationResult
import com.goldsilver.livecalc.util.CurrencyConverter
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.CurrencyPresets
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.LocalizedContextProvider
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.PriceConverter
import com.goldsilver.livecalc.util.ShagunPlan
import com.goldsilver.livecalc.util.ShagunPlanSummary
import com.goldsilver.livecalc.util.ShagunVaultEngine
import com.goldsilver.livecalc.util.ShagunVaultStoreState
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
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
    val currencySymbol: String = "",
    val liveRatePerGram: BigDecimal = BigDecimal.ZERO,
    val formattedLiveRateNumber: String = "",
    val displayedRateNumber: String = "",
    val weightInput: String = "",
    val selectedUnit: String = MetalCalculator.DEFAULT_UNIT,
    val isPercentageCharge: Boolean = true,
    val makingChargeInput: String = "",
    val makingPreviewRate: String = "",
    val makingPreviewWeight: String = "0",
    val makingPreviewTotal: String = "",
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
    val takeawaySpanRes: Int = R.string.this_week
)

class GoldSilverViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GoldSilverApplication
    private val prefsRepo = app.userPrefsRepository
    private val repository = app.repository

    val userPrefs: StateFlow<com.goldsilver.livecalc.data.preferences.UserPrefs> = prefsRepo.userPrefs
    val prefsLoaded: StateFlow<Boolean> = prefsRepo.prefsLoaded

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
        val takeawayRes = when (period) {
            Period.D7 -> R.string.this_week
            Period.D30 -> R.string.this_month
            Period.Y1 -> R.string.this_year
        }
        UiState(
            selectedPeriod = period,
            periodLabelRes = resId,
            takeawaySpanRes = takeawayRes
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UiState(
            selectedPeriod = Period.D7,
            periodLabelRes = R.string.trend_change_7d,
            takeawaySpanRes = R.string.this_week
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

    val hasClickedRate: StateFlow<Boolean> = userPrefs
        .map { it.hasClickedRate }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.hasClickedRate)

    fun markRateClicked() {
        viewModelScope.launch {
            prefsRepo.markRateClicked()
        }
    }

    private val shagunJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _shagunVaultState = MutableStateFlow(ShagunVaultEngine.seedDefaultState())
    val shagunVaultState: StateFlow<ShagunVaultStoreState> = _shagunVaultState.asStateFlow()

    @Volatile
    private var shagunUserMutated = false
    private var shagunPersistJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = sharedPrefs.getString("shagun_vault_state_v1", null)
            if (!raw.isNullOrBlank()) {
                val decoded = runCatching {
                    shagunJson.decodeFromString<ShagunVaultStoreState>(raw)
                }.getOrNull()
                if (decoded != null && decoded.plans.isNotEmpty() && !shagunUserMutated) {
                    val activeValid = decoded.plans.any { it.id == decoded.activePlanId }
                    val normalized = if (activeValid) {
                        decoded
                    } else {
                        decoded.copy(activePlanId = decoded.plans.first().id)
                    }
                    _shagunVaultState.value = normalized
                }
            } else {
                val encoded = shagunJson.encodeToString(_shagunVaultState.value)
                sharedPrefs.edit().putString("shagun_vault_state_v1", encoded).apply()
            }
        }
    }

    private fun schedulePersistShagunVault(state: ShagunVaultStoreState, debounceMs: Long) {
        shagunPersistJob?.cancel()
        shagunPersistJob = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)
            val encoded = shagunJson.encodeToString(state)
            sharedPrefs.edit().putString("shagun_vault_state_v1", encoded).apply()
        }
    }

    private fun commitShagunVaultState(
        debounceMs: Long = 0L,
        transform: (ShagunVaultStoreState) -> ShagunVaultStoreState
    ) {
        shagunUserMutated = true
        val updated = transform(_shagunVaultState.value)
        _shagunVaultState.value = updated
        schedulePersistShagunVault(updated, debounceMs)
    }

    fun selectShagunPlan(planId: String) {
        commitShagunVaultState { current ->
            if (current.plans.any { it.id == planId }) {
                current.copy(activePlanId = planId)
            } else {
                current
            }
        }
    }

    fun createShagunPlan(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newPlan = ShagunPlan(
            id = "plan_${UUID.randomUUID()}",
            name = trimmed
        )
        commitShagunVaultState { current ->
            current.copy(
                activePlanId = newPlan.id,
                plans = current.plans + newPlan
            )
        }
    }

    fun renameShagunPlan(planId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        commitShagunVaultState { current ->
            current.copy(
                plans = current.plans.map { plan ->
                    if (plan.id == planId) plan.copy(name = trimmed) else plan
                }
            )
        }
    }

    fun deleteShagunPlan(planId: String) {
        commitShagunVaultState { current ->
            if (current.plans.size <= 1) return@commitShagunVaultState current
            val remaining = current.plans.filterNot { it.id == planId }
            if (remaining.isEmpty()) return@commitShagunVaultState current
            val nextActive = if (current.activePlanId == planId) {
                remaining.first().id
            } else {
                current.activePlanId
            }
            current.copy(activePlanId = nextActive, plans = remaining)
        }
    }

    fun updateActiveShagunPlan(transform: (ShagunPlan) -> ShagunPlan) {
        commitShagunVaultState(debounceMs = 120L) { current ->
            val updatedPlans = current.plans.map { plan ->
                if (plan.id == current.activePlanId) transform(plan) else plan
            }
            current.copy(plans = updatedPlans)
        }
    }

    // Settings States backed by DataStore UserPreferencesRepository (single source of truth)
    val currency: StateFlow<String> = userPrefs
        .map { it.currencyCode }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.currencyCode)
    val selectedCurrency: StateFlow<String> = currency

    val isConvertedAtTodayRate: StateFlow<Boolean> = currency
        .map { curr ->
            val clean = curr.trim().uppercase(Locale.US)
            clean !in listOf("INR", "USD")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val language: StateFlow<String> = userPrefs
        .map { it.languageTag }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            userPrefs.value.languageTag
        )

    val isNotificationsEnabled: StateFlow<Boolean> = userPrefs
        .map { it.alertsEnabled }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.alertsEnabled)

    val isPremium = MutableStateFlow(true)

    val isDarkMode: StateFlow<Boolean> = userPrefs
        .map { it.isDarkMode }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.isDarkMode)

    val backgroundTheme: StateFlow<String> = userPrefs
        .map { it.backgroundTheme }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.backgroundTheme)

    val shareHearGoldUnit: StateFlow<ShareHearGoldUnit> = userPrefs
        .map { it.goldUnit }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.goldUnit)

    val shareHearSilverUnit: StateFlow<ShareHearSilverUnit> = userPrefs
        .map { it.silverUnit }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.silverUnit)

    val firebaseDatabaseUrl: StateFlow<String> = userPrefs
        .map { it.firebaseDatabaseUrl }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, userPrefs.value.firebaseDatabaseUrl)

    // Raw cached market rates across all synced currencies + synchronous derived DisplayPrices
    val rawMarketRates: StateFlow<RawMarketRates> = repository.priceRepository.rawMarketRatesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, RawMarketRates())

    val displayPrices: StateFlow<DisplayPrices> = combine(
        rawMarketRates,
        currency
    ) { raw, curr ->
        PriceRepository.deriveDisplayPrices(raw, curr)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PriceRepository.deriveDisplayPrices(RawMarketRates(), userPrefs.value.currencyCode)
    )

    val latestRate: StateFlow<RateEntity?> = displayPrices
        .map { it.toRateEntity() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val shagunPlanSummary: StateFlow<ShagunPlanSummary> = combine(
        _shagunVaultState,
        displayPrices
    ) { store, prices ->
        val activePlan = store.plans.firstOrNull { it.id == store.activePlanId } ?: store.plans.first()
        val taxConfig = TaxConfig.forCurrency(prices.currencyCode)
        val presets = CurrencyPresets.forCurrency(prices.currencyCode)
        ShagunVaultEngine.evaluatePlan(
            plan = activePlan,
            gold24kPerGram = prices.gold24kPerGram,
            silver999PerGram = prices.silver999PerGram,
            taxPercent = taxConfig.defaultPercent,
            huidPerPieceFee = presets.defaultHuidPerPiece
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ShagunVaultEngine.evaluatePlan(
            plan = _shagunVaultState.value.plans.first(),
            gold24kPerGram = BigDecimal.ZERO,
            silver999PerGram = BigDecimal.ZERO
        )
    )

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
        viewModelScope.launch {
            prefsRepo.userPrefs.collect { prefs ->
                selectedThemeGlobal = prefs.backgroundTheme
                isSystemDarkThemeGlobal = prefs.isDarkMode
                repository.firebaseDatabaseUrl = prefs.firebaseDatabaseUrl
            }
        }

        // Pre-populate calculator formatted rate & currency fields immediately
        _goldCalculatorState.update { withPrecomputedDisplayFields(it, currency.value, null) }
        _silverCalculatorState.update { withPrecomputedDisplayFields(it, currency.value, null) }

        viewModelScope.launch {
            combine(latestRate, currency, language) { rate, curr, lang -> Triple(rate, curr, lang) }
                .collect { (rate, curr, lang) ->
                    val goldUpdated = withContext(Dispatchers.Default) {
                        withPrecomputedDisplayFields(_goldCalculatorState.value, curr, rate, lang)
                    }
                    val silverUpdated = withContext(Dispatchers.Default) {
                        withPrecomputedDisplayFields(_silverCalculatorState.value, curr, rate, lang)
                    }
                    _goldCalculatorState.value = goldUpdated
                    _silverCalculatorState.value = silverUpdated
                }
        }

        viewModelScope.launch {
            prefsRepo.prefsLoaded.first { it }
            val prefs = prefsRepo.userPrefs.value
            repository.firebaseDatabaseUrl = prefs.firebaseDatabaseUrl

            // One-time migration: wipe any legacy fake/randomly seeded data so history is 100% real
            if (!prefs.pureRealDataMigrated) {
                repository.clearAllRates()
                prefsRepo.markPureRealDataMigrated()
            }
            // Sync AppCompat per-app locale with persisted tag if needed
            val appLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
            val currentTag = if (!appLocales.isEmpty) appLocales.get(0)?.language else null
            if (!appLocales.isEmpty && currentTag != null && currentTag != prefs.languageTag) {
                val resolvedFromSystem = com.goldsilver.livecalc.data.preferences.UserPreferencesRepository.normalizeLanguageTag(currentTag)
                if (resolvedFromSystem != currentTag) {
                    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                        androidx.core.os.LocaleListCompat.forLanguageTags(resolvedFromSystem)
                    )
                }
                prefsRepo.setLanguageTag(resolvedFromSystem)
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
                val localizedCtx = LocalizedContextProvider.createLocalizedContext(app, userPrefs.value.languageTag)
                android.widget.Toast.makeText(
                    localizedCtx,
                    localizedCtx.getString(R.string.no_internet_try_again),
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
                    val localizedCtx = LocalizedContextProvider.createLocalizedContext(app, userPrefs.value.languageTag)
                    android.widget.Toast.makeText(
                        localizedCtx,
                        localizedCtx.getString(R.string.failed_refresh_rates),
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
        val normalizedCurrency = CurrencyFormatter.normalizeDisplayCurrency(newCurrency)
        val prevCurrency = currency.value
        if (prevCurrency == normalizedCurrency) return
        viewModelScope.launch {
            val mismatchCount = repository.countAlertsNotInCurrency(normalizedCurrency)
            val promptFrom = if (mismatchCount > 0) prevCurrency else null
            prefsRepo.setCurrencyCode(
                newCurrency = normalizedCurrency,
                promptAlertConversionFrom = promptFrom
            )
            // Update calculator tax % default synchronously for INR GST (3%) vs AED VAT (5%) vs USD Optional Tax (0%)
            val newTaxText = TaxConfig.forCurrency(normalizedCurrency).defaultPercentText
            _goldCalculatorState.update { state ->
                withPrecomputedDisplayFields(
                    state.copy(gstInput = newTaxText, isCustomRate = false, customRateInput = ""),
                    curr = normalizedCurrency,
                    languageTag = userPrefs.value.languageTag
                )
            }
            _silverCalculatorState.update { state ->
                withPrecomputedDisplayFields(
                    state.copy(gstInput = newTaxText, isCustomRate = false, customRateInput = ""),
                    curr = normalizedCurrency,
                    languageTag = userPrefs.value.languageTag
                )
            }
            scheduleAutoRecalculationIfLive(MetalType.GOLD)
            scheduleAutoRecalculationIfLive(MetalType.SILVER)
            // Only fetch from network if we have never cached rates for fallback; otherwise DisplayPrices derives in 0ms
            if (displayPrices.value.isFromFallback) {
                refreshRates(force = false)
            }
        }
    }

    fun confirmConvertAlertsToCurrentCurrency() {
        viewModelScope.launch {
            repository.convertAllAlertsToCurrency(currency.value)
            prefsRepo.clearPendingAlertConversionPrompt()
        }
    }

    fun dismissAlertConversionPrompt() {
        viewModelScope.launch {
            prefsRepo.clearPendingAlertConversionPrompt()
        }
    }

    fun setLanguage(newLanguage: String) {
        val tag = LocalizedContextProvider.normalizeTag(newLanguage)
        viewModelScope.launch {
            prefsRepo.setLanguageTag(tag)
            com.goldsilver.livecalc.background.NotificationHelper.refreshNotificationChannel(app, tag)
        }
        val currentLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        val currentTag = if (!currentLocales.isEmpty) currentLocales.get(0)?.language else null
        if (currentTag != tag) {
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(tag)
            )
        }
    }

    fun syncLanguageFromSystemLocales() {
        val appLocales = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
        if (appLocales.isEmpty) return
        val rawTag = appLocales.get(0)?.language ?: return
        val normalizedTag = com.goldsilver.livecalc.data.preferences.UserPreferencesRepository.normalizeLanguageTag(rawTag)
        if (prefsRepo.userPrefs.value.languageTag != normalizedTag) {
            viewModelScope.launch {
                prefsRepo.setLanguageTag(normalizedTag)
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAlertsEnabled(enabled)
        }
        if (enabled) {
            com.goldsilver.livecalc.background.BootReceiver.scheduleBackgroundWork(app)
        } else {
            com.goldsilver.livecalc.background.BootReceiver.cancelBackgroundWork(app)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        val newTheme = if (enabled) "Night" else "Ivory"
        isSystemDarkThemeGlobal = enabled
        selectedThemeGlobal = newTheme
        viewModelScope.launch {
            prefsRepo.setDarkMode(enabled)
        }
    }

    fun setBackgroundTheme(newTheme: String, activity: android.app.Activity? = null) {
        selectedThemeGlobal = newTheme
        isSystemDarkThemeGlobal = (newTheme == "Night")
        viewModelScope.launch {
            prefsRepo.setBackgroundTheme(newTheme)
        }

        if (activity != null) {
            com.goldsilver.livecalc.util.ThemeTransition.applyThemeToWindow(activity, newTheme)
        }
    }

    fun setShareHearGoldUnit(unit: ShareHearGoldUnit) {
        viewModelScope.launch {
            prefsRepo.setGoldUnit(unit)
        }
    }

    fun setShareHearSilverUnit(unit: ShareHearSilverUnit) {
        viewModelScope.launch {
            prefsRepo.setSilverUnit(unit)
        }
    }

    fun setPremium(premium: Boolean) {
        isPremium.value = true
    }

    fun setFirebaseDatabaseUrl(url: String) {
        repository.firebaseDatabaseUrl = url
        viewModelScope.launch {
            prefsRepo.setFirebaseDatabaseUrl(url)
            // Refresh rates with new database endpoint
            refreshRates(force = false)
        }
    }

    // Alerts operations
    fun addAlert(metal: String, targetPrice: Double, condition: String) {
        val activeCurrency = currency.value
        viewModelScope.launch {
            val alert = AlertEntity(
                metal = metal,
                targetPrice = targetPrice,
                condition = condition,
                currencyCode = activeCurrency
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
        rateEntity: RateEntity? = latestRate.value,
        languageTag: String = userPrefs.value.languageTag
    ): CalculatorUiState {
        val fmt = LocaleFormatters.forTagAndCurrency(languageTag, curr)
        val symbol = fmt.currencySymbol.trim()
        val liveRate = resolveLiveRatePerGram(state.metal, state.selectedPurity, curr, rateEntity)
        val formattedLive = MetalCalculator.formatMoneyNumber(liveRate, curr, fmt)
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
            previewRateStr = MetalCalculator.formatMoneyTrimZeros(makingRate, curr, fmt)
            previewWeightStr = PriceCalculator.formatCleanNumber(weightValue)
            previewTotalStr = MetalCalculator.formatMoneyTrimZeros(previewTotal, curr, fmt)
        } else {
            previewRateStr = fmt.formatCurrency(BigDecimal.ZERO, decimals = 0)
            previewWeightStr = fmt.formatNumber(BigDecimal.ZERO, minDecimals = 0, maxDecimals = 0)
            previewTotalStr = fmt.formatCurrency(BigDecimal.ZERO, decimals = 0)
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
        val defaultTaxText = TaxConfig.forCurrency(currency.value).defaultPercentText
        calculatorFlowFor(metal).value = withPrecomputedDisplayFields(
            CalculatorUiState(
                metal = metal,
                selectedPurity = resolvedPurity,
                gstInput = defaultTaxText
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

        val customPositive = parsedCustom?.takeIf {
            it > BigDecimal.ZERO && it.setScale(2, RoundingMode.HALF_UP).compareTo(liveScaled) != 0
        }
        val effectiveRate = customPositive?.setScale(2, RoundingMode.HALF_UP) ?: liveScaled
        if (effectiveRate <= BigDecimal.ZERO) {
            return null
        }

        val useCustom = customPositive != null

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

        val fmt = LocaleFormatters.forTagAndCurrency(userPrefs.value.languageTag, currencyCode)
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
            currency = currencyCode,
            localeFormatters = fmt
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
        val defaultTaxText = TaxConfig.forCurrency(currency.value).defaultPercentText
        calculatorFlowFor(metal).value = withPrecomputedDisplayFields(
            CalculatorUiState(
                metal = metal,
                selectedPurity = defaultPurityFor(metal),
                gstInput = defaultTaxText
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
        val localizedCtx = LocalizedContextProvider.createLocalizedContext(app, userPrefs.value.languageTag)
        val url = _apkDownloadUrl.value
        if (url.isBlank()) {
            _otaError.value = localizedCtx.getString(R.string.ota_error_no_url)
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
                    val activeLocalized = LocalizedContextProvider.createLocalizedContext(app, userPrefs.value.languageTag)
                    _otaError.value = when (result.code) {
                        OtaErrorCode.HTTP_ERROR -> activeLocalized.getString(R.string.ota_error_http_fmt, result.httpCode ?: 0)
                        OtaErrorCode.EMPTY_BODY -> activeLocalized.getString(R.string.ota_error_empty_body)
                        OtaErrorCode.NETWORK_OR_UNKNOWN -> result.detail?.takeIf { it.isNotBlank() }
                            ?: activeLocalized.getString(R.string.ota_error_unknown)
                    }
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
