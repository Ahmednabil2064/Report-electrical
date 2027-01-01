package com.example.report.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.ContactMember
import com.example.report.data.model.ContactRole
import com.example.report.data.model.Employee
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.ui.components.AnimatedTreeBranchLine
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.ContactMemberDialog
import com.example.report.ui.components.ContactNodeCard
import com.example.report.ui.components.HeaderAnimationType
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ContactTreeScreen(
    employees: List<Employee>,
    repository: MaintenanceRepository,
    refreshToken: Int,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var members by remember { mutableStateOf<List<ContactMember>>(emptyList()) }
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Org Tree, 1 = By Role Level
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf<ContactRole?>(null) }

    var dialogVisible by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<ContactMember?>(null) }
    var pendingDelete by remember { mutableStateOf<ContactMember?>(null) }

    // Expanded state per node id in Org Tree view (defaults to expanded)
    val collapsedIds = remember { mutableStateMapOf<Long, Boolean>() }

    suspend fun reload() {
        members = repository.getAllContacts()
    }

    LaunchedEffect(refreshToken) { reload() }

    val filteredMembers = remember(members, searchQuery, roleFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        members.filter { m ->
            val roleOk = roleFilter == null || m.role == roleFilter
            val queryOk = q.isEmpty() ||
                m.name.lowercase(Locale.ROOT).contains(q) ||
                m.phone.contains(q) ||
                m.department.lowercase(Locale.ROOT).contains(q) ||
                m.role.labelAr.contains(q) ||
                m.role.labelEn.lowercase(Locale.ROOT).contains(q)
            roleOk && queryOk
        }
    }

    val membersById = remember(members) { members.associateBy { it.id } }
    val childrenByParent = remember(filteredMembers) {
        filteredMembers.filter { it.parentId != null && filteredMembers.any { p -> p.id == it.parentId } }
            .groupBy { it.parentId!! }
    }
    val rootMembers = remember(filteredMembers) {
        val idSet = filteredMembers.map { it.id }.toSet()
        filteredMembers
            .filter { it.parentId == null || it.parentId !in idSet }
            .sortedWith(compareBy<ContactMember> { it.role.level }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingMember = null
                    dialogVisible = true
                },
                containerColor = AppColors.Primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                text = { Text("إضافة موظف", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("contact_add_fab"),
            )
        },
        topBar = {
            BrandedTopBar(
                title = "تواصل بي • الهيكل الوظيفي",
                subtitle = "${members.size} جهة اتصال • شجرة المدير ← الفني",
                showLogo = false,
                headerAnimation = HeaderAnimationType.CONTACT_TREE,
                bottomContent = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tabs = listOf(
                            0 to ("شجرة الهيكل" to Icons.Outlined.AccountTree),
                            1 to ("حسب المستوى" to Icons.Outlined.ViewList),
                        )
                        tabs.forEach { (idx, pair) ->
                            val (label, icon) = pair
                            val active = viewMode == idx
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AppColors.AccentBright else Color.Transparent)
                                    .clickable { viewMode = idx }
                                    .testTag("contact_mode_tab_$idx"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (active) AppColors.PrimaryDeep else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) AppColors.PrimaryDeep else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بالاسم، رقم الجوال، أو المنطقة...", fontFamily = CairoFontFamily) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AppColors.Primary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("contact_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.Surface,
                        unfocusedContainerColor = AppColors.Surface,
                        unfocusedBorderColor = AppColors.Border,
                    ),
                )

                // Role Hierarchy Strip (7 interactive filter chips with live count badges)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = roleFilter == null,
                        onClick = { roleFilter = null },
                        label = {
                            Text(
                                "الكل (${members.size})",
                                fontFamily = CairoFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AppColors.Primary,
                            selectedLabelColor = Color.White,
                        ),
                    )
                    ContactRole.entries.forEach { role ->
                        val count = members.count { it.role == role }
                        val selected = roleFilter == role
                        FilterChip(
                            selected = selected,
                            onClick = { roleFilter = if (selected) null else role },
                            label = {
                                Text(
                                    "${role.labelAr} ($count)",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = role.color,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.testTag("contact_filter_${role.key}"),
                        )
                    }
                }

                if (filteredMembers.isEmpty()) {
                    ContactEmptyState(
                        hasAnyMembers = members.isNotEmpty(),
                        onAddClick = {
                            editingMember = null
                            dialogVisible = true
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (viewMode == 0) {
                            // Animated Organizational Hierarchy Tree
                            itemsIndexed(rootMembers, key = { _, m -> m.id }) { idx, root ->
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(tween(260 + idx * 40)) +
                                        slideInVertically(tween(260 + idx * 40)) { it / 5 },
                                ) {
                                    OrgTreeBranch(
                                        member = root,
                                        depth = 0,
                                        childrenByParent = childrenByParent,
                                        membersById = membersById,
                                        collapsedIds = collapsedIds,
                                        onToggleExpand = { id ->
                                            collapsedIds[id] = !(collapsedIds[id] ?: false)
                                        },
                                        onEdit = { m ->
                                            editingMember = m
                                            dialogVisible = true
                                        },
                                        onDelete = { m -> pendingDelete = m },
                                        onCopiedPhone = { phone ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تم نسخ الرقم: $phone")
                                            }
                                        },
                                    )
                                }
                            }
                        } else {
                            // Grouped 7-Level Hierarchy View (مدير ← فني)
                            val activeRoles = ContactRole.entries.filter { r ->
                                filteredMembers.any { it.role == r }
                            }
                            activeRoles.forEachIndexed { rIdx, role ->
                                val group = filteredMembers.filter { it.role == role }
                                item(key = "role_hdr_${role.key}") {
                                    if (rIdx > 0) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AnimatedTreeBranchLine(
                                                accentColor = role.color,
                                                modifier = Modifier.width(24.dp).height(24.dp),
                                            )
                                        }
                                    }
                                    RoleTierBanner(role = role, count = group.size)
                                }
                                itemsIndexed(group, key = { _, m -> "grp_${m.id}" }) { idx, member ->
                                    ContactNodeCard(
                                        member = member,
                                        childCount = 0,
                                        expanded = false,
                                        parentName = member.parentId?.let { membersById[it]?.name },
                                        onToggleExpand = {},
                                        onEdit = {
                                            editingMember = member
                                            dialogVisible = true
                                        },
                                        onDelete = { pendingDelete = member },
                                        onCopiedPhone = { phone ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تم نسخ الرقم: $phone")
                                            }
                                        },
                                        modifier = Modifier.animateContentSize(spring()),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (dialogVisible) {
        ContactMemberDialog(
            existing = editingMember,
            allMembers = members,
            staffEmployees = employees,
            onDismiss = { dialogVisible = false },
            onSave = { saved ->
                dialogVisible = false
                scope.launch {
                    repository.saveContact(saved)
                    reload()
                    snackbarHostState.showSnackbar(
                        if (saved.id == 0L) "تمت إضافة ${saved.name} إلى الهيكل" else "تم تحديث بيانات ${saved.name}",
                    )
                }
            },
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف جهة الاتصال", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "هل تريد حذف ${target.name} (${target.role.labelAr}) من شجرة التواصل؟",
                    fontFamily = CairoFontFamily,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            repository.deleteContact(target.id)
                            reload()
                            snackbarHostState.showSnackbar("تم حذف ${target.name}")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.ErrorText),
                ) {
                    Text("حذف", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("إلغاء", fontFamily = CairoFontFamily)
                }
            },
        )
    }
}

@Composable
private fun OrgTreeBranch(
    member: ContactMember,
    depth: Int,
    childrenByParent: Map<Long, List<ContactMember>>,
    membersById: Map<Long, ContactMember>,
    collapsedIds: Map<Long, Boolean>,
    onToggleExpand: (Long) -> Unit,
    onEdit: (ContactMember) -> Unit,
    onDelete: (ContactMember) -> Unit,
    onCopiedPhone: (String) -> Unit,
    visited: Set<Long> = emptySet(),
) {
    if (member.id in visited) return
    val nextVisited = visited + member.id
    val children = childrenByParent[member.id].orEmpty()
        .sortedWith(compareBy<ContactMember> { it.role.level }.thenBy { it.name.lowercase(Locale.ROOT) })
    val isExpanded = !(collapsedIds[member.id] ?: false)

    Column(modifier = Modifier.fillMaxWidth().animateContentSize(spring())) {
        ContactNodeCard(
            member = member,
            childCount = children.size,
            expanded = isExpanded,
            parentName = if (depth == 0) member.parentId?.let { membersById[it]?.name } else null,
            onToggleExpand = { onToggleExpand(member.id) },
            onEdit = { onEdit(member) },
            onDelete = { onDelete(member) },
            onCopiedPhone = onCopiedPhone,
        )

        AnimatedVisibility(
            visible = isExpanded && children.isNotEmpty(),
            enter = expandVertically(spring(dampingRatio = 0.78f, stiffness = 360f)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
            val indent = (depth.coerceAtMost(4) * 0 + 18).dp
            Row(modifier = Modifier.fillMaxWidth().padding(start = indent, top = 6.dp)) {
                AnimatedTreeBranchLine(
                    accentColor = member.role.color,
                    modifier = Modifier.width(16.dp).height(46.dp * children.size.coerceAtMost(6)),
                )
                Spacer(Modifier.width(6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    children.forEach { child ->
                        OrgTreeBranch(
                            member = child,
                            depth = depth + 1,
                            childrenByParent = childrenByParent,
                            membersById = membersById,
                            collapsedIds = collapsedIds,
                            onToggleExpand = onToggleExpand,
                            onEdit = onEdit,
                            onDelete = onDelete,
                            onCopiedPhone = onCopiedPhone,
                            visited = nextVisited,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleTierBanner(role: ContactRole, count: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = role.color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, role.color.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(role.color),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${role.level + 1}",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role.labelAr,
                    fontFamily = CairoFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = role.color,
                )
                Text(
                    text = role.labelEn,
                    fontSize = 10.5.sp,
                    color = AppColors.TextMuted,
                )
            }
            Surface(
                shape = CircleShape,
                color = role.color.copy(alpha = 0.16f),
            ) {
                Text(
                    text = "$count",
                    fontFamily = MonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = role.color,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ContactEmptyState(
    hasAnyMembers: Boolean,
    onAddClick: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "empty_tree_float")
    val bobY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob_y",
    )
    Box(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer { translationY = bobY }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(AppColors.Primary, Color(0xFF0F766E)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.ContactPhone,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = if (hasAnyMembers) "لا توجد نتائج مطابقة للبحث" else "ابدأ بناء شجرة التواصل",
                    fontFamily = CairoFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (hasAnyMembers) {
                        "جرّب مسح البحث أو تغيير تصفية المستوى الوظيفي."
                    } else {
                        "أضف المدير ورئيس القسم والمشرف الأول والثاني ومسؤول المنطقة والمهندس والفني مع صورهم وأرقام الاتصال."
                    },
                    fontFamily = CairoFontFamily,
                    fontSize = 12.5.sp,
                    color = AppColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
                if (!hasAnyMembers) {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                        modifier = Modifier.height(48.dp).testTag("contact_empty_add_button"),
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة أول موظف", fontFamily = CairoFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
