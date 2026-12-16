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
 * All sensitive payment backups and exports (`.enc`, `.csv.enc`, `.pdf.enc`) stored in
 * `Documents/SoundBoxIndia/` are end-to-end encrypted with Android Keystore AES-256-GCM
 * (`AES/GCM/NoPadding` with a fresh random 96-bit IV per file) so zero unencrypted sensitive
 * payment or merchant payloads are persisted to shared disk.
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
    private const val TRANSIENT_SHARE_DIR = "reports"
    internal const val MAX_ENCRYPTED_FILE_BYTES = 25 * 1024 * 1024L

    private val relativePath: String
        get() = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME"

    private val picturesRelativePath: String
        get() = "${Environment.DIRECTORY_PICTURES}/$FOLDER_NAME"

    /**
     * Strips path separators, traversal segments, and control characters from any file name before
     * resolving it inside app storage or MediaStore.
     */
    internal fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .filter { !it.isISOControl() }
            .replace("..", "_")
            .trim()
        require(base.isNotEmpty() && base != "." && base != "..") {
            "Invalid file name"
        }
        return base.take(120)
    }

    /**
     * Resolves [rawName] strictly inside [baseDir] and enforces a canonical path boundary check
     * so path traversal can never escape the intended directory.
     */
    internal fun resolveConfinedFile(baseDir: File, rawName: String): File {
        val safeName = sanitizeFileName(rawName)
        val canonicalBase = baseDir.canonicalFile
        val candidate = File(canonicalBase, safeName).canonicalFile
        val requiredPrefix = canonicalBase.path + File.separator
        require(candidate.path.startsWith(requiredPrefix)) {
            "Resolved file path escapes target directory"
        }
        return candidate
    }

    /**
     * Reads at most [maxBytes] from [input] so oversized or crafted files placed in shared
     * `Documents/SoundBoxIndia/` storage cannot exhaust app memory.
     */
    internal fun readBoundedBytes(
        input: java.io.InputStream,
        maxBytes: Long = MAX_ENCRYPTED_FILE_BYTES
    ): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) {
                "File exceeds maximum supported size of ${maxBytes / (1024 * 1024)} MB"
            }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    /**
     * Returns true only when a MediaStore `RELATIVE_PATH` belongs strictly to [folderRelativePath]
     * (either exact match or a child subdirectory), never a prefix-colliding sibling folder.
     */
    internal fun isPathWithinFolder(candidateRelativePath: String?, folderRelativePath: String): Boolean {
        val cleanCandidate = candidateRelativePath?.trim()?.trimEnd('/') ?: return false
        val cleanFolder = folderRelativePath.trim().trimEnd('/')
        return cleanCandidate == cleanFolder || cleanCandidate.startsWith("$cleanFolder/")
    }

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
                        if (!tx.referenceId.isNullOrBlank()) put("referenceId", tx.referenceId)
                        put("paymentType", tx.paymentType.name)
                        put("validationStatus", tx.validationStatus.name)
                        put("announcementStatus", tx.announcementStatus.name)
                    }
                )
            }
            put("transactions", array)
        }
        val plainBytes = root.toString().toByteArray(StandardCharsets.UTF_8)
        val encryptedBytes = try {
            SecretBox.encryptBytes(plainBytes)
        } finally {
            plainBytes.fill(0)
        }
        saveBytes(context, BACKUP_FILE_NAME, MIME_ENCRYPTED, encryptedBytes).getOrThrow()
    }

    /** Decrypts and verifies an `.enc` backup bundle in memory using the device's Android Keystore key. */
    fun verifyEncryptedBackup(
        context: Context,
        file: SavedLocalFile
    ): Result<EncryptedBackupSummary> =
        readEncryptedBackupTransactions(context, file).map { (summary, _) -> summary }

    /**
     * Decrypts an `.enc` backup bundle and parses validated [Transaction] rows for safe local
     * restore into Room (duplicate rows are safely ignored by `transactionId`).
     */
    fun readEncryptedBackupTransactions(
        context: Context,
        file: SavedLocalFile
    ): Result<Pair<EncryptedBackupSummary, List<Transaction>>> = runCatching {
        val sealed = context.contentResolver.openInputStream(file.uri)?.use { readBoundedBytes(it) }
            ?: error("Unable to open encrypted backup")
        val plainBytes = SecretBox.decryptBytes(sealed)
        try {
            val json = JSONObject(String(plainBytes, StandardCharsets.UTF_8))
            val count = json.optInt("count", 0)
            val totalRaw = json.optString("totalAmount", "0").ifBlank { "0" }
            val totalFormatted = runCatching {
                Formatters.money(java.math.BigDecimal(totalRaw))
            }.getOrDefault("₹$totalRaw")

            val parsedTransactions = buildList {
                val arr = json.optJSONArray("transactions") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val txId = obj.optString("transactionId", "").trim()
                    val amt = obj.optString("amount", "").toBigDecimalOrNull() ?: continue
                    if (txId.isBlank() || amt <= java.math.BigDecimal.ZERO) continue
                    val ts = obj.optLong("timestamp", 0L).takeIf { it > 0L } ?: continue
                    add(
                        Transaction(
                            id = 0L,
                            transactionId = txId,
                            amount = amt,
                            payerName = obj.optString("payerName", "Customer"),
                            upiApp = obj.optString("upiApp", "UPI"),
                            timestamp = ts,
                            source = runCatching {
                                com.soundbox.india.core.model.TransactionSource.valueOf(obj.optString("source"))
                            }.getOrDefault(com.soundbox.india.core.model.TransactionSource.NOTIFICATION),
                            referenceId = obj.optString("referenceId", "").ifBlank { null },
                            paymentType = runCatching {
                                com.soundbox.india.core.model.PaymentType.valueOf(obj.optString("paymentType"))
                            }.getOrDefault(com.soundbox.india.core.model.PaymentType.RECEIVED),
                            validationStatus = runCatching {
                                com.soundbox.india.core.model.ValidationStatus.valueOf(obj.optString("validationStatus"))
                            }.getOrDefault(com.soundbox.india.core.model.ValidationStatus.PARSED),
                            announcementStatus = runCatching {
                                com.soundbox.india.core.model.AnnouncementStatus.valueOf(obj.optString("announcementStatus"))
                            }.getOrDefault(com.soundbox.india.core.model.AnnouncementStatus.SPOKEN)
                        )
                    )
                }
            }

            val summary = EncryptedBackupSummary(
                fileName = file.name,
                exportedAtReadable = json.optString("exportedAtReadable", Formatters.dateTime(file.modifiedMs)),
                shopName = json.optString("shopName", ""),
                transactionCount = if (parsedTransactions.isNotEmpty()) parsedTransactions.size else count,
                totalAmountText = totalFormatted
            )
            summary to parsedTransactions
        } finally {
            plainBytes.fill(0)
        }
    }

    /**
     * Encrypts a CSV transaction report with Android Keystore AES-256-GCM and stores it as a
     * `.csv.enc` file inside `Documents/SoundBoxIndia/` so zero raw payment CSV rests on disk.
     */
    fun saveCsvReport(
        context: Context,
        csvContent: String,
        fileName: String = "transactions_${Formatters.dayKey(System.currentTimeMillis())}.csv.enc"
    ): Result<Uri> = runCatching {
        val encryptedName = if (fileName.endsWith(".enc", ignoreCase = true)) fileName else "$fileName.enc"
        val plainBytes = csvContent.toByteArray(StandardCharsets.UTF_8)
        val encryptedBytes = try {
            SecretBox.encryptBytes(plainBytes)
        } finally {
            plainBytes.fill(0)
        }
        saveBytes(
            context = context,
            fileName = encryptedName,
            mimeType = MIME_ENCRYPTED,
            bytes = encryptedBytes
        ).getOrThrow()
    }

    /**
     * Encrypts a PDF collection report with Android Keystore AES-256-GCM and stores it as a
     * `.pdf.enc` file inside `Documents/SoundBoxIndia/` so zero raw payment PDF rests on disk.
     */
    fun savePdfBytes(
        context: Context,
        pdfBytes: ByteArray,
        fileName: String = "daily_report_${Formatters.dayKey(System.currentTimeMillis())}.pdf.enc"
    ): Result<Uri> = runCatching {
        val encryptedName = if (fileName.endsWith(".enc", ignoreCase = true)) fileName else "$fileName.enc"
        val encryptedBytes = SecretBox.encryptBytes(pdfBytes)
        saveBytes(
            context = context,
            fileName = encryptedName,
            mimeType = MIME_ENCRYPTED,
            bytes = encryptedBytes
        ).getOrThrow()
    }

    /**
     * Prepares a temporary, app-private `FileProvider` URI inside `cacheDir/reports/` strictly
     * for user-initiated sharing or viewing, never persisted in shared `Documents/SoundBoxIndia/`.
     */
    fun prepareTransientShareUri(
        context: Context,
        fileName: String,
        bytes: ByteArray
    ): Result<Uri> = runCatching {
        val shareDir = File(context.cacheDir, TRANSIENT_SHARE_DIR).apply { mkdirs() }
        val outFile = resolveConfinedFile(shareDir, fileName)
        FileOutputStream(outFile).use { stream ->
            stream.write(bytes)
            stream.flush()
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    /**
     * Decrypts an encrypted `.pdf.enc` or `.csv.enc` export on demand when the user taps Open/Share,
     * returning a transient app-private `FileProvider` URI and inferred target MIME type.
     */
    fun decryptExportToShareUri(
        context: Context,
        file: SavedLocalFile
    ): Result<Pair<Uri, String>> = runCatching {
        val sealed = context.contentResolver.openInputStream(file.uri)?.use { readBoundedBytes(it) }
            ?: error("Unable to open encrypted export")
        val plainBytes = SecretBox.decryptBytes(sealed)
        try {
            val baseName = file.name.removeSuffix(".enc").removeSuffix(".ENC")
            val mime = inferMimeType(baseName)
            val uri = prepareTransientShareUri(context, baseName, plainBytes).getOrThrow()
            uri to mime
        } finally {
            plainBytes.fill(0)
        }
    }

    /** Deletes any transient decrypted share files from app-private cache. */
    fun purgeTransientExports(context: Context) {
        runCatching {
            val shareDir = File(context.cacheDir, TRANSIENT_SHARE_DIR)
            if (shareDir.exists()) {
                shareDir.listFiles()?.forEach { child -> runCatching { child.deleteRecursively() } }
            }
        }
    }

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
        val safeName = sanitizeFileName(fileName)
        runCatching { saveBytes(context, safeName, MIME_PNG, pngBytes) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveImageToPicturesMediaStore(context, safeName, pngBytes)
        } else {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val dir = File(base, FOLDER_NAME).apply { mkdirs() }
            val outFile = resolveConfinedFile(dir, safeName)
            FileOutputStream(outFile).use { stream ->
                stream.write(pngBytes)
                stream.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }.onFailure { error ->
        AppLog.warn("storage", "Failed to save QR PNG", error)
    }

    fun saveBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<Uri> = runCatching {
        val safeName = sanitizeFileName(fileName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStore(context, safeName, mimeType, bytes)
        } else {
            saveWithLegacyAppDocs(context, safeName, bytes)
        }
    }.onFailure { error ->
        AppLog.warn("storage", "Failed to save file to $DISPLAY_PATH", error)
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
            val target = resolveConfinedFile(dir, file.name)
            if (target.exists() && target.isFile) target.delete() else false
        }
    }.getOrDefault(false)

    fun buildOpenFileIntent(file: SavedLocalFile): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.uri, file.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    fun isEncryptedExport(fileName: String): Boolean =
        fileName.endsWith(".pdf.enc", ignoreCase = true) ||
            fileName.endsWith(".csv.enc", ignoreCase = true)

    fun isRestoreBackupFile(fileName: String): Boolean =
        fileName.endsWith(".enc", ignoreCase = true) && !isEncryptedExport(fileName)

    fun isQrStandeeFileName(fileName: String): Boolean {
        val clean = fileName.trim()
        if (!clean.endsWith(".png", ignoreCase = true)) return false
        return clean.startsWith("QR_", ignoreCase = true) ||
            clean.startsWith("SoundBox_Shop_QR", ignoreCase = true) ||
            clean.startsWith("SoundBox_UPI_QR", ignoreCase = true) ||
            clean.startsWith("shop_upi_qr_", ignoreCase = true)
    }

    /**
     * Deletes locally exported QR standee PNG files across `Documents/SoundBoxIndia/`,
     * `Pictures/SoundBoxIndia/`, and transient share cache without touching payment backups,
     * PDF/CSV reports, Room transactions, or unrelated merchant details.
     */
    fun deleteLocalQrFiles(context: Context): Int {
        var deletedCount = 0

        // 1. Documents/SoundBoxIndia/
        val docQrFiles = listSavedFiles(context).filter { isQrStandeeFileName(it.name) }
        docQrFiles.forEach { file ->
            if (deleteFile(context, file)) deletedCount++
        }

        // 2. Pictures/SoundBoxIndia/
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            deletedCount += deletePicturesQrMediaStore(context)
        } else {
            val base = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val dir = File(base, FOLDER_NAME)
            if (dir.exists()) {
                dir.listFiles()?.filter { it.isFile && isQrStandeeFileName(it.name) }?.forEach { file ->
                    if (runCatching { file.delete() }.getOrDefault(false)) deletedCount++
                }
            }
        }

        // 3. Transient cache previews/share PNGs
        runCatching {
            val shareDir = File(context.cacheDir, TRANSIENT_SHARE_DIR)
            if (shareDir.exists()) {
                shareDir.listFiles()?.filter { it.isFile && isQrStandeeFileName(it.name) }?.forEach { file ->
                    if (runCatching { file.delete() }.getOrDefault(false)) deletedCount++
                }
            }
        }

        return deletedCount
    }

    private fun deletePicturesQrMediaStore(context: Context): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return 0
        var removed = 0
        runCatching {
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val selection =
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                    "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                    "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            val args = arrayOf(picturesRelativePath, "$picturesRelativePath/", "$picturesRelativePath/%")
            val toDelete = mutableListOf<Uri>()
            resolver.query(
                collection,
                arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.RELATIVE_PATH
                ),
                selection,
                args,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val pathIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                while (cursor.moveToNext()) {
                    if (!isPathWithinFolder(cursor.getString(pathIdx), picturesRelativePath)) continue
                    val name = cursor.getString(nameIdx).orEmpty()
                    if (!isQrStandeeFileName(name)) continue
                    toDelete += ContentUris.withAppendedId(collection, cursor.getLong(idIdx))
                }
            }
            toDelete.forEach { uri ->
                if (runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)) {
                    removed++
                }
            }
        }.onFailure { error ->
            AppLog.warn("storage", "Could not clean up QR images from Pictures", error)
        }
        return removed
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
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.RELATIVE_PATH)
        val selection =
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND (" +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?)"
        val args = arrayOf(fileName, relativePath, "$relativePath/", "$relativePath/%")
        context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val pathIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                if (!isPathWithinFolder(cursor.getString(pathIdx), relativePath)) continue
                val id = cursor.getLong(idIdx)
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
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val selection =
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val args = arrayOf(relativePath, "$relativePath/", "$relativePath/%")
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        val results = mutableListOf<SavedLocalFile>()
        context.contentResolver.query(collection, projection, selection, args, sortOrder)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val modIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val pathIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                if (!isPathWithinFolder(cursor.getString(pathIdx), relativePath)) continue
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
        val outFile = resolveConfinedFile(legacyDocsDir(context), fileName)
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
        val selection =
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND (" +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?)"
        val args = arrayOf(fileName, picturesRelativePath, "$picturesRelativePath/", "$picturesRelativePath/%")
        val existing = resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.RELATIVE_PATH),
            selection,
            args,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val pathIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
            var matched: Uri? = null
            while (cursor.moveToNext()) {
                if (isPathWithinFolder(cursor.getString(pathIdx), picturesRelativePath)) {
                    matched = ContentUris.withAppendedId(collection, cursor.getLong(idIdx))
                    break
                }
            }
            matched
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
