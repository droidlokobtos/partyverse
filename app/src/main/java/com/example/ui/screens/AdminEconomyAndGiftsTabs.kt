package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminUserRow
import com.example.data.CoinTransaction
import com.example.data.EconomyConfig
import com.example.data.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

@Composable
internal fun AdminEconomyTab(
    economyConfig: EconomyConfig,
    userRows: List<AdminUserRow>,
    coinTransactionsState: UiState<List<CoinTransaction>>,
    preselectedUserId: String?,
    busyAction: Boolean,
    onSaveEconomyConfig: (
        starterCoins: Long,
        winCoinsReward: Long,
        participationCoinsReward: Long,
        chestCostCoins: Long,
        coinsMultiplier: Int,
        giftXpBonusPct: Int
    ) -> Unit,
    onAdjustUserCoins: (user: AdminUserRow, delta: Long, reason: String) -> Unit
) {
    var starterInput by remember { mutableStateOf(economyConfig.effectiveStarterCoins.toString()) }
    var winInput by remember { mutableStateOf(economyConfig.effectiveWinCoinsReward.toString()) }
    var participationInput by remember { mutableStateOf(economyConfig.effectiveParticipationCoinsReward.toString()) }
    var chestInput by remember { mutableStateOf(economyConfig.effectiveChestCostCoins.toString()) }
    var giftXpPctInput by remember { mutableStateOf(economyConfig.effectiveGiftXpBonusPct.toString()) }
    var doubleCoins by remember { mutableStateOf(economyConfig.effectiveCoinsMultiplier >= 2) }

    LaunchedEffect(economyConfig) {
        starterInput = economyConfig.effectiveStarterCoins.toString()
        winInput = economyConfig.effectiveWinCoinsReward.toString()
        participationInput = economyConfig.effectiveParticipationCoinsReward.toString()
        chestInput = economyConfig.effectiveChestCostCoins.toString()
        giftXpPctInput = economyConfig.effectiveGiftXpBonusPct.toString()
        doubleCoins = economyConfig.effectiveCoinsMultiplier >= 2
    }

    var selectedUserId by remember(preselectedUserId, userRows) {
        mutableStateOf(
            preselectedUserId?.takeIf { uid -> userRows.any { it.userId == uid } }
                ?: userRows.firstOrNull()?.userId
                ?: ""
        )
    }
    var customDeltaInput by remember { mutableStateOf("250") }
    var adjustReasonInput by remember { mutableStateOf("Bônus da Administração") }

    val selectedUser = userRows.firstOrNull { it.userId == selectedUserId } ?: userRows.firstOrNull()
    val totalCoinsCirculation = remember(userRows) { userRows.sumOf { it.coins } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_economy_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EconomyMetricTile(
                    title = "Moedas em Circulação",
                    value = "$totalCoinsCirculation",
                    subtitle = "${userRows.size} carteiras ativas",
                    accent = ArcadeGold,
                    modifier = Modifier.weight(1f)
                )
                EconomyMetricTile(
                    title = "Evento Moedas",
                    value = "${economyConfig.effectiveCoinsMultiplier}x",
                    subtitle = "Baú: ${economyConfig.effectiveChestCostCoins} • Bônus +${economyConfig.effectiveGiftXpBonusPct}% XP",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Coin Economy Rules Form
        item {
            GlassCard(
                borderColor = ArcadeGold.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = ArcadeGold)
                        Text("Fluxo de Economia de Moedas", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = starterInput,
                            onValueChange = { starterInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("Saldo inicial") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("economy_starter_input")
                        )
                        OutlinedTextField(
                            value = chestInput,
                            onValueChange = { chestInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Custo Baú Neon") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("economy_chest_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = winInput,
                            onValueChange = { winInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Moedas p/ vitória") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("economy_win_input")
                        )
                        OutlinedTextField(
                            value = participationInput,
                            onValueChange = { participationInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Moedas p/ partida") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("economy_participation_input")
                        )
                    }

                    OutlinedTextField(
                        value = giftXpPctInput,
                        onValueChange = { giftXpPctInput = it.filter(Char::isDigit).take(3) },
                        label = { Text("Bônus extra de XP ao enviar presentes (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("economy_gift_xp_pct_input")
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                                Text("Happy Hour 2x Moedas", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Text(
                                "Dobra as moedas ganhas pelos jogadores ao final das partidas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = doubleCoins,
                            onCheckedChange = { doubleCoins = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = NightVoid, checkedTrackColor = ArcadeGold),
                            modifier = Modifier.testTag("economy_double_coins_switch")
                        )
                    }

                    Button(
                        onClick = {
                            onSaveEconomyConfig(
                                starterInput.toLongOrNull() ?: 300L,
                                winInput.toLongOrNull() ?: 60L,
                                participationInput.toLongOrNull() ?: 25L,
                                (chestInput.toLongOrNull() ?: 100L).coerceAtLeast(10L),
                                if (doubleCoins) 2 else 1,
                                giftXpPctInput.toIntOrNull() ?: 0
                            )
                        },
                        enabled = !busyAction,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeGold, contentColor = NightVoid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("economy_save_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Salvar Regras de Economia", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Manual Coin Grant / Deduction Card
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Conceder ou Ajustar Moedas na Carteira", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (userRows.isEmpty()) {
                        Text(
                            "Nenhum usuário carregado ainda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(userRows, key = { it.userId }) { row ->
                                val isSelected = selectedUser?.userId == row.userId
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedUserId = row.userId },
                                    label = { Text("${row.nickname} (${row.coins})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.24f),
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }

                        if (selectedUser != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NightSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(selectedUser.nickname, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("Saldo atual: ${selectedUser.coins} moedas", style = MaterialTheme.typography.labelMedium, color = ArcadeGold)
                                    }
                                    LiveBadge(text = "Nível ${selectedUser.level}", accent = NeonCyan)
                                }
                            }

                            OutlinedTextField(
                                value = adjustReasonInput,
                                onValueChange = { if (it.length <= 80) adjustReasonInput = it },
                                label = { Text("Motivo (auditado no log)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val presets = listOf(100L, 500L, 1000L, -100L)
                                items(presets) { delta ->
                                    val isPositive = delta > 0
                                    OutlinedButton(
                                        onClick = { onAdjustUserCoins(selectedUser, delta, adjustReasonInput) },
                                        enabled = !busyAction,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPositive) VictoryMint.copy(alpha = 0.7f) else AlertCoral.copy(alpha = 0.7f)
                                        ),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (isPositive) VictoryMint else AlertCoral
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(if (isPositive) "+$delta 🪙" else "$delta 🪙")
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customDeltaInput,
                                    onValueChange = { customDeltaInput = it.filter { ch -> ch.isDigit() || ch == '-' }.take(7) },
                                    label = { Text("Valor personalizado") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val delta = customDeltaInput.toLongOrNull() ?: 0L
                                        if (delta != 0L) {
                                            onAdjustUserCoins(selectedUser, delta, adjustReasonInput)
                                        }
                                    },
                                    enabled = !busyAction && (customDeltaInput.toLongOrNull() ?: 0L) != 0L,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NightVoid),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("economy_apply_coins_btn")
                                ) {
                                    Text("Aplicar")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Coin Transactions Ledger Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Últimas Transações de Moedas",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                val txCount = (coinTransactionsState as? UiState.Success)?.data?.size ?: 0
                LiveBadge(text = "$txCount", accent = ArcadeGold)
            }
        }

        when (coinTransactionsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ArcadeGold)
                }
            }
            is UiState.Error -> item {
                GlassCard(borderColor = AlertCoral.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Text(coinTransactionsState.message, color = AlertCoral, modifier = Modifier.padding(16.dp))
                }
            }
            is UiState.Success -> {
                val txs = coinTransactionsState.data
                if (txs.isEmpty()) {
                    item {
                        GlassCard(borderColor = ArcadeGold.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Nenhuma transação de moedas registrada ainda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(txs, key = { it.id }) { tx ->
                        val isCredit = tx.amountDelta > 0L
                        val accent = if (isCredit) VictoryMint else AlertCoral
                        val deltaText = if (isCredit) "+${tx.amountDelta}" else "${tx.amountDelta}"
                        val dateText = remember(tx.createdAt) {
                            tx.createdAt?.toDate()?.let { date ->
                                java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale("pt", "BR")).format(date)
                            } ?: "Agora"
                        }
                        GlassCard(
                            borderColor = accent.copy(alpha = 0.35f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_coin_tx_${tx.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        LiveBadge(text = tx.parsedType.label, accent = accent)
                                        Text(
                                            text = tx.userNickname.ifBlank { tx.userId.take(8) },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Saldo final: ${tx.balanceAfter} 🪙 • $dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                }
                                Text(
                                    text = "$deltaText 🪙",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EconomyMetricTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = NightSurface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.18f), NightSurface)))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
