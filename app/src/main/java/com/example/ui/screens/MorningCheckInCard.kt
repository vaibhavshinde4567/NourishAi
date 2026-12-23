package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyLog
import com.example.data.model.MorningHealthReport
import com.example.data.model.UserProfile
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishCardLight
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.components.FuturisticGlassCard
import kotlinx.coroutines.launch

@Composable
fun MorningCheckInCard(
    dateStr: String,
    existingReport: MorningHealthReport?,
    currentLog: DailyLog?,
    userProfile: UserProfile?,
    repository: NourishRepository,
    aiRepository: AiCoachRepository,
    onPlanGenerated: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPastDateLocked = remember(dateStr) { com.example.util.DateUtils.isPastDate(dateStr) }
    var isExpanded by remember { mutableStateOf(existingReport == null && !isPastDateLocked) }

    var fastingSugar by remember(existingReport) { mutableStateOf(existingReport?.fastingBloodSugar?.toString() ?: "") }
    var systolicBp by remember(existingReport) { mutableStateOf(existingReport?.systolicBp?.toString() ?: "") }
    var diastolicBp by remember(existingReport) { mutableStateOf(existingReport?.diastolicBp?.toString() ?: "") }
    var symptoms by remember(existingReport) { mutableStateOf(existingReport?.primarySymptoms ?: "") }
    var labNotes by remember(existingReport) { mutableStateOf(existingReport?.labReportNotes ?: "") }

    var isSaving by remember { mutableStateOf(false) }
    var isGeneratingPlan by remember { mutableStateOf(false) }
    var saveSuccessMessage by remember { mutableStateOf<String?>(null) }
    var saveErrorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NourishCard)
            .border(0.75.dp, NourishLine, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(NourishGold.copy(alpha = 0.14f))
                        .border(0.75.dp, NourishGold.copy(alpha = 0.30f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.WbSunny, contentDescription = null, tint = NourishGold, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "DAILY MORNING REPORT",
                        color = NourishGold,
                        style = com.example.ui.theme.NourishEditorialEyebrow
                    )
                    Text(
                        text = "Biomarker Check-In & Diet Plan",
                        color = NourishOat,
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                    )
                }
            }

            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = NourishMint
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                androidx.compose.material3.HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isPastDateLocked) {
                        "History Locked (Read-Only): Morning readings for $dateStr cannot be modified."
                    } else {
                        "Enter your morning readings so AI can plan today's meals specifically for your blood sugar and BP:"
                    },
                    color = if (isPastDateLocked) NourishGold else NourishMuted,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Row: Fasting Sugar & BP
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fastingSugar,
                            onValueChange = { if (!isPastDateLocked) fastingSugar = it },
                            enabled = !isPastDateLocked,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            label = { Text("Fasting Sugar (mg/dL)", color = NourishMuted, fontSize = 11.sp) },
                            placeholder = { Text("e.g. 115", color = NourishMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f).testTag("input_fasting_sugar")
                        )

                        Row(modifier = Modifier.weight(1.3f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = systolicBp,
                                onValueChange = { if (!isPastDateLocked) systolicBp = it.filter { c -> c.isDigit() }.take(3) },
                                enabled = !isPastDateLocked,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                label = { Text("Systolic", color = NourishMuted, fontSize = 11.sp) },
                                placeholder = { Text("120", color = NourishMuted) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                                modifier = Modifier.weight(1f).testTag("input_systolic_bp")
                            )
                            OutlinedTextField(
                                value = diastolicBp,
                                onValueChange = { if (!isPastDateLocked) diastolicBp = it.filter { c -> c.isDigit() }.take(3) },
                                enabled = !isPastDateLocked,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                label = { Text("Diastolic", color = NourishMuted, fontSize = 11.sp) },
                                placeholder = { Text("80", color = NourishMuted) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                                modifier = Modifier.weight(1f).testTag("input_diastolic_bp")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = symptoms,
                        onValueChange = { if (!isPastDateLocked) symptoms = it },
                        enabled = !isPastDateLocked,
                        label = { Text("Morning Symptoms / How do you feel?", color = NourishMuted, fontSize = 12.sp) },
                        placeholder = { Text("e.g., Feeling energetic, slight dry mouth, heavy eyes", color = NourishMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth().testTag("input_morning_symptoms")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = labNotes,
                        onValueChange = { if (!isPastDateLocked) labNotes = it },
                        enabled = !isPastDateLocked,
                        label = { Text("Medical Reports / HbA1c Notes", color = NourishMuted, fontSize = 12.sp) },
                        placeholder = { Text("e.g., Recent HbA1c 6.9%, LDL 110, taking Metformin 500mg", color = NourishMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth().testTag("input_lab_notes")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Save Readings Button
                        Button(
                            onClick = {
                                scope.launch {
                                    isSaving = true
                                    saveErrorMessage = null
                                    saveSuccessMessage = null
                                    try {
                                        val sugarVal = fastingSugar.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                                        val sysVal = systolicBp.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                                        val diaVal = diastolicBp.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                                        val validationErr = validateMorningInputs(fastingSugar, sugarVal, systolicBp, sysVal, diastolicBp, diaVal)
                                        if (validationErr != null) {
                                            saveErrorMessage = validationErr
                                        } else {
                                            val report = MorningHealthReport(
                                                date = dateStr,
                                                fastingBloodSugar = sugarVal,
                                                systolicBp = sysVal,
                                                diastolicBp = diaVal,
                                                primarySymptoms = symptoms.trim(),
                                                labReportNotes = labNotes.trim()
                                            )
                                            repository.saveMorningReport(report)
                                            repository.logBiomarkers(dateStr, sugarVal, sysVal, diaVal, pulse = null, currentLog = currentLog)

                                            saveSuccessMessage = "Readings saved to your health chart!"
                                        }
                                    } catch (e: Exception) {
                                        saveErrorMessage = e.localizedMessage ?: "Failed to save morning readings."
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = !isSaving && !isPastDateLocked,
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishMint),
                            modifier = Modifier.weight(1f).height(48.dp).border(1.dp, NourishMint, RoundedCornerShape(99.dp))
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NourishMint, strokeWidth = 2.dp)
                            } else {
                                Text("Save Readings", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Generate AI Meal Plan Button
                        Button(
                            onClick = {
                                scope.launch {
                                    saveErrorMessage = null
                                    saveSuccessMessage = null
                                    isGeneratingPlan = true
                                    try {
                                        val sugarVal = fastingSugar.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                                        val sysVal = systolicBp.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                                        val diaVal = diastolicBp.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                                        val validationErr = validateMorningInputs(fastingSugar, sugarVal, systolicBp, sysVal, diastolicBp, diaVal)
                                        if (validationErr != null) {
                                            saveErrorMessage = validationErr
                                        } else {
                                            val report = MorningHealthReport(
                                                date = dateStr,
                                                fastingBloodSugar = sugarVal,
                                                systolicBp = sysVal,
                                                diastolicBp = diaVal,
                                                primarySymptoms = symptoms.trim(),
                                                labReportNotes = labNotes.trim()
                                            )
                                            repository.saveMorningReport(report)
                                            repository.logBiomarkers(dateStr, sugarVal, sysVal, diaVal, pulse = null, currentLog = currentLog)

                                            val conditionMeals = aiRepository.generateDailyConditionMealPlan(report, userProfile)
                                            if (conditionMeals.isEmpty()) {
                                                saveErrorMessage = AiCoachRepository.AI_UNAVAILABLE_MESSAGE
                                            } else {
                                                for (meal in conditionMeals) {
                                                    val slotKey = meal.timeOfDay.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "slot" }
                                                    repository.saveMealPlan(
                                                        com.example.data.model.MealPlan(
                                                            id = "today_${dateStr}_$slotKey",
                                                            dayOfWeek = "Today (${meal.timeOfDay})",
                                                            mealType = meal.timeOfDay,
                                                            recipeName = meal.mealTitle,
                                                            description = "${meal.description} • [Clinical Why]: ${meal.clinicalWhy}",
                                                            caloriesEstimate = meal.calories.toLong(),
                                                            ingredients = "Carbs: ${meal.carbsGrams}g, Protein: ${meal.proteinGrams}g, Fat: ${meal.fatGrams}g"
                                                        )
                                                    )
                                                }
                                                saveSuccessMessage = "Today's customized Morning, Lunch, and Dinner plan generated!"
                                                onPlanGenerated?.invoke()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        saveErrorMessage = e.localizedMessage ?: "Failed to generate daily plan."
                                    } finally {
                                        isGeneratingPlan = false
                                    }
                                }
                            },
                            enabled = !isGeneratingPlan && !isPastDateLocked,
                            shape = RoundedCornerShape(99.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NourishGold, contentColor = NourishDarkText),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("generate_ai_plan_button")
                        ) {
                            if (isGeneratingPlan) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NourishDarkText, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Planning...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-Plan Meals", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (saveErrorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = saveErrorMessage!!, color = NourishPapaya, fontSize = 12.sp)
                    }

                    if (saveSuccessMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = saveSuccessMessage!!, color = NourishNeonMint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
}

private fun validateMorningInputs(
    rawSugar: String,
    sugarVal: Double?,
    rawSys: String,
    sysVal: Int?,
    rawDia: String,
    diaVal: Int?
): String? {
    if (rawSugar.isNotBlank() && (sugarVal == null || sugarVal !in 20.0..800.0)) {
        return "Enter a valid fasting blood sugar between 20 and 800 mg/dL."
    }
    if (rawSys.isNotBlank() && (sysVal == null || sysVal !in 50..300)) {
        return "Enter a valid systolic blood pressure between 50 and 300 mmHg."
    }
    if (rawDia.isNotBlank() && (diaVal == null || diaVal !in 30..200)) {
        return "Enter a valid diastolic blood pressure between 30 and 200 mmHg."
    }
    return null
}
