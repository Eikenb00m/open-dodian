package org.rsmod.content.slayer.core

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DodianTaskListTest {
    private val crawlingHands = task(39, "Crawling Hands", 1, 40)
    private val hillGiants = task(14, "Hill Giants", 1, 50)
    private val bloodveld = task(48, "Bloodveld", 53, 93)
    private val lesserDemon =
        task(28, "Lesser Demon", 50, 200, weight = 2, forbids = listOf(GREY, CRYSTAL))
    private val hellhound =
        task(31, "Skeleton HellHound", 50, 200, weight = 2, forbids = listOf(CYAN, CRYSTAL))
    private val fireGiants = task(16, "Fire Giants", 1, 200, requires = RED)
    private val headMourners = task(201, "Head Mourners", 45, 200, styleRequirement = 80)
    private val mazchna =
        listOf(crawlingHands, hillGiants, bloodveld, lesserDemon, hellhound, fireGiants, headMourners)

    @Test
    fun `only tasks whose level range holds the slayer level are offered`() {
        val at1 = DodianTaskList.eligible(mazchna, player(slayer = 1)).map { it.taskId }
        assertEquals(listOf(39, 14), at1)

        val at60 = DodianTaskList.eligible(mazchna, player(slayer = 60)).map { it.taskId }
        assertTrue(48 in at60)
        assertFalse(39 in at60)
        assertFalse(14 in at60)

        assertFalse(48 in DodianTaskList.eligible(mazchna, player(slayer = 94)).map { it.taskId })
    }

    @Test
    fun `the level range is inclusive at both ends`() {
        assertTrue(bloodveld in DodianTaskList.eligible(mazchna, player(slayer = 53)))
        assertTrue(bloodveld in DodianTaskList.eligible(mazchna, player(slayer = 93)))
        assertFalse(bloodveld in DodianTaskList.eligible(mazchna, player(slayer = 52)))
    }

    @Test
    fun `a key task needs the key in possession`() {
        assertFalse(fireGiants in DodianTaskList.eligible(mazchna, player(slayer = 30)))
        assertTrue(fireGiants in DodianTaskList.eligible(mazchna, player(slayer = 30, keys = setOf(RED))))
        assertFalse(fireGiants in DodianTaskList.eligible(mazchna, player(slayer = 30, keys = setOf(CRYSTAL))))
    }

    @Test
    fun `lesser demons and hellhounds are left out for a holder of their crystals or the crystal key`() {
        val open = DodianTaskList.eligible(mazchna, player(slayer = 60))
        assertTrue(lesserDemon in open && hellhound in open)

        val grey = DodianTaskList.eligible(mazchna, player(slayer = 60, keys = setOf(GREY)))
        assertFalse(lesserDemon in grey)
        assertTrue(hellhound in grey)

        val cyan = DodianTaskList.eligible(mazchna, player(slayer = 60, keys = setOf(CYAN)))
        assertTrue(lesserDemon in cyan)
        assertFalse(hellhound in cyan)

        val crystal = DodianTaskList.eligible(mazchna, player(slayer = 60, keys = setOf(CRYSTAL)))
        assertFalse(lesserDemon in crystal || hellhound in crystal)
    }

    @Test
    fun `head mourners need combat, magic or ranged of 80`() {
        fun offered(combat: Int, magic: Int, ranged: Int) =
            headMourners in
                DodianTaskList.eligible(mazchna, player(slayer = 60, combat = combat, magic = magic, ranged = ranged))

        assertFalse(offered(79, 79, 79))
        assertTrue(offered(80, 1, 1))
        assertTrue(offered(79, 80, 1))
        assertTrue(offered(79, 1, 80))
    }

    @Test
    fun `the last task is not offered again`() {
        val offered = DodianTaskList.eligible(mazchna, player(slayer = 1, lastTaskId = 39))
        assertEquals(listOf(14), offered.map { it.taskId })
    }

    @Test
    fun `blocked tasks are never offered`() {
        val offered = DodianTaskList.eligible(mazchna, player(slayer = 1, blocked = setOf(14)))
        assertEquals(listOf(39), offered.map { it.taskId })
    }

    @Test
    fun `nothing is rolled when no task is eligible`() {
        val who = player(slayer = 1, lastTaskId = 39, blocked = setOf(14))
        assertNull(DodianTaskList.roll(mazchna, who, Random(1)))
    }

    @Test
    fun `a rolled task is always an eligible one`() {
        val who = player(slayer = 60, keys = setOf(GREY), lastTaskId = 48)
        val allowed = DodianTaskList.eligible(mazchna, who).toSet()
        val random = Random(7)
        repeat(500) { assertTrue(DodianTaskList.roll(mazchna, who, random) in allowed) }
    }

    @Test
    fun `a weight of two doubles the odds against a weight of one`() {
        val who = player(slayer = 60)
        val pool = listOf(bloodveld, lesserDemon)
        val random = Random(42)
        val counts = HashMap<Int, Int>()
        val rolls = 30_000
        repeat(rolls) { counts.merge(DodianTaskList.roll(pool, who, random)!!.taskId, 1, Int::plus) }

        assertEquals(rolls * 2.0 / 3.0, counts.getValue(28).toDouble(), rolls * 0.02)
        assertEquals(rolls / 3.0, counts.getValue(48).toDouble(), rolls * 0.02)
    }

    @Test
    fun `the weighted roll walks the pool by weight`() {
        val who = player(slayer = 60)
        val pool = listOf(bloodveld, lesserDemon)
        val picks = (0 until 3).map { slot -> DodianTaskList.roll(pool, who, fixed(slot))!!.taskId }
        assertEquals(listOf(48, 28, 28), picks)
    }

    @Test
    fun `a rolled amount stays within the task range`() {
        val ranged = task(39, "Crawling Hands", 1, 40, amounts = 20..100)
        val random = Random(3)
        val amounts = List(2_000) { DodianTaskList.rollAmount(ranged, random) }
        assertTrue(amounts.all { it in 20..100 })
        assertTrue(20 in amounts && 100 in amounts)
        assertNotNull(amounts.firstOrNull())
    }

    private fun fixed(value: Int) =
        object : Random() {
            override fun nextBits(bitCount: Int): Int = value
            override fun nextInt(until: Int): Int = value
        }

    private fun player(
        slayer: Int,
        combat: Int = 1,
        magic: Int = 1,
        ranged: Int = 1,
        keys: Set<String> = emptySet(),
        lastTaskId: Int = 0,
        blocked: Set<Int> = emptySet(),
    ) = DodianCandidate(slayer, combat, magic, ranged, lastTaskId, blocked) { it in keys }

    private fun task(
        id: Int,
        name: String,
        minLevel: Int,
        maxLevel: Int,
        weight: Int = 1,
        requires: String? = null,
        forbids: List<String> = emptyList(),
        styleRequirement: Int? = null,
        amounts: IntRange = 10..20,
    ) =
        DodianTask(
            masterId = 2,
            taskId = id,
            name = name,
            weight = weight,
            minLevel = minLevel,
            maxLevel = maxLevel,
            minAmount = amounts.first,
            maxAmount = amounts.last,
            requires = requires,
            forbids = forbids,
            anyCombatMagicRanged = styleRequirement,
        )

    private companion object {
        const val RED = "obj.redkey"
        const val CRYSTAL = "obj.crystal_key"
        const val CYAN = "obj.powering_crystal3"
        const val GREY = "obj.powering_crystal4"
    }
}
