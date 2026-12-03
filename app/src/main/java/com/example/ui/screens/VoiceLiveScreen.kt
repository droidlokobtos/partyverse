package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.audio.PartySoundEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import com.example.viewmodel.LiveVoiceOption
import com.example.viewmodel.LiveVoicePersona
import com.example.viewmodel.LiveVoiceUiState
import com.example.viewmodel.LiveVoiceViewModel
import com.example.viewmodel.VoiceTranscriptItem

@Composable
fun VoiceLiveScreen(
    playerName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val voiceViewModel: LiveVoiceViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                LiveVoiceViewModel(app.applicationContext)
            }
        }
    )

    val uiState by voiceViewModel.uiState.collectAsStateWithLifecycle()
    val selectedPersona by voiceViewModel.selectedPersona.collectAsStateWithLifecycle()
    val selectedVoice by voiceViewModel.selectedVoice.collectAsStateWithLifecycle()
    val transcripts by voiceViewModel.transcripts.collectAsStateWithLifecycle()
    val statusNote by voiceViewModel.statusNote.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var textMessage by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        permissionDenied = !granted
        if (granted) {
            voiceViewModel.startConversation()
        }
    }

    BackHandler {
        voiceViewModel.stopConversation()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceViewModel.stopConversation()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(transcripts.size, transcripts.lastOrNull()?.text) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    val isActive = uiState is LiveVoiceUiState.Connected
    val isConnecting = uiState is LiveVoiceUiState.Connecting

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1D0E47), NightVoid)))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = {
                        voiceViewModel.stopConversation()
                        onBack()
                    },
                    modifier = Modifier.testTag("voice_live_back_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.voice_live_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Olá, $playerName • Áudio em tempo real",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiveBadge(
                    text = if (isActive) "AO VIVO" else "LIVE API",
                    accent = if (isActive) VictoryMint else NeonCyan
                )
                if (transcripts.isNotEmpty()) {
                    IconButton(
                        onClick = { voiceViewModel.clearTranscripts() },
                        modifier = Modifier.testTag("voice_live_clear_btn")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Limpar transcrições",
                            tint = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }

        // Animated Live Voice Orb & Session CTA
        GlassCard(
            borderColor = when {
                isActive -> VictoryMint.copy(alpha = 0.65f)
                uiState is LiveVoiceUiState.Error -> AlertCoral.copy(alpha = 0.6f)
                else -> ElectricViolet.copy(alpha = 0.45f)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VoicePulseOrb(
                    isConnected = isActive,
                    isConnecting = isConnecting,
                    modifier = Modifier.size(116.dp)
                )

                Text(
                    text = when (uiState) {
                        LiveVoiceUiState.Idle -> selectedPersona.subtitle
                        LiveVoiceUiState.Connecting -> "Conectando sessão de voz ao vivo..."
                        LiveVoiceUiState.Connected -> "Ouvindo e respondendo em tempo real (pode interromper!)"
                        is LiveVoiceUiState.Error -> (uiState as LiveVoiceUiState.Error).message
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (uiState is LiveVoiceUiState.Error) AlertCoral else Color.White,
                    textAlign = TextAlign.Center
                )

                if (statusNote != null) {
                    Text(
                        text = statusNote ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        textAlign = TextAlign.Center
                    )
                }

                if (permissionDenied && !hasAudioPermission) {
                    Text(
                        text = "Ative a permissão de microfone nas configurações ou tente permitir novamente para conversar por voz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArcadeGold,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        PartySoundEngine.playTap()
                        if (isActive || isConnecting) {
                            voiceViewModel.stopConversation()
                        } else if (hasAudioPermission) {
                            voiceViewModel.startConversation()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isActive || isConnecting) AlertCoral else NeonCyan,
                        contentColor = if (isActive || isConnecting) Color.White else NightVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("voice_live_toggle_btn")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Conectando... Toque para cancelar")
                    } else if (isActive) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Encerrar Conversa")
                    } else {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (hasAudioPermission) "Iniciar Conversa por Voz" else "Permitir Microfone e Falar")
                    }
                }
            }
        }

        // Persona & Voice Selectors (locked while streaming)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Modo da conversa",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LiveVoicePersona.entries) { persona ->
                    FilterChip(
                        selected = selectedPersona == persona,
                        onClick = { voiceViewModel.selectPersona(persona) },
                        enabled = !isActive && !isConnecting,
                        label = { Text(persona.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonMagenta.copy(alpha = 0.25f),
                            selectedLabelColor = NeonMagenta
                        )
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Voz:", style = MaterialTheme.typography.labelMedium, color = ArcadeGold)
                    }
                }
                items(LiveVoiceOption.entries) { voice ->
                    FilterChip(
                        selected = selectedVoice == voice,
                        onClick = { voiceViewModel.selectVoice(voice) },
                        enabled = !isActive && !isConnecting,
                        label = { Text(voice.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArcadeGold.copy(alpha = 0.22f),
                            selectedLabelColor = ArcadeGold
                        )
                    )
                }
            }
        }

        // Live Transcriptions Feed
        GlassCard(
            borderColor = NeonCyan.copy(alpha = 0.28f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (transcripts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = NeonCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Transcrição ao vivo aparecerá aqui",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Fale naturalmente em português após conectar — o áudio e o texto chegam em tempo real.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(transcripts, key = { it.id }) { item ->
                        TranscriptBubble(item = item, playerName = playerName)
                    }
                }
            }
        }

        // Optional mid-session text input while listening in voice mode
        if (isActive) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textMessage,
                    onValueChange = { if (it.length <= 240) textMessage = it },
                    placeholder = { Text("Ou envie texto na sessão...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_live_text_input")
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NeonCyan,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (textMessage.isNotBlank()) {
                                PartySoundEngine.playTap()
                                voiceViewModel.sendTextInSession(textMessage)
                                textMessage = ""
                            }
                        }
                        .testTag("voice_live_text_send")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar texto",
                            tint = NightVoid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptBubble(
    item: VoiceTranscriptItem,
    playerName: String
) {
    val accent = if (item.isUser) NeonCyan else NeonMagenta
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (item.isUser) NightSurfaceVariant else NightSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (item.isUser) playerName else "PartyVerse Voz",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun VoicePulseOrb(
    isConnected: Boolean,
    isConnecting: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voiceOrb")
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnected) 750 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = minOf(size.width, size.height) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val primaryColor = when {
                isConnected -> VictoryMint
                isConnecting -> ArcadeGold
                else -> NeonCyan
            }
            val secondaryColor = if (isConnected) NeonCyan else NeonMagenta

            drawCircle(
                color = primaryColor.copy(alpha = if (isConnected || isConnecting) 0.22f * pulse else 0.12f),
                radius = r * pulse,
                center = center
            )
            drawCircle(
                color = secondaryColor.copy(alpha = 0.45f),
                radius = r * 0.74f,
                center = center,
                style = Stroke(width = 4.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.9f), secondaryColor.copy(alpha = 0.65f)),
                    center = center,
                    radius = r * 0.56f
                ),
                radius = r * 0.52f,
                center = center
            )
        }
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                    contentDescription = "Status da conversa por voz",
                    tint = NightVoid,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
