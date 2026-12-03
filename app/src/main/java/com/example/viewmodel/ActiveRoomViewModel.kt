package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DrawStroke
import com.example.data.EconomyConfig
import com.example.data.GameType
import com.example.data.GiftEvent
import com.example.data.PartyRepository
import com.example.data.PartyRoom
import com.example.data.RoomMessage
import com.example.data.RoomMessageType
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VirtualGift
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ActiveRoomViewModel(
    private val repository: PartyRepository,
    val roomId: String,
    val currentUserId: String
) : ViewModel() {

    val roomState: StateFlow<UiState<PartyRoom?>> = repository.observeRoom(roomId, currentUserId)
        .map<PartyRoom?, UiState<PartyRoom?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing room $roomId", root)
            emit(UiState.Error(root.message ?: "Erro ao conectar na sala"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<RoomMessage>>> = repository.observeRoomMessages(roomId, currentUserId)
        .map<List<RoomMessage>, UiState<List<RoomMessage>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing messages", root)
            emit(UiState.Error(root.message ?: "Erro no chat da sala"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val strokesState: StateFlow<UiState<List<DrawStroke>>> = repository.observeRoomStrokes(roomId, currentUserId)
        .map<List<DrawStroke>, UiState<List<DrawStroke>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing strokes", root)
            emit(UiState.Error(root.message ?: "Erro ao sincronizar desenho"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val giftEventsState: StateFlow<List<GiftEvent>> = repository.observeRoomGiftEvents(roomId, currentUserId)
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing gift events", root)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun sendChat(senderName: String, text: String, type: RoomMessageType = RoomMessageType.CHAT) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendRoomMessage(roomId, senderName, text, type)
        }
    }

    fun sendGift(
        profile: UserProfile,
        gift: VirtualGift,
        recipientName: String,
        economyConfig: EconomyConfig,
        onResult: (Result<GiftEvent>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.sendRoomGift(
                roomId = roomId,
                currentProfile = profile,
                gift = gift,
                recipientName = recipientName,
                economyConfig = economyConfig
            )
            onResult(result)
        }
    }

    fun sendStroke(roundNumber: Int, colorHex: Long, strokeWidth: Double, points: List<Double>) {
        viewModelScope.launch {
            repository.addDrawStroke(roomId, roundNumber, colorHex, strokeWidth, points)
        }
    }

    fun clearStrokes() {
        viewModelScope.launch {
            repository.clearRoomStrokes(roomId)
        }
    }

    fun switchGame(gameType: GameType, hint: String) {
        viewModelScope.launch {
            repository.updateRoomState(
                roomId = roomId,
                gameType = gameType,
                status = RoomStatus.PLAYING,
                currentPromptHint = hint
            )
        }
    }

    fun updateSeats(count: Int) {
        viewModelScope.launch {
            repository.updateRoomState(roomId = roomId, activeSeats = count)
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
        const val TAG = "ActiveRoomVM"
    }
}
