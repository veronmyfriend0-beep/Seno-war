package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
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
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1624), Color(0xFF1A2436), Color(0xFF0A0F1A))
                )
            )
            .border(1.dp, FfGlassBorder, RoundedCornerShape(6.dp))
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
                atlas = atlas,
                characterId = characterId,
                isCombatAiming = false
            )
        }
    }
}

/**
 * Wardrobe / Vault Screen matching Free Fire screenshot 205658:
 * - Left vertical category rail with solid amber-gold active row
 * - Center item grid with rarity accents & instant equip
 * - Right open character stage on octagonal pedestal + Save Loadout CTA
 */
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
                (it.priceCoins == 0 || it.id in profile.unlockedCosmetics) &&
                (it.targetCharacter == null || it.targetCharacter == draftChar)
        }
    }
    val ownedSkins = remember(profile.unlockedCosmetics) {
        GameCatalog.storeItems.filter {
            it.type == CosmeticType.WEAPON_SKIN && (it.priceCoins == 0 || it.id in profile.unlockedCosmetics)
        }
    }
    val ownedWeapons = remember(profile.unlockedWeapons) {
        GameCatalog.weapons.filter { it.isStarter || it.id in profile.unlockedWeapons }
    }

    val ensureValidOutfit: (CharacterId, String) -> String = { ch, cur ->
        val item = GameCatalog.itemById(cur)
        if (item != null && (item.priceCoins == 0 || item.id in profile.unlockedCosmetics) && (item.targetCharacter == null || item.targetCharacter == ch)) {
            cur
        } else {
            if (ch == CharacterId.MNO) "mno_shadow_rose" else "sedo_desert_ops"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. LEFT VERTICAL FREE FIRE CATEGORY SIDEBAR (matching 205658)
        Column(
            modifier = Modifier
                .width(140.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDeep)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(6.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FfWardrobeSidebarRow(
                label = "${strings.charactersTabLabel} (2)",
                icon = Icons.Default.Person,
                active = subSection == 0,
                tag = "wardrobe_tab_characters"
            ) { subSection = 0 }

            FfWardrobeSidebarRow(
                label = "${strings.ownedOutfitsLabel} (${ownedOutfits.size})",
                icon = Icons.Default.Style,
                active = subSection == 1,
                tag = "wardrobe_tab_outfits"
            ) { subSection = 1 }

            FfWardrobeSidebarRow(
                label = "${strings.ownedWeaponsLabel} (${ownedWeapons.size})",
                icon = Icons.Default.Shield,
                active = subSection == 2,
                tag = "wardrobe_tab_weapons"
            ) { subSection = 2 }

            FfWardrobeSidebarRow(
                label = "${strings.ownedSkinsLabel} (${ownedSkins.size})",
                icon = Icons.Default.ColorLens,
                active = subSection == 3,
                tag = "wardrobe_tab_skins"
            ) { subSection = 3 }

            Spacer(Modifier.weight(1f))

            // Open Store CTA at sidebar bottom
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xAA1F1A10))
                    .border(1.dp, FfGoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .clickable(onClick = onOpenStore)
                    .padding(horizontal = 8.dp)
                    .testTag("wardrobe_open_store_btn")
            ) {
                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = FfGoldBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = strings.navArsenal,
                    style = MaterialTheme.typography.labelMedium,
                    color = FfGoldBright,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        // 2. MIDDLE ITEM GRID / CHARACTER CARDS
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(FfGlassDark)
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(10.dp)
        ) {
            when (subSection) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                if (selected) listOf(Color(0xD829200D), Color(0xEC101420))
                                                else listOf(Color(0xBF141925), Color(0xDC0A0D14))
                                            )
                                        )
                                        .border(
                                            width = if (selected) 1.8.dp else 0.8.dp,
                                            color = if (selected) FfGoldBright else FfGlassBorder,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable {
                                            val nextOutfit = ensureValidOutfit(charId, draftOutfit)
                                            draftChar = charId
                                            draftOutfit = nextOutfit
                                            onSaveLoadout(charId, nextOutfit, draftSkin, draftWeapons)
                                        }
                                        .padding(10.dp)
                                        .testTag("wardrobe_character_card_${charId.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = charName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) FfGoldBright else Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        if (selected) {
                                            Text(
                                                text = strings.equippedLabel,
                                                fontSize = 10.sp,
                                                color = ObsidianNight,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier
                                                    .background(FfGoldPrimary, RoundedCornerShape(2.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
                                        text = roleDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (selected) {
                                        FfSteelSecondaryButton(
                                            text = strings.equippedLabel,
                                            height = 42.dp,
                                            onClick = {},
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        FfGoldActionButton(
                                            text = strings.equipButton,
                                            height = 42.dp,
                                            onClick = {
                                                val nextOutfit = ensureValidOutfit(charId, draftOutfit)
                                                draftChar = charId
                                                draftOutfit = nextOutfit
                                                onSaveLoadout(charId, nextOutfit, draftSkin, draftWeapons)
                                            },
                                            modifier = Modifier.fillMaxWidth()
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
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ownedOutfits, key = { it.id }) { item ->
                            val selected = item.id == draftOutfit
                            val name = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                            val outfitSpec = atlas.outfitSprite(item.id)
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) Color(0xDC2A2010) else Color(0xBF111622))
                                    .border(
                                        if (selected) 1.6.dp else 0.8.dp,
                                        if (selected) FfGoldBright else FfGlassBorder,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        draftOutfit = item.id
                                        onSaveLoadout(draftChar, item.id, draftSkin, draftWeapons)
                                    }
                                    .padding(8.dp)
                                    .testTag("wardrobe_outfit_${item.id}"),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (outfitSpec != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(66.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xAA0B0F19))
                                            .padding(4.dp)
                                    ) {
                                        Image(
                                            bitmap = outfitSpec.bitmap,
                                            contentDescription = name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(item.accentColor)
                                    )
                                    Text(
                                        if (selected) strings.equippedLabel else strings.ownedLabel,
                                        fontSize = 10.sp,
                                        color = if (selected) FfGoldBright else CyberCyan,
                                        fontWeight = FontWeight.ExtraBold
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(item.accentColor)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (selected) SquadEmerald else FfGoldPrimary)
                                        .clickable {
                                            draftOutfit = item.id
                                            onSaveLoadout(draftChar, item.id, draftSkin, draftWeapons)
                                        }
                                        .testTag("wardrobe_equip_outfit_${item.id}")
                                ) {
                                    Text(
                                        text = if (selected) strings.equippedLabel else strings.equipButton,
                                        color = ObsidianNight,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ownedWeapons, key = { it.id }) { w ->
                            val active = w.id in draftWeapons
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (active) Color(0xDC1B2A24) else Color(0xBF111622))
                                    .border(
                                        if (active) 1.6.dp else 0.8.dp,
                                        if (active) SquadEmerald else FfGlassBorder,
                                        RoundedCornerShape(4.dp)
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
                                    .padding(8.dp)
                                    .testTag("wardrobe_weapon_${w.id}"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val wpnSpec = atlas.weaponSprite(w.id)
                                val ammoSpec = atlas.ammoSprite(w.ammoBoxKey)
                                if (wpnSpec != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(4.dp))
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
                                        fontSize = 10.sp,
                                        color = if (active) SquadEmerald else CyberCyan,
                                        fontWeight = FontWeight.ExtraBold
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
                                            modifier = Modifier.size(15.dp)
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(w.accentColor)
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 165.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ownedSkins, key = { it.id }) { skin ->
                            val selected = skin.id == draftSkin
                            val name = if (language == AppLanguage.AR) skin.nameAr else skin.nameEn
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (selected) Color(0xDC2A2010) else Color(0xBF111622))
                                    .border(
                                        if (selected) 1.6.dp else 0.8.dp,
                                        if (selected) FfGoldBright else FfGlassBorder,
                                        RoundedCornerShape(4.dp)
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
                                    fontSize = 10.sp,
                                    color = if (selected) FfGoldBright else CyberCyan,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(skin.accentColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. RIGHT OPEN CHARACTER STAGE ON OCTAGONAL PEDESTAL (matching 205658 right side)
        Column(
            modifier = Modifier
                .weight(0.32f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xB80E1422), Color(0xD8080A12))
                    )
                )
                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Character Switch Pills at top
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CharacterId.entries.forEach { ch ->
                    val sel = draftChar == ch
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (sel) FfGoldPrimary else Color(0x99121622))
                            .border(0.8.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable {
                                val nextOutfit = ensureValidOutfit(ch, draftOutfit)
                                draftChar = ch
                                draftOutfit = nextOutfit
                                onSaveLoadout(ch, nextOutfit, draftSkin, draftWeapons)
                            }
                            .testTag("wardrobe_char_${ch.name.lowercase()}")
                    ) {
                        Text(
                            text = if (ch == CharacterId.SEDO) strings.sedoName else strings.mnoName,
                            fontSize = 11.sp,
                            color = if (sel) ObsidianNight else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Stage Canvas + Octagonal Pedestal
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                FfStagePedestal(
                    glowColor = if (draftChar == CharacterId.MNO) CyberCyan else FfGoldPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(width = 180.dp, height = 56.dp)
                )
                CharacterOutfitPreviewCanvas(
                    atlas = atlas,
                    characterId = draftChar,
                    outfitId = draftOutfit,
                    weaponId = draftWeapons.firstOrNull() ?: "kestrel_ar",
                    weaponSkinId = draftSkin,
                    transparentBg = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 14.dp)
                )
            }

            val outfitDef = GameCatalog.itemById(draftOutfit)
            Text(
                text = outfitDef?.let { if (language == AppLanguage.AR) it.nameAr else it.nameEn } ?: draftOutfit,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = draftWeapons.joinToString(" • ") { GameCatalog.weaponById(it).displayName(language) },
                fontSize = 10.sp,
                color = CyberCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            FfGoldActionButton(
                text = strings.saveLoadoutLabel,
                icon = Icons.Default.CheckCircle,
                height = 44.dp,
                onClick = { onSaveLoadout(draftChar, draftOutfit, draftSkin, draftWeapons) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wardrobe_save_button")
            )
        }
    }
}

@Composable
private fun FfWardrobeSidebarRow(
    label: String,
    icon: ImageVector,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (active) FfGoldPrimary else Color(0x99121622))
            .border(
                width = if (active) 1.dp else 0.6.dp,
                color = if (active) FfGoldBright else FfGlassBorder,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) ObsidianNight else FfGoldBright,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) ObsidianNight else Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
