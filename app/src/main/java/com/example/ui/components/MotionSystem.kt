package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalDisplaySettings
import com.example.ui.theme.PayamYarTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Unified single motion system:
 * - Spring stiffness ~300, damping ~28 (dampingRatio ≈ 0.81)
 * - Micro interactions: 150ms
 * - Screen / layout transitions: 280-320ms
 * - Automatically honors prefers-reduced-motion via LocalDisplaySettings.
 */
object MotionTokens {
    const val SPRING_STIFFNESS = 300f
    const val SPRING_DAMPING_RATIO = 0.81f
    const val SPRING_BOUNCY_RATIO = 0.60f

    const val MICRO_DURATION_MS = 150
    const val TRANSITION_DURATION_MS = 300
    const val STAGGER_DELAY_MS = 30L
    const val MAX_STAGGER_INDEX = 8

    fun <T> standardSpring(reduceMotion: Boolean): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS
        )

    fun <T> bouncySpring(reduceMotion: Boolean): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else spring(
            dampingRatio = SPRING_BOUNCY_RATIO,
            stiffness = SPRING_STIFFNESS
        )

    fun <T> microTween(reduceMotion: Boolean): androidx.compose.animation.core.FiniteAnimationSpec<T> =
        if (reduceMotion) snap() else tween(
            durationMillis = MICRO_DURATION_MS,
            easing = FastOutSlowInEasing
        )

    fun <T> transitionTween(reduceMotion: Boolean): TweenSpec<T> =
        tween(
            durationMillis = if (reduceMotion) 0 else TRANSITION_DURATION_MS,
            easing = FastOutSlowInEasing
        )

    val standardSpringFloat: SpringSpec<Float> = spring(
        dampingRatio = SPRING_DAMPING_RATIO,
        stiffness = SPRING_STIFFNESS
    )
}

/**
 * 60fps press-feedback scale modifier (scales down to 0.97 on press, springs back on release).
 * Animates only GPU transform via graphicsLayer.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f,
    enabled: Boolean = true
): Modifier = composed {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = MotionTokens.SPRING_DAMPING_RATIO,
            stiffness = 450f
        ),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Staggered list item entrance: fades in and slides 12dp -> 0dp with 35ms stagger per row.
 * Uses only GPU transform & alpha.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    // Skip Animatable & coroutine overhead completely for reduced motion or below-the-fold scrolled rows
    if (reduceMotion || index >= MotionTokens.MAX_STAGGER_INDEX) {
        Box(modifier = modifier) {
            content()
        }
        return
    }

    val density = LocalDensity.current
    val initialOffsetPx = remember(density) { with(density) { 12.dp.toPx() } }

    var hasEntered by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(0f) }
    val translationY = remember { Animatable(initialOffsetPx) }

    LaunchedEffect(Unit) {
        if (hasEntered) {
            alpha.snapTo(1f)
            translationY.snapTo(0f)
            return@LaunchedEffect
        }
        if (index > 0) {
            delay(index * MotionTokens.STAGGER_DELAY_MS)
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
        launch {
            translationY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = MotionTokens.SPRING_DAMPING_RATIO,
                    stiffness = MotionTokens.SPRING_STIFFNESS
                )
            )
        }
        hasEntered = true
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = translationY.value
        }
    ) {
        content()
    }
}

/**
 * Soft ambient glowing aurora orb inspired by the showcase centerpiece.
 * GPU-friendly Canvas radial gradients with slow breathing and orbital drift.
 */
@Composable
fun AmbientAuroraOrb(
    modifier: Modifier = Modifier,
    primaryAccent: Color = PayamYarTokens.Colors.AccentBlue,
    secondaryAccent: Color = PayamYarTokens.Colors.AccentPurple,
    tertiaryAccent: Color = PayamYarTokens.Colors.AccentTeal,
    orbSize: Dp = 112.dp
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val angle: Float
    val pulse: Float

    if (reduceMotion) {
        angle = 0.6f
        pulse = 1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "ambientOrb")
        val animatedAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbOrbit"
        )
        val animatedPulse by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbPulse"
        )
        angle = animatedAngle
        pulse = animatedPulse
    }

    Canvas(
        modifier = modifier
            .size(orbSize)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val drift = r * 0.18f

        // Outer soft aurora halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAccent.copy(alpha = 0.28f),
                    secondaryAccent.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = Offset(cx, cy)
        )

        // Orbiting teal / cyan lobe
        val c1 = Offset(cx + cos(angle) * drift, cy + sin(angle) * drift)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tertiaryAccent.copy(alpha = 0.55f),
                    primaryAccent.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = c1,
                radius = r * 0.62f
            ),
            radius = r * 0.62f,
            center = c1
        )

        // Counter-orbiting violet lobe
        val c2 = Offset(cx - cos(angle * 0.85f) * drift, cy - sin(angle * 0.85f) * drift)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.50f),
                    primaryAccent.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = c2,
                radius = r * 0.58f
            ),
            radius = r * 0.58f,
            center = c2
        )

        // Luminous core sphere highlight
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    primaryAccent.copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = Offset(cx - r * 0.12f, cy - r * 0.14f),
                radius = r * 0.44f
            ),
            radius = r * 0.44f,
            center = Offset(cx, cy)
        )
    }
}

/**
 * Three-dot wave typing indicator respecting prefers-reduced-motion.
 */
@Composable
fun TypingWaveIndicator(
    modifier: Modifier = Modifier,
    dotColor: Color = PayamYarTokens.Colors.TextSecondary,
    dotSize: Dp = 6.dp
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val density = LocalDensity.current
    val maxBouncePx = remember(density) { with(density) { 4.dp.toPx() } }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(PayamYarTokens.Radii.Pill))
            .background(PayamYarTokens.Colors.ReceivedBubble)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (reduceMotion) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.7f))
                )
            }
        } else {
            val infinite = rememberInfiniteTransition(label = "typingWave")
            val phase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1050, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "typingPhase"
            )
            repeat(3) { idx ->
                val wave = sin(phase - idx * 0.85f).coerceAtLeast(0f)
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .graphicsLayer {
                            translationY = -wave * maxBouncePx
                            alpha = 0.45f + 0.55f * wave
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

/**
 * Shimmer skeleton placeholder list matching the grouped rounded card aesthetic.
 */
@Composable
fun SkeletonConversationList(
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val shimmerAlpha = if (reduceMotion) {
        0.55f
    } else {
        val infinite = rememberInfiniteTransition(label = "skeletonShimmer")
        val a by infinite.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "shimmerAlpha"
        )
        a
    }

    val boneColor = PayamYarTokens.Colors.SurfacePill.copy(alpha = shimmerAlpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        repeat(2) { groupIdx ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .width(if (groupIdx == 0) 64.dp else 82.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(boneColor)
                )
                Surface(
                    shape = RoundedCornerShape(PayamYarTokens.Radii.Card),
                    color = PayamYarTokens.Colors.SurfaceCard,
                    border = BorderStroke(1.dp, PayamYarTokens.Colors.HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        repeat(if (groupIdx == 0) 2 else 3) { rowIdx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(boneColor)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (rowIdx % 2 == 0) 0.56f else 0.44f)
                                            .height(13.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(boneColor)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.84f)
                                            .height(11.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(boneColor.copy(alpha = shimmerAlpha * 0.65f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(boneColor.copy(alpha = shimmerAlpha * 0.7f))
                                )
                            }
                            if (rowIdx < (if (groupIdx == 0) 1 else 2)) {
                                HorizontalDivider(
                                    color = PayamYarTokens.Colors.HairlineDivider,
                                    thickness = 0.7.dp,
                                    modifier = Modifier.padding(start = 70.dp, end = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Elastic horizontal swipe row that mirrors cleanly in RTL and triggers haptic feedback
 * when crossing the action threshold (start-to-end = Pin, end-to-start = Archive / Delete).
 */
@Composable
fun SwipeableConversationRow(
    enabled: Boolean,
    isPinned: Boolean,
    onSwipePin: () -> Unit,
    onSwipeArchive: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalDisplaySettings.current.reduceMotion
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val actionThresholdPx = remember(density) { with(density) { 82.dp.toPx() } }
    val deleteThresholdPx = remember(density) { with(density) { 150.dp.toPx() } }
    val maxDragPx = remember(density) { with(density) { 176.dp.toPx() } }

    val offsetX = remember { Animatable(0f) }
    var crossedPin by remember { mutableStateOf(false) }
    var crossedArchive by remember { mutableStateOf(false) }
    var crossedDelete by remember { mutableStateOf(false) }

    val currentOffset = offsetX.value
    // Logical direction: positive = start-to-end (Pin), negative = end-to-start (Archive/Delete)
    val logicalOffset = if (isRtl) -currentOffset else currentOffset
    val isPinSide = logicalOffset > 6f
    val isArchiveSide = logicalOffset < -6f
    val isDeleteZone = logicalOffset < -deleteThresholdPx

    Box(modifier = modifier.fillMaxWidth()) {
        // Revealed background action pills (only composed/visible while dragging)
        if (abs(currentOffset) > 4f) {
            val bgAccent = when {
                isPinSide -> PayamYarTokens.Colors.AccentBlue
                isDeleteZone -> PayamYarTokens.Colors.AccentRose
                else -> PayamYarTokens.Colors.AccentAmber
            }
            val progress = (abs(logicalOffset) / actionThresholdPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgAccent.copy(alpha = 0.14f + 0.12f * progress))
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isPinSide) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .graphicsLayer {
                            val s = 0.72f + 0.32f * progress
                            scaleX = s
                            scaleY = s
                            alpha = progress
                        }
                        .clip(CircleShape)
                        .background(bgAccent.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isPinSide -> Icons.Rounded.PushPin
                            isDeleteZone -> Icons.Rounded.DeleteOutline
                            else -> Icons.Rounded.Archive
                        },
                        contentDescription = when {
                            isPinSide -> if (isPinned) "Unpin" else "Pin"
                            isDeleteZone -> "Delete"
                            else -> "Archive"
                        },
                        tint = bgAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Foreground conversation row with elastic resistance
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
                .then(
                    if (enabled) {
                        Modifier.pointerInput(isRtl, enabled) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val finalLogical = if (isRtl) -offsetX.value else offsetX.value
                                    when {
                                        finalLogical >= actionThresholdPx -> onSwipePin()
                                        finalLogical <= -deleteThresholdPx -> onSwipeDelete()
                                        finalLogical <= -actionThresholdPx -> onSwipeArchive()
                                    }
                                    crossedPin = false
                                    crossedArchive = false
                                    crossedDelete = false
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = MotionTokens.standardSpring(reduceMotion)
                                        )
                                    }
                                },
                                onDragCancel = {
                                    crossedPin = false
                                    crossedArchive = false
                                    crossedDelete = false
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = MotionTokens.standardSpring(reduceMotion)
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        // Apply elastic resistance past the first threshold
                                        val current = offsetX.value
                                        val damped = if (abs(current) > actionThresholdPx) {
                                            dragAmount * 0.45f
                                        } else {
                                            dragAmount * 0.92f
                                        }
                                        val next = (current + damped).coerceIn(-maxDragPx, maxDragPx)
                                        offsetX.snapTo(next)

                                        val nextLogical = if (isRtl) -next else next
                                        if (nextLogical >= actionThresholdPx && !crossedPin) {
                                            crossedPin = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else if (nextLogical < actionThresholdPx) {
                                            crossedPin = false
                                        }

                                        if (nextLogical <= -actionThresholdPx && !crossedArchive) {
                                            crossedArchive = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else if (nextLogical > -actionThresholdPx) {
                                            crossedArchive = false
                                        }

                                        if (nextLogical <= -deleteThresholdPx && !crossedDelete) {
                                            crossedDelete = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } else if (nextLogical > -deleteThresholdPx) {
                                            crossedDelete = false
                                        }
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
        }
    }
}
