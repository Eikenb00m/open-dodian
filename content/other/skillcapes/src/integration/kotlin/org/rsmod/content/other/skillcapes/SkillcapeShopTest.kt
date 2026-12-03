package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.shops.operation.StandardShopOperations
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.shop.Shop

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class SkillcapeShopTest {
    @Test
    fun GameTestState.`buying below level 99 is refused before any item moves`() = runGameTest {
        val delegate = RecordingOperations()
        val shop = openCapeShop()
        player.inv[0] = InvObj(COINS, 5_000_000)
        player.statMap.setBaseLevel(STAT, 98)

        operations(delegate).shopBuy(player, player.inv, shop, slot = 0, request = 1)

        assertEquals(0, delegate.buys)
        assertEquals(5_000_000, player.inv.count(COINS))
        assertEquals(0, player.inv.count(CAPE))
        assertEquals(1, shop.inv.count(CAPE))
        assertMessageSent("You need level 99 Ranged to buy this cape.")
    }

    @Test
    fun GameTestState.`buying at level 99 goes through to the shop`() = runGameTest {
        val delegate = RecordingOperations()
        val shop = openCapeShop()
        player.statMap.setBaseLevel(STAT, 99)

        operations(delegate).shopBuy(player, player.inv, shop, slot = 0, request = 1)

        assertEquals(1, delegate.buys)
    }

    @Test
    fun GameTestState.`trimmed cape in the shop needs 50 million xp`() = runGameTest {
        val delegate = RecordingOperations()
        val shop = openCapeShop(TRIMMED)
        player.statMap.setBaseLevel(STAT, 99)
        player.statMap.setXP(STAT, 13_034_431)
        val rules = SkillcapeShopRules { 50_000_000 }

        SkillcapeShopOperations(delegate, rules).shopBuy(player, player.inv, shop, 0, 1)
        assertEquals(0, delegate.buys)
        assertMessageSent("You need 50 million Ranged experience to buy this cape.")

        player.statMap.setXP(STAT, 50_000_000)
        SkillcapeShopOperations(delegate, rules).shopBuy(player, player.inv, shop, 0, 1)
        assertEquals(1, delegate.buys)
    }

    private fun operations(delegate: StandardShopOperations) =
        SkillcapeShopOperations(delegate, SkillcapeShopRules())

    private fun GameTestScope.openCapeShop(obj: String = CAPE): Shop {
        val inv = Inventory.create(SHOP_INV)
        inv[0] = InvObj(obj, 1)
        return Shop(inv, "currency.standard_gp", 100.0, 100.0, 0.0)
    }

    private class RecordingOperations : StandardShopOperations {
        var buys = 0

        override fun shopBuy(player: Player, sideInv: Inventory, shop: Shop, slot: Int, request: Int) {
            buys++
        }

        override fun examineShopValue(player: Player, shop: Shop, slot: Int) = Unit

        override fun examineInvValue(player: Player, sideInv: Inventory, shop: Shop, slot: Int) = Unit

        override fun invSell(player: Player, sideInv: Inventory, shop: Shop, slot: Int, request: Int) =
            Unit

        override fun examineDesc(player: Player, inv: Inventory, shop: Shop, slot: Int) = Unit
    }

    private companion object {
        const val SHOP_INV = "inv.ranging_guild_armourshop_skillcape"
        const val CAPE = "obj.skillcape_ranging"
        const val TRIMMED = "obj.skillcape_ranging_trimmed"
        const val COINS = "obj.coins"
        const val STAT = "stat.ranged"
    }
}
