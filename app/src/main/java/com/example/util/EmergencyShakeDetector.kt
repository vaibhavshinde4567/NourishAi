package com.example.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

enum class ShakeSensitivity(
    val label: String,
    val gForceThreshold: Float,
    val requiredPeaks: Int
) {
    LOW("Low (Strong Shake)", 2.7f, 4),
    MEDIUM("Medium (Intentional)", 2.2f, 3),
    HIGH("High (Quick Shake)", 1.75f, 3)
}

/**
 * Pure multi-peak shake evaluator isolating logic from Android hardware callbacks
 * for deterministic Robolectric/unit verification.
 */
class ShakeDetectorEvaluator(
    private val cooldownMs: Long = 30_000L,
    private val windowMs: Long = 1_500L,
    private val minPeakSpacingMs: Long = 160L
) {
    private val peakTimestamps = ArrayDeque<Long>()
    private var lastTriggerMs = -1L

    fun evaluateSample(
        x: Float,
        y: Float,
        z: Float,
        nowMs: Long,
        sensitivity: ShakeSensitivity
    ): Boolean {
        if (lastTriggerMs > 0L && (nowMs - lastTriggerMs) < cooldownMs) {
            return false
        }

        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        if (gForce < sensitivity.gForceThreshold) {
            return false
        }

        val lastPeak = peakTimestamps.lastOrNull()
        if (lastPeak != null && (nowMs - lastPeak) < minPeakSpacingMs) {
            return false
        }

        peakTimestamps.addLast(nowMs)
        while (peakTimestamps.isNotEmpty() && (nowMs - peakTimestamps.first()) > windowMs) {
            peakTimestamps.removeFirst()
        }

        return if (peakTimestamps.size >= sensitivity.requiredPeaks) {
            peakTimestamps.clear()
            lastTriggerMs = nowMs
            true
        } else {
            false
        }
    }

    fun reset() {
        peakTimestamps.clear()
        lastTriggerMs = -1L
    }
}

class EmergencyShakeDetector(
    context: Context,
    private val onShakeDetected: () -> Unit
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val evaluator = ShakeDetectorEvaluator()

    fun isHardwareSupported(): Boolean = accelerometer != null

    fun start() {
        val sensor = accelerometer ?: return
        if (!isEnabled(appContext)) return
        evaluator.reset()
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (!isEnabled(appContext)) return
        val x = event.values.getOrNull(0) ?: return
        val y = event.values.getOrNull(1) ?: return
        val z = event.values.getOrNull(2) ?: return
        val triggered = evaluator.evaluateSample(
            x = x,
            y = y,
            z = z,
            nowMs = System.currentTimeMillis(),
            sensitivity = getSensitivity(appContext)
        )
        if (triggered) {
            onShakeDetected()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val PREFS_NAME = "nourish_emergency_prefs"
        private const val KEY_SHAKE_ENABLED = "shake_emergency_enabled"
        private const val KEY_SENSITIVITY = "shake_sensitivity"

        fun isEnabled(context: Context): Boolean {
            return context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_SHAKE_ENABLED, false)
        }

        fun setEnabled(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SHAKE_ENABLED, enabled)
                .apply()
        }

        fun getSensitivity(context: Context): ShakeSensitivity {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SENSITIVITY, ShakeSensitivity.MEDIUM.name)
            return ShakeSensitivity.entries.firstOrNull { it.name == raw } ?: ShakeSensitivity.MEDIUM
        }

        fun setSensitivity(context: Context, sensitivity: ShakeSensitivity) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SENSITIVITY, sensitivity.name)
                .apply()
        }
    }
}
