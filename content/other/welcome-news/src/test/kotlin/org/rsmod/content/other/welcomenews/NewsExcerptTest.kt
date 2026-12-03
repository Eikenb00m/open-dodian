package org.rsmod.content.other.welcomenews

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NewsExcerptTest {
    @Test
    fun `short text is kept whole`() {
        assertEquals("Double xp this weekend!", NewsExcerpt.of("  Double xp this weekend!\n", 50))
    }

    @Test
    fun `line breaks and runs of whitespace become single spaces`() {
        assertEquals("Hi there. Bye", NewsExcerpt.of("Hi\r\n  there.\n\n\tBye", 50))
    }

    @Test
    fun `long text is cut at the last word break with an ellipsis`() {
        assertEquals("The new agility...", NewsExcerpt.of("The new agility course is open", 20))
    }

    @Test
    fun `text without a word break in the second half is cut hard`() {
        assertEquals("ab abcdefg...", NewsExcerpt.of("ab abcdefghijklmnop", 10))
    }

    @Test
    fun `tags are escaped without counting towards the limit`() {
        assertEquals("<lt>col=ff0000<gt>Hi", NewsExcerpt.of("<col=ff0000>Hi", 14))
    }
}
