package com.goldsilver.livecalc.ui.components

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldsilver.livecalc.GoldSilverApplication
import com.goldsilver.livecalc.R
import com.goldsilver.livecalc.audio.RateSpeaker
import com.goldsilver.livecalc.ui.theme.*
import com.goldsilver.livecalc.util.LocalizedContextProvider
import com.goldsilver.livecalc.util.RateSpeechFormatter
import com.goldsilver.livecalc.util.ShareHearGoldUnit
import com.goldsilver.livecalc.util.ShareHearSilverUnit
import com.goldsilver.livecalc.util.ShareUtils
import com.goldsilver.livecalc.util.SpeechSpeed
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Stable
class PrewarmedTtsHolder(val rateSpeaker: RateSpeaker?)

/**
 * Lazily pre-warms the application-scoped [RateSpeaker] after the first frame
 * so opening "Hear Rates" never stalls on engine construction/binding.
 */
@Composable
fun rememberPrewarmedTtsHolder(): PrewarmedTtsHolder {
    val context = LocalContext.current
    val speaker = remember(context) {
        (context.applicationContext as? GoldSilverApplication)?.rateSpeaker
    }
    LaunchedEffect(speaker) {
        speaker?.prewarm()
    }
    return remember(speaker) { PrewarmedTtsHolder(speaker) }
}

@Composable
fun HearRatesBottomSheet(
    gold24kPrice: Double,
    silver999Price: Double,
    timestampMillis: Long,
    currency: String,
    language: String,
    goldUnit: ShareHearGoldUnit = ShareHearGoldUnit.TEN_GRAMS,
    silverUnit: ShareHearSilverUnit = ShareHearSilverUnit.ONE_KG,
    gstIncluded: Boolean = false,
    prewarmedTts: PrewarmedTtsHolder? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isSheetVisible = LocalRootBottomSheetVisible.current

    val speaker = remember(context, prewarmedTts) {
        prewarmedTts?.rateSpeaker
            ?: (context.applicationContext as? GoldSilverApplication)?.rateSpeaker
            ?: RateSpeaker(context.applicationContext)
    }

    val script = remember(
        gold24kPrice,
        silver999Price,
        timestampMillis,
        currency,
        language,
        gstIncluded,
        goldUnit,
        silverUnit
    ) {
        RateSpeechFormatter.buildSpokenRateScript(
            gold24kPrice = gold24kPrice,
            silver999Price = silver999Price,
            timestampMillis = timestampMillis,
            currency = currency,
            language = language,
            gstIncluded = gstIncluded,
            goldUnit = goldUnit,
            silverUnit = silverUnit
        )
    }

    var selectedSpeed by rememberSaveable { mutableStateOf(SpeechSpeed.NORMAL) }
    val isSpeaking by speaker.isSpeaking.collectAsStateWithLifecycle()
    val isTtsReady by speaker.isTtsReady.collectAsStateWithLifecycle()
    val isTtsUnavailable by speaker.isTtsUnavailable.collectAsStateWithLifecycle()
    val activeLineIndex by speaker.activeLineIndex.collectAsStateWithLifecycle()
    val missingVoiceLanguageTag by speaker.missingVoiceLanguageTag.collectAsStateWithLifecycle()
    val didFallbackToEnglish by speaker.didFallbackToEnglish.collectAsStateWithLifecycle()
    var helpExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isSheetVisible) {
        if (!isSheetVisible) {
            speaker.stop()
        }
    }

    DisposableEffect(speaker) {
        onDispose {
            speaker.stop()
        }
    }

    // Defer tts.speak(...) briefly so the sheet slide-up completes its opening frames uninterrupted.
    LaunchedEffect(speaker, script) {
        delay(180L)
        speaker.startSession(script = script, speed = selectedSpeed, autoPlayIfAvailable = true)
    }

    val displayedLines = remember(script, didFallbackToEnglish) {
        if (didFallbackToEnglish) script.englishFallbackLines else script.lines
    }

    val cardSurfaceColor = if (isSystemDarkThemeGlobal) Color(0xFF1C1B20) else DarkSurface
    val recessedSurfaceColor = if (isSystemDarkThemeGlobal) Color(0xFF18181D) else DarkSurfaceElevated
    val goldAccent = if (isSystemDarkThemeGlobal) Color(0xFFE5C158) else GoldPrimary
    val primaryTextColor = if (isSystemDarkThemeGlobal) Color(0xFFF5F5F7) else TextPrimary
    val secondaryTextColor = if (isSystemDarkThemeGlobal) Color(0xFFD0CFD4) else TextSecondary
    val mutedTextColor = if (isSystemDarkThemeGlobal) Color(0xFF9E9DA4) else TextMuted
    val borderColor = if (isSystemDarkThemeGlobal) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val pillShape = remember { RoundedCornerShape(50) }
    val waveShape = remember { RoundedCornerShape(12.dp) }
    val speedContainerShape = remember { RoundedCornerShape(10.dp) }
    val speedChipShape = remember { RoundedCornerShape(8.dp) }
    val transcriptShape = remember { RoundedCornerShape(14.dp) }
    val lineIndicatorShape = remember { RoundedCornerShape(2.dp) }
    val buttonShape = remember { RoundedCornerShape(12.dp) }
    val waveBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.22f)) }
    val subtleBorder = remember(borderColor) { BorderStroke(1.dp, borderColor) }
    val helpCardBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.25f)) }
    val helpButtonBorder = remember(goldAccent) { BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (helpExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "hearHelpChevron"
    )

    GoldElevatedModalBottomSheet(
        onDismiss = {
            speaker.stop()
            onDismiss()
        },
        contentSpacing = 14.dp,
        headerContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.sheet_hear_todays_rate_title),
                    color = primaryTextColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(
                            if (isSpeaking) goldAccent.copy(alpha = 0.14f) else cardSurfaceColor
                        )
                        .border(
                            width = 0.5.dp,
                            color = if (isSpeaking) goldAccent.copy(alpha = 0.35f) else borderColor,
                            shape = pillShape
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isSpeaking) goldAccent else mutedTextColor)
                    )
                    Text(
                        text = if (isSpeaking) {
                            stringResource(R.string.hear_status_speaking)
                        } else {
                            stringResource(R.string.hear_status_paused)
                        },
                        color = if (isSpeaking) goldAccent else mutedTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    ) {
        // 1. Gold Frequency Wave Visualizer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(waveShape)
                .border(waveBorder, waveShape)
                .background(cardSurfaceColor)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            GoldEqualizerWave(
                isSpeaking = isSpeaking,
                barColor = goldAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
        }

        // 2. Missing Voice Pack Prompt (Install Voice vs Use English) or Active English Fallback Pill
        val missingTag = missingVoiceLanguageTag
        if (missingTag != null) {
            val langEndonym = LocalizedContextProvider.optionForTag(missingTag).endonym
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(waveShape)
                    .border(helpCardBorder, waveShape)
                    .background(goldAccent.copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.hear_missing_voice_fmt, langEndonym),
                    color = goldAccent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!ShareUtils.startActivitySafe(context, speaker.buildInstallVoiceIntent())) {
                                openVoiceSettings(context)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp),
                        shape = speedContainerShape,
                        border = helpButtonBorder,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = goldAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hear_action_install_voice),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { speaker.useEnglishFallback() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp),
                        shape = speedContainerShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldAccent,
                            contentColor = Color(0xFF131316)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.hear_action_use_english),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else if (didFallbackToEnglish) {
            Text(
                text = stringResource(R.string.hear_using_english_active),
                color = goldAccent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 3. Read-Only Active Unit Info Note
        RateUnitIndicatorBanner(
            goldUnit = goldUnit,
            silverUnit = silverUnit
        )

        // 4. Compact Speech Speed Selector (0.85x Slow • 1.0x Normal • 1.15x Fast)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(speedContainerShape)
                .border(subtleBorder, speedContainerShape)
                .background(recessedSurfaceColor)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SpeechSpeed.entries.forEach { speed ->
                val isSelected = selectedSpeed == speed
                val labelRes = when (speed) {
                    SpeechSpeed.SLOW -> R.string.hear_speed_slow
                    SpeechSpeed.NORMAL -> R.string.hear_speed_normal
                    SpeechSpeed.FAST -> R.string.hear_speed_fast
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(speedChipShape)
                        .background(if (isSelected) goldAccent.copy(alpha = 0.18f) else Color.Transparent)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 0.75.dp,
                                    color = goldAccent.copy(alpha = 0.45f),
                                    shape = speedChipShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            if (selectedSpeed != speed) {
                                selectedSpeed = speed
                                speaker.setSpeed(speed)
                            }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (isSelected) goldAccent else secondaryTextColor,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 5. Synchronized Recessed Dark Transcript Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(transcriptShape)
                .border(subtleBorder, transcriptShape)
                .background(recessedSurfaceColor)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            displayedLines.forEach { line ->
                val isActive = isSpeaking && activeLineIndex == line.index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(speedChipShape)
                        .background(
                            if (isActive) goldAccent.copy(alpha = 0.14f) else Color.Transparent
                        )
                        .clickable(enabled = isTtsReady && !isTtsUnavailable && missingVoiceLanguageTag == null) {
                            speaker.speakFrom(startIndex = line.index, speed = selectedSpeed)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(lineIndicatorShape)
                            .background(if (isActive) goldAccent else Color.Transparent)
                    )
                    Text(
                        text = line.text,
                        color = if (isActive) primaryTextColor else mutedTextColor,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 6. Expandable Audio Help ("Not hearing clearly?")
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { helpExpanded = !helpExpanded }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.hear_help_toggle),
                        color = secondaryTextColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = mutedTextColor,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(visible = helpExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(waveShape)
                        .border(border = helpCardBorder, shape = waveShape)
                        .background(cardSurfaceColor)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isTtsUnavailable) {
                        Text(
                            text = stringResource(R.string.hear_tts_unavailable),
                            color = goldAccent,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (didFallbackToEnglish) {
                        Text(
                            text = stringResource(R.string.hear_help_fallback_note),
                            color = goldAccent,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = stringResource(R.string.hear_help_body),
                        color = secondaryTextColor,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    OutlinedButton(
                        onClick = { openVoiceSettings(context) },
                        shape = speedContainerShape,
                        border = helpButtonBorder,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = goldAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsVoice,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_voice_settings),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 7. Primary Bottom CTA ("Stop" while speaking, "Listen Again" when stopped/complete)
        Button(
            onClick = {
                when {
                    isSpeaking -> speaker.stop()
                    isTtsReady && !isTtsUnavailable && missingVoiceLanguageTag == null -> {
                        speaker.speakFrom(startIndex = 0, speed = selectedSpeed)
                    }
                    missingVoiceLanguageTag != null -> {
                        speaker.useEnglishFallback()
                    }
                    isTtsUnavailable -> {
                        openVoiceSettings(context)
                    }
                }
            },
            enabled = isTtsReady || isTtsUnavailable,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE5C158),
                contentColor = Color(0xFF131316)
            )
        ) {
            Icon(
                imageVector = when {
                    isSpeaking -> Icons.Rounded.Stop
                    isTtsUnavailable -> Icons.Rounded.SettingsVoice
                    else -> Icons.Rounded.Replay
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isSpeaking -> stringResource(R.string.btn_stop)
                    missingVoiceLanguageTag != null -> stringResource(R.string.hear_action_use_english)
                    isTtsUnavailable -> stringResource(R.string.btn_voice_settings)
                    else -> stringResource(R.string.btn_listen_again)
                },
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun GoldEqualizerWave(
    isSpeaking: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "goldEqualizerPhase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val amplitudeFactor by animateFloatAsState(
        targetValue = if (isSpeaking) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "waveAmplitude"
    )

    Canvas(modifier = modifier) {
        val barCount = 24
        val w = size.width
        val h = size.height
        val slotWidth = w / barCount
        val barWidth = (slotWidth * 0.42f).coerceIn(2.5.dp.toPx(), 4.dp.toPx())
        val minBarH = 4.dp.toPx()
        val maxBarH = h - 4.dp.toPx()
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

        for (i in 0 until barCount) {
            val centerFactor = 1f - abs((i - (barCount - 1) / 2f) / ((barCount - 1) / 2f)) * 0.45f
            val waveVal = if (amplitudeFactor > 0.01f) {
                val primary = sin(phase + i * 0.58f)
                val harmonic = sin(phase * 1.7f - i * 0.35f) * 0.45f
                ((primary + harmonic) * 0.35f + 0.52f).coerceIn(0.12f, 1f) * centerFactor
            } else {
                0f
            }
            val barH = minBarH + (maxBarH - minBarH) * waveVal * amplitudeFactor
            val left = i * slotWidth + (slotWidth - barWidth) / 2f
            val top = (h - barH) / 2f
            drawRoundRect(
                color = barColor.copy(alpha = 0.38f + 0.62f * amplitudeFactor),
                topLeft = Offset(left, top),
                size = Size(barWidth, barH),
                cornerRadius = corner
            )
        }
    }
}

private fun openVoiceSettings(context: Context) {
    val intents = listOf(
        Intent("com.android.settings.TTS_SETTINGS"),
        Intent(Settings.ACTION_SOUND_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in intents) {
        if (ShareUtils.startActivitySafe(context, intent)) {
            return
        }
    }
    Toast.makeText(
        context,
        context.getString(R.string.hear_tts_unavailable),
        Toast.LENGTH_SHORT
    ).show()
}
