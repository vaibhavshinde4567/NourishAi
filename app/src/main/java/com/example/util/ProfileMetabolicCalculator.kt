package com.example.util

import com.example.data.model.UserProfile
import kotlin.math.roundToInt

/**
 * Computes physically grounded stride distance and active calorie burn using the user's actual
 * body metrics (`heightCm`, `weightKg`, `gender`) rather than arbitrary fixed constants.
 */
object ProfileMetabolicCalculator {

    private const val DEFAULT_WEIGHT_KG = 68.0
    private const val DEFAULT_HEIGHT_CM = 170.0

    /**
     * Estimates stride length in meters from user height and gender (biomechanical ratio:
     * ~0.415 * height for male/neutral, ~0.413 * height for female).
     */
    fun estimateStrideLengthMeters(profile: UserProfile?): Double {
        val heightCm = (profile?.heightCm?.takeIf { it in 100.0..230.0 }) ?: DEFAULT_HEIGHT_CM
        val ratio = when {
            profile?.gender?.contains("female", ignoreCase = true) == true -> 0.413
            else -> 0.415
        }
        return (heightCm / 100.0) * ratio
    }

    /**
     * Computes actual distance in meters from the highest-fidelity source available:
     * Health Connect / Google Fit measured distance, or steps * biomechanical stride length.
     */
    fun computeDistanceMeters(
        steps: Long,
        healthConnectDistanceMeters: Double? = null,
        googleFitDistanceMeters: Double? = null,
        profile: UserProfile? = null
    ): Double {
        val sensorDist = steps.coerceAtLeast(0L) * estimateStrideLengthMeters(profile)
        return listOfNotNull(
            healthConnectDistanceMeters?.takeIf { it > 0.0 },
            googleFitDistanceMeters?.takeIf { it > 0.0 },
            sensorDist.takeIf { it > 0.0 }
        ).maxOrNull()?.coerceIn(0.0, 200_000.0) ?: 0.0
    }

    /**
     * Calculates realistic active calories burned (kcal):
     * - Returns 0 kcal when both steps and measured distance are 0 (no fake baseline).
     * - Uses ~0.53 kcal / kg / km net walking energy cost (or ~0.95 kcal / kg / km at running pace),
     *   preferring verified Health Connect / Google Fit burn when higher and valid.
     */
    fun computeActiveCaloriesKcal(
        steps: Long,
        distanceMeters: Double,
        profile: UserProfile? = null,
        healthConnectBurnKcal: Double? = null,
        googleFitBurnKcal: Double? = null,
        cadenceSpm: Int = 0
    ): Int {
        val safeSteps = steps.coerceAtLeast(0L)
        val safeDistanceMeters = distanceMeters.coerceAtLeast(0.0)
        if (safeSteps == 0L && safeDistanceMeters <= 1.0) {
            return 0
        }
        val weightKg = (profile?.weightKg?.takeIf { it in 25.0..300.0 }) ?: DEFAULT_WEIGHT_KG
        val effectiveDistKm = maxOf(
            safeDistanceMeters / 1000.0,
            (safeSteps * estimateStrideLengthMeters(profile)) / 1000.0
        )
        // Net locomotion cost: ~0.53 kcal/kg/km walking, ~0.85 kcal/kg/km jogging/running (>=140 spm)
        val costPerKgKm = if (cadenceSpm >= 140) 0.85 else 0.55
        val computedKcal = (weightKg * effectiveDistKm * costPerKgKm).roundToInt()

        return listOfNotNull(
            computedKcal.takeIf { it > 0 },
            healthConnectBurnKcal?.takeIf { it > 0.0 }?.roundToInt(),
            googleFitBurnKcal?.takeIf { it > 0.0 }?.roundToInt()
        ).maxOrNull()?.coerceIn(0, 15_000) ?: 0
    }

    /**
     * Computes active burn calories for a timed GPS/accelerometer outdoor workout using standard METs:
     * - Leisure walk (< 4.5 km/h): 3.0 MET
     * - Brisk walk (4.5 - 6.5 km/h): 4.3 MET
     * - Jog / Run (>= 6.5 km/h): 8.0 MET
     */
    fun computeSessionCaloriesKcal(
        distanceMeters: Double,
        elapsedSeconds: Long,
        weightKg: Double?
    ): Int {
        if (distanceMeters < 15.0 || elapsedSeconds < 10L) return 0
        val wKg = (weightKg?.takeIf { it in 25.0..300.0 }) ?: DEFAULT_WEIGHT_KG
        val hours = elapsedSeconds / 3600.0
        val speedKmh = (distanceMeters / 1000.0) / hours.coerceAtLeast(0.001)
        val met = when {
            speedKmh >= 7.0 -> 8.5
            speedKmh >= 5.0 -> 4.5
            else -> 3.3
        }
        return (met * wKg * hours).roundToInt().coerceIn(0, 10_000)
    }

    data class DailyNutritionTargets(
        val bmi: Double,
        val bmiCategory: String,
        val bmrKcal: Int,
        val tdeeKcal: Int,
        val calorieTargetKcal: Long,
        val proteinGrams: Long,
        val carbsGrams: Long,
        val fatGrams: Long,
        val fiberGrams: Long,
        val waterTargetMl: Long
    )

    fun computeBmi(weightKg: Double, heightCm: Double): Double {
        val safeWeight = weightKg.takeIf { it in 20.0..400.0 } ?: DEFAULT_WEIGHT_KG
        val safeHeightM = ((heightCm.takeIf { it in 80.0..250.0 } ?: DEFAULT_HEIGHT_CM) / 100.0)
        return (safeWeight / (safeHeightM * safeHeightM)).let { (it * 10.0).roundToInt() / 10.0 }
    }

    fun classifyBmi(bmi: Double): String = when {
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Normal Weight"
        bmi < 30.0 -> "Overweight"
        bmi < 35.0 -> "Obesity Class I"
        bmi < 40.0 -> "Obesity Class II"
        else -> "Obesity Class III"
    }

    /**
     * Mifflin-St Jeor resting basal metabolic rate (kcal/day).
     */
    fun computeBmrMifflinStJeor(profile: UserProfile?): Int {
        val weightKg = profile?.weightKg?.takeIf { it in 20.0..400.0 } ?: DEFAULT_WEIGHT_KG
        val heightCm = profile?.heightCm?.takeIf { it in 80.0..250.0 } ?: DEFAULT_HEIGHT_CM
        val age = profile?.age?.takeIf { it in 5..120 } ?: 28
        val sexOffset = when {
            profile?.gender?.contains("female", ignoreCase = true) == true -> -161.0
            profile?.gender?.contains("male", ignoreCase = true) == true -> 5.0
            else -> -78.0
        }
        return (10.0 * weightKg + 6.25 * heightCm - 5.0 * age + sexOffset)
            .roundToInt()
            .coerceIn(900, 4500)
    }

    fun computeDailyNutritionTargets(profile: UserProfile?): DailyNutritionTargets {
        val weightKg = profile?.weightKg?.takeIf { it in 20.0..400.0 } ?: DEFAULT_WEIGHT_KG
        val heightCm = profile?.heightCm?.takeIf { it in 80.0..250.0 } ?: DEFAULT_HEIGHT_CM
        val bmi = computeBmi(weightKg, heightCm)
        val bmiCategory = classifyBmi(bmi)
        val bmr = computeBmrMifflinStJeor(profile)
        val goalLower = profile?.primaryGoal.orEmpty().lowercase()

        val activityMultiplier = when {
            goalLower.contains("strength") || goalLower.contains("muscle") || goalLower.contains("activity") -> 1.48
            goalLower.contains("weight loss") || goalLower.contains("gradual weight") -> 1.32
            else -> 1.38
        }
        val tdee = (bmr * activityMultiplier).roundToInt().coerceIn(1100, 5000)

        val recommendedCalories = when {
            goalLower.contains("weight loss") || goalLower.contains("gradual weight") ->
                (tdee - 350).coerceAtLeast(1300)
            goalLower.contains("muscle") || goalLower.contains("strength") || goalLower.contains("gain") ->
                (tdee + 250).coerceAtMost(4200)
            else -> tdee
        }.toLong()

        val proteinFactor = when {
            goalLower.contains("muscle") || goalLower.contains("strength") -> 1.4
            goalLower.contains("weight loss") || goalLower.contains("gradual weight") -> 1.25
            else -> 1.05
        }
        val proteinGrams = (weightKg * proteinFactor).roundToInt().toLong().coerceIn(45L, 240L)
        val fatGrams = ((recommendedCalories * 0.27) / 9.0).roundToInt().toLong().coerceIn(35L, 150L)
        val remainingCalForCarbs = (recommendedCalories - (proteinGrams * 4L) - (fatGrams * 9L)).coerceAtLeast(240L)
        val carbsGrams = (remainingCalForCarbs / 4.0).roundToInt().toLong().coerceIn(60L, 500L)
        val fiberGrams = ((recommendedCalories / 1000.0) * 14.0).roundToInt().toLong().coerceIn(22L, 50L)
        val waterMl = (weightKg * 35.0).roundToInt().toLong().coerceIn(1800L, 4500L)

        return DailyNutritionTargets(
            bmi = bmi,
            bmiCategory = bmiCategory,
            bmrKcal = bmr,
            tdeeKcal = tdee,
            calorieTargetKcal = recommendedCalories,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            fiberGrams = fiberGrams,
            waterTargetMl = waterMl
        )
    }
}
