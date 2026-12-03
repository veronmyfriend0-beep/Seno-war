package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PanToolAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.HudButtonOverride
import com.example.data.HudControlId
import com.example.data.HudLayoutPreset
import com.example.engine.SpriteAtlas
import com.example.engine.SpriteSheetSpec
import com.example.i18n.SenoLocalizedStrings
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SquadEmerald
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Shared glassmorphism multi-touch joystick with zero touch-slop delay.
 */
@Composable
fun VirtualJoystickPad(
    label: String,
    accent: Color,
    sizeDp: Int = 96,
    baseSprite: SpriteSheetSpec? = null,
    knobSprite: SpriteSheetSpec? = null,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onVector: (Float, Float, Float) -> Unit,
    onRelease: () -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    val gestureMod = if (interactive) {
        Modifier.pointerInput(sizeDp) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = (size.width / 2f - 18f).coerceAtLeast(10f)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                down.consume()
                active = true
                fun updatePos(pos: Offset) {
                    val delta = pos - center
                    val len = delta.getDistance().coerceAtLeast(0.001f)
                    val clamped = if (len > maxR) delta * (maxR / len) else delta
                    knobOffset = clamped
                    val nx = (clamped.x / maxR).coerceIn(-1f, 1f)
                    val ny = (clamped.y / maxR).coerceIn(-1f, 1f)
                    val mag = (len / maxR).coerceIn(0f, 1f)
                    onVector(nx, ny, mag)
                }
                if ((down.position - center).getDistance() > 8f) {
                    updatePos(down.position)
                } else {
                    knobOffset = Offset.Zero
                    onVector(0f, 0f, 0f)
                }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        change?.consume()
                        break
                    }
                    change.consume()
                    updatePos(change.position)
                }
                active = false
                knobOffset = Offset.Zero
                onRelease()
            }
        }
    } else Modifier

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (active) {
                        listOf(accent.copy(alpha = 0.22f), Color(0x660B0E16))
                    } else {
                        listOf(Color(0x22FFFFFF), Color(0x550B0E16))
                    }
                )
            )
            .border(
                width = if (active) 1.8.dp else if (baseSprite != null) 0.9.dp else 1.4.dp,
                color = if (active) accent.copy(alpha = 0.92f) else accent.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .then(gestureMod),
        contentAlignment = Alignment.Center
    ) {
        if (baseSprite != null) {
            Image(
                bitmap = baseSprite.bitmap,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                alpha = if (active) 0.96f else 0.85f,
                modifier = Modifier.fillMaxSize().padding(3.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size((sizeDp - 26).dp)
                    .border(1.dp, accent.copy(alpha = 0.24f), CircleShape)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.55f))
        }
        val knobSize = (sizeDp * 0.36f).roundToInt().coerceIn(34, 52)
        if (knobSprite != null) {
            Image(
                bitmap = knobSprite.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .absoluteOffset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                    .size(knobSize.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                    .size(knobSize.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.88f))
                    .border(2.dp, Color.White.copy(alpha = 0.88f), CircleShape)
            )
        }
    }
}

@Composable
fun TacticalChipBtn(
    label: String,
    active: Boolean,
    sprite: SpriteSheetSpec? = null,
    sizeDp: Int = 48,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(if (enabled && pressed) 0.92f else 1f, label = "tactical_chip_scale")
    val clickMod = if (enabled) {
        Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    } else Modifier
    Box(
        modifier = modifier
            .size(sizeDp.coerceAtLeast(48).dp)
            .graphicsLayer { scaleX = scaleAnim; scaleY = scaleAnim }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = when {
                        active -> listOf(FfGoldBright.copy(alpha = 0.92f), FfGoldPrimary.copy(alpha = 0.85f))
                        pressed -> listOf(Color(0xCC263144), Color(0xCC131924))
                        else -> listOf(Color(0x99161D2B), Color(0xB30A0E16))
                    }
                )
            )
            .border(1.4.dp, if (active || pressed) Color.White else Color.White.copy(alpha = 0.48f), CircleShape)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        if (sprite != null) {
            Image(
                bitmap = sprite.bitmap,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size((sizeDp * 0.66f).roundToInt().dp)
            )
        } else {
            Text(
                text = label,
                fontSize = 9.sp,
                color = if (active) ObsidianNight else Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ActionCircleBtn(
    label: String,
    accent: Color,
    icon: ImageVector? = null,
    sprite: SpriteSheetSpec? = null,
    subTag: String? = null,
    sizeDp: Int = 48,
    active: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(if (enabled && pressed) 0.92f else 1f, label = "action_circle_scale")
    val clickMod = if (enabled) {
        Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    } else Modifier
    Box(
        modifier = modifier
            .size(sizeDp.coerceAtLeast(48).dp)
            .graphicsLayer { scaleX = scaleAnim; scaleY = scaleAnim }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = when {
                        active -> listOf(accent.copy(alpha = 0.42f), Color(0xCC121722))
                        pressed -> listOf(accent.copy(alpha = 0.28f), Color(0xCC121722))
                        else -> listOf(Color(0x99161D2B), Color(0xB3090C14))
                    }
                )
            )
            .border(1.4.dp, if (active || pressed) Color.White else accent.copy(alpha = 0.70f), CircleShape)
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        if (sprite != null) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Image(
                    bitmap = sprite.bitmap,
                    contentDescription = subTag ?: label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size((sizeDp * 0.66f).roundToInt().dp)
                )
                if (label.length <= 3 && label.all { it.isDigit() }) {
                    Text(
                        text = label,
                        fontSize = 9.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 5.dp, bottom = 3.dp)
                    )
                }
            }
        } else if (icon != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = subTag ?: label, tint = accent, modifier = Modifier.size(18.dp))
                if (label.length <= 4) {
                    Text(label, fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontSize = 10.sp, color = accent, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                if (!subTag.isNullOrBlank()) {
                    Text(subTag, fontSize = 7.sp, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                }
            }
        }
    }
}

fun hudControlDisplayName(id: HudControlId, strings: SenoLocalizedStrings): String = when (id) {
    HudControlId.MOVE_JOYSTICK -> strings.moveLabel
    HudControlId.SPRINT -> strings.sprintLabel
    HudControlId.PRONE -> strings.proneLabel
    HudControlId.CROUCH -> strings.crouchLabel
    HudControlId.MEDKIT -> strings.healLabel
    HudControlId.DRINK -> strings.drinkLabel
    HudControlId.AIM_JOYSTICK -> strings.aimLabel
    HudControlId.FIRE -> strings.fireLabel
    HudControlId.ADS_SCOPE -> strings.adsLabel
    HudControlId.JET_JUMP -> strings.flyLabel
    HudControlId.RELOAD -> strings.reloadLabel
    HudControlId.SWITCH_WEAPON -> strings.switchWeaponLabel
    HudControlId.MELEE -> strings.meleeLabel
    HudControlId.ROLL -> strings.rollLabel
    HudControlId.GRENADE -> strings.fragLabel
    HudControlId.INTERACT -> strings.interactLabel
}

/**
 * Fullscreen PUBG/Free Fire style interactive HUD Layout Customizer + Live Test Controls Sandbox.
 * - Edit Mode: Drag any button to reposition anywhere in its cluster, tap to select, resize & adjust opacity.
 * - Live Test Mode: Real multi-touch response test before entering battle with live telemetry readout.
 */
@Composable
fun HudCustomizerOverlay(
    settings: GameSettings,
    atlas: SpriteAtlas,
    strings: SenoLocalizedStrings,
    onSaveOverrides: (Map<HudControlId, HudButtonOverride>) -> Unit,
    onResetOverrides: () -> Unit,
    onClose: () -> Unit
) {
    val draftOverrides = remember(settings.hudOverrides) {
        mutableStateMapOf<HudControlId, HudButtonOverride>().apply {
            putAll(settings.hudOverrides)
        }
    }
    var isLiveTestMode by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf(HudControlId.FIRE) }

    // Live Test Mode simulation state
    var testMoveX by remember { mutableFloatStateOf(0f) }
    var testMoveY by remember { mutableFloatStateOf(0f) }
    var testAimAngle by remember { mutableFloatStateOf(0f) }
    var testFiring by remember { mutableStateOf(false) }
    var testButtonFiring by remember { mutableStateOf(false) }
    var testJetHeld by remember { mutableStateOf(false) }
    var testAdsActive by remember { mutableStateOf(false) }
    var testSprintHeld by remember { mutableStateOf(false) }
    var testStance by remember { mutableStateOf(strings.standLabel) }
    var testLastAction by remember { mutableStateOf("-") }
    var testActionCount by remember { mutableIntStateOf(0) }

    BackHandler { onClose() }

    fun overrideFor(id: HudControlId): HudButtonOverride = draftOverrides[id] ?: HudButtonOverride()

    fun updateOverride(id: HudControlId, transform: (HudButtonOverride) -> HudButtonOverride) {
        draftOverrides[id] = transform(overrideFor(id)).clamped()
    }

    fun recordTestAction(name: String) {
        testLastAction = name
        testActionCount++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2060911))
    ) {
        // Subtle tactical coordinate grid background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = 0.045f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            drawLine(CyberCyan.copy(alpha = 0.16f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.5f)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP TOOLBAR: Mode Switcher + Reset + Save + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(FfGlassDeep)
                    .border(1.dp, FfGlassBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (!isLiveTestMode) FfGoldPrimary else Color(0x99121622))
                            .border(1.dp, if (!isLiveTestMode) FfGoldBright else FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { isLiveTestMode = false }
                            .padding(horizontal = 12.dp)
                            .testTag("hud_mode_edit_btn")
                    ) {
                        Text(
                            text = strings.hudEditModeLabel,
                            color = if (!isLiveTestMode) ObsidianNight else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isLiveTestMode) CyberCyan else Color(0x99121622))
                            .border(1.dp, if (isLiveTestMode) Color.White else FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { isLiveTestMode = true }
                            .padding(horizontal = 12.dp)
                            .testTag("hud_mode_test_btn")
                    ) {
                        Text(
                            text = strings.hudTestModeLabel,
                            color = if (isLiveTestMode) ObsidianNight else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(CrimsonAlert.copy(alpha = 0.22f))
                            .border(1.dp, CrimsonAlert.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                            .clickable {
                                draftOverrides.clear()
                                onResetOverrides()
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("hud_reset_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.RestartAlt, contentDescription = strings.resetLayoutLabel, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(strings.resetLayoutLabel, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    FfGoldActionButton(
                        text = strings.saveLayoutLabel,
                        height = 40.dp,
                        onClick = {
                            onSaveOverrides(draftOverrides.toMap())
                            onClose()
                        },
                        modifier = Modifier.testTag("hud_save_btn")
                    )

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x99141824))
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .testTag("hud_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancel, tint = Color.White)
                    }
                }
            }

            // 2. MIDDLE INSPECTOR (Edit Mode) OR LIVE TELEMETRY (Live Test Mode)
            if (!isLiveTestMode) {
                val sel = overrideFor(selectedId)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(FfGlassDark)
                        .border(1.dp, FfGoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = hudControlDisplayName(selectedId, strings),
                            color = FfGoldBright,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = strings.dragHintLabel,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.btnSizeLabel, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("${(sel.scale * 100).roundToInt()}%", fontSize = 11.sp, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                            }
                            Slider(
                                value = sel.scale,
                                onValueChange = { v -> updateOverride(selectedId) { it.copy(scale = v) } },
                                valueRange = 0.65f..1.60f,
                                colors = SliderDefaults.colors(
                                    thumbColor = FfGoldBright,
                                    activeTrackColor = FfGoldPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.height(26.dp).testTag("hud_selected_scale_slider")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.btnOpacityLabel, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("${(sel.alpha * 100).roundToInt()}%", fontSize = 11.sp, color = CyberCyan, fontWeight = FontWeight.ExtraBold)
                            }
                            Slider(
                                value = sel.alpha,
                                onValueChange = { v -> updateOverride(selectedId) { it.copy(alpha = v) } },
                                valueRange = 0.30f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberCyan,
                                    activeTrackColor = CyberCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.height(26.dp).testTag("hud_selected_alpha_slider")
                            )
                        }
                    }
                }
            } else {
                // Live Multi-Touch Test Telemetry Strip
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 580.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(FfGlassDark)
                        .border(1.2.dp, if (testFiring || testButtonFiring) CrimsonAlert else CyberCyan, RoundedCornerShape(6.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${strings.moveLabel}: (${String.format("%.2f", testMoveX)}, ${String.format("%.2f", testMoveY)})  •  $testStance" +
                                if (testSprintHeld) " • ${strings.sprintLabel}" else "",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.aimLabel}: ${Math.toDegrees(testAimAngle.toDouble()).roundToInt()}°  •  " +
                                (if (testAdsActive) "${strings.adsLabel} ON" else "${strings.adsLabel} OFF") +
                                (if (testJetHeld) " • ${strings.flyLabel}" else ""),
                            color = if (testAdsActive) FfGoldBright else CyberCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (testFiring || testButtonFiring) "● ${strings.fireLabel}" else "READY",
                            color = if (testFiring || testButtonFiring) CrimsonAlert else SquadEmerald,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "$testLastAction (#$testActionCount)",
                            color = FfGoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 3. INTERACTIVE 1:1 LTR HUD SANDBOX STAGE
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val swapSides = settings.controlHandedness == ControlHandedness.LEFT_HANDED
                val presetScale = when (settings.controlLayoutPreset) {
                    HudLayoutPreset.COMPACT -> 0.90f
                    HudLayoutPreset.CLAW -> 1.0f
                    HudLayoutPreset.DEFAULT -> 1.0f
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .alpha(settings.controlOpacity.coerceIn(0.35f, 1f))
                ) {
                    val availableForClusters = (maxWidth.value - 224f).coerceAtLeast(320f)
                    val baseTotalWidth = 216f + 240f
                    val viewportFit = (availableForClusters / baseTotalWidth).coerceIn(0.74f, 1.05f)
                    val ctrlScale = (settings.controlScale.coerceIn(0.75f, 1.35f) * presetScale).coerceAtMost(viewportFit * 1.08f)

                    val joySizeDp = (108f * ctrlScale).roundToInt().coerceIn(82, 140)
                    val aimSizeDp = (94f * ctrlScale).roundToInt().coerceIn(74, 126)
                    val fireSizeDp = (66f * ctrlScale).roundToInt().coerceIn(52, 86)
                    val jetSizeDp = (54f * ctrlScale).roundToInt().coerceIn(48, 72)
                    val btnSizeDp = (48f * ctrlScale).roundToInt().coerceIn(48, 62)

                    fun scaled(base: Float): Dp = (base * ctrlScale).dp
                    fun mirrorX(fromOuter: Dp, itemSize: Dp, clusterWidth: Dp, outerIsLeft: Boolean): Dp =
                        if (outerIsLeft) fromOuter else (clusterWidth - fromOuter - itemSize)

                    @Composable
                    fun EditableHudSlot(
                        id: HudControlId,
                        baseX: Dp,
                        baseY: Dp,
                        alignment: Alignment = Alignment.BottomStart,
                        content: @Composable () -> Unit
                    ) {
                        val ov = overrideFor(id)
                        val isSel = !isLiveTestMode && selectedId == id
                        Box(
                            modifier = Modifier
                                .align(alignment)
                                .offset(x = baseX + ov.offsetX.dp, y = baseY + ov.offsetY.dp)
                                .graphicsLayer {
                                    scaleX = ov.scale
                                    scaleY = ov.scale
                                    alpha = ov.alpha
                                }
                                .then(
                                    if (!isLiveTestMode) {
                                        Modifier
                                            .border(
                                                width = if (isSel) 2.dp else 1.dp,
                                                color = if (isSel) FfGoldBright else Color.White.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .pointerInput(id) {
                                                detectDragGestures(
                                                    onDragStart = { selectedId = id },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val dxDp = dragAmount.x / density
                                                        val dyDp = dragAmount.y / density
                                                        updateOverride(id) {
                                                            it.copy(offsetX = it.offsetX + dxDp, offsetY = it.offsetY + dyDp)
                                                        }
                                                    }
                                                )
                                            }
                                            .clickable { selectedId = id }
                                            .testTag("edit_slot_${id.name.lowercase()}")
                                    } else Modifier
                                )
                        ) {
                            content()
                        }
                    }

                    val moveOuterIsLeft = !swapSides
                    val moveWidth = scaled(216f).coerceAtLeast((joySizeDp + btnSizeDp * 2 + 12).dp)
                    val moveHeight = scaled(180f).coerceAtLeast((joySizeDp + btnSizeDp + 20).dp)

                    val combatOuterIsLeft = swapSides
                    val combatWidth = scaled(240f).coerceAtLeast((aimSizeDp + fireSizeDp + btnSizeDp + 20).dp)
                    val combatHeight = scaled(190f).coerceAtLeast((aimSizeDp + jetSizeDp + btnSizeDp + 16).dp)
                    val isClaw = settings.controlLayoutPreset == HudLayoutPreset.CLAW

                    // LEFT / MOVE CLUSTER
                    Box(
                        modifier = Modifier
                            .align(if (moveOuterIsLeft) Alignment.BottomStart else Alignment.BottomEnd)
                            .size(width = moveWidth, height = moveHeight)
                    ) {
                        val joyX = mirrorX(0.dp, joySizeDp.dp, moveWidth, moveOuterIsLeft)
                        val sprintX = mirrorX(((joySizeDp - btnSizeDp) / 2f).dp, btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                        val proneX = mirrorX(scaled(114f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                        val crouchX = mirrorX(scaled(168f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                        val medX = mirrorX(scaled(114f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                        val drinkX = mirrorX(scaled(168f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)

                        EditableHudSlot(HudControlId.MOVE_JOYSTICK, joyX, 0.dp) {
                            VirtualJoystickPad(
                                label = strings.moveLabel,
                                accent = Color.White,
                                sizeDp = joySizeDp,
                                baseSprite = atlas.hudJoyBase,
                                knobSprite = atlas.hudJoyKnob,
                                interactive = isLiveTestMode,
                                onVector = { dx, dy, _ ->
                                    testMoveX = dx
                                    testMoveY = dy
                                },
                                onRelease = {
                                    testMoveX = 0f
                                    testMoveY = 0f
                                }
                            )
                        }

                        EditableHudSlot(HudControlId.SPRINT, sprintX, -(joySizeDp + 16).dp) {
                            ActionCircleBtn(
                                label = strings.sprintLabel,
                                accent = if (testSprintHeld) FfGoldPrimary else Color.White,
                                icon = Icons.Default.DirectionsRun,
                                sprite = atlas.hudSprint,
                                sizeDp = btnSizeDp,
                                active = testSprintHeld,
                                enabled = isLiveTestMode
                            ) {
                                testSprintHeld = !testSprintHeld
                                recordTestAction(strings.sprintLabel)
                            }
                        }

                        EditableHudSlot(HudControlId.PRONE, proneX, -scaled(84f)) {
                            TacticalChipBtn(
                                label = strings.proneLabel,
                                active = testStance == strings.proneLabel,
                                sprite = atlas.hudProne,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) {
                                testStance = if (testStance == strings.proneLabel) strings.standLabel else strings.proneLabel
                                recordTestAction(testStance)
                            }
                        }

                        EditableHudSlot(HudControlId.CROUCH, crouchX, -scaled(58f)) {
                            TacticalChipBtn(
                                label = strings.crouchLabel,
                                active = testStance == strings.crouchLabel,
                                sprite = atlas.hudCrouch,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) {
                                testStance = if (testStance == strings.crouchLabel) strings.standLabel else strings.crouchLabel
                                recordTestAction(testStance)
                            }
                        }

                        EditableHudSlot(HudControlId.MEDKIT, medX, 0.dp) {
                            ActionCircleBtn(
                                label = "3",
                                accent = Color.White,
                                icon = Icons.Default.LocalHospital,
                                sprite = atlas.hudMedkit,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.healLabel) }
                        }

                        EditableHudSlot(HudControlId.DRINK, drinkX, 0.dp) {
                            ActionCircleBtn(
                                label = "2",
                                accent = CyberCyan,
                                icon = Icons.Default.LocalDrink,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.drinkLabel) }
                        }
                    }

                    // CENTER INTERACT BUTTON ABOVE HP BAR PLACEHOLDER
                    EditableHudSlot(
                        id = HudControlId.INTERACT,
                        baseX = 0.dp,
                        baseY = -scaled(56f),
                        alignment = Alignment.BottomCenter
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(FfGlassDark)
                                .border(1.4.dp, FfGoldPrimary, RoundedCornerShape(24.dp))
                                .then(
                                    if (isLiveTestMode) Modifier.clickable { recordTestAction(strings.interactLabel) }
                                    else Modifier
                                )
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.PanToolAlt, contentDescription = strings.interactLabel, tint = FfGoldBright, modifier = Modifier.size(17.dp))
                            Text(strings.interactLabel, color = FfGoldBright, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // RIGHT / COMBAT CLUSTER
                    Box(
                        modifier = Modifier
                            .align(if (combatOuterIsLeft) Alignment.BottomStart else Alignment.BottomEnd)
                            .size(width = combatWidth, height = combatHeight)
                    ) {
                        val aimX = mirrorX(0.dp, aimSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val fireX = mirrorX(if (isClaw) scaled(102f) else scaled(104f), fireSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val fireY = if (isClaw) -scaled(104f) else -scaled(8f)
                        val jetX = mirrorX(scaled(8f), jetSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val jetY = -scaled(102f)
                        val adsX = mirrorX(if (isClaw) scaled(174f) else scaled(68f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val adsY = if (isClaw) -scaled(112f) else -scaled(138f)
                        val reloadX = mirrorX(if (isClaw) scaled(106f) else scaled(72f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val reloadY = if (isClaw) -scaled(24f) else -scaled(84f)
                        val meleeX = mirrorX(if (isClaw) scaled(174f) else scaled(128f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val meleeY = if (isClaw) -scaled(56f) else -scaled(78f)
                        val switchX = mirrorX(if (isClaw) scaled(224f) else scaled(126f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val switchY = if (isClaw) -scaled(64f) else -scaled(138f)
                        val rollX = mirrorX(if (isClaw) scaled(216f) else scaled(184f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val rollY = if (isClaw) -scaled(2f) else -scaled(58f)
                        val grenadeX = mirrorX(if (isClaw) scaled(164f) else scaled(184f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                        val grenadeY = -scaled(2f)

                        EditableHudSlot(HudControlId.AIM_JOYSTICK, aimX, 0.dp) {
                            VirtualJoystickPad(
                                label = strings.aimLabel,
                                accent = FfGoldPrimary,
                                sizeDp = aimSizeDp,
                                baseSprite = atlas.hudAim,
                                knobSprite = atlas.hudJoyKnob,
                                interactive = isLiveTestMode,
                                onVector = { dx, dy, mag ->
                                    if (mag > 0.14f) testAimAngle = atan2(dy, dx)
                                    testFiring = mag >= 0.58f
                                },
                                onRelease = { testFiring = false }
                            )
                        }

                        EditableHudSlot(HudControlId.FIRE, fireX, fireY) {
                            val fireTouchMod = if (isLiveTestMode) {
                                Modifier.pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = true)
                                        down.consume()
                                        testButtonFiring = true
                                        recordTestAction(strings.fireLabel)
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                            if (ch == null || !ch.pressed) break
                                            ch.consume()
                                        }
                                        testButtonFiring = false
                                    }
                                }
                            } else Modifier
                            Box(
                                modifier = Modifier
                                    .size(fireSizeDp.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = if (testButtonFiring) {
                                                listOf(CrimsonAlert.copy(alpha = 0.7f), Color(0xCC240B10))
                                            } else {
                                                listOf(Color(0x99262C38), Color(0xBB0A0D14))
                                            }
                                        )
                                    )
                                    .border(2.2.dp, if (testButtonFiring) Color.White else FfGoldPrimary, CircleShape)
                                    .then(fireTouchMod),
                                contentAlignment = Alignment.Center
                            ) {
                                val fireSprite = atlas.hudFire
                                if (fireSprite != null) {
                                    Image(
                                        bitmap = fireSprite.bitmap,
                                        contentDescription = strings.fireLabel,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((fireSizeDp * 0.66f).roundToInt().dp)
                                    )
                                } else {
                                    Icon(Icons.Default.MyLocation, contentDescription = strings.fireLabel, tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }

                        EditableHudSlot(HudControlId.JET_JUMP, jetX, jetY) {
                            val jetTouchMod = if (isLiveTestMode) {
                                Modifier.pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = true)
                                        down.consume()
                                        testJetHeld = true
                                        recordTestAction(strings.flyLabel)
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                            if (ch == null || !ch.pressed) break
                                            ch.consume()
                                        }
                                        testJetHeld = false
                                    }
                                }
                            } else Modifier
                            Box(
                                modifier = Modifier
                                    .size(jetSizeDp.dp)
                                    .clip(CircleShape)
                                    .background(if (testJetHeld) CyberCyan.copy(alpha = 0.42f) else FfGlassDark)
                                    .border(1.8.dp, if (testJetHeld) Color.White else CyberCyan.copy(alpha = 0.85f), CircleShape)
                                    .then(jetTouchMod),
                                contentAlignment = Alignment.Center
                            ) {
                                val jumpSprite = atlas.hudJump
                                if (jumpSprite != null) {
                                    Image(
                                        bitmap = jumpSprite.bitmap,
                                        contentDescription = strings.flyLabel,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size((jetSizeDp - 12).dp)
                                    )
                                } else {
                                    Icon(Icons.Default.FlightTakeoff, contentDescription = strings.flyLabel, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        EditableHudSlot(HudControlId.ADS_SCOPE, adsX, adsY) {
                            ActionCircleBtn(
                                label = strings.adsLabel,
                                accent = if (testAdsActive) FfGoldBright else CyberCyan,
                                icon = Icons.Default.CenterFocusStrong,
                                sprite = atlas.hudScope6x,
                                subTag = strings.adsLabel,
                                sizeDp = btnSizeDp,
                                active = testAdsActive,
                                enabled = isLiveTestMode
                            ) {
                                testAdsActive = !testAdsActive
                                recordTestAction(strings.adsLabel)
                            }
                        }

                        EditableHudSlot(HudControlId.RELOAD, reloadX, reloadY) {
                            ActionCircleBtn(
                                label = strings.reloadLabel,
                                accent = FfGoldPrimary,
                                icon = Icons.Default.Refresh,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.reloadLabel) }
                        }

                        EditableHudSlot(HudControlId.SWITCH_WEAPON, switchX, switchY) {
                            ActionCircleBtn(
                                label = strings.switchWeaponLabel,
                                accent = FfGoldBright,
                                icon = Icons.Default.SwapHoriz,
                                subTag = strings.switchWeaponLabel,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.switchWeaponLabel) }
                        }

                        EditableHudSlot(HudControlId.MELEE, meleeX, meleeY) {
                            ActionCircleBtn(
                                label = strings.meleeLabel,
                                accent = SquadEmerald,
                                icon = Icons.Default.Bolt,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.meleeLabel) }
                        }

                        EditableHudSlot(HudControlId.ROLL, rollX, rollY) {
                            ActionCircleBtn(
                                label = strings.rollLabel,
                                accent = Color.White,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.rollLabel) }
                        }

                        EditableHudSlot(HudControlId.GRENADE, grenadeX, grenadeY) {
                            ActionCircleBtn(
                                label = "2",
                                accent = CrimsonAlert,
                                sprite = atlas.hudGrenade,
                                subTag = strings.fragLabel,
                                sizeDp = btnSizeDp,
                                enabled = isLiveTestMode
                            ) { recordTestAction(strings.fragLabel) }
                        }
                    }
                }
            }
        }
    }
}
