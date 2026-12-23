package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishElectricBlue
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.util.BreathingSignalStatus
import com.example.util.CameraPpgAnalyzer
import com.example.util.OutdoorSessionTracker
import com.example.util.PpgAnalysisResult
import com.example.util.PpgSignalQuality
import com.example.util.ProfileMetabolicCalculator
import com.example.util.RespiratoryRateMonitor
import com.example.util.RoutePoint
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun CameraPpgHeartRateDialog(
    onDismiss: () -> Unit,
    onSavePulse: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var ppgResult by remember { mutableStateOf(PpgAnalysisResult()) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) {
            cameraError = "Camera permission is required to read fingertip pulse with optical flash."
        }
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val ppgAnalyzer = remember {
        CameraPpgAnalyzer { result ->
            ppgResult = result
        }
    }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                boundCamera?.cameraControl?.enableTorch(false)
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {}
            analyzerExecutor.shutdown()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NourishDeep2,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NourishPapaya.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = NourishPapaya,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Camera Pulse Scan (PPG)", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                    Text("Wellness optical pulse • Not a medical device", color = NourishMuted, fontSize = 10.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!hasCameraPerm) {
                    Text(
                        text = cameraError ?: "Grant camera permission so we can shine the rear flash gently on your fingertip and measure pulse waves.",
                        color = NourishMuted,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Allow Camera for Pulse Scan", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                            .border(
                                1.25.dp,
                                when (ppgResult.quality) {
                                    PpgSignalQuality.GOOD_SIGNAL -> NourishNeonMint
                                    PpgSignalQuality.CALIBRATING -> NourishGold
                                    else -> NourishPapaya.copy(alpha = 0.6f)
                                },
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val imageAnalysis = ImageAnalysis.Builder()
                                            .setTargetResolution(Size(320, 240))
                                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                            .build()
                                            .also {
                                                it.setAnalyzer(analyzerExecutor, ppgAnalyzer)
                                            }
                                        cameraProvider.unbindAll()
                                        val camera = cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageAnalysis
                                        )
                                        boundCamera = camera
                                        camera.cameraControl.enableTorch(true)
                                    } catch (e: Exception) {
                                        cameraError = e.localizedMessage ?: "Camera unavailable on this device."
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cameraError ?: ppgResult.message,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    SensorWaveformCanvas(
                        samples = ppgResult.normalizedWaveform,
                        waveColor = NourishPapaya,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )

                    LinearProgressIndicator(
                        progress = { ppgResult.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = NourishNeonMint,
                        trackColor = NourishCard,
                        strokeCap = StrokeCap.Round
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Measured Heart Rate", color = NourishMuted, fontSize = 12.sp)
                        Text(
                            text = ppgResult.bpm?.let { "$it BPM" } ?: "-- BPM",
                            color = if (ppgResult.bpm != null) NourishNeonMint else NourishMuted,
                            style = NourishMonoMetric.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.testTag("ppg_measured_bpm")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { ppgResult.bpm?.let(onSavePulse) },
                enabled = ppgResult.bpm != null,
                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Pulse", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = NourishMuted)
            }
        }
    )
}

@Composable
fun RespiratoryRateDialog(
    onDismiss: () -> Unit,
    onSaveRespiratoryRate: (Int) -> Unit
) {
    val context = LocalContext.current
    val monitor = remember { RespiratoryRateMonitor(context) }
    val state by monitor.state.collectAsState()

    DisposableEffect(Unit) {
        if (monitor.isSensorAvailable) {
            monitor.start()
        }
        onDispose {
            monitor.stop()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NourishDeep2,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NourishMint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Air, contentDescription = null, tint = NourishMint, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Chest Breathing Check", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                    Text("Zero-permission chest accelerometer", color = NourishMuted, fontSize = 10.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = state.message,
                    color = if (state.status == BreathingSignalStatus.TOO_MUCH_MOTION) NourishPapaya else NourishMuted,
                    fontSize = 12.sp
                )

                SensorWaveformCanvas(
                    samples = state.normalizedWave,
                    waveColor = NourishMint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )

                LinearProgressIndicator(
                    progress = { state.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = NourishMint,
                    trackColor = NourishCard,
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Respiratory Rate", color = NourishMuted, fontSize = 12.sp)
                    Text(
                        text = state.breathsPerMinute?.let { "$it br/min" } ?: "-- br/min",
                        color = if (state.breathsPerMinute != null) NourishNeonMint else NourishMuted,
                        style = NourishMonoMetric.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.testTag("respiratory_measured_bpm")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { state.breathsPerMinute?.let(onSaveRespiratoryRate) },
                enabled = state.breathsPerMinute != null,
                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Rate", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = NourishMuted)
            }
        }
    )
}

@Composable
fun OutdoorSessionDialog(
    tracker: OutdoorSessionTracker,
    userWeightKg: Double?,
    onDismiss: () -> Unit,
    onSaveSession: (distanceMeters: Double, activeMinutes: Int, caloriesKcal: Int) -> Unit
) {
    val sessionState by tracker.state.collectAsState()
    val context = LocalContext.current
    var hasLocationPerm by remember { mutableStateOf(OutdoorSessionTracker.hasLocationPermission(context)) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocationPerm = results.values.any { it }
        if (hasLocationPerm) {
            tracker.startSession()
        }
    }

    val liveBurn = ProfileMetabolicCalculator.computeSessionCaloriesKcal(
        distanceMeters = sessionState.distanceMeters,
        elapsedSeconds = sessionState.elapsedSeconds,
        weightKg = userWeightKg
    )

    val mins = sessionState.elapsedSeconds / 60L
    val secs = sessionState.elapsedSeconds % 60L
    val timeText = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    val distKmText = String.format(Locale.getDefault(), "%.2f km", sessionState.distanceMeters / 1000.0)
    val paceText = sessionState.paceMinPerKm?.let { pace ->
        val pMin = pace.toInt()
        val pSec = ((pace - pMin) * 60).toInt().coerceIn(0, 59)
        String.format(Locale.getDefault(), "%d:%02d /km", pMin, pSec)
    } ?: "--:-- /km"
    val elevText = String.format(Locale.getDefault(), "+%.1f m", sessionState.elevationGainMeters)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NourishDeep2,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NourishElectricBlue.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.DirectionsRun, contentDescription = null, tint = NourishElectricTeal, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Outdoor GPS + Barometer", color = NourishOat, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (sessionState.hasBarometer) "Barometer elevation active" else "Foreground GPS altitude fallback",
                        color = NourishMuted,
                        fontSize = 10.sp
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = sessionState.statusNote, color = NourishMint, fontSize = 11.sp, fontWeight = FontWeight.Medium)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SessionMetricBox(label = "Distance", value = distKmText, modifier = Modifier.weight(1f))
                    SessionMetricBox(label = "Duration", value = timeText, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SessionMetricBox(label = "Avg Pace", value = paceText, modifier = Modifier.weight(1f))
                    SessionMetricBox(label = "Elev Gain", value = elevText, modifier = Modifier.weight(1f))
                }
                SessionMetricBox(
                    label = "Estimated Burn (Profile)",
                    value = "~$liveBurn kcal",
                    modifier = Modifier.fillMaxWidth()
                )

                if (sessionState.isTracking || sessionState.routePoints.isNotEmpty()) {
                    OutdoorRoutePreviewCard(
                        routePoints = sessionState.routePoints,
                        isTracking = sessionState.isTracking,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!sessionState.isTracking) {
                    Button(
                        onClick = {
                            if (hasLocationPerm) {
                                tracker.startSession()
                            } else {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NourishElectricBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("outdoor_start_button")
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasLocationPerm) "Start Walk / Run" else "Grant Location & Start", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (sessionState.isPaused) tracker.resumeSession() else tracker.pauseSession()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sessionState.isPaused) NourishNeonMint else NourishGold,
                                contentColor = NourishDarkText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("outdoor_pause_resume_button")
                        ) {
                            Text(if (sessionState.isPaused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { tracker.stopSession() },
                            colors = ButtonDefaults.buttonColors(containerColor = NourishPapaya, contentColor = NourishDarkText),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("outdoor_stop_button")
                        ) {
                            Icon(imageVector = Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalSnap = if (sessionState.isTracking) tracker.stopSession() else sessionState
                    val activeMins = (finalSnap.elapsedSeconds / 60L).toInt().coerceAtLeast(if (finalSnap.distanceMeters >= 25.0) 1 else 0)
                    onSaveSession(finalSnap.distanceMeters, activeMins, liveBurn)
                },
                enabled = sessionState.distanceMeters >= 5.0 || sessionState.elapsedSeconds >= 10L,
                colors = ButtonDefaults.buttonColors(containerColor = NourishNeonMint, contentColor = NourishDarkText),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Session", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close", color = NourishMuted)
            }
        }
    )
}

@Composable
private fun SessionMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = NourishCard,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column {
            Text(text = label, color = NourishMuted, fontSize = 10.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = NourishOat,
                style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun SensorWaveformCanvas(
    samples: List<Float>,
    waveColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NourishCard)
            .border(0.75.dp, NourishLine, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(0f, midY),
                end = Offset(size.width, midY),
                strokeWidth = 1.dp.toPx()
            )
            if (samples.size >= 2) {
                val path = Path()
                val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                samples.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = midY - (v.coerceIn(-1f, 1f) * (size.height * 0.42f))
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = waveColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun OutdoorRoutePreviewCard(
    routePoints: List<RoutePoint>,
    isTracking: Boolean,
    modifier: Modifier = Modifier
) {
    TonalBentoTile(
        modifier = modifier,
        surfaceColor = NourishCard,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GPS Route Trace", color = NourishMuted, fontSize = 10.sp)
                Text(
                    text = if (routePoints.size >= 2) "${routePoints.size} GPS pts" else if (isTracking) "Acquiring route..." else "Ready",
                    color = NourishNeonMint,
                    style = NourishMonoMetric.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NourishDeep),
                contentAlignment = Alignment.Center
            ) {
                if (routePoints.size < 2) {
                    Text(
                        text = "Acquiring route coordinates...",
                        color = NourishMuted,
                        fontSize = 11.sp
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val minLat = routePoints.minOf { it.lat }
                        val maxLat = routePoints.maxOf { it.lat }
                        val minLng = routePoints.minOf { it.lng }
                        val maxLng = routePoints.maxOf { it.lng }
                        val latSpan = (maxLat - minLat).coerceAtLeast(1e-5)
                        val lngSpan = (maxLng - minLng).coerceAtLeast(1e-5)

                        val path = Path()
                        val coords = routePoints.map { pt ->
                            val nx = ((pt.lng - minLng) / lngSpan).toFloat()
                            val ny = (1.0 - (pt.lat - minLat) / latSpan).toFloat()
                            Offset(nx * size.width, ny * size.height)
                        }
                        coords.forEachIndexed { idx, offset ->
                            if (idx == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                        }
                        drawPath(
                            path = path,
                            color = NourishElectricTeal,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = NourishNeonMint, radius = 5.dp.toPx(), center = coords.first())
                        drawCircle(color = NourishPapaya, radius = 5.dp.toPx(), center = coords.last())
                    }
                }
            }
        }
    }
}
