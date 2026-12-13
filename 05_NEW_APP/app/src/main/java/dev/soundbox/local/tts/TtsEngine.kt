package dev.soundbox.local.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import dev.soundbox.local.core.common.AppLog
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/** A selectable Android TTS voice for one language, as shown in the voice picker. */
data class TtsVoiceOption(
    /** Stable Android voice name persisted in settings; blank in the UI means system default. */
    val name: String,
    val label: String,
    val localeTag: String
)

class TtsEngine(context: Context) {

    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    private val ready = CompletableDeferred<Boolean>()
    private var currentLocale: String? = null

    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    private val speechAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusRequest: AudioFocusRequest? = audioManager?.let { manager ->
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttributes)
            .setOnAudioFocusChangeListener { }
            .build()
    }

    init {
        engine = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.setAudioAttributes(speechAttributes)
            } else {
                AppLog.warn("tts", "Engine initialisation failed")
            }
            if (!ready.isCompleted) ready.complete(status == TextToSpeech.SUCCESS)
        }
    }

    suspend fun speak(
        text: String,
        localeTag: String,
        rate: Float = 1.0f,
        pitch: Float = 1.0f,
        voiceName: String? = null
    ): Boolean {
        val initialized = withTimeoutOrNull(INIT_TIMEOUT_MS) { ready.await() } ?: false
        if (!initialized) {
            AppLog.warn("tts", "Engine not ready")
            return false
        }
        val tts = engine ?: return false
        tts.setAudioAttributes(speechAttributes)
        tts.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        tts.setPitch(pitch.coerceIn(0.5f, 2.0f))

        if (currentLocale != localeTag) {
            val result = tts.setLanguage(Locale.forLanguageTag(localeTag))
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                AppLog.warn("tts", "Language not available")
                return false
            }
            currentLocale = localeTag
        }
        applyVoice(tts, localeTag, voiceName)

        requestFocus()
        try {
            return withTimeoutOrNull(UTTERANCE_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    val utteranceId = UUID.randomUUID().toString()
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) = Unit

                        override fun onDone(id: String?) {
                            if (continuation.isActive) continuation.resume(true)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            if (continuation.isActive) continuation.resume(false)
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            if (continuation.isActive) continuation.resume(false)
                        }
                    })
                    val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                    if (result != TextToSpeech.SUCCESS && continuation.isActive) {
                        continuation.resume(false)
                    }
                    continuation.invokeOnCancellation {
                        // Timeout or caller cancellation: stop this utterance so the queue can move on.
                        tts.stop()
                    }
                }
            } ?: run {
                AppLog.warn("tts", "Utterance timed out")
                tts.stop()
                false
            }
        } finally {
            abandonFocus()
        }
    }

    /** Voices installed for [localeTag]; empty when the engine has none (system default is used). */
    suspend fun voicesFor(localeTag: String): List<TtsVoiceOption> {
        val initialized = withTimeoutOrNull(INIT_TIMEOUT_MS) { ready.await() } ?: false
        if (!initialized) return emptyList()
        val tts = engine ?: return emptyList()
        val wanted = Locale.forLanguageTag(localeTag)
        return runCatching {
            tts.voices.orEmpty()
                .filter { it.locale.language == wanted.language }
                .map { voice -> optionFor(voice) }
                .distinctBy { it.name }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }.getOrDefault(emptyList())
    }

    private fun optionFor(voice: Voice): TtsVoiceOption {
        val locale = voice.locale?.toLanguageTag() ?: ""
        val quality = when {
            voice.isNetworkConnectionRequired -> "online"
            else -> "offline"
        }
        val label = listOfNotNull(
            locale.takeIf { it.isNotBlank() },
            quality.takeIf { voice.name.isNotBlank() }
        ).joinToString(" · ").ifBlank { voice.name }
        return TtsVoiceOption(name = voice.name, label = label, localeTag = locale)
    }

    /**
     * Applies the user's selected voice when it belongs to the current language. A stale or
     * uninstalled selection is ignored silently so announcements still speak with the default.
     */
    private fun applyVoice(tts: TextToSpeech, localeTag: String, voiceName: String?) {
        if (voiceName.isNullOrBlank()) return
        val wantedLanguage = Locale.forLanguageTag(localeTag).language
        runCatching {
            val match = tts.voices.orEmpty().firstOrNull { voice ->
                voice.name == voiceName && voice.locale?.language == wantedLanguage
            } ?: return
            tts.voice = match
        }
    }

    fun stop() {
        engine?.stop()
    }

    fun shutdown() {
        abandonFocus()
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    private fun requestFocus() {
        val manager = audioManager ?: return
        val request = focusRequest ?: return
        try {
            manager.requestAudioFocus(request)
        } catch (error: RuntimeException) {
            // Focus is an optimisation; never block an announcement because of it.
            AppLog.warn("tts", "Audio focus request failed", error)
        }
    }

    private fun abandonFocus() {
        val manager = audioManager ?: return
        val request = focusRequest ?: return
        try {
            manager.abandonAudioFocusRequest(request)
        } catch (error: RuntimeException) {
            AppLog.warn("tts", "Audio focus release failed", error)
        }
    }

    private companion object {
        const val INIT_TIMEOUT_MS = 10_000L

        /**
         * A callback is expected for every utterance. Some OEM TTS engines never call back when
         * they are killed mid-sentence; without this bound the announcement queue would stall
         * permanently.
         */
        const val UTTERANCE_TIMEOUT_MS = 20_000L
    }
}
