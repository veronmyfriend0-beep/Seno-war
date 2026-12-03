package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.data.GraphicsQuality
import com.example.model.CharacterId
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.MapEnvironment
import com.example.model.RoomEvent
import com.example.model.RoomPlayer
import com.example.model.WeaponCategory
import com.example.model.WeaponDef
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class PlayerAnimState {
    IDLE, RUN, SPRINT, JUMP, FALL, CROUCH, CRAWL, DODGE_ROLL, MELEE, HURT, VICTORY, DEFEAT
}

data class PlatformRect(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isSecretWall: Boolean = false,
    val isCover: Boolean = false,
    val isGroundSlab: Boolean = false,
    var hp: Int = 9999,
    var destroyed: Boolean = false
)

enum class LootType { COIN, HEART, ARMOR, AMMO, WEAPON, ENERGY_DRINK }

data class DestructibleProp(
    val id: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    var hp: Int,
    val maxHp: Int,
    val isExplosiveBarrel: Boolean,
    val dropType: LootType = LootType.COIN,
    var destroyed: Boolean = false
)

data class LootPickup(
    val id: Int,
    var x: Float,
    var y: Float,
    val type: LootType,
    val weaponId: String = "kestrel_ar",
    val ammoBoxKey: String? = null,
    val amount: Int = 25,
    var collected: Boolean = false,
    var bobPhase: Float = 0f
)

data class Projectile(
    val id: Int,
    val ownerId: String,
    val fromPlayer: Boolean,
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    var vx: Float,
    var vy: Float,
    val damage: Int,
    val critMultiplier: Float,
    val isExplosive: Boolean,
    val isGrenade: Boolean = false,
    val blastRadius: Float = 0f,
    var fuseSec: Float = 2.0f,
    val color: Color,
    var lifeSec: Float = 2.2f,
    var alive: Boolean = true,
    val isVisualOnly: Boolean = false
)

data class SmoothedRemoteState(
    val playerUid: String,
    var callsign: String,
    var characterId: String,
    var outfitId: String,
    var weaponSkinId: String = "desert_gold",
    var team: String,
    var online: Boolean = true,
    var x: Float,
    var y: Float,
    var targetX: Float,
    var targetY: Float,
    var vx: Float,
    var vy: Float,
    var aimAngle: Float,
    var targetAimAngle: Float = aimAngle,
    var animState: String,
    var facingRight: Boolean,
    var hp: Long,
    var kills: Long = 0L,
    var alive: Boolean,
    var weaponId: String
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    val gravity: Float = 0f,
    val bounceGround: Boolean = false
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float = 0.9f
)

enum class EnemyKind { SENTINEL, DRONE, TURRET, BOSS, TARGET_DUMMY, VERON, SHARSHABIL, MASKMAN, SHADOW }

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    val name: String,
    var x: Float,
    var y: Float,
    val homeX: Float = x,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    var facingRight: Boolean = false,
    var aimAngle: Float = PI.toFloat(),
    var fireCooldown: Float = 1.2f,
    var animTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var isAlerted: Boolean = false,
    var alive: Boolean = true
)

data class PlayerInputState(
    val moveX: Float = 0f,
    val jumpPressed: Boolean = false,
    val jetpackHeld: Boolean = false,
    val flyUpHeld: Boolean = false,
    val crouchToggled: Boolean = false,
    val crawlToggled: Boolean = false,
    val sprintHeld: Boolean = false,
    val aimAngle: Float = 0f,
    val firing: Boolean = false,
    val dodgeTrigger: Boolean = false,
    val reloadTrigger: Boolean = false,
    val meleeTrigger: Boolean = false,
    val grenadeTrigger: Boolean = false,
    val healTrigger: Boolean = false,
    val drinkTrigger: Boolean = false,
    val switchWeaponTrigger: Boolean = false,
    val selectWeaponSlot: Int? = null,
    val resetRangeTrigger: Boolean = false,
    val adsActive: Boolean = false,
    val interactTrigger: Boolean = false
)

data class MatchSummary(
    val outcome: String,
    val kills: Int,
    val deaths: Int,
    val damageDealt: Int,
    val coinsEarned: Int,
    val xpEarned: Int,
    val durationSeconds: Int,
    val dungeonStage: Int?
)

class CombatWorld(
    val mode: GameModeId,
    val map: MapEnvironment,
    val characterId: CharacterId,
    val outfitId: String,
    val weaponSkinId: String,
    val dungeonStageNumber: Int?,
    val isFiringRange: Boolean,
    val isOnlineRoom: Boolean,
    val roomId: String?,
    val localUid: String,
    private val audio: SenoAudioEngine,
    var graphicsQuality: GraphicsQuality,
    var bloodVfxIntensity: Float,
    equippedWeaponIds: List<String> = GameCatalog.starterWeapons
) {
    val worldWidth = 4600f
    val worldHeight = 1220f
    val skyCeilingY = 80f
    val groundY = 800f
    val tunnelCeilingY = 840f
    val tunnelFloorY = 1080f

    // Player physics & combat state
    var playerX = 320f
    var playerY = groundY
    var playerVx = 0f
    var playerVy = 0f
    var onGround = true
    var isFlying = false
    var jetFuel = 100f
    val maxJetFuel = 100f
    var facingRight = true
    var aimAngle = 0f
    var animState = PlayerAnimState.IDLE
    var animTimer = 0f

    var hp = 100
    val maxHp = 100
    var visualHpTrail = 100f
    var boostEnergy = 0f
    val maxBoostEnergy = 100f
    private var healthRegenAccum = 0f
    var armor = 50
    val maxArmor = 100
    var medkits = 3
    var energyDrinks = 2
    var grenades = 3
    var dodgeCooldown = 0f
    var dodgeTimer = 0f
    var dodgeDir = 1f
    var meleeTimer = 0f
    var hurtTimer = 0f
    var lastDamageDirX = 0f
    var invulnTimer = 0f
    var hitFlashTimer = 0f

    val loadout: MutableList<WeaponDef> = equippedWeaponIds
        .map { GameCatalog.weaponById(it) }
        .distinctBy { it.id }
        .ifEmpty { GameCatalog.starterWeapons.map { GameCatalog.weaponById(it) } }
        .toMutableList()
    var activeWeaponIdx = 0
    val activeWeapon: WeaponDef get() = loadout[activeWeaponIdx]
    val magAmmo = mutableMapOf<String, Int>()
    val reserveAmmo = mutableMapOf<String, Int>()
    var reloadTimer = 0f
    var reloadTotalSec = 1f
    var fireCooldown = 0f
    var recoilOffset = 0f
    var burstHeat = 0f
    var burstShotIndex = 0
    var muzzleFlashTimer = 0f
    var activeShotTimer = 0f
    var muzzleFlashX = 0f
    var muzzleFlashY = 0f
    var adsActive = false
    var defeatAnimTimer = 0f

    val reloadProgress: Float
        get() = if (reloadTimer > 0f && reloadTotalSec > 0f) (1f - reloadTimer / reloadTotalSec).coerceIn(0f, 1f) else 0f

    var kills = 0
    var deaths = 0
    var damageDealt = 0
    var shotsFired = 0
    var shotsHit = 0
    var coinsCollected = 0
    var hiddenRoomsFound = 0
    var matchElapsedSec = 0f
    var waveNumber = 1
    val sedoMnoTotalTarget = 25
    var sedoMnoSpawnedCount = 0
    var screenShake = 0f
    var hitMarkerTimer = 0f
    var hitMarkerCrit = false

    val accuracyPercent: Int
        get() = if (shotsFired <= 0) 100 else ((shotsHit * 100f) / shotsFired).toInt().coerceIn(0, 100)

    // Safe zone (Battle Royale)
    var safeZoneCenterX = worldWidth / 2f
    var safeZoneHalfWidth = worldWidth / 2f
    var outsideZoneTick = 0f

    // Camera
    var camX = 0f
    var camY = 0f

    // Entities
    val platforms = mutableListOf<PlatformRect>()
    val props = mutableListOf<DestructibleProp>()
    val loots = mutableListOf<LootPickup>()
    val projectiles = mutableListOf<Projectile>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val enemies = mutableListOf<EnemyEntity>()

    // Remote multiplayer players & processed events
    var remotePlayers: List<RoomPlayer> = emptyList()
    val smoothedRemotePlayers = LinkedHashMap<String, SmoothedRemoteState>()
    private val processedEventIds = LinkedHashSet<String>()
    var localTeam: String = when (mode) {
        GameModeId.DUNGEON_COOP -> "ALPHA"
        GameModeId.BATTLE_ROYALE, GameModeId.SOLO_COMBAT, GameModeId.PVP_ARENA -> "SOLO"
        else -> "ALPHA"
    }
    var spawnInitialized = false
    var respawnTimer = 0f
    var lastAttackerUid = ""

    // Callbacks for online sync
    var onFireNetworkShot: ((x: Float, y: Float, dx: Float, dy: Float, weaponId: String) -> Unit)? = null
    var onHitNetworkPlayer: ((targetUid: String, damage: Int, weaponId: String) -> Unit)? = null
    var onEliminatedNetwork: ((killerUid: String) -> Unit)? = null
    var onOnlineMatchVictory: ((winnerUid: String) -> Unit)? = null
    var onImmediateStateFlush: (() -> Unit)? = null

    var matchFinished = false
    var matchSummary: MatchSummary? = null

    private var nextId = 1

    val activeBoss: EnemyEntity?
        get() = enemies.firstOrNull { it.alive && it.kind == EnemyKind.BOSS }

    init {
        loadout.forEach { w ->
            magAmmo[w.id] = w.magSize
            reserveAmmo[w.id] = w.magSize * 4
        }
        buildMapGeometry()
        spawnInitialEntities()
    }

    private fun hasSurfaceSlabAt(x: Float): Boolean =
        platforms.any { it.isGroundSlab && !it.destroyed && x in (it.x - 10f)..(it.x + it.w + 10f) }

    private fun buildMapGeometry() {
        // Expanded 4600f arena with 4 Mini-Militia tunnel shafts at:
        // 840..1000, 1920..2080, 2920..3080, 3760..3920 (all spawns safely on slabs!)
        platforms += PlatformRect(0f, groundY, 840f, 40f, isGroundSlab = true)
        platforms += PlatformRect(1000f, groundY, 920f, 40f, isGroundSlab = true)
        platforms += PlatformRect(2080f, groundY, 840f, 40f, isGroundSlab = true)
        platforms += PlatformRect(3080f, groundY, 680f, 40f, isGroundSlab = true)
        platforms += PlatformRect(3920f, groundY, 680f, 40f, isGroundSlab = true)

        // Multi-tier tactical aerial platforms & elevated sniper towers
        platforms += PlatformRect(500f, 640f, 280f, 24f)
        platforms += PlatformRect(1060f, 520f, 320f, 24f)
        platforms += PlatformRect(1500f, 620f, 280f, 24f)
        platforms += PlatformRect(1940f, 450f, 340f, 24f) // Central Watchtower Deck
        platforms += PlatformRect(2440f, 600f, 300f, 24f)
        platforms += PlatformRect(2900f, 480f, 320f, 24f)
        platforms += PlatformRect(3380f, 610f, 280f, 24f)
        platforms += PlatformRect(3880f, 490f, 300f, 24f) // East Sniper Perch

        // Ground & tunnel tactical cover barricades
        listOf(440f, 1140f, 1520f, 2240f, 2660f, 3240f, 3580f, 4080f).forEach { cx ->
            platforms += PlatformRect(cx, groundY - 68f, 46f, 68f, isCover = true, hp = 320)
        }
        listOf(1080f, 1620f, 2460f, 3260f).forEach { tx ->
            platforms += PlatformRect(tx, tunnelFloorY - 66f, 44f, 66f, isCover = true, hp = 320)
        }

        if (mode == GameModeId.DUNGEON_COOP) {
            // Secret wall hiding a treasure alcove on east sniper perch
            platforms += PlatformRect(3840f, 360f, 32f, 130f, isSecretWall = true, hp = 80)
        }

        // Deterministic surface crates & barrels across 4600f arena
        val propSpecs = listOf(
            620f to (false to LootType.AMMO),
            1260f to (true to LootType.COIN),
            1740f to (false to LootType.HEART),
            2360f to (true to LootType.COIN),
            2780f to (false to LootType.ARMOR),
            3380f to (true to LootType.COIN),
            3660f to (false to LootType.ENERGY_DRINK),
            4260f to (false to LootType.AMMO)
        )
        propSpecs.forEach { (px, spec) ->
            val (isBarrel, drop) = spec
            props += DestructibleProp(
                id = nextId++,
                x = px,
                y = groundY - 56f,
                w = 48f,
                h = 56f,
                hp = if (isBarrel) 45 else 65,
                maxHp = if (isBarrel) 45 else 65,
                isExplosiveBarrel = isBarrel,
                dropType = drop
            )
        }

        // Underground tunnel supply crates
        val tunnelCrates = listOf(
            1320f to LootType.ENERGY_DRINK,
            2220f to LootType.HEART,
            2960f to LootType.ARMOR,
            3640f to LootType.ENERGY_DRINK
        )
        tunnelCrates.forEach { (px, drop) ->
            props += DestructibleProp(
                id = nextId++,
                x = px,
                y = tunnelFloorY - 56f,
                w = 48f,
                h = 56f,
                hp = 60,
                maxHp = 60,
                isExplosiveBarrel = false,
                dropType = drop
            )
        }
    }

    private fun spawnInitialEntities() {
        // Deterministic placed pickups across surface platforms & underground tunnels
        val coinSpots = listOf(
            420f to (groundY - 58f),
            610f to 580f,
            1180f to 460f,
            1620f to 560f,
            2100f to 390f,
            2580f to 540f,
            3040f to 420f,
            3500f to 550f,
            4020f to 430f,
            640f to (tunnelFloorY - 36f),
            2400f to (tunnelFloorY - 36f),
            3500f to (tunnelFloorY - 36f)
        )
        coinSpots.forEachIndexed { idx, (lx, ly) ->
            loots += LootPickup(nextId++, lx, ly, LootType.COIN, amount = 15, bobPhase = idx * 0.8f)
        }
        loots += LootPickup(nextId++, 1100f, 460f, LootType.HEART, amount = 35, bobPhase = 0.5f)
        loots += LootPickup(nextId++, 2050f, 390f, LootType.ARMOR, amount = 45, bobPhase = 1.2f)
        loots += LootPickup(nextId++, 560f, 580f, LootType.ENERGY_DRINK, amount = 40, bobPhase = 0.9f)
        loots += LootPickup(nextId++, 2500f, 540f, LootType.ENERGY_DRINK, amount = 40, bobPhase = 1.5f)
        loots += LootPickup(nextId++, 1480f, tunnelFloorY - 36f, LootType.ARMOR, amount = 45, bobPhase = 2.0f)
        loots += LootPickup(nextId++, 3180f, tunnelFloorY - 36f, LootType.HEART, amount = 45, bobPhase = 2.6f)

        // Extracted weapons & dedicated caliber ammo boxes placed across surface & underground tunnels
        loots += LootPickup(nextId++, 680f, 580f, LootType.WEAPON, weaponId = "akm_rifle", bobPhase = 1.0f)
        loots += LootPickup(nextId++, 1240f, 460f, LootType.WEAPON, weaponId = "scar_cyan", bobPhase = 1.3f)
        loots += LootPickup(nextId++, 1560f, 560f, LootType.WEAPON, weaponId = "sandstorm_sg", bobPhase = 2.1f)
        loots += LootPickup(nextId++, 1740f, tunnelFloorY - 36f, LootType.WEAPON, weaponId = "mp5_gold", bobPhase = 1.6f)
        loots += LootPickup(nextId++, 2180f, 390f, LootType.WEAPON, weaponId = "famas_crimson", bobPhase = 1.9f)
        loots += LootPickup(nextId++, 2680f, tunnelFloorY - 36f, LootType.WEAPON, weaponId = "pan_dragon", bobPhase = 2.2f)
        loots += LootPickup(nextId++, 2980f, 420f, LootType.WEAPON, weaponId = "titan_lmg", bobPhase = 1.8f)
        loots += LootPickup(nextId++, 3460f, 550f, LootType.WEAPON, weaponId = "bolt_galaxy_sr", bobPhase = 2.3f)
        loots += LootPickup(nextId++, 3960f, 430f, LootType.WEAPON, weaponId = "horizon_sr", bobPhase = 2.4f)
        loots += LootPickup(nextId++, 4140f, groundY - 40f, LootType.WEAPON, weaponId = "frag_launcher", bobPhase = 2.7f)

        val caliberBoxes = listOf("ammo_556", "ammo_762", "ammo_9mm", "ammo_300", "ammo_12g", "ammo_rpg")
        val ammoCoords = listOf(
            540f to (groundY - 40f),
            1140f to (tunnelFloorY - 36f),
            1660f to (groundY - 40f),
            2340f to (tunnelFloorY - 36f),
            2920f to (groundY - 40f),
            3780f to (tunnelFloorY - 36f)
        )
        ammoCoords.forEachIndexed { idx, (ax, ay) ->
            loots += LootPickup(
                id = nextId++,
                x = ax,
                y = ay,
                type = LootType.AMMO,
                ammoBoxKey = caliberBoxes[idx % caliberBoxes.size],
                bobPhase = idx * 0.6f
            )
        }

        if (mode == GameModeId.DUNGEON_COOP) {
            loots += LootPickup(nextId++, 3940f, 430f, LootType.COIN, amount = 75)
            loots += LootPickup(nextId++, 4000f, 430f, LootType.HEART, amount = 50)
        }

        if (isFiringRange) {
            spawnRangeTargets()
            GameCatalog.weapons.forEachIndexed { i, w ->
                loots += LootPickup(nextId++, 460f + i * 75f, groundY - 40f, LootType.WEAPON, weaponId = w.id, bobPhase = i * 0.4f)
            }
            caliberBoxes.forEachIndexed { idx, boxKey ->
                loots += LootPickup(nextId++, 500f + idx * 90f, 580f, LootType.AMMO, ammoBoxKey = boxKey, bobPhase = idx * 0.5f)
            }
            return
        }

        if (isOnlineRoom && mode != GameModeId.DUNGEON_COOP) {
            // Online PvP/BR rooms strictly pit real connected players against each other — no fake bots
            return
        }

        if (mode == GameModeId.DUNGEON_COOP) {
            val stage = GameCatalog.stageByNumber(dungeonStageNumber ?: 1)
            val count = stage.enemyCount
            for (i in 0 until count) {
                val ex = (820f + i * (3200f / max(1, count))).coerceIn(720f, worldWidth - 440f)
                val kind = if (i % 3 == 2) EnemyKind.DRONE else EnemyKind.SENTINEL
                val maxHp = 65 + stage.stageNumber * 14
                val isTunnelUnit = kind == EnemyKind.SENTINEL && (i % 4 == 1) && ex > 1060f
                val ey = when {
                    kind == EnemyKind.DRONE -> 490f + (i % 2) * 50f
                    isTunnelUnit -> tunnelFloorY
                    else -> groundY
                }
                enemies += EnemyEntity(
                    id = nextId++,
                    kind = kind,
                    name = if (kind == EnemyKind.DRONE) "Sentry Drone" else if (isTunnelUnit) "Tunnel Guard" else "Dune Sentinel",
                    x = ex,
                    y = ey,
                    homeX = ex,
                    hp = maxHp,
                    maxHp = maxHp,
                    fireCooldown = 1.1f + (i % 3) * 0.25f
                )
            }
            for (t in 0 until stage.turretCount) {
                val tx = (1180f + t * 520f).coerceIn(1060f, worldWidth - 360f)
                val inTunnel = t % 2 == 1
                enemies += EnemyEntity(
                    id = nextId++,
                    kind = EnemyKind.TURRET,
                    name = if (inTunnel) "Tunnel Turret" else "Auto Turret",
                    x = tx,
                    y = if (inTunnel) tunnelFloorY else groundY,
                    homeX = tx,
                    hp = 90 + stage.stageNumber * 12,
                    maxHp = 90 + stage.stageNumber * 12,
                    fireCooldown = 1.3f
                )
            }
                enemies += EnemyEntity(
                id = nextId++,
                kind = EnemyKind.BOSS,
                name = stage.bossNameEn,
                x = worldWidth - 280f,
                y = groundY,
                homeX = worldWidth - 280f,
                hp = stage.bossHp,
                maxHp = stage.bossHp,
                fireCooldown = 1.35f
            )
        } else if (mode == GameModeId.SEDO_MNO) {
            repeat(6) {
                spawnNextSedoMnoEnemy()
            }
        } else {
            spawnTacticalSectors()
        }
    }

    private fun spawnNextSedoMnoEnemy() {
        if (sedoMnoSpawnedCount >= sedoMnoTotalTarget) return
        val kinds = listOf(EnemyKind.VERON, EnemyKind.SHARSHABIL, EnemyKind.MASKMAN, EnemyKind.SHADOW)
        val kind = kinds[sedoMnoSpawnedCount % kinds.size]
        val tier = sedoMnoSpawnedCount / 4
        val candidateXs = listOf(960f, 1380f, 1820f, 2320f, 2820f, 3360f, 3880f, 4240f)
        val chosenX = candidateXs
            .filter { abs(it - playerX) >= 340f }
            .ifEmpty { candidateXs }
            .let { pool -> pool[sedoMnoSpawnedCount % pool.size] }
        val inTunnel = (sedoMnoSpawnedCount % 5 == 2) && chosenX in 1080f..3660f
        val baseHp = when (kind) {
            EnemyKind.VERON -> 125
            EnemyKind.SHARSHABIL -> 150
            EnemyKind.MASKMAN -> 115
            EnemyKind.SHADOW -> 130
            else -> 115
        } + tier * 10
        val label = when (kind) {
            EnemyKind.VERON -> "VERON #${sedoMnoSpawnedCount + 1}"
            EnemyKind.SHARSHABIL -> "SHARSHABIL #${sedoMnoSpawnedCount + 1}"
            EnemyKind.MASKMAN -> "MASKMAN #${sedoMnoSpawnedCount + 1}"
            EnemyKind.SHADOW -> "SHADOW #${sedoMnoSpawnedCount + 1}"
            else -> kind.name
        }
        enemies += EnemyEntity(
            id = nextId++,
            kind = kind,
            name = label,
            x = chosenX,
            y = if (inTunnel) tunnelFloorY else groundY,
            homeX = chosenX,
            hp = baseHp,
            maxHp = baseHp,
            fireCooldown = 0.85f + (sedoMnoSpawnedCount % 3) * 0.22f
        )
        sedoMnoSpawnedCount++
    }

    private fun spawnRangeTargets() {
        enemies.removeAll { it.kind == EnemyKind.TARGET_DUMMY }
        listOf(780f, 1180f, 1580f, 2060f, 2560f).forEachIndexed { idx, tx ->
            enemies += EnemyEntity(
                id = nextId++,
                kind = EnemyKind.TARGET_DUMMY,
                name = "Target #${idx + 1}",
                x = tx,
                y = groundY,
                homeX = tx,
                hp = 150,
                maxHp = 150
            )
        }
    }

    private fun spawnTacticalSectors() {
        data class SectorSpawn(val x: Float, val y: Float, val kind: EnemyKind, val label: String)
        val sectorRoster = listOf(
            SectorSpawn(1060f, groundY, EnemyKind.SENTINEL, "Sector 1 Scout"),
            SectorSpawn(1360f, 480f, EnemyKind.DRONE, "Sector 1 Recon UAV"),
            SectorSpawn(1460f, tunnelFloorY, EnemyKind.SENTINEL, "Tunnel Patrol Alpha"),
            SectorSpawn(1680f, groundY, EnemyKind.SENTINEL, "Sector 2 Rifleman"),
            SectorSpawn(2180f, groundY, EnemyKind.TURRET, "Sector 2 Sentry"),
            SectorSpawn(2480f, groundY, EnemyKind.SENTINEL, "Sector 2 Vanguard"),
            SectorSpawn(2620f, tunnelFloorY, EnemyKind.TURRET, "Tunnel Defense Node"),
            SectorSpawn(2980f, 460f, EnemyKind.DRONE, "Sector 3 Interceptor"),
            SectorSpawn(3360f, groundY, EnemyKind.SENTINEL, "Sector 3 Heavy"),
            SectorSpawn(3480f, tunnelFloorY, EnemyKind.SENTINEL, "Tunnel Warden"),
            SectorSpawn(4160f, groundY, EnemyKind.SENTINEL, "Citadel Guard"),
            SectorSpawn(4340f, groundY, EnemyKind.BOSS, "Arena Commander")
        )
        sectorRoster.forEachIndexed { idx, spec ->
            val hpVal = when (spec.kind) {
                EnemyKind.BOSS -> 460
                EnemyKind.TURRET -> 125
                EnemyKind.DRONE -> 90
                else -> 105
            }
            enemies += EnemyEntity(
                id = nextId++,
                kind = spec.kind,
                name = spec.label,
                x = spec.x,
                y = spec.y,
                homeX = spec.x,
                hp = hpVal,
                maxHp = hpVal,
                fireCooldown = 1.2f + (idx % 3) * 0.25f
            )
        }
    }

    fun updateRemotePlayers(players: List<RoomPlayer>) {
        remotePlayers = players
        val activeUids = players.map { it.playerUid }.toHashSet()
        smoothedRemotePlayers.keys.retainAll(activeUids)
        for (rp in players) {
            val existing = smoothedRemotePlayers[rp.playerUid]
            if (existing == null) {
                smoothedRemotePlayers[rp.playerUid] = SmoothedRemoteState(
                    playerUid = rp.playerUid,
                    callsign = rp.callsign,
                    characterId = rp.characterId,
                    outfitId = rp.outfitId,
                    weaponSkinId = rp.weaponSkinId.ifBlank { "desert_gold" },
                    team = rp.team,
                    online = rp.online,
                    x = rp.x.toFloat(),
                    y = rp.y.toFloat(),
                    targetX = rp.x.toFloat(),
                    targetY = rp.y.toFloat(),
                    vx = rp.vx.toFloat(),
                    vy = rp.vy.toFloat(),
                    aimAngle = rp.aimAngle.toFloat(),
                    targetAimAngle = rp.aimAngle.toFloat(),
                    animState = rp.animState,
                    facingRight = rp.facingRight,
                    hp = rp.hp,
                    kills = rp.kills,
                    alive = rp.alive,
                    weaponId = rp.weaponId
                )
            } else {
                existing.callsign = rp.callsign
                existing.characterId = rp.characterId
                existing.outfitId = rp.outfitId
                existing.weaponSkinId = rp.weaponSkinId.ifBlank { existing.weaponSkinId }
                existing.team = rp.team
                existing.online = rp.online
                existing.targetX = rp.x.toFloat()
                existing.targetY = rp.y.toFloat()
                existing.vx = rp.vx.toFloat()
                existing.vy = rp.vy.toFloat()
                existing.targetAimAngle = rp.aimAngle.toFloat()
                existing.animState = rp.animState
                existing.facingRight = rp.facingRight
                existing.hp = rp.hp
                existing.kills = rp.kills
                existing.alive = rp.alive
                existing.weaponId = rp.weaponId
            }
        }
        syncInitialOnlineSpawn(players)
    }

    fun syncInitialOnlineSpawn(players: List<RoomPlayer>) {
        if (!isOnlineRoom || spawnInitialized) return
        val me = players.firstOrNull { it.playerUid == localUid } ?: return
        playerX = me.x.toFloat().coerceIn(80f, worldWidth - 80f)
        playerY = me.y.toFloat().coerceIn(200f, tunnelFloorY)
        facingRight = me.facingRight
        aimAngle = me.aimAngle.toFloat()
        localTeam = me.team
        spawnInitialized = true
    }

    fun isTeammateTeam(otherTeam: String): Boolean = when (mode) {
        GameModeId.DUNGEON_COOP -> true
        GameModeId.TEAM_DEATHMATCH, GameModeId.DUO_SQUAD -> otherTeam == localTeam
        else -> false
    }

    fun step(dtRaw: Float, input: PlayerInputState) {
        if (matchFinished) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        matchElapsedSec += dt
        animTimer += dt
        dodgeCooldown = (dodgeCooldown - dt).coerceAtLeast(0f)
        dodgeTimer = (dodgeTimer - dt).coerceAtLeast(0f)
        meleeTimer = (meleeTimer - dt).coerceAtLeast(0f)
        hurtTimer = (hurtTimer - dt).coerceAtLeast(0f)
        invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        hitFlashTimer = (hitFlashTimer - dt).coerceAtLeast(0f)
        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        recoilOffset = (recoilOffset - dt * 38f).coerceAtLeast(0f)
        screenShake = (screenShake - dt * 30f).coerceAtLeast(0f)
        hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        activeShotTimer = (activeShotTimer - dt).coerceAtLeast(0f)

        if (visualHpTrail > hp) {
            visualHpTrail = max(hp.toFloat(), visualHpTrail - 42f * dt)
        } else {
            visualHpTrail = hp.toFloat()
        }

        // Smooth remote player positions & aim angles with velocity dead-reckoning to eliminate lag stutter
        val interpFactor = (1f - kotlin.math.exp(-16f * dt)).coerceIn(0f, 1f)
        for (rp in smoothedRemotePlayers.values) {
            if (rp.playerUid == localUid) continue
            val predictedX = (rp.targetX + rp.vx * 0.055f).coerceIn(50f, worldWidth - 50f)
            val predictedY = (rp.targetY + rp.vy * 0.045f).coerceIn(skyCeilingY, tunnelFloorY)
            val dist = hypot(predictedX - rp.x, predictedY - rp.y)
            if (dist > 480f) {
                rp.x = rp.targetX
                rp.y = rp.targetY
                rp.aimAngle = rp.targetAimAngle
            } else {
                rp.x += (predictedX - rp.x) * interpFactor
                rp.y += (predictedY - rp.y) * interpFactor
                var angleDelta = rp.targetAimAngle - rp.aimAngle
                while (angleDelta > PI.toFloat()) angleDelta -= (2f * PI.toFloat())
                while (angleDelta < -PI.toFloat()) angleDelta += (2f * PI.toFloat())
                rp.aimAngle += angleDelta * interpFactor
            }
        }

        // Respawn countdown for TDM & online Dungeon Co-op
        if (respawnTimer > 0f) {
            defeatAnimTimer = (defeatAnimTimer + dt * 2.4f).coerceAtMost(1f)
            respawnTimer = (respawnTimer - dt).coerceAtLeast(0f)
            updateProjectiles(dt)
            updateEnemies(dt)
            updateParticles(dt)
            checkOnlineMatchVictory()
            if (respawnTimer <= 0f && !matchFinished) {
                hp = maxHp
                visualHpTrail = maxHp.toFloat()
                boostEnergy = 0f
                jetFuel = maxJetFuel
                armor = 50
                defeatAnimTimer = 0f
                invulnTimer = 2.0f
                playerX = if (localTeam == "BRAVO") 4180f else 320f
                playerY = groundY
                playerVx = 0f
                playerVy = 0f
                facingRight = localTeam != "BRAVO"
                animState = PlayerAnimState.IDLE
                floatingTexts += FloatingText(playerX, playerY - 155f, "RESPAWNED", Color(0xFF2ED573))
                onImmediateStateFlush?.invoke()
            }
            return
        }

        adsActive = input.adsActive
        if (input.interactTrigger) {
            performInteract()
        }

        if (!input.firing) {
            burstHeat = (burstHeat - dt * 3.4f).coerceAtLeast(0f)
            if (burstHeat <= 0.02f) burstShotIndex = 0
        }

        // Explicit Firing Range target reset command
        if (isFiringRange && input.resetRangeTrigger) {
            spawnRangeTargets()
            shotsFired = 0
            shotsHit = 0
            floatingTexts += FloatingText(playerX, playerY - 155f, "TARGETS RESET", Color(0xFF00D2D3))
        }

        // Explicit Weapon Slot or Cycle Switch
        val slotTarget = input.selectWeaponSlot
        if (slotTarget != null && slotTarget in loadout.indices && slotTarget != activeWeaponIdx) {
            activeWeaponIdx = slotTarget
            reloadTimer = 0f
            burstHeat = 0f
            burstShotIndex = 0
            audio.playReload()
        } else if (input.switchWeaponTrigger) {
            activeWeaponIdx = (activeWeaponIdx + 1) % loadout.size
            reloadTimer = 0f
            burstHeat = 0f
            burstShotIndex = 0
            audio.playReload()
        }

        // Reloading
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                finishReload()
            }
        } else if (input.reloadTrigger && !activeWeapon.isMelee) {
            startReload()
        }

        // PUBG-style Medkit Healing (+45 HP & +25 Boost)
        if (input.healTrigger && medkits > 0 && (hp < maxHp || boostEnergy < maxBoostEnergy)) {
            medkits--
            hp = (hp + 45).coerceAtMost(maxHp)
            boostEnergy = (boostEnergy + 25f).coerceAtMost(maxBoostEnergy)
            spawnBurstParticles(playerX, playerY - 85f, Color(0xFF2ED573), 12, speed = 150f)
            floatingTexts += FloatingText(playerX, playerY - 155f, "+45 HP", Color(0xFF2ED573))
            audio.playPickupCoin()
        }

        // PUBG-style Energy Drink (+40 Boost)
        if (input.drinkTrigger && energyDrinks > 0 && boostEnergy < maxBoostEnergy) {
            energyDrinks--
            boostEnergy = (boostEnergy + 40f).coerceAtMost(maxBoostEnergy)
            spawnBurstParticles(playerX, playerY - 85f, Color(0xFF00D2D3), 12, speed = 150f)
            floatingTexts += FloatingText(playerX, playerY - 155f, "+40 BOOST", Color(0xFF00D2D3))
            audio.playPickupCoin()
        }

        // Continuous Boost passive HP regeneration
        if (boostEnergy > 0f) {
            boostEnergy = (boostEnergy - 2.6f * dt).coerceAtLeast(0f)
            if (hp < maxHp) {
                val regenPerSec = if (boostEnergy >= 60f) 6.5f else 3.5f
                healthRegenAccum += regenPerSec * dt
                if (healthRegenAccum >= 1f) {
                    val gain = healthRegenAccum.toInt()
                    healthRegenAccum -= gain
                    hp = (hp + gain).coerceAtMost(maxHp)
                }
            }
        }

        // Explicit Dodge Roll
        if (input.dodgeTrigger && dodgeCooldown <= 0f && dodgeTimer <= 0f) {
            dodgeTimer = 0.30f
            dodgeCooldown = 1.05f
            invulnTimer = 0.32f
            dodgeDir = if (abs(input.moveX) > 0.1f) (if (input.moveX > 0) 1f else -1f) else (if (facingRight) 1f else -1f)
            playerVx = dodgeDir * 640f
            spawnBurstParticles(playerX, playerY, Color(0xFFD6A868), 6, speed = 110f)
        }

        // Movement physics & stance speed (with 8% PUBG Boost sprint bonus when >=60 boost)
        val isCrawling = input.crawlToggled
        val isCrouching = input.crouchToggled && !isCrawling
        val boostSpeedMult = if (boostEnergy >= 60f) 1.08f else 1f
        val baseSpeed = when {
            isCrawling -> 145f
            isCrouching -> 215f
            input.sprintHeld -> 465f
            else -> 345f
        } * boostSpeedMult
        if (dodgeTimer <= 0f) {
            playerVx = input.moveX * baseSpeed
        }

        aimAngle = input.aimAngle
        // Accurate facing direction: firing overrides facing, otherwise joystick direction, else aim
        if (input.firing) {
            facingRight = cos(aimAngle) >= 0f
        } else if (abs(input.moveX) > 0.12f) {
            facingRight = input.moveX > 0f
        } else {
            facingRight = cos(aimAngle) >= 0f
        }

        if (input.jumpPressed && onGround && !isCrawling) {
            playerVy = -720f
            onGround = false
            audio.playJump()
            spawnBurstParticles(playerX, playerY, Color(0xFFC8A878), 5, speed = 85f)
        }

        // Mini-Militia Jetpack Flight
        val wantFly = (input.jetpackHeld || (!onGround && input.flyUpHeld)) && !isCrawling
        isFlying = wantFly && jetFuel > 1f
        if (isFlying) {
            onGround = false
            playerVy = (playerVy - 2550f * dt).coerceAtLeast(-500f)
            jetFuel = (jetFuel - 26f * dt).coerceAtLeast(0f)
            if ((animTimer * 30f).toInt() % 2 == 0) {
                particles += Particle(
                    x = playerX + (if (facingRight) -20f else 20f),
                    y = playerY - 72f,
                    vx = if (facingRight) -65f else 65f,
                    vy = 210f,
                    size = 5.5f,
                    color = Color(0xFF38BDF8),
                    life = 0.22f,
                    maxLife = 0.22f,
                    gravity = 120f
                )
            }
        } else {
            val rechargeRate = if (onGround) 28f else 10f
            jetFuel = (jetFuel + rechargeRate * dt).coerceAtMost(maxJetFuel)
        }

        // Gravity & Platform / Slab / Underground Tunnel Collision
        if (playerX.isNaN()) playerX = 320f
        if (playerY.isNaN()) playerY = groundY
        if (playerVx.isNaN()) playerVx = 0f
        if (playerVy.isNaN()) playerVy = 0f

        val prevY = playerY
        val standingTopOffset = when {
            isCrawling -> 60f
            isCrouching -> 96f
            else -> 146f
        }
        playerVy = (playerVy + 1680f * dt).coerceAtMost(1150f)
        playerX = (playerX + playerVx * dt).coerceIn(72f, worldWidth - 72f)
        playerY = (playerY + playerVy * dt).coerceIn(skyCeilingY + standingTopOffset, tunnelFloorY)

        // Sky ceiling clamp
        if (playerY - standingTopOffset < skyCeilingY) {
            playerY = skyCeilingY + standingTopOffset
            if (playerVy < 0f) playerVy = 0f
        }

        // Secret wall, solid cover & ground-slab shaft edge lateral collision (allocation-free)
        for (wall in platforms) {
            if ((!wall.isSecretWall && !wall.isCover && !wall.isGroundSlab) || wall.destroyed) continue
            val halfSpan = if (wall.isGroundSlab) 12f else 26f
            val hitsVertically = if (wall.isGroundSlab) {
                playerY > wall.y + 18f && (playerY - standingTopOffset) < wall.y + wall.h - 6f
            } else {
                playerY > wall.y + 8f && (playerY - standingTopOffset) < wall.y + wall.h
            }
            if (hitsVertically && playerX in (wall.x - halfSpan)..(wall.x + wall.w + halfSpan)) {
                playerX = if (playerX < wall.x + wall.w / 2f) wall.x - halfSpan else wall.x + wall.w + halfSpan
            }
        }

        onGround = false
        // 1. Tunnel solid bedrock floor
        if (playerY >= tunnelFloorY) {
            playerY = tunnelFloorY
            playerVy = 0f
            onGround = true
        } else if (playerVy < 0f) {
            // Flying up inside tunnel bumps ceiling of ground slabs
            for (plat in platforms) {
                if (!plat.isGroundSlab || plat.destroyed) continue
                if (playerX in (plat.x - 10f)..(plat.x + plat.w + 10f) &&
                    prevY - standingTopOffset >= plat.y + plat.h - 16f &&
                    playerY - standingTopOffset < plat.y + plat.h
                ) {
                    playerY = plat.y + plat.h + standingTopOffset
                    playerVy = 0f
                    break
                }
            }
        } else {
            // Landing on surface slabs or aerial platforms
            for (plat in platforms) {
                if (plat.isSecretWall || plat.destroyed) continue
                if (playerX in (plat.x - 8f)..(plat.x + plat.w + 8f) && prevY <= plat.y + 12f && playerY >= plat.y) {
                    playerY = plat.y
                    playerVy = 0f
                    onGround = true
                    break
                }
            }
        }

        // Character Animation state selection
        animState = when {
            dodgeTimer > 0f -> PlayerAnimState.DODGE_ROLL
            meleeTimer > 0f -> PlayerAnimState.MELEE
            hurtTimer > 0f -> PlayerAnimState.HURT
            !onGround && (isFlying || playerVy < 0f) -> PlayerAnimState.JUMP
            !onGround && playerVy >= 0f -> PlayerAnimState.FALL
            isCrawling -> PlayerAnimState.CRAWL
            isCrouching -> PlayerAnimState.CROUCH
            abs(playerVx) > 390f -> PlayerAnimState.SPRINT
            abs(playerVx) > 25f -> PlayerAnimState.RUN
            else -> PlayerAnimState.IDLE
        }

        // Update current sector indicator for non-dungeon modes
        if (!isFiringRange && mode != GameModeId.DUNGEON_COOP) {
            waveNumber = ((playerX / worldWidth) * 3f).toInt().coerceIn(0, 2) + 1
        }

        // Explicit Actions: Melee, Grenade, Fire
        if (input.meleeTrigger && meleeTimer <= 0f) {
            performMeleeSlash()
        }
        if (input.grenadeTrigger && grenades > 0) {
            throwFragGrenade()
        }
        if (input.firing && fireCooldown <= 0f && reloadTimer <= 0f) {
            fireActiveWeapon()
        }

        updateProjectiles(dt)
        updateEnemies(dt)
        updateLoot(dt)

        // Safe zone shrinking in Battle Royale
        if (mode == GameModeId.BATTLE_ROYALE && !isFiringRange) {
            safeZoneHalfWidth = (safeZoneHalfWidth - 16f * dt).coerceAtLeast(360f)
            if (abs(playerX - safeZoneCenterX) > safeZoneHalfWidth) {
                outsideZoneTick += dt
                if (outsideZoneTick >= 1.0f) {
                    outsideZoneTick = 0f
                    applyPlayerDamage(8)
                    floatingTexts += FloatingText(playerX, playerY - 125f, "ZONE -8", Color(0xFFFF4757))
                }
            }
        }

        updateParticles(dt)
        checkOnlineMatchVictory()
    }

    private fun startReload() {
        val w = activeWeapon
        val cur = magAmmo[w.id] ?: 0
        val res = reserveAmmo[w.id] ?: 0
        if (cur >= w.magSize || res <= 0) return
        reloadTotalSec = w.reloadMs / 1000f
        reloadTimer = reloadTotalSec
        audio.playReload()
    }

    private fun finishReload() {
        val w = activeWeapon
        val cur = magAmmo[w.id] ?: 0
        val res = reserveAmmo[w.id] ?: 0
        val needed = (w.magSize - cur).coerceAtLeast(0)
        val take = min(needed, res)
        magAmmo[w.id] = cur + take
        reserveAmmo[w.id] = res - take
    }

    fun shoulderAnchorY(): Float = playerY - when (animState) {
        PlayerAnimState.CRAWL -> 39f
        PlayerAnimState.CROUCH -> 69f
        PlayerAnimState.DEFEAT -> 24f
        else -> 99f
    }

    fun currentSpreadRadians(): Float {
        val w = activeWeapon
        val stanceFactor = when {
            animState == PlayerAnimState.CRAWL -> 0.2f
            animState == PlayerAnimState.CROUCH -> 0.5f
            !onGround -> 1.55f
            abs(playerVx) > 200f -> 1.2f
            else -> 0.85f
        }
        val adsMultiplier = if (adsActive) 0.48f else 1.0f
        return w.spreadRad * stanceFactor * adsMultiplier
    }

    private fun fireActiveWeapon() {
        val w = activeWeapon
        if (w.isMelee) {
            performMeleeSlash()
            return
        }
        val curAmmo = magAmmo[w.id] ?: 0
        if (curAmmo <= 0) {
            startReload()
            return
        }
        magAmmo[w.id] = curAmmo - 1
        fireCooldown = w.fireIntervalMs / 1000f
        recoilOffset = w.recoilKick
        screenShake = max(screenShake, w.recoilKick * 0.42f)
        audio.playWeaponFire(w.category)

        val shoulderY = shoulderAnchorY()
        val barrelLen = 64f
        val muzzleX = playerX + cos(aimAngle) * barrelLen
        val muzzleY = shoulderY + sin(aimAngle) * barrelLen
        muzzleFlashTimer = 0.065f
        activeShotTimer = 0.28f
        muzzleFlashX = muzzleX
        muzzleFlashY = muzzleY

        // Eject brass shell casing deterministically backward
        val ejectSide = if (cos(aimAngle) >= 0f) -1f else 1f
        particles += Particle(
            x = playerX + cos(aimAngle) * 18f,
            y = shoulderY - 4f,
            vx = ejectSide * (85f + (burstShotIndex % 3) * 18f),
            vy = -150f,
            size = 3.2f,
            color = Color(0xFFF5C451),
            life = 0.55f,
            maxLife = 0.55f,
            gravity = 680f,
            bounceGround = true
        )

        val effectiveSpread = currentSpreadRadians()
        shotsFired += 1

        repeat(w.pellets) { idx ->
            val angleOffset = if (w.pellets > 1) {
                // Exact symmetric fan pattern for shotguns — zero randomness
                val norm = idx - (w.pellets - 1) / 2f
                norm * (effectiveSpread * 0.38f)
            } else {
                // First shot is 100% pinpoint; sustained burst applies deterministic alternating climb
                if (burstShotIndex == 0) 0f
                else {
                    val sign = if (burstShotIndex % 2 == 1) -1f else 1f
                    sign * effectiveSpread * min(1f, burstHeat) * 0.65f
                }
            }
            val angle = aimAngle + angleOffset
            val vx = cos(angle) * w.projectileSpeed
            val vy = sin(angle) * w.projectileSpeed
            projectiles += Projectile(
                id = nextId++,
                ownerId = localUid,
                fromPlayer = true,
                x = muzzleX,
                y = muzzleY,
                prevX = playerX,
                prevY = shoulderY,
                vx = vx,
                vy = vy,
                damage = w.damage,
                critMultiplier = w.critMultiplier,
                isExplosive = w.isExplosive,
                blastRadius = w.blastRadius,
                color = w.accentColor
            )
            if (idx == 0 && isOnlineRoom) {
                onFireNetworkShot?.invoke(muzzleX, muzzleY, vx, vy, w.id)
            }
        }

        burstShotIndex++
        burstHeat = (burstHeat + 0.24f).coerceAtMost(1f)

        if ((magAmmo[w.id] ?: 0) == 0) {
            startReload()
        }
    }

    private fun performMeleeSlash() {
        val meleeWep = if (activeWeapon.isMelee) activeWeapon else GameCatalog.weaponById("tactical_blade")
        val meleeDmg = meleeWep.damage
        meleeTimer = 0.25f
        fireCooldown = meleeWep.fireIntervalMs / 1000f
        audio.playWeaponFire(WeaponCategory.MELEE)
        val reachX = playerX + (if (facingRight) 82f else -82f)
        val reachY = playerY - 82f
        spawnBurstParticles(reachX, reachY, meleeWep.accentColor, 8, speed = 180f)

        enemies.filter { it.alive }.forEach { enemy ->
            if (hypot(enemy.x - reachX, (enemy.y - 50f) - reachY) <= 98f) {
                damageEnemy(enemy, meleeDmg, isCrit = false)
            }
        }
        if (isOnlineRoom) {
            for (rp in smoothedRemotePlayers.values) {
                if (rp.playerUid == localUid || !rp.alive || isTeammateTeam(rp.team)) continue
                if (hypot(rp.x - reachX, (rp.y - 75f) - reachY) <= 98f) {
                    damageDealt += meleeDmg
                    hitMarkerTimer = 0.22f
                    hitMarkerCrit = false
                    audio.playHitMarker(false)
                    floatingTexts += FloatingText(rp.x, rp.y - 165f, "-$meleeDmg", Color(0xFFFF4757))
                    onHitNetworkPlayer?.invoke(rp.playerUid, meleeDmg, meleeWep.id)
                }
            }
        }
        props.filter { !it.destroyed }.forEach { prop ->
            if (hypot((prop.x + prop.w / 2f) - reachX, (prop.y + prop.h / 2f) - reachY) <= 92f) {
                damageProp(prop, meleeDmg)
            }
        }
    }

    private fun throwFragGrenade() {
        grenades--
        val gx = playerX + cos(aimAngle) * 30f
        val gy = shoulderAnchorY()
        val vx = cos(aimAngle) * 560f
        val vy = sin(aimAngle) * 560f - 240f
        projectiles += Projectile(
            id = nextId++,
            ownerId = localUid,
            fromPlayer = true,
            x = gx,
            y = gy,
            prevX = gx,
            prevY = gy,
            vx = vx,
            vy = vy,
            damage = 110,
            critMultiplier = 1f,
            isExplosive = true,
            isGrenade = true,
            blastRadius = 170f,
            fuseSec = 1.45f,
            color = Color(0xFF2ED573),
            lifeSec = 2.0f
        )
    }

    private fun updateProjectiles(dt: Float) {
        val iter = projectiles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (!p.alive) {
                iter.remove()
                continue
            }
            p.lifeSec -= dt
            p.prevX = p.x
            p.prevY = p.y

            if (p.isGrenade) {
                val prevGy = p.y
                p.vy += 1100f * dt
                p.fuseSec -= dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.vy > 0f && prevGy <= groundY + 6f && p.y >= groundY && hasSurfaceSlabAt(p.x)) {
                    p.y = groundY
                    p.vy = -p.vy * 0.45f
                    p.vx *= 0.72f
                } else if (p.y >= tunnelFloorY) {
                    p.y = tunnelFloorY
                    p.vy = -p.vy * 0.45f
                    p.vx *= 0.72f
                }
                if (p.fuseSec <= 0f) {
                    triggerExplosion(p.x, p.y, p.blastRadius, p.damage, p.fromPlayer)
                    p.alive = false
                    iter.remove()
                }
                continue
            }

            p.x += p.vx * dt
            p.y += p.vy * dt

            if (p.lifeSec <= 0f || p.x < 0f || p.x > worldWidth || p.y > tunnelFloorY + 4f) {
                val impactY = min(p.y, tunnelFloorY)
                spawnBurstParticles(p.x, impactY, Color(0xFFD6A868), 4, speed = 110f)
                if (p.isExplosive) {
                    triggerExplosion(p.x, impactY, p.blastRadius, p.damage, p.fromPlayer)
                }
                p.alive = false
                iter.remove()
                continue
            }

            // Swept collision against Secret Walls, Concrete Cover Barricades & Ground Slabs
            var hitBarrier = false
            for (wall in platforms) {
                if ((!wall.isSecretWall && !wall.isCover && !wall.isGroundSlab) || wall.destroyed) continue
                if (segmentIntersectsRect(p.prevX, p.prevY, p.x, p.y, wall.x, wall.y, wall.x + wall.w, wall.y + wall.h)) {
                    if (!wall.isGroundSlab) {
                        wall.hp -= p.damage
                        if (wall.hp <= 0) {
                            wall.destroyed = true
                            if (wall.isSecretWall) {
                                hiddenRoomsFound++
                                floatingTexts += FloatingText(wall.x, wall.y - 30f, "SECRET ROOM!", Color(0xFFF5A623))
                            }
                        }
                    }
                    spawnBurstParticles(p.x, p.y, Color(0xFFD6A868), 6, speed = 150f)
                    if (p.isExplosive) triggerExplosion(p.x, p.y, p.blastRadius, p.damage, p.fromPlayer)
                    hitBarrier = true
                    break
                }
            }
            if (hitBarrier) {
                p.alive = false
                iter.remove()
                continue
            }

            // Swept collision against Destructible Crates & Barrels
            var hitProp = false
            for (prop in props) {
                if (prop.destroyed) continue
                if (segmentIntersectsRect(p.prevX, p.prevY, p.x, p.y, prop.x, prop.y, prop.x + prop.w, prop.y + prop.h)) {
                    damageProp(prop, p.damage)
                    if (p.isExplosive) triggerExplosion(p.x, p.y, p.blastRadius, p.damage, p.fromPlayer)
                    hitProp = true
                    break
                }
            }
            if (hitProp) {
                p.alive = false
                iter.remove()
                continue
            }

            if (p.fromPlayer) {
                var hitSomething = false
                for (enemy in enemies) {
                    if (!enemy.alive) continue
                    val eHeight = if (enemy.kind == EnemyKind.BOSS) 160f else 128f
                    val eHalfW = if (enemy.kind == EnemyKind.BOSS) 56f else 36f
                    if (segmentIntersectsRect(p.prevX, p.prevY, p.x, p.y, enemy.x - eHalfW, enemy.y - eHeight, enemy.x + eHalfW, enemy.y)) {
                        shotsHit += 1
                        val hitY = (p.prevY + p.y) * 0.5f
                        val isCrit = hitY < enemy.y - eHeight * 0.70f
                        val finalDmg = if (isCrit) (p.damage * p.critMultiplier).toInt() else p.damage
                        if (p.isExplosive) {
                            triggerExplosion(p.x, p.y, p.blastRadius, p.damage, true)
                        } else {
                            damageEnemy(enemy, finalDmg, isCrit)
                        }
                        hitSomething = true
                        break
                    }
                }
                if (!hitSomething && isOnlineRoom) {
                    for (remote in smoothedRemotePlayers.values) {
                        if (remote.playerUid == localUid || !remote.alive || isTeammateTeam(remote.team)) continue
                        val rx = remote.x
                        val ry = remote.y
                        if (segmentIntersectsRect(p.prevX, p.prevY, p.x, p.y, rx - 40f, ry - 146f, rx + 40f, ry)) {
                            shotsHit += 1
                            val hitY = (p.prevY + p.y) * 0.5f
                            val isCrit = hitY < ry - 102f
                            val finalDmg = if (isCrit) (p.damage * p.critMultiplier).toInt() else p.damage
                            damageDealt += finalDmg
                            hitMarkerTimer = 0.22f
                            hitMarkerCrit = isCrit
                            audio.playHitMarker(isCrit)
                            floatingTexts += FloatingText(rx, ry - 160f, if (isCrit) "CRIT -$finalDmg" else "-$finalDmg", Color(0xFFFF4757))
                            onHitNetworkPlayer?.invoke(remote.playerUid, finalDmg, activeWeapon.id)
                            hitSomething = true
                            break
                        }
                    }
                }
                if (hitSomething) {
                    p.alive = false
                    iter.remove()
                }
            } else if (!p.isVisualOnly) {
                val pHeight = when (animState) {
                    PlayerAnimState.CRAWL -> 60f
                    PlayerAnimState.CROUCH -> 96f
                    else -> 146f
                }
                if (segmentIntersectsRect(p.prevX, p.prevY, p.x, p.y, playerX - 34f, playerY - pHeight, playerX + 34f, playerY)) {
                    applyPlayerDamage(p.damage)
                    p.alive = false
                    iter.remove()
                }
            }
        }
    }

    private fun segmentIntersectsRect(
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        left: Float, top: Float,
        right: Float, bottom: Float
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        var t0 = 0f
        var t1 = 1f
        val checks = arrayOf(
            -dx to (x1 - left),
            dx to (right - x1),
            -dy to (y1 - top),
            dy to (bottom - y1)
        )
        for ((p, q) in checks) {
            if (abs(p) < 1e-6f) {
                if (q < 0f) return false
            } else {
                val r = q / p
                if (p < 0f) {
                    if (r > t1) return false
                    if (r > t0) t0 = r
                } else {
                    if (r < t0) return false
                    if (r < t1) t1 = r
                }
            }
        }
        return t0 <= t1
    }

    private fun triggerExplosion(cx: Float, cy: Float, radius: Float, baseDmg: Int, fromPlayer: Boolean) {
        audio.playExplosion()
        screenShake = max(screenShake, 16f)
        spawnBurstParticles(cx, cy, Color(0xFFFF6B35), 22, speed = 340f)
        spawnBurstParticles(cx, cy, Color(0xFF475569), 12, speed = 170f)

        enemies.filter { it.alive }.forEach { enemy ->
            val d = hypot(enemy.x - cx, (enemy.y - 45f) - cy)
            if (d <= radius) {
                val dmg = ((1f - d / (radius * 1.25f)) * baseDmg).toInt().coerceAtLeast(15)
                damageEnemy(enemy, dmg, isCrit = false)
            }
        }
        if (fromPlayer && isOnlineRoom) {
            smoothedRemotePlayers.values.forEach { remote ->
                if (remote.playerUid != localUid && remote.alive && !isTeammateTeam(remote.team)) {
                    val d = hypot(remote.x - cx, (remote.y - 45f) - cy)
                    if (d <= radius) {
                        val dmg = ((1f - d / (radius * 1.25f)) * baseDmg).toInt().coerceAtLeast(15)
                        damageDealt += dmg
                        hitMarkerTimer = 0.22f
                        hitMarkerCrit = false
                        audio.playHitMarker(false)
                        floatingTexts += FloatingText(remote.x, remote.y - 140f, "-$dmg", Color(0xFFFF6B35))
                        onHitNetworkPlayer?.invoke(remote.playerUid, dmg, activeWeapon.id)
                    }
                }
            }
        }
        props.filter { !it.destroyed }.forEach { prop ->
            val d = hypot((prop.x + prop.w / 2f) - cx, (prop.y + prop.h / 2f) - cy)
            if (d <= radius) damageProp(prop, baseDmg)
        }
        if (!fromPlayer || hypot(playerX - cx, (playerY - 45f) - cy) <= radius * 0.7f) {
            val d = hypot(playerX - cx, (playerY - 45f) - cy)
            if (d <= radius) applyPlayerDamage(((1f - d / radius) * 36).toInt().coerceAtLeast(6))
        }
    }

    private fun damageProp(prop: DestructibleProp, dmg: Int) {
        prop.hp -= dmg
        spawnBurstParticles(prop.x + prop.w / 2f, prop.y + prop.h / 2f, Color(0xFFD6A868), 5, speed = 140f)
        if (prop.hp <= 0 && !prop.destroyed) {
            prop.destroyed = true
            if (prop.isExplosiveBarrel) {
                triggerExplosion(prop.x + prop.w / 2f, prop.y + prop.h / 2f, 165f, 95, true)
            } else {
                // Deterministic drop matching the crate's stenciled supply icon
                loots += LootPickup(nextId++, prop.x + 12f, prop.y + 18f, prop.dropType, amount = 25)
            }
        }
    }

    private fun damageEnemy(enemy: EnemyEntity, dmg: Int, isCrit: Boolean) {
        enemy.hp -= dmg
        enemy.hitFlashTimer = 0.14f
        damageDealt += dmg
        hitMarkerTimer = 0.22f
        hitMarkerCrit = isCrit
        audio.playHitMarker(isCrit)

        if (bloodVfxIntensity > 0.05f) {
            spawnBurstParticles(
                enemy.x,
                enemy.y - 60f,
                if (enemy.kind == EnemyKind.DRONE || enemy.kind == EnemyKind.TURRET) Color(0xFF00D2D3) else Color(0xFFFF4757),
                (5 * bloodVfxIntensity).toInt().coerceAtLeast(2),
                speed = 180f
            )
        }
        floatingTexts += FloatingText(
            enemy.x,
            enemy.y - 110f,
            if (isCrit) "CRIT -$dmg" else "-$dmg",
            if (isCrit) Color(0xFFF5A623) else Color.White
        )

        if (enemy.hp <= 0) {
            enemy.alive = false
            kills++
            spawnBurstParticles(enemy.x, enemy.y - 50f, Color(0xFFF5A623), 14, speed = 240f)
            if (enemy.kind != EnemyKind.TARGET_DUMMY) {
                loots += LootPickup(
                    nextId++,
                    enemy.x,
                    enemy.y - 24f,
                    LootType.COIN,
                    amount = if (enemy.kind == EnemyKind.BOSS) 120 else 20
                )
                checkMatchVictory()
            }
        }
    }

    fun applyPlayerDamage(rawDmg: Int, attackerUid: String = "", sourceX: Float? = null) {
        if (invulnTimer > 0f || matchFinished || respawnTimer > 0f || hp <= 0) return
        if (attackerUid.isNotBlank()) {
            lastAttackerUid = attackerUid
        }
        if (sourceX != null) {
            lastDamageDirX = (sourceX - playerX).coerceIn(-1f, 1f)
        }
        val absorbed = min(armor, (rawDmg * 0.55f).toInt())
        armor -= absorbed
        val hpLoss = (rawDmg - absorbed).coerceAtLeast(1)
        hp = (hp - hpLoss).coerceAtLeast(0)
        hitFlashTimer = 0.22f
        hurtTimer = 0.28f
        if (hp > 0) animState = PlayerAnimState.HURT
        screenShake = max(screenShake, 9f)
        audio.playHurt()
        floatingTexts += FloatingText(playerX, playerY - 155f, "-$hpLoss HP", Color(0xFFFF4757))
        if (bloodVfxIntensity > 0.05f) {
            spawnBurstParticles(playerX, playerY - 82f, Color(0xFFFF4757), (6 * bloodVfxIntensity).toInt().coerceAtLeast(2), speed = 160f)
        }

        if (hp <= 0) {
            deaths++
            defeatAnimTimer = 0.08f
            if (isOnlineRoom && lastAttackerUid.isNotBlank()) {
                onEliminatedNetwork?.invoke(lastAttackerUid)
            }
            if (isOnlineRoom) {
                when (mode) {
                    GameModeId.TEAM_DEATHMATCH -> {
                        animState = PlayerAnimState.DEFEAT
                        respawnTimer = 2.5f
                        invulnTimer = 3.0f
                        onImmediateStateFlush?.invoke()
                    }
                    GameModeId.DUNGEON_COOP -> {
                        val allyAlive = remotePlayers.any { it.playerUid != localUid && it.alive }
                        animState = PlayerAnimState.DEFEAT
                        onImmediateStateFlush?.invoke()
                        if (allyAlive) {
                            respawnTimer = 3.0f
                            invulnTimer = 3.5f
                        } else {
                            finishMatch("DEFEAT")
                        }
                    }
                    GameModeId.DUO_SQUAD -> {
                        val allyAlive = remotePlayers.any { it.playerUid != localUid && isTeammateTeam(it.team) && it.alive }
                        animState = PlayerAnimState.DEFEAT
                        onImmediateStateFlush?.invoke()
                        if (!allyAlive) {
                            val enemyTeam = if (localTeam == "ALPHA") "BRAVO" else "ALPHA"
                            finishMatch("DEFEAT")
                            onOnlineMatchVictory?.invoke("TEAM:$enemyTeam")
                        } else {
                            // Spectate partner cleanly until round ends
                            respawnTimer = 999f
                        }
                    }
                    else -> {
                        animState = PlayerAnimState.DEFEAT
                        onImmediateStateFlush?.invoke()
                        finishMatch("DEFEAT")
                    }
                }
            } else if (mode == GameModeId.TEAM_DEATHMATCH) {
                hp = maxHp
                armor = 50
                playerX = 320f
                playerY = groundY
                invulnTimer = 2.0f
            } else {
                animState = PlayerAnimState.DEFEAT
                finishMatch("DEFEAT")
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (enemy in enemies) {
            if (!enemy.alive || enemy.kind == EnemyKind.TARGET_DUMMY) continue
            enemy.animTimer += dt
            enemy.hitFlashTimer = (enemy.hitFlashTimer - dt).coerceAtLeast(0f)

            val targetY = shoulderAnchorY()
            val dx = playerX - enemy.x
            val dy = targetY - (enemy.y - 78f)
            val dist = hypot(dx, dy)
            enemy.facingRight = dx >= 0f
            enemy.aimAngle = atan2(dy, dx)

            when (enemy.kind) {
                EnemyKind.SENTINEL -> {
                    val sameLevel = abs(playerY - enemy.y) < 220f
                    val engaging = dist < 760f && sameLevel
                    if (engaging && dist > 230f) {
                        val nextX = (enemy.x + (if (dx > 0) 110f else -110f) * dt).coerceIn(80f, worldWidth - 80f)
                        val blocked = platforms.any {
                            (it.isCover || it.isSecretWall) && !it.destroyed &&
                                abs(it.y + it.h - enemy.y) < 30f &&
                                nextX in (it.x - 18f)..(it.x + it.w + 18f)
                        }
                        val edgeStop = enemy.y <= groundY + 12f && !hasSurfaceSlabAt(nextX)
                        if (!blocked && !edgeStop) {
                            enemy.vx = if (dx > 0) 110f else -110f
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                }
                EnemyKind.DRONE -> {
                    if (dist < 840f && abs(dx) > 150f) {
                        enemy.x = (enemy.x + (if (dx > 0) 135f else -135f) * dt).coerceIn(80f, worldWidth - 80f)
                    }
                    enemy.y = 470f + sin(enemy.animTimer * 3f) * 32f
                }
                EnemyKind.BOSS -> {
                    if (dist in 250f..980f) {
                        val nextX = (enemy.x + (if (dx > 0) 145f else -145f) * dt).coerceIn(120f, worldWidth - 120f)
                        if (hasSurfaceSlabAt(nextX)) {
                            enemy.vx = if (dx > 0) 145f else -145f
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                }
                EnemyKind.VERON -> {
                    val engaging = dist < 960f && abs(playerY - enemy.y) < 260f
                    if (engaging && dist > 165f) {
                        val moveSpd = 165f
                        val nextX = (enemy.x + (if (dx > 0) moveSpd else -moveSpd) * dt).coerceIn(80f, worldWidth - 80f)
                        val edgeStop = enemy.y <= groundY + 12f && !hasSurfaceSlabAt(nextX)
                        if (!edgeStop) {
                            enemy.vx = if (dx > 0) moveSpd else -moveSpd
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                }
                EnemyKind.SHARSHABIL -> {
                    val engaging = dist < 980f && abs(playerY - enemy.y) < 260f
                    if (engaging && dist > 180f) {
                        val moveSpd = 135f
                        val nextX = (enemy.x + (if (dx > 0) moveSpd else -moveSpd) * dt).coerceIn(80f, worldWidth - 80f)
                        val edgeStop = enemy.y <= groundY + 12f && !hasSurfaceSlabAt(nextX)
                        if (!edgeStop) {
                            enemy.vx = if (dx > 0) moveSpd else -moveSpd
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                }
                EnemyKind.MASKMAN -> {
                    val moveSpd = 115f
                    if (dist < 250f) {
                        val nextX = (enemy.x + (if (dx > 0) -moveSpd else moveSpd) * dt).coerceIn(80f, worldWidth - 80f)
                        if (enemy.y > groundY + 20f || hasSurfaceSlabAt(nextX)) {
                            enemy.vx = if (dx > 0) -moveSpd else moveSpd
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else if (dist in 520f..1100f && abs(playerY - enemy.y) < 280f) {
                        val nextX = (enemy.x + (if (dx > 0) moveSpd else -moveSpd) * dt).coerceIn(80f, worldWidth - 80f)
                        if (enemy.y > groundY + 20f || hasSurfaceSlabAt(nextX)) {
                            enemy.vx = if (dx > 0) moveSpd else -moveSpd
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                }
                EnemyKind.SHADOW -> {
                    val floorTarget = if (enemy.y > tunnelCeilingY || !hasSurfaceSlabAt(enemy.x)) tunnelFloorY else groundY
                    if (dist in 110f..980f) {
                        val moveSpd = 185f
                        val nextX = (enemy.x + (if (dx > 0) moveSpd else -moveSpd) * dt).coerceIn(80f, worldWidth - 80f)
                        if (enemy.y > groundY + 20f || hasSurfaceSlabAt(nextX)) {
                            enemy.vx = if (dx > 0) moveSpd else -moveSpd
                            enemy.x = nextX
                        } else {
                            enemy.vx = 0f
                        }
                    } else {
                        enemy.vx = 0f
                    }
                    if (abs(enemy.y - floorTarget) < 6f && dist in 160f..560f && ((enemy.animTimer * 2f).toInt() % 5 == 0)) {
                        enemy.vy = -540f
                    }
                    if (enemy.y < floorTarget || enemy.vy < 0f) {
                        enemy.vy += 1680f * dt
                        enemy.y += enemy.vy * dt
                        if (enemy.y >= floorTarget) {
                            enemy.y = floorTarget
                            enemy.vy = 0f
                        }
                    }
                }
                EnemyKind.TURRET, EnemyKind.TARGET_DUMMY -> Unit
            }

            enemy.fireCooldown -= dt
            val hasLineOfElevation = abs(playerY - enemy.y) < 255f ||
                enemy.kind == EnemyKind.DRONE ||
                enemy.kind == EnemyKind.MASKMAN ||
                !hasSurfaceSlabAt(playerX) ||
                !hasSurfaceSlabAt(enemy.x)
            val maxRange = if (enemy.kind == EnemyKind.MASKMAN) 980f else 780f
            enemy.isAlerted = dist < maxRange && hasLineOfElevation
            if (enemy.fireCooldown <= 0f && enemy.isAlerted) {
                val baseCd = when (enemy.kind) {
                    EnemyKind.BOSS -> 0.95f
                    EnemyKind.VERON -> 1.15f
                    EnemyKind.SHARSHABIL -> 1.25f
                    EnemyKind.MASKMAN -> 1.45f
                    EnemyKind.SHADOW -> 1.1f
                    EnemyKind.TURRET -> 1.35f
                    else -> 1.75f
                }
                enemy.fireCooldown = baseCd
                val angle = enemy.aimAngle
                val shots = when (enemy.kind) {
                    EnemyKind.BOSS -> 3
                    EnemyKind.SHARSHABIL -> 2
                    else -> 1
                }
                val projSpeed = if (enemy.kind == EnemyKind.MASKMAN) 920f else 660f
                val projDmg = when (enemy.kind) {
                    EnemyKind.BOSS -> 16
                    EnemyKind.SHARSHABIL -> 13
                    EnemyKind.MASKMAN -> 15
                    EnemyKind.VERON, EnemyKind.SHADOW -> 12
                    else -> 10
                }
                val projColor = when (enemy.kind) {
                    EnemyKind.SHARSHABIL -> Color(0xFFFF6B35)
                    EnemyKind.SHADOW -> Color(0xFFA855F7)
                    EnemyKind.MASKMAN -> Color(0xFF00D2D3)
                    else -> Color(0xFFFF4757)
                }
                for (s in 0 until shots) {
                    val spread = when (shots) {
                        3 -> (s - 1) * 0.16f
                        2 -> (s - 0.5f) * 0.12f
                        else -> 0f
                    }
                    val a = angle + spread
                    val muzzleX = enemy.x + cos(a) * 32f
                    val muzzleY = enemy.y - 78f + sin(a) * 32f
                    projectiles += Projectile(
                        id = nextId++,
                        ownerId = "enemy_${enemy.id}",
                        fromPlayer = false,
                        x = muzzleX,
                        y = muzzleY,
                        prevX = enemy.x,
                        prevY = enemy.y - 78f,
                        vx = cos(a) * projSpeed,
                        vy = sin(a) * projSpeed,
                        damage = projDmg,
                        critMultiplier = 1f,
                        isExplosive = false,
                        color = projColor
                    )
                }
            }
        }
        if (mode == GameModeId.SEDO_MNO && !isOnlineRoom && sedoMnoSpawnedCount < sedoMnoTotalTarget) {
            val aliveCount = enemies.count { it.alive && it.kind != EnemyKind.TARGET_DUMMY }
            if (aliveCount < 5) {
                spawnNextSedoMnoEnemy()
            }
        }
    }

    fun findNearestInteractableHint(isArabic: Boolean): String? {
        val nearLoot = loots
            .filter { !it.collected }
            .minByOrNull { hypot(playerX - it.x, (playerY - 64f) - it.y) }
        if (nearLoot != null && hypot(playerX - nearLoot.x, (playerY - 64f) - nearLoot.y) <= 195f) {
            return when (nearLoot.type) {
                LootType.WEAPON -> if (isArabic) "التقاط سلاح" else "PICK UP WEAPON"
                LootType.AMMO -> if (isArabic) "تعبئة ذخيرة" else "LOOT AMMO"
                LootType.HEART -> if (isArabic) "أخذ صحة" else "PICK UP HP"
                LootType.ARMOR -> if (isArabic) "ارتداء درع" else "EQUIP ARMOR"
                LootType.ENERGY_DRINK -> if (isArabic) "مشروب طاقة" else "GRAB BOOST"
                LootType.COIN -> if (isArabic) "جمع عملات" else "COLLECT"
            }
        }
        val nearCrate = props
            .filter { !it.destroyed && !it.isExplosiveBarrel }
            .minByOrNull { hypot(playerX - (it.x + it.w / 2f), (playerY - 64f) - (it.y + it.h / 2f)) }
        if (nearCrate != null && hypot(playerX - (nearCrate.x + nearCrate.w / 2f), (playerY - 64f) - (nearCrate.y + nearCrate.h / 2f)) <= 175f) {
            return if (isArabic) "فتح صندوق" else "OPEN CRATE"
        }
        return null
    }

    private fun performInteract(): Boolean {
        val nearLoot = loots
            .filter { !it.collected }
            .minByOrNull { hypot(playerX - it.x, (playerY - 64f) - it.y) }
        if (nearLoot != null && hypot(playerX - nearLoot.x, (playerY - 64f) - nearLoot.y) <= 195f) {
            collectLootItem(nearLoot)
            return true
        }
        val nearCrate = props
            .filter { !it.destroyed && !it.isExplosiveBarrel }
            .minByOrNull { hypot(playerX - (it.x + it.w / 2f), (playerY - 64f) - (it.y + it.h / 2f)) }
        if (nearCrate != null && hypot(playerX - (nearCrate.x + nearCrate.w / 2f), (playerY - 64f) - (nearCrate.y + nearCrate.h / 2f)) <= 175f) {
            damageProp(nearCrate, nearCrate.hp + 10)
            return true
        }
        return false
    }

    private fun collectLootItem(item: LootPickup) {
        if (item.collected) return
        item.collected = true
        audio.playPickupCoin()
        when (item.type) {
            LootType.COIN -> {
                coinsCollected += item.amount
                floatingTexts += FloatingText(item.x, item.y - 30f, "+${item.amount} COINS", Color(0xFFF5A623))
            }
            LootType.HEART -> {
                hp = (hp + item.amount).coerceAtMost(maxHp)
                floatingTexts += FloatingText(item.x, item.y - 30f, "+${item.amount} HP", Color(0xFF2ED573))
            }
            LootType.ARMOR -> {
                armor = (armor + item.amount).coerceAtMost(maxArmor)
                floatingTexts += FloatingText(item.x, item.y - 30f, "+${item.amount} ARMOR", Color(0xFF00D2D3))
            }
            LootType.ENERGY_DRINK -> {
                energyDrinks++
                boostEnergy = (boostEnergy + 30f).coerceAtMost(maxBoostEnergy)
                floatingTexts += FloatingText(item.x, item.y - 30f, "+BOOST DRINK", Color(0xFF00D2D3))
            }
            LootType.AMMO -> {
                val targetBox = item.ammoBoxKey
                val matching = if (targetBox != null) {
                    loadout.filter { !it.isMelee && it.ammoBoxKey == targetBox }
                } else emptyList()
                val recipients = if (matching.isNotEmpty()) matching else listOf(activeWeapon).filter { !it.isMelee }
                recipients.forEach { w ->
                    reserveAmmo[w.id] = (reserveAmmo[w.id] ?: 0) + w.magSize * 2
                }
                val label = recipients.firstOrNull()?.ammoType ?: activeWeapon.ammoType
                floatingTexts += FloatingText(item.x, item.y - 30f, "+AMMO ($label)", Color.White)
            }
            LootType.WEAPON -> {
                val w = GameCatalog.weaponById(item.weaponId)
                if (loadout.none { it.id == w.id }) {
                    loadout.add(w)
                    activeWeaponIdx = loadout.lastIndex
                    magAmmo[w.id] = w.magSize
                    reserveAmmo[w.id] = w.magSize * 3
                } else {
                    activeWeaponIdx = loadout.indexOfFirst { it.id == w.id }
                    reserveAmmo[w.id] = (reserveAmmo[w.id] ?: 0) + w.magSize * 2
                }
                floatingTexts += FloatingText(item.x, item.y - 30f, w.nameEn, w.accentColor)
            }
        }
    }

    private fun updateLoot(dt: Float) {
        for (item in loots) {
            if (item.collected) continue
            item.bobPhase += dt * 4f
            if (hypot(playerX - item.x, (playerY - 64f) - item.y) <= 76f) {
                collectLootItem(item)
            }
        }
    }

    private fun checkMatchVictory() {
        if (isFiringRange) return
        if (isOnlineRoom && mode != GameModeId.DUNGEON_COOP) return
        val anyLeft = enemies.any { it.alive && it.kind != EnemyKind.TARGET_DUMMY }
        val wonSedoMno = mode == GameModeId.SEDO_MNO &&
            (kills >= sedoMnoTotalTarget || (sedoMnoSpawnedCount >= sedoMnoTotalTarget && !anyLeft))
        val wonStandard = mode != GameModeId.SEDO_MNO && !anyLeft
        if (wonSedoMno || wonStandard) {
            animState = PlayerAnimState.VICTORY
            finishMatch("VICTORY")
            if (isOnlineRoom) {
                onOnlineMatchVictory?.invoke(localUid)
            }
        }
    }

    private fun checkOnlineMatchVictory() {
        if (!isOnlineRoom || matchFinished || isFiringRange || hp <= 0) return
        when (mode) {
            GameModeId.TEAM_DEATHMATCH -> {
                val allyRemoteKills = remotePlayers
                    .filter { it.playerUid != localUid && it.team == localTeam }
                    .sumOf { it.kills.toInt() }
                val totalTeamKills = kills + allyRemoteKills
                val targetKills = if (remotePlayers.size <= 2) 10 else 15
                if (totalTeamKills >= targetKills) {
                    animState = PlayerAnimState.VICTORY
                    finishMatch("VICTORY")
                    onOnlineMatchVictory?.invoke("TEAM:$localTeam")
                }
            }
            GameModeId.DUO_SQUAD -> {
                if (matchElapsedSec > 3f && remotePlayers.any { !isTeammateTeam(it.team) } &&
                    remotePlayers.none { !isTeammateTeam(it.team) && it.alive }
                ) {
                    animState = PlayerAnimState.VICTORY
                    finishMatch("VICTORY")
                    onOnlineMatchVictory?.invoke("TEAM:$localTeam")
                }
            }
            GameModeId.BATTLE_ROYALE, GameModeId.SOLO_COMBAT, GameModeId.PVP_ARENA -> {
                if (matchElapsedSec > 3f && remotePlayers.size >= 2 &&
                    remotePlayers.count { it.alive } == 1 &&
                    remotePlayers.any { it.playerUid == localUid && it.alive }
                ) {
                    animState = PlayerAnimState.VICTORY
                    finishMatch("VICTORY")
                    onOnlineMatchVictory?.invoke(localUid)
                }
            }
            GameModeId.DUNGEON_COOP, GameModeId.SEDO_MNO -> Unit
        }
    }

    fun finishMatch(outcome: String) {
        if (matchFinished) return
        matchFinished = true
        if (outcome == "VICTORY" || outcome == "EXTRACTED") audio.playVictory() else audio.playDefeat()
        val stageRewardCoins = if (mode == GameModeId.DUNGEON_COOP && outcome == "VICTORY") {
            GameCatalog.stageByNumber(dungeonStageNumber ?: 1).rewardCoins
        } else 0
        val stageRewardXp = if (mode == GameModeId.DUNGEON_COOP && outcome == "VICTORY") {
            GameCatalog.stageByNumber(dungeonStageNumber ?: 1).rewardXp
        } else 0

        val totalCoins = coinsCollected + stageRewardCoins + kills * 8 + if (outcome == "VICTORY") 60 else 15
        val totalXp = stageRewardXp + kills * 18 + (damageDealt / 20) + if (outcome == "VICTORY") 120 else 35
        matchSummary = MatchSummary(
            outcome = outcome,
            kills = kills,
            deaths = deaths,
            damageDealt = damageDealt,
            coinsEarned = totalCoins,
            xpEarned = totalXp,
            durationSeconds = matchElapsedSec.toInt().coerceAtLeast(1),
            dungeonStage = if (mode == GameModeId.DUNGEON_COOP) dungeonStageNumber else null
        )
    }

    fun ingestRemoteEvents(events: List<RoomEvent>) {
        if (processedEventIds.size > 400) {
            val iter = processedEventIds.iterator()
            repeat(200) {
                if (iter.hasNext()) {
                    iter.next()
                    iter.remove()
                }
            }
        }
        for (ev in events) {
            if (ev.id in processedEventIds) continue
            processedEventIds.add(ev.id)
            if (ev.senderId == localUid) continue
            when (ev.eventType) {
                "SHOT" -> {
                    val w = GameCatalog.weaponById(ev.weaponId)
                    if (hypot(ev.x.toFloat() - playerX, ev.y.toFloat() - playerY) < 1200f) {
                        audio.playWeaponFire(w.category)
                    }
                    projectiles += Projectile(
                        id = nextId++,
                        ownerId = ev.senderId,
                        fromPlayer = false,
                        x = ev.x.toFloat(),
                        y = ev.y.toFloat(),
                        prevX = ev.x.toFloat(),
                        prevY = ev.y.toFloat(),
                        vx = ev.dx.toFloat(),
                        vy = ev.dy.toFloat(),
                        damage = 0,
                        critMultiplier = w.critMultiplier,
                        isExplosive = w.isExplosive,
                        color = w.accentColor,
                        isVisualOnly = true
                    )
                }
                "HIT" -> {
                    if (ev.targetUid == localUid) {
                        val weapon = GameCatalog.weaponById(ev.weaponId)
                        val maxTheoreticalHit = (weapon.damage * max(1, weapon.pellets) * weapon.critMultiplier).toInt().coerceAtLeast(35)
                        val validatedDmg = ev.damage.toInt().coerceIn(1, maxTheoreticalHit)
                        val attackerX = smoothedRemotePlayers[ev.senderId]?.x
                        applyPlayerDamage(validatedDmg, attackerUid = ev.senderId, sourceX = attackerX)
                    }
                }
                "ELIMINATE" -> {
                    if (ev.targetUid == localUid) {
                        kills++
                        floatingTexts += FloatingText(playerX, playerY - 125f, "ELIMINATED! +1", Color(0xFFF5A623))
                        checkOnlineMatchVictory()
                    }
                }
            }
        }
    }

    private fun spawnBurstParticles(x: Float, y: Float, color: Color, count: Int, speed: Float) {
        val cap = when (graphicsQuality) {
            GraphicsQuality.LOW -> 40
            GraphicsQuality.MEDIUM -> 95
            GraphicsQuality.HIGH -> 180
            GraphicsQuality.ULTRA -> 260
        }
        val actualCount = if (graphicsQuality == GraphicsQuality.LOW) (count / 2).coerceAtLeast(1) else count
        for (i in 0 until actualCount) {
            if (particles.size >= cap) particles.removeAt(0)
            // Deterministic radial fan distribution — crisp & consistent
            val a = (i.toFloat() / actualCount.toFloat()) * 2f * PI.toFloat() + 0.25f
            val s = speed * (0.55f + (i % 3) * 0.22f)
            particles += Particle(
                x = x,
                y = y,
                vx = cos(a) * s,
                vy = sin(a) * s - 45f,
                size = 3.5f + (i % 3) * 1.4f,
                color = color,
                life = 0.38f + (i % 3) * 0.1f,
                maxLife = 0.62f,
                gravity = 360f
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                pIter.remove()
                continue
            }
            pt.vy += pt.gravity * dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            if (pt.bounceGround) {
                val floorTarget = if (pt.y > groundY + 12f || !hasSurfaceSlabAt(pt.x)) tunnelFloorY else groundY
                if (pt.y >= floorTarget) {
                    pt.y = floorTarget
                    pt.vy = -pt.vy * 0.35f
                    pt.vx *= 0.65f
                }
            }
        }
        val tIter = floatingTexts.iterator()
        while (tIter.hasNext()) {
            val ft = tIter.next()
            ft.life -= dt
            ft.y -= 44f * dt
            if (ft.life <= 0f) tIter.remove()
        }
    }
}
