package com.goldsilver.livecalc.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.goldsilver.livecalc.ui.components.HearRatesBottomSheet
import com.goldsilver.livecalc.ui.components.LocalRootBottomSheetHost
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.RootBottomSheetHostState
import com.goldsilver.livecalc.ui.components.RootBottomSheetOverlayHost
import com.goldsilver.livecalc.ui.components.ShareRatesBottomSheet
import com.goldsilver.livecalc.ui.components.SmartToolsSuiteGrid
import com.goldsilver.livecalc.ui.components.rememberPrewarmedTtsHolder
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.launch
import com.goldsilver.livecalc.ui.components.PriceChangeIndicator
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.MetalType
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.ShareFormatter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.goldsilver.livecalc.R
import java.math.BigDecimal
import java.math.RoundingMode

val HOME_HEADER_MAX_COLLAPSE_DP: Dp = 56.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    viewModel: GoldSilverViewModel,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomBarPadding: Dp = 80.dp
) {
    val formatters = LocalLocaleFormatters.current
    val latestRate by viewModel.latestRate.collectAsStateWithLifecycle()
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val previousRate by viewModel.previousTradingDayRate.collectAsStateWithLifecycle()
    val goldChange by viewModel.goldChangePercent.collectAsStateWithLifecycle()
    val silverChange by viewModel.silverChangePercent.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val shareHearGoldUnit by viewModel.shareHearGoldUnit.collectAsStateWithLifecycle()
    val shareHearSilverUnit by viewModel.shareHearSilverUnit.collectAsStateWithLifecycle()
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showShareRatesSheet by rememberSaveable { mutableStateOf(false) }
    var showHearRatesSheet by rememberSaveable { mutableStateOf(false) }

    val lastUpdatedText = remember(displayPrices.timestampMillis, formatters) {
        if (displayPrices.timestampMillis > 0L) {
            formatters.formatDateTimeMedium(displayPrices.timestampMillis)
        } else {
            "..."
        }
    }

    val tabReselectFlow = LocalTabReselectFlow.current
    val listState = rememberLazyListState()

    val density = LocalDensity.current
    val collapseRangeDp = HOME_HEADER_MAX_COLLAPSE_DP
    val collapseRangePx = with(density) { collapseRangeDp.toPx() }

    var collapseOffset by rememberSaveable { mutableFloatStateOf(0f) }
    val collapseFraction by remember {
        derivedStateOf {
            if (collapseRangePx > 0f) (collapseOffset / collapseRangePx).coerceIn(0f, 1f) else 0f
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val nestedScrollConnection = remember(collapseRangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0f) {
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, collapseRangePx)
                    val consumed = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumed)
                }
                if (delta > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, collapseRangePx)
                    val consumed = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                if (delta > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, collapseRangePx)
                    val consumedY = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (collapseOffset > 0f && collapseOffset < collapseRangePx) {
                    val target = when {
                        available.y < -300f -> collapseRangePx
                        available.y > 300f -> 0f
                        collapseOffset > collapseRangePx / 2f -> collapseRangePx
                        else -> 0f
                    }
                    val anim = Animatable(collapseOffset)
                    anim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) {
                        collapseOffset = value
                    }
                }
                return super.onPostFling(consumed, available)
            }
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
            if (collapseOffset > 0f && !listState.isScrollInProgress) {
                val anim = Animatable(collapseOffset)
                anim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) {
                    collapseOffset = value
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        tabReselectFlow.collect { route ->
            if (route == "dashboard") {
                collapseOffset = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    val prewarmedTts = rememberPrewarmedTtsHolder()
    val parentBottomSheetHost = LocalRootBottomSheetHost.current
    val fallbackBottomSheetHost = remember { RootBottomSheetHostState() }
    val activeBottomSheetHost = parentBottomSheetHost ?: fallbackBottomSheetHost

    fun openShareSheet() {
        val currentRate = latestRate
        val prices = displayPrices
        val ts = prices.timestampMillis.takeIf { it > 0L } ?: currentRate?.timestamp ?: return
        showHearRatesSheet = false
        showShareRatesSheet = true
        val shareSnapshot = ShareFormatter.buildLiveRatesSnapshot(
            gold24kPerGram = prices.gold24kPerGram,
            silver999PerGram = prices.silver999PerGram,
            timestampMillis = ts,
            currency = currency,
            goldUnit = shareHearGoldUnit,
            silverUnit = shareHearSilverUnit,
            goldUnitLabel = ShareFormatter.goldUnitShortLabel(context, shareHearGoldUnit),
            silverUnitLabel = ShareFormatter.silverUnitShortLabel(context, shareHearSilverUnit),
            formatters = formatters
        )
        activeBottomSheetHost.show(onDismiss = { showShareRatesSheet = false }) {
            ShareRatesBottomSheet(
                snapshot = shareSnapshot,
                onDismiss = { activeBottomSheetHost.dismiss() }
            )
        }
    }

    fun openHearSheet() {
        val currentRate = latestRate ?: return
        showShareRatesSheet = false
        showHearRatesSheet = true
        activeBottomSheetHost.show(onDismiss = { showHearRatesSheet = false }) {
            HearRatesBottomSheet(
                gold24kPrice = currentRate.goldPrice24k,
                silver999Price = currentRate.silverPrice,
                timestampMillis = currentRate.timestamp,
                currency = currency,
                language = language,
                goldUnit = shareHearGoldUnit,
                silverUnit = shareHearSilverUnit,
                prewarmedTts = prewarmedTts,
                onDismiss = { activeBottomSheetHost.dismiss() }
            )
        }
    }

    // Re-open active overlay after Activity recreation / rotation
    LaunchedEffect(latestRate, showShareRatesSheet, showHearRatesSheet) {
        if (latestRate != null && !activeBottomSheetHost.isVisible) {
            when {
                showShareRatesSheet -> openShareSheet()
                showHearRatesSheet -> openHearSheet()
            }
        }
    }

    val homeScaffoldContent: @Composable () -> Unit = {
        Scaffold(
            topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground)
            ) {
                val topBarHeight = lerp(68.dp, 48.dp, collapseFraction)
                val titleFontSize = (22f + (16f - 22f) * collapseFraction).sp

                // Subtitle collapses & fades out over 0f..0.5f
                val subtitleFraction = (collapseFraction / 0.5f).coerceIn(0f, 1f)
                val subtitleAlpha = 1f - subtitleFraction
                val subtitleHeight = lerp(18.dp, 0.dp, subtitleFraction)
                val collapsedRefreshAlpha = ((collapseFraction - 0.5f) / 0.5f).coerceIn(0f, 1f)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(topBarHeight),
                    color = DarkBackground
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (collapseFraction > 0.5f) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            coroutineScope.launch {
                                                val anim = Animatable(collapseOffset)
                                                anim.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                ) {
                                                    collapseOffset = value
                                                }
                                            }
                                        }
                                    } else Modifier
                                ),
                            verticalArrangement = if (collapseFraction >= 0.5f) Arrangement.Center else Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.live_metal_rates),
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = titleFontSize),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subtitleAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .then(
                                            if (collapseFraction == 0f) Modifier.wrapContentHeight()
                                            else Modifier.height(subtitleHeight)
                                        )
                                        .graphicsLayer {
                                            alpha = subtitleAlpha
                                            clip = collapseFraction > 0f
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.refreshRates(force = true) }
                                            .padding(vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.last_updated)} • $lastUpdatedText",
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        if (isRefreshing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(13.dp),
                                                strokeWidth = 2.dp,
                                                color = GoldPrimary
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = stringResource(R.string.btn_refresh),
                                                tint = GoldPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Refresh action button (visible only in collapsed state)
                        if (collapsedRefreshAlpha > 0.01f) {
                            IconButton(
                                onClick = { viewModel.refreshRates(force = true) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer { alpha = collapsedRefreshAlpha }
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = GoldPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = stringResource(R.string.btn_refresh),
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle bottom divider that appears smoothly when scrolled / collapsed
                val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                val showDivider = collapseFraction > 0.05f
                val animatedDividerColor by animateColorAsState(
                    targetValue = if (showDivider) dividerColor else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "homeHeaderDividerColor"
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = animatedDividerColor
                )
            }
        },
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = bottomBarPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
        ) {
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                }

                // Live Gold Card (derived synchronously in BigDecimal via DisplayPrices)
                item {
                    val unitShortG = stringResource(R.string.unit_short_g)
                    val g24k = displayPrices.gold24kPerGram
                    if (g24k > BigDecimal.ZERO) {
                        val prevGoldPrice = displayPrices.prevGold24kPerGram
                            ?: previousRate?.goldPrice24k?.let { BigDecimal.valueOf(it) }
                        val goldDiffAmount = if (prevGoldPrice != null && prevGoldPrice > BigDecimal.ZERO) {
                            g24k.subtract(prevGoldPrice).setScale(2, RoundingMode.HALF_UP)
                        } else null

                        val weight10gStr = stringResource(R.string.weight_10g)
                        val tenGrams = BigDecimal("10")
                        val tolaFactor = BigDecimal("11.6638")
                        val kgFactor = BigDecimal("1000")
                        MetalRateCard(
                            title = stringResource(R.string.gold_xau),
                            primaryPrice = formatters.formatRatePerUnit(g24k, unitShortG),
                            headlineFigure = "$weight10gStr · ${formatters.formatCurrency(g24k.multiply(tenGrams))}",
                            changePercent = goldChange,
                            diffAmount = goldDiffAmount,
                            isGold = true,
                            purityList = listOf(
                                stringResource(R.string.purity_gold_24k) to displayPrices.gold24kPerGram,
                                stringResource(R.string.purity_gold_22k) to displayPrices.gold22kPerGram,
                                stringResource(R.string.purity_gold_18k) to displayPrices.gold18kPerGram,
                                stringResource(R.string.purity_gold_14k) to displayPrices.gold14kPerGram
                            ),
                            weightList = listOf(
                                stringResource(R.string.weight_1g) to g24k,
                                weight10gStr to g24k.multiply(tenGrams),
                                stringResource(R.string.weight_1tola) to g24k.multiply(tolaFactor),
                                stringResource(R.string.weight_1kg) to g24k.multiply(kgFactor)
                            )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DarkSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = GoldPrimary)
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Live Silver Card (derived synchronously in BigDecimal via DisplayPrices)
                item {
                    val unitShortG = stringResource(R.string.unit_short_g)
                    val s999 = displayPrices.silver999PerGram
                    if (s999 > BigDecimal.ZERO) {
                        val prevSilverPrice = displayPrices.prevSilver999PerGram
                            ?: previousRate?.silverPrice?.let { BigDecimal.valueOf(it) }
                        val silverDiffAmount = if (prevSilverPrice != null && prevSilverPrice > BigDecimal.ZERO) {
                            s999.subtract(prevSilverPrice).setScale(2, RoundingMode.HALF_UP)
                        } else null

                        val weight1kgStr = stringResource(R.string.weight_1kg)
                        val tenGrams = BigDecimal("10")
                        val tolaFactor = BigDecimal("11.6638")
                        val kgFactor = BigDecimal("1000")
                        MetalRateCard(
                            title = stringResource(R.string.silver_xag),
                            primaryPrice = formatters.formatRatePerUnit(s999, unitShortG),
                            headlineFigure = "$weight1kgStr · ${formatters.formatCurrency(s999.multiply(kgFactor))}",
                            changePercent = silverChange,
                            diffAmount = silverDiffAmount,
                            isGold = false,
                            purityList = listOf(
                                stringResource(R.string.purity_silver_999) to s999,
                                stringResource(R.string.purity_silver_925) to MetalCalculator.computePurityRate(
                                    MetalType.SILVER,
                                    "925",
                                    s999
                                )
                            ),
                            weightList = listOf(
                                stringResource(R.string.weight_1g) to s999,
                                stringResource(R.string.weight_10g) to s999.multiply(tenGrams),
                                stringResource(R.string.weight_1tola) to s999.multiply(tolaFactor),
                                weight1kgStr to s999.multiply(kgFactor)
                            )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DarkSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SilverPrimary)
                        }
                    }
                }

                // Categorized 4-Section Smart Tools Grid (matching Tools tab)
                item {
                    val toolCardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1A1A20) else DarkSurface
                    val toolBorderColor = if (isSystemDarkThemeGlobal) Color(0xFF2A2E35) else Color.Black.copy(alpha = 0.08f)
                    val toolTitleColor = if (isSystemDarkThemeGlobal) Color(0xFFFFFFFF) else TextPrimary
                    val toolDescriptionColor = if (isSystemDarkThemeGlobal) Color(0xFF8E8D96) else TextMuted
                    val sectionHeaderColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted

                    SmartToolsSuiteGrid(
                        cardSurface = toolCardSurface,
                        borderColor = toolBorderColor,
                        titleColor = toolTitleColor,
                        descriptionColor = toolDescriptionColor,
                        sectionHeaderColor = sectionHeaderColor,
                        showDescription = false,
                        placeJewelleryEmiNextToLoan = true,
                        gridSpacing = 10.dp,
                        sectionSpacing = 18.dp,
                        onNavigate = onNavigate,
                        onShareRates = {
                            if (latestRate != null) {
                                openShareSheet()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.share_rates_loading),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onHearRates = {
                            if (latestRate != null) {
                                openHearSheet()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.share_rates_loading),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }

                // Shared In-App Rating Card
                item(key = "home_rate_prompt_card") {
                    val rateCardBg = if (isSystemDarkThemeGlobal) Color(0xFF1A1A20) else DarkSurface
                    val rateAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
                    val rateTitle = if (isSystemDarkThemeGlobal) Color(0xFFFFFFFF) else TextPrimary
                    val rateSubtitle = if (isSystemDarkThemeGlobal) Color(0xFF8E8D96) else TextMuted

                    RateAppPromptCard(
                        visible = !hasClickedRate,
                        onRateClick = {
                            RateAppHelper.openPlayStoreRating(context)
                            viewModel.markRateClicked()
                        },
                        bottomSpacing = 4.dp,
                        containerColor = rateCardBg,
                        accentColor = rateAccent,
                        borderColor = rateAccent.copy(alpha = 0.25f),
                        titleColor = rateTitle,
                        subtitleColor = rateSubtitle
                    )
                }
            }
        }
    }

    if (parentBottomSheetHost == null) {
        RootBottomSheetOverlayHost(
            hostState = fallbackBottomSheetHost,
            modifier = modifier.fillMaxSize()
        ) {
            homeScaffoldContent()
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            homeScaffoldContent()
        }
    }
}

@Composable
fun MetalRateCard(
    title: String,
    primaryPrice: String,
    headlineFigure: String? = null,
    changePercent: Double?,
    diffAmount: BigDecimal?,
    isGold: Boolean,
    purityList: List<Pair<String, BigDecimal>>,
    weightList: List<Pair<String, BigDecimal>>,
    modifier: Modifier = Modifier
) {
    val formatters = LocalLocaleFormatters.current
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "chevronRotation"
    )

    val cardBrush = if (isSystemDarkThemeGlobal) {
        if (isGold) {
            Brush.linearGradient(colors = listOf(DarkSurface, Color(0xFF221E14)))
        } else {
            Brush.linearGradient(colors = listOf(DarkSurface, Color(0xFF1E2224)))
        }
    } else {
        if (isGold) {
            Brush.linearGradient(colors = listOf(Color(0xFFFFFDF0), Color(0xFFFFF9E6)))
        } else {
            Brush.linearGradient(colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)))
        }
    }

    val themeColor = if (isGold) GoldPrimary else SilverPrimary

    val cardElevation = if (!isSystemDarkThemeGlobal) {
        if (isGold) 3.dp else 1.dp
    } else {
        0.dp
    }

    val cardBorderColor = if (isSystemDarkThemeGlobal) {
        themeColor.copy(alpha = 0.3f)
    } else {
        if (isGold) {
            GoldPrimary.copy(alpha = 0.35f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .border(
                width = 0.5.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(brush = cardBrush)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = themeColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(themeColor.copy(alpha = 0.15f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.spot),
                            color = themeColor,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                PriceChangeIndicator(changePercent = changePercent)
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = primaryPrice,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                label = "primarySpotTransition"
            ) { animatedPrice ->
                Text(
                    text = animatedPrice,
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!isExpanded && headlineFigure != null) {
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedContent(
                    targetState = headlineFigure,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "headlineFigureTransition"
                ) { animatedHeadline ->
                    Text(
                        text = animatedHeadline,
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (diffAmount != null && changePercent != null) {
                val threshold = BigDecimal("0.001")
                val isUp = diffAmount > threshold
                val isDown = diffAmount < threshold.negate()
                val arrow = if (isUp) "▲" else if (isDown) "▼" else "—"
                val color = if (isUp) Color(0xFF4ADE80) else if (isDown) Color(0xFFFF6B6B) else TextMuted
                val absDiff = formatters.formatCurrency(diffAmount.abs(), decimals = 2)
                val pctStr = formatters.formatPercent(kotlin.math.abs(changePercent), decimals = 2, signed = false)

                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$arrow $absDiff ($pctStr) " + stringResource(R.string.vs_yesterday),
                        color = color,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(10.dp))

                // Section 1: PURITY
                Text(
                    text = stringResource(R.string.section_purity),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                purityList.forEachIndexed { index, (label, value) ->
                    BreakdownItemRow(label = label, value = value, isFirst = index == 0)
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f))
                Spacer(modifier = Modifier.height(10.dp))

                // Section 2: WEIGHT
                Text(
                    text = stringResource(R.string.section_weight),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                weightList.forEachIndexed { index, (label, value) ->
                    BreakdownItemRow(label = label, value = value, isFirst = index == 0)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Expand / Collapse Full-width Text Button with Ripple and Rotating Chevron
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isExpanded) stringResource(R.string.show_less) else stringResource(R.string.show_breakdown),
                    color = themeColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = themeColor,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}

@Composable
private fun BreakdownItemRow(label: String, value: BigDecimal, isFirst: Boolean) {
    val formatters = LocalLocaleFormatters.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isFirst) TextPrimary else TextSecondary.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isFirst) FontWeight.SemiBold else FontWeight.Normal
        )
        Text(
            text = formatters.formatCurrency(value, decimals = 2),
            color = if (isFirst) TextPrimary else TextPrimary.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isFirst) FontWeight.Bold else FontWeight.Medium
        )
    }
}
