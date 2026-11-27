package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.data.SenoRepository
import com.example.data.SettingsRepository
import com.example.engine.MatchSummary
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
import com.example.model.RoomEvent
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.StoreItem
import com.example.model.StoreTransaction
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
    val dungeonStage: Int? = null,
    val isFiringRange: Boolean = false,
    val isOnlineRoom: Boolean = false,
    val roomId: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SenoViewModel(
    private val repository: SenoRepository,
    private val settingsRepo: SettingsRepository,
    val currentUserId: String,
    private val displayName: String?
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

    val settings: StateFlow<GameSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profileState: StateFlow<UiState<UserProfile?>> = wrapFirestoreFlow(
        repository.observeUserProfile(currentUserId),
        "Failed to load profile"
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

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

    private var syncJob: kotlinx.coroutines.Job? = null
    private var lastObservedRoomId: String? = null

    init {
        retryProfileSetup()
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

    fun selectCharacter(characterId: CharacterId) {
        viewModelScope.launch {
            repository.selectCharacter(currentUserId, characterId.name).onFailure {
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

    fun purchaseOrEquipItem(profile: UserProfile, item: StoreItem) {
        viewModelScope.launch {
            repository.purchaseOrEquipStoreItem(currentUserId, profile, item).onSuccess {
                _toastMessage.value = item.nameEn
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
        viewModelScope.launch {
            repository.createRoom(profile, _selectedMode.value, _selectedMapId.value, publicRoom)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun joinRoomByCode(profile: UserProfile, code: String) {
        viewModelScope.launch {
            repository.joinRoomByCode(profile, code)
                .onSuccess { roomId -> _activeRoomId.value = roomId }
                .onFailure { _toastMessage.value = it.localizedMessage }
        }
    }

    fun joinPublicRoom(profile: UserProfile, room: MultiplayerRoom) {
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
        _activeMatch.value = ActiveMatchConfig(
            mode = _selectedMode.value,
            mapId = _selectedMapId.value,
            characterId = charId,
            outfitId = profile.selectedOutfit,
            weaponSkinId = profile.selectedWeaponSkin,
            dungeonStage = if (_selectedMode.value == GameModeId.DUNGEON_COOP) _selectedDungeonStage.value else null,
            isFiringRange = firingRange,
            isOnlineRoom = false,
            roomId = null
        )
    }

    fun enterOnlineMatchFromRoom(profile: UserProfile, room: MultiplayerRoom) {
        val mode = enumValues<GameModeId>().firstOrNull { it.wireKey == room.mode } ?: GameModeId.BATTLE_ROYALE
        val charId = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
        _activeMatch.value = ActiveMatchConfig(
            mode = mode,
            mapId = room.mapId,
            characterId = charId,
            outfitId = profile.selectedOutfit,
            weaponSkinId = profile.selectedWeaponSkin,
            dungeonStage = if (mode == GameModeId.DUNGEON_COOP) _selectedDungeonStage.value else null,
            isFiringRange = false,
            isOnlineRoom = true,
            roomId = room.id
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
        if (syncJob?.isActive == true) return
        syncJob = viewModelScope.launch {
            repository.syncLocalPlayerInRoom(roomId, x, y, vx, vy, aimAngle, animState, facingRight, hp, armor, weaponId, kills, deaths, alive)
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
        if (room != null && room.hostId == currentUserId && room.status != "FINISHED") {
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
    fun setSfxEnabled(b: Boolean) = viewModelScope.launch { settingsRepo.setSfxEnabled(b) }
    fun setMusicEnabled(b: Boolean) = viewModelScope.launch { settingsRepo.setMusicEnabled(b) }
    fun setBloodVfx(v: Float) = viewModelScope.launch { settingsRepo.setBloodVfxIntensity(v) }
}
