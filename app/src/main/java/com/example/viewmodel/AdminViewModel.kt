package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminAuditLog
import com.example.data.AdminMember
import com.example.data.AdminUserRow
import com.example.data.BlockedUser
import com.example.data.CoinTransaction
import com.example.data.CommunityStage
import com.example.data.EconomyConfig
import com.example.data.GameType
import com.example.data.GiftEffectType
import com.example.data.LeaderboardEntry
import com.example.data.PartyRepository
import com.example.data.PartyRoom
import com.example.data.PlatformConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VirtualGift
import com.example.data.buildAdminUserRows
import com.example.data.isPrimaryAdminEmail
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: PartyRepository,
    val currentUserId: String,
    val userEmail: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    private val isPrimaryAdmin: Boolean = isPrimaryAdminEmail(userEmail, isEmailVerified)

    private val hasDelegatedAdminDoc: StateFlow<Boolean> = repository.observeIsAdminDoc(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val isAdmin: StateFlow<Boolean> = combine(
        flowOf(isPrimaryAdmin),
        hasDelegatedAdminDoc
    ) { primary, delegated -> primary || delegated }
        .stateIn(viewModelScope, SharingStarted.Eagerly, isPrimaryAdmin)

    val platformConfig: StateFlow<PlatformConfig> = repository.observePlatformConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val economyConfig: StateFlow<EconomyConfig> = repository.observeEconomyConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EconomyConfig())

    val adminGifts: StateFlow<UiState<List<VirtualGift>>> = adminGatedStream {
        repository.observeAdminGifts(currentUserId)
    }

    val coinTransactions: StateFlow<UiState<List<CoinTransaction>>> = adminGatedStream {
        repository.observeAdminCoinTransactions(currentUserId)
    }

    val adminRooms: StateFlow<UiState<List<PartyRoom>>> = adminGatedStream {
        repository.observeAdminRooms(currentUserId)
    }

    val adminUsers: StateFlow<UiState<List<UserProfile>>> = adminGatedStream {
        repository.observeAdminUsers(currentUserId)
    }

    val adminLeaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = adminGatedStream {
        repository.observeAdminLeaderboard(currentUserId)
    }

    val blockedUsers: StateFlow<UiState<List<BlockedUser>>> = adminGatedStream {
        repository.observeBlockedUsers(currentUserId)
    }

    val adminStages: StateFlow<UiState<List<CommunityStage>>> = adminGatedStream {
        repository.observeAdminCommunityStages(currentUserId)
    }

    val adminMembers: StateFlow<UiState<List<AdminMember>>> = adminGatedStream {
        repository.observeAdmins(currentUserId)
    }

    val adminLogs: StateFlow<UiState<List<AdminAuditLog>>> = adminGatedStream {
        repository.observeAdminLogs(currentUserId)
    }

    val adminUserRows: StateFlow<List<AdminUserRow>> = combine(
        adminUsers,
        adminLeaderboard,
        blockedUsers,
        adminMembers
    ) { usersState, lbState, blockedState, adminsState ->
        buildAdminUserRows(
            users = (usersState as? UiState.Success)?.data ?: emptyList(),
            leaderboard = (lbState as? UiState.Success)?.data ?: emptyList(),
            blockedUsers = (blockedState as? UiState.Success)?.data ?: emptyList(),
            admins = (adminsState as? UiState.Success)?.data ?: emptyList()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private fun <T> adminGatedStream(factory: () -> Flow<List<T>>): StateFlow<UiState<List<T>>> {
        return isAdmin
            .flatMapLatest { allowed ->
                if (!allowed) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    factory()
                        .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreError(error)
                            Log.w(TAG, "Admin stream error", root)
                            emit(UiState.Error(root.message ?: "Sem permissão ou falha de rede."))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun actorEmailOrId(): String = userEmail?.takeIf { it.isNotBlank() } ?: currentUserId

    fun saveGlobalConfig(
        announcementBanner: String,
        xpMultiplier: Int,
        roomsCreationEnabled: Boolean,
        featuredGameType: GameType,
        maintenanceNotice: String
    ) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.savePlatformConfig(
                announcementBanner = announcementBanner,
                xpMultiplier = xpMultiplier,
                roomsCreationEnabled = roomsCreationEnabled,
                featuredGameType = featuredGameType,
                maintenanceNotice = maintenanceNotice,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Configuração global salva e auditada no Firestore!" },
                onFailure = { "Não foi possível salvar a configuração global." }
            )
        }
    }

    fun closeRoom(room: PartyRoom) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adminCloseRoom(room.id, room.title, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Sala \"${room.title}\" encerrada pela moderação." },
                onFailure = { "Erro ao encerrar sala." }
            )
        }
    }

    fun blockUser(user: AdminUserRow, reason: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adminBlockUser(
                targetUserId = user.userId,
                nickname = user.nickname,
                reason = reason,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "${user.nickname} bloqueado com sucesso." },
                onFailure = { err -> err.message ?: "Erro ao bloquear usuário." }
            )
        }
    }

    fun unblockUser(user: AdminUserRow) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adminUnblockUser(
                targetUserId = user.userId,
                nickname = user.nickname,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Bloqueio de ${user.nickname} removido." },
                onFailure = { err -> err.message ?: "Erro ao desbloquear usuário." }
            )
        }
    }

    fun toggleUserRankingVisibility(user: AdminUserRow) {
        if (!isAdmin.value) return
        val currentVisible = user.publicLeaderboard ?: return
        viewModelScope.launch {
            _busyAction.value = true
            val nextVisible = !currentVisible
            val result = repository.adminSetLeaderboardVisibility(
                targetUserId = user.userId,
                nickname = user.nickname,
                visible = nextVisible,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (nextVisible) "${user.nickname} visível novamente no Ranking."
                    else "${user.nickname} ocultado do Ranking."
                },
                onFailure = { "Erro ao moderar jogador no ranking." }
            )
        }
    }

    fun toggleStageVisibility(stage: CommunityStage) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val nextVisible = !stage.publicShowcase
            val result = repository.adminSetStageVisibility(
                stageId = stage.id,
                title = stage.title,
                visible = nextVisible,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (nextVisible) "Palco \"${stage.title}\" reexibido na galeria."
                    else "Palco \"${stage.title}\" ocultado da galeria."
                },
                onFailure = { "Erro ao atualizar visibilidade do palco." }
            )
        }
    }

    fun deleteStage(stage: CommunityStage) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adminDeleteStage(
                stageId = stage.id,
                title = stage.title,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Palco \"${stage.title}\" removido permanentemente." },
                onFailure = { "Erro ao remover palco 3D." }
            )
        }
    }

    fun grantCoAdmin(targetUid: String, targetEmail: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.grantAdmin(targetUid, targetEmail, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Co-admin adicionado com sucesso!" },
                onFailure = { err -> err.message ?: "Não foi possível adicionar co-admin." }
            )
        }
    }

    fun revokeCoAdmin(member: AdminMember) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.revokeAdmin(member.userId, member.email, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Acesso admin de ${member.email} revogado." },
                onFailure = { err -> err.message ?: "Não foi possível revogar acesso." }
            )
        }
    }

    fun saveEconomyConfig(
        starterCoins: Long,
        winCoinsReward: Long,
        participationCoinsReward: Long,
        chestCostCoins: Long,
        coinsMultiplier: Int,
        giftXpBonusPct: Int
    ) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.saveEconomyConfig(
                starterCoins = starterCoins,
                winCoinsReward = winCoinsReward,
                participationCoinsReward = participationCoinsReward,
                chestCostCoins = chestCostCoins,
                coinsMultiplier = coinsMultiplier,
                giftXpBonusPct = giftXpBonusPct,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Economia de moedas atualizada e publicada!" },
                onFailure = { "Erro ao salvar parâmetros da economia." }
            )
        }
    }

    fun adjustUserCoins(user: AdminUserRow, delta: Long, reason: String) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.adminAdjustUserCoins(
                targetUserId = user.userId,
                nickname = user.nickname,
                currentCoins = user.coins,
                delta = delta,
                reason = reason,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { newBalance -> "Saldo de ${user.nickname} atualizado para $newBalance moedas." },
                onFailure = { err -> err.message ?: "Erro ao ajustar moedas do usuário." }
            )
        }
    }

    fun saveGift(
        giftId: String?,
        name: String,
        emoji: String,
        coinCost: Long,
        xpBonus: Long,
        effectType: GiftEffectType,
        accentHex: Long,
        durationSec: Int,
        active: Boolean
    ) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.saveGift(
                giftId = giftId,
                name = name,
                emoji = emoji,
                coinCost = coinCost,
                xpBonus = xpBonus,
                effectType = effectType,
                accentHex = accentHex,
                durationSec = durationSec,
                active = active,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (giftId == null) "Presente \"$name\" criado no catálogo!" else "Presente \"$name\" atualizado!"
                },
                onFailure = { err -> err.message ?: "Erro ao salvar presente." }
            )
        }
    }

    fun toggleGiftActive(gift: VirtualGift) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.toggleGiftActive(gift, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = {
                    if (!gift.active) "Presente ${gift.emoji} ${gift.name} ativado nas salas!" else "Presente ${gift.emoji} ${gift.name} pausado."
                },
                onFailure = { "Erro ao alterar status do presente." }
            )
        }
    }

    fun deleteGift(gift: VirtualGift) {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.deleteGift(gift, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Presente ${gift.emoji} ${gift.name} removido." },
                onFailure = { "Erro ao remover presente." }
            )
        }
    }

    fun seedDefaultGifts() {
        if (!isAdmin.value) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.seedDefaultGifts(actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { count -> "$count presentes padrão adicionados com efeitos!" },
                onFailure = { "Erro ao popular catálogo padrão." }
            )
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
        const val TAG = "AdminVM"
    }
}
