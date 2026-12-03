package org.rsmod.content.bosses.dodianspecials

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DodianSpecialsTest {
    private fun special(npc: String) = DodianSpecials.ALL.single { it.npc == npc }

    @Test
    fun `a trigger lands only on a zero roll and asks for the configured odds`() {
        var asked = -1
        assertTrue(DodianSpecials.triggers(6) { asked = it; 0 })
        assertEquals(6, asked)
        for (roll in 1 until 6) assertFalse(DodianSpecials.triggers(6) { roll })
    }

    @Test
    fun `strike odds follow Dodian per boss`() {
        assertEquals(5, special(DodianSpecials.ABYSSAL_GUARDIAN).strike!!.oneIn)
        assertEquals(6, special(DodianSpecials.ICE_QUEEN).strike!!.oneIn)
        assertEquals(6, special(DodianSpecials.BLACK_DEMON).strike!!.oneIn)
        assertEquals(4, special(DodianSpecials.UNGADULU).strike!!.oneIn)
        assertEquals(5, special(DodianSpecials.DAGANNOTH_PRIME).strike!!.oneIn)
        assertEquals(6, special(DodianSpecials.MITHRIL_DRAGON).strike!!.oneIn)
    }

    @Test
    fun `only Ungadulu snares and for five ticks`() {
        val snares = DodianSpecials.ALL.mapNotNull { it.strike }.filter { it.snareTicks > 0 }
        assertEquals(1, snares.size)
        assertEquals(5, special(DodianSpecials.UNGADULU).strike!!.snareTicks)
    }

    @Test
    fun `a boost is due while the bonus is at or under half of it`() {
        val boost = special(DodianSpecials.NECHRYAEL).boost!!
        assertTrue(DodianSpecials.boostDue(boost, 0))
        assertTrue(DodianSpecials.boostDue(boost, 20))
        assertFalse(DodianSpecials.boostDue(boost, 21))
        assertFalse(DodianSpecials.boostDue(boost, 40))
    }

    @Test
    fun `a boost sets the level to base plus the amount`() {
        val prime = special(DodianSpecials.DAGANNOTH_PRIME).boost!!
        assertEquals(60, prime.amount)
        assertEquals(260, DodianSpecials.boostedLevel(200, prime))
        val nechryael = special(DodianSpecials.NECHRYAEL).boost!!
        assertEquals(40, nechryael.amount)
        assertEquals(3, nechryael.stats.size)
    }

    @Test
    fun `a boosted npc is no longer due`() {
        val boost = special(DodianSpecials.DAGANNOTH_PRIME).boost!!
        assertFalse(DodianSpecials.boostDue(boost, boost.amount))
    }

    @Test
    fun `strike ceiling scales the melee max hit by the boss percentage`() {
        val abyssal = special(DodianSpecials.ABYSSAL_GUARDIAN).strike!!
        assertEquals(36, DodianSpecials.strikeCeiling(10, abyssal))
        val ungadulu = special(DodianSpecials.UNGADULU).strike!!
        assertEquals(10, DodianSpecials.strikeCeiling(10, ungadulu))
        assertEquals(0, DodianSpecials.strikeCeiling(0, abyssal))
    }

    @Test
    fun `only Prime combines a boost and a strike and Nechryael only boosts`() {
        val prime = special(DodianSpecials.DAGANNOTH_PRIME)
        assertNotNull(prime.boost)
        assertNotNull(prime.strike)
        val nechryael = special(DodianSpecials.NECHRYAEL)
        assertNotNull(nechryael.boost)
        assertEquals(null, nechryael.strike)
    }

    @Test
    fun `every boss is listed once`() {
        assertEquals(7, DodianSpecials.ALL.size)
        assertEquals(7, DodianSpecials.ALL.map { it.npc }.toSet().size)
    }
}
