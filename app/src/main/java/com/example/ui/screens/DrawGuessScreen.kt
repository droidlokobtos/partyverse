package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.DrawStroke
import com.example.data.GameType
import com.example.data.PartyGameContent
import com.example.data.RoomMessage
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonStatPill
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlinx.coroutines.delay
import java.text.Normalizer

private data class LocalStroke(
    val color: Color,
    val width: Float,
    val points: List<Offset> // normalized 0..1
)

@Composable
fun DrawGuessScreen(
    playerName: String,
    liveRoomCode: String? = null,
    remoteStrokes: List<DrawStroke> = emptyList(),
    remoteMessages: List<RoomMessage> = emptyList(),
    onEmitRemoteStroke: ((roundNumber: Int, colorHex: Long, strokeWidth: Double, points: List<Double>) -> Unit)? = null,
    onClearRemoteStrokes: (() -> Unit)? = null,
    onEmitRemoteGuess: ((String) -> Unit)? = null,
    onFinishGame: (score: Int, won: Boolean, summary: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val totalRounds = 4
    val prompts = remember {
        val sketchable = PartyGameContent.drawPrompts.filter { it.botStrokes.isNotEmpty() }.shuffled()
        val anyWords = PartyGameContent.drawPrompts.shuffled()
        listOf(
            anyWords[0],
            sketchable[0],
            anyWords[1 % anyWords.size],
            sketchable[1 % sketchable.size]
        )
    }

    var round by remember { mutableIntStateOf(1) }
    var timeLeft by remember { mutableIntStateOf(35) }
    var score by remember { mutableIntStateOf(0) }
    var roundsWon by remember { mutableIntStateOf(0) }
    var gameEnded by remember { mutableStateOf(false) }
    var roundBanner by remember { mutableStateOf<String?>(null) }

    val isPlayerDrawing = (round % 2 == 1) || (liveRoomCode != null)
    val currentPrompt = prompts[(round - 1).coerceIn(0, prompts.lastIndex)]

    val palette = listOf(
        NeonCyan, NeonMagenta, ArcadeGold, VictoryMint,
        Color.White, Color(0xFFFF6B4A), Color(0xFF8B5CF6), Color(0xFF1B1B2F)
    )
    var selectedColor by remember { mutableStateOf(NeonCyan) }
    var selectedWidth by remember { mutableFloatStateOf(9f) }

    val localStrokes = remember { mutableStateListOf<LocalStroke>() }
    val activeDragPoints = remember { mutableStateListOf<Offset>() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val feed = remember { mutableStateListOf<String>() }
    var guessInput by remember { mutableStateOf("") }

    fun normalizeWord(raw: String): String {
        val stripped = Normalizer.normalize(raw.trim().uppercase(), Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
        return stripped.filter { it.isLetterOrDigit() }
    }

    fun advanceRound(bonus: Int, banner: String, wonThisRound: Boolean) {
        score += bonus
        if (wonThisRound) roundsWon++
        roundBanner = banner
    }

    // Countdown timer + bot simulation
    LaunchedEffect(round, gameEnded, roundBanner) {
        if (gameEnded) return@LaunchedEffect
        if (roundBanner != null) {
            delay(1600)
            roundBanner = null
            if (round >= totalRounds) {
                gameEnded = true
                onFinishGame(
                    score,
                    roundsWon >= 2,
                    "Fez $score pts e acertou $roundsWon/$totalRounds rodadas no Desenhe & Adivinhe!"
                )
            } else {
                round++
                timeLeft = 35
                localStrokes.clear()
                activeDragPoints.clear()
                onClearRemoteStrokes?.invoke()
            }
            return@LaunchedEffect
        }

        // If Bot is drawing this round, animate its procedural strokes smoothly
        if (!isPlayerDrawing) {
            localStrokes.clear()
            feed.add("🎨 ${PartyGameContent.partyBots[round % PartyGameContent.partyBots.size].name} começou a desenhar! (${currentPrompt.category})")
            val strokes = currentPrompt.botStrokes
            var strokeIdx = 0
            while (timeLeft > 0 && roundBanner == null && !gameEnded) {
                if (strokeIdx < strokes.size) {
                    val pts = strokes[strokeIdx].map { Offset(it.first, it.second) }
                    localStrokes.add(LocalStroke(palette[strokeIdx % 4], 10f, pts))
                    strokeIdx++
                }
                delay(1000)
                timeLeft--
                if (timeLeft == 20) feed.add("💡 Dica: ${currentPrompt.hint}")
            }
            if (timeLeft <= 0 && roundBanner == null) {
                advanceRound(25, "Tempo esgotado! A palavra era ${currentPrompt.word}", false)
            }
        } else {
            feed.add("✏️ Sua vez de desenhar: ${currentPrompt.word} (${currentPrompt.category})")
            while (timeLeft > 0 && roundBanner == null && !gameEnded) {
                delay(1000)
                timeLeft--
                // Bots react intelligently once player has drawn at least 2 strokes
                if (liveRoomCode == null && localStrokes.size >= 2) {
                    if (timeLeft == 25) {
                        feed.add("LunaNeon: Hmm... parece algo de ${currentPrompt.category.lowercase()}!")
                    } else if (timeLeft == 19 && localStrokes.size >= 3) {
                        feed.add("KaioBeats: Eu sei! É ${currentPrompt.word}!! 🎉")
                        advanceRound(140 + timeLeft * 3, "KaioBeats acertou seu desenho! +${140 + timeLeft * 3} pts", true)
                        return@LaunchedEffect
                    } else if (timeLeft == 11) {
                        feed.add("MayaStar: Acertou na mosca: ${currentPrompt.word}! ✨")
                        advanceRound(110 + timeLeft * 2, "MayaStar adivinhou ${currentPrompt.word}!", true)
                        return@LaunchedEffect
                    }
                }
            }
            if (timeLeft <= 0 && roundBanner == null) {
                val earned = if (localStrokes.isNotEmpty()) 70 else 20
                advanceRound(earned, "Fim da rodada! Palavra: ${currentPrompt.word}", localStrokes.size >= 2)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("draw_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair", tint = Color.White)
                }
                Column {
                    Text(
                        text = if (liveRoomCode != null) "Desenho #$liveRoomCode" else "Desenhe & Adivinhe",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text("Rodada $round/$totalRounds", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeonStatPill(Icons.Rounded.Timer, "${timeLeft}s", if (timeLeft <= 8) NeonMagenta else NeonCyan)
                NeonStatPill(Icons.Rounded.EmojiEvents, "$score", ArcadeGold)
            }
        }

        if (gameEnded) {
            GameVictoryPanel(
                title = if (roundsWon >= 2) "Artista da Festa! 🎨" else "Ótima Partida!",
                subtitle = "Você fez $score pontos em $totalRounds rodadas.",
                accent = NeonCyan,
                onReplay = {
                    round = 1
                    score = 0
                    roundsWon = 0
                    timeLeft = 35
                    localStrokes.clear()
                    feed.clear()
                    gameEnded = false
                },
                onExit = onBack
            )
            return@Column
        }

        // Prompt / Hint Banner
        GlassCard(
            borderColor = if (isPlayerDrawing) NeonCyan.copy(alpha = 0.55f) else ArcadeGold.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isPlayerDrawing) "DESENHE ESTA PALAVRA:" else "ADIVINHE O DESENHO (${currentPrompt.category}):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isPlayerDrawing) currentPrompt.word else currentPrompt.word.mapIndexed { idx, c -> if (idx == 0) c else '_' }.joinToString(" "),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isPlayerDrawing) NeonCyan else ArcadeGold
                    )
                }
                if (liveRoomCode != null) {
                    LiveBadge(text = "SYNC LIVE", accent = VictoryMint)
                } else {
                    NeonStatPill(Icons.Rounded.Lightbulb, currentPrompt.category, ArcadeGold)
                }
            }
        }

        // Drawing Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF171234))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(isPlayerDrawing, selectedColor, selectedWidth, round) {
                        if (!isPlayerDrawing) return@pointerInput
                        detectDragGestures(
                            onDragStart = { offset ->
                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                activeDragPoints.clear()
                                activeDragPoints.add(Offset((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f)))
                            },
                            onDrag = { change, _ ->
                                val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                activeDragPoints.add(Offset(nx, ny))
                            },
                            onDragEnd = {
                                if (activeDragPoints.size >= 2) {
                                    val ptsCopy = activeDragPoints.toList()
                                    localStrokes.add(LocalStroke(selectedColor, selectedWidth, ptsCopy))
                                    val flat = buildList {
                                        val step = (ptsCopy.size / 150).coerceAtLeast(1)
                                        for (i in ptsCopy.indices step step) {
                                            add(ptsCopy[i].x.toDouble())
                                            add(ptsCopy[i].y.toDouble())
                                        }
                                    }
                                    onEmitRemoteStroke?.invoke(
                                        round,
                                        selectedColor.toArgb().toLong() and 0xFFFFFFFFL,
                                        selectedWidth.toDouble(),
                                        flat
                                    )
                                }
                                activeDragPoints.clear()
                            }
                        )
                    }
                    .testTag("draw_canvas")
            ) {
                // Draw remote Firestore strokes first (for live multiplayer rooms)
                remoteStrokes.forEach { stroke ->
                    if (stroke.points.size >= 4) {
                        val path = Path()
                        path.moveTo((stroke.points[0] * size.width).toFloat(), (stroke.points[1] * size.height).toFloat())
                        var i = 2
                        while (i + 1 < stroke.points.size) {
                            path.lineTo((stroke.points[i] * size.width).toFloat(), (stroke.points[i + 1] * size.height).toFloat())
                            i += 2
                        }
                        drawPath(
                            path = path,
                            color = Color(stroke.colorHex.toInt()),
                            style = Stroke(width = stroke.strokeWidth.toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                // Draw local/bot strokes
                localStrokes.forEach { stroke ->
                    drawNormalizedStroke(stroke.points, stroke.color, stroke.width)
                }

                // Active finger stroke
                if (activeDragPoints.size >= 2) {
                    drawNormalizedStroke(activeDragPoints, selectedColor, selectedWidth)
                }
            }

            if (roundBanner != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NightVoid.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(borderColor = VictoryMint) {
                        Text(
                            text = roundBanner!!,
                            style = MaterialTheme.typography.titleLarge,
                            color = VictoryMint,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }
        }

        // Brush Toolbar (when drawing) OR Guess Input (when guessing)
        if (isPlayerDrawing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(palette) { color ->
                        val active = color == selectedColor
                        Surface(
                            shape = CircleShape,
                            color = color,
                            border = BorderStroke(if (active) 3.dp else 1.dp, if (active) Color.White else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { selectedColor = color }
                        ) {}
                    }
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = { if (localStrokes.isNotEmpty()) localStrokes.removeAt(localStrokes.lastIndex) },
                    modifier = Modifier.testTag("draw_undo_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Desfazer", tint = Color.White)
                }
                IconButton(
                    onClick = {
                        localStrokes.clear()
                        onClearRemoteStrokes?.invoke()
                    },
                    modifier = Modifier.testTag("draw_clear_btn")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Limpar", tint = NeonMagenta)
                }
            }
        }

        // Live Feed + Guess Box
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
        ) {
            val displayMessages = if (liveRoomCode != null && remoteMessages.isNotEmpty()) {
                remoteMessages.takeLast(5).map { "${it.senderName}: ${it.text}" }
            } else {
                feed.takeLast(5)
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(displayMessages) { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }

        if (!isPlayerDrawing || liveRoomCode != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = guessInput,
                    onValueChange = { if (it.length <= 40) guessInput = it },
                    placeholder = { Text("Digite seu palpite...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("draw_guess_input")
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VictoryMint,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val guess = guessInput.trim()
                            if (guess.isNotEmpty()) {
                                onEmitRemoteGuess?.invoke(guess)
                                feed.add("$playerName: $guess")
                                if (!isPlayerDrawing && normalizeWord(guess) == normalizeWord(currentPrompt.word)) {
                                    val bonus = 160 + timeLeft * 4
                                    advanceRound(bonus, "ACERTOU! ${currentPrompt.word} (+$bonus pts)", true)
                                }
                                guessInput = ""
                            }
                        }
                        .testTag("draw_guess_send")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar palpite", tint = NightVoid)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNormalizedStroke(
    points: List<Offset>,
    color: Color,
    width: Float
) {
    if (points.size < 2) return
    val path = Path()
    path.moveTo(points[0].x * size.width, points[0].y * size.height)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x * size.width, points[i].y * size.height)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
fun GameVictoryPanel(
    title: String,
    subtitle: String,
    accent: Color,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassCard(
            borderColor = accent,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(56.dp))
                Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onReplay,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = NightVoid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Jogar Novamente", style = MaterialTheme.typography.titleMedium)
                }
                Button(
                    onClick = onExit,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceVariant, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Voltar ao Lobby")
                }
            }
        }
    }
}
