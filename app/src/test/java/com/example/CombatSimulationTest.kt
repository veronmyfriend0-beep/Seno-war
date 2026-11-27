package com.example

import com.example.data.GraphicsQuality
import com.example.engine.CombatWorld
import com.example.engine.EnemyKind
import com.example.engine.PlayerAnimState
import com.example.engine.PlayerInputState
import com.example.engine.SenoAudioEngine
import com.example.model.CharacterId
import com.example.model.GameCatalog
import com.example.model.GameModeId
import com.example.model.RoomEvent
import com.example.model.RoomPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatSimulationTest {

    private fun createRangeWorld(charId: CharacterId = CharacterId.SEDO): CombatWorld {
        val audio = SenoAudioEngine().apply { sfxEnabled = false; musicEnabled = false }
        return CombatWorld(
            mode = GameModeId.SOLO_COMBAT,
            map = GameCatalog.mapById("desert_battlefield"),
            characterId = charId,
            outfitId = if (charId == CharacterId.SEDO) "sedo_desert_ops" else "mno_shadow_rose",
            weaponSkinId = "desert_gold",
            dungeonStageNumber = null,
            isFiringRange = true,
            isOnlineRoom = false,
            roomId = null,
            localUid = "test_uid",
            audio = audio,
            graphicsQuality = GraphicsQuality.MEDIUM,
            bloodVfxIntensity = 0.8f
        )
    }

    private fun createOnlineWorld(mode: GameModeId, localUid: String = "alice"): CombatWorld {
        val audio = SenoAudioEngine().apply { sfxEnabled = false; musicEnabled = false }
        return CombatWorld(
            mode = mode,
            map = GameCatalog.mapById("desert_battlefield"),
            characterId = CharacterId.SEDO,
            outfitId = "sedo_desert_ops",
            weaponSkinId = "desert_gold",
            dungeonStageNumber = if (mode == GameModeId.DUNGEON_COOP) 1 else null,
            isFiringRange = false,
            isOnlineRoom = true,
            roomId = "room_test",
            localUid = localUid,
            audio = audio,
            graphicsQuality = GraphicsQuality.MEDIUM,
            bloodVfxIntensity = 0.8f
        )
    }

    @Test
    fun aimingWithoutFiringNeverConsumesAmmo() {
        val world = createRangeWorld(CharacterId.MNO)
        val initialMag = world.magAmmo.getValue(world.activeWeapon.id)
        repeat(20) {
            world.step(0.016f, PlayerInputState(aimAngle = 0.25f, firing = false))
        }
        assertEquals(initialMag, world.magAmmo.getValue(world.activeWeapon.id))
        assertEquals(0, world.shotsFired)
        assertTrue(world.facingRight)
    }

    @Test
    fun stanceChangesAdjustAccuracyAndHitboxHeight() {
        val world = createRangeWorld(CharacterId.SEDO)
        world.step(0.016f, PlayerInputState())
        val standSpread = world.currentSpreadRadians()
        val standShoulder = world.shoulderAnchorY()

        world.step(0.016f, PlayerInputState(crouchToggled = true))
        val crouchSpread = world.currentSpreadRadians()
        val crouchShoulder = world.shoulderAnchorY()
        assertEquals(PlayerAnimState.CROUCH, world.animState)
        assertTrue(crouchSpread < standSpread)
        assertTrue(crouchShoulder > standShoulder)

        world.step(0.016f, PlayerInputState(crawlToggled = true))
        val proneSpread = world.currentSpreadRadians()
        val proneShoulder = world.shoulderAnchorY()
        assertEquals(PlayerAnimState.CRAWL, world.animState)
        assertTrue(proneSpread < crouchSpread)
        assertTrue(proneShoulder > crouchShoulder)
    }

    @Test
    fun sniperSweptCollisionHitsTargetAndResetRequiresExplicitCommand() {
        val world = createRangeWorld(CharacterId.SEDO)
        // Select Horizon SR-90 directly (slot 2)
        world.step(0.016f, PlayerInputState(selectWeaponSlot = 2))
        assertEquals("horizon_sr", world.activeWeapon.id)

        // Position near Target #1 (x=780), clear any crates between
        world.props.forEach { it.destroyed = true }
        world.platforms.filter { it.isCover }.forEach { it.destroyed = true }
        world.playerX = 620f

        val target = world.enemies.first { it.kind == EnemyKind.TARGET_DUMMY }
        // Fire sniper shots directly at chest/head height until eliminated
        repeat(4) {
            world.step(0.016f, PlayerInputState(aimAngle = 0f, firing = true))
            repeat(65) {
                world.step(0.016f, PlayerInputState(aimAngle = 0f, firing = false))
            }
        }
        assertTrue("Target dummy should stay eliminated until explicit reset", !target.alive)
        assertTrue("Shots hit should be recorded accurately", world.shotsHit > 0)

        // Step 60 more frames — target must NOT randomly pop back
        repeat(60) {
            world.step(0.016f, PlayerInputState())
        }
        assertTrue(!target.alive)

        // Explicit reset command brings targets back on command
        world.step(0.016f, PlayerInputState(resetRangeTrigger = true))
        assertEquals(4, world.enemies.count { it.alive && it.kind == EnemyKind.TARGET_DUMMY })
    }

    @Test
    fun dungeonModeIsDeterministicAndNeverSpawnsBehindPlayer() {
        val audio = SenoAudioEngine().apply { sfxEnabled = false; musicEnabled = false }
        val world = CombatWorld(
            mode = GameModeId.DUNGEON_COOP,
            map = GameCatalog.mapById("desert_battlefield"),
            characterId = CharacterId.MNO,
            outfitId = "mno_shadow_rose",
            weaponSkinId = "desert_gold",
            dungeonStageNumber = 1,
            isFiringRange = false,
            isOnlineRoom = false,
            roomId = null,
            localUid = "test_uid",
            audio = audio,
            graphicsQuality = GraphicsQuality.HIGH,
            bloodVfxIntensity = 0.8f
        )
        assertTrue(world.enemies.all { it.x > world.playerX + 200f })
        val expectedCount = world.enemies.size
        world.step(0.016f, PlayerInputState())
        assertEquals(expectedCount, world.enemies.size)
    }

    @Test
    fun remoteShotTracerIsVisualOnlyAndDoesNotDoubleDamage() {
        val world = createOnlineWorld(GameModeId.BATTLE_ROYALE, localUid = "alice")
        world.playerX = 400f
        world.playerY = world.groundY

        val startHp = world.hp
        val startArmor = world.armor
        world.ingestRemoteEvents(
            listOf(
                RoomEvent(
                    id = "ev_shot_1",
                    roomId = "room_test",
                    senderId = "bob",
                    eventType = "SHOT",
                    x = 340.0,
                    y = world.shoulderAnchorY().toDouble(),
                    dx = 1200.0,
                    dy = 0.0,
                    weaponId = "kestrel_ar"
                )
            )
        )
        assertTrue(world.projectiles.any { it.isVisualOnly })
        repeat(10) { world.step(0.016f, PlayerInputState()) }
        assertEquals(startHp, world.hp)
        assertEquals(startArmor, world.armor)

        // Authoritative HIT event applies damage exactly once
        world.ingestRemoteEvents(
            listOf(
                RoomEvent(
                    id = "ev_hit_1",
                    roomId = "room_test",
                    senderId = "bob",
                    eventType = "HIT",
                    weaponId = "kestrel_ar",
                    damage = 28,
                    targetUid = "alice"
                )
            )
        )
        assertTrue(world.hp < startHp)
    }

    @Test
    fun friendlyFireIsBlockedInTdmAndDungeonCoop() {
        val tdmWorld = createOnlineWorld(GameModeId.TEAM_DEATHMATCH, localUid = "alice")
        tdmWorld.props.forEach { it.destroyed = true }
        tdmWorld.platforms.filter { it.isCover }.forEach { it.destroyed = true }
        var hitUid: String? = null
        tdmWorld.onHitNetworkPlayer = { uid, _, _ -> hitUid = uid }

        tdmWorld.updateRemotePlayers(
            listOf(
                RoomPlayer(playerUid = "alice", team = "ALPHA", x = 280.0, y = 760.0, alive = true),
                RoomPlayer(playerUid = "ally_bob", team = "ALPHA", x = 420.0, y = 760.0, alive = true),
                RoomPlayer(playerUid = "enemy_carl", team = "BRAVO", x = 540.0, y = 760.0, alive = true)
            )
        )
        // Fire straight right: passes through ally_bob, hits enemy_carl!
        tdmWorld.step(0.016f, PlayerInputState(aimAngle = 0f, firing = true))
        repeat(20) { tdmWorld.step(0.016f, PlayerInputState(aimAngle = 0f, firing = false)) }
        assertEquals("enemy_carl", hitUid)

        // Dungeon Co-op blocks all player-vs-player friendly fire
        val coopWorld = createOnlineWorld(GameModeId.DUNGEON_COOP, localUid = "alice")
        coopWorld.props.forEach { it.destroyed = true }
        coopWorld.platforms.filter { it.isCover }.forEach { it.destroyed = true }
        var coopHitUid: String? = null
        coopWorld.onHitNetworkPlayer = { uid, _, _ -> coopHitUid = uid }
        coopWorld.updateRemotePlayers(
            listOf(
                RoomPlayer(playerUid = "alice", team = "ALPHA", x = 280.0, y = 760.0, alive = true),
                RoomPlayer(playerUid = "ally_mno", team = "ALPHA", x = 400.0, y = 760.0, alive = true)
            )
        )
        coopWorld.step(0.016f, PlayerInputState(aimAngle = 0f, firing = true))
        repeat(10) { coopWorld.step(0.016f, PlayerInputState(aimAngle = 0f, firing = false)) }
        assertEquals(null, coopHitUid)
    }

    @Test
    fun eliminateEventCreditsKillerAndBrDefeatEndsMatchWhileTdmRespawns() {
        val brWorld = createOnlineWorld(GameModeId.BATTLE_ROYALE, localUid = "alice")
        var creditedKiller: String? = null
        brWorld.onEliminatedNetwork = { killer -> creditedKiller = killer }
        brWorld.armor = 0
        brWorld.applyPlayerDamage(150, attackerUid = "bob")
        assertEquals("bob", creditedKiller)
        assertTrue(brWorld.matchFinished)
        assertEquals("DEFEAT", brWorld.matchSummary?.outcome)

        // Killer receives ELIMINATE event -> kills++
        val killerWorld = createOnlineWorld(GameModeId.BATTLE_ROYALE, localUid = "bob")
        killerWorld.ingestRemoteEvents(
            listOf(
                RoomEvent(
                    id = "ev_elim_1",
                    roomId = "room_test",
                    senderId = "alice",
                    eventType = "ELIMINATE",
                    targetUid = "bob"
                )
            )
        )
        assertEquals(1, killerWorld.kills)

        // TDM enters respawn timer instead of immediate defeat
        val tdmWorld = createOnlineWorld(GameModeId.TEAM_DEATHMATCH, localUid = "alice")
        tdmWorld.armor = 0
        tdmWorld.applyPlayerDamage(150, attackerUid = "bob")
        assertFalse(tdmWorld.matchFinished)
        assertTrue(tdmWorld.respawnTimer > 0f)
    }

    @Test
    fun onlineDungeonCoopSpawnsEnemiesAndBoss() {
        val coopWorld = createOnlineWorld(GameModeId.DUNGEON_COOP, localUid = "alice")
        assertTrue(coopWorld.enemies.any { it.kind == EnemyKind.BOSS })
        assertTrue(coopWorld.enemies.size >= 5)
    }

    @Test
    fun jetpackFlightAscendsAndRechargesFuel() {
        val world = createRangeWorld(CharacterId.SEDO)
        val startY = world.playerY
        repeat(25) {
            world.step(0.016f, PlayerInputState(jetpackHeld = true))
        }
        assertTrue("Jetpack flight should lift player above surface groundY", world.playerY < startY - 25f)
        assertTrue("Jetpack should consume jetFuel while thrusting", world.jetFuel < world.maxJetFuel)

        val lowFuel = world.jetFuel
        repeat(80) {
            world.step(0.016f, PlayerInputState(jetpackHeld = false))
        }
        assertTrue("Jetpack fuel should recharge once released", world.jetFuel > lowFuel)
    }

    @Test
    fun undergroundTunnelShaftDropsToTunnelFloorAndJetpackExits() {
        val world = createRangeWorld(CharacterId.SEDO)
        // Position above Shaft 1 (x = 700..860)
        world.playerX = 780f
        world.playerY = world.groundY - 5f
        repeat(90) {
            world.step(0.016f, PlayerInputState())
        }
        assertEquals(world.tunnelFloorY, world.playerY, 1.5f)
        assertTrue(world.onGround)

        // Fly back up through the shaft with jetpack
        repeat(80) {
            world.step(0.016f, PlayerInputState(jetpackHeld = true))
        }
        assertTrue("Jetpack should fly operative back above surface groundY via shaft", world.playerY < world.groundY)
    }

    @Test
    fun energyDrinkAndMedkitBoostRegeneratesHealthAndDamageUpdatesTrail() {
        val world = createRangeWorld(CharacterId.SEDO)
        world.armor = 0
        world.applyPlayerDamage(40)
        assertEquals(60, world.hp)
        assertTrue("Damage trail starts at previous HP so health bar animates drain", world.visualHpTrail > world.hp)

        // Drink Energy Drink -> boostEnergy increases and regenerates HP over time
        val initialDrinks = world.energyDrinks
        world.step(0.016f, PlayerInputState(drinkTrigger = true))
        assertEquals(initialDrinks - 1, world.energyDrinks)
        assertTrue(world.boostEnergy > 30f)

        val hpAfterDrink = world.hp
        repeat(120) {
            world.step(0.016f, PlayerInputState())
        }
        assertTrue("Boost energy should passively regenerate HP over time", world.hp > hpAfterDrink)
    }
}
