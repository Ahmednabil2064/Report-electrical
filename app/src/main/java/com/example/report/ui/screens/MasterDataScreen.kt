package com.example.report.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import android.content.Intent
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.report.data.service.AUTO_BACKUP_FILE_NAME
import com.example.report.data.service.BACKUP_DIR_NAME
import com.example.report.data.service.ExcelImportService
import com.example.report.data.service.LocalBackupManager
import com.example.report.data.service.LocalBackupStatus
import com.example.report.data.service.NameplateScanState
import com.example.report.data.service.NameplateScannerService
import com.example.report.data.service.PdfService
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.FeedbackHelper
import com.example.report.ui.components.NameplateScanBanner
import com.example.report.ui.components.NameplateSourceDialog
import com.example.report.ui.components.PdfActionsSheet
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.TopBarExportActions
import com.example.report.ui.components.createTempNameplatePhotoUri
import com.example.report.ui.components.errorShake
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    backupManager: LocalBackupManager? = null,
    onMasterDataUpdated: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val localBackup = remember(backupManager, context) { backupManager ?: LocalBackupManager(context.applicationContext) }
    var backupStatus by remember { mutableStateOf(localBackup.getStatus()) }
    var backupBusy by remember { mutableStateOf(false) }

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var empQuery by remember { mutableStateOf("") }
    var eqQuery by remember { mutableStateOf("") }
    var catQuery by remember { mutableStateOf("") }
    var totalReports by remember { mutableIntStateOf(0) }
    var categories by remember { mutableStateOf<List<WorkCategory>>(emptyList()) }
    var menuExpanded by remember { mutableStateOf(false) }

    var empDialogState by remember { mutableStateOf<Pair<Boolean, Employee?>>(false to null) }
    var eqDialogState by remember { mutableStateOf<Pair<Boolean, EquipmentItem?>>(false to null) }
    var catDialogState by remember { mutableStateOf<Pair<Boolean, WorkCategory?>>(false to null) }
    var pdfSheetFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val nameplateScanner = remember(context) { NameplateScannerService(context.applicationContext) }
    var showNameplateSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var nameplateScanState by remember { mutableStateOf<NameplateScanState>(NameplateScanState.Idle) }
    var nameplateScanJob by remember { mutableStateOf<Job?>(null) }

    fun resetNameplateScan() {
        nameplateScanJob?.cancel()
        nameplateScanJob = null
        nameplateScanState = NameplateScanState.Idle
    }

    fun startNameplateScan(uri: Uri) {
        if (!eqDialogState.first) {
            eqDialogState = true to null
        }
        nameplateScanJob?.cancel()
        nameplateScanState = NameplateScanState.Scanning(uri)
        nameplateScanJob = scope.launch {
            try {
                val extracted = nameplateScanner.scanNameplate(uri)
                nameplateScanState = NameplateScanState.Success(uri, extracted)
                FeedbackHelper.playSuccessChime()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                nameplateScanState = NameplateScanState.Error(
                    previewUri = uri,
                    message = e.localizedMessage ?: "Failed to analyze the motor nameplate photo.",
                )
            }
        }
    }

    val takeNameplatePhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { saved ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (saved && uri != null) {
            startNameplateScan(uri)
        }
    }

    val pickNameplatePhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            startNameplateScan(uri)
        }
    }

    fun launchNameplateCamera() {
        try {
            val uri = createTempNameplatePhotoUri(context)
            pendingCameraUri = uri
            takeNameplatePhotoLauncher.launch(uri)
        } catch (e: Exception) {
            FeedbackHelper.playErrorSoundAndHaptic(context)
            scope.launch { snackbarHostState.showSnackbar("Camera unavailable: ${e.message}") }
        }
    }

    fun launchNameplateGallery() {
        pickNameplatePhotoLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    suspend fun loadMeta() {
        totalReports = repository.getTotalReportsCount()
        categories = repository.getWorkCategories()
        backupStatus = localBackup.getStatus()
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
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                val res = repository.restoreBackupJson(raw)
                onMasterDataUpdated()
                loadMeta()
                FeedbackHelper.playSuccessChime()
                snackbarHostState.showSnackbar(
                    "Restored ${res.reports} reports, ${res.employees} staff, ${res.equipment} tags, ${res.vibrations} vibration logs.",
                )
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Invalid backup file: ${e.message}")
            } finally {
                backupBusy = false
            }
        }
    }

    val chooseBackupFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri == null) return@rememberLauncherForActivityResult
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        localBackup.setCustomFolderUri(treeUri)
        scope.launch {
            backupBusy = true
            try {
                val json = repository.exportBackupJson()
                val res = localBackup.writeBackupToDevice(json)
                backupStatus = localBackup.getStatus()
                if (res.success) {
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar("Backup folder saved: ${res.location}")
                } else {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar("Backup failed: ${res.error}")
                }
            } finally {
                backupBusy = false
            }
        }
    }

    val saveBackupAsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            try {
                val json = repository.exportBackupJson()
                val res = localBackup.writeBackupToUri(uri, json)
                backupStatus = localBackup.getStatus()
                if (res.success) {
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar("Saved backup (${res.sizeBytes / 1024} KB).")
                } else {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar("Save failed: ${res.error}")
                }
            } finally {
                backupBusy = false
            }
        }
    }

    fun runBackupNow() {
        scope.launch {
            backupBusy = true
            try {
                val json = repository.exportBackupJson()
                val res = localBackup.writeBackupToDevice(json)
                backupStatus = localBackup.getStatus()
                if (res.success) {
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar("Backup saved to ${res.location}")
                } else {
                    FeedbackHelper.playErrorSoundAndHaptic(context)
                    snackbarHostState.showSnackbar("Backup failed: ${res.error}")
                }
            } finally {
                backupBusy = false
            }
        }
    }

    fun restoreLatestDeviceBackup() {
        scope.launch {
            backupBusy = true
            try {
                val raw = localBackup.tryReadLatestDeviceBackup()
                if (raw.isNullOrBlank()) {
                    FeedbackHelper.playWarningChime(context)
                    snackbarHostState.showSnackbar("No auto-backup found in Downloads/$BACKUP_DIR_NAME. Pick a JSON file instead.")
                } else {
                    val res = repository.restoreBackupJson(raw)
                    onMasterDataUpdated()
                    loadMeta()
                    FeedbackHelper.playSuccessChime()
                    snackbarHostState.showSnackbar(
                        "Restored ${res.reports} reports, ${res.employees} staff, ${res.equipment} tags, ${res.vibrations} vibration logs.",
                    )
                }
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Restore failed: ${e.message}")
            } finally {
                backupBusy = false
            }
        }
    }

    fun exportBackup() {
        scope.launch {
            try {
                val jsonStr = repository.exportBackupJson()
                val stamp = MaintenanceRepository.todayKey()
                val outFile = withContext(Dispatchers.IO) {
                    File(context.cacheDir, "CementMaintBackup_$stamp.json").apply { writeText(jsonStr) }
                }
                pdfService.shareFileGeneric(outFile, "application/json", "Cement Maint Log Backup ($stamp)", "Cement Maint Log Backup ($stamp)")
            } catch (e: Exception) {
                FeedbackHelper.playErrorSoundAndHaptic(context)
                snackbarHostState.showSnackbar("Backup failed: ${e.message}")
            }
        }
    }

    val subTabs = listOf(
        "Staff",
        "Tags",
        "Types",
        "Backup",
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
                                text = { Text("Export JSON Backup") },
                                leadingIcon = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                                onClick = { menuExpanded = false; exportBackup() },
                            )
                            DropdownMenuItem(
                                text = { Text("Restore JSON Backup") },
                                leadingIcon = { Icon(Icons.Outlined.Restore, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    restoreBackupLauncher.launch(arrayOf("application/json", "text/*"))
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
                                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp), tint = AppColors.Primary)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Excel/CSV", fontSize = 12.sp, color = AppColors.Primary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showNameplateSourceDialog = true },
                                    modifier = Modifier.height(48.dp).testTag("scan_nameplate_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AppColors.Accent.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.AccentSoft.copy(alpha = 0.65f)),
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = "Scan motor nameplate", modifier = Modifier.size(18.dp), tint = AppColors.Accent)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Scan", fontSize = 12.sp, color = AppColors.WarningText, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        resetNameplateScan()
                                        eqDialogState = true to null
                                    },
                                    modifier = Modifier.height(48.dp).testTag("add_equipment_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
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
                                                DropdownMenuItem(text = { Text("Edit") }, onClick = { itemMenu = false; resetNameplateScan(); eqDialogState = true to eq })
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

                    3 -> {
                        LocalBackupTab(
                            status = backupStatus,
                            busy = backupBusy,
                            totalReports = totalReports,
                            staffCount = employees.size,
                            equipmentCount = equipmentList.size,
                            onToggleAuto = { enabled ->
                                localBackup.setAutoEnabled(enabled)
                                backupStatus = localBackup.getStatus()
                                if (enabled) runBackupNow()
                            },
                            onBackupNow = { runBackupNow() },
                            onChooseFolder = { chooseBackupFolderLauncher.launch(null) },
                            onSaveAs = {
                                val stamp = MaintenanceRepository.todayKey()
                                saveBackupAsLauncher.launch("REPORT_Backup_$stamp.json")
                            },
                            onRestoreLatest = { restoreLatestDeviceBackup() },
                            onPickRestoreFile = { restoreBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                            onShareBackup = { exportBackup() },
                        )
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

    if (showNameplateSourceDialog) {
        NameplateSourceDialog(
            onTakePhoto = {
                showNameplateSourceDialog = false
                launchNameplateCamera()
            },
            onPickGallery = {
                showNameplateSourceDialog = false
                launchNameplateGallery()
            },
            onDismiss = { showNameplateSourceDialog = false },
        )
    }

    if (eqDialogState.first) {
        val existing = eqDialogState.second
        var tag by remember(existing) { mutableStateOf(existing?.tag.orEmpty()) }
        var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
        var type by remember(existing) { mutableStateOf(existing?.type.orEmpty()) }
        var kw by remember(existing) { mutableStateOf(existing?.kw.orEmpty()) }
        var volt by remember(existing) { mutableStateOf(existing?.voltage.orEmpty()) }
        var amps by remember(existing) { mutableStateOf(existing?.amps.orEmpty()) }
        var rpm by remember(existing) { mutableStateOf(existing?.rpm.orEmpty()) }
        var make by remember(existing) { mutableStateOf(existing?.make.orEmpty()) }
        var de by remember(existing) { mutableStateOf(existing?.bearingDe.orEmpty()) }
        var nde by remember(existing) { mutableStateOf(existing?.bearingNde.orEmpty()) }
        var greaseType by remember(existing) { mutableStateOf(existing?.greaseType.orEmpty()) }
        var frame by remember(existing) { mutableStateOf(existing?.frame.orEmpty()) }
        var serialNumber by remember(existing) { mutableStateOf(existing?.serialNumber.orEmpty()) }
        var sapCode by remember(existing) { mutableStateOf(existing?.sapCode.orEmpty()) }
        var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
        var tagError by remember(existing) { mutableStateOf(false) }
        var shakeKey by remember(existing) { mutableIntStateOf(0) }

        LaunchedEffect(nameplateScanState) {
            val success = nameplateScanState as? NameplateScanState.Success ?: return@LaunchedEffect
            val d = success.data
            if (existing == null && d.tag.isNotBlank()) {
                tag = d.tag
                tagError = false
            }
            if (d.description.isNotBlank()) desc = d.description
            if (d.make.isNotBlank()) make = d.make
            if (d.type.isNotBlank()) type = d.type
            if (d.serialNumber.isNotBlank()) serialNumber = d.serialNumber
            if (d.frame.isNotBlank()) frame = d.frame
            if (d.kw.isNotBlank()) kw = d.kw
            if (d.voltage.isNotBlank()) volt = d.voltage
            if (d.amps.isNotBlank()) amps = d.amps
            if (d.rpm.isNotBlank()) rpm = d.rpm
            if (d.bearingDe.isNotBlank()) de = d.bearingDe
            if (d.bearingNde.isNotBlank()) nde = d.bearingNde
            if (d.greaseType.isNotBlank()) greaseType = d.greaseType
            if (d.notes.isNotBlank()) notes = d.notes
        }

        AlertDialog(
            onDismissRequest = {
                resetNameplateScan()
                eqDialogState = false to null
            },
            modifier = Modifier.errorShake(shakeKey),
            title = { Text(if (existing == null) "Add Equipment Tag" else "Edit Equipment", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NameplateScanBanner(
                        scanState = nameplateScanState,
                        onTakePhoto = { launchNameplateCamera() },
                        onPickGallery = { launchNameplateGallery() },
                        onRetry = { uri -> startNameplateScan(uri) },
                    )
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
                        modifier = Modifier.fillMaxWidth().testTag("eq_tag_input"),
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Equipment Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("eq_desc_input"),
                        shape = RoundedCornerShape(10.dp),
                    )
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
                        OutlinedTextField(make, { make = it }, label = { Text("Make") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(type, { type = it }, label = { Text("Type / Model") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(kw, { kw = it }, label = { Text("Power kW") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(volt, { volt = it }, label = { Text("Voltage V") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(amps, { amps = it }, label = { Text("Current A") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
                        OutlinedTextField(rpm, { rpm = it }, label = { Text("RPM") }, modifier = Modifier.weight(1f), singleLine = true, shape = RoundedCornerShape(10.dp))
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
                    OutlinedTextField(
                        value = greaseType,
                        onValueChange = { greaseType = it },
                        label = { Text("Grease Type") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Other Ratings") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(10.dp),
                    )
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
                                    type = type.trim(),
                                    kw = kw.trim(),
                                    voltage = volt.trim(),
                                    amps = amps.trim(),
                                    rpm = rpm.trim(),
                                    make = make.trim(),
                                    frame = frame.trim(),
                                    bearingDe = de.trim(),
                                    bearingNde = nde.trim(),
                                    greaseType = greaseType.trim(),
                                    serialNumber = serialNumber.trim(),
                                    sapCode = sapCode.trim(),
                                    notes = notes.trim(),
                                ),
                            )
                            onMasterDataUpdated()
                            FeedbackHelper.playSuccessChime()
                        }
                        resetNameplateScan()
                        eqDialogState = false to null
                    },
                    modifier = Modifier.testTag("eq_save_button"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resetNameplateScan()
                        eqDialogState = false to null
                    },
                ) { Text("Cancel") }
            },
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

@Composable
private fun LocalBackupTab(
    status: LocalBackupStatus,
    busy: Boolean,
    totalReports: Int,
    staffCount: Int,
    equipmentCount: Int,
    onToggleAuto: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onChooseFolder: () -> Unit,
    onSaveAs: () -> Unit,
    onRestoreLatest: () -> Unit,
    onPickRestoreFile: () -> Unit,
    onShareBackup: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Persistent status banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            modifier = Modifier.fillMaxWidth(),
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.SuccessBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = "Local backup",
                            tint = AppColors.SuccessText,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Device-Local Database Backup",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AppColors.PrimaryDeep,
                        )
                        Text(
                            text = "Survives accidental uninstall (Downloads/$BACKUP_DIR_NAME)",
                            fontSize = 11.5.sp,
                            color = AppColors.TextMuted,
                        )
                    }
                }

                // Live summary strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.SurfaceMuted)
                        .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BackupStatPill("Reports", "$totalReports")
                    BackupStatPill("Staff", "$staffCount")
                    BackupStatPill("Tags", "$equipmentCount")
                    BackupStatPill(
                        "Backup",
                        if (status.lastSizeBytes > 0) "${(status.lastSizeBytes / 1024).coerceAtLeast(1)} KB" else "None",
                    )
                }

                // Last backup info
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (status.lastBackupAt.isNotBlank()) {
                            "Last backup: ${status.lastBackupAt}"
                        } else {
                            "No local backup created yet — tap Backup Now below."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (status.lastBackupAt.isNotBlank()) AppColors.SuccessText else AppColors.WarningText,
                    )
                    Text(
                        text = "Location: ${status.lastLocation.ifBlank { "Downloads/$BACKUP_DIR_NAME/$AUTO_BACKUP_FILE_NAME" }}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = AppColors.TextMuted,
                    )
                    if (status.lastError.isNotBlank()) {
                        Text(
                            text = "Last error: ${status.lastError}",
                            fontSize = 11.sp,
                            color = AppColors.ErrorText,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.PrimarySoft.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Backup on Changes",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                        )
                        Text(
                            text = "Automatically updates local backup after edits",
                            fontSize = 10.5.sp,
                            color = AppColors.TextMuted,
                        )
                    }
                    Switch(
                        checked = status.autoEnabled,
                        onCheckedChange = onToggleAuto,
                        modifier = Modifier.testTag("auto_backup_switch"),
                    )
                }
            }
        }

        // Backup actions
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Save Backup • حفظ نسخة احتياطية",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                Button(
                    onClick = onBackupNow,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("backup_now_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Working..." else "Backup Now to Device", fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onChooseFolder,
                        enabled = !busy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("choose_backup_folder_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Folder", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSaveAs,
                        enabled = !busy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_backup_as_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Save As", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onShareBackup,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Backup JSON File", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Restore actions
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Restore Database • استعادة قاعدة البيانات",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                Text(
                    text = "If the app is ever uninstalled or reinstalled, tap below to restore all reports, employees, equipment tags, vibration logs, insulation tests, lubrication schedules, attendance, and PM reminders.",
                    fontSize = 11.5.sp,
                    color = AppColors.TextSecondary,
                    lineHeight = 16.sp,
                )
                Button(
                    onClick = onRestoreLatest,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("restore_latest_backup_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent),
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Latest Auto-Backup", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickRestoreFile,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_backup_file_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Backup JSON File…", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BackupStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = MonoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.PrimaryDeep)
        Text(label, fontSize = 10.sp, color = AppColors.TextMuted)
    }
}

