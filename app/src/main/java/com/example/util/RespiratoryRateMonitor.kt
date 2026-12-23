package com.example.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TAG = "RespiratoryRateMonitor"

enum class BreathingSignalStatus {
    IDLE,
    CALIBRATING,
    MEASURING,
    TOO_MUCH_MOTION,
    COMPLETED
}

data class BreathingMeasurementState(
    val status: BreathingSignalStatus = BreathingSignalStatus.IDLE,
    val breathsPerMinute: Int? = null,
    val progressFraction: Float = 0f,
    val message: String = "Place phone flat on your chest or upper abdomen and breathe normally",
    val normalizedWave: List<Float> = emptyList()
)

/**
 * Pure chest-accelerometer respiratory rate signal processor (6..36 breaths/min).
 * Rejects walking/hand-shake motion artifacts so non-resting movement never produces fake rates.
 */
object RespiratorySignalProcessor {

    fun analyzeSamples(
        chestAxisSamples: List<Double>,
        timestampsMs: List<Long>,
        targetDurationMs: Long = 22_000L
    ): BreathingMeasurementState {
        if (chestAxisSamples.size < 30 || chestAxisSamples.size != timestampsMs.size) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.CALIBRATING,
                progressFraction = 0.05f,
                message = "Keep phone steady on chest — warming up sensor..."
            )
        }

        val elapsedMs = (timestampsMs.last() - timestampsMs.first()).coerceAtLeast(1L)
        val progress = (elapsedMs.toFloat() / targetDurationMs.toFloat()).coerceIn(0f, 1f)
        val avgDtMs = (elapsedMs.toDouble() / (chestAxisSamples.size - 1)).coerceIn(5.0, 200.0)

        // Motion artifact check across recent 2s window: normal chest breathing delta is tiny (<0.25 m/s²)
        val recentCount = ((2000.0 / avgDtMs).toInt()).coerceIn(10, chestAxisSamples.size)
        val recentSlice = chestAxisSamples.takeLast(recentCount)
        val recentMean = recentSlice.average()
        val recentStd = sqrt(recentSlice.map { (it - recentMean) * (it - recentMean) }.average())
        if (recentStd > 0.65) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.TOO_MUCH_MOTION,
                breathsPerMinute = null,
                progressFraction = progress,
                message = "Too much motion — rest phone gently on your chest while still"
            )
        }

        // Bandpass isolation for breathing (0.10 - 0.60 Hz): subtract 5s baseline & smooth 0.7s window
        val slowHalf = ((2500.0 / avgDtMs).toInt()).coerceIn(6, 120)
        val smoothHalf = ((350.0 / avgDtMs).toInt()).coerceIn(2, 20)

        val smoothed = DoubleArray(chestAxisSamples.size) { idx ->
            val from = (idx - smoothHalf).coerceAtLeast(0)
            val to = (idx + smoothHalf).coerceAtMost(chestAxisSamples.lastIndex)
            var sum = 0.0
            for (k in from..to) sum += chestAxisSamples[k]
            sum / (to - from + 1)
        }

        val detrended = DoubleArray(chestAxisSamples.size) { idx ->
            val from = (idx - slowHalf).coerceAtLeast(0)
            val to = (idx + slowHalf).coerceAtMost(chestAxisSamples.lastIndex)
            var sum = 0.0
            for (k in from..to) sum += smoothed[k]
            smoothed[idx] - (sum / (to - from + 1))
        }

        val trimStart = smoothHalf.coerceAtMost(detrended.size / 6)
        val trimEnd = (detrended.size - smoothHalf).coerceAtLeast(trimStart + 1)
        val clean = detrended.slice(trimStart until trimEnd)
        val cleanTs = timestampsMs.slice(trimStart until trimEnd)

        val cleanMean = clean.average()
        val cleanStd = sqrt(clean.map { (it - cleanMean) * (it - cleanMean) }.average())
        val spark = clean.takeLast(60)
        val maxAbs = spark.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(1e-4) ?: 1.0
        val wave = spark.map { (it / maxAbs).toFloat().coerceIn(-1f, 1f) }

        if (elapsedMs < 12_000L) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.MEASURING,
                progressFraction = progress,
                message = "Measuring chest rise (${elapsedMs / 1000}s / ${targetDurationMs / 1000}s)...",
                normalizedWave = wave
            )
        }

        if (cleanStd < 0.008) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.CALIBRATING,
                progressFraction = progress,
                message = "Very faint signal — ensure phone rests directly on chest",
                normalizedWave = wave
            )
        }

        // Detect breath peaks with >= 1650ms refractory window (max 36 breaths/min)
        val threshold = cleanStd * 0.35
        val peakTs = mutableListOf<Long>()
        var lastPeak = -10_000L
        for (i in 1 until clean.lastIndex) {
            val v = clean[i]
            if (v > threshold && v >= clean[i - 1] && v > clean[i + 1]) {
                val ts = cleanTs[i]
                if (ts - lastPeak >= 1650L) {
                    peakTs.add(ts)
                    lastPeak = ts
                }
            }
        }

        if (peakTs.size < 4) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.MEASURING,
                progressFraction = progress,
                message = "Keep breathing naturally (${elapsedMs / 1000}s / ${targetDurationMs / 1000}s)...",
                normalizedWave = wave
            )
        }

        val intervals = mutableListOf<Double>()
        for (i in 1 until peakTs.size) {
            val dt = (peakTs[i] - peakTs[i - 1]).toDouble()
            if (dt in 1650.0..10_000.0) {
                intervals.add(dt)
            }
        }

        if (intervals.size < 3) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.MEASURING,
                progressFraction = progress,
                message = "Holding steady for clean breath cycle...",
                normalizedWave = wave
            )
        }

        val sorted = intervals.sorted()
        val median = sorted[sorted.size / 2]
        val filtered = intervals.filter { it in (median * 0.65)..(median * 1.35) }
        if (filtered.size < 3) {
            return BreathingMeasurementState(
                status = BreathingSignalStatus.MEASURING,
                progressFraction = progress,
                message = "Irregular breathing pattern — continue resting calmly",
                normalizedWave = wave
            )
        }

        val bpm = (60_000.0 / filtered.average()).roundToInt().coerceIn(6, 36)
        val done = elapsedMs >= targetDurationMs
        return BreathingMeasurementState(
            status = if (done) BreathingSignalStatus.COMPLETED else BreathingSignalStatus.MEASURING,
            breathsPerMinute = bpm,
            progressFraction = progress,
            message = if (done) "Respiratory rate measured: $bpm breaths/min" else "Detecting ~ $bpm breaths/min...",
            normalizedWave = wave
        )
    }
}

class RespiratoryRateMonitor(
    context: Context
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val samples = mutableListOf<Double>()
    private val timestamps = mutableListOf<Long>()
    private var lastEvalMs = 0L

    private val _state = MutableStateFlow(BreathingMeasurementState())
    val state: StateFlow<BreathingMeasurementState> = _state.asStateFlow()

    val isSensorAvailable: Boolean = accelSensor != null

    fun start(): Boolean {
        if (accelSensor == null || sensorManager == null) {
            _state.value = BreathingMeasurementState(
                status = BreathingSignalStatus.IDLE,
                message = "Accelerometer sensor unavailable on this device."
            )
            return false
        }
        samples.clear()
        timestamps.clear()
        lastEvalMs = 0L
        _state.value = BreathingMeasurementState(
            status = BreathingSignalStatus.CALIBRATING,
            message = "Place phone flat on chest & breathe calmly..."
        )
        return try {
            sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME)
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting respiratory accelerometer", e)
            false
        }
    }

    fun stop() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val ax = event.values[0].toDouble()
        val ay = event.values[1].toDouble()
        val az = event.values[2].toDouble()
        // Total magnitude captures chest rise pitch tilt cleanly regardless of phone orientation angle
        val mag = sqrt(ax * ax + ay * ay + az * az)
        val nowMs = System.currentTimeMillis()
        samples.add(mag)
        timestamps.add(nowMs)

        while (timestamps.size > 1 && nowMs - timestamps.first() > 26_000L) {
            timestamps.removeAt(0)
            samples.removeAt(0)
        }

        if (nowMs - lastEvalMs >= 250L) {
            lastEvalMs = nowMs
            val result = RespiratorySignalProcessor.analyzeSamples(samples, timestamps, targetDurationMs = 22_000L)
            _state.value = result
            if (result.status == BreathingSignalStatus.COMPLETED && result.breathsPerMinute != null) {
                stop()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
