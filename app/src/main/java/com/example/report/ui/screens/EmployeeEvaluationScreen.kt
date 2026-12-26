package com.example.report.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AssignmentLate
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.Employee
import com.example.report.data.model.EmployeeEvaluation
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.WorkType
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmployeePickerSheet
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class EvalPeriod(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    LAST_30("Last 30 Days"),
    CUSTOM("Custom Range"),
}

private val ATTENDANCE_STATUSES = listOf(
    "Present",
    "Absent",
    "Sick Leave",
    "Annual Leave",
    "Shift Change",
    "Rest",
    "Present on Rest Day",
)

private val SHIFTS = listOf("A", "B", "C", "Day")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EmployeeEvaluationScreen(
    employees: List<Employee>,
    refreshToken: Int,
    repository: MaintenanceRepository,
    pdfService: PdfService,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    var codeQuery by remember { mutableStateOf("") }
    var selectedEmployee by remember { mutableStateOf<Employee?>(null) }
    var showEmployeePicker by remember { mutableStateOf(false) }

    var period by remember { mutableStateOf(EvalPeriod.ALL_TIME) }
    var customStart by remember { mutableStateOf<String?>(null) }
    var customEnd by remember { mutableStateOf<String?>(null) }
    var filterWorkType by remember { mutableStateOf<WorkType?>(null) }

    var allReports by remember { mutableStateOf<List<MaintenanceReport>>(emptyList()) }
    var attendanceSummary by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var attendanceRows by remember { mutableStateOf<List<AttendanceRecord>>(emptyList()) }

    var ratingScore by remember { mutableIntStateOf(0) }
    var notesText by remember { mutableStateOf("") }
    var evalSavedAt by remember { mutableStateOf<String?>(null) }
    var savingEval by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    var attDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var attStatus by remember { mutableStateOf("Present") }
    var attStatusMenu by remember { mutableStateOf(false) }
    var shiftFrom by remember { mutableStateOf("") }
    var shiftFromMenu by remember { mutableStateOf(false) }
    var shiftTo by remember { mutableStateOf("") }
    var shiftToMenu by remember { mutableStateOf(false) }

    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    fun fromDateFor(p: EvalPeriod): String? = when (p) {
        EvalPeriod.ALL_TIME -> null
        EvalPeriod.THIS_MONTH -> {
            val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
            fmt.format(c.time)
        }
        EvalPeriod.LAST_30 -> {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }
            fmt.format(c.time)
        }
        EvalPeriod.CUSTOM -> customStart
    }

    fun toDateFor(p: EvalPeriod): String? = if (p == EvalPeriod.CUSTOM) customEnd else null

    val periodLabel = if (period == EvalPeriod.CUSTOM && customStart != null && customEnd != null) {
        "$customStart to $customEnd"
    } else {
        period.label
    }

    suspend fun loadData(emp: Employee, p: EvalPeriod = period) {
        loading = true
        val from = fromDateFor(p)
        val to = toDateFor(p)
        allReports = repository.getReportsByEmployee(emp.codeNo, emp.sapNo, from, to)
        val eval = repository.getEvaluation(emp.codeNo)
        ratingScore = eval?.score ?: 0
        notesText = eval?.notes.orEmpty()
        evalSavedAt = eval?.updatedAt
        attendanceSummary = repository.getAttendanceSummary(emp.codeNo, from, to)
        attendanceRows = repository.getAttendance(emp.codeNo, from, to)
        loading = false
    }

    LaunchedEffect(refreshToken) {
        selectedEmployee?.let { loadData(it) }
    }

    val filteredReports = remember(allReports, filterWorkType) {
        if (filterWorkType == null) allReports else allReports.filter { it.workType == filterWorkType }
    }

    val techEntries = remember(allReports, selectedEmployee) {
        val code = selectedEmployee?.codeNo?.lowercase(Locale.ROOT) ?: return@remember emptyList()
        allReports.flatMap { it.technicians }.filter { it.codeNo.lowercase(Locale.ROOT) == code }
    }

    val avgWorkScore = remember(techEntries) {
        if (techEntries.isEmpty()) null else techEntries.map { it.performanceScore }.average()
    }
    val avgSafety = remember(techEntries) {
        if (techEntries.isEmpty()) 0 else techEntries.map { it.safetyCompliance }.average().roundToInt()
    }
    val avgInstructions = remember(techEntries) {
        if (techEntries.isEmpty()) 0 else techEntries.map { it.instructionCompliance }.average().roundToInt()
    }
    val avgHousekeeping = remember(techEntries) {
        if (techEntries.isEmpty()) 0 else techEntries.map { it.housekeepingCompliance }.average().roundToInt()
    }

    fun pickDate(initialMillis: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                onPicked(Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun exportPdf(directWhatsApp: Boolean) {
        val emp = selectedEmployee ?: return
        scope.launch {
            val eval = EmployeeEvaluation(emp.codeNo, ratingScore, notesText.trim(), evalSavedAt.orEmpty())
            val file = pdfService.generateEmployeeEvaluationPdf(
                employee = emp,
                reports = filteredReports,
                allEmployeeReports = allReports,
                periodLabel = periodLabel,
                filterWorkType = filterWorkType,
                evaluation = eval,
            )
            val msg = "Employee Evaluation — ${emp.name} (Code: ${emp.codeNo}) • $periodLabel • ${allReports.size} jobs."
            if (directWhatsApp) {
                pdfService.sharePdfToWhatsApp(file, msg)
            } else {
                pdfSheetFile = file
            }
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Employee Evaluation",
                subtitle = "NCC • Performance & Work Type Analysis",
                actions = {
                    IconButton(
                        onClick = { exportPdf(false) },
                        enabled = selectedEmployee != null,
                        modifier = Modifier.testTag("eval_export_pdf_button"),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export PDF / Share")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Employee Lookup Card
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Enter Employee Code (or SAP No.)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMuted)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = codeQuery,
                                    onValueChange = { valStr ->
                                        codeQuery = valStr
                                        val q = valStr.trim().lowercase(Locale.ROOT)
                                        val match = employees.firstOrNull {
                                            it.codeNo.lowercase(Locale.ROOT) == q ||
                                                (it.sapNo.isNotBlank() && it.sapNo.lowercase(Locale.ROOT) == q)
                                        }
                                        if (match != null) {
                                            selectedEmployee = match
                                            scope.launch { loadData(match) }
                                        } else {
                                            selectedEmployee = null
                                            allReports = emptyList()
                                        }
                                    },
                                    label = { Text("Code / SAP") },
                                    placeholder = { Text("e.g. 1157") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .width(136.dp)
                                        .testTag("eval_code_input"),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                FilledTonalButton(
                                    onClick = { showEmployeePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("eval_browse_staff_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Browse Staff List", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            selectedEmployee?.let { emp ->
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.Primary.copy(alpha = 0.06f))
                                        .border(1.dp, AppColors.Primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(AppColors.Primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(emp.codeNo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(emp.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                                        val meta = listOfNotNull(
                                            emp.jobTitle.takeIf { it.isNotBlank() },
                                            emp.sapNo.takeIf { it.isNotBlank() }?.let { "SAP: $it" },
                                            emp.area.takeIf { it.isNotBlank() },
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) Text(meta, fontSize = 12.sp, color = AppColors.TextMuted)
                                    }
                                }
                            } ?: if (codeQuery.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "No employee matched code \"${codeQuery.trim()}\".",
                                    fontSize = 12.sp,
                                    color = AppColors.ErrorText,
                                )
                            } else Unit
                        }
                    }
                }

                if (selectedEmployee != null) {
                    val emp = selectedEmployee!!

                    // Period Chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EvalPeriod.entries.forEach { p ->
                                FilterChip(
                                    selected = period == p,
                                    onClick = {
                                        if (p == EvalPeriod.CUSTOM) {
                                            pickDate(System.currentTimeMillis() - 30L * 86400_000L) { startMs ->
                                                customStart = fmt.format(Date(startMs))
                                                pickDate(System.currentTimeMillis()) { endMs ->
                                                    customEnd = fmt.format(Date(endMs))
                                                    period = EvalPeriod.CUSTOM
                                                    scope.launch { loadData(emp, EvalPeriod.CUSTOM) }
                                                }
                                            }
                                        } else {
                                            period = p
                                            scope.launch { loadData(emp, p) }
                                        }
                                    },
                                    label = { Text(p.label, fontSize = 12.sp) },
                                )
                            }
                        }
                    }

                    // Summary KPIs
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatTile("Total Jobs", "${allReports.size}", Modifier.weight(1f), Icons.Outlined.WorkHistory)
                            StatTile("Filtered", "${filteredReports.size}", Modifier.weight(1f), Icons.Outlined.FilterAlt, AppColors.Accent)
                            StatTile("Work Score", avgWorkScore?.let { "${it.roundToInt()}%" } ?: "—", Modifier.weight(1f), Icons.Outlined.Speed, AppColors.InfoTeal)
                            StatTile("Rating", if (ratingScore > 0) "$ratingScore / 5" else "—", Modifier.weight(1f), Icons.Outlined.StarOutline)
                        }
                    }

                    // Attendance & Shift Management Card
                    item {
                        val present = attendanceSummary["Present"] ?: 0
                        val absent = attendanceSummary["Absent"] ?: 0
                        val sick = attendanceSummary["Sick Leave"] ?: 0
                        val shift = attendanceSummary["Shift Change"] ?: 0
                        val restPresent = attendanceSummary["Present on Rest Day"] ?: 0
                        val attDenom = present + absent + shift + restPresent
                        val credited = present + shift + restPresent
                        val attPct = if (attDenom == 0) 0 else (credited * 100 / attDenom)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = AppColors.Primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Attendance & Shift Management", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    MetricChip("Present", "$present", Color(0xFF15803D))
                                    MetricChip("Absent", "$absent", Color(0xFFDC2626))
                                    MetricChip("Sick leave", "$sick", Color(0xFFEA580C))
                                    MetricChip("Shift changes", "$shift", Color(0xFF0284C7))
                                    MetricChip("Rate", "$attPct%", AppColors.Primary)
                                }
                                HorizontalDivider(color = AppColors.Border)
                                OutlinedButton(
                                    onClick = { pickDate(attDateMillis) { attDateMillis = it } },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Record date: ${fmt.format(Date(attDateMillis))}")
                                }
                                ExposedDropdownMenuBox(
                                    expanded = attStatusMenu,
                                    onExpandedChange = { attStatusMenu = !attStatusMenu },
                                ) {
                                    OutlinedTextField(
                                        value = attStatus,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Attendance status") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = attStatusMenu) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    ExposedDropdownMenu(
                                        expanded = attStatusMenu,
                                        onDismissRequest = { attStatusMenu = false },
                                    ) {
                                        ATTENDANCE_STATUSES.forEach { st ->
                                            DropdownMenuItem(text = { Text(st) }, onClick = { attStatus = st; attStatusMenu = false })
                                        }
                                    }
                                }
                                if (attStatus == "Shift Change") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ExposedDropdownMenuBox(
                                            expanded = shiftFromMenu,
                                            onExpandedChange = { shiftFromMenu = !shiftFromMenu },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            OutlinedTextField(
                                                value = shiftFrom,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("From shift") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shiftFromMenu) },
                                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            ExposedDropdownMenu(expanded = shiftFromMenu, onDismissRequest = { shiftFromMenu = false }) {
                                                SHIFTS.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { shiftFrom = s; shiftFromMenu = false }) }
                                            }
                                        }
                                        ExposedDropdownMenuBox(
                                            expanded = shiftToMenu,
                                            onExpandedChange = { shiftToMenu = !shiftToMenu },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            OutlinedTextField(
                                                value = shiftTo,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text("To shift") },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shiftToMenu) },
                                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            ExposedDropdownMenu(expanded = shiftToMenu, onDismissRequest = { shiftToMenu = false }) {
                                                SHIFTS.forEach { s -> DropdownMenuItem(text = { Text(s) }, onClick = { shiftTo = s; shiftToMenu = false }) }
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        val dStr = fmt.format(Date(attDateMillis))
                                        scope.launch {
                                            repository.saveAttendance(emp.codeNo, dStr, attStatus, shiftFrom, shiftTo)
                                            loadData(emp)
                                            snackbarHostState.showSnackbar("Attendance saved for ${emp.name} — $dStr")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save attendance record", fontWeight = FontWeight.Bold)
                                }
                                if (attendanceRows.isNotEmpty()) {
                                    Text("Recent records", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    attendanceRows.take(5).forEach { r ->
                                        val extra = if (r.status == "Shift Change") " (${r.shiftFrom} → ${r.shiftTo})" else ""
                                        Text("• ${r.attendanceDate} — ${r.status}$extra", fontSize = 12.sp, color = AppColors.TextDark)
                                    }
                                }
                            }
                        }
                    }

                    // Technical KPI Dashboard
                    item {
                        val total = allReports.size
                        val pm = allReports.count { it.workType == WorkType.PREVENTIVE_MAINTENANCE || it.workType == WorkType.PM_CLEANING }
                        val insp = allReports.count { it.workType == WorkType.INSPECTION_WORK }
                        val present = attendanceSummary["Present"] ?: 0
                        val absent = attendanceSummary["Absent"] ?: 0
                        val shift = attendanceSummary["Shift Change"] ?: 0
                        val restPresent = attendanceSummary["Present on Rest Day"] ?: 0
                        val denom = present + absent + shift + restPresent
                        val credited = present + shift + restPresent
                        val attRate = if (denom == 0) 0 else (credited * 100 / denom)
                        val pmShare = if (total == 0) 0 else (pm * 100 / total)
                        val inspShare = if (total == 0) 0 else (insp * 100 / total)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Analytics, contentDescription = null, tint = AppColors.Primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Electrical Technician KPI Dashboard", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Text(
                                    "Calculated from recorded reports and attendance for the selected period. Work mix is an activity indicator, not a certified PM compliance measure.",
                                    fontSize = 10.5.sp,
                                    color = AppColors.TextMuted,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    KpiBox("Attendance", "$attRate%", "$credited / $denom credited days", Icons.Outlined.EventAvailable, Modifier.weight(1f))
                                    KpiBox("Avg. job score", avgWorkScore?.let { "${it.roundToInt()}%" } ?: "—", "Technician report ratings", Icons.Outlined.Speed, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    KpiBox("PM work share", "$pmShare%", "$pm preventive / cleaning", Icons.Outlined.VerifiedUser, Modifier.weight(1f))
                                    KpiBox("Inspection share", "$inspShare%", "$insp inspection jobs", Icons.Outlined.FactCheck, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    KpiBox("Safety compliance", "$avgSafety%", "Report compliance avg", Icons.Outlined.HealthAndSafety, Modifier.weight(1f))
                                    KpiBox("Instructions", "$avgInstructions%", "Supervisor compliance", Icons.Outlined.Rule, Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    KpiBox("Housekeeping", "$avgHousekeeping%", "After-work cleanliness", Icons.Outlined.CleaningServices, Modifier.weight(1f))
                                    KpiBox("Jobs participated", "$total", "Reports in selected period", Icons.Outlined.Handyman, Modifier.weight(1f))
                                }
                                Text(
                                    "Future KPI capture: LOTO compliance, near-miss reporting, first-time fix rate, PM schedule compliance, rework rate, emergency-work ratio, MTTR contribution and RCA closure.",
                                    fontSize = 10.sp,
                                    color = AppColors.TextMuted,
                                )
                            }
                        }
                    }

                    // Export Actions
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { exportPdf(true) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.WhatsApp),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send via WhatsApp", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { exportPdf(false) },
                                modifier = Modifier.height(48.dp),
                                border = BorderStroke(1.dp, AppColors.Primary),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                Spacer(Modifier.width(6.dp))
                                Text("PDF Options", color = AppColors.Primary, fontSize = 13.sp)
                            }
                        }
                    }

                    // Work Type Breakdown (tap to filter)
                    item {
                        val counts = WorkType.entries.associateWith { wt -> allReports.count { it.workType == wt } }
                        val total = allReports.size
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Work Type Breakdown (Tap to Filter)",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.Primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (filterWorkType != null) {
                                        TextButton(onClick = { filterWorkType = null }) {
                                            Text("Clear Filter", fontSize = 11.5.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                WorkType.entries.forEach { wt ->
                                    val c = counts[wt] ?: 0
                                    val frac = if (total == 0) 0f else c.toFloat() / total.toFloat()
                                    val isSel = filterWorkType == wt
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) wt.color.copy(alpha = 0.12f) else Color.Transparent)
                                            .clickable { filterWorkType = if (isSel) null else wt }
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(wt.icon, contentDescription = null, tint = wt.color, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "${wt.labelEn} • ${wt.labelAr}",
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = AppColors.TextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "$c (${(frac * 100).roundToInt()}%)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (c > 0) wt.color else AppColors.TextMuted,
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = wt.color,
                                            trackColor = AppColors.Background,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Supervisor Evaluation Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Supervisor Evaluation", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary, modifier = Modifier.weight(1f))
                                    evalSavedAt?.takeIf { it.isNotBlank() }?.let {
                                        Text("Saved $it", fontSize = 10.5.sp, color = AppColors.TextMuted)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    (1..5).forEach { star ->
                                        IconButton(onClick = { ratingScore = star }) {
                                            Icon(
                                                imageVector = if (star <= ratingScore) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                                contentDescription = "Rate $star stars",
                                                tint = AppColors.Accent,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (ratingScore == 0) "Tap to rate" else "$ratingScore / 5", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(notesText)) {
                                    OutlinedTextField(
                                        value = notesText,
                                        onValueChange = { notesText = it },
                                        label = { Text("Evaluation Notes (English / Arabic)") },
                                        placeholder = { Text("Strengths, safety compliance, punctuality...") },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                }
                                Button(
                                    onClick = {
                                        savingEval = true
                                        val stamp = MaintenanceRepository.nowShort()
                                        scope.launch {
                                            repository.saveEvaluation(
                                                EmployeeEvaluation(emp.codeNo, ratingScore, notesText.trim(), stamp),
                                            )
                                            evalSavedAt = stamp
                                            savingEval = false
                                            snackbarHostState.showSnackbar("Evaluation saved for ${emp.name}.")
                                        }
                                    },
                                    enabled = !savingEval,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_evaluation_button"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    if (savingEval) CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                    else Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Evaluation", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Participated Reports Header
                    item {
                        Text(
                            text = "Participated Reports (${filteredReports.size})${filterWorkType?.let { " — ${it.shortEn}" }.orEmpty()}",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextDark,
                        )
                    }

                    if (loading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.Primary)
                            }
                        }
                    } else if (filteredReports.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.AssignmentLate,
                                title = "No Matching Reports",
                                subtitle = "No archived maintenance reports found for ${emp.name} with the current filter.",
                            )
                        }
                    } else {
                        items(filteredReports, key = { it.id }) { r ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AppColors.Surface,
                                border = BorderStroke(1.dp, AppColors.Border),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${r.reportDate}  •  #${r.dailySeq}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Accent)
                                        Spacer(Modifier.weight(1f))
                                        WorkTypeBadge(r.workType, compact = true)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("${r.equipmentTag} — ${r.equipmentName}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                                    Spacer(Modifier.height(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(r.workDetails)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AppColors.Background)
                                                .padding(9.dp),
                                        ) {
                                            Text(r.workDetails, fontSize = 12.8.sp, color = AppColors.TextDark)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        r.technicians.forEach { t ->
                                            val isTarget = t.codeNo.equals(emp.codeNo, ignoreCase = true)
                                            Text(
                                                text = "[${t.codeNo}] ${t.name}",
                                                fontSize = 11.sp,
                                                fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isTarget) AppColors.Primary else AppColors.TextMuted,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isTarget) AppColors.Primary.copy(alpha = 0.14f) else AppColors.Background)
                                                    .border(1.dp, if (isTarget) AppColors.Primary else AppColors.Border, RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(6.dp))
                        EmptyStateCard(
                            icon = Icons.Outlined.Analytics,
                            title = "Evaluate Maintenance Staff",
                            subtitle = "Enter an employee code (or browse the ${employees.size} staff list) to review participated jobs, break down work across categories, save ratings, and export a PDF evaluation report.",
                        )
                    }
                }
            }
        }
    }

    if (showEmployeePicker) {
        EmployeePickerSheet(
            employees = employees,
            onDismiss = { showEmployeePicker = false },
            onSelect = { emp ->
                codeQuery = emp.codeNo
                selectedEmployee = emp
                showEmployeePicker = false
                scope.launch { loadData(emp) }
            },
        )
    }

    pdfSheetFile?.let { file ->
        val emp = selectedEmployee
        PdfActionsSheet(
            pdfFile = file,
            title = "Evaluation: ${emp?.name.orEmpty()}",
            shareMessage = "Employee Evaluation — ${emp?.name.orEmpty()} (Code: ${emp?.codeNo.orEmpty()}) • $periodLabel • ${allReports.size} jobs.",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = { scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") } },
        )
    }
}

@Composable
private fun MetricChip(label: String, value: String, color: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, color = color, fontSize = 15.sp)
        Text(label, fontSize = 10.sp, color = AppColors.TextMuted)
    }
}

@Composable
private fun KpiBox(
    title: String,
    value: String,
    note: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.Background)
            .padding(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = AppColors.Primary)
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.TextDark)
        Text(note, fontSize = 9.5.sp, color = AppColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
