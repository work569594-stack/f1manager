package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupPayload
import com.example.data.model.DashboardPeriod
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.UserSettings
import com.example.data.model.todayIso
import com.example.data.repository.GharKhataRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LedgerData(
    val settings: UserSettings = UserSettings(),
    val members: List<LedgerMember> = emptyList(),
    val transactions: List<LedgerTransaction> = emptyList()
)

data class TxnFilterState(
    val searchQuery: String = "",
    val member: String = "",
    val type: String = "",
    val category: String = "",
    val mode: String = "",
    val month: String = "",
    val year: String = ""
)

data class DashboardFilterState(
    val member: String = "",
    val period: DashboardPeriod = DashboardPeriod.MONTHLY,
    val customFrom: String = todayIso(),
    val customTo: String = todayIso()
)

@OptIn(ExperimentalCoroutinesApi::class)
class GharKhataViewModel(
    private val repository: GharKhataRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _txnFilters = MutableStateFlow(TxnFilterState())
    val txnFilters: StateFlow<TxnFilterState> = _txnFilters.asStateFlow()

    private val _dashFilters = MutableStateFlow(DashboardFilterState())
    val dashFilters: StateFlow<DashboardFilterState> = _dashFilters.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _promptFamilySetupOnStart = MutableStateFlow(false)
    val promptFamilySetupOnStart: StateFlow<Boolean> = _promptFamilySetupOnStart.asStateFlow()

    private val _hasPlayedDashCelebration = MutableStateFlow(false)
    val hasPlayedDashCelebration: StateFlow<Boolean> = _hasPlayedDashCelebration.asStateFlow()

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return fsErr ?: error
    }

    val settingsFlow: StateFlow<UserSettings> = repository.observeSettings(currentUserId)
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing settings", root)
            emit(UserSettings(id = "prefs", userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings(id = "prefs", userId = currentUserId)
        )

    val ledgerState: StateFlow<UiState<LedgerData>> = settingsFlow
        .map { it.familyCode?.takeIf { c -> c.isNotBlank() } }
        .distinctUntilChanged()
        .flatMapLatest { familyCode ->
            combine(
                repository.observeMembers(currentUserId, familyCode),
                repository.observeTransactions(currentUserId, familyCode),
                settingsFlow
            ) { members, txns, settings ->
                UiState.Success(
                    LedgerData(
                        settings = settings,
                        members = members.filter { it.active }.sortedBy { it.id },
                        transactions = txns
                    )
                ) as UiState<LedgerData>
            }.catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing ledger data", root)
                emit(UiState.Error(root.message ?: "Failed to load household ledger"))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureInitialUserSetup(currentUserId)
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Failed to initialize account")
                }
        }
    }

    fun dismissFamilySetupPrompt() {
        _promptFamilySetupOnStart.value = false
    }

    fun markDashboardCelebrated() {
        _hasPlayedDashCelebration.value = true
    }

    fun updateTxnFilters(transform: (TxnFilterState) -> TxnFilterState) {
        _txnFilters.value = transform(_txnFilters.value)
    }

    fun updateDashFilters(transform: (DashboardFilterState) -> DashboardFilterState) {
        _dashFilters.value = transform(_dashFilters.value)
    }

    fun emitToast(msg: String) {
        _toastMessages.tryEmit(msg)
    }

    fun toggleDarkMode(currentDark: Boolean) {
        viewModelScope.launch {
            repository.updateDarkMode(!currentDark)
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to update theme") }
        }
    }

    fun setCurrency(currency: String, familyCode: String?) {
        viewModelScope.launch {
            repository.updateCurrency(currency, familyCode)
                .onFailure { _toastMessages.tryEmit(it.localizedMessage ?: "Failed to update currency") }
        }
    }

    fun saveTransaction(
        familyCode: String?,
        existingId: String?,
        existingTxns: List<LedgerTransaction>,
        date: String,
        time: String,
        member: String,
        type: String,
        category: String,
        mode: String,
        amount: Double,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveTransaction(
                familyCode = familyCode,
                existingId = existingId,
                existingTxns = existingTxns,
                date = date,
                time = time,
                member = member,
                type = type,
                category = category,
                mode = mode,
                amount = amount,
                notes = notes
            ).onSuccess { savedId ->
                val msg = if (existingId != null) {
                    "Transaction Updated Successfully"
                } else {
                    "Transaction Saved Successfully — $savedId"
                }
                _toastMessages.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Could not save transaction")
            }
            _isBusy.value = false
        }
    }

    fun saveTransfer(
        familyCode: String?,
        existingTxns: List<LedgerTransaction>,
        date: String,
        time: String,
        fromMember: String,
        toMember: String,
        category: String,
        amount: Double,
        reason: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveTransfer(
                familyCode = familyCode,
                existingTxns = existingTxns,
                date = date,
                time = time,
                fromMember = fromMember,
                toMember = toMember,
                category = category,
                amount = amount,
                reason = reason
            ).onSuccess { trfId ->
                _toastMessages.tryEmit("Transfer completed — $trfId")
                onSuccess()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Transfer failed")
            }
            _isBusy.value = false
        }
    }

    fun deleteTransaction(
        familyCode: String?,
        txn: LedgerTransaction,
        allTxns: List<LedgerTransaction>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteTransaction(familyCode, txn, allTxns)
                .onSuccess {
                    _toastMessages.tryEmit("Transaction deleted")
                    onSuccess()
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Delete failed")
                }
            _isBusy.value = false
        }
    }

    fun saveMember(
        familyCode: String?,
        existingMember: LedgerMember?,
        newName: String,
        newAvatarData: String?,
        avatarChanged: Boolean,
        allMembers: List<LedgerMember>,
        allTxns: List<LedgerTransaction>,
        onSuccess: (LedgerMember) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveMember(
                familyCode = familyCode,
                existingMember = existingMember,
                newName = newName,
                newAvatarData = newAvatarData,
                avatarChanged = avatarChanged,
                allMembers = allMembers,
                allTxns = allTxns
            ).onSuccess { saved ->
                _toastMessages.tryEmit(if (existingMember == null) "Member added: ${saved.name}" else "Saved")
                onSuccess(saved)
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Could not save member")
            }
            _isBusy.value = false
        }
    }

    fun deleteMember(
        familyCode: String?,
        member: LedgerMember,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteMember(familyCode, member)
                .onSuccess {
                    _toastMessages.tryEmit("Member removed")
                    onSuccess()
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Failed to remove member")
                }
            _isBusy.value = false
        }
    }

    fun createFamilyCode(
        currency: String,
        members: List<LedgerMember>,
        txns: List<LedgerTransaction>,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createFamilyCode(currency, members, txns)
                .onSuccess { code ->
                    _toastMessages.tryEmit("Family created! Code: $code")
                    onSuccess(code)
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Could not create family code")
                }
            _isBusy.value = false
        }
    }

    fun joinFamilyCode(rawCode: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinFamilyCode(rawCode)
                .onSuccess { code ->
                    _toastMessages.tryEmit("Joined family: $code")
                    onSuccess(code)
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Could not join family")
                }
            _isBusy.value = false
        }
    }

    fun leaveFamilySync(currentCode: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.leaveFamilySync(currentCode)
                .onSuccess {
                    _toastMessages.tryEmit("Sync turned off for this device")
                }
                .onFailure { err ->
                    _toastMessages.tryEmit(err.localizedMessage ?: "Could not turn off sync")
                }
            _isBusy.value = false
        }
    }

    fun restoreBackup(familyCode: String?, payload: BackupPayload) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.restoreBackup(
                familyCode = familyCode,
                members = payload.members,
                transactions = payload.transactions,
                currency = payload.currency,
                darkMode = payload.darkMode
            ).onSuccess {
                _toastMessages.tryEmit("Data restored successfully")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Restore failed")
            }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "GharKhataVM"
    }
}
