package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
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
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.StoreItem
import com.example.model.StoreTransaction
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

@Composable
fun RoomsTab(
    profile: UserProfile,
    currentRoom: MultiplayerRoom?,
    roomPlayers: List<RoomPlayer>,
    roomMessages: List<RoomMessage>,
    waitingRooms: List<MultiplayerRoom>,
    selectedMode: GameModeId,
    selectedMapId: String,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSelectMode: (GameModeId) -> Unit,
    onSelectMap: (String) -> Unit,
    onCreateRoom: (Boolean) -> Unit,
    onJoinByCode: (String) -> Unit,
    onJoinRoom: (MultiplayerRoom) -> Unit,
    onToggleReady: (String, Boolean) -> Unit,
    onKickPlayer: (MultiplayerRoom, String) -> Unit,
    onStartMatch: (MultiplayerRoom) -> Unit,
    onLeaveRoom: (MultiplayerRoom) -> Unit,
    onSendRoomMessage: (String, String, String, String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current

    if (currentRoom != null) {
        val me = roomPlayers.firstOrNull { it.playerUid == profile.userId }
        val isHost = currentRoom.hostId == profile.userId
        var chatDraft by remember { mutableStateOf("") }
        var channel by remember { mutableStateOf("ROOM") }

        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Room Info & Player Roster
            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(0.56f).fillMaxHeight().border(1.dp, CommandGold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.roomCodeLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(currentRoom.roomCode, style = MaterialTheme.typography.headlineMedium, color = CommandGold, fontWeight = FontWeight.ExtraBold)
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
                    Text("$modeName • $mapName • ${roomPlayers.size}/${currentRoom.maxPlayers}", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(roomPlayers, key = { it.playerUid }) { rp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalSlate, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rp.callsign} (${rp.characterId})${if (rp.playerUid == currentRoom.hostId) " ★" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(rp.team, style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (rp.ready) strings.readyLabel else strings.notReadyLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rp.ready) SquadEmerald else TextSecondary
                                    )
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

            // Right: Live Room & Team Chat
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

    // No Active Room: Create / Join / Browse Public Rooms
    var joinCodeInput by remember { mutableStateOf("") }
    var createPublic by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Create or Join Room
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.45f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.createRoom, style = MaterialTheme.typography.titleMedium, color = CommandGold)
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
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.createRoom, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(4.dp))
                Text(strings.joinRoom, style = MaterialTheme.typography.titleSmall, color = CyberCyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it.uppercase().take(8) },
                        placeholder = { Text(strings.enterRoomCode) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("join_room_code_input")
                    )
                    Button(
                        onClick = { onJoinByCode(joinCodeInput) },
                        enabled = joinCodeInput.trim().length >= 4,
                        modifier = Modifier.height(52.dp).testTag("join_room_code_button")
                    ) {
                        Text(strings.confirm)
                    }
                }
            }
        }

        // Right: Public Waiting Rooms List
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.55f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.quickMatch, style = MaterialTheme.typography.titleMedium, color = CyberCyan)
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
                                    .background(TacticalSlate, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${r.hostName} • ${r.roomCode}", style = MaterialTheme.typography.titleSmall, color = CommandGold)
                                    Text("${r.mode} • ${GameCatalog.mapById(r.mapId).displayName(language)} (${r.memberUids.size}/${r.maxPlayers})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Button(
                                    onClick = { onJoinRoom(r) },
                                    modifier = Modifier.height(48.dp).testTag("join_public_${r.id}")
                                ) {
                                    Text(strings.joinRoom)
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
fun StoreArsenalTab(
    profile: UserProfile,
    transactions: List<StoreTransaction>,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onPurchaseOrEquip: (StoreItem) -> Unit
) {
    var pendingItem by remember { mutableStateOf<StoreItem?>(null) }
    var subView by remember { mutableStateOf(0) } // 0 = Cosmetics Store, 1 = Weapons & Attachments, 2 = Transactions

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subView == 0,
                onClick = { subView = 0 },
                label = { Text(strings.storeTitle) },
                leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.height(48.dp).testTag("tab_store_cosmetics")
            )
            FilterChip(
                selected = subView == 1,
                onClick = { subView = 1 },
                label = { Text(strings.arsenalTitle) },
                leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.height(48.dp).testTag("tab_store_arsenal")
            )
            FilterChip(
                selected = subView == 2,
                onClick = { subView = 2 },
                label = { Text(strings.transactionsTitle) },
                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.height(48.dp).testTag("tab_store_transactions")
            )
        }

        when (subView) {
            0 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(GameCatalog.storeItems, key = { it.id }) { item ->
                        val owned = item.id in profile.unlockedCosmetics
                        val equipped = item.id == profile.selectedOutfit || item.id == profile.selectedWeaponSkin
                        val title = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                        val desc = if (language == AppLanguage.AR) item.descAr else item.descEn

                        Card(
                            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.border(
                                1.5.dp,
                                if (equipped) SquadEmerald else item.accentColor.copy(alpha = 0.45f),
                                RoundedCornerShape(14.dp)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (language == AppLanguage.AR) item.rarity.ar else item.rarity.en,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(item.rarity.colorHex)
                                    )
                                    Text(
                                        item.targetCharacter?.name ?: if (language == AppLanguage.AR) item.type.ar else item.type.en,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Button(
                                    onClick = {
                                        if (owned) onPurchaseOrEquip(item) else pendingItem = item
                                    },
                                    enabled = !equipped && (owned || profile.coins >= item.priceCoins),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            equipped -> SquadEmerald
                                            owned -> CyberCyan
                                            else -> CommandGold
                                        },
                                        contentColor = ObsidianNight
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("store_btn_${item.id}")
                                ) {
                                    if (!owned) {
                                        Image(bitmap = atlas.uiCoin.bitmap, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = when {
                                            equipped -> strings.equippedLabel
                                            owned -> strings.equipButton
                                            profile.coins < item.priceCoins -> "${item.priceCoins} • ${strings.insufficientCoins}"
                                            else -> "${strings.buyButton} ${item.priceCoins}"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 240.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(GameCatalog.weapons, key = { it.id }) { w ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.border(1.dp, w.accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(w.displayName(language), style = MaterialTheme.typography.titleSmall, color = w.accentColor)
                                Text(
                                    "${if (language == AppLanguage.AR) w.category.ar else w.category.en} • ${w.ammoType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text("${strings.dmgShort} ${w.damage}${if (w.pellets > 1) " x${w.pellets}" else ""} • ${strings.magShort} ${w.magSize}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                                if (w.defaultAttachments.isNotEmpty()) {
                                    Text(
                                        w.defaultAttachments.joinToString(", ") { if (language == AppLanguage.AR) it.ar else it.en },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyberCyan,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(transactions, key = { it.id }) { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArmoredSurface, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tx.itemId, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(tx.itemType, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Text("-${tx.costCoins} • Bal ${tx.balanceAfter}", style = MaterialTheme.typography.labelMedium, color = CommandGold)
                        }
                    }
                }
            }
        }
    }

    pendingItem?.let { item ->
        val itemName = if (language == AppLanguage.AR) item.nameAr else item.nameEn
        AlertDialog(
            onDismissRequest = { pendingItem = null },
            title = { Text(strings.confirmPurchase) },
            text = { Text("$itemName — ${item.priceCoins} ${strings.coinsLabel}") },
            confirmButton = {
                Button(
                    onClick = {
                        onPurchaseOrEquip(item)
                        pendingItem = null
                    },
                    modifier = Modifier.height(48.dp).testTag("confirm_purchase_button")
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingItem = null }, modifier = Modifier.height(48.dp)) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
fun MissionsHistoryTab(
    profile: UserProfile,
    missions: List<MissionProgress>,
    matchHistory: List<MatchHistoryRecord>,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onClaimMission: (MissionProgress) -> Unit,
    onUpdateCallsign: (String) -> Unit,
    onOpenDailyRewards: () -> Unit
) {
    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var editingName by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Profile Stats + Callsign + Daily Rewards + Missions
        Column(
            modifier = Modifier.weight(0.54f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, CommandGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editingName) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${profile.callsign} • ${profile.rankTier}", style = MaterialTheme.typography.titleMedium, color = CommandGold)
                                IconButton(onClick = { editingName = true }, modifier = Modifier.size(48.dp).testTag("edit_callsign_button")) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Callsign", tint = CyberCyan)
                                }
                            }
                        }
                        OutlinedButton(onClick = onOpenDailyRewards, modifier = Modifier.height(48.dp).testTag("missions_daily_btn")) {
                            Text(strings.dailyRewards)
                        }
                    }

                    val kd = if (profile.deaths == 0L) profile.kills.toDouble() else profile.kills.toDouble() / profile.deaths.toDouble()
                    val winRate = if (profile.matchesPlayed == 0L) 0 else ((profile.wins * 100L) / profile.matchesPlayed).toInt()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${strings.killsLabel}: ${profile.kills}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("${strings.winsLabel}: ${profile.wins}", style = MaterialTheme.typography.bodyMedium, color = SquadEmerald)
                        Text("${strings.kdLabel}: ${"%.2f".format(kd)}", style = MaterialTheme.typography.bodyMedium, color = CyberCyan)
                        Text("${strings.winRateLabel}: $winRate%", style = MaterialTheme.typography.bodyMedium, color = CommandGold)
                    }
                }
            }

            Text(strings.missionsTitle, style = MaterialTheme.typography.titleMedium, color = CyberCyan)
            missions.forEach { m ->
                val done = m.progress >= m.target
                Card(
                    colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${m.titleKey} (${m.resetPeriod})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            LinearProgressIndicator(
                                progress = { (m.progress.toFloat() / m.target.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(0.9f)
                            )
                            Text("${m.progress}/${m.target} • +${m.rewardCoins} ${strings.coinsLabel}", style = MaterialTheme.typography.labelSmall, color = CommandGold)
                        }
                        Button(
                            onClick = { onClaimMission(m) },
                            enabled = done && !m.claimed,
                            modifier = Modifier.height(48.dp).testTag("claim_mission_${m.id}")
                        ) {
                            Text(if (m.claimed) strings.claimedLabel else strings.claimReward)
                        }
                    }
                }
            }

            if (profile.completedAchievements.isNotEmpty()) {
                Text(strings.achievementsTitle, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(profile.completedAchievements) { ach ->
                        Card(colors = CardDefaults.cardColors(containerColor = ElevatedPanel)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CommandGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(ach.replace("_", " ").uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Right: Match History
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(0.46f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.matchHistoryTitle, style = MaterialTheme.typography.titleMedium, color = CommandGold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(matchHistory, key = { it.id }) { mh ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TacticalSlate, RoundedCornerShape(10.dp))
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

@Composable
fun SocialLeaderboardTab(
    profile: UserProfile,
    leaderboard: List<LeaderboardEntry>,
    friends: List<FriendEntry>,
    globalChat: List<GlobalChatMessage>,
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.callsign} (${entry.selectedCharacter})", style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${entry.rankTier} • LVL ${entry.level}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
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

@Composable
fun SettingsTab(
    settings: GameSettings,
    strings: SenoLocalizedStrings,
    onLanguage: (AppLanguage) -> Unit,
    onQuality: (GraphicsQuality) -> Unit,
    onHandedness: (ControlHandedness) -> Unit,
    onSensitivity: (Float) -> Unit,
    onSfx: (Boolean) -> Unit,
    onMusic: (Boolean) -> Unit,
    onBloodVfx: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.settingsLanguage, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguage(lang) },
                            label = { Text(lang.label) },
                            modifier = Modifier.height(48.dp).testTag("settings_lang_${lang.code}")
                        )
                    }
                }

                Text(strings.settingsGraphics, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                Text(strings.settingsControls, style = MaterialTheme.typography.titleSmall, color = CommandGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlHandedness.entries.forEach { h ->
                        FilterChip(
                            selected = settings.controlHandedness == h,
                            onClick = { onHandedness(h) },
                            label = { Text(if (h == ControlHandedness.RIGHT_HANDED) strings.rightHanded else strings.leftHanded) },
                            modifier = Modifier.height(48.dp).testTag("settings_hand_${h.name}")
                        )
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${strings.settingsSensitivity}: ${"%.2f".format(settings.joystickSensitivity)}x", style = MaterialTheme.typography.titleSmall, color = CyberCyan)
                Slider(
                    value = settings.joystickSensitivity,
                    onValueChange = onSensitivity,
                    valueRange = 0.6f..1.8f,
                    modifier = Modifier.testTag("settings_sensitivity_slider")
                )

                Text("${strings.settingsBloodVfx}: ${(settings.bloodVfxIntensity * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = CyberCyan)
                Slider(
                    value = settings.bloodVfxIntensity,
                    onValueChange = onBloodVfx,
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("settings_blood_slider")
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.settingsSfx, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Switch(checked = settings.sfxEnabled, onCheckedChange = onSfx, modifier = Modifier.testTag("settings_sfx_switch"))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.settingsMusic, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Switch(checked = settings.musicEnabled, onCheckedChange = onMusic, modifier = Modifier.testTag("settings_music_switch"))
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
