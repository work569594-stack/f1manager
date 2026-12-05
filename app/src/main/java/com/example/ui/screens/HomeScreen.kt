package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.excludeTransfers
import com.example.data.model.todayIso
import com.example.ui.components.AnimatedCurrencyText
import com.example.ui.components.GharCard
import com.example.ui.components.MainTab
import com.example.ui.components.SectionTitle
import com.example.ui.components.TransactionRow
import com.example.ui.theme.GoldTextDark
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.QuicksandFontFamily

@Composable
fun HomeScreen(
    transactions: List<LedgerTransaction>,
    currencySymbol: String,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenTransfer: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onOpenTxnDetail: (LedgerTransaction) -> Unit
) {
    val colors = LocalGharColors.current
    val today = remember { todayIso() }
    val todayTotals = remember(transactions, today) {
        computeTotals(excludeTransfers(transactions.filter { it.date == today }))
    }
    val allTotals = remember(transactions) {
        computeTotals(excludeTransfers(transactions))
    }
    val recent = remember(transactions) {
        transactions.sortedByDescending { it.date + it.time }.take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // Hero Wallet Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(colors.primary, colors.primary2, colors.primaryDark)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x66F0A93A), Color.Transparent),
                                center = Offset(size.width, 0f),
                                radius = size.width * 0.55f
                            ),
                            center = Offset(size.width, 0f),
                            radius = size.width * 0.55f
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.07f),
                            radius = 85.dp.toPx(),
                            center = Offset(20.dp.toPx(), (-10).dp.toPx())
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 18.dp, top = 22.dp, bottom = 34.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "💼 Current Balance",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(Modifier.height(8.dp))
                            AnimatedCurrencyText(
                                amount = allTotals.balance,
                                currencySymbol = currencySymbol,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                modifier = Modifier.testTag("home_balance_text")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(colors.gold, colors.goldDark))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currencySymbol,
                                fontFamily = QuicksandFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = GoldTextDark
                            )
                        }
                    }
                }

                // Overlapping Today In / Today Out Chip Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-18).dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TodayChipCard(
                        icon = "⬆️",
                        label = "TODAY IN",
                        amount = todayTotals.income,
                        currencySymbol = currencySymbol,
                        iconBg = colors.primarySoft,
                        amountColor = colors.income,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_today_income")
                    )
                    TodayChipCard(
                        icon = "⬇️",
                        label = "TODAY OUT",
                        amount = todayTotals.expense,
                        currencySymbol = currencySymbol,
                        iconBg = colors.expenseSoft,
                        amountColor = colors.expense,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_today_expense")
                    )
                }

                SectionTitle(text = "Quick actions")
                Spacer(Modifier.height(12.dp))

                // 2x2 Quick Actions Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        emoji = "➕",
                        label = "Add Income",
                        tileColors = listOf(Color(0xFF16C56B), Color(0xFF0B6B3A)),
                        onClick = onAddIncome,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_income")
                    )
                    QuickActionCard(
                        emoji = "➖",
                        label = "Add Expense",
                        tileColors = listOf(Color(0xFFFF7A55), Color(0xFFE23F1E)),
                        onClick = onAddExpense,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_expense")
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        emoji = "📜",
                        label = "Transaction History",
                        tileColors = listOf(Color(0xFF8E6FF0), Color(0xFF6446C4)),
                        onClick = { onNavigateTab(MainTab.TRANSACTIONS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_history")
                    )
                    QuickActionCard(
                        emoji = "📊",
                        label = "Dashboard",
                        tileColors = listOf(Color(0xFF3D9BF0), Color(0xFF2461B8)),
                        onClick = { onNavigateTab(MainTab.DASHBOARD) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_dashboard")
                    )
                }
                Spacer(Modifier.height(12.dp))

                // Full-width Transfer card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenTransfer)
                        .testTag("quick_transfer"),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.violetSoft, colors.surface)
                                )
                            )
                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFF5C05C), Color(0xFFD68B1B)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🔄", fontSize = 21.sp)
                        }
                        Text(
                            text = "Transfer",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.text
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                SectionTitle(text = "Recent activity")
                Spacer(Modifier.height(12.dp))

                GharCard {
                    if (recent.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🧾", fontSize = 36.sp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No transactions yet.\nTap \"Add Income\" or \"Add Expense\" to get started.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSoft,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recent.forEachIndexed { idx, txn ->
                                TransactionRow(
                                    txn = txn,
                                    currencySymbol = currencySymbol,
                                    showDivider = idx < recent.lastIndex,
                                    onClick = { onOpenTxnDetail(txn) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayChipCard(
    icon: String,
    label: String,
    amount: Double,
    currencySymbol: String,
    iconBg: Color,
    amountColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = icon, fontSize = 14.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = colors.textSoft,
                    maxLines = 1
                )
                AnimatedCurrencyText(
                    amount = amount,
                    currencySymbol = currencySymbol,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    emoji: String,
    label: String,
    tileColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(tileColors)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp, color = Color.White)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
