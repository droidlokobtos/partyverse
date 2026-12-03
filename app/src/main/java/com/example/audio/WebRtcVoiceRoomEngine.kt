package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FieldValue
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.IceCandidate
import org.webrtc.audio.JavaAudioDeviceModule
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Small-room WebRTC mesh audio for up to eight members.
 *
 * Firebase Firestore is used only for SDP/ICE signaling. Audio itself travels
 * peer-to-peer and is never written to Firestore.
 *
 * STUN is included for development. Production deployment must provide TURN
 * credentials from a trusted backend for networks where direct ICE paths fail.
 */
class WebRtcVoiceRoomEngine(
    context: Context,
    private val firestore: FirebaseFirestore,
    private val roomId: String,
    private val localUserId: String,
    private val onStateChanged: (connectedPeers: Int, activePeers: Int, error: String?) -> Unit
) {
    private data class PeerSession(
        val peerId: String,
        val sessionId: String,
        val isCaller: Boolean,
        val callRef: com.google.firebase.firestore.DocumentReference,
        val peerConnection: PeerConnection,
        var callListener: ListenerRegistration? = null,
        var candidateListener: ListenerRegistration? = null,
        var remoteDescriptionReady: Boolean = false,
        val pendingCandidates: MutableList<IceCandidate> = mutableListOf(),
        val seenCandidateIds: MutableSet<String> = mutableSetOf(),
        var remoteDescriptionApplied: Boolean = false
    )

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sessions = ConcurrentHashMap<String, PeerSession>()
    private val roomRef = firestore.collection("rooms").document(roomId)
    private val voiceCalls = roomRef.collection("voiceCalls")

    private var factory: PeerConnectionFactory? = null
    private var audioModule: JavaAudioDeviceModule? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    @Volatile private var started = false
    @Volatile private var muted = false
    private var previousAudioMode = AudioManager.MODE_NORMAL
    private var previousSpeakerState = false

    fun start(participantIds: List<String>) {
        if (started) {
            updateParticipants(participantIds)
            return
        }
        try {
            initializeAudio()
            started = true
            previousAudioMode = audioManager.mode
            previousSpeakerState = audioManager.isSpeakerphoneOn
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = true
            localAudioTrack?.setEnabled(!muted)
            updateParticipants(participantIds)
            publishState()
        } catch (error: Exception) {
            Log.e(TAG, "Unable to start WebRTC audio", error)
            publishError(error.localizedMessage ?: "Não foi possível iniciar o áudio.")
            close()
        }
    }

    fun updateParticipants(participantIds: List<String>) {
        if (!started) return
        val desired = participantIds
            .filter { it.isNotBlank() && it != localUserId }
            .distinct()
            .take(7)
            .toSet()

        sessions.keys.toList().filter { it !in desired }.forEach(::closePeer)
        desired.filter { !sessions.containsKey(it) }.forEach(::beginPeer)
        publishState()
    }

    fun setMuted(value: Boolean) {
        muted = value
        localAudioTrack?.setEnabled(!value)
    }

    fun isMuted(): Boolean = muted

    private fun initializeAudio() {
        synchronized(INIT_LOCK) {
            if (!initialized) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(appContext)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
                initialized = true
            }
        }

        val createdAudioModule = JavaAudioDeviceModule.builder(appContext)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .createAudioDeviceModule()
        audioModule = createdAudioModule

        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(createdAudioModule)
            .createPeerConnectionFactory()

        val createdFactory = checkNotNull(factory)
        val createdSource = createdFactory.createAudioSource(MediaConstraints())
        audioSource = createdSource
        localAudioTrack = createdFactory.createAudioTrack("partyverse-mic-$localUserId", createdSource)
        check(localAudioTrack != null) {
            "O mecanismo de áudio WebRTC não foi inicializado."
        }
    }

    private fun beginPeer(peerId: String) {
        if (!started || sessions.containsKey(peerId)) return
        val isCaller = localUserId < peerId
        if (isCaller) createCallerSession(peerId) else listenForCaller(peerId)
    }

    private fun newPeerConnection(
        peerId: String,
        sessionId: String,
        isCaller: Boolean,
        callRef: com.google.firebase.firestore.DocumentReference
    ): PeerSession? {
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
        val configuration = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val peerConnection = factory?.createPeerConnection(configuration, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit

            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                Log.d(TAG, "ICE $localUserId -> $peerId: $state")
                when (state) {
                    PeerConnection.IceConnectionState.FAILED -> publishError(
                        "A conexão com um participante falhou. Verifique a rede ou a configuração TURN."
                    )
                    else -> publishState()
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) = Unit
            override fun onIceCandidate(candidate: IceCandidate) {
                sendCandidate(peerId, sessionId, isCaller, candidate)
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) = Unit
            override fun onAddStream(stream: org.webrtc.MediaStream) {
                stream.audioTracks.forEach { it.setEnabled(true) }
            }
            override fun onRemoveStream(stream: org.webrtc.MediaStream) = Unit
            override fun onDataChannel(channel: org.webrtc.DataChannel) {
                channel.close()
            }
            override fun onRenegotiationNeeded() = Unit
            override fun onAddTrack(receiver: RtpReceiver, mediaStreams: Array<out org.webrtc.MediaStream>) {
                (receiver.track() as? AudioTrack)?.setEnabled(true)
            }
            override fun onTrack(transceiver: RtpTransceiver) {
                (transceiver.receiver.track() as? AudioTrack)?.setEnabled(true)
            }
        })

        if (peerConnection == null) {
            publishError("Não foi possível criar a conexão de áudio com um participante.")
            return null
        }

        localAudioTrack?.let { peerConnection.addTrack(it, listOf("partyverse-audio")) }
        return PeerSession(peerId, sessionId, isCaller, callRef, peerConnection)
    }

    private fun createCallerSession(peerId: String) {
        val sessionId = UUID.randomUUID().toString()
        val callRef = voiceCalls.document(pairDocumentId(localUserId, peerId))
        val session = newPeerConnection(peerId, sessionId, true, callRef) ?: return
        sessions[peerId] = session

        val payload = mapOf(
            "callerId" to localUserId,
            "calleeId" to peerId,
            "sessionId" to sessionId,
            "offer" to null,
            "answer" to null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        callRef.set(payload)
            .addOnSuccessListener {
                session.callListener = callRef.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Caller signaling listener failed", error)
                        publishError("Falha na sinalização de áudio: ${error.localizedMessage}")
                        return@addSnapshotListener
                    }
                    val currentSnapshot = snapshot ?: return@addSnapshotListener
                    val answer = currentSnapshot.get("answer") as? Map<*, *> ?: return@addSnapshotListener
                    if (currentSnapshot.getString("sessionId") != sessionId || session.remoteDescriptionApplied) return@addSnapshotListener
                    val sdp = answer["sdp"] as? String ?: return@addSnapshotListener
                    setRemoteDescription(session, SessionDescription(SessionDescription.Type.ANSWER, sdp))
                }
                createOffer(session)
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Unable to create voice offer", error)
                publishError(error.localizedMessage ?: "Não foi possível iniciar a chamada.")
                closePeer(peerId)
            }
    }

    private fun listenForCaller(peerId: String) {
        val callRef = voiceCalls.document(pairDocumentId(peerId, localUserId))
        var activeSessionId: String? = null
        var listenerSession: PeerSession? = null

        val registration = callRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Callee signaling listener failed", error)
                publishError("Falha ao receber chamada de voz: ${error.localizedMessage}")
                return@addSnapshotListener
            }
            val data = snapshot?.data ?: return@addSnapshotListener
            val sessionId = data["sessionId"] as? String ?: return@addSnapshotListener
            val offer = data["offer"] as? Map<*, *> ?: return@addSnapshotListener
            val sdp = offer["sdp"] as? String ?: return@addSnapshotListener

            if (activeSessionId == sessionId && listenerSession?.remoteDescriptionApplied == true) return@addSnapshotListener
            if (activeSessionId != sessionId) {
                closePeer(peerId, removeCallListener = false)
                activeSessionId = sessionId
                val created = newPeerConnection(peerId, sessionId, false, callRef) ?: return@addSnapshotListener
                listenerSession = created
                sessions[peerId] = created
                listenForRemoteCandidates(created)
            }

            val current = listenerSession ?: return@addSnapshotListener
            if (!current.remoteDescriptionApplied) {
                setRemoteDescription(
                    current,
                    SessionDescription(SessionDescription.Type.OFFER, sdp)
                ) {
                    createAnswer(current)
                }
            }
        }
        // Keep the document listener for the lifetime of the room.
        pendingCallListeners[peerId] = registration
    }

    private val pendingCallListeners = ConcurrentHashMap<String, ListenerRegistration>()

    private fun createOffer(session: PeerSession) {
        session.peerConnection.createOffer(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) {
                session.peerConnection.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        session.callRef.update(
                            mapOf(
                                "offer" to mapOf("type" to "offer", "sdp" to description.description),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).addOnFailureListener { error ->
                            publishError(error.localizedMessage ?: "Falha ao publicar a oferta de áudio.")
                        }
                        listenForRemoteCandidates(session)
                    }
                    override fun onSetFailure(error: String) = publishError(error)
                    override fun onCreateSuccess(description: SessionDescription) = Unit
                    override fun onCreateFailure(error: String) = Unit
                }, description)
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(error: String) = publishError("Falha ao criar oferta WebRTC: $error")
            override fun onSetFailure(error: String) = publishError(error)
        }, MediaConstraints())
    }

    private fun createAnswer(session: PeerSession) {
        session.peerConnection.createAnswer(object : SdpObserver {
            override fun onCreateSuccess(description: SessionDescription) {
                session.peerConnection.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        session.callRef.update(
                            mapOf(
                                "answer" to mapOf("type" to "answer", "sdp" to description.description),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).addOnFailureListener { error ->
                            publishError(error.localizedMessage ?: "Falha ao publicar resposta de áudio.")
                        }
                    }
                    override fun onSetFailure(error: String) = publishError(error)
                    override fun onCreateSuccess(description: SessionDescription) = Unit
                    override fun onCreateFailure(error: String) = Unit
                }, description)
            }
            override fun onSetSuccess() = Unit
            override fun onCreateFailure(error: String) = publishError("Falha ao criar resposta WebRTC: $error")
            override fun onSetFailure(error: String) = publishError(error)
        }, MediaConstraints())
    }

    private fun setRemoteDescription(
        session: PeerSession,
        description: SessionDescription,
        afterSet: (() -> Unit)? = null
    ) {
        session.peerConnection.setRemoteDescription(object : SdpObserver {
            override fun onSetSuccess() {
                session.remoteDescriptionApplied = true
                session.remoteDescriptionReady = true
                session.pendingCandidates.toList().forEach { candidate -> session.peerConnection.addIceCandidate(candidate) }
                session.pendingCandidates.clear()
                afterSet?.invoke()
                publishState()
            }
            override fun onSetFailure(error: String) = publishError("Falha ao configurar áudio remoto: $error")
            override fun onCreateSuccess(description: SessionDescription) = Unit
            override fun onCreateFailure(error: String) = Unit
        }, description)
        listenForRemoteCandidates(session)
    }

    private fun listenForRemoteCandidates(session: PeerSession) {
        if (session.candidateListener != null) return
        val remoteCollection = if (session.isCaller) "calleeCandidates" else "callerCandidates"
        session.candidateListener = session.callRef.collection(remoteCollection)
            .whereEqualTo("senderId", session.peerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "ICE candidate listener failed", error)
                    return@addSnapshotListener
                }
                snapshot?.documentChanges?.forEach { change ->
                    if (!session.seenCandidateIds.add(change.document.id)) return@forEach
                    val data = change.document.data
                    if (data["sessionId"] != session.sessionId) return@forEach
                    val candidate = data["candidate"] as? String ?: return@forEach
                    val ice = IceCandidate(
                        data["sdpMid"] as? String,
                        (data["sdpMLineIndex"] as? Number)?.toInt() ?: 0,
                        candidate
                    )
                    if (session.remoteDescriptionReady) session.peerConnection.addIceCandidate(ice)
                    else session.pendingCandidates.add(ice)
                }
            }
    }

    private fun sendCandidate(
        peerId: String,
        sessionId: String,
        isCaller: Boolean,
        candidate: IceCandidate
    ) {
        val collection = if (isCaller) "callerCandidates" else "calleeCandidates"
        val candidateData = mapOf(
            "senderId" to localUserId,
            "sessionId" to sessionId,
            "candidate" to candidate.sdp,
            "sdpMid" to (candidate.sdpMid ?: ""),
            "sdpMLineIndex" to candidate.sdpMLineIndex,
            "createdAt" to FieldValue.serverTimestamp()
        )
        voiceCalls.document(pairDocumentId(localUserId, peerId))
            .collection(collection)
            .add(candidateData)
            .addOnFailureListener { error ->
                Log.w(TAG, "Unable to publish ICE candidate", error)
            }
    }

    private fun closePeer(peerId: String, removeCallListener: Boolean = true) {
        if (removeCallListener) pendingCallListeners.remove(peerId)?.remove()
        sessions.remove(peerId)?.let { session ->
            session.callListener?.remove()
            session.candidateListener?.remove()
            runCatching { session.peerConnection.close() }
            runCatching { session.peerConnection.dispose() }
        }
        publishState()
    }

    fun close() {
        if (!started && factory == null) return
        started = false
        pendingCallListeners.keys.toList().forEach { pendingCallListeners.remove(it)?.remove() }
        sessions.keys.toList().forEach(::closePeer)
        runCatching { localAudioTrack?.setEnabled(false) }
        runCatching { localAudioTrack?.dispose() }
        runCatching { audioSource?.dispose() }
        runCatching { factory?.dispose() }
        runCatching { audioModule?.release() }
        localAudioTrack = null
        audioSource = null
        factory = null
        audioModule = null
        runCatching {
            audioManager.isSpeakerphoneOn = previousSpeakerState
            audioManager.mode = previousAudioMode
        }
    }

    private fun publishState() {
        val connected = sessions.values.count {
            it.peerConnection.iceConnectionState() == PeerConnection.IceConnectionState.CONNECTED ||
                it.peerConnection.iceConnectionState() == PeerConnection.IceConnectionState.COMPLETED
        }
        mainHandler.post { onStateChanged(connected, sessions.size, null) }
    }

    private fun publishError(message: String) {
        mainHandler.post { onStateChanged(sessions.size, sessions.size, message) }
    }

    private fun pairDocumentId(first: String, second: String): String =
        listOf(first, second).sorted().joinToString("__")

    private companion object {
        const val TAG = "PartyVerseWebRTC"
        val INIT_LOCK = Any()
        @Volatile var initialized = false
    }
}
