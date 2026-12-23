package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.fit.HealthConnectRepository
import com.example.data.repository.NourishRepository
import com.example.util.DateUtils
import com.example.util.StepTrackerManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "NourishWidgets"

private const val INT_MINT = 0xFF34D399.toInt()
private const val INT_SAGE = 0xFFA8BFA0.toInt()
private const val INT_GOLD = 0xFFD4A94F.toInt()
private const val INT_TEAL = 0xFF38BDF8.toInt()
private const val INT_TRACK_MINT = 0x3534D399.toInt()
private const val INT_TRACK_SAGE = 0x35A8BFA0.toInt()
private const val INT_TRACK_GOLD = 0x35D4A94F.toInt()
private const val INT_TRACK_TEAL = 0x3538BDF8.toInt()
private const val INT_TRACK_DARK = 0xFF1A2D24.toInt()

private const val COLOR_MINT_TEXT = 0xFF34D399.toInt()
private const val COLOR_TEAL_TEXT = 0xFF38BDF8.toInt()
private const val COLOR_GOLD_TEXT = 0xFFD4A94F.toInt()
private const val COLOR_SAGE_TEXT = 0xFFA8BFA0.toInt()
private const val COLOR_MUTED_TEXT = 0xFF8FA397.toInt()

private const val ACTION_ADD_WATER = "com.example.widget.ACTION_ADD_WATER"
private const val ACTION_REFRESH_HEALTH = "com.example.widget.ACTION_REFRESH_HEALTH"
private const val QUICK_WATER_ML = 250L

private fun safeProgress(value: Long, goal: Long): Float {
    if (goal <= 0L) return 0f
    return (value.toFloat() / goal.toFloat())
        .takeIf { it.isFinite() }
        ?.coerceIn(0f, 1f)
        ?: 0f
}

private fun safeProgressInt(value: Int, goal: Int): Float = safeProgress(value.toLong(), goal.toLong())

private fun formatNum(value: Long): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

private fun shortSyncLabel(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank() || trimmed.equals("Not synced yet", ignoreCase = true)) return "Tap sync"
    if (trimmed.length > 14) return trimmed.take(12) + "…"
    return trimmed
}

private fun openRoutePendingIntent(context: Context, route: String, requestCode: Int): PendingIntent {
    val intent = WidgetSnapshotStore.buildDeepLinkIntent(context, route)
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun broadcastPendingIntent(
    context: Context,
    receiverClass: Class<*>,
    action: String,
    requestCode: Int
): PendingIntent {
    val intent = Intent(context, receiverClass).apply {
        this.action = action
    }
    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun applyFallbackError(
    context: Context,
    manager: AppWidgetManager,
    appWidgetId: Int,
    title: String,
    route: String
) {
    runCatching {
        val views = RemoteViews(context.packageName, R.layout.widget_fallback_error)
        views.setTextViewText(R.id.widget_fallback_title, title)
        views.setTextViewText(R.id.widget_fallback_message, "Tap to open & refresh")
        views.setTextViewText(R.id.widget_fallback_subtitle, "Sync latest Nourish AI stats")
        views.setOnClickPendingIntent(
            R.id.widget_fallback_root,
            openRoutePendingIntent(context, route, 9000 + appWidgetId)
        )
        manager.updateAppWidget(appWidgetId, views)
    }.onFailure {
        Log.e(TAG, "Failed applying fallback RemoteViews for $title", it)
    }
}

/**
 * Direct RemoteViews renderer & updater for all 4 Nourish AI home-screen widgets.
 * Replaces Compose Glance translation with native Android RemoteViews + capped 2.0x bitmaps
 * so widgets inflate reliably, fast, and crash-free across all OEM launchers (API 24+).
 */
object NourishWidgetsUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        runCatching {
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyHealthWidgetReceiver::class.java))
            if (ids.isNotEmpty()) updateDailyHealth(context, manager, ids)
        }.onFailure { Log.e(TAG, "Failed updating DailyHealthWidget", it) }

        runCatching {
            val ids = manager.getAppWidgetIds(ComponentName(context, WellnessWidgetReceiver::class.java))
            if (ids.isNotEmpty()) updateWellness(context, manager, ids)
        }.onFailure { Log.e(TAG, "Failed updating WellnessWidget", it) }

        runCatching {
            val ids = manager.getAppWidgetIds(ComponentName(context, FitnessWidgetReceiver::class.java))
            if (ids.isNotEmpty()) updateFitness(context, manager, ids)
        }.onFailure { Log.e(TAG, "Failed updating FitnessWidget", it) }

        runCatching {
            val ids = manager.getAppWidgetIds(ComponentName(context, NutritionWidgetReceiver::class.java))
            if (ids.isNotEmpty()) updateNutrition(context, manager, ids)
        }.onFailure { Log.e(TAG, "Failed updating NutritionWidget", it) }
    }

    fun updateDailyHealth(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val raw = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val signedOut = raw.uid.isBlank()
        val snap = raw.forDisplay()

        val stepProgress = safeProgress(snap.steps, snap.stepGoal)
        val activeProgress = safeProgressInt(snap.activeMinutes, 30)
        val waterProgress = safeProgress(snap.waterMl, snap.waterGoalMl)
        val stepPct = (stepProgress * 100f).toInt()

        val ringBmp = runCatching {
            WidgetBitmapRenderer.renderConcentricRings(
                context = context,
                sizeDp = 76f,
                rings = if (signedOut || snap.privacyMode) {
                    listOf(WidgetRingSpec(0f, INT_MINT, INT_TRACK_MINT))
                } else {
                    listOf(
                        WidgetRingSpec(stepProgress, INT_MINT, INT_TRACK_MINT),
                        WidgetRingSpec(activeProgress, INT_GOLD, INT_TRACK_GOLD),
                        WidgetRingSpec(waterProgress, INT_TEAL, INT_TRACK_TEAL)
                    )
                },
                centerPrimary = if (signedOut || snap.privacyMode) "•" else "$stepPct%",
                centerSecondary = if (signedOut || snap.privacyMode) "" else "goal",
                strokeDp = 6f,
                gapDp = 2.8f
            )
        }.getOrNull()

        ids.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, R.layout.widget_live_daily_health)
                views.setTextViewText(R.id.widget_eyebrow, "● HEALTH")
                if (ringBmp != null) {
                    views.setImageViewBitmap(R.id.widget_gauge, ringBmp)
                    views.setViewVisibility(R.id.widget_gauge, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_gauge, View.GONE)
                }

                when {
                    signedOut -> {
                        views.setTextViewText(R.id.widget_badge, "Sign in")
                        views.setTextViewText(R.id.widget_primary_value, "Sign in to sync")
                        views.setTextViewText(R.id.widget_secondary_line, "Steps, active time & recovery")
                        views.setTextViewText(R.id.widget_tertiary_line, "Tap below to open Nourish AI")
                    }
                    snap.privacyMode -> {
                        views.setTextViewText(R.id.widget_badge, "Locked")
                        views.setTextViewText(R.id.widget_primary_value, "Health Locked")
                        views.setTextViewText(R.id.widget_secondary_line, "Privacy lock active")
                        views.setTextViewText(R.id.widget_tertiary_line, "Tap to open Health")
                    }
                    else -> {
                        views.setTextViewText(R.id.widget_badge, shortSyncLabel(snap.lastSyncLabel))
                        views.setTextViewText(R.id.widget_primary_value, formatNum(snap.steps))
                        views.setTextViewText(R.id.widget_secondary_line, "of ${formatNum(snap.stepGoal)} steps")
                        val burn = if (snap.caloriesBurned > 0) " • ${snap.caloriesBurned} kcal" else ""
                        views.setTextViewText(R.id.widget_tertiary_line, "Active ${snap.activeMinutes}m$burn")
                    }
                }

                val openHealth = openRoutePendingIntent(context, "health", 1000 + appWidgetId)
                views.setOnClickPendingIntent(R.id.widget_root, openHealth)
                views.setOnClickPendingIntent(R.id.widget_btn_primary, openHealth)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_secondary,
                    if (signedOut || snap.privacyMode) {
                        openHealth
                    } else {
                        broadcastPendingIntent(
                            context,
                            DailyHealthWidgetReceiver::class.java,
                            ACTION_REFRESH_HEALTH,
                            1500 + appWidgetId
                        )
                    }
                )
                manager.updateAppWidget(appWidgetId, views)
            }.onFailure { err ->
                Log.e(TAG, "Error rendering DailyHealthWidget id=$appWidgetId", err)
                applyFallbackError(context, manager, appWidgetId, "NOURISH • HEALTH", "health")
            }
        }
    }

    fun updateWellness(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val raw = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val signedOut = raw.uid.isBlank()
        val snap = raw.forDisplay()

        val waterProgress = safeProgress(snap.waterMl, snap.waterGoalMl)
        val waterPct = (waterProgress * 100f).toInt()
        val hasSleep = snap.sleepHours > 0.0

        val bottleBmp = runCatching {
            WidgetBitmapRenderer.renderHydrationBottle(
                context = context,
                widthDp = 56f,
                heightDp = 76f,
                progress = if (signedOut || snap.privacyMode) 0f else waterProgress,
                percent = if (signedOut || snap.privacyMode) 0 else waterPct
            )
        }.getOrNull()

        ids.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, R.layout.widget_live_wellness)
                views.setTextViewText(R.id.widget_eyebrow, "● WELLNESS")
                if (bottleBmp != null) {
                    views.setImageViewBitmap(R.id.widget_gauge, bottleBmp)
                    views.setViewVisibility(R.id.widget_gauge, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_gauge, View.GONE)
                }

                when {
                    signedOut -> {
                        views.setTextViewText(R.id.widget_badge, "Sign in")
                        views.setTextColor(R.id.widget_badge, COLOR_SAGE_TEXT)
                        views.setTextViewText(R.id.widget_primary_value, "Wellness")
                        views.setTextViewText(R.id.widget_secondary_line, "Hydration & sleep recovery")
                        views.setTextColor(R.id.widget_secondary_line, COLOR_MUTED_TEXT)
                        views.setTextViewText(R.id.widget_tertiary_line, "Sign in to sync daily goals")
                    }
                    snap.privacyMode -> {
                        views.setTextViewText(R.id.widget_badge, "Locked")
                        views.setTextColor(R.id.widget_badge, COLOR_SAGE_TEXT)
                        views.setTextViewText(R.id.widget_primary_value, "Hidden")
                        views.setTextViewText(R.id.widget_secondary_line, "Privacy lock active")
                        views.setTextColor(R.id.widget_secondary_line, COLOR_MUTED_TEXT)
                        views.setTextViewText(R.id.widget_tertiary_line, "Tap to open Wellness")
                    }
                    else -> {
                        val badgeStr = if (hasSleep) String.format(Locale.US, "%.1fh sleep", snap.sleepHours) else "Sleep · Log"
                        views.setTextViewText(R.id.widget_badge, badgeStr)
                        views.setTextColor(R.id.widget_badge, if (hasSleep) COLOR_TEAL_TEXT else COLOR_GOLD_TEXT)

                        val remainingMl = (snap.waterGoalMl - snap.waterMl).coerceAtLeast(0L)
                        val glassesLeft = ((remainingMl + 249L) / 250L).toInt()
                        views.setTextViewText(R.id.widget_primary_value, "${formatNum(snap.waterMl)} ml")
                        views.setTextViewText(
                            R.id.widget_secondary_line,
                            if (remainingMl == 0L) "Daily goal reached!" else "$glassesLeft glasses to ${formatNum(snap.waterGoalMl)} ml"
                        )
                        views.setTextColor(
                            R.id.widget_secondary_line,
                            if (remainingMl == 0L) COLOR_MINT_TEXT else COLOR_TEAL_TEXT
                        )

                        val sleepLine = if (hasSleep) {
                            val src = snap.sleepProvenance.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                            String.format(Locale.US, "Sleep: %.1fh • %s", snap.sleepHours, src)
                        } else {
                            "Sleep not logged yet"
                        }
                        views.setTextViewText(R.id.widget_tertiary_line, sleepLine)
                    }
                }

                val openSleep = openRoutePendingIntent(context, "sleep", 2000 + appWidgetId)
                views.setOnClickPendingIntent(R.id.widget_root, openSleep)
                views.setOnClickPendingIntent(R.id.widget_btn_secondary, openSleep)
                views.setOnClickPendingIntent(
                    R.id.widget_btn_primary,
                    if (signedOut || snap.privacyMode) {
                        openSleep
                    } else {
                        broadcastPendingIntent(
                            context,
                            WellnessWidgetReceiver::class.java,
                            ACTION_ADD_WATER,
                            2500 + appWidgetId
                        )
                    }
                )
                manager.updateAppWidget(appWidgetId, views)
            }.onFailure { err ->
                Log.e(TAG, "Error rendering WellnessWidget id=$appWidgetId", err)
                applyFallbackError(context, manager, appWidgetId, "NOURISH • WELLNESS", "sleep")
            }
        }
    }

    fun updateFitness(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val raw = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val signedOut = raw.uid.isBlank()
        val snap = raw.forDisplay()

        val activeProgress = safeProgressInt(snap.activeMinutes, 30)
        val burnProgress = safeProgressInt(snap.caloriesBurned, 400)

        val ringsBmp = runCatching {
            WidgetBitmapRenderer.renderConcentricRings(
                context = context,
                sizeDp = 72f,
                rings = if (signedOut || snap.privacyMode) {
                    listOf(WidgetRingSpec(0f, INT_SAGE, INT_TRACK_SAGE))
                } else {
                    listOf(
                        WidgetRingSpec(activeProgress, INT_SAGE, INT_TRACK_SAGE),
                        WidgetRingSpec(burnProgress, INT_GOLD, INT_TRACK_GOLD)
                    )
                },
                centerPrimary = if (signedOut || snap.privacyMode) "•" else "${snap.activeMinutes}m",
                centerSecondary = if (signedOut || snap.privacyMode) "" else "move",
                strokeDp = 7f,
                gapDp = 3.2f
            )
        }.getOrNull()

        ids.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, R.layout.widget_live_fitness)
                views.setTextViewText(R.id.widget_eyebrow, "● FITNESS")
                if (ringsBmp != null) {
                    views.setImageViewBitmap(R.id.widget_gauge, ringsBmp)
                    views.setViewVisibility(R.id.widget_gauge, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_gauge, View.GONE)
                }

                when {
                    signedOut -> {
                        views.setTextViewText(R.id.widget_badge, "Sign in")
                        views.setTextViewText(R.id.widget_primary_value, "Guided Workouts")
                        views.setTextViewText(R.id.widget_secondary_line, "Sign in to track sessions")
                        views.setTextViewText(R.id.widget_tertiary_line, "Live active time & burn")
                    }
                    snap.privacyMode -> {
                        views.setTextViewText(R.id.widget_badge, "Locked")
                        views.setTextViewText(R.id.widget_primary_value, "Fitness Locked")
                        views.setTextViewText(R.id.widget_secondary_line, "Privacy lock active")
                        views.setTextViewText(R.id.widget_tertiary_line, "Tap to launch Activity")
                    }
                    else -> {
                        views.setTextViewText(R.id.widget_badge, "Active ${snap.activeMinutes}m")
                        views.setTextViewText(R.id.widget_primary_value, snap.plannedWorkoutTitle.ifBlank { "Guided Workout" })
                        val sub = when {
                            snap.plannedWorkoutMinutes > 0 -> "${snap.plannedWorkoutMinutes} min planned today"
                            snap.caloriesBurned > 0 -> "${snap.caloriesBurned} kcal burned today"
                            else -> "Goal: 30 active min / day"
                        }
                        views.setTextViewText(R.id.widget_secondary_line, sub)
                        views.setTextViewText(R.id.widget_tertiary_line, "${formatNum(snap.steps)} steps logged")
                    }
                }

                val openActivity = openRoutePendingIntent(context, "activity", 3000 + appWidgetId)
                views.setOnClickPendingIntent(R.id.widget_root, openActivity)
                views.setOnClickPendingIntent(R.id.widget_btn_primary, openActivity)
                manager.updateAppWidget(appWidgetId, views)
            }.onFailure { err ->
                Log.e(TAG, "Error rendering FitnessWidget id=$appWidgetId", err)
                applyFallbackError(context, manager, appWidgetId, "NOURISH • FITNESS", "activity")
            }
        }
    }

    fun updateNutrition(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val raw = runCatching { WidgetSnapshotStore.load(context) }.getOrDefault(WidgetSnapshot())
        val signedOut = raw.uid.isBlank()
        val snap = raw.forDisplay()

        val progress = safeProgress(snap.caloriesConsumed, snap.calorieGoal)
        val pct = (progress * 100f).toInt()
        val mealBadge = if (snap.mealsLoggedCount == 1) "1 meal" else "${snap.mealsLoggedCount} meals"

        val ringBmp = runCatching {
            WidgetBitmapRenderer.renderCircularRing(
                context = context,
                sizeDp = 72f,
                progress = if (signedOut || snap.privacyMode) 0f else progress,
                accentColor = INT_GOLD,
                trackColor = INT_TRACK_GOLD,
                centerPrimary = if (signedOut || snap.privacyMode) "•" else "$pct%",
                centerSecondary = if (signedOut || snap.privacyMode) "" else "kcal",
                strokeDp = 7f,
                secondaryColor = INT_GOLD
            )
        }.getOrNull()

        val macroBarBmp = runCatching {
            WidgetBitmapRenderer.renderMacroBar(
                context = context,
                widthDp = 140f,
                heightDp = 7f,
                proteinGrams = if (signedOut || snap.privacyMode) 0 else snap.proteinGrams,
                carbsGrams = if (signedOut || snap.privacyMode) 0 else snap.carbsGrams,
                fatGrams = if (signedOut || snap.privacyMode) 0 else snap.fatGrams,
                proteinColor = INT_SAGE,
                carbsColor = INT_TEAL,
                fatColor = INT_GOLD,
                trackColor = INT_TRACK_DARK
            )
        }.getOrNull()

        ids.forEach { appWidgetId ->
            runCatching {
                val views = RemoteViews(context.packageName, R.layout.widget_live_nutrition)
                views.setTextViewText(R.id.widget_eyebrow, "● NUTRITION")
                if (ringBmp != null) {
                    views.setImageViewBitmap(R.id.widget_gauge, ringBmp)
                    views.setViewVisibility(R.id.widget_gauge, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_gauge, View.GONE)
                }
                if (macroBarBmp != null) {
                    views.setImageViewBitmap(R.id.widget_macro_bar, macroBarBmp)
                    views.setViewVisibility(R.id.widget_macro_bar, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.widget_macro_bar, View.GONE)
                }

                when {
                    signedOut -> {
                        views.setTextViewText(R.id.widget_badge, "Sign in")
                        views.setTextViewText(R.id.widget_primary_value, "Meal Diary")
                        views.setTextViewText(R.id.widget_secondary_line, "Sign in to log calories")
                        views.setTextViewText(R.id.widget_tertiary_line, "Protein • Carbs • Fat")
                    }
                    snap.privacyMode -> {
                        views.setTextViewText(R.id.widget_badge, "Locked")
                        views.setTextViewText(R.id.widget_primary_value, "Meals Locked")
                        views.setTextViewText(R.id.widget_secondary_line, "Privacy lock active")
                        views.setTextViewText(R.id.widget_tertiary_line, "Tap to open Diary")
                    }
                    else -> {
                        val remaining = (snap.calorieGoal - snap.caloriesConsumed).coerceAtLeast(0L)
                        views.setTextViewText(R.id.widget_badge, mealBadge)
                        views.setTextViewText(R.id.widget_primary_value, formatNum(snap.caloriesConsumed))
                        views.setTextViewText(
                            R.id.widget_secondary_line,
                            if (remaining == 0L) "Goal reached • ${formatNum(snap.calorieGoal)} kcal"
                            else "${formatNum(remaining)} kcal left"
                        )
                        views.setTextViewText(
                            R.id.widget_tertiary_line,
                            "P ${snap.proteinGrams}g • C ${snap.carbsGrams}g • F ${snap.fatGrams}g"
                        )
                    }
                }

                val openTracker = openRoutePendingIntent(context, "tracker", 4000 + appWidgetId)
                val openScanner = openRoutePendingIntent(context, "scanner", 4500 + appWidgetId)
                views.setOnClickPendingIntent(R.id.widget_root, openTracker)
                views.setOnClickPendingIntent(R.id.widget_btn_primary, openTracker)
                views.setOnClickPendingIntent(R.id.widget_btn_secondary, openScanner)
                manager.updateAppWidget(appWidgetId, views)
            }.onFailure { err ->
                Log.e(TAG, "Error rendering NutritionWidget id=$appWidgetId", err)
                applyFallbackError(context, manager, appWidgetId, "NOURISH • NUTRITION", "tracker")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4 Native Android AppWidgetProvider Receivers (manifest names preserved)
// ---------------------------------------------------------------------------

class DailyHealthWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NourishWidgetsUpdater.updateDailyHealth(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_HEALTH) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                    if (currentUser == null) {
                        WidgetSnapshotStore.clearForSignOut(context)
                    } else {
                        val existing = WidgetSnapshotStore.load(context)
                        val hcSummary = runCatching { HealthConnectRepository(context).syncTodayFast() }.getOrNull()
                        val sensorTracker = StepTrackerManager(context)
                        val sensorSteps = sensorTracker.liveSteps.value ?: 0L
                        val mergedSteps = HealthConnectRepository.mergeDailySteps(
                            cloudSteps = existing.steps,
                            healthConnectSteps = hcSummary?.steps ?: 0L,
                            sensorSteps = sensorSteps
                        )
                        val hcExerciseMinutes = hcSummary?.exerciseSessions?.sumOf { it.durationMinutes }?.toInt() ?: 0
                        val hcSleepHours = hcSummary?.sleepHours ?: 0.0
                        val nowTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                        val updated = existing.copy(
                            uid = currentUser.uid,
                            steps = mergedSteps,
                            activeMinutes = maxOf(existing.activeMinutes, maxOf(sensorTracker.activeMinutesToday.value, hcExerciseMinutes)),
                            caloriesBurned = maxOf(existing.caloriesBurned, hcSummary?.caloriesBurned?.toInt() ?: 0),
                            lastSyncLabel = hcSummary?.lastSyncedAt ?: nowTime,
                            sleepHours = if (hcSleepHours > 0.0) hcSleepHours else existing.sleepHours,
                            sleepProvenance = if (hcSleepHours > 0.0) "IMPORTED" else existing.sleepProvenance
                        )
                        WidgetSnapshotStore.save(context, updated)
                        NourishWidgetsUpdater.updateAll(context)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed handling ACTION_REFRESH_HEALTH", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class WellnessWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NourishWidgetsUpdater.updateWellness(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_ADD_WATER) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val existing = WidgetSnapshotStore.load(context)
                    if (existing.uid.isNotBlank() && !existing.privacyMode) {
                        val updatedWater = (existing.waterMl + QUICK_WATER_ML).coerceIn(0L, 20000L)
                        WidgetSnapshotStore.save(context, existing.copy(waterMl = updatedWater))
                        NourishWidgetsUpdater.updateAll(context)
                        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                        if (currentUser != null) {
                            runCatching {
                                NourishRepository(context).addWaterIntake(DateUtils.todayString(), QUICK_WATER_ML)
                            }.onFailure { err ->
                                Log.w(TAG, "Failed persisting +250 ml water from widget", err)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed handling ACTION_ADD_WATER", e)
                } finally {
                    pending.finish()
                }
            }
        }
    }
}

class FitnessWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NourishWidgetsUpdater.updateFitness(context, appWidgetManager, appWidgetIds)
    }
}

class NutritionWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NourishWidgetsUpdater.updateNutrition(context, appWidgetManager, appWidgetIds)
    }
}
