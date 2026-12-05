package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DashboardPeriod
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.excludeTransfers
import com.example.data.model.todayIso
import com.example.ui.DashboardFilterState
import com.example.ui.components.AnimatedEmptyIllustration
import com.example.ui.components.AnimatedRevealBlock
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.DashboardMotionTokens
import com.example.ui.components.DashboardSkeletonPlaceholder
import com.example.ui.components.FilterChipDropdown
import com.example.ui.components.GharCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.moodFromSavingsRate
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalGharColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    transactions: List<LedgerTransaction>,
    members: List<LedgerMember>,
    filters: DashboardFilterState,
    currencySymbol: String,
    onUpdateFilters: ((DashboardFilterState) -> DashboardFilterState) -> Unit,
    hasPlayedCelebration: Boolean = false,
    onMarkCelebrated: () -> Unit = {},
    onOpen3DVault: () -> Unit = {}
) {
    val colors = LocalGharColors.current
    val reducedMotion = rememberReducedMotion()
    var pickingDateTarget by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val isStickyElevated by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12
        }
    }
    val scrollProgress by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 1) {
                0f
            } else {
                val firstIdx = listState.firstVisibleItemIndex
                val firstItemSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size?.coerceAtLeast(1) ?: 1
                val frac = listState.firstVisibleItemScrollOffset.toFloat() / firstItemSize.toFloat()
                ((firstIdx + frac) / (totalItems - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
            }
        }
    }

    val memberOptions = remember(members) {
        listOf("" to "All Members") + members.map { it.name to it.name }
    }
    val periodOptions = remember {
        DashboardPeriod.entries.map { it.name to it.label }
    }

    // Core period date range calculation (preserved verbatim)
    val periodRange = remember(filters.period, filters.customFrom, filters.customTo) {
        val today = todayIso()
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        when (filters.period) {
            DashboardPeriod.DAILY -> today to today
            DashboardPeriod.WEEKLY -> {
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val offsetToMonday = if (dow == Calendar.SUNDAY) -6 else (Calendar.MONDAY - dow)
                cal.add(Calendar.DAY_OF_MONTH, offsetToMonday)
                fmt.format(cal.time) to today
            }
            DashboardPeriod.MONTHLY -> "${today.take(7)}-01" to today
            DashboardPeriod.YEARLY -> "${today.take(4)}-01-01" to today
            DashboardPeriod.CUSTOM -> {
                val f = filters.customFrom.ifBlank { "0000-01-01" }
                val t = filters.customTo.ifBlank { "9999-12-31" }
                f to t
            }
        }
    }

    // Core filtering & totals (preserved verbatim)
    val filtered = remember(transactions, filters.member, periodRange) {
        val inPeriod = transactions.filter { it.date >= periodRange.first && it.date <= periodRange.second }
        if (filters.member.isNotBlank()) {
            inPeriod.filter { it.member == filters.member }
        } else {
            excludeTransfers(inPeriod)
        }
    }

    val allList = remember(transactions, filters.member) {
        if (filters.member.isNotBlank()) transactions.filter { it.member == filters.member }
        else excludeTransfers(transactions)
    }
    val todayList = remember(transactions, filters.member) {
        val today = todayIso()
        val tList = transactions.filter { it.date == today }
        if (filters.member.isNotBlank()) tList.filter { it.member == filters.member }
        else excludeTransfers(tList)
    }

    val periodTotals = remember(filtered) { computeTotals(filtered) }
    val allTotals = remember(allList) { computeTotals(allList) }
    val todayTotals = remember(todayList) { computeTotals(todayList) }

    val expenseList = remember(filtered) { filtered.filter { it.type == "Expense" } }
    val incomeList = remember(filtered) { filtered.filter { it.type == "Income" } }

    // Previous period totals for trend chips (derived cleanly from existing transactions)
    val prevPeriodRange = remember(filters.period, periodRange) {
        previousPeriodRange(filters.period, periodRange)
    }
    val prevTotals = remember(transactions, filters.member, prevPeriodRange) {
        if (prevPeriodRange == null) {
            null
        } else {
            val inPrev = transactions.filter { it.date >= prevPeriodRange.first && it.date <= prevPeriodRange.second }
            val scoped = if (filters.member.isNotBlank()) inPrev.filter { it.member == filters.member }
            else excludeTransfers(inPrev)
            computeTotals(scoped)
        }
    }

    // 7-day sparklines for stat cards
    val sparklines = remember(allList) {
        buildSevenDaySparklines(allList)
    }

    val mood = remember(periodTotals, colors.isDark) {
        moodFromSavingsRate(
            income = periodTotals.income,
            expense = periodTotals.expense,
            isDark = colors.isDark
        )
    }

    // Trigger key for animations when filters change
    val filterKey = remember(filters) {
        "${filters.member}|${filters.period.name}|${filters.customFrom}|${filters.customTo}"
    }

    // Brief 280ms skeleton shimmer when changing filters
    var showSkeleton by remember { mutableStateOf(false) }
    var animKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(filterKey, reducedMotion) {
        if (reducedMotion) {
            showSkeleton = false
            animKey++
        } else {
            showSkeleton = true
            delay(DashboardMotionTokens.SKELETON_MS)
            showSkeleton = false
            animKey++
        }
    }

    // Remote sync pulse when transactions change after initial mount
    val txnSignature = remember(transactions) {
        "${transactions.size}:${transactions.sumOf { it.amount }}"
    }
    var lastSeenSignature by remember { mutableStateOf<String?>(null) }
    var syncPulse by remember { mutableStateOf(false) }
    LaunchedEffect(txnSignature) {
        if (lastSeenSignature != null && lastSeenSignature != txnSignature) {
            syncPulse = true
            delay(900L)
            syncPulse = false
        }
        lastSeenSignature = txnSignature
    }

    // Confetti burst on first session open when balance > 0 and savings rate >= 30%
    var showConfetti by remember { mutableStateOf(false) }
    LaunchedEffect(hasPlayedCelebration, allTotals.balance, mood.savingsRate, reducedMotion) {
        if (!hasPlayedCelebration && !reducedMotion && allTotals.balance > 0.0 && mood.savingsRate >= 0.30f) {
            onMarkCelebrated()
            delay(360L)
            showConfetti = true
        }
    }

    val periodFullList = remember(transactions, periodRange) {
        transactions.filter { it.date >= periodRange.first && it.date <= periodRange.second }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sticky Filter Bar with dynamic glass/shadow elevation when scrolled
            stickyHeader {
                val stickyBg by animateColorAsState(
                    targetValue = if (isStickyElevated) {
                        colors.surface.copy(alpha = 0.94f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(220),
                    label = "stickyBg"
                )
                val stickyElevation by animateDpAsState(
                    targetValue = if (isStickyElevated) 8.dp else 0.dp,
                    animationSpec = tween(220),
                    label = "stickyElev"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(vertical = 4.dp)
                        .shadow(stickyElevation, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(stickyBg)
                        .then(
                            if (isStickyElevated) {
                                Modifier.border(1.dp, colors.border, RoundedCornerShape(999.dp))
                            } else Modifier
                        )
                        .padding(horizontal = if (isStickyElevated) 8.dp else 0.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChipDropdown(
                            label = "All Members",
                            options = memberOptions,
                            selectedValue = filters.member,
                            onSelect = { m -> onUpdateFilters { it.copy(member = m) } },
                            testTag = "dash_member_filter"
                        )
                        FilterChipDropdown(
                            label = "Monthly",
                            options = periodOptions,
                            selectedValue = filters.period.name,
                            onSelect = { p ->
                                val enumVal = DashboardPeriod.entries.firstOrNull { it.name == p }
                                    ?: DashboardPeriod.MONTHLY
                                onUpdateFilters { it.copy(period = enumVal) }
                            },
                            testTag = "dash_period_filter"
                        )
                        if (filters.period == DashboardPeriod.CUSTOM) {
                            DateChipButton(
                                label = "From: ${filters.customFrom}",
                                onClick = { pickingDateTarget = "from" },
                                testTag = "dash_custom_from"
                            )
                            DateChipButton(
                                label = "To: ${filters.customTo}",
                                onClick = { pickingDateTarget = "to" },
                                testTag = "dash_custom_to"
                            )
                        }
                    }
                }
            }

            if (showSkeleton) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 8.dp)
                    ) {
                        DashboardSkeletonPlaceholder()
                    }
                }
            } else {
                // Hero Summary Card with gentle scroll parallax
                item(key = "hero") {
                    val parallaxY = if (!reducedMotion && listState.firstVisibleItemIndex <= 1) {
                        (listState.firstVisibleItemScrollOffset * 0.15f).coerceAtMost(42f)
                    } else 0f

                    AnimatedRevealBlock(
                        staggerIndex = 0,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 8.dp)
                            .graphicsLayer { translationY = parallaxY }
                    ) {
                        DashboardHeroSummaryCard(
                            netBalance = allTotals.balance,
                            periodIncome = periodTotals.income,
                            periodExpense = periodTotals.expense,
                            periodLabel = filters.period.label,
                            currencySymbol = currencySymbol,
                            mood = mood,
                            triggerKey = animKey,
                            syncPulse = syncPulse,
                            reducedMotion = reducedMotion,
                            onOpen3DVault = onOpen3DVault
                        )
                    }
                }

                // Empty state illustration when user has zero transactions in ledger
                if (transactions.isEmpty()) {
                    item(key = "empty_all") {
                        AnimatedRevealBlock(
                            staggerIndex = 1,
                            triggerKey = animKey,
                            reducedMotion = reducedMotion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .padding(top = 14.dp)
                        ) {
                            GharCard {
                                AnimatedEmptyIllustration(
                                    title = "Your Family Ledger Awaits",
                                    subtitle = "Add your first income or expense on Home to watch live insights, trends, and category charts come alive.",
                                    reducedMotion = reducedMotion
                                )
                            }
                        }
                    }
                }

                // 2x3 Stat Grid with sparklines + trend chips + 3D press tilt
                item(key = "stats_row_1") {
                    AnimatedRevealBlock(
                        staggerIndex = 1,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardStatCard(
                                label = "Total Income",
                                amount = periodTotals.income,
                                currencySymbol = currencySymbol,
                                valueColor = colors.income,
                                accentColor = colors.income,
                                sparklineValues = sparklines.income7d,
                                trend = computeTrend(periodTotals.income, prevTotals?.income, higherIsGood = true),
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatCard(
                                label = "Total Expense",
                                amount = periodTotals.expense,
                                currencySymbol = currencySymbol,
                                valueColor = colors.expense,
                                accentColor = colors.expense,
                                sparklineValues = sparklines.expense7d,
                                trend = computeTrend(periodTotals.expense, prevTotals?.expense, higherIsGood = false),
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "stats_row_2") {
                    AnimatedRevealBlock(
                        staggerIndex = 2,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardStatCard(
                                label = "Current Balance",
                                amount = allTotals.balance,
                                currencySymbol = currencySymbol,
                                valueColor = colors.primary,
                                accentColor = colors.primary,
                                sparklineValues = sparklines.net7d,
                                trend = null,
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatCard(
                                label = "Period Savings",
                                amount = periodTotals.balance,
                                currencySymbol = currencySymbol,
                                valueColor = if (periodTotals.balance >= 0) colors.goldDark else colors.expense,
                                accentColor = colors.gold,
                                sparklineValues = sparklines.net7d,
                                trend = computeTrend(periodTotals.balance, prevTotals?.balance, higherIsGood = true),
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "stats_row_3") {
                    AnimatedRevealBlock(
                        staggerIndex = 3,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DashboardStatCard(
                                label = "Today's Income",
                                amount = todayTotals.income,
                                currencySymbol = currencySymbol,
                                valueColor = colors.income,
                                accentColor = colors.blue,
                                sparklineValues = sparklines.income7d,
                                trend = null,
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardStatCard(
                                label = "Today's Expense",
                                amount = todayTotals.expense,
                                currencySymbol = currencySymbol,
                                valueColor = colors.expense,
                                accentColor = colors.violet,
                                sparklineValues = sparklines.expense7d,
                                trend = null,
                                triggerKey = animKey,
                                syncPulse = syncPulse,
                                reducedMotion = reducedMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Horizontal Snap Member Leaderboard
                if (members.isNotEmpty()) {
                    item(key = "leaderboard") {
                        AnimatedRevealBlock(
                            staggerIndex = 4,
                            triggerKey = animKey,
                            reducedMotion = reducedMotion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .padding(top = 18.dp)
                        ) {
                            MemberLeaderboardSection(
                                members = members,
                                periodTransactions = periodFullList,
                                currencySymbol = currencySymbol,
                                reducedMotion = reducedMotion
                            )
                        }
                    }
                }

                // Income vs Expense interactive bar chart
                item(key = "income_vs_expense") {
                    AnimatedRevealBlock(
                        staggerIndex = 5,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 18.dp)
                    ) {
                        Column {
                            SectionTitle(text = "Cash flow")
                            Spacer(Modifier.height(10.dp))
                            IncomeVsExpenseCard(
                                income = periodTotals.income,
                                expense = periodTotals.expense,
                                incomeCount = incomeList.size,
                                expenseCount = expenseList.size,
                                currencySymbol = currencySymbol,
                                triggerKey = animKey,
                                reducedMotion = reducedMotion
                            )
                        }
                    }
                }

                // Monthly spending trend interactive scrubber
                item(key = "monthly_trend") {
                    AnimatedRevealBlock(
                        staggerIndex = 6,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 14.dp)
                    ) {
                        MonthlyTrendCard(
                            transactions = transactions,
                            memberFilter = filters.member,
                            currencySymbol = currencySymbol,
                            triggerKey = animKey,
                            reducedMotion = reducedMotion
                        )
                    }
                }

                // Category-wise Expense Donut & Bars
                item(key = "cat_expense") {
                    AnimatedRevealBlock(
                        staggerIndex = 7,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 18.dp)
                    ) {
                        Column {
                            SectionTitle(text = "Category insights")
                            Spacer(Modifier.height(10.dp))
                            CategoryDonutAndBarsCard(
                                title = "Category-wise Expense",
                                list = expenseList,
                                currencySymbol = currencySymbol,
                                barColors = listOf(colors.expense, Color(0xFFFF9270)),
                                triggerKey = animKey,
                                reducedMotion = reducedMotion
                            )
                        }
                    }
                }

                // Category-wise Income Donut & Bars
                item(key = "cat_income") {
                    AnimatedRevealBlock(
                        staggerIndex = 8,
                        triggerKey = animKey,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(top = 14.dp)
                    ) {
                        CategoryDonutAndBarsCard(
                            title = "Category-wise Income",
                            list = incomeList,
                            currencySymbol = currencySymbol,
                            barColors = listOf(colors.primary, Color(0xFF2FD98A)),
                            triggerKey = animKey,
                            reducedMotion = reducedMotion
                        )
                    }
                }
            }
        }

        // Thin gradient scroll progress bar pinned right under top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.TopCenter)
                .background(colors.border.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scrollProgress.coerceAtLeast(0.02f)
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.primary, colors.gold, colors.violet)
                        )
                    )
            )
        }

        // Session celebration confetti overlay
        ConfettiBurstOverlay(
            visible = showConfetti,
            reducedMotion = reducedMotion,
            onFinished = { showConfetti = false }
        )
    }

    if (pickingDateTarget != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { pickingDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                            if (pickingDateTarget == "from") {
                                onUpdateFilters { it.copy(customFrom = formatted) }
                            } else {
                                onUpdateFilters { it.copy(customTo = formatted) }
                            }
                        }
                        pickingDateTarget = null
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickingDateTarget = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun DateChipButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalGharColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.surface,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(1.dp, colors.border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

private data class SevenDaySparklines(
    val income7d: List<Double>,
    val expense7d: List<Double>,
    val net7d: List<Double>
)

private fun buildSevenDaySparklines(txns: List<LedgerTransaction>): SevenDaySparklines {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val incList = ArrayList<Double>(7)
    val expList = ArrayList<Double>(7)
    val netList = ArrayList<Double>(7)

    for (offset in 6 downTo 0) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -offset)
        val dayKey = fmt.format(cal.time)
        var inc = 0.0
        var exp = 0.0
        txns.forEach { t ->
            if (t.date == dayKey) {
                if (t.type == "Income") inc += t.amount else exp += t.amount
            }
        }
        incList.add(inc)
        expList.add(exp)
        netList.add(inc - exp)
    }
    return SevenDaySparklines(incList, expList, netList)
}

private fun previousPeriodRange(
    period: DashboardPeriod,
    currentRange: Pair<String, String>
): Pair<String, String>? {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return when (period) {
        DashboardPeriod.DAILY -> {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
            val y = fmt.format(cal.time)
            y to y
        }
        DashboardPeriod.WEEKLY -> {
            val startCal = Calendar.getInstance()
            val parsed = runCatching { fmt.parse(currentRange.first) }.getOrNull() ?: return null
            startCal.time = parsed
            val prevEndCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
            val prevStartCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -7) }
            fmt.format(prevStartCal.time) to fmt.format(prevEndCal.time)
        }
        DashboardPeriod.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }
            val start = fmt.format(cal.time)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            val end = fmt.format(cal.time)
            start to end
        }
        DashboardPeriod.YEARLY -> {
            val cal = Calendar.getInstance().apply { add(Calendar.YEAR, -1) }
            val yr = cal.get(Calendar.YEAR)
            "$yr-01-01" to "$yr-12-31"
        }
        DashboardPeriod.CUSTOM -> null
    }
}

private fun computeTrend(
    current: Double,
    previous: Double?,
    higherIsGood: Boolean
): TrendDelta? {
    if (previous == null || previous == 0.0) return null
    val pct = (((current - previous) / abs(previous)) * 100.0).roundToInt()
    if (pct == 0) return null
    val isUp = pct > 0
    val isGood = if (higherIsGood) isUp else !isUp
    return TrendDelta(
        percent = abs(pct).coerceAtMost(999),
        isUp = isUp,
        isGood = isGood
    )
}
