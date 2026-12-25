package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.PaymentRecord
import com.example.data.Registration
import com.example.data.SupportTicket
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.data.userReadableFirestoreMessage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedTournamentId = MutableStateFlow<String?>(null)
    val selectedTournamentId: StateFlow<String?> = _selectedTournamentId.asStateFlow()

    private fun <T> Flow<T>.asAdminUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Admin stream error ($label)", root)
                emit(UiState.Error(root.userReadableFirestoreMessage()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observeAllTournaments().asAdminUiState("tournaments")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observeAllPayments().asAdminUiState("payments")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeAllWithdrawals().asAdminUiState("withdrawals")

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllUsers().asAdminUiState("users")

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeAllTickets().asAdminUiState("tickets")

    val selectedRegistrationsState: StateFlow<UiState<List<Registration>>> =
        _selectedTournamentId
            .flatMapLatest { id ->
                if (id.isNullOrBlank()) flowOf(emptyList())
                else repository.observeRegistrationsForTournament(id)
            }
            .asAdminUiState("selectedRegistrations")

    fun selectTournamentForResults(id: String?) {
        _selectedTournamentId.value = id
    }

    fun clearMessage() {
        _message.value = null
    }

    fun saveTournament(
        existingId: String?,
        existingCreatedAt: Timestamp?,
        existingRegisteredCount: Long,
        title: String,
        titleHi: String,
        mode: String,
        matchType: String,
        entryType: String,
        entryFee: Double,
        prizePool: Double,
        perKillPrize: Double,
        positionPointsNote: String,
        totalSlots: Long,
        scheduledAtMillis: Long,
        mapName: String,
        rules: String,
        rulesHi: String,
        status: String,
        onDone: () -> Unit = {}
    ) = runAdminAction("Tournament saved.", onDone) {
        repository.createOrUpdateTournament(
            existingId, existingCreatedAt, existingRegisteredCount,
            title, titleHi, mode, matchType, entryType, entryFee,
            prizePool, perKillPrize, positionPointsNote, totalSlots,
            scheduledAtMillis, mapName, rules, rulesHi, status
        ).map { }
    }

    fun updateStatus(tournamentId: String, status: String) =
        runAdminAction("Status updated to $status.") {
            repository.updateTournamentStatus(tournamentId, status)
        }

    fun deleteTournament(tournamentId: String) =
        runAdminAction("Tournament deleted.") {
            repository.deleteTournament(tournamentId)
        }

    fun saveRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        revealed: Boolean,
        onDone: () -> Unit = {}
    ) = runAdminAction(if (revealed) "Room credentials revealed!" else "Room credentials saved.", onDone) {
        repository.saveMatchRoom(tournamentId, roomId, roomPassword, note, revealed)
    }

    fun approvePayment(payment: PaymentRecord, note: String) =
        runAdminAction("Payment verified & wallet credited!") {
            repository.verifyPaymentAndCreditWallet(payment, note)
        }

    fun rejectPayment(paymentId: String, note: String) =
        runAdminAction("Payment rejected.") {
            repository.rejectPayment(paymentId, note)
        }

    fun approveWithdrawal(w: WithdrawalRequest, utr: String, note: String) =
        runAdminAction("Withdrawal marked as paid.") {
            repository.approveWithdrawal(w, utr, note)
        }

    fun rejectWithdrawal(w: WithdrawalRequest, note: String) =
        runAdminAction("Withdrawal rejected & refunded to player wallet.") {
            repository.rejectWithdrawalAndRefund(w, note)
        }

    fun publishResult(
        tournament: Tournament,
        registration: Registration,
        kills: Long,
        position: Long,
        killPoints: Long,
        positionPoints: Long,
        prizeWon: Double,
        onDone: () -> Unit = {}
    ) = runAdminAction("Result published & leaderboard updated!", onDone) {
        repository.publishPlayerResult(
            tournament, registration, kills, position, killPoints, positionPoints, prizeWon
        )
    }

    fun setPlayerBanned(userId: String, banned: Boolean) =
        runAdminAction(if (banned) "Player suspended." else "Player restored.") {
            repository.togglePlayerBan(userId, banned)
        }

    fun broadcast(title: String, titleHi: String, message: String, messageHi: String, category: String, onDone: () -> Unit = {}) =
        runAdminAction("Announcement broadcasted!", onDone) {
            repository.broadcastNotification(title, titleHi, message, messageHi, category)
        }

    fun replyTicket(ticketId: String, status: String, reply: String, onDone: () -> Unit = {}) =
        runAdminAction("Ticket updated.", onDone) {
            repository.replySupportTicket(ticketId, status, reply)
        }

    fun savePaymentConfig(
        upiVpa: String,
        merchantName: String,
        minDeposit: Double,
        minWithdrawal: Double,
        supportEmail: String
    ) = runAdminAction("Payment settings saved.") {
        repository.savePaymentConfig(upiVpa, merchantName, minDeposit, minWithdrawal, supportEmail)
    }

    private fun runAdminAction(
        successMsg: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess {
                    _message.value = successMsg
                    onDone()
                }
                .onFailure { err ->
                    _message.value = err.userReadableFirestoreMessage()
                }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
