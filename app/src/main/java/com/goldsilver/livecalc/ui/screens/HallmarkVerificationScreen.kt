package com.goldsilver.livecalc.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.IndiaSpecificBadge
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.ui.viewmodel.HallmarkViewModel
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

val HallmarkPrimary: Color
    get() = if (isSystemDarkThemeGlobal) Color(0xFF10B981) else Color(0xFF047857)

val HALLMARK_HEADER_MAX_COLLAPSE_DP: Dp = 56.dp

/**
 * Main Hallmark Guide Screen composable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HallmarkScreen(
    viewModel: HallmarkViewModel = viewModel(),
    goldSilverViewModel: GoldSilverViewModel? = null,
    onNavigateToCalculator: (isGold: Boolean, purity: String) -> Unit = { _, _ -> },
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBarPadding: Dp = 80.dp
) {
    val context = LocalContext.current
    val defaultRatedFlow = remember { MutableStateFlow(false) }
    val hasClickedRate by (goldSilverViewModel?.hasClickedRate ?: defaultRatedFlow).collectAsStateWithLifecycle()
    val tabReselectFlow = LocalTabReselectFlow.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current
    var measuredHeroLowerHeightPx by rememberSaveable { mutableIntStateOf(0) }
    val heroLowerExpandedDp = if (measuredHeroLowerHeightPx > 0) {
        with(density) { measuredHeroLowerHeightPx.toDp() }
    } else {
        156.dp
    }
    // Total pixel height reduced across collapseFraction 0f -> 1f:
    // TopBar (64->48 = 16dp) + Hero outer padding (8->0 + 12->8 = 12dp)
    // + Hero inner vertical padding (16->8 x2 = 16dp) + Band (64->32 = 32dp) + lower body
    val collapseRangePx = with(density) { (76.dp + heroLowerExpandedDp).toPx() }
    val currentCollapseRangePx by rememberUpdatedState(collapseRangePx)

    var collapseOffset by rememberSaveable { mutableFloatStateOf(0f) }
    val collapseFraction by remember {
        derivedStateOf {
            val range = currentCollapseRangePx
            if (range > 0f) (collapseOffset / range).coerceIn(0f, 1f) else 0f
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val range = currentCollapseRangePx
                if (delta < 0f) {
                    // Scrolling up (content moving up): collapse header first
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, range)
                    val consumed = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumed)
                }
                if (delta > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    // Scrolling down at the very top: expand header
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, range)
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
                val range = currentCollapseRangePx
                if (delta > 0f && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) {
                    // Unconsumed downward scroll delta when list has reached top expands the header
                    val prevOffset = collapseOffset
                    val newOffset = (prevOffset - delta).coerceIn(0f, range)
                    val consumedY = prevOffset - newOffset
                    collapseOffset = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val range = currentCollapseRangePx
                if (collapseOffset > 0f && collapseOffset < range) {
                    val target = when {
                        available.y < -300f -> range
                        available.y > 300f -> 0f
                        collapseOffset > range / 2f -> range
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
            if (route == "hallmark") {
                collapseOffset = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    // ── Main Screen ───────────────────────────────────────────────────────────
    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground)
            ) {
                val topBarHeight = lerp(64.dp, 48.dp, collapseFraction)
                val titleFontSize = (22f + (16f - 22f) * collapseFraction).sp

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
                            .padding(start = 6.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_back),
                                tint = HallmarkPrimary
                            )
                        }
                        Text(
                            text = stringResource(R.string.hallmark_verification_title),
                            color = HallmarkPrimary,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = titleFontSize),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (TaxConfig.forCurrency(LocalLocaleFormatters.current.currencyCode).showIndiaSpecificBadges) {
                            Spacer(modifier = Modifier.width(8.dp))
                            IndiaSpecificBadge()
                        }
                    }
                }

                // Pinned Collapsible Hero Overview Card
                HallmarkHeroOverviewCard(
                    collapseFraction = collapseFraction,
                    lowerExpandedDp = heroLowerExpandedDp,
                    onLowerBodyHeightChanged = { measuredPx ->
                        if (measuredPx > 0 && measuredPx != measuredHeroLowerHeightPx) {
                            measuredHeroLowerHeightPx = measuredPx
                        }
                    },
                    onCollapsedClick = {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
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
                    },
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = lerp(8.dp, 0.dp, collapseFraction),
                        bottom = lerp(12.dp, 8.dp, collapseFraction)
                    )
                )

                // Subtle bottom divider that appears smoothly when scrolled / collapsed
                val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                val showDivider = collapseFraction > 0.05f
                val animatedDividerColor by animateColorAsState(
                    targetValue = if (showDivider) dividerColor else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "hallmarkHeaderDividerColor"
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
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Section 1: "3 Mandatory Hallmark Signs" Card (Always Expanded) ─
            item {
                val subtleDividerColor = if (isSystemDarkThemeGlobal) {
                    Color.White.copy(alpha = 0.08f)
                } else {
                    Color.Black.copy(alpha = 0.08f)
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 0.5.dp,
                            color = HallmarkPrimary.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        // Card Header: Title + Emerald Mandatory Pill (no collapse toggle)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = HallmarkPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.hallmark_three_signs_title),
                                    color = TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .border(
                                        width = 0.5.dp,
                                        color = HallmarkPrimary.copy(alpha = 0.30f),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .background(HallmarkPrimary.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.hallmark_mandatory_caption),
                                    color = HallmarkPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HorizontalDivider(color = subtleDividerColor)

                        HallmarkSignRow(
                            stepNumber = 1,
                            title = stringResource(R.string.hallmark_mark_bis_logo),
                            description = stringResource(R.string.hallmark_mark_bis_logo_desc),
                            stampContent = { BisTriangleStampMark() }
                        )

                        HorizontalDivider(color = subtleDividerColor)

                        HallmarkSignRow(
                            stepNumber = 2,
                            title = stringResource(R.string.hallmark_mark_purity_grade),
                            description = stringResource(R.string.hallmark_mark_purity_grade_desc),
                            stampContent = {
                                Text(
                                    text = "22K916",
                                    color = Color(0xFF1A1404),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.2.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )

                        HorizontalDivider(color = subtleDividerColor)

                        HallmarkSignRow(
                            stepNumber = 3,
                            title = stringResource(R.string.hallmark_mark_huid),
                            description = stringResource(R.string.hallmark_mark_huid_desc),
                            stampContent = {
                                Text(
                                    text = "AB12CD",
                                    color = Color(0xFF1A1404),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            // ── Section 2: "What the numbers mean" Informational Gold Standards ─
            item {
                WhatTheNumbersMeanCard()
            }

            // ── Section 3: "How to Check HUID in BIS Care" (Always Expanded) ──
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HowToCheckHuidCard()

                    RateAppPromptCard(
                        visible = !hasClickedRate,
                        onRateClick = {
                            RateAppHelper.openPlayStoreRating(context)
                            goldSilverViewModel?.markRateClicked()
                        },
                        topSpacing = 14.dp,
                        containerColor = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface,
                        accentColor = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary,
                        borderColor = (if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary).copy(alpha = 0.25f),
                        titleColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary,
                        subtitleColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextSecondary
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HallmarkHeroOverviewCard(
    collapseFraction: Float,
    lowerExpandedDp: Dp,
    onLowerBodyHeightChanged: (Int) -> Unit,
    onCollapsedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedFraction = collapseFraction.coerceIn(0f, 1f)
    val cornerRadius = lerp(16.dp, 12.dp, clampedFraction)
    val cardShape = RoundedCornerShape(cornerRadius)
    val innerVerticalPad = lerp(16.dp, 8.dp, clampedFraction)
    val topRegionHeight = lerp(64.dp, 32.dp, clampedFraction)

    val expandedBandAlpha = (1f - (clampedFraction / 0.55f)).coerceIn(0f, 1f)
    val compactBarAlpha = ((clampedFraction - 0.45f) / 0.55f).coerceIn(0f, 1f)
    val lowerBodyAlpha = (1f - (clampedFraction / 0.70f)).coerceIn(0f, 1f)
    val lowerBodyHeight = lerp(lowerExpandedDp, 0.dp, clampedFraction)

    val cardBackgroundBrush = remember(isSystemDarkThemeGlobal) {
        if (isSystemDarkThemeGlobal) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF262218),
                    Color(0xFF1C1B20)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFAF5E6),
                    DarkSurface
                )
            )
        }
    }
    val cardBorderColor = if (isSystemDarkThemeGlobal) {
        Color(0xFFE5C158).copy(alpha = 0.22f)
    } else {
        Color(0xFFC89D28).copy(alpha = 0.30f)
    }
    val headlineColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val emeraldTick = if (isSystemDarkThemeGlobal) Color(0xFF10B981) else HallmarkPrimary
    val goldTick = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val pointerLabelColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary

    val tipBgColor = if (isSystemDarkThemeGlobal) Color(0xFF141418) else DarkBackground
    val tipBorderColor = if (isSystemDarkThemeGlobal) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val tipTextColor = if (isSystemDarkThemeGlobal) Color(0xFFC8C7CE) else TextSecondary
    val tipIconTint = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(
                if (clampedFraction > 0.75f) {
                    Modifier.clickable { onCollapsedClick() }
                } else {
                    Modifier
                }
            ),
        shape = cardShape,
        border = BorderStroke(1.dp, cardBorderColor),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBackgroundBrush)
                .padding(horizontal = 16.dp, vertical = innerVerticalPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Region: Morphs smoothly between the 64dp gold assay band and the compact 32dp single-row summary
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topRegionHeight),
                contentAlignment = Alignment.Center
            ) {
                if (expandedBandAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = expandedBandAlpha }
                    ) {
                        HallmarkHeroAssayBand()
                    }
                }

                if (compactBarAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = compactBarAlpha }
                    ) {
                        HallmarkCompactAssayBar(
                            headlineColor = headlineColor,
                            emeraldDotColor = emeraldTick
                        )
                    }
                }
            }

            // Collapsible Lower Region: Pointer labels + Buyer Headline + Loupe Tip Box
            if (clampedFraction < 1f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (clampedFraction == 0f) {
                                Modifier.wrapContentHeight()
                            } else {
                                Modifier.height(lowerBodyHeight)
                            }
                        )
                        .graphicsLayer {
                            alpha = lowerBodyAlpha
                            clip = clampedFraction > 0f
                        }
                        .onSizeChanged { size ->
                            if (clampedFraction == 0f && size.height > 0) {
                                onLowerBodyHeightChanged(size.height)
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(7.dp))

                        // Three upward pointer ticks connecting each compartment to its label
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            AssayPointerLabel(
                                label = stringResource(R.string.hallmark_hero_label_bis_mark),
                                tickColor = emeraldTick,
                                labelColor = pointerLabelColor,
                                modifier = Modifier.weight(1f)
                            )
                            AssayPointerLabel(
                                label = stringResource(R.string.hallmark_hero_label_purity),
                                tickColor = goldTick,
                                labelColor = goldTick,
                                modifier = Modifier.weight(1f)
                            )
                            AssayPointerLabel(
                                label = stringResource(R.string.hallmark_hero_label_huid),
                                tickColor = emeraldTick,
                                labelColor = pointerLabelColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.hallmark_hero_headline),
                            color = headlineColor,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Recessed inspection tip box moved from 3 Mandatory Signs card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    border = BorderStroke(1.dp, tipBorderColor),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .background(tipBgColor)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = tipIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.hallmark_loupe_tip),
                                color = tipTextColor,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HallmarkHeroAssayBand(
    modifier: Modifier = Modifier
) {
    val illustrationCd = stringResource(R.string.hallmark_hero_illustration_cd)
    val stripBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFB88E26),
                Color(0xFFF2D675),
                Color(0xFFC89D28)
            )
        )
    }
    val stripSheenBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.08f)
            )
        )
    }
    val stripBevelBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF6D1).copy(alpha = 0.55f),
                Color(0xFF8C6916).copy(alpha = 0.45f)
            )
        )
    }
    val engravedColor = Color(0xFF18150E)
    val dividerColor = engravedColor.copy(alpha = 0.22f)

    // Horizontal brushed gold jewellery band / assay strip
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(stripBrush)
            .background(stripSheenBrush)
            .border(
                width = 1.dp,
                brush = stripBevelBrush,
                shape = RoundedCornerShape(12.dp)
            )
            .semantics(mergeDescendants = true) { contentDescription = illustrationCd }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left compartment: Triangular BIS standard mark
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                BisTriangleBandSymbol(engravedColor = engravedColor)
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 12.dp)
                    .background(dividerColor)
            )

            // Center compartment: 22K916 purity mark
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "22K916",
                    color = engravedColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(vertical = 12.dp)
                    .background(dividerColor)
            )

            // Right compartment: AB12CD monospace HUID code
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "AB12CD",
                    color = engravedColor,
                    fontSize = 13.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun HallmarkCompactAssayBar(
    headlineColor: Color,
    emeraldDotColor: Color,
    modifier: Modifier = Modifier
) {
    val pillBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFF2D675),
                Color(0xFFC89D28)
            )
        )
    }
    val pillBorderColor = Color(0xFFFFF6D1).copy(alpha = 0.50f)
    val engravedColor = Color(0xFF18150E)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.hallmark_compact_three_marks),
                color = headlineColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(emeraldDotColor)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Mini Pill 1: BIS Triangle + "BIS"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pillBrush)
                    .border(0.75.dp, pillBorderColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 9.dp, height = 7.dp)) {
                    val w = size.width
                    val h = size.height
                    val strokePx = 1.25.dp.toPx()
                    val tri = Path().apply {
                        moveTo(w / 2f, strokePx * 0.5f)
                        lineTo(w - strokePx * 0.5f, h - strokePx * 0.4f)
                        lineTo(strokePx * 0.5f, h - strokePx * 0.4f)
                        close()
                    }
                    drawPath(
                        path = tri,
                        color = engravedColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                Text(
                    text = "BIS",
                    color = engravedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Mini Pill 2: 22K916
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pillBrush)
                    .border(0.75.dp, pillBorderColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "22K916",
                    color = engravedColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Mini Pill 3: AB12CD
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pillBrush)
                    .border(0.75.dp, pillBorderColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "AB12CD",
                    color = engravedColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun BisTriangleBandSymbol(
    engravedColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 24.dp, height = 16.dp)) {
            val w = size.width
            val h = size.height
            val strokePx = 1.9.dp.toPx()
            val outerTriangle = Path().apply {
                moveTo(w / 2f, strokePx * 0.65f)
                lineTo(w - strokePx * 0.85f, h - strokePx * 0.55f)
                lineTo(strokePx * 0.85f, h - strokePx * 0.55f)
                close()
            }
            drawPath(
                path = outerTriangle,
                color = engravedColor,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            val innerChevron = Path().apply {
                moveTo(w * 0.30f, h * 0.74f)
                lineTo(w / 2f, h * 0.40f)
                lineTo(w * 0.70f, h * 0.74f)
            }
            drawPath(
                path = innerChevron,
                color = engravedColor,
                style = Stroke(
                    width = 1.3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = "BIS",
            color = engravedColor,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun AssayPointerLabel(
    label: String,
    tickColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 10.dp, height = 6.dp)) {
            val w = size.width
            val h = size.height
            val pointer = Path().apply {
                moveTo(w / 2f, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = pointer, color = tickColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

private data class GoldAssayStandard(
    val karat: String,
    val fineness: String,
    val purityFraction: Float,
    val percentLabel: String,
    val usageCaption: String,
    val isFeatured: Boolean = false
)

@Composable
private fun WhatTheNumbersMeanCard(
    modifier: Modifier = Modifier
) {
    val cardBgColor = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val cardBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val titleColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val subtitleColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    val footnoteColor = if (isSystemDarkThemeGlobal) Color(0xFF8E8D94) else TextMuted

    val assayStandards = listOf(
        GoldAssayStandard(
            karat = "24K",
            fineness = "999",
            purityFraction = 0.999f,
            percentLabel = "99.9%",
            usageCaption = stringResource(R.string.hallmark_24k_usage)
        ),
        GoldAssayStandard(
            karat = "22K",
            fineness = "916",
            purityFraction = 0.916f,
            percentLabel = "91.6%",
            usageCaption = stringResource(R.string.hallmark_22k_usage),
            isFeatured = true
        ),
        GoldAssayStandard(
            karat = "18K",
            fineness = "750",
            purityFraction = 0.750f,
            percentLabel = "75.0%",
            usageCaption = stringResource(R.string.hallmark_18k_usage)
        ),
        GoldAssayStandard(
            karat = "14K",
            fineness = "585",
            purityFraction = 0.585f,
            percentLabel = "58.5%",
            usageCaption = stringResource(R.string.hallmark_14k_usage)
        )
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 0.5.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.hallmark_numbers_title),
                    color = titleColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.hallmark_numbers_subtitle),
                    color = subtitleColor,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                assayStandards.forEach { standard ->
                    GoldAssayStandardRow(standard = standard)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalDivider(color = dividerColor)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.hallmark_fineness_footnote),
                color = footnoteColor,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun GoldAssayStandardRow(
    standard: GoldAssayStandard,
    modifier: Modifier = Modifier
) {
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val stampSurface = if (isSystemDarkThemeGlobal) Color(0xFF141418) else DarkSurfaceElevated
    val finenessColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val captionColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val trackColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.08f)
    val barGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFC89D28),
                Color(0xFFF2D675)
            )
        )
    }

    val rowModifier = if (standard.isFeatured) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                border = BorderStroke(1.dp, Color(0xFFE5C158).copy(alpha = 0.28f)),
                shape = RoundedCornerShape(12.dp)
            )
            .background(Color(0xFFE5C158).copy(alpha = 0.09f))
            .padding(12.dp)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    }

    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Stamp Pill (84.dp wide)
        Box(
            modifier = Modifier
                .width(84.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    border = BorderStroke(0.75.dp, Color(0xFFE5C158).copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(8.dp)
                )
                .background(stampSurface)
                .padding(horizontal = 6.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = goldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(standard.karat)
                    }
                    withStyle(
                        SpanStyle(
                            color = finenessColor,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(" · ${standard.fineness}")
                    }
                },
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
        }

        // Right Column: Usage Caption + Exact % + Gradient Bar
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (standard.isFeatured) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .border(
                                width = 0.5.dp,
                                color = Color(0xFFE5C158).copy(alpha = 0.32f),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .background(Color(0xFFE5C158).copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hallmark_most_common_badge),
                            color = goldAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = standard.percentLabel,
                        color = goldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                Text(
                    text = standard.usageCaption,
                    color = captionColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = standard.usageCaption,
                        color = captionColor,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = standard.percentLabel,
                        color = goldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Sleek 5.dp rounded progress track with gold gradient fill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(trackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(standard.purityFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(barGradient)
                )
            }
        }
    }
}

private data class BisVerificationStep(
    val number: Int,
    val title: String,
    val detail: String,
    val isCompletionNode: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HowToCheckHuidCard(
    modifier: Modifier = Modifier
) {
    val cardBgColor = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val cardBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val titleColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val subtitleColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    val emeraldAccent = if (isSystemDarkThemeGlobal) Color(0xFF10B981) else HallmarkPrimary

    val steps = listOf(
        BisVerificationStep(
            number = 1,
            title = stringResource(R.string.bis_check_step_1_title),
            detail = stringResource(R.string.bis_check_step_1)
        ),
        BisVerificationStep(
            number = 2,
            title = stringResource(R.string.bis_check_step_2_title),
            detail = stringResource(R.string.bis_check_step_2)
        ),
        BisVerificationStep(
            number = 3,
            title = stringResource(R.string.bis_check_step_3_title),
            detail = stringResource(R.string.bis_check_step_3)
        ),
        BisVerificationStep(
            number = 4,
            title = stringResource(R.string.bis_check_step_4_title),
            detail = stringResource(R.string.bis_check_step_4),
            isCompletionNode = true
        )
    )

    val checklistItems = listOf(
        stringResource(R.string.invoice_item_net_weight),
        stringResource(R.string.invoice_item_purity_grade),
        stringResource(R.string.invoice_item_huid_code),
        stringResource(R.string.invoice_item_making_charges),
        stringResource(R.string.invoice_item_gst)
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 0.5.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Section Header: Emerald Shield/Check Icon + Title + Subtitle (no collapse toggle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(emeraldAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = emeraldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.hallmark_how_to_check_title),
                        color = titleColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.hallmark_how_to_check_subtitle),
                        color = subtitleColor,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = dividerColor)
            Spacer(modifier = Modifier.height(16.dp))

            // Connected Vertical Progress Stepper (1 -> 2 -> 3 -> 4)
            steps.forEach { step ->
                BisStepperRow(
                    step = step,
                    emeraldAccent = emeraldAccent
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Buyer's GST Invoice Checklist Callout Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(Color(0xFF10B981).copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = emeraldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.invoice_checklist_title),
                        color = emeraldAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    checklistItems.forEach { itemLabel ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 0.5.dp,
                                    color = Color(0xFF10B981).copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .background(
                                    if (isSystemDarkThemeGlobal)
                                        Color(0xFF131316).copy(alpha = 0.65f)
                                    else
                                        Color.White.copy(alpha = 0.70f)
                                )
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = emeraldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = itemLabel,
                                color = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BisStepperRow(
    step: BisVerificationStep,
    emeraldAccent: Color,
    modifier: Modifier = Modifier
) {
    val stepTitleColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val stepDetailColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val connectorBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF10B981),
                Color(0xFFE5C158)
            )
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Stepper Track (aligned center across 1 -> 2 -> 3 -> 4)
        Column(
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (step.isCompletionNode) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF071A12),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.dp,
                            color = emeraldAccent.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .background(emeraldAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${step.number}",
                        color = emeraldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                    )
                }

                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(connectorBrush)
                )
            }
        }

        // Right Step Text Column
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    top = 2.dp,
                    bottom = if (step.isCompletionNode) 0.dp else 18.dp
                ),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = step.title,
                color = stepTitleColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = step.detail,
                color = stepDetailColor,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Compatibility wrapper for callers expecting HallmarkVerificationScreen.
 */
@Composable
fun HallmarkVerificationScreen(
    viewModel: GoldSilverViewModel? = null,
    hallmarkViewModel: HallmarkViewModel = viewModel(),
    onBack: (() -> Unit)? = null,
    onNavigate: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) = HallmarkScreen(
    viewModel = hallmarkViewModel,
    goldSilverViewModel = viewModel,
    onNavigateToCalculator = { isGold, purity ->
        val route = if (isGold) "gold_calc?purity=$purity" else "silver_calc?purity=$purity"
        onNavigate?.invoke(route)
    },
    modifier = modifier
)

@Composable
private fun HallmarkGoldStampBadge(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val goldStampBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFE5C158),
                Color(0xFFCFA33B),
                Color(0xFFB8922E)
            )
        )
    }
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(goldStampBrush)
            .border(
                width = 0.75.dp,
                color = Color(0xFFF6DF96).copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun BisTriangleStampMark() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 22.dp, height = 15.dp)) {
            val w = size.width
            val h = size.height
            val strokePx = 1.7.dp.toPx()
            val outerTriangle = Path().apply {
                moveTo(w / 2f, strokePx * 0.7f)
                lineTo(w - strokePx, h - strokePx * 0.6f)
                lineTo(strokePx, h - strokePx * 0.6f)
                close()
            }
            drawPath(
                path = outerTriangle,
                color = Color(0xFF1A1404),
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            val innerChevron = Path().apply {
                moveTo(w * 0.30f, h * 0.74f)
                lineTo(w / 2f, h * 0.40f)
                lineTo(w * 0.70f, h * 0.74f)
            }
            drawPath(
                path = innerChevron,
                color = Color(0xFF1A1404),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = "BIS",
            color = Color(0xFF1A1404),
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun HallmarkSignRow(
    stepNumber: Int,
    title: String,
    description: String,
    stampContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    val descriptionColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        HallmarkGoldStampBadge(content = stampContent)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HallmarkPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$stepNumber",
                        color = HallmarkPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = description,
                color = descriptionColor,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
