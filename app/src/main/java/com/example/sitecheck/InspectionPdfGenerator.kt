package com.sitecheck.app.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.InspectionWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class InspectionPdfGenerator(
    private val context: Context
) {
    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 36f
    private val contentWidth = pageWidth - (margin * 2f)

    suspend fun generateReport(detail: InspectionWithItems): Uri = withContext(Dispatchers.IO) {
        val document = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin + 18f

        fun startNewPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page.canvas
            y = margin + 18f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                startNewPage()
            }
        }

        val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        val formattedDate = dateFormatter.format(Date(detail.inspection.createdAtEpochMs))
        val passCount = detail.items.count { it.status == ChecklistItemStatus.PASS }
        val failCount = detail.items.count { it.status == ChecklistItemStatus.FAIL }
        val naCount = detail.items.count { it.status == ChecklistItemStatus.NA }

        // Header & Metadata
        canvas.drawText("SITECHECK FIELD INSPECTION REPORT", margin, y, titlePaint)
        y += 20f
        canvas.drawText(
            "Site: ${detail.inspection.siteName}  |  Date: $formattedDate",
            margin,
            y,
            subtitlePaint
        )
        y += 15f
        canvas.drawText(
            "Address: ${detail.inspection.siteAddress}",
            margin,
            y,
            subtitlePaint
        )
        y += 15f
        canvas.drawText(
            "Inspector: ${detail.inspection.inspectorName}  |  Sync Status: ${detail.inspection.syncStatus.name}",
            margin,
            y,
            subtitlePaint
        )
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 20f

        // Summary Row
        canvas.drawText("AUDIT SUMMARY", margin, y, sectionHeaderPaint)
        y += 18f
        canvas.drawText(
            "PASS: $passCount    |    FAIL: $failCount    |    N/A: $naCount    |    TOTAL ITEMS: ${detail.items.size}",
            margin,
            y,
            bodyBoldPaint
        )
        y += 22f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 20f

        // Checklist Items
        canvas.drawText("CHECKLIST FINDINGS", margin, y, sectionHeaderPaint)
        y += 20f

        for ((index, item) in detail.items.withIndex()) {
            val photoBitmap = item.photoFilePath?.let { loadScaledBitmap(it, maxSide = 220) }
            val photoHeight = if (photoBitmap != null) 120f else 0f
            val notesHeight = if (item.notes.isNotBlank()) 18f else 0f
            val rowBlockHeight = 36f + notesHeight + photoHeight

            ensureSpace(rowBlockHeight)

            val statusColor = when (item.status) {
                ChecklistItemStatus.PASS -> Color.parseColor("#16A34A")
                ChecklistItemStatus.FAIL -> Color.parseColor("#DC2626")
                ChecklistItemStatus.NA -> Color.parseColor("#475569")
            }
            val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = statusColor
                textSize = 10.5f
                isFakeBoldText = true
            }

            val itemTitleText = "${index + 1}. ${item.title}"
            val safeTitle = if (itemTitleText.length > 72) {
                itemTitleText.take(69) + "..."
            } else {
                itemTitleText
            }
            canvas.drawText(safeTitle, margin, y, bodyBoldPaint)
            canvas.drawText("[${item.status.name}]", pageWidth - margin - 54f, y, statusPaint)
            y += 16f

            if (item.notes.isNotBlank()) {
                val safeNotes = if (item.notes.length > 95) {
                    "Notes: ${item.notes.take(92)}..."
                } else {
                    "Notes: ${item.notes}"
                }
                canvas.drawText(safeNotes, margin + 8f, y, bodyPaint)
                y += 16f
            }

            if (photoBitmap != null) {
                val drawWidth = 150
                val drawHeight = 105
                val destRect = Rect(
                    (margin + 8f).toInt(),
                    y.toInt(),
                    (margin + 8f + drawWidth).toInt(),
                    (y + drawHeight).toInt()
                )
                canvas.drawBitmap(photoBitmap, null, destRect, null)
                photoBitmap.recycle()
                y += drawHeight + 10f
            }

            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 14f
        }

        // Inspector Sign-Off
        ensureSpace(140f)
        canvas.drawText("INSPECTOR SIGN-OFF", margin, y, sectionHeaderPaint)
        y += 16f
        canvas.drawText("Signed by: ${detail.inspection.inspectorName}", margin, y, bodyPaint)
        y += 14f

        val sigBitmap = detail.inspection.signatureFilePath?.let { loadScaledBitmap(it, maxSide = 400) }
        if (sigBitmap != null) {
            val sigRect = Rect(
                margin.toInt(),
                y.toInt(),
                (margin + 220f).toInt(),
                (y + 85f).toInt()
            )
            canvas.drawBitmap(sigBitmap, null, sigRect, null)
            sigBitmap.recycle()
            y += 95f
        } else {
            canvas.drawText("Signature on file: None captured", margin, y, bodyPaint)
            y += 24f
        }

        document.finishPage(page)

        val reportsDir = File(context.filesDir, "reports").apply {
            if (!exists()) mkdirs()
        }
        val pdfFile = File(
            reportsDir,
            "SiteCheck_Audit_${detail.inspection.id}_${System.currentTimeMillis()}.pdf"
        )
        FileOutputStream(pdfFile).use { out ->
            document.writeTo(out)
            out.flush()
        }
        document.close()

        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
    }

    private fun loadScaledBitmap(filePath: String, maxSide: Int): Bitmap? {
        val file = File(filePath)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sampleSize > maxSide * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null

        val ratio = minOf(
            maxSide.toFloat() / decoded.width.toFloat(),
            maxSide.toFloat() / decoded.height.toFloat()
        ).coerceAtMost(1f)

        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        return if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }
    }
}