package com.soundbox.india.detection

import android.app.Notification
import android.os.Bundle

/**
 * Safely extracted, null-checked text fields from an Android [Notification].
 */
data class ExtractedNotificationText(
    val title: String? = null,
    val titleBig: String? = null,
    val text: String? = null,
    val bigText: String? = null,
    val subText: String? = null,
    val textLines: List<String> = emptyList(),
    val tickerText: String? = null
) {
    fun isEmpty(): Boolean =
        title.isNullOrBlank() &&
            titleBig.isNullOrBlank() &&
            text.isNullOrBlank() &&
            bigText.isNullOrBlank() &&
            subText.isNullOrBlank() &&
            textLines.all { it.isBlank() } &&
            tickerText.isNullOrBlank()
}

/**
 * Extracts and combines text fields from Android notifications without ever throwing on missing,
 * null, or non-string extras, and prevents truncated previews (`EXTRA_TEXT`) from duplicating or
 * conflicting with full expanded bodies (`EXTRA_BIG_TEXT`).
 */
object NotificationTextExtractor {

    fun extract(notification: Notification?): ExtractedNotificationText {
        if (notification == null) return ExtractedNotificationText()
        val extras = runCatching { notification.extras }.getOrNull()
        val ticker = runCatching { notification.tickerText?.toString()?.trim()?.takeIf { it.isNotEmpty() } }
            .getOrNull()
        if (extras == null) {
            return ExtractedNotificationText(tickerText = ticker)
        }
        return ExtractedNotificationText(
            title = safeString(extras, Notification.EXTRA_TITLE),
            titleBig = safeString(extras, Notification.EXTRA_TITLE_BIG),
            text = safeString(extras, Notification.EXTRA_TEXT),
            bigText = safeString(extras, Notification.EXTRA_BIG_TEXT),
            subText = safeString(extras, Notification.EXTRA_SUB_TEXT),
            textLines = safeTextLines(extras, Notification.EXTRA_TEXT_LINES),
            tickerText = ticker
        )
    }

    /**
     * Combines extracted fields cleanly for payment parsing:
     * - Prefers [bigText] over a truncated or duplicate [text] preview (avoiding fake second
     *   amounts like `"You received ₹50..."` + `"You received ₹500 from Rahul"`).
     * - Deduplicates overlapping [title] / [titleBig] / [subText] / [textLines].
     * - Falls back to [tickerText] when extras are empty.
     */
    fun combine(
        title: String?,
        text: String?,
        bigText: String?,
        titleBig: String? = null,
        subText: String? = null,
        textLines: List<String> = emptyList(),
        tickerText: String? = null
    ): String {
        val parts = mutableListOf<String>()

        fun addIfDistinct(candidate: String?) {
            val cleaned = candidate?.trim()?.takeIf { it.isNotEmpty() } ?: return
            val alreadyCovered = parts.any { existing ->
                existing.equals(cleaned, ignoreCase = true) ||
                    existing.contains(cleaned, ignoreCase = true)
            }
            if (!alreadyCovered) {
                parts += cleaned
            }
        }

        // Choose the richer title first so shorter duplicate titles don't repeat.
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        val cleanTitleBig = titleBig?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanTitleBig != null && (cleanTitle == null || cleanTitleBig.length >= cleanTitle.length)) {
            addIfDistinct(cleanTitleBig)
            if (cleanTitle != null && !isTruncatedPrefixOf(cleanTitle, cleanTitleBig)) {
                addIfDistinct(cleanTitle)
            }
        } else {
            addIfDistinct(cleanTitle)
            if (cleanTitleBig != null && (cleanTitle == null || !isTruncatedPrefixOf(cleanTitleBig, cleanTitle))) {
                addIfDistinct(cleanTitleBig)
            }
        }

        // Prefer bigText over text when both exist; skip text if it's a truncated prefix of bigText.
        val cleanBig = bigText?.trim()?.takeIf { it.isNotEmpty() }
        val cleanText = text?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanBig != null) {
            addIfDistinct(cleanBig)
            if (cleanText != null && !isTruncatedPrefixOf(cleanText, cleanBig)) {
                addIfDistinct(cleanText)
            }
        } else {
            addIfDistinct(cleanText)
        }

        // InboxStyle lines (only add lines not already covered by body text).
        for (line in textLines) {
            addIfDistinct(line)
        }

        // Subtext occasionally carries app/account metadata or amount details.
        addIfDistinct(subText)

        // Fallback to tickerText only if extras yielded nothing useful.
        if (parts.isEmpty()) {
            addIfDistinct(tickerText)
        }

        return parts.joinToString(" ").trim()
    }

    fun combine(extracted: ExtractedNotificationText): String = combine(
        title = extracted.title,
        text = extracted.text,
        bigText = extracted.bigText,
        titleBig = extracted.titleBig,
        subText = extracted.subText,
        textLines = extracted.textLines,
        tickerText = extracted.tickerText
    )

    internal fun isTruncatedPrefixOf(shortText: String, fullText: String): Boolean {
        val stripped = shortText.trim()
            .removeSuffix("...")
            .removeSuffix("…")
            .trim()
        if (stripped.isEmpty()) return true
        return fullText.contains(stripped, ignoreCase = true)
    }

    @Suppress("DEPRECATION")
    private fun safeString(extras: Bundle, key: String): String? = runCatching {
        if (!extras.containsKey(key)) return@runCatching null
        when (val raw = extras.get(key)) {
            null -> null
            is CharSequence -> raw.toString().trim().takeIf { it.isNotEmpty() }
            is Number -> raw.toString()
            else -> null
        }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun safeTextLines(extras: Bundle, key: String): List<String> = runCatching {
        if (!extras.containsKey(key)) return@runCatching emptyList()
        when (val raw = extras.get(key)) {
            is Array<*> -> raw.mapNotNull { item ->
                (item as? CharSequence)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            }
            is List<*> -> raw.mapNotNull { item ->
                (item as? CharSequence)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
}
