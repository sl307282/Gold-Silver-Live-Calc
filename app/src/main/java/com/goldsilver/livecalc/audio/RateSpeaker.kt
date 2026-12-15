package com.goldsilver.livecalc.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.TtsSpan
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.goldsilver.livecalc.util.RateSpeechFormatter
import com.goldsilver.livecalc.util.SpeechSpeed
import com.goldsilver.livecalc.util.SpokenRateLine
import com.goldsilver.livecalc.util.SpokenRateScript
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Application-scoped Text-to-Speech controller with:
 * - Lazy pre-warming (zero UI jank on sheet open)
 * - [AudioAttributes.USAGE_ASSISTANT] + [AudioFocusRequest]
 * - [ProcessLifecycleOwner] background auto-stop
 * - [TtsSpan.MoneyBuilder] and [TtsSpan.MeasureBuilder] rich speech spans
 * - Explicit missing-voice-pack detection with "Install voice" or "Use English" fallback
 */
class RateSpeaker(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private var tts: TextToSpeech? = null
    private var initRequested = false
    private var sessionId = 0
    private var activeScript: SpokenRateScript? = null
    private var activeSpeed: SpeechSpeed = SpeechSpeed.NORMAL

    private val _isTtsReady = MutableStateFlow(false)
    val isTtsReady: StateFlow<Boolean> = _isTtsReady.asStateFlow()

    private val _isTtsUnavailable = MutableStateFlow(false)
    val isTtsUnavailable: StateFlow<Boolean> = _isTtsUnavailable.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeLineIndex = MutableStateFlow(-1)
    val activeLineIndex: StateFlow<Int> = _activeLineIndex.asStateFlow()

    private val _missingVoiceLanguageTag = MutableStateFlow<String?>(null)
    val missingVoiceLanguageTag: StateFlow<String?> = _missingVoiceLanguageTag.asStateFlow()

    private val _didFallbackToEnglish = MutableStateFlow(false)
    val didFallbackToEnglish: StateFlow<Boolean> = _didFallbackToEnglish.asStateFlow()

    private val pendingReadyCallbacks = mutableListOf<() -> Unit>()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mainHandler.post { stop() }
            }
        }
    }

    private val focusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
    } else {
        null
    }

    private fun requestFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
            audioManager.abandonAudioFocusRequest(focusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    init {
        mainHandler.post {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    stop()
                }
            })
        }
    }

    fun prewarm() {
        mainHandler.post {
            if (initRequested) return@post
            initRequested = true
            val engine = TextToSpeech(appContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.setAudioAttributes(audioAttributes)
                        _isTtsReady.value = true
                        _isTtsUnavailable.value = false
                    } else {
                        _isTtsReady.value = false
                        _isTtsUnavailable.value = true
                    }
                    val callbacks = pendingReadyCallbacks.toList()
                    pendingReadyCallbacks.clear()
                    callbacks.forEach { it() }
                }
            }
            tts = engine
        }
    }

    fun startSession(
        script: SpokenRateScript,
        speed: SpeechSpeed,
        autoPlayIfAvailable: Boolean = true
    ) {
        activeScript = script
        activeSpeed = speed
        _missingVoiceLanguageTag.value = null
        _didFallbackToEnglish.value = false

        whenReady {
            val engine = tts
            if (_isTtsUnavailable.value || engine == null) {
                _isSpeaking.value = false
                _activeLineIndex.value = -1
                return@whenReady
            }
            attachProgressListener(engine, script)
            val available = checkAndApplyLocale(engine, script.targetTtsLocale)
            if (!available && script.languageTag != "en") {
                _missingVoiceLanguageTag.value = script.languageTag
                _isSpeaking.value = false
                _activeLineIndex.value = -1
            } else if (autoPlayIfAvailable) {
                speakFrom(startIndex = 0, speed = speed)
            }
        }
    }

    fun useEnglishFallback() {
        val script = activeScript ?: return
        val engine = tts ?: return
        if (!_isTtsReady.value || _isTtsUnavailable.value) return
        _missingVoiceLanguageTag.value = null
        _didFallbackToEnglish.value = true
        applyEnglishFallbackLocale(engine)
        speakFrom(startIndex = 0, speed = activeSpeed)
    }

    fun speakFrom(startIndex: Int, speed: SpeechSpeed) {
        val engine = tts ?: return
        val script = activeScript ?: return
        if (!_isTtsReady.value || _isTtsUnavailable.value) return

        activeSpeed = speed
        val lines = if (_didFallbackToEnglish.value) script.englishFallbackLines else script.lines
        val clampedStart = startIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))

        if (!requestFocus()) {
            _isSpeaking.value = false
            _activeLineIndex.value = -1
            return
        }

        sessionId += 1
        val currentSession = sessionId
        engine.setSpeechRate(speed.rate)
        _isSpeaking.value = true
        _activeLineIndex.value = clampedStart

        for (idx in clampedStart until lines.size) {
            val queueMode = if (idx == clampedStart) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            if (idx == 4 && idx > clampedStart) {
                engine.playSilentUtterance(250L, TextToSpeech.QUEUE_ADD, "rate_${currentSession}_pause_$idx")
            }
            val utteranceId = "rate_${currentSession}_line_$idx"
            val richText = toTtsCharSequence(lines[idx])
            engine.speak(richText, queueMode, null, utteranceId)
        }
    }

    fun setSpeed(speed: SpeechSpeed) {
        activeSpeed = speed
        tts?.setSpeechRate(speed.rate)
        if (_isSpeaking.value && _isTtsReady.value) {
            speakFrom(startIndex = _activeLineIndex.value.coerceAtLeast(0), speed = speed)
        }
    }

    fun stop() {
        sessionId += 1
        tts?.stop()
        abandonFocus()
        _isSpeaking.value = false
        _activeLineIndex.value = -1
    }

    fun buildInstallVoiceIntent(): Intent =
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun whenReady(callback: () -> Unit) {
        if (_isTtsReady.value || _isTtsUnavailable.value) {
            callback()
        } else {
            pendingReadyCallbacks.add(callback)
            prewarm()
        }
    }

    private fun attachProgressListener(engine: TextToSpeech, script: SpokenRateScript) {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val parsed = parseUtteranceId(utteranceId) ?: return
                val (idSession, lineIdx) = parsed
                mainHandler.post {
                    if (idSession != sessionId) return@post
                    _activeLineIndex.value = lineIdx
                    _isSpeaking.value = true
                }
            }

            override fun onDone(utteranceId: String?) {
                val parsed = parseUtteranceId(utteranceId) ?: return
                val (idSession, lineIdx) = parsed
                val lastIdx = (if (_didFallbackToEnglish.value) script.englishFallbackLines else script.lines).lastIndex
                mainHandler.post {
                    if (idSession != sessionId) return@post
                    if (lineIdx >= lastIdx) {
                        abandonFocus()
                        _isSpeaking.value = false
                        _activeLineIndex.value = -1
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                val parsed = parseUtteranceId(utteranceId) ?: return
                val (idSession, _) = parsed
                mainHandler.post {
                    if (idSession != sessionId) return@post
                    abandonFocus()
                    _isSpeaking.value = false
                    _activeLineIndex.value = -1
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                val parsed = parseUtteranceId(utteranceId) ?: return
                val (idSession, _) = parsed
                mainHandler.post {
                    if (idSession != sessionId) return@post
                    abandonFocus()
                    _isSpeaking.value = false
                    _activeLineIndex.value = -1
                }
            }
        })
    }

    private fun checkAndApplyLocale(engine: TextToSpeech, preferred: Locale): Boolean {
        val exactAvail = engine.isLanguageAvailable(preferred)
        if (exactAvail >= TextToSpeech.LANG_AVAILABLE) {
            engine.setLanguage(preferred)
            return true
        }
        if (preferred.country.isNotBlank()) {
            val langOnly = Locale.forLanguageTag(preferred.language)
            if (engine.isLanguageAvailable(langOnly) >= TextToSpeech.LANG_AVAILABLE) {
                engine.setLanguage(langOnly)
                return true
            }
        }
        return false
    }

    private fun applyEnglishFallbackLocale(engine: TextToSpeech) {
        if (engine.isLanguageAvailable(RateSpeechFormatter.FALLBACK_TTS_LOCALE) >= TextToSpeech.LANG_AVAILABLE) {
            engine.setLanguage(RateSpeechFormatter.FALLBACK_TTS_LOCALE)
        } else {
            engine.setLanguage(Locale.ENGLISH)
        }
    }

    private fun parseUtteranceId(utteranceId: String?): Pair<Int, Int>? {
        if (utteranceId == null || !utteranceId.startsWith("rate_")) return null
        val marker = "_line_"
        val markerIdx = utteranceId.indexOf(marker)
        if (markerIdx <= 5) return null
        val parsedSession = utteranceId.substring(5, markerIdx).toIntOrNull() ?: return null
        val lineIdx = utteranceId.substring(markerIdx + marker.length).toIntOrNull() ?: return null
        return parsedSession to lineIdx
    }

    companion object {
        fun toTtsCharSequence(line: SpokenRateLine): CharSequence {
            if (line.moneySpans.isEmpty() && line.measureSpans.isEmpty()) return line.text
            val ssb = SpannableStringBuilder(line.text)
            line.moneySpans.forEach { span ->
                if (span.start in 0..span.end && span.end <= ssb.length) {
                    val ttsSpan = TtsSpan.MoneyBuilder()
                        .setIntegerPart(span.integerPart)
                        .setCurrency(span.currencyCode)
                        .build()
                    ssb.setSpan(ttsSpan, span.start, span.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            line.measureSpans.forEach { span ->
                if (span.start in 0..span.end && span.end <= ssb.length) {
                    val ttsSpan = TtsSpan.MeasureBuilder()
                        .setNumber(span.number)
                        .setUnit(span.unit)
                        .build()
                    ssb.setSpan(ttsSpan, span.start, span.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            return ssb
        }
    }
}
