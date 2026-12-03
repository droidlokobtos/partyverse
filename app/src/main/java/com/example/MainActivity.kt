package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.material3.Surface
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
import com.example.auth.configureAppCheck
import com.example.config.PartyVerseRemoteConfig
import com.example.auth.signOutUser
import com.example.data.GameType
import com.example.data.PartyRepository
import com.example.data.PartyPreferencesRepository
import com.example.data.RoomMessageType
import com.example.data.StageSceneMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DrawGuessScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LivePartyRoomScreen
import com.example.ui.screens.MicGrabScreen
import com.example.ui.screens.ProfileAvatarScreen
import com.example.ui.screens.RankingScreen
import com.example.ui.screens.RoomsDirectoryScreen
import com.example.ui.screens.SpaceWerewolfScreen
import com.example.ui.screens.SpeedQuizScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.Stage3DScreen
import com.example.ui.screens.VoiceLiveScreen
import com.example.ui.screens.WhoSpyScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.PartyVerseTheme
import com.example.viewmodel.ActiveRoomViewModel
import com.example.viewmodel.PartyMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var remoteConfigRevision by mutableIntStateOf(0)
    private var remoteConfigRegistration: com.google.firebase.remoteconfig.ConfigUpdateListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        remoteConfigRegistration = PartyVerseRemoteConfig.initialize {
            runOnUiThread { remoteConfigRevision++ }
        }
        enableEdgeToEdge()
        setContent {
            PartyVerseTheme {
                PartyVerseRoot(remoteConfigRevision = remoteConfigRevision)
            }
        }
    }

    override fun onDestroy() {
        remoteConfigRegistration?.remove()
        remoteConfigRegistration = null
        super.onDestroy()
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
    data object VoiceLive : ActiveOverlay
    data class Stage3D(val initialMode: StageSceneMode = StageSceneMode.AVATAR_3D) : ActiveOverlay
    data class LiveRoom(val roomId: String) : ActiveOverlay
    data class LiveDraw(val roomId: String, val roomCode: String) : ActiveOverlay
    data class QuickGame(val gameType: GameType) : ActiveOverlay
}

@Composable
private fun PartyVerseRoot(remoteConfigRevision: Int) {
    val announcement = remember(remoteConfigRevision) {
        PartyVerseRemoteConfig.announcement()
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (announcement.enabled && announcement.message.isNotBlank()) {
            Surface(
                color = NightSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (announcement.title.isNotBlank()) {
                        Text(
                            text = announcement.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                    }
                    Text(
                        text = announcement.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            } else {
                val uid = user.uid
                val defaultName = user.displayName?.take(20) ?: "Player"
                key(uid) {
                    PartyAppShell(currentUserId = uid, defaultDisplayName = defaultName)
                }
            }
        }
    }
}
@Composable
private fun PartyAppShell(
    currentUserId: String,
    defaultDisplayName: String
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
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                    preferences = PartyPreferencesRepository(app)
                )
            }
        }
    )

    val profileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val roomsState by mainViewModel.openRooms.collectAsStateWithLifecycle()
    val leaderboardState by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val historyState by mainViewModel.matchHistory.collectAsStateWithLifecycle()
    val stagePresetsState by mainViewModel.stagePresets.collectAsStateWithLifecycle()
    val communityStagesState by mainViewModel.communityStages.collectAsStateWithLifecycle()
    val toastMessage by mainViewModel.toastMessage.collectAsStateWithLifecycle()
    val chestBanner by mainViewModel.lastChestBanner.collectAsStateWithLifecycle()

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

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }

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
                                        onQuickPlay = { gameType ->
                                            activeOverlay = ActiveOverlay.QuickGame(gameType)
                                        },
                                        onCreateRoom = { title, gameType ->
                                            mainViewModel.createRoom(title, gameType) { room ->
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
                                        onCreateRoom = { title, gameType ->
                                            mainViewModel.createRoom(title, gameType) { room ->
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
                                        matchHistory = matchHistory
                                    )

                                    3 -> ProfileAvatarScreen(
                                        profile = profile,
                                        chestBanner = chestBanner,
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
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        },
                                        onOpenSettings = { activeOverlay = ActiveOverlay.Settings }
                                    )
                                }
                            }

                            is ActiveOverlay.Settings -> {
                                SettingsScreen(
                                    settings = settings,
                                    onToggleSound = { mainViewModel.updateSoundEnabled(it) },
                                    onToggleHaptics = { mainViewModel.updateHapticsEnabled(it) },
                                    onToggleMuteMicOnJoin = { mainViewModel.updateMuteMicOnJoin(it) },
                                    onToggleRoomAlerts = { mainViewModel.updateRoomAlerts(it) },
                                    onToggleStage3dAutoRotate = { mainViewModel.updateStage3dAutoRotate(it) },
                                    onTogglePublicLeaderboard = { mainViewModel.updatePublicLeaderboard(it) },
                                    onResetDefaults = { mainViewModel.resetSettings() },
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
                                    isLiveDraw = false,
                                    onBack = { activeOverlay = ActiveOverlay.None },
                                    onShowToast = { msg -> mainViewModel.showToast(msg) },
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
                                    isLiveDraw = true,
                                    onBack = { activeOverlay = ActiveOverlay.LiveRoom(overlay.roomId) },
                                    onShowToast = { msg -> mainViewModel.showToast(msg) },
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
    isLiveDraw: Boolean,
    onBack: () -> Unit,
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
            onBack = onBack,
            onSendMessage = { text, type ->
                roomViewModel.sendChat(profile.nickname, text, type)
            },
            onSelectSeat = { seatIndex ->
                roomViewModel.updateSeat(seatIndex) { message -> onShowToast(message) }
            },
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
            onLaunchStage3D = onLaunchStage3D
        )
    }
}
