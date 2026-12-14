package com.soundbox.india.data.db

import androidx.room.TypeConverter
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.core.security.SecretText

/**
 * Room converter for sensitive columns. Encryption is idempotent: an already-sealed envelope is
 * written back unchanged, so copying legacy rows through the DAO never double-encrypts them.
 * Both directions are wrapped defensively so Keystore quirks never crash Room queries at startup.
 */
class SecretTextConverter {

    @TypeConverter
    fun toStored(value: SecretText?): String? = value?.let { secret ->
        runCatching { SecretBox.write(secret.value) }.getOrElse { error ->
            AppLog.warn("secret", "Room SecretTextConverter write fallback", error)
            secret.value
        }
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
