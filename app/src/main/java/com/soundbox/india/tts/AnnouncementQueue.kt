package com.soundbox.india.tts

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.Language
import com.soundbox.india.data.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.concurrent.atomic.AtomicLong

class AnnouncementQueue(
    context: Context,
    private val tts: TtsEngine,
    private val settings: SettingsRepository,
    scope: CoroutineScope
) {
    private data class Announcement(
        val amount: BigDecimal?,
        val language: Language,
        val precomposed: String? = null,
        val thankYou: String = "",
        val endingNote: String = "",
        val isTest: Boolean = false,
        val createdAt: Long = System.currentTimeMillis()
    )

    private val audioManager: AudioManager? = runCatching {
        context.applicationContext.getSystemService(AudioManager::class.java)
    }.getOrNull()

    /** Strict 1000ms debounce guard so rapid double-taps on Test Sound never play twice. */
    private val lastTestTriggerElapsed = AtomicLong(0L)

    /** Deduplicates identical real payment texts triggered within 3 seconds. */
    @Volatile
    private var lastSpokenText: String = ""
    @Volatile
    private var lastSpokenElapsed: Long = 0L

    private val channel = Channel<Announcement>(
        capacity = MAX_PENDING,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    init {
        scope.launch {
            for (announcement in channel) {
                try {
                    process(announcement)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (error: Throwable) {
                    AppLog.warn("tts", "Failed to process announcement safely", error)
                }
            }
        }
    }

    fun enqueue(
        amount: BigDecimal,
        language: Language,
        thankYouMessage: String,
        endingNote: String
    ) {
        channel.trySend(Announcement(amount, language, thankYou = thankYouMessage, endingNote = endingNote))
    }

    /**
     * Enqueues an announcement.
     * For [isTest] = true: enforces strict 1000ms debounce, clears pending queue items, and
     * immediately stops any currently playing utterance so only ONE sound ever plays.
     */
    fun enqueueText(
        text: String,
        language: Language,
        amount: BigDecimal? = null,
        isTest: Boolean = false
    ): Boolean {
        if (text.isBlank()) return false
        val nowElapsed = SystemClock.elapsedRealtime()
        if (isTest) {
            val prev = lastTestTriggerElapsed.get()
            if (nowElapsed - prev < TEST_DEBOUNCE_MS) {
                return false
            }
            if (!lastTestTriggerElapsed.compareAndSet(prev, nowElapsed)) {
                return false
            }
            // Drain any stale pending items and flush current TTS before speaking the new test.
            while (channel.tryReceive().isSuccess) {
                // drain
            }
            tts.stop()
        } else {
            // Prevent identical payment announcements from speaking back-to-back within 3 seconds.
            if (text == lastSpokenText && nowElapsed - lastSpokenElapsed < PAYMENT_DEDUP_MS) {
                return false
            }
            lastSpokenText = text
            lastSpokenElapsed = nowElapsed
        }
        channel.trySend(
            Announcement(amount = amount, language = language, precomposed = text, isTest = isTest)
        )
        return true
    }

    fun test(language: Language, thankYouMessage: String, endingNote: String): Boolean {
        val text = AnnouncementComposer.compose(
            BigDecimal("500"),
            language,
            thankYouMessage,
            endingNote
        )
        return enqueueText(text, language, BigDecimal("500"), isTest = true)
    }

    fun clear() {
        while (channel.tryReceive().isSuccess) {
            // Drain without logging any announcement content.
        }
        tts.stop()
        lastSpokenText = ""
        lastSpokenElapsed = 0L
    }

    private suspend fun process(announcement: Announcement) {
        val current = settings.current()
        if (!announcement.isTest && current.muted) return
        if (!announcement.isTest && !current.merchantEnabled) return
        if (isStale(announcement)) return

        if (current.pauseOnCall) {
            var attempts = 0
            while (isInCall() && attempts < MAX_CALL_WAIT_ATTEMPTS) {
                delay(CALL_WAIT_MS)
                attempts++
            }
            if (isStale(announcement)) return
            if (isInCall()) return
        }

        val text = announcement.precomposed ?: AnnouncementComposer.compose(
            announcement.amount ?: BigDecimal.ZERO,
            announcement.language,
            announcement.thankYou,
            announcement.endingNote
        )
        val rate = current.speechRate
        val pitch = current.speechPitch
        val voice = current.voiceName.takeIf { it.isNotBlank() }
        val gender = current.voiceGender
        val volume = current.announcementVolume
        val ultraLoud = current.ultraLoudMode
        val outcome = tts.speak(
            text = text,
            localeTag = announcement.language.localeTag,
            rate = rate,
            pitch = pitch,
            voiceName = voice,
            voiceGender = gender,
            volumePercent = volume,
            ultraLoudMode = ultraLoud
        )
        // Only fall back to English if the requested language pack is genuinely unavailable on the
        // device — NEVER retry after interruption or successful playback (prevents double voice).
        if (outcome == SpeakOutcome.LANGUAGE_UNAVAILABLE && announcement.language != Language.ENGLISH) {
            val fallback = announcement.amount?.let { amount ->
                AnnouncementComposer.compose(
                    amount,
                    Language.ENGLISH,
                    announcement.thankYou,
                    announcement.endingNote
                )
            } ?: text
            tts.speak(
                text = fallback,
                localeTag = Language.ENGLISH.localeTag,
                rate = rate,
                pitch = pitch,
                voiceName = voice,
                voiceGender = gender,
                volumePercent = volume,
                ultraLoudMode = ultraLoud
            )
        }
    }

    private fun isStale(announcement: Announcement): Boolean =
        System.currentTimeMillis() - announcement.createdAt > MAX_AGE_MS

    private fun isInCall(): Boolean = runCatching {
        val mode = audioManager?.mode ?: return@runCatching false
        mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }.getOrDefault(false)

    private companion object {
        const val MAX_PENDING = 8
        const val MAX_AGE_MS = 120_000L
        const val CALL_WAIT_MS = 5_000L
        const val MAX_CALL_WAIT_ATTEMPTS = 6
        const val TEST_DEBOUNCE_MS = 1_000L
        const val PAYMENT_DEDUP_MS = 3_000L
    }
}
