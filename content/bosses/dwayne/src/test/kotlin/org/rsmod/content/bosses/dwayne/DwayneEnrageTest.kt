package org.rsmod.content.bosses.dwayne

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DwayneEnrageTest {
    private fun update(until: Int, clock: Int, hp: Int, boosted: Boolean = false) =
        DwayneEnrage.update(until, clock, hp, MAX_HP, boosted)

    @Test
    fun `stays calm at or above forty percent`() {
        val update = update(until = 0, clock = 100, hp = 136)
        assertFalse(update.enraged)
        assertEquals(0, update.enragedUntil)
        assertNull(update.event)
    }

    @Test
    fun `enrages below forty percent for twenty seconds`() {
        val update = update(until = 0, clock = 100, hp = 135)
        assertTrue(update.enraged)
        assertEquals(100 + DwayneEnrage.DURATION_TICKS, update.enragedUntil)
        assertEquals(DwayneEnrage.Event.Enraged, update.event)
    }

    @Test
    fun `stays enraged until the timer runs out without repeating the message`() {
        val until = 133
        val update = update(until, clock = 132, hp = 10, boosted = true)
        assertTrue(update.enraged)
        assertNull(update.event)
    }

    @Test
    fun `calms down once when the timer runs out`() {
        val update = update(until = 133, clock = 133, hp = 10, boosted = true)
        assertFalse(update.enraged)
        assertEquals(DwayneEnrage.Event.Calmed, update.event)
        assertNull(update(until = 133, clock = 140, hp = 10, boosted = false).event)
    }

    @Test
    fun `never enrages a second time in the same life`() {
        val update = update(until = 133, clock = 500, hp = 1)
        assertFalse(update.enraged)
        assertEquals(133, update.enragedUntil)
    }

    @Test
    fun `the enraged attack level is fifteen percent higher`() {
        assertEquals(138, DwayneEnrage.enragedAttack(120))
    }

    private companion object {
        const val MAX_HP = 340
    }
}
