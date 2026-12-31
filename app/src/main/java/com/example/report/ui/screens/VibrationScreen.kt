package com.example.report.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.report.data.model.IsoMachineGroup
import com.example.report.data.model.VibrationRecord
import com.example.report.data.model.VibrationThresholds
import com.example.report.data.model.VibrationZone
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.CircularGauge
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
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import androidx.compose.material.icons.outlined.PictureAsPdf
import java.io.File
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun VibrationScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    onDataChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var saveShakeKey by remember { mutableIntStateOf(0) }

    var tagInput by remember { mutableStateOf("") }
    var equipmentName by remember { mutableStateOf("") }
    var selectedEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    var machineGroup by remember { mutableStateOf(IsoMachineGroup.GROUP_2) }
    var isFlexible by remember { mutableStateOf(false) }

    // 3-Axis Velocity (mm/s RMS): Vertical / Horizontal / Axial for DE & NDE
    var velDeVText by remember { mutableStateOf("") }
    var velDeHText by remember { mutableStateOf("") }
    var velDeAText by remember { mutableStateOf("") }
    var velNdeVText by remember { mutableStateOf("") }
    var velNdeHText by remember { mutableStateOf("") }
    var velNdeAText by remember { mutableStateOf("") }

    // 3-Axis Acceleration (g RMS): Vertical / Horizontal / Axial for DE & NDE
    var accDeVText by remember { mutableStateOf("") }
    var accDeHText by remember { mutableStateOf("") }
    var accDeAText by remember { mutableStateOf("") }
    var accNdeVText by remember { mutableStateOf("") }
    var accNdeHText by remember { mutableStateOf("") }
    var accNdeAText by remember { mutableStateOf("") }

    var dispText by remember { mutableStateOf("") }
    var tempText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    var history by remember { mutableStateOf<List<VibrationRecord>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<VibrationRecord?>(null) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    suspend fun loadHistory() {
        history = repository.getAllVibrationRecords()
    }

    LaunchedEffect(Unit) { loadHistory() }

    fun applyEquipment(eq: EquipmentItem) {
        selectedEquipment = eq
        tagInput = eq.tag
        equipmentName = eq.description
        val kw = eq.kw.replace(",", ".").filter { it.isDigit() || it == '.' }.toDoubleOrNull()
        if (kw != null) {
            machineGroup = if (kw > 300.0) IsoMachineGroup.GROUP_1 else IsoMachineGroup.GROUP_2
        }
    }

    // Live parsed values & ISO 20816-3 zone evaluations (DE & NDE: V / H / A)
    fun parseVal(raw: String): Double? = raw.trim().replace(",", ".").toDoubleOrNull()

    val velDeV = parseVal(velDeVText)
    val velDeH = parseVal(velDeHText)
    val velDeA = parseVal(velDeAText)
    val velNdeV = parseVal(velNdeVText)
    val velNdeH = parseVal(velNdeHText)
    val velNdeA = parseVal(velNdeAText)

    val accDeV = parseVal(accDeVText)
    val accDeH = parseVal(accDeHText)
    val accDeA = parseVal(accDeAText)
    val accNdeV = parseVal(accNdeVText)
    val accNdeH = parseVal(accNdeHText)
    val accNdeA = parseVal(accNdeAText)

    val disp = parseVal(dispText)

    val maxVelDe = listOfNotNull(velDeV, velDeH, velDeA).maxOrNull()
    val maxVelNde = listOfNotNull(velNdeV, velNdeH, velNdeA).maxOrNull()
    val maxVel = listOfNotNull(maxVelDe, maxVelNde).maxOrNull()

    val maxAccDe = listOfNotNull(accDeV, accDeH, accDeA).maxOrNull()
    val maxAccNde = listOfNotNull(accNdeV, accNdeH, accNdeA).maxOrNull()
    val maxAcc = listOfNotNull(maxAccDe, maxAccNde).maxOrNull()

    val velZone = maxVel?.let { machineGroup.evaluateVelocity(it, isFlexible) }
    val accZone = maxAcc?.let { VibrationThresholds.evaluateAccelerationG(it) }
    val dispZone = disp?.let { VibrationThresholds.evaluateDisplacement(it) }

    val hasAnyReading = maxVel != null || maxAcc != null || disp != null
    val overallZone = if (hasAnyReading) {
        VibrationThresholds.worstZone(
            velZone ?: VibrationZone.NORMAL,
            accZone ?: VibrationZone.NORMAL,
            dispZone ?: VibrationZone.NORMAL,
        )
    } else {
        VibrationZone.NORMAL
    }

    val bannerColor by animateColorAsState(
        targetValue = if (hasAnyReading) overallZone.color else AppColors.Primary,
        animationSpec = tween(280),
        label = "vib_banner_color",
    )

    val normalVelMax = machineGroup.normalMax(isFlexible)
    val warnVelMax = machineGroup.warningMax(isFlexible)

    val normalCount = remember(history) { history.count { it.overallZone == VibrationZone.NORMAL } }
    val warningCount = remember(history) { history.count { it.overallZone == VibrationZone.WARNING } }
    val dangerCount = remember(history) { history.count { it.overallZone == VibrationZone.DANGER } }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Vibration Analysis",
                subtitle = "ISO 10816-3 / ISO 20816-3 Severity Monitor",
                showLogo = false,
                actions = {
                    TopBarExportActions(
                        enabled = history.isNotEmpty(),
                        pdfTestTag = "vibration_export_pdf_button",
                        whatsappTestTag = "vibration_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                val file = pdfService.generateVibrationReportPdf(history)
                                pdfSheetFile = file to "Vibration Analysis Report (${history.size} logs)"
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateVibrationReportPdf(history)
                                pdfService.sharePdfToWhatsApp(file, "Vibration Analysis Report (ISO 20816-3) — ${history.size} readings.")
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
                // Live Overall Status Banner
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = bannerColor.copy(alpha = if (hasAnyReading) 0.12f else 0.08f),
                        border = BorderStroke(1.5.dp, bannerColor.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(bannerColor),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = when {
                                            !hasAnyReading -> Icons.Outlined.GraphicEq
                                            overallZone == VibrationZone.NORMAL -> Icons.Outlined.CheckCircle
                                            overallZone == VibrationZone.WARNING -> Icons.Outlined.WarningAmber
                                            else -> Icons.Outlined.ErrorOutline
                                        },
                                        contentDescription = "Overall vibration zone",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (hasAnyReading) overallZone.labelEn else "Enter Vibration Readings",
                                        fontFamily = DisplayFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = bannerColor,
                                    )
                                    Text(
                                        text = if (hasAnyReading) {
                                            overallZone.descriptionEn
                                        } else {
                                            "Real-time Green / Yellow / Red evaluation for Velocity, Acceleration & Displacement."
                                        },
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextSecondary,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                val velColor = velZone?.color ?: AppColors.TextMuted
                                val accColor = accZone?.color ?: AppColors.TextMuted
                                val dispColor = dispZone?.color ?: AppColors.TextMuted

                                CircularGauge(
                                    progress = maxVel?.let { (it / (warnVelMax * 1.4)).toFloat() } ?: 0f,
                                    label = "Velocity\n(mm/s)",
                                    centerText = maxVel?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                                    color = velColor,
                                    centerTextColor = velColor,
                                    ringSize = 72.dp,
                                    strokeWidth = 7.dp,
                                )
                                CircularGauge(
                                    progress = maxAcc?.let { (it / (VibrationThresholds.ACCEL_G_WARNING_MAX * 1.5)).toFloat() } ?: 0f,
                                    label = "Accel.\n(g RMS)",
                                    centerText = maxAcc?.let { String.format(Locale.US, "%.2f", it) } ?: "--",
                                    color = accColor,
                                    centerTextColor = accColor,
                                    ringSize = 72.dp,
                                    strokeWidth = 7.dp,
                                )
                                CircularGauge(
                                    progress = disp?.let { (it / (VibrationThresholds.DISPLACEMENT_WARNING_MAX * 1.4)).toFloat() } ?: 0f,
                                    label = "Displ.\n(µm p-p)",
                                    centerText = disp?.let { String.format(Locale.US, "%.0f", it) } ?: "--",
                                    color = dispColor,
                                    centerTextColor = dispColor,
                                    ringSize = 72.dp,
                                    strokeWidth = 7.dp,
                                )
                            }
                        }
                    }
                }

                // Quick History Summary Strip
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZoneCounterPill("Normal", normalCount, VibrationZone.NORMAL.color, Modifier.weight(1f))
                        ZoneCounterPill("Warning", warningCount, VibrationZone.WARNING.color, Modifier.weight(1f))
                        ZoneCounterPill("Danger", dangerCount, VibrationZone.DANGER.color, Modifier.weight(1f))
                    }
                }

                // Step 1: Equipment Selection
                item {
                    SectionCard(stripeColor = AppColors.Primary) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FormSectionHeader(
                                step = "01",
                                title = "EQUIPMENT SELECTION",
                                icon = Icons.Outlined.Search,
                            )
                            OutlinedTextField(
                                value = tagInput,
                                onValueChange = { q ->
                                    tagInput = q
                                    val match = equipmentList.firstOrNull { it.tag.equals(q.trim(), ignoreCase = true) }
                                    if (match != null) {
                                        selectedEquipment = match
                                        equipmentName = match.description
                                    } else {
                                        selectedEquipment = null
                                    }
                                },
                                label = { Text("Equipment Tag *") },
                                placeholder = { Text("Select from list or type tag...") },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPicker = true },
                                        modifier = Modifier.testTag("vibration_pick_equipment_button"),
                                    ) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Browse equipment", tint = AppColors.Primary)
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vibration_tag_input"),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedContainerColor = AppColors.SurfaceMuted,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                            if (selectedEquipment != null) {
                                val eq = selectedEquipment!!
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppColors.PrimarySoft)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TagChip(text = eq.tag)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            eq.description,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = AppColors.PrimaryDeep,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (eq.quickSpecSummary.isNotBlank()) {
                                            Text(
                                                eq.quickSpecSummary,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 10.sp,
                                                color = AppColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = equipmentName,
                                    onValueChange = { equipmentName = it },
                                    label = { Text("Equipment Name (optional)") },
                                    singleLine = true,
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
                }

                // Step 2: ISO 20816-3 Standard Configuration
                item {
                    SectionCard(stripeColor = AppColors.Accent) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FormSectionHeader(
                                step = "02",
                                title = "ISO 20816-3 CLASSIFICATION",
                                icon = Icons.Outlined.Tune,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                IsoMachineGroup.entries.forEach { grp ->
                                    val selected = grp == machineGroup
                                    Surface(
                                        onClick = { machineGroup = grp },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) AppColors.PrimarySoft else AppColors.SurfaceMuted,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) AppColors.Primary else AppColors.Border,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (selected) 5.dp else 1.5.dp,
                                                        color = if (selected) AppColors.Primary else AppColors.TextMuted,
                                                        shape = CircleShape,
                                                    ),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    grp.titleEn,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) AppColors.PrimaryDeep else AppColors.TextDark,
                                                )
                                                Text(
                                                    grp.subtitleEn,
                                                    fontSize = 10.5.sp,
                                                    color = AppColors.TextMuted,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FoundationChip(
                                    label = "Rigid Foundation",
                                    selected = !isFlexible,
                                    onClick = { isFlexible = false },
                                    modifier = Modifier.weight(1f),
                                )
                                FoundationChip(
                                    label = "Flexible Foundation",
                                    selected = isFlexible,
                                    onClick = { isFlexible = true },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Threshold guide bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AppColors.SurfaceMuted)
                                    .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                ThresholdLegend("Normal", "≤ $normalVelMax mm/s", VibrationZone.NORMAL.color)
                                ThresholdLegend("Warning", "≤ $warnVelMax mm/s", VibrationZone.WARNING.color)
                                ThresholdLegend("Danger", "> $warnVelMax mm/s", VibrationZone.DANGER.color)
                            }
                        }
                    }
                }

                // Step 3: Live Readings Entry
                item {
                    SectionCard(stripeColor = bannerColor) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FormSectionHeader(
                                step = "03",
                                title = "VIBRATION READINGS",
                                icon = Icons.Outlined.Speed,
                            )

                            // Velocity section (3-axis DE & NDE: Vertical, Horizontal, Axial)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricHeaderRow(
                                    title = "Velocity (mm/s RMS) — Tri-Axial",
                                    limitText = "Green ≤ $normalVelMax • Yellow ≤ $warnVelMax • Red > $warnVelMax",
                                    zone = velZone,
                                )
                                TriAxialReadingGroup(
                                    title = "DE — Drive End",
                                    vText = velDeVText,
                                    onVChange = { velDeVText = it },
                                    vZone = velDeV?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    hText = velDeHText,
                                    onHChange = { velDeHText = it },
                                    hZone = velDeH?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    aText = velDeAText,
                                    onAChange = { velDeAText = it },
                                    aZone = velDeA?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    unit = "mm/s",
                                    tagPrefix = "vibration_vel_de",
                                )
                                TriAxialReadingGroup(
                                    title = "NDE — Non-Drive End",
                                    vText = velNdeVText,
                                    onVChange = { velNdeVText = it },
                                    vZone = velNdeV?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    hText = velNdeHText,
                                    onHChange = { velNdeHText = it },
                                    hZone = velNdeH?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    aText = velNdeAText,
                                    onAChange = { velNdeAText = it },
                                    aZone = velNdeA?.let { machineGroup.evaluateVelocity(it, isFlexible) },
                                    unit = "mm/s",
                                    tagPrefix = "vibration_vel_nde",
                                )
                            }

                            // Acceleration section (3-axis DE & NDE: Vertical, Horizontal, Axial)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricHeaderRow(
                                    title = "Acceleration (g RMS) — Tri-Axial",
                                    limitText = "Green ≤ ${VibrationThresholds.ACCEL_G_NORMAL_MAX} • Yellow ≤ ${VibrationThresholds.ACCEL_G_WARNING_MAX} • Red > ${VibrationThresholds.ACCEL_G_WARNING_MAX}",
                                    zone = accZone,
                                )
                                TriAxialReadingGroup(
                                    title = "DE — Drive End",
                                    vText = accDeVText,
                                    onVChange = { accDeVText = it },
                                    vZone = accDeV?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    hText = accDeHText,
                                    onHChange = { accDeHText = it },
                                    hZone = accDeH?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    aText = accDeAText,
                                    onAChange = { accDeAText = it },
                                    aZone = accDeA?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    unit = "g",
                                    tagPrefix = "vibration_acc_de",
                                )
                                TriAxialReadingGroup(
                                    title = "NDE — Non-Drive End",
                                    vText = accNdeVText,
                                    onVChange = { accNdeVText = it },
                                    vZone = accNdeV?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    hText = accNdeHText,
                                    onHChange = { accNdeHText = it },
                                    hZone = accNdeH?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    aText = accNdeAText,
                                    onAChange = { accNdeAText = it },
                                    aZone = accNdeA?.let { VibrationThresholds.evaluateAccelerationG(it) },
                                    unit = "g",
                                    tagPrefix = "vibration_acc_nde",
                                )
                            }

                            // Displacement & Bearing Temp
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricHeaderRow(
                                    title = "Displacement (µm p-p)",
                                    limitText = "Green ≤ 40 • Yellow ≤ 80 • Red > 80 µm",
                                    zone = dispZone,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ZoneOutlinedInput(
                                        value = dispText,
                                        onValueChange = { dispText = it },
                                        label = "Overall Displ.",
                                        suffix = "µm",
                                        zone = dispZone,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("vibration_disp_input"),
                                    )
                                    OutlinedTextField(
                                        value = tempText,
                                        onValueChange = { tempText = it },
                                        label = { Text("Bearing Temp") },
                                        suffix = { Text("°C", fontFamily = MonoFontFamily, fontSize = 11.sp) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Thermostat, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                        },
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
                            }

                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text("Diagnostic Notes / Observations") },
                                placeholder = { Text("e.g. Suspected misalignment, looseness, bearing noise...") },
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

                            Button(
                                onClick = {
                                    val tag = tagInput.trim()
                                    if (tag.isEmpty()) {
                                        saveShakeKey++
                                        FeedbackHelper.playErrorSoundAndHaptic(context)
                                        scope.launch { snackbarHostState.showSnackbar("Please select or enter an equipment tag.") }
                                        return@Button
                                    }
                                    if (!hasAnyReading) {
                                        saveShakeKey++
                                        FeedbackHelper.playErrorSoundAndHaptic(context)
                                        scope.launch { snackbarHostState.showSnackbar("Enter at least one vibration reading.") }
                                        return@Button
                                    }
                                    scope.launch {
                                        repository.saveVibrationRecord(
                                            VibrationRecord(
                                                equipmentTag = tag,
                                                equipmentName = equipmentName.trim().ifBlank { selectedEquipment?.description.orEmpty() },
                                                recordedDate = MaintenanceRepository.todayKey(),
                                                recordedAt = MaintenanceRepository.nowShort(),
                                                machineGroup = machineGroup,
                                                isFlexibleFoundation = isFlexible,
                                                velocityDeMms = maxVelDe ?: 0.0,
                                                velocityNdeMms = maxVelNde ?: 0.0,
                                                accelerationDeG = maxAccDe ?: 0.0,
                                                accelerationNdeG = maxAccNde ?: 0.0,
                                                velocityDeV = velDeV ?: 0.0,
                                                velocityDeH = velDeH ?: 0.0,
                                                velocityDeA = velDeA ?: 0.0,
                                                velocityNdeV = velNdeV ?: 0.0,
                                                velocityNdeH = velNdeH ?: 0.0,
                                                velocityNdeA = velNdeA ?: 0.0,
                                                accelDeV = accDeV ?: 0.0,
                                                accelDeH = accDeH ?: 0.0,
                                                accelDeA = accDeA ?: 0.0,
                                                accelNdeV = accNdeV ?: 0.0,
                                                accelNdeH = accNdeH ?: 0.0,
                                                accelNdeA = accNdeA ?: 0.0,
                                                displacementUm = disp ?: 0.0,
                                                bearingTempC = tempText.trim(),
                                                overallZone = overallZone,
                                                notes = notesText.trim(),
                                            ),
                                        )
                                        velDeVText = ""; velDeHText = ""; velDeAText = ""
                                        velNdeVText = ""; velNdeHText = ""; velNdeAText = ""
                                        accDeVText = ""; accDeHText = ""; accDeAText = ""
                                        accNdeVText = ""; accNdeHText = ""; accNdeAText = ""
                                        dispText = ""
                                        tempText = ""
                                        notesText = ""
                                        loadHistory()
                                        onDataChanged()
                                        snackbarHostState.showSnackbar("Vibration record saved (${overallZone.labelEn}).")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .errorShake(saveShakeKey)
                                    .testTag("save_vibration_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasAnyReading) overallZone.color else AppColors.Primary,
                                ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (hasAnyReading) "Save Reading • ${overallZone.key}" else "Save Vibration Reading",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }

                // Saved History
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Recent Readings (${history.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextDark,
                        )
                    }
                }

                if (history.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.GraphicEq,
                            title = "No Vibration Readings Yet",
                            subtitle = "Select equipment above, enter Velocity, Acceleration or Displacement values, and monitor live ISO 20816-3 severity.",
                            showIllustration = false,
                        )
                    }
                } else {
                    items(history, key = { it.id }) { rec ->
                        VibrationHistoryCard(
                            record = rec,
                            onExport = {
                                scope.launch {
                                    val file = pdfService.generateVibrationReportPdf(
                                        listOf(rec),
                                        title = "Vibration Reading — ${rec.equipmentTag}",
                                    )
                                    pdfSheetFile = file to "Vibration Reading (${rec.equipmentTag} • ${rec.overallZone.key})"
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
                applyEquipment(eq)
                showPicker = false
            },
        )
    }

    pendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Vibration Record?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete reading for ${rec.equipmentTag} recorded on ${rec.recordedAt}?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            repository.deleteVibrationRecord(rec.id)
                            loadHistory()
                            onDataChanged()
                            snackbarHostState.showSnackbar("Record deleted.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibrationZone.DANGER.color),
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
            title = "Vibration Report PDF",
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
private fun ZoneCounterPill(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(6.dp))
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
            }
            Text("$count", fontFamily = DisplayFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun FoundationChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AppColors.Primary else AppColors.SurfaceMuted,
        border = BorderStroke(1.dp, if (selected) AppColors.Primary else AppColors.Border),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else AppColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ThresholdLegend(label: String, range: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = color)
        }
        Text(range, fontFamily = MonoFontFamily, fontSize = 9.5.sp, color = AppColors.TextMuted)
    }
}

@Composable
private fun MetricHeaderRow(title: String, limitText: String, zone: VibrationZone?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AppColors.TextDark)
            Text(limitText, fontSize = 10.sp, color = AppColors.TextMuted)
        }
        if (zone != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(zone.color.copy(alpha = 0.14f))
                    .border(1.dp, zone.color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = zone.key,
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = zone.color,
                )
            }
        }
    }
}

@Composable
private fun TriAxialReadingGroup(
    title: String,
    vText: String,
    onVChange: (String) -> Unit,
    vZone: VibrationZone?,
    hText: String,
    onHChange: (String) -> Unit,
    hZone: VibrationZone?,
    aText: String,
    onAChange: (String) -> Unit,
    aZone: VibrationZone?,
    unit: String,
    tagPrefix: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.SurfaceMuted.copy(alpha = 0.6f))
            .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.PrimaryDeep,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ZoneOutlinedInput(
                value = vText,
                onValueChange = onVChange,
                label = "Vertical (V)",
                suffix = unit,
                zone = vZone,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_v_input"),
            )
            ZoneOutlinedInput(
                value = hText,
                onValueChange = onHChange,
                label = "Horiz. (H)",
                suffix = unit,
                zone = hZone,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_h_input"),
            )
            ZoneOutlinedInput(
                value = aText,
                onValueChange = onAChange,
                label = "Axial (A)",
                suffix = unit,
                zone = aZone,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_a_input"),
            )
        }
    }
}

@Composable
private fun ZoneOutlinedInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suffix: String,
    zone: VibrationZone?,
    modifier: Modifier = Modifier,
) {
    val activeColor = zone?.color
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = { Text(suffix, fontFamily = MonoFontFamily, fontSize = 9.5.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = activeColor ?: AppColors.Primary,
            unfocusedBorderColor = activeColor?.copy(alpha = 0.65f) ?: AppColors.Border,
            focusedContainerColor = activeColor?.copy(alpha = 0.08f) ?: AppColors.Surface,
            unfocusedContainerColor = activeColor?.copy(alpha = 0.07f) ?: AppColors.Surface,
            focusedLabelColor = activeColor ?: AppColors.Primary,
            unfocusedLabelColor = activeColor ?: AppColors.TextMuted,
        ),
    )
}

@Composable
private fun VibrationHistoryCard(
    record: VibrationRecord,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val zColor = record.overallZone.color
    SectionCard(stripeColor = zColor, borderColor = zColor.copy(alpha = 0.35f)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(text = record.equipmentTag)
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(zColor.copy(alpha = 0.13f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = record.overallZone.labelEn,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = zColor,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onExport) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export / Share PDF", tint = AppColors.Primary, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete reading", tint = AppColors.TextMuted, modifier = Modifier.size(19.dp))
                }
            }
            if (record.equipmentName.isNotBlank()) {
                Text(
                    record.equipmentName,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val velDeZone = record.machineGroup.evaluateVelocity(record.maxVelocityDe, record.isFlexibleFoundation)
            val velNdeZone = record.machineGroup.evaluateVelocity(record.maxVelocityNde, record.isFlexibleFoundation)
            val accDeZone = VibrationThresholds.evaluateAccelerationG(record.maxAccelDe)
            val accNdeZone = VibrationThresholds.evaluateAccelerationG(record.maxAccelNde)

            if (record.hasTriAxialVelocity) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReadingBadge(
                        label = "Vel DE (V/H/A mm/s)",
                        value = "${fmt(record.velocityDeV)} / ${fmt(record.velocityDeH)} / ${fmt(record.velocityDeA)}",
                        color = velDeZone.color,
                        modifier = Modifier.weight(1f),
                    )
                    ReadingBadge(
                        label = "Vel NDE (V/H/A mm/s)",
                        value = "${fmt(record.velocityNdeV)} / ${fmt(record.velocityNdeH)} / ${fmt(record.velocityNdeA)}",
                        color = velNdeZone.color,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                val vz = record.machineGroup.evaluateVelocity(maxOf(record.velocityDeMms, record.velocityNdeMms), record.isFlexibleFoundation)
                ReadingBadge(
                    label = "Vel DE/NDE (mm/s)",
                    value = "${fmt(record.velocityDeMms)} / ${fmt(record.velocityNdeMms)} mm/s",
                    color = vz.color,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (record.hasTriAxialAccel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReadingBadge(
                        label = "Acc DE (V/H/A g)",
                        value = "${fmt(record.accelDeV)} / ${fmt(record.accelDeH)} / ${fmt(record.accelDeA)}",
                        color = accDeZone.color,
                        modifier = Modifier.weight(1f),
                    )
                    ReadingBadge(
                        label = "Acc NDE (V/H/A g)",
                        value = "${fmt(record.accelNdeV)} / ${fmt(record.accelNdeH)} / ${fmt(record.accelNdeA)}",
                        color = accNdeZone.color,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else if (record.accelerationDeG > 0.0 || record.accelerationNdeG > 0.0) {
                val az = VibrationThresholds.evaluateAccelerationG(maxOf(record.accelerationDeG, record.accelerationNdeG))
                ReadingBadge(
                    label = "Acc DE/NDE (g RMS)",
                    value = "${fmt(record.accelerationDeG)} / ${fmt(record.accelerationNdeG)} g",
                    color = az.color,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dz = VibrationThresholds.evaluateDisplacement(record.displacementUm)
                ReadingBadge(
                    label = "Displacement",
                    value = "${fmt(record.displacementUm)} µm",
                    color = dz.color,
                    modifier = Modifier.weight(1f),
                )
                if (record.bearingTempC.isNotBlank()) {
                    ReadingBadge(
                        label = "Temp",
                        value = "${record.bearingTempC} °C",
                        color = AppColors.Primary,
                        modifier = Modifier.weight(0.6f),
                    )
                }
            }
            if (record.notes.isNotBlank()) {
                Text(
                    text = record.notes,
                    fontSize = 11.5.sp,
                    color = AppColors.TextSecondary,
                    lineHeight = 16.sp,
                )
            }
            Text(
                text = "${record.machineGroup.titleEn} • ${if (record.isFlexibleFoundation) "Flexible" else "Rigid"} • ${record.recordedAt}",
                fontFamily = MonoFontFamily,
                fontSize = 9.5.sp,
                color = AppColors.TextMuted,
            )
        }
    }
}

@Composable
private fun ReadingBadge(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.08f))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(label, fontSize = 9.5.sp, color = AppColors.TextMuted, fontWeight = FontWeight.Medium)
        Text(
            value,
            fontFamily = MonoFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun fmt(v: Double): String = if (v == 0.0) "0" else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
