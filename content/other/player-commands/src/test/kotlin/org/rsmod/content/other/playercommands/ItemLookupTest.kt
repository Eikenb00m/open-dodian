package org.rsmod.content.other.playercommands

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ItemLookupTest {
    private data class Item(val id: Int, val name: String?)

    private val items =
        listOf(
            Item(1, "Shark"),
            Item(2, "Sharks tooth"),
            Item(3, "Shark"),
            Item(4, "null"),
            Item(5, null),
            Item(6, "Dragon scimitar"),
        )

    @Test
    fun `exact name wins over an earlier partial match`() {
        assertEquals(Item(1, "Shark"), findByName("shark", items) { it.name })
    }

    @Test
    fun `partial name is used when no exact name exists`() {
        assertEquals(
            Item(6, "Dragon scimitar"),
            findByName("scimit", items) { it.name },
        )
    }

    @Test
    fun `the first matching item in the given order is picked`() {
        assertEquals(Item(2, "Sharks tooth"), findByName("sharks", items) { it.name })
    }

    @Test
    fun `placeholder and unnamed items are never matched`() {
        assertNull(findByName("null", items) { it.name })
    }

    @Test
    fun `unknown or blank names find nothing`() {
        assertNull(findByName("bestaatniet", items) { it.name })
        assertNull(findByName("   ", items) { it.name })
    }
}
