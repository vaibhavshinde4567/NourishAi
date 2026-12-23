package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.NourishRepository
import com.example.ui.MainAppNavigation
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.VoiceCoachEventReducer
import com.example.ui.screens.VoiceCoachPhase
import com.example.ui.screens.VoiceCoachScreen
import com.example.ui.screens.VoiceCoachUiState
import com.example.ui.theme.MyApplicationTheme
import com.example.util.VapiSdkConfig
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class VoiceCoachScreenTest {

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
                    .setApplicationId("com.example.voicecoachtest")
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

    private suspend fun signInTestUser(): String = withContext(Dispatchers.IO) {
        withTimeout(6000L) {
            val email = "voice_coach_${System.nanoTime()}@test.com"
            val result = try {
                auth.signInWithEmailAndPassword(email, "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(email, "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    @Test
    fun vapiSdkConfigAndManifestPermissions_meetSecurityAndVoiceRequirements() {
        assertEquals("2d005c45-aa43-4fc0-82c2-16fce684b24c", VapiSdkConfig.ASSISTANT_ID)
        assertNull(VapiSdkConfig.resolvePublicApiKey(VapiSdkConfig.PLACEHOLDER_VALUE))
        assertNull(VapiSdkConfig.resolvePublicApiKey("  "))
        assertNull(VapiSdkConfig.resolvePublicApiKey("null"))
        assertEquals("pk_test_123", VapiSdkConfig.resolvePublicApiKey("  pk_test_123  "))

        val pkgInfo = appContext.packageManager.getPackageInfo(
            appContext.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(Manifest.permission.RECORD_AUDIO in perms)
        assertTrue(Manifest.permission.INTERNET in perms)
        assertTrue(Manifest.permission.ACCESS_NETWORK_STATE in perms)
        assertTrue(Manifest.permission.MODIFY_AUDIO_SETTINGS in perms)
    }

    @Test
    fun voiceCoachEventReducer_tracksRealVapiSdkLifecycleStatesAndTranscripts() {
        assertEquals("00:00", VoiceCoachEventReducer.formatDuration(0))
        assertEquals("02:05", VoiceCoachEventReducer.formatDuration(125))

        var state = VoiceCoachUiState()
        assertEquals(VoiceCoachPhase.IDLE, state.phase)
        assertTrue(state.transcripts.isEmpty())

        state = VoiceCoachEventReducer.applySdkEvent(state, "sdk-loaded", "ready")
        assertTrue(state.isSdkLoaded)

        state = VoiceCoachEventReducer.applySdkEvent(state, "call-start", "")
        assertTrue(state.isCallActive)
        assertEquals(VoiceCoachPhase.LISTENING, state.phase)

        // Partial user transcript, replaced cleanly by final transcript
        state = VoiceCoachEventReducer.applySdkEvent(
            state,
            "transcript",
            """{"role":"user","text":"What should I eat","isPartial":true}"""
        )
        assertEquals(1, state.transcripts.size)
        assertTrue(state.transcripts[0].isPartial)

        state = VoiceCoachEventReducer.applySdkEvent(
            state,
            "transcript",
            """{"role":"user","text":"What should I eat for breakfast?","isPartial":false}"""
        )
        assertEquals(1, state.transcripts.size)
        assertFalse(state.transcripts[0].isPartial)
        assertEquals(VoiceCoachPhase.THINKING, state.phase)

        // Assistant starts speaking + live volume telemetry
        state = VoiceCoachEventReducer.applySdkEvent(state, "speech-start", "")
        assertEquals(VoiceCoachPhase.SPEAKING, state.phase)

        state = VoiceCoachEventReducer.applySdkEvent(state, "volume-level", "0.742")
        assertEquals(0.742f, state.volumeLevel, 0.001f)

        state = VoiceCoachEventReducer.applySdkEvent(
            state,
            "transcript",
            """{"role":"assistant","text":"Try Greek yogurt with berries and chia seeds.","isPartial":false}"""
        )
        assertEquals(2, state.transcripts.size)
        assertEquals("assistant", state.transcripts[1].role)

        // Muting and returning to listening
        state = VoiceCoachEventReducer.applySdkEvent(state, "speech-end", "")
        assertEquals(VoiceCoachPhase.LISTENING, state.phase)
        assertEquals(0f, state.volumeLevel, 0.001f)

        state = VoiceCoachEventReducer.applySdkEvent(state, "muted", "true")
        assertTrue(state.isMuted)

        // Clean call end
        state = VoiceCoachEventReducer.applySdkEvent(state, "call-end", "")
        assertFalse(state.isCallActive)
        assertEquals(VoiceCoachPhase.IDLE, state.phase)

        // Error emits honest guidance without faking connection
        val errorState = VoiceCoachEventReducer.applySdkEvent(
            state,
            "error",
            "WebRTC ICE failed",
            hasMicPermission = true,
            isSecretConfigured = true
        )
        assertEquals(VoiceCoachPhase.ERROR, errorState.phase)
        assertFalse(errorState.isCallActive)
        assertNotNull(errorState.reconnectionGuidance)
    }

    @Test
    fun dashboardScreen_rendersVoiceCoachCardAndNavigatesToVoiceCoachRoute() {
        runIoWithComposeLooper { signInTestUser() }
        val repository = NourishRepository(firestore, auth)
        var navigatedRoute: String? = null

        composeRule.setContent {
            MyApplicationTheme {
                DashboardScreen(
                    repository = repository,
                    onNavigate = { navigatedRoute = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_voice_coach_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Meet Your AI Voice Coach").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Your personal nutrition and wellness companion, ready to talk."
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("start_voice_coach_button").performScrollTo().performClick()
        assertEquals("voice-coach", navigatedRoute)
    }

    @Test
    fun voiceCoachScreen_rendersFuturisticInterfaceAndBackNavigationWorks() {
        var backInvoked = false
        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.grantPermissions(Manifest.permission.RECORD_AUDIO)

        composeRule.setContent {
            MyApplicationTheme {
                VoiceCoachScreen(onBack = { backInvoked = true })
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("voice_coach_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_coach_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_coach_status_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_coach_duration").assertTextContains("00:00")
        composeRule.onNodeWithTag("voice_coach_orb").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_coach_transcript_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_coach_primary_action_button").assertIsDisplayed()

        composeRule.onNodeWithTag("voice_coach_back_button").performClick()
        assertTrue(backInvoked)
    }

    @Test
    fun voiceCoachScreen_withoutMicPermission_showsGuidanceWithoutCrash() {
        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.denyPermissions(Manifest.permission.RECORD_AUDIO)

        composeRule.setContent {
            MyApplicationTheme {
                VoiceCoachScreen(onBack = {})
            }
        }
        composeRule.waitForIdle()

        // Screen still renders cleanly and tapping Start triggers mic permission handling
        composeRule.onNodeWithTag("voice_coach_primary_action_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_coach_error_banner").assertIsDisplayed()
    }

    @Test
    fun mainAppNavigation_navigatesDashboardToVoiceCoachAndBackPreservingNutriChat() {
        runIoWithComposeLooper { signInTestUser() }
        val repository = NourishRepository(firestore, auth)
        val aiRepository = AiCoachRepository()

        composeRule.setContent {
            MyApplicationTheme {
                MainAppNavigation(
                    repository = repository,
                    aiRepository = aiRepository,
                    initialRoute = "dashboard"
                )
            }
        }
        composeRule.waitForIdle()

        // Navigate from Dashboard card into dedicated /voice-coach screen
        composeRule.onNodeWithTag("start_voice_coach_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("voice_coach_screen").assertIsDisplayed()
        composeRule.onAllNodesWithTag("coach_chat_list").assertCountEquals(0)

        // Back button returns cleanly to Dashboard with Nutri Chat bottom tab intact
        composeRule.onNodeWithTag("voice_coach_back_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodesWithTag("dashboard_voice_coach_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_voice_coach_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_item_coach").assertIsDisplayed()
    }

    private companion object {
        const val TEST_APP_NAME = "voice-coach-test-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
