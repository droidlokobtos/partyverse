package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameType(val label: String, val shortLabel: String) {
    LOUNGE("Sala de Festa", "Festa"),
    DRAW_GUESS("Desenhe & Adivinhe", "Desenhe"),
    WHO_SPY("Quem é o Espião?", "Espião"),
    SPACE_WEREWOLF("Lobo Espacial", "Espacial"),
    SPEED_QUIZ("Duelo Relâmpago", "Duelo"),
    MIC_GRAB("Pegue o Mic", "Mic");

    companion object {
        fun fromRaw(raw: String?): GameType =
            entries.firstOrNull { it.name == raw } ?: LOUNGE
    }
}

enum class RoomStatus {
    OPEN,
    PLAYING,
    FINISHED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class RoomMessageType {
    CHAT,
    GUESS,
    REACTION,
    SYSTEM;

    companion object {
        fun fromRaw(raw: String?): RoomMessageType =
            entries.firstOrNull { it.name == raw } ?: CHAT
    }
}

data class AvatarConfig(
    val skin: Int = 1,
    val hair: Int = 2,
    val hairColor: Int = 0,
    val eyes: Int = 0,
    val accessory: Int = 1,
    val outfit: Int = 0,
    val aura: Int = 0
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Jogador",
    val bio: String = "Pronto pra próxima rodada!",
    val coins: Long = 250L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val wins: Long = 0L,
    val gamesPlayed: Long = 0L,
    val streak: Long = 0L,
    val avatarSkin: Long = 1L,
    val avatarHair: Long = 2L,
    val avatarHairColor: Long = 0L,
    val avatarEyes: Long = 0L,
    val avatarAccessory: Long = 1L,
    val avatarOutfit: Long = 0L,
    val avatarAura: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toAvatarConfig(): AvatarConfig = AvatarConfig(
        skin = avatarSkin.toInt().coerceIn(0, 12),
        hair = avatarHair.toInt().coerceIn(0, 12),
        hairColor = avatarHairColor.toInt().coerceIn(0, 12),
        eyes = avatarEyes.toInt().coerceIn(0, 12),
        accessory = avatarAccessory.toInt().coerceIn(0, 12),
        outfit = avatarOutfit.toInt().coerceIn(0, 12),
        aura = avatarAura.toInt().coerceIn(0, 12)
    )
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Jogador",
    val xp: Long = 0L,
    val level: Long = 1L,
    val wins: Long = 0L,
    val streak: Long = 0L,
    val avatarSkin: Long = 1L,
    val avatarHair: Long = 2L,
    val avatarHairColor: Long = 0L,
    val avatarEyes: Long = 0L,
    val avatarAccessory: Long = 1L,
    val avatarOutfit: Long = 0L,
    val avatarAura: Long = 0L,
    val publicProfile: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toAvatarConfig(): AvatarConfig = AvatarConfig(
        skin = avatarSkin.toInt().coerceIn(0, 12),
        hair = avatarHair.toInt().coerceIn(0, 12),
        hairColor = avatarHairColor.toInt().coerceIn(0, 12),
        eyes = avatarEyes.toInt().coerceIn(0, 12),
        accessory = avatarAccessory.toInt().coerceIn(0, 12),
        outfit = avatarOutfit.toInt().coerceIn(0, 12),
        aura = avatarAura.toInt().coerceIn(0, 12)
    )
}

@Keep
@IgnoreExtraProperties
data class PartyRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val roomCode: String = "",
    val gameType: String = GameType.LOUNGE.name,
    val status: String = RoomStatus.OPEN.name,
    val openLobby: Boolean = true,
    val memberUids: List<String> = emptyList(),
    /** Eight persistent voice-stage seats; blank values represent available seats. */
    val seatUids: List<String> = emptyList(),
    val maxPlayers: Long = 8L,
    val roundNumber: Long = 1L,
    val currentDrawerId: String = "",
    val currentPromptHint: String = "",
    val activeSeats: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedGameType: GameType get() = GameType.fromRaw(gameType)
    val parsedStatus: RoomStatus get() = RoomStatus.fromRaw(status)
    val capacity: Int get() = maxPlayers.toInt().coerceIn(2, 8)
    val currentPlayerCount: Int get() = memberUids.size.coerceIn(0, capacity)
    val spotsRemaining: Int get() = (capacity - currentPlayerCount).coerceAtLeast(0)
    val isFull: Boolean get() = currentPlayerCount >= capacity
}

fun filterActiveRooms(
    rooms: List<PartyRoom>,
    query: String,
    selectedGame: GameType?,
    onlyAvailableSpots: Boolean
): List<PartyRoom> {
    val cleanQuery = query.trim().lowercase()
    return rooms.filter { room ->
        val matchesGame = selectedGame == null || room.parsedGameType == selectedGame
        val matchesSpots = !onlyAvailableSpots || !room.isFull
        val matchesQuery = cleanQuery.isEmpty() ||
            room.title.lowercase().contains(cleanQuery) ||
            room.hostName.lowercase().contains(cleanQuery) ||
            room.roomCode.lowercase().contains(cleanQuery) ||
            room.parsedGameType.label.lowercase().contains(cleanQuery)
        matchesGame && matchesSpots && matchesQuery
    }
}

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = RoomMessageType.CHAT.name,
    val visibleToRoom: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedType: RoomMessageType get() = RoomMessageType.fromRaw(messageType)
}

@Keep
@IgnoreExtraProperties
data class DrawStroke(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val drawerId: String = "",
    val roundNumber: Long = 1L,
    val colorHex: Long = 0xFF00E5FFL,
    val strokeWidth: Double = 8.0,
    val points: List<Double> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = GameType.DRAW_GUESS.name,
    val score: Long = 0L,
    val xpEarned: Long = 0L,
    val coinsEarned: Long = 0L,
    val won: Boolean = false,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedGameType: GameType get() = GameType.fromRaw(gameType)
}

enum class StageSceneMode(val label: String) {
    AVATAR_3D("Avatar 3D"),
    ARENA_3D("Arena 3D");

    companion object {
        fun fromRaw(raw: String?): StageSceneMode =
            entries.firstOrNull { it.name == raw } ?: AVATAR_3D
    }
}

enum class StageLightingTheme(val label: String) {
    NEON_CYBER("Ciber Neon"),
    GOLD_VIP("Ouro VIP"),
    AURORA_MINT("Aurora Menta"),
    SUNSET_POP("Pôr do Sol");

    companion object {
        fun fromRaw(raw: String?): StageLightingTheme =
            entries.firstOrNull { it.name == raw } ?: NEON_CYBER
    }
}

@Keep
@IgnoreExtraProperties
data class StagePreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sceneMode: String = StageSceneMode.AVATAR_3D.name,
    val lightingTheme: String = StageLightingTheme.NEON_CYBER.name,
    val pedestalStyle: Long = 0L,
    val yawDeg: Double = 25.0,
    val pitchDeg: Double = -14.0,
    val zoom: Double = 1.0,
    val avatarSkin: Long = 1L,
    val avatarHair: Long = 2L,
    val avatarHairColor: Long = 0L,
    val avatarEyes: Long = 0L,
    val avatarAccessory: Long = 1L,
    val avatarOutfit: Long = 0L,
    val avatarAura: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedSceneMode: StageSceneMode get() = StageSceneMode.fromRaw(sceneMode)
    val parsedLightingTheme: StageLightingTheme get() = StageLightingTheme.fromRaw(lightingTheme)

    fun toAvatarConfig(): AvatarConfig = AvatarConfig(
        skin = avatarSkin.toInt().coerceIn(0, 12),
        hair = avatarHair.toInt().coerceIn(0, 12),
        hairColor = avatarHairColor.toInt().coerceIn(0, 12),
        eyes = avatarEyes.toInt().coerceIn(0, 12),
        accessory = avatarAccessory.toInt().coerceIn(0, 12),
        outfit = avatarOutfit.toInt().coerceIn(0, 12),
        aura = avatarAura.toInt().coerceIn(0, 12)
    )
}

@Keep
@IgnoreExtraProperties
data class CommunityStage(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val sceneMode: String = StageSceneMode.AVATAR_3D.name,
    val lightingTheme: String = StageLightingTheme.NEON_CYBER.name,
    val pedestalStyle: Long = 0L,
    val avatarSkin: Long = 1L,
    val avatarHair: Long = 2L,
    val avatarHairColor: Long = 0L,
    val avatarEyes: Long = 0L,
    val avatarAccessory: Long = 1L,
    val avatarOutfit: Long = 0L,
    val avatarAura: Long = 0L,
    val cheersCount: Long = 0L,
    val publicShowcase: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSceneMode: StageSceneMode get() = StageSceneMode.fromRaw(sceneMode)
    val parsedLightingTheme: StageLightingTheme get() = StageLightingTheme.fromRaw(lightingTheme)

    fun toAvatarConfig(): AvatarConfig = AvatarConfig(
        skin = avatarSkin.toInt().coerceIn(0, 12),
        hair = avatarHair.toInt().coerceIn(0, 12),
        hairColor = avatarHairColor.toInt().coerceIn(0, 12),
        eyes = avatarEyes.toInt().coerceIn(0, 12),
        accessory = avatarAccessory.toInt().coerceIn(0, 12),
        outfit = avatarOutfit.toInt().coerceIn(0, 12),
        aura = avatarAura.toInt().coerceIn(0, 12)
    )
}

