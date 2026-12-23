package com.example.data.fit

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.changes.DeletionChange
import androidx.health.connect.client.changes.UpsertionChange
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ChangesTokenRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private const val TAG = "HealthConnectRepo"
private const val HEALTH_CONNECT_PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
private const val HC_PREFS_NAME = "nourish_hc_changes_prefs"
private const val KEY_CHANGES_TOKEN = "hc_differential_changes_token"
private const val KEY_LAST_SYNC_MS = "hc_last_sync_epoch_ms"

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HeartRateDetail(
    val latestBpm: Int? = null,
    val minBpm: Int? = null,
    val maxBpm: Int? = null,
    val avgBpm: Int? = null,
    val sampleCount: Int = 0,
    val latestSampleTimeIso: String? = null,
    val originPackage: String? = null
)

data class StepsDetail(
    val totalSteps: Long = 0L,
    val recordCount: Int = 0,
    val originPackages: List<String> = emptyList()
)

data class SleepDetail(
    val totalHours: Double = 0.0,
    val sessionCount: Int = 0,
    val bedTimeLabel: String? = null,
    val wakeTimeLabel: String? = null,
    val stageMinutes: Map<String, Long> = emptyMap(),
    val originPackage: String? = null
)

data class ExerciseDetail(
    val id: String,
    val title: String,
    val exerciseTypeName: String,
    val durationMinutes: Long,
    val startTimeIso: String,
    val originPackage: String? = null
)

data class DifferentialSyncReport(
    val upsertedCount: Int = 0,
    val deletedCount: Int = 0,
    val tokenResetAndRebaselined: Boolean = false,
    val affectedDates: Set<String> = emptySet(),
    val latestTokenStored: Boolean = false
)

data class HealthConnectSummary(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasPermissions: Boolean = false,
    val backgroundReadSupported: Boolean = false,
    val backgroundReadGranted: Boolean = false,
    val steps: Long = 0L,
    val distanceMeters: Double = 0.0,
    val caloriesBurned: Double = 0.0,
    val avgHeartRateBpm: Int? = null,
    val sleepHours: Double? = null,
    val heartRateDetail: HeartRateDetail? = null,
    val stepsDetail: StepsDetail? = null,
    val sleepDetail: SleepDetail? = null,
    val exerciseSessions: List<ExerciseDetail> = emptyList(),
    val differentialReport: DifferentialSyncReport? = null,
    val originPackages: List<String> = emptyList(),
    val dailyStepBuckets: Map<String, Long> = emptyMap(),
    val lastSyncedAt: String? = null,
    val isSuccess: Boolean = false,
    val statusMessage: String? = null
)

class HealthConnectRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(HC_PREFS_NAME, Context.MODE_PRIVATE)

    val requiredPermissions: Set<String> = READ_PERMISSIONS

    fun checkAvailability(): HealthConnectAvailability {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return HealthConnectAvailability.UNAVAILABLE
        }
        return try {
            when (HealthConnectClient.getSdkStatus(appContext, HEALTH_CONNECT_PROVIDER_PACKAGE)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                    HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
                else -> HealthConnectAvailability.UNAVAILABLE
            }
        } catch (t: Throwable) {
            Log.w(TAG, "HealthConnect SDK status check unavailable: ${t.message}")
            HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun buildInstallOrUpdateIntent(): Intent {
        val uriString =
            "market://details?id=$HEALTH_CONNECT_PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getClientOrNull(): HealthConnectClient? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return try {
            HealthConnectClient.getOrCreate(appContext)
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to create HealthConnectClient: ${t.message}")
            null
        }
    }

    fun isBackgroundReadSupported(client: HealthConnectClient? = getClientOrNull()): Boolean {
        if (client == null) return false
        return try {
            client.features.getFeatureStatus(
                HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND
            ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun hasAllPermissions(): Boolean = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext false
        try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(READ_PERMISSIONS)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed reading Health Connect permissions: ${t.message}")
            false
        }
    }

    suspend fun hasStepsPermission(): Boolean = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext false
        try {
            val granted = client.permissionController.getGrantedPermissions()
            STEPS_READ_PERMISSION in granted
        } catch (t: Throwable) {
            Log.w(TAG, "Failed checking Health Connect steps permission: ${t.message}")
            false
        }
    }

    suspend fun getGrantedPermissionSet(): Set<String> = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext emptySet()
        try {
            client.permissionController.getGrantedPermissions()
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to fetch granted permissions: ${t.message}")
            emptySet()
        }
    }

    fun clearChangesToken() {
        prefs.edit().remove(KEY_CHANGES_TOKEN).apply()
    }

    internal fun getStoredChangesToken(): String? = prefs.getString(KEY_CHANGES_TOKEN, null)

    internal fun saveChangesToken(token: String) {
        prefs.edit()
            .putString(KEY_CHANGES_TOKEN, token)
            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            .apply()
    }

    /**
     * Performs differential sync using persistent Health Connect ChangesToken (`getChanges`),
     * automatically handling expired tokens via a clean re-baseline.
     */
    @SuppressLint("NewApi")
    suspend fun syncDifferentialChanges(
        granted: Set<String>? = null
    ): DifferentialSyncReport = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext DifferentialSyncReport()
        val activeGranted = granted ?: getGrantedPermissionSet()
        val recordTypes = buildSet {
            if (STEPS_READ_PERMISSION in activeGranted) add(StepsRecord::class)
            if (HEART_RATE_READ_PERMISSION in activeGranted) add(HeartRateRecord::class)
            if (SLEEP_READ_PERMISSION in activeGranted) add(SleepSessionRecord::class)
            if (CALORIES_READ_PERMISSION in activeGranted) add(TotalCaloriesBurnedRecord::class)
            if (DISTANCE_READ_PERMISSION in activeGranted) add(DistanceRecord::class)
            if (EXERCISE_READ_PERMISSION in activeGranted) add(ExerciseSessionRecord::class)
        }
        if (recordTypes.isEmpty()) return@withContext DifferentialSyncReport()

        return@withContext try {
            var token = getStoredChangesToken()
            var rebaselined = false
            if (token.isNullOrBlank()) {
                token = client.getChangesToken(ChangesTokenRequest(recordTypes = recordTypes))
                saveChangesToken(token)
                return@withContext DifferentialSyncReport(
                    tokenResetAndRebaselined = true,
                    latestTokenStored = true
                )
            }

            var upserts = 0
            var deletes = 0
            val affectedDates = mutableSetOf<String>()
            val zone = ZoneId.systemDefault()
            val dateFmt = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE

            var hasMore = true
            while (hasMore) {
                val changesResp = client.getChanges(token!!)
                if (changesResp.changesTokenExpired) {
                    clearChangesToken()
                    val freshToken = client.getChangesToken(ChangesTokenRequest(recordTypes = recordTypes))
                    saveChangesToken(freshToken)
                    rebaselined = true
                    break
                }
                for (change in changesResp.changes) {
                    when (change) {
                        is UpsertionChange -> {
                            upserts++
                            extractRecordInstant(change.record)?.let { instant ->
                                affectedDates.add(instant.atZone(zone).toLocalDate().format(dateFmt))
                            }
                        }
                        is DeletionChange -> {
                            deletes++
                        }
                    }
                }
                token = changesResp.nextChangesToken
                saveChangesToken(token)
                hasMore = changesResp.hasMore
            }

            DifferentialSyncReport(
                upsertedCount = upserts,
                deletedCount = deletes,
                tokenResetAndRebaselined = rebaselined,
                affectedDates = affectedDates,
                latestTokenStored = true
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Health Connect differential sync error: ${t.message}")
            DifferentialSyncReport()
        }
    }

    @SuppressLint("NewApi")
    private fun extractRecordInstant(record: androidx.health.connect.client.records.Record): Instant? {
        return when (record) {
            is StepsRecord -> record.endTime
            is DistanceRecord -> record.endTime
            is TotalCaloriesBurnedRecord -> record.endTime
            is HeartRateRecord -> record.samples.lastOrNull()?.time ?: record.endTime
            is SleepSessionRecord -> record.endTime
            is ExerciseSessionRecord -> record.endTime
            else -> null
        }
    }

    /**
     * Reads genuine Health Connect records + aggregates for TODAY [00:00, now], including
     * typed HeartRateRecord samples, SleepSessionRecord stages, Steps origins, Distance, Calories,
     * and ExerciseSessionRecord sessions.
     */
    @SuppressLint("NewApi")
    suspend fun syncTodayFast(): HealthConnectSummary = withContext(Dispatchers.IO) {
        val availability = checkAvailability()
        if (availability == HealthConnectAvailability.UNAVAILABLE) {
            return@withContext HealthConnectSummary(
                availability = availability,
                hasPermissions = false,
                isSuccess = false,
                statusMessage = "Health Connect unavailable on this device. Using device step sensor."
            )
        }
        if (availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
            return@withContext HealthConnectSummary(
                availability = availability,
                hasPermissions = false,
                isSuccess = false,
                statusMessage = "Health Connect update required. Tap Install / Update or use device step sensor."
            )
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext HealthConnectSummary(
                availability = HealthConnectAvailability.UNAVAILABLE,
                hasPermissions = false,
                isSuccess = false,
                statusMessage = "Health Connect requires Android 8.0+. Using hardware step sensor."
            )
        }

        val client = getClientOrNull() ?: return@withContext HealthConnectSummary(
            availability = HealthConnectAvailability.UNAVAILABLE,
            hasPermissions = false,
            isSuccess = false,
            statusMessage = "Unable to initialize Health Connect client."
        )

        val granted = getGrantedPermissionSet()
        val hasStepsPerm = STEPS_READ_PERMISSION in granted
        val bgSupported = isBackgroundReadSupported(client)
        val bgGranted = BACKGROUND_READ_PERMISSION in granted

        if (granted.none { it in READ_PERMISSIONS }) {
            return@withContext HealthConnectSummary(
                availability = availability,
                hasPermissions = false,
                backgroundReadSupported = bgSupported,
                backgroundReadGranted = bgGranted,
                isSuccess = false,
                statusMessage = "Grant Health Connect permissions to sync steps, heart rate, sleep, distance, and workouts."
            )
        }

        return@withContext try {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfToday = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()
            val todayRange = TimeRangeFilter.between(startOfToday, now)

            val metrics = buildSet {
                if (STEPS_READ_PERMISSION in granted) add(StepsRecord.COUNT_TOTAL)
                if (DISTANCE_READ_PERMISSION in granted) add(DistanceRecord.DISTANCE_TOTAL)
                if (CALORIES_READ_PERMISSION in granted) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
                if (HEART_RATE_READ_PERMISSION in granted) add(HeartRateRecord.BPM_AVG)
                if (SLEEP_READ_PERMISSION in granted) add(SleepSessionRecord.SLEEP_DURATION_TOTAL)
            }

            val response = if (metrics.isNotEmpty()) {
                client.aggregate(
                    AggregateRequest(metrics = metrics, timeRangeFilter = todayRange)
                )
            } else null

            val todaySteps = (response?.get(StepsRecord.COUNT_TOTAL) ?: 0L).coerceIn(0L, 100_000L)
            val todayDistance = response?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters ?: 0.0
            val todayCalories = response?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories ?: 0.0
            val avgHrAgg = response?.get(HeartRateRecord.BPM_AVG)?.toInt()?.takeIf { it in 30..250 }

            val hrDetail = if (HEART_RATE_READ_PERMISSION in granted) {
                readHeartRateDetail(client, todayRange, avgHrAgg)
            } else null

            val stepsDetail = if (STEPS_READ_PERMISSION in granted) {
                readStepsDetail(client, todayRange, todaySteps)
            } else null

            // Sleep window commonly crosses midnight (18:00 yesterday -> now)
            val sleepLookbackStart = today.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
            val sleepDetail = if (SLEEP_READ_PERMISSION in granted) {
                readSleepDetail(
                    client = client,
                    range = TimeRangeFilter.between(sleepLookbackStart, now),
                    fallbackDuration = response?.get(SleepSessionRecord.SLEEP_DURATION_TOTAL)
                )
            } else null

            val exercises = if (EXERCISE_READ_PERMISSION in granted) {
                readExerciseSessions(client, todayRange)
            } else emptyList()

            val diffReport = syncDifferentialChanges(granted)

            val origins = buildSet {
                stepsDetail?.originPackages?.let { addAll(it) }
                hrDetail?.originPackage?.let { add(it) }
                sleepDetail?.originPackage?.let { add(it) }
                exercises.mapNotNull { it.originPackage }.forEach { add(it) }
            }.toList()

            val resolvedSleepHours = sleepDetail?.totalHours?.takeIf { it > 0.0 }
                ?: response?.get(SleepSessionRecord.SLEEP_DURATION_TOTAL)?.let {
                    (it.toMinutes() / 60.0).coerceIn(0.0, 24.0)
                }

            val resolvedAvgHr = hrDetail?.latestBpm ?: hrDetail?.avgBpm ?: avgHrAgg

            val syncedTime = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date())
            HealthConnectSummary(
                availability = availability,
                hasPermissions = granted.containsAll(READ_PERMISSIONS),
                backgroundReadSupported = bgSupported,
                backgroundReadGranted = bgGranted,
                steps = todaySteps,
                distanceMeters = todayDistance,
                caloriesBurned = todayCalories,
                avgHeartRateBpm = resolvedAvgHr,
                sleepHours = resolvedSleepHours,
                heartRateDetail = hrDetail,
                stepsDetail = stepsDetail,
                sleepDetail = sleepDetail,
                exerciseSessions = exercises,
                differentialReport = diffReport,
                originPackages = origins,
                dailyStepBuckets = mapOf(DateUtils.todayString() to todaySteps),
                lastSyncedAt = syncedTime,
                isSuccess = true,
                statusMessage = buildString {
                    append("Synced via Health Connect ($syncedTime)")
                    if (origins.isNotEmpty()) {
                        append(" · ${origins.joinToString(", ") { shortPackageLabel(it) }}")
                    }
                }
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Health Connect today aggregation failed", t)
            HealthConnectSummary(
                availability = availability,
                hasPermissions = hasStepsPerm,
                backgroundReadSupported = bgSupported,
                backgroundReadGranted = bgGranted,
                isSuccess = false,
                statusMessage = t.localizedMessage ?: "Health Connect sync failed."
            )
        }
    }

    @SuppressLint("NewApi")
    private suspend fun readHeartRateDetail(
        client: HealthConnectClient,
        range: TimeRangeFilter,
        aggregateAvgBpm: Int?
    ): HeartRateDetail? {
        return try {
            val records = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = range
                )
            ).records
            val allSamples = records.flatMap { rec ->
                rec.samples.map { sample ->
                    Triple(sample.beatsPerMinute.toInt(), sample.time, rec.metadata.dataOrigin.packageName)
                }
            }.filter { it.first in 30..250 }
                .sortedBy { it.second }

            if (allSamples.isEmpty()) {
                aggregateAvgBpm?.let { HeartRateDetail(avgBpm = it) }
            } else {
                val latest = allSamples.last()
                val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
                HeartRateDetail(
                    latestBpm = latest.first,
                    minBpm = allSamples.minOf { it.first },
                    maxBpm = allSamples.maxOf { it.first },
                    avgBpm = aggregateAvgBpm ?: (allSamples.sumOf { it.first } / allSamples.size),
                    sampleCount = allSamples.size,
                    latestSampleTimeIso = timeFmt.format(Date.from(latest.second)),
                    originPackage = latest.third
                )
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed reading HeartRateRecord samples: ${t.message}")
            aggregateAvgBpm?.let { HeartRateDetail(avgBpm = it) }
        }
    }

    @SuppressLint("NewApi")
    private suspend fun readStepsDetail(
        client: HealthConnectClient,
        range: TimeRangeFilter,
        dedupedTotal: Long
    ): StepsDetail {
        return try {
            val records = client.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = range
                )
            ).records
            val origins = records.map { it.metadata.dataOrigin.packageName }.distinct()
            StepsDetail(
                totalSteps = dedupedTotal,
                recordCount = records.size,
                originPackages = origins
            )
        } catch (t: Throwable) {
            StepsDetail(totalSteps = dedupedTotal)
        }
    }

    @SuppressLint("NewApi")
    private suspend fun readSleepDetail(
        client: HealthConnectClient,
        range: TimeRangeFilter,
        fallbackDuration: Duration?
    ): SleepDetail? {
        return try {
            val records = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = range
                )
            ).records
            if (records.isEmpty()) {
                val hrs = fallbackDuration?.let { it.toMinutes() / 60.0 } ?: 0.0
                return if (hrs > 0.0) SleepDetail(totalHours = hrs) else null
            }
            val totalMinutes = records.sumOf { rec ->
                Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
            }
            val stageMinutes = summarizeSleepStages(
                records.flatMap { rec ->
                    rec.stages.map { stage ->
                        stage.stage to Duration.between(stage.startTime, stage.endTime).toMinutes().coerceAtLeast(0L)
                    }
                }
            )
            val earliest = records.minByOrNull { it.startTime }
            val latest = records.maxByOrNull { it.endTime }
            val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            SleepDetail(
                totalHours = ((totalMinutes / 60.0) * 10.0).toInt() / 10.0,
                sessionCount = records.size,
                bedTimeLabel = earliest?.let { timeFmt.format(Date.from(it.startTime)) },
                wakeTimeLabel = latest?.let { timeFmt.format(Date.from(it.endTime)) },
                stageMinutes = stageMinutes,
                originPackage = latest?.metadata?.dataOrigin?.packageName
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Failed reading SleepSessionRecord: ${t.message}")
            null
        }
    }

    @SuppressLint("NewApi")
    private suspend fun readExerciseSessions(
        client: HealthConnectClient,
        range: TimeRangeFilter
    ): List<ExerciseDetail> {
        return try {
            val records = client.readRecords(
                ReadRecordsRequest(
                    recordType = ExerciseSessionRecord::class,
                    timeRangeFilter = range
                )
            ).records
            val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            records.mapIndexed { idx, rec ->
                val mins = Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(1L)
                val typeLabel = exerciseTypeLabel(rec.exerciseType)
                ExerciseDetail(
                    id = rec.metadata.id.ifBlank { "hc_ex_$idx" },
                    title = rec.title?.takeIf { it.isNotBlank() } ?: typeLabel,
                    exerciseTypeName = typeLabel,
                    durationMinutes = mins,
                    startTimeIso = timeFmt.format(Date.from(rec.startTime)),
                    originPackage = rec.metadata.dataOrigin.packageName
                )
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed reading ExerciseSessionRecord: ${t.message}")
            emptyList()
        }
    }

    @SuppressLint("NewApi")
    suspend fun syncWeeklyStepBuckets(): Map<String, Long> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext emptyMap()
        val client = getClientOrNull() ?: return@withContext emptyMap()
        return@withContext try {
            val granted = client.permissionController.getGrantedPermissions()
            if (STEPS_READ_PERMISSION !in granted) return@withContext emptyMap()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val now = Instant.now()
            val recentDates = DateUtils.lastNDays(7)
            val dailyBuckets = mutableMapOf<String, Long>()
            for (i in recentDates.indices) {
                val dayDate = today.minusDays((recentDates.size - 1 - i).toLong())
                val dayStart = dayDate.atStartOfDay(zone).toInstant()
                val dayEnd = if (dayDate == today) now else dayDate.plusDays(1).atStartOfDay(zone).toInstant()
                val dayAgg = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                    )
                )
                dailyBuckets[recentDates[i]] = (dayAgg[StepsRecord.COUNT_TOTAL] ?: 0L).coerceIn(0L, 100_000L)
            }
            dailyBuckets
        } catch (t: Throwable) {
            Log.w(TAG, "Failed fetching weekly Health Connect step buckets: ${t.message}")
            emptyMap()
        }
    }

    @SuppressLint("NewApi")
    suspend fun syncHealthData(): HealthConnectSummary {
        val today = syncTodayFast()
        if (!today.isSuccess) return today
        val weekly = syncWeeklyStepBuckets()
        return today.copy(dailyStepBuckets = if (weekly.isNotEmpty()) weekly else today.dailyStepBuckets)
    }

    companion object {
        val STEPS_READ_PERMISSION: String = HealthPermission.getReadPermission(StepsRecord::class)
        val HEART_RATE_READ_PERMISSION: String = HealthPermission.getReadPermission(HeartRateRecord::class)
        val SLEEP_READ_PERMISSION: String = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val CALORIES_READ_PERMISSION: String = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val DISTANCE_READ_PERMISSION: String = HealthPermission.getReadPermission(DistanceRecord::class)
        val EXERCISE_READ_PERMISSION: String = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val BACKGROUND_READ_PERMISSION: String = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND

        val READ_PERMISSIONS: Set<String> = setOf(
            STEPS_READ_PERMISSION,
            HEART_RATE_READ_PERMISSION,
            SLEEP_READ_PERMISSION,
            CALORIES_READ_PERMISSION,
            DISTANCE_READ_PERMISSION,
            EXERCISE_READ_PERMISSION
        )

        fun createPermissionsContract() =
            PermissionController.createRequestPermissionResultContract(HEALTH_CONNECT_PROVIDER_PACKAGE)

        /**
         * Combines step counts across cloud logs, Health Connect, Google Fit REST, and device
         * pedometer without inventing synthetic fallback step counts or double-counting.
         */
        fun mergeDailySteps(
            cloudSteps: Long,
            healthConnectSteps: Long? = null,
            googleFitSteps: Long? = null,
            sensorSteps: Long? = null
        ): Long {
            return listOfNotNull(
                cloudSteps.takeIf { it >= 0L },
                healthConnectSteps?.takeIf { it >= 0L },
                googleFitSteps?.takeIf { it >= 0L },
                sensorSteps?.takeIf { it >= 0L }
            ).maxOrNull()?.coerceIn(0L, 100_000L) ?: 0L
        }

        /**
         * Aggregates recorded Health Connect sleep stage durations into human-readable categories.
         * Never invents REM/Deep stages if the provider did not supply them.
         */
        fun summarizeSleepStages(stagePairs: List<Pair<Int, Long>>): Map<String, Long> {
            if (stagePairs.isEmpty()) return emptyMap()
            val out = linkedMapOf<String, Long>()
            for ((stageType, mins) in stagePairs) {
                if (mins <= 0L) continue
                val label = when (stageType) {
                    SleepSessionRecord.STAGE_TYPE_DEEP -> "Deep"
                    SleepSessionRecord.STAGE_TYPE_REM -> "REM"
                    SleepSessionRecord.STAGE_TYPE_LIGHT -> "Light"
                    SleepSessionRecord.STAGE_TYPE_AWAKE -> "Awake"
                    SleepSessionRecord.STAGE_TYPE_SLEEPING -> "Asleep"
                    else -> continue
                }
                out[label] = (out[label] ?: 0L) + mins
            }
            return out
        }

        fun shortPackageLabel(pkg: String): String {
            return when {
                pkg.contains("fitness", ignoreCase = true) -> "Google Fit / Wearable"
                pkg.contains("samsung", ignoreCase = true) -> "Samsung Health"
                pkg.contains("fitbit", ignoreCase = true) -> "Fitbit"
                pkg.contains("garmin", ignoreCase = true) -> "Garmin"
                pkg.contains("xiaomi", ignoreCase = true) || pkg.contains("zepp", ignoreCase = true) -> "Wearable App"
                pkg.contains("healthdata", ignoreCase = true) -> "Health Connect"
                else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
        }

        private fun exerciseTypeLabel(type: Int): String = when (type) {
            ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
            ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> "Running"
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> "Cycling"
            ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
            ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
            ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
            ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> "Stretching"
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL,
            ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
            else -> "Workout"
        }
    }
}
