package com.example.data.fit

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.repository.NourishRepository
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit

private const val TAG = "HealthConnectSyncWorker"
private const val PERIODIC_WORK_NAME = "nourish_hc_periodic_sync"
private const val IMMEDIATE_WORK_NAME = "nourish_hc_immediate_sync"

/**
 * Battery-conscious WorkManager synchronization worker that replaces the continuous 15-second
 * foreground polling loop. Syncs permitted Health Connect records on app resume/explicit sync and
 * periodically every 15 minutes when Health Connect is connected.
 */
class HealthConnectSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val user = Firebase.auth.currentUser ?: return Result.success()
        val hcRepo = HealthConnectRepository(applicationContext)
        if (hcRepo.checkAvailability() != HealthConnectAvailability.AVAILABLE) {
            return Result.success()
        }
        val granted = hcRepo.getGrantedPermissionSet()
        if (granted.none { it in HealthConnectRepository.READ_PERMISSIONS }) {
            return Result.success()
        }

        return try {
            val summary = hcRepo.syncTodayFast()
            if (summary.isSuccess) {
                val repo = NourishRepository(applicationContext)
                val todayStr = DateUtils.todayString()
                repo.syncHealthTelemetryLog(
                    dateStr = todayStr,
                    steps = summary.steps,
                    pulse = summary.avgHeartRateBpm,
                    sleepHours = summary.sleepHours,
                    distanceMeters = summary.distanceMeters,
                    activeCaloriesBurned = summary.caloriesBurned.toInt()
                )

                // Audit any late-arriving historical changes without rewriting locked daily records
                val pastAffected = summary.differentialReport?.affectedDates
                    ?.filter { DateUtils.isPastDate(it, todayStr) }
                    .orEmpty()
                for (pastDate in pastAffected) {
                    repo.appendTelemetryAudit(
                        dateStr = pastDate,
                        source = "HEALTH_CONNECT_DIFF_SYNC",
                        steps = 0L,
                        pulseBpm = null,
                        sleepHours = null,
                        distanceMeters = 0.0,
                        note = "Late Health Connect record upserted for finalized day (${user.uid})"
                    )
                }
            }
            Result.success()
        } catch (t: Throwable) {
            Log.w(TAG, "HealthConnect background sync failed: ${t.message}")
            Result.retry()
        }
    }

    companion object {
        fun schedulePeriodicSync(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
                val request = PeriodicWorkRequestBuilder<HealthConnectSyncWorker>(
                    15, TimeUnit.MINUTES
                )
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Unable to enqueue periodic HealthConnectSyncWorker: ${t.message}")
            }
        }

        fun triggerImmediateSync(context: Context) {
            try {
                val request = OneTimeWorkRequestBuilder<HealthConnectSyncWorker>().build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    IMMEDIATE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Unable to enqueue immediate HealthConnectSyncWorker: ${t.message}")
            }
        }
    }
}
