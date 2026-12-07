package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiMealSuggestion
import com.example.ai.AiNutritionPlan
import com.example.ai.DailyNutritionContext
import com.example.ai.NutritionAiService
import com.example.ai.PackagingScanResult
import com.example.data.NutritionRepository
import com.example.data.local.AppDatabase
import com.example.data.local.BodyMetricEntity
import com.example.data.local.DailyNutritionTotals
import com.example.data.local.DailyTrendPoint
import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodSourceMethod
import com.example.data.local.MealLogEntity
import com.example.data.local.MealType
import com.example.data.local.PeriodReportSummary
import com.example.data.local.ReportPeriod
import com.example.data.local.UserBodyProfile
import com.example.data.local.UserNutritionGoals
import com.example.data.local.UserPreferencesRepository
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSnapshot
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TAG = "NutriPulseViewModel"

sealed interface LabelScanUiState {
    data object Idle : LabelScanUiState
    data object Scanning : LabelScanUiState
    data class Success(val result: PackagingScanResult) : LabelScanUiState
    data class Error(val message: String) : LabelScanUiState
}

sealed interface AiPlanUiState {
    data object Idle : AiPlanUiState
    data object Loading : AiPlanUiState
    data class Success(val plan: AiNutritionPlan) : AiPlanUiState
    data class Error(val message: String) : AiPlanUiState
}

sealed interface CoachChatUiState {
    data object Idle : CoachChatUiState
    data object Thinking : CoachChatUiState
    data class Streaming(val partialText: String) : CoachChatUiState
    data class Success(val responseText: String) : CoachChatUiState
    data class Error(val message: String) : CoachChatUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class NutriPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferencesRepository = UserPreferencesRepository(application)
    val healthConnectManager = HealthConnectManager(application)
    private val repository = NutritionRepository(
        foodDao = database.foodDao(),
        preferencesRepository = preferencesRepository,
        healthConnectManager = healthConnectManager
    )
    private val aiService = NutritionAiService()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<FoodItemEntity>> = _searchQuery
        .flatMapLatest { query -> repository.searchFoods(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCatalogFoods: StateFlow<List<FoodItemEntity>> = repository.allFoods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyMeals: StateFlow<List<MealLogEntity>> = _selectedDate
        .flatMapLatest { date -> repository.observeMealsForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyTotals: StateFlow<DailyNutritionTotals> = dailyMeals
        .map { meals ->
            if (meals.isEmpty()) {
                DailyNutritionTotals()
            } else {
                val totalCalories = meals.sumOf { it.totalCalories }
                val totalProtein = meals.sumOf { it.proteinGrams }
                val totalCarbs = meals.sumOf { it.carbsGrams }
                val totalFat = meals.sumOf { it.fatGrams }
                val totalFiber = meals.sumOf { it.fiberGrams }
                val weightedDensity = meals.sumOf { it.nutrientDensityScore * it.totalCalories.coerceAtLeast(1.0) }
                val totalWeight = meals.sumOf { it.totalCalories.coerceAtLeast(1.0) }
                DailyNutritionTotals(
                    totalCalories = totalCalories,
                    totalProtein = totalProtein,
                    totalCarbs = totalCarbs,
                    totalFat = totalFat,
                    totalFiber = totalFiber,
                    averageDensityScore = (weightedDensity / totalWeight).roundToInt(),
                    mealCount = meals.size
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyNutritionTotals())

    val sevenDayTrend: StateFlow<List<DailyTrendPoint>> = _selectedDate
        .flatMapLatest { date -> repository.observeSevenDayTrend(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyWaterMl: StateFlow<Int> = _selectedDate
        .flatMapLatest { date -> repository.observeWaterForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.DAY)
    val selectedReportPeriod: StateFlow<ReportPeriod> = _selectedReportPeriod.asStateFlow()

    val periodReport: StateFlow<PeriodReportSummary> = combine(_selectedDate, _selectedReportPeriod) { date, period ->
        date to period
    }
        .flatMapLatest { (date, period) -> repository.observePeriodReport(date, period) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PeriodReportSummary())

    val userGoals: StateFlow<UserNutritionGoals> = repository.userGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserNutritionGoals())

    val bodyProfile: StateFlow<UserBodyProfile> = repository.bodyProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserBodyProfile())

    val bodyMetricsHistory: StateFlow<List<BodyMetricEntity>> = repository.bodyMetricsHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentPreviousMeals: StateFlow<List<MealLogEntity>> = repository.recentPreviousMeals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customFoodCount: StateFlow<Int> = repository.customFoodCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalMealLogCount: StateFlow<Int> = repository.totalMealLogCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _healthSnapshot = MutableStateFlow(HealthConnectSnapshot())
    val healthSnapshot: StateFlow<HealthConnectSnapshot> = _healthSnapshot.asStateFlow()

    private val _labelScanState = MutableStateFlow<LabelScanUiState>(LabelScanUiState.Idle)
    val labelScanState: StateFlow<LabelScanUiState> = _labelScanState.asStateFlow()

    private val _aiPlanState = MutableStateFlow<AiPlanUiState>(AiPlanUiState.Idle)
    val aiPlanState: StateFlow<AiPlanUiState> = _aiPlanState.asStateFlow()

    private val _coachChatState = MutableStateFlow<CoachChatUiState>(CoachChatUiState.Idle)
    val coachChatState: StateFlow<CoachChatUiState> = _coachChatState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    /** The calendar day the app last treated as "today". */
    private var lastKnownToday: LocalDate = _selectedDate.value

    init {
        viewModelScope.launch {
            repository.ensureSeedDataLoaded()
            refreshHealthConnect()
        }
        // While the app stays open across midnight, roll "Today" forward. The coroutine timer
        // pauses while the device sleeps, so the screen also checks again on every resume.
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                delay(Duration.between(now, nextMidnight).toMillis() + 1_000L)
                checkForDayRollover()
            }
        }
    }

    /**
     * If the calendar day has changed and the user was looking at the old "today", move them to
     * the new day so new meals are not logged against yesterday. A past day the user picked on
     * purpose is left as is.
     */
    fun checkForDayRollover() {
        val today = LocalDate.now()
        if (today == lastKnownToday) return
        val wasViewingToday = _selectedDate.value == lastKnownToday
        lastKnownToday = today
        if (wasViewingToday) selectDate(today)
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        refreshHealthConnect()
    }

    fun selectReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    fun shiftDate(days: Long) {
        val target = _selectedDate.value.plusDays(days)
        if (!target.isAfter(LocalDate.now())) {
            selectDate(target)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun resetLabelScanState() {
        _labelScanState.value = LabelScanUiState.Idle
    }

    fun logKnownFood(
        food: FoodItemEntity,
        mealType: MealType,
        consumedWeightGrams: Double
    ) {
        viewModelScope.launch {
            val saved = repository.logFoodItem(
                food = food,
                mealType = mealType,
                consumedWeightGrams = consumedWeightGrams,
                date = _selectedDate.value,
                autoSyncHealthConnect = userGoals.value.autoSyncHealthConnect
            )
            _statusBanner.value = buildString {
                append("Logged ${saved.foodName} (${saved.totalCalories.roundToInt()} kcal)")
                if (saved.syncedToHealthConnect) append(" · Synced to Health Connect")
            }
            if (saved.syncedToHealthConnect) {
                refreshHealthConnect()
            }
        }
    }

    fun saveCustomFoodAndLog(
        name: String,
        category: String,
        caloriesPerRefWeight: Double,
        referenceWeightGrams: Double,
        proteinPerRefGrams: Double,
        carbsPerRefGrams: Double,
        fatPerRefGrams: Double,
        fiberPerRefGrams: Double,
        nutrientDensityScore: Int,
        consumedWeightGrams: Double,
        mealType: MealType,
        sourceMethod: FoodSourceMethod
    ) {
        viewModelScope.launch {
            val newFood = FoodItemEntity(
                name = name.trim(),
                category = category.ifBlank { "Custom / Home-Cooked" },
                caloriesPerRefWeight = caloriesPerRefWeight,
                referenceWeightGrams = referenceWeightGrams.coerceAtLeast(1.0),
                proteinPerRefGrams = proteinPerRefGrams,
                carbsPerRefGrams = carbsPerRefGrams,
                fatPerRefGrams = fatPerRefGrams,
                fiberPerRefGrams = fiberPerRefGrams,
                nutrientDensityScore = nutrientDensityScore.coerceIn(10, 100),
                visualCategory = mealType.name,
                isUserProvided = true,
                sourceMethod = sourceMethod.name
            )
            val foodId = repository.saveCustomFood(newFood)
            val persistedFood = newFood.copy(id = foodId)
            val savedMeal = repository.logFoodItem(
                food = persistedFood,
                mealType = mealType,
                consumedWeightGrams = consumedWeightGrams,
                date = _selectedDate.value,
                autoSyncHealthConnect = userGoals.value.autoSyncHealthConnect
            )
            _statusBanner.value = "Saved '${persistedFood.name}' locally & logged ${savedMeal.totalCalories.roundToInt()} kcal"
            if (savedMeal.syncedToHealthConnect) {
                refreshHealthConnect()
            }
        }
    }

    fun logAiSuggestion(suggestion: AiMealSuggestion) {
        val mealType = MealType.fromString(suggestion.mealType)
        val tempFood = FoodItemEntity(
            name = suggestion.title,
            category = "AI Recommended",
            caloriesPerRefWeight = suggestion.calories,
            referenceWeightGrams = suggestion.portionGrams.coerceAtLeast(1.0),
            proteinPerRefGrams = suggestion.proteinGrams,
            carbsPerRefGrams = suggestion.carbsGrams,
            fatPerRefGrams = suggestion.fatGrams,
            fiberPerRefGrams = suggestion.fiberGrams,
            nutrientDensityScore = suggestion.nutrientDensityScore,
            visualCategory = mealType.name,
            isUserProvided = true,
            sourceMethod = FoodSourceMethod.AI_SUGGESTION.name
        )
        viewModelScope.launch {
            val id = repository.saveCustomFood(tempFood)
            val saved = repository.logFoodItem(
                food = tempFood.copy(id = id),
                mealType = mealType,
                consumedWeightGrams = suggestion.portionGrams,
                date = _selectedDate.value,
                autoSyncHealthConnect = userGoals.value.autoSyncHealthConnect
            )
            _statusBanner.value = "Logged AI pick: ${saved.foodName} (${saved.totalCalories.roundToInt()} kcal)"
        }
    }

    fun deleteMealLog(mealId: Long) {
        viewModelScope.launch {
            repository.deleteMealLog(mealId)
        }
    }

    fun adjustWaterIntake(deltaMl: Int) {
        viewModelScope.launch {
            val newTotal = repository.adjustWaterIntake(_selectedDate.value, deltaMl)
            val sign = if (deltaMl >= 0) "+" else ""
            _statusBanner.value = "Hydration updated ($sign${deltaMl}ml · Total ${newTotal}ml)"
        }
    }

    fun quickRelogPreviousMeal(previous: MealLogEntity, mealType: MealType) {
        viewModelScope.launch {
            val saved = repository.quickRelogPreviousMeal(
                previous = previous,
                mealType = mealType,
                date = _selectedDate.value,
                autoSyncHealthConnect = userGoals.value.autoSyncHealthConnect
            )
            _statusBanner.value = "Re-logged ${saved.foodName} (${saved.totalCalories.roundToInt()} kcal)"
            if (saved.syncedToHealthConnect) {
                refreshHealthConnect()
            }
        }
    }

    fun recordBodyMetric(ageYears: Int, weightKg: Double, heightCm: Double) {
        viewModelScope.launch {
            repository.recordBodyMetric(ageYears, weightKg, heightCm)
            _statusBanner.value = "Recorded profile (${ageYears}y · ${String.format("%.1f", weightKg)} kg · ${heightCm.roundToInt()} cm) locally"
        }
    }

    fun deleteBodyMetric(id: Long) {
        viewModelScope.launch {
            repository.deleteBodyMetric(id)
        }
    }

    fun deleteCustomFood(foodId: Long) {
        viewModelScope.launch {
            repository.deleteCustomFood(foodId)
        }
    }

    fun scanPackagingPhoto(bitmap: Bitmap, hintName: String) {
        viewModelScope.launch {
            _labelScanState.value = LabelScanUiState.Scanning
            try {
                val result = aiService.analyzePackagingLabel(bitmap, hintName)
                _labelScanState.value = LabelScanUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Packaging label scan timed out", e)
                _labelScanState.value = LabelScanUiState.Error(
                    "Label scan timed out. You can retry or enter calories & weight manually."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Packaging label scan failed", e)
                _labelScanState.value = LabelScanUiState.Error(
                    e.localizedMessage ?: "Could not read label from image. Try a clearer photo or manual input."
                )
            }
        }
    }

    fun generateAiRecommendations() {
        viewModelScope.launch {
            _aiPlanState.value = AiPlanUiState.Loading
            try {
                val context = buildDailyAiContext()
                val plan = aiService.generatePersonalizedPlan(context)
                _aiPlanState.value = AiPlanUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI nutrition plan timed out", e)
                _aiPlanState.value = AiPlanUiState.Error(
                    "Recommendation request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI nutrition plan failed", e)
                _aiPlanState.value = AiPlanUiState.Error(
                    e.localizedMessage ?: "Failed to generate recommendations."
                )
            }
        }
    }

    fun askNutritionCoach(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _coachChatState.value = CoachChatUiState.Thinking
            try {
                val context = buildDailyAiContext()
                val finalResponse = aiService.askNutritionCoachStream(
                    question = trimmed,
                    context = context,
                    onChunk = { partial ->
                        _coachChatState.value = CoachChatUiState.Streaming(partial)
                    }
                )
                if (finalResponse.isNotBlank()) {
                    _coachChatState.value = CoachChatUiState.Success(finalResponse)
                } else {
                    _coachChatState.value = CoachChatUiState.Error("Coach returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Nutrition coach timed out", e)
                _coachChatState.value = CoachChatUiState.Error("Coach request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nutrition coach failed", e)
                _coachChatState.value = CoachChatUiState.Error(
                    e.localizedMessage ?: "Failed to reach nutrition coach."
                )
            }
        }
    }

    fun refreshHealthConnect() {
        viewModelScope.launch {
            _healthSnapshot.value = repository.refreshHealthConnect(_selectedDate.value)
        }
    }

    fun syncLocalMealsToHealthConnect() {
        viewModelScope.launch {
            val count = repository.syncPendingMealsToHealthConnect()
            refreshHealthConnect()
            _statusBanner.value = if (count > 0) {
                "Synced $count meal${if (count == 1) "" else "s"} to Health Connect"
            } else {
                "All local meals are already synced with Health Connect"
            }
        }
    }

    fun updateUserGoals(goals: UserNutritionGoals) {
        viewModelScope.launch {
            repository.updateGoals(goals)
            _statusBanner.value = "Saved nutrition targets locally"
        }
    }

    fun clearAllMealLogs() {
        viewModelScope.launch {
            repository.clearAllLocalLogs()
            _statusBanner.value = "Cleared all local meal logs"
        }
    }

    private fun buildDailyAiContext(): DailyNutritionContext {
        val totals = dailyTotals.value
        val goals = userGoals.value
        val hc = healthSnapshot.value
        val mealsSummary = dailyMeals.value.take(12).map {
            "${it.foodName} (${it.consumedWeightGrams.roundToInt()}g, ${it.totalCalories.roundToInt()} kcal, ${it.mealType})"
        }
        val profile = bodyProfile.value
        return DailyNutritionContext(
            caloriesConsumed = totals.totalCalories,
            calorieGoal = goals.dailyCalorieGoal,
            proteinGrams = totals.totalProtein,
            proteinGoal = goals.proteinGoalGrams,
            carbsGrams = totals.totalCarbs,
            carbsGoal = goals.carbsGoalGrams,
            fatGrams = totals.totalFat,
            fatGoal = goals.fatGoalGrams,
            fiberGrams = totals.totalFiber,
            fiberGoal = goals.fiberGoalGrams,
            averageDensityScore = totals.averageDensityScore,
            loggedFoodsSummary = mealsSummary,
            healthConnectSteps = hc.todaySteps,
            healthConnectBurnedKcal = hc.todayBurnedKcal,
            userAgeYears = profile.ageYears,
            userWeightKg = profile.weightKg,
            userHeightCm = profile.heightCm
        )
    }
}
