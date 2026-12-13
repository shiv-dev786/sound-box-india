package dev.soundbox.local.core.model

data class AppSettings(
    val profileName: String = "",
    val language: Language = Language.ENGLISH,
    val theme: ThemeMode = ThemeMode.DARK,
    val muted: Boolean = false,
    val alertsEnabled: Boolean = true,
    val smsMode: Boolean = false,
    val endingNote: String = "",
    val thankYouMessage: String = "",
    val onboardingComplete: Boolean = false,
    /** Packages whose notifications are ignored even though they are supported. */
    val disabledApps: Set<String> = emptySet(),
    val speechRate: Float = DEFAULT_SPEECH_RATE,
    val speechPitch: Float = DEFAULT_SPEECH_PITCH,
    // --- Merchant payment announcement (Settings -> Payment Announcement) ---
    /** Master switch for spoken announcements. When off, payments are still recorded. */
    val merchantEnabled: Boolean = true,
    /** Shop/business name used by {shop}; falls back to [profileName] when blank. */
    val shopName: String = "",
    /** Optional sentence spoken before the payment sentence; may use template variables. */
    val openingSentence: String = "",
    /** Custom payment sentence; blank uses the built-in merchant template for the language. */
    val paymentTemplate: String = "",
    /** Optional closing sentence; blank falls back to thank-you message + ending note. */
    val endingSentence: String = "",
    val amountFormat: AmountFormat = AmountFormat.INDIAN_GROUPED,
    /** Android TTS voice name for the selected language; blank means the system default. */
    val voiceName: String = ""
) {
    companion object {
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val DEFAULT_SPEECH_PITCH = 1.0f
        const val MIN_SPEECH = 0.5f
        const val MAX_SPEECH = 2.0f
    }
}
