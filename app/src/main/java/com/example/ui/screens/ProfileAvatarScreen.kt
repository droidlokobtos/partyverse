package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.R
import com.example.data.AvatarConfig
import com.example.data.UserProfile
import com.example.ui.components.AvatarCatalog
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonStatPill
import com.example.ui.components.PartyAvatar
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurfaceVariant
import com.example.ui.theme.VictoryMint
import kotlin.random.Random

@Composable
fun ProfileAvatarScreen(
    profile: UserProfile,
    chestBanner: String?,
    chestCostCoins: Long = 100L,
    onSave: (nickname: String, bio: String, avatar: AvatarConfig) -> Unit,
    onOpenChest: () -> Unit,
    onDismissChestBanner: () -> Unit,
    onOpenAvatar3D: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nickname by remember(profile.userId) { mutableStateOf(profile.nickname) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var avatar by remember(profile.userId) { mutableStateOf(profile.toAvatarConfig()) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(
        profile.nickname,
        profile.bio,
        profile.avatarSkin,
        profile.avatarHair,
        profile.avatarHairColor,
        profile.avatarEyes,
        profile.avatarAccessory,
        profile.avatarOutfit,
        profile.avatarAura
    ) {
        if (nickname == "Jogador" && profile.nickname != "Jogador") {
            nickname = profile.nickname
            bio = profile.bio
        }
        avatar = profile.toAvatarConfig()
    }

    val categories = listOf("Pele", "Cabelo", "Cor", "Olhos", "Acessório", "Roupa", "Aura")

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Avatar Stage Preview
        GlassCard(
            borderColor = NeonMagenta.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF28155B).copy(alpha = 0.7f), Color.Transparent)
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estúdio de Avatar",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("profile_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Configurações",
                                tint = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = NeonCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    avatar = AvatarConfig(
                                        skin = Random.nextInt(AvatarCatalog.skinTones.size),
                                        hair = Random.nextInt(AvatarCatalog.hairNames.size),
                                        hairColor = Random.nextInt(AvatarCatalog.hairColors.size),
                                        eyes = Random.nextInt(AvatarCatalog.eyeNames.size),
                                        accessory = Random.nextInt(AvatarCatalog.accessoryNames.size),
                                        outfit = Random.nextInt(AvatarCatalog.outfitColors.size),
                                        aura = Random.nextInt(AvatarCatalog.auraPalettes.size)
                                    )
                                }
                                .testTag("randomize_avatar_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Casino, contentDescription = "Aleatório", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Text("Aleatório", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                PartyAvatar(
                    config = avatar,
                    size = 132.dp,
                    speaking = true,
                    description = "Prévia do seu avatar personalizado"
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = nickname.ifBlank { "Jogador" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Nível ${profile.level} • ${profile.xp} XP",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonStatPill(Icons.Rounded.MonetizationOn, "${profile.coins}", ArcadeGold)
                    NeonStatPill(Icons.Rounded.EmojiEvents, "${profile.wins} vitórias", VictoryMint)
                    NeonStatPill(Icons.Rounded.LocalFireDepartment, "${profile.streak}x", NeonMagenta)
                }

                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onOpenAvatar3D,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_open_3d_btn")
                ) {
                    Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Girar Avatar no Palco 3D", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Baú Neon da Festa (Coin-to-XP & Style Surprise, zero pay-to-win)
        GlassCard(
            borderColor = ArcadeGold.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Baú Neon da Festa", style = MaterialTheme.typography.titleMedium, color = ArcadeGold)
                        Text(
                            "Troque $chestCostCoins moedas ganhas jogando por +XP bônus e um visual surpresa!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            PartySoundEngine.playSuccess()
                            onOpenChest()
                        },
                        enabled = profile.coins >= chestCostCoins,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeGold,
                            contentColor = Color(0xFF0C0822)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_party_chest_btn")
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$chestCostCoins", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (chestBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VictoryMint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, VictoryMint.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDismissChestBanner() }
                    ) {
                        Text(
                            text = chestBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = VictoryMint,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Customization Categories
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            itemsIndexed(categories) { index, label ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan
                    )
                )
            }
        }

        // Option Pickers
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Escolha: ${categories[selectedTab]}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(12.dp))

                when (selectedTab) {
                    0 -> ColorSwatchRow(
                        colors = AvatarCatalog.skinTones,
                        selectedIndex = avatar.skin,
                        onSelect = { avatar = avatar.copy(skin = it) }
                    )
                    1 -> LabelOptionRow(
                        labels = AvatarCatalog.hairNames,
                        selectedIndex = avatar.hair,
                        onSelect = { avatar = avatar.copy(hair = it) }
                    )
                    2 -> ColorSwatchRow(
                        colors = AvatarCatalog.hairColors,
                        selectedIndex = avatar.hairColor,
                        onSelect = { avatar = avatar.copy(hairColor = it) }
                    )
                    3 -> LabelOptionRow(
                        labels = AvatarCatalog.eyeNames,
                        selectedIndex = avatar.eyes,
                        onSelect = { avatar = avatar.copy(eyes = it) }
                    )
                    4 -> LabelOptionRow(
                        labels = AvatarCatalog.accessoryNames,
                        selectedIndex = avatar.accessory,
                        onSelect = { avatar = avatar.copy(accessory = it) }
                    )
                    5 -> ColorSwatchRow(
                        colors = AvatarCatalog.outfitColors,
                        selectedIndex = avatar.outfit,
                        onSelect = { avatar = avatar.copy(outfit = it) }
                    )
                    6 -> LabelOptionRow(
                        labels = AvatarCatalog.auraNames,
                        selectedIndex = avatar.aura,
                        onSelect = { avatar = avatar.copy(aura = it) }
                    )
                }
            }
        }

        // Identity Editor
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ArcadeGold, modifier = Modifier.size(18.dp))
                    Text("Identidade no PartyVerse", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= 24) nickname = it },
                    label = { Text("Apelido (2-24 caracteres)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_input")
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 120) bio = it },
                    label = { Text("Frase de status") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bio_input")
                )

                Button(
                    onClick = { onSave(nickname, bio, avatar) },
                    enabled = nickname.trim().length >= 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = Color(0xFF0C0822)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_profile_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Salvar Avatar e Perfil", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Sign Out
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCoral),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out), style = MaterialTheme.typography.titleSmall)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ColorSwatchRow(
    colors: List<Color>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(colors) { index, color ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selecionado", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelOptionRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(labels) { index, label ->
            val selected = index == selectedIndex
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) NeonMagenta.copy(alpha = 0.25f) else NightSurfaceVariant,
                border = BorderStroke(1.dp, if (selected) NeonMagenta else Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(index) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}
