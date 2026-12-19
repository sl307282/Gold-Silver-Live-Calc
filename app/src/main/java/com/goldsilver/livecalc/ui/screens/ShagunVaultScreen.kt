package com.goldsilver.livecalc.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import java.util.Locale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.ui.components.AmountInput
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.rememberAmountTransformation
import com.goldsilver.livecalc.ui.components.AmountTextField
import com.goldsilver.livecalc.ui.components.forAmountInput
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.IndiaSpecificBadge
import com.goldsilver.livecalc.ui.components.RateAppPromptCard
import com.goldsilver.livecalc.ui.components.taxBreakdownLabel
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
import com.goldsilver.livecalc.util.CurrencyPresets
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.MetalCalculator
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.ShagunItem
import com.goldsilver.livecalc.util.ShagunItemResult
import com.goldsilver.livecalc.util.ShagunPlan
import com.goldsilver.livecalc.util.ShagunPlanSummary
import com.goldsilver.livecalc.util.ShagunPresetCategory
import com.goldsilver.livecalc.util.ShagunPurity
import com.goldsilver.livecalc.util.ShagunVaultEngine
import com.goldsilver.livecalc.util.ShareFormatter
import com.goldsilver.livecalc.util.TaxConfig
import kotlinx.coroutines.yield
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import kotlin.math.roundToLong

private val VaultCardShape = RoundedCornerShape(16.dp)
private val VaultButtonShape = RoundedCornerShape(12.dp)
private val VaultFieldShape = RoundedCornerShape(12.dp)
private val VaultChipShape = RoundedCornerShape(10.dp)
private val VaultPillShape = RoundedCornerShape(50)
private val VaultSegmentShape = RoundedCornerShape(8.dp)

@Composable
fun ShagunVaultScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vaultState by viewModel.shagunVaultState.collectAsStateWithLifecycle()
    val planSummary by viewModel.shagunPlanSummary.collectAsStateWithLifecycle()
    val displayPrices by viewModel.displayPrices.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val currencyPresets = remember(currency) { CurrencyPresets.forCurrency(currency) }
    val hasClickedRate by viewModel.hasClickedRate.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val activePlan = remember(vaultState) {
        vaultState.plans.firstOrNull { it.id == vaultState.activePlanId } ?: vaultState.plans.first()
    }

    val displayedItems = remember(activePlan, context) {
        activePlan.items.map { it.copy(name = displayItemName(context, it.id, it.name)) }
    }

    // Transient UI states (dialogs, per-item manual rate edit trigger)
    var showNewPlanDialog by remember { mutableStateOf(false) }
    var renamePlanTarget by remember { mutableStateOf<ShagunPlan?>(null) }
    var oldGoldExpanded by rememberSaveable(activePlan.id) {
        mutableStateOf(activePlan.oldGold.enabled)
    }
    var rateEditItemIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var rateFocusTriggers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Palette honoring Night dark (#131316 / #1C1B20 / #E5C158 / #10B981 / #CBD5E1) and light themes
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF131316) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val silverAccent = if (isSystemDarkThemeGlobal) Color(0xFFCBD5E1) else SilverPrimary
    val emeraldAccent = Color(0xFF10B981)
    val redAlert = Color(0xFFEF4444)
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val currencySymbol = formatters.currencySymbol.trim()

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 110f).coerceIn(0f, 1f)
        }
    }

    val onDoneKeyboard: () -> Unit = remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val updateItem: (String, (ShagunItem) -> ShagunItem) -> Unit = remember(viewModel) {
        { itemId, transform ->
            viewModel.updateActiveShagunPlan { plan ->
                plan.copy(items = plan.items.map { item -> if (item.id == itemId) transform(item) else item })
            }
        }
    }

    val removeItem: (String) -> Unit = remember(viewModel) {
        { itemId ->
            viewModel.updateActiveShagunPlan { plan ->
                plan.copy(items = plan.items.filterNot { it.id == itemId })
            }
            rateEditItemIds = rateEditItemIds - itemId
        }
    }

    val activateRateEdit: (String) -> Unit = remember {
        { itemId ->
            rateEditItemIds = rateEditItemIds + itemId
            rateFocusTriggers = rateFocusTriggers + (itemId to ((rateFocusTriggers[itemId] ?: 0) + 1))
        }
    }

    val resetItemLiveRate: (String) -> Unit = remember(viewModel, onDoneKeyboard) {
        { itemId ->
            updateItem(itemId) { it.copy(rateOverrideInput = null) }
            rateEditItemIds = rateEditItemIds - itemId
            onDoneKeyboard()
        }
    }

    val fillRemainingItem: (ShagunItem) -> Unit = remember(viewModel, context) {
        { item ->
            val currentSummary = viewModel.shagunPlanSummary.value
            val prices = viewModel.displayPrices.value
            val curr = viewModel.currency.value
            val cfg = TaxConfig.forCurrency(curr)
            val huidPerPc = CurrencyPresets.forCurrency(curr).defaultHuidPerPiece
            val solved = ShagunVaultEngine.solveAutoFitWeightPerPiece(
                item = item,
                remainingBudget = currentSummary.remainingBudget,
                gold24kPerGram = prices.gold24kPerGram,
                silver999PerGram = prices.silver999PerGram,
                taxPercent = cfg.defaultPercent
            )
            if (solved != null) {
                updateItem(item.id) {
                    it.copy(weightPerPieceInput = solved.setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString())
                }
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.shagun_fill_remaining_no_budget),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val shagunFormatters = LocalLocaleFormatters.current
    val handleShareResult: () -> Unit = remember(viewModel, context, currency, shagunFormatters, onDoneKeyboard) {
        {
            val currentSummary = viewModel.shagunPlanSummary.value
            if (currentSummary.itemResults.isEmpty()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.shagun_export_empty_toast),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                onDoneKeyboard()
                val shareText = ShareFormatter.buildShagunPlanShareText(
                    context = context,
                    summary = currentSummary.copy(
                        planName = displayPlanName(context, currentSummary.planId, currentSummary.planName),
                        itemResults = currentSummary.itemResults.map {
                            it.copy(name = displayItemName(context, it.itemId, it.name))
                        }
                    ),
                    currency = currency,
                    formatters = shagunFormatters
                )
                ShareUtils.shareText(
                    context = context,
                    text = shareText,
                    title = context.getString(R.string.share_calculation_via)
                )
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            val hairlineColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else subtleBorder
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val titleOrigin = remember(isRtl) { TransformOrigin(if (isRtl) 1f else 0f, 0.5f) }
            val backOrigin = remember { TransformOrigin(0.5f, 0.5f) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .padding(start = 6.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.08f * f
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = backOrigin
                            }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = primaryText
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp)
                            .graphicsLayer {
                                val f = collapseFraction
                                val scale = 1f - 0.10f * f
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = titleOrigin
                            }
                    ) {
                        Text(
                            text = stringResource(R.string.title_shagun_vault),
                            color = primaryText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.subtitle_shagun_vault_header),
                            color = mutedText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .graphicsLayer { alpha = collapseFraction }
                        .background(hairlineColor)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Offline Saved Occasion Plan Switcher Row
            item(key = "plan_switcher") {
                ShagunPlanSwitcherRow(
                    plans = vaultState.plans,
                    activePlanId = activePlan.id,
                    canDeletePlans = vaultState.plans.size > 1,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onSelectPlan = { planId ->
                        onDoneKeyboard()
                        viewModel.selectShagunPlan(planId)
                    },
                    onRenamePlan = { plan -> renamePlanTarget = plan },
                    onDeletePlan = { planId -> viewModel.deleteShagunPlan(planId) },
                    onNewPlan = { showNewPlanDialog = true }
                )
            }

            // 2. Persistent Top Budget & Rate Summary Card (with Old Gold Exchange Offset)
            item(key = "budget_summary") {
                ShagunBudgetSummaryCard(
                    plan = activePlan,
                    summary = planSummary,
                    oldGoldExpanded = oldGoldExpanded,
                    currency = currency,
                    currencySymbol = currencySymbol,
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    silverAccent = silverAccent,
                    emeraldAccent = emeraldAccent,
                    redAlert = redAlert,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onTargetBudgetChanged = { sanitized ->
                        viewModel.updateActiveShagunPlan { it.copy(targetBudgetInput = sanitized) }
                    },
                    onQuickAddBudget = { delta ->
                        val current = (MetalCalculator.parseDecimalInput(activePlan.targetBudgetInput)?.toLong() ?: 0L)
                            .coerceAtLeast(0L)
                        val updated = (current + delta).coerceAtMost(999_999_999L)
                        viewModel.updateActiveShagunPlan { it.copy(targetBudgetInput = updated.toString()) }
                    },
                    onToggleOldGoldExpanded = {
                        val nextExpanded = !oldGoldExpanded
                        oldGoldExpanded = nextExpanded
                        if (nextExpanded && !activePlan.oldGold.enabled) {
                            viewModel.updateActiveShagunPlan {
                                it.copy(oldGold = it.oldGold.copy(enabled = true))
                            }
                        }
                    },
                    onToggleOldGoldEnabled = { enabled ->
                        oldGoldExpanded = enabled
                        viewModel.updateActiveShagunPlan {
                            it.copy(oldGold = it.oldGold.copy(enabled = enabled))
                        }
                    },
                    onOldGoldWeightChanged = { sanitized ->
                        viewModel.updateActiveShagunPlan {
                            it.copy(oldGold = it.oldGold.copy(enabled = true, weightInput = sanitized))
                        }
                    },
                    onOldGoldPurityChanged = { purity ->
                        viewModel.updateActiveShagunPlan {
                            it.copy(oldGold = it.oldGold.copy(enabled = true, purity = purity))
                        }
                    },
                    onOldGoldDeductionChanged = { sanitized ->
                        viewModel.updateActiveShagunPlan {
                            it.copy(oldGold = it.oldGold.copy(enabled = true, deductionPercentInput = sanitized))
                        }
                    },
                    onDoneKeyboard = onDoneKeyboard
                )
            }

            // 3. One-Tap Category Presets Bar
            item(key = "category_presets") {
                ShagunCategoryPresetsBar(
                    cardSurface = cardSurface,
                    recessedSurface = recessedSurface,
                    goldAccent = goldAccent,
                    secondaryText = secondaryText,
                    mutedText = mutedText,
                    subtleBorder = subtleBorder,
                    onAddPreset = { category, presetName ->
                        val newItem = ShagunVaultEngine.createPresetItem(
                            category = category,
                            id = "item_${UUID.randomUUID()}",
                            displayName = presetName
                        )
                        viewModel.updateActiveShagunPlan { plan ->
                            plan.copy(items = plan.items + newItem)
                        }
                    }
                )
            }

            // 4. Cart Items (or Empty State Prompt)
            if (activePlan.items.isEmpty()) {
                item(key = "empty_cart") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(VaultCardShape)
                            .background(cardSurface)
                            .border(BorderStroke(1.dp, subtleBorder), VaultCardShape)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.shagun_empty_cart),
                            color = mutedText,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displayedItems,
                    key = { _, item -> item.id }
                ) { index, item ->
                    val itemResult = planSummary.itemResults.getOrNull(index)?.takeIf { it.itemId == item.id }
                        ?: planSummary.itemResults.firstOrNull { it.itemId == item.id }
                        ?: ShagunVaultEngine.evaluateItem(
                            item = item,
                            gold24kPerGram = displayPrices.gold24kPerGram,
                            silver999PerGram = displayPrices.silver999PerGram,
                            taxPercent = taxConfig.defaultPercent,
                            huidPerPieceFee = currencyPresets.defaultHuidPerPiece
                        )
                    val liveRateFormatted = remember(item.rateOverrideInput, itemResult.ratePerGram) {
                        if (item.rateOverrideInput == null && itemResult.ratePerGram > BigDecimal.ZERO) {
                            itemResult.ratePerGram.setScale(2, RoundingMode.HALF_UP).toPlainString()
                        } else ""
                    }
                    ShagunItemCard(
                        item = item,
                        itemResult = itemResult,
                        liveRateFormatted = liveRateFormatted,
                        isRateEditable = item.id in rateEditItemIds,
                        rateFocusTrigger = rateFocusTriggers[item.id] ?: 0,
                        currency = currency,
                        currencySymbol = currencySymbol,
                        cardSurface = cardSurface,
                        recessedSurface = recessedSurface,
                        goldAccent = goldAccent,
                        silverAccent = silverAccent,
                        emeraldAccent = emeraldAccent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        mutedText = mutedText,
                        subtleBorder = subtleBorder,
                        onUpdateItem = updateItem,
                        onRemoveItem = removeItem,
                        onActivateRateEdit = activateRateEdit,
                        onResetLiveRate = resetItemLiveRate,
                        onFillRemaining = fillRemainingItem,
                        onDoneKeyboard = onDoneKeyboard
                    )
                }
            }

            // 5. Bottom Share Result Button
            item(key = "export_plan") {
                Button(
                    onClick = handleShareResult,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = VaultButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF131316)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.verify_bill_share_copy_btn),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 6. Shared In-App Rating Prompt Card
            item(key = "rate_app_prompt") {
                RateAppPromptCard(
                    visible = !hasClickedRate,
                    onRateClick = {
                        RateAppHelper.openPlayStoreRating(context)
                        viewModel.markRateClicked()
                    },
                    topSpacing = 0.dp,
                    bottomSpacing = 12.dp,
                    containerColor = cardSurface,
                    accentColor = goldAccent,
                    borderColor = goldAccent.copy(alpha = 0.25f),
                    titleColor = primaryText,
                    subtitleColor = mutedText
                )
            }
        }
    }

    // Create New Plan Dialog
    if (showNewPlanDialog) {
        PlanNameDialog(
            title = stringResource(R.string.shagun_new_plan_dialog_title),
            confirmLabel = stringResource(R.string.shagun_create),
            initialName = "",
            hint = stringResource(R.string.shagun_plan_name_hint),
            cardSurface = cardSurface,
            goldAccent = goldAccent,
            primaryText = primaryText,
            mutedText = mutedText,
            onDismiss = { showNewPlanDialog = false },
            onConfirm = { newName ->
                viewModel.createShagunPlan(newName)
                showNewPlanDialog = false
            }
        )
    }

    // Rename Plan Dialog
    renamePlanTarget?.let { targetPlan ->
        val shownName = displayPlanName(context, targetPlan.id, targetPlan.name)
        PlanNameDialog(
            title = stringResource(R.string.shagun_rename_plan_dialog_title),
            confirmLabel = stringResource(R.string.shagun_save),
            initialName = shownName,
            hint = stringResource(R.string.shagun_plan_name_hint),
            cardSurface = cardSurface,
            goldAccent = goldAccent,
            primaryText = primaryText,
            mutedText = mutedText,
            onDismiss = { renamePlanTarget = null },
            onConfirm = { newName ->
                // An unchanged sample name stays translatable.
                if (newName != shownName) viewModel.renameShagunPlan(targetPlan.id, newName)
                renamePlanTarget = null
            }
        )
    }
}

@Composable
private fun ShagunPlanSwitcherRow(
    plans: List<ShagunPlan>,
    activePlanId: String,
    canDeletePlans: Boolean,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onSelectPlan: (String) -> Unit,
    onRenamePlan: (ShagunPlan) -> Unit,
    onDeletePlan: (String) -> Unit,
    onNewPlan: () -> Unit
) {
    val selectedBg = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        plans.forEach { plan ->
            val isSelected = plan.id == activePlanId
            Row(
                modifier = Modifier
                    .clip(VaultPillShape)
                    .background(if (isSelected) selectedBg else cardSurface)
                    .border(
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) goldAccent else subtleBorder
                        ),
                        shape = VaultPillShape
                    )
                    .clickable { onSelectPlan(plan.id) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = displayPlanName(LocalContext.current, plan.id, plan.name),
                    color = if (isSelected) goldAccent else secondaryText,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onRenamePlan(plan) }
                    )
                    if (canDeletePlans) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = mutedText,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onDeletePlan(plan.id) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .clip(VaultPillShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)), VaultPillShape)
                .clickable(onClick = onNewPlan)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.shagun_new_plan),
                color = goldAccent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ShagunBudgetSummaryCard(
    plan: ShagunPlan,
    summary: ShagunPlanSummary,
    oldGoldExpanded: Boolean,
    currency: String,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    emeraldAccent: Color,
    redAlert: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onTargetBudgetChanged: (String) -> Unit,
    onQuickAddBudget: (Long) -> Unit,
    onToggleOldGoldExpanded: () -> Unit,
    onToggleOldGoldEnabled: (Boolean) -> Unit,
    onOldGoldWeightChanged: (String) -> Unit,
    onOldGoldPurityChanged: (ShagunPurity) -> Unit,
    onOldGoldDeductionChanged: (String) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val unitG = stringResource(R.string.unit_short_g)
    var isBudgetFocused by remember { mutableStateOf(false) }
    val heroFill = if (isSystemDarkThemeGlobal) Color(0xFF232018) else recessedSurface
    val budgetBorder = if (isBudgetFocused) goldAccent else goldAccent.copy(alpha = 0.55f)
    val valueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText

    val animatedProgress by animateFloatAsState(
        targetValue = summary.progressFraction,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "budgetProgress"
    )
    val statusColor by animateColorAsState(
        targetValue = if (summary.isOverBudget) redAlert else emeraldAccent,
        animationSpec = tween(220),
        label = "budgetStatusColor"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VaultCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), VaultCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Total Target Budget (₹) + Quick-Add Chips (+50k, +1L, +5L)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.shagun_target_budget_label, currencySymbol),
                color = goldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(VaultFieldShape)
                    .background(heroFill)
                    .border(BorderStroke(1.5.dp, budgetBorder), VaultFieldShape)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = currencySymbol,
                        color = goldAccent,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    AmountTextField(
                        value = plan.targetBudgetInput,
                        onValueChange = onTargetBudgetChanged,
                        maxDecimals = 0,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = valueColor,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isBudgetFocused = it.isFocused }
                    )
                }
            }
            AmountInWords(plan.targetBudgetInput)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickAmounts = when (currency.uppercase(Locale.US)) {
                    "AED" -> listOf(2_000L, 5_000L, 10_000L)
                    "USD" -> listOf(500L, 1_000L, 5_000L)
                    else -> listOf(50_000L, 100_000L, 500_000L)
                }
                quickAmounts.forEach { delta ->
                    val chipText = formatters.isolateLtrIfRtl(
                        stringResource(
                            R.string.deal_extra_fmt,
                            formatters.formatCurrency(delta.toBigDecimal(), decimals = 0, isolateRtl = false)
                        )
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(VaultChipShape)
                            .background(recessedSurface)
                            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.28f)), VaultChipShape)
                            .clickable { onQuickAddBudget(delta) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chipText,
                            color = goldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        // Live Animated Budget Progress Bar + Remaining / Over Budget status
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(VaultPillShape)
                    .background(recessedSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(VaultPillShape)
                        .background(statusColor)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (summary.isOverBudget) {
                        stringResource(
                            R.string.shagun_over_budget_fmt,
                            formatters.formatCurrency(summary.overBudgetBy, 0)
                        )
                    } else {
                        stringResource(
                            R.string.shagun_remaining_budget_fmt,
                            formatters.formatCurrency(summary.remainingBudget, 0)
                        )
                    },
                    color = statusColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )

                Text(
                    text = formatters.formatPercent(summary.progressFraction * 100.0, 0),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        // Compact 2x3 Totals Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultStatTile(
                    label = stringResource(R.string.shagun_total_gold_weight),
                    value = formatters.formatWeight(summary.totalGoldWeightGrams, unitG, 2, 2),
                    valueColor = goldAccent,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
                VaultStatTile(
                    label = stringResource(R.string.shagun_total_silver_weight),
                    value = formatters.formatWeight(summary.totalSilverWeightGrams, unitG, 2, 2),
                    valueColor = silverAccent,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultStatTile(
                    label = stringResource(R.string.shagun_pure_metal_value),
                    value = formatters.formatCurrency(summary.totalPureMetalValue, 0),
                    valueColor = primaryText,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
                VaultStatTile(
                    label = stringResource(R.string.shagun_making_huid_value),
                    value = formatters.formatCurrency(summary.totalMakingAndHuid, 0),
                    valueColor = primaryText,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultStatTile(
                    label = taxBreakdownLabel(taxConfig, formatters.formatNumber(taxConfig.defaultPercent, 0, 1)),
                    value = formatters.formatCurrency(summary.totalGstAmount, 0),
                    valueColor = primaryText,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
                VaultStatTile(
                    label = stringResource(R.string.shagun_grand_total),
                    value = formatters.formatCurrency(summary.grandEstimatedTotal, 0),
                    valueColor = valueColor,
                    bg = recessedSurface,
                    labelColor = mutedText,
                    borderColor = subtleBorder,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Collapsible Old Gold Exchange Offset Section
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(VaultFieldShape)
                .background(recessedSurface)
                .border(BorderStroke(1.dp, subtleBorder), VaultFieldShape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleOldGoldExpanded)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (oldGoldExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.shagun_old_gold_offset_title),
                        color = secondaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = plan.oldGold.enabled,
                    onCheckedChange = onToggleOldGoldEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF131316),
                        checkedTrackColor = emeraldAccent,
                        uncheckedThumbColor = mutedText,
                        uncheckedTrackColor = cardSurface,
                        uncheckedBorderColor = subtleBorder
                    )
                )
            }

            AnimatedVisibility(
                visible = oldGoldExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
            ) {
                var isOldWeightFocused by remember { mutableStateOf(false) }
                var isDeductionFocused by remember { mutableStateOf(false) }
                val inputBg = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else cardSurface

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = subtleBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shagun_old_gold_weight_label),
                                color = mutedText,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VaultSmallNumericBox(
                                value = plan.oldGold.weightInput,
                                onValueChange = { onOldGoldWeightChanged(sanitizeVaultDecimal(it)) },
                                placeholder = "0",
                                isFocused = isOldWeightFocused,
                                onFocusChange = { isOldWeightFocused = it },
                                containerBg = inputBg,
                                goldAccent = goldAccent,
                                textColor = valueColor,
                                mutedText = mutedText,
                                trailingUnit = "g",
                                onDoneKeyboard = onDoneKeyboard
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shagun_old_gold_deduction_label),
                                color = mutedText,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VaultSmallNumericBox(
                                value = plan.oldGold.deductionPercentInput,
                                onValueChange = {
                                    val sanitized = sanitizeVaultDecimal(it)
                                    val num = sanitized.toDoubleOrNull() ?: 0.0
                                    if (num <= 100.0) onOldGoldDeductionChanged(sanitized)
                                },
                                placeholder = "3",
                                isFocused = isDeductionFocused,
                                onFocusChange = { isDeductionFocused = it },
                                containerBg = inputBg,
                                goldAccent = goldAccent,
                                textColor = valueColor,
                                mutedText = mutedText,
                                trailingUnit = stringResource(R.string.common_percent_sign),
                                onDoneKeyboard = onDoneKeyboard
                            )
                        }
                    }

                    // Old Gold Purity Toggle (22K / 18K)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.shagun_old_gold_purity_label),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        listOf(ShagunPurity.GOLD_22K, ShagunPurity.GOLD_18K).forEach { purityOpt ->
                            val isSelected = plan.oldGold.purity == purityOpt
                            Box(
                                modifier = Modifier
                                    .clip(VaultChipShape)
                                    .background(if (isSelected) Color(0xFF2B261A) else inputBg)
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 1.2.dp else 1.dp,
                                            if (isSelected) goldAccent else subtleBorder
                                        ),
                                        VaultChipShape
                                    )
                                    .clickable { onOldGoldPurityChanged(purityOpt) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.shagun_old_gold_chip_fmt,
                                        purityOpt.purityCode,
                                        formatters.formatRatePerUnit(summary.oldGoldRatePerGram, unitG, 0)
                                    ),
                                    color = if (isSelected) goldAccent else secondaryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }

                    if (summary.isOldGoldOffsetApplied) {
                        HorizontalDivider(color = subtleBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.shagun_old_gold_applied_fmt,
                                    formatters.formatCurrency(summary.oldGoldExchangeValue, 0)
                                ),
                                color = emeraldAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = stringResource(
                                    R.string.shagun_net_cash_payable_fmt,
                                    formatters.formatCurrency(summary.netEstimatedPayable, 0)
                                ),
                                color = valueColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultStatTile(
    label: String,
    value: String,
    valueColor: Color,
    bg: Color,
    labelColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(VaultChipShape)
            .background(bg)
            .border(BorderStroke(1.dp, borderColor), VaultChipShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun ShagunCategoryPresetsBar(
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onAddPreset: (ShagunPresetCategory, String) -> Unit
) {
    val presetEntries = listOf(
        Triple(ShagunPresetCategory.NECKLACE, R.string.shagun_preset_necklace, Icons.Rounded.Diamond),
        Triple(ShagunPresetCategory.BANGLES, R.string.shagun_preset_bangles, Icons.Rounded.Stars),
        Triple(ShagunPresetCategory.RING_EARRING, R.string.shagun_preset_ring, Icons.Rounded.Diamond),
        Triple(ShagunPresetCategory.MANGALSUTRA, R.string.shagun_preset_mangalsutra, Icons.Rounded.Stars),
        Triple(ShagunPresetCategory.GOLD_COIN, R.string.shagun_preset_coin, Icons.Rounded.MonetizationOn),
        Triple(ShagunPresetCategory.SILVER_COIN, R.string.shagun_preset_silver_coin, Icons.Rounded.MonetizationOn),
        Triple(ShagunPresetCategory.SILVER_ARTICLE, R.string.shagun_preset_silver, Icons.Rounded.CardGiftcard),
        Triple(ShagunPresetCategory.CUSTOM, R.string.shagun_preset_custom, Icons.Rounded.Add)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.shagun_presets_label),
            color = mutedText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presetEntries.forEach { (category, labelRes, icon) ->
                val label = stringResource(labelRes)
                val cleanName = if (category == ShagunPresetCategory.CUSTOM) {
                    label.removePrefix("+ ").trim()
                } else {
                    label
                }
                Row(
                    modifier = Modifier
                        .clip(VaultChipShape)
                        .background(if (category == ShagunPresetCategory.CUSTOM) recessedSurface else cardSurface)
                        .border(
                            BorderStroke(
                                1.dp,
                                if (category == ShagunPresetCategory.CUSTOM) goldAccent.copy(alpha = 0.45f) else subtleBorder
                            ),
                            VaultChipShape
                        )
                        .clickable { onAddPreset(category, cleanName) }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = label,
                        color = if (category == ShagunPresetCategory.CUSTOM) goldAccent else secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ShagunItemCard(
    item: ShagunItem,
    itemResult: ShagunItemResult,
    liveRateFormatted: String,
    isRateEditable: Boolean,
    rateFocusTrigger: Int,
    currency: String,
    currencySymbol: String,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    silverAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onUpdateItem: (String, (ShagunItem) -> ShagunItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onActivateRateEdit: (String) -> Unit,
    onResetLiveRate: (String) -> Unit,
    onFillRemaining: (ShagunItem) -> Unit,
    onDoneKeyboard: () -> Unit
) {
    val itemId = item.id
    val formatters = LocalLocaleFormatters.current
    val taxConfig = remember(currency) { TaxConfig.forCurrency(currency) }
    val unitG = stringResource(R.string.unit_short_g)
    val valueColor = if (isSystemDarkThemeGlobal) Color.White else primaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(VaultCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), VaultCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Editable Name + Quantity Stepper + Delete Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            var isNameFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(VaultChipShape)
                    .background(recessedSurface)
                    .border(
                        BorderStroke(1.dp, if (isNameFocused) goldAccent else subtleBorder),
                        VaultChipShape
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = item.name,
                    onValueChange = { incoming ->
                        if (incoming.length <= 42) {
                            onUpdateItem(itemId) { it.copy(name = incoming) }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    cursorBrush = SolidColor(goldAccent),
                    textStyle = LocalTextStyle.current.copy(
                        color = primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isNameFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        if (item.name.isEmpty()) {
                            Text(
                                text = stringResource(R.string.shagun_item_name_placeholder),
                                color = mutedText,
                                fontSize = 13.sp
                            )
                        }
                        innerTextField()
                    }
                )
            }

            // Compact Quantity Stepper (- qty +)
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(VaultChipShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, subtleBorder), VaultChipShape),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 40.dp)
                        .clickable(enabled = item.quantity > 1) {
                            onUpdateItem(itemId) {
                                it.copy(quantity = (it.quantity - 1).coerceAtLeast(1))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = if (item.quantity > 1) secondaryText else mutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = item.quantity.toString(),
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 40.dp)
                        .clickable {
                            onUpdateItem(itemId) { it.copy(quantity = it.quantity + 1) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            IconButton(
                onClick = { onRemoveItem(itemId) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.deal_remove_shop_cd),
                    tint = mutedText,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Row 2: Metal & Purity Chips (Row A: Gold 24K / 22K / 18K, Row B: Silver 999 / 925)
        val goldPurities = remember {
            listOf(ShagunPurity.GOLD_24K, ShagunPurity.GOLD_22K, ShagunPurity.GOLD_18K)
        }
        val silverPurities = remember {
            listOf(ShagunPurity.SILVER_999, ShagunPurity.SILVER_925)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                goldPurities.forEach { purityOpt ->
                    val isSelected = item.purity == purityOpt
                    val activeFill = if (isSystemDarkThemeGlobal) Color(0xFF2B261A) else goldAccent.copy(alpha = 0.16f)
                    VaultPurityChip(
                        label = stringResource(
                            R.string.metal_purity_chip_fmt, stringResource(R.string.metal_gold), purityOpt.purityCode
                        ),
                        isSelected = isSelected,
                        activeColor = goldAccent,
                        activeFill = activeFill,
                        inactiveFill = recessedSurface,
                        inactiveColor = secondaryText,
                        subtleBorder = subtleBorder,
                        onClick = {
                            onUpdateItem(itemId) {
                                it.copy(purity = purityOpt, rateOverrideInput = null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                silverPurities.forEach { purityOpt ->
                    val isSelected = item.purity == purityOpt
                    VaultPurityChip(
                        label = stringResource(
                            R.string.metal_purity_chip_fmt, stringResource(R.string.metal_silver), purityOpt.purityCode
                        ),
                        isSelected = isSelected,
                        activeColor = silverAccent,
                        activeFill = silverAccent.copy(alpha = 0.16f),
                        inactiveFill = recessedSurface,
                        inactiveColor = secondaryText,
                        subtleBorder = subtleBorder,
                        onClick = {
                            onUpdateItem(itemId) {
                                it.copy(purity = purityOpt, rateOverrideInput = null)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Row 3: Weight / pc (g) with full-width label row & right-aligned Fill Remaining pill + Editable Rate (₹/g)
        val displayedRateText = item.rateOverrideInput ?: liveRateFormatted
        val isUsingLiveRate = item.rateOverrideInput == null && liveRateFormatted.isNotEmpty()
        var isWeightFocused by remember { mutableStateOf(false) }
        var isRateFocused by remember { mutableStateOf(false) }
        val rateFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        var rateFieldValue by remember(itemId) {
            mutableStateOf(
                TextFieldValue(
                    text = displayedRateText,
                    selection = TextRange(displayedRateText.length)
                )
            )
        }
        LaunchedEffect(displayedRateText) {
            if (rateFieldValue.text != displayedRateText) {
                rateFieldValue = TextFieldValue(
                    text = displayedRateText,
                    selection = TextRange(displayedRateText.length)
                )
            }
        }
        LaunchedEffect(isRateEditable, rateFocusTrigger) {
            if (isRateEditable && rateFocusTrigger > 0) {
                val endOffset = rateFieldValue.text.length
                rateFieldValue = rateFieldValue.copy(selection = TextRange(endOffset))
                yield()
                rateFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.shagun_weight_per_pc_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(goldAccent.copy(alpha = 0.14f))
                        .border(BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.35f)), RoundedCornerShape(8.dp))
                        .clickable { onFillRemaining(item) }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.shagun_fill_remaining),
                        color = goldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            VaultSmallNumericBox(
                value = item.weightPerPieceInput,
                onValueChange = { raw ->
                    val sanitized = sanitizeVaultDecimal(raw, maxDecimals = 3)
                    onUpdateItem(itemId) { it.copy(weightPerPieceInput = sanitized) }
                },
                placeholder = "10",
                isFocused = isWeightFocused,
                onFocusChange = { isWeightFocused = it },
                containerBg = recessedSurface,
                goldAccent = goldAccent,
                textColor = valueColor,
                mutedText = mutedText,
                trailingUnit = "g",
                onDoneKeyboard = onDoneKeyboard
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isUsingLiveRate) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(emeraldAccent)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = stringResource(R.string.deal_rate_label, currencySymbol),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.weight(1f))
                if (item.rateOverrideInput != null) {
                    Text(
                        text = stringResource(R.string.planner_reset_short),
                        color = goldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onResetLiveRate(itemId) }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(VaultChipShape)
                    .background(recessedSurface)
                    .border(
                        BorderStroke(1.dp, if (isRateFocused) goldAccent else goldAccent.copy(alpha = 0.34f)),
                        VaultChipShape
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = rateFieldValue,
                        onValueChange = { incoming ->
                            rateFieldValue = AmountInput.edit(incoming, rateFieldValue)
                            onUpdateItem(itemId) { it.copy(rateOverrideInput = rateFieldValue.text) }
                        },
                        visualTransformation = rememberAmountTransformation(),
                        readOnly = !isRateEditable,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                        cursorBrush = SolidColor(goldAccent),
                        textStyle = LocalTextStyle.current.copy(
                            color = valueColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ).forAmountInput(),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(rateFocusRequester)
                            .onFocusChanged { isRateFocused = it.isFocused }
                    )
                    IconButton(
                        onClick = { onActivateRateEdit(itemId) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (!isRateEditable) {
                    val clickSrc = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = clickSrc,
                                indication = null
                            ) {
                                onActivateRateEdit(itemId)
                            }
                    )
                }
            }
            AmountInWords(rateFieldValue.text)
        }

        // Row 4: Making Charge (% vs ₹/g) & Stone Cost (₹)
        var isMakingFocused by remember { mutableStateOf(false) }
        var isStoneFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1.25f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.deal_making_charge_label),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultSmallNumericBox(
                        value = item.makingChargeInput,
                        onValueChange = { raw ->
                            val sanitized = sanitizeVaultDecimal(raw)
                            onUpdateItem(itemId) { it.copy(makingChargeInput = sanitized) }
                        },
                        placeholder = if (item.isMakingPercent) "12" else "0",
                        isFocused = isMakingFocused,
                        onFocusChange = { isMakingFocused = it },
                        containerBg = recessedSurface,
                        goldAccent = goldAccent,
                        textColor = valueColor,
                        mutedText = mutedText,
                        trailingUnit = if (item.isMakingPercent) {
                            stringResource(R.string.common_percent_sign)
                        } else {
                            stringResource(R.string.emi_making_mode_per_gram, currencySymbol, unitG)
                        },
                        isAmount = !item.isMakingPercent,
                        onDoneKeyboard = onDoneKeyboard,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        modifier = Modifier
                            .width(86.dp)
                            .height(42.dp)
                            .clip(VaultChipShape)
                            .background(if (isSystemDarkThemeGlobal) Color(0xFF121216) else recessedSurface)
                            .border(BorderStroke(1.dp, subtleBorder), VaultChipShape)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(VaultSegmentShape)
                                .background(if (item.isMakingPercent) goldAccent else Color.Transparent)
                                .clickable {
                                    onUpdateItem(itemId) {
                                        if (it.isMakingPercent) it
                                        else it.copy(isMakingPercent = true, makingChargeInput = "12")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "%",
                                color = if (item.isMakingPercent) Color(0xFF131316) else secondaryText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .clip(VaultSegmentShape)
                                .background(if (!item.isMakingPercent) goldAccent else Color.Transparent)
                                .clickable {
                                    onUpdateItem(itemId) {
                                        if (!it.isMakingPercent) it
                                        else it.copy(isMakingPercent = false, makingChargeInput = "0")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${currencySymbol}/g",
                                color = if (!item.isMakingPercent) Color(0xFF131316) else secondaryText,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (!item.isMakingPercent) AmountInWords(item.makingChargeInput)
            }

            Column(
                modifier = Modifier.weight(0.75f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.shagun_stone_cost_label, currencySymbol),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                VaultSmallNumericBox(
                    value = item.stoneCostInput,
                    onValueChange = { raw ->
                        val sanitized = sanitizeVaultDecimal(raw)
                        onUpdateItem(itemId) { it.copy(stoneCostInput = sanitized) }
                    },
                    placeholder = "0",
                    isFocused = isStoneFocused,
                    onFocusChange = { isStoneFocused = it },
                    containerBg = recessedSurface,
                    goldAccent = goldAccent,
                    textColor = valueColor,
                    mutedText = mutedText,
                    prefixText = currencySymbol,
                    isAmount = true,
                    onDoneKeyboard = onDoneKeyboard
                )
                AmountInWords(item.stoneCostInput)
            }
        }

        HorizontalDivider(color = subtleBorder)

        // Row 5: HUID Checkbox cleanly above right-aligned Item Total Footer (zero collision)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        onUpdateItem(itemId) { it.copy(includeHuid = !it.includeHuid) }
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (item.includeHuid) goldAccent else Color.Transparent)
                        .border(
                            BorderStroke(1.2.dp, if (item.includeHuid) goldAccent else mutedText),
                            RoundedCornerShape(5.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.includeHuid) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF131316),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.shagun_include_huid_label, currencySymbol),
                    color = secondaryText,
                    fontSize = 12.sp
                )
                if (taxConfig.showIndiaSpecificBadges) {
                    IndiaSpecificBadge(modifier = Modifier.padding(start = 6.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "${stringResource(R.string.total_payable)} (${taxBreakdownLabel(taxConfig, formatters.formatNumber(taxConfig.defaultPercent, 0, 1))}): ${formatters.formatCurrency(itemResult.finalItemCost, 2)}",
                    color = goldAccent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

/** The sample plans are stored in English; translate one until the user renames it. */
private fun displayPlanName(context: Context, planId: String, name: String): String {
    val nameRes = when {
        planId == "plan_bride" && name == "Bride Jewellery" -> R.string.shagun_default_plan_bride
        planId == "plan_groom" && name == "Groom & Family Gifts" -> R.string.shagun_default_plan_groom
        planId == "plan_dhanteras" && (name == "Dhanteras 2026" || name == "Festive Gold Plan 2026") ->
            R.string.shagun_default_plan_dhanteras
        else -> return name
    }
    return context.getString(nameRes)
}

/** The sample items are stored in English; translate one until the user renames it. */
private fun displayItemName(context: Context, itemId: String, name: String): String {
    if (!itemId.startsWith("seed_")) return name
    val nameRes = when (name) {
        "Necklace / Haar" -> R.string.shagun_preset_necklace
        "Bangles / Kangan" -> R.string.shagun_preset_bangles
        "Mangalsutra / Chain" -> R.string.shagun_preset_mangalsutra
        "Gold Chain" -> R.string.shagun_sample_gold_chain
        "Ring / Earring" -> R.string.shagun_preset_ring
        "Gold Coin / Bar" -> R.string.shagun_preset_coin
        "Silver Payal / Utensil" -> R.string.shagun_preset_silver
        else -> return name
    }
    return context.getString(nameRes)
}

@Composable
private fun VaultPurityChip(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    activeFill: Color,
    inactiveFill: Color,
    inactiveColor: Color,
    subtleBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(VaultChipShape)
            .background(if (isSelected) activeFill else inactiveFill)
            .border(
                BorderStroke(
                    if (isSelected) 1.2.dp else 1.dp,
                    if (isSelected) activeColor else subtleBorder
                ),
                VaultChipShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) activeColor else inactiveColor,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun VaultSmallNumericBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    containerBg: Color,
    goldAccent: Color,
    textColor: Color,
    mutedText: Color,
    onDoneKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    prefixText: String? = null,
    trailingUnit: String? = null,
    isAmount: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(VaultChipShape)
            .background(containerBg)
            .border(
                BorderStroke(1.dp, if (isFocused) goldAccent else goldAccent.copy(alpha = 0.30f)),
                VaultChipShape
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!prefixText.isNullOrEmpty()) {
                Text(
                    text = prefixText,
                    color = goldAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            AmountTextField(
                value = value,
                onValueChange = onValueChange,
                isAmount = isAmount,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDoneKeyboard() }),
                cursorBrush = SolidColor(goldAccent),
                textStyle = LocalTextStyle.current.copy(
                    color = textColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onFocusChange(it.isFocused) },
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = mutedText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    innerTextField()
                }
            )
            if (!trailingUnit.isNullOrEmpty()) {
                Text(
                    text = trailingUnit,
                    color = mutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun PlanNameDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    hint: String,
    cardSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    mutedText: Color,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardSurface,
        title = {
            Text(
                text = title,
                color = primaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            var isFocused by remember { mutableStateOf(false) }
            val fieldBg = if (isSystemDarkThemeGlobal) Color(0xFF16161B) else Color(0xFFF3F4F6)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(VaultChipShape)
                    .background(fieldBg)
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isFocused) goldAccent else mutedText.copy(alpha = 0.35f)
                        ),
                        VaultChipShape
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 36) nameInput = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    cursorBrush = SolidColor(goldAccent),
                    textStyle = LocalTextStyle.current.copy(
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        if (nameInput.isEmpty()) {
                            Text(
                                text = hint,
                                color = mutedText,
                                fontSize = 14.sp
                            )
                        }
                        innerTextField()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(nameInput) },
                enabled = nameInput.trim().isNotEmpty()
            ) {
                Text(confirmLabel, color = goldAccent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel), color = mutedText)
            }
        }
    )
}

private fun sanitizeVaultDecimal(raw: String, maxDecimals: Int = 2): String {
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
    return sb.toString()
}
