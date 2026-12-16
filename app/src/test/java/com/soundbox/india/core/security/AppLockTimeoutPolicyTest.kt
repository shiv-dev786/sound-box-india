package com.soundbox.india.core.security

import com.soundbox.india.core.model.AppLockTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTimeoutPolicyTest {

    @Test
    fun immediateAlwaysRelocksWhenBackgrounded() {
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.IMMEDIATE, 1_000L, 1_000L))
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.IMMEDIATE, 1_000L, 5_000L))
        assertFalse(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.IMMEDIATE, 0L, 5_000L))
    }

    @Test
    fun thirtySecondTimeoutRespectsThreshold() {
        assertFalse(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.THIRTY_SECONDS, 10_000L, 39_999L))
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.THIRTY_SECONDS, 10_000L, 40_000L))
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.THIRTY_SECONDS, 10_000L, 55_000L))
    }

    @Test
    fun oneMinuteAndFiveMinuteTimeoutsRespectThreshold() {
        assertFalse(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.ONE_MINUTE, 1_000L, 60_999L))
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.ONE_MINUTE, 1_000L, 61_000L))

        assertFalse(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.FIVE_MINUTES, 1_000L, 300_999L))
        assertTrue(AppLockTimeoutPolicy.shouldRelock(AppLockTimeout.FIVE_MINUTES, 1_000L, 301_000L))
    }
}
