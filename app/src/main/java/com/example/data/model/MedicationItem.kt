package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class MedicationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "", // e.g. "Metformin" or "Amlodipine"
    val dosage: String = "", // e.g. "500 mg"
    val schedule: String = "Morning", // "Morning", "Afternoon", "Night", "Twice Daily", "With Meals"
    val purpose: String = "", // "Blood Sugar Control", "Blood Pressure"
    val instructions: String = "Take with water after breakfast",
    @get:PropertyName("isActive")
    @set:PropertyName("isActive")
    var isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
