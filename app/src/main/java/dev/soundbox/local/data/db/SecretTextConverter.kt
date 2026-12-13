package dev.soundbox.local.data.db

import androidx.room.TypeConverter
import dev.soundbox.local.core.security.SecretBox
import dev.soundbox.local.core.security.SecretText

/**
 * Room converter for sensitive columns. Encryption is idempotent: an already-sealed envelope is
 * written back unchanged, so copying legacy rows through the DAO never double-encrypts them.
 */
class SecretTextConverter {

    @TypeConverter
    fun toStored(value: SecretText?): String? = value?.let { SecretBox.write(it.value) }

    @TypeConverter
    fun fromStored(value: String?): SecretText? = value?.let { SecretText(SecretBox.read(it)) }
}
