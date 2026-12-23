package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.data.model.TrustedContact
import com.example.data.model.UserProfile
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.notifications.NotificationScheduler
import com.example.notifications.ReminderType
import com.example.ui.auth.AuthManager
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.util.DateUtils
import com.example.util.EmergencyShakeDetector
import com.example.util.ShakeSensitivity
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository = remember { AiCoachRepository() },
    onNavigate: (String) -> Unit = {},
    onOpenEmergencyAssist: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val currentUser = Firebase.auth.currentUser

    val todayStr = remember { DateUtils.todayString() }
    val profileState by repository.observeUserProfile().collectAsState(initial = null)
    val dailyLog by repository.observeDailyLog(todayStr).collectAsState(initial = null)

    var primaryGoal by remember { mutableStateOf("Feel healthier day to day") }
    var dietaryPreference by remember { mutableStateOf("Balanced") }
    var allergies by remember { mutableStateOf("") }
    var ageInput by remember { mutableStateOf("28") }
    var genderInput by remember { mutableStateOf("Male") }
    var heightInput by remember { mutableStateOf("170") }
    var weightInput by remember { mutableStateOf("68") }
    var dailyCalories by remember { mutableStateOf("2000") }
    var dailyWater by remember { mutableStateOf("2500") }
    var notifPrefs by remember { mutableStateOf(NotificationScheduler.getPreferences(context)) }
    var widgetPrivacyMode by remember { mutableStateOf(WidgetSnapshotStore.isPrivacyMode(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission denied. Grant it in Android Settings to receive reminders.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            NotificationScheduler.scheduleAllEnabled(context)
        }
    }
    var saveSuccess by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var contactError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profileState) {
        profileState?.let { p ->
            primaryGoal = p.primaryGoal
            dietaryPreference = p.dietaryPreference
            allergies = p.allergies
            ageInput = p.age.toString()
            genderInput = p.gender.ifBlank { "Male" }
            heightInput = p.heightCm.toInt().toString()
            weightInput = p.weightKg.toInt().toString()
            dailyCalories = p.dailyCalorieTarget.toString()
            dailyWater = p.dailyWaterTargetMl.toString()
        }
    }

    val goals = listOf(
        "Feel healthier day to day",
        "Build more consistent meals",
        "Support strength and activity",
        "Understand my nutrition",
        "Explore gradual weight management"
    )

    val diets = listOf(
        "Balanced",
        "Vegetarian",
        "Vegan",
        "Pescatarian",
        "Eggetarian",
        "Plant Forward"
    )

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .padding(bottom = 110.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = "PROFILE & SETTINGS",
                title = "Profile & Settings",
                subtitle = "Manage your biometric targets, connected wearable integrations, and security controls.",
                eyebrowColor = NourishSaffron
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Profile Identity Forest Slab
            NourishMotionSection(delayMillis = 40) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.25f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(NourishMint.copy(alpha = 0.18f))
                                    .border(1.5.dp, NourishMint, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (currentUser?.displayName ?: profileState?.displayName ?: "U").take(1).uppercase(),
                                    color = NourishMint,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                            ?: profileState?.displayName?.takeIf { it.isNotBlank() }
                                            ?: "Nourish Member",
                                        color = NourishOat,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    LiveMotionBeacon(color = NourishNeonMint, size = 5.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(NourishNeonMint)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "PRO",
                                            color = NourishDarkText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = currentUser?.email?.takeIf { it.isNotBlank() }
                                        ?: profileState?.email?.takeIf { it.isNotBlank() }
                                        ?: "Signed-in Google Account",
                                    color = NourishMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NourishCard)
                                .border(0.75.dp, NourishLine, CircleShape)
                                .padding(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Shield, contentDescription = "Verified", tint = NourishNeonMint, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val todayMeals by repository.observeMeals(todayStr).collectAsState(initial = emptyList())
                    val totalCaloriesToday = todayMeals.sumOf { it.calories }
                    val stepsLogged = dailyLog?.steps ?: 0L
                    val waterLogged = dailyLog?.waterMl ?: 0L
                    val sleepLogged = dailyLog?.sleepHours ?: 0.0

                    val stepsScore = (stepsLogged.toFloat() / 10000f).coerceIn(0f, 1f) * 25
                    val waterScore = (waterLogged.toFloat() / (profileState?.dailyWaterTargetMl ?: 2500L).toFloat()).coerceIn(0f, 1f) * 25
                    val sleepScore = (sleepLogged.toFloat() / 8.0f).coerceIn(0f, 1f) * 25
                    val mealScore = if (todayMeals.isNotEmpty()) 25f else 0f
                    val compositeHealthScore = (stepsScore + waterScore + sleepScore + mealScore).toInt().coerceIn(0, 100)
                    val pulseRecorded = dailyLog?.pulseBpm

                    // Vitals & Verified Health Score Banner
                    TonalBentoTile(
                        modifier = Modifier.fillMaxWidth(),
                        surfaceColor = NourishDeep2,
                        borderColor = NourishMint.copy(alpha = 0.25f),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                val animCompositeScore = rememberAnimatedInt(compositeHealthScore)
                                AnimatedCircularProgressRing(
                                    progress = compositeHealthScore / 100f,
                                    size = 54.dp,
                                    strokeWidth = 5.dp
                                ) {
                                    Text(
                                        text = "$animCompositeScore",
                                        color = NourishNeonMint,
                                        style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = "DAILY HABIT ADHERENCE", color = NourishMint, style = NourishEditorialEyebrow)
                                    Text(
                                        text = "$animCompositeScore / 100",
                                        color = NourishOat,
                                        style = NourishMonoMetric.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    )
                                    Text(text = "Steps, Hydration, Sleep & Meals", color = NourishNeonMint, fontSize = 10.sp)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NourishCard)
                                    .border(0.75.dp, NourishPapaya.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (pulseRecorded != null && pulseRecorded > 0) "$pulseRecorded bpm" else "Pulse: --",
                                        color = NourishOat,
                                        style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4 Mini Status Pills (Real Logs)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileMiniStat(label = "Calories", value = if (totalCaloriesToday > 0) "$totalCaloriesToday kcal" else "0 kcal", modifier = Modifier.weight(1f))
                        ProfileMiniStat(label = "Steps", value = if (stepsLogged > 0) "$stepsLogged" else "0", modifier = Modifier.weight(1f))
                        ProfileMiniStat(label = "Water", value = if (waterLogged > 0) "$waterLogged ml" else "0 ml", modifier = Modifier.weight(1f))
                        ProfileMiniStat(label = "Sleep", value = if (sleepLogged > 0) "%.1fh".format(sleepLogged) else "--", modifier = Modifier.weight(1f))
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Nutrition Profile Settings & Customization
            NourishMotionSection(delayMillis = 90) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishCard,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column {
                    Text(
                        text = "NUTRITION TARGETS & PREFERENCES",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(text = "Main Wellness Goal", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        goals.forEach { g ->
                            val isSelected = primaryGoal == g
                            val goalBg by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "settings_goal_bg"
                            )
                            val goalBorder by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishLine,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "settings_goal_border"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(goalBg)
                                    .border(0.75.dp, goalBorder, RoundedCornerShape(12.dp))
                                    .bouncyClickable { primaryGoal = g }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = g,
                                    color = if (isSelected) NourishDarkText else NourishOat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(text = "Dietary Lifestyle", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        diets.take(3).forEach { d ->
                            val isSelected = dietaryPreference == d
                            val dietBg by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "settings_diet1_$d"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(dietBg)
                                    .border(0.75.dp, if (isSelected) NourishNeonMint else NourishLine, RoundedCornerShape(10.dp))
                                    .bouncyClickable { dietaryPreference = d }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d,
                                    color = if (isSelected) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        diets.drop(3).forEach { d ->
                            val isSelected = dietaryPreference == d
                            val dietBg by animateColorAsState(
                                targetValue = if (isSelected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "settings_diet2_$d"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(dietBg)
                                    .border(0.75.dp, if (isSelected) NourishNeonMint else NourishLine, RoundedCornerShape(10.dp))
                                    .bouncyClickable { dietaryPreference = d }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d,
                                    color = if (isSelected) NourishDarkText else NourishOat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text("Allergies or Restrictions", color = NourishMuted) },
                        placeholder = { Text("e.g. Peanuts, Gluten, Lactose", color = NourishMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishNeonMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val liveTargets = remember(ageInput, genderInput, heightInput, weightInput, primaryGoal) {
                        com.example.util.ProfileMetabolicCalculator.computeDailyNutritionTargets(
                            UserProfile(
                                age = ageInput.toIntOrNull() ?: 28,
                                gender = genderInput,
                                heightCm = heightInput.toDoubleOrNull() ?: 170.0,
                                weightKg = weightInput.toDoubleOrNull() ?: 68.0,
                                primaryGoal = primaryGoal
                            )
                        )
                    }

                    Text(text = "Biometrics (Mifflin-St Jeor & BMI)", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { ageInput = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Age", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightInput,
                            onValueChange = { heightInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Height (cm)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text("Weight (kg)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Male", "Female", "Other").forEach { gOpt ->
                            val selected = genderInput.equals(gOpt, ignoreCase = true)
                            val genderBg by animateColorAsState(
                                targetValue = if (selected) NourishNeonMint else NourishDeep2,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "settings_gender_$gOpt"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(genderBg)
                                    .border(0.75.dp, if (selected) NourishNeonMint else NourishLine, RoundedCornerShape(10.dp))
                                    .bouncyClickable { genderInput = gOpt },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(gOpt, color = if (selected) NourishDarkText else NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NourishForestSlab)
                            .border(0.75.dp, NourishNeonMint.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BMI ${liveTargets.bmi} • ${liveTargets.bmiCategory}",
                                color = NourishNeonMint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "BMR ${liveTargets.bmrKcal} kcal • Rec: ${liveTargets.calorieTargetKcal} kcal / ${liveTargets.waterTargetMl} ml",
                                color = NourishOat,
                                fontSize = 10.sp
                            )
                        }
                        TextButton(
                            onClick = {
                                dailyCalories = liveTargets.calorieTargetKcal.toString()
                                dailyWater = liveTargets.waterTargetMl.toString()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Auto-Fill", color = NourishGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = dailyCalories,
                            onValueChange = { dailyCalories = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Calorie Target (kcal)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dailyWater,
                            onValueChange = { dailyWater = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Water Target (ml)", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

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

                    val saveInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (isSavingProfile) return@Button
                            scope.launch {
                                isSavingProfile = true
                                saveError = null
                                saveSuccess = false
                                try {
                                    val existing = profileState ?: UserProfile()
                                    val parsedAge = (ageInput.toIntOrNull() ?: existing.age).coerceIn(5, 120)
                                    val parsedHeight = (heightInput.toDoubleOrNull() ?: existing.heightCm).coerceIn(60.0, 260.0)
                                    val parsedWeight = (weightInput.toDoubleOrNull() ?: existing.weightKg).coerceIn(15.0, 350.0)
                                    val parsedCalories = (dailyCalories.toLongOrNull() ?: existing.dailyCalorieTarget).coerceIn(500L, 10000L)
                                    val parsedWater = (dailyWater.toLongOrNull() ?: existing.dailyWaterTargetMl).coerceIn(0L, 10000L)
                                    val resolvedName = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                        ?: existing.displayName.takeIf { it.isNotBlank() }
                                        ?: "Nourish Member"
                                    val resolvedEmail = currentUser?.email?.takeIf { it.isNotBlank() }
                                        ?: existing.email
                                    val newProfile = existing.copy(
                                        userId = currentUser?.uid ?: existing.userId,
                                        displayName = resolvedName,
                                        email = resolvedEmail,
                                        age = parsedAge,
                                        gender = genderInput.ifBlank { existing.gender },
                                        heightCm = parsedHeight,
                                        weightKg = parsedWeight,
                                        primaryGoal = primaryGoal,
                                        dietaryPreference = dietaryPreference,
                                        allergies = allergies.trim(),
                                        dailyCalorieTarget = parsedCalories,
                                        dailyWaterTargetMl = parsedWater
                                    )
                                    repository.saveUserProfile(newProfile)
                                    ageInput = parsedAge.toString()
                                    heightInput = parsedHeight.toInt().toString()
                                    weightInput = parsedWeight.toInt().toString()
                                    dailyCalories = parsedCalories.toString()
                                    dailyWater = parsedWater.toString()
                                    saveSuccess = true
                                    Toast.makeText(context, "Profile updated", Toast.LENGTH_SHORT).show()
                                } catch (e: Exception) {
                                    saveError = e.localizedMessage ?: "Failed to sync profile to cloud. Please try again."
                                } finally {
                                    isSavingProfile = false
                                }
                            }
                        },
                        enabled = !isSavingProfile,
                        interactionSource = saveInteraction,
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NourishNeonMint,
                            contentColor = NourishDarkText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(saveInteraction, enabled = !isSavingProfile)
                            .testTag("save_settings_profile")
                    ) {
                        if (saveSuccess) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Profile Synchronized to Cloud", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            Text("Update Nutrition Profile", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Settings & System Preferences inside HairlineLedgerContainer
            NourishMotionSection(delayMillis = 140) {
            HairlineLedgerContainer(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "SETTINGS & SYSTEM PREFERENCES",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Notifications, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Smart Reminders & Notifications", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (notifPrefs.globalOptOut) "All reminders opted out" else "${notifPrefs.enabledTypes.size} reminder(s) active • Quiet ${notifPrefs.quietStartHour}:00–${notifPrefs.quietEndHour}:00",
                                    color = NourishMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Switch(
                            checked = !notifPrefs.globalOptOut,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!hasPerm) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                val updated = notifPrefs.copy(globalOptOut = !enabled)
                                notifPrefs = updated
                                NotificationScheduler.savePreferences(context, updated)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NourishDarkText,
                                checkedTrackColor = NourishNeonMint
                            ),
                            modifier = Modifier.testTag("settings_notifications_master_switch")
                        )
                    }

                    AnimatedVisibility(
                        visible = !notifPrefs.globalOptOut,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(NourishDeep)
                                .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("INDIVIDUAL REMINDER TYPES", color = NourishMint, style = NourishEditorialEyebrow)
                            ReminderType.entries.forEach { type ->
                                val isTypeEnabled = type in notifPrefs.enabledTypes
                                val hour = notifPrefs.preferredHours[type] ?: type.defaultHour
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(type.title, color = NourishOat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (type == ReminderType.HYDRATION_REMINDER) "Every ${notifPrefs.hydrationFrequencyHours}h" else "Target: ${hour}:00",
                                            color = NourishMuted,
                                            style = NourishMonoMetric.copy(fontSize = 10.sp)
                                        )
                                    }
                                    Switch(
                                        checked = isTypeEnabled,
                                        onCheckedChange = { checked ->
                                            val nextSet = if (checked) notifPrefs.enabledTypes + type else notifPrefs.enabledTypes - type
                                            val updated = notifPrefs.copy(enabledTypes = nextSet)
                                            notifPrefs = updated
                                            NotificationScheduler.savePreferences(context, updated)
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = NourishDarkText,
                                            checkedTrackColor = NourishNeonMint
                                        )
                                    )
                                }
                            }

                            HairlineDivider()
                            Text("HYDRATION FREQUENCY & QUIET HOURS", color = NourishMint, style = NourishEditorialEyebrow)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(2, 3, 4).forEach { freqH ->
                                    val selected = notifPrefs.hydrationFrequencyHours == freqH
                                    val freqBg by animateColorAsState(
                                        targetValue = if (selected) NourishNeonMint else NourishCard,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "water_freq_$freqH"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(freqBg)
                                            .clickable {
                                                val updated = notifPrefs.copy(hydrationFrequencyHours = freqH)
                                                notifPrefs = updated
                                                NotificationScheduler.savePreferences(context, updated)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Water ${freqH}h", color = if (selected) NourishDarkText else NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    Triple("Quiet 22-07", 22, 7),
                                    Triple("Quiet 23-06", 23, 6),
                                    Triple("Quiet Off", 0, 0)
                                ).forEach { (label, startH, endH) ->
                                    val selected = notifPrefs.quietStartHour == startH && notifPrefs.quietEndHour == endH
                                    val quietBg by animateColorAsState(
                                        targetValue = if (selected) NourishGold else NourishCard,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "quiet_pill_$label"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(quietBg)
                                            .clickable {
                                                val updated = notifPrefs.copy(quietStartHour = startH, quietEndHour = endH)
                                                notifPrefs = updated
                                                NotificationScheduler.savePreferences(context, updated)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(label, color = if (selected) NourishDarkText else NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        }
                    }

                    HairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Widget Privacy Lock", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Hide personal steps, kcal & sleep figures on home-screen widgets", color = NourishMuted, fontSize = 10.sp)
                            }
                        }
                        Switch(
                            checked = widgetPrivacyMode,
                            onCheckedChange = { locked ->
                                widgetPrivacyMode = locked
                                WidgetSnapshotStore.setPrivacyMode(context, locked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NourishDarkText,
                                checkedTrackColor = NourishNeonMint
                            ),
                            modifier = Modifier.testTag("settings_widget_privacy_switch")
                        )
                    }

                    HairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onNavigate("health") },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Smartphone, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Health Connect & Wearables", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Synchronized steps, heart rate, sleep & workouts", color = NourishNeonMint, fontSize = 10.sp)
                            }
                        }
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(14.dp))
                    }

                    HairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onNavigate("our_approach") },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Privacy, Security & Data Sovereignty", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "HIPAA/ISO aligned encryption controls", color = NourishMuted, fontSize = 10.sp)
                            }
                        }
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(14.dp))
                    }

                    HairlineDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showHelpDialog = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.HelpOutline, contentDescription = null, tint = NourishMint, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Help & Clinical Support", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "FAQs, AI limitations & emergency guidelines", color = NourishMuted, fontSize = 10.sp)
                            }
                        }
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = NourishMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Emergency Shake & Trusted Contacts Section
            val trustedContacts by repository.observeTrustedContacts().collectAsState(initial = emptyList())
            var shakeEnabled by remember { mutableStateOf(EmergencyShakeDetector.isEnabled(context)) }
            var shakeSensitivity by remember { mutableStateOf(EmergencyShakeDetector.getSensitivity(context)) }
            var newContactName by remember { mutableStateOf("") }
            var newContactPhone by remember { mutableStateOf("") }
            val newContactRel = remember { "Family" }

            NourishMotionSection(delayMillis = 180) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishDeep2,
                borderColor = NourishPapaya.copy(alpha = 0.4f),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Default.Emergency, contentDescription = null, tint = NourishPapaya, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Shake for Emergency Assistance", color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Active while Nourish AI is open in foreground; 5s cancel window before confirmation.",
                                    color = NourishMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Switch(
                            checked = shakeEnabled,
                            onCheckedChange = { enabled ->
                                shakeEnabled = enabled
                                EmergencyShakeDetector.setEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = NourishDarkText, checkedTrackColor = NourishPapaya),
                            modifier = Modifier.testTag("settings_emergency_shake_switch")
                        )
                    }

                    AnimatedVisibility(
                        visible = shakeEnabled,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Shake Sensitivity", color = NourishMuted, fontSize = 11.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShakeSensitivity.entries.forEach { level ->
                                    val selected = shakeSensitivity == level
                                    val sensBg by animateColorAsState(
                                        targetValue = if (selected) NourishPapaya else NourishCard,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "shake_sens_${level.name}"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(sensBg)
                                            .border(0.75.dp, if (selected) NourishPapaya else NourishLine, RoundedCornerShape(10.dp))
                                            .clickable {
                                                shakeSensitivity = level
                                                EmergencyShakeDetector.setSensitivity(context, level)
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(level.name, color = if (selected) NourishDarkText else NourishOat, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onOpenEmergencyAssist,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishPapaya),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .border(0.75.dp, NourishPapaya.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .testTag("settings_open_emergency_button")
                    ) {
                        Text("Open Emergency SOS & Helplines (112 / 108)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    HairlineDivider()
                    Text("TRUSTED EMERGENCY CONTACTS (${trustedContacts.size})", color = NourishMint, style = NourishEditorialEyebrow)

                    trustedContacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishCard)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, color = NourishOat, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${contact.relationship} • ${contact.phoneNumber}",
                                    color = NourishMuted,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        contactError = null
                                        try {
                                            repository.deleteTrustedContact(contact.id)
                                        } catch (e: Exception) {
                                            contactError = e.localizedMessage ?: "Unable to remove contact."
                                        }
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Contact", tint = NourishPapaya, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newContactName,
                            onValueChange = {
                                newContactName = it
                                contactError = null
                            },
                            label = { Text("Name", color = NourishMuted, fontSize = 11.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newContactPhone,
                            onValueChange = {
                                newContactPhone = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' }.take(18)
                                contactError = null
                            },
                            label = { Text("Phone", color = NourishMuted, fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = NourishOat,
                                unfocusedTextColor = NourishOat,
                                focusedBorderColor = NourishNeonMint,
                                unfocusedBorderColor = NourishLine
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedVisibility(
                        visible = !contactError.isNullOrBlank(),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(text = contactError.orEmpty(), color = NourishPapaya, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            val name = newContactName.trim()
                            val phone = newContactPhone.trim()
                            if (name.isNotBlank() && phone.length >= 6) {
                                scope.launch {
                                    contactError = null
                                    try {
                                        repository.saveTrustedContact(
                                            TrustedContact(name = name, phoneNumber = phone, relationship = newContactRel)
                                        )
                                        newContactName = ""
                                        newContactPhone = ""
                                    } catch (e: Exception) {
                                        contactError = e.localizedMessage ?: "Unable to save trusted contact."
                                    }
                                }
                            }
                        },
                        enabled = newContactName.isNotBlank() && newContactPhone.trim().length >= 6,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Save Trusted Contact", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sign Out Button
            val signOutInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    AuthManager.signOut(credentialManager, scope)
                },
                interactionSource = signOutInteraction,
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NourishDeep2,
                    contentColor = NourishPapaya
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressScale(signOutInteraction)
                    .border(0.75.dp, NourishPapaya.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                    .testTag("sign_out_button")
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out of Nourish AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Help & Clinical Support", color = NourishOat) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Nourish AI provides evidence-aligned wellness education, meal planning, and personal metric tracking. It does not replace diagnosis or emergency medical treatment.",
                        color = NourishMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Use Nutri AI for interactive meal, macro & chronic wellness questions.\n• Use Care Hub or Emergency SOS (112 / 108) for urgent symptoms or nearby hospital lookup.",
                        color = NourishOat,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHelpDialog = false
                        onNavigate("coach")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Ask Nutri AI", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showHelpDialog = false
                        onOpenEmergencyAssist()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Emergency SOS", color = NourishPapaya, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun ProfileMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = NourishCard,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = NourishMuted, fontSize = 9.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = NourishOat,
                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}
