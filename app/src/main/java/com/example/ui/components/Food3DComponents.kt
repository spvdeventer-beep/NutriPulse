package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyNutritionTotals
import com.example.data.local.MealType
import com.example.data.local.UserNutritionGoals
import com.example.ui.theme.CalorieBurnColor
import com.example.ui.theme.DensityScoreColor
import com.example.ui.theme.MacroCarbsColor
import com.example.ui.theme.MacroFatColor
import com.example.ui.theme.MacroFiberColor
import com.example.ui.theme.MacroProteinColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@DrawableRes
fun mealVisualDrawable(visualCategory: String): Int = when (MealType.fromString(visualCategory)) {
    MealType.BREAKFAST -> R.drawable.img_food_breakfast_3d_1796635846417
    MealType.LUNCH -> R.drawable.img_food_lunch_3d_1796635846805
    MealType.DINNER -> R.drawable.img_food_dinner_3d_1796635847997
    MealType.SNACK -> R.drawable.img_food_snack_3d_1796635849870
}

/**
 * Interactive 3D floating food stage with organic levitation, dynamic ground shadow,
 * and touch-drag 3D perspective tilt.
 */
@Composable
fun Floating3DFoodCard(
    mealType: MealType,
    caloriesLogged: Double,
    itemCount: Int,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "food3dFloat")
    val phaseOffset = remember(mealType) { mealType.ordinal * 450 }
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400 + phaseOffset, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val idleTiltY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200 + phaseOffset, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idleTiltY"
    )

    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    val animatedTiltX by animateFloatAsState(
        targetValue = dragTiltX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dragTiltX"
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = dragTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dragTiltY"
    )
    val density = LocalDensity.current.density

    Card(
        modifier = modifier
            .width(168.dp)
            .testTag("meal_3d_card_${mealType.name.lowercase()}")
            .pointerInput(mealType) {
                detectDragGestures(
                    onDragEnd = {
                        dragTiltX = 0f
                        dragTiltY = 0f
                    },
                    onDragCancel = {
                        dragTiltX = 0f
                        dragTiltY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragTiltY = (dragTiltY + dragAmount.x * 0.25f).coerceIn(-22f, 22f)
                        dragTiltX = (dragTiltX - dragAmount.y * 0.25f).coerceIn(-18f, 18f)
                    }
                )
            }
            .clickable(onClick = onQuickAddClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft dynamic elliptical 3D floor shadow reacting to levitation height
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(width = 96.dp, height = 16.dp)
                ) {
                    val shadowScale = 1f - ((5f - floatY) / 30f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x30134E3A), Color.Transparent),
                            center = center,
                            radius = size.width * 0.5f * shadowScale
                        ),
                        topLeft = Offset(
                            x = center.x - (size.width * 0.45f * shadowScale),
                            y = center.y - (size.height * 0.4f * shadowScale)
                        ),
                        size = Size(
                            width = size.width * 0.9f * shadowScale,
                            height = size.height * 0.8f * shadowScale
                        )
                    )
                }

                // 3D floating isometric food artwork
                Image(
                    painter = painterResource(id = mealVisualDrawable(mealType.name)),
                    contentDescription = "${mealType.label} illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(98.dp)
                        .graphicsLayer {
                            translationY = floatY * density * 0.55f
                            rotationX = animatedTiltX + 4f
                            rotationY = animatedTiltY + idleTiltY
                            cameraDistance = 12f * density
                        }
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mealType.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (caloriesLogged > 0) "${caloriesLogged.roundToInt()} kcal" else "Tap to log",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (caloriesLogged > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Log ${mealType.label}",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (itemCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$itemCount item${if (itemCount == 1) "" else "s"} logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
        }
    }
}

/**
 * Small 3D gently-animated food badge used in meal rows and food search items.
 */
@Composable
fun Animated3DFoodThumbnail(
    visualCategory: String,
    contentDescription: String,
    size: Dp = 54.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "thumb3d")
    val wobble by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "thumbWobble"
    )
    val density = LocalDensity.current.density

    Image(
        painter = painterResource(id = mealVisualDrawable(visualCategory)),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationY = wobble
                rotationX = 3f
                cameraDistance = 10f * density
            }
            .clip(RoundedCornerShape(16.dp))
    )
}

/**
 * Sculptural 3D-lit caloric progress ring for the Dashboard Hero.
 */
@Composable
fun Calorie3DRingHero(
    totals: DailyNutritionTotals,
    goals: UserNutritionGoals,
    burnedKcal: Double?,
    modifier: Modifier = Modifier
) {
    val progressTarget = (totals.totalCalories / goals.dailyCalorieGoal.coerceAtLeast(1)).toFloat().coerceIn(0f, 1.15f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceAtMost(1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "calorieRingProgress"
    )
    val animatedKcal by animateIntAsState(
        targetValue = totals.totalCalories.roundToInt(),
        animationSpec = tween(500),
        label = "kcalCounter"
    )
    val remaining = (goals.dailyCalorieGoal - totals.totalCalories.roundToInt())

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val accentLime = MaterialTheme.colorScheme.secondary
    val accentCoral = MaterialTheme.colorScheme.tertiary

    val infinite = rememberInfiniteTransition(label = "ringPulse")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Volumetric 3D Shaded Ring
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 18.dp.toPx()
                        val inset = strokeWidth / 2f + 10.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)

                        // Soft 3D drop halo behind ring
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = glowAlpha * 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(center.x, center.y + 6.dp.toPx()),
                                radius = size.minDimension * 0.54f
                            )
                        )

                        // Recessed 3D track
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Active volumetric gradient arc
                        val sweep = (animatedProgress * 360f).coerceAtLeast(if (totals.totalCalories > 0) 8f else 0f)
                        if (sweep > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(primaryColor, accentLime, accentCoral, primaryColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            // Specular highlight bevel along inner rim
                            drawArc(
                                color = Color.White.copy(alpha = 0.35f),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 2.dp.toPx()),
                                size = Size(arcSize.width - 4.dp.toPx(), arcSize.height - 4.dp.toPx()),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // 3D Glowing Orb Cap at end of arc
                            val angleRad = ((-90f + sweep) * PI / 180.0)
                            val r = arcSize.width / 2f
                            val orbCenter = Offset(
                                x = center.x + (r * cos(angleRad)).toFloat(),
                                y = center.y + (r * sin(angleRad)).toFloat()
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White, accentLime, primaryColor),
                                    center = Offset(orbCenter.x - 2.dp.toPx(), orbCenter.y - 2.dp.toPx()),
                                    radius = strokeWidth * 0.6f
                                ),
                                radius = strokeWidth * 0.45f,
                                center = orbCenter
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$animatedKcal",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "of ${goals.dailyCalorieGoal} kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Right column metrics
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMetricPill(
                        label = if (remaining >= 0) "Remaining" else "Over Goal",
                        value = "${kotlin.math.abs(remaining)} kcal",
                        accent = if (remaining >= 0) primaryColor else accentCoral
                    )
                    HeroMetricPill(
                        label = "Nutrient Density",
                        value = if (totals.mealCount > 0) "${totals.averageDensityScore} / 100" else "-- / 100",
                        accent = DensityScoreColor
                    )
                    if (burnedKcal != null && burnedKcal > 0) {
                        val net = (totals.totalCalories - burnedKcal).roundToInt()
                        HeroMetricPill(
                            label = "Health Net",
                            value = "${if (net >= 0) "+" else ""}$net kcal",
                            accent = CalorieBurnColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Macro density bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MacroMiniProgress(
                    label = "Protein",
                    current = totals.totalProtein,
                    goal = goals.proteinGoalGrams,
                    color = MacroProteinColor,
                    modifier = Modifier.weight(1f)
                )
                MacroMiniProgress(
                    label = "Carbs",
                    current = totals.totalCarbs,
                    goal = goals.carbsGoalGrams,
                    color = MacroCarbsColor,
                    modifier = Modifier.weight(1f)
                )
                MacroMiniProgress(
                    label = "Fat",
                    current = totals.totalFat,
                    goal = goals.fatGoalGrams,
                    color = MacroFatColor,
                    modifier = Modifier.weight(1f)
                )
                MacroMiniProgress(
                    label = "Fiber",
                    current = totals.totalFiber,
                    goal = goals.fiberGoalGrams,
                    color = MacroFiberColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun MacroMiniProgress(
    label: String,
    current: Double,
    goal: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val pct = (current / goal.coerceAtLeast(1)).toFloat().coerceIn(0f, 1f)
    val animPct by animateFloatAsState(targetValue = pct, animationSpec = spring(), label = label)

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "${current.roundToInt()}g",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animPct)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

enum class DensityVisualMode(val label: String) {
    ORBITAL_3D("Orbital Atom"),
    PILLARS_3D("Density Pillars")
}

private data class ProjectedOrb(
    val label: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val color: Color,
    val valueText: String
)

/**
 * Interactive 3D projected Nutritional Density Sculpture rendered in Jetpack Compose Canvas.
 * Drag anywhere on the canvas to rotate the 3D scene in real time.
 */
@Composable
fun NutrientDensity3DSculpture(
    totals: DailyNutritionTotals,
    goals: UserNutritionGoals,
    mode: DensityVisualMode,
    modifier: Modifier = Modifier
) {
    var userYaw by remember { mutableFloatStateOf(0.45f) }
    var userPitch by remember { mutableFloatStateOf(0.32f) }

    val infinite = rememberInfiniteTransition(label = "density3dOrbit")
    val autoAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "autoOrbitAngle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corePulse"
    )

    val proteinRatio = (totals.totalProtein / goals.proteinGoalGrams.coerceAtLeast(1)).toFloat().coerceIn(0.08f, 1.2f)
    val carbsRatio = (totals.totalCarbs / goals.carbsGoalGrams.coerceAtLeast(1)).toFloat().coerceIn(0.08f, 1.2f)
    val fatRatio = (totals.totalFat / goals.fatGoalGrams.coerceAtLeast(1)).toFloat().coerceIn(0.08f, 1.2f)
    val fiberRatio = (totals.totalFiber / goals.fiberGoalGrams.coerceAtLeast(1)).toFloat().coerceIn(0.08f, 1.2f)
    val densityRatio = (totals.averageDensityScore / 100f).coerceIn(0.15f, 1f)

    val animProtein by animateFloatAsState(proteinRatio, spring(), label = "p")
    val animCarbs by animateFloatAsState(carbsRatio, spring(), label = "c")
    val animFat by animateFloatAsState(fatRatio, spring(), label = "f")
    val animFiber by animateFloatAsState(fiberRatio, spring(), label = "fb")
    val animDensity by animateFloatAsState(densityRatio, spring(), label = "d")

    val surfaceTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
    val ringTint = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF15382B),
                        Color(0xFF0C2018),
                        Color(0xFF081410)
                    )
                )
            )
            .pointerInput(mode) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    userYaw += dragAmount.x * 0.01f
                    userPitch = (userPitch + dragAmount.y * 0.008f).coerceIn(-0.9f, 0.9f)
                }
            }
            .testTag("nutrient_density_3d_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseScale = size.minDimension * 0.34f

            if (mode == DensityVisualMode.ORBITAL_3D) {
                draw3DOrbitalAtom(
                    cx = cx,
                    cy = cy,
                    radiusScale = baseScale,
                    yaw = userYaw + autoAngle,
                    pitch = userPitch,
                    pulse = pulse,
                    proteinRatio = animProtein,
                    carbsRatio = animCarbs,
                    fatRatio = animFat,
                    fiberRatio = animFiber,
                    densityRatio = animDensity,
                    densityScore = totals.averageDensityScore
                )
            } else {
                draw3DIsometricPillars(
                    cx = cx,
                    cy = cy,
                    yaw = userYaw,
                    ratios = listOf(
                        Triple("Protein", animProtein.coerceAtMost(1f), MacroProteinColor),
                        Triple("Carbs", animCarbs.coerceAtMost(1f), MacroCarbsColor),
                        Triple("Fat", animFat.coerceAtMost(1f), MacroFatColor),
                        Triple("Fiber", animFiber.coerceAtMost(1f), MacroFiberColor),
                        Triple("Density", animDensity, DensityScoreColor)
                    ),
                    gridColor = ringTint,
                    ambientGlow = surfaceTint
                )
            }
        }

        // Floating HUD top overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFA3E635),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Drag to Rotate",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF10B981).copy(alpha = 0.24f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFF6EE7B7),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Density ${totals.averageDensityScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom color legend
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendDot("Protein", MacroProteinColor)
            LegendDot("Carbs", MacroCarbsColor)
            LegendDot("Fat", MacroFatColor)
            LegendDot("Fiber", MacroFiberColor)
            LegendDot("Core", DensityScoreColor)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

private fun DrawScope.draw3DOrbitalAtom(
    cx: Float,
    cy: Float,
    radiusScale: Float,
    yaw: Float,
    pitch: Float,
    pulse: Float,
    proteinRatio: Float,
    carbsRatio: Float,
    fatRatio: Float,
    fiberRatio: Float,
    densityRatio: Float,
    densityScore: Int
) {
    // Draw 3 tilted elliptical 3D orbit rings
    val tilts = listOf(0.25f, -0.55f, 0.85f)
    tilts.forEachIndexed { idx, tilt ->
        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2f * PI).toFloat()
            val ox = cos(theta) * radiusScale * (1.05f + idx * 0.08f)
            val oy = sin(theta) * radiusScale * 0.42f * sin(tilt + pitch)
            val oz = sin(theta) * radiusScale * cos(tilt)
            val rx = ox * cos(yaw * 0.4f) - oz * sin(yaw * 0.4f)
            val rz = ox * sin(yaw * 0.4f) + oz * cos(yaw * 0.4f)
            val perspective = 420f / (420f + rz)
            val px = cx + rx * perspective
            val py = cy + oy * perspective
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.14f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    // Build 3D objects: central Nutrient Density Core + 4 orbiting Macro Spheres
    val rawOrbs = listOf(
        // Central Core
        Triple(
            floatArrayOf(0f, 0f, 0f),
            (26f + 18f * densityRatio) * pulse,
            Pair(DensityScoreColor, "Density $densityScore")
        ),
        // Orbiting Protein Sphere
        Triple(
            rotate3D(radiusScale * 1.05f, 0f, 0f, yaw, pitch),
            15f + 16f * proteinRatio.coerceAtMost(1f),
            Pair(MacroProteinColor, "Protein")
        ),
        // Orbiting Carbs Sphere
        Triple(
            rotate3D(0f, radiusScale * 0.65f, radiusScale * 0.92f, yaw + 1.57f, pitch + 0.4f),
            15f + 16f * carbsRatio.coerceAtMost(1f),
            Pair(MacroCarbsColor, "Carbs")
        ),
        // Orbiting Fat Sphere
        Triple(
            rotate3D(-radiusScale * 0.98f, -radiusScale * 0.45f, radiusScale * 0.4f, yaw + 3.14f, pitch - 0.35f),
            14f + 15f * fatRatio.coerceAtMost(1f),
            Pair(MacroFatColor, "Fat")
        ),
        // Orbiting Fiber Sphere
        Triple(
            rotate3D(radiusScale * 0.4f, -radiusScale * 0.8f, -radiusScale * 0.85f, yaw + 4.71f, pitch + 0.55f),
            13f + 15f * fiberRatio.coerceAtMost(1f),
            Pair(MacroFiberColor, "Fiber")
        )
    )

    // Perspective projection & painter's algorithm depth sort (back-to-front)
    val projected = rawOrbs.map { (pos, baseR, meta) ->
        val perspective = 460f / (460f + pos[2])
        ProjectedOrb(
            label = meta.second,
            x = cx + pos[0] * perspective,
            y = cy + pos[1] * perspective,
            z = pos[2],
            radius = baseR * perspective * (density / 2.2f).coerceIn(0.85f, 1.4f),
            color = meta.first,
            valueText = meta.second
        )
    }.sortedByDescending { it.z }

    // Draw volumetric spheres with specular highlight & outer aura
    for (orb in projected) {
        // Soft atmospheric halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb.color.copy(alpha = 0.48f), Color.Transparent),
                center = Offset(orb.x, orb.y),
                radius = orb.radius * 2.1f
            ),
            radius = orb.radius * 2.1f,
            center = Offset(orb.x, orb.y)
        )

        // Shaded 3D glossy sphere
        val lightOffset = Offset(orb.x - orb.radius * 0.34f, orb.y - orb.radius * 0.34f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    orb.color,
                    orb.color.copy(alpha = 0.65f),
                    Color(0xFF07130E)
                ),
                center = lightOffset,
                radius = orb.radius * 1.45f
            ),
            radius = orb.radius,
            center = Offset(orb.x, orb.y)
        )
    }
}

private fun DrawScope.draw3DIsometricPillars(
    cx: Float,
    cy: Float,
    yaw: Float,
    ratios: List<Triple<String, Float, Color>>,
    gridColor: Color,
    ambientGlow: Color
) {
    val baseY = cy + size.height * 0.24f
    val maxPillarHeight = size.height * 0.48f
    val totalWidth = size.width * 0.78f
    val spacing = totalWidth / ratios.size
    val startX = cx - totalWidth / 2f + spacing / 2f
    val tiltSkew = (sin(yaw) * 10f).coerceIn(-12f, 12f)
    val halfW = (spacing * 0.30f).coerceAtMost(24.dp.toPx())
    val depthY = halfW * 0.48f

    // Isometric floor platform glow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(ambientGlow.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(cx, baseY + 12.dp.toPx()),
            radius = totalWidth * 0.62f
        ),
        topLeft = Offset(cx - totalWidth * 0.56f, baseY - 14.dp.toPx()),
        size = Size(totalWidth * 1.12f, 44.dp.toPx())
    )

    // Baseline grid line
    drawLine(
        color = gridColor,
        start = Offset(cx - totalWidth * 0.5f, baseY + depthY),
        end = Offset(cx + totalWidth * 0.5f, baseY + depthY),
        strokeWidth = 1.dp.toPx()
    )

    ratios.forEachIndexed { index, (_, ratio, color) ->
        val px = startX + index * spacing
        val h = (maxPillarHeight * ratio.coerceIn(0.12f, 1f))
        val topY = baseY - h

        val leftX = px - halfW + tiltSkew * 0.3f
        val rightX = px + halfW + tiltSkew * 0.3f
        val midX = px + tiltSkew * 0.6f

        // Left shaded 3D face
        val leftFace = Path().apply {
            moveTo(leftX, topY)
            lineTo(midX, topY + depthY)
            lineTo(midX, baseY + depthY)
            lineTo(leftX, baseY)
            close()
        }
        drawPath(
            path = leftFace,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.48f)),
                startY = topY,
                endY = baseY
            )
        )

        // Right darker 3D face
        val rightFace = Path().apply {
            moveTo(midX, topY + depthY)
            lineTo(rightX, topY)
            lineTo(rightX, baseY)
            lineTo(midX, baseY + depthY)
            close()
        }
        drawPath(
            path = rightFace,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.68f), color.copy(alpha = 0.28f)),
                startY = topY,
                endY = baseY
            )
        )

        // Top bright specular diamond face
        val topFace = Path().apply {
            moveTo(midX, topY - depthY)
            lineTo(rightX, topY)
            lineTo(midX, topY + depthY)
            lineTo(leftX, topY)
            close()
        }
        drawPath(
            path = topFace,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f), color),
                start = Offset(midX, topY - depthY),
                end = Offset(midX, topY + depthY)
            )
        )
    }
}

private fun rotate3D(x: Float, y: Float, z: Float, yaw: Float, pitch: Float): FloatArray {
    // Rotate around Y axis (yaw)
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val x1 = x * cosY - z * sinY
    val z1 = x * sinY + z * cosY
    // Rotate around X axis (pitch)
    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val y2 = y * cosP - z1 * sinP
    val z2 = y * sinP + z1 * cosP
    return floatArrayOf(x1, y2, z2)
}
