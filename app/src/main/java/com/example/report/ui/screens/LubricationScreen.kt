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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.LubricationRecord
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.components.SectionCard
import com.example.report.ui.components.StatTile
import com.example.report.ui.components.TagChip
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private data class LubeStatus(
    val text: String,
    val isAlert: Boolean,
    val progress: Float,
)

private fun lubricationDueStatus(record: LubricationRecord): LubeStatus {
    if (record.lastGreaseAt.isBlank()) return LubeStatus("لم يسجل تشحيم سابق", false, 0f)
    val parsers = listOf(
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US),
    )
    val lastMillis = parsers.firstNotNullOfOrNull { p ->
        try { p.parse(record.lastGreaseAt)?.time } catch (_: Exception) { null }
    } ?: return LubeStatus("تاريخ غير صالح", false, 0f)
    val intervalMs = (record.intervalHours * 3600_000.0).toLong().coerceAtLeast(1L)
    val elapsedMs = (System.currentTimeMillis() - lastMillis).coerceAtLeast(0L)
    val progress = (elapsedMs.toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)
    val remainingHours = ((lastMillis + intervalMs) - System.currentTimeMillis()) / 3600_000.0
    return when {
        remainingHours < 0 -> LubeStatus(String.format(Locale.US, "متأخر %.1f ساعة", -remainingHours), true, 1f)
        remainingHours <= 8 -> LubeStatus(String.format(Locale.US, "تنبيه: متبقي %.1f ساعة", remainingHours), true, progress)
        else -> LubeStatus(String.format(Locale.US, "متبقي %.1f ساعة", remainingHours), false, progress)
    }
}

@Composable
fun LubricationScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var tagQuery by remember { mutableStateOf("") }
    var selectedEquipment by remember { mutableStateOf<EquipmentItem?>(null) }
    var currentRecord by remember { mutableStateOf<LubricationRecord?>(null) }
    var frontBearing by remember { mutableStateOf("") }
    var rearBearing by remember { mutableStateOf("") }
    var intervalHoursText by remember { mutableStateOf("") }
    var records by remember { mutableStateOf<List<LubricationRecord>>(emptyList()) }
    var showPicker by remember { mutableStateOf(false) }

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
        intervalHoursText = rec?.intervalHours?.takeIf { it > 0 }?.toString().orEmpty()
    }

    LaunchedEffect(Unit) { loadRecords() }

    val alertCount = remember(records) { records.count { lubricationDueStatus(it).isAlert } }
    val okCount = remember(records, alertCount) { (records.size - alertCount).coerceAtLeast(0) }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Lubrication Management",
                subtitle = "Bearing grease intervals & 8h overdue alerts",
                showLogo = false,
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

                // Setup Form Card
                item {
                    SectionCard(stripeColor = AppColors.InfoTeal) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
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
                                OutlinedTextField(
                                    value = intervalHoursText,
                                    onValueChange = { intervalHoursText = it },
                                    label = { Text("Lubrication interval (hours)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = AppColors.SurfaceMuted,
                                        unfocusedContainerColor = AppColors.SurfaceMuted,
                                    ),
                                )
                                currentRecord?.let { rec ->
                                    val status = lubricationDueStatus(rec)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (status.isAlert) AppColors.ErrorBg else AppColors.SuccessBg)
                                            .border(
                                                1.dp,
                                                if (status.isAlert) AppColors.ErrorBorder else AppColors.SuccessBorder,
                                                RoundedCornerShape(12.dp),
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Last lubrication: ${rec.lastGreaseAt.ifBlank { "Never" }}",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp,
                                            color = AppColors.TextSecondary,
                                        )
                                        Text(
                                            text = status.text,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (status.isAlert) AppColors.ErrorText else AppColors.SuccessText,
                                        )
                                        LinearProgressIndicator(
                                            progress = { status.progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = if (status.isAlert) AppColors.ErrorText else AppColors.WhatsApp,
                                            trackColor = Color.White,
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val hrs = intervalHoursText.toDoubleOrNull()
                                        if (hrs == null || hrs <= 0) {
                                            scope.launch { snackbarHostState.showSnackbar("أدخل فترة تشحيم صحيحة بالساعات") }
                                            return@Button
                                        }
                                        scope.launch {
                                            try {
                                                repository.saveLubrication(
                                                    LubricationRecord(
                                                        tag = eq.tag,
                                                        equipmentName = eq.description,
                                                        bearingFront = frontBearing.trim(),
                                                        bearingRear = rearBearing.trim(),
                                                        intervalHours = hrs,
                                                        lastGreaseAt = currentRecord?.lastGreaseAt.orEmpty(),
                                                    ),
                                                )
                                                loadRecords()
                                                lookup(eq.tag)
                                                snackbarHostState.showSnackbar("Lubrication setup saved.")
                                            } catch (e: Exception) {
                                                snackbarHostState.showSnackbar(e.message ?: "Failed to save")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_lubrication_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save lubrication setup", fontWeight = FontWeight.Bold)
                                }
                                if (currentRecord != null) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                repository.confirmLubrication(eq.tag)
                                                loadRecords()
                                                lookup(eq.tag)
                                                snackbarHostState.showSnackbar("تم تسجيل تنفيذ التشحيم وتحديث موعده القادم")
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("confirm_lubrication_button"),
                                        border = BorderStroke(1.dp, AppColors.WhatsApp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.WhatsAppDark),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Confirm lubrication completed", fontWeight = FontWeight.Bold)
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
                            subtitle = "Search for a motor tag above to configure DE/NDE bearing numbers and lubrication intervals with 8-hour overdue alerts.",
                        )
                    }
                } else {
                    items(records, key = { it.tag }) { rec ->
                        val st = lubricationDueStatus(rec)
                        val accent = if (st.isAlert) AppColors.ErrorText else AppColors.WhatsApp
                        Surface(
                            onClick = {
                                tagQuery = rec.tag
                                scope.launch { lookup(rec.tag) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, if (st.isAlert) AppColors.ErrorBorder else AppColors.Border),
                        ) {
                            Column(modifier = Modifier.padding(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TagChip(text = rec.tag)
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = st.text,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.copy(alpha = 0.1f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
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
                                Text(
                                    "DE ${rec.bearingFront.ifBlank { "-" }}  |  NDE ${rec.bearingRear.ifBlank { "-" }}  |  ${rec.intervalHours} h",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.5.sp,
                                    color = AppColors.TextMuted,
                                )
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
}
