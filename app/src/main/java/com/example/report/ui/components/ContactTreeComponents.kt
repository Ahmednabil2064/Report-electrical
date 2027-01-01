package com.example.report.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.report.data.model.ContactMember
import com.example.report.data.model.ContactRole
import com.example.report.data.model.Employee
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/** Circular employee photo with role-colored ring and pulsing halo for top leaders. */
@Composable
fun ContactAvatar(
    photoPath: String,
    name: String,
    role: ContactRole,
    size: Dp = 52.dp,
    showHalo: Boolean = role.level <= 1,
) {
    val file = remember(photoPath) {
        photoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val initials = remember(name) {
        name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().toString() }.ifBlank { "؟" }
    }

    val haloScale = if (showHalo) {
        val infinite = rememberInfiniteTransition(label = "avatar_halo")
        val s by infinite.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "halo_scale",
        )
        s
    } else 1f

    Box(
        modifier = Modifier.size(size + 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (showHalo) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                    }
                    .clip(CircleShape)
                    .background(role.color.copy(alpha = 0.16f)),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(role.color, role.color.copy(alpha = 0.72f)),
                    ),
                )
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = "صورة $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size).clip(CircleShape),
                )
            } else {
                Text(
                    text = initials,
                    fontFamily = CairoFontFamily,
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }
    }
}

/** Animated vertical/elbow connector line joining a parent node to child nodes. */
@Composable
fun AnimatedTreeBranchLine(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "tree_branch_pulse")
    val p by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "pulse_progress",
    )
    Canvas(modifier = modifier) {
        val midX = size.width / 2f
        // Main vertical line
        drawLine(
            color = accentColor.copy(alpha = 0.38f),
            start = Offset(midX, 0f),
            end = Offset(midX, size.height),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Traveling signal dot
        drawCircle(
            color = accentColor.copy(alpha = 0.92f),
            radius = 3.2.dp.toPx(),
            center = Offset(midX, size.height * p),
        )
    }
}

/** Polished employee card with photo, role badge, expandable children toggle, and live call actions. */
@Composable
fun ContactNodeCard(
    member: ContactMember,
    childCount: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopiedPhone: (String) -> Unit,
    modifier: Modifier = Modifier,
    parentName: String? = null,
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "chevron_rotate",
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded && childCount > 0) member.role.color.copy(alpha = 0.55f) else AppColors.Border,
        animationSpec = tween(220),
        label = "card_border",
    )

    // Subtle pulsing call button glow when member has a phone number
    val infinite = rememberInfiniteTransition(label = "call_btn_pulse")
    val callPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "call_pulse",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .interactivePress(interaction)
            .testTag("contact_card_${member.id}"),
        shape = RoundedCornerShape(18.dp),
        color = AppColors.Surface,
        shadowElevation = if (member.role.level == 0) 4.dp else 1.5.dp,
        border = BorderStroke(if (member.role.level <= 1) 1.4.dp else 1.dp, borderColor),
    ) {
        Column {
            // Role color accent bar at top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(member.role.color, member.role.color.copy(alpha = 0.35f)),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ContactAvatar(
                        photoPath = member.photoPath,
                        name = member.name,
                        role = member.role,
                        size = if (member.role.level == 0) 56.dp else 48.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = member.role.color.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = member.role.labelAr,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = member.role.color,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            if (member.department.isNotBlank()) {
                                Text(
                                    text = member.department,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 10.5.sp,
                                    color = AppColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = member.name,
                            fontFamily = CairoFontFamily,
                            fontSize = if (member.role.level == 0) 15.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (member.phone.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = member.phone,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.Primary,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (!parentName.isNullOrBlank()) {
                            Text(
                                text = "يتبع: $parentName",
                                fontFamily = CairoFontFamily,
                                fontSize = 10.sp,
                                color = AppColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Edit / Delete actions (48dp touch targets)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.testTag("contact_edit_${member.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = "تعديل ${member.name}",
                                    tint = AppColors.Primary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("contact_delete_${member.id}"),
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "حذف ${member.name}",
                                    tint = AppColors.ErrorText,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                // Bottom row: Call/WhatsApp/SMS/Copy icons + Tree expand badge
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (member.phone.isNotBlank()) {
                        CallIconPill(
                            icon = Icons.Outlined.Call,
                            contentDescription = "اتصال بـ ${member.name}",
                            tint = Color.White,
                            bg = Color(0xFF15803D),
                            scale = callPulse,
                            testTag = "contact_call_${member.id}",
                            onClick = { launchDial(context, member.phone) },
                        )
                        CallIconPill(
                            icon = Icons.Outlined.Chat,
                            contentDescription = "واتساب ${member.name}",
                            tint = Color.White,
                            bg = Color(0xFF0D9488),
                            testTag = "contact_whatsapp_${member.id}",
                            onClick = { launchWhatsApp(context, member.phone) },
                        )
                        CallIconPill(
                            icon = Icons.Outlined.Sms,
                            contentDescription = "رسالة نصية لـ ${member.name}",
                            tint = Color(0xFF0369A1),
                            bg = Color(0xFF0369A1).copy(alpha = 0.12f),
                            testTag = "contact_sms_${member.id}",
                            onClick = { launchSms(context, member.phone) },
                        )
                        CallIconPill(
                            icon = Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ رقم ${member.name}",
                            tint = AppColors.TextSecondary,
                            bg = AppColors.SurfaceMuted,
                            testTag = "contact_copy_${member.id}",
                            onClick = {
                                copyPhone(context, member.phone)
                                onCopiedPhone(member.phone)
                            },
                        )
                    } else {
                        Text(
                            text = "لا يوجد رقم جوال مسجل",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            color = AppColors.TextMuted,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (childCount > 0) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(member.role.color.copy(alpha = 0.10f))
                                .clickable(onClick = onToggleExpand)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("contact_expand_${member.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "$childCount",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = member.role.color,
                            )
                            Icon(
                                Icons.Outlined.ExpandMore,
                                contentDescription = if (expanded) "إخفاء التابعين" else "عرض التابعين",
                                tint = member.role.color,
                                modifier = Modifier.size(18.dp).rotate(chevronAngle),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallIconPill(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    bg: Color,
    testTag: String,
    scale: Float = 1f,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

/** Add/Edit modal for contact member with zero-permission Photo Picker & 7-level role selector. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactMemberDialog(
    existing: ContactMember?,
    allMembers: List<ContactMember>,
    staffEmployees: List<Employee>,
    onDismiss: () -> Unit,
    onSave: (ContactMember) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var role by remember(existing) { mutableStateOf(existing?.role ?: ContactRole.TECHNICIAN) }
    var parentId by remember(existing) { mutableStateOf(existing?.parentId) }
    var department by remember(existing) { mutableStateOf(existing?.department.orEmpty()) }
    var photoPath by remember(existing) { mutableStateOf(existing?.photoPath.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var nameError by remember { mutableStateOf(false) }
    var shakeKey by remember { mutableIntStateOf(0) }
    var staffMenuExpanded by remember { mutableStateOf(false) }
    var parentMenuExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = copyUriToContactPhoto(context, uri)
            if (saved != null) photoPath = saved
        }
    }

    val eligibleParents = remember(allMembers, existing, role) {
        val others = allMembers.filter { it.id != existing?.id }
        val higher = others.filter { it.role.level < role.level }
        if (higher.isNotEmpty()) higher else others
    }
    val selectedParentName = eligibleParents.firstOrNull { it.id == parentId }?.let {
        "${it.name} (${it.role.labelAr})"
    } ?: "بدون مدير مباشر (جذر)"

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.errorShake(shakeKey),
        title = {
            Text(
                text = if (existing == null) "إضافة موظف للتواصل" else "تعديل بيانات الموظف",
                fontFamily = CairoFontFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Photo picker row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ContactAvatar(
                        photoPath = photoPath,
                        name = name.ifBlank { role.labelAr },
                        role = role,
                        size = 62.dp,
                        showHalo = false,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.height(44.dp).testTag("contact_pick_photo_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoPath.isBlank()) "اختيار صورة" else "تغيير الصورة",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (photoPath.isNotBlank()) {
                            TextButton(
                                onClick = { photoPath = "" },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(14.dp), tint = AppColors.ErrorText)
                                Spacer(Modifier.width(4.dp))
                                Text("إزالة الصورة", fontFamily = CairoFontFamily, fontSize = 11.sp, color = AppColors.ErrorText)
                            }
                        }
                    }
                }

                // Quick import from Master Data employees
                if (staffEmployees.isNotEmpty() && existing == null) {
                    Box {
                        OutlinedButton(
                            onClick = { staffMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استيراد اسم من قاعدة الموظفين", fontFamily = CairoFontFamily, fontSize = 12.sp)
                        }
                        DropdownMenu(
                            expanded = staffMenuExpanded,
                            onDismissRequest = { staffMenuExpanded = false },
                        ) {
                            staffEmployees.take(40).forEach { emp ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${emp.name} — ${emp.jobTitle.ifBlank { emp.area }}",
                                            fontFamily = CairoFontFamily,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    onClick = {
                                        staffMenuExpanded = false
                                        name = emp.name
                                        nameError = false
                                        if (department.isBlank()) department = emp.area
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError && it.isNotBlank()) nameError = false
                    },
                    label = { Text("اسم الموظف *", fontFamily = CairoFontFamily) },
                    isError = nameError,
                    supportingText = if (nameError) { { Text("الاسم مطلوب", fontFamily = CairoFontFamily, color = AppColors.ErrorText) } } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الجوال", fontFamily = CairoFontFamily) },
                    placeholder = { Text("+967 7XX XXX XXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_phone_input"),
                    shape = RoundedCornerShape(10.dp),
                )

                // 7-Level Job Role Selector
                Text(
                    text = "التوصيف الوظيفي (المستوى الشجري):",
                    fontFamily = CairoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ContactRole.entries.forEach { option ->
                        val selected = role == option
                        FilterChip(
                            selected = selected,
                            onClick = {
                                role = option
                                if (option == ContactRole.MANAGER) parentId = null
                            },
                            label = {
                                Text(
                                    option.labelAr,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = option.color,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.testTag("contact_role_chip_${option.key}"),
                        )
                    }
                }

                // Direct Manager / Parent link inside the org tree
                if (eligibleParents.isNotEmpty() && role != ContactRole.MANAGER) {
                    Box {
                        OutlinedButton(
                            onClick = { parentMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AppColors.Border),
                        ) {
                            Icon(Icons.Outlined.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Primary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "يتبع مباشرة لـ: $selectedParentName",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                color = AppColors.TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DropdownMenu(
                            expanded = parentMenuExpanded,
                            onDismissRequest = { parentMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("بدون مدير مباشر (مستوى رئيسي)", fontFamily = CairoFontFamily) },
                                onClick = {
                                    parentMenuExpanded = false
                                    parentId = null
                                },
                            )
                            eligibleParents.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.name} — ${p.role.labelAr}", fontFamily = CairoFontFamily) },
                                    onClick = {
                                        parentMenuExpanded = false
                                        parentId = p.id
                                    },
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("القسم / المنطقة / الوردية", fontFamily = CairoFontFamily) },
                    placeholder = { Text("Area1 / AREA2 / shift staff") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات إضافية", fontFamily = CairoFontFamily) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                        shakeKey++
                        FeedbackHelper.playErrorSoundAndHaptic(context)
                        return@Button
                    }
                    onSave(
                        ContactMember(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            phone = phone.trim(),
                            role = role,
                            parentId = parentId,
                            department = department.trim(),
                            photoPath = photoPath,
                            notes = notes.trim(),
                            createdAt = existing?.createdAt.orEmpty(),
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("contact_save_button"),
            ) {
                Text("حفظ", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", fontFamily = CairoFontFamily)
            }
        },
    )
}

private suspend fun copyUriToContactPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
        val outFile = File(dir, "emp_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        outFile.absolutePath
    }.getOrNull()
}

private fun launchDial(context: Context, phone: String) {
    val cleaned = phone.filter { it.isDigit() || it == '+' }
    if (cleaned.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")))
    }.onFailure {
        Toast.makeText(context, "تعذر فتح تطبيق الاتصال", Toast.LENGTH_SHORT).show()
    }
}

private fun launchSms(context: Context, phone: String) {
    val cleaned = phone.filter { it.isDigit() || it == '+' }
    if (cleaned.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")))
    }.onFailure {
        Toast.makeText(context, "تعذر فتح الرسائل", Toast.LENGTH_SHORT).show()
    }
}

private fun launchWhatsApp(context: Context, phone: String) {
    val digits = phone.filter { it.isDigit() }
    if (digits.isEmpty()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "تطبيق واتساب غير متوفر", Toast.LENGTH_SHORT).show()
    }
}

private fun copyPhone(context: Context, phone: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Phone", phone))
}
