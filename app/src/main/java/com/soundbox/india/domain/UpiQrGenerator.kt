package com.soundbox.india.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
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

    /**
     * Generates a high-contrast QR bitmap using [ErrorCorrectionLevel.H] and a crisp white
     * quiet-zone border (`MARGIN = 4`) for effortless scanning in shop lighting.
     */
    fun generateBitmap(upiId: String, payeeName: String, sizePx: Int = 640): Bitmap? {
        if (!isValidUpiId(upiId)) return null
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
        val qrBitmap = generateBitmap(cleanUpi, displayShop, 780) ?: return null

        var bitmap: Bitmap? = null
        return try {
            runCatching {
                val width = 1200
                val height = 1650
                val standee = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmap = standee
                val canvas = Canvas(standee)

            // Crisp off-white outer print margin
            canvas.drawColor(Color.parseColor("#F4F7FB"))

            // Outer white standee card
            val cardRect = RectF(44f, 44f, width - 44f, height - 44f)
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(cardRect, 44f, 44f, cardBgPaint)
            canvas.drawRoundRect(cardRect, 44f, 44f, cardBorderPaint)

            // Deep Navy Header Banner
            val headerRect = RectF(44f, 44f, width - 44f, 270f)
            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1E40") }
            canvas.drawRoundRect(headerRect, 44f, 44f, navyPaint)
            // Square off bottom corners of header
            canvas.drawRect(44f, 210f, width - 44f, 270f, navyPaint)

            // Tricolor accent strip centered in header
            val stripTop = 256f
            val stripH = 14f
            val thirdW = (width - 88f) / 3f
            canvas.drawRect(44f, stripTop, 44f + thirdW, stripTop + stripH, Paint().apply { color = Color.parseColor("#FF9933") })
            canvas.drawRect(44f + thirdW, stripTop, 44f + thirdW * 2f, stripTop + stripH, Paint().apply { color = Color.WHITE })
            canvas.drawRect(44f + thirdW * 2f, stripTop, width - 44f, stripTop + stripH, Paint().apply { color = Color.parseColor("#138808") })

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 54f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Sound Box India", width / 2f, 146f, brandPaint)

            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("ALL-IN-ONE UPI PAYMENT QR", width / 2f, 206f, subHeaderPaint)

            // Shop Name
            val shopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1E40")
                textSize = if (displayShop.length > 22) 48f else 58f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(displayShop.take(36), width / 2f, 368f, shopPaint)

            val scanHintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Scan & Pay with any UPI App  •  किसी भी UPI ऐप से पेमेंट करें", width / 2f, 422f, scanHintPaint)

            // High-Contrast QR Frame with Quiet Zone
            val qrSize = 780
            val qrLeft = (width - qrSize) / 2f
            val qrTop = 468f
            val frameRect = RectF(qrLeft - 24f, qrTop - 24f, qrLeft + qrSize + 24f, qrTop + qrSize + 24f)
            val qrBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1E40")
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRoundRect(frameRect, 28f, 28f, cardBgPaint)
            canvas.drawRoundRect(frameRect, 28f, 28f, qrBorderPaint)
            canvas.drawBitmap(
                qrBitmap,
                null,
                Rect(qrLeft.toInt(), qrTop.toInt(), (qrLeft + qrSize).toInt(), (qrTop + qrSize).toInt()),
                null
            )

            // Emerald UPI ID Pill
            val upiPillRect = RectF(160f, 1304f, width - 160f, 1384f)
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECFDF5") }
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A7F3D0")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(upiPillRect, 40f, 40f, pillBgPaint)
            canvas.drawRoundRect(upiPillRect, 40f, 40f, pillBorderPaint)

            val upiLabel = "UPI ID: $cleanUpi"
            val upiTextSize = when {
                upiLabel.length > 42 -> 24f
                upiLabel.length > 34 -> 28f
                else -> 34f
            }
            val upiTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#107C41")
                textSize = upiTextSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(upiLabel, width / 2f, 1356f, upiTextPaint)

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

            apps.forEach { (label, textColor, bgColor) ->
                val rect = RectF(startX, badgeTop, startX + badgeW, badgeTop + badgeH)
                canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
                canvas.drawRoundRect(
                    rect,
                    18f,
                    18f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = textColor
                        alpha = 80
                        style = Paint.Style.STROKE
                        strokeWidth = 2.5f
                    }
                )
                val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = textColor
                    textSize = 30f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(label, startX + badgeW / 2f, badgeTop + 46f, badgeTextPaint)
                startX += badgeW + badgeGap
            }

            // Footer trust line
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 24f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "100% Direct to Bank Account  •  Instant Voice Confirmation by Sound Box India",
                width / 2f,
                1554f,
                footerPaint
            )

                val output = ByteArrayOutputStream()
                standee.compress(Bitmap.CompressFormat.PNG, 100, output)
                output.toByteArray()
            }.getOrNull()
        } finally {
            bitmap?.recycle()
            qrBitmap.recycle()
        }
    }
}
