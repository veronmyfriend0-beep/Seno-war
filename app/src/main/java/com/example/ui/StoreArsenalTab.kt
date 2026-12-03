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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.CosmeticType
import com.example.model.GameCatalog
import com.example.model.StoreItem
import com.example.model.StoreTransaction
import com.example.model.UserProfile
import com.example.model.WeaponDef
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary

/**
 * Tactical Store & Arsenal Screen matching Free Fire screenshots 205600 / 205727 / 210009:
 * - Left vertical store category rail with solid amber-gold active bar
 * - Live stage preview on octagonal pedestal before purchase
 * - Sleek rarity-bordered item grid + Free Fire FfModalOverlayStrip confirmation
 */
@Composable
fun StoreArsenalTab(
    profile: UserProfile,
    transactions: List<StoreTransaction>,
    atlas: SpriteAtlas,
    language: AppLanguage,
    strings: SenoLocalizedStrings,
    onPurchaseOrEquip: (StoreItem) -> Unit,
    onPurchaseOrEquipWeapon: (WeaponDef) -> Unit
) {
    var pendingItem by remember { mutableStateOf<StoreItem?>(null) }
    var pendingWeapon by remember { mutableStateOf<WeaponDef?>(null) }
    var subView by remember { mutableIntStateOf(0) } // 0 = Outfits & Skins, 1 = Weapons Store, 2 = Transactions

    var previewItem by remember {
        mutableStateOf(
            GameCatalog.itemById("sedo_crimson_ops")
                ?: GameCatalog.itemById(profile.selectedOutfit)
                ?: GameCatalog.storeItems.first()
        )
    }
    var previewChar by remember(profile.selectedCharacter) {
        mutableStateOf(if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. LEFT VERTICAL STORE CATEGORY SIDEBAR
            Column(
                modifier = Modifier
                    .width(142.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(FfGlassDeep)
                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FfStoreSidebarItem(
                    label = strings.outfitsTabTitle,
                    icon = Icons.Default.ShoppingCart,
                    active = subView == 0,
                    tag = "tab_store_cosmetics"
                ) { subView = 0 }

                FfStoreSidebarItem(
                    label = strings.arsenalTitle,
                    icon = Icons.Default.Shield,
                    active = subView == 1,
                    tag = "tab_store_arsenal"
                ) { subView = 1 }

                FfStoreSidebarItem(
                    label = strings.transactionsTitle,
                    icon = Icons.Default.History,
                    active = subView == 2,
                    tag = "tab_store_transactions"
                ) { subView = 2 }
            }

            // 2. MAIN STORE CONTENT AREA
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (subView) {
                    0 -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val activePreviewChar = previewItem.targetCharacter ?: previewChar
                            val previewOutfitId = if (previewItem.type == CosmeticType.OUTFIT) previewItem.id else profile.selectedOutfit
                            val previewSkinId = if (previewItem.type == CosmeticType.WEAPON_SKIN) previewItem.id else profile.selectedWeaponSkin
                            val previewOwned = previewItem.id in profile.unlockedCosmetics
                            val previewEquipped = previewItem.id == profile.selectedOutfit || previewItem.id == profile.selectedWeaponSkin

                            // Outfits & Skins Grid
                            var cosmeticFilter by remember { mutableIntStateOf(0) } // 0=All, 1=SEDO, 2=MNO, 3=Skins
                            val filteredItems = remember(cosmeticFilter) {
                                when (cosmeticFilter) {
                                    1 -> GameCatalog.storeItems.filter { it.type == CosmeticType.OUTFIT && (it.targetCharacter == CharacterId.SEDO || it.targetCharacter == null) }
                                    2 -> GameCatalog.storeItems.filter { it.type == CosmeticType.OUTFIT && (it.targetCharacter == CharacterId.MNO || it.targetCharacter == null) }
                                    3 -> GameCatalog.storeItems.filter { it.type == CosmeticType.WEAPON_SKIN || it.type == CosmeticType.EMOTE || it.type == CosmeticType.FRAME }
                                    else -> GameCatalog.storeItems
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .weight(0.64f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(FfGlassDark)
                                    .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(
                                        0 to strings.categoryAll,
                                        1 to strings.sedoName,
                                        2 to strings.mnoName,
                                        3 to strings.ownedSkinsLabel
                                    ).forEach { (fIdx, fLabel) ->
                                        val active = cosmeticFilter == fIdx
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (active) FfGoldPrimary else Color(0x99121622))
                                                .border(0.8.dp, if (active) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                                                .clickable { cosmeticFilter = fIdx }
                                                .padding(horizontal = 10.dp)
                                                .testTag("store_filter_$fIdx")
                                        ) {
                                            Text(
                                                text = fLabel,
                                                fontSize = 11.sp,
                                                color = if (active) ObsidianNight else Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 185.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    items(filteredItems, key = { it.id }) { item ->
                                        val owned = item.id in profile.unlockedCosmetics
                                        val equipped = item.id == profile.selectedOutfit || item.id == profile.selectedWeaponSkin
                                        val selectedForPreview = item.id == previewItem.id
                                        val title = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                                        val desc = if (language == AppLanguage.AR) item.descAr else item.descEn
                                        val outfitSpec = atlas.outfitSprite(item.id)

                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (selectedForPreview || equipped) Color(0xDC241C0F)
                                                else Color(0xBF111622)
                                            )
                                            .border(
                                                if (selectedForPreview || equipped) 1.6.dp else 0.8.dp,
                                                when {
                                                    equipped -> SquadEmerald
                                                    selectedForPreview -> FfGoldBright
                                                    else -> FfGlassBorder
                                                },
                                                RoundedCornerShape(4.dp)
                                            )
                                            .clickable {
                                                previewItem = item
                                                if (item.targetCharacter != null) previewChar = item.targetCharacter
                                            }
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (outfitSpec != null) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(74.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xAA0B0F19))
                                                    .border(0.6.dp, item.accentColor.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                                    .padding(4.dp)
                                            ) {
                                                Image(
                                                    bitmap = outfitSpec.bitmap,
                                                    contentDescription = title,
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
                                            Text(
                                                if (language == AppLanguage.AR) item.rarity.ar else item.rarity.en,
                                                fontSize = 10.sp,
                                                color = Color(item.rarity.colorHex),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                item.targetCharacter?.name ?: if (language == AppLanguage.AR) item.type.ar else item.type.en,
                                                fontSize = 10.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(item.accentColor)
                                        )

                                        val canClick = !equipped && (owned || profile.coins >= item.priceCoins)
                                        val ctaBg = when {
                                            equipped -> SquadEmerald
                                            owned -> CyberCyan
                                            canClick -> FfGoldPrimary
                                            else -> Color(0xFF282E3D)
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ctaBg)
                                                .clickable(enabled = canClick) {
                                                    previewItem = item
                                                    if (item.targetCharacter != null) previewChar = item.targetCharacter
                                                    if (owned) onPurchaseOrEquip(item) else pendingItem = item
                                                }
                                                .padding(horizontal = 8.dp)
                                                .testTag("store_btn_${item.id}")
                                        ) {
                                            if (!owned) {
                                                Image(bitmap = atlas.uiCoin.bitmap, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = when {
                                                    equipped -> strings.equippedLabel
                                                    owned -> strings.equipButton
                                                    profile.coins < item.priceCoins -> "${item.priceCoins} • ${strings.insufficientCoins}"
                                                    else -> "${strings.buyButton} ${item.priceCoins}"
                                                },
                                                color = if (canClick || equipped) ObsidianNight else Color(0xFF94A3B8),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                            // Right Stage Pedestal Preview BEFORE Purchasing
                            Column(
                                modifier = Modifier
                                    .weight(0.36f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(Color(0xC2101522), Color(0xDF070910)))
                                    )
                                    .border(0.8.dp, previewItem.accentColor.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.previewTitle, style = MaterialTheme.typography.labelMedium, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                                    if (previewItem.targetCharacter == null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            CharacterId.entries.forEach { ch ->
                                                val sel = activePreviewChar == ch
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .height(30.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(if (sel) FfGoldPrimary else Color(0x99121622))
                                                        .border(0.6.dp, if (sel) FfGoldBright else FfGlassBorder, RoundedCornerShape(3.dp))
                                                        .clickable { previewChar = ch }
                                                        .padding(horizontal = 8.dp)
                                                ) {
                                                    Text(ch.name, fontSize = 10.sp, color = if (sel) ObsidianNight else Color.White, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    FfStagePedestal(
                                        glowColor = previewItem.accentColor,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .size(width = 180.dp, height = 56.dp)
                                    )
                                    CharacterOutfitPreviewCanvas(
                                        atlas = atlas,
                                        characterId = activePreviewChar,
                                        outfitId = previewOutfitId,
                                        weaponId = profile.equippedWeapons.firstOrNull() ?: "kestrel_ar",
                                        weaponSkinId = previewSkinId,
                                        transparentBg = true,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = 14.dp)
                                    )
                                }

                                Text(
                                    if (language == AppLanguage.AR) previewItem.nameAr else previewItem.nameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (language == AppLanguage.AR) previewItem.descAr else previewItem.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val canPreviewAction = !previewEquipped && (previewOwned || profile.coins >= previewItem.priceCoins)
                                FfGoldActionButton(
                                    text = when {
                                        previewEquipped -> strings.equippedLabel
                                        previewOwned -> strings.equipButton
                                        profile.coins < previewItem.priceCoins -> "${previewItem.priceCoins} • ${strings.insufficientCoins}"
                                        else -> "${strings.buyButton} ${previewItem.priceCoins}"
                                    },
                                    enabled = canPreviewAction,
                                    height = 44.dp,
                                    onClick = {
                                        if (previewOwned) onPurchaseOrEquip(previewItem) else pendingItem = previewItem
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("store_preview_action_btn")
                                )
                            }
                        }
                    }

                    1 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 215.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(10.dp)
                        ) {
                            items(GameCatalog.weapons, key = { it.id }) { w ->
                                val owned = w.isStarter || w.id in profile.unlockedWeapons
                                val equipped = w.id in profile.equippedWeapons
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (equipped) Color(0xDC1B2B24) else Color(0xBF111622))
                                        .border(
                                            if (equipped) 1.5.dp else 0.8.dp,
                                            if (equipped) SquadEmerald else FfGlassBorder,
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val wpnSpec = atlas.weaponSprite(w.id)
                                    val ammoSpec = atlas.ammoSprite(w.ammoBoxKey)
                                    if (wpnSpec != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(60.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(ObsidianNight.copy(alpha = 0.72f))
                                                .border(0.8.dp, w.accentColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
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
                                            if (language == AppLanguage.AR) w.rarity.ar else w.rarity.en,
                                            fontSize = 10.sp,
                                            color = Color(w.rarity.colorHex),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (ammoSpec != null) {
                                            Image(
                                                bitmap = ammoSpec.bitmap,
                                                contentDescription = w.ammoType,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            "${if (language == AppLanguage.AR) w.category.ar else w.category.en} • ${w.ammoType}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        if (w.isMelee) "${strings.dmgShort} ${w.damage} • ∞"
                                        else "${strings.dmgShort} ${w.damage}${if (w.pellets > 1) " x${w.pellets}" else ""} • ${strings.magShort} ${w.magSize}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                    if (w.defaultAttachments.isNotEmpty()) {
                                        Text(
                                            w.defaultAttachments.joinToString(", ") { if (language == AppLanguage.AR) it.ar else it.en },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    val canClickW = owned || profile.coins >= w.priceCoins
                                    val wBg = when {
                                        equipped -> SquadEmerald
                                        owned -> CyberCyan
                                        canClickW -> FfGoldPrimary
                                        else -> Color(0xFF282E3D)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(wBg)
                                            .clickable(enabled = canClickW) {
                                                if (owned) onPurchaseOrEquipWeapon(w) else pendingWeapon = w
                                            }
                                            .padding(horizontal = 8.dp)
                                            .testTag("store_weapon_btn_${w.id}")
                                    ) {
                                        if (!owned) {
                                            Image(bitmap = atlas.uiCoin.bitmap, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                        }
                                        Text(
                                            text = when {
                                                equipped -> strings.equippedLabel
                                                owned -> strings.equipButton
                                                profile.coins < w.priceCoins -> "${w.priceCoins} • ${strings.insufficientCoins}"
                                                else -> "${strings.buyButton} ${w.priceCoins}"
                                            },
                                            color = if (canClickW) ObsidianNight else Color(0xFF94A3B8),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(transactions, key = { it.id }) { tx ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xB8111622))
                                        .border(0.6.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(tx.itemId, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(tx.itemType, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Text("-${tx.costCoins} • Bal ${tx.balanceAfter}", style = MaterialTheme.typography.labelMedium, color = FfGoldBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Free Fire Horizontal Glass Purchase Modals (matching 210009)
        pendingItem?.let { item ->
            val itemName = if (language == AppLanguage.AR) item.nameAr else item.nameEn
            FfModalOverlayStrip(
                title = strings.confirmPurchase,
                message = "$itemName — ${item.priceCoins} ${strings.coinsLabel}",
                confirmText = strings.confirm,
                cancelText = strings.cancel,
                onConfirm = {
                    onPurchaseOrEquip(item)
                    pendingItem = null
                },
                onCancel = { pendingItem = null },
                confirmTestTag = "confirm_purchase_button"
            )
        }

        pendingWeapon?.let { w ->
            FfModalOverlayStrip(
                title = strings.confirmPurchase,
                message = "${w.displayName(language)} — ${w.priceCoins} ${strings.coinsLabel}",
                confirmText = strings.confirm,
                cancelText = strings.cancel,
                onConfirm = {
                    onPurchaseOrEquipWeapon(w)
                    pendingWeapon = null
                },
                onCancel = { pendingWeapon = null },
                confirmTestTag = "confirm_weapon_purchase_button"
            )
        }
    }
}

@Composable
private fun FfStoreSidebarItem(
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
            .height(46.dp)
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
