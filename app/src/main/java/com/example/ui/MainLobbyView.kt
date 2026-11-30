package com.example.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.GlobalChatMessage
import com.example.model.UserProfile
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

/**
 * Panel 1 — Actual Default Main Lobby right after login.
 * Mirrors the PUBG-inspired layout: hero operative showcase, top operative bar,
 * left quick menu + mode/arena card, right quick play cards + glowing START button,
 * and bottom live world chat ticker + quick navigation strip.
 */
@Composable
fun MainLobbyView(
    profile: UserProfile,
    atlas: SpriteAtlas,
    selectedMode: GameModeId,
    selectedMapId: String,
    selectedStage: Int,
    globalChat: List<GlobalChatMessage>,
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

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        // Full-bleed Battleground Backdrop using selected arena artwork
        Image(
            painter = painterResource(arenaDrawableRes(selectedMapId)),
            contentDescription = activeMap.displayName(language),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianNight.copy(alpha = 0.78f),
                            ObsidianNight.copy(alpha = 0.28f),
                            ObsidianNight.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Tactical Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Profile Avatar + Callsign + Level + Online Status
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(TacticalSlate.copy(alpha = 0.88f))
                        .border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { showEditCallsign = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lobby_profile_badge")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(ObsidianNight)
                            .border(1.5.dp, CommandGold, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = if (activeChar == CharacterId.MNO) atlas.mnoBig.bitmap else atlas.sedoBig.bitmap,
                            contentDescription = activeChar.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = profile.callsign,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp)
                            )
                            Icon(Icons.Default.Edit, contentDescription = null, tint = CommandGold, modifier = Modifier.size(13.dp))
                            PresenceStatusDot(online = isNetworkConnected, sizeDp = 8)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${strings.levelLabel} ${profile.level} • ${profile.rankTier}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CommandGold,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { ((profile.xp % 250L) / 250f).coerceIn(0.05f, 1f) },
                                color = CommandGold,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                // Center: Stylized Title Emblem
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SENO",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 4.sp
                        ),
                        color = CommandGold
                    )
                    Text(
                        text = "BATTLE ROYALE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp, fontSize = 9.sp),
                        color = CyberCyan
                    )
                }

                // Right: Real Coins + Rewards + Briefings + Settings + Lang + Sign Out
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(TacticalSlate.copy(alpha = 0.90f))
                            .border(1.dp, CommandGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Image(bitmap = atlas.uiCoin.bitmap, contentDescription = strings.coinsLabel, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${profile.coins}", style = MaterialTheme.typography.labelLarge, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                    }

                    LobbyTopIcon(Icons.Default.CardGiftcard, strings.dailyRewards, CommandGold, "top_daily_rewards_btn") {
                        onNavigate(LobbyTab.REWARDS)
                    }
                    LobbyTopIcon(Icons.Default.Mail, strings.dispatchesTitle, CyberCyan, "top_briefing_btn") {
                        showBriefingDialog = true
                    }
                    LobbyTopIcon(Icons.Default.Settings, strings.navSettings, Color.White, "top_settings_btn") {
                        onNavigate(LobbyTab.SETTINGS)
                    }
                    LobbyTopIcon(Icons.Default.Language, language.label, CyberCyan, "top_language_toggle") {
                        onToggleLanguage()
                    }
                    LobbyTopIcon(Icons.AutoMirrored.Filled.Logout, strings.signOut, CrimsonAlert, "top_sign_out_btn") {
                        onSignOut()
                    }
                }
            }

            // 2. Center Arena Stage (Left Rail + Hero Character Showcase + Right Quick Cards & START)
            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)
            ) {
                val railWidth = (maxWidth * 0.28f).coerceIn(176.dp, 224.dp)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Vertical Stack: Quick Menu + Visual Mode/Arena Selector Card
                    Column(
                        modifier = Modifier.width(railWidth).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        // Battle Pass / Progression pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF3E290F), TacticalSlate.copy(alpha = 0.9f))))
                                .border(1.dp, CommandGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { onNavigate(LobbyTab.MISSIONS) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("lobby_battle_pass_card")
                        ) {
                            Column {
                                Text(strings.royalePassLabel, style = MaterialTheme.typography.labelMedium, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                                Text("${strings.levelLabel} ${profile.level} • ${profile.xp} ${strings.xpLabel}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = CommandGold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LobbySideMiniBtn(Icons.Default.CardGiftcard, strings.eventsLabel, CommandGold, Modifier.weight(1f).testTag("lobby_events_btn")) {
                                onNavigate(LobbyTab.REWARDS)
                            }
                            LobbySideMiniBtn(Icons.Default.ShoppingBag, strings.storeLabel, CyberCyan, Modifier.weight(1f).testTag("lobby_store_btn")) {
                                onNavigate(LobbyTab.STORE)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LobbySideMiniBtn(Icons.Default.EmojiEvents, strings.missionsNavLabel, SquadEmerald, Modifier.weight(1f).testTag("lobby_missions_btn")) {
                                onNavigate(LobbyTab.MISSIONS)
                            }
                            LobbySideMiniBtn(Icons.Default.Explore, strings.rankLabel, CommandGold, Modifier.weight(1f).testTag("lobby_rank_btn")) {
                                onNavigate(LobbyTab.SOCIAL)
                            }
                        }
                    }

                    // Bottom-Left Visual Mode & Arena Card -> Opens Panel 2 (ModeSelectionScreen)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TacticalSlate.copy(alpha = 0.92f))
                            .border(1.5.dp, CommandGold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenModeSelection)
                            .padding(6.dp)
                            .testTag("lobby_mode_selector_card")
                    ) {
                        Image(
                            painter = painterResource(arenaDrawableRes(selectedMapId)),
                            contentDescription = activeArenaTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 76.dp, height = 64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = activeModeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = CommandGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeArenaTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedMode.defaultMaxPlayers} ${strings.playersSuffix}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = CyberCyan
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.selectMode, tint = CommandGold)
                    }
                }

                // Center: Large Live Animated Equipped Operative + Quick Switch Pills
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    CharacterOutfitPreviewCanvas(
                        atlas = atlas,
                        characterId = activeChar,
                        outfitId = profile.selectedOutfit,
                        weaponId = activeWeapon,
                        weaponSkinId = profile.selectedWeaponSkin,
                        transparentBg = true,
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .fillMaxHeight(0.95f)
                            .clickable { onNavigate(LobbyTab.WARDROBE) }
                            .testTag("lobby_hero_preview")
                    )

                    // Quick SEDO / MNO Character Switch Pill below feet
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ObsidianNight.copy(alpha = 0.78f))
                            .border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        CharacterId.entries.forEach { ch ->
                            val selected = activeChar == ch
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) CommandGold else Color.Transparent)
                                    .clickable { onSelectCharacter(ch) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("select_char_${ch.name.lowercase()}")
                            ) {
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(13.dp))
                                }
                                Text(
                                    text = if (ch == CharacterId.SEDO) "SEDO" else "MNO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) ObsidianNight else Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Right Column: Quick Play Cards + Giant Glowing Golden START Button
                Column(
                    modifier = Modifier.width(railWidth).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        // Online Quick Match Card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF10342A), TacticalSlate.copy(alpha = 0.92f))))
                                .border(1.dp, SquadEmerald.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .clickable(enabled = isNetworkConnected, onClick = onQuickMatch)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("lobby_quick_match_card")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = SquadEmerald, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.quickMatch, style = MaterialTheme.typography.labelMedium, color = SquadEmerald, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (isNetworkConnected) strings.onlineLabel else strings.offlineLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }

                        // Firing Range Quick Card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TacticalSlate.copy(alpha = 0.88f))
                                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenFiringRange)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("firing_range_button")
                        ) {
                            Icon(Icons.Default.TrackChanges, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                            Text(strings.firingRange, style = MaterialTheme.typography.labelMedium, color = CyberCyan, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Giant Glowing Gold START / LET'S GO! Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(66.dp)
                            .shadow(16.dp, RoundedCornerShape(14.dp), ambientColor = CommandGold, spotColor = CommandGold)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFD97706), CommandGold, Color(0xFFFDE047))
                                )
                            )
                            .border(2.dp, Color(0xFFFFF7CC), RoundedCornerShape(14.dp))
                            .clickable(onClick = onDeployMission)
                            .testTag("deploy_mission_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(30.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = strings.startHeroBtn,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = RajdhaniFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.5.sp
                                    ),
                                    color = ObsidianNight
                                )
                                Text(
                                    text = "« ${strings.letsGoSub} »",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ObsidianNight.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
            }

            // 3. Bottom Strip: World Chat Live Ticker + Quick Navigation + Designed by SAYED GAD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TacticalSlate.copy(alpha = 0.90f))
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val latestChat = globalChat.lastOrNull()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(0.32f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianNight.copy(alpha = 0.7f))
                        .clickable { onNavigate(LobbyTab.SOCIAL) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("lobby_world_chat_ticker")
                ) {
                    Text(
                        strings.worldChatLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CommandGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = latestChat?.let { "${it.senderName}: ${it.text}" } ?: strings.tagline,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(0.48f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LobbyBottomNavChip(Icons.Default.Groups, strings.navRooms, "nav_rooms") { onNavigate(LobbyTab.ROOMS) }
                    LobbyBottomNavChip(Icons.Default.Style, strings.navWardrobe, "nav_wardrobe") { onNavigate(LobbyTab.WARDROBE) }
                    LobbyBottomNavChip(Icons.Default.ShoppingBag, strings.navArsenal, "nav_store") { onNavigate(LobbyTab.STORE) }
                    LobbyBottomNavChip(Icons.Default.EmojiEvents, strings.navMissions, "nav_missions") { onNavigate(LobbyTab.MISSIONS) }
                    LobbyBottomNavChip(Icons.Default.CardGiftcard, strings.rewardsLabel, "nav_rewards") { onNavigate(LobbyTab.REWARDS) }
                    LobbyBottomNavChip(Icons.Default.Settings, strings.navSettings, "nav_settings") { onNavigate(LobbyTab.SETTINGS) }
                }

                Text(
                    text = strings.designedBy,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = CommandGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showEditCallsign) {
        AlertDialog(
            onDismissRequest = { showEditCallsign = false },
            containerColor = ArmoredSurface,
            title = { Text(strings.editCallsignTitle, color = CommandGold) },
            text = {
                OutlinedTextField(
                    value = callsignDraft,
                    onValueChange = { callsignDraft = it.take(20) },
                    label = { Text(strings.callsignHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("lobby_callsign_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCallsign(callsignDraft)
                        showEditCallsign = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight)
                ) { Text(strings.saveLabel, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditCallsign = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showBriefingDialog) {
        AlertDialog(
            onDismissRequest = { showBriefingDialog = false },
            containerColor = ArmoredSurface,
            title = { Text(strings.dispatchesTitle, color = CommandGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.tagline, color = CyberCyan, fontWeight = FontWeight.Bold)
                    Text(
                        if (language == AppLanguage.AR)
                            "• يمكنك تغيير شخصيتك (SEDO / MNO) وأسلحتك في أي وقت من الخزانة.\n• استخدم زر الطيران النفاث والأنفاق للتحرك التكتيكي السريع في الخريطة."
                        else
                            "• Switch between SEDO & MNO and customize weapons anytime from Wardrobe.\n• Use your Jetpack & Underground Tunnels for vertical tactical flanking.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showBriefingDialog = false }) { Text(strings.okButton) }
            }
        )
    }
}

@Composable
private fun LobbyTopIcon(
    icon: ImageVector,
    desc: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TacticalSlate.copy(alpha = 0.88f))
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun LobbySideMiniBtn(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TacticalSlate.copy(alpha = 0.88f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LobbyBottomNavChip(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(ObsidianNight.copy(alpha = 0.72f))
            .border(1.dp, BorderSubtle, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = CommandGold, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
