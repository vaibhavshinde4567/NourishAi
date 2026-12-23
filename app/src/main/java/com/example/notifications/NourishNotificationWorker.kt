package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.widget.WidgetSnapshotStore
import java.util.Calendar

class NourishNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = NotificationScheduler.getPreferences(applicationContext)
        if (prefs.globalOptOut) return Result.success()

        val typeId = inputData.getString(NotificationScheduler.KEY_REMINDER_TYPE_ID)
            ?: return Result.success()
        val type = ReminderType.entries.firstOrNull { it.id == typeId } ?: return Result.success()

        if (type !in prefs.enabledTypes) return Result.success()

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (NotificationScheduler.isWithinQuietHours(currentHour, prefs.quietStartHour, prefs.quietEndHour)) {
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val snapshot = WidgetSnapshotStore.load(applicationContext)
        // Skip redundant hydration reminder if today's goal was already reached
        if (type == ReminderType.HYDRATION_REMINDER &&
            snapshot.waterMl >= snapshot.waterGoalMl &&
            snapshot.waterGoalMl > 0L
        ) {
            return Result.success()
        }

        val messageBody = buildContextualBody(type, snapshot.privacyMode, snapshot)
        postNotification(applicationContext, type, messageBody)
        return Result.success()
    }

    private fun buildContextualBody(
        type: ReminderType,
        privacyLocked: Boolean,
        snapshot: com.example.widget.WidgetSnapshot
    ): String {
        if (privacyLocked) {
            return type.description
        }
        return when (type) {
            ReminderType.HYDRATION_REMINDER -> {
                if (snapshot.waterMl > 0L) {
                    "Water logged today: ${snapshot.waterMl} / ${snapshot.waterGoalMl} ml. Take a mindful sip."
                } else {
                    "Stay hydrated — tap to log your first glass of water today."
                }
            }
            ReminderType.MEAL_REMINDER -> {
                if (snapshot.mealsLoggedCount > 0) {
                    "${snapshot.mealsLoggedCount} meal(s) logged (${snapshot.caloriesConsumed} kcal). Keep your diary up to date."
                } else {
                    "No meals logged yet today. Log or scan your plate in Nourish AI."
                }
            }
            ReminderType.DAILY_SUMMARY -> {
                if (snapshot.steps > 0L || snapshot.mealsLoggedCount > 0) {
                    "Today's log: ${snapshot.steps} steps • ${snapshot.caloriesConsumed} kcal • ${snapshot.waterMl} ml water."
                } else {
                    "Review your daily wellness plan and log today's progress."
                }
            }
            else -> type.description
        }
    }

    companion object {
        const val CHANNEL_ID = "nourish_wellness_alerts_v2"
        private const val INSTANT_NOTIFICATION_ID = 4199

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nourish Wellness Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority hydration, meal, glucose, workout, and sleep reminders displayed on your screen."
                    enableLights(true)
                    enableVibration(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun postNotification(context: Context, type: ReminderType, body: String) {
            if (!hasNotificationPermission(context)) return
            ensureChannel(context)
            val intent = WidgetSnapshotStore.buildDeepLinkIntent(context, type.deepLinkRoute)
            val pendingIntent = PendingIntent.getActivity(
                context,
                type.notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(type.title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(type.notificationId, notification)
        }

        fun postInstantSmartNotification(
            context: Context,
            waterMl: Long,
            waterGoalMl: Long,
            caloriesConsumed: Long,
            calorieGoal: Long,
            steps: Long
        ) {
            if (!hasNotificationPermission(context)) return
            ensureChannel(context)
            val prefs = NotificationScheduler.getPreferences(context)
            val privacyLocked = WidgetSnapshotStore.isPrivacyMode(context)

            val (title, body, route) = when {
                privacyLocked -> Triple(
                    "Nourish AI Daily Check-In",
                    "Tap to review today's nutrition, hydration, and activity milestones.",
                    "dashboard"
                )
                waterMl < waterGoalMl -> Triple(
                    "Hydration & Wellness Check",
                    "Water: $waterMl / $waterGoalMl ml • Fuel: $caloriesConsumed / $calorieGoal kcal • Steps: $steps. Tap to log a glass.",
                    "dashboard"
                )
                caloriesConsumed < (calorieGoal * 0.6f) -> Triple(
                    "Nutrition Rhythm Reminder",
                    "You've logged $caloriesConsumed / $calorieGoal kcal and $steps steps today. Keep your meals balanced.",
                    "tracker"
                )
                else -> Triple(
                    "Daily Momentum On Track",
                    "Today: $caloriesConsumed kcal • $waterMl ml water • $steps steps. Tap to view Insights.",
                    "insights"
                )
            }

            val intent = WidgetSnapshotStore.buildDeepLinkIntent(context, route)
            val pendingIntent = PendingIntent.getActivity(
                context,
                INSTANT_NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val activeNote = if (prefs.globalOptOut) {
                body
            } else {
                "$body (${prefs.enabledTypes.size} active daily alert schedules)"
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(activeNote)
                .setStyle(NotificationCompat.BigTextStyle().bigText(activeNote))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(INSTANT_NOTIFICATION_ID, notification)
        }
    }
}
