package com.example.ui.screens

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.viewmodel.VoiceRoomAudioViewModel
import com.google.firebase.firestore.FirebaseFirestore
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.ChairAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PartySoundEngine
import com.example.data.AvatarConfig
import com.example.data.GameType
import com.example.data.PartyGameContent
import com.example.data.PartyRoom
import com.example.data.RoomMessage
import com.example.data.RoomMessageType
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.NeonEqualizerBanner
import com.example.ui.components.PartyAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint
import kotlinx.coroutines.delay

@Composable
fun LivePartyRoomScreen(
    room: PartyRoom,
    profile: UserProfile,
    messages: List<RoomMessage>,
    onBack: () -> Unit,
    onSendMessage: (String, RoomMessageType) -> Unit,
    onSelectSeat: (Int?) -> Unit,
    onShowToast: (String) -> Unit,
    onLaunchLiveDraw: () -> Unit,
    onLaunchGame: (GameType) -> Unit,
    onLaunchVoiceLive: () -> Unit,
    onLaunchStage3D: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val voiceAudioViewModel: VoiceRoomAudioViewModel = viewModel(
        key = "voice_${room.id}_${profile.userId}",
        factory = viewModelFactory {
            initializer {
                VoiceRoomAudioViewModel(
                    context.applicationContext,
                    FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id)),
                    room.id,
                    profile.userId
                )
            }
        }
    )
    val voiceAudioState by voiceAudioViewModel.state.collectAsStateWithLifecycle()
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceAudioViewModel.connect(room.memberUids)
        } else {
            Toast.makeText(context, "Permita o microfone para falar na sala.", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(voiceAudioViewModel) {
        onDispose { voiceAudioViewModel.disconnect() }
    }

    LaunchedEffect(room.memberUids, voiceAudioState.isActive) {
        if (voiceAudioState.isActive) voiceAudioViewModel.updateParticipants(room.memberUids)
    }

    var chatInput by remember { mutableStateOf("") }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }
    var localBotMessages by remember { mutableStateOf<List<RoomMessage>>(emptyList()) }
    var botReplyNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(floatingEmoji) {
        if (floatingEmoji != null) {
            delay(1300L)
            floatingEmoji = null
        }
    }

    LaunchedEffect(botReplyNonce) {
        if (botReplyNonce > 0) {
            delay(950L)
            val bot = PartyGameContent.partyBots[botReplyNonce % 3]
            val reply = PartyGameContent.botChatReplies[botReplyNonce % PartyGameContent.botChatReplies.size]
            localBotMessages = (localBotMessages + RoomMessage(
                id = "bot_local_$botReplyNonce",
                roomId = room.id,
                senderId = bot.id,
                senderName = bot.name,
                text = reply,
                messageType = RoomMessageType.CHAT.name,
                visibleToRoom = true
            )).takeLast(12)
        }
    }

    val combinedMessages = remember(messages, localBotMessages) {
        messages + localBotMessages
    }

    val seats = remember(room.seatUids, profile.userId, profile.nickname, profile.avatarSkin, profile.avatarHair, profile.avatarAura) {
        List(8) { index ->
            val occupantId = room.seatUids.getOrNull(index).orEmpty()
            when {
                occupantId.isBlank() -> SeatOccupant("Livre", AvatarConfig(), occupied = false, isSelf = false)
                occupantId == profile.userId -> SeatOccupant(profile.nickname, profile.toAvatarConfig(), occupied = true, isSelf = true)
                else -> SeatOccupant("Jogador ${occupantId.takeLast(4)}", AvatarConfig(), occupied = true, isSelf = false)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0F40), NightVoid)))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Room Bar with Copy Code & Share Invite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("room_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                }
                Column {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "#${room.roomCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeGold,
                            modifier = Modifier.clickable {
                                clipboard.setText(AnnotatedString(room.roomCode))
                                PartySoundEngine.playTap()
                                onShowToast("Código #${room.roomCode} copiado!")
                            }
                        )
                        Text("• ${room.memberUids.size} na sala · ${room.seatUids.count { it.isNotBlank() }}/8 no palco", style = MaterialTheme.typography.labelSmall, color = VictoryMint)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(room.roomCode))
                        PartySoundEngine.playTap()
                        onShowToast("Código #${room.roomCode} copiado!")
                    },
                    modifier = Modifier.testTag("room_copy_code_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar código", tint = ArcadeGold)
                }
                IconButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Bora jogar no PartyVerse! Entre na minha sala \"${room.title}\" usando o código: ${room.roomCode}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Convidar para a sala"))
                    },
                    modifier = Modifier.testTag("room_share_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Convidar amigos", tint = NeonCyan)
                }
                Surface(
                    shape = CircleShape,
                    color = if (!voiceAudioState.isActive || voiceAudioState.isMuted) NightSurfaceVariant else VictoryMint.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, if (!voiceAudioState.isActive || voiceAudioState.isMuted) Color.Gray else VictoryMint),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            PartySoundEngine.playTap()
                            if (!voiceAudioState.isActive) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) voiceAudioViewModel.connect(room.memberUids)
                                else microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                voiceAudioViewModel.toggleMute()
                            }
                        }
                        .testTag("room_mic_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (voiceAudioState.isActive && !voiceAudioState.isMuted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = when {
                                !voiceAudioState.isActive -> "Entrar na conversa de voz"
                                voiceAudioState.isMuted -> "Ativar microfone"
                                else -> "Silenciar microfone"
                            },
                            tint = if (voiceAudioState.isActive && !voiceAudioState.isMuted) VictoryMint else Color.Gray
                        )
                    }
                }
            }
        }

        if (voiceAudioState.isActive || voiceAudioState.error != null) {
            Text(
                text = voiceAudioState.error ?: when {
                    voiceAudioState.connectedPeers > 0 ->
                        "Áudio conectado com ${voiceAudioState.connectedPeers} participante(s)"
                    voiceAudioState.activePeers > 0 ->
                        "Conectando áudio com ${voiceAudioState.activePeers} participante(s)"
                    else -> "Microfone ativo · aguardando outros participantes"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (voiceAudioState.error != null) Color(0xFFFF7A7A) else VictoryMint,
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp)
            )
        }

        // 8-Seat Interactive Party Stage + Floating Emoji Burst
        Box(modifier = Modifier.fillMaxWidth()) {
            GlassCard(
                borderColor = NeonMagenta.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveBadge(text = "PALCO AO VIVO", accent = NeonMagenta)
                        Text("Toque para subir ou sair do palco", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        userScrollEnabled = false
                    ) {
                        itemsIndexed(seats) { index, seat ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        when {
                                            seat.isSelf -> {
                                                PartySoundEngine.playTap()
                                                onSelectSeat(null)
                                            }
                                            !seat.occupied -> {
                                                PartySoundEngine.playTap()
                                                onSelectSeat(index)
                                            }
                                            else -> onShowToast("Esse assento já está ocupado.")
                                        }
                                    }
                                    .padding(4.dp)
                            ) {
                                if (seat.occupied) {
                                    PartyAvatar(
                                        config = seat.avatar,
                                        size = 52.dp,
                                        speaking = seat.isSelf && voiceAudioState.isActive && !voiceAudioState.isMuted
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = NightSurfaceVariant,
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.ChairAlt, contentDescription = "Assento livre", tint = NeonCyan.copy(alpha = 0.7f))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = seat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (seat.isSelf) NeonCyan else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = floatingEmoji != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.Center)
            ) {
                Surface(
                    shape = CircleShape,
                    color = NightVoid.copy(alpha = 0.75f),
                    border = BorderStroke(2.dp, NeonMagenta)
                ) {
                    Text(
                        text = floatingEmoji ?: "",
                        fontSize = 36.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        // Launch Party Games directly from Room
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Button(
                    onClick = onLaunchLiveDraw,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NightVoid),
                    modifier = Modifier.testTag("room_launch_draw")
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Desenhar Ao Vivo")
                }
            }
            item {
                Button(
                    onClick = { onLaunchGame(GameType.MIC_GRAB) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryMint, contentColor = NightVoid)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pegue o Mic")
                }
            }
            item {
                Button(
                    onClick = { onLaunchGame(GameType.WHO_SPY) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid)
                ) {
                    Text("Espião")
                }
            }
            item {
                Button(
                    onClick = { onLaunchGame(GameType.SPACE_WEREWOLF) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = Color.White)
                ) {
                    Text("Lobo Espacial")
                }
            }
            item {
                Button(
                    onClick = { onLaunchGame(GameType.SPEED_QUIZ) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White)
                ) {
                    Text("Duelo")
                }
            }
            item {
                Button(
                    onClick = onLaunchVoiceLive,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                    modifier = Modifier.testTag("room_launch_voice_live")
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Voz Ao Vivo")
                }
            }
            item {
                Button(
                    onClick = onLaunchStage3D,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = Color.White),
                    modifier = Modifier.testTag("room_launch_stage_3d")
                ) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Palco 3D")
                }
            }
        }

        // Live Chat Feed
        GlassCard(
            borderColor = NeonCyan.copy(alpha = 0.25f),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(combinedMessages, key = { it.id.ifBlank { "${it.senderId}_${it.text.hashCode()}" } }) { msg ->
                    val accent = when (msg.parsedType) {
                        RoomMessageType.SYSTEM -> ArcadeGold
                        RoomMessageType.REACTION -> NeonMagenta
                        RoomMessageType.GUESS -> VictoryMint
                        RoomMessageType.CHAT -> NeonCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NightSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${msg.senderName}: ",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Emoji Reaction Bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PartyGameContent.quickEmojis) { emoji ->
                Surface(
                    shape = CircleShape,
                    color = NightSurfaceVariant,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable {
                            floatingEmoji = emoji
                            PartySoundEngine.playTap()
                            onSendMessage("Mandou $emoji na festa!", RoomMessageType.REACTION)
                            botReplyNonce++
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }
        }

        // Chat Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = { if (it.length <= 200) chatInput = it },
                placeholder = { Text("Fale com a sala...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("room_chat_input")
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NeonCyan,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        if (chatInput.isNotBlank()) {
                            PartySoundEngine.playTap()
                            onSendMessage(chatInput, RoomMessageType.CHAT)
                            chatInput = ""
                            botReplyNonce++
                        }
                    }
                    .testTag("room_chat_send")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar", tint = NightVoid)
                }
            }
        }
    }
}

private data class SeatOccupant(
    val name: String,
    val avatar: AvatarConfig,
    val occupied: Boolean,
    val isSelf: Boolean
)
