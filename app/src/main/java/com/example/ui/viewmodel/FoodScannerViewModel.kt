package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MealItem
import com.example.data.model.ScannedPlate
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.data.repository.NutritionAnalysisResult
import com.example.util.ImageResizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

private const val TAG = "FoodScannerViewModel"
private const val MIN_IMAGE_DIM_PX = 64
private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024 // 4 MB

sealed interface FoodScannerUiState {
    object Idle : FoodScannerUiState
    object Analyzing : FoodScannerUiState
    data class Success(val result: NutritionAnalysisResult) : FoodScannerUiState
    data class Error(val message: String) : FoodScannerUiState
}

class FoodScannerViewModel(
    private val aiRepository: AiCoachRepository,
    private val repository: NourishRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<FoodScannerUiState>(FoodScannerUiState.Idle)
    val uiState: StateFlow<FoodScannerUiState> = _uiState.asStateFlow()

    private val _loggedSuccess = MutableStateFlow(false)
    val loggedSuccess: StateFlow<Boolean> = _loggedSuccess.asStateFlow()

    companion object {
        fun validatePlateBitmap(bitmap: Bitmap): String? {
            if (bitmap.isRecycled) return "Captured image is unavailable. Please retake the photo."
            if (bitmap.width < MIN_IMAGE_DIM_PX || bitmap.height < MIN_IMAGE_DIM_PX) {
                return "Image resolution is too small (${bitmap.width}x${bitmap.height}). Capture a clearer photo at least 64x64."
            }
            val scaled = ImageResizer.downscaleBitmap(bitmap, 1024)
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val sizeBytes = stream.size()
            if (sizeBytes <= 0) return "Captured image could not be encoded."
            if (sizeBytes > MAX_IMAGE_BYTES) {
                return "Compressed photo exceeds 4 MB (${sizeBytes / 1024} KB). Choose a smaller image."
            }
            return null
        }
    }

    fun analyzePlatePhoto(
        bitmap: Bitmap,
        healthContext: String,
        userNote: String = ""
    ) {
        viewModelScope.launch {
            val validationError = validatePlateBitmap(bitmap)
            if (validationError != null) {
                _uiState.value = FoodScannerUiState.Error(validationError)
                return@launch
            }
            _uiState.value = FoodScannerUiState.Analyzing
            _loggedSuccess.value = false
            try {
                val result = aiRepository.analyzeMealPhoto(
                    bitmap = bitmap,
                    userHealthContext = healthContext,
                    userDescription = userNote
                )
                if (result.isServerError) {
                    _uiState.value = FoodScannerUiState.Error(
                        result.errorMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                    )
                } else {
                    _uiState.value = FoodScannerUiState.Success(result)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Plate photo analysis failed", t)
                _uiState.value = FoodScannerUiState.Error(t.localizedMessage ?: "Failed to analyze photo")
            }
        }
    }

    fun analyzePlateText(
        query: String,
        healthContext: String
    ) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.value = FoodScannerUiState.Analyzing
            _loggedSuccess.value = false
            try {
                val result = aiRepository.analyzeFoodPlate(
                    query = query.trim(),
                    userHealthContext = healthContext
                )
                if (result.isServerError) {
                    _uiState.value = FoodScannerUiState.Error(
                        result.errorMessage ?: AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                    )
                } else {
                    _uiState.value = FoodScannerUiState.Success(result)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Plate text analysis failed", t)
                _uiState.value = FoodScannerUiState.Error(t.localizedMessage ?: "Failed to analyze meal")
            }
        }
    }

    fun logToFoodDiary(
        result: NutritionAnalysisResult,
        mealType: String,
        dateStr: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.addMeal(
                    MealItem(
                        mealType = mealType,
                        name = result.foodName,
                        calories = result.estimatedCalories.toLong(),
                        proteinGrams = result.proteinGrams.toLong(),
                        carbsGrams = result.carbsGrams.toLong(),
                        fatGrams = result.fatGrams.toLong(),
                        date = dateStr,
                        notes = "AI (${result.confidenceLabel}): ${result.shouldIEatThis}. ${result.personalizedVerdict}"
                    )
                )
                val healthScoreValue = when (result.healthGrade.uppercase()) {
                    "A+", "A" -> 92L
                    "B" -> 80L
                    "C" -> 65L
                    "D" -> 45L
                    else -> 30L
                }
                repository.addScannedPlate(
                    ScannedPlate(
                        foodName = result.foodName,
                        estimatedCalories = result.estimatedCalories.toLong(),
                        proteinGrams = result.proteinGrams.toLong(),
                        carbsGrams = result.carbsGrams.toLong(),
                        fatGrams = result.fatGrams.toLong(),
                        analysisNotes = "Grade ${result.healthGrade} (${result.confidenceLabel}): ${result.personalizedVerdict}",
                        healthScore = healthScoreValue,
                        mealType = mealType,
                        date = dateStr
                    )
                )
                _loggedSuccess.value = true
                onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Failed logging meal", e)
                onError(e.localizedMessage ?: "Unable to save meal to cloud diary.")
            }
        }
    }

    fun resetState() {
        _uiState.value = FoodScannerUiState.Idle
        _loggedSuccess.value = false
    }
}
