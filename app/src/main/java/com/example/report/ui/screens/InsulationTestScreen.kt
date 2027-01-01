package com.example.report.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.report.data.model.InsulationReading
import com.example.report.data.model.InsulationTestRecord
import com.example.report.data.model.ResistanceUnit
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
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.errorShake
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import androidx.compose.material.icons.outlined.PictureAsPdf
import java.io.File
import kotlinx.coroutines.launch
import java.util.Locale

private val TEST_VOLTAGES = listOf("500V", "1000V", "2500V", "5000V")

@Composable
fun InsulationTestScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    onEquipmentAdded: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var saveShakeKey by remember { mutableIntStateOf(0) }
    var activeInsStep by remember { mutableStateOf<Int?>(1) }

    var tagInput by remember { mutableStateOf("") }
    var equipmentName by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }

    var testVoltage by remember { mutableStateOf("1000V") }
    var temperatureC by remember { mutableStateOf("") }
    var testerName by remember { mutableStateOf("") }

    // Phase-to-Ground
    var ue by remember { mutableStateOf(InsulationReading()) }
    var ve by remember { mutableStateOf(InsulationReading()) }
    var we by remember { mutableStateOf(InsulationReading()) }

    // Phase-to-Phase
    var uv by remember { mutableStateOf(InsulationReading()) }
    var vw by remember { mutableStateOf(InsulationReading()) }
    var wu by remember { mutableStateOf(InsulationReading()) }

    // Continuity
    var contU1U2 by remember { mutableStateOf("") }
    var contV1V2 by remember { mutableStateOf("") }
    var contW1W2 by remember { mutableStateOf("") }
    var contStatus by remember { mutableStateOf("PASS") }

    // Bottom Notes
    var notes by remember { mutableStateOf("") }

    var tests by remember { mutableStateOf<List<InsulationTestRecord>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<InsulationTestRecord?>(null) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val matchingEquipment = remember(equipmentList, tagInput) {
        equipmentList.firstOrNull { it.tag.equals(tagInput.trim(), ignoreCase = true) }
    }

    suspend fun loadTests() {
        tests = repository.getAllInsulationTests()
    }

    LaunchedEffect(Unit) { loadTests() }

    fun resetForm() {
        ue = InsulationReading()
        ve = InsulationReading()
        we = InsulationReading()
        uv = InsulationReading()
        vw = InsulationReading()
        wu = InsulationReading()
        contU1U2 = ""
        contV1V2 = ""
        contW1W2 = ""
        contStatus = "PASS"
        notes = ""
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Insulation Test",
                subtitle = "Megger (MΩ / GΩ) • DAR • Continuity • Notes",
                showLogo = false,
                actions = {
                    TopBarExportActions(
                        enabled = tests.isNotEmpty(),
                        pdfTestTag = "insulation_export_pdf_button",
                        whatsappTestTag = "insulation_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                val file = pdfService.generateInsulationTestPdf(tests)
                                pdfSheetFile = file to "Insulation Test Report (${tests.size} tests)"
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateInsulationTestPdf(tests)
                                pdfService.sharePdfToWhatsApp(file, "Insulation Resistance Test Report — ${tests.size} test(s).")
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
                // Step 1: Equipment (DB or Manual) + Test Metadata (On-Demand Accordion)
                item {
                    AccordionSectionCard(
                        step = "01",
                        title = "المعدة وإعداد الفحص • Equipment",
                        subtitle = if (tagInput.isNotBlank()) {
                            "$tagInput • $testVoltage ${if (temperatureC.isNotBlank()) "• $temperatureC°C" else ""}".trim()
                        } else {
                            "اضغط لاختيار المعدة وجهد الفحص ($testVoltage)"
                        },
                        icon = Icons.Outlined.ElectricalServices,
                        accentColor = AppColors.Primary,
                        badgeText = testVoltage,
                        isComplete = tagInput.isNotBlank(),
                        expanded = activeInsStep == 1,
                        onToggle = { activeInsStep = if (activeInsStep == 1) null else 1 },
                        testTag = "ins_panel_equipment",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                            OutlinedTextField(
                                value = tagInput,
                                onValueChange = { q ->
                                    tagInput = q
                                    equipmentList.firstOrNull { it.tag.equals(q.trim(), ignoreCase = true) }?.let {
                                        equipmentName = it.description
                                    }
                                },
                                label = { Text("Equipment Tag *") },
                                placeholder = { Text("Select from database or enter manually") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPicker = true },
                                        modifier = Modifier.testTag("insulation_pick_equipment_button"),
                                    ) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Select equipment", tint = AppColors.Primary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("insulation_tag_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )

                            OutlinedTextField(
                                value = equipmentName,
                                onValueChange = { equipmentName = it },
                                label = { Text("Equipment Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )

                            if (tagInput.isNotBlank() && matchingEquipment == null) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            repository.upsertEquipment(
                                                EquipmentItem(
                                                    tag = tagInput.trim(),
                                                    description = equipmentName.trim().ifBlank { "Motor ${tagInput.trim()}" },
                                                ),
                                            )
                                            onEquipmentAdded()
                                            snackbarHostState.showSnackbar("Added ${tagInput.trim()} to database.")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("insulation_quick_add_equipment"),
                                    border = BorderStroke(1.dp, AppColors.Accent),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Save New Equipment to DB",
                                        color = AppColors.WarningText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            } else if (matchingEquipment != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.SuccessBg)
                                        .border(1.dp, AppColors.SuccessBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AppColors.SuccessText, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "From DB: ${matchingEquipment.tag} ${matchingEquipment.quickSpecSummary.let { if (it.isNotBlank()) "• $it" else "" }}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.SuccessText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Text(
                                "Test Voltage",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TEST_VOLTAGES.forEach { v ->
                                    val selected = v == testVoltage
                                    Surface(
                                        onClick = { testVoltage = v },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) AppColors.Primary else AppColors.SurfaceMuted,
                                        border = BorderStroke(1.dp, if (selected) AppColors.Primary else AppColors.Border),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = v,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else AppColors.TextDark,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = temperatureC,
                                    onValueChange = { temperatureC = it },
                                    label = { Text("Temp (°C)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedBorderColor = AppColors.Border,
                                    ),
                                )
                                OutlinedTextField(
                                    value = testerName,
                                    onValueChange = { testerName = it },
                                    label = { Text("Tested By") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.55f),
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
                }

                // Step 2: Phase to Ground (U-E, V-E, W-E) (On-Demand Accordion)
                item {
                    val groundCount = listOf(ue, ve, we).count { it.value.isNotBlank() }
                    AccordionSectionCard(
                        step = "02",
                        title = "العزل إلى الأرض • Phase to Ground",
                        subtitle = if (groundCount > 0) "تم إدخال $groundCount من 3 قراءات (U-E / V-E / W-E)" else "اضغط لإدخال قراءات U-E و V-E و W-E",
                        icon = Icons.Outlined.Bolt,
                        accentColor = AppColors.InfoTeal,
                        badgeText = "$groundCount/3",
                        isComplete = groundCount == 3,
                        expanded = activeInsStep == 2,
                        onToggle = { activeInsStep = if (activeInsStep == 2) null else 2 },
                        testTag = "ins_panel_ground",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Enter insulation resistance, pick MΩ or GΩ, and enter or calculate DAR per phase.",
                                fontSize = 11.sp,
                                color = AppColors.TextMuted,
                            )
                            InsulationReadingRow(label = "U – E", subtitle = "Phase U to Earth", reading = ue, onChange = { ue = it }, tagPrefix = "ue")
                            HorizontalDivider(color = AppColors.BorderSubtle)
                            InsulationReadingRow(label = "V – E", subtitle = "Phase V to Earth", reading = ve, onChange = { ve = it }, tagPrefix = "ve")
                            HorizontalDivider(color = AppColors.BorderSubtle)
                            InsulationReadingRow(label = "W – E", subtitle = "Phase W to Earth", reading = we, onChange = { we = it }, tagPrefix = "we")
                        }
                    }
                }

                // Step 3: Phase to Phase (U-V, V-W, W-U) (On-Demand Accordion)
                item {
                    val phaseCount = listOf(uv, vw, wu).count { it.value.isNotBlank() }
                    AccordionSectionCard(
                        step = "03",
                        title = "العزل بين الفازات • Phase to Phase",
                        subtitle = if (phaseCount > 0) "تم إدخال $phaseCount من 3 قراءات (U-V / V-W / W-U)" else "اضغط لإدخال قراءات U-V و V-W و W-U",
                        icon = Icons.Outlined.Bolt,
                        accentColor = AppColors.Accent,
                        badgeText = "$phaseCount/3",
                        isComplete = phaseCount == 3,
                        expanded = activeInsStep == 3,
                        onToggle = { activeInsStep = if (activeInsStep == 3) null else 3 },
                        testTag = "ins_panel_phase",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            InsulationReadingRow(label = "U – V", subtitle = "Phase U to Phase V", reading = uv, onChange = { uv = it }, tagPrefix = "uv")
                            HorizontalDivider(color = AppColors.BorderSubtle)
                            InsulationReadingRow(label = "V – W", subtitle = "Phase V to Phase W", reading = vw, onChange = { vw = it }, tagPrefix = "vw")
                            HorizontalDivider(color = AppColors.BorderSubtle)
                            InsulationReadingRow(label = "W – U", subtitle = "Phase W to Phase U", reading = wu, onChange = { wu = it }, tagPrefix = "wu")
                        }
                    }
                }

                // Step 4: Continuity / Winding Resistance (On-Demand Accordion)
                item {
                    val contCount = listOf(contU1U2, contV1V2, contW1W2).count { it.isNotBlank() }
                    AccordionSectionCard(
                        step = "04",
                        title = "استمرارية الملفات • Continuity (Ω)",
                        subtitle = "$contStatus • $contCount/3 قراءات مقاومة ملفات",
                        icon = Icons.Outlined.Straighten,
                        accentColor = AppColors.InfoBlue,
                        badgeText = contStatus,
                        isComplete = contCount == 3,
                        expanded = activeInsStep == 4,
                        onToggle = { activeInsStep = if (activeInsStep == 4) null else 4 },
                        testTag = "ins_panel_continuity",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = contU1U2,
                                    onValueChange = { contU1U2 = it },
                                    label = { Text("U1–U2") },
                                    suffix = { Text("Ω", fontFamily = MonoFontFamily, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("cont_u_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedBorderColor = AppColors.Border,
                                    ),
                                )
                                OutlinedTextField(
                                    value = contV1V2,
                                    onValueChange = { contV1V2 = it },
                                    label = { Text("V1–V2") },
                                    suffix = { Text("Ω", fontFamily = MonoFontFamily, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("cont_v_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedBorderColor = AppColors.Border,
                                    ),
                                )
                                OutlinedTextField(
                                    value = contW1W2,
                                    onValueChange = { contW1W2 = it },
                                    label = { Text("W1–W2") },
                                    suffix = { Text("Ω", fontFamily = MonoFontFamily, fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("cont_w_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedBorderColor = AppColors.Border,
                                    ),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val passSelected = contStatus == "PASS"
                                Surface(
                                    onClick = { contStatus = "PASS" },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("cont_pass_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (passSelected) AppColors.SuccessText else AppColors.SurfaceMuted,
                                    border = BorderStroke(1.dp, if (passSelected) AppColors.SuccessText else AppColors.Border),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = if (passSelected) Color.White else AppColors.SuccessText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "PASS",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = if (passSelected) Color.White else AppColors.SuccessText,
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { contStatus = "FAIL" },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("cont_fail_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (!passSelected) AppColors.ErrorText else AppColors.SurfaceMuted,
                                    border = BorderStroke(1.dp, if (!passSelected) AppColors.ErrorText else AppColors.Border),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (!passSelected) Color.White else AppColors.ErrorText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "FAIL",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = if (!passSelected) Color.White else AppColors.ErrorText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 5: Bottom Notes (On-Demand Accordion)
                item {
                    AccordionSectionCard(
                        step = "05",
                        title = "ملاحظات الفحص • Test Notes",
                        subtitle = if (notes.isNotBlank()) "تمت إضافة ملاحظات (${notes.length} حرف)" else "اختياري — الرطوبة أو حالة العزل أو التوصيات",
                        icon = Icons.Outlined.Notes,
                        accentColor = AppColors.PrimaryLight,
                        isComplete = notes.isNotBlank(),
                        expanded = activeInsStep == 5,
                        onToggle = { activeInsStep = if (activeInsStep == 5) null else 5 },
                        testTag = "ins_panel_notes",
                    ) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("ملاحظات / توصيات") },
                            placeholder = { Text("Record moisture, insulation condition, or recommendations...") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("insulation_notes_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = AppColors.SurfaceMuted,
                                unfocusedContainerColor = AppColors.SurfaceMuted,
                                unfocusedBorderColor = AppColors.Border,
                            ),
                        )
                    }
                }

                // Primary Save Button (Always Accessible)
                item {
                    Button(
                        onClick = {
                            val tag = tagInput.trim()
                            if (tag.isEmpty()) {
                                saveShakeKey++
                                activeInsStep = 1
                                FeedbackHelper.playErrorSoundAndHaptic(context)
                                scope.launch { snackbarHostState.showSnackbar("الرجاء اختيار أو إدخال رقم تاج المعدة.") }
                                return@Button
                            }
                            scope.launch {
                                repository.saveInsulationTest(
                                    InsulationTestRecord(
                                        equipmentTag = tag,
                                        equipmentName = equipmentName.trim().ifBlank { matchingEquipment?.description.orEmpty() },
                                        testDate = MaintenanceRepository.todayKey(),
                                        testVoltage = testVoltage,
                                        temperatureC = temperatureC.trim(),
                                        testerName = testerName.trim(),
                                        ue = ue,
                                        ve = ve,
                                        we = we,
                                        uv = uv,
                                        vw = vw,
                                        wu = wu,
                                        contU1U2 = contU1U2.trim(),
                                        contV1V2 = contV1V2.trim(),
                                        contW1W2 = contW1W2.trim(),
                                        contStatus = contStatus,
                                        notes = notes.trim(),
                                    ),
                                )
                                resetForm()
                                activeInsStep = null
                                loadTests()
                                FeedbackHelper.playSuccessChime()
                                snackbarHostState.showSnackbar("تم حفظ تقرير فحص العزل لـ $tag.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .errorShake(saveShakeKey)
                            .testTag("save_insulation_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("حفظ ورقة الفحص • Save Test Sheet", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                // Saved Tests History
                item {
                    Text(
                        text = "Saved Tests (${tests.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = AppColors.TextDark,
                    )
                }

                if (tests.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.ElectricalServices,
                            title = "No insulation tests saved",
                            subtitle = "Select or add equipment, enter IR readings (MΩ / GΩ), DAR ratios, continuity, and notes.",
                            showIllustration = false,
                        )
                    }
                } else {
                    items(tests, key = { it.id }) { rec ->
                        InsulationHistoryCard(
                            record = rec,
                            onExport = {
                                scope.launch {
                                    val file = pdfService.generateInsulationTestPdf(
                                        listOf(rec),
                                        title = "Insulation Test — ${rec.equipmentTag}",
                                    )
                                    pdfSheetFile = file to "Insulation Test (${rec.equipmentTag} • ${rec.testVoltage})"
                                }
                            },
                            onDelete = { pendingDelete = rec },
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
            onDismiss = { showPicker = false },
            onSelect = { eq ->
                tagInput = eq.tag
                equipmentName = eq.description
                showPicker = false
            },
        )
    }

    pendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Insulation Test?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete test record for ${rec.equipmentTag} on ${rec.testDate}?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            repository.deleteInsulationTest(rec.id)
                            loadTests()
                            snackbarHostState.showSnackbar("Test record deleted.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }

    pdfSheetFile?.let { (file, msg) ->
        PdfActionsSheet(
            pdfFile = file,
            title = "Insulation Test PDF",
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
private fun InsulationReadingRow(
    label: String,
    subtitle: String,
    reading: InsulationReading,
    onChange: (InsulationReading) -> Unit,
    tagPrefix: String,
) {
    var showDarCalc by remember { mutableStateOf(false) }
    var r30Text by remember { mutableStateOf("") }
    var r60Text by remember { mutableStateOf("") }
    val darInfo = reading.darStatus()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.PrimarySoft)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    label,
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Primary,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(subtitle, fontSize = 11.5.sp, color = AppColors.TextMuted, modifier = Modifier.weight(1f))
            if (darInfo != null) {
                Text(
                    text = "DAR: ${darInfo.first}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = darInfo.second,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(darInfo.second.copy(alpha = 0.12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            IconButton(
                onClick = { showDarCalc = !showDarCalc },
                modifier = Modifier.testTag("dar_calc_toggle_$tagPrefix"),
            ) {
                Icon(
                    Icons.Outlined.Calculate,
                    contentDescription = "DAR calculator (R60/R30)",
                    tint = if (showDarCalc) AppColors.Accent else AppColors.TextMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = reading.value,
                onValueChange = { onChange(reading.copy(value = it)) },
                label = { Text("Resistance") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1.3f)
                    .testTag("ins_${tagPrefix}_value"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.SurfaceMuted,
                    unfocusedContainerColor = AppColors.SurfaceMuted,
                    unfocusedBorderColor = AppColors.Border,
                ),
            )

            // MΩ / GΩ Toggle
            Surface(
                modifier = Modifier
                    .height(54.dp)
                    .clip(RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.SurfaceMuted,
                border = BorderStroke(1.dp, AppColors.Border),
            ) {
                Row(modifier = Modifier.padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    ResistanceUnit.entries.forEach { u ->
                        val active = reading.unit == u
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) AppColors.Primary else Color.Transparent)
                                .clickable { onChange(reading.copy(unit = u)) }
                                .padding(horizontal = 10.dp)
                                .testTag("ins_${tagPrefix}_unit_${u.name.lowercase(Locale.ROOT)}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = u.symbol,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else AppColors.TextSecondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reading.dar,
                onValueChange = { onChange(reading.copy(dar = it)) },
                label = { Text("DAR") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("ins_${tagPrefix}_dar"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppColors.SurfaceMuted,
                    unfocusedContainerColor = AppColors.SurfaceMuted,
                    unfocusedBorderColor = darInfo?.second?.copy(alpha = 0.65f) ?: AppColors.Border,
                ),
            )
        }

        AnimatedVisibility(visible = showDarCalc) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.AccentSoft.copy(alpha = 0.55f))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = r30Text,
                    onValueChange = { v ->
                        r30Text = v
                        val r30 = v.toDoubleOrNull()
                        val r60 = r60Text.toDoubleOrNull()
                        if (r30 != null && r30 > 0 && r60 != null) {
                            onChange(reading.copy(dar = String.format(Locale.US, "%.2f", r60 / r30)))
                        }
                    },
                    label = { Text("R30s") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                )
                OutlinedTextField(
                    value = r60Text,
                    onValueChange = { v ->
                        r60Text = v
                        val r30 = r30Text.toDoubleOrNull()
                        val r60 = v.toDoubleOrNull()
                        if (r30 != null && r30 > 0 && r60 != null) {
                            onChange(reading.copy(dar = String.format(Locale.US, "%.2f", r60 / r30)))
                        }
                    },
                    label = { Text("R60s") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                )
                Text(
                    "R60÷R30",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.WarningText,
                )
            }
        }
    }
}

@Composable
private fun InsulationHistoryCard(
    record: InsulationTestRecord,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val isPass = record.contStatus.equals("PASS", ignoreCase = true)
    SectionCard(stripeColor = if (isPass) AppColors.SuccessText else AppColors.ErrorText) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(text = record.equipmentTag)
                Spacer(Modifier.width(6.dp))
                TagChip(text = record.testVoltage, color = AppColors.Accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = record.contStatus,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPass) AppColors.SuccessText else AppColors.ErrorText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPass) AppColors.SuccessBg else AppColors.ErrorBg)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onExport) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export PDF", tint = AppColors.Primary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete test", tint = AppColors.TextMuted, modifier = Modifier.size(19.dp))
                }
            }
            if (record.equipmentName.isNotBlank()) {
                Text(
                    record.equipmentName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = AppColors.TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Ground summary row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                MiniReadingChip("U–E", record.ue, Modifier.weight(1f))
                MiniReadingChip("V–E", record.ve, Modifier.weight(1f))
                MiniReadingChip("W–E", record.we, Modifier.weight(1f))
            }
            // Phase-to-Phase summary row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                MiniReadingChip("U–V", record.uv, Modifier.weight(1f))
                MiniReadingChip("V–W", record.vw, Modifier.weight(1f))
                MiniReadingChip("W–U", record.wu, Modifier.weight(1f))
            }
            if (record.contU1U2.isNotBlank() || record.contV1V2.isNotBlank() || record.contW1W2.isNotBlank()) {
                Text(
                    text = "Continuity (Ω):  U1-U2: ${record.contU1U2.ifBlank { "-" }}  |  V1-V2: ${record.contV1V2.ifBlank { "-" }}  |  W1-W2: ${record.contW1W2.ifBlank { "-" }}",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    color = AppColors.TextSecondary,
                )
            }
            if (record.notes.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.SurfaceMuted)
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Notes: ${record.notes}",
                        fontSize = 11.5.sp,
                        color = AppColors.TextSecondary,
                    )
                }
            }
            Text(
                text = listOfNotNull(
                    record.testDate,
                    record.temperatureC.takeIf { it.isNotBlank() }?.let { "${it}°C" },
                    record.testerName.takeIf { it.isNotBlank() },
                ).joinToString(" • "),
                fontFamily = MonoFontFamily,
                fontSize = 9.5.sp,
                color = AppColors.TextMuted,
            )
        }
    }
}

@Composable
private fun MiniReadingChip(label: String, r: InsulationReading, modifier: Modifier = Modifier) {
    val darCol = r.darStatus()?.second ?: AppColors.Primary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(AppColors.SurfaceMuted)
            .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Text(label, fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMuted)
        Text(
            text = if (r.value.isNotBlank()) "${r.value} ${r.unit.symbol}" else "-",
            fontFamily = MonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextDark,
            maxLines = 1,
        )
        if (r.dar.isNotBlank()) {
            Text(
                text = "DAR ${r.dar}",
                fontFamily = MonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = darCol,
                maxLines = 1,
            )
        }
    }
}
