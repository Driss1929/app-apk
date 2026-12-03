package com.aistudio.i2universe

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.firebase.AuthScreen
import com.aistudio.i2universe.firebase.fingerprintLoginEnabled
import com.aistudio.i2universe.firebase.partnerForEmail
import com.aistudio.i2universe.update.fetchUpdateInfo
import com.aistudio.i2universe.update.showUpdateDialogIfNewer
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.aistudio.i2universe.ui.components.canUseBiometrics
import com.aistudio.i2universe.firebase.configureAppCheck
import com.aistudio.i2universe.ui.components.AppLockGateOverlay
import com.aistudio.i2universe.ui.components.ConnectionWellnessDialog
import com.aistudio.i2universe.ui.components.EmergencyAlarmOverlay
import androidx.compose.ui.graphics.Color
import com.aistudio.i2universe.ui.components.GlobalSearchDialog
import com.aistudio.i2universe.ui.components.NotificationHelper
import com.aistudio.i2universe.ui.components.UniverseTopBar
import com.aistudio.i2universe.widget.refreshUniverseGlanceWidgets
import com.aistudio.i2universe.ui.screens.*
import com.aistudio.i2universe.ui.theme.I2UniverseTheme
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.serialization.Serializable

@Serializable
private object MainShellRoute

@Serializable
private data class ChapterDetailRoute(val chapterNumber: Int)

@Serializable
private object FinalReportRoute

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannels(this)
        lifecycleScope.launch {
            fetchUpdateInfo()?.let { showUpdateDialogIfNewer(this@MainActivity, it) }
        }
        enableEdgeToEdge()
        val app = application as I2UniverseApplication
        setContent {
            val auth = remember { Firebase.auth }
            // With fingerprint sign-in on, a saved session must be confirmed on the login screen first.
            var fingerprintGate by remember {
                mutableStateOf(
                    fingerprintLoginEnabled(this) &&
                        canUseBiometrics(this) &&
                        auth.currentUser != null
                )
            }
            var currentUid by remember {
                mutableStateOf(if (fingerprintGate) null else auth.currentUser?.uid)
            }

            DisposableEffect(auth) {
                val listener = FirebaseAuth.AuthStateListener { fa ->
                    if (!fingerprintGate) currentUid = fa.currentUser?.uid
                }
                auth.addAuthStateListener(listener)
                onDispose { auth.removeAuthStateListener(listener) }
            }

            val uid = currentUid
            if (uid == null) {
                I2UniverseTheme {
                    AuthScreen(onAuthSuccess = {
                        fingerprintGate = false
                        currentUid = auth.currentUser?.uid
                    })
                }
            } else {
                key(uid) {
                    val vm: UniverseViewModel = viewModel(
                        key = uid,
                        factory = UniverseViewModel.Factory(
                            repo = app.repository,
                            cloudRepo = app.firestoreRepository,
                            currentUid = uid
                        )
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    // The signed-in account decides whose profile this is.
                    LaunchedEffect(uid) {
                        partnerForEmail(auth.currentUser?.email)?.let { vm.repo.switchPartner(it) }
                    }
                    val ws = uiState.raw.workspace
                    val lockRequired = !ws.appLockPin.isNullOrBlank() || ws.biometricLockEnabled
                    var appUnlocked by remember(uid) { mutableStateOf(false) }

                    DisposableEffect(ws.screenCaptureRestricted) {
                        if (ws.screenCaptureRestricted) {
                            window.setFlags(
                                WindowManager.LayoutParams.FLAG_SECURE,
                                WindowManager.LayoutParams.FLAG_SECURE
                            )
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                        onDispose {}
                    }

                    LaunchedEffect(uiState.raw.workspace.coupleNickname, uiState.raw.wakeStreaks.mutualStreak, uiState.raw.widgets, uiState.raw.pet.level) {
                        refreshUniverseGlanceWidgets(this@MainActivity)
                    }

                    LaunchedEffect(uiState.activeIncomingAlarm?.id) {
                        val incoming = uiState.activeIncomingAlarm
                        if (incoming != null && ws.quietHoursEnabled[uiState.viewer] != true) {
                            val title = if (incoming.eventType == "emergency_alarm") {
                                "Emergency Alarm from ${incoming.senderUsername.displayName}"
                            } else {
                                "Wake Request @ ${incoming.targetTime}"
                            }
                            NotificationHelper.postPartnerNotification(
                                context = this@MainActivity,
                                title = title,
                                body = incoming.note,
                                urgent = incoming.eventType == "emergency_alarm"
                            )
                            vm.repo.logNotificationHistory(incoming.eventType, title, incoming.note)
                        }
                    }

                    I2UniverseTheme(
                        themePreset = uiState.themePreset,
                        fontPreset = uiState.fontPreset,
                        darkTheme = uiState.darkTheme,
                        isRtl = uiState.lang.isRtl,
                        fontScale = ws.fontScale
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            UniverseRootNav(uiState = uiState, viewModel = vm)

                            if (lockRequired && !appUnlocked) {
                                AppLockGateOverlay(
                                    expectedPin = ws.appLockPin,
                                    biometricEnabled = ws.biometricLockEnabled,
                                    onUnlock = { appUnlocked = true }
                                )
                            }

                            uiState.activeIncomingAlarm?.let { incoming ->
                                EmergencyAlarmOverlay(
                                    alarm = incoming,
                                    soundEnabled = ws.soundEffectsEnabled,
                                    hapticsEnabled = ws.hapticsEnabled,
                                    onAcknowledge = {
                                        vm.resolveWakeWithStreakSync(incoming.id, acknowledge = true, actor = uiState.viewer)
                                    },
                                    onSnooze = {
                                        vm.repo.snoozeWakeAlarm(incoming.id)
                                    },
                                    onDismiss = {
                                        vm.resolveWakeWithStreakSync(incoming.id, acknowledge = false, actor = uiState.viewer)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class NavTabItem(
    val hub: MainHub,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun UniverseRootNav(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    NavHost(navController = navController, startDestination = MainShellRoute) {
        composable<MainShellRoute> {
            MainShellScreen(
                uiState = uiState,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onOpenChapter = { chNum -> navController.navigate(ChapterDetailRoute(chNum)) },
                onOpenFinalReport = { navController.navigate(FinalReportRoute) }
            )
        }
        composable<ChapterDetailRoute> { entry ->
            val route = entry.toRoute<ChapterDetailRoute>()
            ChapterDetailScreen(
                chapterNumber = route.chapterNumber,
                uiState = uiState,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable<FinalReportRoute> {
            FinalReportScreen(
                uiState = uiState,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun MainShellScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenChapter: (Int) -> Unit,
    onOpenFinalReport: () -> Unit
) {
    var activeHub by remember { mutableStateOf(MainHub.HOME) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showCalmDialog by remember { mutableStateOf(false) }
    val copy = uiCopyFor(uiState.lang)

    val visibleTabs = remember(uiState.experienceMode, uiState.lang) {
        buildList {
            add(NavTabItem(MainHub.HOME, copy.navHome, Icons.Filled.Home, Icons.Outlined.Home))
            add(NavTabItem(MainHub.CHAT, copy.navChat, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline))
            add(NavTabItem(MainHub.PLAY, copy.navPlay, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports))
            if (uiState.experienceMode != ExperienceMode.SIMPLE) {
                add(NavTabItem(MainHub.LIFE, copy.navLife, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder))
                add(NavTabItem(MainHub.PLANNER, copy.navPlanner, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth))
            }
            add(NavTabItem(MainHub.PROFILE, copy.navProfile, Icons.Filled.Spa, Icons.Outlined.Spa))
        }
    }

    LaunchedEffect(visibleTabs) {
        if (visibleTabs.none { it.hub == activeHub }) activeHub = MainHub.HOME
    }

    val pageBrush = if (MaterialTheme.colorScheme.background.luminance() > 0.5f)
        Brush.verticalGradient(listOf(Color.White, com.aistudio.i2universe.ui.theme.FlowlyBlush))
    else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background))
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(pageBrush)) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                UniverseTopBar(
                    viewer = uiState.viewer,
                    lang = uiState.lang,
                    darkTheme = uiState.darkTheme,
                    coins = uiState.raw.workspace.coins,
                    xp = uiState.raw.workspace.xp,
                    onSwitchPartner = { viewModel.repo.switchPartner(it) },
                    onSelectLanguage = { viewModel.repo.setLanguage(uiState.viewer, it) },
                    onToggleDark = { viewModel.repo.toggleDarkTheme(uiState.viewer) }
                )
            },
            bottomBar = {
                if (!isWide) {
                    // Flowly floating tab bar: dark pill of round icon buttons, active one filled coral.
                    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFF1C1C1E)).padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            visibleTabs.forEach { tab ->
                                val selected = tab.hub == activeHub
                                Box(
                                    Modifier.size(52.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.White)
                                        .clickable(role = androidx.compose.ui.semantics.Role.Tab) { activeHub = tab.hub }
                                        .semantics { this.selected = selected }
                                        .testTag("nav_${tab.hub.routeKey}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) Color.White else Color(0xFF1C1C1E),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Global floating hearts removed for a calmer, professional look (component kept).

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWide) {
                        NavigationRail {
                            Spacer(Modifier.height(12.dp))
                            visibleTabs.forEach { tab ->
                                val selected = tab.hub == activeHub
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeHub = tab.hub },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("rail_${tab.hub.routeKey}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 780.dp)
                        ) {
                            when (activeHub) {
                                MainHub.HOME -> HomeScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenChapter = onOpenChapter,
                                    onOpenPlay = { activeHub = MainHub.PLAY },
                                    onOpenSearch = { showSearchDialog = true },
                                    onOpenCalmStudio = { showCalmDialog = true }
                                )
                                MainHub.CHAT -> ChatScreen(uiState = uiState, viewModel = viewModel)
                                MainHub.PLAY -> PlayScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    onOpenChapter = onOpenChapter,
                                    onOpenFinalReport = onOpenFinalReport
                                )
                                MainHub.LIFE -> OurLifeScreen(uiState = uiState, viewModel = viewModel)
                                MainHub.PLANNER -> PlannerScreen(uiState = uiState, viewModel = viewModel)
                                MainHub.PROFILE -> ProfileCareScreen(uiState = uiState, viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSearchDialog) {
        GlobalSearchDialog(
            uiState = uiState,
            onDismiss = { showSearchDialog = false },
            onOpenChapter = { chNum -> onOpenChapter(chNum) }
        )
    }
    if (showCalmDialog) {
        ConnectionWellnessDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showCalmDialog = false }
        )
    }
}
