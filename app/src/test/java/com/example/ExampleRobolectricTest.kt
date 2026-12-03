package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameType
import com.example.data.MatchRecord
import com.example.data.PartyGameContent
import com.example.data.UserProfile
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
        assertTrue(PartyGameContent.drawPrompts.count { it.botStrokes.isNotEmpty() } >= 6)
        assertTrue(PartyGameContent.spyPairs.all { it.citizenWord != it.spyWord && it.citizenClues.isNotEmpty() && it.spyClues.isNotEmpty() })
        assertTrue(PartyGameContent.quizQuestions.all { it.options.size == 4 && it.correctIndex in 0..3 })
        assertTrue(PartyGameContent.micGrabChallenges.all { it.options.size == 3 && it.correctIndex in 0..2 && it.melodyHz.isNotEmpty() })
        assertTrue(PartyGameContent.botChatReplies.isNotEmpty())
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
}


