package com.goldsilver.livecalc.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.CurrencyNumberVisualTransformation
import com.goldsilver.livecalc.ui.components.HearRatesBottomSheet
import com.goldsilver.livecalc.ui.components.LocalRootBottomSheetHost
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import com.goldsilver.livecalc.ui.components.OldGoldExchangeIcon
import com.goldsilver.livecalc.ui.components.PurityConverterIcon
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.RootBottomSheetHostState
import com.goldsilver.livecalc.ui.components.RootBottomSheetOverlayHost
import com.goldsilver.livecalc.ui.components.ShareRatesBottomSheet
import com.goldsilver.livecalc.ui.components.SmartToolCategory
import com.goldsilver.livecalc.ui.components.SmartToolsCatalog
import com.goldsilver.livecalc.ui.components.SmartToolsSuiteGrid
import com.goldsilver.livecalc.ui.components.UnitRateScaleIcon
import com.goldsilver.livecalc.ui.components.WeightConverterIcon
import com.goldsilver.livecalc.ui.components.rememberPrewarmedTtsHolder
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.SilverPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.BullionToolsEngine
import com.goldsilver.livecalc.util.BullionWeightUnit
import com.goldsilver.livecalc.util.GoldKaratOption
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.RateScaleMetal
import com.goldsilver.livecalc.util.RateScaleUnitKind
import com.goldsilver.livecalc.util.ShareFormatter
import java.math.BigDecimal
import kotlinx.coroutines.launch

val TOOLS_COLLAPSE_RANGE_DP: Dp = 56.dp
private val ToolCardShape = RoundedCornerShape(18.dp)
private val ToolChipShape = RoundedCornerShape(10.dp)

private enum class QuickConverterType {
    WEIGHT,
    PURITY,
    OLD_GOLD,
    RATE_SCALE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(
    viewModel: GoldSilverViewModel,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomBarPadding: Dp = 80.dp
) {
    val latestRate by viewModel.latestRate.collectAsStateWithLifecycle()
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val shareHearGoldUnit by viewModel.shareHearGoldUnit.collectAsStateWithLifecycle()
    val shareHearSilverUnit by viewModel.shareHearSilverUnit.collectAsStateWithLifecycle()
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val tabReselectFlow = LocalTabReselectFlow.current
    val listState = rememberLazyListState()
    var showShareRatesSheet by rememberSaveable { mutableStateOf(false) }
    var showHearRatesSheet by rememberSaveable { mutableStateOf(false) }

    val prewarmedTts = rememberPrewarmedTtsHolder()
    val parentBottomSheetHost = LocalRootBottomSheetHost.current
    val fallbackBottomSheetHost = remember { RootBottomSheetHostState() }
    val activeBottomSheetHost = parentBottomSheetHost ?: fallbackBottomSheetHost

    val density = LocalDensity.current
    val collapseRangePx = with(density) { TOOLS_COLLAPSE_RANGE_DP.toPx() }
    var collapseOffset by rememberSaveable { mutableFloatStateOf(0f) }
    val collapseFraction by remember {
        derivedStateOf {
            if (collapseRangePx > 0f) (collapseOffset / collapseRangePx).coerceIn(0f, 1f) else 0f
        }
    }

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
            if (route == "tools") {
                collapseOffset = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    val gold24kSpot = displayPrices.gold24kPerGram
    val silver999Spot = displayPrices.silver999PerGram

    val coroutineScope = rememberCoroutineScope()
    var selectedCategoryName by rememberSaveable { mutableStateOf(SmartToolCategory.ALL.name) }
    val selectedCategory = remember(selectedCategoryName) {
        SmartToolCategory.entries.firstOrNull { it.name == selectedCategoryName } ?: SmartToolCategory.ALL
    }

    var activeConverter by rememberSaveable { mutableStateOf<QuickConverterType?>(null) }

    // Mini-Tool 1 state: Weight Converter
    var weightInput by rememberSaveable { mutableStateOf("10") }
    var weightUnitName by rememberSaveable { mutableStateOf(BullionWeightUnit.GRAM.name) }
    val selectedWeightUnit = remember(weightUnitName) {
        BullionWeightUnit.entries.firstOrNull { it.name == weightUnitName } ?: BullionWeightUnit.GRAM
    }
    val numericWeight = remember(weightInput) {
        MetalCalculator.parseDecimalInput(weightInput) ?: BigDecimal.ZERO
    }
    val weightResult = remember(numericWeight, selectedWeightUnit) {
        BullionToolsEngine.convertWeight(numericWeight, selectedWeightUnit)
    }

    // Mini-Tool 2 state: Purity Converter
    var purityWeightInput by rememberSaveable { mutableStateOf("10") }
    var sourceKaratName by rememberSaveable { mutableStateOf(GoldKaratOption.K22.name) }
    val selectedSourceKarat = remember(sourceKaratName) {
        GoldKaratOption.entries.firstOrNull { it.name == sourceKaratName } ?: GoldKaratOption.K22
    }
    val numericPurityWeight = remember(purityWeightInput) {
        MetalCalculator.parseDecimalInput(purityWeightInput) ?: BigDecimal.ZERO
    }
    val purityResult = remember(numericPurityWeight, selectedSourceKarat, gold24kSpot) {
        BullionToolsEngine.convertPurityValue(numericPurityWeight, selectedSourceKarat, gold24kSpot)
    }

    // Mini-Tool 3 state: Old Gold Exchange
    var oldGoldWeightInput by rememberSaveable { mutableStateOf("5") }
    var oldGoldDeductionInput by rememberSaveable { mutableStateOf("3") }
    var oldGoldKaratName by rememberSaveable { mutableStateOf(GoldKaratOption.K22.name) }
    val selectedOldGoldKarat = remember(oldGoldKaratName) {
        if (oldGoldKaratName == GoldKaratOption.K18.name) GoldKaratOption.K18 else GoldKaratOption.K22
    }
    val numericOldGoldWeight = remember(oldGoldWeightInput) {
        MetalCalculator.parseDecimalInput(oldGoldWeightInput) ?: BigDecimal.ZERO
    }
    val numericDeduction = remember(oldGoldDeductionInput) {
        MetalCalculator.parseDecimalInput(oldGoldDeductionInput) ?: BigDecimal.ZERO
    }
    val oldGoldResult = remember(numericOldGoldWeight, selectedOldGoldKarat, numericDeduction, gold24kSpot) {
        BullionToolsEngine.estimateOldGoldExchange(
            weightGrams = numericOldGoldWeight,
            purity = selectedOldGoldKarat,
            deductionPercent = numericDeduction,
            gold24kPerGram = gold24kSpot
        )
    }

    // Mini-Tool 4 state: Unit Rate Scale
    var scaleMetalName by rememberSaveable { mutableStateOf(RateScaleMetal.GOLD_24K.name) }
    val selectedScaleMetal = remember(scaleMetalName) {
        RateScaleMetal.entries.firstOrNull { it.name == scaleMetalName } ?: RateScaleMetal.GOLD_24K
    }
    val rateScaleEntries = remember(selectedScaleMetal, gold24kSpot, silver999Spot) {
        BullionToolsEngine.buildRateScale(selectedScaleMetal, gold24kSpot, silver999Spot)
    }

    // Executive matte-dark surface & accent palette (light-theme safe fallback)
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF111114) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1E2125) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF131318) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFF5C84C) else GoldPrimary
    val silverAccent = if (isSystemDarkThemeGlobal) Color(0xFFCBD5E1) else SilverPrimary
    val emeraldAccent = Color(0xFF10B981)
    val titleColor = if (isSystemDarkThemeGlobal) Color(0xFFFFFFFF) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val subtitleColor = if (isSystemDarkThemeGlobal) Color(0xFF8E8D96) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    val inputBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.10f)
    val selectedGoldBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)
    val selectedSilverBg = if (isSystemDarkThemeGlobal) Color(0xFF1F242D) else silverAccent.copy(alpha = 0.18f)

    val onDoneKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val unitG = stringResource(R.string.unit_short_g)
    val unitTola = stringResource(R.string.unit_short_tola)
    val unitBhari = stringResource(R.string.unit_short_bhari)
    val unitOz = stringResource(R.string.unit_short_oz)
    val selectedWeightShortUnit = when (selectedWeightUnit) {
        BullionWeightUnit.GRAM -> unitG
        BullionWeightUnit.TOLA -> unitTola
        BullionWeightUnit.BHARI -> unitBhari
        BullionWeightUnit.TROY_OUNCE -> unitOz
    }

    val weightPreview = if (selectedWeightUnit == BullionWeightUnit.TOLA) {
        stringResource(
            R.string.tools_weight_preview_fmt,
            formatters.formatWeight(numericWeight, unitTola, 0, 2),
            formatters.formatWeight(weightResult.grams, unitG, 0, 2)
        )
    } else {
        stringResource(
            R.string.tools_weight_preview_fmt,
            formatters.formatWeight(numericWeight, selectedWeightShortUnit, 0, 2),
            formatters.formatWeight(weightResult.tolas, unitTola, 3, 3)
        )
    }
    val purityPreview = stringResource(
        R.string.tools_purity_preview_fmt,
        selectedSourceKarat.code,
        formatters.formatCurrency(purityResult.spotMeltValue, decimals = 0)
    )
    val oldGoldPreview = stringResource(
        R.string.tools_old_gold_preview_fmt,
        formatters.formatWeight(numericOldGoldWeight, unitG, 0, 2),
        formatters.formatCurrency(oldGoldResult.estimatedExchangeValue, decimals = 0)
    )
    val perGramScalePrice = rateScaleEntries.firstOrNull()?.price ?: BigDecimal.ZERO
    val rateScalePreview = stringResource(
        R.string.tools_rate_scale_preview_fmt,
        selectedScaleMetal.purityCode,
        formatters.formatCurrency(perGramScalePrice, decimals = 0),
        unitG
    )

    fun openShareSheet() {
        val currentRate = latestRate
        if (currentRate == null) {
            Toast.makeText(
                context,
                context.getString(R.string.share_rates_loading),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val prices = displayPrices
        val ts = prices.timestampMillis.takeIf { it > 0L } ?: currentRate.timestamp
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
        val currentRate = latestRate
        if (currentRate == null) {
            Toast.makeText(
                context,
                context.getString(R.string.share_rates_loading),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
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

    LaunchedEffect(latestRate, showShareRatesSheet, showHearRatesSheet) {
        if (latestRate != null && !activeBottomSheetHost.isVisible) {
            when {
                showShareRatesSheet -> openShareSheet()
                showHearRatesSheet -> openHearSheet()
            }
        }
    }

    val toolsScaffoldContent: @Composable () -> Unit = {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection),
            containerColor = screenBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                val topPadding = lerp(16.dp, 10.dp, collapseFraction)
                val bottomPadding = lerp(12.dp, 10.dp, collapseFraction)
                val titleFontSize = (22f + (18f - 22f) * collapseFraction).sp
                val titleWeight = FontWeight.SemiBold
                val dividerBase = if (isSystemDarkThemeGlobal) Color.White else Color.Black
                val unselectedChipText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD8) else secondaryText
                val unselectedChipBorder = if (isSystemDarkThemeGlobal) {
                    Color.White.copy(alpha = 0.12f)
                } else {
                    Color.Black.copy(alpha = 0.12f)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(screenBg)
                        .statusBarsPadding()
                ) {
                    Text(
                        text = stringResource(R.string.smart_jewellery_tools_title),
                        color = titleColor,
                        fontSize = titleFontSize,
                        fontWeight = titleWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = topPadding,
                                bottom = bottomPadding
                            )
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(SmartToolCategory.entries, key = { it.name }) { category ->
                            val isSelected = category == selectedCategory
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSelected) goldAccent else cardSurface)
                                    .then(
                                        if (!isSelected) {
                                            Modifier.border(
                                                BorderStroke(1.dp, unselectedChipBorder),
                                                CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        selectedCategoryName = category.name
                                        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(0)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (category == SmartToolCategory.ALL) {
                                        stringResource(category.labelRes, SmartToolsCatalog.totalCount)
                                    } else {
                                        stringResource(category.labelRes)
                                    },
                                    color = if (isSelected) Color(0xFF111114) else unselectedChipText,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = dividerBase.copy(alpha = 0.08f * collapseFraction)
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = bottomBarPadding + 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section 1: SMART SUITES (Filtered 2x2 Grid with 36.dp Illustrations)
                item(key = "smart_suites_grid") {
                    AnimatedContent(
                        targetState = selectedCategory,
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        },
                        label = "toolsCategoryGrid"
                    ) { category ->
                        SmartToolsSuiteGrid(
                            cardSurface = cardSurface,
                            borderColor = subtleBorder,
                            titleColor = titleColor,
                            descriptionColor = subtitleColor,
                            sectionHeaderColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted,
                            selectedCategory = category,
                            gridSpacing = 10.dp,
                            onNavigate = onNavigate,
                            onShareRates = { openShareSheet() },
                            onHearRates = { openHearSheet() }
                        )
                    }
                }

                // Section 2: Quick converters (Matching Spacious 2x2 Grid + ModalBottomSheet)
                item(key = "quick_converters_section") {
                    val quickHeaderColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tools_quick_converters_title).uppercase(),
                            color = quickHeaderColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickConverterIllustratedTile(
                                title = stringResource(R.string.tools_tile_weight_title),
                                preview = weightPreview,
                                previewColor = goldAccent,
                                selected = activeConverter == QuickConverterType.WEIGHT,
                                cardSurface = cardSurface,
                                goldAccent = goldAccent,
                                titleColor = titleColor,
                                subtleBorder = subtleBorder,
                                onClick = { activeConverter = QuickConverterType.WEIGHT },
                                illustration = { WeightConverterIcon() },
                                modifier = Modifier.weight(1f)
                            )
                            QuickConverterIllustratedTile(
                                title = stringResource(R.string.tools_tile_purity_title),
                                preview = purityPreview,
                                previewColor = goldAccent,
                                selected = activeConverter == QuickConverterType.PURITY,
                                cardSurface = cardSurface,
                                goldAccent = goldAccent,
                                titleColor = titleColor,
                                subtleBorder = subtleBorder,
                                onClick = { activeConverter = QuickConverterType.PURITY },
                                illustration = { PurityConverterIcon() },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickConverterIllustratedTile(
                                title = stringResource(R.string.tools_tile_old_gold_title),
                                preview = oldGoldPreview,
                                previewColor = emeraldAccent,
                                selected = activeConverter == QuickConverterType.OLD_GOLD,
                                cardSurface = cardSurface,
                                goldAccent = goldAccent,
                                titleColor = titleColor,
                                subtleBorder = subtleBorder,
                                onClick = { activeConverter = QuickConverterType.OLD_GOLD },
                                illustration = { OldGoldExchangeIcon() },
                                modifier = Modifier.weight(1f)
                            )
                            QuickConverterIllustratedTile(
                                title = stringResource(R.string.tools_tile_rate_scale_title),
                                preview = rateScalePreview,
                                previewColor = silverAccent,
                                selected = activeConverter == QuickConverterType.RATE_SCALE,
                                cardSurface = cardSurface,
                                goldAccent = goldAccent,
                                titleColor = titleColor,
                                subtleBorder = subtleBorder,
                                onClick = { activeConverter = QuickConverterType.RATE_SCALE },
                                illustration = { UnitRateScaleIcon() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Shared In-App Rating Card
                item(key = "rate_prompt_card") {
                    RateAppPromptCard(
                        visible = !hasClickedRate,
                        onRateClick = {
                            RateAppHelper.openPlayStoreRating(context)
                            viewModel.markRateClicked()
                        },
                        bottomSpacing = 4.dp,
                        containerColor = cardSurface,
                        accentColor = goldAccent,
                        borderColor = goldAccent.copy(alpha = 0.25f),
                        titleColor = titleColor,
                        subtitleColor = subtitleColor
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
            toolsScaffoldContent()
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            toolsScaffoldContent()
        }
    }

    val openConverter = activeConverter
    if (openConverter != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF1F2125) else DarkSurface
        val sheetFieldSurface = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else recessedSurface
        val sheetGoldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
        val sheetSelectedGoldBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else sheetGoldAccent.copy(alpha = 0.16f)
        val sheetCloseBg = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
        val sheetCloseTint = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD8) else secondaryText
        val sheetDragColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.20f)
        val sheetBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.10f) else inputBorder

        val sheetTitle = when (openConverter) {
            QuickConverterType.WEIGHT -> stringResource(R.string.tools_tile_weight_title)
            QuickConverterType.PURITY -> stringResource(R.string.tools_tile_purity_title)
            QuickConverterType.OLD_GOLD -> stringResource(R.string.tools_tile_old_gold_title)
            QuickConverterType.RATE_SCALE -> stringResource(R.string.tools_tile_rate_scale_title)
        }
        val sheetSubtitle = when (openConverter) {
            QuickConverterType.WEIGHT -> stringResource(R.string.tools_weight_subtitle)
            QuickConverterType.PURITY -> stringResource(R.string.tools_purity_subtitle)
            QuickConverterType.OLD_GOLD -> stringResource(R.string.tools_old_gold_subtitle)
            QuickConverterType.RATE_SCALE -> stringResource(R.string.tools_rate_scale_subtitle)
        }
        val badgeBrush = Brush.verticalGradient(listOf(Color(0xFF2B2416), Color(0xFF1A1814)))
        val badgeBorderColor = Color(0x40D4AF37)

        val dismissConverterSheet: () -> Unit = {
            focusManager.clearFocus()
            keyboardController?.hide()
            coroutineScope.launch {
                try {
                    sheetState.hide()
                } finally {
                    activeConverter = null
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = {
                focusManager.clearFocus()
                activeConverter = null
            },
            sheetState = sheetState,
            containerColor = sheetContainerColor,
            scrimColor = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(sheetDragColor)
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeBrush)
                                .border(BorderStroke(1.dp, badgeBorderColor), RoundedCornerShape(12.dp))
                                .padding(7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when (openConverter) {
                                QuickConverterType.WEIGHT -> WeightConverterIcon(iconSize = 24.dp)
                                QuickConverterType.PURITY -> PurityConverterIcon(iconSize = 24.dp)
                                QuickConverterType.OLD_GOLD -> OldGoldExchangeIcon(iconSize = 24.dp)
                                QuickConverterType.RATE_SCALE -> UnitRateScaleIcon(iconSize = 24.dp)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = sheetTitle,
                                color = titleColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sheetSubtitle,
                                color = subtitleColor,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(sheetCloseBg)
                            .clickable(onClick = dismissConverterSheet),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_cd),
                            tint = sheetCloseTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when (openConverter) {
                    QuickConverterType.WEIGHT -> {
                        WeightConverterPanel(
                            weightInput = weightInput,
                            onWeightInputChanged = { weightInput = sanitizeToolsDecimal(it, maxDecimals = 4) },
                            selectedUnit = selectedWeightUnit,
                            onSelectUnit = { weightUnitName = it.name },
                            weightResult = weightResult,
                            formatters = formatters,
                            recessedSurface = sheetFieldSurface,
                            goldAccent = sheetGoldAccent,
                            silverAccent = silverAccent,
                            primaryText = titleColor,
                            secondaryText = secondaryText,
                            mutedText = subtitleColor,
                            subtleBorder = sheetBorderColor,
                            selectedGoldBg = sheetSelectedGoldBg,
                            onDoneKeyboard = onDoneKeyboard
                        )
                    }
                    QuickConverterType.PURITY -> {
                        PurityConverterPanel(
                            purityWeightInput = purityWeightInput,
                            onWeightInputChanged = { purityWeightInput = sanitizeToolsDecimal(it, maxDecimals = 3) },
                            selectedKarat = selectedSourceKarat,
                            onSelectKarat = { sourceKaratName = it.name },
                            purityResult = purityResult,
                            formatters = formatters,
                            recessedSurface = sheetFieldSurface,
                            goldAccent = sheetGoldAccent,
                            primaryText = titleColor,
                            secondaryText = secondaryText,
                            mutedText = subtitleColor,
                            subtleBorder = sheetBorderColor,
                            selectedGoldBg = sheetSelectedGoldBg,
                            onDoneKeyboard = onDoneKeyboard
                        )
                    }
                    QuickConverterType.OLD_GOLD -> {
                        OldGoldExchangePanel(
                            weightInput = oldGoldWeightInput,
                            onWeightChanged = { oldGoldWeightInput = sanitizeToolsDecimal(it, maxDecimals = 3) },
                            deductionInput = oldGoldDeductionInput,
                            onDeductionChanged = { oldGoldDeductionInput = sanitizeToolsDecimal(it, maxDecimals = 2) },
                            selectedKarat = selectedOldGoldKarat,
                            onSelectKarat = { oldGoldKaratName = it.name },
                            estimateResult = oldGoldResult,
                            formatters = formatters,
                            recessedSurface = sheetFieldSurface,
                            emeraldAccent = emeraldAccent,
                            primaryText = titleColor,
                            secondaryText = secondaryText,
                            mutedText = subtitleColor,
                            subtleBorder = sheetBorderColor,
                            onDoneKeyboard = onDoneKeyboard
                        )
                    }
                    QuickConverterType.RATE_SCALE -> {
                        RateScalePanel(
                            selectedScaleMetal = selectedScaleMetal,
                            onSelectScaleMetal = { scaleMetalName = it.name },
                            entries = rateScaleEntries,
                            formatters = formatters,
                            context = context,
                            recessedSurface = sheetFieldSurface,
                            goldAccent = sheetGoldAccent,
                            silverAccent = silverAccent,
                            primaryText = titleColor,
                            secondaryText = secondaryText,
                            subtleBorder = sheetBorderColor,
                            selectedGoldBg = sheetSelectedGoldBg,
                            selectedSilverBg = selectedSilverBg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickConverterIllustratedTile(
    title: String,
    preview: String,
    previewColor: Color,
    selected: Boolean,
    cardSurface: Color,
    goldAccent: Color,
    titleColor: Color,
    subtleBorder: Color,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 128.dp)
            .clip(ToolCardShape)
            .background(cardSurface)
            .border(
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) goldAccent else subtleBorder
                ),
                shape = ToolCardShape
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        illustration()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 18.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preview,
                color = previewColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeightConverterPanel(
    weightInput: String,
    onWeightInputChanged: (String) -> Unit,
    selectedUnit: BullionWeightUnit,
    onSelectUnit: (BullionWeightUnit) -> Unit,
    weightResult: com.goldsilver.livecalc.util.BullionWeightConversionResult,
    formatters: LocaleFormatters,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    selectedGoldBg: Color,
    onDoneKeyboard: () -> Unit
) {
    val unitG = stringResource(R.string.unit_short_g)
    val unitTola = stringResource(R.string.unit_short_tola)
    val unitBhari = stringResource(R.string.unit_short_bhari)
    val unitOz = stringResource(R.string.unit_short_oz)
    val selectedShortUnit = when (selectedUnit) {
        BullionWeightUnit.GRAM -> unitG
        BullionWeightUnit.TOLA -> unitTola
        BullionWeightUnit.BHARI -> unitBhari
        BullionWeightUnit.TROY_OUNCE -> unitOz
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.tools_weight_input_label),
            color = mutedText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
        ToolsNumericField(
            value = weightInput,
            onValueChange = onWeightInputChanged,
            placeholder = formatters.formatNumber(10.0, 0, 0),
            trailingUnit = selectedShortUnit,
            recessedSurface = recessedSurface,
            accent = goldAccent,
            textColor = if (isSystemDarkThemeGlobal) Color.White else primaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder,
            onDone = onDoneKeyboard
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BullionWeightOptionChip(
                    label = stringResource(R.string.tools_unit_gram_option),
                    selected = selectedUnit == BullionWeightUnit.GRAM,
                    selectedBg = selectedGoldBg,
                    accent = goldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectUnit(BullionWeightUnit.GRAM) },
                    modifier = Modifier.weight(1f)
                )
                BullionWeightOptionChip(
                    label = stringResource(R.string.tools_unit_tola_option),
                    selected = selectedUnit == BullionWeightUnit.TOLA,
                    selectedBg = selectedGoldBg,
                    accent = goldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectUnit(BullionWeightUnit.TOLA) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BullionWeightOptionChip(
                    label = stringResource(R.string.tools_unit_bhari_option),
                    selected = selectedUnit == BullionWeightUnit.BHARI,
                    selectedBg = selectedGoldBg,
                    accent = goldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectUnit(BullionWeightUnit.BHARI) },
                    modifier = Modifier.weight(1f)
                )
                BullionWeightOptionChip(
                    label = stringResource(R.string.tools_unit_troy_oz_option),
                    selected = selectedUnit == BullionWeightUnit.TROY_OUNCE,
                    selectedBg = selectedGoldBg,
                    accent = goldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectUnit(BullionWeightUnit.TROY_OUNCE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolsMetricTile(
                    label = stringResource(R.string.tools_unit_gram_short),
                    value = formatters.formatWeight(weightResult.grams, unitG, 2, 2),
                    accent = goldAccent,
                    recessedSurface = recessedSurface,
                    subtleBorder = subtleBorder,
                    mutedText = mutedText,
                    modifier = Modifier.weight(1f)
                )
                ToolsMetricTile(
                    label = stringResource(R.string.tools_unit_tola_short),
                    value = formatters.formatWeight(weightResult.tolas, unitTola, 4, 4),
                    accent = primaryText,
                    recessedSurface = recessedSurface,
                    subtleBorder = subtleBorder,
                    mutedText = mutedText,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolsMetricTile(
                    label = stringResource(R.string.tools_unit_bhari_short),
                    value = formatters.formatWeight(weightResult.bharis, unitBhari, 4, 4),
                    accent = primaryText,
                    recessedSurface = recessedSurface,
                    subtleBorder = subtleBorder,
                    mutedText = mutedText,
                    modifier = Modifier.weight(1f)
                )
                ToolsMetricTile(
                    label = stringResource(R.string.tools_unit_troy_oz_short),
                    value = formatters.formatWeight(weightResult.troyOunces, unitOz, 4, 4),
                    accent = silverAccent,
                    recessedSurface = recessedSurface,
                    subtleBorder = subtleBorder,
                    mutedText = mutedText,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PurityConverterPanel(
    purityWeightInput: String,
    onWeightInputChanged: (String) -> Unit,
    selectedKarat: GoldKaratOption,
    onSelectKarat: (GoldKaratOption) -> Unit,
    purityResult: com.goldsilver.livecalc.util.PurityKaratConversionResult,
    formatters: LocaleFormatters,
    recessedSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    selectedGoldBg: Color,
    onDoneKeyboard: () -> Unit
) {
    val unitG = stringResource(R.string.unit_short_g)
    val meltFormatted = formatters.formatCurrency(purityResult.spotMeltValue, decimals = 2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.tools_purity_weight_label),
            color = mutedText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
        ToolsNumericField(
            value = purityWeightInput,
            onValueChange = onWeightInputChanged,
            placeholder = formatters.formatNumber(10.0, 0, 0),
            trailingUnit = unitG,
            recessedSurface = recessedSurface,
            accent = goldAccent,
            textColor = if (isSystemDarkThemeGlobal) Color.White else primaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder,
            onDone = onDoneKeyboard
        )

        Text(
            text = stringResource(R.string.tools_purity_source_label),
            color = mutedText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoldKaratOption.entries.forEach { option ->
                BullionWeightOptionChip(
                    label = stringResource(
                        R.string.karat_fineness_chip_fmt,
                        option.code,
                        formatters.formatInteger(option.fineness.toLong(), isolateRtl = false)
                    ),
                    selected = selectedKarat == option,
                    selectedBg = selectedGoldBg,
                    accent = goldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectKarat(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ToolChipShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), ToolChipShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolsKeyValueRow(
                label = stringResource(R.string.tools_purity_pure_24k),
                value = formatters.formatWeight(purityResult.pure24kGrams, unitG, 3, 3),
                labelColor = mutedText,
                valueColor = primaryText
            )
            ToolsKeyValueRow(
                label = stringResource(R.string.tools_purity_eq_916),
                value = formatters.formatWeight(purityResult.equivalent916Grams, unitG, 3, 3),
                labelColor = mutedText,
                valueColor = primaryText
            )
            HorizontalDivider(color = subtleBorder, thickness = 1.dp)
            ToolsKeyValueRow(
                label = stringResource(R.string.tools_purity_melt_value),
                value = meltFormatted,
                labelColor = secondaryText,
                valueColor = goldAccent,
                bold = true
            )
        }
    }
}

@Composable
private fun OldGoldExchangePanel(
    weightInput: String,
    onWeightChanged: (String) -> Unit,
    deductionInput: String,
    onDeductionChanged: (String) -> Unit,
    selectedKarat: GoldKaratOption,
    onSelectKarat: (GoldKaratOption) -> Unit,
    estimateResult: com.goldsilver.livecalc.util.OldGoldEstimateResult,
    formatters: LocaleFormatters,
    recessedSurface: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onDoneKeyboard: () -> Unit
) {
    val unitG = stringResource(R.string.unit_short_g)
    val percentSign = stringResource(R.string.common_percent_sign)
    val exchangeFormatted = formatters.formatCurrency(estimateResult.estimatedExchangeValue, decimals = 2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.tools_old_gold_weight_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ToolsNumericField(
                    value = weightInput,
                    onValueChange = onWeightChanged,
                    placeholder = formatters.formatNumber(5.0, 0, 0),
                    trailingUnit = unitG,
                    recessedSurface = recessedSurface,
                    accent = emeraldAccent,
                    textColor = if (isSystemDarkThemeGlobal) Color.White else primaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onDone = onDoneKeyboard
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.tools_old_gold_deduction_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ToolsNumericField(
                    value = deductionInput,
                    onValueChange = onDeductionChanged,
                    placeholder = formatters.formatNumber(3.0, 0, 0),
                    trailingUnit = percentSign,
                    recessedSurface = recessedSurface,
                    accent = emeraldAccent,
                    textColor = if (isSystemDarkThemeGlobal) Color.White else primaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onDone = onDoneKeyboard
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(GoldKaratOption.K22, GoldKaratOption.K18).forEach { karat ->
                BullionWeightOptionChip(
                    label = stringResource(
                        R.string.karat_fineness_chip_fmt,
                        karat.code,
                        formatters.formatInteger(karat.fineness.toLong(), isolateRtl = false)
                    ),
                    selected = selectedKarat == karat,
                    selectedBg = emeraldAccent.copy(alpha = 0.16f),
                    accent = emeraldAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectKarat(karat) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ToolChipShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.25f)), ToolChipShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolsKeyValueRow(
                label = stringResource(R.string.tools_old_gold_net_weight),
                value = formatters.formatWeight(estimateResult.netPayableGrams, unitG, 2, 2),
                labelColor = mutedText,
                valueColor = primaryText
            )
            HorizontalDivider(color = subtleBorder, thickness = 1.dp)
            ToolsKeyValueRow(
                label = stringResource(R.string.tools_old_gold_exchange_value),
                value = exchangeFormatted,
                labelColor = secondaryText,
                valueColor = emeraldAccent,
                bold = true
            )
        }
    }
}

@Composable
private fun RateScalePanel(
    selectedScaleMetal: RateScaleMetal,
    onSelectScaleMetal: (RateScaleMetal) -> Unit,
    entries: List<com.goldsilver.livecalc.util.RateScaleEntry>,
    formatters: LocaleFormatters,
    context: Context,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    subtleBorder: Color,
    selectedGoldBg: Color,
    selectedSilverBg: Color
) {
    val gold24Label = stringResource(R.string.tools_rate_scale_gold_24k)
    val gold22Label = stringResource(R.string.tools_rate_scale_gold_22k)
    val silver999Label = stringResource(R.string.tools_rate_scale_silver_999)
    val activeMetalLabel = when (selectedScaleMetal) {
        RateScaleMetal.GOLD_24K -> gold24Label
        RateScaleMetal.GOLD_22K -> gold22Label
        RateScaleMetal.SILVER_999 -> silver999Label
    }
    val unit1gLabel = stringResource(R.string.tools_rate_scale_1g)
    val unit8gLabel = stringResource(R.string.tools_rate_scale_8g)
    val unit10gLabel = stringResource(R.string.tools_rate_scale_10g)
    val unit1TolaLabel = stringResource(R.string.tools_rate_scale_1_tola)
    val unit100gLabel = stringResource(R.string.tools_rate_scale_100g)
    val unit1kgLabel = stringResource(R.string.tools_rate_scale_1kg)

    val unitLabelFor: (RateScaleUnitKind) -> String = { kind ->
        when (kind) {
            RateScaleUnitKind.ONE_GRAM -> unit1gLabel
            RateScaleUnitKind.EIGHT_GRAMS_PAVAN -> unit8gLabel
            RateScaleUnitKind.TEN_GRAMS -> unit10gLabel
            RateScaleUnitKind.ONE_TOLA -> unit1TolaLabel
            RateScaleUnitKind.HUNDRED_GRAMS -> unit100gLabel
            RateScaleUnitKind.ONE_KG -> unit1kgLabel
        }
    }

    val isSilverScale = selectedScaleMetal == RateScaleMetal.SILVER_999
    val scaleAccent = if (isSilverScale) silverAccent else goldAccent

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RateScaleMetal.entries.forEach { metalOption ->
                val label = when (metalOption) {
                    RateScaleMetal.GOLD_24K -> gold24Label
                    RateScaleMetal.GOLD_22K -> gold22Label
                    RateScaleMetal.SILVER_999 -> silver999Label
                }
                val chipAccent = if (metalOption == RateScaleMetal.SILVER_999) silverAccent else goldAccent
                val chipBg = if (metalOption == RateScaleMetal.SILVER_999) selectedSilverBg else selectedGoldBg
                BullionWeightOptionChip(
                    label = label,
                    selected = selectedScaleMetal == metalOption,
                    selectedBg = chipBg,
                    accent = chipAccent,
                    unselectedBg = recessedSurface,
                    unselectedBorder = subtleBorder,
                    secondaryText = secondaryText,
                    onClick = { onSelectScaleMetal(metalOption) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ToolChipShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), ToolChipShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeMetalLabel,
                    color = scaleAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(scaleAccent.copy(alpha = 0.14f))
                        .border(BorderStroke(0.8.dp, scaleAccent.copy(alpha = 0.35f)), RoundedCornerShape(8.dp))
                        .clickable {
                            val text = buildString {
                                append(activeMetalLabel).append('\n')
                                entries.forEach { entry ->
                                    val formatted = formatters.formatCurrency(entry.price, decimals = 2)
                                    append(
                                        context.getString(
                                            R.string.tools_clipboard_rate_item_fmt,
                                            unitLabelFor(entry.kind),
                                            formatted
                                        )
                                    ).append('\n')
                                }
                            }.trimEnd()
                            copyToClipboard(context, activeMetalLabel, text)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.tools_rate_scale_copy_all),
                        tint = scaleAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.tools_rate_scale_copy_all),
                        color = scaleAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            HorizontalDivider(color = subtleBorder, thickness = 1.dp)

            entries.forEachIndexed { idx, entry ->
                val unitLabel = unitLabelFor(entry.kind)
                val formattedPrice = formatters.formatCurrency(entry.price, decimals = 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            copyToClipboard(
                                context,
                                "$activeMetalLabel $unitLabel",
                                context.getString(
                                    R.string.tools_clipboard_single_rate_fmt,
                                    activeMetalLabel,
                                    unitLabel,
                                    formattedPrice
                                )
                            )
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = unitLabel,
                        color = secondaryText,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = formattedPrice,
                        color = if (idx == 0) scaleAccent else primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolsNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    trailingUnit: String,
    recessedSurface: Color,
    accent: Color,
    textColor: Color,
    mutedText: Color,
    subtleBorder: Color,
    onDone: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val formatters = LocalLocaleFormatters.current
    val numberVisualTransformation = remember(formatters) { CurrencyNumberVisualTransformation(formatters) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(ToolChipShape)
            .background(recessedSurface)
            .border(
                BorderStroke(1.dp, if (isFocused) accent else subtleBorder),
                ToolChipShape
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = numberVisualTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                cursorBrush = SolidColor(accent),
                textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { isFocused = it.isFocused },
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = mutedText,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    innerTextField()
                }
            )
            Text(
                text = trailingUnit,
                color = mutedText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun BullionWeightOptionChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    accent: Color,
    unselectedBg: Color,
    unselectedBorder: Color,
    secondaryText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(ToolChipShape)
            .background(if (selected) selectedBg else unselectedBg)
            .border(
                BorderStroke(
                    width = if (selected) 1.2.dp else 1.dp,
                    color = if (selected) accent else unselectedBorder
                ),
                ToolChipShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else secondaryText,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToolsMetricTile(
    label: String,
    value: String,
    accent: Color,
    recessedSurface: Color,
    subtleBorder: Color,
    mutedText: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(ToolChipShape)
            .background(recessedSurface)
            .border(BorderStroke(1.dp, subtleBorder), ToolChipShape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = mutedText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToolsKeyValueRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = if (bold) 13.sp else 12.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = if (bold) 14.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(
        context,
        context.getString(R.string.tools_rate_scale_copied_toast),
        Toast.LENGTH_SHORT
    ).show()
}

private fun sanitizeToolsDecimal(raw: String, maxDecimals: Int = 3): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (decimals < maxDecimals) {
                        sb.append(ch)
                        decimals++
                    }
                } else {
                    sb.append(ch)
                }
            }
            ch == '.' && !seenDot -> {
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                seenDot = true
            }
        }
    }
    return sb.toString().take(12)
}
