package com.example.report.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.data.model.ShiftCycle
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.ExcelImportService
import com.example.report.data.service.PdfService
import com.example.report.ui.components.AnimatedShiftCell
import com.example.report.ui.components.AttendanceStatusBadge
import com.example.report.ui.components.AttendanceStatusPickerDialog
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.CircularGauge
import com.example.report.ui.components.EmployeePickerSheet
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.interactivePress
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class CellEditTarget(
    val employee: Employee,
    val dateKey: String,
    val current: AttendanceRecord?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    employees: List<Employee>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    refreshToken: Int = 0,
    onAttendanceChanged: () -> Unit = {},
    onMasterDataChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayKey = remember { MaintenanceRepository.todayKey() }

    // 0 = Monthly Matrix (25 -> 25), 1 = Single Employee Log
    var viewMode by remember { mutableIntStateOf(0) }
    var cycle by remember { mutableStateOf(ShiftCycle.current()) }

    // Matrix records indexed by (employeeCode, dateKey)
    var matrixRecords by remember { mutableStateOf<Map<Pair<String, String>, AttendanceRecord>>(emptyMap()) }
    var loadingMatrix by remember { mutableStateOf(false) }
    var busyAction by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<AttendanceStatus?>(null) }

    // Cell pulse animation tracker (increments whenever a specific cell is updated)
    val cellPulseKeys = remember { mutableStateMapOf<Pair<String, String>, Int>() }
    var editTarget by remember { mutableStateOf<CellEditTarget?>(null) }
    var showGenerateDialog by remember { mutableStateOf(false) }

    // Single Employee mode state
    var codeQuery by remember { mutableStateOf("") }
    var employee by remember { mutableStateOf<Employee?>(null) }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var selectedStatus by remember { mutableStateOf(AttendanceStatus.SHIFT_A) }
    var statusExpanded by remember { mutableStateOf(false) }
    var employeeRows by remember { mutableStateOf<List<AttendanceRecord>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }
    var pdfSheetTitle by remember { mutableStateOf("Attendance Report") }

    suspend fun loadMatrix() {
        loadingMatrix = true
        val list = repository.getAttendanceInRange(cycle.startDateKey, cycle.endDateKey)
        matrixRecords = list.associateBy { it.employeeCode to it.attendanceDate }
        loadingMatrix = false
    }

    suspend fun loadEmployeeCycle(emp: Employee?) {
        employeeRows = if (emp == null) {
            emptyList()
        } else {
            repository.getAttendance(emp.codeNo, cycle.startDateKey, cycle.endDateKey)
        }
    }

    LaunchedEffect(cycle.startDateKey, cycle.endDateKey, refreshToken) {
        loadMatrix()
        loadEmployeeCycle(employee)
    }

    val groupedEmployees = remember(employees) {
        employees
            .groupBy { ShiftCycle.areaGroupOrder(it.area) }
            .toSortedMap()
            .map { (_, list) ->
                ShiftCycle.areaDisplayTitle(list.firstOrNull()?.area.orEmpty()) to list
            }
    }

    val matrixCounts = remember(matrixRecords) {
        AttendanceStatus.entries.associateWith { st ->
            matrixRecords.values.count { AttendanceStatus.fromStored(it.status) == st }
        }
    }

    val empCounts = remember(employeeRows) {
        AttendanceStatus.entries.associateWith { st ->
            employeeRows.count { AttendanceStatus.fromStored(it.status) == st }
        }
    }
    val empWorking = (empCounts[AttendanceStatus.SHIFT_A] ?: 0) +
        (empCounts[AttendanceStatus.SHIFT_B] ?: 0) +
        (empCounts[AttendanceStatus.SHIFT_C] ?: 0)
    val empAlert = (empCounts[AttendanceStatus.ABSENT] ?: 0) +
        (empCounts[AttendanceStatus.NOT_REPORTED] ?: 0) +
        (empCounts[AttendanceStatus.SICK_LEAVE] ?: 0)
    val empDenom = empWorking + empAlert
    val empPct = if (empDenom == 0) 0 else (empWorking * 100 / empDenom)

    val matrixScrollState = rememberScrollState()

    // Excel-only file picker (zero-permission SAF OpenDocument — NO camera/photo import)
    val excelImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busyAction = true
            try {
                val (name, bytes) = withContext(Dispatchers.IO) {
                    val fileName = resolveFileName(context, uri)
                    val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read selected file.")
                    fileName to data
                }
                val rows = withContext(Dispatchers.Default) {
                    ExcelImportService.parseTableBytes(bytes, name)
                }
                val result = withContext(Dispatchers.Default) {
                    ExcelImportService.extractShiftSchedule(rows, cycle, employees)
                }
                if (result.records.isEmpty()) {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar(result.summary)
                } else {
                    if (result.newEmployees.isNotEmpty()) {
                        repository.upsertEmployeeBatch(result.newEmployees)
                    }
                    if (result.updatedAreaEmployees.isNotEmpty()) {
                        repository.upsertEmployeeBatch(result.updatedAreaEmployees)
                    }
                    repository.saveAttendanceBatch(result.records)
                    if (result.newEmployees.isNotEmpty() || result.updatedAreaEmployees.isNotEmpty()) {
                        onMasterDataChanged()
                    }
                    cycle = result.detectedCycle
                    loadMatrix()
                    loadEmployeeCycle(employee)
                    onAttendanceChanged()
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar(result.summary)
                }
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Excel import failed: ${e.message}")
            } finally {
                busyAction = false
            }
        }
    }

    fun generateCycle(overwrite: Boolean) {
        scope.launch {
            busyAction = true
            try {
                val prev = cycle.previous()
                val prevRecords = repository.getAttendanceInRange(prev.startDateKey, prev.endDateKey)
                    .groupBy { it.employeeCode }
                val existingKeys = matrixRecords.keys
                val generated = withContext(Dispatchers.Default) {
                    ShiftCycle.generateCycleRecords(
                        employees = employees,
                        targetCycle = cycle,
                        previousCycleRecords = prevRecords,
                        existingTargetKeys = existingKeys,
                        overwriteExisting = overwrite,
                    )
                }
                if (generated.isEmpty()) {
                    snackbarHostState.showSnackbar("All days in ${cycle.label} already have entries. Use Overwrite to regenerate.")
                } else {
                    repository.saveAttendanceBatch(generated)
                    loadMatrix()
                    loadEmployeeCycle(employee)
                    onAttendanceChanged()
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar(
                        "Generated ${generated.size} shift entries for ${cycle.label} (${cycle.daysCountBadge}).",
                    )
                }
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Generation failed: ${e.message}")
            } finally {
                busyAction = false
            }
        }
    }

    fun exportCsvTemplate() {
        scope.launch {
            busyAction = true
            try {
                val file = withContext(Dispatchers.IO) {
                    val csv = ExcelImportService.exportShiftScheduleCsv(cycle, employees, matrixRecords)
                    val out = File(context.cacheDir, "Shift_Schedule_${cycle.startDateKey}_to_${cycle.endDateKey}.csv")
                    out.writeText(csv, Charsets.UTF_8)
                    out
                }
                FeedbackHelper.playSuccessChime()
                pdfService.shareFileGeneric(
                    file = file,
                    mimeType = "text/csv",
                    message = "Shift Schedule Excel Template — ${cycle.label} (${cycle.rangeLabel})",
                    subject = "Export Shift Schedule Template",
                )
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Export failed: ${e.message}")
            } finally {
                busyAction = false
            }
        }
    }

    fun applyStatusChange(emp: Employee, dateKey: String, newStatus: AttendanceStatus, notes: String) {
        scope.launch {
            repository.saveAttendance(
                employeeCode = emp.codeNo,
                date = dateKey,
                status = newStatus.key,
                notes = notes,
            )
            // Update local map immediately for snappy animated transition
            val updated = AttendanceRecord(
                employeeCode = emp.codeNo,
                attendanceDate = dateKey,
                status = newStatus.key,
                notes = notes,
                updatedAt = MaintenanceRepository.nowIso(),
            )
            val key = emp.codeNo to dateKey
            matrixRecords = matrixRecords + (key to updated)
            cellPulseKeys[key] = (cellPulseKeys[key] ?: 0) + 1
            if (employee?.codeNo == emp.codeNo) {
                loadEmployeeCycle(emp)
            }
            onAttendanceChanged()
            if (newStatus.isAlert) {
                FeedbackHelper.playWarningChime(context)
            } else {
                FeedbackHelper.playSuccessChime()
            }
            snackbarHostState.showSnackbar("${emp.name} ($dateKey) → ${newStatus.labelEn}")
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val newMillis = Calendar.getInstance().apply { set(y, m, d, 12, 0, 0) }.timeInMillis
                dateMillis = newMillis
                cycle = ShiftCycle.containing(newMillis)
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
                title = "Attendance & Shifts",
                subtitle = "${cycle.label} • ${cycle.startDateKey} → ${cycle.endDateKey}",
                showLogo = false,
                actions = {
                    TopBarExportActions(
                        enabled = if (viewMode == 0) employees.isNotEmpty() else employee != null,
                        pdfTestTag = "attendance_export_pdf_button",
                        whatsappTestTag = "attendance_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                if (viewMode == 0) {
                                    pdfSheetTitle = "Shift Schedule (${cycle.label})"
                                    pdfSheetFile = pdfService.generateMonthlyShiftMatrixPdf(
                                        cycle = cycle,
                                        employees = employees,
                                        recordsByKey = matrixRecords,
                                    )
                                } else {
                                    val emp = employee ?: return@launch
                                    pdfSheetTitle = "Attendance ${emp.name}"
                                    pdfSheetFile = pdfService.generateAttendancePdf(
                                        emp, employeeRows, cycle.startDateKey, cycle.endDateKey,
                                    )
                                }
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                if (viewMode == 0) {
                                    val file = pdfService.generateMonthlyShiftMatrixPdf(
                                        cycle = cycle,
                                        employees = employees,
                                        recordsByKey = matrixRecords,
                                    )
                                    pdfService.sharePdfToWhatsApp(
                                        file,
                                        "Monthly Shift Schedule — ${cycle.label} (${cycle.rangeLabel})",
                                    )
                                } else {
                                    val emp = employee ?: return@launch
                                    val file = pdfService.generateAttendancePdf(
                                        emp, employeeRows, cycle.startDateKey, cycle.endDateKey,
                                    )
                                    pdfService.sharePdfToWhatsApp(
                                        file,
                                        "Attendance Report — ${emp.name} (${cycle.rangeLabel})",
                                    )
                                }
                            }
                        },
                    )
                },
                bottomContent = {
                    // Cycle navigation strip (25th → 25th)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { cycle = cycle.previous() },
                            modifier = Modifier.testTag("cycle_prev_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous cycle",
                                tint = Color.White,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = cycle.label,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                            )
                            Text(
                                text = "${cycle.rangeLabel}  •  ${cycle.daysCountBadge}",
                                fontFamily = MonoFontFamily,
                                color = AppColors.AccentGold,
                                fontSize = 9.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = { cycle = cycle.next() },
                            modifier = Modifier.testTag("cycle_next_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next cycle",
                                tint = Color.White,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Mode switcher + Excel/Generate toolbar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.SurfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ModeSegmentButton(
                        label = "Monthly Roster (25→25)",
                        icon = Icons.Outlined.GridOn,
                        selected = viewMode == 0,
                        onClick = { viewMode = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attendance_mode_matrix"),
                    )
                    ModeSegmentButton(
                        label = "Employee Log",
                        icon = Icons.Outlined.Person,
                        selected = viewMode == 1,
                        onClick = { viewMode = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attendance_mode_employee"),
                    )
                }

                // Excel Import ONLY + Generate Month + Export Template (NO camera option)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            excelImportLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/vnd.ms-excel",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/octet-stream",
                                    "*/*",
                                ),
                            )
                        },
                        enabled = !busyAction,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("import_shift_excel_button"),
                    ) {
                        if (busyAction) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text("Import Excel", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = { showGenerateDialog = true },
                        enabled = !busyAction && employees.isNotEmpty(),
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AppColors.AccentSoft,
                            contentColor = AppColors.WarningText,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("generate_month_roster_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Generate", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { exportCsvTemplate() },
                        enabled = !busyAction && employees.isNotEmpty(),
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, AppColors.Border),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("export_shift_template_button"),
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export Excel template", tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
            HorizontalDivider(color = AppColors.BorderSubtle)

            AnimatedContent(
                targetState = viewMode,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "attendance_view_mode",
                modifier = Modifier.weight(1f),
            ) { mode ->
                if (mode == 0) {
                    // ---------- MONTHLY MATRIX VIEW ----------
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Animated 8-status filter/legend strip
                            item {
                                SectionCard {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Attendance Statuses (Tap to filter)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.PrimaryDeep,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (statusFilter != null) {
                                                Text(
                                                    text = "Clear",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.Accent,
                                                    modifier = Modifier
                                                        .clickable { statusFilter = null }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            AttendanceStatus.entries.forEach { st ->
                                                val isActive = statusFilter == st
                                                val cnt = matrixCounts[st] ?: 0
                                                val bg by animateColorAsState(
                                                    if (isActive) st.color else st.bgColor,
                                                    tween(220),
                                                    label = "chip_bg",
                                                )
                                                val fg by animateColorAsState(
                                                    if (isActive) Color.White else st.color,
                                                    tween(220),
                                                    label = "chip_fg",
                                                )
                                                val interaction = remember { MutableInteractionSource() }
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .background(bg)
                                                        .border(
                                                            width = if (isActive) 1.5.dp else 1.dp,
                                                            color = st.color.copy(alpha = if (isActive) 1f else 0.35f),
                                                            shape = RoundedCornerShape(9.dp),
                                                        )
                                                        .interactivePress(interaction, pressedScale = 0.94f)
                                                        .clickable(interactionSource = interaction, indication = null) {
                                                            statusFilter = if (isActive) null else st
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = st.shortCode,
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = fg,
                                                    )
                                                    Text(
                                                        text = "${st.labelEn} ($cnt)",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = fg,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (loadingMatrix) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = AppColors.Primary)
                                    }
                                }
                            } else if (employees.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Outlined.EventAvailable,
                                        title = "No employees found",
                                        subtitle = "Import a Shift Schedule Excel file or add employees in the Data tab.",
                                    )
                                }
                            } else {
                                // Sticky-feel Matrix Header Row
                                item(key = "matrix_header") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AppColors.PrimaryDeep,
                                        border = BorderStroke(1.dp, AppColors.Primary),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .width(136.dp)
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                            ) {
                                                Column {
                                                    Text(
                                                        "Employee",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                    )
                                                    Text(
                                                        "Tap any cell to edit",
                                                        fontSize = 9.sp,
                                                        color = AppColors.AccentGold,
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .horizontalScroll(matrixScrollState),
                                            ) {
                                                cycle.days.forEach { day ->
                                                    val isToday = day.dateKey == todayKey
                                                    Column(
                                                        modifier = Modifier
                                                            .width(42.dp)
                                                            .background(
                                                                when {
                                                                    isToday -> AppColors.AccentBright.copy(alpha = 0.28f)
                                                                    day.isFriday -> Color.White.copy(alpha = 0.08f)
                                                                    else -> Color.Transparent
                                                                },
                                                            )
                                                            .padding(vertical = 6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Text(
                                                            text = day.dayOfMonth.toString(),
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isToday || day.isFriday) AppColors.AccentGold else Color.White,
                                                        )
                                                        Text(
                                                            text = day.weekdayShort.take(3),
                                                            fontSize = 8.5.sp,
                                                            color = if (isToday) Color.White else AppColors.HeaderSub,
                                                            textAlign = TextAlign.Center,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Grouped Employee Matrix Rows
                                groupedEmployees.forEach { (sectionTitle, sectionList) ->
                                    item(key = "sec_$sectionTitle") {
                                        val isA1 = sectionTitle.contains("A1", ignoreCase = true)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isA1) AppColors.PrimarySoft else AppColors.SurfaceMuted)
                                                .border(
                                                    1.dp,
                                                    if (isA1) AppColors.Primary.copy(alpha = 0.3f) else AppColors.Border,
                                                    RoundedCornerShape(10.dp),
                                                )
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isA1) AppColors.AccentBright else AppColors.Primary),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = sectionTitle,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.PrimaryDeep,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            TagChip(text = "${sectionList.size} staff")
                                        }
                                    }

                                    items(sectionList, key = { "row_${it.codeNo}" }) { emp ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = AppColors.Surface,
                                            border = BorderStroke(1.dp, AppColors.BorderSubtle),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(vertical = 2.dp),
                                            ) {
                                                // Pinned left employee identity column
                                                Column(
                                                    modifier = Modifier
                                                        .width(136.dp)
                                                        .clickable {
                                                            employee = emp
                                                            codeQuery = emp.codeNo
                                                            viewMode = 1
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Text(
                                                            text = emp.codeNo,
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = AppColors.Primary,
                                                        )
                                                        if (emp.sapNo.isNotBlank()) {
                                                            Text(
                                                                text = "S:${emp.sapNo}",
                                                                fontFamily = MonoFontFamily,
                                                                fontSize = 8.5.sp,
                                                                color = AppColors.TextMuted,
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = emp.name,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AppColors.TextDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }

                                                // Synchronized horizontally scrollable day cells
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .horizontalScroll(matrixScrollState),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    cycle.days.forEach { day ->
                                                        val key = emp.codeNo to day.dateKey
                                                        val rec = matrixRecords[key]
                                                        val st = AttendanceStatus.fromStored(rec?.status)
                                                        val isDimmed = statusFilter != null && st != statusFilter
                                                        AnimatedShiftCell(
                                                            status = st,
                                                            isToday = day.dateKey == todayKey,
                                                            isFriday = day.isFriday,
                                                            isDimmed = isDimmed,
                                                            pulseKey = cellPulseKeys[key] ?: 0,
                                                            onClick = {
                                                                editTarget = CellEditTarget(emp, day.dateKey, rec)
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (matrixRecords.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Outlined.AutoAwesome,
                                            title = "Cycle Ready — No Entries Yet",
                                            subtitle = "Tap 'Import Excel' to load your shift schedule (.xlsx / .csv) or tap 'Generate' to build ${cycle.label} automatically (${cycle.daysCountBadge}).",
                                            showIllustration = false,
                                        )
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(14.dp)) }
                        }
                    }
                } else {
                    // ---------- SINGLE EMPLOYEE VIEW ----------
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                                SectionCard(stripeColor = selectedStatus.color) {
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
                                                scope.launch { loadEmployeeCycle(match) }
                                            },
                                            label = { Text("Employee Code") },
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
                                                    val sub = listOf(emp.jobTitle, emp.area).filter { it.isNotBlank() }.joinToString(" • ")
                                                    if (sub.isNotBlank()) {
                                                        Text(sub, fontSize = 11.sp, color = AppColors.TextMuted)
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
                                                    value = selectedStatus.labelEn,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text("Status") },
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                    shape = RoundedCornerShape(12.dp),
                                                    singleLine = true,
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = selectedStatus.bgColor.copy(alpha = 0.4f),
                                                        unfocusedContainerColor = selectedStatus.bgColor.copy(alpha = 0.3f),
                                                        unfocusedBorderColor = selectedStatus.color.copy(alpha = 0.55f),
                                                        focusedBorderColor = selectedStatus.color,
                                                    ),
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = statusExpanded,
                                                    onDismissRequest = { statusExpanded = false },
                                                ) {
                                                    AttendanceStatus.entries.forEach { st ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(22.dp)
                                                                            .clip(RoundedCornerShape(6.dp))
                                                                            .background(st.bgColor)
                                                                            .border(1.dp, st.color.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Text(st.shortCode, fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = st.color)
                                                                    }
                                                                    Text(st.labelEn, fontSize = 13.sp, color = st.color, fontWeight = FontWeight.SemiBold)
                                                                }
                                                            },
                                                            onClick = { selectedStatus = st; statusExpanded = false },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val emp = employee ?: return@Button
                                                applyStatusChange(emp, fmt.format(Date(dateMillis)), selectedStatus, "")
                                            },
                                            enabled = employee != null,
                                            colors = ButtonDefaults.buttonColors(containerColor = selectedStatus.color),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("save_attendance_button"),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save ${selectedStatus.labelEn}", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            item {
                                SectionCard {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Monthly Summary", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AppColors.PrimaryDeep)
                                                Text(
                                                    "${cycle.rangeLabel} • ${cycle.daysCountBadge}",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 10.5.sp,
                                                    color = AppColors.TextMuted,
                                                )
                                            }
                                            if (employee != null) {
                                                CircularGauge(
                                                    progress = empPct / 100f,
                                                    label = "Rate",
                                                    centerText = "$empPct%",
                                                    color = if (empPct >= 85) AppColors.WhatsApp else AppColors.AccentBright,
                                                    ringSize = 54.dp,
                                                    strokeWidth = 5.5.dp,
                                                )
                                            }
                                        }
                                        if (employee != null && employeeRows.isNotEmpty()) {
                                            HorizontalDivider(color = AppColors.BorderSubtle)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                            ) {
                                                AttendanceStatus.entries.forEach { st ->
                                                    val c = empCounts[st] ?: 0
                                                    Row(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(st.bgColor)
                                                            .border(1.dp, st.color.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text("$c", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, color = st.color, fontSize = 12.sp)
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(st.labelEn, fontSize = 10.sp, color = st.color, fontWeight = FontWeight.SemiBold)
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
                                            title = "Select an employee",
                                            subtitle = "Enter an employee code or tap the directory icon to view or edit their monthly cycle.",
                                        )
                                    }
                                }
                                employeeRows.isEmpty() -> {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Outlined.CalendarMonth,
                                            title = "No records for this cycle",
                                            subtitle = "Log ${employee!!.name}'s status above or switch to Monthly Roster to import Excel / generate the month.",
                                            showIllustration = false,
                                        )
                                    }
                                }
                                else -> {
                                    items(employeeRows, key = { "${it.employeeCode}_${it.attendanceDate}" }) { r ->
                                        val st = AttendanceStatus.fromStored(r.status)
                                        val col = st?.color ?: AppColors.Primary
                                        SectionCard(stripeColor = col) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        editTarget = CellEditTarget(employee!!, r.attendanceDate, r)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(st?.bgColor ?: AppColors.SurfaceMuted),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        st?.icon ?: Icons.Outlined.EventAvailable,
                                                        contentDescription = null,
                                                        tint = col,
                                                        modifier = Modifier.size(18.dp),
                                                    )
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
                                                    if (r.notes.isNotBlank()) {
                                                        Text(r.notes, fontSize = 10.5.sp, color = AppColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                AttendanceStatusBadge(status = st)
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(10.dp)) }
                        }
                    }
                }
            }
        }
    }

    // Status change dialog (triggered from ANY matrix cell or employee log row)
    editTarget?.let { target ->
        AttendanceStatusPickerDialog(
            employee = target.employee,
            dateKey = target.dateKey,
            currentStatus = AttendanceStatus.fromStored(target.current?.status),
            currentNotes = target.current?.notes.orEmpty(),
            onDismiss = { editTarget = null },
            onSelect = { newStatus, notes ->
                editTarget = null
                applyStatusChange(target.employee, target.dateKey, newStatus, notes)
            },
        )
    }

    // Generate Monthly Roster Confirmation Dialog
    if (showGenerateDialog) {
        AlertDialog(
            onDismissRequest = { showGenerateDialog = false },
            containerColor = AppColors.Surface,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    "Generate ${cycle.label}",
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
            },
            text = {
                Text(
                    "Auto-generate the shift roster from ${cycle.startDateKey} to ${cycle.endDateKey} (${cycle.daysCountBadge}).\n\n" +
                        "Day-shift teams (Area A1, A2, Workshop) follow Shift A with Friday Rest (R). Shift Staff continue their A/B/C/R rotation from the previous cycle.",
                    fontSize = 13.sp,
                    color = AppColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGenerateDialog = false
                        generateCycle(overwrite = false)
                    },
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Fill Empty Only")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showGenerateDialog = false
                            generateCycle(overwrite = true)
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = AppColors.Accent),
                    ) {
                        Text("Overwrite All")
                    }
                    TextButton(onClick = { showGenerateDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }

    if (showPicker) {
        EmployeePickerSheet(
            employees = employees,
            onDismiss = { showPicker = false },
            onSelect = { emp ->
                codeQuery = emp.codeNo
                employee = emp
                showPicker = false
                scope.launch { loadEmployeeCycle(emp) }
            },
        )
    }

    pdfSheetFile?.let { file ->
        PdfActionsSheet(
            pdfFile = file,
            title = pdfSheetTitle,
            shareMessage = "$pdfSheetTitle (${cycle.rangeLabel})",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = { scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") } },
        )
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(if (selected) AppColors.Primary else Color.Transparent, tween(220), label = "seg_bg")
    val fg by animateColorAsState(if (selected) Color.White else AppColors.TextMuted, tween(220), label = "seg_fg")
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .interactivePress(interaction, pressedScale = 0.96f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun resolveFileName(context: Context, uri: Uri): String {
    var name = "shift_schedule.xlsx"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            name = c.getString(0) ?: name
        }
    }
    return name
}
