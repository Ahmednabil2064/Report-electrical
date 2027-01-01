package com.example.report

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.report.data.service.MaintenanceAlarmScheduler
import com.example.report.ui.MainViewModel
import com.example.report.ui.components.DeveloperProfileDrawer
import com.example.report.ui.components.ElectricalTransitionOverlay
import com.example.report.ui.components.LocalOpenDeveloperProfile
import com.example.report.ui.components.interactivePress
import com.example.report.ui.screens.AttendanceScreen
import com.example.report.ui.screens.ContactTreeScreen
import com.example.report.ui.screens.DailyReportsScreen
import com.example.report.ui.screens.EmployeeEvaluationScreen
import com.example.report.ui.screens.EquipmentHistoryScreen
import com.example.report.ui.screens.FlowScreen
import com.example.report.ui.screens.HomeDashboardScreen
import com.example.report.ui.screens.InsulationTestScreen
import com.example.report.ui.screens.LubricationScreen
import com.example.report.ui.screens.MasterDataScreen
import com.example.report.ui.screens.MotorMapScreen
import com.example.report.ui.screens.ScheduleScreen
import com.example.report.ui.screens.ThermalImagingScreen
import com.example.report.ui.screens.VibrationScreen
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import com.example.report.ui.theme.ReportTheme

private data class NavTab(
    val index: Int,
    val label: String,
    val subtitle: String,
    val tag: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val ALL_TABS = listOf(
    NavTab(9, "Home", "Alerts & Hub", "nav_home", Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
    NavTab(0, "Daily Log", "Reports & PDF", "nav_daily_log", Icons.Outlined.EditNote, Icons.Filled.EditNote),
    NavTab(1, "Vibration", "ISO 20816-3", "nav_vibration", Icons.Outlined.GraphicEq, Icons.Filled.GraphicEq),
    NavTab(3, "Lube", "Batch Dosing", "nav_lubrication", Icons.Outlined.WaterDrop, Icons.Filled.WaterDrop),
    NavTab(10, "Thermal", "IR Camera & PDF", "nav_thermal", Icons.Outlined.Thermostat, Icons.Filled.Thermostat),
    NavTab(11, "Motor Map", "Serial & Tags", "nav_motor_map", Icons.Outlined.Hub, Icons.Filled.Hub),
    NavTab(12, "Flow", "P&ID & .M0 Tags", "nav_flow", Icons.Outlined.AccountTree, Icons.Filled.AccountTree),
    NavTab(13, "تواصل بي", "Team Org Tree", "nav_contacts", Icons.Outlined.ContactPhone, Icons.Filled.ContactPhone),
    NavTab(8, "Schedule", "PM • 7:45 AM", "nav_schedule", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    NavTab(2, "Insulation", "DAR & Continuity", "nav_insulation", Icons.Outlined.Bolt, Icons.Filled.Bolt),
    NavTab(4, "Equipment", "History & Specs", "nav_equipment", Icons.Outlined.History, Icons.Filled.History),
    NavTab(5, "Evaluation", "KPI Scores", "nav_evaluation", Icons.Outlined.Analytics, Icons.Filled.Analytics),
    NavTab(6, "Attendance", "Shifts & Leave", "nav_attendance", Icons.Outlined.EventAvailable, Icons.Filled.EventAvailable),
    NavTab(7, "Data", "Tags & Backup", "nav_data", Icons.Outlined.People, Icons.Filled.People),
)

private val PRIMARY_PHONE_TABS = ALL_TABS.take(4)
private val PRIMARY_PHONE_INDICES = PRIMARY_PHONE_TABS.map { it.index }.toSet()
private val MORE_PHONE_TABS = ALL_TABS.drop(4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        MaintenanceAlarmScheduler.ensureChannel(applicationContext)
        val app = application as ReportApp
        setContent {
            ReportTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.factory(app.container.repository, app.container.pdfService),
                )
                val state by vm.uiState.collectAsStateWithLifecycle()
                var showSplashMinTime by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(1900)
                    showSplashMinTime = false
                }

                LaunchedEffect(state.initializing) {
                    if (!state.initializing && state.initError == null) {
                        val pending = runCatching {
                            app.container.repository.getPendingTasksWithReminders()
                        }.getOrDefault(emptyList())
                        MaintenanceAlarmScheduler.rescheduleAll(applicationContext, pending)

                        val lubes = runCatching {
                            app.container.repository.getLubricationRecords()
                        }.getOrDefault(emptyList())
                        MaintenanceAlarmScheduler.rescheduleAllLubrication(applicationContext, lubes)
                    }
                }

                val showSplash = state.initializing || (showSplashMinTime && state.initError == null)
                AnimatedContent(
                    targetState = when {
                        showSplash -> 0
                        state.initError != null -> 1
                        else -> 2
                    },
                    transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(300)) },
                    label = "root_screen_transition",
                ) { screen ->
                    when (screen) {
                        0 -> SplashScreen()
                        1 -> ErrorScreen(state.initError.orEmpty(), onRetry = { vm.initialize() })
                        else -> HomeShell(vm = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_industrial_1798318831704)
    } else {
        null
    }

    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(32f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, animationSpec = tween(380))
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }
    LaunchedEffect(Unit) {
        delay(260)
        textAlpha.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(260)
        textOffsetY.animateTo(0f, animationSpec = tween(520, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "splash_ambient")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "ring_rotation",
    )
    val pulseRadius by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_radius",
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AppColors.PrimaryDeep, AppColors.Primary, Color(0xFF0E2540)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_hero_industrial_1798318831704,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.32f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AppColors.PrimaryDeep.copy(alpha = 0.72f),
                            AppColors.Primary.copy(alpha = 0.48f),
                            AppColors.PrimaryDeep.copy(alpha = 0.94f),
                        ),
                    ),
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            // Animated logo stage with expanding pulse ring + rotating precision arcs
            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = size.minDimension * 0.36f
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = pulseAlpha),
                        radius = baseR * pulseRadius,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    drawArc(
                        color = Color(0xFFFBBF24).copy(alpha = 0.72f),
                        startAngle = ringRotation,
                        sweepAngle = 70f,
                        useCenter = false,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = Color(0xFF38BDF8).copy(alpha = 0.55f),
                        startAngle = ringRotation + 180f,
                        sweepAngle = 70f,
                        useCenter = false,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                        .clip(RoundedCornerShape(32.dp))
                        .background(Color.White)
                        .border(2.5.dp, AppColors.AccentBright.copy(alpha = 0.85f), RoundedCornerShape(32.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.report_logo),
                        contentDescription = "REPORT Electrician Logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value
                },
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.AccentBright.copy(alpha = 0.16f))
                        .border(1.dp, AppColors.AccentBright.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_tagline),
                        color = AppColors.AccentGold,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    fontFamily = DisplayFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                )
                Text(
                    text = stringResource(R.string.ncc_subtitle),
                    color = AppColors.HeaderSub,
                    fontSize = 13.5.sp,
                )
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(190.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = AppColors.AccentBright,
                    trackColor = Color.White.copy(alpha = 0.18f),
                )
                Text(
                    text = "Loading equipment tags & schedules...",
                    color = AppColors.HeaderSub.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                )
            }
        }

        Text(
            text = stringResource(R.string.developer_credit),
            color = Color.White.copy(alpha = 0.55f),
            fontFamily = MonoFontFamily,
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 20.dp),
        )
    }
}

@Composable
private fun ErrorScreen(error: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AppColors.Surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Border),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppColors.ErrorBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = AppColors.ErrorText,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Text(
                    "Database initialization failed",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = AppColors.TextDark,
                )
                Text(error, textAlign = TextAlign.Center, color = AppColors.TextMuted, fontSize = 12.5.sp)
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                ) { Text("Retry") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeShell(vm: MainViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showMoreSheet by remember { mutableStateOf(false) }
    var showDeveloperDrawer by remember { mutableStateOf(false) }
    var lastObservedTab by remember { mutableIntStateOf(state.selectedTab) }
    var transitionTrigger by remember { mutableIntStateOf(0) }
    var transitionTab by remember { mutableIntStateOf(state.selectedTab) }

    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab != lastObservedTab) {
            lastObservedTab = state.selectedTab
            transitionTab = state.selectedTab
            transitionTrigger += 1
        }
    }

    BackHandler(enabled = state.selectedTab != 9 && !showDeveloperDrawer) {
        vm.selectTab(9)
    }

    CompositionLocalProvider(LocalOpenDeveloperProfile provides { showDeveloperDrawer = true }) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(AppColors.Background)) {
                val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = AppColors.PrimaryDeep,
                    contentColor = Color.White,
                    header = {
                        Box(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 8.dp)
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.report_logo),
                                contentDescription = "REPORT Logo",
                                modifier = Modifier.size(36.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(6.dp))
                        ALL_TABS.forEach { tab ->
                            val selected = state.selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, fontSize = 9.5.sp, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AppColors.PrimaryDeep,
                                    selectedTextColor = AppColors.AccentGold,
                                    indicatorColor = AppColors.AccentBright,
                                    unselectedIconColor = AppColors.HeaderSub,
                                    unselectedTextColor = AppColors.HeaderSub,
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(bottom = 14.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showDeveloperDrawer = true }
                            .testTag("rail_developer_profile_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, AppColors.AccentGold, CircleShape)
                                .background(AppColors.Primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.developer_ahmed_nabil),
                                contentDescription = "بيانات مطور البرنامج",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            val enterOffset: (Int) -> Int = { if (forward) it / 14 else -it / 14 }
                            val exitOffset: (Int) -> Int = { if (forward) -it / 14 else it / 14 }
                            (fadeIn(animationSpec = tween(240)) + slideInHorizontally(tween(240), enterOffset)) togetherWith
                                (fadeOut(animationSpec = tween(160)) + slideOutHorizontally(tween(160), exitOffset))
                        },
                        label = "tab_content",
                    ) { tab ->
                        when (tab) {
                            9 -> HomeDashboardScreen(
                                equipmentList = state.equipment,
                                employees = state.employees,
                                repository = vm.repository,
                                refreshToken = state.refreshToken,
                                onNavigateToTab = { vm.selectTab(it) },
                            )
                            0 -> DailyReportsScreen(
                                equipmentList = state.equipment,
                                employees = state.employees,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                refreshToken = state.refreshToken,
                                onDataChanged = { vm.notifyReportsChanged() },
                            )
                            1 -> VibrationScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            2 -> InsulationTestScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                onEquipmentAdded = { vm.refreshMasterData() },
                            )
                            3 -> LubricationScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            4 -> EquipmentHistoryScreen(
                                equipmentList = state.equipment,
                                refreshToken = state.refreshToken,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            5 -> EmployeeEvaluationScreen(
                                employees = state.employees,
                                refreshToken = state.refreshToken,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            6 -> AttendanceScreen(
                                employees = state.employees,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                refreshToken = state.refreshToken,
                                onAttendanceChanged = { vm.notifyReportsChanged() },
                                onMasterDataChanged = { vm.refreshMasterData() },
                            )
                            8 -> ScheduleScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            10 -> ThermalImagingScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                onDataChanged = { vm.notifyReportsChanged() },
                            )
                            11 -> MotorMapScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                onDataChanged = { vm.notifyReportsChanged() },
                            )
                            12 -> FlowScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
                                onNavigateToMotorMap = { vm.selectTab(11) },
                                onNavigateToHistory = { vm.selectTab(4) },
                            )
                            13 -> ContactTreeScreen(
                                employees = state.employees,
                                repository = vm.repository,
                                refreshToken = state.refreshToken,
                            )
                            else -> MasterDataScreen(
                                equipmentList = state.equipment,
                                employees = state.employees,
                                refreshToken = state.refreshToken,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                onMasterDataUpdated = { vm.refreshMasterData() },
                            )
                        }
                    }
                }

                // Slim clickable developer credit bar opening the profile drawer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.SurfaceMuted)
                        .clickable { showDeveloperDrawer = true }
                        .padding(vertical = 3.dp)
                        .testTag("credit_developer_profile_button"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Engineering,
                        contentDescription = null,
                        tint = AppColors.Primary.copy(alpha = 0.72f),
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.developer_credit),
                        color = AppColors.TextMuted.copy(alpha = 0.85f),
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (!useRail) {
                    HorizontalDivider(color = AppColors.BorderSubtle)
                    NavigationBar(
                        containerColor = AppColors.Surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        PRIMARY_PHONE_TABS.forEach { tab ->
                            val selected = state.selectedTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AppColors.PrimaryDeep,
                                    selectedTextColor = AppColors.PrimaryDeep,
                                    unselectedIconColor = AppColors.TextMuted,
                                    unselectedTextColor = AppColors.TextMuted,
                                    indicatorColor = AppColors.AccentBright.copy(alpha = 0.24f),
                                ),
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                        val moreSelected = state.selectedTab !in PRIMARY_PHONE_INDICES
                        val moreLabel = MORE_PHONE_TABS.firstOrNull { it.index == state.selectedTab }?.label ?: "More"
                        NavigationBarItem(
                            selected = moreSelected,
                            onClick = { showMoreSheet = true },
                            icon = {
                                Icon(
                                    imageVector = if (moreSelected) Icons.Filled.GridView else Icons.Outlined.GridView,
                                    contentDescription = "More modules",
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = moreLabel,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (moreSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppColors.PrimaryDeep,
                                selectedTextColor = AppColors.PrimaryDeep,
                                unselectedIconColor = AppColors.TextMuted,
                                unselectedTextColor = AppColors.TextMuted,
                                indicatorColor = AppColors.AccentBright.copy(alpha = 0.24f),
                            ),
                            modifier = Modifier.testTag("nav_more"),
                        )
                    }
                }
            }
        }
            }

            // Electrical tools & symbols navigation transition overlay (non-blocking)
            ElectricalTransitionOverlay(
                triggerKey = transitionTrigger,
                targetTab = transitionTab,
            )

            // Developer Profile Side Drawer
            DeveloperProfileDrawer(
                visible = showDeveloperDrawer,
                onDismiss = { showDeveloperDrawer = false },
            )
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = AppColors.Surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "More Modules",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.PrimaryDeep,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MORE_PHONE_TABS.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { tab ->
                                val active = state.selectedTab == tab.index
                                val isFeatured = tab.index == 8 || tab.index == 10 || tab.index == 11 || tab.index == 12 || tab.index == 13
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        showMoreSheet = false
                                        vm.selectTab(tab.index)
                                    },
                                    interactionSource = interaction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .interactivePress(interaction)
                                        .testTag(tab.tag),
                                    shape = RoundedCornerShape(16.dp),
                                    color = when {
                                        active -> AppColors.PrimarySoft
                                        isFeatured -> AppColors.PrimarySoft.copy(alpha = 0.55f)
                                        else -> AppColors.SurfaceMuted
                                    },
                                    border = BorderStroke(
                                        if (active) 1.5.dp else 1.dp,
                                        when {
                                            active -> AppColors.Primary
                                            isFeatured -> AppColors.Primary.copy(alpha = 0.28f)
                                            else -> AppColors.Border
                                        },
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (active || tab.index == 8) AppColors.Primary else Color.White)
                                                .border(1.dp, AppColors.BorderSubtle, RoundedCornerShape(12.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (active) tab.selectedIcon else tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (active || tab.index == 8) AppColors.AccentGold else AppColors.Primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = tab.label,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.TextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = tab.subtitle,
                                                fontSize = 11.sp,
                                                color = AppColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
