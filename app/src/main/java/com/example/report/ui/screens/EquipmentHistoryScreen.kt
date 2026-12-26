package com.example.report.ui.screens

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
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.WorkType
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EquipmentHistoryScreen(
    equipmentList: List<EquipmentItem>,
    refreshToken: Int,
    repository: MaintenanceRepository,
    pdfService: PdfService,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var tagQuery by remember { mutableStateOf("") }
    var selectedEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var reportedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reports by remember { mutableStateOf<List<MaintenanceReport>>(emptyList()) }
    var filterWorkType by remember { mutableStateOf<WorkType?>(null) }
    var filterExpanded by remember { mutableStateOf(false) }
    var showSpecs by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    suspend fun loadHistory(tag: String, wt: WorkType?) {
        loading = true
        reports = repository.getReportsByEquipmentTag(tag, wt)
        loading = false
    }

    LaunchedEffect(refreshToken) {
        reportedTags = repository.getEquipmentTagsWithReports()
        selectedEquipment?.let { loadHistory(it.tag, filterWorkType) }
    }

    fun selectEquipment(eq: EquipmentItem) {
        selectedEquipment = eq
        tagQuery = eq.tag
        filterWorkType = null
        scope.launch { loadHistory(eq.tag, null) }
    }

    fun exportPdf(directWhatsApp: Boolean) {
        val eq = selectedEquipment ?: return
        scope.launch {
            val file = pdfService.generateEquipmentHistoryPdf(eq, reports, filterWorkType)
            val msg = "Maintenance History — ${eq.tag} (${eq.description}): ${reports.size} reports."
            if (directWhatsApp) {
                pdfService.sharePdfToWhatsApp(file, msg)
            } else {
                pdfSheetFile = file
            }
        }
    }

    val topWorkType = remember(reports) {
        reports.groupingBy { it.workType }.eachCount().maxByOrNull { it.value }?.key?.shortEn ?: "-"
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Equipment History",
                subtitle = "NCC • Search by Tag No. & Export PDF",
                actions = {
                    IconButton(
                        onClick = { exportPdf(false) },
                        enabled = selectedEquipment != null,
                        modifier = Modifier.testTag("equipment_export_pdf_button"),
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
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Select Equipment Tag Number",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = tagQuery,
                                    onValueChange = { q ->
                                        tagQuery = q
                                        val match = equipmentList.firstOrNull {
                                            it.tag.equals(q.trim(), ignoreCase = true)
                                        }
                                        if (match != null) {
                                            selectedEquipment = match
                                            scope.launch { loadHistory(match.tag, filterWorkType) }
                                        } else if (q.isBlank()) {
                                            selectedEquipment = null
                                            reports = emptyList()
                                        }
                                    },
                                    label = { Text("Tag No.") },
                                    placeholder = { Text("e.g. 1111AF1.M01") },
                                    trailingIcon = {
                                        IconButton(onClick = { showPicker = true }) {
                                            Icon(Icons.Outlined.Search, contentDescription = "Browse equipment", tint = AppColors.Primary)
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(5f)
                                        .testTag("history_tag_input"),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                OutlinedTextField(
                                    value = selectedEquipment?.description ?: "Tap to browse...",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Equipment Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(6f)
                                        .clickable { showPicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                )
                            }

                            selectedEquipment?.let { eq ->
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.Primary.copy(alpha = 0.05f))
                                        .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                                        .clickable { showSpecs = !showSpecs }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = eq.quickSpecSummary.ifBlank { "Motor Specifications" },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.Primary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            if (showSpecs) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = "Toggle specs",
                                            tint = AppColors.TextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    AnimatedVisibility(visible = showSpecs) {
                                        Column {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AppColors.Border)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                listOf(
                                                    "Type" to eq.type,
                                                    "Power (kW)" to eq.kw,
                                                    "Voltage (V)" to eq.voltage,
                                                    "Current (A)" to eq.amps,
                                                    "Speed (RPM)" to eq.rpm,
                                                    "Frame" to eq.frame,
                                                    "Make" to eq.make,
                                                    "DE Bearing" to eq.bearingDe,
                                                    "NDE Bearing" to eq.bearingNde,
                                                    "Grease" to eq.greaseType,
                                                    "Stock Qty" to eq.stockQty,
                                                ).filter { it.second.isNotBlank() }.forEach { (k, v) ->
                                                    Column {
                                                        Text(k, fontSize = 10.sp, color = AppColors.TextMuted, fontWeight = FontWeight.SemiBold)
                                                        Text(v, fontSize = 12.sp, color = AppColors.TextDark, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (reportedTags.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        "Recent:",
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextMuted,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    )
                                    reportedTags.take(5).forEach { lower ->
                                        val eq = equipmentList.firstOrNull { it.tag.lowercase(Locale.ROOT) == lower }
                                            ?: EquipmentItem(tag = lower.uppercase(Locale.ROOT))
                                        AssistChip(
                                            onClick = { selectEquipment(eq) },
                                            label = { Text(eq.tag, fontSize = 11.sp) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedEquipment != null) {
                    val eq = selectedEquipment!!
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Total Reports", "${reports.size}", Modifier.weight(1f), Icons.Outlined.AssignmentTurnedIn)
                            StatTile("Last Date", reports.firstOrNull()?.reportDate ?: "-", Modifier.weight(1f), Icons.Outlined.Event, AppColors.Accent)
                            StatTile("Top Work", topWorkType, Modifier.weight(1f), Icons.Outlined.Build, AppColors.InfoTeal)
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { exportPdf(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("history_whatsapp_button"),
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
                    item {
                        ExposedDropdownMenuBox(
                            expanded = filterExpanded,
                            onExpandedChange = { filterExpanded = !filterExpanded },
                        ) {
                            OutlinedTextField(
                                value = filterWorkType?.let { "${it.labelEn} • ${it.labelAr}" } ?: "All Work Types",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Filter by Work Type") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = filterExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(10.dp),
                            )
                            ExposedDropdownMenu(
                                expanded = filterExpanded,
                                onDismissRequest = { filterExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All Work Types") },
                                    onClick = {
                                        filterWorkType = null
                                        filterExpanded = false
                                        scope.launch { loadHistory(eq.tag, null) }
                                    },
                                )
                                WorkType.entries.forEach { wt ->
                                    DropdownMenuItem(
                                        text = { Text("${wt.labelEn} • ${wt.labelAr}", fontSize = 13.sp) },
                                        onClick = {
                                            filterWorkType = wt
                                            filterExpanded = false
                                            scope.launch { loadHistory(eq.tag, wt) }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (loading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.Primary)
                            }
                        }
                    } else if (reports.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.History,
                                title = "No Maintenance History Found",
                                subtitle = "No archived reports match ${eq.tag}${if (filterWorkType != null) " with this work type" else ""}.",
                            )
                        }
                    } else {
                        items(reports, key = { it.id }) { r ->
                            EquipmentHistoryCard(r)
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(6.dp))
                        EmptyStateCard(
                            icon = Icons.Outlined.PrecisionManufacturing,
                            title = "Select an Equipment Tag",
                            subtitle = "Choose a motor or equipment tag from the cement plant list (${equipmentList.size} tags) to review its full maintenance log and share a PDF report on WhatsApp.",
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        EquipmentPickerSheet(
            equipmentList = equipmentList,
            highlightedTags = reportedTags,
            onDismiss = { showPicker = false },
            onSelect = { eq ->
                selectEquipment(eq)
                showPicker = false
            },
        )
    }

    pdfSheetFile?.let { file ->
        val eq = selectedEquipment
        PdfActionsSheet(
            pdfFile = file,
            title = "Equipment History (${eq?.tag.orEmpty()})",
            shareMessage = "Maintenance History — ${eq?.tag.orEmpty()} (${eq?.description.orEmpty()}): ${reports.size} reports.",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = {
                scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentHistoryCard(r: MaintenanceReport) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("${r.reportDate}  •  #${r.dailySeq}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                Spacer(Modifier.weight(1f))
                WorkTypeBadge(r.workType, compact = true)
            }
            if (r.motorSerialNumber.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("Motor Serial Number: ${r.motorSerialNumber}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextMuted)
            }
            Spacer(Modifier.height(8.dp))
            CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(r.workDetails)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.Background)
                        .padding(10.dp),
                ) {
                    Text(r.workDetails, fontSize = 13.sp, color = AppColors.TextDark, lineHeight = 19.sp)
                }
            }
            if (r.spareParts.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Spare parts: ${r.spareParts.joinToString(" • ")}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextMuted)
            }
            if (r.attachments.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${r.attachments.size} attachment(s)", fontSize = 11.sp, color = AppColors.TextMuted)
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                "Safety ${r.safetyCompliance}%  •  Instructions ${r.instructionCompliance}%  •  Housekeeping ${r.housekeepingCompliance}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Primary,
            )
            Spacer(Modifier.height(6.dp))
            Text("Performed By:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextMuted)
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                r.technicians.forEach { t ->
                    Text(
                        text = "[${t.codeNo}] ${t.name}${if (t.jobTitle.isNotBlank()) " • ${t.jobTitle}" else ""}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(AppColors.Primary.copy(alpha = 0.06f))
                            .border(1.dp, AppColors.Border, RoundedCornerShape(16.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
