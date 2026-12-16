package com.soundbox.india.core.security

import com.soundbox.india.core.model.AppLockTimeout

/**
 * Pure timeout policy for optional App Lock re-authentication when Sound Box India returns
 * from background. Kept side-effect free for deterministic unit testing.
 */
object AppLockTimeoutPolicy {

    fun shouldRelock(
        timeout: AppLockTimeout,
        backgroundedAtElapsedMs: Long,
        resumedAtElapsedMs: Long
    ): Boolean {
        if (backgroundedAtElapsedMs <= 0L) return false
        if (timeout.durationMs <= 0L) return true
        val elapsed = (resumedAtElapsedMs - backgroundedAtElapsedMs).coerceAtLeast(0L)
        return elapsed >= timeout.durationMs
    }
}
