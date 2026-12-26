package com.example.report.data.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.report.R
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.WorkType
import com.example.report.data.repository.MaintenanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class PdfService(private val context: Context) {

    private val pageW = 595
    private val pageH = 842
    private val margin = 28f
    private val contentW = pageW - margin * 2f
    private val footerReserve = 34f

    private val colorPrimary = Color.parseColor("#1E3A5F")
    private val colorAccent = Color.parseColor("#D97706")
    private val colorGold = Color.parseColor("#FCD34D")
    private val colorSlate = Color.parseColor("#F1F5F9")
    private val colorBorder = Color.parseColor("#CBD5E1")
    private val colorMuted = Color.parseColor("#64748B")
    private val colorText = Color.parseColor("#0F172A")
    private val colorSubLight = Color.parseColor("#E2E8F0")

    private val regularTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.cairo_regular) ?: Typeface.DEFAULT
    }
    private val boldTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.cairo_bold) ?: Typeface.DEFAULT_BOLD
    }
    private val logoBitmap: Bitmap? by lazy {
        BitmapFactory.decodeResource(context.resources, R.drawable.report_logo)
    }

    private fun textPaint(size: Float, color: Int = colorText, bold: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) boldTypeface else regularTypeface
        }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int, width: Float = 0.8f): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
    }

    private fun staticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): StaticLayout {
        val safeW = width.coerceAtLeast(1)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(align)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setLineSpacing(1.5f, 1.05f)
            .setIncludePad(false)
            .build()
    }

    private inner class PageBuilder(private val doc: PdfDocument) {
        val finishedPages = mutableListOf<PdfDocument.Page>()
        var pageNumber = 0
        lateinit var page: PdfDocument.Page
        lateinit var canvas: Canvas
        var y = margin

        init {
            newPage()
        }

        fun newPage() {
            if (pageNumber > 0) {
                doc.finishPage(page)
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
            page = doc.startPage(info)
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageH - margin - footerReserve) {
                drawFooter(pageNumber)
                newPage()
            }
        }

        fun drawFooter(num: Int) {
            val fy = pageH - margin - 14f
            canvas.drawLine(margin, fy, pageW - margin, fy, strokePaint(colorBorder, 0.7f))
            val leftPaint = textPaint(7.5f, colorMuted)
            val rightPaint = textPaint(7.5f, colorMuted, bold = true)
            canvas.drawText(
                "National Cement Company (NCC) — Electrical Maintenance • ${MaintenanceRepository.nowShort()}",
                margin,
                fy + 11f,
                leftPaint,
            )
            val pageText = "Page $num"
            val tw = rightPaint.measureText(pageText)
            canvas.drawText(pageText, pageW - margin - tw, fy + 11f, rightPaint)
        }

        fun finish() {
            drawFooter(pageNumber)
            doc.finishPage(page)
        }
    }

    private fun drawHeader(pb: PageBuilder, title: String, subtitle: String, badgeText: String) {
        val boxH = 68f
        val rect = RectF(margin, pb.y, pageW - margin, pb.y + boxH)
        pb.canvas.drawRoundRect(rect, 8f, 8f, fillPaint(colorPrimary))

        var textX = margin + 12f
        logoBitmap?.let { bmp ->
            val logoBox = RectF(margin + 10f, pb.y + 9f, margin + 60f, pb.y + 59f)
            pb.canvas.drawRoundRect(logoBox, 6f, 6f, fillPaint(Color.WHITE))
            val dst = Rect(
                (logoBox.left + 3f).toInt(),
                (logoBox.top + 3f).toInt(),
                (logoBox.right - 3f).toInt(),
                (logoBox.bottom - 3f).toInt(),
            )
            pb.canvas.drawBitmap(bmp, null, dst, null)
            textX = margin + 70f
        }

        val badgePaint = textPaint(9f, Color.WHITE, bold = true)
        val badgeW = badgePaint.measureText(badgeText) + 18f
        val badgeRect = RectF(pageW - margin - 10f - badgeW, pb.y + 20f, pageW - margin - 10f, pb.y + 44f)
        pb.canvas.drawRoundRect(badgeRect, 6f, 6f, fillPaint(colorAccent))
        pb.canvas.drawText(badgeText, badgeRect.left + 9f, badgeRect.top + 15.5f, badgePaint)

        pb.canvas.drawText("REPORT   •   الشركة الوطنية للأسمنت", textX, pb.y + 21f, textPaint(8.5f, colorGold, bold = true))
        pb.canvas.drawText(title, textX, pb.y + 40f, textPaint(14.5f, Color.WHITE, bold = true))
        val subAvailW = (badgeRect.left - textX - 8f).toInt().coerceAtLeast(100)
        val subLayout = staticLayout(subtitle, textPaint(8.5f, colorSubLight), subAvailW)
        pb.canvas.save()
        pb.canvas.translate(textX, pb.y + 45f)
        subLayout.draw(pb.canvas)
        pb.canvas.restore()

        pb.y += boxH + 12f
    }

    private fun drawSpecWrap(pb: PageBuilder, pairs: List<Pair<String, String>>) {
        val visible = pairs.filter { it.second.isNotBlank() }
        if (visible.isEmpty()) return
        val cols = 3
        val cellW = (contentW - 20f) / cols
        val rows = (visible.size + cols - 1) / cols
        val boxH = rows * 26f + 14f
        pb.ensureSpace(boxH + 8f)
        val rect = RectF(margin, pb.y, pageW - margin, pb.y + boxH)
        pb.canvas.drawRoundRect(rect, 6f, 6f, fillPaint(colorSlate))
        pb.canvas.drawRoundRect(rect, 6f, 6f, strokePaint(colorBorder, 0.7f))

        visible.forEachIndexed { idx, (label, value) ->
            val r = idx / cols
            val c = idx % cols
            val x = margin + 10f + c * cellW
            val yy = pb.y + 15f + r * 26f
            pb.canvas.drawText(label.uppercase(Locale.ROOT), x, yy, textPaint(6.5f, colorMuted, bold = true))
            val clipped = if (value.length > 28) value.take(27) + "…" else value
            pb.canvas.drawText(clipped, x, yy + 11f, textPaint(8.5f, colorText, bold = true))
        }
        pb.y += boxH + 10f
    }

    private fun drawReportCard(pb: PageBuilder, r: MaintenanceReport, showDate: Boolean = false) {
        val detailsLayout = staticLayout(
            r.workDetails.ifBlank { "-" },
            textPaint(9f, colorText),
            (contentW - 34f).toInt(),
        )
        val hasSerial = r.motorSerialNumber.isNotBlank()
        val hasSpare = r.spareParts.isNotEmpty()
        val hasAttach = r.attachments.isNotEmpty()
        val techLines = ((r.technicians.size + 1) / 2).coerceAtLeast(1)

        var estH = 30f + detailsLayout.height + 52f + techLines * 18f
        if (hasSerial) estH += 14f
        if (hasSpare) estH += 22f
        if (hasAttach) estH += 16f + r.attachments.size * 10f

        pb.ensureSpace(estH.coerceAtMost(pageH - margin * 2f - footerReserve - 20f))

        val startY = pb.y
        val cardLeft = margin
        val cardRight = pageW - margin

        // Header bar
        val headerH = 24f
        pb.canvas.drawRoundRect(RectF(cardLeft, startY, cardRight, startY + headerH), 5f, 5f, fillPaint(colorSlate))
        val seqText = if (showDate) "${r.reportDate} (#${r.dailySeq})" else "Report #${r.dailySeq}"
        val seqPaint = textPaint(8f, Color.WHITE, bold = true)
        val seqW = seqPaint.measureText(seqText) + 12f
        pb.canvas.drawRoundRect(RectF(cardLeft + 8f, startY + 5f, cardLeft + 8f + seqW, startY + 19f), 4f, 4f, fillPaint(colorPrimary))
        pb.canvas.drawText(seqText, cardLeft + 14f, startY + 15f, seqPaint)

        val wtText = r.workType.labelEn
        val wtPaint = textPaint(7.2f, Color.WHITE, bold = true)
        val wtW = wtPaint.measureText(wtText) + 12f
        pb.canvas.drawRoundRect(RectF(cardRight - 8f - wtW, startY + 5f, cardRight - 8f, startY + 19f), 4f, 4f, fillPaint(r.workType.colorHex.toInt()))
        pb.canvas.drawText(wtText, cardRight - 14f - wtW + 12f, startY + 15f, wtPaint)

        val titleStr = "${r.equipmentTag} — ${r.equipmentName}"
        val titleMax = (cardRight - wtW - 22f) - (cardLeft + seqW + 16f)
        val titleShown = ellipsize(titleStr, textPaint(9f, colorText, bold = true), titleMax)
        pb.canvas.drawText(titleShown, cardLeft + seqW + 16f, startY + 15.5f, textPaint(9f, colorText, bold = true))

        var curY = startY + headerH + 10f
        pb.canvas.drawText("WORK DETAILS:", cardLeft + 10f, curY + 6f, textPaint(7.2f, colorMuted, bold = true))
        val arW = textPaint(7.2f, colorMuted).measureText(r.workType.labelAr)
        pb.canvas.drawText(r.workType.labelAr, cardRight - 10f - arW, curY + 6f, textPaint(7.2f, colorMuted))
        curY += 12f

        if (hasSerial) {
            pb.canvas.drawText("Motor Serial Number: ${r.motorSerialNumber}", cardLeft + 10f, curY + 7f, textPaint(7.8f, colorMuted, bold = true))
            curY += 13f
        }

        val detailBoxH = detailsLayout.height + 12f
        pb.canvas.drawRoundRect(RectF(cardLeft + 10f, curY, cardRight - 10f, curY + detailBoxH), 4f, 4f, fillPaint(Color.WHITE))
        pb.canvas.drawRoundRect(RectF(cardLeft + 10f, curY, cardRight - 10f, curY + detailBoxH), 4f, 4f, strokePaint(Color.parseColor("#E2E8F0"), 0.6f))
        pb.canvas.save()
        pb.canvas.translate(cardLeft + 17f, curY + 6f)
        detailsLayout.draw(pb.canvas)
        pb.canvas.restore()
        curY += detailBoxH + 8f

        if (hasSpare) {
            val sp = r.spareParts.mapIndexed { i, v -> "${i + 1}. $v" }.joinToString("  •  ")
            val spLayout = staticLayout("SPARE PARTS USED: $sp", textPaint(7.8f, colorText), (contentW - 20f).toInt())
            pb.canvas.save()
            pb.canvas.translate(cardLeft + 10f, curY)
            spLayout.draw(pb.canvas)
            pb.canvas.restore()
            curY += spLayout.height + 6f
        }

        val comp = "Compliance: Safety ${r.safetyCompliance}%  |  Supervisor instructions ${r.instructionCompliance}%  |  Housekeeping ${r.housekeepingCompliance}%"
        pb.canvas.drawText(comp, cardLeft + 10f, curY + 7f, textPaint(7.3f, colorPrimary, bold = true))
        curY += 13f

        if (hasAttach) {
            pb.canvas.drawText("ATTACHMENTS (${r.attachments.size}):", cardLeft + 10f, curY + 7f, textPaint(7.2f, colorMuted, bold = true))
            curY += 11f
            r.attachments.forEach { path ->
                pb.canvas.drawText("• ${File(path).name}", cardLeft + 14f, curY + 6f, textPaint(7.3f, colorText))
                curY += 9.5f
            }
            curY += 3f
        }

        pb.canvas.drawText("SIGNED BY MAINTENANCE STAFF (${r.technicians.size}):", cardLeft + 10f, curY + 7f, textPaint(7.2f, colorMuted, bold = true))
        curY += 12f

        if (r.technicians.isEmpty()) {
            pb.canvas.drawText("No staff recorded.", cardLeft + 10f, curY + 7f, textPaint(8f, colorMuted))
            curY += 14f
        } else {
            val colW = (contentW - 26f) / 2f
            r.technicians.forEachIndexed { idx, t ->
                val col = idx % 2
                val x = cardLeft + 10f + col * (colW + 6f)
                val boxY = curY
                val label = "[${t.codeNo}] ${t.name} | S:${t.safetyCompliance}% I:${t.instructionCompliance}% H:${t.housekeepingCompliance}%"
                pb.canvas.drawRoundRect(RectF(x, boxY, x + colW, boxY + 15f), 3f, 3f, fillPaint(Color.parseColor("#F8FAFC")))
                pb.canvas.drawRoundRect(RectF(x, boxY, x + colW, boxY + 15f), 3f, 3f, strokePaint(colorBorder, 0.5f))
                pb.canvas.drawText(ellipsize(label, textPaint(7f, colorText), colW - 8f), x + 4f, boxY + 10.5f, textPaint(7f, colorText))
                if (col == 1 || idx == r.technicians.lastIndex) curY += 18f
            }
        }

        val endY = curY + 6f
        pb.canvas.drawRoundRect(RectF(cardLeft, startY, cardRight, endY), 5f, 5f, strokePaint(colorBorder, 0.8f))
        pb.y = endY + 9f

        // Embed image attachments cleanly on subsequent space if any
        r.attachments.forEach { path ->
            val lower = path.lowercase(Locale.ROOT)
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")) {
                val f = File(path)
                if (f.exists()) {
                    val bmp = decodeScaledBitmap(f, 480, 260)
                    if (bmp != null) {
                        val drawH = 120f
                        val drawW = (bmp.width.toFloat() / bmp.height.toFloat()) * drawH
                        pb.ensureSpace(drawH + 10f)
                        val clampedW = drawW.coerceAtMost(contentW - 20f)
                        val dst = RectF(margin + 10f, pb.y, margin + 10f + clampedW, pb.y + drawH)
                        pb.canvas.drawBitmap(bmp, null, dst, null)
                        bmp.recycle()
                        pb.y += drawH + 8f
                    }
                }
            }
        }
    }

    private fun drawSignatures(pb: PageBuilder, leftLabel: String, rightLabel: String) {
        pb.ensureSpace(50f)
        pb.y += 18f
        val half = (contentW - 36f) / 2f
        val lX1 = margin; val lX2 = margin + half
        val rX1 = lX2 + 36f; val rX2 = pageW - margin
        pb.canvas.drawLine(lX1, pb.y, lX2, pb.y, strokePaint(colorMuted, 0.7f))
        pb.canvas.drawLine(rX1, pb.y, rX2, pb.y, strokePaint(colorMuted, 0.7f))
        val p = textPaint(8f, colorMuted)
        pb.canvas.drawText(leftLabel, lX1 + (half - p.measureText(leftLabel)) / 2f, pb.y + 12f, p)
        pb.canvas.drawText(rightLabel, rX1 + (half - p.measureText(rightLabel)) / 2f, pb.y + 12f, p)
        pb.y += 22f
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    private fun decodeScaledBitmap(file: File, maxW: Int, maxH: Int): Bitmap? = try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var sample = 1
        while (opts.outWidth / sample > maxW * 2 || opts.outHeight / sample > maxH * 2) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (_: Exception) {
        null
    }

    private fun writeDoc(doc: PdfDocument, fileName: String): File {
        val safe = fileName.replace(Regex("[^A-Za-z0-9_\\-.]"), "_")
        val outFile = File(context.cacheDir, safe)
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    suspend fun generateDailyReportPdf(date: String, reports: List<MaintenanceReport>): File =
        withContext(Dispatchers.IO) {
            val doc = PdfDocument()
            val pb = PageBuilder(doc)
            drawHeader(pb, "Daily Maintenance Report", "Date: $date   •   Archived Entries: ${reports.size}", date)
            if (reports.isEmpty()) {
                pb.canvas.drawText("No maintenance reports recorded on $date.", margin + 12f, pb.y + 24f, textPaint(10f, colorMuted))
                pb.y += 40f
            } else {
                reports.forEach { drawReportCard(pb, it) }
            }
            drawSignatures(pb, "Prepared By (Shift In-charge)", "Section Head (Electrical)")
            pb.finish()
            writeDoc(doc, "Daily_Maintenance_$date.pdf")
        }

    suspend fun generateEquipmentHistoryPdf(
        equipment: EquipmentItem,
        reports: List<MaintenanceReport>,
        filterWorkType: WorkType? = null,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val sub = "${equipment.tag} — ${equipment.description}" +
            (if (filterWorkType != null) " • Filter: ${filterWorkType.labelEn}" else "")
        drawHeader(pb, "Equipment Maintenance History", sub, "${reports.size} Records")
        drawSpecWrap(
            pb,
            listOf(
                "Tag No." to equipment.tag,
                "Equipment" to equipment.description,
                "Power" to if (equipment.kw.isNotBlank()) "${equipment.kw} kW" else "",
                "Voltage" to if (equipment.voltage.isNotBlank()) "${equipment.voltage} V" else "",
                "Current" to if (equipment.amps.isNotBlank()) "${equipment.amps} A" else "",
                "RPM" to equipment.rpm,
                "Frame" to equipment.frame,
                "Make" to equipment.make,
                "DE Bearing" to equipment.bearingDe,
                "NDE Bearing" to equipment.bearingNde,
            ),
        )
        if (reports.isEmpty()) {
            pb.canvas.drawText("No maintenance reports found for ${equipment.tag}.", margin + 12f, pb.y + 24f, textPaint(10f, colorMuted))
            pb.y += 40f
        } else {
            reports.forEach { drawReportCard(pb, it, showDate = true) }
        }
        pb.finish()
        writeDoc(doc, "Equipment_History_${equipment.tag}.pdf")
    }

    suspend fun generateEmployeeEvaluationPdf(
        employee: Employee,
        reports: List<MaintenanceReport>,
        allEmployeeReports: List<MaintenanceReport>,
        periodLabel: String,
        filterWorkType: WorkType? = null,
        evaluation: EmployeeEvaluation? = null,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val sub = "${employee.name} • Code: ${employee.codeNo}" +
            (if (employee.sapNo.isNotBlank()) " • SAP: ${employee.sapNo}" else "")
        drawHeader(pb, "Employee Performance Evaluation", sub, "${allEmployeeReports.size} Jobs")
        drawSpecWrap(
            pb,
            listOf(
                "Employee Name" to employee.name,
                "Code No." to employee.codeNo,
                "SAP No." to employee.sapNo,
                "Job Title" to employee.jobTitle,
                "Area / Shift" to employee.area,
                "Period" to periodLabel,
                "Rating" to if (evaluation != null && evaluation.score > 0) "${evaluation.score} / 5" else "Not Rated",
                "Filtered Type" to (filterWorkType?.labelEn ?: "All"),
            ),
        )
        if (evaluation != null && evaluation.notes.isNotBlank()) {
            val nl = staticLayout(evaluation.notes, textPaint(8.8f, colorText), (contentW - 20f).toInt())
            pb.ensureSpace(nl.height + 28f)
            pb.canvas.drawRoundRect(RectF(margin, pb.y, pageW - margin, pb.y + nl.height + 22f), 5f, 5f, strokePaint(colorAccent, 1f))
            pb.canvas.drawText("SUPERVISOR EVALUATION NOTES", margin + 8f, pb.y + 11f, textPaint(7.5f, colorAccent, bold = true))
            pb.canvas.save()
            pb.canvas.translate(margin + 10f, pb.y + 16f)
            nl.draw(pb.canvas)
            pb.canvas.restore()
            pb.y += nl.height + 30f
        }

        // Breakdown Table
        pb.ensureSpace(200f)
        pb.canvas.drawText("WORK TYPE BREAKDOWN ($periodLabel)", margin, pb.y + 9f, textPaint(8.8f, colorPrimary, bold = true))
        pb.y += 14f
        val counts = WorkType.entries.associateWith { wt -> allEmployeeReports.count { it.workType == wt } }
        val total = allEmployeeReports.size
        val rowH = 16f
        val c1 = contentW * 0.44f; val c2 = contentW * 0.34f; val c3 = contentW * 0.11f; val c4 = contentW * 0.11f

        // Header
        pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
        pb.canvas.drawText("Work Type (English)", margin + 6f, pb.y + 11f, textPaint(7.5f, Color.WHITE, bold = true))
        pb.canvas.drawText("Category", margin + c1 + 6f, pb.y + 11f, textPaint(7.5f, Color.WHITE, bold = true))
        pb.canvas.drawText("Count", margin + c1 + c2 + 6f, pb.y + 11f, textPaint(7.5f, Color.WHITE, bold = true))
        pb.canvas.drawText("Share", margin + c1 + c2 + c3 + 6f, pb.y + 11f, textPaint(7.5f, Color.WHITE, bold = true))
        pb.y += rowH

        WorkType.entries.forEach { wt ->
            val cnt = counts[wt] ?: 0
            val pct = if (total == 0) 0 else (cnt * 100 / total)
            pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
            pb.canvas.drawText(wt.labelEn, margin + 6f, pb.y + 11f, textPaint(7.5f, colorText))
            pb.canvas.drawText(wt.labelAr, margin + c1 + 6f, pb.y + 11f, textPaint(7.5f, colorText))
            pb.canvas.drawText("$cnt", margin + c1 + c2 + 12f, pb.y + 11f, textPaint(7.5f, colorText, bold = true))
            pb.canvas.drawText("$pct%", margin + c1 + c2 + c3 + 8f, pb.y + 11f, textPaint(7.5f, colorText))
            pb.y += rowH
        }
        pb.y += 14f

        pb.canvas.drawText("PARTICIPATED MAINTENANCE REPORTS (${reports.size})", margin, pb.y + 9f, textPaint(8.8f, colorPrimary, bold = true))
        pb.y += 14f
        if (reports.isEmpty()) {
            pb.canvas.drawText("No reports match the selected filters.", margin + 8f, pb.y + 14f, textPaint(9f, colorMuted))
            pb.y += 28f
        } else {
            reports.forEach { drawReportCard(pb, it, showDate = true) }
        }
        drawSignatures(pb, "Employee Acknowledgement", "Section Head / Evaluator")
        pb.finish()
        writeDoc(doc, "Evaluation_${employee.codeNo}_${employee.name}.pdf")
    }

    suspend fun generateAttendancePdf(
        employee: Employee,
        rows: List<AttendanceRecord>,
        fromDate: String,
        toDate: String,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        drawHeader(
            pb,
            "Employee Attendance Register",
            "${employee.name} • Code ${employee.codeNo} • $fromDate to $toDate",
            "${rows.size} records",
        )
        val counts = rows.groupingBy { it.status }.eachCount()
        if (counts.isNotEmpty()) {
            drawSpecWrap(pb, counts.entries.map { it.key to "${it.value}" })
        }
        val rowH = 18f
        val c1 = contentW * 0.25f; val c2 = contentW * 0.30f
        pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
        pb.canvas.drawText("Date", margin + 6f, pb.y + 12f, textPaint(8f, Color.WHITE, bold = true))
        pb.canvas.drawText("Attendance Status", margin + c1 + 6f, pb.y + 12f, textPaint(8f, Color.WHITE, bold = true))
        pb.canvas.drawText("Shift / Notes", margin + c1 + c2 + 6f, pb.y + 12f, textPaint(8f, Color.WHITE, bold = true))
        pb.y += rowH

        if (rows.isEmpty()) {
            pb.canvas.drawText("No attendance records in this cycle.", margin + 8f, pb.y + 16f, textPaint(9f, colorMuted))
            pb.y += 28f
        } else {
            rows.forEach { r ->
                pb.ensureSpace(rowH + 4f)
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.5f))
                pb.canvas.drawText(r.attendanceDate, margin + 6f, pb.y + 12f, textPaint(7.8f, colorText))
                pb.canvas.drawText(r.status, margin + c1 + 6f, pb.y + 12f, textPaint(7.8f, colorText, bold = true))
                val extra = listOf(
                    if (r.shiftFrom.isNotBlank() || r.shiftTo.isNotBlank()) "${r.shiftFrom} → ${r.shiftTo}" else "",
                    r.notes,
                ).filter { it.isNotBlank() }.joinToString(" • ")
                pb.canvas.drawText(ellipsize(extra, textPaint(7.6f, colorText), contentW - c1 - c2 - 12f), margin + c1 + c2 + 6f, pb.y + 12f, textPaint(7.6f, colorText))
                pb.y += rowH
            }
        }
        drawSignatures(pb, "Employee Signature", "Supervisor Signature")
        pb.finish()
        writeDoc(doc, "Attendance_${employee.codeNo}_${fromDate}_$toDate.pdf")
    }

    // ---------- Sharing Helpers ----------
    private fun uriForFile(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.maintfileprovider", file)

    private fun isInstalled(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
        true
    } catch (_: Exception) {
        false
    }

    fun sharePdfToWhatsApp(file: File, message: String = ""): Boolean {
        val targetPkg = when {
            isInstalled("com.whatsapp") -> "com.whatsapp"
            isInstalled("com.whatsapp.w4b") -> "com.whatsapp.w4b"
            else -> {
                shareFileGeneric(file, "application/pdf", message, "Share PDF")
                return false
            }
        }
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                setPackage(targetPkg)
                putExtra(Intent.EXTRA_STREAM, uriForFile(file))
                if (message.isNotBlank()) putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            shareFileGeneric(file, "application/pdf", message, "Share PDF")
            false
        }
    }

    fun shareFileGeneric(file: File, mimeType: String, message: String = "", subject: String = "") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uriForFile(file))
            if (message.isNotBlank()) putExtra(Intent.EXTRA_TEXT, message)
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject.ifBlank { "Share File" }).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openPdf(file: File): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriForFile(file), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Open PDF Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }
}
