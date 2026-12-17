package com.soundbox.india.core.model

import androidx.compose.runtime.Immutable

enum class UiLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी");

    companion object {
        fun fromCode(code: String?): UiLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AppLockTimeout(
    val code: String,
    val labelEn: String,
    val labelHi: String,
    val durationMs: Long
) {
    IMMEDIATE("immediate", "Immediately", "तुरंत", 0L),
    THIRTY_SECONDS("30s", "After 30 sec", "30 सेकंड बाद", 30_000L),
    ONE_MINUTE("1m", "After 1 min", "1 मिनट बाद", 60_000L),
    FIVE_MINUTES("5m", "After 5 min", "5 मिनट बाद", 300_000L);

    companion object {
        fun fromCode(code: String?): AppLockTimeout =
            entries.firstOrNull { it.code == code } ?: IMMEDIATE
    }
}

@Immutable
data class AppSettings(
    val profileName: String = "",
    val language: Language = Language.HINDI,
    val uiLanguage: UiLanguage = UiLanguage.ENGLISH,
    val theme: ThemeMode = ThemeMode.LIGHT,
    val use24HourTime: Boolean = false,
    val muted: Boolean = false,
    val alertsEnabled: Boolean = true,
    val smsMode: Boolean = false,
    val pauseOnCall: Boolean = true,
    val endingNote: String = "",
    val thankYouMessage: String = "",
    val onboardingComplete: Boolean = false,
    val notificationPermissionAskedOnce: Boolean = false,
    val smsPermissionAskedOnce: Boolean = false,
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
    /** Safe Loud Mode: raises STREAM_MUSIC within device limits + safe LoudnessEnhancer boost, then restores volume. */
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
    val appLockTimeout: AppLockTimeout = AppLockTimeout.IMMEDIATE,
    /** Opt-in: prevents recent-app screenshots, screen recording, and virtual-display capture on physical devices. */
    val screenPrivacyEnabled: Boolean = false,
    /** Masks payment amount and payer identity on lock-screen payment notifications. */
    val hideLockscreenAmounts: Boolean = true,
    /** Strictly disables all optional network features (including GitHub Release update checks). */
    val offlineModeOnly: Boolean = false,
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
