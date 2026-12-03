package org.rsmod.content.bosses.headmourner

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HeadMournerTrueDamageTest {
    @Test
    fun `triggers only when the one in five roll lands on zero`() {
        assertTrue(HeadMournerTrueDamage.triggers { 0 })
        for (roll in 1 until HeadMournerTrueDamage.ONE_IN) {
            assertFalse(HeadMournerTrueDamage.triggers { roll })
        }
    }

    @Test
    fun `the roll is asked for exactly five outcomes`() {
        var asked = -1
        HeadMournerTrueDamage.triggers { asked = it; 1 }
        assertEquals(5, asked)
    }

    @Test
    fun `damage runs from twenty percent of the max hit up to the spread above it`() {
        val maxHit = HeadMournerTrueDamage.MAX_HIT
        val lowest = HeadMournerTrueDamage.damage(maxHit) { 0 }
        val highest = HeadMournerTrueDamage.damage(maxHit) { it }
        assertEquals(4, lowest)
        assertEquals(14, highest)
    }

    @Test
    fun `damage never leaves the band for any roll`() {
        val maxHit = HeadMournerTrueDamage.MAX_HIT
        var spread = -1
        HeadMournerTrueDamage.damage(maxHit) { spread = it; 0 }
        for (roll in 0..spread) {
            val damage = HeadMournerTrueDamage.damage(maxHit) { roll }
            assertTrue(damage in 4..14, "damage $damage")
        }
    }
}
