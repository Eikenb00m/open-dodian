package org.rsmod.content.areas.misc.dragondungeon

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

private const val BONES = DragonGateToll.BONES
private const val NOTED = DragonGateToll.NOTED_BONES

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
@OptIn(InternalApi::class)
class DragonGateTollTest {
    @Test
    fun `five loose bones are taken`() {
        val f = Fixture()
        for (slot in 0 until 5) f.player.inv[slot] = InvObj(BONES, 1)
        f.player.inv[5] = InvObj("obj.bronze_dagger", 1)
        val before = f.total()
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(0, f.player.inv.count(BONES))
        assertEquals(1, f.player.inv.count("obj.bronze_dagger"))
        assertEquals(before - 5, f.total())
    }

    @Test
    fun `five noted bones are taken`() {
        val f = Fixture()
        f.player.inv[0] = InvObj(NOTED, 5)
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(0, f.player.inv.count(NOTED))
        assertEquals(0, f.total())
    }

    @Test
    fun `three loose and two noted bones are taken`() {
        val f = Fixture()
        for (slot in 0 until 3) f.player.inv[slot] = InvObj(BONES, 1)
        f.player.inv[3] = InvObj(NOTED, 2)
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(0, f.total())
    }

    @Test
    fun `too few bones take nothing`() {
        val f = Fixture()
        for (slot in 0 until 2) f.player.inv[slot] = InvObj(BONES, 1)
        f.player.inv[2] = InvObj(NOTED, 2)
        val before = f.snapshot()
        assertFalse(DragonGateToll.canPay(f.player))
        assertFalse(DragonGateToll.pay(f.player))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `more than five loose bones leaves the rest`() {
        val f = Fixture()
        for (slot in 0 until 8) f.player.inv[slot] = InvObj(BONES, 1)
        val before = f.total()
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(3, f.player.inv.count(BONES))
        assertEquals(before - 5, f.total())
    }

    @Test
    fun `more than five noted bones leaves the rest`() {
        val f = Fixture()
        f.player.inv[0] = InvObj(NOTED, 12)
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(7, f.player.inv.count(NOTED))
    }

    @Test
    fun `loose bones are used before noted ones`() {
        val f = Fixture()
        for (slot in 0 until 4) f.player.inv[slot] = InvObj(BONES, 1)
        f.player.inv[4] = InvObj(NOTED, 10)
        assertTrue(DragonGateToll.pay(f.player))
        assertEquals(0, f.player.inv.count(BONES))
        assertEquals(9, f.player.inv.count(NOTED))
    }

    @Test
    fun `bones in the bank do not count`() {
        val f = Fixture()
        f.bank[0] = InvObj(BONES, 50)
        val before = f.snapshot()
        assertFalse(DragonGateToll.pay(f.player))
        assertEquals(before, f.snapshot())
    }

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

        fun total(): Int =
            listOf(BONES, NOTED).sumOf { player.inv.count(it) + bank.count(it) }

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
