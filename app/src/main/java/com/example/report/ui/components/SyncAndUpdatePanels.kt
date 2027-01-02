package com.example.report.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.report.ReportApp
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.AutoSyncPhase
import com.example.report.data.service.GitHubReleaseInfo
import com.example.report.data.service.GitHubReleaseUpdater
import com.example.report.data.service.RemoteSnapshotInfo
import com.example.report.data.service.SupabaseAutoSyncCoordinator
import com.example.report.data.service.SupabaseSyncManager
import com.example.report.data.service.SupabaseSyncResult
import com.example.report.data.service.UpdateCheckResult
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun SupabaseSyncAccordionCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    repository: MaintenanceRepository,
    onDataRestored: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configured = remember { SupabaseSyncManager.isConfigured() }
    val autoSyncStatus by SupabaseAutoSyncCoordinator.status.collectAsStateWithLifecycle()

    var busy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var workspaceInput by remember { mutableStateOf(SupabaseSyncManager.getWorkspaceId(context)) }
    var workspaceError by remember { mutableStateOf<String?>(null) }
    var localMeta by remember { mutableStateOf(SupabaseSyncManager.getLastSyncMeta(context)) }
    var remoteInfo by remember { mutableStateOf<RemoteSnapshotInfo?>(null) }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(expanded) {
        if (expanded && configured && !busy) {
            remoteInfo = SupabaseSyncManager.fetchRemoteStatus(context)
        }
    }

    LaunchedEffect(autoSyncStatus.lastSyncedAt) {
        if (autoSyncStatus.lastSyncedAt.isNotBlank()) {
            localMeta = SupabaseSyncManager.getLastSyncMeta(context)
        }
    }

    fun applyWorkspaceOrError(): Boolean {
        val cleaned = workspaceInput.trim()
        if (!SupabaseSyncManager.setWorkspaceId(context, cleaned)) {
            workspaceError = "3–48 حرفاً إنجليزياً أو أرقاماً أو (- _)"
            return false
        }
        workspaceError = null
        localMeta = SupabaseSyncManager.getLastSyncMeta(context)
        return true
    }

    val autoSyncingNow = autoSyncStatus.phase == AutoSyncPhase.SYNCING
    val accent = when {
        !configured -> Color(0xFFD97706)
        autoSyncStatus.phase == AutoSyncPhase.ERROR -> AppColors.ErrorText
        autoSyncStatus.phase == AutoSyncPhase.WAITING_NETWORK -> Color(0xFFD97706)
        else -> Color(0xFF059669)
    }
    val badge = when {
        busy || autoSyncingNow -> "..."
        !configured -> "إعداد"
        autoSyncStatus.phase == AutoSyncPhase.PENDING_DEBOUNCE -> "انتظار"
        autoSyncStatus.phase == AutoSyncPhase.WAITING_NETWORK -> "أوفلاين"
        autoSyncStatus.phase == AutoSyncPhase.ERROR -> "تنبيه"
        autoSyncStatus.enabled -> "تلقائي"
        else -> "يدوي"
    }

    AccordionSectionCard(
        title = "المزامنة السحابية • Supabase",
        subtitle = when {
            busy -> busyLabel
            autoSyncingNow -> "جارٍ المزامنة التلقائية في الخلفية..."
            autoSyncStatus.phase == AutoSyncPhase.PENDING_DEBOUNCE -> "تم حفظ تعديل — ستبدأ المزامنة تلقائياً بعد لحظات"
            autoSyncStatus.phase == AutoSyncPhase.WAITING_NETWORK -> "توجد تعديلات محفوظة بانتظار توفر الإنترنت"
            !configured -> "يتطلب إضافة SUPABASE_URL و SUPABASE_ANON_KEY في لوحة Secrets"
            autoSyncStatus.lastSyncedAt.isNotBlank() -> "آخر مزامنة: ${autoSyncStatus.lastSyncedAt} • مساحة: ${localMeta.workspaceId}"
            localMeta.lastSyncAt.isNotBlank() -> "آخر مزامنة: ${localMeta.lastSyncAt} • مساحة: ${localMeta.workspaceId}"
            else -> "مزامنة خلفية تلقائية عند حفظ أي تقرير أو تعديل"
        },
        icon = if (configured) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
        accentColor = accent,
        badgeText = badge,
        expanded = expanded || busy,
        onToggle = { if (!busy) onToggle() },
        modifier = modifier,
        testTag = "supabase_sync_accordion",
    ) {
        if (!configured) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "لتفعيل المزامنة: نفّذ ملف supabase_schema.sql في مشروعك، ثم أضف SUPABASE_URL و SUPABASE_ANON_KEY داخل لوحة Secrets في AI Studio وأعد بناء التطبيق.",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFF78350F),
                        lineHeight = 16.sp,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Automatic background sync toggle + live status
        val autoPhaseText = when (autoSyncStatus.phase) {
            AutoSyncPhase.SYNCING -> "جارٍ رفع أحدث نسخة في الخلفية..."
            AutoSyncPhase.PENDING_DEBOUNCE -> "تم رصد تعديل — ستبدأ المزامنة خلال ثوانٍ..."
            AutoSyncPhase.WAITING_NETWORK -> "بانتظار الإنترنت لرفع التعديلات المحفوظة تلقائياً"
            AutoSyncPhase.SYNCED -> if (autoSyncStatus.lastSyncedAt.isNotBlank()) "آخر مزامنة ناجحة: ${autoSyncStatus.lastSyncedAt}" else "تمت المزامنة بنجاح"
            AutoSyncPhase.ERROR -> autoSyncStatus.lastError.ifBlank { "تعذرت المزامنة التلقائية — ستُعاد المحاولة" }
            AutoSyncPhase.NOT_CONFIGURED -> "جاهزة وتعمل تلقائياً فور إضافة مفاتيح Secrets"
            AutoSyncPhase.DISABLED -> "متوقفة (المزامنة اليدوية متاحة دائماً)"
            AutoSyncPhase.IDLE -> "ترفع كل تقرير أو تعديل تلقائياً بعد 4 ثوانٍ"
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (autoSyncStatus.enabled) Color(0xFFF0FDF4) else AppColors.Background,
            border = BorderStroke(1.dp, if (autoSyncStatus.enabled) Color(0xFFBBF7D0) else AppColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مزامنة خلفية تلقائية",
                        fontFamily = CairoFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextDark,
                    )
                    Text(
                        text = autoPhaseText,
                        fontFamily = CairoFontFamily,
                        fontSize = 10.5.sp,
                        color = when (autoSyncStatus.phase) {
                            AutoSyncPhase.ERROR -> AppColors.ErrorText
                            AutoSyncPhase.WAITING_NETWORK, AutoSyncPhase.NOT_CONFIGURED -> Color(0xFFB45309)
                            AutoSyncPhase.SYNCING, AutoSyncPhase.PENDING_DEBOUNCE, AutoSyncPhase.SYNCED -> Color(0xFF047857)
                            else -> AppColors.TextMuted
                        },
                        lineHeight = 14.sp,
                    )
                }
                if (autoSyncingNow) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF059669),
                    )
                }
                Switch(
                    checked = autoSyncStatus.enabled,
                    onCheckedChange = { SupabaseAutoSyncCoordinator.setEnabled(context, it) },
                    modifier = Modifier.testTag("supabase_auto_sync_switch"),
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Workspace ID (non-secret identifier shared across the team's devices)
        OutlinedTextField(
            value = workspaceInput,
            onValueChange = {
                workspaceInput = it
                workspaceError = null
            },
            label = { Text("معرّف مساحة العمل (Workspace ID)", fontSize = 12.sp) },
            placeholder = { Text("plant-main", fontFamily = MonoFontFamily, fontSize = 12.sp) },
            supportingText = workspaceError?.let { msg -> { Text(msg, fontSize = 10.5.sp, color = AppColors.ErrorText) } },
            isError = workspaceError != null,
            singleLine = true,
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("supabase_workspace_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.Surface,
                unfocusedContainerColor = AppColors.Surface,
                unfocusedBorderColor = AppColors.Border,
            ),
        )

        if (configured && remoteInfo != null) {
            Spacer(Modifier.height(6.dp))
            val info = remoteInfo!!
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFECFDF5),
                border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(
                        text = "النسخة السحابية (${info.workspaceId}) • ${info.updatedAt.take(16).replace('T', ' ')}",
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF065F46),
                    )
                    if (info.recordSummary.isNotBlank()) {
                        Text(
                            text = info.recordSummary + if (info.hasZipArchive) " • ZIP" else " • JSON",
                            fontFamily = CairoFontFamily,
                            fontSize = 10.5.sp,
                            color = Color(0xFF047857),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = statusBanner != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            statusBanner?.let { (msg, isOk) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOk) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, if (isOk) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Text(
                        text = msg,
                        fontFamily = CairoFontFamily,
                        fontSize = 11.sp,
                        color = if (isOk) Color(0xFF065F46) else AppColors.ErrorText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        lineHeight = 16.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (busy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = accent)
                Spacer(Modifier.width(10.dp))
                Text(busyLabel, fontFamily = CairoFontFamily, fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        if (!applyWorkspaceOrError()) return@Button
                        val db = (context.applicationContext as ReportApp).container.database
                        scope.launch {
                            busy = true
                            busyLabel = "جارٍ تجهيز ورفع النسخة إلى Supabase..."
                            statusBanner = null
                            val result = SupabaseSyncManager.pushBackup(context, db)
                            when (result) {
                                is SupabaseSyncResult.Success -> {
                                    SupabaseAutoSyncCoordinator.markManuallySynced(context, result.updatedAt)
                                    localMeta = SupabaseSyncManager.getLastSyncMeta(context)
                                    remoteInfo = SupabaseSyncManager.fetchRemoteStatus(context)
                                    statusBanner = result.messageAr to true
                                    onShowMessage(result.messageAr, false)
                                }
                                is SupabaseSyncResult.Error -> {
                                    statusBanner = result.messageAr to false
                                    onShowMessage(result.messageAr, true)
                                }
                            }
                            busy = false
                        }
                    },
                    enabled = configured && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("supabase_push_button"),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("رفع ومزامنة", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        if (!applyWorkspaceOrError()) return@OutlinedButton
                        val db = (context.applicationContext as ReportApp).container.database
                        scope.launch {
                            busy = true
                            busyLabel = "جارٍ تنزيل واستعادة أحدث نسخة..."
                            statusBanner = null
                            val result = SupabaseSyncManager.pullLatestBackup(context, db, repository)
                            when (result) {
                                is SupabaseSyncResult.Success -> {
                                    SupabaseAutoSyncCoordinator.markManuallySynced(context, result.updatedAt)
                                    localMeta = SupabaseSyncManager.getLastSyncMeta(context)
                                    remoteInfo = SupabaseSyncManager.fetchRemoteStatus(context)
                                    statusBanner = result.messageAr to true
                                    onDataRestored()
                                    onShowMessage(result.messageAr, false)
                                }
                                is SupabaseSyncResult.Error -> {
                                    statusBanner = result.messageAr to false
                                    onShowMessage(result.messageAr, true)
                                }
                            }
                            busy = false
                        }
                    },
                    enabled = configured && !busy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("supabase_pull_button"),
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF047857))
                    Spacer(Modifier.width(6.dp))
                    Text("استعادة الأحدث", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857), maxLines = 1)
                }
            }

            if (configured) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            if (!applyWorkspaceOrError()) return@TextButton
                            scope.launch {
                                busy = true
                                busyLabel = "جارٍ فحص حالة السحابة..."
                                remoteInfo = SupabaseSyncManager.fetchRemoteStatus(context)
                                statusBanner = if (remoteInfo != null) {
                                    "تم تحديث حالة النسخة السحابية." to true
                                } else {
                                    "لا توجد نسخة مرفوعة بعد لهذه المساحة." to false
                                }
                                busy = false
                            }
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "فحص الحالة", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("فحص الحالة", fontFamily = CairoFontFamily, fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun GitHubUpdatesAccordionCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember { GitHubReleaseUpdater.getCurrentVersionName() }

    var repoInput by remember { mutableStateOf(GitHubReleaseUpdater.getConfiguredRepo(context)) }
    var repoError by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var foundRelease by remember { mutableStateOf<GitHubReleaseInfo?>(GitHubReleaseUpdater.getCachedAvailableUpdate(context)) }
    var checkMessage by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val hasUpdate = foundRelease?.isUpdateAvailable == true
    val accent = if (hasUpdate) Color(0xFF2563EB) else Color(0xFF334155)
    val badge = if (hasUpdate) "جديد" else "v$currentVersion"

    AccordionSectionCard(
        title = "تحديثات التطبيق • GitHub Releases",
        subtitle = when {
            checking -> "جارٍ التحقق من الإصدارات..."
            hasUpdate -> "يتوفر تحديث جديد: ${foundRelease!!.tagName}"
            repoInput.isNotBlank() -> "الإصدار الحالي v$currentVersion • $repoInput"
            else -> "الإصدار الحالي v$currentVersion • اضغط لضبط المستودع"
        },
        icon = Icons.Outlined.SystemUpdate,
        accentColor = accent,
        badgeText = badge,
        expanded = expanded || checking,
        onToggle = { if (!checking) onToggle() },
        modifier = modifier,
        testTag = "github_updates_accordion",
    ) {
        OutlinedTextField(
            value = repoInput,
            onValueChange = {
                repoInput = it
                repoError = null
            },
            label = { Text("مستودع GitHub العام (owner/repo)", fontSize = 12.sp) },
            placeholder = { Text("username/report-app", fontFamily = MonoFontFamily, fontSize = 12.sp) },
            supportingText = repoError?.let { msg -> { Text(msg, fontSize = 10.5.sp, color = AppColors.ErrorText) } },
            isError = repoError != null,
            singleLine = true,
            enabled = !checking,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("github_repo_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = AppColors.Surface,
                unfocusedContainerColor = AppColors.Surface,
                unfocusedBorderColor = AppColors.Border,
            ),
        )

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                val cleaned = repoInput.trim()
                if (cleaned.isNotEmpty() && !GitHubReleaseUpdater.setConfiguredRepo(context, cleaned)) {
                    repoError = "استخدم الصيغة الصحيحة: owner/repo"
                    return@Button
                }
                scope.launch {
                    checking = true
                    checkMessage = null
                    when (val res = GitHubReleaseUpdater.checkForUpdate(context, repoOverride = cleaned, force = true)) {
                        is UpdateCheckResult.Available -> {
                            foundRelease = res.release
                            val msg = "يتوفر إصدار جديد: ${res.release.tagName}"
                            checkMessage = msg to true
                            onShowMessage(msg, false)
                        }
                        is UpdateCheckResult.UpToDate -> {
                            foundRelease = res.release
                            val tagSuffix = if (res.latestTag.isNotBlank()) " (الأحدث: ${res.latestTag})" else ""
                            checkMessage = "التطبيق محدث على آخر إصدار v${res.currentVersion}$tagSuffix" to true
                        }
                        is UpdateCheckResult.NotConfigured -> {
                            checkMessage = res.messageAr to false
                        }
                        is UpdateCheckResult.Error -> {
                            checkMessage = res.messageAr to false
                            onShowMessage(res.messageAr, true)
                        }
                    }
                    checking = false
                }
            },
            enabled = !checking,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("github_check_updates_button"),
        ) {
            if (checking) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("جارٍ الفحص...", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("فحص التحديثات الآن", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        AnimatedVisibility(
            visible = checkMessage != null && !hasUpdate,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            checkMessage?.let { (msg, ok) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (ok) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, if (ok) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (ok) Color(0xFF059669) else AppColors.ErrorText,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = msg,
                            fontFamily = CairoFontFamily,
                            fontSize = 11.sp,
                            color = if (ok) Color(0xFF065F46) else AppColors.ErrorText,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hasUpdate && foundRelease != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            foundRelease?.let { release ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "تحديث متوفر • ${release.tagName}",
                                fontFamily = CairoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E3A8A),
                            )
                            val meta = listOfNotNull(
                                release.formattedSizeMb.ifBlank { null },
                                release.publishedAt.ifBlank { null },
                            ).joinToString(" • ")
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    color = Color(0xFF1D4ED8),
                                )
                            }
                        }
                        if (release.notes.isNotBlank()) {
                            Text(
                                text = release.notes.trim(),
                                fontFamily = CairoFontFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF1E40AF),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp,
                            )
                        }
                        Button(
                            onClick = {
                                val opened = GitHubReleaseUpdater.openReleaseDownload(context, release)
                                if (!opened) {
                                    onShowMessage("تعذر فتح رابط الإصدار الموثوق.", true)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("github_download_update_button"),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحميل التحديث من GitHub", fontFamily = CairoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
