package org.rsmod.content.other.skillcapes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SkillcapeRequirementsTest {
    @Test
    fun `cape needs level 99`() {
        val message = failure(isHood = false, level = 98, xp = 13_000_000)
        assertEquals("This cape requires level 99 Attack to wear.", message)
    }

    @Test
    fun `hood needs level 99`() {
        val message = failure(isHood = true, level = 98, xp = 13_000_000)
        assertEquals("This hood requires level 99 Attack to wear.", message)
    }

    @Test
    fun `level 99 wears an untrimmed cape`() {
        assertNull(failure(isHood = false, level = 99, xp = 13_034_431))
    }

    @Test
    fun `trimmed cape needs 50 million xp`() {
        val message = failure(isHood = false, level = 99, xp = 49_999_999, requiredXp = 50_000_000)
        assertEquals("This cape requires 50 million Attack experience to wear.", message)
        assertNull(failure(isHood = false, level = 99, xp = 50_000_000, requiredXp = 50_000_000))
    }

    @Test
    fun `trimmed cape below level 99 reports the xp requirement first`() {
        val message = failure(isHood = false, level = 90, xp = 5_000_000, requiredXp = 50_000_000)
        assertEquals("This cape requires 50 million Attack experience to wear.", message)
    }

    private fun failure(isHood: Boolean, level: Int, xp: Int, requiredXp: Int? = null) =
        SkillcapeRequirements.failureMessage(
            skill = "Attack",
            isHood = isHood,
            level = level,
            xp = xp,
            requiredLevel = 99,
            requiredXp = requiredXp,
        )
}
