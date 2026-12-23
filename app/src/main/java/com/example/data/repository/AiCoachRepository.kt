package com.example.data.repository

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.MorningHealthReport
import com.example.data.model.ParsedPrescriptionMedicine
import com.example.data.model.PrescriptionScanResult
import com.example.data.model.UserProfile
import com.example.util.ImageResizer
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiCoachRepository"
private const val AI_TIMEOUT_MS = 60_000L
private const val GROUNDED_CHAT_ATTEMPT_TIMEOUT_MS = 12_000L
private const val DIRECT_CHAT_ATTEMPT_TIMEOUT_MS = 15_000L
private const val LITE_CHAT_ATTEMPT_TIMEOUT_MS = 15_000L
private const val STRUCTURED_PRIMARY_TIMEOUT_MS = 28_000L
private const val STRUCTURED_FALLBACK_TIMEOUT_MS = 25_000L

data class ChatLatencyMetrics(
    val ttftMs: Long? = null,
    val totalMs: Long? = null
)

data class NutritionAnalysisResult(
    val foodName: String,
    val estimatedCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int = 4,
    val healthGrade: String = "A",
    val shouldIEatThis: String = "Yes, suitable for your rhythm",
    val personalizedVerdict: String = "Balanced combination of macronutrients.",
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val mindfulTip: String = "Chew slowly and stay hydrated.",
    val isServerError: Boolean = false,
    val errorMessage: String? = null,
    val itemizedBreakdown: List<String> = emptyList(),
    val confidenceLabel: String = "Medium Confidence",
    val portionUncertaintyNote: String = "Portion weights, added ghee/oil, and sauces are visual estimates — edit values below before saving if known.",
    val keyIngredients: List<String> = emptyList(),
    val micronutrientsSummary: String = ""
)

data class GeneratedMealSuggestion(
    val dayOfWeek: String,
    val mealType: String,
    val recipeName: String,
    val description: String,
    val calories: Int,
    val ingredients: String
)

data class GeneratedConditionMeal(
    val timeOfDay: String, // "Morning", "Afternoon", "Night"
    val mealTitle: String,
    val description: String,
    val calories: Int,
    val carbsGrams: Int,
    val proteinGrams: Int,
    val fatGrams: Int,
    val clinicalWhy: String
)

data class GroundingLink(
    val title: String,
    val uri: String,
    val domain: String = "",
    val isYoutube: Boolean = false
) {
    fun toMap(): Map<String, String> = mapOf(
        "title" to title,
        "uri" to uri,
        "domain" to domain,
        "isYoutube" to isYoutube.toString()
    )

    companion object {
        fun fromMap(map: Map<String, String>): GroundingLink? {
            val uri = map["uri"]?.trim().orEmpty()
            if (uri.isBlank()) return null
            return GroundingLink(
                title = map["title"]?.ifBlank { "Health Resource" } ?: "Health Resource",
                uri = uri,
                domain = map["domain"].orEmpty(),
                isYoutube = map["isYoutube"]?.toBooleanStrictOrNull() ?: false
            )
        }
    }
}

data class NutriChatStreamEvent(
    val textChunk: String = "",
    val groundingLinks: List<GroundingLink> = emptyList(),
    val searchSuggestionsHtml: String? = null,
    val stepStatus: String? = null,
    val isRejectedOutOfDomain: Boolean = false,
    val isError: Boolean = false,
    val errorMessage: String? = null,
    val latencyMetrics: ChatLatencyMetrics? = null
)

private data class IntentClassification(
    val isHealthOrNutrition: Boolean,
    val refinedClinicalPrompt: String,
    val searchTopic: String
)

@OptIn(PublicPreviewAPI::class)
interface NutriLiveHandle {
    suspend fun startAudioConversation(
        onTranscript: (userText: String, modelText: String) -> Unit,
        onGoAway: () -> Unit
    )
    fun stopAudioConversation()
    suspend fun close()
}

interface NutriAiTransport {
    suspend fun classifyIntentJson(prompt: String): String?
    fun streamGroundedChat(
        history: List<Pair<String, String>>,
        prompt: String,
        onRawLink: (GroundingLink) -> Unit,
        onSearchHtml: (String) -> Unit
    ): Flow<String>
    suspend fun fetchGroundingLinks(searchTopic: String): List<GroundingLink>
    suspend fun connectLiveVoice(
        userContextSummary: String,
        modelFactory: (String) -> Any
    ): NutriLiveHandle
}

class AiCoachRepository(
    private val customTransport: NutriAiTransport? = null
) {

    private val chatStreamMutex = Mutex()

    companion object {
        const val OUT_OF_DOMAIN_MESSAGE = "I can reply to messages only related to health and nutrition."
        const val AI_UNAVAILABLE_MESSAGE = "AI is temporarily unavailable. Please try again."
        const val AI_TIMEOUT_MESSAGE = "AI request timed out after 60 seconds. Please try again."
        private const val MODEL_FLASH = "gemini-3.8-flash"
        private const val MODEL_FAST_LITE = "gemini-3.5-flash-lite"
        private const val MODEL_LIVE = "gemini-2.5-flash-native-audio-preview-12-2025"
        private const val MODEL_LIVE_FALLBACK = "gemini-3.1-flash-live-preview"
    }

    private val foodAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "foodName" to Schema.string(description = "Exact identified dish or visible food items"),
                "estimatedCalories" to Schema.integer(description = "Estimated total calories in kcal"),
                "proteinGrams" to Schema.integer(description = "Protein in grams"),
                "carbsGrams" to Schema.integer(description = "Carbohydrates in grams"),
                "fatGrams" to Schema.integer(description = "Fat in grams"),
                "fiberGrams" to Schema.integer(description = "Dietary fiber in grams"),
                "healthGrade" to Schema.string(description = "Health grade letter A, B, C, or D"),
                "confidenceLabel" to Schema.string(description = "High Confidence | Medium Confidence | Low Confidence (visual estimate)"),
                "portionUncertaintyNote" to Schema.string(description = "Transparent note on portion weights, added oil, or sauces"),
                "keyIngredients" to Schema.array(
                    items = Schema.string(),
                    description = "Visible or primary ingredients in the dish"
                ),
                "micronutrientsSummary" to Schema.string(description = "Estimated key vitamins and minerals"),
                "shouldIEatThis" to Schema.string(description = "Concise suitability recommendation"),
                "personalizedVerdict" to Schema.string(description = "Itemized nutritional and clinical impact verdict"),
                "itemizedBreakdown" to Schema.array(
                    items = Schema.string(),
                    description = "Itemized breakdown with portion, kcal, and protein"
                ),
                "pros" to Schema.array(
                    items = Schema.string(),
                    description = "Key nutritional advantages"
                ),
                "cons" to Schema.array(
                    items = Schema.string(),
                    description = "Sodium, sugar, or portion watch-outs"
                ),
                "mindfulTip" to Schema.string(description = "Actionable eating tip or swap")
            )
        )
    }

    private val prescriptionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedHospitalOrClinic" to Schema.string(description = "Hospital or clinic name if visible"),
                "doctorOrDepartmentNotes" to Schema.string(description = "Doctor notes or diagnosis summary"),
                "clinicalSummary" to Schema.string(description = "Concise clinical summary of the regimen"),
                "medicines" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "medicineName" to Schema.string(),
                            "genericName" to Schema.string(),
                            "dosage" to Schema.string(),
                            "frequency" to Schema.string(),
                            "timingRelation" to Schema.string(),
                            "indication" to Schema.string(),
                            "warningsAndInteractions" to Schema.string(),
                            "prescribedDuration" to Schema.string()
                        )
                    ),
                    description = "Extracted prescription medications"
                )
            )
        )
    }

    private val dailyConditionMealPlanSchema by lazy {
        Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "timeOfDay" to Schema.enumeration(values = listOf("Morning", "Afternoon", "Night")),
                    "mealTitle" to Schema.string(),
                    "description" to Schema.string(),
                    "calories" to Schema.integer(),
                    "carbsGrams" to Schema.integer(),
                    "proteinGrams" to Schema.integer(),
                    "fatGrams" to Schema.integer(),
                    "clinicalWhy" to Schema.string()
                )
            ),
            description = "3-part Morning, Afternoon, and Night clinical meal plan"
        )
    }

    private val weeklyMealPlanSchema by lazy {
        Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "dayOfWeek" to Schema.string(),
                    "mealType" to Schema.string(),
                    "recipeName" to Schema.string(),
                    "description" to Schema.string(),
                    "calories" to Schema.integer(),
                    "ingredients" to Schema.string()
                )
            ),
            description = "7-day meal plan Monday through Sunday"
        )
    }

    private val chatSystemInstruction by lazy {
        content {
            text(
                "You are Nutri, a clinical health and nutrition AI coach inside Nourish AI. " +
                    "Give accurate, scannable, practical advice and never invent biometrics."
            )
        }
    }

    private val textChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            tools = listOf(Tool.googleSearch()),
            systemInstruction = chatSystemInstruction,
            requestOptions = RequestOptions(GROUNDED_CHAT_ATTEMPT_TIMEOUT_MS)
        )
    }

    private val textChatFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            systemInstruction = chatSystemInstruction,
            requestOptions = RequestOptions(DIRECT_CHAT_ATTEMPT_TIMEOUT_MS)
        )
    }

    private val textChatFastLiteModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            systemInstruction = chatSystemInstruction,
            requestOptions = RequestOptions(LITE_CHAT_ATTEMPT_TIMEOUT_MS)
        )
    }

    private val foodAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodAnalysisSchema
            },
            requestOptions = RequestOptions(STRUCTURED_PRIMARY_TIMEOUT_MS)
        )
    }

    private val foodAnalysisFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodAnalysisSchema
            },
            requestOptions = RequestOptions(STRUCTURED_FALLBACK_TIMEOUT_MS)
        )
    }

    private val prescriptionOcrModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = prescriptionSchema
            },
            requestOptions = RequestOptions(STRUCTURED_PRIMARY_TIMEOUT_MS)
        )
    }

    private val prescriptionOcrFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = prescriptionSchema
            },
            requestOptions = RequestOptions(STRUCTURED_FALLBACK_TIMEOUT_MS)
        )
    }

    private val doctorConsultModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            requestOptions = RequestOptions(STRUCTURED_PRIMARY_TIMEOUT_MS)
        )
    }

    private val doctorConsultFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            requestOptions = RequestOptions(STRUCTURED_FALLBACK_TIMEOUT_MS)
        )
    }

    private val dailyPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyConditionMealPlanSchema
            },
            requestOptions = RequestOptions(STRUCTURED_PRIMARY_TIMEOUT_MS)
        )
    }

    private val dailyPlanFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyConditionMealPlanSchema
            },
            requestOptions = RequestOptions(STRUCTURED_FALLBACK_TIMEOUT_MS)
        )
    }

    private val weeklyPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FLASH,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyMealPlanSchema
            },
            requestOptions = RequestOptions(STRUCTURED_PRIMARY_TIMEOUT_MS)
        )
    }

    private val weeklyPlanFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_FAST_LITE,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyMealPlanSchema
            },
            requestOptions = RequestOptions(STRUCTURED_FALLBACK_TIMEOUT_MS)
        )
    }

    /**
     * Multimodal Camera Photo / Image plate analyzer powered by Firebase AI Logic (Gemini 3.8 Flash).
     */
    suspend fun analyzeMealPhoto(
        bitmap: Bitmap,
        userHealthContext: String,
        userDescription: String = ""
    ): NutritionAnalysisResult {
        val downscaled = ImageResizer.downscaleBitmap(bitmap, maxDimension = 1024)
        val promptText = """
            Analyze this food plate image, identify visible food items and ingredients, and provide an itemized estimate of calories, protein, carbs, fat, fiber, and micronutrients.
            User's Health Context: $userHealthContext
            ${if (userDescription.isNotBlank()) "User Note / Food Description: $userDescription" else ""}
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    foodAnalysisModel.generateContent(
                        content {
                            image(downscaled)
                            text(promptText)
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "analyzeMealPhoto primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    foodAnalysisFallbackModel.generateContent(
                        content {
                            image(downscaled)
                            text(promptText)
                        }
                    )
                }
            }
            val jsonText = response.text
                ?: throw IllegalStateException("Model returned an empty response.")
            parseAnalysisJson(jsonText, defaultName = userDescription.ifBlank { "Identified Food Plate" })
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "analyzeMealPhoto timed out", e)
            nutritionErrorResult(
                foodName = userDescription.ifBlank { "Analysis Timed Out" },
                message = AI_TIMEOUT_MESSAGE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzeMealPhoto failed", e)
            nutritionErrorResult(
                foodName = userDescription.ifBlank { "Analysis Unavailable" },
                message = AI_UNAVAILABLE_MESSAGE
            )
        }
    }

    /**
     * Text-based plate analyzer powered by Firebase AI Logic (Gemini 3.8 Flash).
     */
    suspend fun analyzeFoodPlate(
        query: String,
        userHealthContext: String = "Balanced"
    ): NutritionAnalysisResult {
        val promptText = """
            Analyze this meal description and identify the components, itemized nutrition breakdown, ingredients, confidence, and micronutrients: "$query".
            User health context: $userHealthContext.
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    foodAnalysisModel.generateContent(promptText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "analyzeFoodPlate primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    foodAnalysisFallbackModel.generateContent(promptText)
                }
            }
            val jsonText = response.text
                ?: throw IllegalStateException("Model returned an empty response.")
            parseAnalysisJson(jsonText, defaultName = query)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "analyzeFoodPlate timed out", e)
            nutritionErrorResult(foodName = query, message = AI_TIMEOUT_MESSAGE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzeFoodPlate failed", e)
            nutritionErrorResult(foodName = query, message = AI_UNAVAILABLE_MESSAGE)
        }
    }

    private fun nutritionErrorResult(foodName: String, message: String): NutritionAnalysisResult =
        NutritionAnalysisResult(
            foodName = foodName,
            estimatedCalories = 0,
            proteinGrams = 0,
            carbsGrams = 0,
            fatGrams = 0,
            fiberGrams = 0,
            healthGrade = "--",
            shouldIEatThis = "Analysis Unavailable",
            personalizedVerdict = message,
            isServerError = true,
            errorMessage = message
        )

    private fun parseAnalysisJson(jsonText: String, defaultName: String): NutritionAnalysisResult {
        val json = JSONObject(jsonText.trim())
        val prosArray = json.optJSONArray("pros")
        val prosList = mutableListOf<String>()
        if (prosArray != null) {
            for (i in 0 until prosArray.length()) prosList.add(prosArray.getString(i))
        }

        val consArray = json.optJSONArray("cons")
        val consList = mutableListOf<String>()
        if (consArray != null) {
            for (i in 0 until consArray.length()) consList.add(consArray.getString(i))
        }

        val itemizedArray = json.optJSONArray("itemizedBreakdown")
        val itemizedList = mutableListOf<String>()
        if (itemizedArray != null) {
            for (i in 0 until itemizedArray.length()) itemizedList.add(itemizedArray.getString(i))
        }

        val ingredientsArray = json.optJSONArray("keyIngredients")
        val ingredientsList = mutableListOf<String>()
        if (ingredientsArray != null) {
            for (i in 0 until ingredientsArray.length()) {
                val item = ingredientsArray.optString(i).trim()
                if (item.isNotEmpty()) ingredientsList.add(item)
            }
        }

        return NutritionAnalysisResult(
            foodName = json.optString("foodName", defaultName),
            estimatedCalories = json.optInt("estimatedCalories", 400).coerceAtLeast(0),
            proteinGrams = json.optInt("proteinGrams", 18).coerceAtLeast(0),
            carbsGrams = json.optInt("carbsGrams", 45).coerceAtLeast(0),
            fatGrams = json.optInt("fatGrams", 14).coerceAtLeast(0),
            fiberGrams = json.optInt("fiberGrams", 5).coerceAtLeast(0),
            healthGrade = json.optString("healthGrade", "A"),
            shouldIEatThis = json.optString("shouldIEatThis", "Yes, good choice"),
            personalizedVerdict = json.optString(
                "personalizedVerdict",
                "Itemized nutritional breakdown evaluated against metabolic goals."
            ),
            pros = if (prosList.isNotEmpty()) prosList else listOf("Balanced macronutrient combination"),
            cons = if (consList.isNotEmpty()) consList else listOf("Verify portion weights and cooking oil"),
            mindfulTip = json.optString("mindfulTip", "Eat slowly and stay hydrated."),
            itemizedBreakdown = itemizedList,
            confidenceLabel = json.optString("confidenceLabel", "Medium Confidence"),
            portionUncertaintyNote = json.optString(
                "portionUncertaintyNote",
                "Visual weight, cooking oils, and sauces are estimated — edit calories or macros below if known."
            ),
            keyIngredients = ingredientsList,
            micronutrientsSummary = json.optString("micronutrientsSummary", "")
        )
    }

    /**
     * Hospital Prescription Sheet & Medicine Packaging OCR Scanner powered by Firebase AI Logic.
     */
    suspend fun analyzePrescriptionSheet(bitmap: Bitmap): PrescriptionScanResult {
        val downscaled = ImageResizer.downscaleBitmap(bitmap, maxDimension = 1024)
        val prompt = """
            You are an expert clinical pharmacist and medical OCR specialist.
            Examine this photo of a hospital prescription sheet, doctor's script, or medicine package.
            Perform precise OCR and pharmacological extraction:
            1. Hospital or clinic name (if visible).
            2. Any doctor notes or diagnosis.
            3. For EACH medicine listed: medicineName, genericName, dosage, frequency, timingRelation, indication, warningsAndInteractions, and prescribedDuration.
            4. A concise clinical summary of the treatment regimen.
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    prescriptionOcrModel.generateContent(
                        content {
                            image(downscaled)
                            text(prompt)
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "analyzePrescriptionSheet primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    prescriptionOcrFallbackModel.generateContent(
                        content {
                            image(downscaled)
                            text(prompt)
                        }
                    )
                }
            }
            val jsonText = response.text
                ?: throw IllegalStateException("Prescription OCR returned an empty response.")
            val root = JSONObject(jsonText.trim())
            val medArray = root.optJSONArray("medicines") ?: JSONArray()
            val medsList = mutableListOf<ParsedPrescriptionMedicine>()

            for (i in 0 until medArray.length()) {
                val m = medArray.getJSONObject(i)
                medsList.add(
                    ParsedPrescriptionMedicine(
                        medicineName = m.optString("medicineName", "Prescribed Medication"),
                        genericName = m.optString("genericName", "Active Molecule"),
                        dosage = m.optString("dosage", "As directed"),
                        frequency = m.optString("frequency", "Daily"),
                        timingRelation = m.optString("timingRelation", "After meals"),
                        indication = m.optString("indication", "Therapeutic treatment"),
                        warningsAndInteractions = m.optString("warningsAndInteractions", "Take with water as prescribed."),
                        prescribedDuration = m.optString("prescribedDuration", "Ongoing")
                    )
                )
            }

            PrescriptionScanResult(
                detectedHospitalOrClinic = root.optString("detectedHospitalOrClinic", "Clinical Prescription"),
                doctorOrDepartmentNotes = root.optString("doctorOrDepartmentNotes", "Prescription analyzed successfully."),
                clinicalSummary = root.optString(
                    "clinicalSummary",
                    "Please review the extracted medicines and tap '+ Add' to synchronize your schedule."
                ),
                medicines = medsList
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Prescription scan timed out", e)
            PrescriptionScanResult(
                detectedHospitalOrClinic = "Scan Timed Out",
                doctorOrDepartmentNotes = AI_TIMEOUT_MESSAGE,
                clinicalSummary = AI_TIMEOUT_MESSAGE,
                medicines = emptyList()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prescription scan failed", e)
            PrescriptionScanResult(
                detectedHospitalOrClinic = "Scan Unavailable",
                doctorOrDepartmentNotes = AI_UNAVAILABLE_MESSAGE,
                clinicalSummary = AI_UNAVAILABLE_MESSAGE,
                medicines = emptyList()
            )
        }
    }

    /**
     * Clinical Doctor Consultation powered by Firebase AI Logic.
     */
    suspend fun consultDoctorAI(
        symptoms: String,
        age: String,
        sugar: String,
        bp: String,
        currentMeds: String
    ): String {
        val prompt = """
            You are a clinical physician and pharmacological specialist AI.
            The user is seeking medical evaluation and contemporary pharmacological insights:
            - Patient Age: ${age.ifBlank { "Not specified" }}
            - Chief Symptoms: $symptoms
            - Fasting Blood Sugar: ${sugar.ifBlank { "Not provided" }}
            - Blood Pressure: ${bp.ifBlank { "Not provided" }}
            - Current Medications: ${currentMeds.ifBlank { "None reported" }}

            Provide a comprehensive, evidence-based clinical briefing:
            1. Differential Overview: What potential underlying issues or disorders could explain these symptoms?
            2. Pharmacological & Medication Guidance: What first-line, up-to-date medications are standard of care for these symptoms (mentioning generic names, mechanisms, and common dosages)?
            3. Food & Drug Interactions: Are there key dietary dos/don'ts with these types of medicines (e.g. potassium, sodium, grapefruit, timing with meals)?
            4. Red Flag Emergency Warnings: When should the user immediately visit the ER?
            5. Recommended Doctor Questions: What exact tests should the patient request at their physician consultation?

            Keep the tone deeply informative, empathetic, structured with clear headers, and include a clear clinical disclaimer.
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    doctorConsultModel.generateContent(prompt)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "Doctor AI primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    doctorConsultFallbackModel.generateContent(prompt)
                }
            }
            response.text?.takeIf { it.isNotBlank() } ?: AI_UNAVAILABLE_MESSAGE
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Doctor AI consultation timed out", e)
            AI_TIMEOUT_MESSAGE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Doctor AI consultation failed", e)
            AI_UNAVAILABLE_MESSAGE
        }
    }

    /**
     * Automatically generates a Condition-Specific Daily Diet Plan (Morning, Afternoon, Night)
     * powered by Firebase AI Logic structured JSON output.
     */
    suspend fun generateDailyConditionMealPlan(
        report: MorningHealthReport,
        userProfile: UserProfile?
    ): List<GeneratedConditionMeal> {
        val prompt = """
            You are a senior clinical dietitian specializing in diabetes (blood glucose) and hypertension (blood pressure) nutrition.
            Create an exact, personalized 3-part daily meal plan for today based on the patient's morning report:
            - Fasting Blood Sugar: ${report.fastingBloodSugar?.let { "$it mg/dL" } ?: "Not logged (assume borderline ~120 mg/dL)"}
            - Morning Blood Pressure: ${if (report.systolicBp != null && report.diastolicBp != null) "${report.systolicBp}/${report.diastolicBp} mmHg" else "Not logged (assume 125/82 mmHg)"}
            - Patient Symptoms: ${report.primarySymptoms.ifBlank { "None noted" }}
            - Lab Report Notes: ${report.labReportNotes.ifBlank { "None" }}
            - Known Disorders: ${report.chronicDisorders.joinToString().ifBlank { "General metabolic health" }}
            - Dietary Preference: ${userProfile?.dietaryPreference ?: "Vegetarian or balanced"}

            Provide exactly 3 meals for "Morning", "Afternoon", and "Night".
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    dailyPlanModel.generateContent(prompt)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "Condition meal plan primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    dailyPlanFallbackModel.generateContent(prompt)
                }
            }
            val rawJson = response.text ?: return emptyList()
            val jsonArray = JSONArray(rawJson.trim())
            val list = mutableListOf<GeneratedConditionMeal>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    GeneratedConditionMeal(
                        timeOfDay = obj.optString("timeOfDay", "Morning"),
                        mealTitle = obj.optString("mealTitle", "Nourish Morning Plate"),
                        description = obj.optString("description", "Wholesome morning nutrition."),
                        calories = obj.optInt("calories", 400),
                        carbsGrams = obj.optInt("carbsGrams", 35),
                        proteinGrams = obj.optInt("proteinGrams", 18),
                        fatGrams = obj.optInt("fatGrams", 12),
                        clinicalWhy = obj.optString("clinicalWhy", "Stabilizes morning blood sugar levels.")
                    )
                )
            }
            list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Condition meal plan generation failed", e)
            emptyList()
        }
    }

    /**
     * Creates a Gemini 3.8 Live API model configured for real-time audio voice conversations
     * with live input/output transcription and health/nutrition system instructions.
     */
    @OptIn(PublicPreviewAPI::class)
    fun createNutriLiveModel(userContextSummary: String): LiveGenerativeModel {
        val voiceSystemInstruction = content {
            text(
                """
                You are Nutri, a warm, empathetic, real-time voice health and nutrition coach inside Nourish AI.
                Only answer questions related to health, nutrition, food, calories, carbohydrates, diet, fitness, wellness, hospitals, doctors, symptoms, or medications.
                If the user asks something completely unrelated to health or nutrition, politely say:
                "I can reply to messages only related to health and nutrition."
                Keep spoken responses natural, concise (2-4 clear sentences), encouraging, and clinically accurate.
                User Context: $userContextSummary
                """.trimIndent()
            )
        }
        return Firebase.ai.liveModel(
            modelName = MODEL_LIVE,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
                speechConfig = SpeechConfig(Voice("Aoede"))
            },
            tools = listOf(Tool.googleSearch()),
            systemInstruction = voiceSystemInstruction
        )
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun connectNutriLiveVoice(userContextSummary: String): NutriLiveHandle {
        customTransport?.let { transport ->
            return transport.connectLiveVoice(userContextSummary) { ctx ->
                createNutriLiveModel(ctx)
            }
        }

        val liveModel = createNutriLiveModel(userContextSummary)
        val session = try {
            withTimeout(25_000L) {
                liveModel.connect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            Log.w(TAG, "Primary Live model ($MODEL_LIVE) connect failed; trying preview fallback", primaryErr)
            val fallbackModel = Firebase.ai.liveModel(
                modelName = MODEL_LIVE_FALLBACK,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    inputAudioTranscription = AudioTranscriptionConfig()
                    outputAudioTranscription = AudioTranscriptionConfig()
                    speechConfig = SpeechConfig(Voice("Aoede"))
                },
                tools = listOf(Tool.googleSearch()),
                systemInstruction = content {
                    text("You are Nutri, a concise real-time health and nutrition voice coach. User context: $userContextSummary")
                }
            )
            withTimeout(25_000L) {
                fallbackModel.connect()
            }
        }
        val sessionClosedDeferred = CompletableDeferred<Unit>()

        return object : NutriLiveHandle {
            @SuppressLint("MissingPermission")
            override suspend fun startAudioConversation(
                onTranscript: (userText: String, modelText: String) -> Unit,
                onGoAway: () -> Unit
            ) {
                try {
                    session.startAudioConversation(
                        functionCallHandler = null,
                        transcriptHandler = { inputTranscript, outputTranscript ->
                            val inText = inputTranscript?.text.orEmpty()
                            val outText = outputTranscript?.text.orEmpty()
                            if (inText.isNotBlank() || outText.isNotBlank()) {
                                onTranscript(inText, outText)
                            }
                        },
                        goAwayHandler = { _ ->
                            onGoAway()
                            sessionClosedDeferred.complete(Unit)
                        },
                        enableInterruptions = true
                    )
                    sessionClosedDeferred.await()
                } finally {
                    sessionClosedDeferred.complete(Unit)
                }
            }

            override fun stopAudioConversation() {
                runCatching { session.stopAudioConversation() }
                sessionClosedDeferred.complete(Unit)
            }

            override suspend fun close() {
                runCatching { session.stopAudioConversation() }
                runCatching { session.close() }
                sessionClosedDeferred.complete(Unit)
            }
        }
    }

    internal fun sanitizeHistoryPairs(
        history: List<Pair<String, String>>,
        maxItems: Int = 6
    ): List<Pair<String, String>> {
        if (history.isEmpty() || maxItems <= 0) return emptyList()
        val alternating = mutableListOf<Pair<String, String>>()
        for ((rawRole, rawText) in history) {
            val cleanText = rawText.trim().take(1600)
            if (cleanText.isEmpty()) continue
            val role = if (rawRole == "user") "user" else "model"
            if (alternating.isEmpty()) {
                if (role == "user") {
                    alternating.add(role to cleanText)
                }
            } else {
                val last = alternating.last()
                if (last.first == role) {
                    alternating[alternating.lastIndex] = if (role == "user") {
                        // Replace orphaned prior failed user turn with latest user turn
                        role to cleanText
                    } else {
                        role to "${last.second}\n$cleanText".take(1600)
                    }
                } else {
                    alternating.add(role to cleanText)
                }
            }
        }
        if (alternating.lastOrNull()?.first == "user") {
            alternating.removeAt(alternating.lastIndex)
        }
        var bounded = alternating.takeLast(maxItems).toMutableList()
        while (bounded.isNotEmpty() && bounded.first().first != "user") {
            bounded.removeAt(0)
        }
        if (bounded.lastOrNull()?.first == "user") {
            bounded.removeAt(bounded.lastIndex)
        }
        return bounded
    }

    internal fun toSafeUserErrorMessage(throwable: Throwable?, allTimedOut: Boolean): String {
        if (allTimedOut) return AI_TIMEOUT_MESSAGE
        val raw = throwable?.localizedMessage?.trim().orEmpty()
        if (raw.isBlank()) return AI_UNAVAILABLE_MESSAGE
        val sanitized = raw
            .replace(Regex("api[_\\s-]?key", RegexOption.IGNORE_CASE), "app verification")
            .replace(Regex("\\b(gemini|vertex|firebase|generativelanguage|google\\s*ai|ai\\s*logic|vapi|openai)\\b", RegexOption.IGNORE_CASE), "Nutri AI")
            .replace(Regex("\\bsdk\\b", RegexOption.IGNORE_CASE), "service")
            .replace(Regex("\\bsettings\\b", RegexOption.IGNORE_CASE), "configuration")
        return when {
            sanitized.contains("Unable to resolve host", ignoreCase = true) ||
                sanitized.contains("Failed to connect", ignoreCase = true) ||
                sanitized.contains("network", ignoreCase = true) ->
                "Unable to reach Nutri AI. Check your internet connection and retry."
            sanitized.contains("429") || sanitized.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                sanitized.contains("quota", ignoreCase = true) ->
                "Nutri AI quota limit reached (429). Please wait a few seconds and retry."
            sanitized.contains("404") || sanitized.contains("NOT_FOUND", ignoreCase = true) ->
                "Nutri AI service is momentarily unavailable. Please retry in a moment."
            sanitized.contains("403") || sanitized.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Nutri AI verification failed (403). Please relaunch the app cleanly and retry."
            else -> AI_UNAVAILABLE_MESSAGE
        }
    }

    /**
     * Streaming Nutri AI Chatbot Flow powered exclusively by Firebase AI Logic (`Firebase.ai`).
     * - Prevents concurrent duplicate streams with chatStreamMutex.
     * - Validates health/nutrition domain before sending to Gemini.
     * - Uses strict alternating conversation history + 3-tier resilient execution:
     *   1) Grounded Gemini 3.8 Flash (`Tool.googleSearch()`),
     *   2) Direct Gemini 3.8 Flash stream (when grounded search stalls/times out),
     *   3) Unary Gemini 3.5 Flash-Lite (`sendMessage`) backup so stalled SSE/search never blocks chat for 60s.
     * - Emits honest error states on failures; never synthesizes canned answers or requests API keys.
     */
    fun streamNutriChatWithGrounding(
        history: List<Pair<String, String>>,
        userMessage: String,
        userContextSummary: String
    ): Flow<NutriChatStreamEvent> = flow {
        val trimmedMessage = userMessage.trim()

        if (!chatStreamMutex.tryLock()) {
            emit(
                NutriChatStreamEvent(
                    isError = true,
                    errorMessage = "Nutri is already answering your previous message. Please wait a moment."
                )
            )
            return@flow
        }

        val requestStartMs = System.currentTimeMillis()
        var ttftMs: Long? = null

        try {
            val boundedHistory = sanitizeHistoryPairs(history, maxItems = 6)

            val intent = if (customTransport != null) {
                classifyHealthNutritionIntentWithTransport(trimmedMessage, boundedHistory)
            } else {
                val inDomain = classifyDomainLocally(trimmedMessage, boundedHistory)
                IntentClassification(
                    isHealthOrNutrition = inDomain,
                    refinedClinicalPrompt = trimmedMessage,
                    searchTopic = if (inDomain) "$trimmedMessage nutrition health" else ""
                )
            }

            if (!intent.isHealthOrNutrition) {
                emit(
                    NutriChatStreamEvent(
                        textChunk = OUT_OF_DOMAIN_MESSAGE,
                        isRejectedOutOfDomain = true,
                        latencyMetrics = ChatLatencyMetrics(
                            ttftMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L),
                            totalMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L)
                        )
                    )
                )
                return@flow
            }

            emit(NutriChatStreamEvent(stepStatus = "Streaming Nutri AI response..."))

            val enrichedPrompt = buildString {
                append("User Message: \"$trimmedMessage\"\n")
                if (intent.refinedClinicalPrompt.isNotBlank() && intent.refinedClinicalPrompt != trimmedMessage) {
                    append("Clarified Health Need: ${intent.refinedClinicalPrompt}\n")
                }
                append("User Health Profile: $userContextSummary\n")
                append("Respond clearly, concisely, and accurately with evidence-based health/nutrition guidance. Do not invent sensor or lab data not supplied by the user.")
            }

            var hasVisibleText = false
            val rawLinks = mutableListOf<GroundingLink>()
            var renderedSearchHtml: String? = null
            var failureMessage: String? = null

            if (customTransport != null) {
                try {
                    val transportBuffer = StringBuilder()
                    customTransport.streamGroundedChat(
                        history = boundedHistory,
                        prompt = enrichedPrompt,
                        onRawLink = { rawLinks.add(it) },
                        onSearchHtml = { renderedSearchHtml = it }
                    ).collect { text ->
                        if (text.isNotEmpty()) {
                            val wasBlankBefore = transportBuffer.isBlank()
                            transportBuffer.append(text)
                            if (!wasBlankBefore || transportBuffer.isNotBlank()) {
                                hasVisibleText = true
                                if (ttftMs == null) {
                                    ttftMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L)
                                }
                                val chunkToEmit = if (wasBlankBefore) transportBuffer.toString().trimStart() else text
                                if (chunkToEmit.isNotEmpty()) {
                                    emit(
                                        NutriChatStreamEvent(
                                            textChunk = chunkToEmit,
                                            latencyMetrics = ChatLatencyMetrics(ttftMs = ttftMs)
                                        )
                                    )
                                }
                            }
                        }
                    }
                    if (!hasVisibleText) {
                        failureMessage = AI_UNAVAILABLE_MESSAGE
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.e(TAG, "Transport chat stream failed", t)
                    failureMessage = toSafeUserErrorMessage(t, allTimedOut = false)
                }
            } else {
                val chatHistory = boundedHistory.map { (role, msg) ->
                    content(role = role) {
                        text(msg)
                    }
                }

                data class ChatAttempt(
                    val name: String,
                    val model: com.google.firebase.ai.GenerativeModel,
                    val timeoutMs: Long,
                    val useUnary: Boolean,
                    val statusBanner: String?
                )

                val attempts = listOf(
                    ChatAttempt(
                        name = "grounded-3.8-flash",
                        model = textChatModel,
                        timeoutMs = GROUNDED_CHAT_ATTEMPT_TIMEOUT_MS,
                        useUnary = false,
                        statusBanner = null
                    ),
                    ChatAttempt(
                        name = "direct-3.8-flash",
                        model = textChatFallbackModel,
                        timeoutMs = DIRECT_CHAT_ATTEMPT_TIMEOUT_MS,
                        useUnary = false,
                        statusBanner = "Switching to direct Nutri AI..."
                    ),
                    ChatAttempt(
                        name = "unary-3.5-flash-lite",
                        model = textChatFastLiteModel,
                        timeoutMs = LITE_CHAT_ATTEMPT_TIMEOUT_MS,
                        useUnary = true,
                        statusBanner = "Connecting fast Nutri backup..."
                    )
                )

                var timeoutCount = 0
                var lastThrowable: Throwable? = null

                for ((index, attempt) in attempts.withIndex()) {
                    if (hasVisibleText) break
                    if (index > 0 && !attempt.statusBanner.isNullOrBlank()) {
                        emit(NutriChatStreamEvent(stepStatus = attempt.statusBanner))
                    }
                    try {
                        withTimeout(attempt.timeoutMs) {
                            val chat = attempt.model.startChat(history = chatHistory)
                            if (attempt.useUnary) {
                                val response = chat.sendMessage(enrichedPrompt)
                                val reply = response.text?.trimStart().orEmpty()
                                if (reply.isNotBlank()) {
                                    hasVisibleText = true
                                    if (ttftMs == null) {
                                        ttftMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L)
                                    }
                                    emit(
                                        NutriChatStreamEvent(
                                            textChunk = reply,
                                            latencyMetrics = ChatLatencyMetrics(ttftMs = ttftMs)
                                        )
                                    )
                                }
                            } else {
                                chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                                    val delta = chunk.text.orEmpty()
                                    if (delta.isNotEmpty() && (hasVisibleText || delta.isNotBlank())) {
                                        val emitText = if (!hasVisibleText) delta.trimStart() else delta
                                        if (emitText.isNotEmpty()) {
                                            hasVisibleText = true
                                            if (ttftMs == null) {
                                                ttftMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L)
                                            }
                                            emit(
                                                NutriChatStreamEvent(
                                                    textChunk = emitText,
                                                    latencyMetrics = ChatLatencyMetrics(ttftMs = ttftMs)
                                                )
                                            )
                                        }
                                    }
                                    val grounding = chunk.candidates.firstOrNull()?.groundingMetadata
                                    grounding?.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }?.let {
                                        renderedSearchHtml = it
                                    }
                                    grounding?.groundingChunks?.forEach { gChunk ->
                                        gChunk.web?.let { web ->
                                            val uri = web.uri
                                            if (!uri.isNullOrBlank()) {
                                                val title = web.title?.ifBlank { "Health Source" } ?: "Health Source"
                                                val domain = web.domain.orEmpty()
                                                rawLinks.add(
                                                    GroundingLink(
                                                        title = title,
                                                        uri = uri,
                                                        domain = domain,
                                                        isYoutube = isYouTubeLink(uri, domain, title)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (hasVisibleText) {
                            failureMessage = null
                        }
                    } catch (e: TimeoutCancellationException) {
                        timeoutCount++
                        lastThrowable = e
                        Log.w(TAG, "Chat attempt ${attempt.name} timed out after ${attempt.timeoutMs}ms; trying next fallback", e)
                        // Continue to next tier rather than aborting on first timeout
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastThrowable = e
                        Log.w(TAG, "Chat attempt ${attempt.name} failed: ${e.message}; trying next fallback", e)
                    }
                }

                if (!hasVisibleText) {
                    failureMessage = toSafeUserErrorMessage(
                        throwable = lastThrowable,
                        allTimedOut = timeoutCount == attempts.size
                    )
                }
            }

            val totalMs = (System.currentTimeMillis() - requestStartMs).coerceAtLeast(1L)

            if (!hasVisibleText || failureMessage != null) {
                emit(
                    NutriChatStreamEvent(
                        isError = true,
                        errorMessage = failureMessage ?: AI_UNAVAILABLE_MESSAGE,
                        latencyMetrics = ChatLatencyMetrics(ttftMs = ttftMs, totalMs = totalMs)
                    )
                )
                return@flow
            }

            val finalLinks = filterHealthAndYoutubeLinks(rawLinks)
            emit(
                NutriChatStreamEvent(
                    groundingLinks = finalLinks,
                    searchSuggestionsHtml = renderedSearchHtml,
                    latencyMetrics = ChatLatencyMetrics(ttftMs = ttftMs, totalMs = totalMs)
                )
            )
        } finally {
            if (chatStreamMutex.isLocked) {
                chatStreamMutex.unlock()
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Backward-compatible text-only stream wrapper.
     */
    fun streamNutriChat(
        history: List<Pair<String, String>>,
        userMessage: String,
        userContextSummary: String
    ): Flow<String> = flow {
        streamNutriChatWithGrounding(history, userMessage, userContextSummary).collect { event ->
            if (event.textChunk.isNotEmpty()) {
                emit(event.textChunk)
            }
        }
    }

    private suspend fun classifyHealthNutritionIntentWithTransport(
        userMessage: String,
        history: List<Pair<String, String>>
    ): IntentClassification {
        val recentContext = history.takeLast(4).joinToString("\n") { (r, t) -> "$r: ${t.take(140)}" }
        val classifierPrompt = """
            Analyze this user message for Nourish AI (a health, nutrition, food, and medical/hospital assistant).
            Recent chat context:
            $recentContext

            Current user message: "$userMessage"

            Respond strictly in JSON with keys: isHealthOrNutrition, refinedClinicalPrompt, searchTopic.
        """.trimIndent()

        val transport = customTransport
        if (transport != null) {
            try {
                val jsonText = transport.classifyIntentJson(classifierPrompt).orEmpty()
                if (jsonText.isNotBlank()) {
                    val obj = JSONObject(jsonText.trim())
                    return IntentClassification(
                        isHealthOrNutrition = obj.optBoolean("isHealthOrNutrition", true),
                        refinedClinicalPrompt = obj.optString("refinedClinicalPrompt", userMessage),
                        searchTopic = obj.optString("searchTopic", userMessage)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Custom transport intent classifier fallback: ${e.message}")
            }
        }

        val inDomain = classifyDomainLocally(userMessage, history)
        return IntentClassification(
            isHealthOrNutrition = inDomain,
            refinedClinicalPrompt = userMessage,
            searchTopic = if (inDomain) "$userMessage nutrition health" else ""
        )
    }

    internal fun classifyDomainLocally(userMessage: String, history: List<Pair<String, String>>): Boolean {
        val q = userMessage.lowercase().trim()
        val shortGreetingsAndAcks = setOf(
            "hi", "hello", "hey", "good morning", "good afternoon", "good evening",
            "ok", "okay", "yop", "yo", "yep", "yeah", "cool", "sure", "got it",
            "thanks", "thank you", "k", "alright", "who are you", "help"
        )
        if (q in shortGreetingsAndAcks) return true

        val domainKeywords = listOf(
            "health", "nutrit", "diet", "food", "eat", "meal", "breakfast", "lunch", "dinner", "snack",
            "calorie", "kcal", "carb", "carbohydrate", "macro", "micro", "protein", "fat", "fiber", "fibre",
            "sugar", "glucose", "insulin", "diabet", "glycemic", "blood pressure", "bp", "hypertens",
            "cholesterol", "triglyceride", "sodium", "salt", "potassium", "vitamin", "mineral", "iron",
            "hemoglobin", "anemia", "calcium", "magnesium", "omega", "zinc", "water", "hydrat", "electrolyte",
            "hospital", "clinic", "doctor", "physician", "nurse", "medic", "medicine", "medication", "tablet",
            "pill", "capsule", "prescription", "dose", "dosage", "pharmacy", "drug", "symptom", "pain", "fever",
            "headache", "migraine", "fatigue", "tired", "energy", "dizziness", "nausea", "cramp", "cough",
            "cold", "infection", "heart", "cardio", "kidney", "renal", "liver", "thyroid", "pcos", "pcod", "gout",
            "uric", "gut", "digestion", "stomach", "belly", "reflux", "gerd", "acidity", "bloat", "constipat",
            "weight", "bmi", "fat loss", "gain", "lose", "burn", "hungry", "appetite", "craving", "muscle",
            "workout", "exercise", "walk", "step", "sleep", "rest", "yoga", "fasting", "intermittent", "detox",
            "keto", "vegan", "vegetarian", "supplement", "whey", "creatine", "probiotic",
            "recipe", "cook", "ingredient", "fruit", "vegetable", "salad", "oats", "millet", "ragi", "jowar", "bajra",
            "dosa", "idli", "poha", "upma", "khichdi", "roti", "chapati", "paratha", "naan", "biryani", "curry",
            "samosa", "rajma", "chole", "besan", "rice", "dal", "lentil", "chickpea", "bean", "egg", "chicken",
            "fish", "salmon", "tofu", "paneer", "curd", "dahi", "buttermilk", "chaas", "milk", "yogurt",
            "tea", "coffee", "matcha", "smoothie", "juice", "soup", "banana", "apple", "mango", "orange",
            "grape", "watermelon", "papaya", "guava", "pomegranate", "berry", "berries", "avocado", "spinach",
            "broccoli", "almond", "walnut", "chia", "flax", "quinoa", "bread", "butter", "cheese", "ghee",
            "pasta", "pizza", "burger", "noodle", "maggi", "seed", "nut", "lab", "test", "hba1c", "ecg",
            "scan", "plate", "wellness", "immune", "immunity", "inflammat", "joint", "arthritis", "metabol",
            "stress", "anxiety", "anxious", "allergy", "skin", "hair", "acne", "pregnant", "period", "menstrua",
            "emergency", "morning", "evening"
        )
        if (domainKeywords.any { q.contains(it) }) return true

        val clearlyOffTopicTokens = listOf(
            "capital of", "country", "president", "prime minister", "movie", "actor", "cricket",
            "football", "soccer", "coding", "python", "javascript", "kotlin", "algorithm", "bitcoin",
            "stock market", "weather", "planet", "galaxy", "history of", "geography"
        )
        if (clearlyOffTopicTokens.any { q.contains(it) }) return false

        val followUpHints = listOf("how much", "how many", "is it safe", "what about", "why", "benefit", "side effect", "example", "recipe", "more", "should i")
        if (history.isNotEmpty() && followUpHints.any { q.contains(it) }) return true

        return false
    }

    private fun isYouTubeLink(uri: String, domain: String, title: String): Boolean {
        val combined = "$uri $domain $title".lowercase()
        return combined.contains("youtube.com") ||
            combined.contains("youtu.be") ||
            combined.contains("youtube")
    }

    private fun isHealthWebsiteLink(uri: String, domain: String, title: String): Boolean {
        val combined = "$uri $domain $title".lowercase()
        val blockedSocialOrCommercial = listOf(
            "facebook.com", "instagram.com", "tiktok.com", "twitter.com", "x.com",
            "pinterest.com", "reddit.com", "amazon.", "ebay.", "walmart.", "flipkart.",
            "imdb.com", "netflix.com", "steampowered.com", "espn.com"
        )
        if (blockedSocialOrCommercial.any { combined.contains(it) }) return false

        val trustedHealthTokens = listOf(
            "nih.gov", "ncbi.nlm.nih.gov", "pubmed", "who.int", "cdc.gov", "mayoclinic",
            "clevelandclinic", "healthline", "webmd", "medicalnewstoday", "nhs.uk", "harvard.edu",
            "hopkinsmedicine", "heart.org", "diabetes.org", "kidney.org", "eatright.org",
            "usda.gov", "fda.gov", "medlineplus", "verywellhealth", "verywellfit", "everydayhealth",
            "nutrition.org", "nutritionfacts", "eatingwell", "health.com", "icmr.gov",
            "apollohospitals", "fortishealthcare", "practo", "1mg", "pharmeasy", "netmeds",
            "bmj.com", "thelancet", "nejm.org", "jamanetwork", "sciencedirect", "springer",
            ".gov", ".edu", "health", "medic", "clinic", "hospital", "nutrit", "diet",
            "wellness", "food", "calorie", "doctor", "pharma", "fitness", "care"
        )
        return trustedHealthTokens.any { combined.contains(it) }
    }

    internal fun filterHealthAndYoutubeLinks(links: List<GroundingLink>): List<GroundingLink> {
        val seenUris = HashSet<String>()
        val seenTitles = HashSet<String>()
        val result = mutableListOf<GroundingLink>()
        for (link in links) {
            val yt = isYouTubeLink(link.uri, link.domain, link.title)
            val health = isHealthWebsiteLink(link.uri, link.domain, link.title)
            if (yt || health) {
                val normalizedTitle = link.title.lowercase().trim()
                if (seenUris.add(link.uri) && seenTitles.add(normalizedTitle)) {
                    result.add(link.copy(isYoutube = yt))
                }
            }
            if (result.size >= 6) break
        }
        return result
    }

    /**
     * Generates a 7-day personalized meal plan powered by Firebase AI Logic structured JSON output.
     */
    suspend fun generateWeeklyMealPlan(
        goal: String,
        diet: String,
        allergies: String
    ): List<GeneratedMealSuggestion> {
        val prompt = """
            Create a flexible 7-day meal plan for Nourish AI based on:
            Goal: $goal
            Dietary preference: $diet
            Allergies / Restrictions: ${allergies.ifBlank { "None" }}

            Provide 1 key meal per day (Monday to Sunday) that is balanced, easy to prepare, and nourishing.
        """.trimIndent()

        return try {
            val response = try {
                withTimeout(STRUCTURED_PRIMARY_TIMEOUT_MS) {
                    weeklyPlanModel.generateContent(prompt)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (primaryErr: Exception) {
                Log.w(TAG, "Weekly meal plan primary failed, trying fast lite fallback", primaryErr)
                withTimeout(STRUCTURED_FALLBACK_TIMEOUT_MS) {
                    weeklyPlanFallbackModel.generateContent(prompt)
                }
            }
            val rawJson = response.text ?: return emptyList()
            val jsonArray = JSONArray(rawJson.trim())
            val list = mutableListOf<GeneratedMealSuggestion>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    GeneratedMealSuggestion(
                        dayOfWeek = obj.optString("dayOfWeek", "Monday"),
                        mealType = obj.optString("mealType", "Lunch"),
                        recipeName = obj.optString("recipeName", "Nourish Bowl"),
                        description = obj.optString("description", "A vibrant balanced meal."),
                        calories = obj.optInt("calories", 480),
                        ingredients = obj.optString("ingredients", "Grains, Greens, Protein")
                    )
                )
            }
            list
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Meal plan generation failed", e)
            emptyList()
        }
    }
}
