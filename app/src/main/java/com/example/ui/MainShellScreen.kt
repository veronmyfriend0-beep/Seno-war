package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.signOut
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoStrings
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight

enum class LobbyTab { PLAY, MODES, ROOMS, WARDROBE, STORE, MISSIONS, REWARDS, SOCIAL, SETTINGS }

@Composable
fun MainShellScreen(
    vm: SenoViewModel,
    atlas: SpriteAtlas
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedMapId by vm.selectedMapId.collectAsStateWithLifecycle()
    val selectedStage by vm.selectedDungeonStage.collectAsStateWithLifecycle()

    val currentRoom by vm.currentRoom.collectAsStateWithLifecycle()
    val roomPlayers by vm.roomPlayers.collectAsStateWithLifecycle()
    val roomMessages by vm.roomMessages.collectAsStateWithLifecycle()
    val waitingRooms by vm.waitingRooms.collectAsStateWithLifecycle()
    val presenceMap by vm.presenceMap.collectAsStateWithLifecycle()
    val isNetworkConnected by vm.isNetworkConnected.collectAsStateWithLifecycle()
    val connectionLostNotice by vm.connectionLostNotice.collectAsStateWithLifecycle()
    val matchHistory by vm.matchHistory.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val globalChat by vm.globalChat.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val micMuted by vm.micMuted.collectAsStateWithLifecycle()
    val speakerMuted by vm.speakerMuted.collectAsStateWithLifecycle()
    val speakingUids by vm.speakingUids.collectAsStateWithLifecycle()
    val mutedSpeakerUids by vm.mutedSpeakerUids.collectAsStateWithLifecycle()
    val blockedForListenerUids by vm.blockedForListenerUids.collectAsStateWithLifecycle()
    val webrtcConnectedPeers by vm.webrtcConnectedPeers.collectAsStateWithLifecycle()

    val strings = SenoStrings.forLang(settings.language)
    var activeTab by rememberSaveable { mutableStateOf(LobbyTab.PLAY) }
    var showHudCustomizer by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    val activeMatch by vm.activeMatch.collectAsStateWithLifecycle()

    // Auto-enter combat when host starts the multiplayer room
    val loadedProfile = (profileState as? UiState.Success)?.data
    LaunchedEffect(currentRoom?.status, loadedProfile?.userId, activeMatch) {
        val room = currentRoom ?: return@LaunchedEffect
        val prof = loadedProfile ?: return@LaunchedEffect
        if (room.status == "IN_PROGRESS" && activeMatch == null) {
            vm.enterOnlineMatchFromRoom(prof, room)
        }
    }

    if (activeTab != LobbyTab.PLAY) {
        BackHandler {
            activeTab = LobbyTab.PLAY
        }
    }

    if (connectionLostNotice) {
        AlertDialog(
            onDismissRequest = { vm.dismissConnectionNotice() },
            title = { Text(strings.connectionLostTitle, color = CrimsonAlert) },
            text = { Text(strings.connectionLostDesc) },
            confirmButton = {
                Button(
                    onClick = { vm.dismissConnectionNotice() },
                    modifier = Modifier.height(48.dp).testTag("dismiss_connection_lost_btn")
                ) {
                    Text(strings.confirm)
                }
            }
        )
    }

    Scaffold(
        containerColor = ObsidianNight,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val pState = profileState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CommandGold)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(pState.message, color = CrimsonAlert)
                            Button(
                                onClick = { signOut(credentialManager, scope) },
                                modifier = Modifier.height(48.dp)
                            ) { Text(strings.signOut) }
                        }
                    }
                }
                is UiState.Success -> {
                    val profile = pState.data
                    if (profile == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = CommandGold)
                                OutlinedButton(
                                    onClick = { vm.retryProfileSetup() },
                                    modifier = Modifier.height(48.dp).testTag("retry_profile_btn")
                                ) {
                                    Text(strings.retryLabel, color = CommandGold)
                                }
                            }
                        }
                    } else {
                        when (activeTab) {
                            // Panel 1: Full-Bleed Free Fire Main Lobby + SAYED GAD animated splash
                            LobbyTab.PLAY -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    MainLobbyView(
                                        profile = profile,
                                        atlas = atlas,
                                        selectedMode = selectedMode,
                                        selectedMapId = selectedMapId,
                                        selectedStage = selectedStage,
                                        globalChat = globalChat,
                                        friends = friends,
                                        waitingRooms = waitingRooms,
                                        presenceMap = presenceMap,
                                        isNetworkConnected = isNetworkConnected,
                                        language = settings.language,
                                        strings = strings,
                                        onSelectCharacter = { vm.selectCharacter(it, profile) },
                                        onUpdateCallsign = { vm.updateCallsign(it) },
                                        onOpenModeSelection = { activeTab = LobbyTab.MODES },
                                        onNavigate = { activeTab = it },
                                        onDeployMission = { vm.launchOfflineMatch(profile, firingRange = false) },
                                        onQuickMatch = {
                                            activeTab = LobbyTab.ROOMS
                                            vm.quickMatchOnline(profile)
                                        },
                                        onOpenFiringRange = { vm.launchOfflineMatch(profile, firingRange = true) },
                                        onToggleLanguage = {
                                            val next = if (settings.language == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
                                            vm.setLanguage(next)
                                        },
                                        onSignOut = { signOut(credentialManager, scope) }
                                    )
                                    DesignerSplashOverlay(language = settings.language)
                                }
                            }

                            // Panel 2: Full-Screen Mode & Battleground Selection
                            LobbyTab.MODES -> {
                                ModeSelectionScreen(
                                    profile = profile,
                                    selectedMode = selectedMode,
                                    selectedMapId = selectedMapId,
                                    selectedStage = selectedStage,
                                    language = settings.language,
                                    strings = strings,
                                    onSelectMode = { vm.selectMode(it) },
                                    onSelectMap = { vm.selectMap(it) },
                                    onSelectStage = { vm.selectDungeonStage(it) },
                                    onToggleLanguage = {
                                        val next = if (settings.language == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
                                        vm.setLanguage(next)
                                    },
                                    onConfirmBack = { activeTab = LobbyTab.PLAY },
                                    onDeployNow = { vm.launchOfflineMatch(profile, firingRange = false) }
                                )
                            }

                            // Panels 3–6 + Wardrobe, Store, Settings: Free Fire Full-Bleed Header + X Close + Quick Nav
                            else -> {
                                val screenTitle = when (activeTab) {
                                    LobbyTab.ROOMS -> strings.navRooms
                                    LobbyTab.WARDROBE -> strings.navWardrobe
                                    LobbyTab.STORE -> strings.storeLabel
                                    LobbyTab.MISSIONS -> strings.missionsNavLabel
                                    LobbyTab.REWARDS -> strings.rewardsLabel
                                    LobbyTab.SOCIAL -> strings.navSocial
                                    LobbyTab.SETTINGS -> strings.navSettings
                                    else -> ""
                                }
                                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070910))) {
                                    AsyncDrawableImage(
                                        resId = arenaDrawableRes(selectedMapId),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.22f,
                                        rgb565 = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0xCC090D16),
                                                        Color(0xDC080B12),
                                                        Color(0xF005070D)
                                                    )
                                                )
                                            )
                                    )
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        FfTopHeaderBar(
                                            profile = profile,
                                            atlas = atlas,
                                            isNetworkConnected = isNetworkConnected,
                                            strings = strings,
                                            screenTitle = screenTitle,
                                            onCloseClick = { activeTab = LobbyTab.PLAY },
                                            closeTestTag = "shell_close_to_lobby_btn",
                                            trailingActions = {
                                                // Compact quick-jump glass chips preserving all tab navigation
                                                val quickTabs = listOf(
                                                    Triple(LobbyTab.ROOMS, strings.navRooms, Icons.Default.Groups),
                                                    Triple(LobbyTab.WARDROBE, strings.navWardrobe, Icons.Default.Style),
                                                    Triple(LobbyTab.STORE, strings.navArsenal, Icons.Default.ShoppingBag),
                                                    Triple(LobbyTab.MISSIONS, strings.navMissions, Icons.Default.EmojiEvents),
                                                    Triple(LobbyTab.REWARDS, strings.rewardsLabel, Icons.Default.CardGiftcard),
                                                    Triple(LobbyTab.SOCIAL, strings.navSocial, Icons.Default.Explore),
                                                    Triple(LobbyTab.SETTINGS, strings.navSettings, Icons.Default.Settings)
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f, fill = false)
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    quickTabs.forEach { (tab, label, icon) ->
                                                        val sel = activeTab == tab
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier
                                                                .height(34.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(
                                                                    if (sel) FfGoldPrimary
                                                                    else Color(0x99121622)
                                                                )
                                                                .border(
                                                                    0.8.dp,
                                                                    if (sel) FfGoldBright else FfGlassBorder,
                                                                    RoundedCornerShape(4.dp)
                                                                )
                                                                .clickable { activeTab = tab }
                                                                .padding(horizontal = 8.dp)
                                                                .testTag("nav_${tab.name.lowercase()}")
                                                        ) {
                                                            Icon(
                                                                icon,
                                                                contentDescription = label,
                                                                tint = if (sel) ObsidianNight else FfGoldBright,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (sel) ObsidianNight else Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        )

                                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                            when (activeTab) {
                                                LobbyTab.ROOMS -> RoomsTab(
                                                    profile = profile,
                                                    currentRoom = currentRoom,
                                                    roomPlayers = roomPlayers,
                                                    roomMessages = roomMessages,
                                                    waitingRooms = waitingRooms,
                                                    presenceMap = presenceMap,
                                                    isNetworkConnected = isNetworkConnected,
                                                    micMuted = micMuted,
                                                    speakerMuted = speakerMuted,
                                                    speakingUids = speakingUids,
                                                    mutedSpeakerUids = mutedSpeakerUids,
                                                    blockedForListenerUids = blockedForListenerUids,
                                                    webrtcConnectedPeers = webrtcConnectedPeers,
                                                    selectedMode = selectedMode,
                                                    selectedMapId = selectedMapId,
                                                    language = settings.language,
                                                    strings = strings,
                                                    onSelectMode = { vm.selectMode(it) },
                                                    onSelectMap = { vm.selectMap(it) },
                                                    onQuickMatch = { vm.quickMatchOnline(profile) },
                                                    onCreateRoom = { isPublic -> vm.createMultiplayerRoom(profile, isPublic) },
                                                    onJoinByCode = { code -> vm.joinRoomByCode(profile, code) },
                                                    onJoinRoom = { r -> vm.joinPublicRoom(profile, r) },
                                                    onToggleReady = { rid, ready -> vm.toggleReady(rid, ready) },
                                                    onKickPlayer = { r, uid -> vm.kickPlayer(r, uid) },
                                                    onStartMatch = { r -> vm.startOnlineRoomMatch(r) },
                                                    onLeaveRoom = { r -> vm.leaveCurrentRoom(r) },
                                                    onSendRoomMessage = { rid, name, ch, txt -> vm.sendRoomMessage(rid, name, ch, txt) },
                                                    onSetMicEnabled = { enabled -> vm.setMicEnabled(enabled, profile) },
                                                    onToggleSpeakerMute = { vm.toggleSpeakerMute() },
                                                    onToggleMuteIncomingPlayer = { targetUid -> vm.toggleMuteIncomingPlayer(targetUid) },
                                                    onToggleBlockOutgoingPlayer = { targetUid -> vm.toggleBlockOutgoingToPlayer(targetUid, profile) },
                                                    onShowToast = { vm.showToast(it) }
                                                )
                                                LobbyTab.WARDROBE -> WardrobeTab(
                                                    profile = profile,
                                                    atlas = atlas,
                                                    language = settings.language,
                                                    strings = strings,
                                                    onSaveLoadout = { ch, outfit, skin, weapons ->
                                                        vm.saveWardrobeSelection(profile, ch, outfit, skin, weapons)
                                                    },
                                                    onOpenStore = { activeTab = LobbyTab.STORE }
                                                )
                                                LobbyTab.STORE -> StoreArsenalTab(
                                                    profile = profile,
                                                    transactions = transactions,
                                                    atlas = atlas,
                                                    language = settings.language,
                                                    strings = strings,
                                                    onPurchaseOrEquip = { item -> vm.purchaseOrEquipItem(profile, item) },
                                                    onPurchaseOrEquipWeapon = { weapon -> vm.purchaseOrEquipWeapon(profile, weapon) }
                                                )
                                                LobbyTab.MISSIONS -> MissionsHistoryTab(
                                                    profile = profile,
                                                    missions = missions,
                                                    matchHistory = matchHistory,
                                                    language = settings.language,
                                                    strings = strings,
                                                    onClaimMission = { m -> vm.claimMission(profile, m) },
                                                    onUpdateCallsign = { name -> vm.updateCallsign(name) },
                                                    onOpenDailyRewards = { activeTab = LobbyTab.REWARDS },
                                                    onGoPlay = { activeTab = LobbyTab.PLAY }
                                                )
                                                LobbyTab.REWARDS -> RewardsTab(
                                                    profile = profile,
                                                    atlas = atlas,
                                                    language = settings.language,
                                                    strings = strings,
                                                    onClaimDaily = { vm.claimDailyReward(profile) },
                                                    onGoMissions = { activeTab = LobbyTab.MISSIONS },
                                                    onSpinWheel = { coins, xp -> vm.spinDailyWheel(profile, coins, xp) }
                                                )
                                                LobbyTab.SOCIAL -> SocialLeaderboardTab(
                                                    profile = profile,
                                                    leaderboard = leaderboard,
                                                    friends = friends,
                                                    globalChat = globalChat,
                                                    presenceMap = presenceMap,
                                                    strings = strings,
                                                    onAddFriend = { vm.addFriend(it) },
                                                    onRemoveFriend = { vm.removeFriend(it) },
                                                    onSendGlobalChat = { txt -> vm.sendGlobalMessage(profile, txt) }
                                                )
                                                LobbyTab.SETTINGS -> SettingsTab(
                                                    profile = profile,
                                                    settings = settings,
                                                    isNetworkConnected = isNetworkConnected,
                                                    strings = strings,
                                                    onLanguage = { vm.setLanguage(it) },
                                                    onQuality = { vm.setGraphicsQuality(it) },
                                                    onHandedness = { vm.setControlHandedness(it) },
                                                    onSensitivity = { vm.setJoystickSensitivity(it) },
                                                    onControlOpacity = { vm.setControlOpacity(it) },
                                                    onControlScale = { vm.setControlScale(it) },
                                                    onControlLayoutPreset = { vm.setControlLayoutPreset(it) },
                                                    onSfx = { vm.setSfxEnabled(it) },
                                                    onMusic = { vm.setMusicEnabled(it) },
                                                    onBloodVfx = { vm.setBloodVfx(it) },
                                                    onVoiceVolume = { vm.setVoiceVolume(it) },
                                                    onAimAssist = { vm.setAimAssist(it) },
                                                    onCameraSmoothing = { vm.setCameraSmoothing(it) },
                                                    onSignOut = { signOut(credentialManager, scope) },
                                                    onApplyNotify = { vm.showToast(strings.settingsAppliedToast) },
                                                    onOpenHudCustomizer = { showHudCustomizer = true }
                                                )
                                                else -> Unit
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!profile.characterChosenInitial) {
                            FirstTimeCharacterDialog(
                                profile = profile,
                                language = settings.language,
                                atlas = atlas,
                                strings = strings,
                                onConfirmSelection = { chosen, outfitId ->
                                    vm.selectInitialCharacter(chosen, outfitId)
                                }
                            )
                        }

                        if (showHudCustomizer) {
                            HudCustomizerOverlay(
                                settings = settings,
                                atlas = atlas,
                                strings = strings,
                                onSaveOverrides = { map ->
                                    vm.setHudOverrides(map)
                                    vm.showToast(strings.settingsAppliedToast)
                                },
                                onResetOverrides = { vm.resetHudOverrides() },
                                onClose = { showHudCustomizer = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
