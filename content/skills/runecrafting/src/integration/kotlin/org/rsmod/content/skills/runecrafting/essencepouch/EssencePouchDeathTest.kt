package org.rsmod.content.skills.runecrafting.essencepouch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.rsmod.api.testing.GameTestState
import org.rsmod.api.testing.scope.GameTestScope
import org.rsmod.game.inv.InvObj

@Execution(ExecutionMode.SAME_THREAD)
class EssencePouchDeathTest {
    private val hook = EssencePouchDeath()

    @Test
    fun GameTestState.`pouches keep their essence with the setting off`() =
        runDeathTest(carrySmall = true, carryGiant = true) {
            assertEquals(emptyList<InvObj>(), hook.empty(player, isPvpDeath = false))
            assertEquals(3, EssencePouch.storedAmount(player, EssencePouch.Tier.Small))
            assertEquals(5, EssencePouch.storedAmount(player, EssencePouch.Tier.Giant))
        }

    @Test
    fun GameTestState.`the setting moves all essence into the death and none stays`() =
        runDeathTest(carrySmall = true, carryGiant = true) {
            player.setVarBit(SETTING, 1)

            val emptied = hook.empty(player, isPvpDeath = false)

            assertEquals(
                setOf(InvObj(EssencePouch.RUNE_ESSENCE, 3), InvObj(EssencePouch.PURE_ESSENCE, 5)),
                emptied.toSet(),
            )
            assertEquals(0, EssencePouch.storedAmount(player, EssencePouch.Tier.Small))
            assertEquals(0, EssencePouch.storedAmount(player, EssencePouch.Tier.Giant))
            assertEquals(null, EssencePouch.storedEssenceTypeName(player, EssencePouch.Tier.Giant))
            assertEquals(emptyList<InvObj>(), hook.empty(player, isPvpDeath = false))
        }

    @Test
    fun GameTestState.`a pvp death always empties the pouches`() =
        runDeathTest(carrySmall = true, carryGiant = true) {
            assertEquals(8, hook.empty(player, isPvpDeath = true).sumOf { it.count })
        }

    @Test
    fun GameTestState.`only the carried pouches are emptied`() =
        runDeathTest(carrySmall = true, carryGiant = false) {
            player.setVarBit(SETTING, 1)

            assertEquals(3, hook.empty(player, isPvpDeath = false).sumOf { it.count })
            assertEquals(5, EssencePouch.storedAmount(player, EssencePouch.Tier.Giant))
        }

    @Test
    fun GameTestState.`a degraded pouch is emptied as well`() =
        runDeathTest(carrySmall = false, carryGiant = false) {
            player.inv[0] = InvObj(checkNotNull(EssencePouch.Tier.Giant.degradedItem), 1)
            player.setVarBit(SETTING, 1)

            assertEquals(5, hook.empty(player, isPvpDeath = false).sumOf { it.count })
        }

    private fun GameTestState.runDeathTest(
        carrySmall: Boolean,
        carryGiant: Boolean,
        body: GameTestScope.() -> Unit,
    ) = runGameTest {
        player.clearAllInvs()
        if (carrySmall) {
            player.inv[0] = InvObj(EssencePouch.Tier.Small.intactItem, 1)
        }
        if (carryGiant) {
            player.inv[1] = InvObj(EssencePouch.Tier.Giant.intactItem, 1)
        }
        fill(EssencePouch.Tier.Small, EssencePouch.RUNE_ESSENCE, 3)
        fill(EssencePouch.Tier.Giant, EssencePouch.PURE_ESSENCE, 5)
        body()
    }

    private fun GameTestScope.fill(tier: EssencePouch.Tier, essence: String, amount: Int) {
        EssencePouch.setStoredEssenceType(player, tier, essence)
        assertEquals(amount, EssencePouch.depositUpTo(player, tier, amount))
    }

    private companion object {
        const val SETTING = "varbit.emptyondeath_essencepouch"
    }
}
