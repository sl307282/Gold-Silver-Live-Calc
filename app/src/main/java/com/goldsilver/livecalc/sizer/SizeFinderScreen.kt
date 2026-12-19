package com.goldsilver.livecalc.sizer

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.ui.theme.AccentRed
import com.goldsilver.livecalc.ui.theme.DarkBackground
import com.goldsilver.livecalc.ui.theme.DarkSurface
import com.goldsilver.livecalc.ui.theme.DarkSurfaceElevated
import com.goldsilver.livecalc.ui.theme.GoldPrimary
import com.goldsilver.livecalc.ui.theme.TextMuted
import com.goldsilver.livecalc.ui.theme.TextPrimary
import com.goldsilver.livecalc.ui.theme.TextSecondary
import com.goldsilver.livecalc.ui.theme.isSystemDarkThemeGlobal
import java.util.Locale
import kotlin.math.roundToInt

private const val PREFS_NAME = "gold_silver_prefs"
private const val KEY_CALIBRATION_SCALE = "sizer_calibration_scale_v1"
private const val KEY_IS_CALIBRATED = "sizer_is_calibrated_v1"

private val SizerCardShape = RoundedCornerShape(16.dp)
private val SizerChipShape = RoundedCornerShape(10.dp)
private val SizerPillShape = RoundedCornerShape(50)

enum class SizerMode {
    RING,
    BANGLE
}

@Composable
fun SizeFinderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val displayMetrics = context.resources.displayMetrics
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var savedScale by remember {
        mutableFloatStateOf(
            prefs.getFloat(KEY_CALIBRATION_SCALE, SizeMath.DEFAULT_CALIBRATION_SCALE)
                .coerceIn(SizeMath.MIN_CALIBRATION_SCALE, SizeMath.MAX_CALIBRATION_SCALE)
        )
    }
    var isCalibrated by remember {
        mutableStateOf(prefs.getBoolean(KEY_IS_CALIBRATED, false))
    }

    var modeName by rememberSaveable { mutableStateOf(SizerMode.RING.name) }
    val activeMode = remember(modeName) {
        SizerMode.entries.firstOrNull { it.name == modeName } ?: SizerMode.RING
    }
    var isCalibrating by rememberSaveable { mutableStateOf(false) }
    var workingScale by rememberSaveable { mutableFloatStateOf(savedScale) }

    var ringDiameterMm by rememberSaveable { mutableFloatStateOf(SizeMath.RING_DEFAULT_DIAMETER_MM) }
    var bangleDiameterMm by rememberSaveable { mutableFloatStateOf(SizeMath.BANGLE_DEFAULT_DIAMETER_MM) }

    var showThreadDialog by rememberSaveable { mutableStateOf(false) }
    var threadInput by rememberSaveable { mutableStateOf("") }
    var threadErrorRes by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = isCalibrating) {
        workingScale = savedScale
        isCalibrating = false
    }

    val effectiveScale = if (isCalibrating) workingScale else savedScale
    val pxPerMm = remember(displayMetrics.xdpi, effectiveScale) {
        SizeMath.pxPerMm(displayMetrics.xdpi, effectiveScale)
    }

    // Theme tokens matching #111114 / #1F2125 / #F5C542 / #10B981
    val screenBg = if (isSystemDarkThemeGlobal) Color(0xFF111114) else DarkBackground
    val cardSurface = if (isSystemDarkThemeGlobal) Color(0xFF1F2125) else DarkSurface
    val recessedSurface = if (isSystemDarkThemeGlobal) Color(0xFF15161A) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFF5C542) else GoldPrimary
    val emeraldAccent = Color(0xFF10B981)
    val amberAccent = Color(0xFFF59E0B)
    val primaryText = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryText = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD6) else TextSecondary
    val mutedText = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA6) else TextMuted
    val subtleBorder = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                        .padding(start = 6.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (isCalibrating) {
                                workingScale = savedScale
                                isCalibrating = false
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (isCalibrating) R.string.sizer_calibration_title else R.string.title_ring_bangle_size
                        ),
                        color = primaryText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isCalibrating) {
                        Row(
                            modifier = Modifier
                                .clip(SizerPillShape)
                                .background(goldAccent.copy(alpha = 0.14f))
                                .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)), SizerPillShape)
                                .clickable {
                                    workingScale = savedScale
                                    isCalibrating = true
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = goldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.sizer_calibrate_btn),
                                color = goldAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = subtleBorder)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Calibration status banner (tappable "Not calibrated yet" until saved)
            if (!isCalibrated && !isCalibrating) {
                item(key = "uncalibrated_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SizerCardShape)
                            .background(amberAccent.copy(alpha = 0.14f))
                            .border(BorderStroke(1.dp, amberAccent.copy(alpha = 0.45f)), SizerCardShape)
                            .clickable {
                                workingScale = savedScale
                                isCalibrating = true
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = amberAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.sizer_not_calibrated_banner),
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (!isCalibrating) {
                item(key = "calibrated_chip") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = emeraldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.sizer_calibrated_badge_fmt,
                                String.format(Locale.US, "%.2f", savedScale)
                            ),
                            color = emeraldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (isCalibrating) {
                item(key = "calibration_view") {
                    CalibrationContent(
                        scale = workingScale,
                        pxPerMm = pxPerMm,
                        onScaleChange = { newScale ->
                            workingScale = ((newScale * 100f).roundToInt() / 100f)
                                .coerceIn(SizeMath.MIN_CALIBRATION_SCALE, SizeMath.MAX_CALIBRATION_SCALE)
                        },
                        onSave = {
                            val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                HapticFeedbackConstants.CONFIRM
                            } else {
                                HapticFeedbackConstants.VIRTUAL_KEY
                            }
                            view.performHapticFeedback(confirmCode)
                            savedScale = workingScale
                            isCalibrated = true
                            prefs.edit()
                                .putFloat(KEY_CALIBRATION_SCALE, workingScale)
                                .putBoolean(KEY_IS_CALIBRATED, true)
                                .commit()
                            isCalibrating = false
                        },
                        cardSurface = cardSurface,
                        recessedSurface = recessedSurface,
                        goldAccent = goldAccent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        mutedText = mutedText,
                        subtleBorder = subtleBorder
                    )
                }
                return@LazyColumn
            }

            // 2. Ring | Bangle Mode Toggle
            item(key = "mode_toggle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SizerChipShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), SizerChipShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SizerMode.entries.forEach { mode ->
                        val selected = mode == activeMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) goldAccent else Color.Transparent)
                                .clickable {
                                    modeName = mode.name
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(
                                    if (mode == SizerMode.RING) R.string.sizer_mode_ring else R.string.sizer_mode_bangle
                                ),
                                color = if (selected) Color(0xFF111114) else secondaryText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 3. Measurement Canvas with Top Millimetre Ruler + Ring Crosshair or Bangle Edges
            item(key = "measurement_canvas") {
                val diameterMm = if (activeMode == SizerMode.RING) ringDiameterMm else bangleDiameterMm
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SizerCardShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), SizerCardShape)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (activeMode == SizerMode.RING) 236.dp else 310.dp)
                            .clip(SizerCardShape)
                            .clipToBounds()
                            .background(recessedSurface)
                    ) {
                        RealScaleMeasurementCanvas(
                            mode = activeMode,
                            diameterMm = diameterMm,
                            pxPerMm = pxPerMm,
                            goldAccent = goldAccent,
                            rulerColor = secondaryText,
                            gridColor = mutedText,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (activeMode == SizerMode.BANGLE) {
                        Text(
                            text = stringResource(R.string.sizer_bangle_instructions),
                            color = goldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }

            // 4. Slider + +/- Fine Controls
            item(key = "diameter_controls") {
                val isRing = activeMode == SizerMode.RING
                val minVal = if (isRing) SizeMath.RING_MIN_DIAMETER_MM else SizeMath.BANGLE_MIN_DIAMETER_MM
                val maxVal = if (isRing) SizeMath.RING_MAX_DIAMETER_MM else SizeMath.BANGLE_MAX_DIAMETER_MM
                val stepVal = if (isRing) SizeMath.RING_STEP_MM else SizeMath.BANGLE_STEP_MM
                val currentVal = if (isRing) ringDiameterMm else bangleDiameterMm

                val updateDiameter: (Float) -> Unit = { raw ->
                    if (isRing) {
                        ringDiameterMm = SizeMath.snapRingDiameter(raw)
                    } else {
                        bangleDiameterMm = SizeMath.snapBangleDiameter(raw)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SizerCardShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), SizerCardShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StepCircleButton(
                            icon = Icons.Rounded.Remove,
                            goldAccent = goldAccent,
                            recessedSurface = recessedSurface,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                updateDiameter(currentVal - stepVal)
                            }
                        )
                        Slider(
                            value = currentVal.coerceIn(minVal, maxVal),
                            onValueChange = updateDiameter,
                            valueRange = minVal..maxVal,
                            colors = SliderDefaults.colors(
                                thumbColor = goldAccent,
                                activeTrackColor = goldAccent,
                                inactiveTrackColor = subtleBorder
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        StepCircleButton(
                            icon = Icons.Rounded.Add,
                            goldAccent = goldAccent,
                            recessedSurface = recessedSurface,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                updateDiameter(currentVal + stepVal)
                            }
                        )
                    }

                    // 5. Readout Display (with "approx." labels)
                    if (isRing) {
                        val inSize = SizeMath.indianRingSize(ringDiameterMm.toDouble())
                        val usSize = SizeMath.formatUsSize(SizeMath.usRingSize(ringDiameterMm.toDouble()))
                        val isoSize = SizeMath.isoRingSize(ringDiameterMm.toDouble())
                        val circumMm = SizeMath.circumferenceMm(ringDiameterMm.toDouble())

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SizeReadoutPill(
                                label = stringResource(R.string.sizer_ring_indian_fmt, inSize),
                                accentColor = goldAccent,
                                recessedSurface = recessedSurface,
                                modifier = Modifier.weight(1f)
                            )
                            SizeReadoutPill(
                                label = stringResource(R.string.sizer_ring_us_fmt, usSize),
                                accentColor = emeraldAccent,
                                recessedSurface = recessedSurface,
                                modifier = Modifier.weight(1f)
                            )
                            SizeReadoutPill(
                                label = stringResource(R.string.sizer_ring_iso_fmt, isoSize),
                                accentColor = secondaryText,
                                recessedSurface = recessedSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.sizer_diameter_circum_fmt,
                                String.format(Locale.US, "%.1f", ringDiameterMm),
                                String.format(Locale.US, "%.1f", circumMm)
                            ),
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        val subSize = SizeMath.nearestBangleSubSize(bangleDiameterMm.toDouble())
                        val bangleLabel = SizeMath.formatBangleSize(subSize)
                        val inchesApprox = bangleDiameterMm / SizeMath.MM_PER_INCH

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.sizer_bangle_size_fmt, bangleLabel),
                                color = goldAccent,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = stringResource(R.string.sizer_approx_label),
                                color = mutedText,
                                fontSize = 11.5.sp
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.sizer_bangle_diameter_fmt,
                                String.format(Locale.US, "%.2f", bangleDiameterMm),
                                String.format(Locale.US, "%.2f", inchesApprox)
                            ),
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 6. Scrollable Size Jump Chips with Haptic Snap
            item(key = "quick_size_chips") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SizerCardShape)
                        .background(cardSurface)
                        .border(BorderStroke(1.dp, subtleBorder), SizerCardShape)
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (activeMode == SizerMode.RING) {
                                R.string.sizer_ring_quick_chips_label
                            } else {
                                R.string.sizer_bangle_quick_chips_label
                            }
                        ),
                        color = mutedText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )

                    if (activeMode == SizerMode.RING) {
                        val activeInSize = SizeMath.indianRingSize(ringDiameterMm.toDouble())
                        val sizes = remember { (SizeMath.INDIAN_RING_MIN..SizeMath.INDIAN_RING_MAX).toList() }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sizes, key = { it }) { inSize ->
                                val selected = inSize == activeInSize
                                Box(
                                    modifier = Modifier
                                        .clip(SizerChipShape)
                                        .background(if (selected) goldAccent else recessedSurface)
                                        .border(
                                            BorderStroke(1.dp, if (selected) goldAccent else subtleBorder),
                                            SizerChipShape
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            ringDiameterMm = SizeMath.diameterForIndianRingSize(inSize)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "IN $inSize",
                                        color = if (selected) Color(0xFF111114) else secondaryText,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    } else {
                        val activeBangleSub = SizeMath.nearestBangleSubSize(bangleDiameterMm.toDouble())
                        val subSizes = remember { (SizeMath.BANGLE_MIN_SUBSIZE..SizeMath.BANGLE_MAX_SUBSIZE).toList() }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(subSizes, key = { it }) { sub ->
                                val selected = sub == activeBangleSub
                                Box(
                                    modifier = Modifier
                                        .clip(SizerChipShape)
                                        .background(if (selected) goldAccent else recessedSurface)
                                        .border(
                                            BorderStroke(1.dp, if (selected) goldAccent else subtleBorder),
                                            SizerChipShape
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            bangleDiameterMm = SizeMath.bangleDiameterMmForSubSize(sub).toFloat()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = SizeMath.formatBangleSize(sub),
                                        color = if (selected) Color(0xFF111114) else secondaryText,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. "Measured with a thread?" Button
            item(key = "thread_button") {
                OutlinedButton(
                    onClick = {
                        threadInput = ""
                        threadErrorRes = null
                        showThreadDialog = true
                    },
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
                    shape = SizerChipShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Straighten,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sizer_thread_btn),
                        color = goldAccent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showThreadDialog) {
        val isRing = activeMode == SizerMode.RING
        val minD = if (isRing) SizeMath.RING_MIN_DIAMETER_MM else SizeMath.BANGLE_MIN_DIAMETER_MM
        val maxD = if (isRing) SizeMath.RING_MAX_DIAMETER_MM else SizeMath.BANGLE_MAX_DIAMETER_MM
        val minC = SizeMath.circumferenceMm(minD.toDouble())
        val maxC = SizeMath.circumferenceMm(maxD.toDouble())

        val invalidErr = stringResource(R.string.sizer_thread_error_invalid)
        val rangeErrFmt = stringResource(R.string.sizer_thread_error_range_fmt)

        AlertDialog(
            onDismissRequest = { showThreadDialog = false },
            containerColor = cardSurface,
            title = {
                Text(
                    text = stringResource(R.string.sizer_thread_title),
                    color = primaryText,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(
                            if (isRing) R.string.sizer_thread_ring_hint else R.string.sizer_thread_bangle_hint,
                            String.format(Locale.US, "%.1f", minC),
                            String.format(Locale.US, "%.1f", maxC)
                        ),
                        color = secondaryText,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = threadInput,
                        onValueChange = { raw ->
                            threadInput = sanitizeSizerDecimal(raw)
                            threadErrorRes = null
                        },
                        label = { Text(stringResource(R.string.sizer_thread_input_label)) },
                        singleLine = true,
                        isError = threadErrorRes != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = goldAccent,
                            focusedLabelColor = goldAccent,
                            unfocusedTextColor = primaryText,
                            focusedTextColor = primaryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (threadErrorRes != null) {
                        Text(
                            text = threadErrorRes.orEmpty(),
                            color = AccentRed,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val circum = threadInput.toDoubleOrNull()
                        if (circum == null || circum <= 0.0) {
                            threadErrorRes = invalidErr
                        } else {
                            val d = SizeMath.diameterFromCircumferenceMm(circum).toFloat()
                            if (d < minD || d > maxD) {
                                threadErrorRes = String.format(
                                    Locale.getDefault(),
                                    rangeErrFmt,
                                    String.format(Locale.US, "%.1f", d),
                                    String.format(Locale.US, "%.0f", minD),
                                    String.format(Locale.US, "%.0f", maxD)
                                )
                            } else {
                                if (isRing) {
                                    ringDiameterMm = SizeMath.snapRingDiameter(d)
                                } else {
                                    bangleDiameterMm = SizeMath.snapBangleDiameter(d)
                                }
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showThreadDialog = false
                            }
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.sizer_apply_btn),
                        color = goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showThreadDialog = false }) {
                    Text(
                        text = stringResource(R.string.goals_cancel_btn),
                        color = mutedText
                    )
                }
            }
        )
    }
}

@Composable
private fun CalibrationContent(
    scale: Float,
    pxPerMm: Float,
    onScaleChange: (Float) -> Unit,
    onSave: () -> Unit,
    cardSurface: Color,
    recessedSurface: Color,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    subtleBorder: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SizerCardShape)
            .background(cardSurface)
            .border(BorderStroke(1.dp, subtleBorder), SizerCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.sizer_calibration_instructions),
            color = secondaryText,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(SizerCardShape)
                .clipToBounds()
                .background(recessedSurface)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawTopMmRuler(pxPerMm = pxPerMm, tickColor = mutedText)

                val cardW = SizeMath.ID1_CARD_WIDTH_MM * pxPerMm
                val cardH = SizeMath.ID1_CARD_HEIGHT_MM * pxPerMm
                val cornerR = SizeMath.ID1_CORNER_RADIUS_MM * pxPerMm

                val rulerReservedPx = 28.dp.toPx()
                val centerX = size.width / 2f
                val availableH = (size.height - rulerReservedPx).coerceAtLeast(1f)
                val topLeftX = centerX - cardW / 2f
                val topLeftY = rulerReservedPx + (availableH - cardH) / 2f

                drawRoundRect(
                    color = goldAccent.copy(alpha = 0.12f),
                    topLeft = Offset(topLeftX, topLeftY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
                drawRoundRect(
                    color = goldAccent,
                    topLeft = Offset(topLeftX, topLeftY),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.sizer_calibration_scale_fmt,
                    String.format(Locale.US, "%.2f", scale)
                ),
                color = goldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "53.98 × 85.60 mm",
                color = mutedText,
                fontSize = 11.5.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepCircleButton(
                icon = Icons.Rounded.Remove,
                goldAccent = goldAccent,
                recessedSurface = recessedSurface,
                onClick = { onScaleChange(scale - 0.01f) }
            )
            Slider(
                value = scale,
                onValueChange = onScaleChange,
                valueRange = SizeMath.MIN_CALIBRATION_SCALE..SizeMath.MAX_CALIBRATION_SCALE,
                colors = SliderDefaults.colors(
                    thumbColor = goldAccent,
                    activeTrackColor = goldAccent,
                    inactiveTrackColor = subtleBorder
                ),
                modifier = Modifier.weight(1f)
            )
            StepCircleButton(
                icon = Icons.Rounded.Add,
                goldAccent = goldAccent,
                recessedSurface = recessedSurface,
                onClick = { onScaleChange(scale + 0.01f) }
            )
        }

        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = goldAccent,
                contentColor = Color(0xFF111114)
            ),
            shape = SizerChipShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text(
                text = stringResource(R.string.sizer_save_calibration_btn),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RealScaleMeasurementCanvas(
    mode: SizerMode,
    diameterMm: Float,
    pxPerMm: Float,
    goldAccent: Color,
    rulerColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawTopMmRuler(pxPerMm = pxPerMm, tickColor = rulerColor)

        val rulerBottomPx = 28.dp.toPx()
        val cx = size.width / 2f
        val cy = rulerBottomPx + (size.height - rulerBottomPx) / 2f
        val radiusPx = (diameterMm / 2f) * pxPerMm

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        // Crosshair lines centered on ring / bangle circle
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect
        )
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(cx, rulerBottomPx),
            end = Offset(cx, size.height),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dashEffect
        )

        // Real-size inner ring / bangle circle
        drawCircle(
            color = goldAccent.copy(alpha = 0.12f),
            radius = radiusPx,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = goldAccent,
            radius = radiusPx,
            center = Offset(cx, cy),
            style = Stroke(width = 2.2.dp.toPx())
        )

        // Top & bottom inner edge tangent ticks (especially helpful when bangle sides go off-screen)
        if (mode == SizerMode.BANGLE) {
            val markerW = 28.dp.toPx()
            drawLine(
                color = goldAccent,
                start = Offset(cx - markerW, cy - radiusPx),
                end = Offset(cx + markerW, cy - radiusPx),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = goldAccent,
                start = Offset(cx - markerW, cy + radiusPx),
                end = Offset(cx + markerW, cy + radiusPx),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        // Center dot
        drawCircle(
            color = goldAccent,
            radius = 2.5.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTopMmRuler(
    pxPerMm: Float,
    tickColor: Color
) {
    if (pxPerMm <= 0f) return
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.argb(185, (tickColor.red * 255).toInt(), (tickColor.green * 255).toInt(), (tickColor.blue * 255).toInt())
        textSize = 9.sp.toPx()
        textAlign = android.graphics.Paint.Align.CENTER
    }

    val totalMm = (size.width / pxPerMm).toInt()
    val strokePx = 1.dp.toPx()
    drawLine(
        color = tickColor.copy(alpha = 0.35f),
        start = Offset(0f, 0f),
        end = Offset(size.width, 0f),
        strokeWidth = strokePx
    )

    for (mm in 0..totalMm) {
        val x = mm * pxPerMm
        val tickHeight = when {
            mm % 10 == 0 -> 14.dp.toPx()
            mm % 5 == 0 -> 10.dp.toPx()
            else -> 6.dp.toPx()
        }
        val tickAlpha = when {
            mm % 10 == 0 -> 0.85f
            mm % 5 == 0 -> 0.65f
            else -> 0.40f
        }
        drawLine(
            color = tickColor.copy(alpha = tickAlpha),
            start = Offset(x, 0f),
            end = Offset(x, tickHeight),
            strokeWidth = if (mm % 10 == 0) 1.3.dp.toPx() else strokePx
        )
        if (mm % 10 == 0 && mm > 0) {
            drawContext.canvas.nativeCanvas.drawText(
                mm.toString(),
                x,
                tickHeight + 9.dp.toPx(),
                paint
            )
        }
    }
}

@Composable
private fun SizeReadoutPill(
    label: String,
    accentColor: Color,
    recessedSurface: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(SizerChipShape)
            .background(recessedSurface)
            .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)), SizerChipShape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StepCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    goldAccent: Color,
    recessedSurface: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(SizerChipShape)
            .background(recessedSurface)
            .border(BorderStroke(1.dp, goldAccent.copy(alpha = 0.35f)), SizerChipShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = goldAccent,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun sanitizeSizerDecimal(raw: String): String {
    val sb = StringBuilder()
    var seenDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (decimals < 2) {
                        sb.append(ch)
                        decimals++
                    }
                } else if (sb.length < 4) {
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
