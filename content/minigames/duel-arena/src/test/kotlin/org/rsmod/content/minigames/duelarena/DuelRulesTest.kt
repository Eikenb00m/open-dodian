package org.rsmod.content.minigames.duelarena

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DuelRulesTest {
    private fun rules(vararg rules: DuelRule): DuelRules =
        DuelRules(rules.fold(0) { acc, rule -> acc or (1 shl rule.bit) })

    @Test
    fun `each style rule blocks exactly its own style`() {
        val table =
            mapOf(
                DuelRule.NoMelee to DuelStyle.Melee,
                DuelRule.NoRanged to DuelStyle.Ranged,
                DuelRule.NoMagic to DuelStyle.Magic,
            )
        for ((rule, blocked) in table) {
            val r = rules(rule)
            for (style in DuelStyle.entries) {
                assertEquals(style == blocked, r.blocks(style), "$rule vs $style")
            }
        }
    }

    @Test
    fun `at least one style must stay enabled`() {
        assertTrue(DuelRules.NONE.hasUsableStyle())
        assertTrue(rules(DuelRule.NoMelee, DuelRule.NoRanged).hasUsableStyle())
        assertFalse(rules(DuelRule.NoMelee, DuelRule.NoRanged, DuelRule.NoMagic).hasUsableStyle())
    }

    @Test
    fun `toggling a bit twice restores the rules`() {
        val toggled = DuelRules.NONE.toggled(DuelRule.NoFood.bit)
        assertTrue(toggled.has(DuelRule.NoFood))
        assertEquals(DuelRules.NONE, toggled.toggled(DuelRule.NoFood.bit))
    }

    @Test
    fun `worn slot bits map onto the slots the interface offers`() {
        val r = DuelRules.NONE.toggled(WORN_BIT_BASE + 3).toggled(WORN_BIT_BASE + 13)
        assertEquals(listOf(3, 13), r.blockedWornSlots())
        assertTrue(r.wornBlocked(3))
        assertFalse(r.wornBlocked(4))
    }

    @Test
    fun `only known bits are valid`() {
        for (rule in DuelRule.entries) {
            assertTrue(DuelRules.NONE.isValidBit(rule.bit))
        }
        for (slot in WORN_OPTION_SLOTS) {
            assertTrue(DuelRules.NONE.isValidBit(WORN_BIT_BASE + slot))
        }
        assertFalse(DuelRules.NONE.isValidBit(10))
        assertFalse(DuelRules.NONE.isValidBit(11))
        assertFalse(DuelRules.NONE.isValidBit(WORN_BIT_BASE + 6))
        assertFalse(DuelRules.NONE.isValidBit(31))
    }

    @Test
    fun `every rule and worn slot has a component`() {
        assertEquals(WORN_OPTION_SLOTS.toSet(), WORN_OPTION_COMPONENTS.keys)
        assertEquals(DuelRule.entries.size, DuelRule.entries.map { it.bit }.toSet().size)
    }

    @Test
    fun `the player whose hitpoints hit zero first loses a double knockout`() {
        assertTrue(DuelOutcome.firstLoses(0, 0, firstZero = 0))
        assertFalse(DuelOutcome.firstLoses(0, 0, firstZero = 1))
        assertTrue(DuelOutcome.firstLoses(0, 12, firstZero = 0))
        assertFalse(DuelOutcome.firstLoses(12, 0, firstZero = 1))
        assertTrue(DuelOutcome.firstLoses(-3, 0, firstZero = 0))
    }

    @Test
    fun `countdown speaks one line per tick and starts the fight on the last`() {
        assertEquals("It is time to D-D-D-DUEL!", DuelCountdown.lineAt(0))
        assertNull(DuelCountdown.lineAt(1))
        assertEquals("3", DuelCountdown.lineAt(2))
        assertEquals("Fight!", DuelCountdown.lineAt(8))
        assertNull(DuelCountdown.lineAt(10))
        assertFalse(DuelCountdown.fightBegun(7))
        assertTrue(DuelCountdown.fightBegun(8))
    }

    @Test
    fun `describe lists active rules`() {
        assertEquals("Standard rules", DuelRules.NONE.describe())
        assertEquals(
            "No Forfeit, No Food, No weapon",
            rules(DuelRule.NoForfeit, DuelRule.NoFood).toggled(WORN_BIT_BASE + 3).describe(),
        )
    }
}
