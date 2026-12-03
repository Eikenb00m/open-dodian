package org.rsmod.content.other.playercommands

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HighscoresUrlTest {
    private val base = "https://example.com/highscores"

    @Test
    fun `no names keeps the base url`() {
        assertEquals(base, highscoresUrl(base, emptyList()))
    }

    @Test
    fun `one name is added as player1`() {
        assertEquals(
            "$base?player1=Zezima",
            highscoresUrl(base, listOf("Zezima")),
        )
    }

    @Test
    fun `underscores become spaces and are url encoded`() {
        assertEquals(
            "$base?player1=Old+Man+Ral",
            highscoresUrl(base, listOf("Old_Man_Ral")),
        )
    }

    @Test
    fun `two names are added as player1 and player2`() {
        assertEquals(
            "$base?player1=Zezima&player2=Old+Man",
            highscoresUrl(base, listOf("Zezima", "Old_Man")),
        )
    }

    @Test
    fun `names past the second are ignored`() {
        assertEquals(
            "$base?player1=a&player2=b",
            highscoresUrl(base, listOf("a", "b", "c")),
        )
    }

    @Test
    fun `reserved characters are encoded`() {
        assertEquals(
            "$base?player1=a%26b%3Dc",
            highscoresUrl(base, listOf("a&b=c")),
        )
    }

    @Test
    fun `existing query string continues with an ampersand`() {
        assertEquals(
            "$base?lang=en&player1=Zezima",
            highscoresUrl("$base?lang=en", listOf("Zezima")),
        )
    }
}
