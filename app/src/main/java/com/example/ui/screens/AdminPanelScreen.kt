package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminAuditLog
import com.example.data.AdminMember
import com.example.data.AdminUserRow
import com.example.data.CoinTransaction
import com.example.data.CommunityStage
import com.example.data.EconomyConfig
import com.example.data.GameType
import com.example.data.GiftEffectType
import com.example.data.GiftEvent
import com.example.data.PRIMARY_ADMIN_EMAIL
import com.example.data.PartyRoom
import com.example.data.PlatformConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VirtualGift
import com.example.ui.components.GiftEffectOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    currentUserId: String,
    actorEmail: String?,
    platformConfig: PlatformConfig,
    economyConfig: EconomyConfig,
    usersState: UiState<List<UserProfile>>,
    userRows: List<AdminUserRow>,
    roomsState: UiState<List<PartyRoom>>,
    stagesState: UiState<List<CommunityStage>>,
    giftsState: UiState<List<VirtualGift>>,
    coinTransactionsState: UiState<List<CoinTransaction>>,
    adminMembersState: UiState<List<AdminMember>>,
    adminLogsState: UiState<List<AdminAuditLog>>,
    busyAction: Boolean,
    onSaveGlobalConfig: (
        announcementBanner: String,
        xpMultiplier: Int,
        roomsCreationEnabled: Boolean,
        featuredGameType: GameType,
        maintenanceNotice: String
    ) -> Unit,
    onSaveEconomyConfig: (
        starterCoins: Long,
        winCoinsReward: Long,
        participationCoinsReward: Long,
        chestCostCoins: Long,
        coinsMultiplier: Int,
        giftXpBonusPct: Int
    ) -> Unit,
    onAdjustUserCoins: (user: AdminUserRow, delta: Long, reason: String) -> Unit,
    onSaveGift: (
        giftId: String?,
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean
    ) -> Unit,
    onToggleGiftActive: (VirtualGift) -> Unit,
    onDeleteGift: (VirtualGift) -> Unit,
    onSeedDefaultGifts: () -> Unit,
    onCloseRoom: (PartyRoom) -> Unit,
    onBlockUser: (AdminUserRow, String) -> Unit,
    onUnblockUser: (AdminUserRow) -> Unit,
    onToggleUserRankingVisibility: (AdminUserRow) -> Unit,
    onToggleStageVisibility: (CommunityStage) -> Unit,
    onDeleteStage: (CommunityStage) -> Unit,
    onGrantCoAdmin: (uid: String, email: String) -> Unit,
    onRevokeCoAdmin: (AdminMember) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = NightVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.6f)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = AlertCoral, modifier = Modifier.size(44.dp))
                        Text("Acesso restrito", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text(
                            "Somente contas verificadas pela administração podem abrir este painel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onBack, modifier = Modifier.height(48.dp)) {
                            Text("Voltar")
                        }
                    }
                }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var userStatusFilter by remember { mutableIntStateOf(0) }
    var preselectedEconomyUserId by remember { mutableStateOf<String?>(null) }
    var roomPendingClose by remember { mutableStateOf<PartyRoom?>(null) }
    var stagePendingDelete by remember { mutableStateOf<CommunityStage?>(null) }
    var giftPendingDelete by remember { mutableStateOf<VirtualGift?>(null) }
    var userPendingBlock by remember { mutableStateOf<AdminUserRow?>(null) }
    var userPendingUnblock by remember { mutableStateOf<AdminUserRow?>(null) }
    var blockReasonInput by remember { mutableStateOf("Violação das regras da comunidade") }
    var previewGiftEvent by remember { mutableStateOf<GiftEvent?>(null) }

    val rooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val stages = (stagesState as? UiState.Success)?.data ?: emptyList()
    val gifts = (giftsState as? UiState.Success)?.data ?: emptyList()
    val admins = (adminMembersState as? UiState.Success)?.data ?: emptyList()
    val logs = (adminLogsState as? UiState.Success)?.data ?: emptyList()

    val tabTitles = listOf(
        "Dashboard",
        "Economia",
        "Presentes (${gifts.size})",
        "Salas (${rooms.size})",
        "Config Global",
        "Palcos 3D (${stages.size})",
        "Equipe & Logs"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid)
            .testTag("admin_panel_screen")
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NightVoid,
            contentColor = Color.White,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(modifier = Modifier.background(NightVoid)) {
                    AdminDashboardTopAppBar(
                        actorEmail = actorEmail,
                        busyAction = busyAction,
                        onBack = onBack
                    )
                    ScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        edgePadding = 12.dp,
                        containerColor = NightSurface,
                        contentColor = ArcadeGold,
                        indicator = { positions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                                color = ArcadeGold
                            )
                        }
                    ) {
                        tabTitles.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                selectedContentColor = ArcadeGold,
                                unselectedContentColor = Color(0xFF9C94C4),
                                modifier = Modifier.testTag("admin_tab_$index")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> AdminDashboardOverviewContent(
                        currentUserId = currentUserId,
                        platformConfig = platformConfig,
                        usersState = usersState,
                        userRows = userRows,
                        roomsState = roomsState,
                        statusFilter = userStatusFilter,
                        onChangeStatusFilter = { userStatusFilter = it },
                        onOpenRoomsTab = { selectedTab = 3 },
                        onOpenGlobalTab = { selectedTab = 4 },
                        onOpenEconomyForUser = { uid ->
                            preselectedEconomyUserId = uid
                            selectedTab = 1
                        },
                        onRequestBlockUser = { user ->
                            blockReasonInput = "Violação das regras da comunidade"
                            userPendingBlock = user
                        },
                        onRequestUnblockUser = { user -> userPendingUnblock = user },
                        onToggleRankingVisibility = onToggleUserRankingVisibility
                    )

                    1 -> AdminEconomyTab(
                        economyConfig = economyConfig,
                        userRows = userRows,
                        coinTransactionsState = coinTransactionsState,
                        preselectedUserId = preselectedEconomyUserId,
                        busyAction = busyAction,
                        onSaveEconomyConfig = onSaveEconomyConfig,
                        onAdjustUserCoins = onAdjustUserCoins
                    )

                    2 -> AdminGiftsTab(
                        giftsState = giftsState,
                        busyAction = busyAction,
                        onSaveGift = onSaveGift,
                        onToggleGiftActive = onToggleGiftActive,
                        onDeleteGift = { gift -> giftPendingDelete = gift },
                        onSeedDefaultGifts = onSeedDefaultGifts,
                        onPreviewEffect = { previewEvent -> previewGiftEvent = previewEvent }
                    )

                    3 -> AdminRoomsTab(
                        roomsState = roomsState,
                        onRequestCloseRoom = { roomPendingClose = it }
                    )

                    4 -> AdminGlobalConfigTab(
                        platformConfig = platformConfig,
                        busyAction = busyAction,
                        onSave = onSaveGlobalConfig
                    )

                    5 -> AdminStagesModerationTab(
                        stagesState = stagesState,
                        onToggleStageVisibility = onToggleStageVisibility,
                        onRequestDeleteStage = { stagePendingDelete = it }
                    )

                    else -> AdminTeamAndLogsTab(
                        admins = admins,
                        logs = logs,
                        busyAction = busyAction,
                        onGrantCoAdmin = onGrantCoAdmin,
                        onRevokeCoAdmin = onRevokeCoAdmin
                    )
                }
            }
        }

        GiftEffectOverlay(
            event = previewGiftEvent,
            onFinished = { previewGiftEvent = null }
        )
    }

    // Confirm User Block Dialog
    userPendingBlock?.let { targetUser ->
        AlertDialog(
            onDismissRequest = { userPendingBlock = null },
            containerColor = NightSurface,
            icon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = AlertCoral) },
            title = { Text("Bloquear ${targetUser.nickname}?", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "A conta ficará suspensa em tempo real e impedida de abrir salas, enviar mensagens ou publicar palcos 3D.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = blockReasonInput,
                        onValueChange = { if (it.length <= 160) blockReasonInput = it },
                        label = { Text("Motivo do bloqueio") },
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_block_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = blockReasonInput
                        userPendingBlock = null
                        onBlockUser(targetUser, reason)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_confirm_block_btn")
                ) {
                    Text("Bloquear Conta")
                }
            },
            dismissButton = {
                TextButton(onClick = { userPendingBlock = null }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }

    // Confirm User Unblock Dialog
    userPendingUnblock?.let { targetUser ->
        AlertDialog(
            onDismissRequest = { userPendingUnblock = null },
            containerColor = NightSurface,
            icon = { Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = VictoryMint) },
            title = { Text("Desbloquear ${targetUser.nickname}?", color = Color.White) },
            text = {
                Text(
                    "O jogador voltará a ter acesso completo às salas ao vivo, chat e publicações.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        userPendingUnblock = null
                        onUnblockUser(targetUser)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryMint, contentColor = NightVoid),
                    modifier = Modifier.testTag("admin_confirm_unblock_btn")
                ) {
                    Text("Desbloquear")
                }
            },
            dismissButton = {
                TextButton(onClick = { userPendingUnblock = null }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }

    roomPendingClose?.let { targetRoom ->
        AlertDialog(
            onDismissRequest = { roomPendingClose = null },
            containerColor = NightSurface,
            title = { Text("Encerrar sala pela moderação?", color = Color.White) },
            text = {
                Text(
                    "A sala \"${targetRoom.title}\" (#${targetRoom.roomCode}) será encerrada imediatamente e a ação será registrada nos logs de auditoria.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomPendingClose = null
                        onCloseRoom(targetRoom)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White)
                ) {
                    Text("Encerrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { roomPendingClose = null }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }

    stagePendingDelete?.let { targetStage ->
        AlertDialog(
            onDismissRequest = { stagePendingDelete = null },
            containerColor = NightSurface,
            title = { Text("Remover palco 3D?", color = Color.White) },
            text = {
                Text(
                    "O palco \"${targetStage.title}\" de ${targetStage.authorName} será removido permanentemente da nuvem.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        stagePendingDelete = null
                        onDeleteStage(targetStage)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { stagePendingDelete = null }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }

    giftPendingDelete?.let { targetGift ->
        AlertDialog(
            onDismissRequest = { giftPendingDelete = null },
            containerColor = NightSurface,
            title = { Text("Excluir presente ${targetGift.emoji}?", color = Color.White) },
            text = {
                Text(
                    "O presente \"${targetGift.name}\" será removido do catálogo da economia.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        giftPendingDelete = null
                        onDeleteGift(targetGift)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White)
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(onClick = { giftPendingDelete = null }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }
}



@Composable
private fun AdminGlobalConfigTab(
    platformConfig: PlatformConfig,
    busyAction: Boolean,
    onSave: (String, Int, Boolean, GameType, String) -> Unit
) {
    var bannerText by remember { mutableStateOf(platformConfig.announcementBanner) }
    var doubleXp by remember { mutableStateOf(platformConfig.effectiveXpMultiplier >= 2) }
    var roomsEnabled by remember { mutableStateOf(platformConfig.roomsCreationEnabled) }
    var featuredGame by remember { mutableStateOf(platformConfig.parsedFeaturedGame) }
    var maintenanceText by remember { mutableStateOf(platformConfig.maintenanceNotice) }

    LaunchedEffect(platformConfig) {
        bannerText = platformConfig.announcementBanner
        doubleXp = platformConfig.effectiveXpMultiplier >= 2
        roomsEnabled = platformConfig.roomsCreationEnabled
        featuredGame = platformConfig.parsedFeaturedGame
        maintenanceText = platformConfig.maintenanceNotice
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = NeonCyan)
                        Text("Eventos e Anúncio Global", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    OutlinedTextField(
                        value = bannerText,
                        onValueChange = { if (it.length <= 140) bannerText = it },
                        label = { Text("Faixa de anúncio na Home (0-140)") },
                        placeholder = { Text("Ex: Happy Hour 2x XP ativo até meia-noite!") },
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_banner_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = listOf(
                            "Happy Hour 2x XP ativo agora!",
                            "Torneio Pegue o Mic ao vivo!",
                            ""
                        )
                        items(presets) { preset ->
                            FilterChip(
                                selected = bannerText == preset,
                                onClick = { bannerText = preset },
                                label = { Text(if (preset.isEmpty()) "Limpar faixa" else preset.take(22) + "…") }
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                                Text("Happy Hour 2x XP", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Text(
                                "Dobra o XP ganho por todos os jogadores ao fim das partidas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = doubleXp,
                            onCheckedChange = { doubleXp = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = NightVoid, checkedTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("admin_double_xp_switch")
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = VictoryMint, modifier = Modifier.size(18.dp))
                                Text("Permitir Criação de Salas", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Text(
                                "Desative para pausar abertura de novas salas durante manutenção",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = roomsEnabled,
                            onCheckedChange = { roomsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = NightVoid, checkedTrackColor = VictoryMint),
                            modifier = Modifier.testTag("admin_rooms_enabled_switch")
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Text("Modo em destaque na festa:", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GameType.entries) { game ->
                            FilterChip(
                                selected = featuredGame == game,
                                onClick = { featuredGame = game },
                                label = { Text(game.shortLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.28f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = maintenanceText,
                        onValueChange = { if (it.length <= 140) maintenanceText = it },
                        label = { Text("Nota de status / manutenção (opcional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSave(
                                bannerText,
                                if (doubleXp) 2 else 1,
                                roomsEnabled,
                                featuredGame,
                                maintenanceText
                            )
                        },
                        enabled = !busyAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_config_btn")
                    ) {
                        Text("Salvar Configuração Global", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRoomsTab(
    roomsState: UiState<List<PartyRoom>>,
    onRequestCloseRoom: (PartyRoom) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val rooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val filtered = remember(rooms, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) rooms
        else rooms.filter {
            it.title.lowercase().contains(q) ||
                it.hostName.lowercase().contains(q) ||
                it.roomCode.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                placeholder = { Text("Buscar por sala, código #PV ou host") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (roomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }
            is UiState.Error -> item {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Text(roomsState.message, color = AlertCoral, modifier = Modifier.padding(16.dp))
                }
            }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item {
                        GlassCard(borderColor = NeonCyan.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Nenhuma sala encontrada no Firestore.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { room ->
                        GlassCard(
                            borderColor = NeonCyan.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LiveBadge(text = room.parsedGameType.shortLabel.uppercase(), accent = NeonCyan)
                                        Text("#${room.roomCode}", style = MaterialTheme.typography.labelMedium, color = ArcadeGold)
                                    }
                                    Text(room.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "Host: ${room.hostName} • ${room.currentPlayerCount}/${room.capacity} jogadores",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                OutlinedButton(
                                    onClick = { onRequestCloseRoom(room) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Encerrar")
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
private fun AdminStagesModerationTab(
    stagesState: UiState<List<CommunityStage>>,
    onToggleStageVisibility: (CommunityStage) -> Unit,
    onRequestDeleteStage: (CommunityStage) -> Unit
) {
    val stages = (stagesState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (stagesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonMagenta)
                }
            }
            is UiState.Error -> item {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Text(stagesState.message, color = AlertCoral, modifier = Modifier.padding(16.dp))
                }
            }
            is UiState.Success -> {
                if (stages.isEmpty()) {
                    item {
                        GlassCard(borderColor = NeonMagenta.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                            Text("Nenhum palco 3D publicado.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                        }
                    }
                } else {
                    items(stages, key = { it.id }) { stage ->
                        GlassCard(
                            borderColor = if (stage.publicShowcase) NeonMagenta.copy(alpha = 0.4f) else AlertCoral.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stage.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "Por ${stage.authorName} • ${stage.cheersCount} aplausos • ${if (stage.publicShowcase) "Visível" else "Oculto"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    NeonStatPill(Icons.Rounded.Security, stage.parsedSceneMode.label, NeonCyan)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onToggleStageVisibility(stage) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (stage.publicShowcase) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (stage.publicShowcase) "Ocultar" else "Exibir")
                                    }
                                    OutlinedButton(
                                        onClick = { onRequestDeleteStage(stage) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteForever, contentDescription = "Remover", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Excluir")
                                    }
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
private fun AdminTeamAndLogsTab(
    admins: List<AdminMember>,
    logs: List<AdminAuditLog>,
    busyAction: Boolean,
    onGrantCoAdmin: (uid: String, email: String) -> Unit,
    onRevokeCoAdmin: (AdminMember) -> Unit
) {
    var targetUid by remember { mutableStateOf("") }
    var targetEmail by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = ArcadeGold.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = ArcadeGold)
                        Text("Delegar Co-Admin", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    OutlinedTextField(
                        value = targetUid,
                        onValueChange = { targetUid = it },
                        label = { Text("Firebase Auth UID do usuário") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_grant_uid_input")
                    )
                    OutlinedTextField(
                        value = targetEmail,
                        onValueChange = { targetEmail = it },
                        label = { Text("E-mail Google do usuário") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_grant_email_input")
                    )
                    Button(
                        onClick = {
                            onGrantCoAdmin(targetUid, targetEmail)
                            targetUid = ""
                            targetEmail = ""
                        },
                        enabled = !busyAction && targetUid.isNotBlank() && targetEmail.contains("@"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_grant_btn")
                    ) {
                        Text("Conceder Acesso Admin")
                    }
                }
            }
        }

        item {
            GlassCard(borderColor = NeonCyan.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Administrador Principal", style = MaterialTheme.typography.titleSmall, color = ArcadeGold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(PRIMARY_ADMIN_EMAIL, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                        LiveBadge(text = "OWNER", accent = ArcadeGold)
                    }
                }
            }
        }

        items(admins, key = { it.userId }) { member ->
            GlassCard(borderColor = ElectricViolet.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.email, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("UID: ${member.userId.take(18)}…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = { onRevokeCoAdmin(member) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Revogar")
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = NeonCyan)
                Text("Registros de Auditoria Imutáveis", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
        }

        if (logs.isEmpty()) {
            item {
                GlassCard(borderColor = Color.White.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text("Nenhuma ação administrativa registrada ainda.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(logs, key = { it.id }) { log ->
                val dateLabel = log.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Agora"
                GlassCard(borderColor = NeonCyan.copy(alpha = 0.25f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiveBadge(text = log.parsedAction.label, accent = NeonCyan)
                            Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = ArcadeGold)
                        }
                        Text(log.details, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text(
                            "Por ${log.actorEmail} • Alvo: ${log.targetId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
