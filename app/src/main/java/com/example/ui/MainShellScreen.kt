package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.signOut
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.i18n.SenoStrings
import com.example.model.UserProfile
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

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

    val strings = SenoStrings.forLang(settings.language)
    var activeTab by rememberSaveable { mutableStateOf(LobbyTab.PLAY) }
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
                            // Panel 1: Full-Bleed Main Lobby right after login + 5s SAYED GAD animated splash
                            LobbyTab.PLAY -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    MainLobbyView(
                                        profile = profile,
                                        atlas = atlas,
                                        selectedMode = selectedMode,
                                        selectedMapId = selectedMapId,
                                        selectedStage = selectedStage,
                                        globalChat = globalChat,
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

                            // Panels 3–6 + Wardrobe & Store: Left Tactical Rail + Top Bar
                            else -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        bitmap = atlas.bg.bitmap,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().alpha(0.12f)
                                    )
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        NavigationRail(
                                            containerColor = TacticalSlate,
                                            contentColor = CommandGold,
                                            modifier = Modifier.border(1.dp, BorderSubtle)
                                        ) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                "SENO",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = CommandGold,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Spacer(Modifier.height(6.dp))

                                            val navItems = listOf(
                                                Triple(LobbyTab.PLAY, strings.navLobby, Icons.Default.SportsEsports),
                                                Triple(LobbyTab.ROOMS, strings.navRooms, Icons.Default.Groups),
                                                Triple(LobbyTab.WARDROBE, strings.navWardrobe, Icons.Default.Style),
                                                Triple(LobbyTab.STORE, strings.navArsenal, Icons.Default.ShoppingBag),
                                                Triple(LobbyTab.MISSIONS, strings.navMissions, Icons.Default.EmojiEvents),
                                                Triple(LobbyTab.REWARDS, strings.rewardsLabel, Icons.Default.CardGiftcard),
                                                Triple(LobbyTab.SOCIAL, strings.navSocial, Icons.Default.Explore),
                                                Triple(LobbyTab.SETTINGS, strings.navSettings, Icons.Default.Settings)
                                            )
                                            Column(
                                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                navItems.forEach { (tab, label, icon) ->
                                                    NavigationRailItem(
                                                        selected = activeTab == tab,
                                                        onClick = { activeTab = tab },
                                                        icon = { Icon(icon, contentDescription = label) },
                                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                        colors = NavigationRailItemDefaults.colors(
                                                            selectedIconColor = ObsidianNight,
                                                            selectedTextColor = CommandGold,
                                                            indicatorColor = CommandGold,
                                                            unselectedIconColor = TextSecondary,
                                                            unselectedTextColor = TextSecondary
                                                        ),
                                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                                    )
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            TopOperativeBar(
                                                profile = profile,
                                                atlas = atlas,
                                                isNetworkConnected = isNetworkConnected,
                                                language = settings.language,
                                                strings = strings,
                                                onToggleLanguage = {
                                                    val next = if (settings.language == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
                                                    vm.setLanguage(next)
                                                },
                                                onOpenRewards = { activeTab = LobbyTab.REWARDS },
                                                onSignOut = { signOut(credentialManager, scope) }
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
                                                        onGoMissions = { activeTab = LobbyTab.MISSIONS }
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
                                                        settings = settings,
                                                        strings = strings,
                                                        onLanguage = { vm.setLanguage(it) },
                                                        onQuality = { vm.setGraphicsQuality(it) },
                                                        onHandedness = { vm.setControlHandedness(it) },
                                                        onSensitivity = { vm.setJoystickSensitivity(it) },
                                                        onControlOpacity = { vm.setControlOpacity(it) },
                                                        onSfx = { vm.setSfxEnabled(it) },
                                                        onMusic = { vm.setMusicEnabled(it) },
                                                        onBloodVfx = { vm.setBloodVfx(it) },
                                                        onApplyNotify = { vm.showToast(strings.settingsAppliedToast) }
                                                    )
                                                    else -> Unit
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopOperativeBar(
    profile: UserProfile,
    atlas: SpriteAtlas,
    isNetworkConnected: Boolean,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onToggleLanguage: () -> Unit,
    onOpenRewards: () -> Unit,
    onSignOut: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TacticalSlate.copy(alpha = 0.92f))
            .border(1.dp, BorderSubtle)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(
                        (if (isNetworkConnected) SquadEmerald else CrimsonAlert).copy(alpha = 0.14f),
                        RoundedCornerShape(8.dp)
                    )
                    .border(
                        1.dp,
                        (if (isNetworkConnected) SquadEmerald else CrimsonAlert).copy(alpha = 0.5f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                PresenceStatusDot(online = isNetworkConnected)
                Text(
                    if (isNetworkConnected) strings.onlineLabel else strings.offlineLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isNetworkConnected) SquadEmerald else CrimsonAlert,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(profile.callsign, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text("${strings.levelLabel} ${profile.level} • ${profile.rankTier}", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
            Text("${profile.xp} ${strings.xpLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(ArmoredSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Image(bitmap = atlas.uiCoin.bitmap, contentDescription = strings.coinsLabel, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = CommandGold, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onOpenRewards, modifier = Modifier.height(48.dp).testTag("top_daily_rewards_btn")) {
                Icon(Icons.Default.CardGiftcard, contentDescription = strings.dailyRewards, tint = CommandGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.rewardsLabel, maxLines = 1)
            }
            IconButton(onClick = onToggleLanguage, modifier = Modifier.size(48.dp).testTag("top_language_toggle")) {
                Icon(Icons.Default.Language, contentDescription = language.label, tint = CyberCyan)
            }
            IconButton(onClick = onSignOut, modifier = Modifier.size(48.dp).testTag("top_sign_out_btn")) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.signOut, tint = CrimsonAlert)
            }
        }
    }
}
