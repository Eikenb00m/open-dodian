package org.rsmod.content.other.skillcapes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MaxCapeRequirementsTest {
    @Test
    fun `max total is 99 in every one of the 20 skills`() {
        assertEquals(1980, MAX_TOTAL_LEVEL)
    }

    @Test
    fun `below the max total the cape is refused with the needed total`() {
        val message = SkillcapeRequirements.maxFailureMessage(MAX_TOTAL_LEVEL - 1, "Max cape")
        assertEquals("You need a total level of 1980 to equip the max cape.", message)
    }

    @Test
    fun `the hood is refused the same way`() {
        val message = SkillcapeRequirements.maxFailureMessage(100, "Max hood")
        assertEquals("You need a total level of 1980 to equip the max hood.", message)
    }

    @Test
    fun `the max total wears both pieces`() {
        assertNull(SkillcapeRequirements.maxFailureMessage(MAX_TOTAL_LEVEL, "Max cape"))
    }
}
