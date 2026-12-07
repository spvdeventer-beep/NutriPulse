package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Query("SELECT * FROM food_items ORDER BY isUserProvided DESC, name ASC")
    fun observeAllFoods(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE LOWER(name) LIKE '%' || LOWER(:query) || '%' OR LOWER(category) LIKE '%' || LOWER(:query) || '%' ORDER BY isUserProvided DESC, name ASC")
    fun searchFoods(query: String): Flow<List<FoodItemEntity>>

    @Query("SELECT COUNT(*) FROM food_items")
    suspend fun getFoodCount(): Int

    @Query("SELECT COUNT(*) FROM food_items WHERE isUserProvided = 1")
    fun observeCustomFoodCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFood(food: FoodItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFoods(foods: List<FoodItemEntity>)

    @Query("DELETE FROM food_items WHERE id = :id AND isUserProvided = 1")
    suspend fun deleteCustomFood(id: Long)

    @Query("SELECT * FROM meal_logs WHERE dateEpochDay = :epochDay ORDER BY loggedAtMillis DESC")
    fun observeMealsForDay(epochDay: Long): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC")
    fun observeMealsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<MealLogEntity>>

    @Query("SELECT COUNT(*) FROM meal_logs")
    fun observeTotalMealLogCount(): Flow<Int>

    @Query("SELECT * FROM meal_logs WHERE syncedToHealthConnect = 0 ORDER BY loggedAtMillis ASC")
    suspend fun getUnsyncedMeals(): List<MealLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(meal: MealLogEntity): Long

    @Query("SELECT * FROM meal_logs WHERE id = :mealId")
    suspend fun getMealById(mealId: Long): MealLogEntity?

    @Query("SELECT id FROM meal_logs WHERE syncedToHealthConnect = 1")
    suspend fun getSyncedMealIds(): List<Long>

    @Query("UPDATE meal_logs SET syncedToHealthConnect = 1 WHERE id = :mealId")
    suspend fun markMealSynced(mealId: Long)

    @Query("DELETE FROM meal_logs WHERE id = :mealId")
    suspend fun deleteMealLog(mealId: Long)

    @Query("DELETE FROM meal_logs")
    suspend fun clearAllMealLogs()

    @Query("DELETE FROM food_items WHERE isUserProvided = 1")
    suspend fun clearCustomFoods()

    @Query("SELECT totalMilliliters FROM water_logs WHERE dateEpochDay = :epochDay")
    fun observeWaterForDay(epochDay: Long): Flow<Int?>

    @Query("SELECT * FROM water_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY dateEpochDay ASC")
    fun observeWaterInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT totalMilliliters FROM water_logs WHERE dateEpochDay = :epochDay")
    suspend fun getWaterForDay(epochDay: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(waterLog: WaterLogEntity)

    @Query("DELETE FROM water_logs")
    suspend fun clearAllWaterLogs()

    @Query("SELECT * FROM meal_logs ORDER BY loggedAtMillis DESC LIMIT 60")
    fun observeRecentMealLogs(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM body_metrics ORDER BY recordedAtMillis DESC LIMIT 30")
    fun observeBodyMetrics(): Flow<List<BodyMetricEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyMetric(metric: BodyMetricEntity): Long

    @Query("DELETE FROM body_metrics WHERE id = :id")
    suspend fun deleteBodyMetric(id: Long)
}
