package org.rsmod.content.other.skillcapes

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

/* Obj transaction system is not thread-safe. */
@Execution(ExecutionMode.SAME_THREAD)
class MaxCapePurchaseTest {
    @Test
    fun GameTestState.`buying takes the price and gives cape and hood`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + 7)

        val sale = sell()

        assertEquals(MaxCapeSale.Bought, sale)
        assertEquals(7, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`too few coins reports the missing amount and moves nothing`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE - 1_000)

        val sale = sell()

        assertEquals(MaxCapeSale.MissingCoins(1_000), sale)
        assertEquals(MAX_CAPE_PRICE - 1_000, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`no coins at all is missing the full price`() = runGameTest {
        player.clearInv()

        assertEquals(MaxCapeSale.MissingCoins(MAX_CAPE_PRICE), sell())
        assertEquals(0, player.inv.occupiedSpace())
    }

    @Test
    fun GameTestState.`one free slot is not enough with coins to spare`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + 1)
        fillAllBut(freeSlots = 1)

        val sale = sell()

        assertEquals(MaxCapeSale.NoSpace(2), sale)
        assertEquals(MAX_CAPE_PRICE + 1, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`exactly the price needs only one free slot`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE)
        fillAllBut(freeSlots = 1)

        val sale = sell()

        assertEquals(MaxCapeSale.Bought, sale)
        assertEquals(0, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`exactly the price with a full pack keeps the coins`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE)
        fillAllBut(freeSlots = 0)

        val sale = sell()

        assertEquals(MaxCapeSale.NoSpace(1), sale)
        assertEquals(MAX_CAPE_PRICE, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`buying twice in a row sells a second cape only to someone who can pay`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + MAX_CAPE_PRICE / 2)

        assertEquals(MaxCapeSale.Bought, sell())
        val second = sell()

        assertTrue(second is MaxCapeSale.MissingCoins)
        assertEquals(MAX_CAPE_PRICE / 2, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`total level counts the base levels of the 21 skills`() = runGameTest {
        assertFalse(player.hasMaxTotal())
        for (stat in ALL_STATS) {
            player.statMap.setBaseLevel(stat, 99)
        }
        assertTrue(player.hasMaxTotal())
        player.statMap.setBaseLevel(ALL_STATS.first(), 98)
        assertEquals(MAX_TOTAL_LEVEL - 1, player.totalLevel())
        assertFalse(player.hasMaxTotal())
    }

    private fun GameTestScope.sell(): MaxCapeSale {
        var sale: MaxCapeSale? = null
        player.withProtectedAccess { sale = buyMaxCape() }
        return checkNotNull(sale)
    }

    private fun obj(name: String, count: Int) = InvObj(name, count)

    private fun GameTestScope.fillAllBut(freeSlots: Int) {
        for (slot in 1 until player.inv.size - freeSlots) {
            player.inv[slot] = obj(FILLER, 1)
        }
    }

    private companion object {
        const val COINS = "obj.coins"
        const val FILLER = "obj.beer"
        val ALL_STATS =
            listOf(
                "stat.attack", "stat.defence", "stat.strength", "stat.hitpoints", "stat.ranged",
                "stat.prayer", "stat.magic", "stat.cooking", "stat.woodcutting", "stat.fletching",
                "stat.fishing", "stat.firemaking", "stat.crafting", "stat.smithing", "stat.mining",
                "stat.herblore", "stat.agility", "stat.thieving", "stat.slayer", "stat.farming",
                "stat.runecrafting",
            )
    }
}
