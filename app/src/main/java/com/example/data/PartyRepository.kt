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

    suspend fun ensureUserProfile(defaultNickname: String): Result<UserProfile> {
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
                "coins" to 300L,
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

            val created = UserProfile(
                id = userId,
                userId = userId,
                nickname = cleanName,
                bio = "Pronto pra jogar no PartyVerse!",
                coins = 300L,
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

    suspend fun recordMatchResult(
        currentProfile: UserProfile,
        gameType: GameType,
        score: Int,
        won: Boolean,
        summary: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/matchHistory"
        return try {
            val userId = requireUserId()
            val validGameType = if (gameType == GameType.LOUNGE) GameType.DRAW_GUESS else gameType
            val xpEarned = (if (won) 120L else 55L) + (score / 10L).coerceIn(0L, 200L)
            val coinsEarned = (if (won) 60L else 25L) + (score / 25L).coerceIn(0L, 120L)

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

    suspend fun openPartyChest(currentProfile: UserProfile): Result<PartyChestReward> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        val chestCost = 100L
        if (currentProfile.coins < chestCost) {
            return Result.failure(IllegalStateException("Você precisa de 100 Moedas para abrir o Baú Neon."))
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
                "seatUids" to listOf(userId, "", "", "", "", "", "", ""),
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
                    seatUids = listOf(userId, "", "", "", "", "", "", ""),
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

    /**
     * Atomically reserves or releases one of the eight voice-stage seats.
     * A user can hold only one seat, and two users cannot claim the same seat.
     */
    suspend fun updateRoomSeat(roomId: String, seatIndex: Int?): Result<Unit> {
        val path = "rooms/$roomId"
        return try {
            val userId = requireUserId()
            require(seatIndex == null || seatIndex in 0..7) { "Assento inválido." }
            val roomRef = db.collection("rooms").document(roomId)

            db.runTransaction { transaction ->
                val snapshot = transaction.get(roomRef)
                check(snapshot.exists()) { "Esta sala não existe mais." }

                val members = (snapshot.get("memberUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                check(userId in members) { "Entre na sala antes de ocupar um assento." }

                val seats = ((snapshot.get("seatUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?.take(8)
                    ?: emptyList()).toMutableList()
                while (seats.size < 8) seats.add("")

                val previousSeat = seats.indexOf(userId)
                if (previousSeat >= 0) seats[previousSeat] = ""

                if (seatIndex != null) {
                    val occupant = seats[seatIndex]
                    check(occupant.isBlank() || occupant == userId) {
                        "Este assento acabou de ser ocupado por outra pessoa."
                    }
                    seats[seatIndex] = userId
                }

                transaction.update(
                    roomRef,
                    mapOf(
                        "seatUids" to seats,
                        "activeSeats" to seats.count { it.isNotBlank() }.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                Unit
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
