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
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
    val isSpy: Boolean,
    val isHuman: Boolean,
    val clue: String
)

private enum class SpyPhase {
    PEEK_WORD,
    GIVE_CLUE,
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

    var passPhoneMode by remember { mutableStateOf(false) }
    var localPlayerCount by remember { mutableIntStateOf(4) }
    var gameSeed by remember { mutableIntStateOf(Random.nextInt(10000)) }

    val pair = remember(gameSeed) { PartyGameContent.spyPairs.random() }
    val botSpyIndex = remember(gameSeed) { Random.nextInt(1, 5) }
    val localSpyIndex = remember(gameSeed, localPlayerCount) { Random.nextInt(0, localPlayerCount) }

    val participants = remember(gameSeed, playerName, passPhoneMode, localPlayerCount) {
        if (passPhoneMode) {
            List(localPlayerCount) { idx ->
                val isSpy = idx == localSpyIndex
                SpyParticipant(
                    name = if (idx == 0) playerName else "Amigo ${idx + 1}",
                    avatar = if (idx == 0) playerAvatar else PartyGameContent.partyBots[idx % PartyGameContent.partyBots.size].avatar,
                    isSpy = isSpy,
                    isHuman = true,
                    clue = "Pista falada na roda!"
                )
            }
        } else {
            val bots = PartyGameContent.partyBots.take(4)
            val citizenClues = pair.citizenClues.shuffled()
            val spyClues = pair.spyClues.shuffled()
            buildList {
                add(SpyParticipant(playerName, playerAvatar, isSpy = false, isHuman = true, clue = ""))
                bots.forEachIndexed { idx, bot ->
                    val actualIdx = idx + 1
                    val isSpy = actualIdx == botSpyIndex
                    add(
                        SpyParticipant(
                            name = bot.name,
                            avatar = bot.avatar,
                            isSpy = isSpy,
                            isHuman = false,
                            clue = if (isSpy) spyClues[idx % spyClues.size] else citizenClues[idx % citizenClues.size]
                        )
                    )
                }
            }
        }
    }

    var phase by remember(gameSeed, passPhoneMode, localPlayerCount) { mutableStateOf(SpyPhase.PEEK_WORD) }
    var peekTurnIndex by remember(gameSeed, passPhoneMode, localPlayerCount) { mutableIntStateOf(0) }
    var wordVisible by remember(gameSeed, passPhoneMode, localPlayerCount) { mutableStateOf(false) }
    var playerClue by remember(gameSeed, passPhoneMode) { mutableStateOf("") }
    var votedIndex by remember(gameSeed, passPhoneMode) { mutableIntStateOf(-1) }
    var resultRecorded by remember(gameSeed, passPhoneMode) { mutableStateOf(false) }

    val activeSpyIndex = if (passPhoneMode) localSpyIndex else botSpyIndex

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
                    SpyPhase.PEEK_WORD -> if (passPhoneMode) "JOGADOR ${peekTurnIndex + 1}/$localPlayerCount" else "CARTA SECRETA"
                    SpyPhase.GIVE_CLUE -> "SUA PISTA"
                    SpyPhase.VOTE -> "VOTAÇÃO"
                    SpyPhase.RESULT -> "REVELAÇÃO"
                },
                accent = ArcadeGold
            )
        }

        // Mode Switcher (Bots vs Pass-the-Phone Sofa Party)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !passPhoneMode,
                onClick = {
                    passPhoneMode = false
                    gameSeed = Random.nextInt(100000)
                },
                label = { Text("Com Bots") },
                leadingIcon = { Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                    selectedLabelColor = NeonCyan
                )
            )
            FilterChip(
                selected = passPhoneMode,
                onClick = {
                    passPhoneMode = true
                    gameSeed = Random.nextInt(100000)
                },
                label = { Text("Passar Celular (Sofá)") },
                leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                    selectedLabelColor = NeonMagenta
                )
            )
        }

        if (passPhoneMode && phase == SpyPhase.PEEK_WORD && peekTurnIndex == 0 && !wordVisible) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Amigos:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            if (passPhoneMode) {
                                Text(
                                    text = "Passe o celular para ${activePerson.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NeonCyan
                                )
                            }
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
                                text = if (passPhoneMode) {
                                    "Veja sua palavra em segredo, toque para esconder e passe o celular para o próximo amigo!"
                                } else {
                                    "4 jogadores têm a palavra certa e 1 Espião tem uma palavra parecida. Dê uma pista sutil sem entregar tudo!"
                                },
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
                        if (passPhoneMode && peekTurnIndex + 1 < participants.size) {
                            wordVisible = false
                            peekTurnIndex++
                        } else if (passPhoneMode) {
                            wordVisible = false
                            phase = SpyPhase.VOTE
                        } else {
                            phase = SpyPhase.GIVE_CLUE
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
                        text = when {
                            passPhoneMode && peekTurnIndex + 1 < participants.size -> "Esconder e Próximo Amigo"
                            passPhoneMode -> "Todos Viram! Ir para Votação"
                            else -> "Memorizei! Ir para Pistas"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            SpyPhase.GIVE_CLUE -> {
                GlassCard(borderColor = NeonCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sua palavra secreta: ${pair.citizenWord}", style = MaterialTheme.typography.titleMedium, color = ArcadeGold)
                        OutlinedTextField(
                            value = playerClue,
                            onValueChange = { if (it.length <= 70) playerClue = it },
                            label = { Text("Escreva uma pista sutil (sem dizer a palavra!)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spy_clue_input")
                        )
                        Button(
                            onClick = {
                                if (playerClue.isBlank()) playerClue = "Algo muito popular no dia a dia"
                                PartySoundEngine.playTap()
                                phase = SpyPhase.VOTE
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NightVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("spy_submit_clue_btn")
                        ) {
                            Text("Enviar Pista & Ver Todos", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            SpyPhase.VOTE -> {
                Text(
                    text = if (passPhoneMode) {
                        "Falem suas pistas em voz alta na roda e escolham o suspeito!"
                    } else {
                        "Analise as pistas e toque no suspeito para votar:"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = NeonCyan
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(participants) { idx, p ->
                        val selected = idx == votedIndex
                        val clickable = passPhoneMode || !p.isHuman
                        GlassCard(
                            borderColor = if (selected) NeonMagenta else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(enabled = clickable) { votedIndex = idx }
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
                                        text = if (!passPhoneMode && p.isHuman) "${p.name} (Você)" else p.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (idx == 0) NeonCyan else Color.White
                                    )
                                    Text(
                                        text = "\"${if (!passPhoneMode && p.isHuman) playerClue else p.clue}\"",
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
                    enabled = if (passPhoneMode) votedIndex >= 0 else votedIndex > 0,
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
