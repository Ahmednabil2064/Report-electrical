package com.example.report.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.AttendanceRecord
import com.example.report.data.model.AttendanceStatus
import com.example.report.data.model.Employee
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily

@Composable
fun AttendanceStatusBadge(
    status: AttendanceStatus?,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val targetFg = status?.color ?: AppColors.TextMuted
    val targetBg = status?.bgColor ?: AppColors.SurfaceMuted
    val fg by animateColorAsState(targetFg, tween(280), label = "badge_fg")
    val bg by animateColorAsState(targetBg, tween(280), label = "badge_bg")
    val border by animateColorAsState(targetFg.copy(alpha = if (status != null) 0.45f else 0.25f), tween(280), label = "badge_border")

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(if (compact) 8.dp else 10.dp))
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = status?.icon ?: Icons.Outlined.HelpOutline,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(if (compact) 12.dp else 14.dp),
        )
        Text(
            text = if (compact) status?.shortCode ?: "—" else status?.labelEn ?: "Unmarked",
            fontSize = if (compact) 10.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Matrix day cell with smooth spring scale pop and color crossfade whenever its
 * attendance status changes.
 */
@Composable
fun AnimatedShiftCell(
    status: AttendanceStatus?,
    isToday: Boolean,
    isFriday: Boolean,
    isDimmed: Boolean,
    pulseKey: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetBg = when {
        status != null -> if (isDimmed) status.bgColor.copy(alpha = 0.28f) else status.bgColor
        isFriday -> AppColors.SurfaceMuted
        else -> Color.White
    }
    val targetFg = when {
        status != null -> if (isDimmed) status.color.copy(alpha = 0.35f) else status.color
        else -> AppColors.TextMuted.copy(alpha = 0.5f)
    }
    val targetBorder = when {
        isToday -> AppColors.AccentBright
        status != null && !isDimmed && status.isAlert -> status.color.copy(alpha = 0.65f)
        status != null && !isDimmed -> status.color.copy(alpha = 0.28f)
        else -> AppColors.BorderSubtle
    }

    val bg by animateColorAsState(targetBg, tween(300), label = "cell_bg")
    val fg by animateColorAsState(targetFg, tween(300), label = "cell_fg")
    val border by animateColorAsState(targetBorder, tween(300), label = "cell_border")

    val scale = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }

    LaunchedEffect(status?.key, pulseKey) {
        if (pulseKey > 0) {
            scale.snapTo(0.76f)
            glowAlpha.snapTo(0.85f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            glowAlpha.animateTo(0f, tween(520))
        }
    }

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(42.dp)
            .height(48.dp)
            .padding(2.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (isToday) 1.8.dp else 1.dp,
                color = border,
                shape = RoundedCornerShape(8.dp),
            )
            .interactivePress(interaction, pressedScale = 0.9f)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (glowAlpha.value > 0.01f && status != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(status.color.copy(alpha = glowAlpha.value * 0.28f)),
            )
        }
        Text(
            text = status?.shortCode ?: "·",
            fontFamily = MonoFontFamily,
            fontSize = if (status?.shortCode?.length == 2) 10.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Interactive dialog allowing instant selection of any of the 8 attendance statuses
 * with live color-coded feedback and optional note.
 */
@Composable
fun AttendanceStatusPickerDialog(
    employee: Employee,
    dateKey: String,
    currentStatus: AttendanceStatus?,
    currentNotes: String,
    onDismiss: () -> Unit,
    onSelect: (AttendanceStatus, String) -> Unit,
) {
    var selected by remember(currentStatus) { mutableStateOf(currentStatus ?: AttendanceStatus.SHIFT_A) }
    var notes by remember(currentNotes) { mutableStateOf(currentNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Update Attendance Status",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TagChip(text = employee.codeNo)
                    Text(
                        text = employee.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "Date: $dateKey" + if (employee.area.isNotBlank()) " • ${employee.area}" else "",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.5.sp,
                    color = AppColors.TextMuted,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AttendanceStatus.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { st ->
                            val isSelected = selected == st
                            val bg by animateColorAsState(
                                if (isSelected) st.bgColor else AppColors.SurfaceMuted,
                                tween(200),
                                label = "pick_bg",
                            )
                            val borderColor by animateColorAsState(
                                if (isSelected) st.color else AppColors.Border,
                                tween(200),
                                label = "pick_border",
                            )
                            val interaction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { selected = st },
                                interactionSource = interaction,
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .interactivePress(interaction, pressedScale = 0.94f)
                                    .testTag("status_option_${st.shortCode.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(st.color.copy(alpha = if (isSelected) 1f else 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = st.shortCode,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else st.color,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = st.labelEn,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) st.color else AppColors.TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = st.color,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Swap with code 684, clinic note...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedContainerColor = AppColors.SurfaceMuted,
                        unfocusedBorderColor = AppColors.Border,
                    ),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSelect(selected, notes.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = selected.color),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_status_change_button"),
            ) {
                Icon(selected.icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Apply ${selected.labelEn}", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Collapsible color-coded status panel for Area - A1 (Crushers & Kiln) displayed
 * directly inside the Daily Maintenance Report screen so supervisors see the exact
 * crew status on the report date and can adjust any employee status inline.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AreaA1TeamStatusCard(
    dateKey: String,
    teamStatus: List<Pair<Employee, AttendanceRecord?>>,
    onEditEmployeeStatus: (Employee, AttendanceRecord?) -> Unit,
    modifier: Modifier = Modifier,
    teamTitle: String = "Area A1 Team — Crushers & Kiln",
    selectedSection: String = "AREA1",
    sectionCounts: Map<String, Int> = emptyMap(),
    onSelectSection: ((String) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(true) }

    val countsByStatus = remember(teamStatus) {
        AttendanceStatus.entries.associateWith { st ->
            teamStatus.count { AttendanceStatus.fromStored(it.second?.status) == st }
        }.filter { it.value > 0 }
    }
    val alertCount = remember(teamStatus) {
        teamStatus.count { AttendanceStatus.fromStored(it.second?.status)?.isAlert == true }
    }

    SectionCard(
        stripeColor = if (alertCount > 0) Color(0xFFDC2626) else AppColors.Primary,
        borderColor = if (alertCount > 0) Color(0xFFDC2626).copy(alpha = 0.45f) else AppColors.Border,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (alertCount > 0) Color(0xFFFEE2E2) else AppColors.PrimarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = if (alertCount > 0) Color(0xFFDC2626) else AppColors.Primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = teamTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PrimaryDeep,
                    )
                    Text(
                        text = "$dateKey • ${teamStatus.size} members • Tap employee to change status",
                        fontSize = 10.5.sp,
                        color = AppColors.TextMuted,
                    )
                }
                if (alertCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDC2626))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            "$alertCount Alert",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = "Toggle team status",
                    tint = AppColors.TextMuted,
                )
            }

            if (onSelectSection != null) {
                val options = listOf(
                    "AREA1" to "Area1",
                    "AREA2" to "AREA2",
                    "SHIFT" to "shift staff",
                    "ALL" to "All",
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    options.forEach { (key, label) ->
                        val active = selectedSection == key
                        val cnt = sectionCounts[key]
                        val chipText = if (cnt != null) "$label ($cnt)" else label
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AppColors.Primary else AppColors.SurfaceMuted)
                                .border(
                                    1.dp,
                                    if (active) AppColors.AccentGold else AppColors.Border,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectSection(key) }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = chipText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else AppColors.TextDark,
                            )
                        }
                    }
                }
            }

            if (countsByStatus.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    countsByStatus.forEach { (st, cnt) ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(st.bgColor)
                                .border(1.dp, st.color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(st.color),
                            )
                            Text(
                                text = "$cnt",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = st.color,
                            )
                            Text(
                                text = st.labelEn,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = st.color,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    HorizontalDivider(color = AppColors.BorderSubtle)
                    if (teamStatus.isEmpty()) {
                        Text(
                            text = "No employees assigned to Area A1 (Crushers / Kiln). Assign area in Data tab or import shift schedule Excel.",
                            fontSize = 11.5.sp,
                            color = AppColors.TextMuted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    } else {
                        Spacer(Modifier.height(2.dp))
                        teamStatus.forEach { (emp, rec) ->
                            val st = AttendanceStatus.fromStored(rec?.status)
                            val stripe by animateColorAsState(st?.color ?: AppColors.Border, tween(280), label = "a1_stripe")
                            val cardBg by animateColorAsState(
                                st?.bgColor?.copy(alpha = 0.42f) ?: AppColors.SurfaceMuted,
                                tween(280),
                                label = "a1_bg",
                            )
                            val interaction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(cardBg)
                                    .border(1.dp, stripe.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                                    .interactivePress(interaction, pressedScale = 0.98f)
                                    .clickable(interactionSource = interaction, indication = null) {
                                        onEditEmployeeStatus(emp, rec)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(stripe),
                                )
                                Spacer(Modifier.width(9.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = emp.codeNo,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.Primary,
                                        )
                                        Text(
                                            text = emp.name,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    val sub = listOfNotNull(
                                        emp.jobTitle.takeIf { it.isNotBlank() },
                                        rec?.notes?.takeIf { it.isNotBlank() },
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 10.sp,
                                            color = AppColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                AttendanceStatusBadge(status = st, compact = false)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit status",
                                    tint = AppColors.TextMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
