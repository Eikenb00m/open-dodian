package org.rsmod.api.db.jdbc

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.rsmod.game.world.WorldType

class SaveSchemaNameTest {
    @Test
    fun `realm without a prefix keeps the world type key`() {
        for (worldType in WorldType.entries) {
            assertEquals(worldType.key, saveSchemaName(null, worldType))
        }
    }

    @Test
    fun `prefixed realm gets its own schema per world type`() {
        assertEquals("realm2_main", saveSchemaName("realm2", WorldType.MAIN))
        assertEquals("realm2_gridmaster", saveSchemaName("realm2", WorldType.GRIDMASTER))
    }

    @Test
    fun `prefix that is not a safe identifier is rejected`() {
        for (prefix in listOf("", "2realm", "Realm", "a\"; drop schema main", "a".repeat(32))) {
            assertThrows<IllegalArgumentException> { saveSchemaName(prefix, WorldType.MAIN) }
        }
    }

    @Test
    fun `schemas are unavailable until the realm is resolved`() {
        val schemas = SaveSchemas()
        assertThrows<IllegalStateException> { schemas[WorldType.MAIN] }
        schemas.use("realm2")
        assertEquals("realm2_main", schemas[WorldType.MAIN])
    }
}
