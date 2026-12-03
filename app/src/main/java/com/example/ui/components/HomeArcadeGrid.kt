package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PartySoundEngine
import com.example.data.GameType
import com.example.data.PartyRoom
import com.example.data.StageSceneMode
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightVoid
import com.example.ui.theme.VictoryMint

private data class ArcadeModeTile(
    val title: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val gameType: GameType?,
    val tag: String
)

@Composable
fun ArcadeModeGrid(
    openRooms: List<PartyRoom>,
    onQuickPlay: (GameType) -> Unit,
    onQuickMatch: (GameType) -> Unit,
    onOpenStage3D: (StageSceneMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = listOf(
        ArcadeModeTile(
            title = "Desenhe &\nAdivinhe",
            badge = "CRIATIVO",
            icon = Icons.Rounded.Brush,
            accent = NeonCyan,
            gameType = GameType.DRAW_GUESS,
            tag = "arcade_tile_draw"
        ),
        ArcadeModeTile(
            title = "Lobo\nEspacial",
            badge = "DEDUÇÃO",
            icon = Icons.Rounded.RocketLaunch,
            accent = ElectricViolet,
            gameType = GameType.SPACE_WEREWOLF,
            tag = "arcade_tile_space"
        ),
        ArcadeModeTile(
            title = "Quem é o\nEspião?",
            badge = "BLEFE",
            icon = Icons.Rounded.Visibility,
            accent = ArcadeGold,
            gameType = GameType.WHO_SPY,
            tag = "arcade_tile_spy"
        ),
        ArcadeModeTile(
            title = "Pegue o\nMic",
            badge = "MÚSICA",
            icon = Icons.Rounded.Mic,
            accent = VictoryMint,
            gameType = GameType.MIC_GRAB,
            tag = "arcade_tile_mic"
        ),
        ArcadeModeTile(
            title = "Duelo\nRelâmpago",
            badge = "QUIZ 2X",
            icon = Icons.Rounded.Bolt,
            accent = NeonMagenta,
            gameType = GameType.SPEED_QUIZ,
            tag = "arcade_tile_quiz"
        ),
        ArcadeModeTile(
            title = "Palco 3D\nInterativo",
            badge = "360°",
            icon = Icons.Rounded.ViewInAr,
            accent = Color(0xFFFF7A59),
            gameType = null,
            tag = "arcade_tile_3d"
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    val activePlayers = tile.gameType?.let { type ->
                        openRooms.filter { it.parsedGameType == type }.sumOf { it.currentPlayerCount }
                    } ?: 0
                    val activeRoomsCount = tile.gameType?.let { type ->
                        openRooms.count { it.parsedGameType == type }
                    } ?: 0

                    ArcadeTileCard(
                        tile = tile,
                        activePlayers = activePlayers,
                        activeRoomsCount = activeRoomsCount,
                        onPrimaryClick = {
                            PartySoundEngine.playTap()
                            if (tile.gameType != null) {
                                onQuickPlay(tile.gameType)
                            } else {
                                onOpenStage3D(StageSceneMode.AVATAR_3D)
                            }
                        },
                        onSecondaryRoomClick = {
                            PartySoundEngine.playTap()
                            if (tile.gameType != null) {
                                onQuickMatch(tile.gameType)
                            } else {
                                onOpenStage3D(StageSceneMode.ARENA_3D)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcadeTileCard(
    tile: ArcadeModeTile,
    activePlayers: Int,
    activeRoomsCount: Int,
    onPrimaryClick: () -> Unit,
    onSecondaryRoomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightSurface,
        border = BorderStroke(1.2.dp, tile.accent.copy(alpha = 0.5f)),
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPrimaryClick)
            .testTag(tile.tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(tile.accent.copy(alpha = 0.22f), NightSurface)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = tile.accent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = null,
                            tint = tile.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NightVoid.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = if (activeRoomsCount > 0) "$activePlayers online" else tile.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (activeRoomsCount > 0) VictoryMint else tile.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(42.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tile.accent,
                        contentColor = NightVoid
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (tile.gameType != null) "Jogar" else "Avatar",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onSecondaryRoomClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tile.accent.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (tile.gameType != null) Icons.Rounded.Groups else Icons.Rounded.ViewInAr,
                        contentDescription = if (tile.gameType != null) "Sala ao vivo" else "Arena 3D",
                        tint = tile.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
