package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.fit.HealthConnectAvailability
import com.example.data.fit.HealthConnectRepository
import com.example.data.fit.HealthConnectSummary
import com.example.data.model.DailyLog
import com.example.data.model.WorkoutCatalogData
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutRoutine
import com.example.data.model.WorkoutSession
import com.example.data.model.YogaPose
import com.example.data.model.YogaSequence
import com.example.data.repository.NourishRepository
import com.example.ui.components.ActiveGuidedSession
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.GuidedWorkoutPlayerCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.IlluminatedPillBadge
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.OutdoorSessionDialog
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricBlue
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.util.DateUtils
import com.example.util.OutdoorSessionTracker
import com.example.util.StepTrackerManager
import com.example.util.WorkoutAudioCoach
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ActivityScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayStr = remember { DateUtils.todayString() }

    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val userWeightKg = (userProfile?.weightKg ?: 68.0).takeIf { it in 25.0..250.0 } ?: 68.0
    val todayLog by repository.observeDailyLog(todayStr).collectAsState(initial = null)
    val recentLogs by repository.observeRecentDailyLogs(14).collectAsState(initial = emptyList())
    val workoutHistory by repository.observeWorkoutSessions(30).collectAsState(initial = emptyList())

    val stepManager = remember { StepTrackerManager(context) }
    val liveSensorSteps by stepManager.liveSteps.collectAsState()
    var hasActivityPermission by remember {
        mutableStateOf(StepTrackerManager.hasActivityRecognitionPermission(context))
    }

    val healthConnectRepo = remember { HealthConnectRepository(context) }
    var hcSummary by remember { mutableStateOf<HealthConnectSummary?>(null) }
    var hcAvailability by remember { mutableStateOf(healthConnectRepo.checkAvailability()) }
    var activityError by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val outdoorTracker = remember { OutdoorSessionTracker(context) }
    var showOutdoorDialog by remember { mutableStateOf(false) }

    val audioCoach = remember { WorkoutAudioCoach(context) }
    var activeSession by remember { mutableStateOf<ActiveGuidedSession?>(null) }
    BackHandler(enabled = activeSession != null) {
        activeSession = null
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Workouts, 1 = Yoga, 2 = History
    var selectedWorkoutCat by remember { mutableStateOf("All") }
    var selectedDifficulty by remember { mutableStateOf<WorkoutDifficulty?>(null) }
    var selectedYogaCat by remember { mutableStateOf("All") }
    var showRewardDialog by remember { mutableStateOf(false) }

    fun syncTelemetryNow() {
        scope.launch {
            activityError = null
            try {
                val hc = if (healthConnectRepo.checkAvailability() == HealthConnectAvailability.AVAILABLE &&
                    healthConnectRepo.hasStepsPermission()
                ) {
                    healthConnectRepo.syncHealthData().also { hcSummary = it }
                } else null

                val merged = HealthConnectRepository.mergeDailySteps(
                    cloudSteps = todayLog?.steps ?: 0L,
                    healthConnectSteps = hc?.takeIf { it.isSuccess }?.steps,
                    sensorSteps = liveSensorSteps
                )
                if (merged > (todayLog?.steps ?: 0L) || hc?.avgHeartRateBpm != null) {
                    repository.syncHealthTelemetryLog(
                        dateStr = todayStr,
                        steps = merged,
                        pulse = hc?.avgHeartRateBpm,
                        sleepHours = hc?.sleepHours,
                        distanceMeters = hc?.distanceMeters,
                        activeCaloriesBurned = hc?.caloriesBurned?.toInt(),
                        currentLog = todayLog
                    )
                }
            } catch (e: Exception) {
                activityError = e.localizedMessage ?: "Failed syncing activity telemetry."
            }
        }
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPermission = granted
        if (granted) {
            stepManager.startListening()
        } else {
            activityError = "Activity Recognition permission denied. Grant it in settings or sync via Health Connect."
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectRepository.createPermissionsContract()
    ) { granted ->
        if (granted.isNotEmpty()) syncTelemetryNow()
    }

    DisposableEffect(hasActivityPermission) {
        if (hasActivityPermission) {
            stepManager.startListening()
        }
        onDispose {
            stepManager.stopListening()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            audioCoach.shutdown()
            outdoorTracker.stopSession()
        }
    }

    LaunchedEffect(todayStr) {
        hcAvailability = healthConnectRepo.checkAvailability()
        syncTelemetryNow()
    }

    val steps = HealthConnectRepository.mergeDailySteps(
        cloudSteps = todayLog?.steps ?: 0L,
        healthConnectSteps = hcSummary?.takeIf { it.isSuccess }?.steps,
        sensorSteps = liveSensorSteps
    )
    val distanceMeters = maxOf(
        hcSummary?.distanceMeters ?: 0.0,
        todayLog?.distanceMeters ?: 0.0,
        com.example.util.ProfileMetabolicCalculator.computeDistanceMeters(
            steps = steps,
            healthConnectDistanceMeters = hcSummary?.distanceMeters,
            profile = userProfile
        )
    )
    val distanceKm = String.format(Locale.getDefault(), "%.1f", distanceMeters / 1000.0)
    val caloriesBurned = maxOf(
        todayLog?.activeCaloriesBurned ?: 0,
        com.example.util.ProfileMetabolicCalculator.computeActiveCaloriesKcal(
            steps = steps,
            distanceMeters = distanceMeters,
            profile = userProfile,
            healthConnectBurnKcal = hcSummary?.caloriesBurned
        )
    )
    val activeMinutes = maxOf(
        (todayLog?.activeMinutes ?: 0).toLong(),
        if (steps > 0L) (steps / 130L).coerceAtLeast(1L) else 0L
    )

    val logsByDate = remember(recentLogs, steps, todayStr) {
        val map = recentLogs.associateBy { it.date }.toMutableMap()
        if (steps > 0L) {
            map[todayStr] = (map[todayStr] ?: DailyLog(date = todayStr)).copy(steps = steps)
        }
        map
    }
    val activeStreak = remember(logsByDate) {
        val recentDates = DateUtils.lastNDays(14).reversed()
        var streak = 0
        for ((index, dateKey) in recentDates.withIndex()) {
            val daySteps = logsByDate[dateKey]?.steps ?: 0L
            if (daySteps > 0L) {
                streak++
            } else if (index > 0) {
                break
            }
        }
        streak
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp)
        ) {
            // Top Editorial Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onNavigate("dashboard") },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NourishCard)
                            .border(0.75.dp, NourishLine, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NourishOat,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiveMotionBeacon(color = NourishSaffron, size = 5.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MOVEMENT STUDIO",
                                color = NourishSaffron,
                                style = NourishEditorialEyebrow
                            )
                        }
                        Text(
                            text = "Fitness & Yoga",
                            color = NourishOat,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                IlluminatedPillBadge(
                    text = when {
                        hcSummary?.isSuccess == true -> "IMPORTED"
                        liveSensorSteps != null && hasActivityPermission -> "MEASURED"
                        else -> "CLOUD LOG"
                    },
                    accentColor = NourishNeonMint,
                    showPulseDot = liveSensorSteps != null && hasActivityPermission
                )
            }

            // Editorial Title + Permissions Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                EditorialSectionHeader(
                    eyebrow = "GUIDED STUDIO",
                    title = "Guided Fitness &\nYoga Studio",
                    subtitle = "Interactive timers, safe voice cues, GPS walks & workout history.",
                    eyebrowColor = NourishElectricTeal
                )

                AnimatedVisibility(
                    visible = statusBanner != null,
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishNeonMint.copy(alpha = 0.12f))
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(statusBanner ?: "", color = NourishNeonMint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                AnimatedVisibility(
                    visible = activityError != null,
                    enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                    exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishPapaya.copy(alpha = 0.12f))
                                .border(0.75.dp, NourishPapaya.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(activityError ?: "", color = NourishPapaya, fontSize = 11.sp)
                        }
                    }
                }

                if ((!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ||
                    (hcAvailability == HealthConnectAvailability.AVAILABLE && hcSummary?.isSuccess != true)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val stepPermInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                                interactionSource = stepPermInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishMint),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScale(stepPermInteraction)
                                    .border(0.75.dp, NourishMint.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            ) {
                                Text("Enable Step Sensor", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (hcAvailability == HealthConnectAvailability.AVAILABLE && hcSummary?.isSuccess != true) {
                            val hcPermInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = { hcPermissionLauncher.launch(HealthConnectRepository.READ_PERMISSIONS) },
                                interactionSource = hcPermInteraction,
                                colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishElectricTeal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScale(hcPermInteraction)
                                    .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            ) {
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Health Connect", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Telemetry Forest Bento Slab with Animated Step Ring & 7-Day Activity Chart
            val animatedSteps = rememberAnimatedInt(target = steps.toInt())
            val animatedBurnedKcal = rememberAnimatedInt(target = caloriesBurned)
            val animatedActiveMin = rememberAnimatedInt(target = activeMinutes.toInt())
            val stepFraction = (steps.toFloat() / 10000f).coerceIn(0f, 1f)
            val last7Dates = remember(todayStr) { DateUtils.lastNDays(7) }
            var selectedActivityDayIndex by remember { mutableIntStateOf(6) }

            NourishMotionSection(delayMillis = 30) {
                TonalBentoTile(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishNeonMint.copy(alpha = 0.25f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AnimatedCircularProgressRing(
                                progress = stepFraction,
                                size = 94.dp,
                                strokeWidth = 8.dp,
                                trackColor = NourishDeep,
                                gradientColors = listOf(NourishNeonMint, NourishElectricTeal)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${(stepFraction * 100).toInt()}%",
                                        color = NourishNeonMint,
                                        style = NourishMonoMetric.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "of 10k",
                                        color = NourishMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ActivityStatPill(value = "$animatedSteps", unit = "Steps", color = NourishNeonMint, icon = Icons.Default.DirectionsWalk)
                                    ActivityStatPill(value = "~$animatedBurnedKcal", unit = "Est. kcal", color = NourishPapaya, icon = Icons.Default.LocalFireDepartment)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ActivityStatPill(value = "$animatedActiveMin", unit = "Active min", color = NourishMint, icon = Icons.Default.Timer)
                                    ActivityStatPill(value = distanceKm, unit = "km", color = NourishElectricTeal, icon = Icons.Default.DirectionsRun)
                                }
                            }
                        }

                        // Interactive 7-Day Step Consistency Chart (real logsByDate)
                        val chartSteps = last7Dates.map { logsByDate[it]?.steps ?: 0L }
                        val maxStep = chartSteps.maxOrNull()?.coerceAtLeast(1000L) ?: 10000L
                        val selectedIdx = selectedActivityDayIndex.coerceIn(0, last7Dates.lastIndex)
                        val selDate = last7Dates[selectedIdx]
                        val selSteps = chartSteps[selectedIdx]

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(NourishDeep.copy(alpha = 0.50f))
                                .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("7-DAY MOVEMENT", color = NourishElectricTeal, style = NourishEditorialEyebrow.copy(fontSize = 9.sp))
                                Text(
                                    text = "$selDate · $selSteps steps",
                                    color = NourishOat,
                                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                last7Dates.forEachIndexed { idx, dateStr ->
                                    val daySteps = chartSteps[idx]
                                    val barRatio = (daySteps.toFloat() / maxStep.toFloat()).coerceIn(0.06f, 1f)
                                    val animBar = rememberAnimatedProgress(barRatio)
                                    val isSelected = idx == selectedIdx
                                    val dayColor by animateColorAsState(
                                        targetValue = when {
                                            isSelected -> NourishNeonMint
                                            daySteps >= 8000L -> NourishElectricTeal.copy(alpha = 0.72f)
                                            daySteps > 0L -> NourishMint.copy(alpha = 0.45f)
                                            else -> NourishLine
                                        },
                                        animationSpec = androidx.compose.animation.core.tween(220),
                                        label = "act_bar_$idx"
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedActivityDayIndex = idx }
                                            .padding(top = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.58f)
                                                .height((46.dp * animBar).coerceAtLeast(4.dp))
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(dayColor)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = dateStr.takeLast(2),
                                            color = if (isSelected) NourishNeonMint else NourishMuted,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // GPS Walk / Run + Streak Quick Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val gpsInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { showOutdoorDialog = true },
                    interactionSource = gpsInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = NourishElectricBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .pressScale(gpsInteraction)
                        .testTag("activity_gps_walk_button")
                ) {
                    Icon(imageVector = Icons.Default.DirectionsRun, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GPS Walk / Run", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                val streakInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { showRewardDialog = true },
                    interactionSource = streakInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(streakInteraction)
                        .border(0.75.dp, NourishGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${activeStreak}d Streak",
                        style = NourishMonoMetric.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    )
                }
            }

            // Active Guided Workout / Yoga Player
            AnimatedVisibility(
                visible = activeSession != null,
                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
            ) {
                activeSession?.let { session ->
                    Column {
                        Spacer(modifier = Modifier.height(14.dp))
                        GuidedWorkoutPlayerCard(
                            session = session,
                            audioCoach = audioCoach,
                            userWeightKg = userWeightKg,
                            onDismiss = { activeSession = null },
                            onFinishSession = { summary ->
                                activeSession = null
                                scope.launch {
                                    activityError = null
                                    try {
                                        repository.saveWorkoutSession(
                                            WorkoutSession(
                                                date = todayStr,
                                                title = summary.title,
                                                category = summary.category,
                                                difficulty = summary.difficulty,
                                                durationSeconds = summary.durationSeconds,
                                                completedExercises = summary.completedExercises,
                                                totalExercises = summary.totalExercises,
                                                estimatedCaloriesKcal = summary.estimatedCaloriesKcal,
                                                provenance = "ESTIMATED",
                                                notes = summary.notes
                                            )
                                        )
                                        val addedMins = (summary.durationSeconds / 60L).toInt()
                                            .coerceAtLeast(if (summary.completedExercises > 0) 1 else 0)
                                        repository.logOutdoorSession(
                                            dateStr = todayStr,
                                            addedDistanceMeters = 0.0,
                                            addedActiveMinutes = addedMins,
                                            addedActiveCalories = summary.estimatedCaloriesKcal,
                                            currentLog = todayLog
                                        )
                                        statusBanner = "Saved \"${summary.title}\" (${summary.completedExercises}/${summary.totalExercises} steps • ~${summary.estimatedCaloriesKcal} kcal Est.)."
                                        selectedTab = 2
                                    } catch (e: Exception) {
                                        activityError = e.localizedMessage ?: "Failed saving workout session."
                                    }
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Segmented Tabs: Workouts | Yoga | History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishLine, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple(0, "Workouts", Icons.Default.FitnessCenter),
                    Triple(1, "Yoga Studio", Icons.Default.SelfImprovement),
                    Triple(2, "History (${workoutHistory.size})", Icons.Default.History)
                ).forEach { (idx, label, icon) ->
                    val active = selectedTab == idx
                    val tabBg by animateColorAsState(
                        targetValue = if (active) NourishNeonMint else Color.Transparent,
                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                        label = "activity_tab_bg_$idx"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tabBg)
                            .bouncyClickable { selectedTab = idx }
                            .testTag(
                                when (idx) {
                                    0 -> "activity_tab_workouts"
                                    1 -> "activity_tab_yoga"
                                    else -> "activity_tab_history"
                                }
                            )
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) NourishDarkText else NourishMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            color = if (active) NourishDarkText else NourishOat,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(NourishMotion.standardTween(NourishMotion.StandardMs)) togetherWith
                        fadeOut(NourishMotion.standardTween(NourishMotion.FastMs))
                },
                label = "activity_tab_content"
            ) { currentTab ->
                when (currentTab) {
                    0 -> WorkoutsCatalogSection(
                        selectedCategory = selectedWorkoutCat,
                        onCategorySelected = { selectedWorkoutCat = it },
                        selectedDifficulty = selectedDifficulty,
                        onDifficultySelected = { selectedDifficulty = it },
                        userWeightKg = userWeightKg,
                        onStartRoutine = { routine ->
                            statusBanner = null
                            activeSession = ActiveGuidedSession.Workout(routine)
                        }
                    )
                    1 -> YogaCatalogSection(
                        selectedCategory = selectedYogaCat,
                        onCategorySelected = { selectedYogaCat = it },
                        userWeightKg = userWeightKg,
                        onStartSequence = { sequence ->
                            statusBanner = null
                            activeSession = ActiveGuidedSession.Yoga(sequence)
                        },
                        onStartSinglePose = { pose ->
                            statusBanner = null
                            activeSession = ActiveGuidedSession.Yoga(
                                YogaSequence(
                                    id = "single_${pose.id}",
                                    title = "${pose.englishName} Focus",
                                    category = pose.category,
                                    difficulty = pose.difficulty,
                                    focusNote = pose.alignmentCue,
                                    emoji = "🧘",
                                    poses = listOf(pose)
                                )
                            )
                        }
                    )
                    else -> WorkoutHistorySection(
                        sessions = workoutHistory,
                        onStartRecommended = {
                            selectedTab = 0
                            activeSession = ActiveGuidedSession.Workout(WorkoutCatalogData.routines.first())
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ask AI Fitness Coach Shortcut
            TonalBentoTile(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                surfaceColor = NourishForestSlab,
                borderColor = NourishNeonMint.copy(alpha = 0.25f),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NUTRI MOVEMENT COACH", color = NourishNeonMint, style = NourishEditorialEyebrow)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Ask about form, soreness, or recovery fuel",
                            color = NourishOat,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val askCoachInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("coach") },
                        interactionSource = askCoachInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(askCoachInteraction)
                    ) {
                        Text("Ask Coach", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showOutdoorDialog) {
        OutdoorSessionDialog(
            tracker = outdoorTracker,
            userWeightKg = userWeightKg,
            onDismiss = { showOutdoorDialog = false },
            onSaveSession = { distMeters, activeMins, estKcal ->
                showOutdoorDialog = false
                scope.launch {
                    activityError = null
                    try {
                        repository.logOutdoorSession(
                            dateStr = todayStr,
                            addedDistanceMeters = distMeters,
                            addedActiveMinutes = activeMins,
                            addedActiveCalories = estKcal,
                            currentLog = todayLog
                        )
                        repository.saveWorkoutSession(
                            WorkoutSession(
                                date = todayStr,
                                title = "Outdoor GPS Walk / Run",
                                category = "Walking & Running",
                                difficulty = "Custom",
                                durationSeconds = (activeMins * 60L).coerceAtLeast(60L),
                                completedExercises = 1,
                                totalExercises = 1,
                                estimatedCaloriesKcal = estKcal,
                                provenance = "GPS + PROFILE ESTIMATE",
                                distanceMeters = distMeters,
                                notes = "Outdoor tracked distance ${String.format(Locale.getDefault(), "%.2f km", distMeters / 1000.0)}"
                            )
                        )
                        statusBanner = "Saved outdoor GPS session (${String.format(Locale.getDefault(), "%.2f km", distMeters / 1000.0)})."
                    } catch (e: Exception) {
                        activityError = e.localizedMessage ?: "Failed saving outdoor session."
                    }
                }
            }
        )
    }

    if (showRewardDialog) {
        AlertDialog(
            onDismissRequest = { showRewardDialog = false },
            containerColor = NourishDeep2,
            title = {
                Text(
                    text = if (activeStreak >= 7) "Streak Milestone Unlocked" else "Activity Milestone",
                    color = NourishOat,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (activeStreak >= 7) {
                        "Verified $activeStreak consecutive active days from your movement logs."
                    } else {
                        "Current verified streak: $activeStreak day(s). Log movement across 7 consecutive days to unlock the milestone."
                    },
                    color = NourishMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showRewardDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun WorkoutsCatalogSection(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    selectedDifficulty: WorkoutDifficulty?,
    onDifficultySelected: (WorkoutDifficulty?) -> Unit,
    userWeightKg: Double,
    onStartRoutine: (WorkoutRoutine) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkoutCatalogData.workoutCategories.forEach { cat ->
                val active = cat == selectedCategory
                val pillBg by animateColorAsState(
                    targetValue = if (active) NourishNeonMint else NourishCard,
                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                    label = "workout_cat_$cat"
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(pillBg)
                        .border(0.75.dp, if (active) NourishNeonMint else NourishLine, RoundedCornerShape(99.dp))
                        .bouncyClickable { onCategorySelected(cat) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat, color = if (active) NourishDarkText else NourishOat, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                null to "All Levels",
                WorkoutDifficulty.BEGINNER to "Beginner",
                WorkoutDifficulty.INTERMEDIATE to "Intermediate",
                WorkoutDifficulty.ADVANCED to "Advanced"
            ).forEach { (diff, label) ->
                val active = selectedDifficulty == diff
                val diffBg by animateColorAsState(
                    targetValue = if (active) NourishMint.copy(alpha = 0.18f) else Color.Transparent,
                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                    label = "workout_diff_$label"
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(diffBg)
                        .border(0.75.dp, if (active) NourishMint else NourishLine, RoundedCornerShape(99.dp))
                        .bouncyClickable { onDifficultySelected(diff) }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (active) NourishNeonMint else NourishMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val filteredRoutines = remember(selectedCategory, selectedDifficulty) {
            WorkoutCatalogData.routines.filter { rt ->
                (selectedCategory == "All" || rt.category == selectedCategory || rt.exercises.any { it.category == selectedCategory }) &&
                    (selectedDifficulty == null || rt.difficulty == selectedDifficulty)
            }
        }

        val filteredExercises = remember(selectedCategory, selectedDifficulty) {
            WorkoutCatalogData.exercises.filter { ex ->
                (selectedCategory == "All" || ex.category == selectedCategory) &&
                    (selectedDifficulty == null || ex.difficulty == selectedDifficulty)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "GUIDED ROUTINES (${filteredRoutines.size})",
                color = NourishSaffron,
                style = NourishEditorialEyebrow
            )
            filteredRoutines.forEach { routine ->
                val estKcal = routine.estimateCaloriesKcal(userWeightKg)
                TonalBentoTile(
                    modifier = Modifier
                        .fillMaxWidth(),
                    surfaceColor = NourishCard,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onStartRoutine(routine) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(routine.emoji, fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(routine.title, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(routine.description, color = NourishMuted, fontSize = 11.sp, lineHeight = 15.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${routine.difficulty.label} • ${routine.totalDurationMinutes} min • ${routine.exercises.size} moves • Est. ~$estKcal kcal",
                                color = NourishMint,
                                style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(NourishNeonMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Start ${routine.title}", tint = NourishDarkText)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "INDIVIDUAL EXERCISE LIBRARY (${filteredExercises.size})",
                color = NourishMint,
                style = NourishEditorialEyebrow
            )
            HairlineLedgerContainer(cornerRadius = 18.dp) {
                filteredExercises.forEachIndexed { index, ex ->
                    if (index > 0) HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable {
                                onStartRoutine(
                                    WorkoutRoutine(
                                        id = "single_${ex.id}",
                                        title = ex.name,
                                        category = ex.category,
                                        difficulty = ex.difficulty,
                                        description = ex.instructions,
                                        emoji = "⚡",
                                        exercises = listOf(ex)
                                    )
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${ex.difficulty.label} • ${ex.durationSec}s work / ${ex.restSec}s rest • ${ex.targetMuscles}",
                                color = NourishMint,
                                style = NourishMonoMetric.copy(fontSize = 10.sp)
                            )
                            Text(ex.safetyGuidance, color = NourishMuted, fontSize = 10.sp)
                        }
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Practice ${ex.name}", tint = NourishNeonMint)
                    }
                }
            }
        }
    }
}

@Composable
private fun YogaCatalogSection(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    userWeightKg: Double,
    onStartSequence: (YogaSequence) -> Unit,
    onStartSinglePose: (YogaPose) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkoutCatalogData.yogaCategories.forEach { cat ->
                val active = cat == selectedCategory
                val yogaPillBg by animateColorAsState(
                    targetValue = if (active) NourishViolet else NourishCard,
                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                    label = "yoga_cat_$cat"
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(yogaPillBg)
                        .border(0.75.dp, if (active) NourishLavender else NourishLine, RoundedCornerShape(99.dp))
                        .bouncyClickable { onCategorySelected(cat) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat, color = NourishOat, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val sequences = remember(selectedCategory) {
            WorkoutCatalogData.yogaSequences.filter { seq ->
                selectedCategory == "All" || seq.category == selectedCategory || seq.poses.any { it.category == selectedCategory }
            }
        }
        val poses = remember(selectedCategory) {
            WorkoutCatalogData.yogaPoses.filter { pose ->
                selectedCategory == "All" || pose.category == selectedCategory
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "GUIDED YOGA SEQUENCES (${sequences.size})",
                color = NourishLavender,
                style = NourishEditorialEyebrow
            )
            sequences.forEach { seq ->
                val estKcal = seq.estimateCaloriesKcal(userWeightKg)
                TonalBentoTile(
                    modifier = Modifier
                        .fillMaxWidth(),
                    surfaceColor = NourishCard,
                    borderColor = NourishLavender.copy(alpha = 0.35f),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onStartSequence(seq) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(seq.emoji, fontSize = 26.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(seq.title, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(seq.focusNote, color = NourishMuted, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${seq.difficulty.label} • ${seq.totalDurationMinutes} min • ${seq.poses.size} poses • Est. ~$estKcal kcal",
                                color = NourishLavender,
                                style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(NourishLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Start ${seq.title}", tint = NourishDarkText)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "YOGA POSE ENCYCLOPEDIA (${poses.size} POSES)",
                color = NourishMint,
                style = NourishEditorialEyebrow
            )
            HairlineLedgerContainer(cornerRadius = 18.dp) {
                poses.forEachIndexed { index, pose ->
                    if (index > 0) HairlineDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyClickable { onStartSinglePose(pose) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pose.englishName} (${pose.sanskritName})",
                                color = NourishOat,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${pose.durationSec}s • ${pose.difficulty.label}",
                                color = NourishLavender,
                                style = NourishMonoMetric.copy(fontSize = 10.sp)
                            )
                        }
                        Text("Alignment: ${pose.alignmentCue}", color = NourishMint, fontSize = 11.sp)
                        Text("Breathing: ${pose.breathingCue}", color = NourishElectricTeal, fontSize = 10.sp)
                        Text("Beginner Mod: ${pose.beginnerModification}", color = NourishGold, fontSize = 10.sp)
                        Text("Precautions: ${pose.precautions}", color = NourishPapaya, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkoutHistorySection(
    sessions: List<WorkoutSession>,
    onStartRecommended: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val totalMinutes = (sessions.sumOf { it.durationSeconds } / 60L).toInt()
        val totalMoves = sessions.sumOf { it.completedExercises }
        TonalBentoTile(
            modifier = Modifier.fillMaxWidth(),
            surfaceColor = NourishCard,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${sessions.size}",
                        color = NourishNeonMint,
                        style = NourishMonoMetric.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    )
                    Text("Sessions", color = NourishMuted, fontSize = 10.sp)
                }
                Column {
                    Text(
                        text = "$totalMinutes min",
                        color = NourishOat,
                        style = NourishMonoMetric.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    )
                    Text("Guided Time", color = NourishMuted, fontSize = 10.sp)
                }
                Column {
                    Text(
                        text = "$totalMoves",
                        color = NourishElectricTeal,
                        style = NourishMonoMetric.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    )
                    Text("Steps Done", color = NourishMuted, fontSize = 10.sp)
                }
            }
        }

        if (sessions.isEmpty()) {
            TonalBentoTile(
                modifier = Modifier.fillMaxWidth(),
                surfaceColor = NourishDeep2,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No completed workouts recorded yet", color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Sessions are only logged once you actively train and finish steps—never auto-logged when browsing.",
                        color = NourishMuted,
                        fontSize = 11.sp
                    )
                    val startRecInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onStartRecommended,
                        interactionSource = startRecInteraction,
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(startRecInteraction)
                    ) {
                        Text("Start Morning Mobility", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            HairlineLedgerContainer(cornerRadius = 18.dp) {
                sessions.forEachIndexed { index, item ->
                    if (index > 0) HairlineDivider()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.title, color = NourishOat, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(item.date, color = NourishMuted, style = NourishMonoMetric.copy(fontSize = 10.sp))
                        }
                        Text(
                            text = "${item.category} • ${item.completedExercises}/${item.totalExercises} moves • ${item.durationSeconds}s • Est. ~${item.estimatedCaloriesKcal} kcal (${item.provenance})",
                            color = NourishMint,
                            style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        )
                        if (item.notes.isNotBlank()) {
                            Text(item.notes, color = NourishMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityStatPill(
    value: String,
    unit: String,
    color: Color,
    icon: ImageVector
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = NourishOat,
            style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
        )
        Text(unit, color = NourishMuted, fontSize = 10.sp)
    }
}
