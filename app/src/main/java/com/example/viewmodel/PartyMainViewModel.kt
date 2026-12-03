package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarConfig
import com.example.data.BlockedUser
import com.example.data.CommunityStage
import com.example.data.EconomyConfig
import com.example.data.GameType
import com.example.data.LeaderboardEntry
import com.example.data.MatchRecord
import com.example.data.PartyPreferencesRepository
import com.example.data.PartyRepository
import com.example.data.PartyRoom
import com.example.data.PartySettings
import com.example.data.PlatformConfig
import com.example.data.StageLightingTheme
import com.example.data.StagePreset
import com.example.data.StageSceneMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VirtualGift
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PartyMainViewModel(
    private val repository: PartyRepository,
    private val preferences: PartyPreferencesRepository,
    val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val settings: StateFlow<PartySettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, PartySettings())

    val platformConfig: StateFlow<PlatformConfig> = repository.observePlatformConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val economyConfig: StateFlow<EconomyConfig> = repository.observeEconomyConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EconomyConfig())

    val activeGifts: StateFlow<List<VirtualGift>> = repository.observeActiveGifts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currentUserBlocked: StateFlow<BlockedUser?> = repository.observeCurrentUserBlocked(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar perfil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val roomsRetryTrigger = MutableStateFlow(0)

    val openRooms: StateFlow<UiState<List<PartyRoom>>> = roomsRetryTrigger
        .flatMapLatest {
            repository.observeOpenRooms(currentUserId)
                .map<List<PartyRoom>, UiState<List<PartyRoom>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing rooms", root)
                    emit(UiState.Error(root.message ?: "Erro ao carregar salas"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun retryRooms() {
        roomsRetryTrigger.value++
    }

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard(currentUserId)
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing leaderboard", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar ranking"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchHistory: StateFlow<UiState<List<MatchRecord>>> = repository.observeMatchHistory(currentUserId)
        .map<List<MatchRecord>, UiState<List<MatchRecord>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing match history", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar histórico"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val stagePresets: StateFlow<UiState<List<StagePreset>>> = repository.observeStagePresets(currentUserId)
        .map<List<StagePreset>, UiState<List<StagePreset>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing stage presets", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar presets 3D"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val communityStages: StateFlow<UiState<List<CommunityStage>>> = repository.observeCommunityStages(currentUserId)
        .map<List<CommunityStage>, UiState<List<CommunityStage>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing community stages", root)
            emit(UiState.Error(root.message ?: "Erro ao carregar galeria 3D"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(defaultDisplayName)
            result.onFailure {
                _toastMessage.value = "Não foi possível sincronizar seu perfil agora."
            }
        }
    }

    fun currentProfileOrDefault(): UserProfile {
        val state = userProfile.value
        return (state as? UiState.Success)?.data ?: UserProfile(
            id = currentUserId,
            userId = currentUserId,
            nickname = "Player"
        )
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    private val _lastChestBanner = MutableStateFlow<String?>(null)
    val lastChestBanner: StateFlow<String?> = _lastChestBanner.asStateFlow()

    fun saveProfile(nickname: String, bio: String, avatar: AvatarConfig) {
        viewModelScope.launch {
            val result = repository.updateProfileAndAvatar(nickname, bio, avatar)
            _toastMessage.value = if (result.isSuccess) {
                "Avatar e perfil salvos na nuvem!"
            } else {
                "Erro ao salvar perfil. Tente novamente."
            }
        }
    }

    fun openPartyChest() {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val chestCost = economyConfig.value.effectiveChestCostCoins
            val result = repository.openPartyChest(profile, chestCost)
            result.onSuccess { reward ->
                val banner = "Baú Neon aberto! +${reward.xpGained} XP e novo visual surpresa (Nível ${reward.newLevel})!"
                _lastChestBanner.value = banner
                if (settings.value.roomAlertsEnabled) {
                    _toastMessage.value = "+${reward.xpGained} XP & novo estilo!"
                }
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Não foi possível abrir o Baú Neon."
            }
        }
    }

    fun clearChestBanner() {
        _lastChestBanner.value = null
    }

    fun recordMatch(gameType: GameType, score: Int, won: Boolean, summary: String) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val multiplier = platformConfig.value.effectiveXpMultiplier
            val currentEconomy = economyConfig.value
            val result = repository.recordMatchResult(
                currentProfile = profile,
                gameType = gameType,
                score = score,
                won = won,
                summary = summary,
                xpMultiplier = multiplier,
                economyConfig = currentEconomy
            )
            result.onSuccess {
                if (settings.value.roomAlertsEnabled) {
                    val xpMultTag = if (multiplier > 1) " (${multiplier}x XP!)" else ""
                    val coinMultTag = if (currentEconomy.effectiveCoinsMultiplier > 1) {
                        " (${currentEconomy.effectiveCoinsMultiplier}x Moedas!)"
                    } else ""
                    val bonus = if (won) "+XP & +Moedas de Vitória!$xpMultTag$coinMultTag" else "+XP & +Moedas pela partida!$xpMultTag$coinMultTag"
                    _toastMessage.value = bonus
                }
            }
        }
    }

    fun createRoom(
        title: String,
        gameType: GameType,
        maxPlayers: Int = 8,
        bypassPause: Boolean = false,
        onCreated: (PartyRoom) -> Unit
    ) {
        if (!platformConfig.value.roomsCreationEnabled && !bypassPause) {
            _toastMessage.value = "Criação de novas salas está temporariamente pausada pela administração."
            return
        }
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val result = repository.createRoom(profile.nickname, title, gameType, maxPlayers)
            result.onSuccess { room ->
                onCreated(room)
            }.onFailure {
                _toastMessage.value = "Erro ao criar sala. Verifique sua conexão."
            }
        }
    }

    fun quickMatch(gameType: GameType?, bypassPause: Boolean = false, onJoined: (PartyRoom) -> Unit) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val allowCreate = platformConfig.value.roomsCreationEnabled || bypassPause
            val result = repository.quickMatchRoom(profile.nickname, gameType, allowCreate)
            result.onSuccess { room ->
                onJoined(room)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Não foi possível parear agora. Tente novamente."
            }
        }
    }

    fun leaveRoom(room: PartyRoom) {
        viewModelScope.launch {
            repository.leaveRoom(room)
        }
    }

    fun closeRoom(roomId: String, onClosed: () -> Unit) {
        viewModelScope.launch {
            val result = repository.closeRoom(roomId)
            result.onSuccess {
                _toastMessage.value = "Sala encerrada."
                onClosed()
            }.onFailure {
                _toastMessage.value = "Erro ao encerrar sala."
            }
        }
    }

    fun joinRoom(room: PartyRoom, onJoined: (PartyRoom) -> Unit) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val result = repository.joinRoom(room, profile.nickname)
            result.onSuccess {
                onJoined(room)
            }.onFailure {
                _toastMessage.value = "Não foi possível entrar na sala."
            }
        }
    }

    fun joinRoomByCode(code: String, onJoined: (PartyRoom) -> Unit) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val result = repository.findAndJoinRoomByCode(code, profile.nickname)
            result.onSuccess { room ->
                onJoined(room)
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Código de sala não encontrado."
            }
        }
    }

    fun saveStagePreset(
        name: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        yawDeg: Double,
        pitchDeg: Double,
        zoom: Double,
        avatar: AvatarConfig
    ) {
        viewModelScope.launch {
            val result = repository.saveStagePreset(
                name = name,
                sceneMode = sceneMode,
                lightingTheme = lightingTheme,
                pedestalStyle = pedestalStyle,
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                zoom = zoom,
                avatar = avatar
            )
            _toastMessage.value = if (result.isSuccess) {
                "Preset 3D salvo na nuvem!"
            } else {
                "Não foi possível salvar o preset 3D."
            }
        }
    }

    fun deleteStagePreset(presetId: String) {
        viewModelScope.launch {
            val result = repository.deleteStagePreset(presetId)
            if (result.isSuccess) {
                _toastMessage.value = "Preset 3D removido."
            }
        }
    }

    fun publishCommunityStage(
        title: String,
        sceneMode: StageSceneMode,
        lightingTheme: StageLightingTheme,
        pedestalStyle: Int,
        avatar: AvatarConfig
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val result = repository.publishCommunityStage(
                authorName = profile.nickname,
                title = title,
                sceneMode = sceneMode,
                lightingTheme = lightingTheme,
                pedestalStyle = pedestalStyle,
                avatar = avatar
            )
            _toastMessage.value = if (result.isSuccess) {
                "Palco 3D publicado na galeria da comunidade!"
            } else {
                "Erro ao publicar palco 3D."
            }
        }
    }

    fun cheerCommunityStage(stageId: String) {
        viewModelScope.launch {
            val result = repository.cheerCommunityStage(stageId)
            if (result.isSuccess && settings.value.roomAlertsEnabled) {
                _toastMessage.value = "Aplauso enviado para o palco 3D!"
            }
        }
    }

    fun deleteCommunityStage(stageId: String) {
        viewModelScope.launch {
            val result = repository.deleteCommunityStage(stageId)
            if (result.isSuccess) {
                _toastMessage.value = "Publicação 3D removida da galeria."
            }
        }
    }

    fun updateSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    }

    fun updateHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    }

    fun updateMuteMicOnRoomJoin(muted: Boolean) {
        viewModelScope.launch { preferences.setMuteMicOnRoomJoin(muted) }
    }

    fun updateStage3dAutoRotate(autoRotate: Boolean) {
        viewModelScope.launch { preferences.setStage3dAutoRotate(autoRotate) }
    }

    fun updateDefaultStageLighting(theme: StageLightingTheme) {
        viewModelScope.launch { preferences.setDefaultStageLighting(theme) }
    }

    fun updateDefaultPedestalStyle(style: Int) {
        viewModelScope.launch { preferences.setDefaultPedestalStyle(style) }
    }

    fun updateRoomAlerts(enabled: Boolean) {
        viewModelScope.launch { preferences.setRoomAlertsEnabled(enabled) }
    }

    fun updatePublicLeaderboard(visible: Boolean) {
        viewModelScope.launch {
            preferences.setPublicLeaderboardVisible(visible)
            val result = repository.updateLeaderboardVisibility(visible)
            _toastMessage.value = if (result.isSuccess) {
                if (visible) "Seu perfil agora aparece no Ranking Global." else "Perfil ocultado do Ranking Global."
            } else {
                "Preferência salva localmente; erro ao sincronizar ranking."
            }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            preferences.resetDefaults()
            repository.updateLeaderboardVisibility(true)
            _toastMessage.value = "Configurações restauradas para o padrão!"
        }
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "PartyMainVM"
    }
}
