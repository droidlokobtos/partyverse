package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Sensors
import com.example.data.AvatarConfig
import com.example.data.PartyGameContent
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlin.random.Random

private data class SpaceModuleSensor(
    val moduleName: String,
    val isSabotaged: Boolean,
    val roomLocation: String,
    val telemetryLog: String
)

private enum class SpacePhase {
    SHIP_DECK,
    MEETING_VOTE,
    FINISHED
}

@Composable
fun SpaceWerewolfScreen(
    playerName: String,
    playerAvatar: AvatarConfig,
    onFinishGame: (score: Int, won: Boolean, summary: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var seed by remember { mutableIntStateOf(Random.nextInt(10000)) }
    val sabotagedIdx = remember(seed) { Random.nextInt(0, 4) }

    val modules = remember(seed) {
        val rooms = PartyGameContent.spaceRooms
        val moduleNames = listOf(
            "Módulo de Energia",
            "Módulo de Navegação",
            "Módulo de Comunicação",
            "Suporte de Vida"
        )
        moduleNames.mapIndexed { idx, name ->
            val sabotaged = idx == sabotagedIdx
            val room = if (sabotaged) "Reator (alerta crítico!)" else rooms[(idx + 1) % rooms.size]
            val log = if (sabotaged) {
                "Pico de tensão fora do padrão no circuito interno — requer isolamento imediato."
            } else {
                "Sensores calibrados e temperatura estável em $room."
            }
            SpaceModuleSensor(name, sabotaged, room, log)
        }
    }

    var phase by remember(seed) { mutableStateOf(SpacePhase.SHIP_DECK) }
    var selectedRoom by remember(seed) { mutableStateOf("Reator") }
    var reactorDone by remember(seed) { mutableStateOf(false) }
    var shieldDone by remember(seed) { mutableStateOf(false) }
    var engineDone by remember(seed) { mutableStateOf(false) }
    var shieldNextStep by remember(seed) { mutableIntStateOf(1) }
    val engineSwitches = remember(seed) { mutableStateListOf(false, true, false) }

    var selectedSuspect by remember(seed) { mutableIntStateOf(-1) }
    var wonMatch by remember(seed) { mutableStateOf(false) }
    var endSummary by remember(seed) { mutableStateOf("") }

    val tasksCompleted = listOf(reactorDone, shieldDone, engineDone).count { it }

    fun finishSpaceMatch(won: Boolean, summary: String, score: Int) {
        wonMatch = won
        endSummary = summary
        phase = SpacePhase.FINISHED
        onFinishGame(score, won, summary)
    }

    // Reactor oscillating bar
    val reactorTransition = rememberInfiniteTransition(label = "reactor")
    val reactorPos by reactorTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "reactorPos"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("space_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Sair", tint = Color.White)
                }
                Column {
                    Text("Lobo Espacial", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Tripulante: $playerName", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
            LiveBadge(text = "TAREFAS $tasksCompleted/3", accent = VictoryMint)
        }

        if (phase == SpacePhase.FINISHED) {
            GameVictoryPanel(
                title = if (wonMatch) "Nave Salva! 🚀" else "Sabotagem Total!",
                subtitle = endSummary,
                accent = if (wonMatch) VictoryMint else AlertCoral,
                onReplay = { seed = Random.nextInt(100000) },
                onExit = onBack
            )
            return@Column
        }

        // Progress Bar
        LinearProgressIndicator(
            progress = { tasksCompleted / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = VictoryMint,
            trackColor = NightSurfaceVariant
        )

        when (phase) {
            SpacePhase.SHIP_DECK -> {
                // Room Navigator Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Reator", "Escudos", "Motores", "Radar")) { room ->
                        val active = selectedRoom == room
                        val done = (room == "Reator" && reactorDone) || (room == "Escudos" && shieldDone) || (room == "Motores" && engineDone)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) ElectricViolet.copy(alpha = 0.35f) else NightSurfaceVariant,
                            border = BorderStroke(1.dp, if (done) VictoryMint else if (active) NeonCyan else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedRoom = room }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (done) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = VictoryMint, modifier = Modifier.size(16.dp))
                                Text(room, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }

                // Interactive Room Mini-Task Panel
                GlassCard(
                    borderColor = NeonCyan.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (selectedRoom) {
                            "Reator" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("⚡ Calibrar Núcleo do Reator", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                    Text(
                                        "Toque em ESTABILIZAR quando o pulso de energia estiver no meio (entre 35% e 65%)!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    val inZone = reactorPos in 0.32f..0.68f
                                    LinearProgressIndicator(
                                        progress = { reactorPos },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        color = if (inZone) VictoryMint else NeonMagenta,
                                        trackColor = NightSurfaceVariant
                                    )
                                    Text(
                                        text = if (reactorDone) "Reator estabilizado! ✅" else if (inZone) "AGORA! ZONA VERDE!" else "Aguarde a zona verde...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (reactorDone || inZone) VictoryMint else ArcadeGold
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (reactorPos in 0.25f..0.75f) {
                                            reactorDone = true
                                            if (shieldDone && engineDone) {
                                                finishSpaceMatch(true, "Todas as tarefas da nave foram concluídas!", 300)
                                            }
                                        }
                                    },
                                    enabled = !reactorDone,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VictoryMint, contentColor = NightVoid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("space_reactor_btn")
                                ) {
                                    Text(if (reactorDone) "Concluído" else "ESTABILIZAR NÚCLEO")
                                }
                            }

                            "Escudos" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("🛡️ Sequência dos Escudos", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                    Text("Ative os 4 painéis na ordem: 1 → 2 → 3 → 4", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        listOf(3, 1, 4, 2).forEach { num ->
                                            val activated = num < shieldNextStep || shieldDone
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (activated) VictoryMint.copy(alpha = 0.28f) else NightSurfaceVariant,
                                                border = BorderStroke(2.dp, if (activated) VictoryMint else NeonCyan),
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable(enabled = !shieldDone) {
                                                        if (num == shieldNextStep) {
                                                            shieldNextStep++
                                                            if (shieldNextStep > 4) {
                                                                shieldDone = true
                                                                if (reactorDone && engineDone) {
                                                                    finishSpaceMatch(true, "Todas as tarefas da nave foram concluídas!", 300)
                                                                }
                                                            }
                                                        } else {
                                                            shieldNextStep = 1
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("$num", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                                }
                                            }
                                        }
                                    }
                                    if (shieldDone) {
                                        Text("Escudos 100% carregados! ✅", style = MaterialTheme.typography.labelLarge, color = VictoryMint)
                                    }
                                }
                            }

                            "Motores" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("🚀 Alinhar Propulsores", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                    Text("Deixe todas as 3 chaves de propulsão ligadas (VERDE)!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        engineSwitches.forEachIndexed { idx, isOn ->
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isOn) VictoryMint.copy(alpha = 0.28f) else AlertCoral.copy(alpha = 0.22f),
                                                border = BorderStroke(2.dp, if (isOn) VictoryMint else AlertCoral),
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable(enabled = !engineDone) {
                                                        engineSwitches[idx] = !engineSwitches[idx]
                                                        if (engineSwitches.all { it }) {
                                                            engineDone = true
                                                            if (reactorDone && shieldDone) {
                                                                finishSpaceMatch(true, "Todos os sistemas da nave estão operacionais!", 300)
                                                            }
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.Build, contentDescription = null, tint = if (isOn) VictoryMint else AlertCoral)
                                                }
                                            }
                                        }
                                    }
                                    if (engineDone) {
                                        Text("Motores alinhados! ✅", style = MaterialTheme.typography.labelLarge, color = VictoryMint)
                                    }
                                }
                            }

                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("📡 Sensores da Nave", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                                    Text("Última leitura de telemetria por módulo:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    modules.forEach { module ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Sensors,
                                                contentDescription = null,
                                                tint = if (module.roomLocation.contains("alerta")) AlertCoral else NeonCyan,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(module.moduleName, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
                                            Text(
                                                text = module.roomLocation,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (module.roomLocation.contains("alerta")) AlertCoral else NeonCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Emergency Diagnostic Trigger
                        Button(
                            onClick = { phase = SpacePhase.MEETING_VOTE },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("space_emergency_btn")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ISOLAMENTO DE EMERGÊNCIA", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            SpacePhase.MEETING_VOTE -> {
                Text(
                    text = "Analise a telemetria e isole o módulo sabotado:",
                    style = MaterialTheme.typography.titleSmall,
                    color = AlertCoral
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(modules) { idx, module ->
                        val selected = idx == selectedSuspect
                        GlassCard(
                            borderColor = if (selected) AlertCoral else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { selectedSuspect = idx }
                                .testTag("space_suspect_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sensors,
                                    contentDescription = null,
                                    tint = if (selected) AlertCoral else NeonCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${module.moduleName} • ${module.roomLocation}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(module.telemetryLog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { phase = SpacePhase.SHIP_DECK },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NightSurfaceVariant, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Voltar à Nave")
                    }
                    Button(
                        onClick = {
                            val chosen = modules[selectedSuspect]
                            if (chosen.isSabotaged) {
                                finishSpaceMatch(true, "${chosen.moduleName} foi isolado com sucesso!", 320 + tasksCompleted * 40)
                            } else {
                                val realSabotaged = modules[sabotagedIdx].moduleName
                                finishSpaceMatch(false, "${chosen.moduleName} estava intacto! A sabotagem estava em $realSabotaged.", 100 + tasksCompleted * 25)
                            }
                        },
                        enabled = selectedSuspect >= 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp)
                            .testTag("space_eject_btn")
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ISOLAR")
                    }
                }
            }

            SpacePhase.FINISHED -> Unit
        }
    }
}
