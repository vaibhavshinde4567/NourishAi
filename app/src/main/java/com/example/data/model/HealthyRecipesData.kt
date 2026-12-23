package com.example.data.model

import com.example.data.model.recipes.RecipesPart1
import com.example.data.model.recipes.RecipesPart2
import com.example.data.model.recipes.RecipesPart3
import com.example.data.model.recipes.RecipesPart4
import com.example.util.FoodImageHelper

object HealthyRecipesData {
    val recipes: List<HealthyRecipe> by lazy {
        (RecipesPart1.list +
                RecipesPart2.list +
                RecipesPart3.list +
                RecipesPart4.list).map { recipe ->
            recipe.copy(
                imageUrl = FoodImageHelper.resolveFoodImageUrl(recipe.title, null),
                imageResId = FoodImageHelper.resolveFoodFallbackDrawable(recipe.title, null)
            )
        }
    }
}
