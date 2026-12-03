package org.rsmod.content.bosses.dodianqueens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class QueenStyleTest {
    @Test
    fun `venenatis only takes magic and the queen only melee`() {
        assertEquals(AttackStyle.Magic, QueenStyle.ONLY_STYLE[QueenStyle.VENENATIS])
        assertEquals(AttackStyle.Melee, QueenStyle.ONLY_STYLE[QueenStyle.KALPHITE_QUEEN])
    }

    @Test
    fun `the right style is not denied`() {
        for (style in AttackStyle.entries) {
            assertNull(QueenStyle.denial(style, style))
        }
    }

    @Test
    fun `a wrong style is denied with the Dodian text`() {
        assertEquals(
            "This monster can only be harmed by magic.",
            QueenStyle.denial(AttackStyle.Magic, AttackStyle.Ranged),
        )
        assertEquals(
            "This monster can only be harmed by melee.",
            QueenStyle.denial(AttackStyle.Melee, AttackStyle.Magic),
        )
        assertEquals(
            "This monster can only be harmed by ranged.",
            QueenStyle.denial(AttackStyle.Ranged, AttackStyle.Melee),
        )
    }
}
