package org.rsmod.api.droptable.toml

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.dataformat.toml.TomlFactory
import com.fasterxml.jackson.module.kotlin.readValue
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DropTableTomlBroadcastTest {
    private val mapper =
        ObjectMapper(TomlFactory())
            .registerKotlinModule()
            .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)

    private val toml =
        """
        id = "Test"
        npcs = ["npc.test"]

        [[guaranteed]]
        obj = "obj.bones"

        [main]
        total = 128

        [[main.entries]]
        weight = 1
        obj = "obj.dragon_2h_sword"
        broadcast = true

        [[main.entries]]
        weight = 127
        obj = "obj.coins"

        [[tertiary]]
        numerator = 1
        denominator = 5000
        obj = "obj.uncut_onyx"
        broadcast = true
        """.trimIndent()

    @Test
    fun `broadcast parses onto entries and defaults to off`() {
        val def = mapper.readValue<TomlDropTableDef>(toml)
        val entries = def.main!!.entries

        assertTrue(entries[0].broadcast)
        assertFalse(entries[1].broadcast)
        assertTrue(def.tertiary.single().broadcast)
        assertFalse(def.guaranteed.single().broadcast)
    }
}
