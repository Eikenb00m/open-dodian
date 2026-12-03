package org.rsmod.content.bosses.dodianqueens

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SecondTargetTest {
    @Test
    fun `nobody else fighting gives no second target`() {
        assertNull(SecondTarget.pick(listOf(Contender("a", 100, true)), "a"))
        assertNull(SecondTarget.pick(emptyList<Contender<String>>(), "a"))
    }

    @Test
    fun `the second target is the highest damage dealer that is not the first`() {
        val contenders =
            listOf(Contender("a", 500, true), Contender("b", 80, true), Contender("c", 120, true))
        assertEquals("c", SecondTarget.pick(contenders, "a"))
    }

    @Test
    fun `players out of reach are skipped`() {
        val contenders =
            listOf(Contender("a", 500, true), Contender("b", 300, false), Contender("c", 10, true))
        assertEquals("c", SecondTarget.pick(contenders, "a"))
    }

    @Test
    fun `a tie goes to the player that started fighting first`() {
        val contenders =
            listOf(Contender("a", 500, true), Contender("b", 50, true), Contender("c", 50, true))
        assertEquals("b", SecondTarget.pick(contenders, "a"))
    }
}
