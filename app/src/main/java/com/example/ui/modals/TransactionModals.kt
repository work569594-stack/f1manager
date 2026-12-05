package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GharConstants
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.formatCurrency
import com.example.data.model.nowTimeStr
import com.example.data.model.todayIso
import com.example.ui.components.GharCard
import com.example.ui.theme.LocalGharColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxnFormSheet(
    initialType: String,
    existingTxn: LedgerTransaction?,
    members: List<LedgerMember>,
    currencySymbol: String,
    isBusy: Boolean,
    onAddInlineMember: (String, (String) -> Unit) -> Unit,
    onSave: (
        date: String,
        time: String,
        member: String,
        type: String,
        category: String,
        mode: String,
        amount: Double,
        notes: String
    ) -> Unit,
    onValidationError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var date by remember { mutableStateOf(existingTxn?.date ?: todayIso()) }
    var time by remember { mutableStateOf(existingTxn?.time ?: nowTimeStr()) }
    var selectedMember by remember {
        mutableStateOf(existingTxn?.member ?: members.firstOrNull()?.name ?: "")
    }
    var showAddMemberRow by remember { mutableStateOf(false) }
    var newMemberName by remember { mutableStateOf("") }

    var txnType by remember { mutableStateOf(existingTxn?.type ?: initialType) }
    val categoryList = if (txnType == "Income") GharConstants.INCOME_CATEGORIES else GharConstants.EXPENSE_CATEGORIES

    val initialCatInList = existingTxn?.category?.let { it in categoryList } ?: true
    var selectedCategory by remember {
        mutableStateOf(
            when {
                existingTxn == null -> categoryList.first()
                initialCatInList -> existingTxn.category
                else -> "Other"
            }
        )
    }
    var customCategory by remember {
        mutableStateOf(if (existingTxn != null && !initialCatInList) existingTxn.category else "")
    }
    var paymentMode by remember { mutableStateOf(existingTxn?.mode?.ifBlank { "Cash" } ?: "Cash") }
    var amountText by remember { mutableStateOf(existingTxn?.amount?.toString() ?: "") }
    var notesText by remember { mutableStateOf(existingTxn?.notes ?: "") }

    var memberDropdownOpen by remember { mutableStateOf(false) }
    var catDropdownOpen by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (existingTxn != null) "Edit Transaction" else "Add $txnType",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text
            )
            Spacer(Modifier.height(14.dp))

            FieldLabel("Transaction ID")
            OutlinedTextField(
                value = existingTxn?.id ?: "",
                onValueChange = {},
                readOnly = true,
                placeholder = { Text("Generated after saving") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Date")
                    PickerFieldBox(
                        value = date,
                        onClick = { showDatePicker = true },
                        testTag = "txn_date_picker"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Time")
                    PickerFieldBox(
                        value = time,
                        onClick = { showTimePicker = true },
                        testTag = "txn_time_picker"
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Family Member")
            Box {
                PickerFieldBox(
                    value = if (showAddMemberRow) "+ Add new member" else selectedMember.ifBlank { "Select member" },
                    onClick = { memberDropdownOpen = true },
                    testTag = "txn_member_dropdown"
                )
                DropdownMenu(
                    expanded = memberDropdownOpen,
                    onDismissRequest = { memberDropdownOpen = false }
                ) {
                    members.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = {
                                selectedMember = m.name
                                showAddMemberRow = false
                                memberDropdownOpen = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("+ Add new member", color = colors.primary, fontWeight = FontWeight.Bold) },
                        onClick = {
                            showAddMemberRow = true
                            memberDropdownOpen = false
                        }
                    )
                }
            }
            if (showAddMemberRow) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMemberName,
                        onValueChange = { newMemberName = it },
                        placeholder = { Text("Enter member name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inline_new_member_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Button(
                        onClick = {
                            val clean = newMemberName.trim()
                            if (clean.isEmpty()) {
                                onValidationError("Please enter a name")
                            } else {
                                onAddInlineMember(clean) { createdName ->
                                    selectedMember = createdName
                                    showAddMemberRow = false
                                    newMemberName = ""
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Add")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Transaction Type")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypePill(
                    label = "Income",
                    selected = txnType == "Income",
                    activeColor = colors.primary,
                    activeBg = colors.primarySoft,
                    onClick = {
                        txnType = "Income"
                        selectedCategory = GharConstants.INCOME_CATEGORIES.first()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_income")
                )
                TypePill(
                    label = "Expense",
                    selected = txnType == "Expense",
                    activeColor = colors.expense,
                    activeBg = colors.expenseSoft,
                    onClick = {
                        txnType = "Expense"
                        selectedCategory = GharConstants.EXPENSE_CATEGORIES.first()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_expense")
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Category")
            Box {
                PickerFieldBox(
                    value = "${GharConstants.categoryIcon(selectedCategory)} $selectedCategory",
                    onClick = { catDropdownOpen = true },
                    testTag = "txn_category_dropdown"
                )
                DropdownMenu(
                    expanded = catDropdownOpen,
                    onDismissRequest = { catDropdownOpen = false }
                ) {
                    categoryList.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text("${GharConstants.categoryIcon(cat)} $cat") },
                            onClick = {
                                selectedCategory = cat
                                catDropdownOpen = false
                            }
                        )
                    }
                }
            }
            if (selectedCategory == "Other") {
                Spacer(Modifier.height(10.dp))
                FieldLabel("Enter Category Name")
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it },
                    placeholder = { Text("e.g. Charity, Pocket Money") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("txn_custom_category_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Payment Mode")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TypePill(
                    label = "💵 Cash",
                    selected = paymentMode == "Cash",
                    activeColor = colors.primary,
                    activeBg = colors.primarySoft,
                    onClick = { paymentMode = "Cash" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_mode_cash")
                )
                TypePill(
                    label = "📲 UPI",
                    selected = paymentMode == "UPI",
                    activeColor = colors.primary,
                    activeBg = colors.primarySoft,
                    onClick = { paymentMode = "UPI" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pill_mode_upi")
                )
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Amount")
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                prefix = {
                    Text(
                        text = "$currencySymbol ",
                        fontWeight = FontWeight.Bold,
                        color = colors.textSoft
                    )
                },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("txn_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel("Notes (optional)")
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                placeholder = { Text("e.g. Bought groceries") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("txn_notes_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    val finalCategory = if (selectedCategory == "Other") {
                        customCategory.trim()
                    } else {
                        selectedCategory
                    }
                    if (finalCategory.isEmpty()) {
                        onValidationError("Please enter a category name")
                        return@Button
                    }
                    val amt = amountText.toDoubleOrNull()
                    if (date.isBlank() || time.isBlank() || selectedMember.isBlank() || amt == null || amt <= 0.0) {
                        onValidationError("Please fill in date, member, category and a valid amount")
                        return@Button
                    }
                    onSave(date, time, selectedMember, txnType, finalCategory, paymentMode, amt, notesText)
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_txn_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = Color.White
                )
            ) {
                Text("Save Transaction", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 12
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(initialHour = h, initialMinute = m, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        time = "${timeState.hour.toString().padStart(2, '0')}:${timeState.minute.toString().padStart(2, '0')}"
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSheet(
    members: List<LedgerMember>,
    currencySymbol: String,
    isBusy: Boolean,
    onSaveTransfer: (
        date: String,
        time: String,
        from: String,
        to: String,
        category: String,
        amount: Double,
        reason: String
    ) -> Unit,
    onValidationError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var date by remember { mutableStateOf(todayIso()) }
    var time by remember { mutableStateOf(nowTimeStr()) }
    var fromMember by remember { mutableStateOf(members.firstOrNull()?.name ?: "") }
    var toMember by remember {
        mutableStateOf(members.firstOrNull { it.name != fromMember }?.name ?: "")
    }
    var category by remember { mutableStateOf("Transfer") }
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }

    var fromOpen by remember { mutableStateOf(false) }
    var toOpen by remember { mutableStateOf(false) }
    var catOpen by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Transfer Money",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Date")
                    PickerFieldBox(value = date, onClick = { showDatePicker = true }, testTag = "trf_date_picker")
                }
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Time")
                    PickerFieldBox(value = time, onClick = { showTimePicker = true }, testTag = "trf_time_picker")
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("From")
            Box {
                PickerFieldBox(value = fromMember, onClick = { fromOpen = true }, testTag = "trf_from_dropdown")
                DropdownMenu(expanded = fromOpen, onDismissRequest = { fromOpen = false }) {
                    members.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = {
                                fromMember = m.name
                                if (toMember == fromMember) {
                                    toMember = members.firstOrNull { it.name != fromMember }?.name ?: ""
                                }
                                fromOpen = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("To")
            Box {
                PickerFieldBox(value = toMember, onClick = { toOpen = true }, testTag = "trf_to_dropdown")
                DropdownMenu(expanded = toOpen, onDismissRequest = { toOpen = false }) {
                    members.filter { it.name != fromMember }.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = {
                                toMember = m.name
                                toOpen = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Category")
            Box {
                PickerFieldBox(
                    value = "${GharConstants.categoryIcon(category)} $category",
                    onClick = { catOpen = true },
                    testTag = "trf_cat_dropdown"
                )
                DropdownMenu(expanded = catOpen, onDismissRequest = { catOpen = false }) {
                    GharConstants.ALL_CATEGORIES.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${GharConstants.categoryIcon(c)} $c") },
                            onClick = {
                                category = c
                                catOpen = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            FieldLabel("Amount")
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                prefix = { Text("$currencySymbol ", fontWeight = FontWeight.Bold, color = colors.textSoft) },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trf_amount_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))

            FieldLabel("Reason (optional)")
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                placeholder = { Text("e.g. Pocket money") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trf_reason_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(10.dp))

            Text(
                text = "This records an expense for the sender and an income for the receiver, linked by the same Transfer ID. It won't change the family's total balance.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (date.isBlank() || time.isBlank() || fromMember.isBlank() || toMember.isBlank() || amt == null || amt <= 0.0) {
                        onValidationError("Please fill in date, from, to and a valid amount")
                        return@Button
                    }
                    if (fromMember == toMember) {
                        onValidationError("Sender and receiver must be different family members")
                        return@Button
                    }
                    onSaveTransfer(date, time, fromMember, toMember, category, amt, reason)
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transfer_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White)
            ) {
                Text("Save Transfer", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }

    if (showTimePicker) {
        val parts = time.split(":")
        val timeState = rememberTimePickerState(
            initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 12,
            initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    time = "${timeState.hour.toString().padStart(2, '0')}:${timeState.minute.toString().padStart(2, '0')}"
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = timeState) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TxnDetailSheet(
    txn: LedgerTransaction,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }

    val tint = GharConstants.categoryTint(txn.category)
    val isIncome = txn.type == "Income"
    val fmtDateTime = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.16f), tint.copy(alpha = 0.30f)))),
                contentAlignment = Alignment.Center
            ) {
                Text(text = GharConstants.categoryIcon(txn.category), fontSize = 30.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${if (isIncome) "+" else "-"}${formatCurrency(txn.amount, currencySymbol)}",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp),
                color = if (isIncome) colors.income else colors.expense
            )
            Text(
                text = "${txn.category} · ${txn.type}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
            Spacer(Modifier.height(16.dp))

            GharCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DetailLine("Transaction ID", txn.id)
                    if (!txn.transferId.isNullOrBlank()) {
                        DetailLine("Transfer ID", txn.transferId)
                        DetailLine(
                            if (txn.type == "Expense") "Transferred To" else "Transferred From",
                            txn.transferPeer ?: "—"
                        )
                    }
                    DetailLine("Date", txn.date)
                    DetailLine("Time", txn.time)
                    DetailLine("Family Member", txn.member)
                    DetailLine("Payment Mode", txn.mode.ifBlank { "Cash" })
                    DetailLine("Notes", txn.notes.ifBlank { "—" })
                    DetailLine(
                        "Created",
                        txn.createdAt?.toDate()?.let { fmtDateTime.format(it) } ?: "Just now"
                    )
                    DetailLine(
                        "Last Updated",
                        txn.updatedAt?.toDate()?.let { fmtDateTime.format(it) } ?: "Just now",
                        showDivider = false
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (txn.transferId.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_edit_txn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Edit", color = colors.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Button(
                    onClick = { showConfirmDelete = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_delete_txn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White)
                ) {
                    Text(
                        text = if (!txn.transferId.isNullOrBlank()) "Delete Transfer" else "Delete",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Confirm Delete") },
            text = {
                Text(
                    if (!txn.transferId.isNullOrBlank()) {
                        "Delete this transfer? Both the linked expense and income entries will be removed. This cannot be undone."
                    } else {
                        "Delete this transaction? This cannot be undone."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun FieldLabel(text: String) {
    val colors = LocalGharColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
        color = colors.textSoft,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun PickerFieldBox(
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalGharColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.text
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = colors.textSoft
            )
        }
    }
}

@Composable
private fun TypePill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) activeBg else colors.surface,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 2.dp,
                color = if (selected) activeColor else colors.border,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) activeColor else colors.textSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp)
        )
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    val colors = LocalGharColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSoft
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.text,
                textAlign = TextAlign.End
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border)
            )
        }
    }
}
