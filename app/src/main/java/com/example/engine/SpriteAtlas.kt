package com.example.engine

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class SpriteSheetSpec(
    val key: String,
    val file: String,
    val width: Int,
    val height: Int,
    val frames: Int,
    val frameWidth: Int,
    val frameHeight: Int,
    val bitmap: ImageBitmap
)

/**
 * Loads sprites.json and all uploaded SEDO, MNO, Coin, Heart, Background, and UI PNG/WebP assets
 * from app/src/main/assets/game/.
 */
class SpriteAtlas private constructor(
    val sheets: Map<String, SpriteSheetSpec>
) {
    val sIdle: SpriteSheetSpec get() = sheets.getValue("s_idle")
    val sWalk: SpriteSheetSpec get() = sheets["s_walk"] ?: sRun
    val sRun: SpriteSheetSpec get() = sheets.getValue("s_run")
    val sJump: SpriteSheetSpec get() = sheets.getValue("s_jump")
    val sCrouch: SpriteSheetSpec get() = sheets.getValue("s_crouch")
    val sFall: SpriteSheetSpec get() = sheets.getValue("s_fall")
    val sCrawl: SpriteSheetSpec get() = sheets.getValue("s_crawl")
    val sFly: SpriteSheetSpec get() = sheets["s_fly"] ?: sJump
    val sGun: SpriteSheetSpec get() = sheets["s_gun"] ?: sRun
    val sRifle: SpriteSheetSpec get() = sheets["s_rifle"] ?: sGun
    val sMelee: SpriteSheetSpec get() = sheets["s_melee"] ?: sRun
    val sParachute: SpriteSheetSpec get() = sheets["s_parachute"] ?: sFall

    val m0: SpriteSheetSpec get() = sheets.getValue("m0")
    val m1: SpriteSheetSpec get() = sheets.getValue("m1")
    val m2: SpriteSheetSpec get() = sheets.getValue("m2")
    val mnoSeq: SpriteSheetSpec get() = sheets.getValue("mno_seq")

    val mnoIdle: SpriteSheetSpec get() = sheets["mno_idle"] ?: m0
    val mnoWalk: SpriteSheetSpec get() = sheets["mno_walk"] ?: mnoRun
    val mnoRun: SpriteSheetSpec get() = sheets["mno_run"] ?: m1
    val mnoJump: SpriteSheetSpec get() = sheets["mno_jump"] ?: mnoRun
    val mnoCrouch: SpriteSheetSpec get() = sheets["mno_crouch"] ?: mnoIdle
    val mnoFight: SpriteSheetSpec get() = sheets["mno_fight"] ?: mnoRun
    val mnoGun: SpriteSheetSpec get() = sheets["mno_gun"] ?: mnoRun

    val enemyVeron: SpriteSheetSpec? get() = sheets["enemy_veron"]
    val enemySharshabil: SpriteSheetSpec? get() = sheets["enemy_sharshabil"]
    val enemySharshabil2: SpriteSheetSpec? get() = sheets["enemy_sharshabil_2"]
    val enemyMaskman: SpriteSheetSpec? get() = sheets["enemy_maskman"]
    val enemyMaskmanElite: SpriteSheetSpec? get() = sheets["enemy_maskman_elite"]
    val enemyShadowAtk: SpriteSheetSpec? get() = sheets["enemy_shadow_atk"]
    val enemyShadowRun: SpriteSheetSpec? get() = sheets["enemy_shadow_run"]
    val enemyShadowJump: SpriteSheetSpec? get() = sheets["enemy_shadow_jump"]

    val sedoBig: SpriteSheetSpec get() = sheets.getValue("sedo_big")
    val mnoBig: SpriteSheetSpec get() = sheets.getValue("mno_big")

    val coin: SpriteSheetSpec get() = sheets.getValue("coin")
    val heart: SpriteSheetSpec get() = sheets.getValue("heart")
    val bg: SpriteSheetSpec get() = sheets.getValue("bg")
    val bgFull: SpriteSheetSpec get() = sheets.getValue("bgfull")

    val uiHeart: SpriteSheetSpec get() = sheets.getValue("ui_heart")
    val uiHeartEmpty: SpriteSheetSpec get() = sheets.getValue("ui_heart0")
    val uiCoin: SpriteSheetSpec get() = sheets.getValue("ui_coin")
    val uiStar: SpriteSheetSpec get() = sheets.getValue("ui_star")
    val uiPause: SpriteSheetSpec get() = sheets.getValue("ui_pause")
    val uiLeft: SpriteSheetSpec get() = sheets.getValue("ui_left")
    val uiRight: SpriteSheetSpec get() = sheets.getValue("ui_right")
    val uiUp: SpriteSheetSpec get() = sheets.getValue("ui_up")
    val uiBar: SpriteSheetSpec get() = sheets.getValue("ui_bar")

    val grenadeOlive: SpriteSheetSpec? get() = sheets["gear_grenade_olive"]
    val helmetCrimson: SpriteSheetSpec? get() = sheets["gear_helmet_crimson"]
    val medkitBox: SpriteSheetSpec? get() = sheets["gear_medkit"]
    val fuelCan: SpriteSheetSpec? get() = sheets["gear_fuel"]

    // Tactical HUD Controls (extracted cleanly from HUD sprite sheet)
    val hudJoyBase: SpriteSheetSpec? get() = sheets["hud_joy_base"]
    val hudJoyKnob: SpriteSheetSpec? get() = sheets["hud_joy_knob"]
    val hudSprint: SpriteSheetSpec? get() = sheets["hud_sprint"]
    val hudSprintChevrons: SpriteSheetSpec? get() = sheets["hud_sprint_chevrons"]
    val hudProne: SpriteSheetSpec? get() = sheets["hud_prone"]
    val hudCrouch: SpriteSheetSpec? get() = sheets["hud_crouch"]
    val hudBackpack: SpriteSheetSpec? get() = sheets["hud_backpack"]
    val hudMedkit: SpriteSheetSpec? get() = sheets["hud_medkit"]
    val hudGrenade: SpriteSheetSpec? get() = sheets["hud_grenade"]
    val hudFire: SpriteSheetSpec? get() = sheets["hud_fire"]
    val hudAim: SpriteSheetSpec? get() = sheets["hud_aim"]
    val hudScope6x: SpriteSheetSpec? get() = sheets["hud_scope_6x"]
    val hudJump: SpriteSheetSpec? get() = sheets["hud_jump"]
    val hudSettings: SpriteSheetSpec? get() = sheets["hud_settings"]
    val hudSpeaker: SpriteSheetSpec? get() = sheets["hud_speaker"]
    val hudMic: SpriteSheetSpec? get() = sheets["hud_mic"]

    fun spriteOrNull(key: String): SpriteSheetSpec? = sheets[key]
    fun weaponSprite(weaponId: String): SpriteSheetSpec? = sheets["wpn_$weaponId"]
    fun ammoSprite(ammoBoxKey: String): SpriteSheetSpec? = sheets[ammoBoxKey]
    fun outfitSprite(outfitId: String): SpriteSheetSpec? = sheets[outfitId]

    companion object {
        @Volatile private var cached: SpriteAtlas? = null

        fun cachedOrNull(): SpriteAtlas? = cached

        suspend fun loadAsync(context: Context): SpriteAtlas = withContext(Dispatchers.IO) {
            load(context)
        }

        fun load(context: Context): SpriteAtlas {
            cached?.let { return it }
            synchronized(this) {
                cached?.let { return it }
                val assetManager = context.applicationContext.assets
                val jsonText = assetManager.open("game/sprites.json").bufferedReader().use { it.readText() }
                val root = JSONObject(jsonText)
                val map = mutableMapOf<String, SpriteSheetSpec>()
                val decodeOpts = BitmapFactory.Options().apply {
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                    inScaled = false
                }
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.getJSONObject(key)
                    val file = obj.getString("file")
                    val width = obj.getInt("width")
                    val height = obj.getInt("height")
                    val frames = obj.optInt("frames", 1)
                    val frameW = obj.optInt("frameWidth", width)
                    val frameH = obj.optInt("frameHeight", height)
                    val bmp = assetManager.open("game/$file").use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)!!.asImageBitmap()
                    }
                    map[key] = SpriteSheetSpec(
                        key = key,
                        file = file,
                        width = width,
                        height = height,
                        frames = frames,
                        frameWidth = frameW,
                        frameHeight = frameH,
                        bitmap = bmp
                    )
                }
                return SpriteAtlas(map).also { cached = it }
            }
        }
    }
}

/**
 * Draws a horizontal sprite sheet frame anchored at feet bottom-center (feetX, feetY),
 * matching README.txt scaling, horizontal flip, stance scaling, and roll rotation.
 */
fun DrawScope.drawSpriteFrameFeetAnchored(
    sheet: SpriteSheetSpec,
    frameIndex: Int,
    feetX: Float,
    feetY: Float,
    targetHeightPx: Float,
    facingRight: Boolean,
    sourceFacesLeft: Boolean = false,
    alpha: Float = 1f,
    scaleXFactor: Float = 1f,
    scaleYFactor: Float = 1f,
    rotationDeg: Float = 0f,
    pivotAtFeet: Boolean = false,
    colorFilter: ColorFilter? = null
) {
    val safeFrame = ((frameIndex % sheet.frames) + sheet.frames) % sheet.frames
    val srcX = safeFrame * sheet.frameWidth
    val aspect = sheet.frameWidth.toFloat() / sheet.frameHeight.toFloat()
    val drawH = targetHeightPx * scaleYFactor
    val drawW = targetHeightPx * aspect * scaleXFactor
    val shouldFlipX = if (sourceFacesLeft) facingRight else !facingRight

    withTransform({
        translate(left = feetX, top = feetY)
        if (rotationDeg != 0f) {
            rotate(
                degrees = rotationDeg,
                pivot = androidx.compose.ui.geometry.Offset(0f, if (pivotAtFeet) 0f else -drawH * 0.5f)
            )
        }
        if (shouldFlipX) {
            scale(scaleX = -1f, scaleY = 1f, pivot = androidx.compose.ui.geometry.Offset.Zero)
        }
    }) {
        drawImage(
            image = sheet.bitmap,
            srcOffset = IntOffset(srcX, 0),
            srcSize = IntSize(sheet.frameWidth, sheet.frameHeight),
            dstOffset = IntOffset((-drawW / 2f).toInt(), (-drawH).toInt()),
            dstSize = IntSize(drawW.toInt().coerceAtLeast(1), drawH.toInt().coerceAtLeast(1)),
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.High
        )
    }
}
