package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VoiceOverOff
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.FriendEntry
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.GlobalChatMessage
import com.example.model.LeaderboardEntry
import com.example.model.MatchHistoryRecord
import com.example.model.MissionProgress
import com.example.model.MultiplayerRoom
import com.example.model.PresenceEntry
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElevatedPanel
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

/**
 * Rooms Screen (Create Room / Join Room / Hot Rooms + Live Roster, WebRTC Voice & Chat)
 * Styled in Free Fire sharp translucent glass geometry with amber-gold & steel CTA buttons.
 */
@Composable
fun RoomsTab(
    profile: UserProfile,
    currentRoom: MultiplayerRoom?,
    roomPlayers: List<RoomPlayer>,
    roomMessages: List<RoomMessage>,
    waitingRooms: List<MultiplayerRoom>,
    presenceMap: Map<String, PresenceEntry>,
    isNetworkConnected: Boolean,
    micMuted: Boolean,
    speakerMuted: Boolean,
    speakingUids: Set<String>,
    mutedSpeakerUids: Set<String>,
    blockedForListenerUids: Set<String>,
    webrtcConnectedPeers: Int = 0,
    selectedMode: GameModeId,
    selectedMapId: String,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSelectMode: (GameModeId) -> Unit,
    onSelectMap: (String) -> Unit,
    onQuickMatch: () -> Unit,
    onCreateRoom: (Boolean) -> Unit,
    onJoinByCode: (String) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onToggleReady: (String, Boolean) -> Unit,
    onKickPlayer: (MultiplayerRoom, String) -> Unit,
    onStartMatch: (MultiplayerRoom) -> Unit,
    onLeaveRoom: (MultiplayerRoom) -> Unit,
    onSendRoomMessage: (String, String, String, String) -> Unit,
    onSetMicEnabled: (Boolean) -> Unit,
    onToggleSpeakerMute: () -> Unit,
    onToggleMuteIncomingPlayer: (String) -> Unit,
    onToggleBlockOutgoingPlayer: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetMicEnabled(true)
        } else {
            onSetMicEnabled(false)
            onShowToast(strings.micPermissionRequired)
        }
    }
    val handleMicToggle = {
        if (!micMuted) {
            onSetMicEnabled(false)
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                onSetMicEnabled(true)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    if (currentRoom != null) {
        val me = roomPlayers.firstOrNull { it.playerUid == profile.userId }
        val isHost = currentRoom.hostId == profile.userId
        var chatDraft by remember { mutableStateOf("") }
        var channel by remember { mutableStateOf("ROOM") }

        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Room Roster + Voice Chat Panel
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(FfGlassDeep)
                    .border(1.dp, FfGoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AsyncDrawableImage(
                            resId = arenaDrawableRes(currentRoom.mapId),
                            contentDescription = currentRoom.mapId,
                            contentScale = ContentScale.Crop,
                            sampleSize = 2,
                            rgb565 = true,
                            modifier = Modifier
                                .size(width = 72.dp, height = 46.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(0.8.dp, FfGoldBright, RoundedCornerShape(4.dp))
                        )
                        Column {
                            Text(strings.roomCodeLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(currentRoom.roomCode, style = MaterialTheme.typography.headlineSmall, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FfSteelSecondaryButton(
                            text = strings.copyCode,
                            icon = Icons.Default.ContentCopy,
                            height = 42.dp,
                            onClick = {
                                clipboard.setText(AnnotatedString(currentRoom.roomCode))
                                onShowToast(strings.copiedToast)
                            },
                            modifier = Modifier.testTag("copy_room_code_button")
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CrimsonAlert.copy(alpha = 0.18f))
                                .border(1.dp, CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .clickable { onLeaveRoom(currentRoom) }
                                .padding(horizontal = 12.dp)
                                .testTag("leave_room_button")
                        ) {
                            Text(strings.leaveRoom, color = CrimsonAlert, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                val modeName = GameModeId.entries.firstOrNull { it.wireKey == currentRoom.mode }?.let {
                    if (language == AppLanguage.AR) it.ar else it.en
                } ?: currentRoom.mode
                val mapName = GameCatalog.mapById(currentRoom.mapId).displayName(language)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$modeName • $mapName • ${roomPlayers.size}/${currentRoom.maxPlayers}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (webrtcConnectedPeers > 0) "${strings.webrtcLiveLabel} ($webrtcConnectedPeers)" else strings.webrtcConnectingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (webrtcConnectedPeers > 0) SquadEmerald else FfGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Free Fire Translucent Voice Controls (Mic ON/OFF + Speaker Audio ON/OFF)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (!micMuted) SquadEmerald.copy(alpha = 0.22f) else CrimsonAlert.copy(alpha = 0.18f))
                                .border(1.dp, if (!micMuted) SquadEmerald else CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .clickable(onClick = handleMicToggle)
                                .padding(horizontal = 10.dp)
                                .testTag("room_voice_mic_btn")
                        ) {
                            Icon(
                                imageVector = if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = if (micMuted) strings.micMutedLabel else strings.micOnLabel,
                                tint = if (micMuted) CrimsonAlert else SquadEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (micMuted) strings.micMutedLabel else strings.micOnLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (micMuted) CrimsonAlert else SquadEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (!speakerMuted) CyberCyan.copy(alpha = 0.18f) else CrimsonAlert.copy(alpha = 0.18f))
                                .border(1.dp, if (!speakerMuted) CyberCyan else CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                .clickable(onClick = onToggleSpeakerMute)
                                .padding(horizontal = 10.dp)
                                .testTag("room_voice_speaker_btn")
                        ) {
                            Icon(
                                imageVector = if (speakerMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (speakerMuted) strings.speakerMutedLabel else strings.speakerOnLabel,
                                tint = if (speakerMuted) CrimsonAlert else CyberCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (speakerMuted) strings.speakerMutedLabel else strings.speakerOnLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (speakerMuted) CrimsonAlert else CyberCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(roomPlayers, key = { it.playerUid }) { rp ->
                        val isSpeakingNow = rp.playerUid in speakingUids
                        val isIncomingMuted = rp.playerUid in mutedSpeakerUids
                        val isMyVoiceBlocked = rp.playerUid in blockedForListenerUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xB8121726))
                                .border(
                                    width = if (isSpeakingNow) 1.5.dp else 0.8.dp,
                                    color = if (isSpeakingNow) SquadEmerald else FfGlassBorder,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val isRpOnline = if (rp.playerUid == profile.userId) {
                                        isNetworkConnected
                                    } else {
                                        rp.online && isPresenceOnline(presenceMap[rp.playerUid])
                                    }
                                    PresenceStatusDot(online = isRpOnline)
                                    Text(
                                        text = "${rp.callsign} (${rp.characterId})${if (rp.playerUid == currentRoom.hostId) " ★" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSpeakingNow) SquadEmerald else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSpeakingNow) {
                                        Icon(
                                            Icons.Default.GraphicEq,
                                            contentDescription = strings.speakingLabel,
                                            tint = SquadEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${rp.team} • ${if (rp.ready) strings.readyLabel else strings.notReadyLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rp.ready) SquadEmerald else CyberCyan
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (rp.playerUid != profile.userId) {
                                    IconButton(
                                        onClick = { onToggleMuteIncomingPlayer(rp.playerUid) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isIncomingMuted) CrimsonAlert.copy(alpha = 0.22f) else Color(0xAA0C101A))
                                            .border(1.dp, if (isIncomingMuted) CrimsonAlert else CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                            .testTag("room_voice_mute_in_${rp.playerUid}")
                                    ) {
                                        Icon(
                                            imageVector = if (isIncomingMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (isIncomingMuted) strings.unmutePlayerLabel else strings.mutePlayerLabel,
                                            tint = if (isIncomingMuted) CrimsonAlert else CyberCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleBlockOutgoingPlayer(rp.playerUid) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isMyVoiceBlocked) FfGoldPrimary.copy(alpha = 0.22f) else Color(0xAA0C101A))
                                            .border(1.dp, if (isMyVoiceBlocked) FfGoldPrimary else SquadEmerald.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                            .testTag("room_voice_block_out_${rp.playerUid}")
                                    ) {
                                        Icon(
                                            imageVector = if (isMyVoiceBlocked) Icons.Default.VoiceOverOff else Icons.Default.RecordVoiceOver,
                                            contentDescription = if (isMyVoiceBlocked) strings.allowMyVoiceLabel else strings.blockMyVoiceLabel,
                                            tint = if (isMyVoiceBlocked) FfGoldBright else SquadEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (isHost && rp.playerUid != profile.userId) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CrimsonAlert.copy(alpha = 0.16f))
                                            .border(0.8.dp, CrimsonAlert.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                            .clickable { onKickPlayer(currentRoom, rp.playerUid) }
                                            .padding(horizontal = 10.dp)
                                            .testTag("kick_${rp.playerUid}")
                                    ) {
                                        Text(strings.kickPlayer, color = CrimsonAlert, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FfSteelSecondaryButton(
                        text = if (me?.ready == true) strings.readyLabel else strings.notReadyLabel,
                        icon = Icons.Default.CheckCircle,
                        height = 46.dp,
                        onClick = { onToggleReady(currentRoom.id, me?.ready ?: false) },
                        modifier = Modifier.weight(1f).testTag("room_ready_button")
                    )
                    if (isHost) {
                        FfGoldActionButton(
                            text = strings.startMatch,
                            icon = Icons.Default.PlayArrow,
                            height = 46.dp,
                            onClick = { onStartMatch(currentRoom) },
                            modifier = Modifier.weight(1f).testTag("room_start_match_button")
                        )
                    }
                }
            }

            // Right Room Chat Panel
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(FfGlassDark)
                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ROOM", "TEAM").forEach { ch ->
                        val sel = channel == ch
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sel) FfGoldPrimary else Color(0x99121622))
                                .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable { channel = ch }
                                .padding(horizontal = 14.dp)
                                .testTag("room_chat_ch_$ch")
                        ) {
                            Text(ch, color = if (sel) ObsidianNight else Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(roomMessages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xB8111622))
                                .border(0.6.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Text("[${msg.channel}] ${msg.senderName}", style = MaterialTheme.typography.labelSmall, color = FfGoldBright, fontWeight = FontWeight.Bold)
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text(strings.sendMessageHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("room_chat_input")
                    )
                    Button(
                        onClick = {
                            if (chatDraft.isNotBlank()) {
                                onSendRoomMessage(currentRoom.id, profile.callsign, channel, chatDraft)
                                chatDraft = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(52.dp).testTag("room_chat_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                    }
                }
            }
        }
        return
    }

    // No Active Room: Create / Join / Hot Rooms Split
    var roomTabIdx by remember { mutableIntStateOf(0) } // 0 = Create, 1 = Join by Code
    var joinCodeInput by remember { mutableStateOf("") }
    var createPublic by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Arena Preview Card + Create / Join Tabs
        Column(
            modifier = Modifier
                .weight(0.47f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDeep)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    0 to (strings.createRoom to "rooms_subtab_create"),
                    1 to (strings.joinRoom to "rooms_subtab_join")
                ).forEach { (idx, pair) ->
                    val (lbl, tag) = pair
                    val sel = roomTabIdx == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) FfGoldPrimary else Color(0x99121622))
                            .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { roomTabIdx = idx }
                            .testTag(tag)
                    ) {
                        Text(lbl, color = if (sel) ObsidianNight else Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }

            if (roomTabIdx == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, FfGoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                ) {
                    AsyncDrawableImage(
                        resId = arenaDrawableRes(selectedMapId),
                        contentDescription = GameCatalog.mapById(selectedMapId).displayName(language),
                        contentScale = ContentScale.Crop,
                        sampleSize = 2,
                        rgb565 = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.90f))))
                    )
                    Text(
                        text = "${if (language == AppLanguage.AR) selectedMode.ar else selectedMode.en} • ${GameCatalog.mapById(selectedMapId).displayName(language)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = FfGoldBright,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameModeId.entries) { m ->
                        val sel = selectedMode == m
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sel) FfGoldPrimary else Color(0x99121622))
                                .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable { onSelectMode(m) }
                                .padding(horizontal = 10.dp)
                                .testTag("room_mode_${m.wireKey}")
                        ) {
                            Text(
                                text = if (language == AppLanguage.AR) m.ar else m.en,
                                color = if (sel) ObsidianNight else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameCatalog.maps) { map ->
                        val sel = selectedMapId == map.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sel) CyberCyan else Color(0x99121622))
                                .border(0.8.dp, if (sel) Color.White else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable { onSelectMap(map.id) }
                                .padding(horizontal = 10.dp)
                                .testTag("room_map_${map.id}")
                        ) {
                            Text(
                                text = map.displayName(language),
                                color = if (sel) ObsidianNight else Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(true, strings.publicRoomLabel, Icons.Default.Public) to "room_public_chip",
                        Triple(false, strings.privateRoomLabel, Icons.Default.Lock) to "room_private_chip"
                    ).forEach { (triple, tag) ->
                        val (isPub, lbl, icon) = triple
                        val sel = createPublic == isPub
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (sel) FfGoldPrimary else Color(0x99121622))
                                .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                                .clickable { createPublic = isPub }
                                .testTag(tag)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (sel) ObsidianNight else FfGoldBright, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(lbl, color = if (sel) ObsidianNight else Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                FfGoldActionButton(
                    text = strings.createRoom,
                    icon = Icons.Default.Add,
                    height = 48.dp,
                    onClick = { onCreateRoom(createPublic) },
                    modifier = Modifier.fillMaxWidth().testTag("create_room_button")
                )
            } else {
                Text(strings.joinRoom, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = { joinCodeInput = it.uppercase().take(8) },
                    placeholder = { Text(strings.enterRoomCode) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_room_code_input")
                )
                FfGoldActionButton(
                    text = strings.confirm,
                    enabled = joinCodeInput.trim().length >= 4,
                    height = 48.dp,
                    onClick = { onJoinByCode(joinCodeInput) },
                    modifier = Modifier.fillMaxWidth().testTag("join_room_code_button")
                )
            }
        }

        // Right: Hot Rooms Browser + Quick Match CTA
        Column(
            modifier = Modifier
                .weight(0.53f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDark)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.hotRoomsTab, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                FfGoldActionButton(
                    text = strings.quickMatch,
                    icon = Icons.Default.Bolt,
                    enabled = isNetworkConnected,
                    height = 42.dp,
                    onClick = onQuickMatch,
                    modifier = Modifier.widthIn(min = 148.dp).testTag("quick_match_button")
                )
            }
            val visibleRooms = waitingRooms.filter { it.publicRoom }
            if (visibleRooms.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(strings.waitingPlayers, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibleRooms, key = { it.id }) { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xC2121726))
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncDrawableImage(
                                resId = arenaDrawableRes(r.mapId),
                                contentDescription = r.mapId,
                                contentScale = ContentScale.Crop,
                                sampleSize = 2,
                                rgb565 = true,
                                modifier = Modifier.size(width = 72.dp, height = 46.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${r.hostName} • ${r.roomCode}", style = MaterialTheme.typography.titleSmall, color = FfGoldBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${r.mode} • ${GameCatalog.mapById(r.mapId).displayName(language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("${r.memberUids.size}/${r.maxPlayers}", style = MaterialTheme.typography.labelLarge, color = CyberCyan, fontWeight = FontWeight.Bold)
                            FfGoldActionButton(
                                text = strings.joinRoom,
                                height = 40.dp,
                                onClick = { onJoinRoom(r) },
                                modifier = Modifier.testTag("join_public_${r.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Missions, Operative Career Stats, Milestones & Match History
 */
@Composable
fun MissionsHistoryTab(
    profile: UserProfile,
    missions: List<MissionProgress>,
    matchHistory: List<MatchHistoryRecord>,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onClaimMission: (MissionProgress) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onOpenDailyRewards: () -> Unit,
    onGoPlay: () -> Unit = {}
) {
    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var editingName by remember { mutableStateOf(false) }
    var subTab by remember { mutableIntStateOf(0) } // 0 = Daily Missions, 1 = Milestones/Achievements, 2 = Match History

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: Sub-tabs + Missions / Milestones / History
        Column(
            modifier = Modifier
                .weight(0.64f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDark)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple(0, strings.dailyMissionsTab, "missions_tab_daily"),
                    Triple(1, strings.milestonesTab, "missions_tab_milestones"),
                    Triple(2, strings.matchHistoryTitle, "missions_tab_history")
                ).forEach { (idx, label, tag) ->
                    val sel = subTab == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) FfGoldPrimary else Color(0x99121622))
                            .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { subTab = idx }
                            .padding(horizontal = 14.dp)
                            .testTag(tag)
                    ) {
                        Text(label, color = if (sel) ObsidianNight else Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }

            when (subTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(missions, key = { it.id }) { m ->
                            val done = m.progress >= m.target
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xC2121726))
                                    .border(0.8.dp, if (done) SquadEmerald.copy(alpha = 0.6f) else FfGlassBorder, RoundedCornerShape(4.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF1A2232))
                                        .border(1.dp, FfGoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(4.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("RP", style = MaterialTheme.typography.titleSmall, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${m.titleKey} (${m.resetPeriod})", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    LinearProgressIndicator(
                                        progress = { (m.progress.toFloat() / m.target.toFloat()).coerceIn(0f, 1f) },
                                        color = if (done) SquadEmerald else FfGoldPrimary,
                                        trackColor = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth(0.95f).height(5.dp)
                                    )
                                    Text("${m.progress}/${m.target} • +${m.rewardCoins} ${strings.coinsLabel}", style = MaterialTheme.typography.labelSmall, color = FfGoldBright)
                                }
                                if (done || m.claimed) {
                                    if (m.claimed) {
                                        FfSteelSecondaryButton(
                                            text = strings.claimedLabel,
                                            enabled = false,
                                            height = 42.dp,
                                            onClick = {},
                                            modifier = Modifier.testTag("claim_mission_${m.id}")
                                        )
                                    } else {
                                        FfGoldActionButton(
                                            text = strings.claimReward,
                                            height = 42.dp,
                                            onClick = { onClaimMission(m) },
                                            modifier = Modifier.testTag("claim_mission_${m.id}")
                                        )
                                    }
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(CyberCyan)
                                            .clickable(onClick = onGoPlay)
                                            .padding(horizontal = 14.dp)
                                            .testTag("go_mission_${m.id}")
                                    ) {
                                        Text(strings.goButton, color = ObsidianNight, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.achievementsTitle, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.Bold)
                        if (profile.completedAchievements.isEmpty()) {
                            Text(strings.noHistoryYet, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(profile.completedAchievements) { ach ->
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xC2172030))
                                            .border(0.8.dp, FfGoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = FfGoldBright, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(ach.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (matchHistory.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(strings.noHistoryYet, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(matchHistory, key = { it.id }) { mh ->
                                val won = mh.outcome == "VICTORY" || mh.outcome == "EXTRACTED"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xC2121726))
                                        .border(0.8.dp, if (won) SquadEmerald.copy(alpha = 0.4f) else FfGlassBorder, RoundedCornerShape(4.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${mh.mode} (${mh.characterId})", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text("${GameCatalog.mapById(mh.mapId).displayName(language)} • ${mh.kills}K", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(mh.outcome, style = MaterialTheme.typography.labelMedium, color = if (won) SquadEmerald else CrimsonAlert, fontWeight = FontWeight.ExtraBold)
                                        Text("+${mh.coinsEarned}c • +${mh.xpEarned}xp", style = MaterialTheme.typography.labelSmall, color = FfGoldBright)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Career Profile Card + Visual Daily Reward Banner
        Column(
            modifier = Modifier.weight(0.36f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(FfGlassDeep)
                    .border(0.8.dp, FfGoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editingName) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = callsignDraft,
                            onValueChange = { callsignDraft = it.take(24) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("callsign_input")
                        )
                        FfGoldActionButton(
                            text = strings.confirm,
                            height = 46.dp,
                            onClick = {
                                onUpdateCallsign(callsignDraft)
                                editingName = false
                            },
                            modifier = Modifier.testTag("save_callsign_button")
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${profile.callsign} • ${profile.rankTier}", style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { editingName = true }, modifier = Modifier.size(48.dp).testTag("edit_callsign_button")) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Callsign", tint = CyberCyan)
                        }
                    }
                }

                val kd = if (profile.deaths == 0L) profile.kills.toDouble() else profile.kills.toDouble() / profile.deaths.toDouble()
                val winRate = if (profile.matchesPlayed == 0L) 0 else ((profile.wins * 100L) / profile.matchesPlayed).toInt()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${strings.killsLabel}: ${profile.kills}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    Text("${strings.winsLabel}: ${profile.wins}", style = MaterialTheme.typography.bodySmall, color = SquadEmerald, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${strings.kdLabel}: ${"%.2f".format(kd)}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                    Text("${strings.winRateLabel}: $winRate%", style = MaterialTheme.typography.bodySmall, color = FfGoldBright, fontWeight = FontWeight.Bold)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, FfGoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenDailyRewards)
                    .testTag("missions_daily_btn")
            ) {
                AsyncDrawableImage(
                    resId = arenaDrawableRes("desert_battlefield"),
                    contentDescription = strings.dailyRewards,
                    contentScale = ContentScale.Crop,
                    rgb565 = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), ObsidianNight.copy(alpha = 0.92f))))
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(strings.dailyRewards, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                    Text(strings.streakPrompt, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 2)
                }
            }
        }
    }
}

@Composable
fun SocialLeaderboardTab(
    profile: UserProfile,
    leaderboard: List<LeaderboardEntry>,
    friends: List<FriendEntry>,
    globalChat: List<GlobalChatMessage>,
    presenceMap: Map<String, PresenceEntry>,
    strings: SenoLocalizedStrings,
    onAddFriend: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onSendGlobalChat: (String) -> Unit
) {
    var friendInput by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Leaderboard
        Column(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDeep)
                .border(0.8.dp, FfGoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.leaderboardTitle, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(leaderboard, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (entry.userId == profile.userId) Color(0xD829200E) else Color(0xB8121726))
                            .border(0.6.dp, if (entry.userId == profile.userId) FfGoldPrimary else FfGlassBorder, RoundedCornerShape(4.dp))
                            .padding(9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresenceStatusDot(online = isPresenceOnline(presenceMap[entry.id]))
                            Column {
                                Text("${entry.callsign} (${entry.selectedCharacter})", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${entry.rankTier} • LVL ${entry.level}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                            }
                        }
                        Text("${entry.score}", style = MaterialTheme.typography.titleSmall, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Friends
        Column(
            modifier = Modifier
                .weight(0.30f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDark)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.friendsTitle, style = MaterialTheme.typography.titleMedium, color = SquadEmerald, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = friendInput,
                    onValueChange = { friendInput = it },
                    placeholder = { Text(strings.addFriendHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("friend_input")
                )
                IconButton(
                    onClick = {
                        if (friendInput.isNotBlank()) {
                            onAddFriend(friendInput)
                            friendInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(SquadEmerald.copy(alpha = 0.16f))
                        .border(0.8.dp, SquadEmerald.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .testTag("add_friend_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = SquadEmerald)
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(friends, key = { it.id }) { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xB8121726))
                            .border(0.6.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PresenceStatusDot(online = isPresenceOnline(presenceMap[f.id]))
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Group, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(f.callsign, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                        IconButton(onClick = { onRemoveFriend(f.id) }, modifier = Modifier.size(48.dp).testTag("remove_friend_${f.id}")) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }

        // Global Tactical Chat
        Column(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDark)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.globalChatTitle, style = MaterialTheme.typography.titleMedium, color = CyberCyan, fontWeight = FontWeight.ExtraBold)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(globalChat, key = { it.id }) { msg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xB8121726))
                            .border(0.6.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        Text("${msg.senderName} [${msg.rankTier}]", style = MaterialTheme.typography.labelSmall, color = FfGoldBright, fontWeight = FontWeight.Bold)
                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    placeholder = { Text(strings.sendMessageHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("global_chat_input")
                )
                Button(
                    onClick = {
                        if (chatInput.isNotBlank()) {
                            onSendGlobalChat(chatInput)
                            chatInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FfGoldPrimary, contentColor = ObsidianNight),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.height(52.dp).testTag("global_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                }
            }
        }
    }
}

@Composable
fun DailyRewardsDialog(
    profile: UserProfile,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    }
    val alreadyClaimedToday = profile.lastDailyClaimDay == today
    val currentDay = ((profile.dailyStreak % 7L) + 1L).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSlate,
        title = { Text(strings.dailyRewards, color = FfGoldBright, fontWeight = FontWeight.ExtraBold) },
        text = {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(GameCatalog.dailyRewards, key = { it.day }) { reward ->
                    val claimedPast = reward.day <= profile.dailyStreak.toInt()
                    val isNext = reward.day == currentDay && !alreadyClaimedToday
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(86.dp)
                            .background(if (isNext) ElevatedPanel else TacticalSlate, RoundedCornerShape(4.dp))
                            .border(
                                1.dp,
                                when {
                                    isNext -> FfGoldBright
                                    claimedPast -> SquadEmerald
                                    else -> BorderSubtle
                                },
                                RoundedCornerShape(4.dp)
                            )
                            .padding(8.dp)
                    ) {
                        Text("${strings.dayLabel} ${reward.day}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                        Spacer(Modifier.height(4.dp))
                        Image(bitmap = atlas.coin.bitmap, contentDescription = null, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(if (language == AppLanguage.AR) reward.labelAr else reward.labelEn, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            FfGoldActionButton(
                text = if (alreadyClaimedToday) strings.claimedLabel else strings.claimReward,
                enabled = !alreadyClaimedToday,
                height = 44.dp,
                onClick = onClaim,
                modifier = Modifier.testTag("claim_daily_reward_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(strings.cancel)
            }
        }
    )
}
