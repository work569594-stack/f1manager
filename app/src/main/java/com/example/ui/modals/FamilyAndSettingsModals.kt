package com.example.ui.modals

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.ExportHelper
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.formatCurrency
import com.example.data.model.todayIso
import com.example.ui.components.GharCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionTitle
import com.example.ui.components.TransactionRow
import com.example.ui.theme.LocalGharColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: LedgerMember,
    transactions: List<LedgerTransaction>,
    currencySymbol: String,
    onOpenTxnDetail: (LedgerTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val memberTxns = remember(transactions, member.name) {
        transactions.filter { it.member == member.name }
            .sortedByDescending { it.date + it.time }
    }
    val totals = remember(memberTxns) { computeTotals(memberTxns) }
    val monthKey = remember { todayIso().take(7) }
    val monthTotals = remember(memberTxns, monthKey) {
        computeTotals(memberTxns.filter { it.date.startsWith(monthKey) })
    }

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
                text = member.name,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text
            )
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard("Total Income", formatCurrency(totals.income, currencySymbol), colors.income, Modifier.weight(1f))
                MiniStatCard("Total Expense", formatCurrency(totals.expense, currencySymbol), colors.expense, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard("Balance", formatCurrency(totals.balance, currencySymbol), colors.primary, Modifier.weight(1f))
                MiniStatCard("This Month Savings", formatCurrency(monthTotals.balance, currencySymbol), colors.text, Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle(text = "Transaction history")
            Spacer(Modifier.height(10.dp))

            GharCard {
                if (memberTxns.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🧾", fontSize = 34.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No transactions yet for ${member.name}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSoft,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val shown = memberTxns.take(25)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        shown.forEachIndexed { idx, t ->
                            TransactionRow(
                                txn = t,
                                currencySymbol = currencySymbol,
                                showDivider = idx < shown.lastIndex,
                                onClick = { onOpenTxnDetail(t) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(68.dp)
                    .background(colors.primary)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSoft
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = valueColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditSheet(
    existingMember: LedgerMember?,
    transactions: List<LedgerTransaction>,
    isBusy: Boolean,
    onSave: (name: String, avatarData: String?, avatarChanged: Boolean) -> Unit,
    onDelete: () -> Unit,
    onValidationError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existingMember?.name ?: "") }
    var avatarData by remember { mutableStateOf(existingMember?.avatarData) }
    var avatarChanged by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ExportHelper.decodeAndCropAvatarDataUri(context, uri)
            if (encoded != null) {
                avatarData = encoded
                avatarChanged = true
            } else {
                onValidationError("Could not read selected image")
            }
        }
    }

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
            Text(
                text = if (existingMember != null) "Edit Member" else "Add Member",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(16.dp))

            val previewMember = LedgerMember(
                id = existingMember?.id ?: "preview",
                name = name,
                avatarData = avatarData
            )
            MemberAvatar(member = previewMember, size = 88.dp, fontSizeSp = 30)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.primarySoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("member_choose_photo_btn")
                ) {
                    Text(
                        text = "📷 Choose photo",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                if (!avatarData.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.expenseSoft,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                avatarData = null
                                avatarChanged = true
                            }
                    ) {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.expense,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                FieldLabel("Name")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Grandma") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_name_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        onValidationError("Please enter a name")
                    } else {
                        onSave(clean, avatarData, avatarChanged)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_member_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White)
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge)
            }

            if (existingMember != null) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { confirmDelete = true },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("delete_member_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger, contentColor = Color.White)
                ) {
                    Text("Delete Member", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmDelete && existingMember != null) {
        val txnCount = transactions.count { it.member == existingMember.name }
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Remove Member") },
            text = {
                Text(
                    if (txnCount > 0) {
                        "Remove ${existingMember.name} from Family? Their $txnCount past transaction(s) will stay in your history, but they'll no longer appear in the member list."
                    } else {
                        "Remove ${existingMember.name} from Family?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) { Text("Remove", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPickerSheet(
    members: List<LedgerMember>,
    onExport: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMember by remember { mutableStateOf<String?>(null) }
    var dropdownOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Export to Excel",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Choose whose transactions to include in the Excel file.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
            Spacer(Modifier.height(14.dp))

            FieldLabel("Export for")
            Box {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, colors.border, RoundedCornerShape(14.dp))
                        .clickable { dropdownOpen = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedMember ?: "All Family Members",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.text
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.textSoft)
                    }
                }
                DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("All Family Members") },
                        onClick = {
                            selectedMember = null
                            dropdownOpen = false
                        }
                    )
                    members.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = {
                                selectedMember = m.name
                                dropdownOpen = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onExport(selectedMember) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("run_excel_export_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White)
            ) {
                Text("Export", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilySyncSetupSheet(
    isBusy: Boolean,
    onCreateCode: () -> Unit,
    onJoinCode: (String) -> Unit,
    onSkip: () -> Unit
) {
    val colors = LocalGharColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codeInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onSkip,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Sync With Family",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.text
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Create a Family Code once, then everyone enters the same code on their phone. All entries will sync automatically for everyone.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text
            )
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onCreateCode,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_family_code_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White)
            ) {
                Text("Create a New Family Code", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Or Join With a Code Someone Shared")
            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it.uppercase().take(6) },
                placeholder = { Text("e.g. AB12CD") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("join_family_code_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = { onJoinCode(codeInput) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("join_family_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Join Family", color = colors.primary, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Skip for now (use this device only)", color = colors.textSoft)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSheet(onDismiss: () -> Unit) {
    val colors = LocalGharColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text("About", style = MaterialTheme.typography.headlineSmall, color = colors.text)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Ghar Khata helps your whole household record income and expenses in seconds, and see exactly where the money goes — together.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Version 1.0 · Built for parents, kids, and grandparents alike. No spreadsheets, no jargon — just tap, pick, and save.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSheet(onDismiss: () -> Unit) {
    val colors = LocalGharColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.bg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Help", style = MaterialTheme.typography.headlineSmall, color = colors.text)
            HelpLine("Add a transaction:", "Tap \"Add Income\" or \"Add Expense\" on Home, choose who it's for, pick a category, type the amount, and save.")
            HelpLine("Find a transaction:", "Go to Transactions, then search by ID or notes, or use the filters above the list.")
            HelpLine("See where money goes:", "Open Dashboard for totals and charts, or Family to see each person's balance.")
            HelpLine("Keep a copy safe:", "In Settings, use Backup to save your data, and Restore to load it back.")
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun HelpLine(title: String, body: String) {
    val colors = LocalGharColors.current
    Column {
        Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.text)
        Text(text = body, style = MaterialTheme.typography.bodySmall, color = colors.textSoft)
    }
}
