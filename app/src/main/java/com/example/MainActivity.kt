package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AppPage
import com.example.data.KontinueCatalog
import com.example.data.KontinueRepository
import com.example.data.LocalKontinueStore
import com.example.data.StrangerChatRepository
import com.example.data.ThemeMode
import com.example.data.UserStateDoc
import com.example.notifications.KontinueNotifications
import com.example.ui.ChatSessionState
import com.example.ui.KontinueViewModel
import com.example.ui.UiState
import com.example.ui.components.ClearHistoryDialog
import com.example.ui.components.KontinueDrawerContent
import com.example.ui.components.KontinueNotchedBottomBar
import com.example.ui.components.KontinueTopBar
import com.example.ui.components.QuitStreakSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ContentProtectionScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.theme.KontinueTheme
import com.example.ui.theme.LocalKontinueColors
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth? = null) {
    val context = LocalContext.current
    val resolvedAuth = remember(auth, context) {
        auth ?: if (FirebaseApp.getApps(context).isNotEmpty()) {
            runCatching { Firebase.auth }.getOrNull()
        } else {
            null
        }
    }
    val authFlow = remember(resolvedAuth) {
        resolvedAuth?.authStateFlow() ?: flowOf<FirebaseUser?>(null)
    }
    val currentUser by authFlow
        .collectAsStateWithLifecycle(initialValue = resolvedAuth?.currentUser)

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(resolvedAuth) {
        if (resolvedAuth != null && resolvedAuth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = if (resolvedAuth != null) currentUser else null
    key(user?.uid ?: LocalKontinueStore.GUEST_USER_ID) {
        KontinueApp(
            currentUserId = user?.uid,
            userEmail = user?.email,
            credentialManager = credentialManager
        )
    }
}

@Composable
private fun KontinueApp(
    currentUserId: String?,
    userEmail: String?,
    credentialManager: CredentialManager
) {
    val viewModel: KontinueViewModel = viewModel(
        key = currentUserId ?: LocalKontinueStore.GUEST_USER_ID,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val firebaseReady = FirebaseApp.getApps(app).isNotEmpty()
                val db = if (firebaseReady) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
                } else {
                    null
                }
                val resolvedAuth = if (firebaseReady) {
                    runCatching { Firebase.auth }.getOrNull()
                } else {
                    null
                }
                KontinueViewModel(
                    localStore = LocalKontinueStore(app),
                    kontinueRepo = if (db != null && resolvedAuth != null) {
                        KontinueRepository(db, resolvedAuth)
                    } else {
                        null
                    },
                    chatRepo = if (db != null && resolvedAuth != null) {
                        StrangerChatRepository(db, resolvedAuth)
                    } else {
                        null
                    },
                    currentUserId = currentUserId,
                    userEmail = userEmail
                )
            }
        }
    )

    val userStateUi by viewModel.userState.collectAsStateWithLifecycle()
    val sessionsUi by viewModel.sessionsState.collectAsStateWithLifecycle()
    val claimsUi by viewModel.claimsState.collectAsStateWithLifecycle()
    val adminClaimsUi by viewModel.adminClaimsState.collectAsStateWithLifecycle()
    val adminUsersUi by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminSessionsByUser by viewModel.adminSessionsByUser.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val quoteIndex by viewModel.quoteIndex.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    val resolvedUser = (userStateUi as? UiState.Success)?.data
        ?: UserStateDoc(userId = currentUserId ?: LocalKontinueStore.GUEST_USER_ID)
    val themeMode = ThemeMode.fromWire(resolvedUser.themeMode)

    KontinueTheme(themeMode = themeMode) {
        val kc = LocalKontinueColors.current
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val snackbarHostState = remember { SnackbarHostState() }

        var showQuitSheet by remember { mutableStateOf(false) }
        var showClearDialog by remember { mutableStateOf(false) }
        var isSigningIn by remember { mutableStateOf(false) }
        var authError by remember { mutableStateOf<String?>(null) }
        var askedNotificationPermission by remember { mutableStateOf(false) }

        val notificationPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { /* Permission result handled silently; alarms still work when granted */ }

        val isChatPage = currentPage == AppPage.CHAT
        val isStreakRunning = resolvedUser.activeStartMillis > 0L
        val lifecycleOwner = LocalLifecycleOwner.current

        LaunchedEffect(actionError) {
            val msg = actionError
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearActionError()
            }
        }

        LaunchedEffect(isStreakRunning, currentUserId) {
            KontinueNotifications.onAppVisited(context, isStreakRunning)
            if (isStreakRunning &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !askedNotificationPermission
            ) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    askedNotificationPermission = true
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        DisposableEffect(lifecycleOwner, currentUserId, isStreakRunning) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.onAppResumed()
                    KontinueNotifications.onAppVisited(context, isStreakRunning)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(
            resolvedUser.activeStartMillis,
            resolvedUser.rewardDays,
            resolvedUser.checkInMissed,
            claimsUi,
            nowMillis / 60_000L
        ) {
            val loadedClaims = (claimsUi as? UiState.Success)?.data ?: emptyList()
            val streakDays = if (isStreakRunning) {
                ((maxOf(0L, nowMillis - resolvedUser.activeStartMillis)) / KontinueCatalog.DAY_MILLIS).toInt()
            } else {
                0
            }
            KontinueNotifications.syncStateNotifications(
                context = context,
                isStreakActive = isStreakRunning,
                streakDays = streakDays,
                rewardDays = resolvedUser.rewardDays.toInt(),
                checkInMissed = resolvedUser.checkInMissed,
                claims = loadedClaims
            )
        }

        BackHandler(
            enabled = currentPage == AppPage.REWARDS ||
                currentPage == AppPage.HISTORY ||
                currentPage == AppPage.LEVELS ||
                currentPage == AppPage.PROTECT ||
                currentPage == AppPage.ADMIN
        ) {
            viewModel.navigateTo(AppPage.HOME)
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isChatPage,
            drawerContent = {
                KontinueDrawerContent(
                    themeMode = themeMode,
                    isSignedIn = currentUserId != null,
                    isAdmin = viewModel.isAdmin,
                    userEmail = userEmail,
                    isSigningIn = isSigningIn,
                    authError = authError,
                    onClose = { scope.launch { drawerState.close() } },
                    onNavigate = { page ->
                        scope.launch { drawerState.close() }
                        viewModel.navigateTo(page)
                    },
                    onSelectTheme = { mode ->
                        viewModel.setThemeMode(mode)
                    },
                    onClearHistory = {
                        scope.launch { drawerState.close() }
                        showClearDialog = true
                    },
                    onSignInWithGoogle = {
                        if (isSigningIn) return@KontinueDrawerContent
                        isSigningIn = true
                        authError = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isSigningIn = false
                                authError = null
                                scope.launch {
                                    drawerState.close()
                                    snackbarHostState.showSnackbar("Signed in with Google. Syncing data.")
                                }
                            },
                            onAuthError = { msg ->
                                isSigningIn = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isSigningIn = false
                                authError = "Sign-in was cancelled."
                            }
                        )
                    },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        viewModel.leaveChatToIdle()
                        signOut(credentialManager, scope) {
                            scope.launch {
                                snackbarHostState.showSnackbar("Switched to guest mode on device.")
                            }
                        }
                    }
                )
            }
        ) {
            Scaffold(
                containerColor = kc.bg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    KontinueTopBar(
                        currentPage = currentPage,
                        isStreakRunning = isStreakRunning,
                        isChatRoomActive = isChatPage,
                        onBackClick = {
                            if (isChatPage && (chatState is ChatSessionState.Room || chatState is ChatSessionState.Searching)) {
                                viewModel.leaveChatToIdle()
                            } else {
                                viewModel.navigateTo(AppPage.HOME)
                            }
                        },
                        onOpenMenu = { scope.launch { drawerState.open() } }
                    )
                },
                bottomBar = {
                    if (!isChatPage) {
                        KontinueNotchedBottomBar(
                            currentPage = currentPage,
                            isStreakRunning = isStreakRunning,
                            onSelectPage = { page -> viewModel.navigateTo(page) },
                            onStartOrStopClick = {
                                if (isStreakRunning) {
                                    showQuitSheet = true
                                } else {
                                    viewModel.startStreak()
                                    viewModel.navigateTo(AppPage.HOME)
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(kc.bg)
                        .padding(innerPadding)
                ) {
                    when (val state = userStateUi) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = kc.accentStart)
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = kc.danger
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { viewModel.navigateTo(AppPage.HOME) }) {
                                    Text("Retry")
                                }
                            }
                        }

                        is UiState.Success -> {
                            val sessions = (sessionsUi as? UiState.Success)?.data ?: emptyList()
                            val claims = (claimsUi as? UiState.Success)?.data ?: emptyList()

                            when (currentPage) {
                                AppPage.HOME -> HomeScreen(
                                    userState = state.data,
                                    nowMillis = nowMillis,
                                    quoteIndex = quoteIndex,
                                    onOpenProtection = { viewModel.navigateTo(AppPage.PROTECT) },
                                    onOpenLevels = { viewModel.navigateTo(AppPage.LEVELS) }
                                )

                                AppPage.HISTORY -> HistoryScreen(
                                    sessions = sessions,
                                    onDeleteSession = { id -> viewModel.deleteSession(id) }
                                )

                                AppPage.LEVELS -> LevelsScreen(
                                    userState = state.data,
                                    sessions = sessions,
                                    nowMillis = nowMillis,
                                    onBack = { viewModel.navigateTo(AppPage.HOME) }
                                )

                                AppPage.REWARDS -> RewardsScreen(
                                    userState = state.data,
                                    claims = claims,
                                    nowMillis = nowMillis,
                                    onSubmitClaim = { kind, method, fullName, mobile, onSuccess, onError ->
                                        viewModel.submitRewardClaim(
                                            kind = kind,
                                            method = method,
                                            fullName = fullName,
                                            mobileNumber = mobile,
                                            onSuccess = onSuccess,
                                            onError = onError
                                        )
                                    }
                                )

                                AppPage.PROTECT -> ContentProtectionScreen(
                                    userState = state.data,
                                    onToggleEnabled = { enabled -> viewModel.setProtectEnabled(enabled) },
                                    onBack = { viewModel.navigateTo(AppPage.HOME) }
                                )

                                AppPage.CHAT -> ChatScreen(
                                    userState = state.data,
                                    chatState = chatState,
                                    messages = chatMessages,
                                    chatError = chatError,
                                    onFindStranger = { name, age, gender ->
                                        viewModel.findStranger(name, age, gender)
                                    },
                                    onCancelSearch = { viewModel.leaveChatToIdle() },
                                    onStartPractice = { viewModel.startPracticeChat() },
                                    onSendMessage = { body -> viewModel.sendChatMessage(body) },
                                    onNextStranger = { name, age, gender ->
                                        viewModel.nextStranger(name, age, gender)
                                    },
                                    onEndChat = { viewModel.leaveChatToIdle() },
                                    onBackHome = { viewModel.navigateTo(AppPage.HOME) }
                                )

                                AppPage.ADMIN -> {
                                    if (viewModel.isAdmin) {
                                        AdminScreen(
                                            adminEmail = userEmail.orEmpty(),
                                            claimsUi = adminClaimsUi,
                                            usersUi = adminUsersUi,
                                            sessionsByUser = adminSessionsByUser,
                                            nowMillis = nowMillis,
                                            onUpdateClaimStatus = { ownerUid, claimId, status ->
                                                viewModel.updateAdminClaimStatus(ownerUid, claimId, status)
                                            },
                                            onLoadUserSessions = { targetUid ->
                                                viewModel.loadUserSessionsForAdmin(targetUid)
                                            }
                                        )
                                    } else {
                                        HomeScreen(
                                            userState = state.data,
                                            nowMillis = nowMillis,
                                            quoteIndex = quoteIndex,
                                            onOpenProtection = { viewModel.navigateTo(AppPage.PROTECT) },
                                            onOpenLevels = { viewModel.navigateTo(AppPage.LEVELS) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showQuitSheet && resolvedUser.activeStartMillis > 0L) {
            QuitStreakSheet(
                onDismiss = { showQuitSheet = false },
                onConfirmQuit = { reason ->
                    viewModel.quitStreak(resolvedUser.activeStartMillis, reason) {
                        showQuitSheet = false
                    }
                }
            )
        }

        if (showClearDialog) {
            ClearHistoryDialog(
                onDismiss = { showClearDialog = false },
                onConfirm = {
                    viewModel.clearHistory {
                        showClearDialog = false
                    }
                }
            )
        }
    }
}
