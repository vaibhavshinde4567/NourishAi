package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.NourishRepository
import com.example.ui.screens.NourishStartupScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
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
class StartupExperienceTest {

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

        val existingApp = FirebaseApp.getApps(appContext).firstOrNull { it.name == TEST_APP_NAME }
        val testApp = if (existingApp == null) {
            val created = FirebaseApp.initializeApp(
                appContext,
                FirebaseOptions.Builder()
                    .setApplicationId("com.example.startuptest")
                    .setProjectId(PROJECT_ID)
                    .setApiKey("fake-api-key-for-emulator")
                    .build(),
                TEST_APP_NAME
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
        auth.signOut()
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
        return checkNotNull(resultRef.get()) { "Timed out waiting for IO block" }.getOrThrow()
    }

    private suspend fun signInTestUser(): String = withContext(Dispatchers.IO) {
        withTimeout(6000L) {
            val email = "startup_${System.nanoTime()}@test.com"
            val result = try {
                auth.signInWithEmailAndPassword(email, "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(email, "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    @Test
    fun nourishStartupScreen_rendersOrbFoodsBrandTagline_andCompletesSmoothly() {
        var finished = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                NourishStartupScreen(
                    durationMillis = 1200L,
                    onStartupFinished = { finished = true }
                )
            }
        }

        // Advance to 1050ms: all staggered entrances complete (tagline settles by ~960ms) before 1200ms finish
        composeRule.mainClock.advanceTimeBy(1050L)

        composeRule.onNodeWithTag("nourish_startup_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_ai_orb").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_food_smoothie").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_food_salad").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_food_fruits").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_food_bowl").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_brand_title").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_brand_title").assertTextContains("NOURISH AI")
        composeRule.onNodeWithTag("startup_tagline").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_tagline").assertTextContains(
            "Your health. Your rhythm. Your intelligence."
        )
        composeRule.onNodeWithTag("startup_progress_bar").assertIsDisplayed()

        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(timeoutMillis = 3000L) { finished }
        assertTrue(finished)
    }

    @Test
    fun nourishAppRoot_unauthenticatedUser_transitionsFromStartupToAuthScreen() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                NourishAppRoot(
                    firebaseAuth = auth,
                    startupDurationMillis = 800L,
                    attemptSilentAutoSignIn = false,
                    repositoryFactory = { _, _ -> NourishRepository(firestore, auth) }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithTag("nourish_startup_screen").assertIsDisplayed()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("google_sign_in_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Feel good in\nyour everyday.").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
    }

    @Test
    fun nourishAppRoot_missingFirebaseAuth_displaysConfigurationError() {
        composeRule.setContent {
            MyApplicationTheme {
                NourishAppRoot(
                    firebaseAuth = null,
                    firebaseErrorMessage = "This APK is missing Firebase configuration."
                )
            }
        }

        composeRule.onNodeWithTag("firebase_configuration_error").assertIsDisplayed()
        composeRule.onNodeWithText("Nourish AI couldn't start").assertIsDisplayed()
        composeRule.onNodeWithText("This APK is missing Firebase configuration.").assertIsDisplayed()
    }

    @Test
    fun nourishAppRoot_authenticatedUser_transitionsFromStartupToDashboardPreservingNavigation() {
        runIoWithComposeLooper { signInTestUser() }

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MyApplicationTheme {
                NourishAppRoot(
                    firebaseAuth = auth,
                    startupDurationMillis = 800L,
                    attemptSilentAutoSignIn = false,
                    repositoryFactory = { _, _ -> NourishRepository(firestore, auth) }
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithTag("nourish_startup_screen").assertIsDisplayed()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("nav_item_dashboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_item_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_item_coach").assertIsDisplayed()
    }

    private companion object {
        const val TEST_APP_NAME = "startup-experience-test-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
