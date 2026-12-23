package com.example.util

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class SleepWindowSummary(
    val durationHours: Double,
    val bedtimeLabel: String,
    val wakeTimeLabel: String,
    val sourceLabel: String
)

/**
 * Tracks real overnight phone inactivity windows (Bedtime -> Wake-Up) so users without a wearable
 * have grounded overnight sleep duration rather than synthetic hardcoded defaults.
 */
class SleepWindowTracker(
    context: Context,
    private val clockProvider: () -> Long = { System.currentTimeMillis() },
    private val dateProvider: () -> String = { DateUtils.todayString() }
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBedtimeWindowActive(): Boolean {
        return prefs.getLong(KEY_BEDTIME_START_MS, -1L) > 0L
    }

    fun getBedtimeStartLabel(): String? {
        val ms = prefs.getLong(KEY_BEDTIME_START_MS, -1L)
        if (ms <= 0L) return null
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
    }

    fun startBedtimeWindow() {
        prefs.edit()
            .putLong(KEY_BEDTIME_START_MS, clockProvider())
            .apply()
    }

    /**
     * Ends an active bedtime window on wake-up and computes exact duration (in hours).
     * Returns null if elapsed time was under 30 minutes (accidental tap).
     */
    fun endBedtimeOnWake(): SleepWindowSummary? {
        val startMs = prefs.getLong(KEY_BEDTIME_START_MS, -1L)
        if (startMs <= 0L) return null
        val endMs = clockProvider()
        prefs.edit().remove(KEY_BEDTIME_START_MS).apply()

        val hours = computeWindowHours(startMs, endMs) ?: return null
        val summary = formatSummary(startMs, endMs, hours, "Bedtime Window")
        saveTodaySummary(summary, startMs, endMs)
        return summary
    }

    /**
     * Automatically updates inactivity timestamps when the app/screen goes inactive overnight
     * (after 9 PM) and records an inferred overnight rest gap on morning resume if >= 3.0 hours.
     */
    fun recordAppBackground() {
        val nowMs = clockProvider()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour >= 20 || hour < 5) {
            prefs.edit().putLong(KEY_LAST_NIGHT_INACTIVE_MS, nowMs).apply()
        }
    }

    fun evaluateMorningResume(): SleepWindowSummary? {
        val nowMs = clockProvider()
        val lastInactive = prefs.getLong(KEY_LAST_NIGHT_INACTIVE_MS, -1L)
        if (lastInactive <= 0L) return getTodaySummary()

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val gapHours = (nowMs - lastInactive) / 3_600_000.0
        if (hour in 4..12 && gapHours in 3.0..14.0) {
            prefs.edit().remove(KEY_LAST_NIGHT_INACTIVE_MS).apply()
            val summary = formatSummary(lastInactive, nowMs, gapHours, "Overnight Phone Rest")
            saveTodaySummary(summary, lastInactive, nowMs)
            return summary
        }
        return getTodaySummary()
    }

    fun getTodaySummary(): SleepWindowSummary? {
        val today = dateProvider()
        if (prefs.getString(KEY_SAVED_DATE, null) != today) return null
        val startMs = prefs.getLong(KEY_SAVED_START_MS, -1L)
        val endMs = prefs.getLong(KEY_SAVED_END_MS, -1L)
        val hours = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_SAVED_HOURS_BITS, 0L))
        val source = prefs.getString(KEY_SAVED_SOURCE, null) ?: return null
        if (startMs <= 0L || endMs <= startMs || hours <= 0.0) return null
        return formatSummary(startMs, endMs, hours, source)
    }

    private fun saveTodaySummary(summary: SleepWindowSummary, startMs: Long, endMs: Long) {
        prefs.edit()
            .putString(KEY_SAVED_DATE, dateProvider())
            .putLong(KEY_SAVED_START_MS, startMs)
            .putLong(KEY_SAVED_END_MS, endMs)
            .putLong(KEY_SAVED_HOURS_BITS, java.lang.Double.doubleToRawLongBits(summary.durationHours))
            .putString(KEY_SAVED_SOURCE, summary.sourceLabel)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "nourish_sleep_window"
        private const val KEY_BEDTIME_START_MS = "bedtime_start_ms"
        private const val KEY_LAST_NIGHT_INACTIVE_MS = "last_night_inactive_ms"
        private const val KEY_SAVED_DATE = "saved_sleep_date"
        private const val KEY_SAVED_START_MS = "saved_start_ms"
        private const val KEY_SAVED_END_MS = "saved_end_ms"
        private const val KEY_SAVED_HOURS_BITS = "saved_hours_bits"
        private const val KEY_SAVED_SOURCE = "saved_source"

        fun computeWindowHours(startMs: Long, endMs: Long): Double? {
            if (endMs <= startMs) return null
            val hours = (endMs - startMs) / 3_600_000.0
            return if (hours in 0.5..18.0) kotlin.math.round(hours * 10.0) / 10.0 else null
        }

        fun formatSummary(
            startMs: Long,
            endMs: Long,
            hours: Double,
            sourceLabel: String
        ): SleepWindowSummary {
            val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            val rounded = (kotlin.math.round(hours * 10.0) / 10.0).coerceIn(0.5, 24.0)
            return SleepWindowSummary(
                durationHours = rounded,
                bedtimeLabel = fmt.format(Date(startMs)),
                wakeTimeLabel = fmt.format(Date(endMs)),
                sourceLabel = sourceLabel
            )
        }
    }
}
