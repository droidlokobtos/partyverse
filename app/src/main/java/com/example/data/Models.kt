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

fun pickBestQuickMatchRoom(
    rooms: List<PartyRoom>,
    gameType: GameType?,
    currentUserId: String
): PartyRoom? {
    return rooms
        .asSequence()
        .filter { it.openLobby && it.parsedStatus != RoomStatus.FINISHED }
        .filter { gameType == null || it.parsedGameType == gameType }
        .filter { !it.isFull || currentUserId in it.memberUids }
        .sortedWith(
            compareByDescending<PartyRoom> { currentUserId !in it.memberUids && !it.isFull }
                .thenByDescending { it.currentPlayerCount }
        )
        .firstOrNull()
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

const val PRIMARY_ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com"

fun isPrimaryAdminEmail(email: String?, isEmailVerified: Boolean): Boolean =
    isEmailVerified && email?.trim()?.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) == true

enum class AdminAuditAction(val label: String) {
    UPDATE_CONFIG("Configuração Global"),
    CLOSE_ROOM("Moderação de Sala"),
    MODERATE_PLAYER("Moderação de Jogador"),
    MODERATE_STAGE("Moderação de Palco 3D"),
    GRANT_ADMIN("Admin Adicionado"),
    REVOKE_ADMIN("Admin Removido"),
    BLOCK_USER("Usuário Bloqueado"),
    UNBLOCK_USER("Usuário Desbloqueado"),
    UPDATE_ECONOMY("Economia Atualizada"),
    ADJUST_COINS("Moedas Ajustadas"),
    CREATE_GIFT("Presente Criado"),
    UPDATE_GIFT("Presente Editado"),
    DELETE_GIFT("Presente Removido");

    companion object {
        fun fromRaw(raw: String?): AdminAuditAction =
            entries.firstOrNull { it.name == raw } ?: UPDATE_CONFIG
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "global",
    val announcementBanner: String = "",
    val xpMultiplier: Long = 1L,
    val roomsCreationEnabled: Boolean = true,
    val featuredGameType: String = GameType.MIC_GRAB.name,
    val maintenanceNotice: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedFeaturedGame: GameType get() = GameType.fromRaw(featuredGameType)
    val effectiveXpMultiplier: Int get() = xpMultiplier.toInt().coerceIn(1, 2)
}

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "ADMIN",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = AdminAuditAction.UPDATE_CONFIG.name,
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedAction: AdminAuditAction get() = AdminAuditAction.fromRaw(action)
}

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val reason: String = "",
    val blockedBy: String = "",
    val blockedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AdminUserRow(
    val userId: String,
    val nickname: String,
    val level: Long,
    val xp: Long,
    val wins: Long,
    val coins: Long,
    val gamesPlayed: Long,
    val avatar: AvatarConfig,
    val publicLeaderboard: Boolean?,
    val blocked: BlockedUser?,
    val isAdminMember: Boolean
) {
    val isBlocked: Boolean get() = blocked != null
}

fun buildAdminUserRows(
    users: List<UserProfile>,
    leaderboard: List<LeaderboardEntry>,
    blockedUsers: List<BlockedUser>,
    admins: List<AdminMember>
): List<AdminUserRow> {
    val lbMap = leaderboard.associateBy { it.userId.ifBlank { it.id } }
    val blockedMap = blockedUsers.associateBy { it.userId.ifBlank { it.id } }
    val adminIds = admins.map { it.userId.ifBlank { it.id } }.toSet()
    val allIds = linkedSetOf<String>().apply {
        users.forEach { add(it.userId.ifBlank { it.id }) }
        leaderboard.forEach { add(it.userId.ifBlank { it.id }) }
        blockedUsers.forEach { add(it.userId.ifBlank { it.id }) }
    }
    val userMap = users.associateBy { it.userId.ifBlank { it.id } }

    return allIds
        .filter { it.isNotBlank() }
        .map { uid ->
            val u = userMap[uid]
            val lb = lbMap[uid]
            val blk = blockedMap[uid]
            AdminUserRow(
                userId = uid,
                nickname = u?.nickname?.takeIf { it.isNotBlank() }
                    ?: lb?.nickname?.takeIf { it.isNotBlank() }
                    ?: blk?.nickname?.takeIf { it.isNotBlank() }
                    ?: "Jogador",
                level = u?.level ?: lb?.level ?: 1L,
                xp = u?.xp ?: lb?.xp ?: 0L,
                wins = u?.wins ?: lb?.wins ?: 0L,
                coins = u?.coins ?: 0L,
                gamesPlayed = u?.gamesPlayed ?: 0L,
                avatar = u?.toAvatarConfig() ?: lb?.toAvatarConfig() ?: AvatarConfig(),
                publicLeaderboard = lb?.publicProfile,
                blocked = blk,
                isAdminMember = uid in adminIds
            )
        }
        .sortedWith(
            compareByDescending<AdminUserRow> { it.isBlocked }
                .thenByDescending { it.xp }
                .thenBy { it.nickname.lowercase() }
        )
}

fun filterAdminUserRows(
    rows: List<AdminUserRow>,
    query: String,
    statusFilter: Int
): List<AdminUserRow> {
    val cleanQuery = query.trim().lowercase()
    return rows.filter { row ->
        val matchesStatus = when (statusFilter) {
            1 -> !row.isBlocked
            2 -> row.isBlocked
            else -> true
        }
        val matchesQuery = cleanQuery.isEmpty() ||
            row.nickname.lowercase().contains(cleanQuery) ||
            row.userId.lowercase().contains(cleanQuery)
        matchesStatus && matchesQuery
    }
}

enum class GiftEffectType(val label: String, val badgeText: String) {
    SPARKLE_BURST("Chuva de Estrelas", "Estrelas"),
    ROCKET_LAUNCH("Foguete Ciber", "Foguete"),
    NEON_FIREWORKS("Fogos Neon", "Fogos"),
    HEART_RAIN("Chuva de Corações", "Corações"),
    CROWN_HALO("Coroa VIP 3D", "Coroa VIP");

    companion object {
        fun fromRaw(raw: String?): GiftEffectType =
            entries.firstOrNull { it.name == raw } ?: SPARKLE_BURST
    }
}

@Keep
@IgnoreExtraProperties
data class EconomyConfig(
    @DocumentId val id: String = "global",
    val starterCoins: Long = 300L,
    val winCoinsReward: Long = 60L,
    val participationCoinsReward: Long = 25L,
    val chestCostCoins: Long = 100L,
    val coinsMultiplier: Long = 1L,
    val giftXpBonusPct: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveStarterCoins: Long get() = starterCoins.coerceIn(0L, 100_000L)
    val effectiveWinCoinsReward: Long get() = winCoinsReward.coerceIn(0L, 10_000L)
    val effectiveParticipationCoinsReward: Long get() = participationCoinsReward.coerceIn(0L, 10_000L)
    val effectiveChestCostCoins: Long get() = chestCostCoins.coerceIn(10L, 50_000L)
    val effectiveCoinsMultiplier: Int get() = coinsMultiplier.toInt().coerceIn(1, 2)
    val effectiveGiftXpBonusPct: Int get() = giftXpBonusPct.toInt().coerceIn(0, 500)
}

@Keep
@IgnoreExtraProperties
data class VirtualGift(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "🎁",
    val coinCost: Long = 50L,
    val xpBonus: Long = 25L,
    val effectType: String = GiftEffectType.SPARKLE_BURST.name,
    val accentHex: Long = 0xFF00E5FFL,
    val durationSec: Long = 4L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedEffectType: GiftEffectType get() = GiftEffectType.fromRaw(effectType)
    val accentColorLong: Long get() = if (accentHex == 0L) 0xFF00E5FFL else accentHex
    val clampedDurationSec: Int get() = durationSec.toInt().coerceIn(2, 10)
}

@Keep
@IgnoreExtraProperties
data class GiftEvent(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientName: String = "Toda a Sala",
    val giftId: String = "",
    val giftName: String = "",
    val giftEmoji: String = "🎁",
    val coinCost: Long = 50L,
    val xpBonus: Long = 25L,
    val effectType: String = GiftEffectType.SPARKLE_BURST.name,
    val accentHex: Long = 0xFF00E5FFL,
    val durationSec: Long = 4L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedEffectType: GiftEffectType get() = GiftEffectType.fromRaw(effectType)
    val accentColorLong: Long get() = if (accentHex == 0L) 0xFF00E5FFL else accentHex
    val clampedDurationSec: Int get() = durationSec.toInt().coerceIn(2, 10)
}

fun computeAdjustedCoins(currentCoins: Long, delta: Long): Long =
    (currentCoins + delta).coerceIn(0L, 10_000_000L)

fun computeMatchCoinsEarned(won: Boolean, score: Int, economyConfig: EconomyConfig): Long {
    val base = if (won) economyConfig.effectiveWinCoinsReward else economyConfig.effectiveParticipationCoinsReward
    val scoreBonus = (score / 25L).coerceIn(0L, 120L)
    val mult = economyConfig.effectiveCoinsMultiplier.toLong()
    return ((base + scoreBonus) * mult).coerceIn(0L, 10_000L)
}

fun computeGiftXpEarned(baseXpBonus: Long, economyConfig: EconomyConfig): Long {
    val clampedBase = baseXpBonus.coerceIn(0L, 10_000L)
    val pct = economyConfig.effectiveGiftXpBonusPct
    return (clampedBase + (clampedBase * pct) / 100L).coerceIn(0L, 10_000L)
}

fun defaultVirtualGiftSeeds(): List<VirtualGift> = listOf(
    VirtualGift(
        id = "seed_sparkle_rose",
        name = "Estrela Neon",
        emoji = "🌟",
        coinCost = 30L,
        xpBonus = 20L,
        effectType = GiftEffectType.SPARKLE_BURST.name,
        accentHex = 0xFF00E5FFL,
        durationSec = 3L,
        active = true
    ),
    VirtualGift(
        id = "seed_heart_rain",
        name = "Chuva de Corações",
        emoji = "💖",
        coinCost = 60L,
        xpBonus = 40L,
        effectType = GiftEffectType.HEART_RAIN.name,
        accentHex = 0xFFFF2E93L,
        durationSec = 4L,
        active = true
    ),
    VirtualGift(
        id = "seed_rocket_launch",
        name = "Foguete Ciber",
        emoji = "🚀",
        coinCost = 120L,
        xpBonus = 85L,
        effectType = GiftEffectType.ROCKET_LAUNCH.name,
        accentHex = 0xFF7B2DFFL,
        durationSec = 4L,
        active = true
    ),
    VirtualGift(
        id = "seed_neon_fireworks",
        name = "Show de Fogos",
        emoji = "🎆",
        coinCost = 200L,
        xpBonus = 150L,
        effectType = GiftEffectType.NEON_FIREWORKS.name,
        accentHex = 0xFF00E699L,
        durationSec = 5L,
        active = true
    ),
    VirtualGift(
        id = "seed_crown_vip",
        name = "Coroa VIP 3D",
        emoji = "👑",
        coinCost = 500L,
        xpBonus = 380L,
        effectType = GiftEffectType.CROWN_HALO.name,
        accentHex = 0xFFFFD166L,
        durationSec = 6L,
        active = true
    )
)



