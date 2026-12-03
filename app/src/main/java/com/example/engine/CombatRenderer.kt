package com.example.engine

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.CharacterId
import com.example.model.GameCatalog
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
            LootType.ARMOR, LootType.ENERGY_DRINK -> Color(0xFF0E7490)
            LootType.AMMO -> Color(0xFF92400E)
            else -> Color(0xFF8C6239)
        }
        val emblemColor = when (prop.dropType) {
            LootType.HEART -> SquadEmerald
            LootType.ARMOR, LootType.ENERGY_DRINK -> CyberCyan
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

fun DrawScope.drawTacticalEnemy(
    enemy: EnemyEntity,
    surfaceGroundY: Float = 800f,
    atlas: SpriteAtlas? = null
) {
    if (!enemy.alive) return
    val isHit = enemy.hitFlashTimer > 0f
    val dir = if (enemy.facingRight) 1f else -1f

    when (enemy.kind) {
        EnemyKind.TARGET_DUMMY -> {
            drawGroundShadow(enemy.x, enemy.y, 28f)
            // Steel tripod post
            drawRect(Color(0xFF475569), Offset(enemy.x - 5f, enemy.y - 48f), Size(10f, 48f))
            drawRect(Color(0xFF334155), Offset(enemy.x - 24f, enemy.y - 8f), Size(48f, 8f))
            // Silhouette target board (bullseye at enemy.y - 88f aligned with 1.5x chest)
            val boardCol = if (isHit) Color.White else Color(0xFF1E293B)
            drawRoundRect(
                color = boardCol,
                topLeft = Offset(enemy.x - 28f, enemy.y - 126f),
                size = Size(56f, 80f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
            drawCircle(CrimsonAlert, radius = 19f, center = Offset(enemy.x, enemy.y - 88f))
            drawCircle(Color.White, radius = 11f, center = Offset(enemy.x, enemy.y - 88f))
            drawCircle(CrimsonAlert, radius = 5f, center = Offset(enemy.x, enemy.y - 88f))
        }

        EnemyKind.TURRET -> {
            drawGroundShadow(enemy.x, enemy.y, 32f)
            // Armored Tripod Base
            drawLine(Color(0xFF334155), Offset(enemy.x - 28f, enemy.y), Offset(enemy.x, enemy.y - 58f), strokeWidth = 8f)
            drawLine(Color(0xFF334155), Offset(enemy.x + 28f, enemy.y), Offset(enemy.x, enemy.y - 58f), strokeWidth = 8f)
            drawRect(Color(0xFF1E293B), Offset(enemy.x - 20f, enemy.y - 68f), Size(40f, 16f))
            // Tracking Head & Twin Barrel
            val headCenter = Offset(enemy.x, enemy.y - 78f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = headCenter)
            }) {
                drawRect(if (isHit) Color.White else Color(0xFF475569), Offset(headCenter.x - 16f, headCenter.y - 14f), Size(32f, 28f))
                drawRect(Color(0xFF94A3B8), Offset(headCenter.x + 14f, headCenter.y - 7f), Size(30f, 6f))
                drawRect(Color(0xFF94A3B8), Offset(headCenter.x + 14f, headCenter.y + 2f), Size(30f, 6f))
                drawCircle(CrimsonAlert, radius = 4.5f, center = Offset(headCenter.x + 5f, headCenter.y - 4f))
            }
        }

        EnemyKind.DRONE -> {
            drawGroundShadow(enemy.x, surfaceGroundY, 24f, 0.22f)
            val cx = enemy.x
            val cy = enemy.y - 50f
            val rotorSpan = 24f + abs(sin(enemy.animTimer * 24f)) * 12f
            // Twin Rotor Arms
            drawLine(Color(0xFF64748B), Offset(cx - 32f, cy - 16f), Offset(cx + 32f, cy - 16f), strokeWidth = 4.5f)
            drawLine(CyberCyan.copy(alpha = 0.7f), Offset(cx - 32f - rotorSpan * 0.5f, cy - 20f), Offset(cx - 32f + rotorSpan * 0.5f, cy - 20f), strokeWidth = 3f)
            drawLine(CyberCyan.copy(alpha = 0.7f), Offset(cx + 32f - rotorSpan * 0.5f, cy - 20f), Offset(cx + 32f + rotorSpan * 0.5f, cy - 20f), strokeWidth = 3f)
            // Armored Chassis & Optical Eye
            drawOval(if (isHit) Color.White else Color(0xFF1E293B), Offset(cx - 28f, cy - 14f), Size(56f, 30f))
            drawOval(CyberCyan.copy(alpha = 0.6f), Offset(cx - 28f, cy - 14f), Size(56f, 30f), style = Stroke(width = 2.5f))
            drawCircle(CrimsonAlert, radius = 7f, center = Offset(cx + dir * 12f, cy + 1f))
        }

        EnemyKind.SENTINEL -> {
            drawGroundShadow(enemy.x, enemy.y, 30f)
            val walkSwing = if (abs(enemy.vx) > 5f) sin(enemy.animTimer * 12f) * 11f else 0f
            val bodyCol = if (isHit) Color.White else Color(0xFF334155)
            val armorCol = if (isHit) Color.White else Color(0xFF475569)
            // Articulated Combat Boots & Legs
            drawLine(Color(0xFF1E293B), Offset(enemy.x - 9f, enemy.y - 46f), Offset(enemy.x - 11f + walkSwing, enemy.y), strokeWidth = 11f)
            drawLine(Color(0xFF1E293B), Offset(enemy.x + 9f, enemy.y - 46f), Offset(enemy.x + 11f - walkSwing, enemy.y), strokeWidth = 11f)
            // Armored Vest Torso
            drawRoundRect(bodyCol, Offset(enemy.x - 18f, enemy.y - 94f), Size(36f, 50f), androidx.compose.ui.geometry.CornerRadius(7f, 7f))
            drawRect(armorCol, Offset(enemy.x - 15f, enemy.y - 88f), Size(30f, 26f))
            // Tactical Helmet & Glowing Visor
            drawCircle(Color(0xFF1E293B), radius = 16f, center = Offset(enemy.x, enemy.y - 110f))
            drawRect(CrimsonAlert, Offset(enemy.x + (if (dir > 0) 2f else -13f), enemy.y - 114f), Size(11f, 6f))
            // Aimed Rifle
            val sh = Offset(enemy.x, enemy.y - 78f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = sh)
            }) {
                drawRect(Color(0xFF0F172A), Offset(sh.x - 5f, sh.y - 4f), Size(42f, 8f))
            }
        }

        EnemyKind.BOSS -> {
            drawGroundShadow(enemy.x, enemy.y, 50f, 0.45f)
            val stride = if (abs(enemy.vx) > 5f) sin(enemy.animTimer * 8f) * 10f else 0f
            val shellCol = if (isHit) Color.White else Color(0xFF271822)
            val plateCol = if (isHit) Color.White else Color(0xFF7F1D1D)
            // Heavy Exo-Mech Legs
            drawRect(Color(0xFF1E293B), Offset(enemy.x - 22f + stride, enemy.y - 58f), Size(16f, 58f))
            drawRect(Color(0xFF1E293B), Offset(enemy.x + 6f - stride, enemy.y - 58f), Size(16f, 58f))
            // Armored Torso & Shoulder Missile Pods
            drawRoundRect(shellCol, Offset(enemy.x - 36f, enemy.y - 132f), Size(72f, 76f), androidx.compose.ui.geometry.CornerRadius(10f, 10f))
            drawRect(plateCol, Offset(enemy.x - 40f, enemy.y - 140f), Size(22f, 24f))
            drawRect(plateCol, Offset(enemy.x + 18f, enemy.y - 140f), Size(22f, 24f))
            // Glowing Reactor Core
            drawCircle(CrimsonAlert, radius = 14f, center = Offset(enemy.x, enemy.y - 94f))
            drawCircle(CommandGold, radius = 7f, center = Offset(enemy.x, enemy.y - 94f))
            // Heavy Mech Helmet & Twin Visor
            drawRoundRect(Color(0xFF111827), Offset(enemy.x - 18f, enemy.y - 158f), Size(36f, 28f), androidx.compose.ui.geometry.CornerRadius(6f, 6f))
            drawRect(CommandGold, Offset(enemy.x + (if (dir > 0) 0f else -16f), enemy.y - 148f), Size(16f, 7f))
            // Heavy Cannon
            val sh = Offset(enemy.x + dir * 14f, enemy.y - 88f)
            withTransform({
                rotate((enemy.aimAngle * 180f / PI.toFloat()), pivot = sh)
            }) {
                drawRect(Color(0xFF475569), Offset(sh.x - 8f, sh.y - 8f), Size(60f, 16f))
                drawRect(CrimsonAlert, Offset(sh.x + 38f, sh.y - 5f), Size(14f, 10f))
            }
        }

        EnemyKind.VERON, EnemyKind.SHARSHABIL, EnemyKind.MASKMAN, EnemyKind.SHADOW -> {
            drawGroundShadow(enemy.x, enemy.y, 34f, 0.36f)
            val sheet = when (enemy.kind) {
                EnemyKind.VERON -> atlas?.enemyVeron
                EnemyKind.SHARSHABIL -> if (enemy.isAlerted && enemy.fireCooldown < 0.28f) atlas?.enemySharshabil2 ?: atlas?.enemySharshabil else atlas?.enemySharshabil
                EnemyKind.MASKMAN -> if (abs(enemy.vx) < 10f) atlas?.enemyMaskmanElite ?: atlas?.enemyMaskman else atlas?.enemyMaskman
                EnemyKind.SHADOW -> when {
                    abs(enemy.vy) > 25f -> atlas?.enemyShadowJump
                    enemy.fireCooldown < 0.35f -> atlas?.enemyShadowAtk
                    abs(enemy.vx) > 10f -> atlas?.enemyShadowRun
                    else -> atlas?.enemyShadowAtk
                }
                else -> null
            }
            val hitFilter = if (isHit) {
                ColorFilter.tint(Color(0x88FF4757), androidx.compose.ui.graphics.BlendMode.SrcAtop)
            } else null
            if (sheet != null) {
                drawSpriteFrameFeetAnchored(
                    sheet = sheet,
                    frameIndex = (enemy.animTimer * 10f).toInt(),
                    feetX = enemy.x,
                    feetY = enemy.y,
                    targetHeightPx = 186f,
                    facingRight = enemy.facingRight,
                    sourceFacesLeft = false,
                    colorFilter = hitFilter
                )
            } else {
                drawRoundRect(
                    if (isHit) Color.White else CrimsonAlert,
                    Offset(enemy.x - 20f, enemy.y - 120f),
                    Size(40f, 120f),
                    CornerRadius(8f, 8f)
                )
            }
        }
    }

    // Enemy HP Bar & Nameplate
    val topH = when (enemy.kind) {
        EnemyKind.BOSS -> 168f
        EnemyKind.VERON, EnemyKind.SHARSHABIL, EnemyKind.MASKMAN, EnemyKind.SHADOW -> 178f
        else -> 134f
    }
    val barW = if (enemy.kind == EnemyKind.BOSS) 110f else 66f
    val ratio = (enemy.hp.toFloat() / enemy.maxHp.toFloat()).coerceIn(0f, 1f)
    drawRect(Color.Black.copy(alpha = 0.72f), Offset(enemy.x - barW / 2f, enemy.y - topH - 12f), Size(barW, 7f))
    drawRect(
        if (enemy.kind == EnemyKind.BOSS) CommandGold else CrimsonAlert,
        Offset(enemy.x - barW / 2f, enemy.y - topH - 12f),
        Size(barW * ratio, 7f)
    )
}

fun DrawScope.drawUndergroundTunnelsAndLights(
    worldWidth: Float,
    groundY: Float,
    tunnelCeilingY: Float,
    tunnelFloorY: Float,
    worldHeight: Float,
    slabs: List<PlatformRect>,
    groundColor: Color,
    accentColor: Color,
    animTimer: Float
) {
    // Subterranean bedrock cavity behind surface & tunnels
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0F172A), Color(0xFF090D16)),
            startY = groundY,
            endY = worldHeight + 120f
        ),
        topLeft = Offset(0f, groundY),
        size = Size(worldWidth, worldHeight - groundY + 120f)
    )

    // Tunnel reinforced background ribs
    var pillarX = 160f
    while (pillarX < worldWidth) {
        drawRect(
            color = Color(0xFF1E293B).copy(alpha = 0.42f),
            topLeft = Offset(pillarX, tunnelCeilingY),
            size = Size(26f, tunnelFloorY - tunnelCeilingY)
        )
        pillarX += 340f
    }

    // Hanging tactical tunnel ceiling lamps under each surface slab
    for (slab in slabs) {
        if (!slab.isGroundSlab || slab.destroyed) continue
        var lampX = slab.x + 160f
        while (lampX < slab.x + slab.w - 110f) {
            val flicker = 0.88f + 0.12f * sin(animTimer * 6f + lampX * 0.02f)
            drawRect(Color(0xFF334155), Offset(lampX - 18f, tunnelCeilingY), Size(36f, 8f))
            drawCircle(CyberCyan.copy(alpha = 0.85f * flicker), radius = 6f, center = Offset(lampX, tunnelCeilingY + 10f))
            val cone = Path().apply {
                moveTo(lampX - 12f, tunnelCeilingY + 10f)
                lineTo(lampX + 12f, tunnelCeilingY + 10f)
                lineTo(lampX + 95f, tunnelFloorY)
                lineTo(lampX - 95f, tunnelFloorY)
                close()
            }
            drawPath(
                path = cone,
                brush = Brush.verticalGradient(
                    colors = listOf(CyberCyan.copy(alpha = 0.14f * flicker), Color.Transparent),
                    startY = tunnelCeilingY + 10f,
                    endY = tunnelFloorY
                )
            )
            lampX += 340f
        }
    }

    // Surface ground slabs + shaft edge hazard trim
    for (slab in slabs) {
        if (!slab.isGroundSlab || slab.destroyed) continue
        drawRect(groundColor, Offset(slab.x, slab.y), Size(slab.w, slab.h))
        drawRect(accentColor.copy(alpha = 0.65f), Offset(slab.x, slab.y), Size(slab.w, 6f))
        drawRect(Color(0xFF334155), Offset(slab.x, slab.y + slab.h - 8f), Size(slab.w, 8f))
        // Yellow/black shaft hazard caps at slab ends facing shafts
        if (slab.x > 0f) {
            drawRect(CommandGold, Offset(slab.x, slab.y), Size(10f, slab.h))
        }
        if (slab.x + slab.w < worldWidth) {
            drawRect(CommandGold, Offset(slab.x + slab.w - 10f, slab.y), Size(10f, slab.h))
        }
    }

    // Underground tunnel floor bedrock slab
    drawRect(
        color = Color(0xFF1E2430),
        topLeft = Offset(0f, tunnelFloorY),
        size = Size(worldWidth, worldHeight - tunnelFloorY + 120f)
    )
    drawRect(
        color = CyberCyan.copy(alpha = 0.45f),
        topLeft = Offset(0f, tunnelFloorY),
        size = Size(worldWidth, 5f)
    )
}

fun DrawScope.drawEnvironmentBackdrops(
    mapId: String,
    worldWidth: Float,
    groundY: Float,
    accentColor: Color
) {
    val step = 620f
    var x = 180f
    while (x < worldWidth - 180f) {
        when (mapId) {
            "desert_battlefield", "abandoned_base" -> {
                // Tactical Watchtower & Armored Silhouette
                drawLine(Color(0xFF1E293B).copy(alpha = 0.52f), Offset(x, groundY), Offset(x + 18f, groundY - 210f), strokeWidth = 7f)
                drawLine(Color(0xFF1E293B).copy(alpha = 0.52f), Offset(x + 80f, groundY), Offset(x + 62f, groundY - 210f), strokeWidth = 7f)
                drawLine(Color(0xFF334155).copy(alpha = 0.4f), Offset(x + 10f, groundY - 95f), Offset(x + 70f, groundY - 95f), strokeWidth = 5f)
                drawRect(Color(0xFF1E293B).copy(alpha = 0.6f), Offset(x + 8f, groundY - 245f), Size(64f, 36f))
                drawRect(accentColor.copy(alpha = 0.45f), Offset(x + 14f, groundY - 232f), Size(52f, 8f))
                // Distant radar mast every 2nd tower
                drawLine(Color(0xFF475569).copy(alpha = 0.45f), Offset(x + 280f, groundY), Offset(x + 280f, groundY - 120f), strokeWidth = 5f)
                drawCircle(accentColor.copy(alpha = 0.35f), radius = 14f, center = Offset(x + 280f, groundY - 125f))
            }
            "dense_forest", "snow_zone" -> {
                // Tall Pine Silhouettes
                val treeCol = if (mapId == "snow_zone") Color(0xFF2B4C5E).copy(alpha = 0.48f) else Color(0xFF0D2818).copy(alpha = 0.55f)
                drawRect(Color(0xFF3E2723).copy(alpha = 0.55f), Offset(x + 22f, groundY - 56f), Size(16f, 56f))
                drawOval(treeCol, Offset(x - 16f, groundY - 180f), Size(92f, 130f))
                if (mapId == "snow_zone") {
                    drawOval(Color.White.copy(alpha = 0.3f), Offset(x - 4f, groundY - 182f), Size(68f, 32f))
                }
            }
            "industrial_city", "underground_lab", "underground_bunker" -> {
                // Industrial Fuel Silos & Pipes
                drawRoundRect(Color(0xFF1E293B).copy(alpha = 0.52f), Offset(x, groundY - 190f), Size(74f, 190f), CornerRadius(14f, 14f))
                drawRect(accentColor.copy(alpha = 0.35f), Offset(x + 8f, groundY - 140f), Size(58f, 12f))
                drawRect(Color(0xFF334155).copy(alpha = 0.45f), Offset(x + 74f, groundY - 150f), Size(140f, 14f))
            }
            else -> {
                // Castle / Dungeon / Volcanic Pillars & Brazier Glow
                drawRect(Color(0xFF1A1625).copy(alpha = 0.55f), Offset(x, groundY - 230f), Size(52f, 230f))
                drawRect(Color(0xFF2E263D).copy(alpha = 0.55f), Offset(x - 8f, groundY - 246f), Size(68f, 22f))
                drawCircle(accentColor.copy(alpha = 0.4f), radius = 12f, center = Offset(x + 26f, groundY - 160f))
            }
        }
        x += step
    }
}

fun DrawScope.drawTacticalLootPickup(
    atlas: SpriteAtlas,
    loot: LootPickup,
    animTimer: Float
) {
    if (loot.collected) return
    val bobY = loot.y + sin(loot.bobPhase) * 5f
    val beamColor = when (loot.type) {
        LootType.COIN -> CommandGold
        LootType.HEART -> SquadEmerald
        LootType.ARMOR, LootType.ENERGY_DRINK -> CyberCyan
        LootType.AMMO -> CommandGold
        LootType.WEAPON -> GameCatalog.weaponById(loot.weaponId).accentColor
    }
    // Vertical PUBG-style loot beacon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, beamColor.copy(alpha = 0.24f)),
            startY = bobY - 58f,
            endY = bobY + 14f
        ),
        topLeft = Offset(loot.x - 10f, bobY - 58f),
        size = Size(20f, 72f)
    )
    drawCircle(beamColor.copy(alpha = 0.18f + 0.06f * sin(animTimer * 5f)), radius = 22f, center = Offset(loot.x, bobY))

    when (loot.type) {
        LootType.COIN -> drawImage(
            atlas.coin.bitmap,
            dstOffset = androidx.compose.ui.unit.IntOffset((loot.x - 18f).toInt(), (bobY - 18f).toInt()),
            dstSize = androidx.compose.ui.unit.IntSize(36, 36),
            filterQuality = FilterQuality.High
        )
        LootType.HEART -> {
            val medSpec = atlas.medkitBox ?: atlas.heart
            val aspect = medSpec.width.toFloat() / medSpec.height.coerceAtLeast(1).toFloat()
            val h = 34f
            val w = (h * aspect).coerceIn(30f, 52f)
            drawImage(
                medSpec.bitmap,
                dstOffset = androidx.compose.ui.unit.IntOffset((loot.x - w / 2f).toInt(), (bobY - h / 2f).toInt()),
                dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                filterQuality = FilterQuality.High
            )
        }
        LootType.ARMOR -> {
            val helmetSpec = atlas.helmetCrimson
            if (helmetSpec != null) {
                val aspect = helmetSpec.width.toFloat() / helmetSpec.height.coerceAtLeast(1).toFloat()
                val h = 38f
                val w = h * aspect
                drawImage(
                    helmetSpec.bitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset((loot.x - w / 2f).toInt(), (bobY - h / 2f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                    filterQuality = FilterQuality.High
                )
            } else {
                drawCircle(CyberCyan, radius = 16f, center = Offset(loot.x, bobY))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 16f, center = Offset(loot.x, bobY), style = Stroke(width = 2.5f))
            }
        }
        LootType.ENERGY_DRINK -> {
            val fuelSpec = atlas.fuelCan
            if (fuelSpec != null) {
                val aspect = fuelSpec.width.toFloat() / fuelSpec.height.coerceAtLeast(1).toFloat()
                val h = 36f
                val w = h * aspect
                drawImage(
                    fuelSpec.bitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset((loot.x - w / 2f).toInt(), (bobY - h / 2f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                    filterQuality = FilterQuality.High
                )
            } else {
                drawRoundRect(
                    color = Color(0xFF0E7490),
                    topLeft = Offset(loot.x - 10f, bobY - 16f),
                    size = Size(20f, 32f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRect(CyberCyan, Offset(loot.x - 10f, bobY - 4f), Size(20f, 9f))
                drawRect(CommandGold, Offset(loot.x - 7f, bobY - 18f), Size(14f, 4f))
            }
        }
        LootType.AMMO -> {
            val ammoSpec = atlas.ammoSprite(loot.ammoBoxKey ?: "ammo_556")
            if (ammoSpec != null) {
                val aspect = ammoSpec.width.toFloat() / ammoSpec.height.coerceAtLeast(1).toFloat()
                val h = 32f
                val w = (h * aspect).coerceIn(28f, 64f)
                drawImage(
                    ammoSpec.bitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset((loot.x - w / 2f).toInt(), (bobY - h / 2f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                    filterQuality = FilterQuality.High
                )
            } else {
                drawRect(CommandGold, Offset(loot.x - 14f, bobY - 10f), Size(28f, 20f))
            }
        }
        LootType.WEAPON -> {
            val w = GameCatalog.weaponById(loot.weaponId)
            val wpnSpec = atlas.weaponSprite(w.id)
            if (wpnSpec != null) {
                val targetW = when (w.category) {
                    WeaponCategory.SNIPER, WeaponCategory.LMG -> 74f
                    WeaponCategory.PISTOL -> 44f
                    else -> 62f
                }
                val aspect = wpnSpec.height.toFloat() / wpnSpec.width.coerceAtLeast(1).toFloat()
                val targetH = (targetW * aspect).coerceIn(18f, 36f)
                withTransform({
                    translate(left = loot.x, top = bobY)
                    if (w.sourceFacesLeft) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawImage(
                        wpnSpec.bitmap,
                        dstOffset = androidx.compose.ui.unit.IntOffset((-targetW / 2f).toInt(), (-targetH / 2f).toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(targetW.toInt(), targetH.toInt()),
                        filterQuality = FilterQuality.High
                    )
                }
            } else {
                drawRoundRect(w.accentColor, Offset(loot.x - 22f, bobY - 8f), Size(44f, 16f), CornerRadius(4f, 4f))
            }
        }
    }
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
    isFlying: Boolean = false,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
    outfitId: String = "",
    hasGun: Boolean = true,
    isFiring: Boolean = false,
    deathProgress: Float = 0.85f
) {
    // Grounded elliptical shadow scaling with altitude
    val altitude = (groundY - feetY).coerceAtLeast(0f)
    val shadowScale = (1f - altitude / 420f).coerceIn(0.35f, 1f)
    val defeatFactor = if (animState == PlayerAnimState.DEFEAT) deathProgress.coerceIn(0.1f, 1f) else 0f
    drawGroundShadow(
        cx = feetX + (if (facingRight) -18f else 18f) * defeatFactor,
        groundY = if (onGround) feetY else groundY,
        radiusX = (38f + 22f * defeatFactor) * shadowScale,
        alpha = 0.36f * shadowScale
    )

    // Mini-Militia style tactical Jetpack mounted behind character (hidden when collapsed flat)
    val backDir = if (facingRight) -1f else 1f
    if (animState != PlayerAnimState.DEFEAT) {
        val jetOffsetY = when (animState) {
            PlayerAnimState.CRAWL -> -42f
            PlayerAnimState.CROUCH -> -68f
            else -> -96f
        }
        val jetX = feetX + backDir * 24f
        val jetY = feetY + jetOffsetY
        drawRoundRect(
            color = Color(0xFF1E293B).copy(alpha = alpha),
            topLeft = Offset(jetX - 9f, jetY - 16f),
            size = Size(18f, 34f),
            cornerRadius = CornerRadius(5f, 5f)
        )
        drawRect(
            color = CyberCyan.copy(alpha = 0.85f * alpha),
            topLeft = Offset(jetX - 5f, jetY - 10f),
            size = Size(10f, 18f)
        )
        if (isFlying) {
            val flameLen = 22f + abs(sin(animTimer * 36f)) * 18f
            drawOval(
                color = CyberCyan.copy(alpha = 0.88f),
                topLeft = Offset(jetX - 7f, jetY + 18f),
                size = Size(14f, flameLen)
            )
            drawOval(
                color = CommandGold.copy(alpha = 0.95f),
                topLeft = Offset(jetX - 4f, jetY + 18f),
                size = Size(8f, flameLen * 0.55f)
            )
        }
    }

    // Smooth 360° roll rotation when dodging, recoil flinch when HURT, or feet-pivoted collapse when DEFEAT
    val collapseDeg = if (animState == PlayerAnimState.DEFEAT) {
        (if (facingRight) -84f else 84f) * defeatFactor
    } else 0f
    val rollDeg = when {
        dodgeTimer > 0f -> {
            val progress = 1f - (dodgeTimer / 0.30f).coerceIn(0f, 1f)
            (if (facingRight) 360f else -360f) * progress
        }
        animState == PlayerAnimState.DEFEAT -> collapseDeg
        animState == PlayerAnimState.HURT -> if (facingRight) -11f else 11f
        else -> 0f
    }
    val pivotAtFeet = animState == PlayerAnimState.DEFEAT && dodgeTimer <= 0f

    val effectiveFilter = when {
        colorFilter != null -> colorFilter
        animState == PlayerAnimState.HURT -> ColorFilter.tint(Color(0x55FF3B30), androidx.compose.ui.graphics.BlendMode.SrcAtop)
        animState == PlayerAnimState.DEFEAT -> ColorFilter.tint(Color(0x440B0F19), androidx.compose.ui.graphics.BlendMode.SrcAtop)
        else -> null
    }
    val idleBreathScale = 1f + sin(animTimer * 3.4f) * 0.012f
    val defeatAlpha = if (animState == PlayerAnimState.DEFEAT) alpha * (1f - defeatFactor * 0.25f) else alpha

    if (characterId == CharacterId.SEDO) {
        val isMoving = abs(vx) > 20f
        // Keep body sheet clean whenever hasGun=true so drawHeldTacticalWeapon renders the single armed grip without duplicate guns!
        val (sheet, frameIdx) = when {
            isFlying -> atlas.sFly to (3 + ((animTimer * 10f).toInt() % 5))
            animState == PlayerAnimState.MELEE -> atlas.sMelee to (animTimer * 14f).toInt()
            animState == PlayerAnimState.DEFEAT -> atlas.sIdle to 0
            animState == PlayerAnimState.IDLE || animState == PlayerAnimState.VICTORY || animState == PlayerAnimState.HURT ->
                atlas.sIdle to ((animTimer * 3.2f).toInt() % atlas.sIdle.frames)
            animState == PlayerAnimState.RUN ->
                (if (abs(vx) < 225f) atlas.sWalk else atlas.sRun) to (animTimer * max(6.8f, abs(vx) / 23f)).toInt()
            animState == PlayerAnimState.SPRINT || animState == PlayerAnimState.DODGE_ROLL ->
                atlas.sRun to (animTimer * max(9f, abs(vx) / 19f)).toInt()
            animState == PlayerAnimState.JUMP -> {
                val f = when {
                    vy < -420f -> 0
                    vy < -180f -> 1
                    vy < -40f -> 2
                    else -> 3
                }
                atlas.sJump to f
            }
            animState == PlayerAnimState.FALL -> atlas.sFall to ((animTimer * 7f).toInt() % atlas.sFall.frames)
            animState == PlayerAnimState.CROUCH -> {
                val f = if (isMoving) 1 + ((animTimer * 5.5f).toInt() % 3) else 1
                atlas.sCrouch to f
            }
            else -> {
                val f = if (isMoving) 4 + ((animTimer * 7.5f).toInt() % 4) else 5
                atlas.sCrawl to f
            }
        }
        val scaleY = when {
            animState == PlayerAnimState.IDLE || animState == PlayerAnimState.VICTORY -> idleBreathScale
            else -> 1f
        }
        drawSpriteFrameFeetAnchored(
            sheet = sheet,
            frameIndex = frameIdx,
            feetX = feetX,
            feetY = feetY,
            targetHeightPx = 204f,
            facingRight = facingRight,
            sourceFacesLeft = false,
            alpha = defeatAlpha,
            scaleYFactor = scaleY,
            rotationDeg = rollDeg,
            pivotAtFeet = pivotAtFeet,
            colorFilter = effectiveFilter
        )
    } else {
        // MNO uses unified 360x360 right-facing sprite sheets matching SEDO across every combat stance
        val isMoving = abs(vx) > 20f
        val (sheet, frameIdx) = when {
            animState == PlayerAnimState.MELEE -> atlas.mnoFight to (animTimer * 14f).toInt()
            animState == PlayerAnimState.DEFEAT -> atlas.mnoIdle to 0
            animState == PlayerAnimState.IDLE || animState == PlayerAnimState.VICTORY || animState == PlayerAnimState.HURT ->
                atlas.mnoIdle to 0
            animState == PlayerAnimState.RUN ->
                (if (abs(vx) < 225f) atlas.mnoWalk else atlas.mnoRun) to (animTimer * max(6.8f, abs(vx) / 23f)).toInt()
            animState == PlayerAnimState.SPRINT || animState == PlayerAnimState.DODGE_ROLL ->
                atlas.mnoRun to (animTimer * max(9f, abs(vx) / 19f)).toInt()
            animState == PlayerAnimState.JUMP || animState == PlayerAnimState.FALL -> {
                val jf = when {
                    vy < -360f -> 1
                    vy < -140f -> 2
                    vy < 40f -> 4
                    vy < 260f -> 5
                    else -> 6
                }
                atlas.mnoJump to jf
            }
            animState == PlayerAnimState.CROUCH -> {
                val cf = if (isMoving) 1 + ((animTimer * 5.5f).toInt() % 3) else 1
                atlas.mnoCrouch to cf
            }
            else -> {
                val cf = if (isMoving) 1 + ((animTimer * 7f).toInt() % 3) else 2
                atlas.mnoCrouch to cf
            }
        }
        val scaleY = when {
            animState == PlayerAnimState.CRAWL -> 0.68f
            animState == PlayerAnimState.IDLE || animState == PlayerAnimState.VICTORY -> idleBreathScale
            else -> 1f
        }
        val effectiveRot = if (animState == PlayerAnimState.CRAWL && rollDeg == 0f) {
            if (facingRight) 10f else -10f
        } else rollDeg
        drawSpriteFrameFeetAnchored(
            sheet = sheet,
            frameIndex = frameIdx,
            feetX = feetX,
            feetY = feetY,
            targetHeightPx = 204f,
            facingRight = facingRight,
            sourceFacesLeft = false,
            alpha = defeatAlpha,
            scaleYFactor = scaleY,
            rotationDeg = effectiveRot,
            pivotAtFeet = pivotAtFeet,
            colorFilter = effectiveFilter
        )
    }

    // Synchronized custom outfit overlay rendered accurately on both local & remote characters
    if (outfitId.isNotBlank() && dodgeTimer <= 0f) {
        withTransform({
            if (collapseDeg != 0f) {
                rotate(degrees = collapseDeg, pivot = Offset(feetX, feetY))
            }
        }) {
            drawOutfitVisualLayer(
                atlas = atlas,
                outfitId = outfitId,
                characterId = characterId,
                animState = animState,
                animTimer = animTimer,
                vx = vx,
                feetX = feetX,
                feetY = feetY,
                facingRight = facingRight,
                alpha = defeatAlpha
            )
        }
    }
}

private fun DrawScope.drawOutfitVisualLayer(
    atlas: SpriteAtlas,
    outfitId: String,
    characterId: CharacterId,
    animState: PlayerAnimState,
    animTimer: Float,
    vx: Float,
    feetX: Float,
    feetY: Float,
    facingRight: Boolean,
    alpha: Float
) {
    if (animState == PlayerAnimState.CRAWL) return
    val stanceScaleY = if (animState == PlayerAnimState.CROUCH) 0.74f else 1f
    val charScale = if (characterId == CharacterId.MNO) 0.94f else 1f
    val dir = if (facingRight) 1f else -1f

    // Real extracted outfit sprite overlay aligned proportionally to character torso/legs
    val outfitSpec = atlas.outfitSprite(outfitId)
    if (outfitSpec != null) {
        val isJacketOnly = outfitId.startsWith("outfit_mno_jacket_") || outfitId == "outfit_mno_hoodie_purple"
        val isMoving = abs(vx) > 20f
        val walkBob = if (isMoving) sin(animTimer * 12f) * 2.2f else sin(animTimer * 3.4f) * 1.1f
        val leanDeg = if (isMoving) dir * 3.2f else 0f

        val targetH = if (isJacketOnly) {
            70f * stanceScaleY * charScale
        } else {
            132f * stanceScaleY * charScale
        }
        val aspect = outfitSpec.width.toFloat() / outfitSpec.height.coerceAtLeast(1).toFloat()
        val maxW = if (isJacketOnly) 76f * charScale else 84f * charScale
        val targetW = (targetH * aspect).coerceIn(38f * charScale, maxW)

        val dstTopY = if (isJacketOnly) {
            feetY - 129f * stanceScaleY * charScale + walkBob
        } else {
            feetY - 134f * stanceScaleY * charScale + walkBob
        }
        val centerX = feetX + dir * 2f

        withTransform({
            translate(left = centerX, top = dstTopY + targetH * 0.5f)
            if (leanDeg != 0f) {
                rotate(degrees = leanDeg, pivot = Offset.Zero)
            }
            if (!facingRight) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
            }
        }) {
            drawImage(
                image = outfitSpec.bitmap,
                dstOffset = androidx.compose.ui.unit.IntOffset((-targetW / 2f).toInt(), (-targetH / 2f).toInt()),
                dstSize = androidx.compose.ui.unit.IntSize(targetW.toInt().coerceAtLeast(1), targetH.toInt().coerceAtLeast(1)),
                alpha = 0.96f * alpha,
                filterQuality = FilterQuality.High
            )
        }
        return
    }

    val torsoW = 42f * charScale
    val torsoH = 44f * stanceScaleY * charScale
    val torsoTopY = feetY - 106f * stanceScaleY * charScale

    when (outfitId) {
        "sedo_crimson_ops", "mno_crimson_ops" -> {
            // Red Military Uniform: Crimson armored tunic + Gold shoulder chevrons + Tactical belt + Red beret accent
            drawRoundRect(
                color = Color(0xFFB91C1C).copy(alpha = 0.86f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            // Gold chest chevron & collar trim
            drawRect(
                color = CommandGold.copy(alpha = 0.95f * alpha),
                topLeft = Offset(feetX - torsoW * 0.42f, torsoTopY + 5f),
                size = Size(torsoW * 0.84f, 5f)
            )
            drawRect(
                color = Color(0xFF1F2937).copy(alpha = 0.9f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY + torsoH - 8f),
                size = Size(torsoW, 7f)
            )
            drawRect(
                color = CommandGold.copy(alpha = 0.95f * alpha),
                topLeft = Offset(feetX - 5f, torsoTopY + torsoH - 8f),
                size = Size(10f, 7f)
            )
            // Crimson military cap / beret emblem
            val hatY = feetY - 156f * stanceScaleY * charScale
            drawRoundRect(
                color = Color(0xFFDC2626).copy(alpha = 0.88f * alpha),
                topLeft = Offset(feetX - 18f * charScale, hatY),
                size = Size(36f * charScale, 10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(CommandGold.copy(alpha = alpha), radius = 3.5f, center = Offset(feetX + dir * 7f, hatY + 5f))
        }

        "outfit_red_shirt" -> {
            // Crisp Red Combat Shirt with collar & button placket
            drawRoundRect(
                color = Color(0xFFEF4444).copy(alpha = 0.88f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRect(
                color = Color(0xFF991B1B).copy(alpha = 0.85f * alpha),
                topLeft = Offset(feetX - 3f + dir * 2f, torsoTopY + 2f),
                size = Size(6f, torsoH - 4f)
            )
            // Pocket flaps
            drawRect(
                color = Color(0xFFFCA5A5).copy(alpha = 0.85f * alpha),
                topLeft = Offset(feetX - torsoW * 0.36f, torsoTopY + 11f),
                size = Size(10f, 5f)
            )
            drawRect(
                color = Color(0xFFFCA5A5).copy(alpha = 0.85f * alpha),
                topLeft = Offset(feetX + torsoW * 0.14f, torsoTopY + 11f),
                size = Size(10f, 5f)
            )
        }

        "outfit_red_pajama" -> {
            // Matching Red Pajama Set: Crimson pajama shirt + coordinated striped red pajama pants
            val pantsTopY = torsoTopY + torsoH - 2f
            val pantsH = (feetY - pantsTopY - 8f).coerceAtLeast(18f)
            drawRoundRect(
                color = Color(0xFFE11D48).copy(alpha = 0.86f * alpha),
                topLeft = Offset(feetX - torsoW * 0.44f, pantsTopY),
                size = Size(torsoW * 0.88f, pantsH),
                cornerRadius = CornerRadius(5f, 5f)
            )
            // Cozy vertical white pajama stripes on trousers
            drawRect(
                color = Color.White.copy(alpha = 0.55f * alpha),
                topLeft = Offset(feetX - torsoW * 0.25f, pantsTopY + 3f),
                size = Size(3f, pantsH - 6f)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.55f * alpha),
                topLeft = Offset(feetX + torsoW * 0.18f, pantsTopY + 3f),
                size = Size(3f, pantsH - 6f)
            )
            // Matching Red Pajama Shirt top
            drawRoundRect(
                color = Color(0xFFDC2626).copy(alpha = 0.88f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            // Crisp white piping collar & buttons
            drawRect(
                color = Color.White.copy(alpha = 0.82f * alpha),
                topLeft = Offset(feetX - torsoW * 0.38f, torsoTopY),
                size = Size(torsoW * 0.76f, 4f)
            )
            drawCircle(Color.White.copy(alpha = 0.9f * alpha), radius = 2.5f, center = Offset(feetX + dir * 2f, torsoTopY + 14f))
            drawCircle(Color.White.copy(alpha = 0.9f * alpha), radius = 2.5f, center = Offset(feetX + dir * 2f, torsoTopY + 26f))
        }

        "sedo_stealth_black" -> {
            drawRoundRect(
                color = Color(0xFF111827).copy(alpha = 0.82f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRect(
                color = CyberCyan.copy(alpha = 0.72f * alpha),
                topLeft = Offset(feetX - torsoW * 0.35f, torsoTopY + 10f),
                size = Size(torsoW * 0.70f, 4f)
            )
        }

        "sedo_arctic_wolf", "mno_cyber_valkyrie" -> {
            val accent = CyberCyan.copy(alpha = 0.85f * alpha)
            drawRoundRect(
                color = Color(0xFFE0F2FE).copy(alpha = 0.65f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRoundRect(
                color = accent,
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f),
                style = Stroke(width = 3f)
            )
        }

        "sedo_crimson_guard", "mno_royal_ivory" -> {
            val plateCol = if (outfitId == "sedo_crimson_guard") CrimsonAlert else CommandGold
            drawRoundRect(
                color = plateCol.copy(alpha = 0.65f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRoundRect(
                color = CommandGold.copy(alpha = 0.92f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f),
                style = Stroke(width = 3.2f)
            )
        }

        "mno_emerald_sage" -> {
            drawRoundRect(
                color = SquadEmerald.copy(alpha = 0.62f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
        }

        "outfit_tactical_cadet" -> {
            drawRoundRect(
                color = Color(0xFF0F2942).copy(alpha = 0.84f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f)
            )
            drawRect(
                color = CyberCyan.copy(alpha = 0.88f * alpha),
                topLeft = Offset(feetX - torsoW * 0.40f, torsoTopY + 7f),
                size = Size(torsoW * 0.80f, 4.5f)
            )
            drawRoundRect(
                color = CommandGold.copy(alpha = 0.72f * alpha),
                topLeft = Offset(feetX - torsoW / 2f, torsoTopY),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(7f, 7f),
                style = Stroke(width = 2.2f)
            )
        }
    }
}

fun DrawScope.drawHeldTacticalWeapon(
    weapon: WeaponDef,
    weaponSkinId: String,
    shoulderX: Float,
    shoulderY: Float,
    aimAngle: Float,
    recoilOffset: Float,
    muzzleFlashActive: Boolean,
    atlas: SpriteAtlas? = null,
    characterId: CharacterId = CharacterId.SEDO,
    isCombatAiming: Boolean = true,
    isReloading: Boolean = false,
    reloadProgress: Float = 0f,
    adsActive: Boolean = false
) {
    val skinAccent = when (weaponSkinId) {
        "obsidian_carbon" -> Color(0xFF64748B)
        "crimson_dragon" -> CrimsonAlert
        "arctic_ice" -> CyberCyan
        "cyber_emerald" -> SquadEmerald
        "plasma_violet" -> Color(0xFFA855F7)
        "dragon_gold_alloy" -> Color(0xFFFFD166)
        else -> weapon.accentColor
    }
    val sleeveCol = if (characterId == CharacterId.MNO) Color(0xFF282034) else Color(0xFF1E293B)
    val gloveCol = Color(0xFF111827)
    val effectiveAimAngle = if (isCombatAiming) aimAngle else aimAngle + 0.16f
    val facingLeft = cos(effectiveAimAngle) < 0f
    val reloadTiltDeg = if (isReloading) {
        val phase = sin(reloadProgress.coerceIn(0f, 1f) * PI.toFloat())
        (if (facingLeft) 28f else -28f) * phase
    } else 0f
    val aimDeg = effectiveAimAngle * 180f / PI.toFloat() + reloadTiltDeg
    // Offset joint slightly forward so weapon stock tucks into shoulder cleanly; tuck closer during ADS
    val adsPull = if (adsActive) 2f else 0f
    val jointX = shoulderX + (if (facingLeft) -4f + adsPull else 4f - adsPull)
    val jointY = shoulderY + (if (characterId == CharacterId.MNO) 2f else 0f) - (if (adsActive) 2f else 0f)
    val pivot = Offset(jointX, jointY)
    val wpnSpec = atlas?.weaponSprite(weapon.id)

    withTransform({
        rotate(degrees = aimDeg, pivot = pivot)
        if (facingLeft) {
            scale(scaleX = 1f, scaleY = -1f, pivot = pivot)
        }
    }) {
        // Forearm connecting shoulder joint directly into weapon grip
        val gripX = jointX + if (weapon.category == WeaponCategory.PISTOL || weapon.isMelee) 22f else 17f - recoilOffset * 0.5f
        val gripY = jointY + 5f
        drawLine(
            color = sleeveCol,
            start = Offset(jointX - 3f, jointY + 1f),
            end = Offset(gripX - 3f, gripY),
            strokeWidth = 9.5f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )

        val startX = when {
            weapon.category == WeaponCategory.PISTOL -> jointX + 8f - recoilOffset
            weapon.isMelee -> jointX + 10f - recoilOffset
            else -> jointX - 3f - recoilOffset
        }

        if (wpnSpec != null) {
            val drawW = when (weapon.category) {
                WeaponCategory.SNIPER, WeaponCategory.LMG -> 86f
                WeaponCategory.ASSAULT_RIFLE, WeaponCategory.SHOTGUN -> 74f
                WeaponCategory.SMG, WeaponCategory.EXPLOSIVE -> 60f
                WeaponCategory.MELEE -> 52f
                WeaponCategory.PISTOL -> 40f
            }
            val aspect = wpnSpec.height.toFloat() / wpnSpec.width.coerceAtLeast(1).toFloat()
            val drawH = (drawW * aspect).coerceIn(17f, 38f)
            val tintFilter = if (weaponSkinId != "desert_gold") {
                ColorFilter.tint(skinAccent.copy(alpha = 0.25f), androidx.compose.ui.graphics.BlendMode.SrcAtop)
            } else null

            withTransform({
                if (weapon.sourceFacesLeft) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(startX + drawW * 0.45f, jointY))
                }
            }) {
                drawImage(
                    image = wpnSpec.bitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(startX.toInt(), (jointY - drawH * 0.50f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(drawW.toInt(), drawH.toInt()),
                    colorFilter = tintFilter,
                    filterQuality = FilterQuality.High
                )
            }

            // Gloved primary trigger hand & secondary support hand (drops toward mag well during reload)
            drawCircle(gloveCol, radius = 5.2f, center = Offset(gripX, gripY))
            drawCircle(skinAccent.copy(alpha = 0.7f), radius = 5.2f, center = Offset(gripX, gripY), style = Stroke(width = 1.4f))
            if (!weapon.isMelee && weapon.category != WeaponCategory.PISTOL) {
                val reloadDrop = if (isReloading) sin(reloadProgress.coerceIn(0f, 1f) * PI.toFloat()) * 13f else 0f
                val foreHandX = startX + drawW * (if (isReloading) 0.42f else 0.56f)
                val foreHandY = jointY + 4f + reloadDrop
                drawLine(
                    color = sleeveCol,
                    start = Offset(jointX + 2f, jointY + 4f),
                    end = Offset(foreHandX - 2f, foreHandY),
                    strokeWidth = 7.5f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                drawCircle(gloveCol, radius = 4.6f, center = Offset(foreHandX, foreHandY))
            }

            if (muzzleFlashActive && !weapon.isMelee) {
                val mx = startX + drawW + 4f
                drawCircle(Color(0xFFFFF3B0), radius = 15f, center = Offset(mx, jointY - 2f))
                drawCircle(CommandGold, radius = 8f, center = Offset(mx + 8f, jointY - 2f))
            }
        } else if (weapon.isMelee) {
            drawRect(Color(0xFF1E293B), Offset(startX, jointY - 4f), Size(20f, 8f))
            drawRect(skinAccent, Offset(startX + 20f, jointY - 5f), Size(38f, 10f))
            drawCircle(gloveCol, radius = 5f, center = Offset(gripX, gripY))
        } else {
            val len = when (weapon.category) {
                WeaponCategory.SNIPER -> 74f
                WeaponCategory.LMG -> 66f
                WeaponCategory.PISTOL -> 36f
                else -> 58f
            }
            drawRect(Color(0xFF111827), Offset(startX, jointY - 6.5f), Size(len * 0.58f, 13f))
            drawRect(skinAccent, Offset(startX + 6f, jointY - 4f), Size(len * 0.45f, 5.5f))
            drawRect(Color(0xFF64748B), Offset(startX + len * 0.58f, jointY - 4f), Size(len * 0.42f, 6.5f))
            drawRect(Color(0xFF334155), Offset(startX + 22f, jointY + 5f), Size(8f, 13f))
            drawCircle(gloveCol, radius = 5f, center = Offset(gripX, gripY))
            if (weapon.category == WeaponCategory.SNIPER || weapon.category == WeaponCategory.ASSAULT_RIFLE) {
                drawRect(Color(0xFF0F172A), Offset(startX + 16f, jointY - 13f), Size(18f, 6.5f))
                drawCircle(CyberCyan, radius = 2.4f, center = Offset(startX + 33f, jointY - 10f))
            }
            if (muzzleFlashActive) {
                val mx = startX + len + 6f
                drawCircle(Color(0xFFFFF3B0), radius = 15f, center = Offset(mx, jointY))
                drawCircle(CommandGold, radius = 8f, center = Offset(mx + 8f, jointY))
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
        canvas.drawText(rp.callsign, rp.x, rp.y - 196f, nameplatePaint)
    }
}
