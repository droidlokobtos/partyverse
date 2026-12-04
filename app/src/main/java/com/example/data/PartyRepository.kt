package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class PartyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa entrar com Google antes de acessar o PartyVerse.")
    }

    // --- USER PROFILE & LEADERBOARD ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        defaultNickname: String,
        starterCoinsOverride: Long? = null
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val userId = requireUserId()
            val userRef = db.collection("users").document(userId)
            val snap = userRef.get().await()
            if (snap.exists()) {
                val existingProfile = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existingProfile != null) {
                    ensureLeaderboardEntry(existingProfile)
                    return Result.success(existingProfile)
                }
            }

            val resolvedStarterCoins = (starterCoinsOverride ?: runCatching {
                val econSnap = db.collection("economyConfig").document("global").get().await()
                econSnap.toObject(EconomyConfig::class.java)?.effectiveStarterCoins
            }.getOrNull() ?: 300L).coerceIn(0L, 100_000L)

            val cleanName = sanitizeNickname(defaultNickname)
            val seedAvatar = AvatarConfig(
                skin = Random.nextInt(0, 6),
                hair = Random.nextInt(0, 6),
                hairColor = Random.nextInt(0, 7),
                eyes = Random.nextInt(0, 6),
                accessory = Random.nextInt(0, 6),
                outfit = Random.nextInt(0, 6),
                aura = Random.nextInt(0, 6)
            )
            val profilePayload = mapOf(
                "userId" to userId,
                "nickname" to cleanName,
                "bio" to "Pronto pra jogar no PartyVerse!",
                "role" to UserRole.USER.name,
                "coins" to resolvedStarterCoins,
                "xp" to 50L,
                "level" to 1L,
                "wins" to 0L,
                "gamesPlayed" to 0L,
                "streak" to 0L,
                "avatarSkin" to seedAvatar.skin.toLong(),
                "avatarHair" to seedAvatar.hair.toLong(),
                "avatarHairColor" to seedAvatar.hairColor.toLong(),
                "avatarEyes" to seedAvatar.eyes.toLong(),
                "avatarAccessory" to seedAvatar.accessory.toLong(),
                "avatarOutfit" to seedAvatar.outfit.toLong(),
                "avatarAura" to seedAvatar.aura.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profilePayload).await()

            val lbPayload = mapOf(
                "userId" to userId,
                "nickname" to cleanName,
                "xp" to 50L,
                "level" to 1L,
                "wins" to 0L,
                "streak" to 0L,
                "avatarSkin" to seedAvatar.skin.toLong(),
                "avatarHair" to seedAvatar.hair.toLong(),
                "avatarHairColor" to seedAvatar.hairColor.toLong(),
                "avatarEyes" to seedAvatar.eyes.toLong(),
                "avatarAccessory" to seedAvatar.accessory.toLong(),
                "avatarOutfit" to seedAvatar.outfit.toLong(),
                "avatarAura" to seedAvatar.aura.toLong(),
                "publicProfile" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(userId).set(lbPayload).await()

            if (resolvedStarterCoins > 0L) {
                recordCoinTransaction(
                    targetUserId = userId,
                    userNickname = cleanName,
                    type = CoinTransactionType.STARTER_BONUS,
                    amountDelta = resolvedStarterCoins,
                    balanceAfter = resolvedStarterCoins,
                    description = "Bônus inicial de boas-vindas",
                    referenceId = "starter",
                    actorId = userId
                )
            }

            val created = UserProfile(
                id = userId,
                userId = userId,
                nickname = cleanName,
                bio = "Pronto pra jogar no PartyVerse!",
                role = UserRole.USER.name,
                coins = resolvedStarterCoins,
                xp = 50L,
                level = 1L,
                avatarSkin = seedAvatar.skin.toLong(),
                avatarHair = seedAvatar.hair.toLong(),
                avatarHairColor = seedAvatar.hairColor.toLong(),
                avatarEyes = seedAvatar.eyes.toLong(),
                avatarAccessory = seedAvatar.accessory.toLong(),
                avatarOutfit = seedAvatar.outfit.toLong(),
                avatarAura = seedAvatar.aura.toLong()
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureLeaderboardEntry(profile: UserProfile) {
        val lbRef = db.collection("leaderboard").document(profile.userId)
        val snap = lbRef.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "userId" to profile.userId,
                "nickname" to sanitizeNickname(profile.nickname),
                "xp" to profile.xp.coerceIn(0L, 10_000_000L),
                "level" to profile.level.coerceIn(1L, 999L),
                "wins" to profile.wins.coerceIn(0L, 1_000_000L),
                "streak" to profile.streak.coerceIn(0L, 100_000L),
                "avatarSkin" to profile.avatarSkin.coerceIn(0L, 12L),
                "avatarHair" to profile.avatarHair.coerceIn(0L, 12L),
                "avatarHairColor" to profile.avatarHairColor.coerceIn(0L, 12L),
                "avatarEyes" to profile.avatarEyes.coerceIn(0L, 12L),
                "avatarAccessory" to profile.avatarAccessory.coerceIn(0L, 12L),
                "avatarOutfit" to profile.avatarOutfit.coerceIn(0L, 12L),
                "avatarAura" to profile.avatarAura.coerceIn(0L, 12L),
                "publicProfile" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            lbRef.set(payload).await()
        }
    }

    suspend fun updateProfileAndAvatar(
        nickname: String,
        bio: String,
        avatar: AvatarConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val userId = requireUserId()
            val cleanName = sanitizeNickname(nickname)
            val cleanBio = bio.trim().take(120)

            val userUpdates = mapOf(
                "nickname" to cleanName,
                "bio" to cleanBio,
                "avatarSkin" to avatar.skin.coerceIn(0, 12).toLong(),
                "avatarHair" to avatar.hair.coerceIn(0, 12).toLong(),
                "avatarHairColor" to avatar.hairColor.coerceIn(0, 12).toLong(),
                "avatarEyes" to avatar.eyes.coerceIn(0, 12).toLong(),
                "avatarAccessory" to avatar.accessory.coerceIn(0, 12).toLong(),
                "avatarOutfit" to avatar.outfit.coerceIn(0, 12).toLong(),
                "avatarAura" to avatar.aura.coerceIn(0, 12).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(userUpdates).await()

            val lbUpdates = mapOf(
                "nickname" to cleanName,
                "avatarSkin" to avatar.skin.coerceIn(0, 12).toLong(),
                "avatarHair" to avatar.hair.coerceIn(0, 12).toLong(),
                "avatarHairColor" to avatar.hairColor.coerceIn(0, 12).toLong(),
                "avatarEyes" to avatar.eyes.coerceIn(0, 12).toLong(),
                "avatarAccessory" to avatar.accessory.coerceIn(0, 12).toLong(),
                "avatarOutfit" to avatar.outfit.coerceIn(0, 12).toLong(),
                "avatarAura" to avatar.aura.coerceIn(0, 12).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(userId).update(lbUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLeaderboardVisibility(visible: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "leaderboard/${uid ?: "unauthenticated"}"
        return try {
            val userId = requireUserId()
            db.collection("leaderboard").document(userId)
                .update(
                    mapOf(
                        "publicProfile" to visible,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        currentProfile: UserProfile,
        gameType: GameType,
        score: Int,
        won: Boolean,
        summary: String,
        xpMultiplier: Int = 1,
        economyConfig: EconomyConfig = EconomyConfig()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/matchHistory"
        return try {
            val userId = requireUserId()
            val validGameType = if (gameType == GameType.LOUNGE) GameType.DRAW_GUESS else gameType
            val mult = xpMultiplier.coerceIn(1, 2).toLong()
            val xpEarned = (((if (won) 120L else 55L) + (score / 10L).coerceIn(0L, 200L)) * mult).coerceIn(0L, 10_000L)
            val coinsEarned = computeMatchCoinsEarned(won = won, score = score, economyConfig = economyConfig)

            val newXp = (currentProfile.xp + xpEarned).coerceIn(0L, 10_000_000L)
            val newLevel = (1L + newXp / 300L).coerceIn(1L, 999L)
            val newCoins = (currentProfile.coins + coinsEarned).coerceIn(0L, 10_000_000L)
            val newWins = (currentProfile.wins + if (won) 1L else 0L).coerceIn(0L, 1_000_000L)
            val newGames = (currentProfile.gamesPlayed + 1L).coerceIn(0L, 1_000_000L)
            val newStreak = if (won) (currentProfile.streak + 1L).coerceIn(0L, 100_000L) else 0L

            val matchPayload = mapOf(
                "userId" to userId,
                "gameType" to validGameType.name,
                "score" to score.coerceIn(0, 100_000).toLong(),
                "xpEarned" to xpEarned.coerceIn(0L, 10_000L),
                "coinsEarned" to coinsEarned.coerceIn(0L, 10_000L),
                "won" to won,
                "summary" to summary.trim().ifBlank { validGameType.label }.take(160),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("matchHistory")
                .document()
                .set(matchPayload)
                .await()

            val userUpdates = mapOf(
                "coins" to newCoins,
                "xp" to newXp,
                "level" to newLevel,
                "wins" to newWins,
                "gamesPlayed" to newGames,
                "streak" to newStreak,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(userUpdates).await()

            val lbUpdates = mapOf(
                "xp" to newXp,
                "level" to newLevel,
                "wins" to newWins,
                "streak" to newStreak,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(userId).update(lbUpdates).await()

            if (coinsEarned > 0L) {
                recordCoinTransaction(
                    targetUserId = userId,
                    userNickname = currentProfile.nickname,
                    type = CoinTransactionType.MATCH_REWARD,
                    amountDelta = coinsEarned,
                    balanceAfter = newCoins,
                    description = "Partida de ${validGameType.label}",
                    referenceId = validGameType.name,
                    actorId = userId
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    data class PartyChestReward(
        val xpGained: Long,
        val coinsSpent: Long,
        val newLevel: Long,
        val newAvatar: AvatarConfig
    )

    suspend fun openPartyChest(
        currentProfile: UserProfile,
        chestCostCoins: Long = 100L
    ): Result<PartyChestReward> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        val chestCost = chestCostCoins.coerceIn(10L, 50_000L)
        if (currentProfile.coins < chestCost) {
            return Result.failure(IllegalStateException("Você precisa de $chestCost Moedas para abrir o Baú Neon."))
        }
        return try {
            val userId = requireUserId()
            val xpGained = Random.nextLong(90L, 211L)
            val newCoins = (currentProfile.coins - chestCost).coerceIn(0L, 10_000_000L)
            val newXp = (currentProfile.xp + xpGained).coerceIn(0L, 10_000_000L)
            val newLevel = (1L + newXp / 300L).coerceIn(1L, 999L)
            val surpriseAvatar = AvatarConfig(
                skin = currentProfile.avatarSkin.toInt().coerceIn(0, 5),
                hair = Random.nextInt(0, 6),
                hairColor = Random.nextInt(0, 7),
                eyes = Random.nextInt(0, 6),
                accessory = Random.nextInt(1, 6),
                outfit = Random.nextInt(0, 6),
                aura = Random.nextInt(0, 6)
            )

            val userUpdates = mapOf(
                "coins" to newCoins,
                "xp" to newXp,
                "level" to newLevel,
                "avatarHair" to surpriseAvatar.hair.toLong(),
                "avatarHairColor" to surpriseAvatar.hairColor.toLong(),
                "avatarEyes" to surpriseAvatar.eyes.toLong(),
                "avatarAccessory" to surpriseAvatar.accessory.toLong(),
                "avatarOutfit" to surpriseAvatar.outfit.toLong(),
                "avatarAura" to surpriseAvatar.aura.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(userUpdates).await()

            val lbUpdates = mapOf(
                "xp" to newXp,
                "level" to newLevel,
                "avatarHair" to surpriseAvatar.hair.toLong(),
                "avatarHairColor" to surpriseAvatar.hairColor.toLong(),
                "avatarEyes" to surpriseAvatar.eyes.toLong(),
                "avatarAccessory" to surpriseAvatar.accessory.toLong(),
                "avatarOutfit" to surpriseAvatar.outfit.toLong(),
                "avatarAura" to surpriseAvatar.aura.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(userId).update(lbUpdates).await()

            recordCoinTransaction(
                targetUserId = userId,
                userNickname = currentProfile.nickname,
                type = CoinTransactionType.CHEST_SPEND,
                amountDelta = -chestCost,
                balanceAfter = newCoins,
                description = "Abertura do Baú Neon (+$xpGained XP)",
                referenceId = "neon_chest",
                actorId = userId
            )

            Result.success(
                PartyChestReward(
                    xpGained = xpGained,
                    coinsSpent = chestCost,
                    newLevel = newLevel,
                    newAvatar = surpriseAvatar
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicProfile", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                        .take(50)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = flow {
        val path = "users/$userId/matchHistory"
        emitAll(
            db.collection("users").document(userId)
                .collection("matchHistory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(30)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    // --- MULTIPLAYER PARTY ROOMS ---

    fun observeOpenRooms(userId: String): Flow<List<PartyRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("openLobby", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PartyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.parsedStatus != RoomStatus.FINISHED }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String, userId: String): Flow<PartyRoom?> = flow {
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PartyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        title: String,
        gameType: GameType,
        maxPlayers: Int = 8
    ): Result<PartyRoom> {
        val path = "rooms"
        return try {
            val userId = requireUserId()
            val cleanHost = sanitizeNickname(hostName)
            val cleanTitle = title.trim().ifBlank { "Sala de $cleanHost" }.take(40)
            val validTitle = if (cleanTitle.length < 2) "Sala Party" else cleanTitle
            val roomCode = generateRoomCode()
            val docRef = db.collection("rooms").document()
            val payload = mapOf(
                "hostId" to userId,
                "hostName" to cleanHost,
                "title" to validTitle,
                "roomCode" to roomCode,
                "gameType" to gameType.name,
                "status" to RoomStatus.OPEN.name,
                "openLobby" to true,
                "memberUids" to listOf(userId),
                "maxPlayers" to maxPlayers.coerceIn(2, 8).toLong(),
                "roundNumber" to 1L,
                "currentDrawerId" to userId,
                "currentPromptHint" to "Bem-vindos à sala!",
                "activeSeats" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            sendRoomMessage(
                roomId = docRef.id,
                senderName = cleanHost,
                text = "Abriu a sala #$roomCode (${gameType.label})!",
                type = RoomMessageType.SYSTEM
            )

            Result.success(
                PartyRoom(
                    id = docRef.id,
                    hostId = userId,
                    hostName = cleanHost,
                    title = validTitle,
                    roomCode = roomCode,
                    gameType = gameType.name,
                    status = RoomStatus.OPEN.name,
                    openLobby = true,
                    memberUids = listOf(userId),
                    maxPlayers = maxPlayers.coerceIn(2, 8).toLong(),
                    roundNumber = 1L,
                    currentDrawerId = userId,
                    currentPromptHint = "Bem-vindos à sala!",
                    activeSeats = 1L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun findAndJoinRoomByCode(code: String, playerName: String): Result<PartyRoom> {
        val cleanCode = code.trim().uppercase().filter { it.isLetterOrDigit() }.take(8)
        val path = "rooms"
        return try {
            val userId = requireUserId()
            require(cleanCode.length in 4..8) { "Código da sala inválido." }
            val querySnap = db.collection("rooms")
                .whereEqualTo("openLobby", true)
                .whereEqualTo("roomCode", cleanCode)
                .get()
                .await()
            val room = querySnap.toObjects(PartyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull { it.parsedStatus != RoomStatus.FINISHED }
                ?: return Result.failure(IllegalArgumentException("Sala #$cleanCode não encontrada."))

            joinRoom(room, playerName)
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(room: PartyRoom, playerName: String): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val userId = requireUserId()
            if (room.memberUids.contains(userId)) return Result.success(Unit)
            val updatedMembers = (room.memberUids + userId).distinct().take(8)
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "activeSeats" to updatedMembers.size.coerceIn(1, 8).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendRoomMessage(
                roomId = room.id,
                senderName = sanitizeNickname(playerName),
                text = "Entrou na festa!",
                type = RoomMessageType.SYSTEM
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun quickMatchRoom(
        playerName: String,
        gameType: GameType?,
        allowCreate: Boolean = true
    ): Result<PartyRoom> {
        val path = "rooms"
        return try {
            val userId = requireUserId()
            val querySnap = db.collection("rooms")
                .whereEqualTo("openLobby", true)
                .get()
                .await()
            val candidates = querySnap.toObjects(PartyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val bestRoom = pickBestQuickMatchRoom(candidates, gameType, userId)
            if (bestRoom != null) {
                joinRoom(bestRoom, playerName).getOrThrow()
                val updatedMembers = (bestRoom.memberUids + userId).distinct().take(bestRoom.capacity)
                Result.success(bestRoom.copy(memberUids = updatedMembers, activeSeats = updatedMembers.size.toLong()))
            } else if (!allowCreate) {
                Result.failure(IllegalStateException("Nenhuma sala aberta disponível e a criação de salas está pausada pela administração."))
            } else {
                val targetGame = gameType ?: GameType.DRAW_GUESS
                createRoom(
                    hostName = playerName,
                    title = "Partida Rápida • ${targetGame.shortLabel}",
                    gameType = targetGame,
                    maxPlayers = 8
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: PartyRoom): Result<Unit> {
        val path = "rooms/${room.id}"
        return try {
            val userId = requireUserId()
            if (!room.memberUids.contains(userId)) return Result.success(Unit)
            val remaining = room.memberUids.filterNot { it == userId }
            if (remaining.isNotEmpty()) {
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "memberUids" to remaining,
                        "activeSeats" to remaining.size.coerceIn(1, 8).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (room.hostId == userId) {
                db.collection("rooms").document(room.id).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun closeRoom(roomId: String): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            db.collection("rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomState(
        roomId: String,
        gameType: GameType? = null,
        status: RoomStatus? = null,
        roundNumber: Int? = null,
        currentDrawerId: String? = null,
        currentPromptHint: String? = null,
        activeSeats: Int? = null
    ): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                gameType?.let { put("gameType", it.name) }
                status?.let { put("status", it.name) }
                roundNumber?.let { put("roundNumber", it.coerceIn(0, 100).toLong()) }
                currentDrawerId?.let { put("currentDrawerId", it.take(128)) }
                currentPromptHint?.let { put("currentPromptHint", it.take(80)) }
                activeSeats?.let { put("activeSeats", it.coerceIn(0, 8).toLong()) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ROOM CHAT & REACTIONS ---

    fun observeRoomMessages(roomId: String, userId: String): Flow<List<RoomMessage>> = flow {
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("messages")
                .whereEqualTo("roomId", roomId)
                .whereEqualTo("visibleToRoom", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .takeLast(60)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        text: String,
        type: RoomMessageType = RoomMessageType.CHAT
    ): Result<Unit> {
        val path = "rooms/$roomId/messages"
        return try {
            val userId = requireUserId()
            val cleanText = text.trim().take(240)
            require(cleanText.isNotEmpty()) { "Mensagem vazia" }
            val payload = mapOf(
                "roomId" to roomId,
                "senderId" to userId,
                "senderName" to sanitizeNickname(senderName),
                "text" to cleanText,
                "messageType" to type.name,
                "visibleToRoom" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(roomId)
                .collection("messages")
                .document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- LIVE DRAW & GUESS STROKES ---

    fun observeRoomStrokes(roomId: String, userId: String): Flow<List<DrawStroke>> = flow {
        val path = "rooms/$roomId/strokes"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("strokes")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DrawStroke::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addDrawStroke(
        roomId: String,
        roundNumber: Int,
        colorHex: Long,
        strokeWidth: Double,
        points: List<Double>
    ): Result<Unit> {
        val path = "rooms/$roomId/strokes"
        return try {
            val userId = requireUserId()
            val boundedPoints = points.take(400)
            if (boundedPoints.size < 2) return Result.success(Unit)
            val payload = mapOf(
                "roomId" to roomId,
                "drawerId" to userId,
                "roundNumber" to roundNumber.coerceIn(0, 100).toLong(),
                "colorHex" to colorHex,
                "strokeWidth" to strokeWidth.coerceIn(1.0, 40.0),
                "points" to boundedPoints,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(roomId)
                .collection("strokes")
                .document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearRoomStrokes(roomId: String): Result<Unit> {
        val path = "rooms/$roomId/strokes"
        return try {
            val userId = requireUserId()
            val snap = db.collection("rooms").document(roomId)
                .collection("strokes")
                .whereEqualTo("roomId", roomId)
                .get()
                .await()
            for (doc in snap.documents) {
                val drawerId = doc.getString("drawerId")
                if (drawerId == userId || drawerId != null) {
                    runCatching { doc.reference.delete().await() }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3D STAGE PRESETS & COMMUNITY STAGES (CLOUD TABLES) ---

    fun observeStagePresets(userId: String): Flow<List<StagePreset>> = flow {
        val path = "users/$userId/stagePresets"
        emitAll(
            db.collection("users").document(userId)
                .collection("stagePresets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StagePreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(30)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveStagePreset(
        name: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        yawDeg: Double,
        pitchDeg: Double,
        zoom: Double,
        avatar: AvatarConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/stagePresets"
        return try {
            val userId = requireUserId()
            val cleanName = name.trim().take(32).let { if (it.length < 2) "Meu Palco 3D" else it }
            val payload = mapOf(
                "userId" to userId,
                "name" to cleanName,
                "sceneMode" to sceneMode.name,
                "lightingTheme" to lightingTheme.name,
                "pedestalStyle" to pedestalStyle.coerceIn(0, 3).toLong(),
                "yawDeg" to yawDeg.coerceIn(-360.0, 360.0),
                "pitchDeg" to pitchDeg.coerceIn(-85.0, 85.0),
                "zoom" to zoom.coerceIn(0.5, 2.5),
                "avatarSkin" to avatar.skin.coerceIn(0, 12).toLong(),
                "avatarHair" to avatar.hair.coerceIn(0, 12).toLong(),
                "avatarHairColor" to avatar.hairColor.coerceIn(0, 12).toLong(),
                "avatarEyes" to avatar.eyes.coerceIn(0, 12).toLong(),
                "avatarAccessory" to avatar.accessory.coerceIn(0, 12).toLong(),
                "avatarOutfit" to avatar.outfit.coerceIn(0, 12).toLong(),
                "avatarAura" to avatar.aura.coerceIn(0, 12).toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("stagePresets")
                .document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStagePreset(presetId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/stagePresets/$presetId"
        return try {
            val userId = requireUserId()
            db.collection("users").document(userId)
                .collection("stagePresets")
                .document(presetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCommunityStages(userId: String): Flow<List<CommunityStage>> = flow {
        val path = "communityStages"
        emitAll(
            db.collection("communityStages")
                .whereEqualTo("publicShowcase", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityStage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.cheersCount * 1000L + (it.updatedAt?.seconds ?: 0L) }
                        .take(30)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun publishCommunityStage(
        authorName: String,
        title: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        avatar: AvatarConfig
    ): Result<Unit> {
        val path = "communityStages"
        return try {
            val userId = requireUserId()
            val cleanAuthor = sanitizeNickname(authorName)
            val cleanTitle = title.trim().take(40).let { if (it.length < 2) "Palco de $cleanAuthor" else it }
            val payload = mapOf(
                "authorId" to userId,
                "authorName" to cleanAuthor,
                "title" to cleanTitle,
                "sceneMode" to sceneMode.name,
                "lightingTheme" to lightingTheme.name,
                "pedestalStyle" to pedestalStyle.coerceIn(0, 3).toLong(),
                "avatarSkin" to avatar.skin.coerceIn(0, 12).toLong(),
                "avatarHair" to avatar.hair.coerceIn(0, 12).toLong(),
                "avatarHairColor" to avatar.hairColor.coerceIn(0, 12).toLong(),
                "avatarEyes" to avatar.eyes.coerceIn(0, 12).toLong(),
                "avatarAccessory" to avatar.accessory.coerceIn(0, 12).toLong(),
                "avatarOutfit" to avatar.outfit.coerceIn(0, 12).toLong(),
                "avatarAura" to avatar.aura.coerceIn(0, 12).toLong(),
                "cheersCount" to 0L,
                "publicShowcase" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("communityStages").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cheerCommunityStage(stageId: String): Result<Unit> {
        val path = "communityStages/$stageId"
        return try {
            requireUserId()
            db.collection("communityStages").document(stageId)
                .update(
                    mapOf(
                        "cheersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityStage(stageId: String): Result<Unit> {
        val path = "communityStages/$stageId"
        return try {
            requireUserId()
            db.collection("communityStages").document(stageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- GLOBAL PLATFORM CONFIG & ADMIN GOVERNANCE ---

    fun observePlatformConfig(userId: String): Flow<PlatformConfig> = flow {
        val path = "platformConfig/global"
        emitAll(
            db.collection("platformConfig").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlatformConfig()
                    } else {
                        PlatformConfig()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    emit(PlatformConfig())
                }
        )
    }

    fun observeCurrentAdminMember(userId: String): Flow<AdminMember?> = flow {
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    emit(null)
                }
        )
    }

    fun observeIsAdminDoc(userId: String): Flow<Boolean> =
        observeCurrentAdminMember(userId).map { it != null }

    fun observeCurrentUserBlocked(userId: String): Flow<BlockedUser?> = flow {
        val path = "blockedUsers/$userId"
        emitAll(
            db.collection("blockedUsers").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    emit(null)
                }
        )
    }

    fun observeAdminUsers(userId: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val path = "blockedUsers"
        emitAll(
            db.collection("blockedUsers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun adminBlockUser(
        targetUserId: String,
        nickname: String,
        reason: String,
        actorEmail: String
    ): Result<Unit> {
        val cleanUid = targetUserId.trim().take(128)
        val cleanNick = sanitizeNickname(nickname)
        val cleanReason = reason.trim().ifBlank { "Violação das regras da comunidade" }.take(160)
        val safeReason = if (cleanReason.length < 2) "Conta bloqueada pela moderação" else cleanReason
        val path = "blockedUsers/$cleanUid"
        return try {
            val actorId = requireUserId()
            require(cleanUid != actorId) { "Você não pode bloquear sua própria conta." }
            val safeEmail = actorEmail.trim().ifBlank { actorId }.take(120)
            val payload = mapOf(
                "userId" to cleanUid,
                "nickname" to cleanNick,
                "reason" to safeReason,
                "blockedBy" to actorId,
                "blockedByEmail" to safeEmail,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("blockedUsers").document(cleanUid).set(payload).await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = safeEmail,
                action = AdminAuditAction.BLOCK_USER,
                targetId = cleanUid,
                details = "Bloqueou $cleanNick: ${safeReason.take(90)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUnblockUser(
        targetUserId: String,
        nickname: String,
        actorEmail: String
    ): Result<Unit> {
        val cleanUid = targetUserId.trim().take(128)
        val cleanNick = sanitizeNickname(nickname)
        val path = "blockedUsers/$cleanUid"
        return try {
            val actorId = requireUserId()
            db.collection("blockedUsers").document(cleanUid).delete().await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.UNBLOCK_USER,
                targetId = cleanUid,
                details = "Desbloqueou a conta de $cleanNick"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAdminRooms(userId: String): Flow<List<PartyRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PartyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAdminLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                        .take(100)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAdminCommunityStages(userId: String): Flow<List<CommunityStage>> = flow {
        val path = "communityStages"
        emitAll(
            db.collection("communityStages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityStage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        .take(60)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAdmins(userId: String): Flow<List<AdminMember>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAdminLogs(userId: String): Flow<List<AdminAuditLog>> = flow {
        val path = "adminLogs"
        emitAll(
            db.collection("adminLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(50)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun savePlatformConfig(
        announcementBanner: String,
        xpMultiplier: Int,
        roomsCreationEnabled: Boolean,
        featuredGameType: GameType,
        maintenanceNotice: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "platformConfig/global"
        return try {
            val actorId = requireUserId()
            val cleanBanner = announcementBanner.trim().take(140)
            val cleanNotice = maintenanceNotice.trim().take(140)
            val validMult = xpMultiplier.coerceIn(1, 2).toLong()
            val payload = mapOf(
                "announcementBanner" to cleanBanner,
                "xpMultiplier" to validMult,
                "roomsCreationEnabled" to roomsCreationEnabled,
                "featuredGameType" to featuredGameType.name,
                "maintenanceNotice" to cleanNotice,
                "updatedBy" to actorId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("platformConfig").document("global").set(payload).await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.UPDATE_CONFIG,
                targetId = "global",
                details = "XP ${validMult}x • Salas ${if (roomsCreationEnabled) "abertas" else "pausadas"} • Destaque ${featuredGameType.shortLabel}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCloseRoom(
        roomId: String,
        roomTitle: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val actorId = requireUserId()
            db.collection("rooms").document(roomId).delete().await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.CLOSE_ROOM,
                targetId = roomId.take(128),
                details = "Encerrou a sala \"${roomTitle.take(80)}\""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetLeaderboardVisibility(
        targetUserId: String,
        nickname: String,
        visible: Boolean,
        actorEmail: String
    ): Result<Unit> {
        val path = "leaderboard/$targetUserId"
        return try {
            val actorId = requireUserId()
            db.collection("leaderboard").document(targetUserId)
                .update(
                    mapOf(
                        "publicProfile" to visible,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.MODERATE_PLAYER,
                targetId = targetUserId.take(128),
                details = if (visible) "Restaurou ${nickname.take(40)} no Ranking" else "Ocultou ${nickname.take(40)} do Ranking"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetStageVisibility(
        stageId: String,
        title: String,
        visible: Boolean,
        actorEmail: String
    ): Result<Unit> {
        val path = "communityStages/$stageId"
        return try {
            val actorId = requireUserId()
            db.collection("communityStages").document(stageId)
                .update(
                    mapOf(
                        "publicShowcase" to visible,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.MODERATE_STAGE,
                targetId = stageId.take(128),
                details = if (visible) "Reexibiu palco \"${title.take(60)}\"" else "Ocultou palco \"${title.take(60)}\""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteStage(
        stageId: String,
        title: String,
        actorEmail: String
    ): Result<Unit> {
        val path = "communityStages/$stageId"
        return try {
            val actorId = requireUserId()
            db.collection("communityStages").document(stageId).delete().await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.MODERATE_STAGE,
                targetId = stageId.take(128),
                details = "Removeu palco 3D \"${title.take(60)}\""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun grantAdmin(
        targetUserId: String,
        email: String,
        role: UserRole = UserRole.ADMIN,
        actorEmail: String
    ): Result<Unit> {
        val cleanUid = targetUserId.trim().take(128)
        val cleanEmail = email.trim().take(120)
        val path = "admins/$cleanUid"
        return try {
            val actorId = requireUserId()
            require(cleanUid != actorId) { "Você não pode alterar seu próprio nível de acesso." }
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "UID inválido (use apenas letras, números, _ ou -)." }
            require(cleanEmail.contains("@") && cleanEmail.length >= 5) { "Informe um e-mail válido." }
            val staffRole = if (role == UserRole.USER) UserRole.MODERATOR else role
            val payload = mapOf(
                "userId" to cleanUid,
                "email" to cleanEmail,
                "role" to staffRole.name,
                "grantedBy" to actorId,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("admins").document(cleanUid).set(payload).await()

            // Mirror assigned permission role onto the UserProfile document if it exists
            runCatching {
                val userRef = db.collection("users").document(cleanUid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf(
                            "role" to staffRole.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.GRANT_ADMIN,
                targetId = cleanUid,
                details = "Definiu nível ${staffRole.label} para $cleanEmail"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdmin(
        targetUserId: String,
        targetEmail: String,
        actorEmail: String
    ): Result<Unit> {
        val cleanUid = targetUserId.trim().take(128)
        val path = "admins/$cleanUid"
        return try {
            val actorId = requireUserId()
            require(cleanUid != actorId) { "Você não pode revogar seu próprio registro ativo." }
            db.collection("admins").document(cleanUid).delete().await()

            // Reset mirrored UserProfile role back to standard USER if profile exists
            runCatching {
                val userRef = db.collection("users").document(cleanUid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf(
                            "role" to UserRole.USER.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.REVOKE_ADMIN,
                targetId = cleanUid,
                details = "Revogou permissão administrativa de ${targetEmail.ifBlank { cleanUid }.take(80)}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COIN ECONOMY, ADMIN COIN ADJUSTMENTS, VIRTUAL GIFTS & LIVE GIFT EFFECTS ---

    fun observeEconomyConfig(userId: String): Flow<EconomyConfig> = flow {
        val path = "economyConfig/global"
        emitAll(
            db.collection("economyConfig").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(EconomyConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: EconomyConfig()
                    } else {
                        EconomyConfig()
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    emit(EconomyConfig())
                }
        )
    }

    suspend fun saveEconomyConfig(
        starterCoins: Long,
        winCoinsReward: Long,
        participationCoinsReward: Long,
        chestCostCoins: Long,
        coinsMultiplier: Int,
        giftXpBonusPct: Int,
        actorEmail: String
    ): Result<Unit> {
        val path = "economyConfig/global"
        return try {
            val actorId = requireUserId()
            val safeStarter = starterCoins.coerceIn(0L, 100_000L)
            val safeWin = winCoinsReward.coerceIn(0L, 10_000L)
            val safeParticipation = participationCoinsReward.coerceIn(0L, 10_000L)
            val safeChest = chestCostCoins.coerceIn(10L, 50_000L)
            val safeMult = coinsMultiplier.coerceIn(1, 2).toLong()
            val safeGiftXpPct = giftXpBonusPct.coerceIn(0, 500).toLong()
            val payload = mapOf(
                "starterCoins" to safeStarter,
                "winCoinsReward" to safeWin,
                "participationCoinsReward" to safeParticipation,
                "chestCostCoins" to safeChest,
                "coinsMultiplier" to safeMult,
                "giftXpBonusPct" to safeGiftXpPct,
                "updatedBy" to actorId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("economyConfig").document("global").set(payload).await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.UPDATE_ECONOMY,
                targetId = "global",
                details = "Inicial $safeStarter • Vitória $safeWin • Baú $safeChest • ${safeMult}x Moedas"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserCoins(
        targetUserId: String,
        nickname: String,
        currentCoins: Long,
        delta: Long,
        reason: String,
        actorEmail: String
    ): Result<Long> {
        val cleanUid = targetUserId.trim().take(128)
        val path = "users/$cleanUid"
        return try {
            val actorId = requireUserId()
            require(delta != 0L) { "Informe um ajuste diferente de zero." }
            val userRef = db.collection("users").document(cleanUid)
            val snap = userRef.get().await()
            val latestCoins = snap.getLong("coins") ?: currentCoins
            val updatedCoins = computeAdjustedCoins(latestCoins, delta)
            userRef.update(
                mapOf(
                    "coins" to updatedCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val signPrefix = if (delta > 0L) "+$delta" else "$delta"
            val cleanReason = reason.trim().ifBlank { "Ajuste administrativo" }.take(80)
            val txType = if (delta > 0L) CoinTransactionType.ADMIN_GRANT else CoinTransactionType.ADMIN_DEDUCT
            recordCoinTransaction(
                targetUserId = cleanUid,
                userNickname = sanitizeNickname(nickname),
                type = txType,
                amountDelta = delta,
                balanceAfter = updatedCoins,
                description = cleanReason,
                referenceId = "admin_adjust",
                actorId = actorId
            )
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.ADJUST_COINS,
                targetId = cleanUid,
                details = "${sanitizeNickname(nickname)}: $signPrefix moedas (saldo $updatedCoins) • $cleanReason"
            )
            Result.success(updatedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAdminCoinTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        val path = "coinTransactions"
        emitAll(
            db.collection("coinTransactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(60)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeActiveGifts(userId: String): Flow<List<VirtualGift>> = flow {
        val path = "gifts"
        emitAll(
            db.collection("gifts")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VirtualGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.coinCost }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    emit(emptyList())
                }
        )
    }

    fun observeAdminGifts(userId: String): Flow<List<VirtualGift>> = flow {
        val path = "gifts"
        emitAll(
            db.collection("gifts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VirtualGift::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<VirtualGift> { it.active }.thenBy { it.coinCost })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveGift(
        giftId: String?,
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean,
        actorEmail: String
    ): Result<Unit> {
        val cleanId = giftId?.trim()?.takeIf { it.isNotEmpty() }
        val path = "gifts/${cleanId ?: "new"}"
        return try {
            val actorId = requireUserId()
            val cleanName = name.trim().take(32).let { if (it.length < 2) "Presente VIP" else it }
            val cleanEmoji = emoji.trim().take(16).ifBlank { "🎁" }
            val safeCost = coinCost.coerceIn(1L, 100_000L)
            val safeXp = xpBonus.coerceIn(0L, 10_000L)
            val safeDuration = durationSec.coerceIn(2, 10).toLong()

            if (cleanId == null) {
                val docRef = db.collection("gifts").document()
                val payload = mapOf(
                    "name" to cleanName,
                    "emoji" to cleanEmoji,
                    "coinCost" to safeCost,
                    "xpBonus" to safeXp,
                    "effectType" to effectType.name,
                    "accentHex" to accentHex,
                    "durationSec" to safeDuration,
                    "active" to active,
                    "createdBy" to actorId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                appendAdminLog(
                    actorId = actorId,
                    actorEmail = actorEmail,
                    action = AdminAuditAction.CREATE_GIFT,
                    targetId = docRef.id,
                    details = "Criou presente $cleanEmoji $cleanName ($safeCost moedas • ${effectType.badgeText})"
                )
            } else {
                val updates = mapOf(
                    "name" to cleanName,
                    "emoji" to cleanEmoji,
                    "coinCost" to safeCost,
                    "xpBonus" to safeXp,
                    "effectType" to effectType.name,
                    "accentHex" to accentHex,
                    "durationSec" to safeDuration,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("gifts").document(cleanId).update(updates).await()
                appendAdminLog(
                    actorId = actorId,
                    actorEmail = actorEmail,
                    action = AdminAuditAction.UPDATE_GIFT,
                    targetId = cleanId,
                    details = "Editou presente $cleanEmoji $cleanName ($safeCost moedas • ${effectType.badgeText})"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGiftActive(
        gift: VirtualGift,
        actorEmail: String
    ): Result<Unit> {
        val path = "gifts/${gift.id}"
        return try {
            val actorId = requireUserId()
            val nextActive = !gift.active
            db.collection("gifts").document(gift.id)
                .update(
                    mapOf(
                        "active" to nextActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.UPDATE_GIFT,
                targetId = gift.id,
                details = if (nextActive) "Ativou presente ${gift.emoji} ${gift.name}" else "Pausou presente ${gift.emoji} ${gift.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGift(
        gift: VirtualGift,
        actorEmail: String
    ): Result<Unit> {
        val path = "gifts/${gift.id}"
        return try {
            val actorId = requireUserId()
            db.collection("gifts").document(gift.id).delete().await()
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.DELETE_GIFT,
                targetId = gift.id,
                details = "Removeu presente ${gift.emoji} ${gift.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultGifts(actorEmail: String): Result<Int> {
        val path = "gifts"
        return try {
            val actorId = requireUserId()
            val seeds = defaultVirtualGiftSeeds()
            var count = 0
            for (seed in seeds) {
                val payload = mapOf(
                    "name" to seed.name,
                    "emoji" to seed.emoji,
                    "coinCost" to seed.coinCost,
                    "xpBonus" to seed.xpBonus,
                    "effectType" to seed.effectType,
                    "accentHex" to seed.accentHex,
                    "durationSec" to seed.durationSec,
                    "active" to seed.active,
                    "createdBy" to actorId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("gifts").document(seed.id).set(payload).await()
                count++
            }
            appendAdminLog(
                actorId = actorId,
                actorEmail = actorEmail,
                action = AdminAuditAction.CREATE_GIFT,
                targetId = "catalog_seed",
                details = "Criou $count presentes padrão com efeitos animados"
            )
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomGiftEvents(roomId: String, userId: String): Flow<List<GiftEvent>> = flow {
        val path = "rooms/$roomId/giftEvents"
        emitAll(
            db.collection("rooms").document(roomId)
                .collection("giftEvents")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GiftEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .takeLast(20)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun sendRoomGift(
        roomId: String,
        currentProfile: UserProfile,
        gift: VirtualGift,
        recipientName: String,
        economyConfig: EconomyConfig
    ): Result<GiftEvent> {
        val path = "rooms/$roomId/giftEvents"
        return try {
            val userId = requireUserId()
            val cost = gift.coinCost.coerceIn(1L, 100_000L)
            if (currentProfile.coins < cost) {
                return Result.failure(IllegalStateException("Saldo insuficiente: você precisa de $cost Moedas."))
            }
            val xpGained = computeGiftXpEarned(gift.xpBonus, economyConfig)
            val newCoins = (currentProfile.coins - cost).coerceIn(0L, 10_000_000L)
            val newXp = (currentProfile.xp + xpGained).coerceIn(0L, 10_000_000L)
            val newLevel = (1L + newXp / 300L).coerceIn(1L, 999L)

            db.collection("users").document(userId).update(
                mapOf(
                    "coins" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching {
                db.collection("leaderboard").document(userId).update(
                    mapOf(
                        "xp" to newXp,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val cleanSender = sanitizeNickname(currentProfile.nickname)
            val cleanRecipient = recipientName.trim().ifBlank { "Toda a Sala" }.take(30)
            val cleanGiftId = gift.id.ifBlank { gift.name.lowercase().replace(" ", "_") }.take(128)
            val eventRef = db.collection("rooms").document(roomId).collection("giftEvents").document()
            val payload = mapOf(
                "roomId" to roomId,
                "senderId" to userId,
                "senderName" to cleanSender,
                "recipientName" to cleanRecipient,
                "giftId" to cleanGiftId,
                "giftName" to gift.name.trim().take(32),
                "giftEmoji" to gift.emoji.trim().take(16).ifBlank { "🎁" },
                "coinCost" to cost,
                "xpBonus" to xpGained,
                "effectType" to gift.parsedEffectType.name,
                "accentHex" to gift.accentColorLong,
                "durationSec" to gift.clampedDurationSec.toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            eventRef.set(payload).await()

            recordCoinTransaction(
                targetUserId = userId,
                userNickname = cleanSender,
                type = CoinTransactionType.GIFT_SEND,
                amountDelta = -cost,
                balanceAfter = newCoins,
                description = "Presente ${gift.emoji.trim().ifBlank { "🎁" }} ${gift.name.trim().take(24)} p/ $cleanRecipient",
                referenceId = cleanGiftId,
                actorId = userId
            )

            runCatching {
                sendRoomMessage(
                    roomId = roomId,
                    senderName = cleanSender,
                    text = "Enviou ${gift.emoji} ${gift.name} para $cleanRecipient! (+$xpGained XP)",
                    type = RoomMessageType.REACTION
                )
            }

            Result.success(
                GiftEvent(
                    id = eventRef.id,
                    roomId = roomId,
                    senderId = userId,
                    senderName = cleanSender,
                    recipientName = cleanRecipient,
                    giftId = cleanGiftId,
                    giftName = gift.name,
                    giftEmoji = gift.emoji,
                    coinCost = cost,
                    xpBonus = xpGained,
                    effectType = gift.parsedEffectType.name,
                    accentHex = gift.accentColorLong,
                    durationSec = gift.clampedDurationSec.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAdminLog(
        actorId: String,
        actorEmail: String,
        action: AdminAuditAction,
        targetId: String,
        details: String
    ) {
        val safeEmail = actorEmail.trim().ifBlank { actorId }.take(120)
        val safeDetails = details.trim().ifBlank { action.label }.take(200)
        val logPayload = mapOf(
            "actorId" to actorId,
            "actorEmail" to safeEmail,
            "action" to action.name,
            "targetId" to targetId.ifBlank { "global" }.take(128),
            "details" to safeDetails,
            "createdAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("adminLogs").document().set(logPayload).await()
        }
    }

    private suspend fun recordCoinTransaction(
        targetUserId: String,
        userNickname: String,
        type: CoinTransactionType,
        amountDelta: Long,
        balanceAfter: Long,
        description: String,
        referenceId: String,
        actorId: String
    ) {
        val safeDelta = amountDelta.coerceIn(-1_000_000L, 1_000_000L)
        if (safeDelta == 0L) return
        val payload = mapOf(
            "userId" to targetUserId.trim().take(128),
            "userNickname" to sanitizeNickname(userNickname),
            "type" to type.name,
            "amountDelta" to safeDelta,
            "balanceAfter" to balanceAfter.coerceIn(0L, 10_000_000L),
            "description" to description.trim().ifBlank { type.label }.take(160),
            "referenceId" to referenceId.trim().take(128),
            "actorId" to actorId.trim().take(128),
            "createdAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("coinTransactions").document().set(payload).await()
        }
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private fun sanitizeNickname(raw: String): String {
        val trimmed = raw.trim().take(24)
        return if (trimmed.length >= 2) trimmed else "Player${Random.nextInt(100, 999)}"
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("PV")
            repeat(4) { append(chars[Random.nextInt(chars.length)]) }
        }
    }
}
