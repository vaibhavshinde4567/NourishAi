package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DailyLog
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.GroundingLink
import com.example.data.repository.NourishRepository
import com.example.data.repository.NutriAiTransport
import com.example.data.repository.NutriLiveHandle
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DateUtils
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference

/**
 * End-to-End Test & Simulation Suite for Nutri AI across all 4 steps:
 *  1. Intent Filter (off-topic rejection vs health/nutrition acceptance)
 *  2. Health Query & Gemini Integration (streaming structured answer + Firestore persistence)
 *  3. Google Search Grounding (filtering to authoritative Health & YouTube links + UI cards)
 *  4. Voice Chat Setup (Manifest permissions, LiveGenerativeModel creation, permission flow, Live HUD & teardown)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NutriCoachEndToEndTest {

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

        // Ensure [DEFAULT] app exists for Firebase.ai calls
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

        // Dedicated named FirebaseApp bound to local Firestore + Auth emulators
        val existingE2E = FirebaseApp.getApps(appContext).firstOrNull { it.name == E2E_APP_NAME }
        val testApp = if (existingE2E == null) {
            val created = FirebaseApp.initializeApp(
                appContext,
                FirebaseOptions.Builder()
                    .setApplicationId("com.example.e2e")
                    .setProjectId(PROJECT_ID)
                    .setApiKey("fake-api-key-for-emulator")
                    .build(),
                E2E_APP_NAME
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
            existingE2E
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
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            resultRef.set(runCatching { withTimeout(timeoutMs) { block() } })
        }
        val deadline = System.currentTimeMillis() + timeoutMs + 1000L
        while (resultRef.get() == null && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(15)
        }
        return checkNotNull(resultRef.get()) { "Timed out waiting for IO block after ${timeoutMs}ms" }.getOrThrow()
    }

    private suspend fun signInTestUser(): String = withContext(Dispatchers.IO) {
        withTimeout(6000L) {
            val result = try {
                auth.signInWithEmailAndPassword("nutri_e2e@test.com", "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword("nutri_e2e@test.com", "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    // -------------------------------------------------------------------------
    // STEP 1 + 2 + 3: Repository-Level Verification (Real Filters & Fallbacks)
    // -------------------------------------------------------------------------

    @Test
    fun step1And3_realDomainClassifierAndLinkFilter_validateStrictBoundaries() {
        val repo = AiCoachRepository()

        // Step 1: Local domain gate verification
        assertFalse(
            "Off-topic geography question must be rejected",
            repo.classifyDomainLocally("What is the capital of France?", emptyList())
        )
        assertFalse(
            "Off-topic question must remain rejected even after prior health history",
            repo.classifyDomainLocally(
                "What is the capital of France?",
                listOf("user" to "How many calories in chicken breast?")
            )
        )
        assertTrue(
            "Nutrition question must be accepted",
            repo.classifyDomainLocally(
                "How many calories and proteins are in 100g of cooked chicken breast?",
                emptyList()
            )
        )

        // Step 3: Real Google Search Grounding link filter verification
        val rawLinks = listOf(
            GroundingLink("Chicken Breast Nutrition - USDA FoodData Central", "https://fdc.nal.usda.gov/food-details/171477", "fdc.nal.usda.gov"),
            GroundingLink("Chicken Breast Nutrition Facts & Calories - Healthline", "https://www.healthline.com/nutrition/calories-in-chicken", "healthline.com"),
            GroundingLink("High Protein Chicken Breast Macros Explained", "https://www.youtube.com/watch?v=chicken123", "youtube.com"),
            GroundingLink("ESPN Sports Scores Today", "https://www.espn.com/nfl/scoreboard", "espn.com"),
            GroundingLink("Buy Kitchen Timer on Amazon", "https://www.amazon.com/dp/B0000", "amazon.com"),
            GroundingLink("Facebook Social Post", "https://www.facebook.com/random", "facebook.com")
        )

        val filtered = repo.filterHealthAndYoutubeLinks(rawLinks)
        assertEquals("Only the 3 authoritative health/YouTube links must remain", 3, filtered.size)
        assertTrue(filtered.any { it.domain.contains("usda.gov") && !it.isYoutube })
        assertTrue(filtered.any { it.domain.contains("healthline.com") && !it.isYoutube })
        assertTrue(filtered.any { it.domain.contains("youtube.com") && it.isYoutube })
        assertFalse(filtered.any { it.domain.contains("espn.com") || it.domain.contains("amazon.com") || it.domain.contains("facebook.com") })
    }

    // -------------------------------------------------------------------------
    // STEP 1 END-TO-END: Intent Filter Rejects Off-Topic Query in CoachScreen UI
    // -------------------------------------------------------------------------

    @Test
    fun step1_intentFilter_offTopicQuery_displaysRejectionAndNoSourcesInUiAndFirestore() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper {
            signInTestUser()
            nourishRepo.clearChatMessages()
        }

        var geminiChatInvoked = false
        val transport = createSimulatedTransport(
            intentResponder = { prompt ->
                assertTrue(prompt.contains("What is the capital of France?"))
                """{"isHealthOrNutrition":false,"refinedClinicalPrompt":"","searchTopic":""}"""
            },
            chatResponder = {
                geminiChatInvoked = true
                flow { emit("Should not be called") }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = transport)

        composeRule.setContent {
            MyApplicationTheme {
                CoachScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        // Send off-topic prompt through UI
        composeRule.onNodeWithTag("coach_input_field").performTextInput("What is the capital of France?")
        composeRule.onNodeWithTag("coach_send_button").performClick()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithText(AiCoachRepository.OUT_OF_DOMAIN_MESSAGE, substring = true)
                    .assertIsDisplayed()
            }.isSuccess
        }

        // Confirm Step 2 Gemini health chat & Step 3 links were NOT invoked or attached
        assertFalse("Gemini chat generation must NOT be called for off-topic queries", geminiChatInvoked)
        composeRule.onAllNodesWithTag("grounding_sources_header").assertCountEquals(0)

        // Confirm saved cleanly in Firestore
        val saved = runIoWithComposeLooper {
            nourishRepo.observeChatMessages().first { msgs ->
                msgs.any { it.role == "model" && it.content.contains("only related to health and nutrition") }
            }
        }
        val rejectionMsg = saved.first { it.role == "model" && it.content.contains("only related to health and nutrition") }
        assertTrue("Off-topic rejection must have zero grounding links", rejectionMsg.sources.isEmpty())
    }

    // -------------------------------------------------------------------------
    // STEP 2 & 3 END-TO-END: Health Query -> Streaming Gemini + Search Grounding UI
    // -------------------------------------------------------------------------

    @Test
    fun step2And3_healthQuery_streamsGeminiAnswerAndDisplaysFilteredSources() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper {
            signInTestUser()
            nourishRepo.clearChatMessages()
        }

        val transport = createSimulatedTransport(
            intentResponder = { prompt ->
                assertTrue(prompt.contains("chicken breast"))
                """{
                    "isHealthOrNutrition": true,
                    "refinedClinicalPrompt": "Provide exact calories, protein, fat, carbohydrates, and clinical nutrition benefits per 100g of cooked skinless chicken breast.",
                    "searchTopic": "100g cooked chicken breast calories protein USDA"
                }"""
            },
            chatResponder = { onRawLink ->
                // Mixed raw Google Search grounding chunks (health sites + YouTube + unrelated commercial/sports links)
                onRawLink(GroundingLink("Calories in Chicken Breast - Healthline", "https://www.healthline.com/nutrition/calories-in-chicken", "healthline.com"))
                onRawLink(GroundingLink("USDA FoodData Central: Chicken Breast", "https://fdc.nal.usda.gov/food-details/171477", "fdc.nal.usda.gov"))
                onRawLink(GroundingLink("Chicken Breast Protein & Macros Breakdown", "https://www.youtube.com/watch?v=macro100g", "youtube.com"))
                onRawLink(GroundingLink("Unrelated Sports News", "https://www.espn.com/news", "espn.com"))
                onRawLink(GroundingLink("Amazon Shopping Deal", "https://www.amazon.com/deal", "amazon.com"))

                flow {
                    emit("### 100g Cooked Chicken Breast Nutrition\n\n")
                    delay(20)
                    emit("• **Calories**: ~165 kcal\n")
                    emit("• **Protein**: ~31.0 g lean complete protein\n")
                    emit("• **Fat**: ~3.6 g (low saturated fat)\n")
                    emit("• **Carbohydrates**: 0 g\n\n")
                    emit("Excellent high-satiety protein choice for muscle recovery and steady blood sugar.")
                }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = transport)

        composeRule.setContent {
            MyApplicationTheme {
                CoachScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        val query = "How many calories and proteins are in 100g of cooked chicken breast?"
        composeRule.onNodeWithTag("coach_input_field").performTextInput(query)
        composeRule.onNodeWithTag("coach_send_button").performClick()

        // Verify streamed structured answer and Google Search Grounding cards appear in UI
        composeRule.waitUntil(timeoutMillis = 6000L) {
            composeRule.onAllNodesWithTag("grounding_sources_header").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("165 kcal", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("31.0 g", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("grounding_sources_header")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("GOOGLE HEALTH & YOUTUBE SOURCES")
        composeRule.onNodeWithTag("grounding_link_0").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("grounding_link_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("grounding_link_2").performScrollTo().assertIsDisplayed()
        // Verify filtered-out links (espn.com / amazon.com) do NOT appear
        composeRule.onAllNodesWithTag("grounding_link_3").assertCountEquals(0)
        composeRule.onNodeWithText("Calories in Chicken Breast - Healthline", substring = true).assertExists()
        composeRule.onNodeWithText("Chicken Breast Protein & Macros Breakdown", substring = true).assertExists()

        // Verify persistence in Firestore including filtered sources
        val saved = runIoWithComposeLooper {
            nourishRepo.observeChatMessages().first { msgs ->
                msgs.any { it.role == "model" && it.content.contains("165 kcal") }
            }
        }
        val answerMsg = saved.first { it.role == "model" && it.content.contains("165 kcal") }
        assertEquals(3, answerMsg.sources.size)
        assertTrue(answerMsg.sources.any { it["domain"] == "youtube.com" && it["isYoutube"] == "true" })
    }

    // -------------------------------------------------------------------------
    // STEP 4: Voice Chat Setup (Manifest, LiveGenerativeModel, Permissions & Live HUD)
    // -------------------------------------------------------------------------

    @OptIn(PublicPreviewAPI::class)
    @Test
    fun step4_voiceChatSetup_manifestLiveModelPermissionsAndHudLifecycle_noCrashes() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper {
            signInTestUser()
            nourishRepo.clearChatMessages()
        }

        // 4A. Inspect AndroidManifest permissions
        val pkgInfo = appContext.packageManager.getPackageInfo(
            appContext.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val declaredPermissions = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("Manifest must declare RECORD_AUDIO", Manifest.permission.RECORD_AUDIO in declaredPermissions)
        assertTrue("Manifest must declare INTERNET", Manifest.permission.INTERNET in declaredPermissions)

        // 4B. Verify real Firebase.ai.liveModel("gemini-3.8-live") builds cleanly without runtime crash
        val realRepo = AiCoachRepository()
        val liveModel: LiveGenerativeModel = realRepo.createNutriLiveModel("Goal: Manage blood sugar")
        assertNotNull("LiveGenerativeModel (gemini-3.8-live) must initialize cleanly", liveModel)

        // 4C. Test permission-denied + permission-granted UI & Live Voice HUD lifecycle
        var stopCalled = false
        var closeCalled = false
        var voiceConnected = false
        val simulatedTransport = createSimulatedTransport(
            onVoiceConnected = { voiceConnected = true },
            liveHandleFactory = {
                object : NutriLiveHandle {
                    override suspend fun startAudioConversation(
                        onTranscript: (userText: String, modelText: String) -> Unit,
                        onGoAway: () -> Unit
                    ) {
                        onTranscript("How much protein in chicken breast?", "")
                        delay(50)
                        onTranscript("", "100 grams of cooked chicken breast provides about 31 grams of protein and 165 calories.")
                        // Keep session alive until cancelled or stopped
                        delay(30_000L)
                    }

                    override fun stopAudioConversation() {
                        stopCalled = true
                    }

                    override suspend fun close() {
                        closeCalled = true
                    }
                }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = simulatedTransport)

        // Ensure RECORD_AUDIO is initially revoked -> tapping voice triggers permission request gracefully (no crash)
        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.denyPermissions(Manifest.permission.RECORD_AUDIO)

        composeRule.setContent {
            MyApplicationTheme {
                CoachScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        // Tap mic while permission is not yet granted -> must not crash
        composeRule.onNodeWithTag("coach_voice_button").performClick()
        composeRule.waitForIdle()

        // Grant RECORD_AUDIO permission, open HUD, switch to Live WebSocket mode, and connect live voice session
        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)
        composeRule.onNodeWithTag("voice_chat_header_button").performClick()
        composeRule.waitUntil(timeoutMillis = 4000L) {
            composeRule.onAllNodesWithTag("voice_mode_live").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("voice_mode_live").performClick()
        composeRule.onNodeWithTag("stop_voice_button").performClick()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            runCatching {
                composeRule.onNodeWithTag("live_voice_card").assertIsDisplayed()
                composeRule.onNodeWithTag("live_voice_user_transcript").assertIsDisplayed()
                composeRule.onNodeWithTag("live_voice_model_transcript").assertIsDisplayed()
            }.isSuccess
        }

        composeRule.onNodeWithTag("live_voice_status")
            .assertTextContains("Listening & Speaking Live", substring = true)
        composeRule.onNodeWithTag("live_voice_user_transcript")
            .assertTextContains("How much protein in chicken breast?", substring = true)
        composeRule.onNodeWithTag("live_voice_model_transcript")
            .assertTextContains("31 grams of protein", substring = true)

        // End voice session cleanly via HUD End button
        composeRule.onNodeWithTag("stop_voice_button").performClick()
        composeRule.waitUntil(timeoutMillis = 4000L) {
            stopCalled && closeCalled
        }
        assertTrue("stopAudioConversation() must be called on stop", stopCalled)
        assertTrue("close() must be called on stop", closeCalled)
        assertTrue("Live Voice must connect via Firebase AI Logic without custom key", voiceConnected)

        // Verify live transcripts were saved to Firestore chat_history
        val saved = runIoWithComposeLooper {
            nourishRepo.observeChatMessages().first { msgs ->
                msgs.any { it.content.contains("How much protein in chicken breast?") } &&
                    msgs.any { it.content.contains("31 grams of protein") }
            }
        }
        assertTrue(saved.size >= 2)
    }

    // -------------------------------------------------------------------------
    // QUOTA / API FAILURE HONESTY: Zero Canned Fallbacks + Actionable Retry
    // -------------------------------------------------------------------------

    @Test
    fun quotaAndApiFailure_neverReturnsCannedFallback_emitsHonestError() {
        val quotaFailingTransport = createSimulatedTransport(
            intentResponder = { prompt ->
                """{"isHealthOrNutrition":true,"refinedClinicalPrompt":"$prompt","searchTopic":"nutrition"}"""
            },
            chatResponder = {
                flow {
                    throw RuntimeException("429 RESOURCE_EXHAUSTED: Quota exceeded for Gemini API")
                }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = quotaFailingTransport)
        val userProfileContext = "Goal: Manage diabetes & blood pressure; Diet: High-fiber vegetarian; Allergies: Peanuts"

        val events = runIoWithComposeLooper {
            aiRepo.streamNutriChatWithGrounding(
                history = emptyList(),
                userMessage = "How many calories and protein are in wild salmon?",
                userContextSummary = userProfileContext
            ).toList()
        }

        val combinedText = events.joinToString("") { it.textChunk }.trim()
        assertEquals("Synthetic canned fallback text must NEVER be generated on error", "", combinedText)
        val errorEvent = events.firstOrNull { it.isError }
        assertNotNull("Honest error event must be emitted on API/quota failure", errorEvent)
        assertTrue(
            "Error event must communicate actual quota/API failure reason",
            errorEvent!!.errorMessage.orEmpty().contains("429", ignoreCase = true) ||
                errorEvent.errorMessage.orEmpty().contains("Quota", ignoreCase = true)
        )
    }

    @Test
    fun blankOrEmptyStream_showsHonestErrorAndRetryButtonWithoutFakeProse() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper {
            signInTestUser()
            nourishRepo.clearChatMessages()
        }

        val blankPayloadTransport = createSimulatedTransport(
            intentResponder = { """{"isHealthOrNutrition":true,"refinedClinicalPrompt":"best healthy diet","searchTopic":"balanced diet nutrition"}""" },
            chatResponder = {
                flow {
                    emit("")
                    emit("   \n  ")
                }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = blankPayloadTransport)

        composeRule.setContent {
            MyApplicationTheme {
                CoachScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("coach_input_field").performTextInput("which is best diet")
        composeRule.onNodeWithTag("coach_send_button").performClick()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            composeRule.onAllNodesWithTag("coach_retry_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("coach_retry_button").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Addressing your question", substring = true).assertCountEquals(0)
    }

    // -------------------------------------------------------------------------
    // FIREBASE AI LOGIC ONLY: Zero Gemini Key UI + Honest Error & Retry
    // -------------------------------------------------------------------------

    @Test
    fun firebaseAiLogic_coachScreenHasZeroKeyUi_andShowsHonestErrorWithRetryOnFailure() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper {
            signInTestUser()
            nourishRepo.clearChatMessages()
        }

        val failingTransport = createSimulatedTransport(
            intentResponder = {
                """{"isHealthOrNutrition":true,"refinedClinicalPrompt":"calories in an apple","searchTopic":"apple calories nutrition"}"""
            },
            chatResponder = {
                flow {
                    throw RuntimeException("Firebase AI backend temporarily unreachable")
                }
            }
        )
        val aiRepo = AiCoachRepository(customTransport = failingTransport)

        composeRule.setContent {
            MyApplicationTheme {
                CoachScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        // Zero user-supplied Gemini API key UI elements anywhere in CoachScreen
        composeRule.onAllNodesWithTag("coach_api_key_input").assertCountEquals(0)
        composeRule.onAllNodesWithTag("coach_manage_key_settings_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("coach_open_settings_button").assertCountEquals(0)

        composeRule.onNodeWithTag("coach_input_field").performTextInput("How many calories in an apple?")
        composeRule.onNodeWithTag("coach_send_button").performClick()

        composeRule.waitUntil(timeoutMillis = 6000L) {
            composeRule.onAllNodesWithTag("coach_retry_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("coach_retry_button").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("coach_open_settings_button").assertCountEquals(0)
    }

    @Test
    fun settingsScreen_rendersZeroGeminiApiKeyInputsOrButtons() {
        val nourishRepo = NourishRepository(firestore, auth)
        runIoWithComposeLooper { signInTestUser() }
        val aiRepo = AiCoachRepository()

        composeRule.setContent {
            MyApplicationTheme {
                SettingsScreen(repository = nourishRepo, aiRepository = aiRepo)
            }
        }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("settings_api_key_input").assertCountEquals(0)
        composeRule.onAllNodesWithTag("settings_save_api_key_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("settings_clear_api_key_button").assertCountEquals(0)
        composeRule.onAllNodesWithTag("settings_api_key_notice").assertCountEquals(0)
        composeRule.onAllNodesWithText("GEMINI API KEY", substring = true).assertCountEquals(0)
    }

    @Test
    fun clinicalAiHelpers_neverMentionUserApiKeysOrSettings_onError() {
        val repo = AiCoachRepository()
        val blankBmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)

        val doctorReply = runIoWithComposeLooper(timeoutMs = 15_000L) {
            repo.consultDoctorAI(
                symptoms = "Mild dizziness",
                age = "42",
                sugar = "110",
                bp = "128/84",
                currentMeds = "None"
            )
        }
        assertFalse(
            "Doctor AI must never ask for a user API key or Settings redirect",
            doctorReply.contains("API key", ignoreCase = true) || doctorReply.contains("Settings", ignoreCase = true)
        )

        val rxResult = runIoWithComposeLooper(timeoutMs = 15_000L) {
            repo.analyzePrescriptionSheet(bitmap = blankBmp)
        }
        assertFalse(
            "Prescription OCR must never ask for a user API key or Settings redirect",
            rxResult.clinicalSummary.contains("API key", ignoreCase = true) ||
                rxResult.clinicalSummary.contains("Settings", ignoreCase = true)
        )
    }

    @Test
    fun chatHistorySanitizer_andExpandedDomainClassifier_preventMalformedGeminiTurns() {
        val repo = AiCoachRepository()

        val messyHistory = listOf(
            "model" to "Welcome!",
            "user" to "   ",
            "user" to "First failed question",
            "user" to "What should I eat for energy?",
            "model" to "Try oats with almonds.",
            "model" to "Also hydrate well.",
            "user" to "Orphaned trailing user turn"
        )
        val sanitized = repo.sanitizeHistoryPairs(messyHistory, maxItems = 6)
        assertEquals(2, sanitized.size)
        assertEquals("user", sanitized[0].first)
        assertEquals("What should I eat for energy?", sanitized[0].second)
        assertEquals("model", sanitized[1].first)
        assertTrue(sanitized[1].second.contains("Try oats with almonds."))
        assertTrue(sanitized[1].second.contains("Also hydrate well."))

        assertTrue(repo.classifyDomainLocally("Best vegetarian quinoa bowl for fatigue?", emptyList()))
        assertTrue(repo.classifyDomainLocally("Is intermittent fasting safe with headaches?", emptyList()))
        assertFalse(repo.classifyDomainLocally("Who is the prime minister of Canada?", emptyList()))

        val safeErr = repo.toSafeUserErrorMessage(
            IllegalStateException("Missing API key in Settings"),
            allTimedOut = false
        )
        assertFalse(safeErr.contains("API key", ignoreCase = true))
        assertFalse(safeErr.contains("Settings", ignoreCase = true))
    }

    @Test
    fun firestoreChatHistoryAndHealthSync_preserveLatestMessagesAndConcurrentDailyLogUpdates() {
        val nourishRepo = NourishRepository(firestore, auth)
        val today = DateUtils.todayString()
        runIoWithComposeLooper(timeoutMs = 15_000L) {
            signInTestUser()
            nourishRepo.clearChatMessages()

            // Verify observeChatMessages(limit = 5) returns the newest 5 messages in chronological order
            for (i in 1..7) {
                nourishRepo.addChatMessage(
                    role = if (i % 2 == 1) "user" else "model",
                    content = "Nutri message #$i"
                )
                delay(15)
            }
            val latestFive = nourishRepo.observeChatMessages(limit = 5).first { it.size == 5 }
            assertEquals("Nutri message #3", latestFive.first().content)
            assertEquals("Nutri message #7", latestFive.last().content)

            // Verify concurrent health telemetry writes preserve createdAt and merge under dailyLogMutex
            val uid = checkNotNull(auth.currentUser?.uid)
            coroutineScope {
                val jobs = listOf(
                    async { nourishRepo.addWaterIntake(today, 300L) },
                    async { nourishRepo.syncHealthTelemetryLog(dateStr = today, steps = 4200L, pulse = 72, sleepHours = 7.5) },
                    async {
                        nourishRepo.updateDailyLog(
                            DailyLog(
                                userId = uid,
                                date = today,
                                waterMl = 300L,
                                steps = 4200L,
                                sleepHours = 7.5,
                                mood = "Energized"
                            )
                        )
                    }
                )
                jobs.awaitAll()
            }

            val persistedLog = nourishRepo.observeDailyLog(today).first { it != null }
            assertNotNull(persistedLog?.createdAt)
            assertEquals(today, persistedLog?.date)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createSimulatedTransport(
        intentResponder: (String) -> String = { """{"isHealthOrNutrition":true,"refinedClinicalPrompt":"health query","searchTopic":"nutrition"}""" },
        chatResponder: ((GroundingLink) -> Unit) -> Flow<String> = { flow { emit("Balanced nutrition response.") } },
        onVoiceConnected: (() -> Unit)? = null,
        liveHandleFactory: () -> NutriLiveHandle = {
            object : NutriLiveHandle {
                override suspend fun startAudioConversation(
                    onTranscript: (String, String) -> Unit,
                    onGoAway: () -> Unit
                ) {}
                override fun stopAudioConversation() {}
                override suspend fun close() {}
            }
        }
    ): NutriAiTransport = object : NutriAiTransport {
        override suspend fun classifyIntentJson(prompt: String): String {
            return intentResponder(prompt)
        }

        override fun streamGroundedChat(
            history: List<Pair<String, String>>,
            prompt: String,
            onRawLink: (GroundingLink) -> Unit,
            onSearchHtml: (String) -> Unit
        ): Flow<String> {
            return chatResponder(onRawLink)
        }

        override suspend fun fetchGroundingLinks(searchTopic: String): List<GroundingLink> {
            return emptyList()
        }

        override suspend fun connectLiveVoice(
            userContextSummary: String,
            modelFactory: (String) -> Any
        ): NutriLiveHandle {
            onVoiceConnected?.invoke()
            // Also verify real LiveGenerativeModel creation succeeds during connection setup
            val model = modelFactory(userContextSummary)
            assertTrue("Expected LiveGenerativeModel instance", model is LiveGenerativeModel)
            return liveHandleFactory()
        }
    }

    private companion object {
        const val E2E_APP_NAME = "nutri-e2e-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
