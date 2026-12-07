package org.rsmod.content.other.dodiankeys

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import org.junit.jupiter.api.parallel.ResourceLock
import org.rsmod.annotations.InternalApi
import org.rsmod.api.death.NpcAttackValidateResult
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
import org.rsmod.map.CoordGrid
import org.rsmod.plugin.scripts.ScriptContext

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
@OptIn(InternalApi::class)
class ShinyKeysTest {
    @Test
    fun `shiny key on red key becomes an orange key and the red key stays`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        val outcome = ShinyKeys.use(f.player, DodianKeys.RED)
        assertEquals(ShinyKeyOutcome.Turned(DodianKeys.ORANGE), outcome)
        assertEquals(1, f.total(DodianKeys.RED))
        assertEquals(1, f.total(DodianKeys.ORANGE))
        assertEquals(0, f.total(DodianKeys.SHINY))
    }

    @Test
    fun `full inventory still upgrades because the shiny key frees its own slot`() {
        val f = Fixture()
        f.fill(f.player.inv)
        f.player.inv[0] = obj(DodianKeys.ORANGE)
        f.player.inv[27] = obj(DodianKeys.SHINY)
        val outcome = ShinyKeys.use(f.player, DodianKeys.ORANGE)
        assertEquals(ShinyKeyOutcome.Turned(DodianKeys.YELLOW), outcome)
        assertEquals(1, f.total(DodianKeys.YELLOW))
        assertEquals(0, f.total(DodianKeys.SHINY))
        assertEquals(28, f.player.inv.objs.count { it != null })
    }

    @Test
    fun `an orange key in the bank blocks the upgrade and keeps the shiny key`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        f.bank[0] = obj(DodianKeys.ORANGE)
        val before = f.snapshot()
        val outcome = ShinyKeys.use(f.player, DodianKeys.RED)
        assertEquals(ShinyKeyOutcome.AlreadyHeld(DodianKeys.ORANGE, inInventory = false), outcome)
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `an orange key in the inventory blocks the upgrade`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.ORANGE)
        f.player.inv[2] = obj(DodianKeys.SHINY)
        val before = f.snapshot()
        val outcome = ShinyKeys.use(f.player, DodianKeys.RED)
        assertEquals(ShinyKeyOutcome.AlreadyHeld(DodianKeys.ORANGE, inInventory = true), outcome)
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `using the shiny key twice in a row never makes a second key`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        ShinyKeys.use(f.player, DodianKeys.RED)
        val after = f.snapshot()
        assertTrue(ShinyKeys.use(f.player, DodianKeys.RED) is ShinyKeyOutcome.AlreadyHeld)
        assertEquals(after, f.snapshot())
    }

    @Test
    fun `without a shiny key nothing is added`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        val before = f.snapshot()
        assertEquals(ShinyKeyOutcome.NoShinyKey, ShinyKeys.use(f.player, DodianKeys.RED))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `shiny key on one crystal turns into the other half`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.CYAN_CRYSTAL)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        val outcome = ShinyKeys.use(f.player, DodianKeys.CYAN_CRYSTAL)
        assertEquals(ShinyKeyOutcome.Turned(DodianKeys.GREY_CRYSTAL), outcome)
        assertEquals(1, f.total(DodianKeys.CYAN_CRYSTAL))
        assertEquals(1, f.total(DodianKeys.GREY_CRYSTAL))
        assertEquals(0, f.total(DodianKeys.SHINY))
    }

    @Test
    fun `holding both crystals keeps the shiny key and points at combining`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.CYAN_CRYSTAL)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        f.bank[0] = obj(DodianKeys.GREY_CRYSTAL)
        val before = f.snapshot()
        assertEquals(
            ShinyKeyOutcome.HoldsBothCrystals,
            ShinyKeys.use(f.player, DodianKeys.CYAN_CRYSTAL),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `a crystal key in the bank blocks crystal upgrades`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.GREY_CRYSTAL)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        f.bank[0] = obj(DodianKeys.CRYSTAL)
        val before = f.snapshot()
        assertEquals(
            ShinyKeyOutcome.AlreadyHeld(DodianKeys.CRYSTAL, inInventory = false),
            ShinyKeys.use(f.player, DodianKeys.GREY_CRYSTAL),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `combining the crystals in a full inventory swaps two items for one`() {
        val f = Fixture()
        f.fill(f.player.inv)
        f.player.inv[3] = obj(DodianKeys.CYAN_CRYSTAL)
        f.player.inv[9] = obj(DodianKeys.GREY_CRYSTAL)
        assertTrue(ShinyKeys.combineCrystals(f.player))
        assertEquals(1, f.total(DodianKeys.CRYSTAL))
        assertEquals(0, f.total(DodianKeys.CYAN_CRYSTAL))
        assertEquals(0, f.total(DodianKeys.GREY_CRYSTAL))
    }

    @Test
    fun `combining with a missing half changes nothing`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.CYAN_CRYSTAL)
        f.bank[0] = obj(DodianKeys.GREY_CRYSTAL)
        val before = f.snapshot()
        assertFalse(ShinyKeys.combineCrystals(f.player))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `crafting the shiny key swaps exactly the four keys for one shiny key`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[5] = obj(DodianKeys.ORANGE)
        f.player.inv[9] = obj(DodianKeys.YELLOW)
        f.player.inv[20] = obj(DodianKeys.CRYSTAL)
        assertTrue(ShinyKeys.craftShiny(f.player))
        for (key in listOf(DodianKeys.RED, DodianKeys.ORANGE, DodianKeys.YELLOW, DodianKeys.CRYSTAL)) {
            assertEquals(0, f.total(key))
        }
        assertEquals(1, f.total(DodianKeys.SHINY))
        assertEquals(1, f.player.inv.objs.count { it != null })
    }

    @Test
    fun `crafting the shiny key works in a full inventory`() {
        val f = Fixture()
        f.fill(f.player.inv)
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.ORANGE)
        f.player.inv[2] = obj(DodianKeys.YELLOW)
        f.player.inv[3] = obj(DodianKeys.CRYSTAL)
        assertTrue(ShinyKeys.craftShiny(f.player))
        assertEquals(1, f.total(DodianKeys.SHINY))
        assertEquals(24, f.player.inv.count("obj.bronze_dagger"))
    }

    @Test
    fun `crafting the shiny key with one key missing changes nothing`() {
        for (missing in listOf(DodianKeys.RED, DodianKeys.ORANGE, DodianKeys.YELLOW, DodianKeys.CRYSTAL)) {
            val f = Fixture()
            val keys = listOf(DodianKeys.RED, DodianKeys.ORANGE, DodianKeys.YELLOW, DodianKeys.CRYSTAL)
            keys.filter { it != missing }.forEachIndexed { i, key -> f.player.inv[i] = obj(key) }
            val before = f.snapshot()
            assertFalse(ShinyKeys.craftShiny(f.player))
            assertEquals(before, f.snapshot())
        }
    }

    @Test
    fun `a key in the bank does not count for crafting the shiny key`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.ORANGE)
        f.player.inv[2] = obj(DodianKeys.YELLOW)
        f.bank[0] = obj(DodianKeys.CRYSTAL)
        val before = f.snapshot()
        assertFalse(ShinyKeys.craftShiny(f.player))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `keys count from the bank as well as the inventory`() {
        val f = Fixture()
        assertFalse(f.player.holdsKey(DodianKeys.YELLOW))
        f.bank[0] = obj(DodianKeys.YELLOW)
        assertTrue(f.player.holdsKey(DodianKeys.YELLOW))
        assertFalse(DodianKeys.holdsInInventory(f.player, DodianKeys.YELLOW))
    }

    @Test
    fun `the shiny key opens every key door but stands in for no other item`() {
        val f = Fixture()
        f.bank[0] = obj(DodianKeys.SHINY)
        for (key in listOf(DodianKeys.RED, DodianKeys.ORANGE, DodianKeys.YELLOW, DodianKeys.CRYSTAL)) {
            assertTrue(f.player.holdsKey(key))
        }
        assertFalse(f.player.holdsKey(DodianKeys.CYAN_CRYSTAL))
        assertFalse(DodianKeys.holds(f.player, DodianKeys.RED))
    }

    @Test
    fun `a shiny key does not block upgrading a red key`() {
        val f = Fixture()
        f.player.inv[0] = obj(DodianKeys.RED)
        f.player.inv[1] = obj(DodianKeys.SHINY)
        assertEquals(ShinyKeyOutcome.Turned(DodianKeys.ORANGE), ShinyKeys.use(f.player, DodianKeys.RED))
    }

    @Test
    fun `keyed npcs only demand their key inside the key dungeon`() {
        val map = mapOf(2075 to DodianKeys.RED)
        val inside = CoordGrid(2600, 9500, 0)
        val outside = CoordGrid(3200, 9900, 0)
        assertEquals(
            NpcAttackValidateResult.Pass,
            KeyedNpcs.verdict(map, 2075, outside) { false },
        )
        assertEquals(NpcAttackValidateResult.Pass, KeyedNpcs.verdict(map, 1, inside) { false })
        assertEquals(NpcAttackValidateResult.Pass, KeyedNpcs.verdict(map, 2075, inside) { true })
        val denied = KeyedNpcs.verdict(map, 2075, inside) { false }
        assertTrue(denied is NpcAttackValidateResult.Deny)
    }

    private fun obj(name: String) = InvObj(name, 1)

    private class Fixture {
        val player =
            Player().apply {
                client = RecordingClient()
                uuid = 3737L
                slotId = 1
                assignUid()
                coords = CoordGrid(2600, 9500, 0)
                currentMapClock = 100
                processedMapClock = 100
                inv = inventory("inv.inv", 28)
                worn = inventory("inv.worn", 14)
                invMap["inv.bank"] = inventory("inv.bank", 800)
            }
        val bank: Inventory get() = player.invMap.getValue("inv.bank")

        fun fill(inv: Inventory) {
            for (slot in inv.indices) inv[slot] = InvObj("obj.bronze_dagger", 1)
        }

        fun total(name: String): Int = player.inv.count(name) + bank.count(name)

        fun snapshot(): List<Any?> = player.inv.objs.toList() + bank.objs.toList()

        private fun inventory(name: String, size: Int) =
            Inventory(checkNotNull(ServerCacheManager.getInventory(name.asRSCM())), arrayOfNulls(size))
    }

    private class RecordingClient : Client<Any, Any> {
        override fun write(message: Any) {}

        override fun close() {}

        override fun read(player: Player) {}

        override fun flush() {}

        override fun flushHighPriority() {}

        override fun unregister(service: Any, player: Player) {}
    }

    companion object {
        private val restored = mutableListOf<() -> Unit>()

        @JvmStatic
        @BeforeAll
        fun cache() {
            ServerCacheManager.init(240).close()
            for ((owner, name) in
                listOf(
                    "org.rsmod.api.invtx.InvTransactionsScriptKt" to "cachedInventoryTransactions",
                    "org.rsmod.api.invtx.VirtualInvTransactionsKt" to "cachedPlayerItemStorage",
                )) {
                val field = Class.forName(owner).getDeclaredField(name).apply { isAccessible = true }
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
