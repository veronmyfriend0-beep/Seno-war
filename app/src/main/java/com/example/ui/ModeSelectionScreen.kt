package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.UserProfile
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.FfHotOrange
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary

/**
 * Mode & Battleground Selection Screen matching Free Fire screenshots 205650 & 205715:
 * - Top centered category tabs with glowing amber-gold bottom indicator & vertical dividers + top-right X close
 * - Full-bleed dark-framed mode artwork cards with corner bracket highlights & HOT badges
 * - Bottom horizontal battleground / stage gallery strip + Gold Confirm & Deploy buttons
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
    // 0 = All, 1 = Classic, 2 = Arena, 3 = Dungeon Co-op
    var categoryIdx by remember { mutableIntStateOf(0) }

    val filteredModes = remember(categoryIdx) {
        when (categoryIdx) {
            1 -> listOf(GameModeId.SEDO_MNO, GameModeId.BATTLE_ROYALE, GameModeId.SOLO_COMBAT)
            2 -> listOf(GameModeId.TEAM_DEATHMATCH, GameModeId.DUO_SQUAD, GameModeId.PVP_ARENA)
            3 -> listOf(GameModeId.DUNGEON_COOP)
            else -> GameModeId.entries
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF06080E))) {
        AsyncDrawableImage(
            resId = arenaDrawableRes(selectedMapId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.24f,
            rgb565 = true,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xD6070910), Color(0xBA090D16), Color(0xEC05070C))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. TOP CENTERED FREE FIRE CATEGORY TABS + RIGHT CLOSE `X`
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                // Top-left current map badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FfGlassDark)
                        .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = GameCatalog.mapById(selectedMapId).displayName(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                // Centered Category Tabs with Glowing Gold Underline & Hairline Dividers (matching 205650/205715)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    val cats = listOf(
                        0 to strings.categoryAll,
                        1 to strings.categoryClassic,
                        2 to strings.categoryArena,
                        3 to strings.categoryDungeon
                    )
                    cats.forEachIndexed { i, (idx, label) ->
                        val active = categoryIdx == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .height(44.dp)
                                .clickable { categoryIdx = idx }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("mode_cat_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) FfGoldBright else Color(0xFFB4BCCE),
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (active) 48.dp else 0.dp)
                                    .height(2.5.dp)
                                    .background(if (active) FfGoldPrimary else Color.Transparent)
                            )
                        }
                        if (i < cats.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(Color.White.copy(alpha = 0.22f))
                            )
                        }
                    }
                }

                // Top-Right Language + Crisp Free Fire `X` Close Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    FfTranslucentIconBtn(
                        icon = Icons.Default.Language,
                        contentDescription = language.label,
                        tint = CyberCyan,
                        sizeDp = 40.dp,
                        onClick = onToggleLanguage
                    )
                    IconButton(
                        onClick = onConfirmBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x99121620))
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .testTag("mode_screen_back_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.returnLobby, tint = Color.White)
                    }
                }
            }

            // 2. FULL-BLEED MODE ARTWORK CARDS ROW (matching 205650/205715)
            LazyRow(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredModes, key = { it.wireKey }) { mode ->
                    val isSelected = selectedMode == mode
                    val isHot = mode == GameModeId.SEDO_MNO || mode == GameModeId.BATTLE_ROYALE
                    val previewMapId = when (mode) {
                        GameModeId.SEDO_MNO -> selectedMapId
                        GameModeId.BATTLE_ROYALE -> "desert_battlefield"
                        GameModeId.TEAM_DEATHMATCH -> "abandoned_base"
                        GameModeId.DUNGEON_COOP -> GameCatalog.stageByNumber(selectedStage).mapId
                        GameModeId.SOLO_COMBAT -> "snow_zone"
                        GameModeId.DUO_SQUAD -> "industrial_city"
                        GameModeId.PVP_ARENA -> "dense_forest"
                    }
                    val cardMapName = GameCatalog.mapById(previewMapId).displayName(language)

                    Box(
                        modifier = Modifier
                            .width(232.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) FfGoldBright else FfGlassBorder,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_chip_${mode.wireKey}")
                    ) {
                        AsyncDrawableImage(
                            resId = arenaDrawableRes(previewMapId),
                            contentDescription = if (language == AppLanguage.AR) mode.ar else mode.en,
                            contentScale = ContentScale.Crop,
                            sampleSize = 2,
                            rgb565 = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.08f),
                                            Color.Black.copy(alpha = 0.42f),
                                            Color(0xEB070910)
                                        )
                                    )
                                )
                        )

                        // Corner tactical reticle brackets when selected (matching 205715)
                        if (isSelected) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val len = 14.dp.toPx()
                                val sw = 2.5.dp.toPx()
                                val c = FfGoldBright
                                drawLine(c, Offset(0f, 0f), Offset(len, 0f), sw)
                                drawLine(c, Offset(0f, 0f), Offset(0f, len), sw)
                                drawLine(c, Offset(size.width, 0f), Offset(size.width - len, 0f), sw)
                                drawLine(c, Offset(size.width, 0f), Offset(size.width, len), sw)
                                drawLine(c, Offset(0f, size.height), Offset(len, size.height), sw)
                                drawLine(c, Offset(0f, size.height), Offset(0f, size.height - len), sw)
                                drawLine(c, Offset(size.width, size.height), Offset(size.width - len, size.height), sw)
                                drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - len), sw)
                            }
                        }

                        // Top-right HOT / Selected badge
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isHot) {
                                Text(
                                    text = "HOT",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .background(FfHotOrange, RoundedCornerShape(2.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = FfGoldBright,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(ObsidianNight.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                )
                            }
                        }

                        // Bottom Mode Title + Golden Accent Rule + Map Pill (matching 205650/205715)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val countTag = if (mode == GameModeId.SEDO_MNO) {
                                "25 ${strings.hostilesRemainingLabel}"
                            } else {
                                "${mode.defaultMaxPlayers} ${strings.playersSuffix}"
                            }
                            Text(
                                text = countTag,
                                fontSize = 10.sp,
                                color = FfGoldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (language == AppLanguage.AR) mode.ar else mode.en,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(if (isSelected) FfGoldPrimary else Color.White.copy(alpha = 0.25f))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0x99121620))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = cardMapName,
                                        fontSize = 10.sp,
                                        color = Color(0xFFE2E8F0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (language == AppLanguage.AR) mode.descAr else mode.descEn,
                                    fontSize = 9.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. BOTTOM BATTLEGROUND / STAGE STRIP + CONFIRM/DEPLOY BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(FfGlassDeep)
                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedMode == GameModeId.DUNGEON_COOP) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(GameCatalog.dungeonStages, key = { it.stageNumber }) { st ->
                            val unlocked = st.stageNumber <= profile.dungeonStageUnlocked.toInt()
                            val sel = selectedStage == st.stageNumber
                            val stTitle = if (language == AppLanguage.AR) st.titleAr else st.titleEn
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (sel) FfGoldPrimary else Color(0xAA141926))
                                    .border(
                                        0.8.dp,
                                        if (sel) FfGoldBright else FfGlassBorder,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable(enabled = unlocked) {
                                        onSelectStage(st.stageNumber)
                                        onSelectMap(st.mapId)
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("stage_chip_${st.stageNumber}")
                            ) {
                                if (!unlocked) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                                }
                                Text(
                                    text = "${st.stageNumber}. $stTitle",
                                    fontSize = 11.sp,
                                    color = if (sel) ObsidianNight else if (unlocked) Color.White else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(GameCatalog.maps, key = { it.id }) { map ->
                            val mapSelected = selectedMapId == map.id
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (mapSelected) Color(0xD92B2210) else Color(0xAA121622))
                                    .border(
                                        if (mapSelected) 1.5.dp else 0.8.dp,
                                        if (mapSelected) FfGoldBright else FfGlassBorder,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { onSelectMap(map.id) }
                                    .padding(horizontal = 6.dp)
                                    .testTag("map_chip_${map.id}")
                            ) {
                                AsyncDrawableImage(
                                    resId = arenaDrawableRes(map.id),
                                    contentDescription = map.displayName(language),
                                    contentScale = ContentScale.Crop,
                                    sampleSize = 2,
                                    rgb565 = true,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 32.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = map.displayName(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (mapSelected) FfGoldBright else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Right CTA Buttons: Deploy Now + Confirm OK
                FfSteelSecondaryButton(
                    text = strings.okButton,
                    height = 44.dp,
                    onClick = onConfirmBack,
                    modifier = Modifier.widthIn(min = 98.dp).testTag("mode_select_ok_button")
                )
                FfGoldActionButton(
                    text = strings.startHeroBtn,
                    icon = Icons.Default.PlayArrow,
                    height = 44.dp,
                    onClick = onDeployNow,
                    modifier = Modifier.widthIn(min = 128.dp).testTag("mode_deploy_now_btn")
                )
            }
        }
    }
}
