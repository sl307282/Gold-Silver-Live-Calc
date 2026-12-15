package com.goldsilver.livecalc.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Scale
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.components.LocalTabReselectFlow
import com.goldsilver.livecalc.ui.components.shareHearGoldDropdownLabel
import com.goldsilver.livecalc.ui.components.shareHearGoldShortLabel
import com.goldsilver.livecalc.ui.components.shareHearSilverLabel
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.ui.viewmodel.GoldSilverViewModel
import com.goldsilver.livecalc.util.CurrencyFormatter
import com.goldsilver.livecalc.util.SupportedLanguageOption
import com.goldsilver.livecalc.util.LocalizedContextProvider
import com.goldsilver.livecalc.util.RateAppHelper
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import com.goldsilver.livecalc.util.ShareUtils

val SETTINGS_HEADER_MAX_COLLAPSE_DP: Dp = 56.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: GoldSilverViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarPadding: Dp = 80.dp
) {
    val context = LocalContext.current
    val activity = remember(context) {
        var ctx = context
        while (ctx is android.content.ContextWrapper) {
            if (ctx is android.app.Activity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val languageTag by viewModel.language.collectAsStateWithLifecycle()
    val isNotificationsEnabled by viewModel.isNotificationsEnabled.collectAsStateWithLifecycle()
    val backgroundTheme by viewModel.backgroundTheme.collectAsStateWithLifecycle()
    val shareHearGoldUnit by viewModel.shareHearGoldUnit.collectAsStateWithLifecycle()
    val shareHearSilverUnit by viewModel.shareHearSilverUnit.collectAsStateWithLifecycle()

    val alertsEnabledMessage = stringResource(R.string.alerts_enabled_desc)
    val alertsDisabledMessage = stringResource(R.string.alerts_disabled_desc)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.setNotificationsEnabled(true)
            android.widget.Toast.makeText(context, alertsEnabledMessage, android.widget.Toast.LENGTH_SHORT).show()
        } else {
            viewModel.setNotificationsEnabled(false)
            android.widget.Toast.makeText(context, alertsDisabledMessage, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val onToggleNotification: (Boolean) -> Unit = { checked ->
        if (checked) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    viewModel.setNotificationsEnabled(true)
                } else {
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                viewModel.setNotificationsEnabled(true)
            }
        } else {
            viewModel.setNotificationsEnabled(false)
        }
    }

    var showCurrencySheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var goldUnitExpanded by remember { mutableStateOf(false) }
    var silverUnitExpanded by remember { mutableStateOf(false) }

    val tabReselectFlow = LocalTabReselectFlow.current
    val listState = rememberLazyListState()

    val density = LocalDensity.current
    val collapseRangeDp = SETTINGS_HEADER_MAX_COLLAPSE_DP
    val collapseRangePx = with(density) { collapseRangeDp.toPx() }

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
            if (route == "settings") {
                collapseOffset = 0f
                listState.animateScrollToItem(0)
            }
        }
    }

    val rowDividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f)
    val cardBorderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.08f)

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
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            color = GoldPrimary,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = titleFontSize),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val dividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                val showDivider = collapseFraction > 0.05f
                val animatedDividerColor by animateColorAsState(
                    targetValue = if (showDivider) dividerColor else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "settingsHeaderDividerColor"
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
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val settingsCardShape = RoundedCornerShape(16.dp)
            val settingsCardBg = if (isSystemDarkThemeGlobal) Color(0xFF1E2125) else DarkSurface
            val settingsDividerColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else rowDividerColor
            val rowGoldIconTint = if (isSystemDarkThemeGlobal) Color(0xFFD4AF37) else GoldPrimary

            item {
                Text(
                    text = stringResource(R.string.preferences_and_alerts),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(settingsCardShape)
                        .border(width = 0.5.dp, color = cardBorderColor, shape = settingsCardShape),
                    shape = settingsCardShape,
                    colors = CardDefaults.cardColors(containerColor = settingsCardBg)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                        // 1. Price Alert Notifications Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleNotification(!isNotificationsEnabled) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.price_alert_notifications),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = if (isNotificationsEnabled) {
                                            stringResource(R.string.alerts_enabled_desc)
                                        } else {
                                            stringResource(R.string.settings_alerts_disabled_hint)
                                        },
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Switch(
                                checked = isNotificationsEnabled,
                                onCheckedChange = { onToggleNotification(it) },
                                thumbContent = if (isNotificationsEnabled) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            tint = DarkBackground
                                        )
                                    }
                                } else null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldPrimary,
                                    checkedTrackColor = GoldPrimary.copy(alpha = 0.3f),
                                    checkedBorderColor = GoldPrimary,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = DarkBackground,
                                    uncheckedBorderColor = TextMuted.copy(alpha = 0.5f)
                                )
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // 2. Display Currency Row
                        val displayCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCurrencySheet = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = stringResource(R.string.cd_currency),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.display_currency),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_currency_subtitle),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(displayCurrency, color = GoldPrimary, fontWeight = FontWeight.Bold)
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = stringResource(R.string.select_currency_cd),
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // 3. App Language Row
                        val activeLangOption = remember(languageTag) {
                            LocalizedContextProvider.optionForTag(languageTag)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showLanguageSheet = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = stringResource(R.string.cd_language),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.app_language),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_language_subtitle),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = activeLangOption.endonym,
                                    color = GoldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = stringResource(R.string.select_language_cd),
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // 4. Appearance Row (opens Select Background Theme bottom sheet)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showThemeSheet = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = stringResource(R.string.cd_theme),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_appearance_title),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_appearance_subtitle),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val themeDisplayName = when (backgroundTheme) {
                                    "Ivory" -> stringResource(R.string.theme_ivory)
                                    "Cream" -> stringResource(R.string.theme_cream)
                                    "Mist" -> stringResource(R.string.theme_mist)
                                    "Sage" -> stringResource(R.string.theme_sage)
                                    "Lavender" -> stringResource(R.string.theme_lavender)
                                    "Peach" -> stringResource(R.string.theme_peach)
                                    "Sky Blue" -> stringResource(R.string.theme_sky_blue)
                                    "Sand" -> stringResource(R.string.theme_sand)
                                    "Night" -> stringResource(R.string.theme_night)
                                    else -> backgroundTheme
                                }
                                Text(themeDisplayName, color = GoldPrimary, fontWeight = FontWeight.Bold)
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = stringResource(R.string.select_theme_cd),
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Card 2: RATE DISPLAY PREFERENCES
            item {
                Text(
                    text = stringResource(R.string.rate_display_preferences),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(settingsCardShape)
                        .border(width = 0.5.dp, color = cardBorderColor, shape = settingsCardShape),
                    shape = settingsCardShape,
                    colors = CardDefaults.cardColors(containerColor = settingsCardBg)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                        ShareUnitPreferenceRow(
                            title = stringResource(R.string.settings_gold_unit_short_title),
                            subtitle = stringResource(R.string.settings_unit_short_subtitle),
                            iconTint = rowGoldIconTint,
                            selectedShortLabel = shareHearGoldShortLabel(shareHearGoldUnit),
                            expanded = goldUnitExpanded,
                            onExpandedChange = { goldUnitExpanded = it },
                            options = ShareHearGoldUnit.entries,
                            optionLabel = { shareHearGoldDropdownLabel(it) },
                            isSelected = { it == shareHearGoldUnit },
                            onSelect = { unit ->
                                viewModel.setShareHearGoldUnit(unit)
                                goldUnitExpanded = false
                            }
                        )

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        ShareUnitPreferenceRow(
                            title = stringResource(R.string.settings_silver_unit_short_title),
                            subtitle = stringResource(R.string.settings_unit_short_subtitle),
                            iconTint = rowGoldIconTint,
                            selectedShortLabel = shareHearSilverLabel(shareHearSilverUnit),
                            expanded = silverUnitExpanded,
                            onExpandedChange = { silverUnitExpanded = it },
                            options = ShareHearSilverUnit.entries,
                            optionLabel = { shareHearSilverLabel(it) },
                            isSelected = { it == shareHearSilverUnit },
                            onSelect = { unit ->
                                viewModel.setShareHearSilverUnit(unit)
                                silverUnitExpanded = false
                            }
                        )
                    }
                }
            }

            // Card 3: ABOUT & SUPPORT
            item {
                Text(
                    text = stringResource(R.string.about_and_support),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(settingsCardShape)
                        .border(width = 0.5.dp, color = cardBorderColor, shape = settingsCardShape),
                    shape = settingsCardShape,
                    colors = CardDefaults.cardColors(containerColor = settingsCardBg)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                        // Send Feedback Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showFeedbackSheet = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = stringResource(R.string.settings_send_feedback),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_send_feedback),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_send_feedback_sub),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // Rate Us Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    RateAppHelper.openPlayStoreRating(context)
                                    viewModel.markRateClicked()
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = stringResource(R.string.rate_us_cd),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.rate_app),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // Share App Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    ShareUtils.shareText(
                                        context = context,
                                        text = context.getString(R.string.share_app_text, context.packageName),
                                        title = context.getString(R.string.share_via),
                                        subject = context.getString(R.string.share_app_subject)
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.share_app_cd),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.share_app),
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = settingsDividerColor)

                        // Check for Updates Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.checkForAppUpdate(silent = false, context = context)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = stringResource(R.string.check_for_updates_cd),
                                    tint = rowGoldIconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.check_for_updates),
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.settings_current_version_fmt,
                                            com.goldsilver.livecalc.BuildConfig.VERSION_NAME
                                        ),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.app_name),
                    color = TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 16.dp)
                )
            }
        }
    }

    if (showCurrencySheet) {
        CurrencySelectionSheet(
            selectedCurrency = CurrencyFormatter.normalizeDisplayCurrency(currency),
            onDismiss = { showCurrencySheet = false },
            onSelect = { code ->
                viewModel.setCurrency(code)
                showCurrencySheet = false
            }
        )
    }

    if (showLanguageSheet) {
        LanguageSelectionSheet(
            selectedLanguageTag = languageTag,
            onDismiss = { showLanguageSheet = false },
            onSelect = { tag ->
                viewModel.setLanguage(tag)
                showLanguageSheet = false
            }
        )
    }

    if (showThemeSheet) {
        BackgroundThemeSelectionSheet(
            selectedTheme = backgroundTheme,
            onDismiss = { showThemeSheet = false },
            onSelect = { themeKey ->
                showThemeSheet = false
                if (themeKey != backgroundTheme) {
                    if (activity != null) {
                        com.goldsilver.livecalc.util.ThemeTransition.crossfade(activity) {
                            viewModel.setBackgroundTheme(themeKey, activity)
                        }
                    } else {
                        viewModel.setBackgroundTheme(themeKey)
                    }
                }
            }
        )
    }

    if (showFeedbackSheet) {
        SendFeedbackBottomSheet(
            currency = CurrencyFormatter.normalizeDisplayCurrency(currency),
            languageTag = LocalizedContextProvider.normalizeTag(languageTag),
            backgroundTheme = backgroundTheme,
            onDismiss = { showFeedbackSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SendFeedbackBottomSheet(
    currency: String,
    languageTag: String,
    backgroundTheme: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val categories = remember {
        listOf(
            "Bug Report" to R.string.feedback_cat_bug,
            "Feature Request" to R.string.feedback_cat_feature,
            "Calculation / Rate" to R.string.feedback_cat_calculation,
            "Other" to R.string.feedback_cat_other
        )
    }
    var selectedCategory by remember { mutableStateOf("Bug Report") }
    var message by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val thankYouText = stringResource(R.string.feedback_submit_success)
    val errorPrefixFmt = stringResource(R.string.feedback_submit_error_fmt)

    val chipShape = remember { RoundedCornerShape(50) }
    val selectedBg = if (isSystemDarkThemeGlobal) Color(0xFF332A14) else GoldPrimary.copy(alpha = 0.14f)
    val selectedBorder = if (isSystemDarkThemeGlobal) Color(0xFFF5C84C) else GoldPrimary
    val unselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF1E2125) else Color.White.copy(alpha = 0.04f)
    val unselectedBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.12f)
    val sheetContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF1A191F) else DarkSurface

    ModalBottomSheet(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        sheetState = sheetState,
        containerColor = sheetContainerColor,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.feedback_sheet_title),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.feedback_sheet_subtitle),
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (categoryKey, labelRes) ->
                    val isSelected = selectedCategory == categoryKey
                    Box(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(if (isSelected) selectedBg else unselectedBg)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 1.2.dp else 1.dp,
                                    color = if (isSelected) selectedBorder else unselectedBorder
                                ),
                                chipShape
                            )
                            .clickable(enabled = !isSubmitting) {
                                selectedCategory = categoryKey
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (isSelected) selectedBorder else TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = message,
                    onValueChange = { next ->
                        message = if (next.length <= 1000) next else next.take(1000)
                        if (errorMessage != null) errorMessage = null
                    },
                    enabled = !isSubmitting,
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.feedback_message_placeholder),
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = selectedBorder,
                        unfocusedBorderColor = unselectedBorder,
                        focusedContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF141519) else DarkBackground,
                        unfocusedContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF141519) else DarkBackground,
                        cursorColor = selectedBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.feedback_char_count_fmt, message.length),
                    color = TextMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                enabled = !isSubmitting,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.feedback_contact_placeholder),
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = selectedBorder,
                    unfocusedBorderColor = unselectedBorder,
                    focusedContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF141519) else DarkBackground,
                    unfocusedContainerColor = if (isSystemDarkThemeGlobal) Color(0xFF141519) else DarkBackground,
                    cursorColor = selectedBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFF87171),
                    fontSize = 12.sp
                )
            }

            Button(
                onClick = {
                    val trimmedMessage = message.trim().take(1000)
                    if (trimmedMessage.isEmpty() || isSubmitting) return@Button
                    isSubmitting = true
                    errorMessage = null

                    try {
                        val ref = FirebaseDatabase.getInstance()
                            .getReference("app_feedback")
                            .push()

                        val payload = mapOf(
                            "category" to selectedCategory,
                            "message" to trimmedMessage,
                            "contact" to contact.trim(),
                            "appVersion" to com.goldsilver.livecalc.BuildConfig.VERSION_NAME,
                            "deviceModel" to "${Build.MANUFACTURER} ${Build.MODEL}",
                            "androidVersion" to Build.VERSION.RELEASE,
                            "currency" to currency,
                            "language" to languageTag,
                            "theme" to backgroundTheme,
                            "createdAt" to ServerValue.TIMESTAMP
                        )

                        var settled = false
                        val fallbackJob = coroutineScope.launch {
                            delay(4500L)
                            if (!settled) {
                                settled = true
                                isSubmitting = false
                                Toast.makeText(context, thankYouText, Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        }

                        ref.setValue(payload)
                            .addOnSuccessListener {
                                if (!settled) {
                                    settled = true
                                    fallbackJob.cancel()
                                    isSubmitting = false
                                    Toast.makeText(context, thankYouText, Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                            }
                            .addOnFailureListener { exc ->
                                if (!settled) {
                                    settled = true
                                    fallbackJob.cancel()
                                    isSubmitting = false
                                    val detail = exc.localizedMessage ?: "Unknown error"
                                    errorMessage = String.format(errorPrefixFmt, detail)
                                }
                            }
                    } catch (e: Exception) {
                        isSubmitting = false
                        val detail = e.localizedMessage ?: "Unknown error"
                        errorMessage = String.format(errorPrefixFmt, detail)
                    }
                },
                enabled = message.isNotBlank() && !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = DarkBackground,
                    disabledContainerColor = GoldPrimary.copy(alpha = 0.35f),
                    disabledContentColor = DarkBackground.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = DarkBackground,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = stringResource(R.string.feedback_submit_btn),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private data class BackgroundThemeOption(
    val key: String,
    val labelRes: Int,
    val descRes: Int,
    val swatchColor: Color,
    val isDarkSwatch: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackgroundThemeSelectionSheet(
    selectedTheme: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = remember {
        listOf(
            BackgroundThemeOption("Night", R.string.theme_night, R.string.theme_desc_night, Color(0xFF0D0E15), isDarkSwatch = true),
            BackgroundThemeOption("Ivory", R.string.theme_ivory, R.string.theme_desc_ivory, Color(0xFFFAF9F6)),
            BackgroundThemeOption("Cream", R.string.theme_cream, R.string.theme_desc_cream, Color(0xFFF9F6EE)),
            BackgroundThemeOption("Mist", R.string.theme_mist, R.string.theme_desc_mist, Color(0xFFF0F4F8)),
            BackgroundThemeOption("Sage", R.string.theme_sage, R.string.theme_desc_sage, Color(0xFFF1F4F2)),
            BackgroundThemeOption("Lavender", R.string.theme_lavender, R.string.theme_desc_lavender, Color(0xFFF5F3F7)),
            BackgroundThemeOption("Peach", R.string.theme_peach, R.string.theme_desc_peach, Color(0xFFFAF4F0)),
            BackgroundThemeOption("Sky Blue", R.string.theme_sky_blue, R.string.theme_desc_sky_blue, Color(0xFFEDF4F9)),
            BackgroundThemeOption("Sand", R.string.theme_sand, R.string.theme_desc_sand, Color(0xFFF5EFEB))
        )
    }

    val selectedBg = if (isSystemDarkThemeGlobal) Color(0xFF332A14) else GoldPrimary.copy(alpha = 0.14f)
    val selectedBorder = if (isSystemDarkThemeGlobal) Color(0xFFF5C84C) else GoldPrimary
    val unselectedBg = if (isSystemDarkThemeGlobal) Color(0xFF1E2125) else Color.White.copy(alpha = 0.03f)
    val unselectedBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isSystemDarkThemeGlobal) Color(0xFF1A191F) else DarkSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_theme_sheet_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_theme_sheet_subtitle),
                color = TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = options,
                    key = { it.key }
                ) { option ->
                    val isSelected = selectedTheme == option.key
                    Surface(
                        onClick = { onSelect(option.key) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) selectedBg else unselectedBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) selectedBorder else unselectedBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(option.swatchColor)
                                        .border(
                                            width = 1.dp,
                                            color = if (option.isDarkSwatch) {
                                                Color.White.copy(alpha = 0.28f)
                                            } else {
                                                Color.Black.copy(alpha = 0.16f)
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                )
                                Column {
                                    Text(
                                        text = stringResource(option.labelRes),
                                        color = if (isSelected) selectedBorder else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = stringResource(option.descRes),
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = selectedBorder,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencySelectionSheet(
    selectedCurrency: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isSystemDarkThemeGlobal) Color(0xFF1A191F) else DarkSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.currency_sheet_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))

            val options = listOf(
                Triple("INR", stringResource(R.string.currency_inr_name), "₹"),
                Triple("AED", stringResource(R.string.currency_aed_name), "AED"),
                Triple("USD", stringResource(R.string.currency_usd_name), "$")
            )
            options.forEach { (code, label, symbol) ->
                val isSelected = selectedCurrency == code
                Surface(
                    onClick = { onSelect(code) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) GoldPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) GoldPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = if (isSelected) GoldPrimary else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = symbol,
                                    color = if (isSelected) DarkBackground else GoldPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = code,
                                    color = if (isSelected) GoldPrimary else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = label,
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSelectionSheet(
    selectedLanguageTag: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val activeTag = LocalizedContextProvider.normalizeTag(selectedLanguageTag)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isSystemDarkThemeGlobal) Color(0xFF1A191F) else DarkSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_language_sheet_title),
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.settings_language_sheet_subtitle),
                color = TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(4.dp))

            LocalizedContextProvider.INDIAN_AND_DEFAULT_LANGUAGES.forEach { option ->
                LanguagePickerRow(
                    option = option,
                    isSelected = activeTag == option.tag,
                    onClick = { onSelect(option.tag) }
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = Color.White.copy(alpha = 0.08f)
            )

            LocalizedContextProvider.GLOBAL_LANGUAGES.forEach { option ->
                LanguagePickerRow(
                    option = option,
                    isSelected = activeTag == option.tag,
                    onClick = { onSelect(option.tag) }
                )
            }
        }
    }
}

@Composable
private fun LanguagePickerRow(
    option: SupportedLanguageOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) GoldPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f),
        border = BorderStroke(
            1.dp,
            if (isSelected) GoldPrimary.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.endonym,
                    color = if (isSelected) GoldPrimary else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (!option.endonym.equals(option.englishName, ignoreCase = true)) {
                    Text(
                        text = stringResource(R.string.settings_language_subtitle_fmt, option.englishName),
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun <T> ShareUnitPreferenceRow(
    title: String,
    subtitle: String,
    iconTint: Color,
    selectedShortLabel: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onExpandedChange(true) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Scale,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = selectedShortLabel,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = stringResource(R.string.cd_dropdown_arrow),
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) }
            ) {
                options.forEach { option ->
                    val selected = isSelected(option)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = optionLabel(option),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) GoldPrimary else TextPrimary
                            )
                        },
                        onClick = { onSelect(option) }
                    )
                }
            }
        }
    }
}
