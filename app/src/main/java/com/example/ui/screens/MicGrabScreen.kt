package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.data.PartyGameContent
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
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class MicPhase {
    WARMUP,
    GRAB_READY,
    SING_LYRIC,
    MISSED_WINDOW,
    FINISHED
}

@Composable
fun MicGrabScreen(
    playerName: String,
    onFinishGame: (score: Int, won: Boolean, summary: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val haptics = LocalHapticFeedback.current
    val totalRounds = 5
    var seed by remember { mutableIntStateOf(Random.nextInt(10000)) }
    val rounds = remember(seed) { PartyGameContent.micGrabChallenges.shuffled().take(totalRounds) }

    var roundIdx by remember(seed) { mutableIntStateOf(0) }
    var phase by remember(seed) { mutableStateOf(MicPhase.WARMUP) }
    var score by remember(seed) { mutableIntStateOf(0) }
    var micGrabs by remember(seed) { mutableIntStateOf(0) }
    var correctLyrics by remember(seed) { mutableIntStateOf(0) }
    var selectedVerse by remember(seed) { mutableIntStateOf(-1) }
    var statusText by remember(seed) { mutableStateOf("Escute o ritmo e prepare o dedo!") }

    val current = rounds[roundIdx.coerceIn(0, rounds.lastIndex)]

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val micScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "micScale"
    )

    LaunchedEffect(roundIdx, phase, seed) {
        when (phase) {
            MicPhase.WARMUP -> {
                selectedVerse = -1
                statusText = "🎵 Tocando introdução (${current.genre})..."
                PartySoundEngine.playChimeSequence(current.melodyHz, 120)
                delay(Random.nextLong(1200L, 2100L))
                if (phase == MicPhase.WARMUP) {
                    statusText = "🔥 MICROFONE LIBERADO! TOQUE AGORA!"
                    phase = MicPhase.GRAB_READY
                }
            }
            MicPhase.GRAB_READY -> {
                delay(2400L)
                if (phase == MicPhase.GRAB_READY) {
                    statusText = "Tempo esgotado! Prepare o dedo para o próximo som"
                    PartySoundEngine.playError()
                    phase = MicPhase.MISSED_WINDOW
                }
            }
            MicPhase.MISSED_WINDOW -> {
                delay(1400L)
                if (roundIdx + 1 >= totalRounds) {
                    phase = MicPhase.FINISHED
                    val won = score >= 360 || (micGrabs >= 3 && correctLyrics >= 2)
                    onFinishGame(
                        score,
                        won,
                        "Pegou o mic $micGrabs/$totalRounds vezes ($correctLyrics acertos na letra) com $score pts!"
                    )
                } else {
                    roundIdx++
                    phase = MicPhase.WARMUP
                }
            }
            MicPhase.SING_LYRIC -> Unit
            MicPhase.FINISHED -> Unit
        }
    }

    LaunchedEffect(selectedVerse, phase) {
        if (phase == MicPhase.SING_LYRIC && selectedVerse != -1) {
            delay(1100L)
            if (roundIdx + 1 >= totalRounds) {
                phase = MicPhase.FINISHED
                val won = score >= 360 || (micGrabs >= 3 && correctLyrics >= 2)
                if (won) PartySoundEngine.playSuccess()
                onFinishGame(
                    score,
                    won,
                    "Pegou o mic $micGrabs/$totalRounds vezes ($correctLyrics acertos na letra) com $score pts!"
                )
            } else {
                roundIdx++
                phase = MicPhase.WARMUP
            }
        }
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("mic_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair", tint = Color.White)
                }
                Column {
                    Text("Pegue o Mic", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Rodada ${roundIdx + 1}/$totalRounds • ${current.genre}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
            LiveBadge(text = "PALCO LIVE", accent = NeonMagenta)
        }

        if (phase == MicPhase.FINISHED) {
            val won = score >= 360 || (micGrabs >= 3 && correctLyrics >= 2)
            GameVictoryPanel(
                title = if (won) "Estrela do Palco! 🎤" else "Show Empolgante!",
                subtitle = "$playerName: $score pts • $micGrabs/$totalRounds mics • $correctLyrics acertos",
                accent = if (won) VictoryMint else NeonMagenta,
                onReplay = { seed = Random.nextInt(100000) },
                onExit = onBack
            )
            return@Column
        }

        NeonEqualizerBanner(active = phase != MicPhase.MISSED_WINDOW, modifier = Modifier.height(84.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NeonStatPill(Icons.Rounded.EmojiEvents, "$playerName: $score", NeonCyan)
            NeonStatPill(Icons.Rounded.GraphicEq, "Mics: $micGrabs/$totalRounds", NeonMagenta)
        }

        // Lyric Stage Card
        GlassCard(
            borderColor = when (phase) {
                MicPhase.GRAB_READY -> VictoryMint
                MicPhase.MISSED_WINDOW -> AlertCoral
                else -> ElectricViolet.copy(alpha = 0.55f)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                    Text(statusText, style = MaterialTheme.typography.labelLarge, color = ArcadeGold)
                }
                Text(
                    text = "\"${current.lyricStart}\"",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (phase == MicPhase.SING_LYRIC) {
            Text("Complete a letra agora!", style = MaterialTheme.typography.titleSmall, color = VictoryMint)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                current.options.forEachIndexed { idx, line ->
                    val answered = selectedVerse != -1
                    val correct = idx == current.correctIndex
                    val picked = idx == selectedVerse
                    val border = when {
                        !answered -> NeonCyan.copy(alpha = 0.4f)
                        correct -> VictoryMint
                        picked -> AlertCoral
                        else -> Color.White.copy(alpha = 0.1f)
                    }
                    val bg = when {
                        !answered -> NightSurfaceVariant
                        correct -> VictoryMint.copy(alpha = 0.25f)
                        picked -> AlertCoral.copy(alpha = 0.25f)
                        else -> NightSurfaceVariant.copy(alpha = 0.5f)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !answered) {
                                selectedVerse = idx
                                if (correct) {
                                    correctLyrics++
                                    score += 180
                                    PartySoundEngine.triggerHaptic(haptics, HapticFeedbackType.LongPress)
                                    PartySoundEngine.playSuccess()
                                } else {
                                    PartySoundEngine.playError()
                                }
                            }
                            .testTag("mic_lyric_option_$idx")
                    ) {
                        Text(
                            text = "🎶 ...$line",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        } else {
            // Giant Central Mic Grab Buzzer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val ready = phase == MicPhase.GRAB_READY
                Surface(
                    shape = CircleShape,
                    color = if (ready) VictoryMint else NightSurfaceVariant,
                    border = BorderStroke(
                        4.dp,
                        if (ready) Color.White else NeonMagenta.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .size(168.dp)
                        .scale(if (ready) micScale else 1f)
                        .clip(CircleShape)
                        .clickable {
                            when (phase) {
                                MicPhase.GRAB_READY -> {
                                    PartySoundEngine.triggerHaptic(haptics, HapticFeedbackType.LongPress)
                                    PartySoundEngine.playGrabMic()
                                    micGrabs++
                                    score += 60
                                    statusText = "🎤 VOCÊ PEGOU O MIC! (+60 pts)"
                                    phase = MicPhase.SING_LYRIC
                                }
                                MicPhase.WARMUP -> {
                                    // False start penalty
                                    PartySoundEngine.playError()
                                    statusText = "⏳ Calma! Espere o mic ficar VERDE!"
                                }
                                else -> Unit
                            }
                        }
                        .testTag("mic_grab_buzzer")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (ready) {
                                    Brush.radialGradient(listOf(VictoryMint, NeonCyan))
                                } else {
                                    Brush.radialGradient(listOf(Color(0xFF2B1C59), NightSurfaceVariant))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Pegar Microfone",
                                tint = if (ready) NightVoid else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = if (ready) "PEGAR MIC!" else "AGUARDE...",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (ready) NightVoid else Color.White.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
        }
    }
}
