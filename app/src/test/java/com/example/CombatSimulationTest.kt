package com.example

import com.example.data.GraphicsQuality
import com.example.data.HudButtonOverride
import com.example.data.HudControlId
import com.example.data.decodeHudOverrides
import com.example.data.encodeHudOverrides
import com.example.engine.CombatWorld
import com.example.engine.DestructibleProp
import com.example.engine.EnemyKind
import com.example.engine.LootPickup
import com.example.engine.LootType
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatSimulationTest {

    private fun createRangeWorld(
        charId: CharacterId = CharacterId.SEDO,
        equippedWeaponIds: List<String> = listOf("kestrel_ar", "sandstorm_sg", "horizon_sr", "tactical_blade")
    ): CombatWorld {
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
            bloodVfxIntensity = 0.8f,
            equippedWeaponIds = equippedWeaponIds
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
        assertEquals(5, world.enemies.count { it.alive && it.kind == EnemyKind.TARGET_DUMMY })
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
                RoomPlayer(playerUid = "alice", team = "ALPHA", x = 280.0, y = 800.0, alive = true),
                RoomPlayer(playerUid = "ally_bob", team = "ALPHA", x = 420.0, y = 800.0, alive = true),
                RoomPlayer(playerUid = "enemy_carl", team = "BRAVO", x = 540.0, y = 800.0, alive = true)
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
                RoomPlayer(playerUid = "alice", team = "ALPHA", x = 280.0, y = 800.0, alive = true),
                RoomPlayer(playerUid = "ally_mno", team = "ALPHA", x = 400.0, y = 800.0, alive = true)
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
        assertEquals(4600f, world.worldWidth, 0.1f)
        // Position above Shaft 1 (x = 840..1000)
        world.playerX = 920f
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
        assertEquals(PlayerAnimState.HURT, world.animState)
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

    @Test
    fun tdmVictoryEmitsTeamWinnerAndOutgoingHitIsClampedAgainstCheating() {
        val tdmWorld = createOnlineWorld(GameModeId.TEAM_DEATHMATCH, localUid = "alice")
        var announcedWinner: String? = null
        tdmWorld.onOnlineMatchVictory = { announcedWinner = it }

        tdmWorld.updateRemotePlayers(
            listOf(
                RoomPlayer(playerUid = "alice", team = "ALPHA", kills = 15, x = 280.0, y = 800.0, alive = true),
                RoomPlayer(playerUid = "bob", team = "BRAVO", kills = 3, x = 800.0, y = 800.0, alive = true)
            )
        )
        tdmWorld.kills = 15
        tdmWorld.step(0.016f, PlayerInputState())
        assertEquals("TEAM:ALPHA", announcedWinner)

        // Tampered remote HIT event with 9999 damage for dune_pistol (max theoretical = 32) is clamped
        val victim = createOnlineWorld(GameModeId.BATTLE_ROYALE, localUid = "bob")
        victim.armor = 0
        victim.ingestRemoteEvents(
            listOf(
                RoomEvent(
                    id = "ev_cheat_1",
                    roomId = "room_test",
                    senderId = "cheater",
                    eventType = "HIT",
                    weaponId = "dune_pistol",
                    damage = 9999,
                    targetUid = "bob"
                )
            )
        )
        assertTrue("Clamped damage should not 1-shot 100HP victim with a pistol", victim.hp > 50)
    }

    @Test
    fun starterAndCustomEquippedWeaponsPopulateLoadoutAccurately() {
        val starterWorld = createOnlineWorld(GameModeId.SOLO_COMBAT)
        assertEquals(listOf("kestrel_ar", "dune_pistol", "tactical_blade"), starterWorld.loadout.map { it.id })

        val customWorld = createRangeWorld(
            charId = CharacterId.MNO,
            equippedWeaponIds = listOf("horizon_sr", "viper_smg", "tactical_blade")
        )
        assertEquals("horizon_sr", customWorld.activeWeapon.id)
        customWorld.step(0.016f, PlayerInputState(selectWeaponSlot = 1))
        assertEquals("viper_smg", customWorld.activeWeapon.id)
    }

    @Test
    fun allExtractedWeaponsHaveDedicatedAmmoAndMultiSlotBoxSwitchingWorks() {
        assertEquals(19, GameCatalog.weapons.size)
        val validBoxes = setOf("ammo_556", "ammo_762", "ammo_9mm", "ammo_300", "ammo_12g", "ammo_rpg", "ammo_melee")
        GameCatalog.weapons.forEach { w ->
            assertTrue("Weapon ${w.id} must have valid ammoBoxKey", w.ammoBoxKey in validBoxes)
            assertTrue("Weapon ${w.id} spriteKey should start with wpn_", w.spriteKey.startsWith("wpn_"))
        }

        // Start with 3 weapons, pick up additional weapons + dedicated ammo boxes in Firing Range
        val world = createRangeWorld(
            charId = CharacterId.SEDO,
            equippedWeaponIds = listOf("kestrel_ar", "akm_rifle", "dune_pistol", "pan_dragon", "frag_launcher")
        )
        assertEquals(5, world.loadout.size)
        // Switch directly by tapping box 4 (RPG-40)
        world.step(0.016f, PlayerInputState(selectWeaponSlot = 4))
        assertEquals("frag_launcher", world.activeWeapon.id)
        assertEquals(4, world.magAmmo.getValue("frag_launcher"))

        // Switch to slot 3 (Golden Dragon Pan) and verify melee
        world.step(0.016f, PlayerInputState(selectWeaponSlot = 3))
        assertEquals("pan_dragon", world.activeWeapon.id)
        assertTrue(world.activeWeapon.isMelee)

        // Verify 7.62mm ammo pickup refills akm_rifle specifically without altering 5.56mm reserve
        val initial556 = world.reserveAmmo.getValue("kestrel_ar")
        val initial762 = world.reserveAmmo.getValue("akm_rifle")
        world.loots.add(
            com.example.engine.LootPickup(
                id = 9999,
                x = world.playerX,
                y = world.playerY - 30f,
                type = com.example.engine.LootType.AMMO,
                ammoBoxKey = "ammo_762"
            )
        )
        world.step(0.016f, PlayerInputState())
        assertEquals(initial556, world.reserveAmmo.getValue("kestrel_ar"))
        assertTrue(world.reserveAmmo.getValue("akm_rifle") > initial762)
    }

    @Test
    fun sedoMnoModeSpawnsAllFourEnemyKindsAndFinishesWithVictoryOrDefeat() {
        val audio = SenoAudioEngine().apply { sfxEnabled = false; musicEnabled = false }
        val world = CombatWorld(
            mode = GameModeId.SEDO_MNO,
            map = GameCatalog.mapById("desert_battlefield"),
            characterId = CharacterId.MNO,
            outfitId = "mno_shadow_rose",
            weaponSkinId = "desert_gold",
            dungeonStageNumber = null,
            isFiringRange = false,
            isOnlineRoom = false,
            roomId = null,
            localUid = "test_uid",
            audio = audio,
            graphicsQuality = GraphicsQuality.ULTRA,
            bloodVfxIntensity = 0.8f
        )

        assertEquals(25, world.sedoMnoTotalTarget)
        assertTrue(world.enemies.any { it.kind == EnemyKind.VERON })
        assertTrue(world.enemies.any { it.kind == EnemyKind.SHARSHABIL })
        assertTrue(world.enemies.any { it.kind == EnemyKind.MASKMAN })
        assertTrue(world.enemies.any { it.kind == EnemyKind.SHADOW })

        // Step simulation long enough for enemies to patrol, jump, and fire without crashing
        repeat(150) {
            world.step(0.016f, PlayerInputState())
        }
        assertFalse(world.matchFinished)

        // Clear all enemies cleanly across waves until 25/25 kills triggers VICTORY
        world.props.forEach { it.destroyed = true }
        world.platforms.filter { it.isCover }.forEach { it.destroyed = true }
        world.step(0.016f, PlayerInputState(selectWeaponSlot = 0))
        var loopGuard = 0
        while (!world.matchFinished && world.kills < 25 && loopGuard++ < 4000) {
            world.hp = world.maxHp
            world.armor = 100
            val target = world.enemies.firstOrNull { it.alive }
            if (target == null) {
                world.step(0.016f, PlayerInputState())
                continue
            }
            world.playerX = if (target.x > 280f) target.x - 140f else (target.x + 140f).coerceAtMost(world.worldWidth - 80f)
            world.playerY = target.y
            world.playerVx = 0f
            world.playerVy = 0f
            world.facingRight = target.x >= world.playerX
            world.magAmmo[world.activeWeapon.id] = world.activeWeapon.magSize
            val aimToTarget = kotlin.math.atan2((target.y - 68f) - world.shoulderAnchorY(), target.x - world.playerX)
            world.step(0.016f, PlayerInputState(aimAngle = aimToTarget, firing = true))
            repeat(6) { world.step(0.016f, PlayerInputState(aimAngle = aimToTarget, firing = false)) }
        }
        assertTrue("SEDO_MNO should finish after 25 kills (kills=${world.kills}, spawned=${world.sedoMnoSpawnedCount})", world.matchFinished)
        assertEquals(25, world.kills)
        assertEquals("VICTORY", world.matchSummary?.outcome)

        // Separate instance: losing all HP triggers DEFEAT
        val defeatWorld = CombatWorld(
            mode = GameModeId.SEDO_MNO,
            map = GameCatalog.mapById("neon_cyber_city"),
            characterId = CharacterId.SEDO,
            outfitId = "sedo_desert_ops",
            weaponSkinId = "desert_gold",
            dungeonStageNumber = null,
            isFiringRange = false,
            isOnlineRoom = false,
            roomId = null,
            localUid = "test_uid",
            audio = audio,
            graphicsQuality = GraphicsQuality.HIGH,
            bloodVfxIntensity = 0.8f
        )
        defeatWorld.armor = 0
        defeatWorld.applyPlayerDamage(200)
        assertTrue(defeatWorld.matchFinished)
        assertEquals("DEFEAT", defeatWorld.matchSummary?.outcome)
    }

    @Test
    fun singleButtonWeaponCyclingCyclesThroughAllLoadoutSlots() {
        val world = createRangeWorld(
            charId = CharacterId.MNO,
            equippedWeaponIds = listOf("kestrel_ar", "sandstorm_sg", "tactical_blade")
        )
        assertEquals("kestrel_ar", world.activeWeapon.id)

        world.step(0.016f, PlayerInputState(switchWeaponTrigger = true))
        assertEquals("sandstorm_sg", world.activeWeapon.id)

        world.step(0.016f, PlayerInputState(switchWeaponTrigger = true))
        assertEquals("tactical_blade", world.activeWeapon.id)

        world.step(0.016f, PlayerInputState(switchWeaponTrigger = true))
        assertEquals("kestrel_ar", world.activeWeapon.id)
    }

    @Test
    fun characterMovementAndJetpackStayWithinWorldBoundsWithoutVanishing() {
        listOf(CharacterId.SEDO, CharacterId.MNO).forEach { charId ->
            val world = createRangeWorld(charId = charId)
            // Sprint right, jump, fly at ceiling, and descend across shaft
            repeat(120) { i ->
                world.step(
                    0.016f,
                    PlayerInputState(
                        moveX = 1f,
                        sprintHeld = true,
                        jumpPressed = i == 0,
                        jetpackHeld = i in 10..70
                    )
                )
                assertFalse("playerX should never be NaN", world.playerX.isNaN())
                assertFalse("playerY should never be NaN", world.playerY.isNaN())
                assertTrue("playerX must stay inside arena bounds", world.playerX in 72f..(world.worldWidth - 72f))
                assertTrue("playerY must stay inside vertical bounds", world.playerY in world.skyCeilingY..world.tunnelFloorY)
            }
        }
    }

    @Test
    fun adsModeTightensWeaponSpreadAndReloadProgressUpdates() {
        val world = createRangeWorld(CharacterId.SEDO)
        world.step(0.016f, PlayerInputState(adsActive = false))
        val hipSpread = world.currentSpreadRadians()

        world.step(0.016f, PlayerInputState(adsActive = true))
        assertTrue(world.adsActive)
        val adsSpread = world.currentSpreadRadians()
        assertTrue("ADS should tighten spread (hip=$hipSpread, ads=$adsSpread)", adsSpread < hipSpread * 0.6f)

        // Spend 2 rounds and trigger manual reload
        world.step(0.016f, PlayerInputState(firing = true))
        repeat(10) { world.step(0.016f, PlayerInputState()) }
        world.step(0.016f, PlayerInputState(reloadTrigger = true))
        assertTrue(world.reloadTimer > 0f)
        repeat(8) { world.step(0.016f, PlayerInputState()) }
        assertTrue("reloadProgress should advance smoothly between 0 and 1", world.reloadProgress in 0.01f..0.99f)
    }

    @Test
    fun interactTriggerCollectsNearbyLootAndOpensNearbyCrate() {
        val world = createRangeWorld(CharacterId.MNO)
        world.loots.clear()
        world.props.clear()

        val initialCoins = world.coinsCollected
        val loot = LootPickup(
            id = 8801,
            x = world.playerX + 125f,
            y = world.playerY - 40f,
            type = LootType.COIN,
            amount = 50
        )
        world.loots.add(loot)
        assertNotNull(world.findNearestInteractableHint(isArabic = false))

        world.step(0.016f, PlayerInputState(interactTrigger = true))
        assertTrue("Interact trigger should collect nearby loot within 195f", loot.collected)
        assertEquals(initialCoins + 50, world.coinsCollected)

        // Nearby crate opens on interactTrigger
        val crate = DestructibleProp(
            id = 8802,
            x = world.playerX + 110f,
            y = world.playerY - 64f,
            w = 56f,
            h = 64f,
            hp = 40,
            maxHp = 40,
            isExplosiveBarrel = false
        )
        world.props.add(crate)
        assertNotNull(world.findNearestInteractableHint(isArabic = true))
        world.step(0.016f, PlayerInputState(interactTrigger = true))
        assertTrue("Interact trigger should open nearby supply crate", crate.destroyed)
    }

    @Test
    fun defeatSetsDefeatStateAndProgressesCollapseTimer() {
        val world = createOnlineWorld(GameModeId.TEAM_DEATHMATCH, localUid = "alice")
        world.armor = 0
        world.applyPlayerDamage(200, attackerUid = "bob")
        assertEquals(PlayerAnimState.DEFEAT, world.animState)
        assertTrue(world.defeatAnimTimer > 0f)
        val initialCollapse = world.defeatAnimTimer
        repeat(15) { world.step(0.016f, PlayerInputState()) }
        assertTrue("defeatAnimTimer should smoothly advance while downed", world.defeatAnimTimer > initialCollapse)
    }

    @Test
    fun hudOverridesSerializationRoundTripAndClamping() {
        val original = mapOf(
            HudControlId.FIRE to HudButtonOverride(offsetX = 24.5f, offsetY = -18.25f, scale = 1.25f, alpha = 0.9f),
            HudControlId.ADS_SCOPE to HudButtonOverride(offsetX = -999f, offsetY = 500f, scale = 3.0f, alpha = 0.05f),
            HudControlId.INTERACT to HudButtonOverride(offsetX = 0f, offsetY = 12f, scale = 0.85f, alpha = 0.75f)
        )
        val encoded = encodeHudOverrides(original)
        val decoded = decodeHudOverrides(encoded)
        assertEquals(3, decoded.size)
        assertEquals(24.5f, decoded.getValue(HudControlId.FIRE).offsetX, 0.01f)
        assertEquals(-18.25f, decoded.getValue(HudControlId.FIRE).offsetY, 0.01f)
        assertEquals(1.25f, decoded.getValue(HudControlId.FIRE).scale, 0.01f)
        // Verify clamping bounds
        val clampedAds = decoded.getValue(HudControlId.ADS_SCOPE)
        assertEquals(-260f, clampedAds.offsetX, 0.01f)
        assertEquals(260f, clampedAds.offsetY, 0.01f)
        assertEquals(1.60f, clampedAds.scale, 0.01f)
        assertEquals(0.30f, clampedAds.alpha, 0.01f)
    }
}
