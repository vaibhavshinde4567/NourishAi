package com.example

import android.Manifest
import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.fit.HealthConnectRepository
import com.example.data.repository.NourishRepository
import com.example.ui.screens.HealthScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DateUtils
import com.example.util.StepTrackerManager
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HealthSyncAndStepTrackerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var appContext: Application
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var databaseId: String

    @Before
    fun setUp() {
        appContext = ApplicationProvider.getApplicationContext()
        val resId = appContext.resources.getIdentifier(
            "firestore_database_id",
            "string",
            appContext.packageName
        )
        databaseId = if (resId != 0) appContext.getString(resId) else "demo-database"

        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(
                appContext,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setProjectId(PROJECT_ID)
                    .setApiKey("fake-api-key-for-test")
                    .build()
            )
        }

        val existingApp = FirebaseApp.getApps(appContext).firstOrNull { it.name == HEALTH_APP_NAME }
        val testApp = if (existingApp == null) {
            val created = FirebaseApp.initializeApp(
                appContext,
                FirebaseOptions.Builder()
                    .setApplicationId("com.example.healthtest")
                    .setProjectId(PROJECT_ID)
                    .setApiKey("fake-api-key-for-emulator")
                    .build(),
                HEALTH_APP_NAME
            )
            val fs = FirebaseFirestore.getInstance(created, databaseId)
            fs.useEmulator(EMULATOR_HOST, FIRESTORE_PORT)
            fs.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build()

            val fa = FirebaseAuth.getInstance(created)
            fa.useEmulator(EMULATOR_HOST, AUTH_PORT)
            created
        } else {
            existingApp
        }

        firestore = FirebaseFirestore.getInstance(testApp, databaseId)
        auth = FirebaseAuth.getInstance(testApp)
    }

    @After
    fun tearDown() {
        auth.signOut()
    }

    private fun <T> runIoWithComposeLooper(
        timeoutMs: Long = 10_000L,
        block: suspend () -> T
    ): T {
        val resultRef = AtomicReference<Result<T>?>(null)
        CoroutineScope(Dispatchers.IO).launch {
            resultRef.set(runCatching { withTimeout(timeoutMs) { block() } })
        }
        val deadline = System.currentTimeMillis() + timeoutMs + 1000L
        while (resultRef.get() == null && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(15)
        }
        return checkNotNull(resultRef.get()) { "Timed out waiting for IO block after ${timeoutMs}ms" }.getOrThrow()
    }

    private suspend fun signInTestUser(email: String = "health_sync_${System.nanoTime()}@test.com"): String = withContext(Dispatchers.IO) {
        withTimeout(6000L) {
            val result = try {
                auth.signInWithEmailAndPassword(email, "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(email, "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    @Test
    fun stepTrackerComputeDailyStepTotal_handlesBaselineIncrementsRebootAndMidnightRollover() {
        // 1. First reading of the day establishes baseline -> 0 steps accrued yet
        val s1 = StepTrackerManager.computeDailyStepTotal(
            savedDate = null,
            todayDate = "2026-11-16",
            lastRawSteps = -1L,
            accumulatedSteps = 0L,
            currentRawSteps = 10_000L
        )
        assertEquals("2026-11-16", s1.first)
        assertEquals(10_000L, s1.second)
        assertEquals(0L, s1.third)

        // 2. Same-day walk increments raw counter by 420 + 180 = 600 steps
        val s2 = StepTrackerManager.computeDailyStepTotal(
            savedDate = s1.first,
            todayDate = "2026-11-16",
            lastRawSteps = s1.second,
            accumulatedSteps = s1.third,
            currentRawSteps = 10_420L
        )
        assertEquals(420L, s2.third)

        val s3 = StepTrackerManager.computeDailyStepTotal(
            savedDate = s2.first,
            todayDate = "2026-11-16",
            lastRawSteps = s2.second,
            accumulatedSteps = s2.third,
            currentRawSteps = 10_600L
        )
        assertEquals(600L, s3.third)

        // 3. Mid-day device reboot resets raw hardware counter to 0, then climbs to 150
        val afterReboot = StepTrackerManager.computeDailyStepTotal(
            savedDate = s3.first,
            todayDate = "2026-11-16",
            lastRawSteps = s3.second,
            accumulatedSteps = s3.third,
            currentRawSteps = 150L
        )
        assertEquals(150L, afterReboot.second)
        assertEquals(750L, afterReboot.third)

        // 4. Midnight rollover resets today's step accumulator at the new day's hardware baseline
        val nextDay = StepTrackerManager.computeDailyStepTotal(
            savedDate = afterReboot.first,
            todayDate = "2026-11-17",
            lastRawSteps = afterReboot.second,
            accumulatedSteps = afterReboot.third,
            currentRawSteps = 180L
        )
        assertEquals("2026-11-17", nextDay.first)
        assertEquals(180L, nextDay.second)
        assertEquals(0L, nextDay.third)
    }

    @Test
    fun stepTrackerManager_deniedActivityRecognitionPermission_handlesGracefullyWithoutCrash() {
        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.denyPermissions(Manifest.permission.ACTIVITY_RECOGNITION)

        val manager = StepTrackerManager(appContext, dateProvider = { "2026-11-16" })
        assertFalse(StepTrackerManager.hasActivityRecognitionPermission(appContext))
        assertFalse("startListening() must return false cleanly when denied", manager.startListening())
        assertFalse(manager.hasPermission.value)
        manager.stopListening()

        shadowApp.grantPermissions(Manifest.permission.ACTIVITY_RECOGNITION)
        assertTrue(StepTrackerManager.hasActivityRecognitionPermission(appContext))
        assertTrue(manager.refreshPermissionState())
    }

    @Test
    fun healthConnectMergeDailySteps_takesHighestValidSignalAndClampsBounds() {
        assertEquals(0L, HealthConnectRepository.mergeDailySteps(cloudSteps = 0L))
        assertEquals(
            8450L,
            HealthConnectRepository.mergeDailySteps(
                cloudSteps = 4200L,
                healthConnectSteps = 8450L,
                googleFitSteps = 7100L,
                sensorSteps = 4300L
            )
        )
        assertEquals(
            100_000L,
            HealthConnectRepository.mergeDailySteps(
                cloudSteps = 500L,
                healthConnectSteps = 250_000L
            )
        )
    }

    @Test
    fun healthScreen_stepAndWaterLogging_persistsCohesivelyToFirestoreWithoutFakeTelemetry() {
        runIoWithComposeLooper { signInTestUser("health_sync_${System.nanoTime()}@test.com") }
        val todayStr = DateUtils.todayString()
        val repository = NourishRepository(firestore, auth)

        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.denyPermissions(Manifest.permission.ACTIVITY_RECOGNITION)

        composeRule.setContent {
            MyApplicationTheme {
                HealthScreen(repository = repository)
            }
        }
        composeRule.waitForIdle()

        // No fake default telemetry should be rendered when no readings exist
        composeRule.onNodeWithText("0 / 10,000 steps goal", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Log +1,000 steps and verify persistence to Firestore
        composeRule.onNodeWithTag("add_1000_steps").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithText("1000 / 10,000 steps goal", substring = true)
                    .performScrollTo()
                    .assertIsDisplayed()
            }.isSuccess
        }

        // Also log +250 ml water on the same HealthScreen and verify both coexist
        composeRule.onNodeWithTag("water_quick_add_250").performScrollTo().performClick()
        val persisted = runIoWithComposeLooper {
            repository.observeDailyLog(todayStr).first { it != null && it.steps == 1000L && it.waterMl == 250L }
        }!!
        assertEquals(1000L, persisted.steps)
        assertEquals(250L, persisted.waterMl)
    }

    private companion object {
        const val HEALTH_APP_NAME = "health-sync-test-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
