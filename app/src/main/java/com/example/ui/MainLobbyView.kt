package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.FriendEntry
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.GlobalChatMessage
import com.example.model.MultiplayerRoom
import com.example.model.PresenceEntry
import com.example.model.UserProfile
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfBlueTeam
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.FfOrangeTeam
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary

/**
 * Main Lobby Screen — Free Fire Visual Reference Layout:
 * - Translucent top header (Player Banner + Level + Online Dot + Gold Coins | SENO Logo + Utility Icons)
 * - Left translucent vertical feature rail (Store, Rewards, Missions, Rank, Battle Pass)
 * - Center illuminated stage with octagonal pedestal & animated SEDO/MNO operative
 * - Right collapsible Friends/Squad drawer with live green/red presence indicators
 * - Bottom hairline navigation strip + World Chat ticker + Asymmetric Mode Card & Amber-Gold START button
 */
@Composable
fun MainLobbyView(
    profile: UserProfile,
    atlas: SpriteAtlas,
    selectedMode: GameModeId,
    selectedMapId: String,
    selectedStage: Int,
    globalChat: List<GlobalChatMessage>,
    friends: List<FriendEntry> = emptyList(),
    waitingRooms: List<MultiplayerRoom> = emptyList(),
    presenceMap: Map<String, PresenceEntry> = emptyMap(),
    isNetworkConnected: Boolean,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSelectCharacter: (CharacterId) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onOpenModeSelection: () -> Unit,
    onNavigate: (LobbyTab) -> Unit,
    onDeployMission: () -> Unit,
    onQuickMatch: () -> Unit,
    onOpenFiringRange: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    var showBriefingDialog by remember { mutableStateOf(false) }
    var showEditCallsign by remember { mutableStateOf(false) }
    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var squadDrawerExpanded by remember { mutableStateOf(false) }
    var squadDrawerTab by remember { mutableIntStateOf(0) } // 0 = Friends, 1 = Rooms

    val activeChar = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
    val activeWeapon = profile.equippedWeapons.firstOrNull() ?: "kestrel_ar"
    val activeMap = remember(selectedMapId) { GameCatalog.mapById(selectedMapId) }
    val activeModeTitle = if (language == AppLanguage.AR) selectedMode.ar else selectedMode.en
    val activeArenaTitle = if (selectedMode == GameModeId.DUNGEON_COOP) {
        val st = GameCatalog.stageByNumber(selectedStage)
        "${strings.hudStage} ${st.stageNumber}: ${if (language == AppLanguage.AR) st.titleAr else st.titleEn}"
    } else {
        activeMap.displayName(language)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070910))) {
        // 1. Atmospheric Arena Backdrop + Free Fire cosmic purple-gold portal glow behind character
        AsyncDrawableImage(
            resId = arenaDrawableRes(selectedMapId),
            contentDescription = activeMap.displayName(language),
            contentScale = ContentScale.Crop,
            rgb565 = true,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x667C3AED),
                            Color(0x99111626),
                            Color(0xDE070A12)
                        )
                    )
                )
        )

        // 2. Center Illuminated Hero Operative Stage on Octagonal Pedestal (visible cleanly across screen)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 46.dp, bottom = 44.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val compactWidth = maxWidth < 740.dp
            val pedestalW = (maxWidth * 0.36f).coerceIn(210.dp, 310.dp)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width((maxWidth * 0.44f).coerceIn(240.dp, 380.dp)),
                contentAlignment = Alignment.BottomCenter
            ) {
                FfStagePedestal(
                    glowColor = if (activeChar == CharacterId.MNO) CyberCyan else FfGoldPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .size(width = pedestalW, height = 74.dp)
                )
                CharacterOutfitPreviewCanvas(
                    atlas = atlas,
                    characterId = activeChar,
                    outfitId = profile.selectedOutfit,
                    weaponId = activeWeapon,
                    weaponSkinId = profile.selectedWeaponSkin,
                    transparentBg = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.92f)
                        .padding(bottom = 26.dp)
                        .clickable { onNavigate(LobbyTab.WARDROBE) }
                        .testTag("lobby_hero_preview")
                )
                // Clean translucent Wardrobe pill tucked neatly at pedestal base
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xBA090C14))
                        .border(0.8.dp, FfGoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .clickable { onNavigate(LobbyTab.WARDROBE) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("lobby_wardrobe_char_hint")
                ) {
                    Icon(Icons.Default.Style, contentDescription = null, tint = FfGoldPrimary, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${if (activeChar == CharacterId.SEDO) "SEDO" else "MNO"} • ${strings.wardrobeSwitchHint}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compactWidth) 9.sp else 10.sp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Foreground HUD Chrome Layer (Top Header, Left Strip, Right Squad Drawer, Bottom Nav + Action Cluster)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP HEADER (Screenshot 205545 top bar)
            FfTopHeaderBar(
                profile = profile,
                atlas = atlas,
                isNetworkConnected = isNetworkConnected,
                strings = strings,
                onProfileClick = { showEditCallsign = true },
                trailingActions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SENO",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 2.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        FfTranslucentIconBtn(
                            icon = Icons.Default.CardGiftcard,
                            contentDescription = strings.dailyRewards,
                            tint = FfGoldBright,
                            sizeDp = 38.dp,
                            tag = "top_daily_rewards_btn"
                        ) { onNavigate(LobbyTab.REWARDS) }

                        FfTranslucentIconBtn(
                            icon = Icons.Default.Mail,
                            contentDescription = strings.dispatchesTitle,
                            tint = CyberCyan,
                            sizeDp = 38.dp,
                            tag = "top_briefing_btn"
                        ) { showBriefingDialog = true }

                        FfTranslucentIconBtn(
                            icon = Icons.Default.Settings,
                            contentDescription = strings.navSettings,
                            tint = Color.White,
                            sizeDp = 38.dp,
                            tag = "top_settings_btn"
                        ) { onNavigate(LobbyTab.SETTINGS) }

                        FfTranslucentIconBtn(
                            icon = Icons.Default.Language,
                            contentDescription = language.label,
                            tint = CyberCyan,
                            sizeDp = 38.dp,
                            tag = "top_language_toggle"
                        ) { onToggleLanguage() }

                        FfTranslucentIconBtn(
                            icon = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = strings.signOut,
                            tint = CrimsonAlert,
                            sizeDp = 38.dp,
                            tag = "top_sign_out_btn"
                        ) { onSignOut() }
                    }
                }
            )

            // MIDDLE LAYER: Left Glass Feature Strip + Center Clear Stage + Right Friends/Squad Panel
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val compactHeight = maxHeight < 290.dp
                val leftStripWidth = (maxWidth * 0.19f).coerceIn(122.dp, 166.dp)
                val stripItemHeight = if (compactHeight) 32.dp else 36.dp

                // Left Vertical Menu Stack (matching 205545 left vertical bars)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(leftStripWidth),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Top Battle Pass Highlight Banner
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xC91A1628), Color(0xB80E1624))
                                )
                            )
                            .border(1.dp, FfGoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .clickable { onNavigate(LobbyTab.MISSIONS) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("lobby_battle_pass_card")
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.royalePassLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = FfGoldBright,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${strings.levelLabel} ${profile.level} • ${profile.xp} ${strings.xpLabel}",
                                fontSize = 10.sp,
                                color = Color(0xFFDCE4F2),
                                maxLines = 1
                            )
                        }
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FfGoldPrimary, modifier = Modifier.size(16.dp))
                    }

                    FfLeftLobbyStripItem(
                        icon = Icons.Default.ShoppingBag,
                        label = strings.storeLabel,
                        accent = FfGoldBright,
                        itemHeight = stripItemHeight,
                        tag = "lobby_store_btn"
                    ) { onNavigate(LobbyTab.STORE) }

                    FfLeftLobbyStripItem(
                        icon = Icons.Default.TrackChanges,
                        label = strings.fortuneWheelTitle,
                        accent = FfOrangeTeam,
                        itemHeight = stripItemHeight,
                        tag = "lobby_wheel_btn"
                    ) { onNavigate(LobbyTab.REWARDS) }

                    FfLeftLobbyStripItem(
                        icon = Icons.Default.EmojiEvents,
                        label = strings.missionsNavLabel,
                        accent = SquadEmerald,
                        itemHeight = stripItemHeight,
                        tag = "lobby_missions_btn"
                    ) { onNavigate(LobbyTab.MISSIONS) }

                    FfLeftLobbyStripItem(
                        icon = Icons.Default.Explore,
                        label = strings.rankLabel,
                        accent = CyberCyan,
                        itemHeight = stripItemHeight,
                        tag = "lobby_rank_btn"
                    ) { onNavigate(LobbyTab.SOCIAL) }
                }

                // Bottom-Left World Chat Ticker above Bottom Nav (matching 205545 bottom-left strip)
                val latestChat = globalChat.lastOrNull()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(min = 175.dp, max = 260.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xBA0B0E17))
                        .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                        .clickable { onNavigate(LobbyTab.SOCIAL) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("lobby_world_chat_ticker")
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = FfGoldPrimary, modifier = Modifier.size(14.dp))
                    Text(
                        text = latestChat?.let { "${it.senderName}: ${it.text}" } ?: strings.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE5EAF5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Top-Right Collapsible Friends / Squad Panel (matching 205545 collapsed & 205555 expanded)
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Expand / Collapse Arrow Tile
                    FfTranslucentIconBtn(
                        icon = if (squadDrawerExpanded) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = strings.friendsTitle,
                        tint = FfGoldBright,
                        sizeDp = 36.dp,
                        tag = "lobby_squad_drawer_toggle"
                    ) { squadDrawerExpanded = !squadDrawerExpanded }

                    if (!squadDrawerExpanded) {
                        // Slim Right-Edge Friend Slots Preview (matching 205545)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xB8090C14))
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.friendsTitle} (${friends.size})",
                                    fontSize = 10.sp,
                                    color = FfGoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${waitingRooms.size} ${strings.navRooms}",
                                    fontSize = 9.sp,
                                    color = CyberCyan,
                                    modifier = Modifier.clickable { onNavigate(LobbyTab.ROOMS) }
                                )
                            }
                            if (friends.isEmpty()) {
                                Text(
                                    text = if (language == AppLanguage.AR) "افتح الأصدقاء أو الغرف للانضمام" else "Open Social or Rooms to team up",
                                    fontSize = 9.sp,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    modifier = Modifier.clickable { onNavigate(LobbyTab.SOCIAL) }
                                )
                            } else {
                                friends.take(4).forEach { friend ->
                                    val online = isPresenceOnline(presenceMap[friend.id])
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0x99151B28))
                                            .clickable { onNavigate(LobbyTab.ROOMS) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        PresenceStatusDot(online = online, sizeDp = 7)
                                        Text(
                                            text = friend.callsign,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (online) "●" else "○",
                                            fontSize = 9.sp,
                                            color = if (online) SquadEmerald else CrimsonAlert
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Expanded Squad / Friends Panel (matching 205555)
                    AnimatedVisibility(
                        visible = squadDrawerExpanded,
                        enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                        exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .width(240.dp)
                                .heightIn(min = 160.dp, max = 240.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xDE0B0E17))
                                .border(1.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Drawer Tabs
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(0 to strings.friendsTitle, 1 to strings.navRooms).forEach { (idx, title) ->
                                    val sel = squadDrawerTab == idx
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { squadDrawerTab = idx }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 11.sp,
                                            color = if (sel) FfGoldBright else TextSecondary,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(if (sel) FfGoldPrimary else Color.Transparent)
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (squadDrawerTab == 0) {
                                    if (friends.isEmpty()) {
                                        item {
                                            Text(
                                                text = if (language == AppLanguage.AR) "لا يوجد أصدقاء مضافون بعد" else "No friends added yet",
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    } else {
                                        items(friends, key = { it.id }) { f ->
                                            val online = isPresenceOnline(presenceMap[f.id])
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xAA161D2C))
                                                    .border(0.6.dp, if (online) SquadEmerald.copy(alpha = 0.4f) else FfGlassBorder, RoundedCornerShape(4.dp))
                                                    .clickable { onNavigate(LobbyTab.ROOMS) }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    PresenceStatusDot(online = online, sizeDp = 8)
                                                    Column {
                                                        Text(f.callsign, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(
                                                            if (online) strings.onlineLabel else strings.offlineLabel,
                                                            fontSize = 9.sp,
                                                            color = if (online) SquadEmerald else CrimsonAlert
                                                        )
                                                    }
                                                }
                                                Icon(Icons.Default.Groups, contentDescription = null, tint = FfGoldPrimary, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                } else {
                                    if (waitingRooms.isEmpty()) {
                                        item {
                                            Text(
                                                text = strings.waitingPlayers,
                                                fontSize = 11.sp,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    } else {
                                        items(waitingRooms.take(6), key = { it.id }) { room ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xAA161D2C))
                                                    .clickable { onNavigate(LobbyTab.ROOMS) }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("${room.hostName} • ${room.roomCode}", fontSize = 11.sp, color = FfGoldBright, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    Text("${room.memberUids.size}/${room.maxPlayers}", fontSize = 9.sp, color = CyberCyan)
                                                }
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SquadEmerald, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF1A2233))
                                    .clickable { onNavigate(LobbyTab.SOCIAL) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FfGoldPrimary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.leaderboardTitle, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Bottom-Right Free Fire Action Cluster (Mode Selector Pill + Online Quick/Range + Amber-Gold START Button)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .widthIn(min = 196.dp, max = 232.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Quick Action Strip: Online Quick Match + Firing Range
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xC910382B), Color(0xC90E1B24)))
                                )
                                .border(1.dp, if (isNetworkConnected) SquadEmerald.copy(alpha = 0.7f) else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable(enabled = isNetworkConnected, onClick = onQuickMatch)
                                .padding(horizontal = 6.dp)
                                .testTag("lobby_quick_match_card")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = SquadEmerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = strings.quickMatch,
                                fontSize = 10.sp,
                                color = SquadEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(width = 44.dp, height = 36.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .clickable(onClick = onOpenFiringRange)
                                .testTag("firing_range_button")
                        ) {
                            Icon(Icons.Default.TrackChanges, contentDescription = strings.firingRange, tint = CyberCyan, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Mode Selector Gradient Bar (matching 205545 purple-amber Ranked mode pill right above START)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(ffChamferShape(8f))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE07C2D12),
                                        Color(0xE06D28D9),
                                        Color(0xE01E293B)
                                    )
                                )
                            )
                            .border(1.dp, FfGoldPrimary.copy(alpha = 0.75f), ffChamferShape(8f))
                            .clickable(onClick = onOpenModeSelection)
                            .padding(horizontal = 10.dp)
                            .testTag("lobby_mode_selector_card")
                    ) {
                        AsyncDrawableImage(
                            resId = arenaDrawableRes(selectedMapId),
                            contentDescription = activeArenaTitle,
                            contentScale = ContentScale.Crop,
                            sampleSize = 2,
                            rgb565 = true,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, FfGoldBright, RoundedCornerShape(4.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeModeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = FfGoldBright,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeArenaTitle,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Default.SwapHoriz, contentDescription = strings.selectMode, tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    // Signature Free Fire Radiant Amber-Gold START Button
                    FfGoldActionButton(
                        text = strings.startHeroBtn,
                        subText = strings.letsGoSub,
                        icon = Icons.Default.PlayArrow,
                        height = 54.dp,
                        onClick = onDeployMission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deploy_mission_button")
                    )
                }
            }

            // 4. BOTTOM SLIM HAIRLINE NAVIGATION BAR (matching 205545 bottom divider strip)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xD6080B12), Color(0xF505070C)))
                    )
                    .border(0.6.dp, FfGlassBorder)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "S",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic
                        ),
                        color = FfGoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.Style, strings.navWardrobe, "nav_wardrobe") { onNavigate(LobbyTab.WARDROBE) }
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.ShoppingBag, strings.navArsenal, "nav_store") { onNavigate(LobbyTab.STORE) }
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.Groups, strings.navRooms, "nav_rooms") { onNavigate(LobbyTab.ROOMS) }
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.EmojiEvents, strings.navMissions, "nav_missions") { onNavigate(LobbyTab.MISSIONS) }
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.CardGiftcard, strings.rewardsLabel, "nav_rewards") { onNavigate(LobbyTab.REWARDS) }
                    FfBottomDivider()
                    FfBottomNavLink(Icons.Default.Settings, strings.navSettings, "nav_settings") { onNavigate(LobbyTab.SETTINGS) }
                }

                Text(
                    text = strings.designedBy,
                    fontSize = 10.sp,
                    color = FfGoldPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }

    if (showEditCallsign) {
        FfModalOverlayStrip(
            title = strings.editCallsignTitle,
            message = strings.callsignHint,
            confirmText = strings.saveLabel,
            cancelText = strings.cancel,
            onConfirm = {
                onUpdateCallsign(callsignDraft)
                showEditCallsign = false
            },
            onCancel = { showEditCallsign = false },
            confirmTestTag = "save_lobby_callsign_btn",
            extraContent = {
                OutlinedTextField(
                    value = callsignDraft,
                    onValueChange = { callsignDraft = it.take(20) },
                    label = { Text(strings.callsignHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lobby_callsign_input")
                )
            }
        )
    }

    if (showBriefingDialog) {
        val body = if (language == AppLanguage.AR)
            "• يمكنك تغيير شخصيتك (SEDO / MNO) وأسلحتك في أي وقت من الخزانة.\n• استخدم زر الطيران النفاث والأنفاق للتحرك التكتيكي السريع في الخريطة."
        else
            "• Switch between SEDO & MNO and customize weapons anytime from Wardrobe.\n• Use your Jetpack & Underground Tunnels for vertical tactical flanking."
        FfModalOverlayStrip(
            title = strings.dispatchesTitle,
            message = "${strings.tagline}\n$body",
            confirmText = strings.okButton,
            cancelText = strings.cancel,
            onConfirm = { showBriefingDialog = false },
            onCancel = { showBriefingDialog = false }
        )
    }
}

@Composable
private fun FfLeftLobbyStripItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    itemHeight: androidx.compose.ui.unit.Dp = 36.dp,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .clip(RoundedCornerShape(4.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xCC0D111C), Color(0x99080B12)))
            )
            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FfBottomNavLink(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .height(40.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = FfGoldBright, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFEDF2FA),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun FfBottomDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(18.dp)
            .background(Color.White.copy(alpha = 0.20f))
    )
}
