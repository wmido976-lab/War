package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.GamePreferences
import com.example.core.LocalAppLanguage
import com.example.core.LocalPrefs
import com.example.core.tr
import com.example.data.AiEngineRepository
import com.example.data.GameRepository
import com.example.data.LocalGameStore
import com.example.data.TreatyType
import com.example.data.UiDataState
import com.example.data.WorldCatalog
import com.example.data.WorldEvent
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AnalyticsSettingsScreen
import com.example.ui.screens.CommandDashboardScreen
import com.example.ui.screens.CountryPickerDialog
import com.example.ui.screens.DiplomacyScreen
import com.example.ui.screens.StateManagementScreen
import com.example.ui.screens.WorldMapScreen
import com.example.ui.theme.SiyadaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

private data class NavItem(
    val labelAr: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavItem("القيادة", "Command", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavItem("الخريطة", "Map", Icons.Rounded.Public, Icons.Outlined.Public),
    NavItem("الدبلوماسية", "Diplomacy", Icons.Rounded.Forum, Icons.Outlined.Forum),
    NavItem("الدولة", "State", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
    NavItem("التقارير", "Reports", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
)

private fun FirebaseAuth.authStateFlow(): Flow<com.google.firebase.auth.FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun SiyadaRoot() {
    val context = LocalContext.current
    val prefsStore = remember(context) { GamePreferences(context.applicationContext) }
    val localPrefs by prefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = LocalPrefs())

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val layoutDirection = if (localPrefs.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides localPrefs.language,
    ) {
        SiyadaTheme(
            darkTheme = localPrefs.darkTheme,
            largeText = localPrefs.largeText,
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val user = currentUser
                val sessionKey = user?.uid ?: "guest_local"
                key(sessionKey) {
                    GameShell(
                        userId = user?.uid,
                        userEmail = user?.email,
                        displayName = user?.displayName ?: "Leader",
                        prefsStore = prefsStore,
                        localPrefs = localPrefs,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameShell(
    userId: String?,
    userEmail: String?,
    displayName: String,
    prefsStore: GamePreferences,
    localPrefs: LocalPrefs,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vmKey = userId ?: "guest_local"

    val vm: GameViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = if (!userId.isNullOrBlank()) {
                    val dbId = app.getString(R.string.firestore_database_id)
                    GameRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                } else null
                GameViewModel(
                    repository = repo,
                    localStore = LocalGameStore(app),
                    aiRepository = AiEngineRepository(),
                    prefs = prefsStore,
                    userId = userId,
                    initialDisplayName = displayName,
                    initialLanguage = localPrefs.language,
                )
            }
        },
    )

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        fun updateCurrent() {
            val active = cm?.activeNetwork
            val caps = active?.let { cm.getNetworkCapabilities(it) }
            vm.setOnline(caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true)
        }
        updateCurrent()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { vm.setOnline(true) }
            override fun onLost(network: Network) { vm.setOnline(false) }
        }
        try { cm?.registerDefaultNetworkCallback(callback) } catch (_: Exception) {}
        onDispose { try { cm?.unregisterNetworkCallback(callback) } catch (_: Exception) {} }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.toastFlow.collect { snackbarHostState.showSnackbar(it) }
    }

    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val nationUi by vm.nationState.collectAsStateWithLifecycle()
    val eventsUi by vm.eventsState.collectAsStateWithLifecycle()
    val treatiesUi by vm.treatiesState.collectAsStateWithLifecycle()
    val messagesUi by vm.messagesState.collectAsStateWithLifecycle()
    val selectedContact by vm.selectedContact.collectAsStateWithLifecycle()
    val dailyAiState by vm.dailyAiState.collectAsStateWithLifecycle()
    val chatAiState by vm.chatAiState.collectAsStateWithLifecycle()
    val deepAnalysisState by vm.deepAnalysisState.collectAsStateWithLifecycle()
    val imageGenState by vm.imageGenState.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val profileUi by vm.profileState.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiDataState.Success)?.data
    val language = profile?.language ?: localPrefs.language
    val darkTheme = profile?.darkTheme ?: localPrefs.darkTheme
    val largeText = profile?.largeText ?: localPrefs.largeText

    val nation = (nationUi as? UiDataState.Success)?.data
        ?: WorldCatalog.initialNationState(userId ?: "guest", WorldCatalog.nationById("egypt"))
    val events = (eventsUi as? UiDataState.Success)?.data.orEmpty()
    val treaties = (treatiesUi as? UiDataState.Success)?.data.orEmpty()
    val messages = (messagesUi as? UiDataState.Success)?.data.orEmpty()
    val unreadAlerts = events.count { !it.readFlag }

    var showCountryPicker by remember { mutableStateOf(false) }
    var activeEventDialog by remember { mutableStateOf<WorldEvent?>(null) }

    BackHandler(enabled = selectedTab != 0) {
        vm.selectTab(0)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEachIndexed { idx, item ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(idx) },
                                icon = {
                                    val iconVec = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (idx == 4 && unreadAlerts > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadAlerts") } }) {
                                            Icon(iconVec, contentDescription = null)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = null)
                                    }
                                },
                                label = { Text(if (language == "en") item.labelEn else item.labelAr, maxLines = 1) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        navItems.forEachIndexed { idx, item ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectTab(idx) },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(if (language == "en") item.labelEn else item.labelAr) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (nationUi is UiDataState.Loading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        when (selectedTab) {
                            0 -> CommandDashboardScreen(
                                nation = nation,
                                events = events,
                                treaties = treaties,
                                dailyAiState = dailyAiState,
                                isOnline = isOnline,
                                language = language,
                                onAdvanceDay = { vm.advanceDayWithAiBriefing(language) },
                                onNavigateTab = { vm.selectTab(it) },
                                onOpenCountryPicker = { showCountryPicker = true },
                                onOpenEvent = { evt ->
                                    if (evt.id.isNotBlank()) vm.markEventRead(evt.id)
                                    activeEventDialog = evt
                                },
                            )
                            1 -> WorldMapScreen(
                                playerNation = nation,
                                treaties = treaties,
                                language = language,
                                onChatWithNation = { vm.openChatWithNation(it) },
                                onDiplomaticAction = { target, type -> vm.performDiplomaticAction(target, type, language) },
                                onAnalyzeNationCrisis = { target ->
                                    vm.selectTab(4)
                                    val crisis = if (language == "en") target.activeCrisisEn else target.activeCrisisAr
                                    vm.runDeepCrisisAnalysis(
                                        scenario = "${if (language == "en") target.nameEn else target.nameAr}: ${crisis ?: "Geopolitical tension"}",
                                        eventIdToAttach = null,
                                        language = language,
                                    )
                                },
                            )
                            2 -> DiplomacyScreen(
                                selectedContact = selectedContact,
                                allMessages = messages,
                                chatAiState = chatAiState,
                                language = language,
                                onSelectContact = { vm.selectContact(it) },
                                onSendMessage = { vm.sendChatMessage(it, language) },
                            )
                            3 -> StateManagementScreen(
                                nation = nation,
                                treaties = treaties,
                                imageGenState = imageGenState,
                                language = language,
                                onBuildFactory = { vm.buildFactory(it, language) },
                                onTrade = { good, buying -> vm.executeTrade(good, buying, language) },
                                onRecruit = { amt, cost -> vm.recruitSoldiers(amt, cost, language) },
                                onBuildUniversity = { vm.buildUniversity(language) },
                                onResearchTech = { vm.investTechResearch(language) },
                                onTaxRateChange = { vm.setTaxRate(it) },
                                onEndWarPartition = { war, isPartition ->
                                    val target = WorldCatalog.nationById(war.nationId)
                                    vm.performDiplomaticAction(
                                        target,
                                        if (isPartition) TreatyType.PARTITION else TreatyType.PEACE,
                                        language,
                                    )
                                },
                                onGenerateStudioImage = { subj, preset, res, ratio ->
                                    vm.generateStudioImage(subj, preset, res, ratio, language)
                                },
                            )
                            4 -> AnalyticsSettingsScreen(
                                nation = nation,
                                events = events,
                                deepAnalysisState = deepAnalysisState,
                                isOnline = isOnline,
                                language = language,
                                darkTheme = darkTheme,
                                largeText = largeText,
                                userEmail = userEmail,
                                isGuestMode = vm.isGuestMode,
                                onRunDeepAnalysis = { vm.runDeepCrisisAnalysis(it, null, language) },
                                onOpenEvent = { evt ->
                                    if (evt.id.isNotBlank()) vm.markEventRead(evt.id)
                                    activeEventDialog = evt
                                },
                                onToggleLanguage = { vm.toggleLanguage(language) },
                                onToggleDarkTheme = { vm.setDarkTheme(it) },
                                onToggleLargeText = { vm.setLargeText(it) },
                                onForceSync = { vm.forceSyncNow(language) },
                                onOpenCountryPicker = { showCountryPicker = true },
                                onOpenSupportChat = {
                                    val support = WorldCatalog.baseContacts.first { it.id == "support_advisor" }
                                    vm.selectContact(support)
                                    vm.selectTab(2)
                                },
                                onSignIn = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    tr("تم ربط حساب Google للمزامنة السحابية", "Google account linked for cloud sync", language)
                                                )
                                            }
                                        },
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        scope = scope,
                                    )
                                },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        CountryPickerDialog(
            currentNationId = nation.nationId,
            language = language,
            onDismiss = { showCountryPicker = false },
            onConfirm = { tpl, nameAr, nameEn, leader ->
                vm.chooseOrCreateNation(tpl, nameAr, nameEn, leader, language)
            },
        )
    }

    activeEventDialog?.let { evt ->
        AlertDialog(
            onDismissRequest = { activeEventDialog = null },
            title = { Text(evt.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(evt.summary, style = MaterialTheme.typography.bodyMedium)
                    if (!evt.deepAnalysis.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr("التحليل العميق:", "Deep Analysis:", language),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(evt.deepAnalysis, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    activeEventDialog = null
                    vm.selectTab(4)
                    vm.runDeepCrisisAnalysis("${evt.title}: ${evt.summary}", evt.id.takeIf { it.isNotBlank() }, language)
                }) {
                    Text(tr("تحليل عميق", "Analyze Deeply", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { activeEventDialog = null }) {
                    Text(tr("إغلاق", "Close", language))
                }
            },
        )
    }
}
