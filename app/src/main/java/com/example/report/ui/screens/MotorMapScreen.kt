package com.example.report.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.MotorMapRecord
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.AccordionSectionCard
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.FormSectionHeader
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MotorMapScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    onDataChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var allMotors by remember { mutableStateOf<List<MotorMapRecord>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var formExpanded by remember { mutableStateOf(false) }
    var activeMotorStep by remember { mutableStateOf<Int?>(1) }

    // Search / lookup by Tag Number OR Serial Number
    var lookupQuery by remember { mutableStateOf("") }
    var showTagLookupPicker by remember { mutableStateOf(false) }

    // Registration form state
    var editingSerial by remember { mutableStateOf<String?>(null) }
    var serialText by remember { mutableStateOf("") }
    var kwText by remember { mutableStateOf("") }
    var voltageText by remember { mutableStateOf("") }
    var ampsText by remember { mutableStateOf("") }
    var rpmText by remember { mutableStateOf("") }
    var frameText by remember { mutableStateOf("") }
    var makeText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    val linkedTags = remember { mutableStateListOf<String>() }
    var manualTagInput by remember { mutableStateOf("") }
    var showTagAddPicker by remember { mutableStateOf(false) }

    // Motor Detail Sheet when clicking any Serial Number
    var inspectedMotor by remember { mutableStateOf<MotorMapRecord?>(null) }
    var motorReports by remember { mutableStateOf<List<MaintenanceReport>>(emptyList()) }
    var loadingReports by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<MotorMapRecord?>(null) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }

    val availableTagNames = remember(equipmentList) {
        equipmentList.map { it.tag.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }.sorted()
    }

    suspend fun loadMotors() {
        loading = true
        allMotors = repository.getAllMotorMaps()
        loading = false
    }

    LaunchedEffect(Unit) { loadMotors() }

    val filteredMotors = remember(allMotors, lookupQuery) {
        val q = lookupQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            allMotors
        } else {
            allMotors.filter { m ->
                m.serialNumber.lowercase(Locale.ROOT).contains(q) ||
                    m.linkedTags.any { it.lowercase(Locale.ROOT).contains(q) }
            }
        }
    }

    fun clearForm() {
        editingSerial = null
        serialText = ""
        kwText = ""
        voltageText = ""
        ampsText = ""
        rpmText = ""
        frameText = ""
        makeText = ""
        notesText = ""
        manualTagInput = ""
        linkedTags.clear()
    }

    fun startEdit(m: MotorMapRecord) {
        editingSerial = m.serialNumber
        serialText = m.serialNumber
        kwText = m.kw
        voltageText = m.voltage
        ampsText = m.amps
        rpmText = m.rpm
        frameText = m.frame
        makeText = m.make
        notesText = m.notes
        linkedTags.clear()
        linkedTags.addAll(m.linkedTags)
        formExpanded = true
        activeMotorStep = 1
    }

    fun addTagToMotor(tag: String) {
        val cleaned = tag.trim()
        if (cleaned.isEmpty()) return
        if (linkedTags.any { it.equals(cleaned, ignoreCase = true) }) {
            scope.launch { snackbarHostState.showSnackbar("هذا التاج مضاف مسبقاً لهذا المحرك.") }
            return
        }
        if (linkedTags.size >= MotorMapRecord.MAX_LINKED_TAGS) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("الحد الأقصى 10 أرقام تاج لكل محرك.") }
            return
        }
        linkedTags.add(cleaned)
    }

    fun openMotorDetails(m: MotorMapRecord) {
        inspectedMotor = m
        loadingReports = true
        scope.launch {
            motorReports = repository.getReportsForMotor(m.serialNumber, m.linkedTags)
            loadingReports = false
        }
    }

    fun saveMotor() {
        val sn = serialText.trim()
        if (sn.isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("الرجاء إدخال السريل نمبر (Serial Number) للمحرك.") }
            return
        }
        saving = true
        scope.launch {
            try {
                // If user enters an existing serial number, merge tags if adding new tags, or replace cleanly when editing
                val existing = repository.getMotorMapBySerial(sn)
                val finalTags = if (editingSerial == null && existing != null) {
                    (existing.linkedTags + linkedTags)
                        .distinctBy { it.lowercase(Locale.ROOT) }
                        .take(MotorMapRecord.MAX_LINKED_TAGS)
                } else {
                    linkedTags.toList()
                }
                val record = MotorMapRecord(
                    serialNumber = sn,
                    kw = kwText.trim().ifBlank { existing?.kw.orEmpty() },
                    voltage = voltageText.trim().ifBlank { existing?.voltage.orEmpty() },
                    amps = ampsText.trim().ifBlank { existing?.amps.orEmpty() },
                    rpm = rpmText.trim().ifBlank { existing?.rpm.orEmpty() },
                    frame = frameText.trim().ifBlank { existing?.frame.orEmpty() },
                    make = makeText.trim().ifBlank { existing?.make.orEmpty() },
                    notes = notesText.trim().ifBlank { existing?.notes.orEmpty() },
                    linkedTags = finalTags,
                    createdAt = existing?.createdAt.orEmpty(),
                )
                repository.saveMotorMap(record)
                loadMotors()
                onDataChanged()
                val msg = if (editingSerial == null && existing != null) {
                    "تم تحديث المحرك ($sn) ودمج التاجات المرتبطة (${finalTags.size}/10)."
                } else {
                    "تم حفظ المحرك ($sn) في خارطة المحركات."
                }
                clearForm()
                formExpanded = false
                FeedbackHelper.playSuccessChime()
                snackbarHostState.showSnackbar(msg)
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("فشل الحفظ: ${e.message}")
            } finally {
                saving = false
            }
        }
    }

    fun exportPdf(directWhatsApp: Boolean) {
        scope.launch {
            val file = pdfService.generateMotorMapPdf(filteredMotors)
            if (directWhatsApp) {
                pdfService.sharePdfToWhatsApp(file, "Map of Motor — ${filteredMotors.size} motors.")
            } else {
                pdfSheetFile = file
            }
        }
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "خارطة المحرك • Map of Motor",
                subtitle = "ربط السريل نمبر بـ 10 تاجات وتتبع تاريخ الصيانة",
                actions = {
                    TopBarExportActions(
                        enabled = filteredMotors.isNotEmpty(),
                        pdfTestTag = "motormap_export_pdf_button",
                        whatsappTestTag = "motormap_share_whatsapp_button",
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("المحركات المسجلة", "${allMotors.size}", Modifier.weight(1f), Icons.Outlined.Hub, Color(0xFF7C3AED))
                        StatTile("تاجات القاعدة", "${availableTagNames.size}", Modifier.weight(1f), Icons.Outlined.Memory, AppColors.Primary)
                    }
                }

                // Search / Filter by Tag Number or Serial Number
                item {
                    SectionCard {
                        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "بحث برقم التاج أو السريل نمبر",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                            OutlinedTextField(
                                value = lookupQuery,
                                onValueChange = { lookupQuery = it },
                                placeholder = { Text("أدخل رقم التاج لاستعراض المحركات المندرجة تحته...") },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (lookupQuery.isNotEmpty()) {
                                            IconButton(onClick = { lookupQuery = "" }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "مسح البحث", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { showTagLookupPicker = true },
                                            modifier = Modifier.testTag("motormap_lookup_tag_button"),
                                        ) {
                                            Icon(Icons.Outlined.Search, contentDescription = "اختيار تاج من القاعدة", tint = AppColors.Primary)
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("motormap_search_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                        }
                    }
                }

                // Register / Edit Motor Form
                item {
                    SectionCard(stripeColor = Color(0xFF7C3AED)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { formExpanded = !formExpanded }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF7C3AED).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Hub, contentDescription = null, tint = Color(0xFF7C3AED), modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (editingSerial != null) "تعديل محرك: $editingSerial" else "تسجيل محرك جديد / ربط بتاجات",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.PrimaryDeep,
                                    )
                                    Text(
                                        text = "يمكن ربط نفس السريل نمبر حتى 10 أرقام تاج",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                if (editingSerial != null) {
                                    TextButton(onClick = { clearForm() }) {
                                        Text("إلغاء", color = AppColors.ErrorText, fontSize = 12.sp)
                                    }
                                }
                                Icon(
                                    if (formExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = "تبديل النموذج",
                                    tint = AppColors.TextMuted,
                                )
                            }

                            AnimatedVisibility(
                                visible = formExpanded,
                                enter = expandVertically(spring(dampingRatio = 0.84f, stiffness = 360f)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HorizontalDivider(color = AppColors.BorderSubtle)
                                    AccordionSectionCard(
                                        step = "01",
                                        title = "بيانات لوحة المحرك • Nameplate",
                                        subtitle = if (serialText.isNotBlank()) {
                                            "$serialText${if (kwText.isNotBlank()) " • $kwText kW" else ""}${if (voltageText.isNotBlank()) " • $voltageText V" else ""}"
                                        } else {
                                            "اضغط لإدخال السريل نمبر والقدرة والجهد والسرعة"
                                        },
                                        icon = Icons.Outlined.Memory,
                                        accentColor = Color(0xFF7C3AED),
                                        isComplete = serialText.isNotBlank(),
                                        expanded = activeMotorStep == 1,
                                        onToggle = { activeMotorStep = if (activeMotorStep == 1) null else 1 },
                                        testTag = "motormap_panel_nameplate",
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {

                                    OutlinedTextField(
                                        value = serialText,
                                        onValueChange = { serialText = it },
                                        readOnly = editingSerial != null,
                                        label = { Text("Serial Number * (السريل نمبر)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("motormap_serial_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedBorderColor = AppColors.Border,
                                        ),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = kwText,
                                            onValueChange = { kwText = it },
                                            label = { Text("Power (kW)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        OutlinedTextField(
                                            value = voltageText,
                                            onValueChange = { voltageText = it },
                                            label = { Text("Voltage (V)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = ampsText,
                                            onValueChange = { ampsText = it },
                                            label = { Text("Current (A)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        OutlinedTextField(
                                            value = rpmText,
                                            onValueChange = { rpmText = it },
                                            label = { Text("Speed (RPM)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = frameText,
                                            onValueChange = { frameText = it },
                                            label = { Text("Frame") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        OutlinedTextField(
                                            value = makeText,
                                            onValueChange = { makeText = it },
                                            label = { Text("Make / الشركة") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                    }

                                        }
                                    }

                                    AccordionSectionCard(
                                        step = "02",
                                        title = "أرقام التاج المرتبطة والملاحظات",
                                        subtitle = if (linkedTags.isNotEmpty()) {
                                            "مرتبط بـ ${linkedTags.size} من ${MotorMapRecord.MAX_LINKED_TAGS} تاج"
                                        } else {
                                            "اضغط لربط أرقام تاج حتى ${MotorMapRecord.MAX_LINKED_TAGS} مواقع"
                                        },
                                        icon = Icons.Outlined.Search,
                                        accentColor = AppColors.Primary,
                                        badgeText = "${linkedTags.size}/${MotorMapRecord.MAX_LINKED_TAGS}",
                                        isComplete = linkedTags.isNotEmpty(),
                                        expanded = activeMotorStep == 2,
                                        onToggle = { activeMotorStep = if (activeMotorStep == 2) null else 2 },
                                        testTag = "motormap_panel_tags",
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                            OutlinedButton(
                                                onClick = { showTagAddPicker = true },
                                                enabled = linkedTags.size < MotorMapRecord.MAX_LINKED_TAGS,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("motormap_pick_tag_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                            ) {
                                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                                Spacer(Modifier.width(6.dp))
                                                Text("اختيار تاج من قاعدة البيانات (data/tags)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                                            }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = manualTagInput,
                                            onValueChange = { manualTagInput = it },
                                            label = { Text("اسم التاج فقط (Tag Name)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                addTagToMotor(manualTagInput)
                                                manualTagInput = ""
                                            },
                                            modifier = Modifier.height(50.dp),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "إضافة تاج", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    if (linkedTags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            linkedTags.forEach { t ->
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = AppColors.PrimarySoft,
                                                    border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(t, fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                                                        IconButton(
                                                            onClick = { linkedTags.remove(t) },
                                                            modifier = Modifier.size(28.dp),
                                                        ) {
                                                            Icon(Icons.Outlined.Close, contentDescription = "إزالة التاج", tint = AppColors.ErrorText, modifier = Modifier.size(15.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = notesText,
                                        onValueChange = { notesText = it },
                                        label = { Text("ملاحظات (اختياري)") },
                                        minLines = 2,
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                        }
                                    }

                                    Button(
                                        onClick = { saveMotor() },
                                        enabled = !saving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("motormap_save_button"),
                                        shape = RoundedCornerShape(13.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    ) {
                                        if (saving) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(if (editingSerial != null) Icons.Outlined.Check else Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (editingSerial != null) "تحديث بيانات المحرك" else "حفظ المحرك في الخارطة",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Motors list
                if (loading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AppColors.Primary)
                        }
                    }
                } else if (filteredMotors.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Hub,
                            title = if (lookupQuery.isBlank()) "لا توجد محركات مسجلة بعد" else "لا توجد محركات مطابقة للبحث",
                            subtitle = "سجّل بيانات المحرك (القدرة، الجهد، التيار، السرعة، الفريم، السريل نمبر) واربطه بما يصل إلى 10 أرقام تاج.",
                        )
                    }
                } else {
                    items(filteredMotors, key = { it.serialNumber }) { motor ->
                        SectionCard(
                            stripeColor = Color(0xFF7C3AED),
                            modifier = Modifier
                                .clickable { openMotorDetails(motor) }
                                .testTag("motor_card_${motor.serialNumber}"),
                        ) {
                            Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(AppColors.PrimaryDeep)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = "S/N: ${motor.serialNumber}",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.AccentGold,
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TagChip(text = "${motor.linkedTags.size}/10 Tags", color = Color(0xFF7C3AED))
                                }

                                if (motor.quickSpecSummary.isNotBlank()) {
                                    Text(
                                        text = motor.quickSpecSummary,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.TextDark,
                                    )
                                }

                                if (motor.linkedTags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        motor.linkedTags.forEach { t ->
                                            val highlight = lookupQuery.isNotBlank() && t.contains(lookupQuery.trim(), ignoreCase = true)
                                            TagChip(
                                                text = t,
                                                color = if (highlight) AppColors.Accent else AppColors.Primary,
                                            )
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "انقر لاستعراض التفاصيل وأعمال الصيانة",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        color = AppColors.Primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Row {
                                        IconButton(onClick = { startEdit(motor) }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل", tint = AppColors.Primary, modifier = Modifier.size(19.dp))
                                        }
                                        IconButton(onClick = { deleteCandidate = motor }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "حذف", tint = AppColors.ErrorText, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(10.dp)) }
            }
        }
    }

    // Tag-name-only picker sheet for searching or linking tags (from data/tags)
    if (showTagLookupPicker || showTagAddPicker) {
        val isForLookup = showTagLookupPicker
        TagNameOnlyPickerSheet(
            tags = availableTagNames,
            title = if (isForLookup) "اختر رقم تاج للبحث" else "إضافة تاج من قاعدة data/tags",
            onDismiss = {
                showTagLookupPicker = false
                showTagAddPicker = false
            },
            onSelect = { tag ->
                if (isForLookup) {
                    lookupQuery = tag
                } else {
                    addTagToMotor(tag)
                }
                showTagLookupPicker = false
                showTagAddPicker = false
            },
        )
    }

    // Motor Details Modal Bottom Sheet (shows full specs + linked tags + maintenance history)
    inspectedMotor?.let { motor ->
        ModalBottomSheet(
            onDismissRequest = { inspectedMotor = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = AppColors.Background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AppColors.PrimaryDeep,
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "S/N: ${motor.serialNumber}",
                            fontFamily = MonoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.AccentGold,
                        )
                        val specs = listOf(
                            "Power" to motor.kw.takeIf { it.isNotBlank() }?.let { "$it kW" }.orEmpty(),
                            "Voltage" to motor.voltage.takeIf { it.isNotBlank() }?.let { "${it}V" }.orEmpty(),
                            "Current" to motor.amps.takeIf { it.isNotBlank() }?.let { "${it}A" }.orEmpty(),
                            "Speed" to motor.rpm.takeIf { it.isNotBlank() }?.let { "$it RPM" }.orEmpty(),
                            "Frame" to motor.frame,
                            "Make" to motor.make,
                        ).filter { it.second.isNotBlank() }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            specs.forEach { (k, v) ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                ) {
                                    Text(k, fontFamily = MonoFontFamily, fontSize = 9.sp, color = AppColors.HeaderSub)
                                    Text(v, fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "أرقام التاج المرتبطة بهذا المحرك (${motor.linkedTags.size}):",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                if (motor.linkedTags.isEmpty()) {
                    Text("لا توجد تاجات مرتبطة بعد.", fontFamily = CairoFontFamily, fontSize = 11.5.sp, color = AppColors.TextMuted)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        motor.linkedTags.forEach { t -> TagChip(text = t, color = Color(0xFF7C3AED)) }
                    }
                }

                HorizontalDivider(color = AppColors.BorderSubtle)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "أعمال الصيانة المسجلة (${motorReports.size})",
                        fontFamily = CairoFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                    )
                }

                if (loadingReports) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.Primary)
                    }
                } else if (motorReports.isEmpty()) {
                    Text(
                        text = "لا توجد تقارير صيانة مرتبطة بهذا السريل نمبر أو بالتاجات التابعة له حتى الآن.",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.sp,
                        color = AppColors.TextMuted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(motorReports, key = { it.id }) { rep ->
                            SectionCard(stripeColor = rep.workType.color) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TagChip(text = "${rep.reportDate} #${rep.dailySeq}", color = AppColors.Primary)
                                        Spacer(Modifier.weight(1f))
                                        WorkTypeBadge(rep.workType, compact = true)
                                    }
                                    if (rep.equipmentTag.isNotBlank()) {
                                        Text("Tag: ${rep.equipmentTag}", fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = AppColors.Primary, fontWeight = FontWeight.Bold)
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(rep.workDetails)) {
                                        Text(rep.workDetails, fontSize = 12.sp, color = AppColors.TextDark, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (rep.technicians.isNotEmpty()) {
                                        Text(
                                            text = "القائمين على العمل: ${rep.technicians.joinToString(" • ") { it.name }}",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 10.5.sp,
                                            color = AppColors.TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    deleteCandidate?.let { m ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف المحرك من الخارطة؟", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold) },
            text = { Text("حذف السريل نمبر \"${m.serialNumber}\"؟ لن يتم حذف تقارير الصيانة التاريخية.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        scope.launch {
                            repository.deleteMotorMap(m.serialNumber)
                            loadMotors()
                            onDataChanged()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                ) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("إلغاء") } },
        )
    }

    pdfSheetFile?.let { file ->
        PdfActionsSheet(
            pdfFile = file,
            title = "Map of Motor (${filteredMotors.size})",
            shareMessage = "Map of Motor — ${filteredMotors.size} motors",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = { scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagNameOnlyPickerSheet(
    tags: List<String>,
    title: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(tags, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) tags else tags.filter { it.lowercase(Locale.ROOT).contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, fontFamily = CairoFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppColors.PrimaryDeep)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث عن رقم التاج...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it }) { tag ->
                    Surface(
                        onClick = { onSelect(tag) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = AppColors.SurfaceMuted,
                        border = BorderStroke(1.dp, AppColors.BorderSubtle),
                    ) {
                        Text(
                            text = tag,
                            fontFamily = MonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
