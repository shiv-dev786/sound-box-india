package dev.soundbox.local.core.model

/** How the amount inside a merchant announcement is spoken/formatted. */
enum class AmountFormat(
    val code: String,
    val displayName: String,
    val displayNameHi: String
) {
    /** Plain digits as parsed: 1000, 250.5 */
    DIGITS("digits", "Digits", "अंक"),
    /** Indian digit grouping: 1,000, 12,34,567.50 */
    INDIAN_GROUPED("grouped", "Indian grouping", "भारतीय समूह"),
    /** Spoken number words (Hindi/English where a word table exists): एक हज़ार, one thousand */
    WORDS("words", "Spoken words", "बोले गए शब्द");

    companion object {
        fun fromCode(code: String?): AmountFormat =
            entries.firstOrNull { it.code == code } ?: INDIAN_GROUPED
    }
}
