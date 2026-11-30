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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import com.example.ui.theme.TextSecondary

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

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subView == 0,
                onClick = { subView = 0 },
                label = { Text(strings.outfitsTabTitle) },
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
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left: Live Character Preview BEFORE Purchasing
                    val activePreviewChar = previewItem.targetCharacter ?: previewChar
                    val previewOutfitId = if (previewItem.type == CosmeticType.OUTFIT) previewItem.id else profile.selectedOutfit
                    val previewSkinId = if (previewItem.type == CosmeticType.WEAPON_SKIN) previewItem.id else profile.selectedWeaponSkin
                    val previewOwned = previewItem.id in profile.unlockedCosmetics
                    val previewEquipped = previewItem.id == profile.selectedOutfit || previewItem.id == profile.selectedWeaponSkin

                    Card(
                        colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                            .border(1.dp, previewItem.accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
                                Text(strings.previewTitle, style = MaterialTheme.typography.labelMedium, color = CyberCyan, fontWeight = FontWeight.Bold)
                                if (previewItem.targetCharacter == null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        CharacterId.entries.forEach { ch ->
                                            FilterChip(
                                                selected = activePreviewChar == ch,
                                                onClick = { previewChar = ch },
                                                label = { Text(ch.name, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.height(36.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            CharacterOutfitPreviewCanvas(
                                atlas = atlas,
                                characterId = activePreviewChar,
                                outfitId = previewOutfitId,
                                weaponId = profile.equippedWeapons.firstOrNull() ?: "kestrel_ar",
                                weaponSkinId = previewSkinId,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )

                            Text(
                                if (language == AppLanguage.AR) previewItem.nameAr else previewItem.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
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
                            Button(
                                onClick = {
                                    if (previewOwned) onPurchaseOrEquip(previewItem) else pendingItem = previewItem
                                },
                                enabled = !previewEquipped && (previewOwned || profile.coins >= previewItem.priceCoins),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        previewEquipped -> SquadEmerald
                                        previewOwned -> CyberCyan
                                        else -> CommandGold
                                    },
                                    contentColor = ObsidianNight
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("store_preview_action_btn")
                            ) {
                                Text(
                                    when {
                                        previewEquipped -> strings.equippedLabel
                                        previewOwned -> strings.equipButton
                                        profile.coins < previewItem.priceCoins -> "${previewItem.priceCoins} • ${strings.insufficientCoins}"
                                        else -> "${strings.buyButton} ${previewItem.priceCoins}"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Right: Outfits & Weapon Skins Catalog
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 215.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(0.65f).fillMaxHeight()
                    ) {
                        items(GameCatalog.storeItems, key = { it.id }) { item ->
                            val owned = item.id in profile.unlockedCosmetics
                            val equipped = item.id == profile.selectedOutfit || item.id == profile.selectedWeaponSkin
                            val selectedForPreview = item.id == previewItem.id
                            val title = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                            val desc = if (language == AppLanguage.AR) item.descAr else item.descEn

                            Card(
                                colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .border(
                                        if (selectedForPreview || equipped) 2.dp else 1.2.dp,
                                        when {
                                            equipped -> SquadEmerald
                                            selectedForPreview -> CyberCyan
                                            else -> item.accentColor.copy(alpha = 0.45f)
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        previewItem = item
                                        if (item.targetCharacter != null) previewChar = item.targetCharacter
                                    }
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
                                            previewItem = item
                                            if (item.targetCharacter != null) previewChar = item.targetCharacter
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
            }

            1 -> {
                // Weapons Store with real Coin Purchase & Loadout Equipping
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 235.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(GameCatalog.weapons, key = { it.id }) { w ->
                        val owned = w.isStarter || w.id in profile.unlockedWeapons
                        val equipped = w.id in profile.equippedWeapons
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.border(
                                1.5.dp,
                                if (equipped) SquadEmerald else w.accentColor.copy(alpha = 0.5f),
                                RoundedCornerShape(14.dp)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val wpnSpec = atlas.weaponSprite(w.id)
                                val ammoSpec = atlas.ammoSprite(w.ammoBoxKey)
                                if (wpnSpec != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianNight.copy(alpha = 0.72f))
                                            .border(1.dp, w.accentColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                            .padding(8.dp),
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
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(w.rarity.colorHex)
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
                                            modifier = Modifier.size(20.dp)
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
                                Button(
                                    onClick = {
                                        if (owned) onPurchaseOrEquipWeapon(w) else pendingWeapon = w
                                    },
                                    enabled = owned || profile.coins >= w.priceCoins,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            equipped -> SquadEmerald
                                            owned -> CyberCyan
                                            else -> CommandGold
                                        },
                                        contentColor = ObsidianNight
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("store_weapon_btn_${w.id}")
                                ) {
                                    if (!owned) {
                                        Image(bitmap = atlas.uiCoin.bitmap, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = when {
                                            equipped -> strings.equippedLabel
                                            owned -> strings.equipButton
                                            profile.coins < w.priceCoins -> "${w.priceCoins} • ${strings.insufficientCoins}"
                                            else -> "${strings.buyButton} ${w.priceCoins}"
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

    pendingWeapon?.let { w ->
        AlertDialog(
            onDismissRequest = { pendingWeapon = null },
            title = { Text(strings.confirmPurchase) },
            text = { Text("${w.displayName(language)} — ${w.priceCoins} ${strings.coinsLabel}") },
            confirmButton = {
                Button(
                    onClick = {
                        onPurchaseOrEquipWeapon(w)
                        pendingWeapon = null
                    },
                    modifier = Modifier.height(48.dp).testTag("confirm_weapon_purchase_button")
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { pendingWeapon = null }, modifier = Modifier.height(48.dp)) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
