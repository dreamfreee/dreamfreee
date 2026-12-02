package com.example.voice

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

@Immutable
data class VoiceBotState(
    val isTtsReady: Boolean = false,
    val isTurkishSupported: Boolean = false,
    val isSpeaking: Boolean = false,
    val lastSpokenText: String? = null,
    val statusMessage: String = "Ses motoru hazırlanıyor...",
)

class VoiceAlertManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var speechRate: Float = 1.0f

    private val _state = MutableStateFlow(VoiceBotState())
    val state: StateFlow<VoiceBotState> = _state.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val trLocale = Locale("tr", "TR")
            val trResult = engine.setLanguage(trLocale)
            val turkishReady = trResult != TextToSpeech.LANG_MISSING_DATA &&
                trResult != TextToSpeech.LANG_NOT_SUPPORTED

            if (!turkishReady) {
                engine.setLanguage(Locale.getDefault())
            }

            engine.setSpeechRate(speechRate)
            engine.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = true)
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }
                },
            )

            _state.value = _state.value.copy(
                isTtsReady = true,
                isTurkishSupported = turkishReady,
                statusMessage = if (turkishReady) {
                    "Türkçe sesli bot hazır"
                } else {
                    "Sesli bot hazır (Cihaz varsayılan dili)"
                },
            )
        } else {
            _state.value = _state.value.copy(
                isTtsReady = false,
                statusMessage = "Ses motoru başlatılamadı",
            )
        }
    }

    fun updateSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 1.6f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(
        text: String,
        playChime: Boolean = true,
        vibrate: Boolean = true,
        interruptCurrent: Boolean = false,
    ) {
        val engine = tts
        _state.value = _state.value.copy(lastSpokenText = text)

        if (vibrate) {
            triggerPulseVibration()
        }

        if (playChime) {
            playAlertTone()
        }

        if (engine == null || !_state.value.isTtsReady) return

        scope.launch {
            if (playChime) delay(240L)
            val queueMode = if (interruptCurrent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.setSpeechRate(speechRate)
            engine.speak(text, queueMode, null, UUID.randomUUID().toString())
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _state.value = _state.value.copy(isSpeaking = false)
    }

    private fun playAlertTone() {
        runCatching {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
            toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            scope.launch {
                delay(300L)
                runCatching { toneGen.release() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerPulseVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                val vibrator = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator?.vibrate(90L)
                }
            }
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
