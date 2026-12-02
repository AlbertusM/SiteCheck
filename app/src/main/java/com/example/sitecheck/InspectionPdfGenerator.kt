package com.sitecheck.app.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.sitecheck.app.data.local.ChecklistItemStatus
import com.sitecheck.app.data.local.DefectSeverity
import com.sitecheck.app.data.local.InspectionWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class InspectionPdfGenerator(
    private val context: Context
) {
    private val pageWidth = 595   // A4 width in points (72 dpi)
    private val pageHeight = 842  // A4 height in points (72 dpi)
    private val margin = 36f
    private val contentWidth = pageWidth - (margin * 2f)

    suspend fun generateReport(detail: InspectionWithItems): Uri = withContext(Dispatchers.IO) {
        val reportsDir = File(context.filesDir, "reports").apply {
            if (!exists()) mkdirs()
        }

        val safeSiteName = detail.inspection.siteName
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .ifBlank { "Inspection" }
        val fileName = "SiteCheck_Audit_${detail.inspection.id}_${safeSiteName}_${System.currentTimeMillis()}.pdf"
        val outFile = File(reportsDir, fileName)

        val pdfDocument = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 10.5f
        }
        val sectionHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val passPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#15803D")
            textSize = 10f
            isFakeBoldText = true
        }
        val failPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B91C1C")
            textSize = 10f
            isFakeBoldText = true
        }
        val naPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            isFakeBoldText = true
        }

        val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val formattedDate = dateFormatter.format(Date(detail.inspection.createdAtEpochMs))

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin + 14f

        fun startNewPage() {
            pdfDocument.finishPage(page)
            pageNumber += 1
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = margin + 14f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                startNewPage()
            }
        }

        // Report Header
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

        val gpsText = if (detail.inspection.latitude != null && detail.inspection.longitude != null) {
            String.format(
                Locale.US,
                "GPS: %.5f, %.5f",
                detail.inspection.latitude,
                detail.inspection.longitude
            )
        } else {
            "GPS: Not recorded"
        }
        canvas.drawText(
            "Lead Inspector: ${detail.inspection.inspectorName}  |  $gpsText",
            margin,
            y,
            subtitlePaint
        )
        y += 15f

        val managerName = detail.inspection.siteManagerName.ifBlank { "Unassigned" }
        val managerContact = if (detail.inspection.siteManagerContact.isNotBlank()) {
            " (${detail.inspection.siteManagerContact})"
        } else {
            ""
        }
        canvas.drawText(
            "Site Manager: $managerName$managerContact  |  Sync: ${detail.inspection.syncStatus.name}",
            margin,
            y,
            subtitlePaint
        )
        y += 14f

        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 16f

        // Summary Counts
        val passCount = detail.items.count { it.status == ChecklistItemStatus.PASS }
        val failCount = detail.items.count { it.status == ChecklistItemStatus.FAIL }
        val naCount = detail.items.count { it.status == ChecklistItemStatus.NA }
        val criticalCount = detail.items.count {
            it.status == ChecklistItemStatus.FAIL && it.severity == DefectSeverity.CRITICAL
        }

        canvas.drawText(
            "Summary — PASS: $passCount   |   FAIL: $failCount (Critical: $criticalCount)   |   N/A: $naCount   |   Total Items: ${detail.items.size}",
            margin,
            y,
            sectionHeaderPaint
        )
        y += 20f

        // Checklist Items
        detail.items.forEachIndexed { index, item ->
            val lines = wrapText("${index + 1}. ${item.title}", bodyPaint, contentWidth - 110f)
            val noteLines = if (item.notes.isNotBlank()) {
                wrapText("Notes: ${item.notes}", notePaint, contentWidth - 110f)
            } else {
                emptyList()
            }

            val remediationMeta = if (item.status == ChecklistItemStatus.FAIL) {
                val dueStr = item.dueDateEpochMs(detail.inspection.createdAtEpochMs)?.let { dueMs ->
                    " | Due: ${dateFormatter.format(Date(dueMs))}"
                } ?: ""
                val assigneeStr = if (item.assigneeName.isNotBlank()) {
                    " | Assignee: ${item.assigneeName}"
                } else {
                    ""
                }
                "Severity: ${item.severity.name}$dueStr$assigneeStr"
            } else {
                null
            }
            val remediationLines = remediationMeta?.let {
                wrapText(it, failPaint, contentWidth - 110f)
            } ?: emptyList()

            val hasPhoto = !item.photoFilePath.isNullOrBlank() && File(item.photoFilePath).exists()
            val textBlockHeight = 16f +
                    (lines.size * 13f) +
                    (remediationLines.size * 13f) +
                    (noteLines.size * 12.5f) +
                    10f
            val photoBlockHeight = if (hasPhoto) 68f else 0f
            val rowHeight = max(textBlockHeight, photoBlockHeight) + 8f

            ensureSpace(rowHeight + 8f)

            val boxRect = RectF(margin, y - 8f, pageWidth - margin, y + rowHeight - 8f)
            canvas.drawRoundRect(boxRect, 6f, 6f, cardFillPaint)
            canvas.drawRoundRect(boxRect, 6f, 6f, cardBorderPaint)

            var itemY = y + 4f
            val statusPaint = when (item.status) {
                ChecklistItemStatus.PASS -> passPaint
                ChecklistItemStatus.FAIL -> failPaint
                ChecklistItemStatus.NA -> naPaint
            }
            canvas.drawText(item.status.name, margin + 10f, itemY, statusPaint)
            itemY += 14f

            for (line in lines) {
                canvas.drawText(line, margin + 10f, itemY, bodyPaint)
                itemY += 13f
            }

            for (rLine in remediationLines) {
                canvas.drawText(rLine, margin + 10f, itemY, failPaint)
                itemY += 13f
            }

            for (nLine in noteLines) {
                canvas.drawText(nLine, margin + 10f, itemY, notePaint)
                itemY += 12.5f
            }

            if (hasPhoto && item.photoFilePath != null) {
                val thumb = decodeSampledBitmap(item.photoFilePath, reqWidth = 180, reqHeight = 140)
                if (thumb != null) {
                    val destRect = RectF(
                        pageWidth - margin - 76f,
                        y - 2f,
                        pageWidth - margin - 10f,
                        y + 54f
                    )
                    drawBitmapFit(canvas, thumb, destRect)
                    thumb.recycle()
                }
            }

            y += rowHeight + 6f
        }

        // Site Manager Remarks
        if (detail.inspection.managerRemarks.isNotBlank()) {
            val remarkLines = wrapText(
                detail.inspection.managerRemarks,
                notePaint,
                contentWidth - 20f
            )
            val blockHeight = 28f + (remarkLines.size * 12.5f)
            ensureSpace(blockHeight + 10f)

            canvas.drawText("Site Manager Remarks", margin, y + 6f, sectionHeaderPaint)
            y += 20f
            for (rLine in remarkLines) {
                canvas.drawText(rLine, margin, y, notePaint)
                y += 12.5f
            }
            y += 10f
        }

        // Sign-Off Section (Lead Inspector + Site Manager)
        val signatureBoxHeight = 96f
        ensureSpace(signatureBoxHeight + 16f)

        canvas.drawText("Sign-Off & Acknowledgement", margin, y + 6f, sectionHeaderPaint)
        y += 16f

        val halfWidth = (contentWidth - 14f) / 2f
        val leftBox = RectF(margin, y, margin + halfWidth, y + signatureBoxHeight)
        val rightBox = RectF(margin + halfWidth + 14f, y, pageWidth - margin, y + signatureBoxHeight)

        canvas.drawRoundRect(leftBox, 6f, 6f, cardFillPaint)
        canvas.drawRoundRect(leftBox, 6f, 6f, cardBorderPaint)
        canvas.drawRoundRect(rightBox, 6f, 6f, cardFillPaint)
        canvas.drawRoundRect(rightBox, 6f, 6f, cardBorderPaint)

        canvas.drawText("Lead Inspector: ${detail.inspection.inspectorName}", leftBox.left + 8f, leftBox.top + 14f, notePaint)
        drawSignatureIntoBox(
            canvas = canvas,
            path = detail.inspection.signatureFilePath,
            box = RectF(leftBox.left + 8f, leftBox.top + 20f, leftBox.right - 8f, leftBox.bottom - 8f),
            fallbackLabel = "No inspector signature",
            notePaint = notePaint
        )

        canvas.drawText("Site Manager: $managerName", rightBox.left + 8f, rightBox.top + 14f, notePaint)
        drawSignatureIntoBox(
            canvas = canvas,
            path = detail.inspection.managerSignatureFilePath,
            box = RectF(rightBox.left + 8f, rightBox.top + 20f, rightBox.right - 8f, rightBox.bottom - 8f),
            fallbackLabel = "No manager signature",
            notePaint = notePaint
        )

        pdfDocument.finishPage(page)

        FileOutputStream(outFile).use { stream ->
            pdfDocument.writeTo(stream)
        }
        pdfDocument.close()

        val authority = "${context.packageName}.fileprovider"
        FileProvider.getUriForFile(context, authority, outFile)
    }

    private fun drawSignatureIntoBox(
        canvas: Canvas,
        path: String?,
        box: RectF,
        fallbackLabel: String,
        notePaint: Paint
    ) {
        if (!path.isNullOrBlank() && File(path).exists()) {
            val bmp = decodeSampledBitmap(path, reqWidth = 300, reqHeight = 120)
            if (bmp != null) {
                drawBitmapFit(canvas, bmp, box)
                bmp.recycle()
                return
            }
        }
        canvas.drawText(fallbackLabel, box.left + 4f, box.centerY(), notePaint)
    }

    private fun drawBitmapFit(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val scale = min(target.width() / bitmap.width, target.height() / bitmap.height)
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val left = target.left + (target.width() - drawW) / 2f
        val top = target.top + (target.height() - drawH) / 2f
        val dest = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(bitmap, null, dest, null)
    }

    private fun decodeSampledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        var inSampleSize = 1
        while (options.outHeight / inSampleSize > reqHeight || options.outWidth / inSampleSize > reqWidth) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = max(1, inSampleSize)
        }
        return BitmapFactory.decodeFile(path, decodeOptions)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (word in words) {
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                }
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
        }
        return lines
    }
}