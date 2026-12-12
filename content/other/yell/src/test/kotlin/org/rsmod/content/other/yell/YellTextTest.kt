package org.rsmod.content.other.yell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class YellTextTest {
    @Test
    fun `colour codes at the start and after spaces become colour tags`() {
        assertEquals(
            "<col=FF0000>hello <col=0B610B>world",
            YellText.format("r:hello g:world"),
        )
    }

    @Test
    fun `every dodian colour code maps to its colour`() {
        val expected =
            mapOf(
                "b:" to "292BA3",
                "r:" to "FF0000",
                "p:" to "FF00FF",
                "o:" to "FF8000",
                "g:" to "0B610B",
                "y:" to "FFFF00",
                "d:" to "000000",
            )
        for ((code, colour) in expected) {
            assertEquals("<col=$colour>x", YellText.format("${code}x"))
        }
    }

    @Test
    fun `codes inside a word are left alone`() {
        assertEquals("http://site and sub:zero", YellText.format("http://site and sub:zero"))
    }

    @Test
    fun `typed markup cannot inject tags`() {
        assertEquals("<lt>col=FF0000<gt>hi", YellText.format("<col=FF0000>hi"))
    }
}
