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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.SpriteAtlas
import com.example.i18n.AppLanguage
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.CosmeticType
import com.example.model.GameCatalog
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
 * Full-screen responsive first-launch golden modal allowing a new operative to pick
 * SEDO or MNO + their initial uniform cleanly on any landscape phone or tablet,
 * with a pinned Confirm button that never clips off-screen.
 * Subsequent switches happen anytime from Wardrobe.
 */
@Composable
fun FirstTimeCharacterDialog(
    profile: UserProfile,
    language: AppLanguage,
    atlas: SpriteAtlas,
    strings: SenoLocalizedStrings,
    onConfirmSelection: (CharacterId, String) -> Unit
) {
    val initialChar = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
    var chosen by remember { mutableStateOf(initialChar) }

    val availableOutfits = remember(chosen, profile.unlockedCosmetics) {
        val unlockedSet = profile.unlockedCosmetics.toSet()
        GameCatalog.storeItems.filter { item ->
            item.type == CosmeticType.OUTFIT &&
                (item.targetCharacter == null || item.targetCharacter == chosen) &&
                (item.priceCoins == 0 || item.id in unlockedSet)
        }
    }

    var chosenOutfit by remember(chosen) {
        val defaultForChar = if (chosen == CharacterId.SEDO) "sedo_desert_ops" else "mno_shadow_rose"
        val currentValid = profile.selectedOutfit.takeIf { id ->
            availableOutfits.any { it.id == id }
        } ?: defaultForChar
        mutableStateOf(currentValid)
    }

    LaunchedEffect(availableOutfits) {
        if (availableOutfits.none { it.id == chosenOutfit }) {
            chosenOutfit = availableOutfits.firstOrNull()?.id
                ?: if (chosen == CharacterId.SEDO) "sedo_desert_ops" else "mno_shadow_rose"
        }
    }

    var isSubmitting by remember { mutableStateOf(false) }
    LaunchedEffect(isSubmitting) {
        if (isSubmitting) {
            kotlinx.coroutines.delay(4000L)
            isSubmitting = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.92f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val compactLandscape = maxHeight < 430.dp
        val cardRowHeight = if (compactLandscape) 122.dp else 166.dp

        Card(
            colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .border(2.dp, CommandGold, RoundedCornerShape(20.dp))
                .testTag("first_time_character_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF151E2E), TacticalSlate, ObsidianNight)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = if (compactLandscape) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp)
            ) {
                // Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.chooseOperativeTitle,
                        style = if (compactLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                        color = CommandGold,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.chooseOperativeSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Scrollable middle (Character cards + Starter Outfit selector)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardRowHeight),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val cards = listOf(
                            Triple(CharacterId.SEDO, strings.sedoName, strings.sedoRole to atlas.sedoBig.bitmap),
                            Triple(CharacterId.MNO, strings.mnoName, strings.mnoRole to atlas.mnoBig.bitmap)
                        )
                        cards.forEach { (charId, name, meta) ->
                            val (role, bmp) = meta
                            val selected = chosen == charId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) CommandGold.copy(alpha = 0.16f)
                                        else ObsidianNight.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) CommandGold else BorderSubtle,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { chosen = charId }
                                    .padding(10.dp)
                                    .testTag("first_pick_${charId.name.lowercase()}")
                            ) {
                                if (selected) {
                                    CharacterOutfitPreviewCanvas(
                                        atlas = atlas,
                                        characterId = charId,
                                        outfitId = chosenOutfit,
                                        weaponId = profile.equippedWeapons.firstOrNull() ?: "kestrel_ar",
                                        weaponSkinId = profile.selectedWeaponSkin,
                                        transparentBg = true,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .width(86.dp)
                                    )
                                } else {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .widthIn(max = 86.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (selected) CommandGold else Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = SquadEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = role,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyberCyan,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Starter Outfit Selector Strip (so user can inspect/pick outfit before confirming)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianNight.copy(alpha = 0.65f))
                            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (language == AppLanguage.AR) "الزي:" else "Outfit:",
                            style = MaterialTheme.typography.labelMedium,
                            color = CommandGold,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            availableOutfits.forEach { item ->
                                val outfitSelected = chosenOutfit == item.id
                                val outfitLabel = if (language == AppLanguage.AR) item.nameAr else item.nameEn
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (outfitSelected) SquadEmerald.copy(alpha = 0.18f)
                                            else TacticalSlate
                                        )
                                        .border(
                                            width = if (outfitSelected) 1.5.dp else 1.dp,
                                            color = if (outfitSelected) SquadEmerald else BorderSubtle,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { chosenOutfit = item.id }
                                        .padding(horizontal = 10.dp)
                                        .testTag("first_outfit_${item.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(item.accentColor)
                                    )
                                    Text(
                                        text = outfitLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (outfitSelected) SquadEmerald else Color.White,
                                        fontWeight = if (outfitSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    if (outfitSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = SquadEmerald,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Always-visible pinned Confirm Character & Outfit Button
                val chosenName = if (chosen == CharacterId.SEDO) strings.sedoName else strings.mnoName
                val confirmText = if (language == AppLanguage.AR) {
                    "تأكيد اختيار ($chosenName) والزي والدخول"
                } else {
                    "CONFIRM $chosenName & OUTFIT"
                }
                Button(
                    onClick = {
                        if (!isSubmitting) {
                            isSubmitting = true
                            onConfirmSelection(chosen, chosenOutfit)
                        }
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CommandGold,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(48.dp)
                        .testTag("confirm_first_character_btn")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = ObsidianNight,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = confirmText,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
