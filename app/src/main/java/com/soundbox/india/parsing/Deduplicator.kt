package com.soundbox.india.parsing

class Deduplicator(private val windowMs: Long = 120_000L) {

    private val seen = LinkedHashMap<String, Long>()

    @Synchronized
    fun accept(key: String, now: Long): Boolean {
        prune(now)
        val last = seen[key]
        if (last != null && now - last < windowMs) return false
        seen.remove(key)
        seen[key] = now
        return true
    }

    @Synchronized
    fun reset() {
        seen.clear()
    }

    private fun prune(now: Long) {
        val iterator = seen.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value > windowMs) iterator.remove() else break
        }
    }
}
