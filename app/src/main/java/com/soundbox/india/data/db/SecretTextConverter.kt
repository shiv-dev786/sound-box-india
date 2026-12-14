package com.soundbox.india.data.db

import androidx.room.TypeConverter
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.core.security.SecretText

/**
 * Room converter for sensitive columns. Encryption is idempotent: an already-sealed envelope is
 * written back unchanged, so migrating legacy rows never double-encrypts them.
 *
 * Writes fail closed via [SecretBox.write] so unencrypted payment amounts, payer names, or staff
 * phone numbers are never persisted to SQLite in plaintext.
 */
class SecretTextConverter {

    @TypeConverter
    fun toStored(value: SecretText?): String? = value?.let { secret ->
        SecretBox.write(secret.value)
    }

    @TypeConverter
    fun fromStored(value: String?): SecretText? = value?.let { stored ->
        val plain = runCatching { SecretBox.read(stored) }.getOrElse { error ->
            AppLog.warn("secret", "Room SecretTextConverter read fallback", error)
            if (SecretBox.isEncrypted(stored)) "" else stored
        }
        SecretText(plain)
    }
}
