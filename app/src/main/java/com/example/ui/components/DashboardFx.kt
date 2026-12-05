package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.QuicksandFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * DASHBOARD FX — Motion design tokens, financial mood engine, reveal system,
 * 3D tilt tactile press, sparkline path drawer, confetti burst, and skeletons.
 */
object DashboardMotionTokens {
    const val REVEAL_DURATION_MS = 420
    const val STAGGER_STEP_MS = 75
    const val CHART_DRAW_MS = 720
    const val BAR_SPRING_DELAY_MS = 120
    const val SKELETON_MS = 280L

    val EaseOutQuint = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val SpringBouncy = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow
    )
    val SpringSnappy = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )

    val MoodGreenLight = Color(0xFF0FA157)
    val MoodGreenDark = Color(0xFF28C67E)
    val MoodAmberLight = Color(0xFFF0A93A)
    val MoodAmberDark = Color(0xFFF5B94B)
    val MoodCoralLight = Color(0xFFF2593B)
    val MoodCoralDark = Color(0xFFFF8563)
}

enum class FinancialHealthTier(val label: String, val emoji: String) {
    SAVING_WELL("Saving Well", "🌿"),
    WARNING("Watch Spending", "⚡"),
    OVERSPENDING("Overspending", "🔥")
}

data class FinancialMood(
    val tier: FinancialHealthTier,
    val savingsRate: Float,
    val accentColor: Color,
    val glowColor: Color
)

fun moodFromSavingsRate(
    income: Double,
    expense: Double,
    isDark: Boolean
): FinancialMood {
    val rawRate = when {
        income > 0.0 -> ((income - expense) / income).toFloat()
        expense > 0.0 -> -1f
        else -> 0.35f // Fresh slate defaults to calm healthy mood
    }
    val clamped = rawRate.coerceIn(-1f, 1f)
    return when {
        clamped >= 0.25f -> FinancialMood(
            tier = FinancialHealthTier.SAVING_WELL,
            savingsRate = clamped.coerceIn(0f, 1f),
            accentColor = if (isDark) DashboardMotionTokens.MoodGreenDark else DashboardMotionTokens.MoodGreenLight,
            glowColor = Color(0xFF2FD98A)
        )
        clamped >= 0.05f -> FinancialMood(
            tier = FinancialHealthTier.WARNING,
            savingsRate = clamped.coerceIn(0f, 1f),
            accentColor = if (isDark) DashboardMotionTokens.MoodAmberDark else DashboardMotionTokens.MoodAmberLight,
            glowColor = Color(0xFFF5B94B)
        )
        else -> FinancialMood(
            tier = FinancialHealthTier.OVERSPENDING,
            savingsRate = clamped.coerceIn(0f, 1f),
            accentColor = if (isDark) DashboardMotionTokens.MoodCoralDark else DashboardMotionTokens.MoodCoralLight,
            glowColor = Color(0xFFFF7A55)
        )
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Staggered fade + slide + scale reveal using graphicsLayer only (no layout thrashing).
 */
@Composable
fun AnimatedRevealBlock(
    staggerIndex: Int,
    triggerKey: Any,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(triggerKey, reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            delay((staggerIndex.coerceAtMost(10) * DashboardMotionTokens.STAGGER_STEP_MS).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DashboardMotionTokens.REVEAL_DURATION_MS,
                    easing = DashboardMotionTokens.EaseOutQuint
                )
            )
        }
    }

    val p = progress.value
    Box(
        modifier = modifier.graphicsLayer {
            alpha = p
            translationY = (1f - p) * 24.dp.toPx()
            val sc = 0.96f + 0.04f * p
            scaleX = sc
            scaleY = sc
        }
    ) {
        content()
    }
}

/**
 * Tactile 3D press tilt + scale + haptic tick on touch without blocking clicks/scrolls.
 */
fun Modifier.tiltOnPress(
    reducedMotion: Boolean,
    onTap: (() -> Unit)? = null
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var pressed by remember { mutableStateOf(false) }
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.968f else 1f,
        animationSpec = DashboardMotionTokens.SpringSnappy,
        label = "tiltScale"
    )
    val rotX by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) targetRotX else 0f,
        animationSpec = DashboardMotionTokens.SpringSnappy,
        label = "tiltRotX"
    )
    val rotY by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) targetRotY else 0f,
        animationSpec = DashboardMotionTokens.SpringSnappy,
        label = "tiltRotY"
    )

    this
        .onSizeChanged { boxSize = it }
        .pointerInput(reducedMotion, onTap) {
            detectTapGestures(
                onPress = { offset ->
                    pressed = true
                    if (!reducedMotion && boxSize.width > 0 && boxSize.height > 0) {
                        val nx = ((offset.x / boxSize.width) - 0.5f) * 2f
                        val ny = ((offset.y / boxSize.height) - 0.5f) * 2f
                        targetRotX = (-ny * 6f).coerceIn(-6f, 6f)
                        targetRotY = (nx * 6f).coerceIn(-6f, 6f)
                    }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    tryAwaitRelease()
                    pressed = false
                    targetRotX = 0f
                    targetRotY = 0f
                },
                onTap = { onTap?.invoke() }
            )
        }
        .graphicsLayer {
            cameraDistance = 12f * density
            scaleX = scale
            scaleY = scale
            rotationX = rotX
            rotationY = rotY
        }
}

/**
 * 7-day sparkline drawn with PathMeasure stroke progression.
 */
@Composable
fun SparklineCanvas(
    values: List<Double>,
    lineColor: Color,
    triggerKey: Any,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(triggerKey, values, reducedMotion) {
        if (reducedMotion) {
            drawProgress.snapTo(1f)
        } else {
            drawProgress.snapTo(0f)
            delay(180L)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = DashboardMotionTokens.CHART_DRAW_MS,
                    easing = DashboardMotionTokens.EaseOutQuint
                )
            )
        }
    }

    val safeVals = if (values.size >= 2) values else listOf(0.0, 0.0)
    val maxVal = safeVals.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
    val minVal = safeVals.minOrNull() ?: 0.0
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "7-day trend sparkline"
        }
    ) {
        val padY = 3.dp.toPx()
        val usableH = (size.height - padY * 2).coerceAtLeast(1f)
        val stepX = size.width / (safeVals.size - 1).coerceAtLeast(1)

        val pts = safeVals.mapIndexed { idx, v ->
            val x = idx * stepX
            val norm = if (safeVals.all { it == 0.0 }) 0.15f else ((v - minVal) / range).toFloat()
            val y = size.height - padY - norm * usableH
            Offset(x, y)
        }

        val fullPath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }

        val measure = PathMeasure().apply { setPath(fullPath, false) }
        val segPath = Path()
        val p = drawProgress.value.coerceIn(0f, 1f)
        measure.getSegment(0f, measure.length * p, segPath, true)

        drawPath(
            path = segPath,
            color = lineColor.copy(alpha = 0.85f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        if (p > 0.92f) {
            val last = pts.last()
            drawCircle(
                color = lineColor,
                radius = 2.8.dp.toPx(),
                center = last,
                alpha = ((p - 0.92f) / 0.08f).coerceIn(0f, 1f)
            )
        }
    }
}

private data class ConfettiParticle(
    val xFrac: Float,
    val yStart: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val initialAngle: Float,
    val color: Color
)

/**
 * Lightweight 40-particle confetti burst on Canvas with automatic cleanup.
 */
@Composable
fun ConfettiBurstOverlay(
    visible: Boolean,
    reducedMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible || reducedMotion) return

    val particles = remember {
        val palette = listOf(
            Color(0xFF0FA157),
            Color(0xFFF0A93A),
            Color(0xFF2E7FD6),
            Color(0xFF7C5CE0),
            Color(0xFFF2593B),
            Color(0xFF2FD98A)
        )
        val rng = Random(System.currentTimeMillis())
        List(40) { idx ->
            val angle = rng.nextFloat() * PI.toFloat() * 2f
            val speed = 140f + rng.nextFloat() * 260f
            ConfettiParticle(
                xFrac = 0.25f + rng.nextFloat() * 0.5f,
                yStart = 0.16f + rng.nextFloat() * 0.1f,
                vx = cos(angle) * speed,
                vy = -absPositive(sin(angle)) * speed * 1.1f - 90f,
                sizeDp = 5f + rng.nextFloat() * 5f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 420f,
                initialAngle = rng.nextFloat() * 360f,
                color = palette[idx % palette.size]
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNs = withFrameNanos { it }
        while (elapsedSec < 2.1f) {
            withFrameNanos { now ->
                elapsedSec = (now - startNs) / 1_000_000_000f
            }
        }
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = elapsedSec
        val gravity = 520f
        val fade = (1f - ((t - 1.35f) / 0.75f)).coerceIn(0f, 1f)
        particles.forEach { pt ->
            val px = size.width * pt.xFrac + pt.vx * t
            val py = size.height * pt.yStart + pt.vy * t + 0.5f * gravity * t * t
            if (py < size.height + 40f) {
                val deg = pt.initialAngle + pt.rotationSpeed * t
                val s = pt.sizeDp.dp.toPx()
                rotate(degrees = deg, pivot = Offset(px, py)) {
                    drawRect(
                        color = pt.color.copy(alpha = fade),
                        topLeft = Offset(px - s / 2f, py - s * 0.35f),
                        size = androidx.compose.ui.geometry.Size(s, s * 0.7f)
                    )
                }
            }
        }
    }
}

private fun absPositive(v: Float): Float = if (v < 0f) -v else v

/**
 * Animated floating piggy/₹ illustration for empty dashboard or breakdown states.
 */
@Composable
fun AnimatedEmptyIllustration(
    title: String,
    subtitle: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    val bobOffset = if (reducedMotion) {
        0f
    } else {
        val inf = rememberInfiniteTransition(label = "emptyBob")
        val v by inf.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bobY"
        )
        v
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .offset(y = bobOffset.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(colors.gold.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(colors.primarySoft, colors.surfaceAlt)))
                    .border(1.5.dp, colors.gold.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "₹",
                    fontFamily = QuicksandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = colors.primary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.text,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSoft,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Brief (~280ms) shimmer skeleton while charts compute or filters switch.
 */
@Composable
fun DashboardSkeletonPlaceholder(
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    val inf = rememberInfiniteTransition(label = "skeleton")
    val shimmer by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    val tileColor = colors.surfaceAlt.copy(alpha = shimmer)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(tileColor)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(tileColor)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(tileColor)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(tileColor)
        )
    }
}

/**
 * Shimmer sweep modifier for category progress bars (alpha/translation only).
 */
@Composable
fun ShimmerSweepOverlay(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (reducedMotion) return
    val inf = rememberInfiniteTransition(label = "barShimmer")
    val shift by inf.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "barShift"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = shift * size.width
            }
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.32f),
                        Color.Transparent
                    )
                )
            )
    )
}

fun formatCompactPercent(rate: Float): String = "${(rate * 100f).roundToInt()}%"
