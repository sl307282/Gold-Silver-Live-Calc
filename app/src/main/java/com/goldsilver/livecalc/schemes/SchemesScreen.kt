package com.goldsilver.livecalc.schemes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.data.repository.DisplayPrices
import com.goldsilver.livecalc.data.repository.PriceRepository
import com.goldsilver.livecalc.goals.GoalPurity
import com.goldsilver.livecalc.goals.PriceScenario
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Tracks jeweller savings schemes and compares them with saving the money or buying gold yourself. */
@Composable
fun SchemesScreen(
    goldSilverViewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.title_jeweller_schemes),
    headerTabs: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    val schemesViewModel: SchemesViewModel = viewModel(factory = SchemesViewModel.factory(context))
    val schemes by schemesViewModel.schemes.collectAsStateWithLifecycle()
    val settings by schemesViewModel.comparisonSettings.collectAsStateWithLifecycle()
    val rawRates by goldSilverViewModel.rawMarketRates.collectAsStateWithLifecycle()
    val inrPrices = remember(rawRates) { PriceRepository.deriveDisplayPrices(rawRates, "INR") }

    val colors = schemeColors()
    val format = rememberSchemeFormat()
    val today = LocalDate.now()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCompare by rememberSaveable { mutableStateOf(false) }
    var scenario by rememberSaveable { mutableStateOf(PriceScenario.BASE) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable(stateSaver = SchemeDraft.StateSaver) { mutableStateOf(SchemeDraft()) }
    var paymentSchemeId by rememberSaveable { mutableStateOf<String?>(null) }
    var paymentInstalment by rememberSaveable { mutableIntStateOf(0) }

    val selected = schemes?.firstOrNull { it.id == selectedId }
    val isSubPage = selected != null || showCompare
    // Each page starts at its top, with the header open.
    val pageKey = selected?.id ?: if (showCompare) "compare" else "list"
    val listState = rememberSaveable(pageKey, saver = LazyListState.Saver) { LazyListState() }
    val collapseFraction by remember(listState, isSubPage) {
        derivedStateOf {
            when {
                !isSubPage -> 0f
                listState.firstVisibleItemIndex > 0 -> 1f
                else -> (listState.firstVisibleItemScrollOffset / 110f).coerceIn(0f, 1f)
            }
        }
    }
    // In between, the button shrinks to its icon so that it does not hide the numbers behind it.
    val isFabExpanded by remember(listState) {
        derivedStateOf {
            val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            atTop || !listState.canScrollForward
        }
    }
    val navigateUp: () -> Unit = {
        // Compare stays open underneath a scheme that was opened from it.
        if (selected != null) selectedId = null else showCompare = false
    }
    BackHandler(enabled = isSubPage, onBack = navigateUp)

    val openEditor: (JewellerScheme?) -> Unit = { scheme ->
        editingId = scheme?.id
        draft = scheme?.let { SchemeDraft.from(it.terms) } ?: SchemeDraft()
        showEditor = true
    }
    val deleteWithUndo: (JewellerScheme) -> Unit = { scheme ->
        schemesViewModel.softDeleteScheme(scheme.id)
        selectedId = null
        val message = context.getString(R.string.goals_deleted_snackbar_fmt, scheme.terms.name)
        val undo = context.getString(R.string.goals_undo_btn)
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(message, undo, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) schemesViewModel.restoreScheme(scheme.id)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.screen,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState, Modifier.navigationBarsPadding()) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.card,
                    contentColor = colors.text,
                    actionColor = colors.gold,
                    shape = SchemeChipShape
                )
            }
        },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.screen)
                    .statusBarsPadding()
            ) {
                SchemesTopBar(
                    title = when {
                        selected != null -> selected.terms.name
                        showCompare -> stringResource(R.string.schemes_compare_title)
                        else -> title
                    },
                    colors = colors,
                    collapseFraction = collapseFraction,
                    onBack = if (isSubPage) navigateUp else onBack,
                    onEdit = selected?.let { { openEditor(it) } },
                    onDelete = selected?.let { { deleteWithUndo(it) } }
                )
                if (!isSubPage) headerTabs()
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.border,
                    modifier = Modifier.graphicsLayer { alpha = if (isSubPage) collapseFraction else 1f }
                )
            }
        },
        floatingActionButton = {
            val nextInstalment = selected?.let { scheme ->
                val paid = scheme.payments.mapTo(HashSet()) { it.instalmentNumber }
                (1..scheme.terms.instalments).firstOrNull { it !in paid }
            }
            when {
                selected != null && !selected.terms.isJoined -> SchemesFab(
                    label = stringResource(R.string.schemes_start_tracking_btn),
                    isExpanded = isFabExpanded,
                    colors = colors,
                    onClick = { openEditor(selected.copy(terms = selected.terms.copy(isJoined = true))) }
                )
                selected != null && nextInstalment != null -> SchemesFab(
                    label = stringResource(R.string.schemes_record_btn),
                    isExpanded = isFabExpanded,
                    colors = colors,
                    onClick = {
                        paymentInstalment = nextInstalment
                        paymentSchemeId = selected.id
                    }
                )
                selected == null && !showCompare && !schemes.isNullOrEmpty() -> SchemesFab(
                    label = stringResource(R.string.schemes_add_fab),
                    isExpanded = isFabExpanded,
                    colors = colors,
                    onClick = { openEditor(null) }
                )
            }
        }
    ) { innerPadding ->
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding())
        val contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navInset + FabClearance)
        val list = schemes

        when {
            list == null -> Unit
            selected != null -> SchemeDetail(
                scheme = selected,
                purityRate = inrPrices.rateFor(selected.terms.purity),
                scenario = scenario,
                onScenarioChange = { scenario = it },
                settings = settings,
                onSettingsChange = schemesViewModel::updateComparisonSettings,
                today = today,
                colors = colors,
                format = format,
                listState = listState,
                contentPadding = contentPadding,
                onDeletePayment = schemesViewModel::deletePayment,
                modifier = contentModifier
            )
            list.isEmpty() -> SchemesEmptyState(colors, { openEditor(null) }, contentModifier)
            showCompare -> SchemesCompare(
                schemes = list,
                prices = inrPrices,
                scenario = scenario,
                onScenarioChange = { scenario = it },
                settings = settings,
                onSettingsChange = schemesViewModel::updateComparisonSettings,
                colors = colors,
                format = format,
                listState = listState,
                contentPadding = contentPadding,
                onOpen = { selectedId = it },
                modifier = contentModifier
            )
            else -> SchemesList(
                schemes = list,
                prices = inrPrices,
                today = today,
                colors = colors,
                format = format,
                listState = listState,
                contentPadding = contentPadding,
                onOpen = { selectedId = it },
                onCompare = { showCompare = true },
                modifier = contentModifier
            )
        }
    }

    if (showEditor) {
        val editing = schemes?.firstOrNull { it.id == editingId }
        SchemeEditorSheet(
            editing = editing,
            draft = draft,
            onDraftChange = { draft = it },
            colors = colors,
            format = format,
            onDismiss = { showEditor = false },
            onSave = { terms ->
                if (editing != null) {
                    schemesViewModel.updateScheme(editing, terms)
                } else {
                    selectedId = schemesViewModel.createScheme(terms)
                }
                showEditor = false
            }
        )
    }

    schemes?.firstOrNull { it.id == paymentSchemeId }?.let { scheme ->
        RecordPaymentDialog(
            scheme = scheme,
            instalmentNumber = paymentInstalment,
            liveRate = inrPrices.rateFor(scheme.terms.purity).takeUnless { inrPrices.isFromFallback },
            today = today,
            colors = colors,
            format = format,
            onDismiss = { paymentSchemeId = null },
            onSave = { paidOn, amount, rate ->
                schemesViewModel.recordPayment(scheme.id, paymentInstalment, paidOn, amount, rate)
                paymentSchemeId = null
            }
        )
    }
}

/** Button height, its 16dp margin, and 24dp of air, so the last row scrolls clear of the button. */
private val FabClearance = 96.dp

internal fun DisplayPrices.rateFor(purity: GoalPurity): Double = when (purity) {
    GoalPurity.GOLD_24K -> gold24kPerGram
    GoalPurity.GOLD_22K -> gold22kPerGram
    GoalPurity.GOLD_18K -> gold18kPerGram
}.toDouble()

@Composable
private fun SchemesTopBar(
    title: String,
    colors: SchemeColors,
    collapseFraction: Float,
    onBack: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = lerp(52.dp, 48.dp, collapseFraction))
            .padding(start = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.btn_back), tint = colors.text)
        }
        Text(
            text = title,
            color = colors.text,
            fontSize = lerp(20.sp, 16.sp, collapseFraction),
            lineHeight = lerp(28.sp, 21.sp, collapseFraction),
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp, top = 3.dp, bottom = 3.dp)
        )
        if (onEdit != null) {
            IconButton(onClick = onEdit, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(Icons.Rounded.Edit, stringResource(R.string.schemes_edit_cd), tint = colors.gold)
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.schemes_delete_cd), tint = colors.delete)
            }
        }
    }
}

@Composable
private fun SchemesFab(label: String, isExpanded: Boolean, colors: SchemeColors, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = isExpanded,
        containerColor = colors.gold,
        contentColor = OnGold,
        shape = SchemeChipShape,
        // The extended FAB hides its text from screen readers, so the icon carries the label.
        icon = { Icon(Icons.Rounded.Add, contentDescription = label) },
        text = { Text(text = label, fontWeight = FontWeight.Bold) },
        modifier = Modifier
            .navigationBarsPadding()
            .testTag("schemes_fab")
    )
}

@Composable
private fun SchemesEmptyState(colors: SchemeColors, onAdd: () -> Unit, modifier: Modifier) {
    Column(modifier = modifier.padding(24.dp), verticalArrangement = Arrangement.Center) {
        SchemeCard(colors) {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Text(
                text = stringResource(R.string.schemes_empty_title),
                color = colors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.schemes_empty_body),
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            SchemePrimaryButton(
                label = stringResource(R.string.schemes_add_first_btn),
                colors = colors,
                onClick = onAdd,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun SchemesList(
    schemes: List<JewellerScheme>,
    prices: DisplayPrices,
    today: LocalDate,
    colors: SchemeColors,
    format: SchemeFormat,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpen: (String) -> Unit,
    onCompare: () -> Unit,
    modifier: Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "compare") {
            OutlinedButton(
                onClick = onCompare,
                shape = SchemeChipShape,
                border = BorderStroke(1.dp, colors.gold),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("schemes_compare")
            ) {
                Text(stringResource(R.string.schemes_compare_title), fontWeight = FontWeight.Bold)
            }
        }
        items(schemes, key = { it.id }) { scheme ->
            val progress = SchemeEngine.progress(scheme, prices.rateFor(scheme.terms.purity), today)
            SchemeCard(
                colors = colors,
                modifier = Modifier
                    .clip(SchemeCardShape)
                    .clickable { onOpen(scheme.id) }
            ) {
                SchemeNameAndStatus(scheme, progress, colors, format)
                SchemeProgressSummary(scheme, progress, colors, format)
            }
        }
    }
}

@Composable
private fun SchemeNameAndStatus(
    scheme: JewellerScheme,
    progress: SchemeProgress,
    colors: SchemeColors,
    format: SchemeFormat
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = scheme.terms.name,
            color = colors.text,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        SchemeStatusBadge(progress, colors, format)
    }
}

@Composable
private fun SchemeStatusBadge(progress: SchemeProgress, colors: SchemeColors, format: SchemeFormat) {
    when (progress.status) {
        SchemeStatus.CONSIDERING ->
            SchemeBadge(stringResource(R.string.schemes_status_considering), colors.textSecondary)
        SchemeStatus.ON_TRACK ->
            SchemeBadge(stringResource(R.string.goals_status_on_track), colors.positive)
        SchemeStatus.COMPLETED ->
            SchemeBadge(stringResource(R.string.goals_status_completed), colors.positive)
        SchemeStatus.BEHIND ->
            SchemeBadge(
                pluralStringResource(
                    R.plurals.schemes_overdue_plurals, progress.overdueCount, format.number(progress.overdueCount)
                ),
                colors.warning
            )
    }
}

/** Grams mean little without the purity: "17.39 g · 22K". */
@Composable
private fun withPurity(text: String, terms: SchemeTerms): String =
    stringResource(R.string.schemes_grams_purity_fmt, text, terms.purity.code)

@Composable
private fun SchemeProgressSummary(
    scheme: JewellerScheme,
    progress: SchemeProgress,
    colors: SchemeColors,
    format: SchemeFormat
) {
    val terms = scheme.terms
    Text(
        text = stringResource(
            R.string.schemes_type_and_monthly_fmt,
            withPurity(
                stringResource(
                    if (terms.type == SchemeType.CASH_BONUS) R.string.schemes_type_bonus else R.string.schemes_type_gold
                ),
                terms
            ),
            format.money(terms.monthlyInr)
        ),
        color = colors.textSecondary,
        fontSize = 13.sp,
        style = SchemeNumberStyle
    )
    if (!terms.isJoined) return

    LinearProgressIndicator(
        progress = { progress.paidCount.toFloat() / terms.instalments },
        color = if (progress.status == SchemeStatus.BEHIND) colors.warning else colors.positive,
        trackColor = colors.recessed,
        drawStopIndicator = {},
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = stringResource(
            R.string.schemes_progress_fmt,
            format.number(progress.paidCount),
            format.number(terms.instalments)
        ),
        color = colors.textSecondary,
        fontSize = 12.5.sp,
        style = SchemeNumberStyle
    )
    if (progress.nextInstalment != null && progress.nextDueDate != null) {
        Text(
            text = stringResource(
                R.string.schemes_next_due_fmt,
                format.number(progress.nextInstalment),
                format.date(progress.nextDueDate)
            ),
            color = if (progress.overdueCount > 0) colors.warning else colors.textMuted,
            fontSize = 12.5.sp,
            style = SchemeNumberStyle
        )
    }
}

@Composable
private fun SchemeDetail(
    scheme: JewellerScheme,
    purityRate: Double,
    scenario: PriceScenario,
    onScenarioChange: (PriceScenario) -> Unit,
    settings: ComparisonSettings,
    onSettingsChange: (ComparisonSettings) -> Unit,
    today: LocalDate,
    colors: SchemeColors,
    format: SchemeFormat,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onDeletePayment: (String) -> Unit,
    modifier: Modifier
) {
    val terms = scheme.terms
    val isGold = terms.type == SchemeType.GOLD_WEIGHT
    val progress = remember(scheme, purityRate, today, scenario) {
        SchemeEngine.progress(scheme, purityRate, today, scenario)
    }
    val comparison = remember(terms, purityRate, scenario, settings) {
        SchemeEngine.compare(terms, purityRate, scenario, settings)
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "progress") {
            SchemeCard(colors) {
                SchemeNameAndStatus(scheme, progress, colors, format)
                SchemeProgressSummary(scheme, progress, colors, format)
                if (terms.isJoined) {
                    HorizontalDivider(color = colors.border)
                    SchemeValueRow(stringResource(R.string.schemes_total_paid), format.money(progress.paidInr), colors)
                    if (isGold) {
                        SchemeValueRow(
                            stringResource(R.string.schemes_gold_saved),
                            withPurity(format.grams(progress.savedGrams), terms),
                            colors
                        )
                    }
                    SchemeValueRow(
                        stringResource(R.string.schemes_matures_on), format.date(terms.maturityDate), colors
                    )
                    if (isGold) {
                        SchemeValueRow(
                            stringResource(R.string.schemes_expected_gold),
                            withPurity(format.grams(progress.expectedGrams), terms),
                            colors
                        )
                    }
                    SchemeValueRow(
                        stringResource(R.string.schemes_expected_value),
                        format.money(progress.expectedValueInr),
                        colors
                    )
                    Text(
                        text = stringResource(R.string.schemes_expected_note),
                        color = colors.textMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        item(key = "comparison") {
            SchemeCard(colors) {
                SchemeSectionTitle(stringResource(R.string.schemes_vs_title), colors)
                SchemeVerdict(comparison, colors, format)
                SchemeScenarioPicker(scenario, colors, onScenarioChange)
                ComparisonSettingsFields(settings, onSettingsChange, colors, format)
                ComparisonRow(
                    label = null,
                    scheme = stringResource(R.string.schemes_col_scheme),
                    cash = stringResource(R.string.schemes_col_cash),
                    monthly = stringResource(R.string.schemes_col_diy),
                    colors = colors
                )
                ComparisonRow(
                    label = stringResource(R.string.schemes_row_pay),
                    scheme = format.money(comparison.totalPaidInr),
                    cash = format.money(comparison.totalPaidInr),
                    monthly = format.money(comparison.totalPaidInr),
                    colors = colors
                )
                ComparisonRow(
                    label = stringResource(R.string.schemes_row_bonus),
                    scheme = format.money(terms.bonusInr),
                    cash = format.money(comparison.cashInterestInr),
                    monthly = format.money(0.0),
                    colors = colors
                )
                ComparisonRow(
                    label = stringResource(R.string.schemes_row_making),
                    scheme = format.percent(comparison.schemeMakingPercent),
                    cash = format.percent(terms.makingPercent),
                    monthly = format.percent(terms.makingPercent),
                    colors = colors
                )
                ComparisonRow(
                    label = stringResource(R.string.schemes_row_gst),
                    scheme = format.percent(SchemeEngine.GST_RATE * 100),
                    cash = format.percent(SchemeEngine.GST_RATE * 100),
                    monthly = format.percent(settings.exchangeGstPercent),
                    colors = colors
                )
                ComparisonRow(
                    label = withPurity(stringResource(R.string.schemes_row_jewellery), terms),
                    scheme = format.grams(comparison.schemeJewelleryGrams),
                    cash = format.grams(comparison.cashJewelleryGrams),
                    monthly = format.grams(comparison.monthlyJewelleryGrams),
                    colors = colors
                )
                HorizontalDivider(color = colors.border)
                SchemeValueRow(
                    stringResource(R.string.schemes_rate_today_fmt, terms.purity.code),
                    format.rate(purityRate),
                    colors
                )
                SchemeValueRow(
                    stringResource(R.string.schemes_rate_maturity_fmt, terms.purity.code),
                    format.rate(comparison.rateAtMaturity),
                    colors
                )
                SchemeAssumptions(colors)
                SchemeDisclaimer(colors)
            }
        }

        if (terms.isJoined) {
            item(key = "payments_title") {
                SchemeSectionTitle(stringResource(R.string.schemes_payments_title), colors)
            }
            if (scheme.payments.isEmpty()) {
                item(key = "payments_empty") {
                    Text(
                        text = stringResource(R.string.schemes_payments_empty),
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
            items(scheme.payments, key = { it.id }) { payment ->
                PaymentRow(payment, terms, colors, format) { onDeletePayment(payment.id) }
            }
        }
    }
}

@Composable
private fun PaymentRow(
    payment: SchemePayment,
    terms: SchemeTerms,
    colors: SchemeColors,
    format: SchemeFormat,
    onDelete: () -> Unit
) {
    SchemeCard(colors) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.schemes_instalment_fmt, format.number(payment.instalmentNumber)),
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(text = format.date(payment.paidOn), color = colors.textMuted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = format.money(payment.amountInr),
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    style = SchemeNumberStyle
                )
                if (terms.type == SchemeType.GOLD_WEIGHT) {
                    Text(
                        text = withPurity(format.grams(payment.grams), terms),
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        style = SchemeNumberStyle
                    )
                    Text(
                        text = format.rate(payment.ratePerGram),
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        style = SchemeNumberStyle
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    stringResource(R.string.schemes_delete_payment_cd),
                    tint = colors.delete
                )
            }
        }
    }
}

/** The label sits above the numbers so that a long translation never squeezes a crore amount. */
@Composable
private fun ComparisonRow(
    label: String?,
    scheme: String,
    cash: String,
    monthly: String,
    colors: SchemeColors
) {
    val isHeader = label == null
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (label != null) {
            Text(label, color = colors.textSecondary, fontSize = 12.5.sp, lineHeight = 18.sp)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(scheme, cash, monthly).forEach { value ->
                if (isHeader) {
                    Text(
                        text = value,
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    BasicText(
                        text = value,
                        style = LocalTextStyle.current.merge(SchemeNumberStyle).copy(
                            color = colors.text,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SchemeAssumptions(colors: SchemeColors) {
    Text(
        text = stringResource(R.string.schemes_assumptions),
        color = colors.textMuted,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )
}

@Composable
private fun SchemesCompare(
    schemes: List<JewellerScheme>,
    prices: DisplayPrices,
    scenario: PriceScenario,
    onScenarioChange: (PriceScenario) -> Unit,
    settings: ComparisonSettings,
    onSettingsChange: (ComparisonSettings) -> Unit,
    colors: SchemeColors,
    format: SchemeFormat,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onOpen: (String) -> Unit,
    modifier: Modifier
) {
    val ranked = remember(schemes, prices, scenario, settings) {
        schemes
            .map { it to SchemeEngine.compare(it.terms, prices.rateFor(it.terms.purity), scenario, settings) }
            .sortedByDescending { (_, comparison) -> comparison.benefitPercent }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.schemes_compare_body),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                SchemeScenarioPicker(scenario, colors, onScenarioChange)
                ComparisonSettingsFields(settings, onSettingsChange, colors, format)
            }
        }
        items(ranked, key = { (scheme, _) -> scheme.id }) { (scheme, comparison) ->
            val isBest = ranked.size > 1 && scheme.id == ranked.first().first.id && comparison.extraGrams > 0
            SchemeCard(
                colors = colors,
                modifier = Modifier
                    .clip(SchemeCardShape)
                    .clickable { onOpen(scheme.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = scheme.terms.name,
                        color = colors.text,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isBest) SchemeBadge(stringResource(R.string.schemes_best_value), colors.positive)
                }
                SchemeVerdict(comparison, colors, format)
                SchemeValueRow(
                    stringResource(R.string.schemes_row_pay), format.money(comparison.totalPaidInr), colors
                )
                SchemeValueRow(
                    stringResource(R.string.schemes_row_jewellery),
                    withPurity(format.grams(comparison.schemeJewelleryGrams), scheme.terms),
                    colors
                )
                SchemeValueRow(
                    stringResource(R.string.schemes_option_cash),
                    format.grams(comparison.cashJewelleryGrams),
                    colors
                )
                SchemeValueRow(
                    stringResource(R.string.schemes_option_monthly),
                    format.grams(comparison.monthlyJewelleryGrams),
                    colors
                )
            }
        }
        item(key = "notes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SchemeAssumptions(colors)
                SchemeDisclaimer(colors)
            }
        }
    }
}
