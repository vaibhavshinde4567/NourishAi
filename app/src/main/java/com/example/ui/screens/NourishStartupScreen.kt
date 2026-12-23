package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.components.IlluminatedPillBadge
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishEmerald
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishPapaya
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StartupParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phaseRad: Float,
    val hueIndex: Int // 0 = Emerald/Mint, 1 = Cyan, 2 = Violet, 3 = Gold
)

private data class FloatingFoodOrbSpec(
    @DrawableRes val drawableRes: Int,
    val contentDescription: String,
    val testTag: String,
    val baseAngleDegrees: Float,
    val radiusRatio: Float,
    val sizeDp: Dp,
    val baseDepthScale: Float,
    val tiltSensitivityDeg: Float,
    val entranceDelayMs: Int,
    val rimColor: Color
)

private val CinematicEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Cinematic 3D optical-illusion opening choreography for NOURISH AI.
 * Features a 3D depth-sorted elliptical nutrition constellation orbiting a specular-swept core orb,
 * counter-rotating Lissajous harmonic rosettes, Moiré tunnel geometry, and kinetic light-sweep branding.
 */
@Composable
fun NourishStartupScreen(
    onStartupFinished: () -> Unit,
    modifier: Modifier = Modifier,
    durationMillis: Long = 2150L
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val effectiveDuration = if (reducedMotion) 350L else durationMillis.coerceAtLeast(450L)

    // Choreographed GPU-accelerated entrance timelines
    val orbScale = remember { Animatable(if (reducedMotion) 1f else 0.42f) }
    val orbAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val brandAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val brandTranslateY = remember { Animatable(if (reducedMotion) 0f else 28f) }
    val brandLetterSpacing = remember { Animatable(if (reducedMotion) 4.5f else 9.5f) }
    val taglineAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val progressSweep = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var isExiting by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveDuration, reducedMotion) {
        if (!reducedMotion) {
            launch {
                orbAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
            }
            launch {
                orbScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                delay(200L)
                brandAlpha.animateTo(1f, tween(420, easing = CinematicEase))
            }
            launch {
                delay(200L)
                brandTranslateY.animateTo(0f, tween(460, easing = CinematicEase))
            }
            launch {
                delay(200L)
                brandLetterSpacing.animateTo(4.5f, tween(560, easing = CinematicEase))
            }
            launch {
                delay(420L)
                taglineAlpha.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
            }
            launch {
                progressSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = (effectiveDuration - 120L).toInt().coerceAtLeast(240),
                        easing = CinematicEase
                    )
                )
            }
        }
        delay(effectiveDuration)
        isExiting = true
        onStartupFinished()
    }

    val exitScale = remember { Animatable(1f) }
    LaunchedEffect(isExiting) {
        if (isExiting && !reducedMotion) {
            exitScale.animateTo(1.08f, tween(280, easing = FastOutSlowInEasing))
        }
    }

    // Continuous hypnotic optical-illusion channels (automatically frozen under reduced motion)
    val infiniteTransition = rememberInfiniteTransition(label = "startup_illusion_motion")
    val continuousPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )
    val orbitalSpinDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbital_spin"
    )
    val foodOrbitAngleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "food_constellation_orbit"
    )
    val warpCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "warp_tunnel_cycle"
    )
    val shimmerSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "specular_shimmer_sweep"
    )
    val breathingPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )

    val activePhase = if (reducedMotion) 0.4f else continuousPhase
    val activeSpin = if (reducedMotion) 25f else orbitalSpinDeg
    val activeFoodSweep = if (reducedMotion) 0f else foodOrbitAngleDeg
    val activeWarp = if (reducedMotion) 0.35f else warpCycle
    val activeShimmer = if (reducedMotion) 0.5f else shimmerSweep
    val activeBreath = if (reducedMotion) 1f else breathingPulse

    val particles = remember {
        listOf(
            StartupParticle(0.10f, 0.14f, 2.3f, 1.1f, 0.2f, 0),
            StartupParticle(0.86f, 0.16f, 2.0f, 0.9f, 1.3f, 1),
            StartupParticle(0.22f, 0.24f, 1.6f, 1.3f, 2.1f, 2),
            StartupParticle(0.75f, 0.25f, 2.5f, 1.0f, 3.0f, 0),
            StartupParticle(0.50f, 0.10f, 1.7f, 1.2f, 4.1f, 1),
            StartupParticle(0.13f, 0.41f, 2.1f, 0.85f, 5.2f, 2),
            StartupParticle(0.91f, 0.39f, 1.9f, 1.15f, 0.8f, 0),
            StartupParticle(0.32f, 0.35f, 1.4f, 1.4f, 1.9f, 1),
            StartupParticle(0.68f, 0.36f, 1.8f, 1.05f, 2.7f, 2),
            StartupParticle(0.08f, 0.62f, 2.4f, 0.95f, 3.9f, 1),
            StartupParticle(0.89f, 0.60f, 2.2f, 1.25f, 4.8f, 2),
            StartupParticle(0.24f, 0.72f, 1.5f, 1.1f, 5.6f, 0),
            StartupParticle(0.78f, 0.74f, 2.0f, 0.9f, 0.5f, 1),
            StartupParticle(0.42f, 0.84f, 2.2f, 1.2f, 1.7f, 2),
            StartupParticle(0.61f, 0.87f, 1.8f, 1.0f, 2.9f, 0),
            StartupParticle(0.16f, 0.89f, 1.6f, 1.3f, 4.3f, 3),
            StartupParticle(0.84f, 0.88f, 1.9f, 0.85f, 5.1f, 0),
            StartupParticle(0.53f, 0.63f, 1.5f, 1.35f, 3.3f, 1),
            StartupParticle(0.36f, 0.17f, 1.5f, 1.1f, 2.4f, 3),
            StartupParticle(0.64f, 0.15f, 1.8f, 0.95f, 4.5f, 2),
            StartupParticle(0.28f, 0.53f, 1.4f, 1.2f, 0.9f, 0),
            StartupParticle(0.72f, 0.51f, 1.7f, 1.05f, 2.2f, 1)
        )
    }

    val smoothieDesc = stringResource(R.string.startup_food_smoothie_desc)
    val saladDesc = stringResource(R.string.startup_food_salad_desc)
    val fruitDesc = stringResource(R.string.startup_food_fruit_desc)
    val bowlDesc = stringResource(R.string.startup_food_bowl_desc)

    val foodOrbitSpecs = remember(smoothieDesc, saladDesc, fruitDesc, bowlDesc) {
        listOf(
            FloatingFoodOrbSpec(
                drawableRes = R.drawable.img_green_smoothie,
                contentDescription = smoothieDesc,
                testTag = "startup_food_smoothie",
                baseAngleDegrees = -140f,
                radiusRatio = 0.42f,
                sizeDp = 62.dp,
                baseDepthScale = 0.98f,
                tiltSensitivityDeg = 8f,
                entranceDelayMs = 110,
                rimColor = NourishNeonMint
            ),
            FloatingFoodOrbSpec(
                drawableRes = R.drawable.img_splash_fresh_salad,
                contentDescription = saladDesc,
                testTag = "startup_food_salad",
                baseAngleDegrees = -50f,
                radiusRatio = 0.42f,
                sizeDp = 64.dp,
                baseDepthScale = 1.02f,
                tiltSensitivityDeg = -7f,
                entranceDelayMs = 180,
                rimColor = NourishElectricTeal
            ),
            FloatingFoodOrbSpec(
                drawableRes = R.drawable.img_superfood_bowl,
                contentDescription = bowlDesc,
                testTag = "startup_food_bowl",
                baseAngleDegrees = 40f,
                radiusRatio = 0.42f,
                sizeDp = 66.dp,
                baseDepthScale = 1.04f,
                tiltSensitivityDeg = 6f,
                entranceDelayMs = 250,
                rimColor = NourishPapaya
            ),
            FloatingFoodOrbSpec(
                drawableRes = R.drawable.img_splash_berry_fruits,
                contentDescription = fruitDesc,
                testTag = "startup_food_fruits",
                baseAngleDegrees = 130f,
                radiusRatio = 0.42f,
                sizeDp = 60.dp,
                baseDepthScale = 0.96f,
                tiltSensitivityDeg = -8f,
                entranceDelayMs = 320,
                rimColor = NourishViolet
            )
        )
    }

    // Reusable path object for zero-allocation Canvas frames
    val tetherPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030508))
            .testTag("nourish_startup_screen")
            .graphicsLayer {
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
    ) {
        // Multi-hue deep obsidian ambient stage + 3D Moiré warp tunnel + sacred-geometry rosette
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxDim = size.maxDimension
            val driftSin = sin(activePhase)
            val driftCos = cos(activePhase)

            // Deep Emerald northern nebula bloom
            val emeraldCenter = Offset(
                x = w * (0.24f + 0.06f * driftSin),
                y = h * (0.22f + 0.05f * driftCos)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NourishNeonMint.copy(alpha = 0.24f),
                        NourishEmerald.copy(alpha = 0.30f),
                        Color.Transparent
                    ),
                    center = emeraldCenter,
                    radius = maxDim * 0.64f
                ),
                radius = maxDim * 0.64f,
                center = emeraldCenter
            )

            // Electric Cyan upper-right ambient rim light
            val cyanCenter = Offset(
                x = w * (0.84f - 0.05f * driftCos),
                y = h * (0.29f + 0.05f * driftSin)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NourishElectricTeal.copy(alpha = 0.22f),
                        NourishElectricTeal.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = cyanCenter,
                    radius = maxDim * 0.58f
                ),
                radius = maxDim * 0.58f,
                center = cyanCenter
            )

            // Deep Violet lower depth aura
            val violetCenter = Offset(
                x = w * (0.48f + 0.07f * driftCos),
                y = h * (0.66f - 0.05f * driftSin)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NourishViolet.copy(alpha = 0.22f),
                        NourishLavender.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = violetCenter,
                    radius = maxDim * 0.65f
                ),
                radius = maxDim * 0.65f,
                center = violetCenter
            )

            val focalCenter = Offset(w * 0.5f, h * 0.41f)

            // Subtle central focal spotlight behind AI orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NourishNeonMint.copy(alpha = 0.17f * orbAlpha.value),
                        NourishElectricTeal.copy(alpha = 0.10f * orbAlpha.value),
                        Color.Transparent
                    ),
                    center = focalCenter,
                    radius = maxDim * 0.44f
                ),
                radius = maxDim * 0.44f,
                center = focalCenter
            )

            // 1. Clean, calm concentric expanding circles (no jagged zigzag waves or crossing spokes)
            val ringCount = 9
            for (rIdx in 0 until ringCount) {
                val t = ((rIdx.toFloat() / ringCount) + activeWarp * 0.5f) % 1f
                val easedDepth = t * t
                val ringRadius = maxDim * (0.06f + easedDepth * 0.68f)
                val ringAlpha = (sin(t * PI).toFloat() * 0.24f * orbAlpha.value).coerceIn(0f, 0.24f)
                val ringColor = when (rIdx % 3) {
                    0 -> NourishNeonMint
                    1 -> NourishElectricTeal
                    else -> NourishViolet
                }
                drawCircle(
                    color = ringColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    center = focalCenter,
                    style = Stroke(width = (0.9f + easedDepth * 1.1f).dp.toPx())
                )
            }

            // 4. Floating depth-layered bioluminescent particles
            particles.forEach { p ->
                val dx = sin(activePhase * p.speedFactor + p.phaseRad) * 18.dp.toPx()
                val dy = cos(activePhase * p.speedFactor + p.phaseRad) * 22.dp.toPx()
                val px = w * p.xFraction + dx
                val py = h * p.yFraction + dy
                val particleColor = when (p.hueIndex) {
                    1 -> NourishElectricTeal
                    2 -> NourishLavender
                    3 -> NourishGold
                    else -> NourishNeonMint
                }
                val pulseAlpha = if (reducedMotion) {
                    0.34f
                } else {
                    (0.24f + 0.30f * sin(activePhase * 1.4f + p.phaseRad)).coerceIn(0.10f, 0.58f)
                }
                drawCircle(
                    color = particleColor.copy(alpha = pulseAlpha * 0.35f * orbAlpha.value),
                    radius = p.radiusDp.dp.toPx() * 2.5f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = particleColor.copy(alpha = pulseAlpha * orbAlpha.value),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // Responsive foreground composition
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            val isCompactHeight = maxHeight < 540.dp
            val constellationSize = minOf(
                maxWidth,
                maxHeight * (if (isCompactHeight) 0.46f else 0.48f)
            ).coerceIn(220.dp, 352.dp)
            val centralOrbSize = (constellationSize * 0.38f).coerceIn(92.dp, 138.dp)
            val foodScaleFactor = (constellationSize.value / 305f).coerceIn(0.72f, 1.12f)
            val density = LocalDensity.current

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                IlluminatedPillBadge(
                    text = stringResource(R.string.startup_badge_eyebrow),
                    accentColor = NourishElectricTeal,
                    showPulseDot = true,
                    modifier = Modifier.alpha(brandAlpha.value)
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 18.dp))

                // 3D Depth-Sorted Orbital Constellation:
                // Tilted elliptical tracks + holographic tethers + central AI Orb + orbiting Food Medallions
                Box(
                    modifier = Modifier.size(constellationSize),
                    contentAlignment = Alignment.Center
                ) {
                    val tiltRad = (16f * PI / 180.0).toFloat()
                    val cosTilt = cos(tiltRad)
                    val sinTilt = sin(tiltRad)

                    // Constellation optical track rings + glowing curved energy tethers to each orbiting node
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(0.5f)
                            .alpha(orbAlpha.value * 0.94f)
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)

                        // Counter-rotating concentric tilted orbital rings
                        val rings = listOf(0.47f, 0.39f, 0.31f, 0.24f)
                        rings.forEachIndexed { idx, ratio ->
                            val r = size.minDimension * ratio
                            val dir = if (idx % 2 == 0) 1f else -1.35f
                            val phaseAngle = activeSpin * dir + idx * 42f
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        NourishNeonMint.copy(alpha = 0.45f),
                                        Color.Transparent,
                                        NourishElectricTeal.copy(alpha = 0.42f),
                                        NourishViolet.copy(alpha = 0.38f),
                                        Color.Transparent
                                    ),
                                    center = center
                                ),
                                startAngle = phaseAngle,
                                sweepAngle = 305f,
                                useCenter = false,
                                topLeft = Offset(center.x - r, center.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(
                                    width = if (idx % 2 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(15f - idx * 2f, 10f + idx * 2f),
                                        phaseAngle
                                    )
                                )
                            )
                        }

                        // Projected 3D elliptical orbital track (matches food medallion orbits)
                        rotate(degrees = 16f, pivot = center) {
                            val rx = size.minDimension * 0.42f
                            val ry = rx * 0.68f
                            drawOval(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        NourishNeonMint.copy(alpha = 0.34f),
                                        NourishElectricTeal.copy(alpha = 0.14f),
                                        NourishViolet.copy(alpha = 0.30f),
                                        NourishNeonMint.copy(alpha = 0.34f)
                                    ),
                                    center = center
                                ),
                                topLeft = Offset(center.x - rx, center.y - ry),
                                size = Size(rx * 2f, ry * 2f),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }

                        // Dynamic energy tethers + glowing orbital tails behind each food node
                        foodOrbitSpecs.forEach { spec ->
                            val currentDeg = spec.baseAngleDegrees + activeFoodSweep
                            val rad = (currentDeg * PI / 180.0).toFloat()
                            val rx = size.minDimension * spec.radiusRatio
                            val ry = rx * 0.68f
                            val lx = rx * cos(rad)
                            val ly = ry * sin(rad)
                            val px = center.x + (lx * cosTilt - ly * sinTilt)
                            val py = center.y + (lx * sinTilt + ly * cosTilt)

                            tetherPath.reset()
                            tetherPath.moveTo(center.x, center.y)
                            val ctrlX = center.x + (px - center.x) * 0.52f + (-ly * 0.18f)
                            val ctrlY = center.y + (py - center.y) * 0.52f + (lx * 0.18f)
                            tetherPath.quadraticTo(ctrlX, ctrlY, px, py)

                            val depthAlpha = (0.5f + 0.5f * sin(rad)) * 0.38f + 0.14f
                            drawPath(
                                path = tetherPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        NourishNeonMint.copy(alpha = 0.08f),
                                        spec.rimColor.copy(alpha = depthAlpha)
                                    ),
                                    start = center,
                                    end = Offset(px, py)
                                ),
                                style = Stroke(
                                    width = 1.3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), -activeSpin)
                                )
                            )
                        }
                    }

                    // Orbiting 3D Food Medallions (front-back perspective + real zIndex depth sorting!)
                    val orbitRadiusPx = with(density) { constellationSize.toPx() }
                    foodOrbitSpecs.forEach { spec ->
                        val currentDeg = spec.baseAngleDegrees + activeFoodSweep
                        val rad = (currentDeg * PI / 180.0).toFloat()
                        val rx = orbitRadiusPx * spec.radiusRatio
                        val ry = rx * 0.68f
                        val lx = rx * cos(rad)
                        val ly = ry * sin(rad)
                        val offsetXPx = lx * cosTilt - ly * sinTilt
                        val offsetYPx = lx * sinTilt + ly * cosTilt
                        // sin(rad) ranges from -1 (behind core) to +1 (in front of core)
                        val depthFactor = sin(rad)
                        val depthNorm = (depthFactor + 1f) * 0.5f

                        OrbitingStartupFoodNode(
                            spec = spec,
                            offsetXPx = offsetXPx,
                            offsetYPx = offsetYPx,
                            depthNorm = depthNorm,
                            zLayer = if (depthFactor >= 0f) 2f else 0f,
                            tiltDeg = cos(rad) * spec.tiltSensitivityDeg,
                            scaledSize = spec.sizeDp * foodScaleFactor,
                            reducedMotion = reducedMotion
                        )
                    }

                    // Central 3D Luminous Core Orb sits at zIndex = 1f between back and front orbiting foods
                    val orbDesc = stringResource(R.string.startup_ai_orb_desc)
                    StartupCinematicAiOrb(
                        orbSize = centralOrbSize,
                        spinDeg = activeSpin,
                        shimmerFraction = activeShimmer,
                        warpCycle = activeWarp,
                        breathScale = activeBreath,
                        enterScale = orbScale.value,
                        enterAlpha = orbAlpha.value,
                        modifier = Modifier
                            .zIndex(1f)
                            .testTag("startup_ai_orb")
                            .semantics { contentDescription = orbDesc }
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 26.dp))

                // Animated NOURISH AI brand reveal with specular gradient sweep
                val brandText = stringResource(R.string.startup_brand_title)
                val sweepCenter = activeShimmer
                Text(
                    text = brandText,
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactHeight) 32.sp else 40.sp,
                        letterSpacing = brandLetterSpacing.value.sp,
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to NourishOat,
                                (sweepCenter - 0.18f).coerceIn(0f, 1f) to NourishMint,
                                sweepCenter.coerceIn(0f, 1f) to Color.White,
                                (sweepCenter + 0.18f).coerceIn(0f, 1f) to NourishNeonMint,
                                1.0f to NourishElectricTeal
                            )
                        )
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .testTag("startup_brand_title")
                        .graphicsLayer {
                            alpha = brandAlpha.value
                            translationY = brandTranslateY.value
                        }
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                // Tagline
                Text(
                    text = stringResource(R.string.startup_tagline),
                    color = NourishMint.copy(alpha = 0.90f),
                    fontSize = if (isCompactHeight) 13.sp else 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .testTag("startup_tagline")
                        .graphicsLayer {
                            alpha = taglineAlpha.value
                            translationY = (1f - taglineAlpha.value) * 14f
                        }
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 18.dp else 30.dp))

                // Luminous holographic progress hairline with glowing comet-head tip
                Canvas(
                    modifier = Modifier
                        .width(184.dp)
                        .height(5.dp)
                        .testTag("startup_progress_bar")
                        .alpha(brandAlpha.value)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.09f),
                        cornerRadius = corner
                    )
                    val fillW = (size.width * progressSweep.value).coerceAtLeast(size.height)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                NourishNeonMint,
                                NourishElectricTeal,
                                NourishViolet
                            )
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = corner
                    )
                    // Comet tip glow
                    val headX = fillW.coerceIn(size.height / 2f, size.width - size.height / 2f)
                    val headCenter = Offset(headX, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.95f), NourishNeonMint.copy(alpha = 0.45f), Color.Transparent),
                            center = headCenter,
                            radius = size.height * 2.2f
                        ),
                        radius = size.height * 2.2f,
                        center = headCenter
                    )
                }
            }
        }
    }
}

@Composable
private fun StartupCinematicAiOrb(
    orbSize: Dp,
    spinDeg: Float,
    shimmerFraction: Float,
    warpCycle: Float,
    breathScale: Float,
    enterScale: Float,
    enterAlpha: Float,
    modifier: Modifier = Modifier
) {
    val totalScale = enterScale * breathScale
    Box(
        modifier = modifier
            .size(orbSize * 1.54f)
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
                alpha = enterAlpha
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val coreR = maxR * 0.54f

            // Expanding sonar pulse shockwave around the core
            val waveProgress = warpCycle
            val waveR = coreR * (1.02f + waveProgress * 0.72f)
            val waveAlpha = ((1f - waveProgress) * 0.55f).coerceIn(0f, 0.55f)
            drawCircle(
                color = NourishNeonMint.copy(alpha = waveAlpha),
                radius = waveR,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Volumetric multi-color aura halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NourishNeonMint.copy(alpha = 0.46f),
                        NourishElectricTeal.copy(alpha = 0.28f),
                        NourishViolet.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // 3D Gyroscopic gimbal ellipses spinning in opposing diagonal planes
            rotate(degrees = 28f + spinDeg * 0.2f, pivot = center) {
                drawOval(
                    color = NourishElectricTeal.copy(alpha = 0.45f),
                    topLeft = Offset(center.x - coreR * 1.38f, center.y - coreR * 0.62f),
                    size = Size(coreR * 2.76f, coreR * 1.24f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            rotate(degrees = -32f - spinDeg * 0.25f, pivot = center) {
                drawOval(
                    color = NourishViolet.copy(alpha = 0.38f),
                    topLeft = Offset(center.x - coreR * 1.32f, center.y - coreR * 0.56f),
                    size = Size(coreR * 2.64f, coreR * 1.12f),
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }

            // Outer holographic sweep ring (rotating clockwise)
            val ring1R = coreR * 1.44f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        NourishNeonMint.copy(alpha = 0.96f),
                        NourishElectricTeal.copy(alpha = 0.96f),
                        Color.Transparent,
                        NourishViolet.copy(alpha = 0.88f),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = spinDeg,
                sweepAngle = 295f,
                useCenter = false,
                topLeft = Offset(center.x - ring1R, center.y - ring1R),
                size = Size(ring1R * 2f, ring1R * 2f),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Inner counter-rotating dashed cyan/lavender ring
            val ring2R = coreR * 1.22f
            drawArc(
                color = NourishLavender.copy(alpha = 0.70f),
                startAngle = -spinDeg * 1.4f,
                sweepAngle = 215f,
                useCenter = false,
                topLeft = Offset(center.x - ring2R, center.y - ring2R),
                size = Size(ring2R * 2f, ring2R * 2f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )

            // Orbiting micro satellite nodes on outer rings
            val rad1 = (spinDeg * PI / 180.0).toFloat()
            val rad2 = ((spinDeg + 145f) * PI / 180.0).toFloat()
            val rad3 = ((-spinDeg * 1.4f) * PI / 180.0).toFloat()

            drawCircle(
                color = NourishNeonMint,
                radius = 4.dp.toPx(),
                center = Offset(center.x + ring1R * cos(rad1), center.y + ring1R * sin(rad1))
            )
            drawCircle(
                color = NourishElectricTeal,
                radius = 3.2.dp.toPx(),
                center = Offset(center.x + ring1R * cos(rad2), center.y + ring1R * sin(rad2))
            )
            drawCircle(
                color = NourishLavender,
                radius = 2.8.dp.toPx(),
                center = Offset(center.x + ring2R * cos(rad3), center.y + ring2R * sin(rad3))
            )

            // 3D Glass Sphere Core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.98f),
                        NourishMint.copy(alpha = 0.92f),
                        NourishElectricTeal.copy(alpha = 0.84f),
                        NourishViolet.copy(alpha = 0.70f),
                        NourishDeep2.copy(alpha = 0.96f)
                    ),
                    center = Offset(center.x - coreR * 0.28f, center.y - coreR * 0.28f),
                    radius = coreR * 1.32f
                ),
                radius = coreR,
                center = center
            )

            // Animated diagonal specular glass sheen sweeping across sphere
            val sheenX = center.x + (shimmerFraction * 2f - 1f) * coreR * 0.85f
            val sheenY = center.y + (shimmerFraction * 2f - 1f) * coreR * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.36f * sin(shimmerFraction * PI).toFloat().coerceAtLeast(0f)),
                        Color.Transparent
                    ),
                    center = Offset(sheenX, sheenY),
                    radius = coreR * 0.78f
                ),
                radius = coreR,
                center = center
            )

            // Thin luminous glass rim around core sphere
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.78f),
                        NourishNeonMint.copy(alpha = 0.58f),
                        NourishViolet.copy(alpha = 0.48f)
                    )
                ),
                radius = coreR,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // Crisp core wellness emblem inside the 3D sphere
        Icon(
            imageVector = Icons.Default.Spa,
            contentDescription = null,
            tint = NourishDeep.copy(alpha = 0.92f),
            modifier = Modifier.size(orbSize * 0.34f)
        )
    }
}

@Composable
private fun OrbitingStartupFoodNode(
    spec: FloatingFoodOrbSpec,
    offsetXPx: Float,
    offsetYPx: Float,
    depthNorm: Float,
    zLayer: Float,
    tiltDeg: Float,
    scaledSize: Dp,
    reducedMotion: Boolean
) {
    // Staggered spring entrance animation
    val enterScale = remember { Animatable(if (reducedMotion) 1f else 0.22f) }
    val enterAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(reducedMotion, spec.entranceDelayMs) {
        if (!reducedMotion) {
            delay(spec.entranceDelayMs.toLong())
            launch { enterAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
            launch {
                enterScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    // 3D depth parallax scaling and luminance based on front/back orbital position
    val perspectiveScale = if (reducedMotion) {
        spec.baseDepthScale
    } else {
        spec.baseDepthScale * (0.84f + 0.28f * depthNorm)
    }
    val perspectiveAlpha = if (reducedMotion) {
        1f
    } else {
        0.74f + 0.26f * depthNorm
    }

    Box(
        modifier = Modifier
            .zIndex(zLayer)
            .size(scaledSize)
            .testTag(spec.testTag)
            .graphicsLayer {
                translationX = offsetXPx
                translationY = offsetYPx
                rotationZ = if (reducedMotion) 0f else tiltDeg
                val totalScale = enterScale.value * perspectiveScale
                scaleX = totalScale
                scaleY = totalScale
                alpha = enterAlpha.value * perspectiveAlpha
            }
            .shadow(
                elevation = (10f + 12f * depthNorm).dp,
                shape = CircleShape,
                ambientColor = spec.rimColor.copy(alpha = 0.72f),
                spotColor = spec.rimColor.copy(alpha = 0.72f)
            )
            .clip(CircleShape)
            .background(NourishDeep2)
            .border(
                width = (1.3f + 0.6f * depthNorm).dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        spec.rimColor.copy(alpha = 0.96f),
                        Color.White.copy(alpha = 0.45f),
                        spec.rimColor.copy(alpha = 0.35f)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = spec.drawableRes),
            contentDescription = spec.contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.5.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        // Subtle 3D glass depth vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            NourishDeep.copy(alpha = 0.40f)
                        )
                    )
                )
        )
    }
}
