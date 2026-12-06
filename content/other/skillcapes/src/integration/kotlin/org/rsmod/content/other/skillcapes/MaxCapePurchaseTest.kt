package org.rsmod.content.other.skillcapes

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

        val sale = sell(SkillCape.MAX)

        assertEquals(CapeSale.Bought, sale)
        assertEquals(7, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
        assertEquals(0, player.inv.count(SKILLER_CAPE))
    }

    @Test
    fun GameTestState.`buying the max cape twice takes two prices and gives two capes`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE * 2)

        assertEquals(CapeSale.Bought, sell(SkillCape.MAX))
        assertEquals(CapeSale.Bought, sell(SkillCape.MAX))

        assertEquals(0, player.inv.count(COINS))
        assertEquals(2, player.inv.count(MAX_CAPE))
        assertEquals(2, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`too few coins reports the missing amount and moves nothing`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE - 1_000)

        val sale = sell(SkillCape.MAX)

        assertEquals(CapeSale.MissingCoins(1_000), sale)
        assertEquals(MAX_CAPE_PRICE - 1_000, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`no coins at all is missing the full price`() = runGameTest {
        player.clearInv()

        assertEquals(CapeSale.MissingCoins(MAX_CAPE_PRICE), sell(SkillCape.MAX))
        assertEquals(0, player.inv.occupiedSpace())
    }

    @Test
    fun GameTestState.`one free slot is not enough with coins to spare`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + 1)
        fillAllBut(freeSlots = 1)

        val sale = sell(SkillCape.MAX)

        assertEquals(CapeSale.NoSpace(2), sale)
        assertEquals(MAX_CAPE_PRICE + 1, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`exactly the price needs only one free slot`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE)
        fillAllBut(freeSlots = 1)

        val sale = sell(SkillCape.MAX)

        assertEquals(CapeSale.Bought, sale)
        assertEquals(0, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`exactly the price with a full pack keeps the coins`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE)
        fillAllBut(freeSlots = 0)

        val sale = sell(SkillCape.MAX)

        assertEquals(CapeSale.NoSpace(1), sale)
        assertEquals(MAX_CAPE_PRICE, player.inv.count(COINS))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`buying twice in a row sells a second cape only to someone who can pay`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + MAX_CAPE_PRICE / 2)

        assertEquals(CapeSale.Bought, sell(SkillCape.MAX))
        val second = sell(SkillCape.MAX)

        assertTrue(second is CapeSale.MissingCoins)
        assertEquals(MAX_CAPE_PRICE / 2, player.inv.count(COINS))
        assertEquals(1, player.inv.count(MAX_CAPE))
        assertEquals(1, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`skiller max cape takes the price and gives only the cape`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + 7)

        val sale = sell(SkillCape.SKILLER)

        assertEquals(CapeSale.Bought, sale)
        assertEquals(7, player.inv.count(COINS))
        assertEquals(1, player.inv.count(SKILLER_CAPE))
        assertEquals(0, player.inv.count(MAX_CAPE))
        assertEquals(0, player.inv.count(MAX_HOOD))
    }

    @Test
    fun GameTestState.`skiller max cape with exactly the price and a full pack succeeds`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE)
        fillAllBut(freeSlots = 0)

        val sale = sell(SkillCape.SKILLER)

        assertEquals(CapeSale.Bought, sale)
        assertEquals(0, player.inv.count(COINS))
        assertEquals(1, player.inv.count(SKILLER_CAPE))
    }

    @Test
    fun GameTestState.`skiller max cape with coins to spare and a full pack keeps everything`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE + 1)
        fillAllBut(freeSlots = 0)

        val sale = sell(SkillCape.SKILLER)

        assertEquals(CapeSale.NoSpace(1), sale)
        assertEquals(MAX_CAPE_PRICE + 1, player.inv.count(COINS))
        assertEquals(0, player.inv.count(SKILLER_CAPE))
    }

    @Test
    fun GameTestState.`skiller max cape with too few coins reports the missing amount and moves nothing`() =
        runGameTest {
            player.clearInv()
            player.inv[0] = obj(COINS, MAX_CAPE_PRICE - 1_000)

            val sale = sell(SkillCape.SKILLER)

            assertEquals(CapeSale.MissingCoins(1_000), sale)
            assertEquals(MAX_CAPE_PRICE - 1_000, player.inv.count(COINS))
            assertEquals(0, player.inv.count(SKILLER_CAPE))
        }

    @Test
    fun GameTestState.`buying the skiller max cape twice takes two prices and gives two capes`() = runGameTest {
        player.clearInv()
        player.inv[0] = obj(COINS, MAX_CAPE_PRICE * 2)

        assertEquals(CapeSale.Bought, sell(SkillCape.SKILLER))
        assertEquals(CapeSale.Bought, sell(SkillCape.SKILLER))

        assertEquals(0, player.inv.count(COINS))
        assertEquals(2, player.inv.count(SKILLER_CAPE))
    }

    @Test
    fun GameTestState.`total level counts the base levels of the 20 skills and not farming`() = runGameTest {
        assertFalse(player.hasMaxTotal())
        for (stat in MAX_CAPE_STATS) {
            player.statMap.setBaseLevel(stat, 99)
        }
        assertTrue(player.hasMaxTotal())
        player.statMap.setBaseLevel("stat.farming", 1)
        assertTrue(player.hasMaxTotal())
        player.statMap.setBaseLevel(MAX_CAPE_STATS.first(), 98)
        assertEquals(MAX_TOTAL_LEVEL - 1, player.totalLevel())
        assertFalse(player.hasMaxTotal())
    }

    @Test
    fun GameTestState.`skiller requirements are met with 99 non-combat and combat locked`() = runGameTest {
        setSkillerLevels()

        assertTrue(player.qualifiesForSkillerCape())
        assertFalse(player.hasMaxTotal())
    }

    @Test
    fun GameTestState.`skiller requirements fail when one combat skill is above level one`() = runGameTest {
        setSkillerLevels()
        player.statMap.setBaseLevel("stat.prayer", 2)

        assertFalse(player.qualifiesForSkillerCape())
    }

    @Test
    fun GameTestState.`skiller requirements fail when hitpoints is not exactly ten`() = runGameTest {
        setSkillerLevels()
        player.statMap.setBaseLevel("stat.hitpoints", 11)

        assertFalse(player.qualifiesForSkillerCape())
    }

    @Test
    fun GameTestState.`skiller requirements fail when one non-combat skill is below 99`() = runGameTest {
        setSkillerLevels()
        player.statMap.setBaseLevel("stat.runecrafting", 98)

        assertFalse(player.qualifiesForSkillerCape())
    }

    @Test
    fun GameTestState.`skiller requirements ignore slayer`() = runGameTest {
        setSkillerLevels()
        player.statMap.setBaseLevel("stat.slayer", 50)

        assertTrue(player.qualifiesForSkillerCape())
    }

    private fun GameTestScope.setSkillerLevels() {
        for (stat in NON_COMBAT_STATS) {
            player.statMap.setBaseLevel(stat, 99)
        }
        for (stat in LOCKED_COMBAT_STATS) {
            player.statMap.setBaseLevel(stat, 1)
        }
        player.statMap.setBaseLevel("stat.hitpoints", 10)
    }

    private fun GameTestScope.sell(cape: SkillCape): CapeSale {
        var sale: CapeSale? = null
        player.withProtectedAccess { sale = buyCape(cape) }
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
        val LOCKED_COMBAT_STATS =
            listOf(
                "stat.attack", "stat.strength", "stat.defence", "stat.ranged", "stat.prayer",
                "stat.magic",
            )
        val NON_COMBAT_STATS =
            listOf(
                "stat.cooking", "stat.woodcutting", "stat.fletching", "stat.fishing",
                "stat.firemaking", "stat.crafting", "stat.smithing", "stat.mining",
                "stat.herblore", "stat.agility", "stat.thieving", "stat.runecrafting",
            )
        val MAX_CAPE_STATS =
            listOf(
                "stat.attack", "stat.defence", "stat.strength", "stat.hitpoints", "stat.ranged",
                "stat.prayer", "stat.magic", "stat.cooking", "stat.woodcutting", "stat.fletching",
                "stat.fishing", "stat.firemaking", "stat.crafting", "stat.smithing", "stat.mining",
                "stat.herblore", "stat.agility", "stat.thieving", "stat.slayer", "stat.runecrafting",
            )
    }
}
