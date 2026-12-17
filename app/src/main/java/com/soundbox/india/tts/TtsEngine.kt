package com.soundbox.india.tts

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Immutable
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.VoiceGender
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

/** A selectable Android TTS voice for one language, as shown in the voice picker. */
@Immutable
data class TtsVoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isOffline: Boolean = true
)

@Immutable
data class OfflineVoiceStatus(
    val engineReady: Boolean = false,
    val languageInstalledOffline: Boolean = false,
    val offlineVoiceCount: Int = 0,
    val networkOnlyVoiceCount: Int = 0
)

enum class SpeakOutcome {
    SPOKEN,
    LANGUAGE_UNAVAILABLE,
    INTERRUPTED_OR_FAILED
}

enum class TtsInitStatus {
    INITIALIZING,
    READY,
    UNAVAILABLE
}

/**
 * Single process-wide TextToSpeech wrapper.
 *
 * Prevents double-speaking by:
 * 1. Serializing all playback with a Mutex so two callers never overlap.
 * 2. Always calling `tts.stop()` and speaking with `QUEUE_FLUSH` + a unique `utteranceId`.
 * 3. Matching callbacks strictly against the active `utteranceId` so flushed/stale utterances
 *    can never resume a newer continuation or spuriously trigger a fallback language retry.
 *
 * All TextToSpeech, AudioManager, and LoudnessEnhancer interactions are wrapped in safe error
 * handling so missing TTS services, DND restrictions, or unsupported audio effect HALs never
 * crash the app on startup or playback.
 */
class TtsEngine(context: Context) {

    private val appContext = context.applicationContext
    @Volatile
    private var engine: TextToSpeech? = null
    private val initStarted = AtomicBoolean(false)
    @Volatile
    private var isShutDown = false
    private val ready = CompletableDeferred<Boolean>()
    private var currentLocale: String? = null
    private val speakMutex = Mutex()
    private val activeUtteranceId = AtomicReference<String?>(null)

    private val _initStatus = MutableStateFlow(TtsInitStatus.INITIALIZING)
    val initStatus: StateFlow<TtsInitStatus> = _initStatus.asStateFlow()

    private val audioManager: AudioManager? = runCatching {
        appContext.getSystemService(AudioManager::class.java)
    }.onFailure { error ->
        AppLog.warn("tts", "AudioManager unavailable", error)
    }.getOrNull()

    private val speechAttributes: AudioAttributes? = runCatching {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }.onFailure { error ->
        AppLog.warn("tts", "AudioAttributes unavailable", error)
    }.getOrNull()

    private val focusRequest: AudioFocusRequest? = runCatching {
        val attrs = speechAttributes ?: return@runCatching null
        if (audioManager == null) return@runCatching null
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS ||
                    change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                ) {
                    activeUtteranceId.set(null)
                    runCatching { engine?.stop() }
                }
            }
            .build()
    }.onFailure { error ->
        AppLog.warn("tts", "AudioFocusRequest unavailable", error)
    }.getOrNull()

    init {
        runCatching {
            Handler(Looper.getMainLooper()).post { ensureEngineStarted() }
        }.onFailure {
            ensureEngineStarted()
        }
    }

    private fun ensureEngineStarted() {
        if (isShutDown || !initStarted.compareAndSet(false, true)) return
        engine = runCatching {
            TextToSpeech(appContext) { status ->
                val ok = status == TextToSpeech.SUCCESS && !isShutDown
                if (ok) {
                    runCatching {
                        speechAttributes?.let { attrs -> engine?.setAudioAttributes(attrs) }
                    }.onFailure { error ->
                        AppLog.warn("tts", "Failed to apply TTS audio attributes", error)
                    }
                    _initStatus.value = TtsInitStatus.READY
                } else {
                    if (!isShutDown) {
                        AppLog.warn("tts", "TTS engine initialisation returned status $status")
                    }
                    _initStatus.value = TtsInitStatus.UNAVAILABLE
                }
                if (!ready.isCompleted) ready.complete(ok)
            }
        }.onFailure { error ->
            AppLog.warn("tts", "TTS service unavailable on this device", error)
            _initStatus.value = TtsInitStatus.UNAVAILABLE
            if (!ready.isCompleted) ready.complete(false)
        }.getOrNull()
    }

    /** Detects the current active output route (Bluetooth, Wired Speaker, or Phone Speaker). */
    fun currentAudioOutputLabel(): String {
        val manager = audioManager ?: return "Phone Speaker"
        return runCatching {
            val outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            when {
                outputs.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                } -> "Bluetooth Speaker"
                outputs.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                } -> "Wired Speaker"
                else -> "Phone Speaker"
            }
        }.getOrDefault("Phone Speaker")
    }

    /** Syncs media stream volume proportionally to the user's chosen 0..100% soundbox volume. */
    fun applySystemVolume(percent: Int) {
        val manager = audioManager ?: return
        runCatching {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max > 0) {
                val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }
        }.onFailure { error ->
            AppLog.warn("tts", "Could not adjust system media volume", error)
        }
    }

    suspend fun speak(
        text: String,
        localeTag: String,
        rate: Float = 1.0f,
        pitch: Float = 1.0f,
        voiceName: String? = null,
        voiceGender: VoiceGender = VoiceGender.FEMALE,
        volumePercent: Int = 80,
        ultraLoudMode: Boolean = true
    ): SpeakOutcome = speakMutex.withLock {
        if (!initStarted.get()) {
            withContext(Dispatchers.Main.immediate) { ensureEngineStarted() }
        }
        val initialized = withTimeoutOrNull(INIT_TIMEOUT_MS) { ready.await() } ?: false
        if (!initialized) {
            AppLog.warn("tts", "Engine not ready")
            return@withLock SpeakOutcome.INTERRUPTED_OR_FAILED
        }
        val tts = engine ?: return@withLock SpeakOutcome.INTERRUPTED_OR_FAILED

        // Always flush any prior utterance cleanly before starting the new announcement.
        val configured = runCatching {
            tts.stop()
            speechAttributes?.let { tts.setAudioAttributes(it) }
            tts.setSpeechRate(rate.coerceIn(0.5f, 2.0f))

            if (currentLocale != localeTag) {
                val result = tts.setLanguage(Locale.forLanguageTag(localeTag))
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    AppLog.warn("tts", "Language not available: $localeTag")
                    return@runCatching SpeakOutcome.LANGUAGE_UNAVAILABLE
                }
                currentLocale = localeTag
            }

            val matchedGenderVoice = applyVoice(tts, localeTag, voiceName, voiceGender)
            val effectivePitch = when {
                !voiceName.isNullOrBlank() -> pitch
                voiceGender == VoiceGender.MALE -> {
                    if (matchedGenderVoice) (pitch * 0.88f) else (pitch * 0.74f)
                }
                else -> {
                    if (matchedGenderVoice) pitch else (pitch * 1.06f)
                }
            }.coerceIn(0.55f, 1.8f)
            tts.setPitch(effectivePitch)
            null
        }.getOrElse { error ->
            AppLog.warn("tts", "TTS configuration failed", error)
            SpeakOutcome.INTERRUPTED_OR_FAILED
        }
        if (configured != null) return@withLock configured

        // Safely ensure announcements are audible even when the phone's hardware media volume is
        // turned down or muted. In Safe Loud Mode we raise STREAM_MUSIC to device max and attach
        // a clamped LoudnessEnhancer (+1500 mB / +15 dB) within speaker distortion limits, then restore.
        var previousMusicVolume: Int? = null
        var loudnessEnhancer: LoudnessEnhancer? = null
        val audioSessionId: Int? = if (ultraLoudMode) {
            runCatching {
                audioManager?.generateAudioSessionId()?.takeIf { it > 0 }
            }.getOrNull()
        } else {
            null
        }

        val clampedPercent = volumePercent.coerceIn(0, 100)
        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId.set(utteranceId)

        requestFocus()
        val effectiveParamVolume = if (ultraLoudMode) {
            previousMusicVolume = boostSystemVolumeToMax()
            loudnessEnhancer = attachLoudnessEnhancer(audioSessionId)
            1.0f
        } else {
            val (savedVolume, paramVol) = ensureAudibleStandardVolume(clampedPercent)
            previousMusicVolume = savedVolume
            paramVol
        }

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, effectiveParamVolume)
            if (audioSessionId != null) {
                putInt(TextToSpeech.Engine.KEY_PARAM_SESSION_ID, audioSessionId)
            }
        }
        try {
            val completed = withTimeoutOrNull(UTTERANCE_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    val listenerResult = runCatching {
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) = Unit

                            override fun onDone(id: String?) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resume(true)
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(id: String?) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resume(false)
                                }
                            }

                            override fun onError(id: String?, errorCode: Int) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resume(false)
                                }
                            }

                            override fun onStop(id: String?, interrupted: Boolean) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resume(true)
                                }
                            }
                        })
                        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                    }.onFailure { error ->
                        AppLog.warn("tts", "TTS speak invocation failed", error)
                    }.getOrDefault(TextToSpeech.ERROR)

                    if (listenerResult != TextToSpeech.SUCCESS && continuation.isActive) {
                        continuation.resume(false)
                    }
                    continuation.invokeOnCancellation {
                        if (activeUtteranceId.get() == utteranceId) {
                            runCatching { tts.stop() }
                        }
                    }
                }
            }
            if (completed == null) {
                AppLog.warn("tts", "Utterance timed out")
                runCatching { tts.stop() }
                SpeakOutcome.INTERRUPTED_OR_FAILED
            } else if (completed) {
                SpeakOutcome.SPOKEN
            } else {
                SpeakOutcome.INTERRUPTED_OR_FAILED
            }
        } catch (error: Throwable) {
            AppLog.warn("tts", "Unexpected TTS playback error", error)
            SpeakOutcome.INTERRUPTED_OR_FAILED
        } finally {
            activeUtteranceId.compareAndSet(utteranceId, null)
            releaseLoudnessEnhancer(loudnessEnhancer)
            if (previousMusicVolume != null) {
                restoreSystemVolume(previousMusicVolume)
            }
            abandonFocus()
        }
    }

    private fun ensureAudibleStandardVolume(volumePercent: Int): Pair<Int?, Float> {
        if (volumePercent <= 0) return Pair(null, 0f)
        val manager = audioManager ?: return Pair(null, volumePercent / 100f)
        return runCatching {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max <= 0) return@runCatching Pair(null, volumePercent / 100f)
            val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val target = ((volumePercent / 100f) * max).toInt().coerceIn(1, max)
            if (current < target) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                Pair(current, 1.0f)
            } else {
                val scaled = if (current > 0) (target.toFloat() / current.toFloat()).coerceIn(0.15f, 1.0f) else 1.0f
                Pair(null, scaled)
            }
        }.onFailure { error ->
            AppLog.warn("tts", "Could not adjust standard announcement volume", error)
        }.getOrDefault(Pair(null, volumePercent / 100f))
    }

    private fun boostSystemVolumeToMax(): Int? {
        val manager = audioManager ?: return null
        return runCatching {
            val current = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max > 0 && current < max) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0)
            }
            current
        }.onFailure { error ->
            AppLog.warn("tts", "Could not boost system volume", error)
        }.getOrNull()
    }

    private fun restoreSystemVolume(previousVolume: Int) {
        val manager = audioManager ?: return
        runCatching {
            val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (max > 0) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, previousVolume.coerceIn(0, max), 0)
            }
        }.onFailure { error ->
            AppLog.warn("tts", "Could not restore system volume", error)
        }
    }

    private fun attachLoudnessEnhancer(sessionId: Int?): LoudnessEnhancer? {
        val candidates = buildList {
            if (sessionId != null && sessionId > 0) add(sessionId)
            add(0) // Global output mix fallback if OEM blocks per-session enhancer
        }
        for (id in candidates) {
            val enhancer = runCatching {
                LoudnessEnhancer(id).apply {
                    setTargetGain(SAFE_LOUD_GAIN_MB)
                    enabled = true
                }
            }.onFailure { error ->
                AppLog.warn("tts", "LoudnessEnhancer unavailable for session $id", error)
            }.getOrNull()
            if (enhancer != null) return enhancer
        }
        return null
    }

    private fun releaseLoudnessEnhancer(enhancer: LoudnessEnhancer?) {
        if (enhancer == null) return
        runCatching {
            enhancer.enabled = false
            enhancer.release()
        }
    }

    suspend fun voicesFor(localeTag: String): List<TtsVoiceOption> {
        if (!initStarted.get()) {
            withContext(Dispatchers.Main.immediate) { ensureEngineStarted() }
        }
        val initialized = withTimeoutOrNull(INIT_TIMEOUT_MS) { ready.await() } ?: false
        if (!initialized) return emptyList()
        val tts = engine ?: return emptyList()
        val wanted = runCatching { Locale.forLanguageTag(localeTag) }.getOrDefault(Locale.ENGLISH)
        return withContext(Dispatchers.IO) {
            runCatching {
                tts.voices.orEmpty()
                    .filter { it.locale?.language == wanted.language }
                    .map { voice -> optionFor(voice) }
                    .distinctBy { it.name }
                    .sortedBy { it.label.lowercase(Locale.ROOT) }
            }.onFailure { error ->
                AppLog.warn("tts", "Could not enumerate TTS voices", error)
            }.getOrDefault(emptyList())
        }
    }

    suspend fun offlineVoiceStatus(localeTag: String): OfflineVoiceStatus {
        if (!initStarted.get()) {
            withContext(Dispatchers.Main.immediate) { ensureEngineStarted() }
        }
        val initialized = withTimeoutOrNull(INIT_TIMEOUT_MS) { ready.await() } ?: false
        if (!initialized) return OfflineVoiceStatus(engineReady = false)
        val tts = engine ?: return OfflineVoiceStatus(engineReady = false)
        val wanted = runCatching { Locale.forLanguageTag(localeTag) }.getOrDefault(Locale.ENGLISH)
        return withContext(Dispatchers.IO) {
            runCatching {
                val matching = tts.voices.orEmpty().filter { it.locale?.language == wanted.language }
                val offlineCount = matching.count { !it.isNetworkConnectionRequired }
                val onlineCount = matching.count { it.isNetworkConnectionRequired }
                val langAvailability = tts.isLanguageAvailable(wanted)
                val langReady = offlineCount > 0 || langAvailability >= TextToSpeech.LANG_AVAILABLE
                OfflineVoiceStatus(
                    engineReady = true,
                    languageInstalledOffline = langReady,
                    offlineVoiceCount = offlineCount,
                    networkOnlyVoiceCount = onlineCount
                )
            }.getOrDefault(OfflineVoiceStatus(engineReady = true))
        }
    }

    private fun optionFor(voice: Voice): TtsVoiceOption {
        val locale = voice.locale?.toLanguageTag() ?: ""
        val isOffline = !voice.isNetworkConnectionRequired
        val quality = if (isOffline) "offline" else "online"
        val label = listOfNotNull(
            locale.takeIf { it.isNotBlank() },
            quality.takeIf { voice.name.isNotBlank() }
        ).joinToString(" · ").ifBlank { voice.name }
        return TtsVoiceOption(name = voice.name, label = label, localeTag = locale, isOffline = isOffline)
    }

    private fun applyVoice(
        tts: TextToSpeech,
        localeTag: String,
        voiceName: String?,
        voiceGender: VoiceGender
    ): Boolean {
        val wantedLanguage = runCatching { Locale.forLanguageTag(localeTag).language }.getOrDefault("en")
        return runCatching {
            val candidates = tts.voices.orEmpty().filter {
                it.locale?.language == wantedLanguage
            }
            if (!voiceName.isNullOrBlank()) {
                val explicit = candidates.firstOrNull { it.name == voiceName }
                if (explicit != null) {
                    tts.voice = explicit
                    return@runCatching true
                }
            }
            if (candidates.isEmpty()) return@runCatching false
            val maleTokens = listOf("male", "-end-", "-ene-", "-hid-", "-hie-", "-inm-", "gba", "tpd")
            val femaleTokens = listOf("female", "-ena-", "-enc-", "-hia-", "-hic-", "-inf-", "tpc")
            val preferredTokens = if (voiceGender == VoiceGender.MALE) maleTokens else femaleTokens
            val genderMatch = candidates.firstOrNull { voice ->
                val lower = voice.name.lowercase(Locale.ROOT)
                preferredTokens.any { token -> lower.contains(token) } && !voice.isNetworkConnectionRequired
            } ?: candidates.firstOrNull { voice ->
                val lower = voice.name.lowercase(Locale.ROOT)
                preferredTokens.any { token -> lower.contains(token) }
            }
            if (genderMatch != null) {
                tts.voice = genderMatch
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun stop() {
        activeUtteranceId.set(null)
        runCatching { engine?.stop() }
    }

    fun shutdown() {
        isShutDown = true
        if (!ready.isCompleted) ready.complete(false)
        activeUtteranceId.set(null)
        abandonFocus()
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }
        engine = null
    }

    private fun requestFocus() {
        val manager = audioManager ?: return
        val request = focusRequest ?: return
        runCatching {
            manager.requestAudioFocus(request)
        }.onFailure { error ->
            AppLog.warn("tts", "Audio focus request failed", error)
        }
    }

    private fun abandonFocus() {
        val manager = audioManager ?: return
        val request = focusRequest ?: return
        runCatching {
            manager.abandonAudioFocusRequest(request)
        }.onFailure { error ->
            AppLog.warn("tts", "Audio focus release failed", error)
        }
    }

    private companion object {
        const val INIT_TIMEOUT_MS = 10_000L
        const val UTTERANCE_TIMEOUT_MS = 20_000L
        /** +1500 mB (+15 dB) safe LoudnessEnhancer boost to improve clarity without speaker clipping. */
        const val SAFE_LOUD_GAIN_MB = 1500
    }
}
