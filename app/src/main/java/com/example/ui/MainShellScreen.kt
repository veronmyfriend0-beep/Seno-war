package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.model.CharacterId
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.UserProfile
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElevatedPanel
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

enum class LobbyTab { PLAY, ROOMS, STORE, MISSIONS, SOCIAL, SETTINGS }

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
    val matchHistory by vm.matchHistory.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val globalChat by vm.globalChat.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val strings = SenoStrings.forLang(settings.language)
    var activeTab by rememberSaveable { mutableStateOf(LobbyTab.PLAY) }
    var showDailyDialog by remember { mutableStateOf(false) }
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
            Image(
                bitmap = atlas.bg.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.14f)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                // Left Tactical NavigationRail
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
                    Spacer(Modifier.height(8.dp))

                    val navItems = listOf(
                        Triple(LobbyTab.PLAY, strings.navLobby, Icons.Default.SportsEsports),
                        Triple(LobbyTab.ROOMS, strings.navRooms, Icons.Default.Groups),
                        Triple(LobbyTab.STORE, strings.navArsenal, Icons.Default.ShoppingBag),
                        Triple(LobbyTab.MISSIONS, strings.navMissions, Icons.Default.EmojiEvents),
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

                // Right Main Content Column
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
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
                                // Top Tactical Operative Bar
                                TopOperativeBar(
                                    profile = profile,
                                    atlas = atlas,
                                    language = settings.language,
                                    strings = strings,
                                    onToggleLanguage = {
                                        val next = if (settings.language == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
                                        vm.setLanguage(next)
                                    },
                                    onOpenDaily = { showDailyDialog = true },
                                    onSignOut = { signOut(credentialManager, scope) }
                                )

                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activeTab) {
                                        LobbyTab.PLAY -> PlayLobbyTab(
                                            profile = profile,
                                            atlas = atlas,
                                            selectedMode = selectedMode,
                                            selectedMapId = selectedMapId,
                                            selectedStage = selectedStage,
                                            language = settings.language,
                                            strings = strings,
                                            onSelectCharacter = { vm.selectCharacter(it) },
                                            onSelectMode = { vm.selectMode(it) },
                                            onSelectMap = { vm.selectMap(it) },
                                            onSelectStage = { vm.selectDungeonStage(it) },
                                            onDeployMission = { vm.launchOfflineMatch(profile, firingRange = false) },
                                            onOpenFiringRange = { vm.launchOfflineMatch(profile, firingRange = true) },
                                            onGoOnlineRooms = { activeTab = LobbyTab.ROOMS }
                                        )
                                        LobbyTab.ROOMS -> RoomsTab(
                                            profile = profile,
                                            currentRoom = currentRoom,
                                            roomPlayers = roomPlayers,
                                            roomMessages = roomMessages,
                                            waitingRooms = waitingRooms,
                                            selectedMode = selectedMode,
                                            selectedMapId = selectedMapId,
                                            language = settings.language,
                                            strings = strings,
                                            onSelectMode = { vm.selectMode(it) },
                                            onSelectMap = { vm.selectMap(it) },
                                            onCreateRoom = { isPublic -> vm.createMultiplayerRoom(profile, isPublic) },
                                            onJoinByCode = { code -> vm.joinRoomByCode(profile, code) },
                                            onJoinRoom = { r -> vm.joinPublicRoom(profile, r) },
                                            onToggleReady = { rid, ready -> vm.toggleReady(rid, ready) },
                                            onKickPlayer = { r, uid -> vm.kickPlayer(r, uid) },
                                            onStartMatch = { r -> vm.startOnlineRoomMatch(r) },
                                            onLeaveRoom = { r -> vm.leaveCurrentRoom(r) },
                                            onSendRoomMessage = { rid, name, ch, txt -> vm.sendRoomMessage(rid, name, ch, txt) },
                                            onShowToast = { vm.showToast(it) }
                                        )
                                        LobbyTab.STORE -> StoreArsenalTab(
                                            profile = profile,
                                            transactions = transactions,
                                            atlas = atlas,
                                            language = settings.language,
                                            strings = strings,
                                            onPurchaseOrEquip = { item -> vm.purchaseOrEquipItem(profile, item) }
                                        )
                                        LobbyTab.MISSIONS -> MissionsHistoryTab(
                                            profile = profile,
                                            missions = missions,
                                            matchHistory = matchHistory,
                                            language = settings.language,
                                            strings = strings,
                                            onClaimMission = { m -> vm.claimMission(profile, m) },
                                            onUpdateCallsign = { name -> vm.updateCallsign(name) },
                                            onOpenDailyRewards = { showDailyDialog = true }
                                        )
                                        LobbyTab.SOCIAL -> SocialLeaderboardTab(
                                            profile = profile,
                                            leaderboard = leaderboard,
                                            friends = friends,
                                            globalChat = globalChat,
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
                                            onSfx = { vm.setSfxEnabled(it) },
                                            onMusic = { vm.setMusicEnabled(it) },
                                            onBloodVfx = { vm.setBloodVfx(it) }
                                        )
                                    }
                                }

                                if (showDailyDialog) {
                                    DailyRewardsDialog(
                                        profile = profile,
                                        atlas = atlas,
                                        language = settings.language,
                                        strings = strings,
                                        onClaim = { vm.claimDailyReward(profile) },
                                        onDismiss = { showDailyDialog = false }
                                    )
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
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onToggleLanguage: () -> Unit,
    onOpenDaily: () -> Unit,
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
            OutlinedButton(onClick = onOpenDaily, modifier = Modifier.height(48.dp).testTag("top_daily_rewards_btn")) {
                Icon(Icons.Default.CardGiftcard, contentDescription = strings.dailyRewards, tint = CommandGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.dailyRewards, maxLines = 1)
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

@Composable
private fun PlayLobbyTab(
    profile: UserProfile,
    atlas: SpriteAtlas,
    selectedMode: GameModeId,
    selectedMapId: String,
    selectedStage: Int,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSelectCharacter: (CharacterId) -> Unit,
    onSelectMode: (GameModeId) -> Unit,
    onSelectMap: (String) -> Unit,
    onSelectStage: (Int) -> Unit,
    onDeployMission: () -> Unit,
    onOpenFiringRange: () -> Unit,
    onGoOnlineRooms: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: SEDO & MNO Character Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.40f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.selectCharacter, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(CharacterId.SEDO, strings.sedoName, atlas.sedoBig.bitmap) to strings.sedoRole,
                        Triple(CharacterId.MNO, strings.mnoName, atlas.mnoBig.bitmap) to strings.mnoRole
                    ).forEach { (charTriple, roleDesc) ->
                        val (charId, charName, bmp) = charTriple
                        val selected = profile.selectedCharacter == charId.name
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (selected) ElevatedPanel else TacticalSlate, RoundedCornerShape(14.dp))
                                .border(2.dp, if (selected) CommandGold else BorderSubtle, RoundedCornerShape(14.dp))
                                .clickable { onSelectCharacter(charId) }
                                .padding(8.dp)
                                .testTag("select_char_${charId.name.lowercase()}")
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(charName, style = MaterialTheme.typography.titleSmall, color = if (selected) CommandGold else Color.White, maxLines = 1)
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SquadEmerald, modifier = Modifier.size(16.dp))
                            }
                            Image(
                                bitmap = bmp,
                                contentDescription = charName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            Text(roleDesc, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(strings.balancedNote, style = MaterialTheme.typography.labelSmall, color = SquadEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Right: Mode, Map/Stage & Deploy Actions
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.60f).fillMaxHeight().border(1.dp, CommandGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.selectMode, style = MaterialTheme.typography.titleMedium, color = CyberCyan, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(GameModeId.entries) { mode ->
                            val selected = selectedMode == mode
                            val (modeTag, badgeColor) = when (mode) {
                                GameModeId.BATTLE_ROYALE -> "16P SURVIVAL" to CommandGold
                                GameModeId.TEAM_DEATHMATCH -> "4v4 ARENA" to CrimsonAlert
                                GameModeId.DUNGEON_COOP -> "10 STAGES" to SquadEmerald
                                GameModeId.SOLO_COMBAT -> "8P RANKED" to CyberCyan
                                GameModeId.DUO_SQUAD -> "SQUAD OPS" to CyberCyan
                                GameModeId.PVP_ARENA -> "2v2 DUEL" to CommandGold
                            }
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .width(166.dp)
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            if (selected) listOf(ElevatedPanel, Color(0xFF282012))
                                            else listOf(TacticalSlate, ObsidianNight)
                                        )
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) CommandGold else BorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectMode(mode) }
                                    .padding(10.dp)
                                    .testTag("mode_chip_${mode.wireKey}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = modeTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    if (selected) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CommandGold, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = if (language == AppLanguage.AR) mode.ar else mode.en,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CommandGold else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        if (language == AppLanguage.AR) selectedMode.descAr else selectedMode.descEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    if (selectedMode == GameModeId.DUNGEON_COOP) {
                        Text(strings.selectStage, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GameCatalog.dungeonStages, key = { it.stageNumber }) { st ->
                                val unlocked = st.stageNumber <= profile.dungeonStageUnlocked.toInt()
                                val stTitle = if (language == AppLanguage.AR) st.titleAr else st.titleEn
                                FilterChip(
                                    selected = selectedStage == st.stageNumber,
                                    enabled = unlocked,
                                    onClick = { onSelectStage(st.stageNumber) },
                                    label = { Text("${st.stageNumber}. $stTitle") },
                                    leadingIcon = if (!unlocked) {
                                        { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier.height(48.dp).testTag("stage_chip_${st.stageNumber}")
                                )
                            }
                        }
                    } else {
                        Text(strings.selectMap, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(GameCatalog.maps, key = { it.id }) { map ->
                                val mapSelected = selectedMapId == map.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .width(160.dp)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(map.skyBottom.copy(alpha = 0.5f), TacticalSlate)
                                            )
                                        )
                                        .border(
                                            width = if (mapSelected) 2.dp else 1.dp,
                                            color = if (mapSelected) CommandGold else BorderSubtle,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectMap(map.id) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("map_chip_${map.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp, 30.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(map.accentColor)
                                    )
                                    Text(
                                        text = map.displayName(language),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (mapSelected) CommandGold else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDeployMission,
                        colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                        modifier = Modifier.weight(1.3f).height(52.dp).testTag("deploy_mission_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.deploySolo, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onGoOnlineRooms,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("lobby_online_rooms_button")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = CyberCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.navRooms, color = CyberCyan, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenFiringRange,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("firing_range_button")
                    ) {
                        Icon(Icons.Default.TrackChanges, contentDescription = null, tint = SquadEmerald)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.firingRange, color = SquadEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
