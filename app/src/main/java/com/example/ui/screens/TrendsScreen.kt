package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.NourishRepository
import com.example.ui.theme.NourishLine
import com.example.ui.theme.bouncyClickable
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.IlluminatedPillBadge
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishSaffron
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.ui.theme.rememberBreathingScale
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun TrendsScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit = {}
) {
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)
    val recentMeals by repository.observeRecentMeals(30).collectAsState(initial = emptyList())
    val recentDailyLogs by repository.observeRecentDailyLogs(14).collectAsState(initial = emptyList())

    var rangeDays by remember { mutableIntStateOf(7) }
    var selectedMetric by remember { mutableStateOf("Rhythm") }
    val metricOptions = remember { listOf("Rhythm", "Calories", "Water", "Steps", "Sleep") }

    val rangeDates = remember(rangeDays) { DateUtils.lastNDays(rangeDays) }
    val rangeLabels = remember(rangeDates, rangeDays) {
        if (rangeDays == 7) rangeDates.map { DateUtils.formatShortDayName(it) }
        else rangeDates.map { it.takeLast(2) }
    }
    val logsByDate = remember(recentDailyLogs) { recentDailyLogs.associateBy { it.date } }
    val mealsByDate = remember(recentMeals) { recentMeals.groupBy { it.date } }
    val waterTarget = (userProfile?.dailyWaterTargetMl ?: 2500L).coerceAtLeast(1L)
    var selectedDayIndex by remember(rangeDays) { mutableIntStateOf((rangeDays - 1).coerceAtLeast(0)) }

    val weeklyAdherence = remember(rangeDates, logsByDate, mealsByDate, waterTarget) {
        rangeDates.map { dateKey ->
            val log = logsByDate[dateKey]
            val dayMeals = mealsByDate[dateKey].orEmpty()
            var score = 0f
            if (dayMeals.isNotEmpty()) score += 0.35f
            if ((log?.waterMl ?: 0L) > 0L) {
                score += (0.30f * ((log?.waterMl ?: 0L).toFloat() / waterTarget.toFloat()).coerceIn(0f, 1f))
            }
            if ((log?.steps ?: 0L) > 0L) {
                score += (0.20f * ((log?.steps ?: 0L).toFloat() / 8000f).coerceIn(0f, 1f))
            }
            if ((log?.sleepHours ?: 0.0) > 0.0) {
                score += (0.15f * ((log?.sleepHours ?: 0.0).toFloat() / 8f).coerceIn(0f, 1f))
            }
            score.coerceIn(0f, 1f)
        }
    }

    val metricRawValues = remember(rangeDates, selectedMetric, weeklyAdherence, logsByDate, mealsByDate) {
        when (selectedMetric) {
            "Calories" -> rangeDates.map { mealsByDate[it].orEmpty().sumOf { m -> m.calories }.toFloat() }
            "Water" -> rangeDates.map { (logsByDate[it]?.waterMl ?: 0L).toFloat() }
            "Steps" -> rangeDates.map { (logsByDate[it]?.steps ?: 0L).toFloat() }
            "Sleep" -> rangeDates.map { (logsByDate[it]?.sleepHours ?: 0.0).toFloat() }
            else -> weeklyAdherence
        }
    }
    val metricMax = remember(metricRawValues, selectedMetric, waterTarget) {
        when (selectedMetric) {
            "Rhythm" -> 1f
            "Calories" -> (metricRawValues.maxOrNull() ?: 0f).coerceAtLeast(1800f)
            "Water" -> (metricRawValues.maxOrNull() ?: 0f).coerceAtLeast(waterTarget.toFloat())
            "Steps" -> (metricRawValues.maxOrNull() ?: 0f).coerceAtLeast(8000f)
            "Sleep" -> (metricRawValues.maxOrNull() ?: 0f).coerceAtLeast(8f)
            else -> 1f
        }
    }
    val metricNormalized = remember(metricRawValues, metricMax) {
        metricRawValues.map { (it / metricMax).coerceIn(0f, 1f) }
    }
    val activeTrendDays = weeklyAdherence.filter { it > 0f }
    val overallPercent = if (activeTrendDays.isNotEmpty()) {
        (activeTrendDays.average() * 100).toInt().coerceIn(0, 100)
    } else 0

    val stepLogs = recentDailyLogs.filter { it.steps > 0L }
    val avgSteps = if (stepLogs.isNotEmpty()) stepLogs.map { it.steps }.average().toLong() else 0L

    val sleepLogs = recentDailyLogs.filter { it.sleepHours > 0.0 }
    val avgSleep = if (sleepLogs.isNotEmpty()) sleepLogs.map { it.sleepHours }.average() else 0.0

    val loggedMealDays = mealsByDate.keys.size
    val totalRecentMeals = recentMeals.size

    val reflectionBreath = rememberBreathingScale(minScale = 0.94f, maxScale = 1.07f, durationMillis = 2200)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .padding(bottom = 112.dp)
        ) {
            EditorialSectionHeader(
                eyebrow = "NOTICE THE PATTERNS",
                title = "Progress is a pattern,\nnot a score.",
                subtitle = "Explore real patterns across food, hydration, movement, and rest from your synced logs.",
                eyebrowColor = NourishSaffron
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Weekly Consistency Chart Slab
            val animatedOverallPct = rememberAnimatedInt(target = overallPercent)
            NourishMotionSection(delayMillis = 30) {
                TonalBentoTile(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishNeonMint.copy(alpha = 0.25f),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rangeDays}-DAY ${selectedMetric.uppercase()}",
                                    color = NourishMint,
                                    style = NourishEditorialEyebrow
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (selectedMetric == "Rhythm") "Consistency Overview" else "$selectedMetric Trend",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NourishDeep)
                                    .border(0.75.dp, NourishLine, CircleShape)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(7, 14).forEach { days ->
                                    val sel = rangeDays == days
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) NourishNeonMint else Color.Transparent)
                                            .bouncyClickable { rangeDays = days }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${days}D",
                                            color = if (sel) NourishDeep else NourishMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Interactive Metric Selector Pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            metricOptions.forEach { metric ->
                                val isSel = selectedMetric == metric
                                val bg by animateColorAsState(
                                    targetValue = if (isSel) NourishElectricTeal.copy(alpha = 0.20f) else NourishDeep.copy(alpha = 0.6f),
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "trend_metric_bg_$metric"
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .border(
                                            0.75.dp,
                                            if (isSel) NourishElectricTeal.copy(alpha = 0.65f) else NourishLine,
                                            CircleShape
                                        )
                                        .bouncyClickable { selectedMetric = metric }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = metric,
                                        color = if (isSel) NourishOat else NourishMuted,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bar Chart
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (rangeDays == 14) 2.dp else 4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val safeSelIdx = selectedDayIndex.coerceIn(0, rangeLabels.lastIndex)
                            rangeLabels.forEachIndexed { index, day ->
                                val ratio = metricNormalized[index]
                                val rawVal = metricRawValues[index]
                                val isSelected = safeSelIdx == index
                                val displayHeightRatio = rememberAnimatedProgress(target = ratio.coerceAtLeast(0.08f))
                                val dayBg by animateColorAsState(
                                    targetValue = if (isSelected) NourishDeep.copy(alpha = 0.65f) else Color.Transparent,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "trend_day_bg_$index"
                                )
                                val dayTextColor by animateColorAsState(
                                    targetValue = if (isSelected) NourishOat else NourishMuted,
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "trend_day_text_$index"
                                )
                                val barWidth by animateDpAsState(
                                    targetValue = if (rangeDays == 14) (if (isSelected) 12.dp else 8.dp) else (if (isSelected) 20.dp else 14.dp),
                                    animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                                    label = "trend_bar_width_$index"
                                )
                                val showValueLabel = rangeDays == 7 || isSelected
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(dayBg)
                                        .bouncyClickable { selectedDayIndex = index }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (!showValueLabel) "" else when (selectedMetric) {
                                            "Rhythm" -> "${(rawVal * 100).toInt()}%"
                                            "Calories" -> "${rawVal.toInt()}"
                                            "Water" -> if (rawVal >= 1000f) String.format(Locale.US, "%.1fL", rawVal / 1000f) else "${rawVal.toInt()}"
                                            "Steps" -> if (rawVal >= 1000f) String.format(Locale.US, "%.1fk", rawVal / 1000f) else "${rawVal.toInt()}"
                                            "Sleep" -> String.format(Locale.US, "%.1f", rawVal)
                                            else -> ""
                                        },
                                        color = if (isSelected || ratio >= 0.75f) NourishNeonMint else NourishMuted,
                                        style = NourishMonoMetric.copy(fontSize = if (rangeDays == 14) 8.sp else 9.sp, fontWeight = FontWeight.SemiBold),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(barWidth)
                                            .height((84 * displayHeightRatio).dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (ratio >= 0.75f || isSelected) {
                                                    Brush.verticalGradient(listOf(NourishNeonMint, NourishElectricTeal))
                                                } else if (ratio > 0f) {
                                                    Brush.verticalGradient(listOf(NourishMint.copy(alpha = 0.7f), NourishElectricTeal.copy(alpha = 0.25f)))
                                                } else {
                                                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f)))
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = day,
                                        color = dayTextColor,
                                        fontSize = if (rangeDays == 14) 8.sp else 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        val safeSelIdx = selectedDayIndex.coerceIn(0, rangeDates.lastIndex)
                        val selectedDateKey = rangeDates[safeSelIdx]
                        val selectedLog = logsByDate[selectedDateKey]
                        val selectedDayMeals = mealsByDate[selectedDateKey].orEmpty()
                        val selectedKcal = rememberAnimatedInt(target = selectedDayMeals.sumOf { it.calories }.toInt())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(NourishDeep.copy(alpha = 0.75f))
                                .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${DateUtils.formatShortDayName(selectedDateKey)} • $selectedDateKey",
                                    color = NourishMint,
                                    style = NourishMonoMetric.copy(fontSize = 10.sp)
                                )
                                Text(
                                    text = "$selectedKcal kcal · ${selectedLog?.waterMl ?: 0} ml · ${selectedLog?.steps ?: 0} steps · ${String.format(Locale.US, "%.1f", selectedLog?.sleepHours ?: 0.0)}h sleep",
                                    color = NourishOat,
                                    style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Nutri's Smart Weekly Reflection
            NourishMotionSection(delayMillis = 90) {
                TonalBentoTile(
                    modifier = Modifier.fillMaxWidth(),
                    surfaceColor = NourishCard,
                    borderColor = NourishGold.copy(alpha = 0.28f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer {
                                    scaleX = reflectionBreath
                                    scaleY = reflectionBreath
                                }
                                .clip(CircleShape)
                                .background(NourishGold.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = NourishGold, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveMotionBeacon(color = NourishGold, size = 5.dp)
                                Text(
                                    text = "NUTRI'S WEEKLY REFLECTION",
                                    color = NourishGold,
                                    style = NourishEditorialEyebrow
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    overallPercent >= 70 -> "Steady, sustainable rhythm"
                                    overallPercent > 0 -> "Building daily momentum"
                                    else -> "Ready to track your rhythm"
                                },
                                color = NourishOat,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (totalRecentMeals > 0 || stepLogs.isNotEmpty() || sleepLogs.isNotEmpty()) {
                                    "You logged $totalRecentMeals meal(s) across $loggedMealDays day(s) and recorded ${stepLogs.size} active day(s) of movement."
                                } else {
                                    "Log meals, water intake, steps, and sleep duration over a few days to unlock personalized weekly patterns."
                                },
                                color = NourishMuted,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            NourishMotionSection(delayMillis = 150) {
                Column {
                    Text(
                        text = "LONGITUDINAL PILLARS",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 3 Insight Pillars inside unified HairlineLedgerContainer
                    HairlineLedgerContainer(
                        cornerRadius = 20.dp
                    ) {
                        InsightLedgerRow(
                            icon = Icons.Default.Restaurant,
                            title = "Nutrition Patterns",
                            desc = if (totalRecentMeals > 0) {
                                "Average ${(recentMeals.sumOf { it.calories } / loggedMealDays.coerceAtLeast(1))} kcal/day across $loggedMealDays logged day(s) ($totalRecentMeals total meals)."
                            } else {
                                "No recent meals logged yet. Add meals on the Dashboard or Food Scanner to track meal balance."
                            },
                            badge = if (totalRecentMeals > 0) "LOGGED" else "PENDING",
                            actionLabel = "Open Food Diary →",
                            onAction = { onNavigate("tracker") }
                        )
                        HairlineDivider()
                        InsightLedgerRow(
                            icon = Icons.Default.DirectionsWalk,
                            title = "Movement Rhythm",
                            desc = if (avgSteps > 0L) {
                                "Average %,d steps per day across %d synced day(s).".format(Locale.getDefault(), avgSteps, stepLogs.size)
                            } else {
                                "No step logs recorded yet. Connect Health Connect or walk with the step sensor to sync movement."
                            },
                            badge = if (avgSteps > 0L) "SYNCED" else "NO DATA",
                            actionLabel = "Open Activity →",
                            onAction = { onNavigate("activity") }
                        )
                        HairlineDivider()
                        InsightLedgerRow(
                            icon = Icons.Default.NightsStay,
                            title = "Rest & Recovery",
                            desc = if (avgSleep > 0.0) {
                                "Average %.1f hours of sleep per night across %d recorded night(s).".format(Locale.getDefault(), avgSleep, sleepLogs.size)
                            } else {
                                "No sleep logs recorded yet. Record your rest duration on the Sleep screen."
                            },
                            badge = if (avgSleep >= 7.0) "RESTORATIVE" else if (avgSleep > 0.0) "MONITOR" else "NO DATA",
                            actionLabel = "Open Sleep →",
                            onAction = { onNavigate("sleep") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightLedgerRow(
    icon: ImageVector,
    title: String,
    desc: String,
    badge: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable { onAction() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NourishMint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = NourishMint, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, color = NourishOat, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(NourishDeep)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    color = NourishMint,
                    style = NourishMonoMetric.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(text = desc, color = NourishMuted, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = actionLabel,
            color = NourishGold,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
