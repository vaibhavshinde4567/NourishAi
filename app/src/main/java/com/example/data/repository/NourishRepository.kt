package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.DailyLog
import com.example.data.model.MealItem
import com.example.data.model.MealPlan
import com.example.data.model.MedicationItem
import com.example.data.model.MorningHealthReport
import com.example.data.model.ScannedPlate
import com.example.data.model.TelemetryAuditEntry
import com.example.data.model.TrustedContact
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.util.DateUtils
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

private const val TAG = "NourishRepository"

class NourishRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val dailyLogMutex = Mutex()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Nourish data.")
    }

    private fun normalizeDateStr(dateStr: String): String {
        val trimmed = dateStr.trim()
        return if (DateUtils.isValidIsoDate(trimmed)) trimmed else DateUtils.todayString()
    }

    private fun requireEditableDate(dateStr: String): String {
        val safeDate = normalizeDateStr(dateStr)
        if (DateUtils.isPastDate(safeDate)) {
            throw IllegalStateException("Historical records for $safeDate are finalized and read-only.")
        }
        return safeDate
    }

    private suspend fun fetchExistingCreatedAt(
        docRef: com.google.firebase.firestore.DocumentReference
    ): Timestamp? {
        return try {
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get().await()
            }
            if (snap.exists()) snap.getTimestamp("createdAt") else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read existing createdAt for ${docRef.path}: ${e.message}")
            null
        }
    }

    // ---------------- User Profile ----------------

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)
        docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(UserProfile::class.java) else null
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, path)
                emit(null)
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeUserProfile stopped: ${e.message}")
        emit(null)
    }

    suspend fun ensureUserProfileExists(): UserProfile? {
        val user = auth.currentUser ?: return null
        val uid = user.uid
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)
        return try {
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                snapshot.toObject(UserProfile::class.java)
            } else {
                val defaultProfile = UserProfile(
                    userId = uid,
                    displayName = user.displayName.orEmpty().take(100),
                    email = user.email.orEmpty().take(150),
                    primaryGoal = "Feel healthier day to day",
                    dietaryPreference = "Balanced",
                    dailyCalorieTarget = 2000L,
                    dailyWaterTargetMl = 2500L
                )
                saveUserProfile(defaultProfile)
                defaultProfile
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            null
        }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        val uid = requireUserId()
        val path = "users/$uid"
        val docRef = db.collection("users").document(uid)
        try {
            val existingCreatedAt = profile.createdAt ?: fetchExistingCreatedAt(docRef)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "displayName" to (profile.displayName.ifBlank { auth.currentUser?.displayName.orEmpty() }).take(100),
                "email" to (auth.currentUser?.email ?: profile.email).take(150),
                "primaryGoal" to profile.primaryGoal.ifBlank { "Feel healthier day to day" }.take(100),
                "dietaryPreference" to profile.dietaryPreference.ifBlank { "Balanced" }.take(100),
                "dietaryPreferences" to profile.dietaryPreferences.take(500),
                "healthConditions" to profile.healthConditions.take(500),
                "age" to profile.age.coerceIn(1, 130),
                "gender" to profile.gender.take(50),
                "heightCm" to profile.heightCm.coerceIn(30.0, 300.0),
                "weightKg" to profile.weightKg.coerceIn(10.0, 500.0),
                "allergies" to profile.allergies.take(300),
                "dailyCalorieTarget" to profile.dailyCalorieTarget.coerceIn(500L, 10000L),
                "dailyWaterTargetMl" to profile.dailyWaterTargetMl.coerceIn(0L, 10000L),
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    // ---------------- Meal Items (Food Diary - meal_logs) ----------------

    fun observeMealLogs(dateStr: String): Flow<List<MealItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/meal_logs"
        val safeDate = normalizeDateStr(dateStr)
        db.collection("users").document(uid).collection("meal_logs")
            .whereEqualTo("date", safeDate)
            .snapshots()
            .map { snapshot -> snapshot.toObjects(MealItem::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeMealLogs stopped: ${e.message}")
        emit(emptyList())
    }

    fun observeMeals(dateStr: String): Flow<List<MealItem>> = observeMealLogs(dateStr)

    fun observeRecentMeals(limit: Long = 30): Flow<List<MealItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/meal_logs"
        db.collection("users").document(uid).collection("meal_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 200L))
            .snapshots()
            .map { snapshot -> snapshot.toObjects(MealItem::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeRecentMeals stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun addMealLog(meal: MealItem): String {
        val uid = requireUserId()
        val safeDate = requireEditableDate(meal.date)
        val path = "users/$uid/meal_logs"
        val docRef = db.collection("users").document(uid).collection("meal_logs").document()
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "mealType" to meal.mealType.ifBlank { "Snack" }.take(50),
            "name" to meal.name.ifBlank { "Logged Meal" }.take(150),
            "calories" to meal.calories.coerceIn(0L, 5000L),
            "proteinGrams" to meal.proteinGrams.coerceIn(0L, 500L),
            "carbsGrams" to meal.carbsGrams.coerceIn(0L, 1000L),
            "fatGrams" to meal.fatGrams.coerceIn(0L, 500L),
            "date" to safeDate,
            "notes" to meal.notes.take(1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun addMeal(meal: MealItem): String = addMealLog(meal)

    suspend fun deleteMealLog(mealId: String) {
        if (mealId.isBlank()) return
        val uid = requireUserId()
        val path = "users/$uid/meal_logs/$mealId"
        val docRef = db.collection("users").document(uid).collection("meal_logs").document(mealId)
        try {
            val snap = docRef.get().await()
            val docDate = snap.getString("date")
            if (!docDate.isNullOrBlank() && DateUtils.isPastDate(docDate)) {
                throw IllegalStateException("Cannot delete meal from finalized past date ($docDate).")
            }
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteMeal(mealId: String) = deleteMealLog(mealId)

    // ---------------- Scanned Plates (Plate Scanner History) ----------------

    fun observeScannedPlates(limit: Long = 50): Flow<List<ScannedPlate>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/scanned_plates"
        db.collection("users").document(uid).collection("scanned_plates")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 200L))
            .snapshots()
            .map { snapshot -> snapshot.toObjects(ScannedPlate::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeScannedPlates stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun addScannedPlate(plate: ScannedPlate): String {
        val uid = requireUserId()
        val safeDate = requireEditableDate(plate.date)
        val path = "users/$uid/scanned_plates"
        val docRef = db.collection("users").document(uid).collection("scanned_plates").document()
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "foodName" to plate.foodName.ifBlank { "Scanned Plate" }.take(200),
            "estimatedCalories" to plate.estimatedCalories.coerceIn(0L, 5000L),
            "proteinGrams" to plate.proteinGrams.coerceIn(0L, 500L),
            "carbsGrams" to plate.carbsGrams.coerceIn(0L, 1000L),
            "fatGrams" to plate.fatGrams.coerceIn(0L, 500L),
            "date" to safeDate,
            "healthScore" to plate.healthScore.coerceIn(0L, 100L),
            "mealType" to plate.mealType.ifBlank { "Lunch" }.take(50),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (plate.analysisNotes.isNotBlank()) {
            payload["analysisNotes"] = plate.analysisNotes.take(2000)
        }

        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun deleteScannedPlate(scanId: String) {
        if (scanId.isBlank()) return
        val uid = requireUserId()
        val path = "users/$uid/scanned_plates/$scanId"
        val docRef = db.collection("users").document(uid).collection("scanned_plates").document(scanId)
        try {
            val snap = docRef.get().await()
            val docDate = snap.getString("date")
            if (!docDate.isNullOrBlank() && DateUtils.isPastDate(docDate)) {
                throw IllegalStateException("Cannot delete scanned plate from finalized past date ($docDate).")
            }
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    // ---------------- Daily Logs (Hydration, Steps, Sleep, Vitals, Mood) ----------------

    fun observeDailyLog(dateStr: String): Flow<DailyLog?> = flow {
        val uid = requireUserId()
        val safeDate = normalizeDateStr(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(DailyLog::class.java) else null
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, path)
                emit(null)
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeDailyLog stopped: ${e.message}")
        emit(null)
    }

    fun observeRecentDailyLogs(limit: Long = 30): Flow<List<DailyLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/daily_logs"
        db.collection("users").document(uid).collection("daily_logs")
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 90L))
            .snapshots()
            .map { snapshot -> snapshot.toObjects(DailyLog::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeRecentDailyLogs stopped: ${e.message}")
        emit(emptyList())
    }

    private suspend fun resolveDailyLog(
        docRef: com.google.firebase.firestore.DocumentReference,
        currentLog: DailyLog?
    ): DailyLog? {
        if (currentLog != null && currentLog.createdAt != null) return currentLog
        return try {
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get().await()
            }
            if (snap.exists()) snap.toObject(DailyLog::class.java) ?: currentLog else currentLog
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed resolving daily log ${docRef.path}: ${e.message}")
            currentLog
        }
    }

    private fun buildDailyLogPayload(
        uid: String,
        safeDate: String,
        waterMl: Long,
        steps: Long,
        activeMinutes: Int = 0,
        distanceMeters: Double = 0.0,
        activeCaloriesBurned: Int = 0,
        cadenceSpm: Int = 0,
        sleepHours: Double,
        mood: String,
        bloodSugarMgDl: Double?,
        systolicBp: Int?,
        diastolicBp: Int?,
        pulseBpm: Int?,
        respiratoryRateBpm: Int? = null,
        existingCreatedAt: Timestamp?
    ): HashMap<String, Any> {
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "date" to safeDate,
            "waterMl" to waterMl.coerceIn(0L, 20000L),
            "steps" to steps.coerceIn(0L, 100000L),
            "activeMinutes" to activeMinutes.coerceIn(0, 1440),
            "distanceMeters" to distanceMeters.coerceIn(0.0, 200000.0),
            "activeCaloriesBurned" to activeCaloriesBurned.coerceIn(0, 15000),
            "cadenceSpm" to cadenceSpm.coerceIn(0, 300),
            "sleepHours" to sleepHours.coerceIn(0.0, 24.0),
            "mood" to mood.take(50),
            "updatedAt" to FieldValue.serverTimestamp(),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
        )
        bloodSugarMgDl?.takeIf { it in 0.0..1000.0 }?.let { payload["bloodSugarMgDl"] = it }
        systolicBp?.takeIf { it in 40..300 }?.let { payload["systolicBp"] = it }
        diastolicBp?.takeIf { it in 30..200 }?.let { payload["diastolicBp"] = it }
        pulseBpm?.takeIf { it in 30..250 }?.let { payload["pulseBpm"] = it }
        respiratoryRateBpm?.takeIf { it in 4..60 }?.let { payload["respiratoryRateBpm"] = it }
        return payload
    }

    suspend fun addWaterIntake(dateStr: String, deltaMl: Long, currentLog: DailyLog? = null) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val newWater = ((resolvedLog?.waterMl ?: 0L) + deltaMl).coerceIn(0L, 20000L)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = newWater,
                steps = resolvedLog?.steps ?: 0L,
                activeMinutes = resolvedLog?.activeMinutes ?: 0,
                distanceMeters = resolvedLog?.distanceMeters ?: 0.0,
                activeCaloriesBurned = resolvedLog?.activeCaloriesBurned ?: 0,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Balanced",
                bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                systolicBp = resolvedLog?.systolicBp,
                diastolicBp = resolvedLog?.diastolicBp,
                pulseBpm = resolvedLog?.pulseBpm,
                respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun setExactWaterIntake(dateStr: String, exactMl: Long, currentLog: DailyLog? = null) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = exactMl.coerceIn(0L, 20000L),
                steps = resolvedLog?.steps ?: 0L,
                activeMinutes = resolvedLog?.activeMinutes ?: 0,
                distanceMeters = resolvedLog?.distanceMeters ?: 0.0,
                activeCaloriesBurned = resolvedLog?.activeCaloriesBurned ?: 0,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Balanced",
                bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                systolicBp = resolvedLog?.systolicBp,
                diastolicBp = resolvedLog?.diastolicBp,
                pulseBpm = resolvedLog?.pulseBpm,
                respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun logBiomarkers(
        dateStr: String,
        bloodSugar: Double?,
        systolic: Int?,
        diastolic: Int?,
        pulse: Int?,
        currentLog: DailyLog? = null
    ) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = resolvedLog?.waterMl ?: 0L,
                steps = resolvedLog?.steps ?: 0L,
                activeMinutes = resolvedLog?.activeMinutes ?: 0,
                distanceMeters = resolvedLog?.distanceMeters ?: 0.0,
                activeCaloriesBurned = resolvedLog?.activeCaloriesBurned ?: 0,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Balanced",
                bloodSugarMgDl = bloodSugar ?: resolvedLog?.bloodSugarMgDl,
                systolicBp = systolic ?: resolvedLog?.systolicBp,
                diastolicBp = diastolic ?: resolvedLog?.diastolicBp,
                pulseBpm = pulse ?: resolvedLog?.pulseBpm,
                respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun logRespiratoryRate(
        dateStr: String,
        breathsPerMinute: Int,
        currentLog: DailyLog? = null
    ) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = resolvedLog?.waterMl ?: 0L,
                steps = resolvedLog?.steps ?: 0L,
                activeMinutes = resolvedLog?.activeMinutes ?: 0,
                distanceMeters = resolvedLog?.distanceMeters ?: 0.0,
                activeCaloriesBurned = resolvedLog?.activeCaloriesBurned ?: 0,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Balanced",
                bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                systolicBp = resolvedLog?.systolicBp,
                diastolicBp = resolvedLog?.diastolicBp,
                pulseBpm = resolvedLog?.pulseBpm,
                respiratoryRateBpm = breathsPerMinute.coerceIn(4, 60),
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun logOutdoorSession(
        dateStr: String,
        addedDistanceMeters: Double,
        addedActiveMinutes: Int,
        addedActiveCalories: Int,
        currentLog: DailyLog? = null
    ) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val totalDist = ((resolvedLog?.distanceMeters ?: 0.0) + addedDistanceMeters.coerceAtLeast(0.0)).coerceIn(0.0, 200000.0)
            val totalMin = ((resolvedLog?.activeMinutes ?: 0) + addedActiveMinutes.coerceAtLeast(0)).coerceIn(0, 1440)
            val totalKcal = ((resolvedLog?.activeCaloriesBurned ?: 0) + addedActiveCalories.coerceAtLeast(0)).coerceIn(0, 15000)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = resolvedLog?.waterMl ?: 0L,
                steps = resolvedLog?.steps ?: 0L,
                activeMinutes = totalMin,
                distanceMeters = totalDist,
                activeCaloriesBurned = totalKcal,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Balanced",
                bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                systolicBp = resolvedLog?.systolicBp,
                diastolicBp = resolvedLog?.diastolicBp,
                pulseBpm = resolvedLog?.pulseBpm,
                respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun setSteps(dateStr: String, steps: Long, currentLog: DailyLog? = null) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(dateStr)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, currentLog)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = resolvedLog?.waterMl ?: 0L,
                steps = steps.coerceIn(0L, 100000L),
                activeMinutes = resolvedLog?.activeMinutes ?: 0,
                distanceMeters = resolvedLog?.distanceMeters ?: 0.0,
                activeCaloriesBurned = resolvedLog?.activeCaloriesBurned ?: 0,
                cadenceSpm = resolvedLog?.cadenceSpm ?: 0,
                sleepHours = resolvedLog?.sleepHours ?: 0.0,
                mood = resolvedLog?.mood ?: "Good",
                bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                systolicBp = resolvedLog?.systolicBp,
                diastolicBp = resolvedLog?.diastolicBp,
                pulseBpm = resolvedLog?.pulseBpm,
                respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                existingCreatedAt = resolvedLog?.createdAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    /**
     * Append-only audit entry for late-arriving external records on finalized past days
     * so historical `daily_logs/{dateStr}` remain immutable (Part 13.2).
     */
    suspend fun appendTelemetryAudit(
        dateStr: String,
        source: String,
        steps: Long = 0L,
        pulseBpm: Int? = null,
        sleepHours: Double? = null,
        distanceMeters: Double = 0.0,
        note: String = ""
    ) {
        val uid = requireUserId()
        val safeDate = normalizeDateStr(dateStr)
        val path = "users/$uid/telemetry_audit"
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "date" to safeDate,
            "source" to source.ifBlank { "HEALTH_CONNECT" }.take(60),
            "steps" to steps.coerceIn(0L, 100000L),
            "distanceMeters" to distanceMeters.coerceIn(0.0, 200000.0),
            "note" to note.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        )
        pulseBpm?.takeIf { it in 30..250 }?.let { payload["pulseBpm"] = it }
        sleepHours?.takeIf { it in 0.0..24.0 }?.let { payload["sleepHours"] = it }
        try {
            db.collection("users").document(uid).collection("telemetry_audit").document()
                .set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun syncHealthTelemetryLog(
        dateStr: String,
        steps: Long,
        pulse: Int?,
        sleepHours: Double? = null,
        activeMinutes: Int? = null,
        distanceMeters: Double? = null,
        activeCaloriesBurned: Int? = null,
        cadenceSpm: Int? = null,
        currentLog: DailyLog? = null
    ) {
        val uid = requireUserId()
        val safeDate = normalizeDateStr(dateStr)
        if (DateUtils.isPastDate(safeDate)) {
            appendTelemetryAudit(
                dateStr = safeDate,
                source = "HEALTH_CONNECT_LATE_SYNC",
                steps = steps,
                pulseBpm = pulse,
                sleepHours = sleepHours,
                distanceMeters = distanceMeters ?: 0.0,
                note = "Late external sync recorded in audit trail; historical daily_log preserved read-only."
            )
            return
        }
        dailyLogMutex.withLock {
            val path = "users/$uid/daily_logs/$safeDate"
            val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
            try {
                val resolvedLog = resolveDailyLog(docRef, currentLog)
                val mergedSteps = maxOf(
                    steps.coerceIn(0L, 100000L),
                    (resolvedLog?.steps ?: 0L).coerceIn(0L, 100000L)
                )
                val mergedActiveMinutes = maxOf(
                    (activeMinutes ?: 0).coerceIn(0, 1440),
                    (resolvedLog?.activeMinutes ?: 0).coerceIn(0, 1440)
                )
                val mergedDistance = maxOf(
                    (distanceMeters ?: 0.0).coerceIn(0.0, 200000.0),
                    (resolvedLog?.distanceMeters ?: 0.0).coerceIn(0.0, 200000.0)
                )
                val mergedBurn = maxOf(
                    (activeCaloriesBurned ?: 0).coerceIn(0, 15000),
                    (resolvedLog?.activeCaloriesBurned ?: 0).coerceIn(0, 15000)
                )
                val mergedCadence = (cadenceSpm?.takeIf { it in 0..300 }) ?: (resolvedLog?.cadenceSpm ?: 0)
                val mergedSleep = sleepHours?.takeIf { it in 0.1..24.0 }
                    ?: resolvedLog?.sleepHours
                    ?: 0.0
                val mergedPulse = pulse?.takeIf { it in 30..250 } ?: resolvedLog?.pulseBpm
                val payload = buildDailyLogPayload(
                    uid = uid,
                    safeDate = safeDate,
                    waterMl = resolvedLog?.waterMl ?: 0L,
                    steps = mergedSteps,
                    activeMinutes = mergedActiveMinutes,
                    distanceMeters = mergedDistance,
                    activeCaloriesBurned = mergedBurn,
                    cadenceSpm = mergedCadence,
                    sleepHours = mergedSleep,
                    mood = resolvedLog?.mood ?: "Balanced",
                    bloodSugarMgDl = resolvedLog?.bloodSugarMgDl,
                    systolicBp = resolvedLog?.systolicBp,
                    diastolicBp = resolvedLog?.diastolicBp,
                    pulseBpm = mergedPulse,
                    respiratoryRateBpm = resolvedLog?.respiratoryRateBpm,
                    existingCreatedAt = resolvedLog?.createdAt
                )
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, path)
                throw e
            }
        }
    }

    suspend fun syncGoogleFitLog(
        dateStr: String,
        steps: Long,
        pulse: Int?,
        currentLog: DailyLog?
    ) = syncHealthTelemetryLog(
        dateStr = dateStr,
        steps = steps,
        pulse = pulse,
        sleepHours = null,
        currentLog = currentLog
    )

    suspend fun updateDailyLog(log: DailyLog) = dailyLogMutex.withLock {
        val uid = requireUserId()
        val safeDate = requireEditableDate(log.date)
        val path = "users/$uid/daily_logs/$safeDate"
        val docRef = db.collection("users").document(uid).collection("daily_logs").document(safeDate)
        try {
            val resolvedLog = resolveDailyLog(docRef, log.takeIf { it.createdAt != null })
            val existingCreatedAt = resolvedLog?.createdAt ?: log.createdAt ?: fetchExistingCreatedAt(docRef)
            val payload = buildDailyLogPayload(
                uid = uid,
                safeDate = safeDate,
                waterMl = log.waterMl,
                steps = log.steps,
                activeMinutes = log.activeMinutes,
                distanceMeters = log.distanceMeters,
                activeCaloriesBurned = log.activeCaloriesBurned,
                cadenceSpm = log.cadenceSpm,
                sleepHours = log.sleepHours,
                mood = log.mood,
                bloodSugarMgDl = log.bloodSugarMgDl,
                systolicBp = log.systolicBp,
                diastolicBp = log.diastolicBp,
                pulseBpm = log.pulseBpm,
                respiratoryRateBpm = log.respiratoryRateBpm,
                existingCreatedAt = existingCreatedAt
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    // ---------------- Workout Sessions (Part 4 Completed Workout History) ----------------

    fun observeWorkoutSessions(limit: Long = 30): Flow<List<WorkoutSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/workout_sessions"
        db.collection("users").document(uid).collection("workout_sessions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 100L))
            .snapshots()
            .map { snapshot -> snapshot.toObjects(WorkoutSession::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeWorkoutSessions stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun saveWorkoutSession(session: WorkoutSession): String {
        val uid = requireUserId()
        val safeDate = requireEditableDate(session.date.ifBlank { DateUtils.todayString() })
        val path = "users/$uid/workout_sessions"
        val docRef = db.collection("users").document(uid).collection("workout_sessions").document()
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "date" to safeDate,
            "title" to session.title.ifBlank { "Guided Workout" }.take(120),
            "category" to session.category.ifBlank { "Fitness" }.take(60),
            "difficulty" to session.difficulty.ifBlank { "Beginner" }.take(40),
            "durationSeconds" to session.durationSeconds.coerceIn(0L, 43200L),
            "completedExercises" to session.completedExercises.coerceIn(0, 100),
            "totalExercises" to session.totalExercises.coerceIn(0, 100),
            "estimatedCaloriesKcal" to session.estimatedCaloriesKcal.coerceIn(0, 5000),
            "provenance" to session.provenance.ifBlank { "ESTIMATED" }.take(30),
            "distanceMeters" to session.distanceMeters.coerceIn(0.0, 200000.0),
            "notes" to session.notes.take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    // ---------------- Trusted Emergency Contacts (Part 12) ----------------

    fun observeTrustedContacts(): Flow<List<TrustedContact>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/trusted_contacts"
        db.collection("users").document(uid).collection("trusted_contacts")
            .snapshots()
            .map { snapshot -> snapshot.toObjects(TrustedContact::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeTrustedContacts stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun saveTrustedContact(contact: TrustedContact) {
        val uid = requireUserId()
        val col = db.collection("users").document(uid).collection("trusted_contacts")
        val docRef = if (contact.id.isNotBlank()) col.document(contact.id) else col.document()
        val path = docRef.path
        try {
            val existingCreatedAt = if (contact.id.isNotBlank()) {
                contact.createdAt ?: fetchExistingCreatedAt(docRef)
            } else null
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to contact.name.ifBlank { "Trusted Contact" }.take(100),
                "phoneNumber" to contact.phoneNumber.trim().take(30),
                "relationship" to contact.relationship.ifBlank { "Family" }.take(50),
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deleteTrustedContact(contactId: String) {
        if (contactId.isBlank()) return
        val uid = requireUserId()
        val path = "users/$uid/trusted_contacts/$contactId"
        try {
            db.collection("users").document(uid).collection("trusted_contacts")
                .document(contactId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    // ---------------- Meal Plans ----------------

    fun observeMealPlans(): Flow<List<MealPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/meal_plans"
        db.collection("users").document(uid).collection("meal_plans")
            .snapshots()
            .map { snapshot -> snapshot.toObjects(MealPlan::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeMealPlans stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun saveMealPlan(plan: MealPlan) {
        val uid = requireUserId()
        val collectionRef = db.collection("users").document(uid).collection("meal_plans")
        val docRef = if (plan.id.isNotBlank()) {
            collectionRef.document(plan.id)
        } else {
            collectionRef.document()
        }
        val path = docRef.path
        try {
            val existingCreatedAt = if (plan.id.isNotBlank()) {
                plan.createdAt ?: fetchExistingCreatedAt(docRef)
            } else {
                plan.createdAt
            }
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "dayOfWeek" to plan.dayOfWeek.ifBlank { "Monday" }.take(50),
                "mealType" to plan.mealType.ifBlank { "Lunch" }.take(50),
                "recipeName" to plan.recipeName.ifBlank { "Nourish Meal" }.take(150),
                "description" to plan.description.take(1500),
                "caloriesEstimate" to plan.caloriesEstimate.coerceIn(0L, 5000L),
                "ingredients" to plan.ingredients.take(1000),
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deleteMealPlan(planId: String) {
        if (planId.isBlank()) return
        val uid = requireUserId()
        val path = "users/$uid/meal_plans/$planId"
        try {
            db.collection("users").document(uid).collection("meal_plans").document(planId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    // ---------------- Nutri AI Chat History (users/{userId}/chat_history) ----------------

    fun observeChatMessages(limit: Long = 50): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chat_history"
        db.collection("users").document(uid).collection("chat_history")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 200L))
            .snapshots()
            .map { snapshot ->
                snapshot.documents
                    .mapNotNull { doc ->
                        val base = doc.toObject(ChatMessage::class.java) ?: return@mapNotNull null
                        val estimatedTs = doc.getTimestamp(
                            "createdAt",
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (base.createdAt == null && estimatedTs != null) {
                            base.copy(createdAt = estimatedTs)
                        } else {
                            base
                        }
                    }
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeChatMessages stopped: ${e.message}")
        emit(emptyList())
    }

    fun observeChatHistory(limit: Long = 50): Flow<List<ChatMessage>> = observeChatMessages(limit)

    suspend fun addChatMessage(
        role: String,
        content: String,
        sources: List<Map<String, String>> = emptyList()
    ): String {
        val uid = requireUserId()
        val path = "users/$uid/chat_history"
        val docRef = db.collection("users").document(uid).collection("chat_history").document()
        val safeRole = if (role == "user" || role == "model") role else "model"
        val safeContent = content.ifBlank { "No response recorded." }.take(10000)
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "role" to safeRole,
            "content" to safeContent,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (sources.isNotEmpty()) {
            payload["sources"] = sources.take(10)
        }
        try {
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun clearChatMessages() {
        val uid = requireUserId()
        val path = "users/$uid/chat_history"
        try {
            val messages = db.collection("users").document(uid).collection("chat_history").get().await()
            val docs = messages.documents
            if (docs.isEmpty()) return
            for (chunk in docs.chunked(450)) {
                val batch = db.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    // ---------------- Morning Health Reports & Disorder Tracking ----------------

    fun observeMorningReport(dateStr: String): Flow<MorningHealthReport?> = flow {
        val uid = requireUserId()
        val safeDate = normalizeDateStr(dateStr)
        val path = "users/$uid/morning_reports/$safeDate"
        val docRef = db.collection("users").document(uid).collection("morning_reports").document(safeDate)
        docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) snapshot.toObject(MorningHealthReport::class.java) else null
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, path)
                emit(null)
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeMorningReport stopped: ${e.message}")
        emit(null)
    }

    suspend fun saveMorningReport(report: MorningHealthReport) {
        val uid = requireUserId()
        val safeDate = requireEditableDate(report.date)
        val path = "users/$uid/morning_reports/$safeDate"
        val docRef = db.collection("users").document(uid).collection("morning_reports").document(safeDate)
        try {
            val existingCreatedAt = report.createdAt ?: fetchExistingCreatedAt(docRef)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "date" to safeDate,
                "sleepQuality" to report.sleepQuality.take(50),
                "primarySymptoms" to report.primarySymptoms.take(1000),
                "labReportNotes" to report.labReportNotes.take(1000),
                "chronicDisorders" to report.chronicDisorders.take(25),
                "customDietPlanSummary" to report.customDietPlanSummary.take(2000),
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            report.fastingBloodSugar?.takeIf { it in 0.0..1000.0 }?.let { payload["fastingBloodSugar"] = it }
            report.postMealSugar?.takeIf { it in 0.0..1000.0 }?.let { payload["postMealSugar"] = it }
            report.systolicBp?.takeIf { it in 40..300 }?.let { payload["systolicBp"] = it }
            report.diastolicBp?.takeIf { it in 30..200 }?.let { payload["diastolicBp"] = it }
            report.pulseBpm?.takeIf { it in 30..250 }?.let { payload["pulseBpm"] = it }

            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    // ---------------- Medication Tracking ----------------

    fun observeMedications(): Flow<List<MedicationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/medications"
        db.collection("users").document(uid).collection("medications")
            .snapshots()
            .map { snapshot -> snapshot.toObjects(MedicationItem::class.java) }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
            .collect { emit(it) }
    }.catch { e ->
        if (e is CancellationException) throw e
        Log.w(TAG, "observeMedications stopped: ${e.message}")
        emit(emptyList())
    }

    suspend fun saveMedication(med: MedicationItem) {
        val uid = requireUserId()
        val collectionRef = db.collection("users").document(uid).collection("medications")
        val docRef = if (med.id.isNotBlank()) {
            collectionRef.document(med.id)
        } else {
            collectionRef.document()
        }
        val path = docRef.path
        try {
            val existingCreatedAt = if (med.id.isNotBlank()) {
                med.createdAt ?: fetchExistingCreatedAt(docRef)
            } else {
                med.createdAt
            }
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to med.name.ifBlank { "Medication" }.take(150),
                "dosage" to med.dosage.take(100),
                "schedule" to med.schedule.take(100),
                "purpose" to med.purpose.take(150),
                "instructions" to med.instructions.take(500),
                "isActive" to med.isActive,
                "updatedAt" to FieldValue.serverTimestamp(),
                "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp())
            )
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deleteMedication(medId: String) {
        if (medId.isBlank()) return
        val uid = requireUserId()
        val path = "users/$uid/medications/$medId"
        try {
            db.collection("users").document(uid).collection("medications").document(medId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }
}
