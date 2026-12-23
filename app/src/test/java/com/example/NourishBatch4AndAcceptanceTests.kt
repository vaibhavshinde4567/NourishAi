package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.data.fit.HealthConnectRepository
import com.example.data.model.DailyLog
import com.example.data.model.IndianFoodCatalog
import com.example.data.model.MealItem
import com.example.data.model.MedicationItem
import com.example.data.model.MorningHealthReport
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutCatalogData
import com.example.data.repository.FoodRepository
import com.example.data.repository.HospitalLookupRepository
import com.example.data.repository.NourishRepository
import com.example.notifications.NotificationScheduler
import com.example.util.ClinicalPdfReportGenerator
import com.example.util.ClinicalReportData
import com.example.util.DateUtils
import com.example.util.ShakeDetectorEvaluator
import com.example.util.ShakeSensitivity
import com.example.util.VapiSdkConfig
import com.example.widget.WidgetSnapshot
import com.example.widget.WidgetSnapshotStore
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
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NourishBatch4AndAcceptanceTests {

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
                    .setApplicationId("com.example.batch4acceptance")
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

    private fun <T> runIoBlocking(timeoutMs: Long = 10_000L, block: suspend () -> T): T {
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
            val result = try {
                auth.signInWithEmailAndPassword("batch4_accept@test.com", "password123").await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword("batch4_accept@test.com", "password123").await()
            }
            checkNotNull(result.user?.uid) { "Test user UID was null" }
        }
    }

    @Test
    fun indianFoodCatalog_containsAtLeast100DistinctRegionalBreakfasts_andFiltersCorrectly() {
        val breakfasts = IndianFoodCatalog.indianBreakfasts
        assertTrue(
            "Expected >= 100 Indian breakfast entries, found ${breakfasts.size}",
            breakfasts.size >= 100
        )
        val distinctNames = breakfasts.map { it.name.trim().lowercase() }.toSet()
        assertEquals(
            "All Indian breakfast names must be distinct",
            breakfasts.size,
            distinctNames.size
        )

        // Verify regional spread
        val southCount = FoodRepository.searchFoods(
            query = "",
            category = "Breakfast Options",
            region = "South India"
        ).size
        val northCount = FoodRepository.searchFoods(
            query = "",
            category = "Breakfast Options",
            region = "North India"
        ).size
        assertTrue("South India breakfasts should have >= 20 entries", southCount >= 20)
        assertTrue("North India breakfasts should have >= 20 entries", northCount >= 20)

        // Verify keyword search for regional favorites
        val pesarattuMatches = FoodRepository.searchFoods(query = "Pesarattu")
        assertTrue(pesarattuMatches.any { it.name.contains("Pesarattu", ignoreCase = true) })
        val dhoklaMatches = FoodRepository.searchFoods(query = "Dhokla", region = "West India")
        assertTrue(dhoklaMatches.any { it.name.contains("Dhokla", ignoreCase = true) })
    }

    @Test
    fun hospitalLookupRepository_parsesRealOverpassAndNominatimResponsesWithoutFakeData() {
        val nominatimSample = """
            [{"lat":"19.076090","lon":"72.877426","display_name":"Mumbai, Maharashtra, India"}]
        """.trimIndent()
        val parsedCoord = HospitalLookupRepository.parseNominatimFirstCoord(nominatimSample)
        assertNotNull(parsedCoord)
        assertEquals(19.07609, parsedCoord!!.first, 0.001)
        assertEquals(72.877426, parsedCoord.second, 0.001)
        assertNull(HospitalLookupRepository.parseNominatimFirstCoord("[]"))

        val overpassSample = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 19.0790,
                  "lon": 72.8800,
                  "tags": {
                    "name": "King Edward Memorial Hospital",
                    "amenity": "hospital",
                    "phone": "+91 22 2410 7000",
                    "addr:street": "Acharya Donde Marg",
                    "addr:city": "Mumbai",
                    "opening_hours": "24/7"
                  }
                },
                {
                  "type": "way",
                  "id": 1002,
                  "center": { "lat": 19.0820, "lon": 72.8820 },
                  "tags": {
                    "amenity": "pharmacy"
                  }
                }
              ]
            }
        """.trimIndent()

        val results = HospitalLookupRepository.parseOverpassJson(overpassSample, 19.0760, 72.8774)
        // Nameless element 1002 should be excluded rather than inventing fake names
        assertEquals(1, results.size)
        val kem = results.first()
        assertEquals("King Edward Memorial Hospital", kem.name)
        assertEquals("Hospital", kem.facilityType)
        assertEquals("+91 22 2410 7000", kem.phone)
        assertEquals("24/7", kem.openingHours)
        assertNotNull(kem.distanceMeters)
        assertTrue("Expected positive distance meters", (kem.distanceMeters ?: 0.0) > 0.0)
        assertTrue(HospitalLookupRepository.parseOverpassJson("""{"elements":[]}""", 19.0, 72.0).isEmpty())
    }

    @Test
    fun clinicalPdfReportGenerator_rendersAndVerifiesValidPdfFile() {
        val data = ClinicalReportData(
            timeframeLabel = "Weekly",
            startDate = "2026-11-14",
            endDate = "2026-11-20",
            profile = UserProfile(
                displayName = "Ananya Rao",
                primaryGoal = "Glycemic stability",
                dailyCalorieTarget = 1900L,
                dailyWaterTargetMl = 2500L
            ),
            dailyLogs = listOf(
                DailyLog(
                    date = "2026-11-20",
                    waterMl = 2000L,
                    steps = 8420L,
                    pulseBpm = 72,
                    sleepHours = 7.2,
                    respiratoryRateBpm = 15,
                    activeCaloriesBurned = 310
                )
            ),
            meals = listOf(
                MealItem(
                    date = "2026-11-20",
                    mealType = "Breakfast",
                    name = "Pesarattu & Ginger Chutney",
                    calories = 340L,
                    proteinGrams = 16L,
                    carbsGrams = 42L,
                    fatGrams = 9L
                )
            ),
            medications = listOf(
                MedicationItem(name = "Metformin", dosage = "500 mg", schedule = "08:00 AM", purpose = "Glycemic control")
            ),
            morningReports = listOf(
                MorningHealthReport(date = "2026-11-20", fastingBloodSugar = 104.0, systolicBp = 118, diastolicBp = 76)
            )
        )

        val result = ClinicalPdfReportGenerator.generateAndSaveReport(
            context = appContext,
            reportData = data,
            saveToDownloads = false
        )
        assertTrue("PDF generation should succeed: ${result.errorMessage}", result.success)
        assertTrue("PDF header %PDF- must be valid", result.isValidPdfHeader)
        assertNotNull(result.file)
        assertTrue(result.file!!.exists())
        assertTrue("PDF file must be non-trivial (>200 bytes)", result.byteCount > 200L)
        result.file?.delete()
    }

    @Test
    fun emergencyShakeDetector_rejectsSingleBumpAndEnforces30sCooldown() {
        val evaluator = ShakeDetectorEvaluator()

        // Single drop/bump isolated peak -> must NOT trigger SOS
        assertFalse(evaluator.evaluateSample(24f, 0f, 0f, nowMs = 1_000L, sensitivity = ShakeSensitivity.MEDIUM))
        // Calm idle samples -> should not trigger
        assertFalse(evaluator.evaluateSample(0f, 0f, 9.81f, nowMs = 3_000L, sensitivity = ShakeSensitivity.MEDIUM))

        // Sustained deliberate multi-peak shake -> MUST trigger on 3rd peak within window (MEDIUM = 3 peaks)
        assertFalse(evaluator.evaluateSample(24f, 0f, 0f, nowMs = 5_000L, sensitivity = ShakeSensitivity.MEDIUM))
        assertFalse(evaluator.evaluateSample(24f, 0f, 0f, nowMs = 5_220L, sensitivity = ShakeSensitivity.MEDIUM))
        assertTrue(
            "Deliberate multi-peak shake must trigger SOS confirmation",
            evaluator.evaluateSample(24f, 0f, 0f, nowMs = 5_440L, sensitivity = ShakeSensitivity.MEDIUM)
        )

        // Immediate repeat shake within 30s cooldown -> MUST be suppressed
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 15_000L, sensitivity = ShakeSensitivity.MEDIUM))
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 15_220L, sensitivity = ShakeSensitivity.MEDIUM))
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 15_440L, sensitivity = ShakeSensitivity.MEDIUM))
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 15_660L, sensitivity = ShakeSensitivity.MEDIUM))

        // Shake after 30s cooldown elapsed -> triggers again
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 40_000L, sensitivity = ShakeSensitivity.MEDIUM))
        assertFalse(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 40_220L, sensitivity = ShakeSensitivity.MEDIUM))
        assertTrue(evaluator.evaluateSample(25f, 0f, 0f, nowMs = 40_440L, sensitivity = ShakeSensitivity.MEDIUM))
    }

    @Test
    fun notificationScheduler_quietHoursAndTimezoneDelayCalculationsWorkAccurately() {
        // Overnight quiet window 22:00 -> 07:00
        assertTrue(NotificationScheduler.isWithinQuietHours(22, 22, 7))
        assertTrue(NotificationScheduler.isWithinQuietHours(1, 22, 7))
        assertTrue(NotificationScheduler.isWithinQuietHours(6, 22, 7))
        assertFalse(NotificationScheduler.isWithinQuietHours(7, 22, 7))
        assertFalse(NotificationScheduler.isWithinQuietHours(14, 22, 7))

        // Quiet Off (0 -> 0)
        assertFalse(NotificationScheduler.isWithinQuietHours(23, 0, 0))

        // Timezone delay always positive and <= 24h
        val delayMs = NotificationScheduler.computeNextDelayMillis(
            targetHour = 9,
            targetMinute = 30,
            nowMillis = System.currentTimeMillis(),
            zoneId = ZoneId.of("Asia/Kolkata")
        )
        assertTrue("Delay must be at least 60s and <= 24h", delayMs in 60_000L..86_400_000L)
    }

    @Test
    fun widgetSnapshotStore_enforcesPrivacyRedactionAndSignOutCleanup() {
        val original = WidgetSnapshot(
            uid = "user_abc",
            steps = 7400L,
            stepGoal = 8000L,
            activeMinutes = 42,
            caloriesConsumed = 1520L,
            calorieGoal = 2000L,
            mealsLoggedCount = 3,
            sleepHours = 7.4,
            sleepProvenance = "IMPORTED",
            waterMl = 1800L,
            waterGoalMl = 2500L,
            plannedWorkoutTitle = "Surya Namaskar",
            plannedWorkoutMinutes = 20,
            privacyMode = false
        )
        WidgetSnapshotStore.save(appContext, original)
        assertEquals(7400L, WidgetSnapshotStore.load(appContext).forDisplay().steps)

        WidgetSnapshotStore.setPrivacyMode(appContext, true)
        val redacted = WidgetSnapshotStore.load(appContext).forDisplay()
        assertTrue(redacted.privacyMode)
        assertEquals(0L, redacted.steps)
        assertEquals(0L, redacted.caloriesConsumed)
        assertEquals(0.0, redacted.sleepHours, 0.001)
        assertEquals("PRIVATE", redacted.sleepProvenance)

        WidgetSnapshotStore.clearForSignOut(appContext)
        val signedOut = WidgetSnapshotStore.load(appContext)
        assertEquals("", signedOut.uid)
        assertEquals(0L, signedOut.steps)
        assertTrue("Privacy preference persists across sign-out", signedOut.privacyMode)
    }

    @Test
    fun pastDateImmutability_repositoryEnforcesSecurityExceptionOnPreviousDates() {
        runIoBlocking { signInTestUser() }
        val repo = NourishRepository(firestore, auth)
        val pastDate = "2020-01-01"
        val today = DateUtils.todayString()

        assertTrue(DateUtils.isEditableDate(today))
        assertFalse(DateUtils.isEditableDate(pastDate))

        var threwOnMeal = false
        try {
            runIoBlocking {
                repo.addMeal(MealItem(date = pastDate, name = "Backdated Meal", calories = 300L))
            }
        } catch (e: IllegalStateException) {
            threwOnMeal = e.message?.contains("finalized", ignoreCase = true) == true
        }
        assertTrue("Adding a meal on a finalized past date must fail cleanly", threwOnMeal)

        var threwOnWater = false
        try {
            runIoBlocking {
                repo.addWaterIntake(dateStr = pastDate, deltaMl = 500L)
            }
        } catch (e: IllegalStateException) {
            threwOnWater = e.message?.contains("finalized", ignoreCase = true) == true
        }
        assertTrue("Updating water on a finalized past date must fail cleanly", threwOnWater)
    }

    @Test
    fun workoutCatalog_meetsPart9Contracts() {
        assertTrue("Expected >= 18 exercises in catalog", WorkoutCatalogData.exercises.size >= 18)
        assertTrue("Expected >= 10 yoga poses with Sanskrit/alignment details", WorkoutCatalogData.yogaPoses.size >= 10)
        assertTrue(WorkoutCatalogData.yogaSequences.size >= 3)
        WorkoutCatalogData.yogaPoses.forEach { pose ->
            assertTrue(pose.sanskritName.isNotBlank())
            assertTrue(pose.englishName.isNotBlank())
            assertTrue(pose.alignmentCue.isNotBlank())
            assertTrue(pose.breathingCue.isNotBlank())
            assertTrue(pose.beginnerModification.isNotBlank())
            assertTrue(pose.precautions.isNotBlank())
        }
    }

    @Test
    fun vapiSdkConfig_resolvesBuildConfigSecretAndRejectsPlaceholders() {
        // BuildConfig.VAPI_API_KEY must be generated by Secrets Gradle Plugin from .env.example / .env
        val buildTimeKey: String = BuildConfig.VAPI_API_KEY
        assertNotNull(buildTimeKey)

        // Blank, null literal, and .env.example default placeholder must all resolve to null
        assertNull(VapiSdkConfig.resolvePublicApiKey(""))
        assertNull(VapiSdkConfig.resolvePublicApiKey("   "))
        assertNull(VapiSdkConfig.resolvePublicApiKey("null"))
        assertNull(VapiSdkConfig.resolvePublicApiKey(VapiSdkConfig.PLACEHOLDER_VALUE))
        assertFalse(VapiSdkConfig.isConfigured(VapiSdkConfig.PLACEHOLDER_VALUE))

        // Real AI Studio Secrets value resolves cleanly without modification
        val sampleSecret = "vapi-secret-from-env-test"
        assertEquals(sampleSecret, VapiSdkConfig.resolvePublicApiKey("  $sampleSecret  "))
        assertTrue(VapiSdkConfig.isConfigured(sampleSecret))
    }

    private companion object {
        const val TEST_APP_NAME = "batch4-acceptance-app"
        const val EMULATOR_HOST = "127.0.0.1"
        const val FIRESTORE_PORT = 8085
        const val AUTH_PORT = 9099
        const val PROJECT_ID = "demo-no-project"
    }
}
