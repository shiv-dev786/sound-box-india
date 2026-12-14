package com.soundbox.india.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.data.LocalStorageManager
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a clean, local PDF collection report using Android's built-in PdfDocument API
 * and exposes it via FileProvider for instant sharing or printing.
 */
object PdfReportGenerator {

    fun generateReportPdf(
        context: Context,
        shopName: String,
        periodTitle: String,
        transactions: List<Transaction>
    ): Result<Uri> = runCatching {
        val summary = Analytics.summary(transactions)
        val document = PdfDocument()
        val pdfBytes = try {
        val pageWidth = 595
        val pageHeight = 842

        val headerBg = Paint().apply { color = Color.parseColor("#0B1E40") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0B1E40")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            isAntiAlias = true
        }
        val amountPaint = Paint().apply {
            color = Color.parseColor("#107C41")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }
        val summaryBg = Paint().apply { color = Color.parseColor("#F4F7FB") }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        // Deep Navy Header Banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)
        canvas.drawText("Sound Box India — Collection Report", 36f, 44f, titlePaint)
        val displayShop = shopName.ifBlank { "Merchant Soundbox" }
        canvas.drawText("$displayShop  •  $periodTitle", 36f, 68f, subtitlePaint)
        canvas.drawText(
            "Generated on ${Formatters.dateTime(System.currentTimeMillis())} (Local Device Only)",
            36f,
            84f,
            subtitlePaint
        )

        // Summary strip
        canvas.drawRoundRect(36f, 116f, pageWidth - 36f, 184f, 10f, 10f, summaryBg)
        canvas.drawText("TOTAL COLLECTION", 52f, 138f, mutedPaint)
        canvas.drawText(Formatters.money(summary.total), 52f, 166f, sectionPaint.apply { textSize = 18f })
        sectionPaint.textSize = 13f

        canvas.drawText("PAYMENTS", 250f, 138f, mutedPaint)
        canvas.drawText("${summary.count}", 250f, 164f, sectionPaint)

        canvas.drawText("AVERAGE", 380f, 138f, mutedPaint)
        canvas.drawText(Formatters.money(summary.average), 380f, 164f, sectionPaint)

        // Table header
        var y = 216f
        canvas.drawText("Transactions", 36f, y, sectionPaint)
        y += 18f
        canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
        y += 20f

        if (transactions.isEmpty()) {
            canvas.drawText(
                "No UPI payments recorded for this period yet.",
                36f,
                y,
                mutedPaint
            )
        } else {
            val maxRows = 26
            transactions.take(maxRows).forEach { tx ->
                val payer = tx.payerName.ifBlank { "UPI Customer" }.take(28)
                val meta = "${tx.upiApp}  •  ${Formatters.dateTime(tx.timestamp)}"
                canvas.drawText(payer, 36f, y, bodyPaint)
                canvas.drawText("+ ${Formatters.money(tx.amount)}", pageWidth - 36f, y, amountPaint)
                y += 14f
                canvas.drawText(meta, 36f, y, mutedPaint)
                y += 10f
                canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
                y += 16f
            }
            if (transactions.size > maxRows) {
                canvas.drawText(
                    "+ ${transactions.size - maxRows} additional transactions (export CSV for complete list)",
                    36f,
                    y + 4f,
                    mutedPaint
                )
            }
        }

        // Verification footnote
        canvas.drawText(
            "Note: Derived from device payment notifications. Always verify settlement in your bank or UPI app.",
            36f,
            pageHeight - 30f,
            mutedPaint
        )

        document.finishPage(page)

        ByteArrayOutputStream().use { out ->
            document.writeTo(out)
            out.toByteArray()
        }
        } finally {
            document.close()
        }

        val fileName = "daily_report_${Formatters.dayKey(System.currentTimeMillis())}.pdf"
        val savedUri = LocalStorageManager.savePdfBytes(context, pdfBytes, fileName).getOrNull()
        if (savedUri != null) {
            savedUri
        } else {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val outFile = File(reportsDir, fileName)
            FileOutputStream(outFile).use { stream -> stream.write(pdfBytes) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }
}
