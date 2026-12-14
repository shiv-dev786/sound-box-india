package dev.soundbox.local.core.model

/**
 * Controls how long the full-screen payment received pop-up remains open before auto-closing
 * so a busy shop phone display never gets stuck on an old alert.
 */
enum class PopupAutoDismiss(
    val code: String,
    val seconds: Int,
    val labelEn: String,
    val labelHi: String
) {
    EIGHT_SECONDS(
        code = "8s",
        seconds = 8,
        labelEn = "8s",
        labelHi = "8 सेकंड"
    ),
    FIFTEEN_SECONDS(
        code = "15s",
        seconds = 15,
        labelEn = "15s",
        labelHi = "15 सेकंड"
    ),
    MANUAL(
        code = "manual",
        seconds = 0,
        labelEn = "Manual",
        labelHi = "मैनुअल"
    );

    companion object {
        fun fromCode(code: String?): PopupAutoDismiss =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FIFTEEN_SECONDS
    }
}
