package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "", // YYYY-MM-DD
    val title: String = "",
    val category: String = "",
    val difficulty: String = "Beginner",
    val durationSeconds: Long = 0L,
    val completedExercises: Int = 0,
    val totalExercises: Int = 0,
    val estimatedCaloriesKcal: Int = 0,
    val provenance: String = "ESTIMATED",
    val distanceMeters: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TrustedContact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val relationship: String = "Family",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TelemetryAuditEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val source: String = "",
    val steps: Long = 0L,
    val pulseBpm: Int? = null,
    val sleepHours: Double? = null,
    val distanceMeters: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
