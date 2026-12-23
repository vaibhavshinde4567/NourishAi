package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.repository.NourishRepository
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberBreathingScale
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit = {},
    onFinishOnboarding: () -> Unit = { onNavigate("dashboard") }
) {
    val scope = rememberCoroutineScope()
    val existingProfile by repository.observeUserProfile().collectAsState(initial = null)

    var age by remember { mutableStateOf(existingProfile?.age?.toString() ?: "18") }
    var gender by remember { mutableStateOf(existingProfile?.gender ?: "Male") }
    var heightCm by remember { mutableStateOf(existingProfile?.heightCm?.toInt()?.toString() ?: "175") }
    var weightKg by remember { mutableStateOf(existingProfile?.weightKg?.toInt()?.toString() ?: "65") }

    var selectedGoal by remember { mutableStateOf(existingProfile?.primaryGoal ?: "Weight Loss") }
    var selectedCondition by remember { mutableStateOf(existingProfile?.healthConditions ?: "None") }

    val dietaryPreferences = remember {
        mutableStateListOf(
            "Vegetarian", "Vegan", "Non-Vegetarian", "Gluten-Free",
            "Dairy-Free", "Low-Sodium", "Low-Sugar", "Other"
        )
    }
    var activePreferences by remember {
        mutableStateOf(setOf("Non-Vegetarian"))
    }

    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var hasSyncedProfile by remember { mutableStateOf(false) }

    LaunchedEffect(existingProfile) {
        val p = existingProfile
        if (p != null && !hasSyncedProfile) {
            hasSyncedProfile = true
            age = p.age.toString()
            gender = p.gender.ifBlank { "Male" }
            heightCm = p.heightCm.toInt().toString()
            weightKg = p.weightKg.toInt().toString()
            if (p.primaryGoal.isNotBlank()) selectedGoal = p.primaryGoal
            if (p.healthConditions.isNotBlank()) selectedCondition = p.healthConditions
            val parsedPrefs = p.dietaryPreferences.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            if (parsedPrefs.isNotEmpty()) activePreferences = parsedPrefs
        }
    }

    val emblemBreath = rememberBreathingScale(minScale = 0.94f, maxScale = 1.07f, durationMillis = 2400)

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp)
        ) {
            // Top Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onFinishOnboarding,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, CircleShape)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NourishOat, modifier = Modifier.size(18.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .scale(emblemBreath)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NourishNeonMint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Spa, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nourish AI", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                }

                TextButton(
                    onClick = onFinishOnboarding,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Skip for now", color = NourishMuted, fontSize = 12.sp)
                }
            }

            // Editorial Title
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "STEP 1 OF 2 • PERSONAL SETUP",
                    title = "Personal\nHealth Setup",
                    subtitle = "Let's personalise your Nourish AI experience for better health.",
                    eyebrowColor = NourishSaffron
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Basic Information Card
            NourishMotionSection(delayMillis = 40) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishCard,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NourishMint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Basic Information", color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Tell us about yourself", color = NourishMuted, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = age,
                            onValueChange = { age = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Age", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishNeonMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightCm,
                            onValueChange = { heightCm = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Height (cm)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishNeonMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightKg,
                            onValueChange = { weightKg = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Weight (kg)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishNeonMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Gender", color = NourishMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Male", "Female", "Other").forEach { option ->
                            val selected = gender.equals(option, ignoreCase = true)
                            val bg by animateColorAsState(
                                targetValue = if (selected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "gender_chip_$option"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(bg)
                                    .border(0.75.dp, if (selected) NourishNeonMint else NourishLine, RoundedCornerShape(99.dp))
                                    .bouncyClickable { gender = option },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option,
                                    color = if (selected) NourishDarkText else NourishOat,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Your Goals Card (2x2 Grid)
            NourishMotionSection(delayMillis = 80) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishCard,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NourishNeonMint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.DirectionsRun, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Your Goals", color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("What do you want to achieve?", color = NourishMuted, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoalCard(title = "Weight\nLoss", isSelected = selectedGoal == "Weight Loss", icon = Icons.Default.DirectionsRun, modifier = Modifier.weight(1f)) { selectedGoal = "Weight Loss" }
                        GoalCard(title = "Muscle\nGain", isSelected = selectedGoal == "Muscle Gain", icon = Icons.Default.FitnessCenter, modifier = Modifier.weight(1f)) { selectedGoal = "Muscle Gain" }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoalCard(title = "Better\nNutrition", isSelected = selectedGoal == "Better Nutrition", icon = Icons.Default.LocalDining, modifier = Modifier.weight(1f)) { selectedGoal = "Better Nutrition" }
                        GoalCard(title = "General\nWellness", isSelected = selectedGoal == "General Wellness", icon = Icons.Default.Favorite, modifier = Modifier.weight(1f)) { selectedGoal = "General Wellness" }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Dietary Preferences Chips
            NourishMotionSection(delayMillis = 120) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishCard,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NourishMint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Spa, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Dietary Preferences", color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Any special preferences or restrictions?", color = NourishMuted, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dietaryPreferences.forEach { pref ->
                            val isSelected = activePreferences.contains(pref)
                            val prefBg by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "onboard_pref_$pref"
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(prefBg)
                                    .border(0.75.dp, if (isSelected) NourishNeonMint else NourishLine, RoundedCornerShape(99.dp))
                                    .bouncyClickable {
                                        activePreferences = if (isSelected) {
                                            activePreferences - pref
                                        } else {
                                            activePreferences + pref
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = pref,
                                        color = if (isSelected) NourishDarkText else NourishOat,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    AnimatedVisibility(
                                        visible = isSelected,
                                        enter = fadeIn() + scaleIn(),
                                        exit = fadeOut() + scaleOut()
                                    ) {
                                        Row {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Health Conditions (Optional)
            NourishMotionSection(delayMillis = 160) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishCard,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NourishPapaya.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Health Conditions (Optional)", color = NourishOat, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Any existing conditions we should adapt for?", color = NourishMuted, fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = selectedCondition,
                        onValueChange = { selectedCondition = it },
                        label = { Text("Conditions (e.g. Type 2 Diabetes, High BP, None)", color = NourishMuted) },
                        placeholder = { Text("None", color = NourishMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishNeonMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Reassurance note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.Spa, contentDescription = null, tint = NourishNeonMint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Don't worry! You can change these settings anytime in Profile & Settings.",
                    color = NourishMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Live Clinical Target Preview Card
            val previewTargets = remember(age, gender, heightCm, weightKg, selectedGoal) {
                com.example.util.ProfileMetabolicCalculator.computeDailyNutritionTargets(
                    UserProfile(
                        age = age.toIntOrNull() ?: 25,
                        gender = gender.ifBlank { "Male" },
                        heightCm = heightCm.toDoubleOrNull() ?: 170.0,
                        weightKg = weightKg.toDoubleOrNull() ?: 68.0,
                        primaryGoal = selectedGoal
                    )
                )
            }
            NourishMotionSection(delayMillis = 200) {
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.28f),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveMotionBeacon(color = NourishNeonMint, size = 5.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CALCULATED METABOLIC TARGETS • BMI ${previewTargets.bmi} (${previewTargets.bmiCategory})",
                            color = NourishNeonMint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${previewTargets.calorieTargetKcal} kcal/day · ${previewTargets.proteinGrams}g Protein · ${previewTargets.carbsGrams}g Carbs · ${previewTargets.fatGrams}g Fat · ${previewTargets.waterTargetMl} ml Water",
                        color = NourishOat,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Continue Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                AnimatedVisibility(
                    visible = !saveError.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Text(
                        text = saveError.orEmpty(),
                        color = NourishPapaya,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }

                val continueInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        val parsedAge = age.toIntOrNull()
                        val parsedHeight = heightCm.toDoubleOrNull()
                        val parsedWeight = weightKg.toDoubleOrNull()
                        if (parsedAge == null || parsedAge !in 5..120) {
                            saveError = "Please enter a valid age between 5 and 120."
                            return@Button
                        }
                        if (parsedHeight == null || parsedHeight !in 60.0..260.0) {
                            saveError = "Please enter a valid height between 60 and 260 cm."
                            return@Button
                        }
                        if (parsedWeight == null || parsedWeight !in 15.0..350.0) {
                            saveError = "Please enter a valid weight between 15 and 350 kg."
                            return@Button
                        }
                        isSaving = true
                        saveError = null
                        scope.launch {
                            try {
                                val currentUser = Firebase.auth.currentUser
                                val base = existingProfile ?: UserProfile()
                                val draftProfile = base.copy(
                                    age = parsedAge,
                                    gender = gender.trim().ifBlank { "Male" },
                                    heightCm = parsedHeight,
                                    weightKg = parsedWeight,
                                    primaryGoal = selectedGoal
                                )
                                val calculated = com.example.util.ProfileMetabolicCalculator.computeDailyNutritionTargets(draftProfile)

                                val updated = draftProfile.copy(
                                    userId = currentUser?.uid ?: base.userId,
                                    displayName = (base.displayName.ifBlank { currentUser?.displayName.orEmpty() }).ifBlank { "Nourish Member" },
                                    email = base.email.ifBlank { currentUser?.email.orEmpty() },
                                    dietaryPreferences = activePreferences.joinToString(", "),
                                    healthConditions = selectedCondition.trim().ifBlank { "None" },
                                    dailyCalorieTarget = calculated.calorieTargetKcal,
                                    dailyWaterTargetMl = calculated.waterTargetMl
                                )
                                repository.saveUserProfile(updated)
                                onFinishOnboarding()
                            } catch (e: Exception) {
                                saveError = e.localizedMessage ?: "Failed to save onboarding profile. Please try again."
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    interactionSource = continueInteraction,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(99.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale(continueInteraction)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NourishDarkText, strokeWidth = 2.dp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Continue", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalCard(
    title: String,
    isSelected: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val surfaceColor by animateColorAsState(
        targetValue = if (isSelected) NourishForestSlab else NourishDeep2,
        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
        label = "goal_card_surface"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) NourishNeonMint else NourishLine,
        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
        label = "goal_card_border"
    )
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = surfaceColor,
        borderColor = borderColor,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = if (isSelected) NourishNeonMint else NourishMuted, modifier = Modifier.size(22.dp))
                AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(NourishNeonMint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(11.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = if (isSelected) NourishOat else NourishMuted,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                lineHeight = 16.sp
            )
        }
    }
}
