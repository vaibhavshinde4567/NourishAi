package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "", // YYYY-MM-DD
    val waterMl: Long = 0L,
    val steps: Long = 0L,
    val activeMinutes: Int = 0,
    val distanceMeters: Double = 0.0,
    val activeCaloriesBurned: Int = 0,
    val cadenceSpm: Int = 0,
    val sleepHours: Double = 0.0,
    val mood: String = "Balanced",
    val bloodSugarMgDl: Double? = null,
    val systolicBp: Int? = null,
    val diastolicBp: Int? = null,
    val pulseBpm: Int? = null,
    val respiratoryRateBpm: Int? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
