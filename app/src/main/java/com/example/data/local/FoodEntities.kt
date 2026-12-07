package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MealType(val label: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack");

    companion object {
        fun fromString(value: String): MealType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SNACK
    }
}

enum class FoodSourceMethod(val label: String) {
    KNOWN_DB("Local Catalog"),
    MANUAL("Custom Weight Entry"),
    LABEL_PHOTO("Packaging Scan"),
    AI_SUGGESTION("AI Recommendation")
}

@Entity(tableName = "food_items")
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val caloriesPerRefWeight: Double,
    val referenceWeightGrams: Double,
    val proteinPerRefGrams: Double,
    val carbsPerRefGrams: Double,
    val fatPerRefGrams: Double,
    val fiberPerRefGrams: Double,
    val nutrientDensityScore: Int, // 0..100
    val visualCategory: String, // BREAKFAST, LUNCH, DINNER, SNACK
    val isUserProvided: Boolean = false,
    val sourceMethod: String = FoodSourceMethod.KNOWN_DB.name,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun caloriesPer100g(): Double =
        if (referenceWeightGrams > 0.0) (caloriesPerRefWeight / referenceWeightGrams) * 100.0 else 0.0
}

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodItemId: Long? = null,
    val foodName: String,
    val mealType: String,
    val consumedWeightGrams: Double,
    val caloriesPerRefWeight: Double,
    val referenceWeightGrams: Double,
    val totalCalories: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val nutrientDensityScore: Int,
    val visualCategory: String,
    val dateEpochDay: Long,
    val loggedAtMillis: Long = System.currentTimeMillis(),
    val syncedToHealthConnect: Boolean = false
)

data class DailyNutritionTotals(
    val totalCalories: Double = 0.0,
    val totalProtein: Double = 0.0,
    val totalCarbs: Double = 0.0,
    val totalFat: Double = 0.0,
    val totalFiber: Double = 0.0,
    val averageDensityScore: Int = 0,
    val mealCount: Int = 0
)

data class DailyTrendPoint(
    val epochDay: Long,
    val totalCalories: Double,
    val avgDensity: Int
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey val dateEpochDay: Long,
    val totalMilliliters: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "body_metrics")
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ageYears: Int,
    val weightKg: Double,
    val heightCm: Double,
    val recordedAtMillis: Long = System.currentTimeMillis()
) {
    fun bmi(): Double {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
        return weightKg / (heightM * heightM)
    }
}

data class UserBodyProfile(
    val ageYears: Int? = null,
    val weightKg: Double? = null,
    val heightCm: Double? = null
) {
    val isComplete: Boolean
        get() = ageYears != null && weightKg != null && heightCm != null && heightCm > 0.0

    fun bmi(): Double? {
        val w = weightKg ?: return null
        val h = heightCm?.takeIf { it > 0.0 } ?: return null
        val hm = h / 100.0
        return w / (hm * hm)
    }

    fun suggestedDailyCalories(): Int? {
        val age = ageYears ?: return null
        val w = weightKg ?: return null
        val h = heightCm ?: return null
        // Gender-neutral Mifflin-St Jeor BMR midpoint * moderate activity (1.45)
        val bmr = (10.0 * w) + (6.25 * h) - (5.0 * age) - 78.0
        return (bmr * 1.45).toInt().coerceIn(1300, 4200)
    }

    fun suggestedDailyWaterMl(): Int? {
        val w = weightKg ?: return null
        return ((w * 35.0) / 50.0).toInt() * 50
    }
}

data class UserNutritionGoals(
    val dailyCalorieGoal: Int = 2100,
    val proteinGoalGrams: Int = 135,
    val carbsGoalGrams: Int = 230,
    val fatGoalGrams: Int = 68,
    val fiberGoalGrams: Int = 30,
    val dailyWaterGoalMl: Int = 2500,
    val autoSyncHealthConnect: Boolean = true
)

enum class ReportPeriod(val label: String, val days: Int) {
    DAY("Day", 1),
    WEEK("Week", 7),
    MONTH("Month", 30)
}

data class PeriodReportSummary(
    val period: ReportPeriod = ReportPeriod.DAY,
    val startEpochDay: Long = 0L,
    val endEpochDay: Long = 0L,
    val totalCalories: Double = 0.0,
    val targetCalories: Int = 2100,
    val totalWaterMl: Int = 0,
    val targetWaterMl: Int = 2500,
    val totalProtein: Double = 0.0,
    val totalCarbs: Double = 0.0,
    val totalFat: Double = 0.0,
    val totalFiber: Double = 0.0,
    val averageDensityScore: Int = 0,
    val loggedDaysCount: Int = 0,
    val mealCount: Int = 0,
    val dailyPoints: List<DailyTrendPoint> = emptyList(),
    val mealTypeCalories: Map<MealType, Double> = emptyMap()
) {
    val averageDailyCalories: Double
        get() = totalCalories / period.days.coerceAtLeast(1)

    val averageDailyWaterMl: Int
        get() = totalWaterMl / period.days.coerceAtLeast(1)

    val calorieRatio: Double
        get() = totalCalories / targetCalories.coerceAtLeast(1).toDouble()

    val waterRatio: Double
        get() = totalWaterMl.toDouble() / targetWaterMl.coerceAtLeast(1).toDouble()
}
