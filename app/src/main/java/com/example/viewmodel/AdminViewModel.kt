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
import com.example.data.UserRole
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

    private val delegatedAdminMember: StateFlow<AdminMember?> = repository.observeCurrentAdminMember(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val currentUserRole: StateFlow<UserRole> = combine(
        flowOf(isPrimaryAdmin),
        delegatedAdminMember
    ) { primary, member ->
        when {
            primary -> UserRole.SUPER_ADMIN
            member != null -> member.parsedRole
            else -> UserRole.USER
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        if (isPrimaryAdmin) UserRole.SUPER_ADMIN else UserRole.USER
    )

    val isAdmin: StateFlow<Boolean> = currentUserRole
        .map { it.canAccessAdminPanel }
        .stateIn(viewModelScope, SharingStarted.Eagerly, isPrimaryAdmin)

    val platformConfig: StateFlow<PlatformConfig> = repository.observePlatformConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val economyConfig: StateFlow<EconomyConfig> = repository.observeEconomyConfig(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), EconomyConfig())

    // Gifts unfiltered collection requires ADMIN+ in Firestore rules
    val adminGifts: StateFlow<UiState<List<VirtualGift>>> = roleGatedStream(UserRole.ADMIN) {
        repository.observeAdminGifts(currentUserId)
    }

    val coinTransactions: StateFlow<UiState<List<CoinTransaction>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminCoinTransactions(currentUserId)
    }

    val adminRooms: StateFlow<UiState<List<PartyRoom>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminRooms(currentUserId)
    }

    val adminUsers: StateFlow<UiState<List<UserProfile>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminUsers(currentUserId)
    }

    val adminLeaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminLeaderboard(currentUserId)
    }

    val blockedUsers: StateFlow<UiState<List<BlockedUser>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeBlockedUsers(currentUserId)
    }

    val adminStages: StateFlow<UiState<List<CommunityStage>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminCommunityStages(currentUserId)
    }

    val adminMembers: StateFlow<UiState<List<AdminMember>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdmins(currentUserId)
    }

    val adminLogs: StateFlow<UiState<List<AdminAuditLog>>> = roleGatedStream(UserRole.MODERATOR) {
        repository.observeAdminLogs(currentUserId)
    }

    private val adminUserStreamsCombined = combine(
        adminUsers,
        adminLeaderboard,
        blockedUsers,
        adminMembers
    ) { usersState, lbState, blockedState, adminsState ->
        AdminUsersRawBundle(usersState, lbState, blockedState, adminsState)
    }

    val adminUserRows: StateFlow<List<AdminUserRow>> = combine(
        adminUserStreamsCombined,
        currentUserRole
    ) { bundle, myRole ->
        buildAdminUserRows(
            users = (bundle.usersState as? UiState.Success)?.data ?: emptyList(),
            leaderboard = (bundle.lbState as? UiState.Success)?.data ?: emptyList(),
            blockedUsers = (bundle.blockedState as? UiState.Success)?.data ?: emptyList(),
            admins = (bundle.adminsState as? UiState.Success)?.data ?: emptyList(),
            currentUserId = currentUserId,
            currentUserRole = myRole
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private fun <T> roleGatedStream(
        requiredRole: UserRole,
        factory: () -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> {
        return currentUserRole
            .flatMapLatest { role ->
                if (!role.isAtLeast(requiredRole)) {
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

    private fun requireRole(required: UserRole, actionLabel: String): Boolean {
        val role = currentUserRole.value
        if (!role.isAtLeast(required)) {
            _feedbackMessage.value =
                "Nível ${required.label} necessário para $actionLabel (seu nível: ${role.label})."
            return false
        }
        return true
    }

    private fun requireCanModerate(user: AdminUserRow): Boolean {
        val myRole = currentUserRole.value
        if (!myRole.canModerateContent) {
            _feedbackMessage.value = "Acesso restrito para moderação."
            return false
        }
        if (user.userId == currentUserId) {
            _feedbackMessage.value = "Você não pode aplicar moderação à sua própria conta."
            return false
        }
        if (!myRole.canModerateTarget(user.role)) {
            _feedbackMessage.value =
                "Seu nível (${myRole.label}) não permite moderar uma conta ${user.role.label}."
            return false
        }
        return true
    }

    fun saveGlobalConfig(
        announcementBanner: String,
        xpMultiplier: Int,
        roomsCreationEnabled: Boolean,
        featuredGameType: GameType,
        maintenanceNotice: String
    ) {
        if (!requireRole(UserRole.ADMIN, "editar a configuração global")) return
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
        if (!requireRole(UserRole.MODERATOR, "encerrar salas")) return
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
        if (!requireCanModerate(user)) return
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
        if (!requireCanModerate(user)) return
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
        if (!requireCanModerate(user)) return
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
        if (!requireRole(UserRole.MODERATOR, "moderar palcos 3D")) return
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
        if (!requireRole(UserRole.MODERATOR, "excluir palcos 3D")) return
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

    fun grantCoAdmin(targetUid: String, targetEmail: String, role: UserRole = UserRole.ADMIN) {
        if (!requireRole(UserRole.SUPER_ADMIN, "gerenciar níveis de permissão")) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.grantAdmin(
                targetUserId = targetUid,
                email = targetEmail,
                role = role,
                actorEmail = actorEmailOrId()
            )
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Permissão ${role.label} atribuída com sucesso!" },
                onFailure = { err -> err.message ?: "Não foi possível atribuir permissão." }
            )
        }
    }

    fun revokeCoAdmin(member: AdminMember) {
        if (!requireRole(UserRole.SUPER_ADMIN, "revogar níveis de permissão")) return
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.revokeAdmin(member.userId, member.email, actorEmailOrId())
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Permissão de ${member.email} revogada (voltou a Jogador)." },
                onFailure = { err -> err.message ?: "Não foi possível revogar permissão." }
            )
        }
    }

    fun assignUserRole(user: AdminUserRow, targetRole: UserRole, emailInput: String = "") {
        if (!requireRole(UserRole.SUPER_ADMIN, "alterar níveis de permissão")) return
        if (user.userId == currentUserId) {
            _feedbackMessage.value = "Você não pode alterar seu próprio nível de acesso."
            return
        }
        val existingMember = (adminMembers.value as? UiState.Success)?.data
            ?.firstOrNull { it.userId == user.userId }
        viewModelScope.launch {
            _busyAction.value = true
            val result = if (targetRole == UserRole.USER) {
                repository.revokeAdmin(
                    targetUserId = user.userId,
                    targetEmail = existingMember?.email ?: user.nickname,
                    actorEmail = actorEmailOrId()
                )
            } else {
                val resolvedEmail = emailInput.trim().takeIf { it.contains("@") }
                    ?: existingMember?.email?.takeIf { it.contains("@") }
                    ?: "${user.userId.take(12)}@partyverse.staff"
                repository.grantAdmin(
                    targetUserId = user.userId,
                    email = resolvedEmail,
                    role = targetRole,
                    actorEmail = actorEmailOrId()
                )
            }
            _busyAction.value = false
            _feedbackMessage.value = result.fold(
                onSuccess = { "Nível de ${user.nickname} atualizado para ${targetRole.label}." },
                onFailure = { err -> err.message ?: "Erro ao atualizar nível de permissão." }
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
        if (!requireRole(UserRole.ADMIN, "editar a economia de moedas")) return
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
        if (!requireRole(UserRole.ADMIN, "ajustar saldo de moedas")) return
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
        if (!requireRole(UserRole.ADMIN, "gerenciar o catálogo de presentes")) return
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
        if (!requireRole(UserRole.ADMIN, "ativar ou pausar presentes")) return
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
        if (!requireRole(UserRole.ADMIN, "excluir presentes")) return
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
        if (!requireRole(UserRole.ADMIN, "popular o catálogo de presentes")) return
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

    private data class AdminUsersRawBundle(
        val usersState: UiState<List<UserProfile>>,
        val lbState: UiState<List<LeaderboardEntry>>,
        val blockedState: UiState<List<BlockedUser>>,
        val adminsState: UiState<List<AdminMember>>
    )

    private companion object {
        const val TAG = "AdminVM"
    }
}
