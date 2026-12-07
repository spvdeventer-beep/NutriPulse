package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.FoodItemEntity
import com.example.data.local.FoodSourceMethod
import com.example.data.local.MealLogEntity
import com.example.data.local.MealType
import com.example.ui.theme.DensityScoreColor
import com.example.ui.viewmodel.LabelScanUiState
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LogSheetMode {
    SEARCH_KNOWN,
    PREVIOUS_MEALS,
    LOG_SELECTED_FOOD,
    ADD_UNKNOWN_CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogFoodModalSheet(
    initialMealType: MealType,
    searchQuery: String,
    searchResults: List<FoodItemEntity>,
    previousMeals: List<MealLogEntity>,
    labelScanState: LabelScanUiState,
    onSearchQueryChange: (String) -> Unit,
    onLogKnownFood: (FoodItemEntity, MealType, Double) -> Unit,
    onQuickRelogPreviousMeal: (MealLogEntity, MealType) -> Unit,
    onSaveCustomFoodAndLog: (
        name: String,
        category: String,
        caloriesPerRef: Double,
        refWeightGrams: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        densityScore: Int,
        consumedGrams: Double,
        mealType: MealType,
        sourceMethod: FoodSourceMethod
    ) -> Unit,
    onScanPackagingBitmap: (Bitmap, String) -> Unit,
    onResetScanState: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMealType by remember(initialMealType) { mutableStateOf(initialMealType) }
    var mode by remember { mutableStateOf(LogSheetMode.SEARCH_KNOWN) }
    var selectedFood by remember { mutableStateOf<FoodItemEntity?>(null) }
    var prefillUnknownName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = {
            onResetScanState()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (mode != LogSheetMode.SEARCH_KNOWN) {
                        IconButton(
                            onClick = {
                                onResetScanState()
                                mode = LogSheetMode.SEARCH_KNOWN
                            },
                            modifier = Modifier.testTag("log_sheet_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to food search"
                            )
                        }
                    }
                    Text(
                        text = when (mode) {
                            LogSheetMode.SEARCH_KNOWN -> "Log Food Intake"
                            LogSheetMode.PREVIOUS_MEALS -> "Previous Meals"
                            LogSheetMode.LOG_SELECTED_FOOD -> "Set Portion Weight"
                            LogSheetMode.ADD_UNKNOWN_CUSTOM -> "Unknown / Custom Food"
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                IconButton(
                    onClick = {
                        onResetScanState()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("log_sheet_close_button")
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Meal Type Selector Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = selectedMealType == meal,
                        onClick = { selectedMealType = meal },
                        label = { Text(meal.label) },
                        modifier = Modifier.testTag("meal_type_chip_${meal.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick switch between Catalog Search and Previous Meals
            if (mode == LogSheetMode.SEARCH_KNOWN || mode == LogSheetMode.PREVIOUS_MEALS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == LogSheetMode.SEARCH_KNOWN,
                        onClick = { mode = LogSheetMode.SEARCH_KNOWN },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Food Catalog") },
                        modifier = Modifier.testTag("log_tab_catalog")
                    )
                    FilterChip(
                        selected = mode == LogSheetMode.PREVIOUS_MEALS,
                        onClick = { mode = LogSheetMode.PREVIOUS_MEALS },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Previous Meals (${previousMeals.size})") },
                        modifier = Modifier.testTag("log_tab_previous_meals")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            when (mode) {
                LogSheetMode.SEARCH_KNOWN -> {
                    SearchKnownFoodContent(
                        searchQuery = searchQuery,
                        searchResults = searchResults,
                        onSearchQueryChange = onSearchQueryChange,
                        onSelectFood = { food ->
                            selectedFood = food
                            mode = LogSheetMode.LOG_SELECTED_FOOD
                        },
                        onStartUnknownFood = { nameHint ->
                            prefillUnknownName = nameHint
                            onResetScanState()
                            mode = LogSheetMode.ADD_UNKNOWN_CUSTOM
                        }
                    )
                }

                LogSheetMode.PREVIOUS_MEALS -> {
                    PreviousMealsQuickList(
                        previousMeals = previousMeals,
                        selectedMealType = selectedMealType,
                        onQuickRelog = { meal ->
                            onQuickRelogPreviousMeal(meal, selectedMealType)
                            onDismiss()
                        }
                    )
                }

                LogSheetMode.LOG_SELECTED_FOOD -> {
                    val food = selectedFood
                    if (food != null) {
                        KnownFoodWeightLogger(
                            food = food,
                            mealType = selectedMealType,
                            onConfirmLog = { consumedGrams ->
                                onLogKnownFood(food, selectedMealType, consumedGrams)
                                onDismiss()
                            }
                        )
                    }
                }

                LogSheetMode.ADD_UNKNOWN_CUSTOM -> {
                    UnknownOrCustomFoodForm(
                        initialName = prefillUnknownName,
                        mealType = selectedMealType,
                        labelScanState = labelScanState,
                        onScanPackagingBitmap = onScanPackagingBitmap,
                        onSaveAndLog = { name, category, kcalPerRef, refGrams, p, c, f, fiber, density, consumedGrams, source ->
                            onSaveCustomFoodAndLog(
                                name, category, kcalPerRef, refGrams,
                                p, c, f, fiber, density, consumedGrams,
                                selectedMealType, source
                            )
                            onResetScanState()
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviousMealsQuickList(
    previousMeals: List<MealLogEntity>,
    selectedMealType: MealType,
    onQuickRelog: (MealLogEntity) -> Unit
) {
    if (previousMeals.isEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("previous_meals_empty_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "No previous meals recorded yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Any meals, snacks, or home-cooked dishes you log will appear here automatically for 1-tap quick selection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Text(
            text = "Tap any previous meal to log immediately to ${selectedMealType.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(previousMeals, key = { "prev_${it.id}" }) { meal ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onQuickRelog(meal) }
                        .testTag("previous_meal_item_${meal.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Animated3DFoodThumbnail(
                            visualCategory = meal.visualCategory,
                            contentDescription = meal.foodName,
                            size = 48.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = meal.foodName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${meal.consumedWeightGrams.roundToInt()}g · ${meal.totalCalories.roundToInt()} kcal · P ${meal.proteinGrams.roundToInt()}g",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onQuickRelog(meal) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("quick_relog_btn_${meal.id}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchKnownFoodContent(
    searchQuery: String,
    searchResults: List<FoodItemEntity>,
    onSearchQueryChange: (String) -> Unit,
    onSelectFood: (FoodItemEntity) -> Unit,
    onStartUnknownFood: (String) -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("food_search_input"),
        placeholder = { Text("Search known foods (e.g., salmon, oats, apple)...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (searchQuery.isNotBlank()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Always provide quick access to Unknown / Home-Cooked / Packaging Scan flow
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStartUnknownFood(searchQuery.trim()) }
            .testTag("add_custom_or_scan_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Custom Meal or Scan Packaging Label",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Enter calories + per weight (g) or snap a nutrition label",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            Icon(
                imageVector = Icons.Rounded.AddCircleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (searchResults.isEmpty()) {
        // Explicit Unknown Food prompt when lookup finds no match
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unknown_food_prompt_card"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.unknown_food_prompt_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "We couldn't find \"$searchQuery\" in your local food catalog. " +
                        stringResource(R.string.unknown_food_prompt_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onStartUnknownFood(searchQuery.trim()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provide_unknown_food_button")
                ) {
                    Icon(Icons.Rounded.Scale, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Provide via Photo or Manual Weight")
                }
            }
        }
    } else {
        Text(
            text = "Known Local Foods (${searchResults.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(searchResults, key = { it.id }) { food ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectFood(food) }
                        .testTag("known_food_item_${food.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Animated3DFoodThumbnail(
                            visualCategory = food.visualCategory,
                            contentDescription = food.name,
                            size = 48.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = food.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${food.category} · ${food.caloriesPerRefWeight.roundToInt()} kcal / ${food.referenceWeightGrams.roundToInt()}g",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DensityScoreColor.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "ND ${food.nutrientDensityScore}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DensityScoreColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KnownFoodWeightLogger(
    food: FoodItemEntity,
    mealType: MealType,
    onConfirmLog: (Double) -> Unit
) {
    var weightGrams by remember(food) { mutableDoubleStateOf(food.referenceWeightGrams.coerceIn(50.0, 250.0)) }
    var weightText by remember(food) { mutableStateOf(weightGrams.roundToInt().toString()) }

    val factor = weightGrams / food.referenceWeightGrams.coerceAtLeast(1.0)
    val calcKcal = food.caloriesPerRefWeight * factor
    val calcProtein = food.proteinPerRefGrams * factor
    val calcCarbs = food.carbsPerRefGrams * factor
    val calcFat = food.fatPerRefGrams * factor
    val calcFiber = food.fiberPerRefGrams * factor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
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
                    visualCategory = food.visualCategory,
                    contentDescription = food.name,
                    size = 68.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = food.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Reference: ${food.caloriesPerRefWeight.roundToInt()} kcal per ${food.referenceWeightGrams.roundToInt()}g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${calcKcal.roundToInt()} kcal total",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Exact weight input + quick presets
        OutlinedTextField(
            value = weightText,
            onValueChange = { input ->
                weightText = input
                input.toDoubleOrNull()?.let { if (it > 0) weightGrams = it.coerceAtMost(3000.0) }
            },
            label = { Text("Consumed Portion Weight (grams)") },
            suffix = { Text("g") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("consumed_weight_input"),
            shape = RoundedCornerShape(16.dp)
        )

        Slider(
            value = weightGrams.toFloat().coerceIn(10f, 600f),
            onValueChange = {
                weightGrams = it.toDouble()
                weightText = it.roundToInt().toString()
            },
            valueRange = 10f..600f
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 100, 150, 200, 300).forEach { preset ->
                FilterChip(
                    selected = weightGrams.roundToInt() == preset,
                    onClick = {
                        weightGrams = preset.toDouble()
                        weightText = preset.toString()
                    },
                    label = { Text("${preset}g") }
                )
            }
        }

        // Macro calculation summary
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MacroStatColumn("Protein", "${calcProtein.roundToInt()}g")
                MacroStatColumn("Carbs", "${calcCarbs.roundToInt()}g")
                MacroStatColumn("Fat", "${calcFat.roundToInt()}g")
                MacroStatColumn("Fiber", "${calcFiber.roundToInt()}g")
                MacroStatColumn("Density", "${food.nutrientDensityScore}/100")
            }
        }

        Button(
            onClick = { onConfirmLog(weightGrams.coerceAtLeast(1.0)) },
            enabled = weightGrams > 0.0,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("confirm_log_known_food_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Log ${calcKcal.roundToInt()} kcal to ${mealType.label}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnknownOrCustomFoodForm(
    initialName: String,
    mealType: MealType,
    labelScanState: LabelScanUiState,
    onScanPackagingBitmap: (Bitmap, String) -> Unit,
    onSaveAndLog: (
        name: String,
        category: String,
        caloriesPerRef: Double,
        refWeightGrams: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        densityScore: Int,
        consumedGrams: Double,
        sourceMethod: FoodSourceMethod
    ) -> Unit
) {
    val context = LocalContext.current
    var foodName by remember(initialName) { mutableStateOf(initialName) }
    var caloriesPerRefText by remember { mutableStateOf("") }
    var refWeightText by remember { mutableStateOf("100") }
    var consumedWeightText by remember { mutableStateOf("150") }
    var proteinText by remember { mutableStateOf("0") }
    var carbsText by remember { mutableStateOf("0") }
    var fatText by remember { mutableStateOf("0") }
    var fiberText by remember { mutableStateOf("0") }
    var densityScore by remember { mutableFloatStateOf(72f) }
    var sourceMethod by remember { mutableStateOf(FoodSourceMethod.MANUAL) }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }
    // Saveable so the photo is not lost if the activity is recreated while the camera is open.
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val scope = rememberCoroutineScope()

    // Decode off the main thread: full-size camera photos are slow and memory-heavy to read.
    val scanImageFromUri: (Uri) -> Unit = { uri ->
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, uri) }
            if (bitmap != null) onScanPackagingBitmap(bitmap, foodName)
        }
    }

    // Apply AI packaging scan output directly to form fields
    LaunchedEffect(labelScanState) {
        if (labelScanState is LabelScanUiState.Success) {
            val res = labelScanState.result
            foodName = res.foodName
            caloriesPerRefText = res.caloriesPerRefWeight.roundToInt().toString()
            refWeightText = res.referenceWeightGrams.roundToInt().toString()
            consumedWeightText = res.referenceWeightGrams.roundToInt().toString()
            proteinText = String.format("%.1f", res.proteinPerRefGrams)
            carbsText = String.format("%.1f", res.carbsPerRefGrams)
            fatText = String.format("%.1f", res.fatPerRefGrams)
            fiberText = String.format("%.1f", res.fiberPerRefGrams)
            densityScore = res.nutrientDensityScore.toFloat()
            sourceMethod = FoodSourceMethod.LABEL_PHOTO
        }
    }

    // Zero-permission Android Photo Picker for packaging label photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) scanImageFromUri(uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) scanImageFromUri(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            val uri = createTempScanUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionMessage = "Camera permission denied. You can choose a packaging photo from your gallery or enter values manually."
        }
    }

    val kcalVal = caloriesPerRefText.toDoubleOrNull()
    val refWeightVal = refWeightText.toDoubleOrNull()
    val consumedVal = consumedWeightText.toDoubleOrNull()
    val computedTotalKcal = if (kcalVal != null && refWeightVal != null && refWeightVal > 0 && consumedVal != null && consumedVal > 0) {
        (consumedVal / refWeightVal) * kcalVal
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Option 1: Packaging Photo Scan (AI Vision)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Option 1 · Scan Packaging Label Photo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Snap or pick a photo of the nutrition facts panel to extract calories & per-weight automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val hasCamera = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCamera) {
                                val uri = createTempScanUri(context)
                                pendingCameraUri = uri
                                takePictureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_packaging_camera_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera")
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_packaging_gallery_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo")
                    }
                }

                cameraPermissionMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                when (labelScanState) {
                    is LabelScanUiState.Scanning -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Reading nutrition label with AI...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is LabelScanUiState.Success -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Extracted: ${labelScanState.result.note}. Review below & save.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    is LabelScanUiState.Error -> {
                        Text(
                            text = labelScanState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    LabelScanUiState.Idle -> Unit
                }
            }
        }

        HorizontalDivider()

        // Option 2: Manual Calories + Per-Weight Input (also editable after scan!)
        Text(
            text = "Option 2 · Exact Calories & Per-Weight Input",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Ideal for custom home-cooked meals, batch recipes, or any unknown packaged food.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = foodName,
            onValueChange = { foodName = it },
            label = { Text("Food or Home-Cooked Meal Name *") },
            placeholder = { Text("e.g., Homemade Lentil Chili") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_food_name_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = caloriesPerRefText,
                onValueChange = { caloriesPerRefText = it },
                label = { Text("Calories (kcal) *") },
                placeholder = { Text("e.g. 240") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_calories_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = refWeightText,
                onValueChange = { refWeightText = it },
                label = { Text("Per Weight (g) *") },
                placeholder = { Text("100") },
                suffix = { Text("g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_ref_weight_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }

        // Quick Per-Weight basis presets
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(100, 50, 150, 250).forEach { basis ->
                FilterChip(
                    selected = refWeightText == basis.toString(),
                    onClick = { refWeightText = basis.toString() },
                    label = { Text("per ${basis}g") }
                )
            }
        }

        OutlinedTextField(
            value = consumedWeightText,
            onValueChange = { consumedWeightText = it },
            label = { Text("Weight You Ate (grams) *") },
            suffix = { Text("g") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_consumed_weight_input"),
            shape = RoundedCornerShape(14.dp)
        )

        // Optional Macros per reference weight
        Text(
            text = "Optional Macros (per ${refWeightText.ifBlank { "100" }}g)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = proteinText,
                onValueChange = { proteinText = it },
                label = { Text("Prot g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = carbsText,
                onValueChange = { carbsText = it },
                label = { Text("Carb g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = fatText,
                onValueChange = { fatText = it },
                label = { Text("Fat g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = fiberText,
                onValueChange = { fiberText = it },
                label = { Text("Fib g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Live computed calories banner
        if (computedTotalKcal != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calculated Intake (${consumedWeightText}g)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${computedTotalKcal.roundToInt()} kcal",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        val canSubmit = foodName.isNotBlank() &&
            kcalVal != null && kcalVal >= 0.0 &&
            refWeightVal != null && refWeightVal > 0.0 &&
            consumedVal != null && consumedVal > 0.0

        Button(
            onClick = {
                if (canSubmit && kcalVal != null && refWeightVal != null && consumedVal != null) {
                    onSaveAndLog(
                        foodName.trim(),
                        if (sourceMethod == FoodSourceMethod.LABEL_PHOTO) "Scanned Packaged" else "Custom / Home-Cooked",
                        kcalVal,
                        refWeightVal,
                        proteinText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        carbsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        fatText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        fiberText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        densityScore.roundToInt(),
                        consumedVal,
                        sourceMethod
                    )
                }
            },
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_custom_food_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Save to Local Catalog & Log to ${mealType.label}")
        }
    }
}

@Composable
private fun MacroStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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

private fun createTempScanUri(context: Context): Uri {
    val dir = File(context.cacheDir, "label_scans").apply { mkdirs() }
    val file = File(dir, "label_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Longest side to decode scan photos at; the AI service scales down further before upload. */
private const val MAX_SCAN_DECODE_DIMENSION = 2048

/**
 * Decodes a label photo at a reduced size (camera photos can be 50 MP+ and would exhaust memory
 * at full resolution) and turns it upright according to its EXIF orientation.
 */
private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longestSide = max(bounds.outWidth, bounds.outHeight)
        if (longestSide <= 0) return null

        var sampleSize = 1
        while (longestSide / (sampleSize * 2) >= MAX_SCAN_DECODE_DIMENSION) sampleSize *= 2

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        applyExifOrientation(bitmap, orientation)
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}

private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        else -> return bitmap
    }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}
