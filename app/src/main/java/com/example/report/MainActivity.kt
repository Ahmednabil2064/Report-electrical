package com.example.report

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.report.ui.MainViewModel
import com.example.report.ui.screens.AttendanceScreen
import com.example.report.ui.screens.DailyReportsScreen
import com.example.report.ui.screens.EmployeeEvaluationScreen
import com.example.report.ui.screens.EquipmentHistoryScreen
import com.example.report.ui.screens.LubricationScreen
import com.example.report.ui.screens.MasterDataScreen
import com.example.report.ui.theme.AppColors
import com.example.report.ui.theme.DisplayFontFamily
import com.example.report.ui.theme.MonoFontFamily
import com.example.report.ui.theme.ReportTheme

private data class NavTab(
    val label: String,
    val tag: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val NAV_TABS = listOf(
    NavTab("Daily Log", "nav_daily_log", Icons.Outlined.EditNote, Icons.Filled.EditNote),
    NavTab("Equipment", "nav_equipment", Icons.Outlined.History, Icons.Filled.History),
    NavTab("Evaluation", "nav_evaluation", Icons.Outlined.Analytics, Icons.Filled.Analytics),
    NavTab("Attendance", "nav_attendance", Icons.Outlined.EventAvailable, Icons.Filled.EventAvailable),
    NavTab("Lube", "nav_lubrication", Icons.Outlined.WaterDrop, Icons.Filled.WaterDrop),
    NavTab("Data", "nav_data", Icons.Outlined.People, Icons.Filled.People),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val app = application as ReportApp
        setContent {
            ReportTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.factory(app.container.repository, app.container.pdfService),
                )
                val state by vm.uiState.collectAsStateWithLifecycle()

                when {
                    state.initializing -> SplashScreen()
                    state.initError != null -> ErrorScreen(state.initError!!, onRetry = { vm.initialize() })
                    else -> HomeShell(vm = vm)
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
                .alpha(0.38f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AppColors.PrimaryDeep.copy(alpha = 0.7f),
                            AppColors.Primary.copy(alpha = 0.45f),
                            AppColors.PrimaryDeep.copy(alpha = 0.92f),
                        ),
                    ),
                ),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .border(2.dp, AppColors.AccentBright.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.report_logo),
                    contentDescription = "REPORT Logo",
                    modifier = Modifier.size(86.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.height(10.dp))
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
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            Text(
                text = stringResource(R.string.ncc_subtitle),
                color = AppColors.HeaderSub,
                fontSize = 13.5.sp,
            )
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = AppColors.AccentBright,
                trackColor = Color.White.copy(alpha = 0.18f),
            )
            Text(
                text = "Preparing equipment tags & staff directory...",
                color = AppColors.HeaderSub.copy(alpha = 0.85f),
                fontSize = 11.5.sp,
            )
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

@Composable
private fun HomeShell(vm: MainViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()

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
                    Spacer(Modifier.height(8.dp))
                    NAV_TABS.forEachIndexed { idx, tab ->
                        val selected = state.selectedTab == idx
                        NavigationRailItem(
                            selected = selected,
                            onClick = { vm.selectTab(idx) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label, fontSize = 10.sp, maxLines = 1) },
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
            }

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                        },
                        label = "tab_content",
                    ) { tab ->
                        when (tab) {
                            0 -> DailyReportsScreen(
                                equipmentList = state.equipment,
                                employees = state.employees,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                                onDataChanged = { vm.notifyReportsChanged() },
                            )
                            1 -> EquipmentHistoryScreen(
                                equipmentList = state.equipment,
                                refreshToken = state.refreshToken,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            2 -> EmployeeEvaluationScreen(
                                employees = state.employees,
                                refreshToken = state.refreshToken,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            3 -> AttendanceScreen(
                                employees = state.employees,
                                repository = vm.repository,
                                pdfService = vm.pdfService,
                            )
                            4 -> LubricationScreen(
                                equipmentList = state.equipment,
                                repository = vm.repository,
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

                // Slim subtle credit line integrated cleanly above navigation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.SurfaceMuted)
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.developer_credit),
                        color = AppColors.TextMuted.copy(alpha = 0.72f),
                        fontFamily = MonoFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                if (!useRail) {
                    HorizontalDivider(color = AppColors.BorderSubtle)
                    NavigationBar(
                        containerColor = AppColors.Surface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NAV_TABS.forEachIndexed { idx, tab ->
                            val selected = state.selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(idx) },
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
                    }
                }
            }
        }
    }
}
