package com.example.report.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.EquipmentRef
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.ReportTechnician
import com.example.report.data.model.ShiftCycle
import com.example.report.data.model.WorkType
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.AreaA1TeamStatusCard
import com.example.report.ui.components.AttendanceStatusPickerDialog
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.CircularGauge
import com.example.report.ui.components.EmployeePickerSheet
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.FormSectionHeader
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private class EquipmentDraftRow(
    tag: String = "",
    name: String = "",
    serialNumber: String = "",
) {
    var tag by mutableStateOf(tag)
    var name by mutableStateOf(name)
    var serialNumber by mutableStateOf(serialNumber)
}

private class StaffDraftRow(
    code: String = "",
    matched: Employee? = null,
    performance: Float = 100f,
    safety: Float = 100f,
    instruction: Float = 100f,
    housekeeping: Float = 100f,
) {
    var code by mutableStateOf(code)
    var matchedEmployee by mutableStateOf(matched)
    var notFound by mutableStateOf(false)
    var performanceScore by mutableStateOf(performance)
    var safetyScore by mutableStateOf(safety)
    var instructionScore by mutableStateOf(instruction)
    var housekeepingScore by mutableStateOf(housekeeping)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyReportsScreen(
    equipmentList: List<EquipmentItem>,
    employees: List<Employee>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    refreshToken: Int = 0,
    onDataChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val dateFormatKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dateFormatDisplay = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.US) }

    var selectedDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    val dateKey = remember(selectedDateMillis) { dateFormatKey.format(Date(selectedDateMillis)) }
    val displayDate = remember(selectedDateMillis) { dateFormatDisplay.format(Date(selectedDateMillis)) }

    var dailyReports by remember { mutableStateOf<List<MaintenanceReport>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var formExpanded by remember { mutableStateOf(true) }

    var editingReportId by remember { mutableStateOf<Long?>(null) }
    var editingSeq by remember { mutableIntStateOf(1) }

    var tagText by remember { mutableStateOf("") }
    var equipNameText by remember { mutableStateOf("") }
    var motorSerialText by remember { mutableStateOf("") }
    var detailsText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var selectedEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var selectedWorkType by remember { mutableStateOf(WorkType.PREVENTIVE_MAINTENANCE) }
    var workTypeDropdownExpanded by remember { mutableStateOf(false) }

    val additionalEquipRows = remember { mutableStateListOf<EquipmentDraftRow>() }
    val attachments = remember { mutableStateListOf<String>() }
    val spareParts = remember { mutableStateListOf("") }
    val staffRows = remember { mutableStateListOf(StaffDraftRow()) }

    var showEquipmentPicker by remember { mutableStateOf(false) }
    var additionalEquipPickerIndex by remember { mutableStateOf<Int?>(null) }
    var staffPickerIndex by remember { mutableStateOf<Int?>(null) }
    var deleteCandidate by remember { mutableStateOf<MaintenanceReport?>(null) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    // Area - A1 (Crushers & Kiln) live team attendance status for the active report date
    var dateAttendance by remember { mutableStateOf<Map<String, AttendanceRecord>>(emptyMap()) }
    var editTeamMember by remember { mutableStateOf<Pair<Employee, AttendanceRecord?>?>(null) }

    val areaA1Employees = remember(employees) {
        employees.filter { ShiftCycle.isAreaA1Employee(it) }
    }
    val areaA1TeamStatus = remember(areaA1Employees, dateAttendance) {
        areaA1Employees.map { emp -> emp to dateAttendance[emp.codeNo] }
    }

    fun loadReports() {
        scope.launch {
            loading = true
            dailyReports = repository.getReportsByDate(dateKey)
            dateAttendance = repository.getAttendanceForDate(dateKey).associateBy { it.employeeCode }
            loading = false
        }
    }

    LaunchedEffect(dateKey, refreshToken) { loadReports() }

    val uniqueCrewCount = remember(dailyReports) {
        dailyReports.flatMap { it.technicians }.map { it.codeNo.lowercase(Locale.ROOT) }.toSet().size
    }
    val totalAttachments = remember(dailyReports) {
        dailyReports.sumOf { it.attachments.size }
    }
    val workTypeCount = remember(dailyReports) {
        dailyReports.map { it.workType }.toSet().size
    }

    fun findEmployee(query: String): Employee? {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return null
        return employees.firstOrNull {
            it.codeNo.lowercase(Locale.ROOT) == q ||
                it.name.lowercase(Locale.ROOT) == q ||
                (it.sapNo.isNotBlank() && it.sapNo.lowercase(Locale.ROOT) == q)
        }
    }

    fun findEquipment(tag: String): EquipmentItem? {
        val q = tag.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return null
        return equipmentList.firstOrNull { it.tag.lowercase(Locale.ROOT) == q }
    }

    fun clearForm() {
        editingReportId = null
        editingSeq = 1
        selectedEquipment = null
        tagText = ""
        equipNameText = ""
        motorSerialText = ""
        detailsText = ""
        notesText = ""
        selectedWorkType = WorkType.PREVENTIVE_MAINTENANCE
        additionalEquipRows.clear()
        attachments.clear()
        spareParts.clear()
        spareParts.add("")
        staffRows.clear()
        staffRows.add(StaffDraftRow())
    }

    fun startEdit(report: MaintenanceReport) {
        editingReportId = report.id
        editingSeq = report.dailySeq
        tagText = report.equipmentTag
        equipNameText = report.equipmentName
        motorSerialText = report.motorSerialNumber
        detailsText = report.workDetails
        notesText = report.notes
        selectedEquipment = findEquipment(report.equipmentTag)
        selectedWorkType = report.workType
        additionalEquipRows.clear()
        report.additionalEquipment.forEach { ref ->
            additionalEquipRows.add(EquipmentDraftRow(ref.tag, ref.name, ref.serialNumber))
        }
        attachments.clear()
        attachments.addAll(report.attachments)
        spareParts.clear()
        if (report.spareParts.isEmpty()) spareParts.add("") else spareParts.addAll(report.spareParts)
        staffRows.clear()
        if (report.technicians.isEmpty()) {
            staffRows.add(StaffDraftRow())
        } else {
            report.technicians.forEach { t ->
                val emp = findEmployee(t.codeNo) ?: Employee(t.codeNo, t.sapNo, t.name, t.jobTitle)
                staffRows.add(
                    StaffDraftRow(
                        code = t.codeNo,
                        matched = emp,
                        performance = t.performanceScore.toFloat(),
                        safety = t.safetyCompliance.toFloat(),
                        instruction = t.instructionCompliance.toFloat(),
                        housekeeping = t.housekeepingCompliance.toFloat(),
                    ),
                )
            }
        }
        formExpanded = true
    }

    val attachmentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val copied = copyAttachmentsToPrivateStorage(context, uris)
                copied.forEach { path ->
                    if (!attachments.contains(path)) attachments.add(path)
                }
            }
        }
    }

    fun shiftDate(days: Int) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            add(Calendar.DAY_OF_YEAR, days)
        }
        selectedDateMillis = cal.timeInMillis
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply { set(year, month, dayOfMonth, 12, 0, 0) }
                selectedDateMillis = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun saveReport() {
        val tag = tagText.trim()
        val equipName = equipNameText.trim().ifEmpty { tag }
        val details = detailsText.trim()

        if (tag.isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("Please select or enter an Equipment Tag Number.") }
            return
        }
        if (details.isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("Please enter maintenance work details (English or Arabic).") }
            return
        }

        val seenCodes = mutableSetOf<String>()
        val techs = mutableListOf<ReportTechnician>()
        for (row in staffRows) {
            val code = row.code.trim()
            if (code.isEmpty()) continue
            val emp = row.matchedEmployee ?: findEmployee(code)
            if (emp == null) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                scope.launch {
                    snackbarHostState.showSnackbar("Employee code \"$code\" not found. Check code or add in Data tab.")
                }
                return
            }
            val key = emp.codeNo.lowercase(Locale.ROOT)
            if (seenCodes.add(key)) {
                techs.add(
                    ReportTechnician(
                        codeNo = emp.codeNo,
                        sapNo = emp.sapNo,
                        name = emp.name,
                        jobTitle = emp.jobTitle,
                        performanceScore = row.performanceScore.roundToInt(),
                        safetyCompliance = row.safetyScore.roundToInt(),
                        instructionCompliance = row.instructionScore.roundToInt(),
                        housekeepingCompliance = row.housekeepingScore.roundToInt(),
                    ),
                )
            }
        }
        if (techs.isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("Please add at least 1 maintenance employee code to sign.") }
            return
        }

        saving = true
        scope.launch {
            try {
                val extraEquipment = additionalEquipRows
                    .map { EquipmentRef(it.tag.trim(), it.name.trim(), it.serialNumber.trim()) }
                    .filter { it.tag.isNotEmpty() }
                val report = MaintenanceReport(
                    id = editingReportId ?: 0L,
                    reportDate = dateKey,
                    dailySeq = editingSeq,
                    equipmentTag = tag,
                    equipmentName = equipName,
                    workType = selectedWorkType,
                    workDetails = details,
                    motorSerialNumber = motorSerialText.trim(),
                    additionalEquipment = extraEquipment,
                    notes = notesText.trim(),
                    attachments = attachments.toList(),
                    spareParts = spareParts.map { it.trim() }.filter { it.isNotEmpty() }.take(MaintenanceRepository.MAX_SPARE_PARTS),
                    safetyCompliance = techs.map { it.safetyCompliance }.average().roundToInt(),
                    instructionCompliance = techs.map { it.instructionCompliance }.average().roundToInt(),
                    housekeepingCompliance = techs.map { it.housekeepingCompliance }.average().roundToInt(),
                    technicians = techs,
                )
                val isEdit = editingReportId != null
                repository.saveReport(report)
                dailyReports = repository.getReportsByDate(dateKey)
                onDataChanged()
                clearForm()
                snackbarHostState.showSnackbar(
                    if (isEdit) "Report updated successfully." else "Report archived (${dailyReports.size} for $dateKey).",
                )
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Failed to save report: ${e.message}")
            } finally {
                saving = false
            }
        }
    }

    fun exportDailyPdf() {
        scope.launch {
            val file = pdfService.generateDailyReportPdf(
                date = dateKey,
                reports = dailyReports,
                areaA1TeamStatus = areaA1TeamStatus,
            )
            pdfSheetFile = file
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Daily Maintenance Log",
                subtitle = "National Cement Company (NCC)",
                actions = {
                    TopBarExportActions(
                        pdfTestTag = "daily_export_pdf_button",
                        whatsappTestTag = "daily_share_whatsapp_button",
                        onExportPdf = { exportDailyPdf() },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateDailyReportPdf(
                                    date = dateKey,
                                    reports = dailyReports,
                                    areaA1TeamStatus = areaA1TeamStatus,
                                )
                                pdfService.sharePdfToWhatsApp(file, "Daily Maintenance Report ($dateKey) — ${dailyReports.size} entries.")
                            }
                        },
                    )
                },
                bottomContent = {
                    // Embedded precision date strip inside hero header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { shiftDate(-1) },
                            modifier = Modifier.testTag("date_prev_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous day",
                                tint = Color.White,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { openDatePicker() }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("date_picker_trigger"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = AppColors.AccentGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                displayDate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                Icons.Outlined.EditCalendar,
                                contentDescription = null,
                                tint = AppColors.HeaderSub,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        IconButton(
                            onClick = { shiftDate(1) },
                            modifier = Modifier.testTag("date_next_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next day",
                                tint = Color.White,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(AppColors.AccentBright)
                                .clickable { selectedDateMillis = System.currentTimeMillis() }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("date_today_button"),
                        ) {
                            Text(
                                "Today",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Daily Snapshot Gauge & Quick Stats
                item {
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularGauge(
                                progress = (dailyReports.size / 10f).coerceIn(0f, 1f),
                                label = "Daily Goal",
                                centerText = "${dailyReports.size}/10",
                                color = if (dailyReports.size >= 10) AppColors.WhatsApp else AppColors.AccentBright,
                                ringSize = 62.dp,
                                strokeWidth = 6.dp,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile(
                                        label = "Crew Active",
                                        value = "$uniqueCrewCount",
                                        icon = Icons.Outlined.Groups,
                                        color = AppColors.Primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatTile(
                                        label = "Categories",
                                        value = "$workTypeCount",
                                        icon = Icons.Outlined.Category,
                                        color = AppColors.InfoTeal,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatTile(
                                        label = "Attachments",
                                        value = "$totalAttachments",
                                        icon = Icons.Outlined.AttachFile,
                                        color = AppColors.Accent,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatTile(
                                        label = "Plant Tags",
                                        value = "${equipmentList.size}",
                                        icon = Icons.Outlined.PrecisionManufacturing,
                                        color = AppColors.PrimaryLight,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Area - A1 Team Status (Crushers & Kiln) with color-coded statuses & inline edit
                item {
                    AreaA1TeamStatusCard(
                        dateKey = dateKey,
                        teamStatus = areaA1TeamStatus,
                        onEditEmployeeStatus = { emp, rec ->
                            editTeamMember = emp to rec
                        },
                    )
                }

                // Add / Edit Report Form Card
                item {
                    SectionCard(
                        stripeColor = if (editingReportId != null) AppColors.AccentBright else AppColors.Primary,
                        borderColor = if (editingReportId != null) AppColors.Accent else AppColors.Border,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { formExpanded = !formExpanded }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (editingReportId != null) AppColors.AccentSoft else AppColors.PrimarySoft,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (editingReportId != null) Icons.Outlined.EditNote else Icons.Outlined.AddCircleOutline,
                                        contentDescription = null,
                                        tint = if (editingReportId != null) AppColors.Accent else AppColors.Primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (editingReportId != null) {
                                            "Editing Report #$editingSeq"
                                        } else {
                                            "New Maintenance Report (#${dailyReports.size + 1})"
                                        },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (editingReportId != null) AppColors.WarningText else AppColors.PrimaryDeep,
                                    )
                                    Text(
                                        text = if (editingReportId != null) "Updating archived record for $dateKey" else "Log motor maintenance, spare parts & crew",
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                if (editingReportId != null) {
                                    TextButton(onClick = { clearForm() }) {
                                        Text("Cancel", fontSize = 12.sp, color = AppColors.ErrorText)
                                    }
                                }
                                Icon(
                                    imageVector = if (formExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "Toggle form",
                                    tint = AppColors.TextMuted,
                                )
                            }

                            AnimatedVisibility(visible = formExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
                                ) {
                                    HorizontalDivider(color = AppColors.BorderSubtle)
                                    Spacer(Modifier.height(14.dp))

                                    FormSectionHeader(
                                        step = "01",
                                        title = "Equipment Identification",
                                        icon = Icons.Outlined.PrecisionManufacturing,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = tagText,
                                            onValueChange = { valStr ->
                                                tagText = valStr
                                                val match = findEquipment(valStr)
                                                selectedEquipment = match
                                                if (match != null) equipNameText = match.description
                                            },
                                            label = { Text("Tag No.") },
                                            placeholder = { Text("Select tag...") },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = { showEquipmentPicker = true },
                                                    modifier = Modifier.testTag("browse_equipment_button"),
                                                ) {
                                                    Icon(Icons.Outlined.Search, contentDescription = "Browse tags", tint = AppColors.Primary)
                                                }
                                            },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(5f)
                                                .testTag("report_tag_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = AppColors.Border,
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                            ),
                                        )
                                        OutlinedTextField(
                                            value = equipNameText,
                                            onValueChange = { equipNameText = it },
                                            readOnly = selectedEquipment != null,
                                            label = { Text("Equipment Name") },
                                            singleLine = true,
                                            modifier = Modifier.weight(6f),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = AppColors.Border,
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                            ),
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = motorSerialText,
                                        onValueChange = { motorSerialText = it },
                                        label = { Text("Motor Serial Number (optional)") },
                                        placeholder = { Text("Enter serial number manually") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("report_serial_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = AppColors.Border,
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                    selectedEquipment?.takeIf { it.quickSpecSummary.isNotBlank() }?.let { eq ->
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(AppColors.PrimarySoft)
                                                .border(1.dp, AppColors.Primary.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Outlined.Info, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = eq.quickSpecSummary,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                color = AppColors.Primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    // Additional equipment rows on the same report
                                    additionalEquipRows.forEachIndexed { idx, extra ->
                                        Spacer(Modifier.height(8.dp))
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(AppColors.SurfaceMuted)
                                                .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(12.dp))
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "Additional Equipment #${idx + 2}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.PrimaryDeep,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                IconButton(onClick = { additionalEquipRows.removeAt(idx) }) {
                                                    Icon(
                                                        Icons.Outlined.RemoveCircleOutline,
                                                        contentDescription = "Remove additional equipment",
                                                        tint = AppColors.ErrorText,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedTextField(
                                                    value = extra.tag,
                                                    onValueChange = { valStr ->
                                                        extra.tag = valStr
                                                        val match = findEquipment(valStr)
                                                        if (match != null) extra.name = match.description
                                                    },
                                                    label = { Text("Tag No.") },
                                                    trailingIcon = {
                                                        IconButton(
                                                            onClick = { additionalEquipPickerIndex = idx },
                                                            modifier = Modifier.testTag("browse_extra_equipment_button_$idx"),
                                                        ) {
                                                            Icon(Icons.Outlined.Search, contentDescription = "Browse tag", tint = AppColors.Primary)
                                                        }
                                                    },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(5f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = AppColors.Surface,
                                                        unfocusedContainerColor = AppColors.Surface,
                                                        unfocusedBorderColor = AppColors.Border,
                                                    ),
                                                )
                                                OutlinedTextField(
                                                    value = extra.name,
                                                    onValueChange = { extra.name = it },
                                                    label = { Text("Equipment Name") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(6f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = AppColors.Surface,
                                                        unfocusedContainerColor = AppColors.Surface,
                                                        unfocusedBorderColor = AppColors.Border,
                                                    ),
                                                )
                                            }
                                            OutlinedTextField(
                                                value = extra.serialNumber,
                                                onValueChange = { extra.serialNumber = it },
                                                label = { Text("Motor Serial No. (optional)") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = AppColors.Surface,
                                                    unfocusedContainerColor = AppColors.Surface,
                                                    unfocusedBorderColor = AppColors.Border,
                                                ),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { additionalEquipRows.add(EquipmentDraftRow()) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("add_additional_equipment_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                    ) {
                                        Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (additionalEquipRows.isEmpty()) "Add Another Equipment to Report" else "Add Equipment (${additionalEquipRows.size + 1} total)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.Primary,
                                        )
                                    }

                                    Spacer(Modifier.height(16.dp))
                                    FormSectionHeader(
                                        step = "02",
                                        title = "Work Category & Details",
                                        icon = Icons.Outlined.Description,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    ExposedDropdownMenuBox(
                                        expanded = workTypeDropdownExpanded,
                                        onExpandedChange = { workTypeDropdownExpanded = !workTypeDropdownExpanded },
                                    ) {
                                        OutlinedTextField(
                                            value = "${selectedWorkType.labelEn} • ${selectedWorkType.labelAr}",
                                            onValueChange = {},
                                            readOnly = true,
                                            leadingIcon = {
                                                Icon(selectedWorkType.icon, contentDescription = null, tint = selectedWorkType.color, modifier = Modifier.size(19.dp))
                                            },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = workTypeDropdownExpanded)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                            shape = RoundedCornerShape(12.dp),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = selectedWorkType.color.copy(alpha = 0.4f),
                                                focusedBorderColor = selectedWorkType.color,
                                                unfocusedContainerColor = selectedWorkType.color.copy(alpha = 0.05f),
                                                focusedContainerColor = selectedWorkType.color.copy(alpha = 0.05f),
                                            ),
                                        )
                                        ExposedDropdownMenu(
                                            expanded = workTypeDropdownExpanded,
                                            onDismissRequest = { workTypeDropdownExpanded = false },
                                        ) {
                                            WorkType.entries.forEach { wt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(wt.icon, contentDescription = null, tint = wt.color, modifier = Modifier.size(18.dp))
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                "${wt.labelEn} • ${wt.labelAr}",
                                                                fontSize = 13.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedWorkType = wt
                                                        workTypeDropdownExpanded = false
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    val detailsDir = detectLayoutDirection(detailsText)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Maintenance details",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.TextMuted,
                                        )
                                        Spacer(Modifier.weight(1f))
                                        TagChip(
                                            text = if (detailsDir == LayoutDirection.Rtl) "RTL" else "LTR",
                                            color = AppColors.PrimaryLight,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides detailsDir) {
                                        OutlinedTextField(
                                            value = detailsText,
                                            onValueChange = { detailsText = it },
                                            placeholder = { Text("Write maintenance work details...") },
                                            minLines = 3,
                                            maxLines = 6,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("report_details_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = AppColors.Border,
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                            ),
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    val notesDir = detectLayoutDirection(notesText)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Notes / Observations (ملاحظات)",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.TextMuted,
                                        )
                                        Spacer(Modifier.weight(1f))
                                        TagChip(
                                            text = if (notesDir == LayoutDirection.Rtl) "RTL" else "LTR",
                                            color = AppColors.InfoTeal,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides notesDir) {
                                        OutlinedTextField(
                                            value = notesText,
                                            onValueChange = { notesText = it },
                                            placeholder = { Text("Add optional maintenance notes or observations...") },
                                            minLines = 2,
                                            maxLines = 5,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("report_notes_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedBorderColor = AppColors.Border,
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                            ),
                                        )
                                    }

                                    Spacer(Modifier.height(16.dp))
                                    FormSectionHeader(
                                        step = "03",
                                        title = "Attachments & Spare Parts",
                                        icon = Icons.Outlined.Build,
                                        trailing = {
                                            TextButton(
                                                onClick = { if (spareParts.size < MaintenanceRepository.MAX_SPARE_PARTS) spareParts.add("") },
                                                enabled = spareParts.size < MaintenanceRepository.MAX_SPARE_PARTS,
                                            ) {
                                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text("Add Part", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        },
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            attachmentLauncher.launch(
                                                arrayOf(
                                                    "image/*",
                                                    "application/pdf",
                                                    "application/vnd.ms-excel",
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                    "application/msword",
                                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                ),
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("add_attachments_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.3f)),
                                    ) {
                                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Attach files (${attachments.size}) — Photos / PDF / Excel / Word",
                                            fontSize = 12.sp,
                                            color = AppColors.Primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    attachments.forEachIndexed { idx, path ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(AppColors.SurfaceMuted)
                                                .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                                                .padding(start = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Primary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = File(path).name,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(onClick = { attachments.removeAt(idx) }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", tint = AppColors.ErrorText, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    spareParts.forEachIndexed { idx, value ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            OutlinedTextField(
                                                value = value,
                                                onValueChange = { spareParts[idx] = it },
                                                label = { Text("Spare part ${idx + 1}") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedBorderColor = AppColors.Border,
                                                    focusedContainerColor = AppColors.SurfaceMuted,
                                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                                ),
                                            )
                                            if (spareParts.size > 1) {
                                                IconButton(onClick = { spareParts.removeAt(idx) }) {
                                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove part", tint = AppColors.ErrorText)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    FormSectionHeader(
                                        step = "04",
                                        title = "Assigned Team — القائمين بالعمل (${staffRows.size}/${MaintenanceRepository.MAX_TECHS_PER_REPORT})",
                                        icon = Icons.Outlined.Groups,
                                        trailing = {
                                            TextButton(
                                                onClick = {
                                                    if (staffRows.size < MaintenanceRepository.MAX_TECHS_PER_REPORT) {
                                                        staffRows.add(StaffDraftRow())
                                                    } else {
                                                        FeedbackHelper.playErrorSoundAndHaptic(context)
                                                        scope.launch { snackbarHostState.showSnackbar("Maximum 6 maintenance staff per report.") }
                                                    }
                                                },
                                                modifier = Modifier.testTag("add_staff_row_button"),
                                            ) {
                                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Add Member", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        },
                                    )
                                    Spacer(Modifier.height(6.dp))

                                    staffRows.forEachIndexed { idx, row ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(AppColors.SurfaceMuted)
                                                .border(
                                                    1.dp,
                                                    when {
                                                        row.matchedEmployee != null -> AppColors.SuccessBorder.copy(alpha = 0.55f)
                                                        row.notFound -> AppColors.ErrorBorder
                                                        else -> AppColors.BorderSubtle
                                                    },
                                                    RoundedCornerShape(12.dp),
                                                )
                                                .padding(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = row.code,
                                                    onValueChange = { valStr ->
                                                        row.code = valStr
                                                        val emp = findEmployee(valStr)
                                                        row.matchedEmployee = emp
                                                        row.notFound = valStr.isNotBlank() && emp == null
                                                    },
                                                    label = { Text("Code #${idx + 1}") },
                                                    singleLine = true,
                                                    modifier = Modifier.width(106.dp),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = AppColors.Surface,
                                                        unfocusedContainerColor = AppColors.Surface,
                                                    ),
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            when {
                                                                row.matchedEmployee != null -> AppColors.SuccessBg
                                                                row.notFound -> AppColors.ErrorBg
                                                                else -> AppColors.Surface
                                                            },
                                                        )
                                                        .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = row.matchedEmployee?.name ?: if (row.notFound) "Code not found" else "Enter code or pick",
                                                            fontSize = 12.5.sp,
                                                            fontWeight = if (row.matchedEmployee != null) FontWeight.Bold else FontWeight.Medium,
                                                            color = when {
                                                                row.matchedEmployee != null -> AppColors.SuccessText
                                                                row.notFound -> AppColors.ErrorText
                                                                else -> AppColors.TextMuted
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        row.matchedEmployee?.jobTitle?.takeIf { it.isNotBlank() }?.let { jt ->
                                                            Text(jt, fontSize = 10.5.sp, color = AppColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { staffPickerIndex = idx },
                                                        modifier = Modifier.testTag("pick_employee_button_$idx"),
                                                    ) {
                                                        Icon(Icons.Outlined.Badge, contentDescription = "Pick employee", tint = AppColors.Primary, modifier = Modifier.size(20.dp))
                                                    }
                                                }
                                                if (staffRows.size > 1) {
                                                    IconButton(onClick = { staffRows.removeAt(idx) }) {
                                                        Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove staff", tint = AppColors.ErrorText, modifier = Modifier.size(20.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    Button(
                                        onClick = { saveReport() },
                                        enabled = !saving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("save_report_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (editingReportId != null) AppColors.Accent else AppColors.Primary,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        if (saving) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(if (editingReportId != null) Icons.Outlined.Check else Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(19.dp))
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (editingReportId != null) "Update Maintenance Report" else "Save & Archive Report",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Archived Section Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Archived Reports",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextDark,
                            )
                            Text(
                                text = "$dateKey • ${dailyReports.size} logged entries",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = AppColors.TextMuted,
                            )
                        }
                        if (dailyReports.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { exportDailyPdf() },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AppColors.WhatsApp.copy(alpha = 0.14f),
                                    contentColor = AppColors.WhatsAppDark,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (loading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AppColors.Primary)
                        }
                    }
                } else if (dailyReports.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Assignment,
                            title = "No Reports Archived for $dateKey",
                            subtitle = "Use the form above to log equipment maintenance, attach photos, assign technicians, and export a branded PDF.",
                        )
                    }
                } else {
                    items(dailyReports, key = { it.id }) { report ->
                        DailyReportCard(
                            report = report,
                            onEdit = { startEdit(report) },
                            onDelete = { deleteCandidate = report },
                        )
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }

    if (showEquipmentPicker) {
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            onDismiss = { showEquipmentPicker = false },
            onSelect = { eq ->
                selectedEquipment = eq
                tagText = eq.tag
                equipNameText = eq.description
                showEquipmentPicker = false
            },
        )
    }

    additionalEquipPickerIndex?.let { idx ->
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            onDismiss = { additionalEquipPickerIndex = null },
            onSelect = { eq ->
                if (idx in additionalEquipRows.indices) {
                    additionalEquipRows[idx].tag = eq.tag
                    additionalEquipRows[idx].name = eq.description
                }
                additionalEquipPickerIndex = null
            },
        )
    }

    staffPickerIndex?.let { idx ->
        EmployeePickerSheet(
            employees = employees,
            onDismiss = { staffPickerIndex = null },
            onSelect = { emp ->
                if (idx in staffRows.indices) {
                    staffRows[idx].code = emp.codeNo
                    staffRows[idx].matchedEmployee = emp
                    staffRows[idx].notFound = false
                }
                staffPickerIndex = null
            },
        )
    }

    deleteCandidate?.let { report ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Report?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete Report #${report.dailySeq} (${report.equipmentTag}) from ${report.reportDate}?") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        scope.launch {
                            repository.deleteReport(report.id)
                            if (editingReportId == report.id) clearForm()
                            dailyReports = repository.getReportsByDate(dateKey)
                            onDataChanged()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
        )
    }

    editTeamMember?.let { (emp, rec) ->
        AttendanceStatusPickerDialog(
            employee = emp,
            dateKey = dateKey,
            currentStatus = AttendanceStatus.fromStored(rec?.status),
            currentNotes = rec?.notes.orEmpty(),
            onDismiss = { editTeamMember = null },
            onSelect = { newStatus, notes ->
                editTeamMember = null
                scope.launch {
                    repository.saveAttendance(
                        employeeCode = emp.codeNo,
                        date = dateKey,
                        status = newStatus.key,
                        notes = notes,
                    )
                    dateAttendance = repository.getAttendanceForDate(dateKey).associateBy { it.employeeCode }
                    onDataChanged()
                    if (newStatus.isAlert) {
                        FeedbackHelper.playWarningChime(context)
                    } else {
                        FeedbackHelper.playSuccessChime()
                    }
                    snackbarHostState.showSnackbar("${emp.name} → ${newStatus.labelEn} ($dateKey)")
                }
            },
        )
    }

    pdfSheetFile?.let { file ->
        PdfActionsSheet(
            pdfFile = file,
            title = "Daily Maintenance Report ($dateKey)",
            shareMessage = "Daily Maintenance Report — $dateKey (${dailyReports.size} entries).",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = {
                scope.launch {
                    snackbarHostState.showSnackbar("No PDF viewer app found. Use Share to open or save.")
                }
            },
        )
    }
}

@Composable
private fun ComplianceSlider(label: String, value: Float, onChanged: (Float) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 11.sp, color = AppColors.TextSecondary, modifier = Modifier.weight(1f))
            TagChip(
                text = "${value.roundToInt()}%",
                color = if (value >= 80f) AppColors.SuccessText else if (value >= 50f) AppColors.WarningText else AppColors.ErrorText,
            )
        }
        Slider(
            value = value,
            onValueChange = onChanged,
            valueRange = 0f..100f,
            steps = 19,
            colors = SliderDefaults.colors(
                thumbColor = AppColors.Primary,
                activeTrackColor = AppColors.Primary,
                inactiveTrackColor = AppColors.Border,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyReportCard(
    report: MaintenanceReport,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val dir = detectLayoutDirection(report.workDetails)
    SectionCard(stripeColor = report.workType.color) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.PrimaryDeep)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "#${report.dailySeq}",
                        fontFamily = MonoFontFamily,
                        color = AppColors.AccentGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    TagChip(text = report.equipmentTag)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        report.equipmentName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                WorkTypeBadge(workType = report.workType, compact = true)
            }

            if (report.motorSerialNumber.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "S/N: ${report.motorSerialNumber}",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.5.sp,
                    color = AppColors.TextMuted,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (report.additionalEquipment.isNotEmpty()) {
                Spacer(Modifier.height(7.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    report.additionalEquipment.forEach { ref ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(AppColors.PrimarySoft.copy(alpha = 0.55f))
                                .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(9.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TagChip(text = ref.tag, color = AppColors.Primary)
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (ref.name.isNotBlank()) {
                                    Text(ref.name, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (ref.serialNumber.isNotBlank()) {
                                    Text("S/N: ${ref.serialNumber}", fontFamily = MonoFontFamily, fontSize = 9.5.sp, color = AppColors.TextMuted)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.SurfaceMuted)
                        .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(11.dp),
                ) {
                    Text(report.workDetails, fontSize = 13.sp, color = AppColors.TextDark, lineHeight = 19.sp)
                }
            }

            if (report.notes.isNotBlank()) {
                Spacer(Modifier.height(7.dp))
                val notesDir = detectLayoutDirection(report.notes)
                CompositionLocalProvider(LocalLayoutDirection provides notesDir) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.AccentSoft.copy(alpha = 0.55f))
                            .border(1.dp, AppColors.Accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Notes • ملاحظات",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.WarningText,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(report.notes, fontSize = 12.sp, color = AppColors.TextDark, lineHeight = 17.sp)
                    }
                }
            }

            if (report.spareParts.isNotEmpty() || report.attachments.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (report.spareParts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.AccentSoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Build, contentDescription = null, tint = AppColors.WarningText, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                report.spareParts.joinToString(", "),
                                fontSize = 10.5.sp,
                                color = AppColors.WarningText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (report.attachments.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.PrimarySoft)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                "${report.attachments.size} file(s)",
                                fontSize = 10.5.sp,
                                color = AppColors.Primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Assigned Team • القائمين على العمل (${report.technicians.size})",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.PrimaryDeep,
            )
            Spacer(Modifier.height(5.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                report.technicians.forEachIndexed { idx, t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.PrimarySoft.copy(alpha = 0.5f))
                            .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Primary,
                            modifier = Modifier.width(20.dp),
                        )
                        Text(
                            text = t.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (t.jobTitle.isNotBlank()) {
                            Text(
                                text = t.jobTitle,
                                fontSize = 10.sp,
                                color = AppColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        Text(
                            text = t.codeNo,
                            fontFamily = MonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = AppColors.BorderSubtle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = AppColors.ErrorText),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private suspend fun copyAttachmentsToPrivateStorage(context: Context, uris: List<Uri>): List<String> =
    withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "report_attachments").apply { mkdirs() }
        val result = mutableListOf<String>()
        uris.forEach { uri ->
            try {
                var displayName = "attachment"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) displayName = c.getString(0) ?: displayName
                }
                val safe = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
                val target = File(dir, safe)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                if (target.exists() && target.length() > 0) result.add(target.absolutePath)
            } catch (_: Exception) {
                // Skip unreadable uri
            }
        }
        result
    }
