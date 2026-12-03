package org.rsmod.content.bosses.dodianqueens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class QueenLootTest {
    private val maxHp = 900

    @Test
    fun `chance is ten percent plus the damage share`() {
        assertEquals(60.0, QueenLoot.chancePercent(450, maxHp), 1e-9)
        assertEquals(10.0, QueenLoot.chancePercent(0, maxHp), 1e-9)
    }

    @Test
    fun `under five percent of the hitpoints is not eligible whatever the roll`() {
        assertEquals(LootOutcome.NotEligible, QueenLoot.outcome(44, maxHp, 0.001))
    }

    @Test
    fun `exactly five percent is eligible with a fifteen percent chance`() {
        assertEquals(15.0, QueenLoot.chancePercent(45, maxHp), 1e-9)
        assertEquals(LootOutcome.Won, QueenLoot.outcome(45, maxHp, 15.0))
        assertEquals(LootOutcome.Lost, QueenLoot.outcome(45, maxHp, 15.001))
    }

    @Test
    fun `a bigger share wins on higher rolls`() {
        assertEquals(LootOutcome.Won, QueenLoot.outcome(450, maxHp, 60.0))
        assertEquals(LootOutcome.Lost, QueenLoot.outcome(450, maxHp, 60.5))
    }

    @Test
    fun `each outcome has its Dodian message`() {
        assertEquals("You managed to roll for the loot!", QueenLoot.message(LootOutcome.Won))
        assertEquals("Unlucky! Better luck next time.", QueenLoot.message(LootOutcome.Lost))
        assertEquals("You were not eligible for the drop!", QueenLoot.message(LootOutcome.NotEligible))
    }
}
