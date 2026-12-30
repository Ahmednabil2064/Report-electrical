package com.example.report.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The 8 plant attendance & shift statuses requested for roster scheduling
 * and daily maintenance reporting.
 */
enum class AttendanceStatus(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val shortCode: String,
    val colorHex: Long,
    val bgColorHex: Long,
    val icon: ImageVector,
    val isAlert: Boolean = false,
    val isWorking: Boolean = false,
) {
    SHIFT_A(
        key = "Shift A",
        labelEn = "Shift A",
        labelAr = "وردية A",
        shortCode = "A",
        colorHex = 0xFF0284C7,
        bgColorHex = 0xFFE0F2FE,
        icon = Icons.Outlined.WbSunny,
        isWorking = true,
    ),
    SHIFT_B(
        key = "Shift B",
        labelEn = "Shift B",
        labelAr = "وردية B",
        shortCode = "B",
        colorHex = 0xFFD97706,
        bgColorHex = 0xFFFEF3C7,
        icon = Icons.Outlined.WbTwilight,
        isWorking = true,
    ),
    SHIFT_C(
        key = "Shift C",
        labelEn = "Shift C",
        labelAr = "وردية C",
        shortCode = "C",
        colorHex = 0xFF7C3AED,
        bgColorHex = 0xFFEDE9FE,
        icon = Icons.Outlined.NightsStay,
        isWorking = true,
    ),
    REST(
        key = "Rest",
        labelEn = "Rest",
        labelAr = "رست",
        shortCode = "R",
        colorHex = 0xFF475569,
        bgColorHex = 0xFFF1F5F9,
        icon = Icons.Outlined.Bedtime,
    ),
    LEAVE(
        key = "Leave",
        labelEn = "Leave",
        labelAr = "إجازة",
        shortCode = "L",
        colorHex = 0xFF0D9488,
        bgColorHex = 0xFFCCFBF1,
        icon = Icons.Outlined.BeachAccess,
    ),
    SICK_LEAVE(
        key = "Sick Leave",
        labelEn = "Sick Leave",
        labelAr = "مرضية",
        shortCode = "S",
        colorHex = 0xFFEA580C,
        bgColorHex = 0xFFFFEDD5,
        icon = Icons.Outlined.LocalHospital,
        isAlert = true,
    ),
    ABSENT(
        key = "Absent",
        labelEn = "Absent",
        labelAr = "غياب",
        shortCode = "AB",
        colorHex = 0xFFDC2626,
        bgColorHex = 0xFFFEE2E2,
        icon = Icons.Outlined.Cancel,
        isAlert = true,
    ),
    NOT_REPORTED(
        key = "Not Reported",
        labelEn = "Not Reported",
        labelAr = "لم يقم بالابلاغ",
        shortCode = "NR",
        colorHex = 0xFFBE123C,
        bgColorHex = 0xFFFFE4E6,
        icon = Icons.Outlined.HelpOutline,
        isAlert = true,
    );

    val color: Color get() = Color(colorHex)
    val bgColor: Color get() = Color(bgColorHex)

    companion object {
        fun fromStored(raw: String?): AttendanceStatus? {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return null
            val low = cleaned.lowercase(Locale.ROOT)
            // Exact key / code / Arabic / English match
            entries.firstOrNull {
                it.key.equals(cleaned, ignoreCase = true) ||
                    it.labelEn.equals(cleaned, ignoreCase = true) ||
                    it.shortCode.equals(cleaned, ignoreCase = true) ||
                    it.labelAr == cleaned
            }?.let { return it }

            return when {
                low == "a" || low.contains("shift a") || low.contains("وردية a") || low == "present" || low == "p" || low == "day" || low == "d" || low == "present on rest day" -> SHIFT_A
                low == "b" || low.contains("shift b") || low.contains("وردية b") || low == "evening" || low == "e" || low == "afternoon" -> SHIFT_B
                low == "c" || low.contains("shift c") || low.contains("وردية c") || low == "night" || low == "n" || low == "shift change" -> SHIFT_C
                low == "r" || low == "off" || low == "w/o" || low == "wo" || low.contains("rest") || low.contains("رست") || low.contains("راحه") || low.contains("راحة") -> REST
                low == "l" || low == "al" || low == "lv" || low == "v" || low == "vac" || low == "el" || low == "cl" ||
                    low.contains("annual") || low.contains("leave") && !low.contains("sick") ||
                    low.contains("اجاز") || low.contains("إجاز") -> LEAVE
                low == "s" || low == "sl" || low == "ml" || low == "med" || low.contains("sick") || low.contains("مرض") -> SICK_LEAVE
                low == "ab" || low == "abs" || low == "x" || low.contains("absent") || low.contains("غياب") || low.contains("غائب") -> ABSENT
                low == "nr" || low == "n/r" || low == "unr" || low == "u" || low == "na" ||
                    low.contains("not report") || low.contains("no report") || low.contains("لم يقم") || low.contains("ابلاغ") || low.contains("إبلاغ") -> NOT_REPORTED
                else -> null
            }
        }

        fun fromExcelToken(raw: String): AttendanceStatus? = fromStored(raw)
    }
}

data class ShiftCycleDay(
    val dateKey: String,       // YYYY-MM-DD
    val dayOfMonth: Int,       // 25..31, 1..25
    val weekdayShort: String,  // Sat, Sun, ...
    val isFriday: Boolean,
    val isWeekend: Boolean,
)

/**
 * Monthly roster cycle running from the 25th of [startYear]-[startMonth]
 * through the 25th of the following month (inclusive).
 * Automatically adapts to 28, 29 (leap), 30, and 31-day months!
 */
data class ShiftCycle(
    val startYear: Int,
    val startMonth: Int, // 0-indexed (Calendar.JANUARY == 0)
) {
    val endYear: Int
    val endMonth: Int
    val startDateKey: String
    val endDateKey: String
    val label: String
    val daysInStartMonth: Int
    val days: List<ShiftCycleDay>

    init {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFmt = SimpleDateFormat("EEE", Locale.US)
        val monthYearFmt = SimpleDateFormat("MMM yyyy", Locale.US)

        val startCal = Calendar.getInstance().apply {
            clear()
            set(startYear, startMonth, 25, 12, 0, 0)
        }
        daysInStartMonth = startCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val endCal = Calendar.getInstance().apply {
            clear()
            val nm = if (startMonth == 11) 0 else startMonth + 1
            val ny = if (startMonth == 11) startYear + 1 else startYear
            set(ny, nm, 25, 12, 0, 0)
        }
        endYear = endCal.get(Calendar.YEAR)
        endMonth = endCal.get(Calendar.MONTH)
        startDateKey = dateFmt.format(startCal.time)
        endDateKey = dateFmt.format(endCal.time)
        label = "${monthYearFmt.format(endCal.time)} Cycle"

        val built = mutableListOf<ShiftCycleDay>()
        val cursor = startCal.clone() as Calendar
        while (cursor.timeInMillis <= endCal.timeInMillis) {
            val dow = cursor.get(Calendar.DAY_OF_WEEK)
            built.add(
                ShiftCycleDay(
                    dateKey = dateFmt.format(cursor.time),
                    dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                    weekdayShort = weekdayFmt.format(cursor.time),
                    isFriday = dow == Calendar.FRIDAY,
                    isWeekend = dow == Calendar.FRIDAY,
                ),
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        days = built
    }

    fun previous(): ShiftCycle {
        val pm = if (startMonth == 0) 11 else startMonth - 1
        val py = if (startMonth == 0) startYear - 1 else startYear
        return ShiftCycle(py, pm)
    }

    fun next(): ShiftCycle {
        val nm = if (startMonth == 11) 0 else startMonth + 1
        val ny = if (startMonth == 11) startYear + 1 else startYear
        return ShiftCycle(ny, nm)
    }

    val rangeLabel: String
        get() = "$startDateKey → $endDateKey"

    val daysCountBadge: String
        get() = "${days.size} days (${daysInStartMonth}-day month)"

    companion object {
        fun containing(millis: Long): ShiftCycle {
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val m = cal.get(Calendar.MONTH)
            val y = cal.get(Calendar.YEAR)
            return if (day >= 25) {
                ShiftCycle(y, m)
            } else {
                val pm = if (m == 0) 11 else m - 1
                val py = if (m == 0) y - 1 else y
                ShiftCycle(py, pm)
            }
        }

        fun forTargetMonth(year: Int, monthZeroIndexed: Int): ShiftCycle {
            // A "January 2027" roster starts Dec 25, 2026 and ends Jan 25, 2027
            val pm = if (monthZeroIndexed == 0) 11 else monthZeroIndexed - 1
            val py = if (monthZeroIndexed == 0) year - 1 else year
            return ShiftCycle(py, pm)
        }

        fun current(): ShiftCycle = containing(System.currentTimeMillis())

        fun isAreaA1Employee(employee: Employee): Boolean {
            val area = employee.area.lowercase(Locale.ROOT)
            return area.contains("a1") || area.contains("crusher") || area.contains("kiln") || area.contains("كسار") || area.contains("فرن")
        }

        fun areaGroupOrder(area: String): Int {
            val a = area.lowercase(Locale.ROOT)
            return when {
                a.contains("a1") || a.contains("crusher") || a.contains("kiln") -> 0
                a.contains("a2") || a.contains("raw mill") || a.contains("cement mill") -> 1
                a.contains("rewinding") || a.contains("workshop") -> 2
                a.contains("shift") || a.contains("general") -> 3
                else -> 4
            }
        }

        fun areaDisplayTitle(area: String): String {
            val a = area.lowercase(Locale.ROOT)
            return when {
                a.contains("a1") || a.contains("crusher") || a.contains("kiln") ->
                    "Area - A1 (Crushers, Kiln, Cooler & Coal Mill)"
                a.contains("a2") || a.contains("raw mill") || a.contains("cement mill") ->
                    "Area - A2 (Raw Mill, Bag House & Cement Mill)"
                a.contains("rewinding") || a.contains("workshop") ->
                    "Rewinding Workshop"
                a.contains("shift") || a.contains("general") ->
                    "Shift Staff"
                area.isBlank() -> "Other Staff"
                else -> area
            }
        }

        /**
         * Generates shift attendance records for [targetCycle] based on:
         * - Previous cycle records for each employee (continues repeating shift rotation seamlessly!), OR
         * - Standard plant pattern (Area A1/A2/Workshop: Shift A with Friday Rest;
         *   Rotating Shift Staff: 6-day repeating A/B/C/R pattern staggered by team group).
         */
        fun generateCycleRecords(
            employees: List<Employee>,
            targetCycle: ShiftCycle,
            previousCycleRecords: Map<String, List<AttendanceRecord>>,
            existingTargetKeys: Set<Pair<String, String>> = emptySet(),
            overwriteExisting: Boolean = false,
        ): List<AttendanceRecord> {
            val output = mutableListOf<AttendanceRecord>()
            val shiftStaffIndex = mutableMapOf<String, Int>()
            var sIdx = 0
            employees.filter { areaGroupOrder(it.area) >= 3 }.forEach {
                shiftStaffIndex[it.codeNo] = sIdx++
            }

            // Standard 28-day / 4-week rotating 3-shift schedule for cement plant Shift Staff
            val rotatingPattern = listOf(
                AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A,
                AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A, AttendanceStatus.REST,
                AttendanceStatus.REST,
                AttendanceStatus.SHIFT_B, AttendanceStatus.SHIFT_B, AttendanceStatus.SHIFT_B,
                AttendanceStatus.SHIFT_B, AttendanceStatus.SHIFT_B, AttendanceStatus.REST,
                AttendanceStatus.REST,
                AttendanceStatus.SHIFT_C, AttendanceStatus.SHIFT_C, AttendanceStatus.SHIFT_C,
                AttendanceStatus.SHIFT_C, AttendanceStatus.SHIFT_C, AttendanceStatus.REST,
                AttendanceStatus.REST,
                AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A,
                AttendanceStatus.SHIFT_A, AttendanceStatus.SHIFT_A, AttendanceStatus.REST,
                AttendanceStatus.REST,
            )

            // Reference epoch day so rotations continue identically across 28/29/30/31-day months
            val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

            employees.forEach { emp ->
                val prevRows = previousCycleRecords[emp.codeNo]
                    .orEmpty()
                    .sortedBy { it.attendanceDate }
                    .mapNotNull { rec ->
                        AttendanceStatus.fromStored(rec.status)?.takeIf {
                            it == AttendanceStatus.SHIFT_A ||
                                it == AttendanceStatus.SHIFT_B ||
                                it == AttendanceStatus.SHIFT_C ||
                                it == AttendanceStatus.REST
                        }?.let { rec.attendanceDate to it }
                    }

                val isRotatingShift = areaGroupOrder(emp.area) >= 3 ||
                    prevRows.any { it.second == AttendanceStatus.SHIFT_B || it.second == AttendanceStatus.SHIFT_C }

                // Determine default offset from previous cycle end or employee area
                val lastShiftStatus = prevRows.lastOrNull()?.second
                val baseOffset = when {
                    emp.area.contains("Shift B", ignoreCase = true) -> 7
                    emp.area.contains("Shift C", ignoreCase = true) -> 14
                    emp.area.contains("General", ignoreCase = true) -> 5
                    emp.area.contains("Shift A", ignoreCase = true) -> 0
                    else -> ((shiftStaffIndex[emp.codeNo] ?: 0) * 3) % rotatingPattern.size
                }

                // If previous cycle ended with a clear rotating status, align rotation phase to continue smoothly
                val alignedOffset = if (isRotatingShift && prevRows.size >= 4) {
                    val tailSeq = prevRows.takeLast(minOf(7, prevRows.size)).map { it.second }
                    findBestRotationEndOffset(rotatingPattern, tailSeq) ?: baseOffset
                } else if (isRotatingShift && lastShiftStatus != null) {
                    when (lastShiftStatus) {
                        AttendanceStatus.SHIFT_A -> 2
                        AttendanceStatus.SHIFT_B -> 9
                        AttendanceStatus.SHIFT_C -> 16
                        else -> baseOffset
                    }
                } else {
                    baseOffset
                }

                targetCycle.days.forEachIndexed { dayIndex, day ->
                    val key = emp.codeNo to day.dateKey
                    if (!overwriteExisting && key in existingTargetKeys) return@forEachIndexed

                    val status = if (isRotatingShift) {
                        val patIdx = (alignedOffset + dayIndex) % rotatingPattern.size
                        rotatingPattern[patIdx]
                    } else {
                        // Day-shift plant teams (Area A1 Crushers/Kiln, Area A2, Rewinding Workshop):
                        // Work Shift A, weekly rest on Friday (R)
                        if (day.isFriday) AttendanceStatus.REST else AttendanceStatus.SHIFT_A
                    }

                    output.add(
                        AttendanceRecord(
                            employeeCode = emp.codeNo,
                            attendanceDate = day.dateKey,
                            status = status.key,
                            notes = "Auto-generated (${targetCycle.label})",
                        ),
                    )
                }
            }
            return output
        }

        private fun findBestRotationEndOffset(
            pattern: List<AttendanceStatus>,
            tail: List<AttendanceStatus>,
        ): Int? {
            if (tail.isEmpty()) return null
            var bestScore = -1
            var bestNext = 0
            val n = pattern.size
            for (start in 0 until n) {
                var matches = 0
                for (k in tail.indices) {
                    if (pattern[(start + k) % n] == tail[k]) matches++
                }
                if (matches > bestScore) {
                    bestScore = matches
                    bestNext = (start + tail.size) % n
                }
            }
            return if (bestScore >= maxOf(2, tail.size / 2)) bestNext else null
        }

        fun formatShortDate(dateKey: String): String = try {
            val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("dd MMM", Locale.US)
            val d: Date = inFmt.parse(dateKey) ?: return dateKey
            outFmt.format(d)
        } catch (_: Exception) {
            dateKey
        }
    }
}
