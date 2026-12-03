package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PanToolAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.data.HudButtonOverride
import com.example.data.HudControlId
import com.example.data.HudLayoutPreset
import com.example.engine.CombatWorld
import com.example.engine.EnemyKind
import com.example.engine.MatchSummary
import com.example.engine.PlayerAnimState
import com.example.engine.PlayerInputState
import com.example.engine.SenoAudioEngine
import com.example.engine.SpriteAtlas
import com.example.engine.SpriteSheetSpec
import com.example.engine.drawDestructibleProp
import com.example.engine.drawEnvironmentBackdrops
import com.example.engine.drawHeldTacticalWeapon
import com.example.engine.drawPlayableCharacter
import com.example.engine.drawTacticalEnemy
import com.example.engine.drawTacticalLootPickup
import com.example.engine.drawTacticalReticle
import com.example.engine.drawUndergroundTunnelsAndLights
import com.example.engine.drawWorldFloatingTextsAndNames
import com.example.i18n.AppLanguage
import com.example.i18n.SenoStrings
import com.example.model.CharacterId
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.RoomEvent
import com.example.model.RoomPlayer
import com.example.ui.theme.ArmoredSurface
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.FfBlueTeam
import com.example.ui.theme.FfGlassBorder
import com.example.ui.theme.FfGlassDark
import com.example.ui.theme.FfGlassDeep
import com.example.ui.theme.FfGoldBright
import com.example.ui.theme.FfGoldPrimary
import com.example.ui.theme.FfOrangeTeam
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SquadEmerald
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class StanceMode { STAND, CROUCH, PRONE }

@Composable
fun CombatScreen(
    config: ActiveMatchConfig,
    atlas: SpriteAtlas,
    audio: SenoAudioEngine,
    settings: GameSettings,
    localUid: String,
    remotePlayers: List<RoomPlayer>,
    roomEvents: List<RoomEvent>,
    roomStatus: String? = null,
    roomWinnerId: String = "",
    micMuted: Boolean = true,
    speakerMuted: Boolean = false,
    speakingUids: Set<String> = emptySet(),
    mutedSpeakerUids: Set<String> = emptySet(),
    blockedForListenerUids: Set<String> = emptySet(),
    webrtcConnectedPeers: Int = 0,
    onSetMicEnabled: (Boolean) -> Unit = {},
    onToggleSpeakerMute: () -> Unit = {},
    onToggleMuteIncomingPlayer: (String) -> Unit = {},
    onToggleBlockOutgoingPlayer: (String) -> Unit = {},
    onShowVoiceNotice: (String) -> Unit = {},
    onSaveHudOverrides: (Map<HudControlId, HudButtonOverride>) -> Unit = {},
    onResetHudOverrides: () -> Unit = {},
    onSyncPlayer: (String, String, Double, Double, Double, Double, Double, String, Boolean, Long, Long, String, Long, Long, Boolean) -> Unit,
    onBroadcastShot: (Double, Double, Double, Double, String) -> Unit,
    onBroadcastHit: (String, Int, String) -> Unit,
    onBroadcastEliminate: (String) -> Unit = {},
    onOnlineMatchVictory: (String) -> Unit = {},
    onMatchComplete: (MatchSummary) -> Unit,
    onNextStage: ((Int) -> Unit)?,
    onPlayAgain: (() -> Unit)? = null,
    onExitToLobby: () -> Unit
) {
    val context = LocalContext.current
    val strings = SenoStrings.forLang(settings.language)
    var showVoicePanel by remember { mutableStateOf(false) }
    var voiceNoticeMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(voiceNoticeMsg) {
        if (voiceNoticeMsg != null) {
            kotlinx.coroutines.delay(3000L)
            voiceNoticeMsg = null
        }
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetMicEnabled(true)
        } else {
            onSetMicEnabled(false)
            voiceNoticeMsg = strings.micPermissionRequired
            onShowVoiceNotice(strings.micPermissionRequired)
        }
    }
    val handleMicToggle = {
        if (!micMuted) {
            onSetMicEnabled(false)
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                onSetMicEnabled(true)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    val mapEnv = remember(config.mapId) { GameCatalog.mapById(config.mapId) }
    val arenaBackdrop = rememberAsyncDrawableBitmap(arenaDrawableRes(mapEnv.id), rgb565 = true) ?: atlas.bgFull.bitmap

    val world = remember(config) {
        CombatWorld(
            mode = config.mode,
            map = mapEnv,
            characterId = config.characterId,
            outfitId = config.outfitId,
            weaponSkinId = config.weaponSkinId,
            dungeonStageNumber = config.dungeonStage,
            isFiringRange = config.isFiringRange,
            isOnlineRoom = config.isOnlineRoom,
            roomId = config.roomId,
            localUid = localUid,
            audio = audio,
            graphicsQuality = settings.graphicsQuality,
            bloodVfxIntensity = settings.bloodVfxIntensity,
            equippedWeaponIds = config.equippedWeapons
        ).apply {
            this.onFireNetworkShot = { x, y, dx, dy, wid ->
                onBroadcastShot(x.toDouble(), y.toDouble(), dx.toDouble(), dy.toDouble(), wid)
            }
            this.onHitNetworkPlayer = { targetUid, dmg, wid ->
                onBroadcastHit(targetUid, dmg, wid)
            }
            this.onEliminatedNetwork = { killerUid ->
                onBroadcastEliminate(killerUid)
            }
            this.onOnlineMatchVictory = { winnerUid ->
                onOnlineMatchVictory(winnerUid)
            }
            this.onImmediateStateFlush = {
                if (config.isOnlineRoom) {
                    onSyncPlayer(
                        config.outfitId,
                        config.weaponSkinId,
                        this.playerX.toDouble(),
                        this.playerY.toDouble(),
                        this.playerVx.toDouble(),
                        this.playerVy.toDouble(),
                        this.aimAngle.toDouble(),
                        this.animState.name,
                        this.facingRight,
                        this.hp.toLong(),
                        this.armor.toLong(),
                        this.activeWeapon.id,
                        this.kills.toLong(),
                        this.deaths.toLong(),
                        this.hp > 0 && this.respawnTimer <= 0f
                    )
                }
            }
        }
    }

    LaunchedEffect(settings.graphicsQuality, settings.bloodVfxIntensity, settings.sfxEnabled, settings.musicEnabled) {
        world.graphicsQuality = settings.graphicsQuality
        world.bloodVfxIntensity = settings.bloodVfxIntensity
        audio.sfxEnabled = settings.sfxEnabled
        audio.musicEnabled = settings.musicEnabled
    }

    LaunchedEffect(remotePlayers) {
        world.updateRemotePlayers(remotePlayers)
    }

    LaunchedEffect(roomEvents) {
        world.ingestRemoteEvents(roomEvents)
    }

    LaunchedEffect(roomStatus, roomWinnerId) {
        if (config.isOnlineRoom && roomStatus == "FINISHED" && !world.matchFinished) {
            val won = roomWinnerId == localUid ||
                roomWinnerId == "TEAM:${world.localTeam}" ||
                (config.mode == GameModeId.DUNGEON_COOP && roomWinnerId.isNotBlank())
            world.finishMatch(if (won) "VICTORY" else "DEFEAT")
        }
    }

    var isPaused by remember { mutableStateOf(false) }
    var showHudCustomizerInMatch by remember { mutableStateOf(false) }
    var frameTick by remember { mutableIntStateOf(0) }
    var hudTick by remember { mutableIntStateOf(0) }
    var summaryReported by remember { mutableStateOf(false) }

    // Input states (explicit & command-driven; joystick only for movement)
    var joyMoveX by remember { mutableFloatStateOf(0f) }
    var joyFlyUpHeld by remember { mutableStateOf(false) }
    var jetButtonHeld by remember { mutableStateOf(false) }
    var keyLeftHeld by remember { mutableStateOf(false) }
    var keyRightHeld by remember { mutableStateOf(false) }
    var keyUpHeld by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    var stanceMode by remember { mutableStateOf(StanceMode.STAND) }
    var sprintHeld by remember { mutableStateOf(false) }
    var aimAngle by remember { mutableFloatStateOf(0f) }
    var adsActive by remember { mutableStateOf(false) }
    var stickFiring by remember { mutableStateOf(false) }
    var buttonFiring by remember { mutableStateOf(false) }
    var dodgeQueued by remember { mutableStateOf(false) }
    var reloadQueued by remember { mutableStateOf(false) }
    var meleeQueued by remember { mutableStateOf(false) }
    var grenadeQueued by remember { mutableStateOf(false) }
    var healQueued by remember { mutableStateOf(false) }
    var drinkQueued by remember { mutableStateOf(false) }
    var interactQueued by remember { mutableStateOf(false) }
    var switchQueued by remember { mutableStateOf(false) }
    var slotQueued by remember { mutableStateOf<Int?>(null) }
    var resetRangeQueued by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler {
        if (showHudCustomizerInMatch) {
            showHudCustomizerInMatch = false
        } else if (!world.matchFinished) {
            isPaused = !isPaused
        } else {
            onExitToLobby()
        }
    }

    // 60 FPS Simulation Loop + 18 Hz Online Position Sync + 15 Hz HUD Refresh
    LaunchedEffect(world, isPaused, showHudCustomizerInMatch) {
        var lastNs = 0L
        var syncAccum = 0f
        var hudAccum = 0f
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs == 0L) lastNs = nowNs
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                if (!isPaused && !showHudCustomizerInMatch && !world.matchFinished) {
                    val combinedMoveX = when {
                        keyLeftHeld -> -1f
                        keyRightHeld -> 1f
                        else -> (joyMoveX * settings.joystickSensitivity).coerceIn(-1f, 1f)
                    }
                    val input = PlayerInputState(
                        moveX = combinedMoveX,
                        jumpPressed = jumpQueued,
                        jetpackHeld = jetButtonHeld,
                        flyUpHeld = joyFlyUpHeld || keyUpHeld,
                        crouchToggled = stanceMode == StanceMode.CROUCH,
                        crawlToggled = stanceMode == StanceMode.PRONE,
                        sprintHeld = sprintHeld,
                        aimAngle = aimAngle,
                        adsActive = adsActive,
                        firing = stickFiring || buttonFiring,
                        dodgeTrigger = dodgeQueued,
                        reloadTrigger = reloadQueued,
                        meleeTrigger = meleeQueued,
                        grenadeTrigger = grenadeQueued,
                        healTrigger = healQueued,
                        drinkTrigger = drinkQueued,
                        interactTrigger = interactQueued,
                        switchWeaponTrigger = switchQueued,
                        selectWeaponSlot = slotQueued,
                        resetRangeTrigger = resetRangeQueued
                    )
                    val immediateAction = jumpQueued || dodgeQueued || reloadQueued || meleeQueued ||
                        grenadeQueued || healQueued || drinkQueued || interactQueued || switchQueued || slotQueued != null
                    jumpQueued = false
                    dodgeQueued = false
                    reloadQueued = false
                    meleeQueued = false
                    grenadeQueued = false
                    healQueued = false
                    drinkQueued = false
                    interactQueued = false
                    switchQueued = false
                    slotQueued = null
                    resetRangeQueued = false

                    world.step(dt, input)

                    if (config.isOnlineRoom) {
                        syncAccum += dt
                        if (syncAccum >= 0.055f) {
                            syncAccum = 0f
                            onSyncPlayer(
                                config.outfitId,
                                config.weaponSkinId,
                                world.playerX.toDouble(),
                                world.playerY.toDouble(),
                                world.playerVx.toDouble(),
                                world.playerVy.toDouble(),
                                world.aimAngle.toDouble(),
                                world.animState.name,
                                world.facingRight,
                                world.hp.toLong(),
                                world.armor.toLong(),
                                world.activeWeapon.id,
                                world.kills.toLong(),
                                world.deaths.toLong(),
                                world.hp > 0 && world.respawnTimer <= 0f
                            )
                        }
                    }
                    hudAccum += dt
                    if (immediateAction || hudAccum >= 0.065f) {
                        hudAccum = 0f
                        hudTick++
                    }
                }
                if (world.matchFinished && !summaryReported) {
                    summaryReported = true
                    hudTick++
                    if (config.isOnlineRoom) {
                        onSyncPlayer(
                            config.outfitId,
                            config.weaponSkinId,
                            world.playerX.toDouble(),
                            world.playerY.toDouble(),
                            0.0,
                            0.0,
                            world.aimAngle.toDouble(),
                            world.animState.name,
                            world.facingRight,
                            world.hp.toLong(),
                            world.armor.toLong(),
                            world.activeWeapon.id,
                            world.kills.toLong(),
                            world.deaths.toLong(),
                            world.hp > 0 && world.respawnTimer <= 0f
                        )
                    }
                    world.matchSummary?.let { onMatchComplete(it) }
                }
                frameTick++
            }
        }
    }

    // Force LTR inside combat arena so joystick visual knob & left/right world movement NEVER invert in Arabic RTL!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianNight)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    val pressed = keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { keyLeftHeld = pressed; true }
                        KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { keyRightHeld = pressed; true }
                        KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP -> {
                            keyUpHeld = pressed
                            if (pressed) jumpQueued = true
                            true
                        }
                        KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_C -> {
                            if (pressed) stanceMode = if (stanceMode == StanceMode.CROUCH) StanceMode.STAND else StanceMode.CROUCH
                            true
                        }
                        KeyEvent.KEYCODE_Z -> {
                            if (pressed) stanceMode = if (stanceMode == StanceMode.PRONE) StanceMode.STAND else StanceMode.PRONE
                            true
                        }
                        KeyEvent.KEYCODE_SHIFT_LEFT -> { sprintHeld = pressed; true }
                        KeyEvent.KEYCODE_R -> { if (pressed) reloadQueued = true; true }
                        KeyEvent.KEYCODE_E -> { if (pressed) switchQueued = true; true }
                        KeyEvent.KEYCODE_G -> { if (pressed) grenadeQueued = true; true }
                        KeyEvent.KEYCODE_F -> { if (pressed) meleeQueued = true; true }
                        KeyEvent.KEYCODE_H -> { if (pressed) healQueued = true; true }
                        KeyEvent.KEYCODE_B -> { if (pressed) drinkQueued = true; true }
                        KeyEvent.KEYCODE_T -> { if (pressed) resetRangeQueued = true; true }
                        KeyEvent.KEYCODE_1 -> { if (pressed) slotQueued = 0; true }
                        KeyEvent.KEYCODE_2 -> { if (pressed) slotQueued = 1; true }
                        KeyEvent.KEYCODE_3 -> { if (pressed) slotQueued = 2; true }
                        KeyEvent.KEYCODE_4 -> { if (pressed) slotQueued = 3; true }
                        else -> false
                    }
                }
        ) {
            val canvasHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val worldScale = (canvasHeightPx / 840f).coerceIn(0.65f, 1.8f)
            var adsZoom by remember { mutableFloatStateOf(1f) }

            // 1. 60 FPS Tactical 2D Canvas Renderer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(worldScale) {
                        detectTapGestures { offset ->
                            val zScale = worldScale * adsZoom
                            val worldClickX = offset.x / zScale + world.camX
                            val worldClickY = offset.y / zScale + world.camY
                            aimAngle = atan2(worldClickY - world.shoulderAnchorY(), worldClickX - world.playerX)
                        }
                    }
            ) {
                @Suppress("UNUSED_EXPRESSION")
                frameTick

                val targetZoom = if (world.adsActive) 1.12f else 1.0f
                adsZoom += (targetZoom - adsZoom) * 0.16f
                val baseScale = (size.height / 840f).coerceIn(0.65f, 1.8f)
                val scale = baseScale * adsZoom
                val visWorldW = size.width / scale
                val visWorldH = size.height / scale

                val targetCamX = (world.playerX - visWorldW * 0.42f + cos(world.aimAngle) * (if (world.adsActive) 165f else 115f))
                    .coerceIn(0f, max(0f, world.worldWidth - visWorldW))
                val targetCamY = (world.playerY - visWorldH * 0.68f)
                    .coerceIn(0f, max(0f, world.worldHeight - visWorldH))
                val camLerp = settings.cameraSmoothing.coerceIn(0.08f, 0.45f)
                world.camX += (targetCamX - world.camX) * camLerp
                world.camY += (targetCamY - world.camY) * camLerp

                val shakeX = if (world.screenShake > 0.2f) sin(world.animTimer * 68f) * world.screenShake else 0f
                val shakeY = if (world.screenShake > 0.2f) cos(world.animTimer * 57f) * world.screenShake else 0f

                // Sky & Custom Arena Parallax Backdrop
                drawRect(brush = Brush.verticalGradient(listOf(mapEnv.skyTop, mapEnv.skyBottom)), size = size)
                run {
                    val arenaW = (size.width * 1.15f).toInt().coerceAtLeast(1)
                    val arenaH = (size.height * 0.88f).toInt().coerceAtLeast(1)
                    val arenaParallax = -((world.camX * 0.12f) % arenaW)
                    drawImage(
                        image = arenaBackdrop,
                        dstOffset = IntOffset(arenaParallax.toInt(), 0),
                        dstSize = IntSize(arenaW, arenaH),
                        alpha = if (mapEnv.useDesertBgImage) 0.34f else 0.44f
                    )
                    drawImage(
                        image = arenaBackdrop,
                        dstOffset = IntOffset((arenaParallax + arenaW).toInt(), 0),
                        dstSize = IntSize(arenaW, arenaH),
                        alpha = if (mapEnv.useDesertBgImage) 0.34f else 0.44f
                    )
                    drawRect(mapEnv.skyTop.copy(alpha = 0.28f), size = size)
                }
                if (mapEnv.useDesertBgImage) {
                    val bgImg = atlas.bg.bitmap
                    val parallaxOffset = -(world.camX * 0.18f) % size.width
                    drawImage(
                        image = bgImg,
                        dstOffset = IntOffset(parallaxOffset.toInt(), 0),
                        dstSize = IntSize(size.width.toInt(), (size.height * 0.85f).toInt()),
                        alpha = 0.56f
                    )
                    drawImage(
                        image = bgImg,
                        dstOffset = IntOffset((parallaxOffset + size.width).toInt(), 0),
                        dstSize = IntSize(size.width.toInt(), (size.height * 0.85f).toInt()),
                        alpha = 0.56f
                    )
                }

                withTransform({
                    scale(scale, scale, pivot = Offset.Zero)
                    translate(left = -world.camX + shakeX, top = -world.camY + shakeY)
                }) {
                    // Environment silhouettes (watchtowers, pines, silos, castle battlements)
                    drawEnvironmentBackdrops(
                        mapId = mapEnv.id,
                        worldWidth = world.worldWidth,
                        groundY = world.groundY,
                        accentColor = mapEnv.accentColor
                    )

                    // Surface Ground Slabs, 4 Access Shafts & Mini-Militia Underground Tunnels
                    drawUndergroundTunnelsAndLights(
                        worldWidth = world.worldWidth,
                        groundY = world.groundY,
                        tunnelCeilingY = world.tunnelCeilingY,
                        tunnelFloorY = world.tunnelFloorY,
                        worldHeight = world.worldHeight,
                        slabs = world.platforms,
                        groundColor = mapEnv.groundColor,
                        accentColor = mapEnv.accentColor,
                        animTimer = world.animTimer
                    )

                    // Aerial Platforms, Cover Barricades & Secret Walls
                    for (plat in world.platforms) {
                        if (plat.destroyed || plat.isGroundSlab) continue
                        val col = when {
                            plat.isSecretWall -> Color(0xFF7C5A3C)
                            plat.isCover -> Color(0xFF475569)
                            else -> mapEnv.platformColor
                        }
                        drawRect(col, Offset(plat.x, plat.y), Size(plat.w, plat.h))
                        drawRect(
                            when {
                                plat.isSecretWall -> CommandGold.copy(alpha = 0.65f)
                                plat.isCover -> CyberCyan.copy(alpha = 0.45f)
                                else -> mapEnv.accentColor.copy(alpha = 0.35f)
                            },
                            Offset(plat.x, plat.y),
                            Size(plat.w, 4f)
                        )
                    }

                    // Deterministic Crates & Barrels
                    for (prop in world.props) {
                        drawDestructibleProp(prop)
                    }

                    // PUBG-style Loot Pickups with vertical light beacons & Energy Drinks
                    for (loot in world.loots) {
                        drawTacticalLootPickup(atlas, loot, world.animTimer)
                    }

                    // Safe Zone Storm Walls in Battle Royale
                    if (config.mode == GameModeId.BATTLE_ROYALE && !config.isFiringRange) {
                        val leftBound = world.safeZoneCenterX - world.safeZoneHalfWidth
                        val rightBound = world.safeZoneCenterX + world.safeZoneHalfWidth
                        if (leftBound > 0f) drawRect(Color(0x553B82F6), Offset(0f, 0f), Size(leftBound, world.worldHeight))
                        if (rightBound < world.worldWidth) drawRect(Color(0x553B82F6), Offset(rightBound, 0f), Size(world.worldWidth - rightBound, world.worldHeight))
                        drawLine(CyberCyan, Offset(leftBound, 0f), Offset(leftBound, world.worldHeight), strokeWidth = 5f)
                        drawLine(CyberCyan, Offset(rightBound, 0f), Offset(rightBound, world.worldHeight), strokeWidth = 5f)
                    }

                    // Bespoke Tactical Enemies (including VERON, SHARSHABIL, MASKMAN, SHADOW sprites)
                    for (enemy in world.enemies) {
                        drawTacticalEnemy(enemy, world.groundY, atlas)
                    }

                    // Remote Online Players (1.5x scaled + Jetpack + Synced Outfit & Weapon Skin)
                    for (rp in world.smoothedRemotePlayers.values) {
                        if (rp.playerUid == localUid || !rp.alive) continue
                        val rChar = if (rp.characterId == "MNO") CharacterId.MNO else CharacterId.SEDO
                        val rAnim = enumValues<PlayerAnimState>().firstOrNull { it.name == rp.animState } ?: PlayerAnimState.IDLE
                        val rOnGround = abs(rp.vy) < 12f
                        val rFlying = rAnim == PlayerAnimState.JUMP && rp.vy < -15f && rp.y < world.groundY - 40f
                        val rWeapon = GameCatalog.weaponById(rp.weaponId)
                        drawPlayableCharacter(
                            atlas = atlas,
                            characterId = rChar,
                            animState = rAnim,
                            animTimer = world.animTimer,
                            feetX = rp.x,
                            feetY = rp.y,
                            vx = rp.vx,
                            vy = rp.vy,
                            facingRight = rp.facingRight,
                            onGround = rOnGround,
                            groundY = if (rp.y > world.tunnelCeilingY) world.tunnelFloorY else world.groundY,
                            dodgeTimer = 0f,
                            isFlying = rFlying,
                            outfitId = rp.outfitId,
                            hasGun = !rWeapon.isMelee,
                            isFiring = false
                        )
                        val rShoulderY = rp.y - when (rAnim) {
                            PlayerAnimState.CRAWL -> 39f
                            PlayerAnimState.CROUCH -> 69f
                            else -> 99f
                        }
                        if (rAnim != PlayerAnimState.DODGE_ROLL && rAnim != PlayerAnimState.DEFEAT && rAnim != PlayerAnimState.MELEE) {
                            drawHeldTacticalWeapon(
                                weapon = rWeapon,
                                weaponSkinId = rp.weaponSkinId,
                                shoulderX = rp.x,
                                shoulderY = rShoulderY,
                                aimAngle = rp.aimAngle,
                                recoilOffset = 0f,
                                muzzleFlashActive = false,
                                atlas = atlas,
                                characterId = rChar,
                                isCombatAiming = true
                            )
                        }
                        val ratio = (rp.hp.toFloat() / 100f).coerceIn(0f, 1f)
                        val barColor = if (world.isTeammateTeam(rp.team)) SquadEmerald else CrimsonAlert
                        drawRect(Color.Black.copy(alpha = 0.72f), Offset(rp.x - 32f, rp.y - 182f), Size(64f, 7f))
                        drawRect(barColor, Offset(rp.x - 32f, rp.y - 182f), Size(64f * ratio, 7f))
                    }

                    // Local Playable Character (SEDO / MNO with Jetpack, Roll, Armed/Unarmed Animations & Selected Outfit)
                    val playerAlpha = if (world.invulnTimer > 0f && ((world.animTimer * 20f).toInt() % 2 == 0)) 0.55f else 1f
                    drawPlayableCharacter(
                        atlas = atlas,
                        characterId = config.characterId,
                        animState = world.animState,
                        animTimer = world.animTimer,
                        feetX = world.playerX,
                        feetY = world.playerY,
                        vx = world.playerVx,
                        vy = world.playerVy,
                        facingRight = world.facingRight,
                        onGround = world.onGround,
                        groundY = if (world.playerY > world.tunnelCeilingY) world.tunnelFloorY else world.groundY,
                        dodgeTimer = world.dodgeTimer,
                        isFlying = world.isFlying,
                        alpha = playerAlpha,
                        outfitId = config.outfitId,
                        hasGun = !world.activeWeapon.isMelee,
                        isFiring = world.activeShotTimer > 0f || world.muzzleFlashTimer > 0f,
                        deathProgress = world.defeatAnimTimer
                    )

                    val shoulderY = world.shoulderAnchorY()
                    if (world.animState != PlayerAnimState.DODGE_ROLL &&
                        world.animState != PlayerAnimState.DEFEAT &&
                        world.animState != PlayerAnimState.MELEE
                    ) {
                        drawHeldTacticalWeapon(
                            weapon = world.activeWeapon,
                            weaponSkinId = config.weaponSkinId,
                            shoulderX = world.playerX,
                            shoulderY = shoulderY,
                            aimAngle = world.aimAngle,
                            recoilOffset = world.recoilOffset,
                            muzzleFlashActive = world.muzzleFlashTimer > 0f,
                            atlas = atlas,
                            characterId = config.characterId,
                            isCombatAiming = true,
                            isReloading = world.reloadTimer > 0f,
                            reloadProgress = world.reloadProgress,
                            adsActive = world.adsActive
                        )
                    }

                    val reloadProg = if (world.reloadTimer > 0f) 1f - (world.reloadTimer / world.reloadTotalSec).coerceIn(0f, 1f) else 0f
                    drawTacticalReticle(
                        shoulderX = world.playerX,
                        shoulderY = shoulderY,
                        aimAngle = world.aimAngle,
                        spreadRad = world.currentSpreadRadians(),
                        reloadProgress = reloadProg,
                        isReloading = world.reloadTimer > 0f
                    )

                    // Projectiles, Grenades & Tracers
                    for (p in world.projectiles) {
                        if (p.isGrenade) {
                            val gSpec = atlas.grenadeOlive
                            if (gSpec != null) {
                                withTransform({
                                    rotate(degrees = world.animTimer * 360f, pivot = Offset(p.x, p.y))
                                }) {
                                    drawImage(
                                        gSpec.bitmap,
                                        dstOffset = IntOffset((p.x - 11f).toInt(), (p.y - 13f).toInt()),
                                        dstSize = IntSize(22, 26)
                                    )
                                }
                            } else {
                                drawCircle(SquadEmerald, radius = 9f, center = Offset(p.x, p.y))
                            }
                        } else {
                            drawLine(
                                color = p.color,
                                start = Offset(p.prevX, p.prevY),
                                end = Offset(p.x, p.y),
                                strokeWidth = if (p.isExplosive) 7f else 4f
                            )
                        }
                    }

                    // Particles (muzzle smoke, sparks, explosions, jet exhaust, brass casings)
                    for (pt in world.particles) {
                        val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                        drawCircle(pt.color.copy(alpha = a), radius = pt.size, center = Offset(pt.x, pt.y))
                    }

                    // Crisp World Floating Combat Numbers & Remote Names
                    drawWorldFloatingTextsAndNames(
                        floatingTexts = world.floatingTexts,
                        remotePlayers = world.smoothedRemotePlayers.values,
                        localUid = localUid,
                        isTeammate = { team -> world.isTeammateTeam(team) }
                    )
                }

                // Screen Damage Edge Vignette + Directional Indicator
                if (world.hitFlashTimer > 0f) {
                    val dmgAlpha = (world.hitFlashTimer / 0.18f).coerceIn(0f, 1f)
                    drawRect(
                        color = CrimsonAlert.copy(alpha = dmgAlpha * 0.34f),
                        size = size,
                        style = Stroke(width = 28f)
                    )
                    if (abs(world.lastDamageDirX) > 0.1f) {
                        val edgeX = if (world.lastDamageDirX > 0f) size.width - 20f else 0f
                        drawRect(
                            color = CrimsonAlert.copy(alpha = dmgAlpha * 0.65f),
                            topLeft = Offset(edgeX, size.height * 0.2f),
                            size = Size(20f, size.height * 0.6f)
                        )
                    }
                }
            }

        // 2. Hit Marker Center Crosshair
        if (world.hitMarkerTimer > 0f) {
            Box(modifier = Modifier.align(Alignment.Center)) {
                Text(
                    text = if (world.hitMarkerCrit) "✕ ${strings.critLabel}" else "✕",
                    color = if (world.hitMarkerCrit) CommandGold else CrimsonAlert,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                )
            }
        }

        // 3. Free Fire Top In-Game HUD (reads hudTick at ~15Hz so Canvas stays isolated at 60 FPS)
        @Suppress("UNUSED_EXPRESSION")
        hudTick
        val enemiesLeft = world.enemies.count { it.alive && it.kind != EnemyKind.TARGET_DUMMY }
        val isArabic = settings.language == AppLanguage.AR

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // 3A. TOP-LEFT: Framed Minimap + Vertical Voice Buttons Stack + Floating Mic Mode Popover + Teammate Strips
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left Box: Minimap + Teammate HP Bars directly beneath (matching 205746 & 205859)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Canvas(
                            modifier = Modifier
                                .size(width = 128.dp, height = 58.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDeep)
                                .border(1.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                        ) {
                            @Suppress("UNUSED_EXPRESSION")
                            frameTick
                            val sx = size.width / world.worldWidth
                            val sy = size.height / world.worldHeight
                            if (config.mode == GameModeId.BATTLE_ROYALE) {
                                val l = (world.safeZoneCenterX - world.safeZoneHalfWidth) * sx
                                val w = (world.safeZoneHalfWidth * 2f) * sx
                                drawRect(CyberCyan.copy(alpha = 0.16f), Offset(l, 0f), Size(w, size.height))
                            }
                            world.platforms.filter { !it.destroyed }.forEach {
                                drawRect(Color.White.copy(alpha = 0.45f), Offset(it.x * sx, it.y * sy), Size((it.w * sx).coerceAtLeast(2f), 2f))
                            }
                            drawLine(CyberCyan.copy(alpha = 0.48f), Offset(0f, world.tunnelFloorY * sy), Offset(size.width, world.tunnelFloorY * sy), strokeWidth = 1.5f)
                            world.enemies.filter { it.alive }.forEach {
                                drawCircle(CrimsonAlert, radius = if (it.kind == EnemyKind.BOSS) 4f else 2.5f, center = Offset(it.x * sx, it.y * sy))
                            }
                            remotePlayers.filter { it.playerUid != localUid && it.alive }.forEach {
                                drawCircle(FfGoldPrimary, radius = 3f, center = Offset(it.x.toFloat() * sx, it.y.toFloat() * sy))
                            }
                            drawCircle(SquadEmerald, radius = 4f, center = Offset(world.playerX * sx, world.playerY * sy))
                        }

                        // Compact Squad / Underground / Range Strip underneath Minimap
                        if (config.isOnlineRoom && remotePlayers.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.width(128.dp)
                            ) {
                                remotePlayers.take(4).forEachIndexed { idx, rp ->
                                    val sqColor = when (idx % 4) {
                                        0 -> FfBlueTeam
                                        1 -> FfGoldPrimary
                                        2 -> Color(0xFFE879F9)
                                        else -> SquadEmerald
                                    }
                                    val hpPct = (rp.hp.toFloat() / 100f).coerceIn(0f, 1f)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0x990A0D14))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .background(sqColor, RoundedCornerShape(2.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${idx + 1}", fontSize = 8.sp, color = ObsidianNight, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = rp.callsign,
                                                fontSize = 9.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .background(Color.White.copy(alpha = 0.18f))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(if (rp.alive) hpPct else 0f)
                                                        .fillMaxHeight()
                                                        .background(if (rp.alive) Color.White else CrimsonAlert)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (world.playerY > world.tunnelCeilingY) {
                            Box(
                                modifier = Modifier
                                    .width(128.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(FfGlassDeep)
                                    .border(0.8.dp, CyberCyan.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = strings.undergroundLabel,
                                    fontSize = 9.sp,
                                    color = CyberCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Circular Voice Stack beside Minimap (matching 205746 & 205859)
                    if (config.isOnlineRoom) {
                        val activeSpeakerName = remotePlayers.firstOrNull { it.playerUid in speakingUids }?.callsign
                            ?: if (localUid in speakingUids) strings.micOnLabel else null
                        val localSpeaking = localUid in speakingUids

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(FfGlassDark)
                                    .border(
                                        1.2.dp,
                                        if (speakerMuted) CrimsonAlert else Color.White.copy(alpha = 0.5f),
                                        CircleShape
                                    )
                                    .clickable(onClick = onToggleSpeakerMute)
                                    .testTag("combat_voice_speaker_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                val spkSprite = atlas.hudSpeaker
                                if (spkSprite != null) {
                                    Image(
                                        bitmap = spkSprite.bitmap,
                                        contentDescription = if (speakerMuted) strings.speakerMutedLabel else strings.speakerOnLabel,
                                        contentScale = ContentScale.Fit,
                                        alpha = if (speakerMuted) 0.45f else 1f,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (speakerMuted) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp, 2.5.dp)
                                                .graphicsLayer { rotationZ = -45f }
                                                .background(CrimsonAlert)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (speakerMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (speakerMuted) strings.speakerMutedLabel else strings.speakerOnLabel,
                                        tint = if (speakerMuted) CrimsonAlert else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (localSpeaking) SquadEmerald.copy(alpha = 0.35f) else FfGlassDark)
                                    .border(
                                        if (localSpeaking) 2.dp else 1.2.dp,
                                        if (micMuted) CrimsonAlert else SquadEmerald,
                                        CircleShape
                                    )
                                    .clickable(onClick = handleMicToggle)
                                    .testTag("combat_voice_mic_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                val micSprite = atlas.hudMic
                                if (micSprite != null) {
                                    Image(
                                        bitmap = micSprite.bitmap,
                                        contentDescription = if (micMuted) strings.micMutedLabel else strings.micOnLabel,
                                        contentScale = ContentScale.Fit,
                                        alpha = if (micMuted) 0.45f else 1f,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (micMuted) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp, 2.5.dp)
                                                .graphicsLayer { rotationZ = -45f }
                                                .background(CrimsonAlert)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                        contentDescription = if (micMuted) strings.micMutedLabel else strings.micOnLabel,
                                        tint = if (micMuted) CrimsonAlert else SquadEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (showVoicePanel) FfGoldPrimary else FfGlassDark)
                                    .border(1.2.dp, FfGoldPrimary, CircleShape)
                                    .clickable { showVoicePanel = !showVoicePanel }
                                    .testTag("combat_voice_panel_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = strings.voiceChatTitle,
                                    tint = if (showVoicePanel) ObsidianNight else FfGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Floating Translucent "وضع الميكروفون" / Squad Voice Panel matching 205859
                        if (showVoicePanel) {
                            val otherPlayers = remotePlayers.filter { it.playerUid != localUid }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(268.dp)
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(FfGlassDeep.copy(alpha = 0.94f))
                                    .border(1.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                    .padding(8.dp)
                                    .testTag("combat_voice_panel_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isArabic) "وضع الميكروفون" else strings.voiceChatTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = if (webrtcConnectedPeers > 0) "${strings.webrtcLiveLabel} ($webrtcConnectedPeers)" else strings.webrtcConnectingLabel,
                                            fontSize = 9.sp,
                                            color = if (webrtcConnectedPeers > 0) SquadEmerald else CyberCyan
                                        )
                                    }
                                    IconButton(
                                        onClick = { showVoicePanel = false },
                                        modifier = Modifier.size(48.dp).testTag("close_combat_voice_panel")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = strings.cancel, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }

                                // Quick Mute/All selector row matching 205859
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (micMuted) FfGoldPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                            .border(0.8.dp, if (micMuted) FfGoldPrimary else FfGlassBorder, RoundedCornerShape(3.dp))
                                            .clickable { if (!micMuted) onSetMicEnabled(false) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.MicOff, contentDescription = null, tint = if (micMuted) FfGoldBright else Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (isArabic) "إيقاف" else "Mute",
                                                fontSize = 11.sp,
                                                color = if (micMuted) FfGoldBright else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (!micMuted) SquadEmerald.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                            .border(0.8.dp, if (!micMuted) SquadEmerald else FfGlassBorder, RoundedCornerShape(3.dp))
                                            .clickable { if (micMuted) handleMicToggle() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Mic, contentDescription = null, tint = if (!micMuted) SquadEmerald else Color.White, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = if (isArabic) "الكل" else "All",
                                                fontSize = 11.sp,
                                                color = if (!micMuted) SquadEmerald else Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (otherPlayers.isEmpty()) {
                                    Text(
                                        strings.waitingPlayers,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        items(otherPlayers, key = { it.playerUid }) { rp ->
                                            val isSpk = rp.playerUid in speakingUids
                                            val isInMuted = rp.playerUid in mutedSpeakerUids
                                            val isOutBlocked = rp.playerUid in blockedForListenerUids
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0x990D1119))
                                                    .border(
                                                        0.8.dp,
                                                        if (isSpk) SquadEmerald else FfGlassBorder,
                                                        RoundedCornerShape(3.dp)
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isSpk) {
                                                        Icon(Icons.Default.GraphicEq, contentDescription = strings.speakingLabel, tint = SquadEmerald, modifier = Modifier.size(13.dp))
                                                    }
                                                    Text(
                                                        text = rp.callsign,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSpk) SquadEmerald else Color.White,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onToggleMuteIncomingPlayer(rp.playerUid) },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (isInMuted) CrimsonAlert.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                                            .testTag("combat_voice_mute_in_${rp.playerUid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isInMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = if (isInMuted) strings.unmutePlayerLabel else strings.mutePlayerLabel,
                                                            tint = if (isInMuted) CrimsonAlert else CyberCyan,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onToggleBlockOutgoingPlayer(rp.playerUid) },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (isOutBlocked) FfGoldPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                                            .testTag("combat_voice_block_out_${rp.playerUid}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isOutBlocked) Icons.Default.VoiceOverOff else Icons.Default.RecordVoiceOver,
                                                            contentDescription = if (isOutBlocked) strings.allowMyVoiceLabel else strings.blockMyVoiceLabel,
                                                            tint = if (isOutBlocked) FfGoldBright else SquadEmerald,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (activeSpeakerName != null || voiceNoticeMsg != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (activeSpeakerName != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(FfGlassDeep)
                                            .border(0.8.dp, SquadEmerald, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.GraphicEq, contentDescription = strings.speakingLabel, tint = SquadEmerald, modifier = Modifier.size(13.dp))
                                        Text(activeSpeakerName, fontSize = 10.sp, color = SquadEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (voiceNoticeMsg != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(FfGlassDeep)
                                            .border(0.8.dp, CrimsonAlert, RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(voiceNoticeMsg.orEmpty(), fontSize = 10.sp, color = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3B. TOP-CENTER: Free Fire Blue vs Orange Match Scoreboard Banner + Timer + Boss / Range Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val leftScore = world.kills
                val rightScore = if (config.isOnlineRoom) world.deaths else enemiesLeft
                val targetSubtitle = when {
                    config.isFiringRange -> "${strings.accuracyLabel} ${world.accuracyPercent}%"
                    config.mode == GameModeId.DUNGEON_COOP -> "${strings.hudStage} ${config.dungeonStage ?: 1}/10"
                    config.mode == GameModeId.SEDO_MNO -> "${strings.sedoMnoTargetLabel}: ${world.kills}/${world.sedoMnoTotalTarget}"
                    config.isOnlineRoom -> "${strings.hudAlive}: ${remotePlayers.count { it.alive }}"
                    else -> "${strings.hudWave} ${world.waveNumber}/3"
                }

                // Blue vs Orange Flanking Score Bar (matching screenshots 205746 & 205859)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // Blue segments + Blue score box
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(4) { idx ->
                            val filled = idx < (leftScore.coerceAtMost(4))
                            Box(
                                modifier = Modifier
                                    .size(width = 16.dp, height = 7.dp)
                                    .background(if (filled) FfBlueTeam else Color.White.copy(alpha = 0.16f))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 24.dp)
                                .background(FfBlueTeam)
                                .border(0.6.dp, Color.White.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$leftScore",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Center Timer + Target Box
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(FfGlassDeep)
                            .border(0.8.dp, FfGlassBorder)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatTimer(world.matchElapsedSec.toInt()),
                            color = CrimsonAlert,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = RajdhaniFontFamily
                        )
                        Text(
                            text = targetSubtitle,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    // Orange score box + Orange segments
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 24.dp)
                                .background(FfOrangeTeam)
                                .border(0.6.dp, Color.White.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$rightScore",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        repeat(4) { idx ->
                            val filled = idx < (rightScore.coerceAtMost(4))
                            Box(
                                modifier = Modifier
                                    .size(width = 16.dp, height = 7.dp)
                                    .background(if (filled) FfOrangeTeam else Color.White.copy(alpha = 0.16f))
                            )
                        }
                    }
                }

                // Slim Tactical Compass Strip
                val compassLabels = listOf("W", "285", "NW", "330", "N", "30", "NE", "75", "E")
                val sectorIdx = ((world.playerX / world.worldWidth) * (compassLabels.size - 1)).toInt().coerceIn(0, compassLabels.lastIndex)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x88080A10))
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    compassLabels.forEachIndexed { idx, mark ->
                        Text(
                            mark,
                            fontSize = 9.sp,
                            color = if (idx == sectorIdx) FfGoldBright else Color.White.copy(alpha = 0.45f),
                            fontWeight = if (idx == sectorIdx) FontWeight.ExtraBold else FontWeight.Normal
                        )
                    }
                }

                if (config.mode == GameModeId.BATTLE_ROYALE && abs(world.playerX - world.safeZoneCenterX) > world.safeZoneHalfWidth) {
                    Text(
                        text = strings.hudOutsideZone,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonAlert,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .background(Color(0xBB090C12), RoundedCornerShape(3.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                val boss = world.activeBoss
                if (boss != null && abs(boss.x - world.playerX) < 1100f) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(220.dp)
                            .background(FfGlassDeep, RoundedCornerShape(4.dp))
                            .border(1.dp, CrimsonAlert, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(boss.name, fontSize = 10.sp, color = FfGoldBright, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { (boss.hp.toFloat() / boss.maxHp.toFloat()).coerceIn(0f, 1f) },
                            color = CrimsonAlert,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
                    }
                }

                if (config.isFiringRange) {
                    FfGlassPanel(
                        borderColor = CyberCyan.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(4.dp),
                        onClick = { resetRangeQueued = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("reset_range_targets_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = CyberCyan)
                            Text(strings.resetTargets, color = CyberCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3C. TOP-RIGHT: Coins + Armor + Settings Gear (`combat_pause_button`) + Top-Right Weapon Card (`weapon_slot_active`)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(FfGlassDark)
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = strings.hudArmor, tint = CyberCyan, modifier = Modifier.size(14.dp))
                        Text("${world.armor}", fontSize = 11.sp, color = CyberCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(2.dp))
                        Image(bitmap = atlas.uiCoin.bitmap, contentDescription = strings.coinsLabel, modifier = Modifier.size(15.dp))
                        Text("${world.coinsCollected}", fontSize = 12.sp, color = FfGoldBright, fontWeight = FontWeight.ExtraBold)
                    }

                    // Translucent Gear / Pause Button matching 205746 & 205859
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(FfGlassDark)
                            .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { isPaused = true }
                            .testTag("combat_pause_button")
                    ) {
                        val gearSprite = atlas.hudSettings
                        if (gearSprite != null) {
                            Image(
                                bitmap = gearSprite.bitmap,
                                contentDescription = strings.pauseTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.pauseTitle,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Free Fire Top-Right Translucent Weapon Card (matching 205746 & 205859)
                run {
                    val w = world.activeWeapon
                    val wpnSpec = atlas.weaponSprite(w.id)
                    val ammoSpec = atlas.ammoSprite(w.ammoBoxKey)
                    val mag = world.magAmmo[w.id] ?: 0
                    val res = world.reserveAmmo[w.id] ?: 0
                    val lowAmmo = !w.isMelee && mag == 0 && res == 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .widthIn(min = 170.dp, max = 228.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(FfGlassDark)
                            .border(1.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                            .clickable { switchQueued = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("weapon_slot_active")
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (w.isMelee) {
                                Text(
                                    text = "∞",
                                    fontSize = 19.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            } else {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "$mag",
                                        fontSize = 19.sp,
                                        color = if (lowAmmo) CrimsonAlert else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = RajdhaniFontFamily
                                    )
                                    Text(
                                        text = "/$res",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (world.reloadTimer > 0f) strings.hudReloading else w.displayName(settings.language),
                                fontSize = 10.sp,
                                color = if (world.reloadTimer > 0f) FfGoldBright else w.accentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val reloadBar = if (world.reloadTimer > 0f && world.reloadTotalSec > 0f) {
                                1f - (world.reloadTimer / world.reloadTotalSec).coerceIn(0f, 1f)
                            } else 1f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(Color.White.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(reloadBar)
                                        .fillMaxHeight()
                                        .background(if (world.reloadTimer > 0f) FfGoldPrimary else Color.White.copy(alpha = 0.85f))
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(width = 66.dp, height = 34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (wpnSpec != null) {
                                    Image(
                                        bitmap = wpnSpec.bitmap,
                                        contentDescription = w.displayName(settings.language),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = if (w.sourceFacesLeft) -1f else 1f
                                            }
                                    )
                                }
                            }
                            if (ammoSpec != null && !w.isMelee) {
                                Image(
                                    bitmap = ammoSpec.bitmap,
                                    contentDescription = w.ammoType,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. BOTTOM-CENTER: Free Fire Slim Horizontal HP + 4-Segment Boost + Jetpack Fuel Bar
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 8.dp)
        ) {
            // 4-Segment Energy/Boost + Jet Fuel Slim Strip
            Row(
                modifier = Modifier.width(196.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { seg ->
                    val segMin = seg * 25f
                    val segFill = ((world.boostEnergy - segMin) / 25f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(Color(0x99141821))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(segFill)
                                .fillMaxHeight()
                                .background(if (world.boostEnergy >= 60f) FfGoldPrimary else CyberCyan)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Default.FlightTakeoff, contentDescription = strings.jetFuelLabel, tint = CyberCyan, modifier = Modifier.size(11.dp))
                val fuelRatio = (world.jetFuel / world.maxJetFuel).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .background(Color(0x99141821))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fuelRatio)
                            .fillMaxHeight()
                            .background(if (world.isFlying) FfGoldPrimary else CyberCyan)
                    )
                }
            }

            // Free Fire White/Emerald HP Bar ("HP 100/100" + crisp bar)
            val hpRatio = (world.hp.toFloat() / world.maxHp.toFloat()).coerceIn(0f, 1f)
            val trailRatio = (world.visualHpTrail / world.maxHp.toFloat()).coerceIn(0f, 1f)
            val hpColor = when {
                hpRatio > 0.6f -> Color.White
                hpRatio > 0.3f -> FfGoldPrimary
                else -> CrimsonAlert
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x99080A10))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "HP ${world.hp}/${world.maxHp}",
                    fontSize = 10.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .width(134.dp)
                        .height(7.dp)
                        .background(Color(0xFF1A202C))
                        .border(0.6.dp, Color.White.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(trailRatio)
                            .fillMaxHeight()
                            .background(CrimsonAlert.copy(alpha = 0.72f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hpRatio)
                            .fillMaxHeight()
                            .background(hpColor)
                    )
                }
            }
        }

        // 5. Bottom Dual Ergonomic Shooter HUD (PUBG / Free Fire curved thumb arc — viewport-fitted with zero overlap)
        val swapSides = settings.controlHandedness == ControlHandedness.LEFT_HANDED
        val presetScale = when (settings.controlLayoutPreset) {
            HudLayoutPreset.COMPACT -> 0.90f
            HudLayoutPreset.CLAW -> 1.0f
            HudLayoutPreset.DEFAULT -> 1.0f
        }
        val edgePad = when (settings.controlLayoutPreset) {
            HudLayoutPreset.COMPACT -> 8.dp
            HudLayoutPreset.CLAW -> 14.dp
            HudLayoutPreset.DEFAULT -> 12.dp
        }
        val bottomPad = when (settings.controlLayoutPreset) {
            HudLayoutPreset.CLAW -> 10.dp
            HudLayoutPreset.COMPACT -> 4.dp
            HudLayoutPreset.DEFAULT -> 8.dp
        }

        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = edgePad, vertical = bottomPad)
                .alpha(settings.controlOpacity.coerceIn(0.35f, 1f))
        ) {
            // Automatically cap cluster scaling on narrower viewports so neither cluster collides with the 196dp HP bar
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
            fun mirrorX(fromOuter: Dp, itemSize: Dp, clusterWidth: Dp, outerIsLeft: Boolean): Dp {
                return if (outerIsLeft) fromOuter else (clusterWidth - fromOuter - itemSize)
            }
            fun hudMod(
                scope: BoxScope,
                id: HudControlId,
                baseX: Dp,
                baseY: Dp,
                alignment: Alignment = Alignment.BottomStart
            ): Modifier {
                val ov = settings.hudOverrides[id] ?: HudButtonOverride()
                return with(scope) {
                    Modifier
                        .align(alignment)
                        .offset(x = baseX + ov.offsetX.dp, y = baseY + ov.offsetY.dp)
                        .graphicsLayer {
                            scaleX = ov.scale
                            scaleY = ov.scale
                            alpha = ov.alpha
                        }
                }
            }

            val moveOuterIsLeft = !swapSides
            val moveWidth = scaled(216f).coerceAtLeast((joySizeDp + btnSizeDp * 2 + 12).dp)
            val moveHeight = scaled(180f).coerceAtLeast((joySizeDp + btnSizeDp + 20).dp)

            val combatOuterIsLeft = swapSides
            val combatWidth = scaled(240f).coerceAtLeast((aimSizeDp + fireSizeDp + btnSizeDp + 20).dp)
            val combatHeight = scaled(190f).coerceAtLeast((aimSizeDp + jetSizeDp + btnSizeDp + 16).dp)

            // LEFT (or Right when Left-Handed): Ergonomic Movement Joystick + Sprint Lock + Staggered Prone/Crouch + Heals
            Box(
                modifier = Modifier
                    .align(if (moveOuterIsLeft) Alignment.BottomStart else Alignment.BottomEnd)
                    .size(width = moveWidth, height = moveHeight)
            ) {
                val joyX = mirrorX(0.dp, joySizeDp.dp, moveWidth, moveOuterIsLeft)
                val sprintSize = btnSizeDp.dp
                val sprintX = mirrorX(((joySizeDp - btnSizeDp) / 2f).dp, sprintSize, moveWidth, moveOuterIsLeft)
                val moveOv = settings.hudOverrides[HudControlId.MOVE_JOYSTICK] ?: HudButtonOverride()

                // Virtual Movement Joystick anchored directly in thumb corner
                VirtualJoystickPad(
                    label = strings.moveLabel,
                    accent = Color.White,
                    sizeDp = joySizeDp,
                    baseSprite = atlas.hudJoyBase,
                    knobSprite = atlas.hudJoyKnob,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = joyX + moveOv.offsetX.dp, y = moveOv.offsetY.dp)
                        .graphicsLayer {
                            scaleX = moveOv.scale
                            scaleY = moveOv.scale
                            alpha = moveOv.alpha
                        }
                        .testTag("move_joystick"),
                    onVector = { dx, dy, _ ->
                        joyMoveX = dx
                        if (dy < -0.58f) {
                            jumpQueued = true
                            joyFlyUpHeld = true
                        } else {
                            joyFlyUpHeld = false
                        }
                    },
                    onRelease = {
                        joyMoveX = 0f
                        joyFlyUpHeld = false
                    }
                )

                // Sprint Chevrons directly between Joystick & Sprint Lock
                val chevrons = atlas.hudSprintChevrons
                if (chevrons != null) {
                    val chevronSize = scaled(22f)
                    val chevronX = mirrorX(((joySizeDp - 22f * ctrlScale) / 2f).dp, chevronSize, moveWidth, moveOuterIsLeft)
                    Image(
                        bitmap = chevrons.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alpha = if (sprintHeld) 1f else 0.72f,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = chevronX + moveOv.offsetX.dp, y = -(joySizeDp - 2).dp + moveOv.offsetY.dp)
                            .size(chevronSize)
                    )
                }

                // Sprint Toggle directly centered above Joystick
                Box(modifier = hudMod(this, HudControlId.SPRINT, sprintX, -(joySizeDp + 16).dp)) {
                    ActionCircleBtn(
                        label = strings.sprintLabel,
                        accent = if (sprintHeld) FfGoldPrimary else Color.White,
                        icon = Icons.Default.DirectionsRun,
                        sprite = atlas.hudSprint,
                        sizeDp = btnSizeDp,
                        active = sprintHeld,
                        modifier = Modifier.testTag("sprint_button")
                    ) { sprintHeld = !sprintHeld }
                }

                // Staggered Prone & Crouch Arc to the upper-inner side of Joystick
                val proneX = mirrorX(scaled(114f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                val crouchX = mirrorX(scaled(168f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                Box(modifier = hudMod(this, HudControlId.PRONE, proneX, -scaled(84f))) {
                    TacticalChipBtn(
                        label = strings.proneLabel,
                        active = stanceMode == StanceMode.PRONE,
                        sprite = atlas.hudProne,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("prone_button")
                    ) {
                        stanceMode = if (stanceMode == StanceMode.PRONE) StanceMode.STAND else StanceMode.PRONE
                    }
                }
                Box(modifier = hudMod(this, HudControlId.CROUCH, crouchX, -scaled(58f))) {
                    TacticalChipBtn(
                        label = strings.crouchLabel,
                        active = stanceMode == StanceMode.CROUCH,
                        sprite = atlas.hudCrouch,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("crouch_button")
                    ) {
                        stanceMode = if (stanceMode == StanceMode.CROUCH) StanceMode.STAND else StanceMode.CROUCH
                    }
                }

                // Quick Heal & Boost pair tucked along lower-inner edge clear of HP bar
                val medX = mirrorX(scaled(114f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                val drinkX = mirrorX(scaled(168f), btnSizeDp.dp, moveWidth, moveOuterIsLeft)
                Box(modifier = hudMod(this, HudControlId.MEDKIT, medX, 0.dp)) {
                    ActionCircleBtn(
                        label = "${world.medkits}",
                        accent = Color.White,
                        icon = Icons.Default.LocalHospital,
                        sprite = atlas.hudMedkit,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("medkit_button")
                    ) { healQueued = true }
                }
                Box(modifier = hudMod(this, HudControlId.DRINK, drinkX, 0.dp)) {
                    ActionCircleBtn(
                        label = "${world.energyDrinks}",
                        accent = CyberCyan,
                        icon = Icons.Default.LocalDrink,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("drink_button")
                    ) { drinkQueued = true }
                }
            }

            // CENTER INTERACT / LOOT BUTTON ABOVE HP BAR
            val interactHint = world.findNearestInteractableHint(isArabic)
            val interactLabelText = interactHint ?: strings.interactLabel
            Box(
                modifier = hudMod(
                    scope = this,
                    id = HudControlId.INTERACT,
                    baseX = 0.dp,
                    baseY = -scaled(56f),
                    alignment = Alignment.BottomCenter
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (interactHint != null) FfGoldPrimary.copy(alpha = 0.90f)
                            else FfGlassDark
                        )
                        .border(
                            width = if (interactHint != null) 1.6.dp else 1.dp,
                            color = if (interactHint != null) Color.White else FfGlassBorder,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable { interactQueued = true }
                        .padding(horizontal = 14.dp)
                        .testTag("interact_button")
                ) {
                    Icon(
                        Icons.Default.PanToolAlt,
                        contentDescription = strings.interactLabel,
                        tint = if (interactHint != null) ObsidianNight else FfGoldBright,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = interactLabelText,
                        color = if (interactHint != null) ObsidianNight else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // RIGHT (or Left when Left-Handed): Curved Combat Arc (Aim, Fire, ADS Scope, Jetpack, Reload, Switch, Melee, Roll, Grenade)
            Box(
                modifier = Modifier
                    .align(if (combatOuterIsLeft) Alignment.BottomStart else Alignment.BottomEnd)
                    .size(width = combatWidth, height = combatHeight)
            ) {
                val isClaw = settings.controlLayoutPreset == HudLayoutPreset.CLAW

                // 1. 360° Aim Pad (multi-touch zero-slop)
                val aimX = mirrorX(0.dp, aimSizeDp.dp, combatWidth, combatOuterIsLeft)
                val aimOv = settings.hudOverrides[HudControlId.AIM_JOYSTICK] ?: HudButtonOverride()
                VirtualJoystickPad(
                    label = strings.aimLabel,
                    accent = FfGoldPrimary,
                    sizeDp = aimSizeDp,
                    baseSprite = atlas.hudAim,
                    knobSprite = atlas.hudJoyKnob,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = aimX + aimOv.offsetX.dp, y = aimOv.offsetY.dp)
                        .graphicsLayer {
                            scaleX = aimOv.scale
                            scaleY = aimOv.scale
                            alpha = aimOv.alpha
                        }
                        .testTag("aim_joystick"),
                    onVector = { dx, dy, mag ->
                        if (mag > 0.14f) {
                            var rawAngle = atan2(dy, dx)
                            if (settings.aimAssist) {
                                val sy = world.shoulderAnchorY()
                                var bestTargetAngle: Float? = null
                                var bestDelta = 0.28f
                                for (en in world.enemies) {
                                    if (!en.alive) continue
                                    val ex = en.x - world.playerX
                                    val ey = (en.y - 78f) - sy
                                    val dist = kotlin.math.hypot(ex, ey)
                                    if (dist < 950f) {
                                        val ea = atan2(ey, ex)
                                        var diff = ea - rawAngle
                                        while (diff > Math.PI.toFloat()) diff -= (2f * Math.PI.toFloat())
                                        while (diff < -Math.PI.toFloat()) diff += (2f * Math.PI.toFloat())
                                        if (abs(diff) < bestDelta) {
                                            bestDelta = abs(diff)
                                            bestTargetAngle = rawAngle + diff * 0.42f
                                        }
                                    }
                                }
                                if (bestTargetAngle != null) {
                                    rawAngle = bestTargetAngle
                                }
                            }
                            aimAngle = rawAngle
                        }
                        stickFiring = mag >= 0.58f
                    },
                    onRelease = { stickFiring = false }
                )

                // 2. Large Dedicated Hold-to-Fire Trigger (0ms multi-touch response)
                val fireX = mirrorX(if (isClaw) scaled(102f) else scaled(104f), fireSizeDp.dp, combatWidth, combatOuterIsLeft)
                val fireY = if (isClaw) -scaled(104f) else -scaled(8f)
                val fireScaleAnim by animateFloatAsState(if (buttonFiring) 0.93f else 1f, label = "fire_btn_scale")
                Box(
                    modifier = hudMod(this, HudControlId.FIRE, fireX, fireY)
                        .size(fireSizeDp.dp)
                        .graphicsLayer { scaleX = fireScaleAnim; scaleY = fireScaleAnim }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (buttonFiring) {
                                    listOf(CrimsonAlert.copy(alpha = 0.65f), Color(0xCC240B10))
                                } else {
                                    listOf(Color(0x99262C38), Color(0xBB0A0D14))
                                }
                            )
                        )
                        .border(2.2.dp, if (buttonFiring) Color.White else FfGoldPrimary, CircleShape)
                        .padding(3.dp)
                        .border(1.dp, if (buttonFiring) FfGoldBright else CrimsonAlert.copy(alpha = 0.78f), CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                down.consume()
                                buttonFiring = true
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id }
                                    if (ch == null || !ch.pressed) break
                                    ch.consume()
                                }
                                buttonFiring = false
                            }
                        }
                        .testTag("dedicated_fire_button"),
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

                // 3. Jetpack / Jump Thruster Button directly above Aim Pad (0ms multi-touch response)
                val jetX = mirrorX(scaled(8f), jetSizeDp.dp, combatWidth, combatOuterIsLeft)
                val jetY = -scaled(102f)
                val jetScaleAnim by animateFloatAsState(if (jetButtonHeld) 0.93f else 1f, label = "jet_btn_scale")
                Box(
                    modifier = hudMod(this, HudControlId.JET_JUMP, jetX, jetY)
                        .size(jetSizeDp.dp)
                        .graphicsLayer { scaleX = jetScaleAnim; scaleY = jetScaleAnim }
                        .clip(CircleShape)
                        .background(if (jetButtonHeld) CyberCyan.copy(alpha = 0.42f) else FfGlassDark)
                        .border(1.8.dp, if (jetButtonHeld) Color.White else CyberCyan.copy(alpha = 0.85f), CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                down.consume()
                                jetButtonHeld = true
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id }
                                    if (ch == null || !ch.pressed) break
                                    ch.consume()
                                }
                                jetButtonHeld = false
                            }
                        }
                        .testTag("jetpack_fly_button"),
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
                        Icon(
                            Icons.Default.FlightTakeoff,
                            contentDescription = strings.flyLabel,
                            tint = if (jetButtonHeld) ObsidianNight else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 4. ADS / Scope 6x Toggle Button
                val adsX = mirrorX(if (isClaw) scaled(174f) else scaled(68f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val adsY = if (isClaw) -scaled(112f) else -scaled(138f)
                Box(modifier = hudMod(this, HudControlId.ADS_SCOPE, adsX, adsY)) {
                    ActionCircleBtn(
                        label = strings.adsLabel,
                        accent = if (adsActive) FfGoldBright else CyberCyan,
                        icon = Icons.Default.CenterFocusStrong,
                        sprite = atlas.hudScope6x,
                        subTag = strings.adsLabel,
                        sizeDp = btnSizeDp,
                        active = adsActive,
                        modifier = Modifier.testTag("aim_mode_button")
                    ) { adsActive = !adsActive }
                }

                // 5. Reload Button
                val reloadX = mirrorX(if (isClaw) scaled(106f) else scaled(72f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val reloadY = if (isClaw) -scaled(24f) else -scaled(84f)
                Box(modifier = hudMod(this, HudControlId.RELOAD, reloadX, reloadY)) {
                    ActionCircleBtn(
                        label = strings.reloadLabel,
                        accent = FfGoldPrimary,
                        icon = Icons.Default.Refresh,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("reload_button")
                    ) { reloadQueued = true }
                }

                // 6. Switch Weapon Button
                val switchX = mirrorX(if (isClaw) scaled(224f) else scaled(126f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val switchY = if (isClaw) -scaled(64f) else -scaled(138f)
                Box(modifier = hudMod(this, HudControlId.SWITCH_WEAPON, switchX, switchY)) {
                    ActionCircleBtn(
                        label = strings.switchWeaponLabel,
                        accent = FfGoldBright,
                        icon = Icons.Default.SwapHoriz,
                        subTag = strings.switchWeaponLabel,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("switch_weapon_button")
                    ) { switchQueued = true }
                }

                // 7. Melee Strike
                val meleeX = mirrorX(if (isClaw) scaled(174f) else scaled(128f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val meleeY = if (isClaw) -scaled(56f) else -scaled(78f)
                Box(modifier = hudMod(this, HudControlId.MELEE, meleeX, meleeY)) {
                    ActionCircleBtn(
                        label = strings.meleeLabel,
                        accent = SquadEmerald,
                        icon = Icons.Default.Bolt,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("melee_button")
                    ) { meleeQueued = true }
                }

                // 8. Tactical Roll / Dodge
                val rollX = mirrorX(if (isClaw) scaled(216f) else scaled(184f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val rollY = if (isClaw) -scaled(2f) else -scaled(58f)
                Box(modifier = hudMod(this, HudControlId.ROLL, rollX, rollY)) {
                    ActionCircleBtn(
                        label = strings.rollLabel,
                        accent = Color.White,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("roll_button")
                    ) { dodgeQueued = true }
                }

                // 9. Frag Grenade
                val grenadeX = mirrorX(if (isClaw) scaled(164f) else scaled(184f), btnSizeDp.dp, combatWidth, combatOuterIsLeft)
                val grenadeY = -scaled(2f)
                Box(modifier = hudMod(this, HudControlId.GRENADE, grenadeX, grenadeY)) {
                    ActionCircleBtn(
                        label = "${world.grenades}",
                        accent = CrimsonAlert,
                        sprite = atlas.hudGrenade,
                        subTag = strings.fragLabel,
                        sizeDp = btnSizeDp,
                        modifier = Modifier.testTag("grenade_button")
                    ) { grenadeQueued = true }
                }
            }
        }

        // 5b. Respawn Countdown Overlay (Online TDM / Co-op)
        if (world.respawnTimer > 0f && !world.matchFinished) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(FfGlassDeep, RoundedCornerShape(4.dp))
                    .border(1.5.dp, CrimsonAlert, RoundedCornerShape(4.dp))
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                val secs = String.format(java.util.Locale.US, "%.1f", world.respawnTimer)
                val respawnMsg = if (isArabic) "إعادة الانتشار خلال $secs ث" else "RESPAWNING IN ${secs}s"
                Text(respawnMsg, style = MaterialTheme.typography.titleMedium, color = FfGoldBright, fontWeight = FontWeight.Bold)
            }
        }

        // 6. Free Fire Horizontal Diagonal-Streak Pause Overlay + Customize HUD trigger
        if (isPaused && !showHudCustomizerInMatch) {
            FfModalOverlayStrip(
                title = strings.pauseTitle,
                message = if (isArabic) "هل ترغب في مواصلة القتال أم المغادرة إلى الردهة؟" else "Resume combat or return to the SENO lobby?",
                confirmText = strings.resumeGame,
                cancelText = strings.exitMatch,
                confirmTestTag = "resume_match_button",
                cancelTestTag = "abort_match_button",
                onConfirm = { isPaused = false },
                onCancel = onExitToLobby,
                extraContent = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x99121622))
                            .border(1.dp, FfGoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .clickable { showHudCustomizerInMatch = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("pause_customize_hud_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Gamepad, contentDescription = null, tint = FfGoldBright, modifier = Modifier.size(20.dp))
                        Text(
                            text = strings.customizeHudBtn,
                            color = FfGoldBright,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            )
        }

        if (showHudCustomizerInMatch) {
            HudCustomizerOverlay(
                settings = settings,
                atlas = atlas,
                strings = strings,
                onSaveOverrides = { map ->
                    onSaveHudOverrides(map)
                },
                onResetOverrides = onResetHudOverrides,
                onClose = { showHudCustomizerInMatch = false }
            )
        }

        // 7. Free Fire Blue vs Orange Match Results Scoreboard (matching screenshot 210030)
        val summary = world.matchSummary
        if (world.matchFinished && summary != null) {
            val isVictory = summary.outcome == "VICTORY"
            val modeLabel = if (isArabic) config.mode.ar else config.mode.en
            val mapLabel = mapEnv.displayName(settings.language)
            val nextStage = summary.dungeonStage?.let { if (isVictory && it < 10) it + 1 else null }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xE806080E), Color(0xF50B0E17), Color(0xF806080E))
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header: Mode + Victory/Defeat Headline
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(modeLabel, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text(mapLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isVictory) strings.victoryTitle else strings.defeatTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isVictory) FfGoldBright else CrimsonAlert,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(3.dp)
                                    .background(if (isVictory) FfGoldPrimary else CrimsonAlert)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("+${summary.coinsEarned} ${strings.coinsLabel}", color = FfGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text("•", color = Color.White.copy(alpha = 0.4f))
                            Text("+${summary.xpEarned} ${strings.xpLabel}", color = SquadEmerald, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }

                    // Blue vs Orange VS Split Banner (exact 210030 visual)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(Brush.horizontalGradient(listOf(FfBlueTeam.copy(alpha = 0.35f), FfBlueTeam)))
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "فريق SENO" else "SENO SQUAD",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "${summary.kills}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 38.dp)
                                .background(ObsidianNight)
                                .border(1.dp, FfGoldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("VS", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, fontFamily = RajdhaniFontFamily)
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(Brush.horizontalGradient(listOf(FfOrangeTeam, FfOrangeTeam.copy(alpha = 0.35f))))
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${world.deaths}",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.hostilesLabel,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Main Content: Live Character Result Pose + Combat Telemetry Table
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(176.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            FfStagePedestal(
                                glowColor = if (isVictory) FfGoldPrimary else CrimsonAlert,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(74.dp)
                            )
                            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                @Suppress("UNUSED_EXPRESSION")
                                frameTick
                                val previewScale = (size.height / 235f).coerceIn(0.5f, 1.8f)
                                val pGroundY = size.height / previewScale * 0.88f
                                val pX = size.width / previewScale * 0.48f
                                val resultState = if (isVictory) PlayerAnimState.VICTORY else PlayerAnimState.DEFEAT
                                withTransform({
                                    scale(previewScale, previewScale, pivot = Offset.Zero)
                                }) {
                                    drawPlayableCharacter(
                                        atlas = atlas,
                                        characterId = config.characterId,
                                        animState = resultState,
                                        animTimer = world.animTimer,
                                        feetX = pX,
                                        feetY = pGroundY,
                                        vx = 0f,
                                        vy = 0f,
                                        facingRight = true,
                                        onGround = true,
                                        groundY = pGroundY,
                                        dodgeTimer = 0f,
                                        isFlying = false,
                                        outfitId = config.outfitId,
                                        deathProgress = if (isVictory) 0f else 1f
                                    )
                                    if (isVictory) {
                                        drawHeldTacticalWeapon(
                                            weapon = world.activeWeapon,
                                            weaponSkinId = config.weaponSkinId,
                                            shoulderX = pX,
                                            shoulderY = pGroundY - 99f,
                                            aimAngle = -0.05f,
                                            recoilOffset = 0f,
                                            muzzleFlashActive = false,
                                            atlas = atlas,
                                            characterId = config.characterId,
                                            isCombatAiming = false
                                        )
                                    }
                                }
                            }
                        }

                        // Scoreboard Table Rows matching screenshot 210030
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(FfGlassDark)
                                .border(0.8.dp, FfGlassBorder, RoundedCornerShape(4.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(config.characterId.name, color = FfGoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                Text("${strings.killsLabel}: ${summary.kills}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("${strings.dmgShort}: ${summary.damageDealt}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("${strings.accuracyLabel}: ${world.accuracyPercent}%", color = CyberCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            // Highlighted Local Player Performance Row (exact 210030 golden-highlighted strip)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(FfBlueTeam.copy(alpha = 0.25f), FfGoldPrimary.copy(alpha = 0.22f))
                                        )
                                    )
                                    .border(1.dp, FfGoldPrimary, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isArabic) "تقييم الأداء القتالي" else "COMBAT RATING",
                                    color = FfGoldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${summary.kills} / ${world.deaths} / ${world.accuracyPercent}%",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            // Teammates or summary breakdown
                            if (config.isOnlineRoom && remotePlayers.isNotEmpty()) {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    items(remotePlayers.take(4), key = { it.playerUid }) { rp ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.White.copy(alpha = 0.04f))
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rp.callsign, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text("${rp.kills} / ${rp.deaths}", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FfResultStatTile(strings.killsLabel, "${summary.kills}", FfGoldBright, Modifier.weight(1f))
                                    FfResultStatTile(strings.dmgShort, "${summary.damageDealt}", CyberCyan, Modifier.weight(1f))
                                    FfResultStatTile(strings.coinsLabel, "+${summary.coinsEarned}", SquadEmerald, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Bottom-Right Action Buttons (exact 210030: Steel Gray Lobby + Play Again + Amber Gold Primary Action)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (nextStage != null && onNextStage != null) {
                            FfGoldActionButton(
                                text = strings.nextStage,
                                onClick = { onNextStage(nextStage) },
                                modifier = Modifier.widthIn(min = 148.dp).testTag("next_stage_button")
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        if (onPlayAgain != null) {
                            FfGoldActionButton(
                                text = strings.playAgain,
                                onClick = onPlayAgain,
                                modifier = Modifier.widthIn(min = 142.dp).testTag("post_match_play_again_btn")
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        FfSteelSecondaryButton(
                            text = strings.returnLobby,
                            onClick = onExitToLobby,
                            modifier = Modifier.widthIn(min = 136.dp).testTag("return_lobby_button")
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun FfResultStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.6.dp, FfGlassBorder, RoundedCornerShape(3.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, fontFamily = RajdhaniFontFamily)
        Text(label, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
    }
}

private fun formatTimer(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "%02d:%02d".format(m, s)
}
