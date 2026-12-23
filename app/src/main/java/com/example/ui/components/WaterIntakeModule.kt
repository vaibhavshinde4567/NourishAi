package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishMonoMetric
import com.example.ui.theme.NourishMotion
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishBrandForest
import com.example.ui.theme.NourishCream
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishSage
import com.example.ui.theme.rememberAnimatedInt
import com.example.ui.theme.rememberBreathingScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val STANDARD_GLASS_ML = 250L
private const val BOTTLE_SIZE_ML = 500L

@Composable
fun WaterIntakeTrackerCard(
    waterMl: Long,
    waterTargetMl: Long,
    onAddWater: (deltaMl: Long) -> Unit,
    onSetExactWater: ((exactMl: Long) -> Unit)? = null,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val safeTarget = waterTargetMl.coerceAtLeast(STANDARD_GLASS_ML)
    val safeWater = waterMl.coerceAtLeast(0L)
    val rawProgress = (safeWater.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "water_ring_progress"
    )
    val percent = ((safeWater * 100f) / safeTarget.toFloat()).roundToInt().coerceAtLeast(0)
    val glassesConsumed = (safeWater / STANDARD_GLASS_ML).toInt()
    val glassesTarget = ((safeTarget + STANDARD_GLASS_ML - 1) / STANDARD_GLASS_ML).toInt()
    val remainingMl = (safeTarget - safeWater).coerceAtLeast(0L)
    val goalReached = safeWater >= safeTarget
    val cardBg by animateColorAsState(
        targetValue = if (goalReached) NourishForestSlab else NourishCard,
        animationSpec = NourishMotion.standardTween(),
        label = "water_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (goalReached) NourishNeonMint.copy(alpha = 0.35f) else NourishLine,
        animationSpec = NourishMotion.standardTween(),
        label = "water_card_border"
    )
    val animatedPercent = rememberAnimatedInt(percent)

    var showCustomDialog by remember { mutableStateOf(false) }
    var showHydrationDetails by remember { mutableStateOf(false) }
    var showBottleView by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("water_intake_card")
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .border(
                width = 0.75.dp,
                color = cardBorder,
                shape = RoundedCornerShape(22.dp)
            )
            .padding(18.dp)
    ) {
        // Editorial Top Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NourishElectricTeal.copy(alpha = 0.12f))
                        .border(0.75.dp, NourishElectricTeal.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Opacity,
                        contentDescription = "Hydration icon",
                        tint = NourishElectricTeal,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "WATER INTAKE",
                        color = NourishElectricTeal,
                        style = NourishEditorialEyebrow
                    )
                    Text(
                        text = "Daily Hydration",
                        color = NourishOat,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (goalReached) NourishNeonMint.copy(alpha = 0.15f)
                            else NourishDeep.copy(alpha = 0.65f)
                        )
                        .border(
                            0.75.dp,
                            if (goalReached) NourishNeonMint.copy(alpha = 0.4f) else NourishLine,
                            CircleShape
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (goalReached) "Goal Reached" else "$glassesConsumed / $glassesTarget glasses",
                        color = if (goalReached) NourishNeonMint else NourishOat,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (onSetExactWater != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { showCustomDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("water_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit exact water intake",
                            tint = NourishMint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = NourishLine, thickness = 0.75.dp)
        Spacer(modifier = Modifier.height(16.dp))

        // Main Telemetry Band: Interactive Ring / Filling Bottle Toggle + Monospace Metric Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showBottleView = !showBottleView }
                    .semantics {
                        contentDescription = if (showBottleView) {
                            "Hydration bottle view. Tap to switch to progress ring."
                        } else {
                            "Hydration ring view. Tap to switch to animated bottle."
                        }
                    }
                    .testTag("water_visual_mode_toggle")
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                AnimatedContent(
                    targetState = showBottleView,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.90f)) togetherWith
                            fadeOut(tween(180))
                    },
                    label = "water_gauge_mode"
                ) { bottleMode ->
                    if (bottleMode) {
                        AnimatedHydrationVessel(
                            progress = animatedProgress,
                            percent = animatedPercent,
                            waterMl = safeWater,
                            waterTargetMl = safeTarget,
                            vesselWidth = 96.dp,
                            vesselHeight = 108.dp,
                            modifier = Modifier.testTag("water_vessel_gauge")
                        )
                    } else {
                        WaterProgressRing(
                            progress = animatedProgress,
                            percent = animatedPercent,
                            waterMl = safeWater,
                            waterTargetMl = safeTarget,
                            ringSize = 106.dp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NourishBrandForest.copy(alpha = 0.72f))
                        .border(0.75.dp, NourishSage.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showBottleView) "Bottle · Tap" else "Ring · Tap",
                        color = NourishCream,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$safeWater",
                        color = NourishOat,
                        style = NourishMonoMetric.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.testTag("water_intake_value")
                    )
                    Text(
                        text = " / $safeTarget ml",
                        color = NourishMuted,
                        style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Text(
                    text = if (goalReached) {
                        "Target reached. Electrolyte & hydration rhythm balanced."
                    } else {
                        "$remainingMl ml remaining (${((remainingMl + STANDARD_GLASS_ML - 1) / STANDARD_GLASS_ML)} glasses)"
                    },
                    color = if (goalReached) NourishNeonMint else NourishMuted,
                    style = MaterialTheme.typography.bodySmall
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showHydrationDetails = !showHydrationDetails }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (goalReached) "Balanced · Tap for breakdown" else "250 ml glass · Tap for pacing",
                        color = NourishMuted.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    ExpandableWidgetChevron(expanded = showHydrationDetails, tint = NourishElectricTeal)
                }
            }
        }

        // Interactive glass-by-glass progress bar (tap a segment to adjust water cleanly)
        val displaySlots = glassesTarget.coerceIn(4, 12)
        if (displaySlots > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in 0 until displaySlots) {
                    val slotMl = (idx + 1) * STANDARD_GLASS_ML
                    val filled = safeWater >= slotMl
                    val partial = !filled && safeWater > idx * STANDARD_GLASS_ML
                    val segmentColor by animateColorAsState(
                        targetValue = when {
                            filled && goalReached -> NourishNeonMint
                            filled -> NourishElectricTeal
                            partial -> NourishMint.copy(alpha = 0.45f)
                            else -> NourishDeep2
                        },
                        animationSpec = NourishMotion.standardTween(NourishMotion.FastMs),
                        label = "water_seg_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val target = if (filled && slotMl == glassesConsumed * STANDARD_GLASS_ML) {
                                    (slotMl - STANDARD_GLASS_ML).coerceAtLeast(0L)
                                } else {
                                    slotMl
                                }
                                if (onSetExactWater != null) {
                                    onSetExactWater(target)
                                } else {
                                    onAddWater(target - safeWater)
                                }
                            }
                            .semantics { contentDescription = "Set hydration to $slotMl milliliters" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(segmentColor)
                                .border(
                                    0.5.dp,
                                    if (filled) Color.Transparent else NourishLine,
                                    CircleShape
                                )
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showHydrationDetails,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NourishDeep.copy(alpha = 0.6f))
                    .border(0.75.dp, NourishLine, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (goalReached) {
                            "Daily hydration target met ($safeWater ml)."
                        } else {
                            "Pace tip: about ${((remainingMl + 3) / 4).coerceAtLeast(100L)} ml every few hours."
                        },
                        color = NourishOat,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Tap any segment bar above to jump directly to that glass count.",
                        color = NourishMuted,
                        fontSize = 10.sp
                    )
                }
                Text(
                    text = String.format(java.util.Locale.getDefault(), "%.2f L", safeWater / 1000.0),
                    color = NourishElectricTeal,
                    style = NourishMonoMetric.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        // Accessible Quick-Add Controls (>= 48dp height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onAddWater(-STANDARD_GLASS_ML) },
                enabled = safeWater > 0L,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NourishDeep.copy(alpha = 0.45f),
                    contentColor = NourishPapaya,
                    disabledContentColor = NourishMuted.copy(alpha = 0.35f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    if (safeWater > 0L) NourishPapaya.copy(alpha = 0.40f) else NourishLine
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("water_quick_remove_250")
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Subtract 250 milliliters",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("250", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { onAddWater(STANDARD_GLASS_ML) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NourishNeonMint,
                    contentColor = NourishDarkText
                ),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("water_quick_add_250")
            ) {
                Icon(
                    imageVector = Icons.Default.LocalDrink,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("+250 ml Glass", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = { onAddWater(BOTTLE_SIZE_ML) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NourishDeep.copy(alpha = 0.45f),
                    contentColor = NourishMint
                ),
                border = androidx.compose.foundation.BorderStroke(0.75.dp, NourishMint.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("water_quick_add_500")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("500 ml", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    color = NourishPapaya,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("water_error_message")
                )
            }
        }
    }

    if (showCustomDialog && onSetExactWater != null) {
        var mlInput by remember(safeWater) { mutableStateOf(safeWater.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = NourishCard,
            titleContentColor = NourishOat,
            textContentColor = NourishMuted,
            title = { Text("Set Water Intake", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Enter total milliliters consumed today (0 – 20,000 ml).",
                        color = NourishMuted,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = mlInput,
                        onValueChange = { mlInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Total ml", color = NourishMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = NourishOat,
                            unfocusedTextColor = NourishOat,
                            focusedBorderColor = NourishNeonMint,
                            unfocusedBorderColor = NourishLine
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("water_custom_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = mlInput.toLongOrNull()
                        if (parsed != null) {
                            onSetExactWater(parsed.coerceIn(0L, 20000L))
                        }
                        showCustomDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NourishNeonMint,
                        contentColor = NourishDarkText
                    ),
                    modifier = Modifier.testTag("water_custom_save_button")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Cancel", color = NourishMuted)
                }
            }
        )
    }
}

@Composable
fun WaterProgressRing(
    progress: Float,
    percent: Int,
    waterMl: Long,
    waterTargetMl: Long,
    ringSize: Dp = 106.dp,
    modifier: Modifier = Modifier
) {
    val trackColor = NourishDeep2
    val ringStartColor = NourishMint
    val ringEndColor = NourishElectricTeal
    val clampedProgress = progress.coerceIn(0f, 1f)
    val goalReached = waterMl >= waterTargetMl && waterTargetMl > 0L
    val pulseScale = rememberBreathingScale(minScale = 1f, maxScale = if (goalReached) 1.045f else 1f, durationMillis = 1900)

    Box(
        modifier = modifier
            .size(ringSize)
            .testTag("water_progress_ring")
            .semantics {
                contentDescription = "Water intake progress ring: $waterMl of $waterTargetMl milliliters, $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 9.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension - strokeWidth) / 2f

            if (goalReached) {
                drawCircle(
                    color = NourishNeonMint.copy(alpha = 0.08f * pulseScale),
                    radius = radius * 0.88f,
                    center = center
                )
            }

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (clampedProgress > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ringStartColor, ringEndColor, NourishNeonMint)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * clampedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Specular glowing tip dot at arc head
                val headAngleRad = (-90.0 + 360.0 * clampedProgress) * (PI / 180.0)
                val dotCenter = Offset(
                    x = center.x + (radius * cos(headAngleRad)).toFloat(),
                    y = center.y + (radius * sin(headAngleRad)).toFloat()
                )
                drawCircle(
                    color = NourishNeonMint.copy(alpha = 0.35f),
                    radius = strokeWidth * 0.82f,
                    center = dotCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.30f,
                    center = dotCenter
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                color = if (goalReached) NourishNeonMint else NourishOat,
                style = NourishMonoMetric.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = if (goalReached) "complete" else "hydrated",
                color = if (goalReached) NourishNeonMint else NourishMint,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
