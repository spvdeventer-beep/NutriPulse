package com.example.data

import com.example.data.local.BodyMetricEntity
import com.example.data.local.DailyTrendPoint
import com.example.data.local.FoodDao
import com.example.data.local.FoodItemEntity
import com.example.data.local.KnownFoodsSeed
import com.example.data.local.MealLogEntity
import com.example.data.local.MealType
import com.example.data.local.PeriodReportSummary
import com.example.data.local.ReportPeriod
import com.example.data.local.UserBodyProfile
import com.example.data.local.UserNutritionGoals
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WaterLogEntity
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSnapshot
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class NutritionRepository(
    private val foodDao: FoodDao,
    private val preferencesRepository: UserPreferencesRepository,
    val healthConnectManager: HealthConnectManager
) {
    val allFoods: Flow<List<FoodItemEntity>> = foodDao.observeAllFoods()
    val customFoodCount: Flow<Int> = foodDao.observeCustomFoodCount()
    val totalMealLogCount: Flow<Int> = foodDao.observeTotalMealLogCount()
    val userGoals: Flow<UserNutritionGoals> = preferencesRepository.goalsFlow
    val bodyProfile: Flow<UserBodyProfile> = preferencesRepository.bodyProfileFlow
    val bodyMetricsHistory: Flow<List<BodyMetricEntity>> = foodDao.observeBodyMetrics()

    val recentPreviousMeals: Flow<List<MealLogEntity>> = foodDao.observeRecentMealLogs()
        .map { logs ->
            logs.distinctBy { "${it.foodName.lowercase()}_${it.consumedWeightGrams.roundToInt()}" }
                .take(20)
        }

    suspend fun ensureSeedDataLoaded() {
        if (foodDao.getFoodCount() == 0) {
            foodDao.insertFoods(KnownFoodsSeed.defaultFoods())
        }
    }

    fun searchFoods(query: String): Flow<List<FoodItemEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            foodDao.observeAllFoods()
        } else {
            foodDao.searchFoods(trimmed)
        }
    }

    fun observeMealsForDate(date: LocalDate): Flow<List<MealLogEntity>> =
        foodDao.observeMealsForDay(date.toEpochDay())

    fun observeWaterForDate(date: LocalDate): Flow<Int> =
        foodDao.observeWaterForDay(date.toEpochDay()).map { it ?: 0 }

    suspend fun adjustWaterIntake(date: LocalDate, deltaMl: Int): Int {
        val current = foodDao.getWaterForDay(date.toEpochDay()) ?: 0
        val updated = (current + deltaMl).coerceIn(0, 10000)
        foodDao.upsertWaterLog(
            WaterLogEntity(
                dateEpochDay = date.toEpochDay(),
                totalMilliliters = updated,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return updated
    }

    fun observeSevenDayTrend(endDate: LocalDate): Flow<List<DailyTrendPoint>> {
        val startDate = endDate.minusDays(6)
        return foodDao.observeMealsInRange(startDate.toEpochDay(), endDate.toEpochDay())
            .map { logs ->
                val grouped = logs.groupBy { it.dateEpochDay }
                (0..6).map { offset ->
                    val day = startDate.plusDays(offset.toLong()).toEpochDay()
                    val dayLogs = grouped[day].orEmpty()
                    val totalKcal = dayLogs.sumOf { it.totalCalories }
                    val avgDensity = if (dayLogs.isEmpty()) {
                        0
                    } else {
                        val weightedSum = dayLogs.sumOf { it.nutrientDensityScore * it.totalCalories.coerceAtLeast(1.0) }
                        val weightTotal = dayLogs.sumOf { it.totalCalories.coerceAtLeast(1.0) }
                        (weightedSum / weightTotal).roundToInt()
                    }
                    DailyTrendPoint(
                        epochDay = day,
                        totalCalories = totalKcal,
                        avgDensity = avgDensity
                    )
                }
            }
    }

    fun observePeriodReport(endDate: LocalDate, period: ReportPeriod): Flow<PeriodReportSummary> {
        val startDate = endDate.minusDays((period.days - 1).toLong())
        val startEpoch = startDate.toEpochDay()
        val endEpoch = endDate.toEpochDay()

        return combine(
            foodDao.observeMealsInRange(startEpoch, endEpoch),
            foodDao.observeWaterInRange(startEpoch, endEpoch),
            userGoals
        ) { meals, waters, goals ->
            val totalKcal = meals.sumOf { it.totalCalories }
            val totalProtein = meals.sumOf { it.proteinGrams }
            val totalCarbs = meals.sumOf { it.carbsGrams }
            val totalFat = meals.sumOf { it.fatGrams }
            val totalFiber = meals.sumOf { it.fiberGrams }
            val totalWaterMl = waters.sumOf { it.totalMilliliters }

            val avgDensity = if (meals.isEmpty()) {
                0
            } else {
                val weighted = meals.sumOf { it.nutrientDensityScore * it.totalCalories.coerceAtLeast(1.0) }
                val totalW = meals.sumOf { it.totalCalories.coerceAtLeast(1.0) }
                (weighted / totalW).roundToInt()
            }

            val groupedByDay = meals.groupBy { it.dateEpochDay }
            val points = (0 until period.days).map { offset ->
                val dayEpoch = startDate.plusDays(offset.toLong()).toEpochDay()
                val dayLogs = groupedByDay[dayEpoch].orEmpty()
                val dayKcal = dayLogs.sumOf { it.totalCalories }
                val dayDensity = if (dayLogs.isEmpty()) {
                    0
                } else {
                    val ws = dayLogs.sumOf { it.nutrientDensityScore * it.totalCalories.coerceAtLeast(1.0) }
                    val wt = dayLogs.sumOf { it.totalCalories.coerceAtLeast(1.0) }
                    (ws / wt).roundToInt()
                }
                DailyTrendPoint(
                    epochDay = dayEpoch,
                    totalCalories = dayKcal,
                    avgDensity = dayDensity
                )
            }

            val byMealType = MealType.entries.associateWith { type ->
                meals.filter { MealType.fromString(it.mealType) == type }.sumOf { it.totalCalories }
            }

            PeriodReportSummary(
                period = period,
                startEpochDay = startEpoch,
                endEpochDay = endEpoch,
                totalCalories = totalKcal,
                targetCalories = goals.dailyCalorieGoal * period.days,
                totalWaterMl = totalWaterMl,
                targetWaterMl = goals.dailyWaterGoalMl * period.days,
                totalProtein = totalProtein,
                totalCarbs = totalCarbs,
                totalFat = totalFat,
                totalFiber = totalFiber,
                averageDensityScore = avgDensity,
                loggedDaysCount = groupedByDay.keys.size,
                mealCount = meals.size,
                dailyPoints = points,
                mealTypeCalories = byMealType
            )
        }
    }

    suspend fun saveCustomFood(food: FoodItemEntity): Long = foodDao.insertFood(food)

    suspend fun deleteCustomFood(foodId: Long) = foodDao.deleteCustomFood(foodId)

    suspend fun logFoodItem(
        food: FoodItemEntity,
        mealType: MealType,
        consumedWeightGrams: Double,
        date: LocalDate,
        autoSyncHealthConnect: Boolean
    ): MealLogEntity {
        val refGrams = food.referenceWeightGrams.coerceAtLeast(1.0)
        val factor = consumedWeightGrams / refGrams

        val entry = MealLogEntity(
            foodItemId = food.id.takeIf { it > 0 },
            foodName = food.name,
            mealType = mealType.name,
            consumedWeightGrams = consumedWeightGrams,
            caloriesPerRefWeight = food.caloriesPerRefWeight,
            referenceWeightGrams = refGrams,
            totalCalories = food.caloriesPerRefWeight * factor,
            proteinGrams = food.proteinPerRefGrams * factor,
            carbsGrams = food.carbsPerRefGrams * factor,
            fatGrams = food.fatPerRefGrams * factor,
            fiberGrams = food.fiberPerRefGrams * factor,
            nutrientDensityScore = food.nutrientDensityScore,
            visualCategory = food.visualCategory,
            dateEpochDay = date.toEpochDay(),
            loggedAtMillis = System.currentTimeMillis(),
            syncedToHealthConnect = false
        )

        val insertedId = foodDao.insertMealLog(entry)
        val saved = entry.copy(id = insertedId)

        if (autoSyncHealthConnect) {
            val synced = healthConnectManager.writeNutritionMeal(saved)
            if (synced) {
                foodDao.markMealSynced(insertedId)
                return saved.copy(syncedToHealthConnect = true)
            }
        }
        return saved
    }

    suspend fun deleteMealLog(mealId: Long) {
        val meal = foodDao.getMealById(mealId) ?: return
        foodDao.deleteMealLog(mealId)
        if (meal.syncedToHealthConnect) {
            healthConnectManager.deleteNutritionMeals(listOf(mealId))
        }
    }

    suspend fun syncPendingMealsToHealthConnect(): Int {
        val unsynced = foodDao.getUnsyncedMeals()
        var syncedCount = 0
        for (meal in unsynced) {
            if (healthConnectManager.writeNutritionMeal(meal)) {
                foodDao.markMealSynced(meal.id)
                syncedCount++
            }
        }
        return syncedCount
    }

    suspend fun refreshHealthConnect(date: LocalDate): HealthConnectSnapshot =
        healthConnectManager.readSnapshotForDate(date)

    suspend fun updateGoals(goals: UserNutritionGoals) =
        preferencesRepository.updateGoals(goals)

    suspend fun recordBodyMetric(ageYears: Int, weightKg: Double, heightCm: Double) {
        preferencesRepository.updateBodyProfile(ageYears, weightKg, heightCm)
        foodDao.insertBodyMetric(
            BodyMetricEntity(
                ageYears = ageYears.coerceIn(5, 120),
                weightKg = weightKg.coerceIn(15.0, 350.0),
                heightCm = heightCm.coerceIn(50.0, 260.0),
                recordedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBodyMetric(id: Long) = foodDao.deleteBodyMetric(id)

    suspend fun quickRelogPreviousMeal(
        previous: MealLogEntity,
        mealType: MealType,
        date: LocalDate,
        autoSyncHealthConnect: Boolean
    ): MealLogEntity {
        val cloned = previous.copy(
            id = 0,
            mealType = mealType.name,
            dateEpochDay = date.toEpochDay(),
            loggedAtMillis = System.currentTimeMillis(),
            syncedToHealthConnect = false
        )
        val insertedId = foodDao.insertMealLog(cloned)
        val saved = cloned.copy(id = insertedId)
        if (autoSyncHealthConnect && healthConnectManager.writeNutritionMeal(saved)) {
            foodDao.markMealSynced(insertedId)
            return saved.copy(syncedToHealthConnect = true)
        }
        return saved
    }

    suspend fun clearAllLocalLogs() {
        val syncedIds = foodDao.getSyncedMealIds()
        foodDao.clearAllMealLogs()
        healthConnectManager.deleteNutritionMeals(syncedIds)
    }

    suspend fun clearCustomFoods() {
        foodDao.clearCustomFoods()
    }
}
