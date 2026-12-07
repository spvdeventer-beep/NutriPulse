package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyNutritionTotals
import com.example.data.local.DailyTrendPoint
import com.example.data.local.MealLogEntity
import com.example.data.local.UserNutritionGoals
import com.example.ui.components.Animated3DFoodThumbnail
import com.example.ui.components.DensityVisualMode
import com.example.ui.components.NutrientDensity3DSculpture
import com.example.ui.theme.DensityScoreColor
import com.example.ui.theme.MacroCarbsColor
import com.example.ui.theme.MacroFatColor
import com.example.ui.theme.MacroFiberColor
import com.example.ui.theme.MacroProteinColor
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DensityLabScreen(
    totals: DailyNutritionTotals,
    goals: UserNutritionGoals,
    meals: List<MealLogEntity>,
    sevenDayTrend: List<DailyTrendPoint>,
    modifier: Modifier = Modifier
) {
    var visualMode by remember { mutableStateOf(DensityVisualMode.ORBITAL_3D) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Nutritional Density Lab",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = "Visualize micronutrient quality & macro balance interactively.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode switcher chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DensityVisualMode.entries.forEach { mode ->
                    FilterChip(
                        selected = visualMode == mode,
                        onClick = { visualMode = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("density_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Interactive 3D Projected Nutritional Density Sculpture
        item {
            NutrientDensity3DSculpture(
                totals = totals,
                goals = goals,
                mode = visualMode
            )
        }

        // Macro Density Efficiency Grid
        item {
            val totalGramsConsumed = meals.sumOf { it.consumedWeightGrams }.coerceAtLeast(1.0)
            val energyDensityPer100g = if (meals.isEmpty()) 0.0 else (totals.totalCalories / totalGramsConsumed) * 100.0

            Card(
                shape = RoundedCornerShape(24.dp),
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
                        Text(
                            text = "Nutritional Density Telemetry",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DensityScoreColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${energyDensityPer100g.roundToInt()} kcal / 100g",
                                style = MaterialTheme.typography.labelMedium,
                                color = DensityScoreColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    DensityBarRow("Protein Quality", totals.totalProtein, goals.proteinGoalGrams, MacroProteinColor)
                    DensityBarRow("Complex Carbs", totals.totalCarbs, goals.carbsGoalGrams, MacroCarbsColor)
                    DensityBarRow("Healthy Fats", totals.totalFat, goals.fatGoalGrams, MacroFatColor)
                    DensityBarRow("Dietary Fiber", totals.totalFiber, goals.fiberGoalGrams, MacroFiberColor)
                }
            }
        }

        // 7-Day Local Calorie & Density Trend Chart
        item {
            SevenDayDensityChartCard(
                trend = sevenDayTrend,
                calorieGoal = goals.dailyCalorieGoal
            )
        }

        // Ranked Foods by Nutrient Density
        if (meals.isNotEmpty()) {
            item {
                Text(
                    text = "Today's Foods Ranked by Density",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            val ranked = meals.sortedByDescending { it.nutrientDensityScore }
            items(ranked, key = { "ranked_${it.id}" }) { meal ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Animated3DFoodThumbnail(
                            visualCategory = meal.visualCategory,
                            contentDescription = meal.foodName,
                            size = 46.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.foodName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${meal.consumedWeightGrams.roundToInt()}g · ${meal.totalCalories.roundToInt()} kcal · Fiber ${meal.fiberGrams.roundToInt()}g",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val scoreColor = when {
                            meal.nutrientDensityScore >= 85 -> MacroProteinColor
                            meal.nutrientDensityScore >= 65 -> MacroCarbsColor
                            else -> MacroFatColor
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scoreColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${meal.nutrientDensityScore}/100",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = scoreColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DensityBarRow(
    label: String,
    current: Double,
    goal: Int,
    color: Color
) {
    val fraction = (current / goal.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${current.roundToInt()}g / ${goal}g (${(fraction * 100).roundToInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.7f), color)
                        )
                    )
            )
        }
    }
}

@Composable
private fun SevenDayDensityChartCard(
    trend: List<DailyTrendPoint>,
    calorieGoal: Int
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentLime = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outline

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "7-Day Local Intake Trend",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Goal ${calorieGoal} kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val maxKcal = maxOf(
                calorieGoal.toDouble() * 1.15,
                trend.maxOfOrNull { it.totalCalories } ?: 1.0,
                500.0
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val goalY = size.height * (1f - (calorieGoal / maxKcal).toFloat().coerceIn(0f, 1f))
                drawLine(
                    color = outlineColor.copy(alpha = 0.7f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                if (trend.isNotEmpty()) {
                    val slotWidth = size.width / trend.size
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                    trend.forEachIndexed { idx, point ->
                        val h = ((point.totalCalories / maxKcal).toFloat().coerceIn(0f, 1f)) * size.height
                        val barH = if (point.totalCalories > 0) h.coerceAtLeast(8.dp.toPx()) else 4.dp.toPx()
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = size.height - barH

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (point.totalCalories > 0) {
                                    listOf(accentLime, primaryColor)
                                } else {
                                    listOf(outlineColor.copy(alpha = 0.3f), outlineColor.copy(alpha = 0.2f))
                                },
                                startY = top,
                                endY = size.height
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                }
            }

            if (trend.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    trend.forEach { point ->
                        val dayLabel = LocalDate.ofEpochDay(point.epochDay)
                            .dayOfWeek
                            .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
