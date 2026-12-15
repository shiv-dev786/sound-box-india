package com.soundbox.india.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LocalStorageSecurityTest {

    @Test
    fun sanitizeFileNameStripsPathTraversalAndControlChars() {
        assertEquals("report.pdf.enc", LocalStorageManager.sanitizeFileName("../../report.pdf.enc"))
        assertEquals("backup.enc", LocalStorageManager.sanitizeFileName("..\\..\\backup.enc"))
        assertEquals("clean_name.csv.enc", LocalStorageManager.sanitizeFileName("clean\u0000_name.csv.enc"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun sanitizeFileNameRejectsBlankName() {
        LocalStorageManager.sanitizeFileName("   ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun sanitizeFileNameRejectsDotName() {
        LocalStorageManager.sanitizeFileName(".")
    }

    @Test
    fun resolveConfinedFileKeepsResolvedPathInsideBaseDirectory() {
        val baseDir = Files.createTempDirectory("soundbox_storage_test").toFile()
        try {
            val resolved = LocalStorageManager.resolveConfinedFile(baseDir, "../../evil.csv.enc")
            assertEquals(baseDir.canonicalFile, resolved.parentFile)
            assertEquals("evil.csv.enc", resolved.name)
            assertTrue(resolved.canonicalPath.startsWith(baseDir.canonicalPath + File.separator))
        } finally {
            baseDir.deleteRecursively()
        }
    }

    @Test
    fun isEncryptedExportRecognizesEncryptedPdfAndCsvOnly() {
        assertTrue(LocalStorageManager.isEncryptedExport("daily_report_2026-12-14.pdf.enc"))
        assertTrue(LocalStorageManager.isEncryptedExport("transactions_2026-12-14.csv.enc"))
        assertFalse(LocalStorageManager.isEncryptedExport("transactions_backup.enc"))
        assertFalse(LocalStorageManager.isEncryptedExport("SoundBox_Shop_QR.png"))
    }

    @Test
    fun readBoundedBytesAcceptsWithinLimit() {
        val data = ByteArray(1024) { 0x5A }
        val result = LocalStorageManager.readBoundedBytes(data.inputStream(), maxBytes = 2048)
        assertEquals(1024, result.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun readBoundedBytesRejectsOversizedSharedStorageFile() {
        val oversized = ByteArray(4096) { 0x41 }
        LocalStorageManager.readBoundedBytes(oversized.inputStream(), maxBytes = 1024)
    }

    @Test
    fun isPathWithinFolderBlocksPrefixCollidingSiblingFolders() {
        val base = "Documents/SoundBoxIndia"
        assertTrue(LocalStorageManager.isPathWithinFolder("Documents/SoundBoxIndia/", base))
        assertTrue(LocalStorageManager.isPathWithinFolder("Documents/SoundBoxIndia", base))
        assertTrue(LocalStorageManager.isPathWithinFolder("Documents/SoundBoxIndia/archive/", base))
        assertFalse(LocalStorageManager.isPathWithinFolder("Documents/SoundBoxIndiaBackup/", base))
        assertFalse(LocalStorageManager.isPathWithinFolder("Documents/SoundBoxIndia2/", base))
        assertFalse(LocalStorageManager.isPathWithinFolder("Documents/Other/", base))
        assertFalse(LocalStorageManager.isPathWithinFolder(null, base))
    }
}
