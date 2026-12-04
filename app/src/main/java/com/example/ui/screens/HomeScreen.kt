package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PartySoundEngine
import com.example.data.GameType
import com.example.data.PartyRoom
import com.example.data.PlatformConfig
import com.example.data.StageSceneMode
import com.example.data.UserProfile
import com.example.ui.components.ArcadeModeGrid
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonEqualizerBanner
import com.example.ui.components.NeonStatPill
import com.example.ui.components.PartyAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@Composable
fun HomeScreen(
    profile: UserProfile,
    openRooms: List<PartyRoom>,
    soundEnabled: Boolean,
    platformConfig: PlatformConfig = PlatformConfig(),
    onOpenAdmin: (() -> Unit)? = null,
    onToggleSound: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onQuickPlay: (GameType) -> Unit,
    onQuickMatch: (GameType?) -> Unit,
    onCreateRoom: (title: String, gameType: GameType, maxPlayers: Int) -> Unit,
    onJoinRoom: (PartyRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenAvatar: () -> Unit,
    onOpenVoiceLive: () -> Unit,
    onOpenStage3D: (StageSceneMode) -> Unit,
    onSeeAllRooms: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCodeDialog by remember { mutableStateOf(false) }
    var preselectedGame by remember { mutableStateOf(GameType.LOUNGE) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Player Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenAvatar() }
                        .padding(end = 8.dp)
                        .testTag("home_avatar_header")
                ) {
                    PartyAvatar(
                        config = profile.toAvatarConfig(),
                        size = 50.dp,
                        description = "Seu avatar"
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.nickname,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Nível ${profile.level} • ${profile.xp} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val next = !soundEnabled
                            PartySoundEngine.soundEnabled = next
                            onToggleSound(next)
                            if (next) PartySoundEngine.playTap()
                        },
                        modifier = Modifier.testTag("home_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Desativar sons" else "Ativar sons",
                            tint = if (soundEnabled) NeonCyan else Color.Gray
                        )
                    }
                    if (onOpenAdmin != null) {
                        IconButton(
                            onClick = {
                                PartySoundEngine.playTap()
                                onOpenAdmin()
                            },
                            modifier = Modifier.testTag("home_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Painel Administrativo",
                                tint = ArcadeGold
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            PartySoundEngine.playTap()
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configurações",
                            tint = Color.White
                        )
                    }
                    NeonStatPill(Icons.Rounded.MonetizationOn, "${profile.coins}", ArcadeGold)
                    NeonStatPill(Icons.Rounded.LocalFireDepartment, "${profile.streak}", NeonMagenta)
                }
            }
        }

        val showGlobalBanner = platformConfig.announcementBanner.isNotBlank() ||
            platformConfig.effectiveXpMultiplier > 1 ||
            platformConfig.maintenanceNotice.isNotBlank() ||
            !platformConfig.roomsCreationEnabled

        if (showGlobalBanner) {
            item {
                GlassCard(
                    borderColor = ArcadeGold.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_global_announcement_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ArcadeGold.copy(alpha = 0.18f), ElectricViolet.copy(alpha = 0.16f))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ArcadeGold)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (platformConfig.effectiveXpMultiplier > 1) {
                                    LiveBadge(text = "${platformConfig.effectiveXpMultiplier}x XP ATIVO", accent = VictoryMint)
                                }
                                if (!platformConfig.roomsCreationEnabled) {
                                    LiveBadge(text = "SALAS PAUSADAS", accent = NeonMagenta)
                                }
                            }
                            if (platformConfig.announcementBanner.isNotBlank()) {
                                Text(
                                    text = platformConfig.announcementBanner,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                            if (platformConfig.maintenanceNotice.isNotBlank()) {
                                Text(
                                    text = platformConfig.maintenanceNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArcadeGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured Hero Party Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_party_1796283880817),
                    contentDescription = "Festa PartyVerse",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(NightVoid.copy(alpha = 0.88f), NightVoid.copy(alpha = 0.35f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    LiveBadge(text = "FESTA SEM PAY-TO-WIN", accent = VictoryMint)
                    Column {
                        Text(
                            text = "Pronto pra jogar?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Entre em segundos ou abra uma sala ao vivo com amigos",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    PartySoundEngine.playTap()
                                    onQuickMatch(null)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VictoryMint,
                                    contentColor = NightVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_quick_match_button")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rápida", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = {
                                    preselectedGame = GameType.LOUNGE
                                    showCreateDialog = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = NightVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_create_room_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Criar", style = MaterialTheme.typography.labelLarge)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NightSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showCodeDialog = true }
                                    .testTag("home_join_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                                    Text("Código", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // WePlay-style 2-Column Arcade Mode Grid
        item {
            SectionHeader(
                title = "Modos de Festa",
                subtitle = "Toque para jogar na hora ou entre direto numa sala",
                trailing = {
                    TextButton(onClick = onSeeAllRooms) {
                        Text("Salas", color = NeonCyan)
                    }
                }
            )
        }

        item {
            ArcadeModeGrid(
                openRooms = openRooms,
                onQuickPlay = onQuickPlay,
                onQuickMatch = { gameType -> onQuickMatch(gameType) },
                onOpenStage3D = onOpenStage3D
            )
        }

        // Daily Party Progression Card
        item {
            GlassCard(
                borderColor = VictoryMint.copy(alpha = 0.38f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (profile.gamesPlayed > 0) VictoryMint else ArcadeGold
                        )
                        Column {
                            Text(
                                text = if (profile.gamesPlayed > 0) "Embalado na Festa! (${profile.gamesPlayed} partidas)" else "Missão Inicial: Jogue 1 partida",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Sem pay-to-win • Ganhe XP e Moedas em cada rodada",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Real-Time Voice Live Card (Gemini 3.8 Live API)
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenVoiceLive() }
                    .testTag("home_voice_live_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ElectricViolet.copy(alpha = 0.25f), NeonCyan.copy(alpha = 0.14f))
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeonCyan.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Conversa por voz ao vivo",
                                    tint = NeonCyan
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.voice_live_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                LiveBadge(text = "VOZ", accent = VictoryMint)
                            }
                            Text(
                                text = stringResource(R.string.voice_live_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = onOpenVoiceLive,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_voice_live_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Falar", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Native Interactive 3D Stage Card (Avatar 3D & Game Arena 3D)
        item {
            GlassCard(
                borderColor = NeonMagenta.copy(alpha = 0.52f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStage3D(StageSceneMode.AVATAR_3D) }
                    .testTag("home_stage_3d_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonMagenta.copy(alpha = 0.18f), ElectricViolet.copy(alpha = 0.22f))
                            )
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeonMagenta.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = "Palco 3D",
                                    tint = NeonMagenta
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.stage_3d_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                LiveBadge(text = "360°", accent = ArcadeGold)
                            }
                            Text(
                                text = stringResource(R.string.stage_3d_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenStage3D(StageSceneMode.AVATAR_3D) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMagenta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_avatar_3d_btn")
                        ) {
                            Text("Avatar 3D", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { onOpenStage3D(StageSceneMode.ARENA_3D) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_arena_3d_btn")
                        ) {
                            Text("Arena 3D", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Section: 5 Featured Party Games
        item {
            SectionHeader(
                title = "Jogos de Festa",
                subtitle = "Treino solo, amigos no sofá ou abra sala ao vivo"
            )
        }

        item {
            GameShowcaseCard(
                title = stringResource(R.string.game_draw_title),
                subtitle = stringResource(R.string.game_draw_desc),
                tag = "CRIATIVIDADE • AO VIVO",
                accent = NeonCyan,
                imageRes = R.drawable.img_game_draw_1796283884186,
                testTag = "game_card_draw",
                onPlayNow = { onQuickPlay(GameType.DRAW_GUESS) },
                onCreateRoom = {
                    preselectedGame = GameType.DRAW_GUESS
                    showCreateDialog = true
                }
            )
        }

        item {
            GameShowcaseCard(
                title = stringResource(R.string.game_space_title),
                subtitle = stringResource(R.string.game_space_desc),
                tag = "DEDUÇÃO • NAVE NEON",
                accent = ElectricViolet,
                imageRes = R.drawable.img_game_space_1796283884457,
                testTag = "game_card_space",
                onPlayNow = { onQuickPlay(GameType.SPACE_WEREWOLF) },
                onCreateRoom = {
                    preselectedGame = GameType.SPACE_WEREWOLF
                    showCreateDialog = true
                }
            )
        }

        item {
            GameShowcaseCard(
                title = stringResource(R.string.game_spy_title),
                subtitle = stringResource(R.string.game_spy_desc),
                tag = "BLEFE • PALAVRA SECRETA",
                accent = ArcadeGold,
                imageRes = R.drawable.img_game_spy_1796283885166,
                testTag = "game_card_spy",
                onPlayNow = { onQuickPlay(GameType.WHO_SPY) },
                onCreateRoom = {
                    preselectedGame = GameType.WHO_SPY
                    showCreateDialog = true
                }
            )
        }

        // 4th Game Card: Pegue o Mic (WePlay signature music game!)
        item {
            GlassCard(
                borderColor = VictoryMint.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_card_mic")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box {
                        NeonEqualizerBanner(active = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiveBadge(text = "MÚSICA • REFLEXO", accent = VictoryMint)
                            NeonStatPill(Icons.Rounded.Mic, "PALCO", NeonCyan)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.game_mic_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.game_mic_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onQuickPlay(GameType.MIC_GRAB) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VictoryMint,
                                contentColor = NightVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("play_mic_grab_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.play_now))
                        }
                        OutlinedButton(
                            onClick = {
                                preselectedGame = GameType.MIC_GRAB
                                showCreateDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VictoryMint.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = "Criar Sala", tint = VictoryMint)
                        }
                    }
                }
            }
        }

        // 5th Game Card: Duelo Relâmpago
        item {
            GlassCard(
                borderColor = NeonMagenta.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_card_quiz")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveBadge(text = "QUIZ VELOZ • 2x COMBO", accent = NeonMagenta)
                        NeonStatPill(Icons.Rounded.Bolt, "12s/rodada", ArcadeGold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.game_quiz_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.game_quiz_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onQuickPlay(GameType.SPEED_QUIZ) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonMagenta,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("play_speed_quiz_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.play_now))
                        }
                        OutlinedButton(
                            onClick = {
                                preselectedGame = GameType.SPEED_QUIZ
                                showCreateDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = "Criar Sala", tint = NeonMagenta)
                        }
                    }
                }
            }
        }

        // Open Live Rooms Carousel
        item {
            SectionHeader(
                title = "Salas Ao Vivo Agora",
                subtitle = if (openRooms.isEmpty()) "Seja o primeiro a abrir uma festa!" else "${openRooms.size} salas ativas no Firestore",
                trailing = {
                    TextButton(
                        onClick = onSeeAllRooms,
                        modifier = Modifier.testTag("home_see_all_rooms_btn")
                    ) {
                        Text("Ver todas", color = NeonCyan)
                    }
                }
            )
        }

        if (openRooms.isEmpty()) {
            item {
                GlassCard(
                    borderColor = NeonCyan.copy(alpha = 0.28f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Nenhuma sala aberta ainda", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Crie sua sala de festa e convide amigos pelo código!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = {
                                preselectedGame = GameType.LOUNGE
                                showCreateDialog = true
                            },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Abrir")
                        }
                    }
                }
            }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(openRooms.take(8), key = { it.id }) { room ->
                        GlassCard(
                            borderColor = NeonCyan.copy(alpha = 0.35f),
                            modifier = Modifier
                                .width(248.dp)
                                .clickable { onJoinRoom(room) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiveBadge(text = room.parsedGameType.label.uppercase(), accent = NeonCyan)
                                    Text(
                                        text = "#${room.roomCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ArcadeGold
                                    )
                                }
                                Text(
                                    text = room.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Host: ${room.hostName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = VictoryMint, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${room.currentPlayerCount}/${room.capacity} jogadores", style = MaterialTheme.typography.labelSmall, color = VictoryMint)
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

    if (showCreateDialog) {
        CreateRoomDialog(
            initialGame = preselectedGame,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, game, maxPlayers ->
                showCreateDialog = false
                onCreateRoom(title, game, maxPlayers)
            }
        )
    }

    if (showCodeDialog) {
        JoinByCodeDialog(
            onDismiss = { showCodeDialog = false },
            onJoin = { code ->
                showCodeDialog = false
                onJoinByCode(code)
            }
        )
    }
}

@Composable
private fun GameShowcaseCard(
    title: String,
    subtitle: String,
    tag: String,
    accent: Color,
    @DrawableRes imageRes: Int,
    testTag: String,
    onPlayNow: () -> Unit,
    onCreateRoom: () -> Unit
) {
    GlassCard(
        borderColor = accent.copy(alpha = 0.42f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, NightSurface.copy(alpha = 0.92f))
                            )
                        )
                )
                LiveBadge(
                    text = tag,
                    accent = accent,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )
                NeonStatPill(
                    icon = Icons.Rounded.Star,
                    label = "+XP & Moedas",
                    accent = ArcadeGold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                )
            }
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPlayNow,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = NightVoid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("${testTag}_play")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.play_now), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onCreateRoom,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = "Criar Sala", tint = accent)
                    }
                }
            }
        }
    }
}

@Composable
fun CreateRoomDialog(
    initialGame: GameType,
    onDismiss: () -> Unit,
    onConfirm: (title: String, gameType: GameType, maxPlayers: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedGame by remember { mutableStateOf(initialGame) }
    var maxPlayers by remember { mutableStateOf(8) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightSurface,
        title = { Text("Criar Sala Ao Vivo", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Nome da sala") },
                    placeholder = { Text("Digite o nome da sala") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Modo inicial:", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GameType.entries) { type ->
                        FilterChip(
                            selected = selectedGame == type,
                            onClick = { selectedGame = type },
                            label = { Text(type.shortLabel) }
                        )
                    }
                }
                Text("Capacidade da sala:", style = MaterialTheme.typography.labelMedium, color = VictoryMint)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 6, 8).forEach { cap ->
                        FilterChip(
                            selected = maxPlayers == cap,
                            onClick = { maxPlayers = cap },
                            label = { Text("$cap jog.") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedGame, maxPlayers) },
                enabled = title.trim().length >= 2
            ) {
                Text("Abrir Sala")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun JoinByCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightSurface,
        title = { Text("Entrar por Código", style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 8) code = it.uppercase() },
                label = { Text("Ex: PV7429") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onJoin(code) },
                enabled = code.trim().length >= 4
            ) {
                Text("Entrar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
