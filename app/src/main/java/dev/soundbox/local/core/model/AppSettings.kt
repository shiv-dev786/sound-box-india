package dev.soundbox.local.core.model

data class AppSettings(
    val profileName: String = "",
    val language: Language = Language.HINDI,
    val theme: ThemeMode = ThemeMode.LIGHT,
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
    // --- Merchant payment announcement ---
    /** Master switch for spoken announcements. When off, payments are still recorded. */
    val merchantEnabled: Boolean = true,
    /** Shop/business name used by {shop}; falls back to [profileName] when blank. */
    val shopName: String = "",
    /** Editable shop location or owner note shown on the Home header. */
    val shopLocation: String = "",
    /** User-entered UPI ID for displaying their own customer QR code (blank by default). */
    val upiId: String = "",
    /** Optional sentence spoken before the payment sentence; may use template variables. */
    val openingSentence: String = "",
    /** Custom payment sentence; blank uses the built-in merchant template for the language. */
    val paymentTemplate: String = "",
    /** Optional closing sentence; blank falls back to thank-you message + ending note. */
    val endingSentence: String = "",
    val amountFormat: AmountFormat = AmountFormat.INDIAN_GROUPED,
    /** Android TTS voice name for the selected language; blank means the system default. */
    val voiceName: String = "",
    /** Preferred announcement volume percentage (0..100). */
    val announcementVolume: Int = DEFAULT_VOLUME,
    /** Auto-maxes STREAM_MUSIC + attaches 300% LoudnessEnhancer gain during announcements, then restores volume. */
    val ultraLoudMode: Boolean = true,
    /** Preferred TTS voice gender (Male / Female). */
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    /** Timestamp of the most recent Test Sound tap (0 if never tested). */
    val lastTestedAt: Long = 0L,
    /** Preferred announcement order preset (Payment First, Shop First, Payment Only, Custom). */
    val announcementPreset: AnnouncementPreset = AnnouncementPreset.PAYMENT_FIRST,
    /** Ordered list of 4 voice announcement blocks used in Custom Order mode. */
    val customBlockOrder: List<AnnouncementBlock> = AnnouncementBlock.defaultOrder,
    /** Enabled blocks in Custom Order mode (AMOUNT is always kept as safe fallback). */
    val enabledBlocks: Set<AnnouncementBlock> = AnnouncementBlock.defaultEnabled,
    // --- Local Data Privacy & Security toggles (all strictly local, no cloud upload) ---
    val shareAnonymousUsage: Boolean = false,
    val personalisedExperience: Boolean = false,
    val deviceOnlyBackup: Boolean = true,
    val appLockEnabled: Boolean = false,
    // --- Full-Screen Payment Received Pop-Up ---
    val fullScreenPopupEnabled: Boolean = true,
    val popupAutoDismiss: PopupAutoDismiss = PopupAutoDismiss.FIFTEEN_SECONDS
) {
    companion object {
        const val DEFAULT_SPEECH_RATE = 1.0f
        const val DEFAULT_SPEECH_PITCH = 1.0f
        const val MIN_SPEECH = 0.5f
        const val MAX_SPEECH = 2.0f
        const val DEFAULT_VOLUME = 80
    }
}
