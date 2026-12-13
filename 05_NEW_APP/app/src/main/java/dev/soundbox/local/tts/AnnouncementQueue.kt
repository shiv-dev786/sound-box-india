package dev.soundbox.local.tts

import android.content.Context
import android.media.AudioManager
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal

class AnnouncementQueue(
    context: Context,
    private val tts: TtsEngine,
    private val settings: SettingsRepository,
    scope: CoroutineScope
) {
    private data class Announcement(
        val amount: BigDecimal?,
        val language: Language,
        /** Fully composed merchant text; null means compose the legacy phrase from [amount]. */
        val precomposed: String? = null,
        val thankYou: String = "",
        val endingNote: String = "",
        /** Explicit user-triggered previews bypass mute/merchant switches but never stale/call rules. */
        val isTest: Boolean = false,
        val createdAt: Long = System.currentTimeMillis()
    )

    private val audioManager = context.getSystemService(AudioManager::class.java)

    /**
     * Bounded on purpose: if speech is unavailable for a while, old amounts must not pile up in
     * memory (and must not be announced minutes later as if they were new).
     */
    private val channel = Channel<Announcement>(
        capacity = MAX_PENDING,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    init {
        scope.launch {
            for (announcement in channel) {
                process(announcement)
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
     * Enqueues an already-composed merchant announcement. The text is fixed at detection time
     * from the settings then in effect; speech rate/pitch/voice are read when it is spoken.
     */
    fun enqueueText(
        text: String,
        language: Language,
        amount: BigDecimal? = null,
        isTest: Boolean = false
    ) {
        if (text.isBlank()) return
        channel.trySend(
            Announcement(amount = amount, language = language, precomposed = text, isTest = isTest)
        )
    }

    fun test(language: Language, thankYouMessage: String, endingNote: String) {
        channel.trySend(
            Announcement(
                amount = BigDecimal("123"),
                language = language,
                thankYou = thankYouMessage,
                endingNote = endingNote,
                isTest = true
            )
        )
    }

    /** Drops pending announcements and stops the current utterance (used by "reset everything"). */
    fun clear() {
        while (channel.tryReceive().isSuccess) {
            // Drain without logging any announcement content.
        }
        tts.stop()
    }

    private suspend fun process(announcement: Announcement) {
        val current = settings.current()
        if (!announcement.isTest && current.muted) return
        if (!announcement.isTest && !current.merchantEnabled) return
        if (isStale(announcement)) return

        var attempts = 0
        while (isInCall() && attempts < MAX_CALL_WAIT_ATTEMPTS) {
            delay(CALL_WAIT_MS)
            attempts++
        }
        if (isStale(announcement)) return
        if (isInCall()) return

        val text = announcement.precomposed ?: AnnouncementComposer.compose(
            announcement.amount ?: BigDecimal.ZERO,
            announcement.language,
            announcement.thankYou,
            announcement.endingNote
        )
        val rate = current.speechRate
        val pitch = current.speechPitch
        val voice = current.voiceName.takeIf { it.isNotBlank() }
        val spoken = tts.speak(text, announcement.language.localeTag, rate, pitch, voice)
        if (!spoken && announcement.language != Language.ENGLISH) {
            val fallback = announcement.amount?.let { amount ->
                AnnouncementComposer.compose(
                    amount,
                    Language.ENGLISH,
                    announcement.thankYou,
                    announcement.endingNote
                )
            } ?: text
            tts.speak(fallback, Language.ENGLISH.localeTag, rate, pitch, voice)
        }
    }

    private fun isStale(announcement: Announcement): Boolean =
        System.currentTimeMillis() - announcement.createdAt > MAX_AGE_MS

    private fun isInCall(): Boolean {
        val mode = audioManager?.mode ?: return false
        return mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
    }

    private companion object {
        const val MAX_PENDING = 8
        const val MAX_AGE_MS = 120_000L
        const val CALL_WAIT_MS = 5_000L
        const val MAX_CALL_WAIT_ATTEMPTS = 6
    }
}
