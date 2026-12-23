package com.example.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.fit.HealthConnectAvailability
import com.example.data.fit.HealthConnectRepository
import com.example.data.fit.HealthConnectSummary
import com.example.data.fit.HealthConnectSyncWorker
import com.example.data.model.DailyLog
import com.example.data.model.MetricProvenance
import com.example.data.model.ProvenanceBadge
import com.example.data.repository.NourishRepository
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.components.WaterIntakeTrackerCard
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
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberBreathingScale
import com.example.util.DateUtils
import com.example.util.StepTrackerManager
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun HealthScreen(
    repository: NourishRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayStr = remember { DateUtils.todayString() }
    val todayLog by repository.observeDailyLog(todayStr).collectAsState(initial = null)
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    var waterErrorMessage by remember { mutableStateOf<String?>(null) }
    var healthErrorMessage by remember { mutableStateOf<String?>(null) }

    val healthConnectRepo = remember { HealthConnectRepository(context) }
    val stepManager = remember { StepTrackerManager(context) }
    val sensorLiveSteps by stepManager.liveSteps.collectAsState()
    val isSensorAvailable by stepManager.isSensorAvailable.collectAsState()
    var hasActivityPermission by remember {
        mutableStateOf(StepTrackerManager.hasActivityRecognitionPermission(context))
    }

    var hcAvailability by remember { mutableStateOf(healthConnectRepo.checkAvailability()) }
    var hcSummary by remember { mutableStateOf<HealthConnectSummary?>(null) }
    var isSyncingHc by remember { mutableStateOf(false) }

    fun syncHealthConnectNow() {
        scope.launch {
            isSyncingHc = true
            healthErrorMessage = null
            try {
                hcAvailability = healthConnectRepo.checkAvailability()
                val summary = healthConnectRepo.syncHealthData()
                hcSummary = summary
                if (summary.isSuccess) {
                    repository.syncHealthTelemetryLog(
                        dateStr = todayStr,
                        steps = summary.steps,
                        pulse = summary.avgHeartRateBpm,
                        sleepHours = summary.sleepHours,
                        distanceMeters = summary.distanceMeters,
                        activeCaloriesBurned = summary.caloriesBurned.toInt(),
                        currentLog = todayLog
                    )
                    HealthConnectSyncWorker.triggerImmediateSync(context)
                }
            } catch (e: Exception) {
                healthErrorMessage = e.localizedMessage ?: "Failed to sync Health Connect data."
            } finally {
                isSyncingHc = false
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
            healthErrorMessage = "Motion permission denied. Live hardware step tracking is paused, but Health Connect & manual logs remain available."
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectRepository.createPermissionsContract()
    ) { grantedPerms ->
        if (grantedPerms.isNotEmpty()) {
            syncHealthConnectNow()
        } else {
            healthErrorMessage = "Health Connect permissions were not granted."
        }
    }

    DisposableEffect(hasActivityPermission) {
        if (hasActivityPermission) {
            stepManager.startListening()
        }
        onDispose {
            stepManager.stopListening()
        }
    }

    LaunchedEffect(todayStr) {
        hcAvailability = healthConnectRepo.checkAvailability()
        if (hcAvailability == HealthConnectAvailability.AVAILABLE && healthConnectRepo.hasStepsPermission()) {
            syncHealthConnectNow()
        }
    }

    val currentSteps = HealthConnectRepository.mergeDailySteps(
        cloudSteps = todayLog?.steps ?: 0L,
        healthConnectSteps = hcSummary?.takeIf { it.isSuccess }?.steps,
        googleFitSteps = null,
        sensorSteps = sensorLiveSteps
    )
    val currentPulse: Int? = todayLog?.pulseBpm ?: hcSummary?.avgHeartRateBpm
    val currentSleep: Double = todayLog?.sleepHours?.takeIf { it > 0.0 }
        ?: hcSummary?.sleepHours
        ?: 0.0
    var currentMood by remember(todayLog) { mutableStateOf(todayLog?.mood ?: "Balanced") }

    val moods = listOf("Great 🌟", "Good ✨", "Balanced 🌿", "Tired 🌙", "Reflective 💭")

    val isHcConnected = hcAvailability == HealthConnectAvailability.AVAILABLE && hcSummary?.isSuccess == true

    val heartPulse = rememberBreathingScale(minScale = 0.92f, maxScale = 1.08f, durationMillis = 1100)

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .padding(bottom = 112.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveMotionBeacon(color = NourishNeonMint, size = 6.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CONNECTED WELLNESS",
                            color = NourishNeonMint,
                            style = NourishEditorialEyebrow
                        )
                    }
                    if (isHcConnected) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NourishForestSlab)
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LiveMotionBeacon(color = NourishNeonMint, size = 5.dp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "LIVE SYNC",
                                    color = NourishNeonMint,
                                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your health, in context.",
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Bring Health Connect, device pedometer steps, rest, and hydration check-ins together.",
                    color = NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            AnimatedVisibility(
                visible = healthErrorMessage != null,
                enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    TonalBentoTile(
                        surfaceColor = NourishPapaya.copy(alpha = 0.14f),
                        borderColor = NourishPapaya.copy(alpha = 0.45f),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("health_error_banner")
                    ) {
                        Text(text = healthErrorMessage ?: "", color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Device Integration Status Hub (Matte Forest Slab)
            val statusBadgeText = when {
                isHcConnected -> "CONNECTED"
                hcAvailability == HealthConnectAvailability.AVAILABLE -> "PERMISSIONS"
                hcAvailability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> "UPDATE"
                isSensorAvailable && hasActivityPermission -> "SENSOR LIVE"
                else -> "MANUAL"
            }
            val subtitleText = when {
                isHcConnected -> hcSummary?.statusMessage ?: "Synced via Health Connect"
                hcAvailability == HealthConnectAvailability.AVAILABLE ->
                    "Tap Grant & Sync to read steps, heart rate, and sleep from Health Connect"
                hcAvailability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                    "Install or update Health Connect from Play Store"
                isSensorAvailable && hasActivityPermission ->
                    "Hardware TYPE_STEP_COUNTER active"
                else -> "Grant motion permission or log steps directly below"
            }

            NourishMotionSection(delayMillis = 30) {
                TonalBentoTile(
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishNeonMint.copy(alpha = 0.28f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NourishGold.copy(alpha = 0.14f))
                                    .border(0.75.dp, NourishGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = NourishGold,
                                    modifier = Modifier.size(22.dp).scale(heartPulse)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Android Health Connect", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                                Text(text = subtitleText, color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NourishDeep.copy(alpha = 0.72f))
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(text = statusBadgeText, color = NourishNeonMint, style = NourishEditorialEyebrow.copy(fontSize = 9.sp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hcAvailability == HealthConnectAvailability.AVAILABLE) {
                            val hcSyncInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    if (isHcConnected || hcSummary?.hasPermissions == true) {
                                        syncHealthConnectNow()
                                    } else {
                                        hcPermissionLauncher.launch(HealthConnectRepository.READ_PERMISSIONS)
                                    }
                                },
                                interactionSource = hcSyncInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NourishNeonMint,
                                    contentColor = NourishDarkText
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScale(hcSyncInteraction)
                                    .testTag("health_connect_sync_button")
                            ) {
                                if (isSyncingHc) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NourishDarkText)
                                } else {
                                    Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isHcConnected) "Sync Health Connect" else "Grant & Sync",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (hcAvailability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
                            val hcUpdateInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    try {
                                        context.startActivity(healthConnectRepo.buildInstallOrUpdateIntent())
                                    } catch (e: Exception) {
                                        healthErrorMessage = "Unable to open Play Store for Health Connect."
                                    }
                                },
                                interactionSource = hcUpdateInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = NourishGold, contentColor = NourishDarkText),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScale(hcUpdateInteraction)
                            ) {
                                Text("Install / Update Health Connect", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val actPermInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                },
                                interactionSource = actPermInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NourishDeep,
                                    contentColor = NourishMint
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .pressScale(actPermInteraction)
                                    .border(0.75.dp, NourishMint.copy(alpha = 0.4f), CircleShape)
                                    .testTag("health_activity_permission_button")
                            ) {
                                Text("Enable Step Sensor", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metrics Grid
            val hrProv = when {
                hcSummary?.heartRateDetail != null -> MetricProvenance.IMPORTED
                todayLog?.pulseBpm != null -> MetricProvenance.MANUAL
                else -> MetricProvenance.UNAVAILABLE
            }
            val hrDetailText = hcSummary?.heartRateDetail?.let { hr ->
                val range = if (hr.minBpm != null && hr.maxBpm != null) "${hr.minBpm}–${hr.maxBpm} bpm · " else ""
                val origin = hr.originPackage?.let { HealthConnectRepository.shortPackageLabel(it) } ?: "Health Connect"
                "${range}${hr.sampleCount} samples ($origin)"
            } ?: when {
                todayLog?.pulseBpm != null -> "Recorded in daily log"
                else -> "No samples today"
            }

            val sleepProv = when {
                hcSummary?.sleepDetail != null && (hcSummary?.sleepDetail?.totalHours ?: 0.0) > 0.0 -> MetricProvenance.IMPORTED
                (todayLog?.sleepHours ?: 0.0) > 0.0 -> MetricProvenance.MANUAL
                else -> MetricProvenance.UNAVAILABLE
            }
            val sleepDetailText = hcSummary?.sleepDetail?.let { sd ->
                val window = if (!sd.bedTimeLabel.isNullOrBlank() && !sd.wakeTimeLabel.isNullOrBlank()) {
                    "${sd.bedTimeLabel} → ${sd.wakeTimeLabel}"
                } else {
                    "${sd.sessionCount} session(s)"
                }
                if (sd.stageMinutes.isNotEmpty()) {
                    val stagesSummary = sd.stageMinutes.entries.joinToString(", ") { "${it.key} ${it.value}m" }
                    "$window · $stagesSummary"
                } else {
                    window
                }
            } ?: when {
                (todayLog?.sleepHours ?: 0.0) > 0.0 -> "Logged duration"
                else -> "Tap Sleep screen to log"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HealthMetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Favorite,
                    title = "Resting Heart Rate",
                    value = currentPulse?.toString() ?: "--",
                    unit = if (currentPulse != null) "bpm" else "",
                    status = hrDetailText,
                    provenance = hrProv,
                    color = NourishPapaya
                )
                HealthMetricTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.NightsStay,
                    title = "Sleep & Recovery",
                    value = if (currentSleep > 0.0) String.format(Locale.US, "%.1f", currentSleep) else "--",
                    unit = if (currentSleep > 0.0) "hrs" else "",
                    status = sleepDetailText,
                    provenance = sleepProv,
                    color = NourishMint
                )
            }

            val hcExercises = hcSummary?.exerciseSessions.orEmpty()
            if (hcExercises.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                HairlineLedgerContainer(backgroundColor = NourishDeep2) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Health Connect Exercise Sessions", color = NourishOat, style = MaterialTheme.typography.titleSmall)
                            ProvenanceBadge(provenance = MetricProvenance.IMPORTED)
                        }
                        hcExercises.take(5).forEachIndexed { idx, ex ->
                            if (idx > 0) HairlineDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${ex.title} (${ex.startTimeIso})",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "${ex.durationMinutes} min",
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 12.sp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Steps Progress Tile
            val animatedSteps = rememberAnimatedInt(target = currentSteps.toInt())
            NourishMotionSection(delayMillis = 100) {
                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishLine,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NourishNeonMint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = Icons.Default.DirectionsWalk, contentDescription = "Daily steps", tint = NourishNeonMint, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = "Daily Steps & Movement", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "$animatedSteps / 10,000 steps goal",
                                        color = NourishMuted,
                                        style = NourishMonoMetric.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal)
                                    )
                                }
                            }

                        val addStepsInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                val updatedSteps = currentSteps + 1000L
                                scope.launch {
                                    healthErrorMessage = null
                                    try {
                                        repository.setSteps(todayStr, updatedSteps, todayLog)
                                    } catch (e: Exception) {
                                        healthErrorMessage = e.localizedMessage ?: "Unable to save steps to Firestore."
                                    }
                                }
                            },
                            interactionSource = addStepsInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NourishDeep,
                                contentColor = NourishNeonMint
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(addStepsInteraction)
                                .border(0.75.dp, NourishNeonMint.copy(alpha = 0.35f), CircleShape)
                                .testTag("add_1000_steps")
                        ) {
                            Text("+1,000", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val stepProgress = (currentSteps.toFloat() / 10000f).coerceIn(0f, 1f)
                    val animatedStepProgress = rememberAnimatedProgress(target = stepProgress)
                    LinearProgressIndicator(
                        progress = { animatedStepProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = NourishNeonMint,
                        trackColor = NourishDeep,
                        strokeCap = StrokeCap.Round
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hydration / Water Intake Tracker Module
            WaterIntakeTrackerCard(
                waterMl = todayLog?.waterMl ?: 0L,
                waterTargetMl = userProfile?.dailyWaterTargetMl ?: 2500L,
                errorMessage = waterErrorMessage,
                onAddWater = { deltaMl ->
                    scope.launch {
                        waterErrorMessage = null
                        try {
                            repository.addWaterIntake(todayStr, deltaMl, todayLog)
                        } catch (e: Exception) {
                            waterErrorMessage = e.localizedMessage ?: "Failed to save hydration log."
                        }
                    }
                },
                onSetExactWater = { exactMl ->
                    scope.launch {
                        waterErrorMessage = null
                        try {
                            repository.setExactWaterIntake(todayStr, exactMl, todayLog)
                        } catch (e: Exception) {
                            waterErrorMessage = e.localizedMessage ?: "Failed to save hydration log."
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Mood & Reflection Check-in
            NourishMotionSection(delayMillis = 150) {
                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishLine,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "DAILY REFLECTION",
                            color = NourishSaffron,
                            style = NourishEditorialEyebrow
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "How are you feeling today?",
                            color = NourishOat,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tracking mood alongside meals helps uncover energy patterns.",
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            moods.forEach { m ->
                                val isSelected = currentMood.contains(m.split(" ").first())
                                val moodBg by animateColorAsState(
                                    targetValue = if (isSelected) NourishMint else NourishDeep,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "health_mood_$m"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(moodBg)
                                        .border(0.75.dp, if (isSelected) NourishMint else NourishLine, RoundedCornerShape(12.dp))
                                        .bouncyClickable {
                                            currentMood = m
                                            scope.launch {
                                                healthErrorMessage = null
                                                try {
                                                    val updated = (todayLog ?: DailyLog(date = todayStr)).copy(
                                                        date = todayStr,
                                                        steps = currentSteps,
                                                        sleepHours = currentSleep,
                                                        mood = m
                                                    )
                                                    repository.updateDailyLog(updated)
                                                } catch (e: Exception) {
                                                    healthErrorMessage = e.localizedMessage ?: "Failed to save mood check-in."
                                                }
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = m,
                                        color = if (isSelected) NourishDarkText else NourishOat,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HealthMetricTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    status: String,
    provenance: MetricProvenance = MetricProvenance.UNAVAILABLE,
    color: Color
) {
    TonalBentoTile(
        surfaceColor = NourishDeep2,
        borderColor = NourishLine,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
                ProvenanceBadge(provenance = provenance)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, color = NourishMuted, style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(text = value, color = NourishOat, style = NourishMonoMetric.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold))
                if (unit.isNotBlank()) {
                    Text(text = " $unit", color = NourishMuted, style = NourishMonoMetric.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal), modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = status, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}
