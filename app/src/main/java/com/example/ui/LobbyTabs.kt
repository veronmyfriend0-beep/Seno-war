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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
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

/**
 * Panel 3 — Rooms Screen (Create Room / Join Room / Hot Rooms + Live Roster & Chat)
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
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(0.56f).fillMaxHeight().border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(
                                painter = painterResource(arenaDrawableRes(currentRoom.mapId)),
                                contentDescription = currentRoom.mapId,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 74.dp, height = 48.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Column {
                                Text(strings.roomCodeLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(currentRoom.roomCode, style = MaterialTheme.typography.headlineSmall, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(currentRoom.roomCode))
                                    onShowToast(strings.copiedToast)
                                },
                                modifier = Modifier.height(48.dp).testTag("copy_room_code_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = strings.copyCode, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copyCode)
                            }
                            OutlinedButton(
                                onClick = { onLeaveRoom(currentRoom) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                                modifier = Modifier.height(48.dp).testTag("leave_room_button")
                            ) {
                                Text(strings.leaveRoom)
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
                        Text(
                            "$modeName • $mapName • ${roomPlayers.size}/${currentRoom.maxPlayers}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberCyan,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // PUBG Global Squad Voice Controls (Mic ON/OFF + Speaker Audio ON/OFF)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!micMuted) SquadEmerald.copy(alpha = 0.2f) else CrimsonAlert.copy(alpha = 0.16f))
                                    .border(1.dp, if (!micMuted) SquadEmerald else CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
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
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (!speakerMuted) CyberCyan.copy(alpha = 0.18f) else CrimsonAlert.copy(alpha = 0.16f))
                                    .border(1.dp, if (!speakerMuted) CyberCyan else CrimsonAlert.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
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
                                    .background(TacticalSlate, RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSpeakingNow) 1.5.dp else 1.dp,
                                        color = if (isSpeakingNow) SquadEmerald else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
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
                                        // Button 1 next to player name: Mute/Unmute listening to them (عدم سماعه)
                                        IconButton(
                                            onClick = { onToggleMuteIncomingPlayer(rp.playerUid) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isIncomingMuted) CrimsonAlert.copy(alpha = 0.22f)
                                                    else ObsidianNight.copy(alpha = 0.55f)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isIncomingMuted) CrimsonAlert else CyberCyan.copy(alpha = 0.45f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .testTag("room_voice_mute_in_${rp.playerUid}")
                                        ) {
                                            Icon(
                                                imageVector = if (isIncomingMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = if (isIncomingMuted) strings.unmutePlayerLabel else strings.mutePlayerLabel,
                                                tint = if (isIncomingMuted) CrimsonAlert else CyberCyan,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        // Button 2 next to player name: Block/Allow them hearing MY voice (منع سماعي له)
                                        IconButton(
                                            onClick = { onToggleBlockOutgoingPlayer(rp.playerUid) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isMyVoiceBlocked) CommandGold.copy(alpha = 0.22f)
                                                    else ObsidianNight.copy(alpha = 0.55f)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isMyVoiceBlocked) CommandGold else SquadEmerald.copy(alpha = 0.45f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .testTag("room_voice_block_out_${rp.playerUid}")
                                        ) {
                                            Icon(
                                                imageVector = if (isMyVoiceBlocked) Icons.Default.VoiceOverOff else Icons.Default.RecordVoiceOver,
                                                contentDescription = if (isMyVoiceBlocked) strings.allowMyVoiceLabel else strings.blockMyVoiceLabel,
                                                tint = if (isMyVoiceBlocked) CommandGold else SquadEmerald,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    if (isHost && rp.playerUid != profile.userId) {
                                        OutlinedButton(
                                            onClick = { onKickPlayer(currentRoom, rp.playerUid) },
                                            modifier = Modifier.height(48.dp).testTag("kick_${rp.playerUid}")
                                        ) {
                                            Text(strings.kickPlayer, color = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onToggleReady(currentRoom.id, me?.ready ?: false) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("room_ready_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (me?.ready == true) SquadEmerald else TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text(if (me?.ready == true) strings.readyLabel else strings.notReadyLabel)
                        }
                        if (isHost) {
                            Button(
                                onClick = { onStartMatch(currentRoom) },
                                colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("room_start_match_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.startMatch, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(0.44f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ROOM", "TEAM").forEach { ch ->
                            FilterChip(
                                selected = channel == ch,
                                onClick = { channel = ch },
                                label = { Text(ch) },
                                modifier = Modifier.height(48.dp).testTag("room_chat_ch_$ch")
                            )
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(roomMessages, key = { it.id }) { msg ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalSlate, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text("[${msg.channel}] ${msg.senderName}", style = MaterialTheme.typography.labelSmall, color = CommandGold)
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
                            modifier = Modifier.height(52.dp).testTag("room_chat_send")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                        }
                    }
                }
            }
        }
        return
    }

    // No Active Room: Panel 3 Create / Join / Hot Rooms Split
    var roomTabIdx by remember { mutableIntStateOf(0) } // 0 = Create, 1 = Join by Code
    var joinCodeInput by remember { mutableStateOf("") }
    var createPublic by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Arena Preview Card + Create / Join Tabs
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.47f).fillMaxHeight().border(1.dp, CommandGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = roomTabIdx == 0,
                        onClick = { roomTabIdx = 0 },
                        label = { Text(strings.createRoom) },
                        modifier = Modifier.height(48.dp).testTag("rooms_subtab_create")
                    )
                    FilterChip(
                        selected = roomTabIdx == 1,
                        onClick = { roomTabIdx = 1 },
                        label = { Text(strings.joinRoom) },
                        modifier = Modifier.height(48.dp).testTag("rooms_subtab_join")
                    )
                }

                if (roomTabIdx == 0) {
                    // Arena Artwork Preview Card + Controls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painterResource(arenaDrawableRes(selectedMapId)),
                            contentDescription = GameCatalog.mapById(selectedMapId).displayName(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.86f))))
                        )
                        Text(
                            text = "${if (language == AppLanguage.AR) selectedMode.ar else selectedMode.en} • ${GameCatalog.mapById(selectedMapId).displayName(language)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = CommandGold,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GameModeId.entries) { m ->
                            FilterChip(
                                selected = selectedMode == m,
                                onClick = { onSelectMode(m) },
                                label = { Text(if (language == AppLanguage.AR) m.ar else m.en) },
                                modifier = Modifier.height(48.dp).testTag("room_mode_${m.wireKey}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GameCatalog.maps) { map ->
                            FilterChip(
                                selected = selectedMapId == map.id,
                                onClick = { onSelectMap(map.id) },
                                label = { Text(map.displayName(language)) },
                                modifier = Modifier.height(48.dp).testTag("room_map_${map.id}")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = createPublic,
                            onClick = { createPublic = true },
                            label = { Text(strings.publicRoomLabel) },
                            leadingIcon = { Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp).testTag("room_public_chip")
                        )
                        FilterChip(
                            selected = !createPublic,
                            onClick = { createPublic = false },
                            label = { Text(strings.privateRoomLabel) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp).testTag("room_private_chip")
                        )
                    }
                    Button(
                        onClick = { onCreateRoom(createPublic) },
                        colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_room_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.createRoom, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Text(strings.joinRoom, style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().take(8) },
                        placeholder = { Text(strings.enterRoomCode) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("join_room_code_input")
                    )
                    Button(
                        onClick = { onJoinByCode(joinCodeInput) },
                        enabled = joinCodeInput.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("join_room_code_button")
                    ) {
                        Text(strings.confirm, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Right: Hot Rooms Browser + Quick Match CTA
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.53f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.hotRoomsTab, style = MaterialTheme.typography.titleMedium, color = CommandGold, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onQuickMatch,
                        enabled = isNetworkConnected,
                        colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = ObsidianNight),
                        modifier = Modifier.height(48.dp).testTag("quick_match_button")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.quickMatch, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TacticalSlate)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(arenaDrawableRes(r.mapId)),
                                    contentDescription = r.mapId,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 74.dp, height = 50.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.hostName} • ${r.roomCode}", style = MaterialTheme.typography.titleSmall, color = CommandGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${r.mode} • ${GameCatalog.mapById(r.mapId).displayName(language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("${r.memberUids.size}/${r.maxPlayers}", style = MaterialTheme.typography.labelLarge, color = CyberCyan, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { onJoinRoom(r) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                                    modifier = Modifier.height(48.dp).testTag("join_public_${r.id}")
                                ) {
                                    Text(strings.joinRoom, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Panel 4 — Missions, Operative Career Stats, Milestones & Match History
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

    Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Sub-tabs + Missions / Milestones / History
        Column(
            modifier = Modifier.weight(0.64f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text(strings.dailyMissionsTab) },
                    modifier = Modifier.height(48.dp).testTag("missions_tab_daily")
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text(strings.milestonesTab) },
                    modifier = Modifier.height(48.dp).testTag("missions_tab_milestones")
                )
                FilterChip(
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    label = { Text(strings.matchHistoryTitle) },
                    modifier = Modifier.height(48.dp).testTag("missions_tab_history")
                )
            }

            when (subTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(missions, key = { it.id }) { m ->
                            val done = m.progress >= m.target
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ElevatedPanel)
                                            .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("RP", style = MaterialTheme.typography.titleSmall, color = CommandGold, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${m.titleKey} (${m.resetPeriod})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        LinearProgressIndicator(
                                            progress = { (m.progress.toFloat() / m.target.toFloat()).coerceIn(0f, 1f) },
                                            color = if (done) SquadEmerald else CommandGold,
                                            modifier = Modifier.fillMaxWidth(0.95f)
                                        )
                                        Text("${m.progress}/${m.target} • +${m.rewardCoins} ${strings.coinsLabel}", style = MaterialTheme.typography.labelSmall, color = CommandGold)
                                    }
                                    if (done || m.claimed) {
                                        Button(
                                            onClick = { onClaimMission(m) },
                                            enabled = !m.claimed,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (m.claimed) TacticalSlate else SquadEmerald,
                                                contentColor = if (m.claimed) SquadEmerald else ObsidianNight
                                            ),
                                            modifier = Modifier.height(48.dp).testTag("claim_mission_${m.id}")
                                        ) {
                                            Text(if (m.claimed) strings.claimedLabel else strings.claimReward, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        Button(
                                            onClick = onGoPlay,
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = ObsidianNight),
                                            modifier = Modifier.height(48.dp).testTag("go_mission_${m.id}")
                                        ) {
                                            Text(strings.goButton, fontWeight = FontWeight.Bold)
                                        }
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
                        Text(strings.achievementsTitle, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                        if (profile.completedAchievements.isEmpty()) {
                            Text(strings.noHistoryYet, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(profile.completedAchievements) { ach ->
                                    Card(colors = CardDefaults.cardColors(containerColor = ElevatedPanel)) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CommandGold, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(ach.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White)
                                        }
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ArmoredSurface, RoundedCornerShape(10.dp))
                                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${mh.mode} (${mh.characterId})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("${GameCatalog.mapById(mh.mapId).displayName(language)} • ${mh.kills}K", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val won = mh.outcome == "VICTORY" || mh.outcome == "EXTRACTED"
                                        Text(mh.outcome, style = MaterialTheme.typography.labelMedium, color = if (won) SquadEmerald else CrimsonAlert)
                                        Text("+${mh.coinsEarned}c • +${mh.xpEarned}xp", style = MaterialTheme.typography.labelSmall, color = CommandGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Career Profile Card + Visual Reward Banner
        Column(
            modifier = Modifier.weight(0.36f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, CommandGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingName) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = callsignDraft,
                                onValueChange = { callsignDraft = it.take(24) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("callsign_input")
                            )
                            Button(
                                onClick = {
                                    onUpdateCallsign(callsignDraft)
                                    editingName = false
                                },
                                modifier = Modifier.height(48.dp).testTag("save_callsign_button")
                            ) { Text(strings.confirm) }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${profile.callsign} • ${profile.rankTier}", style = MaterialTheme.typography.titleMedium, color = CommandGold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { editingName = true }, modifier = Modifier.size(48.dp).testTag("edit_callsign_button")) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Callsign", tint = CyberCyan)
                            }
                        }
                    }

                    val kd = if (profile.deaths == 0L) profile.kills.toDouble() else profile.kills.toDouble() / profile.deaths.toDouble()
                    val winRate = if (profile.matchesPlayed == 0L) 0 else ((profile.wins * 100L) / profile.matchesPlayed).toInt()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.killsLabel}: ${profile.kills}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        Text("${strings.winsLabel}: ${profile.wins}", style = MaterialTheme.typography.bodySmall, color = SquadEmerald)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.kdLabel}: ${"%.2f".format(kd)}", style = MaterialTheme.typography.bodySmall, color = CyberCyan)
                        Text("${strings.winRateLabel}: $winRate%", style = MaterialTheme.typography.bodySmall, color = CommandGold)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, CommandGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenDailyRewards)
                    .testTag("missions_daily_btn")
            ) {
                Image(
                    painter = painterResource(arenaDrawableRes("desert_battlefield")),
                    contentDescription = strings.dailyRewards,
                    contentScale = ContentScale.Crop,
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
                    Text(strings.dailyRewards, style = MaterialTheme.typography.titleMedium, color = CommandGold, fontWeight = FontWeight.ExtraBold)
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

    Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Leaderboard
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(0.35f).fillMaxHeight().border(1.dp, CommandGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.leaderboardTitle, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(leaderboard, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (entry.userId == profile.userId) ElevatedPanel else TacticalSlate,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp),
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
                            Text("${entry.score}", style = MaterialTheme.typography.titleSmall, color = CommandGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Friends
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(0.30f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.friendsTitle, style = MaterialTheme.typography.titleMedium, color = SquadEmerald)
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
                        modifier = Modifier.size(48.dp).testTag("add_friend_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", tint = SquadEmerald)
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(friends, key = { it.id }) { f ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TacticalSlate, RoundedCornerShape(10.dp))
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
        }

        // Global Tactical Chat
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(0.35f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.globalChatTitle, style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(globalChat, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TacticalSlate, RoundedCornerShape(8.dp))
                                .padding(8.dp)
                        ) {
                            Text("${msg.senderName} [${msg.rankTier}]", style = MaterialTheme.typography.labelSmall, color = CommandGold)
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
                        modifier = Modifier.height(52.dp).testTag("global_chat_send")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
                    }
                }
            }
        }
    }
}

/**
 * Panel 6 — Clean 5-Tab Settings (Graphics / Controls / Sensitivity / Audio / Language + Apply)
 */
@Composable
fun SettingsTab(
    settings: GameSettings,
    strings: SenoLocalizedStrings,
    onLanguage: (AppLanguage) -> Unit,
    onQuality: (GraphicsQuality) -> Unit,
    onHandedness: (ControlHandedness) -> Unit,
    onSensitivity: (Float) -> Unit,
    onControlOpacity: (Float) -> Unit,
    onSfx: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onBloodVfx: (Float) -> Unit,
    onApplyNotify: () -> Unit = {}
) {
    var activeCat by remember { mutableIntStateOf(0) } // 0=Graphics, 1=Controls, 2=Sensitivity, 3=Audio, 4=Language

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 5-Tab Horizontal Bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val cats = listOf(
                0 to strings.settingsGraphics,
                1 to strings.settingsControls,
                2 to strings.settingsSensitivity,
                3 to strings.audioTab,
                4 to strings.languageShortLabel
            )
            items(cats) { (idx, label) ->
                FilterChip(
                    selected = activeCat == idx,
                    onClick = { activeCat = idx },
                    label = { Text(label) },
                    modifier = Modifier.height(48.dp).testTag("settings_cat_$idx")
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (activeCat) {
                        0 -> {
                            Text(strings.settingsGraphics, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GraphicsQuality.entries.forEach { q ->
                                    val label = when (q) {
                                        GraphicsQuality.LOW -> strings.qualityLow
                                        GraphicsQuality.MEDIUM -> strings.qualityMedium
                                        GraphicsQuality.HIGH -> strings.qualityHigh
                                    }
                                    FilterChip(
                                        selected = settings.graphicsQuality == q,
                                        onClick = { onQuality(q) },
                                        label = { Text(label) },
                                        modifier = Modifier.height(48.dp).testTag("settings_quality_${q.name}")
                                    )
                                }
                            }
                            Text("${strings.settingsBloodVfx}: ${(settings.bloodVfxIntensity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = CyberCyan)
                            Slider(
                                value = settings.bloodVfxIntensity,
                                onValueChange = onBloodVfx,
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("settings_blood_slider")
                            )
                        }
                        1 -> {
                            Text(strings.settingsControls, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ControlHandedness.entries.forEach { h ->
                                    FilterChip(
                                        selected = settings.controlHandedness == h,
                                        onClick = { onHandedness(h) },
                                        label = { Text(if (h == ControlHandedness.RIGHT_HANDED) strings.rightHanded else strings.leftHanded) },
                                        modifier = Modifier.height(48.dp).testTag("settings_hand_${h.name}")
                                    )
                                }
                            }
                            Text("${strings.settingsControlOpacity}: ${(settings.controlOpacity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = CyberCyan)
                            Slider(
                                value = settings.controlOpacity,
                                onValueChange = onControlOpacity,
                                valueRange = 0.35f..1f,
                                modifier = Modifier.testTag("settings_opacity_slider")
                            )
                        }
                        2 -> {
                            Text("${strings.settingsSensitivity}: ${"%.2f".format(settings.joystickSensitivity)}x", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                            Slider(
                                value = settings.joystickSensitivity,
                                onValueChange = onSensitivity,
                                valueRange = 0.6f..1.8f,
                                modifier = Modifier.testTag("settings_sensitivity_slider")
                            )
                        }
                        3 -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.settingsSfx, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Switch(checked = settings.sfxEnabled, onCheckedChange = onSfx, modifier = Modifier.testTag("settings_sfx_switch"))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.settingsMusic, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Switch(checked = settings.musicEnabled, onCheckedChange = onMusic, modifier = Modifier.testTag("settings_music_switch"))
                            }
                        }
                        else -> {
                            Text(strings.settingsLanguage, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = settings.language == lang,
                                        onClick = { onLanguage(lang) },
                                        label = { Text(lang.label) },
                                        modifier = Modifier.height(48.dp).testTag("settings_lang_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onApplyNotify,
                        colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                        modifier = Modifier.width(150.dp).height(48.dp).testTag("settings_apply_btn")
                    ) {
                        Text(strings.applyLabel, fontWeight = FontWeight.ExtraBold)
                    }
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
        title = { Text(strings.dailyRewards, color = CommandGold) },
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
                            .background(
                                if (isNext) ElevatedPanel else TacticalSlate,
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                1.dp,
                                when {
                                    isNext -> CommandGold
                                    claimedPast -> SquadEmerald
                                    else -> BorderSubtle
                                },
                                RoundedCornerShape(12.dp)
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
            Button(
                onClick = onClaim,
                enabled = !alreadyClaimedToday,
                colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                modifier = Modifier.height(48.dp).testTag("claim_daily_reward_button")
            ) {
                Text(if (alreadyClaimedToday) strings.claimedLabel else strings.claimReward, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(strings.cancel)
            }
        }
    )
}
