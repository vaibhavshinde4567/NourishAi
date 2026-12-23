package com.example.data.fit

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.util.DateUtils
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "GoogleFitRepository"
private const val PREFS_NAME = "google_fit_prefs"
private const val KEY_OAUTH_TOKEN = "google_fit_token"
private const val KEY_LAST_SYNC = "google_fit_last_sync"
private const val KEY_CACHED_DATE = "google_fit_cached_date"
private const val KEY_CACHED_STEPS = "google_fit_cached_steps"
private const val KEY_CACHED_DISTANCE = "google_fit_cached_distance"
private const val KEY_CACHED_CALORIES = "google_fit_cached_calories"
private const val KEY_CACHED_HR = "google_fit_cached_hr"

class GoogleFitRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val fitApi: GoogleFitApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

        Retrofit.Builder()
            .baseUrl("https://fitness.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleFitApiService::class.java)
    }

    fun getStoredToken(): String? {
        return prefs.getString(KEY_OAUTH_TOKEN, null)
    }

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_OAUTH_TOKEN, token).apply()
    }

    fun clearToken() {
        prefs.edit().remove(KEY_OAUTH_TOKEN).apply()
    }

    fun getLastSyncTime(): String? {
        return prefs.getString(KEY_LAST_SYNC, null)
    }

    /**
     * Returns today's cached Google Fit telemetry immediately on launch (only if dated today)
     * so UI doesn't flash 0 while fast network refresh runs in parallel.
     */
    fun getCachedTodaySummary(): GoogleFitSummary? {
        val todayStr = DateUtils.todayString()
        if (prefs.getString(KEY_CACHED_DATE, null) != todayStr) return null
        val cachedSteps = prefs.getLong(KEY_CACHED_STEPS, -1L)
        if (cachedSteps < 0L) return null
        val cachedDist = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_CACHED_DISTANCE, 0L))
        val cachedCal = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_CACHED_CALORIES, 0L))
        val cachedHr = prefs.getInt(KEY_CACHED_HR, -1).takeIf { it in 30..250 }
        return GoogleFitSummary(
            steps = cachedSteps,
            distanceMeters = cachedDist.coerceAtLeast(0.0),
            caloriesBurned = cachedCal.coerceAtLeast(0.0),
            heartRateBpm = cachedHr,
            lastSyncedAt = getLastSyncTime(),
            isSuccess = true
        )
    }

    private fun cacheTodaySummary(todayStr: String, summary: GoogleFitSummary) {
        prefs.edit()
            .putString(KEY_CACHED_DATE, todayStr)
            .putLong(KEY_CACHED_STEPS, summary.steps.coerceIn(0L, 100_000L))
            .putLong(KEY_CACHED_DISTANCE, java.lang.Double.doubleToRawLongBits(summary.distanceMeters))
            .putLong(KEY_CACHED_CALORIES, java.lang.Double.doubleToRawLongBits(summary.caloriesBurned))
            .putInt(KEY_CACHED_HR, summary.heartRateBpm ?: -1)
            .apply()
    }

    private fun updateLastSyncTime() {
        val now = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date())
        prefs.edit().putString(KEY_LAST_SYNC, now).apply()
    }

    suspend fun acquireDeviceOAuthToken(email: String): String? = withContext(Dispatchers.IO) {
        val scopes = "oauth2:https://www.googleapis.com/auth/fitness.activity.read " +
            "https://www.googleapis.com/auth/fitness.body.read " +
            "https://www.googleapis.com/auth/fitness.heart_rate.read " +
            "https://www.googleapis.com/auth/fitness.location.read"

        try {
            val token = GoogleAuthUtil.getToken(context, email, scopes)
            if (!token.isNullOrBlank()) {
                saveToken(token)
            }
            token
        } catch (e: UserRecoverableAuthException) {
            Log.w(TAG, "User recoverable auth required: ${e.message}")
            null
        } catch (e: Exception) {
            Log.e(TAG, "Failed obtaining OAuth token via GoogleAuthUtil", e)
            null
        }
    }

    /**
     * Sub-second single-bucket fetch strictly for TODAY [00:00:00, now], eliminating DST bucket drift
     * and avoiding downloading 7 days of historical buckets on the critical path.
     */
    suspend fun syncTodayFast(
        userEmail: String?,
        explicitToken: String? = null
    ): GoogleFitSummary = withContext(Dispatchers.IO) {
        var token = explicitToken?.ifBlank { null }
            ?: getStoredToken()
            ?: (if (!userEmail.isNullOrBlank()) acquireDeviceOAuthToken(userEmail) else null)

        if (token.isNullOrBlank()) {
            return@withContext GoogleFitSummary(
                isSuccess = false,
                errorMessage = "Google Fit access token required. Tap 'Sync Health' to connect."
            )
        }

        val todayStr = DateUtils.todayString()
        val cal = Calendar.getInstance()
        val nowMillis = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfDayMillis = cal.timeInMillis
        val windowDuration = (nowMillis - startOfDayMillis).coerceAtLeast(60_000L)

        val request = AggregateRequest(
            aggregateBy = listOf(
                AggregateBy(dataTypeName = "com.google.step_count.delta"),
                AggregateBy(dataTypeName = "com.google.distance.delta"),
                AggregateBy(dataTypeName = "com.google.calories.expended"),
                AggregateBy(dataTypeName = "com.google.heart_rate.bpm")
            ),
            bucketByTime = BucketByTime(durationMillis = windowDuration),
            startTimeMillis = startOfDayMillis,
            endTimeMillis = nowMillis
        )

        suspend fun executeCall(bearer: String) = fitApi.aggregate(
            if (bearer.startsWith("Bearer ", ignoreCase = true)) bearer else "Bearer $bearer",
            request
        )

        try {
            var response = executeCall(token)
            if (response.code() == 401 && explicitToken.isNullOrBlank() && !userEmail.isNullOrBlank()) {
                // Token expired — clear and transparently refresh once
                clearToken()
                val refreshed = acquireDeviceOAuthToken(userEmail)
                if (!refreshed.isNullOrBlank()) {
                    token = refreshed
                    response = executeCall(refreshed)
                }
            }

            if (!response.isSuccessful) {
                val code = response.code()
                val errBody = response.errorBody()?.string().orEmpty()
                Log.e(TAG, "Google Fit fast API error $code: $errBody")
                if (code == 401 || code == 403) {
                    clearToken()
                }
                return@withContext GoogleFitSummary(
                    isSuccess = false,
                    errorMessage = "Google Fit API returned code $code: ${if (code == 401) "Token expired, please reconnect" else "Check fitness permissions"}"
                )
            }

            val parsed = parseBucketsSummary(
                buckets = response.body()?.bucket.orEmpty(),
                todayStr = todayStr
            )
            updateLastSyncTime()
            val result = parsed.copy(lastSyncedAt = getLastSyncTime(), isSuccess = true)
            cacheTodaySummary(todayStr, result)
            result
        } catch (e: Exception) {
            Log.e(TAG, "Exception querying Google Fit fast API", e)
            GoogleFitSummary(
                isSuccess = false,
                errorMessage = "Network error syncing Google Fit: ${e.localizedMessage ?: "Unavailable"}"
            )
        }
    }

    suspend fun syncGoogleFitData(
        userEmail: String?,
        explicitToken: String? = null
    ): GoogleFitSummary = withContext(Dispatchers.IO) {
        val token = explicitToken?.ifBlank { null }
            ?: getStoredToken()
            ?: (if (!userEmail.isNullOrBlank()) acquireDeviceOAuthToken(userEmail) else null)

        if (token.isNullOrBlank()) {
            return@withContext GoogleFitSummary(
                isSuccess = false,
                errorMessage = "Google Fit access token required. Tap 'Connect Google Fit' to authenticate."
            )
        }

        try {
            val todayStr = DateUtils.todayString()
            val cal = Calendar.getInstance()
            val nowMillis = cal.timeInMillis
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, -6)
            val weekStartMillis = cal.timeInMillis

            val request = AggregateRequest(
                aggregateBy = listOf(
                    AggregateBy(dataTypeName = "com.google.step_count.delta"),
                    AggregateBy(dataTypeName = "com.google.distance.delta"),
                    AggregateBy(dataTypeName = "com.google.calories.expended"),
                    AggregateBy(dataTypeName = "com.google.heart_rate.bpm")
                ),
                bucketByTime = BucketByTime(durationMillis = 86400000L),
                startTimeMillis = weekStartMillis,
                endTimeMillis = nowMillis
            )

            val authHeader = if (token.startsWith("Bearer ", ignoreCase = true)) token else "Bearer $token"
            val response = fitApi.aggregate(authHeader, request)

            if (!response.isSuccessful) {
                val code = response.code()
                val errBody = response.errorBody()?.string().orEmpty()
                Log.e(TAG, "Google Fit REST API error $code: $errBody")
                if (code == 401 || code == 403) {
                    clearToken()
                }
                return@withContext GoogleFitSummary(
                    isSuccess = false,
                    errorMessage = "Google Fit API returned code $code: ${if (code == 401) "Token expired, please reconnect" else "Check fitness permissions"}"
                )
            }

            val parsed = parseBucketsSummary(
                buckets = response.body()?.bucket.orEmpty(),
                todayStr = todayStr
            )
            updateLastSyncTime()
            val finalSummary = parsed.copy(lastSyncedAt = getLastSyncTime(), isSuccess = true)
            cacheTodaySummary(todayStr, finalSummary)
            finalSummary
        } catch (e: Exception) {
            Log.e(TAG, "Exception querying Google Fit REST API", e)
            GoogleFitSummary(
                isSuccess = false,
                errorMessage = "Network or connection error: ${e.localizedMessage ?: "Failed connecting to Google Fit"}"
            )
        }
    }

    private fun parseBucketsSummary(
        buckets: List<FitBucket>,
        todayStr: String
    ): GoogleFitSummary {
        var todaySteps = 0L
        var todayDistanceMeters = 0.0
        var todayCaloriesBurned = 0.0
        val heartRateReadings = mutableListOf<Double>()
        val dailyStepMap = mutableMapOf<String, Long>()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        buckets.forEach { bucket ->
            val bucketStart = bucket.startTimeMillis?.toLongOrNull() ?: 0L
            val bucketEnd = bucket.endTimeMillis?.toLongOrNull() ?: bucketStart
            // Use midpoint (+12h cap at bucketEnd) so ±1h DST shifts never misclassify a bucket's date
            val referenceMs = if (bucketEnd > bucketStart) (bucketStart + bucketEnd) / 2L else bucketStart
            val bucketDateStr = dateFormat.format(Date(referenceMs))
            val isTodayBucket = bucketDateStr == todayStr
            var bucketSteps = 0L

            bucket.dataset?.forEach { dataset ->
                dataset.point?.forEach { pt ->
                    when (pt.dataTypeName) {
                        "com.google.step_count.delta" -> {
                            val s = pt.value?.firstOrNull()?.intVal?.toLong() ?: 0L
                            bucketSteps += s
                            if (isTodayBucket) todaySteps += s
                        }
                        "com.google.distance.delta" -> {
                            val d = pt.value?.firstOrNull()?.fpVal ?: 0.0
                            if (isTodayBucket) todayDistanceMeters += d
                        }
                        "com.google.calories.expended" -> {
                            val c = pt.value?.firstOrNull()?.fpVal ?: 0.0
                            if (isTodayBucket) todayCaloriesBurned += c
                        }
                        "com.google.heart_rate.bpm" -> {
                            val hr = pt.value?.firstOrNull()?.fpVal
                            if (hr != null && hr > 0.0 && isTodayBucket) {
                                heartRateReadings.add(hr)
                            }
                        }
                    }
                }
            }
            dailyStepMap[bucketDateStr] = ((dailyStepMap[bucketDateStr] ?: 0L) + bucketSteps).coerceIn(0L, 100_000L)
        }

        val avgHeartRate = if (heartRateReadings.isNotEmpty()) {
            heartRateReadings.average().toInt().takeIf { it in 30..250 }
        } else null

        return GoogleFitSummary(
            steps = todaySteps.coerceIn(0L, 100_000L),
            distanceMeters = todayDistanceMeters.coerceAtLeast(0.0),
            caloriesBurned = todayCaloriesBurned.coerceAtLeast(0.0),
            heartRateBpm = avgHeartRate,
            dailyStepBuckets = dailyStepMap,
            isSuccess = true
        )
    }
}
