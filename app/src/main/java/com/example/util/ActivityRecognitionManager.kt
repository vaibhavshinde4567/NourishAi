package com.example.util

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionEvent
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "ActivityRecognitionMgr"
private const val ACTION_ACTIVITY_TRANSITION = "com.example.nourishai.ACTION_ACTIVITY_TRANSITION"
private const val PREFS_NAME = "nourish_activity_recognition"
private const val KEY_STATE_LABEL = "current_activity_label"
private const val KEY_UPDATED_AT = "current_activity_updated_at"

data class ClassifiedActivityState(
    val label: String = "Stationary",
    val isEstimated: Boolean = true,
    val lastTransitionAtMillis: Long = 0L,
    val provenanceNote: String = "Activity transition events (Walking/Running/Cycling/Still) estimate movement state and do not represent medical active minutes."
)

/**
 * Integrates Google Play Services ActivityRecognition Transition APIs cleanly when
 * ACTIVITY_RECOGNITION runtime permission is granted.
 */
class ActivityRecognitionManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activityState = MutableStateFlow(loadPersistedState())
    val activityState: StateFlow<ClassifiedActivityState> = _activityState.asStateFlow()

    private var transitionReceiver: BroadcastReceiver? = null
    private var transitionPendingIntent: PendingIntent? = null

    private fun loadPersistedState(): ClassifiedActivityState {
        val label = prefs.getString(KEY_STATE_LABEL, "Stationary") ?: "Stationary"
        val ts = prefs.getLong(KEY_UPDATED_AT, 0L)
        return ClassifiedActivityState(
            label = label,
            lastTransitionAtMillis = ts
        )
    }

    @SuppressLint("MissingPermission")
    fun startListening(): Boolean {
        if (!StepTrackerManager.hasActivityRecognitionPermission(appContext)) {
            return false
        }
        return try {
            if (transitionReceiver == null) {
                transitionReceiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        if (intent != null && ActivityTransitionResult.hasResult(intent)) {
                            val result = ActivityTransitionResult.extractResult(intent) ?: return
                            val latest = result.transitionEvents.lastOrNull() ?: return
                            recordTransitionEvent(latest)
                        }
                    }
                }
                val filter = IntentFilter(ACTION_ACTIVITY_TRANSITION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.registerReceiver(transitionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    ContextCompat.registerReceiver(
                        appContext,
                        transitionReceiver,
                        filter,
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )
                }
            }

            val pi = PendingIntent.getBroadcast(
                appContext,
                4041,
                Intent(ACTION_ACTIVITY_TRANSITION).setPackage(appContext.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            transitionPendingIntent = pi

            val request = ActivityTransitionRequest(SUPPORTED_TRANSITIONS)
            ActivityRecognition.getClient(appContext)
                .requestActivityTransitionUpdates(request, pi)
                .addOnFailureListener { e ->
                    Log.w(TAG, "Activity transition registration unavailable: ${e.message}")
                }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start ActivityRecognition updates: ${t.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopListening() {
        try {
            transitionPendingIntent?.let { pi ->
                if (StepTrackerManager.hasActivityRecognitionPermission(appContext)) {
                    ActivityRecognition.getClient(appContext).removeActivityTransitionUpdates(pi)
                }
            }
        } catch (_: Throwable) {}
        try {
            transitionReceiver?.let { appContext.unregisterReceiver(it) }
        } catch (_: Throwable) {}
        transitionReceiver = null
        transitionPendingIntent = null
    }

    internal fun recordTransitionEvent(event: ActivityTransitionEvent) {
        val label = mapDetectedActivityLabel(event.activityType, event.transitionType)
        val ts = System.currentTimeMillis()
        prefs.edit()
            .putString(KEY_STATE_LABEL, label)
            .putLong(KEY_UPDATED_AT, ts)
            .apply()
        _activityState.value = ClassifiedActivityState(
            label = label,
            isEstimated = true,
            lastTransitionAtMillis = ts
        )
    }

    companion object {
        private val SUPPORTED_TRANSITIONS: List<ActivityTransition> = listOf(
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.WALKING)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build(),
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.RUNNING)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build(),
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.ON_BICYCLE)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build(),
            ActivityTransition.Builder()
                .setActivityType(DetectedActivity.STILL)
                .setActivityTransition(ActivityTransition.ACTIVITY_TRANSITION_ENTER)
                .build()
        )

        fun mapDetectedActivityLabel(activityType: Int, transitionType: Int): String {
            if (transitionType == ActivityTransition.ACTIVITY_TRANSITION_EXIT) return "Transitioning"
            return when (activityType) {
                DetectedActivity.WALKING -> "Walking"
                DetectedActivity.RUNNING -> "Running"
                DetectedActivity.ON_BICYCLE -> "Cycling"
                DetectedActivity.STILL -> "Stationary"
                DetectedActivity.IN_VEHICLE -> "In Vehicle"
                else -> "Active"
            }
        }
    }
}
