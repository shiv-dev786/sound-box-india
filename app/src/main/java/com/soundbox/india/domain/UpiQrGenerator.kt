package com.soundbox.india.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.ByteArrayOutputStream

/**
 * Universal NPCI-compliant UPI QR Code generator and high-resolution printable Shop Standee
 * renderer. Strictly generates:
 *   `upi://pay?pa=<TRIMMED_UPI_ID>&pn=<URL_ENCODED_SHOP_NAME>&cu=INR`
 * without fixed amounts (`am=`) or unverified `mc=`/`tr=` tags so payments work reliably on
 * GPay, PhonePe, Paytm, BHIM, Amazon Pay, CRED, and all bank UPI apps.
 */
object UpiQrGenerator {

    private val UPI_ID_REGEX = Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9.-]{1,64}$")
    private val previewCache = object : LruCache<String, Bitmap>(6) {
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            // Do not recycle on eviction while Compose Image may hold a frame reference; GC reclaims safely.
        }
    }

    /** Returns true if [rawUpiId] matches the standard NPCI `username@bankhandle` VPA format. */
    fun isValidUpiId(rawUpiId: String): Boolean {
        val trimmed = rawUpiId.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        return UPI_ID_REGEX.matches(trimmed)
    }

    /** Builds the strict NPCI deep link with trimmed VPA and URL-encoded shop/payee name. */
    fun buildUpiUri(upiId: String, payeeName: String): String {
        val cleanId = upiId.trim()
        val cleanName = payeeName.trim().ifBlank { "Merchant" }
        // Keep '@' and safe VPA characters unencoded in `pa` for maximum compatibility across all UPI scanners.
        val encodedPa = java.net.URLEncoder.encode(cleanId, "UTF-8")
            .replace("%40", "@")
            .replace("+", "%20")
        val encodedPn = java.net.URLEncoder.encode(cleanName, "UTF-8")
            .replace("+", "%20")
        return "upi://pay?pa=$encodedPa&pn=$encodedPn&cu=INR"
    }

    private fun cacheKey(upiId: String, payeeName: String, sizePx: Int): String =
        "${upiId.trim()}|${payeeName.trim()}|$sizePx"

    /** Returns an in-memory cached QR bitmap if already rendered, avoiding ZXing re-encoding. */
    fun cachedBitmap(upiId: String, payeeName: String, sizePx: Int = 640): Bitmap? {
        if (!isValidUpiId(upiId)) return null
        return previewCache.get(cacheKey(upiId, payeeName, sizePx))?.takeIf { !it.isRecycled }
    }

    /**
     * Generates a high-contrast QR bitmap using [ErrorCorrectionLevel.H] and a crisp white
     * quiet-zone border (`MARGIN = 4`) for effortless scanning in shop lighting.
     */
    fun generateBitmap(upiId: String, payeeName: String, sizePx: Int = 640): Bitmap? {
        if (!isValidUpiId(upiId)) return null
        val key = cacheKey(upiId, payeeName, sizePx)
        previewCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val generated = encodeBitmapUncached(upiId, payeeName, sizePx) ?: return null
        previewCache.put(key, generated)
        return generated
    }

    private fun encodeBitmapUncached(upiId: String, payeeName: String, sizePx: Int): Bitmap? {
        return runCatching {
            val uri = buildUpiUri(upiId, payeeName)
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 4,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            val dark = Color.BLACK
            val light = Color.WHITE
            for (y in 0 until height) {
                val rowOffset = y * width
                for (x in 0 until width) {
                    pixels[rowOffset + x] = if (matrix[x, y]) dark else light
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        }.getOrNull()
    }

    /**
     * Renders a crisp 1200 x 1650 px high-resolution printable shop counter standee PNG
     * containing the brand header, shop name, high-error-correction QR code, UPI ID badge,
     * and supported UPI app badges (GPay, PhonePe, Paytm, BHIM).
     */
    fun generatePrintableStandeePng(upiId: String, shopName: String): ByteArray? {
        if (!isValidUpiId(upiId)) return null
        val cleanUpi = upiId.trim()
        val displayShop = shopName.trim().ifBlank { "Scan & Pay Here" }
        val qrBitmap = encodeBitmapUncached(cleanUpi, displayShop, 780) ?: return null

        var bitmap: Bitmap? = null
        return try {
            runCatching {
                val width = 1200
                val height = 1650
                val standee = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap = standee
                val canvas = Canvas(standee)

                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
                val boldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

                // Crisp off-white outer print margin
                canvas.drawColor(Color.parseColor("#F4F7FB"))

                // Outer white standee card
                val cardRect = RectF(44f, 44f, width - 44f, height - 44f)
                fillPaint.color = Color.WHITE
                canvas.drawRoundRect(cardRect, 44f, 44f, fillPaint)
                strokePaint.color = Color.parseColor("#CBD5E1")
                strokePaint.strokeWidth = 4f
                canvas.drawRoundRect(cardRect, 44f, 44f, strokePaint)

                // Deep Navy Header Banner
                val headerRect = RectF(44f, 44f, width - 44f, 270f)
                fillPaint.color = Color.parseColor("#0B1E40")
                canvas.drawRoundRect(headerRect, 44f, 44f, fillPaint)
                // Square off bottom corners of header
                canvas.drawRect(44f, 210f, width - 44f, 270f, fillPaint)

                // Tricolor accent strip centered in header
                val stripTop = 256f
                val stripH = 14f
                val thirdW = (width - 88f) / 3f
                fillPaint.color = Color.parseColor("#FF9933")
                canvas.drawRect(44f, stripTop, 44f + thirdW, stripTop + stripH, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawRect(44f + thirdW, stripTop, 44f + thirdW * 2f, stripTop + stripH, fillPaint)
                fillPaint.color = Color.parseColor("#138808")
                canvas.drawRect(44f + thirdW * 2f, stripTop, width - 44f, stripTop + stripH, fillPaint)

                textPaint.typeface = boldTypeface
                textPaint.color = Color.WHITE
                textPaint.textSize = 54f
                canvas.drawText("Sound Box India", width / 2f, 146f, textPaint)

                textPaint.color = Color.parseColor("#CBD5E1")
                textPaint.textSize = 30f
                canvas.drawText("ALL-IN-ONE UPI PAYMENT QR", width / 2f, 206f, textPaint)

                // Shop Name
                textPaint.color = Color.parseColor("#0B1E40")
                textPaint.textSize = if (displayShop.length > 22) 48f else 58f
                canvas.drawText(displayShop.take(36), width / 2f, 368f, textPaint)

                textPaint.typeface = Typeface.DEFAULT
                textPaint.color = Color.parseColor("#475569")
                textPaint.textSize = 30f
                canvas.drawText("Scan & Pay with any UPI App  •  किसी भी UPI ऐप से पेमेंट करें", width / 2f, 422f, textPaint)

                // High-Contrast QR Frame with Quiet Zone
                val qrSize = 780
                val qrLeft = (width - qrSize) / 2f
                val qrTop = 468f
                val frameRect = RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f)
                fillPaint.color = Color.WHITE
                strokePaint.color = Color.parseColor("#0B1E40")
                strokePaint.strokeWidth = 6f
                canvas.drawRoundRect(frameRect, 28f, 28f, fillPaint)
                canvas.drawRoundRect(frameRect, 28f, 28f, strokePaint)
                canvas.drawBitmap(
                    qrBitmap,
                    null,
                    Rect(qrLeft.toInt(), qrTop.toInt(), (qrLeft + qrSize).toInt(), (qrTop + qrSize).toInt()),
                    null
                )

                // Emerald UPI ID Pill
                val upiPillRect = RectF(160f, 1304f, width - 160f, 1384f)
                fillPaint.color = Color.parseColor("#ECFDF5")
                strokePaint.color = Color.parseColor("#A7F3D0")
                strokePaint.strokeWidth = 3f
                canvas.drawRoundRect(upiPillRect, 40f, 40f, fillPaint)
                canvas.drawRoundRect(upiPillRect, 40f, 40f, strokePaint)

                val upiLabel = "UPI ID: $cleanUpi"
                textPaint.typeface = boldTypeface
                textPaint.color = Color.parseColor("#107C41")
                textPaint.textSize = when {
                    upiLabel.length > 42 -> 24f
                    upiLabel.length > 34 -> 28f
                    else -> 34f
                }
                canvas.drawText(upiLabel, width / 2f, 1356f, textPaint)

                // Supported UPI App Badges Row (GPay, PhonePe, Paytm, BHIM)
                val apps = listOf(
                    Triple("GPay", Color.parseColor("#1A73E8"), Color.parseColor("#EFF6FF")),
                    Triple("PhonePe", Color.parseColor("#5F259F"), Color.parseColor("#F5F3FF")),
                    Triple("Paytm", Color.parseColor("#0284C7"), Color.parseColor("#E0F2FE")),
                    Triple("BHIM UPI", Color.parseColor("#F37021"), Color.parseColor("#FFF7ED"))
                )
                val badgeW = 228f
                val badgeH = 70f
                val badgeGap = 24f
                val totalRowW = apps.size * badgeW + (apps.size - 1) * badgeGap
                var startX = (width - totalRowW) / 2f
                val badgeTop = 1422f

                strokePaint.strokeWidth = 2.5f
                textPaint.textSize = 30f
                apps.forEach { (label, textColor, bgColor) ->
                    val rect = RectF(startX, badgeTop, startX + badgeW, badgeTop + badgeH)
                    fillPaint.color = bgColor
                    canvas.drawRoundRect(rect, 18f, 18f, fillPaint)
                    strokePaint.color = textColor
                    strokePaint.alpha = 80
                    canvas.drawRoundRect(rect, 18f, 18f, strokePaint)
                    textPaint.color = textColor
                    canvas.drawText(label, startX + badgeW / 2f, badgeTop + 46f, textPaint)
                    startX += badgeW + badgeGap
                }

                // Footer trust line
                textPaint.typeface = Typeface.DEFAULT
                textPaint.color = Color.parseColor("#64748B")
                textPaint.textSize = 24f
                canvas.drawText(
                    "100% Direct to Bank Account  •  Instant Voice Confirmation by Sound Box India",
                    width / 2f,
                    1554f,
                    textPaint
                )

                val output = ByteArrayOutputStream(64 * 1024)
                standee.compress(Bitmap.CompressFormat.PNG, 100, output)
                output.toByteArray()
            }.getOrNull()
        } finally {
            bitmap?.recycle()
            qrBitmap.recycle()
        }
    }
}
