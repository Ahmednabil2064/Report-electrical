package com.example.report.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.report.data.model.AlertSeverity
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.HomeAlertItem
import com.example.report.data.model.ThermalStatus
import com.example.report.data.model.VibrationZone
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.AutoSyncPhase
import com.example.report.data.service.GitHubReleaseInfo
import com.example.report.data.service.GitHubReleaseUpdater
import com.example.report.data.service.MaintenanceAlarmScheduler
import com.example.report.data.service.SupabaseAutoSyncCoordinator
import com.example.report.data.service.UpdateCheckResult
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.TagChip
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DashboardModuleTile(
    val tabIndex: Int,
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector,
    val accent: Color,
    val statText: String,
    val alertCount: Int = 0,
    val alertCritical: Boolean = false,
)

private data class DashboardSnapshot(
    val todayReportsCount: Int = 0,
    val totalReportsCount: Int = 0,
    val lubeDueCount: Int = 0,
    val lubeOverdueCount: Int = 0,
    val scheduleTodayCount: Int = 0,
    val scheduleOverdueCount: Int = 0,
    val vibrationDangerCount: Int = 0,
    val vibrationWarningCount: Int = 0,
    val insulationAlertCount: Int = 0,
    val insulationTotalCount: Int = 0,
    val thermalAlertCount: Int = 0,
    val thermalTotalCount: Int = 0,
    val motorMapCount: Int = 0,
    val contactCount: Int = 0,
    val attendanceAlertCount: Int = 0,
    val tagsWithReportsCount: Int = 0,
    val alerts: List<HomeAlertItem> = emptyList(),
)

/**
 * Interactive Home Dashboard displaying live status, notification counts,
 * and clickable alert cards across every maintenance module.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    equipmentList: List<EquipmentItem>,
    employees: List<Employee>,
    repository: MaintenanceRepository,
    refreshToken: Int,
    onNavigateToTab: (Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { MaintenanceRepository.todayKey() }
    val displayDate = remember {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
    }

    var loading by remember { mutableStateOf(true) }
    var snap by remember { mutableStateOf(DashboardSnapshot()) }
    var availableUpdate by remember { mutableStateOf<GitHubReleaseInfo?>(GitHubReleaseUpdater.getCachedAvailableUpdate(context)) }
    var updateDismissed by remember { mutableStateOf(false) }
    val autoSyncStatus by SupabaseAutoSyncCoordinator.status.collectAsStateWithLifecycle()

    suspend fun loadSnapshot() {
        loading = true
        val todayReports = repository.getReportsByDate(todayKey)
        val totalReports = repository.getTotalReportsCount()
        val tagsWithReports = repository.getEquipmentTagsWithReports()
        val lubes = repository.getLubricationRecords()
        val tasks = repository.getAllScheduledTasks()
        val vibrations = repository.getAllVibrationRecords()
        val insulations = repository.getAllInsulationTests()
        val thermals = repository.getAllThermalInspections()
        val motors = repository.getAllMotorMaps()
        val contacts = repository.getAllContacts()
        val todayAttendance = repository.getAttendanceForDate(todayKey)

        val nowMs = System.currentTimeMillis()
        val alerts = mutableListOf<HomeAlertItem>()

        // 1. Lubrication alerts (due today or overdue — matches 7:45 AM alarm logic)
        var lubeDue = 0
        var lubeOverdue = 0
        lubes.forEach { rec ->
            val dueKey = MaintenanceAlarmScheduler.lubricationDueDateKey(rec)
            val dueMs = MaintenanceAlarmScheduler.lubricationDueMillis(rec)
            val isOverdue = dueMs != null && dueMs < nowMs
            val isDueToday = dueKey == todayKey
            if (isOverdue || isDueToday) {
                lubeDue++
                if (isOverdue) lubeOverdue++
                alerts.add(
                    HomeAlertItem(
                        id = "lube_${rec.tag}",
                        targetTab = 3,
                        moduleLabel = "التشحيم • Lube",
                        title = if (isOverdue) "موعد تشحيم متأخر: ${rec.tag}" else "موعد تشحيم اليوم (07:45 AM): ${rec.tag}",
                        subtitle = rec.equipmentName.ifBlank { "راجع جرعة وموعد التشحيم" },
                        severity = if (isOverdue) AlertSeverity.CRITICAL else AlertSeverity.WARNING,
                    ),
                )
            }
        }

        // 2. PM Schedule & Pending Tasks alerts
        val incompleteTasks = tasks.filter { !it.isCompleted }
        val scheduleToday = incompleteTasks.filter { it.scheduledDate == todayKey }
        val scheduleOverdue = incompleteTasks.filter { it.scheduledDate < todayKey }
        scheduleOverdue.take(5).forEach { t ->
            alerts.add(
                HomeAlertItem(
                    id = "task_over_${t.id}",
                    targetTab = 8,
                    moduleLabel = "الجدول • PM",
                    title = "مهمة متأخرة (${t.scheduledDate}): ${t.title}",
                    subtitle = t.equipmentTag.ifBlank { t.taskType.labelAr },
                    severity = AlertSeverity.CRITICAL,
                ),
            )
        }
        scheduleToday.take(5).forEach { t ->
            alerts.add(
                HomeAlertItem(
                    id = "task_today_${t.id}",
                    targetTab = 8,
                    moduleLabel = "الجدول • PM",
                    title = "مهمة اليوم (07:45 AM): ${t.title}",
                    subtitle = t.equipmentTag.ifBlank { t.taskType.labelAr },
                    severity = AlertSeverity.WARNING,
                ),
            )
        }

        // 3. Vibration alerts (latest record per equipment tag)
        val latestVibByTag = vibrations.groupBy { it.equipmentTag.lowercase(Locale.ROOT) }
            .mapValues { (_, list) -> list.first() }
        var vibDanger = 0
        var vibWarning = 0
        latestVibByTag.values.forEach { v ->
            when (v.overallZone) {
                VibrationZone.DANGER -> {
                    vibDanger++
                    alerts.add(
                        HomeAlertItem(
                            id = "vib_${v.id}",
                            targetTab = 1,
                            moduleLabel = "الاهتزازات • Vib",
                            title = "خطر اهتزاز (Zone D): ${v.equipmentTag}",
                            subtitle = String.format(Locale.US, "Max %.2f mm/s • %s", v.maxVelocityOverall, v.recordedDate),
                            severity = AlertSeverity.CRITICAL,
                        ),
                    )
                }
                VibrationZone.WARNING -> {
                    vibWarning++
                    alerts.add(
                        HomeAlertItem(
                            id = "vib_${v.id}",
                            targetTab = 1,
                            moduleLabel = "الاهتزازات • Vib",
                            title = "تحذير اهتزاز (Zone C): ${v.equipmentTag}",
                            subtitle = String.format(Locale.US, "Max %.2f mm/s • %s", v.maxVelocityOverall, v.recordedDate),
                            severity = AlertSeverity.WARNING,
                        ),
                    )
                }
                VibrationZone.NORMAL -> Unit
            }
        }

        // 4. Insulation alerts (latest test per tag with DAR < 1.25 or continuity FAIL)
        val latestInsByTag = insulations.groupBy { it.equipmentTag.lowercase(Locale.ROOT) }
            .mapValues { (_, list) -> list.first() }
        var insAlerts = 0
        latestInsByTag.values.forEach { test ->
            val badDar = listOf(test.ue, test.ve, test.we, test.uv, test.vw, test.wu)
                .mapNotNull { it.dar.trim().toDoubleOrNull() }
                .any { it < 1.25 }
            val badCont = test.contStatus.equals("FAIL", ignoreCase = true)
            if (badDar || badCont) {
                insAlerts++
                alerts.add(
                    HomeAlertItem(
                        id = "ins_${test.id}",
                        targetTab = 2,
                        moduleLabel = "العزل • Megger",
                        title = "ملاحظة اختبار عزل: ${test.equipmentTag}",
                        subtitle = if (badCont) "فشل استمرارية الملفات • ${test.testDate}" else "قيمة DAR منخفضة (<1.25) • ${test.testDate}",
                        severity = if (badCont) AlertSeverity.CRITICAL else AlertSeverity.WARNING,
                    ),
                )
            }
        }

        // 5. Thermal Imaging alerts (WARNING / CRITICAL)
        val thermalAlerts = thermals.filter { it.status != ThermalStatus.NORMAL }
        thermalAlerts.take(5).forEach { th ->
            alerts.add(
                HomeAlertItem(
                    id = "therm_${th.id}",
                    targetTab = 10,
                    moduleLabel = "حراري • Thermal",
                    title = if (th.status == ThermalStatus.CRITICAL) {
                        "حرارة حرجة: ${th.equipmentName}"
                    } else {
                        "تحذير حرارة: ${th.equipmentName}"
                    },
                    subtitle = buildString {
                        if (th.location.isNotBlank()) append(th.location)
                        if (th.maxTempC.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("${th.maxTempC} °C")
                        }
                    }.ifBlank { th.inspectionDate },
                    severity = if (th.status == ThermalStatus.CRITICAL) AlertSeverity.CRITICAL else AlertSeverity.WARNING,
                ),
            )
        }

        // 6. Attendance alerts today
        val attAlertCount = todayAttendance.count { AttendanceStatus.fromStored(it.status)?.isAlert == true }
        if (attAlertCount > 0) {
            alerts.add(
                HomeAlertItem(
                    id = "att_today",
                    targetTab = 6,
                    moduleLabel = "الحضور • Shifts",
                    title = "تنبيه حضور اليوم: $attAlertCount موظف",
                    subtitle = "غياب / إجازة مرضية / غير مبلغ ($todayKey)",
                    severity = AlertSeverity.INFO,
                ),
            )
        }

        val sortedAlerts = alerts.sortedByDescending { it.severity.ordinal }

        snap = DashboardSnapshot(
            todayReportsCount = todayReports.size,
            totalReportsCount = totalReports,
            lubeDueCount = lubeDue,
            lubeOverdueCount = lubeOverdue,
            scheduleTodayCount = scheduleToday.size,
            scheduleOverdueCount = scheduleOverdue.size,
            vibrationDangerCount = vibDanger,
            vibrationWarningCount = vibWarning,
            insulationAlertCount = insAlerts,
            insulationTotalCount = insulations.size,
            thermalAlertCount = thermalAlerts.size,
            thermalTotalCount = thermals.size,
            motorMapCount = motors.size,
            contactCount = contacts.size,
            attendanceAlertCount = attAlertCount,
            tagsWithReportsCount = tagsWithReports.size,
            alerts = sortedAlerts,
        )
        loading = false
    }

    LaunchedEffect(refreshToken) {
        loadSnapshot()
    }

    LaunchedEffect(Unit) {
        val result = GitHubReleaseUpdater.checkForUpdate(context, force = false)
        if (result is UpdateCheckResult.Available) {
            availableUpdate = result.release
        }
    }

    val totalAlerts = snap.alerts.size
    val criticalCount = snap.alerts.count { it.severity == AlertSeverity.CRITICAL }

    val tiles = remember(snap, equipmentList.size, employees.size) {
        listOf(
            DashboardModuleTile(
                tabIndex = 0,
                titleAr = "التقارير اليومية",
                titleEn = "Daily Log",
                icon = Icons.Outlined.EditNote,
                accent = AppColors.Primary,
                statText = "${snap.todayReportsCount} اليوم • ${snap.totalReportsCount} إجمالي",
            ),
            DashboardModuleTile(
                tabIndex = 3,
                titleAr = "التشحيم (7:45 ص)",
                titleEn = "Lubrication",
                icon = Icons.Outlined.WaterDrop,
                accent = Color(0xFF0D9488),
                statText = if (snap.lubeDueCount > 0) "${snap.lubeDueCount} مستحق الآن" else "لا مواعيد مستحقة",
                alertCount = snap.lubeDueCount,
                alertCritical = snap.lubeOverdueCount > 0,
            ),
            DashboardModuleTile(
                tabIndex = 8,
                titleAr = "جدول الصيانة",
                titleEn = "PM Schedule",
                icon = Icons.Outlined.CalendarMonth,
                accent = Color(0xFFE11D48),
                statText = "${snap.scheduleTodayCount} اليوم • ${snap.scheduleOverdueCount} متأخر",
                alertCount = snap.scheduleTodayCount + snap.scheduleOverdueCount,
                alertCritical = snap.scheduleOverdueCount > 0,
            ),
            DashboardModuleTile(
                tabIndex = 1,
                titleAr = "الاهتزازات",
                titleEn = "Vibration",
                icon = Icons.Outlined.GraphicEq,
                accent = Color(0xFF0284C7),
                statText = if (snap.vibrationDangerCount + snap.vibrationWarningCount > 0) {
                    "${snap.vibrationDangerCount} خطر • ${snap.vibrationWarningCount} تحذير"
                } else {
                    "الحالة طبيعية"
                },
                alertCount = snap.vibrationDangerCount + snap.vibrationWarningCount,
                alertCritical = snap.vibrationDangerCount > 0,
            ),
            DashboardModuleTile(
                tabIndex = 10,
                titleAr = "التصوير الحراري",
                titleEn = "Thermal Imaging",
                icon = Icons.Outlined.Thermostat,
                accent = Color(0xFFEA580C),
                statText = "${snap.thermalTotalCount} فحص" + if (snap.thermalAlertCount > 0) " • ${snap.thermalAlertCount} تنبيه" else "",
                alertCount = snap.thermalAlertCount,
                alertCritical = snap.alerts.any { it.targetTab == 10 && it.severity == AlertSeverity.CRITICAL },
            ),
            DashboardModuleTile(
                tabIndex = 11,
                titleAr = "خارطة المحرك",
                titleEn = "Map of Motor",
                icon = Icons.Outlined.Hub,
                accent = Color(0xFF7C3AED),
                statText = "${snap.motorMapCount} محرك مسجل",
            ),
            DashboardModuleTile(
                tabIndex = 12,
                titleAr = "المخططات التفاعلية",
                titleEn = "Flow • P&ID (.M0)",
                icon = Icons.Outlined.AccountTree,
                accent = Color(0xFF0E7490),
                statText = "Al-Anad • CM-2 P&ID",
            ),
            DashboardModuleTile(
                tabIndex = 13,
                titleAr = "تواصل بي",
                titleEn = "Team Org Tree",
                icon = Icons.Outlined.ContactPhone,
                accent = Color(0xFF0F766E),
                statText = "${snap.contactCount} جهة اتصال مسجلة",
            ),
            DashboardModuleTile(
                tabIndex = 2,
                titleAr = "اختبار العزل",
                titleEn = "Insulation",
                icon = Icons.Outlined.Bolt,
                accent = AppColors.Accent,
                statText = "${snap.insulationTotalCount} فحص",
                alertCount = snap.insulationAlertCount,
                alertCritical = snap.alerts.any { it.targetTab == 2 && it.severity == AlertSeverity.CRITICAL },
            ),
            DashboardModuleTile(
                tabIndex = 6,
                titleAr = "الحضور والورديات",
                titleEn = "Attendance",
                icon = Icons.Outlined.EventAvailable,
                accent = Color(0xFF0891B2),
                statText = if (snap.attendanceAlertCount > 0) "${snap.attendanceAlertCount} تنبيه اليوم" else "${employees.size} موظف",
                alertCount = snap.attendanceAlertCount,
                alertCritical = false,
            ),
            DashboardModuleTile(
                tabIndex = 4,
                titleAr = "سجل المعدات",
                titleEn = "Equipment History",
                icon = Icons.Outlined.History,
                accent = AppColors.PrimaryLight,
                statText = "${snap.tagsWithReportsCount} من ${equipmentList.size} تاج",
            ),
            DashboardModuleTile(
                tabIndex = 5,
                titleAr = "التقييم والأداء",
                titleEn = "Evaluation",
                icon = Icons.Outlined.Analytics,
                accent = Color(0xFF4F46E5),
                statText = "${employees.size} فني ومهندس",
            ),
            DashboardModuleTile(
                tabIndex = 7,
                titleAr = "البيانات والتاجات",
                titleEn = "Data & Backup",
                icon = Icons.Outlined.People,
                accent = Color(0xFF334155),
                statText = "${equipmentList.size} معدة • ${employees.size} موظف",
            ),
        )
    }

    Scaffold(
        containerColor = AppColors.Background,
        topBar = {
            BrandedTopBar(
                title = "REPORT • الرئيسية",
                subtitle = "مركز التنبيهات والتحكم • $displayDate",
                actions = {
                    IconButton(
                        onClick = { scope.launch { loadSnapshot() } },
                        modifier = Modifier.testTag("home_refresh_button"),
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "تحديث التنبيهات",
                            tint = Color.White,
                        )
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
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Dismissible GitHub Release Update Banner (shown only when a newer version is available)
                val updateInfo = availableUpdate
                if (updateInfo != null && updateInfo.isUpdateAvailable && !updateDismissed) {
                    item(key = "home_update_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_update_banner"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF2563EB).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SystemUpdate,
                                        contentDescription = "تحديث متوفر",
                                        tint = Color(0xFF1D4ED8),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تحديث متوفر (${updateInfo.tagName})",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E3A8A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "اضغط للتحميل من GitHub Releases" +
                                            if (updateInfo.formattedSizeMb.isNotBlank()) " • ${updateInfo.formattedSizeMb}" else "",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF1D4ED8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = { GitHubReleaseUpdater.openReleaseDownload(context, updateInfo) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_update_download_button"),
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تحميل", fontFamily = CairoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { updateDismissed = true },
                                    modifier = Modifier.testTag("home_update_dismiss_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "إخفاء إشعار التحديث",
                                        tint = Color(0xFF1E40AF),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Live compact Supabase background sync indicator (only shown when actively syncing / queued / error)
                if (autoSyncStatus.phase == AutoSyncPhase.SYNCING ||
                    autoSyncStatus.phase == AutoSyncPhase.PENDING_DEBOUNCE ||
                    autoSyncStatus.phase == AutoSyncPhase.WAITING_NETWORK ||
                    autoSyncStatus.phase == AutoSyncPhase.ERROR
                ) {
                    item(key = "home_autosync_pill") {
                        val isError = autoSyncStatus.phase == AutoSyncPhase.ERROR
                        val isWaiting = autoSyncStatus.phase == AutoSyncPhase.WAITING_NETWORK
                        val bg = when {
                            isError -> Color(0xFFFEF2F2)
                            isWaiting -> Color(0xFFFFFBEB)
                            else -> Color(0xFFECFDF5)
                        }
                        val stroke = when {
                            isError -> Color(0xFFFCA5A5)
                            isWaiting -> Color(0xFFFCD34D)
                            else -> Color(0xFF6EE7B7)
                        }
                        val fg = when {
                            isError -> AppColors.ErrorText
                            isWaiting -> Color(0xFF92400E)
                            else -> Color(0xFF065F46)
                        }
                        val label = when (autoSyncStatus.phase) {
                            AutoSyncPhase.SYNCING -> "جارٍ المزامنة التلقائية مع Supabase..."
                            AutoSyncPhase.PENDING_DEBOUNCE -> "تم رصد تعديل — جاري التجهيز للمزامنة التلقائية..."
                            AutoSyncPhase.WAITING_NETWORK -> "تعديلات محفوظة بانتظار توفر الإنترنت للمزامنة"
                            AutoSyncPhase.ERROR -> "تعذرت المزامنة التلقائية — ستُعاد المحاولة"
                            else -> ""
                        }
                        Surface(
                            onClick = { onNavigateToTab(7) },
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            border = BorderStroke(1.dp, stroke),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_autosync_status_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (autoSyncStatus.phase == AutoSyncPhase.SYNCING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = fg,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isWaiting || isError) Icons.Outlined.CloudOff else Icons.Outlined.CloudUpload,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = label,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Interactive Status Hero Banner
                item {
                    val hasAlerts = totalAlerts > 0
                    val bannerBrush = if (criticalCount > 0) {
                        Brush.horizontalGradient(listOf(Color(0xFF991B1B), Color(0xFFDC2626)))
                    } else if (hasAlerts) {
                        Brush.horizontalGradient(listOf(Color(0xFF92400E), Color(0xFFD97706)))
                    } else {
                        Brush.horizontalGradient(listOf(AppColors.PrimaryDeep, Color(0xFF0F766E)))
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_status_banner"),
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bannerBrush)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (hasAlerts) Icons.Outlined.NotificationsActive else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        loading -> "جارٍ فحص التنبيهات..."
                                        criticalCount > 0 -> "يوجد $totalAlerts تنبيه ($criticalCount حرج)"
                                        hasAlerts -> "يوجد $totalAlerts تنبيه وإشعار نشط"
                                        else -> "جميع الأنظمة والمعدات مستقرة"
                                    },
                                    fontFamily = CairoFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "تنبيهات التشحيم والجدول تظهر تلقائياً الساعة 07:45 AM",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                )
                            }
                            if (loading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "$totalAlerts",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Alerts Feed (only when alerts exist)
                if (snap.alerts.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (criticalCount > 0) AppColors.ErrorText else AppColors.Accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "التنبيهات والإشعارات النشطة (${snap.alerts.size})",
                                fontFamily = CairoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                        }
                    }

                    items(snap.alerts.take(8), key = { it.id }) { alert ->
                        Surface(
                            onClick = { onNavigateToTab(alert.targetTab) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_alert_${alert.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, alert.severity.color.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(alert.severity.color),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        TagChip(text = alert.moduleLabel, color = alert.severity.color)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = alert.title,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = alert.subtitle,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = "فتح الشاشة",
                                    tint = AppColors.TextMuted,
                                )
                            }
                        }
                    }
                }

                // Modules Grid Section Header
                item {
                    Text(
                        text = "شاشات النظام • Modules",
                        fontFamily = CairoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                // 2-column interactive module cards with live badges
                items(tiles.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { tile ->
                            SectionCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigateToTab(tile.tabIndex) }
                                    .testTag("home_tile_${tile.tabIndex}"),
                                stripeColor = if (tile.alertCount > 0) {
                                    if (tile.alertCritical) Color(0xFFDC2626) else AppColors.Accent
                                } else {
                                    tile.accent
                                },
                                borderColor = if (tile.alertCount > 0) {
                                    (if (tile.alertCritical) Color(0xFFDC2626) else AppColors.Accent).copy(alpha = 0.5f)
                                } else {
                                    AppColors.Border
                                },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(tile.accent.copy(alpha = 0.13f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.titleEn,
                                                tint = tile.accent,
                                                modifier = Modifier.size(21.dp),
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        if (tile.alertCount > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (tile.alertCritical) Color(0xFFDC2626) else AppColors.Accent,
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = "${tile.alertCount}",
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = tile.titleAr,
                                            fontFamily = CairoFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.PrimaryDeep,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = tile.titleEn,
                                            fontSize = 10.5.sp,
                                            color = AppColors.TextMuted,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = tile.statText,
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (tile.alertCount > 0) {
                                            if (tile.alertCritical) AppColors.ErrorText else AppColors.WarningText
                                        } else {
                                            AppColors.TextSecondary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }
}
