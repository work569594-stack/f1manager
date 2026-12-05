package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GharConstants
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.ui.TxnFilterState
import com.example.ui.components.FilterChipDropdown
import com.example.ui.components.GharCard
import com.example.ui.components.TransactionRow
import com.example.ui.theme.LocalGharColors

@Composable
fun TransactionsScreen(
    transactions: List<LedgerTransaction>,
    members: List<LedgerMember>,
    filters: TxnFilterState,
    currencySymbol: String,
    onUpdateFilters: ((TxnFilterState) -> TxnFilterState) -> Unit,
    onOpenTxnDetail: (LedgerTransaction) -> Unit
) {
    val colors = LocalGharColors.current

    val memberOptions = remember(members) {
        listOf("" to "All Members") + members.map { it.name to it.name }
    }
    val typeOptions = remember {
        listOf("" to "All Types", "Income" to "Income", "Expense" to "Expense")
    }
    val categoryOptions = remember {
        listOf("" to "All Categories") + GharConstants.ALL_CATEGORIES.map { it to it }
    }
    val modeOptions = remember {
        listOf("" to "All Modes", "Cash" to "Cash", "UPI" to "UPI", "Transfer" to "Transfer")
    }
    val monthOptions = remember {
        val names = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        listOf("" to "All Months") + names.mapIndexed { idx, mn ->
            (idx + 1).toString().padStart(2, '0') to mn
        }
    }
    val yearOptions = remember(transactions) {
        val years = transactions.mapNotNull { it.date.takeIf { d -> d.length >= 4 }?.take(4) }
            .distinct().sortedDescending()
        listOf("" to "All Years") + years.map { it to it }
    }

    val filteredList = remember(transactions, filters) {
        val search = filters.searchQuery.trim().lowercase()
        transactions.filter { t ->
            (filters.member.isBlank() || t.member == filters.member) &&
                (filters.type.isBlank() || t.type == filters.type) &&
                (filters.category.isBlank() || t.category == filters.category) &&
                (filters.mode.isBlank() || t.mode.ifBlank { "Cash" } == filters.mode) &&
                (filters.month.isBlank() || (t.date.length >= 7 && t.date.substring(5, 7) == filters.month)) &&
                (filters.year.isBlank() || t.date.startsWith(filters.year)) &&
                (search.isBlank() || t.id.lowercase().contains(search) || t.notes.lowercase().contains(search))
        }.sortedByDescending { it.date + it.time }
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
                // Search Box
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🔎", fontSize = 15.sp)
                        BasicTextField(
                            value = filters.searchQuery,
                            onValueChange = { q -> onUpdateFilters { it.copy(searchQuery = q) } },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("txn_search_input"),
                            decorationBox = { innerTextField ->
                                if (filters.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search by Transaction ID or notes",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSoft
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Horizontal filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipDropdown(
                        label = "All Members",
                        options = memberOptions,
                        selectedValue = filters.member,
                        onSelect = { v -> onUpdateFilters { it.copy(member = v) } },
                        testTag = "filter_member"
                    )
                    FilterChipDropdown(
                        label = "All Types",
                        options = typeOptions,
                        selectedValue = filters.type,
                        onSelect = { v -> onUpdateFilters { it.copy(type = v) } },
                        testTag = "filter_type"
                    )
                    FilterChipDropdown(
                        label = "All Categories",
                        options = categoryOptions,
                        selectedValue = filters.category,
                        onSelect = { v -> onUpdateFilters { it.copy(category = v) } },
                        testTag = "filter_category"
                    )
                    FilterChipDropdown(
                        label = "All Modes",
                        options = modeOptions,
                        selectedValue = filters.mode,
                        onSelect = { v -> onUpdateFilters { it.copy(mode = v) } },
                        testTag = "filter_mode"
                    )
                    FilterChipDropdown(
                        label = "All Months",
                        options = monthOptions,
                        selectedValue = filters.month,
                        onSelect = { v -> onUpdateFilters { it.copy(month = v) } },
                        testTag = "filter_month"
                    )
                    FilterChipDropdown(
                        label = "All Years",
                        options = yearOptions,
                        selectedValue = filters.year,
                        onSelect = { v -> onUpdateFilters { it.copy(year = v) } },
                        testTag = "filter_year"
                    )
                }

                Spacer(Modifier.height(14.dp))

                GharCard {
                    if (filteredList.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 44.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🔍", fontSize = 36.sp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No transactions match your filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSoft,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredList.forEachIndexed { idx, txn ->
                                TransactionRow(
                                    txn = txn,
                                    currencySymbol = currencySymbol,
                                    showDivider = idx < filteredList.lastIndex,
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
