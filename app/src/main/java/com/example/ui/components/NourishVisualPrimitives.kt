package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NourishCard
import com.example.ui.theme.NourishDarkText
import com.example.ui.theme.NourishDeep
import com.example.ui.theme.NourishDeep2
import com.example.ui.theme.NourishEditorialEyebrow
import com.example.ui.theme.NourishElectricTeal
import com.example.ui.theme.NourishEmerald
import com.example.ui.theme.NourishForestSlab
import com.example.ui.theme.NourishGold
import com.example.ui.theme.NourishLavender
import com.example.ui.theme.NourishLine
import com.example.ui.theme.NourishMint
import com.example.ui.theme.NourishBrandForest
import com.example.ui.theme.NourishCream
import com.example.ui.theme.NourishMuted
import com.example.ui.theme.NourishNeonMint
import com.example.ui.theme.NourishOat
import com.example.ui.theme.NourishSage
import com.example.ui.theme.NourishViolet
import com.example.ui.theme.NourishWarmGold
import com.example.ui.theme.bouncyClickable
import com.example.ui.theme.rememberReducedMotionEnabled
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val phaseOffset: Float,
    val isCyanAccent: Boolean
)

/**
 * Refined deep-obsidian & deep-forest radial ambient backdrop with restrained chiaroscuro lighting.
 */
@Composable
fun NourishAmbientBackdrop(
    modifier: Modifier = Modifier,
    primaryGlow: Color = NourishNeonMint,
    secondaryGlow: Color = NourishElectricTeal,
    tertiaryGlow: Color = NourishEmerald,
    showParticles: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(NourishDeep, tertiaryGlow.copy(alpha = 0.28f), NourishDeep2, NourishDeep)
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topGlowRadius = size.maxDimension * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.08f),
                        tertiaryGlow.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.20f, size.height * 0.08f),
                    radius = topGlowRadius
                ),
                radius = topGlowRadius,
                center = Offset(size.width * 0.20f, size.height * 0.08f)
            )

            val sideGlowRadius = size.maxDimension * 0.48f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.44f),
                    radius = sideGlowRadius
                ),
                radius = sideGlowRadius,
                center = Offset(size.width * 0.88f, size.height * 0.44f)
            )
        }
        if (showParticles) {
            AmbientParticlesOverlay(
                primaryGlow = primaryGlow,
                secondaryGlow = secondaryGlow,
                reducedMotion = reducedMotion
            )
        }
        content()
    }
}

@Composable
private fun AmbientParticlesOverlay(
    primaryGlow: Color,
    secondaryGlow: Color,
    reducedMotion: Boolean
) {
    val particles = remember {
        listOf(
            AmbientParticleSpec(0.14f, 0.16f, 1.8f, 1.0f, 0.3f, false),
            AmbientParticleSpec(0.84f, 0.20f, 1.5f, 1.2f, 1.4f, true),
            AmbientParticleSpec(0.32f, 0.34f, 1.3f, 0.9f, 2.2f, false),
            AmbientParticleSpec(0.71f, 0.42f, 1.9f, 1.1f, 3.1f, true),
            AmbientParticleSpec(0.18f, 0.62f, 1.5f, 1.3f, 4.0f, false),
            AmbientParticleSpec(0.88f, 0.68f, 1.4f, 0.8f, 4.8f, false),
            AmbientParticleSpec(0.45f, 0.78f, 1.7f, 1.1f, 5.4f, true),
            AmbientParticleSpec(0.76f, 0.88f, 1.6f, 1.05f, 2.6f, true)
        )
    }

    val driftPhaseState = if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "ambient_particles")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_phase"
        )
    } else {
        null
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val activePhase = driftPhaseState?.value ?: 0f
        particles.forEach { particle ->
            val driftX = sin(activePhase * particle.speedMultiplier + particle.phaseOffset) * 10.dp.toPx()
            val driftY = cos(activePhase * particle.speedMultiplier + particle.phaseOffset) * 14.dp.toPx()
            val cx = size.width * particle.xFraction + driftX
            val cy = size.height * particle.yFraction + driftY
            val color = if (particle.isCyanAccent) secondaryGlow else primaryGlow
            val alpha = if (reducedMotion) 0.14f else (0.10f + 0.10f * sin(activePhase + particle.phaseOffset).coerceIn(-1f, 1f))
            drawCircle(
                color = color.copy(alpha = alpha.coerceIn(0.05f, 0.22f)),
                radius = particle.radiusDp.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Editorial section header combining crisp tracked uppercase eyebrow, Playfair Display title,
 * and optional inline action trigger.
 */
@Composable
fun EditorialSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrowColor: Color = NourishGold,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow.uppercase(),
                    color = eyebrowColor,
                    style = NourishEditorialEyebrow
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = NourishOat,
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(0.75.dp, NourishLine, CircleShape)
                        .clickable(onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        color = NourishMint,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = NourishMint,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = NourishMuted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Full-width or inset photographic frame with chiaroscuro vertical gradient fade and overlapping typography slot.
 */
@Composable
fun EditorialHeroFrame(
    @DrawableRes imageRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 232.dp,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    overlayContent: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), shape)
            .then(if (onClick != null) Modifier.bouncyClickable(onClick = onClick) else Modifier)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to NourishDeep.copy(alpha = 0.15f),
                        0.45f to NourishDeep.copy(alpha = 0.35f),
                        1.0f to NourishDeep.copy(alpha = 0.94f)
                    )
                )
        )
        overlayContent()
    }
}

/**
 * Borderless flat ledger container divided purely by 0.75dp architectural rules.
 * Eliminates repetitive "card-inside-card" clutter across lists and summaries.
 */
@Composable
fun HairlineLedgerContainer(
    modifier: Modifier = Modifier,
    backgroundColor: Color = NourishDeep2.copy(alpha = 0.78f),
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(backgroundColor)
            .border(0.75.dp, NourishLine, shape),
        content = content
    )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 0.75.dp,
        color = NourishLine
    )
}

/**
 * Matte forest/obsidian bento tile for asymmetric multi-span metrics without neon clutter.
 */
@Composable
fun TonalBentoTile(
    modifier: Modifier = Modifier,
    surfaceColor: Color = NourishForestSlab,
    borderColor: Color = NourishLine,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(surfaceColor)
            .border(0.75.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.bouncyClickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Refined obsidian glass container with crisp directional 0.75dp hairline border.
 */
@Composable
fun FuturisticGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    accentColor: Color = NourishNeonMint,
    secondaryAccentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val rimColors = if (secondaryAccentColor != null) {
        listOf(
            accentColor.copy(alpha = 0.34f),
            secondaryAccentColor.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.06f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.14f),
            accentColor.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.04f)
        )
    }

    val surfaceColors = if (secondaryAccentColor != null) {
        listOf(
            accentColor.copy(alpha = 0.06f),
            secondaryAccentColor.copy(alpha = 0.05f),
            NourishCard.copy(alpha = 0.95f),
            NourishDeep2.copy(alpha = 0.98f)
        )
    } else {
        listOf(
            NourishCard.copy(alpha = 0.96f),
            NourishDeep2.copy(alpha = 0.98f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(colors = surfaceColors))
            .border(width = 0.75.dp, brush = Brush.linearGradient(colors = rimColors), shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Compact illuminated capsule badge with optional status dot or Material icon.
 */
@Composable
fun IlluminatedPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = NourishNeonMint,
    showPulseDot: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.11f))
            .border(0.75.dp, accentColor.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showPulseDot) {
            LiveMotionBeacon(color = accentColor, size = 6.dp)
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            color = accentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Signature luminous capsule CTA button with tactile solid/gradient fill and high-contrast ink.
 */
@Composable
fun GlowingActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(NourishMint, NourishNeonMint),
    contentColor: Color = NourishDarkText
) {
    val activeColors = if (enabled) gradientColors else listOf(NourishMuted.copy(alpha = 0.30f), NourishMuted.copy(alpha = 0.22f))
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.horizontalGradient(activeColors))
            .bouncyClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) contentColor else NourishOat.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = if (enabled) contentColor else NourishOat.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Smooth animated circular gauge ring with refined arc sweep and specular lead dot.
 */
@Composable
fun AnimatedCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color = Color.White.copy(alpha = 0.07f),
    gradientColors: List<Color> = listOf(NourishNeonMint, NourishElectricTeal),
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 800, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val sweep = animatedProgress * 360f
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.sweepGradient(gradientColors + gradientColors.first()),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                val endRad = ((-90f + sweep) * PI / 180.0).toFloat()
                val radius = arcSize.width / 2f
                val tipX = this.size.width / 2f + radius * cos(endRad)
                val tipY = this.size.height / 2f + radius * sin(endRad)
                drawCircle(
                    color = gradientColors.last().copy(alpha = 0.30f),
                    radius = strokePx * 1.05f,
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.34f,
                    center = Offset(tipX, tipY)
                )
            }
        }
        centerContent()
    }
}

/**
 * Animated vertical gradient bar chart for recovery scores, weekly rhythm, and clinical insights.
 */
@Composable
fun AnimatedGradientBarChart(
    values: List<Float>,
    labels: List<String>,
    activeIndex: Int = values.lastIndex,
    modifier: Modifier = Modifier,
    primaryColor: Color = NourishNeonMint,
    secondaryColor: Color = NourishElectricTeal,
    barHeight: Dp = 88.dp
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 700, easing = FastOutSlowInEasing),
        label = "bar_reveal"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
        ) {
            if (values.isEmpty()) return@Canvas
            val count = values.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.42f).coerceIn(7.dp.toPx(), 18.dp.toPx())
            values.forEachIndexed { idx, rawVal ->
                val normalized = rawVal.coerceIn(0.08f, 1f) * reveal
                val h = size.height * normalized
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - h
                val isActive = idx == activeIndex
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.04f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
                val barBrush = if (isActive) {
                    Brush.verticalGradient(listOf(primaryColor, secondaryColor))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.40f),
                            secondaryColor.copy(alpha = 0.18f)
                        )
                    )
                }
                drawRoundRect(
                    brush = barBrush,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                labels.forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        color = if (idx == activeIndex) primaryColor else NourishMuted,
                        fontSize = 11.sp,
                        fontWeight = if (idx == activeIndex) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Compact spherical holographic AI orb with emerald-cyan-violet volumetric highlight.
 */
@Composable
fun HolographicAiBadgeOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    primaryColor: Color = NourishNeonMint,
    cyanColor: Color = NourishElectricTeal,
    violetColor: Color = NourishViolet,
    isAnimated: Boolean = true
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val pulseState = if (isAnimated && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "holo_orb")
        infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "holo_pulse"
        )
    } else {
        null
    }

    Canvas(modifier = modifier.size(size)) {
        val effectivePulse = pulseState?.value ?: 1f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.36f * effectivePulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyanColor.copy(alpha = 0.30f),
                    violetColor.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = center,
                radius = radius * 1.45f
            ),
            radius = radius * 1.45f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(NourishLavender, violetColor, cyanColor, primaryColor),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f),
                radius = radius * 0.52f
            ),
            radius = radius * 0.52f,
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
        )
    }
}

/**
 * GPU-accelerated pulsing status beacon with expanding concentric ring.
 * Respects system reduced motion preference.
 */
@Composable
fun LiveMotionBeacon(
    color: Color = NourishNeonMint,
    size: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val pulseFraction = if (!reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "live_beacon")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "beacon_wave"
        )
        value
    } else {
        0f
    }

    Box(
        modifier = modifier.size(size * 2.2f),
        contentAlignment = Alignment.Center
    ) {
        if (!reducedMotion) {
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        val s = 1f + pulseFraction * 1.15f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - pulseFraction) * 0.55f
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Compact animated stacked proportional bar showing Protein / Carbs / Fat caloric split.
 * Renders cleanly with zero synthetic values when totals are zero.
 */
@Composable
fun MacroDistributionBar(
    proteinGrams: Int,
    carbsGrams: Int,
    fatGrams: Int,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    showLegend: Boolean = false
) {
    val pCals = (proteinGrams.coerceAtLeast(0) * 4f)
    val cCals = (carbsGrams.coerceAtLeast(0) * 4f)
    val fCals = (fatGrams.coerceAtLeast(0) * 9f)
    val totalCals = pCals + cCals + fCals

    val targetP = if (totalCals > 0f) pCals / totalCals else 0f
    val targetC = if (totalCals > 0f) cCals / totalCals else 0f
    val targetF = if (totalCals > 0f) fCals / totalCals else 0f

    val animP by animateFloatAsState(targetValue = targetP, animationSpec = tween(550, easing = FastOutSlowInEasing), label = "macro_p")
    val animC by animateFloatAsState(targetValue = targetC, animationSpec = tween(600, easing = FastOutSlowInEasing), label = "macro_c")
    val animF by animateFloatAsState(targetValue = targetF, animationSpec = tween(650, easing = FastOutSlowInEasing), label = "macro_f")

    val proteinColor = NourishNeonMint
    val carbsColor = NourishElectricTeal
    val fatColor = NourishGold

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
        ) {
            drawRoundRect(
                color = NourishDeep2,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (totalCals > 0f) {
                val gap = 2.dp.toPx()
                val usableW = (size.width - gap * 2f).coerceAtLeast(0f)
                var x = 0f
                val wP = usableW * animP
                val wC = usableW * animC
                val wF = usableW * animF
                if (wP > 1f) {
                    drawRoundRect(
                        color = proteinColor,
                        topLeft = Offset(x, 0f),
                        size = Size(wP, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    x += wP + gap
                }
                if (wC > 1f) {
                    drawRoundRect(
                        color = carbsColor,
                        topLeft = Offset(x, 0f),
                        size = Size(wC, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    x += wC + gap
                }
                if (wF > 1f) {
                    drawRoundRect(
                        color = fatColor,
                        topLeft = Offset(x, 0f),
                        size = Size(wF, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
        }
        if (showLegend && totalCals > 0f) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MacroLegendDot(color = proteinColor, label = "P ${(targetP * 100).toInt()}%")
                MacroLegendDot(color = carbsColor, label = "C ${(targetC * 100).toInt()}%")
                MacroLegendDot(color = fatColor, label = "F ${(targetF * 100).toInt()}%")
            }
        }
    }
}

@Composable
private fun MacroLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = NourishMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Smooth GPU-accelerated multi-bar audio equalizer waveform for active voice interactions.
 * Automatically freezes calmly when system reduced-motion is enabled.
 */
@Composable
fun InteractiveVoiceWaveform(
    isActive: Boolean,
    isConnecting: Boolean = false,
    accentColor: Color = NourishNeonMint,
    secondaryColor: Color = NourishElectricTeal,
    barCount: Int = 9,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val phase = if ((isActive || isConnecting) && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "voice_waveform")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isConnecting) 1600 else 950, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "waveform_phase"
        )
        anim
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val count = barCount.coerceAtLeast(3)
        val gap = size.width / (count * 2.15f)
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        val midY = size.height / 2f
        for (i in 0 until count) {
            val centerFactor = 1f - kotlin.math.abs((i - (count - 1) / 2f) / ((count - 1) / 2f)) * 0.52f
            val wave = if (isActive && !reducedMotion) {
                (0.32f + 0.68f * ((sin(phase + i * 0.85f) + 1f) * 0.5f)) * centerFactor
            } else if (isConnecting && !reducedMotion) {
                (0.24f + 0.36f * ((sin(phase + i * 0.65f) + 1f) * 0.5f)) * centerFactor
            } else if (isActive) {
                0.55f * centerFactor
            } else {
                0.18f * centerFactor
            }
            val barH = (size.height * wave).coerceAtLeast(barWidth)
            val left = i * (barWidth + gap)
            val color = if (i % 2 == 0) accentColor else secondaryColor
            drawRoundRect(
                color = color.copy(alpha = if (isActive) 0.92f else 0.45f),
                topLeft = Offset(left, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Rotating chevron indicator for expandable cards and breakdown sections.
 */
@Composable
fun ExpandableWidgetChevron(
    expanded: Boolean,
    tint: Color = NourishMuted,
    contentDescription: String = if (expanded) "Collapse details" else "Expand details",
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "expand_chevron_rot"
    )
    Icon(
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
            .size(20.dp)
            .graphicsLayer { rotationZ = rotation }
    )
}

/**
 * Specification for a single concentric ring inside [MultiRingActivityGauge].
 */
data class ActivityRingSpec(
    val label: String,
    val progress: Float,
    val color: Color,
    val trackColor: Color? = null
)

/**
 * Concentric multi-ring activity gauge inspired by premium wellness trackers.
 * Smoothly animates each ring independently from real user metrics, respects reduced motion,
 * and paints a soft glowing indicator dot at each active arc head.
 */
@Composable
fun MultiRingActivityGauge(
    rings: List<ActivityRingSpec>,
    gaugeSize: Dp = 88.dp,
    strokeWidth: Dp = 7.dp,
    ringGap: Dp = 3.dp,
    modifier: Modifier = Modifier,
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val safeRings = rings.take(4)
    val animatedProgresses = safeRings.mapIndexed { idx, spec ->
        val clamped = if (spec.progress.isFinite()) spec.progress.coerceIn(0f, 1f) else 0f
        if (reducedMotion) {
            clamped
        } else {
            val anim by animateFloatAsState(
                targetValue = clamped,
                animationSpec = tween(
                    durationMillis = 650 + idx * 120,
                    easing = FastOutSlowInEasing
                ),
                label = "multi_ring_$idx"
            )
            anim
        }
    }

    val accessibilitySummary = safeRings.joinToString(", ") { spec ->
        val pct = if (spec.progress.isFinite()) (spec.progress.coerceIn(0f, 1f) * 100f).toInt() else 0
        "${spec.label} $pct percent"
    }

    Box(
        modifier = modifier
            .size(gaugeSize)
            .semantics {
                contentDescription = if (accessibilitySummary.isNotEmpty()) {
                    "Daily activity rings: $accessibilitySummary"
                } else {
                    "Daily activity rings"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val gapPx = ringGap.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            safeRings.forEachIndexed { idx, spec ->
                val inset = strokePx / 2f + idx * (strokePx + gapPx)
                val diameter = size.minDimension - inset * 2f
                if (diameter <= strokePx) return@forEachIndexed

                val topLeft = Offset(
                    x = center.x - diameter / 2f,
                    y = center.y - diameter / 2f
                )
                val arcSize = Size(diameter, diameter)
                val radius = diameter / 2f
                val track = spec.trackColor ?: spec.color.copy(alpha = 0.14f)

                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val p = animatedProgresses.getOrElse(idx) { 0f }
                if (p > 0.005f) {
                    val sweep = 360f * p
                    drawArc(
                        color = spec.color,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    if (p > 0.03f) {
                        val headRad = (-90.0 + sweep) * (PI / 180.0)
                        val dotCenter = Offset(
                            x = center.x + (radius * cos(headRad)).toFloat(),
                            y = center.y + (radius * sin(headRad)).toFloat()
                        )
                        drawCircle(
                            color = spec.color.copy(alpha = 0.34f),
                            radius = strokePx * 0.72f,
                            center = dotCenter
                        )
                        drawCircle(
                            color = NourishCream,
                            radius = strokePx * 0.28f,
                            center = dotCenter
                        )
                    }
                }
            }
        }
        if (content != null) {
            content()
        }
    }
}

/**
 * Animated hydration bottle/vessel gauge with smooth rising water level, gentle sine-wave
 * meniscus, subtle rising bubbles, and frosted glass sheen. Automatically freezes wave motion
 * when system reduced-motion is enabled.
 */
@Composable
fun AnimatedHydrationVessel(
    progress: Float,
    percent: Int,
    waterMl: Long,
    waterTargetMl: Long,
    vesselWidth: Dp = 84.dp,
    vesselHeight: Dp = 110.dp,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val safeTarget = waterTargetMl.coerceAtLeast(1L)
    val safeWater = waterMl.coerceAtLeast(0L)
    val clamped = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val goalReached = safeWater >= safeTarget

    val animatedLevel by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hydration_vessel_level"
    )

    val wavePhase = if (!reducedMotion && animatedLevel > 0.02f) {
        val infinite = rememberInfiniteTransition(label = "hydration_wave_loop")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hydration_wave_phase"
        )
        anim
    } else {
        0f
    }

    val topLiquidColor = if (goalReached) NourishNeonMint else NourishElectricTeal
    val bottomLiquidColor = if (goalReached) NourishBrandForest else Color(0xFF12465B)

    Box(
        modifier = modifier
            .size(width = vesselWidth, height = vesselHeight)
            .semantics {
                contentDescription = "Hydration bottle: $safeWater of $safeTarget milliliters, $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val capWidth = w * 0.42f
            val capHeight = h * 0.085f
            val neckWidth = w * 0.48f
            val neckTop = capHeight * 0.9f
            val shoulderY = h * 0.22f
            val bodyLeft = w * 0.10f
            val bodyRight = w * 0.90f
            val bodyBottom = h * 0.96f
            val cornerR = w * 0.18f

            // Subtle bottle cap
            drawRoundRect(
                color = if (goalReached) NourishSage.copy(alpha = 0.72f) else NourishCream.copy(alpha = 0.28f),
                topLeft = Offset((w - capWidth) / 2f, 0f),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(capHeight * 0.42f, capHeight * 0.42f)
            )

            val bottlePath = Path().apply {
                val nLeft = (w - neckWidth) / 2f
                val nRight = (w + neckWidth) / 2f
                moveTo(nLeft, neckTop)
                lineTo(nRight, neckTop)
                lineTo(nRight, neckTop + h * 0.055f)
                cubicTo(nRight, shoulderY * 0.85f, bodyRight, shoulderY * 0.90f, bodyRight, shoulderY + cornerR * 0.55f)
                lineTo(bodyRight, bodyBottom - cornerR)
                quadraticTo(bodyRight, bodyBottom, bodyRight - cornerR, bodyBottom)
                lineTo(bodyLeft + cornerR, bodyBottom)
                quadraticTo(bodyLeft, bodyBottom, bodyLeft, bodyBottom - cornerR)
                lineTo(bodyLeft, shoulderY + cornerR * 0.55f)
                cubicTo(bodyLeft, shoulderY * 0.90f, nLeft, shoulderY * 0.85f, nLeft, neckTop + h * 0.055f)
                close()
            }

            // Glass vessel fill background
            drawPath(
                path = bottlePath,
                color = NourishDeep2.copy(alpha = 0.92f)
            )

            // Liquid clipped inside bottle silhouette
            clipPath(bottlePath) {
                val innerTop = shoulderY * 0.88f
                val innerHeight = (bodyBottom - innerTop).coerceAtLeast(1f)
                val fillY = bodyBottom - innerHeight * animatedLevel.coerceIn(0f, 1f)

                if (animatedLevel > 0.005f) {
                    val waveAmp = if (reducedMotion || animatedLevel >= 0.99f) 0f else (h * 0.024f)
                    val wavePath = Path().apply {
                        moveTo(bodyLeft - 2f, bodyBottom + 2f)
                        lineTo(bodyLeft - 2f, fillY)
                        val steps = 18
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val x = bodyLeft + (bodyRight - bodyLeft) * t
                            val y = fillY + sin(wavePhase + t * PI * 2.0).toFloat() * waveAmp
                            lineTo(x, y)
                        }
                        lineTo(bodyRight + 2f, bodyBottom + 2f)
                        close()
                    }
                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(topLiquidColor.copy(alpha = 0.88f), bottomLiquidColor),
                            startY = fillY,
                            endY = bodyBottom
                        )
                    )

                    // Subtle secondary crest highlight
                    val crestPath = Path().apply {
                        val steps = 18
                        for (i in 0..steps) {
                            val t = i / steps.toFloat()
                            val x = bodyLeft + (bodyRight - bodyLeft) * t
                            val y = fillY + sin(wavePhase + t * PI * 2.0).toFloat() * waveAmp
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = crestPath,
                        color = NourishCream.copy(alpha = 0.42f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Soft rising micro-bubbles inside liquid
                    if (!reducedMotion && animatedLevel > 0.16f) {
                        val normPhase = (wavePhase / (2.0 * PI)).toFloat()
                        val bubbles = listOf(
                            Triple(0.32f, 0.0f, 2.2.dp.toPx()),
                            Triple(0.62f, 0.37f, 1.8.dp.toPx()),
                            Triple(0.48f, 0.71f, 1.4.dp.toPx())
                        )
                        bubbles.forEach { (xFrac, offset, r) ->
                            val travel = (normPhase + offset) % 1f
                            val bY = bodyBottom - (bodyBottom - fillY - r * 2f).coerceAtLeast(1f) * travel
                            val bX = bodyLeft + (bodyRight - bodyLeft) * xFrac + sin(wavePhase + offset * 6f).toFloat() * 2.dp.toPx()
                            drawCircle(
                                color = NourishCream.copy(alpha = (1f - travel) * 0.36f),
                                radius = r,
                                center = Offset(bX, bY)
                            )
                        }
                    }
                }

                // Graduated frosted measurement ticks on the right inner wall
                for (mark in 1..3) {
                    val markY = bodyBottom - innerHeight * (mark / 4f)
                    val tickW = if (mark == 2) w * 0.14f else w * 0.09f
                    drawLine(
                        color = NourishCream.copy(alpha = 0.22f),
                        start = Offset(bodyRight - tickW - 2.dp.toPx(), markY),
                        end = Offset(bodyRight - 3.dp.toPx(), markY),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Subtle vertical glass specular highlight on the left edge
                drawLine(
                    color = NourishCream.copy(alpha = 0.18f),
                    start = Offset(bodyLeft + w * 0.11f, shoulderY + h * 0.08f),
                    end = Offset(bodyLeft + w * 0.11f, bodyBottom - h * 0.14f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Crisp outer glass rim
            drawPath(
                path = bottlePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (goalReached) NourishSage.copy(alpha = 0.65f) else NourishCream.copy(alpha = 0.34f),
                        if (goalReached) NourishNeonMint.copy(alpha = 0.50f) else NourishElectricTeal.copy(alpha = 0.32f)
                    )
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = vesselHeight * 0.22f)
        ) {
            Text(
                text = "$percent%",
                color = if (goalReached) NourishCream else NourishOat,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (goalReached) "full" else "filled",
                color = if (goalReached) NourishSage else NourishMint.copy(alpha = 0.85f),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

