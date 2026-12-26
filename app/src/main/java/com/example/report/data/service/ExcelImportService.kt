package com.example.report.data.service

import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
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
}
