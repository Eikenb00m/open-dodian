package org.rsmod.content.areas.city.edgeville.npcs

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.map.CoordGrid

class PopulationAnnouncerScriptTest {
    private val wildernessMin = CoordGrid(3100, 3530)

    private fun inWilderness(coords: CoordGrid): Boolean = coords.z >= wildernessMin.z

    @Test
    fun `empty world counts nobody`() {
        val count = countPopulation(emptyList(), ::inWilderness)
        assertEquals(PopulationCount(wilderness = 0, edgeville = 0), count)
    }

    @Test
    fun `players inside the Edgeville box are counted for Edgeville`() {
        val positions = listOf(CoordGrid(3086, 3506), CoordGrid(3065, 3463), CoordGrid(3133, 3521))
        val count = countPopulation(positions, ::inWilderness)
        assertEquals(PopulationCount(wilderness = 0, edgeville = 3), count)
    }

    @Test
    fun `players outside the Edgeville box are not counted`() {
        val positions = listOf(CoordGrid(3064, 3490), CoordGrid(3134, 3490), CoordGrid(3100, 3462))
        val count = countPopulation(positions, ::inWilderness)
        assertEquals(PopulationCount(wilderness = 0, edgeville = 0), count)
    }

    @Test
    fun `wilderness players are counted only as wild, never for Edgeville`() {
        val positions = listOf(CoordGrid(3100, 3530), CoordGrid(3100, 3521), CoordGrid(3120, 3600))
        val count = countPopulation(positions, ::inWilderness)
        assertEquals(PopulationCount(wilderness = 2, edgeville = 1), count)
    }
}
