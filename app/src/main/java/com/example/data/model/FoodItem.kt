package com.example.data.model

data class FoodItem(
    val emoji: String,
    val name: String,
    val category: String,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int = 0,
    val servingSize: String,
    val imageUrl: String? = null,
    val tags: List<String> = emptyList(),
    val region: String = "Global",
    val alternativeNames: String = "",
    val description: String = "",
    val ingredients: String = "",
    val preparationMethod: String = "",
    val micronutrients: String = "",
    val dietaryType: String = "Vegetarian",
    val allergens: String = "None",
    val isEstimated: Boolean = true
)
