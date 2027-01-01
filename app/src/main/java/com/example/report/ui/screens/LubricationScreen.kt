package com.example.report.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.LubricationRecord
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.MaintenanceAlarmScheduler
import com.example.report.data.service.PdfService
import com.example.report.ui.components.AccordionSectionCard
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.FormSectionHeader
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.errorShake
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import java.io.File
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private data class LubeStatus(
    val text: String,
    val isAlert: Boolean,
    val isWarning: Boolean,
    val progress: Float,
    val nextDueLabel: String = "",
)

private data class ScheduledDose(
    val doseNumber: Int,
    val grams: Double,
    val timestampLabel: String,
    val state: DoseState,
)

private enum class DoseState { DONE, NEXT, SCHEDULED }

private fun parseIsoMillis(raw: String): Long? {
    if (raw.isBlank()) return null
    val parsers = listOf(
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US),
    )
    return parsers.firstNotNullOfOrNull { p ->
        try { p.parse(raw)?.time } catch (_: Exception) { null }
    }
}

private fun formatShortDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))

private fun formatGrams(g: Double): String =
    if (g <= 0.0) "-" else "${String.format(Locale.US, "%.1f", g).trimEnd('0').trimEnd('.')} g"

private fun formatHours(h: Double): String =
    if (h <= 0.0) "-" else "${String.format(Locale.US, "%.1f", h).trimEnd('0').trimEnd('.')} h"

private fun lubricationDueStatus(record: LubricationRecord): LubeStatus {
    val now = System.currentTimeMillis()
    val totalDoses = record.totalDoses.coerceAtLeast(1)
    val inBatch = totalDoses > 1 && record.completedDoses in 1 until totalDoses

    // 1. Prefer explicit nextDoseAt if scheduled
    val nextMs = parseIsoMillis(record.nextDoseAt)
    val targetHours = if (inBatch && record.doseIntervalHours > 0.0) {
        record.doseIntervalHours
    } else {
        record.intervalHours
    }

    if (nextMs != null) {
        val remainingHours = (nextMs - now) / 3600_000.0
        val intervalMs = (targetHours * 3600_000.0).toLong().coerceAtLeast(3600_000L)
        val elapsedMs = (intervalMs - (nextMs - now)).coerceAtLeast(0L)
        val progress = (elapsedMs.toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)
        val labelPrefix = if (inBatch) "Dose ${record.completedDoses + 1}/$totalDoses" else "Next Cycle"
        return when {
            remainingHours < 0 -> LubeStatus(
                text = String.format(Locale.US, "Overdue %s (%.1f h)", labelPrefix, -remainingHours),
                isAlert = true,
                isWarning = false,
                progress = 1f,
                nextDueLabel = formatShortDate(nextMs),
            )
            remainingHours <= 8 -> LubeStatus(
                text = String.format(Locale.US, "Alert: %s due in %.1f h", labelPrefix, remainingHours),
                isAlert = true,
                isWarning = true,
                progress = progress,
                nextDueLabel = formatShortDate(nextMs),
            )
            else -> LubeStatus(
                text = String.format(Locale.US, "%s in %.1f h", labelPrefix, remainingHours),
                isAlert = false,
                isWarning = false,
                progress = progress,
                nextDueLabel = formatShortDate(nextMs),
            )
        }
    }

    // 2. Fallback to lastGreaseAt + interval
    if (record.lastGreaseAt.isBlank()) {
        return LubeStatus("No lubrication logged yet", false, false, 0f)
    }
    if (inBatch && record.doseIntervalHours <= 0.0) {
        return LubeStatus(
            text = "Awaiting dose ${record.completedDoses + 1} to auto-calc interval",
            isAlert = false,
            isWarning = true,
            progress = record.completedDoses.toFloat() / totalDoses.toFloat(),
        )
    }
    val lastMillis = parseIsoMillis(record.lastGreaseAt)
        ?: return LubeStatus("Invalid timestamp", false, false, 0f)
    val intervalMs = (targetHours * 3600_000.0).toLong().coerceAtLeast(1L)
    val elapsedMs = (now - lastMillis).coerceAtLeast(0L)
    val progress = (elapsedMs.toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)
    val remainingHours = ((lastMillis + intervalMs) - now) / 3600_000.0
    return when {
        remainingHours < 0 -> LubeStatus(
            text = String.format(Locale.US, "Overdue %.1f h", -remainingHours),
            isAlert = true,
            isWarning = false,
            progress = 1f,
            nextDueLabel = formatShortDate(lastMillis + intervalMs),
        )
        remainingHours <= 8 -> LubeStatus(
            text = String.format(Locale.US, "Alert: %.1f h remaining", remainingHours),
            isAlert = true,
            isWarning = true,
            progress = progress,
            nextDueLabel = formatShortDate(lastMillis + intervalMs),
        )
        else -> LubeStatus(
            text = String.format(Locale.US, "%.1f h remaining", remainingHours),
            isAlert = false,
            isWarning = false,
            progress = progress,
            nextDueLabel = formatShortDate(lastMillis + intervalMs),
        )
    }
}

private fun buildDoseSchedule(
    totalDoses: Int,
    doseGrams: Double,
    doseIntervalHours: Double,
    completedDoses: Int,
    doseHistory: List<String>,
    firstDoseAt: String,
    nextDoseAt: String,
): List<ScheduledDose> {
    val n = totalDoses.coerceIn(1, 24)
    val done = completedDoses.coerceIn(0, n)
    val gapMs = (doseIntervalHours * 3600_000.0).toLong()
    val firstMs = parseIsoMillis(firstDoseAt) ?: parseIsoMillis(doseHistory.firstOrNull().orEmpty()) ?: System.currentTimeMillis()
    val explicitNextMs = parseIsoMillis(nextDoseAt)

    return (1..n).map { i ->
        when {
            i <= done -> {
                val histMs = doseHistory.getOrNull(i - 1)?.let { parseIsoMillis(it) }
                ScheduledDose(
                    doseNumber = i,
                    grams = doseGrams,
                    timestampLabel = histMs?.let { formatShortDate(it) } ?: "Completed",
                    state = DoseState.DONE,
                )
            }
            i == done + 1 -> {
                val ms = when {
                    explicitNextMs != null -> explicitNextMs
                    done == 0 -> System.currentTimeMillis()
                    gapMs > 0 -> {
                        val lastDoneMs = doseHistory.lastOrNull()?.let { parseIsoMillis(it) } ?: firstMs
                        lastDoneMs + gapMs
                    }
                    else -> null
                }
                ScheduledDose(
                    doseNumber = i,
                    grams = doseGrams,
                    timestampLabel = when {
                        done == 0 -> "Start now"
                        ms != null -> formatShortDate(ms)
                        else -> "Enter gap or confirm dose 2"
                    },
                    state = DoseState.NEXT,
                )
            }
            else -> {
                val baseMs = when {
                    explicitNextMs != null -> explicitNextMs
                    done == 0 -> System.currentTimeMillis()
                    else -> doseHistory.lastOrNull()?.let { parseIsoMillis(it) } ?: firstMs
                }
                val offsetSteps = if (explicitNextMs != null || done == 0) (i - (done + 1)) else (i - done)
                val ts = if (gapMs > 0) formatShortDate(baseMs + gapMs * offsetSteps) else "After first interval"
                ScheduledDose(
                    doseNumber = i,
                    grams = doseGrams,
                    timestampLabel = ts,
                    state = DoseState.SCHEDULED,
                )
            }
        }
    }
}

@Composable
fun LubricationScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var tagQuery by remember { mutableStateOf("") }
    var activeLubeStep by remember { mutableStateOf<Int?>(1) }
    var selectedEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var currentRecord by remember { mutableStateOf<LubricationRecord?>(null) }

    var frontBearing by remember { mutableStateOf("") }
    var rearBearing by remember { mutableStateOf("") }
    var intervalHoursText by remember { mutableStateOf("") }

    // Batch-dose scheduling fields
    var totalQtyText by remember { mutableStateOf("") }
    var doseQtyText by remember { mutableStateOf("") }
    var totalDosesText by remember { mutableStateOf("1") }
    var doseIntervalText by remember { mutableStateOf("") }

    var records by remember { mutableStateOf<List<LubricationRecord>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    suspend fun loadRecords() {
        records = repository.getLubricationRecords()
    }

    suspend fun lookup(tag: String) {
        val match = equipmentList.firstOrNull { it.tag.equals(tag.trim(), ignoreCase = true) }
        val rec = repository.getLubricationByTag(tag.trim())
        selectedEquipment = match
        currentRecord = rec
        frontBearing = rec?.bearingFront ?: match?.bearingDe.orEmpty()
        rearBearing = rec?.bearingRear ?: match?.bearingNde.orEmpty()
        intervalHoursText = rec?.intervalHours?.takeIf { it > 0 }?.let { formatHours(it).removeSuffix(" h") }.orEmpty()
        totalQtyText = rec?.totalQuantityGrams?.takeIf { it > 0 }?.let { formatGrams(it).removeSuffix(" g") }.orEmpty()
        doseQtyText = rec?.doseQuantityGrams?.takeIf { it > 0 }?.let { formatGrams(it).removeSuffix(" g") }.orEmpty()
        totalDosesText = (rec?.totalDoses ?: 1).coerceAtLeast(1).toString()
        doseIntervalText = rec?.doseIntervalHours?.takeIf { it > 0 }?.let { formatHours(it).removeSuffix(" h") }.orEmpty()
    }

    LaunchedEffect(Unit) { loadRecords() }

    val alertCount = remember(records) { records.count { lubricationDueStatus(it).isAlert } }
    val okCount = remember(records, alertCount) { (records.size - alertCount).coerceAtLeast(0) }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Lubrication",
                subtitle = "Batch dosing schedule & next-dose alerts",
                showLogo = false,
                actions = {
                    TopBarExportActions(
                        enabled = records.isNotEmpty() || currentRecord != null,
                        pdfTestTag = "lubrication_export_pdf_button",
                        whatsappTestTag = "lubrication_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                val file = pdfService.generateLubricationPdf(records, focused = currentRecord)
                                val label = currentRecord?.let { "Lubrication (${it.tag})" } ?: "Lubrication (${records.size} motors)"
                                pdfSheetFile = file to label
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateLubricationPdf(records, focused = currentRecord)
                                val msg = currentRecord?.let {
                                    "Lubrication schedule for ${it.tag} (${it.completedDoses}/${it.totalDoses} doses)."
                                } ?: "Lubrication & batch dosing report — ${records.size} motor(s)."
                                pdfService.sharePdfToWhatsApp(file, msg)
                            }
                        },
                    )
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
                // Summary tiles
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(
                            label = "Registered",
                            value = "${records.size}/${MaintenanceRepository.MAX_LUBRICATION_MOTORS}",
                            icon = Icons.Outlined.WaterDrop,
                            color = AppColors.Primary,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Alerts (≤8h)",
                            value = "$alertCount",
                            icon = Icons.Outlined.WarningAmber,
                            color = if (alertCount > 0) AppColors.ErrorText else AppColors.TextMuted,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "On Track",
                            value = "$okCount",
                            icon = Icons.Outlined.CheckCircle,
                            color = AppColors.WhatsAppDark,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Setup Form Card (On-Demand Auto-Collapsing Accordions)
                item {
                    AccordionSectionCard(
                        step = "01",
                        title = "المحرك والكراسي • Motor & Bearings",
                        subtitle = selectedEquipment?.let {
                            "${it.tag} • DE: ${frontBearing.ifBlank { "-" }} / NDE: ${rearBearing.ifBlank { "-" }}"
                        } ?: "اضغط لاختيار محرك وتحديد أرقام الكراسي",
                        icon = Icons.Outlined.Search,
                        accentColor = AppColors.InfoTeal,
                        isComplete = selectedEquipment != null,
                        expanded = activeLubeStep == 1,
                        onToggle = { activeLubeStep = if (activeLubeStep == 1) null else 1 },
                        testTag = "lube_panel_motor",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = tagQuery,
                                onValueChange = { q ->
                                    tagQuery = q
                                    if (equipmentList.any { it.tag.equals(q.trim(), ignoreCase = true) }) {
                                        scope.launch { lookup(q) }
                                    }
                                },
                                label = { Text("Equipment Tag Number") },
                                trailingIcon = {
                                    IconButton(onClick = { showPicker = true }) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Browse motors", tint = AppColors.Primary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lubrication_tag_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )

                            selectedEquipment?.let { eq ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppColors.PrimarySoft)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TagChip(text = eq.tag)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        eq.description,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.PrimaryDeep,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = frontBearing,
                                        onValueChange = { frontBearing = it },
                                        label = { Text("DE Bearing") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                    OutlinedTextField(
                                        value = rearBearing,
                                        onValueChange = { rearBearing = it },
                                        label = { Text("NDE Bearing") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                }

                                }
                            }
                        }
                    }

                // Step 2: Batch Dosing Schedule (On-Demand Auto-Collapsing Accordion)
                if (selectedEquipment != null) {
                    item {
                        val eq = selectedEquipment!!
                        AccordionSectionCard(
                            step = "02",
                            title = "جدولة الجرعات • Dosing Schedule",
                            subtitle = "$totalDosesText جرعة • ${totalQtyText.ifBlank { "0" }}g إجمالي • دورة ${intervalHoursText.ifBlank { "-" }} ساعة",
                            icon = Icons.Outlined.Schedule,
                            accentColor = AppColors.Primary,
                            badgeText = "${totalDosesText}x",
                            isComplete = (intervalHoursText.toDoubleOrNull() ?: 0.0) > 0.0,
                            expanded = activeLubeStep == 2,
                            onToggle = { activeLubeStep = if (activeLubeStep == 2) null else 2 },
                            testTag = "lube_panel_schedule",
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                                // Total qty + Dose qty
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = totalQtyText,
                                        onValueChange = { raw ->
                                            totalQtyText = raw
                                            val total = raw.toDoubleOrNull()
                                            val dose = doseQtyText.toDoubleOrNull()
                                            val count = totalDosesText.toIntOrNull()
                                            if (total != null && total > 0) {
                                                if (dose != null && dose > 0) {
                                                    totalDosesText = ceil(total / dose).toInt().coerceIn(1, 24).toString()
                                                } else if (count != null && count > 0) {
                                                    doseQtyText = String.format(Locale.US, "%.1f", total / count).trimEnd('0').trimEnd('.')
                                                }
                                            }
                                        },
                                        label = { Text("Total Qty (g)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("lube_total_qty_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                    OutlinedTextField(
                                        value = doseQtyText,
                                        onValueChange = { raw ->
                                            doseQtyText = raw
                                            val total = totalQtyText.toDoubleOrNull()
                                            val dose = raw.toDoubleOrNull()
                                            if (total != null && total > 0 && dose != null && dose > 0) {
                                                totalDosesText = ceil(total / dose).toInt().coerceIn(1, 24).toString()
                                            }
                                        },
                                        label = { Text("Dose Qty (g)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("lube_dose_qty_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                }

                                // Number of doses + Manual gap between doses + Full cycle interval
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = totalDosesText,
                                        onValueChange = { raw ->
                                            totalDosesText = raw.filter { it.isDigit() }
                                            val total = totalQtyText.toDoubleOrNull()
                                            val count = totalDosesText.toIntOrNull()
                                            if (total != null && total > 0 && count != null && count > 0) {
                                                doseQtyText = String.format(Locale.US, "%.1f", total / count).trimEnd('0').trimEnd('.')
                                            }
                                        },
                                        label = { Text("Doses") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f).testTag("lube_total_doses_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                    OutlinedTextField(
                                        value = doseIntervalText,
                                        onValueChange = { doseIntervalText = it },
                                        label = { Text("Dose Gap (hrs)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f).testTag("lube_dose_interval_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                        ),
                                    )
                                }

                                Text(
                                    text = "Enter the gap between doses manually in hours, or leave blank to auto-calculate remaining doses from the first gap.",
                                    fontSize = 10.5.sp,
                                    color = AppColors.TextMuted,
                                    lineHeight = 15.sp,
                                )

                                OutlinedTextField(
                                    value = intervalHoursText,
                                    onValueChange = { intervalHoursText = it },
                                    label = { Text("Full Cycle Interval (hours)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                    ),
                                )

                                // Current Status Banner
                                currentRecord?.let { rec ->
                                    val status = lubricationDueStatus(rec)
                                    val doneDoses = rec.completedDoses.coerceIn(0, rec.totalDoses.coerceAtLeast(1))
                                    val totalD = rec.totalDoses.coerceAtLeast(1)
                                    val appliedG = doneDoses * rec.doseQuantityGrams
                                    val remainingG = (rec.totalQuantityGrams - appliedG).coerceAtLeast(0.0)
                                    val bgCol = when {
                                        status.isAlert && !status.isWarning -> AppColors.ErrorBg
                                        status.isAlert -> AppColors.AccentSoft
                                        else -> AppColors.SuccessBg
                                    }
                                    val borderCol = when {
                                        status.isAlert && !status.isWarning -> AppColors.ErrorBorder
                                        status.isAlert -> AppColors.Accent
                                        else -> AppColors.SuccessBorder
                                    }
                                    val textCol = when {
                                        status.isAlert && !status.isWarning -> AppColors.ErrorText
                                        status.isAlert -> AppColors.WarningText
                                        else -> AppColors.SuccessText
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(bgCol)
                                            .border(1.dp, borderCol, RoundedCornerShape(12.dp))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = status.text,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = textCol,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "$doneDoses / $totalD",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textCol,
                                            )
                                        }
                                        if (rec.totalQuantityGrams > 0.0) {
                                            Text(
                                                text = "Applied: ${formatGrams(appliedG)}  •  Remaining: ${formatGrams(remainingG)} of ${formatGrams(rec.totalQuantityGrams)}",
                                                fontSize = 11.sp,
                                                color = AppColors.TextSecondary,
                                            )
                                        }
                                        if (rec.doseIntervalHours > 0.0) {
                                            Text(
                                                text = "Active dose gap: ${formatHours(rec.doseIntervalHours)}",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 10.5.sp,
                                                color = AppColors.Primary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        Text(
                                            text = "Last greased: ${rec.lastGreaseAt.ifBlank { "Never" }}",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.5.sp,
                                            color = AppColors.TextMuted,
                                        )
                                        LinearProgressIndicator(
                                            progress = { status.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = textCol,
                                            trackColor = Color.White,
                                        )
                                    }
                                }

                                // Live Auto-Computed Dose Schedule Timeline
                                val previewDoses = totalDosesText.toIntOrNull()?.coerceIn(1, 24) ?: 1
                                val previewDoseG = doseQtyText.toDoubleOrNull() ?: 0.0
                                val previewGap = doseIntervalText.toDoubleOrNull() ?: currentRecord?.doseIntervalHours ?: 0.0
                                if (previewDoses > 1) {
                                    val schedule = buildDoseSchedule(
                                        totalDoses = previewDoses,
                                        doseGrams = previewDoseG,
                                        doseIntervalHours = previewGap,
                                        completedDoses = currentRecord?.completedDoses ?: 0,
                                        doseHistory = currentRecord?.doseHistory.orEmpty(),
                                        firstDoseAt = currentRecord?.firstDoseAt.orEmpty(),
                                        nextDoseAt = currentRecord?.nextDoseAt.orEmpty(),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(AppColors.SurfaceMuted)
                                            .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(12.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Auto Dose Timeline ($previewDoses doses)",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.PrimaryDeep,
                                        )
                                        schedule.forEach { d ->
                                            val dotColor = when (d.state) {
                                                DoseState.DONE -> AppColors.WhatsAppDark
                                                DoseState.NEXT -> AppColors.Accent
                                                DoseState.SCHEDULED -> AppColors.TextMuted
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        when (d.state) {
                                                            DoseState.DONE -> AppColors.SuccessBg
                                                            DoseState.NEXT -> AppColors.AccentSoft
                                                            DoseState.SCHEDULED -> Color.White
                                                        },
                                                    )
                                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Dose ${d.doseNumber}${if (d.grams > 0) " (${formatGrams(d.grams)})" else ""}",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.TextDark,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = d.timestampLabel,
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dotColor,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Save button
                                    val ctx = LocalContext.current
                                    var lubeShakeKey by remember { mutableIntStateOf(0) }
                                    Button(
                                    onClick = {
                                        val hrs = intervalHoursText.toDoubleOrNull()
                                        if (hrs == null || hrs <= 0) {
                                            lubeShakeKey++
                                            FeedbackHelper.playErrorSoundAndHaptic(ctx)
                                            scope.launch { snackbarHostState.showSnackbar("Enter a valid full cycle interval in hours.") }
                                            return@Button
                                        }
                                        val totalG = totalQtyText.toDoubleOrNull() ?: 0.0
                                        val totalD = (totalDosesText.toIntOrNull() ?: 1).coerceIn(1, 24)
                                        val doseG = doseQtyText.toDoubleOrNull()
                                            ?: if (totalG > 0 && totalD > 0) totalG / totalD else 0.0
                                        val gapH = (doseIntervalText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                        val existing = currentRecord

                                        // Recompute nextDoseAt if user updated gap while mid-batch
                                        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                                        val updatedNext = if (existing != null &&
                                            existing.completedDoses in 1 until totalD &&
                                            gapH > 0.0
                                        ) {
                                            val lastMs = parseIsoMillis(existing.lastGreaseAt) ?: System.currentTimeMillis()
                                            isoFmt.format(Date(lastMs + (gapH * 3600_000.0).toLong()))
                                        } else {
                                            existing?.nextDoseAt.orEmpty()
                                        }

                                        scope.launch {
                                            try {
                                                val savedRec = LubricationRecord(
                                                    tag = eq.tag,
                                                    equipmentName = eq.description,
                                                    bearingFront = frontBearing.trim(),
                                                    bearingRear = rearBearing.trim(),
                                                    intervalHours = hrs,
                                                    lastGreaseAt = existing?.lastGreaseAt.orEmpty(),
                                                    totalQuantityGrams = totalG,
                                                    doseQuantityGrams = doseG,
                                                    totalDoses = totalD,
                                                    completedDoses = (existing?.completedDoses ?: 0).coerceAtMost(totalD),
                                                    doseIntervalHours = gapH,
                                                    firstDoseAt = existing?.firstDoseAt.orEmpty(),
                                                    secondDoseAt = existing?.secondDoseAt.orEmpty(),
                                                    nextDoseAt = updatedNext,
                                                    doseHistory = existing?.doseHistory.orEmpty(),
                                                )
                                                repository.saveLubrication(savedRec)
                                                MaintenanceAlarmScheduler.scheduleLubricationReminder(ctx, savedRec)
                                                loadRecords()
                                                lookup(eq.tag)
                                                snackbarHostState.showSnackbar("Lubrication schedule saved & 7:45 AM alert scheduled.")
                                            } catch (e: Exception) {
                                                lubeShakeKey++
                                                FeedbackHelper.playErrorSoundAndHaptic(ctx)
                                                snackbarHostState.showSnackbar(e.message ?: "Failed to save")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .errorShake(lubeShakeKey)
                                        .testTag("save_lubrication_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Setup", fontWeight = FontWeight.Bold)
                                }

                                // Confirm Dose & Reset Cycle
                                if (currentRecord != null) {
                                    val rec = currentRecord!!
                                    val totalD = rec.totalDoses.coerceAtLeast(1)
                                    val nextIdx = if (rec.completedDoses >= totalD) 1 else rec.completedDoses + 1
                                    val btnText = if (totalD > 1) {
                                        if (rec.completedDoses >= totalD) {
                                            "Start New Cycle (Dose 1 of $totalD)"
                                        } else {
                                            "Confirm Dose $nextIdx of $totalD${if (rec.doseQuantityGrams > 0) " (${formatGrams(rec.doseQuantityGrams)})" else ""}"
                                        }
                                    } else {
                                        "Confirm Lubrication Completed"
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    repository.confirmLubrication(eq.tag)
                                                    repository.getLubricationByTag(eq.tag)?.let {
                                                        MaintenanceAlarmScheduler.scheduleLubricationReminder(ctx, it)
                                                    }
                                                    loadRecords()
                                                    lookup(eq.tag)
                                                    FeedbackHelper.playSuccessChime()
                                                    snackbarHostState.showSnackbar("Dose logged & 7:45 AM reminder updated.")
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("confirm_lubrication_button"),
                                            border = BorderStroke(1.dp, AppColors.WhatsApp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.WhatsAppDark),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(btnText, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (totalD > 1 && rec.completedDoses > 0) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        repository.resetLubricationCycle(eq.tag)
                                                        MaintenanceAlarmScheduler.cancelLubricationReminder(ctx, eq.tag)
                                                        loadRecords()
                                                        lookup(eq.tag)
                                                        snackbarHostState.showSnackbar("Batch cycle reset for ${eq.tag}.")
                                                    }
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("reset_lubrication_cycle_button"),
                                                border = BorderStroke(1.dp, AppColors.Border),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset cycle", tint = AppColors.TextSecondary, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Registered motors (${records.size} / ${MaintenanceRepository.MAX_LUBRICATION_MOTORS})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextDark,
                    )
                }

                if (records.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.WaterDrop,
                            title = "No Motors Registered",
                            subtitle = "Select a motor above to set grease quantity, split into doses, and automate next-dose alerts.",
                        )
                    }
                } else {
                    items(records, key = { it.tag }) { rec ->
                        val st = lubricationDueStatus(rec)
                        val accent = when {
                            st.isAlert && !st.isWarning -> AppColors.ErrorText
                            st.isAlert -> AppColors.WarningText
                            else -> AppColors.WhatsApp
                        }
                        Surface(
                            onClick = {
                                tagQuery = rec.tag
                                scope.launch { lookup(rec.tag) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, if (st.isAlert) accent.copy(alpha = 0.55f) else AppColors.Border),
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagChip(text = rec.tag)
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = st.text,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.copy(alpha = 0.1f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    rec.equipmentName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = AppColors.TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                val batchSummary = if (rec.totalDoses > 1) {
                                    "  |  Doses: ${rec.completedDoses}/${rec.totalDoses} (${formatHours(rec.doseIntervalHours)})"
                                } else ""
                                Text(
                                    "DE ${rec.bearingFront.ifBlank { "-" }}  |  NDE ${rec.bearingRear.ifBlank { "-" }}  |  ${formatHours(rec.intervalHours)}$batchSummary",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    color = AppColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (st.nextDueLabel.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Next due: ${st.nextDueLabel}",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 9.5.sp,
                                        color = accent,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { st.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = accent,
                                    trackColor = AppColors.SurfaceMuted,
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }

    if (showPicker) {
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            onDismiss = { showPicker = false },
            onSelect = { eq ->
                tagQuery = eq.tag
                showPicker = false
                scope.launch { lookup(eq.tag) }
            },
        )
    }

    pdfSheetFile?.let { (file, msg) ->
        PdfActionsSheet(
            pdfFile = file,
            title = "Lubrication Report PDF",
            shareMessage = msg,
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = {
                scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") }
            },
        )
    }
}
