package com.example.report.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.ThermalInspection
import com.example.report.data.model.ThermalStatus
import com.example.report.data.model.ThermalTargetType
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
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
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThermalImagingScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    onDataChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var records by remember { mutableStateOf<List<ThermalInspection>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var formExpanded by remember { mutableStateOf(false) }
    var activeThermalStep by remember { mutableStateOf<Int?>(1) }

    var editingId by remember { mutableStateOf<Long?>(null) }
    var inspectionDate by remember { mutableStateOf(MaintenanceRepository.todayKey()) }
    var equipmentTag by remember { mutableStateOf("") }
    var equipmentName by remember { mutableStateOf("") }
    var locationText by remember { mutableStateOf("") }
    var powerText by remember { mutableStateOf("") }
    var targetType by remember { mutableStateOf(ThermalTargetType.MOTOR) }
    var status by remember { mutableStateOf(ThermalStatus.NORMAL) }
    var maxTempText by remember { mutableStateOf("") }
    var ambientTempText by remember { mutableStateOf("") }
    var engineerName by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    val photoPaths = remember { mutableStateListOf<String>() }

    var pendingCameraPath by remember { mutableStateOf<String?>(null) }
    var showEquipmentPicker by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ThermalInspection?>(null) }
    var pdfSheetFile by remember { mutableStateOf<File?>(null) }
    var pdfSheetTitle by remember { mutableStateOf("Thermal Imaging Report") }

    suspend fun loadRecords() {
        loading = true
        records = repository.getAllThermalInspections()
        loading = false
    }

    LaunchedEffect(Unit) { loadRecords() }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingCameraPath
        if (success && !path.isNullOrBlank() && File(path).exists()) {
            photoPaths.add(path)
        } else if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
        pendingCameraPath = null
    }

    fun launchCameraCapture() {
        val dir = File(context.filesDir, "thermal_photos").apply { mkdirs() }
        val file = File(dir, "thermal_${System.currentTimeMillis()}.jpg")
        pendingCameraPath = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.maintfileprovider", file)
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("تم رفض إذن الكاميرا — يمكنك اختيار الصور من المعرض.")
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8),
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val copied = copyThermalPhotos(context, uris)
                photoPaths.addAll(copied)
            }
        }
    }

    fun clearForm() {
        editingId = null
        inspectionDate = MaintenanceRepository.todayKey()
        equipmentTag = ""
        equipmentName = ""
        locationText = ""
        powerText = ""
        targetType = ThermalTargetType.MOTOR
        status = ThermalStatus.NORMAL
        maxTempText = ""
        ambientTempText = ""
        notesText = ""
        photoPaths.clear()
    }

    fun startEdit(item: ThermalInspection) {
        editingId = item.id
        inspectionDate = item.inspectionDate
        equipmentTag = item.equipmentTag
        equipmentName = item.equipmentName
        locationText = item.location
        powerText = item.powerRating
        targetType = item.targetType
        status = item.status
        maxTempText = item.maxTempC
        ambientTempText = item.ambientTempC
        engineerName = item.engineerName
        notesText = item.notes
        photoPaths.clear()
        photoPaths.addAll(item.photoPaths)
        formExpanded = true
        activeThermalStep = 1
    }

    fun openDatePicker() {
        val parts = inspectionDate.split("-")
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                inspectionDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            },
            y, m, d,
        ).show()
    }

    fun saveInspection() {
        val name = equipmentName.trim()
        if (name.isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("الرجاء إدخال اسم المعدة أو اختيارها من قاعدة البيانات.") }
            return
        }
        if (engineerName.trim().isEmpty()) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("الرجاء إدخال اسم المهندس المختص.") }
            return
        }

        saving = true
        scope.launch {
            try {
                repository.saveThermalInspection(
                    ThermalInspection(
                        id = editingId ?: 0L,
                        inspectionDate = inspectionDate,
                        equipmentTag = equipmentTag.trim(),
                        equipmentName = name,
                        location = locationText.trim(),
                        powerRating = powerText.trim(),
                        targetType = targetType,
                        maxTempC = maxTempText.trim(),
                        ambientTempC = ambientTempText.trim(),
                        status = status,
                        engineerName = engineerName.trim(),
                        photoPaths = photoPaths.toList(),
                        notes = notesText.trim(),
                    ),
                )
                loadRecords()
                onDataChanged()
                val wasEdit = editingId != null
                clearForm()
                FeedbackHelper.playSuccessChime()
                snackbarHostState.showSnackbar(
                    if (wasEdit) "تم تحديث فحص التصوير الحراري." else "تم حفظ فحص التصوير الحراري بنجاح.",
                )
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("فشل الحفظ: ${e.message}")
            } finally {
                saving = false
            }
        }
    }

    fun exportAllPdf(directWhatsApp: Boolean) {
        scope.launch {
            val file = pdfService.generateThermalReportPdf(records)
            if (directWhatsApp) {
                pdfService.sharePdfToWhatsApp(file, "تقرير التصوير الحراري — ${records.size} فحص.")
            } else {
                pdfSheetTitle = "Thermal Imaging Report (${records.size})"
                pdfSheetFile = file
            }
        }
    }

    val alertCount = remember(records) { records.count { it.status != ThermalStatus.NORMAL } }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "التصوير الحراري • Thermal",
                subtitle = "توثيق حالة المحركات والفيدرات والدرايف بالصور",
                actions = {
                    TopBarExportActions(
                        enabled = records.isNotEmpty(),
                        pdfTestTag = "thermal_export_pdf_button",
                        whatsappTestTag = "thermal_share_whatsapp_button",
                        onExportPdf = { exportAllPdf(false) },
                        onShareWhatsApp = { exportAllPdf(true) },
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
                        StatTile("إجمالي الفحوصات", "${records.size}", Modifier.weight(1f), Icons.Outlined.Thermostat, AppColors.Primary)
                        StatTile(
                            "تنبيهات الحرارة",
                            "$alertCount",
                            Modifier.weight(1f),
                            Icons.Outlined.WarningAmber,
                            if (alertCount > 0) AppColors.ErrorText else AppColors.WhatsApp,
                        )
                    }
                }

                // Add / Edit Thermal Inspection Form
                item {
                    SectionCard(
                        stripeColor = if (editingId != null) AppColors.AccentBright else Color(0xFFEA580C),
                    ) {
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
                                        .background(Color(0xFFEA580C).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.Thermostat, contentDescription = null, tint = Color(0xFFEA580C), modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (editingId != null) "تعديل فحص حراري" else "تسجيل فحص تصوير حراري جديد",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.PrimaryDeep,
                                    )
                                    Text(
                                        text = "اختر معدة من القاعدة أو أدخل اسمها وموقعها وقدرتها",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 11.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                if (editingId != null) {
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
                                        title = "بيانات المعدة والحرارة",
                                        subtitle = if (equipmentName.isNotBlank()) {
                                            "$equipmentName • ${status.labelAr}${if (maxTempText.isNotBlank()) " • $maxTempText°C" else ""}"
                                        } else {
                                            "اضغط لاختيار معدة من القاعدة أو إدخال بياناتها"
                                        },
                                        icon = Icons.Outlined.PrecisionManufacturing,
                                        accentColor = status.color,
                                        badgeText = targetType.labelAr,
                                        isComplete = equipmentName.isNotBlank() && engineerName.isNotBlank(),
                                        expanded = activeThermalStep == 1,
                                        onToggle = { activeThermalStep = if (activeThermalStep == 1) null else 1 },
                                        testTag = "thermal_panel_equipment",
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = { showEquipmentPicker = true },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("thermal_pick_equipment_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.35f)),
                                            ) {
                                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                                Spacer(Modifier.width(6.dp))
                                                Text("استيراد بيانات المعدة من القاعدة", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                                            }

                                    // Target type chips
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ThermalTargetType.entries.forEach { t ->
                                            FilterChip(
                                                selected = targetType == t,
                                                onClick = { targetType = t },
                                                label = {
                                                    Text("${t.labelAr} • ${t.labelEn}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = t.color.copy(alpha = 0.16f),
                                                    selectedLabelColor = t.color,
                                                ),
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = equipmentName,
                                        onValueChange = { equipmentName = it },
                                        label = { Text("اسم المعدة * (Equipment Name)") },
                                        placeholder = { Text("مثال: Motor 1111AF1.M01 أو Feeder Panel...") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("thermal_equipment_name_input"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedContainerColor = AppColors.SurfaceMuted,
                                            unfocusedBorderColor = AppColors.Border,
                                        ),
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = locationText,
                                            onValueChange = { locationText = it },
                                            label = { Text("موقع المعدة (Location)") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("thermal_location_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedBorderColor = AppColors.Border,
                                            ),
                                        )
                                        OutlinedTextField(
                                            value = powerText,
                                            onValueChange = { powerText = it },
                                            label = { Text("القدرة (kW / Power)") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("thermal_power_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedBorderColor = AppColors.Border,
                                            ),
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = maxTempText,
                                            onValueChange = { maxTempText = it },
                                            label = { Text("أعلى حرارة °C") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedBorderColor = AppColors.Border,
                                            ),
                                        )
                                        OutlinedTextField(
                                            value = ambientTempText,
                                            onValueChange = { ambientTempText = it },
                                            label = { Text("حرارة المحيط °C") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedBorderColor = AppColors.Border,
                                            ),
                                        )
                                    }

                                    // Status Chips
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ThermalStatus.entries.forEach { st ->
                                            val sel = status == st
                                            Surface(
                                                onClick = { status = st },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp),
                                                shape = RoundedCornerShape(11.dp),
                                                color = if (sel) st.color.copy(alpha = 0.16f) else AppColors.SurfaceMuted,
                                                border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) st.color else AppColors.Border),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = st.labelAr,
                                                        fontFamily = CairoFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (sel) st.color else AppColors.TextSecondary,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = engineerName,
                                            onValueChange = { engineerName = it },
                                            label = { Text("اسم المهندس المختص *") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(6f)
                                                .testTag("thermal_engineer_input"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                                unfocusedBorderColor = AppColors.Border,
                                            ),
                                        )
                                        OutlinedTextField(
                                            value = inspectionDate,
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("التاريخ") },
                                            trailingIcon = {
                                                IconButton(onClick = { openDatePicker() }) {
                                                    Icon(Icons.Outlined.CalendarToday, contentDescription = "اختر التاريخ", tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                                                }
                                            },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(4f)
                                                .clickable { openDatePicker() },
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

                                    // Thermal Photos Capture & Gallery Picker (On-Demand Accordion)
                                    AccordionSectionCard(
                                        step = "02",
                                        title = "صور التصوير الحراري والملاحظات",
                                        subtitle = if (photoPaths.isNotEmpty() || notesText.isNotBlank()) {
                                            "${photoPaths.size} صورة${if (notesText.isNotBlank()) " • توجد ملاحظات" else ""}"
                                        } else {
                                            "اضغط لالتقاط صورة بالكاميرا أو اختيار من المعرض"
                                        },
                                        icon = Icons.Outlined.AddAPhoto,
                                        accentColor = Color(0xFFEA580C),
                                        badgeText = if (photoPaths.isNotEmpty()) "${photoPaths.size}" else null,
                                        isComplete = photoPaths.isNotEmpty(),
                                        expanded = activeThermalStep == 2,
                                        onToggle = { activeThermalStep = if (activeThermalStep == 2) null else 2 },
                                        testTag = "thermal_panel_photos",
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val hasPerm = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA,
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (hasPerm) launchCameraCapture() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("thermal_camera_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                        ) {
                                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("كاميرا الجوال", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                galleryLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("thermal_gallery_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, AppColors.Primary),
                                        ) {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                            Spacer(Modifier.width(6.dp))
                                            Text("من المعرض", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AppColors.Primary)
                                        }
                                    }

                                    if (photoPaths.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            photoPaths.forEachIndexed { idx, path ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(92.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(1.dp, AppColors.Border, RoundedCornerShape(12.dp)),
                                                ) {
                                                    AsyncImage(
                                                        model = File(path),
                                                        contentDescription = "صورة حرارية ${idx + 1}",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(24.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.65f))
                                                            .clickable { photoPaths.removeAt(idx) },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Outlined.Close, contentDescription = "حذف الصورة", tint = Color.White, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(notesText)) {
                                        OutlinedTextField(
                                            value = notesText,
                                            onValueChange = { notesText = it },
                                            label = { Text("ملاحظات التوصية / Findings (اختياري)") },
                                            minLines = 2,
                                            maxLines = 4,
                                            modifier = Modifier.fillMaxWidth(),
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

                                    Button(
                                        onClick = { saveInspection() },
                                        enabled = !saving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("thermal_save_button"),
                                        shape = RoundedCornerShape(13.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                                    ) {
                                        if (saving) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(if (editingId != null) Icons.Outlined.Check else Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (editingId != null) "تحديث الفحص الحراري" else "حفظ تقرير التصوير الحراري",
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Records List
                if (loading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AppColors.Primary)
                        }
                    }
                } else if (records.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Thermostat,
                            title = "لا توجد فحوصات تصوير حراري بعد",
                            subtitle = "استخدم النموذج أعلاه لتوثيق حالة المحركات أو الفيدرات أو الدرايف مع الصور وتصديرها كملف PDF احترافي.",
                        )
                    }
                } else {
                    items(records, key = { it.id }) { item ->
                        ThermalRecordCard(
                            item = item,
                            onEdit = { startEdit(item) },
                            onDelete = { deleteCandidate = item },
                            onExportPdf = {
                                scope.launch {
                                    val file = pdfService.generateThermalReportPdf(
                                        listOf(item),
                                        titleOverride = "Thermal Inspection — ${item.equipmentName}",
                                    )
                                    pdfSheetTitle = "Thermal: ${item.equipmentName}"
                                    pdfSheetFile = file
                                }
                            },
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
                equipmentTag = eq.tag
                equipmentName = eq.description.ifBlank { eq.tag }
                powerText = eq.kw.takeIf { it.isNotBlank() }?.let { "$it kW" }.orEmpty()
                showEquipmentPicker = false
            },
        )
    }

    deleteCandidate?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف فحص التصوير الحراري؟", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold) },
            text = { Text("حذف سجل \"${item.equipmentName}\" بتاريخ ${item.inspectionDate}؟") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        scope.launch {
                            repository.deleteThermalInspection(item.id)
                            loadRecords()
                            onDataChanged()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("إلغاء") }
            },
        )
    }

    pdfSheetFile?.let { file ->
        PdfActionsSheet(
            pdfFile = file,
            title = pdfSheetTitle,
            shareMessage = "تقرير التصوير الحراري — $pdfSheetTitle",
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
private fun ThermalRecordCard(
    item: ThermalInspection,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit,
) {
    SectionCard(stripeColor = item.status.color) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TagChip(text = item.targetType.labelAr, color = item.targetType.color)
                        if (item.equipmentTag.isNotBlank()) {
                            TagChip(text = item.equipmentTag, color = AppColors.Primary)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.equipmentName,
                        fontFamily = CairoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                    )
                    Text(
                        text = buildString {
                            if (item.location.isNotBlank()) append("الموقع: ${item.location}")
                            if (item.powerRating.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("القدرة: ${item.powerRating}")
                            }
                        }.ifBlank { item.inspectionDate },
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        color = AppColors.TextSecondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.status.color.copy(alpha = 0.14f))
                        .border(1.dp, item.status.color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = item.status.labelAr,
                        fontFamily = CairoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = item.status.color,
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("التاريخ: ${item.inspectionDate}", fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = AppColors.TextMuted)
                if (item.engineerName.isNotBlank()) {
                    Text("المهندس: ${item.engineerName}", fontFamily = CairoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppColors.Primary)
                }
                if (item.maxTempC.isNotBlank()) {
                    Text("Max: ${item.maxTempC} °C", fontFamily = MonoFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                }
            }

            if (item.photoPaths.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item.photoPaths.forEachIndexed { idx, p ->
                        AsyncImage(
                            model = File(p),
                            contentDescription = "صورة حرارية ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }

            if (item.notes.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(item.notes)) {
                    Text(
                        text = item.notes,
                        fontSize = 12.sp,
                        color = AppColors.TextDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(AppColors.SurfaceMuted)
                            .padding(9.dp),
                    )
                }
            }

            HorizontalDivider(color = AppColors.BorderSubtle)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onExportPdf, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Primary)
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary)
                }
                TextButton(onClick = onEdit, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تعديل", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = AppColors.ErrorText), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("حذف", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private suspend fun copyThermalPhotos(context: Context, uris: List<Uri>): List<String> =
    withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "thermal_photos").apply { mkdirs() }
        val result = mutableListOf<String>()
        uris.forEachIndexed { idx, uri ->
            try {
                val target = File(dir, "thermal_${System.currentTimeMillis()}_$idx.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                if (target.exists() && target.length() > 0) result.add(target.absolutePath)
            } catch (_: Exception) {
                // Skip unreadable image
            }
        }
        result
    }
