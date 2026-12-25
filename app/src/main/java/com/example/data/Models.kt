package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "junedkhan62619@gmail.com"

enum class TournamentMode(val label: String) {
    SOLO("SOLO"),
    DUO("DUO"),
    SQUAD("SQUAD");

    companion object {
        fun safeValueOf(raw: String?): TournamentMode =
            entries.firstOrNull { it.name == raw } ?: SQUAD
    }
}

enum class MatchType(val label: String) {
    BATTLE_ROYALE("BR"),
    CLASH_SQUAD("CS");

    companion object {
        fun safeValueOf(raw: String?): MatchType =
            entries.firstOrNull { it.name == raw } ?: BATTLE_ROYALE
    }
}

enum class EntryType {
    FREE, PAID;

    companion object {
        fun safeValueOf(raw: String?): EntryType =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class TournamentStatus {
    UPCOMING, LIVE, COMPLETED, CANCELLED;

    companion object {
        fun safeValueOf(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val freeFireUid: String = "",
    val mobileNumber: String = "",
    val avatarId: Int = 0,
    val language: String = "en",
    val banned: Boolean = false,
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balance: Double = 0.0,
    val totalDeposited: Double = 0.0,
    val totalWon: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleHi: String = "",
    val mode: String = "SQUAD",
    val matchType: String = "BATTLE_ROYALE",
    val entryType: String = "FREE",
    val entryFee: Double = 0.0,
    val prizePool: Double = 0.0,
    val perKillPrize: Double = 0.0,
    val positionPointsNote: String = "Booyah: 12 | #2: 9 | #3: 8 | #4: 7",
    val totalSlots: Long = 48L,
    val registeredCount: Long = 0L,
    val scheduledAtMillis: Long = 0L,
    val mapName: String = "Bermuda",
    val rules: String = "",
    val rulesHi: String = "",
    val status: String = "UPCOMING",
    val winnerName: String = "",
    val visibility: String = "PUBLIC",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val availableSlots: Long get() = (totalSlots - registeredCount).coerceAtLeast(0L)
    val modeEnum: TournamentMode get() = TournamentMode.safeValueOf(mode)
    val matchTypeEnum: MatchType get() = MatchType.safeValueOf(matchType)
    val entryTypeEnum: EntryType get() = EntryType.safeValueOf(entryType)
    val statusEnum: TournamentStatus get() = TournamentStatus.safeValueOf(status)
    fun localizedTitle(lang: String): String =
        if (lang == "hi" && titleHi.isNotBlank()) titleHi else title
    fun localizedRules(lang: String): String =
        if (lang == "hi" && rulesHi.isNotBlank()) rulesHi else rules
}

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val userId: String = "",
    val playerName: String = "",
    val freeFireUid: String = "",
    val squadName: String = "",
    val paymentMethod: String = "FREE",
    val entryFeePaid: Double = 0.0,
    val status: String = "CONFIRMED",
    val kills: Long = 0L,
    val position: Long = 0L,
    val points: Long = 0L,
    val prizeWon: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val note: String = "",
    val revealed: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val type: String = "DEPOSIT",
    val tournamentId: String = "",
    val amount: Double = 0.0,
    val utrNumber: String = "",
    val paymentMethod: String = "UPI",
    val upiId: String = "",
    val status: String = "PENDING_VERIFICATION",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "DEPOSIT",
    val direction: String = "CREDIT",
    val amount: Double = 0.0,
    val description: String = "",
    val referenceId: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val amount: Double = 0.0,
    val upiId: String = "",
    val accountName: String = "",
    val status: String = "PENDING",
    val utrNumber: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchResult(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val userId: String = "",
    val playerName: String = "",
    val freeFireUid: String = "",
    val kills: Long = 0L,
    val position: Long = 1L,
    val killPoints: Long = 0L,
    val positionPoints: Long = 0L,
    val totalPoints: Long = 0L,
    val prizeWon: Double = 0.0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val freeFireUid: String = "",
    val avatarId: Int = 0,
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    val totalPoints: Long = 0L,
    val totalEarnings: Double = 0.0,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleHi: String = "",
    val message: String = "",
    val messageHi: String = "",
    val category: String = "ANNOUNCEMENT",
    val visibility: String = "PUBLIC",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun localizedTitle(lang: String): String =
        if (lang == "hi" && titleHi.isNotBlank()) titleHi else title
    fun localizedMessage(lang: String): String =
        if (lang == "hi" && messageHi.isNotBlank()) messageHi else message
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val category: String = "PAYMENT",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val upiVpa: String = "",
    val merchantName: String = "ALPHA ARENA",
    val minDeposit: Double = 20.0,
    val minWithdrawal: Double = 50.0,
    val supportEmail: String = BOOTSTRAPPED_ADMIN_EMAIL,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
