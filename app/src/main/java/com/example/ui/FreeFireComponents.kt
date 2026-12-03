package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlas
import com.example.i18n.SenoLocalizedStrings
import com.example.model.CharacterId
import com.example.model.UserProfile
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldDeep
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.FfSteelDark
import com.example.ui.theme.FfSteelLight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SquadEmerald

/**
 * Chamfered Free Fire tactical panel shape (sleek 4dp/8dp cut corners).
 */
fun ffChamferShape(cutDp: Float = 8f): Shape = GenericShape { size, _ ->
    val c = cutDp.coerceAtMost(size.minDimension * 0.28f)
    moveTo(c, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - c)
    lineTo(size.width - c, size.height)
    lineTo(0f, size.height)
    lineTo(0f, c)
    close()
}

/**
 * Translucent dark glass container matching Free Fire lobby & store panels.
 */
@Composable
fun FfGlassPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = FfGlassBorder,
    borderWidth: Dp = 1.dp,
    shape: Shape = RoundedCornerShape(6.dp),
    alphaFill: Float = 0.78f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ff_panel_press"
    )
    val base = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF141824).copy(alpha = alphaFill),
                    Color(0xFF090C12).copy(alpha = (alphaFill + 0.12f).coerceAtMost(0.96f))
                )
            )
        )
        .border(borderWidth, borderColor, shape)

    val finalMod = if (onClick != null) {
        base.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = FfGoldBright),
            onClick = onClick
        )
    } else base

    Box(modifier = finalMod, content = content)
}

/**
 * Radiant Amber-Gold Free Fire primary button (START / PLAY AGAIN / CONFIRM / BUY).
 */
@Composable
fun FfGoldActionButton(
    text: String,
    modifier: Modifier = Modifier,
    subText: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ff_gold_press"
    )
    val shape = ffChamferShape(10f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .shadow(if (enabled) 12.dp else 0.dp, shape, ambientColor = FfGoldPrimary, spotColor = FfGoldPrimary)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(FfGoldBright, FfGoldPrimary, FfGoldDeep)
                )
            )
            .border(1.2.dp, Color(0xFFFFF4B8), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        // Subtle diagonal metallic highlight inside the button like Free Fire's START button
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val poly = Path().apply {
                moveTo(w * 0.14f, 0f)
                lineTo(w * 0.30f, 0f)
                lineTo(w * 0.18f, h)
                lineTo(w * 0.02f, h)
                close()
            }
            drawPath(poly, color = Color.White.copy(alpha = 0.16f))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    color = Color(0xFF141008),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subText.isNullOrBlank()) {
                    Text(
                        text = subText,
                        color = Color(0xFF281D06),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Light Steel Gray Free Fire secondary button (Cancel / Return to Lobby).
 */
@Composable
fun FfSteelSecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ff_steel_press"
    )
    val shape = ffChamferShape(8f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFFF3F4F6), FfSteelLight, FfSteelDark))
            )
            .border(1.dp, Color.White.copy(alpha = 0.85f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = ObsidianNight),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = ObsidianNight, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = Color(0xFF141821),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Translucent Square/Rounded Icon Tile used in Top Bar & Combat Voice Controls.
 */
@Composable
fun FfTranslucentIconBtn(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    borderColor: Color = FfGlassBorder,
    fillColor: Color = FfGlassDark,
    sizeDp: Dp = 42.dp,
    shape: Shape = RoundedCornerShape(6.dp),
    tag: String = "",
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "ff_icon_press"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(fillColor)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = FfGoldBright),
                onClick = onClick
            )
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
    }
}

/**
 * Free Fire Horizontal Confirmation / Pause Modal Banner matching reference screenshot 210009.
 * Full-width dark glass band with diagonal cyber streaks, glowing gold underline, and steel + gold buttons.
 */
@Composable
fun FfModalOverlayStrip(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    confirmTestTag: String = "ff_modal_confirm",
    cancelTestTag: String = "ff_modal_cancel",
    extraContent: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9E04060B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xEB0B0D14),
                            Color(0xF5151824),
                            Color(0xEB0B0D14)
                        )
                    )
                )
        ) {
            // Subtle diagonal streak lines + top/bottom hairline accent matching Free Fire modal
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                for (i in 0..8) {
                    val x = w * (0.04f + i * 0.12f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.04f),
                        start = Offset(x, h),
                        end = Offset(x + h * 0.55f, 0f),
                        strokeWidth = 2f
                    )
                }
                drawLine(
                    color = FfGoldPrimary.copy(alpha = 0.45f),
                    start = Offset(0f, 0f),
                    end = Offset(w, 0f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = Color(0x55A855F7),
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 2f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(3.dp)
                            .background(FfGoldPrimary)
                    )
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFD6DCE8)
                )

                extraContent?.invoke()

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FfSteelSecondaryButton(
                        text = cancelText,
                        onClick = onCancel,
                        modifier = Modifier.widthIn(min = 126.dp).testTag(cancelTestTag)
                    )
                    Spacer(Modifier.width(12.dp))
                    FfGoldActionButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.widthIn(min = 136.dp).testTag(confirmTestTag)
                    )
                }
            }
        }
    }
}

/**
 * Glowing Octagonal / Hexagonal Stage Platform drawn beneath characters in Lobby & Wardrobe
 * matching Free Fire reference screenshots 205545 & 205600.
 */
@Composable
fun FfStagePedestal(
    modifier: Modifier = Modifier,
    glowColor: Color = FfGoldPrimary
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        val rx = size.width * 0.44f
        val ry = size.height * 0.24f

        val outerHex = Path().apply {
            moveTo(cx - rx, cy)
            lineTo(cx - rx * 0.56f, cy - ry)
            lineTo(cx + rx * 0.56f, cy - ry)
            lineTo(cx + rx, cy)
            lineTo(cx + rx * 0.62f, cy + ry)
            lineTo(cx - rx * 0.62f, cy + ry)
            close()
        }
        drawPath(
            outerHex,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1F2638).copy(alpha = 0.85f), Color(0xFF0A0D16).copy(alpha = 0.92f))
            )
        )
        drawPath(outerHex, color = Color.White.copy(alpha = 0.35f), style = Stroke(width = 2.5f))

        // Inner energy rim & central radiant core bar
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, glowColor, Color.Transparent)),
            start = Offset(cx - rx * 0.72f, cy),
            end = Offset(cx + rx * 0.72f, cy),
            strokeWidth = 3f
        )
        drawOval(
            color = glowColor.copy(alpha = 0.30f),
            topLeft = Offset(cx - rx * 0.32f, cy - ry * 0.38f),
            size = androidx.compose.ui.geometry.Size(rx * 0.64f, ry * 0.76f)
        )
    }
}

/**
 * Shared Top Player Banner + Coins + Online Presence + Optional Close `X` matching screenshots 205600 & 205727.
 */
@Composable
fun FfTopHeaderBar(
    profile: UserProfile,
    atlas: SpriteAtlas,
    isNetworkConnected: Boolean,
    strings: SenoLocalizedStrings,
    screenTitle: String? = null,
    onProfileClick: (() -> Unit)? = null,
    onCloseClick: (() -> Unit)? = null,
    closeTestTag: String = "shell_close_to_lobby_btn",
    trailingActions: @Composable () -> Unit = {}
) {
    val activeChar = if (profile.selectedCharacter == "MNO") CharacterId.MNO else CharacterId.SEDO
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(FfGlassDeep, FfGlassDark, FfGlassDeep)
                )
            )
            .border(0.6.dp, FfGlassBorder)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Free Fire Player Banner Pill + Coins Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF2B2210).copy(alpha = 0.88f), Color(0xFF141823).copy(alpha = 0.85f))
                        )
                    )
                    .border(1.dp, FfGoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .then(if (onProfileClick != null) Modifier.clickable(onClick = onProfileClick) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("lobby_profile_badge")
            ) {
                Box(modifier = Modifier.size(36.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(ObsidianNight)
                            .border(1.2.dp, FfGoldPrimary, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = if (activeChar == CharacterId.MNO) atlas.mnoBig.bitmap else atlas.sedoBig.bitmap,
                            contentDescription = activeChar.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(2.dp)
                        )
                    }
                    // Free Fire corner Level badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(topStart = 4.dp))
                            .background(ObsidianNight.copy(alpha = 0.92f))
                            .padding(horizontal = 3.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = "${profile.level}",
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PresenceStatusDot(online = isNetworkConnected, sizeDp = 8)
                        Text(
                            text = profile.callsign,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 128.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = profile.rankTier,
                            fontSize = 10.sp,
                            color = FfGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        LinearProgressIndicator(
                            progress = { ((profile.xp % 250L) / 250f).coerceIn(0.06f, 1f) },
                            color = FfGoldPrimary,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.width(46.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }

            // Gold Coin Counter Pill (Free Fire gold coin + numeric)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xBA0B0E17))
                    .border(0.8.dp, FfGoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            ) {
                Image(bitmap = atlas.uiCoin.bitmap, contentDescription = strings.coinsLabel, modifier = Modifier.size(16.dp))
                Text(
                    text = "${profile.coins}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Right: Custom actions + Screen Title + Crisp `X` Close button matching Free Fire subscreens
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            trailingActions()
            if (!screenTitle.isNullOrBlank()) {
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
            if (onCloseClick != null) {
                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x99121620))
                        .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                        .testTag(closeTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.returnLobby,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
