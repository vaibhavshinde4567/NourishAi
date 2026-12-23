package com.example.util

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "StepTrackerManager"
private const val PREFS_NAME = "nourish_step_tracker"
private const val KEY_BASELINE_DATE = "baseline_date"
private const val KEY_LAST_RAW_STEPS = "last_raw_steps"
private const val KEY_ACCUMULATED_STEPS = "accumulated_today_steps"
private const val KEY_ACTIVE_MINUTES_DATE = "active_minutes_date"
private const val KEY_ACTIVE_MINUTES = "active_minutes_today"

class StepTrackerManager(
    context: Context,
    private val dateProvider: () -> String = { DateUtils.todayString() },
    private val clockProvider: () -> Long = { System.currentTimeMillis() }
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val recentStepTimestampsMs = ArrayDeque<Long>()
    private var currentActiveMinuteEpoch = -1L
    private var stepsInCurrentMinute = 0

    private val _liveSteps = MutableStateFlow<Long?>(loadPersistedTodaySteps())
    val liveSteps: StateFlow<Long?> = _liveSteps.asStateFlow()

    private val _cadenceSpm = MutableStateFlow(0)
    val cadenceSpm: StateFlow<Int> = _cadenceSpm.asStateFlow()

    private val _activeMinutesToday = MutableStateFlow(loadPersistedActiveMinutes())
    val activeMinutesToday: StateFlow<Int> = _activeMinutesToday.asStateFlow()

    private val _isSensorAvailable = MutableStateFlow(stepSensor != null)
    val isSensorAvailable: StateFlow<Boolean> = _isSensorAvailable.asStateFlow()

    private val _hasPermission = MutableStateFlow(hasActivityRecognitionPermission(appContext))
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    private fun loadPersistedTodaySteps(): Long? {
        val today = dateProvider()
        val savedDate = prefs.getString(KEY_BASELINE_DATE, null)
        return if (savedDate == today) {
            prefs.getLong(KEY_ACCUMULATED_STEPS, 0L).coerceAtLeast(0L)
        } else {
            null
        }
    }

    private fun loadPersistedActiveMinutes(): Int {
        val today = dateProvider()
        val savedDate = prefs.getString(KEY_ACTIVE_MINUTES_DATE, null)
        return if (savedDate == today) {
            prefs.getInt(KEY_ACTIVE_MINUTES, 0).coerceIn(0, 1440)
        } else {
            0
        }
    }

    fun refreshPermissionState(): Boolean {
        val granted = hasActivityRecognitionPermission(appContext)
        _hasPermission.value = granted
        return granted
    }

    /**
     * Requests Android hardware sensor FIFO to flush buffered step counts immediately
     * so the Dashboard updates without waiting for lazy hardware batching intervals.
     */
    fun flushNow() {
        try {
            if (hasActivityRecognitionPermission(appContext)) {
                sensorManager?.flush(this)
            }
            refreshCadenceDecay()
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to flush step sensor: ${t.message}")
        }
    }

    fun refreshCadenceDecay() {
        val now = clockProvider()
        while (recentStepTimestampsMs.isNotEmpty() && now - recentStepTimestampsMs.first() > 15_000L) {
            recentStepTimestampsMs.removeFirst()
        }
        val lastStepAgeMs = recentStepTimestampsMs.lastOrNull()?.let { now - it } ?: Long.MAX_VALUE
        _cadenceSpm.value = if (lastStepAgeMs > 5_000L || recentStepTimestampsMs.size < 3) {
            0
        } else {
            computeCadenceSpm(recentStepTimestampsMs.toList(), now)
        }
    }

    fun startListening(): Boolean {
        val granted = refreshPermissionState()
        if (!granted) {
            Log.w(TAG, "ACTIVITY_RECOGNITION permission not granted; skipping hardware step listener.")
            return false
        }
        if (stepSensor != null && sensorManager != null) {
            return try {
                // maxReportLatencyUs = 0 forces real-time immediate delivery while screen is active
                val registered = sensorManager.registerListener(
                    this,
                    stepSensor,
                    SensorManager.SENSOR_DELAY_FASTEST,
                    0
                )
                stepDetectorSensor?.let { detector ->
                    sensorManager.registerListener(
                        this,
                        detector,
                        SensorManager.SENSOR_DELAY_UI,
                        0
                    )
                }
                sensorManager.flush(this)
                Log.d(TAG, "Step counter + detector registered: $registered")
                registered
            } catch (se: SecurityException) {
                Log.w(TAG, "SecurityException registering step sensor: ${se.message}")
                _hasPermission.value = false
                false
            } catch (t: Throwable) {
                Log.e(TAG, "Step sensor registration error: ${t.message}")
                false
            }
        } else {
            Log.w(TAG, "Step counter sensor not available on this device.")
            return false
        }
    }

    fun stopListening() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering step sensor", e)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val rawTotal = event.values.firstOrNull()?.toLong() ?: return
                recordRawSensorReading(rawTotal)
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                recordSingleStepPulse(clockProvider())
            }
        }
    }

    internal fun recordSingleStepPulse(timestampMs: Long) {
        recentStepTimestampsMs.addLast(timestampMs)
        while (recentStepTimestampsMs.isNotEmpty() && timestampMs - recentStepTimestampsMs.first() > 15_000L) {
            recentStepTimestampsMs.removeFirst()
        }
        _cadenceSpm.value = computeCadenceSpm(recentStepTimestampsMs.toList(), timestampMs)

        val minuteBucket = timestampMs / 60_000L
        if (minuteBucket != currentActiveMinuteEpoch) {
            currentActiveMinuteEpoch = minuteBucket
            stepsInCurrentMinute = 1
        } else {
            stepsInCurrentMinute++
            // Credit a real active minute once >= 20 steps occur within the same clock minute
            if (stepsInCurrentMinute == 20) {
                val today = dateProvider()
                val prev = loadPersistedActiveMinutes()
                val updated = (prev + 1).coerceIn(0, 1440)
                prefs.edit()
                    .putString(KEY_ACTIVE_MINUTES_DATE, today)
                    .putInt(KEY_ACTIVE_MINUTES, updated)
                    .apply()
                _activeMinutesToday.value = updated
            }
        }
    }

    internal fun recordRawSensorReading(rawTotal: Long): Long {
        val today = dateProvider()
        val savedDate = prefs.getString(KEY_BASELINE_DATE, null)
        val lastRaw = prefs.getLong(KEY_LAST_RAW_STEPS, -1L)
        val accumulated = prefs.getLong(KEY_ACCUMULATED_STEPS, 0L)

        val (newDate, newLastRaw, newAccumulated) = computeDailyStepTotal(
            savedDate = savedDate,
            todayDate = today,
            lastRawSteps = lastRaw,
            accumulatedSteps = accumulated,
            currentRawSteps = rawTotal
        )

        prefs.edit()
            .putString(KEY_BASELINE_DATE, newDate)
            .putLong(KEY_LAST_RAW_STEPS, newLastRaw)
            .putLong(KEY_ACCUMULATED_STEPS, newAccumulated)
            .apply()

        _liveSteps.value = newAccumulated
        return newAccumulated
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    companion object {
        fun hasActivityRecognitionPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        /**
         * Pure state-transition helper computing today's accumulated hardware step total
         * from `Sensor.TYPE_STEP_COUNTER`, handling day rollovers and device reboots cleanly.
         *
         * Returns Triple(dateStr, updatedLastRawSteps, updatedAccumulatedTodaySteps).
         */
        fun computeDailyStepTotal(
            savedDate: String?,
            todayDate: String,
            lastRawSteps: Long,
            accumulatedSteps: Long,
            currentRawSteps: Long
        ): Triple<String, Long, Long> {
            val safeRaw = currentRawSteps.coerceAtLeast(0L)
            if (savedDate == null || savedDate != todayDate || lastRawSteps < 0L) {
                // First sample of the day establishes the reference baseline
                return Triple(todayDate, safeRaw, 0L)
            }
            val delta = if (safeRaw < lastRawSteps) {
                // Device rebooted mid-day and cumulative sensor reset to 0
                safeRaw
            } else {
                (safeRaw - lastRawSteps).coerceAtLeast(0L)
            }
            val updatedTotal = (accumulatedSteps.coerceAtLeast(0L) + delta).coerceIn(0L, 100_000L)
            return Triple(todayDate, safeRaw, updatedTotal)
        }

        /**
         * Pure cadence calculator (steps/minute) strictly from real step pulse timestamps.
         * Returns 0 unless >= 3 recent steps span a valid walking window without long pauses.
         */
        fun computeCadenceSpm(timestampsMs: List<Long>, nowMs: Long): Int {
            val recent = timestampsMs.filter { nowMs - it in 0L..15_000L }.sorted()
            if (recent.size < 3) return 0
            val lastGap = nowMs - recent.last()
            if (lastGap > 5_000L) return 0
            val spanMs = (recent.last() - recent.first()).coerceAtLeast(1_000L)
            val intervals = (recent.size - 1).coerceAtLeast(1)
            val spm = ((intervals * 60_000.0) / spanMs).toInt()
            return spm.coerceIn(20, 220)
        }
    }
}
