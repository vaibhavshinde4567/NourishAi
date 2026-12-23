package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class WidgetSnapshot(
    val uid: String = "",
    val steps: Long = 0L,
    val stepGoal: Long = 8000L,
    val activeMinutes: Int = 0,
    val lastSyncLabel: String = "Not synced yet",
    val caloriesConsumed: Long = 0L,
    val calorieGoal: Long = 2000L,
    val mealsLoggedCount: Int = 0,
    val sleepHours: Double = 0.0,
    val sleepProvenance: String = "UNAVAILABLE",
    val waterMl: Long = 0L,
    val waterGoalMl: Long = 2500L,
    val plannedWorkoutTitle: String = "",
    val plannedWorkoutMinutes: Int = 0,
    val privacyMode: Boolean = false,
    val proteinGrams: Int = 0,
    val carbsGrams: Int = 0,
    val fatGrams: Int = 0,
    val proteinGoal: Int = 0,
    val carbsGoal: Int = 0,
    val fatGoal: Int = 0,
    val caloriesBurned: Int = 0
) {
    fun forDisplay(): WidgetSnapshot {
        return if (!privacyMode) {
            this
        } else {
            copy(
                steps = 0L,
                activeMinutes = 0,
                lastSyncLabel = "Privacy lock enabled",
                caloriesConsumed = 0L,
                mealsLoggedCount = 0,
                sleepHours = 0.0,
                sleepProvenance = "PRIVATE",
                waterMl = 0L,
                plannedWorkoutTitle = "Private — Open Nourish AI",
                proteinGrams = 0,
                carbsGrams = 0,
                fatGrams = 0,
                caloriesBurned = 0
            )
        }
    }
}

object WidgetSnapshotStore {
    private const val PREFS_NAME = "nourish_widget_snapshot"
    private const val KEY_UID = "uid"
    private const val KEY_STEPS = "steps"
    private const val KEY_STEP_GOAL = "step_goal"
    private const val KEY_ACTIVE_MINUTES = "active_minutes"
    private const val KEY_LAST_SYNC = "last_sync"
    private const val KEY_CALORIES = "calories"
    private const val KEY_CALORIE_GOAL = "calorie_goal"
    private const val KEY_MEALS_COUNT = "meals_count"
    private const val KEY_SLEEP_HOURS = "sleep_hours"
    private const val KEY_SLEEP_SOURCE = "sleep_source"
    private const val KEY_WATER_ML = "water_ml"
    private const val KEY_WATER_GOAL_ML = "water_goal_ml"
    private const val KEY_WORKOUT_TITLE = "workout_title"
    private const val KEY_WORKOUT_MINS = "workout_mins"
    private const val KEY_PRIVACY_MODE = "privacy_mode"
    private const val KEY_PROTEIN_G = "protein_g"
    private const val KEY_CARBS_G = "carbs_g"
    private const val KEY_FAT_G = "fat_g"
    private const val KEY_PROTEIN_GOAL_G = "protein_goal_g"
    private const val KEY_CARBS_GOAL_G = "carbs_goal_g"
    private const val KEY_FAT_GOAL_G = "fat_goal_g"
    private const val KEY_CALORIES_BURNED = "calories_burned"

    const val EXTRA_DEEP_LINK_ROUTE = "extra_deep_link_route"

    fun load(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            uid = prefs.getString(KEY_UID, "") ?: "",
            steps = prefs.getLong(KEY_STEPS, 0L),
            stepGoal = prefs.getLong(KEY_STEP_GOAL, 8000L).coerceAtLeast(1L),
            activeMinutes = prefs.getInt(KEY_ACTIVE_MINUTES, 0),
            lastSyncLabel = prefs.getString(KEY_LAST_SYNC, "Not synced yet") ?: "Not synced yet",
            caloriesConsumed = prefs.getLong(KEY_CALORIES, 0L),
            calorieGoal = prefs.getLong(KEY_CALORIE_GOAL, 2000L).coerceAtLeast(1L),
            mealsLoggedCount = prefs.getInt(KEY_MEALS_COUNT, 0),
            sleepHours = Double.fromBits(prefs.getLong(KEY_SLEEP_HOURS, 0.0.toBits()))
                .takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
            sleepProvenance = prefs.getString(KEY_SLEEP_SOURCE, "UNAVAILABLE") ?: "UNAVAILABLE",
            waterMl = prefs.getLong(KEY_WATER_ML, 0L),
            waterGoalMl = prefs.getLong(KEY_WATER_GOAL_ML, 2500L).coerceAtLeast(1L),
            plannedWorkoutTitle = prefs.getString(KEY_WORKOUT_TITLE, "") ?: "",
            plannedWorkoutMinutes = prefs.getInt(KEY_WORKOUT_MINS, 0),
            privacyMode = prefs.getBoolean(KEY_PRIVACY_MODE, false),
            proteinGrams = prefs.getInt(KEY_PROTEIN_G, 0).coerceAtLeast(0),
            carbsGrams = prefs.getInt(KEY_CARBS_G, 0).coerceAtLeast(0),
            fatGrams = prefs.getInt(KEY_FAT_G, 0).coerceAtLeast(0),
            proteinGoal = prefs.getInt(KEY_PROTEIN_GOAL_G, 0).coerceAtLeast(0),
            carbsGoal = prefs.getInt(KEY_CARBS_GOAL_G, 0).coerceAtLeast(0),
            fatGoal = prefs.getInt(KEY_FAT_GOAL_G, 0).coerceAtLeast(0),
            caloriesBurned = prefs.getInt(KEY_CALORIES_BURNED, 0).coerceAtLeast(0)
        )
    }

    fun save(context: Context, snapshot: WidgetSnapshot) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_UID, snapshot.uid)
            .putLong(KEY_STEPS, snapshot.steps)
            .putLong(KEY_STEP_GOAL, snapshot.stepGoal)
            .putInt(KEY_ACTIVE_MINUTES, snapshot.activeMinutes)
            .putString(KEY_LAST_SYNC, snapshot.lastSyncLabel)
            .putLong(KEY_CALORIES, snapshot.caloriesConsumed)
            .putLong(KEY_CALORIE_GOAL, snapshot.calorieGoal)
            .putInt(KEY_MEALS_COUNT, snapshot.mealsLoggedCount)
            .putLong(KEY_SLEEP_HOURS, snapshot.sleepHours.toBits())
            .putString(KEY_SLEEP_SOURCE, snapshot.sleepProvenance)
            .putLong(KEY_WATER_ML, snapshot.waterMl)
            .putLong(KEY_WATER_GOAL_ML, snapshot.waterGoalMl)
            .putString(KEY_WORKOUT_TITLE, snapshot.plannedWorkoutTitle)
            .putInt(KEY_WORKOUT_MINS, snapshot.plannedWorkoutMinutes)
            .putBoolean(KEY_PRIVACY_MODE, snapshot.privacyMode)
            .putInt(KEY_PROTEIN_G, snapshot.proteinGrams)
            .putInt(KEY_CARBS_G, snapshot.carbsGrams)
            .putInt(KEY_FAT_G, snapshot.fatGrams)
            .putInt(KEY_PROTEIN_GOAL_G, snapshot.proteinGoal)
            .putInt(KEY_CARBS_GOAL_G, snapshot.carbsGoal)
            .putInt(KEY_FAT_GOAL_G, snapshot.fatGoal)
            .putInt(KEY_CALORIES_BURNED, snapshot.caloriesBurned)
            .apply()
    }

    fun isPrivacyMode(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PRIVACY_MODE, false)
    }

    fun setPrivacyMode(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PRIVACY_MODE, enabled)
            .apply()
        triggerWidgetUpdatesAsync(context)
    }

    fun clearForSignOut(context: Context) {
        val privacy = isPrivacyMode(context)
        save(context, WidgetSnapshot(privacyMode = privacy, lastSyncLabel = "Sign in to sync"))
        triggerWidgetUpdatesAsync(context)
    }

    fun triggerWidgetUpdatesAsync(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            updateAllWidgets(appCtx)
        }
    }

    suspend fun updateAllWidgets(context: Context) {
        runCatching { NourishWidgetsUpdater.updateAll(context) }
            .onFailure { Log.e("WidgetSnapshotStore", "Failed updating home-screen widgets", it) }
    }

    fun buildDeepLinkIntent(context: Context, route: String): Intent {
        return Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse("nourishai://navigate/$route")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DEEP_LINK_ROUTE, route)
        }
    }
}
