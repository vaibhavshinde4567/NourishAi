package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.nourishSharedBounds(key: Any): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val navScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope != null && navScope != null) {
        with(sharedScope) {
            sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = navScope
            )
        }
    } else {
        this
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.nourishSharedElement(key: Any): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val navScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope != null && navScope != null) {
        with(sharedScope) {
            sharedElement(
                state = rememberSharedContentState(key = key),
                animatedVisibilityScope = navScope
            )
        }
    } else {
        this
    }
}

/**
 * Consistent Compose AnimatedVisibility wrapper for main view components and editorial sections.
 * Triggers a smooth fade + subtle vertical slide-in on mount and supports reactive visibility changes.
 */
@Composable
fun NourishMotionSection(
    visible: Boolean = true,
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    if (reducedMotion) {
        if (visible) {
            Box(modifier = modifier) { content() }
        }
        return
    }
    val visibleState = remember { MutableTransitionState(false) }
    LaunchedEffect(visible, delayMillis) {
        if (visible && delayMillis > 0) {
            delay(delayMillis.toLong())
        }
        visibleState.targetState = visible
    }
    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(NourishMotion.StandardMs, easing = NourishMotion.StandardEasing)) +
            slideInVertically(
                animationSpec = tween(NourishMotion.EmphasizedMs, easing = NourishMotion.StandardEasing),
                initialOffsetY = { (it / 8).coerceIn(12, 42) }
            ) +
            expandVertically(
                animationSpec = tween(NourishMotion.StandardMs, easing = NourishMotion.StandardEasing)
            ),
        exit = fadeOut(animationSpec = tween(NourishMotion.FastMs, easing = NourishMotion.StandardEasing)) +
            slideOutVertically(
                animationSpec = tween(NourishMotion.FastMs, easing = NourishMotion.StandardEasing),
                targetOffsetY = { (it / 10).coerceIn(8, 28) }
            ) +
            shrinkVertically(
                animationSpec = tween(NourishMotion.FastMs, easing = NourishMotion.StandardEasing)
            )
    ) {
        content()
    }
}

/**
 * Shared motion tokens and transition specs for Nourish AI.
 * Durations stay concise (~150–320ms) and honor system reduced-motion settings.
 */
object NourishMotion {
    const val FastMs = 150
    const val StandardMs = 240
    const val EmphasizedMs = 320
    const val StaggerStepMs = 35
    const val MaxStaggerItems = 8

    val StandardEasing = FastOutSlowInEasing

    fun <T> standardTween(durationMillis: Int = StandardMs) =
        tween<T>(durationMillis = durationMillis, easing = StandardEasing)

    fun <S> AnimatedContentTransitionScope<S>.screenTransition(
        isNavigatingBack: Boolean = false,
        reducedMotion: Boolean = false
    ): ContentTransform {
        if (reducedMotion) {
            return fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))
        }
        val enterDir = if (isNavigatingBack) {
            AnimatedContentTransitionScope.SlideDirection.End
        } else {
            AnimatedContentTransitionScope.SlideDirection.Start
        }
        val exitDir = if (isNavigatingBack) {
            AnimatedContentTransitionScope.SlideDirection.Start
        } else {
            AnimatedContentTransitionScope.SlideDirection.End
        }
        return (fadeIn(animationSpec = tween(220, delayMillis = 40, easing = StandardEasing)) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = StandardEasing)) +
            fadeSlideIn(enterDir)) togetherWith
            (fadeOut(animationSpec = tween(150, easing = StandardEasing)) +
                scaleOut(targetScale = 0.99f, animationSpec = tween(150, easing = StandardEasing)) +
                fadeSlideOut(exitDir))
    }

    private fun <S> AnimatedContentTransitionScope<S>.fadeSlideIn(
        direction: AnimatedContentTransitionScope.SlideDirection
    ) = slideIntoContainer(
        towards = direction,
        animationSpec = tween(240, delayMillis = 30, easing = StandardEasing),
        initialOffset = { fullSize -> fullSize / 4 }
    )

    private fun <S> AnimatedContentTransitionScope<S>.fadeSlideOut(
        direction: AnimatedContentTransitionScope.SlideDirection
    ) = slideOutOfContainer(
        towards = direction,
        animationSpec = tween(160, easing = StandardEasing),
        targetOffset = { fullSize -> fullSize / 5 }
    )
}

/**
 * Checks Android's animator duration scale setting cleanly so continuous motion honors
 * system reduced-motion accessibility preferences without crashing in Robolectric or preview environments.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Tactile press-scale modifier that works cleanly alongside Material Buttons, Cards, or FilterChips
 * that accept a shared [interactionSource].
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Interactive tactile spring scale effect when tapping any card, button, or widget.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Continuous subtle breathing pulse animation for hero widgets and AI orbs.
 */
@Composable
fun rememberBreathingScale(
    minScale: Float = 0.98f,
    maxScale: Float = 1.02f,
    durationMillis: Int = 2800
): Float {
    if (rememberReducedMotionEnabled()) return 1f
    val infiniteTransition = rememberInfiniteTransition(label = "breathing_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    return scale
}

/**
 * Continuous glowing alpha pulse animation for badges and status indicators.
 */
@Composable
fun rememberGlowingAlpha(
    minAlpha: Float = 0.45f,
    maxAlpha: Float = 0.95f,
    durationMillis: Int = 2200
): Float {
    if (rememberReducedMotionEnabled()) return (minAlpha + maxAlpha) * 0.5f
    val infiniteTransition = rememberInfiniteTransition(label = "glowing_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    return alpha
}

/**
 * Smooth vertical floating offset for layered visual elements.
 */
@Composable
fun rememberFloatingOffset(
    amplitudeDp: Float = 5f,
    durationMillis: Int = 3600,
    phaseOffsetMillis: Int = 0
): Dp {
    if (rememberReducedMotionEnabled()) return 0.dp
    val infiniteTransition = rememberInfiniteTransition(label = "floating_offset")
    val offset by infiniteTransition.animateFloat(
        initialValue = -amplitudeDp,
        targetValue = amplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(phaseOffsetMillis)
        ),
        label = "float_dp"
    )
    return offset.dp
}

/**
 * Subtle staggered fade-and-rise entrance modifier for editorial blocks and cards.
 * Caps stagger at [NourishMotion.MaxStaggerItems] so long lists appear immediately without lag.
 */
fun Modifier.staggeredEntrance(
    index: Int = 0,
    stepDelayMillis: Int = 40
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val shouldAnimate = !reducedMotion && index < NourishMotion.MaxStaggerItems
    var visible by remember(index) { mutableStateOf(!shouldAnimate) }
    LaunchedEffect(index, shouldAnimate) {
        if (shouldAnimate && !visible) {
            if (index > 0) delay((index.coerceAtMost(NourishMotion.MaxStaggerItems - 1) * stepDelayMillis).toLong())
            visible = true
        }
    }
    if (!shouldAnimate) {
        this
    } else {
        val alpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(durationMillis = NourishMotion.StandardMs, easing = FastOutSlowInEasing),
            label = "entrance_alpha"
        )
        val translationY by animateFloatAsState(
            targetValue = if (visible) 0f else 12f,
            animationSpec = tween(durationMillis = NourishMotion.EmphasizedMs, easing = FastOutSlowInEasing),
            label = "entrance_ty"
        )
        this.graphicsLayer {
            this.alpha = alpha
            this.translationY = translationY
        }
    }
}

/**
 * Helper composable for LazyColumn / Column items using the capped staggered entrance.
 */
@Composable
fun AnimatedListItem(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMillis: Int = NourishMotion.StaggerStepMs,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.staggeredEntrance(index = index, stepDelayMillis = stepDelayMillis)) {
        content()
    }
}

/**
 * Smoothly animates a progress ratio or chart bar height on mount and updates.
 */
@Composable
fun rememberAnimatedProgress(
    target: Float,
    durationMillis: Int = NourishMotion.EmphasizedMs,
    animateOnAppear: Boolean = true
): Float {
    val reducedMotion = rememberReducedMotionEnabled()
    val clamped = target.coerceIn(0f, 1f)
    if (reducedMotion) return clamped
    var appeared by remember { mutableStateOf(!animateOnAppear) }
    LaunchedEffect(Unit) {
        appeared = true
    }
    val value by animateFloatAsState(
        targetValue = if (appeared) clamped else 0f,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "animated_progress"
    )
    return value
}

/**
 * Smoothly animates integer counters and stat numbers on updates.
 */
@Composable
fun rememberAnimatedInt(
    target: Int,
    durationMillis: Int = NourishMotion.EmphasizedMs
): Int {
    val reducedMotion = rememberReducedMotionEnabled()
    if (reducedMotion) return target
    val value by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
        label = "animated_int"
    )
    return value
}

/**
 * Refined matte obsidian surface with crisp directional 0.75dp top-edge specular hairline.
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = NourishCard,
    borderWidth: Dp = 0.75.dp,
    borderColor: Color = NourishLine
): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            colors = listOf(
                backgroundColor.copy(alpha = 0.94f),
                NourishDeep2.copy(alpha = 0.98f)
            )
        )
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                borderColor.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.03f)
            )
        ),
        shape = shape
    )

/**
 * Matte tonal architectural surface (without harsh glowing borders) for asymmetric bento grids.
 */
fun Modifier.matteSlab(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color = NourishForestSlab,
    borderColor: Color = NourishLine
): Modifier = this
    .clip(shape)
    .background(surfaceColor)
    .border(width = 0.75.dp, color = borderColor, shape = shape)

/**
 * Restrained emerald rim highlight card strictly for key milestones or focal states.
 */
fun Modifier.neonGlowCard(
    shape: Shape = RoundedCornerShape(20.dp),
    accentColor: Color = NourishNeonMint
): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.08f),
                NourishCard.copy(alpha = 0.95f),
                NourishDeep2.copy(alpha = 0.98f)
            )
        )
    )
    .border(
        width = 0.85.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.10f),
                accentColor.copy(alpha = 0.08f)
            )
        ),
        shape = shape
    )

/**
 * Studio AI surface modifier reserved exclusively for Nutri AI, Voice Coach, and live diagnostic modules.
 */
fun Modifier.aiGlowCard(
    shape: Shape = RoundedCornerShape(22.dp),
    primaryGlow: Color = NourishElectricTeal,
    secondaryGlow: Color = NourishViolet
): Modifier = this
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = listOf(
                primaryGlow.copy(alpha = 0.09f),
                secondaryGlow.copy(alpha = 0.08f),
                NourishCard.copy(alpha = 0.96f),
                NourishDeep2.copy(alpha = 0.99f)
            )
        )
    )
    .border(
        width = 0.85.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                primaryGlow.copy(alpha = 0.42f),
                secondaryGlow.copy(alpha = 0.30f),
                NourishNeonMint.copy(alpha = 0.18f)
            )
        ),
        shape = shape
    )
