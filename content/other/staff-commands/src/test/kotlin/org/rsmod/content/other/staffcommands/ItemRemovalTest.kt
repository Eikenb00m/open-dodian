@file:OptIn(UncheckedType::class)

package org.rsmod.content.other.staffcommands

import dev.openrune.types.util.UncheckedType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.rsmod.game.inv.InvObj

class ItemRemovalTest {
    private val whip = 4151
    private val coins = 995

    @Test
    fun `removing part of a stack leaves the rest`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 1000))
        assertEquals(400, ItemRemoval.take(slots, coins, 400))
        assertEquals(600, slots[0]!!.count)
    }

    @Test
    fun `removing a whole stack empties the slot`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 50))
        assertEquals(50, ItemRemoval.take(slots, coins, 50))
        assertNull(slots[0])
    }

    @Test
    fun `asking for more than exists removes only what is there`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 30), null, InvObj(whip, 1))
        assertEquals(30, ItemRemoval.take(slots, coins, 1_000_000))
        assertEquals(0L, ItemRemoval.count(slots, coins))
        assertEquals(1L, ItemRemoval.count(slots, whip))
    }

    @Test
    fun `single items spread over slots are taken in slot order`() {
        val slots = arrayOf<InvObj?>(InvObj(whip, 1), InvObj(coins, 5), InvObj(whip, 1), InvObj(whip, 1))
        assertEquals(2, ItemRemoval.take(slots, whip, 2))
        assertNull(slots[0])
        assertNull(slots[2])
        assertEquals(whip, slots[3]!!.id)
        assertEquals(5, slots[1]!!.count)
    }

    @Test
    fun `other objs are never touched`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 10), InvObj(whip, 1))
        assertEquals(0, ItemRemoval.take(slots, 1, 5))
        assertEquals(10L, ItemRemoval.count(slots, coins))
        assertEquals(1L, ItemRemoval.count(slots, whip))
    }

    @Test
    fun `a non-positive amount removes nothing`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 10))
        assertEquals(0, ItemRemoval.take(slots, coins, 0))
        assertEquals(0, ItemRemoval.take(slots, coins, -5))
        assertEquals(10L, ItemRemoval.count(slots, coins))
    }

    @Test
    fun `item vars survive a partial removal`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, 10, 7))
        ItemRemoval.take(slots, coins, 4)
        assertEquals(7, slots[0]!!.vars)
    }

    @Test
    fun `removed plus remaining always equals what was there`() {
        val slots = arrayOf<InvObj?>(InvObj(coins, Int.MAX_VALUE), InvObj(coins, Int.MAX_VALUE), InvObj(whip, 3))
        val before = ItemRemoval.count(slots, coins)
        val removed = ItemRemoval.take(slots, coins, Int.MAX_VALUE)
        assertEquals(before, removed.toLong() + ItemRemoval.count(slots, coins))
    }

    @Test
    fun `slots that changed are reported once each`() {
        val slots = arrayOf<InvObj?>(InvObj(whip, 1), InvObj(coins, 5), InvObj(whip, 1))
        val changed = mutableListOf<Int>()
        ItemRemoval.take(slots, whip, 2) { changed += it }
        assertEquals(listOf(0, 2), changed)
    }
}
