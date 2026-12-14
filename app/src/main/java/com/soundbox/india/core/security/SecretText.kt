package com.soundbox.india.core.security

/**
 * Marks a persisted string as sensitive. Room stores it through [SecretTextConverter], which
 * encrypts with the Android Keystore-backed [SecretBox] on write and decrypts on read.
 *
 * A regular wrapper (not an inline value class) is used on purpose: Room must see a distinct
 * field type so the encrypting type converter is always applied instead of storing raw strings.
 */
data class SecretText(val value: String)
