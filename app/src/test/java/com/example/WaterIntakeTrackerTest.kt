package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.NourishRepository
import com.example.ui.components.WaterIntakeTrackerCard
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DateUtils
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
class WaterIntakeTrackerTest {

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

        val existingApp = FirebaseApp.getApps(appContext).firstOrNull { it.name == WATER_APP_NAME }
        val testApp = if (existingApp == null) {
            val created = FirebaseApp.initializeApp(
                appContext,
                FirebaseOptions.Builder()
                    .setApplicationId("com.example.watertest")
                    .setProjectId(PROJECT_ID)
                    .setApiKey("fake-api-key-for-emulator")
                    .build(),
                WATER_APP_NAME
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

    private suspend fun signInTestUser(email: String = "water_tracker_${System.nanoTime()}@test.com"): String = withContext(Dispatchers.IO) {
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
    fun waterIntakeTracker_quickAdd250mlAnd500mlAndSubtract_persistsToFirestore() {
        runIoWithComposeLooper { signInTestUser("water_tracker_${System.nanoTime()}@test.com") }
        val testDate = DateUtils.todayString()
        val repository = NourishRepository(firestore, auth)

        composeRule.setContent {
            val scope = rememberCoroutineScope()
            val dailyLog by repository.observeDailyLog(testDate).collectAsState(initial = null)
            MyApplicationTheme {
                WaterIntakeTrackerCard(
                    waterMl = dailyLog?.waterMl ?: 0L,
                    waterTargetMl = 2500L,
                    onAddWater = { delta ->
                        scope.launch {
                            repository.addWaterIntake(testDate, delta, dailyLog)
                        }
                    },
                    onSetExactWater = { exact ->
                        scope.launch {
                            repository.setExactWaterIntake(testDate, exact, dailyLog)
                        }
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Progress ring & +250 ml Glass quick-add button rendered
        composeRule.onNodeWithTag("water_progress_ring").assertIsDisplayed()
        composeRule.onNodeWithTag("water_intake_value").assertTextContains("0")
        composeRule.onNodeWithTag("water_quick_add_250").assertIsDisplayed()

        // Tap +250 ml Glass twice -> persists 500 ml to Firestore
        composeRule.onNodeWithTag("water_quick_add_250").performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("water_intake_value").assertTextContains("250")
            }.isSuccess
        }

        composeRule.onNodeWithTag("water_quick_add_250").performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("water_intake_value").assertTextContains("500")
            }.isSuccess
        }

        // Tap +500 ml -> persists 1000 ml
        composeRule.onNodeWithTag("water_quick_add_500").performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("water_intake_value").assertTextContains("1000")
            }.isSuccess
        }

        // Tap -250 -> persists 750 ml
        composeRule.onNodeWithTag("water_quick_remove_250").performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("water_intake_value").assertTextContains("750")
            }.isSuccess
        }

        // Verify persisted document in Firestore
        val persistedLog = runIoWithComposeLooper {
            repository.observeDailyLog(testDate).first { it?.waterMl == 750L }
        }
        assertEquals(750L, persistedLog?.waterMl)

        // Verify edit exact amount modal updates Firestore accurately
        composeRule.onNodeWithTag("water_edit_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("water_custom_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("water_custom_input").performTextReplacement("2500")
        composeRule.onNodeWithTag("water_custom_save_button").performClick()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("water_intake_value").assertTextContains("2500")
            }.isSuccess
        }

        val updatedDoc = runIoWithComposeLooper {
            repository.observeDailyLog(testDate).first { it?.waterMl == 2500L }
        }
        assertEquals(2500L, updatedDoc?.waterMl)
    }

    private companion object {
        const val WATER_APP_NAME = "water-tracker-test-app-${0}"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
