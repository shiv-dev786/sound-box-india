package com.soundbox.india.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.CustomUpiApp
import com.soundbox.india.core.model.StaffMember
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.data.db.SoundboxDatabase
import com.soundbox.india.domain.Analytics
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

class BackupPassphraseRequiredException(
    message: String = "Enter your backup passphrase to decrypt this portable backup"
) : IllegalStateException(message)

@Immutable
data class SavedLocalFile(
    val id: String,
    val name: String,
    val uri: Uri,
    val sizeBytes: Long,
    val modifiedMs: Long,
    val mimeType: String
)

@Immutable
data class EncryptedBackupSummary(
    val fileName: String,
    val exportedAtReadable: String,
    val shopName: String,
    val transactionCount: Int,
    val totalAmountText: String,
    val schemaVersion: Int = 1,
    val formatLabel: String = "Keystore AES-256-GCM",
    val staffCount: Int = 0,
    val customAppCount: Int = 0,
    val hasShopProfile: Boolean = false
)

data class BackupRestorePayload(
    val summary: EncryptedBackupSummary,
    val transactions: List<Transaction>,
    val staff: List<StaffMember> = emptyList(),
    val customApps: List<CustomUpiApp> = emptyList(),
    val shopName: String? = null,
    val shopLocation: String? = null,
    val upiId: String? = null
)

@Immutable
data class StorageBreakdown(
    val databaseBytes: Long = 0L,
    val settingsBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val updatesBytes: Long = 0L,
    val exportedDocsBytes: Long = 0L,
    val exportedFileCount: Int = 0,
    val availableDiskBytes: Long = 0L,
    val isLowStorage: Boolean = false
) {
    val appManagedTotalBytes: Long
        get() = databaseBytes + settingsBytes + cacheBytes + updatesBytes
}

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
    const val PORTABLE_BACKUP_FILE_NAME = "soundbox_portable_backup.sbx"
    const val LEGACY_UPDATES_DIR_NAME = "updates"
    const val CURRENT_BACKUP_SCHEMA = 2
    const val MIN_SUPPORTED_BACKUP_SCHEMA = 1
    const val LOW_STORAGE_THRESHOLD_BYTES = 50L * 1024L * 1024L

    private const val EXPECTED_APP_NAME = "Sound Box India"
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
     * Builds an AES-256-GCM encrypted backup bundle (`.enc`, schema v2) backed by Android Keystore
     * and saves it inside `Documents/SoundBoxIndia/`.
     */
    fun saveEncryptedBackup(
        context: Context,
        transactions: List<Transaction>,
        shopName: String = "",
        upiId: String = "",
        shopLocation: String = "",
        staff: List<StaffMember> = emptyList(),
        customApps: List<CustomUpiApp> = emptyList()
    ): Result<Uri> = runCatching {
        val plainBytes = buildBackupJsonBytes(
            transactions = transactions,
            shopName = shopName,
            shopLocation = shopLocation,
            upiId = upiId,
            staff = staff,
            customApps = customApps,
            encryptionLabel = "AES-256-GCM (Android Keystore)"
        )
        val encryptedBytes = try {
            SecretBox.encryptBytes(plainBytes)
        } finally {
            plainBytes.fill(0)
        }
        saveBytes(context, BACKUP_FILE_NAME, MIME_ENCRYPTED, encryptedBytes).getOrThrow()
    }

    /**
     * Creates a portable, cross-device passphrase-protected AES-256-GCM backup (`SBX2` via
     * PBKDF2WithHmacSHA256) and saves it to `Documents/SoundBoxIndia/soundbox_portable_backup.sbx`.
     */
    fun savePortableEncryptedBackup(
        context: Context,
        passphrase: CharArray,
        transactions: List<Transaction>,
        shopName: String = "",
        shopLocation: String = "",
        upiId: String = "",
        staff: List<StaffMember> = emptyList(),
        customApps: List<CustomUpiApp> = emptyList()
    ): Result<Uri> = runCatching {
        val plainBytes = buildBackupJsonBytes(
            transactions = transactions,
            shopName = shopName,
            shopLocation = shopLocation,
            upiId = upiId,
            staff = staff,
            customApps = customApps,
            encryptionLabel = "AES-256-GCM + PBKDF2-HMAC-SHA256"
        )
        val encryptedBytes = try {
            SecretBox.encryptBytesWithPassphrase(plainBytes, passphrase)
        } finally {
            plainBytes.fill(0)
        }
        saveBytes(context, PORTABLE_BACKUP_FILE_NAME, MIME_ENCRYPTED, encryptedBytes).getOrThrow()
    }

    /** Writes a portable passphrase-encrypted `.sbx` backup to any user-selected SAF destination URI. */
    fun savePortableEncryptedBackupToUri(
        context: Context,
        destinationUri: Uri,
        passphrase: CharArray,
        transactions: List<Transaction>,
        shopName: String = "",
        shopLocation: String = "",
        upiId: String = "",
        staff: List<StaffMember> = emptyList(),
        customApps: List<CustomUpiApp> = emptyList()
    ): Result<Unit> = runCatching {
        val plainBytes = buildBackupJsonBytes(
            transactions = transactions,
            shopName = shopName,
            shopLocation = shopLocation,
            upiId = upiId,
            staff = staff,
            customApps = customApps,
            encryptionLabel = "AES-256-GCM + PBKDF2-HMAC-SHA256"
        )
        val encryptedBytes = try {
            SecretBox.encryptBytesWithPassphrase(plainBytes, passphrase)
        } finally {
            plainBytes.fill(0)
        }
        context.contentResolver.openOutputStream(destinationUri, "wt")?.use { out ->
            out.write(encryptedBytes)
            out.flush()
        } ?: context.contentResolver.openOutputStream(destinationUri, "w")?.use { out ->
            out.write(encryptedBytes)
            out.flush()
        } ?: error("Could not open backup destination for writing")
    }

    internal fun buildBackupJsonBytes(
        transactions: List<Transaction>,
        shopName: String = "",
        shopLocation: String = "",
        upiId: String = "",
        staff: List<StaffMember> = emptyList(),
        customApps: List<CustomUpiApp> = emptyList(),
        encryptionLabel: String = "AES-256-GCM (Android Keystore)"
    ): ByteArray {
        val now = System.currentTimeMillis()
        val summary = Analytics.summary(transactions)
        val root = JSONObject().apply {
            put("app", EXPECTED_APP_NAME)
            put("schemaVersion", CURRENT_BACKUP_SCHEMA)
            put("storageMode", "100% Local Offline")
            put("encryption", encryptionLabel)
            put("exportedAt", now)
            put("exportedAtReadable", Formatters.dateTime(now))
            put("shopName", shopName)
            put("shopLocation", shopLocation)
            put("upiId", upiId)
            put("count", summary.count)
            put("totalAmount", summary.total.stripTrailingZeros().toPlainString())
            val txArray = JSONArray()
            transactions.forEach { tx ->
                txArray.put(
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
            put("transactions", txArray)

            val staffArray = JSONArray()
            staff.forEach { member ->
                staffArray.put(
                    JSONObject().apply {
                        put("id", member.id)
                        put("name", member.name)
                        put("phone", member.phone)
                        put("role", member.role)
                        put("joinedAt", member.joinedAt)
                    }
                )
            }
            put("staff", staffArray)

            val customAppArray = JSONArray()
            customApps.forEach { customApp ->
                customAppArray.put(
                    JSONObject().apply {
                        put("packageName", customApp.packageName)
                        put("name", customApp.name)
                    }
                )
            }
            put("customApps", customAppArray)
        }
        return root.toString().toByteArray(StandardCharsets.UTF_8)
    }

    /** Decrypts and verifies an `.enc` or `.sbx` backup bundle in memory. */
    fun verifyEncryptedBackup(
        context: Context,
        file: SavedLocalFile,
        passphrase: CharArray? = null
    ): Result<EncryptedBackupSummary> =
        readBackupFromUri(context, file.uri, file.name, passphrase, file.modifiedMs)
            .map { it.summary }

    /**
     * Decrypts an `.enc` backup bundle and parses validated [Transaction] rows for safe local
     * restore into Room (duplicate rows are safely ignored by `transactionId`).
     */
    fun readEncryptedBackupTransactions(
        context: Context,
        file: SavedLocalFile,
        passphrase: CharArray? = null
    ): Result<Pair<EncryptedBackupSummary, List<Transaction>>> =
        readBackupFromUri(context, file.uri, file.name, passphrase, file.modifiedMs)
            .map { payload -> payload.summary to payload.transactions }

    /**
     * Reads, decrypts, and strictly validates any `.enc` (`SBX1`) or portable `.sbx` (`SBX2`)
     * backup bundle from MediaStore or Storage Access Framework [Uri].
     */
    fun readBackupFromUri(
        context: Context,
        uri: Uri,
        fileName: String = "selected_backup",
        passphrase: CharArray? = null,
        fallbackModifiedMs: Long = System.currentTimeMillis()
    ): Result<BackupRestorePayload> = runCatching {
        val sealed = context.contentResolver.openInputStream(uri)?.use { readBoundedBytes(it) }
            ?: error("Unable to open encrypted backup file")
        decryptAndValidateBackupBytes(
            sealed = sealed,
            fileName = fileName,
            passphrase = passphrase,
            fallbackModifiedMs = fallbackModifiedMs
        )
    }

    internal fun decryptAndValidateBackupBytes(
        sealed: ByteArray,
        fileName: String,
        passphrase: CharArray? = null,
        fallbackModifiedMs: Long = System.currentTimeMillis()
    ): BackupRestorePayload {
        val formatLabel: String
        val plainBytes = when {
            SecretBox.isPassphraseFileEncrypted(sealed) -> {
                val pass = passphrase?.takeIf { it.isNotEmpty() }
                    ?: throw BackupPassphraseRequiredException()
                formatLabel = "Portable PBKDF2 + AES-256-GCM"
                SecretBox.decryptBytesWithPassphrase(sealed, pass)
            }
            SecretBox.isKeystoreFileEncrypted(sealed) -> {
                formatLabel = "Keystore AES-256-GCM"
                SecretBox.decryptBytes(sealed)
            }
            else -> {
                throw IllegalArgumentException(
                    "Invalid or corrupted backup file (unrecognized encrypted header)"
                )
            }
        }

        return try {
            parseAndValidateBackupJson(
                jsonText = String(plainBytes, StandardCharsets.UTF_8),
                fileName = fileName,
                formatLabel = formatLabel,
                fallbackModifiedMs = fallbackModifiedMs
            )
        } finally {
            plainBytes.fill(0)
        }
    }

    internal fun parseAndValidateBackupJson(
        jsonText: String,
        fileName: String,
        formatLabel: String = "Keystore AES-256-GCM",
        fallbackModifiedMs: Long = System.currentTimeMillis()
    ): BackupRestorePayload {
        val json = runCatching { JSONObject(jsonText) }.getOrElse {
            throw IllegalArgumentException("Backup payload is corrupted (invalid JSON structure)", it)
        }
        val appField = json.optString("app", "")
        require(appField == EXPECTED_APP_NAME) {
            "Unrecognized backup file (not created by Sound Box India)"
        }

        val rawVersion = if (json.has("schemaVersion")) json.optInt("schemaVersion", -1) else 1
        require(rawVersion in MIN_SUPPORTED_BACKUP_SCHEMA..CURRENT_BACKUP_SCHEMA) {
            if (rawVersion > CURRENT_BACKUP_SCHEMA) {
                "Unsupported backup version (v$rawVersion). Please update Sound Box India before restoring."
            } else {
                "Corrupted or unsupported backup version"
            }
        }

        require(json.has("transactions") && json.optJSONArray("transactions") != null) {
            "Corrupted backup file (missing transaction ledger)"
        }

        val arr = json.getJSONArray("transactions")
        val count = json.optInt("count", 0)
        val totalRaw = json.optString("totalAmount", "0").ifBlank { "0" }
        val totalFormatted = runCatching {
            Formatters.money(java.math.BigDecimal(totalRaw))
        }.getOrDefault("₹$totalRaw")

        val parsedTransactions = buildList {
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

        val parsedStaff = buildList {
            val staffArr = json.optJSONArray("staff") ?: JSONArray()
            for (i in 0 until staffArr.length()) {
                val obj = staffArr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val name = obj.optString("name", "").trim()
                if (id.isBlank() || name.isBlank()) continue
                add(
                    StaffMember(
                        id = id,
                        name = name,
                        phone = obj.optString("phone", ""),
                        role = obj.optString("role", "Staff").ifBlank { "Staff" },
                        joinedAt = obj.optLong("joinedAt", 0L)
                    )
                )
            }
        }

        val parsedApps = buildList {
            val appsArr = json.optJSONArray("customApps") ?: JSONArray()
            for (i in 0 until appsArr.length()) {
                val obj = appsArr.optJSONObject(i) ?: continue
                val pkg = obj.optString("packageName", "").trim()
                val name = obj.optString("name", "").trim()
                if (pkg.isBlank()) continue
                add(CustomUpiApp(packageName = pkg, name = name.ifBlank { pkg }))
            }
        }

        val shopName = json.optString("shopName", "")
        val shopLocation = json.optString("shopLocation", "")
        val upiId = json.optString("upiId", "")

        val summary = EncryptedBackupSummary(
            fileName = fileName,
            exportedAtReadable = json.optString("exportedAtReadable", Formatters.dateTime(fallbackModifiedMs)),
            shopName = shopName,
            transactionCount = if (parsedTransactions.isNotEmpty()) parsedTransactions.size else count,
            totalAmountText = totalFormatted,
            schemaVersion = rawVersion,
            formatLabel = formatLabel,
            staffCount = parsedStaff.size,
            customAppCount = parsedApps.size,
            hasShopProfile = shopName.isNotBlank() || shopLocation.isNotBlank() || upiId.isNotBlank()
        )
        return BackupRestorePayload(
            summary = summary,
            transactions = parsedTransactions,
            staff = parsedStaff,
            customApps = parsedApps,
            shopName = shopName.takeIf { it.isNotBlank() },
            shopLocation = shopLocation.takeIf { it.isNotBlank() },
            upiId = upiId.takeIf { it.isNotBlank() }
        )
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

    fun isPortableBackupFile(fileName: String): Boolean =
        fileName.endsWith(".sbx", ignoreCase = true)

    fun isRestoreBackupFile(fileName: String): Boolean =
        (fileName.endsWith(".enc", ignoreCase = true) && !isEncryptedExport(fileName)) ||
            isPortableBackupFile(fileName)

    /** Inspects local app-private storage, cache, downloaded updates, exported files, and disk free space. */
    fun inspectStorage(context: Context, settingsBytes: Long = 0L): StorageBreakdown = runCatching {
        val dbFile = context.getDatabasePath(SoundboxDatabase.DB_NAME)
        val dbBytes = listOf(
            dbFile,
            File("${dbFile.path}-wal"),
            File("${dbFile.path}-shm")
        ).sumOf { if (it.exists()) it.length() else 0L }

        val cacheBytes = directorySizeBytes(context.cacheDir)
        val updatesDir = File(context.filesDir, LEGACY_UPDATES_DIR_NAME)
        val updatesBytes = directorySizeBytes(updatesDir)
        val savedFiles = listSavedFiles(context)
        val exportedBytes = savedFiles.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val availableBytes = runCatching {
            StatFs(context.filesDir.absolutePath).availableBytes
        }.getOrDefault(Long.MAX_VALUE)

        StorageBreakdown(
            databaseBytes = dbBytes,
            settingsBytes = settingsBytes.coerceAtLeast(0L),
            cacheBytes = cacheBytes,
            updatesBytes = updatesBytes,
            exportedDocsBytes = exportedBytes,
            exportedFileCount = savedFiles.size,
            availableDiskBytes = availableBytes,
            isLowStorage = availableBytes in 0 until LOW_STORAGE_THRESHOLD_BYTES
        )
    }.getOrDefault(StorageBreakdown())

    /** Clears transient decrypted report shares and app cache files safely without affecting Room/settings. */
    fun clearAppCache(context: Context): Int {
        purgeTransientExports(context)
        var removed = 0
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.deleteRecursively()) removed++
            }
        }.onFailure { error ->
            AppLog.warn("storage", "Could not clear cache directory", error)
        }
        return removed
    }

    /** Clears any legacy APK files from app-private `filesDir/updates/`. */
    fun clearDownloadedUpdates(context: Context): Int {
        var removed = 0
        runCatching {
            val dir = File(context.filesDir, LEGACY_UPDATES_DIR_NAME)
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (file.deleteRecursively()) removed++
                }
            }
        }.onFailure { error ->
            AppLog.warn("storage", "Could not clear downloaded updates", error)
        }
        return removed
    }

    private fun directorySizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length().coerceAtLeast(0L) }
    }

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
