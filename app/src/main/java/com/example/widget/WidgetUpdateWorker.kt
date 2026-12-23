package com.example.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.fit.HealthConnectRepository
import com.example.util.StepTrackerManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val existing = WidgetSnapshotStore.load(applicationContext)
        if (currentUser == null) {
            WidgetSnapshotStore.clearForSignOut(applicationContext)
            return Result.success()
        }

        val hcRepo = HealthConnectRepository(applicationContext)
        val hcSummary = runCatching { hcRepo.syncTodayFast() }.getOrNull()
        val sensorTracker = StepTrackerManager(applicationContext)
        val sensorSteps = sensorTracker.liveSteps.value ?: 0L
        val mergedSteps = HealthConnectRepository.mergeDailySteps(
            cloudSteps = existing.steps,
            healthConnectSteps = hcSummary?.steps ?: 0L,
            sensorSteps = sensorSteps
        )
        val hcExerciseMinutes = hcSummary?.exerciseSessions?.sumOf { it.durationMinutes }?.toInt() ?: 0
        val hcSleepHours = hcSummary?.sleepHours ?: 0.0

        val updated = existing.copy(
            uid = currentUser.uid,
            steps = mergedSteps,
            activeMinutes = maxOf(existing.activeMinutes, maxOf(sensorTracker.activeMinutesToday.value, hcExerciseMinutes)),
            caloriesBurned = maxOf(existing.caloriesBurned, hcSummary?.caloriesBurned?.toInt() ?: 0),
            lastSyncLabel = if (hcSummary?.isSuccess == true) {
                hcSummary.lastSyncedAt ?: existing.lastSyncLabel
            } else if (sensorSteps > 0L) {
                "Sensor synced"
            } else {
                existing.lastSyncLabel
            },
            sleepHours = if (hcSleepHours > 0.0) hcSleepHours else existing.sleepHours,
            sleepProvenance = if (hcSleepHours > 0.0) "IMPORTED" else existing.sleepProvenance
        )
        WidgetSnapshotStore.save(applicationContext, updated)
        WidgetSnapshotStore.updateAllWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "nourish_widget_periodic_refresh"

        fun schedulePeriodic(context: Context) {
            // Battery-conscious 30-minute WorkManager refresh aligned with Android AppWidget limits
            val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                30,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
