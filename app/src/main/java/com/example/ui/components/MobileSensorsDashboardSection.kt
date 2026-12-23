package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishWarmCoral
import com.example.ui.theme.bouncyClickable
import com.example.util.SleepWindowSummary
import java.util.Locale

/**
 * Series Hardware Sensor Vitals Hub for phone-only telemetry:
 *  1. Outdoor Walk / Run (GPS + Barometer)
 *  2. Resting Heart Rate (Rear Camera PPG + Flash)
 *  3. Breathing Rate (Chest Accelerometer)
 *  4. Overnight Sleep Window (Health Connect or Bedtime->Wake tracker)
 */
@Composable
fun MobileSensorsDashboardSection(
    measuredPulseBpm: Int?,
    measuredRespiratoryBpm: Int?,
    outdoorDistanceKmText: String,
    activeMinutes: Int,
    sleepHoursMeasured: Double?,
    sleepWindowSummary: SleepWindowSummary?,
    isBedtimeActive: Boolean,
    bedtimeStartLabel: String?,
    isReadOnly: Boolean = false,
    onOpenOutdoorSession: () -> Unit,
    onOpenCameraPulseScan: () -> Unit,
    onOpenBreathingScan: () -> Unit,
    onToggleBedtimeWindow: () -> Unit
) {
    NourishMotionSection {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                text = "HARDWARE BIOMETRICS",
                color = NourishGold,
                style = NourishEditorialEyebrow
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "Phone Sensor Vitals",
                color = NourishOat,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (isReadOnly) "Historical date · Read-only snapshot" else "Direct mobile hardware telemetry · Zero synthetic estimates",
                color = NourishMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }

        SensorSeriesCard(
            title = "Walk / Run GPS",
            icon = Icons.Default.DirectionsRun,
            accentColor = NourishElectricTeal,
            primaryValue = outdoorDistanceKmText,
            subtitle = if (activeMinutes > 0) "$activeMinutes active min today" else "Tap to track pace & elev.",
            actionBadge = if (isReadOnly) "Locked" else "Start",
            onClick = onOpenOutdoorSession,
            modifier = Modifier.fillMaxWidth().testTag("sensor_tile_gps")
        )

        SensorSeriesCard(
            title = "Camera Pulse",
            icon = Icons.Default.Favorite,
            accentColor = NourishWarmCoral,
            primaryValue = measuredPulseBpm?.let { "$it BPM" } ?: "Not scanned",
            subtitle = if (measuredPulseBpm != null) "Tap to re-measure PPG" else "15s finger-on-flash check",
            actionBadge = if (isReadOnly) "Locked" else "Scan",
            onClick = onOpenCameraPulseScan,
            modifier = Modifier.fillMaxWidth().testTag("sensor_tile_ppg")
        )

        SensorSeriesCard(
            title = "Breathing Rate",
            icon = Icons.Default.Air,
            accentColor = NourishMint,
            primaryValue = measuredRespiratoryBpm?.let { "$it br/min" } ?: "Not measured",
            subtitle = if (measuredRespiratoryBpm != null) "Chest accel verified" else "22s chest rest check",
            actionBadge = if (isReadOnly) "Locked" else "Measure",
            onClick = onOpenBreathingScan,
            modifier = Modifier.fillMaxWidth().testTag("sensor_tile_breathing")
        )

        val sleepPrimary = when {
            isBedtimeActive -> "Sleeping..."
            sleepHoursMeasured != null && sleepHoursMeasured > 0.0 ->
                String.format(Locale.getDefault(), "%.1f hrs", sleepHoursMeasured)
            sleepWindowSummary != null ->
                String.format(Locale.getDefault(), "%.1f hrs", sleepWindowSummary.durationHours)
            else -> "No log yet"
        }
        val sleepSub = when {
            isBedtimeActive -> "Started ${bedtimeStartLabel ?: "tonight"} · Tap on wake"
            sleepWindowSummary != null -> "${sleepWindowSummary.bedtimeLabel} → ${sleepWindowSummary.wakeTimeLabel}"
            sleepHoursMeasured != null -> "Health Connect sleep sync"
            else -> "Tap Bedtime before sleep"
        }
        SensorSeriesCard(
            title = "Sleep Window",
            icon = Icons.Default.Bedtime,
            accentColor = NourishGold,
            primaryValue = sleepPrimary,
            subtitle = sleepSub,
            actionBadge = if (isReadOnly) "Locked" else if (isBedtimeActive) "Wake" else "Bedtime",
            onClick = onToggleBedtimeWindow,
            modifier = Modifier.fillMaxWidth().testTag("sensor_tile_sleep")
        )
    }
    }
}

@Composable
private fun SensorSeriesCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    primaryValue: String,
    subtitle: String,
    actionBadge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLiveReading = !primaryValue.contains("Not") && !primaryValue.contains("No ")
    val isActiveSession = primaryValue.contains("...")
    val borderColor by animateColorAsState(
        targetValue = if (isActiveSession) accentColor.copy(alpha = 0.55f) else NourishLine,
        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
        label = "sensor_card_border"
    )
    Row(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NourishCard)
            .border(0.75.dp, borderColor, RoundedCornerShape(18.dp))
            .bouncyClickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(0.75.dp, accentColor.copy(alpha = if (isLiveReading) 0.42f else 0.24f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        color = NourishOat,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActiveSession) {
                        LiveMotionBeacon(color = accentColor, size = 5.dp)
                    } else if (isLiveReading) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.85f))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = if (!isLiveReading) accentColor.copy(alpha = 0.90f) else NourishMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            val badgeBorder by animateColorAsState(
                targetValue = accentColor.copy(alpha = 0.45f),
                animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                label = "sensor_badge_border"
            )
            Text(
                text = primaryValue,
                color = NourishOat,
                style = NourishMonoMetric.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isActiveSession) accentColor.copy(alpha = 0.16f) else NourishDeep2)
                    .border(0.75.dp, badgeBorder, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = actionBadge,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
