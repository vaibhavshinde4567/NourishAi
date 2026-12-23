package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.MealItem
import com.example.data.model.MedicationItem
import com.example.data.model.MorningHealthReport
import com.example.data.model.ScannedPlate
import com.example.data.model.UserProfile
import com.example.util.DateUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NourishRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun addMealLog_and_observeMealLogs_authenticatedOwner_succeeds() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = NourishRepository(firestore, auth)

        val todayStr = DateUtils.todayString()
        val meal = MealItem(
            userId = uid,
            mealType = "Breakfast",
            name = "Ragi Millet Dosa with Chutney",
            calories = 310,
            proteinGrams = 11,
            carbsGrams = 46,
            fatGrams = 8,
            date = todayStr,
            notes = "High fiber and rich in calcium"
        )

        val mealId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addMealLog(meal)
        }
        assertTrue(mealId.isNotBlank())

        val meals = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeMealLogs(todayStr).first { list ->
                list.any { it.name == "Ragi Millet Dosa with Chutney" }
            }
        }
        assertNotNull(meals)
        assertEquals("Breakfast", meals.first().mealType)
    }

    @Test
    fun addScannedPlate_and_observeScannedPlates_authenticatedOwner_succeeds() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repository = NourishRepository(firestore, auth)

        val plate = ScannedPlate(
            userId = uid,
            foodName = "Grilled Salmon Quinoa Bowl",
            estimatedCalories = 520,
            proteinGrams = 38,
            carbsGrams = 42,
            fatGrams = 18,
            date = DateUtils.todayString(),
            analysisNotes = "Omega-3 rich lean protein with complex carbs",
            healthScore = 95,
            mealType = "Lunch"
        )

        val scanId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addScannedPlate(plate)
        }
        assertTrue(scanId.isNotBlank())

        val plates = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeScannedPlates().first { list ->
                list.any { it.foodName == "Grilled Salmon Quinoa Bowl" }
            }
        }
        assertNotNull(plates)
        assertEquals(95, plates.first().healthScore)
    }

    @Test
    fun addChatMessage_and_observeChatMessages_authenticatedOwner_succeeds() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = NourishRepository(firestore, auth)

        val msgId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addChatMessage(role = "user", content = "What are the benefits of chia seeds?")
        }
        assertTrue(msgId.isNotBlank())

        val messages = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeChatMessages().first { list ->
                list.any { it.content == "What are the benefits of chia seeds?" }
            }
        }
        assertNotNull(messages)
        val saved = messages.first { it.id == msgId }
        assertEquals("user", saved.role)
    }

    @Test
    fun addChatMessage_withGroundingSources_and_observeChatMessages_succeeds() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repository = NourishRepository(firestore, auth)

        val sources = listOf(
            mapOf(
                "title" to "Harvard Health: Glycemic Index",
                "uri" to "https://www.health.harvard.edu/diseases-and-conditions/glycemic-index",
                "domain" to "health.harvard.edu",
                "isYoutube" to "false"
            ),
            mapOf(
                "title" to "Blood Sugar Control Video",
                "uri" to "https://www.youtube.com/watch?v=test123",
                "domain" to "youtube.com",
                "isYoutube" to "true"
            )
        )

        val msgId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addChatMessage(
                role = "model",
                content = "Pair oats with chia seeds for steady glucose.",
                sources = sources
            )
        }
        assertTrue(msgId.isNotBlank())

        val messages = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeChatMessages().first { list ->
                list.any { it.id == msgId }
            }
        }
        val saved = messages.first { it.id == msgId }
        assertEquals(2, saved.sources.size)
        assertEquals("youtube.com", saved.sources[1]["domain"])
    }

    @Test
    fun chatHistory_crossUserAndUnauthenticated_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = NourishRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addChatMessage(role = "user", content = "Private clinical note")
        }

        // Cross-user read attempt by Bob
        signInTestUser(BOB_EMAIL)
        val bobError = try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid).collection("chat_history").get().await()
            }
            null
        } catch (e: Exception) {
            e.unwrapFirestoreException()
        }
        assertNotNull("Bob must be blocked from Alice's chat_history", bobError)
        assertEquals(
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED,
            bobError!!.code
        )

        // Unauthenticated read attempt
        auth.signOut()
        val unauthError = try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid).collection("chat_history").get().await()
            }
            null
        } catch (e: Exception) {
            e.unwrapFirestoreException()
        }
        assertNotNull("Unauthenticated user must be blocked from chat_history", unauthError)
        assertEquals(
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED,
            unauthError!!.code
        )
    }

    @Test
    fun waterIntake_addAndSetExact_persistsAcrossCallsAndEnforcesSecurityBounds() = runBlocking {
        val aliceUid = signInTestUser("alice_water_${System.nanoTime()}@test.com")
        val aliceRepo = NourishRepository(firestore, auth)
        val dateStr = DateUtils.todayString()

        // Add first 250ml glass without passing cached DailyLog
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addWaterIntake(dateStr = dateStr, deltaMl = 250L, currentLog = null)
        }
        // Add second 250ml glass reading existing Firestore document automatically
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addWaterIntake(dateStr = dateStr, deltaMl = 250L, currentLog = null)
        }
        val accumulated = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDailyLog(dateStr).first { it?.waterMl == 500L }
        }
        assertEquals(500L, accumulated?.waterMl)

        // Exact update clamps within rules range 0..20000
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.setExactWaterIntake(dateStr = dateStr, exactMl = 25000L, currentLog = accumulated)
        }
        val clamped = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDailyLog(dateStr).first { it?.waterMl == 20000L }
        }
        assertEquals(20000L, clamped?.waterMl)

        // Cross-user read attempt by Bob must fail with PERMISSION_DENIED
        signInTestUser(BOB_EMAIL)
        val bobError = try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("daily_logs").document(dateStr)
                    .get().await()
            }
            null
        } catch (e: Exception) {
            e.unwrapFirestoreException()
        }
        assertNotNull("Bob must be blocked from Alice's daily_logs", bobError)
        assertEquals(
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED,
            bobError!!.code
        )
    }

    @Test
    fun userProfile_ensureExistsAndUpdate_preservesCreatedAtAndFields() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = NourishRepository(firestore, auth)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            firestore.collection("users").document(aliceUid).delete().await()
        }

        val initial = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.ensureUserProfileExists()
        }
        assertNotNull(initial)

        val loaded1 = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeUserProfile().first { it != null && it.userId == aliceUid }
        }!!
        val originalCreatedAt = loaded1.createdAt
        assertNotNull("createdAt timestamp must be set by server", originalCreatedAt)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveUserProfile(
                UserProfile(
                    userId = aliceUid,
                    displayName = "Alice Tester",
                    primaryGoal = "Support strength and activity",
                    dietaryPreference = "Vegan",
                    age = 29,
                    heightCm = 168.0,
                    weightKg = 62.0,
                    dailyCalorieTarget = 2200L,
                    dailyWaterTargetMl = 3000L
                )
            )
        }

        val updated = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeUserProfile().first { it?.primaryGoal == "Support strength and activity" }
        }!!
        assertEquals("Vegan", updated.dietaryPreference)
        assertEquals(2200L, updated.dailyCalorieTarget)
        assertEquals(3000L, updated.dailyWaterTargetMl)
        assertEquals("createdAt must be preserved across updates", originalCreatedAt, updated.createdAt)
    }

    @Test
    fun syncHealthTelemetryLog_mergesFields_preservesWaterAndCreatedAt_andClampsBounds() = runBlocking {
        signInTestUser("alice_sync_${System.nanoTime()}@test.com")
        val aliceRepo = NourishRepository(firestore, auth)
        val dateStr = DateUtils.todayString()

        // First log water
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addWaterIntake(dateStr = dateStr, deltaMl = 500L, currentLog = null)
        }
        val afterWater = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDailyLog(dateStr).first { it?.waterMl == 500L }
        }!!
        val originalCreatedAt = afterWater.createdAt
        assertNotNull(originalCreatedAt)

        // Sync steps + pulse + sleep WITHOUT passing cached currentLog -> repo must merge existing water & createdAt
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.syncHealthTelemetryLog(
                dateStr = dateStr,
                steps = 6420L,
                pulse = 71,
                sleepHours = 7.8,
                currentLog = null
            )
        }
        val merged = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDailyLog(dateStr).first { it?.steps == 6420L }
        }!!
        assertEquals(500L, merged.waterMl)
        assertEquals(6420L, merged.steps)
        assertEquals(71, merged.pulseBpm)
        assertEquals(7.8, merged.sleepHours, 0.01)
        assertEquals(originalCreatedAt, merged.createdAt)

        // Out-of-bounds steps must clamp to 100_000 per firestore.rules
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.setSteps(dateStr = dateStr, steps = 250_000L, currentLog = merged)
        }
        val clamped = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDailyLog(dateStr).first { it?.steps == 100_000L }
        }!!
        assertEquals(100_000L, clamped.steps)
    }

    @Test
    fun medicationAndMorningReport_crud_and_crossUserIsolation_succeeds() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = NourishRepository(firestore, auth)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveMedication(
                MedicationItem(
                    name = "Metformin HCl",
                    dosage = "500mg",
                    schedule = "Morning",
                    purpose = "Glycemic control",
                    instructions = "With breakfast",
                    isActive = true
                )
            )
        }
        val meds = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeMedications().first { list -> list.any { it.name == "Metformin HCl" } }
        }
        val savedMed = meds.first { it.name == "Metformin HCl" }
        assertTrue(savedMed.isActive)

        val reportDate = DateUtils.todayString()
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveMorningReport(
                MorningHealthReport(
                    date = reportDate,
                    fastingBloodSugar = 96.0,
                    systolicBp = 118,
                    diastolicBp = 76,
                    pulseBpm = 66,
                    sleepQuality = "Restful"
                )
            )
        }
        val savedReport = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeMorningReport(reportDate).first { it?.sleepQuality == "Restful" }
        }!!
        assertEquals(96.0, savedReport.fastingBloodSugar!!, 0.01)
        assertEquals(118, savedReport.systolicBp)

        // Clean up medication
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.deleteMedication(savedMed.id)
        }

        // Cross-user isolation on medications
        signInTestUser(BOB_EMAIL)
        val bobError = try {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users").document(aliceUid)
                    .collection("medications").get().await()
            }
            null
        } catch (e: Exception) {
            e.unwrapFirestoreException()
        }
        assertNotNull(bobError)
        assertEquals(
            com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED,
            bobError!!.code
        )
    }

    private companion object {
        const val ALICE_EMAIL = "alice_nourish@test.com"
        const val BOB_EMAIL = "bob_nourish@test.com"
        const val DEFAULT_TIMEOUT_MS = 6000L
        const val FLOW_TIMEOUT_MS = 6000L
    }
}

