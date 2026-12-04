package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.data.AvatarConfig
import com.example.data.PartyGameContent
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlin.random.Random

private data class SpyParticipant(
    val name: String,
    val avatar: AvatarConfig,
    val isSpy: Boolean
)

private enum class SpyPhase {
    PEEK_WORD,
    VOTE,
    RESULT
}

@Composable
fun WhoSpyScreen(
    playerName: String,
    playerAvatar: AvatarConfig,
    onFinishGame: (score: Int, won: Boolean, summary: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var localPlayerCount by remember { mutableIntStateOf(4) }
    var gameSeed by remember { mutableIntStateOf(Random.nextInt(10000)) }

    val pair = remember(gameSeed) { PartyGameContent.spyPairs.random() }
    val activeSpyIndex = remember(gameSeed, localPlayerCount) { Random.nextInt(0, localPlayerCount) }

    val participants = remember(gameSeed, playerName, playerAvatar, localPlayerCount) {
        List(localPlayerCount) { idx ->
            val avatar = if (idx == 0) {
                playerAvatar
            } else {
                AvatarConfig(
                    skin = (idx + 1) % 6,
                    hair = (idx * 2) % 6,
                    hairColor = (idx + 2) % 7,
                    eyes = idx % 6,
                    accessory = (idx + 1) % 6,
                    outfit = (idx + 2) % 6,
                    aura = idx % 6
                )
            }
            SpyParticipant(
                name = if (idx == 0) playerName else "Jogador ${idx + 1}",
                avatar = avatar,
                isSpy = idx == activeSpyIndex
            )
        }
    }

    var phase by remember(gameSeed, localPlayerCount) { mutableStateOf(SpyPhase.PEEK_WORD) }
    var peekTurnIndex by remember(gameSeed, localPlayerCount) { mutableIntStateOf(0) }
    var wordVisible by remember(gameSeed, localPlayerCount) { mutableStateOf(false) }
    var votedIndex by remember(gameSeed) { mutableIntStateOf(-1) }
    var resultRecorded by remember(gameSeed) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("spy_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair", tint = Color.White)
                }
                Column {
                    Text("Quem é o Espião?", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Categoria: ${pair.category}", style = MaterialTheme.typography.labelSmall, color = ArcadeGold)
                }
            }
            LiveBadge(
                text = when (phase) {
                    SpyPhase.PEEK_WORD -> "JOGADOR ${peekTurnIndex + 1}/$localPlayerCount"
                    SpyPhase.VOTE -> "VOTAÇÃO"
                    SpyPhase.RESULT -> "REVELAÇÃO"
                },
                accent = ArcadeGold
            )
        }

        // Couch Multiplayer Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Groups, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
            Text(
                text = "Modo Sofá (Passar o Celular)",
                style = MaterialTheme.typography.labelLarge,
                color = NeonMagenta
            )
        }

        if (phase == SpyPhase.PEEK_WORD && peekTurnIndex == 0 && !wordVisible) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jogadores:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(3, 4, 5, 6).forEach { count ->
                    FilterChip(
                        selected = localPlayerCount == count,
                        onClick = {
                            localPlayerCount = count
                            gameSeed = Random.nextInt(100000)
                        },
                        label = { Text("$count") }
                    )
                }
            }
        }

        when (phase) {
            SpyPhase.PEEK_WORD -> {
                val activePerson = participants[peekTurnIndex.coerceIn(0, participants.lastIndex)]
                val wordToShow = if (activePerson.isSpy) pair.spyWord else pair.citizenWord

                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    GlassCard(
                        borderColor = ArcadeGold.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                PartySoundEngine.playTap()
                                wordVisible = !wordVisible
                            }
                            .testTag("spy_secret_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Passe o celular para ${activePerson.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            Icon(
                                imageVector = if (wordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (wordVisible) wordToShow else "TOQUE PARA VER SUA PALAVRA",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (wordVisible) ArcadeGold else Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Veja sua palavra em segredo, toque para esconder e passe o celular para o próximo jogador!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        PartySoundEngine.playTap()
                        if (peekTurnIndex + 1 < participants.size) {
                            wordVisible = false
                            peekTurnIndex++
                        } else {
                            wordVisible = false
                            phase = SpyPhase.VOTE
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("spy_continue_clue_btn")
                ) {
                    Text(
                        text = if (peekTurnIndex + 1 < participants.size) {
                            "Esconder e Próximo Jogador"
                        } else {
                            "Todos Viram! Ir para Votação"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            SpyPhase.VOTE -> {
                Text(
                    text = "Falem suas pistas em voz alta na roda e escolham o suspeito!",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonCyan
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(participants) { idx, p ->
                        val selected = idx == votedIndex
                        GlassCard(
                            borderColor = if (selected) NeonMagenta else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { votedIndex = idx }
                                .testTag("spy_vote_card_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PartyAvatar(config = p.avatar, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (idx == 0) NeonCyan else Color.White
                                    )
                                    Text(
                                        text = "Pista falada na roda",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NeonMagenta.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, NeonMagenta)
                                    ) {
                                        Text(
                                            text = "SUSPEITO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonMagenta,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        phase = SpyPhase.RESULT
                        if (!resultRecorded) {
                            resultRecorded = true
                            val won = votedIndex == activeSpyIndex
                            if (won) PartySoundEngine.playSuccess() else PartySoundEngine.playError()
                            val pts = if (won) 260 else 90
                            val spyName = participants[activeSpyIndex].name
                            onFinishGame(
                                pts,
                                won,
                                if (won) "Desmascarou $spyName (${pair.citizenWord} vs ${pair.spyWord})!"
                                else "O Espião $spyName escapou (${pair.citizenWord} vs ${pair.spyWord})."
                            )
                        }
                    },
                    enabled = votedIndex >= 0,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("spy_confirm_vote_btn")
                ) {
                    Icon(Icons.Rounded.HowToVote, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Confirmar Voto", style = MaterialTheme.typography.titleMedium)
                }
            }

            SpyPhase.RESULT -> {
                val won = votedIndex == activeSpyIndex
                val spyPlayer = participants[activeSpyIndex]
                GameVictoryPanel(
                    title = if (won) "Espião Desmascarado! 🕵️" else "O Espião Enganou Vocês!",
                    subtitle = "${spyPlayer.name} era o Espião com a palavra \"${pair.spyWord}\" (Cidadãos: \"${pair.citizenWord}\").",
                    accent = if (won) VictoryMint else AlertCoral,
                    onReplay = { gameSeed = Random.nextInt(100000) },
                    onExit = onBack
                )
            }
        }
    }
}
