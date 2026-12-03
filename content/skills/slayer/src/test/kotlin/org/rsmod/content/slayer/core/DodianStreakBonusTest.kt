package org.rsmod.content.slayer.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DodianStreakBonusTest {
    private val factors = mapOf(10 to 2, 50 to 6, 100 to 11, 250 to 20, 500 to 30, 1000 to 50)

    @Test
    fun `every streak boundary gives its own factor`() {
        for ((interval, factor) in factors) {
            assertEquals(factor, DodianStreakBonus.factor(interval, factors), "streak $interval")
        }
    }

    @Test
    fun `a streak between the boundaries gives no bonus`() {
        for (streak in listOf(1, 9, 11, 49, 51, 99, 101, 249, 251, 999, 1001)) {
            assertNull(DodianStreakBonus.factor(streak, factors), "streak $streak")
        }
    }

    @Test
    fun `only the largest matching boundary counts`() {
        assertEquals(6, DodianStreakBonus.factor(50, factors))
        assertEquals(11, DodianStreakBonus.factor(100, factors))
        assertEquals(30, DodianStreakBonus.factor(500, factors))
        assertEquals(50, DodianStreakBonus.factor(1000, factors))
        assertEquals(50, DodianStreakBonus.factor(2000, factors))
        assertEquals(20, DodianStreakBonus.factor(750, factors))
        assertEquals(2, DodianStreakBonus.factor(60, factors))
    }

    @Test
    fun `a streak of zero or less gets nothing`() {
        assertNull(DodianStreakBonus.factor(0, factors))
        assertNull(DodianStreakBonus.factor(-10, factors))
    }

    @Test
    fun `no table means no bonus`() {
        assertNull(DodianStreakBonus.factor(10, emptyMap()))
    }

    @Test
    fun `the bonus is the factor over eleven times kills times hitpoints`() {
        assertEquals(2.0 / 11 * 50 * 200, DodianStreakBonus.xp(2, 50, 200), 1e-9)
        assertEquals(11.0 / 11 * 30 * 120, DodianStreakBonus.xp(11, 30, 120), 1e-9)
        assertEquals(50.0 / 11 * 10 * 500, DodianStreakBonus.xp(50, 10, 500), 1e-9)
    }

    @Test
    fun `the bonus message names the streak`() {
        assertEquals(
            "You have gained some bonus experience from finishing your 10 task in a row.",
            DodianStreakBonus.message(10),
        )
    }
}
