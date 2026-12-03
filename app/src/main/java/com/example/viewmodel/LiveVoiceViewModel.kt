package com.example.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "LiveVoiceVM"
private const val LIVE_CONNECT_TIMEOUT_MS = 25_000L

enum class LiveVoicePersona(
    val label: String,
    val subtitle: String,
    val instruction: String
) {
    PARTY_HOST(
        label = "Host da Festa",
        subtitle = "Animador de sala e quebra-gelos",
        instruction = "Você é o Host carismático do PartyVerse falando em português do Brasil. Seja divertido, ágil, acolhedor e dê respostas curtas e naturais de conversa por voz. Ajude com ideias de brincadeiras, desafios rápidos e animação da sala."
    ),
    TRIVIA_MASTER(
        label = "Mestre do Quiz",
        subtitle = "Perguntas rápidas por voz",
        instruction = "Você é o Mestre do Quiz ao vivo no PartyVerse em português do Brasil. Faça perguntas dinâmicas de cultura pop, música, curiosidades e jogos uma de cada vez, reaja às respostas do jogador com entusiasmo e mantenha o placar mental."
    ),
    SPY_COACH(
        label = "Dicas do Espião",
        subtitle = "Estratégias de blefe e dedução",
        instruction = "Você é o estrategista do jogo Quem é o Espião e Lobo Espacial no PartyVerse em português do Brasil. Ajude o jogador com pistas inteligentes, perguntas sutis para testar suspeitos e respostas curtas em áudio."
    ),
    FREE_CHAT(
        label = "Papo Livre",
        subtitle = "Conversa natural em tempo real",
        instruction = "Você é um amigo divertido conversando em tempo real em português do Brasil pelo PartyVerse. Responda de forma natural, concisa e espontânea como numa chamada de voz."
    )
}

enum class LiveVoiceOption(val voiceName: String, val displayName: String) {
    AOEDE("Aoede", "Aoede"),
    PUCK("Puck", "Puck"),
    KORE("Kore", "Kore"),
    FENRIR("Fenrir", "Fenrir"),
    CHARON("Charon", "Charon")
}

data class VoiceTranscriptItem(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data object Connected : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

@OptIn(PublicPreviewAPI::class)
class LiveVoiceViewModel(
    private val appContext: Context
) : ViewModel() {

    companion object {
        const val LIVE_MODEL_ID = "gemini-3.8-live"
    }

    private val _uiState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val uiState: StateFlow<LiveVoiceUiState> = _uiState.asStateFlow()

    private val _selectedPersona = MutableStateFlow(LiveVoicePersona.PARTY_HOST)
    val selectedPersona: StateFlow<LiveVoicePersona> = _selectedPersona.asStateFlow()

    private val _selectedVoice = MutableStateFlow(LiveVoiceOption.AOEDE)
    val selectedVoice: StateFlow<LiveVoiceOption> = _selectedVoice.asStateFlow()

    private val _transcripts = MutableStateFlow<List<VoiceTranscriptItem>>(emptyList())
    val transcripts: StateFlow<List<VoiceTranscriptItem>> = _transcripts.asStateFlow()

    private val _statusNote = MutableStateFlow<String?>(null)
    val statusNote: StateFlow<String?> = _statusNote.asStateFlow()

    private var activeSession: LiveSession? = null
    private var nextTranscriptId = 1L

    fun selectPersona(persona: LiveVoicePersona) {
        if (_uiState.value is LiveVoiceUiState.Connected || _uiState.value is LiveVoiceUiState.Connecting) return
        _selectedPersona.value = persona
    }

    fun selectVoice(voice: LiveVoiceOption) {
        if (_uiState.value is LiveVoiceUiState.Connected || _uiState.value is LiveVoiceUiState.Connecting) return
        _selectedVoice.value = voice
    }

    private fun buildLiveModel(
        persona: LiveVoicePersona,
        voice: LiveVoiceOption
    ): LiveGenerativeModel {
        val ai = Firebase.ai(backend = GenerativeBackend.googleAI())
        val config = liveGenerationConfig {
            responseModality = ResponseModality.AUDIO
            speechConfig = SpeechConfig(voice = Voice(voice.voiceName))
            inputAudioTranscription = AudioTranscriptionConfig()
            outputAudioTranscription = AudioTranscriptionConfig()
        }
        return ai.liveModel(
            modelName = LIVE_MODEL_ID,
            generationConfig = config,
            systemInstruction = content { text(persona.instruction) }
        )
    }

    @SuppressLint("MissingPermission")
    fun startConversation() {
        if (_uiState.value is LiveVoiceUiState.Connecting || _uiState.value is LiveVoiceUiState.Connected) {
            return
        }
        val hasMicPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPermission) {
            _uiState.value = LiveVoiceUiState.Error("Permissão de microfone necessária para conversar ao vivo.")
            return
        }

        viewModelScope.launch {
            _uiState.value = LiveVoiceUiState.Connecting
            _statusNote.value = null
            try {
                val model = buildLiveModel(_selectedPersona.value, _selectedVoice.value)
                val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) {
                    model.connect()
                }
                activeSession = session

                val audioConfig = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTranscription, outputTranscription ->
                        val userChunk = inputTranscription?.text
                        if (!userChunk.isNullOrBlank()) {
                            appendTranscriptChunk(isUser = true, chunk = userChunk)
                        }
                        val modelChunk = outputTranscription?.text
                        if (!modelChunk.isNullOrBlank()) {
                            appendTranscriptChunk(isUser = false, chunk = modelChunk)
                        }
                    }
                    goAwayHandler = { goAway ->
                        Log.w(TAG, "Live API goAway notice received: $goAway")
                        _statusNote.value = "Sessão próxima do limite de tempo. Reconecte quando quiser."
                    }
                }

                _uiState.value = LiveVoiceUiState.Connected
                session.startAudioConversation(audioConfig)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timed out connecting to $LIVE_MODEL_ID", e)
                cleanupSessionAsync()
                _uiState.value = LiveVoiceUiState.Error(
                    "Tempo esgotado ao conectar à conversa ao vivo. Tente novamente."
                )
            } catch (e: CancellationException) {
                cleanupSessionAsync()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live API voice session failed", e)
                cleanupSessionAsync()
                _uiState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: "Falha na conexão de voz ao vivo com Gemini."
                )
            }
        }
    }

    fun sendTextInSession(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val session = activeSession ?: return
        viewModelScope.launch {
            try {
                appendTranscriptChunk(isUser = true, chunk = clean, forceNewBubble = true)
                session.send(clean)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed sending text to live session", e)
                _statusNote.value = e.localizedMessage ?: "Erro ao enviar mensagem na sessão."
            }
        }
    }

    fun stopConversation() {
        cleanupSessionAsync()
        _uiState.value = LiveVoiceUiState.Idle
        _statusNote.value = null
    }

    fun clearTranscripts() {
        _transcripts.value = emptyList()
    }

    private fun appendTranscriptChunk(
        isUser: Boolean,
        chunk: String,
        forceNewBubble: Boolean = false
    ) {
        val current = _transcripts.value.toMutableList()
        val last = current.lastOrNull()
        if (!forceNewBubble && last != null && last.isUser == isUser) {
            current[current.lastIndex] = last.copy(text = mergeTranscriptText(last.text, chunk))
        } else {
            current.add(
                VoiceTranscriptItem(
                    id = nextTranscriptId++,
                    isUser = isUser,
                    text = chunk.trimStart()
                )
            )
        }
        _transcripts.value = current.takeLast(40)
    }

    private fun mergeTranscriptText(existing: String, delta: String): String {
        if (existing.isEmpty()) return delta
        if (delta.startsWith(" ") || existing.endsWith(" ")) return existing + delta
        return "$existing $delta"
    }

    private fun cleanupSessionAsync() {
        val session = activeSession
        activeSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { session.close() }
            }
        }
    }

    override fun onCleared() {
        cleanupSessionAsync()
        super.onCleared()
    }
}
