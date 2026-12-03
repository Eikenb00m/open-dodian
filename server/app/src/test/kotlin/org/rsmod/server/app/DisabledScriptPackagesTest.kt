package org.rsmod.server.app

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DisabledScriptPackagesTest {
    private val filter = DisabledScriptPackages(listOf("org.rsmod.content.quest.area"))

    @Test
    fun `script in a disabled package is disabled`() {
        assertTrue(filter.disables("org.rsmod.content.quest.area.CooksAssistant"))
    }

    @Test
    fun `script in a sub-package of a disabled package is disabled`() {
        assertTrue(filter.disables("org.rsmod.content.quest.area.varrock.gertrudescat.Quest"))
    }

    @Test
    fun `script outside the disabled packages is not disabled`() {
        assertFalse(filter.disables("org.rsmod.content.quest.manager.QuestRequirements"))
        assertFalse(filter.disables("org.rsmod.content.areas.city.draynor.DraynorTrees"))
    }

    @Test
    fun `package prefix only matches whole package names`() {
        assertFalse(filter.disables("org.rsmod.content.quest.areas.Other"))
    }

    @Test
    fun `trailing dot and blank entries are ignored`() {
        val sloppy = DisabledScriptPackages(listOf("org.rsmod.content.quest.area.", " "))
        assertTrue(sloppy.disables("org.rsmod.content.quest.area.X"))
        assertFalse(sloppy.disables("org.rsmod.content.other.X"))
        assertTrue(DisabledScriptPackages(listOf("", " ")).isEmpty)
    }

    @Test
    fun `an entry can be a single class`() {
        val single = DisabledScriptPackages(listOf("org.example.Foo"))
        assertTrue(single.disables("org.example.Foo"))
        assertFalse(single.disables("org.example.FooBar"))
    }

    @Test
    fun `empty filter disables nothing`() {
        assertFalse(DisabledScriptPackages(emptyList()).disables("org.rsmod.content.quest.area.X"))
    }
}
