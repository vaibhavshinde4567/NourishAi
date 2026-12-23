package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.example.util.AnalyticsLogger
import com.google.firebase.analytics.FirebaseAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseAnalyticsVerificationTest {

    private lateinit var appContext: Application

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun applicationClass_initializesFirebaseAndEnablesAnalyticsCollection() {
        assertTrue(
            "AndroidManifest <application> must instantiate NourishApplication",
            appContext is NourishApplication
        )
        assertTrue(
            "AnalyticsLogger.initialize must return true on startup",
            AnalyticsLogger.initialize(appContext)
        )
        assertTrue(
            "Analytics collection must be enabled",
            AnalyticsLogger.isCollectionEnabled.value
        )
    }

    @Test
    fun manifest_declaresNetworkPermissionsAndDoesNotBlockAnalyticsCollection() {
        val pkgInfo = appContext.packageManager.getPackageInfo(
            appContext.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_META_DATA
        )
        val permissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(
            "Manifest must declare INTERNET permission",
            Manifest.permission.INTERNET in permissions
        )
        assertTrue(
            "Manifest must declare ACCESS_NETWORK_STATE permission",
            Manifest.permission.ACCESS_NETWORK_STATE in permissions
        )

        val appInfo = appContext.packageManager.getApplicationInfo(
            appContext.packageName,
            PackageManager.GET_META_DATA
        )
        val metaData = appInfo.metaData
        if (metaData != null) {
            if (metaData.containsKey("firebase_analytics_collection_enabled")) {
                assertTrue(
                    "firebase_analytics_collection_enabled must not be false",
                    metaData.getBoolean("firebase_analytics_collection_enabled", true)
                )
            }
            if (metaData.containsKey("firebase_analytics_collection_deactivated")) {
                assertFalse(
                    "firebase_analytics_collection_deactivated must not be true",
                    metaData.getBoolean("firebase_analytics_collection_deactivated", false)
                )
            }
        }
    }

    @Test
    fun analyticsLogger_dispatchesAppOpenScreenViewAndCustomEventsSafely() {
        val beforeCount = AnalyticsLogger.loggedEventCount.value
        val analyticsInstance = FirebaseAnalytics.getInstance(appContext)
        assertNotNull("FirebaseAnalytics instance must be resolvable", analyticsInstance)

        AnalyticsLogger.logAppOpen(appContext)
        AnalyticsLogger.logScreenView(
            context = appContext,
            screenName = "dashboard",
            screenClass = "MainAppNavigation"
        )
        AnalyticsLogger.logEvent(
            context = appContext,
            eventName = "water_logged",
            params = Bundle().apply { putLong("amount_ml", 250L) }
        )

        assertEquals("dashboard", AnalyticsLogger.lastLoggedScreen.value)
        assertTrue(
            "Logged event count must increment for app_open, screen_view, and custom event",
            AnalyticsLogger.loggedEventCount.value >= beforeCount + 3
        )
    }
}
