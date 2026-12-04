package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- USERS & ADMIN GOVERNANCE ---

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

// --- COIN TRANSACTIONS & ECONOMY CONFIGURATION ---

enum class CoinTransactionType(val label: String, val isCredit: Boolean) {
    STARTER_BONUS("Bônus Inicial", true),
    MATCH_REWARD("Prêmio de Partida", true),
    CHEST_SPEND("Abertura Baú Neon", false),
    GIFT_SEND("Envio de Presente", false),
    ADMIN_GRANT("Crédito Admin", true),
    ADMIN_DEDUCT("Débito Admin", false);

    companion object {
        fun fromRaw(raw: String?): CoinTransactionType =
            entries.firstOrNull { it.name == raw } ?: MATCH_REWARD
    }
}

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userNickname: String = "",
    val type: String = CoinTransactionType.MATCH_REWARD.name,
    val amountDelta: Long = 0L,
    val balanceAfter: Long = 0L,
    val description: String = "",
    val referenceId: String = "",
    val actorId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedType: CoinTransactionType get() = CoinTransactionType.fromRaw(type)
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

// --- VIRTUAL GIFT CATALOG & LIVE GIFT EFFECTS ---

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

data class AdminDashboardMetrics(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val blockedUsers: Int = 0,
    val activeRooms: Int = 0,
    val totalRoomsInFirestore: Int = 0,
    val onlinePlayersInRooms: Int = 0,
    val roomsWithAvailableSpots: Int = 0,
    val isUsersLoading: Boolean = false,
    val isRoomsLoading: Boolean = false,
    val usersError: String? = null,
    val roomsError: String? = null
) {
    val isSyncing: Boolean get() = isUsersLoading || isRoomsLoading
    val hasError: Boolean get() = usersError != null || roomsError != null
}

fun computeAdminDashboardMetrics(
    usersState: UiState<List<UserProfile>>,
    userRows: List<AdminUserRow>,
    roomsState: UiState<List<PartyRoom>>
): AdminDashboardMetrics {
    val firestoreUsers = (usersState as? UiState.Success)?.data.orEmpty()
    val blockedCount = userRows.count { it.isBlocked }
    val totalUsersCount = maxOf(firestoreUsers.size, userRows.size)
    val activeUsersCount = (totalUsersCount - blockedCount).coerceAtLeast(0)

    val allRooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val liveRooms = allRooms.filter { it.openLobby && it.parsedStatus != RoomStatus.FINISHED }

    return AdminDashboardMetrics(
        totalUsers = totalUsersCount,
        activeUsers = activeUsersCount,
        blockedUsers = blockedCount,
        activeRooms = liveRooms.size,
        totalRoomsInFirestore = allRooms.size,
        onlinePlayersInRooms = liveRooms.sumOf { it.currentPlayerCount },
        roomsWithAvailableSpots = liveRooms.count { !it.isFull },
        isUsersLoading = usersState is UiState.Loading,
        isRoomsLoading = roomsState is UiState.Loading,
        usersError = (usersState as? UiState.Error)?.message,
        roomsError = (roomsState as? UiState.Error)?.message
    )
}

fun filterVirtualGifts(
    gifts: List<VirtualGift>,
    query: String,
    statusFilter: Int,
    effectFilter: GiftEffectType? = null
): List<VirtualGift> {
    val cleanQuery = query.trim().lowercase()
    return gifts.filter { gift ->
        val matchesStatus = when (statusFilter) {
            1 -> gift.active
            2 -> !gift.active
            else -> true
        }
        val matchesEffect = effectFilter == null || gift.parsedEffectType == effectFilter
        val matchesQuery = cleanQuery.isEmpty() ||
            gift.name.lowercase().contains(cleanQuery) ||
            gift.emoji.contains(cleanQuery) ||
            gift.parsedEffectType.label.lowercase().contains(cleanQuery) ||
            gift.id.lowercase().contains(cleanQuery)
        matchesStatus && matchesEffect && matchesQuery
    }
}


