package com.example.data.fit

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AggregateRequest(
    @Json(name = "aggregateBy") val aggregateBy: List<AggregateBy>,
    @Json(name = "bucketByTime") val bucketByTime: BucketByTime? = null,
    @Json(name = "startTimeMillis") val startTimeMillis: Long,
    @Json(name = "endTimeMillis") val endTimeMillis: Long
)

@JsonClass(generateAdapter = true)
data class AggregateBy(
    @Json(name = "dataTypeName") val dataTypeName: String,
    @Json(name = "dataSourceId") val dataSourceId: String? = null
)

@JsonClass(generateAdapter = true)
data class BucketByTime(
    @Json(name = "durationMillis") val durationMillis: Long = 86400000L
)

@JsonClass(generateAdapter = true)
data class AggregateResponse(
    @Json(name = "bucket") val bucket: List<FitBucket>? = null
)

@JsonClass(generateAdapter = true)
data class FitBucket(
    @Json(name = "startTimeMillis") val startTimeMillis: String? = null,
    @Json(name = "endTimeMillis") val endTimeMillis: String? = null,
    @Json(name = "dataset") val dataset: List<FitDataset>? = null
)

@JsonClass(generateAdapter = true)
data class FitDataset(
    @Json(name = "dataSourceId") val dataSourceId: String? = null,
    @Json(name = "point") val point: List<FitDataPoint>? = null
)

@JsonClass(generateAdapter = true)
data class FitDataPoint(
    @Json(name = "startTimeNanos") val startTimeNanos: String? = null,
    @Json(name = "endTimeNanos") val endTimeNanos: String? = null,
    @Json(name = "dataTypeName") val dataTypeName: String? = null,
    @Json(name = "value") val value: List<FitValue>? = null
)

@JsonClass(generateAdapter = true)
data class FitValue(
    @Json(name = "intVal") val intVal: Int? = null,
    @Json(name = "fpVal") val fpVal: Double? = null
)

data class GoogleFitSummary(
    val steps: Long = 0L,
    val distanceMeters: Double = 0.0,
    val caloriesBurned: Double = 0.0,
    val heartRateBpm: Int? = null,
    val dailyStepBuckets: Map<String, Long> = emptyMap(),
    val lastSyncedAt: String? = null,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)
