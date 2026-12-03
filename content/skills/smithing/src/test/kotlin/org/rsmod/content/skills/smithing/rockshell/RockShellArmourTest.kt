package org.rsmod.content.skills.smithing.rockshell

import com.google.inject.AbstractModule
import com.google.inject.Guice
import com.google.inject.multibindings.Multibinder
import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM
import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.inv.storage.PlayerItemStorage
import org.rsmod.api.invtx.InvTransactionsScript
import org.rsmod.events.EventBus
import org.rsmod.game.cheat.CheatCommandMap
import org.rsmod.game.client.Client
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.InvVirtualStorageHolder
import org.rsmod.game.inv.Inventory
import org.rsmod.game.queue.EngineQueueCache
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
class RockShellArmourTest {
    @Test
    fun `each recipe consumes exactly its ingredients and grants one product`() {
        for (choice in CHOICES) {
            val f = Fixture()
            val recipe = checkNotNull(RockShellRecipes.forChoice(choice)) { choice }
            for ((slot, obj) in recipe.ingredients.withIndex()) f.give(slot, obj)
            val product = name(recipe.product)

            assertTrue(RockShellCrafting.craft(f.player, recipe), choice)

            for (obj in recipe.ingredients.map(::name).toSet()) {
                assertEquals(0, f.count(obj), "$choice still holds $obj")
            }
            assertEquals(1, f.count(product), "$choice product count")
            assertEquals(1, f.total(), "$choice left more than the product behind")
        }
    }

    @Test
    fun `a missing ingredient removes nothing and names what is lacking`() {
        val f = Fixture()
        val recipe = checkNotNull(RockShellRecipes.forChoice("Body")) { "Body" }
        f.give(0, HEAD_PART)
        f.give(1, LEG_PART)
        val before = f.snapshot()

        assertEquals(1, RockShellCrafting.missing(recipe, f.player.inv).size)
        assertFalse(RockShellCrafting.craft(f.player, recipe))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `gloves need two leg parts, one is not enough`() {
        val f = Fixture()
        val recipe = checkNotNull(RockShellRecipes.forChoice("Gloves")) { "Gloves" }
        f.give(0, LEG_PART)
        val before = f.snapshot()

        assertFalse(RockShellCrafting.craft(f.player, recipe))
        assertEquals(before, f.snapshot())
        assertEquals(1, f.count(LEG_PART))
        assertEquals(0, f.count(name(recipe.product)))
    }

    @Test
    fun `repeated crafting never duplicates the product`() {
        val f = Fixture()
        val recipe = checkNotNull(RockShellRecipes.forChoice("Gloves")) { "Gloves" }
        f.give(0, LEG_PART)
        f.give(1, LEG_PART)
        f.give(2, LEG_PART)
        assertTrue(RockShellCrafting.craft(f.player, recipe))
        assertFalse(RockShellCrafting.craft(f.player, recipe))

        assertEquals(1, f.count(name(recipe.product)))
        assertEquals(1, f.count(LEG_PART))
        assertEquals(2, f.total())
    }

    @Test
    fun `crafting with a full inventory keeps every other item and adds the product`() {
        val f = Fixture()
        val recipe = checkNotNull(RockShellRecipes.forChoice("Gloves")) { "Gloves" }
        for (slot in 0 until f.player.inv.size - 2) f.give(slot, SPADE)
        f.give(26, LEG_PART)
        f.give(27, LEG_PART)
        assertEquals(28, f.total())

        assertTrue(RockShellCrafting.craft(f.player, recipe))

        assertEquals(26, f.count(SPADE))
        assertEquals(0, f.count(LEG_PART))
        assertEquals(1, f.count(name(recipe.product)))
        assertEquals(27, f.total())
    }

    @Test
    fun `level below 60 or no hammer is refused`() {
        assertEquals("You need level 60 smithing to do this.", RockShellRules.refusal(59, true))
        assertEquals(
            "You need a hammer to handle this material.",
            RockShellRules.refusal(60, false),
        )
        assertNull(RockShellRules.refusal(60, true))
        assertNull(RockShellRules.refusal(99, true))
    }

    @OptIn(InternalApi::class)
    private class Fixture {
        val player =
            Player().apply {
                client = SilentClient()
                uuid = 803L
                slotId = 1
                assignUid()
                currentMapClock = 100
                processedMapClock = 100
                inv =
                    Inventory(
                        checkNotNull(ServerCacheManager.getInventory("inv.inv".asRSCM())),
                        arrayOfNulls(28),
                    )
                worn =
                    Inventory(
                        checkNotNull(ServerCacheManager.getInventory("inv.worn".asRSCM())),
                        arrayOfNulls(14),
                    )
            }

        fun give(slot: Int, obj: Int) {
            player.inv[slot] = InvObj(checkNotNull(ServerCacheManager.getItem(obj)))
        }

        fun give(slot: Int, obj: String) = give(slot, obj.asRSCM())

        fun count(obj: String) = player.inv.count(obj)

        fun total() = player.inv.occupiedSpace()

        fun snapshot() = player.inv.indices.map { player.inv[it]?.let { o -> o.id to o.count } }
    }

    private class SilentClient : Client<Any, Any> {
        override fun write(message: Any) {}

        override fun close() {}

        override fun read(player: Player) {}

        override fun flush() {}

        override fun flushHighPriority() {}

        override fun unregister(service: Any, player: Player) {}
    }

    companion object {
        private val CHOICES = listOf("Head", "Body", "Legs", "Boots", "Gloves")
        private const val HEAD_PART = "obj.dagganoth_melee_head_part"
        private const val LEG_PART = "obj.dagganoth_melee_leg_part"
        private const val SPADE = "obj.spade"
        private val restored = mutableListOf<() -> Unit>()

        private fun name(obj: Int): String = RSCM.getReverseMapping(RSCMType.OBJ, obj)

        @OptIn(InternalApi::class)
        @JvmStatic
        @BeforeAll
        fun cache() {
            val root =
                generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                    .first { Files.isRegularFile(it.resolve("game.yml")) }
            val revision =
                Files.readAllLines(root.resolve("game.yml"))
                    .first { it.startsWith("revision:") }
                    .substringAfter(':')
                    .trim()
                    .substringBefore('.')
                    .toInt()
            ServerCacheManager.init(revision).close()
            for ((owner, name) in
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )) {
                val field =
                    Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
                val old = field.get(null)
                restored += { field.set(null, old) }
            }
            val oldStorage = InvVirtualStorageHolder.instance
            restored += { InvVirtualStorageHolder.instance = oldStorage }
            with(InvTransactionsScript(PlayerItemStorage(emptySet()))) {
                ScriptContext(EventBus(), CheatCommandMap(), EngineQueueCache()).startup()
            }
        }

        @JvmStatic
        @AfterAll
        fun restore() {
            restored.asReversed().forEach { it() }
            restored.clear()
        }
    }
}
