package com.example

import com.example.data.model.HealthyKitchenData
import com.example.data.repository.FoodRepository
import com.example.util.FoodImageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodImageResolutionTest {

    @Test
    fun allFoodSearchItemsResolveToValidUrlsAndDrawables() {
        val foods = FoodRepository.allFoods
        assertTrue("Expected 200+ foods in FoodRepository", foods.size >= 200)

        foods.forEach { food ->
            val url = food.imageUrl.orEmpty()
            assertTrue("Food '${food.name}' has blank imageUrl", url.isNotBlank())
            assertTrue(
                "Food '${food.name}' URL must be https: $url",
                url.startsWith("https://")
            )
            val fallback = FoodImageHelper.resolveFoodFallbackDrawable(food.name)
            assertNotEquals("Food '${food.name}' fallback drawable must be non-zero", 0, fallback)
        }
    }

    @Test
    fun allHealthyKitchenRecipesResolveToValidUrlsAndDrawables() {
        val recipes = HealthyKitchenData.recipes
        assertTrue("Expected 100+ recipes in HealthyKitchenData", recipes.size >= 100)

        recipes.forEach { recipe ->
            val url = recipe.imageUrl.orEmpty()
            assertTrue("Recipe '${recipe.title}' has blank imageUrl", url.isNotBlank())
            assertTrue(
                "Recipe '${recipe.title}' URL must be https: $url",
                url.startsWith("https://")
            )
            assertNotEquals(
                "Recipe '${recipe.title}' imageResId must be non-zero",
                0,
                recipe.imageResId
            )
        }
    }

    @Test
    fun previouslyMismatchedDishesResolveToExactCategoryPhotos() {
        assertEquals(
            FoodImageHelper.ALOO_PARATHA_URL,
            FoodImageHelper.resolveFoodImageUrl("Whole Wheat Aloo Paratha with Curd")
        )
        assertEquals(
            FoodImageHelper.IDLI_SAMBAR_URL,
            FoodImageHelper.resolveFoodImageUrl("Ragi Idli with Drumstick Sambar")
        )
        assertEquals(
            FoodImageHelper.PESARATTU_URL,
            FoodImageHelper.resolveFoodImageUrl("Pesarattu (Green Moong Dosa) with Ginger Chutney")
        )
        assertEquals(
            FoodImageHelper.PANCAKES_URL,
            FoodImageHelper.resolveFoodImageUrl("High-Protein Banana Oat Pancakes")
        )
        assertEquals(
            FoodImageHelper.SHAKSHUKA_URL,
            FoodImageHelper.resolveFoodImageUrl("Mediterranean Shakshuka with Feta & Basil")
        )
        assertEquals(
            FoodImageHelper.COCONUT_WATER_URL,
            FoodImageHelper.resolveFoodImageUrl("Raw Coconut Water")
        )
        assertEquals(
            FoodImageHelper.MATCHA_URL,
            FoodImageHelper.resolveFoodImageUrl("Matcha Green Tea")
        )
        assertEquals(
            FoodImageHelper.CHIA_PUDDING_URL,
            FoodImageHelper.resolveFoodImageUrl("Matcha Chia Pudding with Coconut Milk")
        )
        assertEquals(
            FoodImageHelper.EDAMAME_URL,
            FoodImageHelper.resolveFoodImageUrl("Steamed Edamame with Sea Salt")
        )
        assertEquals(
            FoodImageHelper.ALMONDS_URL,
            FoodImageHelper.resolveFoodImageUrl("Raw Almonds & Walnuts")
        )
        assertEquals(
            FoodImageHelper.BEETROOT_SALAD_URL,
            FoodImageHelper.resolveFoodImageUrl("Roasted Beetroot & Goat Cheese Salad")
        )
        assertEquals(
            FoodImageHelper.SWEET_POTATO_URL,
            FoodImageHelper.resolveFoodImageUrl("Baked Sweet Potato Wedges")
        )
        assertEquals(
            FoodImageHelper.CHIA_PUDDING_URL,
            FoodImageHelper.resolveFoodImageUrl("Overnight Chia Pudding with Almond Milk")
        )
        assertEquals(
            FoodImageHelper.OVERNIGHT_OATS_URL,
            FoodImageHelper.resolveFoodImageUrl("Golden Turmeric Overnight Oats with Flaxseed")
        )
        assertEquals(
            FoodImageHelper.GREEN_SMOOTHIE_URL,
            FoodImageHelper.resolveFoodImageUrl("Green Power Smoothie Bowl with Granola")
        )
        assertEquals(
            FoodImageHelper.OATMEAL_BERRY_URL,
            FoodImageHelper.resolveFoodImageUrl("Steel-Cut Oats with Blueberries & Walnuts")
        )
        assertTrue(
            FoodRepository.allFoods.none {
                val u = it.imageUrl.orEmpty()
                u.contains("photo-1517673132405-a56a62b18caf") || u.contains("Special:FilePath")
            }
        )
        assertTrue(
            HealthyKitchenData.recipes.none {
                val u = it.imageUrl.orEmpty()
                u.contains("photo-1517673132405-a56a62b18caf") || u.contains("Special:FilePath")
            }
        )

        assertEquals(
            R.drawable.img_plate_paratha_roti,
            FoodImageHelper.resolveFoodFallbackDrawable("Whole Wheat Aloo Paratha with Curd")
        )
        assertEquals(
            R.drawable.img_plate_south_indian,
            FoodImageHelper.resolveFoodFallbackDrawable("Ragi Idli with Drumstick Sambar")
        )
        assertEquals(
            R.drawable.img_plate_herbal_chai,
            FoodImageHelper.resolveFoodFallbackDrawable("Kashmiri Kahwa Green Tea")
        )
        assertEquals(
            R.drawable.img_plate_nuts_seeds,
            FoodImageHelper.resolveFoodFallbackDrawable("Roasted Makhana (Fox Nuts)")
        )
    }
}
