package com.example.data.model

data class HealthyRecipe(
    val id: String,
    val title: String,
    val category: String, // e.g. "Blood Sugar Friendly", "Heart & BP Friendly", "Kidney Care", "Thyroid & PCOS", "Gut & GERD", "High Protein", "Liver Health", "Low Purine / Gout"
    val targetDisorder: String, // e.g. "Diabetes & Prediabetes", "Hypertension (High BP)", "Chronic Kidney Disease", "Fatty Liver (NAFLD)", "PCOS & Hormones", "Gout & High Uric Acid", "GERD & Acid Reflux"
    val description: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int,
    val healthTags: List<String>,
    val ingredients: List<String>,
    val instructions: List<String>,
    val clinicalWhy: String, // Why this helps with the disorder
    val youtubeVideoUrl: String? = null,
    val youtubeSearchQuery: String? = null,
    val imageResId: Int? = null,
    val imageUrl: String? = null
)

