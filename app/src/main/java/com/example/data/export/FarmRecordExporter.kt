package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.CropHarvestEntity
import com.example.data.local.CurrencyOption
import com.example.data.local.FarmActivityEntity
import com.example.data.local.FarmFinancialEntity
import com.example.data.local.FarmIncomeSaleEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates shareable RFC-4180 CSV exports and printable A4 PDF farm P&L/harvest/care summaries
 * shared through zero-permission FileProvider.
 */
object FarmRecordExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    private fun dateLabel(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (cleaned.contains(',') || cleaned.contains('"') || cleaned.contains(';')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    fun buildFinancialsCsv(
        farmName: String,
        currency: CurrencyOption,
        financials: List<FarmFinancialEntity>,
        incomeSales: List<FarmIncomeSaleEntity>
    ): String {
        val rate = currency.rateFromKes
        val sb = StringBuilder()
        sb.appendLine("RecordType,Date,Farm,Category,TitleOrItem,Amount_${currency.code},Amount_KES,Quantity,Unit,BuyerOrNotes")
        financials.sortedByDescending { it.dateMillis }.forEach { f ->
            val converted = String.format(Locale.US, "%.2f", f.amountKes * rate)
            val kes = String.format(Locale.US, "%.2f", f.amountKes)
            sb.appendLine(
                listOf(
                    escapeCsv(f.type),
                    dateLabel(f.dateMillis),
                    escapeCsv(f.farmName.ifBlank { farmName }),
                    escapeCsv(f.category),
                    escapeCsv(f.title),
                    converted,
                    kes,
                    "",
                    "",
                    escapeCsv(f.notes)
                ).joinToString(",")
            )
        }
        incomeSales.sortedByDescending { it.saleDateMillis }.forEach { sale ->
            val converted = String.format(Locale.US, "%.2f", sale.totalAmountKes * rate)
            val kes = String.format(Locale.US, "%.2f", sale.totalAmountKes)
            sb.appendLine(
                listOf(
                    "SALE_INCOME",
                    dateLabel(sale.saleDateMillis),
                    escapeCsv(sale.farmName.ifBlank { farmName }),
                    escapeCsv(sale.saleCategory),
                    escapeCsv(sale.itemName),
                    converted,
                    kes,
                    String.format(Locale.US, "%.2f", sale.quantity),
                    escapeCsv(sale.unit),
                    escapeCsv(listOf(sale.buyerName, sale.notes).filter { it.isNotBlank() }.joinToString(" | "))
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildHarvestsCsv(harvests: List<CropHarvestEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("HarvestDate,Farm,Plot,Season,Crop,Variety,AreaAcres,ExpectedYieldKg,ActualYieldKg,Unit,QualityGrade,PostHarvestLossKg,StorageLocation,Notes")
        harvests.sortedByDescending { it.harvestDateMillis }.forEach { h ->
            sb.appendLine(
                listOf(
                    dateLabel(h.harvestDateMillis),
                    escapeCsv(h.farmName),
                    escapeCsv(h.plotName),
                    escapeCsv(h.seasonLabel),
                    escapeCsv(h.cropName),
                    escapeCsv(h.variety),
                    String.format(Locale.US, "%.2f", h.areaAcres),
                    h.expectedYieldKg?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
                    h.actualYieldKg?.let { String.format(Locale.US, "%.1f", it) }.orEmpty(),
                    escapeCsv(h.yieldUnit),
                    escapeCsv(h.qualityGrade),
                    String.format(Locale.US, "%.1f", h.postHarvestLossKg),
                    escapeCsv(h.storageLocation),
                    escapeCsv(h.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun buildCareAndTasksCsv(activities: List<FarmActivityEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ScheduledDate,Crop,Plot,Season,Category,TaskTitle,Priority,AssignedMember,Status,Completed,Notes")
        activities.sortedByDescending { it.scheduledDateMillis }.forEach { a ->
            sb.appendLine(
                listOf(
                    dateLabel(a.scheduledDateMillis),
                    escapeCsv(a.cropName),
                    escapeCsv(a.plotName),
                    escapeCsv(a.seasonLabel),
                    escapeCsv(a.category),
                    escapeCsv(a.title),
                    escapeCsv(a.priority),
                    escapeCsv(a.assignedMemberName),
                    escapeCsv(a.status),
                    a.isCompleted.toString(),
                    escapeCsv(a.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun writeCsvFile(context: Context, fileNamePrefix: String, csvContent: String): Result<File> =
        runCatching {
            val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safePrefix = fileNamePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val file = File(outDir, "${safePrefix}_${dateLabel(System.currentTimeMillis())}.csv")
            file.writeText(csvContent, Charsets.UTF_8)
            file
        }

    fun exportFarmSummaryPdf(
        context: Context,
        farmName: String,
        region: String,
        currency: CurrencyOption,
        financials: List<FarmFinancialEntity>,
        incomeSales: List<FarmIncomeSaleEntity>,
        harvests: List<CropHarvestEntity>
    ): Result<File> = runCatching {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeFarm = farmName.ifBlank { "agrismart_farm" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(outDir, "${safeFarm}_report_${dateLabel(System.currentTimeMillis())}.pdf")

        val rate = currency.rateFromKes
        val ledgerIncomeKes = financials.filter { it.type == "INCOME" }.sumOf { it.amountKes }
        val salesIncomeKes = incomeSales.sumOf { it.totalAmountKes }
        val totalIncomeKes = ledgerIncomeKes + salesIncomeKes
        val totalExpenseKes = financials.filter { it.type == "EXPENSE" }.sumOf { it.amountKes }
        val netKes = totalIncomeKes - totalExpenseKes

        val doc = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            // Header bar
            val headerPaint = Paint().apply { color = Color.rgb(27, 94, 32) }
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 92f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.rgb(200, 230, 201)
                textSize = 11f
                isAntiAlias = true
            }
            canvas.drawText("AgriSmart AI — Farm Financial & Harvest Report", 32f, 42f, titlePaint)
            canvas.drawText("$farmName • $region • Generated ${dateLabel(System.currentTimeMillis())} • Currency: ${currency.code}", 32f, 66f, subPaint)

            // KPI Summary Card
            val boxPaint = Paint().apply {
                color = Color.rgb(241, 248, 233)
                style = Paint.Style.FILL
            }
            val boxStroke = Paint().apply {
                color = Color.rgb(165, 214, 167)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            canvas.drawRoundRect(RectF(32f, 114f, PAGE_WIDTH - 32f, 186f), 8f, 8f, boxPaint)
            canvas.drawRoundRect(RectF(32f, 114f, PAGE_WIDTH - 32f, 186f), 8f, 8f, boxStroke)

            val labelPaint = Paint().apply { color = Color.rgb(75, 85, 75); textSize = 10f; isAntiAlias = true }
            val valuePaint = Paint().apply {
                color = Color.rgb(27, 51, 29)
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText("TOTAL INCOME", 52f, 138f, labelPaint)
            canvas.drawText("${currency.code} ${String.format(Locale.US, "%,.0f", totalIncomeKes * rate)}", 52f, 162f, valuePaint)

            canvas.drawText("TOTAL EXPENSES", 220f, 138f, labelPaint)
            canvas.drawText("${currency.code} ${String.format(Locale.US, "%,.0f", totalExpenseKes * rate)}", 220f, 162f, valuePaint)

            canvas.drawText("NET BALANCE", 390f, 138f, labelPaint)
            valuePaint.color = if (netKes >= 0) Color.rgb(46, 125, 50) else Color.rgb(198, 40, 40)
            canvas.drawText("${currency.code} ${String.format(Locale.US, "%,.0f", netKes * rate)}", 390f, 162f, valuePaint)

            val sectionPaint = Paint().apply {
                color = Color.rgb(27, 94, 32)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            val rowPaint = Paint().apply {
                color = Color.rgb(40, 45, 40)
                textSize = 9.5f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(220, 224, 220)
                strokeWidth = 0.8f
            }

            var y = 216f
            canvas.drawText("Recent Income & Expense Entries (${financials.size + incomeSales.size})", 32f, y, sectionPaint)
            y += 18f
            val combinedLines = buildList {
                incomeSales.sortedByDescending { it.saleDateMillis }.take(8).forEach { s ->
                    add("${dateLabel(s.saleDateMillis)}  |  SALE  |  ${s.itemName.take(28)}  |  +${currency.code} ${String.format(Locale.US, "%,.0f", s.totalAmountKes * rate)}")
                }
                financials.sortedByDescending { it.dateMillis }.take(12).forEach { f ->
                    val sign = if (f.type == "INCOME") "+" else "-"
                    add("${dateLabel(f.dateMillis)}  |  ${f.type.take(7)}  |  ${f.title.take(28)}  |  $sign${currency.code} ${String.format(Locale.US, "%,.0f", f.amountKes * rate)}")
                }
            }
            if (combinedLines.isEmpty()) {
                canvas.drawText("No financial entries recorded yet.", 36f, y, rowPaint)
                y += 18f
            } else {
                combinedLines.take(18).forEach { line ->
                    canvas.drawText(line, 36f, y, rowPaint)
                    canvas.drawLine(32f, y + 4f, PAGE_WIDTH - 32f, y + 4f, linePaint)
                    y += 17f
                }
            }

            y += 18f
            canvas.drawText("Harvest Production Summary (${harvests.size} records)", 32f, y, sectionPaint)
            y += 18f
            if (harvests.isEmpty()) {
                canvas.drawText("No harvest entries recorded yet.", 36f, y, rowPaint)
            } else {
                harvests.sortedByDescending { it.harvestDateMillis }.take(12).forEach { h ->
                    val actual = h.actualYieldKg?.toInt() ?: 0
                    val line = "${dateLabel(h.harvestDateMillis)}  |  ${h.cropName} (${h.qualityGrade})  |  $actual ${h.yieldUnit}  |  Loss: ${h.postHarvestLossKg.toInt()} kg"
                    canvas.drawText(line, 36f, y, rowPaint)
                    canvas.drawLine(32f, y + 4f, PAGE_WIDTH - 32f, y + 4f, linePaint)
                    y += 17f
                }
            }

            val footerPaint = Paint().apply { color = Color.rgb(120, 125, 120); textSize = 8.5f; isAntiAlias = true }
            canvas.drawText("Exported offline from AgriSmart AI for personal record keeping, cooperatives, and financial planning.", 32f, 816f, footerPaint)

            doc.finishPage(page)
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
