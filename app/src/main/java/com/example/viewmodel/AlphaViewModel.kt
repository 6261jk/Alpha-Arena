package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlphaRepository
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.LeaderboardEntry
import com.example.data.MatchResult
import com.example.data.MatchRoom
import com.example.data.PaymentRecord
import com.example.data.Registration
import com.example.data.SupportTicket
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.data.userReadableFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlphaViewModel(
    private val repository: AlphaRepository,
    val currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    initialLanguage: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _roomCache = MutableStateFlow<Map<String, MatchRoom?>>(emptyMap())
    val roomCache: StateFlow<Map<String, MatchRoom?>> = _roomCache.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserAndWalletInitialized(
                userId = currentUserId,
                email = userEmail,
                displayName = userDisplayName,
                language = initialLanguage
            )
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Stream error ($label)", root)
                emit(UiState.Error(root.userReadableFirestoreMessage()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).asUiState("profile")

    val walletState: StateFlow<UiState<Wallet?>> =
        repository.observeWallet(currentUserId).asUiState("wallet")

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observePublicTournaments().asUiState("tournaments")

    val registrationsState: StateFlow<UiState<List<Registration>>> =
        repository.observeMyRegistrations(currentUserId).asUiState("registrations")

    val paymentsState: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observeMyPayments(currentUserId).asUiState("payments")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeMyTransactions(currentUserId).asUiState("transactions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId).asUiState("withdrawals")

    val resultsState: StateFlow<UiState<List<MatchResult>>> =
        repository.observePublicResults().asUiState("results")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().asUiState("leaderboard")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications().asUiState("notifications")

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMyTickets(currentUserId).asUiState("tickets")

    val paymentConfigState: StateFlow<UiState<AppConfig?>> =
        repository.observePaymentConfig().asUiState("paymentConfig")

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun loadMatchRoom(tournamentId: String) {
        viewModelScope.launch {
            repository.fetchMatchRoom(tournamentId)
                .onSuccess { room ->
                    _roomCache.value = _roomCache.value + (tournamentId to room)
                }
        }
    }

    fun saveProfile(
        username: String,
        freeFireUid: String,
        mobileNumber: String,
        avatarId: Int,
        language: String
    ) = runAction("Profile saved successfully!") {
        repository.updateProfile(username, freeFireUid, mobileNumber, avatarId, language)
    }

    fun syncLanguageToProfile(language: String) {
        viewModelScope.launch {
            repository.updateLanguageOnly(language)
        }
    }

    fun joinFree(tournament: Tournament, squadName: String, onDone: () -> Unit = {}) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.username.orEmpty()
        val ffUid = profile?.freeFireUid.orEmpty()
        runAction("Slot confirmed! Good luck in the arena.", onDone) {
            repository.joinFreeTournament(tournament, name, ffUid, squadName)
        }
    }

    fun joinPaidWithWallet(tournament: Tournament, squadName: String, onDone: () -> Unit = {}) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.username.orEmpty()
        val ffUid = profile?.freeFireUid.orEmpty()
        runAction("Paid slot confirmed from verified wallet!", onDone) {
            repository.joinPaidTournamentWithWallet(tournament, name, ffUid, squadName)
        }
    }

    fun submitDeposit(
        amount: Double,
        utrNumber: String,
        upiId: String,
        paymentMethod: String,
        onDone: () -> Unit = {}
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.username.orEmpty()
        runAction("Payment submitted! Status: PENDING_VERIFICATION.", onDone) {
            repository.submitDepositProof(name, amount, utrNumber, upiId, paymentMethod)
        }
    }

    fun requestWithdrawal(
        amount: Double,
        upiId: String,
        accountName: String,
        onDone: () -> Unit = {}
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.username.orEmpty()
        runAction("Withdrawal request submitted for admin approval.", onDone) {
            repository.requestWithdrawal(name, amount, upiId, accountName)
        }
    }

    fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
        onDone: () -> Unit = {}
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val name = profile?.username.orEmpty()
        runAction("Support ticket submitted. Admin will reply shortly.", onDone) {
            repository.createSupportTicket(name, category, subject, message)
        }
    }

    private fun runAction(
        successMsg: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess {
                    _actionMessage.value = successMsg
                    onDone()
                }
                .onFailure { err ->
                    _actionMessage.value = err.userReadableFirestoreMessage()
                }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "AlphaVM"
    }
}
