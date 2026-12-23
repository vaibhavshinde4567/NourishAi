package com.example.data.model

data class DisorderProtocol(
    val id: String,
    val name: String,
    val category: String, // "Metabolic", "Cardiovascular", "Endocrine & Hormonal", "Gastrointestinal", "Renal & Hepatic", "Musculoskeletal & Autoimmune"
    val subtitle: String,
    val emergencyThreshold: String,
    val crisisActionPlan: List<String>,
    val safeBiomarkerRange: String,
    val clinicalDos: List<String>,
    val strictlyProhibited: List<String>, // The Limits
    val superfoods: List<String>,
    val monitoringSchedule: String,
    val linkedRecipeCategory: String,
    val commonSymptoms: String = "Fatigue, biomarker drift, or condition-specific flare triggers.",
    val possibleCauses: String = "Multifactorial: genetics, dietary glycemic/sodium load, stress, sleep debt, and sedentariness.",
    val preventionGuidance: String = "Structured balanced meals, regular aerobic + resistance movement, restorative sleep, and routine lab checkups.",
    val urgentWarningSigns: String = "Chest pain, severe breathing difficulty, persistent vomiting, altered consciousness, or extreme spikes above safe thresholds.",
    val verifiedMedicalReference: String = "WHO NCD Guidance & ICMR-NIN Consensus Guidelines"
)
