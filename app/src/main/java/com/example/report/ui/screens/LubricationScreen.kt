package com.example.report.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.LubricationRecord
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.EmptyStateCard
import com.example.report.ui.components.EquipmentPickerSheet
import com.example.report.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private fun lubricationDueStatus(record: LubricationRecord): Pair<String, Boolean> {
    if (record.lastGreaseAt.isBlank()) return "لم يسجل تشحيم سابق" to false
    val parsers = listOf(
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US),
    )
    val lastMillis = parsers.firstNotNullOfOrNull { p ->
        try { p.parse(record.lastGreaseAt)?.time } catch (_: Exception) { null }
    } ?: return "تاريخ غير صالح" to false
    val dueMillis = lastMillis + (record.intervalHours * 3600_000.0).toLong()
    val remainingHours = (dueMillis - System.currentTimeMillis()) / 3600_000.0
    return when {
        remainingHours < 0 -> String.format(Locale.US, "متأخر %.1f ساعة", -remainingHours) to true
        remainingHours <= 8 -> String.format(Locale.US, "تنبيه: متبقي %.1f ساعة", remainingHours) to true
        else -> String.format(Locale.US, "متبقي %.1f ساعة", remainingHours) to false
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

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Lubrication Management",
                subtitle = "Bearing grease intervals & 8h alerts",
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
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppColors.Surface,
                        border = BorderStroke(1.dp, AppColors.Border),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                shape = RoundedCornerShape(10.dp),
                            )

                            selectedEquipment?.let { eq ->
                                Text(eq.description, fontWeight = FontWeight.Bold, color = AppColors.Primary, fontSize = 14.sp)
                                OutlinedTextField(
                                    value = frontBearing,
                                    onValueChange = { frontBearing = it },
                                    label = { Text("Front bearing number (DE)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                OutlinedTextField(
                                    value = rearBearing,
                                    onValueChange = { rearBearing = it },
                                    label = { Text("Rear bearing number (NDE)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                OutlinedTextField(
                                    value = intervalHoursText,
                                    onValueChange = { intervalHoursText = it },
                                    label = { Text("Lubrication interval (hours)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                currentRecord?.let { rec ->
                                    val (dueMsg, isAlert) = lubricationDueStatus(rec)
                                    Text(
                                        text = "Last lubrication: ${rec.lastGreaseAt.ifBlank { "Never" }}\n$dueMsg",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = if (isAlert) Color(0xFFDC2626) else AppColors.Primary,
                                    )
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
                                    shape = RoundedCornerShape(10.dp),
                                ) {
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
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Confirm lubrication completed")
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
                        fontSize = 14.sp,
                        color = AppColors.TextDark,
                    )
                }

                if (records.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.WaterDrop,
                            title = "No Motors Registered",
                            subtitle = "Search for a motor tag above to configure bearing numbers and lubrication intervals.",
                        )
                    }
                } else {
                    items(records, key = { it.tag }) { rec ->
                        val (dueText, isAlert) = lubricationDueStatus(rec)
                        Surface(
                            onClick = {
                                tagQuery = rec.tag
                                scope.launch { lookup(rec.tag) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.Surface,
                            border = BorderStroke(1.dp, if (isAlert) Color(0xFFFCA5A5) else AppColors.Border),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rec.tag} — ${rec.equipmentName}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.Primary)
                                    Text(
                                        "DE ${rec.bearingFront} | NDE ${rec.bearingRear} | ${rec.intervalHours} h",
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextMuted,
                                    )
                                }
                                Text(
                                    text = dueText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAlert) Color(0xFFDC2626) else AppColors.Primary,
                                )
                            }
                        }
                    }
                }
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
