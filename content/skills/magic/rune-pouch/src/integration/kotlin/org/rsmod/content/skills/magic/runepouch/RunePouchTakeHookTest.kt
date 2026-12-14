package org.rsmod.content.skills.magic.runepouch

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import dev.openrune.types.ItemServerType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class RunePouchTakeHookTest {
    private val hook = RunePouchTakeHook()

    @Test
    fun GameTestState.`runes join a matching pouch slot with the setting on`() =
        runPouchTest {
            assertTrue(hook.canStore(player, AIR, 40))
            assertTrue(hook.store(player, AIR, 40))

            assertEquals(140, RunePouch.storedAmount(player, "obj.airrune"))
            assertEquals(50, RunePouch.storedAmount(player, "obj.firerune"))
        }

    @Test
    fun GameTestState.`the setting off leaves the runes alone`() =
        runPouchTest {
            player.setVarBit(SETTING, 0)

            assertFalse(hook.canStore(player, AIR, 40))
            assertFalse(hook.store(player, AIR, 40))
            assertEquals(100, RunePouch.storedAmount(player, "obj.airrune"))
        }

    @Test
    fun GameTestState.`a rune the pouch does not hold is left alone`() =
        runPouchTest {
            assertFalse(hook.store(player, WATER, 40))
            assertEquals(0, RunePouch.storedAmount(player, "obj.waterrune"))
            assertEquals(null, RunePouch.slot(player, 2))
        }

    @Test
    fun GameTestState.`nothing is stored without a carried pouch`() =
        runPouchTest {
            player.inv[0] = null

            assertFalse(hook.canStore(player, AIR, 40))
            assertFalse(hook.store(player, AIR, 40))
            assertEquals(100, RunePouch.storedAmount(player, "obj.airrune"))
        }

    @Test
    fun GameTestState.`a stack over the capacity is left whole`() =
        runPouchTest {
            RunePouch.setSlot(player, 0, "obj.airrune", RunePouch.CAPACITY - 10)

            assertFalse(hook.store(player, AIR, 11))
            assertEquals(RunePouch.CAPACITY - 10, RunePouch.storedAmount(player, "obj.airrune"))
            assertTrue(hook.store(player, AIR, 10))
            assertEquals(RunePouch.CAPACITY, RunePouch.storedAmount(player, "obj.airrune"))
        }

    @Test
    fun GameTestState.`items that are not runes are never stored`() =
        runPouchTest {
            val arrow = item("obj.bronze_arrow")

            assertFalse(hook.canStore(player, arrow, 5))
        }

    private fun item(name: String): ItemServerType =
        checkNotNull(ServerCacheManager.getItem(name.asRSCM(RSCMType.OBJ)))

    private val AIR get() = item("obj.airrune")
    private val WATER get() = item("obj.waterrune")

    private fun GameTestState.runPouchTest(body: GameTestScope.() -> Unit) = runGameTest {
        player.clearAllInvs()
        player.inv[0] = InvObj("obj.bh_rune_pouch", 1)
        player.setVarBit(SETTING, 1)
        RunePouch.setSlot(player, 0, "obj.airrune", 100)
        RunePouch.setSlot(player, 1, "obj.firerune", 50)
        body()
    }

    private companion object {
        const val SETTING = "varbit.take_runes_toggle"
    }
}
