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
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.InsulationReading
import com.example.report.data.model.InsulationTestRecord
import com.example.report.data.model.LubricationRecord
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.MotorMapRecord
import com.example.report.data.model.ScheduledTask
import com.example.report.data.model.ShiftCycle
import com.example.report.data.model.ThermalInspection
import com.example.report.data.model.ThermalStatus
import com.example.report.data.model.VibrationRecord
import com.example.report.data.model.VibrationThresholds
import com.example.report.data.model.VibrationZone
import com.example.report.data.model.WorkCategory
import com.example.report.data.model.WorkType
import com.example.report.data.repository.MaintenanceRepository
import java.text.SimpleDateFormat
import java.util.Date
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
        val hasExtraEq = r.additionalEquipment.isNotEmpty()
        val notesLayout = if (r.notes.isNotBlank()) {
            staticLayout("ملاحظات / Notes: ${r.notes}", textPaint(8f, colorText), (contentW - 34f).toInt())
        } else null
        val hasSpare = r.spareParts.isNotEmpty()
        val hasAttach = r.attachments.isNotEmpty()
        val techLines = ((r.technicians.size + 1) / 2).coerceAtLeast(1)

        var estH = 30f + detailsLayout.height + 44f + techLines * 22f
        if (hasSerial) estH += 14f
        if (hasExtraEq) estH += 16f
        if (notesLayout != null) estH += notesLayout.height + 16f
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

        val titleStr = when {
            r.equipmentTag.isNotBlank() && r.equipmentName.isNotBlank() && r.equipmentName != r.equipmentTag ->
                "${r.equipmentTag} — ${r.equipmentName}"
            r.equipmentTag.isNotBlank() -> r.equipmentTag
            r.equipmentName.isNotBlank() -> r.equipmentName
            else -> "General Work • عمل عام (بدون معدة)"
        }
        val titleMax = (cardRight - wtW - 22f) - (cardLeft + seqW + 16f)
        val titleShown = ellipsize(titleStr, textPaint(9f, colorText, bold = true), titleMax)
        pb.canvas.drawText(titleShown, cardLeft + seqW + 16f, startY + 15.5f, textPaint(9f, colorText, bold = true))

        var curY = startY + headerH + 10f

        if (hasExtraEq) {
            val extraStr = r.additionalEquipment.joinToString("  •  ") {
                if (it.name.isNotBlank() && it.name != it.tag) "${it.tag} (${it.name})" else it.tag
            }
            val eqLayout = staticLayout("Additional Equipment / معدات إضافية: $extraStr", textPaint(7.5f, colorPrimary, bold = true), (contentW - 22f).toInt())
            pb.canvas.save()
            pb.canvas.translate(cardLeft + 10f, curY)
            eqLayout.draw(pb.canvas)
            pb.canvas.restore()
            curY += eqLayout.height + 6f
        }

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

        if (notesLayout != null) {
            val nbH = notesLayout.height + 10f
            pb.canvas.drawRoundRect(RectF(cardLeft + 10f, curY, cardRight - 10f, curY + nbH), 4f, 4f, fillPaint(Color.parseColor("#FFFBEB")))
            pb.canvas.drawRoundRect(RectF(cardLeft + 10f, curY, cardRight - 10f, curY + nbH), 4f, 4f, strokePaint(Color.parseColor("#FDE68A"), 0.6f))
            pb.canvas.save()
            pb.canvas.translate(cardLeft + 16f, curY + 5f)
            notesLayout.draw(pb.canvas)
            pb.canvas.restore()
            curY += nbH + 8f
        }

        if (hasSpare) {
            val sp = r.spareParts.mapIndexed { i, v -> "${i + 1}. $v" }.joinToString("  •  ")
            val spLayout = staticLayout("SPARE PARTS USED: $sp", textPaint(7.8f, colorText), (contentW - 20f).toInt())
            pb.canvas.save()
            pb.canvas.translate(cardLeft + 10f, curY)
            spLayout.draw(pb.canvas)
            pb.canvas.restore()
            curY += spLayout.height + 6f
        }

        if (hasAttach) {
            pb.canvas.drawText("ATTACHMENTS (${r.attachments.size}):", cardLeft + 10f, curY + 7f, textPaint(7.2f, colorMuted, bold = true))
            curY += 11f
            r.attachments.forEach { path ->
                pb.canvas.drawText("• ${File(path).name}", cardLeft + 14f, curY + 6f, textPaint(7.3f, colorText))
                curY += 9.5f
            }
            curY += 3f
        }

        pb.canvas.drawText("ASSIGNED TEAM  •  القائمين على العمل (${r.technicians.size}):", cardLeft + 10f, curY + 7f, textPaint(7.4f, colorPrimary, bold = true))
        curY += 13f

        if (r.technicians.isEmpty()) {
            pb.canvas.drawText("No staff recorded.", cardLeft + 10f, curY + 7f, textPaint(8f, colorMuted))
            curY += 14f
        } else {
            val colW = (contentW - 26f) / 2f
            r.technicians.forEachIndexed { idx, t ->
                val col = idx % 2
                val x = cardLeft + 10f + col * (colW + 6f)
                val boxY = curY
                val rolePart = t.jobTitle.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                val label = "[${t.codeNo}] ${t.name}$rolePart"
                pb.canvas.drawRoundRect(RectF(x, boxY, x + colW, boxY + 18f), 3.5f, 3.5f, fillPaint(Color.parseColor("#F1F5F9")))
                pb.canvas.drawRoundRect(RectF(x, boxY, x + 3f, boxY + 18f), 1.5f, 1.5f, fillPaint(colorPrimary))
                pb.canvas.drawRoundRect(RectF(x, boxY, x + colW, boxY + 18f), 3.5f, 3.5f, strokePaint(colorBorder, 0.5f))
                pb.canvas.drawText(ellipsize(label, textPaint(7.4f, colorText, bold = true), colW - 12f), x + 7f, boxY + 11.8f, textPaint(7.4f, colorText, bold = true))
                if (col == 1 || idx == r.technicians.lastIndex) curY += 22f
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

    suspend fun generateDailyReportPdf(
        date: String,
        reports: List<MaintenanceReport>,
        areaA1TeamStatus: List<Pair<Employee, AttendanceRecord?>> = emptyList(),
        teamSectionTitle: String = "AREA - A1 TEAM STATUS  •  CRUSHERS & KILN",
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val shortLabel = teamSectionTitle.substringBefore("STATUS").trim().ifBlank { "Team" }
        drawHeader(
            pb,
            "Daily Maintenance Report",
            "Date: $date   •   Archived Entries: ${reports.size}   •   $shortLabel: ${areaA1TeamStatus.size}",
            date,
        )

        // Selected team section color-coded attendance status table
        if (areaA1TeamStatus.isNotEmpty()) {
            drawAreaA1StatusTable(pb, date, areaA1TeamStatus, teamSectionTitle)
        }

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

    private fun drawAreaA1StatusTable(
        pb: PageBuilder,
        date: String,
        team: List<Pair<Employee, AttendanceRecord?>>,
        sectionTitle: String = "AREA - A1 TEAM STATUS  •  CRUSHERS & KILN",
    ) {
        val rowH = 16.5f
        val rowsCount = ((team.size + 1) / 2)
        val estH = 26f + 16f + rowsCount * (rowH + 3f) + 12f
        pb.ensureSpace(estH)

        // Section Header bar
        val hdrRect = RectF(margin, pb.y, pageW - margin, pb.y + 22f)
        pb.canvas.drawRoundRect(hdrRect, 5f, 5f, fillPaint(Color.parseColor("#0F2942")))
        pb.canvas.drawText(
            "$sectionTitle  ($date)",
            margin + 8f,
            pb.y + 14f,
            textPaint(8f, colorGold, bold = true),
        )
        pb.y += 26f

        // Quick status summary pills
        val statusCounts = AttendanceStatus.entries.associateWith { st ->
            team.count { AttendanceStatus.fromStored(it.second?.status) == st }
        }.filter { it.value > 0 }
        if (statusCounts.isNotEmpty()) {
            var sx = margin
            statusCounts.forEach { (st, cnt) ->
                val lbl = "${st.shortCode} ${st.labelEn}: $cnt"
                val p = textPaint(6.8f, st.colorHex.toInt(), bold = true)
                val pw = p.measureText(lbl) + 12f
                if (sx + pw > pageW - margin) {
                    sx = margin
                    pb.y += 16f
                }
                pb.canvas.drawRoundRect(RectF(sx, pb.y, sx + pw, pb.y + 13f), 4f, 4f, fillPaint(st.bgColorHex.toInt()))
                pb.canvas.drawRoundRect(RectF(sx, pb.y, sx + pw, pb.y + 13f), 4f, 4f, strokePaint(st.colorHex.toInt(), 0.6f))
                pb.canvas.drawText(lbl, sx + 6f, pb.y + 9.2f, p)
                sx += pw + 5f
            }
            pb.y += 18f
        }

        // Two-column employee cards with color-coded status badges
        val colGap = 6f
        val colW = (contentW - colGap) / 2f
        team.forEachIndexed { idx, (emp, rec) ->
            val col = idx % 2
            if (col == 0) pb.ensureSpace(rowH + 6f)
            val x = margin + col * (colW + colGap)
            val y = pb.y
            val st = AttendanceStatus.fromStored(rec?.status)
            val fg = st?.colorHex?.toInt() ?: colorMuted
            val bg = st?.bgColorHex?.toInt() ?: Color.parseColor("#F8FAFC")
            val badgeText = st?.labelEn ?: "Unmarked"

            pb.canvas.drawRoundRect(RectF(x, y, x + colW, y + rowH), 4f, 4f, fillPaint(Color.WHITE))
            pb.canvas.drawRoundRect(RectF(x, y, x + 3.5f, y + rowH), 2f, 2f, fillPaint(fg))
            pb.canvas.drawRoundRect(RectF(x, y, x + colW, y + rowH), 4f, 4f, strokePaint(colorBorder, 0.5f))

            val bp = textPaint(6.4f, fg, bold = true)
            val bw = (bp.measureText(badgeText) + 10f).coerceAtLeast(42f)
            val badgeRect = RectF(x + colW - bw - 4f, y + 2.5f, x + colW - 4f, y + rowH - 2.5f)
            pb.canvas.drawRoundRect(badgeRect, 3f, 3f, fillPaint(bg))
            pb.canvas.drawRoundRect(badgeRect, 3f, 3f, strokePaint(fg, 0.5f))
            val tw = bp.measureText(badgeText)
            pb.canvas.drawText(badgeText, badgeRect.left + (bw - tw) / 2f, y + 10.6f, bp)

            val labelMaxW = colW - bw - 16f
            val empStr = "[${emp.codeNo}] ${emp.name}"
            pb.canvas.drawText(
                ellipsize(empStr, textPaint(7.2f, colorText, bold = true), labelMaxW),
                x + 8f,
                y + 10.8f,
                textPaint(7.2f, colorText, bold = true),
            )
            if (col == 1 || idx == team.lastIndex) {
                pb.y += rowH + 3f
            }
        }
        pb.y += 10f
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
        val counts = rows.groupingBy { AttendanceStatus.fromStored(it.status)?.labelEn ?: it.status }.eachCount()
        if (counts.isNotEmpty()) {
            drawSpecWrap(pb, counts.entries.map { it.key to "${it.value}" })
        }
        val rowH = 18f
        val c1 = contentW * 0.24f; val c2 = contentW * 0.28f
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
                val st = AttendanceStatus.fromStored(r.status)
                val fg = st?.colorHex?.toInt() ?: colorText
                val bg = st?.bgColorHex?.toInt() ?: Color.WHITE
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(bg))
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.5f))
                pb.canvas.drawText(r.attendanceDate, margin + 6f, pb.y + 12f, textPaint(7.8f, colorText, bold = true))
                val label = st?.let { "${it.shortCode} • ${it.labelEn}" } ?: r.status
                pb.canvas.drawText(label, margin + c1 + 6f, pb.y + 12f, textPaint(7.8f, fg, bold = true))
                val extra = listOf(
                    if (r.shiftFrom.isNotBlank() || r.shiftTo.isNotBlank()) "${r.shiftFrom} → ${r.shiftTo}" else "",
                    r.notes,
                ).filter { it.isNotBlank() }.joinToString(" • ")
                pb.canvas.drawText(ellipsize(extra, textPaint(7.4f, colorText), contentW - c1 - c2 - 12f), margin + c1 + c2 + 6f, pb.y + 12f, textPaint(7.4f, colorText))
                pb.y += rowH
            }
        }
        drawSignatures(pb, "Employee Signature", "Supervisor Signature")
        pb.finish()
        writeDoc(doc, "Attendance_${employee.codeNo}_${fromDate}_$toDate.pdf")
    }

    suspend fun generateMonthlyShiftMatrixPdf(
        cycle: ShiftCycle,
        employees: List<Employee>,
        recordsByKey: Map<Pair<String, String>, AttendanceRecord>,
    ): File = withContext(Dispatchers.IO) {
        val landW = 842
        val landH = 595
        val m = 20f
        val cw = landW - m * 2f
        val doc = PdfDocument()
        var pageNum = 0
        lateinit var page: PdfDocument.Page
        lateinit var canvas: Canvas
        var y = m

        val noW = 20f
        val codeW = 34f
        val nameW = 128f
        val gridLeft = m + noW + codeW + nameW
        val dayW = (cw - (noW + codeW + nameW)) / cycle.days.size.coerceAtLeast(1)

        fun drawFooter() {
            val fy = landH - m - 10f
            canvas.drawLine(m, fy, landW - m, fy, strokePaint(colorBorder, 0.6f))
            canvas.drawText(
                "NCC Electrical Maintenance • ${cycle.label} (${cycle.rangeLabel}) • Generated ${MaintenanceRepository.nowShort()}",
                m,
                fy + 9f,
                textPaint(6.8f, colorMuted),
            )
            val pt = "Page $pageNum"
            val p = textPaint(6.8f, colorMuted, bold = true)
            canvas.drawText(pt, landW - m - p.measureText(pt), fy + 9f, p)
        }

        fun drawMatrixHeader() {
            val hdrH = 26f
            canvas.drawRect(m, y, landW - m, y + hdrH, fillPaint(colorPrimary))
            val wp = textPaint(6.5f, Color.WHITE, bold = true)
            canvas.drawText("No", m + 4f, y + 16f, wp)
            canvas.drawText("Code", m + noW + 4f, y + 16f, wp)
            canvas.drawText("Employee Name", m + noW + codeW + 4f, y + 16f, wp)
            cycle.days.forEachIndexed { i, day ->
                val x = gridLeft + i * dayW
                if (day.isFriday) {
                    canvas.drawRect(x, y, x + dayW, y + hdrH, fillPaint(Color.parseColor("#334155")))
                }
                val dn = day.dayOfMonth.toString()
                val dp = textPaint(6.2f, if (day.isFriday) colorGold else Color.WHITE, bold = true)
                canvas.drawText(dn, x + (dayW - dp.measureText(dn)) / 2f, y + 10.5f, dp)
                val wd = day.weekdayShort.take(2)
                val wdp = textPaint(5.2f, colorSubLight)
                canvas.drawText(wd, x + (dayW - wdp.measureText(wd)) / 2f, y + 20f, wdp)
                canvas.drawLine(x, y, x, y + hdrH, strokePaint(Color.WHITE, 0.35f))
            }
            y += hdrH
        }

        fun startPage(first: Boolean) {
            if (pageNum > 0) {
                drawFooter()
                doc.finishPage(page)
            }
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(landW, landH, pageNum).create())
            canvas = page.canvas
            y = m
            if (first) {
                // Landscape hero bar
                canvas.drawRoundRect(RectF(m, y, landW - m, y + 40f), 6f, 6f, fillPaint(colorPrimary))
                canvas.drawText(
                    "SHIFT SCHEDULE MATRIX  •  ${cycle.label.uppercase(Locale.ROOT)}",
                    m + 12f,
                    y + 17f,
                    textPaint(12f, Color.WHITE, bold = true),
                )
                canvas.drawText(
                    "Cycle: ${cycle.startDateKey} → ${cycle.endDateKey}  (${cycle.daysCountBadge})   •   Staff: ${employees.size}",
                    m + 12f,
                    y + 31f,
                    textPaint(7.6f, colorGold, bold = true),
                )
                y += 46f

                // Color Legend strip
                var lx = m
                AttendanceStatus.entries.forEach { st ->
                    val lbl = "${st.shortCode}=${st.labelEn}"
                    val lp = textPaint(6.2f, st.colorHex.toInt(), bold = true)
                    val lw = lp.measureText(lbl) + 10f
                    canvas.drawRoundRect(RectF(lx, y, lx + lw, y + 12f), 3f, 3f, fillPaint(st.bgColorHex.toInt()))
                    canvas.drawRoundRect(RectF(lx, y, lx + lw, y + 12f), 3f, 3f, strokePaint(st.colorHex.toInt(), 0.5f))
                    canvas.drawText(lbl, lx + 5f, y + 8.5f, lp)
                    lx += lw + 5f
                }
                y += 17f
            }
            drawMatrixHeader()
        }

        startPage(first = true)
        val grouped = employees.groupBy { ShiftCycle.areaGroupOrder(it.area) }.toSortedMap()
        var seq = 1
        val rowH = 13.5f

        grouped.forEach { (_, list) ->
            if (y + 30f > landH - m - 18f) startPage(first = false)
            val secTitle = ShiftCycle.areaDisplayTitle(list.firstOrNull()?.area.orEmpty())
            canvas.drawRect(m, y, landW - m, y + 14f, fillPaint(Color.parseColor("#E2E8F0")))
            canvas.drawRect(m, y, landW - m, y + 14f, strokePaint(colorBorder, 0.4f))
            canvas.drawText(secTitle, m + 6f, y + 10f, textPaint(7f, colorPrimary, bold = true))
            y += 14f

            list.forEach { emp ->
                if (y + rowH > landH - m - 18f) startPage(first = false)
                canvas.drawRect(m, y, landW - m, y + rowH, fillPaint(Color.WHITE))
                canvas.drawRect(m, y, landW - m, y + rowH, strokePaint(colorBorder, 0.35f))
                canvas.drawText("$seq", m + 4f, y + 9.5f, textPaint(6f, colorMuted))
                canvas.drawText(emp.codeNo, m + noW + 3f, y + 9.5f, textPaint(6.2f, colorPrimary, bold = true))
                canvas.drawText(
                    ellipsize(emp.name, textPaint(6.3f, colorText, bold = true), nameW - 6f),
                    m + noW + codeW + 3f,
                    y + 9.5f,
                    textPaint(6.3f, colorText, bold = true),
                )

                cycle.days.forEachIndexed { i, day ->
                    val x = gridLeft + i * dayW
                    val rec = recordsByKey[emp.codeNo to day.dateKey]
                    val st = AttendanceStatus.fromStored(rec?.status)
                    val cellBg = st?.bgColorHex?.toInt() ?: if (day.isFriday) Color.parseColor("#F1F5F9") else Color.WHITE
                    canvas.drawRect(x, y, x + dayW, y + rowH, fillPaint(cellBg))
                    canvas.drawRect(x, y, x + dayW, y + rowH, strokePaint(colorBorder, 0.25f))
                    if (st != null) {
                        val cp = textPaint(5.9f, st.colorHex.toInt(), bold = true)
                        val tw = cp.measureText(st.shortCode)
                        canvas.drawText(st.shortCode, x + (dayW - tw) / 2f, y + 9.3f, cp)
                    }
                }
                y += rowH
                seq++
            }
        }

        drawFooter()
        doc.finishPage(page)
        writeDoc(doc, "Shift_Schedule_${cycle.startDateKey}_to_${cycle.endDateKey}.pdf")
    }

    suspend fun generateVibrationReportPdf(
        records: List<VibrationRecord>,
        title: String = "Vibration Analysis Report",
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val normalCount = records.count { it.overallZone == VibrationZone.NORMAL }
        val warningCount = records.count { it.overallZone == VibrationZone.WARNING }
        val dangerCount = records.count { it.overallZone == VibrationZone.DANGER }
        drawHeader(
            pb,
            title,
            "ISO 10816-3 / ISO 20816-3 Severity Monitor • Velocity, Acceleration & Displacement",
            "${records.size} Logs",
        )
        drawSpecWrap(
            pb,
            listOf(
                "Total Readings" to "${records.size}",
                "Normal (Green)" to "$normalCount",
                "Warning (Yellow)" to "$warningCount",
                "Danger (Red)" to "$dangerCount",
                "Standard" to "ISO 20816-3",
                "Generated" to MaintenanceRepository.todayKey(),
            ),
        )
        if (records.isEmpty()) {
            pb.canvas.drawText("No vibration readings recorded yet.", margin + 12f, pb.y + 24f, textPaint(10f, colorMuted))
            pb.y += 40f
        } else {
            records.forEach { rec ->
                val zColor = rec.overallZone.colorHex.toInt()
                val notesLayout = if (rec.notes.isNotBlank()) {
                    staticLayout("Notes: ${rec.notes}", textPaint(8f, colorText), (contentW - 28f).toInt())
                } else null
                val hasTri = rec.hasTriAxialVelocity || rec.hasTriAxialAccel
                val cardH = (if (hasTri) 128f else 88f) + (notesLayout?.height?.plus(8f) ?: 0f)
                pb.ensureSpace(cardH + 8f)
                val startY = pb.y

                // Card background & left severity stripe
                pb.canvas.drawRoundRect(RectF(margin, startY, pageW - margin, startY + cardH), 5f, 5f, fillPaint(Color.WHITE))
                pb.canvas.drawRoundRect(RectF(margin, startY, margin + 5f, startY + cardH), 4f, 4f, fillPaint(zColor))
                pb.canvas.drawRoundRect(RectF(margin, startY, pageW - margin, startY + cardH), 5f, 5f, strokePaint(colorBorder, 0.7f))

                // Top row: tag + name + zone badge
                val badgePaint = textPaint(7.4f, Color.WHITE, bold = true)
                val badgeLabel = rec.overallZone.labelEn
                val badgeW = badgePaint.measureText(badgeLabel) + 14f
                val badgeRect = RectF(pageW - margin - 8f - badgeW, startY + 7f, pageW - margin - 8f, startY + 23f)
                pb.canvas.drawRoundRect(badgeRect, 4f, 4f, fillPaint(zColor))
                pb.canvas.drawText(badgeLabel, badgeRect.left + 7f, badgeRect.top + 11f, badgePaint)

                val headerTitle = listOf(rec.equipmentTag, rec.equipmentName).filter { it.isNotBlank() }.joinToString(" — ")
                val titleMaxW = (badgeRect.left - (margin + 12f) - 8f)
                pb.canvas.drawText(
                    ellipsize(headerTitle, textPaint(9.5f, colorPrimary, bold = true), titleMaxW),
                    margin + 12f,
                    startY + 18f,
                    textPaint(9.5f, colorPrimary, bold = true),
                )

                val metaLine = "${rec.machineGroup.titleEn} • ${if (rec.isFlexibleFoundation) "Flexible" else "Rigid"} • ${rec.recordedAt}"
                pb.canvas.drawText(metaLine, margin + 12f, startY + 32f, textPaint(7.2f, colorMuted))

                var curY = startY + 40f
                val gap = 6f
                if (hasTri) {
                    val colW = (contentW - 24f - gap) / 2f
                    val boxH = 34f

                    fun drawTriBox(x: Float, y: Float, hdr: String, v: Double, h: Double, a: Double, unit: String, eval: (Double) -> VibrationZone) {
                        val maxVal = maxOf(v, h, a)
                        val borderCol = if (maxVal > 0.0) eval(maxVal).colorHex.toInt() else colorBorder
                        pb.canvas.drawRoundRect(RectF(x, y, x + colW, y + boxH), 4f, 4f, fillPaint(colorSlate))
                        pb.canvas.drawRoundRect(RectF(x, y, x + colW, y + boxH), 4f, 4f, strokePaint(borderCol, 0.7f))
                        pb.canvas.drawText(hdr, x + 6f, y + 10.5f, textPaint(6.4f, colorMuted, bold = true))
                        val partW = (colW - 12f) / 3f
                        listOf("V" to v, "H" to h, "A" to a).forEachIndexed { idx, (axis, valNum) ->
                            val px = x + 6f + idx * partW
                            val c = if (valNum > 0.0) eval(valNum).colorHex.toInt() else colorMuted
                            val txt = "$axis: ${if (valNum > 0.0) fmtPdfNum(valNum) else "-"} $unit"
                            pb.canvas.drawText(ellipsize(txt, textPaint(7.1f, c, bold = true), partW - 3f), px, y + 25f, textPaint(7.1f, c, bold = true))
                        }
                    }

                    val evalVel = { v: Double -> rec.machineGroup.evaluateVelocity(v, rec.isFlexibleFoundation) }
                    val evalAcc = { g: Double -> VibrationThresholds.evaluateAccelerationG(g) }

                    drawTriBox(margin + 12f, curY, "VELOCITY DE — mm/s (V / H / A)", rec.velDeV, rec.velDeH, rec.velDeA, "", evalVel)
                    drawTriBox(margin + 12f + colW + gap, curY, "VELOCITY NDE — mm/s (V / H / A)", rec.velNdeV, rec.velNdeH, rec.velNdeA, "", evalVel)
                    curY += boxH + 6f

                    val halfCellW = (contentW - 24f - gap * 3f) / 4f
                    val accDeMax = rec.maxAccelDe
                    val accNdeMax = rec.maxAccelNde
                    val accDeCol = if (accDeMax > 0.0) evalAcc(accDeMax).colorHex.toInt() else colorMuted
                    val accNdeCol = if (accNdeMax > 0.0) evalAcc(accNdeMax).colorHex.toInt() else colorMuted
                    val dispCol = VibrationThresholds.evaluateDisplacement(rec.displacementUm).colorHex.toInt()

                    val row2Items = listOf(
                        Triple(
                            "ACCEL DE (g)",
                            if (rec.hasTriAxialAccel) "V:${fmtPdfNum(rec.accDeV)} H:${fmtPdfNum(rec.accDeH)} A:${fmtPdfNum(rec.accDeA)}" else fmtPdfNum(accDeMax),
                            accDeCol,
                        ),
                        Triple(
                            "ACCEL NDE (g)",
                            if (rec.hasTriAxialAccel) "V:${fmtPdfNum(rec.accNdeV)} H:${fmtPdfNum(rec.accNdeH)} A:${fmtPdfNum(rec.accNdeA)}" else fmtPdfNum(accNdeMax),
                            accNdeCol,
                        ),
                        Triple("DISPLACEMENT (µm)", "${fmtPdfNum(rec.displacementUm)} µm p-p", dispCol),
                        Triple("BEARING TEMP", rec.bearingTempC.takeIf { it.isNotBlank() }?.let { "$it °C" } ?: "-", colorPrimary),
                    )
                    row2Items.forEachIndexed { i, (lbl, valStr, col) ->
                        val cx = margin + 12f + i * (halfCellW + gap)
                        pb.canvas.drawRoundRect(RectF(cx, curY, cx + halfCellW, curY + boxH), 4f, 4f, fillPaint(colorSlate))
                        pb.canvas.drawRoundRect(RectF(cx, curY, cx + halfCellW, curY + boxH), 4f, 4f, strokePaint(col, 0.7f))
                        pb.canvas.drawText(lbl, cx + 5f, curY + 11f, textPaint(6.0f, colorMuted, bold = true))
                        pb.canvas.drawText(ellipsize(valStr, textPaint(6.8f, col, bold = true), halfCellW - 8f), cx + 5f, curY + 25f, textPaint(6.8f, col, bold = true))
                    }
                    curY += boxH + 8f
                } else {
                    val cellH = 34f
                    val cellW = (contentW - 24f - gap * 3f) / 4f
                    val maxV = rec.maxVelocityOverall
                    val maxA = rec.maxAccelOverall
                    val items = listOf(
                        Triple(
                            "VELOCITY (mm/s)",
                            "DE ${fmtPdfNum(rec.velocityDeMms)} / NDE ${fmtPdfNum(rec.velocityNdeMms)}",
                            rec.machineGroup.evaluateVelocity(maxV, rec.isFlexibleFoundation).colorHex.toInt(),
                        ),
                        Triple(
                            "ACCEL. (g RMS)",
                            "DE ${fmtPdfNum(rec.accelerationDeG)} / NDE ${fmtPdfNum(rec.accelerationNdeG)}",
                            VibrationThresholds.evaluateAccelerationG(maxA).colorHex.toInt(),
                        ),
                        Triple(
                            "DISPLACEMENT (µm)",
                            "${fmtPdfNum(rec.displacementUm)} µm p-p",
                            VibrationThresholds.evaluateDisplacement(rec.displacementUm).colorHex.toInt(),
                        ),
                        Triple(
                            "BEARING TEMP",
                            rec.bearingTempC.takeIf { it.isNotBlank() }?.let { "$it °C" } ?: "-",
                            colorPrimary,
                        ),
                    )
                    items.forEachIndexed { i, (lbl, valStr, col) ->
                        val cx = margin + 12f + i * (cellW + gap)
                        pb.canvas.drawRoundRect(RectF(cx, curY, cx + cellW, curY + cellH), 4f, 4f, fillPaint(colorSlate))
                        pb.canvas.drawRoundRect(RectF(cx, curY, cx + cellW, curY + cellH), 4f, 4f, strokePaint(col, 0.8f))
                        pb.canvas.drawText(lbl, cx + 6f, curY + 12f, textPaint(6.2f, colorMuted, bold = true))
                        pb.canvas.drawText(ellipsize(valStr, textPaint(7.6f, col, bold = true), cellW - 10f), cx + 6f, curY + 25f, textPaint(7.6f, col, bold = true))
                    }
                    curY += cellH + 8f
                }

                if (notesLayout != null) {
                    pb.canvas.save()
                    pb.canvas.translate(margin + 12f, curY)
                    notesLayout.draw(pb.canvas)
                    pb.canvas.restore()
                }
                pb.y = startY + cardH + 9f
            }
        }
        drawSignatures(pb, "Vibration Technician", "Section Head (Electrical)")
        pb.finish()
        val suffix = if (records.size == 1) records.first().equipmentTag else MaintenanceRepository.todayKey()
        writeDoc(doc, "Vibration_Report_$suffix.pdf")
    }

    suspend fun generateInsulationTestPdf(
        records: List<InsulationTestRecord>,
        title: String = "Insulation Resistance Test Sheet",
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        drawHeader(
            pb,
            title,
            "Megger Insulation Test (MΩ / GΩ) • DAR • Continuity • Notes • فحص العازلية",
            "${records.size} Sheet(s)",
        )
        if (records.isEmpty()) {
            pb.canvas.drawText("No insulation resistance tests recorded yet.", margin + 12f, pb.y + 24f, textPaint(10f, colorMuted))
            pb.y += 40f
        } else {
            records.forEach { rec ->
                val notesLayout = staticLayout(
                    rec.notes.ifBlank { "No notes recorded." },
                    textPaint(8f, colorText),
                    (contentW - 30f).toInt(),
                )
                val sheetH = 192f + notesLayout.height + 18f
                pb.ensureSpace(sheetH.coerceAtMost(pageH - margin * 2f - footerReserve - 16f))
                val startY = pb.y
                val isPass = rec.contStatus.equals("PASS", ignoreCase = true)
                val statusCol = if (isPass) Color.parseColor("#16A34A") else Color.parseColor("#DC2626")

                pb.canvas.drawRoundRect(RectF(margin, startY, pageW - margin, startY + sheetH), 6f, 6f, fillPaint(Color.WHITE))
                pb.canvas.drawRoundRect(RectF(margin, startY, pageW - margin, startY + 26f), 6f, 6f, fillPaint(colorSlate))
                pb.canvas.drawText(
                    ellipsize("${rec.equipmentTag} — ${rec.equipmentName}", textPaint(9.5f, colorPrimary, bold = true), contentW - 140f),
                    margin + 10f,
                    startY + 16.5f,
                    textPaint(9.5f, colorPrimary, bold = true),
                )
                val voltBadge = "${rec.testVoltage} • ${rec.contStatus}"
                val vbPaint = textPaint(7.4f, Color.WHITE, bold = true)
                val vbW = vbPaint.measureText(voltBadge) + 14f
                pb.canvas.drawRoundRect(RectF(pageW - margin - 8f - vbW, startY + 5f, pageW - margin - 8f, startY + 21f), 4f, 4f, fillPaint(statusCol))
                pb.canvas.drawText(voltBadge, pageW - margin - 15f - vbW + 14f, startY + 15.5f, vbPaint)

                var curY = startY + 38f
                val meta = listOfNotNull(
                    "Date: ${rec.testDate}",
                    rec.temperatureC.takeIf { it.isNotBlank() }?.let { "Temp: ${it}°C" },
                    rec.testerName.takeIf { it.isNotBlank() }?.let { "Tester: $it" },
                ).joinToString("   •   ")
                pb.canvas.drawText(meta, margin + 10f, curY, textPaint(7.6f, colorMuted, bold = true))
                curY += 10f

                // Insulation Table Header
                val rowH = 17f
                val colW = (contentW - 20f) / 2f
                fun drawInsTable(x: Float, header: String, rows: List<Pair<String, InsulationReading>>) {
                    pb.canvas.drawRect(x, curY, x + colW, curY + rowH, fillPaint(colorPrimary))
                    pb.canvas.drawText(header, x + 6f, curY + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
                    var ry = curY + rowH
                    rows.forEach { (lbl, r) ->
                        pb.canvas.drawRect(x, ry, x + colW, ry + rowH, strokePaint(colorBorder, 0.5f))
                        pb.canvas.drawText(lbl, x + 6f, ry + 11.5f, textPaint(7.8f, colorPrimary, bold = true))
                        val valText = if (r.value.isNotBlank()) "${r.value} ${r.unit.symbol}" else "-"
                        pb.canvas.drawText(valText, x + 48f, ry + 11.5f, textPaint(7.8f, colorText, bold = true))
                        val darText = if (r.dar.isNotBlank()) "DAR: ${r.dar}" else "DAR: -"
                        val darStatus = r.darStatus()?.first?.let { " ($it)" } ?: ""
                        pb.canvas.drawText(
                            ellipsize("$darText$darStatus", textPaint(6.8f, colorMuted), colW - 116f),
                            x + 112f,
                            ry + 11.5f,
                            textPaint(6.8f, colorMuted),
                        )
                        ry += rowH
                    }
                }
                drawInsTable(
                    margin + 10f,
                    "PHASE TO GROUND • مع الأرضي",
                    listOf("U – E" to rec.ue, "V – E" to rec.ve, "W – E" to rec.we),
                )
                drawInsTable(
                    margin + 10f + colW,
                    "PHASE TO PHASE • بين الفازات",
                    listOf("U – V" to rec.uv, "V – W" to rec.vw, "W – U" to rec.wu),
                )
                curY += rowH * 4f + 12f

                // Continuity strip
                pb.canvas.drawRoundRect(RectF(margin + 10f, curY, pageW - margin - 10f, curY + 34f), 4f, 4f, fillPaint(colorSlate))
                pb.canvas.drawRoundRect(RectF(margin + 10f, curY, pageW - margin - 10f, curY + 34f), 4f, 4f, strokePaint(statusCol, 0.7f))
                pb.canvas.drawText("CONTINUITY / WINDING RESISTANCE (Ω) • فحص التوصيلية", margin + 16f, curY + 12f, textPaint(7f, colorMuted, bold = true))
                val contStr = "U1–U2: ${rec.contU1U2.ifBlank { "-" }} Ω    |    V1–V2: ${rec.contV1V2.ifBlank { "-" }} Ω    |    W1–W2: ${rec.contW1W2.ifBlank { "-" }} Ω    |    Status: ${rec.contStatus}"
                pb.canvas.drawText(contStr, margin + 16f, curY + 26f, textPaint(8f, statusCol, bold = true))
                curY += 42f

                // Bottom Notes box
                pb.canvas.drawText("TEST SHEET NOTES • ملاحظات ورقة الفحص:", margin + 10f, curY + 8f, textPaint(7.2f, colorAccent, bold = true))
                curY += 12f
                val nbH = notesLayout.height + 12f
                pb.canvas.drawRoundRect(RectF(margin + 10f, curY, pageW - margin - 10f, curY + nbH), 4f, 4f, fillPaint(Color.parseColor("#F8FAFC")))
                pb.canvas.drawRoundRect(RectF(margin + 10f, curY, pageW - margin - 10f, curY + nbH), 4f, 4f, strokePaint(colorBorder, 0.5f))
                pb.canvas.save()
                pb.canvas.translate(margin + 15f, curY + 6f)
                notesLayout.draw(pb.canvas)
                pb.canvas.restore()

                pb.canvas.drawRoundRect(RectF(margin, startY, pageW - margin, startY + sheetH), 6f, 6f, strokePaint(colorBorder, 0.8f))
                pb.y = startY + sheetH + 12f
            }
        }
        drawSignatures(pb, "Testing Engineer", "Section Head (Electrical)")
        pb.finish()
        val suffix = if (records.size == 1) records.first().equipmentTag else MaintenanceRepository.todayKey()
        writeDoc(doc, "Insulation_Test_$suffix.pdf")
    }

    suspend fun generateLubricationPdf(
        records: List<LubricationRecord>,
        focused: LubricationRecord? = null,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        drawHeader(
            pb,
            "Lubrication & Batch Dosing",
            "Bearing Grease Intervals & Scheduled Dose Alerts • جدول التشحيم والجرعات",
            "${records.size} Motors",
        )
        if (focused != null) {
            pb.canvas.drawText("SELECTED MOTOR BATCH SCHEDULE • ${focused.tag}", margin, pb.y + 9f, textPaint(8.8f, colorPrimary, bold = true))
            pb.y += 14f
            drawSpecWrap(
                pb,
                listOf(
                    "Tag No." to focused.tag,
                    "Equipment" to focused.equipmentName,
                    "DE / NDE" to "${focused.bearingFront.ifBlank { "-" }} / ${focused.bearingRear.ifBlank { "-" }}",
                    "Total Qty" to if (focused.totalQuantityGrams > 0) "${fmtPdfNum(focused.totalQuantityGrams)} g" else "-",
                    "Dose Qty" to if (focused.doseQuantityGrams > 0) "${fmtPdfNum(focused.doseQuantityGrams)} g" else "-",
                    "Progress" to "${focused.completedDoses} / ${focused.totalDoses.coerceAtLeast(1)} doses",
                    "Dose Gap" to if (focused.doseIntervalHours > 0) "${fmtPdfNum(focused.doseIntervalHours)} h" else "Auto on Dose 2",
                    "Cycle Interval" to if (focused.intervalHours > 0) "${fmtPdfNum(focused.intervalHours)} h" else "-",
                    "Next Due" to focused.nextDoseAt.replace("T", " ").take(16).ifBlank { "-" },
                ),
            )
            // Compute projected dose list
            val totalD = focused.totalDoses.coerceIn(1, 24)
            if (totalD > 1) {
                val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                val shortFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                fun parseMs(s: String): Long? = try { isoFmt.parse(s)?.time } catch (_: Exception) {
                    try { shortFmt.parse(s)?.time } catch (_: Exception) { null }
                }
                val gapMs = (focused.doseIntervalHours * 3600_000.0).toLong()
                val nextMs = parseMs(focused.nextDoseAt)
                val rowH = 16f
                pb.ensureSpace(rowH * (totalD + 1) + 12f)
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
                pb.canvas.drawText("Dose #", margin + 6f, pb.y + 11f, textPaint(7.4f, Color.WHITE, bold = true))
                pb.canvas.drawText("Quantity", margin + 70f, pb.y + 11f, textPaint(7.4f, Color.WHITE, bold = true))
                pb.canvas.drawText("Status", margin + 160f, pb.y + 11f, textPaint(7.4f, Color.WHITE, bold = true))
                pb.canvas.drawText("Timestamp / Projected Due", margin + 260f, pb.y + 11f, textPaint(7.4f, Color.WHITE, bold = true))
                pb.y += rowH
                for (i in 1..totalD) {
                    val status = when {
                        i <= focused.completedDoses -> "COMPLETED"
                        i == focused.completedDoses + 1 -> "NEXT DUE"
                        else -> "SCHEDULED"
                    }
                    val tsStr = when {
                        i <= focused.completedDoses -> focused.doseHistory.getOrNull(i - 1)?.replace("T", " ")?.take(16) ?: "Done"
                        i == focused.completedDoses + 1 -> nextMs?.let { shortFmt.format(Date(it)) } ?: "-"
                        nextMs != null && gapMs > 0 -> shortFmt.format(Date(nextMs + gapMs * (i - focused.completedDoses - 1)))
                        else -> "TBD"
                    }
                    pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
                    pb.canvas.drawText("Dose $i", margin + 6f, pb.y + 11f, textPaint(7.5f, colorText, bold = true))
                    pb.canvas.drawText(if (focused.doseQuantityGrams > 0) "${fmtPdfNum(focused.doseQuantityGrams)} g" else "-", margin + 70f, pb.y + 11f, textPaint(7.5f, colorText))
                    pb.canvas.drawText(status, margin + 160f, pb.y + 11f, textPaint(7.2f, if (i <= focused.completedDoses) Color.parseColor("#16A34A") else colorPrimary, bold = true))
                    pb.canvas.drawText(tsStr, margin + 260f, pb.y + 11f, textPaint(7.4f, colorMuted))
                    pb.y += rowH
                }
                pb.y += 14f
            }
        }

        pb.canvas.drawText("REGISTERED MOTORS (${records.size})", margin, pb.y + 9f, textPaint(8.8f, colorPrimary, bold = true))
        pb.y += 14f
        val rowH = 17f
        val c1 = contentW * 0.20f; val c2 = contentW * 0.24f; val c3 = contentW * 0.14f; val c4 = contentW * 0.18f
        pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
        pb.canvas.drawText("Tag", margin + 5f, pb.y + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("DE / NDE", margin + c1 + 5f, pb.y + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Doses", margin + c1 + c2 + 5f, pb.y + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Qty / Gap", margin + c1 + c2 + c3 + 5f, pb.y + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Next Due", margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11.5f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.y += rowH

        if (records.isEmpty()) {
            pb.canvas.drawText("No lubrication motors registered.", margin + 8f, pb.y + 14f, textPaint(9f, colorMuted))
            pb.y += 26f
        } else {
            records.forEach { r ->
                pb.ensureSpace(rowH + 3f)
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.45f))
                pb.canvas.drawText(ellipsize(r.tag, textPaint(7.2f, colorPrimary, bold = true), c1 - 8f), margin + 5f, pb.y + 11.5f, textPaint(7.2f, colorPrimary, bold = true))
                pb.canvas.drawText(ellipsize("${r.bearingFront.ifBlank { "-" }} / ${r.bearingRear.ifBlank { "-" }}", textPaint(7f, colorText), c2 - 8f), margin + c1 + 5f, pb.y + 11.5f, textPaint(7f, colorText))
                pb.canvas.drawText("${r.completedDoses}/${r.totalDoses.coerceAtLeast(1)}", margin + c1 + c2 + 5f, pb.y + 11.5f, textPaint(7.2f, colorText, bold = true))
                val qg = listOfNotNull(
                    r.totalQuantityGrams.takeIf { it > 0 }?.let { "${fmtPdfNum(it)}g" },
                    r.doseIntervalHours.takeIf { it > 0 }?.let { "${fmtPdfNum(it)}h" },
                ).joinToString(" / ").ifBlank { "${fmtPdfNum(r.intervalHours)}h" }
                pb.canvas.drawText(ellipsize(qg, textPaint(7f, colorText), c3 + 12f), margin + c1 + c2 + c3 + 5f, pb.y + 11.5f, textPaint(7f, colorText))
                val nextStr = r.nextDoseAt.replace("T", " ").take(16).ifBlank { r.lastGreaseAt.replace("T", " ").take(16).ifBlank { "-" } }
                pb.canvas.drawText(nextStr, margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11.5f, textPaint(6.8f, colorMuted))
                pb.y += rowH
            }
        }
        drawSignatures(pb, "Lubrication Technician", "Maintenance Planner")
        pb.finish()
        writeDoc(doc, "Lubrication_${focused?.tag ?: MaintenanceRepository.todayKey()}.pdf")
    }

    suspend fun generateMasterDataPdf(
        subTab: Int,
        employees: List<Employee>,
        equipment: List<EquipmentItem>,
        categories: List<WorkCategory>,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val rowH = 16.5f
        when (subTab) {
            0 -> {
                drawHeader(pb, "Staff Directory", "Maintenance Personnel Master List", "${employees.size} Staff")
                val c1 = contentW * 0.14f; val c2 = contentW * 0.15f; val c3 = contentW * 0.34f; val c4 = contentW * 0.21f
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
                pb.canvas.drawText("Code", margin + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("SAP No.", margin + c1 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Full Name", margin + c1 + c2 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Job Title", margin + c1 + c2 + c3 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Area", margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.y += rowH
                employees.forEach { e ->
                    pb.ensureSpace(rowH + 3f)
                    pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
                    pb.canvas.drawText(e.codeNo, margin + 5f, pb.y + 11f, textPaint(7f, colorPrimary, bold = true))
                    pb.canvas.drawText(e.sapNo, margin + c1 + 5f, pb.y + 11f, textPaint(7f, colorText))
                    pb.canvas.drawText(ellipsize(e.name, textPaint(7.2f, colorText, bold = true), c3 - 8f), margin + c1 + c2 + 5f, pb.y + 11f, textPaint(7.2f, colorText, bold = true))
                    pb.canvas.drawText(ellipsize(e.jobTitle, textPaint(6.8f, colorMuted), c4 - 8f), margin + c1 + c2 + c3 + 5f, pb.y + 11f, textPaint(6.8f, colorMuted))
                    pb.canvas.drawText(ellipsize(e.area, textPaint(6.8f, colorMuted), contentW - (c1 + c2 + c3 + c4) - 8f), margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11f, textPaint(6.8f, colorMuted))
                    pb.y += rowH
                }
                pb.finish()
                writeDoc(doc, "MasterData_Staff_${MaintenanceRepository.todayKey()}.pdf")
            }
            1 -> {
                drawHeader(pb, "Equipment Master Directory", "Tags, Serial Numbers, SAP Codes & Key Specs", "${equipment.size} Tags")
                val c1 = contentW * 0.17f; val c2 = contentW * 0.27f; val c3 = contentW * 0.17f; val c4 = contentW * 0.15f
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
                pb.canvas.drawText("Tag No.", margin + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Equipment Name", margin + c1 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Serial No.", margin + c1 + c2 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("SAP Code", margin + c1 + c2 + c3 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("kW / V / Bearings", margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.y += rowH
                equipment.forEach { eq ->
                    pb.ensureSpace(rowH + 3f)
                    pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
                    pb.canvas.drawText(ellipsize(eq.tag, textPaint(6.8f, colorPrimary, bold = true), c1 - 8f), margin + 5f, pb.y + 11f, textPaint(6.8f, colorPrimary, bold = true))
                    pb.canvas.drawText(ellipsize(eq.description, textPaint(6.8f, colorText), c2 - 8f), margin + c1 + 5f, pb.y + 11f, textPaint(6.8f, colorText))
                    pb.canvas.drawText(ellipsize(eq.serialNumber.ifBlank { "-" }, textPaint(6.8f, colorText), c3 - 8f), margin + c1 + c2 + 5f, pb.y + 11f, textPaint(6.8f, colorText))
                    pb.canvas.drawText(ellipsize(eq.sapCode.ifBlank { "-" }, textPaint(6.8f, colorText), c4 - 8f), margin + c1 + c2 + c3 + 5f, pb.y + 11f, textPaint(6.8f, colorText))
                    pb.canvas.drawText(ellipsize(eq.quickSpecSummary.ifBlank { "-" }, textPaint(6.3f, colorMuted), contentW - (c1 + c2 + c3 + c4) - 8f), margin + c1 + c2 + c3 + c4 + 5f, pb.y + 11f, textPaint(6.3f, colorMuted))
                    pb.y += rowH
                }
                pb.finish()
                writeDoc(doc, "MasterData_Equipment_${MaintenanceRepository.todayKey()}.pdf")
            }
            else -> {
                drawHeader(pb, "Work Categories", "Configured Maintenance Work Types", "${categories.size} Types")
                val c1 = contentW * 0.40f; val c2 = contentW * 0.44f
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
                pb.canvas.drawText("Category Name", margin + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Description / Arabic", margin + c1 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.canvas.drawText("Status", margin + c1 + c2 + 5f, pb.y + 11f, textPaint(7.2f, Color.WHITE, bold = true))
                pb.y += rowH
                categories.forEach { cat ->
                    pb.ensureSpace(rowH + 3f)
                    pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
                    pb.canvas.drawText(ellipsize(cat.name, textPaint(7.2f, colorPrimary, bold = true), c1 - 8f), margin + 5f, pb.y + 11f, textPaint(7.2f, colorPrimary, bold = true))
                    pb.canvas.drawText(ellipsize(cat.description, textPaint(7.2f, colorText), c2 - 8f), margin + c1 + 5f, pb.y + 11f, textPaint(7.2f, colorText))
                    pb.canvas.drawText(if (cat.isActive) "Active" else "Inactive", margin + c1 + c2 + 5f, pb.y + 11f, textPaint(7f, if (cat.isActive) Color.parseColor("#16A34A") else colorMuted, bold = true))
                    pb.y += rowH
                }
                pb.finish()
                writeDoc(doc, "MasterData_Categories_${MaintenanceRepository.todayKey()}.pdf")
            }
        }
    }

    private fun fmtPdfNum(v: Double): String =
        if (v == 0.0) "0" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

    suspend fun generateSchedulePdf(
        tasks: List<ScheduledTask>,
        monthLabel: String,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val today = MaintenanceRepository.todayKey()
        val dueToday = tasks.count { it.scheduledDate == today && !it.isCompleted }
        val overdue = tasks.count { it.scheduledDate < today && !it.isCompleted }
        drawHeader(
            pb,
            "PM & Pending Works Schedule",
            "Month: $monthLabel • Reminder: 7:45 AM • جدول الصيانة الوقائية والأعمال المعلقة",
            "${tasks.size} Tasks",
        )
        drawSpecWrap(
            pb,
            listOf(
                "Total Scheduled" to "${tasks.size}",
                "Due Today (Red)" to "$dueToday",
                "Overdue" to "$overdue",
                "Completed" to "${tasks.count { it.isCompleted }}",
                "Reminder Time" to "07:45 AM",
                "Generated" to today,
            ),
        )
        val rowH = 18f
        val c1 = contentW * 0.16f; val c2 = contentW * 0.17f; val c3 = contentW * 0.16f; val c4 = contentW * 0.36f
        pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(colorPrimary))
        pb.canvas.drawText("Date", margin + 5f, pb.y + 12f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Type", margin + c1 + 5f, pb.y + 12f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Tag", margin + c1 + c2 + 5f, pb.y + 12f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Task / Notes", margin + c1 + c2 + c3 + 5f, pb.y + 12f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.canvas.drawText("Status", margin + c1 + c2 + c3 + c4 + 5f, pb.y + 12f, textPaint(7.2f, Color.WHITE, bold = true))
        pb.y += rowH

        if (tasks.isEmpty()) {
            pb.canvas.drawText("No scheduled tasks found.", margin + 8f, pb.y + 14f, textPaint(9f, colorMuted))
            pb.y += 28f
        } else {
            tasks.forEach { t ->
                pb.ensureSpace(rowH + 3f)
                val isRed = !t.isCompleted && t.scheduledDate <= today
                val rowBg = when {
                    t.isCompleted -> Color.parseColor("#ECFDF5")
                    isRed -> Color.parseColor("#FEF2F2")
                    else -> Color.WHITE
                }
                val statusText = when {
                    t.isCompleted -> "DONE"
                    t.scheduledDate == today -> "TODAY!"
                    t.scheduledDate < today -> "OVERDUE"
                    else -> "SCHEDULED"
                }
                val statusCol = when {
                    t.isCompleted -> Color.parseColor("#16A34A")
                    isRed -> Color.parseColor("#DC2626")
                    else -> colorPrimary
                }
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, fillPaint(rowBg))
                pb.canvas.drawRect(margin, pb.y, pageW - margin, pb.y + rowH, strokePaint(colorBorder, 0.4f))
                pb.canvas.drawText(t.scheduledDate, margin + 5f, pb.y + 12f, textPaint(7f, statusCol, bold = true))
                pb.canvas.drawText(ellipsize(t.taskType.labelEn, textPaint(6.8f, colorText), c2 - 6f), margin + c1 + 5f, pb.y + 12f, textPaint(6.8f, colorText))
                pb.canvas.drawText(ellipsize(t.equipmentTag.ifBlank { "-" }, textPaint(7f, colorPrimary, bold = true), c3 - 6f), margin + c1 + c2 + 5f, pb.y + 12f, textPaint(7f, colorPrimary, bold = true))
                val desc = if (t.notes.isNotBlank()) "${t.title} — ${t.notes}" else t.title
                pb.canvas.drawText(ellipsize(desc, textPaint(7f, colorText), c4 - 6f), margin + c1 + c2 + c3 + 5f, pb.y + 12f, textPaint(7f, colorText))
                pb.canvas.drawText(statusText, margin + c1 + c2 + c3 + c4 + 5f, pb.y + 12f, textPaint(6.8f, statusCol, bold = true))
                pb.y += rowH
            }
        }
        drawSignatures(pb, "Maintenance Planner", "Section Head (Electrical)")
        pb.finish()
        writeDoc(doc, "PM_Schedule_$today.pdf")
    }

    // ---------- Thermal Imaging PDF Report ----------
    private fun decodeScaledBitmap(path: String, maxDim: Int = 900): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val w = bounds.outWidth
            val h = bounds.outHeight
            if (w <= 0 || h <= 0) return null
            var sample = 1
            while ((w / sample) > maxDim || (h / sample) > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun generateThermalReportPdf(
        inspections: List<ThermalInspection>,
        titleOverride: String? = null,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val today = MaintenanceRepository.todayKey()
        val alertCount = inspections.count { it.status != ThermalStatus.NORMAL }
        drawHeader(
            pb = pb,
            title = titleOverride ?: "Thermal Imaging Report • تقرير التصوير الحراري",
            subtitle = "Electrical Motors, Feeders, Drives & Panels Inspection • ${inspections.size} records",
            badgeText = if (alertCount > 0) "$alertCount ALERTS" else "${inspections.size} ITEMS",
        )

        if (inspections.isEmpty()) {
            val box = RectF(margin, pb.y, pageW - margin, pb.y + 44f)
            pb.canvas.drawRoundRect(box, 6f, 6f, fillPaint(colorSlate))
            pb.canvas.drawText(
                "No thermal inspection records found.",
                margin + 16f,
                pb.y + 26f,
                textPaint(10f, colorMuted, bold = true),
            )
            pb.y += 56f
        } else {
            inspections.forEachIndexed { idx, item ->
                val photos = item.photoPaths.filter { File(it).exists() }
                val photoRows = if (photos.isEmpty()) 0 else (photos.size + 1) / 2
                val photoGridH = photoRows * 158f
                val notesLayout = if (item.notes.isNotBlank()) {
                    staticLayout("ملاحظات / Notes: ${item.notes}", textPaint(8f, colorText), (contentW - 28f).toInt())
                } else null
                val cardHeadAndMetaH = 88f + (if (notesLayout != null) notesLayout.height + 14f else 0f)
                pb.ensureSpace((cardHeadAndMetaH + if (photoRows > 0) 158f else 0f).coerceAtMost(pageH - margin * 2f - footerReserve - 20f))

                val statusColor = item.status.colorHex.toInt()
                // Header strip
                val barRect = RectF(margin, pb.y, pageW - margin, pb.y + 26f)
                pb.canvas.drawRoundRect(barRect, 5f, 5f, fillPaint(colorPrimary))
                val nameTitle = buildString {
                    append("#${idx + 1}  ")
                    if (item.equipmentTag.isNotBlank()) append("[${item.equipmentTag}] ")
                    append(item.equipmentName)
                }
                val sText = "${item.status.labelEn} • ${item.status.labelAr}"
                val sPaint = textPaint(7.2f, Color.WHITE, bold = true)
                val sW = sPaint.measureText(sText) + 14f
                pb.canvas.drawRoundRect(
                    RectF(pageW - margin - 8f - sW, pb.y + 5f, pageW - margin - 8f, pb.y + 21f),
                    4f,
                    4f,
                    fillPaint(statusColor),
                )
                pb.canvas.drawText(sText, pageW - margin - 1f - sW, pb.y + 15.5f, sPaint)
                pb.canvas.drawText(
                    ellipsize(nameTitle, textPaint(9.2f, Color.WHITE, bold = true), contentW - sW - 30f),
                    margin + 10f,
                    pb.y + 16.5f,
                    textPaint(9.2f, Color.WHITE, bold = true),
                )
                pb.y += 30f

                // Clear metadata grid: Equipment Name, Location, Power, Target Type, Date, Temps, Engineer
                val metaPairs = listOf(
                    "اسم المعدة / Equipment" to item.equipmentName,
                    "الموقع / Location" to item.location.ifBlank { "-" },
                    "القدرة / Power" to item.powerRating.ifBlank { "-" },
                    "الفئة / Type" to "${item.targetType.labelAr} (${item.targetType.labelEn})",
                    "التاريخ / Date" to item.inspectionDate,
                    "المهندس المختص / Engineer" to item.engineerName.ifBlank { "-" },
                )
                drawSpecWrap(pb, metaPairs)

                if (item.maxTempC.isNotBlank() || item.ambientTempC.isNotBlank()) {
                    pb.ensureSpace(22f)
                    val tempStr = buildString {
                        if (item.maxTempC.isNotBlank()) append("Max Temp: ${item.maxTempC} °C")
                        if (item.maxTempC.isNotBlank() && item.ambientTempC.isNotBlank()) append("   |   ")
                        if (item.ambientTempC.isNotBlank()) append("Ambient: ${item.ambientTempC} °C")
                    }
                    pb.canvas.drawRoundRect(RectF(margin, pb.y, pageW - margin, pb.y + 18f), 4f, 4f, fillPaint(Color.parseColor("#FEF3C7")))
                    pb.canvas.drawText(tempStr, margin + 10f, pb.y + 12.5f, textPaint(8f, Color.parseColor("#92400E"), bold = true))
                    pb.y += 24f
                }

                if (notesLayout != null) {
                    val nbH = notesLayout.height + 10f
                    pb.ensureSpace(nbH + 6f)
                    pb.canvas.drawRoundRect(RectF(margin, pb.y, pageW - margin, pb.y + nbH), 4f, 4f, fillPaint(Color.parseColor("#FFFBEB")))
                    pb.canvas.drawRoundRect(RectF(margin, pb.y, pageW - margin, pb.y + nbH), 4f, 4f, strokePaint(Color.parseColor("#FDE68A"), 0.7f))
                    pb.canvas.save()
                    pb.canvas.translate(margin + 10f, pb.y + 5f)
                    notesLayout.draw(pb.canvas)
                    pb.canvas.restore()
                    pb.y += nbH + 8f
                }

                // Thermal Photos Grid (2 columns, preserving aspect ratio)
                if (photos.isNotEmpty()) {
                    val gap = 10f
                    val colW = (contentW - gap) / 2f
                    val cellH = 148f
                    photos.chunked(2).forEachIndexed { rIdx, pair ->
                        pb.ensureSpace(cellH + 14f)
                        pair.forEachIndexed { cIdx, path ->
                            val left = margin + cIdx * (colW + gap)
                            val frame = RectF(left, pb.y, left + colW, pb.y + cellH)
                            pb.canvas.drawRoundRect(frame, 6f, 6f, fillPaint(colorSlate))
                            pb.canvas.drawRoundRect(frame, 6f, 6f, strokePaint(colorBorder, 0.8f))
                            val bmp = decodeScaledBitmap(path)
                            if (bmp != null) {
                                val pad = 4f
                                val availW = colW - pad * 2f
                                val availH = cellH - pad * 2f - 12f
                                val scale = minOf(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                                val drawW = bmp.width * scale
                                val drawH = bmp.height * scale
                                val dx = left + pad + (availW - drawW) / 2f
                                val dy = pb.y + pad + (availH - drawH) / 2f
                                pb.canvas.drawBitmap(bmp, null, RectF(dx, dy, dx + drawW, dy + drawH), null)
                                bmp.recycle()
                            }
                            pb.canvas.drawText(
                                "Thermal Photo ${rIdx * 2 + cIdx + 1}",
                                left + 8f,
                                pb.y + cellH - 4.5f,
                                textPaint(6.8f, colorMuted, bold = true),
                            )
                        }
                        pb.y += cellH + 10f
                    }
                }
                pb.y += 10f
                pb.canvas.drawLine(margin, pb.y, pageW - margin, pb.y, strokePaint(colorBorder, 0.6f))
                pb.y += 12f
            }
        }

        drawSignatures(pb, "Thermal Inspection Engineer • المهندس المختص", "Section Head (Electrical)")
        pb.finish()
        val safeName = if (inspections.size == 1) {
            "Thermal_${inspections.first().equipmentName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)}_${inspections.first().inspectionDate}.pdf"
        } else {
            "Thermal_Report_$today.pdf"
        }
        writeDoc(doc, safeName)
    }

    // ---------- Map of Motor PDF Report ----------
    suspend fun generateMotorMapPdf(
        motors: List<MotorMapRecord>,
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        val pb = PageBuilder(doc)
        val today = MaintenanceRepository.todayKey()
        drawHeader(
            pb = pb,
            title = "Map of Motor • خارطة المحركات",
            subtitle = "Motor Serial Number Registry & Linked Equipment Tags • ${motors.size} motors",
            badgeText = "${motors.size} MOTORS",
        )
        motors.forEachIndexed { idx, m ->
            pb.ensureSpace(92f)
            val head = RectF(margin, pb.y, pageW - margin, pb.y + 22f)
            pb.canvas.drawRoundRect(head, 5f, 5f, fillPaint(colorPrimary))
            pb.canvas.drawText(
                "#${idx + 1}  S/N: ${m.serialNumber}",
                margin + 10f,
                pb.y + 14.5f,
                textPaint(9f, colorGold, bold = true),
            )
            val tagCountText = "${m.linkedTags.size} Linked Tag(s)"
            val tw = textPaint(7.2f, Color.WHITE, bold = true).measureText(tagCountText)
            pb.canvas.drawText(tagCountText, pageW - margin - 10f - tw, pb.y + 14f, textPaint(7.2f, Color.WHITE, bold = true))
            pb.y += 26f
            drawSpecWrap(
                pb,
                listOf(
                    "Power" to m.kw.takeIf { it.isNotBlank() }?.let { "$it kW" }.orEmpty(),
                    "Voltage" to m.voltage.takeIf { it.isNotBlank() }?.let { "${it}V" }.orEmpty(),
                    "Current" to m.amps.takeIf { it.isNotBlank() }?.let { "${it}A" }.orEmpty(),
                    "Speed" to m.rpm.takeIf { it.isNotBlank() }?.let { "$it RPM" }.orEmpty(),
                    "Frame" to m.frame,
                    "Make" to m.make,
                ),
            )
            if (m.linkedTags.isNotEmpty()) {
                val tl = staticLayout("Linked Tags / أرقام التاج المرتبطة: ${m.linkedTags.joinToString("  •  ")}", textPaint(8f, colorPrimary, bold = true), contentW.toInt() - 16)
                pb.ensureSpace(tl.height + 10f)
                pb.canvas.save()
                pb.canvas.translate(margin + 6f, pb.y)
                tl.draw(pb.canvas)
                pb.canvas.restore()
                pb.y += tl.height + 10f
            }
        }
        drawSignatures(pb, "Electrical Maintenance Engineer", "Section Head (Electrical)")
        pb.finish()
        writeDoc(doc, "Map_Of_Motor_$today.pdf")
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
