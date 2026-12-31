package com.example.report.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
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
    var showSpecs by remember { mutableStateOf(true) }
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
                subtitle = "${equipmentList.size} plant tags • ${reportedTags.size} with logs",
                actions = {
                    TopBarExportActions(
                        enabled = selectedEquipment != null,
                        pdfTestTag = "equipment_export_pdf_button",
                        whatsappTestTag = "equipment_share_whatsapp_button",
                        onExportPdf = { exportPdf(false) },
                        onShareWhatsApp = { exportPdf(true) },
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SectionCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Lookup Equipment Tag",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextSecondary,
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
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = AppColors.Border,
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                    ),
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
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = AppColors.Border,
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                    ),
                                )
                            }

                            if (reportedTags.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Recent:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextMuted,
                                    )
                                    reportedTags.take(6).forEach { lower ->
                                        val eq = equipmentList.firstOrNull { it.tag.lowercase(Locale.ROOT) == lower }
                                            ?: EquipmentItem(tag = lower.uppercase(Locale.ROOT))
                                        val isActive = selectedEquipment?.tag?.equals(eq.tag, ignoreCase = true) == true
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(if (isActive) AppColors.Primary else AppColors.PrimarySoft)
                                                .border(
                                                    1.dp,
                                                    if (isActive) AppColors.Primary else AppColors.Border,
                                                    RoundedCornerShape(18.dp),
                                                )
                                                .clickable { selectEquipment(eq) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isActive) AppColors.AccentGold else AppColors.Accent),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                eq.tag,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isActive) Color.White else AppColors.Primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedEquipment != null) {
                    val eq = selectedEquipment!!

                    // Industrial Dark-Slate Motor Nameplate Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 2.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(AppColors.NameplateGradient)
                                    .border(1.dp, AppColors.AccentBright.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                                    .clickable { showSpecs = !showSpecs }
                                    .padding(16.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AppColors.AccentBright.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.Memory,
                                            contentDescription = null,
                                            tint = AppColors.AccentGold,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = eq.tag,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.AccentGold,
                                        )
                                        Text(
                                            text = eq.description.ifBlank { "Equipment Nameplate" },
                                            fontSize = 12.5.sp,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        if (showSpecs) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = "Toggle specs",
                                        tint = AppColors.HeaderSub,
                                    )
                                }

                                AnimatedVisibility(visible = showSpecs) {
                                    val specs = listOf(
                                        "SERIAL NO." to eq.serialNumber,
                                        "SAP CODE" to eq.sapCode,
                                        "TYPE" to eq.type,
                                        "POWER" to eq.kw.takeIf { it.isNotBlank() }?.let { "$it kW" }.orEmpty(),
                                        "VOLTAGE" to eq.voltage.takeIf { it.isNotBlank() }?.let { "${it}V" }.orEmpty(),
                                        "CURRENT" to eq.amps.takeIf { it.isNotBlank() }?.let { "${it}A" }.orEmpty(),
                                        "SPEED" to eq.rpm.takeIf { it.isNotBlank() }?.let { "$it RPM" }.orEmpty(),
                                        "FRAME" to eq.frame,
                                        "MAKE" to eq.make,
                                        "DE BEARING" to eq.bearingDe,
                                        "NDE BEARING" to eq.bearingNde,
                                        "GREASE" to eq.greaseType,
                                        "STOCK" to eq.stockQty,
                                    ).filter { it.second.isNotBlank() }

                                    Column {
                                        Spacer(Modifier.height(12.dp))
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                                        Spacer(Modifier.height(12.dp))
                                        if (specs.isEmpty()) {
                                            Text(
                                                "No detailed motor specs recorded for this tag.",
                                                fontSize = 11.5.sp,
                                                color = AppColors.HeaderSub,
                                            )
                                        } else {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                specs.forEach { (k, v) ->
                                                    Column(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(Color.White.copy(alpha = 0.07f))
                                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    ) {
                                                        Text(
                                                            k,
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 9.sp,
                                                            color = AppColors.HeaderSub,
                                                        )
                                                        Text(
                                                            v,
                                                            fontFamily = MonoFontFamily,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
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

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("Reports", "${reports.size}", Modifier.weight(1f), Icons.Outlined.AssignmentTurnedIn)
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
                                    .height(50.dp)
                                    .testTag("history_whatsapp_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.WhatsApp),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send via WhatsApp", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { exportPdf(false) },
                                modifier = Modifier.height(50.dp),
                                border = BorderStroke(1.dp, AppColors.Primary),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                Spacer(Modifier.width(6.dp))
                                Text("PDF Options", color = AppColors.Primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.Surface,
                                    unfocusedContainerColor = AppColors.Surface,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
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
                            Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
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
                        itemsIndexed(reports, key = { _, r -> r.id }) { idx, r ->
                            EquipmentTimelineRow(
                                report = r,
                                isFirst = idx == 0,
                                isLast = idx == reports.lastIndex,
                            )
                        }
                    }
                } else {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PrecisionManufacturing,
                            title = "Select an Equipment Tag",
                            subtitle = "Pick a motor or equipment tag from the cement plant directory (${equipmentList.size} tags) to inspect its nameplate specs, maintenance timeline, and share a PDF report.",
                        )
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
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
private fun EquipmentTimelineRow(
    report: MaintenanceReport,
    isFirst: Boolean,
    isLast: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        // Timeline rail
        Column(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(16.dp)
                    .background(if (isFirst) Color.Transparent else AppColors.Border),
            )
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(report.workType.color)
                    .border(2.dp, AppColors.Surface, CircleShape),
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else AppColors.Border),
            )
        }
        Spacer(Modifier.width(6.dp))
        SectionCard(
            stripeColor = report.workType.color,
            modifier = Modifier.weight(1f),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip(text = "${report.reportDate}  #${report.dailySeq}", color = AppColors.Primary)
                    Spacer(Modifier.weight(1f))
                    WorkTypeBadge(report.workType, compact = true)
                }
                if (report.additionalEquipment.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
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
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (report.motorSerialNumber.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Motor S/N: ${report.motorSerialNumber}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextMuted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(report.workDetails)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppColors.SurfaceMuted)
                            .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                    ) {
                        Text(report.workDetails, fontSize = 13.sp, color = AppColors.TextDark, lineHeight = 19.sp)
                    }
                }
                if (report.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(report.notes)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppColors.WarningBg)
                                .border(1.dp, AppColors.WarningBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                lineHeight = 17.sp,
                            )
                        }
                    }
                }
                if (report.spareParts.isNotEmpty() || report.attachments.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (report.spareParts.isNotEmpty()) {
                            Text(
                                "Parts: ${report.spareParts.joinToString(" • ")}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.WarningText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(AppColors.AccentSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        if (report.attachments.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(13.dp))
                                Text("${report.attachments.size}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.PrimarySoft.copy(alpha = 0.55f))
                        .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = "القائمين على العمل • Assigned Team (${report.technicians.size})",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.Primary,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        report.technicians.forEach { t ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AppColors.Surface)
                                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "[${t.codeNo}] ${t.name}",
                                    fontSize = 10.5.sp,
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
        }
    }
}
