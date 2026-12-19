package com.goldsilver.livecalc.goals

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goldsilver.livecalc.ui.components.AmountInWords
import com.goldsilver.livecalc.ui.components.rememberAmountInput
import com.goldsilver.livecalc.ui.components.rememberAmountTransformation
import com.goldsilver.livecalc.util.LocaleFormatters
import com.goldsilver.livecalc.util.LocalLocaleFormatters
import com.goldsilver.livecalc.ui.components.forAmountInput
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.AccentAmber
import com.goldsilver.livecalc.ui.theme.AccentGreen
import com.goldsilver.livecalc.ui.theme.AccentRed
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val GoalCardShape = RoundedCornerShape(16.dp)
private val GoalChipShape = RoundedCornerShape(12.dp)
private val GoalSheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
private val TabularNumStyle = TextStyle(fontFeatureSettings = "tnum")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalPlannerScreen(
    goldSilverViewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    headerTabs: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val goalsViewModel: GoalsViewModel = viewModel(factory = GoalsViewModel.factory(context))
    val storedGoals by goalsViewModel.goals.collectAsStateWithLifecycle()
    val displayPrices by goldSilverViewModel.displayPrices.collectAsStateWithLifecycle()
    val currencyCode = displayPrices.currencyCode
    // Plans are shown and projected in the same currency as the live rates.
    val goals = remember(storedGoals, displayPrices) { storedGoals.map { it.inCurrency(currencyCode) } }

    val live24kPerGram = displayPrices.gold24kPerGram.toDouble()
    val purityRates = remember(displayPrices) {
        mapOf(
            GoalPurity.GOLD_24K to displayPrices.gold24kPerGram.toDouble(),
            GoalPurity.GOLD_22K to displayPrices.gold22kPerGram.toDouble(),
            GoalPurity.GOLD_18K to displayPrices.gold18kPerGram.toDouble()
        )
    }
    val rateUpdatedMillis = displayPrices.timestampMillis
    val nowMonth = remember { YearMonth.now() }

    var selectedGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedScenarioName by rememberSaveable { mutableStateOf(PriceScenario.BASE.name) }
    val selectedScenario = remember(selectedScenarioName) {
        PriceScenario.entries.firstOrNull { it.name == selectedScenarioName } ?: PriceScenario.BASE
    }

    // Editor bottom-sheet states stored with rememberSaveable so rotation retains in-progress forms
    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var editingGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var draftName by rememberSaveable { mutableStateOf("") }
    var draftTargetGrams by rememberSaveable { mutableStateOf("10") }
    var draftPurityName by rememberSaveable { mutableStateOf(GoalPurity.GOLD_22K.name) }
    var draftTargetYear by rememberSaveable { mutableIntStateOf(nowMonth.plusMonths(24).year) }
    var draftTargetMonth by rememberSaveable { mutableIntStateOf(nowMonth.plusMonths(24).monthValue) }
    var draftMonthlyRupees by rememberSaveable { mutableStateOf("") }
    var draftMonthlyUserEdited by rememberSaveable { mutableStateOf(false) }

    // Add savings dialog states
    var showAddSavingsDialog by rememberSaveable { mutableStateOf(false) }
    var addSavingsGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    var addByMoneyMode by rememberSaveable { mutableStateOf(true) }
    var addSavingsInput by rememberSaveable { mutableStateOf("") }

    // Snackbar for soft delete + undo
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPurgeJob by remember { mutableStateOf<Job?>(null) }
    var pendingDeletedGoalId by remember { mutableStateOf<String?>(null) }

    val selectedGoal = remember(goals, selectedGoalId) {
        goals.firstOrNull { it.id == selectedGoalId }
    }
    if (selectedGoalId != null && selectedGoal == null) {
        selectedGoalId = null
    }

    BackHandler(enabled = selectedGoal != null) {
        selectedGoalId = null
    }

    val openNewGoalEditor: () -> Unit = {
        val defMonth = nowMonth.plusMonths(24)
        val defGrams = 10.0
        val defPurity = GoalPurity.GOLD_22K
        editingGoalId = null
        draftName = ""
        draftTargetGrams = "10"
        draftPurityName = defPurity.name
        draftTargetYear = defMonth.year
        draftTargetMonth = defMonth.monthValue
        draftMonthlyUserEdited = false
        val reqMonthly = GoalProjectionEngine.requiredMonthlyForBase(
            targetGrams = defGrams,
            savedGrams = 0.0,
            purity = defPurity,
            live24kPerGram = live24kPerGram,
            targetMonth = defMonth,
            nowMonth = nowMonth,
            explicitPurityRate = purityRates[defPurity]
        )
        draftMonthlyRupees = GoalFormatters.suggestedMonthly(reqMonthly, currencyCode).toString()
        showEditorSheet = true
    }

    val openEditGoalEditor: (GoldGoal) -> Unit = { goal ->
        editingGoalId = goal.id
        draftName = goal.name
        draftTargetGrams = trimDecimal(goal.targetGrams, 2)
        draftPurityName = goal.purity.name
        val safeTarget = goal.targetYearMonth.takeIf { it.isAfter(nowMonth) } ?: nowMonth.plusMonths(1)
        draftTargetYear = safeTarget.year
        draftTargetMonth = safeTarget.monthValue
        draftMonthlyUserEdited = true
        draftMonthlyRupees = goal.plannedMonthlyRupees.roundToInt().toString()
        showEditorSheet = true
    }

    val softDeleteWithUndo: (GoldGoal) -> Unit = { goal ->
        pendingDeletedGoalId?.let { prevId ->
            goalsViewModel.purgeSoftDeletedGoal(prevId)
        }
        pendingPurgeJob?.cancel()
        pendingDeletedGoalId = goal.id
        goalsViewModel.softDeleteGoal(goal.id)
        if (selectedGoalId == goal.id) {
            selectedGoalId = null
        }
        val deletedMessage = context.getString(R.string.goals_deleted_snackbar_fmt, goal.name)
        val undoLabel = context.getString(R.string.goals_undo_btn)
        pendingPurgeJob = coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                goalsViewModel.restoreGoal(goal.id)
                if (pendingDeletedGoalId == goal.id) {
                    pendingDeletedGoalId = null
                }
            } else {
                goalsViewModel.purgeSoftDeletedGoal(goal.id)
                if (pendingDeletedGoalId == goal.id) {
                    pendingDeletedGoalId = null
                }
            }
        }
    }

    // Strict Design System color roles:
    // Gold (actions/selected), Green (on track / positive), Amber (behind / warnings),
    // Red (delete only), White/Grey (plain data)
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF111114) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1F2125) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF15161A) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFF5C542) else GoldPrimary
    val emeraldAccent = AccentGreen
    val amberAccent = AccentAmber
    val redDelete = AccentRed
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD6) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollBottomPadding = 56.dp + 16.dp + navBottomInset + 16.dp

    val screenTitle = selectedGoal?.name ?: stringResource(R.string.title_gold_goals)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = cardSurface,
                    contentColor = primaryText,
                    actionColor = goldAccent,
                    shape = GoalChipShape
                )
            }
        },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBg)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(start = 4.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (selectedGoal != null) {
                                selectedGoalId = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = screenTitle,
                        color = primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedGoal != null) {
                        IconButton(
                            onClick = { openEditGoalEditor(selectedGoal) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.goals_edit_cd),
                                tint = goldAccent
                            )
                        }
                        IconButton(
                            onClick = { softDeleteWithUndo(selectedGoal) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.goals_delete_cd),
                                tint = redDelete
                            )
                        }
                    }
                }
                if (selectedGoal == null) headerTabs()
                HorizontalDivider(thickness = 1.dp, color = subtleBorder)
            }
        },
        floatingActionButton = {
            if (selectedGoal != null || goals.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (selectedGoal != null) {
                            addSavingsGoalId = selectedGoal.id
                            addByMoneyMode = true
                            addSavingsInput = ""
                            showAddSavingsDialog = true
                        } else {
                            openNewGoalEditor()
                        }
                    },
                    containerColor = goldAccent,
                    contentColor = Color(0xFF111114),
                    shape = GoalChipShape,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .heightIn(min = 56.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = if (selectedGoal != null) {
                                stringResource(R.string.goals_add_savings_fab)
                            } else {
                                stringResource(R.string.goals_new_goal_fab)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        if (selectedGoal == null) {
            GoalsListContent(
                goals = goals,
                live24kPerGram = live24kPerGram,
                purityRates = purityRates,
                nowMonth = nowMonth,
                bottomContentPadding = scrollBottomPadding,
                cardSurface = cardSurface,
                recessedSurface = recessedSurface,
                goldAccent = goldAccent,
                emeraldAccent = emeraldAccent,
                amberAccent = amberAccent,
                primaryText = primaryText,
                secondaryText = secondaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                onSelectGoal = { goal -> selectedGoalId = goal.id },
                onCreateFirstGoal = openNewGoalEditor,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            )
        } else {
            val evaluation = remember(selectedGoal, live24kPerGram, purityRates, nowMonth) {
                GoalProjectionEngine.evaluateGoal(
                    goal = selectedGoal,
                    live24kPerGram = live24kPerGram,
                    nowMonth = nowMonth,
                    purityRates = purityRates
                )
            }
            GoalDetailContent(
                evaluation = evaluation,
                selectedScenario = selectedScenario,
                rateUpdatedMillis = rateUpdatedMillis,
                bottomContentPadding = scrollBottomPadding,
                onSelectScenario = { scenario ->
                    if (selectedScenario != scenario) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedScenarioName = scenario.name
                    }
                },
                onIncreaseMonthly = { newMonthly ->
                    goalsViewModel.updatePlannedMonthly(selectedGoal.id, newMonthly, currencyCode)
                },
                onMoveTargetMonth = { newMonth ->
                    goalsViewModel.updateTargetMonth(selectedGoal.id, newMonth)
                },
                onDeleteContribution = { contribId ->
                    goalsViewModel.deleteContribution(contribId)
                },
                cardSurface = cardSurface,
                recessedSurface = recessedSurface,
                goldAccent = goldAccent,
                emeraldAccent = emeraldAccent,
                amberAccent = amberAccent,
                redDelete = redDelete,
                primaryText = primaryText,
                secondaryText = secondaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            )
        }
    }

    if (showEditorSheet) {
        val editingGoal = goals.firstOrNull { it.id == editingGoalId }
        val draftPurity = GoalPurity.entries.firstOrNull { it.name == draftPurityName } ?: GoalPurity.GOLD_22K

        // For New Goal, keep planned monthly savings synchronized to Base required, rounded up,
        // until the user manually types into the Planned monthly savings field.
        val recalculateDefaultMonthly: (String, GoalPurity, YearMonth) -> Unit = { gText, p, ym ->
            if (editingGoal == null && !draftMonthlyUserEdited) {
                val gVal = gText.toDoubleOrNull() ?: 0.0
                if (gVal > 0.0) {
                    val req = GoalProjectionEngine.requiredMonthlyForBase(
                        targetGrams = gVal,
                        savedGrams = 0.0,
                        purity = p,
                        live24kPerGram = live24kPerGram,
                        targetMonth = ym,
                        nowMonth = nowMonth,
                        explicitPurityRate = purityRates[p]
                    )
                    draftMonthlyRupees = GoalFormatters.suggestedMonthly(req, currencyCode).toString()
                }
            }
        }

        GoalEditorBottomSheet(
            isEditing = editingGoal != null,
            currencyCode = currencyCode,
            name = draftName,
            onNameChange = { draftName = it },
            targetGramsText = draftTargetGrams,
            onTargetGramsChange = { raw ->
                val clean = sanitizeGoalDecimal(raw, 2)
                draftTargetGrams = clean
                recalculateDefaultMonthly(clean, draftPurity, YearMonth.of(draftTargetYear, draftTargetMonth))
            },
            purity = draftPurity,
            onPurityChange = { newPurity ->
                draftPurityName = newPurity.name
                recalculateDefaultMonthly(draftTargetGrams, newPurity, YearMonth.of(draftTargetYear, draftTargetMonth))
            },
            targetYear = draftTargetYear,
            targetMonth = draftTargetMonth,
            onTargetMonthChange = { ym ->
                val minFuture = nowMonth.plusMonths(1)
                val clamped = if (ym.isBefore(minFuture)) minFuture else ym
                draftTargetYear = clamped.year
                draftTargetMonth = clamped.monthValue
                recalculateDefaultMonthly(draftTargetGrams, draftPurity, clamped)
            },
            plannedMonthlyText = draftMonthlyRupees,
            onPlannedMonthlyChange = { raw ->
                draftMonthlyUserEdited = true
                draftMonthlyRupees = sanitizeGoalDecimal(raw, 0)
            },
            savedGrams = editingGoal?.savedGrams ?: 0.0,
            live24kPerGram = live24kPerGram,
            purityRates = purityRates,
            nowMonth = nowMonth,
            cardSurface = cardSurface,
            recessedSurface = recessedSurface,
            goldAccent = goldAccent,
            primaryText = primaryText,
            secondaryText = secondaryText,
            mutedText = mutedText,
            subtleBorder = subtleBorder,
            onDismiss = { showEditorSheet = false },
            onConfirm = {
                val grams = draftTargetGrams.toDoubleOrNull() ?: 0.0
                val monthly = draftMonthlyRupees.toDoubleOrNull() ?: 0.0
                val cleanName = draftName.trim()
                val targetYm = YearMonth.of(draftTargetYear, draftTargetMonth)
                if (cleanName.isNotEmpty() && grams > 0.0 && monthly > 0.0 && targetYm.isAfter(nowMonth)) {
                    if (editingGoal == null) {
                        val created = goalsViewModel.createGoal(
                            name = cleanName,
                            targetGrams = grams,
                            purity = draftPurity,
                            targetMonth = targetYm,
                            plannedMonthlyRupees = monthly,
                            currencyCode = currencyCode
                        )
                        selectedGoalId = created.id
                    } else {
                        // An untouched plan keeps its original amount and currency, so editing
                        // something else never rounds or converts what is stored.
                        val stored = storedGoals.firstOrNull { it.id == editingGoal.id }
                            ?.takeIf { draftMonthlyRupees == editingGoal.plannedMonthlyRupees.roundToInt().toString() }
                        goalsViewModel.updateGoal(
                            goalId = editingGoal.id,
                            name = cleanName,
                            targetGrams = grams,
                            purity = draftPurity,
                            targetMonth = targetYm,
                            plannedMonthlyRupees = stored?.plannedMonthlyRupees ?: monthly,
                            currencyCode = stored?.currencyCode ?: currencyCode
                        )
                    }
                    showEditorSheet = false
                }
            }
        )
    }

    if (showAddSavingsDialog) {
        val targetGoal = goals.firstOrNull { it.id == addSavingsGoalId }
        if (targetGoal != null) {
            val purityRate = purityRates[targetGoal.purity]?.takeIf { it > 0.0 }
                ?: targetGoal.purity.liveRatePerGram(live24kPerGram)
            AddSavingsDialog(
                goal = targetGoal,
                purityRate = purityRate,
                byMoneyMode = addByMoneyMode,
                onModeChange = {
                    addByMoneyMode = it
                    addSavingsInput = ""
                },
                inputText = addSavingsInput,
                onInputChange = { addSavingsInput = sanitizeGoalDecimal(it, if (addByMoneyMode) 0 else 2) },
                cardSurface = cardSurface,
                recessedSurface = recessedSurface,
                goldAccent = goldAccent,
                emeraldAccent = emeraldAccent,
                primaryText = primaryText,
                secondaryText = secondaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                onDismiss = { showAddSavingsDialog = false },
                onConfirm = {
                    val numeric = addSavingsInput.toDoubleOrNull() ?: 0.0
                    if (numeric > 0.0) {
                        if (addByMoneyMode && purityRate > 0.0) {
                            val grams = numeric / purityRate
                            goalsViewModel.addContribution(
                                goalId = targetGoal.id,
                                amountInr = numeric,
                                grams = grams,
                                ratePerGram = purityRate,
                                purity = targetGoal.purity,
                                currencyCode = currencyCode
                            )
                        } else if (!addByMoneyMode) {
                            val approxInr = if (purityRate > 0.0) numeric * purityRate else 0.0
                            goalsViewModel.addContribution(
                                goalId = targetGoal.id,
                                amountInr = approxInr,
                                grams = numeric,
                                ratePerGram = purityRate,
                                purity = targetGoal.purity,
                                currencyCode = currencyCode
                            )
                        }
                    }
                    showAddSavingsDialog = false
                }
            )
        }
    }
}

@Composable
private fun GoalsListContent(
    goals: List<GoldGoal>,
    live24kPerGram: Double,
    purityRates: Map<GoalPurity, Double>,
    nowMonth: YearMonth,
    bottomContentPadding: Dp,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onSelectGoal: (GoldGoal) -> Unit,
    onCreateFirstGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (goals.isEmpty()) {
        Column(
            modifier = modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalCardShape)
                    .background(cardSurface)
                    .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(goldAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.goals_empty_title),
                    color = primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.goals_empty_body),
                    color = secondaryText,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onCreateFirstGoal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF111114)
                    ),
                    shape = GoalChipShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.goals_create_first_btn),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        state = rememberLazyListState(),
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items = goals, key = { it.id }) { goal ->
            val eval = remember(goal, live24kPerGram, purityRates, nowMonth) {
                GoalProjectionEngine.evaluateGoal(goal, live24kPerGram, nowMonth, purityRates)
            }
            GoalListCard(
                evaluation = eval,
                cardSurface = cardSurface,
                recessedSurface = recessedSurface,
                goldAccent = goldAccent,
                emeraldAccent = emeraldAccent,
                amberAccent = amberAccent,
                primaryText = primaryText,
                secondaryText = secondaryText,
                mutedText = mutedText,
                subtleBorder = subtleBorder,
                onClick = { onSelectGoal(goal) }
            )
        }
    }
}

@Composable
private fun GoalListCard(
    evaluation: GoalEvaluation,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onClick: () -> Unit
) {
    val goal = evaluation.goal
    val baseReqMonthly = evaluation.baseScenario.requiredMonthlyRupees
    val statusColor = when (evaluation.statusKind) {
        GoalStatusKind.REACHED, GoalStatusKind.ON_TRACK -> emeraldAccent
        GoalStatusKind.SHORT -> amberAccent
    }
    val ringColor = when (evaluation.statusKind) {
        GoalStatusKind.REACHED, GoalStatusKind.ON_TRACK -> emeraldAccent
        GoalStatusKind.SHORT -> goldAccent
    }
    val statusLabel = when (evaluation.statusKind) {
        GoalStatusKind.REACHED -> stringResource(R.string.goals_status_completed)
        GoalStatusKind.ON_TRACK -> stringResource(R.string.goals_status_on_track)
        GoalStatusKind.SHORT -> stringResource(R.string.goals_status_off_track)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(GoalCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedGoalProgressRing(
            animationKey = goal.id,
            fraction = evaluation.progressFraction,
            ringColor = ringColor,
            trackColor = recessedSurface,
            textColor = primaryText,
            size = 56.dp,
            strokeWidth = 4.dp,
            percentFontSize = 12.sp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = goal.name,
                    color = primaryText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadgeChip(
                    label = statusLabel,
                    accentColor = statusColor,
                    isSuccess = evaluation.statusKind != GoalStatusKind.SHORT
                )
            }

            Text(
                text = stringResource(
                    R.string.goals_grams_of_purity_fmt,
                    GoalFormatters.formatGrams(evaluation.savedGrams),
                    GoalFormatters.formatTargetGrams(goal.targetGrams),
                    goal.purity.code
                ),
                color = goldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                style = TabularNumStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(
                    R.string.goals_by_month_fmt,
                    GoalFormatters.formatYearMonth(goal.targetYearMonth)
                ),
                color = secondaryText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(
                    R.string.goals_saving_and_need_fmt,
                    GoalFormatters.formatMoney(goal.plannedMonthlyRupees, goal.currencyCode),
                    GoalFormatters.formatMoney(baseReqMonthly, goal.currencyCode)
                ),
                color = mutedText,
                fontSize = 12.sp,
                style = TabularNumStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoalDetailContent(
    evaluation: GoalEvaluation,
    selectedScenario: PriceScenario,
    rateUpdatedMillis: Long,
    bottomContentPadding: Dp,
    onSelectScenario: (PriceScenario) -> Unit,
    onIncreaseMonthly: (Double) -> Unit,
    onMoveTargetMonth: (YearMonth) -> Unit,
    onDeleteContribution: (String) -> Unit,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    redDelete: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    modifier: Modifier = Modifier
) {
    val goal = evaluation.goal
    val selectedProjection = evaluation.scenarios.getValue(selectedScenario)
    val slowProj = evaluation.scenarios.getValue(PriceScenario.SLOW)
    val baseProj = evaluation.scenarios.getValue(PriceScenario.BASE)
    val fastProj = evaluation.scenarios.getValue(PriceScenario.FAST)

    val scenarioStatus = evaluation.statusForScenario(selectedScenario)
    val monthsLate = selectedProjection.monthsAfterTarget(goal.targetYearMonth)
    val isBehind = scenarioStatus == GoalStatusKind.SHORT
    val ringColor = when (scenarioStatus) {
        GoalStatusKind.REACHED, GoalStatusKind.ON_TRACK -> emeraldAccent
        GoalStatusKind.SHORT -> amberAccent
    }
    val worthColor = if (evaluation.currentValueRupees >= 0.5) emeraldAccent else mutedText

    LazyColumn(
        state = rememberLazyListState(),
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Status Summary Card (at the top)
        item(key = "status_summary_card") {
            val reachedLabel = when {
                scenarioStatus == GoalStatusKind.REACHED -> stringResource(R.string.goals_within_target)
                selectedProjection.reachedYearMonth != null -> GoalFormatters.formatYearMonth(selectedProjection.reachedYearMonth)
                else -> stringResource(R.string.goals_over_50_years)
            }
            val statusBadgeText = when {
                scenarioStatus == GoalStatusKind.REACHED -> stringResource(R.string.goals_status_completed)
                !isBehind -> stringResource(R.string.goals_status_on_track)
                monthsLate == 1 -> stringResource(R.string.goals_status_off_track_one_month)
                monthsLate != null -> stringResource(R.string.goals_status_off_track_months_fmt, monthsLate)
                else -> stringResource(R.string.goals_status_off_track_far)
            }
            val statusHeadline = when {
                scenarioStatus == GoalStatusKind.REACHED -> stringResource(R.string.goals_status_completed)
                !isBehind -> stringResource(R.string.goals_target_reached_by_fmt, reachedLabel)
                else -> stringResource(
                    R.string.goals_saving_need_banner_fmt,
                    GoalFormatters.formatMoney(goal.plannedMonthlyRupees, goal.currencyCode),
                    GoalFormatters.formatMoney(selectedProjection.requiredMonthlyRupees, goal.currencyCode)
                )
            }
            val statusAccent = if (isBehind) amberAccent else emeraldAccent

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalCardShape)
                    .background(cardSurface)
                    .border(BorderStroke(1.dp, statusAccent.copy(alpha = 0.35f)), GoalCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedGoalProgressRing(
                        animationKey = goal.id,
                        fraction = evaluation.progressFraction,
                        ringColor = ringColor,
                        trackColor = recessedSurface,
                        textColor = primaryText,
                        size = 84.dp,
                        strokeWidth = 8.dp,
                        percentFontSize = 16.sp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusBadgeChip(
                            label = statusBadgeText,
                            accentColor = statusAccent,
                            isSuccess = !isBehind
                        )
                        Text(
                            text = statusHeadline,
                            color = primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularNumStyle
                        )
                        Text(
                            text = stringResource(
                                R.string.goals_grams_of_purity_fmt,
                                GoalFormatters.formatGrams(evaluation.savedGrams),
                                GoalFormatters.formatTargetGrams(goal.targetGrams),
                                goal.purity.code
                            ),
                            color = goldAccent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularNumStyle
                        )
                        Text(
                            text = stringResource(
                                R.string.goals_worth_today_fmt,
                                GoalFormatters.formatMoney(evaluation.currentValueRupees, goal.currencyCode)
                            ),
                            color = worthColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TabularNumStyle
                        )
                        Text(
                            text = stringResource(
                                R.string.goals_live_rate_badge_fmt,
                                goal.purity.code,
                                GoalFormatters.formatRate(evaluation.livePurityRatePerGram, goal.currencyCode)
                            ),
                            color = mutedText,
                            fontSize = 11.5.sp,
                            style = TabularNumStyle
                        )
                    }
                }

                if (isBehind) {
                    val increaseTarget = ceil(selectedProjection.requiredMonthlyRupees).coerceAtLeast(1.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onIncreaseMonthly(increaseTarget) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = goldAccent,
                                contentColor = Color(0xFF111114)
                            ),
                            shape = GoalChipShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.goals_increase_to_fmt,
                                    GoalFormatters.formatMoney(increaseTarget, goal.currencyCode)
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = TabularNumStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (selectedProjection.reachedYearMonth != null) {
                            OutlinedButton(
                                onClick = { onMoveTargetMonth(selectedProjection.reachedYearMonth) },
                                border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = amberAccent),
                                shape = GoalChipShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.goals_move_target_to_fmt,
                                        GoalFormatters.formatYearMonth(selectedProjection.reachedYearMonth)
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Scenario Selector
        item(key = "scenario_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriceScenario.entries.forEach { scenario ->
                    val isSelected = scenario == selectedScenario
                    val label = when (scenario) {
                        PriceScenario.SLOW -> stringResource(R.string.goals_scenario_slow)
                        PriceScenario.BASE -> stringResource(R.string.goals_scenario_base)
                        PriceScenario.FAST -> stringResource(R.string.goals_scenario_fast)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(GoalChipShape)
                            .background(if (isSelected) goldAccent else cardSurface)
                            .border(
                                BorderStroke(1.dp, if (isSelected) goldAccent else subtleBorder),
                                GoalChipShape
                            )
                            .clickable { onSelectScenario(scenario) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color(0xFF111114) else secondaryText,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Accumulation Projection Chart (directly under Scenario Selector)
        item(key = "scenario_chart") {
            val targetLabel = stringResource(
                R.string.goals_chart_target_fmt,
                GoalFormatters.formatTargetGrams(goal.targetGrams)
            )
            val targetMonthLabel = GoalFormatters.formatYearMonth(goal.targetYearMonth)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalCardShape)
                    .background(cardSurface)
                    .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.goals_chart_title),
                        color = mutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = targetLabel,
                        color = emeraldAccent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumStyle
                    )
                }

                AccumulationProjectionChart(
                    savedGrams = evaluation.savedGrams,
                    planSeries = selectedProjection.cumulativeGramsSeries,
                    targetGrams = goal.targetGrams,
                    targetLineLabel = targetLabel,
                    targetMonthLabel = targetMonthLabel,
                    isFallingShort = isBehind,
                    goldAccent = goldAccent,
                    emeraldAccent = emeraldAccent,
                    amberAccent = amberAccent,
                    mutedText = mutedText,
                    gridColor = subtleBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLineLegendItem(
                        color = goldAccent,
                        dashed = false,
                        label = stringResource(R.string.goals_legend_saved),
                        textColor = secondaryText
                    )
                    ChartLineLegendItem(
                        color = goldAccent,
                        dashed = true,
                        label = stringResource(R.string.goals_legend_plan),
                        textColor = secondaryText
                    )
                    ChartLineLegendItem(
                        color = emeraldAccent,
                        dashed = true,
                        label = stringResource(R.string.goals_legend_target),
                        textColor = secondaryText
                    )
                }
            }
        }

        // 4. Key Numbers Grid
        item(key = "scenario_summary") {
            val isLate = scenarioStatus != GoalStatusKind.REACHED &&
                (selectedProjection.reachedYearMonth == null || monthsLate != null)
            val reachedLabel = when {
                scenarioStatus == GoalStatusKind.REACHED -> stringResource(R.string.goals_within_target)
                selectedProjection.reachedYearMonth != null -> GoalFormatters.formatYearMonth(selectedProjection.reachedYearMonth)
                else -> stringResource(R.string.goals_over_50_years)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalCardShape)
                    .background(cardSurface)
                    .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricTile(
                        label = stringResource(R.string.goals_summary_projected_grams),
                        value = GoalFormatters.formatGrams(selectedProjection.gramsByTarget),
                        valueColor = if (selectedProjection.gramsByTarget >= goal.targetGrams - GoalProjectionEngine.EPSILON) emeraldAccent else amberAccent,
                        recessedSurface = recessedSurface,
                        mutedText = mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricTile(
                        label = stringResource(R.string.goals_summary_req_monthly),
                        value = GoalFormatters.formatMoney(selectedProjection.requiredMonthlyRupees, goal.currencyCode),
                        valueColor = goldAccent,
                        recessedSurface = recessedSurface,
                        mutedText = mutedText,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricTile(
                        label = stringResource(R.string.goals_summary_reached_by),
                        value = reachedLabel,
                        valueColor = if (isLate) amberAccent else primaryText,
                        recessedSurface = recessedSurface,
                        mutedText = mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetricTile(
                        label = stringResource(R.string.goals_summary_est_rate),
                        value = GoalFormatters.formatRate(selectedProjection.estRateAtTarget, goal.currencyCode),
                        valueColor = primaryText,
                        recessedSurface = recessedSurface,
                        mutedText = mutedText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Scenario Comparison Table (fixed weights ~0.40 metric + equal right-aligned value columns + highlight)
        item(key = "scenario_comparison") {
            val highlightBg = goldAccent.copy(alpha = 0.12f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalCardShape)
                    .background(cardSurface)
                    .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                Text(
                    text = stringResource(R.string.goals_comparison_title),
                    color = mutedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ComparisonTableRow(
                    metric = stringResource(R.string.goals_col_metric),
                    c1 = stringResource(R.string.goals_scenario_slow_short),
                    c2 = stringResource(R.string.goals_scenario_base_short),
                    c3 = stringResource(R.string.goals_scenario_fast_short),
                    c1Color = if (selectedScenario == PriceScenario.SLOW) goldAccent else mutedText,
                    c2Color = if (selectedScenario == PriceScenario.BASE) goldAccent else mutedText,
                    c3Color = if (selectedScenario == PriceScenario.FAST) goldAccent else mutedText,
                    selectedScenario = selectedScenario,
                    highlightBg = highlightBg,
                    mutedText = mutedText,
                    isHeader = true
                )
                HorizontalDivider(thickness = 1.dp, color = subtleBorder)
                ComparisonTableRow(
                    metric = stringResource(R.string.goals_summary_projected_grams),
                    c1 = GoalFormatters.formatGrams(slowProj.gramsByTarget),
                    c2 = GoalFormatters.formatGrams(baseProj.gramsByTarget),
                    c3 = GoalFormatters.formatGrams(fastProj.gramsByTarget),
                    c1Color = if (selectedScenario == PriceScenario.SLOW) goldAccent else primaryText,
                    c2Color = if (selectedScenario == PriceScenario.BASE) goldAccent else primaryText,
                    c3Color = if (selectedScenario == PriceScenario.FAST) goldAccent else primaryText,
                    selectedScenario = selectedScenario,
                    highlightBg = highlightBg,
                    mutedText = secondaryText
                )
                HorizontalDivider(thickness = 0.5.dp, color = subtleBorder.copy(alpha = 0.6f))
                ComparisonTableRow(
                    metric = stringResource(R.string.goals_summary_req_monthly),
                    c1 = GoalFormatters.formatMoney(slowProj.requiredMonthlyRupees, goal.currencyCode),
                    c2 = GoalFormatters.formatMoney(baseProj.requiredMonthlyRupees, goal.currencyCode),
                    c3 = GoalFormatters.formatMoney(fastProj.requiredMonthlyRupees, goal.currencyCode),
                    c1Color = if (selectedScenario == PriceScenario.SLOW) goldAccent else primaryText,
                    c2Color = if (selectedScenario == PriceScenario.BASE) goldAccent else primaryText,
                    c3Color = if (selectedScenario == PriceScenario.FAST) goldAccent else primaryText,
                    selectedScenario = selectedScenario,
                    highlightBg = highlightBg,
                    mutedText = secondaryText
                )
                HorizontalDivider(thickness = 0.5.dp, color = subtleBorder.copy(alpha = 0.6f))
                ComparisonTableRow(
                    metric = stringResource(R.string.goals_summary_est_rate),
                    c1 = GoalFormatters.formatWholeRate(slowProj.estRateAtTarget, goal.currencyCode),
                    c2 = GoalFormatters.formatWholeRate(baseProj.estRateAtTarget, goal.currencyCode),
                    c3 = GoalFormatters.formatWholeRate(fastProj.estRateAtTarget, goal.currencyCode),
                    c1Color = if (selectedScenario == PriceScenario.SLOW) goldAccent else secondaryText,
                    c2Color = if (selectedScenario == PriceScenario.BASE) goldAccent else secondaryText,
                    c3Color = if (selectedScenario == PriceScenario.FAST) goldAccent else secondaryText,
                    selectedScenario = selectedScenario,
                    highlightBg = highlightBg,
                    mutedText = secondaryText
                )
            }
        }

        // 6. Savings History Header
        item(key = "history_header") {
            Text(
                text = stringResource(R.string.goals_history_title),
                color = mutedText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (goal.contributions.isEmpty()) {
            item(key = "history_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(GoalCardShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.goals_history_empty),
                        color = mutedText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            items(items = goal.contributions, key = { it.id }) { contrib ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(GoalCardShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), GoalCardShape)
                        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "+${GoalFormatters.formatGrams(contrib.grams)}",
                            color = emeraldAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularNumStyle
                        )
                        Text(
                            text = stringResource(
                                R.string.goals_history_row_sub_fmt,
                                GoalFormatters.formatContributionDate(contrib.timestampMillis),
                                GoalFormatters.formatMoney(contrib.amountInr, contrib.currencyCode),
                                GoalFormatters.formatRate(contrib.ratePerGram, contrib.currencyCode),
                                contrib.purity.code
                            ),
                            color = secondaryText,
                            fontSize = 12.sp,
                            style = TabularNumStyle,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDeleteContribution(contrib.id) },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.goals_delete_entry_cd),
                            tint = redDelete
                        )
                    }
                }
            }
        }

        // 7. Disclaimer Footer + Live Rate Timestamp
        item(key = "disclaimer_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.goals_disclaimer_footer),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = stringResource(
                        R.string.goals_live_rate_updated_fmt,
                        goal.purity.code,
                        GoalFormatters.formatRate(evaluation.livePurityRatePerGram, goal.currencyCode),
                        GoalFormatters.formatUpdatedTime(rateUpdatedMillis)
                    ),
                    color = mutedText,
                    fontSize = 11.5.sp,
                    style = TabularNumStyle
                )
            }
        }
    }
}

@Composable
private fun StatusBadgeChip(
    label: String,
    accentColor: Color,
    isSuccess: Boolean
) {
    Row(
        modifier = Modifier
            .clip(GoalChipShape)
            .background(accentColor.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            style = TabularNumStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnimatedGoalProgressRing(
    animationKey: String,
    fraction: Float,
    ringColor: Color,
    trackColor: Color,
    textColor: Color,
    size: Dp,
    strokeWidth: Dp,
    percentFontSize: androidx.compose.ui.unit.TextUnit
) {
    var animStarted by remember(animationKey) { mutableStateOf(false) }
    LaunchedEffect(animationKey) {
        animStarted = true
    }
    val targetFraction = if (animStarted) fraction.coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "goalProgressRing"
    )
    val percentInt = (animatedFraction * 100f).roundToInt().coerceIn(0, 100)

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val pad = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedFraction,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$percentInt%",
            color = textColor,
            fontSize = percentFontSize,
            fontWeight = FontWeight.ExtraBold,
            style = TabularNumStyle
        )
    }
}

@Composable
private fun AccumulationProjectionChart(
    savedGrams: Double,
    planSeries: List<Double>,
    targetGrams: Double,
    targetLineLabel: String,
    targetMonthLabel: String,
    isFallingShort: Boolean,
    goldAccent: Color,
    emeraldAccent: Color,
    amberAccent: Color,
    mutedText: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val targetLabelStyle = remember(emeraldAccent) {
        TextStyle(
            color = emeraldAccent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        )
    }
    val monthMarkerStyle = remember(mutedText) {
        TextStyle(
            color = mutedText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padStart = 8.dp.toPx()
        val padEnd = 12.dp.toPx()
        val padTop = 18.dp.toPx()
        val padBottom = 22.dp.toPx()
        val plotW = (w - padStart - padEnd).coerceAtLeast(1f)
        val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

        val maxSeriesVal = planSeries.maxOrNull() ?: savedGrams
        val maxY = max(maxSeriesVal, max(targetGrams, savedGrams)).coerceAtLeast(1.0) * 1.12

        fun yFor(grams: Double): Float {
            val ratio = (grams / maxY).toFloat().coerceIn(0f, 1f)
            return padTop + plotH * (1f - ratio)
        }

        // Baseline & mid grid lines
        drawLine(
            color = gridColor,
            start = Offset(padStart, padTop + plotH),
            end = Offset(padStart + plotW, padTop + plotH),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(padStart, padTop + plotH * 0.5f),
            end = Offset(padStart + plotW, padTop + plotH * 0.5f),
            strokeWidth = 0.8.dp.toPx()
        )

        // Vertical marker at Target Month (right edge of plot timeline)
        val targetMonthX = padStart + plotW
        drawLine(
            color = mutedText.copy(alpha = 0.55f),
            start = Offset(targetMonthX, padTop),
            end = Offset(targetMonthX, padTop + plotH),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        )
        val monthMeasured = textMeasurer.measure(targetMonthLabel, style = monthMarkerStyle)
        drawText(
            textLayoutResult = monthMeasured,
            topLeft = Offset(
                x = (targetMonthX - monthMeasured.size.width).coerceAtLeast(padStart),
                y = padTop + plotH + 4.dp.toPx()
            )
        )

        // Horizontal dashed green Target weight line + label
        val targetY = yFor(targetGrams)
        val targetMeasured = textMeasurer.measure(targetLineLabel, style = targetLabelStyle)
        val targetLabelY = (targetY - targetMeasured.size.height - 2.dp.toPx()).coerceAtLeast(0f)

        // Light amber shortfall shading between Target line and Current Plan when falling short
        if (isFallingShort && planSeries.size >= 2) {
            val count = planSeries.size
            val gapPath = Path().apply {
                moveTo(padStart, targetY)
                lineTo(padStart + plotW, targetY)
                for (idx in (count - 1) downTo 0) {
                    val x = padStart + plotW * (idx.toFloat() / (count - 1))
                    val capped = planSeries[idx].coerceAtMost(targetGrams)
                    lineTo(x, yFor(capped))
                }
                close()
            }
            drawPath(
                path = gapPath,
                color = amberAccent.copy(alpha = 0.16f)
            )
        }

        // Draw target dashed green line + label
        drawLine(
            color = emeraldAccent,
            start = Offset(padStart, targetY),
            end = Offset(padStart + plotW, targetY),
            strokeWidth = 1.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
        drawText(
            textLayoutResult = targetMeasured,
            topLeft = Offset(
                x = (targetMonthX - targetMeasured.size.width - 6.dp.toPx()).coerceAtLeast(padStart + 4.dp.toPx()),
                y = targetLabelY
            )
        )

        // Line 1: Saved so far (solid gold horizontal reference at savedGrams)
        val savedY = yFor(savedGrams)
        drawLine(
            color = goldAccent,
            start = Offset(padStart, savedY),
            end = Offset(padStart + plotW, savedY),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Line 2: Current plan projection (dashed gold curve)
        if (planSeries.isNotEmpty()) {
            val planPath = Path()
            val count = planSeries.size
            planSeries.forEachIndexed { idx, value ->
                val x = if (count <= 1) padStart + plotW else padStart + plotW * (idx.toFloat() / (count - 1))
                val y = yFor(value)
                if (idx == 0) planPath.moveTo(x, y) else planPath.lineTo(x, y)
            }
            drawPath(
                path = planPath,
                color = goldAccent,
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f), 0f)
                )
            )
        }
    }
}

@Composable
private fun ChartLineLegendItem(
    color: Color,
    dashed: Boolean,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 16.dp, height = 6.dp)) {
            drawLine(
                color = color,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f) else null
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    recessedSurface: Color,
    mutedText: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(GoalChipShape)
            .background(recessedSurface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            color = mutedText,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TabularNumStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ComparisonTableRow(
    metric: String,
    c1: String,
    c2: String,
    c3: String,
    c1Color: Color,
    c2Color: Color,
    c3Color: Color,
    selectedScenario: PriceScenario,
    highlightBg: Color,
    mutedText: Color,
    isHeader: Boolean = false
) {
    val fontSize = if (isHeader) 11.sp else 12.sp
    val metricWeight = 0.40f
    val colWeight = 0.20f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = metric,
            color = mutedText,
            fontSize = fontSize,
            fontWeight = if (isHeader) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(metricWeight)
                .padding(vertical = 8.dp, horizontal = 4.dp)
        )
        Box(
            modifier = Modifier
                .weight(colWeight)
                .fillMaxHeight()
                .background(if (selectedScenario == PriceScenario.SLOW) highlightBg else Color.Transparent)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = c1,
                color = c1Color,
                fontSize = fontSize,
                fontWeight = if (selectedScenario == PriceScenario.SLOW || isHeader) FontWeight.Bold else FontWeight.SemiBold,
                style = TabularNumStyle,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(colWeight)
                .fillMaxHeight()
                .background(if (selectedScenario == PriceScenario.BASE) highlightBg else Color.Transparent)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = c2,
                color = c2Color,
                fontSize = fontSize,
                fontWeight = if (selectedScenario == PriceScenario.BASE || isHeader) FontWeight.Bold else FontWeight.SemiBold,
                style = TabularNumStyle,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(colWeight)
                .fillMaxHeight()
                .background(if (selectedScenario == PriceScenario.FAST) highlightBg else Color.Transparent)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = c3,
                color = c3Color,
                fontSize = fontSize,
                fontWeight = if (selectedScenario == PriceScenario.FAST || isHeader) FontWeight.Bold else FontWeight.SemiBold,
                style = TabularNumStyle,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorBottomSheet(
    isEditing: Boolean,
    currencyCode: String,
    name: String,
    onNameChange: (String) -> Unit,
    targetGramsText: String,
    onTargetGramsChange: (String) -> Unit,
    purity: GoalPurity,
    onPurityChange: (GoalPurity) -> Unit,
    targetYear: Int,
    targetMonth: Int,
    onTargetMonthChange: (YearMonth) -> Unit,
    plannedMonthlyText: String,
    onPlannedMonthlyChange: (String) -> Unit,
    savedGrams: Double,
    live24kPerGram: Double,
    purityRates: Map<GoalPurity, Double>,
    nowMonth: YearMonth,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val suggestions = listOf(
        stringResource(R.string.goals_suggestion_wedding),
        stringResource(R.string.goals_suggestion_child),
        stringResource(R.string.goals_suggestion_dhanteras),
        stringResource(R.string.goals_suggestion_akshaya),
        stringResource(R.string.goals_suggestion_gift)
    )
    val quickGrams = remember { listOf(10, 25, 50, 100) }
    val selectedTargetYm = remember(targetYear, targetMonth) {
        YearMonth.of(targetYear, targetMonth)
    }
    val minFutureMonth = remember(nowMonth) { nowMonth.plusMonths(1) }
    val canStepMinus1Y = !selectedTargetYm.minusYears(1).isBefore(minFutureMonth)
    val canStepMinus1M = !selectedTargetYm.minusMonths(1).isBefore(minFutureMonth)

    val parsedGrams = targetGramsText.toDoubleOrNull() ?: 0.0
    val parsedMonthly = plannedMonthlyText.toDoubleOrNull() ?: 0.0
    val isNameValid = name.trim().isNotEmpty()
    val isGramsValid = parsedGrams > 0.0
    val isMonthlyValid = parsedMonthly > 0.0
    val isMonthFuture = selectedTargetYm.isAfter(nowMonth)
    val isSaveEnabled = isNameValid && isGramsValid && isMonthlyValid && isMonthFuture

    val baseHintRupees = remember(parsedGrams, savedGrams, purity, live24kPerGram, purityRates, selectedTargetYm, nowMonth) {
        if (parsedGrams > 0.0) {
            GoalProjectionEngine.requiredMonthlyForBase(
                targetGrams = parsedGrams,
                savedGrams = savedGrams,
                purity = purity,
                live24kPerGram = live24kPerGram,
                targetMonth = selectedTargetYm,
                nowMonth = nowMonth,
                explicitPurityRate = purityRates[purity]
            )
        } else {
            0.0
        }
    }

    val chipsScrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cardSurface,
        shape = GoalSheetShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(
                    if (isEditing) R.string.goals_editor_edit_title else R.string.goals_editor_new_title
                ),
                color = primaryText,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.goals_editor_name_label)) },
                placeholder = { Text(stringResource(R.string.goals_editor_name_hint)) },
                supportingText = if (!isNameValid) {
                    {
                        Text(
                            text = stringResource(R.string.goals_editor_validation_name),
                            color = mutedText,
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = goldAccent,
                    focusedLabelColor = goldAccent,
                    unfocusedTextColor = primaryText,
                    focusedTextColor = primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick-pick chip row with right-edge scroll fade
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(chipsScrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { label ->
                        val chipSelected = name.trim().equals(label, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(GoalChipShape)
                                .background(if (chipSelected) goldAccent.copy(alpha = 0.20f) else recessedSurface)
                                .border(
                                    BorderStroke(1.dp, if (chipSelected) goldAccent else subtleBorder),
                                    GoalChipShape
                                )
                                .clickable { onNameChange(label) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (chipSelected) goldAccent else secondaryText,
                                fontSize = 12.5.sp,
                                fontWeight = if (chipSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                }

                if (chipsScrollState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(36.dp)
                            .height(48.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, cardSurface)
                                )
                            )
                    )
                }
            }

            OutlinedTextField(
                value = targetGramsText,
                onValueChange = onTargetGramsChange,
                label = { Text(stringResource(R.string.goals_editor_grams_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TabularNumStyle,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = goldAccent,
                    focusedLabelColor = goldAccent,
                    unfocusedTextColor = primaryText,
                    focusedTextColor = primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickGrams.forEach { gVal ->
                    val selected = targetGramsText == gVal.toString()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(GoalChipShape)
                            .background(if (selected) goldAccent.copy(alpha = 0.2f) else recessedSurface)
                            .border(
                                BorderStroke(1.dp, if (selected) goldAccent else subtleBorder),
                                GoalChipShape
                            )
                            .clickable { onTargetGramsChange(gVal.toString()) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$gVal g",
                            color = if (selected) goldAccent else secondaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TabularNumStyle
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.goals_editor_purity_label),
                color = mutedText,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalPurity.entries.forEach { itemPurity ->
                    val selected = itemPurity == purity
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(GoalChipShape)
                            .background(if (selected) goldAccent.copy(alpha = 0.2f) else recessedSurface)
                            .border(
                                BorderStroke(1.dp, if (selected) goldAccent else subtleBorder),
                                GoalChipShape
                            )
                            .clickable { onPurityChange(itemPurity) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = itemPurity.code,
                            color = if (selected) goldAccent else secondaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.goals_editor_target_month_label),
                color = mutedText,
                fontSize = 12.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(GoalChipShape)
                    .background(recessedSurface)
                    .border(BorderStroke(1.dp, subtleBorder), GoalChipShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StepperMiniBtn(
                    label = stringResource(R.string.goals_step_minus_1y),
                    goldAccent = goldAccent,
                    enabled = canStepMinus1Y,
                    onClick = { onTargetMonthChange(selectedTargetYm.minusYears(1)) }
                )
                StepperMiniBtn(
                    label = stringResource(R.string.goals_step_minus_1m),
                    goldAccent = goldAccent,
                    enabled = canStepMinus1M,
                    onClick = { onTargetMonthChange(selectedTargetYm.minusMonths(1)) }
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = GoalFormatters.formatYearMonth(selectedTargetYm),
                        color = primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        style = TabularNumStyle
                    )
                }
                StepperMiniBtn(
                    label = stringResource(R.string.goals_step_plus_1m),
                    goldAccent = goldAccent,
                    enabled = true,
                    onClick = { onTargetMonthChange(selectedTargetYm.plusMonths(1)) }
                )
                StepperMiniBtn(
                    label = stringResource(R.string.goals_step_plus_1y),
                    goldAccent = goldAccent,
                    enabled = true,
                    onClick = { onTargetMonthChange(selectedTargetYm.plusYears(1)) }
                )
            }

            val amountFormatters = LocaleFormatters.forLocaleAndCurrency(
                LocalLocaleFormatters.current.baseLocale, currencyCode
            )
            val monthlyInput = rememberAmountInput(
                plannedMonthlyText, onPlannedMonthlyChange, maxDecimals = 0, maxIntegerDigits = 9
            )
            OutlinedTextField(
                value = monthlyInput.value,
                onValueChange = monthlyInput.onValueChange,
                visualTransformation = rememberAmountTransformation(amountFormatters),
                supportingText = {
                    AmountInWords(plannedMonthlyText, perMonth = true, formatters = amountFormatters, color = mutedText)
                },
                label = { Text(stringResource(R.string.goals_editor_monthly_label, GoalFormatters.currencyLabel(currencyCode))) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TabularNumStyle.forAmountInput(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = goldAccent,
                    focusedLabelColor = goldAccent,
                    unfocusedTextColor = primaryText,
                    focusedTextColor = primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(
                    R.string.goals_editor_base_hint_fmt,
                    GoalFormatters.formatMoney(baseHintRupees, currencyCode)
                ),
                color = goldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                style = TabularNumStyle
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = GoalChipShape,
                    border = BorderStroke(1.dp, subtleBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = secondaryText),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(text = stringResource(R.string.goals_cancel_btn))
                }
                Button(
                    onClick = onConfirm,
                    enabled = isSaveEnabled,
                    shape = GoalChipShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF111114),
                        disabledContainerColor = recessedSurface,
                        disabledContentColor = mutedText
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.goals_save_btn),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperMiniBtn(
    label: String,
    goldAccent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(GoalChipShape)
            .background(goldAccent.copy(alpha = if (enabled) 0.14f else 0.05f))
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = goldAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            style = TabularNumStyle
        )
    }
}

@Composable
private fun AddSavingsDialog(
    goal: GoldGoal,
    purityRate: Double,
    byMoneyMode: Boolean,
    onModeChange: (Boolean) -> Unit,
    inputText: String,
    onInputChange: (String) -> Unit,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val numeric = inputText.toDoubleOrNull() ?: 0.0
    val previewGrams = if (byMoneyMode && purityRate > 0.0) numeric / purityRate else numeric
    val previewRupees = if (!byMoneyMode && purityRate > 0.0) numeric * purityRate else numeric

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardSurface,
        shape = GoalCardShape,
        title = {
            Text(
                text = stringResource(R.string.goals_add_dialog_title),
                color = primaryText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(GoalChipShape)
                            .background(if (byMoneyMode) goldAccent.copy(alpha = 0.2f) else recessedSurface)
                            .border(
                                BorderStroke(1.dp, if (byMoneyMode) goldAccent else subtleBorder),
                                GoalChipShape
                            )
                            .clickable { onModeChange(true) }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                R.string.goals_add_mode_money,
                                GoalFormatters.currencyLabel(goal.currencyCode)
                            ),
                            color = if (byMoneyMode) goldAccent else secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(GoalChipShape)
                            .background(if (!byMoneyMode) goldAccent.copy(alpha = 0.2f) else recessedSurface)
                            .border(
                                BorderStroke(1.dp, if (!byMoneyMode) goldAccent else subtleBorder),
                                GoalChipShape
                            )
                            .clickable { onModeChange(false) }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.goals_add_mode_gold),
                            color = if (!byMoneyMode) goldAccent else secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val amountFormatters = LocaleFormatters.forLocaleAndCurrency(
                    LocalLocaleFormatters.current.baseLocale, goal.currencyCode
                )
                val savingsInput = rememberAmountInput(
                    inputText, onInputChange, maxDecimals = if (byMoneyMode) 0 else 2, maxIntegerDigits = 9
                )
                val grouping = rememberAmountTransformation(amountFormatters)
                OutlinedTextField(
                    value = savingsInput.value,
                    onValueChange = savingsInput.onValueChange,
                    visualTransformation = if (byMoneyMode) grouping else VisualTransformation.None,
                    supportingText = if (byMoneyMode) {
                        { AmountInWords(inputText, formatters = amountFormatters, color = mutedText) }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            if (byMoneyMode) {
                                stringResource(
                                    R.string.goals_add_amount_label,
                                    GoalFormatters.currencyLabel(goal.currencyCode)
                                )
                            } else {
                                stringResource(R.string.goals_add_grams_label)
                            }
                        )
                    },
                    singleLine = true,
                    textStyle = TabularNumStyle.forAmountInput(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (byMoneyMode) KeyboardType.Number else KeyboardType.Decimal
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldAccent,
                        focusedLabelColor = goldAccent,
                        unfocusedTextColor = primaryText,
                        focusedTextColor = primaryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (byMoneyMode) {
                        stringResource(
                            R.string.goals_add_preview_money_fmt,
                            GoalFormatters.formatGrams(previewGrams),
                            goal.purity.code,
                            GoalFormatters.formatRate(purityRate, goal.currencyCode)
                        )
                    } else {
                        stringResource(
                            R.string.goals_add_preview_gold_fmt,
                            GoalFormatters.formatMoney(previewRupees, goal.currencyCode),
                            GoalFormatters.formatRate(purityRate, goal.currencyCode)
                        )
                    },
                    color = emeraldAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TabularNumStyle
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = numeric > 0.0,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.goals_add_btn),
                    color = if (numeric > 0.0) goldAccent else mutedText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.goals_cancel_btn),
                    color = mutedText
                )
            }
        }
    )
}

private fun trimDecimal(value: Double, maxDecimals: Int): String {
    val formatted = String.format(Locale.US, "%.${maxDecimals}f", value)
    return if (formatted.contains('.')) {
        formatted.trimEnd('0').trimEnd('.')
    } else {
        formatted
    }
}

private fun sanitizeGoalDecimal(raw: String, maxDecimals: Int): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (maxDecimals > 0 && decimals < maxDecimals) {
                        sb.append(ch)
                        decimals++
                    }
                } else if (sb.length < 9) {
                    sb.append(ch)
                }
            }
            ch == '.' && maxDecimals > 0 && !seenDot -> {
                if (sb.isEmpty()) sb.append('0')
                sb.append('.')
                seenDot = true
            }
        }
    }
    return sb.toString()
}
