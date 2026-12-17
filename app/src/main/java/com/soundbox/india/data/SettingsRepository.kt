package com.soundbox.india.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.AmountFormat
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.VoiceGender
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.core.theme.ThemeManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "soundbox_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { error ->
        AppLog.warn("settings", "Corrupted settings file replaced with safe defaults", error)
        emptyPreferences()
    }
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val MUTED = booleanPreferencesKey("muted")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val SMS_MODE = booleanPreferencesKey("sms_mode")
        val ENDING_NOTE = stringPreferencesKey("ending_note")
        val THANK_YOU = stringPreferencesKey("thank_you")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val DISABLED_APPS = stringSetPreferencesKey("disabled_apps")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val MERCHANT_ENABLED = booleanPreferencesKey("merchant_enabled")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_LOCATION = stringPreferencesKey("shop_location")
        val MERCHANT_UPI_ID = stringPreferencesKey("merchant_upi_id")
        val OPENING_SENTENCE = stringPreferencesKey("opening_sentence")
        val PAYMENT_TEMPLATE = stringPreferencesKey("payment_template")
        val ENDING_SENTENCE = stringPreferencesKey("ending_sentence")
        val AMOUNT_FORMAT = stringPreferencesKey("amount_format")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val ANNOUNCEMENT_VOLUME = intPreferencesKey("announcement_volume")
        val ULTRA_LOUD_MODE = booleanPreferencesKey("ultra_loud_mode")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val LAST_TESTED_AT = longPreferencesKey("last_tested_at")
        val ANNOUNCEMENT_PRESET = stringPreferencesKey("announcement_preset")
        val CUSTOM_BLOCK_ORDER = stringPreferencesKey("custom_block_order")
        val ENABLED_BLOCKS = stringPreferencesKey("enabled_blocks")
        val SHARE_ANON_USAGE = booleanPreferencesKey("share_anonymous_usage")
        val PERSONALISED_EXP = booleanPreferencesKey("personalised_experience")
        val DEVICE_ONLY_BACKUP = booleanPreferencesKey("device_only_backup")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT = stringPreferencesKey("app_lock_timeout")
        val SCREEN_PRIVACY_ENABLED = booleanPreferencesKey("screen_privacy_enabled")
        val HIDE_LOCKSCREEN_AMOUNTS = booleanPreferencesKey("hide_lockscreen_amounts")
        val OFFLINE_MODE_ONLY = booleanPreferencesKey("offline_mode_only")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val SMS_PERMISSION_ASKED = booleanPreferencesKey("sms_permission_asked")
        val FULL_SCREEN_POPUP_ENABLED = booleanPreferencesKey("full_screen_popup_enabled")
        val POPUP_AUTO_DISMISS = stringPreferencesKey("popup_auto_dismiss")
        val UI_LANGUAGE = stringPreferencesKey("ui_language")
        val USE_24H_TIME = booleanPreferencesKey("use_24h_time")
        val PAUSE_ON_CALL = booleanPreferencesKey("pause_on_call")

        val LEGACY_UPI_ID = stringPreferencesKey("upi_id")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is CancellationException) throw error
            AppLog.warn("settings", "Failed to read settings DataStore; using safe defaults", error)
            emit(emptyPreferences())
        }
        .map { prefs ->
            runCatching {
                AppSettings(
                    profileName = SecretBox.read(prefs[Keys.PROFILE_NAME].orEmpty())
                        .take(MAX_PROFILE_NAME),
                    language = prefs[Keys.LANGUAGE]?.let(Language::fromCode) ?: Language.HINDI,
                    uiLanguage = com.soundbox.india.core.model.UiLanguage.fromCode(prefs[Keys.UI_LANGUAGE]),
                    theme = runCatching {
                        val raw = prefs[Keys.THEME]
                        val resolved = if (raw.isNullOrBlank()) {
                            ThemeManager.currentTheme(context)
                        } else {
                            ThemeMode.valueOf(raw).also { mode ->
                                ThemeManager.writeCachedTheme(context, mode)
                            }
                        }
                        resolved
                    }.getOrDefault(ThemeManager.currentTheme(context)),
                    use24HourTime = prefs[Keys.USE_24H_TIME] ?: false,
                    muted = prefs[Keys.MUTED] ?: false,
                    alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
                    smsMode = prefs[Keys.SMS_MODE] ?: false,
                    pauseOnCall = prefs[Keys.PAUSE_ON_CALL] ?: true,
                    endingNote = SecretBox.read(prefs[Keys.ENDING_NOTE].orEmpty()).take(MAX_NOTE),
                    thankYouMessage = SecretBox.read(prefs[Keys.THANK_YOU].orEmpty()).take(MAX_NOTE),
                    onboardingComplete = prefs[Keys.ONBOARDING] ?: false,
                    notificationPermissionAskedOnce = prefs[Keys.NOTIFICATION_PERMISSION_ASKED] ?: false,
                    smsPermissionAskedOnce = prefs[Keys.SMS_PERMISSION_ASKED] ?: false,
                    disabledApps = prefs[Keys.DISABLED_APPS].orEmpty(),
                    speechRate = (prefs[Keys.SPEECH_RATE] ?: AppSettings.DEFAULT_SPEECH_RATE)
                        .coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH),
                    speechPitch = (prefs[Keys.SPEECH_PITCH] ?: AppSettings.DEFAULT_SPEECH_PITCH)
                        .coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH),
                    merchantEnabled = prefs[Keys.MERCHANT_ENABLED] ?: true,
                    shopName = SecretBox.read(prefs[Keys.SHOP_NAME].orEmpty()).take(MAX_SHOP_NAME),
                    shopLocation = SecretBox.read(prefs[Keys.SHOP_LOCATION].orEmpty()).take(MAX_SHOP_NAME),
                    upiId = SecretBox.read(prefs[Keys.MERCHANT_UPI_ID].orEmpty()).take(MAX_UPI_ID),
                    openingSentence = SecretBox.read(prefs[Keys.OPENING_SENTENCE].orEmpty())
                        .take(MAX_NOTE),
                    paymentTemplate = SecretBox.read(prefs[Keys.PAYMENT_TEMPLATE].orEmpty())
                        .take(MAX_TEMPLATE),
                    endingSentence = SecretBox.read(prefs[Keys.ENDING_SENTENCE].orEmpty())
                        .take(MAX_NOTE),
                    amountFormat = AmountFormat.fromCode(prefs[Keys.AMOUNT_FORMAT]),
                    voiceName = prefs[Keys.VOICE_NAME].orEmpty().take(MAX_VOICE_NAME),
                    announcementVolume = (prefs[Keys.ANNOUNCEMENT_VOLUME] ?: AppSettings.DEFAULT_VOLUME)
                        .coerceIn(0, 100),
                    ultraLoudMode = prefs[Keys.ULTRA_LOUD_MODE] ?: true,
                    voiceGender = VoiceGender.fromCode(prefs[Keys.VOICE_GENDER]),
                    lastTestedAt = prefs[Keys.LAST_TESTED_AT] ?: 0L,
                    announcementPreset = AnnouncementPreset.fromCode(prefs[Keys.ANNOUNCEMENT_PRESET]),
                    customBlockOrder = AnnouncementBlock.parseOrder(prefs[Keys.CUSTOM_BLOCK_ORDER]),
                    enabledBlocks = AnnouncementBlock.parseEnabled(prefs[Keys.ENABLED_BLOCKS]),
                    shareAnonymousUsage = prefs[Keys.SHARE_ANON_USAGE] ?: false,
                    personalisedExperience = prefs[Keys.PERSONALISED_EXP] ?: false,
                    deviceOnlyBackup = prefs[Keys.DEVICE_ONLY_BACKUP] ?: true,
                    appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
                    appLockTimeout = AppLockTimeout.fromCode(prefs[Keys.APP_LOCK_TIMEOUT]),
                    screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY_ENABLED] ?: false,
                    hideLockscreenAmounts = prefs[Keys.HIDE_LOCKSCREEN_AMOUNTS] ?: true,
                    offlineModeOnly = prefs[Keys.OFFLINE_MODE_ONLY] ?: false,
                    fullScreenPopupEnabled = prefs[Keys.FULL_SCREEN_POPUP_ENABLED] ?: true,
                    popupAutoDismiss = PopupAutoDismiss.fromCode(prefs[Keys.POPUP_AUTO_DISMISS])
                )
            }.getOrElse { error ->
                AppLog.warn("settings", "Settings mapping error; falling back to defaults", error)
                AppSettings()
            }
        }
        .flowOn(Dispatchers.IO)

    suspend fun current(): AppSettings = try {
        withTimeoutOrNull(READ_TIMEOUT_MS) { settings.first() } ?: AppSettings()
    } catch (ce: CancellationException) {
        throw ce
    } catch (t: Throwable) {
        AppLog.warn("settings", "Could not read current settings; returning defaults", t)
        AppSettings()
    }

    suspend fun setProfileName(value: String) =
        edit { writeEncrypted(it, Keys.PROFILE_NAME, value.trim().take(MAX_PROFILE_NAME)) }

    suspend fun purgeLegacyQrData() = edit { prefs ->
        prefs.remove(Keys.LEGACY_UPI_ID)
    }

    suspend fun setLanguage(value: Language) = edit { it[Keys.LANGUAGE] = value.code }

    suspend fun setUiLanguage(value: com.soundbox.india.core.model.UiLanguage) =
        edit { it[Keys.UI_LANGUAGE] = value.code }

    suspend fun setTheme(value: ThemeMode) {
        ThemeManager.writeCachedTheme(context, value)
        edit { it[Keys.THEME] = value.name }
    }

    suspend fun setUse24HourTime(value: Boolean) = edit { it[Keys.USE_24H_TIME] = value }

    suspend fun setMuted(value: Boolean) = edit { it[Keys.MUTED] = value }

    suspend fun setAlertsEnabled(value: Boolean) = edit { it[Keys.ALERTS_ENABLED] = value }

    suspend fun setSmsMode(value: Boolean) = edit { it[Keys.SMS_MODE] = value }

    suspend fun setPauseOnCall(value: Boolean) = edit { it[Keys.PAUSE_ON_CALL] = value }

    suspend fun setEndingNote(value: String) =
        edit { writeEncrypted(it, Keys.ENDING_NOTE, value.trim().take(MAX_NOTE)) }

    suspend fun setThankYouMessage(value: String) =
        edit { writeEncrypted(it, Keys.THANK_YOU, value.trim().take(MAX_NOTE)) }

    suspend fun setOnboardingComplete(value: Boolean) = edit { it[Keys.ONBOARDING] = value }

    suspend fun setNotificationPermissionAskedOnce(value: Boolean) =
        edit { it[Keys.NOTIFICATION_PERMISSION_ASKED] = value }

    suspend fun setSmsPermissionAskedOnce(value: Boolean) =
        edit { it[Keys.SMS_PERMISSION_ASKED] = value }

    suspend fun setAppEnabled(packageName: String, enabled: Boolean) = edit { prefs ->
        val current = prefs[Keys.DISABLED_APPS].orEmpty()
        prefs[Keys.DISABLED_APPS] = if (enabled) current - packageName else current + packageName
    }

    suspend fun setSpeechRate(value: Float) = edit {
        it[Keys.SPEECH_RATE] = value.coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH)
    }

    suspend fun setSpeechPitch(value: Float) = edit {
        it[Keys.SPEECH_PITCH] = value.coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH)
    }

    suspend fun setMerchantEnabled(value: Boolean) = edit { it[Keys.MERCHANT_ENABLED] = value }

    suspend fun setShopName(value: String) =
        edit { writeEncrypted(it, Keys.SHOP_NAME, value.trim().take(MAX_SHOP_NAME)) }

    suspend fun setShopLocation(value: String) =
        edit { writeEncrypted(it, Keys.SHOP_LOCATION, value.trim().take(MAX_SHOP_NAME)) }

    suspend fun setUpiId(value: String) =
        edit { writeEncrypted(it, Keys.MERCHANT_UPI_ID, value.trim().take(MAX_UPI_ID)) }

    suspend fun setOpeningSentence(value: String) =
        edit { writeEncrypted(it, Keys.OPENING_SENTENCE, value.trim().take(MAX_NOTE)) }

    suspend fun setPaymentTemplate(value: String) =
        edit { writeEncrypted(it, Keys.PAYMENT_TEMPLATE, value.trim().take(MAX_TEMPLATE)) }

    suspend fun setEndingSentence(value: String) =
        edit { writeEncrypted(it, Keys.ENDING_SENTENCE, value.trim().take(MAX_NOTE)) }

    suspend fun setAmountFormat(value: AmountFormat) =
        edit { it[Keys.AMOUNT_FORMAT] = value.code }

    suspend fun setVoiceName(value: String) =
        edit { it[Keys.VOICE_NAME] = value.trim().take(MAX_VOICE_NAME) }

    suspend fun setAnnouncementVolume(value: Int) =
        edit { it[Keys.ANNOUNCEMENT_VOLUME] = value.coerceIn(0, 100) }

    suspend fun setUltraLoudMode(value: Boolean) =
        edit { it[Keys.ULTRA_LOUD_MODE] = value }

    suspend fun setVoiceGender(value: VoiceGender) =
        edit { it[Keys.VOICE_GENDER] = value.code }

    suspend fun setLastTestedAt(timestampMs: Long) =
        edit { it[Keys.LAST_TESTED_AT] = timestampMs }

    suspend fun setAnnouncementPreset(preset: AnnouncementPreset) =
        edit { it[Keys.ANNOUNCEMENT_PRESET] = preset.code }

    suspend fun setCustomBlockOrder(order: List<AnnouncementBlock>) =
        edit { it[Keys.CUSTOM_BLOCK_ORDER] = AnnouncementBlock.serializeOrder(order) }

    suspend fun setEnabledBlocks(enabled: Set<AnnouncementBlock>) =
        edit { it[Keys.ENABLED_BLOCKS] = AnnouncementBlock.serializeEnabled(enabled) }

    suspend fun setShareAnonymousUsage(value: Boolean) =
        edit { it[Keys.SHARE_ANON_USAGE] = value }

    suspend fun setPersonalisedExperience(value: Boolean) =
        edit { it[Keys.PERSONALISED_EXP] = value }

    suspend fun setDeviceOnlyBackup(value: Boolean) =
        edit { it[Keys.DEVICE_ONLY_BACKUP] = value }

    suspend fun setAppLockEnabled(value: Boolean) =
        edit { it[Keys.APP_LOCK_ENABLED] = value }

    suspend fun setAppLockTimeout(value: AppLockTimeout) =
        edit { it[Keys.APP_LOCK_TIMEOUT] = value.code }

    suspend fun setScreenPrivacyEnabled(value: Boolean) =
        edit { it[Keys.SCREEN_PRIVACY_ENABLED] = value }

    suspend fun setHideLockscreenAmounts(value: Boolean) =
        edit { it[Keys.HIDE_LOCKSCREEN_AMOUNTS] = value }

    suspend fun setOfflineModeOnly(value: Boolean) =
        edit { it[Keys.OFFLINE_MODE_ONLY] = value }

    suspend fun setFullScreenPopupEnabled(value: Boolean) =
        edit { it[Keys.FULL_SCREEN_POPUP_ENABLED] = value }

    suspend fun setPopupAutoDismiss(value: PopupAutoDismiss) =
        edit { it[Keys.POPUP_AUTO_DISMISS] = value.code }

    fun storageSizeBytes(): Long = runCatching {
        val file = java.io.File(context.filesDir, "datastore/soundbox_settings.preferences_pb")
        if (file.exists()) file.length() else 0L
    }.getOrDefault(0L)

    suspend fun reset() {
        ThemeManager.clearCachedTheme(context)
        edit { it.clear() }
    }

    suspend fun encryptSensitiveValues() = edit { prefs ->
        listOf(
            Keys.PROFILE_NAME, Keys.THANK_YOU, Keys.ENDING_NOTE,
            Keys.SHOP_NAME, Keys.SHOP_LOCATION, Keys.MERCHANT_UPI_ID,
            Keys.OPENING_SENTENCE, Keys.PAYMENT_TEMPLATE, Keys.ENDING_SENTENCE
        ).forEach { key ->
            val stored = prefs[key].orEmpty()
            if (stored.isNotEmpty() && !SecretBox.isEncrypted(stored)) {
                val sealed = SecretBox.tryWrite(stored)
                if (sealed != null) prefs[key] = sealed
            }
        }
    }

    private fun writeEncrypted(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        key: Preferences.Key<String>,
        plain: String
    ) {
        if (plain.isEmpty()) {
            prefs[key] = ""
            return
        }
        val sealed = SecretBox.tryWrite(plain)
        if (sealed != null) {
            prefs[key] = sealed
        } else {
            AppLog.warn("settings", "Skipped persisting sensitive setting because Android Keystore is unavailable")
        }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            context.settingsDataStore.edit { prefs -> block(prefs) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("settings", "Could not persist settings update", t)
        }
    }

    private companion object {
        const val READ_TIMEOUT_MS = 5_000L
        const val MAX_PROFILE_NAME = 60
        const val MAX_SHOP_NAME = 60
        const val MAX_UPI_ID = 80
        const val MAX_NOTE = 200
        const val MAX_TEMPLATE = 300
        const val MAX_VOICE_NAME = 200
    }
}
