package org.rsmod.content.other.bosskills

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MiniBossKillsTest {
    @Test
    fun `only the players inside the area are told`() {
        val online = listOf("in_camp", "elsewhere", "also_in_camp", "far_away")
        val inCamp = setOf("in_camp", "also_in_camp")
        assertEquals(
            listOf("in_camp", "also_in_camp"),
            MiniBossKills.recipients(online) { it in inCamp },
        )
    }

    @Test
    fun `nobody is told when nobody is in the area`() {
        assertEquals(emptyList<String>(), MiniBossKills.recipients(listOf("a", "b")) { false })
    }

    @Test
    fun `the line names the boss, the killer and their combat level`() {
        assertEquals(
            "<col=FFFF00>[Area]<col=000000> <col=006400>Bandit Boss has been slain by Eik " +
                "(level-126)",
            MiniBossKills.areaKillLine("Bandit Boss", "Eik", 126),
        )
    }
}
