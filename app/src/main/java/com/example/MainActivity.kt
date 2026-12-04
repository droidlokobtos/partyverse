package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.PartySoundEngine
import com.example.auth.configureAppCheck
import com.example.auth.signOutUser
import com.example.data.EconomyConfig
import com.example.data.GameType
import com.example.data.PartyPreferencesRepository
import com.example.data.PartyRepository
import com.example.data.PartyRoom
import com.example.data.RoomMessageType
import com.example.data.StageSceneMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VirtualGift
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DrawGuessScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LivePartyRoomScreen
import com.example.ui.screens.MicGrabScreen
import com.example.ui.screens.ProfileAvatarScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.RoomsDirectoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpaceWerewolfScreen
import com.example.ui.screens.SpeedQuizScreen
import com.example.ui.screens.Stage3DScreen
import com.example.ui.screens.VoiceLiveScreen
import com.example.ui.screens.WhoSpyScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.PartyVerseTheme
import com.example.viewmodel.ActiveRoomViewModel
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.PartyMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PartyVerseTheme {
                PartyVerseRoot()
            }
        }
    }
}

private data class NavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
    data object AdminPanel : ActiveOverlay
    data object VoiceLive : ActiveOverlay
    data class Stage3D(val initialMode: StageSceneMode = StageSceneMode.AVATAR_3D) : ActiveOverlay
    data class LiveRoom(val roomId: String) : ActiveOverlay
    data class LiveDraw(val roomId: String, val roomCode: String) : ActiveOverlay
    data class QuickGame(val gameType: GameType) : ActiveOverlay
}

@Composable
private fun PartyVerseRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val defaultName = user.displayName?.take(20) ?: "Player"
        key(uid) {
            PartyAppShell(
                currentUserId = uid,
                defaultDisplayName = defaultName,
                userEmail = user.email,
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun PartyAppShell(
    currentUserId: String,
    defaultDisplayName: String,
    userEmail: String?,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: PartyMainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PartyMainViewModel(
                    repository = PartyRepository(db),
                    preferences = PartyPreferencesRepository(app),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val adminViewModel: AdminViewModel = viewModel(
        key = "${currentUserId}_admin",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AdminViewModel(
                    repository = PartyRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val profileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val roomsState by mainViewModel.openRooms.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val historyState by mainViewModel.matchHistory.collectAsStateWithLifecycle()
    val stagePresetsState by mainViewModel.stagePresets.collectAsStateWithLifecycle()
    val communityStagesState by mainViewModel.communityStages.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val platformConfig by mainViewModel.platformConfig.collectAsStateWithLifecycle()
    val economyConfig by mainViewModel.economyConfig.collectAsStateWithLifecycle()
    val activeGifts by mainViewModel.activeGifts.collectAsStateWithLifecycle()
    val currentUserBlocked by mainViewModel.currentUserBlocked.collectAsStateWithLifecycle()
    val toastMessage by mainViewModel.toastMessage.collectAsStateWithLifecycle()
    val chestBanner by mainViewModel.lastChestBanner.collectAsStateWithLifecycle()

    val isAdmin by adminViewModel.isAdmin.collectAsStateWithLifecycle()
    val currentAdminRole by adminViewModel.currentUserRole.collectAsStateWithLifecycle()
    val adminEconomyConfig by adminViewModel.economyConfig.collectAsStateWithLifecycle()
    val adminGiftsState by adminViewModel.adminGifts.collectAsStateWithLifecycle()
    val adminCoinTransactionsState by adminViewModel.coinTransactions.collectAsStateWithLifecycle()
    val adminRoomsState by adminViewModel.adminRooms.collectAsStateWithLifecycle()
    val adminUsersState by adminViewModel.adminUsers.collectAsStateWithLifecycle()
    val adminUserRows by adminViewModel.adminUserRows.collectAsStateWithLifecycle()
    val adminStagesState by adminViewModel.adminStages.collectAsStateWithLifecycle()
    val adminMembersState by adminViewModel.adminMembers.collectAsStateWithLifecycle()
    val adminLogsState by adminViewModel.adminLogs.collectAsStateWithLifecycle()
    val adminBusy by adminViewModel.busyAction.collectAsStateWithLifecycle()
    val adminFeedback by adminViewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(settings.soundEnabled, settings.hapticsEnabled) {
        PartySoundEngine.soundEnabled = settings.soundEnabled
        PartySoundEngine.hapticsEnabled = settings.hapticsEnabled
    }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(
        id = currentUserId,
        userId = currentUserId,
        nickname = defaultDisplayName
    )
    val openRooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val matchHistory = (historyState as? UiState.Success)?.data ?: emptyList()
    val stagePresets = (stagePresetsState as? UiState.Success)?.data ?: emptyList()
    val communityStages = (communityStagesState as? UiState.Success)?.data ?: emptyList()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearToast()
        }
    }
    LaunchedEffect(adminFeedback) {
        adminFeedback?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearFeedback()
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }

    val openAdminCallback: (() -> Unit)? = if (isAdmin) {
        { activeOverlay = ActiveOverlay.AdminPanel }
    } else null

    val blockedRecord = currentUserBlocked
    if (blockedRecord != null && !isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NightVoid)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            com.example.ui.components.GlassCard(
                borderColor = com.example.ui.theme.AlertCoral.copy(alpha = 0.6f),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = com.example.ui.theme.AlertCoral,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("Conta Bloqueada", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        text = "Seu acesso ao PartyVerse foi suspenso pela administração.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Motivo: ${blockedRecord.reason}",
                        style = MaterialTheme.typography.labelLarge,
                        color = com.example.ui.theme.AlertCoral
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { signOutUser(credentialManager, scope) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = com.example.ui.theme.AlertCoral.copy(alpha = 0.22f),
                            contentColor = com.example.ui.theme.AlertCoral
                        ),
                        border = BorderStroke(1.dp, com.example.ui.theme.AlertCoral.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }
        return
    }

    val tabs = remember {
        listOf(
            NavTab(R.string.nav_games, Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports),
            NavTab(R.string.nav_lounge, Icons.Rounded.Groups, Icons.Outlined.Groups),
            NavTab(R.string.nav_ranking, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
            NavTab(R.string.nav_profile, Icons.Rounded.Face, Icons.Outlined.Face)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightVoid)
    ) {
        val isExpanded = maxWidth >= 680.dp
        val showPrimaryNav = activeOverlay is ActiveOverlay.None

        Scaffold(
            containerColor = NightVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showPrimaryNav && !isExpanded) {
                    NavigationBar(
                        containerColor = NightSurface,
                        tonalElevation = 6.dp
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NightSurfaceVariant,
                                    unselectedIconColor = Color(0xFF9C94C4),
                                    unselectedTextColor = Color(0xFF9C94C4)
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
                if (showPrimaryNav && isExpanded) {
                    NavigationRail(containerColor = NightSurface) {
                        tabs.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                        when (val overlay = activeOverlay) {
                            is ActiveOverlay.None -> {
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        profile = profile,
                                        openRooms = openRooms,
                                        soundEnabled = settings.soundEnabled,
                                        platformConfig = platformConfig,
                                        onOpenAdmin = openAdminCallback,
                                        onToggleSound = { enabled -> mainViewModel.updateSoundEnabled(enabled) },
                                        onOpenSettings = { activeOverlay = ActiveOverlay.Settings },
                                        onQuickPlay = { gameType ->
                                            activeOverlay = ActiveOverlay.QuickGame(gameType)
                                        },
                                        onQuickMatch = { gameType ->
                                            mainViewModel.quickMatch(gameType, bypassPause = isAdmin) { room ->
                                                activeOverlay = ActiveOverlay.LiveRoom(room.id)
                                            }
                                        },
                                        onCreateRoom = { title, gameType, maxPlayers ->
                                            mainViewModel.createRoom(title, gameType, maxPlayers, bypassPause = isAdmin) { room ->
                                                activeOverlay = ActiveOverlay.LiveRoom(room.id)
                                            }
                                        },
                                        onJoinRoom = { room ->
                                            mainViewModel.joinRoom(room) { joined ->
                                                activeOverlay = ActiveOverlay.LiveRoom(joined.id)
                                            }
                                        },
                                        onJoinByCode = { code ->
                                            mainViewModel.joinRoomByCode(code) { joined ->
                                                activeOverlay = ActiveOverlay.LiveRoom(joined.id)
                                            }
                                        },
                                        onOpenAvatar = { selectedTab = 3 },
                                        onOpenVoiceLive = { activeOverlay = ActiveOverlay.VoiceLive },
                                        onOpenStage3D = { mode -> activeOverlay = ActiveOverlay.Stage3D(mode) },
                                        onSeeAllRooms = { selectedTab = 1 }
                                    )

                                    1 -> RoomsDirectoryScreen(
                                        roomsState = roomsState,
                                        currentUserId = currentUserId,
                                        onRetry = { mainViewModel.retryRooms() },
                                        onQuickMatch = { gameType ->
                                            mainViewModel.quickMatch(gameType, bypassPause = isAdmin) { room ->
                                                activeOverlay = ActiveOverlay.LiveRoom(room.id)
                                            }
                                        },
                                        onCreateRoom = { title, gameType, maxPlayers ->
                                            mainViewModel.createRoom(title, gameType, maxPlayers, bypassPause = isAdmin) { room ->
                                                activeOverlay = ActiveOverlay.LiveRoom(room.id)
                                            }
                                        },
                                        onJoinRoom = { room ->
                                            mainViewModel.joinRoom(room) { joined ->
                                                activeOverlay = ActiveOverlay.LiveRoom(joined.id)
                                            }
                                        },
                                        onJoinByCode = { code ->
                                            mainViewModel.joinRoomByCode(code) { joined ->
                                                activeOverlay = ActiveOverlay.LiveRoom(joined.id)
                                            }
                                        }
                                    )

                                    2 -> RankingScreen(
                                        currentUserId = currentUserId,
                                        profile = profile,
                                        leaderboard = leaderboard,
                                        matchHistory = matchHistory,
                                        isPublicProfile = settings.publicLeaderboardVisible,
                                        onOpenSettings = { activeOverlay = ActiveOverlay.Settings }
                                    )

                                    3 -> ProfileAvatarScreen(
                                        profile = profile,
                                        chestBanner = chestBanner,
                                        chestCostCoins = economyConfig.effectiveChestCostCoins,
                                        onSave = { nick, bio, avatar ->
                                            mainViewModel.saveProfile(nick, bio, avatar)
                                        },
                                        onOpenChest = {
                                            mainViewModel.openPartyChest()
                                        },
                                        onDismissChestBanner = {
                                            mainViewModel.clearChestBanner()
                                        },
                                        onOpenAvatar3D = {
                                            activeOverlay = ActiveOverlay.Stage3D(StageSceneMode.AVATAR_3D)
                                        },
                                        onOpenSettings = {
                                            activeOverlay = ActiveOverlay.Settings
                                        },
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        }
                                    )
                                }
                            }

                            is ActiveOverlay.Settings -> {
                                SettingsScreen(
                                    profile = profile,
                                    userEmail = userEmail,
                                    settings = settings,
                                    onToggleSound = { mainViewModel.updateSoundEnabled(it) },
                                    onToggleHaptics = { mainViewModel.updateHapticsEnabled(it) },
                                    onToggleMuteMicOnJoin = { mainViewModel.updateMuteMicOnRoomJoin(it) },
                                    onToggleRoomAlerts = { mainViewModel.updateRoomAlerts(it) },
                                    onToggleStage3dAutoRotate = { mainViewModel.updateStage3dAutoRotate(it) },
                                    onSelectStageLighting = { mainViewModel.updateDefaultStageLighting(it) },
                                    onSelectPedestalStyle = { mainViewModel.updateDefaultPedestalStyle(it) },
                                    onTogglePublicLeaderboard = { mainViewModel.updatePublicLeaderboard(it) },
                                    onOpenStage3D = { activeOverlay = ActiveOverlay.Stage3D(StageSceneMode.AVATAR_3D) },
                                    onOpenAdmin = openAdminCallback,
                                    onResetDefaults = { mainViewModel.resetSettings() },
                                    onSignOut = { signOutUser(credentialManager, scope) },
                                    onBack = { activeOverlay = ActiveOverlay.None }
                                )
                            }

                            is ActiveOverlay.AdminPanel -> {
                                AdminPanelScreen(
                                    isAdmin = isAdmin,
                                    currentUserRole = currentAdminRole,
                                    currentUserId = currentUserId,
                                    actorEmail = userEmail,
                                    platformConfig = platformConfig,
                                    economyConfig = adminEconomyConfig,
                                    usersState = adminUsersState,
                                    userRows = adminUserRows,
                                    roomsState = adminRoomsState,
                                    stagesState = adminStagesState,
                                    giftsState = adminGiftsState,
                                    coinTransactionsState = adminCoinTransactionsState,
                                    adminMembersState = adminMembersState,
                                    adminLogsState = adminLogsState,
                                    busyAction = adminBusy,
                                    onSaveGlobalConfig = { banner, xpMult, roomsEnabled, featured, notice ->
                                        adminViewModel.saveGlobalConfig(banner, xpMult, roomsEnabled, featured, notice)
                                    },
                                    onSaveEconomyConfig = { starter, win, part, chest, mult, giftXpPct ->
                                        adminViewModel.saveEconomyConfig(starter, win, part, chest, mult, giftXpPct)
                                    },
                                    onAdjustUserCoins = { targetUser, delta, reason ->
                                        adminViewModel.adjustUserCoins(targetUser, delta, reason)
                                    },
                                    onSaveGift = { giftId, name, emoji, cost, xp, effect, hex, duration, active ->
                                        adminViewModel.saveGift(giftId, name, emoji, cost, xp, effect, hex, duration, active)
                                    },
                                    onToggleGiftActive = { gift -> adminViewModel.toggleGiftActive(gift) },
                                    onDeleteGift = { gift -> adminViewModel.deleteGift(gift) },
                                    onSeedDefaultGifts = { adminViewModel.seedDefaultGifts() },
                                    onCloseRoom = { room -> adminViewModel.closeRoom(room) },
                                    onBlockUser = { user, reason -> adminViewModel.blockUser(user, reason) },
                                    onUnblockUser = { user -> adminViewModel.unblockUser(user) },
                                    onToggleUserRankingVisibility = { user -> adminViewModel.toggleUserRankingVisibility(user) },
                                    onToggleStageVisibility = { stage -> adminViewModel.toggleStageVisibility(stage) },
                                    onDeleteStage = { stage -> adminViewModel.deleteStage(stage) },
                                    onGrantCoAdmin = { uid, email, role -> adminViewModel.grantCoAdmin(uid, email, role) },
                                    onRevokeCoAdmin = { member -> adminViewModel.revokeCoAdmin(member) },
                                    onAssignUserRole = { user, targetRole, emailInput ->
                                        adminViewModel.assignUserRole(user, targetRole, emailInput)
                                    },
                                    onBack = { activeOverlay = ActiveOverlay.None }
                                )
                            }

                            is ActiveOverlay.VoiceLive -> {
                                VoiceLiveScreen(
                                    playerName = profile.nickname,
                                    onBack = { activeOverlay = ActiveOverlay.None }
                                )
                            }

                            is ActiveOverlay.Stage3D -> {
                                Stage3DScreen(
                                    profile = profile,
                                    currentUserId = currentUserId,
                                    presets = stagePresets,
                                    communityStages = communityStages,
                                    initialSceneMode = overlay.initialMode,
                                    defaultLightingTheme = settings.defaultStageLighting,
                                    defaultPedestalStyle = settings.defaultPedestalStyle,
                                    defaultAutoRotate = settings.stage3dAutoRotate,
                                    onSavePreset = { name, mode, theme, pedestal, yaw, pitch, zoom, avatar ->
                                        mainViewModel.saveStagePreset(name, mode, theme, pedestal, yaw, pitch, zoom, avatar)
                                    },
                                    onDeletePreset = { presetId ->
                                        mainViewModel.deleteStagePreset(presetId)
                                    },
                                    onPublishCommunityStage = { title, mode, theme, pedestal, avatar ->
                                        mainViewModel.publishCommunityStage(title, mode, theme, pedestal, avatar)
                                    },
                                    onCheerCommunityStage = { stageId ->
                                        mainViewModel.cheerCommunityStage(stageId)
                                    },
                                    onDeleteCommunityStage = { stageId ->
                                        mainViewModel.deleteCommunityStage(stageId)
                                    },
                                    onBack = { activeOverlay = ActiveOverlay.None }
                                )
                            }

                            is ActiveOverlay.LiveRoom -> {
                                LiveRoomHostContainer(
                                    roomId = overlay.roomId,
                                    currentUserId = currentUserId,
                                    profile = profile,
                                    economyConfig = economyConfig,
                                    activeGifts = activeGifts,
                                    isLiveDraw = false,
                                    initialMicMuted = settings.muteMicOnRoomJoin,
                                    onBack = { activeOverlay = ActiveOverlay.None },
                                    onLeaveNonHost = { room -> mainViewModel.leaveRoom(room) },
                                    onCloseRoom = {
                                        mainViewModel.closeRoom(overlay.roomId) {
                                            activeOverlay = ActiveOverlay.None
                                        }
                                    },
                                    onShowToast = { msg ->
                                        if (settings.roomAlertsEnabled) mainViewModel.showToast(msg)
                                    },
                                    onOpenLiveDraw = { code ->
                                        activeOverlay = ActiveOverlay.LiveDraw(overlay.roomId, code)
                                    },
                                    onLaunchQuickGame = { gameType ->
                                        activeOverlay = ActiveOverlay.QuickGame(gameType)
                                    },
                                    onLaunchVoiceLive = {
                                        activeOverlay = ActiveOverlay.VoiceLive
                                    },
                                    onLaunchStage3D = {
                                        activeOverlay = ActiveOverlay.Stage3D(StageSceneMode.ARENA_3D)
                                    },
                                    onFinishMatch = { gameType, score, won, summary ->
                                        mainViewModel.recordMatch(gameType, score, won, summary)
                                    }
                                )
                            }

                            is ActiveOverlay.LiveDraw -> {
                                LiveRoomHostContainer(
                                    roomId = overlay.roomId,
                                    currentUserId = currentUserId,
                                    profile = profile,
                                    economyConfig = economyConfig,
                                    activeGifts = activeGifts,
                                    isLiveDraw = true,
                                    initialMicMuted = settings.muteMicOnRoomJoin,
                                    onBack = { activeOverlay = ActiveOverlay.LiveRoom(overlay.roomId) },
                                    onLeaveNonHost = {},
                                    onCloseRoom = null,
                                    onShowToast = { msg ->
                                        if (settings.roomAlertsEnabled) mainViewModel.showToast(msg)
                                    },
                                    onOpenLiveDraw = {},
                                    onLaunchQuickGame = {},
                                    onLaunchVoiceLive = {},
                                    onLaunchStage3D = {},
                                    onFinishMatch = { gameType, score, won, summary ->
                                        mainViewModel.recordMatch(gameType, score, won, summary)
                                    }
                                )
                            }

                            is ActiveOverlay.QuickGame -> {
                                when (overlay.gameType) {
                                    GameType.DRAW_GUESS -> DrawGuessScreen(
                                        playerName = profile.nickname,
                                        onFinishGame = { score, won, summary ->
                                            mainViewModel.recordMatch(GameType.DRAW_GUESS, score, won, summary)
                                        },
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )

                                    GameType.WHO_SPY -> WhoSpyScreen(
                                        playerName = profile.nickname,
                                        playerAvatar = profile.toAvatarConfig(),
                                        onFinishGame = { score, won, summary ->
                                            mainViewModel.recordMatch(GameType.WHO_SPY, score, won, summary)
                                        },
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )

                                    GameType.SPACE_WEREWOLF -> SpaceWerewolfScreen(
                                        playerName = profile.nickname,
                                        playerAvatar = profile.toAvatarConfig(),
                                        onFinishGame = { score, won, summary ->
                                            mainViewModel.recordMatch(GameType.SPACE_WEREWOLF, score, won, summary)
                                        },
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )

                                    GameType.MIC_GRAB -> MicGrabScreen(
                                        playerName = profile.nickname,
                                        onFinishGame = { score, won, summary ->
                                            mainViewModel.recordMatch(GameType.MIC_GRAB, score, won, summary)
                                        },
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )

                                    GameType.SPEED_QUIZ, GameType.LOUNGE -> SpeedQuizScreen(
                                        playerName = profile.nickname,
                                        onFinishGame = { score, won, summary ->
                                            mainViewModel.recordMatch(GameType.SPEED_QUIZ, score, won, summary)
                                        },
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRoomHostContainer(
    roomId: String,
    currentUserId: String,
    profile: UserProfile,
    economyConfig: EconomyConfig,
    activeGifts: List<VirtualGift>,
    isLiveDraw: Boolean,
    initialMicMuted: Boolean,
    onBack: () -> Unit,
    onLeaveNonHost: (PartyRoom) -> Unit,
    onCloseRoom: (() -> Unit)?,
    onShowToast: (String) -> Unit,
    onOpenLiveDraw: (roomCode: String) -> Unit,
    onLaunchQuickGame: (GameType) -> Unit,
    onLaunchVoiceLive: () -> Unit,
    onLaunchStage3D: () -> Unit,
    onFinishMatch: (GameType, Int, Boolean, String) -> Unit
) {
    val roomViewModel: ActiveRoomViewModel = viewModel(
        key = "${currentUserId}_$roomId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ActiveRoomViewModel(PartyRepository(db), roomId, currentUserId)
            }
        }
    )

    val roomState by roomViewModel.roomState.collectAsStateWithLifecycle()
    val messagesState by roomViewModel.messagesState.collectAsStateWithLifecycle()
    val strokesState by roomViewModel.strokesState.collectAsStateWithLifecycle()
    val giftEvents by roomViewModel.giftEventsState.collectAsStateWithLifecycle()

    val room = (roomState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val strokes = (strokesState as? UiState.Success)?.data ?: emptyList()

    if (room == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Conectando à sala...", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
        }
        return
    }

    if (isLiveDraw) {
        DrawGuessScreen(
            playerName = profile.nickname,
            liveRoomCode = room.roomCode,
            remoteStrokes = strokes,
            remoteMessages = messages,
            onEmitRemoteStroke = { roundNum, colorHex, width, points ->
                roomViewModel.sendStroke(roundNum, colorHex, width, points)
            },
            onClearRemoteStrokes = { roomViewModel.clearStrokes() },
            onEmitRemoteGuess = { text ->
                roomViewModel.sendChat(profile.nickname, text, RoomMessageType.GUESS)
            },
            onFinishGame = { score, won, summary ->
                onFinishMatch(GameType.DRAW_GUESS, score, won, summary)
            },
            onBack = onBack
        )
    } else {
        LivePartyRoomScreen(
            room = room,
            profile = profile,
            messages = messages,
            activeGifts = activeGifts,
            giftEvents = giftEvents,
            onBack = {
                if (room.hostId != currentUserId) {
                    onLeaveNonHost(room)
                }
                onBack()
            },
            onSendMessage = { text, type ->
                roomViewModel.sendChat(profile.nickname, text, type)
            },
            onSendGift = { gift, recipientName ->
                roomViewModel.sendGift(profile, gift, recipientName, economyConfig) { result ->
                    result.onSuccess { ev ->
                        onShowToast("Você enviou ${ev.giftEmoji} ${ev.giftName} (+${ev.xpBonus} XP)!")
                    }.onFailure { err ->
                        onShowToast(err.message ?: "Não foi possível enviar o presente.")
                    }
                }
            },
            onUpdateSeatCount = { seats -> roomViewModel.updateSeats(seats) },
            onShowToast = onShowToast,
            onLaunchLiveDraw = {
                roomViewModel.switchGame(GameType.DRAW_GUESS, "Desenho ao vivo iniciado!")
                onOpenLiveDraw(room.roomCode)
            },
            onLaunchGame = { gameType ->
                roomViewModel.switchGame(gameType, "Rodada de ${gameType.label}!")
                onLaunchQuickGame(gameType)
            },
            onLaunchVoiceLive = onLaunchVoiceLive,
            onLaunchStage3D = onLaunchStage3D,
            onCloseRoom = onCloseRoom,
            initialMicMuted = initialMicMuted
        )
    }
}
