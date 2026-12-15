package com.soundbox.india.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    @Test
    fun `version code is read from tag suffix`() {
        assertEquals(2, UpdateLogic.parseVersionCode("v1.0-2", null))
        assertEquals(7, UpdateLogic.parseVersionCode("v1.0+7", null))
        assertEquals(11, UpdateLogic.parseVersionCode("v2.5_11", null))
    }

    @Test
    fun `version code falls back to release body`() {
        assertEquals(12, UpdateLogic.parseVersionCode("v1.0", "Notes\nversionCode: 12\nmore"))
        assertEquals(13, UpdateLogic.parseVersionCode(null, "versionCode=13"))
    }

    @Test
    fun `missing or zero version code is rejected`() {
        assertNull(UpdateLogic.parseVersionCode("v1.0", "no code here"))
        assertNull(UpdateLogic.parseVersionCode("v1.0-0", null))
        assertNull(UpdateLogic.parseVersionCode(null, null))
    }

    @Test
    fun `only https on allow listed hosts is accepted`() {
        assertTrue(
            UpdateLogic.isAllowedHttpsUrl(
                "https://api.github.com/repos/owner/repo/releases/latest"
            )
        )
        assertTrue(
            UpdateLogic.isAllowedHttpsUrl(
                "https://objects.githubusercontent.com/asset.apk"
            )
        )
        assertTrue(
            UpdateLogic.isAllowedHttpsUrl(
                ApkInstaller.OFFICIAL_RELEASES_URL
            )
        )
        assertFalse(UpdateLogic.isAllowedHttpsUrl("http://api.github.com/x"))
        assertFalse(UpdateLogic.isAllowedHttpsUrl("https://evil.example.com/x.apk"))
        assertFalse(UpdateLogic.isAllowedHttpsUrl("https://github.com.evil.example/x"))
        assertFalse(UpdateLogic.isAllowedHttpsUrl("https://user:pass@github.com/x"))
        assertFalse(UpdateLogic.isAllowedHttpsUrl("https://github.com:8443/x"))
        assertFalse(UpdateLogic.isAllowedHttpsUrl(null))
    }

    @Test
    fun `sha256 accepts common formats`() {
        val hex = "a".repeat(64)
        assertEquals(hex, UpdateLogic.normalizeSha256(hex))
        assertEquals(hex, UpdateLogic.normalizeSha256("sha256:${hex.uppercase()}"))
        assertEquals(hex, UpdateLogic.normalizeSha256("$hex  SOUND_BOX_INDIA.apk"))
        assertNull(UpdateLogic.normalizeSha256("abc"))
        assertNull(UpdateLogic.normalizeSha256("sha256:not-hex"))
        assertNull(UpdateLogic.normalizeSha256(null))
    }

    @Test
    fun `sha256 is found inside release notes`() {
        val hex = "b".repeat(64)
        assertEquals(hex, UpdateLogic.findSha256InText("Checksum: SHA-256 = $hex"))
        assertNull(UpdateLogic.findSha256InText("no checksum"))
    }

    @Test
    fun `release notes are sanitized and capped`() {
        val notes = UpdateLogic.sanitizeReleaseNotes("Hello\u0000 World\r\nLine", maxChars = 100)
        assertEquals("Hello World\nLine", notes)
        assertEquals(11, UpdateLogic.sanitizeReleaseNotes("abcdefghijk", maxChars = 10).length)
    }

    @Test
    fun `version comparison`() {
        assertTrue(UpdateLogic.isNewer(3, 2))
        assertFalse(UpdateLogic.isNewer(2, 2))
        assertFalse(UpdateLogic.isNewer(1, 2))
    }

    @Test
    fun `release version name prefers the tag`() {
        assertEquals("1.0", UpdateLogic.releaseVersionName("v1.0-2", "Release", "fallback"))
        assertEquals("1.0.1", UpdateLogic.releaseVersionName("v1.0.1", "Sound Box India v1.0.1", "1.0.0"))
        assertEquals("Release", UpdateLogic.releaseVersionName("v", "Release", "fallback"))
        assertEquals("fallback", UpdateLogic.releaseVersionName(null, null, "fallback"))
    }

    @Test
    fun `v1_0_1 release tag and versionCode 4 align for upgrades and up-to-date checks`() {
        val body = """
            ### Sound Box India v1.0.1
            versionCode: 4

            - Clean Settings screen and Play Protect-safe signing
        """.trimIndent()

        val parsedCode = UpdateLogic.parseVersionCode("v1.0.1", body)
        val parsedName = UpdateLogic.releaseVersionName("v1.0.1", "Sound Box India v1.0.1", "1.0.0")
        assertEquals(4, parsedCode)
        assertEquals("1.0.1", parsedName)

        // Installed 1.0.0 (versionCode 3) -> update available
        assertTrue(UpdateLogic.isNewer(parsedCode!!, 3))
        assertTrue(UpdateLogic.isSemverNewer(parsedName, "1.0.0"))

        // Installed 1.0.1 (versionCode 4) -> already up to date
        assertFalse(UpdateLogic.isNewer(parsedCode, 4))
        assertFalse(UpdateLogic.isSemverNewer(parsedName, "1.0.1"))

        // Technical versionCode line is stripped from user-visible release notes
        val sanitized = UpdateLogic.sanitizeReleaseNotes(body)
        assertFalse(sanitized.contains("versionCode"))
        assertTrue(sanitized.contains("Clean Settings screen"))
    }

    @Test
    fun `versionCode is authoritative when present and semver is fallback only`() {
        // Higher versionCode is newer even with same versionName
        assertTrue(UpdateLogic.isReleaseNewer(6, "1.0.0", 5, "1.0.0"))
        // Lower versionCode must NOT be treated as newer even if tag semver looks higher
        assertFalse(UpdateLogic.isReleaseNewer(4, "1.0.1", 5, "1.0.0"))
        // Equal versionCode is up to date
        assertFalse(UpdateLogic.isReleaseNewer(5, "1.0.0", 5, "1.0.0"))
        // Missing versionCode (0) falls back to semver comparison
        assertTrue(UpdateLogic.isReleaseNewer(0, "1.0.1", 5, "1.0.0"))
        assertFalse(UpdateLogic.isReleaseNewer(0, "1.0.0", 5, "1.0.0"))
    }

    @Test
    fun `install update resolves direct github apk download url before release page fallback`() {
        val directApk = "https://github.com/shiv-dev786/sound-box-india/releases/download/v1.0.0/SoundBoxIndia-v1.0.0.apk"
        val releasePage = "https://github.com/shiv-dev786/sound-box-india/releases/tag/v1.0.0"

        assertEquals(
            directApk,
            UpdateLogic.resolveApkDownloadUrl(directApk, releasePage)
        )
        assertEquals(
            releasePage,
            UpdateLogic.resolveApkDownloadUrl(null, releasePage)
        )
        assertEquals(
            releasePage,
            UpdateLogic.resolveApkDownloadUrl("https://evil.example.com/fake.apk", releasePage)
        )
        assertEquals(
            ApkInstaller.OFFICIAL_RELEASES_URL,
            UpdateLogic.resolveApkDownloadUrl("http://github.com/insecure.apk", "http://insecure.example.com")
        )
    }

    @Test
    fun `byte formatting`() {
        assertEquals("0 B", UpdateLogic.formatBytes(0))
        assertEquals("512 B", UpdateLogic.formatBytes(512))
        assertEquals("1.0 KB", UpdateLogic.formatBytes(1024))
        assertEquals("1.5 MB", UpdateLogic.formatBytes(1024L * 1024 + 512 * 1024))
    }
}
