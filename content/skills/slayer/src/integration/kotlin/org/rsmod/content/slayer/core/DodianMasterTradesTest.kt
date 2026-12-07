package org.rsmod.content.slayer.core

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.api.testing.GameTestState
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class DodianMasterTradesTest {
    private fun item(symbol: String) = ServerCacheManager.getItem(symbol.asRSCM(RSCMType.OBJ))!!

    private fun Player.giveTask() {
        VarPlayerIntMapSetter.set(this, "varp.slayer_target", 1)
        VarPlayerIntMapSetter.set(this, "varp.slayer_count", 10)
    }

    private fun Player.coins(): Int = inv.count("obj.coins")

    @Test
    fun GameTestState.`cancelling takes exactly the fee and clears the task`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 150_000)
        player.giveTask()

        assertTrue(DodianMasterTrades.cancelTask(player, 100_000))

        assertEquals(50_000, player.coins())
        assertEquals(0, player.vars["varp.slayer_target"])
        assertEquals(0, player.vars["varp.slayer_count"])
    }

    @Test
    fun GameTestState.`cancelling with too few coins changes nothing`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 99_999)
        player.giveTask()

        assertFalse(DodianMasterTrades.cancelTask(player, 100_000))

        assertEquals(99_999, player.coins())
        assertEquals(1, player.vars["varp.slayer_target"])
        assertEquals(10, player.vars["varp.slayer_count"])
    }

    @Test
    fun GameTestState.`cancelling twice only charges once`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 300_000)
        player.giveTask()

        assertTrue(DodianMasterTrades.cancelTask(player, 100_000))
        assertFalse(DodianMasterTrades.cancelTask(player, 100_000))

        assertEquals(200_000, player.coins())
    }

    @Test
    fun GameTestState.`cancelling without a task costs nothing`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 300_000)

        assertFalse(DodianMasterTrades.cancelTask(player, 100_000))

        assertEquals(300_000, player.coins())
    }

    @Test
    fun GameTestState.`a slayer helmet is swapped for the imbued one for two million`() =
        runGameTest {
            val helm = item("obj.slayer_helm")
            player.clearInv()
            player.inv[0] = InvObj(item("obj.coins"), 2_500_000)
            player.inv[1] = InvObj(helm, 1)

            assertTrue(DodianMasterTrades.upgrade(player))

            assertEquals(500_000, player.coins())
            assertEquals(0, player.inv.count("obj.slayer_helm"))
            assertEquals(1, player.inv.count("obj.slayer_helm_i"))
        }

    @Test
    fun GameTestState.`a black mask is swapped for the imbued one`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 2_000_000)
        player.inv[1] = InvObj(item("obj.harmless_black_mask"), 1)

        assertTrue(DodianMasterTrades.upgrade(player))

        assertEquals(0, player.coins())
        assertEquals(0, player.inv.count("obj.harmless_black_mask"))
        assertEquals(1, player.inv.count("obj.nzone_black_mask"))
    }

    @Test
    fun GameTestState.`upgrading with too few coins keeps the item and the coins`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 1_999_999)
        player.inv[1] = InvObj(item("obj.slayer_helm"), 1)

        assertFalse(DodianMasterTrades.upgrade(player))

        assertEquals(1_999_999, player.coins())
        assertEquals(1, player.inv.count("obj.slayer_helm"))
        assertEquals(0, player.inv.count("obj.slayer_helm_i"))
    }

    @Test
    fun GameTestState.`upgrading without an item takes no coins`() = runGameTest {
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 5_000_000)

        assertFalse(DodianMasterTrades.upgrade(player))

        assertEquals(5_000_000, player.coins())
    }

    @Test
    fun GameTestState.`upgrading works when the inventory is otherwise full`() = runGameTest {
        val logs = item("obj.logs")
        player.clearInv()
        player.inv[0] = InvObj(item("obj.coins"), 2_000_000)
        player.inv[1] = InvObj(item("obj.slayer_helm"), 1)
        for (slot in 2 until player.inv.size) {
            player.inv[slot] = InvObj(logs, 1)
        }

        assertTrue(DodianMasterTrades.upgrade(player))

        assertEquals(1, player.inv.count("obj.slayer_helm_i"))
        assertEquals(0, player.coins())
    }

    @Test
    fun `cancel fees follow the master`() {
        assertEquals(100_000, DodianMasterTrades.cancelCost(2))
        assertEquals(250_000, DodianMasterTrades.cancelCost(3))
        assertEquals(500_000, DodianMasterTrades.cancelCost(5))
        assertEquals(100_000, DodianMasterTrades.cancelCost(null))
    }
}
