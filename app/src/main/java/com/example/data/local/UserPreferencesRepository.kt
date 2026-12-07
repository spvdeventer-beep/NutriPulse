package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nutritionPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nutripulse_local_goals"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DAILY_CALORIES = intPreferencesKey("daily_calorie_goal")
        val PROTEIN_GRAMS = intPreferencesKey("protein_goal_grams")
        val CARBS_GRAMS = intPreferencesKey("carbs_goal_grams")
        val FAT_GRAMS = intPreferencesKey("fat_goal_grams")
        val FIBER_GRAMS = intPreferencesKey("fiber_goal_grams")
        val WATER_GOAL_ML = intPreferencesKey("daily_water_goal_ml")
        val AUTO_SYNC_HC = booleanPreferencesKey("auto_sync_health_connect")
        val USER_AGE_YEARS = intPreferencesKey("user_age_years")
        val USER_WEIGHT_KG = doublePreferencesKey("user_weight_kg")
        val USER_HEIGHT_CM = doublePreferencesKey("user_height_cm")
    }

    val goalsFlow: Flow<UserNutritionGoals> = context.nutritionPrefsDataStore.data.map { prefs ->
        UserNutritionGoals(
            dailyCalorieGoal = prefs[Keys.DAILY_CALORIES] ?: 2100,
            proteinGoalGrams = prefs[Keys.PROTEIN_GRAMS] ?: 135,
            carbsGoalGrams = prefs[Keys.CARBS_GRAMS] ?: 230,
            fatGoalGrams = prefs[Keys.FAT_GRAMS] ?: 68,
            fiberGoalGrams = prefs[Keys.FIBER_GRAMS] ?: 30,
            dailyWaterGoalMl = prefs[Keys.WATER_GOAL_ML] ?: 2500,
            autoSyncHealthConnect = prefs[Keys.AUTO_SYNC_HC] ?: true
        )
    }

    val bodyProfileFlow: Flow<UserBodyProfile> = context.nutritionPrefsDataStore.data.map { prefs ->
        UserBodyProfile(
            ageYears = prefs[Keys.USER_AGE_YEARS],
            weightKg = prefs[Keys.USER_WEIGHT_KG],
            heightCm = prefs[Keys.USER_HEIGHT_CM]
        )
    }

    suspend fun updateGoals(goals: UserNutritionGoals) {
        context.nutritionPrefsDataStore.edit { prefs ->
            prefs[Keys.DAILY_CALORIES] = goals.dailyCalorieGoal.coerceIn(1000, 6000)
            prefs[Keys.PROTEIN_GRAMS] = goals.proteinGoalGrams.coerceIn(30, 400)
            prefs[Keys.CARBS_GRAMS] = goals.carbsGoalGrams.coerceIn(20, 700)
            prefs[Keys.FAT_GRAMS] = goals.fatGoalGrams.coerceIn(20, 250)
            prefs[Keys.FIBER_GRAMS] = goals.fiberGoalGrams.coerceIn(10, 100)
            prefs[Keys.WATER_GOAL_ML] = goals.dailyWaterGoalMl.coerceIn(1000, 6000)
            prefs[Keys.AUTO_SYNC_HC] = goals.autoSyncHealthConnect
        }
    }

    suspend fun updateBodyProfile(ageYears: Int, weightKg: Double, heightCm: Double) {
        context.nutritionPrefsDataStore.edit { prefs ->
            prefs[Keys.USER_AGE_YEARS] = ageYears.coerceIn(5, 120)
            prefs[Keys.USER_WEIGHT_KG] = weightKg.coerceIn(15.0, 350.0)
            prefs[Keys.USER_HEIGHT_CM] = heightCm.coerceIn(50.0, 260.0)
        }
    }
}
