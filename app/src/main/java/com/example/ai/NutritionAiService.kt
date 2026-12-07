package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NutritionAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class PackagingScanResult(
    val foodName: String,
    val caloriesPerRefWeight: Double,
    val referenceWeightGrams: Double,
    val proteinPerRefGrams: Double,
    val carbsPerRefGrams: Double,
    val fatPerRefGrams: Double,
    val fiberPerRefGrams: Double,
    val nutrientDensityScore: Int,
    val note: String
)

data class AiMealSuggestion(
    val title: String,
    val mealType: String,
    val calories: Double,
    val portionGrams: Double,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val nutrientDensityScore: Int,
    val rationale: String
)

data class AiNutritionPlan(
    val headline: String,
    val dailyDensityAssessment: String,
    val priorityGap: String,
    val suggestions: List<AiMealSuggestion>,
    val microHabits: List<String>
)

data class DailyNutritionContext(
    val caloriesConsumed: Double,
    val calorieGoal: Int,
    val proteinGrams: Double,
    val proteinGoal: Int,
    val carbsGrams: Double,
    val carbsGoal: Int,
    val fatGrams: Double,
    val fatGoal: Int,
    val fiberGrams: Double,
    val fiberGoal: Int,
    val averageDensityScore: Int,
    val loggedFoodsSummary: List<String>,
    val healthConnectSteps: Long?,
    val healthConnectBurnedKcal: Double?,
    val userAgeYears: Int? = null,
    val userWeightKg: Double? = null,
    val userHeightCm: Double? = null
)

class NutritionAiService {

    private val labelScanSchema = Schema.obj(
        properties = mapOf(
            "foodName" to Schema.string(description = "Detected product or food name"),
            "caloriesPerRefWeight" to Schema.double(description = "Calories (kcal) per reference weight shown on label"),
            "referenceWeightGrams" to Schema.double(description = "Reference weight in grams (e.g. 100 or serving size in grams)"),
            "proteinPerRefGrams" to Schema.double(description = "Protein in grams per reference weight"),
            "carbsPerRefGrams" to Schema.double(description = "Total carbohydrates in grams per reference weight"),
            "fatPerRefGrams" to Schema.double(description = "Total fat in grams per reference weight"),
            "fiberPerRefGrams" to Schema.double(description = "Dietary fiber in grams per reference weight"),
            "nutrientDensityScore" to Schema.integer(description = "Estimated nutrient density score from 10 to 100"),
            "note" to Schema.string(description = "Brief note about what was read from the label or serving basis")
        )
    )

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short encouraging 5-8 word headline summarizing today's nutrition"),
            "dailyDensityAssessment" to Schema.string(description = "2-sentence analysis of today's nutritional density and macro balance"),
            "priorityGap" to Schema.string(description = "The single highest-impact nutrient or energy gap to address next"),
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Specific appealing food or meal name"),
                        "mealType" to Schema.enumeration(
                            values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK"),
                            description = "Best meal slot for this suggestion"
                        ),
                        "calories" to Schema.double(description = "Total calories for the recommended portion"),
                        "portionGrams" to Schema.double(description = "Recommended portion weight in grams"),
                        "proteinGrams" to Schema.double(description = "Protein in grams for portion"),
                        "carbsGrams" to Schema.double(description = "Carbs in grams for portion"),
                        "fatGrams" to Schema.double(description = "Fat in grams for portion"),
                        "fiberGrams" to Schema.double(description = "Fiber in grams for portion"),
                        "nutrientDensityScore" to Schema.integer(description = "Nutrient density score from 60 to 100"),
                        "rationale" to Schema.string(description = "Short 1-sentence reason why this fits today's profile")
                    )
                ),
                description = "Exactly 3 personalized next-meal or snack suggestions"
            ),
            "microHabits" to Schema.array(
                items = Schema.string(),
                description = "3 short actionable nutrition coaching tips for the rest of today"
            )
        )
    )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun createCoachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are NutriPulse's registered-dietitian-inspired nutrition coach. " +
                        "Give concise, science-grounded, practical guidance focused on nutritional density, " +
                        "accurate gram-based portioning, and balanced macros. Keep answers crisp and friendly."
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryLabelModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, labelScanSchema, 4096)
    }
    private val fallbackLabelModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, labelScanSchema, 4096)
    }

    private val primaryPlanModel by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, recommendationSchema, 6144)
    }
    private val fallbackPlanModel by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, recommendationSchema, 6144)
    }

    private val primaryCoachModel by lazy {
        createCoachModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackCoachModel by lazy {
        createCoachModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzePackagingLabel(bitmap: Bitmap, hintName: String = ""): PackagingScanResult {
        val scaledBitmap = downscaleBitmapIfNeeded(bitmap, maxDimension = 1280)
        val promptContent = content {
            image(scaledBitmap)
            text(
                buildString {
                    append("Read this food packaging or nutrition facts label carefully. ")
                    if (hintName.isNotBlank()) {
                        append("The user searched for: '$hintName'. ")
                    }
                    append(
                        "Extract the exact calories (kcal) and the exact reference weight in grams " +
                            "(prefer per 100g if listed, otherwise the serving size weight in grams; if only ml is listed treat 1ml≈1g). " +
                            "Also extract protein, carbohydrates, total fat, and dietary fiber for that same reference weight, " +
                            "and assign a nutrientDensityScore (10-100 based on micronutrient/fiber/protein richness vs calories)."
                    )
                }
            )
        }

        val jsonString = runWithFallback(primaryLabelModel, fallbackLabelModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI could not extract text from this packaging photo.")
        }

        val obj = JSONObject(jsonString)
        return PackagingScanResult(
            foodName = obj.optString("foodName", hintName.ifBlank { "Scanned Food" }).trim()
                .ifBlank { "Scanned Food" },
            caloriesPerRefWeight = obj.optDouble("caloriesPerRefWeight", 0.0).coerceAtLeast(0.0),
            referenceWeightGrams = obj.optDouble("referenceWeightGrams", 100.0).coerceAtLeast(1.0),
            proteinPerRefGrams = obj.optDouble("proteinPerRefGrams", 0.0).coerceAtLeast(0.0),
            carbsPerRefGrams = obj.optDouble("carbsPerRefGrams", 0.0).coerceAtLeast(0.0),
            fatPerRefGrams = obj.optDouble("fatPerRefGrams", 0.0).coerceAtLeast(0.0),
            fiberPerRefGrams = obj.optDouble("fiberPerRefGrams", 0.0).coerceAtLeast(0.0),
            nutrientDensityScore = obj.optInt("nutrientDensityScore", 65).coerceIn(10, 100),
            note = obj.optString("note", "Extracted from packaging photo")
        )
    }

    suspend fun generatePersonalizedPlan(context: DailyNutritionContext): AiNutritionPlan {
        val prompt = buildString {
            appendLine("Create a personalized nutrition recommendation plan based on today's intake:")
            appendLine("- Calories consumed: ${context.caloriesConsumed.toInt()} kcal / Goal: ${context.calorieGoal} kcal")
            appendLine("- Protein: ${context.proteinGrams.toInt()}g / ${context.proteinGoal}g")
            appendLine("- Carbs: ${context.carbsGrams.toInt()}g / ${context.carbsGoal}g")
            appendLine("- Fat: ${context.fatGrams.toInt()}g / ${context.fatGoal}g")
            appendLine("- Fiber: ${context.fiberGrams.toInt()}g / ${context.fiberGoal}g")
            appendLine("- Average Nutrient Density Score today: ${context.averageDensityScore}/100")
            if (context.healthConnectSteps != null) {
                appendLine("- Health Connect Steps today: ${context.healthConnectSteps}")
            }
            if (context.healthConnectBurnedKcal != null) {
                appendLine("- Health Connect Burned Energy today: ${context.healthConnectBurnedKcal.toInt()} kcal")
            }
            if (context.userAgeYears != null || context.userWeightKg != null || context.userHeightCm != null) {
                appendLine(
                    "- User Body Profile: Age ${context.userAgeYears ?: "?"} yrs, " +
                        "Weight ${context.userWeightKg?.let { String.format("%.1f", it) } ?: "?"} kg, " +
                        "Height ${context.userHeightCm?.let { String.format("%.0f", it) } ?: "?"} cm"
                )
            }
            if (context.loggedFoodsSummary.isNotEmpty()) {
                appendLine("- Foods eaten today: ${context.loggedFoodsSummary.joinToString("; ")}")
            } else {
                appendLine("- No foods logged yet today; suggest a high-nutrient-density start to the day.")
            }
            appendLine("Provide 3 concrete, delicious, realistic meal or snack suggestions with exact portion grams and macro estimates that fill today's remaining budget and improve nutrient density.")
        }

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty recommendation.")
        }

        val root = JSONObject(jsonString)
        val suggestionsJson = root.optJSONArray("suggestions")
        val suggestions = buildList {
            if (suggestionsJson != null) {
                for (i in 0 until suggestionsJson.length()) {
                    val item = suggestionsJson.getJSONObject(i)
                    add(
                        AiMealSuggestion(
                            title = item.optString("title", "Nutrient-Rich Bowl"),
                            mealType = item.optString("mealType", "SNACK"),
                            calories = item.optDouble("calories", 300.0).coerceAtLeast(10.0),
                            portionGrams = item.optDouble("portionGrams", 200.0).coerceAtLeast(10.0),
                            proteinGrams = item.optDouble("proteinGrams", 20.0).coerceAtLeast(0.0),
                            carbsGrams = item.optDouble("carbsGrams", 25.0).coerceAtLeast(0.0),
                            fatGrams = item.optDouble("fatGrams", 10.0).coerceAtLeast(0.0),
                            fiberGrams = item.optDouble("fiberGrams", 5.0).coerceAtLeast(0.0),
                            nutrientDensityScore = item.optInt("nutrientDensityScore", 85).coerceIn(10, 100),
                            rationale = item.optString("rationale", "Balances your daily macros.")
                        )
                    )
                }
            }
        }
        val habitsJson = root.optJSONArray("microHabits")
        val habits = buildList {
            if (habitsJson != null) {
                for (i in 0 until habitsJson.length()) {
                    val text = habitsJson.optString(i)
                    if (text.isNotBlank()) add(text)
                }
            }
        }

        return AiNutritionPlan(
            headline = root.optString("headline", "Your Personalized Nutrition Insights"),
            dailyDensityAssessment = root.optString(
                "dailyDensityAssessment",
                "Focus on high-fiber whole foods and lean protein to maximize nutritional density."
            ),
            priorityGap = root.optString("priorityGap", "Protein & micronutrient diversity"),
            suggestions = suggestions,
            microHabits = habits
        )
    }

    suspend fun askNutritionCoachStream(
        question: String,
        context: DailyNutritionContext,
        onChunk: (String) -> Unit
    ): String {
        val prompt = buildString {
            appendLine("Current daily summary (anonymized local snapshot):")
            appendLine("Calories: ${context.caloriesConsumed.toInt()}/${context.calorieGoal} kcal | Protein: ${context.proteinGrams.toInt()}/${context.proteinGoal}g | Carbs: ${context.carbsGrams.toInt()}/${context.carbsGoal}g | Fat: ${context.fatGrams.toInt()}/${context.fatGoal}g | Fiber: ${context.fiberGrams.toInt()}/${context.fiberGoal}g | Density: ${context.averageDensityScore}/100")
            if (context.healthConnectBurnedKcal != null) {
                appendLine("Burned energy: ${context.healthConnectBurnedKcal.toInt()} kcal, Steps: ${context.healthConnectSteps ?: 0}")
            }
            appendLine("User question: $question")
        }

        return runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun downscaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxOf(width, height).toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
