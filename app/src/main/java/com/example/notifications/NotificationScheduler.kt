package com.example.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

enum class ReminderType(
    val id: String,
    val title: String,
    val description: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val deepLinkRoute: String,
    val notificationId: Int
) {
    MORNING_CHECKIN(
        id = "morning_checkin",
        title = "Morning Check-in",
        description = "Log overnight rest, fasting readings, and set today's plan",
        defaultHour = 8,
        defaultMinute = 0,
        deepLinkRoute = "planner",
        notificationId = 4101
    ),
    MEAL_REMINDER(
        id = "meal_reminder",
        title = "Meal & Diary Reminder",
        description = "Remember to log lunch/dinner calories and macros",
        defaultHour = 13,
        defaultMinute = 0,
        deepLinkRoute = "tracker",
        notificationId = 4102
    ),
    HYDRATION_REMINDER(
        id = "hydration_reminder",
        title = "Hydration Reminder",
        description = "Check daily water intake against your hydration goal",
        defaultHour = 10,
        defaultMinute = 30,
        deepLinkRoute = "health",
        notificationId = 4103
    ),
    WORKOUT_REMINDER(
        id = "workout_reminder",
        title = "Workout & Movement Cue",
        description = "Time for your planned mobility, walk, or workout session",
        defaultHour = 17,
        defaultMinute = 30,
        deepLinkRoute = "activity",
        notificationId = 4104
    ),
    SLEEP_ROUTINE(
        id = "sleep_routine",
        title = "Sleep Wind-Down Routine",
        description = "Start screen-free rest window for consistent recovery",
        defaultHour = 21,
        defaultMinute = 30,
        deepLinkRoute = "sleep",
        notificationId = 4105
    ),
    DAILY_SUMMARY(
        id = "daily_summary",
        title = "Evening Progress Summary",
        description = "Review today's real nutrition, steps, and wellness log",
        defaultHour = 20,
        defaultMinute = 30,
        deepLinkRoute = "insights",
        notificationId = 4106
    )
}

data class NotificationPreferences(
    val globalOptOut: Boolean = false,
    val enabledTypes: Set<ReminderType> = setOf(
        ReminderType.MORNING_CHECKIN,
        ReminderType.HYDRATION_REMINDER,
        ReminderType.SLEEP_ROUTINE
    ),
    val preferredHours: Map<ReminderType, Int> = ReminderType.entries.associateWith { it.defaultHour },
    val hydrationFrequencyHours: Int = 3,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7
)

object NotificationScheduler {
    private const val PREFS_NAME = "nourish_notification_prefs"
    private const val KEY_OPT_OUT = "global_opt_out"
    private const val KEY_HYDRATION_FREQ = "hydration_freq_hours"
    private const val KEY_QUIET_START = "quiet_start_hour"
    private const val KEY_QUIET_END = "quiet_end_hour"
    private const val KEY_ENABLED_PREFIX = "enabled_"
    private const val KEY_HOUR_PREFIX = "hour_"

    const val WORK_NAME_PREFIX = "nourish_reminder_"
    const val KEY_REMINDER_TYPE_ID = "reminder_type_id"

    fun getPreferences(context: Context): NotificationPreferences {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val defaults = NotificationPreferences()
        val enabled = ReminderType.entries.filter { type ->
            val defaultVal = type in defaults.enabledTypes
            prefs.getBoolean("$KEY_ENABLED_PREFIX${type.id}", defaultVal)
        }.toSet()
        val hours = ReminderType.entries.associateWith { type ->
            prefs.getInt("$KEY_HOUR_PREFIX${type.id}", type.defaultHour).coerceIn(0, 23)
        }
        return NotificationPreferences(
            globalOptOut = prefs.getBoolean(KEY_OPT_OUT, false),
            enabledTypes = enabled,
            preferredHours = hours,
            hydrationFrequencyHours = prefs.getInt(KEY_HYDRATION_FREQ, 3).coerceIn(2, 8),
            quietStartHour = prefs.getInt(KEY_QUIET_START, 22).coerceIn(0, 23),
            quietEndHour = prefs.getInt(KEY_QUIET_END, 7).coerceIn(0, 23)
        )
    }

    fun savePreferences(context: Context, prefsData: NotificationPreferences) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_OPT_OUT, prefsData.globalOptOut)
            .putInt(KEY_HYDRATION_FREQ, prefsData.hydrationFrequencyHours.coerceIn(2, 8))
            .putInt(KEY_QUIET_START, prefsData.quietStartHour.coerceIn(0, 23))
            .putInt(KEY_QUIET_END, prefsData.quietEndHour.coerceIn(0, 23))

        ReminderType.entries.forEach { type ->
            editor.putBoolean("$KEY_ENABLED_PREFIX${type.id}", type in prefsData.enabledTypes)
            editor.putInt(
                "$KEY_HOUR_PREFIX${type.id}",
                (prefsData.preferredHours[type] ?: type.defaultHour).coerceIn(0, 23)
            )
        }
        editor.apply()

        scheduleAllEnabled(context)
    }

    /**
     * Pure evaluator supporting both overnight quiet ranges (e.g. 22 -> 7)
     * and same-day quiet ranges (e.g. 13 -> 15).
     */
    fun isWithinQuietHours(hourOfDay: Int, quietStartHour: Int, quietEndHour: Int): Boolean {
        val h = hourOfDay.coerceIn(0, 23)
        val start = quietStartHour.coerceIn(0, 23)
        val end = quietEndHour.coerceIn(0, 23)
        if (start == end) return false
        return if (start > end) {
            h >= start || h < end
        } else {
            h in start until end
        }
    }

    /**
     * Timezone-aware delay calculation to the next occurrence of [targetHour]:[targetMinute].
     */
    fun computeNextDelayMillis(
        targetHour: Int,
        targetMinute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val now = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zoneId)
        var next = now
            .withHour(targetHour.coerceIn(0, 23))
            .withMinute(targetMinute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMillis().coerceAtLeast(60_000L)
    }

    fun scheduleAllEnabled(context: Context) {
        val prefs = getPreferences(context)
        val workManager = WorkManager.getInstance(context)

        if (prefs.globalOptOut) {
            cancelAll(context)
            return
        }

        ReminderType.entries.forEach { type ->
            val workName = "$WORK_NAME_PREFIX${type.id}"
            if (type !in prefs.enabledTypes) {
                workManager.cancelUniqueWork(workName)
            } else {
                val targetHour = prefs.preferredHours[type] ?: type.defaultHour
                val repeatHours = if (type == ReminderType.HYDRATION_REMINDER) {
                    prefs.hydrationFrequencyHours.toLong().coerceAtLeast(2L)
                } else {
                    24L
                }
                val initialDelayMs = if (type == ReminderType.HYDRATION_REMINDER) {
                    TimeUnit.HOURS.toMillis(repeatHours)
                } else {
                    computeNextDelayMillis(targetHour, type.defaultMinute)
                }

                val request = PeriodicWorkRequestBuilder<NourishNotificationWorker>(
                    repeatHours,
                    TimeUnit.HOURS
                )
                    .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                    .setInputData(workDataOf(KEY_REMINDER_TYPE_ID to type.id))
                    .addTag(workName)
                    .build()

                workManager.enqueueUniquePeriodicWork(
                    workName,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
            }
        }
    }

    fun cancelAll(context: Context) {
        val workManager = WorkManager.getInstance(context)
        ReminderType.entries.forEach { type ->
            workManager.cancelUniqueWork("$WORK_NAME_PREFIX${type.id}")
        }
    }
}
