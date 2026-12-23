package com.example.data.model

import com.example.util.FoodImageHelper

object HealthyKitchenData {
    val recipes: List<HealthyRecipe> = HealthyRecipesData.recipes.map { recipe ->
        recipe.copy(
            imageUrl = FoodImageHelper.resolveFoodImageUrl(recipe.title, null),
            imageResId = FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, null)
        )
    }

    fun searchRecipes(query: String, category: String = "All"): List<HealthyRecipe> {
        val q = query.trim().lowercase()
        return recipes.filter { recipe ->
            val matchesCategory = category == "All" || recipe.category.equals(category, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                    recipe.title.lowercase().contains(q) ||
                    recipe.description.lowercase().contains(q) ||
                    recipe.targetDisorder.lowercase().contains(q) ||
                    recipe.ingredients.any { it.lowercase().contains(q) }
            matchesCategory && matchesQuery
        }
    }
}
