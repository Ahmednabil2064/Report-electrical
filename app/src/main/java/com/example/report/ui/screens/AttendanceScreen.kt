package com.example.report.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.Employee
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.CircularGauge
import com.example.report.ui.components.EmployeePickerSheet
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.TagChip
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val CYCLE_STATUSES = listOf(
    "Present" to "حاضر",
    "Absent" to "غائب",
    "Sick Leave" to "مرضية",
    "Shift Change" to "حاضر تغير وردية",
    "Rest" to "رست",
    "Present on Rest Day" to "حاضر يوم رست",
)

private fun statusLabelAr(status: String): String =
    CYCLE_STATUSES.firstOrNull { it.first == status }?.second ?: status

private fun statusColor(status: String): Color = when (status) {
    "Present" -> Color(0xFF15803D)
    "Absent" -> Color(0xFFDC2626)
    "Sick Leave" -> Color(0xFFEA580C)
    "Shift Change" -> Color(0xFF0284C7)
    "Rest" -> Color(0xFF64748B)
    "Present on Rest Day" -> Color(0xFF0D9488)
    else -> AppColors.Primary
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    employees: List<Employee>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    var codeQuery by remember { mutableStateOf("") }
    var employee by remember { mutableStateOf<Employee?>(null) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var status by remember { mutableStateOf("Present") }
    var statusExpanded by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<AttendanceRecord>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    // 25th-to-25th monthly cycle
    val cycleBounds = remember(dateMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val start = Calendar.getInstance().apply {
            clear()
            if (cal.get(Calendar.DAY_OF_MONTH) >= 25) {
                set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 25)
            } else {
                val prevMonth = if (cal.get(Calendar.MONTH) == 0) 11 else cal.get(Calendar.MONTH) - 1
                val prevYear = if (cal.get(Calendar.MONTH) == 0) cal.get(Calendar.YEAR) - 1 else cal.get(Calendar.YEAR)
                set(prevYear, prevMonth, 25)
            }
        }
        val end = Calendar.getInstance().apply {
            clear()
            val nextMonth = if (start.get(Calendar.MONTH) == 11) 0 else start.get(Calendar.MONTH) + 1
            val nextYear = if (start.get(Calendar.MONTH) == 11) start.get(Calendar.YEAR) + 1 else start.get(Calendar.YEAR)
            set(nextYear, nextMonth, 25)
        }
        fmt.format(start.time) to fmt.format(end.time)
    }

    val counts = remember(rows) {
        rows.groupingBy { it.status }.eachCount()
    }
    val present = counts["Present"] ?: 0
    val absent = counts["Absent"] ?: 0
    val shift = counts["Shift Change"] ?: 0
    val restPresent = counts["Present on Rest Day"] ?: 0
    val denom = present + absent + shift + restPresent
    val credited = present + shift + restPresent
    val pct = if (denom == 0) 0 else (credited * 100 / denom)

    suspend fun loadCycle(emp: Employee?) {
        rows = if (emp == null) {
            emptyList()
        } else {
            repository.getAttendance(emp.codeNo, cycleBounds.first, cycleBounds.second)
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                dateMillis = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }.timeInMillis
                scope.launch { loadCycle(employee) }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "المواظبة والحضور والغياب",
                subtitle = "Attendance Cycle • ${cycleBounds.first} → ${cycleBounds.second}",
                showLogo = false,
                actions = {
                    IconButton(
                        onClick = {
                            val emp = employee ?: return@IconButton
                            scope.launch {
                                pdfSheetFile = pdfService.generateAttendancePdf(emp, rows, cycleBounds.first, cycleBounds.second)
                            }
                        },
                        enabled = employee != null,
                        modifier = Modifier.testTag("attendance_export_pdf_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = if (employee != null) 0.14f else 0.06f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.PictureAsPdf,
                                contentDescription = "Export Attendance PDF",
                                tint = if (employee != null) Color.White else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(19.dp),
                            )
                        }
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
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionCard(stripeColor = AppColors.Primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = codeQuery,
                                onValueChange = { valStr ->
                                    codeQuery = valStr
                                    val match = employees.firstOrNull {
                                        it.codeNo.equals(valStr.trim(), ignoreCase = true)
                                    }
                                    employee = match
                                    scope.launch { loadCycle(match) }
                                },
                                label = { Text("كود الموظف (Employee Code)") },
                                trailingIcon = {
                                    IconButton(onClick = { showPicker = true }) {
                                        Icon(Icons.Outlined.Badge, contentDescription = "Browse employees", tint = AppColors.Primary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_code_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                            employee?.let { emp ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.PrimarySoft)
                                        .border(1.dp, AppColors.Primary.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TagChip(text = emp.codeNo)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(emp.name, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = AppColors.PrimaryDeep)
                                        if (emp.jobTitle.isNotBlank()) {
                                            Text(emp.jobTitle, fontSize = 11.sp, color = AppColors.TextMuted)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openDatePicker() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(fmt.format(Date(dateMillis)), fontFamily = MonoFontFamily, fontSize = 12.sp, color = AppColors.TextDark)
                                }
                                ExposedDropdownMenuBox(
                                    expanded = statusExpanded,
                                    onExpandedChange = { statusExpanded = !statusExpanded },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    OutlinedTextField(
                                        value = statusLabelAr(status),
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("حالة الحضور") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                        shape = RoundedCornerShape(12.dp),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedBorderColor = statusColor(status).copy(alpha = 0.45f),
                                        ),
                                    )
                                    ExposedDropdownMenu(
                                        expanded = statusExpanded,
                                        onDismissRequest = { statusExpanded = false },
                                    ) {
                                        CYCLE_STATUSES.forEach { (key, ar) ->
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(statusColor(key)),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("$ar ($key)", fontSize = 13.sp)
                                                    }
                                                },
                                                onClick = { status = key; statusExpanded = false },
                                            )
                                        }
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    val emp = employee ?: return@Button
                                    val dStr = fmt.format(Date(dateMillis))
                                    scope.launch {
                                        repository.saveAttendance(emp.codeNo, dStr, status)
                                        loadCycle(emp)
                                        snackbarHostState.showSnackbar("تم حفظ حالة الحضور")
                                    }
                                },
                                enabled = employee != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_attendance_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ حالة الحضور", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Cycle Summary Card
                item {
                    SectionCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("كشف المواظبة الشهري", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AppColors.PrimaryDeep)
                                    Text(
                                        "من ${cycleBounds.first} إلى ${cycleBounds.second}",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                if (employee != null) {
                                    CircularGauge(
                                        progress = pct / 100f,
                                        label = "النسبة",
                                        centerText = "$pct%",
                                        color = if (pct >= 85) AppColors.WhatsApp else AppColors.AccentBright,
                                        ringSize = 54.dp,
                                        strokeWidth = 5.5.dp,
                                    )
                                }
                            }
                            if (employee != null && rows.isNotEmpty()) {
                                HorizontalDivider(color = AppColors.BorderSubtle)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CYCLE_STATUSES.forEach { (key, ar) ->
                                        val c = counts[key] ?: 0
                                        val col = statusColor(key)
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(col.copy(alpha = 0.09f))
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text("$c", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = col, fontSize = 13.sp)
                                            Spacer(Modifier.width(5.dp))
                                            Text(ar, fontSize = 10.5.sp, color = AppColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    employee == null -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.EventAvailable,
                                title = "اختر موظفاً لعرض سجل المواظبة",
                                subtitle = "أدخل كود الموظف أو اضغط أيقونة الدليل لتسجيل الحضور واستعراض كشف الدورة الشهرية (25 إلى 25).",
                            )
                        }
                    }
                    rows.isEmpty() -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.CalendarMonth,
                                title = "لا توجد سجلات لهذه الفترة",
                                subtitle = "ابدأ بتسجيل حالة حضور ${employee!!.name} من النموذج أعلاه.",
                                showIllustration = false,
                            )
                        }
                    }
                    else -> {
                        items(rows, key = { "${it.employeeCode}_${it.attendanceDate}" }) { r ->
                            val col = statusColor(r.status)
                            SectionCard(stripeColor = col) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(col.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = col, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            r.attendanceDate,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.TextDark,
                                        )
                                        Text(r.status, fontSize = 11.sp, color = AppColors.TextMuted)
                                    }
                                    Text(
                                        statusLabelAr(r.status),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = col,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(col.copy(alpha = 0.12f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }

    if (showPicker) {
        EmployeePickerSheet(
            employees = employees,
            onDismiss = { showPicker = false },
            onSelect = { emp ->
                codeQuery = emp.codeNo
                employee = emp
                showPicker = false
                scope.launch { loadCycle(emp) }
            },
        )
    }

    pdfSheetFile?.let { file ->
        val emp = employee
        PdfActionsSheet(
            pdfFile = file,
            title = "Attendance ${emp?.name.orEmpty()}",
            shareMessage = "Attendance report ${emp?.name.orEmpty()} (${cycleBounds.first} to ${cycleBounds.second})",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = { scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") } },
        )
    }
}
