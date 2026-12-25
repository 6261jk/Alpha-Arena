package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AlphaRepository(
    private val db: FirebaseFirestore
) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isEmailBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        if (isEmailBootstrappedAdmin()) return true
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    suspend fun ensureUserAndWalletInitialized(
        userId: String,
        email: String,
        displayName: String,
        language: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch." }

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            val safeName = displayName.trim().ifBlank { "Player" }.take(32)
            userRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email.take(200),
                    "username" to safeName.padEnd(2, '_'),
                    "freeFireUid" to "",
                    "mobileNumber" to "",
                    "avatarId" to 0,
                    "language" to if (language == "hi") "hi" else "en",
                    "banned" to false,
                    "matchesPlayed" to 0L,
                    "totalKills" to 0L,
                    "totalWins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val walletRef = db.collection("wallets").document(uid)
        val walletSnap = walletRef.get().await()
        if (!walletSnap.exists()) {
            walletRef.set(
                mapOf(
                    "userId" to uid,
                    "balance" to 0.0,
                    "totalDeposited" to 0.0,
                    "totalWon" to 0.0,
                    "totalWithdrawn" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    fun observeWallet(userId: String): Flow<Wallet?> =
        db.collection("wallets").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.GET, "wallets/$userId", userId)
                throw error
            }

    fun observePublicTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<Tournament> {
                            when (it.statusEnum) {
                                TournamentStatus.LIVE -> 0
                                TournamentStatus.UPCOMING -> 1
                                TournamentStatus.COMPLETED -> 2
                                TournamentStatus.CANCELLED -> 3
                            }
                        }.thenBy { it.scheduledAtMillis }
                    )
            }

    fun observeMyRegistrations(userId: String): Flow<List<Registration>> =
        db.collection("registrations")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyPayments(userId: String): Flow<List<PaymentRecord>> =
        db.collection("payments")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("wallet_transactions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observePublicResults(): Flow<List<MatchResult>> =
        db.collection("results")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(MatchResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboards")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<LeaderboardEntry> { it.totalPoints }
                            .thenByDescending { it.totalKills }
                            .thenByDescending { it.totalEarnings }
                    )
            }

    fun observeNotifications(): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observePaymentConfig(): Flow<AppConfig?> =
        db.collection("app_config")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { it.id == "payment" }
                    ?: snap.toObjects(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
            }

    suspend fun fetchMatchRoom(tournamentId: String): Result<MatchRoom?> = try {
        requireUserId()
        val snap = db.collection("match_rooms").document(tournamentId).get().await()
        if (!snap.exists()) {
            Result.success(null)
        } else {
            Result.success(
                snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            // Expected when player is not confirmed yet or room is not revealed
            Result.success(null)
        } else {
            handleFirestoreError(e, OperationType.GET, "match_rooms/$tournamentId")
            Result.failure(e)
        }
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "match_rooms/$tournamentId")
        Result.failure(e)
    }

    suspend fun updateProfile(
        username: String,
        freeFireUid: String,
        mobileNumber: String,
        avatarId: Int,
        language: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = username.trim()
        require(cleanName.length in 2..40) { "Username must be 2 to 40 characters." }
        require(freeFireUid.trim().length <= 20) { "Free Fire UID must be under 20 characters." }
        require(mobileNumber.trim().length <= 20) { "Mobile number is too long." }

        db.collection("users").document(uid).update(
            mapOf(
                "username" to cleanName,
                "freeFireUid" to freeFireUid.trim(),
                "mobileNumber" to mobileNumber.trim(),
                "avatarId" to avatarId.coerceIn(0, 20),
                "language" to if (language == "hi") "hi" else "en",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun updateLanguageOnly(language: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).update(
            mapOf(
                "language" to if (language == "hi") "hi" else "en",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun joinFreeTournament(
        tournament: Tournament,
        playerName: String,
        freeFireUid: String,
        squadName: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(tournament.entryFee == 0.0) { "Use paid entry flow for paid tournaments." }
        require(tournament.statusEnum == TournamentStatus.UPCOMING) { "Tournament is not open for registration." }
        require(freeFireUid.isNotBlank()) { "Please add your Free Fire UID before joining." }
        require(playerName.isNotBlank()) { "Please add your username before joining." }

        val regId = "${tournament.id}_$uid"
        val regRef = db.collection("registrations").document(regId)
        val tournRef = db.collection("tournaments").document(tournament.id)

        db.runTransaction { tx ->
            val existingReg = tx.get(regRef)
            if (existingReg.exists()) {
                throw IllegalStateException("You have already joined this tournament.")
            }
            val liveTourn = tx.get(tournRef)
            val currentCount = liveTourn.getLong("registeredCount") ?: 0L
            val totalSlots = liveTourn.getLong("totalSlots") ?: 0L
            val status = liveTourn.getString("status") ?: "UPCOMING"
            if (status != "UPCOMING") {
                throw IllegalStateException("Registration is closed for this match.")
            }
            if (currentCount >= totalSlots) {
                throw IllegalStateException("All slots are already full.")
            }

            tx.set(
                regRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(100),
                    "userId" to uid,
                    "playerName" to playerName.trim().take(50),
                    "freeFireUid" to freeFireUid.trim().take(20),
                    "squadName" to squadName.trim().take(50),
                    "paymentMethod" to "FREE",
                    "entryFeePaid" to 0.0,
                    "status" to "CONFIRMED",
                    "kills" to 0L,
                    "position" to 0L,
                    "points" to 0L,
                    "prizeWon" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                tournRef,
                mapOf(
                    "registeredCount" to currentCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "registrations/${tournament.id}")
        Result.failure(e)
    }

    suspend fun joinPaidTournamentWithWallet(
        tournament: Tournament,
        playerName: String,
        freeFireUid: String,
        squadName: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(tournament.entryFee > 0.0) { "This tournament is free." }
        require(freeFireUid.isNotBlank()) { "Please add your Free Fire UID before joining." }
        require(playerName.isNotBlank()) { "Please add your username before joining." }

        val regId = "${tournament.id}_$uid"
        val regRef = db.collection("registrations").document(regId)
        val tournRef = db.collection("tournaments").document(tournament.id)
        val walletRef = db.collection("wallets").document(uid)
        val txRef = db.collection("wallet_transactions").document()

        db.runTransaction { tx ->
            if (tx.get(regRef).exists()) {
                throw IllegalStateException("You have already joined this tournament.")
            }
            val liveTourn = tx.get(tournRef)
            val currentCount = liveTourn.getLong("registeredCount") ?: 0L
            val totalSlots = liveTourn.getLong("totalSlots") ?: 0L
            val entryFee = liveTourn.getDouble("entryFee") ?: 0.0
            val status = liveTourn.getString("status") ?: "UPCOMING"
            if (status != "UPCOMING") {
                throw IllegalStateException("Registration is closed for this match.")
            }
            if (currentCount >= totalSlots) {
                throw IllegalStateException("All slots are already full.")
            }

            val walletSnap = tx.get(walletRef)
            val currentBalance = walletSnap.getDouble("balance") ?: 0.0
            if (currentBalance < entryFee) {
                throw IllegalStateException("Insufficient verified wallet balance. Add money via UPI first.")
            }

            tx.update(
                walletRef,
                mapOf(
                    "balance" to (currentBalance - entryFee),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                regRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(100),
                    "userId" to uid,
                    "playerName" to playerName.trim().take(50),
                    "freeFireUid" to freeFireUid.trim().take(20),
                    "squadName" to squadName.trim().take(50),
                    "paymentMethod" to "WALLET",
                    "entryFeePaid" to entryFee,
                    "status" to "CONFIRMED",
                    "kills" to 0L,
                    "position" to 0L,
                    "points" to 0L,
                    "prizeWon" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "ENTRY_FEE",
                    "direction" to "DEBIT",
                    "amount" to entryFee,
                    "description" to "Entry fee: ${tournament.title}".take(240),
                    "referenceId" to tournament.id,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                tournRef,
                mapOf(
                    "registeredCount" to currentCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "registrations/${tournament.id}")
        Result.failure(e)
    }

    suspend fun submitDepositProof(
        playerName: String,
        amount: Double,
        utrNumber: String,
        upiId: String,
        paymentMethod: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanUtr = utrNumber.trim()
        require(amount > 0.0 && amount <= 500000.0) { "Enter a valid deposit amount." }
        require(cleanUtr.length in 6..64) { "Enter a valid UPI UTR / transaction reference (6-64 chars)." }

        val method = if (paymentMethod in listOf("UPI", "QR", "GATEWAY")) paymentMethod else "UPI"
        db.collection("payments").document().set(
            mapOf(
                "userId" to uid,
                "playerName" to playerName.trim().ifBlank { "Player" }.take(60),
                "type" to "DEPOSIT",
                "amount" to amount,
                "utrNumber" to cleanUtr,
                "paymentMethod" to method,
                "upiId" to upiId.trim().take(120),
                "status" to "PENDING_VERIFICATION",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "payments")
        Result.failure(e)
    }

    suspend fun requestWithdrawal(
        playerName: String,
        amount: Double,
        upiId: String,
        accountName: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanUpi = upiId.trim()
        val cleanAcc = accountName.trim()
        require(amount >= 10.0) { "Minimum withdrawal is ₹10." }
        require(cleanUpi.length >= 3 && cleanUpi.contains("@")) { "Enter a valid UPI ID (e.g. name@upi)." }
        require(cleanAcc.length >= 2) { "Enter account holder name." }

        val walletRef = db.collection("wallets").document(uid)
        val withdrawalRef = db.collection("withdrawals").document()
        val txRef = db.collection("wallet_transactions").document()

        db.runTransaction { tx ->
            val walletSnap = tx.get(walletRef)
            val balance = walletSnap.getDouble("balance") ?: 0.0
            if (balance < amount) {
                throw IllegalStateException("Insufficient verified wallet balance.")
            }
            tx.update(
                walletRef,
                mapOf(
                    "balance" to (balance - amount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                withdrawalRef,
                mapOf(
                    "userId" to uid,
                    "playerName" to playerName.trim().ifBlank { "Player" }.take(60),
                    "amount" to amount,
                    "upiId" to cleanUpi.take(120),
                    "accountName" to cleanAcc.take(80),
                    "status" to "PENDING",
                    "utrNumber" to "",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "WITHDRAWAL_REQUEST",
                    "direction" to "DEBIT",
                    "amount" to amount,
                    "description" to "Withdrawal hold → $cleanUpi".take(240),
                    "referenceId" to withdrawalRef.id,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "withdrawals")
        Result.failure(e)
    }

    suspend fun createSupportTicket(
        playerName: String,
        category: String,
        subject: String,
        message: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanSubject = subject.trim()
        val cleanMsg = message.trim()
        require(cleanSubject.length in 3..120) { "Subject must be 3 to 120 characters." }
        require(cleanMsg.length in 5..1500) { "Message must be 5 to 1500 characters." }
        val safeCat = if (category in listOf("PAYMENT", "MATCH_ISSUE", "WITHDRAWAL", "ACCOUNT", "REPORT_HACKER")) {
            category
        } else "PAYMENT"

        db.collection("support_tickets").document().set(
            mapOf(
                "userId" to uid,
                "playerName" to playerName.trim().ifBlank { "Player" }.take(60),
                "category" to safeCat,
                "subject" to cleanSubject,
                "message" to cleanMsg,
                "status" to "OPEN",
                "adminReply" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets")
        Result.failure(e)
    }

    private fun logIfFirestoreError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(fsError, op, path)
        }
    }
}
