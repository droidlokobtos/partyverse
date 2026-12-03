package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.OutlinedButton
import com.example.data.LeaderboardEntry
import com.example.data.MatchRecord
import com.example.data.PartyGameContent
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonStatPill
import com.example.ui.components.PartyAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.VictoryMint

@Composable
fun RankingScreen(
    currentUserId: String,
    profile: UserProfile,
    leaderboard: List<LeaderboardEntry>,
    matchHistory: List<MatchRecord>,
    isPublicProfile: Boolean = true,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val achievements = remember(profile.gamesPlayed, profile.streak, profile.level, matchHistory) {
        PartyGameContent.computeAchievements(profile, matchHistory)
    }
    val unlockedCount = achievements.count { it.unlocked }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Ranking & Conquistas",
                subtitle = "Pontuação sincronizada na nuvem com todos os jogadores"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Top Jogadores") },
                        leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArcadeGold.copy(alpha = 0.22f),
                            selectedLabelColor = ArcadeGold
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Partidas (${matchHistory.size})") },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Conquistas ($unlockedCount/${achievements.size})") },
                        leadingIcon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VictoryMint.copy(alpha = 0.22f),
                            selectedLabelColor = VictoryMint
                        )
                    )
                }
            }
        }

        if (selectedTab == 0) {
            if (!isPublicProfile) {
                item {
                    GlassCard(
                        borderColor = ArcadeGold.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Perfil oculto no Ranking Global",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Outros jogadores não veem você no placar público.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenSettings,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Abrir configurações", tint = ArcadeGold, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            if (leaderboard.isNotEmpty()) {
                item {
                    TopPodiumCard(entries = leaderboard.take(3))
                }
                itemsIndexed(leaderboard, key = { _, e -> e.userId.ifBlank { e.id } }) { index, entry ->
                    val isMe = entry.userId == currentUserId
                    GlassCard(
                        borderColor = if (isMe) NeonCyan else Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = when (index) {
                                    0 -> ArcadeGold
                                    1 -> Color(0xFFD8DEE9)
                                    2 -> Color(0xFFFF9E64)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.width(36.dp)
                            )
                            PartyAvatar(config = entry.toAvatarConfig(), size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "${entry.nickname} (Você)" else entry.nickname,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isMe) NeonCyan else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Nível ${entry.level} • ${entry.wins} vitórias",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${entry.xp} XP", style = MaterialTheme.typography.titleMedium, color = ArcadeGold)
                                if (entry.streak > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(14.dp))
                                        Text("${entry.streak}", style = MaterialTheme.typography.labelSmall, color = NeonMagenta)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.MilitaryTech, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(42.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Jogue sua primeira partida para liderar o ranking!", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            if (matchHistory.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Nenhuma partida registrada ainda", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("Cada partida concluída salva seu XP, moedas e histórico na nuvem.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(matchHistory, key = { it.id.ifBlank { "${it.gameType}_${it.score}_${it.summary.hashCode()}" } }) { record ->
                    val accent = if (record.won) VictoryMint else NeonMagenta
                    GlassCard(
                        borderColor = accent.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, accent)
                                    ) {
                                        Text(
                                            text = if (record.won) "VITÓRIA" else "PARTIDA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(record.parsedGameType.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                }
                                Text(record.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("+${record.xpEarned} XP", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                NeonStatPill(Icons.Rounded.MonetizationOn, "+${record.coinsEarned}", ArcadeGold)
                            }
                        }
                    }
                }
            }
        } else {
            items(achievements, key = { it.id }) { badge ->
                val accent = if (badge.unlocked) VictoryMint else Color.Gray
                GlassCard(
                    borderColor = if (badge.unlocked) VictoryMint.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (badge.unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                    contentDescription = if (badge.unlocked) "Desbloqueada" else "Bloqueada",
                                    tint = accent
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (badge.unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = badge.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (badge.unlocked) "CONCLUÍDA" else "EM PROGRESSO",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPodiumCard(entries: List<LeaderboardEntry>) {
    GlassCard(
        borderColor = ArcadeGold.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            val second = entries.getOrNull(1)
            val first = entries.getOrNull(0)
            val third = entries.getOrNull(2)

            if (second != null) {
                PodiumColumn(rank = 2, entry = second, avatarSize = 58, accent = Color(0xFFD8DEE9))
            }
            if (first != null) {
                PodiumColumn(rank = 1, entry = first, avatarSize = 76, accent = ArcadeGold)
            }
            if (third != null) {
                PodiumColumn(rank = 3, entry = third, avatarSize = 54, accent = Color(0xFFFF9E64))
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    rank: Int,
    entry: LeaderboardEntry,
    avatarSize: Int,
    accent: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(96.dp)
    ) {
        Text(
            text = when (rank) {
                1 -> "👑 #1"
                2 -> "🥈 #2"
                else -> "🥉 #3"
            },
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
        Spacer(Modifier.height(6.dp))
        PartyAvatar(config = entry.toAvatarConfig(), size = avatarSize.dp, speaking = rank == 1)
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.nickname,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = NightSurfaceVariant
        ) {
            Text(
                text = "${entry.xp} XP",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
