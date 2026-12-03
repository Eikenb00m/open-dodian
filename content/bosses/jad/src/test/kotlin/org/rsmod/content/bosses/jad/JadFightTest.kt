package org.rsmod.content.bosses.jad

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class JadFightTest {
    private val hero = 1L

    @Test
    fun `a lone hero gets no extra roll`() {
        assertEquals(emptyList<Long>(), JadFight.extraRollRecipients(listOf(hero to 900), hero))
    }

    @Test
    fun `the kill never hands out more than four rolls in total`() {
        val damage = (1L..10L).map { it to (it.toInt() * 10) }
        val extra = JadFight.extraRollRecipients(damage, hero)
        assertEquals(JadFight.MAX_LOOT_ROLLS - 1, extra.size)
        assertEquals(JadFight.MAX_LOOT_ROLLS, extra.size + 1)
    }

    @Test
    fun `the biggest damage dealers after the hero are the ones that roll`() {
        val damage = listOf(hero to 500, 2L to 30, 3L to 400, 4L to 90, 5L to 200)
        assertEquals(listOf(3L, 5L, 4L), JadFight.extraRollRecipients(damage, hero))
    }

    @Test
    fun `the hero is never rolled for twice`() {
        val damage = listOf(hero to 500, 2L to 30, 3L to 40)
        assertFalse(hero in JadFight.extraRollRecipients(damage, hero))
    }

    @Test
    fun `players without damage do not roll`() {
        val damage = listOf(hero to 500, 2L to 0, 3L to 40)
        assertEquals(listOf(3L), JadFight.extraRollRecipients(damage, hero))
    }

    @Test
    fun `fewer contributors than rolls only roll for those who hit`() {
        val damage = listOf(hero to 500, 2L to 10)
        assertEquals(listOf(2L), JadFight.extraRollRecipients(damage, hero))
    }

    @Test
    fun `melee is picked ten times in twelve and each other style once`() {
        val total = JadFight.MELEE_WEIGHT + JadFight.MAGIC_WEIGHT + JadFight.RANGED_WEIGHT
        assertEquals(12, total)
        assertEquals(JadFight.MAGIC_WEIGHT, JadFight.RANGED_WEIGHT)
    }
}
