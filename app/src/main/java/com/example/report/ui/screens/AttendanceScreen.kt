package com.example.report.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.report.ui.components.EmployeePickerSheet
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.theme.AppColors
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

@OptIn(ExperimentalMaterial3Api::class)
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
                subtitle = "Attendance Cycle (25th – 25th)",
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
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Attendance PDF")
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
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
                                shape = RoundedCornerShape(10.dp),
                            )
                            employee?.let { emp ->
                                Text(
                                    text = "${emp.name} — ${emp.codeNo} • ${emp.jobTitle}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.Primary,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openDatePicker() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(fmt.format(Date(dateMillis)), fontSize = 12.5.sp)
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
                                        shape = RoundedCornerShape(10.dp),
                                        singleLine = true,
                                    )
                                    ExposedDropdownMenu(
                                        expanded = statusExpanded,
                                        onDismissRequest = { statusExpanded = false },
                                    ) {
                                        CYCLE_STATUSES.forEach { (key, ar) ->
                                            DropdownMenuItem(
                                                text = { Text("$ar ($key)", fontSize = 13.sp) },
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
                                    .height(48.dp)
                                    .testTag("save_attendance_button"),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ حالة الحضور", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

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
                            Text("كشف المواظبة الشهري", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AppColors.Primary)
                            Text("من ${cycleBounds.first} إلى ${cycleBounds.second}", fontSize = 12.5.sp, color = AppColors.TextMuted)
                            HorizontalDivider(color = AppColors.Border)
                            when {
                                employee == null -> Text("أدخل كود الموظف لاستعراض السجل", color = AppColors.TextMuted, fontSize = 13.sp)
                                rows.isEmpty() -> Text("لا توجد سجلات لهذه الفترة", color = AppColors.TextMuted, fontSize = 13.sp)
                            }
                        }
                    }
                }

                if (employee != null && rows.isNotEmpty()) {
                    items(rows, key = { "${it.employeeCode}_${it.attendanceDate}" }) { r ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = AppColors.Primary)
                                Spacer(Modifier.width(10.dp))
                                Text(r.attendanceDate, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(statusLabelAr(r.status), fontWeight = FontWeight.Bold, color = AppColors.Primary)
                            }
                        }
                    }
                }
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
