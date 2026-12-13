package dev.soundbox.local.parsing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeduplicatorTest {

    @Test
    fun firstKeyIsAccepted() {
        assertTrue(Deduplicator().accept("k", 1_000L))
    }

    @Test
    fun sameKeyInsideWindowIsRejected() {
        val deduplicator = Deduplicator(windowMs = 120_000L)
        assertTrue(deduplicator.accept("k", 1_000L))
        assertFalse(deduplicator.accept("k", 60_000L))
        assertFalse(deduplicator.accept("k", 120_999L))
    }

    @Test
    fun sameKeyAfterWindowIsAccepted() {
        val deduplicator = Deduplicator(windowMs = 120_000L)
        assertTrue(deduplicator.accept("k", 1_000L))
        assertTrue(deduplicator.accept("k", 121_001L))
    }

    @Test
    fun differentKeysAreIndependent() {
        val deduplicator = Deduplicator()
        assertTrue(deduplicator.accept("a", 1_000L))
        assertTrue(deduplicator.accept("b", 1_000L))
        assertFalse(deduplicator.accept("a", 2_000L))
        assertFalse(deduplicator.accept("b", 2_000L))
    }

    @Test
    fun resetAllowsPreviouslySeenKey() {
        val deduplicator = Deduplicator()
        assertTrue(deduplicator.accept("k", 1_000L))
        assertFalse(deduplicator.accept("k", 2_000L))
        deduplicator.reset()
        assertTrue(deduplicator.accept("k", 3_000L))
    }
}
