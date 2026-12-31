package com.example.report.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.ScheduledTask
import com.example.report.data.model.ScheduledTaskType
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.MaintenanceAlarmScheduler
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.errorShake
import com.example.report.ui.components.interactivePress
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val DAY_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

private fun formatDateKey(year: Int, monthZeroBased: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)

private fun monthTitle(year: Int, monthZeroBased: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
}

private fun weekdayLabel(dateKey: String): String {
    val parts = dateKey.trim().split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return ""
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m.coerceIn(0, 11))
        set(Calendar.DAY_OF_MONTH, d)
    }
    return SimpleDateFormat("EEEE", Locale.US).format(cal.time)
}

@Composable
fun ScheduleScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val todayKey = remember { MaintenanceRepository.todayKey() }
    val todayCal = remember { Calendar.getInstance() }
    var viewYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDate by remember { mutableStateOf(todayKey) }

    var tasks by remember { mutableStateOf<List<ScheduledTask>>(emptyList()) }
    var dialogTask by remember { mutableStateOf<Pair<Boolean, ScheduledTask?>>(false to null) }
    var pendingDelete by remember { mutableStateOf<ScheduledTask?>(null) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }
    var alertedTodayOnce by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true,
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
        scope.launch {
            if (granted) {
                FeedbackHelper.playSuccessChime()
                MaintenanceAlarmScheduler.rescheduleAll(context, tasks)
                snackbarHostState.showSnackbar("Daily 7:45 AM maintenance reminders enabled.")
            } else {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Allow notifications to receive 7:45 AM alerts.")
            }
        }
    }

    suspend fun loadTasks() {
        val all = repository.getAllScheduledTasks()
        tasks = all
        MaintenanceAlarmScheduler.rescheduleAll(context, all)
        if (!alertedTodayOnce) {
            alertedTodayOnce = true
            if (all.any { it.scheduledDate == todayKey && !it.isCompleted }) {
                FeedbackHelper.playReminderAlert(context)
            }
        }
    }

    LaunchedEffect(Unit) {
        MaintenanceAlarmScheduler.ensureChannel(context)
        loadTasks()
    }

    val tasksByDate = remember(tasks) { tasks.groupBy { it.scheduledDate } }
    val selectedDayTasks = remember(tasksByDate, selectedDate) { tasksByDate[selectedDate].orEmpty() }
    val dueTodayCount = remember(tasks, todayKey) { tasks.count { it.scheduledDate == todayKey && !it.isCompleted } }
    val overdueCount = remember(tasks, todayKey) { tasks.count { it.scheduledDate < todayKey && !it.isCompleted } }
    val upcomingCount = remember(tasks, todayKey) { tasks.count { it.scheduledDate > todayKey && !it.isCompleted } }
    val doneCount = remember(tasks) { tasks.count { it.isCompleted } }

    // Pulsing & radar-ring animation for due-today alert day
    val pulseTransition = rememberInfiniteTransition(label = "due_today_pulse")
    val duePulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val radarScale by pulseTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_scale",
    )
    val radarAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radar_alpha",
    )

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "PM Schedule",
                subtitle = "Automated 7:45 AM alerts & weekly recurrence",
                showLogo = false,
                actions = {
                    IconButton(
                        onClick = {
                            FeedbackHelper.playReminderAlert(context)
                            scope.launch { snackbarHostState.showSnackbar("Alert tone preview played.") }
                        },
                        modifier = Modifier.testTag("schedule_test_sound_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VolumeUp,
                                contentDescription = "Test alert chime",
                                tint = AppColors.AccentGold,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    TopBarExportActions(
                        enabled = tasks.isNotEmpty(),
                        pdfTestTag = "schedule_export_pdf_button",
                        whatsappTestTag = "schedule_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                val file = pdfService.generateSchedulePdf(tasks, monthTitle(viewYear, viewMonth))
                                pdfSheetFile = file to "PM Schedule & Pending Works (${tasks.size} tasks)"
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateSchedulePdf(tasks, monthTitle(viewYear, viewMonth))
                                pdfService.sharePdfToWhatsApp(
                                    file,
                                    "PM Schedule & Pending Works — ${tasks.size} tasks (Due today: $dueTodayCount).",
                                )
                            }
                        },
                    )
                },
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { dialogTask = true to null },
                interactionSource = fabInteraction,
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .interactivePress(fabInteraction)
                    .testTag("schedule_add_task_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Schedule task")
            }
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Notification permission card (Android 13+)
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Surface(
                            onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(16.dp),
                            color = AppColors.AccentSoft,
                            border = BorderStroke(1.5.dp, AppColors.Accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_enable_notifications"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.Accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Enable 7:45 AM Alerts",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = AppColors.WarningText,
                                    )
                                    Text(
                                        "Tap to allow sound & vibration reminders on PM days.",
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Due-Today Red Alert Banner with radar pulse ring
                if (dueTodayCount > 0) {
                    item {
                        Surface(
                            onClick = {
                                viewYear = todayCal.get(Calendar.YEAR)
                                viewMonth = todayCal.get(Calendar.MONTH)
                                selectedDate = todayKey
                                FeedbackHelper.playReminderAlert(context)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = AppColors.ErrorBg,
                            border = BorderStroke(1.5.dp, AppColors.ErrorText),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .scale(radarScale)
                                            .alpha(radarAlpha)
                                            .clip(CircleShape)
                                            .background(AppColors.ErrorText),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .scale(duePulseScale)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFEF4444), Color(0xFFB91C1C)),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "$dueTodayCount Task${if (dueTodayCount > 1) "s" else ""} Due Today!",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = AppColors.ErrorText,
                                    )
                                    Text(
                                        "Alert set for 07:45 AM • Tap to jump to $todayKey",
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // KPI Summary Strip with crisp icon badges
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        MiniStatChip(
                            label = "Today",
                            value = "$dueTodayCount",
                            icon = Icons.Filled.WarningAmber,
                            color = if (dueTodayCount > 0) AppColors.ErrorText else AppColors.Primary,
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatChip(
                            label = "Overdue",
                            value = "$overdueCount",
                            icon = Icons.Outlined.Schedule,
                            color = if (overdueCount > 0) Color(0xFFB91C1C) else AppColors.TextMuted,
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatChip(
                            label = "Upcoming",
                            value = "$upcomingCount",
                            icon = Icons.Outlined.CalendarMonth,
                            color = AppColors.InfoBlue,
                            modifier = Modifier.weight(1f),
                        )
                        MiniStatChip(
                            label = "Done",
                            value = "$doneCount",
                            icon = Icons.Filled.CheckCircle,
                            color = AppColors.SuccessText,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Interactive Calendar Card
                item {
                    SectionCard(stripeColor = if (dueTodayCount > 0) AppColors.ErrorText else AppColors.Primary) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        if (viewMonth == 0) {
                                            viewMonth = 11; viewYear -= 1
                                        } else viewMonth -= 1
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month", tint = AppColors.Primary)
                                }
                                Text(
                                    text = monthTitle(viewYear, viewMonth),
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.PrimaryDeep,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        viewYear = todayCal.get(Calendar.YEAR)
                                        viewMonth = todayCal.get(Calendar.MONTH)
                                        selectedDate = todayKey
                                    },
                                ) {
                                    Icon(Icons.Outlined.Today, contentDescription = "Jump to today", tint = AppColors.Accent)
                                }
                                IconButton(
                                    onClick = {
                                        if (viewMonth == 11) {
                                            viewMonth = 0; viewYear += 1
                                        } else viewMonth += 1
                                    },
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month", tint = AppColors.Primary)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                DAY_HEADERS.forEach { d ->
                                    Text(
                                        text = d,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextMuted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = viewYear to viewMonth,
                                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                                label = "calendar_month",
                            ) { (ymYear, ymMonth) ->
                                val monthCal = remember(ymYear, ymMonth) {
                                    Calendar.getInstance().apply {
                                        set(Calendar.YEAR, ymYear)
                                        set(Calendar.MONTH, ymMonth)
                                        set(Calendar.DAY_OF_MONTH, 1)
                                    }
                                }
                                val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK) - 1
                                val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                                val totalCells = firstDayOfWeek + daysInMonth
                                val weeks = (totalCells + 6) / 7
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    for (w in 0 until weeks) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            for (dow in 0..6) {
                                                val cellIdx = w * 7 + dow
                                                val dayNum = cellIdx - firstDayOfWeek + 1
                                                if (dayNum < 1 || dayNum > daysInMonth) {
                                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                                } else {
                                                    val dKey = formatDateKey(ymYear, ymMonth, dayNum)
                                                    val dayTasks = tasksByDate[dKey].orEmpty()
                                                    val hasOpen = dayTasks.any { !it.isCompleted }
                                                    val hasPm = dayTasks.any { !it.isCompleted && it.taskType == ScheduledTaskType.PREVENTIVE }
                                                    val hasPending = dayTasks.any { !it.isCompleted && it.taskType == ScheduledTaskType.PENDING }
                                                    val allDone = dayTasks.isNotEmpty() && !hasOpen
                                                    val isToday = dKey == todayKey
                                                    val isDueTodayRed = isToday && hasOpen
                                                    val isOverdueRed = dKey < todayKey && hasOpen
                                                    val isSelected = dKey == selectedDate

                                                    val targetBg = when {
                                                        isDueTodayRed -> AppColors.ErrorText
                                                        isOverdueRed -> AppColors.ErrorBg
                                                        hasOpen && hasPm && hasPending -> AppColors.AccentSoft
                                                        hasOpen && hasPm -> AppColors.InfoBlue.copy(alpha = 0.14f)
                                                        hasOpen && hasPending -> AppColors.AccentSoft
                                                        allDone -> AppColors.SuccessBg
                                                        isSelected -> AppColors.PrimarySoft
                                                        else -> AppColors.SurfaceMuted.copy(alpha = 0.55f)
                                                    }
                                                    val bgColor by animateColorAsState(targetBg, tween(240), label = "day_bg")
                                                    val textColor = when {
                                                        isDueTodayRed -> Color.White
                                                        isOverdueRed -> AppColors.ErrorText
                                                        allDone -> AppColors.SuccessText
                                                        isSelected -> AppColors.PrimaryDeep
                                                        else -> AppColors.TextDark
                                                    }
                                                    val borderCol = when {
                                                        isSelected -> AppColors.PrimaryDeep
                                                        isDueTodayRed -> Color(0xFF991B1B)
                                                        isOverdueRed -> AppColors.ErrorText.copy(alpha = 0.5f)
                                                        hasOpen && hasPm -> AppColors.InfoBlue.copy(alpha = 0.45f)
                                                        hasOpen && hasPending -> AppColors.Accent.copy(alpha = 0.5f)
                                                        allDone -> AppColors.SuccessBorder
                                                        else -> Color.Transparent
                                                    }
                                                    val interaction = remember { MutableInteractionSource() }

                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(1f)
                                                            .then(if (isDueTodayRed) Modifier.scale(duePulseScale) else Modifier)
                                                            .interactivePress(interaction, pressedScale = 0.9f)
                                                            .clip(RoundedCornerShape(11.dp))
                                                            .background(bgColor)
                                                            .border(
                                                                width = if (isSelected) 2.dp else 1.dp,
                                                                color = borderCol,
                                                                shape = RoundedCornerShape(11.dp),
                                                            )
                                                            .clickable(
                                                                interactionSource = interaction,
                                                                indication = null,
                                                            ) { selectedDate = dKey }
                                                            .testTag("cal_day_$dKey"),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text(
                                                                text = "$dayNum",
                                                                fontFamily = MonoFontFamily,
                                                                fontSize = 12.sp,
                                                                fontWeight = if (isToday || isSelected || hasOpen) FontWeight.Bold else FontWeight.Medium,
                                                                color = textColor,
                                                            )
                                                            if (dayTasks.isNotEmpty()) {
                                                                Spacer(Modifier.height(2.dp))
                                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                    if (hasPm) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(5.dp)
                                                                                .clip(CircleShape)
                                                                                .background(if (isDueTodayRed) Color.White else AppColors.InfoBlue),
                                                                        )
                                                                    }
                                                                    if (hasPending) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(5.dp)
                                                                                .clip(CircleShape)
                                                                                .background(if (isDueTodayRed) AppColors.AccentGold else AppColors.Accent),
                                                                        )
                                                                    }
                                                                    if (allDone) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(5.dp)
                                                                                .clip(CircleShape)
                                                                                .background(AppColors.SuccessText),
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                LegendDot("Due Today", AppColors.ErrorText)
                                LegendDot("PM", AppColors.InfoBlue)
                                LegendDot("Pending", AppColors.Accent)
                                LegendDot("Completed", AppColors.SuccessText)
                            }
                        }
                    }
                }

                // Selected Day Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = if (selectedDate == todayKey) "Today • $selectedDate" else "${weekdayLabel(selectedDate)} • $selectedDate",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (selectedDate == todayKey && dueTodayCount > 0) AppColors.ErrorText else AppColors.TextDark,
                            )
                            Text(
                                text = "${selectedDayTasks.size} scheduled task${if (selectedDayTasks.size == 1) "" else "s"}",
                                fontSize = 11.5.sp,
                                color = AppColors.TextMuted,
                            )
                        }
                        Button(
                            onClick = { dialogTask = true to null },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Schedule", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }

                if (selectedDayTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.CalendarMonth,
                            title = "No tasks scheduled for $selectedDate",
                            subtitle = "Tap Schedule to add Preventive Maintenance or Pending Work with a 7:45 AM alert and optional weekly repeat.",
                            showIllustration = false,
                        )
                    }
                } else {
                    items(selectedDayTasks, key = { it.id }) { task ->
                        ScheduledTaskCard(
                            task = task,
                            isDueToday = task.scheduledDate == todayKey && !task.isCompleted,
                            isOverdue = task.scheduledDate < todayKey && !task.isCompleted,
                            onToggleDone = {
                                scope.launch {
                                    repository.setScheduledTaskCompleted(task.id, !task.isCompleted)
                                    if (!task.isCompleted) {
                                        MaintenanceAlarmScheduler.cancelTaskReminder(context, task.id)
                                        FeedbackHelper.playSuccessChime()
                                    }
                                    loadTasks()
                                }
                            },
                            onEdit = { dialogTask = true to task },
                            onDelete = { pendingDelete = task },
                        )
                    }
                }
            }
        }
    }

    if (dialogTask.first) {
        ScheduleTaskDialog(
            initialDate = dialogTask.second?.scheduledDate ?: selectedDate,
            existing = dialogTask.second,
            equipmentList = equipmentList,
            onDismiss = { dialogTask = false to null },
            onSaveBatch = { taskTemplate, targetDates ->
                scope.launch {
                    var lastId = 0L
                    targetDates.forEachIndexed { idx, dKey ->
                        val item = if (idx == 0 && taskTemplate.id != 0L) {
                            taskTemplate.copy(scheduledDate = dKey)
                        } else {
                            taskTemplate.copy(id = 0L, scheduledDate = dKey)
                        }
                        val savedId = repository.saveScheduledTask(item)
                        lastId = if (item.id == 0L) savedId else item.id
                        val saved = item.copy(id = lastId)
                        MaintenanceAlarmScheduler.scheduleTaskReminder(context, saved)
                    }
                    FeedbackHelper.playSuccessChime()
                    loadTasks()
                    selectedDate = targetDates.firstOrNull() ?: taskTemplate.scheduledDate
                    dialogTask = false to null
                    val reminderText = if (taskTemplate.reminderEnabled) " (7:45 AM alert)" else ""
                    val msg = if (targetDates.size > 1) {
                        "Scheduled ${targetDates.size} weekly tasks$reminderText"
                    } else {
                        "Task saved$reminderText"
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            },
        )
    }

    pendingDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete scheduled task?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${task.title}\" scheduled on ${task.scheduledDate}?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            MaintenanceAlarmScheduler.cancelTaskReminder(context, task.id)
                            repository.deleteScheduledTask(task.id)
                            loadTasks()
                            snackbarHostState.showSnackbar("Task deleted.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }

    pdfSheetFile?.let { (file, msg) ->
        PdfActionsSheet(
            pdfFile = file,
            title = "PM Schedule PDF",
            shareMessage = msg,
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = {
                scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") }
            },
        )
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.24f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(value, fontFamily = DisplayFontFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextSecondary)
    }
}

@Composable
private fun ScheduledTaskCard(
    task: ScheduledTask,
    isDueToday: Boolean,
    isOverdue: Boolean,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val stripeColor by animateColorAsState(
        targetValue = when {
            task.isCompleted -> AppColors.SuccessText
            isDueToday || isOverdue -> AppColors.ErrorText
            else -> task.taskType.color
        },
        animationSpec = tween(260),
        label = "task_stripe",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            task.isCompleted -> AppColors.SuccessBg.copy(alpha = 0.45f)
            isDueToday -> AppColors.ErrorBg
            else -> AppColors.Surface
        },
        animationSpec = tween(260),
        label = "task_bg",
    )

    SectionCard(stripeColor = stripeColor, containerColor = bgColor, borderColor = stripeColor.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (task.isCompleted) "Mark pending" else "Mark completed",
                    tint = if (task.isCompleted) AppColors.SuccessText else stripeColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = task.taskType.labelEn,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = stripeColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(stripeColor.copy(alpha = 0.13f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    if (task.equipmentTag.isNotBlank()) {
                        TagChip(text = task.equipmentTag)
                    }
                    if (task.reminderEnabled && !task.isCompleted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AppColors.AccentSoft)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Icon(Icons.Outlined.Alarm, contentDescription = null, tint = AppColors.WarningText, modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("07:45", fontFamily = MonoFontFamily, fontSize = 9.sp, color = AppColors.WarningText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    text = task.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (task.isCompleted) AppColors.TextMuted else AppColors.TextDark,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (task.notes.isNotBlank()) {
                    Text(task.notes, fontSize = 11.5.sp, color = AppColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = AppColors.Primary, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = AppColors.TextMuted, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun ScheduleTaskDialog(
    initialDate: String,
    existing: ScheduledTask?,
    equipmentList: List<EquipmentItem>,
    onDismiss: () -> Unit,
    onSaveBatch: (ScheduledTask, List<String>) -> Unit,
) {
    val context = LocalContext.current
    var dateKey by remember(existing, initialDate) { mutableStateOf(existing?.scheduledDate ?: initialDate) }
    var taskType by remember(existing) { mutableStateOf(existing?.taskType ?: ScheduledTaskType.PREVENTIVE) }
    var tag by remember(existing) { mutableStateOf(existing?.equipmentTag.orEmpty()) }
    var eqName by remember(existing) { mutableStateOf(existing?.equipmentName.orEmpty()) }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var reminderEnabled by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

    // Weekly recurrence options (available when creating a new task)
    var repeatWeekly by remember(existing) { mutableStateOf(false) }
    var repeatUntilYearEnd by remember(existing) { mutableStateOf(false) }
    var repeatCountText by remember(existing) { mutableStateOf("4") }

    var showPicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var shakeKey by remember { mutableIntStateOf(0) }

    val parsedCount = (repeatCountText.toIntOrNull() ?: 4).coerceIn(1, 52)
    val previewDates = remember(dateKey, repeatWeekly, repeatUntilYearEnd, parsedCount) {
        MaintenanceAlarmScheduler.generateWeeklyDates(
            startDateKey = dateKey,
            repeatEnabled = existing == null && repeatWeekly,
            repeatUntilYearEnd = repeatUntilYearEnd,
            repeatCount = parsedCount,
        )
    }

    fun pickDate() {
        val parts = dateKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, ny, nm, nd ->
            dateKey = formatDateKey(ny, nm, nd)
        }, y, m, d).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Schedule Maintenance Task" else "Edit Scheduled Task",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .errorShake(shakeKey),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScheduledTaskType.entries.forEach { t ->
                        val active = t == taskType
                        Surface(
                            onClick = { taskType = t },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) t.color else AppColors.SurfaceMuted,
                            border = BorderStroke(1.dp, if (active) t.color else AppColors.Border),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Icon(
                                    imageVector = if (t == ScheduledTaskType.PREVENTIVE) Icons.Outlined.CalendarMonth else Icons.Outlined.PendingActions,
                                    contentDescription = null,
                                    tint = if (active) Color.White else t.color,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (t == ScheduledTaskType.PREVENTIVE) "PM Task" else "Pending",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else t.color,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = dateKey,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date (${weekdayLabel(dateKey)})") },
                    trailingIcon = {
                        IconButton(onClick = { pickDate() }) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick date", tint = AppColors.Primary)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().clickable { pickDate() },
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = tag,
                    onValueChange = { q ->
                        tag = q
                        equipmentList.firstOrNull { it.tag.equals(q.trim(), ignoreCase = true) }?.let {
                            eqName = it.description
                        }
                    },
                    label = { Text("Equipment Tag (Optional)") },
                    trailingIcon = {
                        IconButton(onClick = { showPicker = true }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Pick equipment", tint = AppColors.Primary)
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError && it.isNotBlank()) titleError = false
                    },
                    isError = titleError,
                    label = { Text("Task Title *") },
                    supportingText = if (titleError) {
                        { Text("Please enter a task description.", color = AppColors.ErrorText) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_title_input"),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (titleError) AppColors.ErrorText else AppColors.Primary,
                    ),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Scope") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )

                // Weekly Recurrence Section (when creating new task)
                if (existing == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (repeatWeekly) AppColors.PrimarySoft else AppColors.SurfaceMuted,
                        border = BorderStroke(1.dp, if (repeatWeekly) AppColors.Primary.copy(alpha = 0.35f) else AppColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.Repeat, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Repeat Weekly", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AppColors.TextDark)
                                    Text("Every ${weekdayLabel(dateKey)}", fontSize = 10.5.sp, color = AppColors.TextMuted)
                                }
                                Switch(
                                    checked = repeatWeekly,
                                    onCheckedChange = { repeatWeekly = it },
                                    modifier = Modifier.testTag("schedule_repeat_weekly_switch"),
                                )
                            }

                            AnimatedVisibility(
                                visible = repeatWeekly,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            onClick = { repeatUntilYearEnd = false },
                                            modifier = Modifier.weight(1f).height(48.dp),
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (!repeatUntilYearEnd) AppColors.Primary else Color.White,
                                            border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "Fixed Weeks",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (!repeatUntilYearEnd) Color.White else AppColors.Primary,
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { repeatUntilYearEnd = true },
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("schedule_repeat_year_end"),
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (repeatUntilYearEnd) AppColors.Primary else Color.White,
                                            border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    "Until Year End",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (repeatUntilYearEnd) Color.White else AppColors.Primary,
                                                )
                                            }
                                        }
                                    }

                                    if (!repeatUntilYearEnd) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val next = (parsedCount - 1).coerceAtLeast(1)
                                                    if (next == parsedCount) FeedbackHelper.playWarningChime(context)
                                                    repeatCountText = next.toString()
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Remove, contentDescription = "Decrease weeks", tint = AppColors.Primary)
                                            }
                                            OutlinedTextField(
                                                value = repeatCountText,
                                                onValueChange = { raw ->
                                                    repeatCountText = raw.filter { it.isDigit() }.take(2)
                                                },
                                                label = { Text("Occurrences") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f).testTag("schedule_repeat_count_input"),
                                                shape = RoundedCornerShape(9.dp),
                                            )
                                            IconButton(
                                                onClick = {
                                                    val next = (parsedCount + 1).coerceAtMost(52)
                                                    if (next == parsedCount) FeedbackHelper.playWarningChime(context)
                                                    repeatCountText = next.toString()
                                                },
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = "Increase weeks", tint = AppColors.Primary)
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Creates ${previewDates.size} weekly task${if (previewDates.size > 1) "s" else ""} • Last: ${previewDates.lastOrNull().orEmpty()}",
                                        fontSize = 10.5.sp,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.PrimaryDeep,
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("7:45 AM Notification Alert", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = true
                        shakeKey++
                        FeedbackHelper.playErrorSoundAndHaptic(context)
                        return@Button
                    }
                    val template = (existing ?: ScheduledTask(scheduledDate = dateKey, title = title.trim())).copy(
                        scheduledDate = dateKey,
                        taskType = taskType,
                        equipmentTag = tag.trim(),
                        equipmentName = eqName.trim(),
                        title = title.trim(),
                        notes = notes.trim(),
                        reminderEnabled = reminderEnabled,
                    )
                    onSaveBatch(template, previewDates)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("schedule_save_button"),
            ) {
                Text(if (previewDates.size > 1) "Save (${previewDates.size})" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showPicker) {
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            onDismiss = { showPicker = false },
            onSelect = { eq ->
                tag = eq.tag
                eqName = eq.description
                showPicker = false
            },
        )
    }
}
