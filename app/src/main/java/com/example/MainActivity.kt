package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.performSignOut
import com.example.data.AlphaRepository
import com.example.data.EnglishStrings
import com.example.data.EntryType
import com.example.data.HindiStrings
import com.example.data.LanguagePreferences
import com.example.data.LocalStrings
import com.example.data.UiState
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.screens.TournamentsListScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.AlphaArenaTheme
import com.example.ui.theme.CrimsonCore
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.AlphaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_FREE = "free_tournaments"
private const val ROUTE_PAID = "paid_tournaments"
private const val ROUTE_MATCHES = "my_matches"
private const val ROUTE_RANKS = "leaderboard"
private const val ROUTE_WALLET = "wallet"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_PAYMENT = "payment"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_SUPPORT = "support"
private const val ROUTE_ADMIN = "admin_panel"
private const val ROUTE_DETAIL = "tournament_detail/{tournamentId}"

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#09090B")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#09090B"))
        )
        super.onCreate(savedInstanceState)
        setContent {
            AlphaArenaTheme {
                AlphaArenaRoot()
            }
        }
    }
}

@Composable
private fun AlphaArenaRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context) }
    val currentLang by langPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = "en")
    val strings = if (currentLang == "hi") HindiStrings else EnglishStrings

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val toggleLanguage: (String) -> Unit = { newLang ->
        scope.launch { langPrefs.setLanguage(newLang) }
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        when {
            showSplash -> SplashScreen(onFinished = { showSplash = false })
            currentUser == null -> AuthScreen(
                currentLang = currentLang,
                onToggleLanguage = toggleLanguage,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
            else -> {
                val user = currentUser!!
                key(user.uid) {
                    AuthenticatedArenaApp(
                        user = user,
                        currentLang = currentLang,
                        onToggleLanguage = toggleLanguage
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedArenaApp(
    user: FirebaseUser,
    currentLang: String,
    onToggleLanguage: (String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: AlphaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AlphaViewModel(
                    repository = AlphaRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName ?: "Player",
                    initialLanguage = currentLang
                )
            }
        }
    )

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val walletState by vm.walletState.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournamentsState.collectAsStateWithLifecycle()
    val registrationsState by vm.registrationsState.collectAsStateWithLifecycle()
    val paymentsState by vm.paymentsState.collectAsStateWithLifecycle()
    val transactionsState by vm.transactionsState.collectAsStateWithLifecycle()
    val withdrawalsState by vm.withdrawalsState.collectAsStateWithLifecycle()
    val resultsState by vm.resultsState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val ticketsState by vm.ticketsState.collectAsStateWithLifecycle()
    val paymentConfigState by vm.paymentConfigState.collectAsStateWithLifecycle()
    val roomCache by vm.roomCache.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            vm.clearMessage()
        }
    }

    val handleLangToggle: (String) -> Unit = { newLang ->
        onToggleLanguage(newLang)
        vm.syncLanguageToProfile(newLang)
    }

    val tabs = remember(strings) {
        listOf(
            BottomTab(ROUTE_HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab(ROUTE_MATCHES, strings.navMatches, Icons.Filled.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
            BottomTab(ROUTE_RANKS, strings.navRanks, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
            BottomTab(ROUTE_WALLET, strings.navWallet, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
            BottomTab(ROUTE_PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showNavBar = currentRoute in setOf(ROUTE_HOME, ROUTE_FREE, ROUTE_PAID, ROUTE_MATCHES, ROUTE_RANKS, ROUTE_WALLET, ROUTE_PROFILE)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianVoid,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showNavBar && !useRail) {
                    NavigationBar(containerColor = ObsidianCard) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = CrimsonCore.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNavBar && useRail) {
                    NavigationRail(containerColor = ObsidianCard) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldBright,
                                    selectedTextColor = GoldBright,
                                    indicatorColor = CrimsonCore.copy(alpha = 0.25f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeDashboardScreen(
                                tournamentsState = tournamentsState,
                                registrationsState = registrationsState,
                                walletState = walletState,
                                leaderboardState = leaderboardState,
                                isAdmin = isAdmin,
                                currentLang = currentLang,
                                onToggleLanguage = handleLangToggle,
                                onOpenTournament = { id -> navController.navigate("tournament_detail/$id") },
                                onOpenFree = { navController.navigate(ROUTE_FREE) },
                                onOpenPaid = { navController.navigate(ROUTE_PAID) },
                                onOpenWallet = { navController.navigate(ROUTE_WALLET) },
                                onOpenNotifications = { navController.navigate(ROUTE_NOTIFICATIONS) },
                                onOpenLeaderboard = { navController.navigate(ROUTE_RANKS) },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) }
                            )
                        }
                        composable(ROUTE_FREE) {
                            TournamentsListScreen(
                                entryType = EntryType.FREE,
                                tournamentsState = tournamentsState,
                                registrationsState = registrationsState,
                                isAdmin = isAdmin,
                                onOpenTournament = { id -> navController.navigate("tournament_detail/$id") },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) }
                            )
                        }
                        composable(ROUTE_PAID) {
                            TournamentsListScreen(
                                entryType = EntryType.PAID,
                                tournamentsState = tournamentsState,
                                registrationsState = registrationsState,
                                isAdmin = isAdmin,
                                onOpenTournament = { id -> navController.navigate("tournament_detail/$id") },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) }
                            )
                        }
                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("tournamentId") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("tournamentId").orEmpty()
                            val tournament = (tournamentsState as? UiState.Success)?.data?.firstOrNull { it.id == id }
                            val reg = (registrationsState as? UiState.Success)?.data?.firstOrNull { it.tournamentId == id }
                            TournamentDetailScreen(
                                tournament = tournament,
                                registration = reg,
                                room = roomCache[id],
                                profile = (profileState as? UiState.Success)?.data,
                                wallet = (walletState as? UiState.Success)?.data,
                                isBusy = isBusy,
                                onLoadRoom = { vm.loadMatchRoom(id) },
                                onBack = { navController.popBackStack() },
                                onJoinFree = { squad ->
                                    if (tournament != null) vm.joinFree(tournament, squad)
                                },
                                onJoinPaidWithWallet = { squad ->
                                    if (tournament != null) vm.joinPaidWithWallet(tournament, squad)
                                },
                                onGoToPayment = { navController.navigate(ROUTE_PAYMENT) },
                                onGoToProfile = { navController.navigate(ROUTE_PROFILE) }
                            )
                        }
                        composable(ROUTE_MATCHES) {
                            MyMatchesScreen(
                                registrationsState = registrationsState,
                                roomCache = roomCache,
                                onLoadRoom = { vm.loadMatchRoom(it) },
                                onOpenTournament = { id -> navController.navigate("tournament_detail/$id") }
                            )
                        }
                        composable(ROUTE_RANKS) {
                            LeaderboardScreen(
                                leaderboardState = leaderboardState,
                                resultsState = resultsState
                            )
                        }
                        composable(ROUTE_WALLET) {
                            WalletScreen(
                                walletState = walletState,
                                transactionsState = transactionsState,
                                withdrawalsState = withdrawalsState,
                                paymentConfigState = paymentConfigState,
                                isBusy = isBusy,
                                onAddMoney = { navController.navigate(ROUTE_PAYMENT) },
                                onRequestWithdraw = { amt, upi, acc ->
                                    vm.requestWithdrawal(amt, upi, acc)
                                }
                            )
                        }
                        composable(ROUTE_PAYMENT) {
                            PaymentScreen(
                                paymentConfigState = paymentConfigState,
                                paymentsState = paymentsState,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onSubmitDeposit = { amt, utr, upi, method ->
                                    vm.submitDeposit(amt, utr, upi, method)
                                }
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                profileState = profileState,
                                isAdmin = isAdmin,
                                currentLang = currentLang,
                                isBusy = isBusy,
                                onToggleLanguage = handleLangToggle,
                                onSaveProfile = { u, ff, m, av ->
                                    vm.saveProfile(u, ff, m, av, currentLang)
                                },
                                onOpenNotifications = { navController.navigate(ROUTE_NOTIFICATIONS) },
                                onOpenSupport = { navController.navigate(ROUTE_SUPPORT) },
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) },
                                onSignOut = {
                                    performSignOut(credentialManager, scope)
                                }
                            )
                        }
                        composable(ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(ROUTE_SUPPORT) {
                            SupportScreen(
                                ticketsState = ticketsState,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onSubmitTicket = { cat, sub, msg ->
                                    vm.submitSupportTicket(cat, sub, msg)
                                }
                            )
                        }
                        composable(ROUTE_ADMIN) {
                            AdminPanelScreen(
                                currentUserId = user.uid,
                                isAdminVerified = isAdmin,
                                paymentConfig = (paymentConfigState as? UiState.Success)?.data,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
