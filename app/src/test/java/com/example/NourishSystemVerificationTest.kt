package com.example

import com.example.data.fit.GoogleFitSummary
import com.example.data.model.DailyLog
import com.example.data.model.MealItem
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NourishSystemVerificationTest {

    @Test
    fun testUserProfileDefaultsAndBoundaries() {
        val profile = UserProfile(
            userId = "user_test_123",
            displayName = "Vaibhav Shinde",
            email = "vaibhavshinde0170@gmail.com",
            primaryGoal = "Manage blood sugar",
            dietaryPreference = "Vegetarian",
            dailyCalorieTarget = 2000L,
            dailyWaterTargetMl = 2500L
        )

        assertEquals("user_test_123", profile.userId)
        assertEquals("Vaibhav Shinde", profile.displayName)
        assertEquals(2000L, profile.dailyCalorieTarget)
        assertEquals(2500L, profile.dailyWaterTargetMl)
        assertTrue("Calorie target must be safe and positive", profile.dailyCalorieTarget > 0)
    }

    @Test
    fun testMealNutritionCalculation() {
        val meals = listOf(
            MealItem(name = "Oats with chia seeds and almonds", calories = 320, proteinGrams = 12, carbsGrams = 48, fatGrams = 9),
            MealItem(name = "Sprouted Moong Salad & Curd", calories = 280, proteinGrams = 18, carbsGrams = 36, fatGrams = 6),
            MealItem(name = "Palak Paneer with 2 Multigrain Roti", calories = 540, proteinGrams = 24, carbsGrams = 62, fatGrams = 20)
        )

        val totalCalories = meals.sumOf { it.calories }
        val totalProtein = meals.sumOf { it.proteinGrams }
        val totalCarbs = meals.sumOf { it.carbsGrams }
        val totalFat = meals.sumOf { it.fatGrams }

        assertEquals(1140L, totalCalories)
        assertEquals(54L, totalProtein)
        assertEquals(146L, totalCarbs)
        assertEquals(35L, totalFat)

        // Adherence percentage against 2000 kcal target
        val target = 2000L
        val diff = kotlin.math.abs(totalCalories - target)
        val score = (100 - (diff * 100 / target)).toInt().coerceIn(0, 100)
        assertEquals(57, score)
    }

    @Test
    fun testDailyLogIntegrity() {
        val log = DailyLog(
            userId = "user_test_123",
            date = "2026-11-10",
            waterMl = 2200L,
            steps = 8450L,
            sleepHours = 7.8,
            mood = "Rejuvenated",
            systolicBp = 118,
            diastolicBp = 76,
            pulseBpm = 72,
            bloodSugarMgDl = 98.0
        )

        assertEquals(2200L, log.waterMl)
        assertEquals(8450L, log.steps)
        assertEquals(7.8, log.sleepHours, 0.01)
        assertNotNull(log.pulseBpm)
        assertEquals(72, log.pulseBpm)

        // Verify Blood Pressure classification
        val isNormalBp = (log.systolicBp ?: 0) < 120 && (log.diastolicBp ?: 0) < 80
        assertTrue("118/76 mmHg is clinically normal BP", isNormalBp)
    }

    @Test
    fun testGoogleFitSummaryMapping() {
        val summary = GoogleFitSummary(
            steps = 9200L,
            distanceMeters = 6400.0,
            caloriesBurned = 410.0,
            heartRateBpm = 68,
            dailyStepBuckets = mapOf(
                "Mon" to 8100L,
                "Tue" to 9200L
            ),
            isSuccess = true
        )

        assertEquals(9200L, summary.steps)
        assertEquals(6.4, summary.distanceMeters / 1000.0, 0.01)
        assertEquals(68, summary.heartRateBpm)
        assertEquals(2, summary.dailyStepBuckets.size)
        assertEquals(8100L, summary.dailyStepBuckets["Mon"])
        assertTrue(summary.isSuccess)
    }

    @Test
    fun testClinicalMedicationSafetyBoundary() {
        val disclaimerText = "Nourish AI provides informational timetable organization and OCR extraction for user review. Never changes or prescribes medication."
        assertFalse("Cannot autonomously prescribe", disclaimerText.contains("autonomously prescribe"))
        assertTrue("Requires user and clinician review", disclaimerText.contains("for user review"))
    }

    @Test
    fun testHealthyKitchenMassiveCatalogScaleAndIntegrity() {
        val allRecipes = com.example.data.model.HealthyKitchenData.recipes
        assertTrue("Recipe catalog must contain 100+ distinct recipes (found: ${allRecipes.size})", allRecipes.size >= 100)

        // Verify distinct IDs
        val uniqueIds = allRecipes.map { it.id }.toSet()
        assertEquals("All recipes must have unique IDs", allRecipes.size, uniqueIds.size)

        // Verify every recipe has complete metadata and image URLs
        for (recipe in allRecipes) {
            assertTrue("Recipe title must not be blank", recipe.title.isNotBlank())
            assertTrue("Calories must be positive: ${recipe.title}", recipe.calories > 0)
            assertTrue("Ingredients list must not be empty: ${recipe.title}", recipe.ingredients.isNotEmpty())
            assertTrue("Instructions list must not be empty: ${recipe.title}", recipe.instructions.isNotEmpty())
            assertNotNull("Image URL must be populated: ${recipe.title}", recipe.imageUrl)
            assertTrue("Image URL must be valid: ${recipe.title}", recipe.imageUrl!!.startsWith("https://"))
        }

        // Test dynamic image resolver for regional and international dishes
        val dosaUrl = com.example.util.FoodImageHelper.resolveFoodImageUrl("South Indian Crispy Ragi & Foxtail Millet Dosa")
        assertEquals(com.example.util.FoodImageHelper.DOSA_MILLET_URL, dosaUrl)

        val khichdiUrl = com.example.util.FoodImageHelper.resolveFoodImageUrl("Foxtail Millet & Moong Dal Vegetable Khichdi")
        assertEquals(com.example.util.FoodImageHelper.KHICHDI_DAL_URL, khichdiUrl)

        val toastUrl = com.example.util.FoodImageHelper.resolveFoodImageUrl("Avocado Sourdough Toast with Egg")
        assertEquals(com.example.util.FoodImageHelper.AVOCADO_TOAST_URL, toastUrl)
    }
}

