package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.export.ExportHelper
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.excludeTransfers
import com.example.data.model.todayIso
import com.example.data.repository.GharKhataRepository
import com.example.ui.GharKhataViewModel
import com.example.ui.LedgerData
import com.example.ui.UiState
import com.example.ui.components.GharBottomNav
import com.example.ui.components.GharToastBanner
import com.example.ui.components.MainTab
import com.example.ui.components.GharTopBar
import com.example.ui.components.moodFromSavingsRate
import com.example.ui.modals.AboutSheet
import com.example.ui.modals.ExportPickerSheet
import com.example.ui.modals.FamilySyncSetupSheet
import com.example.ui.modals.HelpSheet
import com.example.ui.modals.MemberDetailSheet
import com.example.ui.modals.MemberEditSheet
import com.example.ui.modals.TransferSheet
import com.example.ui.modals.TxnDetailSheet
import com.example.ui.modals.TxnFormSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FamilyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.Vault3DOverlay
import com.example.ui.theme.GharKhataTheme
import com.example.ui.theme.LocalGharColors
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        GharKhataTheme(darkTheme = false) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        key(user.uid) {
            GharKhataRoot(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
fun GharKhataRoot(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GharKhataViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GharKhataViewModel(GharKhataRepository(db), currentUserId)
            }
        }
    )

    val settings by viewModel.settingsFlow.collectAsStateWithLifecycle()
    val ledgerState by viewModel.ledgerState.collectAsStateWithLifecycle()
    val txnFilters by viewModel.txnFilters.collectAsStateWithLifecycle()
    val dashFilters by viewModel.dashFilters.collectAsStateWithLifecycle()
    val hasPlayedDashCelebration by viewModel.hasPlayedDashCelebration.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    // Modal state
    var txnFormState by remember { mutableStateOf<Pair<String, LedgerTransaction?>?>(null) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var detailTxn by remember { mutableStateOf<LedgerTransaction?>(null) }
    var detailMember by remember { mutableStateOf<LedgerMember?>(null) }
    var editMemberState by remember { mutableStateOf<Pair<Boolean, LedgerMember?>?>(null) }
    var showExportPicker by remember { mutableStateOf(false) }
    var showFamilySetup by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var show3DVault by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { msg ->
            toastMsg = msg
        }
    }
    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2400L)
            toastMsg = null
        }
    }

    if (currentTab != MainTab.HOME) {
        BackHandler { currentTab = MainTab.HOME }
    }

    val ledgerData = (ledgerState as? UiState.Success<LedgerData>)?.data ?: LedgerData(settings = settings)
    val familyCode = settings.familyCode?.takeIf { it.isNotBlank() }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val parsed = ExportHelper.parseBackupJson(text)
                    viewModel.restoreBackup(familyCode, parsed)
                } else {
                    viewModel.emitToast("Restore failed: empty file")
                }
            } catch (_: Exception) {
                viewModel.emitToast("Restore failed: invalid file")
            }
        }
    }

    GharKhataTheme(darkTheme = settings.darkMode) {
        val colors = LocalGharColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.bgGradTop, colors.bg)))
        ) {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                topBar = {
                    GharTopBar(
                        title = currentTab.title,
                        subtitle = currentTab.subtitle,
                        darkMode = settings.darkMode,
                        onToggleDarkMode = { viewModel.toggleDarkMode(settings.darkMode) }
                    )
                },
                bottomBar = {
                    GharBottomNav(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    when (val state = ledgerState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    color = colors.danger,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(
                                    onClick = {
                                        GoogleAuthHelper.signOut(credentialManager, scope)
                                    },
                                    modifier = Modifier.padding(top = 16.dp)
                                ) {
                                    Text("Sign out & retry")
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    transactions = data.transactions,
                                    currencySymbol = data.settings.currency,
                                    onAddIncome = { txnFormState = "Income" to null },
                                    onAddExpense = { txnFormState = "Expense" to null },
                                    onOpenTransfer = {
                                        if (data.members.size < 2) {
                                            viewModel.emitToast("Add at least 2 family members to make a transfer")
                                        } else {
                                            showTransferSheet = true
                                        }
                                    },
                                    onNavigateTab = { currentTab = it },
                                    onOpenTxnDetail = { detailTxn = it }
                                )

                                MainTab.TRANSACTIONS -> TransactionsScreen(
                                    transactions = data.transactions,
                                    members = data.members,
                                    filters = txnFilters,
                                    currencySymbol = data.settings.currency,
                                    onUpdateFilters = viewModel::updateTxnFilters,
                                    onOpenTxnDetail = { detailTxn = it }
                                )

                                MainTab.DASHBOARD -> DashboardScreen(
                                    transactions = data.transactions,
                                    members = data.members,
                                    filters = dashFilters,
                                    currencySymbol = data.settings.currency,
                                    onUpdateFilters = viewModel::updateDashFilters,
                                    hasPlayedCelebration = hasPlayedDashCelebration,
                                    onMarkCelebrated = viewModel::markDashboardCelebrated,
                                    onOpen3DVault = { show3DVault = true }
                                )

                                MainTab.FAMILY -> FamilyScreen(
                                    members = data.members,
                                    transactions = data.transactions,
                                    currencySymbol = data.settings.currency,
                                    onAddMember = { editMemberState = true to null },
                                    onOpenMemberDetail = { detailMember = it },
                                    onEditMember = { editMemberState = true to it }
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    settings = data.settings,
                                    userEmail = userEmail,
                                    onToggleDarkMode = { viewModel.toggleDarkMode(data.settings.darkMode) },
                                    onSelectCurrency = { sym -> viewModel.setCurrency(sym, familyCode) },
                                    onOpenFamilySyncSetup = { showFamilySetup = true },
                                    onLeaveFamilySync = { viewModel.leaveFamilySync(familyCode) },
                                    onCopiedCode = { viewModel.emitToast("Code copied — share it on WhatsApp!") },
                                    onBackup = {
                                        val json = ExportHelper.buildBackupJson(
                                            data.transactions,
                                            data.members,
                                            data.settings
                                        )
                                        ExportHelper.shareExportFile(
                                            context = context,
                                            filename = "ghar_khata_backup_${todayIso()}.json",
                                            mimeType = "application/json",
                                            bytes = json.toByteArray(Charsets.UTF_8)
                                        )
                                        viewModel.emitToast("Backup ready to save")
                                    },
                                    onRestore = {
                                        restoreLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    onOpenExportExcel = { showExportPicker = true },
                                    onExportPdf = {
                                        if (data.transactions.isEmpty()) {
                                            viewModel.emitToast("No transactions to export yet")
                                        } else {
                                            val pdfBytes = ExportHelper.writePdfBytes(
                                                data.transactions,
                                                data.settings.currency
                                            )
                                            ExportHelper.shareExportFile(
                                                context = context,
                                                filename = "ghar_khata_report_${todayIso()}.pdf",
                                                mimeType = "application/pdf",
                                                bytes = pdfBytes
                                            )
                                            viewModel.emitToast("PDF report ready")
                                        }
                                    },
                                    onOpenAbout = { showAbout = true },
                                    onOpenHelp = { showHelp = true },
                                    onSignOut = {
                                        GoogleAuthHelper.signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Floating Toast Banner above bottom navigation
            GharToastBanner(
                message = toastMsg,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 104.dp)
            )

            // Full-bleed Three.js 3D Ghar Vault overlay
            if (show3DVault) {
                val allScoped = excludeTransfers(ledgerData.transactions)
                val allTotals = computeTotals(allScoped)
                val mood = moodFromSavingsRate(
                    income = allTotals.income,
                    expense = allTotals.expense,
                    isDark = settings.darkMode
                )
                Vault3DOverlay(
                    netBalance = allTotals.balance,
                    periodIncome = allTotals.income,
                    periodExpense = allTotals.expense,
                    mood = mood,
                    members = ledgerData.members,
                    periodTransactions = ledgerData.transactions,
                    currencySymbol = ledgerData.settings.currency,
                    darkMode = settings.darkMode,
                    onClose = { show3DVault = false }
                )
            }
        }

        // Modals
        txnFormState?.let { (initialType, existingTxn) ->
            TxnFormSheet(
                initialType = initialType,
                existingTxn = existingTxn,
                members = ledgerData.members,
                currencySymbol = ledgerData.settings.currency,
                isBusy = isBusy,
                onAddInlineMember = { name, onDone ->
                    viewModel.saveMember(
                        familyCode = familyCode,
                        existingMember = null,
                        newName = name,
                        newAvatarData = null,
                        avatarChanged = false,
                        allMembers = ledgerData.members,
                        allTxns = ledgerData.transactions,
                        onSuccess = { saved -> onDone(saved.name) }
                    )
                },
                onSave = { date, time, member, type, category, mode, amount, notes ->
                    viewModel.saveTransaction(
                        familyCode = familyCode,
                        existingId = existingTxn?.id,
                        existingTxns = ledgerData.transactions,
                        date = date,
                        time = time,
                        member = member,
                        type = type,
                        category = category,
                        mode = mode,
                        amount = amount,
                        notes = notes,
                        onSuccess = { txnFormState = null }
                    )
                },
                onValidationError = viewModel::emitToast,
                onDismiss = { txnFormState = null }
            )
        }

        if (showTransferSheet) {
            TransferSheet(
                members = ledgerData.members,
                currencySymbol = ledgerData.settings.currency,
                isBusy = isBusy,
                onSaveTransfer = { date, time, from, to, category, amount, reason ->
                    viewModel.saveTransfer(
                        familyCode = familyCode,
                        existingTxns = ledgerData.transactions,
                        date = date,
                        time = time,
                        fromMember = from,
                        toMember = to,
                        category = category,
                        amount = amount,
                        reason = reason,
                        onSuccess = { showTransferSheet = false }
                    )
                },
                onValidationError = viewModel::emitToast,
                onDismiss = { showTransferSheet = false }
            )
        }

        detailTxn?.let { txn ->
            TxnDetailSheet(
                txn = txn,
                currencySymbol = ledgerData.settings.currency,
                onEdit = {
                    detailTxn = null
                    txnFormState = txn.type to txn
                },
                onDelete = {
                    viewModel.deleteTransaction(
                        familyCode = familyCode,
                        txn = txn,
                        allTxns = ledgerData.transactions,
                        onSuccess = { detailTxn = null }
                    )
                },
                onDismiss = { detailTxn = null }
            )
        }

        detailMember?.let { member ->
            MemberDetailSheet(
                member = member,
                transactions = ledgerData.transactions,
                currencySymbol = ledgerData.settings.currency,
                onOpenTxnDetail = { txn ->
                    detailMember = null
                    detailTxn = txn
                },
                onDismiss = { detailMember = null }
            )
        }

        editMemberState?.let { (_, existing) ->
            MemberEditSheet(
                existingMember = existing,
                transactions = ledgerData.transactions,
                isBusy = isBusy,
                onSave = { newName, avatarData, avatarChanged ->
                    viewModel.saveMember(
                        familyCode = familyCode,
                        existingMember = existing,
                        newName = newName,
                        newAvatarData = avatarData,
                        avatarChanged = avatarChanged,
                        allMembers = ledgerData.members,
                        allTxns = ledgerData.transactions,
                        onSuccess = { editMemberState = null }
                    )
                },
                onDelete = {
                    if (existing != null) {
                        viewModel.deleteMember(
                            familyCode = familyCode,
                            member = existing,
                            onSuccess = { editMemberState = null }
                        )
                    }
                },
                onValidationError = viewModel::emitToast,
                onDismiss = { editMemberState = null }
            )
        }

        if (showExportPicker) {
            ExportPickerSheet(
                members = ledgerData.members,
                onExport = { memberFilter ->
                    showExportPicker = false
                    val scopeTxns = if (!memberFilter.isNullOrBlank()) {
                        ledgerData.transactions.filter { it.member == memberFilter }
                    } else {
                        ledgerData.transactions
                    }
                    if (scopeTxns.isEmpty()) {
                        viewModel.emitToast(
                            if (!memberFilter.isNullOrBlank()) "No transactions yet for $memberFilter"
                            else "No transactions to export yet"
                        )
                    } else {
                        val bytes = ExportHelper.writeExcelBytes(scopeTxns)
                        val label = memberFilter?.replace(Regex("\\s+"), "_") ?: "all_members"
                        ExportHelper.shareExportFile(
                            context = context,
                            filename = "ghar_khata_${label}_${todayIso()}.xlsx",
                            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            bytes = bytes
                        )
                        viewModel.emitToast("Excel file ready")
                    }
                },
                onDismiss = { showExportPicker = false }
            )
        }

        if (showFamilySetup) {
            FamilySyncSetupSheet(
                isBusy = isBusy,
                onCreateCode = {
                    viewModel.createFamilyCode(
                        currency = ledgerData.settings.currency,
                        members = ledgerData.members,
                        txns = ledgerData.transactions,
                        onSuccess = { showFamilySetup = false }
                    )
                },
                onJoinCode = { raw ->
                    viewModel.joinFamilyCode(raw) {
                        showFamilySetup = false
                    }
                },
                onSkip = { showFamilySetup = false }
            )
        }

        if (showAbout) {
            AboutSheet(onDismiss = { showAbout = false })
        }

        if (showHelp) {
            HelpSheet(onDismiss = { showHelp = false })
        }
    }
}
