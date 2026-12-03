package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.PartySettings
import com.example.ui.theme.NightVoid

@Composable
fun SettingsScreen(
    settings: PartySettings,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleMuteMicOnJoin: (Boolean) -> Unit,
    onToggleRoomAlerts: (Boolean) -> Unit,
    onToggleStage3dAutoRotate: (Boolean) -> Unit,
    onTogglePublicLeaderboard: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = modifier.fillMaxSize().background(NightVoid)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Configurações", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("Personalize sua experiência no PartyVerse.", color = Color.LightGray)
        PreferenceRow("Efeitos sonoros", "Sons de interação e notificações", settings.soundEnabled, onToggleSound)
        PreferenceRow("Resposta tátil", "Vibração ao tocar nos controles", settings.hapticsEnabled, onToggleHaptics)
        PreferenceRow("Entrar com microfone mutado", "Inicia salas de voz com o microfone desligado", settings.muteMicOnRoomJoin, onToggleMuteMicOnJoin)
        PreferenceRow("Alertas de sala", "Receber avisos sobre atividade nas salas", settings.roomAlertsEnabled, onToggleRoomAlerts)
        PreferenceRow("Rotação automática do palco 3D", "Girar a visualização automaticamente", settings.stage3dAutoRotate, onToggleStage3dAutoRotate)
        PreferenceRow("Aparecer no ranking público", "Exibir seu perfil no ranking global", settings.publicLeaderboardVisible, onTogglePublicLeaderboard)
        TextButton(onClick = onResetDefaults, modifier = Modifier.fillMaxWidth()) {
            Text("Restaurar configurações padrão")
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(color = Color(0xFF211B3B), shape = MaterialTheme.shapes.large) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(description, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
