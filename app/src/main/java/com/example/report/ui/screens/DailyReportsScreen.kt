package com.example.report.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.example.report.ui.components.AccordionSectionCard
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

private class StaffDraftRow(
    code: String = "",
    matched: Employee? = null,
) {
    var code by mutableStateOf(code)
    var matchedEmployee by mutableStateOf(matched)
    var notFound by mutableStateOf(false)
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
    var formExpanded by remember { mutableStateOf(false) }
    var activeReportStep by remember { mutableStateOf<Int?>(1) }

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

    val extraEquipment = remember { mutableStateListOf<EquipmentRef>() }
    val attachments = remember { mutableStateListOf<String>() }
    val spareParts = remember { mutableStateListOf("") }
    val staffRows = remember { mutableStateListOf(StaffDraftRow()) }

    var showEquipmentPicker by remember { mutableStateOf(false) }
    var extraEquipmentPickerIndex by remember { mutableStateOf<Int?>(null) }
    var staffPickerIndex by remember { mutableStateOf<Int?>(null) }
    var deleteCandidate by remember { mutableStateOf<MaintenanceReport?>(null) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    // Selectable team section (Area1 / AREA2 / shift staff / All) for the active report date
    var dateAttendance by remember { mutableStateOf<Map<String, AttendanceRecord>>(emptyMap()) }
    var editTeamMember by remember { mutableStateOf<Pair<Employee, AttendanceRecord?>?>(null) }
    var selectedTeamSection by remember { mutableStateOf("AREA1") }

    val teamSectionCounts = remember(employees) {
        mapOf(
            "AREA1" to employees.count { ShiftCycle.areaGroupOrder(it.area) == 0 },
            "AREA2" to employees.count { ShiftCycle.areaGroupOrder(it.area) == 1 },
            "SHIFT" to employees.count { ShiftCycle.areaGroupOrder(it.area) == 3 },
            "ALL" to employees.size,
        )
    }
    val selectedTeamTitle = when (selectedTeamSection) {
        "AREA1" -> "Area1 Team — Crushers & Kiln"
        "AREA2" -> "AREA2 Team — Raw & Cement Mill"
        "SHIFT" -> "shift staff — Rotating Shift"
        else -> "All Sections — Maintenance Staff"
    }
    val selectedTeamPdfTitle = when (selectedTeamSection) {
        "AREA1" -> "AREA1 TEAM STATUS  •  CRUSHERS & KILN"
        "AREA2" -> "AREA2 TEAM STATUS  •  RAW & CEMENT MILL"
        "SHIFT" -> "SHIFT STAFF STATUS  •  ROTATING SHIFT"
        else -> "ALL SECTIONS TEAM STATUS"
    }
    val selectedSectionEmployees = remember(employees, selectedTeamSection) {
        when (selectedTeamSection) {
            "AREA1" -> employees.filter { ShiftCycle.areaGroupOrder(it.area) == 0 }
            "AREA2" -> employees.filter { ShiftCycle.areaGroupOrder(it.area) == 1 }
            "SHIFT" -> employees.filter { ShiftCycle.areaGroupOrder(it.area) == 3 }
            else -> employees
        }
    }
    val areaA1TeamStatus = remember(selectedSectionEmployees, dateAttendance) {
        selectedSectionEmployees.map { emp -> emp to dateAttendance[emp.codeNo] }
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
        extraEquipment.clear()
        selectedWorkType = WorkType.PREVENTIVE_MAINTENANCE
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
        extraEquipment.clear()
        extraEquipment.addAll(report.additionalEquipment)
        selectedEquipment = findEquipment(report.equipmentTag)
        selectedWorkType = report.workType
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
                    ),
                )
            }
        }
        formExpanded = true
        activeReportStep = 1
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
                        performanceScore = 100,
                        safetyCompliance = 100,
                        instructionCompliance = 100,
                        housekeepingCompliance = 100,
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
                val report = MaintenanceReport(
                    id = editingReportId ?: 0L,
                    reportDate = dateKey,
                    dailySeq = editingSeq,
                    equipmentTag = tag,
                    equipmentName = equipName,
                    additionalEquipment = extraEquipment
                        .map { it.copy(tag = it.tag.trim(), name = it.name.trim()) }
                        .filter { it.tag.isNotBlank() },
                    workType = selectedWorkType,
                    workDetails = details,
                    notes = notesText.trim(),
                    motorSerialNumber = motorSerialText.trim(),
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
                teamSectionTitle = selectedTeamPdfTitle,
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
                                    teamSectionTitle = selectedTeamPdfTitle,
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

                // Selectable Team Status Card (Area1 / AREA2 / shift staff / All)
                item {
                    AreaA1TeamStatusCard(
                        dateKey = dateKey,
                        teamStatus = areaA1TeamStatus,
                        teamTitle = selectedTeamTitle,
                        selectedSection = selectedTeamSection,
                        sectionCounts = teamSectionCounts,
                        onSelectSection = { selectedTeamSection = it },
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

                            AnimatedVisibility(
                                visible = formExpanded,
                                enter = expandVertically(spring(dampingRatio = 0.84f, stiffness = 360f)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                            ) {
                                val extraCount = extraEquipment.count { it.tag.isNotBlank() || it.name.isNotBlank() }
                                val partsCount = spareParts.count { it.isNotBlank() }
                                val matchedCrew = staffRows.count { it.matchedEmployee != null }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HorizontalDivider(color = AppColors.BorderSubtle)
                                    Text(
                                        text = "اضغط على أي نافذة بالأسفل لفتحها — تُخفى النوافذ الأخرى تلقائياً لتركيز أوضح",
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                    )

                                    // Panel 01: Equipment (Optional)
                                    AccordionSectionCard(
                                        step = "01",
                                        title = "المعدة والتاج (اختياري)",
                                        subtitle = if (tagText.isNotBlank()) {
                                            buildString {
                                                append(tagText)
                                                if (equipNameText.isNotBlank()) append(" • $equipNameText")
                                                if (extraCount > 0) append(" (+$extraCount)")
                                            }
                                        } else {
                                            "تقرير عام بدون معدة — اضغط لاختيار تاج أو رقم محرك"
                                        },
                                        icon = Icons.Outlined.PrecisionManufacturing,
                                        accentColor = AppColors.Primary,
                                        badgeText = if (extraCount > 0) "+$extraCount" else null,
                                        isComplete = tagText.isNotBlank(),
                                        expanded = activeReportStep == 1,
                                        onToggle = { activeReportStep = if (activeReportStep == 1) null else 1 },
                                        testTag = "report_panel_equipment",
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = tagText,
                                                onValueChange = { valStr ->
                                                    tagText = valStr
                                                    val match = findEquipment(valStr)
                                                    selectedEquipment = match
                                                    if (match != null) equipNameText = match.description
                                                },
                                                label = { Text("Tag No. (اختياري)") },
                                                placeholder = { Text("اختر تاج...") },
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
                                                label = { Text("اسم المعدة") },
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
                                            label = { Text("الرقم التسلسلي للمحرك (اختياري)") },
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

                                        Spacer(Modifier.height(8.dp))
                                        extraEquipment.forEachIndexed { idx, eqRef ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = eqRef.tag,
                                                    onValueChange = { valStr ->
                                                        val match = findEquipment(valStr)
                                                        extraEquipment[idx] = EquipmentRef(
                                                            tag = valStr,
                                                            name = match?.description ?: eqRef.name,
                                                        )
                                                    },
                                                    label = { Text("Tag #${idx + 2}") },
                                                    trailingIcon = {
                                                        IconButton(
                                                            onClick = { extraEquipmentPickerIndex = idx },
                                                            modifier = Modifier.testTag("browse_extra_equipment_$idx"),
                                                        ) {
                                                            Icon(Icons.Outlined.Search, contentDescription = "Pick additional tag", tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                                                        }
                                                    },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(5f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        unfocusedBorderColor = AppColors.Border,
                                                        focusedContainerColor = AppColors.SurfaceMuted,
                                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                                    ),
                                                )
                                                OutlinedTextField(
                                                    value = eqRef.name,
                                                    onValueChange = { extraEquipment[idx] = eqRef.copy(name = it) },
                                                    label = { Text("الاسم") },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(5f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        unfocusedBorderColor = AppColors.Border,
                                                        focusedContainerColor = AppColors.SurfaceMuted,
                                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                                    ),
                                                )
                                                IconButton(onClick = { extraEquipment.removeAt(idx) }) {
                                                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove equipment", tint = AppColors.ErrorText, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                        TextButton(
                                            onClick = { extraEquipment.add(EquipmentRef(tag = "", name = "")) },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("add_equipment_button"),
                                        ) {
                                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "إضافة معدة أخرى • Add Equipment",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.Primary,
                                            )
                                        }
                                    }

                                    // Panel 02: Work Category & Details
                                    AccordionSectionCard(
                                        step = "02",
                                        title = "نوع العمل والتفاصيل",
                                        subtitle = if (detailsText.isNotBlank()) {
                                            "${selectedWorkType.labelAr} • تم إدخال ${detailsText.length} حرف"
                                        } else {
                                            "${selectedWorkType.labelAr} • مطلوب كتابة وصف العمل"
                                        },
                                        icon = Icons.Outlined.Description,
                                        accentColor = selectedWorkType.color,
                                        isComplete = detailsText.isNotBlank(),
                                        expanded = activeReportStep == 2,
                                        onToggle = { activeReportStep = if (activeReportStep == 2) null else 2 },
                                        testTag = "report_panel_details",
                                    ) {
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
                                                text = "تفاصيل الصيانة • Maintenance Details",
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
                                                placeholder = { Text("اكتب تفاصيل العمل المنفذ...") },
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
                                                text = "ملاحظات (اختياري)",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.WarningText,
                                            )
                                            Spacer(Modifier.weight(1f))
                                            TagChip(
                                                text = if (notesDir == LayoutDirection.Rtl) "RTL" else "LTR",
                                                color = AppColors.Accent,
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides notesDir) {
                                            OutlinedTextField(
                                                value = notesText,
                                                onValueChange = { notesText = it },
                                                placeholder = { Text("ملاحظات أو توصيات متابعة...") },
                                                minLines = 2,
                                                maxLines = 4,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("report_notes_input"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    unfocusedBorderColor = AppColors.WarningBorder.copy(alpha = 0.6f),
                                                    focusedBorderColor = AppColors.Accent,
                                                    focusedContainerColor = AppColors.WarningBg.copy(alpha = 0.45f),
                                                    unfocusedContainerColor = AppColors.WarningBg.copy(alpha = 0.35f),
                                                ),
                                            )
                                        }
                                    }

                                    // Panel 03: Attachments & Spare Parts
                                    AccordionSectionCard(
                                        step = "03",
                                        title = "المرفقات وقطع الغيار",
                                        subtitle = if (attachments.isEmpty() && partsCount == 0) {
                                            "اختياري — صور أو ملفات أو قطع مستبدلة"
                                        } else {
                                            "${attachments.size} مرفق • $partsCount قطعة غيار"
                                        },
                                        icon = Icons.Outlined.Build,
                                        accentColor = AppColors.InfoTeal,
                                        badgeText = if (attachments.size + partsCount > 0) "${attachments.size + partsCount}" else null,
                                        isComplete = attachments.isNotEmpty() || partsCount > 0,
                                        expanded = activeReportStep == 3,
                                        onToggle = { activeReportStep = if (activeReportStep == 3) null else 3 },
                                        testTag = "report_panel_attachments",
                                    ) {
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
                                                "إرفاق ملفات (${attachments.size}) — صور / PDF / Excel / Word",
                                                fontSize = 11.5.sp,
                                                color = AppColors.Primary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                                                    label = { Text("قطعة غيار ${idx + 1}") },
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
                                        TextButton(
                                            onClick = { if (spareParts.size < MaintenanceRepository.MAX_SPARE_PARTS) spareParts.add("") },
                                            enabled = spareParts.size < MaintenanceRepository.MAX_SPARE_PARTS,
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("إضافة قطعة غيار أخرى", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    // Panel 04: Assigned Team
                                    AccordionSectionCard(
                                        step = "04",
                                        title = "القائمون على العمل",
                                        subtitle = if (matchedCrew > 0) {
                                            "$matchedCrew من ${staffRows.size} فني محدد"
                                        } else {
                                            "اضغط لإضافة كود أو اختيار الفنيين (حتى ${MaintenanceRepository.MAX_TECHS_PER_REPORT})"
                                        },
                                        icon = Icons.Outlined.Groups,
                                        accentColor = AppColors.Accent,
                                        badgeText = "$matchedCrew/${MaintenanceRepository.MAX_TECHS_PER_REPORT}",
                                        isComplete = matchedCrew > 0,
                                        expanded = activeReportStep == 4,
                                        onToggle = { activeReportStep = if (activeReportStep == 4) null else 4 },
                                        testTag = "report_panel_team",
                                    ) {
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
                                                        label = { Text("كود #${idx + 1}") },
                                                        singleLine = true,
                                                        modifier = Modifier.width(102.dp),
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
                                                                text = row.matchedEmployee?.name ?: if (row.notFound) "الكود غير موجود" else "أدخل الكود أو اختر",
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
                                        TextButton(
                                            onClick = {
                                                if (staffRows.size < MaintenanceRepository.MAX_TECHS_PER_REPORT) {
                                                    staffRows.add(StaffDraftRow())
                                                } else {
                                                    FeedbackHelper.playErrorSoundAndHaptic(context)
                                                    scope.launch { snackbarHostState.showSnackbar("الحد الأقصى 6 فنيين في التقرير الواحد.") }
                                                }
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("add_staff_row_button"),
                                        ) {
                                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("إضافة فني آخر", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))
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
                                            text = if (editingReportId != null) "تحديث التقرير • Update Report" else "حفظ وأرشفة التقرير • Save",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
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

    if (showEquipmentPicker || extraEquipmentPickerIndex != null) {
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            onDismiss = {
                showEquipmentPicker = false
                extraEquipmentPickerIndex = null
            },
            onSelect = { eq ->
                val targetExtra = extraEquipmentPickerIndex
                if (targetExtra != null && targetExtra in extraEquipment.indices) {
                    extraEquipment[targetExtra] = EquipmentRef(tag = eq.tag, name = eq.description)
                } else {
                    selectedEquipment = eq
                    tagText = eq.tag
                    equipNameText = eq.description
                }
                showEquipmentPicker = false
                extraEquipmentPickerIndex = null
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
                    if (report.equipmentTag.isNotBlank()) {
                        TagChip(text = report.equipmentTag)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            report.equipmentName.ifBlank { report.equipmentTag },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (report.equipmentName.isNotBlank()) {
                        Text(
                            report.equipmentName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        TagChip(text = "عام • بدون معدة", color = AppColors.TextSecondary)
                    }
                }
                Spacer(Modifier.width(6.dp))
                WorkTypeBadge(workType = report.workType, compact = true)
            }

            if (report.additionalEquipment.isNotEmpty()) {
                Spacer(Modifier.height(7.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    report.additionalEquipment.forEach { eqRef ->
                        val label = if (eqRef.name.isNotBlank()) "${eqRef.tag} • ${eqRef.name}" else eqRef.tag
                        Text(
                            text = "+ $label",
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.PrimarySoft)
                                .border(1.dp, AppColors.Primary.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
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
                CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(report.notes)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.WarningBg)
                            .border(1.dp, AppColors.WarningBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "ملاحظات • Notes",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.WarningText,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = report.notes,
                            fontSize = 12.sp,
                            color = AppColors.TextDark,
                            lineHeight = 18.sp,
                        )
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

            Spacer(Modifier.height(9.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.PrimarySoft.copy(alpha = 0.55f))
                    .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "القائمين على العمل • Assigned Team (${report.technicians.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Primary,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    report.technicians.forEach { t ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppColors.Surface)
                                .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = t.codeNo,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AppColors.PrimarySoft)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = t.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextDark,
                                )
                                if (t.jobTitle.isNotBlank()) {
                                    Text(
                                        text = t.jobTitle,
                                        fontSize = 9.5.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                            }
                        }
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
