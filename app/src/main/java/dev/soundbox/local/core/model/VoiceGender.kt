package dev.soundbox.local.core.model

enum class VoiceGender(val code: String, val label: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female");

    companion object {
        fun fromCode(code: String?): VoiceGender =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FEMALE
    }
}
