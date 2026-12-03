package com.example

import com.example.model.CosmeticType
import com.example.model.GameCatalog
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun catalogIdsAndPricingAreValidAndContainExpandedCosmetics() {
        assertEquals(GameCatalog.weapons.size, GameCatalog.weapons.map { it.id }.distinct().size)
        assertEquals(GameCatalog.storeItems.size, GameCatalog.storeItems.map { it.id }.distinct().size)
        assertEquals(GameCatalog.maps.size, GameCatalog.maps.map { it.id }.distinct().size)

        assertTrue(GameCatalog.storeItems.all { it.priceCoins >= 0 })
        val outfits = GameCatalog.storeItems.filter { it.type == CosmeticType.OUTFIT }
        assertTrue("Expected at least 50 outfits in catalog", outfits.size >= 50)
        assertTrue(outfits.any { it.id == "outfit_seno_dragon_gold_m" })
        assertTrue(outfits.any { it.id == "outfit_mno_dress_angel" })
        assertTrue(outfits.any { it.id == "outfit_mascot_stitch" })

        val skins = GameCatalog.storeItems.filter { it.type == CosmeticType.WEAPON_SKIN }
        assertTrue(skins.any { it.id == "cyber_emerald" && it.priceCoins == 2200 })
        assertTrue(skins.any { it.id == "plasma_violet" && it.priceCoins == 3200 })
        assertTrue(skins.any { it.id == "dragon_gold_alloy" && it.priceCoins == 4500 })
    }
}
