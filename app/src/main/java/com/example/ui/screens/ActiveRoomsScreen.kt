package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.data.GameType
import com.example.data.PartyRoom
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.data.filterActiveRooms
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonEqualizerBanner
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@Composable
fun RoomsDirectoryScreen(
    roomsState: UiState<List<PartyRoom>>,
    currentUserId: String,
    onRetry: () -> Unit,
    onQuickMatch: (GameType?) -> Unit,
    onCreateRoom: (title: String, gameType: GameType, maxPlayers: Int) -> Unit,
    onJoinRoom: (PartyRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var showCode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGameFilter by remember { mutableStateOf<GameType?>(null) }
    var onlyAvailableSpots by remember { mutableStateOf(false) }

    val allRooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val filteredRooms = remember(allRooms, searchQuery, selectedGameFilter, onlyAvailableSpots) {
        filterActiveRooms(
            rooms = allRooms,
            query = searchQuery,
            selectedGame = selectedGameFilter,
            onlyAvailableSpots = onlyAvailableSpots
        )
    }

    val totalPlayersOnline = remember(allRooms) { allRooms.sumOf { it.currentPlayerCount } }
    val roomsWithSpots = remember(allRooms) { allRooms.count { !it.isFull } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("active_rooms_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Firestore Directory Header & Metrics Strip
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ElectricViolet.copy(alpha = 0.25f), NeonCyan.copy(alpha = 0.12f))
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Salas de Jogos Ativas",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Sincronizadas em tempo real com o Firestore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiveBadge(text = "AO VIVO", accent = VictoryMint)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonStatPill(
                            icon = Icons.Rounded.SportsEsports,
                            label = "${allRooms.size} salas",
                            accent = NeonCyan
                        )
                        NeonStatPill(
                            icon = Icons.Rounded.People,
                            label = "$totalPlayersOnline jogadores",
                            accent = ArcadeGold
                        )
                        NeonStatPill(
                            icon = Icons.Rounded.Groups,
                            label = "$roomsWithSpots com vaga",
                            accent = VictoryMint
                        )
                    }
                }
            }
        }

        // Quick Match, Create Room & Join by Code Primary Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        PartySoundEngine.playTap()
                        onQuickMatch(selectedGameFilter)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryMint, contentColor = NightVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("rooms_quick_match_btn")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rápida", maxLines = 1)
                }
                Button(
                    onClick = {
                        PartySoundEngine.playTap()
                        showCreate = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NightVoid),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("lounge_create_room_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Criar", maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NightSurfaceVariant,
                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            PartySoundEngine.playTap()
                            showCode = true
                        }
                        .testTag("lounge_join_code_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                        Text("Código", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

        // Search & Game Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { if (it.length <= 40) searchQuery = it },
                    placeholder = { Text("Buscar por nome da sala, jogo ou código...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan)
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = searchQuery.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rooms_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGameFilter == null && !onlyAvailableSpots,
                            onClick = {
                                selectedGameFilter = null
                                onlyAvailableSpots = false
                                PartySoundEngine.playTap()
                            },
                            label = { Text("Todos (${allRooms.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("rooms_filter_all")
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyAvailableSpots,
                            onClick = {
                                onlyAvailableSpots = !onlyAvailableSpots
                                PartySoundEngine.playTap()
                            },
                            label = { Text("Com vagas") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VictoryMint.copy(alpha = 0.22f),
                                selectedLabelColor = VictoryMint
                            ),
                            modifier = Modifier.testTag("rooms_filter_spots")
                        )
                    }
                    items(GameType.entries) { gameType ->
                        val count = allRooms.count { it.parsedGameType == gameType }
                        val accent = gameAccentColor(gameType)
                        FilterChip(
                            selected = selectedGameFilter == gameType,
                            onClick = {
                                selectedGameFilter = if (selectedGameFilter == gameType) null else gameType
                                PartySoundEngine.playTap()
                            },
                            label = {
                                Text(if (count > 0) "${gameType.shortLabel} ($count)" else gameType.shortLabel)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent
                            ),
                            modifier = Modifier.testTag("rooms_filter_${gameType.name}")
                        )
                    }
                }
            }
        }

        // State-Driven Firestore Rooms Feed
        when (roomsState) {
            is UiState.Loading -> {
                item {
                    GlassCard(
                        borderColor = NeonCyan.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                color = NeonCyan,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text("Carregando salas ao vivo...", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "Consultando as partidas ativas no Firestore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            is UiState.Error -> {
                item {
                    GlassCard(
                        borderColor = AlertCoral.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AlertCoral)
                                Text("Não foi possível listar as salas", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            }
                            Text(
                                text = roomsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = NightVoid),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rooms_retry_btn")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Tentar novamente")
                            }
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (allRooms.isEmpty()) {
                    item {
                        GlassCard(
                            borderColor = ElectricViolet.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NeonEqualizerBanner(active = true, modifier = Modifier.height(80.dp))
                                Text("Nenhuma sala ativa no momento", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(
                                    "Abra a primeira sala de festa ou mini-jogo e convide amigos usando o código da sala.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (filteredRooms.isEmpty()) {
                    item {
                        GlassCard(
                            borderColor = ArcadeGold.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Nenhuma sala encontrada para esse filtro", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedGameFilter = null
                                        onlyAvailableSpots = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Limpar filtros")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredRooms, key = { it.id }) { room ->
                        ActiveRoomCard(
                            room = room,
                            isMember = currentUserId in room.memberUids,
                            onJoinRoom = {
                                PartySoundEngine.playTap()
                                onJoinRoom(room)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateRoomDialog(
            initialGame = selectedGameFilter ?: GameType.LOUNGE,
            onDismiss = { showCreate = false },
            onConfirm = { title, type, maxPlayers ->
                showCreate = false
                onCreateRoom(title, type, maxPlayers)
            }
        )
    }

    if (showCode) {
        JoinByCodeDialog(
            onDismiss = { showCode = false },
            onJoin = { code ->
                showCode = false
                onJoinByCode(code)
            }
        )
    }
}

@Composable
private fun ActiveRoomCard(
    room: PartyRoom,
    isMember: Boolean,
    onJoinRoom: () -> Unit
) {
    val gameType = room.parsedGameType
    val gameAccent = gameAccentColor(gameType)
    val gameIcon = gameTypeIcon(gameType)
    val playerCount = room.currentPlayerCount
    val capacity = room.capacity
    val fillFraction = (playerCount.toFloat() / capacity.toFloat()).coerceIn(0f, 1f)
    val canJoin = isMember || !room.isFull

    GlassCard(
        borderColor = gameAccent.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = canJoin, onClick = onJoinRoom)
            .testTag("room_item_${room.roomCode}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Current Game Pill + Status + Room Code
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = gameAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, gameAccent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = gameIcon,
                            contentDescription = null,
                            tint = gameAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = gameType.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isPlaying = room.parsedStatus == RoomStatus.PLAYING
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (isPlaying) NeonMagenta else VictoryMint).copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (isPlaying) "EM JOGO • R${room.roundNumber}" else "ABERTA",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPlaying) NeonMagenta else VictoryMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "#${room.roomCode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold
                    )
                }
            }

            // Middle: Room Name + Host & Prompt Hint
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleText = if (room.currentPromptHint.isNotBlank()) {
                    "Host: ${room.hostName} • ${room.currentPromptHint}"
                } else {
                    "Host: ${room.hostName}"
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom Row: Live Player Count Bar + Join Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = "Jogadores na sala",
                                tint = if (room.isFull) AlertCoral else VictoryMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$playerCount/$capacity jogadores",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                        Text(
                            text = when {
                                isMember -> "Você está aqui"
                                room.isFull -> "Lotada"
                                room.spotsRemaining == 1 -> "1 vaga"
                                else -> "${room.spotsRemaining} vagas"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isMember -> NeonCyan
                                room.isFull -> AlertCoral
                                else -> VictoryMint
                            }
                        )
                    }

                    LinearProgressIndicator(
                        progress = { fillFraction },
                        color = if (room.isFull) AlertCoral else gameAccent,
                        trackColor = NightSurfaceVariant,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }

                Button(
                    onClick = onJoinRoom,
                    enabled = canJoin,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMember) VictoryMint else gameAccent,
                        contentColor = NightVoid,
                        disabledContainerColor = NightSurfaceVariant,
                        disabledContentColor = Color.Gray
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("room_join_btn_${room.roomCode}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            isMember -> "Voltar"
                            room.isFull -> "Lotada"
                            else -> "Entrar"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

private fun gameAccentColor(gameType: GameType): Color = when (gameType) {
    GameType.LOUNGE -> NeonCyan
    GameType.DRAW_GUESS -> NeonCyan
    GameType.WHO_SPY -> ArcadeGold
    GameType.SPACE_WEREWOLF -> ElectricViolet
    GameType.SPEED_QUIZ -> NeonMagenta
    GameType.MIC_GRAB -> VictoryMint
}

private fun gameTypeIcon(gameType: GameType): ImageVector = when (gameType) {
    GameType.LOUNGE -> Icons.Rounded.Groups
    GameType.DRAW_GUESS -> Icons.Rounded.Brush
    GameType.WHO_SPY -> Icons.Rounded.Visibility
    GameType.SPACE_WEREWOLF -> Icons.Rounded.RocketLaunch
    GameType.SPEED_QUIZ -> Icons.Rounded.Bolt
    GameType.MIC_GRAB -> Icons.Rounded.Mic
}
