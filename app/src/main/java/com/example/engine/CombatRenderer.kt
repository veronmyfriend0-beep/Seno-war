package com.example.engine

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.CharacterId
import com.example.model.WeaponCategory
import com.example.model.WeaponDef
import com.example.ui.theme.CommandGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.SquadEmerald
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private val floatingTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = 24f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

private val nameplatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = 18f
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
}

fun DrawScope.drawGroundShadow(cx: Float, groundY: Float, radiusX: Float, alpha: Float = 0.35f) {
    drawOval(
        color = Color.Black.copy(alpha = alpha),
        topLeft = Offset(cx - radiusX, groundY - 6f),
        size = Size(radiusX * 2f, 12f)
    )
}

fun DrawScope.drawDestructibleProp(prop: DestructibleProp) {
    if (prop.destroyed) return
    drawGroundShadow(prop.x + prop.w / 2f, prop.y + prop.h, prop.w * 0.55f, 0.32f)
    val topLeft = Offset(prop.x, prop.y)
    val propSize = Size(prop.w, prop.h)
    if (prop.isExplosiveBarrel) {
        drawRect(Color(0xFFB91C1C), topLeft, propSize)
        drawRect(Color(0xFFF59E0B), Offset(prop.x, prop.y + prop.h * 0.35f), Size(prop.w, 10f))
        drawRect(Color(0xFF450A0A), topLeft, propSize, style = Stroke(width = 3f))
    } else {
        val crateTint = when (prop.dropType) {
            LootType.HEART -> Color(0xFF166534)
            LootType.ARMOR -> Color(0xFF0E7490)
            LootType.AMMO -> Color(0xFF92400E)
            else -> Color(0xFF8C6239)
        }
        val emblemColor = when (prop.dropType) {
            LootType.HEART -> SquadEmerald
            LootType.ARMOR -> CyberCyan
            LootType.AMMO -> CommandGold
            else -> CommandGold
        }
        drawRect(crateTint, topLeft, propSize)
        drawRect(Color.Black.copy(alpha = 0.45f), topLeft, propSize, style = Stroke(width = 3f))
        // Diagonal brace & supply badge
        drawLine(Color.Black.copy(alpha = 0.28f), topLeft, Offset(prop.x + prop.w, prop.y + prop.h), strokeWidth = 2.5f)
        val cx = prop.x + prop.w / 2f
        val cy = prop.y + prop.h / 2f
        drawCircle(emblemColor.copy(alpha = 0.85f), radius = 8f, center = Offset(cx, cy))
    }
    if (prop.hp < prop.maxHp) {
        val ratio = (prop.hp.toFloat() / prop.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(prop.x, prop.y - 9f), Size(prop.w, 5f))
        drawRect(CommandGold, Offset(prop.x, prop.y - 9f), Size(prop.w * ratio, 5f))
    }
}

fun DrawScope.drawTacticalEnemy(enemy: EnemyEntity) {
    if (!enemy.alive) return
    val isHit = enemy.hitFlashTimer > 0f
    val dir = if (enemy.facingRight) 1f else -1f

    when (enemy.kind) {
        EnemyKind.TARGET_DUMMY -> {
            drawGroundShadow(enemy.x, enemy.y, 24f)
            // Steel tripod post
            drawRect(Color(0xFF475569), Offset(enemy.x - 4f, enemy.y - 36f), Size(8f, 36f))
            drawRect(Color(0xFF334155), Offset(enemy.x - 20f, enemy.y - 6f), Size(40f, 6f))
            // Silhouette target board
            val boardCol = if (isHit) Color.White else Color(0xFF1E293B)
            drawRoundRect(
                color = boardCol,
                topLeft = Offset(enemy.x - 24f, enemy.y - 96f),
                size = Size(48f, 64f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
            drawCircle(CrimsonAlert, radius = 16f, center = Offset(enemy.x, enemy.y - 66f))
            drawCircle(Color.White, radius = 9f, center = Offset(enemy.x, enemy.y - 66f))
            drawCircle(CrimsonAlert, radius = 4f, center = Offset(enemy.x, enemy.y - 66f))
        }

        EnemyKind.TURRET -> {
            drawGroundShadow(enemy.x, enemy.y, 30f)
            // Armored Tripod Base
            drawLine(Color(0xFF334155), Offset(enemy.x - 24f, enemy.y), Offset(enemy.x, enemy.y - 42f), strokeWidth = 7f)
            drawLine(Color(0xFF334155), Offset(enemy.x + 24f, enemy.y), Offset(enemy.x, enemy.y - 42f), strokeWidth = 7f)
            drawRect(Color(0xFF1E293B), Offset(enemy.x - 18f, enemy.y - 52f), Size(36f, 14f))
            // Tracking Head & Twin Barrel
            val headCenter = Offset(enemy.x, enemy.y - 60f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = headCenter)
            }) {
                drawRect(if (isHit) Color.White else Color(0xFF475569), Offset(headCenter.x - 14f, headCenter.y - 12f), Size(28f, 24f))
                drawRect(Color(0xFF94A3B8), Offset(headCenter.x + 12f, headCenter.y - 6f), Size(26f, 5f))
                drawRect(Color(0xFF94A3B8), Offset(headCenter.x + 12f, headCenter.y + 2f), Size(26f, 5f))
                drawCircle(CrimsonAlert, radius = 4f, center = Offset(headCenter.x + 4f, headCenter.y - 4f))
            }
        }

        EnemyKind.DRONE -> {
            drawGroundShadow(enemy.x, 760f, 22f, 0.22f)
            val cx = enemy.x
            val cy = enemy.y - 50f
            val rotorSpan = 22f + abs(sin(enemy.animTimer * 24f)) * 12f
            // Twin Rotor Arms
            drawLine(Color(0xFF64748B), Offset(cx - 28f, cy - 14f), Offset(cx + 28f, cy - 14f), strokeWidth = 4f)
            drawLine(CyberCyan.copy(alpha = 0.7f), Offset(cx - 28f - rotorSpan * 0.5f, cy - 18f), Offset(cx - 28f + rotorSpan * 0.5f, cy - 18f), strokeWidth = 3f)
            drawLine(CyberCyan.copy(alpha = 0.7f), Offset(cx + 28f - rotorSpan * 0.5f, cy - 18f), Offset(cx + 28f + rotorSpan * 0.5f, cy - 18f), strokeWidth = 3f)
            // Armored Chassis & Optical Eye
            drawOval(if (isHit) Color.White else Color(0xFF1E293B), Offset(cx - 24f, cy - 12f), Size(48f, 26f))
            drawOval(CyberCyan.copy(alpha = 0.6f), Offset(cx - 24f, cy - 12f), Size(48f, 26f), style = Stroke(width = 2.5f))
            drawCircle(CrimsonAlert, radius = 6f, center = Offset(cx + dir * 10f, cy + 1f))
        }

        EnemyKind.SENTINEL -> {
            drawGroundShadow(enemy.x, enemy.y, 26f)
            val walkSwing = if (abs(enemy.vx) > 5f) sin(enemy.animTimer * 12f) * 9f else 0f
            val bodyCol = if (isHit) Color.White else Color(0xFF334155)
            val armorCol = if (isHit) Color.White else Color(0xFF475569)
            // Articulated Combat Boots & Legs
            drawLine(Color(0xFF1E293B), Offset(enemy.x - 7f, enemy.y - 36f), Offset(enemy.x - 9f + walkSwing, enemy.y), strokeWidth = 9f)
            drawLine(Color(0xFF1E293B), Offset(enemy.x + 7f, enemy.y - 36f), Offset(enemy.x + 9f - walkSwing, enemy.y), strokeWidth = 9f)
            // Armored Vest Torso
            drawRoundRect(bodyCol, Offset(enemy.x - 15f, enemy.y - 72f), Size(30f, 38f), androidx.compose.ui.geometry.CornerRadius(6f, 6f))
            drawRect(armorCol, Offset(enemy.x - 13f, enemy.y - 68f), Size(26f, 20f))
            // Tactical Helmet & Glowing Visor
            drawCircle(Color(0xFF1E293B), radius = 13f, center = Offset(enemy.x, enemy.y - 84f))
            drawRect(CrimsonAlert, Offset(enemy.x + (if (dir > 0) 2f else -11f), enemy.y - 87f), Size(9f, 5f))
            // Aimed Rifle
            val sh = Offset(enemy.x, enemy.y - 58f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = sh)
            }) {
                drawRect(Color(0xFF0F172A), Offset(sh.x - 4f, sh.y - 3f), Size(34f, 6f))
            }
        }

        EnemyKind.BOSS -> {
            drawGroundShadow(enemy.x, enemy.y, 46f, 0.45f)
            val stride = if (abs(enemy.vx) > 5f) sin(enemy.animTimer * 8f) * 10f else 0f
            val shellCol = if (isHit) Color.White else Color(0xFF271822)
            val plateCol = if (isHit) Color.White else Color(0xFF7F1D1D)
            // Heavy Exo-Mech Legs
            drawRect(Color(0xFF1E293B), Offset(enemy.x - 20f + stride, enemy.y - 52f), Size(14f, 52f))
            drawRect(Color(0xFF1E293B), Offset(enemy.x + 6f - stride, enemy.y - 52f), Size(14f, 52f))
            // Armored Torso & Shoulder Missile Pods
            drawRoundRect(shellCol, Offset(enemy.x - 32f, enemy.y - 118f), Size(64f, 68f), androidx.compose.ui.geometry.CornerRadius(10f, 10f))
            drawRect(plateCol, Offset(enemy.x - 36f, enemy.y - 126f), Size(20f, 22f))
            drawRect(plateCol, Offset(enemy.x + 16f, enemy.y - 126f), Size(20f, 22f))
            // Glowing Reactor Core
            drawCircle(CrimsonAlert, radius = 12f, center = Offset(enemy.x, enemy.y - 86f))
            drawCircle(CommandGold, radius = 6f, center = Offset(enemy.x, enemy.y - 86f))
            // Heavy Mech Helmet & Twin Visor
            drawRoundRect(Color(0xFF111827), Offset(enemy.x - 16f, enemy.y - 142f), Size(32f, 26f), androidx.compose.ui.geometry.CornerRadius(6f, 6f))
            drawRect(CommandGold, Offset(enemy.x + (if (dir > 0) 0f else -14f), enemy.y - 134f), Size(14f, 6f))
            // Heavy Cannon
            val sh = Offset(enemy.x + dir * 12f, enemy.y - 82f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = sh)
            }) {
                drawRect(Color(0xFF475569), Offset(sh.x - 8f, sh.y - 7f), Size(54f, 14f))
                drawRect(CrimsonAlert, Offset(sh.x + 34f, sh.y - 5f), Size(12f, 10f))
            }
        }
    }

    // Enemy HP Bar & Nameplate
    val topH = if (enemy.kind == EnemyKind.BOSS) 154f else 106f
    val barW = if (enemy.kind == EnemyKind.BOSS) 104f else 56f
    val ratio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    drawRect(Color.Black.copy(alpha = 0.72f), Offset(enemy.x - barW / 2f, enemy.y - topH - 12f), Size(barW, 7f))
    drawRect(
        if (enemy.kind == EnemyKind.BOSS) CommandGold else CrimsonAlert,
        Offset(enemy.x - barW / 2f, enemy.y - topH - 12f),
        Size(barW * ratio, 7f)
    )
}

fun DrawScope.drawPlayableCharacter(
    atlas: SpriteAtlas,
    characterId: CharacterId,
    animState: PlayerAnimState,
    animTimer: Float,
    feetX: Float,
    feetY: Float,
    vx: Float,
    vy: Float,
    facingRight: Boolean,
    onGround: Boolean,
    groundY: Float,
    dodgeTimer: Float,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null
) {
    // Grounded elliptical shadow scaling with altitude
    val altitude = (groundY - feetY).coerceAtLeast(0f)
    val shadowScale = (1f - altitude / 420f).coerceIn(0.35f, 1f)
    drawGroundShadow(feetX, if (onGround) feetY else groundY, 28f * shadowScale, 0.36f * shadowScale)

    // Smooth 360° roll rotation when dodging
    val rollDeg = if (dodgeTimer > 0f) {
        val progress = 1f - (dodgeTimer / 0.30f).coerceIn(0f, 1f)
        (if (facingRight) 360f else -360f) * progress
    } else 0f

    if (characterId == CharacterId.SEDO) {
        val (sheet, frameIdx) = when (animState) {
            PlayerAnimState.IDLE, PlayerAnimState.VICTORY, PlayerAnimState.DEFEAT ->
                atlas.sIdle to (animTimer * 5f).toInt()
            PlayerAnimState.RUN, PlayerAnimState.SPRINT, PlayerAnimState.DODGE_ROLL, PlayerAnimState.MELEE ->
                atlas.sRun to (animTimer * max(8f, abs(vx) / 19f)).toInt()
            PlayerAnimState.JUMP -> {
                val f = when {
                    vy < -420f -> 0
                    vy < -180f -> 1
                    vy < -40f -> 2
                    else -> 3
                }
                atlas.sJump to f
            }
            PlayerAnimState.FALL -> atlas.sFall to (animTimer * 8f).toInt()
            PlayerAnimState.CROUCH -> atlas.sCrouch to (animTimer * 10f).toInt()
            PlayerAnimState.CRAWL -> atlas.sCrawl to (animTimer * 8f).toInt()
        }
        drawSpriteFrameFeetAnchored(
            sheet = sheet,
            frameIndex = frameIdx,
            feetX = feetX,
            feetY = feetY,
            targetHeightPx = 136f,
            facingRight = facingRight,
            sourceFacesLeft = false,
            alpha = alpha,
            rotationDeg = rollDeg,
            colorFilter = colorFilter
        )
    } else {
        // MNO: m0 & m1 source images face LEFT -> sourceFacesLeft = true so facingRight flips accurately!
        // Only use clean side-profile frames (0, 1) during RUN/SPRINT so she doesn't snap front-facing mid-stride.
        val (sheet, frameIdx, sourceLeft) = when (animState) {
            PlayerAnimState.IDLE -> Triple(atlas.m0, (animTimer * 4f).toInt(), true)
            PlayerAnimState.RUN, PlayerAnimState.SPRINT, PlayerAnimState.DODGE_ROLL, PlayerAnimState.MELEE ->
                Triple(atlas.m1, ((animTimer * 8f).toInt() % 2), true)
            PlayerAnimState.JUMP, PlayerAnimState.FALL -> Triple(atlas.m1, 1, true)
            PlayerAnimState.CROUCH, PlayerAnimState.CRAWL -> Triple(atlas.m1, 0, true)
            PlayerAnimState.VICTORY, PlayerAnimState.DEFEAT -> Triple(atlas.mnoSeq, ((animTimer * 4f).toInt() % 4), false)
        }
        val scaleY = when (animState) {
            PlayerAnimState.CROUCH -> 0.74f
            PlayerAnimState.CRAWL -> 0.54f
            else -> 1f
        }
        val strideTilt = if (animState == PlayerAnimState.RUN || animState == PlayerAnimState.SPRINT) {
            sin(animTimer * 16f) * 4f
        } else 0f

        drawSpriteFrameFeetAnchored(
            sheet = sheet,
            frameIndex = frameIdx,
            feetX = feetX,
            feetY = feetY,
            targetHeightPx = 118f,
            facingRight = facingRight,
            sourceFacesLeft = sourceLeft,
            alpha = alpha,
            scaleYFactor = scaleY,
            rotationDeg = if (rollDeg != 0f) rollDeg else strideTilt,
            colorFilter = colorFilter
        )
    }
}

fun DrawScope.drawHeldTacticalWeapon(
    weapon: WeaponDef,
    weaponSkinId: String,
    shoulderX: Float,
    shoulderY: Float,
    aimAngle: Float,
    recoilOffset: Float,
    muzzleFlashActive: Boolean
) {
    val skinAccent = when (weaponSkinId) {
        "obsidian_carbon" -> Color(0xFF64748B)
        "crimson_dragon" -> CrimsonAlert
        "arctic_ice" -> CyberCyan
        else -> weapon.accentColor
    }
    val aimDeg = aimAngle * 180f / PI.toFloat()
    val facingLeft = cos(aimAngle) < 0f
    val pivot = Offset(shoulderX, shoulderY)

    withTransform({
        rotate(degrees = aimDeg, pivot = pivot)
        if (facingLeft) {
            scale(scaleX = 1f, scaleY = -1f, pivot = pivot)
        }
    }) {
        val startX = shoulderX - 4f - recoilOffset
        if (weapon.isMelee) {
            drawRect(Color(0xFF1E293B), Offset(startX, shoulderY - 3f), Size(14f, 6f))
            drawRect(skinAccent, Offset(startX + 14f, shoulderY - 4f), Size(28f, 7f))
        } else {
            val len = when (weapon.category) {
                WeaponCategory.SNIPER -> 54f
                WeaponCategory.LMG -> 48f
                WeaponCategory.PISTOL -> 26f
                else -> 42f
            }
            // Receiver & Barrel
            drawRect(Color(0xFF111827), Offset(startX, shoulderY - 5f), Size(len * 0.58f, 10f))
            drawRect(skinAccent, Offset(startX + 4f, shoulderY - 3f), Size(len * 0.45f, 4f))
            drawRect(Color(0xFF64748B), Offset(startX + len * 0.58f, shoulderY - 3f), Size(len * 0.42f, 5f))
            // Magazine
            drawRect(Color(0xFF334155), Offset(startX + 16f, shoulderY + 4f), Size(6f, 10f))
            // Scope / Red-Dot
            if (weapon.category == WeaponCategory.SNIPER || weapon.category == WeaponCategory.ASSAULT_RIFLE) {
                drawRect(Color(0xFF0F172A), Offset(startX + 12f, shoulderY - 10f), Size(14f, 5f))
                drawCircle(CyberCyan, radius = 1.8f, center = Offset(startX + 25f, shoulderY - 7.5f))
            }
            if (muzzleFlashActive) {
                val mx = startX + len + 4f
                drawCircle(Color(0xFFFFF3B0), radius = 12f, center = Offset(mx, shoulderY))
                drawCircle(CommandGold, radius = 6f, center = Offset(mx + 6f, shoulderY))
            }
        }
    }
}

fun DrawScope.drawTacticalReticle(
    shoulderX: Float,
    shoulderY: Float,
    aimAngle: Float,
    spreadRad: Float,
    reloadProgress: Float,
    isReloading: Boolean
) {
    val reticleDist = 230f
    val rx = shoulderX + cos(aimAngle) * reticleDist
    val ry = shoulderY + sin(aimAngle) * reticleDist

    // Crisp laser sight
    drawLine(
        color = CyberCyan.copy(alpha = 0.34f),
        start = Offset(shoulderX + cos(aimAngle) * 44f, shoulderY + sin(aimAngle) * 44f),
        end = Offset(rx, ry),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
    )

    val spreadRadius = (10f + spreadRad * 140f).coerceIn(10f, 34f)
    val reticleColor = if (isReloading) CommandGold else CyberCyan
    drawCircle(reticleColor.copy(alpha = 0.85f), radius = 3f, center = Offset(rx, ry))
    drawCircle(reticleColor.copy(alpha = 0.45f), radius = spreadRadius, center = Offset(rx, ry), style = Stroke(width = 2f))

    if (isReloading) {
        drawArc(
            color = CommandGold,
            startAngle = -90f,
            sweepAngle = 360f * reloadProgress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(rx - spreadRadius - 4f, ry - spreadRadius - 4f),
            size = Size((spreadRadius + 4f) * 2f, (spreadRadius + 4f) * 2f),
            style = Stroke(width = 4f)
        )
    }
}

fun DrawScope.drawWorldFloatingTextsAndNames(
    floatingTexts: List<FloatingText>,
    remotePlayers: Collection<SmoothedRemoteState>,
    localUid: String,
    isTeammate: (String) -> Boolean
) {
    val canvas = drawContext.canvas.nativeCanvas
    for (ft in floatingTexts) {
        val alpha = ((ft.life / 0.9f) * 255).toInt().coerceIn(0, 255)
        floatingTextPaint.color = ft.color.toArgb()
        floatingTextPaint.alpha = alpha
        canvas.drawText(ft.text, ft.x, ft.y, floatingTextPaint)
    }
    for (rp in remotePlayers) {
        if (rp.playerUid == localUid || !rp.alive) continue
        nameplatePaint.color = if (isTeammate(rp.team)) SquadEmerald.toArgb() else CrimsonAlert.toArgb()
        nameplatePaint.alpha = 235
        canvas.drawText(rp.callsign, rp.x, rp.y - 134f, nameplatePaint)
    }
}
