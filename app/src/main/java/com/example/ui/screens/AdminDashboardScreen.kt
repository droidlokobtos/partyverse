package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminUserRow
import com.example.data.PartyRoom
import com.example.data.PlatformConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.computeAdminDashboardMetrics
import com.example.data.filterAdminUserRows
import com.example.ui.components.LiveBadge
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

internal fun roleAccentColor(role: UserRole): Color = when (role) {
    UserRole.SUPER_ADMIN -> ArcadeGold
    UserRole.ADMIN -> ElectricViolet
    UserRole.MODERATOR -> NeonCyan
    UserRole.USER -> VictoryMint
}

@Composable
fun AdminDashboardScreen(
    currentUserId: String,
    currentUserRole: UserRole = UserRole.ADMIN,
    actorEmail: String?,
    platformConfig: PlatformConfig,
    usersState: UiState<List<UserProfile>>,
    userRows: List<AdminUserRow>,
    roomsState: UiState<List<PartyRoom>>,
    busyAction: Boolean = false,
    statusFilter: Int = 0,
    onChangeStatusFilter: (Int) -> Unit = {},
    onOpenRoomsTab: () -> Unit = {},
    onOpenGlobalTab: () -> Unit = {},
    onOpenEconomyForUser: (String) -> Unit = {},
    onRequestBlockUser: (AdminUserRow) -> Unit = {},
    onRequestUnblockUser: (AdminUserRow) -> Unit = {},
    onToggleRankingVisibility: (AdminUserRow) -> Unit = {},
    onRequestChangeRole: (AdminUserRow) -> Unit = {},
    onBack: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen"),
        containerColor = NightVoid,
        contentColor = Color.White,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AdminDashboardTopAppBar(
                actorEmail = actorEmail,
                currentRole = currentUserRole,
                busyAction = busyAction,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AdminDashboardOverviewContent(
                currentUserId = currentUserId,
                currentUserRole = currentUserRole,
                platformConfig = platformConfig,
                usersState = usersState,
                userRows = userRows,
                roomsState = roomsState,
                statusFilter = statusFilter,
                onChangeStatusFilter = onChangeStatusFilter,
                onOpenRoomsTab = onOpenRoomsTab,
                onOpenGlobalTab = onOpenGlobalTab,
                onOpenEconomyForUser = onOpenEconomyForUser,
                onRequestBlockUser = onRequestBlockUser,
                onRequestUnblockUser = onRequestUnblockUser,
                onToggleRankingVisibility = onToggleRankingVisibility,
                onRequestChangeRole = onRequestChangeRole
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardTopAppBar(
    actorEmail: String?,
    currentRole: UserRole = UserRole.ADMIN,
    busyAction: Boolean,
    onBack: () -> Unit
) {
    val roleAccent = roleAccentColor(currentRole)
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = NightVoid,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = roleAccent
        ),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("admin_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White
                )
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.admin_panel_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LiveBadge(
                        text = currentRole.shortBadge,
                        accent = roleAccent,
                        modifier = Modifier.testTag("admin_role_top_badge")
                    )
                }
                Text(
                    text = actorEmail?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.admin_panel_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        actions = {
            Box(
                modifier = Modifier.padding(end = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (busyAction) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = roleAccent
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = "Painel Administrativo (${currentRole.label})",
                        tint = roleAccent
                    )
                }
            }
        }
    )
}

@Composable
fun AdminDashboardOverviewContent(
    currentUserId: String,
    currentUserRole: UserRole = UserRole.ADMIN,
    platformConfig: PlatformConfig,
    usersState: UiState<List<UserProfile>>,
    userRows: List<AdminUserRow>,
    roomsState: UiState<List<PartyRoom>>,
    statusFilter: Int,
    onChangeStatusFilter: (Int) -> Unit,
    onOpenRoomsTab: () -> Unit,
    onOpenGlobalTab: () -> Unit,
    onOpenEconomyForUser: (String) -> Unit,
    onRequestBlockUser: (AdminUserRow) -> Unit,
    onRequestUnblockUser: (AdminUserRow) -> Unit,
    onToggleRankingVisibility: (AdminUserRow) -> Unit,
    onRequestChangeRole: (AdminUserRow) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val metrics = remember(usersState, userRows, roomsState) {
        computeAdminDashboardMetrics(
            usersState = usersState,
            userRows = userRows,
            roomsState = roomsState
        )
    }
    val filteredUsers = remember(userRows, searchQuery, statusFilter) {
        filterAdminUserRows(userRows, searchQuery, statusFilter)
    }
    val roleAccent = roleAccentColor(currentUserRole)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_dashboard_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section: Active Permission Tier Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = roleAccent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, roleAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_permission_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = roleAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Nível de Acesso: ${currentUserRole.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = roleAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = currentUserRole.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Section: Live Firestore Metric Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Visão Geral da Plataforma",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Dados em tempo real do Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FirestoreSyncChip(
                        isSyncing = metrics.isSyncing,
                        hasError = metrics.hasError
                    )
                }

                val usersValue = when {
                    metrics.isUsersLoading && metrics.totalUsers == 0 -> "..."
                    metrics.usersError != null && metrics.totalUsers == 0 -> "!"
                    else -> "${metrics.totalUsers}"
                }
                val usersSubtitle = when {
                    metrics.isUsersLoading && metrics.totalUsers == 0 -> "Sincronizando usuários..."
                    metrics.usersError != null && metrics.totalUsers == 0 -> "Erro ao ler coleção users"
                    else -> "${metrics.activeUsers} ativos • ${metrics.blockedUsers} bloqueados"
                }

                val roomsValue = when {
                    metrics.isRoomsLoading && metrics.activeRooms == 0 -> "..."
                    metrics.roomsError != null && metrics.activeRooms == 0 -> "!"
                    else -> "${metrics.activeRooms}"
                }
                val roomsSubtitle = when {
                    metrics.isRoomsLoading && metrics.activeRooms == 0 -> "Sincronizando salas..."
                    metrics.roomsError != null && metrics.activeRooms == 0 -> "Erro ao ler coleção rooms"
                    metrics.activeRooms == 0 -> "Nenhuma sala aberta agora"
                    else -> "${metrics.onlinePlayersInRooms} jogadores • ${metrics.roomsWithAvailableSpots} com vaga"
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useFourColumns = maxWidth >= 600.dp
                    if (useFourColumns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminMetricCard(
                                title = "Total de Usuários",
                                value = usersValue,
                                subtitle = usersSubtitle,
                                icon = Icons.Rounded.People,
                                accent = if (metrics.usersError != null && metrics.totalUsers == 0) AlertCoral else NeonCyan,
                                isLoading = metrics.isUsersLoading && metrics.totalUsers == 0,
                                onClick = { onChangeStatusFilter(0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_total_users")
                            )
                            AdminMetricCard(
                                title = "Salas Ativas",
                                value = roomsValue,
                                subtitle = roomsSubtitle,
                                icon = Icons.Rounded.MeetingRoom,
                                accent = if (metrics.roomsError != null && metrics.activeRooms == 0) AlertCoral else VictoryMint,
                                isLoading = metrics.isRoomsLoading && metrics.activeRooms == 0,
                                onClick = onOpenRoomsTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_active_rooms")
                            )
                            AdminMetricCard(
                                title = "Contas Bloqueadas",
                                value = "${metrics.blockedUsers}",
                                subtitle = if (metrics.blockedUsers == 0) "Comunidade saudável" else "Toque para filtrar",
                                icon = Icons.Rounded.Block,
                                accent = if (metrics.blockedUsers > 0) AlertCoral else NeonMagenta,
                                isLoading = false,
                                onClick = { onChangeStatusFilter(2) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_blocked_users")
                            )
                            AdminMetricCard(
                                title = "Evento Global",
                                value = "${platformConfig.effectiveXpMultiplier}x XP",
                                subtitle = if (platformConfig.roomsCreationEnabled) "Salas liberadas" else "Salas pausadas",
                                icon = Icons.Rounded.Bolt,
                                accent = ArcadeGold,
                                isLoading = false,
                                onClick = onOpenGlobalTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("metric_xp_event")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminMetricCard(
                                    title = "Total de Usuários",
                                    value = usersValue,
                                    subtitle = usersSubtitle,
                                    icon = Icons.Rounded.People,
                                    accent = if (metrics.usersError != null && metrics.totalUsers == 0) AlertCoral else NeonCyan,
                                    isLoading = metrics.isUsersLoading && metrics.totalUsers == 0,
                                    onClick = { onChangeStatusFilter(0) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_total_users")
                                )
                                AdminMetricCard(
                                    title = "Salas Ativas",
                                    value = roomsValue,
                                    subtitle = roomsSubtitle,
                                    icon = Icons.Rounded.MeetingRoom,
                                    accent = if (metrics.roomsError != null && metrics.activeRooms == 0) AlertCoral else VictoryMint,
                                    isLoading = metrics.isRoomsLoading && metrics.activeRooms == 0,
                                    onClick = onOpenRoomsTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_active_rooms")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AdminMetricCard(
                                    title = "Contas Bloqueadas",
                                    value = "${metrics.blockedUsers}",
                                    subtitle = if (metrics.blockedUsers == 0) "Comunidade saudável" else "Toque para filtrar",
                                    icon = Icons.Rounded.Block,
                                    accent = if (metrics.blockedUsers > 0) AlertCoral else NeonMagenta,
                                    isLoading = false,
                                    onClick = { onChangeStatusFilter(2) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_blocked_users")
                                )
                                AdminMetricCard(
                                    title = "Evento Global",
                                    value = "${platformConfig.effectiveXpMultiplier}x XP",
                                    subtitle = if (platformConfig.roomsCreationEnabled) "Salas liberadas" else "Salas pausadas",
                                    icon = Icons.Rounded.Bolt,
                                    accent = ArcadeGold,
                                    isLoading = false,
                                    onClick = onOpenGlobalTab,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_xp_event")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Material 3 User Management Table Card
        item {
            ElevatedCard(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_users_table_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gerenciamento de Usuários",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Tabela em tempo real com bloqueio instantâneo e controle de ranking",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiveBadge(text = "${filteredUsers.size}", accent = NeonCyan)
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                        placeholder = { Text("Filtrar por apelido ou UID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            Triple(0, "Todos (${metrics.totalUsers})", NeonCyan),
                            Triple(1, "Ativos (${metrics.activeUsers})", VictoryMint),
                            Triple(2, "Bloqueados (${metrics.blockedUsers})", AlertCoral)
                        )
                        items(filters) { (id, label, accent) ->
                            FilterChip(
                                selected = statusFilter == id,
                                onClick = { onChangeStatusFilter(id) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent
                                ),
                                modifier = Modifier.testTag("admin_user_filter_$id")
                            )
                        }
                    }

                    if (metrics.isUsersLoading && userRows.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NeonCyan)
                        }
                    } else if (filteredUsers.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = NightSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nenhum usuário corresponde ao filtro atual.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val tableScroll = rememberScrollState()
                            val minTableWidth = 740.dp
                            val effectiveWidth = if (maxWidth > minTableWidth) maxWidth else minTableWidth

                            Column(
                                modifier = Modifier
                                    .horizontalScroll(tableScroll)
                                    .width(effectiveWidth)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NightVoid.copy(alpha = 0.55f))
                                    .testTag("admin_users_data_table")
                            ) {
                                // Table Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NightSurfaceVariant.copy(alpha = 0.9f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "USUÁRIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(2.1f)
                                    )
                                    Text(
                                        text = "NÍVEL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    Text(
                                        text = "XP / MOEDAS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    Text(
                                        text = "STATUS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        text = "RANKING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                    Text(
                                        text = "BLOQUEIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.5f)
                                    )
                                }

                                // Table Rows
                                filteredUsers.forEachIndexed { index, user ->
                                    if (index > 0) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    }
                                    val isSelf = user.userId == currentUserId
                                    val canModerateTarget = !isSelf && currentUserRole.canModerateTarget(user.role)
                                    val targetRoleAccent = roleAccentColor(user.role)
                                    val rowTint = when {
                                        user.isBlocked -> AlertCoral.copy(alpha = 0.08f)
                                        index % 2 == 1 -> NightSurfaceVariant.copy(alpha = 0.25f)
                                        else -> Color.Transparent
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowTint)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("admin_user_row_${user.userId}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Column 1: User Avatar + Name + UID
                                        Row(
                                            modifier = Modifier
                                                .weight(2.1f)
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            PartyAvatar(config = user.avatar, size = 36.dp)
                                            Column {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = user.nickname,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isSelf) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = ArcadeGold.copy(alpha = 0.2f)
                                                        ) {
                                                            Text(
                                                                text = "VOCÊ",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = ArcadeGold,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "UID: ${user.userId.take(10)}…",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                user.blocked?.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                                                    Text(
                                                        text = reason,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = AlertCoral,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Column 2: Permission Role (editable by SuperAdmin)
                                        Box(
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .padding(end = 6.dp)
                                        ) {
                                            if (currentUserRole.canManageRoles && !isSelf) {
                                                OutlinedButton(
                                                    onClick = { onRequestChangeRole(user) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, targetRoleAccent.copy(alpha = 0.65f)),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = targetRoleAccent),
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("admin_role_btn_${user.userId}")
                                                ) {
                                                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = user.role.shortBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1
                                                    )
                                                }
                                            } else {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = targetRoleAccent.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.dp, targetRoleAccent.copy(alpha = 0.45f))
                                                ) {
                                                    Text(
                                                        text = user.role.shortBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = targetRoleAccent,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // Column 3: Level / XP / Coins
                                        Column(
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .let { mod ->
                                                    if (currentUserRole.canManageEconomyAndGifts) {
                                                        mod.clickable { onOpenEconomyForUser(user.userId) }
                                                    } else mod
                                                }
                                        ) {
                                            Text(
                                                text = "Nível ${user.level}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${user.xp} XP • ${user.coins} 🪙",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ArcadeGold,
                                                maxLines = 1
                                            )
                                        }

                                        // Column 4: Status Pill
                                        Box(modifier = Modifier.weight(1.1f)) {
                                            val statusColor = if (user.isBlocked) AlertCoral else VictoryMint
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = statusColor.copy(alpha = 0.18f),
                                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (user.isBlocked) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = statusColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = if (user.isBlocked) "Bloqueado" else "Ativo",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = statusColor
                                                    )
                                                }
                                            }
                                        }

                                        // Column 5: Ranking Visibility Action
                                        Box(modifier = Modifier.weight(0.95f)) {
                                            val isVisible = user.publicLeaderboard
                                            if (isVisible != null) {
                                                OutlinedButton(
                                                    onClick = { onToggleRankingVisibility(user) },
                                                    enabled = canModerateTarget,
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.height(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                        contentDescription = if (isVisible) "Ocultar do ranking" else "Exibir no ranking",
                                                        tint = when {
                                                            !canModerateTarget -> Color.Gray
                                                            isVisible -> NeonCyan
                                                            else -> AlertCoral
                                                        },
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        // Column 6: Block / Unblock Action Button
                                        Box(modifier = Modifier.weight(1.5f)) {
                                            if (user.isBlocked) {
                                                FilledTonalButton(
                                                    onClick = { onRequestUnblockUser(user) },
                                                    enabled = canModerateTarget,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = VictoryMint.copy(alpha = 0.22f),
                                                        contentColor = VictoryMint,
                                                        disabledContainerColor = NightSurfaceVariant.copy(alpha = 0.5f),
                                                        disabledContentColor = Color.Gray
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("admin_unblock_btn_${user.userId}")
                                                ) {
                                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (!canModerateTarget) "Protegido" else "Desbloquear",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1
                                                    )
                                                }
                                            } else {
                                                FilledTonalButton(
                                                    onClick = { onRequestBlockUser(user) },
                                                    enabled = canModerateTarget,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = AlertCoral.copy(alpha = 0.22f),
                                                        contentColor = AlertCoral,
                                                        disabledContainerColor = NightSurfaceVariant.copy(alpha = 0.5f),
                                                        disabledContentColor = Color.Gray
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("admin_block_btn_${user.userId}")
                                                ) {
                                                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (!canModerateTarget) "Protegido" else "Bloquear",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1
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
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun FirestoreSyncChip(
    isSyncing: Boolean,
    hasError: Boolean
) {
    val accent = when {
        hasError -> AlertCoral
        isSyncing -> ArcadeGold
        else -> VictoryMint
    }
    val label = when {
        hasError -> "Falha Sync"
        isSyncing -> "Sincronizando"
        else -> "Firestore Live"
    }
    val icon = when {
        hasError -> Icons.Rounded.WarningAmber
        isSyncing -> Icons.Rounded.CloudSync
        else -> Icons.Rounded.CloudDone
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.22f), NightSurface.copy(alpha = 0.96f))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = accent
                    )
                } else {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
