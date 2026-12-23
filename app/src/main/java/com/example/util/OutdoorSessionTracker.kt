package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "OutdoorSessionTracker"

data class RoutePoint(
    val lat: Double,
    val lng: Double,
    val timestampMs: Long
)

data class OutdoorSessionState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val distanceMeters: Double = 0.0,
    val elapsedSeconds: Long = 0L,
    val elevationGainMeters: Double = 0.0,
    val currentGpsAccuracyMeters: Float? = null,
    val hasBarometer: Boolean = false,
    val routePoints: List<RoutePoint> = emptyList(),
    val statusNote: String = "Ready for foreground GPS + Barometer walk/run"
) {
    val paceMinPerKm: Double?
        get() = if (distanceMeters >= 20.0 && elapsedSeconds >= 5L) {
            (elapsedSeconds / 60.0) / (distanceMeters / 1000.0)
        } else null
}

object OutdoorLocationFilter {
    /**
     * Filters out GPS drift, poor accuracy fixes, stationary jitter, and impossible teleport jumps
     * so distance never inflates artificially when indoors or standing still.
     */
    fun acceptDelta(
        accuracyMeters: Float,
        deltaMeters: Float,
        deltaTimeSeconds: Double
    ): Boolean {
        if (accuracyMeters <= 0f || accuracyMeters > 25f) return false
        if (deltaTimeSeconds <= 0.1) return false
        // Reject jitter smaller than 2.5m (typical pedestrian multipath jitter)
        if (deltaMeters < 2.5f) return false
        val speedMps = deltaMeters / deltaTimeSeconds
        // Reject impossible > 12 m/s (43 km/h) jumps for walking/running
        if (speedMps > 12.0) return false
        return true
    }

    /**
     * Accumulates genuine upward elevation gain from barometer altitude while ignoring <0.8m noise.
     */
    fun accumulateElevationDelta(
        previousAltitudeM: Double?,
        newAltitudeM: Double
    ): Pair<Double, Double> {
        if (previousAltitudeM == null) return newAltitudeM to 0.0
        val diff = newAltitudeM - previousAltitudeM
        return if (diff >= 0.8) {
            newAltitudeM to diff
        } else if (diff <= -0.8) {
            newAltitudeM to 0.0
        } else {
            previousAltitudeM to 0.0
        }
    }
}

class OutdoorSessionTracker(
    context: Context
) : SensorEventListener {

    private val appContext = context.applicationContext
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(appContext)
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val pressureSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private var lastAcceptedLocation: Location? = null
    private var lastAltitudeMeters: Double? = null
    private var sessionStartEpochMs = 0L
    private var accumulatedElapsedSeconds = 0L

    private val _state = MutableStateFlow(
        OutdoorSessionState(hasBarometer = pressureSensor != null)
    )
    val state: StateFlow<OutdoorSessionState> = _state.asStateFlow()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            handleNewLocation(loc)
        }
    }

    private fun handleNewLocation(loc: Location) {
        val acc = loc.accuracy
        val prev = lastAcceptedLocation
        if (acc > 25f) {
            _state.value = _state.value.copy(
                currentGpsAccuracyMeters = acc,
                statusNote = "Weak GPS signal (±${acc.toInt()}m) — move outdoors"
            )
            return
        }

        if (prev == null) {
            lastAcceptedLocation = loc
            val point = RoutePoint(loc.latitude, loc.longitude, loc.time.takeIf { it > 0L } ?: System.currentTimeMillis())
            _state.value = _state.value.copy(
                currentGpsAccuracyMeters = acc,
                routePoints = (_state.value.routePoints + point).takeLast(1200),
                statusNote = "GPS locked (±${acc.toInt()}m) • Tracking live"
            )
            return
        }

        val deltaMeters = prev.distanceTo(loc)
        val deltaSec = ((loc.time - prev.time).coerceAtLeast(500L)) / 1000.0
        if (OutdoorLocationFilter.acceptDelta(acc, deltaMeters, deltaSec)) {
            lastAcceptedLocation = loc
            val newDist = _state.value.distanceMeters + deltaMeters
            // Fallback elevation if device lacks barometer & vertical accuracy is tight
            var addedElev = 0.0
            if (pressureSensor == null && loc.hasAltitude()) {
                val (updatedAlt, gain) = OutdoorLocationFilter.accumulateElevationDelta(
                    lastAltitudeMeters,
                    loc.altitude
                )
                lastAltitudeMeters = updatedAlt
                addedElev = gain
            }
            val point = RoutePoint(loc.latitude, loc.longitude, loc.time.takeIf { it > 0L } ?: System.currentTimeMillis())
            _state.value = _state.value.copy(
                distanceMeters = newDist,
                elevationGainMeters = _state.value.elevationGainMeters + addedElev,
                currentGpsAccuracyMeters = acc,
                routePoints = (_state.value.routePoints + point).takeLast(1200),
                statusNote = "GPS locked (±${acc.toInt()}m) • Tracking live"
            )
        } else {
            _state.value = _state.value.copy(
                currentGpsAccuracyMeters = acc,
                statusNote = "GPS locked (±${acc.toInt()}m) • Stationary / filtering drift"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startSession(): Boolean {
        if (!hasLocationPermission(appContext)) {
            _state.value = _state.value.copy(
                isTracking = false,
                isPaused = false,
                statusNote = "Location permission required for outdoor GPS tracking."
            )
            return false
        }

        stopInternal()
        lastAcceptedLocation = null
        lastAltitudeMeters = null
        accumulatedElapsedSeconds = 0L
        sessionStartEpochMs = System.currentTimeMillis()

        _state.value = OutdoorSessionState(
            isTracking = true,
            isPaused = false,
            distanceMeters = 0.0,
            elapsedSeconds = 0L,
            elevationGainMeters = 0.0,
            hasBarometer = pressureSensor != null,
            routePoints = emptyList(),
            statusNote = "Acquiring GPS satellite lock..."
        )

        return startSensorsAndTimer()
    }

    @SuppressLint("MissingPermission")
    fun pauseSession() {
        if (!_state.value.isTracking || _state.value.isPaused) return
        accumulatedElapsedSeconds = _state.value.elapsedSeconds
        stopInternal()
        _state.value = _state.value.copy(
            isTracking = true,
            isPaused = true,
            statusNote = "Session paused • GPS waiting"
        )
    }

    @SuppressLint("MissingPermission")
    fun resumeSession(): Boolean {
        if (!_state.value.isTracking || !_state.value.isPaused) return false
        if (!hasLocationPermission(appContext)) return false
        lastAcceptedLocation = null // avoid spurious jump across pause gap
        sessionStartEpochMs = System.currentTimeMillis()
        _state.value = _state.value.copy(
            isTracking = true,
            isPaused = false,
            statusNote = "Resuming GPS + Barometer tracking..."
        )
        return startSensorsAndTimer()
    }

    @SuppressLint("MissingPermission")
    private fun startSensorsAndTimer(): Boolean {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1500L)
            .setMinUpdateDistanceMeters(2.5f)
            .build()

        try {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (e: Exception) {
            Log.e(TAG, "Failed requesting location updates", e)
            _state.value = _state.value.copy(
                isTracking = false,
                isPaused = false,
                statusNote = e.localizedMessage ?: "Unable to start GPS location updates."
            )
            return false
        }

        pressureSensor?.let { sensor ->
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }

        timerJob = scope.launch {
            while (isActive) {
                val activeDelta = ((System.currentTimeMillis() - sessionStartEpochMs) / 1000L).coerceAtLeast(0L)
                _state.value = _state.value.copy(elapsedSeconds = accumulatedElapsedSeconds + activeDelta)
                delay(1000L)
            }
        }
        return true
    }

    fun stopSession(): OutdoorSessionState {
        val snapshot = _state.value.copy(
            isTracking = false,
            isPaused = false,
            statusNote = "Session stopped"
        )
        stopInternal()
        _state.value = snapshot
        return snapshot
    }

    fun resetSession() {
        stopInternal()
        accumulatedElapsedSeconds = 0L
        _state.value = OutdoorSessionState(hasBarometer = pressureSensor != null)
    }

    private fun stopInternal() {
        timerJob?.cancel()
        timerJob = null
        try {
            fusedClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) {}
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_PRESSURE && _state.value.isTracking) {
            val hpa = event.values.firstOrNull() ?: return
            val alt = SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, hpa).toDouble()
            val (updatedAlt, gain) = OutdoorLocationFilter.accumulateElevationDelta(lastAltitudeMeters, alt)
            lastAltitudeMeters = updatedAlt
            if (gain > 0.0) {
                _state.value = _state.value.copy(
                    elevationGainMeters = _state.value.elevationGainMeters + gain
                )
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    companion object {
        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }
    }
}
