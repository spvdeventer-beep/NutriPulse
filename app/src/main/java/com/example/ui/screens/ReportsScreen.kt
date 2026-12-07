package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MealType
import com.example.data.local.PeriodReportSummary
import com.example.data.local.ReportPeriod
import com.example.data.local.UserNutritionGoals
import com.example.ui.components.Animated3DAnimalFigurine
import com.example.ui.components.FoodAnimalTier
import com.example.ui.components.WaterAnimalTier
import com.example.ui.theme.DensityScoreColor
import com.example.ui.theme.MacroCarbsColor
import com.example.ui.theme.MacroFatColor
import com.example.ui.theme.MacroFiberColor
import com.example.ui.theme.MacroProteinColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    selectedPeriod: ReportPeriod,
    report: PeriodReportSummary,
    goals: UserNutritionGoals,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onAdjustWater: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d")
    val rangeSubtitle = if (report.startEpochDay > 0L && report.endEpochDay > 0L) {
        val start = LocalDate.ofEpochDay(report.startEpochDay)
        val end = LocalDate.ofEpochDay(report.endEpochDay)
        when (selectedPeriod) {
            ReportPeriod.DAY -> "Daily Report · ${end.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}"
            ReportPeriod.WEEK -> "Weekly Report · ${start.format(dateFormatter)} – ${end.format(dateFormatter)}"
            ReportPeriod.MONTH -> "Monthly Report · ${start.format(dateFormatter)} – ${end.format(dateFormatter)}"
        }
    } else {
        "${selectedPeriod.label}ly Report"
    }

    val currentFoodTier = FoodAnimalTier.fromRatio(report.calorieRatio)
    val currentWaterTier = WaterAnimalTier.fromRatio(report.waterRatio)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Day / Week / Month Segmented Switcher
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Intake Reports",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = rangeSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_period_selector")
                ) {
                    ReportPeriod.entries.forEachIndexed { index, period ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ReportPeriod.entries.size
                            ),
                            selected = selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                        ) {
                            Text(period.label)
                        }
                    }
                }
            }
        }

        // Food Intake Hero Card: Large 3D Animated Animal NEXT TO Live Caloric Counter + 5-Animal Track
        item {
            FoodAnimalReportCard(
                period = selectedPeriod,
                report = report,
                currentTier = currentFoodTier
            )
        }

        // Water Intake Hero Card: Large 3D Aquatic Animal NEXT TO Hydration Counter + 5-Animal Track
        item {
            WaterAnimalReportCard(
                period = selectedPeriod,
                report = report,
                currentTier = currentWaterTier,
                onAdjustWater = onAdjustWater
            )
        }

        // Period Calorie Breakdown Chart (Meal slots in Day view, 7-day / 30-day bars in Week/Month)
        item {
            PeriodBreakdownChartCard(
                period = selectedPeriod,
                report = report,
                dailyCalorieGoal = goals.dailyCalorieGoal
            )
        }

        // Period Macro & Nutrient Density Summary Card
        item {
            PeriodMacrosSummaryCard(
                period = selectedPeriod,
                report = report
            )
        }
    }
}

@Composable
private fun FoodAnimalReportCard(
    period: ReportPeriod,
    report: PeriodReportSummary,
    currentTier: FoodAnimalTier
) {
    val animatedKcal by animateIntAsState(
        targetValue = report.totalCalories.roundToInt(),
        animationSpec = tween(450),
        label = "reportKcalCounter"
    )
    val accent by animateColorAsState(targetValue = currentTier.accentColor, label = "foodReportAccent")
    val trackFraction by animateFloatAsState(
        targetValue = (currentTier.ordinal / 4f).coerceIn(0.06f, 1f),
        animationSpec = spring(),
        label = "foodTrackFraction"
    )
    val pctOfGoal = (report.calorieRatio * 100.0).roundToInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_food_animal_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${period.label} Caloric Intake",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${currentTier.displayName} · ${currentTier.statusLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Hero Spotlight: 3D Animated Current Animal NEXT TO Caloric Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.size(104.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Animated3DAnimalFigurine(
                            animalKey = currentTier.name,
                            isActive = true,
                            size = 86.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$animatedKcal kcal",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("report_caloric_counter")
                    )
                    Text(
                        text = "of ${report.targetCalories} kcal ${period.label.lowercase()} target ($pctOfGoal%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (period != ReportPeriod.DAY) {
                        Text(
                            text = "Daily Avg: ${report.averageDailyCalories.roundToInt()} kcal · ${report.loggedDaysCount}/${period.days} days logged",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    } else {
                        Text(
                            text = "${report.mealCount} meal${if (report.mealCount == 1) "" else "s"} logged · Target: Gorilla ★",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }
            }

            // Progress rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(trackFraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(accent.copy(alpha = 0.4f), accent))
                        )
                )
            }

            // 5-Animal 3D Progression Row (B&W inactive, Full-Color 3D Animated active)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                FoodAnimalTier.entries.forEach { tier ->
                    ReportAnimalTierItem(
                        animalKey = tier.name,
                        name = tier.displayName,
                        isActive = tier == currentTier,
                        isIdeal = tier.isIdeal,
                        accentColor = tier.accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_food_tier_${tier.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterAnimalReportCard(
    period: ReportPeriod,
    report: PeriodReportSummary,
    currentTier: WaterAnimalTier,
    onAdjustWater: (Int) -> Unit
) {
    val animatedWater by animateIntAsState(
        targetValue = report.totalWaterMl,
        animationSpec = tween(450),
        label = "reportWaterCounter"
    )
    val accent by animateColorAsState(targetValue = currentTier.accentColor, label = "waterReportAccent")
    val trackFraction by animateFloatAsState(
        targetValue = (currentTier.ordinal / 4f).coerceIn(0.06f, 1f),
        animationSpec = spring(),
        label = "waterTrackFraction"
    )
    val pctOfGoal = (report.waterRatio * 100.0).roundToInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_water_animal_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${period.label} Water Intake",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${currentTier.displayName} · ${currentTier.statusLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Hero Spotlight: 3D Animated Current Aquatic Animal NEXT TO Hydration Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = accent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.size(104.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Animated3DAnimalFigurine(
                            animalKey = currentTier.name,
                            isActive = true,
                            size = 86.dp
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$animatedWater ml",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("report_water_counter")
                    )
                    Text(
                        text = "of ${report.targetWaterMl} ml ${period.label.lowercase()} target ($pctOfGoal%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (period == ReportPeriod.DAY) "Ideal: Dolphin ★" else "Avg: ${report.averageDailyWaterMl} ml/day",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedIconButton(
                            onClick = { onAdjustWater(-250) },
                            enabled = report.totalWaterMl > 0,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("report_water_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Remove 250ml", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { onAdjustWater(250) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("report_water_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add 250ml", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(trackFraction)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(accent.copy(alpha = 0.4f), accent))
                        )
                )
            }

            // 5-Animal 3D Aquatic Progression Row (B&W inactive, Full-Color 3D Animated active)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                WaterAnimalTier.entries.forEach { tier ->
                    ReportAnimalTierItem(
                        animalKey = tier.name,
                        name = tier.displayName,
                        isActive = tier == currentTier,
                        isIdeal = tier.isIdeal,
                        accentColor = tier.accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_water_tier_${tier.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportAnimalTierItem(
    animalKey: String,
    name: String,
    isActive: Boolean,
    isIdeal: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            Animated3DAnimalFigurine(
                animalKey = animalKey,
                isActive = isActive,
                size = 52.dp
            )
            if (isIdeal) {
                Surface(
                    shape = CircleShape,
                    color = if (isActive) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Ideal tier",
                        tint = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (isIdeal) "$name ★" else name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PeriodBreakdownChartCard(
    period: ReportPeriod,
    report: PeriodReportSummary,
    dailyCalorieGoal: Int
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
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
            Text(
                text = when (period) {
                    ReportPeriod.DAY -> "Calorie Split by Meal Slot"
                    ReportPeriod.WEEK -> "7-Day Caloric Cadence"
                    ReportPeriod.MONTH -> "30-Day Caloric Overview"
                },
                style = MaterialTheme.typography.titleMedium
            )

            if (period == ReportPeriod.DAY) {
                val maxSlot = maxOf(
                    report.mealTypeCalories.values.maxOrNull() ?: 1.0,
                    dailyCalorieGoal * 0.35
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MealType.entries.forEach { mealType ->
                        val kcal = report.mealTypeCalories[mealType] ?: 0.0
                        val frac = (kcal / maxSlot).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(mealType.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${kcal.roundToInt()} kcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(listOf(primaryColor, secondaryColor)))
                                )
                            }
                        }
                    }
                }
            } else {
                val points = report.dailyPoints
                val maxKcal = maxOf(
                    dailyCalorieGoal * 1.15,
                    points.maxOfOrNull { it.totalCalories } ?: 1.0,
                    500.0
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                ) {
                    val goalY = size.height * (1f - (dailyCalorieGoal / maxKcal).toFloat().coerceIn(0f, 1f))
                    drawLine(
                        color = outlineColor.copy(alpha = 0.7f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    if (points.isNotEmpty()) {
                        val slotW = size.width / points.size
                        val barW = (slotW * if (period == ReportPeriod.WEEK) 0.52f else 0.65f)
                            .coerceIn(4.dp.toPx(), 26.dp.toPx())
                        points.forEachIndexed { idx, pt ->
                            val rawH = ((pt.totalCalories / maxKcal).toFloat().coerceIn(0f, 1f)) * size.height
                            val barH = if (pt.totalCalories > 0) rawH.coerceAtLeast(6.dp.toPx()) else 3.dp.toPx()
                            val left = idx * slotW + (slotW - barW) / 2f
                            val top = size.height - barH

                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (pt.totalCalories > 0) {
                                        listOf(secondaryColor, primaryColor)
                                    } else {
                                        listOf(outlineColor.copy(alpha = 0.3f), outlineColor.copy(alpha = 0.18f))
                                    },
                                    startY = top,
                                    endY = size.height
                                ),
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }

                if (period == ReportPeriod.WEEK && points.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        points.forEach { pt ->
                            val label = LocalDate.ofEpochDay(pt.epochDay)
                                .dayOfWeek
                                .getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (period == ReportPeriod.MONTH && points.size >= 2) {
                    val fmt = DateTimeFormatter.ofPattern("MMM d")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = LocalDate.ofEpochDay(points.first().epochDay).format(fmt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Daily Goal ${dailyCalorieGoal} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = LocalDate.ofEpochDay(points.last().epochDay).format(fmt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodMacrosSummaryCard(
    period: ReportPeriod,
    report: PeriodReportSummary
) {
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
                    text = "${period.label} Nutrition Summary",
                    style = MaterialTheme.typography.titleMedium
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DensityScoreColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Avg Density ${report.averageDensityScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DensityScoreColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportMacroChip("Protein", "${report.totalProtein.roundToInt()}g", MacroProteinColor, Modifier.weight(1f))
                ReportMacroChip("Carbs", "${report.totalCarbs.roundToInt()}g", MacroCarbsColor, Modifier.weight(1f))
                ReportMacroChip("Fat", "${report.totalFat.roundToInt()}g", MacroFatColor, Modifier.weight(1f))
                ReportMacroChip("Fiber", "${report.totalFiber.roundToInt()}g", MacroFiberColor, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReportMacroChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.11f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
