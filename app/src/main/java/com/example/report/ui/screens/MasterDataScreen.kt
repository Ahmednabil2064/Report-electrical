package com.example.report.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.WorkCategory
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.ExcelImportService
import com.example.report.data.service.PdfService
import com.example.report.ui.components.AccordionSectionCard
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.GitHubUpdatesAccordionCard
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.SupabaseSyncAccordionCard
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.errorShake
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun MasterDataScreen(
    equipmentList: List<EquipmentItem>,
    employees: List<Employee>,
    refreshToken: Int,
    repository: MaintenanceRepository,
    pdfService: PdfService,
    onMasterDataUpdated: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var empQuery by remember { mutableStateOf("") }
    var eqQuery by remember { mutableStateOf("") }
    var catQuery by remember { mutableStateOf("") }
    var totalReports by remember { mutableIntStateOf(0) }
    var categories by remember { mutableStateOf<List<WorkCategory>>(emptyList()) }
    var menuExpanded by remember { mutableStateOf(false) }
    var backupBusy by remember { mutableStateOf(false) }
    var activeToolPanel by remember { mutableStateOf<Int?>(null) }

    var empDialogState by remember { mutableStateOf<Pair<Boolean, Employee?>>(false to null) }
    var eqDialogState by remember { mutableStateOf<Pair<Boolean, EquipmentItem?>>(false to null) }
    var catDialogState by remember { mutableStateOf<Pair<Boolean, WorkCategory?>>(false to null) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    suspend fun loadMeta() {
        totalReports = repository.getTotalReportsCount()
        categories = repository.getWorkCategories()
    }

    LaunchedEffect(refreshToken) { loadMeta() }

    fun readFileName(uri: Uri): String {
        var name = "import.csv"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0) ?: name
        }
        return name
    }

    val importEmpLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (bytes, name) = withContext(Dispatchers.IO) {
                    val b = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    b to readFileName(uri)
                }
                val parsed = ExcelImportService.extractEmployees(ExcelImportService.parseTableBytes(bytes, name))
                if (parsed.isEmpty()) {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar("Could not find employees. Expected columns: Code No, Name, Job Title, SAP No, Area.")
                } else {
                    val added = repository.upsertEmployeeBatch(parsed)
                    onMasterDataUpdated()
                    snackbarHostState.showSnackbar("Imported $added employees from $name.")
                }
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Import failed: ${e.message}")
            }
        }
    }

    val importEqLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (bytes, name) = withContext(Dispatchers.IO) {
                    val b = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                    b to readFileName(uri)
                }
                val parsed = ExcelImportService.extractEquipment(ExcelImportService.parseTableBytes(bytes, name))
                if (parsed.isEmpty()) {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar("Could not find equipment tags. Expected columns: Motor Tag, Description, KW, V, RPM.")
                } else {
                    val added = repository.upsertEquipmentBatch(parsed)
                    onMasterDataUpdated()
                    snackbarHostState.showSnackbar("Imported $added equipment tags from $name.")
                }
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Import failed: ${e.message}")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            try {
                val summary = repository.restoreFullBackupFromUri(uri)
                onMasterDataUpdated()
                loadMeta()
                snackbarHostState.showSnackbar(summary.toArabicSummary())
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("فشلت الاستعادة: ${e.message}")
            } finally {
                backupBusy = false
            }
        }
    }

    val saveZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            try {
                repository.saveFullBackupZipToUri(uri)
                snackbarHostState.showSnackbar("تم حفظ النسخة الاحتياطية الكاملة (ZIP) بنجاح.")
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("تعذر حفظ ملف ZIP: ${e.message}")
            } finally {
                backupBusy = false
            }
        }
    }

    fun exportBackup() {
        if (backupBusy) return
        scope.launch {
            backupBusy = true
            try {
                val outFile = repository.createFullBackupZipFile()
                val stamp = MaintenanceRepository.todayKey()
                pdfService.shareFileGeneric(
                    file = outFile,
                    mimeType = "application/zip",
                    message = "نسخة احتياطية كاملة لتطبيق REPORT ($stamp)",
                    subject = "REPORT Full Backup ($stamp)",
                )
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("فشل إنشاء ملف ZIP: ${e.message}")
            } finally {
                backupBusy = false
            }
        }
    }

    fun saveBackupToDevice() {
        if (backupBusy) return
        val stamp = MaintenanceRepository.todayKey()
        saveZipLauncher.launch("REPORT_FullBackup_$stamp.zip")
    }

    fun launchRestore() {
        if (backupBusy) return
        restoreBackupLauncher.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/json",
                "application/octet-stream",
                "*/*",
            ),
        )
    }

    val subTabs = listOf(
        "Staff (${employees.size})",
        "Tags (${equipmentList.size})",
        "Types (${categories.size})",
    )

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Master Data & Backup",
                subtitle = "${employees.size} Staff • ${equipmentList.size} Tags • $totalReports Reports",
                showLogo = false,
                actions = {
                    val tabName = when (selectedSubTab) {
                        0 -> "Staff Directory (${employees.size})"
                        1 -> "Equipment Tags (${equipmentList.size})"
                        else -> "Work Categories (${categories.size})"
                    }
                    TopBarExportActions(
                        pdfTestTag = "master_data_export_pdf_button",
                        whatsappTestTag = "master_data_share_whatsapp_button",
                        onExportPdf = {
                            scope.launch {
                                val file = pdfService.generateMasterDataPdf(selectedSubTab, employees, equipmentList, categories)
                                pdfSheetFile = file to tabName
                            }
                        },
                        onShareWhatsApp = {
                            scope.launch {
                                val file = pdfService.generateMasterDataPdf(selectedSubTab, employees, equipmentList, categories)
                                pdfService.sharePdfToWhatsApp(file, "Master Data — $tabName")
                            }
                        },
                    )
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("master_data_menu_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Backup menu", tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Share Full ZIP Backup") },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = { menuExpanded = false; exportBackup() },
                            )
                            DropdownMenuItem(
                                text = { Text("Save Full ZIP Backup") },
                                leadingIcon = { Icon(Icons.Outlined.SaveAlt, contentDescription = null) },
                                onClick = { menuExpanded = false; saveBackupToDevice() },
                            )
                            DropdownMenuItem(
                                text = { Text("Restore Backup (ZIP / JSON)") },
                                leadingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    launchRestore()
                                },
                            )
                        }
                    }
                },
                bottomContent = {
                    // Sleek pill segmented selector embedded in header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        subTabs.forEachIndexed { idx, label ->
                            val active = selectedSubTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AppColors.AccentBright else Color.Transparent)
                                    .clickable { selectedSubTab = idx },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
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
                    .widthIn(max = 760.dp),
            ) {
                // On-Demand Animated Full ZIP Backup & Restore Panel
                AccordionSectionCard(
                    title = "نسخة احتياطية كاملة (ZIP)",
                    subtitle = if (backupBusy) "جاري المعالجة..." else "اضغط للمشاركة أو الحفظ أو الاستعادة محلياً",
                    icon = Icons.Outlined.FolderZip,
                    accentColor = AppColors.Primary,
                    badgeText = if (backupBusy) "..." else "ZIP",
                    expanded = activeToolPanel == 1 || backupBusy,
                    onToggle = { if (!backupBusy) activeToolPanel = if (activeToolPanel == 1) null else 1 },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 2.dp),
                    testTag = "master_backup_accordion",
                ) {
                    Text(
                        text = "تشمل كل الجداول والتقارير والصور وجهات الاتصال ومؤشرات Flow وتستعاد بعد التحديث أو إعادة التثبيت.",
                        fontSize = 11.sp,
                        color = AppColors.TextMuted,
                        lineHeight = 15.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    if (backupBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = AppColors.Primary)
                            Spacer(Modifier.width(10.dp))
                            Text("جاري إنشاء أو استعادة النسخة الاحتياطية...", fontSize = 12.sp, color = AppColors.Primary)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { exportBackup() },
                                enabled = !backupBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_full_zip_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مشاركة", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { saveBackupToDevice() },
                                enabled = !backupBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_full_zip_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.Primary)
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AppColors.Primary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { launchRestore() },
                                enabled = !backupBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("restore_full_zip_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppColors.Border),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = AppColors.TextDark)
                                Spacer(Modifier.width(4.dp))
                                Text("استعادة", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AppColors.TextDark, maxLines = 1)
                            }
                        }
                    }
                }

                // On-Demand Animated Supabase Cloud Sync Panel (auto-collapses others)
                SupabaseSyncAccordionCard(
                    expanded = activeToolPanel == 2,
                    onToggle = { activeToolPanel = if (activeToolPanel == 2) null else 2 },
                    repository = repository,
                    onDataRestored = {
                        onMasterDataUpdated()
                        scope.launch { loadMeta() }
                    },
                    onShowMessage = { msg, isError ->
                        if (isError) FeedbackHelper.playErrorSoundAndHaptic(context)
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp),
                )

                // On-Demand Animated GitHub Releases Updates Panel (auto-collapses others)
                GitHubUpdatesAccordionCard(
                    expanded = activeToolPanel == 3,
                    onToggle = { activeToolPanel = if (activeToolPanel == 3) null else 3 },
                    onShowMessage = { msg, isError ->
                        if (isError) FeedbackHelper.playErrorSoundAndHaptic(context)
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp),
                )

                when (selectedSubTab) {
                    0 -> {
                        val filtered = remember(employees, empQuery) {
                            val q = empQuery.trim().lowercase(Locale.ROOT)
                            employees.filter {
                                q.isEmpty() ||
                                    it.codeNo.lowercase(Locale.ROOT).contains(q) ||
                                    it.sapNo.lowercase(Locale.ROOT).contains(q) ||
                                    it.name.lowercase(Locale.ROOT).contains(q) ||
                                    it.jobTitle.lowercase(Locale.ROOT).contains(q) ||
                                    it.area.lowercase(Locale.ROOT).contains(q)
                            }
                        }
                        Column(modifier = Modifier.padding(14.dp, 12.dp, 14.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { importEmpLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Excel/CSV", fontSize = 12.5.sp, color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { empDialogState = true to null },
                                    modifier = Modifier.height(48.dp).testTag("add_employee_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(
                                value = empQuery,
                                onValueChange = { empQuery = it },
                                placeholder = { Text("Search employee code, SAP, name...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AppColors.Primary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.Surface,
                                    unfocusedContainerColor = AppColors.Surface,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            items(filtered, key = { it.codeNo }) { emp ->
                                var itemMenu by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AppColors.Surface,
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(AppColors.PrimarySoft)
                                                .border(1.dp, AppColors.Primary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                emp.codeNo,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.Primary,
                                                maxLines = 1,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(emp.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextDark)
                                            val sub = listOfNotNull(
                                                emp.jobTitle.takeIf { it.isNotBlank() },
                                                emp.sapNo.takeIf { it.isNotBlank() }?.let { "SAP: $it" },
                                                emp.area.takeIf { it.isNotBlank() },
                                            ).joinToString(" • ")
                                            if (sub.isNotBlank()) Text(sub, fontSize = 11.5.sp, color = AppColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box {
                                            IconButton(onClick = { itemMenu = true }) {
                                                Icon(Icons.Outlined.MoreVert, contentDescription = "Employee options", tint = AppColors.TextMuted)
                                            }
                                            DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                                DropdownMenuItem(text = { Text("Edit") }, onClick = { itemMenu = false; empDialogState = true to emp })
                                                DropdownMenuItem(text = { Text("Delete", color = AppColors.ErrorText) }, onClick = {
                                                    itemMenu = false
                                                    scope.launch {
                                                        repository.deleteEmployee(emp.codeNo)
                                                        onMasterDataUpdated()
                                                    }
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val filtered = remember(equipmentList, eqQuery) {
                            val q = eqQuery.trim().lowercase(Locale.ROOT)
                            equipmentList.filter {
                                q.isEmpty() ||
                                    it.tag.lowercase(Locale.ROOT).contains(q) ||
                                    it.description.lowercase(Locale.ROOT).contains(q) ||
                                    it.make.lowercase(Locale.ROOT).contains(q) ||
                                    it.serialNumber.lowercase(Locale.ROOT).contains(q) ||
                                    it.sapCode.lowercase(Locale.ROOT).contains(q) ||
                                    it.frame.lowercase(Locale.ROOT).contains(q)
                            }
                        }
                        Column(modifier = Modifier.padding(14.dp, 12.dp, 14.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { importEqLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = AppColors.Primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Excel/CSV", fontSize = 12.5.sp, color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { eqDialogState = true to null },
                                    modifier = Modifier.height(48.dp).testTag("add_equipment_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Tag", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedTextField(
                                value = eqQuery,
                                onValueChange = { eqQuery = it },
                                placeholder = { Text("Search tag, name, serial no, SAP code...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AppColors.Primary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.Surface,
                                    unfocusedContainerColor = AppColors.Surface,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            items(filtered, key = { it.tag }) { eq ->
                                var itemMenu by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AppColors.Surface,
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            TagChip(text = eq.tag)
                                            Spacer(Modifier.height(4.dp))
                                            Text(eq.description, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextDark)
                                            if (eq.quickSpecSummary.isNotBlank()) {
                                                Text(eq.quickSpecSummary, fontFamily = MonoFontFamily, fontSize = 10.sp, color = AppColors.TextMuted)
                                            }
                                            val idLine = listOfNotNull(
                                                eq.serialNumber.takeIf { it.isNotBlank() }?.let { "S/N: $it" },
                                                eq.sapCode.takeIf { it.isNotBlank() }?.let { "SAP: $it" },
                                                eq.frame.takeIf { it.isNotBlank() }?.let { "Frame: $it" },
                                            ).joinToString("  •  ")
                                            if (idLine.isNotBlank()) {
                                                Text(
                                                    text = idLine,
                                                    fontFamily = MonoFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppColors.PrimaryLight,
                                                )
                                            }
                                        }
                                        Box {
                                            IconButton(onClick = { itemMenu = true }) {
                                                Icon(Icons.Outlined.MoreVert, contentDescription = "Equipment options", tint = AppColors.TextMuted)
                                            }
                                            DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                                DropdownMenuItem(text = { Text("Edit") }, onClick = { itemMenu = false; eqDialogState = true to eq })
                                                DropdownMenuItem(text = { Text("Delete", color = AppColors.ErrorText) }, onClick = {
                                                    itemMenu = false
                                                    scope.launch {
                                                        repository.deleteEquipment(eq.tag)
                                                        onMasterDataUpdated()
                                                    }
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val filtered = remember(categories, catQuery) {
                            val q = catQuery.trim().lowercase(Locale.ROOT)
                            categories.filter {
                                q.isEmpty() ||
                                    it.name.lowercase(Locale.ROOT).contains(q) ||
                                    it.description.lowercase(Locale.ROOT).contains(q)
                            }
                        }
                        Column(modifier = Modifier.padding(14.dp, 12.dp, 14.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { catDialogState = true to null },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_category_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Work Category", fontWeight = FontWeight.Bold)
                            }
                            OutlinedTextField(
                                value = catQuery,
                                onValueChange = { catQuery = it },
                                placeholder = { Text("Search categories...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AppColors.Primary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppColors.Surface,
                                    unfocusedContainerColor = AppColors.Surface,
                                    unfocusedBorderColor = AppColors.Border,
                                ),
                            )
                            Text(
                                "Categories marked inactive remain in historical records and are not deleted.",
                                fontSize = 11.sp,
                                color = AppColors.TextMuted,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            items(filtered, key = { it.id }) { cat ->
                                var itemMenu by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = AppColors.Surface,
                                    border = BorderStroke(1.dp, AppColors.Border),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 11.dp, bottom = 11.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (cat.isActive) AppColors.PrimarySoft else AppColors.SurfaceMuted),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Outlined.Category,
                                                contentDescription = null,
                                                tint = if (cat.isActive) AppColors.Primary else AppColors.TextMuted,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cat.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AppColors.TextDark)
                                            if (cat.description.isNotBlank()) Text(cat.description, fontSize = 12.sp, color = AppColors.TextMuted)
                                        }
                                        Text(
                                            text = if (cat.isActive) "Active" else "Inactive",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cat.isActive) AppColors.SuccessText else AppColors.TextMuted,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (cat.isActive) AppColors.SuccessBg else AppColors.SurfaceMuted)
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                        Box {
                                            IconButton(onClick = { itemMenu = true }) {
                                                Icon(Icons.Outlined.MoreVert, contentDescription = "Category options", tint = AppColors.TextMuted)
                                            }
                                            DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                                                DropdownMenuItem(text = { Text("Edit") }, onClick = { itemMenu = false; catDialogState = true to cat })
                                                DropdownMenuItem(
                                                    text = { Text(if (cat.isActive) "Deactivate" else "Already inactive") },
                                                    onClick = {
                                                        itemMenu = false
                                                        scope.launch {
                                                            repository.deactivateWorkCategory(cat.id)
                                                            loadMeta()
                                                        }
                                                    },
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
        }
    }

    if (empDialogState.first) {
        val existing = empDialogState.second
        var code by remember(existing) { mutableStateOf(existing?.codeNo.orEmpty()) }
        var sap by remember(existing) { mutableStateOf(existing?.sapNo.orEmpty()) }
        var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
        var title by remember(existing) { mutableStateOf(existing?.jobTitle.orEmpty()) }
        var area by remember(existing) { mutableStateOf(existing?.area.orEmpty()) }
        var codeError by remember(existing) { mutableStateOf(false) }
        var nameError by remember(existing) { mutableStateOf(false) }
        var shakeKey by remember(existing) { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { empDialogState = false to null },
            modifier = Modifier.errorShake(shakeKey),
            title = { Text(if (existing == null) "Add Employee" else "Edit Employee", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            code = it
                            if (codeError && it.isNotBlank()) codeError = false
                        },
                        label = { Text("Code No. *") },
                        enabled = existing == null,
                        isError = codeError,
                        supportingText = if (codeError) {{ Text("Required", color = AppColors.ErrorText) }} else null,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(sap, { sap = it }, label = { Text("SAP No.") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError && it.isNotBlank()) nameError = false
                        },
                        label = { Text("Full Name *") },
                        isError = nameError,
                        supportingText = if (nameError) {{ Text("Required", color = AppColors.ErrorText) }} else null,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(title, { title = it }, label = { Text("Job Title") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(area, { area = it }, label = { Text("Area / Shift") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cErr = code.isBlank()
                        val nErr = name.isBlank()
                        if (cErr || nErr) {
                            codeError = cErr
                            nameError = nErr
                            shakeKey++
                            FeedbackHelper.playErrorSoundAndHaptic(context)
                            return@Button
                        }
                        scope.launch {
                            repository.upsertEmployee(Employee(code.trim(), sap.trim(), name.trim(), title.trim(), area.trim()))
                            onMasterDataUpdated()
                        }
                        empDialogState = false to null
                    },
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { empDialogState = false to null }) { Text("Cancel") } },
        )
    }

    if (eqDialogState.first) {
        val existing = eqDialogState.second
        var tag by remember(existing) { mutableStateOf(existing?.tag.orEmpty()) }
        var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
        var kw by remember(existing) { mutableStateOf(existing?.kw.orEmpty()) }
        var volt by remember(existing) { mutableStateOf(existing?.voltage.orEmpty()) }
        var rpm by remember(existing) { mutableStateOf(existing?.rpm.orEmpty()) }
        var make by remember(existing) { mutableStateOf(existing?.make.orEmpty()) }
        var de by remember(existing) { mutableStateOf(existing?.bearingDe.orEmpty()) }
        var nde by remember(existing) { mutableStateOf(existing?.bearingNde.orEmpty()) }
        var frame by remember(existing) { mutableStateOf(existing?.frame.orEmpty()) }
        var serialNumber by remember(existing) { mutableStateOf(existing?.serialNumber.orEmpty()) }
        var sapCode by remember(existing) { mutableStateOf(existing?.sapCode.orEmpty()) }
        var tagError by remember(existing) { mutableStateOf(false) }
        var shakeKey by remember(existing) { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { eqDialogState = false to null },
            modifier = Modifier.errorShake(shakeKey),
            title = { Text(if (existing == null) "Add Equipment Tag" else "Edit Equipment", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tag,
                        onValueChange = {
                            tag = it
                            if (tagError && it.isNotBlank()) tagError = false
                        },
                        label = { Text("Tag No. *") },
                        enabled = existing == null,
                        isError = tagError,
                        supportingText = if (tagError) {{ Text("Tag No. is required", color = AppColors.ErrorText) }} else null,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(desc, { desc = it }, label = { Text("Equipment Name *") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = serialNumber,
                            onValueChange = { serialNumber = it },
                            label = { Text("Serial No.") },
                            modifier = Modifier.weight(1f).testTag("eq_serial_number_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                        )
                        OutlinedTextField(
                            value = sapCode,
                            onValueChange = { sapCode = it },
                            label = { Text("SAP Code") },
                            modifier = Modifier.weight(1f).testTag("eq_sap_code_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(kw, { kw = it }, label = { Text("Power kW") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(volt, { volt = it }, label = { Text("Voltage V") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(rpm, { rpm = it }, label = { Text("RPM") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(make, { make = it }, label = { Text("Make") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                    OutlinedTextField(
                        value = frame,
                        onValueChange = { frame = it },
                        label = { Text("Frame (e.g. 225M / 315S)") },
                        modifier = Modifier.fillMaxWidth().testTag("eq_frame_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(de, { de = it }, label = { Text("DE Bearing") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(nde, { nde = it }, label = { Text("NDE Bearing") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tag.isBlank()) {
                            tagError = true
                            shakeKey++
                            FeedbackHelper.playErrorSoundAndHaptic(context)
                            return@Button
                        }
                        scope.launch {
                            repository.upsertEquipment(
                                (existing ?: EquipmentItem(tag = tag.trim())).copy(
                                    tag = tag.trim(),
                                    description = desc.trim(),
                                    kw = kw.trim(),
                                    voltage = volt.trim(),
                                    rpm = rpm.trim(),
                                    make = make.trim(),
                                    frame = frame.trim(),
                                    bearingDe = de.trim(),
                                    bearingNde = nde.trim(),
                                    serialNumber = serialNumber.trim(),
                                    sapCode = sapCode.trim(),
                                ),
                            )
                            onMasterDataUpdated()
                        }
                        eqDialogState = false to null
                    },
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { eqDialogState = false to null }) { Text("Cancel") } },
        )
    }

    if (catDialogState.first) {
        val existing = catDialogState.second
        var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
        var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
        var active by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
        var nameError by remember(existing) { mutableStateOf(false) }
        var shakeKey by remember(existing) { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { catDialogState = false to null },
            modifier = Modifier.errorShake(shakeKey),
            title = { Text(if (existing == null) "Add Work Category" else "Edit Work Category", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError && it.isNotBlank()) nameError = false
                        },
                        label = { Text("Category name *") },
                        isError = nameError,
                        supportingText = if (nameError) {{ Text("Category name is required", color = AppColors.ErrorText) }} else null,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description / Arabic name") }, singleLine = true, shape = RoundedCornerShape(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Active", modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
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
                        scope.launch {
                            try {
                                repository.saveWorkCategory(existing?.id, name, desc, active)
                                loadMeta()
                            } catch (e: Exception) {
                                FeedbackHelper.playErrorSoundAndHaptic(context)
                                snackbarHostState.showSnackbar("Could not save category: ${e.message}")
                            }
                        }
                        catDialogState = false to null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { catDialogState = false to null }) { Text("Cancel") } },
        )
    }

    pdfSheetFile?.let { (file, msg) ->
        PdfActionsSheet(
            pdfFile = file,
            title = "Master Data PDF — $msg",
            shareMessage = "Master Data — $msg",
            pdfService = pdfService,
            onDismiss = { pdfSheetFile = null },
            onNoViewer = {
                scope.launch { snackbarHostState.showSnackbar("No PDF viewer app found.") }
            },
        )
    }
}
