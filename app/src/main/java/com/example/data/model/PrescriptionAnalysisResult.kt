package com.example.data.model

data class ParsedPrescriptionMedicine(
    val medicineName: String,
    val genericName: String,
    val dosage: String,
    val frequency: String,
    val timingRelation: String, // e.g. "Before breakfast", "After dinner", "With food"
    val indication: String, // What it is prescribed to cure or manage
    val warningsAndInteractions: String, // Key warnings or dietary interactions
    val prescribedDuration: String = "Ongoing"
)

data class PrescriptionScanResult(
    val detectedHospitalOrClinic: String,
    val doctorOrDepartmentNotes: String,
    val medicines: List<ParsedPrescriptionMedicine>,
    val clinicalSummary: String
)
