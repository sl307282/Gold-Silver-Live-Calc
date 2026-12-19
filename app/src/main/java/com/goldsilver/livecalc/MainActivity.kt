package com.goldsilver.livecalc

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.core.animation.doOnEnd
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.goldsilver.livecalc.ui.components.AppUpdateDialog
import com.goldsilver.livecalc.ui.components.CustomBottomNavigation
import com.goldsilver.livecalc.ui.components.LocalRootBottomSheetHost
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import com.goldsilver.livecalc.ui.components.RootBottomSheetHostState
import com.goldsilver.livecalc.ui.components.RootBottomSheetOverlayHost
import kotlinx.coroutines.flow.MutableSharedFlow
import com.goldsilver.livecalc.goals.GoldGoalsTabsScreen
import com.goldsilver.livecalc.schemes.SchemesScreen
import com.goldsilver.livecalc.sizer.SizeFinderScreen
import com.goldsilver.livecalc.ui.screens.*
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.LocalizedContextProvider
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

internal object AppNavigationDispatch {
    val TAB_ROUTES: Set<String> = setOf("dashboard", "charts", "tools", "settings")

    fun isTabRoute(route: String): Boolean = route.substringBefore("?") in TAB_ROUTES

    fun shouldNavigateToDetail(
        targetRoute: String,
        currentRoute: String?,
        lastClickElapsedMs: Long,
        nowElapsedMs: Long,
        debounceMs: Long = 500L
    ): Boolean {
        if (isTabRoute(targetRoute)) return false
        val targetBase = targetRoute.substringBefore("?")
        val currentBase = currentRoute?.substringBefore("?")
        return (nowElapsedMs - lastClickElapsedMs > debounceMs) && currentBase != targetBase
    }
}

class MainActivity : AppCompatActivity() {
    private val viewModel: GoldSilverViewModel by viewModels()

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val app = application as GoldSilverApplication
        val prefsRepo = app.userPrefsRepository
        var isThemeReady = prefsRepo.prefsLoaded.value
        val currentPrefs = prefsRepo.userPrefs.value
        selectedThemeGlobal = currentPrefs.backgroundTheme
        isSystemDarkThemeGlobal = currentPrefs.isDarkMode
        com.goldsilver.livecalc.util.ThemeTransition.applyThemeToWindow(this, currentPrefs.backgroundTheme)

        val isColdStart = (savedInstanceState == null)

        var isMinimumTimePassed = !isColdStart
        if (isColdStart) {
            // Ensure the splash screen stays visible for at least 1.5 seconds on initial cold launch
            lifecycleScope.launch {
                delay(1500)
                isMinimumTimePassed = true
            }
        }

        lifecycleScope.launch {
            prefsRepo.prefsLoaded.collect { loaded ->
                if (loaded) {
                    val loadedPrefs = prefsRepo.userPrefs.value
                    selectedThemeGlobal = loadedPrefs.backgroundTheme
                    isSystemDarkThemeGlobal = loadedPrefs.isDarkMode
                    com.goldsilver.livecalc.util.ThemeTransition.applyThemeToWindow(
                        this@MainActivity,
                        loadedPrefs.backgroundTheme
                    )
                    isThemeReady = true
                }
            }
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val splashScreen = installSplashScreen()
            if (isColdStart) {
                // Hold the first frame until DataStore preferences, theme, and initial data are ready
                splashScreen.setKeepOnScreenCondition {
                    !isMinimumTimePassed || !isThemeReady || !prefsRepo.prefsLoaded.value || !viewModel.isInitialLoadComplete.value
                }
                
                // Override the default Android zoom-out with a smooth, cinematic crossfade
                splashScreen.setOnExitAnimationListener { splashScreenView ->
                    val fadeOut = android.animation.ObjectAnimator.ofFloat(
                        splashScreenView.view,
                        android.view.View.ALPHA,
                        1f,
                        0f
                    )
                    fadeOut.duration = 600L // Smooth 600ms fade
                    fadeOut.doOnEnd { splashScreenView.remove() }
                    fadeOut.start()
                }
            } else {
                // On recreation, hold only until DataStore prefs have emitted if not yet cached
                splashScreen.setKeepOnScreenCondition { !prefsRepo.prefsLoaded.value }
            }
        }
        
        setTheme(R.style.Theme_GoldSilverLiveCalc)
        super.onCreate(savedInstanceState)
        val initialBarStyle = if (isSystemDarkThemeGlobal) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        }
        enableEdgeToEdge(
            statusBarStyle = initialBarStyle,
            navigationBarStyle = initialBarStyle
        )
        supportActionBar?.hide()

        com.goldsilver.livecalc.util.ThemeTransition.applyThemeToWindow(this, selectedThemeGlobal)
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        
        // On Android 11 and below, delay first frame until DataStore preferences + initial load complete
        if (isColdStart && android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
            val content = findViewById<android.view.View>(android.R.id.content)
            content.viewTreeObserver.addOnPreDrawListener(
                object : android.view.ViewTreeObserver.OnPreDrawListener {
                    override fun onPreDraw(): Boolean {
                        return if (isMinimumTimePassed && isThemeReady && prefsRepo.prefsLoaded.value && viewModel.isInitialLoadComplete.value) {
                            content.viewTreeObserver.removeOnPreDrawListener(this)
                            true
                        } else {
                            false
                        }
                    }
                }
            )
        }

        setContent {
            val userPrefs by prefsRepo.userPrefs.collectAsStateWithLifecycle()
            LaunchedEffect(userPrefs.backgroundTheme, userPrefs.isDarkMode) {
                selectedThemeGlobal = userPrefs.backgroundTheme
                isSystemDarkThemeGlobal = userPrefs.isDarkMode
            }
            val languageTag = userPrefs.languageTag
            val currencyCode = userPrefs.currencyCode
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current

            val localizedContext = remember(baseContext, languageTag) {
                LocalizedContextProvider.createLocalizedContext(baseContext, languageTag)
            }
            val localizedConfig = remember(baseConfig, languageTag) {
                Configuration(baseConfig).apply {
                    val loc = LocalizedContextProvider.localeForTag(languageTag)
                    setLocale(loc)
                    setLayoutDirection(loc)
                }
            }
            val localeFormatters = remember(languageTag, currencyCode) {
                LocaleFormatters.forTagAndCurrency(languageTag, currencyCode)
            }
            val layoutDirection = if (localeFormatters.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            val rootTransitionAlpha = remember { Animatable(1f) }
            var previousLangTag by remember { mutableStateOf(languageTag) }
            LaunchedEffect(languageTag) {
                if (previousLangTag != languageTag) {
                    previousLangTag = languageTag
                    rootTransitionAlpha.animateTo(0.82f, animationSpec = tween(durationMillis = 80))
                    rootTransitionAlpha.animateTo(1f, animationSpec = tween(durationMillis = 100))
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.activity.compose.LocalActivityResultRegistryOwner provides this@MainActivity,
                androidx.activity.compose.LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalConfiguration provides localizedConfig,
                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection,
                LocalLocaleFormatters provides localeFormatters
            ) {
                GoldSilverLiveCalcTheme {
                    val navController = rememberNavController()
                    val context = LocalContext.current

                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"

                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { isGranted ->
                        if (isGranted) {
                            viewModel.setNotificationsEnabled(true)
                        }
                    }

                    LaunchedEffect(Unit) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.POST_NOTIFICATIONS
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                            if (!hasPermission) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
                    val latestVersionName by viewModel.latestVersionName.collectAsStateWithLifecycle()
                    val updateMessage by viewModel.updateMessage.collectAsStateWithLifecycle()

                    if (showUpdateDialog) {
                        AppUpdateDialog(
                            versionName = latestVersionName,
                            updateMessage = updateMessage,
                            onDismiss = { viewModel.dismissUpdateDialog() }
                        )
                    }

                    val pendingAlertFrom = userPrefs.pendingAlertConvertFromCurrency
                    if (pendingAlertFrom != null) {
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissAlertConversionPrompt() },
                            containerColor = DarkSurface,
                            title = {
                                Text(
                                    text = stringResource(R.string.alert_currency_change_title, currencyCode),
                                    color = GoldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.alert_currency_change_message, pendingAlertFrom),
                                    color = TextSecondary
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = { viewModel.confirmConvertAlertsToCurrentCurrency() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldPrimary,
                                        contentColor = DarkBackground
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.alert_currency_convert_action, currencyCode),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { viewModel.dismissAlertConversionPrompt() }) {
                                    Text(
                                        text = stringResource(R.string.alert_currency_keep_action, pendingAlertFrom),
                                        color = TextSecondary
                                    )
                                }
                            }
                        )
                    }

                    LaunchedEffect(userPrefs.languageTag) {
                        (applicationContext as? GoldSilverApplication)?.rateSpeaker?.stop()
                    }

                    // Determine if bottom navigation should be visible
                    val showBottomBar = AppNavigationDispatch.isTabRoute(currentRoute)

                    val tabReselectFlow = remember { MutableSharedFlow<String>(extraBufferCapacity = 1) }
                    val rootBottomSheetHost = remember { RootBottomSheetHostState() }
                    var lastTabBottomBarPadding by remember { mutableStateOf(0.dp) }

                    CompositionLocalProvider(
                        LocalTabReselectFlow provides tabReselectFlow,
                        LocalRootBottomSheetHost provides rootBottomSheetHost
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = rootTransitionAlpha.value }
                        ) {
                            RootBottomSheetOverlayHost(hostState = rootBottomSheetHost) {
                                Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .semantics { testTagsAsResourceId = true },
                            containerColor = DarkBackground,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (showBottomBar) {
                                    CustomBottomNavigation(
                                        navController = navController,
                                        currentRoute = currentRoute
                                    )
                                }
                            }
                        ) { innerPadding ->
                        val navigateToTab: (String) -> Unit = remember(navController) {
                            var lastClickTime = 0L
                            { route ->
                                val now = android.os.SystemClock.elapsedRealtime()
                                val currentDestRoute = navController.currentBackStackEntry?.destination?.route
                                if (now - lastClickTime > 500L && currentDestRoute != route) {
                                    lastClickTime = now
                                    (applicationContext as? GoldSilverApplication)?.rateSpeaker?.stop()
                                    navController.navigate(route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        }

                        val navigateToDetail: (String) -> Unit = remember(navController) {
                            var lastClickTime = 0L
                            { route ->
                                val now = android.os.SystemClock.elapsedRealtime()
                                val currentRouteEntry = navController.currentBackStackEntry?.destination?.route
                                if (AppNavigationDispatch.shouldNavigateToDetail(
                                        targetRoute = route,
                                        currentRoute = currentRouteEntry,
                                        lastClickElapsedMs = lastClickTime,
                                        nowElapsedMs = now
                                    )
                                ) {
                                    lastClickTime = now
                                    navController.navigate(route) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }

                        val onNavigateFromGrid: (String) -> Unit = remember(navigateToTab, navigateToDetail) {
                            { route ->
                                if (AppNavigationDispatch.isTabRoute(route)) {
                                    navigateToTab(route)
                                } else {
                                    navigateToDetail(route)
                                }
                            }
                        }

                        val safeNavigateBack: () -> Unit = remember(navController) {
                            var lastClickTime = 0L
                            {
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (now - lastClickTime > 500L) {
                                    lastClickTime = now
                                    if (!navController.popBackStack()) {
                                        navController.navigate("dashboard") {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            }
                        }

                    val measuredBottomPadding = innerPadding.calculateBottomPadding()
                    if (showBottomBar && measuredBottomPadding > 0.dp) {
                        lastTabBottomBarPadding = measuredBottomPadding
                    }
                    val bottomBarPadding = if (showBottomBar) measuredBottomPadding else lastTabBottomBarPadding

                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable("dashboard") {
                            HomeDashboardScreen(
                                viewModel = viewModel,
                                onNavigate = onNavigateFromGrid,
                                bottomBarPadding = bottomBarPadding
                            )
                        }
                        composable(
                            route = "gold_calc?purity={purity}",
                            arguments = listOf(navArgument("purity") {
                                type = NavType.StringType
                                defaultValue = MetalCalculator.DEFAULT_GOLD_PURITY
                            })
                        ) { backStackEntry ->
                            val purity = backStackEntry.arguments?.getString("purity") ?: MetalCalculator.DEFAULT_GOLD_PURITY
                            remember(backStackEntry.id) {
                                viewModel.ensureCalculatorEntry(MetalType.GOLD, backStackEntry.id, purity)
                                true
                            }
                            GoldCalculatorScreen(
                                viewModel = viewModel,
                                initialPurity = purity,
                                onBack = safeNavigateBack
                            )
                        }
                        composable(
                            route = "silver_calc?purity={purity}",
                            arguments = listOf(navArgument("purity") {
                                type = NavType.StringType
                                defaultValue = MetalCalculator.DEFAULT_SILVER_PURITY
                            })
                        ) { backStackEntry ->
                            val purity = backStackEntry.arguments?.getString("purity") ?: MetalCalculator.DEFAULT_SILVER_PURITY
                            remember(backStackEntry.id) {
                                viewModel.ensureCalculatorEntry(MetalType.SILVER, backStackEntry.id, purity)
                                true
                            }
                            SilverCalculatorScreen(
                                viewModel = viewModel,
                                initialPurity = purity,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("charts") {
                            ChartsHistoryScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack,
                                bottomBarPadding = bottomBarPadding
                            )
                        }
                        composable("tools") {
                            ToolsScreen(
                                viewModel = viewModel,
                                onNavigate = onNavigateFromGrid,
                                bottomBarPadding = bottomBarPadding
                            )
                        }
                        composable("alerts") {
                            PriceAlertsScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("purchase_planner") {
                            SmartPurchasePlannerScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("best_deal_finder") {
                            BestDealFinderScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("verify_bill") {
                            VerifyMyBillScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("shagun_vault") {
                            ShagunVaultScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("loan_estimator") {
                            GoldSilverLoanScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("jewellery_emi") {
                            JewelleryEmiScreen(
                                onBack = safeNavigateBack
                            )
                        }
                        composable("physical_vs_digital_gold") {
                            PhysicalVsDigitalGoldScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("gold_goals") {
                            GoldGoalsTabsScreen(
                                goldSilverViewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("jeweller_schemes") {
                            SchemesScreen(
                                goldSilverViewModel = viewModel,
                                onBack = safeNavigateBack
                            )
                        }
                        composable("ring_bangle_size") {
                            SizeFinderScreen(
                                onBack = safeNavigateBack
                            )
                        }
                        composable("hallmark") {
                            HallmarkScreen(
                                goldSilverViewModel = viewModel,
                                onNavigateToCalculator = { isGold, purity ->
                                    val route = if (isGold) "gold_calc?purity=$purity" else "silver_calc?purity=$purity"
                                    navigateToDetail(route)
                                },
                                onBack = safeNavigateBack,
                                bottomBarPadding = bottomBarPadding
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = safeNavigateBack,
                                bottomBarPadding = bottomBarPadding
                            )
                        }
                    }
                    }
                        }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncLanguageFromSystemLocales()
    }
}
