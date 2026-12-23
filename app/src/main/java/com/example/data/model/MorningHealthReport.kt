package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class MorningHealthReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "", // YYYY-MM-DD
    val fastingBloodSugar: Double? = null, // mg/dL
    val postMealSugar: Double? = null, // mg/dL
    val systolicBp: Int? = null, // mmHg
    val diastolicBp: Int? = null, // mmHg
    val pulseBpm: Int? = null,
    val sleepQuality: String = "Good",
    val primarySymptoms: String = "", // e.g., "Mild fatigue, dry mouth"
    val labReportNotes: String = "", // e.g. "HbA1c 6.8% from last week test"
    val chronicDisorders: List<String> = emptyList(), // "Diabetes Type 2", "Hypertension", etc.
    val customDietPlanSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
