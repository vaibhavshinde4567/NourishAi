package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.fit.HealthConnectAvailability
import com.example.data.fit.HealthConnectRepository
import com.example.data.fit.HealthConnectSummary
import com.example.data.model.MealItem
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.notifications.NotificationScheduler
import com.example.notifications.NourishNotificationWorker
import com.example.ui.components.ActivityRingSpec
import com.example.ui.components.AnimatedCircularProgressRing
import com.example.ui.components.CameraPpgHeartRateDialog
import com.example.ui.components.ExpandableWidgetChevron
import com.example.ui.components.FuturisticGlassCard
import com.example.ui.components.HolographicAiBadgeOrb
import com.example.ui.components.IlluminatedPillBadge
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.MobileSensorsDashboardSection
import com.example.ui.components.MultiRingActivityGauge
import com.example.ui.components.OutdoorSessionDialog
import com.example.ui.components.RespiratoryRateDialog
import com.example.ui.components.WaterIntakeTrackerCard
import com.example.ui.theme.NourishBrandForest
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishCardLight
import com.example.ui.theme.NourishCream
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishElectricBlue
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForest
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSage
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishWarmCoral
import com.example.ui.theme.NourishWarmGold
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.aiGlowCard
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.glassCard
import com.example.ui.theme.neonGlowCard
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberReducedMotionEnabled
import com.example.util.DateUtils
import com.example.util.OutdoorSessionTracker
import com.example.util.ProfileMetabolicCalculator
import com.example.util.SleepWindowTracker
import com.example.util.StepTrackerManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class CalendarDay(
    val dateStr: String,
    val dayNum: String,
    val dayAbbr: String,
    val isToday: Boolean
)

@Composable
fun DashboardScreen(
    repository: NourishRepository,
    aiRepository: AiCoachRepository? = null,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val todayDateStr = remember { DateUtils.todayString() }

    // Selected date in horizontal strip (defaults to today)
    var selectedDateStr by remember { mutableStateOf(todayDateStr) }
    val isPastDateLocked = DateUtils.isPastDate(selectedDateStr, todayDateStr)

    // Generate 7-day strip (current week Mon - Sun)
    val weekDays = remember(todayDateStr) {
        val list = mutableListOf<CalendarDay>()
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        val dfNum = SimpleDateFormat("d", Locale.getDefault())
        val dfAbbr = SimpleDateFormat("EEE", Locale.getDefault())

        for (i in 0 until 7) {
            val dStr = DateUtils.formatDate(cal)
            list.add(
                CalendarDay(
                    dateStr = dStr,
                    dayNum = dfNum.format(cal.time),
                    dayAbbr = dfAbbr.format(cal.time),
                    isToday = dStr == todayDateStr
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val selectedMeals by repository.observeMeals(selectedDateStr).collectAsState(initial = emptyList())
    val selectedLog by repository.observeDailyLog(selectedDateStr).collectAsState(initial = null)
    val recentLogs by repository.observeRecentDailyLogs(14).collectAsState(initial = emptyList())
    val morningReport by repository.observeMorningReport(selectedDateStr).collectAsState(initial = null)

    val currentUser = Firebase.auth.currentUser
    val userName = userProfile?.displayName?.split(" ")?.firstOrNull()?.ifBlank { null }
        ?: currentUser?.displayName?.split(" ")?.firstOrNull()?.ifBlank { null }
        ?: "Friend"
    val userInitial = userName.take(1).uppercase()

    // ---------------- Real Hardware Pedometer + Health Connect + ActivityRecognition ----------------
    val lifecycleOwner = LocalLifecycleOwner.current
    val healthConnectRepo = remember { HealthConnectRepository(context) }
    val outdoorTracker = remember { OutdoorSessionTracker(context) }
    val sleepTracker = remember { SleepWindowTracker(context) }
    val activityRecognitionMgr = remember { com.example.util.ActivityRecognitionManager(context) }
    val classifiedActivity by activityRecognitionMgr.activityState.collectAsState()

    var hcSummary by remember { mutableStateOf<HealthConnectSummary?>(null) }
    var hcAvailability by remember { mutableStateOf(healthConnectRepo.checkAvailability()) }
    var isSyncingFit by remember { mutableStateOf(false) }
    var fitSyncMessage by remember { mutableStateOf<String?>(null) }
    var showFitConnectDialog by remember { mutableStateOf(false) }
    var dashboardError by remember { mutableStateOf<String?>(null) }

    var isBedtimeActive by remember { mutableStateOf(sleepTracker.isBedtimeWindowActive()) }
    var bedtimeStartLabel by remember { mutableStateOf(sleepTracker.getBedtimeStartLabel()) }
    var sleepWindowSummary by remember { mutableStateOf(sleepTracker.getTodaySummary()) }

    val stepManager = remember { StepTrackerManager(context) }
    val sensorLiveSteps by stepManager.liveSteps.collectAsState()
    val sensorCadenceSpm by stepManager.cadenceSpm.collectAsState()
    val sensorActiveMinutes by stepManager.activeMinutesToday.collectAsState()
    val isSensorAvailable by stepManager.isSensorAvailable.collectAsState()

    var hasActivityPermission by remember {
        mutableStateOf(StepTrackerManager.hasActivityRecognitionPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasActivityPermission = granted
        if (granted) {
            stepManager.startListening()
        } else {
            dashboardError = "Activity Recognition permission denied. Live pedometer is paused; Health Connect or manual logs remain available."
        }
    }

    // Event-driven sync via Android Health Connect & Hardware Pedometer FIFO flush (replaces 15s polling)
    fun triggerFastActivitySync(showLoading: Boolean = false) {
        scope.launch {
            if (showLoading) isSyncingFit = true
            try {
                stepManager.flushNow()
                stepManager.refreshCadenceDecay()
                hcAvailability = healthConnectRepo.checkAvailability()
                val granted = healthConnectRepo.getGrantedPermissionSet()
                val hc = if (hcAvailability == HealthConnectAvailability.AVAILABLE &&
                    granted.any { it in HealthConnectRepository.READ_PERMISSIONS }
                ) {
                    healthConnectRepo.syncTodayFast()
                } else null

                if (hc != null) {
                    hcSummary = hc
                    if (showLoading) fitSyncMessage = hc.statusMessage
                }

                val mergedSteps = HealthConnectRepository.mergeDailySteps(
                    cloudSteps = selectedLog?.steps ?: 0L,
                    healthConnectSteps = if (hc?.isSuccess == true) hc.steps else null,
                    sensorSteps = stepManager.liveSteps.value
                )
                val mergedPulse = hc?.avgHeartRateBpm
                val mergedSleep = hc?.sleepHours ?: sleepTracker.getTodaySummary()?.durationHours
                val mergedDist = ProfileMetabolicCalculator.computeDistanceMeters(
                    steps = mergedSteps,
                    healthConnectDistanceMeters = hc?.distanceMeters,
                    profile = userProfile
                )
                val mergedBurn = ProfileMetabolicCalculator.computeActiveCaloriesKcal(
                    steps = mergedSteps,
                    distanceMeters = mergedDist,
                    profile = userProfile,
                    healthConnectBurnKcal = hc?.caloriesBurned,
                    cadenceSpm = stepManager.cadenceSpm.value
                )

                if (selectedDateStr == todayDateStr && (mergedSteps > 0L || mergedPulse != null || mergedSleep != null)) {
                    repository.syncHealthTelemetryLog(
                        dateStr = todayDateStr,
                        steps = mergedSteps,
                        pulse = mergedPulse,
                        sleepHours = mergedSleep,
                        activeMinutes = stepManager.activeMinutesToday.value,
                        distanceMeters = mergedDist,
                        activeCaloriesBurned = mergedBurn,
                        cadenceSpm = stepManager.cadenceSpm.value,
                        currentLog = selectedLog
                    )
                }
            } catch (e: Exception) {
                if (showLoading) {
                    fitSyncMessage = e.localizedMessage ?: "Health Connect sync failed."
                }
            } finally {
                if (showLoading) isSyncingFit = false
            }
        }
    }

    fun triggerHealthConnectSync() {
        scope.launch {
            isSyncingFit = true
            dashboardError = null
            try {
                hcAvailability = healthConnectRepo.checkAvailability()
                val hc = healthConnectRepo.syncTodayFast()
                hcSummary = hc
                fitSyncMessage = hc.statusMessage
                if (hc.isSuccess) {
                    repository.syncHealthTelemetryLog(
                        dateStr = todayDateStr,
                        steps = hc.steps,
                        pulse = hc.avgHeartRateBpm,
                        sleepHours = hc.sleepHours,
                        distanceMeters = hc.distanceMeters,
                        activeCaloriesBurned = hc.caloriesBurned.toInt(),
                        currentLog = if (selectedDateStr == todayDateStr) selectedLog else null
                    )
                    com.example.data.fit.HealthConnectSyncWorker.triggerImmediateSync(context)
                    val weekly = healthConnectRepo.syncWeeklyStepBuckets()
                    if (weekly.isNotEmpty()) {
                        hcSummary = hc.copy(dailyStepBuckets = weekly)
                    }
                }
            } catch (e: Exception) {
                fitSyncMessage = e.localizedMessage ?: "Health Connect sync failed."
            } finally {
                isSyncingFit = false
            }
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectRepository.createPermissionsContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            triggerHealthConnectSync()
        } else {
            fitSyncMessage = "Health Connect permissions were not granted."
        }
    }

    DisposableEffect(hasActivityPermission) {
        if (hasActivityPermission) {
            stepManager.startListening()
            activityRecognitionMgr.startListening()
        }
        onDispose {
            stepManager.stopListening()
            activityRecognitionMgr.stopListening()
        }
    }

    // Immediate resume sync + overnight sleep evaluation + cadence flush (replaces 15s polling loop)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    stepManager.flushNow()
                    stepManager.refreshCadenceDecay()
                    sleepWindowSummary = sleepTracker.evaluateMorningResume()
                    if (selectedDateStr == todayDateStr) {
                        triggerFastActivitySync(showLoading = false)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    sleepTracker.recordAppBackground()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load today's Health Connect data + 7-day weekly trend buckets on date change (no polling loop)
    LaunchedEffect(selectedDateStr) {
        if (selectedDateStr == todayDateStr) {
            triggerFastActivitySync(showLoading = false)
            launch {
                val hcWeekly = if (hcAvailability == HealthConnectAvailability.AVAILABLE && healthConnectRepo.hasStepsPermission()) {
                    healthConnectRepo.syncWeeklyStepBuckets()
                } else emptyMap()
                if (hcWeekly.isNotEmpty() && hcSummary != null) {
                    hcSummary = hcSummary!!.copy(dailyStepBuckets = hcWeekly)
                }
            }
        }
    }

    // Auto-persist hardware step increments to Firestore smoothly (debounced to prevent lag)
    LaunchedEffect(sensorLiveSteps, sensorActiveMinutes) {
        val hwSteps = sensorLiveSteps ?: 0L
        val cloudSteps = selectedLog?.steps ?: 0L
        if (selectedDateStr == todayDateStr && (hwSteps > cloudSteps || sensorActiveMinutes > (selectedLog?.activeMinutes ?: 0))) {
            delay(3000L)
            try {
                repository.syncHealthTelemetryLog(
                    dateStr = todayDateStr,
                    steps = hwSteps,
                    pulse = null,
                    activeMinutes = sensorActiveMinutes,
                    cadenceSpm = sensorCadenceSpm,
                    currentLog = selectedLog
                )
            } catch (_: Exception) {}
        }
    }

    // Dialog States
    var waterErrorMessage by remember { mutableStateOf<String?>(null) }
    var showBiomarkerDialog by remember { mutableStateOf(false) }
    var showStepCalibrateDialog by remember { mutableStateOf(false) }
    var showAddMealDialog by remember { mutableStateOf(false) }
    var showOutdoorSessionDialog by remember { mutableStateOf(false) }
    var showCameraPulseDialog by remember { mutableStateOf(false) }
    var showBreathingRateDialog by remember { mutableStateOf(false) }
    var pendingInstantOsAlert by remember { mutableStateOf(false) }

    // Computed daily totals (100% Real from user logs)
    val totalCalories = selectedMeals.sumOf { it.calories }
    val totalProtein = selectedMeals.sumOf { it.proteinGrams }
    val totalCarbs = selectedMeals.sumOf { it.carbsGrams }
    val totalFat = selectedMeals.sumOf { it.fatGrams }

    val nutritionTargets = remember(userProfile) {
        ProfileMetabolicCalculator.computeDailyNutritionTargets(userProfile)
    }
    val calorieTarget = userProfile?.dailyCalorieTarget?.takeIf { it > 0L } ?: nutritionTargets.calorieTargetKcal
    val waterTarget = userProfile?.dailyWaterTargetMl?.takeIf { it > 0L } ?: nutritionTargets.waterTargetMl
    val targetCarbs = nutritionTargets.carbsGrams
    val targetProtein = nutritionTargets.proteinGrams
    val targetFat = nutritionTargets.fatGrams

    val currentWater = selectedLog?.waterMl ?: 0L
    val currentSugar = selectedLog?.bloodSugarMgDl ?: morningReport?.fastingBloodSugar
    val currentSys = selectedLog?.systolicBp ?: morningReport?.systolicBp
    val currentDia = selectedLog?.diastolicBp ?: morningReport?.diastolicBp
    val currentPulse = selectedLog?.pulseBpm
        ?: (if (selectedDateStr == todayDateStr) hcSummary?.avgHeartRateBpm else null)
    val currentRespiratoryBpm = selectedLog?.respiratoryRateBpm

    // Live Step Counts merged across cloud log, Health Connect, and device pedometer (zero double-counting)
    val displayedSteps: Long = HealthConnectRepository.mergeDailySteps(
        cloudSteps = selectedLog?.steps ?: 0L,
        healthConnectSteps = if (selectedDateStr == todayDateStr && hcSummary?.isSuccess == true) hcSummary?.steps else null,
        sensorSteps = if (selectedDateStr == todayDateStr) sensorLiveSteps else null
    )

    val displayedActiveMinutes: Int = maxOf(
        selectedLog?.activeMinutes ?: 0,
        if (selectedDateStr == todayDateStr) sensorActiveMinutes else 0
    )

    val displayedDistanceMeters: Double = maxOf(
        selectedLog?.distanceMeters ?: 0.0,
        ProfileMetabolicCalculator.computeDistanceMeters(
            steps = displayedSteps,
            healthConnectDistanceMeters = if (selectedDateStr == todayDateStr) hcSummary?.distanceMeters else null,
            profile = userProfile
        )
    )
    val distanceKm: String = String.format(Locale.getDefault(), "%.2f", displayedDistanceMeters / 1000.0)

    // Profile-Calibrated Active Burn Calories (never hardcoded 0.04*steps when profile height/weight exist)
    val activeBurnKcal: Int = maxOf(
        selectedLog?.activeCaloriesBurned ?: 0,
        ProfileMetabolicCalculator.computeActiveCaloriesKcal(
            steps = displayedSteps,
            distanceMeters = displayedDistanceMeters,
            profile = userProfile,
            healthConnectBurnKcal = if (selectedDateStr == todayDateStr) hcSummary?.caloriesBurned else null,
            cadenceSpm = if (selectedDateStr == todayDateStr) sensorCadenceSpm else 0
        )
    )

    val measuredSleepHours: Double? = when {
        selectedDateStr == todayDateStr && (hcSummary?.sleepHours ?: 0.0) > 0.0 -> hcSummary?.sleepHours
        sleepWindowSummary != null && selectedDateStr == todayDateStr -> sleepWindowSummary?.durationHours
        selectedLog != null && selectedLog!!.sleepHours > 0.0 -> selectedLog!!.sleepHours
        else -> null
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationScheduler.scheduleAllEnabled(context)
            if (pendingInstantOsAlert) {
                pendingInstantOsAlert = false
                NourishNotificationWorker.postInstantSmartNotification(
                    context = context,
                    waterMl = currentWater,
                    waterGoalMl = waterTarget,
                    caloriesConsumed = totalCalories,
                    calorieGoal = calorieTarget,
                    steps = displayedSteps
                )
                Toast.makeText(context, "Alert sent to your notification bar", Toast.LENGTH_SHORT).show()
            }
        } else {
            pendingInstantOsAlert = false
            Toast.makeText(
                context,
                "Enable Notifications in system settings so alerts appear on your screen.",
                Toast.LENGTH_LONG
            ).show()
            runCatching {
                val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(settingsIntent)
            }
        }
    }

    LaunchedEffect(
        selectedDateStr,
        todayDateStr,
        displayedSteps,
        displayedActiveMinutes,
        totalCalories,
        totalProtein,
        totalCarbs,
        totalFat,
        activeBurnKcal,
        selectedMeals.size,
        currentWater,
        measuredSleepHours,
        hcSummary?.lastSyncedAt
    ) {
        if (selectedDateStr == todayDateStr) {
            val uid = com.google.firebase.Firebase.auth.currentUser?.uid ?: return@LaunchedEffect
            // Debounce widget updates to avoid UI frame drops on rapid state/nav transitions
            delay(1200L)
            val existing = com.example.widget.WidgetSnapshotStore.load(context)
            val sleepProvenance = when {
                (hcSummary?.sleepHours ?: 0.0) > 0.0 -> "IMPORTED"
                sleepWindowSummary != null -> "ESTIMATED"
                (selectedLog?.sleepHours ?: 0.0) > 0.0 -> "MANUAL"
                else -> "UNAVAILABLE"
            }
            val nextSnapshot = existing.copy(
                uid = uid,
                steps = displayedSteps,
                stepGoal = 8000L,
                activeMinutes = displayedActiveMinutes,
                lastSyncLabel = hcSummary?.lastSyncedAt ?: existing.lastSyncLabel,
                caloriesConsumed = totalCalories,
                calorieGoal = calorieTarget.coerceAtLeast(1L),
                mealsLoggedCount = selectedMeals.size,
                sleepHours = measuredSleepHours ?: 0.0,
                sleepProvenance = sleepProvenance,
                waterMl = currentWater,
                waterGoalMl = waterTarget.coerceAtLeast(1L),
                proteinGrams = totalProtein.toInt().coerceAtLeast(0),
                carbsGrams = totalCarbs.toInt().coerceAtLeast(0),
                fatGrams = totalFat.toInt().coerceAtLeast(0),
                proteinGoal = targetProtein.toInt().coerceAtLeast(0),
                carbsGoal = targetCarbs.toInt().coerceAtLeast(0),
                fatGoal = targetFat.toInt().coerceAtLeast(0),
                caloriesBurned = activeBurnKcal.coerceAtLeast(0)
            )
            if (nextSnapshot != existing) {
                com.example.widget.WidgetSnapshotStore.save(context, nextSnapshot)
                com.example.widget.WidgetSnapshotStore.triggerWidgetUpdatesAsync(context)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 108.dp)
    ) {
        // ---------------- 1. EDITORIAL HEADER ----------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishForestSlab)
                        .border(0.75.dp, NourishNeonMint.copy(alpha = 0.45f), CircleShape)
                        .bouncyClickable { onNavigate("settings") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userInitial,
                        color = NourishNeonMint,
                        fontFamily = com.example.ui.theme.PlayfairDisplayFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "COMMAND CENTER",
                        color = NourishGold,
                        style = com.example.ui.theme.NourishEditorialEyebrow
                    )
                    Text(
                        text = "Hi $userName",
                        color = NourishOat,
                        style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, CircleShape)
                        .testTag("dashboard_notification_bell")
                        .bouncyClickable {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NourishNotificationWorker.hasNotificationPermission(context)
                            ) {
                                pendingInstantOsAlert = true
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationScheduler.scheduleAllEnabled(context)
                                NourishNotificationWorker.postInstantSmartNotification(
                                    context = context,
                                    waterMl = currentWater,
                                    waterGoalMl = waterTarget,
                                    caloriesConsumed = totalCalories,
                                    calorieGoal = calorieTarget,
                                    steps = displayedSteps
                                )
                                Toast.makeText(
                                    context,
                                    "Wellness notification posted to your screen",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Send Screen Notification",
                        tint = NourishOat,
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 12.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NourishPapaya)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NourishCard)
                        .border(0.75.dp, NourishLine, CircleShape)
                        .bouncyClickable { onNavigate("settings") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = NourishOat,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = dashboardError != null,
            enter = fadeIn(tween(NourishMotion.StandardMs)) + expandVertically(),
            exit = fadeOut(tween(NourishMotion.FastMs)) + shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NourishPapaya.copy(alpha = 0.12f))
                        .border(0.75.dp, NourishPapaya.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { dashboardError = null }
                        .padding(10.dp)
                ) {
                    Text(text = "${dashboardError.orEmpty()} (Tap to dismiss)", color = NourishPapaya, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ---------------- 2. MINIMALIST ARCHITECTURAL 7-DAY TIMELINE ----------------
        androidx.compose.material3.HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDays.forEach { day ->
                val isSelected = day.dateStr == selectedDateStr
                val dayPillBg by animateColorAsState(
                    targetValue = if (isSelected) com.example.ui.theme.NourishForestSlab else Color.Transparent,
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "day_pill_bg_${day.dateStr}"
                )
                val dayLabelColor by animateColorAsState(
                    targetValue = if (isSelected) NourishNeonMint else NourishMuted,
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "day_lbl_${day.dateStr}"
                )
                val dayDotWidth by animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 4.dp,
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "day_dot_w_${day.dateStr}"
                )
                val dayDotColor by animateColorAsState(
                    targetValue = when {
                        isSelected -> NourishNeonMint
                        day.isToday -> NourishGold
                        else -> Color.Transparent
                    },
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "day_dot_c_${day.dateStr}"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dayPillBg)
                        .clickable { selectedDateStr = day.dateStr }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = day.dayAbbr.uppercase(),
                        color = dayLabelColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = day.dayNum,
                        color = if (isSelected) NourishOat else NourishOat.copy(alpha = 0.72f),
                        style = com.example.ui.theme.NourishMonoMetric.copy(
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(dayDotWidth)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(dayDotColor)
                    )
                }
            }
        }
        androidx.compose.material3.HorizontalDivider(color = NourishLine, thickness = 0.75.dp)

        AnimatedVisibility(
            visible = isPastDateLocked,
            enter = fadeIn(tween(NourishMotion.StandardMs)) + expandVertically(),
            exit = fadeOut(tween(NourishMotion.FastMs)) + shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NourishGold.copy(alpha = 0.12f))
                        .border(0.75.dp, NourishGold.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("dashboard_history_locked_banner")
                ) {
                    Text(
                        text = "History Locked (Read-Only) — $selectedDateStr is finalized and cannot be modified.",
                        color = NourishGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ---------------- 3. PROGRESSIVE DAILY MOMENTUM & READINESS HUB ----------------
        val logsByDate = remember(recentLogs) { recentLogs.associateBy { it.date } }
        val activeStreakDays = remember(recentLogs, selectedMeals.size, currentWater, displayedSteps, todayDateStr) {
            var streak = 0
            val cal = Calendar.getInstance()
            val todayActive = selectedMeals.isNotEmpty() || currentWater > 0L || displayedSteps > 0L || (logsByDate[todayDateStr]?.let { it.steps > 0L || it.waterMl > 0L } == true)
            if (todayActive) streak++
            for (i in 1..13) {
                cal.add(Calendar.DAY_OF_MONTH, -1)
                val d = DateUtils.formatDate(cal)
                val log = logsByDate[d]
                val dayHasActivity = log != null && (log.steps > 0L || log.waterMl > 0L || log.sleepHours > 0.0 || log.bloodSugarMgDl != null)
                if (dayHasActivity) streak++ else break
            }
            streak
        }
        val fuelDone = selectedMeals.isNotEmpty()
        val hydrateDone = currentWater >= 500L
        val moveDone = displayedSteps >= 2500L || displayedActiveMinutes >= 15
        val vitalsDone = currentSugar != null || currentSys != null || (currentPulse != null && currentPulse > 0) || (measuredSleepHours != null && measuredSleepHours > 0.0)
        val completedPillars = listOf(fuelDone, hydrateDone, moveDone, vitalsDone).count { it }

        val (nextCueTitle, nextCueCta, nextCueAction) = when {
            !fuelDone && !isPastDateLocked -> Triple("Log your next nourishing plate", "AI Scan", { onNavigate("scanner") })
            !hydrateDone && !isPastDateLocked -> Triple("Rehydrate to unlock focus (${waterTarget - currentWater} ml left)", "+250 ml", {
                scope.launch {
                    runCatching { repository.addWaterIntake(selectedDateStr, 250L, selectedLog) }
                }
                Unit
            })
            !vitalsDone && !isPastDateLocked -> Triple("Check in on pulse, glucose, or BP", "Log Vitals", { showBiomarkerDialog = true })
            !moveDone -> Triple("Get a brisk 15-min walk to boost rhythm", "Activity", { onNavigate("activity") })
            else -> Triple("All 4 daily pillars active — view your trends", "Insights", { onNavigate("insights") })
        }

        var showMacrosExpanded by remember { mutableStateOf(false) }
        val animatedCalories = rememberAnimatedInt(totalCalories.toInt())
        val animatedStreakOrPillars = rememberAnimatedInt(if (activeStreakDays > 0) activeStreakDays else completedPillars)
        val fuelRingProgress = (totalCalories.toFloat() / calorieTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val moveRingProgress = (displayedSteps.toFloat() / 8000f).coerceIn(0f, 1f)
        val hydrateRingProgress = (currentWater.toFloat() / waterTarget.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        val avgRingPercent = (((fuelRingProgress + moveRingProgress + hydrateRingProgress) / 3f) * 100f).toInt()
        val animatedAvgRingPct = rememberAnimatedInt(avgRingPercent)
        val activityRings = remember(fuelRingProgress, moveRingProgress, hydrateRingProgress) {
            listOf(
                ActivityRingSpec(label = "Fuel", progress = fuelRingProgress, color = NourishWarmGold),
                ActivityRingSpec(label = "Move", progress = moveRingProgress, color = NourishSage),
                ActivityRingSpec(label = "Hydrate", progress = hydrateRingProgress, color = NourishElectricTeal)
            )
        }

        NourishMotionSection(delayMillis = 20) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                NourishBrandForest.copy(alpha = 0.80f),
                                NourishDeep2.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .border(0.75.dp, NourishSage.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MultiRingActivityGauge(
                        rings = activityRings,
                        gaugeSize = 80.dp,
                        strokeWidth = 5.5.dp,
                        ringGap = 2.5.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .bouncyClickable { showMacrosExpanded = !showMacrosExpanded }
                            .testTag("dashboard_activity_rings")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${animatedAvgRingPct}%",
                                color = NourishCream,
                                style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "rings",
                                color = NourishSage,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$animatedCalories",
                                color = NourishCream,
                                style = NourishMonoMetric.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = " / $calorieTarget kcal",
                                color = NourishMuted,
                                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BMI ${nutritionTargets.bmi}",
                                color = NourishSage,
                                style = com.example.ui.theme.NourishEditorialEyebrow.copy(fontSize = 9.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NourishWarmGold.copy(alpha = 0.14f))
                                    .border(0.75.dp, NourishWarmGold.copy(alpha = 0.40f), CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = NourishWarmGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (activeStreakDays > 0) "${animatedStreakOrPillars}d" else "${animatedStreakOrPillars}/4",
                                    color = NourishWarmGold,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.65f))
                                    .border(0.75.dp, NourishLine, CircleShape)
                                    .bouncyClickable { showMacrosExpanded = !showMacrosExpanded }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Breakdown",
                                        color = NourishMint,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = if (showMacrosExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (showMacrosExpanded) "Hide breakdown" else "Show breakdown",
                                        tint = NourishMint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Progressive Interactive Daily Mastery Pillars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyPillarBadge(
                        label = "Fuel",
                        done = fuelDone,
                        accent = NourishNeonMint,
                        onClick = { onNavigate("tracker") },
                        modifier = Modifier.weight(1f)
                    )
                    DailyPillarBadge(
                        label = "Hydrate",
                        done = hydrateDone,
                        accent = NourishElectricTeal,
                        onClick = {
                            if (!isPastDateLocked) {
                                scope.launch {
                                    waterErrorMessage = null
                                    try {
                                        repository.addWaterIntake(selectedDateStr, 250L, selectedLog)
                                    } catch (e: Exception) {
                                        waterErrorMessage = e.localizedMessage ?: "Failed to save hydration log."
                                    }
                                }
                            } else {
                                showMacrosExpanded = !showMacrosExpanded
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DailyPillarBadge(
                        label = "Move",
                        done = moveDone,
                        accent = NourishGold,
                        onClick = { onNavigate("activity") },
                        modifier = Modifier.weight(1f)
                    )
                    DailyPillarBadge(
                        label = "Vitals",
                        done = vitalsDone,
                        accent = NourishWarmCoral,
                        onClick = {
                            if (!isPastDateLocked) showBiomarkerDialog = true
                            else dashboardError = "History is locked (read-only) for $selectedDateStr."
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(
                    visible = showMacrosExpanded,
                    enter = fadeIn(tween(NourishMotion.StandardMs)) + expandVertically(),
                    exit = fadeOut(tween(NourishMotion.FastMs)) + shrinkVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Fuel", "${(fuelRingProgress * 100f).toInt()}%", NourishWarmGold),
                                Triple("Move", "${(moveRingProgress * 100f).toInt()}%", NourishSage),
                                Triple("Hydrate", "${(hydrateRingProgress * 100f).toInt()}%", NourishElectricTeal)
                            ).forEach { (ringLabel, ringPct, ringColor) ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ringColor.copy(alpha = 0.10f))
                                        .border(0.75.dp, ringColor.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = ringLabel,
                                        color = ringColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = ringPct,
                                        color = NourishCream,
                                        style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        MacroDistributionBar(
                            proteinGrams = totalProtein.toInt(),
                            carbsGrams = totalCarbs.toInt(),
                            fatGrams = totalFat.toInt(),
                            height = 6.dp,
                            showLegend = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MacroMetricChip(
                                label = "Carbs",
                                grams = totalCarbs,
                                targetGrams = targetCarbs,
                                accent = NourishElectricTeal,
                                modifier = Modifier.weight(1f)
                            )
                            MacroMetricChip(
                                label = "Protein",
                                grams = totalProtein,
                                targetGrams = targetProtein,
                                accent = NourishNeonMint,
                                modifier = Modifier.weight(1f)
                            )
                            MacroMetricChip(
                                label = "Fat",
                                grams = totalFat,
                                targetGrams = targetFat,
                                accent = NourishPapaya,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Contextual Next Best Action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(NourishDeep.copy(alpha = 0.60f))
                        .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                        .bouncyClickable { nextCueAction() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = nextCueTitle,
                        color = NourishOat,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(NourishNeonMint)
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = nextCueCta,
                            color = NourishDarkText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // ---------------- 3B. MEET YOUR AI VOICE COACH SPOTLIGHT ----------------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_voice_coach_card")
                .aiGlowCard(shape = RoundedCornerShape(22.dp))
                .bouncyClickable { onNavigate("voice-coach") }
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(50.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        HolographicAiBadgeOrb(size = 50.dp)
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = stringResource(R.string.voice_coach_card_title),
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LIVE AUDIO COMPANION",
                            color = NourishElectricTeal,
                            style = com.example.ui.theme.NourishEditorialEyebrow
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.voice_coach_card_title),
                            color = NourishOat,
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.voice_coach_card_subtitle),
                            color = NourishMuted,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val startVoiceInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { onNavigate("voice-coach") },
                    interactionSource = startVoiceInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NourishNeonMint,
                        contentColor = NourishDarkText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressScale(startVoiceInteraction)
                        .testTag("start_voice_coach_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.voice_coach_start_conversation),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ---------------- 3C. CONTINUOUSLY SLIDING CHEF'S PLATE CAROUSEL ----------------
        com.example.ui.components.EditorialSectionHeader(
            eyebrow = "CURATED NUTRITION",
            title = "Chef's Plate Recommendations",
            eyebrowColor = NourishGold,
            actionLabel = "Healthy Kitchen",
            onAction = { onNavigate("recipes") }
        )

        Spacer(modifier = Modifier.height(12.dp))

        SlidingChefPlatesCarousel(onNavigate = onNavigate)

        Spacer(modifier = Modifier.height(24.dp))

        // ---------------- 4. TODAY'S MEALS LEDGER ----------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "NUTRITION LEDGER",
                    color = NourishGold,
                    style = com.example.ui.theme.NourishEditorialEyebrow
                )
                Text(
                    text = "Today's Meals",
                    color = NourishOat,
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isPastDateLocked) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(NourishCard)
                            .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.35f), CircleShape)
                            .bouncyClickable { onNavigate("scanner") }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, tint = NourishElectricTeal, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("AI Scan", color = NourishElectricTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(NourishNeonMint)
                            .bouncyClickable { showAddMealDialog = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = NourishDarkText, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Meal", color = NourishDarkText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedMeals.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NourishCard)
                    .border(0.75.dp, NourishLine, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isPastDateLocked) "No meals were recorded for $selectedDateStr" else "No meals logged yet for this date",
                    color = NourishMuted,
                    fontSize = 13.sp
                )
                if (!isPastDateLocked) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickAddMealSlot(label = "🍳 Breakfast", defaultCalories = 420L, onClick = {
                            scope.launch {
                                dashboardError = null
                                try {
                                    repository.addMeal(
                                        MealItem(
                                            mealType = "Breakfast",
                                            name = "Morning Scramble & Avocado Toast",
                                            calories = 420L,
                                            proteinGrams = 22L,
                                            carbsGrams = 35L,
                                            fatGrams = 14L,
                                            date = selectedDateStr,
                                            notes = "Logged via quick-slot"
                                        )
                                    )
                                } catch (e: Exception) {
                                    dashboardError = e.localizedMessage ?: "Failed to save meal."
                                }
                            }
                        }, modifier = Modifier.weight(1f))

                        QuickAddMealSlot(label = "🥗 Lunch", defaultCalories = 650L, onClick = {
                            scope.launch {
                                dashboardError = null
                                try {
                                    repository.addMeal(
                                        MealItem(
                                            mealType = "Lunch",
                                            name = "Grilled Salmon Bowl",
                                            calories = 650L,
                                            proteinGrams = 42L,
                                            carbsGrams = 45L,
                                            fatGrams = 18L,
                                            date = selectedDateStr,
                                            notes = "Logged via quick-slot"
                                        )
                                    )
                                } catch (e: Exception) {
                                    dashboardError = e.localizedMessage ?: "Failed to save meal."
                                }
                            }
                        }, modifier = Modifier.weight(1f))

                        QuickAddMealSlot(label = "🍲 Dinner", defaultCalories = 580L, onClick = {
                            scope.launch {
                                dashboardError = null
                                try {
                                    repository.addMeal(
                                        MealItem(
                                            mealType = "Dinner",
                                            name = "Roasted Chicken & Veggies",
                                            calories = 580L,
                                            proteinGrams = 38L,
                                            carbsGrams = 30L,
                                            fatGrams = 16L,
                                            date = selectedDateStr,
                                            notes = "Logged via quick-slot"
                                        )
                                    )
                                } catch (e: Exception) {
                                    dashboardError = e.localizedMessage ?: "Failed to save meal."
                                }
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            com.example.ui.components.HairlineLedgerContainer(backgroundColor = NourishCard) {
                selectedMeals.forEachIndexed { idx, meal ->
                    LoggedMealCard(
                        meal = meal,
                        canDelete = !isPastDateLocked,
                        onDelete = {
                            if (!isPastDateLocked) {
                                scope.launch {
                                    dashboardError = null
                                    try {
                                        repository.deleteMeal(meal.id)
                                    } catch (e: Exception) {
                                        dashboardError = e.localizedMessage ?: "Failed to delete meal."
                                    }
                                }
                            }
                        }
                    )
                    if (idx < selectedMeals.lastIndex) {
                        com.example.ui.components.HairlineDivider()
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // ---------------- 5. YOUR JOURNEY SECTION ----------------
        com.example.ui.components.EditorialSectionHeader(
            eyebrow = "VERIFIED TELEMETRY",
            title = "Your Journey",
            subtitle = "Provenance-verified records from Health Connect & native hardware sensors",
            eyebrowColor = NourishNeonMint
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Water Intake Tracker Module (Animated Progress Ring + Quick-Add + Firestore Persistence)
        WaterIntakeTrackerCard(
            waterMl = currentWater,
            waterTargetMl = waterTarget,
            errorMessage = waterErrorMessage,
            onAddWater = { deltaMl ->
                if (!isPastDateLocked) {
                    scope.launch {
                        waterErrorMessage = null
                        try {
                            repository.addWaterIntake(selectedDateStr, deltaMl, selectedLog)
                        } catch (e: Exception) {
                            waterErrorMessage = e.localizedMessage ?: "Failed to save hydration log."
                        }
                    }
                } else {
                    waterErrorMessage = "History is locked (read-only) for $selectedDateStr."
                }
            },
            onSetExactWater = { exactMl ->
                if (!isPastDateLocked) {
                    scope.launch {
                        waterErrorMessage = null
                        try {
                            repository.setExactWaterIntake(selectedDateStr, exactMl, selectedLog)
                        } catch (e: Exception) {
                            waterErrorMessage = e.localizedMessage ?: "Failed to save hydration log."
                        }
                    }
                } else {
                    waterErrorMessage = "History is locked (read-only) for $selectedDateStr."
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Steps / Pedometer Card (Health Connect + Hardware Pedometer + Activity Recognition)
        val isActivitySynced = hcSummary?.isSuccess == true
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isActivitySynced) {
                        Modifier.neonGlowCard(RoundedCornerShape(22.dp), accentColor = NourishNeonMint)
                    } else {
                        Modifier.glassCard(RoundedCornerShape(22.dp), borderColor = NourishElectricTeal.copy(alpha = 0.4f))
                    }
                )
                .padding(16.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NourishElectricTeal.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.DirectionsWalk, contentDescription = null, tint = NourishElectricTeal, modifier = Modifier.size(18.dp))
                        }
                        if (hasActivityPermission) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(NourishDeep2)
                                    .border(1.dp, NourishNeonMint.copy(alpha = 0.3f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${classifiedActivity.label} (Est.)",
                                    color = NourishMint,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Health Connect Sync Trigger
                    Button(
                        onClick = { showFitConnectDialog = true },
                        shape = RoundedCornerShape(99.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActivitySynced) NourishForest else NourishDeep2,
                            contentColor = if (isActivitySynced) NourishNeonMint else NourishElectricTeal
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                1.dp,
                                if (isActivitySynced) NourishNeonMint.copy(alpha = 0.6f) else NourishElectricTeal.copy(alpha = 0.4f),
                                RoundedCornerShape(99.dp)
                            )
                    ) {
                        if (isSyncingFit) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = NourishElectricTeal)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isActivitySynced) "Health Synced" else "Health Connect",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val stepProgress = (displayedSteps.toFloat() / 10000f).coerceIn(0f, 1f)
                val animatedStepCount = rememberAnimatedInt(displayedSteps.toInt())
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedCircularProgressRing(
                        progress = stepProgress,
                        size = 76.dp,
                        strokeWidth = 6.dp,
                        trackColor = NourishDeep,
                        gradientColors = listOf(NourishElectricTeal, NourishNeonMint)
                    ) {
                        Text(
                            text = "${(stepProgress * 100).toInt()}%",
                            color = NourishNeonMint,
                            style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$animatedStepCount",
                            color = NourishOat,
                            style = NourishMonoMetric.copy(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                        )
                        val sourceLabel = when {
                            hcSummary?.isSuccess == true -> "IMPORTED · Health Connect (${hcSummary?.lastSyncedAt ?: "Live"})"
                            hasActivityPermission && isSensorAvailable -> "MEASURED · TYPE_STEP_COUNTER"
                            displayedSteps > 0L -> "MANUAL · Cloud Log"
                            else -> "UNAVAILABLE"
                        }
                        Text(
                            text = sourceLabel,
                            color = if (isActivitySynced || hasActivityPermission) NourishNeonMint else NourishMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Goal 10,000 steps",
                            color = NourishMuted,
                            fontSize = 11.sp
                        )
                        if (isActivitySynced) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(NourishNeonMint)
                            )
                        }
                    }
                    if (!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Enable Sensor ->",
                                color = NourishMint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (!isPastDateLocked) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showStepCalibrateDialog = true }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Calibrate",
                                color = NourishMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                androidx.compose.material3.HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "$distanceKm km", color = NourishNeonMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (sensorCadenceSpm > 0) "$sensorCadenceSpm spm" else "0 spm",
                        color = NourishElectricTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$displayedActiveMinutes min",
                        color = NourishGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = "$activeBurnKcal kcal", color = NourishPapaya, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        MobileSensorsDashboardSection(
            measuredPulseBpm = currentPulse,
            measuredRespiratoryBpm = currentRespiratoryBpm,
            outdoorDistanceKmText = "$distanceKm km",
            activeMinutes = displayedActiveMinutes,
            sleepHoursMeasured = measuredSleepHours,
            sleepWindowSummary = sleepWindowSummary,
            isBedtimeActive = isBedtimeActive,
            bedtimeStartLabel = bedtimeStartLabel,
            isReadOnly = isPastDateLocked,
            onOpenOutdoorSession = {
                if (!isPastDateLocked) showOutdoorSessionDialog = true
                else dashboardError = "History is locked (read-only) for $selectedDateStr."
            },
            onOpenCameraPulseScan = {
                if (!isPastDateLocked) showCameraPulseDialog = true
                else dashboardError = "History is locked (read-only) for $selectedDateStr."
            },
            onOpenBreathingScan = {
                if (!isPastDateLocked) showBreathingRateDialog = true
                else dashboardError = "History is locked (read-only) for $selectedDateStr."
            },
            onToggleBedtimeWindow = {
                if (isPastDateLocked) {
                    dashboardError = "History is locked (read-only) for $selectedDateStr."
                } else if (isBedtimeActive) {
                    val finished = sleepTracker.endBedtimeOnWake()
                    isBedtimeActive = false
                    bedtimeStartLabel = null
                    sleepWindowSummary = finished
                    if (finished != null) {
                        scope.launch {
                            try {
                                repository.syncHealthTelemetryLog(
                                    dateStr = todayDateStr,
                                    steps = displayedSteps,
                                    pulse = null,
                                    sleepHours = finished.durationHours,
                                    currentLog = selectedLog
                                )
                            } catch (e: Exception) {
                                dashboardError = e.localizedMessage ?: "Unable to save sleep window to cloud."
                            }
                        }
                    }
                } else {
                    sleepTracker.startBedtimeWindow()
                    isBedtimeActive = true
                    bedtimeStartLabel = sleepTracker.getBedtimeStartLabel()
                }
            }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Series Biomarkers Cards (Blood Glucose & BP / Pulse stacked cleanly)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Blood Glucose Series Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(shape = RoundedCornerShape(18.dp), borderColor = NourishNeonMint.copy(alpha = 0.42f))
                    .bouncyClickable {
                        if (!isPastDateLocked) showBiomarkerDialog = true
                        else dashboardError = "History is locked (read-only) for $selectedDateStr."
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NourishMint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Bloodtype, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = "Blood Glucose", color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (currentSugar != null) {
                                if (currentSugar < 100) "Normal Fasting Range" else if (currentSugar <= 125) "Prediabetic Range" else "Elevated Range"
                            } else if (isPastDateLocked) {
                                "Locked (Read-Only)"
                            } else {
                                "+ Tap to log fasting or post-meal reading"
                            },
                            color = if (currentSugar != null && currentSugar > 125) NourishPapaya else NourishMint,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentSugar != null) "${currentSugar.toInt()} mg/dL" else "Not logged",
                    color = if (currentSugar != null) NourishOat else NourishMuted,
                    style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
            }

            // Blood Pressure & Heart Rate Series Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassCard(shape = RoundedCornerShape(18.dp), borderColor = NourishGold.copy(alpha = 0.42f))
                    .bouncyClickable {
                        if (!isPastDateLocked) showBiomarkerDialog = true
                        else dashboardError = "History is locked (read-only) for $selectedDateStr."
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(NourishGold.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = NourishGold, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = "Blood Pressure & Pulse", color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = when {
                                currentSys != null && currentDia != null -> {
                                    val status = if (currentSys < 120 && currentDia < 80) "Optimal" else if (currentSys < 130) "Elevated" else "Stage 1/2 HTN"
                                    if (currentPulse != null && currentPulse > 0) "$status · $currentPulse bpm" else "$status (mmHg)"
                                }
                                currentPulse != null && currentPulse > 0 -> "Pulse: $currentPulse bpm · Tap to add BP"
                                isPastDateLocked -> "Locked (Read-Only)"
                                else -> "+ Record systolic / diastolic & pulse"
                            },
                            color = if (currentSys != null && currentSys >= 130) NourishPapaya else NourishGold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (currentSys != null && currentDia != null) "$currentSys/$currentDia" else "Not logged",
                    color = if (currentSys != null) NourishOat else NourishMuted,
                    style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Compact Weekly Activity Rhythm Strip (No vertical progress bars consuming space)
        NourishMotionSection(delayMillis = 90) {
            FuturisticGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                accentColor = NourishNeonMint,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column {
                    val logsMap = remember(recentLogs) { recentLogs.associateBy { it.date } }
                    val selectedDaySteps = HealthConnectRepository.mergeDailySteps(
                        cloudSteps = logsMap[selectedDateStr]?.steps ?: 0L,
                        healthConnectSteps = hcSummary?.dailyStepBuckets?.get(selectedDateStr),
                        sensorSteps = if (selectedDateStr == todayDateStr) displayedSteps else null
                    )
                    val animatedSelectedSteps = rememberAnimatedInt(selectedDaySteps.toInt())

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weekly Activity Rhythm",
                                color = NourishOat,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (hcSummary?.isSuccess == true) {
                                    "Health Connect synced · $animatedSelectedSteps steps"
                                } else {
                                    "$animatedSelectedSteps steps on selected day"
                                },
                                color = if (hcSummary?.isSuccess == true) NourishNeonMint else NourishMuted,
                                fontSize = 11.sp
                            )
                        }

                        IlluminatedPillBadge(text = "This Week", accentColor = NourishMint)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        weekDays.forEach { day ->
                            val isDaySelected = day.dateStr == selectedDateStr
                            val dayRealSteps: Long = HealthConnectRepository.mergeDailySteps(
                                cloudSteps = logsMap[day.dateStr]?.steps ?: 0L,
                                healthConnectSteps = hcSummary?.dailyStepBuckets?.get(day.dateStr),
                                sensorSteps = if (day.dateStr == todayDateStr) displayedSteps else null
                            )
                            val hasActivity = dayRealSteps > 0L
                            val nodeSize by animateDpAsState(
                                targetValue = if (isDaySelected) 28.dp else if (hasActivity) 22.dp else 18.dp,
                                animationSpec = tween(NourishMotion.StandardMs),
                                label = "rhythm_node_sz_${day.dateStr}"
                            )
                            val nodeColor by animateColorAsState(
                                targetValue = when {
                                    isDaySelected -> NourishElectricTeal
                                    hasActivity -> NourishNeonMint.copy(alpha = 0.78f)
                                    else -> NourishCardLight
                                },
                                animationSpec = tween(NourishMotion.StandardMs),
                                label = "rhythm_node_col_${day.dateStr}"
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedDateStr = day.dateStr }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(nodeSize)
                                        .clip(CircleShape)
                                        .background(nodeColor.copy(alpha = if (isDaySelected) 0.24f else 0.16f))
                                        .border(
                                            width = if (isDaySelected) 1.5.dp else 0.75.dp,
                                            color = nodeColor,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasActivity || isDaySelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isDaySelected) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(nodeColor)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = day.dayAbbr,
                                    color = if (isDaySelected) NourishElectricTeal else NourishMuted,
                                    fontSize = 10.sp,
                                    fontWeight = if (isDaySelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ---------------- 6. TODAY'S MEAL & CIRCADIAN RHYTHM (Replaces Daily Biometric Check) ----------------
        NourishMotionSection(delayMillis = 120) {
            DailyMealRhythmCard(
                meals = selectedMeals,
                isReadOnly = isPastDateLocked,
                onQuickLog = { showAddMealDialog = true },
                onOpenScanner = { onNavigate("scanner") },
                onOpenPlanner = { onNavigate("planner") }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ---------------- 7. SERIES CLINICAL & CULINARY STUDIOS WITH CAPTIONS ----------------
        com.example.ui.components.EditorialSectionHeader(
            eyebrow = "HEALTHCARE & SPECIALIZED HUBS",
            title = "Clinical & Culinary Studios",
            subtitle = "Deep-dive care protocols, chef-built nutrition, and prescription tracking",
            eyebrowColor = NourishGold
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioShowcaseSeriesCard(
                icon = Icons.Default.MedicalServices,
                eyebrow = "15 CHRONIC PROTOCOLS",
                title = "Disorder Care Hub",
                caption = "Targeted glycemic, cardiovascular, thyroid & renal nutrition roadmaps built around your profile.",
                accent = NourishNeonMint,
                surface = NourishForestSlab,
                onClick = { onNavigate("disorders") }
            )

            StudioShowcaseSeriesCard(
                icon = Icons.Default.Restaurant,
                eyebrow = "25+ WHOLE-FOOD RECIPES",
                title = "Healthy Kitchen Studio",
                caption = "Condition-tailored dishes with exact macro splits, grocery checklists, and guided prep videos.",
                accent = NourishElectricTeal,
                surface = NourishCard,
                onClick = { onNavigate("recipes") }
            )

            StudioShowcaseSeriesCard(
                icon = Icons.Default.Medication,
                eyebrow = "OCR TIMETABLE & CLINICAL AI",
                title = "Medications & Doctor AI",
                caption = "Scan hospital prescriptions into a clean dose schedule and explore medical symptom guidance.",
                accent = NourishGold,
                surface = NourishCard,
                onClick = { onNavigate("medications") }
            )
        }
    }
    }

    // ---------------- HEALTH CONNECT & DEVICE TELEMETRY DIALOG ----------------
    if (showFitConnectDialog) {
        AlertDialog(
            onDismissRequest = { showFitConnectDialog = false },
            containerColor = NourishDeep2,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.FitnessCenter, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Android Health Connect", color = NourishOat, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sync real steps, heart rate samples, distance, active energy, sleep sessions, and workouts securely via Android Health Connect and on-device sensors.",
                        color = NourishMuted,
                        fontSize = 12.sp
                    )

                    if (hcAvailability == HealthConnectAvailability.AVAILABLE) {
                        Button(
                            onClick = {
                                scope.launch {
                                    if (healthConnectRepo.getGrantedPermissionSet().any { it in HealthConnectRepository.READ_PERMISSIONS }) {
                                        triggerHealthConnectSync()
                                    } else {
                                        hcPermissionLauncher.launch(HealthConnectRepository.READ_PERMISSIONS)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            if (isSyncingFit) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NourishDarkText, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (hcSummary?.isSuccess == true) "Sync Health Connect Now" else "Grant & Connect Health Connect",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    } else if (hcAvailability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(healthConnectRepo.buildInstallOrUpdateIntent())
                                } catch (_: Exception) {
                                    fitSyncMessage = "Open Google Play Store to install/update Health Connect."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishGold, contentColor = NourishDarkText),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Install / Update Health Connect", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishCard, contentColor = NourishMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Grant Step & Activity Recognition", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    fitSyncMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (hcSummary?.isSuccess == true) Color(0xFF0F382B) else Color(0xFF3D1F25))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = msg,
                                color = if (hcSummary?.isSuccess == true) Color(0xFF00FFC5) else Color(0xFFFF7A45),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (hcSummary?.isSuccess == true) {
                        val s = hcSummary!!
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NourishCard)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Verified Health Connect Records:", color = Color(0xFF00FFC5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("• Steps today (deduped): ${s.steps}", color = NourishOat, fontSize = 11.sp)
                            Text("• Distance: ${String.format(Locale.getDefault(), "%.2f", s.distanceMeters / 1000.0)} km", color = NourishOat, fontSize = 11.sp)
                            Text("• Active Burn: ${s.caloriesBurned.toInt()} kcal", color = NourishOat, fontSize = 11.sp)
                            Text(
                                text = "• Heart Rate: ${s.heartRateDetail?.let { "${it.latestBpm ?: it.avgBpm} bpm (${it.minBpm ?: "--"}–${it.maxBpm ?: "--"} range, ${it.sampleCount} samples)" } ?: "No samples today"}",
                                color = NourishOat,
                                fontSize = 11.sp
                            )
                            Text("• Exercise sessions today: ${s.exerciseSessions.size}", color = NourishOat, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { triggerHealthConnectSync() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFC5), contentColor = NourishDarkText)
                ) {
                    Text("Refresh Sync", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFitConnectDialog = false }) {
                    Text("Close", color = NourishMuted)
                }
            }
        )
    }



    // Add Meal Dialog
    if (showAddMealDialog) {
        var mealType by remember { mutableStateOf("Breakfast") }
        var mealName by remember { mutableStateOf("") }
        var caloriesInput by remember { mutableStateOf("") }
        var proteinInput by remember { mutableStateOf("") }
        var carbsInput by remember { mutableStateOf("") }
        var fatInput by remember { mutableStateOf("") }
        var addMealError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddMealDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Log a Meal", color = NourishOat, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Meal Type Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Breakfast", "Lunch", "Dinner", "Snack").forEach { type ->
                            val isSelected = mealType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (isSelected) Color(0xFF2563EB) else NourishCard)
                                    .clickable { mealType = type }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    color = if (isSelected) Color.White else NourishMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = mealName,
                        onValueChange = {
                            mealName = it
                            if (addMealError != null) addMealError = null
                        },
                        label = { Text("Meal Name", color = NourishMuted) },
                        placeholder = { Text("e.g. Grilled Chicken Salad", color = NourishMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = caloriesInput,
                        onValueChange = {
                            caloriesInput = it.filter { ch -> ch.isDigit() }
                            if (addMealError != null) addMealError = null
                        },
                        label = { Text("Calories (kcal)", color = NourishMuted) },
                        placeholder = { Text("e.g. 520", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = Color(0xFF3B82F6),
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = proteinInput,
                            onValueChange = { proteinInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Protein (g)", color = NourishMuted) },
                            placeholder = { Text("30", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbsInput,
                            onValueChange = { carbsInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Carbs (g)", color = NourishMuted) },
                            placeholder = { Text("45", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = Color(0xFF3B82F6), unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatInput,
                            onValueChange = { fatInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Fat (g)", color = NourishMuted) },
                            placeholder = { Text("12", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = Color(0xFFFF7A45), unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    addMealError?.let { err ->
                        Text(text = err, color = NourishPapaya, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cal = caloriesInput.toLongOrNull() ?: 0L
                        val p = proteinInput.toLongOrNull() ?: 0L
                        val c = carbsInput.toLongOrNull() ?: 0L
                        val f = fatInput.toLongOrNull() ?: 0L
                        if (mealName.isBlank()) {
                            addMealError = "Please enter a meal name."
                            return@Button
                        }
                        if (cal <= 0L) {
                            addMealError = "Please enter calories greater than 0."
                            return@Button
                        }
                        val name = mealName.trim()
                        scope.launch {
                            dashboardError = null
                            try {
                                repository.addMeal(
                                    MealItem(
                                        mealType = mealType,
                                        name = name,
                                        calories = cal,
                                        proteinGrams = p,
                                        carbsGrams = c,
                                        fatGrams = f,
                                        date = selectedDateStr,
                                        notes = "Manual log"
                                    )
                                )
                                showAddMealDialog = false
                            } catch (e: Exception) {
                                addMealError = e.localizedMessage ?: "Unable to save meal."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save Meal", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddMealDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }

    // Direct Biomarker Quick Log Dialog
    if (showBiomarkerDialog) {
        var sugarInput by remember { mutableStateOf(currentSugar?.toInt()?.toString() ?: "") }
        var sysInput by remember { mutableStateOf(currentSys?.toString() ?: "") }
        var diaInput by remember { mutableStateOf(currentDia?.toString() ?: "") }
        var pulseInput by remember { mutableStateOf(currentPulse?.toString() ?: "") }
        var bioError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBiomarkerDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Log Health Biomarkers", color = NourishOat, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sugarInput,
                        onValueChange = {
                            sugarInput = it.filter { ch -> ch.isDigit() || ch == '.' }
                            if (bioError != null) bioError = null
                        },
                        label = { Text("Blood Glucose (mg/dL)", color = NourishMuted) },
                        placeholder = { Text("e.g. 110", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sysInput,
                            onValueChange = {
                                sysInput = it.filter { ch -> ch.isDigit() }
                                if (bioError != null) bioError = null
                            },
                            label = { Text("Systolic BP", color = NourishMuted) },
                            placeholder = { Text("120", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = diaInput,
                            onValueChange = {
                                diaInput = it.filter { ch -> ch.isDigit() }
                                if (bioError != null) bioError = null
                            },
                            label = { Text("Diastolic BP", color = NourishMuted) },
                            placeholder = { Text("80", color = NourishMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = NourishMint, unfocusedBorderColor = NourishLine),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = pulseInput,
                        onValueChange = {
                            pulseInput = it.filter { ch -> ch.isDigit() }
                            if (bioError != null) bioError = null
                        },
                        label = { Text("Pulse / Heart Rate (bpm)", color = NourishMuted) },
                        placeholder = { Text("72", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = Color(0xFFFF7A45), unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                    bioError?.let { err ->
                        Text(text = err, color = NourishPapaya, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sugarVal = sugarInput.toDoubleOrNull()
                        val sysVal = sysInput.toIntOrNull()
                        val diaVal = diaInput.toIntOrNull()
                        val pulseVal = pulseInput.toIntOrNull()
                        if (sugarVal == null && sysVal == null && diaVal == null && pulseVal == null) {
                            bioError = "Enter at least one valid reading."
                            return@Button
                        }
                        if (sugarVal != null && sugarVal !in 25.0..700.0) {
                            bioError = "Blood glucose should be between 25 and 700 mg/dL."
                            return@Button
                        }
                        if ((sysVal != null && sysVal !in 60..260) || (diaVal != null && diaVal !in 35..160)) {
                            bioError = "Enter a valid blood pressure reading (e.g. 120/80)."
                            return@Button
                        }
                        if (pulseVal != null && pulseVal !in 30..240) {
                            bioError = "Pulse rate should be between 30 and 240 bpm."
                            return@Button
                        }
                        scope.launch {
                            dashboardError = null
                            try {
                                repository.logBiomarkers(selectedDateStr, sugarVal, sysVal, diaVal, pulse = pulseVal, currentLog = selectedLog)
                                showBiomarkerDialog = false
                            } catch (e: Exception) {
                                bioError = e.localizedMessage ?: "Unable to record biomarkers."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NourishMint, contentColor = NourishDarkText),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Record Reading", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBiomarkerDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }

    // Step Calibration / Sync Dialog
    if (showStepCalibrateDialog) {
        var stepInput by remember { mutableStateOf(displayedSteps.toString()) }
        AlertDialog(
            onDismissRequest = { showStepCalibrateDialog = false },
            containerColor = NourishDeep2,
            title = { Text("Calibrate Steps", color = NourishOat, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter steps to manually synchronize with Firestore:", color = NourishMuted, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = stepInput,
                        onValueChange = { stepInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Total steps today", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = NourishOat, unfocusedTextColor = NourishOat, focusedBorderColor = Color(0xFF3B82F6), unfocusedBorderColor = NourishLine),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = stepInput.toLongOrNull() ?: displayedSteps
                        scope.launch {
                            dashboardError = null
                            try {
                                repository.setSteps(selectedDateStr, parsed, selectedLog)
                                showStepCalibrateDialog = false
                            } catch (e: Exception) {
                                dashboardError = e.localizedMessage ?: "Unable to calibrate steps."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Sync Steps", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showStepCalibrateDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }

    if (showCameraPulseDialog) {
        CameraPpgHeartRateDialog(
            onDismiss = { showCameraPulseDialog = false },
            onSavePulse = { measuredBpm ->
                scope.launch {
                    dashboardError = null
                    try {
                        repository.logBiomarkers(
                            dateStr = selectedDateStr,
                            bloodSugar = null,
                            systolic = null,
                            diastolic = null,
                            pulse = measuredBpm,
                            currentLog = selectedLog
                        )
                        showCameraPulseDialog = false
                    } catch (e: Exception) {
                        dashboardError = e.localizedMessage ?: "Failed to save pulse measurement."
                    }
                }
            }
        )
    }

    if (showBreathingRateDialog) {
        RespiratoryRateDialog(
            onDismiss = { showBreathingRateDialog = false },
            onSaveRespiratoryRate = { breathsPerMin ->
                scope.launch {
                    dashboardError = null
                    try {
                        repository.logRespiratoryRate(
                            dateStr = selectedDateStr,
                            breathsPerMinute = breathsPerMin,
                            currentLog = selectedLog
                        )
                        showBreathingRateDialog = false
                    } catch (e: Exception) {
                        dashboardError = e.localizedMessage ?: "Failed to save breathing rate."
                    }
                }
            }
        )
    }

    if (showOutdoorSessionDialog) {
        OutdoorSessionDialog(
            tracker = outdoorTracker,
            userWeightKg = userProfile?.weightKg,
            onDismiss = {
                outdoorTracker.stopSession()
                showOutdoorSessionDialog = false
            },
            onSaveSession = { addedDistMeters, addedMins, addedBurn ->
                scope.launch {
                    dashboardError = null
                    try {
                        repository.logOutdoorSession(
                            dateStr = selectedDateStr,
                            addedDistanceMeters = addedDistMeters,
                            addedActiveMinutes = addedMins,
                            addedActiveCalories = addedBurn,
                            currentLog = selectedLog
                        )
                        outdoorTracker.resetSession()
                        showOutdoorSessionDialog = false
                    } catch (e: Exception) {
                        dashboardError = e.localizedMessage ?: "Failed to save outdoor session."
                    }
                }
            }
        )
    }
}

// ---------------- DASHBOARD HELPER COMPOSABLES ----------------

private data class ChefPlateShowcaseItem(
    val tag: String,
    val title: String,
    val macrosLine: String,
    val imageRes: Int,
    val accentColor: Color,
    val route: String
)

@Composable
private fun DailyPillarBadge(
    label: String,
    done: Boolean,
    accent: Color,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (done) accent.copy(alpha = 0.16f) else NourishDeep.copy(alpha = 0.55f),
        animationSpec = tween(NourishMotion.StandardMs),
        label = "pillar_bg_$label"
    )
    val borderColor by animateColorAsState(
        targetValue = if (done) accent.copy(alpha = 0.50f) else NourishLine,
        animationSpec = tween(NourishMotion.StandardMs),
        label = "pillar_border_$label"
    )
    val textColor by animateColorAsState(
        targetValue = if (done) NourishOat else NourishMuted,
        animationSpec = tween(NourishMotion.StandardMs),
        label = "pillar_text_$label"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (done) 1.02f else 1f,
        animationSpec = tween(NourishMotion.StandardMs),
        label = "pillar_scale_$label"
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = badgeScale
                scaleY = badgeScale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(0.75.dp, borderColor, RoundedCornerShape(12.dp))
            .bouncyClickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = label,
            tint = if (done) accent else NourishMuted.copy(alpha = 0.65f),
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun MacroMetricChip(
    label: String,
    grams: Long,
    targetGrams: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val animatedGrams = rememberAnimatedInt(grams.toInt())
    val ratio = (grams.toFloat() / targetGrams.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val animRatio = rememberAnimatedProgress(ratio)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(NourishDeep.copy(alpha = 0.48f))
            .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Text(
            text = "${animatedGrams}g / ${targetGrams}g",
            color = NourishOat,
            style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(NourishDeep)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animRatio)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun SlidingChefPlatesCarousel(
    onNavigate: (String) -> Unit
) {
    val plates = remember {
        listOf(
            ChefPlateShowcaseItem(
                tag = "HIGH PROTEIN",
                title = "Salmon Quinoa Bowl",
                macrosLine = "540 kcal · 38g protein · Low GI",
                imageRes = R.drawable.img_plate_salmon_grain,
                accentColor = NourishNeonMint,
                route = "recipes?category=Blood+Sugar+Friendly"
            ),
            ChefPlateShowcaseItem(
                tag = "METABOLIC FIBER",
                title = "Rainbow Veggie Bowl",
                macrosLine = "380 kcal · 18g protein · High Potassium",
                imageRes = R.drawable.img_plate_rainbow_salad,
                accentColor = NourishElectricTeal,
                route = "recipes?category=Heart+%26+BP+Friendly"
            ),
            ChefPlateShowcaseItem(
                tag = "HEALTHY FATS",
                title = "Avocado Sourdough",
                macrosLine = "320 kcal · 14g protein · Heart Healthy",
                imageRes = R.drawable.img_plate_avocado_toast,
                accentColor = NourishGold,
                route = "recipes?category=Weight+Management"
            ),
            ChefPlateShowcaseItem(
                tag = "ANTI-INFLAMMATORY",
                title = "Golden Turmeric Stew",
                macrosLine = "410 kcal · 24g protein · Calming",
                imageRes = R.drawable.img_plate_turmeric_curry,
                accentColor = NourishWarmCoral,
                route = "recipes?category=Liver+Health"
            ),
            ChefPlateShowcaseItem(
                tag = "DETOX GREENS",
                title = "Emerald Matcha Smoothie",
                macrosLine = "240 kcal · 12g protein · Antioxidant",
                imageRes = R.drawable.img_green_smoothie,
                accentColor = NourishMint,
                route = "recipes?category=Thyroid+%26+PCOS"
            ),
            ChefPlateShowcaseItem(
                tag = "BALANCED ENERGY",
                title = "Superfood Grain Medley",
                macrosLine = "460 kcal · 26g protein · Sustained Fuel",
                imageRes = R.drawable.img_superfood_bowl,
                accentColor = NourishPapaya,
                route = "recipes?category=High+Protein"
            )
        )
    }

    val reducedMotion = rememberReducedMotionEnabled()
    val loopMultiplier = 30
    val startIndex = remember(plates.size) { plates.size * (loopMultiplier / 2) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val isDragged by listState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(reducedMotion, isDragged) {
        if (!reducedMotion && !isDragged) {
            while (isActive) {
                if (!listState.isScrollInProgress) {
                    val scrolled = listState.scrollBy(1.35f)
                    if (scrolled == 0f || listState.firstVisibleItemIndex >= plates.size * (loopMultiplier - 2)) {
                        listState.scrollToItem(startIndex)
                    }
                }
                delay(20L)
            }
        }
    }

    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chef_plates_sliding_carousel"),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(count = Int.MAX_VALUE) { idx ->
            val dish = plates[idx % plates.size]
            val itemOffset = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == idx }
                ?.let { info ->
                    val viewportCenter = (listState.layoutInfo.viewportStartOffset + listState.layoutInfo.viewportEndOffset) / 2f
                    val itemCenter = info.offset + info.size / 2f
                    (abs(viewportCenter - itemCenter) / viewportCenter.coerceAtLeast(1f)).coerceIn(0f, 1f)
                } ?: 0.5f

            val cardScale = 1f - (itemOffset * 0.055f)
            val cardAlpha = 1f - (itemOffset * 0.16f)

            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(186.dp)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        0.75.dp,
                        Brush.verticalGradient(
                            listOf(dish.accentColor.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                        ),
                        RoundedCornerShape(22.dp)
                    )
                    .bouncyClickable { onNavigate(dish.route) }
            ) {
                Image(
                    painter = painterResource(id = dish.imageRes),
                    contentDescription = dish.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.45f to Color(0x880B1310),
                                1.0f to Color(0xF40B1310)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(dish.accentColor)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = dish.tag,
                            color = NourishDarkText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = dish.title,
                        color = NourishOat,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = dish.macrosLine,
                        color = dish.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyMealRhythmCard(
    meals: List<MealItem>,
    isReadOnly: Boolean,
    onQuickLog: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenPlanner: () -> Unit
) {
    val slots = listOf(
        Triple("Breakfast", "7:30 – 10:00 AM", NourishGold),
        Triple("Lunch", "12:30 – 2:30 PM", NourishNeonMint),
        Triple("Snack", "4:30 – 5:30 PM", NourishElectricTeal),
        Triple("Dinner", "7:00 – 9:00 PM", NourishWarmCoral)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(NourishCard)
            .border(0.75.dp, NourishLine, RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CIRCADIAN FUEL RHYTHM",
                    color = NourishElectricTeal,
                    style = com.example.ui.theme.NourishEditorialEyebrow
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Today's Meal Windows",
                    color = NourishOat,
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishMint.copy(alpha = 0.35f), CircleShape)
                    .bouncyClickable { onOpenPlanner() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Meal Plan",
                    color = NourishMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val loggedSlotCount = slots.count { (slotName, _, _) ->
            meals.any { it.mealType.equals(slotName, ignoreCase = true) }
        }
        var expandedSlotName by remember { mutableStateOf<String?>(null) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$loggedSlotCount / 4 windows logged",
                color = if (loggedSlotCount == 4) NourishNeonMint else NourishMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(NourishDeep)
            ) {
                val ratio = rememberAnimatedProgress(loggedSlotCount / 4f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(NourishNeonMint)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slots.forEach { (slotName, windowLabel, accent) ->
                val slotMeals = meals.filter { it.mealType.equals(slotName, ignoreCase = true) }
                val slotCalories = slotMeals.sumOf { it.calories }
                val slotP = slotMeals.sumOf { it.proteinGrams }
                val slotC = slotMeals.sumOf { it.carbsGrams }
                val slotF = slotMeals.sumOf { it.fatGrams }
                val hasLogged = slotMeals.isNotEmpty()
                val isSlotExpanded = expandedSlotName == slotName && hasLogged
                val slotBg by animateColorAsState(
                    targetValue = if (hasLogged) accent.copy(alpha = 0.08f) else NourishDeep2.copy(alpha = 0.65f),
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "slot_bg_$slotName"
                )
                val slotBorder by animateColorAsState(
                    targetValue = if (hasLogged) accent.copy(alpha = if (isSlotExpanded) 0.55f else 0.35f) else NourishLine,
                    animationSpec = tween(NourishMotion.StandardMs),
                    label = "slot_border_$slotName"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(slotBg)
                        .border(0.75.dp, slotBorder, RoundedCornerShape(14.dp))
                        .bouncyClickable(enabled = hasLogged || !isReadOnly) {
                            if (hasLogged) {
                                expandedSlotName = if (isSlotExpanded) null else slotName
                            } else {
                                onOpenScanner()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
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
                            Icon(
                                imageVector = if (hasLogged) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (hasLogged) accent else NourishMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slotName,
                                    color = NourishOat,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (hasLogged) slotMeals.joinToString { it.name } else windowLabel,
                                    color = if (hasLogged) accent else NourishMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (hasLogged) "$slotCalories kcal" else if (isReadOnly) "Skipped" else "Log ->",
                                color = if (hasLogged) NourishOat else NourishMint,
                                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            if (hasLogged) {
                                ExpandableWidgetChevron(expanded = isSlotExpanded, tint = accent)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isSlotExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MacroDistributionBar(
                                proteinGrams = slotP.toInt(),
                                carbsGrams = slotC.toInt(),
                                fatGrams = slotF.toInt(),
                                height = 5.dp,
                                showLegend = true
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${slotP}g P · ${slotC}g C · ${slotF}g F",
                                    color = NourishMuted,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp)
                                )
                                if (!isReadOnly) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onQuickLog() }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+ Add another",
                                            color = NourishMint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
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
}

@Composable
private fun StudioShowcaseSeriesCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    eyebrow: String,
    title: String,
    caption: String,
    accent: Color,
    surface: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(surface)
            .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
            .bouncyClickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                color = accent,
                style = com.example.ui.theme.NourishEditorialEyebrow.copy(fontSize = 9.sp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = NourishOat,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = caption,
                color = NourishMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Open $title",
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ---------------- LOGGED MEAL HAIRLINE ROW ----------------

@Composable
fun LoggedMealCard(
    meal: MealItem,
    canDelete: Boolean = true,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (meal.mealType.lowercase()) {
                                "breakfast" -> NourishGold.copy(alpha = 0.16f)
                                "lunch" -> NourishNeonMint.copy(alpha = 0.16f)
                                "dinner" -> NourishElectricTeal.copy(alpha = 0.16f)
                                else -> NourishViolet.copy(alpha = 0.16f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (meal.mealType.lowercase()) {
                            "breakfast" -> "🍳"
                            "lunch" -> "🥗"
                            "dinner" -> "🍲"
                            else -> "🍎"
                        },
                        fontSize = 19.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "${meal.mealType} · ${meal.name}",
                        color = NourishOat,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (expanded) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${meal.calories} Kcal  ·  ${meal.proteinGrams}g P · ${meal.carbsGrams}g C · ${meal.fatGrams}g F",
                        color = NourishMuted,
                        style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                ExpandableWidgetChevron(expanded = expanded, tint = NourishMuted)
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = NourishMuted.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 52.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MacroDistributionBar(
                    proteinGrams = meal.proteinGrams.toInt(),
                    carbsGrams = meal.carbsGrams.toInt(),
                    fatGrams = meal.fatGrams.toInt(),
                    height = 5.dp,
                    showLegend = true
                )
                if (meal.notes.isNotBlank()) {
                    Text(
                        text = meal.notes,
                        color = NourishMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun QuickAddMealSlot(
    label: String,
    defaultCalories: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NourishDeep2)
            .border(1.dp, NourishMint.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .bouncyClickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, color = NourishOat, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text("~$defaultCalories cal", color = NourishMint, fontSize = 9.sp)
        }
    }
}
