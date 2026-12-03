package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.data.AvatarConfig
import com.example.data.CommunityStage
import com.example.data.StageLightingTheme
import com.example.data.StagePreset
import com.example.data.StageSceneMode
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.PartyAvatar
import com.example.ui.components.Stage3DViewport
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@Composable
fun Stage3DScreen(
    profile: UserProfile,
    currentUserId: String,
    presets: List<StagePreset>,
    communityStages: List<CommunityStage>,
    initialSceneMode: StageSceneMode = StageSceneMode.AVATAR_3D,
    defaultLightingTheme: StageLightingTheme = StageLightingTheme.NEON_CYBER,
    defaultPedestalStyle: Int = 0,
    defaultAutoRotate: Boolean = true,
    onSavePreset: (
        name: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        yawDeg: Double,
        pitchDeg: Double,
        zoom: Double,
        avatar: AvatarConfig
    ) -> Unit,
    onDeletePreset: (String) -> Unit,
    onPublishCommunityStage: (
        title: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        avatar: AvatarConfig
    ) -> Unit,
    onCheerCommunityStage: (String) -> Unit,
    onDeleteCommunityStage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var sceneMode by remember(initialSceneMode) { mutableStateOf(initialSceneMode) }
    var lightingTheme by remember { mutableStateOf(defaultLightingTheme) }
    var pedestalStyle by remember { mutableIntStateOf(defaultPedestalStyle.coerceIn(0, 3)) }
    var previewAvatar by remember(profile.userId) { mutableStateOf(profile.toAvatarConfig()) }
    var previewLabel by remember { mutableStateOf<String?>(null) }

    var yawDeg by remember { mutableFloatStateOf(24f) }
    var pitchDeg by remember { mutableFloatStateOf(-14f) }
    var zoom by remember { mutableFloatStateOf(1.02f) }
    var autoRotate by remember { mutableStateOf(defaultAutoRotate) }

    var activeCloudTab by remember { mutableIntStateOf(0) } // 0 = Meus Presets 3D, 1 = Galeria 3D
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showPublishDialog by remember { mutableStateOf(false) }

    val pedestalLabels = remember { listOf("Octágono", "Estrela VIP", "Nave", "Pódio Arcade") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("stage3d_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Palco 3D Nativo", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            LiveBadge(text = "360°", accent = NeonCyan)
                        }
                        Text(
                            text = previewLabel ?: "Arraste para girar em 3D ou dê zoom com dois dedos",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (previewLabel != null) {
                    TextButton(
                        onClick = {
                            previewAvatar = profile.toAvatarConfig()
                            previewLabel = null
                        }
                    ) {
                        Text("Meu Look", color = ArcadeGold)
                    }
                }
            }
        }

        // Interactive 3D Viewport Card
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Stage3DViewport(
                        sceneMode = sceneMode,
                        avatar = previewAvatar,
                        lightingTheme = lightingTheme,
                        pedestalStyle = pedestalStyle,
                        yawDeg = yawDeg,
                        pitchDeg = pitchDeg,
                        zoom = zoom,
                        autoRotate = autoRotate,
                        onRotateDelta = { dYaw, dPitch, zoomMult ->
                            yawDeg = ((yawDeg + dYaw) % 360f)
                            pitchDeg = (pitchDeg + dPitch).coerceIn(-68f, 28f)
                            zoom = (zoom * zoomMult).coerceIn(0.65f, 1.70f)
                        },
                        onTouchActiveChanged = { touching ->
                            if (touching && autoRotate) autoRotate = false
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("stage3d_canvas")
                    )

                    // Top-left Scene Mode Switcher Overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StageSceneMode.entries.forEach { mode ->
                            val selected = sceneMode == mode
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) NeonCyan else NightVoid.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, if (selected) NeonCyan else Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        sceneMode = mode
                                        PartySoundEngine.playTap()
                                    }
                                    .testTag("stage3d_mode_${mode.name}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) NightVoid else Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Top-right Camera Controls Overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NightVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    autoRotate = !autoRotate
                                    PartySoundEngine.playTap()
                                }
                                .testTag("stage3d_autorotate_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (autoRotate) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (autoRotate) "Pausar rotação" else "Girar automaticamente",
                                    tint = NeonMagenta,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = NightVoid.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    yawDeg = 24f
                                    pitchDeg = -14f
                                    zoom = 1.02f
                                    PartySoundEngine.playTap()
                                }
                                .testTag("stage3d_reset_cam_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = "Centralizar câmera",
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Bottom-left Live Angles HUD
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NightVoid.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Yaw ${yawDeg.toInt()}° • Pitch ${pitchDeg.toInt()}° • ${"%.1f".format(zoom)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Stage Customization Controls (Zoom, Lighting, Pedestal & Save/Publish Actions)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Text("Zoom e Luzes do Palco", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Text("${"%.2f".format(zoom)}x", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                    }

                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 0.65f..1.70f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = NightSurfaceVariant
                        )
                    )

                    Text("Iluminação:", style = MaterialTheme.typography.labelMedium, color = ArcadeGold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StageLightingTheme.entries) { theme ->
                            FilterChip(
                                selected = lightingTheme == theme,
                                onClick = { lightingTheme = theme },
                                label = { Text(theme.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("Pedestal 3D:", style = MaterialTheme.typography.labelMedium, color = VictoryMint)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(pedestalLabels) { index, label ->
                            FilterChip(
                                selected = pedestalStyle == index,
                                onClick = { pedestalStyle = index },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VictoryMint.copy(alpha = 0.22f),
                                    selectedLabelColor = VictoryMint
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showSavePresetDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NightVoid),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stage3d_save_preset_btn")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salvar Preset", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { showPublishDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("stage3d_publish_btn")
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publicar 3D", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Cloud Collections Switcher (My Presets vs Community 3D Gallery)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = activeCloudTab == 0,
                    onClick = { activeCloudTab = 0 },
                    label = { Text("Meus Presets 3D (${presets.size})") },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("stage3d_tab_presets")
                )
                FilterChip(
                    selected = activeCloudTab == 1,
                    onClick = { activeCloudTab = 1 },
                    label = { Text("Galeria 3D (${communityStages.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("stage3d_tab_community")
                )
            }
        }

        if (activeCloudTab == 0) {
            if (presets.isEmpty()) {
                item {
                    GlassCard(borderColor = NeonCyan.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Nenhum preset 3D salvo ainda", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                "Salve seu ângulo de câmera, luzes, pedestal e look do avatar na nuvem para carregar em segundos!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(presets, key = { it.id }) { preset ->
                    GlassCard(
                        borderColor = NeonCyan.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                sceneMode = preset.parsedSceneMode
                                lightingTheme = preset.parsedLightingTheme
                                pedestalStyle = preset.pedestalStyle.toInt().coerceIn(0, 3)
                                yawDeg = preset.yawDeg.toFloat()
                                pitchDeg = preset.pitchDeg.toFloat()
                                zoom = preset.zoom.toFloat().coerceIn(0.65f, 1.70f)
                                previewAvatar = preset.toAvatarConfig()
                                previewLabel = "Preset: ${preset.name}"
                                autoRotate = false
                                PartySoundEngine.playTap()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PartyAvatar(config = preset.toAvatarConfig(), size = 44.dp)
                                Column {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${preset.parsedSceneMode.label} • ${preset.parsedLightingTheme.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                            }
                            IconButton(onClick = { onDeletePreset(preset.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover preset", tint = AlertCoral)
                            }
                        }
                    }
                }
            }
        } else {
            if (communityStages.isEmpty()) {
                item {
                    GlassCard(borderColor = ElectricViolet.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Galeria 3D vazia por enquanto", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                "Publique seu primeiro Palco 3D para que outros jogadores possam girar seu avatar e enviar aplausos!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(communityStages, key = { it.id }) { item ->
                    GlassCard(
                        borderColor = NeonMagenta.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PartyAvatar(config = item.toAvatarConfig(), size = 46.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "por ${item.authorName} • ${item.parsedSceneMode.label} • ${item.parsedLightingTheme.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        sceneMode = item.parsedSceneMode
                                        lightingTheme = item.parsedLightingTheme
                                        pedestalStyle = item.pedestalStyle.toInt().coerceIn(0, 3)
                                        previewAvatar = item.toAvatarConfig()
                                        previewLabel = "${item.title} (${item.authorName})"
                                        autoRotate = true
                                        PartySoundEngine.playTap()
                                    }
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = "Ver em 3D", tint = NeonCyan)
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = NeonMagenta.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            PartySoundEngine.playTap()
                                            onCheerCommunityStage(item.id)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = "Aplaudir", tint = NeonMagenta, modifier = Modifier.size(15.dp))
                                        Text("${item.cheersCount}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                                if (item.authorId == currentUserId) {
                                    IconButton(onClick = { onDeleteCommunityStage(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir palco", tint = AlertCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("${sceneMode.label} ${lightingTheme.label}".take(32)) }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = NightSurface,
            title = { Text("Salvar Preset 3D na Nuvem", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { if (it.length <= 32) presetName = it },
                    label = { Text("Nome do preset (2-32 chars)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = presetName.trim().length >= 2,
                    onClick = {
                        showSavePresetDialog = false
                        onSavePreset(
                            presetName,
                            sceneMode,
                            lightingTheme,
                            pedestalStyle,
                            yawDeg.toDouble(),
                            pitchDeg.toDouble(),
                            zoom.toDouble(),
                            previewAvatar
                        )
                    }
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showPublishDialog) {
        var stageTitle by remember { mutableStateOf("Palco de ${profile.nickname}".take(40)) }
        AlertDialog(
            onDismissRequest = { showPublishDialog = false },
            containerColor = NightSurface,
            title = { Text("Publicar na Galeria 3D", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = stageTitle,
                    onValueChange = { if (it.length <= 40) stageTitle = it },
                    label = { Text("Título da vitrine 3D") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = stageTitle.trim().length >= 2,
                    onClick = {
                        showPublishDialog = false
                        onPublishCommunityStage(
                            stageTitle,
                            sceneMode,
                            lightingTheme,
                            pedestalStyle,
                            previewAvatar
                        )
                        activeCloudTab = 1
                    }
                ) {
                    Text("Publicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPublishDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
