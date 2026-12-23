package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val age: Int = 28,
    val gender: String = "Not Specified",
    val heightCm: Double = 170.0,
    val weightKg: Double = 68.0,
    val primaryGoal: String = "Feel healthier day to day",
    val dietaryPreference: String = "Balanced",
    val dietaryPreferences: String = "",
    val healthConditions: String = "None",
    val allergies: String = "",
    val dailyCalorieTarget: Long = 2000L,
    val dailyWaterTargetMl: Long = 2500L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
