@file:OptIn(UncheckedType::class)

package org.rsmod.content.other.staffcommands

import dev.openrune.types.util.UncheckedType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.rsmod.game.inv.InvObj

class ContentsListingTest {
    private val names = mapOf(995 to "Coins", 4151 to "Abyssal whip")

    @Test
    fun `identical objs in separate slots are summed on one line`() {
        val slots = arrayOf<InvObj?>(InvObj(4151, 1), InvObj(995, 5), null, InvObj(4151, 1))
        assertEquals(
            listOf("Abyssal whip x 2", "Coins x 5"),
            ContentsListing.entries(slots) { names[it] },
        )
    }

    @Test
    fun `unknown objs fall back to their id`() {
        val slots = arrayOf<InvObj?>(InvObj(1, 3))
        assertEquals(listOf("obj 1 x 3"), ContentsListing.entries(slots) { null })
    }

    @Test
    fun `stack counts are summed without overflowing`() {
        val slots = arrayOf<InvObj?>(InvObj(995, Int.MAX_VALUE), InvObj(995, Int.MAX_VALUE))
        assertEquals(
            listOf("Coins x ${Int.MAX_VALUE.toLong() * 2}"),
            ContentsListing.entries(slots) { names[it] },
        )
    }

    @Test
    fun `pages are clamped to the available range`() {
        val entries = (1..60).map { "line $it" }
        val first = ContentsListing.page(entries, 1)
        assertEquals(3, first.pages)
        assertEquals(25, first.lines.size)
        val last = ContentsListing.page(entries, 99)
        assertEquals(3, last.page)
        assertEquals(10, last.lines.size)
        assertEquals(1, ContentsListing.page(entries, -4).page)
    }

    @Test
    fun `an empty listing is a single empty page`() {
        val page = ContentsListing.page(emptyList(), 1)
        assertEquals(1, page.pages)
        assertEquals(emptyList<String>(), page.lines)
    }
}
