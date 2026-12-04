package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameType
import com.example.data.MatchRecord
import com.example.data.PartyGameContent
import com.example.data.UserProfile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PartyVerse", appName)
    }

    @Test
    fun `party game content pools are valid and non-empty`() {
        assertTrue(PartyGameContent.drawPrompts.size >= 10)
        assertTrue(PartyGameContent.drawPrompts.count { it.sketchStrokes.isNotEmpty() } >= 6)
        assertTrue(PartyGameContent.spyPairs.all { it.citizenWord != it.spyWord && it.citizenClues.isNotEmpty() && it.spyClues.isNotEmpty() })
        assertTrue(PartyGameContent.quizQuestions.all { it.options.size == 4 && it.correctIndex in 0..3 })
        assertTrue(PartyGameContent.micGrabChallenges.all { it.options.size == 3 && it.correctIndex in 0..2 && it.melodyHz.isNotEmpty() })
        assertEquals(GameType.MIC_GRAB, GameType.fromRaw("MIC_GRAB"))
    }

    @Test
    fun `achievements unlock accurately from profile stats and match history`() {
        val starter = UserProfile(gamesPlayed = 0L, streak = 0L, level = 1L)
        val initialBadges = PartyGameContent.computeAchievements(starter, emptyList())
        assertEquals(6, initialBadges.size)
        assertTrue(initialBadges.none { it.unlocked })

        val veteran = UserProfile(gamesPlayed = 5L, streak = 3L, level = 3L)
        val history = listOf(
            MatchRecord(gameType = GameType.DRAW_GUESS.name, won = true),
            MatchRecord(gameType = GameType.MIC_GRAB.name, won = true),
            MatchRecord(gameType = GameType.WHO_SPY.name, won = false)
        )
        val unlockedBadges = PartyGameContent.computeAchievements(veteran, history)
        assertTrue(unlockedBadges.first { it.id == "first_party" }.unlocked)
        assertTrue(unlockedBadges.first { it.id == "win_streak" }.unlocked)
        assertTrue(unlockedBadges.first { it.id == "neon_artist" }.unlocked)
        assertTrue(unlockedBadges.first { it.id == "stage_star" }.unlocked)
        assertTrue(unlockedBadges.first { it.id == "party_legend" }.unlocked)
        assertFalse(unlockedBadges.first { it.id == "master_detective" }.unlocked)
    }

    @Test
    fun `live voice feature uses gemini-3_8-live with valid personas and voices`() {
        assertEquals("gemini-3.8-live", com.example.viewmodel.LiveVoiceViewModel.LIVE_MODEL_ID)
        assertTrue(com.example.viewmodel.LiveVoicePersona.entries.size >= 4)
        assertTrue(com.example.viewmodel.LiveVoicePersona.entries.all { it.instruction.isNotBlank() })
        assertTrue(com.example.viewmodel.LiveVoiceOption.entries.any { it.voiceName == "Aoede" })
    }

    @Test
    fun `stage 3d math transforms and projects 3d coordinates accurately`() {
        val frontPoint = com.example.ui.components.Stage3DMath.Vec3(0f, 0f, -1f)
        val rotated90 = com.example.ui.components.Stage3DMath.transformPoint(
            frontPoint,
            yawRad = com.example.ui.components.Stage3DMath.degToRad(90f),
            pitchRad = 0f
        )
        assertEquals(-1f, rotated90.x, 0.01f)
        assertEquals(0f, rotated90.z, 0.01f)

        val nearProj = com.example.ui.components.Stage3DMath.project(
            com.example.ui.components.Stage3DMath.Vec3(0.5f, 0f, -1f),
            width = 1000f,
            height = 1000f,
            zoom = 1f
        )
        val farProj = com.example.ui.components.Stage3DMath.project(
            com.example.ui.components.Stage3DMath.Vec3(0.5f, 0f, 1f),
            width = 1000f,
            height = 1000f,
            zoom = 1f
        )
        assertTrue("Closer 3D point should project larger scale & further right", nearProj.scale > farProj.scale)
        assertTrue(nearProj.x > farProj.x)
    }

    @Test
    fun `stage preset and community stage enums and avatar mapping work safely`() {
        assertEquals(
            com.example.data.StageSceneMode.ARENA_3D,
            com.example.data.StageSceneMode.fromRaw("ARENA_3D")
        )
        assertEquals(
            com.example.data.StageLightingTheme.GOLD_VIP,
            com.example.data.StageLightingTheme.fromRaw("GOLD_VIP")
        )
        val preset = com.example.data.StagePreset(
            name = "Look VIP",
            avatarHair = 4L,
            avatarAccessory = 3L
        )
        val avatar = preset.toAvatarConfig()
        assertEquals(4, avatar.hair)
        assertEquals(3, avatar.accessory)

        val stage = com.example.data.CommunityStage(
            title = "Arena Neon",
            cheersCount = 12L,
            publicShowcase = true
        )
        assertEquals(12L, stage.cheersCount)
        assertTrue(stage.publicShowcase)
    }

    @Test
    fun `active rooms listing helpers calculate capacity and filter accurately`() {
        val openDrawRoom = com.example.data.PartyRoom(
            id = "r1",
            title = "Galera do Desenho",
            hostName = "Lina",
            roomCode = "PV1122",
            gameType = GameType.DRAW_GUESS.name,
            memberUids = listOf("u1", "u2", "u3"),
            maxPlayers = 8L
        )
        val fullSpyRoom = com.example.data.PartyRoom(
            id = "r2",
            title = "Espião Secreto VIP",
            hostName = "Caio",
            roomCode = "PV9988",
            gameType = GameType.WHO_SPY.name,
            memberUids = listOf("u4", "u5", "u6", "u7"),
            maxPlayers = 4L
        )
        assertEquals(3, openDrawRoom.currentPlayerCount)
        assertEquals(5, openDrawRoom.spotsRemaining)
        assertFalse(openDrawRoom.isFull)

        assertEquals(4, fullSpyRoom.currentPlayerCount)
        assertEquals(0, fullSpyRoom.spotsRemaining)
        assertTrue(fullSpyRoom.isFull)

        val rooms = listOf(openDrawRoom, fullSpyRoom)
        assertEquals(listOf(openDrawRoom), com.example.data.filterActiveRooms(rooms, "", GameType.DRAW_GUESS, false))
        assertEquals(listOf(openDrawRoom), com.example.data.filterActiveRooms(rooms, "", null, true))
        assertEquals(listOf(fullSpyRoom), com.example.data.filterActiveRooms(rooms, "PV9988", null, false))
        assertEquals(listOf(openDrawRoom), com.example.data.filterActiveRooms(rooms, "desenho", null, false))
    }

    @Test
    fun `party preferences repository persists and resets user settings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.PartyPreferencesRepository(context)
        repo.resetDefaults()

        val initial = repo.settings.first()
        assertEquals(com.example.data.PartySettings(), initial)

        repo.setSoundEnabled(false)
        repo.setHapticsEnabled(false)
        repo.setRoomAlertsEnabled(false)
        repo.setMuteMicOnRoomJoin(true)
        repo.setDefaultStageLighting(com.example.data.StageLightingTheme.GOLD_VIP)
        repo.setDefaultPedestalStyle(2)
        repo.setPublicLeaderboardVisible(false)

        val updated = repo.settings.first()
        assertFalse(updated.soundEnabled)
        assertFalse(updated.hapticsEnabled)
        assertFalse(updated.roomAlertsEnabled)
        assertTrue(updated.muteMicOnRoomJoin)
        assertEquals(com.example.data.StageLightingTheme.GOLD_VIP, updated.defaultStageLighting)
        assertEquals(2, updated.defaultPedestalStyle)
        assertFalse(updated.publicLeaderboardVisible)

        repo.resetDefaults()
        val reset = repo.settings.first()
        assertEquals(com.example.data.PartySettings(), reset)
    }

    @Test
    fun `pickBestQuickMatchRoom selects populated open room matching game type`() {
        val fullRoom = com.example.data.PartyRoom(
            id = "full",
            gameType = GameType.WHO_SPY.name,
            memberUids = listOf("a", "b", "c", "d"),
            maxPlayers = 4L,
            openLobby = true
        )
        val soloDraw = com.example.data.PartyRoom(
            id = "solo_draw",
            gameType = GameType.DRAW_GUESS.name,
            memberUids = listOf("u2"),
            maxPlayers = 8L,
            openLobby = true
        )
        val crowdedDraw = com.example.data.PartyRoom(
            id = "crowded_draw",
            gameType = GameType.DRAW_GUESS.name,
            memberUids = listOf("u3", "u4", "u5"),
            maxPlayers = 8L,
            openLobby = true
        )
        val rooms = listOf(fullRoom, soloDraw, crowdedDraw)

        val pickedDraw = com.example.data.pickBestQuickMatchRoom(rooms, GameType.DRAW_GUESS, "me")
        assertEquals("crowded_draw", pickedDraw?.id)

        val pickedSpy = com.example.data.pickBestQuickMatchRoom(rooms, GameType.WHO_SPY, "me")
        assertEquals(null, pickedSpy)
    }

    @Test
    fun `admin panel models and verified primary admin check enforce safe bounds`() {
        assertTrue(com.example.data.isPrimaryAdminEmail("wesleiwilliamemprego@gmail.com", true))
        assertTrue(com.example.data.isPrimaryAdminEmail("  wesleiwilliamemprego@gmail.com ", true))
        assertFalse(com.example.data.isPrimaryAdminEmail("wesleiwilliamemprego@gmail.com", false))
        assertFalse(com.example.data.isPrimaryAdminEmail("random@example.com", true))
        assertFalse(com.example.data.isPrimaryAdminEmail(null, true))

        val highMultConfig = com.example.data.PlatformConfig(
            xpMultiplier = 99L,
            featuredGameType = GameType.MIC_GRAB.name,
            roomsCreationEnabled = false
        )
        assertEquals(2, highMultConfig.effectiveXpMultiplier)
        assertEquals(GameType.MIC_GRAB, highMultConfig.parsedFeaturedGame)
        assertFalse(highMultConfig.roomsCreationEnabled)

        val lowMultConfig = com.example.data.PlatformConfig(xpMultiplier = 0L)
        assertEquals(1, lowMultConfig.effectiveXpMultiplier)

        val log = com.example.data.AdminAuditLog(action = "BLOCK_USER", targetId = "u2")
        assertEquals(com.example.data.AdminAuditAction.BLOCK_USER, log.parsedAction)
        assertEquals(
            com.example.data.AdminAuditAction.UPDATE_CONFIG,
            com.example.data.AdminAuditAction.fromRaw("UNKNOWN_ACTION")
        )
    }

    @Test
    fun `admin user management table merges profiles, leaderboard, blocks and filters accurately`() {
        val alice = UserProfile(id = "u1", userId = "u1", nickname = "AliceNeon", level = 5L, xp = 1200L)
        val bob = UserProfile(id = "u2", userId = "u2", nickname = "BobSpam", level = 2L, xp = 320L)
        val bobBlock = com.example.data.BlockedUser(userId = "u2", nickname = "BobSpam", reason = "Spam")
        val aliceLb = com.example.data.LeaderboardEntry(userId = "u1", nickname = "AliceNeon", publicProfile = true)

        val rows = com.example.data.buildAdminUserRows(
            users = listOf(alice, bob),
            leaderboard = listOf(aliceLb),
            blockedUsers = listOf(bobBlock),
            admins = emptyList()
        )
        assertEquals(2, rows.size)
        // Blocked users surface first for immediate admin visibility
        assertEquals("u2", rows.first().userId)
        assertTrue(rows.first().isBlocked)
        assertEquals("Spam", rows.first().blocked?.reason)

        val activeOnly = com.example.data.filterAdminUserRows(rows, "", statusFilter = 1)
        assertEquals(listOf("u1"), activeOnly.map { it.userId })

        val blockedOnly = com.example.data.filterAdminUserRows(rows, "", statusFilter = 2)
        assertEquals(listOf("u2"), blockedOnly.map { it.userId })

        val byQuery = com.example.data.filterAdminUserRows(rows, "alice", statusFilter = 0)
        assertEquals(listOf("u1"), byQuery.map { it.userId })
    }

    @Test
    fun `coin economy formulas, clamping, and virtual gift effect seeds behave deterministically`() {
        val economy = com.example.data.EconomyConfig(
            starterCoins = 450L,
            winCoinsReward = 80L,
            participationCoinsReward = 30L,
            chestCostCoins = 120L,
            coinsMultiplier = 2L,
            giftXpBonusPct = 50L
        )
        assertEquals(450L, economy.effectiveStarterCoins)
        assertEquals(120L, economy.effectiveChestCostCoins)
        assertEquals(2, economy.effectiveCoinsMultiplier)

        // Win: (80 + 100/25=4) * 2 = 168 coins
        assertEquals(168L, com.example.data.computeMatchCoinsEarned(won = true, score = 100, economyConfig = economy))
        // Loss: (30 + 50/25=2) * 2 = 64 coins
        assertEquals(64L, com.example.data.computeMatchCoinsEarned(won = false, score = 50, economyConfig = economy))

        // Gift XP bonus: 100 base + 50% = 150 XP
        assertEquals(150L, com.example.data.computeGiftXpEarned(100L, economy))

        // Coin adjustment clamping [0, 10_000_000]
        assertEquals(0L, com.example.data.computeAdjustedCoins(50L, -500L))
        assertEquals(850L, com.example.data.computeAdjustedCoins(350L, 500L))

        val seeds = com.example.data.defaultVirtualGiftSeeds()
        assertEquals(5, seeds.size)
        assertEquals(
            com.example.data.GiftEffectType.entries.toSet(),
            seeds.map { it.parsedEffectType }.toSet()
        )
        assertEquals(
            com.example.data.GiftEffectType.SPARKLE_BURST,
            com.example.data.GiftEffectType.fromRaw("NON_EXISTENT")
        )
    }

    @Test
    fun `coin transaction model parses credit and debit types safely`() {
        val rewardTx = com.example.data.CoinTransaction(
            id = "tx1",
            userId = "u1",
            userNickname = "AliceNeon",
            type = com.example.data.CoinTransactionType.MATCH_REWARD.name,
            amountDelta = 80L,
            balanceAfter = 380L,
            description = "Vitória no Duelo Relâmpago"
        )
        assertEquals(com.example.data.CoinTransactionType.MATCH_REWARD, rewardTx.parsedType)
        assertTrue(rewardTx.parsedType.isCredit)

        val giftTx = com.example.data.CoinTransaction(
            id = "tx2",
            userId = "u1",
            type = com.example.data.CoinTransactionType.GIFT_SEND.name,
            amountDelta = -120L,
            balanceAfter = 260L
        )
        assertEquals(com.example.data.CoinTransactionType.GIFT_SEND, giftTx.parsedType)
        assertFalse(giftTx.parsedType.isCredit)

        val fallbackTx = com.example.data.CoinTransaction(type = "UNKNOWN_TYPE")
        assertEquals(com.example.data.CoinTransactionType.MATCH_REWARD, fallbackTx.parsedType)
    }

    @Test
    fun `admin dashboard metrics compute live Firestore totals and sync states accurately`() {
        val loadingMetrics = com.example.data.computeAdminDashboardMetrics(
            usersState = com.example.data.UiState.Loading,
            userRows = emptyList(),
            roomsState = com.example.data.UiState.Loading
        )
        assertTrue(loadingMetrics.isSyncing)
        assertFalse(loadingMetrics.hasError)
        assertEquals(0, loadingMetrics.totalUsers)
        assertEquals(0, loadingMetrics.activeRooms)

        val errorMetrics = com.example.data.computeAdminDashboardMetrics(
            usersState = com.example.data.UiState.Error("Permissão negada"),
            userRows = emptyList(),
            roomsState = com.example.data.UiState.Error("Rede indisponível")
        )
        assertTrue(errorMetrics.hasError)
        assertEquals("Permissão negada", errorMetrics.usersError)
        assertEquals("Rede indisponível", errorMetrics.roomsError)

        val u1 = UserProfile(id = "u1", userId = "u1", nickname = "Ana")
        val u2 = UserProfile(id = "u2", userId = "u2", nickname = "Bruno")
        val u3 = UserProfile(id = "u3", userId = "u3", nickname = "Carla")
        val rows = com.example.data.buildAdminUserRows(
            users = listOf(u1, u2, u3),
            leaderboard = emptyList(),
            blockedUsers = listOf(com.example.data.BlockedUser(userId = "u2", nickname = "Bruno")),
            admins = emptyList()
        )
        val openRoom = com.example.data.PartyRoom(
            id = "r1",
            openLobby = true,
            status = com.example.data.RoomStatus.OPEN.name,
            memberUids = listOf("u1", "u3"),
            maxPlayers = 6L
        )
        val fullActiveRoom = com.example.data.PartyRoom(
            id = "r2",
            openLobby = true,
            status = com.example.data.RoomStatus.PLAYING.name,
            memberUids = listOf("u4", "u5", "u6", "u7"),
            maxPlayers = 4L
        )
        val finishedRoom = com.example.data.PartyRoom(
            id = "r3",
            openLobby = false,
            status = com.example.data.RoomStatus.FINISHED.name,
            memberUids = listOf("u8"),
            maxPlayers = 4L
        )

        val liveMetrics = com.example.data.computeAdminDashboardMetrics(
            usersState = com.example.data.UiState.Success(listOf(u1, u2, u3)),
            userRows = rows,
            roomsState = com.example.data.UiState.Success(listOf(openRoom, fullActiveRoom, finishedRoom))
        )
        assertFalse(liveMetrics.isSyncing)
        assertFalse(liveMetrics.hasError)
        assertEquals(3, liveMetrics.totalUsers)
        assertEquals(2, liveMetrics.activeUsers)
        assertEquals(1, liveMetrics.blockedUsers)
        assertEquals(2, liveMetrics.activeRooms)
        assertEquals(3, liveMetrics.totalRoomsInFirestore)
        assertEquals(6, liveMetrics.onlinePlayersInRooms)
        assertEquals(1, liveMetrics.roomsWithAvailableSpots)
    }

    @Test
    fun `gift catalog filter filters by status, effect type, and search query accurately`() {
        val star = com.example.data.VirtualGift(
            id = "g1",
            name = "Estrela Neon",
            emoji = "🌟",
            coinCost = 30L,
            effectType = com.example.data.GiftEffectType.SPARKLE_BURST.name,
            active = true
        )
        val rocket = com.example.data.VirtualGift(
            id = "g2",
            name = "Foguete Ciber",
            emoji = "🚀",
            coinCost = 120L,
            effectType = com.example.data.GiftEffectType.ROCKET_LAUNCH.name,
            active = false
        )
        val crown = com.example.data.VirtualGift(
            id = "g3",
            name = "Coroa VIP",
            emoji = "👑",
            coinCost = 500L,
            effectType = com.example.data.GiftEffectType.CROWN_HALO.name,
            active = true
        )
        val catalog = listOf(star, rocket, crown)

        assertEquals(catalog, com.example.data.filterVirtualGifts(catalog, "", statusFilter = 0))
        assertEquals(listOf(star, crown), com.example.data.filterVirtualGifts(catalog, "", statusFilter = 1))
        assertEquals(listOf(rocket), com.example.data.filterVirtualGifts(catalog, "", statusFilter = 2))
        assertEquals(
            listOf(crown),
            com.example.data.filterVirtualGifts(
                catalog,
                query = "coroa",
                statusFilter = 1,
                effectFilter = com.example.data.GiftEffectType.CROWN_HALO
            )
        )
        assertEquals(listOf(rocket), com.example.data.filterVirtualGifts(catalog, query = "g2", statusFilter = 0))
    }

    @Test
    fun `unified activity logs merge coin transactions and critical moderator actions accurately`() {
        val blockLog = com.example.data.AdminAuditLog(
            id = "log_block",
            actorId = "admin1",
            actorEmail = "wesleiwilliamemprego@gmail.com",
            action = com.example.data.AdminAuditAction.BLOCK_USER.name,
            targetId = "u_spam",
            details = "Bloqueou BobSpam: Spam no chat",
            createdAt = com.google.firebase.Timestamp(2000L, 0)
        )
        val configLog = com.example.data.AdminAuditLog(
            id = "log_cfg",
            actorId = "admin1",
            actorEmail = "wesleiwilliamemprego@gmail.com",
            action = com.example.data.AdminAuditAction.UPDATE_CONFIG.name,
            targetId = "global",
            details = "Ativou 2x XP",
            createdAt = com.google.firebase.Timestamp(1000L, 0)
        )
        val deductTx = com.example.data.CoinTransaction(
            id = "tx_deduct",
            userId = "u_spam",
            userNickname = "BobSpam",
            type = com.example.data.CoinTransactionType.ADMIN_DEDUCT.name,
            amountDelta = -150L,
            balanceAfter = 100L,
            description = "Estorno de moedas pela moderação",
            actorId = "admin1",
            createdAt = com.google.firebase.Timestamp(3000L, 0)
        )
        val winTx = com.example.data.CoinTransaction(
            id = "tx_win",
            userId = "u_alice",
            userNickname = "AliceNeon",
            type = com.example.data.CoinTransactionType.MATCH_REWARD.name,
            amountDelta = 80L,
            balanceAfter = 330L,
            description = "Vitória em Pegue o Mic",
            createdAt = com.google.firebase.Timestamp(1500L, 0)
        )

        val unified = com.example.data.buildUnifiedActivityLogs(
            adminLogs = listOf(configLog, blockLog),
            coinTransactions = listOf(winTx, deductTx)
        )
        assertEquals(4, unified.size)
        // Sorted chronologically descending: 3000 -> 2000 -> 1500 -> 1000
        assertEquals(listOf("coin_tx_deduct", "audit_log_block", "coin_tx_win", "audit_log_cfg"), unified.map { it.id })

        val onlyModeration = com.example.data.filterUnifiedActivityLogs(
            items = unified,
            query = "",
            categoryFilter = com.example.data.ActivityLogCategory.MODERATOR_CRITICAL
        )
        assertEquals(listOf("audit_log_block"), onlyModeration.map { it.id })

        val onlyCoins = com.example.data.filterUnifiedActivityLogs(
            items = unified,
            query = "",
            categoryFilter = com.example.data.ActivityLogCategory.COIN_TRANSACTION
        )
        assertEquals(listOf("coin_tx_deduct", "coin_tx_win"), onlyCoins.map { it.id })

        val onlyCritical = com.example.data.filterUnifiedActivityLogs(
            items = unified,
            query = "",
            onlyCritical = true
        )
        assertEquals(listOf("coin_tx_deduct", "audit_log_block"), onlyCritical.map { it.id })

        val byQuery = com.example.data.filterUnifiedActivityLogs(
            items = unified,
            query = "alice"
        )
        assertEquals(listOf("coin_tx_win"), byQuery.map { it.id })
    }

    @Test
    fun `rbac UserRole hierarchy enforces access bounds and resolves user table roles`() {
        val userRole = com.example.data.UserRole.fromRaw("UNKNOWN")
        val modRole = com.example.data.UserRole.fromRaw("MODERATOR")
        val adminRole = com.example.data.UserRole.fromRaw("ADMIN")
        val superRole = com.example.data.UserRole.fromRaw("SUPER_ADMIN")

        assertEquals(com.example.data.UserRole.USER, userRole)
        assertEquals(com.example.data.UserRole.MODERATOR, modRole)
        assertEquals(com.example.data.UserRole.ADMIN, adminRole)
        assertEquals(com.example.data.UserRole.SUPER_ADMIN, superRole)

        assertFalse(userRole.canAccessAdminPanel)
        assertTrue(modRole.canAccessAdminPanel)
        assertTrue(modRole.canModerateContent)
        assertTrue(modRole.canViewActivityLogs)
        assertFalse(modRole.canManageEconomyAndGifts)
        assertFalse(modRole.canManageGlobalConfig)
        assertFalse(modRole.canManageRoles)

        assertTrue(adminRole.canManageEconomyAndGifts)
        assertTrue(adminRole.canManageGlobalConfig)
        assertFalse(adminRole.canManageRoles)

        assertTrue(superRole.canManageRoles)

        // Target moderation checks prevent lower ranks from moderating equal/higher ranks
        assertTrue(modRole.canModerateTarget(com.example.data.UserRole.USER))
        assertFalse(modRole.canModerateTarget(com.example.data.UserRole.MODERATOR))
        assertFalse(modRole.canModerateTarget(com.example.data.UserRole.ADMIN))

        assertTrue(adminRole.canModerateTarget(com.example.data.UserRole.MODERATOR))
        assertFalse(adminRole.canModerateTarget(com.example.data.UserRole.ADMIN))
        assertFalse(adminRole.canModerateTarget(com.example.data.UserRole.SUPER_ADMIN))

        assertTrue(superRole.canModerateTarget(com.example.data.UserRole.ADMIN))
        assertTrue(superRole.canModerateTarget(com.example.data.UserRole.SUPER_ADMIN))

        // Role resolution across UserProfile, AdminMember, and active current user
        val player = UserProfile(id = "u_player", userId = "u_player", nickname = "Jogador1", role = "USER")
        val modProfile = UserProfile(id = "u_mod", userId = "u_mod", nickname = "ModLina", role = "USER")
        val adminProfile = UserProfile(id = "u_adm", userId = "u_adm", nickname = "AdminCaio", role = "ADMIN")
        val ownerProfile = UserProfile(id = "u_owner", userId = "u_owner", nickname = "Dono", role = "USER")

        val rows = com.example.data.buildAdminUserRows(
            users = listOf(player, modProfile, adminProfile, ownerProfile),
            leaderboard = emptyList(),
            blockedUsers = emptyList(),
            admins = listOf(
                com.example.data.AdminMember(userId = "u_mod", email = "mod@party.app", role = "MODERATOR"),
                com.example.data.AdminMember(userId = "u_adm", email = "adm@party.app", role = "ADMIN")
            ),
            currentUserId = "u_owner",
            currentUserRole = com.example.data.UserRole.SUPER_ADMIN
        ).associateBy { it.userId }

        assertEquals(com.example.data.UserRole.USER, rows["u_player"]?.role)
        assertEquals(com.example.data.UserRole.MODERATOR, rows["u_mod"]?.role)
        assertEquals(com.example.data.UserRole.ADMIN, rows["u_adm"]?.role)
        assertEquals(com.example.data.UserRole.SUPER_ADMIN, rows["u_owner"]?.role)
    }
}




