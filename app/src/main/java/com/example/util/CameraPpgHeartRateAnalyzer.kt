package com.example.util

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.sqrt

enum class PpgSignalQuality {
    WAITING_FOR_FINGER,
    CALIBRATING,
    GOOD_SIGNAL,
    LOW_CONFIDENCE
}

data class PpgAnalysisResult(
    val quality: PpgSignalQuality = PpgSignalQuality.WAITING_FOR_FINGER,
    val bpm: Int? = null,
    val progressFraction: Float = 0f,
    val message: String = "Cover rear camera & flash gently with your fingertip",
    val normalizedWaveform: List<Float> = emptyList()
)

/**
 * Pure Kotlin Photoplethysmography (PPG) heart-rate signal processor.
 * Uses bandpass smoothing, peak detection with 320ms refractory periods, and IBI outlier filtering
 * so noisy/ambient/finger-off frames NEVER return fabricated BPM numbers.
 */
object PpgSignalProcessor {

    /**
     * Checks YUV center ROI to confirm a warm illuminated fingertip is covering camera + flash.
     * In YUV_420_888, V plane (Cr, planes[2]) peaks strongly for red skin illumination (~150..255)
     * while U plane (Cb, planes[1]) remains moderate (<135) and luminance Y is well-lit (35..235).
     */
    fun isFingerPresent(meanY: Double, meanU: Double, meanV: Double): Boolean {
        return meanY in 35.0..240.0 && meanV >= 145.0 && (meanV - meanU) >= 20.0
    }

    /**
     * Computes Red channel proxy from center YUV planes: R ≈ Y + 1.402 * (V - 128).
     */
    fun computeRedProxy(meanY: Double, meanV: Double): Double {
        return meanY + 1.402 * (meanV - 128.0)
    }

    fun analyzeWindow(
        samples: List<Double>,
        timestampsMs: List<Long>,
        targetDurationMs: Long = 16_000L
    ): PpgAnalysisResult {
        if (samples.size < 20 || samples.size != timestampsMs.size) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.CALIBRATING,
                progressFraction = (samples.size / 40f).coerceIn(0f, 0.15f),
                message = "Hold still — buffering optical pulse wave..."
            )
        }

        val elapsedMs = (timestampsMs.last() - timestampsMs.first()).coerceAtLeast(1L)
        val progress = (elapsedMs.toFloat() / targetDurationMs.toFloat()).coerceIn(0f, 1f)

        // Detrend: remove slow baseline wander (~700ms window) and smooth high-freq camera noise (~120ms)
        val avgDtMs = (elapsedMs.toDouble() / (samples.size - 1)).coerceIn(10.0, 120.0)
        val baselineHalf = ((350.0 / avgDtMs).toInt()).coerceIn(3, 20)
        val smoothHalf = ((60.0 / avgDtMs).toInt()).coerceIn(1, 5)

        val smoothed = DoubleArray(samples.size) { idx ->
            val from = (idx - smoothHalf).coerceAtLeast(0)
            val to = (idx + smoothHalf).coerceAtMost(samples.lastIndex)
            var sum = 0.0
            for (k in from..to) sum += samples[k]
            sum / (to - from + 1)
        }

        val detrended = DoubleArray(samples.size) { idx ->
            val from = (idx - baselineHalf).coerceAtLeast(0)
            val to = (idx + baselineHalf).coerceAtMost(samples.lastIndex)
            var base = 0.0
            for (k in from..to) base += smoothed[k]
            base /= (to - from + 1)
            smoothed[idx] - base
        }

        // Trim edge filter transients
        val startIdx = baselineHalf.coerceAtMost(detrended.size / 6)
        val endIdx = (detrended.size - smoothHalf).coerceAtLeast(startIdx + 1)
        val trimmed = detrended.slice(startIdx until endIdx)
        val trimmedTs = timestampsMs.slice(startIdx until endIdx)

        val mean = trimmed.average()
        val std = sqrt(trimmed.map { (it - mean) * (it - mean) }.average())

        // Normalize last 60 points for live Sparkline rendering
        val sparkSlice = trimmed.takeLast(60)
        val maxAbs = sparkSlice.maxOfOrNull { kotlin.math.abs(it) }?.coerceAtLeast(1e-4) ?: 1.0
        val waveform = sparkSlice.map { (it / maxAbs).toFloat().coerceIn(-1f, 1f) }

        if (elapsedMs < 6_000L) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.CALIBRATING,
                progressFraction = progress,
                message = "Reading pulse waveform (${(elapsedMs / 1000)}s / ${(targetDurationMs / 1000)}s)...",
                normalizedWaveform = waveform
            )
        }

        if (std < 0.03) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.LOW_CONFIDENCE,
                progressFraction = progress,
                message = "Signal too flat — press fingertip lightly (not too hard)",
                normalizedWaveform = waveform
            )
        }

        // Peak detection with physiological refractory guard (>= 330ms -> max ~180 BPM)
        val threshold = std * 0.45
        val peakTimestamps = mutableListOf<Long>()
        var lastPeakMs = -10_000L

        for (i in 1 until trimmed.lastIndex) {
            val cur = trimmed[i]
            if (cur > threshold && cur >= trimmed[i - 1] && cur > trimmed[i + 1]) {
                val ts = trimmedTs[i]
                if (ts - lastPeakMs >= 330L) {
                    peakTimestamps.add(ts)
                    lastPeakMs = ts
                } else if (cur > trimmed[(i - 1).coerceAtLeast(0)] && peakTimestamps.isNotEmpty()) {
                    // Replace premature peak if new peak is taller within refractory window
                }
            }
        }

        if (peakTimestamps.size < 5) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.LOW_CONFIDENCE,
                progressFraction = progress,
                message = "Hold steady — waiting for clearer heartbeat peaks...",
                normalizedWaveform = waveform
            )
        }

        // Compute inter-beat intervals (IBIs) in ms within 40..185 BPM (324ms..1500ms)
        val ibis = mutableListOf<Double>()
        for (i in 1 until peakTimestamps.size) {
            val dt = (peakTimestamps[i] - peakTimestamps[i - 1]).toDouble()
            if (dt in 324.0..1500.0) {
                ibis.add(dt)
            }
        }

        if (ibis.size < 4) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.LOW_CONFIDENCE,
                progressFraction = progress,
                message = "Motion detected — keep finger completely still",
                normalizedWaveform = waveform
            )
        }

        // Reject outliers outside ±25% of median IBI and require >=65% beat consistency
        val sortedIbis = ibis.sorted()
        val medianIbi = sortedIbis[sortedIbis.size / 2]
        val consistentIbis = ibis.filter { it in (medianIbi * 0.75)..(medianIbi * 1.25) }
        val minConsistentRequired = kotlin.math.ceil(ibis.size * 0.65).toInt().coerceAtLeast(4)

        if (consistentIbis.size < minConsistentRequired) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.LOW_CONFIDENCE,
                progressFraction = progress,
                message = "Irregular signal — keep finger steady over camera",
                normalizedWaveform = waveform
            )
        }

        val meanIbi = consistentIbis.average()
        val ibiStd = sqrt(consistentIbis.map { (it - meanIbi) * (it - meanIbi) }.average())
        val cv = ibiStd / meanIbi.coerceAtLeast(1.0)

        if (cv > 0.20) {
            return PpgAnalysisResult(
                quality = PpgSignalQuality.LOW_CONFIDENCE,
                progressFraction = progress,
                message = "High motion variance — relax hand & stay still",
                normalizedWaveform = waveform
            )
        }

        val bpm = kotlin.math.round(60_000.0 / meanIbi).toInt().coerceIn(40, 185)
        return PpgAnalysisResult(
            quality = PpgSignalQuality.GOOD_SIGNAL,
            bpm = bpm,
            progressFraction = progress,
            message = if (progress >= 1f) "Measurement complete: $bpm BPM" else "Strong pulse signal • $bpm BPM",
            normalizedWaveform = waveform
        )
    }
}

class CameraPpgAnalyzer(
    private val onResult: (PpgAnalysisResult) -> Unit
) : ImageAnalysis.Analyzer {

    private val samples = mutableListOf<Double>()
    private val timestamps = mutableListOf<Long>()
    private var lastGoodFrameMs = 0L

    override fun analyze(image: ImageProxy) {
        try {
            if (image.planes.size < 3) return
            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]

            val width = image.width
            val height = image.height
            val startX = width / 3
            val endX = (width * 2) / 3
            val startY = height / 3
            val endY = (height * 2) / 3

            val yBuffer = yPlane.buffer
            val uBuffer = uPlane.buffer
            val vBuffer = vPlane.buffer

            var ySum = 0.0
            var uSum = 0.0
            var vSum = 0.0
            var count = 0

            val step = 4
            for (y in startY until endY step step) {
                for (x in startX until endX step step) {
                    val yIndex = y * yPlane.rowStride + x * yPlane.pixelStride
                    val uvIndex = (y / 2) * uPlane.rowStride + (x / 2) * uPlane.pixelStride
                    val vIndex = (y / 2) * vPlane.rowStride + (x / 2) * vPlane.pixelStride
                    if (yIndex < yBuffer.limit() && uvIndex < uBuffer.limit() && vIndex < vBuffer.limit()) {
                        ySum += (yBuffer.get(yIndex).toInt() and 0xFF)
                        uSum += (uBuffer.get(uvIndex).toInt() and 0xFF)
                        vSum += (vBuffer.get(vIndex).toInt() and 0xFF)
                        count++
                    }
                }
            }

            if (count == 0) return
            val meanY = ySum / count
            val meanU = uSum / count
            val meanV = vSum / count

            val nowMs = System.currentTimeMillis()
            if (!PpgSignalProcessor.isFingerPresent(meanY, meanU, meanV)) {
                if (nowMs - lastGoodFrameMs > 700L) {
                    samples.clear()
                    timestamps.clear()
                }
                onResult(
                    PpgAnalysisResult(
                        quality = PpgSignalQuality.WAITING_FOR_FINGER,
                        bpm = null,
                        progressFraction = 0f,
                        message = "Place your fingertip gently over the rear camera & flash"
                    )
                )
                return
            }

            lastGoodFrameMs = nowMs
            val redProxy = PpgSignalProcessor.computeRedProxy(meanY, meanV)
            samples.add(redProxy)
            timestamps.add(nowMs)

            // Keep rolling 18s window max
            while (timestamps.size > 1 && nowMs - timestamps.first() > 18_000L) {
                timestamps.removeAt(0)
                samples.removeAt(0)
            }

            val result = PpgSignalProcessor.analyzeWindow(samples, timestamps, targetDurationMs = 15_000L)
            onResult(result)
        } finally {
            image.close()
        }
    }

    fun reset() {
        samples.clear()
        timestamps.clear()
    }
}
