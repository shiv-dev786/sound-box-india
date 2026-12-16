package com.soundbox.india.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.data.LocalStorageManager
import java.io.ByteArrayOutputStream

/**
 * Generates a clean, multi-page local PDF collection report using Android's built-in PdfDocument API
 * and exposes it via FileProvider for instant sharing or printing.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val FOOTER_Y = PAGE_HEIGHT - 30f
    private const val MAX_CONTENT_Y = PAGE_HEIGHT - 56f
    private const val ROW_HEIGHT = 40f

    fun generateReportPdf(
        context: Context,
        shopName: String,
        periodTitle: String,
        transactions: List<Transaction>
    ): Result<Uri> = runCatching {
        val summary = Analytics.summary(transactions)
        val generatedAt = Formatters.dateTime(System.currentTimeMillis())
        val displayShop = shopName.ifBlank { "Merchant Soundbox" }
        val document = PdfDocument()
        val pdfBytes = try {
            val headerBg = Paint().apply { color = Color.parseColor("#0B1F43") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val compactHeaderTitlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val subtitlePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 11f
                isAntiAlias = true
            }
            val sectionPaint = Paint().apply {
                color = Color.parseColor("#0B1F43")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val totalValuePaint = Paint().apply {
                color = Color.parseColor("#0B1F43")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#15233B")
                textSize = 11f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#78869B")
                textSize = 10f
                isAntiAlias = true
            }
            val footerPagePaint = Paint().apply {
                color = Color.parseColor("#78869B")
                textSize = 10f
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            val amountPaint = Paint().apply {
                color = Color.parseColor("#078B59")
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
            }
            val summaryBg = Paint().apply { color = Color.parseColor("#F3F6FC") }

            fun drawFooter(canvas: android.graphics.Canvas, pageNumber: Int) {
                canvas.drawText(
                    "Note: Derived from device payment notifications. Verify settlement in your bank/UPI app.",
                    MARGIN_X,
                    FOOTER_Y,
                    mutedPaint
                )
                canvas.drawText(
                    "Page $pageNumber",
                    PAGE_WIDTH - MARGIN_X,
                    FOOTER_Y,
                    footerPagePaint
                )
            }

            fun startContinuationPage(pageNumber: Int): Pair<PdfDocument.Page, Float> {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 54f, headerBg)
                canvas.drawText(
                    "Sound Box India — $displayShop ($periodTitle)",
                    MARGIN_X,
                    34f,
                    compactHeaderTitlePaint
                )
                var startY = 82f
                canvas.drawText("Transactions (continued)", MARGIN_X, startY, sectionPaint)
                startY += 16f
                canvas.drawLine(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY, dividerPaint)
                startY += 20f
                return page to startY
            }

            var pageNumber = 1
            val firstPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var currentPage = document.startPage(firstPageInfo)
            var canvas = currentPage.canvas

            // Deep Navy Header Banner on Page 1
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBg)
            canvas.drawText("Sound Box India — Collection Report", MARGIN_X, 44f, titlePaint)
            canvas.drawText("$displayShop  •  $periodTitle", MARGIN_X, 68f, subtitlePaint)
            canvas.drawText(
                "Generated on $generatedAt (Local Device Only)",
                MARGIN_X,
                84f,
                subtitlePaint
            )

            // Summary strip
            canvas.drawRoundRect(MARGIN_X, 116f, PAGE_WIDTH - MARGIN_X, 184f, 10f, 10f, summaryBg)
            canvas.drawText("TOTAL COLLECTION", 52f, 138f, mutedPaint)
            canvas.drawText(Formatters.money(summary.total), 52f, 166f, totalValuePaint)

            canvas.drawText("PAYMENTS", 250f, 138f, mutedPaint)
            canvas.drawText("${summary.count}", 250f, 164f, sectionPaint)

            canvas.drawText("AVERAGE", 380f, 138f, mutedPaint)
            canvas.drawText(Formatters.money(summary.average), 380f, 164f, sectionPaint)

            // Table header
            var y = 216f
            canvas.drawText("Transactions", MARGIN_X, y, sectionPaint)
            y += 18f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
            y += 20f

            if (transactions.isEmpty()) {
                canvas.drawText(
                    "No UPI payments recorded for this period yet.",
                    MARGIN_X,
                    y,
                    mutedPaint
                )
            } else {
                transactions.forEach { tx ->
                    if (y + ROW_HEIGHT > MAX_CONTENT_Y) {
                        drawFooter(canvas, pageNumber)
                        document.finishPage(currentPage)
                        pageNumber += 1
                        val (nextPage, nextY) = startContinuationPage(pageNumber)
                        currentPage = nextPage
                        canvas = currentPage.canvas
                        y = nextY
                    }
                    val payer = tx.payerName.ifBlank { "UPI Customer" }.take(28)
                    val meta = "${tx.upiApp}  •  ${Formatters.dateTime(tx.timestamp)}"
                    canvas.drawText(payer, MARGIN_X, y, bodyPaint)
                    canvas.drawText("+ ${Formatters.money(tx.amount)}", PAGE_WIDTH - MARGIN_X, y, amountPaint)
                    y += 14f
                    canvas.drawText(meta, MARGIN_X, y, mutedPaint)
                    y += 10f
                    canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                    y += 16f
                }
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(currentPage)

            ByteArrayOutputStream().use { out ->
                document.writeTo(out)
                out.toByteArray()
            }
        } finally {
            document.close()
        }

        val periodSlug = periodTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "report" }
        val baseName = "${periodSlug}_${Formatters.dayKey(System.currentTimeMillis())}.pdf"
        try {
            // Persist AES-256-GCM encrypted archive in Documents/SoundBoxIndia/ (zero plaintext on shared disk)
            LocalStorageManager.savePdfBytes(context, pdfBytes, "$baseName.enc").getOrThrow()
            // Return transient app-private FileProvider URI strictly for immediate share/print intent
            LocalStorageManager.prepareTransientShareUri(context, baseName, pdfBytes).getOrThrow()
        } finally {
            pdfBytes.fill(0)
        }
    }
}
