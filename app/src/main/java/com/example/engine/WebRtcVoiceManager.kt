package com.example.engine

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.example.model.WebRtcSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.ConcurrentHashMap

/**
 * Real-time P2P WebRTC Voice Chat Manager using Google free STUN servers and
 * Firestore signaling (`/rooms/{roomId}/signals/{signalId}`).
 *
 * Supports:
 * - Global Microphone Mute/Unmute & Speaker Mute/Unmute + Voice Volume scaling
 * - Per-player Incoming Mute (mute player so I don't hear them)
 * - Per-player Outgoing Block (mute my track sent to that specific peer so they don't hear me)
 */
class WebRtcVoiceManager(
    context: Context,
    private val localUid: String,
    private val onSendSignal: (toUid: String, type: String, sdpOrCandidate: String, sdpMid: String, sdpMLineIndex: Int) -> Unit,
    private val onConsumeSignal: (roomId: String, signalId: String) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var factory: PeerConnectionFactory? = null
    private var audioSource: AudioSource? = null
    private val peers = ConcurrentHashMap<String, PeerSession>()
    private val processedSignalIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile private var activeRoomId: String? = null
    @Volatile private var micMuted: Boolean = true
    @Volatile private var speakerMuted: Boolean = false
    @Volatile private var voiceVolume: Double = 1.0
    @Volatile private var mutedIncomingUids: Set<String> = emptySet()
    @Volatile private var blockedOutgoingUids: Set<String> = emptySet()
    @Volatile private var savedAudioMode: Int? = null
    @Volatile private var savedSpeakerOn: Boolean? = null

    private val _connectedPeerCount = MutableStateFlow(0)
    val connectedPeerCount = _connectedPeerCount.asStateFlow()

    private class PeerSession(
        val remoteUid: String,
        val pc: PeerConnection,
        var outgoingTrack: AudioTrack?,
        var remoteTrack: AudioTrack? = null,
        var remoteSet: Boolean = false,
        val pendingRemoteIce: MutableList<IceCandidate> = mutableListOf()
    )

    private fun ensureFactory(): PeerConnectionFactory? {
        factory?.let { return it }
        return runCatching {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
            val adm = JavaAudioDeviceModule.builder(appContext)
                .setUseHardwareAcousticEchoCanceler(true)
                .setUseHardwareNoiseSuppressor(true)
                .createAudioDeviceModule()
            val f = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()
            adm.release()
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            audioSource = f.createAudioSource(constraints)
            factory = f
            f
        }.onFailure {
            Log.w(TAG, "WebRTC PeerConnectionFactory init skipped: ${it.message}")
        }.getOrNull()
    }

    fun joinRoom(roomId: String, remoteMemberUids: List<String>) {
        scope.launch {
            if (activeRoomId != roomId) {
                leaveRoomInternal()
                activeRoomId = roomId
                configureVoiceAudioRouting(true)
            }
            syncPeersInternal(remoteMemberUids)
        }
    }

    fun syncPeers(remoteMemberUids: List<String>) {
        scope.launch {
            syncPeersInternal(remoteMemberUids)
        }
    }

    private fun syncPeersInternal(remoteMemberUids: List<String>) {
        val roomId = activeRoomId ?: return
        val targets = remoteMemberUids.filter { it.isNotBlank() && it != localUid }.toSet()

        // Remove departed peers
        val toRemove = peers.keys.filter { it !in targets }
        toRemove.forEach { uid ->
            peers.remove(uid)?.let { session ->
                runCatching { session.pc.close() }
                runCatching { session.outgoingTrack?.dispose() }
            }
        }

        // Create connections for new peers
        val f = ensureFactory() ?: return
        val src = audioSource ?: return
        for (remoteUid in targets) {
            if (peers.containsKey(remoteUid)) continue
            createPeerSession(roomId, remoteUid, f, src)
        }
        updateConnectedCount()
    }

    private fun createPeerSession(
        roomId: String,
        remoteUid: String,
        f: PeerConnectionFactory,
        src: AudioSource
    ) {
        val rtcConfig = PeerConnection.RTCConfiguration(ICE_SERVERS).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val sessionHolder = arrayOfNulls<PeerSession>(1)
        val pc = f.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}
            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                updateConnectedCount()
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null || activeRoomId != roomId) return
                onSendSignal(
                    remoteUid,
                    "ICE",
                    candidate.sdp,
                    candidate.sdpMid ?: "0",
                    candidate.sdpMLineIndex
                )
            }
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
            override fun onAddStream(stream: MediaStream?) {
                val track = stream?.audioTracks?.firstOrNull() ?: return
                applyRemoteTrackState(remoteUid, track)
                sessionHolder[0]?.remoteTrack = track
            }
            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(dc: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track() as? AudioTrack ?: return
                applyRemoteTrackState(remoteUid, track)
                sessionHolder[0]?.remoteTrack = track
            }
            override fun onTrack(transceiver: RtpTransceiver?) {
                val track = transceiver?.receiver?.track() as? AudioTrack ?: return
                applyRemoteTrackState(remoteUid, track)
                sessionHolder[0]?.remoteTrack = track
            }
        }) ?: return

        val outgoingTrack = f.createAudioTrack("seno_audio_${localUid}_$remoteUid", src).apply {
            setEnabled(!micMuted && remoteUid !in blockedOutgoingUids)
        }
        runCatching { pc.addTrack(outgoingTrack, listOf("seno_stream_$localUid")) }

        val session = PeerSession(
            remoteUid = remoteUid,
            pc = pc,
            outgoingTrack = outgoingTrack
        )
        sessionHolder[0] = session
        peers[remoteUid] = session

        // Deterministic initiator rule prevents offer glare
        if (localUid < remoteUid) {
            val sdpConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            }
            pc.createOffer(object : SimpleSdpObserver("createOffer") {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    if (sdp == null || activeRoomId != roomId) return
                    pc.setLocalDescription(SimpleSdpObserver("setLocalOffer") {
                        onSendSignal(remoteUid, "OFFER", sdp.description, "", 0)
                    }, sdp)
                }
            }, sdpConstraints)
        }
    }

    fun handleIncomingSignals(signals: List<WebRtcSignal>) {
        val roomId = activeRoomId ?: return
        for (sig in signals) {
            if (sig.roomId != roomId || sig.toUid != localUid || sig.fromUid == localUid) continue
            val sigKey = sig.id.ifBlank { "${sig.fromUid}_${sig.type}_${sig.sdpOrCandidate.hashCode()}" }
            if (!processedSignalIds.add(sigKey)) continue

            scope.launch {
                processSignal(roomId, sig)
                if (sig.id.isNotBlank()) {
                    onConsumeSignal(roomId, sig.id)
                }
            }
        }
    }

    private fun processSignal(roomId: String, sig: WebRtcSignal) {
        if (activeRoomId != roomId) return
        val session = peers[sig.fromUid] ?: run {
            val f = ensureFactory() ?: return
            val src = audioSource ?: return
            createPeerSession(roomId, sig.fromUid, f, src)
            peers[sig.fromUid]
        } ?: return

        when (sig.type) {
            "OFFER" -> {
                val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, sig.sdpOrCandidate)
                session.pc.setRemoteDescription(SimpleSdpObserver("setRemoteOffer") {
                    session.remoteSet = true
                    flushPendingIce(session)
                    val sdpConstraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    }
                    session.pc.createAnswer(object : SimpleSdpObserver("createAnswer") {
                        override fun onCreateSuccess(answer: SessionDescription?) {
                            if (answer == null || activeRoomId != roomId) return
                            session.pc.setLocalDescription(SimpleSdpObserver("setLocalAnswer") {
                                onSendSignal(sig.fromUid, "ANSWER", answer.description, "", 0)
                            }, answer)
                        }
                    }, sdpConstraints)
                }, remoteDesc)
            }
            "ANSWER" -> {
                val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, sig.sdpOrCandidate)
                session.pc.setRemoteDescription(SimpleSdpObserver("setRemoteAnswer") {
                    session.remoteSet = true
                    flushPendingIce(session)
                }, remoteDesc)
            }
            "ICE" -> {
                val cand = IceCandidate(sig.sdpMid.ifBlank { "0" }, sig.sdpMLineIndex.coerceAtLeast(0), sig.sdpOrCandidate)
                if (session.remoteSet) {
                    runCatching { session.pc.addIceCandidate(cand) }
                } else {
                    session.pendingRemoteIce += cand
                }
            }
        }
    }

    private fun flushPendingIce(session: PeerSession) {
        val pending = session.pendingRemoteIce.toList()
        session.pendingRemoteIce.clear()
        pending.forEach { cand ->
            runCatching { session.pc.addIceCandidate(cand) }
        }
    }

    fun updateAudioStates(
        micMuted: Boolean,
        speakerMuted: Boolean,
        voiceVolume: Float,
        mutedIncomingUids: Set<String>,
        blockedOutgoingUids: Set<String>
    ) {
        this.micMuted = micMuted
        this.speakerMuted = speakerMuted
        this.voiceVolume = voiceVolume.toDouble().coerceIn(0.0, 2.0)
        this.mutedIncomingUids = mutedIncomingUids
        this.blockedOutgoingUids = blockedOutgoingUids

        peers.forEach { (remoteUid, session) ->
            val allowOutgoing = !micMuted && remoteUid !in blockedOutgoingUids
            runCatching { session.outgoingTrack?.setEnabled(allowOutgoing) }
            session.remoteTrack?.let { applyRemoteTrackState(remoteUid, it) }
        }
    }

    private fun applyRemoteTrackState(remoteUid: String, track: AudioTrack) {
        val allowIncoming = !speakerMuted && remoteUid !in mutedIncomingUids
        runCatching {
            track.setEnabled(allowIncoming)
            track.setVolume(if (allowIncoming) voiceVolume else 0.0)
        }
    }

    private fun updateConnectedCount() {
        val active = peers.values.count {
            val state = it.pc.iceConnectionState()
            state == PeerConnection.IceConnectionState.CONNECTED ||
                state == PeerConnection.IceConnectionState.COMPLETED
        }
        _connectedPeerCount.value = active
    }

    private fun configureVoiceAudioRouting(active: Boolean) {
        val am = audioManager ?: return
        runCatching {
            if (active) {
                if (savedAudioMode == null) savedAudioMode = am.mode
                if (savedSpeakerOn == null) savedSpeakerOn = am.isSpeakerphoneOn
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = true
            } else {
                savedAudioMode?.let { am.mode = it }
                savedSpeakerOn?.let { am.isSpeakerphoneOn = it }
                savedAudioMode = null
                savedSpeakerOn = null
            }
        }
    }

    fun leaveRoom() {
        scope.launch {
            leaveRoomInternal()
        }
    }

    private fun leaveRoomInternal() {
        activeRoomId = null
        processedSignalIds.clear()
        peers.values.forEach { session ->
            runCatching { session.pc.close() }
            runCatching { session.outgoingTrack?.dispose() }
        }
        peers.clear()
        _connectedPeerCount.value = 0
        configureVoiceAudioRouting(false)
    }

    fun release() {
        scope.launch {
            leaveRoomInternal()
            runCatching { audioSource?.dispose() }
            runCatching { factory?.dispose() }
            audioSource = null
            factory = null
            scope.cancel()
        }
    }

    private open class SimpleSdpObserver(
        private val label: String,
        private val onSet: (() -> Unit)? = null
    ) : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) {}
        override fun onSetSuccess() {
            onSet?.invoke()
        }
        override fun onCreateFailure(error: String?) {
            Log.w(TAG, "$label create failed: $error")
        }
        override fun onSetFailure(error: String?) {
            Log.w(TAG, "$label set failed: $error")
        }
    }

    companion object {
        private const val TAG = "WebRtcVoiceManager"
        private val ICE_SERVERS = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        )
    }
}
