package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class ScannedPlate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val foodName: String = "",
    val estimatedCalories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatGrams: Long = 0L,
    val analysisNotes: String = "",
    val healthScore: Long = 85L,
    val mealType: String = "Lunch",
    val date: String = "", // YYYY-MM-DD
    @ServerTimestamp val createdAt: Timestamp? = null
)
