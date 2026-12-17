package com.soundbox.india.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.domain.Analytics
import com.soundbox.india.domain.PdfReportGenerator
import com.soundbox.india.domain.UpiQrGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal suspend fun exportPdfReport(
    context: Context,
    shopName: String,
    periodTitle: String,
    transactions: List<Transaction>,
    onSaved: () -> Unit = {}
) {
    val result = withContext(Dispatchers.IO) {
        PdfReportGenerator.generateReportPdf(context, shopName, periodTitle, transactions)
    }
    result.onSuccess { uri ->
        onSaved()
        Toast.makeText(context, "Saved encrypted PDF to Documents/SoundBoxIndia", Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sound Box India — $periodTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share PDF Report"))
        } catch (error: RuntimeException) {
            AppLog.warn("pdf", "No activity accepted PDF share", error)
        }
    }.onFailure { error ->
        AppLog.warn("pdf", "PDF generation failed", error)
        Toast.makeText(context, "Could not create encrypted PDF report", Toast.LENGTH_SHORT).show()
    }
}

internal suspend fun exportCsvTransactions(
    context: Context,
    transactions: List<Transaction>,
    onSaved: () -> Unit = {}
) {
    val csv = withContext(Dispatchers.Default) {
        Analytics.csv(transactions)
    }
    exportCsvReport(context = context, csv = csv, onSaved = onSaved)
}

internal suspend fun exportCsvReport(
    context: Context,
    csv: String,
    onSaved: () -> Unit = {}
) {
    val saved = withContext(Dispatchers.IO) {
        runCatching {
            val baseName = "transactions_${Formatters.dayKey(System.currentTimeMillis())}.csv"
            LocalStorageManager.saveCsvReport(context, csv, "$baseName.enc").getOrThrow()
            val bytes = csv.toByteArray(Charsets.UTF_8)
            try {
                LocalStorageManager.prepareTransientShareUri(context, baseName, bytes).getOrThrow()
            } finally {
                bytes.fill(0)
            }
        }
    }
    saved.onSuccess { uri ->
        onSaved()
        Toast.makeText(context, "Saved encrypted CSV to Documents/SoundBoxIndia", Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sound Box India — Transactions CSV")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share CSV Report"))
        } catch (error: RuntimeException) {
            AppLog.warn("csv", "No activity accepted CSV share", error)
        }
    }.onFailure { error ->
        AppLog.warn("csv", "Encrypted CSV export failed", error)
        Toast.makeText(context, "Could not create encrypted CSV export", Toast.LENGTH_SHORT).show()
    }
}

internal fun openSavedLocalFile(context: Context, file: SavedLocalFile) {
    val viewIntent = LocalStorageManager.buildOpenFileIntent(file)
    try {
        context.startActivity(Intent.createChooser(viewIntent, "Open ${file.name}"))
    } catch (error: RuntimeException) {
        AppLog.warn("storage", "No viewer for ${file.name}, falling back to share", error)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Share ${file.name}"))
        } catch (shareErr: RuntimeException) {
            Toast.makeText(
                context,
                "Saved at Documents/SoundBoxIndia/${file.name}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

internal suspend fun saveHighResQrStandee(
    context: Context,
    upiId: String,
    shopName: String,
    shareAfterSave: Boolean,
    onSaved: () -> Unit = {}
) {
    val pngBytes = withContext(Dispatchers.IO) {
        UpiQrGenerator.generatePrintableStandeePng(upiId, shopName)
    }
    if (pngBytes == null) {
        Toast.makeText(context, "Please enter a valid UPI ID first", Toast.LENGTH_SHORT).show()
        return
    }
    val safeShop = shopName.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(24)
    val fileName = if (safeShop.isNotBlank()) "QR_${safeShop}.png" else "SoundBox_Shop_QR.png"
    val saved = withContext(Dispatchers.IO) {
        LocalStorageManager.saveQrStandeePng(context, pngBytes, fileName)
    }
    saved.onSuccess { uri ->
        onSaved()
        if (shareAfterSave) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${shopName.ifBlank { "Shop" }} — UPI Payment QR")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(intent, "Share Shop Payment QR"))
            } catch (error: RuntimeException) {
                AppLog.warn("qr", "No activity accepted QR share", error)
                Toast.makeText(context, "High-Res QR saved to Pictures/SoundBoxIndia", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                "High-Res QR saved to Pictures/SoundBoxIndia & Documents/SoundBoxIndia",
                Toast.LENGTH_LONG
            ).show()
        }
    }.onFailure {
        Toast.makeText(context, "Could not save QR image right now", Toast.LENGTH_SHORT).show()
    }
}

internal fun shareText(context: Context, text: String) {
    if (text.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share"))
    } catch (error: RuntimeException) {
        AppLog.warn("share", "No activity accepted the share request", error)
    }
}
