package org.rsmod.content.other.noveltyitems

import dev.openrune.ServerCacheManager
import dev.openrune.rscm.RSCM.asRSCM
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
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

@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock("ServerCacheManager")
@OptIn(InternalApi::class)
class NoveltyCombinationsTest {
    @Test
    fun `cracker and rainbow partyhat make a black partyhat in the rainbow's slot`() {
        val f = Fixture()
        f.player.inv[2] = obj(CRACKER)
        f.player.inv[5] = obj(RAINBOW)
        val outcome = NoveltyItems.use(f.player, held(CRACKER, 2), held(RAINBOW, 5))
        assertEquals(CombineOutcome.Handled(null), outcome)
        assertEquals(0, f.total(CRACKER))
        assertEquals(0, f.total(RAINBOW))
        assertEquals(1, f.total(BLACK))
        assertEquals(BLACK, f.player.inv[5]?.let { NoveltyItems.symbol(it.id) })
    }

    @Test
    fun `cracker and rainbow partyhat combine in a full inventory`() {
        val f = Fixture()
        f.fill()
        f.player.inv[0] = obj(CRACKER)
        f.player.inv[27] = obj(RAINBOW)
        NoveltyItems.use(f.player, held(CRACKER, 0), held(RAINBOW, 27))
        assertEquals(1, f.total(BLACK))
        assertEquals(27, f.occupied())
    }

    @Test
    fun `knife tears a rainbow partyhat into six colours when five slots are free`() {
        val f = Fixture()
        f.player.inv[0] = obj(KNIFE)
        f.player.inv[1] = obj(RAINBOW)
        f.fillFrom(2, 21)
        val outcome = NoveltyItems.use(f.player, held(KNIFE, 0), held(RAINBOW, 1))
        assertEquals(CombineOutcome.Handled(TEAR_RAINBOW), outcome)
        assertEquals(0, f.total(RAINBOW))
        for (colour in PARTS) assertEquals(1, f.total(colour))
        assertEquals(1, f.total(KNIFE))
        assertEquals(28, f.occupied())
    }

    @Test
    fun `knife on a rainbow partyhat with four free slots changes nothing`() {
        val f = Fixture()
        f.player.inv[0] = obj(KNIFE)
        f.player.inv[1] = obj(RAINBOW)
        f.fillFrom(2, 22)
        val before = f.snapshot()
        val outcome = NoveltyItems.use(f.player, held(KNIFE, 0), held(RAINBOW, 1))
        assertEquals(
            CombineOutcome.Handled("You need to have one empty slot to tear the rainbow partyhat apart."),
            outcome,
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `knife tears a black partyhat into a rainbow and a cracker with one free slot`() {
        val f = Fixture()
        f.player.inv[0] = obj(KNIFE)
        f.player.inv[1] = obj(BLACK)
        f.fillFrom(2, 25)
        NoveltyItems.use(f.player, held(KNIFE, 0), held(BLACK, 1))
        assertEquals(0, f.total(BLACK))
        assertEquals(1, f.total(RAINBOW))
        assertEquals(1, f.total(CRACKER))
        assertEquals(1, f.total(KNIFE))
        assertEquals(28, f.occupied())
    }

    @Test
    fun `knife on a black partyhat in a full inventory changes nothing`() {
        val f = Fixture()
        f.fill()
        f.player.inv[0] = obj(KNIFE)
        f.player.inv[1] = obj(BLACK)
        val before = f.snapshot()
        val outcome = NoveltyItems.use(f.player, held(KNIFE, 0), held(BLACK, 1))
        assertEquals(CombineOutcome.Handled(NO_SPACE_BLACK), outcome)
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `a rainbow partyhat without knife or cracker is not a combination`() {
        val f = Fixture()
        f.player.inv[0] = obj(RAINBOW)
        f.player.inv[1] = obj(DAGGER)
        val before = f.snapshot()
        assertEquals(
            CombineOutcome.NotACombo,
            NoveltyItems.use(f.player, held(RAINBOW, 0), held(DAGGER, 1)),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `noted partyhats need every colour in the inventory`() {
        val f = Fixture()
        f.player.inv[0] = obj(NOTED_RED)
        f.player.inv[1] = obj(NOTED_BLUE)
        f.player.inv[2] = obj(PARTS[0])
        f.player.inv[3] = obj(PARTS[2])
        val before = f.snapshot()
        assertEquals(
            CombineOutcome.Handled(
                "You need one of each partyhat to combine it into the rainbow partyhat!",
            ),
            NoveltyItems.use(f.player, held(NOTED_RED, 0), held(NOTED_BLUE, 1)),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `noted partyhats with all six colours make a rainbow partyhat from the used slot`() {
        val f = Fixture()
        f.player.inv[0] = obj(NOTED_RED)
        f.player.inv[1] = obj(NOTED_BLUE)
        for ((index, colour) in PARTS.withIndex()) {
            f.player.inv[2 + index] = obj(colour)
        }
        NoveltyItems.use(f.player, held(NOTED_RED, 0), held(NOTED_BLUE, 1))
        for (colour in PARTS) assertEquals(0, f.total(colour))
        assertEquals(1, f.total(RAINBOW))
        assertEquals(0, f.total(NOTED_RED))
        assertEquals(1, f.total(NOTED_BLUE))
    }

    @Test
    fun `a slot that does not hold the cracker changes nothing`() {
        val f = Fixture()
        f.player.inv[2] = obj(CRACKER)
        f.player.inv[5] = obj(RAINBOW)
        val before = f.snapshot()
        NoveltyItems.use(f.player, held(CRACKER, 3), held(RAINBOW, 5))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `red dye on a black cape makes a red cape in the cape's slot`() {
        val f = Fixture()
        f.player.inv[0] = obj(RED_DYE)
        f.player.inv[4] = obj(BLACK_CAPE)
        val outcome = NoveltyItems.use(f.player, held(RED_DYE, 0), held(BLACK_CAPE, 4))
        assertEquals(CombineOutcome.Handled(null), outcome)
        assertEquals(0, f.total(RED_DYE))
        assertEquals(0, f.total(BLACK_CAPE))
        assertEquals(1, f.total(RED_CAPE))
        assertEquals(RED_CAPE, f.player.inv[4]?.let { NoveltyItems.symbol(it.id) })
    }

    @Test
    fun `blue dye on a red cape replaces it with a blue cape`() {
        val f = Fixture()
        f.player.inv[0] = obj(BLUE_DYE)
        f.player.inv[1] = obj(RED_CAPE)
        NoveltyItems.use(f.player, held(BLUE_DYE, 0), held(RED_CAPE, 1))
        assertEquals(0, f.total(BLUE_DYE))
        assertEquals(0, f.total(RED_CAPE))
        assertEquals(1, f.total(BLUE_CAPE))
    }

    @Test
    fun `dye of the cape's own colour changes nothing`() {
        val f = Fixture()
        f.player.inv[0] = obj(RED_DYE)
        f.player.inv[1] = obj(RED_CAPE)
        val before = f.snapshot()
        assertEquals(
            CombineOutcome.Handled("There is no point in using the same color as the cape!"),
            NoveltyItems.use(f.player, held(RED_DYE, 0), held(RED_CAPE, 1)),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `dye on something that is no cape is not a combination`() {
        val f = Fixture()
        f.player.inv[0] = obj(RED_DYE)
        f.player.inv[1] = obj(DAGGER)
        val before = f.snapshot()
        assertEquals(
            CombineOutcome.NotACombo,
            NoveltyItems.use(f.player, held(RED_DYE, 0), held(DAGGER, 1)),
        )
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `dyeing a cape in a full inventory keeps the item count`() {
        val f = Fixture()
        f.fill()
        f.player.inv[0] = obj(RED_DYE)
        f.player.inv[27] = obj(BLACK_CAPE)
        NoveltyItems.use(f.player, held(RED_DYE, 0), held(BLACK_CAPE, 27))
        assertEquals(1, f.total(RED_CAPE))
        assertEquals(0, f.total(RED_DYE))
        assertEquals(27, f.occupied())
    }

    private fun held(obj: String, slot: Int) = HeldItem(obj, slot)

    private fun obj(name: String) = InvObj(name, 1)

    private class Fixture {
        val player =
            Player().apply {
                client = RecordingClient()
                uuid = 3838L
                slotId = 1
                assignUid()
                coords = CoordGrid(2600, 9500, 0)
                currentMapClock = 100
                processedMapClock = 100
                inv = inventory("inv.inv", 28)
                worn = inventory("inv.worn", 14)
                invMap["inv.bank"] = inventory("inv.bank", 800)
            }

        fun fill() = fillFrom(0, 28)

        fun fillFrom(start: Int, count: Int) {
            for (slot in start until start + count) {
                player.inv[slot] = InvObj(DAGGER, 1)
            }
        }

        fun total(name: String): Int = player.inv.count(name)

        fun occupied(): Int = player.inv.objs.count { it != null }

        fun snapshot(): List<Any?> = player.inv.objs.toList()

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

    private companion object {
        const val CRACKER = "obj.christmas_cracker"
        const val BLACK = "obj.black_partyhat"
        const val RAINBOW = "obj.rainbow_partyhat"
        const val KNIFE = "obj.knife"
        const val DAGGER = "obj.bronze_dagger"
        const val NOTED_RED = "obj.cert_red_partyhat"
        const val NOTED_BLUE = "obj.cert_blue_partyhat"
        val PARTS =
            listOf(
                "obj.red_partyhat",
                "obj.yellow_partyhat",
                "obj.blue_partyhat",
                "obj.green_partyhat",
                "obj.purple_partyhat",
                "obj.white_partyhat",
            )
        const val RED_DYE = "obj.reddye"
        const val BLUE_DYE = "obj.bluedye"
        const val BLACK_CAPE = "obj.black_cape"
        const val RED_CAPE = "obj.red_cape"
        const val BLUE_CAPE = "obj.blue_cape"

        const val TEAR_RAINBOW =
            "You gentle used the knife on the paper hat and cut it into different color partyhats."
        const val NO_SPACE_BLACK =
            "You need to have atleast one space to tear the black partyhat apart!"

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
