package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GharConstants
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.excludeTransfers
import com.example.data.model.formatCurrency
import com.example.ui.components.AnimatedCurrencyText
import com.example.ui.components.AnimatedEmptyIllustration
import com.example.ui.components.DashboardMotionTokens
import com.example.ui.components.FinancialMood
import com.example.ui.components.GharCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.ShimmerSweepOverlay
import com.example.ui.components.SparklineCanvas
import com.example.ui.components.formatCompactPercent
import com.example.ui.components.tiltOnPress
import com.example.ui.theme.DashboardDisplayNumberStyle
import com.example.ui.theme.DashboardStatNumberStyle
import com.example.ui.theme.GoldTextDark
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

data class TrendDelta(
    val percent: Int,
    val isUp: Boolean,
    val isGood: Boolean
)

/**
 * A. Animated Hero Summary Card with mesh glow, floating ₹ particles,
 * count-up net balance, savings rate animated ring, and mood-driven colors.
 */
@Composable
fun DashboardHeroSummaryCard(
    netBalance: Double,
    periodIncome: Double,
    periodExpense: Double,
    periodLabel: String,
    currencySymbol: String,
    mood: FinancialMood,
    triggerKey: Any,
    syncPulse: Boolean,
    reducedMotion: Boolean,
    onOpen3DVault: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current

    val ringAnim = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(triggerKey, mood.savingsRate, reducedMotion) {
        if (reducedMotion) {
            ringAnim.snapTo(1f)
        } else {
            ringAnim.snapTo(0f)
            delay(140L)
            ringAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = DashboardMotionTokens.EaseOutQuint)
            )
        }
    }

    val pulseAlpha by animateFloatAsState(
        targetValue = if (syncPulse && !reducedMotion) 0.9f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "heroSyncPulse"
    )

    val meshShiftX: Float
    val meshShiftY: Float
    val particlePhase: Float
    if (reducedMotion) {
        meshShiftX = 0f
        meshShiftY = 0f
        particlePhase = 0f
    } else {
        val inf = rememberInfiniteTransition(label = "heroAmbient")
        val sx by inf.animateFloat(
            initialValue = -14f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(5400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "meshX"
        )
        val sy by inf.animateFloat(
            initialValue = -10f,
            targetValue = 14f,
            animationSpec = infiniteRepeatable(
                animation = tween(4300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "meshY"
        )
        val pPhase by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particleLoop"
        )
        meshShiftX = sx
        meshShiftY = sy
        particlePhase = pPhase
    }

    val heroGradient = if (colors.isDark) {
        listOf(Color(0xFF0E3924), Color(0xFF0B2719), Color(0xFF091D14))
    } else {
        listOf(Color(0xFF0E8E4E), Color(0xFF0B6B3A), Color(0xFF084B29))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = mood.accentColor.copy(alpha = 0.35f),
                spotColor = mood.accentColor.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(heroGradient))
            .border(
                width = if (syncPulse) 2.dp else 1.dp,
                color = if (syncPulse) mood.glowColor.copy(alpha = 0.7f + pulseAlpha * 0.3f)
                else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        // Animated mesh glow layer (transform-driven, zero layout invalidation)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mood.glowColor.copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(size.width * 0.85f + meshShiftX.dp.toPx(), size.height * 0.18f + meshShiftY.dp.toPx()),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f + meshShiftX.dp.toPx(), size.height * 0.18f + meshShiftY.dp.toPx()),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.gold.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.12f - meshShiftX.dp.toPx(), size.height * 0.9f),
                    radius = size.width * 0.55f
                ),
                center = Offset(size.width * 0.12f - meshShiftX.dp.toPx(), size.height * 0.9f),
                radius = size.width * 0.55f
            )
        }

        // Subtle floating ₹ coin particles (6 items, CSS-like transform/opacity loop)
        if (!reducedMotion) {
            val particleSpecs = remember {
                listOf(
                    Triple(0.14f, 0.78f, 0.0f),
                    Triple(0.32f, 0.66f, 0.22f),
                    Triple(0.55f, 0.84f, 0.48f),
                    Triple(0.73f, 0.72f, 0.65f),
                    Triple(0.88f, 0.60f, 0.82f),
                    Triple(0.44f, 0.42f, 0.35f)
                )
            }
            particleSpecs.forEachIndexed { idx, (xRatio, baseY, offset) ->
                val cycle = (particlePhase + offset) % 1f
                val alphaWave = sin(cycle * PI).toFloat().coerceIn(0f, 1f) * 0.22f
                val riseDp = -(cycle * 28f)
                Text(
                    text = currencySymbol,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (idx % 2 == 0) 13.sp else 11.sp,
                    color = colors.gold.copy(alpha = alphaWave),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = xRatio * 340.dp.toPx()
                            translationY = (baseY * 145f + riseDp).dp.toPx()
                            alpha = if (alphaWave > 0.02f) 1f else 0f
                        }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "NET BALANCE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.2.sp,
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = mood.accentColor.copy(alpha = 0.24f),
                            modifier = Modifier.border(
                                1.dp,
                                mood.glowColor.copy(alpha = 0.55f),
                                RoundedCornerShape(999.dp)
                            )
                        ) {
                            Text(
                                text = "${mood.tier.emoji} ${mood.tier.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    AnimatedCurrencyText(
                        amount = netBalance,
                        currencySymbol = currencySymbol,
                        style = DashboardDisplayNumberStyle,
                        color = Color.White,
                        startFromZero = true,
                        reducedMotion = reducedMotion
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "$periodLabel overview · In ${formatCurrency(periodIncome, currencySymbol)} · Out ${formatCurrency(periodExpense, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Savings rate animated arc ring
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .semantics {
                            contentDescription =
                                "Savings rate ${formatCompactPercent(mood.savingsRate)}, status ${mood.tier.label}"
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val sweep = (mood.savingsRate.coerceIn(0f, 1f) * 360f) * ringAnim.value
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 7.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(mood.glowColor, colors.gold, mood.glowColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatCompactPercent(mood.savingsRate * ringAnim.value),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = "SAVED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.13f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpen3DVault)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("open_3d_vault_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✨ Explore 3D Ghar Vault",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "3D View →",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = colors.gold
                )
            }
        }
    }
}

/**
 * C. Stat Card with Outfit count-up number, 7-day sparkline, bounce trend chip,
 * and tactile 3D tilt + haptic on touch.
 */
@Composable
fun DashboardStatCard(
    label: String,
    amount: Double,
    currencySymbol: String,
    valueColor: Color,
    accentColor: Color,
    sparklineValues: List<Double>,
    trend: TrendDelta?,
    triggerKey: Any,
    syncPulse: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    var showTrend by remember(triggerKey) { mutableStateOf(reducedMotion) }
    LaunchedEffect(triggerKey, reducedMotion) {
        if (!reducedMotion) {
            showTrend = false
            delay(260L)
            showTrend = true
        }
    }

    val pulseBorder by animateFloatAsState(
        targetValue = if (syncPulse && !reducedMotion) 1f else 0f,
        animationSpec = tween(350),
        label = "statPulse"
    )

    Surface(
        modifier = modifier
            .tiltOnPress(reducedMotion = reducedMotion)
            .shadow(
                elevation = if (colors.isDark) 6.dp else 4.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = accentColor.copy(alpha = 0.16f),
                spotColor = accentColor.copy(alpha = 0.22f)
            ),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (syncPulse) 1.5.dp else 1.dp,
                    color = if (syncPulse) accentColor.copy(alpha = 0.4f + pulseBorder * 0.4f) else colors.border,
                    shape = RoundedCornerShape(22.dp)
                )
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.surface,
                            accentColor.copy(alpha = if (colors.isDark) 0.08f else 0.04f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.7.sp,
                        fontSize = 10.sp
                    ),
                    color = colors.textSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (trend != null) {
                    AnimatedVisibility(
                        visible = showTrend,
                        enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(
                            initialScale = 0.72f,
                            animationSpec = DashboardMotionTokens.SpringBouncy
                        )
                    ) {
                        val chipColor = if (trend.isGood) colors.income else colors.expense
                        val arrow = if (trend.isUp) "▲" else "▼"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(chipColor.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$arrow ${trend.percent}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = chipColor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            AnimatedCurrencyText(
                amount = amount,
                currencySymbol = currencySymbol,
                style = DashboardStatNumberStyle,
                color = valueColor,
                startFromZero = true,
                reducedMotion = reducedMotion
            )

            Spacer(Modifier.height(8.dp))

            SparklineCanvas(
                values = sparklineValues,
                lineColor = accentColor,
                triggerKey = triggerKey,
                reducedMotion = reducedMotion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            )
        }
    }
}

/**
 * D. Interactive Income vs Expense comparison bar chart with spring bar growth,
 * delayed value pop-in, tap-to-tooltip bubble, and dimming on non-selected bar.
 */
@Composable
fun IncomeVsExpenseCard(
    income: Double,
    expense: Double,
    incomeCount: Int,
    expenseCount: Int,
    currencySymbol: String,
    triggerKey: Any,
    reducedMotion: Boolean
) {
    val colors = LocalGharColors.current
    val haptic = LocalHapticFeedback.current
    var selectedIndex by remember(triggerKey) { mutableIntStateOf(-1) }

    val growth = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }
    var showLabels by remember(triggerKey) { mutableStateOf(reducedMotion) }

    LaunchedEffect(triggerKey, income, expense, reducedMotion) {
        if (reducedMotion) {
            growth.snapTo(1f)
            showLabels = true
        } else {
            growth.snapTo(0f)
            showLabels = false
            delay(DashboardMotionTokens.BAR_SPRING_DELAY_MS.toLong())
            growth.animateTo(
                targetValue = 1f,
                animationSpec = DashboardMotionTokens.SpringBouncy
            )
            showLabels = true
        }
    }

    val maxVal = max(income, expense).coerceAtLeast(1.0)
    val incRatio = (income / maxVal).toFloat().coerceIn(0.06f, 1f)
    val expRatio = (expense / maxVal).toFloat().coerceIn(0.06f, 1f)

    GharCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Income vs Expense",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text
                    )
                    Text(
                        text = "Tap a bar to inspect",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSoft
                    )
                }

                AnimatedVisibility(visible = selectedIndex != -1) {
                    val isInc = selectedIndex == 0
                    val exact = if (isInc) income else expense
                    val count = if (isInc) incomeCount else expenseCount
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isInc) colors.primarySoft else colors.expenseSoft
                    ) {
                        Text(
                            text = "${if (isInc) "Income" else "Expense"}: ${formatCurrency(exact, currencySymbol)} ($count)",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = if (isInc) colors.income else colors.expense,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .padding(horizontal = 12.dp)
                    .semantics {
                        contentDescription =
                            "Income ${formatCurrency(income, currencySymbol)} vs Expense ${formatCurrency(expense, currencySymbol)}"
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                CompareInteractiveBar(
                    valueText = formatCurrency(income, currencySymbol),
                    label = "Income",
                    ratio = incRatio * growth.value,
                    barColors = listOf(Color(0xFF2FD98A), colors.primary),
                    showLabel = showLabels,
                    isSelected = selectedIndex == 0,
                    isDimmed = selectedIndex == 1,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIndex = if (selectedIndex == 0) -1 else 0
                    },
                    modifier = Modifier.weight(1f)
                )
                CompareInteractiveBar(
                    valueText = formatCurrency(expense, currencySymbol),
                    label = "Expense",
                    ratio = expRatio * growth.value,
                    barColors = listOf(Color(0xFFFF9270), colors.expense),
                    showLabel = showLabels,
                    isSelected = selectedIndex == 1,
                    isDimmed = selectedIndex == 0,
                    reducedMotion = reducedMotion,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIndex = if (selectedIndex == 1) -1 else 1
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompareInteractiveBar(
    valueText: String,
    label: String,
    ratio: Float,
    barColors: List<Color>,
    showLabel: Boolean,
    isSelected: Boolean,
    isDimmed: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    val alphaAnim by animateFloatAsState(
        targetValue = if (isDimmed) 0.36f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "barDim"
    )
    val scaleAnim by animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) 1.05f else 1f,
        animationSpec = DashboardMotionTokens.SpringBouncy,
        label = "barSelectScale"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .graphicsLayer {
                alpha = alphaAnim
                scaleX = scaleAnim
                scaleY = scaleAnim
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        AnimatedVisibility(
            visible = showLabel,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(220)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(100))
        ) {
            Text(
                text = valueText,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .fillMaxHeight(ratio.coerceIn(0.02f, 1f))
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                    .background(Brush.verticalGradient(barColors))
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                2.dp,
                                Color.White.copy(alpha = 0.7f),
                                RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                            )
                        } else Modifier
                    )
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = if (isSelected) colors.text else colors.textSoft
        )
    }
}

/**
 * F. Monthly Spending Trend with smooth Catmull-Rom cubic Bezier curve,
 * gradient area fill, animated left-to-right stroke draw, dot pop-in,
 * and interactive touch/drag scrubber showing vertical guide + value bubble.
 */
@Composable
fun MonthlyTrendCard(
    transactions: List<LedgerTransaction>,
    memberFilter: String,
    currencySymbol: String,
    triggerKey: Any,
    reducedMotion: Boolean
) {
    val colors = LocalGharColors.current
    val haptic = LocalHapticFeedback.current

    val months = remember(transactions, memberFilter) {
        val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val lblFmt = SimpleDateFormat("MMM", Locale.getDefault())
        (5 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, -offset)
            val key = keyFmt.format(cal.time)
            val label = lblFmt.format(cal.time)
            val baseList = transactions.filter { it.type == "Expense" && it.date.startsWith(key) }
            val scoped = if (memberFilter.isNotBlank()) {
                baseList.filter { it.member == memberFilter }
            } else {
                excludeTransfers(baseList)
            }
            label to scoped.sumOf { it.amount }
        }
    }

    var activeIndex by remember(triggerKey, months) { mutableIntStateOf(-1) }
    val drawAnim = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(triggerKey, months, reducedMotion) {
        if (reducedMotion) {
            drawAnim.snapTo(1f)
        } else {
            drawAnim.snapTo(0f)
            delay(180L)
            drawAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = DashboardMotionTokens.EaseOutQuint)
            )
        }
    }

    GharCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Spending Trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text
                    )
                    Text(
                        text = "Last 6 months · drag or tap to scrub",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSoft
                    )
                }

                if (activeIndex in months.indices) {
                    val (mLabel, mAmt) = months[activeIndex]
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.expenseSoft
                    ) {
                        Text(
                            text = "$mLabel: ${formatCurrency(mAmt, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = colors.expense,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .semantics {
                        contentDescription = "Monthly spending trend line chart for the last 6 months"
                    }
                    .pointerInput(months) {
                        fun pickNearest(x: Float) {
                            val padX = 18.dp.toPx()
                            val usableW = (size.width - 2 * padX).coerceAtLeast(1f)
                            val stepX = usableW / (months.size - 1).coerceAtLeast(1)
                            val idx = (((x - padX) / stepX).roundToInt()).coerceIn(0, months.lastIndex)
                            if (idx != activeIndex) {
                                activeIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        detectTapGestures { offset ->
                            val padX = 18.dp.toPx()
                            val usableW = (size.width - 2 * padX).coerceAtLeast(1f)
                            val stepX = usableW / (months.size - 1).coerceAtLeast(1)
                            val idx = (((offset.x - padX) / stepX).roundToInt()).coerceIn(0, months.lastIndex)
                            activeIndex = if (activeIndex == idx) -1 else idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                    .pointerInput(months) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val padX = 18.dp.toPx()
                                val usableW = (size.width - 2 * padX).coerceAtLeast(1f)
                                val stepX = usableW / (months.size - 1).coerceAtLeast(1)
                                activeIndex = (((offset.x - padX) / stepX).roundToInt()).coerceIn(0, months.lastIndex)
                            },
                            onDrag = { change, _ ->
                                val padX = 18.dp.toPx()
                                val usableW = (size.width - 2 * padX).coerceAtLeast(1f)
                                val stepX = usableW / (months.size - 1).coerceAtLeast(1)
                                val idx = (((change.position.x - padX) / stepX).roundToInt()).coerceIn(0, months.lastIndex)
                                if (idx != activeIndex) {
                                    activeIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        )
                    }
            ) {
                val maxVal = months.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
                val padX = 18.dp.toPx()
                val padTop = 14.dp.toPx()
                val padBottom = 14.dp.toPx()
                val usableW = (size.width - 2 * padX).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val stepX = usableW / (months.size - 1).coerceAtLeast(1)

                val points = months.mapIndexed { i, (_, v) ->
                    val x = padX + i * stepX
                    val y = size.height - padBottom - ((v / maxVal).toFloat() * usableH)
                    Offset(x, y)
                }

                // Subtle horizontal reference grid
                for (g in 0..2) {
                    val gy = padTop + (usableH / 2f) * g
                    drawLine(
                        color = colors.border.copy(alpha = 0.7f),
                        start = Offset(padX, gy),
                        end = Offset(size.width - padX, gy),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                }

                if (points.size >= 2) {
                    val curvePath = buildSmoothSplinePath(points)
                    val areaPath = Path().apply {
                        addPath(curvePath)
                        lineTo(points.last().x, size.height - padBottom)
                        lineTo(points.first().x, size.height - padBottom)
                        close()
                    }

                    val p = drawAnim.value.coerceIn(0f, 1f)
                    val clipRight = padX + usableW * p

                    clipRect(left = 0f, top = 0f, right = clipRight + 6.dp.toPx(), bottom = size.height) {
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.expense.copy(alpha = 0.28f),
                                    colors.expense.copy(alpha = 0.01f)
                                ),
                                startY = padTop,
                                endY = size.height - padBottom
                            )
                        )
                    }

                    val measure = PathMeasure().apply { setPath(curvePath, false) }
                    val drawnStroke = Path()
                    measure.getSegment(0f, measure.length * p, drawnStroke, true)

                    drawPath(
                        path = drawnStroke,
                        color = colors.expense,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Vertical scrubber guide when active
                if (activeIndex in points.indices) {
                    val activePt = points[activeIndex]
                    drawLine(
                        color = colors.gold,
                        start = Offset(activePt.x, padTop - 4.dp.toPx()),
                        end = Offset(activePt.x, size.height - padBottom),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                    )
                }

                // Dots pop in as stroke reaches them
                val p = drawAnim.value
                points.forEachIndexed { idx, pt ->
                    val threshold = idx.toFloat() / (points.size - 1).coerceAtLeast(1)
                    if (p >= threshold * 0.92f) {
                        val isActive = idx == activeIndex
                        if (isActive) {
                            drawCircle(
                                color = colors.gold.copy(alpha = 0.28f),
                                radius = 12.dp.toPx(),
                                center = pt
                            )
                        }
                        drawCircle(
                            color = colors.surface,
                            radius = if (isActive) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = if (isActive) colors.gold else colors.expense,
                            radius = if (isActive) 4.dp.toPx() else 3.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                months.forEachIndexed { idx, (label, _) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (idx == activeIndex) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (idx == activeIndex) colors.expense else colors.textSoft
                    )
                }
            }
        }
    }
}

private fun buildSmoothSplinePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    for (i in 0 until points.size - 1) {
        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[i + 1]
        val p3 = points[(i + 2).coerceAtMost(points.lastIndex)]

        val cp1x = p1.x + (p2.x - p0.x) / 6f
        val cp1y = p1.y + (p2.y - p0.y) / 6f
        val cp2x = p2.x - (p3.x - p1.x) / 6f
        val cp2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
    }
    return path
}

/**
 * E & G. Category Breakdown with animated clockwise Donut, tap-to-pop segment +
 * animated center label swap, staggered legend rows, and shimmer progress bars
 * with a gold crown badge on the #1 category.
 */
@Composable
fun CategoryDonutAndBarsCard(
    title: String,
    list: List<LedgerTransaction>,
    currencySymbol: String,
    barColors: List<Color>,
    triggerKey: Any,
    reducedMotion: Boolean
) {
    val colors = LocalGharColors.current
    val haptic = LocalHapticFeedback.current

    val entries = remember(list) {
        val grouped = mutableMapOf<String, Double>()
        list.forEach { t -> grouped[t.category] = (grouped[t.category] ?: 0.0) + t.amount }
        grouped.entries.sortedByDescending { it.value }.map { it.key to it.value }
    }
    val total = remember(entries) { entries.sumOf { it.second }.coerceAtLeast(0.01) }
    val maxAmt = remember(entries) { entries.firstOrNull()?.second?.coerceAtLeast(0.01) ?: 1.0 }

    var selectedIdx by remember(triggerKey, entries) { mutableIntStateOf(-1) }
    val sweepProgress = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(triggerKey, entries, reducedMotion) {
        if (reducedMotion) {
            sweepProgress.snapTo(1f)
        } else {
            sweepProgress.snapTo(0f)
            delay(160L)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 820, easing = DashboardMotionTokens.EaseOutQuint)
            )
        }
    }

    // Precompute segment start/sweep angles for tap hit-testing & sequential clockwise drawing
    val segmentAngles = remember(entries, total) {
        var cursor = -90f
        entries.map { (_, amt) ->
            val sweep = if (entries.size == 1) 360f else ((amt / total) * 360.0).toFloat()
            val pair = cursor to sweep
            cursor += sweep
            pair
        }
    }

    GharCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text
                )
                if (entries.isNotEmpty()) {
                    Text(
                        text = if (selectedIdx in entries.indices) "Tap again to reset" else "Tap slice",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSoft
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            if (entries.isEmpty()) {
                AnimatedEmptyIllustration(
                    title = "No entries yet",
                    subtitle = "Transactions in this period will illuminate this chart.",
                    reducedMotion = reducedMotion
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Centered interactive Donut with AnimatedContent center readout
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(174.dp)
                                .semantics {
                                    contentDescription = "$title donut chart with ${entries.size} categories"
                                }
                                .pointerInput(segmentAngles) {
                                    detectTapGestures { offset ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = offset.x - cx
                                        val dy = offset.y - cy
                                        val dist = hypot(dx, dy)
                                        val outerR = minOf(size.width, size.height).toFloat() / 2f
                                        val innerR = outerR * 0.42f
                                        if (dist in innerR..outerR) {
                                            var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                            if (deg < -90f) deg += 360f
                                            val hit = segmentAngles.indexOfFirst { (s, sw) ->
                                                deg >= s && deg <= s + sw
                                            }
                                            if (hit != -1) {
                                                selectedIdx = if (selectedIdx == hit) -1 else hit
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else {
                                            selectedIdx = -1
                                        }
                                    }
                                }
                        ) {
                            val strokeBase = 24.dp.toPx()
                            val maxProgressDeg = 360f * sweepProgress.value
                            var drawnSoFar = 0f

                            segmentAngles.forEachIndexed { idx, (startDeg, fullSweep) ->
                                val remaining = (maxProgressDeg - drawnSoFar).coerceAtLeast(0f)
                                val visibleSweep = fullSweep.coerceAtMost(remaining)
                                drawnSoFar += fullSweep

                                if (visibleSweep > 0.2f) {
                                    val isSel = idx == selectedIdx
                                    val dimmed = selectedIdx != -1 && !isSel
                                    val sliceColor = GharConstants.PIE_PALETTE[idx % GharConstants.PIE_PALETTE.size]
                                        .copy(alpha = if (dimmed) 0.35f else 1f)

                                    val strokeW = if (isSel) strokeBase + 6.dp.toPx() else strokeBase
                                    val popOffset = if (isSel) 7.dp.toPx() else 0f
                                    val midRad = Math.toRadians((startDeg + fullSweep / 2f).toDouble())
                                    val ox = (cos(midRad) * popOffset).toFloat()
                                    val oy = (sin(midRad) * popOffset).toFloat()

                                    val pad = strokeBase / 2f + 8.dp.toPx()
                                    val arcDiameter = size.minDimension - pad * 2f
                                    val gap = if (entries.size > 1 && visibleSweep > 4f) 2.2f else 0f

                                    drawArc(
                                        color = sliceColor,
                                        startAngle = startDeg + gap / 2f,
                                        sweepAngle = (visibleSweep - gap).coerceAtLeast(0.5f),
                                        useCenter = false,
                                        topLeft = Offset(pad + ox, pad + oy),
                                        size = Size(arcDiameter, arcDiameter),
                                        style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                    )
                                }
                            }
                        }

                        // Animated center text swap
                        AnimatedContent(
                            targetState = selectedIdx,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(140))
                            },
                            label = "donutCenter"
                        ) { idx ->
                            if (idx in entries.indices) {
                                val (cat, amt) = entries[idx]
                                val pct = ((amt / total) * 100.0).roundToInt()
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(102.dp)
                                ) {
                                    Text(
                                        text = GharConstants.categoryIcon(cat),
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.textSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = formatCurrency(amt, currencySymbol),
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GharConstants.PIE_PALETTE[idx % GharConstants.PIE_PALETTE.size]
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(102.dp)
                                ) {
                                    Text(
                                        text = "TOTAL",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = colors.textSoft
                                    )
                                    Text(
                                        text = formatCurrency(total, currencySymbol),
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Staggered Legend + Shimmer Progress Bars
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        entries.forEachIndexed { idx, (cat, amt) ->
                            val pct = ((amt / total) * 100.0).roundToInt()
                            val ratio = (amt / maxAmt).toFloat().coerceIn(0.03f, 1f)
                            val dotColor = GharConstants.PIE_PALETTE[idx % GharConstants.PIE_PALETTE.size]
                            val isSelected = idx == selectedIdx
                            val isTop = idx == 0

                            val rowSlide = remember(triggerKey) { Animatable(if (reducedMotion) 1f else 0f) }
                            LaunchedEffect(triggerKey, reducedMotion) {
                                if (reducedMotion) {
                                    rowSlide.snapTo(1f)
                                } else {
                                    delay((idx.coerceAtMost(8) * 55L) + 120L)
                                    rowSlide.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(320, easing = DashboardMotionTokens.EaseOutQuint)
                                    )
                                }
                            }

                            val barFill by animateFloatAsState(
                                targetValue = ratio * rowSlide.value,
                                animationSpec = tween(if (reducedMotion) 0 else 520, easing = DashboardMotionTokens.EaseOutQuint),
                                label = "catBar_$idx"
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = rowSlide.value
                                        translationX = (1f - rowSlide.value) * 16.dp.toPx()
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) dotColor.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedIdx = if (selectedIdx == idx) -1 else idx
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = "${GharConstants.categoryIcon(cat)} $cat",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isTop) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.gold.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = "👑 Top",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = if (colors.isDark) colors.gold else GoldTextDark,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "${formatCurrency(amt, currencySymbol)} · $pct%",
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = colors.text
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surfaceAlt)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = barFill.coerceIn(0.02f, 1f)
                                                transformOrigin = TransformOrigin(0f, 0.5f)
                                            }
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Brush.horizontalGradient(barColors))
                                    ) {
                                        ShimmerSweepOverlay(reducedMotion = reducedMotion)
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

private data class MemberLeaderboardEntry(
    val member: LedgerMember,
    val income: Double,
    val expense: Double,
    val net: Double
)

/**
 * H. Horizontal snap-scroll Member Leaderboard highlighting the Top Saver.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MemberLeaderboardSection(
    members: List<LedgerMember>,
    periodTransactions: List<LedgerTransaction>,
    currencySymbol: String,
    reducedMotion: Boolean
) {
    val colors = LocalGharColors.current
    val entries = remember(members, periodTransactions) {
        members.map { member ->
            val mTxns = periodTransactions.filter { it.member == member.name }
            val totals = computeTotals(mTxns)
            MemberLeaderboardEntry(
                member = member,
                income = totals.income,
                expense = totals.expense,
                net = totals.balance
            )
        }.sortedByDescending { it.net }
    }

    if (entries.isEmpty()) return

    val topSaverName = remember(entries) {
        entries.firstOrNull { it.net > 0.0 || it.income > 0.0 }?.member?.name
    }
    val rowState = rememberLazyListState()
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FAMILY LEADERBOARD",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSoft
            )
            Text(
                text = "Swipe cards",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
        }
        Spacer(Modifier.height(10.dp))

        LazyRow(
            state = rowState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(entries, key = { it.member.id.ifBlank { it.member.name } }) { item ->
                val isTopSaver = item.member.name == topSaverName
                val totalFlow = (item.income + item.expense).coerceAtLeast(1.0)
                val incomeShare = (item.income / totalFlow).toFloat().coerceIn(0.04f, 1f)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    modifier = Modifier
                        .width(214.dp)
                        .tiltOnPress(reducedMotion = reducedMotion)
                        .shadow(
                            elevation = if (isTopSaver) 8.dp else 3.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = if (isTopSaver) colors.gold.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.08f),
                            spotColor = if (isTopSaver) colors.gold.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.1f)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isTopSaver) 1.5.dp else 1.dp,
                                color = if (isTopSaver) colors.gold else colors.border,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .background(
                                if (isTopSaver) {
                                    Brush.verticalGradient(
                                        listOf(colors.gold.copy(alpha = 0.12f), colors.surface)
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(colors.surface, colors.surface))
                                }
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MemberAvatar(member = item.member, size = 40.dp, fontSizeSp = 15)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.member.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        letterSpacing = 0.sp,
                                        fontSize = 14.sp
                                    ),
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isTopSaver) {
                                    Text(
                                        text = "👑 Top Saver",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (colors.isDark) colors.gold else GoldTextDark
                                    )
                                } else {
                                    Text(
                                        text = if (item.net >= 0) "Net +${formatCurrency(item.net, currencySymbol)}"
                                        else "Net ${formatCurrency(item.net, currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.net >= 0) colors.income else colors.expense,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "EARNED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = colors.textSoft
                                )
                                Text(
                                    text = formatCurrency(item.income, currencySymbol),
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = colors.income
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "SPENT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = colors.textSoft
                                )
                                Text(
                                    text = formatCurrency(item.expense, currencySymbol),
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = colors.expense
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Mini Income / Expense ratio bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.expense.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(incomeShare)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.income)
                            )
                        }
                    }
                }
            }
        }
    }
}
