package org.rsmod.content.bosses.keydungeon

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeyDungeonBossTest {
    private val hit: (Int) -> Int = { 0 }
    private val miss: (Int) -> Int = { it - 1 }

    @Test
    fun `boost fires at exactly half the base level`() {
        assertTrue(KeyDungeonBoss.boostTriggers(current = 60, base = 120, roll = hit))
    }

    @Test
    fun `boost does not fire above half the base level`() {
        assertFalse(KeyDungeonBoss.boostTriggers(current = 61, base = 120, roll = hit))
    }

    @Test
    fun `boost needs the one in five roll`() {
        assertFalse(KeyDungeonBoss.boostTriggers(current = 10, base = 120, roll = miss))
    }

    @Test
    fun `boost adds sixty and then stays quiet`() {
        val current = KeyDungeonBoss.boosted(30)
        assertEquals(90, current)
        assertFalse(KeyDungeonBoss.boostTriggers(current, base = 120, roll = hit))
    }

    @Test
    fun `magic is a one in five roll`() {
        assertTrue(KeyDungeonBoss.magicTriggers(hit))
        assertFalse(KeyDungeonBoss.magicTriggers(miss))
    }

    @Test
    fun `the cast heals on a zero roll only`() {
        assertTrue(KeyDungeonBoss.heals(hit))
        assertFalse(KeyDungeonBoss.heals(miss))
    }

    @Test
    fun `healing cast hits for 110 percent and weak cast for 90 percent`() {
        assertEquals(110, KeyDungeonBoss.magicMaxHit(100, heals = true))
        assertEquals(90, KeyDungeonBoss.magicMaxHit(100, heals = false))
    }

    @Test
    fun `only the healing cast restores hitpoints`() {
        assertEquals(37, KeyDungeonBoss.healAmount(37, heals = true))
        assertEquals(0, KeyDungeonBoss.healAmount(37, heals = false))
    }
}
