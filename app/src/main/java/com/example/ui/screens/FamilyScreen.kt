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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.formatCurrency
import com.example.ui.components.GharCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionTitle
import com.example.ui.theme.LocalGharColors

@Composable
fun FamilyScreen(
    members: List<LedgerMember>,
    transactions: List<LedgerTransaction>,
    currencySymbol: String,
    onAddMember: () -> Unit,
    onOpenMemberDetail: (LedgerMember) -> Unit,
    onEditMember: (LedgerMember) -> Unit
) {
    val colors = LocalGharColors.current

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
                SectionTitle(text = "Family members")
                Spacer(Modifier.height(12.dp))

                // Dashed Add Family Member button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(listOf(colors.primarySoft, colors.surface))
                        )
                        .clickable(onClick = onAddMember)
                        .testTag("add_member_button")
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = colors.primary,
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "➕", fontSize = 16.sp)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "Add family member",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                GharCard {
                    if (members.isEmpty()) {
                        Text(
                            text = "No family members yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSoft,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp)
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            members.forEachIndexed { idx, member ->
                                val memberTotals = remember(transactions, member.name) {
                                    computeTotals(transactions.filter { it.member == member.name })
                                }
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenMemberDetail(member) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("member_card_${member.name}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        MemberAvatar(member = member, size = 48.dp, fontSizeSp = 18)

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                color = colors.text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = "Income ${formatCurrency(memberTotals.income, currencySymbol)} · Expense ${formatCurrency(memberTotals.expense, currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textSoft,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatCurrency(memberTotals.balance, currencySymbol),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.primary
                                            )
                                            Text(
                                                text = "balance",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = colors.textSoft
                                            )
                                        }

                                        IconButton(
                                            onClick = { onEditMember(member) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("edit_member_${member.name}")
                                                .semantics { contentDescription = "Edit ${member.name}" }
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = colors.surfaceAlt,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(text = "✏️", fontSize = 14.sp)
                                                }
                                            }
                                        }
                                    }
                                    if (idx < members.lastIndex) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(colors.border)
                                        )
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
