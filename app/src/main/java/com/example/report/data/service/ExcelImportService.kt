package com.example.report.data.service

import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.ShiftCycle
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.util.Calendar
import java.util.Locale
import java.util.zip.ZipInputStream

object ExcelImportService {

    fun parseTableBytes(bytes: ByteArray, fileName: String): List<List<String>> {
        return if (fileName.lowercase(Locale.ROOT).endsWith(".xlsx")) {
            parseXlsx(bytes)
        } else {
            parseCsv(bytes)
        }
    }

    private fun parseCsv(bytes: ByteArray): List<List<String>> {
        var text = bytes.toString(Charsets.UTF_8)
        if (text.startsWith('\uFEFF')) text = text.substring(1)
        return text.lineSequence()
            .filter { it.isNotBlank() }
            .map { splitCsvLine(it) }
            .toList()
    }

    private fun splitCsvLine(line: String): List<String> {
        val delim = if (line.contains(';') && !line.contains(',')) ';' else ','
        val result = mutableListOf<String>()
        val buf = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        buf.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delim && !inQuotes -> {
                    result.add(buf.toString().trim())
                    buf.clear()
                }
                else -> buf.append(ch)
            }
            i++
        }
        result.add(buf.toString().trim())
        return result
    }

    private fun parseXlsx(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val normalized = entry.name.replace('\\', '/').lowercase(Locale.ROOT)
                if (normalized == "xl/sharedstrings.xml" ||
                    (normalized.startsWith("xl/worksheets/sheet") && normalized.endsWith(".xml"))
                ) {
                    entries[normalized] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedstrings.xml"]?.let { parseSharedStrings(it) }.orEmpty()
        val sheetBytes = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") }?.value
            ?: return emptyList()

        return parseWorksheet(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(InputStreamReader(ByteArrayInputStream(xmlBytes), Charsets.UTF_8))
        var event = parser.eventType
        var inSi = false
        var inT = false
        val buf = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; buf.clear() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) buf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(buf.toString()) }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheet(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(InputStreamReader(ByteArrayInputStream(xmlBytes), Charsets.UTF_8))

        var event = parser.eventType
        var inRow = false
        var inCell = false
        var inV = false
        var inT = false
        var cellCol = 0
        var cellType = ""
        val cellMap = mutableMapOf<Int, String>()
        var maxCol = -1
        val buf = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> { inRow = true; cellMap.clear(); maxCol = -1 }
                    "c" -> if (inRow) {
                        inCell = true
                        val ref = parser.getAttributeValue(null, "r") ?: ""
                        cellCol = columnIndexFromRef(ref)
                        if (cellCol > maxCol) maxCol = cellCol
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        buf.clear()
                    }
                    "v" -> if (inCell) inV = true
                    "t" -> if (inCell && cellType == "inlineStr") inT = true
                }
                XmlPullParser.TEXT -> if (inV || inT) buf.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "t" -> inT = false
                    "c" -> if (inCell) {
                        val value = if (cellType == "s") {
                            val idx = buf.toString().trim().toIntOrNull()
                            if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                        } else {
                            buf.toString()
                        }
                        cellMap[cellCol] = value.trim()
                        inCell = false
                    }
                    "row" -> if (inRow) {
                        if (maxCol >= 0) {
                            val row = List(maxCol + 1) { cellMap[it].orEmpty() }
                            if (row.any { it.isNotEmpty() }) rows.add(row)
                        }
                        inRow = false
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase(Locale.ROOT)
        var idx = 0
        for (ch in letters) {
            idx = idx * 26 + (ch.code - 64)
        }
        return (idx - 1).coerceAtLeast(0)
    }

    private fun cell(row: List<String>, idx: Int): String =
        if (idx in row.indices) row[idx].trim() else ""

    fun extractEmployees(rows: List<List<String>>): List<Employee> {
        if (rows.isEmpty()) return emptyList()
        var headerRowIdx = -1
        var codeIdx = -1
        var sapIdx = -1
        var nameIdx = -1
        var titleIdx = -1
        var areaIdx = -1

        for (r in 0 until minOf(rows.size, 10)) {
            val row = rows[r]
            var fName = -1; var fCode = -1; var fSap = -1; var fTitle = -1; var fArea = -1
            row.forEachIndexed { c, raw ->
                val h = raw.lowercase(Locale.ROOT).trim()
                when {
                    h.isEmpty() -> Unit
                    h.contains("sap") -> fSap = c
                    h.contains("code") || h.contains("كود") || h.contains("رقم الوظيفي") || h == "emp id" || h == "id" -> fCode = c
                    h.contains("name") || h.contains("اسم") -> fName = c
                    h.contains("title") || h.contains("job") || h.contains("role") || h.contains("position") || h.contains("مسمى") || h.contains("وظيف") -> fTitle = c
                    h.contains("area") || h.contains("shift") || h.contains("dept") || h.contains("section") || h.contains("منطق") -> fArea = c
                }
            }
            if (fName >= 0 && (fCode >= 0 || fSap >= 0)) {
                headerRowIdx = r; codeIdx = fCode; sapIdx = fSap; nameIdx = fName; titleIdx = fTitle; areaIdx = fArea
                break
            }
        }

        if (headerRowIdx < 0) {
            codeIdx = 0; nameIdx = 1; titleIdx = 2; sapIdx = 3; areaIdx = 4
            val first = rows.first().joinToString(" ").lowercase(Locale.ROOT)
            headerRowIdx = if (first.contains("code") || first.contains("name") || first.contains("كود")) 0 else -1
        }

        val result = mutableListOf<Employee>()
        for (r in (headerRowIdx + 1) until rows.size) {
            val row = rows[r]
            var code = cell(row, codeIdx).replace(Regex("\\.0+$"), "")
            val sap = cell(row, sapIdx).replace(Regex("\\.0+$"), "")
            val name = cell(row, nameIdx)
            val title = cell(row, titleIdx)
            val area = cell(row, areaIdx)
            if (code.isEmpty() && sap.isNotEmpty()) code = sap
            if (code.isEmpty() || name.isEmpty()) continue
            val lowName = name.lowercase(Locale.ROOT)
            if (lowName.startsWith("area -") || lowName == "name") continue
            result.add(Employee(codeNo = code, sapNo = sap, name = name, jobTitle = title, area = area))
        }
        return result
    }

    fun extractEquipment(rows: List<List<String>>): List<EquipmentItem> {
        if (rows.isEmpty()) return emptyList()
        var headerRowIdx = -1
        var tagIdx = -1; var descIdx = -1; var kwIdx = -1; var rpmIdx = -1
        var voltIdx = -1; var ampsIdx = -1; var frameIdx = -1; var makeIdx = -1
        var deIdx = -1; var ndeIdx = -1

        for (r in 0 until minOf(rows.size, 10)) {
            val row = rows[r]
            var fTag = -1; var fDesc = -1
            row.forEachIndexed { c, raw ->
                val h = raw.lowercase(Locale.ROOT).trim()
                when {
                    h.contains("tag") -> fTag = c
                    h.contains("desc") || h.contains("equipment name") || h == "name" || h.contains("اسم المعد") -> fDesc = c
                    h == "kw" || h.contains("power") -> kwIdx = c
                    h == "rpm" || h.contains("speed") -> rpmIdx = c
                    h == "v" || h.contains("volt") -> voltIdx = c
                    h == "a" || h.contains("amp") -> ampsIdx = c
                    h.contains("frame") -> frameIdx = c
                    h.contains("make") || h.contains("brand") -> makeIdx = c
                    h == "de" || h.contains("bearing de") -> deIdx = c
                    h == "nde" || h.contains("bearing nde") -> ndeIdx = c
                }
            }
            if (fTag >= 0) {
                headerRowIdx = r; tagIdx = fTag; descIdx = if (fDesc >= 0) fDesc else fTag + 1
                break
            }
        }

        if (headerRowIdx < 0) {
            tagIdx = 0; descIdx = 1; kwIdx = 2; voltIdx = 3; rpmIdx = 4; makeIdx = 5
        }

        val result = mutableListOf<EquipmentItem>()
        for (r in (headerRowIdx + 1) until rows.size) {
            val row = rows[r]
            val tag = cell(row, tagIdx)
            if (tag.isEmpty() || tag.equals("motor tag", true) || tag.equals("tag", true)) continue
            result.add(
                EquipmentItem(
                    tag = tag,
                    description = cell(row, descIdx),
                    kw = cell(row, kwIdx),
                    rpm = cell(row, rpmIdx),
                    voltage = cell(row, voltIdx),
                    amps = cell(row, ampsIdx),
                    frame = cell(row, frameIdx),
                    make = cell(row, makeIdx),
                    bearingDe = cell(row, deIdx),
                    bearingNde = cell(row, ndeIdx),
                ),
            )
        }
        return result
    }

    // ---------- Shift Schedule Matrix Importer & Exporter ----------

    data class ShiftImportResult(
        val detectedCycle: ShiftCycle,
        val records: List<AttendanceRecord>,
        val newEmployees: List<Employee>,
        val updatedAreaEmployees: List<Employee>,
        val daysMatched: Int,
        val summary: String,
    )

    private val MONTH_NAMES = listOf(
        "january" to Calendar.JANUARY, "jan" to Calendar.JANUARY,
        "february" to Calendar.FEBRUARY, "feb" to Calendar.FEBRUARY,
        "march" to Calendar.MARCH, "mar" to Calendar.MARCH,
        "april" to Calendar.APRIL, "apr" to Calendar.APRIL,
        "may" to Calendar.MAY,
        "june" to Calendar.JUNE, "jun" to Calendar.JUNE,
        "july" to Calendar.JULY, "jul" to Calendar.JULY,
        "august" to Calendar.AUGUST, "aug" to Calendar.AUGUST,
        "september" to Calendar.SEPTEMBER, "sep" to Calendar.SEPTEMBER, "sept" to Calendar.SEPTEMBER,
        "october" to Calendar.OCTOBER, "oct" to Calendar.OCTOBER,
        "november" to Calendar.NOVEMBER, "nov" to Calendar.NOVEMBER,
        "december" to Calendar.DECEMBER, "dec" to Calendar.DECEMBER,
    )

    private fun detectCycleFromRows(rows: List<List<String>>, fallbackCycle: ShiftCycle): ShiftCycle {
        val yearRegex = Regex("\\b(20\\d{2})\\b")
        for (r in 0 until minOf(rows.size, 6)) {
            val joined = rows[r].joinToString(" ").lowercase(Locale.ROOT)
            val yearMatch = yearRegex.find(joined)?.groupValues?.get(1)?.toIntOrNull()
            val monthEntry = MONTH_NAMES.firstOrNull { (name, _) ->
                Regex("\\b$name\\b").containsMatchIn(joined)
            }
            if (yearMatch != null && monthEntry != null) {
                return ShiftCycle.forTargetMonth(yearMatch, monthEntry.second)
            }
        }
        return fallbackCycle
    }

    fun extractShiftSchedule(
        rows: List<List<String>>,
        fallbackCycle: ShiftCycle,
        existingEmployees: List<Employee>,
    ): ShiftImportResult {
        if (rows.isEmpty()) {
            return ShiftImportResult(
                detectedCycle = fallbackCycle,
                records = emptyList(),
                newEmployees = emptyList(),
                updatedAreaEmployees = emptyList(),
                daysMatched = 0,
                summary = "The selected file is empty.",
            )
        }

        val cycle = detectCycleFromRows(rows, fallbackCycle)
        val empByCode = existingEmployees.associateBy { it.codeNo.trim().lowercase(Locale.ROOT) }.toMutableMap()
        val empBySap = existingEmployees.filter { it.sapNo.isNotBlank() }
            .associateBy { it.sapNo.trim().lowercase(Locale.ROOT) }.toMutableMap()
        val empByName = existingEmployees.associateBy { it.name.trim().lowercase(Locale.ROOT) }.toMutableMap()

        // 1. Try horizontal matrix format (No | Sap.No | Code No | Name | 25/26..31, 1..25)
        var headerRowIdx = -1
        var sapIdx = -1
        var codeIdx = -1
        var nameIdx = -1
        var dayColumns: List<Pair<Int, String>> = emptyList() // colIndex -> YYYY-MM-DD

        for (r in 0 until minOf(rows.size, 12)) {
            val row = rows[r]
            var fSap = -1
            var fCode = -1
            var fName = -1
            val dayHits = mutableListOf<Pair<Int, Int>>() // colIndex -> day number (1..31)

            row.forEachIndexed { c, raw ->
                val clean = raw.trim().replace(Regex("\\.0+$"), "")
                val h = clean.lowercase(Locale.ROOT)
                when {
                    h.isEmpty() -> Unit
                    h.contains("sap") -> fSap = c
                    h.contains("code") || h.contains("كود") || h == "emp id" || h == "emp no" -> fCode = c
                    h.contains("name") || h.contains("اسم") -> fName = c
                    else -> {
                        val num = clean.toIntOrNull()
                        if (num != null && num in 1..31) {
                            dayHits.add(c to num)
                        }
                    }
                }
            }

            // A matrix header has at least 10 day columns (25..31, 1..25)
            if (dayHits.size >= 10 && (fName >= 0 || fCode >= 0 || fSap >= 0)) {
                headerRowIdx = r
                sapIdx = fSap
                codeIdx = fCode
                nameIdx = fName

                // Map day columns sequentially onto the 25th→25th cycle
                val mapped = mutableListOf<Pair<Int, String>>()
                val dayNumCounts = mutableMapOf<Int, Int>()
                val sortedHits = dayHits.sortedBy { it.first }
                var passedRollover = false
                var prevNum = -1
                sortedHits.forEach { (colIdx, dayNum) ->
                    if (prevNum in 25..31 && dayNum < prevNum) {
                        passedRollover = true
                    }
                    prevNum = dayNum
                    val target = if (!passedRollover && dayNum >= 25 && dayNum <= cycle.daysInStartMonth) {
                        cycle.days.firstOrNull {
                            it.dayOfMonth == dayNum && it.dateKey.startsWith(cycle.startDateKey.take(7))
                        }
                    } else if (passedRollover) {
                        cycle.days.firstOrNull {
                            it.dayOfMonth == dayNum && it.dateKey.startsWith(cycle.endDateKey.take(7))
                        }
                    } else {
                        // Fallback: pick matching dayOfMonth occurrence (first or second occurrence of 25)
                        val seen = dayNumCounts.getOrDefault(dayNum, 0)
                        val matches = cycle.days.filter { it.dayOfMonth == dayNum }
                        matches.getOrNull(seen) ?: matches.firstOrNull()
                    }
                    dayNumCounts[dayNum] = (dayNumCounts[dayNum] ?: 0) + 1
                    if (target != null) {
                        mapped.add(colIdx to target.dateKey)
                    }
                }
                dayColumns = mapped
                break
            }
        }

        if (headerRowIdx >= 0 && dayColumns.isNotEmpty()) {
            val records = mutableListOf<AttendanceRecord>()
            val newEmployees = mutableListOf<Employee>()
            val updatedAreaEmployees = mutableListOf<Employee>()
            var currentArea = ""
            val matchedDates = mutableSetOf<String>()

            for (r in (headerRowIdx + 1) until rows.size) {
                val row = rows[r]
                val nonEmpty = row.filter { it.isNotBlank() }
                if (nonEmpty.isEmpty()) continue

                // Detect section header rows (e.g. "Area - A1 (Crushers...)", "Area - A2...", "Rewinding Workshop", "Shift Staff")
                val rowJoined = nonEmpty.joinToString(" ").trim()
                val lowJoined = rowJoined.lowercase(Locale.ROOT)
                val looksLikeSection =
                    (lowJoined.startsWith("area") ||
                        lowJoined.contains("rewinding workshop") ||
                        lowJoined == "shift staff" ||
                        (lowJoined.contains("crusher") && lowJoined.contains("kiln"))) &&
                        cell(row, codeIdx).replace(Regex("\\.0+$"), "").toIntOrNull() == null
                if (looksLikeSection) {
                    currentArea = when {
                        lowJoined.contains("a1") || lowJoined.contains("crusher") || lowJoined.contains("kiln") -> "A1 (Crushers & Kiln)"
                        lowJoined.contains("a2") || lowJoined.contains("raw mill") -> "A2 (Raw Mill)"
                        lowJoined.contains("rewinding") || lowJoined.contains("workshop") -> "Rewinding Workshop"
                        lowJoined.contains("shift staff") -> "Shift Staff"
                        else -> rowJoined
                    }
                    continue
                }

                // Skip weekday label row (Sat, Sun, Mon...) or signature footer rows
                if (lowJoined.startsWith("sat sun") ||
                    lowJoined.startsWith("sun mon") ||
                    lowJoined.contains("section head") ||
                    lowJoined.contains("elect manager") ||
                    lowJoined.contains("shift schedule")
                ) {
                    continue
                }

                var code = cell(row, codeIdx).replace(Regex("\\.0+$"), "").trim()
                val sap = cell(row, sapIdx).replace(Regex("\\.0+$"), "").trim()
                val name = cell(row, nameIdx).trim()

                if (code.isEmpty() && sap.isNotEmpty()) code = sap
                if (code.isEmpty() && name.isEmpty()) continue
                if (code.equals("code", true) || code.equals("code no", true) || name.equals("name", true)) continue

                // Match employee by Code, then SAP, then Name
                val existing = empByCode[code.lowercase(Locale.ROOT)]
                    ?: (if (sap.isNotEmpty()) empBySap[sap.lowercase(Locale.ROOT)] else null)
                    ?: (if (name.isNotEmpty()) empByName[name.lowercase(Locale.ROOT)] else null)

                val resolvedCode = existing?.codeNo ?: code
                if (resolvedCode.isBlank()) continue

                if (existing == null && name.isNotBlank()) {
                    val created = Employee(
                        codeNo = resolvedCode,
                        sapNo = sap,
                        name = name,
                        jobTitle = if (name.contains("specialist", true)) "Specialist" else if (name.contains("engineer", true)) "Engineer" else "Technician",
                        area = currentArea,
                    )
                    newEmployees.add(created)
                    empByCode[resolvedCode.lowercase(Locale.ROOT)] = created
                } else if (existing != null && currentArea.isNotBlank() && existing.area.isBlank()) {
                    val updated = existing.copy(area = currentArea)
                    updatedAreaEmployees.add(updated)
                    empByCode[existing.codeNo.lowercase(Locale.ROOT)] = updated
                }

                dayColumns.forEach { (colIdx, dateKey) ->
                    val token = cell(row, colIdx)
                    val parsedStatus = AttendanceStatus.fromExcelToken(token) ?: return@forEach
                    matchedDates.add(dateKey)
                    records.add(
                        AttendanceRecord(
                            employeeCode = resolvedCode,
                            attendanceDate = dateKey,
                            status = parsedStatus.key,
                            notes = "Imported from Excel",
                        ),
                    )
                }
            }

            return ShiftImportResult(
                detectedCycle = cycle,
                records = records,
                newEmployees = newEmployees,
                updatedAreaEmployees = updatedAreaEmployees,
                daysMatched = matchedDates.size,
                summary = "Imported ${records.size} entries across ${matchedDates.size} days (${cycle.label})" +
                    (if (newEmployees.isNotEmpty()) " • +${newEmployees.size} new staff" else ""),
            )
        }

        // 2. Fallback: vertical flat format (Code | Date | Status | Notes)
        var vHeader = -1
        var vCode = -1
        var vDate = -1
        var vStatus = -1
        var vNotes = -1
        for (r in 0 until minOf(rows.size, 8)) {
            val row = rows[r]
            var fc = -1; var fd = -1; var fs = -1; var fn = -1
            row.forEachIndexed { c, raw ->
                val h = raw.lowercase(Locale.ROOT).trim()
                when {
                    h.contains("code") || h.contains("كود") || h == "emp" -> fc = c
                    h.contains("date") || h.contains("تاريخ") -> fd = c
                    h.contains("status") || h.contains("shift") || h.contains("حالة") || h.contains("وردية") -> fs = c
                    h.contains("note") || h.contains("ملاحظ") -> fn = c
                }
            }
            if (fc >= 0 && fd >= 0 && fs >= 0) {
                vHeader = r; vCode = fc; vDate = fd; vStatus = fs; vNotes = fn
                break
            }
        }
        if (vHeader >= 0) {
            val records = mutableListOf<AttendanceRecord>()
            val dates = mutableSetOf<String>()
            for (r in (vHeader + 1) until rows.size) {
                val row = rows[r]
                val code = cell(row, vCode).replace(Regex("\\.0+$"), "")
                val dateStr = cell(row, vDate)
                val status = AttendanceStatus.fromExcelToken(cell(row, vStatus)) ?: continue
                if (code.isBlank() || dateStr.isBlank()) continue
                dates.add(dateStr)
                records.add(
                    AttendanceRecord(
                        employeeCode = code,
                        attendanceDate = dateStr,
                        status = status.key,
                        notes = cell(row, vNotes).ifBlank { "Imported from Excel" },
                    ),
                )
            }
            return ShiftImportResult(
                detectedCycle = cycle,
                records = records,
                newEmployees = emptyList(),
                updatedAreaEmployees = emptyList(),
                daysMatched = dates.size,
                summary = "Imported ${records.size} flat attendance entries (${dates.size} dates).",
            )
        }

        return ShiftImportResult(
            detectedCycle = fallbackCycle,
            records = emptyList(),
            newEmployees = emptyList(),
            updatedAreaEmployees = emptyList(),
            daysMatched = 0,
            summary = "Could not detect shift schedule columns. Use the template format (Sap.No, Code No, Name, 25..31, 1..25).",
        )
    }

    /**
     * Generates a UTF-8 BOM CSV file matching the plant's Excel shift schedule layout
     * (25th → 25th, automatically sized for 28/29/30/31-day months).
     */
    fun exportShiftScheduleCsv(
        cycle: ShiftCycle,
        employees: List<Employee>,
        recordsByKey: Map<Pair<String, String>, AttendanceRecord>,
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // Excel UTF-8 BOM
        sb.append("Shift Schedule For ${cycle.label} (${cycle.startDateKey} to ${cycle.endDateKey})\n")

        // Header Row 1: Day numbers
        val headerCols = mutableListOf("No", "Sap.No", "Code No", "Name")
        cycle.days.forEach { headerCols.add(it.dayOfMonth.toString()) }
        sb.append(headerCols.joinToString(",") { csvEscape(it) }).append('\n')

        // Header Row 2: Weekdays
        val weekdayCols = mutableListOf("", "", "", "")
        cycle.days.forEach { weekdayCols.add(it.weekdayShort) }
        sb.append(weekdayCols.joinToString(",") { csvEscape(it) }).append('\n')

        val grouped = employees.groupBy { ShiftCycle.areaGroupOrder(it.area) }.toSortedMap()
        var seq = 1
        grouped.forEach { (_, list) ->
            val sectionTitle = ShiftCycle.areaDisplayTitle(list.firstOrNull()?.area.orEmpty())
            sb.append(csvEscape(sectionTitle)).append('\n')
            list.forEach { emp ->
                val rowCols = mutableListOf(seq.toString(), emp.sapNo, emp.codeNo, emp.name)
                cycle.days.forEach { day ->
                    val rec = recordsByKey[emp.codeNo to day.dateKey]
                    val code = AttendanceStatus.fromStored(rec?.status)?.shortCode ?: ""
                    rowCols.add(code)
                }
                sb.append(rowCols.joinToString(",") { csvEscape(it) }).append('\n')
                seq++
            }
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuote) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
