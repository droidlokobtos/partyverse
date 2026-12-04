package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PartyGameContent
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonEqualizerBanner
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun SpeedQuizScreen(
    playerName: String,
    onFinishGame: (score: Int, won: Boolean, summary: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val totalQuestions = 6
    var seed by remember { mutableIntStateOf(Random.nextInt(10000)) }
    val questions = remember(seed) { PartyGameContent.quizQuestions.shuffled().take(totalQuestions) }

    var qIndex by remember(seed) { mutableIntStateOf(0) }
    var timeLeft by remember(seed) { mutableIntStateOf(12) }
    var score by remember(seed) { mutableIntStateOf(0) }
    var correctCount by remember(seed) { mutableIntStateOf(0) }
    var streak by remember(seed) { mutableIntStateOf(0) }
    var selectedOption by remember(seed) { mutableIntStateOf(-1) }
    var finished by remember(seed) { mutableStateOf(false) }

    val currentQ = questions[qIndex.coerceIn(0, questions.lastIndex)]

    LaunchedEffect(qIndex, selectedOption, finished, seed) {
        if (finished) return@LaunchedEffect
        if (selectedOption != -1) {
            delay(1100)
            if (qIndex + 1 >= totalQuestions) {
                finished = true
                val won = correctCount >= 4
                onFinishGame(
                    score,
                    won,
                    "Fez $score pts com $correctCount/$totalQuestions acertos no Duelo Relâmpago!"
                )
            } else {
                qIndex++
                timeLeft = 12
                selectedOption = -1
            }
            return@LaunchedEffect
        }

        while (timeLeft > 0 && selectedOption == -1 && !finished) {
            delay(1000)
            timeLeft--
        }
        if (timeLeft <= 0 && selectedOption == -1) {
            streak = 0
            selectedOption = -2 // timeout marker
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair", tint = Color.White)
                }
                Column {
                    Text("Duelo Relâmpago", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Pergunta ${qIndex + 1}/$totalQuestions", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeonStatPill(Icons.Rounded.Timer, "${timeLeft}s", if (timeLeft <= 4) AlertCoral else NeonCyan)
                NeonStatPill(Icons.Rounded.Bolt, "${streak + 1}x", ArcadeGold)
            }
        }

        if (finished) {
            val won = correctCount >= 4
            GameVictoryPanel(
                title = if (won) "Campeão do Palco! 🎤" else "Quase lá!",
                subtitle = "$playerName: $score pts • $correctCount/$totalQuestions acertos",
                accent = if (won) VictoryMint else NeonMagenta,
                onReplay = { seed = Random.nextInt(100000) },
                onExit = onBack
            )
            return@Column
        }

        // Animated Stage + Score Progress
        NeonEqualizerBanner(active = selectedOption == -1, modifier = Modifier.height(74.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NeonStatPill(Icons.Rounded.EmojiEvents, "$playerName: $score", NeonCyan)
            NeonStatPill(Icons.Rounded.Bolt, "Acertos: $correctCount/$totalQuestions", VictoryMint)
        }

        LinearProgressIndicator(
            progress = { timeLeft / 12f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = if (timeLeft <= 4) AlertCoral else NeonCyan,
            trackColor = NightSurfaceVariant
        )

        // Question Card
        GlassCard(
            borderColor = NeonMagenta.copy(alpha = 0.48f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiveBadge(text = currentQ.category.uppercase(), accent = ArcadeGold)
                Text(
                    text = currentQ.prompt,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }
        }

        // Answer Options
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            currentQ.options.forEachIndexed { idx, option ->
                val isAnswered = selectedOption != -1
                val isCorrect = idx == currentQ.correctIndex
                val isPicked = idx == selectedOption

                val borderColor = when {
                    !isAnswered -> Color.White.copy(alpha = 0.16f)
                    isCorrect -> VictoryMint
                    isPicked -> AlertCoral
                    else -> Color.White.copy(alpha = 0.08f)
                }
                val bgColor = when {
                    !isAnswered -> NightSurfaceVariant
                    isCorrect -> VictoryMint.copy(alpha = 0.22f)
                    isPicked -> AlertCoral.copy(alpha = 0.22f)
                    else -> NightSurfaceVariant.copy(alpha = 0.5f)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bgColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isAnswered) {
                            selectedOption = idx
                            if (idx == currentQ.correctIndex) {
                                correctCount++
                                streak++
                                val speedBonus = timeLeft * 12
                                val comboBonus = streak * 25
                                score += 100 + speedBonus + comboBonus
                            } else {
                                streak = 0
                            }
                        }
                        .testTag("quiz_option_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${('A' + idx)}. ",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan
                        )
                        Text(
                            text = option,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
    }
}
