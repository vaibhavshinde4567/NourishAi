package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class MealPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: String = "Monday", // Monday, Tuesday, ... Sunday
    val mealType: String = "Breakfast",
    val recipeName: String = "",
    val description: String = "",
    val caloriesEstimate: Long = 450L,
    val ingredients: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
