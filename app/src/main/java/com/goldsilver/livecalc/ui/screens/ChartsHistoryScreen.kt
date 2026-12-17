package com.goldsilver.livecalc.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.data.local.entities.RateEntity
import com.goldsilver.livecalc.ui.components.HistoryChartPoint
import com.goldsilver.livecalc.ui.components.HistoryLineChart
import com.goldsilver.livecalc.ui.components.PriceRangeBar
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.ui.viewmodel.Period
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import androidx.compose.ui.res.stringResource
import com.goldsilver.livecalc.R
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

val TRENDS_COLLAPSE_RANGE_DP: Dp = 128.dp
private val ISO_DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")

private fun lerpDp(start: Dp, stop: Dp, fraction: Float): Dp {
    val f = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    return (start.value + (stop.value - start.value) * f).coerceAtLeast(0f).dp
}

private fun lerpSp(start: Float, stop: Float, fraction: Float): TextUnit {
    val f = if (fraction.isFinite()) fraction.coerceIn(0f, 1f) else 0f
    return (start + (stop - start) * f).coerceAtLeast(1f).sp
}

private fun Double.toSafeBigDecimal(): BigDecimal =
    if (isFinite()) BigDecimal.valueOf(this) else BigDecimal.ZERO

/**
 * Resolves a canonical `YYYY-MM-DD` date key for [rate], falling back to the date derived
 * from [RateEntity.timestamp] (or [fallbackDateKey] if timestamp is missing/invalid).
 */
internal fun resolveTrendsDateKey(
    rate: RateEntity,
    zoneId: ZoneId,
    fallbackDateKey: String
): String {
    val rawDate = rate.date?.trim()
    if (!rawDate.isNullOrEmpty() && ISO_DATE_REGEX.matches(rawDate)) {
        return rawDate
    }
    if (rate.timestamp > 0L) {
        return Instant.ofEpochMilli(rate.timestamp).atZone(zoneId).toLocalDate().toString()
    }
    return fallbackDateKey
}

/**
 * Deduplicates historical + live rates strictly by calendar date key (`YYYY-MM-DD`),
 * preserves exact map keys on every [HistoryChartPoint] so LazyColumn keys can never collide,
 * and filters out non-finite or non-positive metal prices.
 */
internal fun buildTrendsChartPoints(
    historicalRates: List<RateEntity>,
    latestRate: RateEntity?,
    isGoldSelected: Boolean,
    selectedRange: String,
    zoneId: ZoneId = ZoneId.systemDefault(),
    todayStr: String = LocalDate.now(zoneId).toString()
): List<HistoryChartPoint> {
    val dailyMap = mutableMapOf<String, RateEntity>()
    historicalRates.forEach { rate ->
        val price = if (isGoldSelected) rate.goldPrice24k else rate.silverPrice
        if (!price.isFinite() || price <= 0.0) return@forEach
        val key = resolveTrendsDateKey(rate, zoneId, fallbackDateKey = todayStr)
        val existing = dailyMap[key]
        if (existing == null || rate.timestamp >= existing.timestamp) {
            dailyMap[key] = rate
        }
    }

    var hasLiveToday = false
    latestRate?.let { live ->
        val livePrice = if (isGoldSelected) live.goldPrice24k else live.silverPrice
        if (livePrice.isFinite() && livePrice > 0.0) {
            val liveKey = resolveTrendsDateKey(live, zoneId, fallbackDateKey = todayStr)
            val existing = dailyMap[liveKey]
            if (existing == null || live.timestamp >= existing.timestamp || live.timestamp <= 0L) {
                dailyMap[liveKey] = live
            }
            hasLiveToday = (liveKey == todayStr)
        }
    }

    val sortedEntries = dailyMap.toSortedMap().entries.toList()
    val periodEntries = when (selectedRange) {
        "7D" -> sortedEntries.takeLast(7)
        "30D" -> sortedEntries.takeLast(30)
        else -> sortedEntries
    }

    return periodEntries.mapIndexed { idx, (key, rate) ->
        val rawPrice = if (isGoldSelected) rate.goldPrice24k else rate.silverPrice
        val price = if (rawPrice.isFinite()) rawPrice else 0.0
        val ts = if (rate.timestamp > 0L) rate.timestamp else System.currentTimeMillis()
        val isFinalPoint = (idx == periodEntries.size - 1)
        val isPointToday = (key == todayStr) || (isFinalPoint && hasLiveToday)

        HistoryChartPoint(
            timestamp = ts,
            price = price,
            dateKey = key,
            isToday = isPointToday
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartsHistoryScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarPadding: Dp = 80.dp
) {
    val formatters = LocalLocaleFormatters.current
    val unitG = stringResource(R.string.unit_short_g)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historicalRates by viewModel.trendsHistoricalRates.collectAsStateWithLifecycle()
    val latestRate by viewModel.latestRate.collectAsStateWithLifecycle()
    val previousRate by viewModel.previousTradingDayRate.collectAsStateWithLifecycle()
    val goldChange by viewModel.goldChangePercent.collectAsStateWithLifecycle()
    val silverChange by viewModel.silverChangePercent.collectAsStateWithLifecycle()
    val selectedCurrency by viewModel.selectedCurrency.collectAsStateWithLifecycle()
    val isConvertedAtTodayRate by viewModel.isConvertedAtTodayRate.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    var isGoldSelected by rememberSaveable { mutableStateOf(true) }
    val selectedRange = when (uiState.selectedPeriod) {
        Period.D7 -> "7D"
        Period.D30 -> "30D"
        Period.Y1 -> "1Y"
    }

    // Dedupe the series strictly by calendar date: keep latest record per day;
    // merge live rate under its canonical calendar date so LazyColumn keys are strictly unique.
    val chartPoints = remember(historicalRates, latestRate, isGoldSelected, selectedRange) {
        buildTrendsChartPoints(
            historicalRates = historicalRates,
            latestRate = latestRate,
            isGoldSelected = isGoldSelected,
            selectedRange = selectedRange
        )
    }

    var showAllWeeklyRows by rememberSaveable { mutableStateOf(false) }
    var lastSelectedRange by rememberSaveable { mutableStateOf(selectedRange) }

    LaunchedEffect(selectedRange) {
        if (lastSelectedRange != selectedRange) {
            lastSelectedRange = selectedRange
            showAllWeeklyRows = false
        }
    }

    val is1Y = selectedRange == "1Y"

    val weeklyCloses = remember(chartPoints) {
        val cal = Calendar.getInstance(TimeZone.getDefault(), Locale.US)
        val weekMap = linkedMapOf<String, HistoryChartPoint>()
        chartPoints.forEach { pt ->
            cal.timeInMillis = pt.timestamp
            val year = cal.get(Calendar.YEAR)
            val week = cal.get(Calendar.WEEK_OF_YEAR)
            val month = cal.get(Calendar.MONTH)
            val adjustedYear = if (month == Calendar.DECEMBER && week == 1) {
                year + 1
            } else if (month == Calendar.JANUARY && week >= 52) {
                year - 1
            } else {
                year
            }
            val key = "$adjustedYear-$week"
            weekMap[key] = pt
        }
        weekMap.values.toList()
    }

    val chronologicalList = remember(is1Y, chartPoints, weeklyCloses) {
        val raw = if (is1Y) weeklyCloses else chartPoints
        raw.distinctBy { it.dateKey }
    }
    val fullRatesList = remember(chronologicalList) {
        chronologicalList.asReversed()
    }
    val displayRatesList = remember(is1Y, fullRatesList, showAllWeeklyRows) {
        if (is1Y && !showAllWeeklyRows) fullRatesList.take(30) else fullRatesList
    }
    val hasShowMore = is1Y && fullRatesList.size > 30 && !showAllWeeklyRows

    val prices = remember(chartPoints) { chartPoints.map { it.price }.filter { it.isFinite() } }
    val maxPrice = remember(prices) { prices.maxOrNull() ?: 0.0 }
    val minPrice = remember(prices) { prices.minOrNull() ?: 0.0 }
    val currentRate = (if (isGoldSelected) latestRate?.goldPrice24k else latestRate?.silverPrice)
        ?.takeIf { it.isFinite() && it > 0.0 }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    val density = LocalDensity.current
    val collapseRangeDp = TRENDS_COLLAPSE_RANGE_DP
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
                    // Scrolling up (content moving up): collapse header first
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, collapseRangePx)
                    val consumed = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumed)
                }
                if (delta > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    // Scrolling down at the very top: expand header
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
                    // Unconsumed downward scroll delta when list has reached top expands the header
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

    val tabReselectFlow = LocalTabReselectFlow.current

    LaunchedEffect(Unit) {
        tabReselectFlow.collect { route ->
            if (route == "charts") {
                collapseOffset = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground)
                    .statusBarsPadding()
            ) {
                val topBarHeight = lerpDp(56.dp, 48.dp, collapseFraction)
                val titleFontSize = lerpSp(20f, 16f, collapseFraction)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topBarHeight),
                    color = DarkBackground
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.historical_trends),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = titleFontSize),
                            color = GoldPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = { viewModel.refreshRates(force = true) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = GoldPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.btn_refresh),
                                    tint = GoldPrimary
                                )
                            }
                        }
                    }
                }

                // Row 1: Gold / Silver Segmented Toggle (Pinned, compact on scroll) + Compact Period Chips
                val row1Height = lerpDp(44.dp, 32.dp, collapseFraction)
                val toggleWeight = lerpDp(100.dp, 44.dp, collapseFraction).value / 100f
                val compactChipsWeight = lerpDp(0.1.dp, 56.dp, collapseFraction).value / 100f
                val compactChipsAlpha = ((collapseFraction - 0.25f) / 0.75f).coerceIn(0f, 1f)
                val togglePadding = lerpDp(4.dp, 2.dp, collapseFraction)
                val toggleTextSize = lerpSp(14f, 12f, collapseFraction)
                val toggleCornerRadius = lerpDp(10.dp, 8.dp, collapseFraction)
                val toggleInnerCornerRadius = lerpDp(8.dp, 6.dp, collapseFraction)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(row1Height),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(toggleWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(toggleCornerRadius))
                            .background(DarkSurface)
                            .border(
                                width = 1.dp,
                                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(toggleCornerRadius)
                            )
                            .padding(togglePadding)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(toggleInnerCornerRadius))
                                .background(if (isGoldSelected) GoldPrimary else Color.Transparent)
                                .clickable { isGoldSelected = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.metal_gold),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = toggleTextSize),
                                color = if (isGoldSelected) DarkBackground else TextSecondary,
                                fontWeight = if (isGoldSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(toggleInnerCornerRadius))
                                .background(if (!isGoldSelected) SilverPrimary else Color.Transparent)
                                .clickable { isGoldSelected = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.metal_silver),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = toggleTextSize),
                                color = if (!isGoldSelected) DarkBackground else TextSecondary,
                                fontWeight = if (!isGoldSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (compactChipsWeight > 0.01f) {
                        val spacerWidth = lerpDp(0.dp, 8.dp, collapseFraction)
                        Spacer(modifier = Modifier.width(spacerWidth))

                        Box(
                            modifier = Modifier
                                .weight(compactChipsWeight)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = compactChipsAlpha
                                    clip = true
                                }
                        ) {
                            PeriodChipsRow(
                                selectedRange = selectedRange,
                                onSelectPeriod = { period -> viewModel.setPeriod(period) },
                                isGoldSelected = isGoldSelected,
                                isPremium = isPremium,
                                isCompact = true
                            )
                        }
                    }
                }

                // Row 2: Expanded Period Chips (Collapses and disappears on scroll)
                val row2Alpha = (1f - collapseFraction * 1.6f).coerceIn(0f, 1f)
                val row2Height = lerpDp(38.dp, 0.dp, (collapseFraction * 1.4f).coerceIn(0f, 1f))
                val row2Spacing = lerpDp(8.dp, 0.dp, (collapseFraction * 1.4f).coerceIn(0f, 1f))

                if (row2Alpha > 0.01f) {
                    Spacer(modifier = Modifier.height(row2Spacing))
                    val row2HeightMod = if (collapseFraction == 0f) {
                        Modifier.heightIn(min = 38.dp).wrapContentHeight()
                    } else {
                        Modifier.height(row2Height)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .then(row2HeightMod)
                            .graphicsLayer {
                                alpha = row2Alpha
                                clip = true
                            }
                    ) {
                        PeriodChipsRow(
                            selectedRange = selectedRange,
                            onSelectPeriod = { period -> viewModel.setPeriod(period) },
                            isGoldSelected = isGoldSelected,
                            isPremium = isPremium,
                            isCompact = false
                        )
                    }
                }

                // Row 3: Low / Current / High Price Row (Collapses and disappears on scroll)
                val row3Alpha = (1f - collapseFraction * 2.0f).coerceIn(0f, 1f)
                val row3Height = lerpDp(48.dp, 0.dp, (collapseFraction * 2.0f).coerceIn(0f, 1f))
                val row3Spacing = lerpDp(10.dp, 0.dp, (collapseFraction * 2.0f).coerceIn(0f, 1f))

                if (row3Alpha > 0.01f && chartPoints.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(row3Spacing))
                    val row3HeightMod = if (collapseFraction == 0f) {
                        Modifier.heightIn(min = 48.dp).wrapContentHeight()
                    } else {
                        Modifier.height(row3Height)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .then(row3HeightMod)
                            .graphicsLayer {
                                alpha = row3Alpha
                                clip = true
                            }
                    ) {
                        LowCurrentHighHeaderRow(
                            minPrice = minPrice,
                            maxPrice = maxPrice,
                            currentPrice = currentRate ?: chartPoints.lastOrNull()?.price ?: 0.0,
                            unitG = unitG,
                            isGold = isGoldSelected,
                            formatters = formatters
                        )
                    }
                }

                val bottomSpacing = lerpDp(10.dp, 6.dp, collapseFraction)
                Spacer(modifier = Modifier.height(bottomSpacing))

                // 1 dp bottom divider that appears only once the list is scrolled or header collapsed
                val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                val showDivider = collapseFraction > 0.05f || isScrolled
                val animatedDividerColor by animateColorAsState(
                    targetValue = if (showDivider) dividerColor else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "headerDividerColor"
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = animatedDividerColor
                )
            }
        },
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.nestedScroll(nestedScrollConnection)
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = bottomBarPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (chartPoints.isEmpty()) {
                item(key = "skeleton_chart") {
                    ChartCardSkeleton()
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item(key = "skeleton_summary") {
                    MarketSummarySkeleton()
                    Spacer(modifier = Modifier.height(16.dp))
                }
                item(key = "skeleton_rates") {
                    RatesTableSkeleton()
                }
            } else {
                // Trend Chart Container
                item(key = "chart_container") {
                    val isRangeLocked = selectedRange == "1Y" && !isPremium

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    if (isRangeLocked) {
                        // Blurred canvas representation
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(8.dp)
                        ) {
                            HistoryLineChart(
                                points = chartPoints,
                                isGold = isGoldSelected,
                                currency = selectedCurrency,
                                modifier = Modifier.fillMaxSize(),
                                livePrice = if (isGoldSelected) latestRate?.goldPrice24k else latestRate?.silverPrice,
                                isConvertedAtTodayRate = isConvertedAtTodayRate,
                                selectedRange = selectedRange,
                                showPriceHeader = false
                            )
                        }

                        // Overlay Paywall
                        Card(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.6f)),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = stringResource(R.string.premium_feature),
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.premium_feature),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.unlock_trends_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                Button(
                                    onClick = { viewModel.setPremium(true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary)
                                ) {
                                    Text(
                                        text = stringResource(R.string.upgrade_to_premium),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DarkBackground,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        HistoryLineChart(
                            points = chartPoints,
                            isGold = isGoldSelected,
                            currency = selectedCurrency,
                            modifier = Modifier.fillMaxSize(),
                            livePrice = if (isGoldSelected) latestRate?.goldPrice24k else latestRate?.silverPrice,
                            isConvertedAtTodayRate = isConvertedAtTodayRate,
                            selectedRange = selectedRange,
                            showPriceHeader = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Stat Summary Card (Title follows the Gold / Silver toggle)
            item(key = "market_summary") {
                val avgPrice = if (prices.isNotEmpty()) prices.average() else 0.0
                val metalName = stringResource(if (isGoldSelected) R.string.metal_gold else R.string.metal_silver)
                val rangeChipLabel = when (uiState.selectedPeriod) {
                    Period.D7 -> stringResource(R.string.range_7d)
                    Period.D30 -> stringResource(R.string.range_30d)
                    Period.Y1 -> stringResource(R.string.range_1y)
                }

                // Today's Change = currentRate − previousClose from the rates repository (same source as the home screen)
                val previousClose = (if (isGoldSelected) {
                    latestRate?.prevTradingDayGoldPrice ?: previousRate?.goldPrice24k
                } else {
                    latestRate?.prevTradingDaySilverPrice ?: previousRate?.silverPrice
                })?.takeIf { it.isFinite() && it > 0.0 }
                val todayChangePercent = (if (isGoldSelected) goldChange else silverChange)?.takeIf { it.isFinite() }

                val todayDiff = if (currentRate != null && previousClose != null && previousClose > 0.0) {
                    (currentRate - previousClose).takeIf { it.isFinite() }
                } else null
                val todayPercent = todayChangePercent ?: if (todayDiff != null && previousClose != null && previousClose > 0.0) {
                    ((todayDiff / previousClose) * 100.0).takeIf { it.isFinite() }
                } else null

                    // Change (first vs last point)
                    val firstPoint = chartPoints.firstOrNull()
                    val lastPoint = chartPoints.lastOrNull()
                    val periodDiff = if (firstPoint != null && lastPoint != null) {
                        lastPoint.price - firstPoint.price
                    } else null
                    val periodPercent = if (firstPoint != null && lastPoint != null && firstPoint.price > 0.0) {
                        ((lastPoint.price - firstPoint.price) / firstPoint.price) * 100.0
                    } else null

                    val changeHint = if (firstPoint != null) {
                        val startDateLabel = if (selectedRange == "1Y") {
                            formatters.formatDateMedium(firstPoint.timestamp)
                        } else {
                            formatters.formatShortMonthDay(firstPoint.timestamp)
                        }
                        stringResource(R.string.from_date_to_today, startDateLabel)
                    } else ""

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = 0.5.dp,
                                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(16.dp)
                            ),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.trends_market_summary_fmt,
                                    metalName,
                                    stringResource(R.string.market_summary),
                                    rangeChipLabel
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f))

                            // 1. Today's Change: arrow + unsigned amount + unsigned %: "▼ ₹422.92 (2.98%)"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.todays_change), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                if (todayDiff != null && todayPercent != null) {
                                    val isUp = todayDiff > 0.001
                                    val isDown = todayDiff < -0.001
                                    val arrow = if (isUp) "▲" else if (isDown) "▼" else ""
                                    val color = if (isUp) AccentGreen else if (isDown) AccentRed else TextMuted
                                    val unsignedAmount = formatters.formatCurrency(kotlin.math.abs(todayDiff), decimals = 2, isolateRtl = false)
                                    val unsignedPercent = formatters.formatPercent(kotlin.math.abs(todayPercent), decimals = 2, isolateRtl = false)

                                    Text(
                                        text = formatters.isolateLtrIfRtl("$arrow $unsignedAmount ($unsignedPercent)".trim()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = color,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text("—", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                }
                            }

                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))

                            // 2. Dynamic Change row: label + hint on the left, arrow + unsigned amount + unsigned % on the right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(uiState.periodLabelRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    if (changeHint.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = changeHint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                if (periodDiff != null && periodPercent != null) {
                                    val isPeriodUp = periodDiff > 0.001
                                    val isPeriodDown = periodDiff < -0.001
                                    val arrow = if (isPeriodUp) "▲" else if (isPeriodDown) "▼" else ""
                                    val color = if (isPeriodUp) AccentGreen else if (isPeriodDown) AccentRed else TextMuted
                                    val unsignedAmount = formatters.formatCurrency(kotlin.math.abs(periodDiff), decimals = 2, isolateRtl = false)
                                    val unsignedPercent = formatters.formatPercent(kotlin.math.abs(periodPercent), decimals = 2, isolateRtl = false)

                                    Text(
                                        text = formatters.isolateLtrIfRtl("$arrow $unsignedAmount ($unsignedPercent)".trim()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = color,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text("—", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                }
                            }

                            // Takeaway sentence below the change row
                            if (periodDiff != null && periodPercent != null) {
                                val isPeriodUp = periodDiff > 0.001
                                val isPeriodDown = periodDiff < -0.001
                                val arrow = if (isPeriodUp) "▲" else if (isPeriodDown) "▼" else ""
                                val color = if (isPeriodUp) AccentGreen else if (isPeriodDown) AccentRed else TextMuted
                                val unsignedAmount = formatters.formatCurrency(kotlin.math.abs(periodDiff), decimals = 2)
                                val unsignedPercent = formatters.formatNumber(kotlin.math.abs(periodPercent), minDecimals = 2, maxDecimals = 2, isolateRtl = false)
                                val takeawaySpan = stringResource(uiState.takeawaySpanRes)

                                val takeawaySentence = if (isPeriodUp) {
                                    stringResource(R.string.trend_summary_up, metalName, unsignedPercent, takeawaySpan, arrow, unsignedAmount)
                                } else if (isPeriodDown) {
                                    stringResource(R.string.trend_summary_down, metalName, unsignedPercent, takeawaySpan, arrow, unsignedAmount)
                                } else {
                                    stringResource(R.string.trend_summary_steady, metalName, takeawaySpan)
                                }

                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(color.copy(alpha = 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = takeawaySentence,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (!isPeriodUp && !isPeriodDown) TextSecondary else color,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))

                            // 3. Range labelled "Range (High − Low)" in neutral white with / g
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.range), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = formatters.formatRatePerUnit((maxPrice - minPrice).coerceAtLeast(0.0).toSafeBigDecimal(), unitG),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            PriceRangeBar(
                                low = minPrice,
                                high = maxPrice,
                                current = currentRate ?: chartPoints.lastOrNull()?.price ?: 0.0,
                                periodLabel = when (uiState.selectedPeriod) {
                                    Period.D7 -> stringResource(R.string.period_7_day)
                                    Period.D30 -> stringResource(R.string.period_30_day)
                                    Period.Y1 -> stringResource(R.string.period_1_year)
                                },
                                formatter = { price -> formatters.formatCurrency(price, decimals = 2) }
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))

                            // 4. Highest Rate (Neutral white with / g)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.highest_rate), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = formatters.formatRatePerUnit(maxPrice.toSafeBigDecimal(), unitG),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))

                            // 5. Lowest Rate (Neutral white with / g)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.lowest_rate), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = formatters.formatRatePerUnit(minPrice.toSafeBigDecimal(), unitG),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))

                            // 6. Average Price (Neutral white with / g)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.average_price), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = formatters.formatRatePerUnit(avgPrice.toSafeBigDecimal(), unitG),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                val tableBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f)

                // Header Item: top corners rounded, open bottom
                item(key = "rates_header") {
                    val ratesTitle = stringResource(
                        R.string.trends_rates_title_fmt,
                        stringResource(if (isGoldSelected) R.string.metal_gold else R.string.metal_silver),
                        stringResource(if (is1Y) R.string.weekly_rates else R.string.daily_rates)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .background(DarkSurface)
                            .drawBehind {
                                val stroke = 0.5.dp.toPx()
                                val r = 16.dp.toPx()
                                val w = size.width
                                val h = size.height
                                val path = Path().apply {
                                    moveTo(0f, h)
                                    lineTo(0f, r)
                                    quadraticTo(0f, 0f, r, 0f)
                                    lineTo(w - r, 0f)
                                    quadraticTo(w, 0f, w, r)
                                    lineTo(w, h)
                                }
                                drawPath(path, tableBorderColor, style = Stroke(width = stroke))
                            }
                            .padding(16.dp)
                    ) {
                        Text(
                            text = ratesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f))
                        Spacer(modifier = Modifier.height(10.dp))
                        // Column headers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.date_header),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = stringResource(R.string.close_rate_header),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1.3f),
                                textAlign = TextAlign.End
                            )
                            Text(
                                text = stringResource(R.string.change_header),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1.0f),
                                textAlign = TextAlign.End
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.04f))
                    }
                }

                // Individual Rate Rows
                itemsIndexed(
                    items = displayRatesList,
                    key = { idx, pt -> if (pt.dateKey.isNotBlank()) "rate_${pt.dateKey}" else "rate_idx_$idx" }
                ) { revIdx, pt ->
                    val origIdx = chronologicalList.size - 1 - revIdx
                    val prevPrice = if (origIdx > 0) chronologicalList.getOrNull(origIdx - 1)?.price else null
                    val diff = prevPrice?.let { pt.price - it }
                    val diffPercent = if (prevPrice != null && prevPrice > 0.0) {
                        ((pt.price - prevPrice) / prevPrice) * 100.0
                    } else null

                    val isCardBottom = !hasShowMore && (revIdx == displayRatesList.size - 1)

                    val rowModifier = if (isCardBottom) {
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                            .background(DarkSurface)
                            .drawBehind {
                                val stroke = 0.5.dp.toPx()
                                val r = 16.dp.toPx()
                                val w = size.width
                                val h = size.height
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(0f, h - r)
                                    quadraticTo(0f, h, r, h)
                                    lineTo(w - r, h)
                                    quadraticTo(w, h, w, h - r)
                                    lineTo(w, 0f)
                                }
                                drawPath(path, tableBorderColor, style = Stroke(width = stroke))
                            }
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .background(DarkSurface)
                            .drawBehind {
                                val stroke = 0.5.dp.toPx()
                                drawLine(tableBorderColor, Offset(0f, 0f), Offset(0f, size.height), stroke)
                                drawLine(tableBorderColor, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
                            }
                    }

                    Column(
                        modifier = rowModifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = if (isCardBottom) 12.dp else 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dateStr = formatters.formatDateMedium(pt.timestamp)
                            val todayWord = stringResource(R.string.today)
                            Text(
                                text = if (pt.isToday) stringResource(R.string.trends_today_date_fmt, todayWord, dateStr) else dateStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (pt.isToday) (if (isGoldSelected) GoldPrimary else SilverPrimary) else TextSecondary,
                                fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = formatters.formatRatePerUnit(pt.price.toSafeBigDecimal(), unitG),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1.3f),
                                textAlign = TextAlign.End
                            )
                            Box(
                                modifier = Modifier.weight(1.0f),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                if (diff != null && diffPercent != null) {
                                    val absPercentStr = formatters.formatPercent(
                                        kotlin.math.abs(diffPercent),
                                        decimals = 2,
                                        isolateRtl = false
                                    )
                                    when {
                                        diff > 0.001 -> Text(
                                            text = formatters.isolateLtrIfRtl("▲ +$absPercentStr"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AccentGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                        diff < -0.001 -> Text(
                                            text = formatters.isolateLtrIfRtl("▼ $absPercentStr"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AccentRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                        else -> Text(
                                            text = formatters.formatPercent(0.0, decimals = 2),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        if (!isCardBottom) {
                            HorizontalDivider(
                                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.02f) else Color.Black.copy(alpha = 0.03f)
                            )
                        }
                    }
                }

                // Show more button for 1Y weekly rates
                if (hasShowMore) {
                    item(key = "rates_show_more") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                                .background(DarkSurface)
                                .drawBehind {
                                    val stroke = 0.5.dp.toPx()
                                    val r = 16.dp.toPx()
                                    val w = size.width
                                    val h = size.height
                                    val path = Path().apply {
                                        moveTo(0f, 0f)
                                        lineTo(0f, h - r)
                                        quadraticTo(0f, h, r, h)
                                        lineTo(w - r, h)
                                        quadraticTo(w, h, w, h - r)
                                        lineTo(w, 0f)
                                    }
                                    drawPath(path, tableBorderColor, style = Stroke(width = stroke))
                                }
                        ) {
                            HorizontalDivider(
                                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.04f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAllWeeklyRows = true }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.show_more),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isGoldSelected) GoldPrimary else SilverPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.show_more),
                                        tint = if (isGoldSelected) GoldPrimary else SilverPrimary,
                                        modifier = Modifier.size(18.dp)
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

@Composable
private fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )
    val isDark = isSystemDarkThemeGlobal
    val baseColor = if (isDark) Color(0xFF1E1E1E) else Color(0xFFE5E5EA)
    val highlightColor = if (isDark) Color(0xFF2C2C2C) else Color(0xFFF2F2F7)

    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(translateAnim - 300f, translateAnim - 300f),
        end = Offset(translateAnim, translateAnim)
    )
}

@Composable
private fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    val shimmerBrush = rememberShimmerBrush()
    Box(
        modifier = modifier
            .clip(shape)
            .background(shimmerBrush)
    )
}

@Composable
private fun ChartCardSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(310.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = 0.5.dp,
                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    SkeletonBox(modifier = Modifier.size(width = 36.dp, height = 12.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    SkeletonBox(modifier = Modifier.size(width = 72.dp, height = 18.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SkeletonBox(modifier = Modifier.size(width = 54.dp, height = 12.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    SkeletonBox(modifier = Modifier.size(width = 90.dp, height = 22.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    SkeletonBox(modifier = Modifier.size(width = 36.dp, height = 12.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    SkeletonBox(modifier = Modifier.size(width = 72.dp, height = 18.dp))
                }
            }
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

@Composable
private fun MarketSummarySkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 0.5.dp,
                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SkeletonBox(modifier = Modifier.size(width = 160.dp, height = 20.dp))
            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))
            repeat(4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SkeletonBox(modifier = Modifier.size(width = 100.dp, height = 14.dp))
                    SkeletonBox(modifier = Modifier.size(width = 80.dp, height = 14.dp))
                }
                HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.02f) else Color.Black.copy(alpha = 0.03f))
            }
        }
    }
}

@Composable
private fun RatesTableSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 0.5.dp,
                color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.size(width = 140.dp, height = 20.dp))
            HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))
            repeat(5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SkeletonBox(modifier = Modifier.size(width = 90.dp, height = 14.dp))
                    SkeletonBox(modifier = Modifier.size(width = 80.dp, height = 14.dp))
                    SkeletonBox(modifier = Modifier.size(width = 60.dp, height = 14.dp))
                }
                HorizontalDivider(color = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.02f) else Color.Black.copy(alpha = 0.03f))
            }
        }
    }
}

@Composable
fun PeriodChipsRow(
    selectedRange: String,
    onSelectPeriod: (Period) -> Unit,
    isGoldSelected: Boolean,
    isPremium: Boolean,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val rangeOptions = listOf(
        Triple("7D", stringResource(R.string.range_7d), Period.D7),
        Triple("30D", stringResource(R.string.range_30d), Period.D30),
        Triple("1Y", stringResource(R.string.range_1y), Period.Y1)
    )
    val activeColor = if (isGoldSelected) GoldPrimary else SilverPrimary
    val cornerRadius = if (isCompact) 8.dp else 10.dp
    val textStyle = if (isCompact) {
        MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
    } else {
        MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    }
    val lockSize = if (isCompact) 10.dp else 12.dp
    val itemSpacing = if (isCompact) 6.dp else 8.dp

    Row(
        modifier = if (isCompact) modifier.fillMaxSize() else modifier.fillMaxWidth().heightIn(min = 38.dp),
        horizontalArrangement = Arrangement.spacedBy(itemSpacing)
    ) {
        rangeOptions.forEach { (rangeKey, rangeLabel, period) ->
            val isRangeSelected = selectedRange == rangeKey
            val isLocked = rangeKey == "1Y" && !isPremium

            Card(
                modifier = (if (isCompact) {
                    Modifier.weight(1f).fillMaxHeight()
                } else {
                    Modifier.weight(1f).heightIn(min = 38.dp)
                })
                    .clip(RoundedCornerShape(cornerRadius))
                    .clickable { onSelectPeriod(period) }
                    .border(
                        width = if (isRangeSelected) 1.dp else 0.dp,
                        color = if (isRangeSelected) activeColor else Color.Transparent,
                        shape = RoundedCornerShape(cornerRadius)
                    ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isRangeSelected) activeColor.copy(alpha = 0.15f) else DarkSurface
                )
            ) {
                Row(
                    modifier = if (isCompact) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp)
                    },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rangeLabel,
                        style = textStyle,
                        color = if (isRangeSelected) activeColor else TextSecondary,
                        maxLines = 1
                    )
                    if (isLocked) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.premium_feature),
                            tint = GoldPrimary,
                            modifier = Modifier.size(lockSize)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LowCurrentHighHeaderRow(
    minPrice: Double,
    maxPrice: Double,
    currentPrice: Double,
    unitG: String,
    isGold: Boolean,
    formatters: LocaleFormatters,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isGold) GoldPrimary else SilverPrimary

    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = stringResource(R.string.low).uppercase(formatters.baseLocale),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = formatters.formatRatePerUnit(minPrice.toSafeBigDecimal(), unitG),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AccentRed
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.current_rate).uppercase(formatters.baseLocale),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = formatters.formatRatePerUnit(currentPrice.toSafeBigDecimal(), unitG),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = lineColor
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.high).uppercase(formatters.baseLocale),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = formatters.formatRatePerUnit(maxPrice.toSafeBigDecimal(), unitG),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AccentGreen
                )
            }
        }
    }
}

