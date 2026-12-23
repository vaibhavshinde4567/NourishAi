package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class HospitalFacility(
    val id: String,
    val name: String,
    val facilityType: String,
    val address: String,
    val phone: String? = null,
    val emergencyAvailable: Boolean = false,
    val healthcareSpecialties: String = "",
    val openingHours: String? = null,
    val website: String? = null,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double? = null
)

data class HospitalSearchResult(
    val facilities: List<HospitalFacility> = emptyList(),
    val locationLabel: String = "",
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

/**
 * Real-world hospital & healthcare center discovery backed by public OpenStreetMap
 * Overpass API and Nominatim geocoding. Never fabricates facilities or contacts.
 */
class HospitalLookupRepository(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    suspend fun findNearbyHospitals(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 5000,
        locationLabel: String = "Current GPS Location"
    ): HospitalSearchResult = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(1000, 15000)
        val overpassQuery = """
            [out:json][timeout:18];
            (
              node["amenity"~"hospital|clinic|doctors|pharmacy"](around:$safeRadius,$latitude,$longitude);
              way["amenity"~"hospital|clinic|doctors"](around:$safeRadius,$latitude,$longitude);
            );
            out center 25;
        """.trimIndent()

        try {
            val request = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .header("User-Agent", "NourishAI-Wellness/1.0 (Android)")
                .post("data=${URLEncoder.encode(overpassQuery, "UTF-8")}".toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext HospitalSearchResult(
                        locationLabel = locationLabel,
                        errorMessage = "Healthcare directory service temporarily unavailable (HTTP ${response.code}).",
                        isSuccess = false
                    )
                }
                val parsed = parseOverpassJson(body, latitude, longitude)
                HospitalSearchResult(
                    facilities = parsed,
                    locationLabel = locationLabel,
                    isSuccess = true
                )
            }
        } catch (e: Exception) {
            HospitalSearchResult(
                locationLabel = locationLabel,
                errorMessage = "Could not query nearby healthcare facilities: ${e.localizedMessage ?: "network error"}",
                isSuccess = false
            )
        }
    }

    suspend fun searchByCityOrArea(cityOrArea: String): HospitalSearchResult = withContext(Dispatchers.IO) {
        val cleanQuery = cityOrArea.trim()
        if (cleanQuery.length < 2) {
            return@withContext HospitalSearchResult(
                errorMessage = "Enter a city, locality, or pincode (e.g. Pune, Bengaluru, 411001).",
                isSuccess = false
            )
        }
        try {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val geocodeReq = Request.Builder()
                .url("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
                .header("User-Agent", "NourishAI-Wellness/1.0 (Android)")
                .get()
                .build()

            val coord = httpClient.newCall(geocodeReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext HospitalSearchResult(
                        errorMessage = "Location lookup returned HTTP ${resp.code}. Try GPS instead.",
                        isSuccess = false
                    )
                }
                parseNominatimFirstCoord(resp.body?.string().orEmpty())
            } ?: return@withContext HospitalSearchResult(
                errorMessage = "No matching location found for \"$cleanQuery\". Try including state or country.",
                isSuccess = false
            )

            findNearbyHospitals(
                latitude = coord.first,
                longitude = coord.second,
                radiusMeters = 6000,
                locationLabel = coord.third.ifBlank { cleanQuery }
            )
        } catch (e: Exception) {
            HospitalSearchResult(
                errorMessage = "City search error: ${e.localizedMessage ?: "network unreachable"}",
                isSuccess = false
            )
        }
    }

    companion object {
        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        fun parseNominatimFirstCoord(jsonArrayStr: String): Triple<Double, Double, String>? {
            if (jsonArrayStr.isBlank()) return null
            return try {
                val arr = JSONArray(jsonArrayStr)
                if (arr.length() == 0) return null
                val obj = arr.getJSONObject(0)
                val lat = obj.optString("lat").toDoubleOrNull() ?: return null
                val lon = obj.optString("lon").toDoubleOrNull() ?: return null
                val label = obj.optString("display_name", "").split(",").take(2).joinToString(", ").trim()
                Triple(lat, lon, label)
            } catch (_: Exception) {
                null
            }
        }

        fun parseOverpassJson(
            jsonStr: String,
            originLat: Double? = null,
            originLng: Double? = null
        ): List<HospitalFacility> {
            if (jsonStr.isBlank()) return emptyList()
            return try {
                val root = JSONObject(jsonStr)
                val elements = root.optJSONArray("elements") ?: return emptyList()
                val results = ArrayList<HospitalFacility>()
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val tags = el.optJSONObject("tags") ?: continue
                    val name = tags.optString("name").trim()
                    if (name.isBlank()) continue

                    val center = el.optJSONObject("center")
                    val lat = center?.optDouble("lat", Double.NaN)?.takeIf { !it.isNaN() }
                        ?: el.optDouble("lat", Double.NaN).takeIf { !it.isNaN() }
                        ?: continue
                    val lon = center?.optDouble("lon", Double.NaN)?.takeIf { !it.isNaN() }
                        ?: el.optDouble("lon", Double.NaN).takeIf { !it.isNaN() }
                        ?: continue

                    val amenity = tags.optString("amenity", "healthcare").replaceFirstChar { it.uppercase() }
                    val addressParts = listOf(
                        tags.optString("addr:housenumber"),
                        tags.optString("addr:street"),
                        tags.optString("addr:suburb"),
                        tags.optString("addr:city"),
                        tags.optString("addr:postcode")
                    ).filter { it.isNotBlank() }
                    val address = if (addressParts.isNotEmpty()) {
                        addressParts.joinToString(", ")
                    } else {
                        tags.optString("addr:full").ifBlank { "Coordinates ${String.format(Locale.US, "%.4f, %.4f", lat, lon)}" }
                    }

                    val phone = tags.optString("phone").ifBlank {
                        tags.optString("contact:phone")
                    }.takeIf { it.isNotBlank() }

                    val website = tags.optString("website").ifBlank {
                        tags.optString("contact:website")
                    }.takeIf { it.startsWith("http", ignoreCase = true) }

                    val specialty = listOf(
                        tags.optString("healthcare:speciality"),
                        tags.optString("healthcare")
                    ).filter { it.isNotBlank() }.joinToString(" • ").replace(";", ", ")

                    val emergency = tags.optString("emergency").equals("yes", ignoreCase = true)
                    val hours = tags.optString("opening_hours").takeIf { it.isNotBlank() }
                    val dist = if (originLat != null && originLng != null) {
                        haversineMeters(originLat, originLng, lat, lon)
                    } else null

                    results.add(
                        HospitalFacility(
                            id = "${el.optString("type", "n")}_${el.optLong("id", i.toLong())}",
                            name = name,
                            facilityType = amenity,
                            address = address,
                            phone = phone,
                            emergencyAvailable = emergency,
                            healthcareSpecialties = specialty,
                            openingHours = hours,
                            website = website,
                            latitude = lat,
                            longitude = lon,
                            distanceMeters = dist
                        )
                    )
                }
                results.distinctBy { it.name.lowercase() }
                    .sortedWith(compareBy<HospitalFacility> { it.distanceMeters ?: Double.MAX_VALUE })
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}
