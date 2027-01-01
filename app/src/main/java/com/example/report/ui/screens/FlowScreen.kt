package com.example.report.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.report.data.model.EquipmentItem
import com.example.report.data.model.MaintenanceReport
import com.example.report.data.model.MotorMapRecord
import com.example.report.data.model.detectLayoutDirection
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.FlowDocument
import com.example.report.data.service.FlowIndex
import com.example.report.data.service.FlowIndexService
import com.example.report.data.service.FlowPinPoint
import com.example.report.data.service.FlowSearchResult
import com.example.report.data.service.FlowTagEntry
import com.example.report.data.service.FlowTagLocation
import com.example.report.ui.components.BrandedTopBar
import com.example.report.ui.components.TagChip
import com.example.report.ui.components.WorkTypeBadge
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.CairoFontFamily
import com.example.report.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private data class PageTagPin(
    val entry: FlowTagEntry,
    val location: FlowTagLocation,
    val pin: FlowPinPoint?,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlowScreen(
    equipmentList: List<EquipmentItem>,
    repository: MaintenanceRepository,
    onNavigateToMotorMap: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var flowIndex by remember { mutableStateOf<FlowIndex?>(null) }
    var loadingIndex by remember { mutableStateOf(true) }
    var indexError by remember { mutableStateOf<String?>(null) }

    var selectedDocId by remember { mutableStateOf("cm2_pid") }
    var currentPage by remember { mutableIntStateOf(4) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderingPage by remember { mutableStateOf(false) }

    // Zoom & pan state
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var showPins by remember { mutableStateOf(true) }
    var highlightedTag by remember { mutableStateOf<String?>(null) }
    var pendingFocusPin by remember { mutableStateOf<FlowPinPoint?>(null) }

    // Custom user-defined pins persisted locally
    var customPins by remember { mutableStateOf(FlowIndexService.loadAllCustomPins(context)) }
    var pinningTag by remember { mutableStateOf<String?>(null) }

    // Search & sheets
    var searchQuery by remember { mutableStateOf("") }
    var showPageSheet by remember { mutableStateOf(false) }
    var inspectedEntry by remember { mutableStateOf<FlowTagEntry?>(null) }
    var inspectedMotorMaps by remember { mutableStateOf<List<MotorMapRecord>>(emptyList()) }
    var inspectedReports by remember { mutableStateOf<List<MaintenanceReport>>(emptyList()) }
    var loadingInspection by remember { mutableStateOf(false) }

    val equipmentMap = remember(equipmentList) {
        buildMap<String, EquipmentItem> {
            equipmentList.forEach { eq ->
                put(eq.tag.trim().uppercase(Locale.ROOT), eq)
            }
        }
    }

    fun findEquipment(tag: String): EquipmentItem? {
        val u = tag.trim().uppercase(Locale.ROOT)
        equipmentMap[u]?.let { return it }
        val base = FlowIndexService.baseTagOf(u)
        return equipmentList.firstOrNull {
            val et = it.tag.trim().uppercase(Locale.ROOT)
            et == base || et.startsWith("$base.")
        }
    }

    LaunchedEffect(Unit) {
        try {
            loadingIndex = true
            val idx = FlowIndexService.loadIndex(context)
            flowIndex = idx
            if (idx.documents.none { it.id == selectedDocId }) {
                selectedDocId = idx.documents.firstOrNull()?.id.orEmpty()
                currentPage = 1
            }
            indexError = null
        } catch (e: Exception) {
            indexError = e.message ?: "Unable to load flow index"
        } finally {
            loadingIndex = false
        }
    }

    val currentDoc: FlowDocument? = remember(flowIndex, selectedDocId) {
        flowIndex?.documents?.firstOrNull { it.id == selectedDocId }
    }

    val currentPageInfo = remember(currentDoc, currentPage) {
        currentDoc?.pages?.firstOrNull { it.page == currentPage }
    }

    // Prepare cached PDF file whenever document changes
    LaunchedEffect(currentDoc?.id) {
        val doc = currentDoc ?: return@LaunchedEffect
        pdfFile = runCatching { FlowIndexService.ensurePdfFile(context, doc) }.getOrNull()
    }

    // Render current page bitmap whenever PDF file or page changes
    LaunchedEffect(pdfFile, currentPage) {
        val file = pdfFile ?: return@LaunchedEffect
        renderingPage = true
        val targetPx = 2200
        pageBitmap = FlowIndexService.renderPage(file, currentPage, targetLongSidePx = targetPx)
        renderingPage = false
    }

    // Tags on the current page
    val pageTags: List<PageTagPin> = remember(flowIndex, selectedDocId, currentPage, customPins) {
        val idx = flowIndex ?: return@remember emptyList()
        idx.tags.mapNotNull { entry ->
            val loc = entry.locations.firstOrNull { it.docId == selectedDocId && it.page == currentPage }
                ?: return@mapNotNull null
            val pin = FlowIndexService.resolvePin(selectedDocId, currentPage, entry.tag, loc, customPins)
            PageTagPin(entry = entry, location = loc, pin = pin)
        }.sortedWith(
            compareByDescending<PageTagPin> { it.pin != null }
                .thenByDescending { it.entry.inDb }
                .thenBy { it.entry.tag },
        )
    }

    // Global search across ALL documents and ALL .M0 tags
    val searchResults: List<FlowSearchResult> = remember(flowIndex, searchQuery, equipmentMap, equipmentList) {
        val idx = flowIndex ?: return@remember emptyList()
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return@remember emptyList()
        val docMap = idx.documents.associateBy { it.id }
        val results = mutableListOf<FlowSearchResult>()
        for (entry in idx.tags) {
            val eq = findEquipment(entry.tag)
            val desc = eq?.description.orEmpty()
            val tagMatches = entry.tag.lowercase(Locale.ROOT).contains(q)
            val descMatches = desc.lowercase(Locale.ROOT).contains(q)
            for (loc in entry.locations) {
                val doc = docMap[loc.docId] ?: continue
                val pageInfo = doc.pages.firstOrNull { it.page == loc.page }
                val sheetMatches = pageInfo != null && (
                    pageInfo.title.lowercase(Locale.ROOT).contains(q) ||
                        pageInfo.titleAr.lowercase(Locale.ROOT).contains(q) ||
                        pageInfo.sheetCode == q
                    )
                if (tagMatches || descMatches || sheetMatches) {
                    results.add(
                        FlowSearchResult(
                            tagEntry = entry,
                            location = loc,
                            document = doc,
                            pageInfo = pageInfo,
                            description = desc,
                        ),
                    )
                }
            }
        }
        results
            .sortedWith(
                compareByDescending<FlowSearchResult> { it.tagEntry.tag.lowercase(Locale.ROOT).startsWith(q) }
                    .thenByDescending { it.location.hasPin }
                    .thenByDescending { it.tagEntry.inDb }
                    .thenBy { it.tagEntry.tag },
            )
            .take(60)
    }

    fun jumpToLocation(docId: String, page: Int, tag: String, pin: FlowPinPoint?) {
        selectedDocId = docId
        currentPage = page
        highlightedTag = tag
        if (pin != null) {
            pendingFocusPin = pin
        } else {
            zoom = 1f
            panOffset = Offset.Zero
            pendingFocusPin = null
        }
    }

    fun openMotorInspector(entry: FlowTagEntry) {
        inspectedEntry = entry
        loadingInspection = true
        scope.launch {
            val allMaps = repository.getAllMotorMaps()
            val u = entry.tag.trim().uppercase(Locale.ROOT)
            val base = FlowIndexService.baseTagOf(u)
            inspectedMotorMaps = allMaps.filter { rec ->
                rec.linkedTags.any { lt ->
                    val lu = lt.trim().uppercase(Locale.ROOT)
                    lu == u || lu == base || lu.startsWith("$base.")
                }
            }
            val directReports = repository.getReportsByEquipmentTag(entry.tag)
            val baseReports = if (base != u) repository.getReportsByEquipmentTag(base) else emptyList()
            inspectedReports = (directReports + baseReports)
                .distinctBy { it.id }
                .sortedByDescending { it.reportDate }
                .take(15)
            loadingInspection = false
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "pin_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale",
    )

    Scaffold(
        containerColor = AppColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandedTopBar(
                title = "Flow • المخططات التفاعلية",
                subtitle = "${flowIndex?.tags?.size ?: 0} .M0 Motor Tags • Offline P&ID",
                actions = {
                    IconButton(
                        onClick = { showPins = !showPins },
                        modifier = Modifier.testTag("flow_toggle_pins_button"),
                    ) {
                        Icon(
                            imageVector = if (showPins) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = "إظهار/إخفاء التاجات",
                            tint = if (showPins) AppColors.AccentGold else Color.White.copy(alpha = 0.7f),
                        )
                    }
                    IconButton(
                        onClick = { showPageSheet = true },
                        modifier = Modifier.testTag("flow_pages_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ListAlt,
                            contentDescription = "فهرس الصفحات",
                            tint = Color.White,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (loadingIndex) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = AppColors.Primary)
                        Text("جاري تحميل المخططات وفهرس .M0 ...", fontFamily = CairoFontFamily, color = AppColors.TextMuted)
                    }
                }
                return@Column
            }

            if (indexError != null || flowIndex == null) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(indexError ?: "لا توجد بيانات للمخططات", color = AppColors.ErrorText)
                }
                return@Column
            }

            // Document Switcher + Search Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.Surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    flowIndex!!.documents.forEach { doc ->
                        val active = doc.id == selectedDocId
                        Surface(
                            onClick = {
                                if (doc.id != selectedDocId) {
                                    selectedDocId = doc.id
                                    currentPage = if (doc.id == "cm2_pid") 4 else 4
                                    zoom = 1f
                                    panOffset = Offset.Zero
                                    highlightedTag = null
                                    pinningTag = null
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("flow_doc_${doc.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AppColors.Primary else AppColors.SurfaceMuted,
                            border = BorderStroke(1.dp, if (active) AppColors.Primary else AppColors.Border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (doc.id == "cm2_pid") Icons.Outlined.AccountTree else Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = if (active) AppColors.AccentGold else AppColors.Primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (doc.id == "cm2_pid") "CM-2 P&ID (${doc.pageCount})" else "Al-Anad (${doc.pageCount})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else AppColors.TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flow_search_input"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            "ابحث عن تاج .M0 أو وصف أو صفحة (مثل 4412, MD1, Kiln)...",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = AppColors.Primary)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Primary,
                        unfocusedBorderColor = AppColors.Border,
                        focusedContainerColor = AppColors.Background,
                        unfocusedContainerColor = AppColors.Background,
                    ),
                )
            }

            // Pin placement banner when active
            AnimatedVisibility(visible = pinningTag != null) {
                Surface(
                    color = AppColors.AccentGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, AppColors.AccentBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.PushPin, contentDescription = null, tint = AppColors.PrimaryDeep, modifier = Modifier.size(18.dp))
                        Text(
                            text = "اضغط على مكان ${pinningTag.orEmpty()} في المخطط لتثبيته",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { pinningTag = null }) {
                            Text("إلغاء", fontFamily = CairoFontFamily, color = AppColors.ErrorText)
                        }
                    }
                }
            }

            // Main area: either live search results overlay OR PDF viewer
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Interactive PDF Viewer
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A222E))
                        .clipToBounds(),
                ) {
                    val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val density = LocalDensity.current

                    val bmp = pageBitmap
                    val fitSize = remember(bmp, containerW, containerH) {
                        if (bmp == null) {
                            Pair(containerW, containerH)
                        } else {
                            val bmpRatio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                            val boxRatio = containerW / containerH
                            if (bmpRatio > boxRatio) {
                                Pair(containerW, containerW / bmpRatio)
                            } else {
                                Pair(containerH * bmpRatio, containerH)
                            }
                        }
                    }
                    val fitW = fitSize.first
                    val fitH = fitSize.second
                    val baseLeft = (containerW - fitW) / 2f
                    val baseTop = (containerH - fitH) / 2f

                    // Auto-focus on searched/selected pin when bitmap & layout are ready
                    LaunchedEffect(pendingFocusPin, fitW, fitH, currentPage, selectedDocId) {
                        val target = pendingFocusPin ?: return@LaunchedEffect
                        val targetZoom = 2.6f
                        val px = (target.x - 0.5f) * fitW * targetZoom
                        val py = (target.y - 0.5f) * fitH * targetZoom
                        val maxX = ((fitW * targetZoom - containerW).coerceAtLeast(0f) / 2f) + 80f
                        val maxY = ((fitH * targetZoom - containerH).coerceAtLeast(0f) / 2f) + 80f
                        zoom = targetZoom
                        panOffset = Offset((-px).coerceIn(-maxX, maxX), (-py).coerceIn(-maxY, maxY))
                        pendingFocusPin = null
                    }

                    fun clampPan(offset: Offset, scale: Float): Offset {
                        val maxX = ((fitW * scale - containerW).coerceAtLeast(0f) / 2f) + 60f
                        val maxY = ((fitH * scale - containerH).coerceAtLeast(0f) / 2f) + 60f
                        return Offset(
                            offset.x.coerceIn(-maxX, maxX),
                            offset.y.coerceIn(-maxY, maxY),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(selectedDocId, currentPage, fitW, fitH, pinningTag) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    val newZoom = (zoom * gestureZoom).coerceIn(1f, 4.5f)
                                    zoom = newZoom
                                    panOffset = if (newZoom <= 1.02f) {
                                        Offset.Zero
                                    } else {
                                        clampPan(panOffset + pan, newZoom)
                                    }
                                }
                            }
                            .pointerInput(selectedDocId, currentPage, fitW, fitH, pinningTag, baseLeft, baseTop) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        val tagToPin = pinningTag ?: return@detectTapGestures
                                        // Convert screen tap coordinate back to normalized (0..1) image coordinate
                                        val unscaledX = (tapOffset.x - containerW / 2f - panOffset.x) / zoom + containerW / 2f
                                        val unscaledY = (tapOffset.y - containerH / 2f - panOffset.y) / zoom + containerH / 2f
                                        val nx = ((unscaledX - baseLeft) / fitW).coerceIn(0f, 1f)
                                        val ny = ((unscaledY - baseTop) / fitH).coerceIn(0f, 1f)
                                        FlowIndexService.saveCustomPin(context, selectedDocId, currentPage, tagToPin, nx, ny)
                                        customPins = FlowIndexService.loadAllCustomPins(context)
                                        highlightedTag = tagToPin
                                        pinningTag = null
                                        scope.launch {
                                            snackbarHostState.showSnackbar("تم حفظ موقع $tagToPin على الصفحة $currentPage")
                                        }
                                    },
                                    onDoubleTap = {
                                        if (zoom > 1.5f) {
                                            zoom = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoom = 2.5f
                                        }
                                    },
                                )
                            },
                    ) {
                        if (bmp != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    },
                            ) {
                                val fitWDp = with(density) { fitW.toDp() }
                                val fitHDp = with(density) { fitH.toDp() }
                                Box(
                                    modifier = Modifier
                                        .size(fitWDp, fitHDp)
                                        .align(Alignment.Center),
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = currentPageInfo?.title ?: "Flow sheet page $currentPage",
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    // Interactive .M0 Tag Hotspots overlaid directly on the PDF
                                    if (showPins) {
                                        val invScale = (1f / zoom).coerceIn(0.32f, 1f)
                                        pageTags.forEach { item ->
                                            val pin = item.pin ?: return@forEach
                                            val isHighlighted = highlightedTag.equals(item.entry.tag, ignoreCase = true)
                                            val xPx = (pin.x * fitW).roundToInt()
                                            val yPx = (pin.y * fitH).roundToInt()
                                            Box(
                                                modifier = Modifier
                                                    .offset { IntOffset(xPx - 16, yPx - 16) }
                                                    .graphicsLayer {
                                                        scaleX = if (isHighlighted) invScale * pulseScale else invScale
                                                        scaleY = if (isHighlighted) invScale * pulseScale else invScale
                                                    }
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        highlightedTag = item.entry.tag
                                                        openMotorInspector(item.entry)
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isHighlighted) 26.dp else 18.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            when {
                                                                isHighlighted -> Color(0xFFF59E0B).copy(alpha = 0.90f)
                                                                item.entry.inDb -> AppColors.Primary.copy(alpha = 0.80f)
                                                                else -> Color(0xFF0E7490).copy(alpha = 0.78f)
                                                            },
                                                        )
                                                        .border(
                                                            width = if (isHighlighted) 2.5.dp else 1.5.dp,
                                                            color = if (isHighlighted) Color.White else AppColors.AccentGold,
                                                            shape = CircleShape,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "M",
                                                        color = Color.White,
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = if (isHighlighted) 11.sp else 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (renderingPage) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CircularProgressIndicator(color = AppColors.AccentGold, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text("جاري رسم الصفحة $currentPage ...", color = Color.White, fontFamily = CairoFontFamily, fontSize = 12.sp)
                                }
                            }
                        }

                        // Compact zoom controls in bottom-end corner
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SmallViewerFab(
                                icon = Icons.Outlined.ZoomIn,
                                desc = "تكبير",
                                onClick = {
                                    zoom = (zoom + 0.55f).coerceAtMost(4.5f)
                                    panOffset = clampPan(panOffset, zoom)
                                },
                            )
                            SmallViewerFab(
                                icon = Icons.Outlined.ZoomOut,
                                desc = "تصغير",
                                onClick = {
                                    val nz = (zoom - 0.55f).coerceAtLeast(1f)
                                    zoom = nz
                                    panOffset = if (nz <= 1.02f) Offset.Zero else clampPan(panOffset, nz)
                                },
                            )
                            if (zoom > 1.05f) {
                                SmallViewerFab(
                                    icon = Icons.Outlined.MyLocation,
                                    desc = "إعادة ضبط العرض",
                                    onClick = {
                                        zoom = 1f
                                        panOffset = Offset.Zero
                                    },
                                )
                            }
                        }

                        // Active highlighted tag badge floating top-start
                        val hlTag = highlightedTag
                        if (hlTag != null) {
                            val hlEntry = flowIndex?.tags?.firstOrNull { it.tag.equals(hlTag, ignoreCase = true) }
                            if (hlEntry != null) {
                                Surface(
                                    onClick = { openMotorInspector(hlEntry) },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppColors.PrimaryDeep.copy(alpha = 0.92f),
                                    border = BorderStroke(1.2.dp, AppColors.AccentGold),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = AppColors.AccentGold, modifier = Modifier.size(16.dp))
                                        Text(hlEntry.tag, color = Color.White, fontFamily = MonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        Text("عرض البيانات", color = AppColors.AccentGold, fontFamily = CairoFontFamily, fontSize = 10.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Search results overlay list when query is non-empty
                if (searchQuery.isNotBlank()) {
                    Surface(
                        color = AppColors.Surface,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AppColors.Border),
                        shadowElevation = 6.dp,
                    ) {
                        if (searchResults.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "لا توجد تاجات .M0 مطابقة للبحث \"$searchQuery\"",
                                    fontFamily = CairoFontFamily,
                                    color = AppColors.TextMuted,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item {
                                    Text(
                                        "نتائج البحث (${searchResults.size})",
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.PrimaryDeep,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                                items(searchResults, key = { "${it.document.id}_${it.location.page}_${it.tagEntry.tag}" }) { res ->
                                    val resolvedPin = FlowIndexService.resolvePin(
                                        res.document.id,
                                        res.location.page,
                                        res.tagEntry.tag,
                                        res.location,
                                        customPins,
                                    )
                                    Surface(
                                        onClick = {
                                            searchQuery = ""
                                            jumpToLocation(res.document.id, res.location.page, res.tagEntry.tag, resolvedPin)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = AppColors.SurfaceMuted,
                                        border = BorderStroke(1.dp, AppColors.BorderSubtle),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (res.tagEntry.inDb) AppColors.Primary else Color(0xFF0E7490)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (resolvedPin != null) Icons.Outlined.LocationOn else Icons.Outlined.Description,
                                                    contentDescription = null,
                                                    tint = AppColors.AccentGold,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        res.tagEntry.tag,
                                                        fontFamily = MonoFontFamily,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AppColors.PrimaryDeep,
                                                    )
                                                    if (res.tagEntry.inDb) {
                                                        TagChip(text = "DB", color = AppColors.SuccessText, containerColor = AppColors.SuccessBg)
                                                    } else {
                                                        TagChip(text = "P&ID", color = AppColors.InfoBlue, containerColor = AppColors.InfoBlue.copy(alpha = 0.12f))
                                                    }
                                                }
                                                if (res.description.isNotBlank()) {
                                                    Text(
                                                        res.description,
                                                        fontSize = 11.5.sp,
                                                        color = AppColors.TextDark,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Text(
                                                    "${if (res.document.id == "cm2_pid") "CM-2 P&ID" else "Al-Anad"} • ص ${res.location.page} — ${res.pageInfo?.titleAr?.ifBlank { res.pageInfo.title } ?: res.pageInfo?.title.orEmpty()}",
                                                    fontFamily = CairoFontFamily,
                                                    fontSize = 10.5.sp,
                                                    color = AppColors.TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    searchQuery = ""
                                                    jumpToLocation(res.document.id, res.location.page, res.tagEntry.tag, resolvedPin)
                                                    openMotorInspector(res.tagEntry)
                                                },
                                            ) {
                                                Icon(Icons.Outlined.Hub, contentDescription = "بيانات المحرك", tint = AppColors.Primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Page Navigation Bar + Current Page .M0 Tags Strip
            Surface(
                color = AppColors.Surface,
                border = BorderStroke(1.dp, AppColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Page tags horizontal strip
                    if (pageTags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = ".M0 (${pageTags.size}):",
                                fontFamily = MonoFontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                            pageTags.forEach { item ->
                                val isSelected = highlightedTag.equals(item.entry.tag, ignoreCase = true)
                                val hasPin = item.pin != null
                                Surface(
                                    onClick = {
                                        highlightedTag = item.entry.tag
                                        if (hasPin) {
                                            pendingFocusPin = item.pin
                                        }
                                        openMotorInspector(item.entry)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        isSelected -> AppColors.Primary
                                        item.entry.inDb -> AppColors.PrimarySoft
                                        else -> AppColors.InfoBlue.copy(alpha = 0.12f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = when {
                                            isSelected -> AppColors.AccentGold
                                            hasPin -> AppColors.AccentBright
                                            else -> AppColors.Border
                                        },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (hasPin) {
                                            Icon(
                                                Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = if (isSelected) AppColors.AccentGold else AppColors.Accent,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                        Text(
                                            text = item.entry.tag,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else AppColors.PrimaryDeep,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = AppColors.BorderSubtle)
                    }

                    // Prev / Sheet Title / Next controls
                    val maxPages = currentDoc?.pageCount ?: 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                if (currentPage > 1) {
                                    currentPage -= 1
                                    zoom = 1f
                                    panOffset = Offset.Zero
                                    highlightedTag = null
                                    pinningTag = null
                                }
                            },
                            enabled = currentPage > 1,
                            modifier = Modifier.testTag("flow_prev_page"),
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "الصفحة السابقة")
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showPageSheet = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Sheet $currentPage / $maxPages • ${currentPageInfo?.titleAr.orEmpty().ifBlank { currentPageInfo?.title.orEmpty() }}",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentPageInfo?.title.orEmpty(),
                                fontSize = 10.sp,
                                color = AppColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = {
                                if (currentPage < maxPages) {
                                    currentPage += 1
                                    zoom = 1f
                                    panOffset = Offset.Zero
                                    highlightedTag = null
                                    pinningTag = null
                                }
                            },
                            enabled = currentPage < maxPages,
                            modifier = Modifier.testTag("flow_next_page"),
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "الصفحة التالية")
                        }
                    }
                }
            }
        }
    }

    // Page Index Bottom Sheet
    if (showPageSheet && currentDoc != null && flowIndex != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPageSheet = false },
            sheetState = sheetState,
            containerColor = AppColors.Surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${currentDoc.title} — ${currentDoc.pageCount} Sheets",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                Text(
                    text = currentDoc.subtitle,
                    fontSize = 11.5.sp,
                    color = AppColors.TextMuted,
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(currentDoc.pages, key = { it.page }) { pInfo ->
                        val active = pInfo.page == currentPage
                        val count = flowIndex!!.tags.count { e -> e.locations.any { it.docId == currentDoc.id && it.page == pInfo.page } }
                        Surface(
                            onClick = {
                                currentPage = pInfo.page
                                zoom = 1f
                                panOffset = Offset.Zero
                                highlightedTag = null
                                pinningTag = null
                                showPageSheet = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AppColors.PrimarySoft else AppColors.SurfaceMuted,
                            border = BorderStroke(1.dp, if (active) AppColors.Primary else AppColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) AppColors.Primary else Color.White)
                                        .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        pInfo.sheetCode,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) AppColors.AccentGold else AppColors.PrimaryDeep,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pInfo.titleAr.ifBlank { pInfo.title },
                                        fontFamily = CairoFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        pInfo.title,
                                        fontSize = 10.5.sp,
                                        color = AppColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (count > 0) {
                                    TagChip(text = "$count .M0", color = AppColors.WarningText, containerColor = AppColors.WarningBg)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Motor Details Bottom Sheet when tapping any .M0 Tag pin or chip
    val activeEntry = inspectedEntry
    if (activeEntry != null) {
        val eq = findEquipment(activeEntry.tag)
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedEntry = null },
            sheetState = sheetState,
            containerColor = AppColors.Surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.Primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("M0", color = AppColors.AccentGold, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeEntry.tag,
                            fontFamily = MonoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.PrimaryDeep,
                        )
                        Text(
                            eq?.description?.ifBlank { "بيانات المحرك غير مضافة" } ?: "موجود في مخطط P&ID (غير مسجل بقاعدة المعدات)",
                            fontFamily = CairoFontFamily,
                            fontSize = 12.sp,
                            color = AppColors.TextMuted,
                        )
                    }
                }

                // Sheet locations + Pin button
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeEntry.locations.forEach { loc ->
                        val docTitle = if (loc.docId == "cm2_pid") "CM-2 P&ID" else "Al-Anad"
                        val p = FlowIndexService.resolvePin(loc.docId, loc.page, activeEntry.tag, loc, customPins)
                        Surface(
                            onClick = {
                                inspectedEntry = null
                                jumpToLocation(loc.docId, loc.page, activeEntry.tag, p)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = AppColors.PrimarySoft,
                            border = BorderStroke(1.dp, AppColors.Primary.copy(alpha = 0.3f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(13.dp))
                                Text("$docTitle • ص ${loc.page}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppColors.PrimaryDeep)
                            }
                        }
                    }

                    // Pin / Reposition on current page button
                    if (activeEntry.locations.any { it.docId == selectedDocId && it.page == currentPage }) {
                        OutlinedButton(
                            onClick = {
                                val t = activeEntry.tag
                                inspectedEntry = null
                                pinningTag = t
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحديد الموقع على الصفحة", fontFamily = CairoFontFamily, fontSize = 11.sp)
                        }
                    }
                }

                // Nameplate Specifications from equipment DB
                if (eq != null) {
                    Surface(
                        color = AppColors.SurfaceMuted,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AppColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "بيانات المحرك من قاعدة البيانات (Equipment DB)",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (eq.kw.isNotBlank()) SpecPill("Power", "${eq.kw} kW")
                                if (eq.voltage.isNotBlank()) SpecPill("Volt", "${eq.voltage} V")
                                if (eq.amps.isNotBlank()) SpecPill("Amps", "${eq.amps} A")
                                if (eq.rpm.isNotBlank()) SpecPill("RPM", eq.rpm)
                                if (eq.frame.isNotBlank()) SpecPill("Frame", eq.frame)
                                if (eq.type.isNotBlank()) SpecPill("Type", eq.type)
                                if (eq.bearingDe.isNotBlank()) SpecPill("DE", eq.bearingDe)
                                if (eq.bearingNde.isNotBlank()) SpecPill("NDE", eq.bearingNde)
                                if (eq.greaseType.isNotBlank()) SpecPill("Grease", eq.greaseType)
                                if (eq.make.isNotBlank()) SpecPill("Make", eq.make)
                            }
                            if (eq.notes.isNotBlank()) {
                                CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(eq.notes)) {
                                    Text(
                                        eq.notes,
                                        fontSize = 11.5.sp,
                                        color = AppColors.TextDark,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = AppColors.WarningBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppColors.AccentBright.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "هذا التاج مأخوذ من مخطط P&ID وغير مضاف حالياً إلى جدول المعدات. يمكنك إضافته من قسم Data أو ربطه من Map of Motor.",
                            fontFamily = CairoFontFamily,
                            fontSize = 11.5.sp,
                            color = AppColors.WarningText,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (loadingInspection) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = AppColors.Primary)
                        Text("جاري البحث في خارطة المحركات وسجل الصيانة...", fontFamily = CairoFontFamily, fontSize = 11.5.sp, color = AppColors.TextMuted)
                    }
                } else {
                    // Motor Map linked Serial Numbers
                    if (inspectedMotorMaps.isNotEmpty()) {
                        Surface(
                            color = AppColors.InfoBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AppColors.InfoBlue.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "خارطة المحرك • Serial Numbers (${inspectedMotorMaps.size})",
                                    fontFamily = CairoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InfoBlue,
                                )
                                inspectedMotorMaps.forEach { m ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            "S/N: ${m.serialNumber}",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.PrimaryDeep,
                                        )
                                        Text(
                                            listOfNotNull(
                                                m.kw.takeIf { it.isNotBlank() }?.let { "$it kW" },
                                                m.voltage.takeIf { it.isNotBlank() }?.let { "$it V" },
                                                m.amps.takeIf { it.isNotBlank() }?.let { "$it A" },
                                                m.rpm.takeIf { it.isNotBlank() }?.let { "$it RPM" },
                                                m.frame.takeIf { it.isNotBlank() }?.let { "Frame $it" },
                                            ).joinToString(" • ").ifBlank { m.make },
                                            fontSize = 11.sp,
                                            color = AppColors.TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Maintenance History Reports
                    if (inspectedReports.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "أحدث أعمال الصيانة (${inspectedReports.size})",
                                fontFamily = CairoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.PrimaryDeep,
                            )
                            inspectedReports.forEach { rep ->
                                Surface(
                                    color = AppColors.SurfaceMuted,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AppColors.BorderSubtle),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            WorkTypeBadge(workType = rep.workType)
                                            Text(rep.reportDate, fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = AppColors.TextMuted)
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides detectLayoutDirection(rep.workDetails)) {
                                            Text(rep.workDetails, fontSize = 11.5.sp, color = AppColors.TextDark, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Navigation Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            inspectedEntry = null
                            onNavigateToMotorMap()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                    ) {
                        Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Motor Map", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            inspectedEntry = null
                            onNavigateToHistory()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("History", fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SmallViewerFab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = AppColors.PrimaryDeep.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SpecPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AppColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$label:", fontSize = 10.sp, color = AppColors.TextMuted, fontWeight = FontWeight.Medium)
            Text(value, fontFamily = MonoFontFamily, fontSize = 10.5.sp, color = AppColors.PrimaryDeep, fontWeight = FontWeight.Bold)
        }
    }
}
