package dev.soundbox.local.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.soundbox.local.core.model.AmountFormat
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.core.model.ThemeMode
import dev.soundbox.local.core.security.SecretBox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "soundbox_settings"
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
        // Merchant payment announcement settings (templates are encrypted like other voice text).
        val MERCHANT_ENABLED = booleanPreferencesKey("merchant_enabled")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val OPENING_SENTENCE = stringPreferencesKey("opening_sentence")
        val PAYMENT_TEMPLATE = stringPreferencesKey("payment_template")
        val ENDING_SENTENCE = stringPreferencesKey("ending_sentence")
        val AMOUNT_FORMAT = stringPreferencesKey("amount_format")
        val VOICE_NAME = stringPreferencesKey("voice_name")

        /** QR-only preference removed by older releases; kept solely to delete it once. */
        val LEGACY_UPI_ID = stringPreferencesKey("upi_id")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) {
                // Fail CLOSED on read error: do not restore a user-disabled control to a permissive
                // default. Keep payment processing OFF and speech muted; persisted values are not
                // overwritten on disk. A fresh/empty store (no error) still uses normal defaults.
                emit(
                    emptyPreferences().toMutablePreferences().apply {
                        this[Keys.ALERTS_ENABLED] = false
                        this[Keys.MUTED] = true
                        this[Keys.MERCHANT_ENABLED] = false
                    }
                )
            } else {
                throw error
            }
        }
        .map { prefs ->
            AppSettings(
                profileName = SecretBox.read(prefs[Keys.PROFILE_NAME].orEmpty())
                    .take(MAX_PROFILE_NAME),
                language = Language.fromCode(prefs[Keys.LANGUAGE]),
                theme = runCatching {
                    ThemeMode.valueOf(prefs[Keys.THEME] ?: ThemeMode.DARK.name)
                }.getOrDefault(ThemeMode.DARK),
                muted = prefs[Keys.MUTED] ?: false,
                alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
                smsMode = prefs[Keys.SMS_MODE] ?: false,
                endingNote = SecretBox.read(prefs[Keys.ENDING_NOTE].orEmpty()).take(MAX_NOTE),
                thankYouMessage = SecretBox.read(prefs[Keys.THANK_YOU].orEmpty()).take(MAX_NOTE),
                onboardingComplete = prefs[Keys.ONBOARDING] ?: false,
                disabledApps = prefs[Keys.DISABLED_APPS].orEmpty(),
                speechRate = (prefs[Keys.SPEECH_RATE] ?: AppSettings.DEFAULT_SPEECH_RATE)
                    .coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH),
                speechPitch = (prefs[Keys.SPEECH_PITCH] ?: AppSettings.DEFAULT_SPEECH_PITCH)
                    .coerceIn(AppSettings.MIN_SPEECH, AppSettings.MAX_SPEECH),
                merchantEnabled = prefs[Keys.MERCHANT_ENABLED] ?: true,
                shopName = SecretBox.read(prefs[Keys.SHOP_NAME].orEmpty()).take(MAX_SHOP_NAME),
                openingSentence = SecretBox.read(prefs[Keys.OPENING_SENTENCE].orEmpty())
                    .take(MAX_NOTE),
                paymentTemplate = SecretBox.read(prefs[Keys.PAYMENT_TEMPLATE].orEmpty())
                    .take(MAX_TEMPLATE),
                endingSentence = SecretBox.read(prefs[Keys.ENDING_SENTENCE].orEmpty())
                    .take(MAX_NOTE),
                amountFormat = AmountFormat.fromCode(prefs[Keys.AMOUNT_FORMAT]),
                voiceName = prefs[Keys.VOICE_NAME].orEmpty().take(MAX_VOICE_NAME)
            )
        }
        // Keystore-backed decryption of profile/voice values must never run on the UI thread.
        .flowOn(Dispatchers.IO)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setProfileName(value: String) =
        edit { it[Keys.PROFILE_NAME] = SecretBox.write(value.trim().take(MAX_PROFILE_NAME)) }

    /** Idempotent removal of the QR-only UPI ID written by older builds. */
    suspend fun purgeLegacyQrData() {
        context.settingsDataStore.edit { prefs -> prefs.remove(Keys.LEGACY_UPI_ID) }
    }

    suspend fun setLanguage(value: Language) = edit { it[Keys.LANGUAGE] = value.code }

    suspend fun setTheme(value: ThemeMode) = edit { it[Keys.THEME] = value.name }

    suspend fun setMuted(value: Boolean) = edit { it[Keys.MUTED] = value }

    suspend fun setAlertsEnabled(value: Boolean) = edit { it[Keys.ALERTS_ENABLED] = value }

    suspend fun setSmsMode(value: Boolean) = edit { it[Keys.SMS_MODE] = value }

    suspend fun setEndingNote(value: String) =
        edit { it[Keys.ENDING_NOTE] = SecretBox.write(value.trim().take(MAX_NOTE)) }

    suspend fun setThankYouMessage(value: String) =
        edit { it[Keys.THANK_YOU] = SecretBox.write(value.trim().take(MAX_NOTE)) }

    suspend fun setOnboardingComplete(value: Boolean) = edit { it[Keys.ONBOARDING] = value }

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
        edit { it[Keys.SHOP_NAME] = SecretBox.write(value.trim().take(MAX_SHOP_NAME)) }

    suspend fun setOpeningSentence(value: String) =
        edit { it[Keys.OPENING_SENTENCE] = SecretBox.write(value.trim().take(MAX_NOTE)) }

    suspend fun setPaymentTemplate(value: String) =
        edit { it[Keys.PAYMENT_TEMPLATE] = SecretBox.write(value.trim().take(MAX_TEMPLATE)) }

    suspend fun setEndingSentence(value: String) =
        edit { it[Keys.ENDING_SENTENCE] = SecretBox.write(value.trim().take(MAX_NOTE)) }

    suspend fun setAmountFormat(value: AmountFormat) =
        edit { it[Keys.AMOUNT_FORMAT] = value.code }

    /** Voice names are Android system identifiers, not sensitive data, so they stay unencrypted. */
    suspend fun setVoiceName(value: String) =
        edit { it[Keys.VOICE_NAME] = value.trim().take(MAX_VOICE_NAME) }

    suspend fun reset() {
        context.settingsDataStore.edit { it.clear() }
    }

    /**
     * Idempotent upgrade of values written by older builds in plaintext. Already-sealed
     * envelopes are left unchanged by [SecretBox.write].
     */
    suspend fun encryptSensitiveValues() {
        context.settingsDataStore.edit { prefs ->
            listOf(
                Keys.PROFILE_NAME, Keys.THANK_YOU, Keys.ENDING_NOTE,
                Keys.SHOP_NAME, Keys.OPENING_SENTENCE, Keys.PAYMENT_TEMPLATE, Keys.ENDING_SENTENCE
            ).forEach { key ->
                val stored = prefs[key].orEmpty()
                if (stored.isNotEmpty()) prefs[key] = SecretBox.write(stored)
            }
        }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { prefs -> block(prefs) }
    }

    private companion object {
        const val MAX_PROFILE_NAME = 60
        const val MAX_SHOP_NAME = 60
        const val MAX_NOTE = 200
        const val MAX_TEMPLATE = 300
        const val MAX_VOICE_NAME = 200
    }
}
