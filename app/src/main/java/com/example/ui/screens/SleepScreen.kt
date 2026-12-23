package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.fit.HealthConnectAvailability
import com.example.data.fit.HealthConnectRepository
import com.example.data.fit.SleepDetail
import com.example.data.model.DailyLog
import com.example.data.model.MetricProvenance
import com.example.data.repository.NourishRepository
import androidx.compose.ui.graphics.StrokeCap
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberGlowingAlpha
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.DateUtils
import com.example.util.SleepWindowSummary
import com.example.util.SleepWindowTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SleepScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayStr = remember { DateUtils.todayString() }

    val dailyLog by repository.observeDailyLog(todayStr).collectAsState(initial = null)
    val recentLogs by repository.observeRecentDailyLogs(14).collectAsState(initial = emptyList())
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)

    val healthConnectRepo = remember { HealthConnectRepository(context) }
    val sleepTracker = remember { SleepWindowTracker(context) }

    var hcAvailability by remember { mutableStateOf(healthConnectRepo.checkAvailability()) }
    var hasHcPerm by remember { mutableStateOf(false) }
    var hcSleepDetail by remember { mutableStateOf<SleepDetail?>(null) }
    var phoneRestWindow by remember { mutableStateOf<SleepWindowSummary?>(null) }
    var isBedtimeActive by remember { mutableStateOf(sleepTracker.isBedtimeWindowActive()) }

    var showManualOverride by remember { mutableStateOf(false) }
    var manualSliderHours by remember { mutableFloatStateOf(7.0f) }
    var selectedMood by remember(dailyLog) { mutableStateOf(dailyLog?.mood?.ifBlank { "Calm" } ?: "Calm") }
    var saveSuccess by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    suspend fun refreshSleepSources() {
        hcAvailability = healthConnectRepo.checkAvailability()
        hasHcPerm = healthConnectRepo.hasStepsPermission()
        if (hcAvailability == HealthConnectAvailability.AVAILABLE && hasHcPerm) {
            val summary = healthConnectRepo.syncHealthData()
            hcSleepDetail = summary.sleepDetail
            if (summary.sleepHours != null && summary.sleepHours > 0.0 && (dailyLog?.sleepHours ?: 0.0) <= 0.0) {
                try {
                    repository.syncHealthTelemetryLog(
                        dateStr = todayStr,
                        steps = dailyLog?.steps ?: 0L,
                        pulse = dailyLog?.pulseBpm,
                        sleepHours = summary.sleepHours,
                        currentLog = dailyLog
                    )
                } catch (e: Exception) {
                    saveError = e.localizedMessage ?: "Failed syncing sleep data from Health Connect."
                }
            }
        }
        phoneRestWindow = sleepTracker.evaluateMorningResume() ?: sleepTracker.getTodaySummary()
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectRepository.createPermissionsContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            scope.launch { refreshSleepSources() }
        }
    }

    LaunchedEffect(todayStr) {
        refreshSleepSources()
    }

    val resolvedSleep: Triple<Double?, MetricProvenance, String> = when {
        hcSleepDetail != null && hcSleepDetail!!.totalHours > 0.0 -> {
            val detail = hcSleepDetail!!
            val label = buildString {
                append("Imported from ${detail.originPackage ?: "Health Connect"}")
                if (!detail.bedTimeLabel.isNullOrBlank() && !detail.wakeTimeLabel.isNullOrBlank()) {
                    append(" • ${detail.bedTimeLabel} → ${detail.wakeTimeLabel}")
                }
            }
            Triple(detail.totalHours, MetricProvenance.IMPORTED, label)
        }
        (dailyLog?.sleepHours ?: 0.0) > 0.0 -> {
            Triple(
                dailyLog!!.sleepHours,
                MetricProvenance.MANUAL,
                "Saved in today's cloud daily log"
            )
        }
        phoneRestWindow != null && phoneRestWindow!!.durationHours > 0.0 -> {
            val win = phoneRestWindow!!
            Triple(
                win.durationHours,
                MetricProvenance.ESTIMATED,
                "${win.sourceLabel}: ${win.bedtimeLabel} → ${win.wakeTimeLabel} (inactivity estimate only; cannot detect stages)"
            )
        }
        else -> {
            Triple(
                null,
                MetricProvenance.UNAVAILABLE,
                "No wearable sleep record or overnight rest window detected yet."
            )
        }
    }

    val displayedHours = resolvedSleep.first
    val provenance = resolvedSleep.second
    val provenanceNote = resolvedSleep.third

    val routinePrefs = remember { context.getSharedPreferences("nourish_sleep_routine", Context.MODE_PRIVATE) }
    val defaultRoutineLabels = remember {
        listOf(
            "Screen-free 45 min before bedtime" to true,
            "Caffeine cutoff before mid-afternoon" to true,
            "Cool dark bedroom (19–21°C)" to true,
            "Consistent sleep & wake schedule (±30 min)" to false,
            "Evening wind-down breathing or light stretch" to false
        )
    }
    val routineItems = remember(todayStr) {
        mutableStateListOf<Pair<String, Boolean>>().apply {
            defaultRoutineLabels.forEachIndexed { idx, (label, defaultChecked) ->
                add(Pair(label, routinePrefs.getBoolean("${todayStr}_routine_$idx", defaultChecked)))
            }
        }
    }

    var isBreathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Inhale (4s)") }
    var breathSecondsRemaining by remember { mutableIntStateOf(4) }

    LaunchedEffect(isBreathingActive) {
        if (isBreathingActive) {
            while (isBreathingActive) {
                breathPhase = "Inhale slowly"
                for (s in 4 downTo 1) {
                    breathSecondsRemaining = s
                    delay(1000)
                }
                if (!isBreathingActive) break
                breathPhase = "Gently hold"
                for (s in 4 downTo 1) {
                    breathSecondsRemaining = s
                    delay(1000)
                }
                if (!isBreathingActive) break
                breathPhase = "Long exhale"
                for (s in 6 downTo 1) {
                    breathSecondsRemaining = s
                    delay(1000)
                }
                if (!isBreathingActive) break
                breathPhase = "Pause"
                for (s in 2 downTo 1) {
                    breathSecondsRemaining = s
                    delay(1000)
                }
            }
        }
    }

    val reducedMotion = rememberReducedMotionEnabled()
    val safePulseScale = if (isBreathingActive && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_scale"
        )
        pulseScale
    } else {
        1f
    }

    val circadianGlow = rememberGlowingAlpha(minAlpha = 0.45f, maxAlpha = 1.0f, durationMillis = 3000)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .padding(bottom = 112.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveMotionBeacon(color = NourishLavender, size = 6.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SLEEP & REST AUTOMATION",
                        color = NourishLavender,
                        style = NourishEditorialEyebrow
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Rest & Circadian Log",
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Priority 1: Health Connect wearable/app records. Priority 2: Phone bedtime/inactivity rest window estimate. Zero fabricated stages.",
                    color = NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Overnight Sleep Editorial Stage with Botanical Serenity Image
            NourishMotionSection(delayMillis = 30) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(NourishDeep2)
                        .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                ) {
                // Botanical backdrop across top stage
                Image(
                    painter = painterResource(id = R.drawable.img_clinical_botanical),
                    contentDescription = "Clinical botanical nocturnal calm backdrop",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(224.dp),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(224.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to NourishDeep.copy(alpha = 0.45f),
                                0.55f to NourishDeep.copy(alpha = 0.72f),
                                1.0f to NourishDeep2
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.78f))
                                    .border(0.75.dp, NourishLine, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.Bedtime, contentDescription = null, tint = NourishLavender, modifier = Modifier.size(17.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Overnight Sleep",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = provenance.label,
                                    color = NourishGold,
                                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp),
                                    modifier = Modifier.testTag("sleep_provenance_badge")
                                )
                            }
                        }

                        IconButton(
                            onClick = { scope.launch { refreshSleepSources() } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Sync Sleep", tint = NourishNeonMint)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Animated Circadian Progress Ring Dial (target 8.0h)
                    val sleepGoalProgress = ((displayedHours ?: 0.0) / 8.0).toFloat().coerceIn(0f, 1f)
                    AnimatedCircularProgressRing(
                        progress = sleepGoalProgress,
                        size = 152.dp,
                        strokeWidth = 9.dp,
                        trackColor = NourishDeep.copy(alpha = 0.80f),
                        gradientColors = listOf(NourishLavender, NourishElectricTeal, NourishNeonMint),
                        modifier = Modifier.scale(safePulseScale)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .clip(CircleShape)
                                .background(NourishDeep.copy(alpha = 0.84f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = displayedHours?.let { String.format(Locale.US, "%.1fh", it) } ?: "--",
                                    color = NourishOat,
                                    style = NourishMonoMetric.copy(fontSize = 31.sp, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.testTag("sleep_hours_display")
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (displayedHours != null) "${(sleepGoalProgress * 100).toInt()}% of 8h" else "UNAVAILABLE",
                                    color = NourishNeonMint,
                                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = provenanceNote,
                        color = NourishMuted,
                        style = MaterialTheme.typography.bodySmall
                    )

                    // Health Connect sleep stages when imported
                    hcSleepDetail?.stageMinutes?.takeIf { it.isNotEmpty() }?.let { stages ->
                        Spacer(modifier = Modifier.height(12.dp))
                        HairlineLedgerContainer(backgroundColor = NourishDeep, cornerRadius = 14.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                stages.entries.take(4).forEach { (stage, mins) ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${mins}m", color = NourishNeonMint, style = NourishMonoMetric.copy(fontSize = 13.sp))
                                        Text(stage, color = NourishMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    if (displayedHours != null && provenance == MetricProvenance.ESTIMATED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val confirmEstInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    saveError = null
                                    saveSuccess = false
                                    try {
                                        repository.updateDailyLog(
                                            (dailyLog ?: DailyLog(date = todayStr)).copy(
                                                sleepHours = displayedHours,
                                                mood = selectedMood
                                            )
                                        )
                                        saveSuccess = true
                                    } catch (e: Exception) {
                                        saveError = e.localizedMessage ?: "Failed confirming sleep window."
                                    }
                                }
                            },
                            interactionSource = confirmEstInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(confirmEstInteraction)
                                .testTag("sleep_confirm_estimate_button")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("1-Tap Confirm (${String.format(Locale.US, "%.1f", displayedHours)}h) to Log", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (hcAvailability == HealthConnectAvailability.AVAILABLE && !hasHcPerm) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val hcSleepInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { hcPermissionLauncher.launch(HealthConnectRepository.READ_PERMISSIONS) },
                            interactionSource = hcSleepInteraction,
                            colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishElectricTeal),
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(hcSleepInteraction)
                                .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Text("Connect Health Connect for Wearable Sleep", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Priority 2: Phone Bedtime / Wake Window Toggle
            NourishMotionSection(delayMillis = 90) {
                TonalBentoTile(
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishLine,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBedtimeActive) "Bedtime Timer Active (${sleepTracker.getBedtimeStartLabel() ?: "Tonight"})" else "Phone Bedtime Rest Tracker",
                                color = NourishOat,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBedtimeActive) "Tap 'I Woke Up' to compute overnight rest window." else "Mark bedtime so morning wake computes an estimated rest duration.",
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        val bedtimeInteraction = remember { MutableInteractionSource() }
                        val bedtimeBtnColor by animateColorAsState(
                            targetValue = if (isBedtimeActive) NourishGold else NourishMint,
                            animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                            label = "sleep_bedtime_btn_color"
                        )
                        Button(
                            onClick = {
                                if (isBedtimeActive) {
                                    phoneRestWindow = sleepTracker.endBedtimeOnWake()
                                    isBedtimeActive = false
                                } else {
                                    sleepTracker.startBedtimeWindow()
                                    isBedtimeActive = true
                                }
                            },
                            interactionSource = bedtimeInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = bedtimeBtnColor,
                                contentColor = NourishDarkText
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pressScale(bedtimeInteraction)
                        ) {
                            Text(if (isBedtimeActive) "I Woke Up" else "Start Bedtime", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Key Metrics Split Row
            val waterLogged = dailyLog?.waterMl ?: 0L
            val waterTarget = (userProfile?.dailyWaterTargetMl ?: 2500L).coerceAtLeast(1L)
            val waterPercent = ((waterLogged * 100) / waterTarget).coerceAtMost(100)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SleepStatCard(
                    label = "Hydration",
                    value = "$waterPercent%",
                    sub = "${waterLogged}ml / ${waterTarget}ml",
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                SleepStatCard(
                    label = "Reported State",
                    value = selectedMood,
                    sub = "Morning awakening",
                    icon = Icons.Default.Spa,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 14-Day Sleep Consistency Chart + Real Logged Nights
            val sleepHistory = recentLogs.filter { it.sleepHours > 0.0 }
            var selectedNightIndex by remember(sleepHistory.size) { mutableIntStateOf(0) }
            HairlineLedgerContainer(
                backgroundColor = NourishDeep2
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("SLEEP CONSISTENCY", color = NourishMint, style = NourishEditorialEyebrow)
                        if (sleepHistory.isNotEmpty()) {
                            val avg = sleepHistory.map { it.sleepHours }.average()
                            Text(
                                text = "Avg ${String.format(Locale.US, "%.1f", avg)}h",
                                color = NourishLavender,
                                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    if (sleepHistory.isEmpty()) {
                        Text(
                            text = "No past sleep nights recorded yet. Connect Health Connect or confirm a sleep window to build real trends.",
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        val chartNights = sleepHistory.take(10).reversed()
                        val maxHours = chartNights.maxOfOrNull { it.sleepHours }?.coerceAtLeast(8.0) ?: 10.0
                        val clampedIdx = selectedNightIndex.coerceIn(0, chartNights.lastIndex)
                        val selectedNight = chartNights[clampedIdx]

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            chartNights.forEachIndexed { idx, night ->
                                val barRatio = (night.sleepHours / maxHours).toFloat().coerceIn(0.08f, 1f)
                                val animBar = rememberAnimatedProgress(barRatio)
                                val isSel = idx == clampedIdx
                                val barColor by animateColorAsState(
                                    targetValue = when {
                                        isSel -> NourishLavender
                                        night.sleepHours >= 7.0 -> NourishNeonMint.copy(alpha = 0.70f)
                                        else -> NourishGold.copy(alpha = 0.65f)
                                    },
                                    animationSpec = tween(220),
                                    label = "sleep_bar_$idx"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedNightIndex = idx },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.62f)
                                            .height((56.dp * animBar).coerceAtLeast(6.dp))
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(barColor)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = night.date.takeLast(2),
                                        color = if (isSel) NourishLavender else NourishMuted,
                                        fontSize = 9.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NourishDeep.copy(alpha = 0.65f))
                                .border(0.75.dp, NourishLine, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedNight.date, color = NourishMuted, style = NourishMonoMetric.copy(fontSize = 11.sp))
                            Text(
                                text = "${String.format(Locale.US, "%.1f", selectedNight.sleepHours)}h · ${selectedNight.mood}",
                                color = NourishNeonMint,
                                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Optional Manual Override & Awakening Mood Card
            TonalBentoTile(
                surfaceColor = NourishDeep2,
                borderColor = NourishLine,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bouncyClickable { showManualOverride = !showManualOverride },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OPTIONAL MANUAL OVERRIDE", color = NourishMint, style = NourishEditorialEyebrow)
                            Text("Adjust or manually log last night's sleep (MANUAL)", color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (showManualOverride) "Hide" else "Open", color = NourishNeonMint, style = MaterialTheme.typography.labelLarge)
                    }

                    AnimatedVisibility(
                        visible = showManualOverride,
                        enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                        exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Manual Duration: ${String.format(Locale.US, "%.1f", manualSliderHours)} hrs",
                                color = NourishOat,
                                style = NourishMonoMetric.copy(fontSize = 13.sp)
                            )
                            Slider(
                                value = manualSliderHours,
                                onValueChange = { manualSliderHours = it },
                                valueRange = 2.0f..12.0f,
                                steps = 19,
                                colors = SliderDefaults.colors(thumbColor = NourishMint, activeTrackColor = NourishMint),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sleep_slider")
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Morning Awakening State", color = NourishOat, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            val moods = listOf("Rejuvenated", "Calm", "Refreshed", "Neutral", "Tired")
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                moods.forEach { mood ->
                                    val isSelected = selectedMood == mood
                                    val moodBg by animateColorAsState(
                                        targetValue = if (isSelected) NourishMint else NourishDeep,
                                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                        label = "sleep_mood_$mood"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(moodBg)
                                            .border(0.75.dp, if (isSelected) NourishMint else NourishLine, RoundedCornerShape(10.dp))
                                            .bouncyClickable { selectedMood = mood }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(mood, color = if (isSelected) NourishDarkText else NourishOat, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            val saveSleepInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    scope.launch {
                                        saveError = null
                                        saveSuccess = false
                                        try {
                                            repository.updateDailyLog(
                                                (dailyLog ?: DailyLog(date = todayStr)).copy(
                                                    sleepHours = manualSliderHours.toDouble(),
                                                    mood = selectedMood
                                                )
                                            )
                                            saveSuccess = true
                                        } catch (e: Exception) {
                                            saveError = e.localizedMessage ?: "Failed to save sleep log."
                                        }
                                    }
                                },
                                interactionSource = saveSleepInteraction,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = NourishMint, contentColor = NourishDarkText),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .pressScale(saveSleepInteraction)
                                    .testTag("save_sleep_button")
                            ) {
                                Text(if (saveSuccess) "Manual Sleep Saved" else "Save Manual Sleep & Mood", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    saveError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4-4-6-2 Wind-Down Breathing
            TonalBentoTile(
                surfaceColor = NourishDeep2,
                borderColor = NourishLavender.copy(alpha = 0.35f),
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("4-4-6-2 WIND-DOWN BREATHING", color = NourishLavender, style = NourishEditorialEyebrow)
                            Text("Calms evening arousal before bed", color = NourishMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(
                            onClick = { isBreathingActive = !isBreathingActive },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(NourishMint)
                        ) {
                            Icon(
                                imageVector = if (isBreathingActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Toggle Breathwork",
                                tint = NourishDarkText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(124.dp)) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .scale(if (isBreathingActive) safePulseScale * 1.06f else 1f)
                                .clip(CircleShape)
                                .background(NourishLavender.copy(alpha = if (isBreathingActive) 0.14f else 0.04f))
                                .border(
                                    0.75.dp,
                                    NourishLavender.copy(alpha = if (isBreathingActive) circadianGlow * 0.55f else 0.22f),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .scale(if (isBreathingActive) safePulseScale else 1f)
                                .clip(CircleShape)
                                .background(NourishDeep)
                                .border(1.5.dp, NourishLavender, CircleShape)
                                .clickable { isBreathingActive = !isBreathingActive },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isBreathingActive) "$breathSecondsRemaining" else "Start",
                                    color = NourishNeonMint,
                                    style = NourishMonoMetric.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (isBreathingActive) breathPhase else "Tap Play",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sleep Hygiene Checklist
            val animatedDoneCount = rememberAnimatedInt(target = routineItems.count { it.second })
            NourishMotionSection(delayMillis = 150) {
                HairlineLedgerContainer(
                    backgroundColor = NourishDeep2
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val doneRatio = if (routineItems.isNotEmpty()) routineItems.count { it.second }.toFloat() / routineItems.size else 0f
                        val animDoneRatio = rememberAnimatedProgress(doneRatio)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SLEEP HYGIENE HABITS", color = NourishMint, style = NourishEditorialEyebrow)
                            Text(
                                text = "$animatedDoneCount / ${routineItems.size} DONE",
                                color = NourishNeonMint,
                                style = NourishMonoMetric.copy(fontSize = 11.sp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { animDoneRatio },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = NourishLavender,
                            trackColor = NourishDeep,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        routineItems.forEachIndexed { index, (label, isChecked) ->
                            if (index > 0) HairlineDivider()
                            val checkBoxBg by animateColorAsState(
                                targetValue = if (isChecked) NourishMint else NourishDeep,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "sleep_routine_bg_$index"
                            )
                            val checkLabelColor by animateColorAsState(
                                targetValue = if (isChecked) NourishOat else NourishMuted,
                                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                label = "sleep_routine_text_$index"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .bouncyClickable {
                                        val nextChecked = !isChecked
                                        routineItems[index] = Pair(label, nextChecked)
                                        routinePrefs.edit().putBoolean("${todayStr}_routine_$index", nextChecked).apply()
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(checkBoxBg)
                                        .border(0.75.dp, if (isChecked) NourishMint else NourishLine, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, color = checkLabelColor, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepStatCard(
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    TonalBentoTile(
        surfaceColor = NourishDeep2,
        borderColor = NourishLine,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = label.uppercase(), color = NourishMuted, style = NourishEditorialEyebrow.copy(fontSize = 9.sp))
                Icon(imageVector = icon, contentDescription = null, tint = NourishMint, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, color = NourishOat, style = NourishMonoMetric.copy(fontSize = 18.sp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = sub, color = NourishMint, style = MaterialTheme.typography.labelSmall)
        }
    }
}
