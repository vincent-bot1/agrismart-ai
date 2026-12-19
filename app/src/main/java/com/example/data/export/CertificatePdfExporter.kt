package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.catalog.LearningAcademyCatalog
import com.example.data.local.AcademyCertificateEntity
import java.io.File
import java.io.FileOutputStream

/**
 * Generates printable A4-landscape PDF certificates with an embedded scannable QR code
 * and shares them via zero-permission FileProvider.
 */
object CertificatePdfExporter {

    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595

    fun exportCertificatePdf(context: Context, cert: AcademyCertificateEntity): Result<File> =
        runCatching {
            val outDir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val safeRef = cert.certificateRef.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(outDir, "$safeRef.pdf")

            val doc = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas

                // Background
                canvas.drawColor(Color.rgb(249, 251, 246))

                // Outer & inner decorative borders
                val outerBorder = Paint().apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    color = Color.rgb(46, 125, 50)
                    isAntiAlias = true
                }
                val innerBorder = Paint().apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                    color = Color.rgb(129, 199, 132)
                    isAntiAlias = true
                }
                canvas.drawRoundRect(RectF(24f, 24f, PAGE_WIDTH - 24f, PAGE_HEIGHT - 24f), 14f, 14f, outerBorder)
                canvas.drawRoundRect(RectF(36f, 36f, PAGE_WIDTH - 36f, PAGE_HEIGHT - 36f), 10f, 10f, innerBorder)

                // Top green ribbon
                val ribbon = Paint().apply {
                    style = Paint.Style.FILL
                    color = Color.rgb(27, 94, 32)
                }
                canvas.drawRect(36f, 36f, PAGE_WIDTH - 36f, 108f, ribbon)

                val brandPaint = Paint().apply {
                    color = Color.WHITE
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val subBrandPaint = Paint().apply {
                    color = Color.rgb(200, 230, 201)
                    textSize = 11f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                canvas.drawText(cert.issuingPlatform.uppercase(), PAGE_WIDTH / 2f, 70f, brandPaint)
                canvas.drawText("CERTIFICATE OF COMPLETION", PAGE_WIDTH / 2f, 92f, subBrandPaint)

                // Body text
                val labelPaint = Paint().apply {
                    color = Color.rgb(85, 98, 85)
                    textSize = 14f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val namePaint = Paint().apply {
                    color = Color.rgb(27, 51, 29)
                    textSize = 36f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val coursePaint = Paint().apply {
                    color = Color.rgb(46, 125, 50)
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                val dividerPaint = Paint().apply {
                    color = Color.rgb(165, 214, 167)
                    strokeWidth = 1.5f
                }

                canvas.drawText("This is proudly presented to", PAGE_WIDTH / 2f, 172f, labelPaint)
                canvas.drawText(cert.learnerDisplayName, PAGE_WIDTH / 2f, 224f, namePaint)
                canvas.drawLine(180f, 240f, PAGE_WIDTH - 180f, 240f, dividerPaint)

                canvas.drawText("for successfully completing all published lessons and passing the assessment for", PAGE_WIDTH / 2f, 278f, labelPaint)
                drawWrappedCenteredText(canvas, cert.courseTitle, PAGE_WIDTH / 2f, 322f, 640f, 28f, coursePaint)

                // Metadata strip (left) & QR code (right)
                val metaLeft = 68f
                val metaPaint = Paint().apply {
                    color = Color.rgb(55, 65, 55)
                    textSize = 12f
                    textAlign = Paint.Align.LEFT
                    isAntiAlias = true
                }
                val metaBold = Paint().apply {
                    color = Color.rgb(27, 94, 32)
                    textSize = 12f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.LEFT
                    isAntiAlias = true
                }
                canvas.drawText("Completion Date: ${cert.completionDate}", metaLeft, 418f, metaBold)
                canvas.drawText("Status: ${cert.status.uppercase()}", metaLeft, 438f, metaPaint)
                canvas.drawText("Reference ID: ${cert.certificateRef}", metaLeft, 458f, metaPaint)
                canvas.drawText("Verification Code: ${cert.verificationCode}", metaLeft, 478f, metaPaint)
                canvas.drawText("Verify URL: ${cert.verificationUrl}", metaLeft, 498f, metaPaint)

                // Scannable QR code on bottom-right with quiet zone
                val qrPayload = cert.verificationUrl.ifBlank { cert.certificateRef }
                val qrMatrix = QrCodeEncoder.encode(qrPayload)
                val qrSizePx = 112f
                val qrLeft = PAGE_WIDTH - 68f - qrSizePx
                val qrTop = 392f
                val quietZone = 6f
                val bgPaint = Paint().apply { color = Color.WHITE }
                val fgPaint = Paint().apply { color = Color.BLACK }
                canvas.drawRect(
                    qrLeft - quietZone,
                    qrTop - quietZone,
                    qrLeft + qrSizePx + quietZone,
                    qrTop + qrSizePx + quietZone,
                    bgPaint
                )
                val moduleCount = qrMatrix.size
                val cell = qrSizePx / moduleCount
                for (r in 0 until moduleCount) {
                    for (c in 0 until moduleCount) {
                        if (qrMatrix[r][c]) {
                            canvas.drawRect(
                                qrLeft + c * cell,
                                qrTop + r * cell,
                                qrLeft + (c + 1) * cell,
                                qrTop + (r + 1) * cell,
                                fgPaint
                            )
                        }
                    }
                }
                val qrCaption = Paint().apply {
                    color = Color.rgb(85, 98, 85)
                    textSize = 9f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                canvas.drawText("Scan to verify", qrLeft + qrSizePx / 2f, qrTop + qrSizePx + 18f, qrCaption)

                // Footer disclaimer
                val footerPaint = Paint().apply {
                    color = Color.rgb(110, 120, 110)
                    textSize = 9.5f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                canvas.drawText(
                    LearningAcademyCatalog.PLATFORM_CERT_DISCLAIMER.take(120),
                    PAGE_WIDTH / 2f,
                    548f,
                    footerPaint
                )

                doc.finishPage(page)
                FileOutputStream(file).use { doc.writeTo(it) }
            } finally {
                doc.close()
            }
            file
        }

    fun shareCertificatePdf(context: Context, pdfFile: File, cert: AcademyCertificateEntity) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "AgriSmart AI Certificate — ${cert.courseTitle}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Certificate for ${cert.learnerDisplayName} — ${cert.courseTitle} (Ref: ${cert.certificateRef})"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Certificate PDF"))
    }

    private fun drawWrappedCenteredText(
        canvas: android.graphics.Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val test = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(test) <= maxWidth) {
                current = test
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        lines.take(2).forEachIndexed { idx, line ->
            canvas.drawText(line, centerX, startY + idx * lineHeight, paint)
        }
    }
}
