package org.rsmod.content.skills.magic.alchemy

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AlchemyWarningTest {
    @Test
    fun `an item above the threshold warns`() {
        assertTrue(AlchemyWarning.required(true, true, marketValue = 30_001, threshold = 30_000))
    }

    @Test
    fun `an item at the threshold does not warn`() {
        assertFalse(AlchemyWarning.required(true, true, marketValue = 30_000, threshold = 30_000))
    }

    @Test
    fun `a very high threshold never warns for tradeable items`() {
        assertFalse(
            AlchemyWarning.required(true, true, marketValue = Int.MAX_VALUE - 1, threshold = Int.MAX_VALUE)
        )
    }

    @Test
    fun `an untradeable item warns only with the untradeable setting on`() {
        assertTrue(AlchemyWarning.required(false, true, marketValue = 1, threshold = 30_000))
        assertFalse(AlchemyWarning.required(false, false, marketValue = 1, threshold = 30_000))
    }

    @Test
    fun `an untradeable item above the threshold warns even with the setting off`() {
        assertTrue(AlchemyWarning.required(false, false, marketValue = 50_000, threshold = 30_000))
    }
}
