package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.HudButtonOverride
import com.example.data.HudControlId
import com.example.data.HudLayoutPreset
import com.example.data.NetworkPresenceMonitor
import com.example.data.SenoRepository
import com.example.data.SettingsRepository
import com.example.engine.MatchSummary
import com.example.engine.RealtimePresenceManager
import com.example.engine.SenoVoiceEngine
import com.example.engine.WebRtcVoiceManager
import com.example.i18n.AppLanguage
import com.example.model.CharacterId
import com.example.model.FriendEntry
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.GlobalChatMessage
import com.example.model.LeaderboardEntry
import com.example.model.MatchHistoryRecord
import com.example.model.MissionProgress
import com.example.model.MultiplayerRoom
import com.example.model.PresenceEntry
import com.example.model.RoomEvent
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.RoomVoicePacket
import com.example.model.StoreItem
import com.example.model.StoreTransaction
import com.example.model.UserProfile
import com.example.model.WeaponDef
import com.example.model.WebRtcSignal
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveMatchConfig(
    val mode: GameModeId,
    val mapId: String,
    val characterId: CharacterId,
    val outfitId: String,
    val weaponSkinId: String,
    val equippedWeapons: List<String> = GameCatalog.starterWeapons,
    val dungeonStage: Int? = null,
    val isFiringRange: Boolean = false,
    val isOnlineRoom: Boolean = false,
    val roomId: String? = null,
    val replayNonce: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class SenoViewModel(
    private val repository: SenoRepository,
    private val settingsRepo: SettingsRepository,
    val currentUserId: String,
    private val displayName: String?,
    private val networkMonitor: NetworkPresenceMonitor? = null,
    appContext: Context? = null
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(GameModeId.DUNGEON_COOP)
    val selectedMode = _selectedMode.asStateFlow()

    private val _selectedMapId = MutableStateFlow(GameCatalog.maps.first().id)
    val selectedMapId = _selectedMapId.asStateFlow()

    private val _selectedDungeonStage = MutableStateFlow(1)
    val selectedDungeonStage = _selectedDungeonStage.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId = _activeRoomId.asStateFlow()

    private val _activeMatch = MutableStateFlow<ActiveMatchConfig?>(null)
    val activeMatch = _activeMatch.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage = _toastMessage.asStateFlow()

    private val _connectionLostNotice = MutableStateFlow(false)
    val connectionLostNotice = _connectionLostNotice.asStateFlow()

    private val _micMuted = MutableStateFlow(true)
    val micMuted = _micMuted.asStateFlow()

    private val _speakerMuted = MutableStateFlow(false)
    val speakerMuted = _speakerMuted.asStateFlow()

    private val _localSpeaking = MutableStateFlow(false)

    private val _mutedSpeakerUids = MutableStateFlow<Set<String>>(emptySet())
    val mutedSpeakerUids = _mutedSpeakerUids.asStateFlow()

    private val _blockedForListenerUids = MutableStateFlow<Set<String>>(emptySet())
    val blockedForListenerUids = _blockedForListenerUids.asStateFlow()

    private val _isForeground = MutableStateFlow(true)
    private val _fallbackNetwork = MutableStateFlow(true)

    val isNetworkConnected: StateFlow<Boolean> =
        networkMonitor?.isNetworkConnected ?: _fallbackNetwork.asStateFlow()

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profileState: StateFlow<UiState<UserProfile?>> = wrapFirestoreFlow(
        repository.observeUserProfile(currentUserId),
        "Failed to load profile"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val rtdbPresence = RealtimePresenceManager()

    val presenceMap: StateFlow<Map<String, PresenceEntry>> = combine(
        repository.observePresenceMap().catch { emit(emptyMap()) },
        rtdbPresence.observeRtdbPresenceMap().catch { emit(emptyMap()) }
    ) { fsMap, rtdbMap ->
        fsMap + rtdbMap
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val matchHistory: StateFlow<List<MatchHistoryRecord>> = repository.observeMatchHistory(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<StoreTransaction>> = repository.observeTransactions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val missions: StateFlow<List<MissionProgress>> = repository.observeMissions(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val friends: StateFlow<List<FriendEntry>> = repository.observeFriends(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val leaderboard: StateFlow<List<LeaderboardEntry>> = repository.observeLeaderboard()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val waitingRooms: StateFlow<List<MultiplayerRoom>> = repository.observeWaitingRooms()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val globalChat: StateFlow<List<GlobalChatMessage>> = repository.observeGlobalChat()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currentRoom: StateFlow<MultiplayerRoom?> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(null) else repository.observeRoom(rid) }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomPlayers: StateFlow<List<RoomPlayer>> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(emptyList()) else repository.observeRoomPlayers(rid) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomMessages: StateFlow<List<RoomMessage>> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(emptyList()) else repository.observeRoomMessages(rid) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomEvents: StateFlow<List<RoomEvent>> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(emptyList()) else repository.observeRoomEvents(rid) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomVoicePackets: StateFlow<List<RoomVoicePacket>> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(emptyList()) else repository.observeRoomVoice(rid) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val roomSignals: StateFlow<List<WebRtcSignal>> = _activeRoomId
        .flatMapLatest { rid -> if (rid == null) flowOf(emptyList()) else repository.observeWebRtcSignals(rid) }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val webRtcVoice: WebRtcVoiceManager? = appContext?.let { ctx ->
        WebRtcVoiceManager(
            context = ctx.applicationContext,
            localUid = currentUserId,
            onSendSignal = { toUid, type, sdpOrCandidate, sdpMid, sdpMLineIndex ->
                val rid = _activeRoomId.value ?: return@WebRtcVoiceManager
                viewModelScope.launch {
                    repository.sendWebRtcSignal(rid, toUid, type, sdpOrCandidate, sdpMid, sdpMLineIndex)
                }
            },
            onConsumeSignal = { rid, signalId ->
                viewModelScope.launch {
                    repository.deleteWebRtcSignal(rid, signalId)
                }
            }
        )
    }

    val webrtcConnectedPeers: StateFlow<Int> =
        webRtcVoice?.connectedPeerCount ?: MutableStateFlow(0).asStateFlow()

    val speakingUids: StateFlow<Set<String>> = combine(
        roomVoicePackets,
        _micMuted,
        _localSpeaking
    ) { packets, micMutedNow, localSpk ->
        val active = packets.filter {
            it.speakerUid != currentUserId &&
                it.speaking &&
                !it.micMuted &&
                currentUserId !in it.blockedListenerUids
        }.map { it.speakerUid }.toMutableSet()
        if (!micMutedNow && localSpk) {
            active += currentUserId
        }
        active
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    private val voiceEngine = SenoVoiceEngine(
        localUid = currentUserId,
        onLocalVoiceFrame = { speaking, audioB64, seq ->
            val roomId = _activeRoomId.value ?: return@SenoVoiceEngine
            if (_micMuted.value || !_isForeground.value) {
                _localSpeaking.value = false
                return@SenoVoiceEngine
            }
            val otherPlayerUids = roomPlayers.value.map { it.playerUid }.filter { it != currentUserId }
            val blockedSet = _blockedForListenerUids.value
            val everyoneBlocked = otherPlayerUids.isNotEmpty() && otherPlayerUids.all { it in blockedSet }
            val effectiveSpeaking = speaking && !everyoneBlocked
            // Avoid redundant AudioTrack bandwidth when WebRTC P2P is already connected to peers
            val effectiveAudio = if (effectiveSpeaking && (webRtcVoice == null || webrtcConnectedPeers.value == 0)) audioB64 else ""
            _localSpeaking.value = effectiveSpeaking
            val profile = (profileState.value as? UiState.Success)?.data
            val callsign = profile?.callsign ?: displayName ?: "SEDO_Ops"
            val team = roomPlayers.value.firstOrNull { it.playerUid == currentUserId }?.team ?: "SOLO"
            viewModelScope.launch {
                repository.publishVoicePacket(
                    roomId = roomId,
                    callsign = callsign,
                    team = team,
                    speaking = effectiveSpeaking,
                    micMuted = false,
                    seq = seq,
                    audioB64 = effectiveAudio,
                    blockedListenerUids = blockedSet.toList()
                )
            }
        },
        onCaptureError = { err ->
            _micMuted.value = true
            _localSpeaking.value = false
            _toastMessage.value = err
        }
    )

    private data class PendingPlayerSync(
        val roomId: String,
        val outfitId: String,
        val weaponSkinId: String,
        val x: Double,
        val y: Double,
        val vx: Double,
        val vy: Double,
        val aimAngle: Double,
        val animState: String,
        val facingRight: Boolean,
        val hp: Long,
        val armor: Long,
        val weaponId: String,
        val kills: Long,
        val deaths: Long,
        val alive: Boolean
    )

    private var syncJob: kotlinx.coroutines.Job? = null
    private var pendingPlayerSync: PendingPlayerSync? = null
    private var lastSentPlayerSync: PendingPlayerSync? = null
    private var lastSentSyncTimeMs: Long = 0L
    private var lastObservedRoomId: String? = null

    init {
        viewModelScope.launch {
            runCatching {
                val initialSettings = settingsRepo.settingsFlow.first()
                enumValues<GameModeId>().firstOrNull { it.wireKey == initialSettings.preferredMode }?.let {
                    _selectedMode.value = it
                }
                if (GameCatalog.maps.any { it.id == initialSettings.preferredMapId }) {
                    _selectedMapId.value = initialSettings.preferredMapId
                }
            }
        }
        retryProfileSetup()

        // Monitor room membership & host closing
        viewModelScope.launch {
            currentRoom.collect { room ->
                val activeId = _activeRoomId.value
                if (activeId == null) {
                    lastObservedRoomId = null
                } else if (room != null) {
                    lastObservedRoomId = room.id
                    if (currentUserId !in room.memberUids) {
                        _activeRoomId.value = null
                        lastObservedRoomId = null
                        _toastMessage.value = "Removed from room"
                    }
                } else if (lastObservedRoomId == activeId) {
                    _activeRoomId.value = null
                    lastObservedRoomId = null
                    _toastMessage.value = "Room closed by host"
                }
            }
        }

        // Sync genuine online/offline presence whenever connectivity, foreground, profile, or match status changes
        viewModelScope.launch {
            combine(
                isNetworkConnected,
                _isForeground,
                _activeMatch,
                profileState
            ) { connected, fg, match, pState ->
                val profile = (pState as? UiState.Success)?.data
                val callsign = profile?.callsign ?: displayName ?: "SEDO_Ops"
                val status = when {
                    !connected || !fg -> "OFFLINE"
                    match?.isOnlineRoom == true -> "IN_MATCH"
                    else -> "ONLINE"
                }
                Triple(connected && fg, callsign, status)
            }.collect { (online, callsign, status) ->
                if (!isNetworkConnected.value && (_activeRoomId.value != null || _activeMatch.value?.isOnlineRoom == true)) {
                    _connectionLostNotice.value = true
                }
                if (online) {
                    rtdbPresence.bindUserPresence(currentUserId, callsign, true, status)
                    repository.updatePresence(currentUserId, callsign, true, status)
                } else if (isNetworkConnected.value) {
                    // App moved to background while internet still works -> mark OFFLINE immediately
                    rtdbPresence.bindUserPresence(currentUserId, callsign, false, "OFFLINE")
                    repository.updatePresence(currentUserId, callsign, false, "OFFLINE")
                }
            }
        }

        // Reset & synchronize WebRTC P2P + voice playback/capture lifecycle with active room and app foreground
        viewModelScope.launch {
            combine(_activeRoomId, roomPlayers) { rid, players ->
                rid to players.map { it.playerUid }
            }.collect { (rid, uids) ->
                if (rid == null) {
                    _micMuted.value = true
                    _speakerMuted.value = false
                    _localSpeaking.value = false
                    _mutedSpeakerUids.value = emptySet()
                    _blockedForListenerUids.value = emptySet()
                    voiceEngine.setSpeakerMuted(false)
                    voiceEngine.stopMicrophoneCapture()
                    voiceEngine.resetPlaybackHistory()
                    webRtcVoice?.leaveRoom()
                } else {
                    webRtcVoice?.joinRoom(rid, uids)
                }
            }
        }

        viewModelScope.launch {
            roomSignals.collect { sigs ->
                if (sigs.isNotEmpty()) {
                    webRtcVoice?.handleIncomingSignals(sigs)
                }
            }
        }

        viewModelScope.launch {
            combine(
                _micMuted,
                _speakerMuted,
                settings.map { it.voiceVolume },
                _mutedSpeakerUids,
                _blockedForListenerUids
            ) { micOff, spkOff, vol, mutedIn, blockedOut ->
                Triple(micOff to spkOff, vol, mutedIn to blockedOut)
            }.collect { (flags, vol, filters) ->
                webRtcVoice?.updateAudioStates(
                    micMuted = flags.first || !_isForeground.value,
                    speakerMuted = flags.second || !_isForeground.value,
                    voiceVolume = vol,
                    mutedIncomingUids = filters.first,
                    blockedOutgoingUids = filters.second
                )
            }
        }

        viewModelScope.launch {
            combine(
                combine(roomVoicePackets, _mutedSpeakerUids, _speakerMuted) { packets, mutedSpeakers, speakerOff ->
                    Triple(packets, mutedSpeakers, speakerOff)
                },
                combine(_activeRoomId, _isForeground, webrtcConnectedPeers) { rid, fg, peerCount ->
                    Triple(rid, fg, peerCount)
                }
            ) { (packets, mutedSpeakers, speakerOff), (rid, fg, peerCount) ->
                val shouldPlay = !speakerOff && rid != null && fg && (webRtcVoice == null || peerCount == 0)
                Triple(packets, mutedSpeakers, shouldPlay)
            }.collect { (packets, mutedSpeakers, shouldPlay) ->
                if (shouldPlay) {
                    voiceEngine.playIncomingPackets(packets, mutedSpeakers)
                }
            }
        }

        // Periodic presence heartbeat (every 20s) while online and foregrounded
        viewModelScope.launch {
            while (true) {
                delay(20_000L)
                if (isNetworkConnected.value && _isForeground.value) {
                    val profile = (profileState.value as? UiState.Success)?.data
                    val callsign = profile?.callsign ?: displayName ?: "SEDO_Ops"
                    val status = if (_activeMatch.value?.isOnlineRoom == true) "IN_MATCH" else "ONLINE"
                    repository.updatePresence(currentUserId, callsign, true, status)
                }
            }
        }
    }

    fun onAppForegroundChanged(foreground: Boolean) {
        _isForeground.value = foreground
        if (!foreground) {
            _localSpeaking.value = false
            voiceEngine.stopMicrophoneCapture()
            voiceEngine.setSpeakerMuted(true)
        } else {
            voiceEngine.setSpeakerMuted(_speakerMuted.value)
            if (!_micMuted.value && _activeRoomId.value != null) {
                voiceEngine.startMicrophoneCapture()
            }
        }
    }

    fun setMicEnabled(enabled: Boolean, profile: UserProfile?) {
        val roomId = _activeRoomId.value
        val muted = !enabled || roomId == null
        _micMuted.value = muted
        _localSpeaking.value = false
        if (muted) {
            voiceEngine.stopMicrophoneCapture()
        } else {
            voiceEngine.startMicrophoneCapture()
        }
        if (roomId != null) {
            val callsign = profile?.callsign ?: displayName ?: "SEDO_Ops"
            val team = roomPlayers.value.firstOrNull { it.playerUid == currentUserId }?.team ?: "SOLO"
            viewModelScope.launch {
                repository.publishVoicePacket(
                    roomId = roomId,
                    callsign = callsign,
                    team = team,
                    speaking = false,
                    micMuted = muted,
                    seq = voiceEngine.nextSequence(),
                    audioB64 = "",
                    blockedListenerUids = _blockedForListenerUids.value.toList()
                )
            }
        }
    }

    fun toggleSpeakerMute() {
        val nextMuted = !_speakerMuted.value
        _speakerMuted.value = nextMuted
        voiceEngine.setSpeakerMuted(nextMuted)
    }

    fun toggleMuteIncomingPlayer(targetUid: String) {
        val current = _mutedSpeakerUids.value
        _mutedSpeakerUids.value = if (targetUid in current) current - targetUid else current + targetUid
    }

    fun toggleBlockOutgoingToPlayer(targetUid: String, profile: UserProfile?) {
        val current = _blockedForListenerUids.value
        val updated = if (targetUid in current) current - targetUid else current + targetUid
        _blockedForListenerUids.value = updated
        val roomId = _activeRoomId.value ?: return
        val callsign = profile?.callsign ?: displayName ?: "SEDO_Ops"
        val team = roomPlayers.value.firstOrNull { it.playerUid == currentUserId }?.team ?: "SOLO"
        viewModelScope.launch {
            repository.publishVoicePacket(
                roomId = roomId,
                callsign = callsign,
                team = team,
                speaking = false,
                micMuted = _micMuted.value,
                seq = voiceEngine.nextSequence(),
                audioB64 = "",
                blockedListenerUids = updated.toList()
            )
        }
    }

    fun dismissConnectionNotice() {
        _connectionLostNotice.value = false
    }

    override fun onCleared() {
        super.onCleared()
        val callsign = (profileState.value as? UiState.Success)?.data?.callsign ?: displayName
        rtdbPresence.release(currentUserId, callsign)
        webRtcVoice?.release()
        voiceEngine.release()
        networkMonitor?.release()
    }

    fun retryProfileSetup() {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    private fun <T> wrapFirestoreFlow(flow: Flow<T>, fallbackError: String): Flow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("SenoVM", fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectMode(mode: GameModeId) {
        _selectedMode.value = mode
        if (mode == GameModeId.DUNGEON_COOP) {
            val stage = GameCatalog.stageByNumber(_selectedDungeonStage.value)
            _selectedMapId.value = stage.mapId
        }
    }

    fun selectMap(mapId: String) {
        _selectedMapId.value = mapId
    }

    fun selectDungeonStage(stageNum: Int) {
        _selectedDungeonStage.value = stageNum.coerceIn(1, 10)
        _selectedMapId.value = GameCatalog.stageByNumber(_selectedDungeonStage.value).mapId
    }

    fun selectInitialCharacter(characterId: CharacterId, outfitId: String? = null) {
        viewModelScope.launch {
            repository.selectInitialCharacter(currentUserId, characterId.name, outfitId).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun selectCharacter(characterId: CharacterId, profile: UserProfile? = null) {
        viewModelScope.launch {
            repository.selectCharacter(currentUserId, characterId.name, profile).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun updateCallsign(name: String) {
        viewModelScope.launch {
            repository.updateCallsign(currentUserId, name).onSuccess {
                _toastMessage.value = "Callsign updated"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun claimDailyReward(profile: UserProfile) {
        viewModelScope.launch {
            repository.claimDailyReward(currentUserId, profile).onSuccess { coins ->
                _toastMessage.value = "+$coins Coins claimed!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun spinDailyWheel(profile: UserProfile, coinsWon: Int, xpWon: Int) {
        viewModelScope.launch {
            repository.claimWheelSpin(currentUserId, profile, coinsWon, xpWon).onSuccess { coins ->
                _toastMessage.value = "+$coins Coins • +$xpWon XP"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun purchaseOrEquipItem(profile: UserProfile, item: StoreItem) {
        viewModelScope.launch {
            repository.purchaseOrEquipStoreItem(currentUserId, profile, item).onSuccess {
                _toastMessage.value = item.nameEn
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun equipOwnedCosmetic(profile: UserProfile, item: StoreItem) {
        viewModelScope.launch {
            repository.equipOwnedCosmetic(currentUserId, profile, item).onSuccess {
                _toastMessage.value = item.nameEn
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun purchaseOrEquipWeapon(profile: UserProfile, weapon: WeaponDef) {
        viewModelScope.launch {
            repository.purchaseOrEquipWeapon(currentUserId, profile, weapon).onSuccess {
                _toastMessage.value = weapon.nameEn
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun saveWardrobeSelection(
        profile: UserProfile,
        characterId: CharacterId,
        outfitId: String,
        weaponSkinId: String,
        equippedWeapons: List<String>
    ) {
        viewModelScope.launch {
            repository.saveWardrobeSelection(
                userId = currentUserId,
                profile = profile,
                characterId = characterId.name,
                outfitId = outfitId,
                weaponSkinId = weaponSkinId,
                equippedWeapons = equippedWeapons
            ).onSuccess {
                _toastMessage.value = "Loadout saved"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun claimMission(profile: UserProfile, mission: MissionProgress) {
        viewModelScope.launch {
            repository.claimMissionReward(currentUserId, profile, mission).onSuccess {
                _toastMessage.value = "+${mission.rewardCoins} Coins!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun addFriend(input: String) {
        viewModelScope.launch {
            repository.addFriend(currentUserId, input).onSuccess {
                _toastMessage.value = "Operative added to Friends"
            }.onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun removeFriend(friendId: String) {
        viewModelScope.launch {
            repository.removeFriend(currentUserId, friendId)
        }
    }

    fun sendGlobalMessage(profile: UserProfile, text: String) {
        viewModelScope.launch {
            repository.sendGlobalChat(profile, text).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun createMultiplayerRoom(profile: UserProfile, publicRoom: Boolean) {
        if (!isNetworkConnected.value) {
            _toastMessage.value = "No internet connection"
            return
        }
        viewModelScope.launch {
            repository.createRoom(profile, _selectedMode.value, _selectedMapId.value, publicRoom)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun quickMatchOnline(profile: UserProfile) {
        if (!isNetworkConnected.value) {
            _toastMessage.value = "No internet connection"
            return
        }
        viewModelScope.launch {
            repository.findOrCreateQuickMatchRoom(profile, _selectedMode.value, _selectedMapId.value)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun joinRoomByCode(profile: UserProfile, code: String) {
        if (!isNetworkConnected.value) {
            _toastMessage.value = "No internet connection"
            return
        }
        viewModelScope.launch {
            repository.joinRoomByCode(profile, code)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun joinPublicRoom(profile: UserProfile, room: MultiplayerRoom) {
        if (!isNetworkConnected.value) {
            _toastMessage.value = "No internet connection"
            return
        }
        viewModelScope.launch {
            repository.joinExistingRoom(currentUserId, profile, room.id, room)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun leaveCurrentRoom(room: MultiplayerRoom) {
        viewModelScope.launch {
            repository.leaveRoom(room)
            _activeRoomId.value = null
        }
    }

    fun toggleReady(roomId: String, currentReady: Boolean) {
        viewModelScope.launch {
            repository.togglePlayerReady(roomId, currentReady)
        }
    }

    fun kickPlayer(room: MultiplayerRoom, targetUid: String) {
        viewModelScope.launch {
            repository.kickPlayer(room, targetUid)
        }
    }

    fun startOnlineRoomMatch(room: MultiplayerRoom) {
        viewModelScope.launch {
            repository.startRoomMatch(room).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun sendRoomMessage(roomId: String, senderName: String, channel: String, text: String) {
        viewModelScope.launch {
            repository.sendRoomMessage(roomId, senderName, channel, text).onFailure {
                _toastMessage.value = it.localizedMessage
            }
        }
    }

    fun launchOfflineMatch(profile: UserProfile, firingRange: Boolean = false) {
        val charId = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
        val loadout = profile.equippedWeapons.ifEmpty { GameCatalog.starterWeapons }
        _activeMatch.value = ActiveMatchConfig(
            mode = _selectedMode.value,
            mapId = _selectedMapId.value,
            characterId = charId,
            outfitId = profile.selectedOutfit,
            weaponSkinId = profile.selectedWeaponSkin,
            equippedWeapons = loadout,
            dungeonStage = if (_selectedMode.value == GameModeId.DUNGEON_COOP) _selectedDungeonStage.value else null,
            isFiringRange = firingRange,
            isOnlineRoom = false,
            roomId = null
        )
    }

    fun enterOnlineMatchFromRoom(profile: UserProfile, room: MultiplayerRoom) {
        val mode = enumValues<GameModeId>().firstOrNull { it.wireKey == room.mode } ?: GameModeId.BATTLE_ROYALE
        val charId = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
        val loadout = profile.equippedWeapons.ifEmpty { GameCatalog.starterWeapons }
        _activeMatch.value = ActiveMatchConfig(
            mode = mode,
            mapId = room.mapId,
            characterId = charId,
            outfitId = profile.selectedOutfit,
            weaponSkinId = profile.selectedWeaponSkin,
            equippedWeapons = loadout,
            dungeonStage = if (mode == GameModeId.DUNGEON_COOP) _selectedDungeonStage.value else null,
            isFiringRange = false,
            isOnlineRoom = true,
            roomId = room.id
        )
    }

    fun replayMatch(profile: UserProfile?, config: ActiveMatchConfig) {
        val charId = when (profile?.selectedCharacter) {
            "MNO" -> CharacterId.MNO
            "SEDO" -> CharacterId.SEDO
            else -> config.characterId
        }
        val loadout = profile?.equippedWeapons?.takeIf { it.isNotEmpty() } ?: config.equippedWeapons
        _activeMatch.value = config.copy(
            characterId = charId,
            outfitId = profile?.selectedOutfit ?: config.outfitId,
            weaponSkinId = profile?.selectedWeaponSkin ?: config.weaponSkinId,
            equippedWeapons = loadout,
            replayNonce = config.replayNonce + 1
        )
    }

    fun onMatchFinished(profile: UserProfile?, config: ActiveMatchConfig, summary: MatchSummary) {
        if (profile != null && !config.isFiringRange) {
            viewModelScope.launch {
                repository.recordMatchOutcome(
                    userId = currentUserId,
                    profile = profile,
                    mode = config.mode.wireKey,
                    mapId = config.mapId,
                    characterId = config.characterId.name,
                    kills = summary.kills,
                    deaths = summary.deaths,
                    damageDealt = summary.damageDealt,
                    coinsEarned = summary.coinsEarned,
                    xpEarned = summary.xpEarned,
                    outcome = summary.outcome,
                    durationSeconds = summary.durationSeconds,
                    clearedDungeonStage = summary.dungeonStage
                )
            }
        }
    }

    fun exitActiveMatch() {
        _activeMatch.value = null
    }

    fun syncPlayerState(
        roomId: String,
        outfitId: String,
        weaponSkinId: String,
        x: Double,
        y: Double,
        vx: Double,
        vy: Double,
        aimAngle: Double,
        animState: String,
        facingRight: Boolean,
        hp: Long,
        armor: Long,
        weaponId: String,
        kills: Long,
        deaths: Long,
        alive: Boolean
    ) {
        val next = PendingPlayerSync(
            roomId = roomId,
            outfitId = outfitId,
            weaponSkinId = weaponSkinId,
            x = kotlin.math.round(x * 10.0) / 10.0,
            y = kotlin.math.round(y * 10.0) / 10.0,
            vx = kotlin.math.round(vx * 10.0) / 10.0,
            vy = kotlin.math.round(vy * 10.0) / 10.0,
            aimAngle = kotlin.math.round(aimAngle * 100.0) / 100.0,
            animState = animState,
            facingRight = facingRight,
            hp = hp,
            armor = armor,
            weaponId = weaponId,
            kills = kills,
            deaths = deaths,
            alive = alive
        )
        val nowMs = System.currentTimeMillis()
        val prev = lastSentPlayerSync
        if (prev == next && (nowMs - lastSentSyncTimeMs) < 420L) {
            return
        }
        pendingPlayerSync = next
        if (syncJob?.isActive == true) return

        syncJob = viewModelScope.launch {
            while (true) {
                val payload = pendingPlayerSync ?: break
                pendingPlayerSync = null
                lastSentPlayerSync = payload
                lastSentSyncTimeMs = System.currentTimeMillis()
                repository.syncLocalPlayerInRoom(
                    roomId = payload.roomId,
                    outfitId = payload.outfitId,
                    weaponSkinId = payload.weaponSkinId,
                    online = isNetworkConnected.value,
                    x = payload.x,
                    y = payload.y,
                    vx = payload.vx,
                    vy = payload.vy,
                    aimAngle = payload.aimAngle,
                    animState = payload.animState,
                    facingRight = payload.facingRight,
                    hp = payload.hp,
                    armor = payload.armor,
                    weaponId = payload.weaponId,
                    kills = payload.kills,
                    deaths = payload.deaths,
                    alive = payload.alive
                )
            }
        }
    }

    fun broadcastShot(roomId: String, x: Double, y: Double, dx: Double, dy: Double, weaponId: String) {
        viewModelScope.launch {
            repository.broadcastRoomEvent(roomId, "SHOT", x, y, dx, dy, weaponId, 0L, "")
        }
    }

    fun broadcastHit(roomId: String, targetUid: String, damage: Int, weaponId: String) {
        viewModelScope.launch {
            repository.broadcastRoomEvent(roomId, "HIT", 0.0, 0.0, 0.0, 0.0, weaponId, damage.toLong(), targetUid)
        }
    }

    fun broadcastEliminate(roomId: String, killerUid: String) {
        viewModelScope.launch {
            repository.broadcastRoomEvent(roomId, "ELIMINATE", 0.0, 0.0, 0.0, 0.0, "kestrel_ar", 0L, killerUid)
        }
    }

    fun finishOnlineRoom(roomId: String, winnerId: String) {
        val room = currentRoom.value
        if (room != null && room.status == "IN_PROGRESS" && currentUserId in room.memberUids) {
            viewModelScope.launch {
                repository.finishOnlineRoom(roomId, winnerId)
            }
        }
    }

    // Settings mutations
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setGraphicsQuality(q: GraphicsQuality) = viewModelScope.launch { settingsRepo.setGraphicsQuality(q) }
    fun setControlHandedness(h: ControlHandedness) = viewModelScope.launch { settingsRepo.setControlHandedness(h) }
    fun setJoystickSensitivity(v: Float) = viewModelScope.launch { settingsRepo.setJoystickSensitivity(v) }
    fun setControlOpacity(v: Float) = viewModelScope.launch { settingsRepo.setControlOpacity(v) }
    fun setControlScale(v: Float) = viewModelScope.launch { settingsRepo.setControlScale(v) }
    fun setControlLayoutPreset(preset: HudLayoutPreset) = viewModelScope.launch { settingsRepo.setControlLayoutPreset(preset) }
    fun setHudOverrides(map: Map<HudControlId, HudButtonOverride>) = viewModelScope.launch { settingsRepo.setHudOverrides(map) }
    fun resetHudOverrides() = viewModelScope.launch { settingsRepo.resetHudOverrides() }
    fun setSfxEnabled(b: Boolean) = viewModelScope.launch { settingsRepo.setSfxEnabled(b) }
    fun setMusicEnabled(b: Boolean) = viewModelScope.launch { settingsRepo.setMusicEnabled(b) }
    fun setBloodVfx(v: Float) = viewModelScope.launch { settingsRepo.setBloodVfxIntensity(v) }
    fun setVoiceVolume(v: Float) = viewModelScope.launch { settingsRepo.setVoiceVolume(v) }
    fun setAimAssist(b: Boolean) = viewModelScope.launch { settingsRepo.setAimAssist(b) }
    fun setCameraSmoothing(v: Float) = viewModelScope.launch { settingsRepo.setCameraSmoothing(v) }
}
