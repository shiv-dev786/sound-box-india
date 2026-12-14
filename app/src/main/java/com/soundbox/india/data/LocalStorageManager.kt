package com.soundbox.india.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.domain.Analytics
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

data class SavedLocalFile(
    val id: String,
    val name: String,
    val uri: Uri,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val mimeType: String
)

data class EncryptedBackupSummary(
    val fileName: String,
    val exportedAtReadable: String,
    val shopName: String,
    val transactionCount: Int,
    val totalAmountText: String
)

/**
 * Manages 100% offline, user-visible local storage in `Documents/SoundBoxIndia/` using Android
 * Scoped Storage (`MediaStore.Files` on Android 10+ and app-scoped external Documents on API 26-28).
 *
 * Sensitive backup bundles (`.enc`) are end-to-end encrypted with Android Keystore AES-256-GCM
 * (`AES/GCM/NoPadding` with a fresh random IV per export) so external apps or file browsers cannot
 * read raw shop or payment data.
 *
 * Zero cloud services and zero restricted `MANAGE_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE`
 * permissions are required, keeping Google Play Protect completely clean.
 */
object LocalStorageManager {

    const val FOLDER_NAME = "SoundBoxIndia"
    const val DISPLAY_PATH = "Internal Storage > Documents > SoundBoxIndia"
    const val BACKUP_FILE_NAME = "transactions_backup.enc"

    private const val MIME_ENCRYPTED = "application/octet-stream"
    private const val MIME_JSON = "application/json"
    private const val MIME_PDF = "application/pdf"
    private const val MIME_CSV = "text/csv"
    private const val MIME_PNG = "image/png"

    private val relativePath: String
        get() = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME"

    private val picturesRelativePath: String
        get() = "${Environment.DIRECTORY_PICTURES}/$FOLDER_NAME"

    /**
     * Builds an AES-256-GCM encrypted backup bundle (`.enc`) backed by Android Keystore and saves
     * it inside `Documents/SoundBoxIndia/`.
     */
    fun saveEncryptedBackup(
        context: Context,
        transactions: List<Transaction>,
        shopName: String = "",
        upiId: String = ""
    ): Result<Uri> = runCatching {
        val summary = Analytics.summary(transactions)
        val root = JSONObject().apply {
            put("app", "Sound Box India")
            put("storageMode", "100% Local Offline")
            put("encryption", "AES-256-GCM (Android Keystore)")
            put("exportedAt", System.currentTimeMillis())
            put("exportedAtReadable", Formatters.dateTime(System.currentTimeMillis()))
            put("shopName", shopName)
            put("upiId", upiId)
            put("count", summary.count)
            put("totalAmount", summary.total.stripTrailingZeros().toPlainString())
            val array = JSONArray()
            transactions.forEach { tx ->
                array.put(
                    JSONObject().apply {
                        put("id", tx.id)
                        put("transactionId", tx.transactionId)
                        put("amount", tx.amount.stripTrailingZeros().toPlainString())
                        put("payerName", tx.payerName)
                        put("upiApp", tx.upiApp)
                        put("timestamp", tx.timestamp)
                        put("dateTime", Formatters.dateTime(tx.timestamp))
                        put("source", tx.source.name)
                    }
                )
            }
            put("transactions", array)
        }
        val plainBytes = root.toString().toByteArray(StandardCharsets.UTF_8)
        val encryptedBytes = SecretBox.encryptBytes(plainBytes)
        saveBytes(context, BACKUP_FILE_NAME, MIME_ENCRYPTED, encryptedBytes).getOrThrow()
    }

    /** Decrypts and verifies an `.enc` backup bundle in memory using the device's Android Keystore key. */
    fun verifyEncryptedBackup(
        context: Context,
        file: SavedLocalFile
    ): Result<EncryptedBackupSummary> = runCatching {
        val sealed = context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }
            ?: error("Unable to open encrypted backup")
        val plainBytes = SecretBox.decryptBytes(sealed)
        val json = JSONObject(String(plainBytes, StandardCharsets.UTF_8))
        val count = json.optInt("count", 0)
        val totalRaw = json.optString("totalAmount", "0").ifBlank { "0" }
        val totalFormatted = runCatching {
            Formatters.money(java.math.BigDecimal(totalRaw))
        }.getOrDefault("₹$totalRaw")
        EncryptedBackupSummary(
            fileName = file.name,
            exportedAtReadable = json.optString("exportedAtReadable", Formatters.dateTime(file.modifiedMs)),
            shopName = json.optString("shopName", ""),
            transactionCount = count,
            totalAmountText = totalFormatted
        )
    }

    fun saveCsvReport(
        context: Context,
        csvContent: String,
        fileName: String = "transactions_${Formatters.dayKey(System.currentTimeMillis())}.csv"
    ): Result<Uri> = saveBytes(
        context = context,
        fileName = fileName,
        mimeType = MIME_CSV,
        bytes = csvContent.toByteArray(StandardCharsets.UTF_8)
    )

    fun savePdfBytes(
        context: Context,
        pdfBytes: ByteArray,
        fileName: String = "daily_report_${Formatters.dayKey(System.currentTimeMillis())}.pdf"
    ): Result<Uri> = saveBytes(
        context = context,
        fileName = fileName,
        mimeType = MIME_PDF,
        bytes = pdfBytes
    )

    /**
     * Saves a high-resolution shop QR standee PNG into `Pictures/SoundBoxIndia/` (so it appears
     * directly in the user's Gallery for printing) and mirrors a copy into `Documents/SoundBoxIndia/`
     * so it is also manageable inside the app's Saved Files list.
     */
    fun saveQrStandeePng(
        context: Context,
        pngBytes: ByteArray,
        fileName: String = "shop_upi_qr_${Formatters.dayKey(System.currentTimeMillis())}.png"
    ): Result<Uri> = runCatching {
        runCatching { saveBytes(context, fileName, MIME_PNG, pngBytes) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveImageToPicturesMediaStore(context, fileName, pngBytes)
        } else {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val dir = File(base, FOLDER_NAME).apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { stream ->
                stream.write(pngBytes)
                stream.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }.onFailure { error ->
        AppLog.warn("storage", "Failed to save QR PNG $fileName", error)
    }

    fun saveBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(context, fileName, mimeType, bytes)
        } else {
            saveWithLegacyAppDocs(context, fileName, bytes)
        }
    }.onFailure { error ->
        AppLog.warn("storage", "Failed to save $fileName to $DISPLAY_PATH", error)
    }

    fun listSavedFiles(context: Context): List<SavedLocalFile> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            listWithMediaStore(context)
        } else {
            listWithLegacyAppDocs(context)
        }
    }.getOrDefault(emptyList())

    fun deleteFile(context: Context, file: SavedLocalFile): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.delete(file.uri, null, null) > 0
        } else {
            val dir = legacyDocsDir(context).canonicalFile
            val safeName = File(file.name).name
            if (safeName.isBlank()) return@runCatching false
            val target = File(dir, safeName).canonicalFile
            val prefix = dir.path + File.separator
            if (target.path.startsWith(prefix) && target.exists() && target.isFile) {
                target.delete()
            } else {
                false
            }
        }
    }.getOrDefault(false)

    fun buildOpenFileIntent(file: SavedLocalFile): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "${bytes.coerceAtLeast(0L)} B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }

    private fun saveWithMediaStore(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")

        val existingUri = findMediaStoreUri(context, fileName)
        if (existingUri != null) {
            val overwritten = runCatching {
                resolver.openOutputStream(existingUri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                true
            }.getOrDefault(false)
            if (overwritten) {
                runCatching {
                    val touch = ContentValues().apply {
                        put(MediaStore.MediaColumns.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                    }
                    resolver.update(existingUri, touch, null, null)
                }
                return existingUri
            }
            runCatching { resolver.delete(existingUri, null, null) }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val inserted = resolver.insert(collection, values)
            ?: error("Could not create MediaStore entry for $fileName")

        try {
            resolver.openOutputStream(inserted, "w")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error("Could not open output stream for $fileName")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publish = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(inserted, publish, null, null)
            }
            return inserted
        } catch (t: Throwable) {
            runCatching { resolver.delete(inserted, null, null) }
            throw t
        }
    }

    private fun findMediaStoreUri(context: Context, fileName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(fileName, "$relativePath%")
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                return ContentUris.withAppendedId(collection, id)
            }
        }
        return null
    }

    private fun listWithMediaStore(context: Context): List<SavedLocalFile> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$relativePath%")
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        val results = mutableListOf<SavedLocalFile>()
        context.contentResolver.query(collection, projection, selection, args, sortOrder)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val name = cursor.getString(nameIdx).orEmpty()
                if (name.isBlank()) continue
                val size = cursor.getLong(sizeIdx)
                val modSec = cursor.getLong(modIdx)
                val mime = cursor.getString(mimeIdx).orEmpty().ifBlank { inferMimeType(name) }
                val uri = ContentUris.withAppendedId(collection, id)
                results += SavedLocalFile(
                    id = "ms_$id",
                    name = name,
                    uri = uri,
                    sizeBytes = size,
                    modifiedMs = modSec * 1000L,
                    mimeType = mime
                )
            }
        }
        return results
    }

    private fun legacyDocsDir(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        return File(base, FOLDER_NAME).apply { mkdirs() }
    }

    private fun saveWithLegacyAppDocs(context: Context, fileName: String, bytes: ByteArray): Uri {
        val outFile = File(legacyDocsDir(context), fileName)
        FileOutputStream(outFile).use { stream ->
            stream.write(bytes)
            stream.flush()
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    private fun listWithLegacyAppDocs(context: Context): List<SavedLocalFile> {
        val dir = legacyDocsDir(context)
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                SavedLocalFile(
                    id = "file_${file.name}",
                    name = file.name,
                    uri = uri,
                    sizeBytes = file.length(),
                    modifiedMs = file.lastModified(),
                    mimeType = inferMimeType(file.name)
                )
            }.getOrNull()
        }
    }

    private fun saveImageToPicturesMediaStore(
        context: Context,
        fileName: String,
        pngBytes: ByteArray
    ): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(fileName, "$picturesRelativePath%")
        val existing = resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            selection,
            args,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                ContentUris.withAppendedId(collection, id)
            } else null
        }

        if (existing != null) {
            val overwritten = runCatching {
                resolver.openOutputStream(existing, "wt")?.use { out ->
                    out.write(pngBytes)
                    out.flush()
                }
                true
            }.getOrDefault(false)
            if (overwritten) return existing
            runCatching { resolver.delete(existing, null, null) }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_PNG)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, picturesRelativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val inserted = resolver.insert(collection, values)
            ?: error("Could not create MediaStore image entry for $fileName")
        try {
            resolver.openOutputStream(inserted, "w")?.use { out ->
                out.write(pngBytes)
                out.flush()
            } ?: error("Could not open image output stream for $fileName")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publish = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(inserted, publish, null, null)
            }
            return inserted
        } catch (t: Throwable) {
            runCatching { resolver.delete(inserted, null, null) }
            throw t
        }
    }

    private fun inferMimeType(fileName: String): String = when {
        fileName.endsWith(".enc", ignoreCase = true) -> MIME_ENCRYPTED
        fileName.endsWith(".pdf", ignoreCase = true) -> MIME_PDF
        fileName.endsWith(".csv", ignoreCase = true) -> MIME_CSV
        fileName.endsWith(".json", ignoreCase = true) -> MIME_JSON
        fileName.endsWith(".png", ignoreCase = true) -> MIME_PNG
        else -> "text/plain"
    }
}
