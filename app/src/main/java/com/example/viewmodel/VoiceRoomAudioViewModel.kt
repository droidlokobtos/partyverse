package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.WebRtcVoiceRoomEngine
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VoiceRoomAudioState(
    val isActive: Boolean = false,
    val isMuted: Boolean = false,
    val connectedPeers: Int = 0,
    val activePeers: Int = 0,
    val error: String? = null
)

class VoiceRoomAudioViewModel(
    context: Context,
    private val firestore: FirebaseFirestore,
    private val roomId: String,
    private val userId: String
) : ViewModel() {
    private val appContext = context.applicationContext
    private var engine: WebRtcVoiceRoomEngine? = null

    private val _state = MutableStateFlow(VoiceRoomAudioState())
    val state: StateFlow<VoiceRoomAudioState> = _state.asStateFlow()

    fun connect(participantIds: List<String>) {
        val current = _state.value
        if (current.isActive) {
            updateParticipants(participantIds)
            return
        }

        _state.value = VoiceRoomAudioState(isActive = true)
        val audioEngine = WebRtcVoiceRoomEngine(
            context = appContext,
            firestore = firestore,
            roomId = roomId,
            localUserId = userId
        ) { connected, active, error ->
            _state.update {
                it.copy(
                    isActive = if (error != null && active == 0) false else it.isActive,
                    connectedPeers = connected,
                    activePeers = active,
                    error = error
                )
            }
        }
        engine = audioEngine
        audioEngine.start(participantIds)
    }

    fun updateParticipants(participantIds: List<String>) {
        engine?.updateParticipants(participantIds)
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        engine?.setMuted(nextMuted)
        _state.update { it.copy(isMuted = nextMuted, error = null) }
    }

    fun disconnect() {
        engine?.close()
        engine = null
        _state.value = VoiceRoomAudioState()
    }

    override fun onCleared() {
        disconnect()
        super.onCleared()
    }
}
