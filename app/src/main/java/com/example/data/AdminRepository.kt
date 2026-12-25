package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore
) {
    private val auth get() = Firebase.auth

    private fun requireAdminUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Admin must be signed in.")

    fun observeAllTournaments(): Flow<List<Tournament>> =
        db.collection("tournaments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllPayments(): Flow<List<PaymentRecord>> =
        db.collection("payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<PaymentRecord> { if (it.status == "PENDING_VERIFICATION") 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<WithdrawalRequest> { if (it.status == "PENDING") 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllTickets(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<SupportTicket> { if (it.status == "OPEN") 0 else 1 }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }

    fun observeRegistrationsForTournament(tournamentId: String): Flow<List<Registration>> =
        db.collection("registrations")
            .whereEqualTo("tournamentId", tournamentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.points }
            }

    suspend fun createOrUpdateTournament(
        existingId: String?,
        existingCreatedAt: com.google.firebase.Timestamp?,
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
        status: String
    ): Result<String> = try {
        val adminUid = requireAdminUid()
        require(title.trim().length in 3..100) { "Title must be 3 to 100 characters." }
        require(totalSlots in 2..100) { "Slots must be between 2 and 100." }
        val safeEntryFee = if (entryType == "FREE") 0.0 else entryFee.coerceAtLeast(1.0)
        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("tournaments").document()
        } else {
            db.collection("tournaments").document(existingId)
        }

        val payload = hashMapOf<String, Any>(
            "title" to title.trim().take(100),
            "titleHi" to titleHi.trim().take(120),
            "mode" to mode,
            "matchType" to matchType,
            "entryType" to entryType,
            "entryFee" to safeEntryFee,
            "prizePool" to prizePool.coerceAtLeast(0.0),
            "perKillPrize" to perKillPrize.coerceAtLeast(0.0),
            "positionPointsNote" to positionPointsNote.trim().take(400),
            "totalSlots" to totalSlots,
            "registeredCount" to existingRegisteredCount.coerceAtMost(totalSlots),
            "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(1L),
            "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(60),
            "rules" to rules.trim().take(3000),
            "rulesHi" to rulesHi.trim().take(3000),
            "status" to status,
            "visibility" to "PUBLIC",
            "createdBy" to adminUid,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "tournaments")
        Result.failure(e)
    }

    suspend fun updateTournamentStatus(tournamentId: String, status: String): Result<Unit> = try {
        requireAdminUid()
        db.collection("tournaments").document(tournamentId).update(
            mapOf(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "tournaments/$tournamentId")
        Result.failure(e)
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> = try {
        requireAdminUid()
        db.collection("tournaments").document(tournamentId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "tournaments/$tournamentId")
        Result.failure(e)
    }

    suspend fun saveMatchRoom(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        note: String,
        revealed: Boolean
    ): Result<Unit> = try {
        val adminUid = requireAdminUid()
        db.collection("match_rooms").document(tournamentId).set(
            mapOf(
                "tournamentId" to tournamentId,
                "roomId" to roomId.trim().take(40),
                "roomPassword" to roomPassword.trim().take(40),
                "note" to note.trim().take(400),
                "revealed" to revealed,
                "updatedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "match_rooms/$tournamentId")
        Result.failure(e)
    }

    suspend fun verifyPaymentAndCreditWallet(
        payment: PaymentRecord,
        adminNote: String
    ): Result<Unit> = try {
        requireAdminUid()
        // Guard against duplicate UTR credits
        val existingVerified = db.collection("payments")
            .whereEqualTo("utrNumber", payment.utrNumber)
            .whereEqualTo("status", "VERIFIED")
            .get()
            .await()
        if (!existingVerified.isEmpty) {
            return Result.failure(IllegalStateException("Duplicate UTR! This UTR was already verified."))
        }

        val payRef = db.collection("payments").document(payment.id)
        val walletRef = db.collection("wallets").document(payment.userId)
        val txRef = db.collection("wallet_transactions").document()

        db.runTransaction { tx ->
            val livePay = tx.get(payRef)
            if (livePay.getString("status") != "PENDING_VERIFICATION") {
                throw IllegalStateException("Payment is no longer pending.")
            }
            val walletSnap = tx.get(walletRef)
            val currentBalance = walletSnap.getDouble("balance") ?: 0.0
            val currentDeposited = walletSnap.getDouble("totalDeposited") ?: 0.0

            tx.update(
                payRef,
                mapOf(
                    "status" to "VERIFIED",
                    "adminNote" to adminNote.trim().ifBlank { "Verified by admin" }.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (walletSnap.exists()) {
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to (currentBalance + payment.amount),
                        "totalDeposited" to (currentDeposited + payment.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    walletRef,
                    mapOf(
                        "userId" to payment.userId,
                        "balance" to payment.amount,
                        "totalDeposited" to payment.amount,
                        "totalWon" to 0.0,
                        "totalWithdrawn" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.set(
                txRef,
                mapOf(
                    "userId" to payment.userId,
                    "type" to "DEPOSIT",
                    "direction" to "CREDIT",
                    "amount" to payment.amount,
                    "description" to "Verified UPI deposit (UTR ${payment.utrNumber})".take(240),
                    "referenceId" to payment.id,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "payments/${payment.id}")
        Result.failure(e)
    }

    suspend fun rejectPayment(paymentId: String, adminNote: String): Result<Unit> = try {
        requireAdminUid()
        db.collection("payments").document(paymentId).update(
            mapOf(
                "status" to "REJECTED",
                "adminNote" to adminNote.trim().ifBlank { "UTR could not be matched" }.take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "payments/$paymentId")
        Result.failure(e)
    }

    suspend fun approveWithdrawal(
        withdrawal: WithdrawalRequest,
        payoutUtr: String,
        adminNote: String
    ): Result<Unit> = try {
        requireAdminUid()
        val wRef = db.collection("withdrawals").document(withdrawal.id)
        val walletRef = db.collection("wallets").document(withdrawal.userId)
        db.runTransaction { tx ->
            val live = tx.get(wRef)
            if (live.getString("status") != "PENDING") {
                throw IllegalStateException("Withdrawal already processed.")
            }
            val walletSnap = tx.get(walletRef)
            val totalWithdrawn = walletSnap.getDouble("totalWithdrawn") ?: 0.0
            tx.update(
                wRef,
                mapOf(
                    "status" to "APPROVED",
                    "utrNumber" to payoutUtr.trim().take(64),
                    "adminNote" to adminNote.trim().ifBlank { "Paid via UPI" }.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (walletSnap.exists()) {
                tx.update(
                    walletRef,
                    mapOf(
                        "totalWithdrawn" to (totalWithdrawn + withdrawal.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "withdrawals/${withdrawal.id}")
        Result.failure(e)
    }

    suspend fun rejectWithdrawalAndRefund(
        withdrawal: WithdrawalRequest,
        adminNote: String
    ): Result<Unit> = try {
        requireAdminUid()
        val wRef = db.collection("withdrawals").document(withdrawal.id)
        val walletRef = db.collection("wallets").document(withdrawal.userId)
        val txRef = db.collection("wallet_transactions").document()
        db.runTransaction { tx ->
            val live = tx.get(wRef)
            if (live.getString("status") != "PENDING") {
                throw IllegalStateException("Withdrawal already processed.")
            }
            val walletSnap = tx.get(walletRef)
            val currentBal = walletSnap.getDouble("balance") ?: 0.0
            tx.update(
                wRef,
                mapOf(
                    "status" to "REJECTED",
                    "adminNote" to adminNote.trim().ifBlank { "Rejected & refunded to wallet" }.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (walletSnap.exists()) {
                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to (currentBal + withdrawal.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.set(
                txRef,
                mapOf(
                    "userId" to withdrawal.userId,
                    "type" to "WITHDRAWAL_REFUND",
                    "direction" to "CREDIT",
                    "amount" to withdrawal.amount,
                    "description" to "Refund: withdrawal rejected".take(240),
                    "referenceId" to withdrawal.id,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "withdrawals/${withdrawal.id}")
        Result.failure(e)
    }

    suspend fun publishPlayerResult(
        tournament: Tournament,
        registration: Registration,
        kills: Long,
        position: Long,
        killPoints: Long,
        positionPoints: Long,
        prizeWon: Double
    ): Result<Unit> = try {
        requireAdminUid()
        val totalPoints = killPoints + positionPoints
        val resRef = db.collection("results").document("${tournament.id}_${registration.userId}")
        val regRef = db.collection("registrations").document(registration.id)
        val lbRef = db.collection("leaderboards").document(registration.userId)
        val userRef = db.collection("users").document(registration.userId)
        val walletRef = db.collection("wallets").document(registration.userId)
        val txRef = db.collection("wallet_transactions").document()
        val tournRef = db.collection("tournaments").document(tournament.id)

        db.runTransaction { tx ->
            val prevLb = tx.get(lbRef)
            val prevUser = tx.get(userRef)
            val prevWallet = tx.get(walletRef)
            val isWin = position == 1L

            tx.set(
                resRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(100),
                    "userId" to registration.userId,
                    "playerName" to registration.playerName.take(60),
                    "freeFireUid" to registration.freeFireUid.take(20),
                    "kills" to kills.coerceAtLeast(0L),
                    "position" to position.coerceIn(1L, 100L),
                    "killPoints" to killPoints.coerceAtLeast(0L),
                    "positionPoints" to positionPoints.coerceAtLeast(0L),
                    "totalPoints" to totalPoints.coerceAtLeast(0L),
                    "prizeWon" to prizeWon.coerceAtLeast(0.0),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                regRef,
                mapOf(
                    "kills" to kills.coerceAtLeast(0L),
                    "position" to position.coerceIn(1L, 100L),
                    "points" to totalPoints.coerceAtLeast(0L),
                    "prizeWon" to prizeWon.coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val newMatches = (prevLb.getLong("matchesPlayed") ?: 0L) + 1L
            val newKills = (prevLb.getLong("totalKills") ?: 0L) + kills
            val newWins = (prevLb.getLong("totalWins") ?: 0L) + if (isWin) 1L else 0L
            val newPts = (prevLb.getLong("totalPoints") ?: 0L) + totalPoints
            val newEarnings = (prevLb.getDouble("totalEarnings") ?: 0.0) + prizeWon
            val avatarId = (prevUser.getLong("avatarId") ?: 0L).toInt()

            tx.set(
                lbRef,
                mapOf(
                    "userId" to registration.userId,
                    "playerName" to registration.playerName.take(60),
                    "freeFireUid" to registration.freeFireUid.take(20),
                    "avatarId" to avatarId,
                    "matchesPlayed" to newMatches,
                    "totalKills" to newKills,
                    "totalWins" to newWins,
                    "totalPoints" to newPts,
                    "totalEarnings" to newEarnings,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (prevUser.exists()) {
                tx.update(
                    userRef,
                    mapOf(
                        "matchesPlayed" to ((prevUser.getLong("matchesPlayed") ?: 0L) + 1L),
                        "totalKills" to ((prevUser.getLong("totalKills") ?: 0L) + kills),
                        "totalWins" to ((prevUser.getLong("totalWins") ?: 0L) + if (isWin) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (prizeWon > 0.0) {
                val curBal = prevWallet.getDouble("balance") ?: 0.0
                val curWon = prevWallet.getDouble("totalWon") ?: 0.0
                if (prevWallet.exists()) {
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to (curBal + prizeWon),
                            "totalWon" to (curWon + prizeWon),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to registration.userId,
                        "type" to "PRIZE_CREDIT",
                        "direction" to "CREDIT",
                        "amount" to prizeWon,
                        "description" to "Prize: #${position} in ${tournament.title}".take(240),
                        "referenceId" to tournament.id,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (isWin) {
                tx.update(
                    tournRef,
                    mapOf(
                        "winnerName" to registration.playerName.take(100),
                        "status" to "COMPLETED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "results/${tournament.id}")
        Result.failure(e)
    }

    suspend fun togglePlayerBan(userId: String, banned: Boolean): Result<Unit> = try {
        requireAdminUid()
        db.collection("users").document(userId).update(
            mapOf(
                "banned" to banned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    suspend fun broadcastNotification(
        title: String,
        titleHi: String,
        message: String,
        messageHi: String,
        category: String
    ): Result<Unit> = try {
        val adminUid = requireAdminUid()
        require(title.trim().length in 2..120) { "Title must be 2 to 120 characters." }
        require(message.trim().length in 2..600) { "Message must be 2 to 600 characters." }
        db.collection("notifications").document().set(
            mapOf(
                "title" to title.trim().take(120),
                "titleHi" to titleHi.trim().take(140),
                "message" to message.trim().take(600),
                "messageHi" to messageHi.trim().take(700),
                "category" to category,
                "visibility" to "PUBLIC",
                "createdBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "notifications")
        Result.failure(e)
    }

    suspend fun replySupportTicket(
        ticketId: String,
        status: String,
        adminReply: String
    ): Result<Unit> = try {
        requireAdminUid()
        db.collection("support_tickets").document(ticketId).update(
            mapOf(
                "status" to status,
                "adminReply" to adminReply.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
        Result.failure(e)
    }

    suspend fun savePaymentConfig(
        upiVpa: String,
        merchantName: String,
        minDeposit: Double,
        minWithdrawal: Double,
        supportEmail: String
    ): Result<Unit> = try {
        requireAdminUid()
        db.collection("app_config").document("payment").set(
            mapOf(
                "upiVpa" to upiVpa.trim().take(120),
                "merchantName" to merchantName.trim().ifBlank { "ALPHA ARENA" }.take(80),
                "minDeposit" to minDeposit.coerceAtLeast(1.0),
                "minWithdrawal" to minWithdrawal.coerceAtLeast(10.0),
                "supportEmail" to supportEmail.trim().take(200),
                "visibility" to "PUBLIC",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_config/payment")
        Result.failure(e)
    }
}
