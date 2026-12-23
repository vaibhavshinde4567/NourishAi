package com.example.util

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger

/**
 * Centralized wrapper for Firebase Analytics initialization, collection enforcement,
 * and automatic/screen-level event logging in Compose single-activity navigation.
 */
object AnalyticsLogger {
    private const val TAG = "AnalyticsLogger"

    private val _isCollectionEnabled = MutableStateFlow(false)
    val isCollectionEnabled: StateFlow<Boolean> = _isCollectionEnabled.asStateFlow()

    private val _lastLoggedScreen = MutableStateFlow<String?>(null)
    val lastLoggedScreen: StateFlow<String?> = _lastLoggedScreen.asStateFlow()

    private val eventCounter = AtomicInteger(0)
    private val _loggedEventCount = MutableStateFlow(0)
    val loggedEventCount: StateFlow<Int> = _loggedEventCount.asStateFlow()

    /**
     * Ensures FirebaseApp is initialized, obtains the FirebaseAnalytics instance,
     * and explicitly enables analytics data collection.
     */
    fun initialize(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        return try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                Log.w(TAG, "FirebaseApp could not be initialized (missing google-services options).")
                return false
            }
            val analytics = FirebaseAnalytics.getInstance(appContext)
            analytics.setAnalyticsCollectionEnabled(true)
            _isCollectionEnabled.value = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase Analytics", e)
            false
        }
    }

    fun logAppOpen(context: Context) {
        logEvent(context, FirebaseAnalytics.Event.APP_OPEN)
    }

    fun logScreenView(
        context: Context,
        screenName: String,
        screenClass: String = "MainActivity"
    ) {
        val normalizedName = screenName.trim().take(100)
        if (normalizedName.isEmpty()) return
        _lastLoggedScreen.value = normalizedName

        val params = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, normalizedName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass.take(100))
        }
        logEvent(context, FirebaseAnalytics.Event.SCREEN_VIEW, params)
    }

    fun logEvent(
        context: Context,
        eventName: String,
        params: Bundle? = null
    ) {
        val sanitizedEvent = eventName
            .trim()
            .replace(Regex("[^a-zA-Z0-9_]"), "_")
            .take(40)
        if (sanitizedEvent.isEmpty()) return

        _loggedEventCount.value = eventCounter.incrementAndGet()

        val appContext = context.applicationContext ?: context
        try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                FirebaseAnalytics.getInstance(appContext).logEvent(sanitizedEvent, params)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to dispatch Firebase Analytics event '$sanitizedEvent'", e)
        }
    }
}
