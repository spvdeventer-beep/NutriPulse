package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.R
import com.example.data.local.BodyMetricEntity
import com.example.data.local.FoodItemEntity
import com.example.data.local.UserBodyProfile
import com.example.data.local.UserNutritionGoals
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectSnapshot
import com.example.health.HealthSdkAvailability
import com.example.ui.theme.CalorieBurnColor
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun HealthPrivacyScreen(
    healthSnapshot: HealthConnectSnapshot,
    healthConnectManager: HealthConnectManager,
    goals: UserNutritionGoals,
    bodyProfile: UserBodyProfile,
    bodyMetricsHistory: List<BodyMetricEntity>,
    allCatalogFoods: List<FoodItemEntity>,
    customFoodCount: Int,
    totalMealLogCount: Int,
    onRefreshHealthConnect: () -> Unit,
    onSyncMealsToHealthConnect: () -> Unit,
    onUpdateGoals: (UserNutritionGoals) -> Unit,
    onRecordBodyMetric: (ageYears: Int, weightKg: Double, heightCm: Double) -> Unit,
    onDeleteBodyMetric: (Long) -> Unit,
    onDeleteCustomFood: (Long) -> Unit,
    onClearAllLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customFoods = remember(allCatalogFoods) { allCatalogFoods.filter { it.isUserProvided } }

    var calGoalText by remember(goals.dailyCalorieGoal) { mutableStateOf(goals.dailyCalorieGoal.toString()) }
    var protGoalText by remember(goals.proteinGoalGrams) { mutableStateOf(goals.proteinGoalGrams.toString()) }
    var carbGoalText by remember(goals.carbsGoalGrams) { mutableStateOf(goals.carbsGoalGrams.toString()) }
    var fatGoalText by remember(goals.fatGoalGrams) { mutableStateOf(goals.fatGoalGrams.toString()) }
    var waterGoalText by remember(goals.dailyWaterGoalMl) { mutableStateOf(goals.dailyWaterGoalMl.toString()) }
    var ageText by remember(bodyProfile.ageYears) { mutableStateOf(bodyProfile.ageYears?.toString().orEmpty()) }
    var weightText by remember(bodyProfile.weightKg) {
        mutableStateOf(bodyProfile.weightKg?.let { String.format("%.1f", it) }.orEmpty())
    }
    var heightText by remember(bodyProfile.heightCm) {
        mutableStateOf(bodyProfile.heightCm?.roundToInt()?.toString().orEmpty())
    }
    var showClearDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        onRefreshHealthConnect()
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Local Meal Logs?") },
            text = { Text("This permanently deletes all logged meals from your device's local database, along with the copies NutriPulse synced to Health Connect. Your custom food catalog remains intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllLogs()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear Logs")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Health & Privacy Hub",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Body measurements, Android Health Connect sync & strict on-device storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Age, Weight & Height Recorder Card (Local Room + DataStore)
        item {
            val parsedAge = ageText.toIntOrNull()
            val parsedWeight = weightText.toDoubleOrNull()
            val parsedHeight = heightText.toDoubleOrNull()
            val previewProfile = UserBodyProfile(
                ageYears = parsedAge ?: bodyProfile.ageYears,
                weightKg = parsedWeight ?: bodyProfile.weightKg,
                heightCm = parsedHeight ?: bodyProfile.heightCm
            )
            val bmiValue = previewProfile.bmi()
            val bmiCategory = when {
                bmiValue == null -> null
                bmiValue < 18.5 -> "Underweight"
                bmiValue < 25.0 -> "Balanced"
                bmiValue < 30.0 -> "Overweight"
                else -> "Elevated"
            }

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Body Profile Recorder",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (bmiValue != null && bmiCategory != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "BMI ${String.format("%.1f", bmiValue)} · $bmiCategory",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it },
                            label = { Text("Age") },
                            suffix = { Text("y") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_age_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Weight") },
                            suffix = { Text("kg") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_weight_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it },
                            label = { Text("Height") },
                            suffix = { Text("cm") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_height_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    val canRecord = parsedAge != null && parsedAge in 5..120 &&
                        parsedWeight != null && parsedWeight in 15.0..350.0 &&
                        parsedHeight != null && parsedHeight in 50.0..260.0

                    Button(
                        onClick = {
                            if (canRecord && parsedAge != null && parsedWeight != null && parsedHeight != null) {
                                onRecordBodyMetric(parsedAge, parsedWeight, parsedHeight)
                            }
                        },
                        enabled = canRecord,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("record_body_metric_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Record Age, Weight & Height Locally")
                    }

                    val suggestedKcal = previewProfile.suggestedDailyCalories()
                    val suggestedWater = previewProfile.suggestedDailyWaterMl()
                    if (suggestedKcal != null && suggestedWater != null) {
                        FilledTonalButton(
                            onClick = {
                                onUpdateGoals(
                                    goals.copy(
                                        dailyCalorieGoal = suggestedKcal,
                                        dailyWaterGoalMl = suggestedWater
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apply_suggested_targets_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply Suggested: $suggestedKcal kcal · ${suggestedWater}ml water")
                        }
                    }

                    if (bodyMetricsHistory.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "Recent Recorded Measurements (${bodyMetricsHistory.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, HH:mm") }
                        bodyMetricsHistory.take(5).forEach { entry ->
                            val formattedTime = Instant.ofEpochMilli(entry.recordedAtMillis)
                                .atZone(ZoneId.systemDefault())
                                .format(dateFormatter)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.ageYears}y · ${String.format("%.1f", entry.weightKg)} kg · ${entry.heightCm.roundToInt()} cm",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$formattedTime · BMI ${String.format("%.1f", entry.bmi())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBodyMetric(entry.id) },
                                    modifier = Modifier.testTag("delete_body_metric_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete measurement",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Health Connect Integration Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = CalorieBurnColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.health_connect_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        text = healthSnapshot.statusMessage ?: "Connect to read steps, burned calories, weight, and write logged nutrition records.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (healthSnapshot.hasAllPermissions) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HealthMetricBox(
                                label = "Steps",
                                value = "${healthSnapshot.todaySteps ?: 0}",
                                modifier = Modifier.weight(1f)
                            )
                            HealthMetricBox(
                                label = "Burned",
                                value = "${healthSnapshot.todayBurnedKcal?.roundToInt() ?: 0} kcal",
                                modifier = Modifier.weight(1f)
                            )
                            HealthMetricBox(
                                label = "Weight",
                                value = healthSnapshot.latestWeightKg?.let { String.format("%.1f kg", it) } ?: "--",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-sync new meals",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Write NutritionRecords to Health Connect when logging",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = goals.autoSyncHealthConnect,
                                onCheckedChange = { enabled ->
                                    onUpdateGoals(goals.copy(autoSyncHealthConnect = enabled))
                                },
                                modifier = Modifier.testTag("auto_sync_hc_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSyncMealsToHealthConnect,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_meals_hc_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Meals")
                            }
                            OutlinedButton(
                                onClick = onRefreshHealthConnect,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("refresh_hc_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Refresh")
                            }
                        }
                    } else {
                        when (healthSnapshot.availability) {
                            HealthSdkAvailability.AVAILABLE -> {
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(healthConnectManager.requiredPermissions)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("grant_health_connect_button"),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Connect Android Health Connect")
                                }
                            }
                            HealthSdkAvailability.UPDATE_REQUIRED -> {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("market://details?id=${HealthConnectManager.PROVIDER_PACKAGE_NAME}")
                                        )
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Update Health Connect")
                                }
                            }
                            HealthSdkAvailability.UNAVAILABLE -> {
                                OutlinedButton(
                                    onClick = onRefreshHealthConnect,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Recheck Availability")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Nutrition Targets Card (Stored in local DataStore)
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Daily Nutrition Targets",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = calGoalText,
                            onValueChange = { calGoalText = it },
                            label = { Text("Calories (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("goal_calories_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = protGoalText,
                            onValueChange = { protGoalText = it },
                            label = { Text("Protein (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = carbGoalText,
                            onValueChange = { carbGoalText = it },
                            label = { Text("Carbs (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = fatGoalText,
                            onValueChange = { fatGoalText = it },
                            label = { Text("Fat (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    OutlinedTextField(
                        value = waterGoalText,
                        onValueChange = { waterGoalText = it },
                        label = { Text("Daily Water Goal (ml)") },
                        suffix = { Text("ml") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_water_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Button(
                        onClick = {
                            onUpdateGoals(
                                goals.copy(
                                    dailyCalorieGoal = calGoalText.toIntOrNull() ?: goals.dailyCalorieGoal,
                                    proteinGoalGrams = protGoalText.toIntOrNull() ?: goals.proteinGoalGrams,
                                    carbsGoalGrams = carbGoalText.toIntOrNull() ?: goals.carbsGoalGrams,
                                    fatGoalGrams = fatGoalText.toIntOrNull() ?: goals.fatGoalGrams,
                                    dailyWaterGoalMl = waterGoalText.toIntOrNull() ?: goals.dailyWaterGoalMl
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_goals_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Daily Targets Locally")
                    }
                }
            }
        }

        // Local-Only Privacy Vault Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_local_only_badge),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.privacy_local_only_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HealthMetricBox(
                            label = "Catalog Foods",
                            value = "${allCatalogFoods.size}",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricBox(
                            label = "Custom Foods",
                            value = "$customFoodCount",
                            modifier = Modifier.weight(1f)
                        )
                        HealthMetricBox(
                            label = "Meal Logs",
                            value = "$totalMealLogCount",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Cloud backup disabled",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        TextButton(
                            onClick = { showClearDialog = true },
                            enabled = totalMealLogCount > 0,
                            modifier = Modifier.testTag("clear_local_logs_button")
                        ) {
                            Text("Clear Meal Logs")
                        }
                    }
                }
            }
        }

        if (customFoods.isNotEmpty()) {
            item {
                Text(
                    text = "Your Saved Custom & Scanned Foods",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            items(customFoods, key = { "custom_${it.id}" }) { food ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${food.caloriesPerRefWeight.roundToInt()} kcal per ${food.referenceWeightGrams.roundToInt()}g · ${food.category}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteCustomFood(food.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${food.name}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthMetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
