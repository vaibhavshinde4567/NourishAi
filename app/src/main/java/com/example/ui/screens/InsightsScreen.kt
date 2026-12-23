package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.NourishRepository
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HairlineLedgerContainer
import com.example.ui.components.LiveMotionBeacon
import com.example.ui.components.NourishAmbientBackdrop
import com.example.ui.components.TonalBentoTile
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSaffron
import com.example.ui.theme.NourishMotionSection
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.pressScale
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberAnimatedProgress
import com.example.util.ClinicalPdfReportGenerator
import com.example.util.ClinicalReportData
import com.example.util.DateUtils
import com.example.util.GeneratedPdfResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InsightsScreen(
    repository: NourishRepository,
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recentMeals by repository.observeRecentMeals(60).collectAsState(initial = emptyList())
    val recentDailyLogs by repository.observeRecentDailyLogs(60).collectAsState(initial = emptyList())
    val medications by repository.observeMedications().collectAsState(initial = emptyList())
    val todayReport by repository.observeMorningReport(DateUtils.todayString()).collectAsState(initial = null)
    val userProfile by repository.observeUserProfile().collectAsState(initial = null)

    var timeframe by remember { mutableStateOf("Weekly") }
    val daysCount = if (timeframe == "Weekly") 7 else 30
    val periodDatesList = remember(daysCount) { DateUtils.lastNDays(daysCount) }
    val periodDates = remember(periodDatesList) { periodDatesList.toSet() }
    val filteredMeals = remember(recentMeals, periodDates) {
        recentMeals.filter { it.date in periodDates }
    }
    val filteredLogs = remember(recentDailyLogs, periodDates) {
        recentDailyLogs.filter { it.date in periodDates }
    }

    var isGeneratingPdf by remember { mutableStateOf(false) }
    var lastPdfResult by remember { mutableStateOf<GeneratedPdfResult?>(null) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val totalLoggedCalories = filteredMeals.sumOf { it.calories }
    val totalProtein = filteredMeals.sumOf { it.proteinGrams }
    val totalCarbs = filteredMeals.sumOf { it.carbsGrams }
    val totalFat = filteredMeals.sumOf { it.fatGrams }

    val distinctDaysWithMeals = filteredMeals.map { it.date }.distinct().size
    val avgDailyCalories = if (distinctDaysWithMeals > 0) (totalLoggedCalories / distinctDaysWithMeals) else 0L
    val avgDailyProtein = if (distinctDaysWithMeals > 0) (totalProtein.toDouble() / distinctDaysWithMeals) else 0.0
    val avgDailyCarbs = if (distinctDaysWithMeals > 0) (totalCarbs.toDouble() / distinctDaysWithMeals) else 0.0
    val avgDailyFat = if (distinctDaysWithMeals > 0) (totalFat.toDouble() / distinctDaysWithMeals) else 0.0

    val nutritionTargets = remember(userProfile) {
        com.example.util.ProfileMetabolicCalculator.computeDailyNutritionTargets(userProfile)
    }
    val calorieTarget = userProfile?.dailyCalorieTarget?.takeIf { it > 0L } ?: nutritionTargets.calorieTargetKcal
    val adherencePercent = if (filteredMeals.isEmpty() || calorieTarget <= 0L) {
        null
    } else {
        val diff = kotlin.math.abs(avgDailyCalories - calorieTarget)
        (100 - (diff * 100 / calorieTarget)).toInt().coerceIn(0, 100)
    }

    val stepLogs = filteredLogs.filter { it.steps > 0L }
    val avgSteps = if (stepLogs.isNotEmpty()) stepLogs.map { it.steps }.average().toLong() else null
    val hrValues = filteredLogs.mapNotNull { it.pulseBpm }.filter { it > 0 }
    val avgHr = if (hrValues.isNotEmpty()) hrValues.average().toInt() else null
    val sleepLogs = filteredLogs.filter { it.sleepHours > 0.0 }
    val avgSleep = if (sleepLogs.isNotEmpty()) sleepLogs.map { it.sleepHours }.average() else null

    val last7Dates = remember { DateUtils.lastNDays(7) }
    val dateCaloriesMap = remember(recentMeals) {
        recentMeals.groupBy { it.date }.mapValues { entry -> entry.value.sumOf { it.calories } }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .padding(bottom = 110.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveMotionBeacon(color = NourishElectricTeal, size = 6.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ANALYTICS & CLINICAL EXPORT",
                        color = NourishElectricTeal,
                        style = NourishEditorialEyebrow
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Health Insights & Reports",
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Verified historical summaries from your logged meals, Health Connect syncs, and validated biometrics.",
                    color = NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Segmented Timeframe Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(NourishDeep2)
                    .border(0.75.dp, NourishLine, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Weekly", "Monthly").forEach { tab ->
                    val isSelected = timeframe == tab
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) NourishNeonMint else Color.Transparent,
                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                        label = "insights_tab_bg"
                    )
                    val pillText by animateColorAsState(
                        targetValue = if (isSelected) NourishDarkText else NourishOat,
                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                        label = "insights_tab_text"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(pillBg)
                            .bouncyClickable {
                                timeframe = tab
                                lastPdfResult = null
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$tab (${if (tab == "Weekly") "7d" else "30d"})",
                            color = pillText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val animatedAdherence = rememberAnimatedProgress(target = (adherencePercent ?: 0) / 100f)
            val animatedAdherencePct = rememberAnimatedInt(target = adherencePercent ?: 0)

            // Caloric Adherence Hero (Matte Forest Slab)
            NourishMotionSection(delayMillis = 30) {
                TonalBentoTile(
                    surfaceColor = NourishForestSlab,
                    borderColor = NourishNeonMint.copy(alpha = 0.28f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CALORIE TARGET ALIGNMENT",
                                    color = NourishMint,
                                    style = NourishEditorialEyebrow
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (adherencePercent != null) "$animatedAdherencePct% On-Target" else "No Meals Logged",
                                    color = NourishOat,
                                    style = if (adherencePercent != null) NourishMonoMetric.copy(fontSize = 26.sp) else MaterialTheme.typography.headlineMedium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(NourishDeep.copy(alpha = 0.72f))
                                    .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (filteredMeals.isNotEmpty()) "COMPUTED" else "UNAVAILABLE",
                                    color = NourishNeonMint,
                                    style = NourishEditorialEyebrow.copy(fontSize = 9.sp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { animatedAdherence },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = NourishNeonMint,
                            trackColor = NourishDeep,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (distinctDaysWithMeals > 0) {
                                "Calculated from $distinctDaysWithMeals logged day(s) (${filteredMeals.size} meal(s), avg $avgDailyCalories kcal vs $calorieTarget kcal goal)."
                            } else {
                                "Log meals in your food diary to compute calorie target alignment for this $timeframe window."
                            },
                            color = NourishMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Calorie Intake Trend
            NourishMotionSection(delayMillis = 90) {
                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishLine,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CALORIC INTAKE (LAST 7 DAYS)",
                                color = NourishSaffron,
                                style = NourishEditorialEyebrow
                            )
                            Text(
                                text = "Target: $calorieTarget kcal",
                                color = NourishMuted,
                                style = NourishMonoMetric.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            last7Dates.forEach { dateKey ->
                                val cals = dateCaloriesMap[dateKey] ?: 0L
                                val barFraction = if (calorieTarget > 0) {
                                    (cals.toFloat() / (calorieTarget * 1.2f)).coerceIn(0.08f, 1f)
                                } else 0.1f
                                val animatedBarFraction = rememberAnimatedProgress(target = barFraction)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (cals > 0) {
                                        Text(
                                            text = "$cals",
                                            color = NourishMint,
                                            style = NourishMonoMetric.copy(fontSize = 9.sp)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height((90 * animatedBarFraction).dp)
                                            .clip(RoundedCornerShape(topStart = 99.dp, topEnd = 99.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
                                            .background(
                                                if (cals >= calorieTarget * 0.85f && cals <= calorieTarget * 1.15f)
                                                    Brush.verticalGradient(listOf(NourishNeonMint, NourishElectricTeal))
                                                else if (cals > 0)
                                                    Brush.verticalGradient(listOf(NourishGold, NourishPapaya))
                                                else
                                                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f)))
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = DateUtils.formatShortDayName(dateKey),
                                        color = NourishMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Macro Ratio Breakdown Ledger
            HairlineLedgerContainer(
                backgroundColor = NourishDeep2
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "LOGGED MACRO AVERAGES",
                        color = NourishMint,
                        style = NourishEditorialEyebrow
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MacroInsightTile(
                            title = "Protein",
                            value = if (distinctDaysWithMeals > 0) "%.1fg/d".format(avgDailyProtein) else "--",
                            recommendation = "Target: ${nutritionTargets.proteinGrams}g/d",
                            color = NourishMint,
                            modifier = Modifier.weight(1f)
                        )
                        MacroInsightTile(
                            title = "Carbs",
                            value = if (distinctDaysWithMeals > 0) "%.1fg/d".format(avgDailyCarbs) else "--",
                            recommendation = "Target: ${nutritionTargets.carbsGrams}g/d",
                            color = NourishGold,
                            modifier = Modifier.weight(1f)
                        )
                        MacroInsightTile(
                            title = "Fat",
                            value = if (distinctDaysWithMeals > 0) "%.1fg/d".format(avgDailyFat) else "--",
                            recommendation = "Target: ${nutritionTargets.fatGrams}g/d",
                            color = NourishPapaya,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Real Biometrics & Clinical Summary Card
            TonalBentoTile(
                surfaceColor = NourishDeep2,
                borderColor = NourishElectricTeal.copy(alpha = 0.28f),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MedicalServices,
                            contentDescription = null,
                            tint = NourishElectricTeal,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Synced Vitals & Care Protocols",
                            color = NourishOat,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    val stepsLine = avgSteps?.let { "• Movement: Avg %,d steps/day across %d synced day(s).".format(it, stepLogs.size) }
                        ?: "• Movement: UNAVAILABLE — Sync Health Connect or carry phone to record steps."
                    val hrLine = avgHr?.let { "• Heart Rate: Avg $it bpm across ${hrValues.size} reading(s)." }
                        ?: "• Heart Rate: UNAVAILABLE — Scan camera PPG or sync wearable."
                    val sleepLine = avgSleep?.let { "• Sleep: Avg %.1fh/night across %d log(s).".format(it, sleepLogs.size) }
                        ?: "• Sleep: UNAVAILABLE — Sync Health Connect or log rest on Sleep screen."
                    Text(
                        text = "$stepsLine\n$hrLine\n$sleepLine\n• Active Prescriptions: ${medications.size} medicine(s) on file.",
                        color = NourishMuted,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp
                    )

                    if (avgSteps == null || avgHr == null || avgSleep == null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (avgSteps == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(NourishDeep)
                                        .border(0.75.dp, NourishNeonMint.copy(alpha = 0.4f), CircleShape)
                                        .bouncyClickable { onNavigate("activity") }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Go to Activity", color = NourishNeonMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (avgHr == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(NourishDeep)
                                        .border(0.75.dp, NourishPapaya.copy(alpha = 0.4f), CircleShape)
                                        .bouncyClickable { onNavigate("dashboard") }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Measure HR", color = NourishPapaya, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (avgSleep == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(NourishDeep)
                                        .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.4f), CircleShape)
                                        .bouncyClickable { onNavigate("sleep") }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Open Sleep", color = NourishElectricTeal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    val exploreInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigate("disorders") },
                        interactionSource = exploreInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NourishDeep,
                            contentColor = NourishMint
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pressScale(exploreInteraction)
                            .border(0.75.dp, NourishMint.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Text("Explore 15 Disorder Care Protocols", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Export Real PDF Clinical Report Card
            NourishMotionSection(delayMillis = 150) {
                TonalBentoTile(
                    surfaceColor = NourishDeep2,
                    borderColor = NourishNeonMint.copy(alpha = 0.32f),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = NourishMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Clinical PDF Health Report",
                                    color = NourishOat,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Preview range: ${periodDatesList.firstOrNull() ?: "--"} to ${periodDatesList.lastOrNull() ?: "--"} (${filteredMeals.size} meals, ${filteredLogs.size} daily logs)",
                                    color = NourishMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        HairlineLedgerContainer(backgroundColor = NourishDeep, cornerRadius = 14.dp) {
                            Text(
                                text = buildString {
                                    appendLine("Included Sections:")
                                    appendLine("1. Profile & Targets (${userProfile?.dailyCalorieTarget ?: 2000} kcal/d, ${userProfile?.dailyWaterTargetMl ?: 2500} ml)")
                                    appendLine("2. Nutrition Chart & Macros (${filteredMeals.size} meals across $distinctDaysWithMeals day(s))")
                                    appendLine("3. Steps, Heart Rate, Sleep & Provenance (${filteredLogs.size} logs)")
                                    append("4. Glucose/BP Check-ins & ${medications.size} Medication(s)")
                                },
                                color = NourishMuted,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val exportInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                scope.launch {
                                    isGeneratingPdf = true
                                    pdfError = null
                                    val data = ClinicalReportData(
                                        timeframeLabel = timeframe,
                                        startDate = periodDatesList.firstOrNull() ?: DateUtils.todayString(),
                                        endDate = periodDatesList.lastOrNull() ?: DateUtils.todayString(),
                                        profile = userProfile,
                                        dailyLogs = filteredLogs,
                                        meals = filteredMeals,
                                        medications = medications,
                                        morningReports = listOfNotNull(todayReport)
                                    )
                                    val result = withContext(Dispatchers.IO) {
                                        ClinicalPdfReportGenerator.generateAndSaveReport(context, data, saveToDownloads = true)
                                    }
                                    isGeneratingPdf = false
                                    if (result.success && result.isValidPdfHeader && result.byteCount > 200) {
                                        lastPdfResult = result
                                        Toast.makeText(
                                            context,
                                            "PDF report verified & saved (${(result.byteCount / 1024).coerceAtLeast(1)} KB)",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        lastPdfResult = null
                                        pdfError = result.errorMessage ?: "PDF verification failed."
                                    }
                                }
                            },
                            enabled = !isGeneratingPdf,
                            interactionSource = exportInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NourishMint,
                                contentColor = NourishDarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .pressScale(exportInteraction, enabled = !isGeneratingPdf)
                                .testTag("export_report_button")
                        ) {
                            if (isGeneratingPdf) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NourishDarkText, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating & Verifying PDF...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            } else {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Clinical PDF ($timeframe)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        AnimatedVisibility(
                            visible = pdfError != null,
                            enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                            exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(text = pdfError ?: "", color = NourishPapaya, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        AnimatedVisibility(
                            visible = lastPdfResult?.success == true,
                            enter = fadeIn(NourishMotion.standardTween()) + expandVertically(NourishMotion.standardTween()),
                            exit = fadeOut(NourishMotion.standardTween(NourishMotion.FastMs)) + shrinkVertically(NourishMotion.standardTween(NourishMotion.FastMs))
                        ) {
                            lastPdfResult?.takeIf { it.success }?.let { pdf ->
                                Column {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Verified PDF: ${pdf.file?.name ?: "clinical_report.pdf"} (${pdf.byteCount} bytes)" +
                                            if (pdf.downloadUri != null) " • Saved to Downloads/NourishAI" else "",
                                        color = NourishNeonMint,
                                        style = NourishMonoMetric.copy(fontSize = 11.sp),
                                        modifier = Modifier.testTag("pdf_verified_status")
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val uri = pdf.shareUri ?: pdf.downloadUri ?: return@Button
                                                runCatching {
                                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                        setDataAndType(uri, "application/pdf")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(viewIntent)
                                                }.onFailure {
                                                    Toast.makeText(context, "No PDF viewer app found on device.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishNeonMint),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .border(0.75.dp, NourishLine, CircleShape)
                                        ) {
                                            Text("Open PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = {
                                                val uri = pdf.shareUri ?: pdf.downloadUri ?: return@Button
                                                runCatching {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/pdf"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        putExtra(Intent.EXTRA_SUBJECT, "Nourish AI Clinical Report ($timeframe)")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(
                                                        Intent.createChooser(shareIntent, "Share Clinical PDF")
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    )
                                                }.onFailure {
                                                    Toast.makeText(context, "Unable to open share sheet.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = NourishDeep, contentColor = NourishMint),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .border(0.75.dp, NourishLine, CircleShape)
                                        ) {
                                            Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MacroInsightTile(
    title: String,
    value: String,
    recommendation: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    TonalBentoTile(
        surfaceColor = NourishDeep,
        borderColor = color.copy(alpha = 0.25f),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
    ) {
        Column {
            Text(text = title.uppercase(), color = color, style = NourishEditorialEyebrow.copy(fontSize = 9.sp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, color = NourishOat, style = NourishMonoMetric.copy(fontSize = 15.sp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = recommendation, color = NourishMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}
