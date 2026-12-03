package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.partySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "partyverse_settings"
)

data class PartySettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val muteMicOnRoomJoin: Boolean = false,
    val stage3dAutoRotate: Boolean = true,
    val defaultStageLighting: StageLightingTheme = StageLightingTheme.NEON_CYBER,
    val defaultPedestalStyle: Int = 0,
    val publicLeaderboardVisible: Boolean = true,
    val roomAlertsEnabled: Boolean = true
)

class PartyPreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MUTE_MIC_ON_JOIN = booleanPreferencesKey("mute_mic_on_join")
        val STAGE_3D_AUTO_ROTATE = booleanPreferencesKey("stage_3d_auto_rotate")
        val DEFAULT_STAGE_LIGHTING = stringPreferencesKey("default_stage_lighting")
        val DEFAULT_PEDESTAL_STYLE = intPreferencesKey("default_pedestal_style")
        val PUBLIC_LEADERBOARD = booleanPreferencesKey("public_leaderboard")
        val ROOM_ALERTS = booleanPreferencesKey("room_alerts")
    }

    val settings: Flow<PartySettings> = context.applicationContext.partySettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            PartySettings(
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                muteMicOnRoomJoin = prefs[Keys.MUTE_MIC_ON_JOIN] ?: false,
                stage3dAutoRotate = prefs[Keys.STAGE_3D_AUTO_ROTATE] ?: true,
                defaultStageLighting = StageLightingTheme.fromRaw(prefs[Keys.DEFAULT_STAGE_LIGHTING]),
                defaultPedestalStyle = (prefs[Keys.DEFAULT_PEDESTAL_STYLE] ?: 0).coerceIn(0, 3),
                publicLeaderboardVisible = prefs[Keys.PUBLIC_LEADERBOARD] ?: true,
                roomAlertsEnabled = prefs[Keys.ROOM_ALERTS] ?: true
            )
        }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setMuteMicOnRoomJoin(muted: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.MUTE_MIC_ON_JOIN] = muted }
    }

    suspend fun setStage3dAutoRotate(autoRotate: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.STAGE_3D_AUTO_ROTATE] = autoRotate }
    }

    suspend fun setDefaultStageLighting(theme: StageLightingTheme) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.DEFAULT_STAGE_LIGHTING] = theme.name }
    }

    suspend fun setDefaultPedestalStyle(style: Int) {
        context.applicationContext.partySettingsDataStore.edit {
            it[Keys.DEFAULT_PEDESTAL_STYLE] = style.coerceIn(0, 3)
        }
    }

    suspend fun setPublicLeaderboardVisible(visible: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.PUBLIC_LEADERBOARD] = visible }
    }

    suspend fun setRoomAlertsEnabled(enabled: Boolean) {
        context.applicationContext.partySettingsDataStore.edit { it[Keys.ROOM_ALERTS] = enabled }
    }

    suspend fun resetDefaults() {
        context.applicationContext.partySettingsDataStore.edit { it.clear() }
    }
}
