package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.audio.PartySoundEngine
import com.example.data.PartySettings
import com.example.data.StageLightingTheme
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String?,
    settings: PartySettings,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleMuteMicOnJoin: (Boolean) -> Unit,
    onToggleRoomAlerts: (Boolean) -> Unit,
    onToggleStage3dAutoRotate: (Boolean) -> Unit,
    onSelectStageLighting: (StageLightingTheme) -> Unit,
    onSelectPedestalStyle: (Int) -> Unit,
    onTogglePublicLeaderboard: (Boolean) -> Unit,
    onOpenStage3D: () -> Unit,
    onOpenAdmin: (() -> Unit)? = null,
    onResetDefaults: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val haptics = LocalHapticFeedback.current
    val pedestalLabels = listOf("Octágono", "Estrela VIP", "Nave", "Pódio Arcade")
    var showResetConfirm by remember { mutableStateOf(false) }

    fun triggerFeedback() {
        PartySoundEngine.hapticsEnabled = settings.hapticsEnabled
        PartySoundEngine.triggerHaptic(haptics, HapticFeedbackType.TextHandleMove)
        PartySoundEngine.playTap()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(NightVoid)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            LiveBadge(text = "DATASTORE", accent = NeonCyan)
                        }
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Section 1: Audio & Haptic Feedback
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Áudio e Sensibilidade", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    SettingsToggleRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        iconTint = NeonCyan,
                        title = "Efeitos sonoros arcade",
                        subtitle = "Sons de toque, vitória e alertas nos mini-jogos",
                        checked = settings.soundEnabled,
                        testTag = "settings_sound_switch",
                        onCheckedChange = { enabled ->
                            PartySoundEngine.soundEnabled = enabled
                            onToggleSound(enabled)
                            if (enabled) PartySoundEngine.playTap()
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    SettingsToggleRow(
                        icon = Icons.Rounded.Vibration,
                        iconTint = VictoryMint,
                        title = "Feedback tátil (Vibração)",
                        subtitle = "Resposta suave ao pressionar controles e botões",
                        checked = settings.hapticsEnabled,
                        testTag = "settings_haptics_switch",
                        onCheckedChange = { enabled ->
                            PartySoundEngine.hapticsEnabled = enabled
                            onToggleHaptics(enabled)
                            if (enabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    SettingsToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconTint = ArcadeGold,
                        title = "Alertas visuais da festa",
                        subtitle = "Exibir notificações de conquistas, baús e eventos",
                        checked = settings.roomAlertsEnabled,
                        testTag = "settings_alerts_switch",
                        onCheckedChange = {
                            triggerFeedback()
                            onToggleRoomAlerts(it)
                        }
                    )
                    OutlinedButton(
                        onClick = {
                            PartySoundEngine.hapticsEnabled = settings.hapticsEnabled
                            PartySoundEngine.triggerHaptic(haptics, HapticFeedbackType.LongPress)
                            PartySoundEngine.playGrabMic()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_feedback_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Testar Som e Vibração", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Section 2: Multiplayer Rooms & Voice
        item {
            GlassCard(
                borderColor = ElectricViolet.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Salas Ao Vivo", style = MaterialTheme.typography.titleMedium, color = NeonMagenta)
                    SettingsToggleRow(
                        icon = Icons.Rounded.MicOff,
                        iconTint = NeonMagenta,
                        title = "Entrar com microfone mutado",
                        subtitle = "Começar no palco das salas com o microfone silenciado",
                        checked = settings.muteMicOnRoomJoin,
                        testTag = "settings_mute_mic_switch",
                        onCheckedChange = {
                            triggerFeedback()
                            onToggleMuteMicOnJoin(it)
                        }
                    )
                }
            }
        }

        // Section 3: Native 3D Stage Defaults
        item {
            GlassCard(
                borderColor = NeonMagenta.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Palco 3D Interativo", style = MaterialTheme.typography.titleMedium, color = ArcadeGold)
                        OutlinedButton(
                            onClick = {
                                triggerFeedback()
                                onOpenStage3D()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Abrir Palco", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                    }

                    SettingsToggleRow(
                        icon = Icons.Rounded.ViewInAr,
                        iconTint = ArcadeGold,
                        title = "Rotação automática 360°",
                        subtitle = "Girar o avatar ou arena suavemente ao abrir o palco",
                        checked = settings.stage3dAutoRotate,
                        testTag = "settings_3d_autorotate_switch",
                        onCheckedChange = {
                            triggerFeedback()
                            onToggleStage3dAutoRotate(it)
                        }
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Text("Iluminação padrão:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StageLightingTheme.entries) { theme ->
                            FilterChip(
                                selected = settings.defaultStageLighting == theme,
                                onClick = {
                                    triggerFeedback()
                                    onSelectStageLighting(theme)
                                },
                                label = { Text(theme.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonMagenta.copy(alpha = 0.25f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("Pedestal 3D padrão:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(pedestalLabels) { index, label ->
                            FilterChip(
                                selected = settings.defaultPedestalStyle == index,
                                onClick = {
                                    triggerFeedback()
                                    onSelectPedestalStyle(index)
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VictoryMint.copy(alpha = 0.24f),
                                    selectedLabelColor = VictoryMint
                                )
                            )
                        }
                    }
                }
            }
        }

        // Section 4: Cloud Privacy (Firestore Sync)
        item {
            GlassCard(
                borderColor = VictoryMint.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacidade na Nuvem", style = MaterialTheme.typography.titleMedium, color = VictoryMint)
                    SettingsToggleRow(
                        icon = Icons.Rounded.Public,
                        iconTint = VictoryMint,
                        title = "Aparecer no Ranking Global",
                        subtitle = "Permite que outros jogadores vejam seu nível e XP no placar do Firestore",
                        checked = settings.publicLeaderboardVisible,
                        testTag = "settings_public_leaderboard_switch",
                        onCheckedChange = {
                            triggerFeedback()
                            onTogglePublicLeaderboard(it)
                        }
                    )
                }
            }
        }

        // Section 5: Connected Google Account & Reset
        item {
            GlassCard(
                borderColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ElectricViolet.copy(alpha = 0.16f), Color.Transparent)
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PartyAvatar(config = profile.toAvatarConfig(), size = 50.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.nickname,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = userEmail?.takeIf { it.isNotBlank() } ?: "Conta Google conectada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "PartyVerse v${BuildConfig.VERSION_NAME} • Nível ${profile.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (onOpenAdmin != null) {
                        OutlinedButton(
                            onClick = {
                                triggerFeedback()
                                onOpenAdmin()
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_admin_btn")
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Painel Administrativo", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                triggerFeedback()
                                showResetConfirm = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeGold),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_reset_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restaurar", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AlertCoral.copy(alpha = 0.22f),
                                contentColor = AlertCoral
                            ),
                            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = NightVoid,
            title = {
                Text("Restaurar padrões?", color = Color.White)
            },
            text = {
                Text(
                    "Todas as preferências locais de som, vibração, salas e palco 3D voltarão ao padrão inicial e seu perfil voltará a ficar visível no Ranking Global.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                    modifier = Modifier.testTag("settings_reset_confirm_btn")
                ) {
                    Text("Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NightVoid,
                checkedTrackColor = iconTint,
                uncheckedThumbColor = Color.LightGray,
                uncheckedTrackColor = NightSurfaceVariant
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
