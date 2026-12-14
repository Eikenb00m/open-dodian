package org.rsmod.content.skills.magic.runepouch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class RunePouchDeathTest {
    private val hook = RunePouchDeath()

    @Test
    fun GameTestState.`the pouch keeps its runes with the setting off`() =
        runDeathTest(carryPouch = true) {
            assertEquals(emptyList<InvObj>(), hook.empty(player, isPvpDeath = false))
            assertEquals(100, RunePouch.storedAmount(player, "obj.airrune"))
            assertEquals(50, RunePouch.storedAmount(player, "obj.firerune"))
        }

    @Test
    fun GameTestState.`the setting moves every rune into the death and none stay`() =
        runDeathTest(carryPouch = true) {
            player.setVarBit(SETTING, 1)

            val emptied = hook.empty(player, isPvpDeath = false)

            assertEquals(
                setOf(InvObj("obj.airrune", 100), InvObj("obj.firerune", 50)),
                emptied.toSet(),
            )
            assertEquals(2, emptied.size)
            assertEquals(0, RunePouch.storedAmount(player, "obj.airrune"))
            assertEquals(0, RunePouch.storedAmount(player, "obj.firerune"))
            assertEquals(emptyList<InvObj>(), hook.empty(player, isPvpDeath = false))
        }

    @Test
    fun GameTestState.`a pvp death always empties the pouch`() =
        runDeathTest(carryPouch = true) {
            val emptied = hook.empty(player, isPvpDeath = true)

            assertEquals(150, emptied.sumOf { it.count })
            assertEquals(0, RunePouch.storedAmount(player, "obj.airrune"))
        }

    @Test
    fun GameTestState.`nothing is taken without a carried pouch`() =
        runDeathTest(carryPouch = false) {
            player.setVarBit(SETTING, 1)

            assertEquals(emptyList<InvObj>(), hook.empty(player, isPvpDeath = true))
            assertEquals(100, RunePouch.storedAmount(player, "obj.airrune"))
        }

    @Test
    fun GameTestState.`a divine pouch fourth slot is emptied too`() =
        runDeathTest(carryPouch = false) {
            player.inv[0] = InvObj("obj.divine_rune_pouch", 1)
            RunePouch.setSlot(player, 3, "obj.waterrune", 7)
            player.setVarBit(SETTING, 1)

            val emptied = hook.empty(player, isPvpDeath = false)

            assertEquals(157, emptied.sumOf { it.count })
            assertEquals(0, RunePouch.storedAmount(player, "obj.waterrune"))
        }

    private fun GameTestState.runDeathTest(carryPouch: Boolean, body: GameTestScope.() -> Unit) =
        runGameTest {
            player.clearAllInvs()
            if (carryPouch) {
                player.inv[0] = InvObj("obj.bh_rune_pouch", 1)
            }
            RunePouch.setSlot(player, 0, "obj.airrune", 100)
            RunePouch.setSlot(player, 1, "obj.firerune", 50)
            body()
        }

    private companion object {
        const val SETTING = "varbit.emptyondeath_runepouch"
    }
}
