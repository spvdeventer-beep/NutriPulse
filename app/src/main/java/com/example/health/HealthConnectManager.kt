package com.example.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.MealType as HcMealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import com.example.data.local.MealLogEntity
import com.example.data.local.MealType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

private const val TAG = "HealthConnectManager"

enum class HealthSdkAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectSnapshot(
    val availability: HealthSdkAvailability = HealthSdkAvailability.UNAVAILABLE,
    val hasAllPermissions: Boolean = false,
    val grantedCount: Int = 0,
    val requiredCount: Int = 5,
    val todaySteps: Long? = null,
    val todayBurnedKcal: Double? = null,
    val latestWeightKg: Double? = null,
    val healthConnectNutritionKcal: Double? = null,
    val lastSyncedMillis: Long? = null,
    val statusMessage: String? = null
)

class HealthConnectManager(private val context: Context) {

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class)
    )

    fun checkAvailability(): HealthSdkAvailability {
        return try {
            when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthSdkAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthSdkAvailability.UPDATE_REQUIRED
                else -> HealthSdkAvailability.UNAVAILABLE
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query Health Connect SDK status", e)
            HealthSdkAvailability.UNAVAILABLE
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (checkAvailability() == HealthSdkAvailability.AVAILABLE) {
            try {
                HealthConnectClient.getOrCreate(context)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to obtain HealthConnectClient", e)
                null
            }
        } else {
            null
        }
    }

    suspend fun readSnapshotForDate(date: LocalDate): HealthConnectSnapshot {
        val availability = checkAvailability()
        if (availability != HealthSdkAvailability.AVAILABLE) {
            val msg = when (availability) {
                HealthSdkAvailability.UPDATE_REQUIRED ->
                    "Health Connect needs an update on this device before syncing."
                HealthSdkAvailability.UNAVAILABLE ->
                    "Health Connect is not available on this device. All meals still save safely to local storage."
                HealthSdkAvailability.AVAILABLE -> null
            }
            return HealthConnectSnapshot(
                availability = availability,
                requiredCount = requiredPermissions.size,
                statusMessage = msg
            )
        }

        val client = getClientOrNull() ?: return HealthConnectSnapshot(
            availability = HealthSdkAvailability.UNAVAILABLE,
            requiredCount = requiredPermissions.size,
            statusMessage = "Health Connect client unavailable."
        )

        return try {
            val granted = client.permissionController.getGrantedPermissions()
            val hasAll = granted.containsAll(requiredPermissions)

            if (!hasAll) {
                return HealthConnectSnapshot(
                    availability = availability,
                    hasAllPermissions = false,
                    grantedCount = granted.intersect(requiredPermissions).size,
                    requiredCount = requiredPermissions.size,
                    statusMessage = "Grant Health Connect permissions to read steps, burned calories, weight, and write meals."
                )
            }

            val zone = ZoneId.systemDefault()
            val startInstant = date.atStartOfDay(zone).toInstant()
            val endInstant = date.plusDays(1).atStartOfDay(zone).toInstant()

            val aggregate = client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        TotalCaloriesBurnedRecord.ENERGY_TOTAL,
                        NutritionRecord.ENERGY_TOTAL
                    ),
                    timeRangeFilter = TimeRangeFilter.between(startInstant, endInstant)
                )
            )

            val steps = aggregate[StepsRecord.COUNT_TOTAL]
            val burnedKcal = aggregate[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.inKilocalories
            val hcNutritionKcal = aggregate[NutritionRecord.ENERGY_TOTAL]?.inKilocalories

            val weightResponse = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startInstant.minusSeconds(30L * 24L * 3600L),
                        endInstant
                    )
                )
            )
            val latestWeight = weightResponse.records.maxByOrNull { it.time }?.weight?.inKilograms

            HealthConnectSnapshot(
                availability = availability,
                hasAllPermissions = true,
                grantedCount = requiredPermissions.size,
                requiredCount = requiredPermissions.size,
                todaySteps = steps,
                todayBurnedKcal = burnedKcal,
                latestWeightKg = latestWeight,
                healthConnectNutritionKcal = hcNutritionKcal,
                lastSyncedMillis = System.currentTimeMillis(),
                statusMessage = "Connected and synced with Android Health Connect"
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Missing Health Connect permissions", e)
            HealthConnectSnapshot(
                availability = availability,
                hasAllPermissions = false,
                requiredCount = requiredPermissions.size,
                statusMessage = "Health Connect permissions were revoked or not yet granted."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading Health Connect data", e)
            HealthConnectSnapshot(
                availability = availability,
                requiredCount = requiredPermissions.size,
                statusMessage = "Could not read Health Connect data: ${e.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    suspend fun writeNutritionMeal(meal: MealLogEntity): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(NutritionRecord::class))) {
                return false
            }

            val endTime = recordEndTime(meal)
            val startTime = endTime.minusSeconds(60L * 15L)
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(endTime)

            val hcMealType = when (MealType.fromString(meal.mealType)) {
                MealType.BREAKFAST -> HcMealType.MEAL_TYPE_BREAKFAST
                MealType.LUNCH -> HcMealType.MEAL_TYPE_LUNCH
                MealType.DINNER -> HcMealType.MEAL_TYPE_DINNER
                MealType.SNACK -> HcMealType.MEAL_TYPE_SNACK
            }

            val record = NutritionRecord(
                startTime = startTime,
                startZoneOffset = zoneOffset,
                endTime = endTime,
                endZoneOffset = zoneOffset,
                name = "${meal.foodName} (${meal.consumedWeightGrams.toInt()}g)",
                mealType = hcMealType,
                energy = Energy.kilocalories(meal.totalCalories.coerceAtLeast(0.0)),
                protein = Mass.grams(meal.proteinGrams.coerceAtLeast(0.0)),
                totalCarbohydrate = Mass.grams(meal.carbsGrams.coerceAtLeast(0.0)),
                totalFat = Mass.grams(meal.fatGrams.coerceAtLeast(0.0)),
                dietaryFiber = Mass.grams(meal.fiberGrams.coerceAtLeast(0.0)),
                // A stable client id lets us find (and delete) this record later, and makes a
                // re-sync of the same meal update the existing record instead of duplicating it.
                metadata = Metadata.manualEntry(clientRecordId = clientRecordIdFor(meal.id))
            )
            client.insertRecords(listOf(record))
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing NutritionRecord to Health Connect", e)
            false
        }
    }

    /**
     * Removes the Health Connect copies of the given local meals. Only records written with a
     * client record id (see [writeNutritionMeal]) can be matched; returns false if Health Connect
     * is unavailable, write access is missing, or the delete fails.
     */
    suspend fun deleteNutritionMeals(mealIds: List<Long>): Boolean {
        if (mealIds.isEmpty()) return true
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.contains(HealthPermission.getWritePermission(NutritionRecord::class))) {
                return false
            }
            mealIds.chunked(DELETE_BATCH_SIZE).forEach { batch ->
                client.deleteRecords(
                    recordType = NutritionRecord::class,
                    recordIdsList = emptyList(),
                    clientRecordIdsList = batch.map(::clientRecordIdFor)
                )
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed deleting NutritionRecords from Health Connect", e)
            false
        }
    }

    /**
     * Meals logged for the current day keep their real logging time. Meals back-filled for an
     * earlier day are placed on that day, at a typical time for their meal slot, so they are
     * not counted as eaten today.
     */
    private fun recordEndTime(meal: MealLogEntity): Instant {
        val zone = ZoneId.systemDefault()
        val loggedAt = Instant.ofEpochMilli(meal.loggedAtMillis)
        val mealDate = LocalDate.ofEpochDay(meal.dateEpochDay)
        if (loggedAt.atZone(zone).toLocalDate() == mealDate) return loggedAt

        val slotTime = when (MealType.fromString(meal.mealType)) {
            MealType.BREAKFAST -> LocalTime.of(8, 0)
            MealType.LUNCH -> LocalTime.of(12, 30)
            MealType.DINNER -> LocalTime.of(19, 0)
            MealType.SNACK -> LocalTime.of(15, 30)
        }
        return mealDate.atTime(slotTime).atZone(zone).toInstant()
    }

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
        private const val DELETE_BATCH_SIZE = 100

        fun clientRecordIdFor(mealId: Long): String = "nutripulse_meal_$mealId"
    }
}
