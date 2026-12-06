package org.rsmod.content.other.skillcapes

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.api.testing.GameTestState
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory

class SkillcapeShopStockTest {
    @Test
    fun GameTestState.`only capes of level 99 skills are offered`() = runGameTest {
        player.statMap.setBaseLevel(RANGED, 99)
        player.statMap.setBaseLevel(COOKING, 98)

        assertEquals(listOf(RANGED_CAPE), stock().capesFor(player).map { it.id })
    }

    @Test
    fun GameTestState.`50 million xp turns the cape into its trimmed version`() = runGameTest {
        player.statMap.setBaseLevel(RANGED, 99)
        player.statMap.setBaseLevel(COOKING, 99)
        player.statMap.setXP(RANGED, 50_000_000)
        player.statMap.setXP(COOKING, 49_999_999)

        assertEquals(listOf(RANGED_TRIMMED, COOKING_CAPE), stock().capesFor(player).map { it.id })
    }

    @Test
    fun GameTestState.`restock replaces whatever the shop held`() = runGameTest {
        player.statMap.setBaseLevel(COOKING, 99)
        val inv = Inventory.create(SHOP_INV)
        inv[0] = InvObj("obj.skillcape_ranging", 1)
        inv[5] = InvObj("obj.skillcape_ranging_trimmed", 3)

        assertEquals(1, stock().restock(player, inv))
        assertEquals(InvObj("obj.skillcape_cooking", 1), inv[0])
        assertEquals(1, inv.objs.count { it != null })
    }

    @Test
    fun GameTestState.`no 99 means an empty shop`() = runGameTest {
        assertEquals(0, stock().restock(player, Inventory.create(SHOP_INV)))
    }

    private fun stock(): SkillcapeShopStock {
        val trims = mapOf(RANGED_CAPE to RANGED_TRIMMED, COOKING_CAPE to COOKING_TRIMMED)
        return SkillcapeShopStock(
            capes = listOf(RANGED_CAPE, COOKING_CAPE).map { obj(it) },
            trimmedOf = { cape -> trims[cape.id]?.let { obj(it) } },
            trimmedXp = { 50_000_000 },
        )
    }

    private fun obj(id: Int) = checkNotNull(ServerCacheManager.getItem(id))

    private companion object {
        const val SHOP_INV = "inv.dodian_cape_shop"
        const val RANGED = "stat.ranged"
        const val COOKING = "stat.cooking"
        val RANGED_CAPE = "obj.skillcape_ranging".asRSCM(RSCMType.OBJ)
        val RANGED_TRIMMED = "obj.skillcape_ranging_trimmed".asRSCM(RSCMType.OBJ)
        val COOKING_CAPE = "obj.skillcape_cooking".asRSCM(RSCMType.OBJ)
        val COOKING_TRIMMED = "obj.skillcape_cooking_trimmed".asRSCM(RSCMType.OBJ)
    }
}
