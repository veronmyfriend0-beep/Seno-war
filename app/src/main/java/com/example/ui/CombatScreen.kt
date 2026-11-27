package com.example.ui

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ControlHandedness
import com.example.data.GameSettings
import com.example.engine.CombatWorld
import com.example.engine.EnemyKind
import com.example.engine.LootType
import com.example.engine.MatchSummary
import com.example.engine.PlayerAnimState
import com.example.engine.PlayerInputState
import com.example.engine.SenoAudioEngine
import com.example.engine.SpriteAtlas
import com.example.engine.drawDestructibleProp
import com.example.engine.drawHeldTacticalWeapon
import com.example.engine.drawPlayableCharacter
import com.example.engine.drawSpriteFrameFeetAnchored
import com.example.engine.drawTacticalEnemy
import com.example.engine.drawTacticalReticle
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
import com.example.ui.theme.ObsidianNight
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
    onSyncPlayer: (Double, Double, Double, Double, Double, String, Boolean, Long, Long, String, Long, Long, Boolean) -> Unit,
    onBroadcastShot: (Double, Double, Double, Double, String) -> Unit,
    onBroadcastHit: (String, Int, String) -> Unit,
    onBroadcastEliminate: (String) -> Unit = {},
    onOnlineMatchVictory: (String) -> Unit = {},
    onMatchComplete: (MatchSummary) -> Unit,
    onNextStage: ((Int) -> Unit)?,
    onExitToLobby: () -> Unit
) {
    val strings = SenoStrings.forLang(settings.language)
    val mapEnv = remember(config.mapId) { GameCatalog.mapById(config.mapId) }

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
            bloodVfxIntensity = settings.bloodVfxIntensity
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
                (config.mode == GameModeId.DUNGEON_COOP && roomWinnerId.isNotBlank())
            world.finishMatch(if (won) "VICTORY" else "DEFEAT")
        }
    }

    var isPaused by remember { mutableStateOf(false) }
    var frameTick by remember { mutableIntStateOf(0) }
    var summaryReported by remember { mutableStateOf(false) }

    // Input states (explicit & command-driven)
    var joyMoveX by remember { mutableFloatStateOf(0f) }
    var btnLeftHeld by remember { mutableStateOf(false) }
    var btnRightHeld by remember { mutableStateOf(false) }
    var keyLeftHeld by remember { mutableStateOf(false) }
    var keyRightHeld by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    var stanceMode by remember { mutableStateOf(StanceMode.STAND) }
    var sprintHeld by remember { mutableStateOf(false) }
    var aimAngle by remember { mutableFloatStateOf(0f) }
    var stickFiring by remember { mutableStateOf(false) }
    var buttonFiring by remember { mutableStateOf(false) }
    var dodgeQueued by remember { mutableStateOf(false) }
    var reloadQueued by remember { mutableStateOf(false) }
    var meleeQueued by remember { mutableStateOf(false) }
    var grenadeQueued by remember { mutableStateOf(false) }
    var healQueued by remember { mutableStateOf(false) }
    var switchQueued by remember { mutableStateOf(false) }
    var slotQueued by remember { mutableStateOf<Int?>(null) }
    var resetRangeQueued by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler {
        if (!world.matchFinished) {
            isPaused = !isPaused
        } else {
            onExitToLobby()
        }
    }

    // 60 FPS Simulation Loop + Online Position Sync
    LaunchedEffect(world, isPaused) {
        var lastNs = 0L
        var syncAccum = 0f
        while (true) {
            withFrameNanos { nowNs ->
                if (lastNs == 0L) lastNs = nowNs
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                if (!isPaused && !world.matchFinished) {
                    val combinedMoveX = when {
                        btnLeftHeld || keyLeftHeld -> -1f
                        btnRightHeld || keyRightHeld -> 1f
                        else -> (joyMoveX * settings.joystickSensitivity).coerceIn(-1f, 1f)
                    }
                    val input = PlayerInputState(
                        moveX = combinedMoveX,
                        jumpPressed = jumpQueued,
                        crouchToggled = stanceMode == StanceMode.CROUCH,
                        crawlToggled = stanceMode == StanceMode.PRONE,
                        sprintHeld = sprintHeld,
                        aimAngle = aimAngle,
                        firing = stickFiring || buttonFiring,
                        dodgeTrigger = dodgeQueued,
                        reloadTrigger = reloadQueued,
                        meleeTrigger = meleeQueued,
                        grenadeTrigger = grenadeQueued,
                        healTrigger = healQueued,
                        switchWeaponTrigger = switchQueued,
                        selectWeaponSlot = slotQueued,
                        resetRangeTrigger = resetRangeQueued
                    )
                    jumpQueued = false
                    dodgeQueued = false
                    reloadQueued = false
                    meleeQueued = false
                    grenadeQueued = false
                    healQueued = false
                    switchQueued = false
                    slotQueued = null
                    resetRangeQueued = false

                    world.step(dt, input)

                    if (config.isOnlineRoom) {
                        syncAccum += dt
                        if (syncAccum >= 0.14f) {
                            syncAccum = 0f
                            onSyncPlayer(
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
                }
                if (world.matchFinished && !summaryReported) {
                    summaryReported = true
                    if (config.isOnlineRoom) {
                        onSyncPlayer(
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

    val outfitColorFilter = remember(config.outfitId) {
        when (config.outfitId) {
            "sedo_stealth_black" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.35f) })
            "sedo_arctic_wolf", "mno_cyber_valkyrie" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.85f, 0f, 0f, 0f, 0f,
                        0f, 1.05f, 0.1f, 0f, 10f,
                        0f, 0.1f, 1.2f, 0f, 25f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            "sedo_crimson_guard", "mno_royal_ivory" -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1.15f, 0.05f, 0f, 0f, 18f,
                        0f, 0.95f, 0f, 0f, 4f,
                        0f, 0f, 0.85f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            else -> null
        }
    }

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
                    KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_DPAD_UP -> { if (pressed) jumpQueued = true; true }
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
        val worldScale = (canvasHeightPx / world.worldHeight).coerceAtLeast(0.6f)

        // 1. 60 FPS Tactical 2D Canvas Renderer
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(worldScale) {
                    detectTapGestures { offset ->
                        val worldClickX = offset.x / worldScale + world.camX
                        val worldClickY = offset.y / worldScale + world.camY
                        aimAngle = atan2(worldClickY - world.shoulderAnchorY(), worldClickX - world.playerX)
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val scale = (size.height / world.worldHeight).coerceAtLeast(0.6f)
            val visWorldW = size.width / scale

            val targetCamX = (world.playerX - visWorldW * 0.42f + cos(world.aimAngle) * 115f)
                .coerceIn(0f, max(0f, world.worldWidth - visWorldW))
            world.camX += (targetCamX - world.camX) * 0.14f

            val shakeX = if (world.screenShake > 0.2f) sin(world.animTimer * 68f) * world.screenShake else 0f
            val shakeY = if (world.screenShake > 0.2f) cos(world.animTimer * 57f) * world.screenShake else 0f

            // Sky Backdrop
            drawRect(brush = Brush.verticalGradient(listOf(mapEnv.skyTop, mapEnv.skyBottom)), size = size)
            if (mapEnv.useDesertBgImage) {
                val bgImg = atlas.bg.bitmap
                val parallaxOffset = -(world.camX * 0.18f) % size.width
                drawImage(
                    image = bgImg,
                    dstOffset = IntOffset(parallaxOffset.toInt(), 0),
                    dstSize = IntSize(size.width.toInt(), (size.height * 0.85f).toInt()),
                    alpha = 0.72f
                )
                drawImage(
                    image = bgImg,
                    dstOffset = IntOffset((parallaxOffset + size.width).toInt(), 0),
                    dstSize = IntSize(size.width.toInt(), (size.height * 0.85f).toInt()),
                    alpha = 0.72f
                )
            }

            withTransform({
                scale(scale, scale, pivot = Offset.Zero)
                translate(left = -world.camX + shakeX, top = shakeY)
            }) {
                // Ground Floor
                drawRect(
                    color = mapEnv.groundColor,
                    topLeft = Offset(0f, world.groundY),
                    size = Size(world.worldWidth, world.worldHeight - world.groundY + 120f)
                )
                drawRect(
                    color = mapEnv.accentColor.copy(alpha = 0.55f),
                    topLeft = Offset(0f, world.groundY),
                    size = Size(world.worldWidth, 6f)
                )

                // Platforms, Cover Barricades & Secret Walls
                for (plat in world.platforms) {
                    if (plat.destroyed) continue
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

                // Loot Pickups (uploaded coin.png & heart.png!)
                for (loot in world.loots) {
                    if (loot.collected) continue
                    val bobY = loot.y + sin(loot.bobPhase) * 5f
                    when (loot.type) {
                        LootType.COIN -> drawImage(atlas.coin.bitmap, dstOffset = IntOffset((loot.x - 18f).toInt(), (bobY - 18f).toInt()), dstSize = IntSize(36, 36))
                        LootType.HEART -> drawImage(atlas.heart.bitmap, dstOffset = IntOffset((loot.x - 20f).toInt(), (bobY - 18f).toInt()), dstSize = IntSize(40, 34))
                        LootType.ARMOR -> drawCircle(CyberCyan, radius = 16f, center = Offset(loot.x, bobY))
                        LootType.AMMO -> drawRect(CommandGold, Offset(loot.x - 14f, bobY - 10f), Size(28f, 20f))
                        LootType.WEAPON -> {
                            val w = GameCatalog.weaponById(loot.weaponId)
                            drawRect(w.accentColor, Offset(loot.x - 20f, bobY - 8f), Size(40f, 16f))
                        }
                    }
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

                // Bespoke Tactical Enemies (never clones of SEDO/MNO)
                for (enemy in world.enemies) {
                    drawTacticalEnemy(enemy)
                }

                // Remote Online Players (Real Interpolated Multiplayer)
                for (rp in world.smoothedRemotePlayers.values) {
                    if (rp.playerUid == localUid || !rp.alive) continue
                    val rChar = if (rp.characterId == "MNO") CharacterId.MNO else CharacterId.SEDO
                    val rAnim = enumValues<PlayerAnimState>().firstOrNull { it.name == rp.animState } ?: PlayerAnimState.IDLE
                    val rOnGround = rp.y >= world.groundY - 6f || abs(rp.vy) < 12f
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
                        groundY = world.groundY,
                        dodgeTimer = 0f
                    )
                    val rShoulderY = rp.y - when (rAnim) {
                        PlayerAnimState.CRAWL -> 26f
                        PlayerAnimState.CROUCH -> 46f
                        else -> 66f
                    }
                    drawHeldTacticalWeapon(
                        weapon = GameCatalog.weaponById(rp.weaponId),
                        weaponSkinId = "default",
                        shoulderX = rp.x,
                        shoulderY = rShoulderY,
                        aimAngle = rp.aimAngle,
                        recoilOffset = 0f,
                        muzzleFlashActive = false
                    )
                    val ratio = (rp.hp.toFloat() / 100f).coerceIn(0f, 1f)
                    val barColor = if (world.isTeammateTeam(rp.team)) SquadEmerald else CrimsonAlert
                    drawRect(Color.Black.copy(alpha = 0.7f), Offset(rp.x - 28f, rp.y - 124f), Size(56f, 6f))
                    drawRect(barColor, Offset(rp.x - 28f, rp.y - 124f), Size(56f * ratio, 6f))
                }

                // Local Playable Character (SEDO / MNO with accurate orientation, stance scale, and roll!)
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
                    groundY = world.groundY,
                    dodgeTimer = world.dodgeTimer,
                    alpha = playerAlpha,
                    colorFilter = outfitColorFilter
                )

                val shoulderY = world.shoulderAnchorY()
                drawHeldTacticalWeapon(
                    weapon = world.activeWeapon,
                    weaponSkinId = config.weaponSkinId,
                    shoulderX = world.playerX,
                    shoulderY = shoulderY,
                    aimAngle = world.aimAngle,
                    recoilOffset = world.recoilOffset,
                    muzzleFlashActive = world.muzzleFlashTimer > 0f
                )

                val reloadProg = if (world.reloadTimer > 0f) 1f - (world.reloadTimer / world.reloadTotalSec).coerceIn(0f, 1f) else 0f
                drawTacticalReticle(
                    shoulderX = world.playerX,
                    shoulderY = shoulderY,
                    aimAngle = world.aimAngle,
                    spreadRad = world.currentSpreadRadians(),
                    reloadProgress = reloadProg,
                    isReloading = world.reloadTimer > 0f
                )

                // Projectiles & Tracers
                for (p in world.projectiles) {
                    if (p.isGrenade) {
                        drawCircle(SquadEmerald, radius = 9f, center = Offset(p.x, p.y))
                    } else {
                        drawLine(
                            color = p.color,
                            start = Offset(p.prevX, p.prevY),
                            end = Offset(p.x, p.y),
                            strokeWidth = if (p.isExplosive) 7f else 4f
                        )
                    }
                }

                // Particles (muzzle smoke, sparks, explosions, ejected brass casings)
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

            // Screen Damage Edge Vignette Flash
            if (world.hitFlashTimer > 0f) {
                drawRect(
                    color = CrimsonAlert.copy(alpha = (world.hitFlashTimer / 0.16f) * 0.28f),
                    size = size,
                    style = Stroke(width = 24f)
                )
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

        // 3. Top Tactical In-Game HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left HUD: Hearts + Armor + Coins/Kills
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(contentAlignment = Alignment.CenterStart) {
                    Image(
                        bitmap = atlas.uiBar.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.width(244.dp).height(50.dp)
                    )
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val heartCount = 5
                        val filledHearts = ((world.hp / 100f) * heartCount).toInt().coerceIn(0, heartCount)
                        repeat(heartCount) { idx ->
                            Image(
                                bitmap = if (idx < filledHearts) atlas.uiHeart.bitmap else atlas.uiHeartEmpty.bitmap,
                                contentDescription = strings.hudHp,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("${world.hp}", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .background(ObsidianNight.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = strings.hudArmor, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Text("${world.armor}", style = MaterialTheme.typography.labelMedium, color = CyberCyan)
                    Image(bitmap = atlas.uiCoin.bitmap, contentDescription = strings.coinsLabel, modifier = Modifier.size(16.dp))
                    Text("${world.coinsCollected}", style = MaterialTheme.typography.labelMedium, color = CommandGold)
                    Image(bitmap = atlas.uiStar.bitmap, contentDescription = strings.killsLabel, modifier = Modifier.size(16.dp))
                    Text("${world.kills}", style = MaterialTheme.typography.labelMedium, color = SquadEmerald)
                }
            }

            // Center HUD: Sector / Stage / Boss Bar / Firing Range Reset
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .background(ObsidianNight.copy(alpha = 0.76f), RoundedCornerShape(12.dp))
                        .border(1.dp, CommandGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    val headerText = when {
                        config.isFiringRange -> "${strings.firingRange} • ${strings.accuracyLabel} ${world.accuracyPercent}%"
                        config.mode == GameModeId.DUNGEON_COOP -> "${strings.hudStage} ${config.dungeonStage ?: 1}/10"
                        else -> "${strings.hudWave} ${world.waveNumber}/3 • ${formatTimer(world.matchElapsedSec.toInt())}"
                    }
                    Text(headerText, style = MaterialTheme.typography.labelMedium, color = CommandGold)
                    val enemiesLeft = world.enemies.count { it.alive && it.kind != EnemyKind.TARGET_DUMMY }
                    Text(
                        if (config.isOnlineRoom) "${strings.hudAlive}: ${remotePlayers.count { it.alive }}"
                        else if (config.isFiringRange) "${strings.hostilesLabel}: ${world.enemies.count { it.alive }}"
                        else "${strings.hostilesLabel}: $enemiesLeft",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                    if (config.mode == GameModeId.BATTLE_ROYALE && abs(world.playerX - world.safeZoneCenterX) > world.safeZoneHalfWidth) {
                        Text(strings.hudOutsideZone, style = MaterialTheme.typography.labelSmall, color = CrimsonAlert)
                    }
                }

                // Stage Boss Health Banner
                val boss = world.activeBoss
                if (boss != null && abs(boss.x - world.playerX) < 1100f) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(230.dp)
                            .background(ObsidianNight.copy(alpha = 0.82f), RoundedCornerShape(8.dp))
                            .border(1.dp, CrimsonAlert, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(boss.name, style = MaterialTheme.typography.labelSmall, color = CommandGold)
                        LinearProgressIndicator(
                            progress = { (boss.hp.toFloat() / boss.maxHp.toFloat()).coerceIn(0f, 1f) },
                            color = CrimsonAlert,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                    }
                }

                if (config.isFiringRange) {
                    OutlinedButton(
                        onClick = { resetRangeQueued = true },
                        modifier = Modifier.height(48.dp).testTag("reset_range_targets_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyberCyan)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.resetTargets, color = CyberCyan, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Right HUD: Live Minimap + Pause Button
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(
                    modifier = Modifier
                        .size(width = 132.dp, height = 56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianNight.copy(alpha = 0.84f))
                        .border(1.dp, CommandGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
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
                        drawRect(Color.Gray, Offset(it.x * sx, it.y * sy), Size((it.w * sx).coerceAtLeast(2f), 2f))
                    }
                    world.enemies.filter { it.alive }.forEach {
                        drawCircle(CrimsonAlert, radius = if (it.kind == EnemyKind.BOSS) 4f else 2.5f, center = Offset(it.x * sx, it.y * sy))
                    }
                    remotePlayers.filter { it.playerUid != localUid && it.alive }.forEach {
                        drawCircle(CommandGold, radius = 3f, center = Offset(it.x.toFloat() * sx, it.y.toFloat() * sy))
                    }
                    drawCircle(SquadEmerald, radius = 4f, center = Offset(world.playerX * sx, world.playerY * sy))
                }

                Image(
                    bitmap = atlas.uiPause.bitmap,
                    contentDescription = strings.pauseTitle,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { isPaused = true }
                        .testTag("combat_pause_button")
                )
            }
        }

        // 4. Bottom Dual Tactile Controls (Command-Driven & >=48dp touch targets)
        val swapSides = settings.controlHandedness == ControlHandedness.LEFT_HANDED
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            val moveCluster: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TacticalChipBtn(strings.standLabel, stanceMode == StanceMode.STAND) { stanceMode = StanceMode.STAND }
                        TacticalChipBtn(strings.crouchLabel, stanceMode == StanceMode.CROUCH) {
                            stanceMode = if (stanceMode == StanceMode.CROUCH) StanceMode.STAND else StanceMode.CROUCH
                        }
                        TacticalChipBtn(strings.proneLabel, stanceMode == StanceMode.PRONE) {
                            stanceMode = if (stanceMode == StanceMode.PRONE) StanceMode.STAND else StanceMode.PRONE
                        }
                        TacticalChipBtn(strings.sprintLabel, sprintHeld) { sprintHeld = !sprintHeld }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VirtualJoystickPad(
                            label = strings.moveLabel,
                            accent = CyberCyan,
                            onVector = { dx, dy, _ ->
                                joyMoveX = dx
                                if (dy < -0.75f) jumpQueued = true
                            },
                            onRelease = { joyMoveX = 0f }
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Image(
                                bitmap = atlas.uiUp.bitmap,
                                contentDescription = "Jump",
                                modifier = Modifier
                                    .size(48.dp)
                                    .pointerInput(Unit) { detectTapGestures(onTap = { jumpQueued = true }) }
                                    .testTag("btn_jump")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Image(
                                    bitmap = atlas.uiLeft.bitmap,
                                    contentDescription = "Move Left",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    btnLeftHeld = true
                                                    tryAwaitRelease()
                                                    btnLeftHeld = false
                                                }
                                            )
                                        }
                                        .testTag("btn_left")
                                )
                                Image(
                                    bitmap = atlas.uiRight.bitmap,
                                    contentDescription = "Move Right",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    btnRightHeld = true
                                                    tryAwaitRelease()
                                                    btnRightHeld = false
                                                }
                                            )
                                        }
                                        .testTag("btn_right")
                                )
                            }
                        }
                    }
                }
            }

            val combatCluster: @Composable () -> Unit = {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Explicit 1..N Weapon Selector Slots + Ammo Counter
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .background(ObsidianNight.copy(alpha = 0.80f), RoundedCornerShape(10.dp))
                            .border(1.dp, world.activeWeapon.accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        world.loadout.forEachIndexed { idx, w ->
                            val active = idx == world.activeWeaponIdx
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) w.accentColor else Color.Transparent)
                                    .border(1.dp, w.accentColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .clickable { slotQueued = idx }
                                    .testTag("weapon_slot_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) ObsidianNight else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.padding(end = 4.dp)) {
                            Text(world.activeWeapon.displayName(settings.language), style = MaterialTheme.typography.labelSmall, color = world.activeWeapon.accentColor)
                            val ammoText = if (world.reloadTimer > 0f) strings.hudReloading
                            else if (world.activeWeapon.isMelee) strings.meleeLabel
                            else "${world.magAmmo[world.activeWeapon.id] ?: 0}/${world.reserveAmmo[world.activeWeapon.id] ?: 0}"
                            Text(ammoText, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ActionCircleBtn(strings.rollLabel, CyberCyan) { dodgeQueued = true }
                                ActionCircleBtn(strings.meleeLabel, SquadEmerald) { meleeQueued = true }
                                ActionCircleBtn("${strings.fragLabel}(${world.grenades})", CrimsonAlert) { grenadeQueued = true }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ActionCircleBtn("${strings.healLabel}(${world.medkits})", SquadEmerald, icon = Icons.Default.LocalHospital) { healQueued = true }
                                ActionCircleBtn(strings.reloadLabel, CommandGold, icon = Icons.Default.Refresh) { reloadQueued = true }
                                // Dedicated Hold-to-Fire Trigger Button
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(if (buttonFiring) CrimsonAlert else CrimsonAlert.copy(alpha = 0.25f))
                                        .border(2.dp, CrimsonAlert, CircleShape)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    buttonFiring = true
                                                    tryAwaitRelease()
                                                    buttonFiring = false
                                                }
                                            )
                                        }
                                        .testTag("dedicated_fire_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = strings.fireLabel, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                        }

                        // 360° Aim Pad (inner < 58% aims accurately without firing; outer >= 58% fires intentionally)
                        VirtualJoystickPad(
                            label = strings.aimLabel,
                            accent = CrimsonAlert,
                            sizeDp = 108,
                            onVector = { dx, dy, mag ->
                                if (mag > 0.14f) {
                                    aimAngle = atan2(dy, dx)
                                }
                                stickFiring = mag >= 0.58f
                            },
                            onRelease = { stickFiring = false }
                        )
                    }
                }
            }

            if (swapSides) {
                combatCluster()
                moveCluster()
            } else {
                moveCluster()
                combatCluster()
            }
        }

        // 4b. Respawn Countdown Overlay (Online TDM / Co-op)
        if (world.respawnTimer > 0f && !world.matchFinished) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(ObsidianNight.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .border(1.5.dp, CrimsonAlert, RoundedCornerShape(14.dp))
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                val secs = String.format(java.util.Locale.US, "%.1f", world.respawnTimer)
                val respawnMsg = if (settings.language == AppLanguage.AR) "إعادة الانتشار خلال $secs ث" else "RESPAWNING IN ${secs}s"
                Text(respawnMsg, style = MaterialTheme.typography.titleMedium, color = CommandGold, fontWeight = FontWeight.Bold)
            }
        }

        // 5. Pause Overlay
        if (isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.width(340.dp).border(1.5.dp, CommandGold, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(strings.pauseTitle, style = MaterialTheme.typography.headlineMedium, color = CommandGold)
                        Button(
                            onClick = { isPaused = false },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_match_button")
                        ) { Text(strings.resumeGame, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = onExitToLobby,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("abort_match_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.exitMatch)
                        }
                    }
                }
            }
        }

        // 6. Victory / Defeat Match Results Overlay (with clean mno_seq frames 0..3)
        val summary = world.matchSummary
        if (world.matchFinished && summary != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianNight.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ArmoredSurface),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .width(540.dp)
                        .border(2.dp, if (summary.outcome == "VICTORY") CommandGold else CrimsonAlert, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 135.dp, height = 180.dp)) {
                            @Suppress("UNUSED_EXPRESSION")
                            frameTick
                            val seqFrame = ((world.animTimer * 4f).toInt() % 4)
                            drawSpriteFrameFeetAnchored(
                                sheet = atlas.mnoSeq,
                                frameIndex = seqFrame,
                                feetX = size.width / 2f,
                                feetY = size.height,
                                targetHeightPx = size.height,
                                facingRight = true,
                                sourceFacesLeft = false
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (summary.outcome == "VICTORY") strings.victoryTitle else strings.defeatTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (summary.outcome == "VICTORY") CommandGold else CrimsonAlert
                            )
                            Text("${strings.killsLabel}: ${summary.kills} • ${strings.dmgShort}: ${summary.damageDealt} • ${strings.accuracyLabel}: ${world.accuracyPercent}%", style = MaterialTheme.typography.bodyMedium)
                            Text("+${summary.coinsEarned} ${strings.coinsLabel} • +${summary.xpEarned} ${strings.xpLabel}", style = MaterialTheme.typography.titleMedium, color = SquadEmerald)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val nextStage = summary.dungeonStage?.let { if (summary.outcome == "VICTORY" && it < 10) it + 1 else null }
                                if (nextStage != null && onNextStage != null) {
                                    Button(
                                        onClick = { onNextStage(nextStage) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SquadEmerald, contentColor = ObsidianNight),
                                        modifier = Modifier.height(48.dp).testTag("next_stage_button")
                                    ) { Text(strings.nextStage, fontWeight = FontWeight.Bold) }
                                }
                                Button(
                                    onClick = onExitToLobby,
                                    modifier = Modifier.height(48.dp).testTag("return_lobby_button")
                                ) { Text(strings.returnLobby, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystickPad(
    label: String,
    accent: Color,
    sizeDp: Int = 96,
    onVector: (Float, Float, Float) -> Unit,
    onRelease: () -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.60f))
            .border(2.dp, accent.copy(alpha = 0.68f), CircleShape)
            .pointerInput(Unit) {
                val maxR = (size.width / 2f - 18f).coerceAtLeast(10f)
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onRelease()
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onRelease()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val len = next.getDistance().coerceAtLeast(0.001f)
                        knobOffset = if (len > maxR) next * (maxR / len) else next
                        val nx = (knobOffset.x / maxR).coerceIn(-1f, 1f)
                        val ny = (knobOffset.y / maxR).coerceIn(-1f, 1f)
                        val mag = (len / maxR).coerceIn(0f, 1f)
                        onVector(nx, ny, mag)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.55f))
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.88f))
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
    }
}

@Composable
private fun TacticalChipBtn(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) CommandGold else ObsidianNight.copy(alpha = 0.76f))
            .border(1.dp, if (active) CommandGold else Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) ObsidianNight else Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ActionCircleBtn(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.80f))
            .border(1.5.dp, accent, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        } else {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatTimer(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "%02d:%02d".format(m, s)
}
