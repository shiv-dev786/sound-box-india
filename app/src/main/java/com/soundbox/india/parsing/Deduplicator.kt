package com.soundbox.india.parsing

import com.soundbox.india.core.model.TransactionSource

class Deduplicator(
    private val windowMs: Long = 120_000L,
    private val crossSourceWindowMs: Long = 90_000L,
    private val referenceWindowMs: Long = 300_000L,
    private val echoWindowMs: Long = 15_000L
) {

    private val seen = LinkedHashMap<String, Long>()
    private val seenReferences = LinkedHashMap<String, Long>()
    private val seenBySourceAmount = LinkedHashMap<String, Long>()
    private val seenNotificationEchoes = LinkedHashMap<String, Long>()

    @Synchronized
    fun accept(key: String, now: Long): Boolean {
        prune(seen, now, windowMs)
        val last = seen[key]
        if (last != null && now - last < windowMs) return false
        seen.remove(key)
        seen[key] = now
        return true
    }

    /**
     * Suppresses immediate OS re-post echoes of the exact same notification text within [echoWindowMs]
     * without blocking two genuinely distinct customers who happen to pay the exact same amount.
     */
    @Synchronized
    fun acceptNotificationEcho(echoKey: String, now: Long): Boolean {
        prune(seenNotificationEchoes, now, echoWindowMs)
        val last = seenNotificationEchoes[echoKey]
        if (last != null && now - last < echoWindowMs) return false
        seenNotificationEchoes.remove(echoKey)
        seenNotificationEchoes[echoKey] = now
        return true
    }

    /**
     * Prevents duplicate announcements when the same payment triggers both a UPI app notification
     * ([TransactionSource.NOTIFICATION]) and a Bank SMS ([TransactionSource.SMS]).
     *
     * - Matching UPI Ref / UTR ID suppresses duplicates across any channel within [referenceWindowMs].
     * - Matching exact amount from the *opposite* channel suppresses duplicates within [crossSourceWindowMs],
     *   without blocking two distinct customers paying the same amount via notifications.
     */
    @Synchronized
    fun acceptCrossChannel(
        source: TransactionSource,
        amountNormalized: String,
        referenceId: String?,
        now: Long
    ): Boolean {
        prune(seenReferences, now, referenceWindowMs)
        prune(seenBySourceAmount, now, crossSourceWindowMs)

        val cleanRef = referenceId?.trim()?.lowercase()?.takeIf { it.length >= 8 }
        if (cleanRef != null) {
            val prevRef = seenReferences[cleanRef]
            if (prevRef != null && now - prevRef < referenceWindowMs) {
                return false
            }
        }

        val oppositeSource = if (source == TransactionSource.SMS) {
            TransactionSource.NOTIFICATION
        } else {
            TransactionSource.SMS
        }
        val oppositeKey = "${oppositeSource.name}|$amountNormalized"
        val oppositeLast = seenBySourceAmount[oppositeKey]
        if (oppositeLast != null && now - oppositeLast < crossSourceWindowMs) {
            return false
        }

        if (cleanRef != null) {
            seenReferences.remove(cleanRef)
            seenReferences[cleanRef] = now
        }
        val ownKey = "${source.name}|$amountNormalized"
        seenBySourceAmount.remove(ownKey)
        seenBySourceAmount[ownKey] = now
        return true
    }

    @Synchronized
    fun reset() {
        seen.clear()
        seenReferences.clear()
        seenBySourceAmount.clear()
        seenNotificationEchoes.clear()
    }

    private fun prune(map: LinkedHashMap<String, Long>, now: Long, maxAgeMs: Long) {
        val iterator = map.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value > maxAgeMs) iterator.remove() else break
        }
    }
}
