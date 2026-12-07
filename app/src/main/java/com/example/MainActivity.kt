package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.local.MealType
import com.example.ui.components.LogFoodModalSheet
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DensityLabScreen
import com.example.ui.screens.HealthPrivacyScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.NutriPulseTheme
import com.example.ui.viewmodel.NutriPulseViewModel

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Rounded.Home, Icons.Outlined.Home),
    REPORTS("reports", R.string.nav_reports, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    DENSITY("density_lab", R.string.nav_density, Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    AI_COACH("ai_coach", R.string.nav_ai_coach, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    HEALTH("health_privacy", R.string.nav_health, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            NutriPulseTheme {
                NutriPulseApp()
            }
        }
    }
}

@Composable
private fun NutriPulseApp(
    viewModel: NutriPulseViewModel = viewModel()
) {
    // Saveable so rotation, resizing or theme changes keep the current tab and open sheet.
    var activeTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var showLogSheet by rememberSaveable { mutableStateOf(false) }
    var logSheetInitialMealType by rememberSaveable { mutableStateOf(MealType.BREAKFAST) }

    // Move "Today" forward when the app returns after midnight.
    LifecycleResumeEffect(viewModel) {
        viewModel.checkForDayRollover()
        onPauseOrDispose { }
    }

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val dailyMeals by viewModel.dailyMeals.collectAsStateWithLifecycle()
    val dailyTotals by viewModel.dailyTotals.collectAsStateWithLifecycle()
    val dailyWaterMl by viewModel.dailyWaterMl.collectAsStateWithLifecycle()
    val selectedReportPeriod by viewModel.selectedReportPeriod.collectAsStateWithLifecycle()
    val periodReport by viewModel.periodReport.collectAsStateWithLifecycle()
    val sevenDayTrend by viewModel.sevenDayTrend.collectAsStateWithLifecycle()
    val userGoals by viewModel.userGoals.collectAsStateWithLifecycle()
    val bodyProfile by viewModel.bodyProfile.collectAsStateWithLifecycle()
    val bodyMetricsHistory by viewModel.bodyMetricsHistory.collectAsStateWithLifecycle()
    val recentPreviousMeals by viewModel.recentPreviousMeals.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val allCatalogFoods by viewModel.allCatalogFoods.collectAsStateWithLifecycle()
    val customFoodCount by viewModel.customFoodCount.collectAsStateWithLifecycle()
    val totalMealLogCount by viewModel.totalMealLogCount.collectAsStateWithLifecycle()
    val healthSnapshot by viewModel.healthSnapshot.collectAsStateWithLifecycle()
    val labelScanState by viewModel.labelScanState.collectAsStateWithLifecycle()
    val aiPlanState by viewModel.aiPlanState.collectAsStateWithLifecycle()
    val coachChatState by viewModel.coachChatState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    // Back navigation on secondary tabs returns cleanly to Today
    BackHandler(enabled = activeTab != AppTab.TODAY) {
        activeTab = AppTab.TODAY
    }

    val openLogModal: (MealType) -> Unit = { mealType ->
        logSheetInitialMealType = mealType
        viewModel.updateSearchQuery("")
        viewModel.resetLabelScanState()
        showLogSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag("nav_item_${tab.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                floatingActionButton = {
                    if (activeTab == AppTab.TODAY || activeTab == AppTab.DENSITY) {
                        ExtendedFloatingActionButton(
                            onClick = { openLogModal(MealType.SNACK) },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.fab_log_food)) },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_log_food")
                        )
                    }
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_item_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (activeTab) {
                        AppTab.TODAY -> DashboardScreen(
                            selectedDate = selectedDate,
                            totals = dailyTotals,
                            goals = userGoals,
                            bodyProfile = bodyProfile,
                            waterMl = dailyWaterMl,
                            meals = dailyMeals,
                            previousMeals = recentPreviousMeals,
                            healthSnapshot = healthSnapshot,
                            onShiftDate = viewModel::shiftDate,
                            onAdjustWater = viewModel::adjustWaterIntake,
                            onQuickRelogPreviousMeal = viewModel::quickRelogPreviousMeal,
                            onOpenLogSheet = openLogModal,
                            onDeleteMeal = viewModel::deleteMealLog,
                            onNavigateToDensity = { activeTab = AppTab.DENSITY },
                            onNavigateToHealth = { activeTab = AppTab.HEALTH },
                            modifier = contentModifier
                        )

                        AppTab.REPORTS -> ReportsScreen(
                            selectedPeriod = selectedReportPeriod,
                            report = periodReport,
                            goals = userGoals,
                            onSelectPeriod = viewModel::selectReportPeriod,
                            onAdjustWater = viewModel::adjustWaterIntake,
                            modifier = contentModifier
                        )

                        AppTab.DENSITY -> DensityLabScreen(
                            totals = dailyTotals,
                            goals = userGoals,
                            meals = dailyMeals,
                            sevenDayTrend = sevenDayTrend,
                            modifier = contentModifier
                        )

                        AppTab.AI_COACH -> AiCoachScreen(
                            aiPlanState = aiPlanState,
                            coachChatState = coachChatState,
                            onGeneratePlan = viewModel::generateAiRecommendations,
                            onLogSuggestion = viewModel::logAiSuggestion,
                            onAskCoach = viewModel::askNutritionCoach,
                            modifier = contentModifier
                        )

                        AppTab.HEALTH -> HealthPrivacyScreen(
                            healthSnapshot = healthSnapshot,
                            healthConnectManager = viewModel.healthConnectManager,
                            goals = userGoals,
                            bodyProfile = bodyProfile,
                            bodyMetricsHistory = bodyMetricsHistory,
                            allCatalogFoods = allCatalogFoods,
                            customFoodCount = customFoodCount,
                            totalMealLogCount = totalMealLogCount,
                            onRefreshHealthConnect = viewModel::refreshHealthConnect,
                            onSyncMealsToHealthConnect = viewModel::syncLocalMealsToHealthConnect,
                            onUpdateGoals = viewModel::updateUserGoals,
                            onRecordBodyMetric = viewModel::recordBodyMetric,
                            onDeleteBodyMetric = viewModel::deleteBodyMetric,
                            onDeleteCustomFood = viewModel::deleteCustomFood,
                            onClearAllLogs = viewModel::clearAllMealLogs,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showLogSheet) {
        LogFoodModalSheet(
            initialMealType = logSheetInitialMealType,
            searchQuery = searchQuery,
            searchResults = searchResults,
            previousMeals = recentPreviousMeals,
            labelScanState = labelScanState,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onLogKnownFood = viewModel::logKnownFood,
            onQuickRelogPreviousMeal = viewModel::quickRelogPreviousMeal,
            onSaveCustomFoodAndLog = viewModel::saveCustomFoodAndLog,
            onScanPackagingBitmap = viewModel::scanPackagingPhoto,
            onResetScanState = viewModel::resetLabelScanState,
            onDismiss = { showLogSheet = false }
        )
    }
}
