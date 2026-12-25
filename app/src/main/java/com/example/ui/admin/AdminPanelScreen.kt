package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.R
import com.example.data.AdminRepository
import com.example.data.AppConfig
import com.example.data.PaymentRecord
import com.example.data.SupportTicket
import com.example.data.Tournament
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.ArenaBackHeader
import com.example.ui.components.EmptyArenaState
import com.example.ui.components.StatMetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldCore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AdminViewModel
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AdminPanelScreen(
    currentUserId: String,
    isAdminVerified: Boolean,
    paymentConfig: AppConfig?,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        ArenaBackHeader(
            title = "ADMIN CONSOLE",
            onBack = onBack,
            trailing = { StatusPill("RESTRICTED", CrimsonBright) }
        )

        if (!isAdminVerified) {
            EmptyArenaState(
                icon = Icons.Default.Lock,
                title = "UNAUTHORIZED ACCESS BLOCKED",
                body = "Only verified ALPHA ARENA administrators can access this console.",
                modifier = Modifier.padding(16.dp)
            )
            return@Column
        }

        val adminVm: AdminViewModel = viewModel(
            key = "admin_$currentUserId",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY])
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    AdminViewModel(AdminRepository(db))
                }
            }
        )

        val tournamentsState by adminVm.tournamentsState.collectAsStateWithLifecycle()
        val paymentsState by adminVm.paymentsState.collectAsStateWithLifecycle()
        val withdrawalsState by adminVm.withdrawalsState.collectAsStateWithLifecycle()
        val usersState by adminVm.usersState.collectAsStateWithLifecycle()
        val ticketsState by adminVm.ticketsState.collectAsStateWithLifecycle()
        val selectedTournId by adminVm.selectedTournamentId.collectAsStateWithLifecycle()
        val selectedRegsState by adminVm.selectedRegistrationsState.collectAsStateWithLifecycle()
        val isBusy by adminVm.isBusy.collectAsStateWithLifecycle()
        val msg by adminVm.message.collectAsStateWithLifecycle()

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(msg) {
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg!!)
                adminVm.clearMessage()
            }
        }

        val tabs = listOf("Overview", "Tournaments", "Payments", "Withdrawals", "Results", "Ops & Config")
        var selectedTab by remember { mutableIntStateOf(0) }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianVoid,
            contentColor = GoldBright,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { i, label ->
                Tab(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    text = { Text(label, style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
        val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
        val withdrawals = (withdrawalsState as? UiState.Success)?.data.orEmpty()
        val users = (usersState as? UiState.Success)?.data.orEmpty()
        val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

        Column(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> AdminOverviewTab(tournaments, payments, withdrawals, users, tickets)
                1 -> AdminTournamentsTab(tournaments, isBusy, adminVm)
                2 -> AdminPaymentsTab(payments, isBusy, adminVm)
                3 -> AdminWithdrawalsTab(withdrawals, isBusy, adminVm)
                4 -> AdminResultsTab(tournaments, selectedTournId, selectedRegsState, isBusy, adminVm)
                5 -> AdminOpsAndConfigTab(users, tickets, paymentConfig, isBusy, adminVm)
            }
        }
        SnackbarHost(hostState = snackbarHostState)
    }
}

@Composable
private fun AdminOverviewTab(
    tournaments: List<Tournament>,
    payments: List<PaymentRecord>,
    withdrawals: List<WithdrawalRequest>,
    users: List<UserProfile>,
    tickets: List<SupportTicket>
) {
    val verifiedDeposits = payments.filter { it.status == "VERIFIED" }.sumOf { it.amount }
    val pendingDepositsCount = payments.count { it.status == "PENDING_VERIFICATION" }
    val pendingWithdrawals = withdrawals.filter { it.status == "PENDING" }
    val totalApprovedPayouts = withdrawals.filter { it.status == "APPROVED" }.sumOf { it.amount }
    val openTickets = tickets.count { it.status != "RESOLVED" }
    val activeMatches = tournaments.count { it.status == "UPCOMING" || it.status == "LIVE" }
    val totalPrizePool = tournaments.sumOf { it.prizePool }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("LIVE FINANCIAL REPORTS", style = MaterialTheme.typography.titleMedium, color = GoldBright)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("VERIFIED DEPOSITS", formatInr(verifiedDeposits), VerifiedEmerald, Modifier.weight(1f))
                StatMetricTile("APPROVED PAYOUTS", formatInr(totalApprovedPayouts), GoldBright, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("PRIZE COMMITTED", formatInr(totalPrizePool), CrimsonBright, Modifier.weight(1f))
                StatMetricTile("NET CASHFLOW", formatInr(verifiedDeposits - totalApprovedPayouts), TextPrimary, Modifier.weight(1f))
            }
        }
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("OPERATIONS QUEUE", style = MaterialTheme.typography.titleMedium, color = CrimsonBright)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("PENDING UTR", pendingDepositsCount.toString(), WarningAmber, Modifier.weight(1f))
                StatMetricTile("PENDING PAYOUTS", pendingWithdrawals.size.toString(), WarningAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricTile("ACTIVE MATCHES", activeMatches.toString(), GoldCore, Modifier.weight(1f))
                StatMetricTile("OPEN TICKETS", openTickets.toString(), CrimsonBright, Modifier.weight(1f))
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PLATFORM TOTALS", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Registered Players: ${users.size}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Total Tournaments: ${tournaments.size}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Total Payment Records: ${payments.size}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Pending Payout Value: ${formatInr(pendingWithdrawals.sumOf { it.amount })}", color = GoldBright, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
