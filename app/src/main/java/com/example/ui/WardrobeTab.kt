package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.PlayerAnimState
import com.example.engine.SpriteAtlas
import com.example.engine.drawHeldTacticalWeapon
import com.example.engine.drawPlayableCharacter
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.CosmeticType
import com.example.model.GameCatalog
import com.example.model.PresenceEntry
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

fun isPresenceOnline(entry: PresenceEntry?, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (entry == null || !entry.online) return false
    val seenMs = entry.lastSeenAt?.toDate()?.time ?: nowMs
    return (nowMs - seenMs) <= 50_000L
}

@Composable
fun PresenceStatusDot(
    online: Boolean,
    sizeDp: Int = 9,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (online) SquadEmerald else CrimsonAlert)
            .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
    )
}

@Composable
fun CharacterOutfitPreviewCanvas(
    atlas: SpriteAtlas,
    characterId: CharacterId,
    outfitId: String,
    weaponId: String,
    weaponSkinId: String,
    transparentBg: Boolean = false,
    modifier: Modifier = Modifier
) {
    var animTimer by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    animTimer += ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNs = ns
            }
        }
    }

    val weapon = remember(weaponId) { GameCatalog.weaponById(weaponId) }
    val baseMod = if (transparentBg) {
        modifier
    } else {
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1624), Color(0xFF1A2436), Color(0xFF0A0F1A))
                )
            )
            .border(1.dp, CyberCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    }

    Canvas(modifier = baseMod) {
        val scale = (size.height / 245f).coerceIn(0.4f, 2.5f)
        val groundY = size.height / scale * 0.89f
        val cx = (size.width / scale) * 0.46f

        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawOval(
                color = CommandGold.copy(alpha = 0.16f),
                topLeft = Offset(cx - 72f, groundY - 10f),
                size = androidx.compose.ui.geometry.Size(144f, 20f)
            )
            drawLine(
                color = CommandGold.copy(alpha = 0.52f),
                start = Offset(cx - 75f, groundY),
                end = Offset(cx + 85f, groundY),
                strokeWidth = 3f
            )
            drawPlayableCharacter(
                atlas = atlas,
                characterId = characterId,
                animState = PlayerAnimState.IDLE,
                animTimer = animTimer,
                feetX = cx,
                feetY = groundY,
                vx = 0f,
                vy = 0f,
                facingRight = true,
                onGround = true,
                groundY = groundY,
                dodgeTimer = 0f,
                isFlying = false,
                outfitId = outfitId
            )
            drawHeldTacticalWeapon(
                weapon = weapon,
                weaponSkinId = weaponSkinId,
                shoulderX = cx,
                shoulderY = groundY - 99f,
                aimAngle = -0.06f,
                recoilOffset = 0f,
                muzzleFlashActive = false,
                atlas = atlas
            )
        }
    }
}

@Composable
fun WardrobeTab(
    profile: UserProfile,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onSaveLoadout: (CharacterId, String, String, List<String>) -> Unit,
    onOpenStore: () -> Unit
) {
    var draftChar by remember(profile.selectedCharacter) {
        mutableStateOf(if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO)
    }
    var draftOutfit by remember(profile.selectedOutfit) { mutableStateOf(profile.selectedOutfit) }
    var draftSkin by remember(profile.selectedWeaponSkin) { mutableStateOf(profile.selectedWeaponSkin) }
    var draftWeapons by remember(profile.equippedWeapons) {
        mutableStateOf(profile.equippedWeapons.ifEmpty { GameCatalog.starterWeapons }.take(3))
    }
    // 0 = Characters, 1 = Owned Outfits, 2 = Owned Weapons, 3 = Owned Weapon Skins
    var subSection by remember { mutableIntStateOf(0) }

    val ownedOutfits = remember(profile.unlockedCosmetics, draftChar) {
        GameCatalog.storeItems.filter {
            it.type == CosmeticType.OUTFIT &&
                it.id in profile.unlockedCosmetics &&
                (it.targetCharacter == null || it.targetCharacter == draftChar)
        }
    }
    val ownedSkins = remember(profile.unlockedCosmetics) {
        GameCatalog.storeItems.filter {
            it.type == CosmeticType.WEAPON_SKIN && it.id in profile.unlockedCosmetics
        }
    }
    val ownedWeapons = remember(profile.unlockedWeapons) {
        GameCatalog.weapons.filter { it.isStarter || it.id in profile.unlockedWeapons }
    }

    val ensureValidOutfit: (CharacterId, String) -> String = { ch, cur ->
        val item = GameCatalog.itemById(cur)
        if (item != null && item.id in profile.unlockedCosmetics && (item.targetCharacter == null || item.targetCharacter == ch)) {
            cur
        } else {
            if (ch == CharacterId.MNO) "mno_shadow_rose" else "sedo_desert_ops"
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Live Interactive Character & Loadout Preview
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(0.37f)
                .fillMaxHeight()
                .border(1.dp, CommandGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.wardrobeTitle, style = MaterialTheme.typography.titleMedium, color = CommandGold, fontWeight = FontWeight.Bold)
                    Text(strings.previewTitle, style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                }

                // Quick Character Switch Pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CharacterId.entries.forEach { ch ->
                        FilterChip(
                            selected = draftChar == ch,
                            onClick = {
                                val nextOutfit = ensureValidOutfit(ch, draftOutfit)
                                draftChar = ch
                                draftOutfit = nextOutfit
                                onSaveLoadout(ch, nextOutfit, draftSkin, draftWeapons)
                            },
                            label = { Text(if (ch == CharacterId.SEDO) strings.sedoName else strings.mnoName, maxLines = 1) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wardrobe_char_${ch.name.lowercase()}")
                        )
                    }
                }

                CharacterOutfitPreviewCanvas(
                    atlas = atlas,
                    characterId = draftChar,
                    outfitId = draftOutfit,
                    weaponId = draftWeapons.firstOrNull() ?: "kestrel_ar",
                    weaponSkinId = draftSkin,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )

                val outfitDef = GameCatalog.itemById(draftOutfit)
                Text(
                    text = outfitDef?.let { if (language == AppLanguage.AR) it.nameAr else it.nameEn } ?: draftOutfit,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = draftWeapons.joinToString(" • ") { GameCatalog.weaponById(it).displayName(language) },
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = { onSaveLoadout(draftChar, draftOutfit, draftSkin, draftWeapons) },
                    colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = ObsidianNight),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wardrobe_save_button")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.saveLoadoutLabel, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Right: Characters + Owned Outfits + Owned Weapons + Owned Weapon Skins
        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(0.63f).fillMaxHeight().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = subSection == 0,
                            onClick = { subSection = 0 },
                            label = { Text("${strings.charactersTabLabel} (2)") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp).testTag("wardrobe_tab_characters")
                        )
                        FilterChip(
                            selected = subSection == 1,
                            onClick = { subSection = 1 },
                            label = { Text("${strings.ownedOutfitsLabel} (${ownedOutfits.size})") },
                            leadingIcon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp).testTag("wardrobe_tab_outfits")
                        )
                        FilterChip(
                            selected = subSection == 2,
                            onClick = { subSection = 2 },
                            label = { Text("${strings.ownedWeaponsLabel} (${ownedWeapons.size})") },
                            leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp).testTag("wardrobe_tab_weapons")
                        )
                        FilterChip(
                            selected = subSection == 3,
                            onClick = { subSection = 3 },
                            label = { Text("${strings.ownedSkinsLabel} (${ownedSkins.size})") },
                            modifier = Modifier.height(48.dp).testTag("wardrobe_tab_skins")
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onOpenStore, modifier = Modifier.height(48.dp).testTag("wardrobe_open_store_btn")) {
                        Text(strings.navArsenal, color = CommandGold, maxLines = 1)
                    }
                }

                when (subSection) {
                    0 -> {
                        // Dedicated Characters Selection Showcase in Wardrobe
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf(
                                    Triple(CharacterId.SEDO, strings.sedoName, atlas.sedoBig.bitmap) to strings.sedoRole,
                                    Triple(CharacterId.MNO, strings.mnoName, atlas.mnoBig.bitmap) to strings.mnoRole
                                ).forEach { (charTriple, roleDesc) ->
                                    val (charId, charName, bmp) = charTriple
                                    val selected = draftChar == charId
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    if (selected) listOf(ElevatedPanel, Color(0xFF282012))
                                                    else listOf(TacticalSlate, ObsidianNight)
                                                )
                                            )
                                            .border(
                                                width = if (selected) 2.2.dp else 1.dp,
                                                color = if (selected) CommandGold else BorderSubtle,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                val nextOutfit = ensureValidOutfit(charId, draftOutfit)
                                                draftChar = charId
                                                draftOutfit = nextOutfit
                                                onSaveLoadout(charId, nextOutfit, draftSkin, draftWeapons)
                                            }
                                            .padding(12.dp)
                                            .testTag("wardrobe_character_card_${charId.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                charName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (selected) CommandGold else Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (selected) {
                                                Text(
                                                    strings.equippedLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ObsidianNight,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier
                                                        .background(SquadEmerald, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = charName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)
                                        )
                                        Text(
                                            roleDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Button(
                                            onClick = {
                                                val nextOutfit = ensureValidOutfit(charId, draftOutfit)
                                                draftChar = charId
                                                draftOutfit = nextOutfit
                                                onSaveLoadout(charId, nextOutfit, draftSkin, draftWeapons)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (selected) SquadEmerald else CommandGold,
                                                contentColor = ObsidianNight
                                            ),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text(
                                                if (selected) strings.equippedLabel else strings.equipButton,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                            Text(strings.balancedNote, style = MaterialTheme.typography.labelSmall, color = SquadEmerald)
                        }
                    }

                    1 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 195.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(ownedOutfits, key = { it.id }) { item ->
                                val selected = item.id == draftOutfit
                                val name = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) ElevatedPanel else TacticalSlate)
                                        .border(
                                            1.5.dp,
                                            if (selected) SquadEmerald else item.accentColor.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            draftOutfit = item.id
                                            onSaveLoadout(draftChar, item.id, draftSkin, draftWeapons)
                                        }
                                        .padding(10.dp)
                                        .testTag("wardrobe_outfit_${item.id}"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(item.accentColor)
                                        )
                                        Text(
                                            if (selected) strings.equippedLabel else strings.ownedLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) SquadEmerald else CyberCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (language == AppLanguage.AR) item.descAr else item.descEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 210.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(ownedWeapons, key = { it.id }) { w ->
                                val active = w.id in draftWeapons
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) ElevatedPanel else TacticalSlate)
                                        .border(
                                            1.5.dp,
                                            if (active) SquadEmerald else w.accentColor.copy(alpha = 0.45f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            val updated = if (active) {
                                                if (draftWeapons.size > 1) draftWeapons.filterNot { it == w.id } else draftWeapons
                                            } else {
                                                (listOf(w.id) + draftWeapons).distinct().take(3)
                                            }
                                            draftWeapons = updated
                                            onSaveLoadout(draftChar, draftOutfit, draftSkin, updated)
                                        }
                                        .padding(10.dp)
                                        .testTag("wardrobe_weapon_${w.id}"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val wpnSpec = atlas.weaponSprite(w.id)
                                    val ammoSpec = atlas.ammoSprite(w.ammoBoxKey)
                                    if (wpnSpec != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ObsidianNight.copy(alpha = 0.72f))
                                                .padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = wpnSpec.bitmap,
                                                contentDescription = w.displayName(language),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        scaleX = if (w.sourceFacesLeft) -1f else 1f
                                                    }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(w.displayName(language), style = MaterialTheme.typography.titleSmall, color = w.accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(
                                            if (active) strings.equippedLabel else strings.ownedLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) SquadEmerald else CyberCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (ammoSpec != null) {
                                            Image(
                                                bitmap = ammoSpec.bitmap,
                                                contentDescription = w.ammoType,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            if (w.isMelee) "${w.ammoType} • ${strings.dmgShort} ${w.damage} • ∞"
                                            else "${w.ammoType} • ${strings.dmgShort} ${w.damage}${if (w.pellets > 1) "x${w.pellets}" else ""} • ${strings.magShort} ${w.magSize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 195.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(ownedSkins, key = { it.id }) { skin ->
                                val selected = skin.id == draftSkin
                                val name = if (language == AppLanguage.AR) skin.nameAr else skin.nameEn
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) ElevatedPanel else TacticalSlate)
                                        .border(
                                            1.5.dp,
                                            if (selected) SquadEmerald else skin.accentColor.copy(alpha = 0.5f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            draftSkin = skin.id
                                            onSaveLoadout(draftChar, draftOutfit, skin.id, draftWeapons)
                                        }
                                        .padding(10.dp)
                                        .testTag("wardrobe_skin_${skin.id}"),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, color = skin.accentColor, maxLines = 1)
                                    Text(
                                        if (selected) strings.equippedLabel else strings.ownedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) SquadEmerald else CyberCyan,
                                        fontWeight = FontWeight.Bold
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
