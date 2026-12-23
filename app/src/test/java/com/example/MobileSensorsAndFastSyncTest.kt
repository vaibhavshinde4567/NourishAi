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
import com.example.data.fit.GoogleFitRepository
import com.example.data.model.UserProfile
import com.example.data.repository.NourishRepository
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.BreathingSignalStatus
import com.example.util.DateUtils
import com.example.util.OutdoorLocationFilter
import com.example.util.PpgSignalProcessor
import com.example.util.PpgSignalQuality
import com.example.util.ProfileMetabolicCalculator
import com.example.util.RespiratorySignalProcessor
import com.example.util.SleepWindowTracker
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
import kotlin.math.PI
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MobileSensorsAndFastSyncTest {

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
                    .setApplicationId("com.example.mobilesensorstest")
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

    private suspend fun signInTestUser(email: String = "mobile_sensors_${System.nanoTime()}@test.com"): String = withContext(Dispatchers.IO) {
        withTimeout(6000L) {
            val result = try {
                auth.signInWithEmailAndPassword(email, "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(email, "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    // ------------------------------------------------------------------------
    // 1. Camera PPG Anti-False-Data & Physiological Waveform Accuracy Tests
    // ------------------------------------------------------------------------

    @Test
    fun ppgSignalProcessor_rejectsFingerOffFlatAndErraticMotionNeverInventingBpm() {
        // Finger off (dark or neutral wall frame)
        assertFalse(PpgSignalProcessor.isFingerPresent(meanY = 12.0, meanU = 128.0, meanV = 128.0))
        assertFalse(PpgSignalProcessor.isFingerPresent(meanY = 160.0, meanU = 128.0, meanV = 132.0))
        // Warm illuminated red fingertip over lens + flash
        assertTrue(PpgSignalProcessor.isFingerPresent(meanY = 140.0, meanU = 110.0, meanV = 195.0))

        // Flat constant signal across 14s -> must never invent a BPM
        val dtMs = 33L
        val flatSamples = List(420) { 180.0 }
        val timestamps = List(420) { idx -> idx * dtMs }
        val flatResult = PpgSignalProcessor.analyzeWindow(flatSamples, timestamps)
        assertNull("Flat camera frame must never report a fake BPM", flatResult.bpm)
        assertEquals(PpgSignalQuality.LOW_CONFIDENCE, flatResult.quality)

        // Erratic alternating motion artifact -> must reject high CV / motion noise
        val chaoticSamples = List(420) { idx ->
            when {
                idx % 23 == 0 -> 230.0
                idx % 7 == 0 -> 120.0
                idx % 3 == 0 -> 195.0
                else -> 175.0
            }
        }
        val noisyResult = PpgSignalProcessor.analyzeWindow(chaoticSamples, timestamps)
        // Chaotic spikes either get rejected or fail consistency; confirm erratic jitter with alternating gaps is rejected
        val erraticGapsSamples = MutableList(420) { 170.0 }
        var spikeIdx = 12
        var toggle = false
        while (spikeIdx < erraticGapsSamples.size - 12) {
            erraticGapsSamples[spikeIdx] = 210.0
            spikeIdx += if (toggle) 12 else 36 // alternates ~400ms (150 BPM) and ~1200ms (50 BPM) -> CV > 0.20
            toggle = !toggle
        }
        val erraticResult = PpgSignalProcessor.analyzeWindow(erraticGapsSamples, timestamps)
        assertNull("Erratic IBI motion spikes must return null BPM", erraticResult.bpm)
        assertEquals(PpgSignalQuality.LOW_CONFIDENCE, erraticResult.quality)
    }

    @Test
    fun ppgSignalProcessor_accuratelyExtracts72BpmFromCleanSineWaveform() {
        // 15 seconds at 30 Hz (dt = 33.33ms), 1.2 Hz = 72 BPM
        val freqHz = 1.2
        val count = 450
        val timestamps = List(count) { i -> (i * 33.333).toLong() }
        val samples = List(count) { i ->
            val tSec = i * 33.333 / 1000.0
            185.0 + 3.5 * sin(2.0 * PI * freqHz * tSec)
        }

        val result = PpgSignalProcessor.analyzeWindow(samples, timestamps, targetDurationMs = 15_000L)
        assertEquals(PpgSignalQuality.GOOD_SIGNAL, result.quality)
        assertNotNull(result.bpm)
        assertTrue("Expected BPM around 72, got ${result.bpm}", result.bpm!! in 69..75)
        assertTrue(result.normalizedWaveform.isNotEmpty())
    }

    // ------------------------------------------------------------------------
    // 2. Chest Accelerometer Breathing Rate Tests
    // ------------------------------------------------------------------------

    @Test
    fun respiratorySignalProcessor_rejectsMotionAndFlatNoiseAndMeasures16BrMin() {
        val dtMs = 40L // 25 Hz
        val count = 580 // 23.2s

        // Walking / shaking motion artifact in recent 2s window -> TOO_MUCH_MOTION + null BPM
        val shakeSamples = List(count) { idx ->
            9.81 + if (idx > count - 60) 2.5 * sin(idx * 0.9) else 0.05 * sin(idx * 0.1)
        }
        val timestamps = List(count) { idx -> idx * dtMs }
        val shakeResult = RespiratorySignalProcessor.analyzeSamples(shakeSamples, timestamps)
        assertEquals(BreathingSignalStatus.TOO_MUCH_MOTION, shakeResult.status)
        assertNull("Motion artifact must never emit a breathing rate", shakeResult.breathsPerMinute)

        // Completely stationary table (flat 9.81) -> CALIBRATING + null BPM
        val tableSamples = List(count) { 9.81 }
        val tableResult = RespiratorySignalProcessor.analyzeSamples(tableSamples, timestamps)
        assertNull("Motionless table must not emit a fake breathing rate", tableResult.breathsPerMinute)

        // Realistic chest rise wave: 16 breaths/min = 0.2667 Hz, ~0.08 m/s² tilt magnitude
        val breathFreqHz = 16.0 / 60.0
        val breathSamples = List(count) { idx ->
            val tSec = (idx * dtMs) / 1000.0
            9.81 + 0.08 * sin(2.0 * PI * breathFreqHz * tSec)
        }
        val breathResult = RespiratorySignalProcessor.analyzeSamples(breathSamples, timestamps, targetDurationMs = 22_000L)
        assertEquals(BreathingSignalStatus.COMPLETED, breathResult.status)
        assertNotNull(breathResult.breathsPerMinute)
        assertTrue("Expected ~16 br/min, got ${breathResult.breathsPerMinute}", breathResult.breathsPerMinute!! in 14..18)
    }

    // ------------------------------------------------------------------------
    // 3. Outdoor GPS + Barometer Drift & Altitude Filtering Tests
    // ------------------------------------------------------------------------

    @Test
    fun outdoorLocationFilter_rejectsDriftAndImpossibleJumpsAndFiltersBarometerNoise() {
        // Poor GPS fix accuracy (> 25m) rejected
        assertFalse(OutdoorLocationFilter.acceptDelta(accuracyMeters = 45f, deltaMeters = 10f, deltaTimeSeconds = 5.0))
        // Stationary multipath jitter (< 2.5m) rejected
        assertFalse(OutdoorLocationFilter.acceptDelta(accuracyMeters = 6f, deltaMeters = 1.9f, deltaTimeSeconds = 3.0))
        // Teleport jump (> 12 m/s) rejected
        assertFalse(OutdoorLocationFilter.acceptDelta(accuracyMeters = 5f, deltaMeters = 60f, deltaTimeSeconds = 2.0))
        // Clean brisk walk (12m in 8s at ±6m accuracy = 1.5 m/s) accepted
        assertTrue(OutdoorLocationFilter.acceptDelta(accuracyMeters = 6f, deltaMeters = 12f, deltaTimeSeconds = 8.0))

        // Barometer noise (< 0.8m) does not accumulate elevation gain; genuine climb (>= 0.8m) does
        val (alt0, gain0) = OutdoorLocationFilter.accumulateElevationDelta(null, 100.0)
        assertEquals(100.0, alt0, 0.001)
        assertEquals(0.0, gain0, 0.001)

        val (alt1, gain1) = OutdoorLocationFilter.accumulateElevationDelta(alt0, 100.4)
        assertEquals(100.0, alt1, 0.001)
        assertEquals(0.0, gain1, 0.001)

        val (alt2, gain2) = OutdoorLocationFilter.accumulateElevationDelta(alt1, 102.2)
        assertEquals(102.2, alt2, 0.001)
        assertEquals(2.2, gain2, 0.001)
    }

    // ------------------------------------------------------------------------
    // 4. Profile Metabolic Calculator, Cadence SPM & Sleep Window Tests
    // ------------------------------------------------------------------------

    @Test
    fun profileMetabolicCalculator_zeroForZeroActivityAndScalesWithProfile() {
        assertEquals(0, ProfileMetabolicCalculator.computeActiveCaloriesKcal(steps = 0L, distanceMeters = 0.0))
        assertEquals(0.0, ProfileMetabolicCalculator.computeDistanceMeters(steps = 0L), 0.001)

        val heavierUser = UserProfile(heightCm = 182.0, weightKg = 90.0, gender = "Male")
        val lighterUser = UserProfile(heightCm = 160.0, weightKg = 55.0, gender = "Female")

        val heavyDist = ProfileMetabolicCalculator.computeDistanceMeters(steps = 5000L, profile = heavierUser)
        val lightDist = ProfileMetabolicCalculator.computeDistanceMeters(steps = 5000L, profile = lighterUser)
        assertTrue("Taller profile should cover more stride distance ($heavyDist vs $lightDist)", heavyDist > lightDist)

        val heavyKcal = ProfileMetabolicCalculator.computeActiveCaloriesKcal(steps = 5000L, distanceMeters = heavyDist, profile = heavierUser)
        val lightKcal = ProfileMetabolicCalculator.computeActiveCaloriesKcal(steps = 5000L, distanceMeters = lightDist, profile = lighterUser)
        assertTrue("Heavier profile should expend more active kcal ($heavyKcal vs $lightKcal)", heavyKcal > lightKcal)
    }

    @Test
    fun profileMetabolicCalculator_computesAccurateBmiMifflinBmrAndGoalMacros() {
        // BMI 70 kg / (1.75 m)^2 = 22.857 -> 22.9 (Normal Weight)
        val bmiNormal = ProfileMetabolicCalculator.computeBmi(weightKg = 70.0, heightCm = 175.0)
        assertEquals(22.9, bmiNormal, 0.05)
        assertEquals("Normal Weight", ProfileMetabolicCalculator.classifyBmi(bmiNormal))
        assertEquals("Underweight", ProfileMetabolicCalculator.classifyBmi(17.5))
        assertEquals("Overweight", ProfileMetabolicCalculator.classifyBmi(27.2))
        assertEquals("Obesity Class I", ProfileMetabolicCalculator.classifyBmi(31.8))

        // Mifflin-St Jeor BMR check: 10*75 + 6.25*178 - 5*30 + 5 = 750 + 1112.5 - 150 + 5 = 1717.5 -> 1718
        val maleProfile = UserProfile(
            age = 30,
            heightCm = 178.0,
            weightKg = 75.0,
            gender = "Male",
            primaryGoal = "Muscle Gain"
        )
        val femaleLossProfile = UserProfile(
            age = 30,
            heightCm = 165.0,
            weightKg = 75.0,
            gender = "Female",
            primaryGoal = "Weight Loss"
        )
        assertEquals(1718, ProfileMetabolicCalculator.computeBmrMifflinStJeor(maleProfile))
        // 10*75 + 6.25*165 - 5*30 - 161 = 750 + 1031.25 - 150 - 161 = 1470.25 -> 1470
        assertEquals(1470, ProfileMetabolicCalculator.computeBmrMifflinStJeor(femaleLossProfile))

        val muscleTargets = ProfileMetabolicCalculator.computeDailyNutritionTargets(maleProfile)
        val lossTargets = ProfileMetabolicCalculator.computeDailyNutritionTargets(femaleLossProfile)

        assertTrue("Muscle gain target (${muscleTargets.calorieTargetKcal}) should exceed TDEE (${muscleTargets.tdeeKcal})",
            muscleTargets.calorieTargetKcal > muscleTargets.tdeeKcal)
        assertTrue("Weight loss target (${lossTargets.calorieTargetKcal}) should be below TDEE (${lossTargets.tdeeKcal})",
            lossTargets.calorieTargetKcal < lossTargets.tdeeKcal)
        assertTrue("Higher weight/muscle goal should target more protein",
            muscleTargets.proteinGrams > lossTargets.proteinGrams)
        assertEquals(2625L, muscleTargets.waterTargetMl) // 75 * 35 ml
    }

    @Test
    fun stepTrackerComputeCadenceSpm_handlesIdlePausesAndMeasures120Spm() {
        // Fewer than 3 steps -> 0 spm
        assertEquals(0, StepTrackerManager.computeCadenceSpm(listOf(1000L, 1500L), nowMs = 2000L))
        // Paused for >5 seconds -> 0 spm
        assertEquals(0, StepTrackerManager.computeCadenceSpm(listOf(1000L, 1500L, 2000L, 2500L), nowMs = 8000L))
        // 500ms step interval = 2 steps/sec = 120 spm
        val walkingPulses = listOf(10_000L, 10_500L, 11_000L, 11_500L, 12_000L)
        assertEquals(120, StepTrackerManager.computeCadenceSpm(walkingPulses, nowMs = 12_400L))
    }

    @Test
    fun sleepWindowTracker_ignoresBriefAccidentalTapAndTracksRealWindow() {
        var fakeClockMs = 1_763_500_000_000L
        val tracker = SleepWindowTracker(
            context = appContext,
            clockProvider = { fakeClockMs },
            dateProvider = { "2026-11-19" }
        )

        // Accidental 5-minute tap -> ignored (returns null)
        tracker.startBedtimeWindow()
        assertTrue(tracker.isBedtimeWindowActive())
        fakeClockMs += 5 * 60_000L
        assertNull(tracker.endBedtimeOnWake())
        assertFalse(tracker.isBedtimeWindowActive())

        // Real 7.5 hour sleep window -> persisted and readable
        tracker.startBedtimeWindow()
        fakeClockMs += (7.5 * 3_600_000L).toLong()
        val summary = tracker.endBedtimeOnWake()
        assertNotNull(summary)
        assertEquals(7.5, summary!!.durationHours, 0.05)
        assertEquals(7.5, tracker.getTodaySummary()!!.durationHours, 0.05)
    }

    @Test
    fun googleFitRepository_returnsNullOnColdCacheAndFailsGracefullyWithoutToken() {
        val fitRepo = GoogleFitRepository(appContext)
        fitRepo.clearToken()
        assertNull(fitRepo.getCachedTodaySummary())

        val summary = runIoWithComposeLooper {
            fitRepo.syncTodayFast(userEmail = null, explicitToken = null)
        }
        assertFalse(summary.isSuccess)
        assertEquals(0L, summary.steps)
    }

    // ------------------------------------------------------------------------
    // 5. Firestore Rules & Repository End-to-End Integration + Dashboard UI Test
    // ------------------------------------------------------------------------

    @Test
    fun nourishRepository_newTelemetryFieldsPersistUnderFirestoreRules() {
        runIoWithComposeLooper { signInTestUser("mobile_telemetry_${System.nanoTime()}@test.com") }
        val todayStr = DateUtils.todayString()
        val repository = NourishRepository(firestore, auth)

        // Sync step + distance + active burn + cadence + active minutes
        runIoWithComposeLooper {
            repository.syncHealthTelemetryLog(
                dateStr = todayStr,
                steps = 4500L,
                pulse = 68,
                sleepHours = 7.4,
                activeMinutes = 34,
                distanceMeters = 3250.0,
                activeCaloriesBurned = 190,
                cadenceSpm = 114
            )
            repository.logRespiratoryRate(dateStr = todayStr, breathsPerMinute = 15)
            repository.logOutdoorSession(
                dateStr = todayStr,
                addedDistanceMeters = 1200.0,
                addedActiveMinutes = 12,
                addedActiveCalories = 75
            )
        }

        val saved = runIoWithComposeLooper {
            repository.observeDailyLog(todayStr).first {
                it != null && it.steps == 4500L && it.respiratoryRateBpm == 15
            }
        }!!

        assertEquals(4500L, saved.steps)
        assertEquals(68, saved.pulseBpm)
        assertEquals(15, saved.respiratoryRateBpm)
        assertEquals(46, saved.activeMinutes) // 34 + 12
        assertEquals(4450.0, saved.distanceMeters, 0.5) // 3250 + 1200
        assertEquals(265, saved.activeCaloriesBurned) // 190 + 75
        assertEquals(114, saved.cadenceSpm)
    }

    @Test
    fun dashboardScreen_rendersPhoneSensorVitalsWithHonestUnmeasuredStates() {
        runIoWithComposeLooper { signInTestUser("mobile_dashboard_${System.nanoTime()}@test.com") }
        val repository = NourishRepository(firestore, auth)

        val shadowApp = Shadows.shadowOf(appContext)
        shadowApp.denyPermissions(Manifest.permission.ACTIVITY_RECOGNITION)

        composeRule.setContent {
            MyApplicationTheme {
                DashboardScreen(repository = repository, onNavigate = {})
            }
        }
        composeRule.waitForIdle()

        // Verify Phone Sensor Vitals tiles render and show NO fake telemetry when unmeasured
        composeRule.onNodeWithTag("sensor_tile_gps").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensor_tile_ppg").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensor_tile_breathing").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sensor_tile_sleep").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Not scanned", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Not measured", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("No log yet", substring = true).assertIsDisplayed()

        // Tapping Sleep Window activates real Bedtime tracking cleanly
        composeRule.onNodeWithTag("sensor_tile_sleep").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sleeping...", substring = true).assertIsDisplayed()
    }

    private companion object {
        const val TEST_APP_NAME = "mobile-sensors-test-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
