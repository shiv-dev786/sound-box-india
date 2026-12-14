package dev.soundbox.local.data.db

import androidx.room.TypeConverter
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.core.security.SecretBox
import dev.soundbox.local.core.security.SecretText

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
