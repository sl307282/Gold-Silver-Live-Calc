package com.goldsilver.livecalc.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.delay
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.LiveRateCard
import com.goldsilver.livecalc.ui.components.CollapsingCalculatorHeader
import com.goldsilver.livecalc.ui.components.COLLAPSING_HEADER_MAX_COLLAPSE_DP
import com.goldsilver.livecalc.ui.components.UnitDropdown
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animate
import androidx.compose.ui.platform.LocalDensity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GoldCalculatorScreen(
    viewModel: GoldSilverViewModel,
    initialPurity: String = "24K",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = com.goldsilver.livecalc.util.LocalAppStrings.current
    val latestRate by viewModel.latestRate.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        scrollState.scrollTo(0)
    }

    val rateRequester = remember { BringIntoViewRequester() }
    val weightRequester = remember { BringIntoViewRequester() }
    val makingRequester = remember { BringIntoViewRequester() }
    val gstRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    // Input states
    var weightInput by remember { mutableStateOf("") }
    var selectedUnit by remember { mutableStateOf("Gram") }
    var selectedPurity by remember(initialPurity) { mutableStateOf(initialPurity) }
    var isPercentageCharge by remember { mutableStateOf(true) }
    var makingChargeInput by remember { mutableStateOf("") }
    var gstInput by remember { mutableStateOf("3") }
    var customRateInput by remember { mutableStateOf("") }
    var isEditingRate by remember { mutableStateOf(false) }
    var showGstInfo by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    // Calculation states
    var calculatedValues by remember { mutableStateOf(CalculatedBreakdown(0.0, 0.0, 0.0, 0.0)) }
    var hasCalculated by remember { mutableStateOf(false) }

    val rate24k = latestRate?.goldPrice24k ?: 76.20
    val rate22k = latestRate?.goldPrice22k ?: (rate24k * com.goldsilver.livecalc.data.model.PurityTable.GOLD_22K.factor)
    val rate18k = latestRate?.goldPrice18k ?: (rate24k * com.goldsilver.livecalc.data.model.PurityTable.GOLD_18K.factor)
    val rate14k = latestRate?.goldPrice14k ?: (rate24k * com.goldsilver.livecalc.data.model.PurityTable.GOLD_14K.factor)

    val currencySymbol = com.goldsilver.livecalc.util.CurrencyFormatter.getCurrencySymbol(currency).trim()

    val currentRatePerGram = when (selectedPurity) {
        "24K" -> rate24k; "22K" -> rate22k; "18K" -> rate18k; "14K" -> rate14k; else -> rate24k
    }

    LaunchedEffect(selectedPurity, latestRate, currency) {
        if (!isEditingRate) {
            customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(currentRatePerGram, currency)
        }
    }

    val finalRatePerGram = com.goldsilver.livecalc.util.CurrencyFormatter.parseAmount(customRateInput).let {
        if (it <= 0.0) currentRatePerGram else it
    }

    // Trigger recalculation when inputs change (if already calculated)
    LaunchedEffect(
        hasCalculated,
        weightInput,
        selectedUnit,
        selectedPurity,
        finalRatePerGram,
        isPercentageCharge,
        makingChargeInput,
        gstInput
    ) {
        if (hasCalculated) {
            val weight = weightInput.toDoubleOrNull() ?: 0.0
            val makingCharge = com.goldsilver.livecalc.util.CurrencyFormatter.parseAmount(makingChargeInput).coerceAtLeast(0.0)
            val gstPercent = gstInput.toDoubleOrNull() ?: 0.0
            val unitMultiplier = when (selectedUnit) {
                "Kilogram" -> 1000.0; "Tola" -> 11.6638; "Ounce" -> 31.1035; "Milligram" -> 0.001; else -> 1.0
            }
            val weightGrams = weight * unitMultiplier
            val baseValue = weightGrams * finalRatePerGram
            val makingChargeAmount = if (isPercentageCharge) {
                baseValue * (makingCharge / 100.0)
            } else {
                makingCharge * weightGrams
            }
            val subtotal = baseValue + makingChargeAmount
            val gstAmount = subtotal * (gstPercent / 100.0)
            calculatedValues = CalculatedBreakdown(
                baseGoldValue = baseValue,
                makingCharges = makingChargeAmount,
                gstAmount = gstAmount,
                finalTotal = subtotal + gstAmount,
                weightGrams = weightGrams,
                makingChargeRate = makingCharge,
                isPercentage = isPercentageCharge
            )
        }
    }

    if (showGstInfo) {
        AlertDialog(
            onDismissRequest = { showGstInfo = false },
            title = { Text(strings.gstTax, color = GoldPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.gst_info_message), color = TextPrimary) },
            confirmButton = {
                TextButton(onClick = { showGstInfo = false }) {
                    Text(strings.done, color = GoldPrimary, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = DarkSurface
        )
    }

    var headerOffsetPx by rememberSaveable { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val maxCollapsePx = with(density) { COLLAPSING_HEADER_MAX_COLLAPSE_DP.toPx() }
    val collapseFraction = (-headerOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
    val isKeyboardOpen by rememberUpdatedState(WindowInsets.ime.getBottom(density) > 0)

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0) {
                    if (scrollState.maxValue == 0 && !isKeyboardOpen) {
                        return Offset.Zero
                    }
                    val oldOffset = headerOffsetPx
                    val newOffset = (oldOffset + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumed = newOffset - oldOffset
                    headerOffsetPx = newOffset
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
                if (delta > 0 && scrollState.value == 0) {
                    val oldOffset = headerOffsetPx
                    val newOffset = (oldOffset + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumedY = newOffset - oldOffset
                    headerOffsetPx = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }
        }
    }

    Scaffold(
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .nestedScroll(nestedScrollConnection)
        ) {
            val isCustomGoldRate = com.goldsilver.livecalc.util.CurrencyFormatter.parseAmount(customRateInput).let {
                Math.abs(it - currentRatePerGram) > 0.01
            }
            val formattedRate = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(finalRatePerGram, currency)
            val unitStr = stringResource(R.string.per_gram_unit)
            val goldSummaryText = "$selectedPurity • $formattedRate/$unitStr"

            CollapsingCalculatorHeader(
                title = strings.goldCalculator,
                accentColor = GoldPrimary,
                onBack = onBack,
                collapseFraction = collapseFraction,
                summaryText = goldSummaryText,
                onSummaryClick = {
                    coroutineScope.launch {
                        animate(headerOffsetPx, 0f) { value, _ -> headerOffsetPx = value }
                    }
                },
                purityContent = {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.purity_karat),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("24K", "22K", "18K", "14K").forEach { purity ->
                                    val isSelected = selectedPurity == purity
                                    val bgColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            GoldPrimary
                                        } else {
                                            if (isSystemDarkThemeGlobal) Color(0xFF1C1E2A) else Color(0xFFE5E7EB)
                                        },
                                        animationSpec = tween(200),
                                        label = "purityBg"
                                    )
                                    val textColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            Color(0xFF0D0E15)
                                        } else {
                                            if (isSystemDarkThemeGlobal) Color(0xFF7E8299) else Color(0xFF6B7280)
                                        },
                                        animationSpec = tween(200),
                                        label = "purityText"
                                    )
                                    val borderColor by animateColorAsState(
                                        targetValue = if (isSelected) {
                                            GoldPrimary
                                        } else {
                                            if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                                        },
                                        animationSpec = tween(200),
                                        label = "purityBorder"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bgColor)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                selectedPurity = purity
                                                isEditingRate = false
                                                focusManager.clearFocus()
                                                customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(
                                                    when (purity) {
                                                        "24K" -> rate24k
                                                        "22K" -> rate22k
                                                        "18K" -> rate18k
                                                        else -> rate14k
                                                    },
                                                    currency
                                                )
                                            }
                                            .padding(horizontal = 4.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = purity,
                                            color = textColor,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                liveRateContent = {
                    LiveRateCard(
                        label = if (isCustomGoldRate) {
                            stringResource(R.string.custom_rate_label, selectedPurity)
                        } else {
                            stringResource(R.string.live_rate_label, selectedPurity)
                        },
                        price = formattedRate,
                        unit = "$currency " + unitStr,
                        accentColor = GoldPrimary,
                        isCustom = isCustomGoldRate,
                        onResetToLive = {
                            isEditingRate = false
                            focusManager.clearFocus()
                            customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(currentRatePerGram, currency)
                        },
                        isEditingRate = isEditingRate,
                        onEditClick = {
                            isEditingRate = true
                            coroutineScope.launch {
                                animate(headerOffsetPx, 0f) { v, _ -> headerOffsetPx = v }
                            }
                        },
                        customRateInput = customRateInput,
                        onCustomRateChange = { customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatInput(it, currency) },
                        onConfirmEdit = {
                            isEditingRate = false
                            focusManager.clearFocus()
                            if (com.goldsilver.livecalc.util.CurrencyFormatter.parseAmount(customRateInput) <= 0.0) {
                                customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(currentRatePerGram, currency)
                            }
                        },
                        rateRequester = rateRequester,
                        currency = currency
                    )
                }
            )

            // ── Scrollable Form Area ──
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // ── 3. Input Fields (Below Live Rate: Weight, Unit, Making Charge, GST) ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurface),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {


                    // ── 2. Weight + Unit row (Responsive side-by-side or stacked) ──────
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val fontScale = LocalDensity.current.fontScale
                        // Stacking threshold: minimum 150dp for Weight + 150dp for Unit + 12dp spacing = 312dp
                        val isStacked = maxWidth < 312.dp || fontScale > 1.3f

                        if (isStacked) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = weightInput,
                                    onValueChange = { newValue -> 
                                        if (newValue.length <= 10 && newValue.count { it == '.' } <= 1) {
                                            weightInput = newValue 
                                        }
                                    },
                                    label = { Text(stringResource(R.string.weight_label), lineHeight = 18.sp) },
                                    placeholder = { Text(stringResource(R.string.enter_weight), color = TextSecondary.copy(alpha = 0.5f), lineHeight = 20.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary,
                                        unfocusedBorderColor = Color.Gray, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .bringIntoViewRequester(weightRequester)
                                        .onFocusChanged {
                                            if (it.isFocused) {
                                                coroutineScope.launch {
                                                    weightRequester.bringIntoView()
                                                    delay(200)
                                                    weightRequester.bringIntoView()
                                                }
                                            }
                                        },
                                    singleLine = true
                                )
                                UnitDropdown(
                                    selectedUnit = selectedUnit,
                                    onUnitSelected = { selectedUnit = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = weightInput,
                                    onValueChange = { newValue -> 
                                        if (newValue.length <= 10 && newValue.count { it == '.' } <= 1) {
                                            weightInput = newValue 
                                        }
                                    },
                                    label = { Text(stringResource(R.string.weight_label), lineHeight = 18.sp) },
                                    placeholder = { Text(stringResource(R.string.enter_weight), color = TextSecondary.copy(alpha = 0.5f), lineHeight = 20.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary,
                                        unfocusedBorderColor = Color.Gray, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                        .bringIntoViewRequester(weightRequester)
                                        .onFocusChanged {
                                            if (it.isFocused) {
                                                coroutineScope.launch {
                                                    weightRequester.bringIntoView()
                                                    delay(200)
                                                    weightRequester.bringIntoView()
                                                }
                                            }
                                        },
                                    singleLine = true
                                )
                                UnitDropdown(
                                    selectedUnit = selectedUnit,
                                    onUnitSelected = { selectedUnit = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 150.dp)
                                        .fillMaxHeight()
                                        .heightIn(min = 56.dp)
                                )
                            }
                        }
                    }

                    // ── 4. Making Charge (Segmented + Input in one row) ─
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = makingChargeInput,
                            onValueChange = { newValue ->
                                if (newValue.length <= 12 && newValue.count { it == '.' } <= 1 && !newValue.contains('-')) {
                                    if (isPercentageCharge) {
                                        val num = newValue.toDoubleOrNull()
                                        if (newValue.isEmpty() || (num != null && num in 0.0..100.0)) makingChargeInput = newValue
                                    } else {
                                        makingChargeInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatInput(newValue, currency)
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = if (isPercentageCharge) {
                                        stringResource(R.string.making_charge_percent)
                                    } else {
                                        stringResource(R.string.making_charge_per_gram, currencySymbol)
                                    },
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            },
                            placeholder = { Text("0", color = TextSecondary.copy(alpha = 0.4f), lineHeight = 20.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary,
                                unfocusedBorderColor = Color.Gray, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .fillMaxHeight()
                                .heightIn(min = 56.dp)
                                .bringIntoViewRequester(makingRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        coroutineScope.launch {
                                            makingRequester.bringIntoView()
                                            delay(200)
                                            makingRequester.bringIntoView()
                                        }
                                    }
                                },
                            singleLine = true
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.charge_type),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.04f))
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                        .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                                        .background(if (isPercentageCharge) GoldPrimary else Color.Transparent)
                                        .clickable {
                                            if (!isPercentageCharge) {
                                                isPercentageCharge = true
                                                makingChargeInput = ""
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text("%", color = if (isPercentageCharge) DarkBackground else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp) }
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                        .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                                        .background(if (!isPercentageCharge) GoldPrimary else Color.Transparent)
                                        .clickable {
                                            if (isPercentageCharge) {
                                                isPercentageCharge = false
                                                makingChargeInput = ""
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text(currencySymbol, color = if (!isPercentageCharge) DarkBackground else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp) }
                            }
                        }
                    }

                    // ── 5. GST ─────────────────────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = gstInput,
                            onValueChange = { newValue ->
                                if (newValue.length <= 6 && newValue.count { it == '.' } <= 1) {
                                    val num = newValue.toDoubleOrNull()
                                    if (newValue.isEmpty() || (num != null && num <= 50.0)) gstInput = newValue
                                }
                            },
                            label = { Text(stringResource(R.string.gst_percent_label), lineHeight = 18.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = LocalTextStyle.current.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary, focusedLabelColor = GoldPrimary,
                                unfocusedBorderColor = Color.Gray, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .bringIntoViewRequester(gstRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        coroutineScope.launch {
                                            gstRequester.bringIntoView()
                                            delay(200)
                                            gstRequester.bringIntoView()
                                        }
                                    }
                                },
                            singleLine = true
                        )
                        IconButton(onClick = { showGstInfo = true }) {
                            Icon(Icons.Default.Info, contentDescription = "GST Info", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // ── 6. Estimated Breakdown ─────────────────────────────────────
            if (hasCalculated) {
                Card(
                    modifier = Modifier.fillMaxWidth().border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(strings.priceBreakdown.uppercase(), color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                        HorizontalDivider(color = GoldPrimary.copy(alpha = 0.15f))

                        val makingChargeBreakdownLabel = if (calculatedValues.makingCharges <= 0.0) {
                            strings.totalMakingCharges
                        } else if (calculatedValues.isPercentage) {
                            val rate = calculatedValues.makingChargeRate
                            val rateStr = if (rate == rate.toLong().toDouble()) "${rate.toLong()}" else "$rate"
                            "${stringResource(R.string.making_charges)} ($rateStr%)"
                        } else {
                            val rate = calculatedValues.makingChargeRate
                            val rateFormatted = if (rate == rate.toLong().toDouble()) "${rate.toLong()}" else com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(rate, currency)
                            val grams = calculatedValues.weightGrams
                            val gramsFormatted = if (grams == grams.toLong().toDouble()) {
                                "${grams.toLong()} g"
                            } else {
                                val s = String.format(java.util.Locale.US, "%.3f", grams).trimEnd('0').trimEnd('.')
                                "$s g"
                            }
                            "${stringResource(R.string.making_charges)} ($currencySymbol$rateFormatted/g × $gramsFormatted)"
                        }
                        BreakdownRow(icon = "🛠", label = makingChargeBreakdownLabel, value = com.goldsilver.livecalc.util.CurrencyFormatter.formatCurrency(calculatedValues.makingCharges, currency))
                        BreakdownRow(icon = "🧾", label = strings.gstAmount, value = com.goldsilver.livecalc.util.CurrencyFormatter.formatCurrency(calculatedValues.gstAmount, currency))
                    }
                }

                // ── 7. Final Total Highlighted Card (Light Theme) ─────────
                Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        GoldPrimary,
                                        Color(0xFFFFDF80),
                                        GoldPrimary
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            Color(0xFFFFFDF5),
                                            Color(0xFFFBF1D5)
                                        )
                                    )
                                )
                                .padding(vertical = 20.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = GoldPrimary.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.padding(bottom = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "💰",
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = strings.totalPayable.uppercase(),
                                            color = Color(0xFF7C5200),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        )
                                    }
                                }

                                Text(
                                    text = com.goldsilver.livecalc.util.CurrencyFormatter.formatCurrency(calculatedValues.finalTotal, currency),
                                    color = Color(0xFF1E1A11),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 32.sp,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = strings.totalPayable,
                                    color = Color(0xFF7A6B53),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

            // ── 8. Action Buttons ──────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        weightInput = ""; makingChargeInput = ""; gstInput = "3"
                        selectedPurity = "24K"; isPercentageCharge = true; hasCalculated = false
                        customRateInput = com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(rate24k, currency)
                        focusManager.clearFocus()
                        coroutineScope.launch {
                            scrollState.animateScrollTo(0)
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary)
                ) {
                    Text(strings.reset, color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        hasCalculated = true
                        coroutineScope.launch {
                            kotlinx.coroutines.delay(100)
                            scrollState.animateScrollTo(scrollState.maxValue)
                        }
                    },
                    modifier = Modifier.weight(1.6f).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary)
                ) {
                    Text(strings.calculate, color = DarkBackground, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
}

@Composable
private fun BreakdownRow(icon: String, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(icon, fontSize = 16.sp)
            Text(label, color = TextSecondary, fontSize = 14.sp, lineHeight = 18.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

private fun formatCurrencyStyle(value: Double, currency: String): String {
    return com.goldsilver.livecalc.util.CurrencyFormatter.formatAmount(value, currency)
}

data class CalculatedBreakdown(
    val baseGoldValue: Double,
    val makingCharges: Double,
    val gstAmount: Double,
    val finalTotal: Double,
    val weightGrams: Double = 0.0,
    val makingChargeRate: Double = 0.0,
    val isPercentage: Boolean = true
)
