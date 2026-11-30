package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.UserProfile
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TextSecondary

/**
 * Panel 2 — Full-screen PUBG-inspired Mode & Battleground Selection screen
 * with custom arena artwork, category filters, Dungeon stage picker, and map gallery.
 */
@Composable
fun ModeSelectionScreen(
    profile: UserProfile,
    selectedMode: GameModeId,
    selectedMapId: String,
    selectedStage: Int,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSelectMode: (GameModeId) -> Unit,
    onSelectMap: (String) -> Unit,
    onSelectStage: (Int) -> Unit,
    onToggleLanguage: () -> Unit,
    onConfirmBack: () -> Unit,
    onDeployNow: () -> Unit
) {
    // 0 = All, 1 = Classic (BR/Solo), 2 = Arena (4v4/2v2/1v1), 3 = Dungeon Co-op
    var categoryIdx by remember { mutableIntStateOf(0) }

    val filteredModes = remember(categoryIdx) {
        when (categoryIdx) {
            1 -> listOf(GameModeId.BATTLE_ROYALE, GameModeId.SOLO_COMBAT)
            2 -> listOf(GameModeId.TEAM_DEATHMATCH, GameModeId.DUO_SQUAD, GameModeId.PVP_ARENA)
            3 -> listOf(GameModeId.DUNGEON_COOP)
            else -> GameModeId.entries
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        Image(
            painter = painterResource(arenaDrawableRes(selectedMapId)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.24f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianNight.copy(alpha = 0.84f),
                            ObsidianNight.copy(alpha = 0.72f),
                            ObsidianNight.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onConfirmBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TacticalSlate)
                            .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .testTag("mode_screen_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.returnLobby, tint = CommandGold)
                    }
                    Text(
                        text = strings.selectModeAndMap,
                        style = MaterialTheme.typography.titleLarge,
                        color = CommandGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ArmoredSurface.copy(alpha = 0.9f))
                            .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = GameCatalog.mapById(selectedMapId).displayName(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(onClick = onToggleLanguage, modifier = Modifier.height(48.dp)) {
                        Text(language.label, color = CyberCyan)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Main Split: Left Category Rail + Right Visual Mode & Arena Cards
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Category Column
                Column(
                    modifier = Modifier
                        .width(126.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TacticalSlate.copy(alpha = 0.88f))
                        .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cats = listOf(
                        Triple(0, strings.categoryAll, Icons.Default.SportsEsports),
                        Triple(1, strings.categoryClassic, Icons.Default.Public),
                        Triple(2, strings.categoryArena, Icons.Default.Shield),
                        Triple(3, strings.categoryDungeon, Icons.Default.Groups)
                    )
                    cats.forEach { (idx, label, icon) ->
                        val active = categoryIdx == idx
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(CommandGold, Color(0xFFD97706)))
                                    else Brush.horizontalGradient(listOf(ArmoredSurface, ArmoredSurface))
                                )
                                .clickable { categoryIdx = idx }
                                .padding(horizontal = 10.dp)
                                .testTag("mode_cat_$idx")
                        ) {
                            Icon(icon, contentDescription = null, tint = if (active) ObsidianNight else CommandGold, modifier = Modifier.size(18.dp))
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) ObsidianNight else Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Right: Mode Artwork Cards + Map / Dungeon Picker
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Horizontal Mode Artwork Cards
                    LazyRow(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredModes, key = { it.wireKey }) { mode ->
                            val isSelected = selectedMode == mode
                            val previewMapId = when (mode) {
                                GameModeId.BATTLE_ROYALE -> "desert_battlefield"
                                GameModeId.TEAM_DEATHMATCH -> "abandoned_base"
                                GameModeId.DUNGEON_COOP -> GameCatalog.stageByNumber(selectedStage).mapId
                                GameModeId.SOLO_COMBAT -> "snow_zone"
                                GameModeId.DUO_SQUAD -> "industrial_city"
                                GameModeId.PVP_ARENA -> "dense_forest"
                            }
                            Box(
                                modifier = Modifier
                                    .width(210.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) CommandGold else BorderSubtle,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectMode(mode) }
                                    .testTag("mode_chip_${mode.wireKey}")
                            ) {
                                Image(
                                    painter = painterResource(arenaDrawableRes(previewMapId)),
                                    contentDescription = if (language == AppLanguage.AR) mode.ar else mode.en,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.12f),
                                                    Color.Black.copy(alpha = 0.45f),
                                                    ObsidianNight.copy(alpha = 0.94f)
                                                )
                                            )
                                        )
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CommandGold)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (language == AppLanguage.AR) mode.ar else mode.en,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) CommandGold else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (language == AppLanguage.AR) mode.descAr else mode.descEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "• ${mode.defaultMaxPlayers} ${strings.playersSuffix} •",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = CyberCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Strip: Arena Artwork Selector or Dungeon Stage Selector
                    if (selectedMode == GameModeId.DUNGEON_COOP) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.selectStage, style = MaterialTheme.typography.labelLarge, color = CommandGold, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(GameCatalog.dungeonStages, key = { it.stageNumber }) { st ->
                                    val unlocked = st.stageNumber <= profile.dungeonStageUnlocked.toInt()
                                    val stTitle = if (language == AppLanguage.AR) st.titleAr else st.titleEn
                                    FilterChip(
                                        selected = selectedStage == st.stageNumber,
                                        enabled = unlocked,
                                        onClick = {
                                            onSelectStage(st.stageNumber)
                                            onSelectMap(st.mapId)
                                        },
                                        label = { Text("${st.stageNumber}. $stTitle") },
                                        leadingIcon = if (!unlocked) {
                                            { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        modifier = Modifier.height(48.dp).testTag("stage_chip_${st.stageNumber}")
                                    )
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.selectMap, style = MaterialTheme.typography.labelLarge, color = CommandGold, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(GameCatalog.maps, key = { it.id }) { map ->
                                    val mapSelected = selectedMapId == map.id
                                    Box(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .height(70.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (mapSelected) 2.dp else 1.dp,
                                                color = if (mapSelected) CommandGold else BorderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSelectMap(map.id) }
                                            .testTag("map_chip_${map.id}")
                                    ) {
                                        Image(
                                            painter = painterResource(arenaDrawableRes(map.id)),
                                            contentDescription = map.displayName(language),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, ObsidianNight.copy(alpha = 0.88f))
                                                    )
                                                )
                                        )
                                        Text(
                                            text = map.displayName(language),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (mapSelected) CommandGold else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Footer Bar: Selected Mode + OK + Deploy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(TacticalSlate.copy(alpha = 0.92f))
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeModeName = if (language == AppLanguage.AR) selectedMode.ar else selectedMode.en
                val activeArenaName = if (selectedMode == GameModeId.DUNGEON_COOP) {
                    val st = GameCatalog.stageByNumber(selectedStage)
                    "${strings.hudStage} ${st.stageNumber}: ${if (language == AppLanguage.AR) st.titleAr else st.titleEn}"
                } else {
                    GameCatalog.mapById(selectedMapId).displayName(language)
                }
                Text(
                    text = "${strings.selectedModePrefix} $activeModeName • $activeArenaName",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDeployNow,
                        modifier = Modifier.height(48.dp).testTag("mode_deploy_now_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SquadEmerald)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.startHeroBtn, color = SquadEmerald, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onConfirmBack,
                        colors = ButtonDefaults.buttonColors(containerColor = CommandGold, contentColor = ObsidianNight),
                        modifier = Modifier.width(120.dp).height(48.dp).testTag("mode_select_ok_button")
                    ) {
                        Text(strings.okButton, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
